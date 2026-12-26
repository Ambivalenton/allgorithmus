# Wie Allgorithmus die nächste Aufgabe auswählt

## Was gespeichert wird

Die separate Geräte-Datenbank enthält den Spielstand, die aktuelle Runde, Markierungen, importierte Pakete und das Versuchsprotokoll. Die aktive Antwort und die Punkte werden in einem gemeinsamen SQLite-Vorgang verbucht. Ein erneuter Start auf der Lösungsseite löst den Bonus kein zweites Mal aus. Nur die aktive Lösungsseite braucht den eingegebenen Text. Im langfristigen Protokoll landen Aufgaben-ID, Zeitpunkt, Dauer, Ergebnis, Eingabeart, Tipp, Modus, Wiederholungsstatus, Vorhersage und Fälligkeit. Dazu zählt `Playtime`, wie lange die App im Vordergrund war. Auch diese Zahl bleibt auf dem Gerät.

## Wie aus den Versuchen ein Lernprofil entsteht

Der Lernkern sitzt in [Memory.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Memory.kt) (`Brain`) und [Learning.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Learning.kt) (`Mind`). Er arbeitet nur auf dem Gerät. Jede Vorhersage entsteht, bevor das Ergebnis bekannt ist. Deshalb lässt sich das Protokoll nach einem Neustart Schritt für Schritt nachspielen und ergibt denselben Zustand.

