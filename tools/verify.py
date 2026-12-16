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
    assert len(rows) == len(set(r[0] for r in rows)) == len(set(r[11] for r in rows)) == 5460
    assert {r[4] for r in rows} == set(range(1, 13))
    assert len({r[3] for r in rows}) == 50
    assert len({r[6] for r in rows}) > 600
    assert Counter(row[10] for row in rows) == dict(single=2968, multi=854, term=546, number=546, text=546)
    cases = {}
    counts = Counter()
    pairs = set()
    for row in rows:
        code, area, topic, module, field, exam, skill, family, task, level, kind, prompt, solution, why, details, origin = row
        assert all([area, topic, module, field, exam, skill, family, task, prompt, solution, origin]), code
        assert level in (1, 2, 3) and (why or kind == 'text'), code
        data = json.loads(details)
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
    src = (root / 'app/src/main/java/de/tomczyk/lunaut/Space.kt').read_text(encoding='utf8')
    for module, name, topic in [ln[1:].split('|') for ln in (root/'tools/offices.txt').read_text(encoding='utf8').splitlines() if ln.startswith('@')][:30]:
        assert f'Rival("{name}","{topic}","{module}"' in src, name
    print(len(set(r[7] for r in rows)), 'families,', len(set(r[6] for r in rows)), 'skills')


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
            assert len(tracks)==10, tracks
            lengths=[]
            for name in tracks:
                assert archive.getinfo(name).compress_type==zipfile.ZIP_STORED
                with wave.open(io.BytesIO(archive.read(name))) as clip:
                    assert (clip.getnchannels(),clip.getsampwidth(),clip.getframerate())==(1,2,22050)
                    lengths.append(clip.getnframes()/clip.getframerate())
                    assert any(clip.readframes(4410))
            assert 45<max(lengths)<46 and sum(0<x<1.3 for x in lengths)==9
            print('PCM verified: original music and nine cues')
            if args.empty:
                assert 'assets/sample.db' not in archive.namelist()
            else:
                assert archive.namelist().count('assets/sample.db') == 1
                output = Path(work) / 'apk.db'
                output.write_bytes(archive.read('assets/sample.db'))
                assert rows == snapshot(output), 'APK catalog differs from source'
            print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
