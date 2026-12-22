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
    SUBNET("IPv4-Subnetze","Masken, Präfixe, Teilnetze und Netzadressen."),
    IPV6("IPv6","Adressen kürzen, ausschreiben und Netze zählen."),
    OSI("OSI-Modell","Schichten ordnen und Beispiele zuordnen."),
    PORTS("Ports","Dienste ihren Standardports zuordnen."),
    DATA("Datenmengen","Einheiten, Übertragung, Bilder und Sicherungen."),
    RAID("RAID","Kapazität, Kosten und Ausfallsicherheit."),
    POWER("Strom und Energie","Leistung, Verbrauch und Stromkosten."),
    LOGIC("Logikgatter","Ausdrücke und Bedingungen auswerten."),
    FORMULA("Formel-Baukasten","Bausteine an die richtige Stelle der Formel setzen."),
    RULE3("Dreisatz","Dreisatz, Verteilung und Lagerbestand."),
    PERCENT("Prozente","Rabatt, Steuer, Wachstum und Nutzwert."),
    TRADE("Kalkulation","Preise kalkulieren, Angebote und Break-even."),
    INTEREST("Zinsen und AfA","Zinsen, Abschreibung und Rentabilität."),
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
    recipe("Gesamtkosten = [Fixkosten] + [variable Kosten]",Subject.BWL,Subject.PROJEKTE),
    recipe("Umsatzrentabilität in % = [Gewinn] ÷ [Umsatzerlöse] × [100]",Subject.BWL,Subject.MARKETING),
    recipe("Meldebestand = [Tagesverbrauch] × [Lieferzeit] + [Mindestbestand]",Subject.BESCHAFFUNG),
    recipe("Durchschnittliche Lagerdauer = [360 Tage] ÷ [Umschlagshäufigkeit]",Subject.BESCHAFFUNG),
    recipe("Selbstkosten = [Bezugspreis] + [Handlungskosten]",Subject.BWL,Subject.BESCHAFFUNG),
    recipe("Barverkaufspreis = [Selbstkosten] + [Gewinnzuschlag]",Subject.BWL),
    recipe("Eigenkapital = [Vermögen] − [Schulden]",Subject.BWL),
    recipe("Eigenkapitalquote in % = [Eigenkapital] ÷ [Bilanzsumme] × [100]",Subject.BWL),
    recipe("Liquidität 1. Grades in % = [flüssige Mittel] ÷ [kurzfristige Schulden] × [100]",Subject.BWL),
    recipe("Skontobetrag = [Rechnungsbetrag] × [Skontosatz] ÷ [100]",Subject.BESCHAFFUNG,Subject.WISO),
    recipe("Conversion-Rate in % = [Bestellungen] ÷ [Seitenaufrufe] × [100]",Subject.MARKETING,Subject.DATENANALYSE),
    recipe("Klickrate in % = [Klicks] ÷ [Einblendungen] × [100]",Subject.MARKETING,Subject.DATENANALYSE),
    recipe("Marktanteil in % = [eigener Absatz] ÷ [Absatz aller Anbieter] × [100]",Subject.MARKETING),
    recipe("Risikowert = [Eintrittswahrscheinlichkeit] × [Schadenshöhe]",Subject.PROJEKTE,Subject.SICHERHEIT),
    recipe("Projektdauer = [Aufwand in Personentagen] ÷ [Personen im Team]",Subject.PROJEKTE,Subject.SOFTWARE),
    recipe("Nutzwert = [Gewichtung] × [Punkte]",Subject.PROJEKTE,Subject.BESCHAFFUNG),
    recipe("RAID 5 nutzbar = [Anzahl der Platten − 1] × [Plattengröße]",Subject.ARBEITSPLATZ,Subject.SICHERHEIT),
    recipe("Datenmenge der Videoaufnahme = [Bitrate] × [Aufnahmedauer]",Subject.DIGITALISIERUNG,Subject.ARBEITSPLATZ),
    recipe("Stromkosten = [Verbrauch in kWh] × [Preis je kWh]",Subject.ARBEITSPLATZ,Subject.DIGITALISIERUNG)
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
private fun steps(title:String,subjects:Set<Subject>,vararg items:String)=Ladder(title,items.toList(),items.indices.map { "${it+1}" },subjects)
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
        setOf(Subject.BWL,Subject.MARKETING)),
    steps("Vom Barverkaufspreis zur Preisliste",setOf(Subject.BWL,Subject.MARKETING),"Barverkaufspreis","+ Kundenskonto","= Zielverkaufspreis","+ Kundenrabatt","= Listenverkaufspreis"),
    steps("Nutzwertanalyse",setOf(Subject.PROJEKTE,Subject.BESCHAFFUNG),"Kriterien festlegen","Kriterien gewichten","Punkte vergeben","Punkte × Gewicht rechnen","Summen vergleichen"),
    steps("Datenmengen von klein nach groß",setOf(Subject.ARBEITSPLATZ,Subject.DATENANALYSE),"Bit","Byte","Kilobyte","Megabyte","Gigabyte","Terabyte"),
    steps("Netze von klein nach groß",setOf(Subject.NETZWERKE),"PAN","LAN","MAN","WAN","GAN"),
    steps("DHCP-Ablauf",setOf(Subject.NETZWERKE),"Discover","Offer","Request","Acknowledge"),
    steps("Risikomanagement",setOf(Subject.PROJEKTE,Subject.SICHERHEIT),"Risiken erkennen","Risiken bewerten","Maßnahmen planen","Maßnahmen umsetzen","Wirkung überwachen"),
    steps("ETL und Auswertung",setOf(Subject.DATENANALYSE,Subject.DATENBANKEN),"Daten extrahieren","Daten transformieren","Daten laden","Daten auswerten"),
    steps("Datenbank entwerfen",setOf(Subject.DATENBANKEN,Subject.SOFTWARE),"Anforderungen sammeln","ER-Modell zeichnen","Tabellen ableiten","Tabellen anlegen","Daten einfügen"),
    steps("Produktlebenszyklus",setOf(Subject.MARKETING,Subject.BWL),"Einführung","Wachstum","Reife","Sättigung","Rückgang"),
    steps("AIDA-Modell",setOf(Subject.MARKETING),"Attention: Aufmerksamkeit","Interest: Interesse","Desire: Wunsch","Action: Kauf"),
    steps("Vom Brutto zum Netto",setOf(Subject.WISO),"Bruttolohn","− Lohnsteuer","− Sozialversicherung","= Nettolohn"),
    steps("Prozess verbessern",setOf(Subject.PROZESSE,Subject.DIGITALISIERUNG),"Ist-Prozess aufnehmen","Schwachstellen finden","Soll-Prozess entwerfen","Umstellung durchführen","Ergebnis messen"),
    steps("Vom Beleg zur Bilanz",setOf(Subject.BWL),"Beleg","Buchungssatz","Konto","Abschluss der Konten","Bilanz"),
    steps("Wareneingang",setOf(Subject.BESCHAFFUNG),"Lieferschein prüfen","Pakete zählen","Annahme quittieren","Inhalt prüfen","Ware einlagern")
)

