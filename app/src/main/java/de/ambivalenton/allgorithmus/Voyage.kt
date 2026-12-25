package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable
import kotlin.math.*
import kotlin.random.Random

/** Thrust = energy × focus. Knowledge provides the energy, decisions and modules provide the focus. */
@Serializable enum class Pilot(val title:String,val species:String,val power:String,val unlock:Unlock?=null) {
    LUNA("Luna","Raumkatze","Neun Leben: Ein Fehler kostet ein Katzenleben statt Versuch und Serie."),
    BIT("Bit","Taktroboter","Im Takt: Richtige Antworten zählen abwechselnd doppelt und halb."),
    VEGA("Vega","Sternenrochen","Strömung: Farbe über dem Ziel fließt weiter zum nächsten Planeten."),
    NOVA("Nova","Eule mit Lesebrille","Ihr Buch wächst: Jede getippte Antwort macht alle Karten stärker.",
        Unlock("30 Aufgaben ohne Optionen richtig getippt",typed=30)),
    KERNEL("Kernel","Bärtierchen im Schutzanzug","Jede richtige Antwort bringt ein Werkzeug. Dafür nur 4 Modulplätze.",Unlock("System 3 erreicht",system=3)),
    PIXEL("Pixel","Chamäleon","Regenbogen statt Serie: Jede neue Fragenart zählt ×2, ×3, ×4 …",Unlock("150 verschiedene Aufgaben gesehen",seen=150)),
    OTTA("Otta","Otter mit Münze","Setz Funken auf deine Antwort. Richtig: doppelt zurück. Falsch: weg.",Unlock("An 5 Tagen gelernt",days=5))
}
/*
 * Every pilot changes a rule of the game instead of a number: what a mistake costs, which card comes when, what is
 * left after a fight. What the powers are worth is measured in VoyageTest.pilotsFlyAboutEquallyFar.
 */
/** Luna's lives, and how many of them a sun that wakes up gives back. */
const val CAT_LIVES=9
const val CAT_REST=1
/** Bit: right answers are on and off the beat in turn, the first one on it. */
internal const val BIT_BEAT=2.0
internal const val BIT_REST=.5
/** Vega: the most of the next goal that may already be there when the current arrives. */
internal const val VEGA_FLOW=.25
/** Nova: colour every card gains per page in the book. */
internal const val NOVA_PAGE=5
/** Kernel: a full tool belt leaves less room for modules. */
internal const val KERNEL_SLOTS=4
/** Otta: the most Funken on one answer. */
const val OTTA_STAKE=3
/** Every flight is endless: systems keep coming until the last hull is gone. Only the start differs. */
@Serializable enum class Tour(val title:String) {
    ENDLESS("Endlosreise"),
    DAILY("Tagesreise"),
    TRIAL("Probereise")
}
/** Every fourth system ends with the examination board instead of a rival. */
const val EXAM_EVERY=4
/** The format is the equivalent of a poker hand: harder retrieval earns more energy and focus. */
/** Task formats. Each has one clear colour, named in [hue], which star cards share. */
@Serializable enum class Format(val title:String,val energy:Int,val focus:Int,val hue:String,val starEnergy:Int,val starFocus:Int,val glyph:Int) {
    CHOICE("Auswahl",30,1,"Blau",15,1,1),
    GAP("Lücke",40,2,"Gelb",20,1,27),
    MULTI("Mehrfachwahl",45,2,"Violett",20,1,28),
    NUMBER("Rechnen",50,3,"Orange",25,1,26),
    TYPED("Getippt",60,3,"Grün",30,1,24),
    FREE("Freitext",80,4,"Rot",35,2,18),
    /** One statement, no clock, the fewest points. */
    TRUTH("Wahr oder falsch",20,1,"Türkis",15,1,5),
    /** The energy counts for every right answer before the clock runs out. */
    RUSH("Fragenhagel",10,2,"Pink",15,1,G.TIME);
    val typed get()=this==GAP || this==NUMBER || this==TYPED || this==FREE
}
@Serializable enum class Seal(val title:String,val hint:String) {
    NONE("",""),
    FOCUS("Schwachpunkt","Hier bist du noch unsicher: Multiplikator ×2"),
    DUE("Fällig","Zeit zum Wiederholen: +2 Funken"),
    REMATCH("Revanche","Hier lagst du falsch: Multiplikator ×3"),
    NEW("Neu","Multiplikator +1. Ein Fehler beendet deine Serie nicht.")
}
@Serializable enum class Edition(val title:String,val effect:String) {
    NONE("",""), CHROME("Chrom","+50 Farbe"), NEBULA("Nebel","Multiplikator +10"), AURORA("Polarlicht","Multiplikator ×1,5"), ANTIMATTER("Antimaterie","+1 Modulplatz")
}
/** Landing sites and the star. Harder bodies pay more; the dwarf planet pays with a pack instead of sparks. */
@Serializable enum class Stop(val title:String,val factor:Double,val reward:Int,val text:String) {
    SMALL("Gesteinsplanet",1.0,3,"Leicht"),
    BIG("Gasriese",1.5,5,"Schwer"),
    SUN("Sonne",2.0,5,"Allgorithmus"),
    ICE("Eisriese",1.25,4,"Mittel"),
    DWARF("Zwergplanet",.6,0,"Leicht, bringt ein Paket")
}
@Serializable enum class Phase { MAP, FIGHT, RESULT, ROUTE, MOON, SHOP, OVER, ORBIT }

/**
 * The stay at a planet with moons: the rocket parks in its orbit. The planet is landed on once ([landed]), and the
 * fuel reaches one of its moons ([moon], its index in the planet's list), before or after the landing.
 */
@Serializable data class Orbit(val planet:Int,val landed:Boolean=false,val moon:Int=-1)
@Serializable enum class StepKind { BASE, CHAIN, SEAL, STREAK, MODULE, EDITION, PENALTY, SHIELD, MONEY, RESULT,
    /** Kernel picks something up, Nova writes a page. */
    FIND }

@Serializable data class Card(val uid:Int,val id:String,val format:Format,val seal:Seal=Seal.NONE,val edition:Edition=Edition.NONE,
                              val aided:Boolean=false,val peek:Boolean=false,val case:Boolean=false,
                              /** Right answers of a played quick round, −1 before that. */
                              val hits:Int=-1) {
    val energy get()=if(format==Format.RUSH)format.energy*(if(hits>=0)hits else RUSH_PAR) else format.energy
}
@Serializable data class Owned(val uid:Int,val key:String,val edition:Edition=Edition.NONE,val counter:Int=0,
                               val bonus:Map<Format,Int> = emptyMap(),val param:Int=0,val lease:Int=0,val idle:Int=0,val paid:Int=0,
                               val upgrades:Long=0,val credit:Int=0) {
    val def get()=moduleByKey.getValue(key)
}
@Serializable data class Played(val id:String,val field:Int,val format:Format,val correct:Boolean,val skipped:Boolean,val gain:Double,val seal:Seal,
                              val subject:String="")
/** One step of an ignition: the running energy and focus after it, and [times], the factor it applied to focus (1 = none). */
@Serializable data class Step(val label:String,val energy:Double,val focus:Double,val kind:StepKind,val module:Int=-1,val times:Double=1.0)
@Serializable data class Ignition(val steps:List<Step>,val gain:Double,val before:Double,val after:Double,val correct:Boolean,
                                  val funds:Int,val card:Card,val skipped:Boolean,val points:Int,val penalty:Double=0.0,
                                  val base:Double=0.0,val shield:Boolean=false,val streak:Int=0,
                                  /** One of Luna's lives paid for this mistake: the try is not used up either. */
                                  val saved:Boolean=false,
                                  /** The tool Kernel found with this answer. */
                                  val tool:Tool?=null) {
    val modules get()=steps.filter { it.kind==StepKind.MODULE }.map { it.label }.distinct()
}
@Serializable data class Fight(val stop:Stop,val target:Double,val turns:Int,val turnsMax:Int,val swaps:Int,val hand:List<Card>,val draw:List<Card>,
                               val rival:Int=-1,val rules:List<Rule> = emptyList(),val score:Double=0.0,val active:Int=-1,
                               val played:List<Played> = emptyList(),val shields:List<String> = emptyList(),val disabled:Set<Int> = emptySet(),
                               val last:Ignition?=null,val subject:String="",val site:Int=-1,
                               // Set on a new deal. A miss, hint or partial answer ends eligibility for this fight.
                               val perfect:Boolean=false,
                               /** Points the place still held from an earlier attempt: its colour never runs out again. */
                               val kept:Double=0.0,
                               /** The part of [kept] that Vega's current brought from the last place. */
                               val flowed:Double=0.0,
                               /** Otta's Funken on the next answer. */
                               val stake:Int=0) {
    /** How much of the place has its colours back, 0 to 1. */
    val tint get()=if(target<=0)1f else (score/target).coerceIn(0.0,1.0).toFloat()
    val activeCard get()=hand.firstOrNull { it.uid==active }
    val won get()=score>=target
}
@Serializable enum class OfferKind { MODULE, PACK, VOUCHER, UPGRADE }
@Serializable data class Offer(val kind:OfferKind,val key:String,val price:Int,val edition:Edition=Edition.NONE,val sold:Boolean=false)
@Serializable data class Shop(val offers:List<Offer>,val rerolls:Int=0,val freeRerolls:Int=0,val freeModule:Boolean=false,
                              val discount:Int=0,val skonto:Boolean=false,val purchases:Int=0)
@Serializable data class PackOpen(val kind:PackKind,val choices:List<String>,val editions:List<Edition> = emptyList())
@Serializable data class Revenge(val id:String,val due:Int)
@Serializable data class Item(val label:String,val value:Int)
@Serializable data class Outcome(val won:Boolean,val stop:Stop,val items:List<Item>,val missing:Double,val hull:Boolean,val backup:Boolean,
                                 val retry:Boolean,val rival:Int,val score:Double,val target:Double,
                                 val exam:Boolean=false,val repaired:Boolean=false,val prize:PackKind?=null,val nova:Boolean=false,
                                 /** Colour above the goal that Vega takes along to the next place. */
                                 val flow:Double=0.0)
@Serializable data class Finale(val victory:Boolean,val system:Int,val stop:Int)
/** Answers of a run: right, wrong and "Weiß ich nicht", the longest series and the best single ignition. */
@Serializable data class Stats(val right:Int=0,val miss:Int=0,val won:Int=0,val lost:Int=0,val typed:Int=0,val due:Int=0,val fresh:Int=0,
                               val rematch:Int=0,val bestStreak:Int=0,val bestGain:Double=0.0,val bestNote:String="",
                               val wrong:List<String> = emptyList(),val solid:List<String> = emptyList(),val skipped:Int=0,val exams:Int=0,
                               val caught:Int=0,val unknown:Int=0) {
    val correct get()=right
    val answered get()=right+miss
}
/** The series multiplies the focus of a correct answer: ×1,5 for the second hit in a row, ×2 from the third on. */
fun streakFactor(series:Int)=when { series>=3->2.0; series==2->1.5; else->1.0 }
/** What Skonto takes off the first purchase in a shop. */
const val SKONTO=2
/** Share of the fight score the auditor takes for a wrong answer. */
const val AUDIT_SHARE=.25

/**
 * Targets rise by about 2.1 per system early and 1.4 later, tuned with the balance simulation in
 * VoyageTest. After system 8 they grow polynomially (about system^2.3), as fast as builds with
 * growing modules and stars can grow. The flight gets harder through the questions instead: longer
 * answers, shorter clocks, higher levels. A strong learner with the right modules can go on forever.
 * The first systems start gently: four new level-1 choice cards reach the first goal even without a
 * series, so a newcomer may make one mistake. From there [Voyage.ease] follows the player (see [adapt]).
 */
