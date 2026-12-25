"""Further terms for the glossary. Every module teaches twelve core terms in depth (kdm.txt); the terms in
lexikon.txt complete the vocabulary with a meaning, an example and one recognition task each.

    Begriff,Synonyme|Bedeutung|Beispiel|Frage|Ablenker~Ablenker~Ablenker

The place inside a module gives a term its id, so new terms go to the end of their module. Distractors are
terms of the same module, which lets the app recognise a mix-up and explain every option.

varianten.txt asks for the same terms from a second angle:

    Begriff|Frage

Such a variant shares family, distractors and explanations with the first question.
"""
import random
import re
from collections import Counter
from pathlib import Path

from wording import term_feedback

CORE = 12
SOURCE = Path(__file__).with_name('lexikon.txt')
VARIANTS = SOURCE.with_name('varianten.txt')


def load():
    modules = {}
    for number, line in enumerate(SOURCE.read_text(encoding='utf-8').splitlines(), 1):
        if not line or line.startswith('#'):
            continue
        if line.startswith('@'):
            assert line[1:] not in modules, line
            rows = modules[line[1:]] = []
            continue
        fields = line.split('|')
        assert len(fields) == 5 and all(fields), (number, line)
        names, meaning, example, question, others = fields
        rows.append((names.split(','), meaning, example, question, others.split('~')))
    return modules


def variants():
    """Second question per term, keyed by module and term."""
    found = {}
    for number, line in enumerate(VARIANTS.read_text(encoding='utf-8').splitlines(), 1):
        if line.startswith('@'):
            module = line[1:]
        elif line and not line.startswith('#'):
            term, question = line.split('|')
            assert question and (module, term) not in found, (number, line)
            found[module, term] = question
    return found


def core():
    modules = {}
    for line in SOURCE.with_name('kdm.txt').read_text(encoding='utf-8').splitlines():
        if line.startswith('@'):
            rows = modules[line[1:4]] = []
        elif line and not line.startswith('!'):
            names, meaning, example = line.split('|')
            rows.append((names.split(','), meaning, example))
    return modules


def add_glossary(add, units, labels):
    counts = Counter()
    basics, extras, second = core(), load(), variants()
    assert extras.keys() == units.keys() == labels.keys()
    # One entry per term in the whole glossary. The twelve core terms may share a synonym among themselves.
    taken = {name.casefold() for rows in basics.values() for names, *_ in rows for name in names}
    for module, rows in extras.items():
        for names, *_ in rows:
            for name in names:
                assert name == name.strip() and name.casefold() not in taken, (module, name)
                taken.add(name.casefold())
    for module, rows in extras.items():
        known = {entry[0][0]: entry[:3] for entry in basics[module] + rows}
        for i, (names, meaning, example, question, others) in enumerate(rows, CORE):
            assert len(set(others)) == 3 and names[0] not in others, names
            assert all(other in known for other in others), (names, [o for o in others if o not in known])
            assert len(meaning) <= 95, names
            questions = {'G': question, 'V': second.pop((module, names[0]), None)}
            for letter, text in questions.items():
                if not text:
                    continue
                code = f'{module}-{letter}{i}'
                assert len(text) <= 150, code
                for name in names:
                    assert len(name) < 2 or not re.search(r'(?<!\w)' + re.escape(name) + r'(?!\w)', text, re.I), (code, name)
                options = [names[0], *others]
                random.Random(code).shuffle(options)
                add(code, units[module], 'single', 1, text, names[0], term_feedback(known[names[0]]),
                    choices=options, groups=[names], pattern='definition',
                    option_feedback=[term_feedback(known[option], example=False) for option in options])
                counts['single'] += 1
    assert not second, sorted(second)
    return counts
