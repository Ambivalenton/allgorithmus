# Übungskatalog für Digitalisierungsmanagement

Allgorithmus enthält 6.676 einzeln gespeicherte Übungsaufgaben zu 2.122 Fachbegriffen, in 3.951 Aufgabenfamilien mit 3.359 feineren Kompetenzkennungen. Eine Familie fasst die Varianten zusammen, die dieselbe Fähigkeit abfragen. Der Lernkern behandelt sie als eine Lerneinheit und zeigt höchstens eine Variante pro Runde. Teile des Materials sind aus Vorlagen, gemeinsamen Situationen und variierten Datensätzen aufgebaut. Die fachliche Einzelabnahme mit Lehrkräften und ein Praxistest mit Auszubildenden stehen aus.

| Aufgabenformat | Anzahl | Anteil |
| --- | ---: | ---: |
| Einzelwahl | 4.222 | 63,24 % |
| Mehrfachwahl | 646 | 9,68 % |
| Lückentext | 423 | 6,34 % |
| Zahlenwert | 482 | 7,22 % |
| Offener Fall | 603 | 9,03 % |
| Wahr oder falsch | 300 | 4,49 % |

Dazu kommen 2.748 kurze Fragen für den **Fragenhagel**, mindestens 205 je Fach, in [blitz.txt](../tools/blitz.txt). Sie haben zwei Antworten und stehen in einer eigenen Tabelle. Ihr Ergebnis fließt nicht in den Lernstand ein, weil man bei zwei Antworten zu oft richtig rät. Die Aussagen für **Wahr oder falsch** stehen in [truth.txt](../tools/truth.txt), je Thema drei wahre und drei falsche.

Die 4.868 Auswahlaufgaben akzeptieren auch eine getippte Lösung. Für diese Umschaltung entsteht kein zusätzlicher Datensatz. Zu jeder Antwortoption gibt es eine eigene Erklärung: Wer daneben liegt, liest, warum genau die gewählte Option nicht passt. Kurzantworten benötigen eine bekannte Formulierung. Bei eigenständigen Begründungen sieht man die eigene Antwort, eine Musterlösung und den Abgleich einzelner Begriffe. Auch bei voller Punktzahl können sachliche Fehler im Text stecken. Diese Aufgaben erscheinen ausschließlich im Quiz.

## Viele Fragen, ein Begriff

Jede Aufgabe gehört zu einem der 2.122 Begriffe im Lexikon. Die App zeigt nur diese Zahl, nie die der Aufgaben im Hintergrund. Meist verrät schon Kennung, Lösung oder Thema den Begriff. Den Rest ordnet [bundles.txt](../tools/bundles.txt) von Hand zu, eine Zeile je Aufgabe. Fragt eine Aufgabe nach zwei Begriffen, trägt sie beide. Eine Aufgabe ohne Begriff bricht den Bau des Katalogs ab, neue Aufgaben brauchen also immer einen.

In einer Quizrunde, der Blitzrunde und den Einzelaufgaben einer Prüfungsprobe kommt jede Antwort höchstens einmal vor. Gibt eine Auswahl weniger verschiedene Antworten her, wird die Runde kürzer, und der Startknopf nennt die echte Länge. Ausgenommen sind Fallakten, weil ihre Teilaufgaben zusammengehören. Die Regel steht in `Dealer` in [Learning.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Learning.kt). Der Lernverlauf hängt weiter an der Aufgabenfamilie, alte Lernstände bleiben gültig.

## Schlank, aber mit Abwechslung

Der Katalog wurde von 6.091 auf 3.372 Aufgaben verdichtet und danach gezielt um 84 Fallaufgaben auf 3.456 erweitert. Danach kamen 434 Aufgaben dazu: 76 Umkehrungen in [variants.py](../tools/variants.py), 58 aus dem zweiten Rahmenplanabgleich und 300 Aussagen. In Version 1.1.9.3 folgten 179 weitere: 95 zu Themen aus den Prüfungen seit 2021, 48 Rechenaufgaben und 36 Teilaufgaben in sechs neuen Fallakten. Bei 77 Aufgaben war die richtige Antwort auffällig länger als die falschen. Sie ist jetzt kürzer. In Version 1.1.9.4 kamen 1.403 weitere Lexikonbegriffe mit je einer kurzen Frage und 120 Prüfungsaufgaben dazu, in Version 1.2.0.10 weitere 119 Begriffe und 25 Aufgaben. Für 940 Begriffe gab es bis dahin nur eine einzige Frage. Sie haben jetzt eine zweite aus einem anderen Blickwinkel. Weggefallen sind Aufgaben, die denselben Begriff mit demselben Hinweis nur anders formuliert noch einmal abfragen, und Zahlenklone derselben Formel. Abwechslung bleibt dort, wo sie beim Verstehen hilft:

