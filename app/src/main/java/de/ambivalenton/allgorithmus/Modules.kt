package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable

/** Six families, recognisable by the shape of their emblem and on the rail by their storage medium. */
enum class Family(val title:String) {
    ENERGY("Energie"), FOCUS("Multiplikator +"), MULTIPLIER("Multiplikator ×"),
    ECONOMY("Wirtschaft"), RULE("Regelbrecher"), GROWTH("Wachstum")
}
enum class Rarity(val title:String,val weight:Int) { COMMON("Gewöhnlich",70), RARE("Selten",25), EPIC("Episch",5), LEGENDARY("Legendär",0) }

/** A learning achievement that unlocks a module or a pilot. [field] 0 counts all fields. */
data class Unlock(val text:String,val field:Int=0,val correct:Int=0,val wins:Int=0,val system:Int=0,val runs:Int=0,val seen:Int=0,
                  val typed:Int=0,val days:Int=0)

/** Every module has one sentence of effect and a short, exam-oriented definition of its term. */
data class ModuleDef(val key:String,val name:String,val rarity:Rarity,val family:Family,val price:Int,val effect:String,val term:String,
                     val unlock:Unlock?=null)

private fun m(key:String,name:String,rarity:Rarity,family:Family,price:Int,effect:String,term:String,unlock:Unlock?=null)=
    ModuleDef(key,name,rarity,family,price,effect,term,unlock)

