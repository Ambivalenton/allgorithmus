"""Validate the full shipped bank, release progression and detachable APK."""
import argparse
import json
from pathlib import Path
import sqlite3
import tempfile
import zipfile

from build_sample import build, root
from version import next_release


def snapshot(path):
    with sqlite3.connect(path) as db:
        assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
        return db.execute('SELECT * FROM exercise ORDER BY id').fetchall()


def check(rows):
    assert len(rows) == len(set(r[0] for r in rows)) == len(set(r[11] for r in rows)) == 5400
    assert {r[4] for r in rows} == set(range(1, 13))
    assert len({r[3] for r in rows}) == 50
    assert len({r[6] for r in rows}) > 600
    for row in rows:
        code, area, topic, module, field, exam, skill, family, task, level, kind, prompt, solution, why, details, origin = row
        assert all([area, topic, module, field, exam, skill, family, task, prompt, solution, origin]), code
        assert level in (1, 2, 3) and (why or kind == 'text'), code
        data = json.loads(details)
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
            if args.empty:
                assert 'assets/sample.db' not in archive.namelist()
            else:
                assert archive.namelist().count('assets/sample.db') == 1
                output = Path(work) / 'apk.db'
                output.write_bytes(archive.read('assets/sample.db'))
                assert rows == snapshot(output), 'APK catalog differs from source'
            print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
