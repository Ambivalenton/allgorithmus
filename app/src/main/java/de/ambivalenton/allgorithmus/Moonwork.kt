package de.ambivalenton.allgorithmus

import de.ambivalenton.allgorithmus.MoonGame.*
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

/*
 * The moon games: what each one trains, how hard it is and what it pays.
 *
 * Every game is short retrieval practice with immediate feedback, the most reliable way to make knowledge last
 * (practice testing and distributed practice, Dunlosky et al. 2013). Calculation types are mixed within a game
 * (interleaving), so the learner has to recognise which rule applies, as in the exam. The topics follow the AP1
 * exam catalog: subnetting, number systems, OSI, ports, transfer times, RAID, energy, costs, calculation schemes,
 * interest, depreciation and the rule of three.
 */

/** The moon games. [text] says in one line what the game trains. */
enum class MoonGame(val title:String,val text:String) {
    DOCK("Andocken","Verbinde Begriffe mit ihrer Bedeutung."),
    PAIRS("Paare finden","Decke Begriff und Bedeutung paarweise auf."),
    FORGE("Begriffsschmiede","Setze Fachbegriffe aus Buchstaben zusammen."),
    BLITZ("Blitzrunde","Passt die Bedeutung zum Begriff? Gegen die Uhr."),
    NUMBERS("Zahlensysteme","Binär, hexadezimal und oktal umrechnen."),
    SUBNET("IPv4-Subnetze","Masken, Präfixe, Hosts und Netzadressen."),
    IPV6("IPv6","Adressen kürzen, ausschreiben und Netze zählen."),
    OSI("OSI-Modell","Schichten ordnen und Beispiele zuordnen."),
    PORTS("Ports","Dienste ihren Standardports zuordnen."),
    DATA("Datenmengen","Einheiten, Übertragungszeiten und Bildgrößen."),
    RAID("RAID","Nutzbare Kapazität und Ausfallsicherheit."),
    POWER("Strom und Energie","Leistung, Verbrauch und Stromkosten."),
    LOGIC("Logikgatter","UND, ODER, XOR und NICHT auswerten."),
    FORMULA("Formel-Baukasten","Bausteine an die richtige Stelle der Formel setzen."),
    RULE3("Dreisatz","Proportional, antiproportional und zusammengesetzt."),
    PERCENT("Prozente","Rabatt, Skonto, Umsatzsteuer und Prozentpunkte."),
    TRADE("Kalkulation","Vom Listeneinkaufspreis bis zum Verkaufspreis."),
    INTEREST("Zinsen und AfA","Jahres- und Tageszinsen, lineare Abschreibung."),
    SORT("Einordnen","Beispiele der richtigen Gruppe zuordnen."),
    ORDER("Reihenfolge","Abläufe und Rangfolgen in Ordnung bringen."),
    CODE("Codewort","Errate das Fachwort mit fünf Buchstaben."),
    RACK("Wortwerft","Baue aus neun Buchstaben das beste Fachwort.")
}

/** A moon's game and its level from 1 (easy) to 3 (hard). */
data class MoonSpec(val game:MoonGame,val level:Int)

/** The games that fit a subject. Term games join every subject in [moonSpec]. */
internal fun gamesFor(subject:Subject?):List<MoonGame> = when(subject) {
    Subject.NETZWERKE->listOf(SUBNET,IPV6,OSI,PORTS,NUMBERS,DATA)
    Subject.ARBEITSPLATZ->listOf(DATA,RAID,POWER,NUMBERS,FORMULA,ORDER)
    Subject.SICHERHEIT->listOf(SORT,PORTS,RAID,LOGIC,OSI)
    Subject.SOFTWARE->listOf(LOGIC,NUMBERS,ORDER,FORMULA)
    Subject.DATENBANKEN->listOf(LOGIC,SORT,NUMBERS)
    Subject.DATENANALYSE->listOf(PERCENT,RULE3,FORMULA,DATA)
    Subject.BWL->listOf(TRADE,PERCENT,INTEREST,FORMULA,SORT,RULE3)
    Subject.BESCHAFFUNG->listOf(TRADE,PERCENT,RULE3,SORT,ORDER)
    Subject.PROZESSE->listOf(ORDER,FORMULA,PERCENT,SORT)
    Subject.PROJEKTE->listOf(ORDER,RULE3,FORMULA)
    Subject.DIGITALISIERUNG->listOf(SORT,DATA,FORMULA,PERCENT)
    Subject.MARKETING->listOf(PERCENT,RULE3,SORT,ORDER)
    Subject.WISO->listOf(PERCENT,RULE3,SORT,ORDER)
    null->MoonGame.entries.filter { it !in termGames }
}
private val termGames=listOf(MoonGame.DOCK,MoonGame.PAIRS,MoonGame.FORGE,MoonGame.BLITZ,MoonGame.CODE,MoonGame.RACK)
/** Whether the game plays with words of the catalog: its term pairs or the lists of the word games. */
val MoonGame.words get()=this in termGames
/** A word game scores 1 to [WORD_TOP] points, and on a moon every point is a spark. */
val MoonGame.scored get()=this==MoonGame.CODE || this==MoonGame.RACK

/**
 * The game of moon [k] of planet [planet] (-1: the station near the star). A planet alternates games of its
 * subject with term games, never twice the same. The level grows with the system: mostly easy in the first two,
 * mostly hard from the sixth, with some spread in both directions.
 */
fun Voyage.moonSpec(planet:Int,k:Int):MoonSpec {
    val body=here.bodies.getOrNull(planet)
    val base=Random(seed*7_919L+system*104_729L+planet*613L)
    val special=gamesFor(body?.subject).shuffled(base)
    val words=termGames.shuffled(base)
    val mixed=if(body==null)(special+words).shuffled(base) else List(special.size+words.size) { i->
        if(i%2==0)special.getOrElse(i/2) { words[i%words.size] } else words[(i/2)%words.size]
    }.distinct()
    val game=mixed[k.mod(mixed.size)]
    val r=Random(seed*31L+system*977L+planet*61L+k*13L)
    val start=when { system<=2->1; system<=5->2; else->3 }
    val roll=r.nextDouble()
    val level=(start+(if(roll<.22)-1 else if(roll>.8)1 else 0)).coerceIn(1,3)
    return MoonSpec(game,level)
}
/** The game of the moon being visited: in an orbit the chosen moon, otherwise the station near the star. */
val Voyage.moonHere get()=orbit?.takeIf { it.moon>=0 }?.let { moonSpec(it.planet,it.moon) } ?: moonSpec(-1,stop)

/** What a moon pays at [level]. Harder games pay more, the hardest ones something rarer. */
fun Moon.reward(level:Int):String {
    val l=level.coerceIn(1,3)-1
    return when(this) {
        Moon.STATION->listOf("+1 Leben","+1 Leben · +3 Funken","+1 Leben · +6 Funken")[l]
        Moon.FOUND->"+${foundSparks[l]} Funken"
        Moon.LAB->listOf("Sternkarte","Sternkarte · +3 Funken","2 Sternkarten")[l]
        Moon.WORKSHOP->"Modul in "+listOf(Edition.CHROME,Edition.NEBULA,Edition.AURORA)[l].title
        Moon.RUSH->"bis ${rushCap[l]} Funken"
        Moon.ECHO->"Revanchen früher"
    }
}
/** What moon [m] pays for this game. Word games pay by points, whatever the moon would give otherwise. */
fun MoonSpec.reward(m:Moon)=if(game.scored && m!=Moon.ECHO)"bis $WORD_TOP Funken" else m.reward(level)
internal val foundSparks=listOf(4,6,9)
internal val rushCap=listOf(5,8,12)

