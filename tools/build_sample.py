"""Compile the detachable SQLite database. Codes, not row numbers, identify learning histories."""
import hashlib
import re
import pathlib
import random
import sqlite3
import sys
import uuid
from collections import Counter
from calculations import practice

root = pathlib.Path(__file__).resolve().parents[1]
output = root / 'app/build/generated/catalog/sample.db'


def uid(label):
    return str(uuid.UUID(bytes=hashlib.sha256(('lernwelle-demo/' + label).encode()).digest()[:16], version=4))


def lines(name):
    return (root / 'tools' / name).read_text(encoding='utf8').splitlines()


def build(target):
    prompts, formats, units = set(), Counter(), {}
    with sqlite3.connect(target) as db:
        db.execute('PRAGMA foreign_keys=ON')
        db.executescript((root / 'app/src/main/assets/catalog.sql').read_text(encoding='utf8'))

        def add(code, module, fmt, level, prompt, answer, why='', unit='', tol=0,
                choices=(), groups=(), aliases=(), version=1):
            subject, topic, area = module
            card, job = uid(code), uid(subject + '/' + topic)
            assert prompt and len(prompt) <= 400 and prompt not in prompts, (code, prompt)
            prompts.add(prompt)
            assert answer and 1 <= int(level) <= 5
            db.execute("INSERT OR IGNORE INTO lessons VALUES(?,?,?,?,'done',0,'','')",
                       (job, area, subject, topic))
            term = fmt == 'term'
            db.execute("INSERT INTO cards VALUES(?,?,?,?,?,?,?,'approved',0)",
                       (card, job, 'term' if term else 'quiz', answer if term else prompt,
                        prompt if term else answer, area + ' · ' + code, version))
            db.execute("INSERT INTO assessment VALUES(?,?,?,?,?,?)",
                       (card, fmt, int(level), why, unit, float(tol)))
            formats[fmt] += 1
            if term:
                assert prompt.count('___') == 1 and aliases and aliases[0] == answer
                db.executemany('INSERT INTO accepted_answers VALUES(?,?)', [(card,a) for a in aliases])
            if choices:
                assert len(choices) == 4 and len(groups) == (1 if fmt == 'single' else 2)
                assert [v for v in choices if v in [g[0] for g in groups]] == [g[0] for g in groups]
                db.executemany('INSERT INTO choices VALUES(?,?,?,?)',
                               [(card, i, v, v in [g[0] for g in groups]) for i,v in enumerate(choices)])
            for i, group in enumerate(groups):
                name, terms = group[0], group[1:] if fmt == 'text' else group
                assert name and all(terms) and terms
                db.execute('INSERT INTO key_points VALUES(?,?,?)', (card, i, name))
                db.executemany('INSERT INTO point_terms VALUES(?,?,?)',
                               [(card, i, v) for v in dict.fromkeys(terms)])

        for row in lines('questions.txt'):
            if row.startswith('@'):
                subject = row[1:]
                continue
            code, topic, level, prompt, solution, *rest = row.split('|')
            n = int(code[1:])
            args = code, (subject,topic,'Grundlagen'), int(level)
            def original(fmt, answer, *other, **kwargs):
                add(args[0], args[1], fmt, args[2], prompt, answer, *other, version=2, **kwargs)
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
                    # Stable distractors from the same topic. Android reshuffles on each new session.
                    rng = random.Random(tag+suffix)
                    others = rng.sample([i for i in range(12) if i not in targets], 4-len(targets))
                    order = sorted(targets + others)
                    correct = [concepts[i][0] for i in order if i in targets]
                    if suffix.startswith('-G'):
                        why=concepts[targets[0]][2]
                    elif suffix.startswith('-F'):
                        why=concepts[targets[0]][1][0].upper()+concepts[targets[0]][1][1:]+'.'
                    else:
                        why='\n'.join(names[i]+' – '+concepts[i][1]+'.' for i in targets)
                    add(tag+suffix,module,'single' if len(targets)==1 else 'multi',level,question,
                        ' · '.join(v[0] for v in correct),why,choices=[names[i] for i in order],groups=correct)

                for i,(aliases,meaning,case) in enumerate(concepts):
                    start = ('Was ist gesucht?', 'Wie lautet der Fachbegriff?',
                             'Was ist hier gemeint?', 'Welcher Begriff passt?')[i%4]
                    choose(f'-G{i:02}',[i],1,start+'\n'+meaning[0].upper()+meaning[1:])
                    question = case if case.endswith('?') else case+' '+(
                        'Welcher Begriff passt?', 'Was ist hier gemeint?', 'Wie heißt das in der Fachsprache?')[i%3]
                    choose(f'-F{i:02}',[i],2,question)
                for i in range(4 if tag.startswith('A') and int(tag[1:])<=8 else 5):
                    a,b = i, i+6
                    choose(f'-M{i}',[a,b],3,'Nenne beide Fachbegriffe.\n1. '+concepts[a][1]+'\n2. '+concepts[b][1])
                indices = [0,3,7,10] if tag in ('A01','A02') else [2,6,11]
                for i,prompt in zip(indices,blanks.pop(tag),strict=True):
                    aliases, meaning, case = concepts[i]
                    add(f'{tag}-L{i}',module,'term',2,prompt,aliases[0],meaning.capitalize()+'. '+case,aliases=aliases)
                # Creative briefs. Three workplace decisions plus one teach-back exercise.
                prompt, answer, criteria = row[1:].split('|')
                groups = [part.split(',') for part in criteria.split('~')]
                add(tag+'-T0',module,'text',3,prompt,answer,groups=[[v[0]]+v for v in groups])
                i,j = 0,1
                a,b = names[i], names[j]
                x,y = concepts[i], concepts[j]
                prompt = f'Erkläre einem neuen Teammitglied „{a}“ und „{b}“ in eigenen Worten. Finde je ein Beispiel.'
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
        assert not briefs and not blanks
        for i,(tag,unit,prompt,result,steps,level) in enumerate(practice()):
            add(f'R{i+1:03}',units[tag],'number',level,prompt,result,steps,unit)
        # Versioned, ordered three-stage encounters and independent transfer exercises.
        group = -1
        for line in lines("offices.txt"):
            if line.startswith('@'):
                tag, name, topic = line[1:].split('|')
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
        assert len(units)==50 and formats == Counter(term=222, single=1300, multi=254, text=222, number=222), formats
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
