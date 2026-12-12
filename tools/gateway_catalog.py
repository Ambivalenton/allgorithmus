"""Read-only projection for a quiz catalog. No network service or credentials required."""
import argparse
import base64
import hashlib
import json
from pathlib import Path
import sqlite3


def pack(db):
    db.row_factory = sqlite3.Row
    cards = []
    rich = db.execute("SELECT 1 FROM sqlite_master WHERE type='table' AND name='assessment'").fetchone()
    for row in db.execute("""SELECT c.*,l.document,l.subject,l.topic FROM cards c
        JOIN lessons l ON l.id=c.job WHERE c.state='approved'
        ORDER BY c.changed DESC,c.rowid LIMIT 3000"""):
        item = dict(row)
        key = (item['id'],)
        extra = db.execute("SELECT * FROM assessment WHERE card=?", key).fetchone() if rich else None
        if extra:
            item.update({k: extra[k] for k in ('format','difficulty','explanation','unit','tolerance')})
            options = db.execute("SELECT * FROM choices WHERE card=? ORDER BY position", key).fetchall()
            item['options'] = [o['label'] for o in options]
            item['correct'] = [i for i, o in enumerate(options) if o['correct']]
            item['accepted_answers'] = [r[0] for r in db.execute(
                "SELECT value FROM accepted_answers WHERE card=? ORDER BY value", key)]
            item['key_points'] = []
            for point in db.execute("SELECT * FROM key_points WHERE card=? ORDER BY position", key):
                terms = [v[0] for v in db.execute(
                    "SELECT value FROM point_terms WHERE card=? AND position=? ORDER BY value",
                    (item['id'], point['position']))]
                item['key_points'].append(dict(label=point['label'], terms=terms))
        cards.append(item)
    data = json.dumps(dict(schema=1, cards=cards), ensure_ascii=False, separators=(',', ':')).encode()
    return dict(sha256=hashlib.sha256(data).hexdigest(), data=base64.b64encode(data).decode())


if __name__ == '__main__':
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument('database', type=Path)
    args = cli.parse_args()
    with sqlite3.connect(args.database.resolve().as_uri() + '?mode=ro', uri=True) as db:
        db.execute('BEGIN')
        print(json.dumps(pack(db)))
