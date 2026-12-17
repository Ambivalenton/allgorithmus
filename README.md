# Learnaut

**Die Sternenreise und das Quiz für Kaufleute für Digitalisierungsmanagement.** Android ab 8.0, Kotlin, Jetpack Compose, Material 3 Expressive. Die [signierte APK](https://github.com/Ambivalenton/quizapp/releases/latest/download/Learnaut.apk) liegt im privaten GitHub-Release.

Learnaut ist das Update für Lunaut. Die Android-Kennung `de.tomczyk.lunaut`, der Signaturschlüssel und die Datenbank bleiben erhalten. Installiere das Update direkt über die bestehende App. Eine Deinstallation löscht den lokalen Verlauf.

## Neu im Fragenkatalog

- 5.808 Übungen für Kaufleute für Digitalisierungsmanagement. Sechs Prüfungsfälle ergänzen den Katalog um 36 zusammenhängende Teilaufgaben mit gemeinsamen Unterlagen.
- Abwechslungsreichere Einstiege und Lückentexte. In gemischten Runden sucht Learnaut nach einer anderen Formulierung, wenn sich zwei Vorlagen ähneln. Zusammenhängende Fallakten behalten ihre Reihenfolge.
- 86 Schaubildaufgaben mit 43 vergrößerbaren Anlagen. Neue Tabellen und Verlaufsgrafiken zeigen zum Beispiel Importfehler, Servicezeiten und Projektmessungen.
- Zusätzliche Erklärungen zu Rechenwegen und ausgewählten falschen Antworten. Öffne [Katalog und Quellen](docs/katalog.md), um die Abdeckung nach Lernfeld und Prüfungsschwerpunkt zu sehen.

## Neu in 1.0.5

- Sterne, Planeten und Monde tragen Namen aus derselben Schrift, demselben Ziffern- oder Zeichensatz wie ihr Sternensystem. Mondfunktionen und Bossfiguren bleiben als eigene Angaben sichtbar.
- Die 600 Aufgaben mit der bisherigen Handbuch-Einleitung wurden neu formuliert. 166 davon haben individuell geschriebene Fälle aus Betrieb und Ausbildung. Die Aufgabenkennungen und Antwortschlüssel bleiben erhalten.

## Neu in 1.0.4

„Impressum & Hilfe“ ist über das Einstellungssymbol unter „Design“ und während der Reise direkt im Bordcomputer erreichbar. Der Dialog nennt den Projektverantwortlichen, erklärt den Einsatz von KI und zeigt, wie sich unsichere Aufgaben für die Nachprüfung merken lassen.

## Neu in 1.0.3

- Zwei, drei und vier Optionen in den ersten drei Systemen. Lücken ab 4, Mehrfachwahl ab 5, getippte Kurzantworten ab 6, Rechenaufträge ab 7, Countdown ab 9 und besondere Bossregeln ab 10. Der bewusst gewählte Hardcore-Modus lässt die Antwortvorgaben sofort weg.
- Monde und Planeten ziehen auf ihren Bahnen. Ringe umschließen einen Teil der Planeten. Die Sternenkarte zeigt neue Namensmuster. Der Shop verkauft Module für Funken. Im Bordcomputer erscheinen Reise und Quiz. Eine geparkte Aufgabe behält ihren Zeitstand und Entwurf.
- [30 Bossmotive und ein Stück für die Singularität](tools/encounters.py). Aktiviere Musik im Bordcomputer oder unter Design.
- [Lokale Top 30 und Plan für Online-Saisons](docs/rangliste.md). Der Punkteverlauf zeigt neue Rekorde und einzelne Multiplikatoren. Getippte Antworten erlauben kleine Fehler in längeren Wörtern. Bei zwei Antworten zeigt die Auswertung richtige und falsche Teile einzeln.
- [180 weitere Übungen und Rahmenplanabgleich](docs/rahmenplan.md). Für 42 Aufgaben gibt es vergrößerbare Schaubilder. Im adaptiven Modus startet das Lernen mit AP1. Fällige Fehler erhalten mit der Zeit mehr Gewicht.

## Neu in 1.0.2

- **Flugkarte.** Jede Bahn hat eine eigene Neigung und eine leicht unterschiedliche Form. Alle Bahnen verwenden die kürzere Bildschirmkante als Maßstab. Die Monde bleiben im sichtbaren Bereich. Ein Tipp auf das Modulband öffnet den Bordcomputer.
- **Aufgaben.** Prüfen und Weiter bleiben unter dem scrollbaren Inhalt erreichbar. Der fehlende Begriff landet direkt im Satz. Bei einem Fehler fallen die Buchstaben der Eingabe auseinander, danach erscheint der richtige Begriff. Die weiteren Formate zeigen passende Lösungen, etwa hervorgehobene Auswahlzeilen und einzeln einfliegende Ziffern.
- **Punkte.** Die Welle reagiert auf die Berechnung. Die Anzeige nennt Auslöser, Rechenoperation und Zwischenstand. Tippe auf die Anzeige, um die Rechnung zu öffnen oder erneut abzuspielen. Jeder Zwischenstand wird zusammen mit der Antwort gespeichert. Eine Wiederholung zahlt keine Punkte aus. Eine Halbierung durch einen Tipp rundet auf ganze Punkte ab.
- **Module.** Das Motiv steht für den Auslöser. Form und kleines Siegel stehen für den Effekt. Im Shop zeigt ein Tipp auf den belegten Platz dessen Details und die Verkaufsoption.
- **Tagessterne.** Die erste eigene Antwort des Ortskalendertags zählt, auch wenn sie falsch ist. Überspringen und Zeitablauf zählen nicht. Der Tagesstern auf der Startseite öffnet die letzten sieben Tage und die längste Serie. Bis zum Ende des Folgetags kann die Serie fortgesetzt werden. Von älteren Spielständen werden Tage mit mindestens einer Antwort mit Punkten angerechnet, da das alte Protokoll Überspringen und Fehler nicht trennt.
- **Erinnerungen.** Im Profil kann der Nutzer freiwillig eine Uhrzeit einstellen. Erst nach Aktivierung fragt die App auf Android ab 13 nach der Berechtigung. Android bestimmt die genaue Zustellzeit. Die App plant eine lokale Erinnerung und unterdrückt sie, wenn der Tagesstern schon erreicht wurde oder die Erinnerung mehr als 90 Minuten verspätet wäre. Die Planung berücksichtigt Neustarts sowie Zeit- und Zonenwechsel. Es gibt keine Serververbindung.
- **Klang und Haptik.** Unter Design sind Effekttöne und Haptik anfangs an, die Musik ist aus. Android respektiert die Systemvorgaben für haptisches Feedback. Die Musik läuft nur im Vordergrund. [Sternenpost und neun Effekte](tools/soundtrack.py) werden aus eigenen Notenfolgen mit Sinusoszillatoren, Hüllkurven und Harmonischen beim Build erzeugt. Die APK enthält die fertigen PCM-Dateien. Die Komposition verwendet keine externen Samples, Aufnahmen oder Soundfonts.

## Neu in 1.0.1

Jeder Planet hat eine eigene Bahn. Die Farbe steht für das Fach und das Symbol für die Aufgabenform. Tippe auf einen Planeten, um seine Monde zu sehen. Ein zweiter Tipp auf einen Mond zeigt den Bonus und die Aufgabenform. Erst die untere Aktion bestätigt das Ziel. Das Kreuz oben führt zur Karte zurück. Dein Platz auf der bisherigen Reise bleibt erhalten.

Das Reglersymbol auf dem Startbildschirm öffnet direkt die Designs. Auf der Karte erreichst du sie über Bordcomputer, Diagrammsymbol und Design. Zur Auswahl stehen Hell, Dunkel, AMOLED, Systemfarbe, Bunt und Schwarz-Weiß. Die Systemfarbe folgt auf Android ab 12 der Gerätepalette, auf älteren Geräten der Helligkeit. Ein adaptives Symbol mit eigener monochromer Ebene erlaubt dem Launcher, das Symbol unabhängig davon einzufärben. Die entsprechende Einstellung des Launchers muss aktiv sein.

## Zwei Wege ins Training

- **Reise**. Luna fängt einen Fehler pro System ab. Bit belohnt Serien. Vega bringt mehr Punkte und Funken von Monden mit. Tippe auf einen unbesuchten Planeten und entscheide dich vor dem Start zwischen dem Shop mit anschließender Mission und einem der Monde. Die Entscheidung bindet diese Umlaufbahn für den aktuellen Besuch.
- **Quiz**. Kombiniere Fach, Thema, Prüfungsteil, Lernfeld, Niveau, Format, Umfang und Uhr. Wähle eine zufällige Runde, Lernbedarf, markierte Aufgaben, offene Fehler, eigene Importe oder eine zusammenhängende Fallakte. Unter „Fallakte“ findest du auch die neuen Prüfungsfälle. Wechsle während der Bearbeitung unter „Unterlagen“ zwischen den Anlagen A bis D. In den bisherigen Angebotsfällen kannst du Zeilen markieren. Mit „Freitext“ verschwindet die Auswahl im Quiz, mit „Hardcore“ auf der Reise. Bei Mehrfachwahl trennst du zwei Antworten mit einem Semikolon.

Das Diagrammsymbol oben rechts öffnet das Lernprofil und den Import. In der Reise liegt der Zugang auch im Bordcomputer. Bei einer laufenden Aufgabe kannst du die App schließen. Learnaut speichert die letzte abgegebene Antwort und setzt die Bearbeitungszeit beim Wechsel in den Hintergrund aus. Das Kreuz zum Aufgeben einer laufenden Reise verlangt eine Bestätigung.

## Spielregeln

Der erste Sektor bietet drei Planeten und zwei Sonnen zum Einstieg. Spätere Sektoren enthalten null bis dreizehn Planeten mit jeweils null bis drei Monden. Die Karte entsteht aus dem Startwert des Laufs und der Sektornummer. Für jedes System ist eine von bis zu drei Sonnen zu besiegen. Ab System 10 liegt die Chance für eine Singularität pro System bei 2 %. Hier entfällt die Auswahl, die Zeit ist kürzer und höchstens eine falsche Antwort ist erlaubt.

Jedes Modul hat einen Auslöser und einen Effekt. Anfangs passen sechs Module an Bord. Eine besiegte Sonne erweitert das Limit um eins, eine Singularität um drei. Die zwölf Auslöser und neun Effekte ergeben 108 Kombinationen. Ein Beispiel für eine Synergie ist „Abakus · Relais“ zusammen mit „Tinte · Kaskade“. Wenn du rechnest und die Antwort eintippst, greifen beide Multiplikatoren. Module lassen sich im Shop verkaufen. Die Preise und drei Angebote hängen vom Ziel ab.

Die Basis hängt von Niveau, Antwortform und Tempo ab. Zuerst erhöhen die aktiven Module die Basis, dann folgen Serie, Pilot, Ziel und Multiplikatoren. Eine genutzte Hilfe halbiert den Zuwachs. Der Gesamtstand wird als ganze Zahl beliebiger Länge gespeichert. Die Anzeige kürzt ab 13 Stellen. Für einen Sektorwechsel verdoppelt sich die Basis bis zur technischen Grenze von 4.096 Verdopplungen. Danach läuft die Reise weiter. Bei fünf Planetenfragen bzw. acht normalen Bossfragen ist die Länge gedeckelt. Besondere Gegner können weitere Fragen hinzufügen.

## Katalog und persönliches Lernmodell

Der [Katalog](docs/katalog.md) enthält 5.808 eigene Übungsaufgaben mit Varianten. Das Quiz kann [Markdown-Pakete](docs/beispiel.md) ergänzen. Unter „Fragenpakete“ erzeugt die App auf Wunsch einen kopierbaren Prompt aus festen Bausteinen. Die Wahl der externen KI und das Übertragen des Texts bleiben dir überlassen. Die App hat keine Internetberechtigung. Jeder Import erfordert eine Bestätigung, ist deaktivierbar und kann die Highscore-Wertung nicht direkt verändern.

Das lokale Lernmodell kombiniert die letzten Versuche mit einer zeitlich gewichteten Ähnlichkeitssuche und einem kleinen neuronalen Netz. Der technische Ablauf, die Grenzen und die Prüfschritte stehen in [Lernmodell und Auswertung](docs/lernen.md).

## Bauen und prüfen

Erforderlich sind JDK 17 oder 21, das Android SDK mit Plattform 36 und Build Tools 35.0.0 sowie Python ab 3.10. Der Wrapper legt die Gradle-Version fest.

```sh
# Datenbank neu aufbauen und auf vollständige Zuordnungen prüfen
python3 tools/verify.py

# Android-Tests, statische Analyse und unsignierte Release-APK
./gradlew testDebugUnitTest lintDebug assembleRelease
python3 tools/verify.py app/build/outputs/apk/release/app-release-unsigned.apk

# Leere Installation für eigene Pakete oder den Wechsel des Kataloglieferanten
./gradlew -PwithoutSample=true assembleDebug testDebugUnitTest --tests '*FlowTest.firstStartReflectsBundledCatalog'
python3 tools/verify.py --empty app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions prüft beide Builds und legt die gerenderten Android-Ansichten als Workflow-Artefakt ab. Nur ein erfolgreicher Stand von `main` gelangt zum Signieren. Der Signierschlüssel ist ein Repository-Secret. Der Workflow verifiziert das Zertifikat, veröffentlicht die APK und die SHA-256-Prüfsumme und lädt die APK für den Bytevergleich erneut herunter.

Die erste erfolgreiche Veröffentlichung heißt `lunaut-1.0`. Danach folgen 1.0.1 bis 1.0.9, anschließend 1.1, 1.1.1 und so weiter. Die laufende Nummer entsteht aus den veröffentlichten Lunaut- und Learnaut-Tags. Ein fehlgeschlagener Test verbraucht keine Nummer. Für die Produktion stets den Workflow verwenden.
