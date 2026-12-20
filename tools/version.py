"""A failed build never consumes an Allgorithmus version."""
import os
import re
import sys


# The 1.0 line ended with 1.0.10. From 1.1 on, the first release of a line drops its zero: 1.1, 1.1.1, 1.1.2 ...
FIRST = 1000


def name_of(serial):
    minor, patch = divmod(serial, 1000)
    return f'1.{minor}' if patch == 0 else f'1.{minor}.{patch}'


def next_release(tags):
    used = []
    for tag in tags:
        match = re.fullmatch(r'allgorithmus-1\.(0|[1-9]\d*)(?:\.(0|[1-9]\d{0,2}))?', tag.strip())
        if match:
            used.append(1000 * int(match[1]) + int(match[2] or 0))
    serial = max(max(used, default=-1) + 1, FIRST)
    return serial, name_of(serial)


if __name__ == '__main__':
    serial, name = next_release(sys.stdin)
    with open(os.environ['GITHUB_ENV'], 'a') as f:
        print(f'ALLGORITHMUS_SERIAL={serial}', file=f)
    with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
        print(f'name={name}', file=f)
    print('Allgorithmus', name)
