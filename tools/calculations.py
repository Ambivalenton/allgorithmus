"""Practice families. Decimal inputs, no network and no evaluation of strings."""
from decimal import Decimal as D, ROUND_HALF_UP


def fmt(x):
    return format(D(x).quantize(D('.01'), rounding=ROUND_HALF_UP), 'f').rstrip('0').rstrip('.')


def practice():
    tasks = []

    def case(unit_id, unit, prompt, formula, values, compute, level=2):
        first = len(tasks)
        for i, row in enumerate(values.split()):
            args = [D(n) for n in row.split('/')]
            show = [fmt(a).replace('.', ',') for a in args]
            result = fmt(compute(*args))
            label = prompt.format(*show)
            if '.' in result:
                label += ' Runde bei Bedarf auf zwei Nachkommastellen.'
            worked = formula.format(*show) + ' = ' + result.replace('.', ',') + ' ' + unit
            tasks.append((unit_id, unit, label, result, worked, level, i, first))

    case('A01','GiB','{0} Speichermodule mit je {1} GiB. Wie groß ist der gesamte RAM?',
         '{0} × {1}','2/8 4/16 2/32 4/32',lambda a,b:a*b,1)
    case('A02','Pixel','Ein Bildschirm hat {0} × {1} Pixel. Wie viele Bildpunkte sind das insgesamt?',
         '{0} × {1}','1920/1080 1280/720 2560/1440 3840/2160',lambda a,b:a*b,1)
    case('A02','MB','Ein unkomprimiertes Bild enthält {0} Millionen Pixel mit je {1} Bit. Wie viele MB sind das ohne Metadaten? 1 MB = 1 Million Byte.',
         'Je 8 Bit bilden 1 Byte. {0} × {1} ÷ 8','2/24 5/16 12/24 8/32',lambda a,b:a*b/8)
    case('A03','Minuten','Ein Image wird in {0} Minuten auf je {1} PCs gleichzeitig verteilt. Wie lange brauchen {2} PCs ohne Pausen?',
         'Vollständige Gruppen mal Dauer. {2} ÷ {1} × {0}','15/4/20 8/5/40 12/8/24 25/6/36',lambda a,b,c:c/b*a)
    case('A04','€','{0} Nutzer zahlen jeweils {1} € pro Monat. Was kostet das Abo für {2} Monate insgesamt?',
         '{0} × {1} × {2}','8/6/12 12/9/6 24/5/3 30/4.5/12',lambda a,b,c:a*b*c,1)
    case('A04','€','Cloudkosten pro Jahr bei stetig wachsendem Archiv. Jedes Jahr kommen zu Jahresbeginn {0} GB hinzu. Start leer, keine Löschung. Wie viel kosten alle {1} Jahre zusammen bei {2} € je GB und Jahr?',
         'Die bezahlten Jahresbestände steigen in gleichen Schritten. {0} × {1} × ({1} + 1) ÷ 2 × {2}','10/3/2 4/4/5 8/5/3 20/2/1.5',lambda a,b,c:a*b*(b+1)/2*c,3)
    case('A05','%','Von {0} Tickets wurden {1} sofort gelöst. Wie hoch ist die Erstlösungsquote?',
         '{1} ÷ {0} × 100','80/60 120/90 200/170 50/31',lambda a,b:b/a*100,1)
    case('A05','Minuten','Maximale Reaktionszeit: {0} h. Seit Eingang sind {1} Minuten vergangen. Wie viele Minuten bleiben bei durchgehender Servicezeit?',
         '{0} × 60 − {1}','2/45 4/90 1/38 3/125',lambda a,b:a*60-b,1)
    case('A06','Sekunden','Wie lange dauert der Transfer von {0} MB bei konstant {1} Mbit/s ohne Overhead? Dezimale Einheiten.',
         'MB erst in Mbit umrechnen. {0} × 8 ÷ {1}','750/100 600/40 1500/200 40/10',lambda a,b:a*8/b)
    case('A06','Mbit/s','{0} MB sollen in {1} Sekunden übertragen werden. Welche Netto-Datenrate ist nötig? Dezimale Einheiten.',
         '{0} × 8 ÷ {1}','100/20 250/10 600/60 1200/30',lambda a,b:a*8/b)
    case('A07','Adressen','Ein IPv4-Subnetz hat /{0}. Wie viele Hostadressen bleiben nach Abzug der Netz- und Broadcast-Adresse?',
         'Zwei Adressen abziehen. 2 hoch (32 − {0}) − 2','24 25 26 28',lambda a:2**(32-int(a))-2)
    case('A07','Subnetze','Ein IPv4-Netz /{0} wird lückenlos in Netze /{1} aufgeteilt. Wie viele gleich große Netze entstehen?',
         'Jedes weitere Bit verdoppelt die Zahl. 2 hoch ({1} − {0})','24/26 24/27 22/24 16/20',lambda a,b:2**int(b-a))
    case('A08','MiB','Ein Download ist {0} GiB groß. Wie viele MiB sind das?',
         '1 GiB = 1024 MiB. {0} × 1024','1.5 3 0.5 8',lambda a:a*1024,1)
    case('A10','GB','Ein Vollbackup mit {0} GB plus {1} inkrementelle Sicherungen mit je {2} GB liegen vor. Wie viel Speicher belegen alle zusammen ohne Kompression?',
         '{0} + {1} × {2}','120/4/5 500/6/15 210/3/4 800/5/20',lambda a,b,c:a+b*c,1)
    case('A12','Durchläufe','Eine Schleife beginnt bei {0}. Solange i kleiner als {1} ist, wird i um {2} erhöht. Wie oft läuft der Schleifenkörper?',
         'Die obere Grenze zählt nicht mit. ({1} − {0}) ÷ {2}','0/10/2 1/13/3 5/20/5 2/18/2',lambda a,b,c:(b-a)/c)
    case('A12','Punkte','Pseudocode. s startet bei {0}. Wiederhole {1} Mal die Anweisung s = s + {2}. Was steht am Ende in s?',
         '{0} + {1} × {2}','0/4/3 1/6/2 7/3/4 10/8/5',lambda a,b,c:a+b*c,1)
    case('B02','Minuten','Ein Vorgang wartet {0} Minuten, wird {1} Minuten bearbeitet und wartet weitere {2} Minuten. Wie lang ist die Durchlaufzeit?',
         '{0} + {1} + {2}','12/8/20 10/25/5 30/15/45 7/10/12',lambda a,b,c:a+b+c,1)
    case('B02','Stunden','Durch automatischen Import entfallen je Vorgang {0} Minuten. Wie viele Stunden spart das bei {1} Vorgängen?',
         '{0} × {1} ÷ 60','3/240 2/450 6/200 5/120',lambda a,b:a*b/60)
    case('B05','%','Bei {0} geprüften Datensätzen sind {1} fehlerhaft. Wie hoch ist die Fehlerquote?',
         '{1} ÷ {0} × 100','250/5 100/7 400/14 800/12',lambda a,b:b/a*100,1)
    case('B07','Zeilen','Von {0} Bestellungen enthalten {1} im Feld rabatt NULL. Was liefert COUNT(rabatt) ohne Filter?',
         'NULL wird übersprungen. {0} − {1}','80/5 42/7 103/3 25/4',lambda a,b:a-b,1)
    case('B10','Minuten','Drei Fälle dauern {0}, {1} und {2} Minuten. Berechne das arithmetische Mittel.',
         '({0} + {1} + {2}) ÷ 3','8/11/14 30/18/12 22/15/17 8/6/4',lambda a,b,c:(a+b+c)/3,1)
    case('B10','Tage','Die Lieferzeiten betragen {0}, {1}, {2}, {3} und {4} Tage. Bestimme den Median.',
         'Sortiere die Werte und nimm den dritten Wert. Median','2/10/3/5/1 8/1/2/10/7 3/1/6/11/4 12/5/8/4/9',lambda *r:sorted(r)[2],1)
    case('B11','€','Ein Marktplatz berechnet {0} % Provision auf {1} € vermittelten Umsatz. Wie hoch ist die Provision?',
         '{1} × {0} ÷ 100','5/1600 4/7500 3/2500 8/4300',lambda a,b:a*b/100,1)
    case('B13','%','Der Gesamtmarkt umfasst {0} Geräte. Wir verkaufen {1} davon. Wie hoch ist der Marktanteil?',
         '{1} ÷ {0} × 100','4000/200 2000/450 50000/7500 8000/800',lambda a,b:b/a*100,1)
    case('B14','%','{0} von {1} Shopbesuchern bestellen. Wie hoch ist die Conversion Rate?',
         '{0} ÷ {1} × 100','32/800 15/500 40/2000 9/400',lambda a,b:a/b*100)
    case('B15','kWh','Ein PC benötigt konstant {0} Watt und läuft an {1} Tagen jeweils {2} Stunden. Wie viel Energie verbraucht er?',
         '{0} × {1} × {2} ÷ 1000','80/200/8 150/220/6 50/240/8 100/180/5',lambda a,b,c:a*b*c/1000)
    case('B15','€','Ein Server verbraucht pro Monat {0} kWh. Was kostet das bei {1} Cent je kWh ohne Grundpreis?',
         '{0} × {1} ÷ 100','80/35 175/30 90/32 240/28',lambda a,b:a*b/100)
    case('C02','€','Listenpreis {0} €, Rabatt {1} %. Wie hoch ist der Zieleinkaufspreis?',
         '{0} × (100 − {1}) ÷ 100','800/15 640/10 900/5 1250/12',lambda a,b:a*(100-b)/100,1)
    case('C02','€','Der Lieferant gewährt {0} % Skonto auf {1} €. Wie hoch ist der Abzug?',
         '{1} × {0} ÷ 100','2/450 3/670 2/1500 3/1250',lambda a,b:a*b/100,1)
    case('C02','€','Netto-Liste {0} €, Rabatt 10 %, anschließend 2 % Skonto, dazu {1} € Fracht ohne Abzug. Berechne den Bezugspreis.',
         '{0} × 0,90 × 0,98 + {1}','1000/40 2000/50 500/20 750/10',lambda a,b:a*D('.882')+b,3)
    case('C02','Punkte','Eine Nutzwertanalyse gewichtet Preis mit 60 % und Qualität mit 40 %. Ein Anbieter hat {0} Preis- und {1} Qualitätspunkte. Berechne das gewichtete Ergebnis.',
         '{0} × 0,6 + {1} × 0,4','8/6 5/9 7/10 9/4',lambda a,b:(a*6+b*4)/10)
    case('C03','Stück','Tagesverbrauch {0} Stück, Lieferzeit {1} Tage, Reserve {2} Stück. Berechne den Meldebestand.',
         '{0} × {1} + {2}','10/5/20 18/3/15 12/7/30 40/2/12',lambda a,b,c:a*b+c)
    case('C03','Stück','Anfangsbestand {0}, Endbestand {1} Stück. Berechne den einfachen durchschnittlichen Bestand aus beiden Werten.',
         '({0} + {1}) ÷ 2','200/300 480/220 50/130 180/260',lambda a,b:(a+b)/2,1)
    case('C03','Tage','Bei {0} Lagerumschlägen pro Jahr und einem Rechenjahr von 360 Tagen, wie lang ist die durchschnittliche Lagerdauer?',
         '360 ÷ {0}','4 8 12 24',lambda a:360/a)
    case('C05','€','Vermögen {0} €, Schulden {1} €. Wie viel Eigenkapital bleibt?',
         '{0} − {1}','80000/30000 150000/97000 45000/26000 65000/12500',lambda a,b:a-b,1)
    case('C06','€','Ein Gerät erzielt {0} € Nettoerlös bei {1} € variablen Stückkosten. Wie groß ist der Stückdeckungsbeitrag?',
         '{0} − {1}','80/32 200/120 45/15 120/75',lambda a,b:a-b,1)
    case('C06','Stück','Fixkosten {0} €, Stückdeckungsbeitrag {1} €. Wie viele Stück müssen für die Gewinnschwelle verkauft werden?',
         '{0} ÷ {1}','2500/50 3600/30 12000/80 8400/60',lambda a,b:a/b)
    case('C06','€','Fixkosten {0} €, variable Kosten {1} € pro Stück. Berechne die vollen Stückkosten bei {2} Stück.',
         '{0} ÷ {2} + {1}','1200/10/100 2000/17/250 4500/30/300 7200/11/600',lambda a,b,c:a/c+b)
    case('C07','€','Eine Anlage kostet {0} €. Bei {1} vollen Jahren Nutzung und null Restwert, wie hoch ist die jährliche lineare Abschreibung?',
         '{0} ÷ {1}','6000/3 4500/5 9000/6 3600/4',lambda a,b:a/b,1)
    case('C07','Jahre','Investition {0} €, jährlicher Rückfluss konstant {1} €. Wann amortisiert sich der Einsatz ohne Zinsen?',
         '{0} ÷ {1}','8000/2000 15000/3000 6300/2100 4000/1600',lambda a,b:a/b)
    case('C07','€','Kredit {0} €, Jahreszins {1} %, während des Jahres keine Tilgung. Welche Zinsen fallen für ein volles Jahr an?',
         '{0} × {1} ÷ 100','12000/4 5500/3 20000/5 8000/3.5',lambda a,b:a*b/100,1)
    case('C07','€','Ein Gerät kostet {0} € und pro Jahr weitere {1} €. Wie hoch sind die Gesamtkosten für {2} Jahre ohne Restwert oder Zinsen?',
         '{0} + {1} × {2}','1000/150/4 3000/360/5 900/125/3 1200/80/5',lambda a,b,c:a+b*c,1)
    case('C08','€','{0} Geräte gehen zum Nettopreis von je {1} € an Kunden. Wie hoch ist der Nettoumsatz?',
         '{0} × {1}','8/350 15/90 60/24 20/149',lambda a,b:a*b,1)
    case('C08','€','Was kostet ein Gerät für {0} € netto inklusive angenommener 19 % Umsatzsteuer?',
         '{0} × 1,19','120 500 799 1490',lambda a:a*D('1.19'))
    case('C08','€','Der Bruttopreis beträgt {0} € einschließlich 19 % Steuer. Berechne den Nettopreis.',
         '{0} ÷ 1,19','238 595 952 1428',lambda a:a/D('1.19'))
    case('C09','%','Ein Betrieb erzielt {0} € Gewinn bei {1} € Umsatz. Wie hoch ist die Umsatzrentabilität?',
         '{0} ÷ {1} × 100','4000/50000 3000/20000 7000/50000 6000/75000',lambda a,b:a/b*100)
    case('C10','TB','{0} gleich große Laufwerke zu je {1} TB bilden RAID 5. Wie viel Nutzkapazität bleibt vor Formatierung?',
         'Eine Laufwerkskapazität für Parität. ({0} − 1) × {1}','3/4 5/2 6/8 8/4',lambda a,b:(a-1)*b)
    case('D02','Tage','Vorbereitung: {0} Tage. Anschließend folgen parallel {1} und {2} Tage Arbeit. Danach {3} Tage Abnahme. Berechne die kürzeste Gesamtdauer.',
         '{0} + Maximum aus {1} und {2} + {3}','2/6/4/1 4/3/8/2 1/5/7/3 5/4/2/3',lambda a,b,c,d:a+max(b,c)+d)
    case('D02','Tage','Ein Vorgang darf frühestens am Tag {0}, spätestens am Tag {1} starten. Berechne seinen Gesamtpuffer.',
         '{1} − {0}','3/7 8/8 10/13 2/9',lambda a,b:b-a,1)
    case('D02','€','{0} Personen arbeiten jeweils {1} Stunden für {2} € je Stunde. Was kostet das Projektpersonal?',
         '{0} × {1} × {2}','3/6/55 4/8/40 2/12/60 5/7/45',lambda a,b,c:a*b*c,1)
    case('W03','%','Ein Warenkorb steigt von {0} € auf {1} €. Wie hoch ist die prozentuale Preissteigerung?',
         '({1} − {0}) ÷ {0} × 100','200/210 80/84 250/260 150/159',lambda a,b:(b-a)*100/a)
    case('W05','kg','Für eine Modellrechnung gelten {0} g CO₂ je kWh. Wie viel kg CO₂ spart eine Reduktion um {1} kWh?',
         '{0} × {1} ÷ 1000','300/240 400/150',lambda a,b:a*b/1000)
    # IT security: availability as permitted downtime, and the key space of a numeric PIN.
    case('A09','Stunden','Ein Dienst ist auf {0} % Verfügbarkeit im Jahr ausgelegt. Wie viele Stunden Ausfall sind damit bei 8760 Stunden im Jahr höchstens zulässig?',
         '(100 − {0}) ÷ 100 × 8760','99 99.9',lambda a:(100-a)/100*8760,2)
    case('A09','Kombinationen','Eine PIN hat {0} Stellen, jede Stelle ist eine Ziffer von 0 bis 9. Wie viele verschiedene PINs sind möglich?',
         'Je Stelle 10 Möglichkeiten. 10 hoch {0}','4 6',lambda a:10**int(a),1)
    assert len(tasks) == 210
    return tasks
