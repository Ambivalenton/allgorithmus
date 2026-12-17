"""Validate the full shipped bank, release progression and detachable APK."""
import argparse
import json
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


def snapshot(path):
    with sqlite3.connect(path) as db:
        assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
        return db.execute('SELECT * FROM exercise ORDER BY id').fetchall()


def check(rows):
    assert len(rows) == len(set(r[0] for r in rows)) == len(set(r[11] for r in rows)) == 5640
    assert {r[4] for r in rows} == set(range(1, 13))
    assert len({r[3] for r in rows}) == 50
    assert len({r[6] for r in rows}) > 600
    assert Counter(row[10] for row in rows) == dict(single=3094, multi=854, term=564, number=564, text=564)
    transfer_rows = [r for r in rows if re.fullmatch(r'[A-Z]\d\d-Y\d+', r[0])]
    authored = dict(line.split('|', 1) for line in (root/'tools/transfer_cases.txt').read_text(encoding='utf8').splitlines())
    assert len(transfer_rows) == 600
    assert {r[0]:r[11] for r in transfer_rows if r[0] in authored} == authored
    assert len(authored) == 166
    assert all(not re.search(r'Im Handbuch wurde .* eingetragen', r[11], re.I) for r in rows)
    cases = {}
    counts = Counter()
    pairs = set()
    for row in rows:
        code, area, topic, module, field, exam, skill, family, task, level, kind, prompt, solution, why, details, origin = row
        assert all([area, topic, module, field, exam, skill, family, task, prompt, solution, origin]), code
        assert level in (1, 2, 3) and (why or kind == 'text'), code
        data = json.loads(details)
        if re.fullmatch(r'[A-Z]\d\d-Y\d+', code):
            for alias in data['criteria'][0]:
                assert not re.search(r'(?<!\w)' + re.escape(alias) + r'(?!\w)', prompt, re.I), (code, alias)
        counts[area,kind] += 1
        assert why.strip() and data['features'][0] in ('IT-Arbeitsplatz','Digitales Geschäftsmodell',
            'Kaufmännische Unterstützung','Digitale Prozesse','Wirtschaft und Soziales'), code
        if exam=='AP1':
            assert not re.search(r'\b(SQL|RAID|Struktogramm)\b',prompt+solution+details+why,re.I),code
        if code.startswith('E'):
            cases.setdefault(family,[]).append(code[-1])
            if int(code[-1])<6:
                assert 'Anlage ·' in prompt and module=='C02' and field==8, code
        if kind=='term' and len(solution)>4:
            assert solution.casefold() not in prompt.casefold(),code
        if 'beiden Notizen' in prompt:
            pair=(prompt.splitlines()[1][4:], prompt.splitlines()[2][4:])
            signature=tuple(sorted(pair))
            assert signature not in pairs, code
            pairs.add(signature)
        if kind in ('multi', 'single'):
            assert ' · '.join(data['options'][i] for i in data['right']) == solution, code
            assert len(data['criteria']) == len(data['right']), code
            assert all(data['criteria']), code
        elif kind == 'number':
            assert float(solution) == float(solution), code
        elif kind == 'term':
            assert prompt.count('___') == 1 and solution in data['aliases'], code
        else:
            assert kind == 'text' and data['criteria'], code
    assert len(cases)==18 and all(stages==list('0123456789') for stages in cases.values())
    for area in {row[1] for row in rows}:
        for kind in ('single','multi','term','number'):
            assert counts[area,kind]>=5,(area,kind)
    # Independent reference calculations for the new cases, kept apart from their authoring file.
    values=[117/180*100,36*8000/80/60,12*25*1600/1000*.32,4*240/60*30-150,
            (125000-113750)/125000*100,82+51-120]
    assert [float(r[12]) for r in rows if r[0].startswith('J') and r[10]=='number']==values
    assert [float(r[12]) for r in rows if r[0].startswith("H") and r[10]=="number"]==[2600-690-120,12000/80000*100,80/100*100,1024*768*24/8/1024]
    exhibits=[r for r in rows if 'figure' in json.loads(r[14])]
    assert len(exhibits)==42 and len(set(r[7] for r in exhibits))==21
    for row in exhibits:
        fig=json.loads(row[14])['figure']
        assert fig['style'] in ('grid','clock','fork','bars','chain')
        assert all(len(pair)==2 and all(pair) for pair in fig['rows'])
        if fig['style']=='fork': assert len(fig['rows'])==4
        if fig['style']=='bars': assert all(int(pair[1])>0 for pair in fig['rows'])
    assert [int(r[12]) for r in exhibits if r[10]=='number']==[
        5-3,1+5+6,750*8//100,(90+30+10)*1500//1000,75-60,2**5-4,
        (42-12)*100//60,(4+5+5+6+40)//5,1680//(840-480-120),12+18,
        6000*100//400,2000*90*98//10000+70,70-60,60*100//200]
    src = (root / 'app/src/main/java/de/tomczyk/lunaut/Space.kt').read_text(encoding='utf8')
    for module, name, topic in [ln[1:].split('|') for ln in (root/'tools/offices.txt').read_text(encoding='utf8').splitlines() if ln.startswith('@')][:30]:
        assert f'Rival("{name}","{topic}","{module}"' in src, name
    print(len(set(r[7] for r in rows)), 'families,', len(set(r[6] for r in rows)), 'skills')


assert next_release(['lunaut-1.0.2','learnaut-1.0.3']) == (4, '1.0.4')
assert next_release(['vorschau-6']) == (0, '1.0')
assert next_release(['lunaut-1.0']) == (1, '1.0.1')
assert next_release(['lunaut-1.0.9', 'lunaut-1.0']) == (10, '1.1')
assert next_release(['lunaut-1.1']) == (11, '1.1.1')
cli = argparse.ArgumentParser(description=__doc__)
cli.add_argument('apk', nargs='?', type=Path)
cli.add_argument('--empty', action='store_true')
args = cli.parse_args()
with tempfile.TemporaryDirectory() as work:
    fresh = Path(work) / 'new.db'
    build(fresh)
    rows = snapshot(fresh)
    check(rows)
    if args.apk:
        with zipfile.ZipFile(args.apk) as archive:
            assert archive.testzip() is None
            assert 'assets/catalog.sql' in archive.namelist()
            # Resource optimization may rename the files, so verify their actual PCM format.
            tracks=[x for x in archive.namelist() if x.endswith('.wav')]
            assert len(tracks)==41, tracks
            lengths=[]
            assert len({archive.getinfo(t).CRC for t in tracks})==41
            for name in tracks:
                assert archive.getinfo(name).compress_type==zipfile.ZIP_STORED
                with wave.open(io.BytesIO(archive.read(name))) as clip:
                    assert (clip.getnchannels(),clip.getsampwidth(),clip.getframerate())==(1,2,22050)
                    lengths.append(clip.getnframes()/clip.getframerate())
                    assert any(clip.readframes(4410))
            assert 45<max(lengths)<46 and sum(0<x<1.3 for x in lengths)==9
            assert sum(11<x<20 for x in lengths)==31
            print('PCM verified: orbit, 30 rivals, singularity and nine cues')
            if args.empty:
                assert 'assets/sample.db' not in archive.namelist()
            else:
                assert archive.namelist().count('assets/sample.db') == 1
                output = Path(work) / 'apk.db'
                output.write_bytes(archive.read('assets/sample.db'))
                assert rows == snapshot(output), 'APK catalog differs from source'
            print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