// ---- What a game deals ------------------------------------------------------------------------

/** One game, ready to play. Each kind has its own screen. */
sealed interface Play
/** Connect [left] to [right]: right[i] belongs to left[i]. The screen shuffles the right side. */
data class MatchPlay(val left:List<String>,val right:List<String>,val misses:Int,val hint:String,val wordy:Boolean=true):Play
data class MemoryPlay(val pairs:List<Pair<String,String>>,val tries:Int):Play
data class ForgePlay(val words:List<Entry>,val need:Int):Play
data class RushPlay(val cards:List<Triple<String,String,Boolean>>,val seconds:Int):Play
/** Put [items] in order from top to bottom; [labels] stand beside the slots. */
data class LadderPlay(val title:String,val items:List<String>,val labels:List<String>,val misses:Int):Play
/** Tasks one after another; [need] right answers win. */
data class SeriesPlay(val asks:List<Ask>,val need:Int):Play
data class FormulaPlay(val formulas:List<Formula>,val misses:Int):Play
/** Sort [items] into [bins]: the second value is the bin. */
data class BinsPlay(val title:String,val bins:List<String>,val items:List<Pair<String,Int>>,val misses:Int):Play

/** One task of a series: choose, type a number, or set bits and digits. */
sealed interface Ask { val prompt:String; val shown:String; val solution:String }
data class PickAsk(override val prompt:String,override val shown:String,val options:List<String>,val answer:Int,override val solution:String):Ask
data class DialAsk(override val prompt:String,override val shown:String,val input:RiddleInput,val answer:Int,override val solution:String):Ask

/** A number the German way: thousands with dots, at most [digits] decimals, no trailing zeros. */
fun num(x:Double,digits:Int=2):String {
    val s=String.format(Locale.GERMANY,"%,.${digits}f",x)
    return if(digits==0)s else s.trimEnd('0').trimEnd(',')
}
private fun num(x:Int)=num(x.toDouble(),0)

/**
 * A formula with building blocks. [parts] alternate fixed text and slots; a slot holds its token. Slots in the
 * same [group] may swap places: factors of a product, summands, or all subtracted terms.
 */
data class Formula(val name:String,val parts:List<Part>,val pool:List<String>)
data class Part(val text:String,val slot:Boolean,val group:Int=-1)
/** Which filled slots are right. Within a group any order counts, as long as each token is used once. */
fun Formula.check(placed:List<String?>):List<Boolean> {
    val slots=parts.withIndex().filter { it.value.slot }
    val result=MutableList(slots.size) { false }
    val groups=slots.withIndex().groupBy { (_,p)->if(p.value.group>=0)p.value.group else -1-p.index }
    for((_,members) in groups) {
        val wanted=members.map { it.value.value.text }.toMutableList()
        for((i,_) in members) {
            val token=placed.getOrNull(i) ?: continue
            if(token in wanted) { wanted.remove(token);result[i]=true }
        }
    }
    return result
}

private class Recipe(val text:String,val subjects:Set<Subject>)
private fun recipe(text:String,vararg subjects:Subject)=Recipe(text,subjects.toSet())
private val recipes=listOf(
    recipe("Deckungsbeitrag = [Umsatzerlöse] − [variable Kosten]",Subject.BWL),
    recipe("Gewinn = [Umsatzerlöse] − [Gesamtkosten]",Subject.BWL),
    recipe("Break-even-Menge = [Fixkosten] ÷ [Deckungsbeitrag je Stück]",Subject.BWL),
    recipe("Eigenkapitalrentabilität in % = [Gewinn] ÷ [Eigenkapital] × [100]",Subject.BWL),
    recipe("Umsatz = [Absatzmenge] × [Verkaufspreis]",Subject.BWL,Subject.MARKETING),
    recipe("Leistung P = [Spannung U] × [Stromstärke I]",Subject.ARBEITSPLATZ),
    recipe("Energie W = [Leistung P] × [Zeit t]",Subject.ARBEITSPLATZ,Subject.DIGITALISIERUNG),
    recipe("Übertragungszeit = [Datenmenge] ÷ [Übertragungsrate]",Subject.NETZWERKE,Subject.ARBEITSPLATZ,Subject.DIGITALISIERUNG),
    recipe("Bildgröße = [Breite] × [Höhe] × [Farbtiefe]",Subject.ARBEITSPLATZ,Subject.DIGITALISIERUNG,Subject.DATENANALYSE),
    recipe("Zinsen = [Kapital] × [Zinssatz] × [Tage] ÷ [36 000]",Subject.BWL),
    recipe("Lineare AfA = [Anschaffungskosten] ÷ [Nutzungsdauer]",Subject.BWL),
    recipe("Nutzbare Hosts = [2 hoch Hostbits] − [2]",Subject.NETZWERKE),
    recipe("Amortisationszeit = [Investition] ÷ [jährliche Einsparung]",Subject.BWL,Subject.DIGITALISIERUNG,Subject.PROJEKTE),
    recipe("Bezugspreis = [Bareinkaufspreis] + [Bezugskosten]",Subject.BESCHAFFUNG,Subject.BWL),
    recipe("Verfügbarkeit in % = [Betriebszeit] ÷ [Gesamtzeit] × [100]",Subject.SICHERHEIT,Subject.PROZESSE),
    recipe("Wirtschaftlichkeit = [Ertrag] ÷ [Aufwand]",Subject.BWL,Subject.PROZESSE),
    recipe("Produktivität = [Ausbringungsmenge] ÷ [Einsatzmenge]",Subject.PROZESSE,Subject.DATENANALYSE),
    recipe("Durchlaufzeit = [Bearbeitungszeit] + [Liegezeit] + [Transportzeit]",Subject.PROZESSE),
    recipe("Gesamtpuffer = [spätester Anfang] − [frühester Anfang]",Subject.PROJEKTE),
    recipe("Lagerumschlag = [Wareneinsatz] ÷ [durchschnittlicher Lagerbestand]",Subject.BESCHAFFUNG),
    recipe("Nettolohn = [Bruttolohn] − [Lohnsteuer] − [Sozialabgaben]",Subject.WISO),
    recipe("Bruttopreis = [Nettopreis] × [1,19]",Subject.BWL,Subject.WISO,Subject.MARKETING),
    recipe("Arithmetisches Mittel = [Summe der Werte] ÷ [Anzahl der Werte]",Subject.DATENANALYSE,Subject.SOFTWARE),
    recipe("Gesamtkosten = [Fixkosten] + [variable Kosten]",Subject.BWL,Subject.PROJEKTE)
)
private val operators=setOf("+","−","×","÷")