1. **Gedächtnis je Begriff.** Varianten derselben Aufgabenfamilie teilen sich eine Gedächtnisspur. Wer die Definition eines Begriffs kennt, kennt nicht automatisch die Fallfrage dazu, aber das Wissen dahinter ist dasselbe. Die Spur folgt FSRS-6 mit den veröffentlichten Standardparametern: Stabilität (wie lange die Erinnerung trägt), Schwierigkeit und Abrufwahrscheinlichkeit zum jeweiligen Zeitpunkt.
2. **Antwort einordnen.** Aus jeder Antwort wird eine Bewertung von 1 bis 4. Falsch ergibt 1. Ein Treffer mit Tipp ergibt 2. Ein Treffer, der weit über der erwarteten Zeit lag, war mühsam und zählt ebenfalls als 2. Eine selbst geschriebene Antwort in weniger als 40 Prozent der erwarteten Zeit zählt als 4. Alles andere ist 3. Offene Fälle bewerten sich über den Anteil der erfüllten Stichworte. Die erwartete Zeit hängt von Format, Textlänge, Niveau und Anlagen ab.
3. **Wiederholung planen.** Nach einem klaren Fehler ist die Aufgabe nach zehn Minuten wieder dran, ein teilweise gelöster offener Fall nach einer Stunde. Sonst legt FSRS den nächsten Termin so, dass die Erinnerung dann noch zu 80 Prozent abrufbar ist, frühestens nach zwölf Stunden und spätestens nach einem Jahr. Bei so viel Stoff bringt dieser Wert mehr als 90 Prozent: Es bleibt Zeit für Neues, und ein etwas mühsamer Abruf festigt stärker. Eine Wiederholung innerhalb von zehn Minuten, etwa direkt nach der Lösung, verändert die Spur nicht. Fälligkeit ist eine Priorität, keine Sperre.
4. **Persönliches Vergessen.** Menschen vergessen unterschiedlich schnell. Ein einziger Faktor zwischen 1/16 und 16 streckt oder staucht deshalb alle Gedächtnisspuren (`Hold`). Er wird aus jeder Antwort geschätzt, die mit Abstand auf eine frühere folgt, und bleibt nahe 1, bis genug Antworten vorliegen. Ein Faktor braucht viel weniger Antworten als eine Anpassung aller 21 FSRS-Parameter.
5. **Können schätzen.** Für noch nie gesehene Aufgaben schätzt ein hierarchisches Elo-Modell die Lösungswahrscheinlichkeit: allgemeines Niveau, Lernmodul, Fertigkeit, Schwierigkeit der Familie und Antwortform. Es lernt nur aus dem Teil einer Antwort, den das Gedächtnis nicht schon erklärt. Beide Teile ergeben zusammen eine Schätzung: Entweder erinnert man sich, oder man löst die Aufgabe aus dem allgemeinen Können heraus.
6. **Kalibrieren.** Ein kleiner logistischer Mischer lernt nach jeder Antwort, wie stark er dieser Schätzung vertrauen kann, ob die Familie schon bekannt ist und ob frei geschrieben wurde. Er wird zu einem sinnvollen Ausgangswert hin gezogen, damit wenige Antworten ihn nicht verbiegen. Seine Prognose steuert die Auswahl.
7. **Neue Inhalte entdecken.** Ohne Prüfungstermin beginnt die erste Reise mit AP1. Im ungefilterten Quiz und auf neuen Karten wächst der Anteil späterer Inhalte nach 80 verschiedenen AP1-Aufgaben: 32 Prozent bei 240 und höchstens 65 Prozent ab 400. Mit Termin bekommt der Stoff der nächsten Prüfung mehr Gewicht, je näher sie rückt. Eigene Importe erhöhen die AP1-Abdeckung nicht. Weitere Lexikonbegriffe außerhalb der zwölf Kernbegriffe eines Moduls zählen bei der Auswahl nur ein Zehntel, damit Rechnen und Anwenden Vorrang behalten. Sind nur noch solche Begriffe neu, bleibt es bei höchstens jeder zehnten Frage, solange Wiederholungen anstehen. In Prüfungsproben und in der Prognose fehlen sie.
8. **Runde zusammenstellen.** Fällige Wiederholungen kommen zuerst, anfangs bis zu 90 Prozent der Runde. Wer nachweislich länger behält, bekommt bis zur Hälfte dieses Anteils als neuen Stoff. Neue Aufgaben werden so gewählt, dass die Prognose bei etwa 78 Prozent liegt: schwer genug zum Lernen, leicht genug, um dranzubleiben. Themen und Fächer wechseln sich ab, statt im Block zu kommen. Jede Familie und im Quiz auch jede Antwort erscheint höchstens einmal pro Runde, und von einer Familie kommt die Variante, die am längsten nicht gefragt wurde.
9. **Auf den Prüfungstag planen.** In den letzten zehn Tagen vor einem eingetragenen Termin zählt nur noch eine Frage: Wie viel mehr weißt du dadurch am Prüfungsmorgen? Wiederholung und neuer Stoff treten nach diesem Maß gegeneinander an.
10. **Blitzrunde.** Sie holt zuerst ungelöste Fehler zurück, nach Möglichkeit in einer anderen Formulierung. Danach kommen Verwechslungen und Schwachpunkte, dann der reguläre Plan. Sie beginnt und endet mit den beiden Fragen, die am wahrscheinlichsten gelingen. Der schwere Teil liegt in der Mitte.
11. **Verwechslungen.** Wer bei einem Fachbegriff einen anderen Fachbegriff antippt, hat meist beide nicht sauber getrennt. Die App merkt sich das Paar und fragt den verwechselten Begriff in der nächsten Blitzrunde ab.
12. **Zahlen wechseln.** 130 Rechenaufgaben haben bis zu acht weitere Zahlensätze, jeder mit eigener Lösung und eigenem Rechenweg. Bei jedem Austeilen kommt ein anderer. So übt man den Weg und merkt sich nicht das Ergebnis.
13. **Übungsbedarf belegen.** Zwei unsichere Aufgaben aus unterschiedlichen Familien und ein Fehleranteil von mindestens einem Viertel sind nötig, bevor ein Schwachpunkt angezeigt wird. Ein Tempohinweis braucht drei sichere, wiederholt langsame Lösungen ohne Fehler in der betrachteten Gruppe. Für offene Antworten erscheint kein solcher Hinweis.
14. **Tippfehler einordnen.** Ein einzelner Vertauscher, ein fehlender oder zusätzlicher Buchstabe und eine Ersetzung werden bei längeren Wörtern toleriert. Zahlen, kurze Kürzel und abweichende angebotene Antworten bleiben streng. Bei freien Fällen bleibt der Abgleich auf Stichwörter beschränkt.

Quiz, Blitzrunde, Prüfungsprobe, Fallakten und Reisen schreiben in dasselbe Protokoll. Jede Antwort trainiert also dasselbe Modell, egal wo sie gegeben wurde.

## Karten im Lexikon

Der Anki-Modus (`Deck.kt`, `Anki.kt`) hat kein eigenes Gedächtnis. Eine Karte liest und schreibt dieselbe Gedächtnisspur wie die Fragen zum Begriff. Was im Quiz oder auf der Reise sitzt, wird erst später fällig und kommt seltener als Karte. Was dort schiefging, kommt bevorzugt.

