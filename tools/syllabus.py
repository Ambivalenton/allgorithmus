"""Handcrafted tasks that close the gaps found when the catalog was matched item by item against
the KDM training regulations (Ausbildungsrahmenplan 2020, §§ 8–14), the KMK framework curriculum
and the examination areas.

One line per task in syllabus.txt, columns separated by "|":

    code | module[@area] | topic | level | prompt | solution | format data … | explanation [| option feedback]

* ``module@area`` keeps the module but files the task under another examination area, e.g.
  ``A11@AP2 · LF 11`` for data protection beyond the first examination.
* ``#value`` is a number task (``#value@tolerance`` allows a tolerance), ``!model`` a free text task
  with keyword groups, ``_alias~alias`` a term task; everything else is single or multiple choice.
* Choice tasks always carry one feedback sentence per option: solutions first, then distractors.
* ``\\n`` inside a prompt starts a new line.
* Levels 1 to 3 cover recall, understanding and application. Level 4 asks to analyse a case with several
  facts, level 5 to weigh alternatives and recommend one. Deep endless runs draw on levels 4 and 5.
"""
from collections import Counter
from pathlib import Path

SOURCE = Path(__file__).parent


def add_syllabus(add, units):
    counts, codes = Counter(), set()
    for number, line in enumerate((SOURCE / 'syllabus.txt').read_text(encoding='utf-8').splitlines(), 1):
        if not line or line.startswith('#'):
            continue
        code, module, topic, level, prompt, answer, *other = line.split('|')
        assert code.startswith('L') and code not in codes, (number, code)
        codes.add(code)
        module, _, area = module.partition('@')
        subject, _, home = units[module]
        place = (subject, topic, area or home)
        prompt = prompt.replace('\\n', '\n')
        assert 1 <= int(level) <= 5, (code, level)
        if answer.startswith('#'):
            unit, why = other
            value, _, tolerance = answer[1:].partition('@')
            float(value)
            fmt = 'number'
            add(code, place, fmt, level, prompt, value, why, unit, tol=float(tolerance or 0), ref=module)
        elif answer.startswith('!'):
            criteria, why = other
            fmt = 'text'
            add(code, place, fmt, level, prompt, answer[1:], why,
                groups=[group.split(',') for group in criteria.split('~')], ref=module)
        elif answer.startswith('_'):
            why, = other
            aliases = answer[1:].split('~')
            fmt = 'term'
            add(code, place, fmt, level, prompt, aliases[0], why, aliases=aliases, ref=module)
        else:
            distractors, why, feedback = other
            keys = answer.split(' + ')
            choices = keys + distractors.split('~')
            notes = feedback.split('~')
            assert len(notes) == len(choices) and all(notes), (code, len(notes))
            fmt = 'single' if len(keys) == 1 else 'multi'
            # The app splits typed multiple answers at commas, semicolons and middle dots.
            assert fmt == 'single' or not any(mark in c for c in choices for mark in ',;·'), code
            add(code, place, fmt, level, prompt, ' · '.join(keys), why,
                choices=choices, groups=[[key] for key in keys], option_feedback=notes, ref=module)
        counts[fmt] += 1
    return counts
