# Übungskatalog für Digitalisierungsmanagement

Lunaut enthält 5.400 einzeln gespeicherte Übungsaufgaben. Darin stecken 1.331 gruppierte Aufgabenfamilien und 913 feinere Kompetenzkennungen. Ein Familiencode hilft bei der Auswahl abwechslungsreicher Aufgaben. Er ist kein Nachweis für eine bestimmte Anzahl unabhängiger Prüfungsfälle. Teile des Materials sind aus Vorlagen, gemeinsamen Situationen und variierten Datensätzen aufgebaut. Die fachliche Einzelabnahme mit Lehrkräften und ein Praxistest mit Auszubildenden stehen aus.

| Aufgabenformat | Anzahl | Anteil |
| --- | ---: | ---: |
| Einzelwahl | 2.926 | 54,19 % |
| Mehrfachwahl | 854 | 15,81 % |
| Lückentext | 540 | 10 % |
| Zahlenwert | 540 | 10 % |
| Offener Fall | 540 | 10 % |

Die 3.780 Auswahlaufgaben akzeptieren auch eine getippte Lösung. Für diese Umschaltung entsteht kein zusätzlicher Datensatz. Kurzantworten benötigen eine bekannte Formulierung. Bei eigenständigen Begründungen sieht man die eigene Antwort, eine Musterlösung und den Abgleich einzelner Begriffe. Auch bei voller Punktzahl können sachliche Fehler im Text stecken. Diese Aufgaben erscheinen ausschließlich im Quiz.

## Herkunft der Übungsformen

| Umfang | Inhalt |
| ---: | --- |
| 120 | Grundlagen zu sechs Bereichen, darunter Netzwerke, Datenbanken, Wirtschaft und Prozesse |
| 2.000 | Begriffe, betriebliche Situationen, Rechnungen, Lücken und Begründungen aus 50 Modulen |
| 100 | 30 Bossfälle mit je drei Schritten, vier Gegenproben und sechs Aufgaben zur digitalen Entsorgung |
| 1.800 | Transfer, Gegenüberstellung zweier Notizen, Korrekturen und Erklärungen zu 600 Fachbegriffen |
| 1.200 | 30 betriebliche Rechenmodelle mit je zehn Datensätzen und vier Arbeitsaufträgen |
| 180 | 18 Fallakten zu Ausschlusskriterien, Kosten, Nutzwert, Budget und fachlichen Entscheidungen |

Die Fallakte „Sperrmüllportal“ beginnt mit vier Angeboten. Einzelne Angebote kommen wegen fehlender Pflichtfunktionen nicht infrage. Die Monatsrate und der Gesamtpreis können zu unterschiedlichen Entscheidungen führen. Im nächsten Schritt ändert die Gewichtung von Anmeldung und Disposition den Vergleich. Die letzte Frage behandelt die Wirksamkeit des digitalisierten Ablaufs.

## Lernfelder und Prüfungsbezug

| Lernfelder | Schwerpunkte der App |
| --- | --- |
| 1 bis 3 | Betrieb, Zusammenarbeit, Kundenbedarf, Arbeitsplatz, Clients und Netzwerkdienste |
| 4 bis 6 | Schutzbedarf, Rechte, Datenmodelle, Programmlogik und Support |
| 7 bis 9 | Projektarbeit, Beschaffung, Verträge und vernetzte IT-Lösungen |
| 10 | Wertschöpfung, Bilanz, Finanzierung, Preise und Kennzahlen |
| 11 | Datenqualität, SQL, Austauschformate und Auswertung |
| 12 | Prozessaufnahme, Geschäftsmodelle, Marketing und Digitalisierung |

Die Zuordnung markiert einen Übungsschwerpunkt. AP1, AP2, Projekt und WiSo sind separate Filter. Einzelne Aufgaben berühren weitere Lernfelder. Eine Häufigkeit im Katalog ist keine Aussage über die erwartete Punkteverteilung.

- [KMK-Rahmenlehrplan](https://www.kmk.org/fileadmin/Dateien/pdf/Bildung/BeruflicheBildung/rlp/Kaufleute_fuer_Digitalisierungsmanagement_19-12-13_EL.pdf) und [Ausbildungsrahmenplan](https://www.gesetze-im-internet.de/digimankflausbv/anlage.html) für schulische und betriebliche Lernziele. Ergänzend liegen der Bearbeitung die bereitgestellte Verordnung und die sachliche und zeitliche Gliederung zugrunde.
- [AkA-Prüfungsübersicht](https://www.ihk-aka.de/pruefungen/ap/berufe/detail/b6480) und [Änderung der Prüfungskataloge](https://www.ihk-aka.de/aktuelles/pruefungsnews/detail/202409) für die Orientierung an den Prüfungsbereichen.
- [IHK-Leitfaden für die Projektarbeit](https://www.ihk.de/blueprint/servlet/resource/blob/5557540/4e17136fa2e98543a01a82faadea26a8/leitfaden-kaufleute-fuer-digitalisierungsmanagement-data.pdf) und [BIBB-Umsetzungshilfe](https://www.bibb.de/dienst/publikationen/de/16667) für fachliche Entscheidungen, Dokumentation und Präsentation.
- [Öffentliche Prüfungsrückblicke](https://it-berufe-podcast.de/vorbereitung-auf-die-ihk-abschlusspruefung-der-it-berufe/themen-der-schriftlichen-ihk-pruefungen-der-it-berufe/) zur gemeinsamen AP1, beispielsweise für Nutzwertanalyse, Subnetting, Schreibtischtests, Rollout und Stromkosten. Die berufsbezogenen AP2-Themen der Fachinformatik werden nicht als KDM-Prüfung interpretiert.

Die Redaktion verwendet eigene Fälle. Vollständige kostenpflichtige Altprüfungen und eine fachliche Freigabe durch die IHK liegen nicht vor.

## Technische Trennung

[build_sample.py](../tools/build_sample.py) baut aus den Textquellen, [calculations.py](../tools/calculations.py) und [workshop.py](../tools/workshop.py) eine SQLite-Datenbank nach [catalog.sql](../app/src/main/assets/catalog.sql). Der Android-Code lädt die Datenbank schreibgeschützt. Für eine andere Quelle ist die Funktion `bundled` in [Ledger.kt](../app/src/main/java/de/tomczyk/lunaut/Ledger.kt) der Übergabepunkt. Die Datenbank mit den Lernversuchen bleibt davon getrennt.

Die Prüfung vergleicht den ausgelieferten SQLite-Inhalt auf Feldebene mit einem frischen Aufbau. Der Modelltest prüft alle Musterlösungen, die gebundenen Antwortmengen und die freie Eingabe. Bei der Bearbeitung IDs stabil lassen und bei fachlich veränderter Lösung eine neue ID vergeben. Vor einer neuen Veröffentlichung die betroffenen Varianten und Erklärungen gemeinsam lesen.
