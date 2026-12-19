#!/usr/bin/env python3
"""Versioniert site.css und site.js in allen HTML-Seiten.

GitHub Pages erlaubt Browsern, Dateien zehn Minuten zwischenzuspeichern. Ohne Version
kann eine neue Seite mit einem alten Stylesheet erscheinen. Das Skript hängt an jeden
Verweis den Anfang der Prüfsumme an (site.css?v=…). Nach jeder Änderung an site.css
oder site.js einmal ausführen: python3 tools/stempel.py
"""
import hashlib
import pathlib
import re

root = pathlib.Path(__file__).resolve().parent.parent
stamps = {name: hashlib.sha256((root / name).read_bytes()).hexdigest()[:10] for name in ("site.css", "site.js")}
for page in sorted(root.rglob("*.html")):
    text = page.read_text(encoding="utf-8")
    new = text
    for name, stamp in stamps.items():
        new = re.sub(re.escape(name) + r'(\?v=[0-9a-f]+)?"', f'{name}?v={stamp}"', new)
    if new != text:
        page.write_text(new, encoding="utf-8")
        print(f"{page.relative_to(root)}: {stamps}")