private val bases=doubleArrayOf(200.0,450.0,900.0,1600.0,2600.0,4000.0,6000.0,8500.0)
fun baseTarget(system:Int)=if(system<=8)bases[system-1] else bases[7]*(system/8.0).pow(2.3)
/**
 * The running difficulty after a fight: goals beaten by far or with turns to spare make the next ones a little higher, close calls a
 * little lower and defeats clearly lower. The steps are small, so the flight gets harder gently, and the range is
 * bounded, so neither luck nor a bad day runs away with it.
 */
fun adapt(ease:Double,score:Double,target:Double,won:Boolean,used:Int=1,turns:Int=1):Double {
    // A fight ends as soon as the goal is reached, so turns to spare count as beating it, too.
    val ratio=(if(target<=0)1.0 else score/target)*sqrt(turns.toDouble()/used.coerceAtLeast(1))
    // Small steps both ways: a huge first win never makes the next goal much harder, and after defeats it eases
    // off piece by piece, fight by fight.
    val step=when {
        !won->.94
        ratio<1.15->.98
        ratio<1.6->1.02
        else->1.05
    }
    return (ease*step).coerceIn(.7,1.5)
}

/**
 * The most a fight can bring with its own cards if every answer is right: the strongest printed cards among the
 * hand and the cards that can be swapped in before the first play, the weakest first so the series multiplies the
 * strongest. Cards drawn later only add to this.
 * Modules only add to this, so a target at or below it can always be reached.
 */
fun reachable(printed:List<Int>,reach:Int,turns:Int,nova:Boolean,ordered:Boolean):Double {
    val pool=if(ordered)printed.take(turns) else printed.take(reach).sortedDescending().take(turns).sorted()
    return pool.withIndex().sumOf { (i,p)->p*streakFactor(i+1)*(if(nova)2.0 else 1.0) }
}

/**
 * The least the same cards bring if exactly one answer goes wrong, wherever it happens: the miss scores nothing
 * and starts the series again. In the first systems no goal is higher than this, so one mistake never decides a fight.
 */
fun forgiving(printed:List<Int>,reach:Int,turns:Int,nova:Boolean,ordered:Boolean):Double {
    val pool=if(ordered)printed.take(turns) else printed.take(reach).sortedDescending().take(turns).sorted()
    if(pool.size<2)return 0.0
    return pool.indices.minOf { miss->
        var series=0
        pool.withIndex().sumOf { (i,p)->
            if(i==miss) { series=0;0.0 } else { series++;p*streakFactor(series)*(if(nova)2.0 else 1.0) }
        }
    }
}

/** Systems in which one wrong answer must still leave the goal within reach. */
const val FORGIVING_SYSTEMS=3

/** Question level of a system: 1 in systems 1 to 3, then one step every three systems up to 5. */
fun levelAt(system:Int)=(1+(system-1)/3).coerceIn(1,5)
/** How well an answer must be known before a choice card is played without options. Falls with every system. */
fun typedFrom(system:Int)=when { system<=2->.8; system<=5->.65; system<=8->.5; system<=11->.35; else->0.0 }
/** Open answer cards in a deck of 16. */
fun openCards(system:Int,pilot:Pilot)=(system-2).coerceIn(0,5)+(if(pilot==Pilot.NOVA)3 else 0)
internal fun nice(x:Double):Double {
    if(x<100)return round(x)
    val unit=10.0.pow(floor(log10(x))-1)
    return round(x/unit)*unit
}
private val starters=listOf("taschenrechner","glossar","checkliste","zehnfinger","primaerschluessel","changemanagement","ticketsystem","sla","dailyscrum")
internal fun concise(q:Exercise)=q.right.all { q.options.getOrNull(it).orEmpty().length<=32 }

@Serializable data class Voyage(
    val id:String,val seed:Int,val pilot:Pilot,val mode:Tour,
    val system:Int=1,val stop:Int=0,val phase:Phase=Phase.MAP,val funds:Int=4,val hulls:Int=2,val hullsMax:Int=2,
    val modules:List<Owned> = emptyList(),val tools:List<Tool> = emptyList(),val vouchers:Set<Voucher> = emptySet(),
    val stars:Map<Format,Int> = emptyMap(),val signals:List<Signal> = emptyList(),val fight:Fight?=null,val shop:Shop?=null,
    val pack:PackOpen?=null,val moon:Moon?=null,val outcome:Outcome?=null,val finale:Finale?=null,
    val revenge:List<Revenge> = emptyList(),val order:List<Int> = emptyList(),val locked:Set<String> = emptySet(),
    val nextUid:Int=1,val fights:Int=0,val mix:List<String> = emptyList(),val lastFormat:Format?=null,val lastSubject:String="",val streak:Int=0,
    val lastEnergy:Double=0.0,val cards:Int=0,val score:Double=0.0,val stats:Stats=Stats(),
    val nonce:Int=0,val started:Long=0,val tutorial:Boolean=false,val discovered:Set<String> = emptySet(),
    val site:Int=-1,val visited:List<Int> = emptyList(),val sun:Int=0,val moons:List<Moon> = emptyList(),val orbit:Orbit?=null,
    /** The running difficulty: above 1 after goals beaten by far, below 1 after close calls and defeats. */
    val ease:Double=1.0,
    /** Colour a lost place has kept, by body index; the star of rival n stands at −1−n. Coloured bodies are in [visited]. */
    val tints:Map<Int,Double> = emptyMap(),
    /** Bodies whose moon was already used: the fuel reaches one moon per planet, also on a second attempt. */
    val mooned:Set<Int> = emptySet(),
    /** Planets of this system coloured without a mistake, and those that took a second attempt. Only drawn on the map. */
    val flawless:Set<Int> = emptySet(),val patched:Set<Int> = emptySet(),
    /** What the powers carry from fight to fight: Luna's lives, the pages in Nova's book, the colour in Vega's current. */
    val lives:Int=CAT_LIVES,val pages:Int=0,val flow:Double=0.0
) {
    val over get()=phase==Phase.OVER
    /** The planetary system of the current stage. */
    val here get()=starSystem(seed,system)
    /** Bodies of this system that are still grey, all or in part. The star waits until none is left. */
    val open get()=here.bodies.filter { it.index !in visited }
    /** Bodies of this system that have all their colours back. */
    val coloured get()=here.bodies.count { it.index in visited }
    /** How much colour body [index] has, 0 to 1. */
    fun tintOf(index:Int)=if(index in visited)1f else (tints[index] ?: 0.0).toFloat()
    /** How much colour the star of rival [n] has kept from a lost attempt. */
    fun starTint(n:Int=sun)=(tints[-1-n] ?: 0.0).toFloat()
    /**
     * How far the right answers on the planets have set the Allgorithmus in the sun going again, 0 to 1. It counts
     * along during a fight, so every single right answer makes it a little faster.
     */
    val wake:Float get() {
        val here=here.bodies
        val live=fight?.takeIf { phase==Phase.FIGHT }
        return here.sumOf { b->max(tintOf(b.index),if(live?.site==b.index)live.tint else 0f).toDouble() }.toFloat()/here.size
    }
    /** Whether landing on [b] starts in its orbit: only while one of its moons is in reach. */
    fun orbits(b:Body)=b.moons.isNotEmpty() && b.index !in mooned
    /**
     * The body the next landing goes to: the chosen one, otherwise the suggestion. A planet that already has some
     * colour comes first. Otherwise the suggestion takes the easiest full fight and, among equal bodies, the subject with the most due reviews ([due] counts them).
     * A dwarf planet comes last: its short skirmish asks fewer questions.
     */
    fun suggestion(due:(Subject)->Int={0})=open.sortedWith(compareBy<Body> { if(it.index in tints)0.0 else if(it.kind==Stop.DWARF)9.0 else it.kind.factor }
        .thenByDescending { due(it.subject) }.thenBy { it.orbit }).firstOrNull() ?: here.bodies.first()
    fun body(index:Int=site)=open.firstOrNull { it.index==index } ?: suggestion()
    /** The star of the rival chosen in a double or triple system. */
    val star get()=here.stars.getOrNull(sun)
    /** The body of the running fight, if it is a landing. */
    val arena get()=fight?.let { f->here.bodies.getOrNull(f.site) }
    val kind get()=when { stop>=2->Stop.SUN; arena!=null->arena!!.kind; else->body().kind }
    /** The examination board waits at the sun of every fourth system. */
    fun examAt(system:Int)=system%EXAM_EVERY==0
    /** Seconds per card: the clock starts in system 3 (near a supernova right away) and gets shorter every system. */
    fun clockFor(q:Exercise):Int {
        if(q.kind==Kind.TRUTH || q.kind==Kind.RUSH)return 0
        val nova=Rule.NOVA in activeRules
        val start=if(nova)1 else 3
        if(system<start)return 0
        val factor=(1.6-.08*(system-start)).coerceAtLeast(.6)
        // Near a supernova the clock runs twice as fast.
        return if(nova)(q.seconds*factor/2).roundToInt().coerceAtLeast(8) else (q.seconds*factor).roundToInt().coerceAtLeast(12)
    }
    /** Modules at work. One that is still being built is on board already, but does nothing yet. */
    fun has(key:String)=modules.any { it.key==key && it.idle==0 }
    fun count(key:String)=modules.count { it.key==key && it.idle==0 }
    // The subscription brings its slot along at once, otherwise it could not be built on a full ship.
    val slots get()=(if(pilot==Pilot.KERNEL)KERNEL_SLOTS else 5)+2*modules.count { it.key=="cloudabo" }+modules.count { it.edition==Edition.ANTIMATTER }
    // A subscription supplies its own slot and one usable slot, even on a full ship.
    fun canInstall(key:String,edition:Edition=Edition.NONE)=modules.size<slots || modules.size==slots && (key=="cloudabo" || edition==Edition.ANTIMATTER)
    fun canRemove(m:Owned)=m.key!="cloudabo" || modules.size-1<=slots-2-(if(m.edition==Edition.ANTIMATTER)1 else 0)
    val freeSlots get()=(slots-modules.size).coerceAtLeast(0)
    val toolSlots get()=2+(if(pilot==Pilot.KERNEL)2 else 0)+(if(Voucher.TOOLBELT in vouchers)1 else 0)
    val interestCap get()=(if(Voucher.INTEREST2 in vouchers)20 else if(Voucher.INTEREST in vouchers)10 else 5)+
        modules.filter { it.key=="zinseszins" && it.idle==0 }.sumOf { it.counter }
    val revengeDelay get()=if(Voucher.REMATCH in vouchers)1 else 2
    val ping get()=has("ping")
    fun handSize(rules:List<Rule>):Int {
        if(Rule.COMMISSION in rules)return 3
        val n=5+count("homeoffice")+(if(Voucher.HAND in vouchers)1 else 0)-count("kanban")
        return (if(Rule.LEGACY in rules)min(n,4) else n).coerceIn(2,8)
    }
    fun swapsFor(rules:List<Rule>)=if(Rule.PROJECT in rules || Rule.COMMISSION in rules)0 else
        (3+count("loadbalancer")+(if(Voucher.SWAP in vouchers)1 else 0))
    fun turnsFor(rules:List<Rule>)=(if(Rule.COMMISSION in rules)3 else 4)+count("ueberstunden")+(if(Voucher.TURN in vouchers)1 else 0)+
        (if(Signal.DOUBLE_SHIFT in signals)1 else 0)
    /**
     * The rivals waiting at the centre of [system]: the board in every fourth system, the singularity at a
     * black hole, otherwise one rival per star. In double and triple systems the learner picks one.
     */
    fun rivalsAt(system:Int):List<Int> {
        if(examAt(system))return listOf(COMMISSION_ID)
        val sky=starSystem(seed,system)
        if(sky.center==Center.HOLE)return listOf(SINGULARITY_ID)
        return listOf(0,11,19).take(sky.stars.size.coerceAtLeast(1)).map { order[(system-1+it).mod(order.size)] }
    }
    fun rivalAt(system:Int,stop:Int=2,sun:Int=if(system==this.system)this.sun else 0):Int {
        if(stop!=2)return -1
        val options=rivalsAt(system)
        return options[sun.coerceIn(0,options.lastIndex)]
    }
    /** From system 9 on every rival brings a second rule. An unstable supergiant adds the supernova. */
    fun rulesFor(rival:Int,system:Int=this.system):List<Rule> {
        val main=rivalOf(rival)?.rule ?: return emptyList()
        if(main==Rule.COMMISSION || main==Rule.SINGULARITY)return listOf(main)
        val nova=if(starSystem(seed,system).center==Center.NOVA)listOf(Rule.NOVA) else emptyList()
        if(system<9)return listOf(main)+nova
        val extra=listOf(Rule.AUDIT,Rule.FIREWALL,Rule.PRIVACY,Rule.LEGACY).filter { it!=main }
        return listOf(main,extra[(seed+rival*7).mod(extra.size)])+nova
    }
    /** Target of a landing on [site] or, at the centre, of the rival at star [sun]. */
    fun target(system:Int=this.system,stop:Int=this.stop,site:Int=this.site,sun:Int=if(system==this.system)this.sun else 0):Double {
        val rival=rivalAt(system,stop,sun)
        val rules=rulesFor(rival,system)
        val sky=starSystem(seed,system)
        val destination=if(stop>=2)Stop.SUN else (if(system==this.system)body(site) else sky.bodies.first()).kind
        val factor=when {
            stop<2->destination.factor
            Rule.COMMISSION in rules || Rule.SINGULARITY in rules->Stop.SUN.factor
            else->Stop.SUN.factor*(sky.stars.getOrNull(sun)?.factor ?: 1.0)
        }
        var t=baseTarget(system)*factor
        // The commission allows only three turns with three open cards.
        if(Rule.COMMISSION in rules)t*=.6
        if(Rule.SINGULARITY in rules)t*=1.2
        if(Rule.CONTROLLER in rules)t*=1.5
        t*=1.2.pow(count("ueberstunden"))
        t*=ease
        return nice(t)
    }

    /** Systems travelled so far. Every coloured body counts, the star follows after two thirds. */
    internal val progress get()=system-1+(if(stop>=2 || visited.isEmpty())stop/3.0 else 2/3.0*coloured/here.bodies.size)

    /** Fraction of reliable extra power expected from this loadout. Continuous across stops,
     * starting on the first landing. Performance nudges it, but a lucky win can't set the target. */
    internal fun buildShare(kind:Stop):Double {
        // Slow at first, increasingly steep through the middle systems, then approaching a limit.
        val steady=.12*(1-exp(-progress/12))
        val late=.64*(1-exp(-(progress/17).pow(2.65)))
        val pressure=.025*(kind.factor-1)+.06*(ease-1)
        return (.08+steady+late+pressure).coerceIn(.04,.86)
    }
    /** Name of the current destination: the chosen body or the Allgorithmus of the sun. */
    fun destination()=when { stop>=2->rivalOf(rivalAt(system))?.name ?: "Sonne"; arena!=null->arena!!.name; else->body().name }
    internal fun rng(salt:Int)=Random(seed*1_000_003L+system*7919L+stop*131L+fights*17L+nonce*31L+salt)
    fun moonFor():Moon {
        val options=Moon.entries.filter { it!=Moon.ECHO || revenge.isNotEmpty() }
        return options[rng(5).nextInt(options.size)]
    }
    fun price(o:Offer,build:Boolean=false):Int {
        if(build)return 0
        val s=shop
        var p=o.price-(s?.discount ?: 0)
        if(o.kind==OfferKind.MODULE) {
            if(s?.freeModule==true && s.offers.firstOrNull { it.kind==OfferKind.MODULE && !it.sold }==o)return 0
            if(has("makeorbuy"))p+=3
        }
        if(s?.skonto==true && s.purchases==0)p-=SKONTO
        if(has("monopol"))p=min(p,1)
        return p.coerceAtLeast(if(o.kind==OfferKind.MODULE && o.key=="leasing")0 else 1)
    }
    val rerollPrice get()=if((shop?.freeRerolls ?: 0)>0)0 else
        (1+(shop?.rerolls ?: 0)-count("mengenrabatt")-(if(Voucher.DICE in vouchers)1 else 0)).coerceIn(0,if(has("monopol"))1 else Int.MAX_VALUE)
    fun owns(key:String)=modules.any { it.key==key }
    val activeRules get()=fight?.rules.orEmpty()
}

