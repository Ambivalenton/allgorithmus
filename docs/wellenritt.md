# Wellenritt in Lernwelle 1.2

## Eine Runde

Vier Wellen mit drei Fragen, eine einzige Wahl dazwischen. Die Figur gewährt einen kleinen Bonus. Im Finale gilt die im Atlas angezeigte Bedingung. Bei den Kacheln 1 bis 3 siehst du, welche Antworten schon gezählt haben. Auch eine nicht mehr gewinnbare Runde lässt sich zu Ende spielen. Die letzte Frage kann den persönlichen Rekord verbessern.

| Abschnitt | Aufgaben bei vollständigem Katalog | Schwerpunkt |
| --- | --- | --- |
| Anlauf | Einzelwahl, Begriff, Einzelwahl | Einstieg und Serie |
| Fragenhagel | Einzelwahl, Mehrfachwahl, Einzelwahl | Eine Berührung bei Einzelwahl. Kein Zeitlimit. |
| Tauchgang | Begriff, Rechnung, Begriff | Ohne Vorgaben erinnern |
| Finale | Drei vom Boss vorgegebene Formate | Eine von fünf Siegbedingungen und ein optionaler Meisterstern |

Die Testbank enthält 1.908 für das Spiel geeignete Karten und 212 offene Fälle. Schlüsselwortabgleich und Selbsteinschätzung bleiben im Training. Fehlen einzelne Formate, rücken andere auswertbare Fragen nach. Bei weniger als zwölf geeigneten Karten bleibt das Training zugänglich und der Spieleinstieg entfällt.

## Punkte und Highscore

Ein Treffer zählt 100 Punkte zuzüglich 20 je vorherigem Serientreffer, höchstens 60 Serienpunkte. Danach folgen der Figurenbonus, die drei Joker in Wahlreihenfolge und beim ersten Erfüllen des Bossziels genau einmal die Bossprämie. Eine falsche Antwort gibt null Punkte, selbst wenn ein Rettungsring die Serie schützt. Die Joker eines Laufs verfallen nach dem Finale. Die Sammlung und Meistersterne geben keine dauerhaften Punkteboni.

Beispiel mit Finn, Wellenkamm, Rückenwind und Echo gegen den Strudel. Bei einer laufenden Serie von mindestens drei Treffern bringt die zweite richtige Bossantwort 640 Punkte. Das ergibt sich aus 100 Basis, 60 Serie, 10 für Finn, 50 für Wellenkamm, 35 für Rückenwind, 85 für Echo und 300 für den Boss. Echo verdoppelt nur die ersten beiden Jokerboni.

Die Jokerwahl projiziert die restlichen Fragen einmal mit richtigen Antworten. Jeder Kandidat muss mindestens einmal im verbleibenden Parcours auslösen können. Die Auswahl mischt verlässliche Boni, situative Kombinationen und möglichst verschiedene Gruppen. Bereits gewählte Joker scheiden aus. Der Zufallsgenerator verwendet Laufkennung und Position. Ein erneutes Öffnen ändert die Auswahl nicht. Einmal pro Lauf ist ein zweites Angebot ohne Überschneidung möglich.

Die Geisterwelle ist die tatsächlich erreichte Punktefolge des bisherigen Rekords der Datenquelle. Hilfen, Stoff und Schwierigkeit variieren. Der Vergleich eignet sich zur persönlichen Motivation. Für einen fairen öffentlichen Wettbewerb wären serverseitig kontrollierte Fragen, Jokerangebote und Auswertung erforderlich.

## Fragenpriorität und Lernstand

Die Priorität jeder verfügbaren Frage wird vorab einmal aus Lernhistorie, Fälligkeit, Fehlern, Fokusfach und Schwierigkeit ermittelt. Ergänzend gilt für den Zeitabstand t seit der letzten Antwort und den Wiederholungsabstand I die Heuristik

    R = exp(ln(0,85) × t/I)
    Aufschlag = 32 × (1 − R)