/** Examples to sort into groups. */
private class Deck(val title:String,val bins:List<String>,val items:List<Pair<String,Int>>,val subjects:Set<Subject>)
private val decks=listOf(
    Deck("Welches Schutzziel?",listOf("Vertraulichkeit","Integrität","Verfügbarkeit"),listOf(
        "Festplattenverschlüsselung" to 0,"Zugriffsrechte nach Rollen" to 0,"VPN-Tunnel" to 0,"Bildschirmsperre" to 0,
        "Prüfsumme beim Download" to 1,"Digitale Signatur" to 1,"Hashwert vergleichen" to 1,"Änderungsprotokoll" to 1,
        "Unterbrechungsfreie Stromversorgung" to 2,"RAID 1" to 2,"Tägliches Backup" to 2,"Redundanter Server" to 2,
        "Verschlüsselte E-Mail" to 0,"Aktenschrank abschließen" to 0,"Zwei-Faktor-Anmeldung" to 0,"Vier-Augen-Prinzip bei Änderungen" to 1,"Versionierung von Dokumenten" to 1,"Blockchain-Einträge" to 1,"Zweite Internetleitung" to 2,"Notstromaggregat" to 2,"Wartungsvertrag mit 4 Stunden Reaktion" to 2),setOf(Subject.SICHERHEIT)),
    Deck("Aktiva oder Passiva?",listOf("Aktiva","Passiva"),listOf(
        "Gebäude" to 0,"Fuhrpark" to 0,"Bankguthaben" to 0,"Forderungen aus Lieferungen" to 0,"Warenvorräte" to 0,"Server und Notebooks" to 0,
        "Eigenkapital" to 1,"Darlehen der Bank" to 1,"Verbindlichkeiten aus Lieferungen" to 1,"Rückstellungen" to 1,"Hypothek" to 1,
        "Kassenbestand" to 0,"Maschinen" to 0,"Grundstücke" to 0,"Büromöbel" to 0,"Gezeichnetes Kapital" to 1,"Gewinnrücklagen" to 1,"Kontokorrentkredit" to 1,"Verbindlichkeiten beim Finanzamt" to 1),setOf(Subject.BWL)),
    Deck("Fixe oder variable Kosten?",listOf("Fix","Variabel"),listOf(
        "Büromiete" to 0,"Gehälter der Verwaltung" to 0,"Versicherungsbeitrag" to 0,"Leasingrate" to 0,"Softwarelizenz pro Jahr" to 0,
        "Materialkosten" to 1,"Verpackung je Stück" to 1,"Versandkosten" to 1,"Verkaufsprovision" to 1,"Strom der Fertigung" to 1,
        "Grundgebühr der Internetleitung" to 0,"Gebäudereinigung zum Festpreis" to 0,"Lineare Abschreibung" to 0,"Stücklohn" to 1,"Zahlungsgebühr je Bestellung" to 1,"Wareneinsatz" to 1),setOf(Subject.BWL,Subject.BESCHAFFUNG)),
    Deck("Welches Cloud-Modell?",listOf("IaaS","PaaS","SaaS"),listOf(
        "Virtuelle Server mieten" to 0,"Speicherplatz als Dienst" to 0,"Virtuelles Netzwerk" to 0,
        "Laufzeitumgebung für eigene Apps" to 1,"Datenbank als Dienst" to 1,"Entwicklungsplattform" to 1,
        "Office im Browser" to 2,"Webmail" to 2,"CRM als Online-Dienst" to 2,
        "Lastverteiler als Dienst" to 0,"Rechenleistung nach Stunden" to 0,"Web-App ohne eigenen Server veröffentlichen" to 1,"Verwaltete Container-Laufzeit" to 1,"Videokonferenz im Browser" to 2,"Buchhaltung als Online-Dienst" to 2,"Online-Ticketsystem im Abo" to 2),setOf(Subject.DIGITALISIERUNG,Subject.ARBEITSPLATZ)),
    Deck("Welcher Vertrag?",listOf("Kaufvertrag","Werkvertrag","Dienstvertrag"),listOf(
        "Kauf von zehn Notebooks" to 0,"Kauf von Softwarelizenzen" to 0,"Kauf eines Druckers" to 0,
        "Erstellung einer Website" to 1,"Programmierung nach Pflichtenheft" to 1,"Einrichtung eines Netzwerks mit Abnahme" to 1,
        "IT-Support nach Stunden" to 2,"Schulung der Mitarbeiter" to 2,"Beratung ohne Erfolgsgarantie" to 2,
        "Kauf eines gebrauchten Servers" to 0,"Bestellung von Toner" to 0,"Reparatur eines Notebooks" to 1,"Druck von 500 Flyern nach Vorlage" to 1,"Arbeitsvertrag" to 2,"Laufende Betreuung ohne festes Ergebnis" to 2),setOf(Subject.WISO,Subject.BESCHAFFUNG)),
    Deck("TCP oder UDP?",listOf("TCP","UDP"),listOf(
        "HTTPS-Webseite" to 0,"SSH-Verbindung" to 0,"E-Mail per SMTP" to 0,"Dateitransfer per FTP" to 0,
        "DNS-Abfrage" to 1,"DHCP-Adressvergabe" to 1,"Sprachdaten bei VoIP" to 1,"Zeitabgleich per NTP" to 1,"Live-Stream" to 1,
        "E-Mail abrufen per IMAP" to 0,"Datenbankverbindung" to 0,"Dateifreigabe per SMB" to 0,"Dateitransfer per TFTP" to 1,"Netzüberwachung per SNMP" to 1,"Bewegungsdaten im Onlinespiel" to 1),setOf(Subject.NETZWERKE)),
    Deck("Personenbezogen nach DSGVO?",listOf("Ja","Nein"),listOf(
        "Name und Anschrift" to 0,"Private E-Mail-Adresse" to 0,"IP-Adresse eines Kunden" to 0,"Kfz-Kennzeichen" to 0,"Personalnummer" to 0,
        "Anonymisierte Statistik" to 1,"Wetterdaten" to 1,"Umsatz einer GmbH" to 1,"Durchschnittsalter aller Kunden" to 1,
        "Foto eines Mitarbeiters" to 0,"Standort eines Diensthandys" to 0,"Krankmeldung" to 0,"Preisliste" to 1,"Öffnungszeiten" to 1,"Anzahl der Besucher pro Tag" to 1),setOf(Subject.SICHERHEIT,Subject.WISO)),
    Deck("Symmetrisch oder asymmetrisch?",listOf("Symmetrisch","Asymmetrisch"),listOf(
        "AES" to 0,"DES" to 0,"Ein gemeinsamer Schlüssel" to 0,"Blowfish" to 0,
        "RSA" to 1,"Schlüsselpaar aus öffentlich und privat" to 1,"Elliptische Kurven" to 1,"Diffie-Hellman" to 1,
        "3DES" to 0,"ChaCha20" to 0,"Schnell bei großen Datenmengen" to 0,"ElGamal" to 1,"Mit dem öffentlichen Schlüssel des Empfängers verschlüsseln" to 1,"Digitale Signatur erstellen" to 1),setOf(Subject.SICHERHEIT)),
    Deck("Welche Marktform?",listOf("Polypol","Oligopol","Monopol"),listOf(
        "Viele Bäckereien in einer Stadt" to 0,"Viele Anbieter von USB-Kabeln" to 0,"Wochenmarkt" to 0,
        "Wenige Mobilfunknetze" to 1,"Wenige Hersteller von Prozessoren" to 1,"Wenige Ölkonzerne" to 1,
        "Ein einziger Netzbetreiber im Ort" to 2,"Patentgeschütztes Medikament" to 2,"Staatliche Briefzustellung früher" to 2,
        "Viele Pendler suchen Mitfahrer" to 0,"Devisenmarkt" to 0,"Wenige Hersteller von Flugzeugen" to 1,"Wenige Betriebssysteme für Handys" to 1,"Einziges Wasserwerk der Region" to 2,"Einziger Anbieter einer neuen Technik" to 2),setOf(Subject.MARKETING,Subject.WISO)),
    Deck("Primär- oder Sekundärforschung?",listOf("Primär","Sekundär"),listOf(
        "Kundenbefragung" to 0,"Interview" to 0,"Beobachtung im Laden" to 0,"Testkauf" to 0,
        "Statistisches Bundesamt" to 1,"Branchenbericht" to 1,"Eigene Umsatzstatistik" to 1,"Fachzeitschrift" to 1,
        "Online-Umfrage" to 0,"Fokusgruppe" to 0,"A/B-Test im eigenen Shop" to 0,"Studie eines Verbands" to 1,"Geschäftsberichte der Konkurrenz" to 1,"Zahlen der Handelskammer" to 1),setOf(Subject.MARKETING,Subject.DATENANALYSE)),
    Deck("Hardware oder Software?",listOf("Hardware","Software"),listOf(
        "Mainboard" to 0,"Netzteil" to 0,"Switch" to 0,"Grafikkarte" to 0,
        "Betriebssystem" to 1,"Treiber" to 1,"Firmware-Update" to 1,"Tabellenkalkulation" to 1,
        "Arbeitsspeicher" to 0,"Docking-Station" to 0,"Barcodescanner" to 0,"Virenscanner" to 1,"Browser" to 1,"Datenbanksystem" to 1),setOf(Subject.ARBEITSPLATZ,Subject.SOFTWARE)),
    Deck("Stammdaten oder Bewegungsdaten?",listOf("Stammdaten","Bewegungsdaten"),listOf(
        "Kundenanschrift" to 0,"Artikelbezeichnung" to 0,"Bankverbindung eines Lieferanten" to 0,"Personalnummer" to 0,
        "Bestellung vom Montag" to 1,"Rechnungsbetrag" to 1,"Lagerzugang" to 1,"Zahlungseingang" to 1,
        "Lieferantennummer" to 0,"Geburtsdatum eines Mitarbeiters" to 0,"Mengeneinheit eines Artikels" to 0,"Lieferschein" to 1,"Arbeitsstunden vom Dienstag" to 1,"Reklamation" to 1),setOf(Subject.DATENBANKEN,Subject.PROZESSE,Subject.BWL)),
    Deck("Lastenheft oder Pflichtenheft?",listOf("Lastenheft","Pflichtenheft"),listOf(
        "Schreibt der Auftraggeber" to 0,"Beschreibt, was gebraucht wird" to 0,"Grundlage für die Ausschreibung" to 0,"Wünsche an die neue Software" to 0,"Entsteht zuerst" to 0,"Schreibt der Auftragnehmer" to 1,"Beschreibt, wie es umgesetzt wird" to 1,"Technisches Konzept" to 1,"Grundlage für die Abnahme" to 1,"Antwort auf die Anforderungen" to 1),setOf(Subject.PROJEKTE,Subject.SOFTWARE)),
    Deck("Einzel- oder Gemeinkosten?",listOf("Einzelkosten","Gemeinkosten"),listOf(
        "Material für einen Auftrag" to 0,"Fertigungslohn für ein Produkt" to 0,"Sonderwerkzeug für einen Auftrag" to 0,"Fracht für eine Bestellung" to 0,"Fremdleistung für ein Projekt" to 0,"Hausmeister" to 1,"Miete der Verwaltung" to 1,"Gehalt der Geschäftsführung" to 1,"Heizung im Lager" to 1,"Versicherung des Gebäudes" to 1),setOf(Subject.BWL)),
    Deck("Welcher Zweig der Sozialversicherung?",listOf("Rente","Unfall","Arbeitslosen"),listOf(
        "Altersrente" to 0,"Rente bei Erwerbsminderung" to 0,"Witwenrente" to 0,"Sturz auf dem Arbeitsweg" to 1,"Berufskrankheit" to 1,"Beitrag zahlt nur der Arbeitgeber" to 1,"Geld nach einer Kündigung" to 2,"Kurzarbeitergeld" to 2,"Vermittlung durch die Agentur für Arbeit" to 2),setOf(Subject.WISO)),
    Deck("Klassisch oder agil?",listOf("Klassisch","Agil"),listOf(
        "Wasserfallmodell" to 0,"V-Modell" to 0,"Gantt-Diagramm für das ganze Projekt" to 0,"Fester Umfang von Anfang an" to 0,"Netzplan" to 0,"Sprint" to 1,"Product Owner" to 1,"Daily" to 1,"Backlog" to 1,"Retrospektive" to 1),setOf(Subject.PROJEKTE,Subject.SOFTWARE)),
    Deck("Welches Marketing-Instrument?",listOf("Preis","Vertrieb","Kommunikation"),listOf(
        "Mengenrabatt" to 0,"Einführungspreis" to 0,"Skonto für Kunden" to 0,"Eigener Onlineshop" to 1,"Verkauf über Händler" to 1,"Lieferdienst" to 1,"Newsletter" to 2,"Plakatwerbung" to 2,"Beitrag in sozialen Medien" to 2),setOf(Subject.MARKETING)),
    Deck("Eingabe oder Ausgabe?",listOf("Eingabe","Ausgabe"),listOf(
        "Tastatur" to 0,"Scanner" to 0,"Mikrofon" to 0,"Webcam" to 0,"Grafiktablett" to 0,"Monitor" to 1,"Drucker" to 1,"Lautsprecher" to 1,"Beamer" to 1,"Plotter" to 1),setOf(Subject.ARBEITSPLATZ)),
    Deck("Welche Kardinalität?",listOf("1:1","1:n","n:m"),listOf(
        "Mitarbeiter und eigener Dienstausweis" to 0,"Land und Hauptstadt" to 0,"Kunde und seine Rechnungen" to 1,"Abteilung und ihre Mitarbeiter" to 1,"Raum und seine Geräte" to 1,"Artikel und Bestellungen" to 2,"Schüler und Kurse" to 2,"Autoren und Bücher" to 2),setOf(Subject.DATENBANKEN)),
    Deck("Welche Pflicht im Kaufvertrag?",listOf("Verkäufer","Käufer"),listOf(
        "Ware übergeben" to 0,"Eigentum verschaffen" to 0,"Ware ohne Mängel liefern" to 0,"Pünktlich liefern" to 0,"Kaufpreis zahlen" to 1,"Ware abnehmen" to 1,"Ware prüfen und Mängel rügen" to 1,"Zahlungsziel einhalten" to 1),setOf(Subject.BESCHAFFUNG,Subject.WISO)),
    Deck("Strukturierte Daten?",listOf("Strukturiert","Unstrukturiert"),listOf(
        "Tabelle mit Kundennummern" to 0,"CSV-Export" to 0,"Lagerliste" to 0,"Kontobewegungen" to 0,"Messwerte mit Zeitstempel" to 0,"Foto" to 1,"Videoaufnahme" to 1,"Freitext einer E-Mail" to 1,"Sprachnachricht" to 1,"Eingescannter Brief" to 1),setOf(Subject.DATENANALYSE,Subject.DATENBANKEN,Subject.DIGITALISIERUNG)),
    Deck("Welche Prozessart?",listOf("Führung","Kern","Unterstützung"),listOf(
        "Strategie festlegen" to 0,"Jahresziele planen" to 0,"Budget freigeben" to 0,"Kundenauftrag abwickeln" to 1,"Produkt entwickeln" to 1,"Ware verkaufen" to 1,"Gehälter abrechnen" to 2,"IT betreuen" to 2,"Personal einstellen" to 2),setOf(Subject.PROZESSE))
)

