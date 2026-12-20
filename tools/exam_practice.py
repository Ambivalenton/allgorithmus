"""Original cases and visual exhibits for the five examination areas."""
from collections import Counter
from pathlib import Path

SOURCE = Path(__file__).parent

# Each case ends with one decision and one follow-up requiring the same exhibit.
# Columns after the title describe one accessible data source for both questions.
EXHIBITS = [
    ('Z01', 'A05', 'Servicepriorität', 'table', 'Meldungen der Frühschicht',
     ('Ticket', 'Betroffen', 'Ausweichweg'),
     [('A', '1 Person', 'Ersatzgerät'), ('B', 'Kasse komplett', 'Keiner'), ('C', '8 Personen', 'App nutzbar')],
     ('Der Support priorisiert nach Auswirkung und Dringlichkeit. Der Kassenbetrieb steht. Welches Ticket bearbeitest du zuerst?',
      'Ticket B', 'Ticket A~Ticket C~Alle gleich', 'Ein betrieblicher Kernprozess steht ohne Ausweichweg. Die Anzahl betroffener Personen allein reicht zur Priorisierung nicht.'),
     ('Formuliere für den Kassenbetrieb eine kurze Rückmeldung mit einem konkreten nächsten Schritt und einem Zeitpunkt für die nächste Statusmeldung.',
      '!Wir priorisieren den Ausfall und prüfen sofort, ob die Kassenverbindung am Standort gestört ist. Um 09:30 Uhr melde ich den Stand.', 'prüfen,diagnose,eskalieren~09:30,Uhr,Minuten,Termin',
      'Ein verbindliches Statusupdate schafft Planungssicherheit, ohne eine Reparaturzeit zu versprechen.')),
    ('Z02', 'A10', 'Sicherungsfolge', 'chain', 'Sicherungen im Wochenverlauf', (),
     [('Sonntag', 'Voll · 100 GB'), ('Montag', 'Inkrementell · 8 GB'), ('Dienstag', 'Inkrementell · 11 GB'), ('Mittwoch', 'Inkrementell · 6 GB')],
     ('Welche Sicherungen brauchst du für den Stand am Ende des Dienstags?',
      'Sonntag, Montag und Dienstag', 'Sonntag und Dienstag~Nur Dienstag~Montag und Dienstag', 'Inkrementelle Sicherungen speichern Änderungen seit der jeweils vorherigen Sicherung. Die Kette beginnt mit der Vollsicherung.'),
     ('Wie viel Speicher wird für alle dargestellten Sicherungsstände zusammen belegt? Es gibt keine Komprimierung und keine Mehrfachbelegung.',
      '#125', 'GB', '100 + 8 + 11 + 6 = 125 GB. Es zählt auch die älteste Vollsicherung.')),
    ('Z03', 'A06', 'WLAN-Auslastung', 'line', 'WLAN-Auslastung in Prozent', (),
     [('08:00', 24), ('10:00', 51), ('12:00', 89), ('14:00', 77), ('16:00', 39)],
     ('Ab 80 % startet eine Ursachenprüfung. Welcher gezeigte Messzeitpunkt löst sie aus?',
      '12:00 Uhr', '10:00 Uhr~14:00 Uhr~16:00 Uhr', 'Um 12 Uhr beträgt die Auslastung 89 %. 77 % liegen noch unter der Schwelle. Messpunkte sagen nichts über nicht gemessene Zeiten.'),
     ('Wie groß ist die Differenz zwischen der höchsten Auslastung und dem Wert um 08:00 Uhr?', '#65', 'Prozentpunkte',
      '89 % − 24 % = 65 Prozentpunkte. Ein relativer Anstieg würde hingegen auf 24 % bezogen.')),
    ('Z04', 'A12', 'Schreibtischtest am Scanner', 'table', 'Prüfprotokoll des Warenscanners',
     ('Scan', 'Code gültig?', 'Menge'),
     [('1', 'ja', '2'), ('2', 'nein', '8'), ('3', 'ja', '3'), ('4', 'ja', '0')],
     ('Die Software summiert nur Mengen gültiger Scans. Welcher Scan ändert die Summe trotz gültigem Code nicht?',
      'Scan 4', 'Scan 1~Scan 2~Scan 3', 'Scan 4 erfüllt die Bedingung, addiert aber null. Scan 2 würde acht liefern, wird wegen des ungültigen Codes übersprungen.'),
     ('Die Summe startet bei 10. Das Programm addiert die Mengen aller gültigen Scans. Welchen Endwert erhältst du?', '#15', 'Stück',
      'Scan 1: 10 + 2 = 12. Scan 2: überspringen. Scan 3: 12 + 3 = 15. Scan 4: 15 + 0 = 15.')),
    ('Z05', 'A02', 'Arbeitsmittel bewerten', 'table', 'Zwei Docks und ein Arbeitsplatz',
     ('Dock', 'Ladeleistung', 'Anzeigen'),
     [('Elbe', '65 W', '2 × 4K'), ('Rhein', '100 W', '1 × 4K'), ('Ruhr', '90 W', '2 × 4K')],
     ('Zwei 4K-Anzeigen und mindestens 85 W sind Muss-Kriterien. Welches Gerät kommt zur weiteren Prüfung infrage?',
      'Dock Ruhr', 'Dock Elbe~Dock Rhein~Alle aufgeführten Docks', 'Ruhr erfüllt beide Muss-Kriterien. Bei Elbe fehlt Leistung, bei Rhein der geforderte zweite 4K-Ausgang.'),
     ('Ruhr kostet 145 € netto je Arbeitsplatz. Was kosten drei Docks und genau eine gemeinsame Fracht von 12 € netto insgesamt?',
      '#447', '€', '3 × 145 € + 12 € = 447 €. Fracht wird hier einmal berechnet.')),
    ('Z06', 'A05', 'Servicekennzahl', 'line', 'Erstlösungsquote je Monat in Prozent', (),
     [('Januar', 52), ('Februar', 58), ('März', 57), ('April', 65), ('Mai', 68)],
     ('Das Serviceziel lautet mindestens 60 % Erstlösungen. In welchem Monat wurde es erstmals erreicht?',
      'April', 'Februar~März~Mai', 'Im April liegt die Quote bei 65 %, die vorherigen Werte liegen alle unter 60 %. Mai hält das Ziel erneut.'),
     ('Im Mai wurden 250 Tickets erfasst. Wie viele löste der Support nach der gezeigten Quote im Erstkontakt?',
      '#170', 'Tickets', '0,68 × 250 = 170 Tickets. Die Quote steht im Schaubild, die Gesamtmenge in der Aufgabe.')),
    ('Z07', 'A14', 'Entitäten und Kardinalität', 'table', 'Leihgeräte und Ausleihen',
     ('Ausleihe', 'Gerät', 'Person'),
     [('101', 'G7', 'P2'), ('102', 'G7', 'P5'), ('103', 'G9', 'P2')],
     ('Jeder Ausleihvorgang erfasst ein Gerät. Ein Gerät kann über die Zeit in vielen Vorgängen vorkommen. Wie ist Gerät → Ausleihe?',
      '1 zu n', '1 zu 1~n zu m~n zu 1', 'G7 tritt zweimal auf. Jede einzelne Ausleihe verweist auf genau ein Gerät. Das ergibt 1:n vom Gerät zur Ausleihe.'),
     ('Welche beiden Tabellenspalten verwendest du als Fremdschlüssel der Ausleihe? Beziehe dich auf die dargestellten Namen.',
      'Gerät und Person', 'Ausleihe und Gerät~Nur Ausleihe~Ausleihe und Person', 'Gerät und Person verweisen auf die Stammtabellen. Die Ausleihnummer identifiziert den einzelnen Vorgang.')),
    ('Z08', 'C10', 'Wiederanlauf planen', 'table', 'Rücksicherung unter drei Betriebszielen',
     ('System', 'Verlust max.', 'Ausfall max.'),
     [('Auftrag', '1 Stunde', '4 Stunden'), ('Archiv', '24 Stunden', '48 Stunden'), ('Intranet', '8 Stunden', '12 Stunden')],
     ('Beim Auftrag dauert die Wiederherstellung 3 Stunden, der letzte nutzbare Stand ist 2 Stunden alt. Welche Zielgröße ist überschritten?',
      'Nur RPO', 'Nur RTO~RTO und RPO~Keines', 'RPO begrenzt den vertretbaren Datenverlust. RTO begrenzt die Ausfallzeit. 2 Stunden verletzen 1 Stunde RPO, 3 Stunden halten 4 Stunden RTO ein.'),
     ('Für das Archiv wird alle 48 Stunden gesichert. Um wie viele Stunden muss das Intervall bei zuverlässigen Sicherungen mindestens kürzer werden, um das gezeigte RPO einzuhalten?',
      '#24', 'Stunden', '48 Stunden − 24 Stunden = 24 Stunden. Regelmäßig erfolgreiche Sicherungen sind für die Rechnung vorausgesetzt.')),
    ('Z09', 'C10', 'Netzzonen und Rechte', 'table', 'Vorgesehene Netzverbindungen',
     ('Quelle', 'Ziel', 'Zweck'),
     [('Büro', 'Tickets', 'HTTPS'), ('Tickets', 'Datenbank', 'Fachanwendung'), ('Gastnetz', 'Internet', 'Webzugang')],
     ('Das Gastnetz soll ausschließlich den angegebenen Zweck erfüllen. Wie behandelst du eine Verbindung vom Gastnetz zur Datenbank?',
      'Verbindung sperren', 'Lesenden Zugang freigeben~Nur außerhalb der Arbeitszeit zulassen~Alle internen Ziele erlauben', 'Für Besucher ist Internetzugang vorgesehen. Eine Verbindung zur Datenbank gehört nicht zum benötigten Verkehr.'),
     ('Wie prüfst du nach der Umstellung, ob der Ticketdienst erreichbar und der interne Zugriff aus dem Gastnetz gesperrt ist?',
      '!Ich öffne den Ticketdienst aus dem Büronetz und prüfe aus dem Gastnetz, ob die interne Datenbank unerreichbar bleibt. Zusätzlich teste ich dort den erlaubten Webzugang.', 'Büronetz,Büro~Gastnetz,Gast~gesperrt,unerreichbar,scheitert',
      'Ein Positivtest prüft erlaubte Nutzung. Ein Negativtest bestätigt, dass die Trennung greift.')),
    ('Z10', 'B10', 'Datenqualität am Dashboard', 'table', 'Prüfung der Importdaten',
     ('Quelle', 'Geprüft', 'Fehler'),
     [('App', '800', '24'), ('Kasse', '100', '9'), ('Web', '400', '8')],
     ('Welche Quelle hat die höchste Fehlerquote?',
      'Kasse', 'App~Web~Alle gleich', 'Kasse: 9 ÷ 100 = 9 %. App: 24 ÷ 800 = 3 %. Web: 8 ÷ 400 = 2 %. Die absolute Fehlerzahl der App ist größer, ihre Quote ist niedriger.'),
     ('Wie viele fehlerhafte Datensätze mehr wurden in der App als im Web gefunden?', '#16', 'Datensätze',
      '24 − 8 = 16. Hier sind absolute Fehlerzahlen gefragt.')),
    ('Z11', 'B07', 'SQL und fehlende Werte', 'table', 'Supportzeiten in Minuten',
     ('Ticket', 'Team', 'Dauer'),
     [('1', 'Nord', '12'), ('2', 'Nord', 'NULL'), ('3', 'Süd', '8'), ('4', 'Nord', '18')],
     ('Welchen Wert liefert AVG(Dauer) für Team Nord?',
      '15 Minuten', '10 Minuten~12 Minuten~30 Minuten', 'AVG lässt NULL aus. Die vorhandenen Dauern 12 und 18 werden durch zwei geteilt.'),
     ('Welchen Wert ergibt COUNT(*) nach einem Filter auf Team Nord, ohne Filter auf Dauer?', '#3', 'Zeilen',
      'COUNT(*) zählt jede der drei Nord-Zeilen. COUNT(Dauer) würde zwei liefern.')),
    ('Z12', 'B11', 'Erlös und Marge', 'table', 'Zwei Monatstarife im Pilotbetrieb',
     ('Tarif', 'Erlös je Konto', 'Variabel je Konto'),
     [('Team', '35 €', '11 €'), ('Einzel', '18 €', '7 €')],
     ('Einzel hat mehr Buchungen. Welcher Tarif liefert nach den gezeigten Beträgen den höheren Stückdeckungsbeitrag?',
      'Team', 'Einzel~Beide gleich~Ohne Fixkosten unmöglich', 'Team: 35 € − 11 € = 24 €. Einzel: 18 € − 7 € = 11 €. Die Buchungsmenge wird erst für den Gesamtdeckungsbeitrag gebraucht.'),
     ('Es gibt 20 Team-Konten und 40 Einzel-Konten. Wie hoch ist der gesamte monatliche Deckungsbeitrag?',
      '#920', '€', '20 × 24 € + 40 × 11 € = 480 € + 440 € = 920 €. Fixkosten wären für die Gewinnrechnung noch abzuziehen.')),
    ('Z13', 'B13', 'Conversion und Messbasis', 'table', 'Registrierung im Kundenportal',
     ('Gerät', 'Besuche', 'Registrierungen'),
     [('Mobil', '1000', '40'), ('Desktop', '400', '36'), ('Tablet', '100', '5')],
     ('Welche Geräteklasse weist die höchste Registrierungsquote auf?',
      'Desktop', 'Mobil~Tablet~Alle gleich', 'Desktop 9 %, Tablet 5 %, Mobil 4 %. Eine hohe Besucherzahl kann trotz niedriger Quote zu mehr Registrierungen führen.'),
     ('Wie viele zusätzliche mobile Registrierungen wären bei unveränderten 1.000 mobilen Besuchen erforderlich, damit Mobil 6 % erreicht?',
      '#20', 'Registrierungen', '6 % von 1.000 sind 60 Registrierungen. 60 − 40 = 20 zusätzliche Abschlüsse.')),
    ('Z14', 'B02', 'Ist-Prozess und Übergabe', 'chain', 'Freigabe einer Wartungsanforderung', (),
     [('Eingang', '4 min'), ('Warteschlange', '66 min'), ('Fachprüfung', '12 min'), ('Einplanung', '8 min')],
     ('Wo würdest du zuerst nach einem organisatorischen Hebel suchen, wenn die Fachprüfung unverändert bleiben soll?',
      'In der Warteschlange', 'Bei der Einplanung~Beim Eingang~In der Fachprüfung', '66 der 90 Minuten entfallen auf Warten. Klare Zuständigkeiten und frühere Zuweisung greifen an dieser Stelle an.'),
     ('Die Warteschlange sinkt auf 21 Minuten. Alle anderen Zeiten bleiben gleich. Um wie viel Prozent sinkt die gesamte Durchlaufzeit?',
      '#50', '%', 'Alt: 4 + 66 + 12 + 8 = 90 min. Neu: 4 + 21 + 12 + 8 = 45 min. 45 ÷ 90 × 100 = 50 %.')),
    ('Z15', 'D04', 'Pilotfreigabe', 'table', 'Ergebnisse vor der Freigabe',
     ('Kriterium', 'Abnahmeziel', 'Messung'),
     [('Import', '≥ 99 % korrekt', '99,6 %'), ('Rollen', '0 unzulässige Zugriffe', '1 Zugriff'), ('Tempo', '≤ 2 Sekunden', '1,4 Sekunden')],
     ('Jedes Ziel ist verbindlich. Welche Entscheidung ist fachlich begründet?',
      'Freigabe zurückstellen und Rollenfehler beheben', 'Wegen der Importquote freigeben~Bei 1,4 Sekunden freigeben~Den Rollenfehler nur als Hinweis archivieren', 'Ein unzulässiger Zugriff verletzt das vereinbarte Abnahmekriterium. Gute andere Messwerte können dieses Pflichtziel nicht ausgleichen.'),
     ('Formuliere einen Wiederholungstest für die Freigabe. Nenne Testrolle, Aktion und erwartetes Ergebnis.',
      '!Ich melde mich als Sachbearbeitung ohne Freigaberecht an, versuche eine geschützte Rolle zu ändern und erwarte eine Sperre. Ein berechtigtes Konto prüft separat die erlaubte Änderung.', 'Sachbearbeitung,Benutzer,Rolle~ändern,aufrufen,zugreifen~Sperre,abgewiesen,verweigert',
      'Die Testrolle macht den Fall reproduzierbar. Die Aktion und das erwartete Ergebnis lassen sich im Abnahmeprotokoll prüfen.')),
    ('Z16', 'D02', 'Netzplan mit Puffer', 'fork', 'Dauer der Arbeitspakete in Tagen', (),
     [('Entwurf', '2'), ('Test', '4'), ('Schulung', '7'), ('Abnahme', '1')],
     ('Nach dem Entwurf laufen Test und Schulung parallel. Die Abnahme braucht beides. Welcher Zweig ist für den Endtermin kritisch?',
      'Schulung', 'Test~Beide Zweige~Keiner der Zweige', 'Schulung beansprucht sieben, Test vier Tage. Beide starten am selben Zeitpunkt. Die Abnahme muss auf den längeren Zweig warten.'),
     ('Wie viele Tage darf sich der Start des Tests bei unveränderter Testdauer und gleichzeitiger Verfügbarkeit von Test- und Schulungsteam verzögern, ohne das Projektende zu verschieben?',
      '#3', 'Tage', 'Der Test hat 7 − 4 = 3 Tage Puffer. Danach erreicht er erst nach der Schulung den gemeinsamen Übergabepunkt.')),
    ('Z17', 'C05', 'Kapitalstruktur', 'table', 'Auszug aus der Jahresbilanz',
     ('Posten', 'Seite', 'Betrag'),
     [('Anlagevermögen', 'Aktiva', '190.000 €'), ('Umlaufvermögen', 'Aktiva', '110.000 €'), ('Eigenkapital', 'Passiva', '120.000 €'), ('Fremdkapital', 'Passiva', '180.000 €')],
     ('Das Umlaufvermögen enthält ein positives Bankguthaben. Die Firma kauft einen Server direkt vom Bankkonto. Bilanzsumme und Eigenkapital bleiben gleich. Was ist das?',
      'Aktivtausch', 'Passivtausch~Bilanzverlängerung~Bilanzverkürzung', 'Anlagen nehmen zu, das Bankguthaben als Teil des Umlaufvermögens sinkt. Beide Posten liegen auf der Aktivseite.'),
     ('Wie hoch ist die Eigenkapitalquote der gezeigten Bilanz?', '#40', '%', '120.000 € ÷ 300.000 € × 100 = 40 %. Die Bilanzsumme kann man von beiden Seiten ablesen.')),
    ('Z18', 'C08', 'Gewinnschwelle darstellen', 'table', 'Werkstattaufträge pro Monat',
     ('Aufträge', 'Gesamtkosten', 'Erlös'),
     [('0', '1.800 €', '0 €'), ('30', '2.700 €', '2.400 €'), ('36', '2.880 €', '2.880 €'), ('50', '3.300 €', '4.000 €')],
     ('Bei welcher Menge zeigen Rechnung und Tabelle exakt die Gewinnschwelle?',
      '36 Aufträge', '30 Aufträge~50 Aufträge~0 Aufträge', 'Bei 36 Aufträgen sind Erlös und Gesamtkosten beide 2.880 €. Bei 50 entsteht bereits Gewinn.'),
     ('Welchen Gewinn erzielt die Werkstatt bei 50 Aufträgen nach der dargestellten Rechnung?',
      '#700', '€', '4.000 € Erlös − 3.300 € Gesamtkosten = 700 € Gewinn.')),
    ('Z19', 'W03', 'Preisindizes lesen', 'line', 'Preisindex für den Beispielwarenkorb', (),
     [('2023', 100), ('2024', 107), ('2025', 111), ('2026', 113)],
     ('Der Index steigt weiter, aber jedes Jahr um weniger Indexpunkte. Welche Aussage passt?',
      'Der Warenkorb verteuert sich weiter', 'Die Preise fallen seit 2024~Das Basisjahr hat den höchsten Preis~Die Preise bleiben seit 2024 gleich', 'Die Indexwerte steigen. Ein langsamerer Indexanstieg beschreibt eine schwächere Teuerung bei weiterhin steigenden Preisen.'),
     ('Um wie viele Indexpunkte steigt der Wert von 2024 bis 2026?', '#6', 'Indexpunkte', '113 − 107 = 6 Indexpunkte. Eine relative Veränderungsrate hätte 107 als Bezugsgröße.')),
    ('Z20', 'W04', 'Zielkonflikt im Betrieb', 'table', 'Dienstplanänderung im Serviceteam',
     ('Variante', 'Kosten pro Monat', 'Abenddienste'),
     [('A', '4.800 €', '12'), ('B', '5.150 €', '4'), ('C', '5.500 €', '8')],
     ('Welcher Zielkonflikt zeigt sich im Vergleich A zu B?',
      'Geringere Kosten oder weniger Abenddienste', 'Beide Ziele verbessern sich mit B~B senkt Kosten und erhöht Abenddienste~Beide Varianten haben dieselbe Belastung', 'A ist günstiger. B reduziert die Zahl der Abenddienste. Die Entscheidung setzt eine Gewichtung der wirtschaftlichen und sozialen Ziele voraus.'),
     ('Wie viel Mehrkosten pro Monat entstehen mit B gegenüber A?', '#350', '€', '5.150 € − 4.800 € = 350 € monatlich.')),
    ('Z21', 'D05', 'Nutzen im Fachgespräch', 'line', 'Mittlere Bearbeitungsdauer in Minuten', (),
     [('Vorher 1', 18), ('Vorher 2', 17), ('Pilot 1', 13), ('Pilot 2', 12), ('Pilot 3', 11)],
     ('Was kannst du im Fachgespräch auf Basis dieser fünf Messwerte begründet sagen?',
      'Im Pilot lagen die beobachteten Mittelwerte niedriger', 'Die Software ist nachweislich die einzige Ursache~Alle Einzelfälle wurden schneller~Der Dauerbetrieb ist damit geprüft', 'Die Grafik zeigt Mittelwerte im Beobachtungszeitraum. Ohne Stückzahlen, Fallmix und Vergleichsbedingungen bleibt eine Aussage über Ursachen und Dauerbetrieb offen.'),
     ('Nenne zwei Informationen, die du zusätzlich brauchst, um die Pilotzahlen fair mit dem Ausgangszustand zu vergleichen.',
      '!Ich prüfe die Fallzahl und ob früher und im Pilot vergleichbar komplizierte Fälle bearbeitet wurden. Ich halte die Definition der Messdauer gleich.', 'Fallzahl,Stichprobe,Anzahl~Fallmix,Schwierigkeit,Komplexität,vergleichbar',
      'Eine kleine Stichprobe reagiert stärker auf Ausreißer. Ein veränderter Fallmix kann den Mittelwert beeinflussen.')),
    ('Z22', 'A11', 'Zweck und Zugriff', 'table', 'Felder in der Kursanmeldung',
     ('Feld', 'Zweck', 'Pflicht geplant'),
     [('Name', 'Teilnahmeliste', 'ja'), ('Kontakt', 'Terminänderung', 'ja'), ('Geburtsdatum', 'kein Bedarf', 'ja')],
     ('Welche Pflichtangabe sollte der Betrieb nach dem beschriebenen Bedarf streichen?',
      'Geburtsdatum', 'Name~Kontakt~Alle Felder beibehalten', 'Für das Geburtsdatum ist kein Zweck erkennbar. Für Teilnahmeliste und Terminänderung sind zweckbezogene Angaben vorgesehen.'),
     ('Welche zwei Punkte überprüfst du zusätzlich, bevor du den Erhebungsprozess freigibst?',
      '!Ich kläre die Rechtsgrundlage der Verarbeitung und begrenze die Speicherdauer. Nur berechtigte Mitarbeitende erhalten Zugriff.', 'Rechtsgrundlage,Rechtsbasis~Speicherdauer,Löschfrist,Zugriff,Berechtigung',
      'Auch notwendige Daten brauchen eine Rechtsgrundlage sowie Regeln für Zugriff und Löschung. Eine Pflichtmaske schafft diese Voraussetzungen nicht.')),
]


