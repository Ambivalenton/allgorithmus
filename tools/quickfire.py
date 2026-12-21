"""The two quick question types: statements to judge (truth.txt) and rapid two-answer questions (blitz.txt)."""
from collections import Counter
from pathlib import Path

SOURCE = Path(__file__).parent


def rows(name):
    for line in (SOURCE / name).read_text(encoding='utf8').splitlines():
        if line.strip() and not line.startswith('#'):
            yield line.strip()


def add_truths(add, units):
    balance = {}
    for i, row in enumerate(rows('truth.txt')):
        tag, verdict, statement, why = row.split('|')
        assert verdict in 'WF' and len(verdict) == 1, row
        answer = 'Wahr' if verdict == 'W' else 'Falsch'
        balance.setdefault(tag, Counter())[answer] += 1
        add(f'T{i+1:03}', units[tag], 'truth', 1, statement, answer, why,
            choices=['Wahr', 'Falsch'], groups=[[answer]], ref=tag)
    # Guessing one side never pays off: every topic has as many true as false statements.
    assert balance.keys() == units.keys() and all(c['Wahr'] == c['Falsch'] >= 3 for c in balance.values()), balance


def rush():
    """(subject, prompt, right, wrong) for every line `A|B|clues for A;…|clues for B;…`."""
    questions, subject = [], None
    for row in rows('blitz.txt'):
        if row.startswith('@'):
            subject = row[1:]
            continue
        left, right, for_left, for_right = row.split('|')
        for answer, other, clues in ((left, right, for_left), (right, left, for_right)):
            questions += [(subject, clue.strip(), answer, other) for clue in clues.split(';')]
    return questions


def add_rush(db, units):
    questions = rush()
    subjects = {unit[0] for unit in units.values()}
    count = Counter(subject for subject, *_ in questions)
    assert count.keys() == subjects and min(count.values()) >= 200, count
    seen = set()
    for subject, prompt, right, wrong in questions:
        # Ten seconds are short: a question fits on two lines, an answer on one button.
        assert 0 < len(prompt) <= 80 and 0 < len(right) <= 32 and right != wrong, prompt
        # The same clue with both answers swapped would contradict itself.
        assert (subject, prompt, right, wrong) not in seen and (subject, prompt, wrong, right) not in seen, prompt
        assert len(right) < 4 or right.casefold() not in prompt.casefold(), (prompt, right)
        seen.add((subject, prompt, right, wrong))
    db.executemany('INSERT INTO rush VALUES(?,?,?,?)', questions)
    print(len(questions), 'rush', min(count.values()))
