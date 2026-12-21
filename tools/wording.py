"""Authored stems keyed by topic and concept. A changed pairing must be reviewed before shipping."""
from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Scenario:
    question: str
    contrast: str
    written: str
    partner: str
    first: str
    second: str

    def pair(self, instructions, index):
        # Each clue belongs to a different answer. Keep them distinct on a narrow phone.
        instruction = instructions[index % len(instructions)]
        clues = f'• {self.first}\n• {self.second}'
        return f'{instruction}\n{clues}' if index % 3 == 0 else f'{clues}\n{instruction}'


def load_scenarios():
    def blocks(filename):
        return Path(__file__).with_name(filename).read_text(encoding='utf8').strip().split('@')[1:]

    topics = {}
    for main, pairs in zip(blocks('scenarios.txt'), blocks('pair_notes.txt'), strict=True):
        header, *items = main.strip().splitlines()
        tag, instruction, teach = header.split('|')
        pair_header, *notes = pairs.strip().splitlines()
        check, alternate = pair_header.split('|')
        assert tag == check and tag not in topics and len(items) == len(notes) == 12, tag
        entries = {}
        for item, note in zip(items, notes, strict=True):
            term, question, contrast, written = item.split('|')
            expected, partner, first, second = note.split('|')
            assert term == expected and term not in entries and all((question, partner, first, second)), item
            entries[term] = Scenario(question, contrast, written, partner, first, second)
        topics[tag] = (instruction, alternate), teach, entries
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
