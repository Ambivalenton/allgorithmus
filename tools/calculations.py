"""Practice families. Decimal inputs, no network and no evaluation of strings."""
from decimal import Decimal as D, ROUND_HALF_UP
from itertools import product
from random import Random
import re

TAKES = 8


def fmt(x):
    return format(D(x).quantize(D('.01'), rounding=ROUND_HALF_UP), 'f').rstrip('0').rstrip('.')


def grouped(x):
    """1234567.5 → 1.234.567,5. Four digits stay together, as in the rest of the catalog."""
    whole, _, part = fmt(D(x)).partition('.')
    if len(whole) > 4:
        whole = f'{int(whole):,}'.replace(',', '.')
    return whole + (',' + part if part else '')


def euros(text):
    """Amounts read like in a price list: 2.600 € and 52,50 €."""
    text = re.sub(r'(?<![\d.,])(\d)(\d{3})(?=(,\d+)? €)', r'\1.\2', text)
    return re.sub(r'(,\d)(?= €)', r'\g<1>0', text)


def practice():
    """One row per formula and number set: (module, unit, prompt, result, steps, level, variant, first, takes).

    ``values`` are the reviewed sets. ``pools`` lists plausible inputs per position ("a,b/c,d", alternatives
    separated by ";"). Up to TAKES further sets per wording come from there, always the same ones, and only if
    the result is exact and new. The app deals them, so a repeated calculation has to be worked out again.
    """
    tasks = []

    def case(unit_id, unit, prompt, formula, values, pools, compute, level=2, fits=lambda *args: True):
        first = len(tasks)
        prompts = prompt if isinstance(prompt, tuple) else (prompt,)
        used = [tuple(D(n) for n in row.split('/')) for row in values.split()]
        spare = [args for block in pools.split(';') for args in product(*([D(n) for n in part.split(',')] for part in block.split('/')))]
        Random(prompts[0]).shuffle(spare)

        def written(args, i):
            exact = D(compute(*args))
            result = fmt(exact)
            label = prompts[i % len(prompts)].format(*map(grouped, args))
            if exact != D(result):
                label += ' Runde auf zwei Nachkommastellen.'
            steps = formula.format(*map(grouped, args)) + ' = ' + grouped(result) + ' ' + unit
            if '€' in label:
                steps = re.sub(r'(?<![\d.,])(\d)(\d{3})(?![\d.])', r'\1.\2', steps)
            return euros(label), result, euros(steps)

        def usable(args):
            value = D(compute(*args)) if fits(*args) else D(0)
            return value > 0 and value == value.quantize(D('.01')) and args not in used

        sets = [args for args in spare if usable(args)]
        for i, args in enumerate(used):
            takes = [written(a, i) for a in sets[i::2][:TAKES]] if i < 2 else []
            tasks.append((unit_id, unit, *written(args, i), level, i, first, takes))

    case('A01','GiB',('Die Werkstatt steckt {0} Speicherriegel mit jeweils {1} GiB in einen leeren PC. Wie viel RAM steht danach in GiB bereit?',
         'Ein Server erhält {0} identische Module mit je {1} GiB. Welche Gesamtkapazität in GiB muss die Inventarisierung melden?'),
         '{0} × {1}','2/8 4/16 2/32 4/32','2,4,8/4,8,16,32,64',lambda a,b:a*b,1)
    case('A02','Pixel',('Die Grafikabteilung prüft ein Display mit {0} × {1} Pixeln. Wie viele Bildpunkte werden pro vollständigem Bild angesteuert?',
         'Für eine Anzeige plant das Team {0} Pixel pro Zeile und {1} Zeilen. Wie viele Pixel umfasst das Bild?'),
         '{0} × {1}','1920/1080 1280/720 2560/1440 3840/2160','1920/1080,1200;1366/768;1600/900;2560/1080,1440,1600;3440/1440;1280/800,1024;3840/1600',lambda a,b:a*b,1)
    case('A02','MB',('Ein Scanner liefert {0} Millionen Pixel mit jeweils {1} Bit. Wie viele MB belegt das unkomprimierte Bild ohne Metadaten? Rechne mit 1 Million Byte je MB.',
         'Für ein Produktfoto fallen {0} Millionen Bildpunkte mit je {1} Bit an. Ermittle die reine Datenmenge ohne Kompression in MB. Ein MB hat 1 Million Byte.'),
         'Je 8 Bit bilden 1 Byte. {0} × {1} ÷ 8','2/24 5/16 12/24 8/32','2,3,4,6,8,10,12,16,20/8,16,24,32',lambda a,b:a*b/8)
    case('A03','Minuten',('Im Schulungsraum bekommen {2} PCs ein neues Image. Je {1} Geräte können gleichzeitig in {0} Minuten eingerichtet werden. Wie viele Minuten dauert der gesamte Vorgang ohne Pausen?',
         'Der Rollout startet alle {0} Minuten eine Gruppe von {1} PCs. Jede Gruppe braucht genau diese Zeit. Wann sind alle {2} Geräte fertig? Rechne in Minuten ab dem ersten Start.'),
         'Vollständige Gruppen mal Dauer. {2} ÷ {1} × {0}','15/4/20 8/5/40 12/8/24 25/6/36','8,10,12,15,18,20,25,30/3,4,5,6,8,10/12,15,18,20,24,30,36,40,48,60',lambda a,b,c:c/b*a,
         fits=lambda a, b, c: c % b == 0 and c > b)
    case('A04','€','{0} Nutzer zahlen jeweils {1} € pro Monat. Was kostet das Abo für {2} Monate insgesamt?',
         '{0} × {1} × {2}','8/6/12 12/9/6 24/5/3 30/4.5/12','5,8,10,12,15,18,25,40/4,5,6,7.5,9,12,15/3,6,12,24',lambda a,b,c:a*b*c,1)
    case('A04','€',('Ein leeres Archiv wächst zu Beginn jedes Jahres um {0} GB. Es wird nichts gelöscht. Pro GB im Bestand fallen jährlich {2} € an. Was kostet die Speicherung in den ersten {1} Jahren insgesamt?',
         'Die Buchhaltung legt zu jedem Jahresbeginn weitere {0} GB in der anfangs leeren Cloud ab. Alle Dateien bleiben erhalten. Berechne die Summe der Jahresrechnungen für {1} Jahre zu je {2} € pro GB und Jahr.'),
         'Die bezahlten Jahresbestände steigen in gleichen Schritten. {0} × {1} × ({1} + 1) ÷ 2 × {2}','10/3/2 4/4/5 8/5/3 20/2/1.5','5,10,20,30,40,50/3,4,5,6/0.5,1,1.5,2,3',lambda a,b,c:a*b*(b+1)/2*c,3)
    case('A05','%',('Von {0} eingegangenen Anfragen löst die Hotline {1} beim ersten Kontakt. Berechne die Erstlösungsquote in Prozent.',
         'Das Serviceteam schließt {1} von {0} Tickets sofort ab. Welcher prozentuale Anteil erfordert keinen zweiten Kontakt?'),
         '{1} ÷ {0} × 100','80/60 120/90 200/170 50/31','40,50,80,120,150,200,250,300/24,30,36,45,60,75,90,105,120,150,180',lambda a,b:b/a*100,1,
         fits=lambda a, b: a*D(".4") <= b < a)
    case('A05','Minuten','Maximale Reaktionszeit: {0} h. Seit Eingang sind {1} Minuten vergangen. Wie viele Minuten bleiben bei durchgehender Servicezeit?',
         '{0} × 60 − {1}','2/45 4/90 1/38 3/125','2,3,4,6,8/25,35,50,70,85,100,110',lambda a,b:a*60-b,1)
    case('A06','Sekunden','Wie lange dauert der Transfer von {0} MB bei konstant {1} Mbit/s ohne Overhead? Dezimale Einheiten.',
         'MB erst in Mbit umrechnen. {0} × 8 ÷ {1}','750/100 600/40 1500/200 40/10','50,100,150,250,400,500,900,1200,2000/10,16,25,50,80,100,200,250',lambda a,b:a*8/b,
         fits=lambda a, b: 8 <= a*8/b <= 600)
    case('A06','Mbit/s',('Ein Messgerät soll {0} MB in {1} Sekunden an die Bodenstation liefern. Welche Nettodatenrate in Mbit/s muss die Verbindung mindestens erreichen? Rechne dezimal.',
         'Für den Versand einer Datei von {0} MB bleiben {1} Sekunden. Bestimme die nötige Nutzdatenrate in Mbit/s bei dezimalen Einheiten.'),
         '{0} × 8 ÷ {1}','100/20 250/10 600/60 1200/30','50,75,150,300,450,500,900,1500/10,12,15,20,24,30,40,60',lambda a,b:a*8/b,
         fits=lambda a, b: a*8/b <= 1000 and a*8 % b == 0)
    case('A07','Adressen',('Ein Büro erhält ein IPv4-Netz mit /{0}. Wie viele Adressen sind nach Abzug von Netz- und Broadcastadresse für Hosts nutzbar?',
         'Die IT plant IPv4 mit dem Präfix /{0}. Netzadresse und Broadcast bleiben reserviert. Wie viele verschiedene Hostadressen kann sie vergeben?'),
         'Zwei Adressen abziehen. 2 hoch (32 − {0}) − 2','24 25 26 28','22,23,27,29,30',lambda a:2**(32-int(a))-2)
    case('A07','Subnetze',('Die IT teilt ein IPv4-Netz /{0} vollständig in gleich große Netze mit /{1}. Wie viele Teilnetze kann sie vergeben?',
         'Eine Firma möchte ihren gesamten IPv4-Adressblock /{0} in Bereiche mit /{1} aufteilen. Ermittle die Anzahl der möglichen Teilnetze.'),
         'Jedes weitere Bit verdoppelt die Zahl. 2 hoch ({1} − {0})','24/26 24/27 22/24 16/20','16,20,22,24,25,26/22,24,25,26,27,28,29,30',lambda a,b:2**int(b-a),
         fits=lambda a, b: b > a)
    case('A08','MiB',('Das Installationspaket umfasst {0} GiB. Die Downloadanzeige arbeitet in MiB. Welcher Wert entspricht der Paketgröße?',
         'Ein Archiv von {0} GiB soll auf einen Datenträger. Gib den notwendigen Platz in MiB an.'),
         '1 GiB = 1024 MiB. {0} × 1024','1.5 3 0.5 8','0.25,0.75,2,2.5,4,5,6,12,16',lambda a:a*1024,1)
    case('A10','GB','Ein Vollbackup mit {0} GB plus {1} inkrementelle Sicherungen mit je {2} GB liegen vor. Wie viel Speicher belegen alle zusammen ohne Kompression?',
         '{0} + {1} × {2}','120/4/5 500/6/15 210/3/4 800/5/20','80,150,240,300,400,600,900/3,4,5,6,10/3,6,8,12,15,25',lambda a,b,c:a+b*c,1)
    case('A12','Durchläufe',('Ein Zähler i startet bei {0}. Solange i kleiner als {1} ist, erhöht das Programm i um {2}. Wie oft wird die Erhöhung ausgeführt?',
         'Prüfe die Schleife von Hand. Anfangs gilt i = {0}. Vor jedem Durchlauf gilt als Bedingung i < {1}. Im Schleifenkörper steigt i um {2}. Ermittle die Anzahl der Durchläufe.'),
         'Die obere Grenze zählt nicht mit. ({1} − {0}) ÷ {2}','0/10/2 1/13/3 5/20/5 2/18/2','0,1,2,3,4,10/12,15,16,20,21,24,30,40/2,3,4,5,6',lambda a,b,c:(b-a)/c,
         fits=lambda a, b, c: b > a and (b-a) % c == 0)
    case('A12','Punkte',('Der Punktestand s beginnt bei {0}. Für jeden der {1} Treffer führt die App s = s + {2} aus. Welchen Endstand zeigt sie?',
         'Beim Start steht s auf {0}. Der Test führt die Anweisung s = s + {2} genau {1} Mal aus. Welchen Wert muss s danach haben?'),
         '{0} + {1} × {2}','0/4/3 1/6/2 7/3/4 10/8/5','0,2,5,10,20/3,5,6,7,9/2,3,4,6,10',lambda a,b,c:a+b*c,1)
    case('B02','Minuten',('Ein Ticket wartet {0} Minuten, wird {1} Minuten bearbeitet und wartet weitere {2} Minuten bis zur Freigabe. Berechne die gesamte Durchlaufzeit in Minuten.',
         'Ein Antrag bleibt vor der Prüfung {0} Minuten liegen. Die Prüfung dauert {1} Minuten, danach vergehen noch {2} Minuten bis zum Abschluss. Wie viele Minuten liegen zwischen Eingang und Abschluss?'),
         '{0} + {1} + {2}','12/8/20 10/25/5 30/15/45 7/10/12','5,15,20,40,60,90/6,10,12,18,25,30/5,10,15,25,30,50',lambda a,b,c:a+b+c,1)
    case('B02','Stunden','Durch automatischen Import entfallen je Vorgang {0} Minuten. Wie viele Stunden spart das bei {1} Vorgängen?',
         '{0} × {1} ÷ 60','3/240 2/450 6/200 5/120','2,3,4,5,6,8,12/60,90,120,150,180,300,360,600',lambda a,b:a*b/60)
    case('B05','%','Bei {0} geprüften Datensätzen sind {1} fehlerhaft. Wie hoch ist die Fehlerquote?',
         '{1} ÷ {0} × 100','250/5 100/7 400/14 800/12','200,250,400,500,600,800,1000,1200/4,6,8,10,15,18,20,24,30',lambda a,b:b/a*100,1,
         fits=lambda a, b: b <= a*D(".12"))
    case('B07','Zeilen',('In {0} Bestellungen hat die Spalte rabatt genau {1} NULL-Werte. Welchen Wert liefert COUNT(rabatt) für die gesamte Tabelle?',
         'Eine Auswertung zählt mit COUNT(rabatt) ohne Filter. Von {0} Bestellzeilen enthalten {1} im Feld rabatt den Wert NULL. Welches Ergebnis erwartest du?'),
         'NULL wird übersprungen. {0} − {1}','80/5 42/7 103/3 25/4','36,48,60,75,90,120,150,214/2,6,8,9,11,14,17',lambda a,b:a-b,1,
         fits=lambda a, b: b < a/2)
    case('B10','Minuten',('Für drei Supportfälle wurden {0}, {1} und {2} Minuten gemessen. Wie viele Minuten braucht das Team im arithmetischen Mittel?',
         'Drei Installationen benötigen {0}, {1} und {2} Minuten. Mit welcher durchschnittlichen Dauer je Installation soll die Planung rechnen?'),
         '({0} + {1} + {2}) ÷ 3','8/11/14 30/18/12 22/15/17 8/6/4','6,9,12,15,20,25/8,10,14,18,24/7,11,16,21,30',lambda a,b,c:(a+b+c)/3,1)
    case('B10','Tage',('Der Lieferant benötigte zuletzt {0}, {1}, {2}, {3} und {4} Tage. Bestimme den Median der Lieferzeit in Tagen.',
         'Fünf Pakete treffen nach {0}, {1}, {2}, {3} und {4} Tagen ein. Wie viele Tage beträgt der mittlere Wert der sortierten Reihe?'),
         'Sortiere die Werte und nimm den dritten Wert. Median','2/10/3/5/1 8/1/2/10/7 3/1/6/11/4 12/5/8/4/9','2,6,9,14/1,4,12/3,7,15/5,8,20/2,10,13',lambda *r:sorted(r)[2],1)
    case('B11','€',('Ein Händler verkauft über einen Marktplatz Waren für {1} €. Das Portal erhält {0} Prozent. Wie viele Euro Provision fallen an?',
         'Das Portal vermittelt {1} € Umsatz und behält davon {0} % ein. Berechne seine Vergütung in Euro.'),
         '{1} × {0} ÷ 100','5/1600 4/7500 3/2500 8/4300','4,5,6,7,8,10,12,15/900,1200,1800,2400,3600,5000,6500',lambda a,b:a*b/100,1)
    case('B13','%',('Der Handel setzt insgesamt {0} Geräte ab. Davon stammen {1} aus deinem Unternehmen. Berechne den mengenmäßigen Marktanteil in Prozent.',
         'Von den {0} im Gesamtmarkt verkauften Geräten liefert die eigene Firma {1}. Welcher Prozentsatz des Absatzes entfällt auf sie?'),
         '{1} ÷ {0} × 100','4000/200 2000/450 50000/7500 8000/800','2500,5000,8000,12000,20000,40000/300,400,500,600,1000,1500,1800,2400',lambda a,b:b/a*100,1,
         fits=lambda a, b: a*D(".02") <= b <= a*D(".4"))
    case('B14','%',('Im Shop bestellen {0} von {1} Besuchern. Wie hoch ist die Conversion Rate in Prozent?',
         'Die Kampagne erreicht {1} Shopbesucher. Davon kaufen {0} ein. Berechne den prozentualen Anteil der Käufer.'),
         '{0} ÷ {1} × 100','32/800 15/500 40/2000 9/400','12,18,24,27,36,45,60,75/300,400,600,900,1200,1500,2500,3000',lambda a,b:a/b*100,
         fits=lambda a, b: a <= b*D(".08"))
    case('B15','kWh','Ein PC benötigt konstant {0} Watt und läuft an {1} Tagen jeweils {2} Stunden. Wie viel Energie verbraucht er?',
         '{0} × {1} × {2} ÷ 1000','80/200/8 150/220/6 50/240/8 100/180/5','40,60,75,90,120,200,250/180,200,210,220,240/4,5,6,8,10',lambda a,b,c:a*b*c/1000)
    case('B15','€',('Der Server benötigt monatlich {0} kWh. Welchen Betrag in Euro zahlst du bei {1} Cent je kWh ohne Grundpreis?',
         'Für den Server meldet der Zähler {0} kWh im Monat. Der Arbeitspreis beträgt {1} Cent je kWh. Ermittle die monatlichen Verbrauchskosten in Euro ohne Grundpreis.'),
         '{0} × {1} ÷ 100','80/35 175/30 90/32 240/28','60,100,120,150,180,200,250,300/25,28,30,32,35,40',lambda a,b:a*b/100)
    case('C02','€',('Ein Monitor kostet laut Liste {0} €. Der Lieferant gewährt {1} % Rabatt. Welcher Zieleinkaufspreis bleibt?',
         'Der Einkauf handelt {1} % Rabatt auf den Listenpreis von {0} € aus. Mit welchem Preis vor Skonto rechnet er jetzt?'),
         '{0} × (100 − {1}) ÷ 100','800/15 640/10 900/5 1250/12','320,450,560,750,980,1200,1600,2400/5,8,10,12,15,20,25',lambda a,b:a*(100-b)/100,1)
    case('C02','€','Der Lieferant gewährt {0} % Skonto auf {1} €. Wie hoch ist der Abzug?',
         '{1} × {0} ÷ 100','2/450 3/670 2/1500 3/1250','2,3/240,380,560,800,950,1800,2350,3200,4600',lambda a,b:a*b/100,1)
    case('C02','€',('Der Händler gewährt auf {0} € netto zunächst 10 % Rabatt und anschließend 2 % Skonto. Die Fracht von {1} € bleibt ungekürzt. Berechne den Bezugspreis.',
         'Die Beschaffung prüft eine Lieferung zum Nettolistenpreis von {0} €. Ziehe nacheinander 10 % Rabatt und 2 % Skonto ab. Hinzu kommen {1} € Fracht ohne Abzüge. Was kostet der Bezug insgesamt?'),
         '{0} × 0,90 × 0,98 + {1}','1000/40 2000/50 500/20 750/10','600,800,1200,1500,2500,3000/15,25,30,45,60',lambda a,b:a*D('.882')+b,3)
    case('C02','Punkte',('Der Preis zählt 60 %, die Qualität 40 %. Ein Anbieter erhält {0} Punkte für den Preis und {1} für die Qualität. Welche gewichtete Gesamtpunktzahl erzielt er?',
         'Beim Lieferantenvergleich erzielt der Betrieb {1} Qualitätspunkte und {0} Preispunkte. Berechne den Nutzwert bei 40 % für Qualität und 60 % für Preis.'),
         '{0} × 0,6 + {1} × 0,4','8/6 5/9 7/10 9/4','3,4,5,6,7,8,9,10/2,3,4,5,6,7,8,9',lambda a,b:(a*6+b*4)/10)
    case('C03','Stück','Tagesverbrauch {0} Stück, Lieferzeit {1} Tage, Reserve {2} Stück. Berechne den Meldebestand.',
         '{0} × {1} + {2}','10/5/20 18/3/15 12/7/30 40/2/12','6,8,14,15,20,25,30/3,4,5,6,8,10/10,25,40,50,60',lambda a,b,c:a*b+c)
    case('C03','Stück',('Zu Beginn liegen {0} Stück im Lager, am Ende {1}. Ermittle den einfachen Durchschnittsbestand aus beiden Stichtagen.',
         'Die Inventur zeigt anfangs {0} und zum Schluss {1} Geräte. Mit welchem durchschnittlichen Bestand rechnet der Einkauf, wenn nur diese beiden Werte vorliegen?'),
         '({0} + {1}) ÷ 2','200/300 480/220 50/130 180/260','120,160,240,340,400,560/80,140,200,280,360',lambda a,b:(a+b)/2,1,
         fits=lambda a, b: a != b)
    case('C03','Tage',('Ein Artikel schlägt sich {0} Mal im Jahr um. Wie viele Tage liegt er durchschnittlich auf Lager? Nutze das kaufmännische Jahr mit 360 Tagen.',
         'In 360 Tagen erneuert sich der Bestand {0} Mal. Berechne die mittlere Lagerdauer in Tagen.'),
         '360 ÷ {0}','4 8 12 24','2,3,5,6,9,10,15,18,20',lambda a:360/a)
    case('C05','€','Vermögen {0} €, Schulden {1} €. Wie viel Eigenkapital bleibt?',
         '{0} − {1}','80000/30000 150000/97000 45000/26000 65000/12500','60000,90000,120000,180000,240000/18000,24000,35000,48000,52500',lambda a,b:a-b,1,
         fits=lambda a, b: b < a)
    case('C06','€',('Ein Gerät bringt netto {0} € ein und verursacht {1} € variable Kosten. Welcher Betrag bleibt pro Gerät zur Deckung der Fixkosten?',
         'Der Vertrieb erzielt {0} € je Einheit. Bei variablen Stückkosten von {1} € sollst du den Stückdeckungsbeitrag in Euro ermitteln.'),
         '{0} − {1}','80/32 200/120 45/15 120/75','60,75,90,110,150,240/22,28,36,42,55',lambda a,b:a-b,1,
         fits=lambda a, b: a*D(".25") <= b <= a*D(".8"))
    case('C06','Stück','Fixkosten {0} €, Stückdeckungsbeitrag {1} €. Wie viele Stück müssen für die Gewinnschwelle verkauft werden?',
         '{0} ÷ {1}','2500/50 3600/30 12000/80 8400/60','1800,2400,4500,6000,7200,9000,15000/20,25,30,40,45,60,75',lambda a,b:a/b,
         fits=lambda a, b: a % b == 0)
    case('C06','€',('Bei {2} gefertigten Einheiten fallen insgesamt {0} € Fixkosten und {1} € variable Kosten je Stück an. Was kostet ein Stück einschließlich Fixkostenanteil?',
         'Eine Serie umfasst {2} Geräte. Auf sie entfallen {0} € feste Kosten und je Gerät {1} € variable Kosten. Berechne die vollen Stückkosten.'),
         '{0} ÷ {2} + {1}','1200/10/100 2000/17/250 4500/30/300 7200/11/600','1500,1800,2400,3000,6000,9000/8,12,14,22,35/50,120,150,200,400,500',lambda a,b,c:a/c+b,
         fits=lambda a, b, c: 3 <= a/c <= 60)
    case('C07','€',('Die Firma kauft eine Anlage für {0} €. Sie schreibt sie über {1} volle Jahre linear auf null ab. Wie hoch ist der Jahresbetrag?',
         'Für eine Maschine im Wert von {0} € sind {1} volle Nutzungsjahre und kein Restwert geplant. Welcher Betrag ist jährlich linear abzuschreiben?'),
         '{0} ÷ {1}','6000/3 4500/5 9000/6 3600/4','1800,2400,4800,7500,10800,12000,18000/3,4,5,6,8',lambda a,b:a/b,1)
    case('C07','Jahre',('Eine Anschaffung von {0} € führt jedes Jahr zu {1} € Rückfluss. Nach wie vielen Jahren ist der Betrag ohne Zinsen wieder eingespielt?',
         'Die IT investiert {0} €. Bei gleichbleibenden Rückflüssen von {1} € im Jahr sollst du die statische Amortisationsdauer in Jahren berechnen.'),
         '{0} ÷ {1}','8000/2000 15000/3000 6300/2100 4000/1600','5000,6000,9000,12000,14000,18000/1500,2000,2500,3000,4000',lambda a,b:a/b,
         fits=lambda a, b: 2 <= a/b <= 7)
    case('C07','€',('Die Firma nimmt {0} € zu {1} % Jahreszins auf. Im ersten Jahr tilgt sie nichts. Berechne den Zinsbetrag für dieses volle Jahr.',
         'Für ein ganzes Jahr stehen unverändert {0} € Darlehensschuld aus. Welche Zinsen in Euro fallen bei {1} % pro Jahr an?'),
         '{0} × {1} ÷ 100','12000/4 5500/3 20000/5 8000/3.5','3000,6000,9000,15000,24000,36000/2,2.5,4,4.5,6',lambda a,b:a*b/100,1)
    case('C07','€',('Ein Gerät kostet {0} € in der Anschaffung und {1} € jährlich im Betrieb. Berechne die Gesamtkosten für {2} Jahre ohne Restwert und Zinsen.',
         'Zum Kaufpreis von {0} € kommen in jedem der {2} Nutzungsjahre {1} € hinzu. Wie hoch sind die Gesamtkosten, wenn Zinsen und Restwert entfallen?'),
         '{0} + {1} × {2}','1000/150/4 3000/360/5 900/125/3 1200/80/5','450,800,1500,2400,3600/60,90,140,200,250/3,4,5,6',lambda a,b,c:a+b*c,1)
    case('C08','€',('Der Vertrieb verkauft {0} Geräte zu je {1} € netto. Welchen Nettoumsatz erzielt er?',
         'Eine Filiale setzt {0} Einheiten für jeweils {1} € ohne Umsatzsteuer ab. Berechne den Nettoerlös der Lieferung.'),
         '{0} × {1}','8/350 15/90 60/24 20/149','6,12,18,25,40,75/35,49,120,180,260',lambda a,b:a*b,1)
    case('C08','€',('Der Nettopreis beträgt {0} €. Wie viel muss der Kunde einschließlich 19 % Umsatzsteuer bezahlen?',
         'Ein Angebot nennt {0} € vor Steuer. Ermittle den Endbetrag in Euro mit einem angenommenen Steuersatz von 19 %.'),
         '{0} × 1,19','120 500 799 1490','80,150,240,350,620,900,1250,2400',lambda a:a*D('1.19'))
    case('C08','€',('Eine Rechnung über {0} € enthält 19 % Umsatzsteuer. Wie hoch ist der Nettobetrag?',
         'Der Shop zeigt {0} € inklusive 19 % Umsatzsteuer an. Welchen Betrag ohne Steuer verwendet der Einkauf für den Vergleich?'),
         '{0} ÷ 1,19','238 595 952 1428','119,178.5,357,476,714,1190,1785,2975',lambda a:a/D('1.19'))
    case('C09','%','Ein Betrieb erzielt {0} € Gewinn bei {1} € Umsatz. Wie hoch ist die Umsatzrentabilität?',
         '{0} ÷ {1} × 100','4000/50000 3000/20000 7000/50000 6000/75000','2400,4500,6000,9000,12000,15000/40000,60000,80000,100000,120000',lambda a,b:a/b*100,
         fits=lambda a, b: a <= b*D(".2"))
    case('C10','TB',('Das NAS nutzt {0} Laufwerke mit je {1} TB als RAID 5. Berechne die Nutzkapazität vor der Formatierung.',
         'Die IT plant RAID 5 mit {0} gleich großen Platten à {1} TB. Wie viele TB stehen vor dem Anlegen des Dateisystems für Nutzdaten bereit?'),
         'Eine Laufwerkskapazität für Parität. ({0} − 1) × {1}','3/4 5/2 6/8 8/4','3,4,5,6,7,8/1,2,3,4,6,8,10',lambda a,b:(a-1)*b)
    case('D02','Tage','Vorbereitung: {0} Tage. Anschließend folgen parallel {1} und {2} Tage Arbeit. Danach {3} Tage Abnahme. Berechne die kürzeste Gesamtdauer.',
         '{0} + Maximum aus {1} und {2} + {3}','2/6/4/1 4/3/8/2 1/5/7/3 5/4/2/3','1,2,3,5/4,6,9,10/3,5,7,12/1,2,4',lambda a,b,c,d:a+max(b,c)+d,
         fits=lambda a, b, c, d: b != c)
    case('D02','Tage',('Der Einbau kann frühestens am Tag {0} beginnen und muss spätestens am Tag {1} starten. Wie viele Tage Gesamtpuffer hat der Vorgang?',
         'Für einen Vorgang gelten FAZ = {0} und SAZ = {1}, jeweils in Tagen. Um wie viele Tage darf sich der Start verschieben, ohne das Projektende zu verschieben?'),
         '{1} − {0}','3/7 8/8 10/13 2/9','0,4,5,6,11,12/5,8,10,14,15,18',lambda a,b:b-a,1,
         fits=lambda a, b: b > a)
    case('D02','€',('Für einen Rollout arbeiten {0} Fachkräfte jeweils {1} Stunden zu {2} € je Stunde. Welche Personalkosten entstehen?',
         'Das Projekt setzt {0} Personen zu je {1} Stunden ein. Jede Stunde wird mit {2} € kalkuliert. Welchen Gesamtbetrag planst du dafür ein?'),
         '{0} × {1} × {2}','3/6/55 4/8/40 2/12/60 5/7/45','2,3,4,6/5,9,10,15,20/38,42,50,65,75',lambda a,b,c:a*b*c,1)
    case('W03','%',('Derselbe Warenkorb kostet jetzt {1} € statt {0} €. Um wie viel Prozent ist der Preis gestiegen?',
         'Beim ersten Einkauf kostet ein Warenkorb {0} €, beim nächsten {1} €. Ermittle die prozentuale Erhöhung gegenüber dem ersten Preis.'),
         '({1} − {0}) ÷ {0} × 100','200/210 80/84 250/260 150/159','50,120,160,200,240,300,400/53,54,126,129,168,206,210,252,312,309,420,428',lambda a,b:(b-a)*100/a,
         fits=lambda a, b: 1 <= (b-a)*100/a <= 8)
    case('W05','kg',('Das Büro spart {1} kWh ein. Wie viele Kilogramm CO₂ vermeidet es bei angenommenen {0} g CO₂ je kWh?',
         'Für jede eingesparte kWh rechnet die IT mit {0} g weniger CO₂. Welche Einsparung in kg ergibt sich für {1} kWh?'),
         '{0} × {1} ÷ 1000','300/240 400/150','250,300,350,400,450/80,120,200,360,500,1000',lambda a,b:a*b/1000)
    # IT security: availability as permitted downtime, and the key space of a numeric PIN.
    case('A09','Stunden',('Der Vertrag fordert {0} % Verfügbarkeit in einem Jahr mit 8760 Stunden. Wie viele Stunden darf der Dienst höchstens ausfallen?',
         'Ein Portal muss in einem Betrachtungszeitraum von 8760 Stunden zu {0} % erreichbar sein. Berechne das zulässige Zeitfenster für Ausfälle in Stunden.'),
         '(100 − {0}) ÷ 100 × 8760','99 99.9','98,99.5,99.8,99.95',lambda a:(100-a)/100*8760,2)
    case('A09','Kombinationen',('Eine PIN besteht aus {0} Ziffern von 0 bis 9. Wiederholungen und eine führende Null sind zulässig. Wie viele verschiedene PINs gibt es?',
         'Ein Testgerät akzeptiert genau {0} Stellen. An jeder Stelle darf unabhängig eine Ziffer von 0 bis 9 stehen, auch an erster Stelle die Null. Wie viele PINs kann das Gerät unterscheiden?'),
         'Je Stelle 10 Möglichkeiten. 10 hoch {0}','4 6','3,5,8',lambda a:10**int(a),1)
    # Further calculations that the written examinations ask for.
    case('C08','€',('Der Bezugspreis eines Routers beträgt {0} €. Die Handlungskosten liegen bei {1} %, der Gewinnzuschlag bei {2} %. Berechne den Barverkaufspreis.',
         'Ein Händler kalkuliert vorwärts: Bezugspreis {0} €, Handlungskostenzuschlag {1} %, Gewinnzuschlag {2} %. Zu welchem Barverkaufspreis kommt er?'),
         'Der Gewinn kommt auf die Selbstkosten. {0} × (100 + {1}) ÷ 100 × (100 + {2}) ÷ 100',
         '200/20/10 500/30/20','100,150,250,300,400,600,800,1000/15,20,25,30,40,50/5,10,12,15,20,25',
         lambda a,b,c:a*(100+b)/100*(100+c)/100,3)
    case('C08','€',('Der Barverkaufspreis beträgt {0} €. Der Kunde soll {1} % Skonto abziehen können. Wie hoch muss der Zielverkaufspreis sein?',
         'Ein Shop will nach {1} % Kundenskonto noch {0} € erhalten. Welchen Zielverkaufspreis setzt er an?'),
         'Der Barverkaufspreis ist der verminderte Grundwert. {0} ÷ (100 − {1}) × 100',
         '294/2 485/3','98,196,392,490,588,784,980,97,194,291,388,582,776,970/2,3',
         lambda a,b:a/(100-b)*100,3,fits=lambda a,b:a%(100-b)==0)
    case('C02','%',('Eine Rechnung bietet {0} % Skonto bei Zahlung in {1} Tagen, sonst sind {2} Tage Ziel. Welchem Jahreszins entspricht das Skonto ungefähr? Rechne mit Skontosatz × 360 ÷ gewonnene Tage.',
         'Zahlungsbedingung: {1} Tage {0} % Skonto, {2} Tage netto. Überschlage den Jahreszinssatz, den ein Verzicht auf Skonto kostet: Skontosatz × 360 ÷ (Ziel − Skontofrist).'),
         'Das Skonto bezahlt nur die Tage zwischen Skontofrist und Ziel. {0} × 360 ÷ ({2} − {1})',
         '2/10/30 3/10/40','1,1.5,2,2.5,3/5,7,8,10,12,14/20,30,40,45,50,60',lambda a,b,c:a*360/(c-b),3,fits=lambda a,b,c:c-b>=10)
    case('C03','Stück',('Der Jahresbedarf beträgt {0} Stück, eine Bestellung kostet {1} €, die Lagerung eines Stücks {2} € im Jahr. Berechne die optimale Bestellmenge: √(2 × Bedarf × Bestellkosten ÷ Lagerkosten je Stück).',
         'Ein Lager braucht {0} Stück im Jahr. Bestellkosten: {1} € je Bestellung. Lagerkosten: {2} € je Stück und Jahr. Welche Bestellmenge ist nach √(2 × Bedarf × Bestellkosten ÷ Lagerkosten je Stück) am günstigsten?'),
         'Bei dieser Menge sind Bestell- und Lagerkosten zusammen am kleinsten. Wurzel aus (2 × {0} × {1} ÷ {2})',
         '1000/20/4 1800/25/4','400,500,600,800,900,1200,1600,2000,2400,2500,3600,4000,5000/10,15,18,20,25,30,32,36,40,45,50/1,2,3,4,5,8,10',
         lambda a,b,c:(2*a*b/c).sqrt(),3,fits=lambda a,b,c:(2*a*b/c).sqrt()%5==0)
    case('C03','€',('Im Lager liegen durchschnittlich Waren für {0} €. Der Marktzins beträgt {1} %, die Ware liegt im Schnitt {2} Tage. Wie hoch sind die Lagerzinsen? Rechne mit 360 Tagen.',
         'In den Regalen steckt Kapital von {0} €, gebunden für {2} Tage. Der kalkulatorische Zinssatz liegt bei {1} %. Berechne die Zinskosten der Lagerung bei 360 Tagen im Jahr.'),
         'Kapital × Zinssatz × Tage ÷ (100 × 360). {0} × {1} × {2} ÷ 36.000',
         '20000/6/45 50000/4/30','10000,12000,18000,24000,36000,40000,60000/3,4,5,6,8,9/20,30,36,45,60,90',lambda a,b,c:a*b*c/36000,3)
    case('C06','€',('Ein Techniker kostet den Betrieb {0} € im Jahr und arbeitet {1} Stunden für Kunden. Dazu kommen {2} % Gewinn. Welchen Stundensatz stellt der Betrieb netto in Rechnung?',
         'Jahreskosten einer Fachkraft: {0} €. Verrechenbar sind {1} Stunden. Kalkuliere den Nettostundensatz mit {2} % Gewinnzuschlag.'),
         'Erst die Kosten je Stunde, dann der Gewinn. {0} ÷ {1} × (100 + {2}) ÷ 100',
         '72000/1200/10 60000/1500/20','56000,63000,64000,70000,78000,80000,90000,96000/1000,1200,1250,1400,1500,1600/10,15,20,25',
         lambda a,b,c:a/b*(100+c)/100,3)
    case('C09','%',('Ein Betrieb hat {1} € Eigenkapital und erzielt {0} € Gewinn. Wie hoch ist die Eigenkapitalrentabilität?',
         'Die Eigentümer haben {1} € im Unternehmen. Der Jahresgewinn beträgt {0} €. Mit wie viel Prozent verzinst sich ihr Kapital?'),
         '{0} ÷ {1} × 100','18000/150000 9000/120000','6000,8000,12000,15000,20000,24000,30000/80000,100000,160000,200000,250000,300000',
         lambda a,b:a/b*100,2,fits=lambda a,b:a<=b*D('.25'))
    case('C09','%',('Kasse und Bankguthaben betragen zusammen {0} €, die kurzfristigen Schulden {1} €. Berechne die Liquidität 1. Grades.',
         'Ein Betrieb kann sofort über {0} € verfügen. Bald fällig sind Verbindlichkeiten von {1} €. Wie hoch ist die Barliquidität?'),
         'Flüssige Mittel ÷ kurzfristige Verbindlichkeiten × 100. {0} ÷ {1} × 100',
         '12000/40000 15000/60000','8000,9000,10000,14000,18000,21000,24000/30000,32000,50000,70000,80000',lambda a,b:a/b*100,2)
    case('C09','€',('Der Jahresüberschuss beträgt {0} €. Die Abschreibungen lagen bei {1} €, die langfristigen Rückstellungen sind um {2} € gestiegen. Berechne den Cashflow nach der einfachen Formel.',
         'Gewinn {0} €, Abschreibungen {1} €, Zuführung zu langfristigen Rückstellungen {2} €: Wie viel Geld blieb aus dem laufenden Geschäft?'),
         'Aufwand ohne Auszahlung wird wieder addiert. {0} + {1} + {2}',
         '30000/12000/3000 45000/8000/2000','20000,25000,38000,52000,64000/6000,9000,14000,17500/1500,2500,4000,5000',lambda a,b,c:a+b+c,3)
    case('C07','%',('Eine Automatisierung kostet {0} € und bringt danach insgesamt {1} € ein. Wie hoch ist der Return on Investment (ROI)?',
         'Investition {0} €, gesamter Rückfluss {1} €. Berechne den ROI, also den Gewinn im Verhältnis zur Investition.'),
         'Erst den Gewinn ermitteln, dann durch den Einsatz teilen. ({1} − {0}) ÷ {0} × 100',
         '8000/10000 5000/7000','4000,6000,10000,12000,15000,20000/5000,6000,7500,9000,12500,13800,18000,23000,26000',
         lambda a,b:(b-a)/a*100,3,fits=lambda a,b:a*D('1.05')<=b<=a*D('1.8'))
    case('C07','€',('Ein Betrieb leiht sich {0} € für {2} Tage zu {1} % Jahreszins. Wie viele Zinsen fallen an? Rechne mit 360 Tagen im Jahr.',
         'Für {2} Tage wird das Konto mit {0} € überzogen. Der Zinssatz beträgt {1} % im Jahr. Berechne die Zinsen nach der kaufmännischen Methode mit 360 Tagen.'),
         'Kapital × Zinssatz × Tage ÷ (100 × 360). {0} × {1} × {2} ÷ 36.000',
         '6000/9/40 9000/8/60','2400,3000,4500,5000,7200,8000,12000/6,8,9,10,12/15,20,30,45,75,90',lambda a,b,c:a*b*c/36000,2)
    case('C07','€',('Eine Maschine kostet {0} € und bringt nach {1} Jahren noch {2} € ein. Wie viel wird jedes Jahr linear abgeschrieben?',
         'Anschaffung {0} €, Restwert {2} €, Nutzung {1} Jahre: Berechne die jährliche lineare Abschreibung.'),
         'Nur der Wertverlust wird verteilt. ({0} − {2}) ÷ {1}',
         '9000/4/1000 15000/6/3000','6000,8000,10000,12500,16000,20000/3,4,5,6,8/500,800,1000,2000,4000',lambda a,b,c:(a-c)/b,3,fits=lambda a,b,c:c<=a*D('.3'))
    case('C01','€',('Für {0} Notebooks fallen Einkaufskosten von je {1} € und einmalig {2} € für die Einrichtung an. Wie viel kostet ein Notebook am Ende?',
         'Eine Bestellung umfasst {0} Notebooks zu je {1} €. Dazu kommt eine Pauschale von {2} €. Verteile sie gleichmäßig und berechne die Kosten je Gerät.'),
         'Die Pauschale verteilt sich auf alle Geräte. {1} + {2} ÷ {0}',
         '20/650/400 12/800/600','8,10,15,16,25,30,40/480,560,720,890,950/240,300,360,480,720,800',lambda a,b,c:b+c/a,2)
    case('D01','€',('Das Projektbudget beträgt {0} €. Nach der Hälfte der Zeit sind {1} % ausgegeben. Wie viel Geld ist noch übrig?',
         'Von {0} € Budget sind {1} % verbraucht. Welcher Betrag steht dem Projekt noch zur Verfügung?'),
         '{0} × (100 − {1}) ÷ 100','25000/60 40000/35','12000,18000,24000,32000,48000,60000/30,40,45,55,65,70,75',lambda a,b:a*(100-b)/100,1)
    case('D03','Sprints',('Im Backlog stehen {0} Story Points. Das Team schafft {1} Punkte je Sprint. Wie viele Sprints braucht es voraussichtlich?',
         'Ein Scrum-Team liefert im Schnitt {1} Story Points je Sprint. Offen sind noch {0}. Nach wie vielen Sprints ist der Backlog abgearbeitet?'),
         '{0} ÷ {1}','120/20 90/15','72,84,96,108,126,140,150,168,180,200,240/12,14,18,20,24,25,30',lambda a,b:a/b,2,fits=lambda a,b:a%b==0 and a/b<=12)
    case('A09','%',('Ein Server lief {0} Stunden fehlerfrei und fiel danach {1} Stunden aus. Wie hoch war seine Verfügbarkeit?',
         'Mittlere Betriebszeit bis zum Ausfall (MTBF): {0} h. Mittlere Reparaturzeit (MTTR): {1} h. Berechne die Verfügbarkeit in Prozent.'),
         'Betriebszeit ÷ gesamte Zeit × 100. {0} ÷ ({0} + {1}) × 100',
         '495/5 990/10','196,198,199,245,248,392,396,398,498,796,798,995,998,1990/1,2,4,5,8,10',
         lambda a,b:a/(a+b)*100,3,fits=lambda a,b:(a+b)%100==0 or (a+b)==250)
    case('A02','Farben',('Ein Bild hat eine Farbtiefe von {0} Bit. Wie viele verschiedene Farben kann ein Pixel annehmen?',
         'Für jeden Bildpunkt speichert ein Format {0} Bit. Wie viele Farbwerte lassen sich damit unterscheiden?'),
         'Jedes Bit verdoppelt die Möglichkeiten. 2 hoch {0}','8 4','1,2,3,5,6,10,12,16',lambda a:2**int(a),1)
    case('A02','MB',('Ein Bild hat {0} × {1} Pixel und {2} Bit Farbtiefe. Wie groß ist es ohne Kompression in MB? 1 MB = 1.000.000 Byte.',
         'Berechne die unkomprimierte Größe eines Fotos mit {0} × {1} Bildpunkten und {2} Bit je Pixel in Megabyte (1 MB = 1.000.000 Byte).'),
         'Pixel × Farbtiefe ergibt Bit, geteilt durch 8 ergibt Byte. {0} × {1} × {2} ÷ 8 ÷ 1.000.000',
         '4000/3000/24 2000/1500/24','1000,2000,2500,3000,4000,5000,6000/1000,2000,3000,4000/8,16,24,32',lambda a,b,c:a*b*c/8/1000000,3,fits=lambda a,b,c:a>b)
    case('A10','Stunden',('Eine Vollsicherung umfasst {0} GB. Das Netz schafft {1} MB/s. Wie viele Stunden dauert die Sicherung? 1 GB = 1.000 MB.',
         'Nachts sollen {0} GB gesichert werden, die Leitung überträgt {1} MB/s. Berechne die Dauer in Stunden mit 1 GB = 1.000 MB.'),
         'Erst Sekunden, dann Stunden. {0} × 1000 ÷ {1} ÷ 3600','720/100 900/50',
         '180,270,360,450,540,810,1080,1440,1800,2160/25,50,75,80,100,125,150,200',lambda a,b:a*1000/b/3600,3)
    case('B15','€',('Ein Server nimmt {0} W auf und läuft das ganze Jahr, also 8.760 Stunden. Der Strom kostet {1} € je kWh. Wie hoch sind die Stromkosten im Jahr?',
         'Leistungsaufnahme {0} W, Dauerbetrieb mit 8.760 Stunden im Jahr, {1} € je kWh: Berechne die jährlichen Stromkosten.'),
         'Watt durch 1.000 ergibt Kilowatt. {0} ÷ 1000 × 8760 × {1}','100/0.30 250/0.40','50,75,125,150,200,300,400,500/0.25,0.28,0.3,0.32,0.35,0.4',
         lambda a,b:a/1000*8760*b,2)
    case('B05','%',('Früher traten in {0} Lieferscheinen {1} Fehler auf, jetzt sind es {2}. Um wie viel Prozent ist die Zahl der Fehler gesunken?',
         'Die Qualitätskontrolle fand bisher {1} Fehler je {0} Lieferscheine, nach der Umstellung noch {2}. Berechne den prozentualen Rückgang.'),
         'Der alte Wert ist der Grundwert. ({1} − {2}) ÷ {1} × 100','500/40/30 800/50/20','200,400,600,1000/20,25,40,50,60,80/5,8,12,15,18,24,30,36',
         lambda a,b,c:(b-c)/b*100,2,fits=lambda a,b,c:c<b)
    case('B14','€',('Eine Anzeige kostet {0} € und bringt {1} neue Kunden. Wie viel kostet ein gewonnener Kunde?',
         'Für {0} € Werbung kommen {1} Neukunden. Berechne die Kosten je Neukunde.'),
         '{0} ÷ {1}','900/30 1200/48','400,600,750,1000,1500,1800,2400/12,15,16,20,24,25,40,50,60',lambda a,b:a/b,1)
    case('B14','€',('Der Klickpreis beträgt {0} €. Von 100 Klicks führen {1} zu einem Kauf. Wie viel Werbung steckt in einer Bestellung?',
         'Eine Suchanzeige kostet {0} € je Klick, die Conversion Rate liegt bei {1} %. Was kostet eine Bestellung an Werbung?'),
         '100 Klicks bezahlen, durch die Käufe teilen. 100 × {0} ÷ {1}','0.60/4 0.50/2','0.3,0.4,0.45,0.75,0.8,0.9,1.2,1.5/1,2,3,4,5,6,8',lambda a,b:100*a/b,3)
    case('W02','€',('Eine Kauffrau verdient {0} € brutto. Der Arbeitnehmeranteil zur Rentenversicherung beträgt {1} %. Wie viel Euro werden dafür abgezogen?',
         'Bruttogehalt {0} €, Arbeitnehmeranteil {1} %: Berechne den monatlichen Beitrag zur Rentenversicherung.'),
         '{0} × {1} ÷ 100','3000/9.3 2400/9.3','1100,1200,1800,2500,2700,2900,3200,3500,3800/9.3',lambda a,b:a*b/100,1)
    return tasks
