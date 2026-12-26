# Die Website

Handgeschriebenes HTML und CSS, ohne Build-Schritt, ohne Cookies und ohne Tracking. Die Seite folgt denselben Gestaltungsregeln wie die App ([gestaltung.md](gestaltung.md)): eine Schrift für Text und Titel, Monospace nur für Zahlen, Etiketten in normaler Schreibweise, kein Leuchten. Bewegt sind nur die Nebelknöpfe; beim Antippen läuft ein kleiner Lichtring vom Finger nach außen. Mit **Bewegung reduzieren** im System steht alles still.

Die Website verteilt sich auf drei Repositorys, weil GitHub Pages `/allgorithmus/` und `/open-v/` aus den gleichnamigen Repositorys ausliefert:

| Adresse | Quelle |
| --- | --- |
| [`/`](https://ambivalenton.github.io/) | Startseite, Impressum, Datenschutz, gemeinsames `site.css`, `site.js` und `assets/` im Repository [ambivalenton.github.io](https://github.com/Ambivalenton/ambivalenton.github.io) |
| [`/allgorithmus/`](https://ambivalenton.github.io/allgorithmus/) | `index.html` in diesem Repository: Spielablauf, Lernkern, Quiz, Katalog, Download |
| [`/open-v/`](https://ambivalenton.github.io/open-v/) | `docs/index.html` im Repository [open-v](https://github.com/Ambivalenton/open-v) |

Hier liegen außerdem `404.html`, die Weiterleitungen der alten Adressen (`apps/…`, `impressum/`, `datenschutz/`) und die Bilder der Allgorithmus-Seite: `assets/app/` stammt aus den Aufnahmen des `FlowTest` (`app/build/screens/`), verkleinert auf 540 px Breite als WebP; `assets/live/` enthält die Grundbilder der bewegten Sternenkarte.

Zum lokalen Ansehen alle drei Repositorys nebeneinander auschecken und einen Ordner bauen, in dem `ambivalenton.github.io` die Wurzel ist, `allgorithmus/` auf dieses Repository und `open-v/` auf `open-v/docs` zeigt; darin `python3 -m http.server` starten. Nach jeder Änderung an `site.css`, `site.js`, `sonnen.js` oder `minimal.css` im Repository ambivalenton.github.io `python3 tools/stempel.py ../allgorithmus ../open-v/docs` ausführen.
