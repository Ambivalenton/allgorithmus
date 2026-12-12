"""Build the detachable catalog with stable RFC 4122 v4-shaped fixture identifiers."""
import hashlib
import pathlib
import sqlite3
import uuid
from collections import Counter

root = pathlib.Path(__file__).resolve().parents[1]
output = root / 'app/src/sample/assets/sample.db'


def uid(label):
    return str(uuid.UUID(bytes=hashlib.sha256(('lernwelle-demo/' + label).encode()).digest()[:16], version=4))


def build(target):
    with sqlite3.connect(target) as db:
        db.execute('PRAGMA foreign_keys=ON')
        db.executescript((root / 'app/src/main/assets/catalog.sql').read_text(encoding='utf8'))
        ids = set()
        topics = {}
        formats = Counter()
        for row in (root / 'tools/questions.txt').read_text(encoding='utf8').splitlines():
            if row.startswith('@'):
                subject = row[1:]
                continue
            code, topic, level, prompt, solution, *rest = row.split('|')
            assert code not in ids and len(prompt) <= 400 and all(rest)
            ids.add(code)
            key = subject + '/' + topic
            job, card = uid(key), uid(code)
            if job not in topics:
                topics[job] = str(len(topics) + 1)
                db.execute("INSERT INTO lessons VALUES(?,?,?,?,'done',0,'','')",
                           (job, topics[job], subject, topic))
            n = int(code[1:])
            answer, question = solution, prompt
            explanation, unit, tolerance = '', '', 0
            kind = 'quiz'
            if n <= 10:
                fmt, kind = 'term', 'term'
                aliases = solution.split(',')
                question, answer = aliases[0], prompt
                explanation, = rest
            elif n <= 17:
                labels, explanation = rest
                labels = labels.split('~')
                indices = set(map(int, solution.split(',')))
                assert len(labels) == 4 and 0 < len(indices) < 4 and indices <= set(range(4))
                fmt = 'single' if len(indices) == 1 else 'multi'
                answer = ' · '.join(labels[i] for i in sorted(indices))
            elif n <= 19:
                fmt = 'text'
                criteria, = rest
            else:
                fmt = 'number'
                tolerance, unit, explanation = rest
                float(answer)
            db.execute("INSERT INTO cards VALUES(?,?,?,?,?,?,1,'approved',0)",
                       (card, job, kind, question, answer, 'Übungsbestand · ' + code))
            db.execute("INSERT INTO assessment VALUES(?,?,?,?,?,?)",
                       (card, fmt, int(level), explanation, unit, float(tolerance)))
            formats[fmt] += 1
            if fmt in ('single', 'multi'):
                db.executemany('INSERT INTO choices VALUES(?,?,?,?)',
                               [(card, i, name, i in indices) for i, name in enumerate(labels)])
            if fmt == 'term':
                db.executemany('INSERT INTO accepted_answers VALUES(?,?)', [(card, a) for a in aliases])
            if fmt == 'text':
                for i, point in enumerate(criteria.split('~')):
                    name, *terms = point.split(',')
                    assert terms
                    db.execute('INSERT INTO key_points VALUES(?,?,?)', (card, i, name))
                    db.executemany('INSERT INTO point_terms VALUES(?,?,?)', [(card, i, t) for t in terms])
        assert formats == Counter(term=60, single=30, multi=12, text=12, number=6)
        assert not db.execute("PRAGMA foreign_key_check").fetchall()
        assert db.execute('PRAGMA integrity_check').fetchone()[0] == 'ok'
        print(len(ids), formats)
    db.close()


if __name__ == '__main__':
    output.parent.mkdir(exist_ok=True, parents=True)
    tmp = output.with_suffix('.tmp')
    tmp.unlink(missing_ok=True)
    build(tmp)
    tmp.replace(output)
