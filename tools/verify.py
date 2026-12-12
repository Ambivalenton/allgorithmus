"""Verify the shipped SQLite file, its source and the actual APK."""
import argparse
import sqlite3
import tempfile
import zipfile
from pathlib import Path
from build_sample import build, output
from gateway_catalog import pack

cli = argparse.ArgumentParser(description=__doc__)
cli.add_argument('apk', nargs='?', type=Path)
cli.add_argument('--empty', action='store_true')
args = cli.parse_args()
with tempfile.TemporaryDirectory() as work:
    fresh = Path(work) / 'new.db'
    build(fresh)
    with sqlite3.connect(output) as old, sqlite3.connect(fresh) as new:
        assert old.execute("PRAGMA integrity_check").fetchone()[0] == "ok"
        assert old.execute("PRAGMA foreign_key_check").fetchall() == []
        assert pack(new) == pack(old), 'Regenerate the sample database'
if args.apk:
    with zipfile.ZipFile(args.apk) as archive:
        assert archive.testzip() is None
        assert 'assets/catalog.sql' in archive.namelist()
        if args.empty:
            assert 'assets/sample.db' not in archive.namelist()
        else:
            assert archive.read('assets/sample.db') == output.read_bytes()
        print('APK verified', args.apk.name, 'without sample' if args.empty else 'with sample')
