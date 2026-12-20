"""One exhibit per case. Text alternatives are derived from the same labelled data."""
# module, topic, chart type, heading, series, question, key, distractions, explanation,
# numerical follow-up, expected result, units, solution path
FIGURES = [
('A15','Netzplan','fork','Dauer in Tagen • B und C parallel','A 2|B 5|C 3|D 1',
 'Alle Vorgänge beginnen so früh wie möglich. Welcher Weg bestimmt die Projektdauer?',
 'A–B–D','A–C–D|B–C|A–B–C–D','D wartet auf beide Zweige. Die längere Folge A, B und D bestimmt das Ende.',
 'Beide Zweige beginnen direkt nach A. Um wie viele Tage darf sich C höchstens verlängern, ohne den Endtermin zu verschieben?',2,'Tage','C dauert drei Tage und B fünf. Bis zum gemeinsamen Start von D bleiben für C zwei Tage Gesamtpuffer.'),
('A12','Schreibtischtest','bars','Wareneingang • Stück','Mo 3|Di 5|Mi 2|Do 6',
 'Der Code prüft pro Tag „wenn Menge > 5“. An welchem Tag wird die Anweisung im Wenn-Zweig ausgeführt?',
 'Do','Mo|Di|Mi','Der Dienstag erreicht die Grenze nur. Erst am Donnerstag ist der Wert größer als fünf.',
 'Ein Zähler startet bei 1. Für jeden Tag mit mindestens 5 Stück wird die Tagesmenge zum Zähler addiert. Welchen Endwert hat er?',12,'Stück','Dienstag und Donnerstag zählen. Mit dem Startwert ergibt sich 1 + 5 + 6 = 12.'),
('A06','Netzleistung','chain','Verbindung • Mbit/s','PC 1000|Switch 1000|Uplink 100|Server 1000',
 'Welche Station begrenzt die Übertragungsrate zum Server, wenn alle angegebenen Raten erreichbar sind?',
 'Uplink','PC|Switch|Server','Die kleinste verfügbare Rate entlang des gesamten Pfads begrenzt den kontinuierlichen Datenstrom.',
 'Eine Datei von 750 MB wird über diesen Pfad übertragen. Wie lange dauert es ideal bei voller Auslastung des Engpasses? Dezimale Einheiten, kein Overhead.',60,'s','750 MB entsprechen 6.000 Mbit. Bei 100 Mbit/s benötigt die Übertragung 60 Sekunden.'),
('A02','Energiekosten','bars','Leistung im Betrieb • Watt','PC 90|Display 30|Dock 10',
 'Welches Gerät benötigt bei gleicher Laufzeit genau dreimal so viel elektrische Energie wie das Display?',
 'PC','Dock|Display selbst|Keines','Bei gleicher Betriebsdauer entspricht das Verhältnis der Energien dem Verhältnis der Leistungen. 90 W sind dreimal 30 W.',
 'Alle Geräte laufen gleichzeitig 1.500 Stunden. Wie viel Energie verbraucht der Arbeitsplatz insgesamt?',195,'kWh','90 + 30 + 10 = 130 Watt. 0,13 kW × 1.500 h = 195 kWh.'),
('A05','SLA auswerten','clock','Support • derselbe Werktag','Eingang 09:10|Erstreaktion 09:38|Gelöst 10:25',
 'Das SLA erlaubt 30 Minuten bis zur Erstreaktion und 60 Minuten bis zur Lösung. Die Servicezeit läuft durch. Welches Ziel wurde eingehalten?',
 'Nur die Erstreaktion','Nur die Lösung|Beide Ziele|Keines','Die Reaktion kam nach 28 Minuten, die Lösung erst nach 75 Minuten.',
 'Das SLA erlaubt 60 Minuten ab Eingang bis zur Lösung. Um wie viele Minuten wurde diese Frist bei durchgehender Servicezeit überschritten?',15,'min','Die Frist endete um 10:10 Uhr. Die Lösung wurde um 10:25 Uhr gemeldet.'),
('A07','Adressplanung','grid','Standort • IPv4','Netz 192.168.10.64/27|Router 192.168.10.65|Drucker 192.168.10.94',
 'Welches ist die Broadcastadresse dieses Subnetzes?',
 '192.168.10.95','192.168.10.63|192.168.10.94|192.168.10.96','Ein /27 umfasst 32 Adressen. Der Block beginnt bei .64 und endet bei .95.',
 'Wie viele weitere Endgeräte passen in das gezeigte klassische IPv4-Subnetz? Nur Router und Drucker sind bereits adressiert.',28,'Geräte','32 Adressen abzüglich Netzadresse und Broadcast ergeben 30 Hostadressen. Zwei davon sind bereits belegt.'),
('B02','Prozesszeit','chain','Auftrag • Dauer in Minuten','Eingang 3|Warten 42|Prüfen 9|Versand 6',
 'Ein Schritt lässt sich vollständig streichen, ohne die fachlichen Prüfungen zu verändern. Wo liegt der größte Zeitgewinn?',
 'Warten','Eingang|Prüfen|Versand','Die Wartezeit verursacht allein 42 der 60 Minuten. Eine automatische Zuweisung könnte diese Liegezeit reduzieren.',
 'Die Wartezeit sinkt auf 12 Minuten, alles andere bleibt gleich. Um wie viel Prozent sinkt die gesamte Durchlaufzeit?',50,'%','Die Dauer sinkt von 60 auf 30 Minuten. 30 Minuten Ersparnis geteilt durch 60 Minuten Ausgangsdauer sind 50 %.'),
('B10','Datenverteilung','bars','Bearbeitungszeit • Minuten','A 4|B 5|C 5|D 6|E 40',
 'Ein einzelner Sonderfall ist viel länger als die anderen. Welches Lagemaß ist gegen dessen konkrete Höhe robust und bezeichnet den mittleren sortierten Wert?',
 'Median','Arithmetisches Mittel|Spannweite|Maximum','An dritter Position der geordneten Reihe steht 5. Ein noch größerer Wert am Ende ändert daran nichts.',
 'Wie viele Minuten dauert die Bearbeitung im arithmetischen Mittel einschließlich Sonderfall?',12,'min','Die fünf Zeiten summieren sich auf 60 Minuten. Geteilt durch fünf ergibt das 12 Minuten.'),
('B11','Kundennutzen','bars','Monatlicher Aufwand • Euro','Bisher 840|Neu 480|Lizenz 120',
 'Bisher und Neu zeigen ausschließlich Personalkosten. Welcher Ansatz ermittelt den monatlichen Nettovorteil des neuen Dienstes?',
 'Bisher − Neu − Lizenz','Bisher − Neu + Lizenz|Neu − Bisher|Bisher + Lizenz','Der Aufwand sinkt, die neue Lizenz mindert aber die Einsparung.',
 'Die Balken Bisher und Neu zeigen Personalkosten. Die Lizenz fällt nur beim neuen Verfahren an. Nach wie vielen Monaten sind 1.680 € Einführungskosten gedeckt?',7,'Monate','Monatlich werden 840 − 480 − 120 = 240 € gespart. 1.680 € geteilt durch 240 € pro Monat ergibt sieben Monate.'),
('C06','Preisuntergrenze','grid','Je Servicefall • Euro','Material 12|Lohn variabel 18|Fixanteil 14|Preis 39',
 'Es gibt freie Kapazitäten. Nur Lohn und Material sind variabel. Was gilt für einen Zusatzauftrag zum gezeigten Preis ohne weitere Kosten?',
 'Positiver Deckungsbeitrag','Volle Kostendeckung|Negativer Deckungsbeitrag|Genau null Deckungsbeitrag','39 € decken 30 € variable Kosten und zusätzlich 9 € Fixkosten. Die vollen 44 € werden nicht gedeckt.',
 'Welcher Betrag je Fall ist bei freier Kapazität die kurzfristige Preisuntergrenze? Material und Lohn sind variabel. Es gibt keine Zusatzkosten.',30,'€','Kurzfristig müssen die zusätzlichen variablen Kosten gedeckt sein. 12 € + 18 € = 30 €.'),
('C09','Betriebsabrechnungsbogen','bars','Raumfläche • Quadratmeter','Lager 120|Service 180|Vertrieb 100',
 'Raumkosten werden allein nach Fläche verteilt. Welche Kostenstelle trägt den höchsten Anteil?',
 'Service','Lager|Vertrieb|Alle gleich','Das Service-Team belegt mit 180 m² die größte Fläche und erhält damit den größten Anteil.',
 'Verteile 6.000 € Miete ausschließlich nach Fläche. Wie viel entfällt auf den Vertrieb?',1500,'€','Die gesamte Fläche beträgt 400 m². Der Vertrieb belegt 100 m², also ein Viertel. 6.000 € × 0,25 = 1.500 €.'),
('C02','Angebotsvergleich','grid','Angebot • netto','Listenpreis 2.000 €|Rabatt 10 %|Skonto 2 %|Fracht 70 €',
 'Rabatt und Skonto gelten nur für die Ware. Auf welchen Betrag wird nach dem Rabatt das Skonto angewandt?',
 '1.800 €','2.000 €|1.870 €|2.070 €','Der Zieleinkaufspreis nach Abzug von 200 € Rabatt ist die Skontobasis. Die Fracht wird erst später addiert.',
 'Wie hoch ist der Bezugspreis bei rechtzeitiger Zahlung? Die Fracht ist von Rabatt und Skonto ausgeschlossen.',1834,'€','2.000 € × 0,90 = 1.800 €. 2 % davon sind 36 €. Die Fracht kommt zum Bareinkaufspreis hinzu. 1.764 € + 70 € = 1.834 €.'),
('C10','Wiederanlauf','clock','Wiederherstellung • gleicher Tag','Sicherung 08:40|Ausfall 09:00|Betrieb 10:10',
 'Die letzte gezeigte Sicherung ist konsistent. RPO 30 Minuten, RTO 60 Minuten. Welches Ziel ist erfüllt?',
 'Nur RPO','Nur RTO|Beide Ziele|Keines','Der Datenstand ist beim Ausfall 20 Minuten alt. Bis zum Wiederanlauf vergehen jedoch 70 Minuten.',
 'Ab dem Ausfall bleiben laut RTO höchstens 60 Minuten. Um wie viele Minuten verfehlt das Team die Vorgabe?',10,'min','Zwischen Ausfall und Wiederbetrieb liegen 70 Minuten. Die Überschreitung beträgt zehn Minuten.'),
('B13','Vertriebstrichter','bars','Portal • Personen pro Stufe','Besuch 800|Test 200|Kauf 60',
 'Welche Bezugsgröße brauchst du für die Kaufquote unter den Testpersonen? Alle Käufer waren zuvor Testpersonen.',
 '200','800|60|1.060','Die Bezugsgruppe sind alle Personen, die den Test begonnen haben. Die Gruppen dürfen nicht addiert werden.',
 'Alle Käufer haben vorher getestet. Wie hoch ist der Anteil der Käufer an den Testpersonen in Prozent?',30,'%','60 von 200 Testpersonen kaufen. 60 ÷ 200 × 100 = 30 %.')
]

