"""A failed build never consumes a Learnaut version."""
import os
import re
import sys


def next_release(tags):
    used = []
    for tag in tags:
        match = re.fullmatch(r'(?:lunaut|learnaut)-1\.(\d+)(?:\.([1-9]))?', tag.strip())
        if match:
            used.append(10 * int(match[1]) + int(match[2] or 0))
    serial = max(used, default=-1) + 1
    minor, patch = divmod(serial, 10)
    return serial, f'1.{minor}' + (f'.{patch}' if patch else '')


if __name__ == '__main__':
    serial, name = next_release(sys.stdin)
    with open(os.environ['GITHUB_ENV'], 'a') as f:
        print(f'LUNAUT_SERIAL={serial}', file=f)
    with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
        print(f'name={name}', file=f)
    print('Learnaut', name)
