<img src="docs/bilder/banner.webp" width="100%" alt="Allgorithmus: „Lernen, bis die Sonne fällt.“ Daneben ein Stern mit Planeten im Orbit, die Startseite mit Luna in ihrer Rakete und die Sternenkarte eines Dreifachsterns.">

# Allgorithmus

Prüfungstraining für **Kaufleute für Digitalisierungsmanagement**, gebaut als endloses Kartenspiel durch Sternsysteme. Jede Karte ist eine Prüfungsaufgabe, jede richtige Antwort bringt der grauen Galaxie ein Stück Farbe zurück. Dazu gibt es ein Quiz für fünf Minuten zwischendurch. 2.122 Fachbegriffe für AP1 und AP2, jede Antwort mit Begründung.

**[Aktuelle APK herunterladen](https://github.com/Ambivalenton/allgorithmus/releases/latest)** (Datei `Allgorithmus-<Version>.apk`, mit Release-Notes und SHA-256-Prüfsumme) · [Website ansehen](https://ambivalenton.github.io/allgorithmus/)

Ab Android 8, offline, ohne Konto und ohne Werbung.

In diesem Repository liegen der Quellcode von Allgorithmus, die öffentlichen Releases und die Website von Ambivalenton.

<img src="docs/bilder/screens.webp" width="100%" alt="Fünf Bildschirme: Sternenkarte mit drei Sonnen, Kartentisch mit Handkarten, Zündung mit Farbe mal Multiplikator, Ergebnis einer Prüfungsprobe und die Prüfungsreife je Bereich.">

## Wie ein Flug geht

Du setzt Kurs auf einen Planeten. Er ist grau, wie alles, seit niemand mehr fragt ([die Geschichte](docs/geschichte.md)). Mit jeder richtigen Antwort füllt er sich mit Farbe, und wenn alle Planeten leuchten, weckst du den Allgorithmus in der Sonne. Die Art eines Planeten verrät die Schwere: vom kurzen Kampf auf einem Zwergplaneten bis zum Gasriesen mit vielen Monden. Am Kartentisch spielst du Aufgaben aus deiner Hand: Auswahl, Lücke, Rechnung, Freitext oder ganzer Fall. Richtige Antworten bringen Farbe, Serien treiben den Multiplikator. Beim Zünden laufen deine Module der Reihe nach durch und treiben **Farbe × Multiplikator** Schritt für Schritt nach oben, mit Zähler, Haptik und Kaskade.

- **Endlos:** Es gibt keinen letzten Level. Mit jedem System läuft öfter eine Uhr mit, es kommen mehr Aufgaben ohne Antwortvorgaben, und Sonnen bringen eigene Regeln mit. In jedem vierten System wartet die Prüfungskommission.
- **80 Module, 31 Sonnen, 7 Figuren:** Module wirken von links nach rechts und bilden Synergien. Kein Flug gleicht dem anderen.
- **Sternsysteme:** ein bis drei Sterne, selten ein Schwarzes Loch oder eine Supernova, Planeten und Monde auf elliptischen Bahnen, Namen in vielen Sprachen und Schriften.

## Lernen mit Allgorithmus

- **Lernkern:** Jede Antwort im Spiel und im Quiz zählt. Der Lernkern plant Wiederholungen mit FSRS-6 auf 80 Prozent Erinnerung, lernt dabei, wie schnell du persönlich vergisst, schätzt die Schwierigkeit jeder Aufgabe mit einem Elo-Modell und mischt Fächer, statt Blöcke abzuarbeiten. In den letzten zehn Tagen vor deinem Prüfungstermin zählt nur, was am Prüfungstag am meisten bringt. Alles bleibt auf dem Gerät.
- **Quiz:** Die **Blitzrunde** stellt sieben Fragen genau dort, wo du zuletzt danebenlagst. Eigene Runden stellst du nach Modus (Lernbedarf, Zufall, Gemerkt, Fehler, Import, Fallakte), Fach, Modul, Stufe, Zeit und Anzahl zusammen. Auf der Welle oben fliegt deine Crew mit.
- **Prüfungsprobe:** 40 Aufgaben in 90 Minuten (WiSo 60) für jeden der vier schriftlichen Bereiche, mit Fallakte, 100 Punkten und Note. Lösungen gibt es erst nach der Abgabe. Unter **Ergebnisse** steht, mit wie vielen Punkten du am Prüfungstag rechnen kannst.
- **Lexikon:** 2.122 Fachbegriffe mit Bedeutung und Beispiel. Du fliegst durch einen Himmel aus Galaxien, jede so eigen wie ihr Fach und so groß wie sein Wortschatz. Vorn liegt, was du am dringendsten üben solltest, und jeder Begriff, der sitzt, leuchtet als Stern.
- **Wechselnde Zahlen:** 130 Rechenaufgaben kommen jedes Mal mit anderen Werten.
- **Fallakte:** Zwölf Prüfungsfälle mit 72 Teilaufgaben und 39 gemeinsamen Anlagen verbinden Auswertung, Rechenwege und fachliche Begründungen. Die Anlagen findest du unter **Unterlagen**.
- **Feedback zu jeder Option:** Nach der Antwort erklärt die App, warum die richtige Lösung stimmt und warum deine Wahl nicht passt, mit Rechenweg, Schaubild oder Musterlösung.
- **Eigene Fragen:** Der Bordcomputer schreibt dir einen Prompt für eine KI deiner Wahl, bis zu 100 Fragen in allen Aufgabentypen, zugeschnitten auf die Themen, bei denen du noch unsicher bist. Das Ergebnis importierst du als Fragenpaket.

Die Prüfungsfälle enthalten fiktive Betriebsdaten.

## Dokumentation

- [Fragenkatalog und Quellen](docs/katalog.md)
- [Abdeckung der Lernfelder und Prüfungsbereiche](docs/rahmenplan.md)
- [Beispiel für ein eigenes Fragenpaket](docs/beispiel.md)
- [Lokales Lernmodell und Auswertung](docs/lernen.md)
- [Lokale Rangliste](docs/rangliste.md)
- [Die Geschichte der grauen Galaxie](docs/geschichte.md)
- [Soundtrack und Hörprobe](docs/klang.md)
- [Gestaltung: Schrift, Farbe, Nebel-Knöpfe und Bewegung](docs/gestaltung.md)
- [Easter Eggs und ihre Auslöser (Achtung, Spoiler)](docs/ostereier.md)
- [Verzierungen an Feiertagen](docs/feiertage.md)

<details>
<summary>Entwicklung und Build</summary>

Allgorithmus verwendet Kotlin, Jetpack Compose und Material 3 Expressive. Für den Build brauchst du JDK 17 oder 21, das Android SDK mit Plattform 36 und Build Tools 35.0.0 sowie Python ab 3.10. Der Wrapper legt die Gradle-Version fest.

```sh
# Fragenkatalog prüfen
python3 tools/verify.py

# Android-Tests, Lint und unsignierten Release-Build ausführen
./gradlew testDebugUnitTest lintDebug assembleRelease
python3 tools/verify.py app/build/outputs/apk/release/app-release-unsigned.apk

# Android-Build für eigene Fragenpakete erstellen
./gradlew -PwithoutSample=true assembleDebug testDebugUnitTest --tests '*FlowTest.firstStartReflectsBundledCatalog'
python3 tools/verify.py --empty app/build/outputs/apk/debug/app-debug.apk
```

Der [GitHub-Actions-Workflow](.github/workflows/android.yml) prüft beide Builds und legt Android-Bildschirmaufnahmen ab. Für einen freigegebenen Stand von `main` veröffentlicht er die signierte APK und die SHA-256-Prüfsumme.

</details>

## Öpen‑V

Freie Android-App für Bus und Bahn. Sie verbindet deine Lieblingsorte zu einem persönlichen Netzplan, vergleicht Fahrten und begleitet dich unterwegs mit Abfahrten, Gleis und Umstieg. Die aktuelle Vorschau gibt es [im Release von Öpen‑V](https://github.com/Ambivalenton/open-v/releases/tag/vorschau).

## Die Website

Handgeschriebenes HTML und CSS, ohne Build-Schritt, ohne Cookies und ohne Tracking. Die Seite folgt denselben Gestaltungsregeln wie die App ([docs/gestaltung.md](docs/gestaltung.md)): eine Schrift für Text und Titel, Monospace nur für Zahlen, Etiketten in normaler Schreibweise, kein Leuchten. Bewegt sind nur die Nebelknöpfe; beim Antippen läuft ein kleiner Lichtring vom Finger nach außen. Mit **Bewegung reduzieren** im System steht alles still.

Die Website verteilt sich auf drei Repositorys, weil GitHub Pages `/allgorithmus/` und `/open-v/` aus den gleichnamigen Repositorys ausliefert:

| Adresse | Quelle |
| --- | --- |
| [`/`](https://ambivalenton.github.io/) | Startseite, Impressum, Datenschutz, gemeinsames `site.css`, `site.js` und `assets/` im Repository [ambivalenton.github.io](https://github.com/Ambivalenton/ambivalenton.github.io) |
| [`/allgorithmus/`](https://ambivalenton.github.io/allgorithmus/) | `index.html` in diesem Repository: Spielablauf, Lernkern, Quiz, Katalog, Download |
| [`/open-v/`](https://ambivalenton.github.io/open-v/) | `docs/index.html` im Repository [open-v](https://github.com/Ambivalenton/open-v) |

Hier liegen außerdem `404.html`, die Weiterleitungen der alten Adressen (`apps/…`, `impressum/`, `datenschutz/`) und die Bilder der Allgorithmus-Seite: `assets/app/` stammt aus den Aufnahmen des `FlowTest` (`app/build/screens/`), verkleinert auf 540 px Breite als WebP; `assets/live/` enthält die Grundbilder der bewegten Sternenkarte.

Zum lokalen Ansehen alle drei Repositorys nebeneinander auschecken und einen Ordner bauen, in dem `ambivalenton.github.io` die Wurzel ist, `allgorithmus/` auf dieses Repository und `open-v/` auf `open-v/docs` zeigt; darin `python3 -m http.server` starten. Nach jeder Änderung an `site.css`, `site.js`, `sonnen.js` oder `minimal.css` im Repository ambivalenton.github.io `python3 tools/stempel.py ../allgorithmus ../open-v/docs` ausführen.