**Was eine Karte zählt.** Bei einer Karte urteilt der Lernende selbst, deshalb wiegt sie weniger als eine Frage:

- „Falsch“ gilt als vergessen. „Richtig“ gilt als gewusst. Ohne Umdrehen oder nach mehr als dem 2,5-Fachen der eigenen üblichen Zeit gilt „Richtig“ nur als mühsam.
- Die nächste echte Frage prüft das Urteil. `Trust` vergleicht die Treffer nach „Richtig“ mit den erwarteten: Vertrauen = (6 + Treffer) / (6 + erwartet), begrenzt auf 0,6 bis 1. Wer sich zu gut einschätzt, bekommt die Begriffe früher wieder.
- Das eigene Können je Fach ändert eine Karte nur halb so stark wie eine Frage. Karten zählen nicht für Prüfungsproben, die Prüfungsprognose und den Fragenstatus. Einen Fehler aus dem Quiz erledigt erst eine richtig beantwortete Frage.

**Welche Karten im Stapel liegen.**

1. Fällige Begriffe. Vorn liegen die, die noch halb da sind: Rang = Abrufwahrscheinlichkeit² × Zuschläge. Ein Rückstand lässt sich so mit den wenigsten Karten aufholen.
2. Neue Begriffe. Rang = Wahrscheinlichkeit, dass der Begriff noch unbekannt ist, × Zuschläge.
3. Begriffe, die bald verblassen, wenn noch Platz ist.

Die Zuschläge: 1,5 für einen offenen Fehler oder eine Verwechslung (1,2, sobald der Begriff auf einer Karte wieder saß), 0,5 bis 2,5 für die Fehlerquote des Moduls gegenüber dem eigenen Schnitt, bis 2 für wiederholtes Vergessen, dazu die Lernziele. Der Anteil neuer Begriffe ist 0,4 + 6 × (Behaltensquote − 0,75), begrenzt auf 0,1 bis 0,8. Die Behaltensquote zählt, wie viele der letzten 60 wiedergesehenen Begriffe noch saßen. In den letzten Tagen vor einer Prüfung zählt nur, was eine Karte bis zum Prüfungstag bringt.

**Wie groß ein Stapel ist.** `deckSize` rechnet 20 × Können × Fleiß × Ausdauer und begrenzt das Ergebnis auf 8 bis 40 Karten und zehn Minuten.

| Teil | Formel | Spanne |
| --- | --- | --- |
| Können | 1 + 1,5 × (Quote der letzten 60 Antworten − 0,8) | 0,55 bis 1,3 |
| Fleiß | 0,75 + 0,75 × Lerntage der letzten 14 / 10 | 0,75 bis 1,5 |
| Ausdauer | 0,6 + 0,4 × (beendete Stapel + 2) / (letzte 8 Stapel + 2) | 0,68 bis 1 |

Ein Stapel wächst höchstens um vier Karten auf einmal, kleiner wird er sofort. Eine falsche Karte wandert unter den Stapel und kommt höchstens zweimal wieder.

**Beide Richtungen.** Eine Karte fragt entweder nach der Erklärung oder nach dem Begriff. Üben in die eine Richtung hilft der anderen kaum, deshalb zählt `Ways` beide getrennt (Erklären E, Nennen N, je über die letzten 40 Karten).

- Ohne Unterschied fragen 60 Prozent der Karten nach dem Begriff. Die schwächere Richtung bekommt nach und nach mehr: Ziel = 0,6 ± (|E − N| × S − 0,2 × (1 − S)), begrenzt auf 0,3 bis 0,85. Mit jeder Karte rückt der Anteil 3,5 Prozent näher ans Ziel.
- S bremst. Klappt die schwächere Richtung zuletzt in 60 Prozent der Fälle, ist S 1. Bis 35 Prozent sinkt S auf 0, dann kommt mehr von der stärkeren Richtung, bis es wieder läuft. In dieser Zeit hält kein Stapel deutlich mehr schwere Karten, als der Anteil vorsieht.
- Was nicht genannt werden konnte, kommt auch dann wieder, wenn der Begriff im Quiz sitzt, denn dort muss man ihn nur erkennen. Nach zwei Fehlversuchen kommt zwischendurch die leichtere Richtung.
- Neue Begriffe zeigen sich meist zuerst selbst, knapp ein Drittel beginnt mit der Bedeutung.
- Beide Richtungen teilen sich eine Gedächtnisspur. Wer einen Begriff nicht nennen kann, bekommt ihn deshalb auch im Quiz früher wieder.
- `DeckRuleTest` prüft das an fünf simulierten Lernenden, die anfangs nur jeden fünften Begriff nennen können: Der Anteil sinkt erst auf 41 bis 45 Prozent, steigt mit dem Können auf 75 bis 83 und pendelt sich danach wieder ein. Richtig bleiben im Schnitt mindestens 64 Prozent der Karten.

