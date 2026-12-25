"""Validate the full shipped bank, release progression and detachable APK."""
import argparse
import json
from math import ceil, isclose, isfinite, log2, sqrt
import re
from collections import Counter
from pathlib import Path
import sqlite3
import tempfile
import zipfile
import io
import wave

from build_sample import build, root
from version import next_release
from wording import load_scenarios


def verify_score():
    """Catch silent or shifted assignments when new opponents or interface sounds are added."""
    from soundtrack import BATTLES, CUES, MUSIC, ORBIT, arrange
    from effects import WINS, MISSES
    folder = root / 'app/src/main/java/de/ambivalenton/allgorithmus'
    names = re.findall(r'Rival\("([^"]+)"', (folder / 'Modules.kt').read_text(encoding='utf8'))
    sound = (folder / 'Sound.kt').read_text(encoding='utf8')
    assert [c.name for c in BATTLES] == names and len(names) == 32
    assert len({c.melody for c in BATTLES}) == len({c.chords for c in BATTLES}) == len(BATTLES)
    assert len({c.title for c in MUSIC.values()}) == 33
    assert re.findall(r'R\.raw\.(rival_\d+)', sound) == [f'rival_{i:02}' for i in range(len(names))]
    assert set(re.findall(r'R\.raw\.(\w+)', sound)) == set(MUSIC) | set(CUES) | {'story_music', 'story_effects'}
    assert ORBIT.meter == 7 and ORBIT.bars == 32 and ORBIT.seconds == 140
    assert all(44 < c.seconds <= 90 for c in BATTLES)
    for chart in MUSIC.values():
        events = arrange(chart)
        assert events and all(-1 < at < chart.seconds + 2 and length > 0 and -1 <= pan <= 1
                              for _, at, _, length, _, pan, _ in events), chart.name
    assert len(WINS) == 16 and len(MISSES) == 14
    for group, direction in ((WINS, 1), (MISSES, -1)):
        for _, keys, times in group:
            assert len(keys) == len(times) and times[0] == 0 and times[-1] < .25
            assert all((b - a) * direction > 0 for a, b in zip(keys, keys[1:]))
    print(f'{len(MUSIC)} original stereo scores, {len(CUES)} effects')