/** What Kernel can pick up along the way. A whole case file does not lie around. */
private val finds=Tool.entries.filter { it!=Tool.CASEFILE }

/** A new run. [locked] modules stay out of shops until the learner unlocks them. */
fun voyage(seed:Int,pilot:Pilot,mode:Tour,locked:Set<String>,now:Long,id:String=java.util.UUID.randomUUID().toString()):Voyage {
    val r=Random(seed*7L+1)
    val early=earlyRivals.shuffled(r)
    val later=rivals.indices.filter { it !in earlyRivals }.shuffled(r)
    val order=early.take(2)+(later+early.drop(2)).shuffled(r)
    val start=listOf(Owned(1,starters.filter { it !in locked }.random(r),paid=4))
    val tools=if(pilot==Pilot.KERNEL)finds.shuffled(r).take(2) else emptyList()
    return Voyage(id,seed,pilot,mode,modules=start,tools=tools,order=order,locked=locked,nextUid=2,started=now,
        tutorial=mode==Tour.TRIAL,discovered=start.map { it.key }.toSet())
}

/** Later systems turn more choice cards into typed answers: fewer options, more recall. */
private fun formatOf(q:Exercise,known:Double,system:Int=1)=when(q.kind) {
    Kind.SINGLE->if(!q.choice)Format.TYPED else if(known>=typedFrom(system) && concise(q))Format.TYPED else Format.CHOICE
    Kind.MULTI->if(q.choice)Format.MULTI else Format.TYPED
    Kind.TERM->Format.GAP
    Kind.NUMBER->Format.NUMBER
    Kind.TEXT->Format.FREE
    Kind.TRUTH->Format.TRUTH
    Kind.RUSH->Format.RUSH
}

/** The learning model fills the deck. Rivals and planets only shift which part of the course it draws from. */
fun Voyage.enter(mind:Mind,now:Long,goals:Goals=Goals()):Voyage {
    require((phase==Phase.MAP || phase==Phase.ORBIT && orbit?.landed==false) && pack==null)
    val rival=rivalAt(system,stop)
    val rules=rulesFor(rival)
    val boss=rivalOf(rival)
    val r=rng(11)
    val level=levelAt(system)
    val eligible=mind.bank.filter { it.dossier==null && !it.id.startsWith("local-") }
    val general=eligible.filter { !it.open }
    val used=hashSetOf<String>()
    val deck=ArrayList<Exercise>()
    val n=16
    var salt=0
    fun take(pool:List<Exercise>,count:Int) {
        val wanted=min(count,n-deck.size)
        if(wanted<=0)return
        val open=pool.filter { it.id !in used }
        if(open.isEmpty())return
        val picked=mind.plan(open,wanted,seed xor (system*7919) xor (stop*31) xor (fights*131) xor (++salt*104729),now,level,course=true,goals=goals)
        for(q in picked)if(used.add(q.id))deck+=q
    }
    val landing=if(stop<2)body() else null
    // A landing trains the subject of its body, a rival the subject of its topic.
    val subject=landing?.subject ?: boss?.subject
    when {
        Rule.SINGULARITY in rules->{
            // Beyond the event horizon there are no options: only tasks answered without a list.
            take(general.filter { !it.choice || (it.kind==Kind.SINGLE && concise(it)) },n)
        }
        Rule.COMMISSION in rules->{
            val cases=mind.bank.filter { it.dossier!=null && it.open }.groupBy { it.family }.filterValues { it.size>=3 }
            if(cases.isNotEmpty()) {
                val family=cases.keys.sorted()[r.nextInt(cases.size)]
                for(q in cases.getValue(family).sortedBy { it.id }.take(3))if(used.add(q.id))deck+=q
            }
            take(eligible.filter { it.module=="D05" && it.open },3-deck.size)
            take(eligible.filter { it.open },3-deck.size)
            take(eligible,3-deck.size)
        }
        Rule.CLIENT in rules->{
            take(eligible.filter { it.module==boss!!.module && it.open },6)
            take(eligible.filter { it.module==boss!!.module && !it.choice },n)
            take(general.filter { !it.choice },n)
            take(general,n)
        }
        Rule.CONTROLLER in rules->{
            val numbers=general.filter { it.kind==Kind.NUMBER }
            take(numbers.filter { it.module==boss!!.module },8)
            take(numbers.filter { it.subject==mind.byId.values.firstOrNull { q->q.module==boss!!.module }?.subject },n)
            take(numbers,n)
            take(general,n)
        }
        else->{
            val freeCount=openCards(system,pilot)
            if(boss!=null)take(general.filter { it.module==boss.module },n/2)
            else if(subject!=null)take(general.filter { it.subject==subject.title },n*2/5)
            // At least one statement to judge, from the same subject where there is one.
            take(general.filter { it.kind==Kind.TRUTH && (subject==null || it.subject==subject.title) },1)
            val before=deck.size
            take(eligible.filter { it.open },freeCount)
            // Open cases do not belong at the very front of the first hand.
            if(deck.size>before && before>=2) {
                val extra=deck.subList(before,deck.size).toList()
                repeat(extra.size){deck.removeAt(deck.lastIndex)}
                extra.forEachIndexed { i,q->deck.add(min(deck.size,2+i*3),q) }
            }
            take(general,n)
            // Two quick rounds per deck: one early, one later. They come on top of the planned questions.
            val shower=mind.showers.firstOrNull { it.subject==subject?.title } ?: mind.showers.randomOrNull(r)
            if(shower!=null && deck.size>=6) {
                deck.add(6+r.nextInt(deck.size-5),shower)
                deck.add(1+r.nextInt(5),shower)
            }
        }
    }
    var uid=nextUid
    val due=if(Rule.COMMISSION in rules)emptyList() else revenge.filter { it.due<=fights && it.id in mind.byId && it.id !in used }.take(2)
    val cards=ArrayList<Card>()
    for(entry in due)cards+=Card(uid++,entry.id,formatOf(mind.byId.getValue(entry.id),0.0,system),Seal.REMATCH,
        if(Voucher.AURORA in vouchers)Edition.AURORA else Edition.NONE)
    val brain=mind.brain
    var lowest=-1
    var lowestP=.7
    for(q in deck) {
        val trace=brain.trace(q.family)
        val p=brain.forecast(q,now,true).mix
        val seal=when {
            q.kind==Kind.RUSH->Seal.NONE
            trace==null && mind.last[q.id]==null->Seal.NEW
            trace!=null && now>=trace.due->Seal.DUE
            else->Seal.NONE
        }
        val format=when {
            Rule.CONTROLLER in rules && q.kind!=Kind.NUMBER && q.kind!=Kind.TRUTH->Format.TYPED
            Rule.SINGULARITY in rules->formatOf(q,1.0,Int.MAX_VALUE)
            else->formatOf(q,if(trace==null)0.0 else p,system)
        }
        val roll=r.nextDouble()
        val edition=if(kind==Stop.SMALL || kind==Stop.DWARF || roll>=.05)Edition.NONE else if(roll<.025)Edition.CHROME else if(roll<.043)Edition.NEBULA else Edition.AURORA
        if(seal!=Seal.NEW && q.kind!=Kind.RUSH && p<lowestP){lowest=cards.size;lowestP=p}
        cards+=Card(uid++,q.id,format,seal,edition)
    }
    if(lowest>=0 && cards[lowest].seal!=Seal.REMATCH)cards[lowest]=cards[lowest].copy(seal=Seal.FOCUS)
    val size=handSize(rules)
    val shields=List(count("firewall")) { "Firewall" }
    // A dwarf planet is a short skirmish: one turn less.
    val turns=turnsFor(rules)-(if(kind==Stop.DWARF)1 else 0)
    // The goal never exceeds what the dealt cards can reach with every answer right.
    val printedAll=cards.map { c->mind.byId[c.id]?.let { printed(c,it,0).let { (e,x)->e*x } } ?: 0 }
    val best=reachable(printedAll,size+swapsFor(rules),turns,Rule.NOVA in rules,Rule.PROJECT in rules)
    // Early on the goal also stays reachable with one wrong answer.
    val cap=if(system<=FORGIVING_SYSTEMS)forgiving(printedAll,size+swapsFor(rules),turns,Rule.NOVA in rules,Rule.PROJECT in rules) else best
    val proposed=target()
    val goal=if(cap>0 && proposed>cap)floor(cap/10)*10 else proposed
    val fight=Fight(kind,goal,turns,turns,swapsFor(rules),cards.take(size),cards.drop(size),rival,rules,shields=shields,subject=subject?.title ?: "",
        site=landing?.index ?: -1,perfect=true)
    val dealt=copy(phase=Phase.FIGHT,fight=fight,nextUid=uid,revenge=revenge-due.toSet(),signals=signals-Signal.DOUBLE_SHIFT,nonce=nonce+1,
        site=landing?.index ?: site)
    // Compare identical hands, including seals, series, pilot and mix on both sides. A natural
    // streak is not equipment. Score neither random procs nor Break-even before setting the goal.
    val reliable=dealt.trialScore(mind)
    val natural=if(modules.isEmpty())reliable else dealt.copy(modules=emptyList()).trialScore(mind)
    val adjusted=balancedGoal(kind,goal,max(best,natural),reliable)
    // An early miss can also break RAID 0 or a series. Replay every possible position of that miss.
    val safe=if(system<=FORGIVING_SYSTEMS && min(turns,cards.size)>1)
        (0 until min(turns,cards.size)).minOf { dealt.trialScore(mind,it) } else reliable
    val aim=min(adjusted,lowerGoal(safe))
    // What was coloured before stays coloured: a second attempt only has to fill the rest.
    val old=floor(aim*(if(landing!=null)tintOf(landing.index) else starTint()))
    // Vega's current brings along what the last place had no room for. It never fills a place on its own.
    val flowed=floor(min(flow,aim*VEGA_FLOW).coerceAtMost(aim*KEPT-old)).coerceAtLeast(0.0)
    return dealt.copy(fight=fight.copy(target=aim,score=old+flowed,kept=old+flowed,flowed=flowed),flow=0.0)
}

