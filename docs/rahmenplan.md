# Abgleich von Allgorithmus mit Ausbildungsordnung und Rahmenlehrplan

## Befund am 25. Dezember 2026

Die Übungsbank umfasst 6.676 Aufgaben zu 2.122 Fachbegriffen in 3.951 Aufgabenfamilien. Der Katalog enthält 83 Einzelaufgaben mit 42 Schaubildern. Dazu kommen 72 Teilaufgaben in zwölf vollständigen Prüfungsfällen mit 39 gemeinsamen Anlagen. Die Prüfungsfälle stehen im Quiz unter **Fallakte**.

| Prüfungsschwerpunkt | Aufgaben | Auswahl einer Antwort | Auswahl zweier Antworten | Lücke | Rechnen | Offene Antwort | Wahr oder falsch |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| AP1 | 1.860 | 1.152 | 195 | 140 | 111 | 172 | 90 |
| AP2 schriftliche Fachaufgaben | 3.268 | 1.990 | 319 | 202 | 302 | 305 | 150 |
| Projekt | 598 | 363 | 62 | 42 | 30 | 71 | 30 |
| WiSo | 950 | 717 | 70 | 39 | 39 | 55 | 30 |

Die Bank trennt Projekt und WiSo als eigene Filter vom übrigen zweiten Prüfungsteil. Bei AP1 richtet sich die Zuordnung nach den Kompetenzen der ersten 18 Monate aus den Berufsbildpositionen A1 bis A7 und dem entsprechenden Schulstoff. Die Nummer des Lernfelds allein entscheidet nicht über den Prüfungsteil. Ein Beispiel ist die Planung von Tätigkeiten für einen neuen Arbeitsplatz. Sie kann trotz des späteren Projektschwerpunkts bereits in AP1 relevant sein.

## Abgleich im Dezember 2026

Alle Berufsbildpositionen des Ausbildungsrahmenplans (A1 bis A15, B1 bis B5), die zwölf Lernfelder des Rahmenlehrplans und die Prüfungsanforderungen der Ausbildungsordnung wurden in einzelne Lernziele zerlegt. Zu jedem Lernziel wurden passende Aufgaben gesucht. Wo keine oder keine ausreichende Aufgabe existierte, entstanden die Aufgaben L001 bis L283 in [syllabus.txt](../tools/syllabus.txt). Als Gegenprobe dienten die vorliegenden PDF-Fassungen der Verordnung, des Ausbildungsrahmenplans und der sachlichen und zeitlichen Gliederung in der Fassung vom 28. Februar 2020. Sie stimmen mit der amtlichen Fassung überein.

Ein zweiter Durchgang hat die Tiefe geprüft, nicht nur die Abdeckung. LF 9 war mit 85 Aufgaben das dünnste Lernfeld, obwohl der Rahmenlehrplan dort einen vollständigen Kundenauftrag beschreibt: Anforderungen aus Gespräch und Prozessmodell, Ist-Aufnahme, Netzdienste, ein Benutzer- und Zugriffskonzept unter Datenschutz und Datensicherheit, Beratung zu Lizenzen und Dienstleistungen, Umsetzung und Kontrolle, Dokumentation des neuen Ist-Zustands sowie Planung, Durchführung und Reflexion einer Mitarbeiterschulung. Jeder dieser Schritte hat jetzt eigene Aufgaben (L284 bis L316). Für die Fremdsprache aus LF 6 und den Positionen A2 c und e kamen englische Kundensituationen dazu (L317 bis L332). Bis dahin gab es außerdem nur Aufgaben der Stufen 1 bis 3. Die Fallaufgaben L333 bis L367 und die Schlussaufgaben der Fallakten verlangen Analyse und Bewertung über alle Prüfungsbereiche. Alle Rechenaufgaben darunter rechnet [verify.py](../tools/verify.py) unabhängig nach, bei der Engpassrechnung durch vollständiges Durchprobieren aller Kombinationen.

Ein dritter Durchgang hat den ganzen Katalog nach rund 200 Fachbegriffen des Rahmenplans und der Prüfungskataloge durchsucht. Was fehlte oder nur ein- bis dreimal vorkam, bekam eigene Aufgaben (L368 bis L425): WPA3 und Gast-WLAN, Black- und White-Box-Test, Lewin, Data-Mining und Data-Warehouse, digitaler Zwilling, Bestellschaltfläche und Widerruf im Onlinehandel, Factoring, Crowdfunding, Buchungssatz und GuV, Bezugsquellen, Ausschreibung und Incoterms, Mutterschutz, Elternzeit und AGG, Leitungsspanne, Löschkonzept, Folgenabschätzung, Passkey, IT-Grundschutz, ISO-Normen, Barrierefreiheitsstärkungsgesetz, Normalformen und EPK.