def verify_audio(archive):
    # Resource optimization may rename files. Compare actual channel counts and sample lengths.
    from soundtrack import MUSIC, SR, effects
    expected = Counter((2, round(c.seconds * SR)) for c in MUSIC.values())
    expected.update((1, round(duration * SR)) for _, duration, *_ in effects())
    tracks = [x for x in archive.namelist() if x.endswith(('.wav', '.ogg'))]
    assert len(tracks) == expected.total(), tracks
    assert len({archive.getinfo(t).CRC for t in tracks}) == len(tracks)
    actual = Counter()
    for name in tracks:
        assert archive.getinfo(name).compress_type == zipfile.ZIP_STORED
        data = archive.read(name)
        if name.endswith('.ogg'):
            header = data.index(b'\x01vorbis')
            channels = data[header+11]
            assert data.startswith(b'OggS') and channels == 2
            assert int.from_bytes(data[header+12:header+16], 'little') == SR
            end = data.rindex(b'OggS')
            assert data[end+5] & 4
            frames = int.from_bytes(data[end+6:end+14], 'little')
        else:
            with wave.open(io.BytesIO(data)) as clip:
                channels = clip.getnchannels()
                assert (clip.getsampwidth(), clip.getframerate()) == (2, SR)
                frames = clip.getnframes()
                assert any(clip.readframes(SR//5))
                if channels == 1:
                    assert .1 < frames / SR < 2
                clip.setpos(frames-1)
                assert clip.readframes(1) == bytes(2 * channels)
        actual[channels, frames] += 1
    assert actual == expected, (actual - expected, expected - actual)
    print(f'Audio verified: {sum(actual.values())} distinct clips, orbit, 30 rivals, commission and singularity')


def snapshot(path):
    with sqlite3.connect(path) as db:
        assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
        hail = Counter(row[0] for row in db.execute('SELECT subject FROM rush'))
        assert len(hail) == 13 and min(hail.values()) >= 200, hail
        codes = Counter(row[0] for row in db.execute('SELECT subject FROM code'))
        assert len(codes) == 13 and min(codes.values()) >= 30, codes
        assert not db.execute("SELECT word FROM code WHERE length(word)<>5 OR word GLOB '*[^A-Z]*'").fetchall()
        assert db.execute('SELECT count(*) FROM term WHERE length(word) BETWEEN 3 AND 9').fetchone()[0] >= 2900
        return db.execute('SELECT * FROM exercise ORDER BY id').fetchall()


def tripled_until(limit):
    """Desk check of L338: multiply by three while the value stays below the limit."""
    x = 1
    while x < limit:
        x *= 3
    return x


def check(rows):
    assert len(rows) == len(set(r[0] for r in rows)) == len(set(r[11] for r in rows)) == 6676
    assert {r[4] for r in rows} == set(range(1, 13))
    assert len({r[3] for r in rows}) == 50
    assert len({r[6] for r in rows}) > 600
    # Levels 4 and 5 exist so that deep endless runs and the level filter find analysis and evaluation tasks.
    levels = Counter(r[9] for r in rows)
    assert set(levels) == {1, 2, 3, 4, 5} and levels[4] >= 40 and levels[5] >= 10, levels
    assert Counter(row[10] for row in rows) == dict(single=4222, multi=646, term=423, number=482, text=603, truth=300)
    # Every task names the glossary terms it asks for. The app shows their number instead of the number of tasks.
    concepts = {r[7] for r in rows if '-G' in r[0]}
    bundles = {r[0]: json.loads(r[14])['terms'] for r in rows}
    assert len(concepts) == 2122 == len({terms[0] for terms in bundles.values()})
    assert all(terms and set(terms) <= concepts and len(terms) == len(set(terms)) for terms in bundles.values())
    assert all(r[7] in bundles[r[0]] for r in rows if r[7] in concepts)
    # A lean catalog: retired duplicates stay out, and no code shares a family with a calculation case.
    retired = dict(line.split('|', 1) for line in (root/'tools/retired.txt').read_text(encoding='utf8').splitlines()
                   if line.strip() and not line.startswith('#'))
    codes = {r[0] for r in rows}
    assert not retired.keys() & codes
    # Each retired task names the tasks that still cover it.
    for code, reason in retired.items():
        cover = re.findall(r'\b(?:[A-Z]\d\d-[A-Z]\d+|[A-Z]\d{3}[A-Z]?|[VZ]\d\d[AB]|[BDINPW]\d\d)\b', reason)
        assert cover and all(c in codes or c in {r[7] for r in rows} for c in cover), (code, reason)
    assert all(re.fullmatch(r'P\d{3}[A-Z]', r[0]) for r in rows if re.fullmatch(r'P\d\d', r[7]))
    families = {}
    for r in rows:
        families.setdefault(r[7], []).append(r[0])
    # Per workplace concept: definition G, pair X, one answer without options, optional authored Y.
    concept_families = {f: sorted(re.sub(r'\d', '', c.split('-')[1]) for c in codes)
                        for f, codes in families.items() if re.fullmatch(r'[A-Z]\d\d\.\d+', f)}
    # Terms after the twelve core terms of a module complete the glossary with a recognition task, and
    # a second one from another angle where no other task asks for them.
    glossary = {f for f in concept_families if int(f.split('.')[1]) >= 12}
    glossary_kinds = Counter(''.join(concept_families.pop(f)) for f in glossary)
    assert glossary_kinds == dict(G=582, GV=940), glossary_kinds
    assert len(concept_families) == 600
    for f, kinds in concept_families.items():
        core = [k for k in kinds if k != 'Y']
        assert len(core) == 3 and core[0] == 'G' and core[2] == 'X' and core[1] in 'HLU' and len(kinds) <= 4, (f, kinds)
    # Two number sets per formula, four steps per calculation case: two calculations, comparison, plan update.
    assert all(len(codes) == 2 for f, codes in families.items() if re.fullmatch(r'R\d{3}', f))
    assert all(sorted(c[-1] for c in codes) == list('SVZZ') for f, codes in families.items() if re.fullmatch(r'P\d\d', f))
    transfer_rows = [r for r in rows if re.fullmatch(r'[A-Z]\d\d-Y\d+', r[0])]
    authored = dict(line.split('|', 1) for line in (root/'tools/transfer_cases.txt').read_text(encoding='utf8').splitlines())
    assert {r[0]:r[11] for r in transfer_rows} == authored
    assert len(authored) == 166
    boilerplate = re.compile(
        r'Im Handbuch wurde .* eingetragen|Glossar ergänzen|Jemand ordnet den Fall|Im Protokoll steht dazu|'
        r'Prüfe den Vorschlag|Eine Kundin fragt nach „|Welche der Bezeichnungen deckt|Für den Praxisfall fehlt|'
        r'Gesucht ist ein Fachbegriff|Welche Zahl trägst du|Für die Entscheidung fehlt|Im Folgezeitraum soll', re.I)
    for row in rows:
        assert not boilerplate.search(row[11]), row[0]
    pair_orders = Counter()
    couples = {tag: pairs for tag, (_, _, pairs) in load_scenarios().items()}
    for code, *_, prompt, answer, why, details, origin in rows:
        if re.fullmatch(r'[A-Z]\d{2}-X\d+', code):
            lines = prompt.splitlines()
            clues = [s for s in lines if s.startswith('• ')]
            assert len(lines) == 3 and len(set(clues)) == 2, code
            pair_orders.update(s for s in lines if s not in clues)
            # Clues, solution and explanation name the two terms in the same order.
            terms = answer.split(' · ')
            couple = couples[code[:3]][terms[0]]
            assert [t for t in couple.terms] == terms, code
            assert all(clue[2:] in couple.clues[term] for clue, term in zip(clues, terms, strict=True)), code
            assert [part.split(' – ')[0] for part in why.split('\n\n')] == terms, code
    assert sum(pair_orders.values()) == 600
    # The two answers of a pair belong together, and every pair is asked twice in different words.
    pairs = Counter(r[12] for r in rows if re.fullmatch(r'[A-Z]\d{2}-X\d+', r[0]))
    assert len(pairs) == 300 and set(pairs.values()) == {2}, pairs.most_common(3)
    transfer_gaps = [r for r in rows if re.fullmatch(r'[A-Z]\d{2}-H\d+', r[0])]
    assert len(transfer_gaps) == 200
    intros = Counter(' '.join(r[11].split()[:3]) for r in rows)
    assert intros.most_common(1)[0][1] <= 35, intros.most_common(5)
    assert {'gap', 'gap-case'} == {json.loads(r[14])['pattern'] for r in transfer_gaps}
    cases = {}
    counts = Counter()
    visual_families = {}
    for row in rows:
        code, area, topic, module, field, exam, skill, family, task, level, kind, prompt, solution, why, details, origin = row
        assert all([area, topic, module, field, exam, skill, family, task, prompt, solution, origin]), code
        assert level in (1, 2, 3, 4, 5) and (why or kind == 'text'), code
        data = json.loads(details)
        if re.fullmatch(r'[A-Z]\d\d-Y\d+', code):
            for alias in data['criteria'][0]:
                assert not re.search(r'(?<!\w)' + re.escape(alias) + r'(?!\w)', prompt, re.I), (code, alias)
        counts[area,kind] += 1
        if kind in ('single', 'multi'):
            # Every option explains itself, whichever answer was chosen.
            assert len(data['options']) == len(data['optionFeedback']) == 4, code
            assert all(data['optionFeedback']),code
        if re.fullmatch(r'[A-Z]\d{2}-[GVHULX]\d+', code):
            # In written comparisons the other term may be supplied. The target must still be inferred.
            groups = data['criteria'][:1 if kind == 'text' else 2]
            for alias in data['aliases'] + [name for group in groups for name in group]:
                if len(alias) >= 2:
                    assert not re.search(r'(?<!\w)'+re.escape(alias)+r'(?!\w)',prompt,re.I),(code,alias)
        # Written tasks without a note of their own show the keywords that are missing.
        assert (why.strip() or kind=='text') and data['features'][0] in ('IT-Arbeitsplatz','Digitales Geschäftsmodell',
            'Kaufmännische Unterstützung','Digitale Prozesse','Wirtschaft und Soziales'), code
        if exam=='AP1':
            assert not re.search(r'\b(SQL|RAID|Struktogramm|PAP|Programmablaufplan)\b',prompt+solution+details+why,re.I),code
        if code.startswith('E'):
            cases.setdefault(family,[]).append(code[-1])
            if int(code[-1])<6:
                assert 'Anlage ·' in prompt and module=='C02' and field==8, code
        if kind=='term' and len(solution)>4:
            assert solution.casefold() not in prompt.casefold(),code
        if kind in ('multi', 'single'):
            assert ' · '.join(data['options'][i] for i in data['right']) == solution, code
            assert len(data['criteria']) == len(data['right']), code
            assert all(data['criteria']), code
        elif kind == 'truth':
            # Two buttons, one explanation, no clock. Statements stay short enough for one glance.
            assert data['options'] == ['Wahr', 'Falsch'] and [solution] == [data['options'][i] for i in data['right']], code
            assert len(prompt) <= 170 and len(why) <= 110, code
        elif kind == 'number':
            assert isfinite(float(solution)), code
        elif kind == 'term':
            assert prompt.count('___') == 1 and solution in data['aliases'], code
        else:
            assert kind == 'text' and data['criteria'], code
    assert len(cases)==18 and all(stages==list('0123456789') for stages in cases.values())
    for area in {row[1] for row in rows}:
        for kind in ('single','multi','term','number'):
            assert counts[area,kind]>=5,(area,kind)
    # The further number sets: the worked steps are evaluated here again and have to lead to the stored result.
    def worked(steps, prompt):
        line = steps.rsplit(' = ', 1)[0].replace('/', '')
        if line.endswith('Median'):
            days = [int(n) for n in re.findall(r'\d+', prompt.split('Tage')[0])]
            return sorted(days[-5:])[2]
        line = re.sub(r'(?<=\d)\.(?=\d{3})', '', re.split(r'\. ', line)[-1])
        line = re.sub(r'Maximum aus ([\d,]+) und ([\d,]+)', r'max(\1;\2)', line).replace(',', '.').replace(';', ',')
        line = line.replace('Wurzel aus ', 'sqrt').replace(' hoch ', '**').replace('×', '*').replace('÷', '/').replace('−', '-')
        line = re.search(r'(?:max\(|sqrt\(|[\d(])[^A-Za-zÄÖÜäöüß=]*$', line)[0]
        return eval(line, {'__builtins__': {}, 'max': max, 'sqrt': sqrt})
    dealt = 0
    for row in rows:
        takes = json.loads(row[14]).get('takes', ())
        assert row[10] == 'number' or not takes, row[0]
        if takes:
            assert len({take[0] for take in takes} | {row[11]}) == len(takes)+1, row[0]
        for prompt, result, steps in takes:
            assert isclose(round(worked(steps, prompt), 2), float(result), abs_tol=.006), (row[0], prompt, steps)
            assert len(prompt) <= 400 and float(result) > 0, (row[0], prompt)
            dealt += 1
    assert dealt >= 900, dealt
    # Independent reference calculations for the new cases, kept apart from their authoring file.
    values=[117/180*100,36*8000/80/60,12*25*1600/1000*.32,4*240/60*30-150,
            (125000-113750)/125000*100,82+51-120]
    assert [float(r[12]) for r in rows if r[0].startswith('J') and r[10]=='number']==values
    assert [float(r[12]) for r in rows if r[0].startswith("H") and r[10]=="number"]==[2600-690-120,12000/80000*100,80/100*100,1024*768*24/8/1024]
    exhibits=[r for r in rows if 'figure' in json.loads(r[14])]
    assert len(exhibits)==83 and len({r[7] for r in exhibits})==42
    for row in exhibits:
        fig=json.loads(row[14])['figure']
        code=row[0]
        assert fig['style'] in ('grid','clock','fork','bars','chain','table','line'),code
        assert fig['title'] and fig['rows'],code
        width=len(fig['columns']) if fig['style']=='table' else 2
        assert all(len(cells)==width and all(cells) for cells in fig['rows']),code
        if fig['style']=='fork':
            assert len(fig['rows'])==4,code
        if fig['style'] in ('bars','line'):
            assert len(fig['rows'])>=2 and all(int(pair[1])>=0 for pair in fig['rows']),code
            assert max(int(pair[1]) for pair in fig['rows'])>0,code
        family=visual_families.setdefault(row[7],[])
        family.append(fig)
    assert all(len(figures) in (1,2) and figures[0]==figures[-1] for figures in visual_families.values())
    assert [int(r[12]) for r in exhibits if r[10]=='number' and r[0].startswith('V')]==[
        5-3,1+5+6,750*8//100,(90+30+10)*1500//1000,75-60,2**5-4,
        (42-12)*100//60,(4+5+5+6+40)//5,1680//(840-480-120),12+18,
        6000*100//400,2000*90*98//10000+70,70-60,60*100//200]
    # Reference results from the premises, independent of the stored solution text.
    new_numbers={
        'Z02B':100+8+11+6,'Z03B':89-24,'Z04B':10+2+3+0,'Z05B':3*145+12,
        'Z06B':250*68/100,'Z08B':48-24,'Z10B':24-8,'Z11B':3,'Z12B':20*(35-11)+40*(18-7),
        'Z13B':1000*.06-40,'Z16B':7-4,'Z17B':120000/(190000+110000)*100,
        'Z18B':4000-3300,'Z19B':113-107,'Z20B':5150-4800,
        'U008':9000*8/60/60,'U024':7200-2100,'U027':540/18,'U033':55*32*.9*.98+36.40,
        'U036':2400-1850-300,'U038':24000/160000*100,'U039':230000/200000,
        'U042':(500-4)/500*100,'U050':30,'U058':6*35/1000*1800,
        'U061':(60/600-50/1000)*100,'U062':36000/480000*100,'U063':28*45+8*85+60,
    }
    numeric={r[0]:float(r[12]) for r in rows if r[0][:1] in ('U','Z') and r[10]=='number'}
    assert numeric.keys()==new_numbers.keys()
    for code,expected in new_numbers.items():
        assert isclose(numeric[code],expected),code
    extensions=[r for r in rows if r[0][:1] in ('U','Z')]
    assert len(extensions)==127
    assert {r[4] for r in extensions}==set(range(1,13))
    assert len({json.loads(r[14])['features'][0] for r in extensions})==5
    # Tasks that close gaps against the training regulations: every option explains itself,
    # and each number is recomputed here from the premises in the prompt.
    syllabus=[r for r in rows if re.fullmatch(r'L\d{3}', r[0])]
    assert len(syllabus)==665 and {r[5] for r in syllabus}=={'AP1','AP2','Projekt','WiSo'}
    for row in syllabus:
        meta=json.loads(row[14])
        if row[10] in ('single','multi'):
            assert len(meta['optionFeedback'])==4 and all(meta['optionFeedback']),row[0]
    syllabus_numbers={
        'L048':20,'L079':2+1+2+1,'L083':ceil(log2(1000+1)),'L091':2/40*100,'L094':3/12*100,
        'L105':9,'L110':38,'L112':48000/1600,'L114':round(5500*.9524+6000*.9070-10000),
        'L117':2*360/(30-10),'L122':48000/4+(48000-48000/4)*.08,'L149':10000*(9+1.27)/100*90/360,
        'L162':25000,'L167':27,'L185':38*13.90,'L198':3000-350-630,'L199':1840-40,'L210':16,
        'L211':5,'L225':60*5/100,'L259':7600-4300,'L271':(123-120)/120*100,'L272':4-2.5,'L276':24,
        'L296':40*240-18*480,'L297':max(12,8,16),'L307':round((1-(1-.995)**2)*.998*100,2),
        'L333':12*(980+120+3*45-1090),'L338':tripled_until(50),'L342':round(12000*.02-12000*.98*.11*20/360,2),
        'L345':max(1200*a+800*s for a in range(6) for s in range(11) if 40*a+20*s<=280),
        'L348':2700/(49-13),'L354':30*.6*20-240,'L356':round(18/(18+3*480)*100,2),
        'L359':(6*450-2*600)/1000*8760*.30,'L360':max(3+5,3+2+4)+4-(3+5+4),'L361':(6+4*9+18)/6,
        'L362':max(.3*20000,.05*150000,.6*4000),'L373':8*300*4*300,'L374':round(1920*1080*24/8/1e6,2),
        'L375':(460+230)/230,'L379':[4,7,9,12][2],'L395':200*1.25,'L397':480000-415000,'L399':18000/(50-20),
        'L403':6,'L406':60,'L409':5,'L468':0b1011,'L469':0xFF,'L470':log2(64),'L503':15000*.2,
        'L515':round(400*1.25*1.1/.98,2),'L516':next(m for m in range(1,100) if 3600+20*m<130*m),
        # Trade calculation, checked forwards: the price list leads back to the stated premises.
        'L521':next(p for p in range(1,500) if isclose(p*1.25*1.2/.98/.9,500)),'L522':299/(200*1.3)*100-100,
        'L523':140/80*100-100,'L524':(1-100/160)*100,'L525':45+45*.8,'L526':next(p for p in range(1,900) if isclose(p*.9,450)),
        'L527':next(p for p in range(1,900) if isclose(p-.02*p,294)),'L528':90/300*100,
        'L530':20/50*100,'L531':(15+33)/40*100,'L532':90/60*100,'L534':(24+6)/400*100,'L535':(120+100)/200*100,
        'L536':42000+18000+5000,'L538':6/120*100,
        'L539':30000/5+(30000-30000/5)*.04,'L540':4000-20000*.05,'L541':(20000*1.05-4000)*.05,'L542':sum([10000*.06]*3),
        'L545':(600+20000*.04)-(900+20000*.02),'L546':next(n for n in range(0,99999,100) if isclose(600+.04*n,900+.02*n)),
        'L547':10000*.8**2,'L548':40000*30/200,'L549':4500/5,
        'L552':200+200*.1+150+150*.8,'L553':500*(1+.12+.08),'L554':120-120*.15,'L555':48000/1200,'L556':36/240*100,
        'L557':52000-49500,'L559':240/12,'L560':sum([120,100,140,80,110])/5,'L563':(84-79)*45,
        'L570':180000-110000,'L572':1200*9/12,'L573':4560-3800,'L582':5000*.11*36/360,'L585':370+28-390,
        'L586':8*3*5,'L588':240/12000*100,'L589':180/240,'L590':1050/300,'L594':40*5*3,
        'L602':60-60/10*6,'L604':450/600*100,'L605':len({(q>=1)+(q>=10)+(q>=50)+(q>100) for q in range(-5,120)}),
        'L609':24/6*5,'L613':3000*(.146+.029)/2,'L614':min(9000,8850)*.093,'L615':100*14.60,
        'L619':(1-1/1.25)*100,'L620':next(p for p,(d,s) in {10:(90,20),20:(60,60),30:(30,100)}.items() if d==s),
        'L621':90-20,'L622':2.7/45*100,'L627':4000+(46000-4000-2000)/2,'L628':1.5/50*100,'L629':12000/4,
        'L641':230*2,'L642':12/48,'L646':.9*.8*.95*100,'L651':30/40*100,'L652':(300-20+45)*12,
        'L656':2000*(1-.3),'L657':6000*300/(300+100+200),'L658':660/1.10,'L662':1250*2.40,
    }
    found={r[0]:float(r[12]) for r in syllabus if r[10]=='number'}
    assert found.keys()==syllabus_numbers.keys()
    for code,expected in syllabus_numbers.items():
        assert isclose(found[code],expected),code
    # The same rules asked backwards. The address plan is recomputed with the standard library.
    from ipaddress import ip_interface, ip_network
    reverse=[r for r in rows if re.fullmatch(r'[QS]\d{3}', r[0])]
    assert len(reverse)==76 and Counter(r[10] for r in reverse)==dict(number=56, single=20)
    def solution_of(part):
        row,=[r for r in reverse if part in r[11]]
        return row[12]
    assert solution_of('255.255.255.192')==str(ip_network('0.0.0.0/255.255.255.192').prefixlen)
    assert solution_of('255.255.255.240')==str(ip_network('0.0.0.0/255.255.255.240').num_addresses-2)
    assert solution_of('192.168.5.77/28').split('.')==[str(ip_interface('192.168.5.77/28').network.network_address).split('.')[-1]]
    assert solution_of('10.0.0.140/26')==str(ip_interface('10.0.0.140/26').network.broadcast_address).split('.')[-1]
    office=ip_interface('192.168.4.50/26').network
    assert ip_interface(solution_of('192.168.4.50/26')).ip in list(office.hosts())
    assert ip_interface(solution_of('nur in privaten Netzen')).ip.is_private
    # The complete case must remain readable regardless of task, format or filter.
    dossiers = {}
    dossier_numbers = {}
    for row in rows:
        meta = json.loads(row[14])
        if 'dossier' not in meta:
            continue
        code, family = row[0], row[7]
        case = meta['dossier']
        assert {'Fallakte', 'Anlage', 'Praxisfall'} <= set(meta['features']), code
        dossiers.setdefault(family, []).append((code, case, meta['features'][0]))
        if row[10]=='number':
            dossier_numbers[code]=float(row[12])
        for number, attachment in enumerate(case['attachments']):
            letter = chr(ord('A')+number)
            assert attachment['title'].startswith(letter+' · '), (family, letter)
            width=len(attachment.get('columns', ())) if attachment['style']=='table' else 2
            assert width>=2 and len(attachment['rows'])>=2, (family, letter)
            assert all(len(cells)==width and all(cells) for cells in attachment['rows']), (family, letter)
    assert set(dossiers)=={f'F{i:02}' for i in range(1,13)}
    for family, tasks in dossiers.items():
        assert [code for code,_,_ in tasks]==[family+str(i) for i in range(1,7)]
        assert all((case,paper)==tasks[0][1:] for _,case,paper in tasks)
    assert sum(len(tasks[0][1]['attachments']) for tasks in dossiers.values())==39
    assert Counter(tasks[0][2] for tasks in dossiers.values()) == {
        'IT-Arbeitsplatz':4, 'Digitales Geschäftsmodell':4, 'Kaufmännische Unterstützung':4,
    }
    reference_dossier_numbers = {
        'F012': 2**5-2-(4+4+4)-8, 'F013':16-(3+4+8),
        'F022':5*790+60, 'F023':5*(815-790)+20-60,
        'F031':(4+3+2)-(0+2+1), 'F032':240*6/60*30-180, 'F033':2160/(240*6/60*30-180),
        'F042':20+4-2+3-1, 'F043':(8+9+10)/(160+90+250)*100,
        'F052':round(12*220*.95*.98+48,2), 'F053':round(12*215*.96*.99+24,2), 'F055':12-2,
        'F061':47-25, 'F062':1760/(47-25), 'F064':90*(47-27)-1760,
        'F065':100*(47-25)-90*(47-27),
        'F071':1200+6*60, 'F072':12000//(1200+6*60), 'F074':1.2e6/100/60,
        'F081':sum(w*x for w,x in zip((.3,.4,.2,.1),(6,9,8,7))), 'F082':20*(90-60)/1000*8*220*.3,
        'F091':480/8000*100, 'F092':12*39-.04*10800, 'F093':12+9,
        'F101':(900*.8*4+600*.5*6)/60, 'F102':(900*.8*4+600*.5*6)/60*36-650, 'F104':(900*.8+600*.5)*5/100,
        'F111':(18000-1800)/3, 'F112':120/(120+180)*100, 'F113':18000*(1+.04*3)+36*50-1800,
        'F114':18000*(1+.04*3)+36*50-1800-36*540,
        'F121':25*8+75, 'F122':360/(6000/((500+300)/2)), 'F124':7140*.98,
    }
    assert dossier_numbers.keys()==reference_dossier_numbers.keys()
    for code,value in dossier_numbers.items():
        assert isclose(value,reference_dossier_numbers[code]), code
    src = (root / 'app/src/main/java/de/ambivalenton/allgorithmus/Modules.kt').read_text(encoding='utf8')
    for module, name, topic in [ln[1:].split('|') for ln in (root/'tools/offices.txt').read_text(encoding='utf8').splitlines() if ln.startswith('@')][:30]:
        assert f'Rival("{name}","{topic}","{module}"' in src, name
    print(len(set(r[7] for r in rows)), 'families,', len(set(r[6] for r in rows)), 'skills')


assert next_release(['allgorithmus-1.0.2','allgorithmus-1.0.10']) == (1000, '1.1')
assert next_release(['vorschau-6']) == (1000, '1.1')
assert next_release(['allgorithmus-1.1', 'allgorithmus-1.0.10']) == (1001, '1.1.1')
assert next_release(['allgorithmus-1.1.1', 'allgorithmus-1.1']) == (1002, '1.1.2')
assert next_release(['allgorithmus-1.1.7']) == (1008, '1.1.8')
assert next_release(['allgorithmus-1.1.8']) == (1009, '1.1.8.1')
assert next_release(['allgorithmus-1.1.8.1', 'allgorithmus-1.1.8']) == (1010, '1.1.9')
assert next_release(['allgorithmus-1.1.8.1']) == (1010, '1.1.9')
assert next_release(['allgorithmus-1.1.9']) == (1011, '1.1.10')
assert next_release(['allgorithmus-1.1.9.6', 'allgorithmus-1.1.10']) == (2000, '1.2')
assert next_release(['allgorithmus-1.1.9.7', 'allgorithmus-1.1.10']) == (2000, '1.2')
assert next_release(['allgorithmus-1.2.0.15', 'allgorithmus-1.2.0.9', 'allgorithmus-1.2', 'allgorithmus-1.1.10']) == (2100, '1.2.1')
assert next_release(['allgorithmus-1.2.1', 'allgorithmus-1.2.0.14', 'allgorithmus-1.2']) == (2101, '1.2.1.1')
assert next_release(['allgorithmus-1.2.1.10', 'allgorithmus-1.2.1.9', 'allgorithmus-1.2.1', 'allgorithmus-1.2']) == (2111, '1.2.1.11')
assert next_release(['allgorithmus-1.1.999']) == (2001, '1.2')
from release_notes import section
assert section('## 1.2\n\n- b\n\n## 1.1\n\n- a\n', '1.1') == '- a' and section('## 1.1\n- a', '1.1.1') is None
assert next_release(['allgorithmus-1.1.0']) == (1001, '1.1.1')
cli = argparse.ArgumentParser(description=__doc__)
cli.add_argument('apk', nargs='?', type=Path)
cli.add_argument('--empty', action='store_true')
args = cli.parse_args()
verify_score()
with tempfile.TemporaryDirectory() as work:
    fresh = Path(work) / 'new.db'
    build(fresh)
    rows = snapshot(fresh)
    check(rows)
    if args.apk:
        with zipfile.ZipFile(args.apk) as archive:
            assert archive.testzip() is None
            assert 'assets/catalog.sql' in archive.namelist()
            verify_audio(archive)
            if args.empty:
                assert 'assets/sample.db' not in archive.namelist()
            else:
                assert archive.namelist().count('assets/sample.db') == 1
                output = Path(work) / 'apk.db'
                output.write_bytes(archive.read('assets/sample.db'))
                assert rows == snapshot(output), 'APK catalog differs from source'
            print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