/** Splits a recipe into fixed text and slots; at [level] 3 the operators become slots too. */
private fun Recipe.formula(level:Int,r:Random,others:List<String>):Formula {
    val name=text.substringBefore(" = ")+" ="
    val tokens=Regex("""\[[^\]]+]|[+−×÷]""").findAll(text.substringAfter(" = ")).map { it.value }.toList()
    // Operand groups: each operand joins the group of the operator before it (the first one that of the next).
    val ops=tokens.filter { it in operators }
    val operands=tokens.filter { it !in operators }.map { it.removeSurrounding("[","]") }
    val groupOf=operands.indices.map { i->
        val before=if(i==0)ops.firstOrNull()?.takeIf { it=="×" || it=="+" } else ops[i-1]
        when(before) { "×"->0; "+"->1; "−"->2; "÷"->3; else->-1 }
    }
    // Level 1 leaves one operand open, level 2 all operands, level 3 also the operators.
    val open=if(level<=1)setOf(r.nextInt(operands.size)) else operands.indices.toSet()
    val parts=ArrayList<Part>()
    parts+=Part(name,false)
    var o=0
    var p=0
    for(t in tokens) {
        if(t in operators) { parts+=Part(t,level>=3);o++ }
        else { val word=operands[p];parts+=Part(word,p in open,if(level<=1)-1 else groupOf[p]);p++ }
    }
    val slots=parts.filter { it.slot }.map { it.text }
    // Decoys never repeat a word that already stands in the formula, open or not.
    val decoys=(others-operands.toSet()-name.removeSuffix(" =")).shuffled(r).take(level+1)+(if(level>=3)(operators-slots.toSet()).shuffled(r).take(1) else emptyList())
    return Formula(name,parts,(slots+decoys).shuffled(r))
}

/** A sequence to put in order. */
private class Ladder(val title:String,val items:List<String>,val labels:List<String>,val subjects:Set<Subject>)
private val ladders=listOf(
    Ladder("OSI-Schichten von oben nach unten",listOf("Anwendung","Darstellung","Sitzung","Transport","Vermittlung","Sicherung","Bitübertragung"),
        (7 downTo 1).map { "$it" },setOf(Subject.NETZWERKE)),
    Ladder("TCP/IP-Schichten von oben nach unten",listOf("Anwendung","Transport","Internet","Netzzugang"),(4 downTo 1).map { "$it" },setOf(Subject.NETZWERKE)),
    Ladder("Bezugskalkulation",listOf("Listeneinkaufspreis","− Liefererrabatt","= Zieleinkaufspreis","− Liefererskonto","= Bareinkaufspreis","+ Bezugskosten","= Bezugspreis"),
        List(7) { "${it+1}" },setOf(Subject.BESCHAFFUNG,Subject.BWL)),
    Ladder("Projektphasen",listOf("Initialisierung","Definition","Planung","Durchführung","Abschluss"),List(5) { "${it+1}" },setOf(Subject.PROJEKTE)),
    Ladder("PDCA-Zyklus",listOf("Plan: planen","Do: umsetzen","Check: prüfen","Act: verbessern"),List(4) { "${it+1}" },setOf(Subject.PROZESSE,Subject.PROJEKTE)),
    Ladder("Wasserfallmodell",listOf("Anforderungsanalyse","Entwurf","Implementierung","Test","Einführung","Wartung"),List(6) { "${it+1}" },setOf(Subject.SOFTWARE,Subject.PROJEKTE)),
    Ladder("Ablauf eines Kaufs",listOf("Anfrage","Angebot","Bestellung","Auftragsbestätigung","Lieferung","Rechnung","Zahlung"),List(7) { "${it+1}" },
        setOf(Subject.BESCHAFFUNG,Subject.WISO)),
    Ladder("Speicher von schnell nach langsam",listOf("Register","Cache","Arbeitsspeicher","SSD","Festplatte","Magnetband"),List(6) { "${it+1}" },
        setOf(Subject.ARBEITSPLATZ,Subject.SOFTWARE)),
    Ladder("Störungsbearbeitung",listOf("Erfassen","Kategorisieren","Priorisieren","Diagnostizieren","Lösen","Schließen"),List(6) { "${it+1}" },
        setOf(Subject.PROZESSE,Subject.ARBEITSPLATZ)),
    Ladder("Mahnverfahren",listOf("Zahlungserinnerung","Mahnung","Mahnbescheid","Vollstreckungsbescheid","Zwangsvollstreckung"),List(5) { "${it+1}" },
        setOf(Subject.WISO,Subject.BWL)),
    Ladder("Teamphasen nach Tuckman",listOf("Forming","Storming","Norming","Performing","Adjourning"),List(5) { "${it+1}" },setOf(Subject.PROJEKTE,Subject.WISO)),
    Ladder("Bedürfnispyramide von oben nach unten",listOf("Selbstverwirklichung","Anerkennung","Soziale Bedürfnisse","Sicherheit","Grundbedürfnisse"),
        List(5) { "${5-it}" },setOf(Subject.MARKETING)),
    Ladder("Verkaufskalkulation",listOf("Bezugspreis","+ Handlungskosten","= Selbstkosten","+ Gewinn","= Barverkaufspreis"),List(5) { "${it+1}" },
        setOf(Subject.BWL,Subject.MARKETING))
)

