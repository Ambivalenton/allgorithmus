package de.tomczyk.quiz

import java.math.BigInteger
import kotlin.math.abs
import kotlin.random.Random

enum class Stop { MAP, SHOP, QUESTION, FEEDBACK, REWARD, FINISH }

enum class Route(val title:String, val rule:String, val badge:Power, val factor:Int=1) {
    REEF("Lagune","Sanfter Start · Grundlagen",Power.REEF),
    VAULT("Schatzinsel","Vier Muscheln und ein Joker zur Wahl",Power.LOOT),
    MARKET("Nachtmarkt","Joker kaufen und weiterlernen",Power.BANK),
    REST("Heilquelle","Zwei Herzen vor der nächsten Welle",Power.HEART),
    ELITE("Sturmfront","Schwere Fragen · dreifache Punkte",Power.LIGHTNING,3),
    BOSS("Bossriff","Doppelter Einsatz · besiege den Boss für einen Joker",Power.CROWN,2),
    LAB("Zahlenhafen","Rechnungen · doppelte Punkte",Power.ABACUS,2),
    LIBRARY("Lesesaal","Wiederholung · ein Schutzschild",Power.BOOK),
    INK("Tintenmeer","Ohne Auswahl · dreifache Punkte",Power.INK,3),
    STUDIO("Schreibwerkstatt","Ein offener Fall ohne Herzverlust und weitere Aufgaben",Power.QUILL,2)
}

enum class Charm(val title:String,val rule:String,val badge:Power,val cost:Int) {
    RESERVE("Stille Reserve","Beim Boss die letzte verlorene Sparbuchbasis zurückholen",Power.BANK,5),
    CASH("Portokasse","Zwei Muscheln je fehlerfreier Insel",Power.TICKET,5),
    REVISIT("Wiedervorleger","×5 für die erste selbstständige Revanche je Karte",Power.BOOK,5),
    MARGIN("Randnotiz","+60 Basis pro Treffer",Power.LOG,4),
    CALC("Rechenfuchs","×3 auf Zahlen",Power.ABACUS,5),
    NIB("Goldfeder","×2 bei freiwilliger freier Auswahlantwort",Power.FEATHER,6),
    LINK("Querverweis","×2 beim Fachwechsel",Power.LINK,6),
    INDEX("Register","+40 Basis je Fach der Welle",Power.ATLAS,5),
    INK("Tintenfass","+100 Basis auf Lücken und Freitext",Power.INK,4),
    CARBON("Durchschlag","Jeder dritte Serientreffer zählt dreifach",Power.TRIAD,6),
    BANK("Sparbuch","+10 Basis je Muschel, bis +300",Power.BANK,5),
    TUTOR("Nachhilfe","×4 auf den nächsten Treffer nach einem Fehler",Power.MENTOR,4),
    CROWN("Doktorhut","×3 am Bossriff",Power.CROWN,7),
    PAIR("Doppelpunkt","×3 bei Mehrfachauswahl",Power.TWIN,5),
    STAMP("Fleißstempel","Eine Muschel zusätzlich je Treffer",Power.TICKET,5),
    BREAK("Große Pause","Ein Herz für eine fehlerfreie Welle",Power.HEART,7),
    LENS("Lupe","×2 ab Schwierigkeitsstufe 3",Power.LENS,5),
    GLOSS("Glossar","×3 für Lückentexte",Power.LEX,5),
    CORAL("Lernkette","Pro Serientreffer +25 Basis, bis +250",Power.CORAL,6),
    ORBIT("Umlaufbahn","×2 ab drei verschiedenen aktiven Boni",Power.ORBIT,8),
    PEARL("Perlentaucher","Jeder sechste Serientreffer gibt ein Schild",Power.PEARL,6)
}

val Voyage.paths: List<Route> get() {
    if(helm!=null)return available
    val r = Random(seed xor (wave*23571))
    if(wave==1) return listOf(Route.REEF,Route.VAULT,Route.ELITE)
    if(wave%5==0) return listOf(Route.BOSS, Route.INK, Route.ELITE)
    val service = when {
        wave%5==2 -> Route.MARKET
        wave%5==3 && hearts<5 -> Route.REST
        wave%5==4 -> Route.VAULT
        else -> listOf(Route.LIBRARY,Route.REST,Route.MARKET).random(r)
    }
    val practice = buildList {
        add(Route.REEF)
        if(numbers) add(Route.LAB)
        if(essays) add(Route.STUDIO)
        if(service!=Route.LIBRARY) add(Route.LIBRARY)
    }
    return listOf(service,practice.random(r),listOf(Route.ELITE,Route.INK,Route.BOSS).random(r))
}

