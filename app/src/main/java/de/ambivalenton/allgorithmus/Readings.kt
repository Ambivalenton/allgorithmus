package de.ambivalenton.allgorithmus

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow

/*
 * What a module is worth right now, short enough for its label: "+35" colour, "+4" or "×2,5" multiplier, "+10/30" where
 * it depends on the card. On board the numbers follow the flight, so a module that grows simply shows its new number.
 */

/** What a number on a module counts. [glyph] is the sign beside it, −1 for none; [word] is read aloud. */
enum class Measure(val glyph:Int,val word:String) {
    COLOUR(G.DROP,"Farbe"), MULT(6,"Multiplikator"), FACTOR(-1,"Multiplikator"), SPARK(G.COIN,"Funken"), CARD(G.CARDS,"Handkarte"),
    SWAP(G.SWAP,"Tausch"), TURN(20,"Versuch"), SLOT(12,"Modulplatz"), LIFE(7,"Leben"), SHIELD(G.SHIELD,"Serie geschützt"),
    STAR(19,"Stufe"), GOAL(G.TARGET,"Ziel"), TIME(G.TIME,"Sekunden"), MODULE(2,"Module"), PLAIN(-1,"")
}
/** One number on a module. */
data class Reading(val text:String,val measure:Measure)

private fun plain(x:Double):String=if(x>=1e4)short(x).replace(" Mio."," M").replace(" Tsd."," T").replace(" Mrd."," G") else factorText(x)
private fun plus(x:Double,m:Measure)=Reading("+"+plain(x),m)
private fun times(x:Double)=Reading("×"+plain(x),Measure.FACTOR)
/** Two values of one module: the usual one and the better one for the right card. */
private fun either(a:Double,b:Double,m:Measure)=Reading("+"+plain(a)+"/"+plain(b),m)

/**
 * The numbers on module [m]. Off board ([aboard] false, in the shop) a module that starts at nothing shows its step
 * instead: "+4" for a Kaizen that has not learned anything yet.
 */
