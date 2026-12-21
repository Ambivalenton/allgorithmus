# Wie Allgorithmus die nächste Aufgabe auswählt

## Was gespeichert wird

Die separate Geräte-Datenbank enthält den Spielstand, die aktuelle Runde, Markierungen, importierte Pakete und das Versuchsprotokoll. Die aktive Antwort und die Punkte werden in einem gemeinsamen SQLite-Vorgang verbucht. Ein erneuter Start auf der Lösungsseite löst den Bonus kein zweites Mal aus. Nur die aktive Lösungsseite braucht den eingegebenen Text. Im langfristigen Protokoll landen Aufgaben-ID, Zeitpunkt, Dauer, Ergebnis, Eingabeart, Tipp, Modus, Wiederholungsstatus, Vorhersage und Fälligkeit.

## Wie aus den Versuchen ein Lernprofil entsteht

Der Lernkern sitzt in [Memory.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Memory.kt) (`Brain`) und [Learning.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Learning.kt) (`Mind`). Er arbeitet nur auf dem Gerät. Jede Vorhersage entsteht, bevor das Ergebnis bekannt ist. Deshalb lässt sich das Protokoll nach einem Neustart Schritt für Schritt nachspielen und ergibt denselben Zustand.

1. **Gedächtnis je Begriff.** Varianten derselben Aufgabenfamilie teilen sich eine Gedächtnisspur. Wer die Definition eines Begriffs kennt, kennt nicht automatisch die Fallfrage dazu, aber das Wissen dahinter ist dasselbe. Die Spur folgt FSRS-6 mit den veröffentlichten Standardparametern: Stabilität (wie lange die Erinnerung trägt), Schwierigkeit und Abrufwahrscheinlichkeit zum jeweiligen Zeitpunkt.
2. **Antwort einordnen.** Aus jeder Antwort wird eine Bewertung von 1 bis 4. Falsch ergibt 1. Ein Treffer mit Tipp ergibt 2. Ein Treffer, der weit über der erwarteten Zeit lag, war mühsam und zählt ebenfalls als 2. Eine selbst geschriebene Antwort in weniger als 40 Prozent der erwarteten Zeit zählt als 4. Alles andere ist 3. Offene Fälle bewerten sich über den Anteil der erfüllten Stichworte. Die erwartete Zeit hängt von Format, Textlänge, Niveau und Anlagen ab.
3. **Wiederholung planen.** Nach einem klaren Fehler ist die Aufgabe nach zehn Minuten wieder dran, ein teilweise gelöster offener Fall nach einer Stunde. Sonst legt FSRS den nächsten Termin so, dass die Erinnerung dann noch zu 90 Prozent abrufbar ist, frühestens nach zwölf Stunden und spätestens nach einem Jahr. Eine Wiederholung innerhalb von zehn Minuten, etwa direkt nach der Lösung, verändert die Spur nicht. Fälligkeit ist eine Priorität, keine Sperre.
4. **Können schätzen.** Für noch nie gesehene Aufgaben schätzt ein hierarchisches Elo-Modell die Lösungswahrscheinlichkeit: allgemeines Niveau, Lernmodul, Fertigkeit, Schwierigkeit der Familie und Antwortform. Es lernt nur aus dem Teil einer Antwort, den das Gedächtnis nicht schon erklärt. Beide Teile ergeben zusammen eine Schätzung: Entweder erinnert man sich, oder man löst die Aufgabe aus dem allgemeinen Können heraus.
5. **Kalibrieren.** Ein kleiner logistischer Mischer lernt nach jeder Antwort, wie stark er dieser Schätzung vertrauen kann, ob die Familie schon bekannt ist und ob frei geschrieben wurde. Er wird zu einem sinnvollen Ausgangswert hin gezogen, damit wenige Antworten ihn nicht verbiegen. Seine Prognose steuert die Auswahl und erscheint in der Diagnose.
6. **Neuronales Netz als Zweitmeinung.** Das ursprüngliche Netz mit 20 Eingängen, zwölf verdeckten Neuronen und einem Ausgang läuft weiter mit. Es betrachtet bis zu 96 frühere, ähnliche Beobachtungen, lernt nach jeder Antwort und spielt ältere Beispiele erneut ein. Nach spätestens 512 Versuchen schiebt sich sein Fenster in Schritten von 128 Einträgen weiter. In der Simulation unten sagt es schlechter voraus als der Mischer und sogar schlechter als die bloße bisherige Trefferquote. Deshalb entscheidet es nichts. Es bleibt als Vergleichswert in der Diagnose, bis echte Verlaufsdaten ein anderes Bild zeigen.
7. **Neue Inhalte entdecken.** Die erste Reise beginnt mit AP1. Im ungefilterten adaptiven Quiz und auf neuen Karten wächst der Anteil späterer Inhalte nach 80 verschiedenen AP1-Aufgaben. Ganzzahlig abgerundet ergibt sich der erste Prozentpunkt bei 85, 32 Prozent bei 240 und höchstens 65 Prozent ab 400 verschiedenen AP1-Aufgaben. Ist ein Prüfungstermin eingetragen, bekommt der Stoff der nächsten Prüfung mehr Gewicht, je näher sie rückt. Eigene Importe erhöhen die AP1-Abdeckung nicht. Explizite Quizfilter und die Fallakten bleiben unabhängig davon zugänglich.
8. **Runde zusammenstellen.** Fällige Wiederholungen kommen zuerst, bis zu 90 Prozent der Runde. Mindestens jede zehnte Frage ist neu. Fehlen fällige Fragen, rücken neue nach. Unter den fälligen haben die am weitesten verblassten und mehrfach vergessenen Vorrang. Neue Aufgaben werden so gewählt, dass die Prognose bei etwa 78 Prozent liegt: schwer genug zum Lernen, leicht genug, um dranzubleiben. Themen und Fächer wechseln sich ab, statt im Block zu kommen. Jede Familie erscheint höchstens einmal pro Runde, und von einer Familie kommt die Variante, die am längsten nicht gefragt wurde. In den letzten sieben Tagen vor einem eingetragenen Prüfungstermin rücken auf freie Plätze Erinnerungen vor, die bis zum Prüfungsmorgen unter 95 Prozent fallen würden. Fällige Wiederholungen bleiben immer davor.
9. **Schnellrunde.** Die Schnellrunde im Quiz holt zuerst ungelöste Fehler zurück, nach Möglichkeit in einer anderen Formulierung. Danach kommen die größten Schwachstellen, dann der reguläre Plan. Sie beginnt und endet mit den beiden Fragen, die am wahrscheinlichsten gelingen. Der schwere Teil liegt in der Mitte.
10. **Übungsbedarf belegen.** Zwei unsichere Aufgaben aus unterschiedlichen Familien und ein Fehleranteil von mindestens einem Viertel sind nötig, bevor eine Schwachstelle angezeigt wird. Ein Tempohinweis braucht drei sichere, wiederholt langsame Lösungen ohne Fehler in der betrachteten Gruppe. Für offene Antworten erscheint kein solcher Hinweis.
11. **Tippfehler einordnen.** Ein einzelner Vertauscher, ein fehlender oder zusätzlicher Buchstabe und eine Ersetzung werden bei längeren Wörtern toleriert. Zahlen, kurze Kürzel und abweichende angebotene Antworten bleiben streng. Bei freien Fällen bleibt der Abgleich auf Stichwörter beschränkt.