Ein vierter Durchgang hat die öffentlichen Themenrückblicke zur AP1 von 2021 bis 2026 und die Prüfungsinhalte der Ausbildungsordnung Thema für Thema gegen den Katalog gehalten (L426 bis L520). Neu sind unter anderem Dual Channel und ECC, USB-C und Thunderbolt, Gruppenrichtlinien und PowerShell, Thin Clients, Kabelwahl, NAT und DMZ, Single Sign-on, Härtung, Betroffenenrechte, V-Modell, REST-API, Data Lake, maschinelles Lernen, Balanced Scorecard, Six Sigma, Outsourcing, optimale Bestellmenge, Vollmachten, Marke und Patent, Teamphasen, Führungsstile und Konfliktgespräche. Dazu kommen 48 Rechenaufgaben und sechs Fallakten, damit jeder schriftliche Bereich vier vollständige Fälle hat.

Ein fünfter Durchgang hat rund 1.500 Begriffe aus Ausbildungsordnung, Rahmenlehrplan, [BIBB-Umsetzungshilfe](https://www.bibb.de/dienst/publikationen/de/16667), Prüfungsrückblicken und mehreren Lernportalen mit Lexikon und Katalog verglichen. 1.403 davon fehlten im Lexikon und stehen jetzt darin. Wo der Katalog zu einem prüfungsrelevanten Begriff keine oder kaum Anwendung hatte, entstanden 120 Aufgaben (L521 bis L640): Handelskalkulation rückwärts und als Differenz, Liquidität in drei Graden, Anlagendeckung, Darlehensarten, Abschreibungsarten, Zuschlagskalkulation, Buchungssätze, Bilanzveränderungen, Beweislastumkehr, Mängel nach dem Recht auf Reparatur, Widerrufsschaltfläche, Werbekennzahlen, Prompts, Projektorganisation, Abmahnung und Aufhebungsvertrag, Beiträge, Kaufkraft, Gewinnverteilung, Sicherheitszeichen und Verpackungsgesetz. Die 57 Rechenaufgaben darunter rechnet [verify.py](../tools/verify.py) unabhängig nach.

Ein sechster Durchgang hat den Katalog noch einmal mit Ausbildungsordnung, Rahmenlehrplan, BIBB-Umsetzungshilfe, dem Arbeitsmaterial des Landes Sachsen, mehreren Lernportalen und den AP1-Themen bis Herbst 2026 verglichen. 119 fehlende Begriffe stehen jetzt im Lexikon. Dazu kamen 25 Anwendungsaufgaben (L641 bis L665). Dazu gehören Ohmsches Gesetz und elektrische Leistung, TCP/IP-Modell, Drei-Ebenen-Modell, BASE, Sternschema, Data Lineage, TIMWOOD und OEE, COBIT, Recall und Precision, White Label, Gefahrübergang und Rügepflicht, Hol-, Bring- und Schickschuld, Data Act, Cyber Resilience Act, eIDAS, Digital Markets Act, Lohnformen, Kündigungsgründe und Sozialauswahl, reales und nominales BIP sowie Motivation.

Ein siebter Durchgang hat die Begriffe gesucht, nach denen nur eine einzige Aufgabe fragt. Diese 940 Begriffe haben jetzt eine zweite Frage aus einem anderen Blickwinkel. Sechs ältere Aufgaben sind überarbeitet, weil sich zwei Fragen fast glichen oder die Form der Antwort die Lösung verriet.

Danach wurden Fragen, Antworten und Erklärungen auf IHK-Niveau überarbeitet. Ablenker, die fachlich ebenfalls zutreffen könnten, sind in [overlaps.txt](../tools/overlaps.txt) als Konfliktpaare hinterlegt und erscheinen nie zusammen mit der Lösung. Jede Antwortoption einer Auswahlaufgabe hat eine eigene Erklärung. Doppelte Aufgaben wurden ausgemustert, wie im [Katalog](katalog.md#schlank-aber-mit-abwechslung) beschrieben. Auch nach dieser Verdichtung ist jede Position mit Aufgaben belegt.

## Betriebliche Kompetenzen

Die Kennungen entsprechen Abschnitt A und B der [Anlage zur Ausbildungsordnung](https://www.gesetze-im-internet.de/digimankflausbv/anlage.html). Die Beispiele sind konkrete Aufgaben-IDs für die redaktionelle Nachprüfung. Zu jeder Position ist ein möglicher Nachweis aus der Praxis angegeben. Das selbstständige Handeln im Betrieb und ein Fachgespräch lassen sich durch ein Quiz nur teilweise abbilden.

| Position | Beispiel aus der Bank | Ergänzende praktische Leistung |
| --- | --- | --- |
| A1 Planung und Auftragsklärung | H009, H084, V00B | Termin- und Ressourcenplan mit Auftraggeber abstimmen |
| A2 Kundenberatung | H004, H006, H085 | Beratung auf Deutsch und Englisch führen |
| A3 IT-Lösungen beurteilen | H012, H014, V16A | Auswahl unter technischen und wirtschaftlichen Kriterien begründen |
| A4 IT-Systeme und Software | H000, H002, H024, V14A | Anwendung anpassen, barrierefrei bedienen und testen |
| A5 Qualität | H013, H025, H046 | Abweichung dokumentieren und Maßnahme nachprüfen |
| A6 Sicherheit und Datenschutz | H021, H022, H087 | Schutzbedarf feststellen und Wiederherstellung erproben |
| A7 Leistung und Abschluss | A05-G09, H008, V04A | Einweisung durchführen und Abnahme protokollieren |
| A8 Prozesse und Daten | H028, B02-X2, V06B | Ist- und Sollablauf mit echten Prozessdaten vergleichen |
| A9 Informationsbedarf und Datenbereitstellung | H032, H089, H122 | Import testen, Berechtigungen prüfen und Datenübergabe abnehmen |
| A10 Digitale Geschäftsmodelle | H036, H091, V08B | Kundennutzen messen und Erlösmodell erproben |
| A11 Verträge | H051, H052, H062 | Leistungsumfang und Finanzierung im Vertragsentwurf festhalten |
| A12 Beschaffung | H054, H055, H093, V11B | Angebote verhandeln und Lieferung prüfen |
| A13 Steuerung und Kontrolle | H058, H094, H127, V10B | Betriebsabrechnungsbogen und Nachkalkulation erstellen |
| A14 Datensicherheit | H047, H049, H092, V12A | Rechtekonzept und Wiederanlauf mit Fachbereich testen |
| A15 Datenschutz und Schutzrechte | H106, H107, H135, H136 | Datenfluss, Freigaben und Geltung von Nachweisen abstimmen |
| B1 Ausbildung und Arbeitsleben | W01-G05, H098, H126, H134 | Abrechnung und persönliche Weiterbildungsziele erläutern |
| B2 Betriebsorganisation | H105, H137 | Abläufe und Zuständigkeiten im eigenen Betrieb skizzieren |
| B3 Arbeitsschutz | H067, H103 | An einer betrieblichen Unterweisung teilnehmen |
| B4 Umwelt | H068, H097, V03B | Wiederverwendung und Verbrauch von Geräten beurteilen |
| B5 Digitale Zusammenarbeit | H090, H101, H102, H104 | Inklusive Besprechung und gemeinsame Dokumentbearbeitung durchführen |

## Schulische Lernfelder

| LF | Gesamt | Ergänzt | Geprüfte und ergänzte Schwerpunkte |
| --- | ---: | ---: | --- |
| 1 | 735 | 166 | Organisation, Ausbildung, Entgelt, Arbeitsschutz und digitale Zusammenarbeit |
| 2 | 483 | 39 | Bedarf, Komponenten, Lizenzen, Barrierefreiheit und Angebote |
| 3 | 314 | 15 | Übertragungsrate, IPv4, IPv6 und Topologien |
| 4 | 365 | 53 | Schutzbedarf, Rücksicherung und personenbezogene Daten |
| 5 | 292 | 22 | Datenmodelle, Klassen, Kontrollfluss und Tests |
| 6 | 136 | 16 | Servicezeiten, Einweisung, Deeskalation, englische Tickets, Kundenmails und Datenblätter |
| 7 | 494 | 26 | Vorgehensmodelle, Softwareergonomie, Abnahme und Projektbegründung |
| 8 | 559 | 58 | Beschaffung, Vertragsgestaltung, Bezugspreis, Mängel und Lieferverzug |
| 9 | 164 | 47 | Ist-Aufnahme, Netzdienste, Zugriffskonzept, Lizenzmodelle, Dienstleistungen, Dokumentation und Mitarbeiterschulung |
| 10 DM | 695 | 95 | Prozesskosten, Grenzkosten, Preisuntergrenze, Kalkulation und Bilanz |
| 11 DM | 471 | 29 | Messqualität, Herkunft, Datenmigration, SQL und Visualisierung |
| 12 DM | 884 | 74 | Geschäftsmodelle, Kundennutzen, Prozessintegration und KI |

„Ergänzt“ zählt die Aufgaben L001 bis L640 aus dem Abgleich im Dezember 2026.

## Quellen und Grenzen

- [Ausbildungsordnung und Prüfungsanforderungen, insbesondere §§ 7 bis 15](https://www.gesetze-im-internet.de/digimankflausbv/BJNR029000020.html) und [KMK-Rahmenlehrplan](https://www.kmk.org/fileadmin/Dateien/pdf/Bildung/BeruflicheBildung/rlp/Kaufleute_fuer_Digitalisierungsmanagement_19-12-13_EL.pdf). Für das dritte Jahr gelten die Lernfelder DM. Zusätzlich wurden die vorliegenden Unterlagen zum Ausbildungsrahmenplan, zur Verordnung und zur zeitlichen Gliederung herangezogen.
- [AkA zur zweiten Auflage](https://www.ihk-aka.de/aktuelles/pruefungsnews/detail/202409) und [berufsspezifische Prüfungsübersicht](https://www.ihk-aka.de/pruefungen/ap/berufe/detail/b6480). SQL und RAID sind dem zweiten Teil zugeordnet. Kontrollfluss wird über Pseudocode, UML und Schreibtischtests geübt. Die Aufteilung in Antwortformate dient dem Training. AP1 verlangt ungebundene Antworten.
- [BIBB-Umsetzungshilfe](https://www.bibb.de/dienst/publikationen/de/16667), [IHK-Handreichung zur Projektarbeit](https://www.ihk.de/blueprint/servlet/resource/blob/5374764/53c5e28583e1a2b267be9f08609fa416/handreichung-digitalisierungsmanagement-data.pdf) und [öffentliche AP1-Themenrückblicke bis Herbst 2026](https://it-berufe-podcast.de/vorbereitung-auf-die-ihk-abschlusspruefung-der-it-berufe/themen-der-schriftlichen-ihk-pruefungen-der-it-berufe/). Die Rückblicke dienen als zusätzliche Hinweise. Für das Projekt sind die Vorgaben der jeweils zuständigen IHK maßgeblich.
- Für LF 9 der Wortlaut des Lernfelds im [KMK-Rahmenlehrplan](https://www.kmk.org/fileadmin/Dateien/pdf/Bildung/BeruflicheBildung/rlp/Kaufleute_fuer_Digitalisierungsmanagement_19-12-13_EL.pdf), für die englischen Aufgaben Position A2 c und e der [Anlage zur Ausbildungsordnung](https://www.gesetze-im-internet.de/digimankflausbv/anlage.html). Für die GWG-Grenze von 800 € gilt [§ 6 Abs. 2 EStG](https://www.gesetze-im-internet.de/estg/__6.html), für Drittlandübermittlungen [Art. 44 ff. DSGVO](https://eur-lex.europa.eu/legal-content/DE/TXT/?uri=CELEX:32016R0679). Beide Stellen sind beim nächsten Katalogstand erneut zu prüfen.
- Für Einzelfälle wurden [UrhG § 31](https://www.gesetze-im-internet.de/urhg/__31.html), [BGB § 305b](https://www.gesetze-im-internet.de/bgb/__305b.html), [BGB § 142](https://www.gesetze-im-internet.de/bgb/__142.html), [BGB § 631](https://www.gesetze-im-internet.de/bgb/__631.html), [EBV § 1](https://www.gesetze-im-internet.de/entgbv/__1.html), [DSGVO Art. 5 und 38 bis 39](https://eur-lex.europa.eu/legal-content/DE/TXT/?uri=CELEX:32016R0679), die [DGUV zum Brandschutz](https://publikationen.dguv.de/widgets/pdf/download/article/324) und das [BSI zur Zertifizierung](https://www.bsi.bund.de/SharedDocs/Downloads/DE/BSI/Publikationen/Broschueren/Zertifizierte-IT-Sicherheit.pdf?__blob=publicationFile&v=3) herangezogen.

Der Katalog enthält selbst formulierte Übungen. Die Prüfung kontrolliert IDs, Format, Antwortschlüssel, Musterantworten, Schaubilder und ausgewählte Rechnungen. Öffentlich nicht verfügbare Klausuren und der vollständige kostenpflichtige Prüfungskatalog wurden nicht ausgewertet. Für eine fachliche Freigabe müssen Lehrkräfte Lösungen und Alternativen einzeln prüfen. Rollenspiele, eine betriebliche Projektarbeit, die Bedienung realer Systeme und ein frei geführtes Fachgespräch bleiben eigenständige Lernaufgaben.