data class Voyage(
    val seed:Int, val pilot:Pilot, val numbers:Boolean=true, val essays:Boolean=true,
    val wave:Int=1, val step:Stop=Stop.MAP, val route:Route=Route.REEF,
    val hearts:Int=4, val shells:Int=5, val shields:Int=0,
    val points:BigInteger=BigInteger.ZERO, val tide:BigInteger=BigInteger.valueOf(100),
    val streak:Int=0, val bag:List<Charm> = emptyList(),
    val keys:List<String> = emptyList(), val index:Int=0, val mask:Int=0,
    val lastGain:BigInteger=BigInteger.ZERO, val detail:String="", val response:String="",
    val lastRight:Boolean=false, val recovery:Boolean=false, val recent:List<String> = emptyList(),
    val won:Int=0,val helm:Helm?=null
) {
    val boss get() = Boss.entries[Math.floorMod(seed.toLong()+wave*7L,Boss.entries.size.toLong()).toInt()]
    val lockedPercent get() = if(helm!=null)minOf(55,chapter*6) else ((wave-1).coerceIn(0,10)*10)
    val locked get() = route==Route.INK || (helm==null && route==Route.BOSS && boss.gate==Gate.ALL) ||
        (((index+wave).mod(3)*33 + seed.mod(33))<lockedPercent)
    val cleared get() = route==Route.BOSS && (if(helm!=null)mask.countOneBits()>=2 else boss.gate.passed(mask))
    val offers get() = Charm.entries.filterNot { it in bag || (helm==null && it.ordinal<3) }.shuffled(Random(seed xor (wave*67211))).take(3)
    val buying get() = step==Stop.SHOP
    val earned get() = when {
        helm!=null && route==Route.BOSS->cleared
        helm!=null && route==Route.ELITE->mask.countOneBits()>=2
        else -> route==Route.VAULT || cleared || (route==Route.ELITE && mask.countOneBits()>=2) || wave%3==0
    }
    fun enter(path:Route,state:LearningState,now:Long,focus:String?=null):Voyage {
        require(step==Stop.MAP && path in paths)
        if(helm!=null)return land(path,state,now,focus)
        val r=Random(seed+wave*179)
        val taken=mutableSetOf<String>()
        val desired = when(path) {
            Route.BOSS -> boss.finale
            Route.LAB -> List(3){ Format.NUMBER }
            Route.STUDIO -> listOf(Format.SINGLE,Format.TEXT,Format.SINGLE)
            Route.INK -> listOf(Format.SINGLE,Format.TERM,Format.MULTI)
            Route.ELITE -> listOf(Format.MULTI,Format.NUMBER,Format.SINGLE)
            else -> listOf(Format.SINGLE, Format.SINGLE,
                if(wave%2==0) Format.TERM else Format.SINGLE)
        }
        val candidates = state.cards.filter { it.format in formatsForRide }.distinctBy { it.id }
        require(candidates.size>=3)
        val withEssay = if(essays && wave>=6 && path in listOf(Route.LIBRARY,Route.REST,Route.MARKET,Route.VAULT)
            && r.nextInt(10)<minOf(6,wave-5)) desired.toMutableList().apply { set(1,Format.TEXT) } else desired
        val deck = withEssay.map { kind ->
            val list = if(kind==Format.TEXT) state.cards.filter { it.format==Format.TEXT }.ifEmpty { candidates } else candidates
            val level = when(path) {
                Route.ELITE -> 3
                Route.REEF -> 1
                else -> minOf(3,1+wave/4)
            }
            val pick = list.asSequence().filter { it.id !in taken }.maxBy { card ->
                val m=state.memory[card.key] ?: Memory(emptyList())
                m.priority(card,now,focus)+r.nextDouble(24.0) - 25*abs(level-card.difficulty) +
                    (if(kind==card.format) 300 else 0) - (if(card.key in recent) 180 else 0) +
                    (if(path==Route.LIBRARY && m.last?.unsure==true) 350 else 0)
            }
            taken.add(pick.id)
            pick.key
        }
        return copy(route=path,keys=deck,index=0,mask=0,
            step=if(path==Route.MARKET)Stop.SHOP else Stop.QUESTION,
            hearts=minOf(5,hearts+if(path==Route.REST)2 else 0),
            shells=shells+if(path==Route.VAULT)4 else 0,
            shields=minOf(3,shields+if(path==Route.LIBRARY)1 else 0))
    }

    fun pick(item:Charm?,slot:Int=bag.size):Voyage {
        require(step==Stop.SHOP || step==Stop.REWARD)
        if(helm!=null)return purchase(item,slot)
        require(item==null || (item in offers && (!buying || item.cost<=shells)))
        val next=copy(bag=if(item==null)bag else bag+item,
            shells=when { !buying && item==null -> shells+4; buying && item!=null -> shells-item.cost; else->shells })
        return if(buying)next.copy(step=Stop.QUESTION) else next.newWave()
    }

    fun answer(deck:List<Card>,right:Boolean,written:Boolean,text:String,assisted:Boolean=false):Voyage {
        require(step==Stop.QUESTION && deck.map(Card::key)==keys)
        if(helm!=null)return resolve(deck,right,written,text,assisted)
        val card=deck[index]
        val essay=card.format==Format.TEXT
        val typed=written || card.options.isEmpty()
        val bits=if(right) mask or (1 shl index) else mask
        val hit=right && !essay
        val miss=!right && !essay
        val combo=if(essay)streak else if(hit) streak+1 else 0
        val notes=mutableListOf<String>()
        var gain=BigInteger.ZERO
        var money=0
        var ward=shields
        var hp=hearts
        if(essay) {
            notes+="Schreibpause · Vergleiche deinen Text selbst. Herzen und Serie bleiben erhalten."
        } else if(miss) {
            if(ward>0) { ward--; notes+="Schild verbraucht" } else { hp--; notes+="Ein Herz verloren" }
        } else {
            val pilotGain=pilot.gain(Beat(deck,index,bits,combo,false,voyageWave=wave,
                voyageBoss=route==Route.BOSS,written=typed))
            var base=100+pilotGain
            var multiplier=route.factor*(1+minOf(combo-1,9))
            if(pilotGain>0) notes+="${pilot.title} +$pilotGain"
            if(route.factor>1) notes+="${route.title} ×${route.factor}"
            if(combo>1) notes+="Serie ×${minOf(10,combo)}"
            if(typed) { base+=50; notes+="Eingabe +50" }
            money=1
            var triggered=0
            fun bonus(charm:Charm, add:Int=0, times:Int=1) {
                if(charm !in bag)return
                triggered++
                base+=add
                multiplier*=times
                notes+=charm.title+if(add>0)" +$add" else " ×$times"
            }
            bonus(Charm.MARGIN,60)
            if(card.format==Format.NUMBER)bonus(Charm.CALC,times=3)
            if(typed) {
                bonus(Charm.NIB,times=2)
                if(card.format!=Format.NUMBER)bonus(Charm.INK,100)
            }
            if(index>0 && card.subject!=deck[index-1].subject) bonus(Charm.LINK,times=2)
            bonus(Charm.INDEX,40*deck.take(index+1).distinctBy { it.subject }.size)
            if(combo%3==0)bonus(Charm.CARBON,times=3)
            if(shells>0)bonus(Charm.BANK,10*minOf(shells,30))
            if(recovery)bonus(Charm.TUTOR,times=4)
            if(route==Route.BOSS)bonus(Charm.CROWN,times=3)
            if(card.format==Format.MULTI)bonus(Charm.PAIR,times=3)
            if(card.format==Format.TERM)bonus(Charm.GLOSS,times=3)
            if(card.difficulty>=3)bonus(Charm.LENS,times=2)
            bonus(Charm.CORAL,25*minOf(combo,10))
            if(triggered>=3)bonus(Charm.ORBIT,times=2)
            if(Charm.STAMP in bag) { money++; notes+="Stempel +1 Muschel" }
            if(combo%6==0 && Charm.PEARL in bag && ward<3) { ward++; notes+="+1 Schild" }
            if(bits==7 && Charm.BREAK in bag && hp<5) { hp++; notes+="+1 Herz" }
            gain=(base.toBigInteger()*multiplier.toBigInteger()*tide)/100.toBigInteger()
            notes.add(0,"$base Basis × $multiplier · Flut ${compact(tide)} %")
        }
        val endBoss=route==Route.BOSS && index==2
        val wonBoss=endBoss && boss.gate.passed(bits)
        if(wonBoss) {
            val bounty=boss.gate.prize.toBigInteger()*tide/100.toBigInteger()
            gain+=bounty
            notes+="Boss besiegt +${compact(bounty)}"
            money+=4
        } else if(endBoss) {
            hp--
            notes+="Bossziel verfehlt · −1 Herz"
        }
        return copy(mask=bits,hearts=hp.coerceAtLeast(0),shields=ward,streak=combo,
            step=Stop.FEEDBACK,response=text,lastRight=right,lastGain=gain,detail=notes.joinToString("  ·  "),
            shells=shells+money,points=points+gain,recovery=if(essay) recovery else miss,
            won=won+if(wonBoss)1 else 0)
    }

    fun advance():Voyage {
        require(step==Stop.FEEDBACK)
        return when {
            hearts<=0 -> copy(step=Stop.FINISH)
            index<keys.lastIndex -> copy(step=Stop.QUESTION,index=index+1)
            earned -> copy(step=Stop.REWARD)
            helm!=null -> castOff()
            else -> newWave()
        }
    }

    private fun newWave()=copy(step=Stop.MAP,wave=wave+1,keys=emptyList(),index=0,mask=0,
        tide=tide+tide/(if(cleared) 2 else 5).toBigInteger(),recent=(recent+keys).takeLast(45),
        lastGain=BigInteger.ZERO,detail="",response="")
}

fun compact(n:BigInteger):String {
    val s=n.toString()
    if(s.length<=6) return s.reversed().chunked(3).joinToString(".").reversed()
    val exponent=(s.length-1)/3
    val prefix=s.length-3*exponent
    val unit=listOf("","Tsd.","Mio.","Mrd.","Bio.","Brd.").getOrNull(exponent) ?: "·10^${3*exponent}"
    return s.take(prefix)+","+s.substring(prefix,prefix+2)+" "+unit
}
