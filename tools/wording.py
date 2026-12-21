"""Authored stems keyed by topic and concept. A changed pairing must be reviewed before shipping."""
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Scenario:
    question: str
    contrast: str
    written: str


@dataclass(frozen=True)
class Couple:
    """Two concepts that belong together. Every concept is part of exactly one couple."""
    terms: tuple
    question: str
    clues: dict

    def prompt(self, second):
        # Two workplaces, one couple: the second task describes both concepts in other words.
        # Each clue belongs to a different answer. Keep them distinct on a narrow phone.
        first, last = (self.clues[term][second] for term in self.terms)
        if second:
            first, last = last, first
        return f'• {first}\n• {last}\n{self.question}'


def load_scenarios():
    def blocks(filename):
        return Path(__file__).with_name(filename).read_text(encoding='utf8').strip().split('@')[1:]

    topics = {}
    for main, pairs in zip(blocks('scenarios.txt'), blocks('pair_notes.txt'), strict=True):
        header, *items = main.strip().splitlines()
        tag, _, teach = header.split('|')
        check, *notes = pairs.strip().splitlines()
        assert tag == check and tag not in topics and len(items) == 12 and len(notes) == 6, tag
        entries, couples = {}, {}
        for item in items:
            term, question, contrast, written = item.split('|')
            assert term not in entries and question, item
            entries[term] = Scenario(question, contrast, written)
        for note in notes:
            left, right, question, *clues = note.split('|')
            assert len(clues) == 4 and len(set(clues)) == 4 and all(clues) and question.endswith('?'), note
            couple = Couple((left, right), question, {left: clues[:2], right: clues[2:]})
            for term in couple.terms:
                assert term in entries and term not in couples, (tag, term)
                couples[term] = couple
        topics[tag] = teach, entries, couples
    return topics


def term_feedback(concept, example=True):
    aliases, meaning, situation = concept
    explanation = f'{aliases[0]} – {meaning.rstrip(".")}.'
    # Some authored examples are questions. Their scenario remains readable without the question.
    if example:
        if situation.endswith('?'):
            sentences = situation.split('. ')
            situation = '. '.join(sentences[:-1]).rstrip('.') + '.' if len(sentences) > 1 else ''
        if situation:
            explanation += f'\nBeispiel: {situation}'
    return explanation