def add_exam_practice(add, units):
    counts = Counter()

    def write(code, module, topic, level, prompt, answer, *other, family=None, figure=None):
        subject, _, area = units[module]
        opts = dict(ref=module, family_override=family, figure=figure)
        if answer.startswith('#'):
            unit, why = other
            value = answer[1:]
            fmt = 'number'
            add(code, (subject, topic, area), fmt, level, prompt, value, why, unit, **opts)
        elif answer.startswith('!'):
            criteria, why = other
            fmt = 'text'
            add(code, (subject, topic, area), fmt, level, prompt, answer[1:], why,
                groups=[g.split(',') for g in criteria.split('~')], **opts)
        elif answer.startswith('_'):
            why, = other
            aliases = answer[1:].split('~')
            fmt = 'term'
            add(code, (subject, topic, area), fmt, level, prompt, aliases[0], why, aliases=aliases, **opts)
        else:
            distractions, why, *feedback = other
            keys = answer.split(' + ')
            answers = keys + distractions.split('~')
            fmt = 'single' if len(keys) == 1 else 'multi'
            add(code, (subject, topic, area), fmt, level, prompt, ' · '.join(keys), why,
                choices=answers, groups=[[key] for key in keys],
                option_feedback=feedback[0].split('~') if feedback else (), **opts)
        counts[fmt] += 1

    for code, module, topic, style, title, columns, rows, first, second in EXHIBITS:
        figure = dict(style=style, title=title, rows=[[str(cell) for cell in row] for row in rows])
        if columns:
            figure['columns'] = columns
        for suffix, task in zip('AB', (first, second), strict=True):
            write(code+suffix,module,topic,2 if suffix == 'A' else 3,*task,family=code,figure=figure)

    for line in (SOURCE / 'exam_cases.txt').read_text(encoding='utf-8').splitlines():
        if line and not line.startswith('#'):
            write(*line.split('|'))
    return counts