def add_figures(add, units):
    for index,(module,topic,style,title,series,prompt,key,others,why,task,value,unit,steps) in enumerate(FIGURES):
        area,_,origin=units[module]
        rows=[s.rsplit(' ',1) for s in series.split('|')]
        if style=='grid':
            rows=[s.split(' ',1) if not s.startswith('Lohn ') else ['Lohn variabel','18'] for s in series.split('|')]
        chart=dict(style=style,title=title,rows=rows)
        code='V%02d'%index
        args=dict(figure=chart,ref=module)
        add(code+'A',(area,topic,origin),'single',2,prompt,key,why,choices=[key]+others.split('|'),groups=[[key]],**args)
        add(code+'B',(area,topic,origin),'number',2,task,str(value),steps,unit,**args)

# Linked pairs: one visual, two independent decisions. Keep both in the same family.
DIAGRAMS = [
('A14','Kardinalität','chain','Kunde zu Auftrag • 1 zu n','Kunde 1|Auftrag n',
 ('Welcher Fremdschlüssel bildet die Beziehung ohne zusätzliche Tabelle ab?','Kunden-ID im Auftrag','Auftrags-ID im Kunden|Name im Kunden|Preis im Auftrag','Jeder Auftrag verweist auf seinen Kunden. Mehrere Aufträge dürfen dieselbe Kunden-ID enthalten.'),
 ('Wie viele verschiedene Kunden sind einem einzelnen Auftrag im gezeigten Modell zugeordnet?','Genau einer','Beliebig viele|Genau zwei|Keiner','Die 1 auf der Kundenseite begrenzt die Zuordnung für jeden Auftrag auf einen Kunden.')),
('A13','UML-Klasse','grid','Klasse • Rechnung','− betrag:Decimal|− bezahlt:Boolean|+ buchen():void',
 ('Welches Element beschreibt eine Operation der Klasse?','buchen()','betrag|bezahlt|Decimal','Die Klammern kennzeichnen eine Operation. Die beiden anderen Einträge sind Attribute.'),
 ('Welche Sichtbarkeit hat das Attribut bezahlt in dieser UML-Darstellung?','Privat','Öffentlich|Geschützt|Paketintern','Das Minuszeichen kennzeichnet private Sichtbarkeit. Ein Plus steht für öffentlich.')),
('A15','Nutzwertanalyse','grid','Bewertung • maximal 5 Punkte','Gewichte Preis 60 % · Service 40 %|Alpha Preis 5 · Service 2|Beta Preis 3 · Service 4',
 ('Welcher Anbieter gewinnt nach den angegebenen Gewichten? Höhere Punktwerte sind besser.','Alpha','Beta|Gleichstand|Nicht bestimmbar','Alpha erzielt 5 × 0,6 + 2 × 0,4 = 3,8 Punkte. Beta erreicht 3,4 Punkte.'),
 ('Der Service erhält jetzt 70 % Gewicht und der Preis 30 %. Wie viele Punkte erreicht Beta?','3,7','3,4|4,0|3,3','3 × 0,3 + 4 × 0,7 ergibt 3,7 Punkte. Die bisherigen Gewichte gelten hier nicht mehr.')),
('B06','SQL am Datensatz','grid','Tabelle • Support','ID Status · Minuten|01 offen · 12|02 gelöst · 20|03 offen · 18',
 ('Welche Zahl liefert SELECT SUM(Minuten) FROM Support WHERE Status = \'offen\'?','30','50|2|20','Die beiden offenen Vorgänge haben 12 und 18 Minuten. SUM addiert die Werte der gefilterten Zeilen.'),
 ('Welche ID liefert SELECT ID FROM Support ORDER BY Minuten DESC LIMIT 1?','02','01|03|Keine','Die Sortierung beginnt mit dem höchsten Wert. LIMIT 1 begrenzt die Ausgabe auf den Vorgang mit 20 Minuten.')),
('B07','SQL und NULL','grid','Tabelle • Termin','ID Dauer|01 10|02 NULL|03 30',
 ('Welches Ergebnis liefert SELECT COUNT(Dauer) FROM Termin?','2','3|1|0','COUNT(Spalte) berücksichtigt nur Zeilen mit einem Wert in der Spalte. COUNT(*) würde alle drei Zeilen zählen.'),
 ('Welches Ergebnis liefert SELECT AVG(Dauer) FROM Termin?','20','40|13,33|NULL','AVG berücksichtigt die zwei vorhandenen Werte und teilt ihre Summe 40 durch 2.')),
('B03','Prozessentscheidung','fork','Antrag • genau ein Pfad','A Start|B Freigabe|C Ablehnung|D Archiv',
 ('Welche BPMN-Verzweigung passt direkt nach A, wenn der Antrag entweder freigegeben oder abgelehnt wird?','Exklusives Gateway','Paralleles Gateway|Nachrichtenfluss|Endereignis','Die Bedingungen schließen sich gegenseitig aus. Genau einer der beiden Wege wird gewählt.'),
 ('Was passiert, wenn beide Alternativen vor D mit einem synchronisierenden UND-Gateway zusammengeführt werden?','Der Ablauf wartet dauerhaft','Beide Pfade starten neu|D läuft doppelt|D startet sofort','Die Zusammenführung wartet auf beide Eingänge. Da nur ein Zweig aktiviert wurde, fehlt immer ein Signal.')),
('D02','Projektsteuerung','fork','Arbeitspakete • Stunden, parallel','A 3|B 8|C 6|D 2',
 ('Nach A laufen B und C parallel. D benötigt beide Ergebnisse. Wie lang ist der kürzeste Gesamtablauf ohne Ressourcenengpass?','13 Stunden','19 Stunden|11 Stunden|8 Stunden','3 + max(8, 6) + 2 ergibt 13 Stunden. Arbeitsaufwand und Durchlaufzeit sind verschieden.'),
 ('Eine einzige Person erledigt alle vier Pakete ohne Überlappung. Wie hoch ist der gesamte Arbeitsaufwand?','19 Stunden','13 Stunden|11 Stunden|16 Stunden','Alle Aufgaben werden ausgeführt. Der Aufwand ist die Summe 3 + 8 + 6 + 2 = 19 Stunden.'))
]

def add_diagrams(add,units):
    for i,(module,topic,style,title,series,*questions) in enumerate(DIAGRAMS,14):
        area,_,origin=units[module]
        rows=[s.split(' ',1) for s in series.split('|')]
        for suffix,(prompt,key,others,why) in zip('AB',questions,strict=True):
            add('V%02d%s'%(i,suffix),(area,topic,origin),'single',2,prompt,key,why,
                choices=[key]+others.split('|'),groups=[[key]],ref=module,
                figure=dict(title=title,style=style,rows=rows))
