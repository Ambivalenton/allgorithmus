"""The word lists of the two word games: secret words (codewort.txt) and everything the letter yard accepts."""
import re
from collections import Counter
from pathlib import Path

SOURCE = Path(__file__).parent
SHORTEST, LONGEST = 3, 9


def rows(name):
    for line in (SOURCE / name).read_text(encoding='utf8').splitlines():
        if line.strip() and not line.startswith('#'):
            yield line.strip()


def tiles(word):
    """The word as it is laid: capitals only, ß as SS. None if it does not fit the nine tiles."""
    word = word.strip().replace('ß', 'ss').upper()
    return word if re.fullmatch(f'[A-ZÄÖÜ]{{{SHORTEST},{LONGEST}}}', word) else None


def codes(subjects):
    """(subject, word, meaning) for every secret word of five plain letters."""
    found, subject = [], None
    for row in rows('codewort.txt'):
        if row.startswith('@'):
            subject = row[1:]
            assert subject in subjects, subject
            continue
        word, meaning = row.split('|')
        assert re.fullmatch('[A-Za-z]{5}', word), word
        # The meaning is the hint, so it must fit two lines and must not give the word away.
        assert 0 < len(meaning) <= 64 and word.casefold() not in meaning.casefold(), row
        found.append((subject, word.upper(), meaning))
    assert len({row[:2] for row in found}) == len(found), [k for k, n in Counter(r[:2] for r in found).items() if n > 1]
    return found


def terms(secret):
    """Every word the letter yard accepts, with its meaning where the catalog has one."""
    found = {}
    for name in ('kdm.txt', 'lexikon.txt'):
        for row in rows(name):
            if row[0] in '@!':
                continue
            names, meaning, *_ = row.split('|')
            for word in filter(None, map(tiles, names.split(','))):
                found.setdefault(word, meaning)
    for row in rows('blitz.txt'):
        if not row.startswith('@'):
            for word in filter(None, map(tiles, row.split('|')[:2])):
                found.setdefault(word, '')
    for row in rows('wortwerft.txt'):
        if not row.startswith('@'):
            for word in row.split():
                assert tiles(word), word
                found.setdefault(tiles(word), '')
    for _, word, meaning in secret:
        # Clues with a gap only make sense beside the secret word.
        if not found.get(word):
            found[word] = '' if '…' in meaning else meaning
    return sorted(found.items())


def add_words(db, units):
    subjects = {unit[0] for unit in units.values()}
    secret = codes(subjects)
    count = Counter(subject for subject, *_ in secret)
    assert count.keys() == subjects and min(count.values()) >= 30, count
    assert len({word for _, word, _ in secret}) >= 500
    accepted = terms(secret)
    assert len(accepted) >= 2900 and sum(len(word) >= 7 for word, _ in accepted) >= 1200, len(accepted)
    db.executemany('INSERT INTO code VALUES(?,?,?)', secret)
    db.executemany('INSERT INTO term VALUES(?,?)', accepted)
    print(len(secret), 'code', len(accepted), 'term')