/** Examples to sort into groups. */
private class Deck(val title:String,val bins:List<String>,val items:List<Pair<String,Int>>,val subjects:Set<Subject>)
private val decks=listOf(
    Deck("Welches Schutzziel?",listOf("Vertraulichkeit","Integrität","Verfügbarkeit"),listOf(
        "Festplattenverschlüsselung" to 0,"Zugriffsrechte nach Rollen" to 0,"VPN-Tunnel" to 0,"Bildschirmsperre" to 0,
        "Prüfsumme beim Download" to 1,"Digitale Signatur" to 1,"Hashwert vergleichen" to 1,"Änderungsprotokoll" to 1,
        "Unterbrechungsfreie Stromversorgung" to 2,"RAID 1" to 2,"Tägliches Backup" to 2,"Redundanter Server" to 2),setOf(Subject.SICHERHEIT)),
    Deck("Aktiva oder Passiva?",listOf("Aktiva","Passiva"),listOf(
        "Gebäude" to 0,"Fuhrpark" to 0,"Bankguthaben" to 0,"Forderungen aus Lieferungen" to 0,"Warenvorräte" to 0,"Server und Notebooks" to 0,
        "Eigenkapital" to 1,"Darlehen der Bank" to 1,"Verbindlichkeiten aus Lieferungen" to 1,"Rückstellungen" to 1,"Hypothek" to 1),setOf(Subject.BWL)),
    Deck("Fixe oder variable Kosten?",listOf("Fix","Variabel"),listOf(
        "Büromiete" to 0,"Gehälter der Verwaltung" to 0,"Versicherungsbeitrag" to 0,"Leasingrate" to 0,"Softwarelizenz pro Jahr" to 0,
        "Materialkosten" to 1,"Verpackung je Stück" to 1,"Versandkosten" to 1,"Verkaufsprovision" to 1,"Strom der Fertigung" to 1),setOf(Subject.BWL,Subject.BESCHAFFUNG)),
    Deck("Welches Cloud-Modell?",listOf("IaaS","PaaS","SaaS"),listOf(
        "Virtuelle Server mieten" to 0,"Speicherplatz als Dienst" to 0,"Virtuelles Netzwerk" to 0,
        "Laufzeitumgebung für eigene Apps" to 1,"Datenbank als Dienst" to 1,"Entwicklungsplattform" to 1,
        "Office im Browser" to 2,"Webmail" to 2,"CRM als Online-Dienst" to 2),setOf(Subject.DIGITALISIERUNG,Subject.ARBEITSPLATZ)),
    Deck("Welcher Vertrag?",listOf("Kaufvertrag","Werkvertrag","Dienstvertrag"),listOf(
        "Kauf von zehn Notebooks" to 0,"Kauf von Softwarelizenzen" to 0,"Kauf eines Druckers" to 0,
        "Erstellung einer Website" to 1,"Programmierung nach Pflichtenheft" to 1,"Einrichtung eines Netzwerks mit Abnahme" to 1,
        "IT-Support nach Stunden" to 2,"Schulung der Mitarbeiter" to 2,"Beratung ohne Erfolgsgarantie" to 2),setOf(Subject.WISO,Subject.BESCHAFFUNG)),
    Deck("TCP oder UDP?",listOf("TCP","UDP"),listOf(
        "HTTPS-Webseite" to 0,"SSH-Verbindung" to 0,"E-Mail per SMTP" to 0,"Dateitransfer per FTP" to 0,
        "DNS-Abfrage" to 1,"DHCP-Adressvergabe" to 1,"Sprachdaten bei VoIP" to 1,"Zeitabgleich per NTP" to 1,"Live-Stream" to 1),setOf(Subject.NETZWERKE)),
    Deck("Personenbezogen nach DSGVO?",listOf("Ja","Nein"),listOf(
        "Name und Anschrift" to 0,"Private E-Mail-Adresse" to 0,"IP-Adresse eines Kunden" to 0,"Kfz-Kennzeichen" to 0,"Personalnummer" to 0,
        "Anonymisierte Statistik" to 1,"Wetterdaten" to 1,"Umsatz einer GmbH" to 1,"Durchschnittsalter aller Kunden" to 1),setOf(Subject.SICHERHEIT,Subject.WISO)),
    Deck("Symmetrisch oder asymmetrisch?",listOf("Symmetrisch","Asymmetrisch"),listOf(
        "AES" to 0,"DES" to 0,"Ein gemeinsamer Schlüssel" to 0,"Blowfish" to 0,
        "RSA" to 1,"Schlüsselpaar aus öffentlich und privat" to 1,"Elliptische Kurven" to 1,"Diffie-Hellman" to 1),setOf(Subject.SICHERHEIT)),
    Deck("Welche Marktform?",listOf("Polypol","Oligopol","Monopol"),listOf(
        "Viele Bäckereien in einer Stadt" to 0,"Viele Anbieter von USB-Kabeln" to 0,"Wochenmarkt" to 0,
        "Wenige Mobilfunknetze" to 1,"Wenige Hersteller von Prozessoren" to 1,"Wenige Ölkonzerne" to 1,
        "Ein einziger Netzbetreiber im Ort" to 2,"Patentgeschütztes Medikament" to 2,"Staatliche Briefzustellung früher" to 2),setOf(Subject.MARKETING,Subject.WISO)),
    Deck("Primär- oder Sekundärforschung?",listOf("Primär","Sekundär"),listOf(
        "Kundenbefragung" to 0,"Interview" to 0,"Beobachtung im Laden" to 0,"Testkauf" to 0,
        "Statistisches Bundesamt" to 1,"Branchenbericht" to 1,"Eigene Umsatzstatistik" to 1,"Fachzeitschrift" to 1),setOf(Subject.MARKETING,Subject.DATENANALYSE)),
    Deck("Hardware oder Software?",listOf("Hardware","Software"),listOf(
        "Mainboard" to 0,"Netzteil" to 0,"Switch" to 0,"Grafikkarte" to 0,
        "Betriebssystem" to 1,"Treiber" to 1,"Firmware-Update" to 1,"Tabellenkalkulation" to 1),setOf(Subject.ARBEITSPLATZ,Subject.SOFTWARE)),
    Deck("Stammdaten oder Bewegungsdaten?",listOf("Stammdaten","Bewegungsdaten"),listOf(
        "Kundenanschrift" to 0,"Artikelbezeichnung" to 0,"Bankverbindung eines Lieferanten" to 0,"Personalnummer" to 0,
        "Bestellung vom Montag" to 1,"Rechnungsbetrag" to 1,"Lagerzugang" to 1,"Zahlungseingang" to 1),setOf(Subject.DATENBANKEN,Subject.PROZESSE,Subject.BWL))
)

private val portList=listOf("HTTP" to 80,"HTTPS" to 443,"SSH" to 22,"DNS" to 53,"SMTP" to 25,"FTP" to 21,
    "POP3" to 110,"IMAP" to 143,"DHCP-Server" to 67,"Telnet" to 23,"RDP" to 3389,
    "SNMP" to 161,"LDAP" to 389,"SMB" to 445,"NTP" to 123,"IMAPS" to 993,"SMTPS" to 465)
private val osiExamples=listOf("Kabel, Hub" to "1 Bitübertragung","Switch, MAC-Adresse" to "2 Sicherung","Router, IP-Adresse" to "3 Vermittlung",
    "TCP, UDP, Ports" to "4 Transport","Sitzungsaufbau, RPC" to "5 Sitzung","Verschlüsselung, Zeichensätze" to "6 Darstellung","HTTP, DNS, SMTP" to "7 Anwendung")

/**
 * Deals the game: from the catalog's term pairs ([lex]) for the term games, from generators and fixed sets
 * for the others. [subject] picks fitting formulas, sequences and groups first. The word games need [book].
 */