Quiz, Schnellrunde, Fallakten und Endlosflug schreiben in dasselbe Protokoll. Jede Antwort trainiert also dasselbe Modell, egal wo sie gegeben wurde.

## Wie gut das funktioniert

Echte Verlaufsdaten von Lernenden gibt es noch nicht. Deshalb prüft [LearningOutcomeTest](../app/src/test/java/de/ambivalenton/allgorithmus/LearningOutcomeTest.kt) die Auswahl an simulierten Lernenden auf dem echten AP1-Katalog. Wichtig ist: Die simulierten Lernenden vergessen nach einem eigenen Halbwertszeit-Modell, nicht nach den FSRS-Formeln der App. Die App wird also nicht mit ihren eigenen Annahmen benotet. Jede Strategie bekommt dieselben Lernenden (sechs in der ersten Tabelle, 30 in der zweiten), dieselben Tage und gleich viele Fragen. Nach jeder Antwort zählt die Rückmeldung als Lernen, wie in der App.

**30 Tage mit je 20 Fragen, Prüfung zwei Wochen später**

| Strategie | Prüfungswissen | Geübte Familien | Davon behalten |
|---|---|---|---|
| Allgorithmus | 28,4 % | 19 % | 60,4 % |
| Leitner-Kasten (1, 2, 4, 8, 16 Tage) | 27,9 % | 15 % | 57,5 % |
| Zufällige Auswahl | 23,8 % | 67 % | 24,9 % |
| Nur neue Fragen | 22,3 % | 100 % | 22,3 % |

