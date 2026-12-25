"""A failed build never consumes an Allgorithmus version."""
import os
import re
import sys


# The 1.0 line ended with 1.0.10. From 1.1 on, the first release of a line drops its zero: 1.1, 1.1.1, 1.1.2 ...
FIRST = 1000

# Extra releases between regular patch numbers. Keep these slots so Android codes never get reused.
HOTFIXES = {1008: '1.1.8.1'}

# After 1.1.10 (serial 1011) came 1.1.9.1 to 1.1.9.6 (serials 1012 to 1017). The next release is 1.2,
# and the count went on as 1.2.0.1 to 1.2.0.14 with serials 2001 to 2014 (Erik, 22.12.2026). Serial 2000 is
# above every earlier one, so Android installs 1.2 as an update over all of them.
V_1_2 = 2000

# 1.2.0.14 is followed by 1.2.1, and that by 1.2.1.1, 1.2.1.2 ... (Erik, 25.12.2026).
V_1_2_1 = 2100


def name_of(serial):
    minor, patch = divmod(serial, 1000)
    return f'1.{minor}' if patch == 0 else f'1.{minor}.{patch}'


def next_release(tags):
    tags = {tag.strip() for tag in tags}
    if 'allgorithmus-1.2.1' in tags:
        done = [int(m[1]) for m in (re.fullmatch(r'allgorithmus-1\.2\.1\.([1-9]\d*)', t) for t in tags) if m]
        n = max(done, default=0) + 1
        return V_1_2_1 + n, f'1.2.1.{n}'
    if 'allgorithmus-1.2' in tags:
        return V_1_2_1, '1.2.1'
    if 'allgorithmus-1.1.10' in tags:
        return V_1_2, '1.2'
    used = [FIRST - 1]
    for tag in tags:
        match = re.fullmatch(r'allgorithmus-1\.(0|[1-9]\d*)(?:\.(0|[1-9]\d{0,2}))?', tag)
        if match:
            used.append(1000 * int(match[1]) + int(match[2] or 0))
    for base, version in HOTFIXES.items():
        if f'allgorithmus-{version}' in tags:
            used.append(base)
    latest = max(used)
    serial = latest + 1 + sum(base < latest for base in HOTFIXES)
    if latest in HOTFIXES:
        version = HOTFIXES[latest]
        if f'allgorithmus-{version}' not in tags:
            return serial, version
        serial += 1
    return serial, name_of(latest + 1)


if __name__ == '__main__':
    serial, name = next_release(sys.stdin)
    with open(os.environ['GITHUB_ENV'], 'a') as f:
        print(f'ALLGORITHMUS_SERIAL={serial}', file=f)
        print(f'ALLGORITHMUS_VERSION={name}', file=f)
    with open(os.environ['GITHUB_OUTPUT'], 'a') as f:
        print(f'name={name}', file=f)
    print('Allgorithmus', name)