fun deal(spec:MoonSpec,lex:List<Entry>,subject:Subject?,seed:Int,book:Wordbook=Wordbook()):Play {
    val r=Random(seed)
    val l=spec.level.coerceIn(1,3)
    fun <T> prefer(all:List<T>,fits:(T)->Boolean)=all.filter(fits).shuffled(r)+all.filterNot(fits).shuffled(r)
    return when(spec.game) {
        MoonGame.DOCK->{
            val n=l+2
            val items=pickEntries(lex,subject?.title,n,r) { it.meaning.length<=56 }
            MatchPlay(items.map { it.term },items.map { it.meaning },if(l==3)1 else 2,"Tippe einen Begriff und dann seine Bedeutung.")
        }
        MoonGame.PAIRS->{
            val n=l+2
            val items=pickEntries(lex,subject?.title,n,r) { it.meaning.length<=(if(n==5)40 else 48) && it.term.length<=18 }
            MemoryPlay(items.map { it.term to it.meaning },listOf(7,10,12)[l-1])
        }
        MoonGame.FORGE->{
            val range=listOf(4..7,6..9,8..12)[l-1]
            val words=pickEntries(lex,subject?.title,if(l==3)4 else 3,r) { forgeable(it) && it.term.length in range }
                .ifEmpty { pickEntries(lex,subject?.title,3,r,::forgeable) }
            ForgePlay(words,if(l==3)3 else 2)
        }
        MoonGame.CODE->codePlay(book,subject,l,r)
        MoonGame.RACK->rackPlay(book,l,r)
        MoonGame.BLITZ->RushPlay(blitzCards(pickEntries(lex,subject?.title,16,r),seed),listOf(40,30,20)[l-1])
        MoonGame.PORTS->{
            val pool=portList.take(listOf(6,11,portList.size)[l-1]).shuffled(r).take(l+2)
            MatchPlay(pool.map { it.first },pool.map { "Port ${it.second}" },if(l==3)1 else 2,"Tippe einen Dienst und dann seinen Port.")
        }
        MoonGame.OSI->when(l) {
            1->ladders[1].let { LadderPlay(it.title,it.items,it.labels,2) }
            2->ladders[0].let { LadderPlay(it.title,it.items,it.labels,2) }
            else->osiExamples.shuffled(r).take(4).let { ex->
                MatchPlay(ex.map { it.first },ex.map { it.second },1,"Tippe ein Beispiel und dann seine Schicht.",wordy=false)
            }
        }
        MoonGame.ORDER->{
            val pool=ladders.drop(2).filter { it.title!="Bezugskalkulation" && (l>1 || it.items.size<=5) }
            val pick=prefer(pool) { subject in it.subjects }.first()
            LadderPlay(pick.title,pick.items,pick.labels,listOf(2,2,1)[l-1])
        }
        MoonGame.TRADE->if(l==1)ladders[2].let { LadderPlay(it.title,it.items,it.labels,2) }
            else SeriesPlay(List(3) { if(l==2 || it==0)bezug(r) else verkauf(r) },if(l==3)3 else 2)
        MoonGame.SORT->{
            val pool=prefer(decks.filter { l>1 || it.bins.size==2 }) { subject in it.subjects }
            val deck=pool.first()
            val n=listOf(6,8,9)[l-1]
            // Every group appears at least once.
            val items=(deck.bins.indices.map { b->deck.items.filter { it.second==b }.random(r) }+deck.items.shuffled(r)).distinct().take(n).shuffled(r)
            BinsPlay(deck.title,deck.bins,items,listOf(2,2,1)[l-1])
        }
        MoonGame.FORMULA->{
            val chosen=prefer(recipes) { subject in it.subjects }.take(if(l==1)2 else 3)
            val words=recipes.flatMap { rc->Regex("""\[([^\]]+)]""").findAll(rc.text).map { it.groupValues[1] }.toList() }.distinct()
            FormulaPlay(chosen.map { it.formula(l,r,words) },listOf(2,2,1)[l-1])
        }
        else->{
            val make:(Int)->Ask=when(spec.game) {
                MoonGame.NUMBERS->{ k->numbers(r,l,k) }
                MoonGame.SUBNET->{ k->subnet(r,mix(r,l,k)) }
                MoonGame.IPV6->{ k->ipv6(r,mix(r,l,k)) }
                MoonGame.DATA->{ k->data(r,mix(r,l,k)) }
                MoonGame.RAID->{ k->raid(r,mix(r,l,k)) }
                MoonGame.POWER->{ k->power(r,mix(r,l,k)) }
                MoonGame.LOGIC->{ k->logic(r,mix(r,l,k)) }
                MoonGame.RULE3->{ k->rule3(r,mix(r,l,k)) }
                MoonGame.PERCENT->{ k->percent(r,mix(r,l,k)) }
                MoonGame.INTEREST->{ k->interest(r,mix(r,l,k)) }
                else->{ k->numbers(r,l,k) }
            }
            val count=if(spec.game==MoonGame.LOGIC)l+3 else 3
            val asks=List(count) { make(it) }.distinctBy { it.prompt+it.shown }.let { a->
                if(a.size<count)a+List(count-a.size) { make(it+count) } else a
            }
            SeriesPlay(asks,when(l) { 1->asks.size-1; 2->asks.size-1; else->asks.size })
        }
    }
}
/** The task type for position [k]: the level's own type, with an easier one mixed in at higher levels. */
private fun mix(r:Random,level:Int,k:Int)=if(k==0 && level>1)r.nextInt(1,level) else level

// ---- Generators -------------------------------------------------------------------------------

private fun hex(n:Int,width:Int=2)=n.toString(16).uppercase().padStart(width,'0')
/** Four options: the answer and three distinct wrong ones, shuffled. */
private fun four(r:Random,right:String,wrong:List<String>):Pair<List<String>,Int> {
    val options=(listOf(right)+wrong.filter { it!=right }.distinct().take(3)).shuffled(r)
    return options to options.indexOf(right)
}
private fun pick(r:Random,prompt:String,shown:String,right:String,wrong:List<String>,solution:String):PickAsk {
    val (options,answer)=four(r,right,wrong)
    return PickAsk(prompt,shown,options,answer,solution)
}

private fun binarySum(n:Int):String {
    val weights=(7 downTo 0).map { 1 shl it }.filter { n and it!=0 }
    return if(weights.size==1)"1 × $n" else weights.joinToString(" + ")
}

internal fun numbers(r:Random,level:Int,k:Int):Ask {
    val n=r.nextInt(17,255)
    return when(if(k==0 && level>1)1 else level) {
        1->if(r.nextBoolean())DialAsk("Stelle die Dezimalzahl als Byte ein.","$n",RiddleInput.BITS,n,byteText(n))
            else FigureAsk("Welche Dezimalzahl stellt dieses Byte ohne Vorzeichen dar?",byteText(n),
                binarySum(n),"","Addiere die Stellenwerte der gesetzten Bits.",0)
        2->when(r.nextInt(3)) {
            0->DialAsk("Schreibe die Dezimalzahl hexadezimal.","$n",RiddleInput.HEX,n,"$n = 0x${hex(n)}")
            1->FigureAsk("Welche Dezimalzahl entspricht diesem Hexadezimalwert?","0x${hex(n)}",
                "${n/16} × 16 + ${n%16}","","Jede Stelle zählt das 16-Fache der Stelle rechts daneben.",0)
            else->DialAsk("Schreibe das Byte hexadezimal.",byteText(n),RiddleInput.HEX,n,"${byteText(n)} = 0x${hex(n)}, je vier Bits eine Stelle")
        }
        else->when(r.nextInt(3)) {
            0->DialAsk("Schreibe die Dezimalzahl als Oktalzahl.","$n",RiddleInput.OCTAL,n,"$n = ${n.toString(8).padStart(3,'0')} (oktal)")
            1->DialAsk("Stelle die Hexadezimalzahl als Byte ein.","0x${hex(n)}",RiddleInput.BITS,n,"0x${hex(n)} = ${byteText(n)}")
            else->{
                val big=r.nextInt(256,4096)
                FigureAsk("Welche Dezimalzahl entspricht diesem Hexadezimalwert?","0x${hex(big,3)}",
                "${big/256} × 256 + ${big/16%16} × 16 + ${big%16}","","Die Stellenwerte sind 256, 16 und 1.",0)
            }
        }
    }
}

private fun ipText(v:Long)=(3 downTo 0).joinToString(".") { "${(v shr (8*it)) and 255}" }
private fun maskOf(p:Int)=(0xffffffffL shl (32-p)) and 0xffffffffL
internal fun subnet(r:Random,level:Int):Ask = when(level) {
    1->if(r.nextBoolean()) {
        val p=r.nextInt(17,31)
        pick(r,"Welche IPv4-Subnetzmaske gehört zu diesem Präfix?","/$p",ipText(maskOf(p)),listOf(p-1,p+1,p+2,p-2).map { ipText(maskOf(it)) },"/$p = ${ipText(maskOf(p))}")
    } else {
        val p=r.nextInt(17,31)
        pick(r,"Welche IPv4-Präfixlänge entspricht dieser Subnetzmaske?",ipText(maskOf(p)),"/$p",listOf(p-1,p+1,p+2,p-2).map { "/$it" },"${ipText(maskOf(p))} = /$p")
    }
    2->if(r.nextBoolean()) {
        val p=r.nextInt(22,31)
        FigureAsk("Wie viele Hosts sind in diesem Netz mit eigener IPv4-Adresse möglich? Netz- und Broadcastadresse bleiben frei.","/$p",
                "${1 shl (32-p)} − 2","Hosts","2^${32-p} Adressen, abzüglich Netz- und Broadcastadresse.",0)
    } else {
        val need=listOf(5,12,25,30,50,60,100,120,200,250,500,1000).random(r)
        val bits=(1..16).first { (1 shl it)-2>=need }
        pick(r,"Welches Präfix liefert das kleinste IPv4-Subnetz mit ausreichend nutzbaren Hostadressen?","${need} Hosts","/${32-bits}",
            listOf("/${33-bits}","/${31-bits}","/${34-bits}","/${30-bits}"),"2^$bits − 2 = ${(1 shl bits)-2} ≥ $need, also /${32-bits}")
    }
    else->{
        val p=r.nextInt(25,31)
        val ip=(192L shl 24) or (168L shl 16) or (r.nextLong(0,256) shl 8) or r.nextLong(1,255)
        val net=ip and maskOf(p)
        val broad=net or (maskOf(p) xor 0xffffffffL)
        val size=1L shl (32-p)
        if(r.nextBoolean())pick(r,"Welche Netzadresse gehört zu diesem IPv4-Subnetz?","${ipText(ip)}/$p",ipText(net),
            listOf(ipText(net+size),ipText(broad),ipText((net-size).coerceAtLeast(0)),ipText(net+1)),"Blockgröße $size: ${ipText(net)} bis ${ipText(broad)}")
        else pick(r,"Welche Broadcastadresse gehört zu diesem IPv4-Subnetz?","${ipText(ip)}/$p",ipText(broad),
            listOf(ipText(net),ipText(broad+size),ipText(broad-1),ipText((broad-size).coerceAtLeast(0))),"Blockgröße $size: ${ipText(net)} bis ${ipText(broad)}")
    }
}