private fun lowerGoal(value:Double)=max(1.0,if(value<100)floor(value) else floor(value/10)*10)

internal fun Voyage.balancedGoal(kind:Stop,goal:Double,best:Double,reliable:Double):Double {
    val share=buildShare(kind)
    val extra=max(0.0,reliable-best)
    // If even the deterministic run beats the natural hand by more than an order of
    // magnitude, a single correct card can clear many systems in a row. Apply pressure
    // only to the excess above 12×. Ease keeps this gentle after losses.
    val sustained=(1-exp(-(progress/3.25).pow(2)))*(ease-.5).coerceIn(.2,1.0)
    val surplus=max(0.0,reliable-12*best)
    val requested=goal+share*extra+.25*sustained*(1-share)*surplus
    // A playable ceiling for weak decks. Even in endless mode at least 12 % stays in reserve.
    return lowerGoal(min(requested,reliable*min(.88,share+.18)))
}

/** Same draw order, growth and turn restrictions as live play. Never resolve a final turn into
 * a reward, and never write a simulated answer to the learner's history. */
internal fun Voyage.trialScore(mind:Mind,miss:Int=-1):Double {
    var trial=copy(fight=fight!!.copy(target=Double.MAX_VALUE,perfect=false,
        disabled=fight.disabled+modules.filter { it.key=="stichprobe" }.map { it.uid }))
    while(true) {
        val f=trial.fight!!
        if(f.hand.isEmpty())return f.score
        val c=if(Rule.PROJECT in f.rules)f.hand.first() else f.hand.maxBy { card->
            trial.printed(card,mind.byId.getValue(card.id),0).let { (e,x)->e.toDouble()*x*trial.crewFactor(card,f) }
        }
        val q=mind.byId.getValue(c.id)
        val points=if(f.played.size==miss)0 else 100
        if(f.turns==1 || f.hand.size+f.draw.size==1)return trial.ignite(f,c,q,points,false,-1.0,0).after
        trial=trial.play(c.uid).resolve(q,points)
    }
}

fun Voyage.play(uid:Int):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && f.turns>0)
    val i=f.hand.indexOfFirst { it.uid==uid }
    require(i>=0 && (Rule.PROJECT !in f.rules || i==0))
    return copy(fight=f.copy(active=uid))
}

/** The result of a quick round goes onto the active card before it scores. */
fun Voyage.showered(hits:Int):Voyage {
    val f=fight!!
    require(f.activeCard?.format==Format.RUSH)
    return copy(fight=f.copy(hand=f.hand.map { if(it.uid==f.active)it.copy(hits=hits) else it }))
}

fun Voyage.swap(uid:Int):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && f.swaps>0)
    val i=f.hand.indexOfFirst { it.uid==uid }
    require(i>=0)
    // Without a card to draw the swap would only cost the hand a question.
    require(f.draw.isNotEmpty()){"Der Stapel ist leer."}
    val hand=f.hand.toMutableList()
    hand[i]=f.draw.first()
    return copy(fight=f.copy(hand=hand,draw=f.draw.drop(1),swaps=f.swaps-1))
}

fun Voyage.move(from:Int,to:Int):Voyage {
    require(fight?.active?.let { it<0 } ?: true)
    if(from !in modules.indices || to !in modules.indices || from==to)return this
    val list=modules.toMutableList()
    list.add(to,list.removeAt(from))
    return copy(modules=list)
}
fun Voyage.weigh(uid:Int,format:Format)=copy(modules=modules.map { if(it.uid==uid && it.key=="nutzwertanalyse")it.copy(param=format.ordinal) else it })

/** [even] levels colour and multiplier: both become their mean. It comes after everything else the module does. */
internal data class Effect(val e:Double=0.0,val f:Double=0.0,val x:Double=1.0,val funds:Int=0,val even:Boolean=false) {
    val empty get()=e==0.0 && f==0.0 && x==1.0 && funds==0 && !even
    fun twice()=Effect(e*2,f*2,x*x,funds*2,even)
    fun scaled(s:Double)=Effect(e*s,f*s,1+(x-1)*s,funds,even)
    /** Colour and multiplier after this effect. */
    fun on(colour:Double,factor:Double):Pair<Double,Double> {
        val a=colour+e
        val b=(factor+f)*x
        return if(even)(a+b)/2 to (a+b)/2 else a to b
    }
}
private val NONE=Effect()
internal class Ctx(val v:Voyage,val f:Fight,val card:Card,val q:Exercise,val forecast:Double,val streak:Int,val rnd:Random) {
    val fmt get()=card.format
    val turnIndex get()=f.turnsMax-f.turns
    val last get()=f.turns==1
    val hits get()=f.played.count { it.correct }
    val stack get()=1+f.played.takeLastWhile { it.correct && it.format==fmt }.size
}
internal fun effect(m:Owned,c:Ctx):Effect {
    val v=c.v
    return when(m.key) {
        "paragrafenreiter"->if(c.q.level>=2)Effect(e=40.0) else NONE
        "taschenrechner"->if(c.hits==0 || c.fmt==Format.NUMBER)Effect(e=35.0) else NONE
        "glossar"->Effect(e=if(c.fmt==Format.GAP)30.0 else 10.0)
        "zehnfinger"->Effect(e=if(c.fmt.typed)40.0 else 8.0)
        "checkliste"->if(c.hits>0 || c.fmt==Format.MULTI)Effect(e=35.0) else NONE
        "lastenheft"->Effect(e=if(v.has("pflichtenheft"))60.0 else 20.0)
        "deckungsbeitrag"->Effect(e=5.0*(v.funds-10).coerceIn(0,20))
        "cache"->Effect(e=v.lastEnergy)
        "ergonomie"->Effect(e=15.0*(c.f.turns-1))
        "wetterballon"->Effect(e=if(c.fmt==Format.RUSH)10.0*(if(c.card.hits>=0)c.card.hits else RUSH_PAR) else 10.0)
        "faktencheck"->Effect(e=if(c.fmt==Format.TRUTH)60.0 else 10.0)
        "handbuch"->Effect(e=if(c.q.level>=3)50.0 else 15.0)
        "volumenlizenz"->Effect(e=10.0*v.modules.size)
        "stapel"->Effect(e=12.0*c.stack)
        "schnittstelle"->if(c.f.played.lastOrNull()?.let { it.format.typed!=c.fmt.typed }==true)Effect(x=2.0) else NONE
        "reserve"->Effect(e=6.0*c.f.swaps)
        "rgb"->Effect(e=20.0*v.coloured)
        "corporatedesign"->if(v.here.bodies.getOrNull(c.f.site)?.subject?.title==c.q.subject)Effect(e=35.0) else NONE
        "farbtiefe"->Effect(f=2.0*floor(4*(c.f.score/c.f.target).coerceIn(0.0,1.0)))
        "wiederanlauf"->if(c.f.played.lastOrNull()?.let { !it.correct && !it.skipped }==true)Effect(x=2.5) else NONE
        "ping"->if(c.forecast in 0.0..0.6)Effect(e=45.0) else NONE
        "kaufvertrag","werkvertrag","dienstvertrag"->{
            val earned=when(m.key) {
                "kaufvertrag"->c.hits==0
                "werkvertrag"->!c.card.aided
                else->!c.last
            }
            val set=contracts.all { v.has(it) } && v.modules.first { it.key in contracts }.uid==m.uid
            Effect(e=if(!earned)0.0 else if(m.key=="kaufvertrag")40.0 else 20.0,x=if(set)3.0 else 1.0)
        }
        "primaerschluessel"->if(c.hits==0)Effect(f=3.0) else NONE
        "changemanagement"->if(v.lastFormat!=null && v.lastFormat!=c.fmt)Effect(f=2.0) else NONE
        "pflichtenheft"->Effect(f=if(v.has("lastenheft"))5.0 else 2.0)
        "nutzwertanalyse"->Effect(f=if(c.fmt.ordinal==m.param)5.0 else 1.0)
        "kanban"->Effect(f=4.0)
        "fehlerkultur"->Effect(f=if(c.card.seal==Seal.REMATCH || c.f.played.lastOrNull()?.let { !it.correct && !it.skipped }==true)6.0 else 1.0)
        "ticketsystem"->Effect(f=if(c.card.seal==Seal.DUE || c.card.seal==Seal.FOCUS)3.0 else 1.0)
        "dailyscrum"->Effect(f=c.turnIndex.toDouble())
        "sla"->if(c.streak>=3)Effect(f=3.0) else NONE
        "matrixorganisation"->if(c.f.played.lastOrNull()?.correct==true)Effect(f=4.0) else NONE
        "vieraugen"->if(c.hits%2==1)Effect(f=6.0) else NONE
        "stichprobe"->Effect(f=c.rnd.nextInt(0,7).toDouble())
        "kritischerpfad"->if(c.last)Effect(x=3.0) else NONE
        "breakeven"->if(c.f.score>=c.f.target/2)Effect(x=2.0) else NONE
        "zweifaktor"->if(c.streak>=2 && c.streak%2==0)Effect(x=2.0) else NONE
        "datensparsamkeit"->Effect(x=1.0+v.freeSlots)
        "netzwerkeffekt"->Effect(x=1.25.pow(max(0,v.modules.size-3)))
        "bigdata"->Effect(x=1+.1*(v.cards/10))
        "blockchain"->Effect(x=1+.1*max(0,c.streak-1))
        "kiassistent"->if(c.forecast in 0.0..0.6)Effect(x=3.0) else NONE
        "crowdfunding"->Effect(funds=1)
        "mahnwesen"->if(c.card.seal==Seal.REMATCH)Effect(funds=3) else NONE
        "kaizen"->Effect(e=(m.bonus[c.fmt] ?: 0).toDouble())
        "velocity","retrospektive","ausbilderin"->Effect(f=m.counter.toDouble())
        "lessonslearned","wissensdatenbank"->Effect(e=m.counter.toDouble())
        "pruefungsfieber"->Effect(x=max(2.0,v.system.toDouble()))
        "adakern"->Effect(f=5.0*v.modules.size)
        "pruefungsamt"->if(c.fmt.typed)Effect(x=3.0) else NONE
        "rekursion"->Effect(x=max(1,c.streak).toDouble())
        "quantencomputer"->Effect(even=true)
        "kaltstart"->if(c.hits==0)Effect(x=10.0) else NONE
        else->NONE
    }
}
internal fun Effect.upgraded(m:Owned,c:Ctx):Effect {
    if(m.upgrades==0L)return this
    val rule=m.tuning
    val amount=rule.extra(m.upgrades)
    return when(rule.stat) {
        Boost.ENERGY->if(e>0)copy(e=e+amount) else this
        Boost.FOCUS->if(f>0 || m.key=="stichprobe")copy(f=f+amount) else this
        Boost.FACTOR->if(x>1.0)copy(x=x+amount) else this
        Boost.COPY->if(!empty)copy(x=x*(1+amount)) else this
        Boost.PER_MODULE->copy(e=e+amount*c.v.modules.size)
        Boost.PER_TURN->copy(e=e+amount*(c.f.turns-1))
        Boost.PER_SWAP->copy(e=e+amount*c.f.swaps)
        Boost.PER_STACK->copy(e=e+amount*c.stack)
        Boost.GROWTH->copy(e=e*(1+amount),f=f*(1+amount))
        Boost.PER_PLAY->copy(f=f+amount*c.turnIndex)
        Boost.PER_CARD->copy(f=f+amount)
        Boost.SECONDS->this // see rushSeconds
        Boost.INCOME->this // credited at the end of the fight
    }
}
internal fun Voyage.isActive(m:Owned,f:Fight)=m.uid !in f.disabled && m.idle==0 &&
    !(Rule.PRIVACY in f.rules && m.def.family==Family.ECONOMY)