private val portList=listOf("HTTP" to 80,"HTTPS" to 443,"SSH" to 22,"DNS" to 53,"SMTP" to 25,"FTP" to 21,
    "POP3" to 110,"IMAP" to 143,"DHCP-Server" to 67,"Telnet" to 23,"RDP" to 3389,
    "SNMP" to 161,"LDAP" to 389,"SMB" to 445,"NTP" to 123,"IMAPS" to 993,"SMTPS" to 465,"DHCP-Client" to 68,"POP3S" to 995,"LDAPS" to 636,"Syslog" to 514,
    "TFTP" to 69,"Kerberos" to 88,"SIP" to 5060,"MySQL" to 3306,"PostgreSQL" to 5432,"Microsoft SQL Server" to 1433)
private val osiLayers=listOf("1 Bitübertragung","2 Sicherung","3 Vermittlung","4 Transport","5 Sitzung","6 Darstellung","7 Anwendung")
private val osiExamples=listOf(
    listOf("Kabel, Hub","Repeater","Glasfaser","Stecker RJ45","Signale und Bits"),
    listOf("Switch","MAC-Adresse","Frames","Ethernet","Bridge","VLAN"),
    listOf("Router","IP-Adresse","Pakete","ICMP, Ping","Wegewahl"),
    listOf("TCP","UDP","Portnummer","Segmente","Bestätigung des Empfangs"),
    listOf("Sitzungsaufbau","RPC","NetBIOS","Dialogsteuerung"),
    listOf("Zeichensätze","Datenkompression","Umwandlung von Formaten","JPEG, ASCII"),
    listOf("HTTP","DNS","SMTP","FTP","Webbrowser spricht mit Server"))