**Worauf das beruht.**

- *Ein großer Stapel statt vieler kleiner:* In drei Experimenten blieb von einem Stapel mit 20 Karten mehr hängen als von vier Stapeln mit fünf (49 zu 36, 54 zu 21 und 65 zu 34 Prozent, [Kornell 2009](https://web.williams.edu/Psychology/Faculty/Kornell/Publications/Kornell.2009b.pdf)). Daher die Basis 20.
- *Einmal richtig, dafür an mehreren Tagen:* Einmaliges Erinnern in mehreren Sitzungen brachte nach einer Woche 68 Prozent, dreimaliges in einer Sitzung 26 Prozent ([Rawson und Dunlosky 2022](https://journals.sagepub.com/doi/full/10.1177/09637214221100484)). Daher ist eine Karte nach dem ersten Treffer für heute fertig.
- *Beide Richtungen:* In vier Experimenten mit Fachbegriffen half Üben vor allem in der geübten Richtung und übertrug sich kaum auf die andere ([Pan und Rickard 2017](https://sc-pan.github.io/pdf/PR_JEPA_2017W.pdf)). Für Vokabeln empfiehlt [Nakata 2020](https://howtoeigo.net/research/wp-content/uploads/2021/03/Nakata-2020-The-Routledge-Handbook-of-Vocabulary-Studies_Part2.pdf) beide Richtungen und, wenn nur eine geht, das Nennen. Daher liegt die Mitte bei 60 Prozent. Die genauen Zahlen sind selbst gesetzt.
- *FSRS-6 für die Abstände:* Im [srs-benchmark](https://github.com/open-spaced-repetition/srs-benchmark) sagt FSRS-7 Erinnern nur wenig besser voraus (LogLoss 0,340 zu 0,346), mit Standardwerten ohne eigene Optimierung liegt es bei 0,362. Deshalb bleibt es bei FSRS-6 mit persönlichem Haltefaktor.
- *Eigene Festlegungen:* Die Grenzen 8 und 40, die Faktoren und die Zuschläge stammen aus keiner Studie.

**Simulation.** `DeckRuleTest` lässt je zwölf simulierte Lernende täglich 20 Karten machen und prüft zwei Wochen später, wie viele der 595 AP1-Begriffe sie wissen. Eingestellt wurde an einer anderen Gruppe.

| Übung, Modell | Allgorithmus | Leitner-Kasten | Zufall |
| --- | --- | --- | --- |
| 50 Tage, Halbwertszeit | 139 | 199 | 133 |
| 50 Tage, FSRS mit einem Drittel der Haltbarkeit | 295 | 204 | 295 |
| 120 Tage, Halbwertszeit | 240 | 275 | 148 |
| 120 Tage, FSRS mit einem Drittel der Haltbarkeit | 360 | 261 | 387 |

Über beide Modelle zusammen liegt der Allgorithmus vorn (nach 120 Tagen 599 zu 536 und 534), in keinem einzelnen ist er allein der beste. Der Leitner-Kasten gewinnt, wenn jemand schnell vergisst, der Zufall, wenn fast alles hängen bleibt. Weil vorher niemand weiß, welcher Typ man ist, zählt hier die Summe. Das ist ein Modell und keine Studie mit Menschen. Das Zusammenspiel mit Quiz und Reise ist darin nicht enthalten.

## Prüfungsprobe

Eine Probe besteht wie die echte Prüfung aus 100 Punkten in 90 Minuten (WiSo: 60). Sie enthält 40 Aufgaben: eine Fallakte mit sechs Teilaufgaben und 34 einzelne Aufgaben, in WiSo 40 einzelne. Die Aufgaben verteilen sich gleichmäßig auf alle Lernmodule des Prüfungsbereichs. Schwachpunkte spielen dabei keine Rolle, sonst wäre die Note nichts wert. Schreiben und Rechnen bringt mehr Punkte als Ankreuzen. Während der Probe kann man blättern und Antworten ändern. Lösungen gibt es erst nach der Abgabe. Was man noch nie gesehen hat, kommt zuerst, damit auch die nächste Probe neu ist. Code: [Exam.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Exam.kt).

## Prognose der Prüfungspunkte

Unter **Ergebnisse** → **Prüfung** steht für jeden der vier schriftlichen Bereiche, wie viele Punkte am Prüfungstag zu erwarten sind (ohne Termin: heute). Ab 25 Antworten aus dem Bereich rechnet die App so:

- Aus den Antworten im Bereich schätzt sie ein Niveau, die letzten Antworten zählen am meisten. Viele Antworten im selben Modul sagen wenig über die anderen und zählen deshalb für den Bereich weniger.
- Jedes Lernmodul bekommt ein eigenes Niveau. Mit wenigen Antworten lehnt es sich an das des Bereichs an.
- Für jede Aufgabe folgt daraus die Chance, sie zu wissen, zu erarbeiten oder zu erraten. Was man schon geübt hat, verblasst bis zum Prüfungstag nach dem Gedächtnismodell.
- Gewichtet wird wie in der Probe.

[ExamTest](../app/src/test/java/de/ambivalenton/allgorithmus/ExamTest.kt) prüft das an 60 simulierten Lernenden. Sie schreiben je eine Probe, danach vergleicht der Test die Prognose mit ihren wahren Punkten in sechs weiteren Proben:

| Niveau | Wahre Punkte | Prognose | Mittlere Abweichung |
|---|---|---|---|
| sehr schwach | 16 | 26 | 9,7 |
| schwach | 27 | 31 | 5,0 |
| mittel | 45 | 46 | 6,8 |
| gut | 66 | 69 | 6,7 |
| sehr gut | 79 | 79 | 3,9 |

Nach nur einer Probe liegt die Prognose also im Mittel gut sechs Punkte daneben, im schlechtesten Fall 18. Ganz schwache Ergebnisse schätzt sie zu freundlich ein. Es bleibt eine Orientierung und ist keine Zusage.

## Statistiken

Unter **Ergebnisse** → **Statistiken** liest man, was im Protokoll steckt und wie der Lernkern rechnet. [Chronicle.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Chronicle.kt) spielt dafür das ganze Protokoll noch einmal ab, auf demselben Weg wie die App beim Start. Daraus entsteht für jeden Tag, wie viele Begriffe schon geübt waren und wie viele davon saßen. Es gibt keine zweite Buchführung.

- **Sitzt** heißt überall dasselbe wie unter „Gedächtnis“: Die Chance, den Begriff noch zu wissen, liegt bei mindestens 80 Prozent. Direkt nach einer Antwort sitzt also fast alles, danach verblasst es.
- **Zeit an Aufgaben** ist die Summe der Antwortzeiten. Eine Antwort zählt höchstens fünf Minuten, sonst würde ein liegen gelassenes Handy Lernzeit sammeln. Die Zeit mit offener App steht getrennt daneben und zählt erst ab der Version, die sie eingeführt hat.
- **Trifft die Vorhersage zu?** vergleicht jede gespeicherte Vorhersage mit dem Ergebnis. Karten fehlen dort und bei den richtigen Antworten, denn sie bewertet man selbst.
- **So funktioniert es** zeigt die Formeln. Ihre Zahlen kommen aus dem Code, der mit ihnen rechnet ([Workings.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Workings.kt)). Wer eine Konstante ändert, ändert die Erklärung mit. Ändert sich eine Formel, muss der Text dort nachgezogen werden.

[StatisticsTest](../app/src/test/java/de/ambivalenton/allgorithmus/StatisticsTest.kt) prüft die Auswertung und die Seite mit einem erfundenen Lernenden.

## Wie gut das funktioniert

Echte Verlaufsdaten von Lernenden gibt es noch nicht. Deshalb prüft [LearningOutcomeTest](../app/src/test/java/de/ambivalenton/allgorithmus/LearningOutcomeTest.kt) die Auswahl an simulierten Lernenden auf dem echten AP1-Katalog. Niemand weiß vorher, wie eine Person vergisst. Darum gibt es drei Arten: zwei vergessen nach einem Halbwertszeit-Modell, eine davon extrem schnell, und eine nach FSRS mit einem Drittel der üblichen Stabilität. Die App erfährt davon nichts. Jede Strategie bekommt dieselben sechs Lernenden je Art, dieselben Tage und 20 Fragen am Tag. Nach jeder Antwort zählt die Rückmeldung als Lernen, wie in der App. Gemessen wird das Prüfungswissen: der Anteil aller AP1-Themen, den eine Person am Prüfungsmorgen weiß, ohne zu raten. Die weiteren Lexikonbegriffe zählen dabei nicht mit, geübt werden sie trotzdem.

**30 Tage üben, Prüfung zwei Wochen später, kein Termin eingetragen**

| Strategie | vergisst sehr schnell | Halbwertszeit 16 Tage | FSRS, ein Drittel |
|---|---|---|---|
| Allgorithmus | **31,2 %** | **36,5 %** | **47,5 %** |
| Leitner-Kasten (1, 2, 4, 8, 16 Tage) | 28,1 % | 32,7 % | 32,9 % |
| Zufällige Auswahl | 25,0 % | 32,4 % | 42,8 % |
| Nur neue Fragen | 24,5 % | 31,4 % | 45,5 % |

**Bis zum Prüfungstag üben**

| Strategie | vergisst sehr schnell | Halbwertszeit 16 Tage | FSRS, ein Drittel |
|---|---|---|---|
| 43 Tage, Allgorithmus mit Termin | 35,9 % | **56,1 %** | **66,0 %** |
| 43 Tage, Allgorithmus ohne Termin | **36,6 %** | 51,5 % | 60,8 % |
| 43 Tage, Leitner-Kasten | 31,6 % | 36,9 % | 36,2 % |
| 90 Tage, Allgorithmus mit Termin | 44,2 % | **61,1 %** | **80,9 %** |
| 90 Tage, Allgorithmus ohne Termin | **45,0 %** | 51,3 % | 75,9 % |
| 90 Tage, Leitner-Kasten | 36,2 % | 43,0 % | 42,0 % |

Was die Simulation zeigt:

- Bis zum Prüfungstag liegt die App bei jeder Art zu vergessen vor dem Leitner-Kasten, mit Termin bei zwei von drei Arten deutlich.
- Der Prüfungstermin lohnt sich. Er bringt rund fünf bis zehn Punkte. Nur wer extrem schnell vergisst, verliert damit rund einen Punkt.
- Die einfachen Regeln verlieren Zeit mit reinen Lexikonbegriffen, die App stellt diese zurück. Als es sie noch nicht gab, fuhr in den ersten 30 Tagen besser, wer kaum etwas vergaß und nur neue Fragen übte.

**Prognosegüte nach den ersten 100 Antworten (je 3.000 Antworten)**

| Mischer bei … | LogLoss | Brier | AUC | Kalibrierfehler (ECE) |
|---|---|---|---|---|
| vergisst sehr schnell | 0,495 | 0,160 | 0,714 | 0,035 |
| Halbwertszeit 16 Tage | 0,517 | 0,174 | 0,795 | 0,035 |
| FSRS, ein Drittel | 0,551 | 0,185 | 0,741 | 0,029 |

Kleinere Werte sind bei LogLoss, Brier und ECE besser, größere bei AUC. Wenn der Mischer 70 Prozent meldet, stimmt es also auch ungefähr in 70 Prozent der Fälle. Ein kleines neuronales Netz lief bis Version 1.1.9.2 als Zweitmeinung mit. Es sagte schlechter voraus als die bloße bisherige Trefferquote und entschied nichts. Deshalb ist es weg.

Grenzen: Das ist der Beleg aus einem Modell, keine Studie mit Menschen. Die Anteile im Plan wurden an einer anderen Gruppe simulierter Lernender eingestellt, aber mit denselben drei Arten zu vergessen. Die simulierten Lernenden vergessen gleichmäßiger als echte. Ob die Abwechslung zwischen den Varianten eines Begriffs echtes Verständnis fördert, kann die Simulation nicht messen, weil sie Wissen je Familie zählt. Eine sinnvolle nächste Auswertung vergleicht mit freiwillig exportierten Verläufen die Prognosen des Mischers mit einer einfachen Wiederholungsregel, jeweils vor der nächsten Antwort, und hält dabei Personen in Training und Test getrennt.

## Wiederspielwert

[VoyageTest](../app/src/test/java/de/ambivalenton/allgorithmus/VoyageTest.kt) lässt simulierte Figuren die Endlosreise spielen. Für 30 gleich starke Reisen (90 Prozent Wissen, alle Figuren im Wechsel) ergab sich:

- Am Ende einer Reise teilen zwei Schiffe im Schnitt nur 17 Prozent ihrer Module. Keine Ausrüstung kam doppelt vor. 37 der 80 Module waren am Ende auf mindestens einem Schiff, alle 80 tauchten im Shop auf. Die simulierte Figur folgt dabei immer derselben festen Modulrangliste. Echte Spielende bauen also vielfältiger.
- Von 360 Sternsystemen (30 Reisen, je zwölf Systeme) waren 354 verschieden. Nur die kleinen Startsysteme wiederholen sich selten. Eine Reise sieht in zwölf Systemen im Schnitt drei verschiedene Zentren: Einzelstern, Doppel- und Dreifachstern, Schwarzes Loch oder Supernova.
- Zehn verschiedene Allgorithmen eröffneten die Reisen. Zwei Reisen teilen in den ersten sieben Systemen im Schnitt nur 23 Prozent ihrer Allgorithmen.
- Wie weit eine Reise geht, entscheidet das Wissen: Mit 60 Prozent endet sie im Schnitt in System 3 bis 4, mit 80 Prozent in System 5 bis 6, mit 95 Prozent in System 10. Die beste dieser simulierten Reisen kam bis System 19.

## Fragenpakete

1. Im Bordcomputer unter **Fragenpakete** Fächer und Anzahl wählen. Der Text für die KI verbindet den Fachkontext mit den Schwachpunkten und einer Formatvorgabe.
2. Den Text kopieren und in der gewählten KI verwenden. Der Nutzer entscheidet über die externe Weitergabe. Das Gerät lädt kein Sprachmodell und versendet keine Daten.
3. Die Antwort als UTF-8-Markdown öffnen oder als Text einfügen. [beispiel.md](beispiel.md) ist eine vollständige Testdatei.
4. Die App akzeptiert maximal 512 KiB, bis zu 100 Aufgaben je Block und 200 auf einmal. Sie prüft Felder, Musterlösung, Optionsbezug und Dubletten. Bei Formatfehlern bleibt der Import gesperrt. Doppelte Aufgaben werden ausgefiltert. Das Dateiformat erlaubt keine Ausführung von Skripten.
5. Inhalt und Lösungsweg in der Vorschau prüfen. Eine technisch konsistente Musterlösung kann fachlich falsch sein. Erst nach Freigabe wird das Paket im Quiz aktiv. Abschalten entfernt seine Versuche aus dem aktiven Modell. Die Daten bleiben lokal für eine spätere Aktivierung erhalten.

## Prompt-Baukasten fürs Fachgespräch

`Talk.kt` baut aus drei Teilen einen Text für eine KI nach Wahl. Die App sendet nichts, sie kopiert oder teilt nur den Text.

1. **Projekt:** neun freiwillige Felder. Fehlende Angaben nennt der Prompt ausdrücklich und verbietet, sie zu erfinden.
2. **Zusatzthemen aus dem Lernstand:** je Lernmodul zählen die Antworten ohne sofortige Wiederholungen. Neuere wiegen mehr, 20 Antworten zurück zählt im selben Modul die Hälfte.
   - Oft geübt, läuft noch nicht: ab 8 Antworten und unter 75 % richtig. Diese Themen füllen bis zu drei von fünf Plätzen, bei mehr Bedarf alle freien.
   - Bisher wenig geübt: unter 8 Antworten.
   - Beide zählen mehr, je näher das Modul an einem Digitalisierungsprojekt liegt und je mehr Stichworte des Projekts dazu passen. Die Nähe und die Stichworte sind redaktionell gesetzt (`angles`), nicht gemessen.
3. **Auftrag:** Lernunterlage, Fragen oder Gespräch mit eigenen Regeln.

Dauer und Aufbau der Prüfung folgen [§ 11 der Ausbildungsordnung](https://www.gesetze-im-internet.de/digimankflausbv/__11.html). Die drei Bewertungsbereiche mit 33, 33 und 34 Punkten stammen aus den [Bewertungskriterien](https://www.frankfurt-main.ihk.de/blueprint/servlet/resource/blob/6089268/13c854ca8d854e5ce4534c7898cdbede/kdm-bewertung-betriebl-projektarbeit-dihk-10-2023-data.pdf) mehrerer Kammern. Verbindlich ist der jeweilige Prüfungsausschuss, darauf weist der Prompt hin.