/** RAID 1 copies its right neighbour, the twin copies the rightmost module. Copies of copies resolve with a depth limit. */
internal fun Voyage.resolveEffect(i:Int,c:Ctx,depth:Int=0):Effect {
    val m=modules[i]
    if(depth>6 || !isActive(m,c.f))return NONE
    val raw=when(m.key) {
        "raid1"->if(i+1<modules.size)resolveEffect(i+1,c,depth+1) else NONE
        "digitalerzwilling"->modules.indices.lastOrNull { it!=i }?.let { resolveEffect(it,c,depth+1) } ?: NONE
        else->effect(m,c)
    }
    return raw.upgraded(m,c)
}

/** The module whose work [i] does: itself, or for a copy the one it copies. −1 if there is nothing to copy. */
internal fun Voyage.source(i:Int,depth:Int=0):Int=when {
    i !in modules.indices || depth>6->-1
    modules[i].key=="raid1"->source(i+1,depth+1)
    modules[i].key=="digitalerzwilling"->source(modules.indices.lastOrNull { it!=i } ?: -1,depth+1)
    else->i
}
/** How long a quick round runs, with every Pufferzeit on board, copied and doubled ones included. */
val Voyage.rushSeconds:Int get() {
    val f=fight
    fun on(m:Owned)=if(f==null)m.idle==0 else isActive(m,f)
    val cores=modules.any { it.key=="mehrkern" && on(it) }
    return RUSH_SECONDS+modules.indices.sumOf { i->
        val s=source(i)
        if(s<0 || modules[s].key!="pufferzeit" || !on(modules[i]) || !on(modules[s]))0 else {
            var extra=(RUSH_EXTRA+modules[s].tuning.extra(modules[s].upgrades)).toInt()
            if(listOf(i-1,i+1).any { modules.getOrNull(it)?.let { n->n.key=="raid0" && on(n) }==true })extra*=2
            if(cores)extra*=2
            extra
        }
    }
}

/** Builds energy and focus step by step. Order: card, chain, seals, series, modules from left to right, card edition. */
internal fun Voyage.ignite(f:Fight,card:Card,q:Exercise,points:Int,skipped:Boolean,forecast:Double,lfStar:Int):Ignition {
    val steps=ArrayList<Step>()
    val fmt=card.format
    var e=card.energy.toDouble()
    var x=fmt.focus.toDouble()
    fun step(label:String,kind:StepKind,module:Int=-1,times:Double=1.0){steps+=Step(label,e,x,kind,module,times)}
    step(if(card.hits>=0)counted(card.hits,"richtige Antwort","richtige Antworten") else fmt.title,StepKind.BASE)
    val star=stars[fmt] ?: 0
    if(star>0){e+=star*fmt.starEnergy;x+=star*fmt.starFocus;step("Sternkarte ${fmt.hue} · Stufe $star",StepKind.BASE)}
    if(q.level>1){e+=15.0*(q.level-1);step("Schwierigkeit ${q.level}",StepKind.BASE)}
    if(lfStar>0){e+=5.0*lfStar;step("LF ${q.field} · "+"★".repeat(lfStar),StepKind.BASE)}
    if(card.edition==Edition.CHROME){e+=50;step("Chrom",StepKind.EDITION)}
    if(card.edition==Edition.NEBULA){x+=10;step("Nebel",StepKind.EDITION)}
    if(pilot==Pilot.NOVA && pages>0){e+=NOVA_PAGE*pages;step("Nova · "+counted(pages,"Seite","Seiten"),StepKind.BASE)}
    if(card.aided){e/=2;step("Tipp · Farbe halbiert",StepKind.BASE)}
    val base=e
    val correct=if(fmt==Format.FREE)points>=50 else points>=100
    val before=f.score
    if(skipped) {
        steps+=Step("Weiß ich nicht · Serie bleibt",0.0,0.0,StepKind.RESULT)
        return Ignition(steps,0.0,before,before,false,-stakeOn(f),card,true,points,base=base,streak=streak)
    }
    if(!correct) {
        // One of Luna's lives pays for everything: series, points and the try itself.
        val lost=stakeOn(f)
        if(lost>0)steps+=Step("Otta · Einsatz verloren · −$lost Funken",0.0,0.0,StepKind.MONEY)
        if(pilot==Pilot.LUNA && lives>0) {
            steps+=Step("Luna · auf den Pfoten gelandet",0.0,0.0,StepKind.SHIELD)
            steps+=Step("Keine Punkte",0.0,0.0,StepKind.RESULT)
            return Ignition(steps,0.0,before,before,false,0,card,false,points,base=base,shield=true,streak=streak,saved=true)
        }
        // A new card or a shield keeps the series. The auditor takes a share of the fight score for a mistake.
        val fresh=card.seal==Seal.NEW
        val audit=Rule.AUDIT in f.rules && before>0
        val shield=!fresh && f.shields.isNotEmpty() && (streak>0 || audit)
        if(fresh)steps+=Step("Neu · Serie bleibt",0.0,0.0,StepKind.SHIELD)
        if(shield)steps+=Step(f.shields.first()+" fängt den Fehler ab · Serie bleibt",0.0,0.0,StepKind.SHIELD)
        val penalty=if(audit && !fresh && !shield)floor(before*AUDIT_SHARE) else 0.0
        if(penalty>0)steps+=Step("Auditorin · −25 % der Punkte",-penalty,0.0,StepKind.PENALTY)
        steps+=Step("Keine Punkte",0.0,0.0,StepKind.RESULT)
        val kept=if(fresh || shield)streak else 0
        return Ignition(steps,0.0,before,before-penalty,false,-lost,card,false,points,penalty,base,shield,kept)
    }
    // Mixing is visible: three hits in a row in three subject colours.
    val colours=(mix+q.subject).takeLast(3)
    val mixed=Rule.LEGACY !in f.rules && colours.size==3 && colours.distinct().size==3
    if(mixed){x+=3;step("Mischung · drei Fächer",StepKind.CHAIN)}
    if(fmt==Format.FREE && points<100){e*=points/100.0;step("Teilweise gelöst · $points %",StepKind.BASE)}
    when(card.seal) {
        // Trying new material pays: a newcomer with recognition cards only still wins the first landing.
        Seal.NEW->{x+=1;step("Neu · Multiplikator +1",StepKind.SEAL)}
        Seal.FOCUS->{x*=2;step("Schwachpunkt ×2",StepKind.SEAL,times=2.0)}
        Seal.REMATCH->{x*=3;step("Revanche ×3",StepKind.SEAL,times=3.0)}
        else->{}
    }
    if(card.case){x*=2;step("Fallakte ×2",StepKind.SEAL,times=2.0)}
    if(Rule.NOVA in f.rules){x*=2;step("Supernova ×2",StepKind.SEAL,times=2.0)}
    val crew=crewFactor(card,f)
    if(pilot==Pilot.PIXEL && crew>1){x*=crew;step("Pixel · neue Fragenart ×"+factorText(crew),StepKind.CHAIN,times=crew)}
    val series=streak+1
    val chain=seriesFactor(series)
    if(chain>1){x*=chain;step("Serie $series · ×"+factorText(chain),StepKind.STREAK,times=chain)}
    var funds=if(card.seal==Seal.DUE)2 else 0
    if(funds>0)steps+=Step("Fällig gelöst · +2 Funken",e,x,StepKind.MONEY)
    val stake=stakeOn(f)
    if(stake>0){funds+=stake;steps+=Step("Otta · Einsatz verdoppelt · +$stake Funken",e,x,StepKind.MONEY)}
    // Every answer rolls its own dice, so a Stichprobe is not the same number all fight long.
    val ctx=Ctx(this,f,card,q,forecast,series,rng(97+1009*cards))
    val raw=modules.indices.map { resolveEffect(it,ctx) }
    val pareto=modules.indices.any { modules[it].key=="pareto" && isActive(modules[it],f) }
    val strongest=if(!pareto)-1 else raw.indices.filter { modules[it].key!="pareto" && !raw[it].empty }.maxByOrNull { i->
        raw[i].on(e,x).let { (a,b)->a*b }
    } ?: -1
    val cores=modules.any { it.key=="mehrkern" && isActive(it,f) }
    for((i,m) in modules.withIndex()) {
        if(!isActive(m,f))continue
        var effect=raw[i]
        val neighbours=listOf(i-1,i+1).filter { it in modules.indices }
        if(neighbours.any { modules[it].key=="raid0" && isActive(modules[it],f) })effect=effect.twice()
        if(m.key!="mehrkern" && cores)effect=effect.twice()
        if(pareto && m.key!="pareto")effect=if(i==strongest)effect.twice() else effect.scaled(.8)
        if(!effect.empty) {
            effect.on(e,x).let { (a,b)->e=a;x=b }
            funds+=effect.funds
            step(m.def.name,if(effect.funds>0 && effect.copy(funds=0).empty)StepKind.MONEY else StepKind.MODULE,m.uid,effect.x)
        }
        when(m.edition) {
            Edition.CHROME->{e+=50;step(m.def.name+" · Chrom",StepKind.EDITION,m.uid)}
            Edition.NEBULA->{x+=10;step(m.def.name+" · Nebel",StepKind.EDITION,m.uid)}
            Edition.AURORA->{x*=1.5;step(m.def.name+" · Polarlicht",StepKind.EDITION,m.uid,1.5)}
            else->{}
        }
    }
    if(card.edition==Edition.AURORA){x*=1.5;step("Polarlicht ×1,5",StepKind.EDITION,times=1.5)}
    x=max(1.0,x)
    // Bit's beat comes last: it doubles or halves everything the modules have built up before.
    if(pilot==Pilot.BIT){x*=crew;step((if(crew>1)"Bit · im Takt ×" else "Bit · zwischen den Takten ×")+factorText(crew),StepKind.CHAIN,times=crew)}
    e=max(0.0,e)
    // A player may answer the weakest cards first or move/sell a module after landing.
    // A completely correct round must still pass. This bonus never feeds into trialScore.
    val rawGain=floor(e*x)
    val last=f.turns==1 || f.hand.size+f.draw.size==1
    val bridge=f.perfect && last && !card.aided && points==100 && before+rawGain<f.target
    val gain=if(bridge)f.target-before else rawGain
    if(bridge) {
        x=gain/e
        step("Fehlerfrei · Ziel erreicht",StepKind.CHAIN)
    }
    steps+=Step("Punkte",e,x,StepKind.RESULT)
    return Ignition(steps,gain,before,if(bridge)f.target else before+gain,true,funds,card,false,points,base=base,streak=series)
}
/** 1.5 as "1,5", 2.0 as "2". */
fun factorText(x:Double):String {
    if(abs(x)>=1e12)return number(x)
    if(x==floor(x))return x.toLong().toString()
    return "%.2f".format(java.util.Locale.GERMANY,x).trimEnd('0').trimEnd(',')
}

