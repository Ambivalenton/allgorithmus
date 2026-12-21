"""The same concepts from another direction: search backwards, judge a result, find the mistake, decide.

Every block belongs to one concept that calculations.py already practises forwards. The wording, the unknown
quantity and the kind of decision change, so the learner has to understand the rule instead of the sentence.
Numbers are plain arithmetic, so verify.py can compare them with an independent reference.
"""


def variants():
    """Rows: number (tag, level, unit, prompt, answer, why) or single (tag, level, prompt, right, wrong…)."""
    numbers, singles = [], []

    def number(tag, level, unit, prompt, answer, why):
        numbers.append((tag, level, unit, prompt, round(answer, 2), why))

    def single(tag, level, prompt, *options):
        # The first option is right. Every option carries its own explanation.
        assert len(options) == 4, prompt
        singles.append((tag, level, prompt, options))

    # IPv4 networks: size, borders, membership, choice of prefix.
    number('A07', 2, 'Bit', 'Die Subnetzmaske eines Büros lautet 255.255.255.192. Welche Zahl steht in der kurzen Schreibweise hinter dem Schrägstrich?',
           24+2, '255 steht für 8 gesetzte Bits, 192 für 2. 8 + 8 + 8 + 2 = 26')
    number('A07', 2, 'Adressen', 'Ein Netz hat die Maske 255.255.255.240. Wie viele Geräte können darin höchstens eine Adresse bekommen?',
           256-240-2, '256 − 240 = 16 Adressen. Netzadresse und Broadcastadresse abziehen: 16 − 2 = 14')
    number('A07', 3, 'Bit', 'In einem Schulungsraum brauchen 50 Geräte je eine IPv4-Adresse. Welche Präfixlänge passt am genauesten? Gib nur die Zahl hinter dem Schrägstrich an.',
           26, '/26 bietet 62 Adressen, /27 nur 30. Also /26.')
    number('A07', 3, 'Bit', 'Zwischen zwei Routern werden genau zwei nutzbare IPv4-Adressen gebraucht. Netz- und Broadcastadresse werden abgezogen. Welche Präfixlänge genügt?',
           30, 'Bei /30 gibt es 4 Adressen. 4 − 2 = 2')
    number('A07', 3, 'Netze', 'Ein /24-Netz wird in gleich große Teile zerlegt. In jedem Teil sollen 30 Geräte Platz haben. Wie viele Teile entstehen höchstens?',
           8, 'Für 30 Geräte reicht /27 mit 32 Adressen. 256 ÷ 32 = 8')
    number('A07', 3, '', 'Ein Drucker hat die Adresse 192.168.5.77/28. Wie lautet die letzte Zahl der Netzadresse?',
           64, 'Ein /28-Netz umfasst 16 Adressen. Die Grenzen liegen bei 0, 16, 32, 48, 64, 80. 77 liegt zwischen 64 und 79.')
    number('A07', 3, '', 'Ein PC hat die Adresse 10.0.0.140/26. Wie lautet die letzte Zahl der Broadcastadresse?',
           191, 'Ein /26-Netz umfasst 64 Adressen. 140 liegt im Bereich 128 bis 191. Die letzte Adresse ist der Broadcast.')
    number('A07', 2, 'Adressen', 'Aus einem /25-Netz sind 90 Adressen vergeben. Wie viele Geräte passen noch hinein?',
           2**7-2-90, '/25 bietet 128 − 2 = 126 Adressen. 126 − 90 = 36')
    single('A07', 2, 'Zwei PCs haben die Adressen 192.168.1.20/24 und 192.168.2.20/24. Wie erreichen sie einander?',
           ('Über einen Router', 'Die ersten drei Zahlen unterscheiden sich, also sind es zwei Netze. Dazwischen vermittelt ein Router.'),
           ('Direkt über den Switch', 'Ein Switch verbindet Geräte im selben Netz. Hier sind es zwei Netze.'),
           ('Über die Broadcastadresse', 'Ein Broadcast erreicht nur das eigene Netz.'),
           ('Gar nicht, auch nicht mit weiteren Geräten', 'Ein Router kann beide Netze verbinden.'))
    single('A07', 3, 'Ein PC mit der Adresse 192.168.4.50/26 braucht ein Standardgateway. Welche Adresse kommt dafür infrage?',
           ('192.168.4.62', 'Das Netz reicht von .0 bis .63. Die .62 liegt darin und ist frei nutzbar.'),
           ('192.168.4.63', 'Das ist die Broadcastadresse dieses Netzes.'),
           ('192.168.4.65', 'Diese Adresse gehört schon zum nächsten Netz.'),
           ('192.168.4.0', 'Das ist die Netzadresse.'))
    single('A07', 2, 'Welche dieser Adressen darf nur in privaten Netzen verwendet werden und wird im Internet nicht weitergeleitet?',
           ('172.20.4.8', 'Der private Bereich reicht von 172.16.0.0 bis 172.31.255.255.'),
           ('172.40.4.8', 'Sie liegt hinter dem privaten Bereich 172.16.0.0 bis 172.31.255.255.'),
           ('193.168.4.8', 'Privat ist 192.168.0.0 bis 192.168.255.255. Hier steht 193.'),
           ('11.0.4.8', 'Privat sind Adressen, die mit 10 beginnen, nicht mit 11.'))
    single('A07', 2, 'Ein PC zeigt die Adresse 169.254.18.3 und kommt nicht ins Internet. Was ist die wahrscheinlichste Ursache?',
           ('Der DHCP-Server hat nicht geantwortet', 'Dann vergibt der PC sich selbst eine Adresse aus 169.254.0.0/16.'),
           ('Der DNS-Server kennt den Namen nicht', 'Das hätte keinen Einfluss auf die eigene IP-Adresse.'),
           ('Die Adresse wird von zwei Geräten benutzt', 'Ein Adresskonflikt führt zu einer Warnung, nicht zu diesem Adressbereich.'),
           ('Der Browser ist veraltet', 'Der Browser vergibt keine IP-Adressen.'))
    single('A07', 3, 'Die IT möchte 100 Geräte in ein einziges Netz bringen und wenige Adressen verschwenden. Welches Präfix wählt sie?',
           ('/25', '/25 bietet 126 Adressen für Geräte.'),
           ('/26', '/26 bietet nur 62 Adressen für Geräte.'),
           ('/24', '/24 funktioniert mit 254 Adressen, verschwendet aber mehr als nötig.'),
           ('/27', '/27 bietet nur 30 Adressen für Geräte.'))
    single('A07', 2, 'Welche Schreibweise ist die richtige Kurzform von 2001:0db8:0000:0000:0000:0000:0000:0005?',
           ('2001:db8::5', 'Führende Nullen entfallen, und eine Folge von Null-Blöcken wird einmal durch :: ersetzt.'),
           ('2001:db8:5', 'Ohne :: fehlen fünf Blöcke. So ist die Adresse ungültig.'),
           ('2001::db8::5', 'Der doppelte Doppelpunkt darf nur einmal vorkommen.'),
           ('21:db8::5', 'Nullen mitten in einer Zahl dürfen nicht wegfallen.'))
    single('A07', 3, 'Ein Kollege trägt für den neuen Server 192.168.10.96/27 ein. Der Server meldet eine ungültige Adresse. Warum?',
           ('Es ist die Netzadresse', '/27-Netze beginnen bei 0, 32, 64, 96. Die .96 benennt das Netz selbst.'),
           ('Es ist die Broadcastadresse', 'Der Broadcast dieses Netzes endet auf .127.'),
           ('192.168 ist im Büro verboten', 'Dieser Bereich ist gerade für private Netze gedacht.'),
           ('Server brauchen immer /24', 'Die Größe des Netzes hat nichts mit der Aufgabe des Geräts zu tun.'))

    # Transfer rate: bytes, bits and time.
    number('A06', 2, 'MB', 'Eine Leitung überträgt 80 Mbit/s. Wie viele Megabyte schafft sie in 10 Sekunden? Rechne ohne Verluste.',
           80*10/8, '80 × 10 = 800 Mbit. 800 ÷ 8 = 100 MB')
    number('A06', 2, 'Sekunden', 'Ein Download von 300 MB dauert bei 50 Mbit/s eine gewisse Zeit. Wie viele Sekunden spart eine Leitung mit 100 Mbit/s?',
           300*8/50-300*8/100, '300 × 8 = 2.400 Mbit. 2.400 ÷ 50 = 48 s und 2.400 ÷ 100 = 24 s. Unterschied: 24 s')
    single('A06', 2, 'Der Anbieter wirbt mit 200 Mbit/s. Der Browser zeigt beim Download höchstens 25 MB/s. Was stimmt?',
           ('Beide Werte bedeuten dasselbe Tempo', '1 Byte hat 8 Bit. 200 ÷ 8 = 25'),
           ('Der Anbieter liefert nur ein Achtel des Tempos', 'Die Zahlen haben verschiedene Einheiten: Bit und Byte.'),
           ('Der Browser bremst die Leitung aus', '25 MB/s sind genau 200 Mbit/s.'),
           ('Der PC braucht mehr Arbeitsspeicher', 'Die Anzeige ist korrekt, es gibt kein Problem.'))

    # Storage, RAID and backup.
    number('C10', 3, 'Platten', 'Ein RAID 5 soll 12 TB nutzbaren Speicher bieten. Jede Platte hat 4 TB. Wie viele Platten werden gebraucht?',
           12/4+1, '12 ÷ 4 = 3 Platten für Daten. Eine weitere trägt die Parität: 3 + 1 = 4')
    number('C10', 2, 'TB', 'Zwei Platten mit je 6 TB laufen als RAID 1. Wie viel Speicher ist nutzbar?',
           6, 'Beide Platten enthalten dieselben Daten. Nutzbar ist die Größe einer Platte.')
    number('C10', 3, 'TB', 'Sechs Platten mit je 2 TB bilden ein RAID 6. Wie viele Terabyte sind nutzbar?',
           (6-2)*2, 'Zwei Platten entfallen auf die Parität. (6 − 2) × 2 = 8')
    single('C10', 3, 'Vier Platten zu je 3 TB stehen bereit. Es soll möglichst viel Platz geben, und eine Platte darf ausfallen. Was passt?',
           ('RAID 5 mit 9 TB', 'Eine Platte trägt die Parität. (4 − 1) × 3 = 9'),
           ('RAID 0 mit 12 TB', 'Bei RAID 0 gehen schon beim Ausfall einer Platte alle Daten verloren.'),
           ('RAID 6 mit 6 TB', 'Das ist sicherer, bietet aber weniger Platz als RAID 5.'),
           ('RAID 10 mit 6 TB', 'Es verkraftet einen Ausfall, bietet aber weniger Platz als RAID 5.'))
    number('A10', 3, 'Sicherungen', 'Die Vollsicherung läuft sonntags, von Montag bis Samstag folgt täglich eine inkrementelle Sicherung. Am Donnerstagmittag fällt die Platte aus. Wie viele Sicherungen werden zum Wiederherstellen gebraucht?',
           4, 'Sonntag, Montag, Dienstag und Mittwoch. Die Sicherung vom Donnerstag gibt es noch nicht.')
    number('A10', 3, 'Sicherungen', 'Sonntags läuft eine Vollsicherung, an den anderen Tagen eine differenzielle. Am Freitagmorgen fällt der Server aus. Wie viele Sicherungen werden zum Wiederherstellen gebraucht?',
           2, 'Die Vollsicherung und die letzte differenzielle Sicherung reichen.')
    number('A10', 2, 'GB', 'Die Vollsicherung ist 200 GB groß. Jeden Tag ändern sich 10 GB andere Daten. Wie groß ist die differenzielle Sicherung am dritten Tag?',
           30, 'Sie enthält alles, was sich seit der Vollsicherung geändert hat. 3 × 10 = 30')
    number('A09', 3, '%', 'Ein Dienst fiel in 500 Betriebsstunden insgesamt 5 Stunden aus. Wie hoch war die Verfügbarkeit?',
           (500-5)/500*100, '(500 − 5) ÷ 500 × 100 = 99')

    # Electricity.
    number('B15', 3, 'Watt', 'Ein Server läuft 1.000 Stunden und verbraucht 250 kWh. Welche Leistung hat er?',
           250*1000/1000, '250 kWh = 250.000 Wh. 250.000 ÷ 1.000 = 250')
    number('B15', 3, '€', 'Ein alter Monitor braucht 60 W, ein neuer 25 W. Beide laufen 2.000 Stunden im Jahr. Wie viel Euro spart der neue bei 0,30 € je kWh?',
           (60-25)*2000/1000*.3, '35 W × 2.000 h = 70 kWh. 70 × 0,30 = 21')

    # Purchase price, discounts.
    number('C02', 3, '€', 'Nach 20 % Rabatt kostet ein Laptop noch 720 €. Wie hoch war der Listenpreis?',
           720/.8, '720 € sind 80 %. 720 ÷ 80 × 100 = 900')
    number('C02', 2, '%', 'Ein Drucker kostet laut Liste 400 €. Bezahlt werden 340 €. Wie viel Prozent Rabatt sind das?',
           60/400*100, '400 − 340 = 60. 60 ÷ 400 × 100 = 15')
    number('C02', 3, '€', 'Eine Rechnung über 1.500 € wird mit 3 % Skonto bezahlt. Welcher Betrag wird überwiesen?',
           1500*.97, '1.500 × 97 ÷ 100 = 1.455')
    number('C02', 3, '€', 'Der Bezugspreis soll höchstens 500 € betragen. Der Versand kostet 24 €, Skonto gibt es keinen, der Rabatt beträgt 15 %. Wie hoch darf der Listenpreis sein?',
           (500-24)/.85, '500 − 24 = 476 €. Das sind 85 %. 476 ÷ 85 × 100 = 560')
    single('C02', 3, 'Ein Kollege rechnet: „10 % Rabatt und 2 % Skonto sind zusammen 12 % weniger.“ Was ist falsch?',
           ('Skonto wird vom schon verringerten Preis berechnet', 'Aus 100 € werden 90 € und dann 88,20 €. Das sind 11,8 % weniger.'),
           ('Rabatt und Skonto dürfen nie zusammen gelten', 'Beide Nachlässe sind nebeneinander möglich.'),
           ('Skonto kommt vor dem Rabatt', 'Erst wird der Rabatt abgezogen, dann das Skonto.'),
           ('Skonto wird zum Preis addiert', 'Skonto ist ein Nachlass und wird abgezogen.'))

    # Stock.
    number('C03', 3, 'Tage', 'Es liegen noch 140 Stück im Lager. Der Sicherheitsbestand beträgt 40 Stück, täglich werden 20 verbraucht. Nach wie vielen Tagen ist der Sicherheitsbestand erreicht?',
           (140-40)/20, '(140 − 40) ÷ 20 = 5')
    number('C03', 3, 'Stück', 'Der Meldebestand liegt bei 170 Stück. Die Lieferung dauert 6 Tage, täglich werden 25 Stück verbraucht. Wie hoch ist der Mindestbestand?',
           170-6*25, '6 × 25 = 150. 170 − 150 = 20')
    number('C03', 2, 'Mal', 'Ein Händler verkauft im Jahr 1.200 Tastaturen. Im Schnitt liegen 150 im Lager. Wie oft wird das Lager umgeschlagen?',
           1200/150, '1.200 ÷ 150 = 8')
    single('C03', 3, 'Die Lieferzeit verdoppelt sich, der Tagesverbrauch bleibt gleich. Was passiert mit dem Meldebestand?',
           ('Er steigt', 'Während der längeren Lieferzeit wird mehr verbraucht. Es muss früher bestellt werden.'),
           ('Er sinkt', 'Dann wäre das Lager leer, bevor die Ware kommt.'),
           ('Er bleibt gleich', 'Die Lieferzeit ist Teil der Berechnung.'),
           ('Er entspricht dem Höchstbestand', 'Der Höchstbestand ist eine andere Grenze.'))

    # Costs, contribution margin, break even.
    number('C06', 3, '€', 'Ein Betrieb hat 6.000 € Fixkosten und erreicht die Gewinnschwelle bei 200 Stück. Wie hoch ist der Deckungsbeitrag je Stück?',
           6000/200, '6.000 ÷ 200 = 30')
    number('C06', 3, '€', 'Ein Produkt bringt 25 € Deckungsbeitrag je Stück. Die Fixkosten betragen 5.000 €. Wie hoch ist der Gewinn bei 300 verkauften Stück?',
           300*25-5000, '300 × 25 = 7.500. 7.500 − 5.000 = 2.500')
    number('C06', 3, 'Stück', 'Der Verkaufspreis beträgt 90 €, die variablen Kosten 50 €, die Fixkosten 8.000 €. Wie viele Stück müssen verkauft werden, um 4.000 € Gewinn zu machen?',
           (8000+4000)/(90-50), 'Deckungsbeitrag: 90 − 50 = 40. (8.000 + 4.000) ÷ 40 = 300')
    single('C06', 3, 'Ein Kunde will ein Gerät für 70 € statt 100 € kaufen. Die variablen Kosten betragen 55 €, die Fixkosten sind schon gedeckt. Lohnt sich der Auftrag kurzfristig?',
           ('Ja, er bringt 15 € Deckungsbeitrag', '70 − 55 = 15. Jeder zusätzliche Euro verbessert das Ergebnis.'),
           ('Nein, denn 70 € sind weniger als 100 €', 'Entscheidend ist, ob der Preis über den variablen Kosten liegt.'),
           ('Nein, er bringt 30 € Verlust', '30 € sind der Nachlass, nicht der Verlust.'),
           ('Ja, er bringt 70 € Gewinn', 'Die variablen Kosten müssen noch abgezogen werden.'))
    single('C06', 2, 'Ein Betrieb produziert doppelt so viel wie im Vormonat. Was passiert mit den Fixkosten je Stück?',
           ('Sie halbieren sich', 'Dieselben Fixkosten verteilen sich auf doppelt so viele Stück.'),
           ('Sie verdoppeln sich', 'Die Fixkosten insgesamt bleiben gleich, also sinkt der Anteil je Stück.'),
           ('Sie bleiben gleich', 'Gleich bleiben die Fixkosten insgesamt, nicht der Anteil je Stück.'),
           ('Sie fallen weg', 'Miete und Gehälter müssen weiter bezahlt werden.'))

    # Investment and finance.
    number('C07', 3, '€', 'Ein Server wird über 5 Jahre gleichmäßig auf null abgeschrieben, jedes Jahr 900 €. Wie viel hat er gekostet?',
           900*5, '900 × 5 = 4.500')
    number('C07', 3, '€', 'Ein Fahrzeug kostet 24.000 € und wird über 6 Jahre linear abgeschrieben. Welchen Buchwert hat es nach 4 vollen Jahren?',
           24000-4*4000, '24.000 ÷ 6 = 4.000 je Jahr. 24.000 − 4 × 4.000 = 8.000')
    number('C07', 3, '%', 'Für ein Darlehen über 15.000 € fallen im ersten Jahr 600 € Zinsen an. Wie hoch ist der Zinssatz?',
           600/15000*100, '600 ÷ 15.000 × 100 = 4')
    number('C07', 3, 'Monate', 'Gerät A kostet 600 € und 10 € im Monat. Gerät B kostet 360 € und 20 € im Monat. Nach wie vielen Monaten sind beide gleich teuer?',
           (600-360)/(20-10), 'Unterschied beim Kauf: 240 €. A spart 10 € im Monat. 240 ÷ 10 = 24')
    single('C07', 3, 'Eine Software spart 400 € im Monat und kostet einmalig 7.200 €. Die Leitung will das Geld nach höchstens zwei Jahren zurück. Wie entscheidest du?',
           ('Kaufen, nach 18 Monaten ist das Geld zurück', '7.200 ÷ 400 = 18 Monate, also weniger als 24.'),
           ('Ablehnen, es dauert 28 Monate', '7.200 ÷ 400 ergibt 18.'),
           ('Ablehnen, 7.200 € sind höher als 400 €', 'Die Ersparnis fällt jeden Monat an.'),
           ('Kaufen, nach 6 Monaten ist das Geld zurück', 'Nach 6 Monaten sind erst 2.400 € gespart.'))

    # Prices and profit.
    number('C08', 3, '€', 'Ein Monitor kostet 297,50 € brutto bei 19 % Umsatzsteuer. Wie hoch ist die enthaltene Steuer?',
           297.5-297.5/1.19, '297,50 ÷ 1,19 = 250. 297,50 − 250 = 47,50')
    number('C08', 2, '€', 'Ein Betrieb nimmt 85.000 € ein und gibt 91.000 € aus. Wie hoch ist der Verlust?',
           91000-85000, '91.000 − 85.000 = 6.000')
    number('C08', 3, 'Stück', 'Der Umsatz soll 18.000 € erreichen. Ein Gerät kostet 120 €. Wie viele Geräte müssen verkauft werden?',
           18000/120, '18.000 ÷ 120 = 150')
    number('C08', 3, '€', 'Die Selbstkosten betragen 400 €. Es werden 25 % Gewinn aufgeschlagen. Wie hoch ist der Barverkaufspreis?',
           400*1.25, '400 × 125 ÷ 100 = 500')
    single('C08', 3, 'Ein Shop zieht von 119 € brutto einfach 19 % ab und erhält 96,39 € netto. Wo liegt der Fehler?',
           ('Die 19 % beziehen sich auf den Nettopreis', 'Richtig ist 119 ÷ 1,19 = 100 €.'),
           ('Es müssten 7 % abgezogen werden', 'Der Rechenweg wäre auch mit einem anderen Satz falsch.'),
           ('Der Bruttopreis ist immer kleiner als der Nettopreis', 'Es ist umgekehrt.'),
           ('Umsatzsteuer darf man nicht herausrechnen', 'Für Betriebe ist das sogar üblich.'))

    # Key figures.
    number('C09', 3, '€', 'Die Umsatzrentabilität beträgt 8 %, der Umsatz 250.000 €. Wie hoch ist der Gewinn?',
           250000*.08, '250.000 × 8 ÷ 100 = 20.000')
    number('C09', 2, '%', 'Geplant waren 400 Verkäufe, erreicht wurden 460. Um wie viel Prozent wurde das Ziel übertroffen?',
           60/400*100, '460 − 400 = 60. 60 ÷ 400 × 100 = 15')
    single('C09', 3, 'Filiale A macht 10.000 € Gewinn bei 200.000 € Umsatz, Filiale B 8.000 € bei 100.000 €. Welche Aussage stimmt?',
           ('B arbeitet rentabler', 'B erreicht 8 %, A nur 5 % Umsatzrentabilität.'),
           ('A arbeitet rentabler', 'A hat zwar mehr Gewinn, aber nur 5 % vom Umsatz.'),
           ('Beide sind gleich rentabel', '10.000 ÷ 200.000 = 5 %, 8.000 ÷ 100.000 = 8 %.'),
           ('Das lässt sich nur mit dem Eigenkapital sagen', 'Für die Umsatzrentabilität reichen Gewinn und Umsatz.'))
    number('B14', 3, 'Käufer', 'Ein Shop hat 5.000 Besucher und eine Conversion Rate von 3 %. Wie viele Personen kaufen?',
           5000*.03, '5.000 × 3 ÷ 100 = 150')
    number('B14', 3, 'Besucher', 'Bei einer Conversion Rate von 2 % sollen 60 Bestellungen eingehen. Wie viele Besucher sind nötig?',
           60/.02, '60 ÷ 2 × 100 = 3.000')
    number('B13', 3, '€', 'Ein Betrieb hat 12 % Marktanteil. Der gesamte Markt setzt 2.500.000 € um. Wie hoch ist der Umsatz des Betriebs?',
           2500000*.12, '2.500.000 × 12 ÷ 100 = 300.000')
    number('B05', 2, 'Stück', 'Die Fehlerquote liegt bei 2 %. Wie viele fehlerhafte Teile sind in einer Lieferung von 1.500 Stück zu erwarten?',
           1500*.02, '1.500 × 2 ÷ 100 = 30')
    number('A05', 3, 'Tickets', 'Die Erstlösungsquote soll 75 % betragen. Von 160 Tickets wurden 108 sofort gelöst. Wie viele fehlen bis zum Ziel?',
           160*.75-108, '160 × 75 ÷ 100 = 120. 120 − 108 = 12')
    number('B10', 3, 'Minuten', 'Vier Anrufe dauerten im Schnitt 9 Minuten. Drei davon dauerten 6, 8 und 12 Minuten. Wie lange dauerte der vierte?',
           4*9-6-8-12, '4 × 9 = 36. 36 − 6 − 8 − 12 = 10')
    single('B10', 3, 'Fünf Gehälter: 2.000, 2.100, 2.200, 2.300 und 9.000 €. Welcher Wert beschreibt ein typisches Gehalt besser?',
           ('Der Median mit 2.200 €', 'Der mittlere Wert wird vom hohen Gehalt nicht verzerrt.'),
           ('Der Mittelwert mit 3.520 €', 'Das eine hohe Gehalt zieht den Durchschnitt nach oben. Niemand verdient ungefähr so viel.'),
           ('Die Spannweite mit 7.000 €', 'Sie zeigt nur den Abstand zwischen kleinstem und größtem Wert.'),
           ('Der höchste Wert mit 9.000 €', 'Das ist ein Ausreißer.'))
    number('W03', 3, '€', 'Die Preise steigen um 4 %. Wie viel kostet ein Warenkorb, der bisher 250 € kostete?',
           250*1.04, '250 × 104 ÷ 100 = 260')
    single('W03', 3, 'Das Gehalt steigt um 2 %, die Preise steigen um 5 %. Was bedeutet das für die Beschäftigten?',
           ('Sie können sich weniger leisten', 'Die Preise steigen schneller als das Gehalt. Der Reallohn sinkt.'),
           ('Sie können sich mehr leisten', 'Das gilt nur, wenn das Gehalt stärker steigt als die Preise.'),
           ('Es ändert sich nichts', 'Das gilt nur bei gleich starkem Anstieg.'),
           ('Sie zahlen weniger Steuern', 'Über Steuern sagt die Angabe nichts aus.'))

    # Projects.
    number('D02', 3, 'Tage', 'Ein Vorgang beginnt frühestens an Tag 6 und dauert 4 Tage. Er muss spätestens an Tag 13 fertig sein. Wie groß ist sein Gesamtpuffer?',
           13-(6+4), 'FEZ: 6 + 4 = 10. SEZ − FEZ: 13 − 10 = 3')
    number('D02', 3, 'Personentage', 'Drei Personen brauchen zusammen 8 Tage für eine Aufgabe. Wie viele Personentage sind das?',
           24, '3 × 8 = 24')
    single('D02', 3, 'Ein Vorgang mit 2 Tagen Gesamtpuffer verspätet sich um 3 Tage. Was folgt daraus?',
           ('Das Projekt endet einen Tag später', 'Zwei Tage fängt der Puffer auf, einer bleibt übrig.'),
           ('Das Projekt endet drei Tage später', 'Der Puffer fängt zwei der drei Tage auf.'),
           ('Das Projekt endet pünktlich', 'Der Puffer reicht nur für zwei Tage.'),
           ('Das Projekt endet zwei Tage später', 'Zwei Tage ist der Puffer groß, nicht die Verspätung.'))

    # Program logic and databases.
    number('A12', 3, 'Punkte', 'Ein Spiel startet mit 2 Punkten. Dreimal hintereinander gilt: Punkte = Punkte × 2. Wie viele Punkte sind es am Ende?',
           16, '2 → 4 → 8 → 16')
    single('A12', 3, 'Ein Rabatt soll ab 100 € gelten. Bei genau 100 € zieht das Programm nichts ab. Welche Bedingung steht vermutlich im Code?',
           ('Wert > 100', 'Genau 100 ist nicht größer als 100. Richtig wäre ≥.'),
           ('Wert ≥ 100', 'Dann würde der Rabatt bei 100 € gelten.'),
           ('Wert < 100', 'Dann bekämen kleine Beträge den Rabatt.'),
           ('Wert = 100', 'Dann gäbe es den Rabatt gerade bei genau 100 €.'))
    number('B07', 3, 'Zeilen', 'Zur Tabelle Kunde gehören 40 Kunden. 28 davon haben genau eine Bestellung, die übrigen keine. Wie viele Zeilen liefert ein LEFT JOIN von Kunde auf Bestellung?',
           40, 'Beim LEFT JOIN bleiben alle Kunden erhalten, auch die ohne Bestellung.')
    number('B07', 3, 'Zeilen', 'Von 40 Kunden haben 28 genau eine Bestellung, die übrigen keine. Wie viele Zeilen liefert ein INNER JOIN von Kunde und Bestellung?',
           28, 'Der INNER JOIN zeigt nur Kunden mit passender Bestellung.')
    number('A01', 3, 'Riegel', 'Ein PC hat 8 GB RAM und soll auf 32 GB kommen. Die 8 GB bleiben eingebaut. Wie viele weitere Riegel mit je 8 GB sind nötig?',
           (32-8)/8, '32 − 8 = 24. 24 ÷ 8 = 3')
    number('A04', 3, 'Monate', 'Eine Kauflizenz kostet 360 €, ein Abo 15 € im Monat. Ab wie vielen Monaten hat das Abo genauso viel gekostet?',
           360/15, '360 ÷ 15 = 24')
    number('B02', 3, 'Minuten', 'Ein Antrag ist 90 Minuten unterwegs. Bearbeitet wird er nur 25 Minuten. Wie lange liegt er?',
           90-25, 'Durchlaufzeit − Bearbeitungszeit: 90 − 25 = 65')
    number('W01', 3, 'Tage', 'Ein Azubi arbeitet 5 Tage pro Woche und hat 24 Urlaubstage im Jahr. Die Ausbildung beginnt am 1. August. Wie viele Tage stehen ihm anteilig für dieses Jahr zu?',
           24/12*5, 'August bis Dezember sind 5 Monate. 24 ÷ 12 × 5 = 10')
    number('W02', 3, '€', 'Der Beitrag zur Rentenversicherung beträgt 18,6 % vom Bruttolohn. Betrieb und Azubi zahlen je die Hälfte. Wie viel zahlt der Azubi bei 1.000 € Bruttolohn?',
           1000*.093, '18,6 ÷ 2 = 9,3 %. 1.000 × 9,3 ÷ 100 = 93')
    assert len({row[3] for row in numbers} | {row[2] for row in singles}) == len(numbers)+len(singles)
    return numbers, singles


def add_variants(add, units):
    numbers, singles = variants()
    for i, (tag, level, unit, prompt, answer, why) in enumerate(numbers):
        text = format(answer, '.2f').rstrip('0').rstrip('.')
        add(f'Q{i+1:03}', units[tag], 'number', level, prompt, text, why, unit, ref=tag)
    import random
    for i, (tag, level, prompt, options) in enumerate(singles):
        order = random.Random(prompt).sample(options, 4)
        right = options[0][0]
        add(f'S{i+1:03}', units[tag], 'single', level, prompt, right, options[0][1],
            choices=[text for text, _ in order], groups=[[right]], option_feedback=[reason for _, reason in order], ref=tag)
