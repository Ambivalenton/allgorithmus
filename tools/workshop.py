"""Applied workplace cases. Data, scenario, question and independent constraints travel together."""
import random
from fractions import Fraction

from wording import concept_prompt, term_feedback
from overlaps import clean


def de(n):
    return f'{float(n):,.2f}'.removesuffix('.00').translate(str.maketrans(',.', '.,'))


def cases():
    # Fields: module, unit, data, requested quantity, exact calculation, reasoning, independent check.
    return [
        ('C02','€','{a} Scanner à {b} € netto. Nur Geräte erhalten 10 % Rabatt. Lieferung einmalig {c} €.',
         'Gesamtpreis netto',lambda a,b,c:a*b*9//10+c,'Gerätepreis × 0,90 + einmalige Fracht',lambda a,b,c,x:10*(x-c)==9*a*b),
        ('C08','%','Umsatz {u} €, Gewinn {v} €, Rücklagen {c} €.',
         'Umsatzrentabilität',lambda a,b,c:a,'Gewinn ÷ Umsatz × 100',lambda a,b,c,x:x*b*100==a*b*100),
        ('C06','Stück','Fixkosten {u} €, Verkaufspreis {d} €, variable Kosten {b} € pro Stück.',
         'Absatz an der Gewinnschwelle',lambda a,b,c:b*5,'Fixkosten ÷ (Preis − variable Stückkosten)',lambda a,b,c,x:x*(b+20-b)==b*100),
        ('C03','Stück','Tagesverbrauch {a} Stück, Lieferzeit {s} Tage und eiserne Reserve {c} Stück.',
         'Meldebestand',lambda a,b,c:a*(c//10)+c,'Tagesverbrauch × Lieferzeit + Reserve',lambda a,b,c,x:(x-c)*10==a*c),
        ('C07','€','Leasing über {a} Monate für monatlich {b} € und einmalig {c} €. Sonst keine Kosten.',
         'Gesamtaufwand',lambda a,b,c:a*b+c,'Monatsrate × Monate + Sonderzahlung',lambda a,b,c,x:(x-c)//a==b and (x-c)%a==0),
        ('A04','€','{a} Personen teilen {s} Geräte. Pro Person und Monat fallen {b} € an.',
         'Lizenzkosten für 12 Monate',lambda a,b,c:12*a*b,'Nutzerzahl × Monatspreis × 12',lambda a,b,c,x:x//12==a*b and x%12==0),
        ('A01','kWh','{a} Rechner mit je {b} W laufen an 200 Tagen je 5 Stunden. Danach sind sie aus.',
         'gesamter Energiebedarf',lambda a,b,c:a*b,'Watt × Anzahl × 1.000 Stunden ÷ 1.000',lambda a,b,c,x:x*1000==a*200*5*b),
        ('A06','s','Dateigröße {v} MB, effektive Rate {b} Mbit/s. Dezimale Einheiten. Keine Zusatzzeiten.',
         'Übertragungsdauer',lambda a,b,c:8*a,'MB × 8 ÷ Mbit/s',lambda a,b,c,x:x*b==8*a*b),
        ('A10','GB','Vollsicherung mit {u} GB. Danach {s} inkrementelle Sicherungen mit je {a} GB. Kein Überschreiben.',
         'belegter Speicher',lambda a,b,c:b*100+c//10*a,'Vollsicherung + alle Änderungsmengen',lambda a,b,c,x:(x-100*b)*10==c*a),
        ('A07','Adressen','Ein Standort hat {a} belegte Adressen inklusive Gateway in einem üblichen IPv4-LAN /26.',
         'freie Hostadressen',lambda a,b,c:62-a,'64 Adressen abzüglich Netz, Broadcast und belegter Hosts',lambda a,b,c,x:x+a+2==64),
        ('A05','Minuten','Reaktionsfrist {b} Minuten. Seit Eingang vergingen {a} Minuten. Keine Pausen.',
         'verbleibende Reaktionszeit',lambda a,b,c:b-a,'Frist abzüglich vergangener Minuten',lambda a,b,c,x:x+a==b),
        ('B02','Minuten','Früher {d} Minuten pro Fall, jetzt {b} Minuten. Heute {a} Fälle.',
         'heutige Zeitersparnis',lambda a,b,c:a*20,'Zeitdifferenz je Fall × Anzahl',lambda a,b,c,x:x+b*a==(b+20)*a),
        ('B05','%','Von {u} importierten Zeilen sind {v} fehlerhaft. Alle Zeilen wurden geprüft.',
         'Fehlerquote',lambda a,b,c:a,'Fehler ÷ geprüfte Zeilen × 100',lambda a,b,c,x:x*(b*100)==a*b*100),
        ('B07','Zeilen','{a} Kunden haben je {s} Aufträge. Weitere {b} Kunden haben keinen. Kunden LEFT JOIN Auftrag auf Kunden-ID ohne Gruppierung.',
         'Länge der Ergebnistabelle',lambda a,b,c:a*(c//10)+b,'Je Auftrag eine Zeile und eine je Kunde ohne Auftrag',lambda a,b,c,x:10*(x-b)==a*c),
        ('B10','€','{a} Filialen melden je {b} € und eine weitere meldet {c} €. Es fehlen keine Filialen.',
         'Gesamterlös',lambda a,b,c:a*b+c,'Menge × gleicher Erlös + zusätzlicher Standort',lambda a,b,c,x:x-c==a*b),
        ('B11','€','{a} aktive Abos zu je {b} € im Monat. Einmalige Einrichtung {c} € je Kunde.',
         'monatlich wiederkehrender Umsatz',lambda a,b,c:a*b,'Nur die laufenden Monatsentgelte berücksichtigen',lambda a,b,c,x:x==sum([b]*a)),
        ('B13','%','Aus {u} Einladungen entstehen {v} vollständige Antworten. Die Befragung lief {s} Tage.',
         'Rücklaufquote vollständiger Antworten',lambda a,b,c:a,'Vollständige Antworten ÷ Einladungen × 100',lambda a,b,c,x:x*100*b==100*a*b),
        ('D02','Tage','Planung {s} Tage. Danach parallel Entwicklung {b} und Datenpflege {a} Tage. Nach beiden folgt ein Testtag.',
         'kürzeste Projektdauer',lambda a,b,c:c//10+max(a,b)+1,'Planung + längerer paralleler Pfad + Test',lambda a,b,c,x:x==max(a+c//10+1,b+c//10+1)),
        ('D01','€','{a} Stunden externe Beratung zu je {b} € netto. Einmalige Lizenzgebühr {c} € netto.',
         'Projektbudget netto für beide Posten',lambda a,b,c:a*b+c,'Stunden × Stundensatz + feste Gebühr',lambda a,b,c,x:x-c==sum([b]*a)),
        ('D04','Fälle','Je {a} Testfälle in {s} Modulen. {b} weitere Integrationstests. Kein Fall wird doppelt gezählt.',
         'Umfang des Testplans',lambda a,b,c:a*c//10+b,'Modulzahl × Fälle je Modul + Integrationstests',lambda a,b,c,x:x==sum([a]*(c//10))+b),
        ('C05','€','Anschaffung {u} €, Restwert 0 €. Linear über fünf volle Jahre. Wartung {b} € monatlich.',
         'Buchwert nach zwei vollen Jahren',lambda a,b,c:60*b,'Nach zwei von fünf Jahren verbleiben drei Fünftel',lambda a,b,c,x:x+2*(100*b//5)==b*100),
        ('C09','€','Geplantes IT-Budget {u} €. Verbrauch {v} € und bereits verbindlich reserviert {c} € ohne Überschneidung.',
         'frei verfügbares Budget',lambda a,b,c:b*100-a*b-c,'Budget abzüglich verbrauchter und gebundener Beträge',lambda a,b,c,x:x+c+a*b==100*b),
        ('C01','€','Rechnungsbetrag netto {u} €. Vereinbart sind 2 % Skonto auf alles bei Zahlung binnen 10 Tagen. Zahlung an Tag {s}.',
         'Überweisung netto',lambda a,b,c:b*(98 if c<=100 else 100),'Bei fristgerechter Zahlung 98 %, sonst 100 % des Nettobetrags',lambda a,b,c,x:100*b-x==(2*b if c//10<=10 else 0)),
        ('C10','Minuten','Wartungsfenster {b} Minuten. Vorprüfung {a} Minuten und Rollout {s} Minuten. Danach startet die Abnahme.',
         'Restzeit für die Abnahme',lambda a,b,c:b-a-c//10,'Fenster minus beide bereits verplanten Abschnitte',lambda a,b,c,x:x+a+c//10==b),
        ('A02','€','An {a} Arbeitsplätzen sollen je zwei Monitore zu {b} € und ein Arm zu {c} € verbaut werden. Alle Preise netto.',
         'Gesamtpreis netto',lambda a,b,c:a*(2*b+c),'Arbeitsplätze × (zwei Monitore + ein Arm)',lambda a,b,c,x:x-a*c==2*a*b),
        ('A03','Minuten','Rollout von {a} Clients in parallelen Gruppen bis maximal 5 Geräte. Jede Gruppe läuft {b} Minuten, auch unvollständig.',
         'Dauer des Rollouts',lambda a,b,c:((a+4)//5)*b,'Gruppen aufrunden und mit Dauer multiplizieren',lambda a,b,c,x:x%b==0 and (x//b-1)*5<a<=x//b*5),
        ('B08','Datensätze','Aus {u} Stammsätzen werden {a} Doppelungen entfernt. Anschließend kommen {b} neue, eindeutige Sätze hinzu.',
         'bereinigter Endbestand',lambda a,b,c:100*b-a+b,'Ausgangsbestand − entfernte Sätze + neue Sätze',lambda a,b,c,x:x+a==101*b),
        ('A14','Beziehungen','Ein Schulungssystem verbindet {a} Mitarbeiter mit je {s} verschiedenen Kursen. Eine Zeile je Teilnahme.',
         'Zeilenzahl der Zuordnungstabelle',lambda a,b,c:a*c//10,'Mitarbeiterzahl × belegte Kurse je Person',lambda a,b,c,x:10*x==a*c),
        ('B04','Aufträge','Das ERP empfängt {a} Aufträge je Stunde. Pro Stunde werden {s} abgeschlossen. Betrachtet werden {b} Stunden ab leerer Warteschlange.',
         'offener Bestand am Ende',lambda a,b,c:(a-c//10)*b,'Zugang je Stunde abzüglich Abschlüsse, mal Stunden',lambda a,b,c,x:x+b*c//10==b*a),
        ('C05','€','Ein Betrieb hat {u} € Vermögen und {v} € Schulden. Die Zahl der Beschäftigten liegt bei {s}.',
         'Eigenkapital',lambda a,b,c:b*(100-a),'Vermögen abzüglich Fremdkapital',lambda a,b,c,x:x+a*b==100*b),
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

CALC_ORDERS = (
    'Welches Ergebnis erhältst du für „{label}“? Rechne in {unit}.',
    'Rechne „{label}“ aus und gib den Wert in {unit} an.',
    'Welche Zahl trägst du für „{label}“ in die Übersicht ein? Einheit: {unit}.',
    'Für die Entscheidung fehlt „{label}“. Ermittle den Wert in {unit}.',
    'Ermittle anhand der Angaben „{label}“. Gesucht ist ein Wert in {unit}.',
    'Wie hoch ist der Wert für „{label}“ in {unit}?',
)


def workshop(add, units):
    # The same case id ties solution steps together for the scheduler and held-out evaluation.
    for j,(tag,unit,template,label,calculate,method,verify) in enumerate(cases()):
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
            order = CALC_ORDERS[(j*3+i)%len(CALC_ORDERS)].format(label=label,unit=unit)
            if i<2:
                add(key+'Z',units[tag],'number',2,f'{data}\n{order}',str(x),why,unit,0,pattern='calculate-model')
            def decision(code,question,answer,wrong,explain,feedback):
                if code!={4:'S',6:'V'}.get(i):
                    return
                choices=[answer]+wrong
                assert len(set(choices))==4 and len(feedback)==4
                add(key+code,units[tag],'single',3,data+'\n'+question,answer,why+' '+explain,
                    choices=choices,groups=[[answer,answer.split(' ')[0]]],pattern='calculate-'+code,
                    option_feedback=feedback)
            # Compare a target, audit a second team's calculation and distribute capacity.
            delta=rng.randint(2,min(x-1,39))
            y=x+rng.choice([-1,1])*delta
            sign='über' if x>y else 'unter'
            difference='Prozentpunkten' if unit=='%' else unit
            high,low=max(x,y),min(x,y)
            decision('S',f'Vergleiche „{label}“ mit {de(y)} {unit}. Wie groß ist die absolute Abweichung in {difference}?',
                     de(delta),[de(delta+1),de(delta-1),de(x+y)],f'Der Istwert liegt {de(delta)} {"Prozentpunkte" if unit=="%" else unit} {sign} dem Vergleichswert.',
                     [f'{de(high)} − {de(low)} = {de(delta)}. Die absolute Abweichung ist der Abstand ohne Vorzeichen.',
                      f'Um 1 zu hoch. {de(high)} − {de(low)} ergibt {de(delta)}.',
                      f'Um 1 zu niedrig. {de(high)} − {de(low)} ergibt {de(delta)}.',
                      f'Das ist die Summe beider Werte. Eine Abweichung ergibt sich aus der Differenz {de(high)} − {de(low)}.'])
            factor=rng.choice([2,4,5,10])
            if unit=='%':
                q=f'Der Vergleichswert für „{label}“ beträgt {factor} %. Gib das Verhältnis Istwert zu Vergleichswert als Faktor an.'
            else:
                q=f'Für einen rechnerischen Vergleich wird „{label}“ durch {factor} geteilt. Welcher Wert in {unit} ergibt sich? Runde bei Bedarf auf zwei Nachkommastellen.'
            share=Fraction(x,factor)
            decision('T',q,de(share),[de(share+1),de(share-1),de(x*factor)],
                     f'{de(x)} ÷ {factor} = {de(share)}.',
                     [f'{de(x)} ÷ {factor} = {de(share)}.',
                      f'Um 1 zu hoch. {de(x)} ÷ {factor} ergibt {de(share)}.',
                      f'Um 1 zu niedrig. {de(x)} ÷ {factor} ergibt {de(share)}.',
                      f'Hier wurde mit {factor} multipliziert statt geteilt.'])
            pct=rng.choice([10,20,25,30,40])
            direction=rng.choice([-1,1])
            updated=Fraction(x*(100+direction*pct),100)
            move,back=('steigen','sinken') if direction==1 else ('sinken','steigen')
            decision('V',f'Im Folgezeitraum soll „{label}“ relativ um {pct} % {move}. Welcher Planwert ergibt sich in {unit}? Gib den rechnerischen Wert an.',
                     de(updated),[de(x),de(Fraction(x*(100-direction*pct),100)),de(Fraction(x*pct,100))],
                     f'{de(x)} × {de(Fraction(100+direction*pct,100))} ergibt {de(updated)}.',
                     [f'{de(x)} × {de(Fraction(100+direction*pct,100))} = {de(updated)}.',
                      f'Das ist der bisherige Wert. Die geplante Veränderung um {pct} % fehlt noch.',
                      f'Hier lässt du den Wert {back} statt {move}.',
                      f'Das ist nur der Änderungsbetrag von {pct} %, nicht der neue Planwert.'])


def transfer(add,tag,module,concepts,authored,overlaps,gapped=()):
    # Per workplace concept: one pair of practice cases (X), an authored transfer case where one
    # exists (Y) and one answer without options (H, U or a hand-written gap). Definitions come from G.
    paired=set()
    for i,(aliases,meaning,case) in enumerate(concepts):
        rng=random.Random(f'{tag}-{i}')
        target,other,wrong,spare=[i]+rng.sample([k for k in range(12) if k!=i],3)
        # Y asks for the target alone, X for target and partner: no option may overlap a solution.
        other,=clean(tag,overlaps,[target],[other],f'{tag}-{i}-partner',taken=[wrong,spare])
        if tuple(sorted((i,other))) in paired:
            # The reverse pair would ask the same two terms again. Pick a partner not yet paired with i.
            fresh=[k for k in range(12) if k not in (i,other,wrong,spare) and tuple(sorted((i,k))) not in paired
                   and frozenset((i,k)) not in overlaps.get(tag,set())]
            other=random.Random(f'{tag}-{i}-repartner').choice(fresh)
        wrong,spare=clean(tag,overlaps,[target,other],[wrong,spare],f'{tag}-{i}-clean')
        order=[target,other,wrong,spare]
        assert len(set(order))==4
        labels=[concepts[k][0][0] for k in order]
        b,ex,story=concepts[other]
        distractor=concepts[wrong][0][0]
        why = '\n\n'.join(term_feedback(concepts[k]) for k in (i, other))
        if len(case+story)>310: raise ValueError(tag)
        pair=tuple(sorted((i,other)))
        assert pair not in paired, (tag, i)
        paired.add(pair)
        add(f'{tag}-X{i}',module,'multi',3,concept_prompt('pair-example', tag, i, case, story),
            aliases[0]+' · '+b[0],why,choices=labels,groups=[aliases,b],
            pattern='pair-example',option_feedback=[term_feedback(concepts[k], example=False) for k in order])
        code=f'{tag}-Y{i}'
        # Only hand-written transfer cases. Generated rewordings would repeat the definition item G.
        prompt=authored.pop(code, None)
        if prompt:
            add(code,module,'single',2,prompt,aliases[0],term_feedback(concepts[i]),choices=labels,groups=[aliases],
                pattern='transfer',option_feedback=[term_feedback(concepts[k], example=False) for k in order])
        if i in gapped:
            pass  # A hand-written gap sentence already asks for this term without options.
        elif i%2==0:
            mentions_answer = any(alias.casefold() in case.casefold() for alias in aliases if len(alias) > 3)
            # With the case as context the gap does not repeat the definition item G word for word.
            form = 'gap-case' if not mentions_answer and not case.endswith('?') else 'gap'
            add(f'{tag}-H{i}',module,'term',2,concept_prompt(form,tag,i,meaning,case),
                aliases[0],term_feedback(concepts[i]),aliases=aliases,pattern=form)
        else:
            intro = random.Random(f'{tag}-{i}-open').choice((
                f'„{case}“ Im Protokoll steht dazu „{distractor}“. Korrigiere den Eintrag und erkläre beide Begriffe.',
                f'{case} Jemand ordnet den Fall „{distractor}“ zu. Gib die passende Bezeichnung an und grenze sie von diesem Vorschlag ab.',
                f'Prüfe den Vorschlag „{distractor}“ für den folgenden Fall. {case} Begründe deine Korrektur mit beiden Bedeutungen.',
                f'{case} Was würdest du im Team erklären, wenn der Fall als „{distractor}“ bezeichnet wird? Nenne und erläutere beide Begriffe.',
            ))
            add(f'{tag}-U{i}',module,'text',3,intro,
                f'{aliases[0]} trifft zu, denn es geht um „{meaning}“. {distractor} steht für „{concepts[wrong][1]}“.',
                why='Erkläre das entscheidende Merkmal des Falls und prüfe, ob es zum vorgeschlagenen Begriff passt.',
                groups=[aliases,concepts[wrong][0]],pattern='correct-term')


def tenders(add, units, source):
    """18 dossiers, with independently checkable cost and utility comparisons."""
    assert len(source) == 18
    labels = list("ABCD")
    for idx, row in enumerate(source):
        tag, title, mandatory, left, right, word, a, b, c, d, query, e, f, g, h, gap, key, brief, model, check = row.split('|')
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
            add(prefix+str(k), module, 'single', level, title+' · '+question, answer, reason, choices=values, groups=[variations],
                option_feedback=feedback)

        def per_offer(note):
            # One sentence per offer; the excluded offer always names the missing mandatory feature.
            return [f'Angebot {labels[i]} bietet „{mandatory}“ nicht an und scheidet aus.' if i == excluded else note(i)
                    for i in range(4)]
        fees = lambda i: f'{data[i][0]} € + {months} × {data[i][1]} € = {total[i]} €'
        score = lambda i: f'{data[i][2]} × {weight} + {data[i][3]} × {10-weight} = {points[i]}, also {de(Fraction(points[i],10))} Punkte'

        choice(0, 'Welches Angebot scheitert an der Pflichtfunktion? Nenne den Buchstaben.\n\n'+common,
               excluded, f'Nur {labels[excluded]} bietet „{mandatory}“ nicht an. Günstige Kosten gleichen dieses Ausschlusskriterium nicht aus.', level=1,
               feedback=per_offer(lambda i: f'Angebot {labels[i]} erfüllt „{mandatory}“ und bleibt im Vergleich.'))
        choice(1, 'Bei welchem zulässigen Angebot ist allein der monatliche Preis am kleinsten?\n\n'+common,
               cheap, f'{labels[cheap]} kostet {data[cheap][1]} € monatlich. Einmalige Kosten sind hier bewusst ausgeklammert.',
               feedback=per_offer(lambda i: f'{labels[i]} kostet {data[i][1]} € monatlich'+(', der niedrigste Monatspreis.' if i == cheap else f', mehr als {labels[cheap]} mit {data[cheap][1]} €.')))
        choice(2, 'Welches zulässige Angebot kostet über die gesamte Laufzeit am wenigsten?\n\n'+common,
               best, 'Einmalbetrag + Laufzeit × Monatsbetrag. '+', '.join(f'{labels[i]} = {total[i]} €' for i in valid)+'.', level=3,
               feedback=per_offer(lambda i: f'{labels[i]}: {fees(i)}'+(', das günstigste zulässige Angebot.' if i == best else '.')))
        choice(3, f'Welches zulässige Angebot gewinnt nach Nutzwert? Gewichte {left} mit {weight*10} % und {right} mit {100-weight*10} %. Kosten bleiben außen vor.\n\n'+common,
               quality, 'Gewichte mit Punkten multiplizieren und addieren. '+', '.join(f'{labels[i]} = {de(Fraction(points[i],10))}' for i in valid)+'.', level=3,
               feedback=per_offer(lambda i: f'{labels[i]}: {score(i)}'+(', der höchste Nutzwert.' if i == quality else '.')))
        saving = total[quality]-total[best]
        assert saving == data[quality][0]-data[best][0]+sum(data[quality][1]-data[best][1] for _ in range(months))
        add(prefix+'4', module, 'number', 3, title+f' · Wie viel teurer ist {labels[quality]} als {labels[best]} insgesamt? Betrag in Euro.\n\n'+common,
            str(saving), f'Einmalbetrag plus {months} Monatsraten je Angebot. Differenz = {total[quality]} − {total[best]} = {saving} €.', '€')
        limit = total[best]+saving//2
        allowed = [i for i in valid if total[i] <= limit]
        pick = max(allowed, key=points.__getitem__)
        choice(5, f'Budget {limit} € für die volle Laufzeit. Welches zulässige Angebot im Budget hat den höchsten Nutzwert bei {weight*10} % für {left} und {100-weight*10} % für {right}?\n\n'+common,
               pick, 'Nach Pflicht- und Budgetprüfung bleiben '+', '.join(f'{labels[i]} mit {total[i]} € und {de(Fraction(points[i],10))} Punkten' for i in allowed)+'.',level=3,
               feedback=per_offer(lambda i: f'{labels[i]} liegt mit {total[i]} € über dem Budget von {limit} €.' if i not in allowed else
                                  f'{labels[i]} liegt mit {total[i]} € im Budget und erreicht {de(Fraction(points[i],10))} Punkte'+(', den höchsten Wert im Budget.' if i == pick else '.')))
        choice(6, 'Gesucht ist ein Fachbegriff. '+word+'.', 0, f'{a} bezeichnet hier „{word}“.', [a,b,c,d],1)
        choice(7, query, 0, f'Die passende Bezeichnung im Projekt „{title}“ lautet {e}.', [e,f,g,h])
        aliases = [key, key.replace('-',' '), key.replace('-','')]
        aliases += {'Text':['String','Zeichenkette','VARCHAR'], 'Ist-Prozess':['Istzustand'],
                    'Lieferzeit':['Lieferdauer'], 'Soll-Ergebnis':['Sollwert','erwartete Ergebnis']}.get(key,[])
        add(prefix+'8', module, 'term', 2, title+' · '+gap, key, gap.replace('___',key), aliases=list(dict.fromkeys(aliases)))
        add(prefix+'9', module, 'text', 3, title+' · '+brief, model, groups=[[term] for term in check.split('~')])
