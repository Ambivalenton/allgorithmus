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
            scenario = prompt[i % len(prompt)] if isinstance(prompt, tuple) else prompt
            label = scenario.format(*show)
            if '.' in result:
                label += ' Runde bei Bedarf auf zwei Nachkommastellen.'
            worked = formula.format(*show) + ' = ' + result.replace('.', ',') + ' ' + unit
            tasks.append((unit_id, unit, label, result, worked, level, i, first))

    case('A01','GiB',('Die Werkstatt steckt {0} Speicherriegel mit jeweils {1} GiB in einen leeren PC. Wie viel RAM steht danach in GiB bereit?',
         'Ein Server erhält {0} identische Module mit je {1} GiB. Welche Gesamtkapazität in GiB muss die Inventarisierung melden?'),
         '{0} × {1}','2/8 4/16 2/32 4/32',lambda a,b:a*b,1)
    case('A02','Pixel',('Die Grafikabteilung prüft ein Display mit {0} × {1} Pixeln. Wie viele Bildpunkte werden pro vollständigem Bild angesteuert?',
         'Für eine Anzeige plant das Team {0} Pixel pro Zeile und {1} Zeilen. Wie viele Pixel umfasst das Bild?'),
         '{0} × {1}','1920/1080 1280/720 2560/1440 3840/2160',lambda a,b:a*b,1)
    case('A02','MB',('Ein Scanner liefert {0} Millionen Pixel mit jeweils {1} Bit. Wie viele MB belegt das unkomprimierte Bild ohne Metadaten? Rechne mit 1 Million Byte je MB.',
         'Für ein Produktfoto fallen {0} Millionen Bildpunkte mit je {1} Bit an. Ermittle die reine Datenmenge ohne Kompression in MB. Ein MB hat 1 Million Byte.'),
         'Je 8 Bit bilden 1 Byte. {0} × {1} ÷ 8','2/24 5/16 12/24 8/32',lambda a,b:a*b/8)
    case('A03','Minuten',('Im Schulungsraum bekommen {2} PCs ein neues Image. Je {1} Geräte können gleichzeitig in {0} Minuten eingerichtet werden. Wie viele Minuten dauert der gesamte Vorgang ohne Pausen?',
         'Der Rollout startet alle {0} Minuten eine Gruppe von {1} PCs. Jede Gruppe braucht genau diese Zeit. Wann sind alle {2} Geräte fertig? Rechne in Minuten ab dem ersten Start.'),
         'Vollständige Gruppen mal Dauer. {2} ÷ {1} × {0}','15/4/20 8/5/40 12/8/24 25/6/36',lambda a,b,c:c/b*a)
    case('A04','€','{0} Nutzer zahlen jeweils {1} € pro Monat. Was kostet das Abo für {2} Monate insgesamt?',
         '{0} × {1} × {2}','8/6/12 12/9/6 24/5/3 30/4.5/12',lambda a,b,c:a*b*c,1)
    case('A04','€',('Ein leeres Archiv wächst zu Beginn jedes Jahres um {0} GB. Es wird nichts gelöscht. Pro GB im Bestand fallen jährlich {2} € an. Was kostet die Speicherung in den ersten {1} Jahren insgesamt?',
         'Die Buchhaltung legt zu jedem Jahresbeginn weitere {0} GB in der anfangs leeren Cloud ab. Alle Dateien bleiben erhalten. Berechne die Summe der Jahresrechnungen für {1} Jahre zu je {2} € pro GB und Jahr.'),
         'Die bezahlten Jahresbestände steigen in gleichen Schritten. {0} × {1} × ({1} + 1) ÷ 2 × {2}','10/3/2 4/4/5 8/5/3 20/2/1.5',lambda a,b,c:a*b*(b+1)/2*c,3)
    case('A05','%',('Von {0} eingegangenen Anfragen löst die Hotline {1} beim ersten Kontakt. Berechne die Erstlösungsquote in Prozent.',
         'Das Serviceteam schließt {1} von {0} Tickets sofort ab. Welcher prozentuale Anteil erfordert keinen zweiten Kontakt?'),
         '{1} ÷ {0} × 100','80/60 120/90 200/170 50/31',lambda a,b:b/a*100,1)
    case('A05','Minuten','Maximale Reaktionszeit: {0} h. Seit Eingang sind {1} Minuten vergangen. Wie viele Minuten bleiben bei durchgehender Servicezeit?',
         '{0} × 60 − {1}','2/45 4/90 1/38 3/125',lambda a,b:a*60-b,1)
    case('A06','Sekunden','Wie lange dauert der Transfer von {0} MB bei konstant {1} Mbit/s ohne Overhead? Dezimale Einheiten.',
         'MB erst in Mbit umrechnen. {0} × 8 ÷ {1}','750/100 600/40 1500/200 40/10',lambda a,b:a*8/b)
    case('A06','Mbit/s',('Ein Messgerät soll {0} MB in {1} Sekunden an die Bodenstation liefern. Welche Nettodatenrate in Mbit/s muss die Verbindung mindestens erreichen? Rechne dezimal.',
         'Für den Versand einer Datei von {0} MB bleiben {1} Sekunden. Bestimme die nötige Nutzdatenrate in Mbit/s bei dezimalen Einheiten.'),
         '{0} × 8 ÷ {1}','100/20 250/10 600/60 1200/30',lambda a,b:a*8/b)
    case('A07','Adressen',('Ein Büro erhält ein IPv4-Netz mit /{0}. Wie viele Adressen sind nach Abzug von Netz- und Broadcastadresse für Hosts nutzbar?',
         'Die IT plant IPv4 mit dem Präfix /{0}. Netzadresse und Broadcast bleiben reserviert. Wie viele verschiedene Hostadressen kann sie vergeben?'),
         'Zwei Adressen abziehen. 2 hoch (32 − {0}) − 2','24 25 26 28',lambda a:2**(32-int(a))-2)
    case('A07','Subnetze',('Die IT teilt ein IPv4-Netz /{0} vollständig in gleich große Netze mit /{1}. Wie viele Teilnetze kann sie vergeben?',
         'Eine Firma möchte ihren gesamten IPv4-Adressblock /{0} in Bereiche mit /{1} aufteilen. Ermittle die Anzahl der möglichen Teilnetze.'),
         'Jedes weitere Bit verdoppelt die Zahl. 2 hoch ({1} − {0})','24/26 24/27 22/24 16/20',lambda a,b:2**int(b-a))
    case('A08','MiB',('Das Installationspaket umfasst {0} GiB. Die Downloadanzeige arbeitet in MiB. Welcher Wert entspricht der Paketgröße?',
         'Ein Archiv von {0} GiB soll auf einen Datenträger. Gib den notwendigen Platz in MiB an.'),
         '1 GiB = 1024 MiB. {0} × 1024','1.5 3 0.5 8',lambda a:a*1024,1)
    case('A10','GB','Ein Vollbackup mit {0} GB plus {1} inkrementelle Sicherungen mit je {2} GB liegen vor. Wie viel Speicher belegen alle zusammen ohne Kompression?',
         '{0} + {1} × {2}','120/4/5 500/6/15 210/3/4 800/5/20',lambda a,b,c:a+b*c,1)
    case('A12','Durchläufe',('Ein Zähler i startet bei {0}. Solange i kleiner als {1} ist, erhöht das Programm i um {2}. Wie oft wird die Erhöhung ausgeführt?',
         'Prüfe die Schleife von Hand. Anfangs gilt i = {0}. Vor jedem Durchlauf gilt als Bedingung i < {1}. Im Schleifenkörper steigt i um {2}. Ermittle die Anzahl der Durchläufe.'),
         'Die obere Grenze zählt nicht mit. ({1} − {0}) ÷ {2}','0/10/2 1/13/3 5/20/5 2/18/2',lambda a,b,c:(b-a)/c)
    case('A12','Punkte',('Der Punktestand s beginnt bei {0}. Für jeden der {1} Treffer führt die App s = s + {2} aus. Welchen Endstand zeigt sie?',
         'Beim Start steht s auf {0}. Der Test führt die Anweisung s = s + {2} genau {1} Mal aus. Welchen Wert muss s danach haben?'),
         '{0} + {1} × {2}','0/4/3 1/6/2 7/3/4 10/8/5',lambda a,b,c:a+b*c,1)
    case('B02','Minuten',('Ein Ticket wartet {0} Minuten, wird {1} Minuten bearbeitet und wartet weitere {2} Minuten bis zur Freigabe. Berechne die gesamte Durchlaufzeit in Minuten.',
         'Ein Antrag bleibt vor der Prüfung {0} Minuten liegen. Die Prüfung dauert {1} Minuten, danach vergehen noch {2} Minuten bis zum Abschluss. Wie viele Minuten liegen zwischen Eingang und Abschluss?'),
         '{0} + {1} + {2}','12/8/20 10/25/5 30/15/45 7/10/12',lambda a,b,c:a+b+c,1)
    case('B02','Stunden','Durch automatischen Import entfallen je Vorgang {0} Minuten. Wie viele Stunden spart das bei {1} Vorgängen?',
         '{0} × {1} ÷ 60','3/240 2/450 6/200 5/120',lambda a,b:a*b/60)
    case('B05','%','Bei {0} geprüften Datensätzen sind {1} fehlerhaft. Wie hoch ist die Fehlerquote?',
         '{1} ÷ {0} × 100','250/5 100/7 400/14 800/12',lambda a,b:b/a*100,1)
    case('B07','Zeilen',('In {0} Bestellungen hat die Spalte rabatt genau {1} NULL-Werte. Welchen Wert liefert COUNT(rabatt) für die gesamte Tabelle?',
         'Eine Auswertung zählt mit COUNT(rabatt) ohne Filter. Von {0} Bestellzeilen enthalten {1} im Feld rabatt den Wert NULL. Welches Ergebnis erwartest du?'),
         'NULL wird übersprungen. {0} − {1}','80/5 42/7 103/3 25/4',lambda a,b:a-b,1)
    case('B10','Minuten',('Für drei Supportfälle wurden {0}, {1} und {2} Minuten gemessen. Wie viele Minuten braucht das Team im arithmetischen Mittel?',
         'Drei Installationen benötigen {0}, {1} und {2} Minuten. Mit welcher durchschnittlichen Dauer je Installation soll die Planung rechnen?'),
         '({0} + {1} + {2}) ÷ 3','8/11/14 30/18/12 22/15/17 8/6/4',lambda a,b,c:(a+b+c)/3,1)
    case('B10','Tage',('Der Lieferant benötigte zuletzt {0}, {1}, {2}, {3} und {4} Tage. Bestimme den Median der Lieferzeit in Tagen.',
         'Fünf Pakete treffen nach {0}, {1}, {2}, {3} und {4} Tagen ein. Wie viele Tage beträgt der mittlere Wert der sortierten Reihe?'),
         'Sortiere die Werte und nimm den dritten Wert. Median','2/10/3/5/1 8/1/2/10/7 3/1/6/11/4 12/5/8/4/9',lambda *r:sorted(r)[2],1)
    case('B11','€',('Ein Händler verkauft über einen Marktplatz Waren für {1} €. Das Portal erhält {0} Prozent. Wie viele Euro Provision fallen an?',
         'Das Portal vermittelt {1} € Umsatz und behält davon {0} % ein. Berechne seine Vergütung in Euro.'),
         '{1} × {0} ÷ 100','5/1600 4/7500 3/2500 8/4300',lambda a,b:a*b/100,1)
    case('B13','%',('Der Handel setzt insgesamt {0} Geräte ab. Davon stammen {1} aus deinem Unternehmen. Berechne den mengenmäßigen Marktanteil in Prozent.',
         'Von den {0} im Gesamtmarkt verkauften Geräten liefert die eigene Firma {1}. Welcher Prozentsatz des Absatzes entfällt auf sie?'),
         '{1} ÷ {0} × 100','4000/200 2000/450 50000/7500 8000/800',lambda a,b:b/a*100,1)
    case('B14','%',('Im Shop bestellen {0} von {1} Besuchern. Wie hoch ist die Conversion Rate in Prozent?',
         'Die Kampagne erreicht {1} Shopbesucher. Davon kaufen {0} ein. Berechne den prozentualen Anteil der Käufer.'),
         '{0} ÷ {1} × 100','32/800 15/500 40/2000 9/400',lambda a,b:a/b*100)
    case('B15','kWh','Ein PC benötigt konstant {0} Watt und läuft an {1} Tagen jeweils {2} Stunden. Wie viel Energie verbraucht er?',
         '{0} × {1} × {2} ÷ 1000','80/200/8 150/220/6 50/240/8 100/180/5',lambda a,b,c:a*b*c/1000)
    case('B15','€',('Der Server benötigt monatlich {0} kWh. Welchen Betrag in Euro zahlst du bei {1} Cent je kWh ohne Grundpreis?',
         'Für den Server meldet der Zähler {0} kWh im Monat. Der Arbeitspreis beträgt {1} Cent je kWh. Ermittle die monatlichen Verbrauchskosten in Euro ohne Grundpreis.'),
         '{0} × {1} ÷ 100','80/35 175/30 90/32 240/28',lambda a,b:a*b/100)
    case('C02','€',('Ein Monitor kostet laut Liste {0} €. Der Lieferant gewährt {1} % Rabatt. Welcher Zieleinkaufspreis bleibt?',
         'Der Einkauf handelt {1} % Rabatt auf den Listenpreis von {0} € aus. Mit welchem Preis vor Skonto rechnet er jetzt?'),
         '{0} × (100 − {1}) ÷ 100','800/15 640/10 900/5 1250/12',lambda a,b:a*(100-b)/100,1)
    case('C02','€','Der Lieferant gewährt {0} % Skonto auf {1} €. Wie hoch ist der Abzug?',
         '{1} × {0} ÷ 100','2/450 3/670 2/1500 3/1250',lambda a,b:a*b/100,1)
    case('C02','€',('Der Händler gewährt auf {0} € netto zunächst 10 % Rabatt und anschließend 2 % Skonto. Die Fracht von {1} € bleibt ungekürzt. Berechne den Bezugspreis.',
         'Die Beschaffung prüft eine Lieferung zum Nettolistenpreis von {0} €. Ziehe nacheinander 10 % Rabatt und 2 % Skonto ab. Hinzu kommen {1} € Fracht ohne Abzüge. Was kostet der Bezug insgesamt?'),
         '{0} × 0,90 × 0,98 + {1}','1000/40 2000/50 500/20 750/10',lambda a,b:a*D('.882')+b,3)
    case('C02','Punkte',('Der Preis zählt 60 %, die Qualität 40 %. Ein Anbieter erhält {0} Punkte für den Preis und {1} für die Qualität. Welche gewichtete Gesamtpunktzahl erzielt er?',
         'Beim Lieferantenvergleich erzielt der Betrieb {1} Qualitätspunkte und {0} Preispunkte. Berechne den Nutzwert bei 40 % für Qualität und 60 % für Preis.'),
         '{0} × 0,6 + {1} × 0,4','8/6 5/9 7/10 9/4',lambda a,b:(a*6+b*4)/10)
    case('C03','Stück','Tagesverbrauch {0} Stück, Lieferzeit {1} Tage, Reserve {2} Stück. Berechne den Meldebestand.',
         '{0} × {1} + {2}','10/5/20 18/3/15 12/7/30 40/2/12',lambda a,b,c:a*b+c)
    case('C03','Stück',('Zu Beginn liegen {0} Stück im Lager, am Ende {1}. Ermittle den einfachen Durchschnittsbestand aus beiden Stichtagen.',
         'Die Inventur zeigt anfangs {0} und zum Schluss {1} Geräte. Mit welchem durchschnittlichen Bestand rechnet der Einkauf, wenn nur diese beiden Werte vorliegen?'),
         '({0} + {1}) ÷ 2','200/300 480/220 50/130 180/260',lambda a,b:(a+b)/2,1)
    case('C03','Tage',('Ein Artikel schlägt sich {0} Mal im Jahr um. Wie viele Tage liegt er durchschnittlich auf Lager? Nutze das kaufmännische Jahr mit 360 Tagen.',
         'In 360 Tagen erneuert sich der Bestand {0} Mal. Berechne die mittlere Lagerdauer in Tagen.'),
         '360 ÷ {0}','4 8 12 24',lambda a:360/a)
    case('C05','€','Vermögen {0} €, Schulden {1} €. Wie viel Eigenkapital bleibt?',
         '{0} − {1}','80000/30000 150000/97000 45000/26000 65000/12500',lambda a,b:a-b,1)
    case('C06','€',('Ein Gerät bringt netto {0} € ein und verursacht {1} € variable Kosten. Welcher Betrag bleibt pro Gerät zur Deckung der Fixkosten?',
         'Der Vertrieb erzielt {0} € je Einheit. Bei variablen Stückkosten von {1} € sollst du den Stückdeckungsbeitrag in Euro ermitteln.'),
         '{0} − {1}','80/32 200/120 45/15 120/75',lambda a,b:a-b,1)
    case('C06','Stück','Fixkosten {0} €, Stückdeckungsbeitrag {1} €. Wie viele Stück müssen für die Gewinnschwelle verkauft werden?',
         '{0} ÷ {1}','2500/50 3600/30 12000/80 8400/60',lambda a,b:a/b)
    case('C06','€',('Bei {2} gefertigten Einheiten fallen insgesamt {0} € Fixkosten und {1} € variable Kosten je Stück an. Was kostet ein Stück einschließlich Fixkostenanteil?',
         'Eine Serie umfasst {2} Geräte. Auf sie entfallen {0} € feste Kosten und je Gerät {1} € variable Kosten. Berechne die vollen Stückkosten.'),
         '{0} ÷ {2} + {1}','1200/10/100 2000/17/250 4500/30/300 7200/11/600',lambda a,b,c:a/c+b)
    case('C07','€',('Die Firma kauft eine Anlage für {0} €. Sie schreibt sie über {1} volle Jahre linear auf null ab. Wie hoch ist der Jahresbetrag?',
         'Für eine Maschine im Wert von {0} € sind {1} volle Nutzungsjahre und kein Restwert geplant. Welcher Betrag ist jährlich linear abzuschreiben?'),
         '{0} ÷ {1}','6000/3 4500/5 9000/6 3600/4',lambda a,b:a/b,1)
    case('C07','Jahre',('Eine Anschaffung von {0} € führt jedes Jahr zu {1} € Rückfluss. Nach wie vielen Jahren ist der Betrag ohne Zinsen wieder eingespielt?',
         'Die IT investiert {0} €. Bei gleichbleibenden Rückflüssen von {1} € im Jahr sollst du die statische Amortisationsdauer in Jahren berechnen.'),
         '{0} ÷ {1}','8000/2000 15000/3000 6300/2100 4000/1600',lambda a,b:a/b)
    case('C07','€',('Die Firma nimmt {0} € zu {1} % Jahreszins auf. Im ersten Jahr tilgt sie nichts. Berechne den Zinsbetrag für dieses volle Jahr.',
         'Für ein ganzes Jahr stehen unverändert {0} € Darlehensschuld aus. Welche Zinsen in Euro fallen bei {1} % pro Jahr an?'),
         '{0} × {1} ÷ 100','12000/4 5500/3 20000/5 8000/3.5',lambda a,b:a*b/100,1)
    case('C07','€',('Ein Gerät kostet {0} € in der Anschaffung und {1} € jährlich im Betrieb. Berechne die Gesamtkosten für {2} Jahre ohne Restwert und Zinsen.',
         'Zum Kaufpreis von {0} € kommen in jedem der {2} Nutzungsjahre {1} € hinzu. Wie hoch sind die Gesamtkosten, wenn Zinsen und Restwert entfallen?'),
         '{0} + {1} × {2}','1000/150/4 3000/360/5 900/125/3 1200/80/5',lambda a,b,c:a+b*c,1)
    case('C08','€',('Der Vertrieb verkauft {0} Geräte zu je {1} € netto. Welchen Nettoumsatz erzielt er?',
         'Eine Filiale setzt {0} Einheiten für jeweils {1} € ohne Umsatzsteuer ab. Berechne den Nettoerlös der Lieferung.'),
         '{0} × {1}','8/350 15/90 60/24 20/149',lambda a,b:a*b,1)
    case('C08','€',('Der Nettopreis beträgt {0} €. Wie viel muss der Kunde einschließlich 19 % Umsatzsteuer bezahlen?',
         'Ein Angebot nennt {0} € vor Steuer. Ermittle den Endbetrag in Euro mit einem angenommenen Steuersatz von 19 %.'),
         '{0} × 1,19','120 500 799 1490',lambda a:a*D('1.19'))
    case('C08','€',('Eine Rechnung über {0} € enthält 19 % Umsatzsteuer. Wie hoch ist der Nettobetrag?',
         'Der Shop zeigt {0} € inklusive 19 % Umsatzsteuer an. Welchen Betrag ohne Steuer verwendet der Einkauf für den Vergleich?'),
         '{0} ÷ 1,19','238 595 952 1428',lambda a:a/D('1.19'))
    case('C09','%','Ein Betrieb erzielt {0} € Gewinn bei {1} € Umsatz. Wie hoch ist die Umsatzrentabilität?',
         '{0} ÷ {1} × 100','4000/50000 3000/20000 7000/50000 6000/75000',lambda a,b:a/b*100)
    case('C10','TB',('Das NAS nutzt {0} Laufwerke mit je {1} TB als RAID 5. Berechne die Nutzkapazität vor der Formatierung.',
         'Die IT plant RAID 5 mit {0} gleich großen Platten à {1} TB. Wie viele TB stehen vor dem Anlegen des Dateisystems für Nutzdaten bereit?'),
         'Eine Laufwerkskapazität für Parität. ({0} − 1) × {1}','3/4 5/2 6/8 8/4',lambda a,b:(a-1)*b)
    case('D02','Tage','Vorbereitung: {0} Tage. Anschließend folgen parallel {1} und {2} Tage Arbeit. Danach {3} Tage Abnahme. Berechne die kürzeste Gesamtdauer.',
         '{0} + Maximum aus {1} und {2} + {3}','2/6/4/1 4/3/8/2 1/5/7/3 5/4/2/3',lambda a,b,c,d:a+max(b,c)+d)
    case('D02','Tage',('Der Einbau kann frühestens am Tag {0} beginnen und muss spätestens am Tag {1} starten. Wie viele Tage Gesamtpuffer hat der Vorgang?',
         'Für einen Vorgang gelten FAZ = {0} und SAZ = {1}, jeweils in Tagen. Um wie viele Tage darf sich der Start verschieben, ohne das Projektende zu verschieben?'),
         '{1} − {0}','3/7 8/8 10/13 2/9',lambda a,b:b-a,1)
    case('D02','€',('Für einen Rollout arbeiten {0} Fachkräfte jeweils {1} Stunden zu {2} € je Stunde. Welche Personalkosten entstehen?',
         'Das Projekt setzt {0} Personen zu je {1} Stunden ein. Jede Stunde wird mit {2} € kalkuliert. Welchen Gesamtbetrag planst du dafür ein?'),
         '{0} × {1} × {2}','3/6/55 4/8/40 2/12/60 5/7/45',lambda a,b,c:a*b*c,1)
    case('W03','%',('Derselbe Warenkorb kostet jetzt {1} € statt {0} €. Um wie viel Prozent ist der Preis gestiegen?',
         'Beim ersten Einkauf kostet ein Warenkorb {0} €, beim nächsten {1} €. Ermittle die prozentuale Erhöhung gegenüber dem ersten Preis.'),
         '({1} − {0}) ÷ {0} × 100','200/210 80/84 250/260 150/159',lambda a,b:(b-a)*100/a)
    case('W05','kg',('Das Büro spart {1} kWh ein. Wie viele Kilogramm CO₂ vermeidet es bei angenommenen {0} g CO₂ je kWh?',
         'Für jede eingesparte kWh rechnet die IT mit {0} g weniger CO₂. Welche Einsparung in kg ergibt sich für {1} kWh?'),
         '{0} × {1} ÷ 1000','300/240 400/150',lambda a,b:a*b/1000)
    # IT security: availability as permitted downtime, and the key space of a numeric PIN.
    case('A09','Stunden',('Der Vertrag fordert {0} % Verfügbarkeit in einem Jahr mit 8760 Stunden. Wie viele Stunden darf der Dienst höchstens ausfallen?',
         'Ein Portal muss in einem Betrachtungszeitraum von 8760 Stunden zu {0} % erreichbar sein. Berechne das zulässige Zeitfenster für Ausfälle in Stunden.'),
         '(100 − {0}) ÷ 100 × 8760','99 99.9',lambda a:(100-a)/100*8760,2)
    case('A09','Kombinationen',('Eine PIN besteht aus {0} Ziffern von 0 bis 9. Wiederholungen und eine führende Null sind zulässig. Wie viele verschiedene PINs gibt es?',
         'Ein Testgerät akzeptiert genau {0} Stellen. An jeder Stelle darf unabhängig eine Ziffer von 0 bis 9 stehen, auch an erster Stelle die Null. Wie viele PINs kann das Gerät unterscheiden?'),
         'Je Stelle 10 Möglichkeiten. 10 hoch {0}','4 6',lambda a:10**int(a),1)
    assert len(tasks) == 210
    return tasks
