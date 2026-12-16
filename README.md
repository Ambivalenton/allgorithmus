# Lernwelle

Eine deutschsprachige Android-App für Lernrunden aus dem Homelab. Ab Android 8, mit Kotlin, Jetpack Compose, Material 3 Expressive und SQLite. Beim ersten Start ist kein Konto und kein Server erforderlich.

## APK herunterladen

[Neueste signierte APK](https://github.com/Ambivalenton/quizapp/releases/latest/download/Lernwelle.apk) · [Alle Releases](https://github.com/Ambivalenton/quizapp/releases) · [Builds](https://github.com/Ambivalenton/quizapp/actions/workflows/android.yml)

Bei einem Push auf main prüft GitHub Actions die App samt Testfragen und den Start ohne Beispieldaten. Ein eigener Job auf einem frischen Runner signiert den geprüften Release-Build mit dem geschützten Repository-Secret LERNWELLE_APK_SIGNER. Die Signatur, der öffentliche Zertifikatsfingerabdruck und die heruntergeladene APK werden geprüft. Die signierte Datei und eine SHA-256-Prüfsumme erscheinen in einem eigenen Release pro Build. Pull Requests und andere Branches veröffentlichen keine APK.

Der private Schlüssel darf weder ersetzt noch in Git eingecheckt werden. Der feste Zertifikatsfingerabdruck steht im Workflow. Ältere lokale Debug-APKs haben eine andere Signatur. Android kann die GitHub-Version in diesem Fall nicht direkt darüber installieren. Vor einer Deinstallation den Lernstand sichern, da lokale Daten beim Löschen der App verloren gehen. Der separate Wellenritt-Prototyp verwendet einen anderen Paketnamen.

## Lernwelle 2.0

Auf dem Startbildschirm stehen Wellenritt und Quiz. Mit der Navigationspille oder einem Wisch wechselst du zwischen dem Spiel und der Quizplanung. Im Profil oben rechts findest du die Fragenpakete, den Katalog, den Atlas und das Homelab. Die reduzierte Bewegung heißt „Ruhige See“.

### Wellenritt

Wähle Luna, Byte, Pip, Ruby oder Bo. Nach sechs Abschnitten wartet der Boss. Helle Verbindungen zeigen die möglichen nächsten Schritte. Tippe auf spätere Inseln, um sie vorab zu prüfen. Am Nachtmarkt wählst du einen Platz und dann einen Joker oder ziehst den Joker hoch. Bei vollem Inventar wird der ausgewählte Platz ersetzt. Byte hat vier Plätze und kann einen Effekt doppelt auslösen. Alle anderen haben fünf Plätze. Ein Booster kann keinen weiteren Booster kopieren.

Mit jeder neuen Seekarte steigt der Anteil freier Eingaben bis 55 %. Auf der Sturmfront kannst du die Uhr freiwillig einschalten. Die Flut steigt mit den Inseln. Offene Aufgaben werden selbst eingeschätzt und kosten keine Herzen. Eine Insel wird nach jeder Abgabe zusammen mit der Antwort gespeichert. Quiz und Spiel haben getrennte Spielstände je Quelle.

Die erste Karte endet bei Graf Skonto. Die übrigen 29 Begegnungen haben jeweils drei eigene Aufgaben im gemeinsamen Phasenablauf. Im Quiz kannst du sie direkt unter **Boss-Training** ausprobieren. Ohne vollständiges Themenpaket nutzt die Karte einen allgemeinen Fragenmix. Der klassische kurze Lauf mit seinem alten Atlas ist zum Weiterspielen im Profil archiviert. Bereits laufende Endlosreisen behalten ihre früheren Regeln bis zum Neustart eines Laufs.

### Quiz

**Anpassen** kombiniert Fächer, Themen pro Fach, Lernfelder, Prüfungsbezug, Stufen und Antwortformen. Leere Listen lassen alles zu. Markierungen, Minuten oder Anzahl und die Ergebnisanzeige steuerst du dort ebenfalls. Benenne deine Auswahl zum Speichern. „Lernbedarf“ kombiniert die lokale Prognose mit fälligen und neuen Fragen. Der Zufallsmodus mischt unabhängig von der Prognose.

In der Fallakte „Sperrmüll digital“ lassen sich noch offene Teilaufgaben direkt anwählen und Angaben markieren. Bei offenen Antworten bewertest du Kriterien nach dem Vergleich mit dem Lösungsvorschlag. Öffne in der Prüfung nach Abschluss die jeweilige Antwort und speichere die Selbstbewertung.

### Eigene Pakete

Unter **Lernstand → Passende Fragen erstellen** erzeugst du den Auftrag lokal. Er enthält keine abgegebenen Antworten. Kopiere ihn selbst in ein Werkzeug deiner Wahl. Unter **Profil → Fragenpakete → Import** kannst du Markdown aus einer Datei oder der Zwischenablage prüfen. Die App sendet von sich aus keine Texte. Format und Tests stehen in [Neukonzeption](docs/neukonzeption.md).

## Eigener Testbestand

Die Test-APK enthält eine eigenständige SQLite-Datenbank aus dem [KDM-Übungskatalog](docs/katalog.md). Das [gemeinsame Schema](app/src/main/assets/catalog.sql) gilt ebenso für die lokale Kopie der Serverfragen. Die App hat keine fest eingebauten Übungsfragen im Kotlin-Code. Die Textquelle für die Reproduktion wird nicht in die APK gepackt.

| Aufgaben | Anzahl | Auswertung |
| --- | ---: | --- |
| Einfachauswahl | 1.300 | Eine richtige Option oder ein eigener Begriff |
| Mehrfachauswahl | 254 | Alle Treffer auswählen oder mit Komma getrennt eingeben |
| Lückentext | 222 | Fehlender Begriff oder passende Variante |
| Rechnen | 222 | Zahlenwert, optionale Einheit und absolute Toleranz |
| Offene Aufgabe | 222 | Kriterien selbst einschätzen |

Die [Quellen und die Konstruktion der 2.220 Übungen](docs/katalog.md) zeigen auch die Grenzen der Bewertung. Insbesondere können richtige eigene Formulierungen vom Wortabgleich abweichen.

## Auf den echten Bestand wechseln

1. Über **Profil → Homelab** die HTTPS-Adresse des Gateways im eigenen Tailnet und den passenden Zugangsschlüssel eintragen. Das Gateway benötigt mindestens eine freigegebene Karte. Das Gerät benötigt keine PostgreSQL-Zugangsdaten.
2. **Verbinden und Fragen laden** lädt den Katalog und schaltet nach erfolgreicher Prüfung auf die echte Datenquelle. Ein falscher Hash, leere Daten oder ungültige Zeilen lassen den vorherigen Stand aktiv. Die Testbank wird nach dem Wechsel auch offline nicht automatisch geladen.
3. **Testdatenbank abkoppeln** entfernt nach Bestätigung die lokale Testkopie samt Testverlauf. Dieser Schritt ist endgültig für die Installation. Das unveränderliche APK-Archiv enthält weiterhin die ausgelieferte Datei. Die unten beschriebene Variante ohne Testbank lässt auch diese Datei weg.
4. **Ergebnisse senden** synchronisiert ausschließlich die noch ausstehenden Ereignisse des verbundenen Gateways. Ausformulierte Antworten und Bewertungen im Detail bleiben lokal. **Zugang entfernen** löscht die gespeicherten Zugangsdaten. Fragen und Verlauf bleiben auf dem Gerät.

Der [Schnittstellenvertrag](docs/schnittstellen.md) beschreibt das bestehende Gateway, die optionalen Bewertungsdaten und den Quizbot. Eine Test-APK benötigt für den Offline-Betrieb keine Verbindung zum Server.

## Lernplanung

Die App kombiniert die bisherige Intervalllogik mit einem kleinen lokalen Netz. Die unveränderte Quotenfunktion bleibt für klassische Runden verfügbar. Bei einer persönlichen Runde mit zehn Aufgaben sind zunächst vier gezielte Übungen, drei Wiederholungen, zwei neue Fälle und eine Gegenprobe vorgesehen. Bei knappen Beständen rücken andere geeignete Karten nach. Die Kataloganteile sind keine feste Vorgabe für die nächste Runde.

Fehler werden nach zehn Minuten fällig, Teiltreffer nach einer Stunde. Bei voller Punktzahl wird der bisherige Abstand entsprechend der Selbsteinschätzung angepasst. Die Obergrenze beträgt 90 Tage. Fehler und unsichere Antworten lassen sich zusätzlich sofort wiederholen. Die einzelnen Gewichte stehen in [Learning.kt](app/src/main/java/de/tomczyk/quiz/Learning.kt).

## Lokaler Build

Voraussetzungen sind ein JDK ab 17, Android SDK 36, Build Tools 35.0.0 und Python ab 3.10 für den Katalog und die Datenbanktests. Der Gradle Wrapper prüft die Prüfsumme der Distribution. Material 3 Expressive verwendet die experimentelle API der in Gradle festgelegten Bibliotheksversion.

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

Gradle erzeugt die Testbank aus den Quellen bei Bedarf neu. Die IDs sind deterministisch. Bei inhaltlichen Änderungen am echten Bestand die Kartenversion erhöhen, damit alte Bewertungen der passenden Fassung zugeordnet bleiben.
