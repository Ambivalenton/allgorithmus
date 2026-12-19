<img src="assets/readme/banner.webp" width="100%" alt="Allgorithmus: „Lernen, bis die Sonne fällt.“ Daneben ein Boss-Stern mit Planeten im Orbit, der Hangar mit Pilotin Luna und die Sternenkarte eines Dreifachsterns.">

# Allgorithmus und Öpen‑V

Hier liegen die Website von Ambivalenton und die öffentlichen Downloads von Allgorithmus.

**[Allgorithmus.apk herunterladen](https://github.com/Ambivalenton/allgorithmus/releases/latest/download/Allgorithmus.apk)** · [Release mit SHA-256-Prüfsumme](https://github.com/Ambivalenton/allgorithmus/releases/latest) · [Website ansehen](https://ambivalenton.github.io/allgorithmus/)

## Allgorithmus

Prüfungstraining für Kaufleute für Digitalisierungsmanagement, gebaut als endloses Kartenspiel durch Sternsysteme. Jede Karte ist eine Prüfungsaufgabe, jede richtige Antwort gibt Schub, und beim Zünden treiben deine Module Energie mal Fokus Schritt für Schritt nach oben. Für fünf Minuten zwischendurch gibt es das Quiz mit einer Schnellrunde, die genau dort fragt, wo du zuletzt danebenlagst.

3.456 Aufgaben für AP1 und AP2, jede mit Begründung zu jeder Antwortoption. Ein Lernkern auf dem Gerät plant Wiederholungen mit FSRS, damit du behältst, was du einmal konntest. Ab Android 8, offline, ohne Konto und ohne Werbung.

<img src="assets/readme/screens.webp" width="100%" alt="Fünf Bildschirme: Sternenkarte mit Planeten im Orbit, Kartentisch mit Handkarten, Zündkaskade mit Energie mal Fokus, Quiz-Start mit Schnellrunde und eine Fallakte mit Anlage.">

## Öpen‑V

Freie Android-App für Bus und Bahn. Sie verbindet deine Lieblingsorte zu einem persönlichen Netzplan, vergleicht Fahrten und begleitet dich unterwegs mit Abfahrten, Gleis und Umstieg. Die aktuelle Vorschau gibt es [im Release von Öpen‑V](https://github.com/Ambivalenton/openv-release/releases/tag/vorschau).

## Die Website

Handgeschriebenes HTML, CSS und etwas JavaScript, ohne Build-Schritt, ohne Cookies und ohne Tracking. Jede Seite hat ihren eigenen Himmel: Lichtstimmungen wechseln mit den Abschnitten, Sterne ziehen in mehreren Ebenen vorbei, eine kleine Rakete zeigt, wie weit du gescrollt hast. Die Knöpfe sind flüssige Nebel, die auf Maus und Finger reagieren. Bewegt werden nur `transform` und `opacity`; mit **Bewegung reduzieren** im System steht alles still und bleibt vollständig lesbar.

| Pfad | Inhalt |
| --- | --- |
| `index.html` | Übersicht über beide Apps |
| `apps/allgorithmus/` | Allgorithmus: Spielablauf, Lernkern, Quiz, Katalog, Download |
| `apps/oepen-v/` | Öpen‑V: Netzplan, Planung, Reisebegleitung, Anzeigetafel |
| `404.html` | Seite für Adressen, die ins Leere führen |
| `site.css`, `site.js` | Gestaltung und Bewegung aller Seiten |
| `tools/stempel.py` | hängt an `site.css` und `site.js` in allen Seiten einen Inhaltsstempel an |
| `assets/app/`, `assets/oepen-v/` | Bildschirmfotos aus den Apps |
| `assets/fonts/` | Atkinson Hyperlegible Next, Fraunces und Martian Mono unter der SIL Open Font License 1.1, Lizenztexte daneben |

Zum lokalen Ansehen im Ordner über diesem Repository `python3 -m http.server` starten und `http://localhost:8000/allgorithmus/` öffnen. So stimmen auch die absoluten Pfade der 404-Seite, die wie bei GitHub Pages unter `/allgorithmus/` liegen.

Nach jeder Änderung an `site.css` oder `site.js` einmal `python3 tools/stempel.py` ausführen. Das Skript schreibt einen kurzen Prüfwert hinter beide Dateinamen (`site.css?v=…`). GitHub Pages lässt Browser Dateien zehn Minuten lang zwischenspeichern; ohne neuen Stempel kann neues HTML mit altem CSS zusammentreffen, und die Seite sieht dann kaputt aus.
