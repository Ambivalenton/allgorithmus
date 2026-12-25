# Lunas siebter Himmel

Im **Bordcomputer** unter **Einstellungen → Klang und Haptik → Probehören** kannst du mit den Pfeilen durch alle Stücke wechseln. „Richtig“ und „Falsch“ spielen jeweils die nächste Antwortvariante. Für die Hörprobe gelten die beiden Schalter für Musik und Effekttöne. Beim Schließen übernimmt wieder die Musik des Spiels.

## Sieben Viertel im Orbit

Das Hauptthema läuft mit 96 Schlägen pro Minute. Seine 32 Takte dauern 2 Minuten und 20 Sekunden. Zu Beginn teilen Bass und Schlagzeug den Takt in drei, zwei und zwei Schläge. Nach acht Takten wandert die lange Gruppe ans Ende. In der Mitte ziehen sich die Trommeln zurück und die Harmonien wechseln von Dur nach Moll. Beim letzten Durchgang antworten hohe Glastöne auf die Melodie des E-Pianos. Die Prüfungskommission greift den Anfang in d-Moll auf.

Der Orbit behält beim Wechsel zu einer Sonne seine Abspielposition. Die Musik der Sonne beginnt, sobald der zweite Player bereit ist. Beide Stücke überblenden sich für knapp eine Sekunde. Bei einer Antwort sinkt die Musiklautstärke kurz ab. Die Tonspuren der [Vorgeschichte](geschichte.md) bleiben separat an die Bilder gekoppelt.

## Musik der Sonnen

| Begegnung | Stück | Takt | BPM |
| --- | --- | --- | ---: |
| Graf Skonto | Zwei Prozent Swing | 4/4 | 107 |
| Wünschdirwas | Eine Sternschnuppe mehr | 3/4 | 94 |
| Docktor Wackelkontakt | Einmal neu einstecken | 4/4 | 122 |
| Lizenzkrake | Acht Arme tief | 6/4 | 112 |
| Sub-Netti | Geteilte Galaxie | 5/4 | 115 |
| Lord Latenz | Späte Antwort | 4/4 | 82 |
| Ticketoni | Dringend, dringender | 4/4 | 128 |
| Doppelmoppel | Zwei im Spiegel | 4/4 | 102 |
| Jochen Join | Gemeinsamer Schlüssel | 4/4 | 108 |
| Gräfin NULL | Die fehlende Eins | 3/4 | 88 |
| Komma Kalle | Satzzeichen-Samba | 4/4 | 118 |
| Schleifenheinz | Einmal um den Ring | 7/4 | 119 |
| Frau Freigabe | Siegel im Sternenstaub | 4/4 | 98 |
| Bilanzakrobatin | Auf dem Drahtseil | 5/4 | 110 |
| Rudi Rendite | Steile Kurve | 4/4 | 126 |
| Deckungsbeiträger | Über der Schwelle | 4/4 | 96 |
| Abschreibär | Kleine schwere Schritte | 3/4 | 85 |
| Leasingsirene | Die fünfte Welle | 6/4 | 101 |
| Faximilian | Papierflieger | 4/4 | 116 |
| Else ERP | Alles greift ineinander | 4/4 | 112 |
| Flaschenhals | Nadelöhr | 4/4 | 99 |
| Käpt’n Kritischer Pfad | Kein Tag Puffer | 6/4 | 124 |
| Frau Änderungswunsch | Kleine Planänderung | 5/4 | 113 |
| Abnahmegeist | Spuren im Nebel | 3/4 | 87 |
| Abo-Kadabra | Immer zum Ersten | 4/4 | 118 |
| Professor Stichprobe | Jede dritte Note | 5/4 | 104 |
| Datenelster | Glänzende Fundstücke | 4/4 | 129 |
| Baron Backup | Sicherer Hafen | 4/4 | 93 |
| Tarif Tanja | Geben und Nehmen | 4/4 | 110 |
| Geschäftsführung | Drei Sätze | 7/4 | 117 |
| Prüfungskommission | Die letzte Frage | 7/4 | 101 |
| Singularität | Hinter dem Licht | 5/4 | 80 |

Die letzte Zeile gehört zum Schwarzen Loch. Die 30 regulären Sonnen und die Prüfungskommission zählen zur Sammlung. Bei Doppelmoppel wiederholt die zweite Stimme die erste vier Achtel später. Gräfin NULL lässt den Anfang des Takts frei. Rudi Rendites Motiv steigt mit der Akkordfolge an. Bei Flaschenhals rücken die äußeren Töne immer weiter zusammen.

## Was die Töne bedeuten

- Bei richtigen Lösungen steigen kurze, helle Tonfolgen auf. Bei einem Fehler gehen gedämpfte Töne abwärts. Beide Gruppen werden getrennt gemischt. Erst wenn alle 16 Treffer oder 14 Fehlversuche einmal zu hören waren, beginnt die jeweilige Gruppe von vorn.
- Bei der Zündung steigt die Tonhöhe mit den Rechenschritten. Große Multiplikatoren bekommen einen hellen Akzent. Das Überschreiten des Punkteziels, der neue Lerntag und das Erwachen einer Sonne haben eigene Schlussklänge.
- Ein Tipp auf die Crew löst je nach Figur ein anderes Geräusch aus. Luna schnurrt, Bit antwortet mit zwei kurzen Impulsen und bei Otta klingt die Münze mit.

## Erzeugung und Prüfung

Die App braucht zum Abspielen weder eine Netzwerkverbindung noch einen Synthesizer. Der Gradle-Schritt `renderScore` liest die Partituren in [score.py](../tools/score.py) und [encounters.py](../tools/encounters.py) sowie die Effekte in [effects.py](../tools/effects.py). [OrbitSynth.java](../tools/OrbitSynth.java) läuft einmal mit dem JDK des Builds. Die Noten, die Hallfahnen und die Positionen im Stereo-Panorama werden vor dem Verpacken berechnet. Musik wird mit FFmpeg als Ogg Vorbis gespeichert, kurze Effekte als Mono-WAV für den Android SoundPool. Ohne FFmpeg schreibt das Skript auch die Musik als WAV. Das benötigt mehr Platz.

```sh
# Alle Stücke und Effekte in einem separaten Build-Ordner anhören und prüfen
python3 tools/soundtrack.py build/hoerprobe
# Partituren, Zuordnung der Figuren und Fragenkatalog prüfen
python3 tools/verify.py
# Zusätzlich die verpackten Dateien im fertigen APK prüfen
python3 tools/verify.py app/build/outputs/apk/release/app-release-unsigned.apk
```

Der erste Befehl erzeugt die Audiodateien in `build/hoerprobe`. Dort lassen sie sich mit einem lokalen Player öffnen. Die Prüfungen vergleichen unter anderem die Reihenfolge der Figuren und die exakten Längen aller Tonspuren in Samples.