/**
 * Resolves the active card. [points] is 0 to 100; [skipped] means "Weiß ich nicht": the turn is used, the series stays.
 * [written] marks an answer the learner typed although there were options.
 */
fun Voyage.resolve(q:Exercise,points:Int,skipped:Boolean=false,forecast:Double=-1.0,lfStar:Int=0,written:Boolean=false):Voyage {
    val f=fight!!
    val card=f.activeCard ?: error("Keine Karte gespielt")
    require(phase==Phase.FIGHT && card.id==q.id.task)
    val scored=ignite(f,card,q,points,skipped,forecast,lfStar)
    val found=if(scored.correct && pilot==Pilot.KERNEL && tools.size<toolSlots)finds.random(rng(53+211*cards)) else null
    val page=scored.correct && pilot==Pilot.NOVA && (card.format.typed || written)
    val note=if(found!=null)"Kernel · ${found.title} gefunden" else if(page)"Nova · neue Seite im Buch" else null
    val ig=if(note==null)scored else scored.copy(tool=found,steps=scored.steps.dropLast(1).let { it+it.last().copy(label=note,kind=StepKind.FIND,module=-1,times=1.0) }+scored.steps.last())
    val hand=f.hand.toMutableList()
    val index=hand.indexOfFirst { it.uid==card.uid }
    hand.removeAt(index)
    val draw=f.draw.toMutableList()
    if(draw.isNotEmpty())hand.add(index.coerceAtMost(hand.size),draw.removeAt(0))
    val ok=ig.correct
    val shields=if(ig.shield && !ig.saved)f.shields.drop(1) else f.shields
    var disabled=f.disabled
    if(!ok && !skipped)for((i,m) in modules.withIndex())if(m.key=="raid0" && isActive(m,f))
        disabled=disabled+listOf(i-1,i+1).filter { it in modules.indices }.map { modules[it].uid }
    val played=Played(q.id.task,q.field,card.format,ok,skipped,ig.gain,card.seal,q.subject)
    val next=f.copy(hand=hand,draw=draw,turns=if(ig.saved)f.turns else f.turns-1,score=ig.after,active=-1,played=f.played+played,last=ig,
        shields=shields,disabled=disabled,perfect=f.perfect && ok && points==100 && !card.aided)
    val built=ig.modules.take(3).joinToString(" + ")
    val kept=skipped || ok || ig.shield || card.seal==Seal.NEW
    var s=stats.copy(right=stats.right+(if(ok)1 else 0),miss=stats.miss+(if(!ok && !skipped)1 else 0),
        unknown=stats.unknown+(if(skipped)1 else 0),caught=stats.caught+(if(ig.shield)1 else 0),typed=stats.typed+(if(ok && card.format.typed)1 else 0),
        due=stats.due+(if(ok && card.seal==Seal.DUE)1 else 0),fresh=stats.fresh+(if(card.seal==Seal.NEW)1 else 0),
        rematch=stats.rematch+(if(ok && card.seal==Seal.REMATCH)1 else 0),
        wrong=if(!ok && q.kind!=Kind.RUSH)(stats.wrong+q.id.task).distinct().takeLast(40) else stats.wrong,
        solid=if(ok && (card.seal==Seal.DUE || card.seal==Seal.REMATCH))(stats.solid+q.id.task).distinct().takeLast(40) else stats.solid)
    if(ig.streak>s.bestStreak)s=s.copy(bestStreak=ig.streak)
    if(ig.gain>s.bestGain)s=s.copy(bestGain=ig.gain,bestNote=if(built.isBlank())card.format.title else built)
    val grown=modules.map { m->
        if(!ok || !isActive(m,f))return@map m
        when(m.key) {
            "kaizen"->m.copy(bonus=m.bonus+(card.format to (m.bonus[card.format] ?: 0)+4))
            "lessonslearned"->if(card.seal==Seal.REMATCH)m.copy(counter=m.counter+3) else m
            "wissensdatenbank"->if(card.seal==Seal.NEW)m.copy(counter=m.counter+3) else m
            "ausbilderin"->if(card.seal==Seal.FOCUS)m.copy(counter=m.counter+1) else m
            else->m
        }
    }.toMutableList()
    // Open Source: with every right answer another module gets better, whichever it is.
    if(ok)for(m in modules)if(m.key=="opensource" && isActive(m,f)) {
        val others=grown.indices.filter { grown[it].uid!=m.uid }
        if(others.isNotEmpty())others.random(rng(613+cards)).let { grown[it]=grown[it].copy(upgrades=grown[it].upgrades+1) }
    }
    val returns=if(ok || q.kind==Kind.RUSH)revenge else revenge.filter { it.id!=q.id.task }+Revenge(q.id.task,fights+revengeDelay)
    var v=copy(fight=next,funds=max(0,funds+ig.funds),modules=grown,stats=s,revenge=returns,
        mix=if(ok)(mix+q.subject).takeLast(3) else if(kept)mix else emptyList(),
        lastFormat=if(skipped)lastFormat else card.format,lastSubject=if(skipped)lastSubject else q.subject,streak=ig.streak,
        lastEnergy=if(ok)ig.base else lastEnergy,
        cards=cards+1,score=score+ig.gain,
        lives=if(ig.saved)lives-1 else lives,
        pages=if(page)pages+1 else pages,
        tools=if(found!=null)tools+found else tools)
    if(next.won)v=v.finish(true)
    else if(next.turns<=0 || next.hand.isEmpty())v=v.finish(false)
    return v
}

/** The most colour a lost place keeps, so a second attempt still asks something. */
const val KEPT=.85

private fun Voyage.finish(won:Boolean):Voyage {
    val f=fight!!
    val items=ArrayList<Item>()
    var prize:PackKind?=null
    if(won) {
        val base=f.stop.reward
        items+=Item("Sieg · "+if(f.rival>=0)rivalOf(f.rival)!!.name else f.stop.title,base)
        if(f.rival==COMMISSION_ID)items+=Item("Prüfung bestanden",5)
        val hot=if(f.stop==Stop.SUN && f.rival!=COMMISSION_ID)star?.takeIf { it.bonus>0 } else null
        if(hot!=null)items+=Item(hot.title,hot.bonus)
        prize=when {
            f.rival==SINGULARITY_ID->PackKind.MODULES
            f.stop==Stop.DWARF->listOf(PackKind.STARS,PackKind.STARS,PackKind.TOOLS,PackKind.TOOLS,PackKind.MODULES)[rng(43).nextInt(5)]
            else->null
        }
        if(f.turns>0)items+=Item("Übrige Versuche",f.turns)
        val interest=min(funds/5,interestCap)
        if(interest>0)items+=Item("Zinsen",interest)
    }
    val daily=2*modules.count { it.key=="tagesgeld" && isActive(it,f) }
    if(daily>0)items+=Item("Tagesgeld",daily)
    val cloud=count("cloudabo")
    if(cloud>0)items+=Item("Cloud-Abo",-cloud)
    var leased=modules.map { m->
        if(m.upgrades==0L || m.tuning.stat!=Boost.INCOME || !isActive(m,f))return@map m
        // Tenths belong to this particular module and survive a save or a change of position.
        val total=m.credit+m.upgrades*m.tuning.tenths
        if(total>=10)items+=Item(m.def.name+" · Aufwertung",(total/10).toInt())
        m.copy(credit=(total%10).toInt())
    }
    var money=funds+items.sumOf { it.value }
    leased=leased.mapNotNull { m->
        if(m.lease<=0)return@mapNotNull m
        if(money>=2){money-=2;items+=Item("Leasingrate · "+m.def.name,-2);m.copy(lease=m.lease-1)}
        else {items+=Item("Zurückgegeben · "+m.def.name,0);null}
    }
    money=money.coerceAtLeast(0)
    val fullInterest=won && min(funds/5,interestCap)==interestCap
    val clean=f.played.all { it.correct }
    val r=rng(41)
    var starsNow=stars
    leased=leased.map { m->
        var x=m
        if(x.idle>0)x=x.copy(idle=x.idle-1)
        if(!isActive(m,f))return@map x
        when(x.key) {
            "zinseszins"->if(fullInterest)x.copy(counter=x.counter+1) else x
            "velocity"->if(won && f.turnsMax-f.turns<=2)x.copy(counter=x.counter+1) else x
            "retrospektive"->if(clean && f.played.isNotEmpty())x.copy(counter=x.counter+1) else x
            "zertifikat"->{
                if(won && f.stop==Stop.SUN){val fm=Format.entries[r.nextInt(Format.entries.size)];starsNow=starsNow+(fm to (starsNow[fm] ?: 0)+1)}
                x
            }
            else->x
        }
    }
    var hulls=hulls
    var backup=false
    var lost=false
    if(!won) {
        val ready=modules.filter { isActive(it,f) }.mapTo(hashSetOf()) { it.uid }
        val b=leased.indexOfFirst { it.key=="backup" && it.uid in ready }
        // High availability catches the first defeat of a system. Its counter remembers the last one it caught.
        val h=leased.indexOfFirst { it.key=="hochverfuegbar" && it.uid in ready && it.param!=system }
        if(h>=0){leased=leased.mapIndexed { i,m->if(i==h)m.copy(param=system) else m };backup=true}
        else if(b>=0){leased=leased.filterIndexed { i,_->i!=b };backup=true}
        else {hulls--;lost=true}
    }
    // A rematch that was never played is still open: it comes back in the next fight.
    val missed=(f.hand+f.draw).filter { it.seal==Seal.REMATCH }.map { Revenge(it.id,fights+1) }
    val exam=f.rival==COMMISSION_ID
    val repaired=won && exam && hulls<hullsMax
    if(repaired)hulls++
    // Nothing is left grey: a lost place waits for the next attempt.
    val retry=!won && hulls>0
    val nova=won && Rule.NOVA in f.rules
    val flow=if(won && pilot==Pilot.VEGA)max(0.0,f.score-f.target) else 0.0
    val outcome=Outcome(won,f.stop,items,max(0.0,f.target-f.score),lost,backup,retry,f.rival,f.score,f.target,exam,repaired,prize,nova,flow)
    // The prize waits until the shop: the singularity leaves a legendary module, a dwarf planet a pack.
    val reward=prize?.let { kind->
        val r2=rng(47)
        if(f.rival==SINGULARITY_ID) {
            val keys=catalog.filter { it.rarity==Rarity.LEGENDARY && it.key !in locked && !owns(it.key) }.shuffled(r2).take(3).map { it.key }
                .ifEmpty { rollModules(r2,3,emptySet(),legendary=true) }
            PackOpen(kind,keys,keys.map { editionRoll(r2,true) })
        } else packFor(kind,r2)
    }?.takeIf { it.choices.isNotEmpty() }
    return copy(phase=Phase.RESULT,funds=money,modules=leased,stars=starsNow,hulls=hulls,outcome=outcome,fights=fights+1,revenge=revenge+missed.filter { m->revenge.none { it.id==m.id } },pack=reward ?: pack,
        flow=flow,lives=if(won && f.stop==Stop.SUN)min(CAT_LIVES,lives+CAT_REST) else lives,
        visited=if(f.site<0)visited else if(won)(visited+f.site).distinct() else visited-f.site,
        tints=(if(f.site>=0)f.site else -1-sun).let { if(won)tints-it else tints+(it to min(KEPT,f.tint.toDouble())) },
        flawless=if(won && f.site>=0 && clean && f.played.size>=2)flawless+f.site else flawless,
        patched=if(won && f.site in tints)patched+f.site else patched,
        ease=adapt(ease,f.score,f.target,won,f.turnsMax-f.turns,f.turnsMax),
        stats=stats.copy(won=stats.won+(if(won)1 else 0),lost=stats.lost+(if(won)0 else 1),exams=stats.exams+(if(won && exam)1 else 0)),
        nonce=nonce+1)
}