Innerhalb der ersten zehn Minuten oder eines kürzeren geplanten Intervalls werden 32 Punkte abgezogen. Es folgen ein Abzug je Stufe Abstand zur Zielschwierigkeit und ein Abzug für bereits vertretene Fächer. Die 85 % am Fälligkeitstag sind ein gewählter Startwert. Die Formel ist von [Settles und Meeder](https://aclanthology.org/P16-1174/) inspiriert. Sie ist eine Sortierhilfe ohne trainierte Modellparameter. Aus echten Wiederholungen müsste die Vorhersagequalität erst bestimmt werden.

Der Algorithmus reserviert zuerst knappe Formate. Je Platz genügt eine lineare Suche nach dem besten verfügbaren Kandidaten. Bei zwölf festen Positionen und höchstens einem zweiten Durchgang für fehlende Typen wächst der Aufwand linear mit der Fragenzahl. Jede Frage erscheint höchstens einmal. Die Antwort allein bestimmt den Wiederholungsabstand, Joker und Reaktionszeit werden ignoriert. Der Spielmodus speichert die Sicherheit als unbekannt und verwendet den neutralen Intervallfaktor.

Die Auflösung und spätere Wiederholung orientieren sich an der [Übersicht zu Quizübungen im Unterricht](https://pubmed.ncbi.nlm.nih.gov/33683913/) und der [Metaanalyse zur verteilten Abrufübung](https://link.springer.com/article/10.1007/s10648-020-09572-8). Ob die Spielvariante langfristig besser hilft, lässt sich durch gleich lange Übungsblöcke und neue Kontrollfragen nach 48 Stunden und sieben Tagen testen.

## Speicherung und Darstellung

Das lokale Fortschrittsschema wächst von Version 1 auf 2. Die Tabellen für Lernantworten, Gerätekennung, Markierungen und normale Lernsitzung bleiben bestehen. Die neuen Tabellen ride, records und found speichern den aktiven Lauf, Rekorde mit Punktekurven und gefundene Joker. Sie gehören jeweils zur aktiven Datenquelle. Der Server erhält über die bestehende Schnittstelle nur die gewohnten Lernereignisse. Beim Löschen des Testfortschritts entfallen auch Lauf und Sammlung der Testbank.

Pro Spielaktion wird nur die Änderung geschrieben. Bei der letzten Antwort werden Rekord und Antwort gemeinsam in einer Transaktion gespeichert. Die Oberfläche verwendet den aktualisierten Zustand im Speicher. Der gesamte Verlauf wird beim Fortschalten nicht erneut aus SQLite gelesen. Der Fragenkatalog und das Homelab-Protokoll bleiben unverändert.

Die Grafiken entstehen mit Compose Canvas aus Pfaden, Polygonen und unabhängig gezeichneten Augen, Mündern und Accessoires. Die Galerie verwendet ein Lazy Grid, die Jokerliste eine Lazy Column. Nur die großen Figuren bewegen sich dauerhaft. Für Form und Position gelten räumliche Federn, für Farben und Fortschritt die Effektkurven von Material. Kontinuierliche Bewegung wird in der Zeichenphase gelesen, die Formen und Pfade werden wiederverwendet.

- [Android Developers – MotionScheme](https://developer.android.com/reference/kotlin/androidx/compose/material3/MotionScheme)
- [Formen und Übergänge mit Compose](https://developer.android.com/develop/ui/compose/graphics/draw/shapes)
- [Compose – Zustände möglichst spät lesen](https://developer.android.com/develop/ui/compose/performance/bestpractices)

## Endlosreise

Eine Reise startet mit vier von fünf Herzen und fünf Muscheln. Vor jeder Welle gibt es drei Wege. Bei der Auswahl werden dieselbe Welle, der gespeicherte Zufallswert, verfügbare Formate und die Lebenspunkte berücksichtigt. Der nächste Pfad wird erst nach der Auswertung festgelegt. Eine Entscheidung, eine Ausgabe im Laden und eine Antwort sind jeweils ein eigener Speicherpunkt. Das Ergebnis und der Lernversuch werden in derselben SQLite-Transaktion geschrieben. Die Datenbankversion 3 ergänzt eine Tabelle pro Datenquelle. Das gespeicherte Kartengedächtnis der Reise ist auf 45 bisherige Karten plus drei aktive Karten begrenzt.

| Pfad | Wirkung |
| --- | --- |
| Lagune | Leichter Einstieg mit Zielstufe 1 |
| Schatzinsel | Vier Muscheln und eine Jokerwahl nach der Welle |
| Nachtmarkt | Vor den Fragen einen Joker kaufen oder weiterziehen |
| Heilquelle | Zwei Herzen heilen, maximal fünf |
| Sturmfront | Höhere Stufe, dreifacher Wert und Joker ab zwei Treffern |
| Bossriff | Eigene Formate und Bedingung, doppelter Wert, bei Erfolg Prämie und Joker, bei verfehltem Ziel ein Herz Abzug |
| Zahlenhafen | Rechnungen mit doppeltem Wert |
| Lesesaal | Unsichere Karten haben Vorrang. Ein Schild fängt einen Fehler ab |
| Tintenmeer | Durchgehend ohne Auswahl, dreifacher Wert |
| Schreibwerkstatt | Zwei Quizfragen und eine offene Schreibpause zum Selbstvergleich |

Ab der sechsten Welle können auch in Markt, Lesesaal, Heilquelle und Schatzinsel Schreibpausen auftauchen. Sie sind frei von Punkten und Strafen. Eine ausformulierte Lösung wird nur bis zum nächsten Speicherpunkt für den Vergleich benötigt. Eingetippte Auswahlantworten werden regulär bewertet. Der Zielwert für Pflichtfreitext steigt pro Welle um zehn Prozentpunkte. Bei nur drei Aufgaben schwankt der tatsächliche Anteil. Ab Welle 11 wird jede Aufgabe eingetippt.

### Beispiel für Punktesynergien

Finn gibt zehn Punkte pro Treffer. Bei einer Rechnung wird aus 100 Basis, zehn für Finn, 50 für die Eingabe und 60 für die Randnotiz ein Grundwert von 220. Goldfeder verdoppelt, Rechenfuchs verdreifacht. Die Umlaufbahn verdoppelt bei drei aktiven Punktejokern noch einmal. Das ergibt 2.640 Punkte vor weiteren Pfad-, Flut- oder Serienboni. Die Flut beginnt bei 100 Prozent und wächst nach einer Welle um 20 Prozent des bisherigen Wertes, bei einem besiegten Boss um 50 Prozent. Bruchteile werden abgerundet. Wert und Flut verwenden Ganzzahlen beliebiger Präzision.

## Prüfumfang

Die automatisierten Tests prüfen den Katalog, die Migration, Wiederaufnahme und Mehrfachabgabe, Trefferbedingungen, Jokerangebote, die optionale Neuverteilung und das Nachladen des gespeicherten Zustands. Für 108 ausgewählte Kombinationen werden jeweils alle 4.096 möglichen Trefferfolgen durchlaufen. Dieser Test prüft 2.654.208 Vergleiche mit genau einem zusätzlichen Treffer. Er deckt eine Stichprobe der Jokerkombinationen ab. Die vollständige Kreuzung aus 25 Bossen, 20 Figuren und acht möglichen Finalverläufen wird separat geprüft.

Der Bildschirmtest rendert auch alle 153 Motive. Robolectric prüft die Logik und zeichnet Ansichten. Für belastbare Aussagen über Bildzeiten, Energieverbrauch, Tastatur und Haptik ist ein Gerätetest mit einem optimierten Build nötig.