/** A random IPv6 address as eight groups with some zero groups and leading zeros. */
private fun v6groups(r:Random):List<Int> {
    val g=MutableList(8) { if(r.nextInt(3)==0)r.nextInt(1,16) else r.nextInt(16,65536) }
    g[0]=0x2001; g[1]=0xdb8
    // One longer and one shorter run of zero groups.
    val longStart=r.nextInt(2,5); val longLen=r.nextInt(2,4)
    for(i in longStart until (longStart+longLen).coerceAtMost(8))g[i]=0
    val single=(longStart+longLen+1).coerceAtMost(7)
    if(single<8 && r.nextBoolean())g[single]=0
    return g
}
private fun full(g:List<Int>)=g.joinToString(":") { it.toString(16).padStart(4,'0') }
private fun bare(g:List<Int>)=g.joinToString(":") { it.toString(16) }
/** The canonical short form: leading zeros away, the longest run of zero groups (at least two) as "::". */
internal fun short6(g:List<Int>):String {
    var bestStart=-1; var bestLen=0; var i=0
    while(i<8) { if(g[i]==0) { var j=i;while(j<8 && g[j]==0)j++;if(j-i>bestLen && j-i>=2){bestStart=i;bestLen=j-i};i=j } else i++ }
    if(bestStart<0)return bare(g)
    val head=g.subList(0,bestStart).joinToString(":") { it.toString(16) }
    val tail=g.subList(bestStart+bestLen,8).joinToString(":") { it.toString(16) }
    return "$head::$tail"
}
internal fun ipv6(r:Random,level:Int):Ask {
    val g=v6groups(r)
    return when(level) {
        1->{
            val right=bare(g)
            val wrongs=listOf(g.joinToString(":") { it.toString(16).padStart(4,'0').trimEnd('0').ifEmpty { "0" } },
                g.filter { it!=0 }.joinToString(":") { it.toString(16) },
                g.joinToString(":") { it.toString(16).padStart(4,'0').drop(1) },
                full(g),
                g.joinToString(":") { if(it==0)"" else it.toString(16) })
            pick(r,"Welche Schreibweise der IPv6-Adresse entfernt nur die führenden Nullen jeder Gruppe?",full(g),right,wrongs,"Führende Nullen je Gruppe entfallen: $right")
        }
        2->{
            val right=short6(g)
            val (head,tail)=right.split("::").let { it[0] to it.getOrElse(1) { "" } }
            fun padded(t:String)=t.split(":").filter { it.isNotEmpty() }.joinToString(":") { it.padStart(4,'0') }
            val wrongs=listOf(right.replace("::",":"),
                "${padded(head)}::${padded(tail)}",
                "$head::0:$tail",
                bare(g),
                right.replaceFirst(":","::"))
            pick(r,"Wie lautet die kürzeste gültige Schreibweise dieser IPv6-Adresse?",full(g),right,wrongs,"Führende Nullen weg, die längste Nullfolge einmal als ::  →  $right")
        }
        else->if(r.nextBoolean()) {
            val right=full(g)
            val wrongs=listOf(full(g.drop(1)+0),full(listOf(0)+g.dropLast(1)),
                g.joinToString(":") { it.toString(16).padEnd(4,'0') },
                full(g).replaceFirst("0db8","db80"),
                full(g.take(2)+g.drop(2).reversed()))
            pick(r,"Wie lautet die vollständige IPv6-Adresse mit acht Gruppen zu je vier Stellen?",short6(g),right,wrongs,"Das :: steht für so viele 0000-Gruppen, dass es acht werden: $right")
        } else {
            val from=listOf(48,52,56,60).random(r)
            val factors=if(from==60)"2 × 2 × 2 × 2" else List((64-from)/4) { "16" }.joinToString(" × ")
            FigureAsk("Wie viele IPv6-Subnetze mit jeweils /64 kannst du aus diesem Präfix bilden?","/$from",
                factors,"Netze","${64-from} zusätzliche Bits ergeben 2^${64-from} Netze.",0)
        }
    }
}

internal fun data(r:Random,level:Int):Ask = when(level) {
    1->when(r.nextInt(3)) {
        0->r.nextInt(2,40).let { x->FigureAsk("Wie groß ist die Sicherungsdatei in Megabyte? Rechne mit Dezimalpräfixen.","$x GB","$x × 1000","MB",decimals=0) }
        1->r.nextInt(2,20).let { x->FigureAsk("Wie viel Arbeitsspeicher entspricht dieser Angabe in Mebibyte?","$x GiB","$x × 1024","MiB",decimals=0) }
        else->r.nextInt(2,200).let { x->FigureAsk("Ein Datensatz belegt die angegebene Anzahl Byte. Wie viele Bit sind das?","$x Byte","$x × 8","Bit",decimals=0) }
    }
    2->{
        val rate=listOf(10,16,25,50,100,250,1000).random(r)
        val size=listOf(25,50,100,125,200,250,500,750,1000).random(r)
        FigureAsk("Eine Datei wird mit konstanter Nutzdatenrate übertragen. Wie viele Sekunden dauert das? (1 MB = 8 Mbit)","$size MB bei $rate Mbit/s",
                "$size × 8 ÷ $rate","s")
    }
    else->if(r.nextBoolean()) {
        val (w,h)=listOf(1920 to 1080,1280 to 720,2560 to 1440,1024 to 768,3840 to 2160).random(r)
        val depth=listOf(24,32).random(r)
        FigureAsk("Wie viel Speicher benötigen die unkomprimierten Bildpunkte in MiB? Runde auf zwei Nachkommastellen.","$w × $h Pixel, $depth Bit",
                "$w × $h × $depth ÷ 8 ÷ 1024 ÷ 1024","MiB","Erst Bit in Byte, dann Byte in MiB umrechnen.")
    } else {
        val gb=listOf(2,3,4,6,9,12,15).random(r)
        val rate=listOf(16,50,100,200).random(r)
        FigureAsk("Wie lange dauert der Download bei konstanter Nutzdatenrate? Runde auf eine Nachkommastelle in Minuten.","$gb GB bei $rate Mbit/s",
                "$gb × 8000 ÷ $rate ÷ 60","min","8.000 Mbit je GB, 60 Sekunden je Minute.",1)
    }
}