fun Voyage.proceed():Voyage {
    require(phase==Phase.RESULT)
    if(hulls<=0)return copy(phase=Phase.OVER,finale=Finale(false,system,stop),fight=null,pack=null)
    // Back in the planet's orbit: a moon is still in reach if none was visited before the landing.
    val o=orbit
    if(o!=null && fight?.stop!=Stop.SUN && fight?.site==o.planet)
        return if(o.moon<0)copy(phase=Phase.ORBIT,fight=null,orbit=o.copy(landed=true),nonce=nonce+1) else copy(fight=null,orbit=null).openShop(0)
    val options=moonOptions()
    // A planet without moons leads straight to the shop, with the discount for the direct route.
    if(options.isEmpty())return copy(fight=null,moons=emptyList()).openShop(1)
    return copy(phase=Phase.ROUTE,fight=null,moon=options.first(),moons=options)
}
/** Moons in reach after a fight: those of the planet, or one station near the star. */
fun Voyage.moonOptions():List<Moon> {
    val f=fight
    val planet=f?.takeIf { it.stop!=Stop.SUN }?.let { here.bodies.getOrNull(it.site) }
    val options=planet?.moons ?: listOf(moonFor())
    return options.filter { it!=Moon.ECHO || revenge.isNotEmpty() }
}

/**
 * Flies to a planet. One with moons opens its orbit, where the rocket chooses between the planet and a moon.
 * A planet without moons is landed on straight from the system: the caller enters the fight instead.
 */
fun Voyage.approach(index:Int):Voyage {
    require(phase==Phase.MAP && stop<2 && pack==null)
    val v=if(site!=index)select(index) else this
    val b=v.open.first { it.index==index }
    require(orbits(b)){"Hier ist kein Mond in Reichweite."}
    return v.copy(phase=Phase.ORBIT,orbit=Orbit(index),nonce=nonce+1)
}
/** The planet of the current orbit. */
val Voyage.orbiting get()=orbit?.let { here.bodies.getOrNull(it.planet) }
/** Lands on moon [index] of the orbited planet. The fuel reaches one moon per planet. */
fun Voyage.visitMoon(index:Int):Voyage {
    val o=orbit
    require(phase==Phase.ORBIT && o!=null && o.moon<0)
    val m=orbiting!!.moons[index]
    return copy(phase=Phase.MOON,moon=m,orbit=o.copy(moon=index),mooned=mooned+o.planet,nonce=nonce+1)
}
/**
 * Leaves the orbit. Before anything happened the rocket returns to the system; after the landing it flies on to
 * the shop, with the discount of the direct route when no moon was visited.
 */
fun Voyage.leaveOrbit():Voyage {
    val o=orbit
    require(phase==Phase.ORBIT && o!=null)
    if(!o.landed) {
        require(o.moon<0){"Erst landen: Der Planet wartet."}
        return copy(phase=Phase.MAP,orbit=null,nonce=nonce+1)
    }
    return copy(orbit=null).openShop(if(o.moon<0)1 else 0)
}

fun Voyage.chooseRoute(viaMoon:Boolean,index:Int=0):Voyage {
    require(phase==Phase.ROUTE)
    if(!viaMoon)return openShop(1)
    val chosen=moons.getOrNull(index) ?: moon!!
    return when(chosen) {
        Moon.ECHO->copy(revenge=revenge.sortedBy { it.due }.mapIndexed { i,it->if(i<2)it.copy(due=fights) else it }).openShop(0)
        else->copy(phase=Phase.MOON,moon=chosen)
    }
}
/** Preview the exact payout, including spark substitutions for a full hull or fully upgraded modules. */
internal fun Voyage.withMoonReward(score:Int):Voyage {
    val r=rng(61)
    val l=moonHere.level.coerceIn(1,3)-1
    if(moonHere.game.scored && moon!=Moon.ECHO)return copy(funds=funds+(if(score<0)WORD_USUAL else score.coerceIn(1,WORD_TOP)))
    return when(moon!!) {
        Moon.STATION->if(hulls<hullsMax)copy(hulls=hulls+1,funds=funds+listOf(0,3,6)[l]) else copy(funds=funds+listOf(4,7,10)[l])
        Moon.FOUND->copy(funds=funds+foundSparks[l])
        Moon.RUSH->copy(funds=funds+(if(score<0)rushCap[l] else (score*(l+1)).coerceAtMost(rushCap[l])))
        Moon.LAB->{
            var s=stars
            repeat(if(l==2)2 else 1) { val f=Format.entries[r.nextInt(Format.entries.size)];s=s+(f to (s[f] ?: 0)+1) }
            copy(stars=s,funds=funds+(if(l==1)3 else 0))
        }
        Moon.WORKSHOP->{
            val plain=modules.indices.filter { modules[it].edition==Edition.NONE }
            if(plain.isEmpty())copy(funds=funds+listOf(4,6,9)[l]) else {
                val i=plain[r.nextInt(plain.size)]
                val ed=listOf(Edition.CHROME,Edition.NEBULA,Edition.AURORA)[l]
                copy(modules=modules.mapIndexed { k,m->if(k==i)m.copy(edition=ed) else m })
            }
        }
        Moon.ECHO->this
    }
}

/** Return to orbit or visit the shop only once the learner accepts the result. */
fun Voyage.moonDone(success:Boolean,score:Int=-1):Voyage {
    require(phase==Phase.MOON)
    val v=if(success)withMoonReward(score) else this
    val o=orbit
    if(o!=null && !o.landed)return v.copy(phase=Phase.ORBIT,moon=null,nonce=nonce+1)
    return v.copy(orbit=null).openShop(0)
}
/** How a number is entered: eight bit switches, digit wheels in base 16 or 8, or one of four choices. */
enum class RiddleInput(val base:Int,val digits:Int) { BITS(2,8), HEX(16,2), OCTAL(8,3), CHOICE(0,0) }

/** The binary digits of a byte in two groups of four, e.g. "1011 0111". */
fun byteText(n:Int)=n.toString(2).padStart(8,'0').let { it.take(4)+" "+it.drop(4) }

