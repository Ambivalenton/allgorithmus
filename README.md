<img src="docs/bilder/banner.webp" width="100%" alt="Allgorithmus: „Lernen, bis die Sonne fällt.“ Daneben ein Boss-Stern mit Planeten im Orbit, der Hangar mit Pilotin Luna und die Sternenkarte eines Dreifachsterns.">

# Allgorithmus

Prüfungstraining für **Kaufleute für Digitalisierungsmanagement**, gebaut als endloses Kartenspiel durch Sternsysteme. Jede Karte ist eine Prüfungsaufgabe, jede richtige Antwort gibt Schub. Dazu gibt es ein Quiz für fünf Minuten zwischendurch. 3.456 eigene Aufgaben für AP1 und AP2, jede mit Begründung.

**[Allgorithmus.apk herunterladen](https://github.com/Ambivalenton/allgorithmus/releases/latest/download/Allgorithmus.apk)** · [Aktuelles Release mit SHA-256-Prüfsumme](https://github.com/Ambivalenton/allgorithmus/releases/latest)

Ab Android 8, offline, ohne Konto und ohne Werbung.

<img src="docs/bilder/screens.webp" width="100%" alt="Fünf Bildschirme: Sternenkarte mit Planeten im Orbit, Kartentisch mit Handkarten, Zündkaskade mit Energie mal Multiplikator, Quiz-Start mit Schnellrunde und eine Fallakte mit Anlage.">

## Wie ein Flug geht

Du setzt Kurs auf einen Planeten. Seine Farbe verrät das Fach, seine Art die Schwere: vom kurzen Kampf auf einem Zwergplaneten bis zum Gasriesen mit vielen Monden. Am Kartentisch spielst du Aufgaben aus deiner Hand: Auswahl, Lücke, Rechnung, Freitext oder ganzer Fall. Richtige Antworten laden Energie, Serien treiben den Multiplikator. Beim Zünden laufen deine Module der Reihe nach durch und treiben **Energie × Multiplikator** Schritt für Schritt nach oben, mit Zähler, Haptik und Kaskade.

- **Endlos:** Es gibt keinen letzten Level. Mit jedem System läuft öfter eine Uhr mit, es kommen mehr Aufgaben ohne Antwortvorgaben, und Rivalen bringen eigene Regeln mit. In jedem vierten System wartet die Prüfungskommission.
- **63 Module, 31 Rivalen, 7 Piloten:** Module wirken von links nach rechts und bilden Synergien. Kein Flug gleicht dem anderen.
- **Sternsysteme:** ein bis drei Sterne, selten ein Schwarzes Loch oder eine Supernova, Planeten und Monde auf elliptischen Bahnen, Namen in vielen Sprachen und Schriften.

## Lernen mit Allgorithmus

- **Lernkern:** Jede Antwort im Spiel und im Quiz zählt. Der Lernkern plant Wiederholungen mit FSRS-6 auf 90 Prozent Erinnerung, schätzt die Schwierigkeit jeder Aufgabe mit einem Elo-Modell und mischt Fächer, statt Blöcke abzuarbeiten. Alles bleibt auf dem Gerät.
- **Quiz:** Die **Schnellrunde** stellt sieben Fragen genau dort, wo du zuletzt danebenlagst. Eigene Runden stellst du nach Modus (Lernbedarf, Zufall, Gemerkt, Fehler, Import, Fallakte), Fach, Modul, Stufe, Zeit und Anzahl zusammen. Die Multiwelle zeigt den Fortschritt.
- **Fallakte:** Sechs Prüfungsfälle mit 36 Teilaufgaben und 20 gemeinsamen Anlagen verbinden Auswertung, Rechenwege und fachliche Begründungen. Die Anlagen findest du unter **Unterlagen**.
- **Feedback zu jeder Option:** Nach der Antwort erklärt die App, warum die richtige Lösung stimmt und warum deine Wahl nicht passt, mit Rechenweg, Schaubild oder Musterlösung.
- **Eigene Fragen:** Der Bordcomputer schreibt dir einen Prompt für eine KI deiner Wahl, bis zu 100 Fragen in allen Aufgabentypen, zugeschnitten auf die Themen, bei denen du noch unsicher bist. Das Ergebnis importierst du als Fragenpaket.

Die Prüfungsfälle enthalten fiktive Betriebsdaten.

## Dokumentation

- [Fragenkatalog und Quellen](docs/katalog.md)
- [Abdeckung der Lernfelder und Prüfungsbereiche](docs/rahmenplan.md)
- [Beispiel für ein eigenes Fragenpaket](docs/beispiel.md)
- [Lokales Lernmodell und Auswertung](docs/lernen.md)
- [Lokale Rangliste](docs/rangliste.md)
- [Gestaltung: Schrift, Farbe, Nebel-Knöpfe und Bewegung](docs/gestaltung.md)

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