val catalog=listOf(
    m("paragrafenreiter","Paragrafenreiter",Rarity.COMMON,Family.ENERGY,5,"Ohne Tipp +40 Energie ab Niveau 2 oder bei Freitext","Begründen im Gutachtenstil: Rechtsgrundlage nennen, Sachverhalt prüfen, Ergebnis ziehen."),
    m("taschenrechner","Taschenrechner",Rarity.COMMON,Family.ENERGY,4,"Erster Treffer im Kampf oder Rechenkarte +35 Energie","Kalkulieren wie in der Prüfung: Rechenweg notieren, Einheit angeben, sinnvoll runden."),
    m("glossar","Glossar",Rarity.COMMON,Family.ENERGY,4,"+10 Energie, bei Lücken insgesamt +30","Ein Glossar erklärt Fachbegriffe einheitlich und gehört in jede Projektdokumentation."),
    m("zehnfinger","Zehnfingersystem",Rarity.COMMON,Family.ENERGY,4,"Ohne Antwortvorgaben +40 Energie, sonst +8","Freies Erinnern ohne Vorgaben festigt Wissen stärker als bloßes Wiedererkennen."),
    m("checkliste","Checkliste",Rarity.COMMON,Family.ENERGY,4,"Ab dem zweiten Treffer im Kampf oder bei Mehrfachwahl +35 Energie","Checklisten sichern Vollständigkeit, etwa bei Abnahme oder Übergabeprotokoll."),
    m("lastenheft","Lastenheft",Rarity.COMMON,Family.ENERGY,5,"+20 Energie, mit Pflichtenheft-Modul +60","Das Lastenheft beschreibt die Anforderungen des Auftraggebers: was und wofür."),
    m("deckungsbeitrag","Deckungsbeitrag",Rarity.COMMON,Family.ENERGY,5,"+5 Energie pro Funke von 11 bis 30, danach +1 pro Funke","Deckungsbeitrag = Erlös − variable Kosten. Er trägt die Fixkosten und danach den Gewinn."),
    m("cache","Cache",Rarity.COMMON,Family.ENERGY,5,"Grundenergie der letzten richtigen Antwort kommt dazu","Ein Cache hält zuletzt genutzte Daten bereit und beschleunigt so den Zugriff."),
    m("ergonomie","Ergonomie",Rarity.COMMON,Family.ENERGY,4,"+15 Energie je übrigem Zug","Ergonomie richtet den Bildschirmarbeitsplatz nach Arbeitsstättenverordnung gesund ein."),
    m("handbuch","Handbuch",Rarity.COMMON,Family.ENERGY,5,"+15 Energie, ab Niveau 3 insgesamt +50","Das Benutzerhandbuch erklärt Bedienung und Fehlerbehebung für die Anwender."),
    m("volumenlizenz","Volumenlizenz",Rarity.RARE,Family.ENERGY,7,"+10 Energie je Modul an Bord","Volumenlizenzen decken viele Installationen ab und senken den Preis pro Platz."),
    m("kaufvertrag","Kaufvertrag",Rarity.COMMON,Family.ENERGY,5,"Erster Treffer oder Freitext +20 Energie · alle drei Verträge zusammen ×3","Kaufvertrag (§ 433 BGB): Übergabe und Eigentum der Sache gegen den Kaufpreis."),
    m("werkvertrag","Werkvertrag",Rarity.COMMON,Family.ENERGY,5,"Ohne Tipp oder Freitext +20 Energie · alle drei Verträge zusammen ×3","Werkvertrag (§ 631 BGB): geschuldet ist der Erfolg, zum Beispiel eine fertige Software."),
    m("dienstvertrag","Dienstvertrag",Rarity.COMMON,Family.ENERGY,5,"Vor dem letzten Zug oder Freitext +20 Energie · alle drei Verträge zusammen ×3","Dienstvertrag (§ 611 BGB): geschuldet ist die Tätigkeit, nicht ein bestimmter Erfolg."),

    m("stapel","Stapelverarbeitung",Rarity.COMMON,Family.ENERGY,5,"+12 Energie je Treffer desselben Formats in Folge, einschließlich dieser Karte","Stapelverarbeitung führt gesammelte Aufträge gemeinsam aus, etwa die Lohnabrechnungen eines Monats."),
    m("reserve","Kapazitätsreserve",Rarity.COMMON,Family.ENERGY,4,"+6 Energie je ungenutztem Tausch","Eine Kapazitätsreserve lässt Spielraum für unerwartete Lastspitzen."),

    m("primaerschluessel","Primärschlüssel",Rarity.COMMON,Family.FOCUS,5,"Erster Treffer im Kampf +3 Multiplikator","Ein Primärschlüssel identifiziert jeden Datensatz einer Tabelle eindeutig."),
    m("changemanagement","Change Management",Rarity.COMMON,Family.FOCUS,5,"Anderes Format als im letzten Zug: Multiplikator +2","Change Management begleitet Veränderungen: informieren, beteiligen, schulen."),
    m("pflichtenheft","Pflichtenheft",Rarity.COMMON,Family.FOCUS,5,"Multiplikator +2, mit Lastenheft-Modul +5","Das Pflichtenheft beschreibt die Umsetzung durch den Auftragnehmer: wie und womit."),
    m("nutzwertanalyse","Nutzwertanalyse",Rarity.RARE,Family.FOCUS,7,"Gewählter Aufgabentyp +4 Multiplikator, sonst +1","Nutzwertanalyse: Kriterien gewichten, Alternativen bewerten, gewichtete Summen vergleichen."),
    m("kanban","Kanban",Rarity.RARE,Family.FOCUS,7,"Eine Handkarte weniger, jede Karte: Multiplikator +4","Kanban begrenzt die Arbeit in Bearbeitung (WIP-Limit) und macht Engpässe sichtbar."),
    m("fehlerkultur","Fehlerkultur",Rarity.RARE,Family.FOCUS,7,"Nach einem Fehler +3 Multiplikator, bei Revanche stattdessen +6","Eine offene Fehlerkultur nutzt Fehler als Lernchance, statt Schuld zu verteilen."),
    m("matrixorganisation","Matrixorganisation",Rarity.RARE,Family.FOCUS,7,"Nach einem richtigen Zug erneut richtig +3 Multiplikator","In der Matrixorganisation berichten Mitarbeitende an Linie und Projekt zugleich."),
    m("ticketsystem","Ticketsystem",Rarity.COMMON,Family.FOCUS,5,"Fällige Karte oder Lernfokus +3 Multiplikator, sonst +1","Ein Ticketsystem erfasst, priorisiert und dokumentiert Serviceanfragen."),
    m("dailyscrum","Daily Scrum",Rarity.COMMON,Family.FOCUS,4,"+1 Multiplikator je bisherigem Zug im Kampf","Daily Scrum: täglich 15 Minuten zu Fortschritt, Plan und Hindernissen."),
    m("sla","SLA",Rarity.COMMON,Family.FOCUS,5,"Ab Serie 3: Multiplikator +3","Ein Service Level Agreement legt messbare Leistungen wie Verfügbarkeit und Reaktionszeiten fest."),
    m("vieraugen","Vier-Augen-Prinzip",Rarity.RARE,Family.FOCUS,7,"Jeder zweite Treffer im Kampf +4 Multiplikator","Beim Vier-Augen-Prinzip prüft und genehmigt eine zweite Person kritische Vorgänge."),
    m("stichprobe","Stichprobe",Rarity.COMMON,Family.FOCUS,4,"Zufällig +0 bis +6 Multiplikator","Eine Stichprobe schließt von einer Teilmenge auf die Grundgesamtheit."),

    m("schnittstelle","Schnittstelle",Rarity.RARE,Family.MULTIPLIER,7,"×1,6 beim Wechsel zwischen Auswahl und eigener Eingabe nach einem Treffer im Kampf","Eine Schnittstelle legt fest, wie zwei Systeme Informationen austauschen."),
    m("wiederanlauf","Wiederanlauf",Rarity.RARE,Family.MULTIPLIER,6,"Direkt nach einer falschen Antwort im Kampf ×1,6","Ein Wiederanlaufplan legt fest, in welcher Reihenfolge Dienste nach einem Ausfall starten."),
    m("kritischerpfad","Kritischer Pfad",Rarity.RARE,Family.MULTIPLIER,8,"Letzter Zug: Multiplikator ×3","Der kritische Pfad hat keinen Puffer: Jede Verzögerung verschiebt das Projektende."),
    m("breakeven","Break-even",Rarity.RARE,Family.MULTIPLIER,8,"Ab halbem Ziel: Multiplikator ×2","Im Break-even-Point decken die Erlöse alle Kosten. Danach beginnt der Gewinn."),
    m("pareto","Pareto",Rarity.RARE,Family.MULTIPLIER,8,"Stärkstes Modul wirkt doppelt, alle anderen −20 %","Pareto-Prinzip: Oft bewirken 20 Prozent der Ursachen 80 Prozent der Wirkung."),
    m("zweifaktor","Zwei-Faktor",Rarity.RARE,Family.MULTIPLIER,7,"Jede zweite richtige Antwort der Serie: Multiplikator ×2","Zwei-Faktor-Authentisierung kombiniert zwei unabhängige Merkmale, etwa Wissen und Besitz."),
    m("datensparsamkeit","Datensparsamkeit",Rarity.EPIC,Family.MULTIPLIER,10,"Multiplikator ×(1 + freie Modulplätze)","Datenminimierung (Art. 5 DSGVO): nur Daten erheben, die für den Zweck nötig sind.",
        Unlock("20 verschiedene Aufgaben ohne Hilfe richtig gelöst",correct=20)),
    m("netzwerkeffekt","Netzwerkeffekt",Rarity.EPIC,Family.MULTIPLIER,10,"Multiplikator ×1,25 je Modul ab dem fünften","Beim Netzwerkeffekt wird ein Dienst mit jeder weiteren Nutzerin wertvoller.",
        Unlock("10 Reisen begonnen",runs=10)),
    m("bigdata","Big Data",Rarity.EPIC,Family.MULTIPLIER,10,"Multiplikator +10 % je 10 gespielte Karten im Lauf","Big Data: große, schnelle und vielfältige Datenmengen (Volume, Velocity, Variety).",
        Unlock("300 verschiedene Aufgaben gesehen",seen=300)),
    m("blockchain","Blockchain",Rarity.EPIC,Family.MULTIPLIER,10,"Multiplikator +10 % je weiterem Treffer ab Serie 2","Eine Blockchain verkettet Datenblöcke per Hashwert. Nachträgliche Änderungen fallen auf.",
        Unlock("Eine Reise gewonnen",wins=1)),
    m("digitalerzwilling","Digitaler Zwilling",Rarity.EPIC,Family.MULTIPLIER,10,"Kopiert den Punkte- und Funkenbonus des letzten anderen Moduls","Ein digitaler Zwilling bildet ein reales Objekt mit Live-Daten virtuell ab.",
        Unlock("System 5 erreicht",system=5)),
    m("kiassistent","KI-Assistent",Rarity.EPIC,Family.MULTIPLIER,10,"Erfolgsprognose bis 60 %: Multiplikator ×3","Generative KI kann halluzinieren. Ergebnisse immer fachlich prüfen und Quellen kontrollieren.",
        Unlock("30 verschiedene Aufgaben ohne Hilfe richtig gelöst",correct=30)),

    m("skonto","Skonto",Rarity.COMMON,Family.ECONOMY,4,"Erster Kauf nach einer Sonne kostet 3 weniger","Skonto ist ein Preisnachlass für Zahlung innerhalb einer kurzen Frist."),
    m("zinseszins","Zinseszins",Rarity.RARE,Family.ECONOMY,7,"Voller Zins nach einem Kampf: Zinsdeckel dauerhaft +1","Beim Zinseszins werden Zinsen mitverzinst. Das Kapital wächst exponentiell."),
    m("leasing","Leasing",Rarity.RARE,Family.ECONOMY,3,"Sofort ein seltenes Modul, 2 Funken je Kampf, nach 6 Kämpfen deins","Beim Leasing zahlt man Raten für die Nutzung. Eigentümer bleibt der Leasinggeber."),
    m("cloudabo","Cloud-Abo",Rarity.COMMON,Family.ECONOMY,4,"+2 Plätze, davon 1 fürs Abo. Kostet 1 Funken je Kampf.","Software as a Service: Nutzung gegen laufende Gebühr statt einmaligem Kauf."),
    m("makeorbuy","Make-or-Buy",Rarity.RARE,Family.ECONOMY,7,"Module 3 teurer kaufen oder gratis selbst bauen, dann erst nach 2 Kämpfen aktiv","Make-or-Buy entscheidet zwischen Eigenfertigung und Fremdbezug nach Kosten und Know-how."),
    m("tagesgeld","Tagesgeld",Rarity.COMMON,Family.ECONOMY,5,"+2 Funken nach jedem Kampf","Tagesgeld ist eine täglich verfügbare, verzinste Geldanlage."),
    m("mengenrabatt","Mengenrabatt",Rarity.COMMON,Family.ECONOMY,5,"Neu würfeln kostet 1 weniger","Ein Mengenrabatt ist ein Preisnachlass ab einer bestimmten Abnahmemenge."),
    m("crowdfunding","Crowdfunding",Rarity.RARE,Family.ECONOMY,7,"+1 Funke je richtiger Antwort","Beim Crowdfunding finanzieren viele Unterstützer gemeinsam ein Vorhaben."),
    m("mahnwesen","Mahnwesen",Rarity.COMMON,Family.ECONOMY,4,"Revanche richtig: +3 Funken","Das Mahnwesen fordert offene Posten nach Fälligkeit stufenweise ein."),

    m("raid1","RAID 1",Rarity.EPIC,Family.RULE,10,"Kopiert den Punkte- und Funkenbonus des rechten Nachbarn","RAID 1 spiegelt Daten auf zwei Platten. Fällt eine aus, läuft die andere weiter.",
        Unlock("25 verschiedene Aufgaben ohne Hilfe richtig gelöst",correct=25)),
    m("raid0","RAID 0",Rarity.EPIC,Family.RULE,10,"Nachbarn wirken doppelt, ein Fehler legt beide lahm","RAID 0 verteilt Daten im Striping auf mehrere Platten: schnell, aber ohne Redundanz.",
        Unlock("35 verschiedene Aufgaben ohne Hilfe richtig gelöst",correct=35)),
    m("backup","Backup",Rarity.RARE,Family.RULE,7,"Einmal: verfehltes Ziel kostet keine Hülle","3-2-1-Regel: drei Kopien, zwei verschiedene Medien, eine Kopie außer Haus."),
    m("firewall","Firewall",Rarity.RARE,Family.RULE,7,"Fängt pro Kampf einen Fehler ab: Die Serie bleibt","Eine Firewall filtert Datenverkehr nach festgelegten Regeln."),
    m("ping","Ping",Rarity.COMMON,Family.RULE,3,"Zeigt die Prognose an. Bei höchstens 60 % gibt es +25 Energie.","ping prüft per ICMP, ob ein Host erreichbar ist und wie lange die Antwort dauert."),
    m("loadbalancer","Load Balancer",Rarity.RARE,Family.RULE,7,"+1 Tausch pro Kampf","Ein Load Balancer verteilt eingehende Anfragen auf mehrere Server."),
    m("ueberstunden","Überstunden",Rarity.RARE,Family.RULE,8,"+1 Zug pro Kampf, Ziele +20 %","Überstunden begrenzt das Arbeitszeitgesetz. Sie werden ausgeglichen oder vergütet."),
    m("homeoffice","Homeoffice",Rarity.COMMON,Family.RULE,5,"+1 Handkarte","Mobiles Arbeiten braucht VPN, abgesicherte Geräte und klare Regeln."),

    m("kaizen","Kaizen",Rarity.RARE,Family.GROWTH,7,"Richtige Antwort: +2 Energie dauerhaft für ihr Format","Kaizen ist kontinuierliche Verbesserung in kleinen Schritten, etwa mit dem PDCA-Zyklus."),
    m("velocity","Velocity",Rarity.RARE,Family.GROWTH,7,"Sieg in höchstens zwei Zügen: Multiplikator +1 dauerhaft","Velocity misst die erledigten Story Points pro Sprint und hilft bei der Planung."),
    m("lessonslearned","Lessons Learned",Rarity.COMMON,Family.GROWTH,5,"Gelöste Revanche: +3 Energie dauerhaft","Lessons Learned sichern Erfahrungen am Projektende für künftige Projekte."),
    m("retrospektive","Retrospektive",Rarity.RARE,Family.GROWTH,7,"Kampf ohne Fehler: Multiplikator +1 dauerhaft","In der Retrospektive prüft das Team am Sprintende Zusammenarbeit und Prozesse."),
    m("wissensdatenbank","Wissensdatenbank",Rarity.COMMON,Family.GROWTH,5,"Neue Aufgabe richtig: +4 Energie dauerhaft","Eine Wissensdatenbank sammelt Lösungen, damit niemand denselben Fehler zweimal sucht."),
    m("ausbilderin","Ausbilderin",Rarity.RARE,Family.GROWTH,7,"Lernfokus richtig: Multiplikator +1 dauerhaft","Die Ausbilderin vermittelt alle Inhalte des Ausbildungsrahmenplans."),
    m("zertifikat","Zertifikat",Rarity.RARE,Family.GROWTH,8,"Nach jedem Sieg gegen eine Sonne: ein Format +1 Stufe","Zertifikate belegen geprüfte Kompetenzen, zum Beispiel nach ISO 27001."),

    m("pruefungsfieber","Prüfungsfieber",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Multiplikator × halbe Systemnummer, mindestens ×1","Lampenfieber lässt sich trainieren: Simulation unter Zeitdruck, klarer Plan, Pausen."),
    m("adakern","Ada-Kern",Rarity.LEGENDARY,Family.FOCUS,15,"Multiplikator +3 je Modul an Bord","Ada Lovelace veröffentlichte 1843 das erste Programm für eine Rechenmaschine."),
    m("pruefungsamt","Prüfungsamt",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Antwort ohne Optionen richtig: Multiplikator ×3","Der Prüfungsausschuss der IHK bewertet unabhängig und nach festen Kriterien.")
)
val moduleByKey=catalog.associateBy { it.key }

/** The name as shown in the game: "Taschenrechner-Modul", "Kritischer-Pfad-Modul". */
val ModuleDef.label get()=name.replace(' ','-')+"-Modul"

val contracts=setOf("kaufvertrag","werkvertrag","dienstvertrag")

enum class Rule(val title:String,val text:String,val intent:String) {
    AUDIT("Auditorin","Jede falsche Antwort kostet ein Viertel der Punkte, die du in diesem Kampf schon gesammelt hast.","Sorgfältig prüfen statt raten"),
    CONTROLLER("Controller","Nur Rechenkarten. Ziel ×1,5.","Kalkulation sicher beherrschen"),
    PROJECT("Projektleitung","Feste Reihenfolge: Du spielst immer die Karte ganz links. Kein Tausch.","Planen statt Ausweichen"),
    FIREWALL("Firewall","Antwortoptionen erscheinen erst nach drei Sekunden.","Erst erinnern, dann wiedererkennen"),
    PRIVACY("Datenschützerin","Wirtschaftsmodule schweigen in diesem Kampf.","Abhängigkeiten im Aufbau lösen"),
    LEGACY("Legacy-Server","Nur vier Handkarten und kein Mischungsbonus.","Mit Einschränkungen arbeiten"),
    CLIENT("Kundin","Jede Karte ist eine offene Antwort zum Fach des Rivalen.","Erklären und beraten"),
    COMMISSION("Prüfungskommission","Finale: drei offene Aufgaben zu einem Fall, drei Züge, kein Tausch.","Generalprobe für das Fachgespräch"),
    SINGULARITY("Singularität","Keine Antwortoptionen: Jede Karte wird frei beantwortet. Ziel ×1,2.","Wissen ohne Vorlage abrufen"),
    NOVA("Supernova","Multiplikator ×2 auf jede richtige Antwort, aber die Uhr läuft doppelt so schnell.","Unter Zeitdruck sicher abrufen")
}

data class Rival(val name:String,val topic:String,val module:String,val rule:Rule,val quote:String)
/** The 30 rivals keep their names, crests and themes. Each now brings one rule into the fight. */
val rivals=listOf(
    Rival("Graf Skonto","Angebotsvergleich","C02",Rule.CONTROLLER,"Zwei Prozent Skonto sind kein Trinkgeld, sondern Rendite!"),
    Rival("Wünschdirwas","Anforderungen","A15",Rule.CLIENT,"Ich will alles, sofort und kostenlos. Steht doch im Lastenheft!"),
    Rival("Docktor Wackelkontakt","Dockingstation","A02",Rule.LEGACY,"Hat es schon mal funktioniert? Dann liegt es am Kabel."),
    Rival("Lizenzkrake","Lizenzbedarf","A04",Rule.AUDIT,"Eine Lizenz pro Gerät, pro Nutzer, pro Kern – und eine für mich."),
    Rival("Sub-Netti","Subnetze","A07",Rule.CONTROLLER,"Ohne Subnetzmaske findest du nicht einmal den Ausgang."),
    Rival("Lord Latenz","Netzleistung","A06",Rule.FIREWALL,"Ich antworte, wann ich will. Paketverlust ist mein zweiter Vorname."),
    Rival("Ticketoni","Priorisierung","A05",Rule.CLIENT,"Alles ist Priorität 1. Besonders meine Tickets."),
    Rival("Doppelmoppel","Stammdaten","A14",Rule.LEGACY,"Zweimal gespeichert hält besser? Dreimal noch besser!"),
    Rival("Jochen Join","SQL-Verknüpfungen","B07",Rule.PROJECT,"Ohne passenden Schlüssel kein Treffer. Erst planen, dann verknüpfen!"),
    Rival("Gräfin NULL","Fehlende Werte","B07",Rule.AUDIT,"Ich bin nicht leer. Ich bin unbekannt."),
    Rival("Komma Kalle","CSV-Import","B09",Rule.LEGACY,"Semikolon, Komma, Tabulator – ich nehme, was ich will."),
    Rival("Schleifenheinz","Schreibtischtest","A12",Rule.PROJECT,"Noch eine Runde! Abbruchbedingung? Später."),
    Rival("Frau Freigabe","Rollen","A09",Rule.PRIVACY,"Ohne Rolle keine Rechte. Ohne Antrag keine Rolle."),
    Rival("Bilanzakrobatin","Bilanzierung","C05",Rule.AUDIT,"Aktiva links, Passiva rechts – und am Ende muss alles aufgehen!"),
    Rival("Rudi Rendite","Rentabilität","C08",Rule.CONTROLLER,"Gewinn durch Kapital mal hundert. Rechne schneller!"),
    Rival("Deckungsbeiträger","Gewinnschwelle","C06",Rule.CONTROLLER,"Erst die variablen Kosten, dann reden wir über Gewinn."),
    Rival("Abschreibär","Abschreibung","C05",Rule.CONTROLLER,"Nutzungsdauer drei Jahre, Restwert null. Grrr."),
    Rival("Leasingsirene","Leasingvergleich","C07",Rule.AUDIT,"Monatliche Raten klingen so schön … bis du die Summe rechnest."),
    Rival("Faximilian","Medienbrüche","B02",Rule.LEGACY,"Ausdrucken, unterschreiben, einscannen, faxen. Digital genug?"),
    Rival("Else ERP","Auftragsfluss","B04",Rule.PROJECT,"Vom Angebot bis zur Rechnung: ein System, eine Wahrheit."),
    Rival("Flaschenhals","Kapazität","B02",Rule.FIREWALL,"Der Durchsatz richtet sich nach mir, dem langsamsten Glied."),
    Rival("Käpt’n Kritischer Pfad","Netzplan","D02",Rule.PROJECT,"Kein Puffer, kein Erbarmen. Jeder Tag zählt!"),
    Rival("Frau Änderungswunsch","Änderungen","D01",Rule.CLIENT,"Nur eine kleine Änderung … am gesamten Konzept."),
    Rival("Abnahmegeist","Abnahmetest","D04",Rule.AUDIT,"Ohne Abnahmeprotokoll spuke ich ewig in deinem Projekt."),
    Rival("Abo-Kadabra","Erlösmodelle","B11",Rule.PRIVACY,"Einmal zahlen? Wie altmodisch. Abrakadabra, monatlich!"),
    Rival("Professor Stichprobe","Stichprobenauswahl","B13",Rule.FIREWALL,"Zehn Befragte reichen doch für eine repräsentative Studie, oder?"),
    Rival("Datenelster","Datensparsamkeit","A11",Rule.PRIVACY,"Ich sammle alles. Man weiß ja nie, wofür man es braucht."),
    Rival("Baron Backup","Wiederherstellung","A10",Rule.FIREWALL,"Ein Backup, das nie getestet wurde, ist nur eine Hoffnung."),
    Rival("Tarif Tanja","Vereinbarungen","W02",Rule.AUDIT,"Tarifvertrag schlägt Arbeitsvertrag – meistens."),
    Rival("Geschäftsführung","Fachgespräch","D05",Rule.CLIENT,"Überzeugen Sie mich in drei Sätzen."),
)
/** The commission and singularity have separate battle themes. */
val commission=Rival("Prüfungskommission","Fall mit Anlagen","D05",Rule.COMMISSION,"Wir prüfen fair. Begründen Sie Ihre Entscheidungen.")
const val COMMISSION_ID=30
/** The black hole at the centre of rare systems. */
val singularity=Rival("Singularität","Ereignishorizont","",Rule.SINGULARITY,"Hinter dem Ereignishorizont gibt es keine Auswahl mehr. Nur noch dich und dein Wissen.")
const val SINGULARITY_ID=31
fun rivalOf(id:Int)=when(id) { COMMISSION_ID->commission; SINGULARITY_ID->singularity; else->rivals.getOrNull(id) }
/** Early systems draw rivals whose module belongs to the AP1 learning fields. */
val earlyRivals=listOf(1,2,3,4,5,6,7,11,12,26,27)

@Serializable enum class Tool(val title:String,val text:String,val glyph:Int,val target:Boolean) {
    CONVERTER("Formatwandler","Macht aus einer Auswahlkarte eine getippte Karte: schwerer und wertvoller.",18,true),
    STAMP("Siegelstempel","Gibt einer Handkarte das Lernfokus-Siegel.",9,true),
    CAPSULE("Zeitkapsel","+1 Zug in diesem Kampf.",20,false),
    CRIB("Spickzettel","Zeigt einen Tipp. Die Energie der Karte halbiert sich.",21,true),
    COPIER("Kopierer","Kopiert eine Handkarte als neue Formulierung derselben Aufgabenfamilie.",14,true),
    LOOKUP("Nachschlagewerk","Zeigt die Erklärung vor der Frage. Die Karte zählt als „Neu“.",22,true),
    CASEFILE("Fallakte","Ersetzt die Hand durch einen Prüfungsfall mit Anlagen. Multiplikator ×2.",16,false),
    STARCHART("Sternkarte Zufall","Steigert ein zufälliges Format um eine Stufe.",19,false),
    SPARKS("Funkenregen","Sofort +6 Funken.",15,false)
}

@Serializable enum class Voucher(val title:String,val text:String,val after:String?=null) {
    SWAP("Tauschbörse","+1 Tausch in jedem Kampf"),
    TURN("Doppelstunde","+1 Zug in jedem Kampf","SWAP"),
    HAND("Großer Schreibtisch","+1 Handkarte"),
    TOOLBELT("Werkzeuggürtel","+1 Werkzeugplatz","HAND"),
    INTEREST("Festgeld","Zinsdeckel 10"),
    INTEREST2("Anleihe","Zinsdeckel 20","INTEREST"),
    SHELF("Zweites Regal","+1 Modul im Shop"),
    DICE("Glückswürfel","Neu würfeln kostet 1 weniger","SHELF"),
    REMATCH("Schnelle Revanche","Revanche schon nach einem Kampf"),
    AURORA("Polarlicht-Revanche","Revanche-Karten tragen die Polarlicht-Edition","REMATCH")
}

@Serializable enum class Signal(val title:String,val text:String,val glyph:Int) {
    FREE_MODULE("Gratismodul","Im nächsten Shop ist das erste Modul gratis.",12),
    AURORA("Polarlicht","Das nächste gekaufte Modul erhält die Polarlicht-Edition.",8),
    STARDUST("Sternenstaub","Öffnet sofort ein Sternenpaket.",19),
    TOOLBOX("Werkzeugkiste","Öffnet sofort eine Werkzeugkiste.",14),
    DOUBLE_SHIFT("Doppelschicht","Der nächste Kampf hat einen Zug mehr.",20),
    INVEST("Investition","Verdoppelt deine Funken, höchstens +10.",11),
    RADIO("Funkspruch","Im nächsten Shop würfelst du einmal gratis neu.",0)
}

/** What a moon pays for its game (see [reward]); which game it plays decides [moonSpec]. */
@Serializable enum class Moon(val title:String,val text:String) {
    STATION("Station","Repariert eine Hülle, auf höheren Stufen gibt es Funken dazu."),
    FOUND("Fundbüro","Bringt Funken, je schwerer, desto mehr."),
    LAB("Labor","Bringt eine Sternkarte, auf Stufe 3 zwei."),
    ECHO("Echo","Zwei offene Revanchen kommen schon im nächsten Kampf."),
    WORKSHOP("Werkstatt","Veredelt ein Modul, je schwerer, desto seltener die Veredelung."),
    RUSH("Eile","Funken für jede richtige Antwort.")
}

@Serializable enum class PackKind(val title:String,val text:String,val price:Int) {
    STARS("Sternenpaket","Eine von drei Sternkarten.",4),
    TOOLS("Werkzeugkiste","Eines von drei Werkzeugen.",4),
    MODULES("Modulpaket","Eines von drei Modulen, auch seltene.",6)
}
