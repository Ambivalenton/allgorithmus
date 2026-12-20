"""Writes the text of a GitHub release: a short description of the app and what changed in this version."""
import re
import subprocess
import sys
from pathlib import Path

ABOUT = ('Allgorithmus ist eine Lern-App für die Ausbildung zur Kauffrau oder zum Kaufmann für Digitalisierungsmanagement: '
         'eine Sternenreise mit Prüfungsfragen, ein adaptives Quiz und lokale Fragenpakete. Offline, ohne Konto, ohne Werbung.')


def section(text, version):
    """The bullet list under '## <version>' in docs/neuigkeiten.md, or None."""
    match = re.search(rf'^## {re.escape(version)}\s*\n(.*?)(?=^## |\Z)', text, re.M | re.S)
    body = match[1].strip() if match else ''
    return body or None


def commits():
    """Titles of the changes since the previous release, as a fallback."""
    try:
        last = subprocess.run(['git', 'describe', '--tags', '--abbrev=0', '--match', 'allgorithmus-*', 'HEAD^'],
                              capture_output=True, text=True, check=True).stdout.strip()
        log = subprocess.run(['git', 'log', '--no-merges', '--format=- %s', f'{last}..HEAD'],
                             capture_output=True, text=True, check=True).stdout.strip()
    except (subprocess.CalledProcessError, FileNotFoundError):
        return None
    return log or None


def notes(version, sha, news):
    changes = section(news, version) or commits() or '- Kleinere Verbesserungen.'
    return (f'{ABOUT}\n\n## Neu in {version}\n\n{changes}\n\n'
            f'**Installieren:** `Allgorithmus-{version}.apk` herunterladen und öffnen. Android 8 oder neuer. '
            f'Die Prüfsumme steht in `Allgorithmus-{version}.apk.sha256`.\n\nStand {sha}\n')


if __name__ == '__main__':
    version, sha = sys.argv[1], sys.argv[2]
    news = Path(__file__).resolve().parent.parent.joinpath('docs', 'neuigkeiten.md')
    print(notes(version, sha, news.read_text(encoding='utf-8') if news.exists() else ''), end='')