- Jeder der 600 Kernbegriffe hat drei Zugänge. Eine kurze Frage oder ein Beispiel führt zum Begriff (G). Bei der Mehrfachwahl (X) hat jeder der beiden gesuchten Begriffe einen eigenen Hinweis. In den Lücken (H, L) ergänzt man den Begriff im Kontext, im offenen Fall (U) erklärt man die Rolle zweier Begriffe in der Praxis. Für 166 Begriffe kommt ein eigens geschriebener Transferfall (Y) dazu.
- 1.522 weitere Begriffe in [lexikon.txt](../tools/lexikon.txt) ergänzen das Lexikon mit Bedeutung, Beispiel und einer Frage (G). 940 davon haben eine zweite (V) mit denselben Antworten, weil sonst keine andere Aufgabe nach ihnen fragt. Beide teilen sich den Lernverlauf. Der Lernplan stellt sie hinter die anderen neuen Aufgaben zurück. In Prüfungsproben und in der Prognose kommen sie nicht vor, weil sie leichter sind als eine Prüfung.
- Jedes der 30 betrieblichen Rechenmodelle hat vier Aufgaben: zwei Rechnungen mit verschiedenen Zahlen, einen Soll-Ist-Vergleich und eine Planfortschreibung.
- 130 Rechenaufgaben haben bis zu acht weitere Zahlensätze. Die App teilt jedes Mal einen anderen aus, mit eigener Lösung und eigenem Rechenweg.
- Die 65 Grundrechnungen erscheinen mit je zwei Aufgaben, einer zum Lernen und einer zur Kontrolle. Grundrechnungen, die ein Rechenmodell schon abdeckt, entfallen.
- Doppelungen zwischen Grundlagen, Berufspraxis, Rivalenfällen und Fachbegriffen stehen in [retired.txt](../tools/retired.txt), jeweils mit der Aufgabe, die den Inhalt weiter abdeckt. Die Prüfung in [verify.py](../tools/verify.py) stellt sicher, dass diese Aufgabe existiert.

Bei einer Wiederholung wählt der Lernkern die Variante, die am längsten nicht dran war. Bei einer neuen Familie nimmt er die Variante, deren vorhergesagte Erfolgschance am nächsten bei 78 % liegt. So begegnet einem derselbe Begriff in wechselnder Form. Man lernt die Bedeutung und nicht, welche Antwort zu welcher Frage gehört.

Der [Abgleich mit dem Rahmenplan](rahmenplan.md) dokumentiert Lernfeldabdeckung, Quellen und offene Praxisnachweise.

## Pflege der Aufgabentexte

[scenarios.txt](../tools/scenarios.txt) und [pair_notes.txt](../tools/pair_notes.txt) folgen der Reihenfolge der 50 Themen und ihrer jeweils zwölf Begriffe in [kdm.txt](../tools/kdm.txt). Die erste Datei enthält je Thema einen Arbeitsauftrag und einen Erklärfall sowie je Begriff die Einstiegsfrage und gegebenenfalls den Vergleichsbegriff und die offene Aufgabe oder Lücke. In der zweiten Datei stehen die Begriffspaare der Mehrfachwahl, sechs je Thema. Ein Paar besteht immer aus zwei Begriffen, die man zusammen lernt, etwa Aktiva und Passiva. Jedes Paar hat eine Frage und zwei Hinweise je Begriff. Die übrigen Lücken stehen in [gaps.txt](../tools/gaps.txt).

