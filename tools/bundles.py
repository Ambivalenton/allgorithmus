"""Which glossary term a task asks for.

Many tasks ask for the same answer in different words. The learner should only see how many terms there
are, and one round must not ask for the same answer twice. So every task names its terms here: the first
one is the term it belongs to, further ones are answers it gives away as well.

Most tasks name their term by code, solution or topic. The others stand in bundles.txt:

    CODE|Begriff[, Begriff]

CODE is a task or, for calculations in several versions, the family they share. An entry there wins over
the solution and the topic.
"""
import json
import re
from pathlib import Path

SOURCE = Path(__file__).with_name('bundles.txt')
# Tender cases E000 to E175 repeat six questions about four offers.
TENDERS = ('Muss-Kriterium', 'Quantitativer Angebotsvergleich', 'TCO', 'Nutzwertanalyse',
           'Quantitativer Angebotsvergleich')


def norm(text):
    return re.sub(r'[\W_]+', '', re.sub(r'\([^)]*\)', '', text.casefold()))


def load():
    entries = {}
    for number, line in enumerate(SOURCE.read_text(encoding='utf-8').splitlines(), 1):
        if line and not line.startswith('#'):
            code, names = line.split('|')
            assert code not in entries, (number, code)
            entries[code] = names.split(', ')
    return entries


def add_bundles(db):
    rows = db.execute('SELECT id,module,topic,family,kind,prompt,solution,details FROM exercise').fetchall()
    names, families, owners = {}, {}, {}
    for code, module, _, family, _, _, solution, details in rows:
        if '-G' in code:
            assert solution not in names, solution
            names[solution] = families[family] = family
            for alias in [solution, *json.loads(details)['criteria'][0]]:
                known = owners.setdefault(norm(alias), [])
                if (module, family) not in known:
                    known.append((module, family))
    entries = load()
    unknown = {name for terms in entries.values() for name in terms} - names.keys()
    assert not unknown, sorted(unknown)
    used, missing = set(), []

    def find(text, module):
        """The term with this name, preferably from the task's own module. Core terms may share a synonym."""
        found = owners.get(norm(text), []) if norm(text) else []
        return next((family for home, family in found if home == module), found[0][1] if found else None)

    for code, module, topic, family, kind, prompt, solution, details in rows:
        details = json.loads(details)
        listed = family if family in entries else code if code in entries else None
        tender = re.fullmatch(r'E\d\d([0-5])', code)
        answers = [find(group[0], module) for group in details['criteria']] if kind == 'multi' else []
        if family in families:
            terms = [family]
        elif listed:
            used.add(listed)
            terms = [names[name] for name in entries[listed]]
        elif tender:
            slot = int(tender[1])
            budget = re.search(r'Budget|Kostengrenze|höchstens', prompt)
            terms = [names[TENDERS[slot] if slot < 5 else 'Budget' if budget else 'Nutzwertanalyse']]
        elif code.endswith('-T1'):
            # The first transfer case compares the first two terms of its module.
            terms = [f'{module}.0', f'{module}.1']
        else:
            named = find(solution, module) if kind in ('single', 'term') else None
            terms = [named or find(topic, module)]
        terms = list(dict.fromkeys(term for term in [*terms, *answers] if term))
        if not terms:
            missing.append(code)
            continue
        assert all(term in families for term in terms), (code, terms)
        details['terms'] = terms
        db.execute('UPDATE exercise SET details=? WHERE id=?',
                   (json.dumps(details, ensure_ascii=False, separators=(',', ':')), code))
    assert not missing, missing
    assert used == entries.keys(), sorted(entries.keys() - used)
