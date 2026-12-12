"""Verify the shipped SQLite file, its source and the actual APK."""
import argparse
import json
import sqlite3
import tempfile
import zipfile
from pathlib import Path
from build_sample import build
from gateway_catalog import pack

cli = argparse.ArgumentParser(description=__doc__)
cli.add_argument('apk', nargs='?', type=Path)
cli.add_argument('--empty', action='store_true')
args = cli.parse_args()
with tempfile.TemporaryDirectory() as work:
    fresh = Path(work) / 'new.db'
    build(fresh)
    with sqlite3.connect(fresh) as new:
        snapshot = pack(new)
        assert len(json.dumps(snapshot)) < 6*1024*1024
        assert new.execute('SELECT count(*) FROM cards').fetchone()[0] == 2120
    if args.apk and not args.empty:
        output = Path(work) / 'apk.db'
        with zipfile.ZipFile(args.apk) as archive:
            output.write_bytes(archive.read('assets/sample.db'))
        with sqlite3.connect(output) as old:
            assert old.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
            assert old.execute("PRAGMA foreign_key_check").fetchall() == []
            assert snapshot == pack(old), 'APK catalog differs from source'
if args.apk:
    with zipfile.ZipFile(args.apk) as archive:
        assert archive.testzip() is None
        assert 'assets/catalog.sql' in archive.namelist()
        if args.empty:
            assert 'assets/sample.db' not in archive.namelist()
        else:
            assert archive.namelist().count('assets/sample.db') == 1
        print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