Weitere Begriffe stehen in [lexikon.txt](../tools/lexikon.txt), eine Zeile je Begriff mit Synonymen, Bedeutung, Beispiel, Frage und drei Ablenkern aus demselben Modul. Neue Zeilen kommen ans Ende des Moduls, weil die Reihenfolge die Kennung bestimmt. [glossary.py](../tools/glossary.py) prüft, dass kein Begriff doppelt vorkommt, jeder Ablenker im Lexikon steht und die Frage die Lösung nicht verrät.

Die zweiten Fragen stehen in [varianten.txt](../tools/varianten.txt), je Zeile Begriff und Frage unter der Kennung des Moduls. Antworten und Erklärungen kommen aus dem Lexikon. Die zweite Frage soll nicht dieselbe Beschreibung umformulieren, sondern eine andere Situation, Folge oder Abgrenzung zeigen.

Der Generator prüft die Begriffe und ihre Zuordnung zu den bestehenden Antwortgruppen. Die Katalogprüfung sucht außerdem nach verräterischen Antwortvarianten im Text und nach wiederkehrenden alten Formulierungen. Bei Änderungen an Aufgabentexten bleiben die Kennungen für den Lernverlauf erhalten.

Die Merkmale „mehrstufig“ und „Prozent“ stehen pro Aufgabenkennung in [learning_tags.txt](../tools/learning_tags.txt). Die Textlänge fließt weiter in die geschätzte Lesezeit ein. Sie entscheidet nicht darüber, ob der Lernplan eine Aufgabe als mehrstufig einstuft. Auch ein Prozentzeichen als Platzhalter in einer SQL-Abfrage macht aus der Aufgabe keine Prozentrechnung.

## Fünf Stufen

Jede Aufgabe trägt eine Stufe. Im Quiz lässt sie sich unter **Prüfung & Niveau** filtern, und der Fragen-Prompt für eigene Pakete fragt alle fünf ab.

| Stufe | Name | Was verlangt wird | Aufgaben |
| ---: | --- | --- | ---: |
| 1 | Einstieg | Begriff oder Regel erkennen | 2.538 |
| 2 | Grundlagen | an einem einfachen Beispiel verstehen | 1.357 |
| 3 | Anwendung | in einer Prüfungssituation anwenden | 1.599 |
| 4 | Analyse | mehrere Angaben eines Falls verknüpfen, Fehler finden, mehrstufig rechnen | 85 |
| 5 | Bewertung | Alternativen abwägen und eine begründete Empfehlung geben | 13 |

Die Stufen 4 und 5 sind bewusst schmal gehalten. Hier steht ein ganzer Fall mit mehreren Zahlen oder Anforderungen im Mittelpunkt, nicht ein einzelner Begriff. Beispiele sind eine Engpassrechnung mit Kapazitätsgrenze (L345), die Gesamtkosten einer Anschaffung über drei Jahre (L333), eine Datenpanne mit Meldefrist (L337) und die Wahl zwischen Wasserfall und Scrum für einen konkreten Auftrag (L363). Jede Fallakte endet mit einer Teilaufgabe der Stufe 4. Der Lernkern zieht die höheren Stufen erst heran, wenn ein Sonnensystem weit genug fortgeschritten ist: Die Zielstufe steigt alle drei Systeme um eins.

Für LF 9 sind 34 Aufgaben entstanden: Ist-Aufnahme, Netzdienste, Benutzer- und Zugriffskonzept mit Berechtigungsmatrix und Rezertifizierung, Lizenzmodelle mit Rechnung, Managed Services, Umsetzungskontrolle, Dokumentation des neuen Ist-Zustands und eine Mitarbeiterschulung von der Zielgruppe bis zur Erfolgskontrolle. Weitere 16 Aufgaben üben englische Kundensituationen nach Ausbildungsrahmenplan A2 c und e: Tickets, Datenblätter, Release Notes, Servicezeiten aus einem SLA und eine Antwort-Mail in einfachem Englisch.

Zwei Aufgaben hängen an Regeln, die sich ändern können. Die GWG-Grenze liegt 2026 bei 800 € netto. Sie bleibt auch 2027 so. Die vorgeschlagenen 1.200 € stehen nicht in dem Gesetz, dem der Bundesrat am 18. Dezember 2026 zugestimmt hat. L331 stützt sich auf den Angemessenheitsbeschluss zum EU-US Data Privacy Framework. Er gilt, ist aber rechtlich umstritten. Die Erklärung sagt das ausdrücklich.

