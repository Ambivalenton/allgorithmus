"""Compile the detachable SQLite database. Codes, not row numbers, identify learning histories."""
import json
from workshop import workshop, transfer, tenders
import re
import pathlib

import sqlite3
import sys

from collections import Counter
from calculations import practice
from figures import add_figures, add_diagrams
from exam_practice import add_exam_practice
from dossiers import add_dossiers
from glossary import add_glossary
from bundles import add_bundles
from syllabus import add_syllabus
from wording import load_scenarios, term_feedback
from variants import add_variants
from quickfire import add_truths, add_rush
from words import add_words
from overlaps import load as load_overlaps, clean

root = pathlib.Path(__file__).resolve().parents[1]
output = root / 'app/build/generated/catalog/sample.db'


def lines(name):
    return (root / 'tools' / name).read_text(encoding='utf8').splitlines()


def table(name):
    """CODE|text lines; '#' starts a comment. Used for hand-written feedback and retired codes."""
    rows = [row.split('|', 1) for row in lines(name) if row.strip() and not row.startswith('#')]
    codes = [code for code, _ in rows]
    assert len(codes) == len(set(codes)), name
    return dict(rows)


def build(target):
    prompts, formats, units = set(), Counter(), {}
    # These tags affect initial difficulty and gap analysis. A longer scenario or a SQL
    # wildcard must not silently change the learning model. Check each declared ID once.
    tags = {'mehrstufig': set(), 'Prozent': set()}
    for line in lines('learning_tags.txt'):
        if line and not line.startswith('#'):
            label, ids = line.split('|')
            for code in ids.split():
                assert code not in tags[label], (label, code)
                tags[label].add(code)
    # Hand-written explanations for every option of older choice items, in stored option order.
    feedback = {code: text.split('~') for code, text in table('feedback.txt').items()}
    # Items that repeat another item of the catalog without adding a new thinking step.
    retired = table('retired.txt')
    assert not feedback.keys() & retired.keys()
    dropped = set()
    with sqlite3.connect(target) as db:
        db.execute('PRAGMA foreign_keys=ON')
        db.executescript((root / 'app/src/main/assets/catalog.sql').read_text(encoding='utf8'))

        catalog = {row[1:4]: tuple(row[5:].split('|')) for row in lines('kdm.txt') if row.startswith('@')}
        bridge = dict(Dienste='A08', Adressierung='A07', Transport='A06', Topologie='A06',
                      Modellierung='A14', SQL='B06', Transaktionen='B08',
                      Hardware='A01', Betrieb='A03', Speicher='A01', Kosten='C06', Finanzen='C07',
                      Beschaffung='C01', Markt='W03', Arbeitswelt='W02', Konjunktur='W03',
                      Prozesse='B02', Planung='D01', Agilität='D03')

        def add(code, module, fmt, level, prompt, answer, why='', unit='', tol=0,
                choices=(), groups=(), aliases=(), version=1, ref=None, figure=None, takes=(),
                pattern="", option_feedback=(), family_override=None, dossier=None):
            if code in retired:
                dropped.add(code)
                return
            if choices and not option_feedback and code in feedback:
                option_feedback = feedback.pop(code)
            subject, topic, area = module
            assert prompt and len(prompt)<=680 and prompt not in prompts, (code,prompt)
            assert answer and why or fmt=='text'
            prompts.add(prompt)
            formats[fmt]+=1
            module_id=next((k for k,v in units.items() if v==module), None)
            if code.startswith('K') and len(code)==4: module_id=office_tag
            if re.fullmatch('[JH][0-9]{3}',code): module_id=practice_tag
            if re.fullmatch('E[0-9]{2}[0-5]',code):
                module_id='C02'
                subject, topic, area=catalog[module_id]
            if ref: module_id=ref
            if area=='Grundlagen':
                module_id='B13' if subject=='BWL' and topic=='Markt' else bridge[topic]
                subject, _, area = catalog[module_id]
                if 'RAID' in prompt:
                    module_id='C10'
                    subject, _, area = catalog[module_id]
            field=re.search(r'LF (\d+)',area)
            exam=area.split(' · ')[0] if field else 'Ergänzung'
            activity={'text':'begründen','number':'berechnen','term':'ergänzen','multi':'unterscheiden','truth':'beurteilen'}.get(fmt,'zuordnen')
            family=code
            skill=(module_id or subject)+'.'+topic
            if re.fullmatch(r'P\d{3}[A-Z]',code):
                activity={'S':'vergleichen','T':'verteilen','V':'fortschreiben','Z':'berechnen'}[code[-1]]
                family=code[:3]
                skill='fall.'+code[:3]+'.'+activity
            elif re.fullmatch(r'E\d{3}',code):
                family=code[:3]
                skill=(module_id or subject)+'.'+['Pflicht','Rate','Laufzeit','Nutzwert','Differenz','Budget','Begriff','Anwendung','Lücke','Argument'][int(code[-1])]
                if int(code[-1])<6: activity='Angebote prüfen'
            elif '-' in code:
                prefix,detail=code.split('-',1)
                family=prefix+'.'+str(int(detail[1:]))
                if detail[0] in 'GVFLHYXU': skill=family
                if detail[0] in 'MT': family=code
                if detail[0]=='Y': activity='anwenden'
                if detail[0] in 'GV': activity='benennen'
            elif code in ('K000','K002','K300','K301','K302','K303','K312'):
                skill='bwl.bezugskalkulation.basis'
                family=code[:3] if code.startswith('K0') else code
            if fmt=='term': assert prompt.count('___')==1 and aliases
            if choices and fmt!='truth':
                assert len(choices)==4 and len(set(choices))==4
                assert len(groups)==(1 if fmt=='single' else 2)
                assert [v for v in choices if v in [g[0] for g in groups]]==[g[0] for g in groups]
            if exam=='AP2':
                paper='Kaufmännische Unterstützung' if module_id.startswith('C') and module_id not in ('C10',) else 'Digitales Geschäftsmodell'
            else:
                paper={'AP1':'IT-Arbeitsplatz','WiSo':'Wirtschaft und Soziales','Projekt':'Digitale Prozesse'}[exam]
            details=dict(options=choices,right=[choices.index(g[0]) for g in groups] if choices else [],
                aliases=aliases,criteria=groups,unit=unit,tolerance=float(tol),
                features=[paper]+[k for k,yes in {'mehrstufig':code in tags['mehrstufig'],'Fallakte':code.startswith(('K31','E')), 'Anlage':'Anlage ·' in prompt,
                    'Einheiten':unit in ('s','kWh','Mbit/s','MB','GB','min'),'Praxisfall':code.startswith(('K','P')) or '-X' in code or '-Y' in code,
                    'Prozent':code in tags['Prozent'], 'Belegauswahl':code in ('K000','K300','K301','K312')}.items() if yes])
            if pattern:
                details['pattern'] = pattern
            if takes:
                assert fmt == 'number'
                details['takes'] = takes
            if option_feedback:
                assert len(option_feedback) == len(choices)
                details['optionFeedback'] = option_feedback
            if dossier:
                assert family_override and dossier['attachments']
                details['dossier'] = dossier
                details['features'].extend(['Fallakte','Anlage','Praxisfall'])
            if figure:
                family=code[:3]
                details['figure']=figure
                details['features'].extend(['Schaubild','Praxisfall'])
            if family_override:
                family = family_override
            db.execute("INSERT INTO exercise VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                (code,subject,topic,module_id or '',int(field[1]) if field else 0,exam,skill,family,activity,int(level),
                 fmt,prompt,answer,why,json.dumps(details,ensure_ascii=False,separators=(',',':')),area))

        for row in lines('questions.txt'):
            if row.startswith('@'):
                subject = row[1:]
                continue
            code, topic, level, prompt, solution, *rest = row.split('|')
            n = int(code[1:])
            args = code, (subject,topic,'Grundlagen'), int(level)
            def original(fmt, answer, *other, **kwargs):
                # P01 to P20 would otherwise share a family code with the calculation cases P00 to P29.
                family = 'Grundlagen.'+code if code.startswith('P') else None
                add(args[0], args[1], fmt, args[2], prompt, answer, *other, version=2, family_override=family, **kwargs)
            if n <= 10:
                aliases = solution.split(',')
                original('term', aliases[0], rest[0], aliases=aliases)
            elif n <= 17:
                labels = rest[0].split('~')
                right = [labels[int(i)] for i in solution.split(',')]
                groups = [part.split(',') for part in rest[2].split('~')] if len(rest)>2 else [[v] for v in right]
                original('single' if len(right)==1 else 'multi', ' · '.join(right), rest[1],
                         choices=labels, groups=groups)
            elif n <= 19:
                original('text', solution, groups=[v.split(',') for v in rest[0].split('~')])
            else:
                tol, unit, why = rest
                original('number', solution, why, unit, tol)

        briefs = {key: (prompt, example) for key,prompt,example in
                  (entry.split('|') for entry in lines('cases.txt'))}
        assert len(briefs)==100
        blanks = {tag: variants for tag,*variants in (r.split('|') for r in lines('gaps.txt'))}
        transfer_cases = dict(line.split('|', 1) for line in lines('transfer_cases.txt'))
        labels = {}
        for row in lines('kdm.txt'):
            if row.startswith('@'):
                current = labels.setdefault(row[1:4], [])
            elif not row.startswith('!'):
                current.append(row.split('|')[0].split(','))
        scenarios = load_scenarios()
        overlaps = load_overlaps(labels)
        assert len(transfer_cases) == 166
        for row in lines('kdm.txt'):
            if row.startswith('@'):
                tag, subject, topic, area = row[1:].split('|')
                assert tag not in units
                units[tag] = module = (subject, topic, area)
                concepts = []
            elif not row.startswith('!'):
                variants, meaning, situation = row.split('|')
                concepts.append((variants.split(','), meaning, situation))
            else:
                assert len(concepts) == 12
                names = [entry[0][0] for entry in concepts]
                assert len(set(names)) == len(names)
                def choose(suffix, targets, level, question):
                    import random
                    # Stable distractors from the same topic. Android reshuffles on each new session.
                    rng = random.Random(tag+suffix)
                    others = rng.sample([i for i in range(12) if i not in targets], 4-len(targets))
                    others = clean(tag, overlaps, targets, others, tag+suffix+'-clean')
                    order = sorted(targets + others)
                    correct = [concepts[i][0] for i in order if i in targets]
                    why = '\n\n'.join(term_feedback(concepts[i]) for i in targets)
                    pattern = 'definition'
                    add(tag+suffix,module,'single' if len(targets)==1 else 'multi',level,question,
                        ' · '.join(v[0] for v in correct),why,choices=[names[i] for i in order],groups=correct,
                        pattern=pattern, option_feedback=[term_feedback(concepts[i], example=False)
                                                          for i in order])

                indices = [0,3,7,10] if tag in ('A01','A02') else [2,6,11]
                teach, scenes, couples = scenarios.pop(tag)
                assert list(scenes) == names, tag
                transfer(add,tag,module,concepts,transfer_cases,overlaps,scenes,couples,gapped=indices)
                # One short, independently authored recognition task per term.
                for i, name in enumerate(names):
                    choose(f'-G{i:02}',[i],1,scenes[name].question)
                for i,prompt in zip(indices,blanks.pop(tag),strict=True):
                    aliases, meaning, case = concepts[i]
                    add(f'{tag}-L{i}',module,'term',2,prompt,aliases[0],term_feedback(concepts[i]),aliases=aliases)
                # Creative briefs. Three workplace decisions plus one teach-back exercise.
                prompt, answer, criteria = row[1:].split('|')
                groups = [part.split(',') for part in criteria.split('~')]
                add(tag+'-T0',module,'text',3,prompt,answer,groups=[[v[0]]+v for v in groups])
                i,j = 0,1
                a,b = names[i], names[j]
                x,y = concepts[i], concepts[j]
                prompt = teach
                answer = '\n'.join(v[2]+' → '+v[0][0]+' – '+v[1]+'.' for v in (x,y))
                def keywords(v):
                    words = re.findall(r'[^\W\d_]+',v[1])
                    stop = 'einer eines einem dieses ohne welche werden wurde einem durch einen zwischen diese soll sollen bevor sowie welche einer einem steht allen eigene'.split()
                    return [v[0][0]]+[w for w in words if len(w)>=4 and w.lower() not in stop and w not in v[0]]+[v[1]]
                add(tag+'-T1',module,'text',3,prompt,answer,groups=[keywords(x),keywords(y)])
                for idx,letter in enumerate('ab',2):
                    prompt, marked = briefs.pop(tag+letter)
                    targets = re.findall(r'\[([^]]+)\]',marked)
                    assert len(targets)==2,(tag,letter)
                    answer = marked.replace('[','').replace(']','')
                    add(tag+f'-T{idx}',module,'text',3,prompt,answer,groups=[[v,v] for v in targets])
        assert not briefs and not blanks and not transfer_cases and not scenarios
        # Two number sets per formula: one to learn, one to check. Each formula is its own family.
        # Every task also carries further sets, so the numbers change each time it comes up.
        for i,(tag,unit,prompt,result,steps,level,variant,first,takes) in enumerate(practice()):
            if variant<2:
                add(f'R{i+1:03}',units[tag],'number',level,prompt,result,steps,unit,family_override=f'R{first+1:03}',takes=takes)
        # Versioned, ordered three-stage encounters and independent transfer exercises.
        group = -1
        for line in lines("offices.txt"):
            if line.startswith('@'):
                tag, name, topic = line[1:].split('|')
                office_tag=tag
                subject, _, area = units[tag]
                module = (subject, topic, area + ' · ' + name)
                if name != 'Sperrmüll digital' or group < 31:
                    group += 1
                    step = 0
                continue
            level, question, target, *other = line.split('|')
            code = f'K{group:02}{step}'
            step += 1
            if target.startswith('#'):
                unit, explanation = other
                add(code,module,'number',level,question,target[1:],explanation,unit)
            elif target.startswith('_'):
                accepted = target[1:].split('~')
                add(code,module,'term',level,question,accepted[0],other[0],aliases=accepted)
            elif target.startswith('!'):
                points = other[0].split('~')
                add(code,module,'text',level,question,target[1:],groups=[[a,a] for a in points])
            else:
                aliases = target.split('~')
                add(code,module,'single',level,question,aliases[0],other[-1],
                    choices=[aliases[0]] + other[:-1],groups=[aliases])
        assert group==31 and step==6
        workshop(add,units)
        tenders(add,units,lines('tenders.txt'))
        for prefix,name in [('J','practice_101.txt'),('H','fieldwork.txt')]:
            for index,line in enumerate(lines(name)):
                practice_tag, topic, level, prompt, answer, *other=line.split('|')
                subject, _, area=units[practice_tag]
                item=(f'{prefix}{index:03}',(subject,topic,area))
                if answer.startswith('#'):
                    unit,why=other
                    add(*item,'number',level,prompt,answer[1:],why,unit)
                elif answer.startswith('_'):
                    alternatives=answer[1:].split('~')
                    add(*item,'term',level,prompt,alternatives[0],other[0],aliases=alternatives)
                elif answer.startswith('!'):
                    add(*item,'text',level,prompt,answer[1:],other[1],groups=[v.split(',') for v in other[0].split('~')])
                else:
                    variants=answer.split('~')
                    add(*item,'single',level,prompt,variants[0],other[-1],choices=[variants[0]]+other[:3],groups=[variants])
        add_figures(add, units)
        add_diagrams(add, units)
        add_variants(add, units)
        add_truths(add, units)
        add_rush(db, units)
        add_words(db, units)
        added = (add_exam_practice(add, units) + add_dossiers(add, units) + add_syllabus(add, units)
                 + add_glossary(add, units, labels))
        add_bundles(db)
        assert dropped == retired.keys(), retired.keys() - dropped
        assert not feedback, sorted(feedback)
        assert len(units)==50 and formats == Counter(single=1211, multi=611, text=512, term=412, number=299, truth=300) + added, formats
        shipped = {r[0] for r in db.execute('SELECT id FROM exercise')}
        for label, ids in tags.items():
            assert ids <= shipped, (label, ids - shipped)
        assert not db.execute("PRAGMA foreign_key_check").fetchall()
        assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
        print(len(prompts), formats)
    db.close()


if __name__ == '__main__':
    dest = pathlib.Path(sys.argv[1]) if len(sys.argv)>1 else output
    dest.parent.mkdir(exist_ok=True, parents=True)
    tmp = dest.with_suffix('.tmp')
    tmp.unlink(missing_ok=True)
    build(tmp)
    tmp.replace(dest)