private fun Voyage.rollModules(r:Random,count:Int,exclude:Set<String>,legendary:Boolean=false):List<String> {
    val pool=catalog.filter { it.key !in locked && it.key !in exclude && !owns(it.key) &&
        (legendary || system>1 || it.rarity<Rarity.EPIC) }
    val chosen=ArrayList<String>()
    repeat(count) {
        val open=pool.filter { it.key !in chosen }
        if(open.isEmpty())return chosen
        // Epic modules become more frequent in later systems, when builds need their multipliers.
        val weights=open.map { d->when(d.rarity){Rarity.LEGENDARY->if(legendary)3.0 else d.rarity.weight.toDouble();Rarity.EPIC->if(legendary)12.0 else 3.0+system.coerceAtMost(8);else->d.rarity.weight.toDouble()} }
        var roll=r.nextDouble()*weights.sum()
        val i=weights.indices.first { roll-=weights[it];roll<=0 || it==weights.lastIndex }
        chosen+=open[i].key
    }
    return chosen
}
private fun editionRoll(r:Random,pack:Boolean):Edition {
    val x=r.nextDouble()
    return when {
        pack && x<.02->Edition.ANTIMATTER
        x<(if(pack).06 else .03)->Edition.CHROME
        x<(if(pack).09 else .05)->Edition.NEBULA
        x<(if(pack).11 else .06)->Edition.AURORA
        else->Edition.NONE
    }
}
private fun premium(e:Edition)=when(e){Edition.CHROME,Edition.NEBULA->2;Edition.AURORA->4;Edition.ANTIMATTER->5;Edition.NONE->0}
private fun Voyage.moduleOffers(r:Random):List<Offer> {
    val n=2+(if(Voucher.SHELF in vouchers)1 else 0)
    return rollModules(r,n,emptySet()).map { key->
        val ed=editionRoll(r,false)
        Offer(OfferKind.MODULE,key,moduleByKey.getValue(key).price+premium(ed),ed)
    }
}
fun Voyage.openShop(discount:Int):Voyage {
    val r=rng(23)
    val packs=List(2){PackKind.entries[r.nextInt(PackKind.entries.size)]}.map { Offer(OfferKind.PACK,it.name,it.price) }
    val voucher=Voucher.entries.filter { it !in vouchers && (it.after==null || Voucher.valueOf(it.after) in vouchers) }
        .shuffled(r).take(1).map { Offer(OfferKind.VOUCHER,it.name,10) }
    val offers=(moduleOffers(r)+packs+voucher).toMutableList()
    // A separate roll leaves the module/voucher selection reproducible. One pack always remains.
    if(modules.isNotEmpty()) {
        val upgrade=when(rng(569).nextInt(100)) {
            in 0..2->Upgrade.CHOICE
            in 3..32->Upgrade.RANDOM
            else->null
        }
        if(upgrade!=null)offers[offers.indexOfLast { it.kind==OfferKind.PACK }]=Offer(OfferKind.UPGRADE,upgrade.name,upgrade.price)
    }
    val skonto=has("skonto")
    val shop=Shop(offers,0,if(Signal.RADIO in signals)1 else 0,Signal.FREE_MODULE in signals,discount,skonto)
    return copy(phase=Phase.SHOP,shop=shop,signals=signals-Signal.FREE_MODULE-Signal.RADIO,moon=null,nonce=nonce+1,
        discovered=discovered+offers.filter { it.kind==OfferKind.MODULE }.map { it.key })
}
private fun Voyage.packFor(kind:PackKind,r:Random):PackOpen=when(kind) {
    PackKind.STARS->PackOpen(kind,Format.entries.shuffled(r).take(3).map { it.name })
    PackKind.TOOLS->PackOpen(kind,Tool.entries.shuffled(r).take(3).map { it.name })
    PackKind.MODULES->rollModules(r,3,emptySet(),legendary=true).let { keys->PackOpen(kind,keys,keys.map { editionRoll(r,true) }) }
}
fun Voyage.buy(index:Int,build:Boolean=false,targetUid:Int?=null):Voyage {
    val s=shop!!
    require(phase==Phase.SHOP && pack==null)
    val o=s.offers[index]
    require(!o.sold && (!build || (o.kind==OfferKind.MODULE && has("makeorbuy"))))
    val cost=price(o,build)
    require(funds>=cost){"Zu wenige Funken."}
    val sold=s.copy(offers=s.offers.mapIndexed { i,it->if(i==index)it.copy(sold=true) else it },purchases=s.purchases+1,
        freeModule=s.freeModule && !(o.kind==OfferKind.MODULE && cost==0 && !build))
    val r=rng(71)
    return when(o.kind) {
        OfferKind.UPGRADE->{
            require(modules.isNotEmpty()){"Kein Modul an Bord."}
            val target=when(Upgrade.valueOf(o.key)) {
                Upgrade.RANDOM->{
                    require(targetUid==null)
                    modules.sortedBy { it.uid }.random(r)
                }
                Upgrade.CHOICE->requireNotNull(modules.find { it.uid==targetUid }){"Wähle ein Modul an Bord."}
            }
            val tuned=target.copy(upgrades=target.upgrades+1)
            copy(funds=funds-cost,shop=sold,modules=modules.map { if(it.uid==target.uid)tuned else it },nonce=nonce+1)
        }
        OfferKind.MODULE->{
            require(canInstall(o.key,o.edition)){"Alle Modulplätze sind belegt."}
            val key=installedKey(o.key,r)
            val lease=if(o.key=="leasing")6 else 0
            // The gift waits for a plain module; it never overwrites a finish that was paid for.
            val aurora=Signal.AURORA in signals && o.edition==Edition.NONE
            val owned=Owned(nextUid,key,if(aurora)Edition.AURORA else o.edition,lease=lease,idle=if(build)2 else 0,
                paid=if(lease>0)0 else cost)
            copy(funds=funds-cost,shop=sold,modules=modules+owned,nextUid=nextUid+1,signals=if(aurora)signals-Signal.AURORA else signals,discovered=discovered+key)
        }
        OfferKind.PACK->copy(funds=funds-cost,shop=sold,pack=packFor(PackKind.valueOf(o.key),r),nonce=nonce+1)
        OfferKind.VOUCHER->copy(funds=funds-cost,shop=sold,vouchers=vouchers+Voucher.valueOf(o.key))
    }
}
private fun Voyage.installedKey(key:String,r:Random):String {
    if(key!="leasing")return key
    return catalog.filter { it.rarity==Rarity.RARE && it.key!="leasing" && it.key !in locked && !owns(it.key) }
        .map { it.key }.ifEmpty { listOf("tagesgeld") }.random(r)
}
fun Voyage.pick(choice:Int):Voyage {
    val p=pack!!
    val key=p.choices[choice]
    return when(p.kind) {
        PackKind.STARS->Format.valueOf(key).let { copy(stars=stars+(it to (stars[it] ?: 0)+1),pack=null) }
        PackKind.TOOLS->{
            require(tools.size<toolSlots){"Alle Werkzeugplätze sind belegt."}
            copy(tools=tools+Tool.valueOf(key),pack=null)
        }
        PackKind.MODULES->{
            val ed=p.editions.getOrElse(choice){Edition.NONE}
            require(canInstall(key,ed)){"Alle Modulplätze sind belegt."}
            val installed=installedKey(key,rng(71))
            copy(modules=modules+Owned(nextUid,installed,ed,lease=if(key=="leasing")6 else 0,
                paid=if(key=="leasing")0 else moduleByKey.getValue(key).price),
                nextUid=nextUid+1,pack=null,discovered=discovered+installed)
        }
    }
}
fun Voyage.skipPack()=copy(pack=null)
fun Voyage.reroll():Voyage {
    val s=shop!!
    require(phase==Phase.SHOP && pack==null)
    val cost=rerollPrice
    require(funds>=cost){"Zu wenige Funken."}
    val r=rng(83+s.rerolls)
    val fresh=moduleOffers(r)
    val rest=s.offers.filter { it.kind!=OfferKind.MODULE }
    return copy(funds=funds-cost,shop=s.copy(offers=fresh+rest,rerolls=s.rerolls+(if(s.freeRerolls>0)0 else 1),
        freeRerolls=max(0,s.freeRerolls-1),freeModule=s.freeModule),nonce=nonce+1,discovered=discovered+fresh.map { it.key })
}
fun Voyage.sellValue(m:Owned)=if(m.lease>0)0 else max(1,m.paid/2)
fun Voyage.sell(uid:Int):Voyage {
    require(phase!=Phase.FIGHT || fight?.active==-1)
    val m=modules.first { it.uid==uid }
    require(canRemove(m)){"Verkaufe zuerst ein anderes Modul."}
    return copy(funds=funds+sellValue(m),modules=modules-m)
}
fun Voyage.leave():Voyage {
    require(phase==Phase.SHOP && pack==null)
    // Every body gets its colours back before the star, and the star before the next system.
    val (sys,st)=when {
        stop>=2->if(outcome?.won==false)system to 2 else system+1 to 0
        open.isEmpty()->system to 2
        else->system to if(visited.isEmpty())0 else 1
    }
    val fresh=sys!=system
    return copy(phase=Phase.MAP,shop=null,outcome=null,system=sys,stop=st,site=-1,moons=emptyList(),orbit=null,
        visited=if(fresh)emptyList() else visited,sun=if(fresh)0 else sun,
        tints=if(fresh)emptyMap() else tints,mooned=if(fresh)emptySet() else mooned,
        flawless=if(fresh)emptySet() else flawless,patched=if(fresh)emptySet() else patched)
}
/** A run saved before every planet had to be coloured: planets left out come before the star, lost sites are let go. */
fun Voyage.mended():Voyage {
    if(phase==Phase.ORBIT && orbiting==null)return copy(phase=Phase.MAP,orbit=null,site=-1).mended()
    if(phase!=Phase.MAP)return this
    val known=here.bodies.map { it.index }
    val v=copy(visited=visited.filter { it in known },site=if(site in known)site else -1)
    return if(v.stop>=2 && v.open.isNotEmpty())v.copy(stop=if(v.visited.isEmpty())0 else 1) else if(v.stop<2 && v.open.isEmpty())v.copy(stop=2) else v
}
/** Chooses the landing site, or at the centre the star whose rival is challenged. */
fun Voyage.select(index:Int):Voyage {
    require(phase==Phase.MAP && pack==null)
    if(stop>=2)return copy(sun=index.coerceIn(0,rivalsAt(system).lastIndex))
    require(open.any { it.index==index }){"Dieser Planet leuchtet schon."}
    return copy(site=index)
}
/** Tools act on the table before a card is played. Some need the catalog, which the caller provides. */
fun Voyage.use(slot:Int,target:Int,mind:Mind,now:Long):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && slot in tools.indices)
    val tool=tools[slot]
    val rest=tools.filterIndexed { i,_->i!=slot }
    fun mapCard(change:(Card)->Card)=f.copy(hand=f.hand.map { if(it.uid==target)change(it) else it })
    val card=f.hand.firstOrNull { it.uid==target }
    if(tool.target)requireNotNull(card){"Wähle zuerst eine Handkarte."}
    val r=rng(101)
    return when(tool) {
        Tool.CONVERTER->{
            val q=mind.byId.getValue(card!!.id)
            require((card.format==Format.CHOICE || card.format==Format.MULTI) && concise(q)){"Diese Karte lässt sich nicht umwandeln."}
            copy(tools=rest,fight=mapCard { it.copy(format=Format.TYPED) })
        }
        Tool.STAMP->{
            require(card!!.seal!=Seal.REMATCH && card.seal!=Seal.FOCUS){"Der Multiplikator dieser Karte ist schon verstärkt."}
            copy(tools=rest,fight=mapCard { it.copy(seal=Seal.FOCUS) })
        }
        Tool.CAPSULE->copy(tools=rest,fight=f.copy(turns=f.turns+1,turnsMax=f.turnsMax+1))
        Tool.CRIB->{
            require(card!!.format!=Format.RUSH && card.format!=Format.TRUTH){"Zu dieser Fragenart gibt es keinen Tipp."}
            require(!card.aided){"Zu dieser Karte hast du schon einen Tipp."}
            copy(tools=rest,fight=mapCard { it.copy(aided=true) })
        }
        Tool.LOOKUP->{
            require(card!!.format!=Format.RUSH){"Beim Fragenhagel gibt es nichts nachzuschlagen."}
            require(!card.peek){"Zu dieser Karte kennst du die Erklärung schon."}
            // The explanation counts as new material, but never takes away a seal that is worth more.
            copy(tools=rest,fight=mapCard { it.copy(seal=if(it.seal==Seal.NONE)Seal.NEW else it.seal,peek=true) })
        }
        Tool.COPIER->{
            val q=mind.byId.getValue(card!!.id)
            val taken=(f.hand+f.draw).map { it.id }.toSet()+f.played.map { it.id }
            val sibling=mind.bank.filter { it.family==q.family && it.id !in taken && it.dossier==null }.minByOrNull { mind.last[it.id]?.at ?: Long.MIN_VALUE }
                ?: error("Zu dieser Aufgabe gibt es keine weitere Formulierung.")
            val copy=Card(nextUid,sibling.id,formatOf(sibling,0.0,system),card.seal.takeIf { it!=Seal.REMATCH } ?: Seal.NONE,card.edition)
            copy(tools=rest,fight=f.copy(hand=f.hand+copy),nextUid=nextUid+1)
        }
        Tool.CASEFILE->{
            val groups=mind.bank.filter { it.dossier!=null || it.id.startsWith("E") }.filter { !it.id.startsWith("local-") }
                .groupBy { it.family }.filterValues { it.size>=3 }
            require(groups.isNotEmpty()){"Im Katalog fehlen Fallakten."}
            val family=groups.keys.sorted()[r.nextInt(groups.size)]
            val tasks=groups.getValue(family).sortedBy { it.id }.let { list->
                val start=r.nextInt(max(1,list.size-2))
                list.drop(start).take(3)
            }
            var uid=nextUid
            val hand=tasks.map { Card(uid++,it.id,formatOf(it,0.0,system),case=true) }
            copy(tools=rest,fight=f.copy(hand=hand,draw=f.draw+f.hand),nextUid=uid)
        }
        Tool.STARCHART->Format.entries[r.nextInt(Format.entries.size)].let { copy(tools=rest,stars=stars+(it to (stars[it] ?: 0)+1)) }
        Tool.SPARKS->copy(tools=rest,funds=funds+6)
    }.copy(nonce=nonce+1)
}
fun Voyage.discard(slot:Int)=copy(tools=tools.filterIndexed { i,_->i!=slot })

/** The task formats solved in this fight, in order: the colours of Pixel's rainbow. */
val Fight.rainbow get()=played.filter { it.correct }.map { it.format }.distinct()
/** Whether the next right answer is on Bit's beat. A mistake does not lose it. */
val Fight.onBeat get()=played.count { it.correct }%2==0
/** What Bit's beat or Pixel's rainbow makes of a card played now: the factor on the multiplier. */
fun Voyage.crewFactor(card:Card,f:Fight)=when(pilot) {
    Pilot.BIT->if(f.onBeat)BIT_BEAT else BIT_REST
    Pilot.PIXEL->if(card.format in f.rainbow)1.0 else f.rainbow.size+2.0
    else->1.0
}
/** The factor of a series. Pixel collects colours instead. */
fun Voyage.seriesFactor(series:Int)=if(pilot==Pilot.PIXEL)1.0 else streakFactor(series)
/** The Funken Otta really has on the answer: never more than there are. */
fun Voyage.stakeOn(f:Fight)=if(pilot==Pilot.OTTA)min(f.stake,funds).coerceAtLeast(0) else 0
/** Puts [stake] Funken on the next answer. It stays until it is changed or the fight ends. */
fun Voyage.bet(stake:Int):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && pilot==Pilot.OTTA)
    return copy(fight=f.copy(stake=stake.coerceIn(0,min(OTTA_STAKE,funds))))
}

/** Energy and focus of a card before certainty and modules, as printed on the card. */
fun Voyage.printed(card:Card,q:Exercise,lfStar:Int):Pair<Int,Int> {
    val star=stars[card.format] ?: 0
    var e=card.energy+star*card.format.starEnergy+15*(q.level-1)+5*lfStar+(if(card.edition==Edition.CHROME)50 else 0)
    var x=card.format.focus+star*card.format.starFocus+(if(card.edition==Edition.NEBULA)10 else 0)
    if(pilot==Pilot.NOVA)e+=NOVA_PAGE*pages
    if(card.aided)e/=2
    // The seals that are certain go on the card, so the printed points match a correct answer without a series.
    if(card.seal==Seal.NEW)x+=1
    if(card.seal==Seal.FOCUS)x*=2
    if(card.seal==Seal.REMATCH)x*=3
    if(card.case)x*=2
    return e to x
}