internal fun raid(r:Random,level:Int):Ask {
    val size=listOf(1,2,4,6,8,10,12).random(r)
    return when(level) {
        1->if(r.nextBoolean())FigureAsk("Wie viel Speicherplatz in TB bleibt für Nutzdaten? Ignoriere die Formatierung.","RAID 1 aus 2 × $size TB",
                "2 × $size ÷ 2","TB","Beide Platten enthalten dieselben Daten.",0)
            else FigureAsk("Wie viel Speicherplatz in TB bleibt für Nutzdaten? Ignoriere die Formatierung.","RAID 0 aus 2 × $size TB",
                "2 × $size","TB","Beim Striping ohne Redundanz zählt jede Platte.",0)
        2->{
            val n=r.nextInt(3,9)
            FigureAsk("Wie viel Speicherplatz in TB bleibt für Nutzdaten? Ignoriere die Formatierung.","RAID 5 aus $n × $size TB",
                "($n − 1) × $size","TB","Die Parität benötigt die Kapazität einer Platte.",0)
        }
        else->when(r.nextInt(3)) {
            0->r.nextInt(4,10).let { n->FigureAsk("Wie viel Speicherplatz in TB bleibt für Nutzdaten? Ignoriere die Formatierung.","RAID 6 aus $n × $size TB",
                "($n − 2) × $size","TB","Die Parität benötigt die Kapazität zweier Platten.",0) }
            1->(2*r.nextInt(2,5)).let { n->FigureAsk("Wie viel Speicherplatz in TB bleibt für Nutzdaten? Ignoriere die Formatierung.","RAID 10 aus $n × $size TB",
                "$n ÷ 2 × $size","TB","Pro gespiegeltem Paar zählt eine Platte.",0) }
            else->{
                val (name,ok)=listOf("RAID 0" to "keine","RAID 1 aus zwei Platten" to "eine","RAID 5" to "eine","RAID 6" to "zwei").random(r)
                PickAsk("Wie viele Platten dürfen gleichzeitig ausfallen, ohne dass Nutzdaten verloren gehen?",name,listOf("keine","eine","zwei","drei"),listOf("keine","eine","zwei","drei").indexOf(ok),"$name verkraftet $ok")
            }
        }
    }
}

internal fun power(r:Random,level:Int):Ask = when(level) {
    1->if(r.nextBoolean()) {
        val i=listOf(0.5,1.0,1.5,2.0,2.5,4.0,10.0).random(r)
        FigureAsk("Welche elektrische Leistung nimmt das Gerät bei einem Leistungsfaktor von 1 auf?","230 V, ${num(i)} A",
                "230 × ${num(i)}","W","Leistung = Spannung × Stromstärke.")
    } else {
        val p=listOf(46,115,230,460,690,920).random(r)
        FigureAsk("Welche Stromstärke fließt bei einem Leistungsfaktor von 1?","$p W an 230 V","$p ÷ 230","A","Stromstärke = Leistung ÷ Spannung.")
    }
    2->{
        val p=listOf(60,120,250,400,500,800,1200,2000).random(r)
        val h=listOf(2,4,5,8,10,24).random(r)
        FigureAsk("Wie viele Kilowattstunden verbraucht das Gerät bei konstanter Leistung in dieser Zeit?","$p W für $h Stunden",
                "$p × $h ÷ 1000","kWh","Wattstunden durch 1.000 teilen.")
    }
    else->{
        val p=listOf(30,45,60,80,120,150,300,450).random(r)
        val h=listOf(8,10,12,24).random(r)
        val d=listOf(220,250,365).random(r)
        val ct=listOf(28,30,32,35,40).random(r)
        FigureAsk("Ein PC läuft an den angegebenen Tagen mit konstanter Leistung. Wie hoch sind seine jährlichen Stromkosten in Euro? Runde auf Cent.","$p W, $h h am Tag, $d Tage, $ct ct/kWh",
                "$p × $h × $d ÷ 1000 × $ct ÷ 100","€","Jahresverbrauch in kWh mit dem Preis in Euro multiplizieren.")
    }
}

/** A logic expression over A, B and C with its value. */
private class Gate(val text:String,val value:(Boolean,Boolean,Boolean)->Boolean)
private val simple=listOf(Gate("A UND B") { a,b,_->a && b },Gate("A ODER B") { a,b,_->a || b },Gate("A XOR B") { a,b,_->a!=b },Gate("NICHT A") { a,_,_->!a })
private val double=listOf(Gate("(A UND B) ODER C") { a,b,c->(a && b) || c },Gate("(A ODER B) UND C") { a,b,c->(a || b) && c },
    Gate("(A XOR B) UND C") { a,b,c->(a!=b) && c },Gate("NICHT (A ODER B)") { a,b,_->!(a || b) },Gate("A UND NICHT C") { a,_,c->a && !c })
private val triple=listOf(Gate("NICHT (A UND B) ODER C") { a,b,c->!(a && b) || c },Gate("(A XOR B) XOR C") { a,b,c->(a!=b)!=c },
    Gate("(A NAND B) UND C") { a,b,c->!(a && b) && c },Gate("(A NOR B) ODER (B UND C)") { a,b,c->!(a || b) || (b && c) },
    Gate("NICHT A XOR (B ODER C)") { a,b,c->(!a)!=(b || c) })
internal fun logic(r:Random,level:Int):Ask {
    val g=listOf(simple,double,triple)[level-1].random(r)
    val a=r.nextBoolean(); val b=r.nextBoolean(); val c=r.nextBoolean()
    fun bit(x:Boolean)=if(x)"1" else "0"
    val v=g.value(a,b,c)
    val inputs=if(level==1)"A = ${bit(a)}, B = ${bit(b)}" else "A = ${bit(a)}, B = ${bit(b)}, C = ${bit(c)}"
    return PickAsk("Welchen Wert liefert der Ausdruck ${g.text}?",inputs,listOf("0","1"),if(v)1 else 0,"${g.text} ergibt bei $inputs: ${bit(v)}")
}

internal fun rule3(r:Random,level:Int):Ask = when(level) {
    1->{
        val (what,unit)=listOf("Lizenzen" to "€","Druckerpatronen" to "€","Monitore" to "€","Arbeitsstunden" to "€").random(r)
        val a=r.nextInt(2,9); val price=r.nextInt(3,60)*5; val b=r.nextInt(2,15).let { if(it==a)it+1 else it }
        FigureAsk("$a $what kosten ${num(a*price)} $unit. Was kosten $b $what bei gleichem Einzelpreis?","Proportional",
                "${a*price} ÷ $a × $b",unit,"Erst den Einzelpreis berechnen.")
    }
    2->{
        val days=listOf(12,18,24,30,36,48,60).random(r)
        val divisors=(2..12).filter { days%it==0 }
        val a=divisors.random(r); val b=divisors.filter { it!=a }.random(r)
        FigureAsk("$a Techniker benötigen für einen Rollout ${days/a} Tage. Die Arbeit ist frei teilbar. Wie lange brauchen $b gleich schnelle Techniker?","Antiproportional",
                "${days/a} × $a ÷ $b","Tage","Die Arbeit in Personentagen bleibt gleich.")
    }
    else->{
        val per=r.nextInt(2,9)*50
        val a=r.nextInt(2,7); val h=r.nextInt(2,6); val b=r.nextInt(2,9); val k=r.nextInt(2,9)
        val total=a*h*per
        FigureAsk("$a Drucker drucken in $h Stunden ${num(total)} Seiten. Wie viele Seiten schaffen $b baugleiche Drucker bei gleicher Leistung in $k Stunden?","Zusammengesetzt",
                "$total ÷ $a ÷ $h × $b × $k","Seiten","Erst die Leistung je Drucker und Stunde berechnen.",0)
    }
}