private val tcpLayers=listOf("Netzzugang","Internet","Transport","Anwendung")
private val tcpExamples=listOf(listOf("Ethernet","WLAN","MAC-Adresse","Netzwerkkarte"),listOf("IP","ICMP","Router","IPv6-Adresse"),
    listOf("TCP","UDP","Portnummer"),listOf("HTTP","DNS","SMTP","IMAP","SSH"))
/** One example each for [n] different layers. */
private fun layerMatch(r:Random,names:List<String>,examples:List<List<String>>,n:Int,misses:Int):Play {
    val layers=names.indices.shuffled(r).take(n)
    return MatchPlay(layers.map { examples[it].random(r) },layers.map { names[it] },misses,"Tippe ein Beispiel und dann seine Schicht.",wordy=false)
}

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
            val pool=portList.take(listOf(8,17,portList.size)[l-1]).shuffled(r).take(l+2)
            MatchPlay(pool.map { it.first },pool.map { "Port ${it.second}" },if(l==3)1 else 2,"Tippe einen Dienst und dann seinen Port.")
        }
        MoonGame.OSI->when(l) {
            1->if(r.nextInt(3)==0)ladders[1].let { LadderPlay(it.title,it.items,it.labels,2) } else layerMatch(r,tcpLayers,tcpExamples,if(r.nextBoolean())3 else 4,2)
            2->if(r.nextInt(3)==0)ladders[0].let { LadderPlay(it.title,it.items,it.labels,2) } else layerMatch(r,osiLayers,osiExamples,4,2)
            else->layerMatch(r,osiLayers,osiExamples,5,1)
        }
        MoonGame.ORDER->{
            val pool=ladders.drop(2).filter { it.title!="Bezugskalkulation" && (l>1 || it.items.size<=5) }
            val pick=prefer(pool) { subject in it.subjects }.first()
            LadderPlay(pick.title,pick.items,pick.labels,listOf(2,2,1)[l-1])
        }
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
        else->if(spec.game==MoonGame.TRADE && l==1 && r.nextInt(4)==0)ladders[2].let { LadderPlay(it.title,it.items,it.labels,2) } else {
            val asks=dealSums(spec.game,l,if(spec.game==MoonGame.LOGIC)l+3 else 3,r)
            SeriesPlay(asks,if(l==3)asks.size else asks.size-1)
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