fun Voyage.readings(m:Owned,aboard:Boolean=true):List<Reading> {
    val f=fight?.takeIf { phase==Phase.FIGHT }
    val b=m.tuning.extra(m.upgrades)
    val i=modules.indexOfFirst { it.uid==m.uid }
    fun colour(x:Double)=listOf(plus(x+b,Measure.COLOUR))
    fun colours(low:Double,high:Double)=listOf(either(low+b,high+b,Measure.COLOUR))
    fun mult(x:Double)=listOf(plus(x+b,Measure.MULT))
    fun mults(low:Double,high:Double)=listOf(either(low+b,high+b,Measure.MULT))
    fun factor(x:Double)=listOf(times(x+b))
    /** A factor that grows with the flight: an upgrade counts once it is above 1. */
    fun live(x:Double)=listOf(times(if(x>1)x+b else x))
    /** A bonus that grows with the flight; [step] is what the shop shows while it is still nothing. */
    fun growing(x:Double,step:Double,measure:Measure)=listOf(plus(if(x>0 || aboard)x else step,measure))
    /** The part an upgrade gives a module whose own work is not a number of points. */
    fun List<Reading>.tuned()=if(m.upgrades==0L)this else this+plus(b,if(m.tuning.stat==Boost.INCOME)Measure.SPARK else Measure.MULT)
    fun one(text:String,measure:Measure)=listOf(Reading(text,measure))
    val turns=(f?.turns ?: turnsFor(emptyList()))-1
    return when(m.key) {
        "paragrafenreiter"->colour(40.0)
        "taschenrechner","checkliste","corporatedesign"->colour(35.0)
        "ping"->colour(45.0)
        "glossar"->colours(10.0,30.0)
        "zehnfinger"->colours(8.0,40.0)
        "handbuch"->colours(15.0,50.0)
        "faktencheck"->colours(10.0,60.0)
        "wetterballon"->colour(10.0)
        "lastenheft"->colour(if(has("pflichtenheft"))60.0 else 20.0)
        "deckungsbeitrag"->(5.0*(funds-10).coerceIn(0,20)).let { growing(if(it>0)it+b else 0.0,5.0,Measure.COLOUR) }
        "cache"->growing(if(lastEnergy>0)lastEnergy+b else 0.0,0.0,Measure.COLOUR)
        "ergonomie"->listOf(plus((15.0+b)*turns,Measure.COLOUR))
        "reserve"->listOf(plus((6.0+b)*(f?.swaps ?: swapsFor(emptyList())),Measure.COLOUR))
        "volumenlizenz"->listOf(plus((10.0+b)*(modules.size+(if(aboard)0 else 1)),Measure.COLOUR))
        "stapel"->{
            val run=f?.played?.lastOrNull()?.takeIf { it.correct }?.let { l->f.played.takeLastWhile { it.correct && it.format==l.format }.size } ?: 0
            listOf(plus((12.0+b)*(run+1),Measure.COLOUR))
        }
        "rgb"->(20.0*coloured).let { growing(if(it>0)it+b else 0.0,20.0,Measure.COLOUR) }
        "kaufvertrag","werkvertrag","dienstvertrag"->colour(if(m.key=="kaufvertrag")40.0 else 20.0)+
            (if(contracts.all { has(it) } && modules.first { it.key in contracts }.uid==m.uid)listOf(times(3.0)) else emptyList())

        "primaerschluessel","sla"->mult(3.0)
        "changemanagement"->mult(2.0)
        "pflichtenheft"->mult(if(has("lastenheft"))5.0 else 2.0)
        "nutzwertanalyse"->mults(1.0,5.0)
        "kanban"->mult(4.0)+Reading("−1",Measure.CARD)
        "fehlerkultur"->mults(1.0,6.0)
        "matrixorganisation"->mult(4.0)
        "ticketsystem"->mults(1.0,3.0)
        "dailyscrum"->growing((1.0+b)*(f?.let { it.turnsMax-it.turns } ?: 0),1.0+b,Measure.MULT)
        "farbtiefe"->(if(f==null)0.0 else 2*floor(4*(f.score/f.target).coerceIn(0.0,1.0))).let { growing(if(it>0)it+b else 0.0,2.0,Measure.MULT) }
        "vieraugen"->mult(6.0)
        "stichprobe"->one("+"+plain(b)+"–"+plain(6+b),Measure.MULT)
        "adakern"->listOf(plus(5.0*(modules.size+(if(aboard)0 else 1))+b,Measure.MULT))

        "schnittstelle","breakeven","zweifaktor"->factor(2.0)
        "wiederanlauf"->factor(2.5)
        "kritischerpfad","kiassistent","pruefungsamt"->factor(3.0)
        "kaltstart"->factor(10.0)
        // Bought now, the module itself takes one of the free slots and counts as one more.
        "datensparsamkeit"->live(1.0+(freeSlots-(if(aboard)0 else 1)).coerceAtLeast(0))
        "netzwerkeffekt"->live(1.25.pow(max(0,modules.size+(if(aboard)0 else 1)-3)))
        "bigdata"->live(1+.1*(cards/10))
        "blockchain"->live(1+.1*streak)
        "pruefungsfieber"->live(max(2.0,system.toDouble()))
        "rekursion"->live(streak+1.0)
        "pareto"->listOf(times(2.0),times(.8)).tuned()

        "raid1","digitalerzwilling"->{
            val s=if(aboard)source(i) else if(m.key=="digitalerzwilling" && modules.isNotEmpty())source(modules.lastIndex) else -1
            // Only what works on the points or the clock can be copied, not a slot or a price.
            if(s<0 || modules[s].key in unique)one("1:1",Measure.PLAIN)
            else readings(modules[s])+(if(m.upgrades>0)listOf(times(1+b)) else emptyList())
        }
        "raid0"->one("‹2×›",Measure.PLAIN).tuned()
        "mehrkern"->one("2×",Measure.MODULE).tuned()
        "quantencomputer"->listOf(Reading("=",Measure.COLOUR),Reading("=",Measure.MULT)).tuned()

        "skonto"->one("−$SKONTO",Measure.SPARK).tuned()
        "zinseszins"->one("+${if(aboard)m.counter else 1}",Measure.SPARK).tuned()
        "leasing"->one("−2",Measure.SPARK).tuned()
        "makeorbuy"->one("0/+3",Measure.SPARK).tuned()
        "tagesgeld"->listOf(plus(2+b,Measure.SPARK))
        "mengenrabatt"->one("−1",Measure.SPARK).tuned()
        "crowdfunding"->one("+1",Measure.SPARK).tuned()
        "mahnwesen"->one("+3",Measure.SPARK).tuned()
        "monopol"->one("1",Measure.SPARK).tuned()

        "cloudabo"->listOf(Reading("+1",Measure.SLOT),Reading("−1",Measure.SPARK)).tuned()
        "backup"->one("1×",Measure.LIFE).tuned()
        "hochverfuegbar"->one(if(aboard && m.param==system)"0×" else "1×",Measure.LIFE).tuned()
        "firewall"->one("${if(f!=null)f.shields.count { it=="Firewall" } else 1}×",Measure.SHIELD).tuned()
        "loadbalancer"->listOf(Reading("+1",Measure.SWAP))+(if(m.upgrades>0)listOf(plus(b*(f?.swaps ?: swapsFor(emptyList())),Measure.COLOUR)) else emptyList())
        "ueberstunden"->listOf(Reading("+1",Measure.TURN),Reading("+20 %",Measure.GOAL)).tuned()
        "homeoffice"->one("+1",Measure.CARD).tuned()
        "pufferzeit"->one("+"+plain(RUSH_EXTRA+floor(b))+" s",Measure.TIME)

        "kaizen"->{
            // One number while every format has learned the same, otherwise from the least to the most.
            val low=Format.entries.minOf { m.bonus[it] ?: 0 }*(1+b)
            val high=Format.entries.maxOf { m.bonus[it] ?: 0 }*(1+b)
            if(low==high)growing(low,4.0,Measure.COLOUR) else one("+"+plain(low)+"–"+plain(high),Measure.COLOUR)
        }
        "lessonslearned","wissensdatenbank"->growing(m.counter*(1+b),3.0,Measure.COLOUR)
        "velocity","retrospektive","ausbilderin"->growing(m.counter*(1+b),1.0,Measure.MULT)
        "zertifikat"->one("+1",Measure.STAR).tuned()
        "opensource"->one("+1",Measure.STAR).tuned()
        else->error("Anzeige fehlt für ${m.key}")
    }
}
/** Modules whose work cannot be copied: slots, prices, shields and everything else outside the points of an answer. */
internal val unique=setOf("cloudabo","backup","hochverfuegbar","firewall","loadbalancer","ueberstunden","homeoffice","zertifikat","opensource",
    "skonto","zinseszins","leasing","makeorbuy","tagesgeld","mengenrabatt","monopol","raid0","mehrkern","pareto")

/** The numbers of a module that is still in the shop, as it would work on board right now. */
fun Voyage.readings(d:ModuleDef)=readings(Owned(-1,d.key),false)
/** The numbers of a module outside any flight, such as in the collection. */
private val nowhere by lazy { voyage(1,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L,"").copy(modules=emptyList()) }
fun readings(d:ModuleDef)=nowhere.readings(d)
/** "+35 Farbe, ×3 Multiplikator" for TalkBack. */
fun List<Reading>.spoken()=joinToString { (it.text.replace("−","minus ").replace("×"," mal ").trim()+" "+it.measure.word).trim() }