**43 Tage mit je 20 Fragen bis zum Prüfungstag**

| Strategie | Prüfungswissen | Geübte Familien | Davon behalten |
|---|---|---|---|
| Allgorithmus mit Prüfungstermin | 37,4 % | 25 % | 82,6 % |
| Allgorithmus ohne Termin | 37,4 % | 25 % | 82,6 % |
| Leitner-Kasten | 35,8 % | 19 % | 83,7 % |

Prüfungswissen ist der Anteil aller AP1-Begriffe, den eine Person am Prüfungsmorgen sicher weiß, ohne zu raten. Die Werte wirken niedrig, weil 600 Stunden Stoff nicht in 600 Fragen passen. Verglichen werden die Strategien untereinander.

Was die Simulation zeigt:

- Mit der vorherigen Regel (anfangs 30, später bis zu 70 Prozent Wiederholungen) lag die App mit 25,3 Prozent gleichauf mit zufälliger Auswahl. Verblassende Erinnerungen stauten sich, weil zu viel Neues dazukam. Daraus entstand die heutige Regel mit 90 Prozent. Getestet wurden 80, 90 und 100 Prozent, Prüfungen nach 3, 14 und 45 Tagen sowie 20 und 40 Fragen am Tag. Mehr Wiederholung brachte in jedem Fall mehr Wissen. 90 Prozent hält mit dem Leitner-Kasten mit und lernt dabei ein Viertel mehr Stoff kennen.
- Die Reihenfolge unter den fälligen Fragen ist fast egal. Ob die verblassteste, die leichteste oder die instabilste zuerst kommt, ändert das Ergebnis um weniger als einen halben Prozentpunkt.
- Ein eingetragener Prüfungstermin bringt bei täglichem Üben kein zusätzliches Wissen, weil ohnehin fast alles rechtzeitig wiederholt wird. Bis Version 1.1.9.1 kostete er mit 30 Tagen Vorlauf sogar einen halben Prozentpunkt, weil vorgezogene Fragen fällige verdrängten. Er lenkt aber das Gewicht auf den Stoff der richtigen Prüfung.

**Prognosegüte nach den ersten 100 Antworten (3.000 Antworten)**

| Modell | LogLoss | Brier | AUC | Kalibrierfehler (ECE) |
|---|---|---|---|---|
| Mischer (steuert die Auswahl) | 0,599 | 0,204 | 0,632 | 0,048 |
| FSRS allein (nur bekannte Familien) | 0,608 | 0,204 | 0,652 | 0,112 |
| Neuronales Netz | 0,657 | 0,232 | 0,614 | 0,119 |
| Bisherige Trefferquote | 0,633 | 0,220 | 0,549 | 0,087 |
| Elo allein | 1,311 | 0,442 | 0,460 | 0,423 |

