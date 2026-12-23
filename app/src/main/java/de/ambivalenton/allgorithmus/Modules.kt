package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable

/** Six families, recognisable by the shape of their emblem and on the rail by their storage medium. */
enum class Family(val title:String) {
    ENERGY("Farbe"), FOCUS("Multiplikator +"), MULTIPLIER("Multiplikator ×"),
    ECONOMY("Funken"), RULE("Spielregeln"), GROWTH("Wachstum")
}
enum class Rarity(val title:String,val weight:Int) { COMMON("Gewöhnlich",70), RARE("Selten",25), EPIC("Episch",5), LEGENDARY("Legendär",2) }

/** A learning achievement that unlocks a module or a pilot. [field] 0 counts all fields. */
data class Unlock(val text:String,val field:Int=0,val correct:Int=0,val wins:Int=0,val system:Int=0,val runs:Int=0,val seen:Int=0,
                  val typed:Int=0,val days:Int=0)

/** Every module has one sentence of effect and a short, exam-oriented definition of its term. */
data class ModuleDef(val key:String,val name:String,val rarity:Rarity,val family:Family,val price:Int,val effect:String,val term:String,
                     val unlock:Unlock?=null)

private fun m(key:String,name:String,rarity:Rarity,family:Family,price:Int,effect:String,term:String,unlock:Unlock?=null)=
    ModuleDef(key,name,rarity,family,price,effect,term,unlock)

