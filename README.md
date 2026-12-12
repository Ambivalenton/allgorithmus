# Lernwelle

Eine deutschsprachige Android-App für Lernrunden aus dem Homelab. Ab Android 8, mit Kotlin, Jetpack Compose, Material 3 Expressive und SQLite. Beim ersten Start ist kein Konto und kein Server erforderlich.

## APK herunterladen

[Neueste signierte APK](https://github.com/Ambivalenton/quizapp/releases/latest/download/Lernwelle.apk) · [Alle Releases](https://github.com/Ambivalenton/quizapp/releases) · [Builds](https://github.com/Ambivalenton/quizapp/actions/workflows/android.yml)

Bei einem Push auf main prüft GitHub Actions die App samt Testfragen und den Start ohne Beispieldaten. Ein eigener Job auf einem frischen Runner signiert den geprüften Release-Build mit dem geschützten Repository-Secret LERNWELLE_APK_SIGNER. Die Signatur, der öffentliche Zertifikatsfingerabdruck und die heruntergeladene APK werden geprüft. Die signierte Datei und eine SHA-256-Prüfsumme erscheinen in einem eigenen Release pro Build. Pull Requests und andere Branches veröffentlichen keine APK.

Der private Schlüssel darf weder ersetzt noch in Git eingecheckt werden. Der feste Zertifikatsfingerabdruck steht im Workflow. Ältere lokale Debug-APKs haben eine andere Signatur. Android kann die GitHub-Version in diesem Fall nicht direkt darüber installieren. Vor einer Deinstallation den Lernstand sichern, da lokale Daten beim Löschen der App verloren gehen. Der separate Wellenritt-Prototyp verwendet einen anderen Paketnamen.

## Wellenritt

**Spielen** startet ein Quiz mit vier Wellen. Aus drei Angeboten wählst du nach jeder der ersten drei Wellen einen Joker. Einmal pro Lauf kannst du die Angebote austauschen. Nach zwölf Antworten siehst du die Punktekurve und kannst gezielt Fehler nachlernen.

Über **Crew**, **Bosse** und **Joker** öffnest du den Atlas. Alle 20 Figuren sind von Beginn an spielbar. Jeder der 25 Bosse bringt eine eigene Folge von Fragetypen und eine optionale Aufgabe für einen Meisterstern mit. Im Jokerverzeichnis findest du 108 Effekte in neun Gruppen. Änderungen an der Crew oder am Boss gelten ab dem nächsten Lauf.

**Mehr → Wellenritt** steuert die Geisterwelle und die Hintergrundanimationen. Der Verlauf zeigt die letzten zehn Läufe der aktiven Datenquelle. Die [Entwicklungsnotizen](docs/wellenritt.md) erklären Punkte, Auswahl, Speicherung, Design und Tests.

## Weitere Lernmodi

1. **Tagesmix** startet einen adaptiven Mix. **Runde planen** filtert nach Fach, Thema, Quelle, Fragetyp, Schwierigkeit und Markierung. Eine Runde enthält 1 bis 100 verschiedene Fragen.
2. **Training** zeigt sofort eine Lösung. **Prüfung** sammelt die Antworten bis zum Ende. **Karteikarten** lassen sich aufdecken und selbst bewerten.
3. **Fragen** durchsucht den aktiven Bestand und speichert Markierungen. **Verlauf** trennt ganze und anteilige Punkte, zeigt die Lernwoche und vergleicht Fächer oder Themen.
4. Eine angefangene Runde lässt sich über die Startseite fortsetzen. Bereits abgegebene Antworten und der aktuelle Schritt werden nach jedem Versuch gespeichert. Bei einer neuen Kartenversion bleibt nur der passende Versionsstand für die Auswertung relevant.

## Eigener Testbestand

Die Test-APK enthält die eigenständige [SQLite-Datenbank](app/src/sample/assets/sample.db). Das [gemeinsame Schema](app/src/main/assets/catalog.sql) gilt ebenso für die lokale Kopie der Serverfragen. Die App hat keine fest eingebauten Übungsfragen im Kotlin-Code. Die Textquelle für die Reproduktion wird nicht in die APK gepackt.

| Aufgaben | Anzahl | Auswertung |
| --- | ---: | --- |
| Fachbegriffe | 60 | Normalisierter Begriff und akzeptierte Varianten |
| Einfachauswahl | 30 | Eine richtige Option |
| Mehrfachauswahl | 12 | Exakt die richtige Menge, unabhängig von der Anzeige-Reihenfolge |
| Freitext | 12 | Gleich gewichtete Kernpunkte mit Begriffen und Synonymen |
| Rechnen | 6 | Zahlenwert, optionale Einheit und absolute Toleranz |

Netzwerke, Datenbanken, IT-Systeme, BWL, WiSo sowie Prozesse und Projekte haben je 20 eigenständig formulierte Aufgaben. Die Fragen dienen dem Funktionstest. Der lokale Freitextabgleich kann Verneinungen oder Widersprüche übersehen. Prüfe deshalb erkannte und fehlende Punkte anhand der Musterlösung.

## Auf den echten Bestand wechseln

1. Über **Mehr → Homelab** die HTTPS-Adresse des Gateways im eigenen Tailnet und den passenden Zugangsschlüssel eintragen. Das Gateway benötigt mindestens eine freigegebene Karte. Das Gerät benötigt keine PostgreSQL-Zugangsdaten.
2. **Verbinden und Fragen laden** lädt den Katalog und schaltet nach erfolgreicher Prüfung auf die echte Datenquelle. Ein falscher Hash, leere Daten oder ungültige Zeilen lassen den vorherigen Stand aktiv. Die Testbank wird nach dem Wechsel auch offline nicht automatisch geladen.
3. **Testdatenbank abkoppeln** entfernt nach Bestätigung die lokale Testkopie samt Testverlauf. Dieser Schritt ist endgültig für die Installation. Das unveränderliche APK-Archiv enthält weiterhin die ausgelieferte Datei. Die unten beschriebene Variante ohne Testbank lässt auch diese Datei weg.
4. **Ergebnisse senden** synchronisiert ausschließlich die noch ausstehenden Ereignisse des verbundenen Gateways. Ausformulierte Antworten und Bewertungen im Detail bleiben lokal. **Zugang entfernen** löscht die gespeicherten Zugangsdaten. Fragen und Verlauf bleiben auf dem Gerät.

Der [Schnittstellenvertrag](docs/schnittstellen.md) beschreibt das bestehende Gateway, die optionalen Bewertungsdaten und den Quizbot. Eine Test-APK benötigt für den Offline-Betrieb keine Verbindung zum Server.

## Lernplanung

Die Auswahl strebt 50 % Begriffe, 35 % Auswahlfragen und 15 % Freitext einschließlich Rechnen an. Pro Schritt gewinnt die verfügbare Gruppe mit dem höchsten Rückstand auf ihren Sollanteil. Innerhalb der Gruppe zählen Fälligkeit, Fehleranteil der letzten fünf Versuche, bisherige Versuchsanzahl, Schwierigkeit, Fokusfach und zuletzt angegebene Sicherheit. Ein kleiner Zufallsanteil variiert die Reihenfolge. Eine noch unbeantwortete Karte erhält einen Startbonus.

Fehler werden nach zehn Minuten fällig, Teiltreffer nach einer Stunde. Bei voller Punktzahl wird der bisherige Abstand entsprechend der Selbsteinschätzung angepasst. Die Obergrenze beträgt 90 Tage. Fehler und unsichere Antworten lassen sich zusätzlich sofort wiederholen. Die einzelnen Gewichte stehen in [Learning.kt](app/src/main/java/de/tomczyk/quiz/Learning.kt).

## Lokaler Build

Voraussetzungen sind ein JDK ab 17, Android SDK 36, Build Tools 35.0.0 und Python 3 für die Datenbanktests. Der Gradle Wrapper prüft die Prüfsumme der Distribution. Material 3 Expressive verwendet die experimentelle API der in Gradle festgelegten Bibliotheksversion.

```bash
# Konsistenz des mitgelieferten Bestands prüfen
python3 tools/verify.py

# Android-Tests, statische Analyse und lokal signierte Test-APK
./gradlew testDebugUnitTest lintDebug assembleDebug
python3 tools/verify.py app/build/outputs/apk/debug/app-debug.apk

# Für den späteren Betrieb ohne Testdatei
./gradlew -PwithoutSample=true assembleDebug
python3 tools/verify.py --empty app/build/outputs/apk/debug/app-debug.apk
```

Der zweite Build ersetzt die vorherige lokale Debug-APK am selben Pfad. GitHub bewahrt den Release-Build vor der Prüfung ohne Testdatenbank separat auf.

Nach Änderungen an [der Fragenquelle](tools/questions.txt) erzeugt `python3 tools/build_sample.py` die Testbank neu. Die IDs sind deterministisch. Bei inhaltlichen Änderungen am echten Bestand die Kartenversion erhöhen, damit alte Bewertungen der passenden Fassung zugeordnet bleiben.