Kleinere Werte sind bei LogLoss, Brier und ECE besser, größere bei AUC. Der Mischer sagt am genauesten und am ehrlichsten voraus: Wenn er 70 Prozent meldet, stimmt es auch ungefähr in 70 Prozent der Fälle. FSRS trennt bekannte Familien etwas schärfer, überschätzt aber die eigene Sicherheit. Elo allein wirkt schlecht, weil es das Gedächtnis absichtlich nicht kennt. Es ist ein Baustein für neue Aufgaben, keine eigene Prognose.

Grenzen: Das ist der Beleg aus einem Modell, keine Studie mit Menschen. Die simulierten Lernenden vergessen gleichmäßiger als echte. Ob die Abwechslung zwischen den Varianten eines Begriffs echtes Verständnis fördert, kann die Simulation nicht messen, weil sie Wissen je Familie zählt. Eine sinnvolle nächste Auswertung vergleicht mit freiwillig exportierten Verläufen die Prognosen des Mischers mit einer einfachen Wiederholungsregel, jeweils vor der nächsten Antwort, und hält dabei Personen in Training und Test getrennt.

## Wiederspielwert

[VoyageTest](../app/src/test/java/de/ambivalenton/allgorithmus/VoyageTest.kt) lässt simulierte Piloten durch den Endlosflug spielen. Für 30 gleich starke Flüge (90 Prozent Wissen, alle Piloten im Wechsel) ergab sich:

- Zwei Endbauten teilen im Schnitt nur 24 Prozent ihrer Module. Kein Endbau kam doppelt vor. 30 der 63 Module landeten in mindestens einem Endbau, alle 63 tauchten im Laden auf. Der simulierte Pilot folgt dabei immer derselben festen Modulrangliste. Echte Spielende bauen also vielfältiger.
- Von 360 Sternsystemen (30 Flüge, je zwölf Systeme) waren 358 verschieden. Nur die kleinen Startsysteme wiederholen sich selten. Ein Flug sieht in zwölf Systemen im Schnitt drei verschiedene Zentren: Einzelstern, Doppel- und Dreifachstern, Schwarzes Loch oder Supernova.
- Zehn verschiedene Rivalen eröffneten die Flüge. Zwei Flüge teilen in den ersten sieben Systemen im Schnitt nur 23 Prozent ihrer Rivalen.
- Wie weit ein Flug geht, entscheidet das Wissen: Mit 60 Prozent endet ein Flug im Schnitt in System 5, mit 80 Prozent in System 9 bis 10, mit 95 Prozent in System 14. Der beste simulierte Flug kam bis System 40.

## Fragenpakete

1. Im Profil ein Thema wählen oder das vorgeschlagene Lernziel übernehmen. Der Prompt kombiniert den Fachkontext mit verdichteten Hinweisen und einer Formatvorgabe.
2. Den Text kopieren und in der gewählten KI verwenden. Der Nutzer entscheidet über die externe Weitergabe. Das Gerät lädt kein Sprachmodell und versendet keine Daten.
3. Die Antwort als UTF-8-Markdown öffnen oder als Text einfügen. [beispiel.md](beispiel.md) ist eine vollständige Testdatei.
4. Die App akzeptiert maximal 512 KiB und 100 Aufgaben pro Paket. Sie prüft Felder, Musterlösung, Optionsbezug und Dubletten. Bei Formatfehlern bleibt der Import gesperrt. Doppelte Aufgaben werden ausgefiltert. Das Dateiformat erlaubt keine Ausführung von Skripten.
5. Inhalt und Lösungsweg in der Vorschau prüfen. Eine technisch konsistente Musterlösung kann fachlich falsch sein. Erst nach Freigabe wird das Paket im Quiz aktiv. Abschalten entfernt seine Versuche aus dem aktiven Modell. Die Daten bleiben lokal für eine spätere Aktivierung erhalten.
