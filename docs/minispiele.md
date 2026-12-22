# Mond-Minispiele

Jeder Mond spielt eines von 22 Minispielen in einer von drei Stufen. Welches Spiel kommt, hängt vom Fach des Planeten ab. Die Stufe richtet sich nach dem System: in den ersten beiden meist Stufe 1, ab dem sechsten meist Stufe 3, mit etwas Streuung in beide Richtungen. Der Code steht in [Moonwork.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Moonwork.kt) (Aufgaben) und [MoonGames.kt](../app/src/main/java/de/ambivalenton/allgorithmus/MoonGames.kt) (Bildschirme), für die beiden Wortspiele in [Words.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Words.kt) und [WordGames.kt](../app/src/main/java/de/ambivalenton/allgorithmus/WordGames.kt).

## Warum diese Spiele

- **Abrufen statt Wiederlesen.** Selbst abrufen und üben gehört zu den Lernmethoden mit dem größten belegten Nutzen, ebenso verteiltes Üben über längere Zeit ([Dunlosky u. a. 2013, Zusammenfassung](https://www.unb.ca/fredericton/cetl/services/teaching-tips/instructional-methods/effective-learning-techniques.html)). Jedes Minispiel verlangt deshalb eine eigene Antwort und zeigt danach den Lösungsweg. Die Monde tauchen über die ganze Reise verteilt auf.
- **Gemischt statt im Block.** Verschiedene Aufgabentypen im Wechsel üben hilft vor allem beim Rechnen, weil man jedes Mal neu erkennen muss, welcher Ansatz passt ([Rohrer u. a. 2014](https://link.springer.com/article/10.3758/s13423-014-0588-3)). Ab Stufe 2 mischen die Rechenspiele deshalb leichtere und schwerere Aufgabenarten, und Fach- und Begriffsspiele wechseln sich ab.
- **Prüfungsnah.** Die Themen folgen dem Prüfungskatalog der AP1 ([Auszug als Mindmap](https://herr-nm.github.io/MMBbS_KIT_PVAP1/material/00_ihk_ap1_pruefungskatalog_auszug_mindmap.pdf)) und dem Rahmenplan in diesem Repo: Zahlensysteme, Subnetting, IPv6, OSI, Ports, RAID, Datenmengen, Leistung und Energie, Kosten, Kalkulation, Prozent- und Zinsrechnung, Vertragsarten, Schutzziele, Cloud-Modelle und Projektabläufe.

## Die Spiele

| Spiel | Form | Stufe 1 | Stufe 3 |
|---|---|---|---|
| Andocken | Zuordnen mit Kabeln | 3 Paare | 5 Paare, 1 Fehler |
| Paare finden | Memory | 3 Paare | 5 Paare |
| Begriffsschmiede | Buchstaben legen | kurze Wörter | lange Wörter, 3 von 4 |
| Blitzrunde | Stimmt oder nicht, gegen die Uhr | 40 Sekunden | 20 Sekunden |
| Zahlensysteme | Bits setzen, Zahl tippen, Hex- und Oktalräder | binär | oktal, Hex in Bits, dreistellig hex |
| IPv4-Subnetze | Auswahl und Zahl | Maske und Präfix | Netz- und Broadcastadresse |
| IPv6 | Auswahl und Zahl | führende Nullen | kürzeste Form, ausschreiben, Netze zählen |
| OSI-Modell | Reihenfolge und Zuordnen | TCP/IP-Schichten | Beispiele den Schichten zuordnen |
| Ports | Zuordnen | bekannte Dienste | alle 17 Dienste |
| Datenmengen | Zahl | Einheiten | Übertragungszeit, Bildgröße |
| RAID | Zahl und Auswahl | RAID 0 und 1 | RAID 5, 6 und 10 |
| Strom und Energie | Zahl | P = U × I | Stromkosten im Jahr |
| Logikgatter | 0 oder 1 | UND, ODER, NICHT | verschachtelte Gatter mit drei Eingängen |
| Formel-Baukasten | Bausteine in Lücken | eine Lücke | alle Operanden und Rechenzeichen |
| Dreisatz | Zahl | proportional | zusammengesetzt |
| Prozente | Zahl | Rabatt und USt | Rabatt und Skonto nacheinander, Prozentpunkte |
| Kalkulation | Reihenfolge und Zahl | Schema ordnen | Bezugs- und Verkaufskalkulation rechnen |
| Zinsen und AfA | Zahl | Jahreszins | Restbuchwert, AfA monatsgenau |
| Einordnen | Gruppen | zwei Gruppen | drei Gruppen, 1 Fehler |
| Reihenfolge | Reihenfolge | kurze Abläufe | lange Abläufe, 1 Fehler |
| Codewort | Wort mit fünf Buchstaben erraten | Hinweis nach 2 Versuchen | kein Hinweis |
| Wortwerft | Wort aus neun Buchstaben bauen | 3 Wörter, reiche Buchstaben | 2 Wörter |

Höhere Stufen erlauben weniger Fehler und zahlen mehr: An der Station gibt es zur Hülle 3 oder 6 Funken dazu, im Fundbüro 4, 6 oder 9 Funken, in der Eile bis zu 5, 8 oder 12 Funken, im Labor auf Stufe 3 zwei Sternkarten und in der Werkstatt Chrom, Nebel oder Polarlicht.

## Die Wortspiele

Beide zahlen 1 bis 20 Punkte. Auf einem Mond ist jeder Punkt ein Funken, gleich welche Belohnung der Mond sonst gibt.

**Codewort:** sechs Versuche für ein Wort mit fünf Buchstaben. Grün gefüllt heißt richtiger Platz, gelb gestrichelt heißt anderer Platz. Das Fach steht immer dabei, der Hinweis erscheint auf Stufe 1 nach zwei, auf Stufe 2 nach vier Versuchen. Jede Buchstabenfolge ist als Versuch erlaubt.

| Versuch | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| Punkte | 20 | 15 | 10 | 7 | 5 | 3 |

**Wortwerft:** Das beste Wort zählt. Ein Wort, das nicht im Katalog steht, kostet nichts. Die Punkte bestehen aus zwei Teilen:

| Buchstaben | 3 | 4 | 5 | 6 | 7 | 8 | 9 |
|---|---|---|---|---|---|---|---|
| Punkte für die Länge | 1 | 2 | 4 | 5 | 7 | 10 | 15 |

Dazu kommt 1 Punkt für je 3 Punkte, die die Buchstaben nach den deutschen Scrabble-Werten über dem Mindestwert von 1 liegen, höchstens zwei weniger als das Wort Buchstaben hat. Ein übliches Wort mit fünf oder sechs Buchstaben bringt damit 5 bis 6 Punkte, 20 erreichen nur wenige Wörter mit neun Buchstaben wie „Quelltext“.

**Wörter ergänzen:** Das Codewort steht mit Fach und Hinweis in [codewort.txt](../tools/codewort.txt). Die Wortwerft nimmt alle passenden Begriffe aus dem Lexikon, dem Fragenhagel und dem Codewort, dazu die Liste in [wortwerft.txt](../tools/wortwerft.txt). [words.py](../tools/words.py) prüft beide beim Bauen.

## Im Quiz

Unter „Spiele“ auf der Quiz-Seite: „Gemischt“ setzt nach etwa jeder vierten Frage ein Zwischenspiel ein, das von Stufe 1 an schwerer wird. „Nur Spiele“ startet eine Runde mit bis zu 10 Minispielen, deren Stufe von 1 bis 3 steigt. „Codewort“ und „Wortwerft“ starten eine Runde mit bis zu 5 Aufgaben nur dieses Spiels. Gewählte Fächer bestimmen die Spiele mit. Ergebnisse zählen nur für die Runde, das Lernprofil bleibt unberührt.
