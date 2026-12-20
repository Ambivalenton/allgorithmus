"""A failed build never consumes an Allgorithmus version."""
import os
import re
import sys


def next_release(tags):
    used = []
    for tag in tags:
        match = re.fullmatch(r'allgorithmus-1\.(0|[1-9]\d*)\.(0|[1-9]\d{0,2})', tag.strip())
        if match:
            used.append(1000 * int(match[1]) + int(match[2]))
    serial = max(used, default=-1) + 1
    minor, patch = divmod(serial, 1000)
    return serial, f'1.{minor}.{patch}'


if __name__ == '__main__':
    serial, name = next_release(sys.stdin)
    with open(os.environ['GITHUB_ENV'], 'a') as f:
        print(f'ALLGORITHMUS_SERIAL={serial}', file=f)
    with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
        print(f'name={name}', file=f)
    print('Allgorithmus', name)
