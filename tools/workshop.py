"""Applied workplace cases. Data, scenario, question and independent constraints travel together."""
import random
from fractions import Fraction

from wording import term_feedback
from overlaps import clean


def de(n):
    return f'{float(n):,.2f}'.removesuffix('.00').translate(str.maketrans(',.', '.,'))


def cases():
    # Fields: module, unit, data, two direct questions, comparison and planning, exact calculation, reasoning, independent check.
    return [
        ('C02','€','Das Lager bestellt {a} Scanner zu je {b} € netto. Der Händler gewährt 10 % Rabatt nur auf die Geräte und berechnet einmalig {c} € Fracht.',
         ('Was kostet die Lieferung insgesamt netto?',
          'Welchen Nettobetrag muss der Einkauf für Geräte und Transport freigeben?',
          'Die Kalkulation sieht {y} € netto vor. Um wie viele Euro weicht der tatsächliche Gesamtpreis davon ab?',
          'Für die nächste Bestellung soll der Gesamtpreis um {pct} % {move}. Welcher Nettobetrag ergibt sich dann?'),lambda a,b,c:a*b*9//10+c,'Gerätepreis × 0,90 + einmalige Fracht',lambda a,b,c,x:10*(x-c)==9*a*b),
        ('C08','%','Der Jahresbericht nennt {u} € Umsatz, {v} € Gewinn und {c} € Rücklagen.',
         ('Wie hoch ist die Umsatzrentabilität in Prozent?',
          'Welcher Anteil des Umsatzes bleibt dem Unternehmen als Gewinn? Rechne in Prozent.',
          'Die Branche erreicht {y} % Umsatzrentabilität. Wie viele Prozentpunkte liegen zwischen Betrieb und Branche?',
          'Die Umsatzrentabilität soll relativ um {pct} % {move}. Bei wie viel Prozent liegt das neue Ziel?'),lambda a,b,c:a,'Gewinn ÷ Umsatz × 100',lambda a,b,c,x:x*b*100==a*b*100),
        ('C06','Stück','Ein Betrieb hat {u} € Fixkosten. Pro Gerät erzielt er {d} € und trägt {b} € variable Kosten.',
         ('Bei welcher Stückzahl sind sämtliche Kosten gedeckt?',
          'Wie viele Geräte muss der Vertrieb für die Gewinnschwelle verkaufen?',
          'Der Vertrieb rechnet mit {y} Stück bis zur Gewinnschwelle. Um wie viele Stück liegt er daneben?',
          'Die Absatzmenge an der Gewinnschwelle soll um {pct} % {move}. Berechne die neue rechnerische Stückzahl ohne Aufrundung.'),lambda a,b,c:b*5,'Fixkosten ÷ (Preis − variable Stückkosten)',lambda a,b,c,x:x*(b+20-b)==b*100),
        ('C03','Stück','Eine Werkstatt benötigt täglich {a} Teile. Die Lieferung dauert {s} Tage. Als Reserve bleiben {c} Teile im Lager.',
         ('Bei welchem Bestand in Stück muss der Einkauf nachbestellen?',
          'Wie viele Teile müssen beim Auslösen der Bestellung noch vorhanden sein?',
          'Das ERP meldet bei {y} Stück Nachschubbedarf. Wie groß ist der Abstand zum berechneten Meldebestand in Stück?',
          'Der Meldebestand soll um {pct} % {move}. Welchen rechnerischen Bestand erhältst du vor der Rundung?'),lambda a,b,c:a*(c//10)+c,'Tagesverbrauch × Lieferzeit + Reserve',lambda a,b,c,x:(x-c)*10==a*c),
        ('C07','€','Ein Leasingangebot läuft {a} Monate. Zur Monatsrate von {b} € kommt einmalig eine Zahlung von {c} € hinzu. Weitere Kosten fallen nicht an.',
         ('Wie hoch ist der Aufwand über die gesamte Laufzeit?',
          'Wie viele Euro zahlt das Unternehmen bis zum Vertragsende?',
          'Ein zweiter Vertrag kostet insgesamt {y} €. Um welchen Betrag unterscheiden sich beide Angebote?',
          'Der gesamte Leasingaufwand soll beim nächsten Vertrag um {pct} % {move}. Welcher Betrag wäre das?'),lambda a,b,c:a*b+c,'Monatsrate × Monate + Sonderzahlung',lambda a,b,c,x:(x-c)//a==b and (x-c)%a==0),
        ('A04','€','{a} Beschäftigte teilen sich {s} Terminals. Der Anbieter berechnet {b} € je Person und Monat.',
         ('Was kosten die Lizenzen für ein ganzes Jahr?',
          'Welche Summe muss die IT für zwölf Monate Zugriff einplanen?',
          'Im Jahresbudget stehen {y} € für Lizenzen. Wie weit liegt die tatsächliche Jahresgebühr in Euro davon entfernt?',
          'Die jährlichen Lizenzkosten sollen um {pct} % {move}. Mit welcher Jahressumme rechnet die IT danach?'),lambda a,b,c:12*a*b,'Nutzerzahl × Monatspreis × 12',lambda a,b,c,x:x//12==a*b and x%12==0),
        ('A01','kWh','Im Schulungsraum laufen {a} Rechner zu je {b} W an 200 Tagen je fünf Stunden. Außerhalb dieser Zeit sind sie ausgeschaltet.',
         ('Wie viele kWh verbrauchen alle Rechner zusammen?',
          'Welchen Verbrauch in kWh verursacht der Schulungsraum in diesem Zeitraum?',
          'Die Verbrauchsprognose lag bei {y} kWh. Ermittle den Abstand zum tatsächlichen Verbrauch in kWh.',
          'Der Strombedarf aller Rechner soll um {pct} % {move}. Berechne den geplanten Verbrauch in kWh.'),lambda a,b,c:a*b,'Watt × Anzahl × 1.000 Stunden ÷ 1.000',lambda a,b,c,x:x*1000==a*200*5*b),
        ('A06','s','Die Bodenstation empfängt {v} MB mit konstant {b} Mbit/s Nutzdatenrate. Rechne dezimal und ohne Zusatzzeiten.',
         ('Wie viele Sekunden dauert der Empfang?',
          'Nach wie vielen Sekunden liegt die vollständige Datei vor?',
          'Für die Übertragung sind {y} Sekunden vorgesehen. Wie viele Sekunden trennen Plan und Rechnung?',
          'Die Übertragungsdauer soll um {pct} % {move}. Wie viele Sekunden sind künftig einzuplanen?'),lambda a,b,c:8*a,'MB × 8 ÷ Mbit/s',lambda a,b,c,x:x*b==8*a*b),
        ('A10','GB','Nach einer Vollsicherung von {u} GB speichert die IT {s} inkrementelle Sicherungen mit je {a} GB. Alle Sicherungen bleiben erhalten.',
         ('Wie viel Speicherplatz in GB ist insgesamt belegt?',
          'Wie viele GB muss der Datenträger für die gesamte Serie aufnehmen?',
          'Der Speicherplan nennt {y} GB. Um wie viele GB weicht der Bedarf davon ab?',
          'Der belegte Platz soll um {pct} % {move}. Wie groß ist der neue Planwert in GB?'),lambda a,b,c:b*100+c//10*a,'Vollsicherung + alle Änderungsmengen',lambda a,b,c,x:(x-100*b)*10==c*a),
        ('A07','Adressen','Ein IPv4-Büronetz mit /26 hat {a} belegte Hostadressen. Das Gateway ist bereits mitgezählt.',
         ('Wie viele weitere Geräte können noch eine eigene Hostadresse erhalten?',
          'Wie viele Hostadressen sind nach Abzug der belegten und reservierten Adressen frei?',
          'Die IT meldet {y} freie Hostadressen. Um wie viele Adressen weicht diese Zahl vom tatsächlichen freien Bestand ab?',
          'Die Zahl freier Hostadressen soll um {pct} % {move}. Welchen rechnerischen Planwert erhältst du vor dem Runden?'),lambda a,b,c:62-a,'64 Adressen abzüglich Netz, Broadcast und belegter Hosts',lambda a,b,c,x:x+a+2==64),
        ('A05','Minuten','Der Support muss binnen {b} Minuten reagieren. Seit Eingang des Tickets sind {a} Minuten vergangen. Die Frist läuft ohne Unterbrechung.',
         ('Wie viele Minuten bleiben bis zur ersten Reaktion?',
          'In wie vielen Minuten endet die vereinbarte Reaktionsfrist?',
          'Eine Anzeige meldet noch {y} Minuten Restzeit. Um wie viele Minuten liegt sie daneben?',
          'Die verbleibende Zeit soll im Vergleichsszenario um {pct} % {move}. Wie viele Minuten wären dann noch frei?'),lambda a,b,c:b-a,'Frist abzüglich vergangener Minuten',lambda a,b,c,x:x+a==b),
        ('B02','Minuten','Die Bearbeitung dauerte früher {d} Minuten pro Fall, heute nur noch {b} Minuten. Heute stehen {a} Fälle an.',
         ('Wie viele Minuten gewinnt das Team heute insgesamt?',
          'Berechne die gesamte Zeitersparnis des Tages in Minuten.',
          'Das Team hatte {y} Minuten Ersparnis erwartet. Wie viele Minuten liegen zwischen Prognose und tatsächlicher Ersparnis?',
          'Die tägliche Zeitersparnis soll um {pct} % {move}. Welcher Zielwert in Minuten folgt daraus?'),lambda a,b,c:a*20,'Zeitdifferenz je Fall × Anzahl',lambda a,b,c,x:x+b*a==(b+20)*a),
        ('B05','%','Das Importprotokoll weist {v} fehlerhafte Zeilen unter {u} vollständig geprüften Zeilen aus.',
         ('Welchen Prozentsatz macht das aus?',
          'Ermittle die Fehlerquote des Imports in Prozent.',
          'Die letzte Fehlerquote betrug {y} %. Wie viele Prozentpunkte liegen zwischen beiden Importen?',
          'Die Fehlerquote soll relativ um {pct} % {move}. Berechne die neue Quote in Prozent.'),lambda a,b,c:a,'Fehler ÷ geprüfte Zeilen × 100',lambda a,b,c,x:x*(b*100)==a*b*100),
        ('B07','Zeilen','{a} Kunden haben je {s} Aufträge, {b} weitere keinen. Die Abfrage verbindet Kunden LEFT JOIN Auftrag über die Kunden-ID, ohne Filter oder Gruppierung.',
         ('Wie viele Zeilen liefert der Export?',
          'Bestimme die Zeilenzahl der Ergebnistabelle einschließlich der Kunden ohne Auftrag.',
          'Ein Kollege erwartet {y} Zeilen. Wie viele Zeilen liegen zwischen seiner Schätzung und dem Abfrageergebnis?',
          'Die Zeilenzahl des Exports soll um {pct} % {move}. Berechne die rechnerische Zeilenzahl ohne Rundung.'),lambda a,b,c:a*(c//10)+b,'Je Auftrag eine Zeile und eine je Kunde ohne Auftrag',lambda a,b,c,x:10*(x-b)==a*c),
        ('B10','€','{a} Filialen melden jeweils {b} € Erlös. Der letzte Standort meldet {c} €. Damit liegen alle Meldungen vor.',
         ('Wie viele Euro haben die Filialen zusammen erzielt?',
          'Welchen Gesamtbetrag übernimmt das Controlling in den Tagesbericht?',
          'Im Bericht stehen {y} €. Um wie viele Euro unterscheidet sich dieser Wert von der Summe der Filialmeldungen?',
          'Der Gesamterlös soll um {pct} % {move}. Welcher Betrag ist für die nächste Periode geplant?'),lambda a,b,c:a*b+c,'Menge × gleicher Erlös + zusätzlicher Standort',lambda a,b,c,x:x-c==a*b),
        ('B11','€','Ein Anbieter betreut {a} aktive Abos zu je {b} € im Monat. Die Einrichtung kostet einmalig {c} € pro Kunde.',
         ('Wie hoch ist der monatlich wiederkehrende Umsatz?',
          'Welchen Betrag bringen die laufenden Monatsentgelte zusammen ein?',
          'Der Finanzplan nennt {y} € wiederkehrenden Monatsumsatz. Berechne die absolute Differenz in Euro.',
          'Der wiederkehrende Monatsumsatz soll um {pct} % {move}. Wie hoch ist der neue Monatswert?'),lambda a,b,c:a*b,'Nur die laufenden Monatsentgelte berücksichtigen',lambda a,b,c,x:x==sum([b]*a)),
        ('B13','%','Die Marktforschung erhält bei {u} Einladungen genau {v} vollständige Antworten. Die Befragung läuft {s} Tage.',
         ('Wie hoch ist die Rücklaufquote der vollständigen Antworten in Prozent?',
          'Wie viel Prozent der Einladungen führten zu einem vollständig ausgefüllten Fragebogen?',
          'Eine frühere Befragung erreichte {y} % vollständigen Rücklauf. Wie viele Prozentpunkte unterscheiden die Quoten?',
          'Die Quote vollständiger Antworten soll relativ um {pct} % {move}. Welcher Prozentsatz ist das neue Ziel?'),lambda a,b,c:a,'Vollständige Antworten ÷ Einladungen × 100',lambda a,b,c,x:x*100*b==100*a*b),
        ('D02','Tage','Nach {s} Tagen Planung starten Entwicklung und Datenpflege parallel. Sie dauern {b} bzw. {a} Tage. Sobald beide fertig sind, folgt ein Testtag.',
         ('Nach wie vielen Tagen kann das Projekt frühestens enden?',
          'Wie lange dauert der kürzeste mögliche Ablauf einschließlich Test in Tagen?',
          'Der Projektplan setzt {y} Tage an. Um wie viele Tage unterscheidet sich die kürzeste mögliche Dauer davon?',
          'Die kürzeste Projektdauer soll um {pct} % {move}. Welcher rechnerische Wert in Tagen ergibt sich?'),lambda a,b,c:c//10+max(a,b)+1,'Planung + längerer paralleler Pfad + Test',lambda a,b,c,x:x==max(a+c//10+1,b+c//10+1)),
        ('D01','€','Eine Beraterin arbeitet {a} Stunden zu je {b} € netto. Hinzu kommt einmalig eine Lizenz für {c} € netto.',
         ('Wie hoch ist das Nettobudget für beide Positionen?',
          'Was kosten Beratung und Lizenz zusammen vor Umsatzsteuer?',
          'Für beide Posten sind {y} € netto eingeplant. Berechne den Abstand zu den tatsächlichen Nettokosten in Euro.',
          'Das Nettobudget für beide Posten soll um {pct} % {move}. Welcher Betrag ist künftig vorgesehen?'),lambda a,b,c:a*b+c,'Stunden × Stundensatz + feste Gebühr',lambda a,b,c,x:x-c==sum([b]*a)),
        ('D04','Fälle','Die IT plant für jedes von {s} Modulen {a} Testfälle. Dazu kommen {b} separate Integrationstests ohne Überschneidungen.',
         ('Wie viele Tests sind insgesamt durchzuführen?',
          'Wie viele Fälle umfasst der vollständige Testplan?',
          'Die Übersicht nennt {y} Tests. Um wie viele Fälle weicht sie von der Summe der geplanten Prüfungen ab?',
          'Der Umfang des Testplans soll um {pct} % {move}. Berechne die Fallzahl vor der Rundung.'),lambda a,b,c:a*c//10+b,'Modulzahl × Fälle je Modul + Integrationstests',lambda a,b,c,x:x==sum([a]*(c//10))+b),
        ('C05','€','Eine Anlage kostet {u} € und wird über fünf volle Jahre linear auf null abgeschrieben. Die Wartung kostet {b} € im Monat.',
         ('Mit welchem Buchwert steht die Anlage nach zwei vollen Jahren in den Büchern?',
          'Ermittle den verbleibenden Buchwert am Ende des zweiten Jahres.',
          'Der Anlagenbericht nennt nach zwei Jahren {y} € Buchwert. Wie groß ist der Unterschied zum berechneten Buchwert in Euro?',
          'Bei einer Vergleichsanlage soll der Buchwert nach zwei Jahren um {pct} % {move}. Wie hoch wäre er dann?'),lambda a,b,c:60*b,'Nach zwei von fünf Jahren verbleiben drei Fünftel',lambda a,b,c,x:x+2*(100*b//5)==b*100),
        ('C09','€','Vom IT-Budget in Höhe von {u} € sind {v} € ausgegeben. Weitere {c} € sind verbindlich reserviert.',
         ('Wie viele Euro stehen noch für neue Bestellungen bereit?',
          'Über welchen Betrag kann die IT noch frei verfügen?',
          'Die Leitung rechnet mit {y} € freiem Budget. Berechne den Abstand zum tatsächlich verfügbaren Betrag.',
          'Das frei verfügbare Budget soll um {pct} % {move}. Wie viel Geld wäre dann noch frei?'),lambda a,b,c:b*100-a*b-c,'Budget abzüglich verbrauchter und gebundener Beträge',lambda a,b,c,x:x+c+a*b==100*b),
        ('C01','€','Die Rechnung beträgt {u} € netto. Innerhalb von zehn Tagen gibt es auf alles 2 % Skonto. Die Firma zahlt an Tag {s}.',
         ('Welchen Nettobetrag überweist die Firma bei Nutzung aller zulässigen Abzüge?',
          'Ermittle den Zahlbetrag ohne Umsatzsteuer unter Ausnutzung der Konditionen.',
          'Zur Zahlung sind netto {y} € vorgemerkt. Um wie viele Euro unterscheidet sich das vom korrekten Nettobetrag nach zulässigen Abzügen?',
          'Der korrekt ermittelte Nettozahlbetrag soll bei der nächsten Lieferung um {pct} % {move}. Wie viel ist dann zu zahlen?'),lambda a,b,c:b*(98 if c<=100 else 100),'Bei fristgerechter Zahlung 98 %, sonst 100 % des Nettobetrags',lambda a,b,c,x:100*b-x==(2*b if c//10<=10 else 0)),
        ('C10','Minuten','Das Wartungsfenster dauert {b} Minuten. Vor der Abnahme laufen nacheinander eine Vorprüfung von {a} Minuten und ein Rollout von {s} Minuten.',
         ('Wie viele Minuten bleiben für die Abnahme?',
          'Bestimme die verfügbare Prüfzeit nach Abschluss des Rollouts in Minuten.',
          'Das Team hat {y} Minuten für die Abnahme angesetzt. Wie weit weicht die verfügbare Zeit in Minuten davon ab?',
          'Die Restzeit für die Abnahme soll um {pct} % {move}. Welcher Wert in Minuten ergibt sich?'),lambda a,b,c:b-a-c//10,'Fenster minus beide bereits verplanten Abschnitte',lambda a,b,c,x:x+a+c//10==b),
        ('A02','€','Für {a} Arbeitsplätze werden jeweils zwei Monitore zu je {b} € und eine Halterung für {c} € benötigt. Alle Preise sind netto.',
         ('Was kostet die gesamte Ausstattung netto?',
          'Ermittle den Nettobetrag für alle Bildschirme und Halterungen.',
          'Der Einkauf hat mit {y} € netto kalkuliert. Um welchen Betrag weicht der Gesamtpreis davon ab?',
          'Der Nettoaufwand für die Ausstattung soll um {pct} % {move}. Welchen Betrag setzt der Einkauf an?'),lambda a,b,c:a*(2*b+c),'Arbeitsplätze × (zwei Monitore + ein Arm)',lambda a,b,c,x:x-a*c==2*a*b),
        ('A03','Minuten','Die IT aktualisiert {a} Clients. Höchstens fünf Geräte laufen gleichzeitig, eine Gruppe nach der anderen. Jede Gruppe braucht {b} Minuten, auch die letzte unvollständige.',
         ('Wie viele Minuten dauert der gesamte Rollout bei voller Nutzung der Kapazität?',
          'Wann ist auch die letzte Gruppe frühestens fertig? Gib die Dauer ab Start in Minuten an.',
          'Das Wartungsteam rechnet mit {y} Minuten. Ermittle den Abstand zur kürzesten Rolloutdauer in Minuten.',
          'Die Rolloutdauer soll gegenüber der kürzesten bisherigen Dauer um {pct} % {move}. Wie viele Minuten sind das?'),lambda a,b,c:((a+4)//5)*b,'Gruppen aufrunden und mit Dauer multiplizieren',lambda a,b,c,x:x%b==0 and (x//b-1)*5<a<=x//b*5),
        ('B08','Datensätze','Die Datenpflege entfernt aus {u} Stammsätzen {a} doppelte Einträge und ergänzt {b} neue, eindeutige Datensätze.',
         ('Wie viele Datensätze enthält die bereinigte Tabelle?',
          'Wie viele Einträge muss die Kontrolle nach beiden Schritten zählen?',
          'Die Importstatistik meldet {y} Zeilen als Endbestand. Um wie viele Zeilen unterscheidet sich dieser vom erwarteten Bestand?',
          'Die Zahl der bereinigten Datensätze soll um {pct} % {move}. Welcher rechnerische Bestand ergibt sich ohne Rundung?'),lambda a,b,c:100*b-a+b,'Ausgangsbestand − entfernte Sätze + neue Sätze',lambda a,b,c,x:x+a==101*b),
        ('A14','Beziehungen','In einem Schulungsportal belegen {a} Personen jeweils {s} verschiedene Kurse. Die Zuordnungstabelle enthält je Teilnahme eine Zeile.',
         ('Wie viele Beziehungen speichert das Portal?',
          'Wie viele Zeilen muss der Export der Kursteilnahmen enthalten?',
          'Der Export enthält {y} Zuordnungen. Ermittle die absolute Differenz zur erwarteten Anzahl.',
          'Die Anzahl der Kursteilnahmen soll um {pct} % {move}. Berechne den Planwert ohne Rundung.'),lambda a,b,c:a*c//10,'Mitarbeiterzahl × belegte Kurse je Person',lambda a,b,c,x:10*x==a*c),
        ('B04','Aufträge','Pro Stunde gehen im ERP {a} Aufträge ein, {s} werden abgeschlossen. Die Warteschlange ist anfangs leer. Die Auswertung umfasst {b} Stunden.',
         ('Wie viele Aufträge warten am Ende noch auf Bearbeitung?',
          'Welchen offenen Auftragsbestand zeigt das ERP nach dieser Zeit?',
          'Das Dashboard zeigt zum Schluss {y} offene Aufträge. Wie groß ist der Abstand zum errechneten Bestand?',
          'Die Anzahl offener Aufträge soll um {pct} % {move}. Bestimme den rechnerischen Endbestand vor der Rundung.'),lambda a,b,c:(a-c//10)*b,'Zugang je Stunde abzüglich Abschlüsse, mal Stunden',lambda a,b,c,x:x+b*c//10==b*a),
        ('C05','€','Ein Betrieb mit {s} Beschäftigten weist {u} € Vermögen und {v} € Schulden aus.',
         ('Wie viel Eigenkapital verbleibt in der Bilanz?',
          'Ermittle den Anteil des Vermögens in Euro, der durch eigene Mittel finanziert ist.',
          'In einem Entwurf steht ein Eigenkapital von {y} €. Wie viele Euro liegen zwischen Entwurf und berechnetem Wert?',
          'Das Eigenkapital soll um {pct} % {move}. Mit welchem Betrag rechnet die Geschäftsleitung?'),lambda a,b,c:b*(100-a),'Vermögen abzüglich Fremdkapital',lambda a,b,c,x:x+a*b==100*b),
    ]


# Substitutions for the explanations, ordered like the case models above.
STEPS = (
    '{a} × {b} × 0,90 + {c}', '{v} ÷ {u} × 100', '{u} ÷ ({d} − {b})',
    '{a} × {s} + {c}', '{a} × {b} + {c}', '{a} × {b} × 12',
    '{a} × {b} × 1.000 ÷ 1.000', '{v} × 8 ÷ {b}', '{u} + {s} × {a}',
    '64 − 2 − {a}', '{b} − {a}', '({d} − {b}) × {a}',
    '{v} ÷ {u} × 100', '{a} × {s} + {b}', '{a} × {b} + {c}',
    '{a} × {b}', '{v} ÷ {u} × 100', '{s} + max({a}, {b}) + 1',
    '{a} × {b} + {c}', '{a} × {s} + {b}', '{u} − 2 × ({u} ÷ 5)',
    '{u} − {v} − {c}', '{u} × {skonto}', '{b} − {a} − {s}', '{a} × (2 × {b} + {c})',
    '{sets} × {b}', '{u} − {a} + {b}', '{a} × {s}', '({a} − {s}) × {b}', '{u} − {v}',
)

def workshop(add, units):
    # The same case id ties solution steps together for the scheduler and held-out evaluation.
    for j,(tag,unit,template,questions,calculate,method,verify) in enumerate(cases()):
        # Eight data sets are drawn per model so the values stay stable. Four become exercises: two
        # plain calculations, one comparison and one plan update. More copies only add noise.
        for i in range(8):
            key=f'P{j:02}{i}'
            rng=random.Random(key)
            a=rng.randrange(16,54)
            b=10*(8+3*i+rng.randrange(3))
            c=10*rng.randrange(2,15)
            if j in (1,12,16): a=6+i*4+j//6
            if j==25: a=6+5*i
            if j==22: b=100+20*i
            if j==9: a=19+i*4
            x=calculate(a,b,c)
            assert verify(a,b,c,x) and x>0 and int(x)==x
            values = dict(a=a,b=b,c=c,d=b+20,s=c//10,u=b*100,v=a*b)
            data = template.format(**values)
            expression = STEPS[j].format(**{name:de(value) for name,value in values.items()},
                                         skonto='0,98' if c<=100 else '1',
                                         sets=(a+4)//5)
            why = f'{method}.\n{expression} = {de(x)} {unit}.'
            if i<2:
                add(key+'Z',units[tag],'number',2,f'{data}\n{questions[i]}',str(x),why,unit,0,pattern='calculate-model')
            def decision(code,question,answer,wrong,explain,feedback):
                if code!={4:'S',6:'V'}.get(i):
                    return
                choices=[answer]+wrong
                assert len(set(choices))==4 and len(feedback)==4
                add(key+code,units[tag],'single',3,data+'\n'+question,answer,why+' '+explain,
                    choices=choices,groups=[[answer,answer.split(' ')[0]]],pattern='calculate-'+code,
                    option_feedback=feedback)
            # Retain exactly the same random draws for the legacy exercise IDs.
            delta=rng.randint(2,min(x-1,39))
            y=x+rng.choice([-1,1])*delta
            sign='über' if x>y else 'unter'
            high,low=max(x,y),min(x,y)
            decision('S',questions[2].format(y=de(y)),
                     de(delta),[de(delta+1),de(delta-1),de(x+y)],f'Der Istwert liegt {de(delta)} {"Prozentpunkte" if unit=="%" else unit} {sign} dem Vergleichswert.',
                     [f'{de(high)} − {de(low)} = {de(delta)}. Die absolute Abweichung ist der Abstand ohne Vorzeichen.',
                      f'Um 1 zu hoch. {de(high)} − {de(low)} ergibt {de(delta)}.',
                      f'Um 1 zu niedrig. {de(high)} − {de(low)} ergibt {de(delta)}.',
                      f'Das ist die Summe beider Werte. Eine Abweichung ergibt sich aus der Differenz {de(high)} − {de(low)}.'])
            rng.choice([2,4,5,10])  # Retired division exercise. Keep the following RNG state stable.
            pct=rng.choice([10,20,25,30,40])
            direction=rng.choice([-1,1])
            updated=Fraction(x*(100+direction*pct),100)
            move,back=('steigen','sinken') if direction==1 else ('sinken','steigen')
            decision('V',questions[3].format(pct=pct,move=move),
                     de(updated),[de(x),de(Fraction(x*(100-direction*pct),100)),de(Fraction(x*pct,100))],
                     f'{de(x)} × {de(Fraction(100+direction*pct,100))} ergibt {de(updated)}.',
                     [f'{de(x)} × {de(Fraction(100+direction*pct,100))} = {de(updated)}.',
                      f'Das ist der bisherige Wert. Die geplante Veränderung um {pct} % fehlt noch.',
                      f'Hier lässt du den Wert {back} statt {move}.',
                      f'Das ist nur der Änderungsbetrag von {pct} %, nicht der neue Planwert.'])


def couple_task(add,tag,module,concepts,overlaps,couples,i):
    """Two answers that belong together, such as assets and liabilities. The wrong options are a couple as well,
    so recognising a couple is not enough: the clues decide which one is meant."""
    names=[concept[0][0] for concept in concepts]
    couple=couples[names[i]]
    solution=[names.index(term) for term in couple.terms]
    clash=overlaps.get(tag,set())
    fits=lambda k:k not in solution and not any(frozenset((k,s)) in clash for s in solution)
    others=[pair for pair in dict.fromkeys(c.terms for c in couples.values()) if all(fits(names.index(t)) for t in pair)]
    rng=random.Random(f'{tag}-{i}-couple')
    second=i!=min(solution)
    if others:
        # Both tasks of a couple stand against different couples where the topic has enough of them.
        rest=[names.index(t) for t in others[(min(solution)+second)%len(others)]]
    else:
        rest=rng.sample([k for k in range(12) if fits(k)],2)
    order=solution+rest
    assert len(set(order))==4,(tag,i)
    first,last=(concepts[k][0] for k in solution)
    add(f'{tag}-X{i}',module,'multi',3,couple.prompt(int(second)),
        first[0]+' · '+last[0],'\n\n'.join(term_feedback(concepts[k]) for k in solution),
        choices=[names[k] for k in order],groups=[first,last],
        pattern='pair-example',option_feedback=[term_feedback(concepts[k], example=False) for k in order])


def transfer(add,tag,module,concepts,authored,overlaps,scenes,couples,gapped=()):
    # Per workplace concept: one task on its couple (X), an authored transfer case where one
    # exists (Y) and one answer without options (H, U or a hand-written gap). Definitions come from G.
    names=[concept[0][0] for concept in concepts]
    paired=set()
    for i,(aliases,meaning,case) in enumerate(concepts):
        rng=random.Random(f'{tag}-{i}')
        target,other,wrong,spare=[i]+rng.sample([k for k in range(12) if k!=i],3)
        # No option of the transfer case may overlap its solution.
        other,=clean(tag,overlaps,[target],[other],f'{tag}-{i}-partner',taken=[wrong,spare])
        if tuple(sorted((i,other))) in paired:
            fresh=[k for k in range(12) if k not in (i,other,wrong,spare) and tuple(sorted((i,k))) not in paired
                   and frozenset((i,k)) not in overlaps.get(tag,set())]
            other=random.Random(f'{tag}-{i}-repartner').choice(fresh)
        wrong,spare=clean(tag,overlaps,[target,other],[wrong,spare],f'{tag}-{i}-clean')
        order=[target,other,wrong,spare]
        assert len(set(order))==4
        paired.add(tuple(sorted((i,other))))
        labels=[names[k] for k in order]
        scene=scenes[aliases[0]]
        distractor=names[wrong]
        couple_task(add,tag,module,concepts,overlaps,couples,i)
        code=f'{tag}-Y{i}'
        # Only hand-written transfer cases. Generated rewordings would repeat the definition item G.
        prompt=authored.pop(code, None)
        if prompt:
            add(code,module,'single',2,prompt,aliases[0],term_feedback(concepts[i]),choices=labels,groups=[aliases],
                pattern='transfer',option_feedback=[term_feedback(concepts[k], example=False) for k in order])
        if i in gapped:
            assert not scene.written and not scene.contrast, (tag, i)
        elif i%2==0:
            assert scene.written.count('___') == 1 and not scene.contrast, (tag,i)
            mentions_answer = any(alias.casefold() in case.casefold() for alias in aliases if len(alias) > 3)
            # Keep the existing scheduler buckets independent of editorial changes.
            form = 'gap-case' if not mentions_answer and not case.endswith('?') else 'gap'
            add(f'{tag}-H{i}',module,'term',2,scene.written,
                aliases[0],term_feedback(concepts[i]),aliases=aliases,pattern=form)
        else:
            assert scene.contrast == distractor and scene.written, (tag,i,distractor)
            add(f'{tag}-U{i}',module,'text',3,scene.written,
                f'{aliases[0]} trifft zu, denn es geht um „{meaning}“. {distractor} steht für „{concepts[wrong][1]}“.',
                why='Nenne beide Fachbegriffe und erläutere, welche Rolle sie im jeweiligen Zusammenhang spielen.',
                groups=[aliases,concepts[wrong][0]],pattern='correct-term')


def tenders(add, units, source):
    """18 dossiers, with independently checkable cost and utility comparisons."""
    assert len(source) == 18
    labels = list("ABCD")
    for idx, row in enumerate(source):
        tag, title, mandatory, left, right, word, a, b, c, d, query, e, f, g, h, gap, key, brief, model, check, requirement, concept = row.split('|')
        module = units[tag]
        prefix = f'E{idx:02}'
        rng = random.Random(prefix)
        months = [12, 24, 36][idx % 3]
        weight = [3, 4, 6, 7][idx % 4]
        while True:
            # One low price without the required feature, one attractive short-term offer.
            data = [(rng.randrange(2, 27)*50, rng.randrange(3, 30)*10,
                     rng.randrange(2, 11), rng.randrange(2, 11)) for _ in labels]
            total = [start + pay * months for start, pay, _, _ in data]
            points = [x*weight + y*(10-weight) for _, _, x, y in data]
            if any(len(set(vals)) < 4 for vals in (total, points, [r[1] for r in data])):
                continue
            excluded = total.index(min(total))
            valid = [i for i in range(4) if i != excluded]
            best = min(valid, key=total.__getitem__)
            quality = max(valid, key=points.__getitem__)
            cheap = min(valid, key=lambda i: data[i][1])
            if best != quality and cheap != best:
                break

        def offer(i):
            fee, pay, x, y = data[i]
            return f'{labels[i]}  ·  {fee} €  ·  {pay} €  ·  {x} / {y}  ·  '+('nein' if i == excluded else 'ja')

        common = (f'Anlage · {title} · {months} Monate netto.\nEinmalig · monatlich · {left} / {right} (0–10 Punkte) · {mandatory} (Pflicht)\n'
                  + '\n'.join(offer(i) for i in range(4)))
        def choice(k, question, target, reason, choices=labels, level=2, feedback=()):
            values = list(choices)
            answer = values[target]
            variations = [answer, 'Angebot '+answer] if values == labels else [answer]
            add(prefix+str(k), module, 'single', level, question if k < 6 else title+' · '+question, answer, reason, choices=values, groups=[variations],
                option_feedback=feedback)

        def per_offer(note):
            # One sentence per offer; the excluded offer always names the missing mandatory feature.
            return [f'Angebot {labels[i]} bietet „{mandatory}“ nicht an und scheidet aus.' if i == excluded else note(i)
                    for i in range(4)]
        fees = lambda i: f'{data[i][0]} € + {months} × {data[i][1]} € = {total[i]} €'
        score = lambda i: f'{data[i][2]} × {weight} + {data[i][3]} × {10-weight} = {points[i]}, also {de(Fraction(points[i],10))} Punkte'

        # Tasks can appear separately, so every decision includes all relevant constraints.
        def decision(*requests):
            return requests[idx % len(requests)] + '\n\n' + common

        weights = f'{left} zählt zu {weight*10} %, {right} zu {100-weight*10} %.'
        choice(0, requirement + ' ' + decision(
            'Welches Angebot musst du deshalb aussortieren?',
            'Welcher Anbieter verfehlt diese Mindestanforderung?',
            'Welches Angebot darf der Einkauf gar nicht erst in die Preiswertung aufnehmen?',
            'Bei wem fehlt diese zwingend benötigte Funktion?',
            'Welches Angebot kommt deshalb trotz seines Preises nicht infrage?',
            'Welche Offerte scheidet schon bei der fachlichen Vorprüfung aus?'),
               excluded, f'Nur {labels[excluded]} bietet „{mandatory}“ nicht an. Günstige Kosten gleichen dieses Ausschlusskriterium nicht aus.', level=1,
               feedback=per_offer(lambda i: f'Angebot {labels[i]} erfüllt „{mandatory}“ und bleibt im Vergleich.'))
        choice(1, decision(
            'Die Einrichtung wird separat finanziert. Welche zulässige Lösung belastet das laufende Monatsbudget am wenigsten?',
            'Für die laufenden Ausgaben zählt nur die Monatsrate. Welcher Anbieter erfüllt die Pflicht und verlangt dafür am wenigsten?',
            'Die Startgebühr ist bereits gedeckt. Wo ist der monatliche Preis unter den geeigneten Angeboten am niedrigsten?',
            'Vergleiche nur die wiederkehrenden Zahlungen. Wer erfüllt die Mindestanforderung zum kleinsten Monatsbetrag?',
            'Welche Lösung mit der Pflichtfunktion hat die günstigste Monatsrate, wenn du den Einmalbetrag ausklammerst?',
            'Wer bietet den niedrigsten monatlichen Tarif? Beachte die Pflichtfunktion und lass einmalige Kosten außer Ansatz.'),
               cheap, f'{labels[cheap]} kostet {data[cheap][1]} € monatlich. Einmalige Kosten sind hier bewusst ausgeklammert.',
               feedback=per_offer(lambda i: f'{labels[i]} kostet {data[i][1]} € monatlich'+(', der niedrigste Monatspreis.' if i == cheap else f', mehr als {labels[cheap]} mit {data[cheap][1]} €.')))
        choice(2, decision(
            f'Für die nächsten {months} Monate soll der Einkauf die Gesamtausgaben minimieren. Wer erfüllt die Pflicht zum günstigsten Gesamtpreis?',
            'Die Buchhaltung berücksichtigt auch die einmalige Gebühr. Welches geeignete Angebot kostet bis Vertragsende am wenigsten?',
            'Du planst die Ausgaben von der Einrichtung bis zur letzten Rate. Mit welchem zulässigen Angebot sparst du insgesamt am meisten?',
            f'Für welches Angebot mit Pflichtfunktion ist die Summe aus Startbetrag und {months} Monatsraten am kleinsten?',
            'Der Einkauf entscheidet nach Gesamtkosten. Welcher Anbieter erfüllt die Vorgabe über die volle Laufzeit am günstigsten?',
            'Ein kleiner Monatspreis kann mit einer hohen Startgebühr einhergehen. Welches zulässige Angebot ist über alle Monate insgesamt am günstigsten?'),
               best, 'Einmalbetrag + Laufzeit × Monatsbetrag. '+', '.join(f'{labels[i]} = {total[i]} €' for i in valid)+'.', level=3,
               feedback=per_offer(lambda i: f'{labels[i]}: {fees(i)}'+(', das günstigste zulässige Angebot.' if i == best else '.')))
        choice(3, decision(
            f'{weights} Welches Angebot mit der Pflichtfunktion erzielt den höchsten gewichteten Punktwert?',
            f'Die Fachabteilung vergibt den Zuschlag allein nach Qualität. {weights} Wer gewinnt nach der Pflichtprüfung?',
            f'Werte nur die Angebote mit Pflichtfunktion. {weights} Bei wem ist der Nutzwert am höchsten?',
            f'Welcher geeignete Anbieter führt die Qualitätsrangliste an? {weights} Die Kosten spielen hier keine Rolle.',
            f'Der Preisvergleich folgt später. {weights} Welche zulässige Lösung hat den größten Nutzwert?',
            f'Ermittle den Sieger der Nutzwertanalyse unter den Anbietern mit Pflichtfunktion. {weights}'),
               quality, 'Gewichte mit Punkten multiplizieren und addieren. '+', '.join(f'{labels[i]} = {de(Fraction(points[i],10))}' for i in valid)+'.', level=3,
               feedback=per_offer(lambda i: f'{labels[i]}: {score(i)}'+(', der höchste Nutzwert.' if i == quality else '.')))
        saving = total[quality]-total[best]
        assert saving == data[quality][0]-data[best][0]+sum(data[quality][1]-data[best][1] for _ in range(months))
        preferred, cheapest = labels[quality], labels[best]
        add(prefix+'4', module, 'number', 3, decision(
            f'Die Leitung bevorzugt {preferred}. Wie viel Euro mehr musst du über die gesamte Laufzeit gegenüber {cheapest} einplanen, einschließlich der Einrichtung?',
            f'Bei einem Wechsel von {preferred} zu {cheapest} vor Vertragsabschluss sinken die Gesamtkosten. Wie viel Euro spart der Betrieb?',
            f'Der Einkauf vergleicht {preferred} mit {cheapest}. Berechne den Aufpreis für {preferred} in Euro über alle {months} Monate inklusive Startgebühr.',
            f'Das Budget deckt genau die Gesamtkosten von {cheapest}. Wie viel Euro fehlen für {preferred} über die volle Vertragsdauer?',
            f'Für {preferred} brauchst du eine Nachbewilligung. Um wie viel Euro übersteigen die Gesamtkosten das bisher geplante Angebot {cheapest}?',
            f'Welche Summe in Euro bleibt übrig, wenn du für die volle Laufzeit {cheapest} bestellst, aber den Gesamtpreis von {preferred} eingeplant hast?'),
            str(saving), f'Einmalbetrag plus {months} Monatsraten je Angebot. Differenz = {total[quality]} − {total[best]} = {saving} €.', '€')
        limit = total[best]+saving//2
        allowed = [i for i in valid if total[i] <= limit]
        pick = max(allowed, key=points.__getitem__)
        choice(5, decision(
            f'Für Einrichtung und alle Raten stehen {limit} € bereit. {weights} Welches Angebot mit Pflichtfunktion erreicht im Budget die meisten Punkte?',
            f'Streiche Angebote ohne Pflichtfunktion oder mit Gesamtkosten über {limit} €. {weights} Wer liegt beim Nutzwert vorn?',
            f'Die Leitung bewilligt höchstens {limit} € für den ganzen Vertrag. Welcher zulässige Anbieter bietet dafür den höchsten Nutzwert? {weights}',
            f'Der Gesamtpreis darf {limit} € nicht übersteigen. {weights} Welche Lösung erfüllt die Pflicht und erzielt innerhalb der Kostengrenze den höchsten Punktwert?',
            f'Beachte die Mindestanforderung und das Gesamtbudget von {limit} €. Für welche Lösung spricht dann die Nutzwertanalyse? {weights}',
            f'{weights} Wer erzielt unter den Anbietern mit Pflichtfunktion das beste Ergebnis, wenn alle Zahlungen zusammen höchstens {limit} € betragen dürfen?'),
               pick, 'Nach Pflicht- und Budgetprüfung bleiben '+', '.join(f'{labels[i]} mit {total[i]} € und {de(Fraction(points[i],10))} Punkten' for i in allowed)+'.',level=3,
               feedback=per_offer(lambda i: f'{labels[i]} liegt mit {total[i]} € über dem Budget von {limit} €.' if i not in allowed else
                                  f'{labels[i]} liegt mit {total[i]} € im Budget und erreicht {de(Fraction(points[i],10))} Punkte'+(', den höchsten Wert im Budget.' if i == pick else '.')))
        choice(6, concept, 0, f'{a} bezeichnet hier „{word}“.', [a,b,c,d],1)
        choice(7, query, 0, f'Die passende Bezeichnung im Projekt „{title}“ lautet {e}.', [e,f,g,h])
        aliases = [key, key.replace('-',' '), key.replace('-','')]
        aliases += {'Text':['String','Zeichenkette','VARCHAR'], 'Ist-Prozess':['Istzustand'],
                    'Lieferzeit':['Lieferdauer'], 'Soll-Ergebnis':['Sollwert','erwartete Ergebnis']}.get(key,[])
        add(prefix+'8', module, 'term', 2, title+' · '+gap, key, gap.replace('___',key), aliases=list(dict.fromkeys(aliases)))
        add(prefix+'9', module, 'text', 3, title+' · '+brief, model, groups=[[term] for term in check.split('~')])