## Prüfungsschwerpunkte

| Prüfungsbereich | Anteil an der Abschlussprüfung | Aus dem Rahmenplanabgleich |
| --- | ---: | ---: |
| AP1 · Einrichten eines IT-gestützten Arbeitsplatzes | 20 % | 132 |
| AP2 · Digitale Entwicklung von Prozessen | 50 % | 39 |
| AP2 · Entwicklung eines digitalen Geschäftsmodells | 10 % | 153 |
| AP2 · Kaufmännische Unterstützungsprozesse | 10 % | 150 |
| AP2 · Wirtschafts- und Sozialkunde | 10 % | 166 |

Die letzte Spalte zählt die Aufgaben L001 bis L640, die beim Abgleich mit Ausbildungsrahmenplan, Rahmenlehrplan und Prüfungsanforderungen für bis dahin fehlende Inhalte entstanden sind. Die Prozentwerte sind die offiziellen Prüfungsgewichte. Wie viele Aufgaben es je Prüfungsbereich gibt, steht im [Rahmenplanabgleich](rahmenplan.md). Der Projektbereich umfasst eine betriebliche Projektarbeit mit Dokumentation sowie Präsentation und Fachgespräch. In Allgorithmus übst du dafür Prozessanalyse, Variantenentscheidung, Messung, Abnahme und frei formulierte Begründungen. [Ausbildungsordnung §§ 11 und 15](https://www.gesetze-im-internet.de/digimankflausbv/inhalts_bersicht.html)

Der [Rahmenplanabgleich](rahmenplan.md#schulische-lernfelder) zeigt die Verteilung auf alle zwölf Lernfelder. Für eine schriftliche Übungsrunde kannst du im Quiz Prüfungsschwerpunkt und Lernfeld wählen und anschließend beim Format Rechnen oder Offener Fall einstellen. Mit der Freitext-Option entfallen die Antwortvorgaben bei Auswahlaufgaben. [AkA-Prüfungsübersicht](https://www.ihk-aka.de/pruefungen/ap/berufe/detail/b6480)

## Herkunft der Übungsformen

| Umfang | Inhalt |
| ---: | --- |
| 67 | Grundlagen zu Netzwerken, Datenbanken, Wirtschaft und Prozessen, soweit kein Fachbegriff sie schon abdeckt |
| 1.966 | 600 Kernbegriffe aus 50 Modulen: Definition, Praxisfall-Paar, Eingabe ohne Vorgaben und 166 Transferfälle |
| 1.522 | [Weitere Lexikonbegriffe](../tools/lexikon.txt) mit je einer Frage |
| 940 | [Zweite Fragen](../tools/varianten.txt) zu diesen Begriffen aus einem anderen Blickwinkel |
| 200 | Vier offene Arbeitsaufträge je Modul: drei betriebliche Entscheidungen und eine Erklärung für neue Kolleginnen |
| 94 | 30 Rivalenfälle mit bis zu drei Schritten und Aufgaben zur digitalen Entsorgung |
| 120 | 30 betriebliche Rechenmodelle mit je vier Arbeitsaufträgen |
| 130 | [65 Grundrechnungen](../tools/calculations.py) mit je zwei Aufgaben und bis zu acht weiteren Zahlensätzen |
| 180 | 18 Fallakten zu Ausschlusskriterien, Kosten, Nutzwert, Budget und fachlichen Entscheidungen |
| 126 | [Berufspraxis](../tools/fieldwork.txt) für AP1, AP2, Projekt und WiSo |
| 42 | [Grafische Fälle](../tools/figures.py) mit einer gemeinsamen Datenquelle für Beschriftungen, Werte und Darstellung |
| 49 | [Weitere Praxisaufgaben](../tools/practice_101.txt) zu Service, Betrieb, Arbeitsplatz, Daten, Geschäftsmodellen, Projektentscheidungen und WiSo |
| 86 | [Prüfungsübungen](../tools/exam_cases.txt) zu Arbeitsplatz, Service, vernetztem Betrieb, Datenanalyse, Geschäftsmodellen, Rechnungswesen, Projektarbeit und WiSo |
| 41 | [21 Anlagen](../tools/exam_practice.py) mit Tabellen, Liniengrafiken, Abläufen und parallelen Arbeitspaketen |
| 72 | [Zwölf Prüfungsfälle](../tools/dossiers.py) mit 39 gemeinsamen Anlagen und 34 nachgerechneten Zahlenaufgaben |
| 300 | [Aussagen](../tools/truth.txt) für Wahr oder falsch |
| 76 | [Umkehraufgaben](../tools/variants.py): dieselbe Regel aus anderer Richtung |
| 665 | [Rahmenplanabgleich](../tools/syllabus.txt) für Inhalte, die vorher fehlten, mit einer Erklärung zu jeder Option, darunter LF 9, englische Kundensituationen und Fallaufgaben der Stufen 4 und 5 |

Die Fallakte „Sperrmüllportal“ beginnt mit vier Angeboten. Einzelne Angebote kommen wegen fehlender Pflichtfunktionen nicht infrage. Die Monatsrate und der Gesamtpreis können zu unterschiedlichen Entscheidungen führen. Im nächsten Schritt ändert die Gewichtung von Anmeldung und Disposition den Vergleich. Die letzte Frage behandelt die Wirksamkeit des digitalisierten Ablaufs.

## Vernetzte Prüfungsfälle

Öffne **Quiz → Fallakte** und wähle einen Prüfungsfall. Auch jede Prüfungsprobe beginnt mit einer Akte. Jede der zwölf Akten enthält sechs offene oder numerische Teilaufgaben und drei bis vier gemeinsame Anlagen. Unter **Unterlagen** wechselst du zwischen Kundenanforderungen, Tabellen und betrieblichen Notizen. Dieselben Daten bleiben während der Bearbeitung verfügbar. Die Aufgabenfolge führt von der Auswertung über Rechenwege und Tests bis zur begründeten Entscheidung.

| Schwerpunkt | Prüfungsfälle |
| --- | --- |
| AP1 · IT-Arbeitsplatz | Netz für die Lernwerkstatt, Arbeitsplätze im Werkstofflabor, Datenverlust im Architekturbüro, Bildschirmplätze im Kundencenter |
| AP2 · Digitales Geschäftsmodell | Terminportal für den Reparaturdienst, Bestandsmeldungen im Ersatzteillager, Vorbestellen am Food-Truck, Chatbot bei den Stadtwerken |
| AP2 · Kaufmännische Unterstützung | Scanner für die Mehrweglogistik, Servicepauschale im Medienzentrum, Notebooks kaufen oder leasen, Ersatzakkus im Zentrallager |

Filter helfen, eine passende Akte zu finden. Ein neuer Prüfungsfall wird mit allen Teilaufgaben geöffnet. Ein falsch berechnetes Zwischenergebnis hindert dich nicht daran, die nächste Frage anhand der Anlagen zu bearbeiten.

Alle Szenarien, Unterlagen, Werte, Aufgaben und Musterantworten sind eigenständig verfasst. Die Fälle enthalten fiktive Betriebsdaten und keine personenbezogenen Daten. Aufgaben und Bearbeitung bleiben in der App. Der veröffentlichte Beispielbogen dient als Orientierung für die Gliederung in Fallbeschreibung, Anlagen und Teilaufgaben. [IHK-Beispielprüfung AP1](https://www.ihk.de/blueprint/servlet/resource/blob/5462596/5b5d94f906ff5ce84a6e843293614d03/beispielaufgabe-zu-it-abschlusspruefung-teil-1-data.pdf)

## Lernfelder und Prüfungsbezug

| Lernfelder | Schwerpunkte der App |
| --- | --- |
| 1 bis 3 | Betrieb, Zusammenarbeit, Kundenbedarf, Arbeitsplatz, Clients und Netzwerkdienste |
| 4 bis 6 | Schutzbedarf, Rechte, Datenmodelle, Programmlogik und Support |
| 7 bis 9 | Projektarbeit, Beschaffung, Verträge und vernetzte IT-Lösungen |
| 10 | Wertschöpfung, Bilanz, Finanzierung, Preise und Kennzahlen |
| 11 | Datenqualität, SQL, Austauschformate und Auswertung |
| 12 | Prozessaufnahme, Geschäftsmodelle, Marketing und Digitalisierung |

Die Zuordnung markiert einen Übungsschwerpunkt. Die eigenständige Teilaufgabe entscheidet über die Zuordnung. So gehören Kosten- und Nutzwertvergleiche der Fallakten zur Beschaffung in LF 8, während fachspezifische Folgefragen ihrem jeweiligen Modul zugeordnet bleiben. Das Quiz kann die AP2-Schwerpunkte „Digitales Geschäftsmodell“ und „Kaufmännische Unterstützung“ gesondert filtern, orientiert an [Paragraf 12](https://www.gesetze-im-internet.de/digimankflausbv/__12.html) und [Paragraf 13](https://www.gesetze-im-internet.de/digimankflausbv/__13.html) der Ausbildungsordnung. AP1, AP2, Projekt und WiSo sind separate Filter. Einzelne Aufgaben berühren weitere Lernfelder. Eine Häufigkeit im Katalog ist keine Aussage über die erwartete Punkteverteilung.

- [KMK-Rahmenlehrplan](https://www.kmk.org/fileadmin/Dateien/pdf/Bildung/BeruflicheBildung/rlp/Kaufleute_fuer_Digitalisierungsmanagement_19-12-13_EL.pdf) und [Ausbildungsrahmenplan](https://www.gesetze-im-internet.de/digimankflausbv/anlage.html) für schulische und betriebliche Lernziele. Ergänzend liegen der Bearbeitung die bereitgestellte Verordnung und die sachliche und zeitliche Gliederung zugrunde.
- [AkA-Prüfungsübersicht](https://www.ihk-aka.de/pruefungen/ap/berufe/detail/b6480) und [Änderung der Prüfungskataloge](https://www.ihk-aka.de/aktuelles/pruefungsnews/detail/202409) für die Orientierung an den Prüfungsbereichen.
- [IHK-Leitfaden für die Projektarbeit](https://www.ihk.de/blueprint/servlet/resource/blob/5557540/4e17136fa2e98543a01a82faadea26a8/leitfaden-kaufleute-fuer-digitalisierungsmanagement-data.pdf) und [BIBB-Umsetzungshilfe](https://www.bibb.de/dienst/publikationen/de/16667) für fachliche Entscheidungen, Dokumentation und Präsentation.
- [Öffentliche Prüfungsrückblicke](https://it-berufe-podcast.de/vorbereitung-auf-die-ihk-abschlusspruefung-der-it-berufe/themen-der-schriftlichen-ihk-pruefungen-der-it-berufe/) zur gemeinsamen AP1, beispielsweise für Nutzwertanalyse, Subnetting, Schreibtischtests, Rollout und Stromkosten. Die berufsbezogenen AP2-Themen der Fachinformatik werden nicht als KDM-Prüfung interpretiert.

Die Redaktion verwendet eigene Fälle. Vollständige kostenpflichtige Altprüfungen und eine fachliche Freigabe durch die IHK liegen nicht vor.

## Redaktion und Rechte

Im Ausgangsbestand begannen 300 Aufgaben mit „Glossar ergänzen“ und 575 weitere mit derselben Aufforderung zu zwei Notizen. Die überarbeiteten Varianten verwenden Definitionen, konkrete Situationen und unterschiedliche Arbeitsaufträge. Die Auswahl im Quiz bevorzugt innerhalb einer Runde unterschiedliche Aufgabenfamilien und Aufgabenanfänge. Im adaptiven Modus berücksichtigt sie weiterhin Lernbedarf und fällige Wiederholungen.

Tabellen sind direkt in der Frage sichtbar. Auf schmalen Displays und bei größerer Schrift erscheinen die Spaltenwerte untereinander. Liniengrafiken zeigen zusätzlich die genauen Messwerte. Beim Vergrößern bleiben längere Anlagen scrollbar.

Bei jeder Auswahlaufgabe erklärt Allgorithmus jede Option einzeln. Die handgeschriebenen Erklärungen stehen in [feedback.txt](../tools/feedback.txt) und in den Quelldateien der Aufgaben. Rechenmodelle nennen die Regel und zeigen die eingesetzten Werte. Bei offenen Antworten stehen Musterlösung und Kriterien zur eigenen Nachprüfung bereit. Ausgemusterte Kennungen werden nicht wiederverwendet.

Der neue Inhalt besteht aus selbst geschriebenen Beispieldaten, Aufgaben und Lösungen. Öffentliche Prüfungsrückblicke und amtliche Unterlagen dienten der Themenwahl. IHK-Klausuren werden über den Verlag angeboten. Veröffentlichung und Bearbeitung fremder Aufgaben und Grafiken können Nutzungsrechte voraussetzen. Bei erkennbaren Übernahmen ist eine neue Aufgabenidee mit anderer Situation, neuem Datenmaterial und eigenständiger Lösung erforderlich. Die Suche im Bestandskatalog nach Quellenvermerken und Prüfungsbezeichnungen ersetzt keinen Abgleich mit sämtlichen Originalklausuren. [IHK zu Prüfungsaufgaben und Katalogen](https://www.ihk.de/koeln/hauptnavigation/ausbildung/auszubildende/pruefungsaufgaben-und-pruefungskataloge-5209530) · [UrhG § 2](https://www.gesetze-im-internet.de/urhg/__2.html) · [UrhG § 23](https://www.gesetze-im-internet.de/urhg/__23.html)

Neue Rechtsfälle orientieren sich unter anderem an [§ 377 HGB](https://www.gesetze-im-internet.de/hgb/__377.html), [§§ 437 ff. BGB](https://www.gesetze-im-internet.de/bgb/__437.html), [§ 20 BBiG](https://www.gesetze-im-internet.de/bbig_2005/__20.html), [§ 4 ArbZG](https://www.gesetze-im-internet.de/arbzg/__4.html), [§ 87 BetrVG](https://www.gesetze-im-internet.de/betrvg/__87.html) und [Art. 5, 28 und 33 DSGVO](https://eur-lex.europa.eu/legal-content/DE/TXT/?uri=CELEX:32016R0679).

## Qualitätskontrolle 1.0.1

Der Abgleich mit den öffentlichen AP1-Rückblicken für Frühjahr und Herbst 2025 und 2026 führt unter anderem zu zusätzlichen Aufgaben zu Reihenschaltung von Monitoren, Schreibtischtests, Dateisystemen, Datenmodellen, Stromkosten und Rechnungskontrolle. Die neuen AP2-Fälle behandeln unter anderem Kundennutzen, Provisionsmodelle, operative Kennzahlen, SQL, Kapazitätsplanung und Finanzierungsentscheidungen. Die Prüfung in [verify.py](../tools/verify.py) kontrolliert alle Datensätze, prüft die Trennung von SQL und RAID gegenüber AP1, prüft die Fallakten auf vollständige Folgen, sucht verräterische Lösungsbegriffe bei längeren Lücken und rechnet die sechs neuen Zahlenaufgaben separat nach. Die Ausgabe der 25 umgekehrten Notizpaare wurde überarbeitet.

## Technische Trennung

[build_sample.py](../tools/build_sample.py) baut aus den Textquellen, [calculations.py](../tools/calculations.py) und [workshop.py](../tools/workshop.py) eine SQLite-Datenbank nach [catalog.sql](../app/src/main/assets/catalog.sql). Der Android-Code lädt die Datenbank schreibgeschützt. Für eine andere Quelle ist die Funktion `bundled` in [Ledger.kt](../app/src/main/java/de/ambivalenton/allgorithmus/Ledger.kt) der Übergabepunkt. Die Datenbank mit den Lernversuchen bleibt davon getrennt.

Die Prüfung vergleicht den ausgelieferten SQLite-Inhalt auf Feldebene mit einem frischen Aufbau. Der Modelltest prüft alle Musterlösungen, die gebundenen Antwortmengen und die freie Eingabe. Bei der Bearbeitung IDs stabil lassen und bei fachlich veränderter Lösung eine neue ID vergeben. Vor einer neuen Veröffentlichung die betroffenen Varianten und Erklärungen gemeinsam lesen.
