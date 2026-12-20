"""Pairs of overlapping concepts. A choice task never offers one as the solution and the other as a distractor."""
import random
from pathlib import Path

SOURCE = Path(__file__).parent


def load(catalog):
    """catalog: module tag -> list of concept label lists, in kdm.txt order."""
    pairs = {}
    for line in (SOURCE / 'overlaps.txt').read_text(encoding='utf-8').splitlines():
        if not line or line.startswith('#'):
            continue
        tag, left, right = line.split('|')
        index = {labels[0]: i for i, labels in enumerate(catalog[tag])}
        assert left in index and right in index, line
        pairs.setdefault(tag, set()).add(frozenset((index[left], index[right])))
    return pairs


def clean(tag, pairs, keep, rest, seed, size=12, taken=()):
    """Replace members of `rest` (distractors) that overlap a member of `keep` (solutions).

    Untouched tasks keep their exact options; replacements come from a stable second draw.
    """
    clash = pairs.get(tag, set())
    def bad(k, fixed):
        return any(frozenset((k, f)) in clash for f in fixed)
    used = set(keep) | set(rest) | set(taken)
    spare = [k for k in range(size) if k not in used]
    random.Random(seed).shuffle(spare)
    result = []
    for k in rest:
        if bad(k, keep):
            k = next(c for c in spare if not bad(c, keep))
            spare.remove(k)
        result.append(k)
    return result