val catalog=listOf(
    m("paragrafenreiter","Fünfmal Warum",Rarity.COMMON,Family.ENERGY,5,"Ab Schwierigkeit 2: +40 Farbe","5-Why-Methode: So lange „Warum?“ fragen, bis die eigentliche Ursache gefunden ist."),
    m("taschenrechner","Taschenrechner",Rarity.COMMON,Family.ENERGY,4,"Rechnen oder erste richtige Antwort im Kampf: +35 Farbe","In der Prüfung zählt auch der Rechenweg: notieren, Einheit angeben, sinnvoll runden."),
    m("glossar","Glossar",Rarity.COMMON,Family.ENERGY,4,"+10 Farbe. Bei Lücke: +30.","Ein Glossar erklärt Fachbegriffe einheitlich und gehört in jede Projektdokumentation."),
    m("zehnfinger","Zehnfingersystem",Rarity.COMMON,Family.ENERGY,4,"+8 Farbe. Beim Eintippen: +40.","Wer Antworten selbst formuliert, merkt sie sich besser als beim bloßen Ankreuzen."),
    m("checkliste","Checkliste",Rarity.COMMON,Family.ENERGY,4,"Mehrfachwahl oder ab der zweiten richtigen Antwort im Kampf: +35 Farbe","Checklisten sichern Vollständigkeit, etwa bei Abnahme oder Übergabeprotokoll."),
    m("lastenheft","Lastenheft",Rarity.COMMON,Family.ENERGY,5,"+20 Farbe. Zusammen mit Pflichtenheft: +60.","Das Lastenheft beschreibt die Anforderungen des Auftraggebers: was und wofür."),
    m("deckungsbeitrag","Deckungsbeitrag",Rarity.COMMON,Family.ENERGY,5,"+5 Farbe je Funken über 10, höchstens +100","Deckungsbeitrag = Erlös − variable Kosten. Er deckt zuerst die Fixkosten, der Rest ist Gewinn."),
    m("cache","Cache",Rarity.COMMON,Family.ENERGY,5,"Die Farbe der letzten richtigen Antwort kommt dazu","Ein Cache speichert häufig genutzte Daten zwischen, damit sie schneller da sind."),
    m("ergonomie","Ergonomie",Rarity.COMMON,Family.ENERGY,4,"+15 Farbe je übrigem Versuch","Ergonomie passt den Arbeitsplatz an den Menschen an, etwa Stuhlhöhe und Bildschirmabstand."),
    m("handbuch","Handbuch",Rarity.COMMON,Family.ENERGY,5,"+15 Farbe. Ab Schwierigkeit 3: +50.","Das Benutzerhandbuch erklärt Bedienung und Fehlerbehebung für die Anwender."),
    m("wetterballon","Brainstorming",Rarity.COMMON,Family.ENERGY,4,"+10 Farbe. Fragenhagel: +10 je richtige Antwort.","Beim Brainstorming sammelt man erst viele Ideen, ohne sie zu bewerten. Sortiert wird danach."),
    m("faktencheck","Faktencheck",Rarity.COMMON,Family.ENERGY,4,"+10 Farbe. Bei Wahr oder falsch: +60.","Wörter wie „immer“, „nie“ und „nur“ sind in Prüfungsaussagen oft ein Warnzeichen."),
    m("rgb","RGB",Rarity.COMMON,Family.ENERGY,5,"+20 Farbe je leuchtendem Planeten im System","Bildschirme mischen Farben aus rotem, grünem und blauem Licht (RGB). Gedruckt wird mit CMYK."),
    m("corporatedesign","Corporate Design",Rarity.COMMON,Family.ENERGY,4,"Frage aus dem Fach des Planeten: +35 Farbe","Corporate Design legt Logo, Farben und Schriften fest, damit ein Unternehmen überall gleich auftritt."),
    m("pufferzeit","Pufferzeit",Rarity.COMMON,Family.RULE,4,"Fragenhagel dauert 10 Sekunden länger","Pufferzeit: So lange darf sich ein Vorgang verzögern, ohne dass das Projekt später endet."),
    m("volumenlizenz","Volumenlizenz",Rarity.RARE,Family.ENERGY,7,"+10 Farbe je Modul","Eine Volumenlizenz gilt für viele Installationen und senkt den Preis pro Platz."),
    m("kaufvertrag","Kaufvertrag",Rarity.COMMON,Family.ENERGY,5,"Erste richtige Antwort im Kampf: +40 Farbe. Mit allen drei Verträgen: Multiplikator ×3.","Kaufvertrag (§ 433 BGB): Ware und Eigentum gegen Geld."),
    m("werkvertrag","Werkvertrag",Rarity.COMMON,Family.ENERGY,5,"Ohne Tipp: +20 Farbe. Mit allen drei Verträgen: Multiplikator ×3.","Werkvertrag (§ 631 BGB): Geschuldet ist ein fertiges Ergebnis, etwa eine lauffähige Software."),
    m("dienstvertrag","Dienstvertrag",Rarity.COMMON,Family.ENERGY,5,"Vor dem letzten Versuch: +20 Farbe. Mit allen drei Verträgen: Multiplikator ×3.","Dienstvertrag (§ 611 BGB): Geschuldet ist die Arbeit, nicht ein bestimmter Erfolg."),

    m("stapel","Stapelverarbeitung",Rarity.COMMON,Family.ENERGY,5,"Gleiche Fragenart in Folge richtig: +12 Farbe je Antwort","Stapelverarbeitung erledigt gesammelte Aufträge am Stück, etwa alle Lohnabrechnungen eines Monats."),
    m("reserve","Kapazitätsreserve",Rarity.COMMON,Family.ENERGY,4,"+6 Farbe je übrigem Tausch","Eine Kapazitätsreserve fängt unerwartete Lastspitzen ab."),

    m("primaerschluessel","Primärschlüssel",Rarity.COMMON,Family.FOCUS,5,"Erste richtige Antwort im Kampf: Multiplikator +3","Ein Primärschlüssel identifiziert jeden Datensatz einer Tabelle eindeutig."),
    m("changemanagement","Change Management",Rarity.COMMON,Family.FOCUS,5,"Andere Fragenart als beim letzten Versuch: Multiplikator +2","Change Management begleitet Veränderungen: informieren, beteiligen, schulen."),
    m("pflichtenheft","Pflichtenheft",Rarity.COMMON,Family.FOCUS,5,"Multiplikator +2. Zusammen mit Lastenheft: +5.","Das Pflichtenheft beschreibt die Umsetzung durch den Auftragnehmer: wie und womit."),
    m("nutzwertanalyse","Nutzwertanalyse",Rarity.RARE,Family.FOCUS,7,"Multiplikator +1. Bei deiner gewählten Fragenart: +5.","Nutzwertanalyse: Kriterien gewichten, Punkte vergeben, gewichtete Summen vergleichen."),
    m("kanban","Kanban",Rarity.RARE,Family.FOCUS,7,"Multiplikator +4, aber eine Handkarte weniger","Kanban begrenzt, wie viele Aufgaben gleichzeitig laufen. So werden Engpässe sichtbar."),
    m("fehlerkultur","Fehlerkultur",Rarity.RARE,Family.FOCUS,7,"Multiplikator +1. Nach einem Fehler oder bei Revanche: +6.","Eine offene Fehlerkultur nutzt Fehler als Lernchance, statt Schuld zu verteilen."),
    m("matrixorganisation","Matrixorganisation",Rarity.RARE,Family.FOCUS,7,"Letzte Antwort im Kampf war richtig: Multiplikator +4","In der Matrixorganisation haben Mitarbeitende zwei Vorgesetzte: Abteilung und Projekt."),
    m("ticketsystem","Ticketsystem",Rarity.COMMON,Family.FOCUS,5,"Multiplikator +1. Bei Fällig oder Schwachpunkt: +3.","Ein Ticketsystem erfasst, priorisiert und dokumentiert Serviceanfragen."),
    m("dailyscrum","Daily Scrum",Rarity.COMMON,Family.FOCUS,4,"Multiplikator +1 je Versuch im Kampf","Daily Scrum: täglich 15 Minuten zu Fortschritt, Plan und Hindernissen."),
    m("sla","SLA",Rarity.COMMON,Family.FOCUS,5,"Ab drei richtigen Antworten in Folge: Multiplikator +3","Ein Service Level Agreement legt messbare Leistungen fest, etwa Reaktionszeit und Verfügbarkeit."),
    m("farbtiefe","Farbtiefe",Rarity.RARE,Family.FOCUS,7,"Je Viertel Farbe im Planeten: Multiplikator +2","Die Farbtiefe sagt, wie viele Farben ein Bildpunkt haben kann: 24 Bit ergeben rund 16,7 Millionen."),
    m("vieraugen","Vier-Augen-Prinzip",Rarity.RARE,Family.FOCUS,7,"Jede zweite richtige Antwort im Kampf: Multiplikator +6","Beim Vier-Augen-Prinzip prüft und genehmigt eine zweite Person kritische Vorgänge."),
    m("stichprobe","Stichprobe",Rarity.COMMON,Family.FOCUS,4,"Multiplikator +0 bis +6, jedes Mal zufällig","Eine Stichprobe untersucht einen Teil und schließt daraus auf alle."),

    m("schnittstelle","Schnittstelle",Rarity.RARE,Family.MULTIPLIER,7,"Wechsel zwischen Antippen und Eintippen: Multiplikator ×2","Über eine Schnittstelle tauschen zwei Systeme Daten aus."),
    m("wiederanlauf","Wiederanlauf",Rarity.RARE,Family.MULTIPLIER,6,"Nach einem Fehler: Multiplikator ×2,5","Ein Wiederanlaufplan legt fest, welche Systeme nach einem Ausfall zuerst starten."),
    m("kritischerpfad","Kritischer Pfad",Rarity.RARE,Family.MULTIPLIER,8,"Letzter Versuch im Kampf: Multiplikator ×3","Auf dem kritischen Pfad gibt es keinen Puffer: Jede Verzögerung verschiebt das Projektende."),
    m("breakeven","Break-even",Rarity.RARE,Family.MULTIPLIER,8,"Planet halb voll: Multiplikator ×2","Am Break-even-Point decken die Erlöse genau alle Kosten. Danach beginnt der Gewinn."),
    m("pareto","Pareto",Rarity.RARE,Family.MULTIPLIER,8,"Dein stärkstes Modul wirkt doppelt, alle anderen 20 % schwächer","Pareto-Prinzip: Oft bewirken 20 Prozent der Ursachen 80 Prozent der Wirkung."),
    m("zweifaktor","Zwei-Faktor",Rarity.RARE,Family.MULTIPLIER,7,"Jede zweite richtige Antwort in Folge: Multiplikator ×2","Zwei verschiedene Nachweise beim Anmelden, etwa Passwort und Code auf dem Handy."),
    m("datensparsamkeit","Datensparsamkeit",Rarity.EPIC,Family.MULTIPLIER,10,"Je freiem Modulplatz: Multiplikator +100 %","Datenminimierung (Art. 5 DSGVO): nur Daten erheben, die man wirklich braucht.",
        Unlock("20 Fragen ohne Tipp richtig beantwortet",correct=20)),
    m("netzwerkeffekt","Netzwerkeffekt",Rarity.EPIC,Family.MULTIPLIER,10,"Je Modul ab dem vierten: Multiplikator ×1,25","Ein Dienst wird mit jeder weiteren Person wertvoller, etwa ein Messenger.",
        Unlock("10 Reisen begonnen",runs=10)),
    m("bigdata","Big Data",Rarity.EPIC,Family.MULTIPLIER,10,"Je 10 gespielte Karten: Multiplikator +10 %","Big Data sind sehr große, schnell wachsende und vielfältige Datenmengen.",
        Unlock("300 verschiedene Fragen gesehen",seen=300)),
    m("blockchain","Blockchain",Rarity.EPIC,Family.MULTIPLIER,10,"Je weiterer richtiger Antwort in Folge: Multiplikator +10 %","Eine Blockchain verkettet Datenblöcke. Nachträgliche Änderungen fallen sofort auf.",
        Unlock("Eine Reise gewonnen",wins=1)),
    m("digitalerzwilling","Digitaler Zwilling",Rarity.EPIC,Family.RULE,10,"Kopiert die Wirkung des letzten Moduls","Ein digitaler Zwilling ist das virtuelle Abbild einer echten Maschine mit Live-Daten.",
        Unlock("System 5 erreicht",system=5)),
    m("kiassistent","KI-Assistent",Rarity.EPIC,Family.MULTIPLIER,10,"Schwere Frage (Chance höchstens 60 %): Multiplikator ×3","KI kann Falsches überzeugend klingen lassen. Ergebnisse deshalb immer prüfen.",
        Unlock("30 Fragen ohne Tipp richtig beantwortet",correct=30)),

    m("skonto","Skonto",Rarity.COMMON,Family.ECONOMY,4,"Erster Einkauf in jedem Shop: 2 Funken billiger","Skonto ist ein Preisnachlass für Zahlung innerhalb einer kurzen Frist."),
    m("zinseszins","Zinseszins",Rarity.RARE,Family.ECONOMY,7,"Nach jedem Sieg mit vollen Zinsen steigt die Zinsgrenze um 1","Beim Zinseszins werden auch die Zinsen verzinst. Das Kapital wächst immer schneller."),
    m("leasing","Leasing",Rarity.RARE,Family.ECONOMY,3,"Sofort ein seltenes Modul. Kostet sechs Kämpfe lang je 2 Funken.","Beim Leasing zahlt man Raten für die Nutzung. Eigentümer bleibt der Leasinggeber."),
    m("cloudabo","Cloud-Abo",Rarity.COMMON,Family.RULE,4,"Ein zusätzlicher Modulplatz. Kostet 1 Funken je Kampf.","Software as a Service: Software mieten statt kaufen."),
    m("makeorbuy","Make-or-Buy",Rarity.RARE,Family.ECONOMY,7,"Module selbst bauen: gratis, aber erst nach 2 Kämpfen aktiv. Kaufen kostet 3 Funken mehr.","Make-or-Buy: selbst herstellen oder einkaufen? Es zählen Kosten und Können."),
    m("tagesgeld","Tagesgeld",Rarity.COMMON,Family.ECONOMY,5,"+2 Funken nach jedem Kampf","Tagesgeld ist eine täglich verfügbare, verzinste Geldanlage."),
    m("mengenrabatt","Mengenrabatt",Rarity.COMMON,Family.ECONOMY,5,"Neu würfeln kostet 1 Funken weniger","Ein Mengenrabatt ist ein Preisnachlass ab einer bestimmten Abnahmemenge."),
    m("crowdfunding","Crowdfunding",Rarity.RARE,Family.ECONOMY,7,"+1 Funken je richtiger Antwort","Beim Crowdfunding finanzieren viele Menschen gemeinsam ein Vorhaben."),
    m("mahnwesen","Mahnwesen",Rarity.COMMON,Family.ECONOMY,4,"Revanche gelöst: +3 Funken","Das Mahnwesen erinnert Kunden an überfällige Rechnungen."),

    m("raid1","RAID 1",Rarity.EPIC,Family.RULE,10,"Kopiert die Wirkung des rechten Nachbarn","RAID 1 spiegelt Daten auf zwei Platten. Fällt eine aus, läuft die andere weiter.",
        Unlock("25 Fragen ohne Tipp richtig beantwortet",correct=25)),
    m("raid0","RAID 0",Rarity.EPIC,Family.RULE,10,"Beide Nachbarn wirken doppelt. Nach einem Fehler sind sie in diesem Kampf aus.","RAID 0 verteilt Daten auf mehrere Platten: schnell, aber ohne Sicherheit bei Ausfall.",
        Unlock("35 Fragen ohne Tipp richtig beantwortet",correct=35)),
    m("backup","Backup",Rarity.RARE,Family.RULE,7,"Rettet einmal ein Leben und ist dann verbraucht","3-2-1-Regel: drei Kopien, zwei verschiedene Medien, eine Kopie außer Haus."),
    m("firewall","Firewall",Rarity.RARE,Family.RULE,7,"Ein Fehler pro Kampf unterbricht deine Serie nicht","Eine Firewall filtert Datenverkehr nach festgelegten Regeln."),
    m("ping","Ping",Rarity.COMMON,Family.RULE,3,"Schwere Frage (Chance höchstens 60 %): +45 Farbe","Der Befehl ping prüft, ob ein Gerät im Netz erreichbar ist und wie schnell es antwortet."),
    m("loadbalancer","Load Balancer",Rarity.RARE,Family.RULE,7,"+1 Tausch pro Kampf","Ein Load Balancer verteilt Anfragen auf mehrere Server."),
    m("ueberstunden","Überstunden",Rarity.RARE,Family.RULE,8,"+1 Versuch pro Kampf, aber alle Ziele 20 % höher","Das Arbeitszeitgesetz begrenzt Überstunden. Sie werden ausgeglichen oder bezahlt."),
    m("homeoffice","Homeoffice",Rarity.COMMON,Family.RULE,5,"+1 Handkarte","Mobiles Arbeiten braucht eine sichere Verbindung (VPN) und geschützte Geräte."),

    m("kaizen","Kaizen",Rarity.RARE,Family.GROWTH,7,"Je richtiger Antwort: dauerhaft +4 Farbe für diese Fragenart","Kaizen heißt: jeden Tag ein bisschen besser werden."),
    m("velocity","Velocity",Rarity.RARE,Family.GROWTH,7,"Planet in höchstens zwei Versuchen gefüllt: dauerhaft Multiplikator +1","Velocity zeigt, wie viel ein Scrum-Team pro Sprint schafft."),
    m("lessonslearned","Lessons Learned",Rarity.COMMON,Family.GROWTH,5,"Revanche gelöst: dauerhaft +3 Farbe","Lessons Learned: Erfahrungen am Projektende festhalten, damit das nächste Projekt besser läuft."),
    m("retrospektive","Retrospektive",Rarity.RARE,Family.GROWTH,7,"Kampf ohne Fehler: dauerhaft Multiplikator +1","In der Retrospektive bespricht das Team am Sprintende, wie es besser zusammenarbeitet."),
    m("wissensdatenbank","Wissensdatenbank",Rarity.COMMON,Family.GROWTH,5,"Neue Frage richtig: dauerhaft +3 Farbe","Eine Wissensdatenbank sammelt Lösungen, damit niemand zweimal danach sucht."),
    m("ausbilderin","Ausbilderin",Rarity.RARE,Family.GROWTH,7,"Schwachpunkt richtig: dauerhaft Multiplikator +1","Die Ausbilderin vermittelt die Inhalte des Ausbildungsrahmenplans."),
    m("zertifikat","Zertifikat",Rarity.RARE,Family.GROWTH,8,"Sonne geweckt: Eine zufällige Fragenart steigt eine Stufe auf","Zertifikate belegen geprüftes Können, etwa ISO 27001 für Informationssicherheit."),

    m("pruefungsfieber","Taktfrequenz",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Multiplikator × Systemnummer, mindestens ×2","Die Taktfrequenz sagt, wie viele Takte ein Prozessor pro Sekunde schafft. 1 GHz ist eine Milliarde."),
    m("adakern","Ada-Kern",Rarity.LEGENDARY,Family.FOCUS,15,"Multiplikator +5 je Modul","Ada Lovelace veröffentlichte 1843 das erste Programm für eine Rechenmaschine."),
    m("pruefungsamt","Quelltext",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Beim Eintippen: Multiplikator ×3","Quelltext ist für Menschen lesbar. Ein Compiler übersetzt ihn in Maschinensprache."),
    m("mehrkern","Mehrkernprozessor",Rarity.LEGENDARY,Family.RULE,15,"Alle anderen Module wirken doppelt","Mehrere Rechenkerne bearbeiten Aufgaben gleichzeitig. Das hilft nur, wenn sich die Arbeit aufteilen lässt."),
    m("rekursion","Rekursion",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Multiplikator × richtige Antworten in Folge","Rekursion: Eine Funktion ruft sich selbst auf, bis eine Abbruchbedingung erfüllt ist."),
    m("quantencomputer","Quantencomputer",Rarity.LEGENDARY,Family.RULE,15,"Gleicht Farbe und Multiplikator aus: Beide werden zum Mittelwert","Ein Qubit kann 0 und 1 zugleich sein. Für manche Aufgaben sind Quantencomputer dadurch viel schneller."),
    m("kaltstart","Kaltstart",Rarity.LEGENDARY,Family.MULTIPLIER,15,"Erste richtige Antwort im Kampf: Multiplikator ×10","Kaltstart: Ein System fährt aus dem ausgeschalteten Zustand hoch. Beim Warmstart läuft es schon."),
    m("hochverfuegbar","Hochverfügbarkeit",Rarity.LEGENDARY,Family.RULE,15,"Die erste Niederlage in jedem System kostet kein Leben","Hochverfügbar heißt meist mindestens 99,99 %: höchstens rund 53 Minuten Ausfall im Jahr."),
    m("monopol","Monopol",Rarity.LEGENDARY,Family.ECONOMY,15,"Alles im Shop kostet 1 Funken","Beim Monopol gibt es nur einen Anbieter. Er kann den Preis weitgehend selbst bestimmen."),
    m("opensource","Open Source",Rarity.LEGENDARY,Family.GROWTH,15,"Je richtiger Antwort: Ein zufälliges Modul steigt eine Stufe auf","Bei Open Source ist der Quelltext frei zugänglich. Die Lizenz regelt, was man damit darf.")
)
val moduleByKey=catalog.associateBy { it.key }

/** The name as shown in the game: "Taschenrechner-Modul", "Kritischer-Pfad-Modul". */
val ModuleDef.label get()=name.replace(' ','-')+"-Modul"

val contracts=setOf("kaufvertrag","werkvertrag","dienstvertrag")

enum class Rule(val title:String,val text:String,val intent:String) {
    AUDIT("Auditorin","Jeder Fehler kostet ein Viertel deiner Punkte in diesem Kampf.","Sorgfältig prüfen statt raten"),
    CONTROLLER("Controller","Nur Rechnen. Das Ziel ist 50 % höher.","Kalkulation sicher beherrschen"),
    PROJECT("Projektleitung","Du spielst immer die linke Karte. Kein Tausch.","Planen statt Ausweichen"),
    FIREWALL("Firewall","Die Antworten erscheinen erst nach drei Sekunden.","Erst erinnern, dann wiedererkennen"),
    PRIVACY("Datenschützerin","Funken-Module sind in diesem Kampf aus.","Abhängigkeiten im Aufbau lösen"),
    LEGACY("Legacy-Server","Höchstens vier Handkarten, kein Bonus für drei Fächer.","Mit Einschränkungen arbeiten"),
    CLIENT("Kundin","Du beantwortest alle Fragen mit eigenen Worten.","Erklären und beraten"),
    COMMISSION("Prüfungskommission","Drei Freitext-Fragen zu einem Fall. Drei Versuche, kein Tausch.","Generalprobe für das Fachgespräch"),
    SINGULARITY("Singularität","Du tippst alle Antworten selbst. Das Ziel ist 20 % höher.","Wissen ohne Vorlage abrufen"),
    NOVA("Supernova","Multiplikator ×2, aber nur halb so viel Zeit.","Unter Zeitdruck sicher abrufen")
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
    CONVERTER("Umwandler","Eine Karte zum Antippen wird zu Eintippen. Das gibt mehr Punkte.",18,true),
    STAMP("Verstärker","Verdoppelt den Multiplikator einer Handkarte.",9,true),
    CAPSULE("Zeitkapsel","+1 Versuch in diesem Kampf",20,false),
    CRIB("Spickzettel","Zeigt einen Tipp. Die Karte gibt halbe Farbe.",21,true),
    COPIER("Kopierer","Gibt dir eine zweite Karte zum gleichen Thema.",14,true),
    LOOKUP("Nachschlagewerk","Zeigt die Erklärung schon vor der Frage.",22,true),
    CASEFILE("Fallakte","Tauscht deine Hand gegen einen Prüfungsfall. Multiplikator ×2.",16,false),
    STARCHART("Sternkarte","Eine zufällige Fragenart steigt eine Stufe auf.",19,false),
    SPARKS("Funkenregen","+6 Funken",15,false)
}

@Serializable enum class Voucher(val title:String,val text:String,val after:String?=null) {
    SWAP("Tauschbörse","+1 Tausch in jedem Kampf"),
    TURN("Doppelstunde","+1 Versuch in jedem Kampf","SWAP"),
    HAND("Großer Schreibtisch","+1 Handkarte"),
    TOOLBELT("Werkzeuggürtel","+1 Werkzeugplatz","HAND"),
    INTEREST("Festgeld","Bis zu 10 Funken Zinsen pro Kampf"),
    INTEREST2("Anleihe","Bis zu 20 Funken Zinsen pro Kampf","INTEREST"),
    SHELF("Zweites Regal","Ein Modul mehr im Shop"),
    DICE("Glückswürfel","Neu würfeln kostet 1 Funken weniger","SHELF"),
    REMATCH("Schnelle Revanche","Falsche Fragen kommen schon nach einem Kampf zurück"),
    AURORA("Polarlicht-Revanche","Revanche-Karten erhalten Polarlicht: Multiplikator ×1,5","REMATCH")
}

@Serializable enum class Signal(val title:String,val text:String,val glyph:Int) {
    FREE_MODULE("Gratismodul","Im nächsten Shop ist das erste Modul gratis.",12),
    AURORA("Polarlicht","Das nächste gekaufte Modul erhält Polarlicht: Multiplikator ×1,5.",8),
    STARDUST("Sternenstaub","Öffnet sofort ein Sternenpaket.",19),
    TOOLBOX("Werkzeugkiste","Öffnet sofort eine Werkzeugkiste.",14),
    DOUBLE_SHIFT("Doppelschicht","+1 Versuch im nächsten Kampf.",20),
    INVEST("Investition","Verdoppelt deine Funken. Höchstens +10.",11),
    RADIO("Funkspruch","Einmal gratis neu würfeln im nächsten Shop.",0)
}

/** What a moon pays for its game (see [reward]); which game it plays decides [moonSpec]. */
@Serializable enum class Moon(val title:String,val text:String) {
    STATION("Station","Bringt ein Leben zurück."),
    FOUND("Fundbüro","Bringt Funken."),
    LAB("Labor","Bringt eine Sternkarte."),
    ECHO("Echo","Zwei falsche Fragen kommen schon im nächsten Kampf zurück."),
    WORKSHOP("Werkstatt","Veredelt ein Modul."),
    RUSH("Eile","Funken für jede richtige Antwort.")
}

@Serializable enum class PackKind(val title:String,val text:String,val price:Int) {
    STARS("Sternenpaket","Wähle 1 von 3 Sternkarten.",4),
    TOOLS("Werkzeugkiste","Wähle 1 von 3 Werkzeugen.",4),
    MODULES("Modulpaket","Wähle 1 von 3 Modulen.",6)
}