internal fun percent(r:Random,level:Int):Ask = when(level) {
    1->if(r.nextBoolean()) {
        val price=r.nextInt(8,80)*20; val p=listOf(5,10,15,20,25).random(r)
        FigureAsk("Wie viele Euro sparst du durch den Rabatt auf den Listenpreis?","${num(price)} € Listenpreis, $p % Rabatt","$price × $p ÷ 100","€")
    } else {
        val net=r.nextInt(4,90)*10
        FigureAsk("Ein Händler nennt den Nettopreis. Wie viel zahlst du einschließlich Umsatzsteuer?","${num(net)} € netto zuzüglich 19 % USt",
                "$net × 1,19","€","Brutto sind 119 % vom Nettopreis.")
    }
    2->if(r.nextBoolean()) {
        val net=r.nextInt(4,90)*10
        FigureAsk("Der Kassenbon weist den Bruttopreis aus. Wie hoch ist der Preis ohne Umsatzsteuer?","${num(net*1.19)} € brutto inkl. 19 % USt",
                "${num(net*1.19)} ÷ 1,19","€","Der Bruttopreis entspricht 119 %.")
    } else {
        val bill=r.nextInt(5,60)*100; val s=listOf(2,3).random(r)
        FigureAsk("Die Buchhaltung nutzt das vereinbarte Skonto fristgerecht. Welchen Betrag überweist sie?","Rechnung ${num(bill)} €, $s % Skonto",
                "$bill × (100 − $s) ÷ 100","€","Nach Skonto bleiben ${100-s} % zu zahlen.")
    }
    else->if(r.nextBoolean()) {
        val list=r.nextInt(5,40)*100; val rab=listOf(10,15,20).random(r); val s=listOf(2,3).random(r)
        FigureAsk("Die Buchhaltung nutzt das vereinbarte Skonto fristgerecht. Welchen Betrag überweist sie?","${num(list)} € Liste, $rab % Rabatt, dann $s % Skonto",
                "$list × ${num(1-rab/100.0)} × ${num(1-s/100.0)}","€","Das Skonto gilt für den bereits rabattierten Betrag.")
    } else {
        val (from,to)=listOf(4 to 5,5 to 6,8 to 10,10 to 12,20 to 25,2 to 3).random(r)
        FigureAsk("Um wie viel Prozent ist die Retourenquote gegenüber dem Ausgangswert relativ gestiegen?","von $from % auf $to %",
                "($to − $from) ÷ $from × 100","%","Teile die Änderung durch die Ausgangsquote.")
    }
}

/** A purchase calculation: list price, discount, cash discount and delivery costs to the purchase price. */
private fun bezug(r:Random):Ask {
    val list=r.nextInt(10,80)*50; val rab=listOf(5,10,15,20,25).random(r); val s=listOf(2,3).random(r); val bk=r.nextInt(2,20)*5
    return FigureAsk("Der Einkauf nutzt Rabatt und Skonto. Wie hoch ist der Bezugspreis einschließlich der ungekürzten Bezugskosten?","LEP ${num(list)} €, $rab % Rabatt, $s % Skonto, ${num(bk)} € Bezugskosten",
                "$list × ${num(1-rab/100.0)} × ${num(1-s/100.0)} + $bk","€","Bezugskosten erst nach Rabatt und Skonto addieren.")
}
/** A sales calculation: purchase price plus overheads plus profit to the cash sales price. */
private fun verkauf(r:Random):Ask {
    val bezug=r.nextInt(10,60)*20; val hk=listOf(20,25,30,40).random(r); val g=listOf(10,15,20,25).random(r)
    return FigureAsk("Der Händler schlägt den Gewinn auf die Selbstkosten auf. Wie hoch ist der Barverkaufspreis?","Bezugspreis ${num(bezug)} €, $hk % Handlungskosten, $g % Gewinn",
                "$bezug × ${num(1+hk/100.0)} × ${num(1+g/100.0)}","€","Den Gewinn auf die Selbstkosten aufschlagen.")
}

internal fun interest(r:Random,level:Int):Ask = when(level) {
    1->{
        val k=r.nextInt(2,50)*500; val p=listOf(2.0,2.5,3.0,4.0,5.0,6.0).random(r)
        FigureAsk("Ein Kredit läuft ein volles Jahr ohne Tilgung. Wie hoch sind die Zinsen in Euro?","${num(k)} € zu ${num(p)} %","$k × ${num(p)} ÷ 100","€")
    }
    2->{
        val k=r.nextInt(2,40)*1000; val p=listOf(3.0,4.0,4.5,6.0,9.0).random(r); val t=listOf(30,45,60,90,120,180).random(r)
        FigureAsk("Wie hoch sind die Zinsen für die angegebene Laufzeit? Rechne mit dem Jahreszinssatz und 360 Tagen pro Jahr.","${num(k)} € zu ${num(p)} % für $t Tage",
                "$k × ${num(p)} × $t ÷ 36000","€","360 Banktage und der Prozentfaktor 100 ergeben 36.000.")
    }
    else->{
        val nd=listOf(3,4,5,8,10).random(r); val ak=r.nextInt(2,40)*nd*120
        if(r.nextBoolean()) {
            val n=r.nextInt(1,nd)
            FigureAsk("Eine Maschine wird linear auf null abgeschrieben. Wie hoch ist der Restbuchwert nach ${if(n==1)"einem Jahr" else "$n Jahren"}?","Anschaffung ${num(ak)} €, Nutzungsdauer $nd Jahre",
                "$ak − $n × $ak ÷ $nd","€","Ziehe die lineare Abschreibung für $n Jahre ab.")
        } else {
            val month=r.nextInt(2,12)
            val names=listOf("Januar","Februar","März","April","Mai","Juni","Juli","August","September","Oktober","November","Dezember")
            FigureAsk("Eine Maschine wird linear auf null abgeschrieben. Wie hoch ist die monatsgenaue Abschreibung im Kaufjahr einschließlich des Kaufmonats?","${num(ak)} €, $nd Jahre, gekauft im ${names[month-1]}",
                "$ak ÷ $nd × (13 − $month) ÷ 12","€","Der Kaufmonat zählt mit, also ${13-month} Monate.")
        }
    }
}

/**
 * The mini games of a quiz round, encoded as "GAME:level". Chosen subjects bring their own games and the term games;
 * without a choice every game can come. [ramp] lets the level climb over the round, otherwise it grows from game to game.
 */
fun quizGames(subjects:List<Subject>,n:Int,seed:Int,ramp:Boolean,single:MoonGame?=null):List<String> {
    if(n<=0)return emptyList()
    val r=Random(seed)
    val pool=if(single!=null)listOf(single) else (if(subjects.isEmpty())MoonGame.entries else subjects.flatMap { gamesFor(it) }+termGames).distinct().shuffled(r)
    return List(n) { k->
        val level=if(ramp)1+k*3/n else minOf(3,1+k)
        "${pool[k%pool.size].name}:$level"
    }
}
