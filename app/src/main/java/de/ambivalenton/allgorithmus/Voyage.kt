package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable
import kotlin.math.*
import kotlin.random.Random

/** Thrust = energy × focus. Knowledge provides the energy, decisions and modules provide the focus. */
@Serializable enum class Pilot(val title:String,val species:String,val power:String,val unlock:Unlock?=null) {
    LUNA("Luna","Raumkatze","Fängt pro Kampf den ersten Fehler ab: Deine Serie bleibt."),
    BIT("Bit","Taktroboter","+1 Tausch in jedem Kampf."),
    VEGA("Vega","Sternenrochen","+1 Handkarte."),
    NOVA("Nova","Eule mit Lesebrille","Freitext +2 Fokus und häufiger. Auswahlkarten geben nur halbe Energie.",
        Unlock("30 Aufgaben ohne Optionen richtig getippt",typed=30)),
    KERNEL("Kernel","Bärtierchen im Schutzanzug","Zwei Werkzeugplätze mehr und zwei Werkzeuge, aber kein Startmodul.",Unlock("System 3 erreicht",system=3)),
    PIXEL("Pixel","Chamäleon","Startet mit Formatwandler. Ein Formatwechsel gibt +1 Fokus.",Unlock("150 verschiedene Aufgaben gesehen",seen=150)),
    OTTA("Otta","Otter mit Münze","Zinsdeckel 10, startet aber ohne Funken.",Unlock("An 5 Tagen gelernt",days=5))
}
/** Every flight is endless: systems keep coming until the last hull is gone. Only the start differs. */
@Serializable enum class Tour(val title:String,val text:String) {
    ENDLESS("Endlosflug","Ohne Ende · jedes System schwerer"),
    DAILY("Tagesflug","Endlos mit festem Tages-Seed"),
    TRIAL("Probeflug","Feste Startbedingungen und Hinweise von Ada")
}
/** Every fourth system ends with the examination board instead of a rival. */
const val EXAM_EVERY=4
/** The format is the equivalent of a poker hand: harder retrieval earns more energy and focus. */
@Serializable enum class Format(val title:String,val energy:Int,val focus:Int,val star:String,val starEnergy:Int,val starFocus:Int,val glyph:Int) {
    CHOICE("Auswahl",30,1,"Altair",15,1,1),
    GAP("Lücke",40,2,"Deneb",20,1,27),
    MULTI("Mehrfachwahl",45,2,"Rigel",20,1,28),
    NUMBER("Rechnen",50,3,"Sirius",25,1,26),
    TYPED("Getippt",60,3,"Polaris",30,1,24),
    FREE("Freitext",80,4,"Beteigeuze",35,2,18);
    val typed get()=this!=CHOICE && this!=MULTI
}
@Serializable enum class Seal(val title:String,val hint:String) {
    NONE("",""),
    FOCUS("Lernfokus","Deine schwächste Fertigkeit · Fokus ×2"),
    DUE("Fällig","Kurz vor dem Vergessen · +2 Funken bei Erfolg"),
    REMATCH("Revanche","Hier lagst du falsch · Fokus ×3"),
    NEW("Neu","Erste Begegnung · ein Fehler kostet keine Serie")
}
@Serializable enum class Edition(val title:String,val effect:String) {
    NONE("",""), CHROME("Chrom","+50 Energie"), NEBULA("Nebel","+10 Fokus"), AURORA("Polarlicht","Fokus ×1,5"), ANTIMATTER("Antimaterie","+1 Modulplatz")
}
@Serializable enum class Stop(val title:String,val factor:Double,val reward:Int) {
    SMALL("Kleiner Planet",1.0,3), BIG("Großer Planet",1.5,4), SUN("Sonne",2.0,5)
}
@Serializable enum class Phase { MAP, FIGHT, RESULT, ROUTE, MOON, SHOP, OVER }
@Serializable enum class StepKind { BASE, CHAIN, SEAL, STREAK, MODULE, EDITION, PENALTY, SHIELD, MONEY, RESULT }

@Serializable data class Card(val uid:Int,val id:String,val format:Format,val seal:Seal=Seal.NONE,val edition:Edition=Edition.NONE,
                              val aided:Boolean=false,val peek:Boolean=false,val case:Boolean=false)
@Serializable data class Owned(val uid:Int,val key:String,val edition:Edition=Edition.NONE,val counter:Int=0,
                               val bonus:Map<Format,Int> = emptyMap(),val param:Int=0,val lease:Int=0,val idle:Int=0,val life:Int=-1,val paid:Int=0) {
    val def get()=moduleByKey.getValue(key)
}
@Serializable data class Played(val id:String,val field:Int,val format:Format,val correct:Boolean,val skipped:Boolean,val gain:Double,val seal:Seal)
@Serializable data class Step(val label:String,val energy:Double,val focus:Double,val kind:StepKind,val module:Int=-1)
@Serializable data class Ignition(val steps:List<Step>,val gain:Double,val before:Double,val after:Double,val correct:Boolean,
                                  val funds:Int,val card:Card,val skipped:Boolean,val points:Int,val penalty:Double=0.0,
                                  val base:Double=0.0,val shield:Boolean=false,val streak:Int=0) {
    val modules get()=steps.filter { it.kind==StepKind.MODULE }.map { it.label }.distinct()
}
@Serializable data class Fight(val stop:Stop,val target:Double,val turns:Int,val turnsMax:Int,val swaps:Int,val hand:List<Card>,val draw:List<Card>,
                               val rival:Int=-1,val rules:List<Rule> = emptyList(),val score:Double=0.0,val active:Int=-1,
                               val played:List<Played> = emptyList(),val shields:List<String> = emptyList(),val disabled:Set<Int> = emptySet(),
                               val last:Ignition?=null,val field:Int=0) {
    val activeCard get()=hand.firstOrNull { it.uid==active }
    val won get()=score>=target
}
@Serializable enum class OfferKind { MODULE, PACK, VOUCHER }
@Serializable data class Offer(val kind:OfferKind,val key:String,val price:Int,val edition:Edition=Edition.NONE,val sold:Boolean=false)
@Serializable data class Shop(val offers:List<Offer>,val rerolls:Int=0,val freeRerolls:Int=0,val freeModule:Boolean=false,
                              val discount:Int=0,val skonto:Boolean=false,val purchases:Int=0)
@Serializable data class PackOpen(val kind:PackKind,val choices:List<String>,val editions:List<Edition> = emptyList())
@Serializable data class Revenge(val id:String,val due:Int)
@Serializable data class Item(val label:String,val value:Int)
@Serializable data class Outcome(val won:Boolean,val stop:Stop,val items:List<Item>,val missing:Double,val hull:Boolean,val backup:Boolean,
                                 val retry:Boolean,val rival:Int,val turnsUsed:Int,val score:Double,val target:Double,
                                 val exam:Boolean=false,val repaired:Boolean=false)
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
/** Share of the fight score the auditor takes for a wrong answer. */
const val AUDIT_SHARE=.25

/**
 * Targets rise by about 2.1 per system early and 1.4 later, tuned with the balance simulation in
 * VoyageTest. After system 8 they grow polynomially (about system^2.3), as fast as builds with
 * growing modules and stars can grow. The flight gets harder through the questions instead: longer
 * answers, shorter clocks, higher levels. A strong learner with the right modules can go on forever.
 */
private val bases=doubleArrayOf(300.0,650.0,1300.0,2200.0,3400.0,5000.0,7000.0,9500.0)
fun baseTarget(system:Int)=if(system<=8)bases[system-1] else bases[7]*(system/8.0).pow(2.3)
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
private val front="Alo Cer Il Ul Ven Nox Tyr Ki Xy Ely Sol Iri Or Phae Ze Mi Sa Va Ny Ae Bela Trel Ca Ly".split(" ")
private val tail="ra n tis on us ix ea ia a um os is ae un er onia ara io yl".split(" ")
private val puns=("Skontopia Byteburg WLANtis Bilanzo PinguinIP Kassenova Buchhalley Sollara Habenius Nullheim Cashiopeia " +
    "LANdung Cachemir Kostmos Excelion RAMbula Bitissimo Portuna Cloudorado").split(" ")
private fun concise(q:Exercise)=q.right.all { q.options.getOrNull(it).orEmpty().length<=32 }

@Serializable data class Voyage(
    val id:String,val seed:Int,val pilot:Pilot,val mode:Tour,val comet:Int=0,
    val system:Int=1,val stop:Int=0,val phase:Phase=Phase.MAP,val funds:Int=4,val hulls:Int=2,val hullsMax:Int=2,
    val modules:List<Owned> = emptyList(),val tools:List<Tool> = emptyList(),val vouchers:Set<Voucher> = emptySet(),
    val stars:Map<Format,Int> = emptyMap(),val signals:List<Signal> = emptyList(),val fight:Fight?=null,val shop:Shop?=null,
    val pack:PackOpen?=null,val moon:Moon?=null,val outcome:Outcome?=null,val finale:Finale?=null,
    val revenge:List<Revenge> = emptyList(),val order:List<Int> = emptyList(),val locked:Set<String> = emptySet(),
    val nextUid:Int=1,val fights:Int=0,val chain:List<Int> = emptyList(),val lastFormat:Format?=null,val streak:Int=0,
    val lastEnergy:Double=0.0,val cards:Int=0,val score:Double=0.0,val stats:Stats=Stats(),
    val nonce:Int=0,val started:Long=0,val tutorial:Boolean=false,val discovered:Set<String> = emptySet()
) {
    val over get()=phase==Phase.OVER
    val kind get()=Stop.entries[stop]
    /** The examination board waits at the sun of every fourth system. */
    fun examAt(system:Int)=system%EXAM_EVERY==0
    /** Seconds per card: the clock starts in system 3 (comet 6: right away) and gets shorter every system. */
    fun clockFor(q:Exercise):Int {
        val start=if(comet>=6)1 else 3
        if(system<start)return 0
        val factor=(1.6-.08*(system-start)).coerceAtLeast(.6)
        return (q.seconds*factor).roundToInt().coerceAtLeast(12)
    }
    fun has(key:String)=modules.any { it.key==key }
    fun count(key:String)=modules.count { it.key==key }
    val slots get()=5+count("cloudabo")+modules.count { it.edition==Edition.ANTIMATTER }
    val freeSlots get()=(slots-modules.size).coerceAtLeast(0)
    val toolSlots get()=2+(if(pilot==Pilot.KERNEL)2 else 0)+(if(Voucher.TOOLBELT in vouchers)1 else 0)
    val interestCap get()=(if(Voucher.INTEREST2 in vouchers)20 else if(Voucher.INTEREST in vouchers || pilot==Pilot.OTTA)10 else 5)+
        modules.filter { it.key=="zinseszins" }.sumOf { it.counter }
    val revengeDelay get()=if(comet>=3)3 else if(Voucher.REMATCH in vouchers)1 else 2
    val ping get()=has("ping")
    fun handSize(rules:List<Rule>):Int {
        if(Rule.COMMISSION in rules)return 3
        val n=5+(if(pilot==Pilot.VEGA)1 else 0)+count("homeoffice")+(if(Voucher.HAND in vouchers)1 else 0)-count("kanban")
        return (if(Rule.LEGACY in rules)min(n,4) else n).coerceIn(2,8)
    }
    fun swapsFor(rules:List<Rule>)=if(Rule.PROJECT in rules || Rule.COMMISSION in rules)0 else
        (3+(if(pilot==Pilot.BIT)1 else 0)+count("loadbalancer")+(if(Voucher.SWAP in vouchers)1 else 0)-(if(comet>=4)1 else 0)).coerceAtLeast(0)
    fun turnsFor(rules:List<Rule>)=(if(Rule.COMMISSION in rules)3 else 4)+count("ueberstunden")+(if(Voucher.TURN in vouchers)1 else 0)+
        (if(Signal.DOUBLE_SHIFT in signals)1 else 0)
    fun rivalAt(system:Int,stop:Int=2)=when {
        stop!=2->-1
        examAt(system)->COMMISSION_ID
        else->order[(system-1).mod(order.size)]
    }
    /** From system 9 (comet 5: always) every rival brings a second rule. */
    fun rulesFor(rival:Int,system:Int=this.system):List<Rule> {
        val main=rivalOf(rival)?.rule ?: return emptyList()
        if((comet<5 && system<9) || main==Rule.COMMISSION)return listOf(main)
        val extra=listOf(Rule.AUDIT,Rule.FIREWALL,Rule.PRIVACY,Rule.LEGACY).filter { it!=main }
        return listOf(main,extra[(seed+rival*7).mod(extra.size)])
    }
    fun target(system:Int=this.system,stop:Int=this.stop):Double {
        val rules=rulesFor(rivalAt(system,stop),system)
        var t=baseTarget(system)*Stop.entries[stop].factor
        // The commission allows only three turns with three open cards.
        if(Rule.COMMISSION in rules)t*=.6
        if(comet>=1)t*=1.25
        if(Rule.CONTROLLER in rules)t*=1.5
        t*=1.2.pow(count("ueberstunden"))
        return nice(t)
    }
    fun fieldAt(system:Int,stop:Int):Int {
        val r=Random(seed*31L+system*977+stop*13)
        return if(system<=2)r.nextInt(1,7) else r.nextInt(1,13)
    }
    fun signalAt(system:Int,stop:Int)=Signal.entries[Random(seed*53L+system*331+stop*7).nextInt(Signal.entries.size)]
    fun name(system:Int,stop:Int=-1):String {
        val r=Random(seed*97537L+system*113+stop*17)
        if(stop==2)return rivalOf(rivalAt(system))?.name ?: "Sonne"
        return if(r.nextInt(4)==0)puns.random(r) else front.random(r)+tail.random(r)
    }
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
        if(s?.skonto==true && s.purchases==0)p-=3
        return p.coerceAtLeast(if(o.kind==OfferKind.MODULE && o.key=="leasing")0 else 1)
    }
    val rerollPrice get()=if((shop?.freeRerolls ?: 0)>0)0 else
        (5+(shop?.rerolls ?: 0)-2*count("mengenrabatt")-(if(Voucher.DICE in vouchers)2 else 0)).coerceAtLeast(0)
    fun owns(key:String)=modules.any { it.key==key }
    val activeRules get()=fight?.rules.orEmpty()
}

/** A new run. [locked] modules stay out of shops until the learner unlocks them. */
fun voyage(seed:Int,pilot:Pilot,mode:Tour,comet:Int,locked:Set<String>,now:Long,id:String=java.util.UUID.randomUUID().toString()):Voyage {
    val r=Random(seed*7L+1)
    val early=earlyRivals.shuffled(r)
    val later=rivals.indices.filter { it !in earlyRivals }.shuffled(r)
    val order=early.take(2)+(later+early.drop(2)).shuffled(r)
    val start=if(pilot==Pilot.KERNEL)emptyList() else listOf(Owned(1,starters.filter { it !in locked }.random(r),paid=4))
    val tools=when(pilot) {
        Pilot.KERNEL->Tool.entries.filter { it!=Tool.CASEFILE }.shuffled(r).take(2)
        Pilot.PIXEL->listOf(Tool.CONVERTER)
        else->emptyList()
    }
    val hulls=if(comet>=8)1 else 2
    return Voyage(id,seed,pilot,mode,comet.coerceIn(0,8),funds=if(pilot==Pilot.OTTA)0 else 4,hulls=hulls,hullsMax=hulls,
        modules=start.map { if(comet>=7)it.copy(life=8) else it },tools=tools,order=order,locked=locked,nextUid=2,started=now,
        tutorial=mode==Tour.TRIAL,discovered=start.map { it.key }.toSet())
}

/** Later systems turn more choice cards into typed answers: fewer options, more recall. */
private fun formatOf(q:Exercise,known:Double,system:Int=1)=when(q.kind) {
    Kind.SINGLE->if(!q.choice)Format.TYPED else if(known>=typedFrom(system) && concise(q))Format.TYPED else Format.CHOICE
    Kind.MULTI->if(q.choice)Format.MULTI else Format.TYPED
    Kind.TERM->Format.GAP
    Kind.NUMBER->Format.NUMBER
    Kind.TEXT->Format.FREE
}

/** The learning model fills the deck. Rivals and planets only shift which part of the course it draws from. */
fun Voyage.enter(mind:Mind,now:Long,goals:Goals=Goals()):Voyage {
    require(phase==Phase.MAP && pack==null)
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
    val field=fieldAt(system,stop)
    when {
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
            else take(general.filter { it.field==field },n*2/5)
            val before=deck.size
            take(eligible.filter { it.open },freeCount)
            // Open cases do not belong at the very front of the first hand.
            if(deck.size>before && before>=2) {
                val extra=deck.subList(before,deck.size).toList()
                repeat(extra.size){deck.removeAt(deck.lastIndex)}
                extra.forEachIndexed { i,q->deck.add(min(deck.size,2+i*3),q) }
            }
            take(general,n)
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
            trace==null && mind.last[q.id]==null->Seal.NEW
            trace!=null && now>=trace.due->Seal.DUE
            else->Seal.NONE
        }
        val format=if(Rule.CONTROLLER in rules && q.kind!=Kind.NUMBER)Format.TYPED else formatOf(q,if(trace==null)0.0 else p,system)
        val roll=r.nextDouble()
        val edition=if(kind==Stop.SMALL || roll>=.05)Edition.NONE else if(roll<.025)Edition.CHROME else if(roll<.043)Edition.NEBULA else Edition.AURORA
        if(seal!=Seal.NEW && p<lowestP){lowest=cards.size;lowestP=p}
        cards+=Card(uid++,q.id,format,seal,edition)
    }
    if(lowest>=0 && cards[lowest].seal!=Seal.REMATCH)cards[lowest]=cards[lowest].copy(seal=Seal.FOCUS)
    val size=handSize(rules)
    val shields=buildList { if(pilot==Pilot.LUNA)add("Luna"); repeat(count("firewall")){add("Firewall")} }
    val turns=turnsFor(rules)
    val fight=Fight(kind,target(),turns,turns,swapsFor(rules),cards.take(size),cards.drop(size),rival,rules,shields=shields,field=field)
    return copy(phase=Phase.FIGHT,fight=fight,nextUid=uid,revenge=revenge-due.toSet(),signals=signals-Signal.DOUBLE_SHIFT,nonce=nonce+1)
}

fun Voyage.play(uid:Int):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && f.turns>0)
    val i=f.hand.indexOfFirst { it.uid==uid }
    require(i>=0 && (Rule.PROJECT !in f.rules || i==0))
    return copy(fight=f.copy(active=uid))
}

fun Voyage.swap(uid:Int):Voyage {
    val f=fight!!
    require(phase==Phase.FIGHT && f.active<0 && f.swaps>0)
    val i=f.hand.indexOfFirst { it.uid==uid }
    require(i>=0)
    val hand=f.hand.toMutableList()
    hand.removeAt(i)
    val draw=f.draw.toMutableList()
    if(draw.isNotEmpty())hand.add(i,draw.removeAt(0))
    return copy(fight=f.copy(hand=hand,draw=draw,swaps=f.swaps-1))
}

fun Voyage.move(from:Int,to:Int):Voyage {
    require(fight?.active?.let { it<0 } ?: true)
    if(from !in modules.indices || to !in modules.indices || from==to)return this
    val list=modules.toMutableList()
    list.add(to,list.removeAt(from))
    return copy(modules=list)
}
fun Voyage.weigh(uid:Int,format:Format)=copy(modules=modules.map { if(it.uid==uid && it.key=="nutzwertanalyse")it.copy(param=format.ordinal) else it })

private data class Effect(val e:Double=0.0,val f:Double=0.0,val x:Double=1.0,val funds:Int=0) {
    val empty get()=e==0.0 && f==0.0 && x==1.0 && funds==0
    fun twice()=Effect(e*2,f*2,x*x,funds*2)
    fun scaled(s:Double)=Effect(e*s,f*s,1+(x-1)*s,funds)
}
private val NONE=Effect()
private class Ctx(val v:Voyage,val f:Fight,val card:Card,val q:Exercise,val forecast:Double,val streak:Int,val rnd:Random) {
    val fmt get()=card.format
    val turnIndex get()=f.turnsMax-f.turns
    val last get()=f.turns==1
    val firstOfField get()=f.played.none { it.field==q.field }
}
private fun effect(m:Owned,c:Ctx):Effect {
    val v=c.v
    return when(m.key) {
        "paragrafenreiter"->if(c.fmt==Format.FREE)Effect(e=40.0) else NONE
        "taschenrechner"->if(c.fmt==Format.NUMBER)Effect(e=35.0) else NONE
        "glossar"->if(c.fmt==Format.GAP)Effect(e=30.0) else NONE
        "zehnfinger"->if(c.fmt==Format.TYPED)Effect(e=40.0) else NONE
        "checkliste"->if(c.fmt==Format.MULTI)Effect(e=35.0) else NONE
        "lastenheft"->Effect(e=if(v.has("pflichtenheft"))60.0 else 20.0)
        "deckungsbeitrag"->Effect(e=5.0*max(0,v.funds-10))
        "cache"->Effect(e=v.lastEnergy)
        "ergonomie"->Effect(e=15.0*(c.f.turns-1))
        "handbuch"->if(c.q.level>=3)Effect(e=50.0) else NONE
        "volumenlizenz"->Effect(e=10.0*v.modules.size)
        "kaufvertrag","werkvertrag","dienstvertrag"->if(c.fmt!=Format.FREE)NONE else {
            val set=contracts.all { v.has(it) } && v.modules.first { it.key in contracts }.uid==m.uid
            Effect(e=20.0,x=if(set)3.0 else 1.0)
        }
        "primaerschluessel"->if(c.firstOfField)Effect(f=3.0) else NONE
        "changemanagement"->if(v.lastFormat!=null && v.lastFormat!=c.fmt)Effect(f=2.0) else NONE
        "pflichtenheft"->Effect(f=if(v.has("lastenheft"))5.0 else 2.0)
        "nutzwertanalyse"->Effect(f=if(c.fmt.ordinal==m.param)4.0 else -1.0)
        "kanban"->Effect(f=4.0)
        "fehlerkultur"->if(c.card.seal==Seal.REMATCH)Effect(f=6.0) else NONE
        "ticketsystem"->if(c.card.seal==Seal.DUE)Effect(f=3.0) else NONE
        "dailyscrum"->Effect(f=c.turnIndex.toDouble())
        "sla"->if(c.streak>=3)Effect(f=3.0) else NONE
        "vieraugen"->if(c.fmt==Format.MULTI)Effect(f=4.0) else NONE
        "stichprobe"->Effect(f=c.rnd.nextInt(0,7).toDouble())
        "kritischerpfad"->if(c.last)Effect(x=3.0) else NONE
        "breakeven"->if(c.f.score>=c.f.target/2)Effect(x=2.0) else NONE
        "zweifaktor"->if(c.streak>=2 && c.streak%2==0)Effect(x=2.0) else NONE
        "datensparsamkeit"->Effect(x=1.0+v.freeSlots)
        "netzwerkeffekt"->Effect(x=1.25.pow(max(0,v.modules.size-4)))
        "bigdata"->Effect(x=1+.1*(v.cards/10))
        "blockchain"->Effect(x=1+.1*max(0,c.streak-1))
        "kiassistent"->if(c.forecast in 0.0..0.6)Effect(x=3.0) else NONE
        "crowdfunding"->Effect(funds=1)
        "mahnwesen"->if(c.card.seal==Seal.REMATCH)Effect(funds=3) else NONE
        "kaizen"->Effect(e=(m.bonus[c.fmt] ?: 0).toDouble())
        "velocity","retrospektive","ausbilderin"->Effect(f=m.counter.toDouble())
        "lessonslearned","wissensdatenbank"->Effect(e=m.counter.toDouble())
        "pruefungsfieber"->Effect(x=max(1.0,v.system*.5))
        "adakern"->Effect(f=3.0*v.modules.size)
        "pruefungsamt"->if(c.fmt.typed)Effect(x=3.0) else NONE
        else->NONE
    }
}
private fun Voyage.isActive(m:Owned,f:Fight)=m.uid !in f.disabled && m.idle==0 &&
    !(Rule.PRIVACY in f.rules && m.def.family==Family.ECONOMY)
/** RAID 1 copies its right neighbour, the twin copies the rightmost module. Copies of copies resolve with a depth limit. */
private fun Voyage.resolveEffect(i:Int,c:Ctx,depth:Int=0):Effect {
    val m=modules[i]
    if(depth>6 || !isActive(m,c.f))return NONE
    return when(m.key) {
        "raid1"->if(i+1<modules.size)resolveEffect(i+1,c,depth+1) else NONE
        "digitalerzwilling"->modules.indices.lastOrNull { it!=i }?.let { resolveEffect(it,c,depth+1) } ?: NONE
        else->effect(m,c)
    }
}

/** Builds energy and focus step by step. Order: card, chain, seals, series, modules from left to right, card edition. */
internal fun Voyage.ignite(f:Fight,card:Card,q:Exercise,points:Int,skipped:Boolean,forecast:Double,lfStar:Int):Ignition {
    val steps=ArrayList<Step>()
    val fmt=card.format
    var e=fmt.energy.toDouble()
    var x=fmt.focus.toDouble()
    fun step(label:String,kind:StepKind,module:Int=-1){steps+=Step(label,e,x,kind,module)}
    step(fmt.title,StepKind.BASE)
    val star=stars[fmt] ?: 0
    if(star>0){e+=star*fmt.starEnergy;x+=star*fmt.starFocus;step("${fmt.star} · Stufe $star",StepKind.BASE)}
    if(q.level>1){e+=15.0*(q.level-1);step("Niveau ${q.level}",StepKind.BASE)}
    if(lfStar>0){e+=5.0*lfStar;step("LF ${q.field} · "+"★".repeat(lfStar),StepKind.BASE)}
    if(card.edition==Edition.CHROME){e+=50;step("Chrom",StepKind.EDITION)}
    if(card.edition==Edition.NEBULA){x+=10;step("Nebel",StepKind.EDITION)}
    if(pilot==Pilot.NOVA && fmt==Format.FREE){x+=2;step("Nova · Freitext",StepKind.BASE)}
    if(pilot==Pilot.NOVA && fmt==Format.CHOICE){e/=2;step("Nova · halbe Energie",StepKind.BASE)}
    if(pilot==Pilot.PIXEL && lastFormat!=null && lastFormat!=fmt){x+=1;step("Pixel · Formatwechsel",StepKind.BASE)}
    if(card.aided){e/=2;step("Tipp · Energie halbiert",StepKind.BASE)}
    val base=e
    val correct=if(fmt==Format.FREE)points>=50 else points>=100
    val before=f.score
    if(skipped) {
        steps+=Step("Weiß ich nicht · Serie bleibt",0.0,0.0,StepKind.RESULT)
        return Ignition(steps,0.0,before,before,false,0,card,true,points,base=base,streak=streak)
    }
    if(!correct) {
        // A new card or a shield keeps the series. The auditor takes a share of the fight score for a mistake.
        val fresh=card.seal==Seal.NEW
        val audit=Rule.AUDIT in f.rules && before>0
        val shield=!fresh && f.shields.isNotEmpty() && (streak>0 || audit)
        if(fresh)steps+=Step("Neu · Serie bleibt",0.0,0.0,StepKind.SHIELD)
        if(shield)steps+=Step(f.shields.first()+" fängt den Fehler ab · Serie bleibt",0.0,0.0,StepKind.SHIELD)
        val penalty=if(audit && !fresh && !shield)floor(before*AUDIT_SHARE) else 0.0
        if(penalty>0)steps+=Step("Auditorin · −25 % Schub",-penalty,0.0,StepKind.PENALTY)
        steps+=Step("Keine Energie",0.0,0.0,StepKind.RESULT)
        val kept=if(fresh || shield)streak else 0
        return Ignition(steps,0.0,before,before-penalty,false,0,card,false,points,penalty,base,shield,kept)
    }
    val fields=(chain+q.field).takeLast(3)
    val mixed=Rule.LEGACY !in f.rules && (if(has("matrixorganisation"))fields.takeLast(2).let { it.size==2 && it[0]!=it[1] }
        else fields.size==3 && fields.distinct().size==3)
    if(mixed){x+=3;step("Mischung · verschiedene Lernfelder",StepKind.CHAIN)}
    if(fmt==Format.FREE && points<100){e*=points/100.0;step("Teilweise gelöst · $points %",StepKind.BASE)}
    when(card.seal) {
        Seal.FOCUS->{x*=2;step("Lernfokus ×2",StepKind.SEAL)}
        Seal.REMATCH->{x*=3;step("Revanche ×3",StepKind.SEAL)}
        else->{}
    }
    if(card.case){x*=2;step("Fallakte ×2",StepKind.SEAL)}
    val series=streak+1
    if(series>=2){x*=streakFactor(series);step("Serie $series · ×"+factorText(streakFactor(series)),StepKind.STREAK)}
    var funds=if(card.seal==Seal.DUE)2 else 0
    if(funds>0)steps+=Step("Fällig gelöst · +2 Funken",e,x,StepKind.MONEY)
    val ctx=Ctx(this,f,card,q,forecast,series,rng(97))
    val raw=modules.indices.map { resolveEffect(it,ctx) }
    val pareto=modules.indices.any { modules[it].key=="pareto" && isActive(modules[it],f) }
    val strongest=if(!pareto)-1 else raw.indices.filter { !raw[it].empty }.maxByOrNull { i->
        val r=raw[i]
        (e+r.e)*(x+r.f)*r.x/(e*x)
    } ?: -1
    for((i,m) in modules.withIndex()) {
        if(!isActive(m,f))continue
        var effect=raw[i]
        val neighbours=listOf(i-1,i+1).filter { it in modules.indices }
        if(neighbours.any { modules[it].key=="raid0" && isActive(modules[it],f) })effect=effect.twice()
        if(pareto && m.key!="pareto")effect=if(i==strongest)effect.twice() else effect.scaled(.8)
        if(!effect.empty) {
            e+=effect.e;x+=effect.f;x*=effect.x;funds+=effect.funds
            step(m.def.name,if(effect.funds>0 && effect.e==0.0 && effect.f==0.0 && effect.x==1.0)StepKind.MONEY else StepKind.MODULE,m.uid)
        }
        when(m.edition) {
            Edition.CHROME->{e+=50;step(m.def.name+" · Chrom",StepKind.EDITION,m.uid)}
            Edition.NEBULA->{x+=10;step(m.def.name+" · Nebel",StepKind.EDITION,m.uid)}
            Edition.AURORA->{x*=1.5;step(m.def.name+" · Polarlicht",StepKind.EDITION,m.uid)}
            else->{}
        }
    }
    if(card.edition==Edition.AURORA){x*=1.5;step("Polarlicht ×1,5",StepKind.EDITION)}
    x=max(1.0,x)
    e=max(0.0,e)
    val gain=floor(e*x)
    steps+=Step("Schub",e,x,StepKind.RESULT)
    return Ignition(steps,gain,before,before+gain,true,funds,card,false,points,base=base,streak=series)
}
/** 1.5 as "1,5", 2.0 as "2". */
fun factorText(x:Double)=if(x==floor(x))x.toInt().toString() else "%.1f".format(java.util.Locale.GERMANY,x)

/** Resolves the active card. [points] is 0 to 100; [skipped] means "Weiß ich nicht": the turn is used, the series stays. */
fun Voyage.resolve(q:Exercise,points:Int,skipped:Boolean=false,forecast:Double=-1.0,lfStar:Int=0):Voyage {
    val f=fight!!
    val card=f.activeCard ?: error("Keine Karte gespielt")
    require(phase==Phase.FIGHT && card.id==q.id)
    val ig=ignite(f,card,q,points,skipped,forecast,lfStar)
    val hand=f.hand.toMutableList()
    val index=hand.indexOfFirst { it.uid==card.uid }
    hand.removeAt(index)
    val draw=f.draw.toMutableList()
    if(draw.isNotEmpty())hand.add(index.coerceAtMost(hand.size),draw.removeAt(0))
    val ok=ig.correct
    val shields=if(ig.shield)f.shields.drop(1) else f.shields
    var disabled=f.disabled
    if(!ok && !skipped)for((i,m) in modules.withIndex())if(m.key=="raid0" && isActive(m,f))
        disabled=disabled+listOf(i-1,i+1).filter { it in modules.indices }.map { modules[it].uid }
    val played=Played(q.id,q.field,card.format,ok,skipped,ig.gain,card.seal)
    val next=f.copy(hand=hand,draw=draw,turns=f.turns-1,score=ig.after,active=-1,played=f.played+played,last=ig,
        shields=shields,disabled=disabled)
    val note=ig.modules.take(3).joinToString(" + ")
    val kept=skipped || ok || ig.shield || card.seal==Seal.NEW
    var s=stats.copy(right=stats.right+(if(ok)1 else 0),miss=stats.miss+(if(!ok && !skipped)1 else 0),
        unknown=stats.unknown+(if(skipped)1 else 0),caught=stats.caught+(if(ig.shield)1 else 0),typed=stats.typed+(if(ok && card.format.typed)1 else 0),
        due=stats.due+(if(ok && card.seal==Seal.DUE)1 else 0),fresh=stats.fresh+(if(card.seal==Seal.NEW)1 else 0),
        rematch=stats.rematch+(if(ok && card.seal==Seal.REMATCH)1 else 0),
        wrong=if(!ok)(stats.wrong+q.id).distinct().takeLast(40) else stats.wrong,
        solid=if(ok && (card.seal==Seal.DUE || card.seal==Seal.REMATCH))(stats.solid+q.id).distinct().takeLast(40) else stats.solid)
    if(ig.streak>s.bestStreak)s=s.copy(bestStreak=ig.streak)
    if(ig.gain>s.bestGain)s=s.copy(bestGain=ig.gain,bestNote=if(note.isBlank())card.format.title else note)
    val grown=modules.map { m->
        if(!ok)return@map m
        when(m.key) {
            "kaizen"->m.copy(bonus=m.bonus+(card.format to (m.bonus[card.format] ?: 0)+2))
            "lessonslearned"->if(card.seal==Seal.REMATCH)m.copy(counter=m.counter+3) else m
            "wissensdatenbank"->if(card.seal==Seal.NEW)m.copy(counter=m.counter+4) else m
            "ausbilderin"->if(card.seal==Seal.FOCUS)m.copy(counter=m.counter+1) else m
            else->m
        }
    }
    val returns=if(ok)revenge else revenge.filter { it.id!=q.id }+Revenge(q.id,fights+revengeDelay)
    var v=copy(fight=next,funds=funds+ig.funds,modules=grown,stats=s,revenge=returns,
        chain=if(ok)(chain+q.field).takeLast(3) else if(kept)chain else emptyList(),
        lastFormat=if(skipped)lastFormat else card.format,streak=ig.streak,
        lastEnergy=if(ok)ig.base else lastEnergy,
        cards=cards+1,score=score+ig.gain)
    if(next.won)v=v.finish(true)
    else if(next.turns<=0 || next.hand.isEmpty())v=v.finish(false)
    return v
}

private fun Voyage.finish(won:Boolean):Voyage {
    val f=fight!!
    val items=ArrayList<Item>()
    if(won) {
        val base=if(comet>=2 && f.stop==Stop.SMALL)0 else f.stop.reward
        items+=Item("Sieg · "+if(f.rival>=0)rivalOf(f.rival)!!.name else f.stop.title,base)
        if(f.rival==COMMISSION_ID)items+=Item("Prüfung bestanden",5)
        if(f.turns>0)items+=Item("Übrige Züge",f.turns)
        val interest=min(funds/5,interestCap)
        if(interest>0)items+=Item("Zinsen",interest)
        val daily=2*count("tagesgeld")
        if(daily>0)items+=Item("Tagesgeld",daily)
    }
    val cloud=count("cloudabo")
    if(cloud>0)items+=Item("Cloud-Abo",-cloud)
    var leased=modules
    var money=funds+items.sumOf { it.value }
    leased=leased.mapNotNull { m->
        if(m.lease<=0)return@mapNotNull m
        if(money>=2){money-=2;items+=Item("Leasingrate · "+m.def.name,-2);m.copy(lease=m.lease-1)}
        else {items+=Item("Zurückgegeben · "+m.def.name,0);null}
    }
    money=money.coerceAtLeast(0)
    val fullInterest=won && min(funds/5,interestCap)==interestCap
    val clean=f.played.none { !it.correct && !it.skipped }
    val r=rng(41)
    var starsNow=stars
    leased=leased.mapNotNull { m->
        var x=m
        if(x.idle>0)x=x.copy(idle=x.idle-1)
        if(x.life>0)x=x.copy(life=x.life-1)
        if(x.life==0)return@mapNotNull null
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
        val b=leased.indexOfFirst { it.key=="backup" }
        if(b>=0){leased=leased.filterIndexed { i,_->i!=b };backup=true}
        else {hulls--;lost=true}
    }
    val exam=f.rival==COMMISSION_ID
    val repaired=won && exam && hulls<hullsMax
    if(repaired)hulls++
    val retry=!won && exam && hulls>0
    val outcome=Outcome(won,f.stop,items,max(0.0,f.target-f.score),lost,backup,retry,f.rival,f.turnsMax-f.turns,f.score,f.target,exam,repaired)
    return copy(phase=Phase.RESULT,funds=money,modules=leased,stars=starsNow,hulls=hulls,outcome=outcome,fights=fights+1,
        stats=stats.copy(won=stats.won+(if(won)1 else 0),lost=stats.lost+(if(won)0 else 1),exams=stats.exams+(if(won && exam)1 else 0)),
        nonce=nonce+1)
}

fun Voyage.proceed():Voyage {
    require(phase==Phase.RESULT)
    val o=outcome!!
    if(hulls<=0)return copy(phase=Phase.OVER,finale=Finale(false,system,stop),fight=null)
    return copy(phase=Phase.ROUTE,fight=null,moon=moonFor())
}

fun Voyage.chooseRoute(viaMoon:Boolean):Voyage {
    require(phase==Phase.ROUTE)
    if(!viaMoon)return openShop(1)
    return when(moon!!) {
        Moon.ECHO->copy(revenge=revenge.sortedBy { it.due }.mapIndexed { i,it->if(i<2)it.copy(due=fights) else it }).openShop(0)
        else->copy(phase=Phase.MOON)
    }
}
fun Voyage.moonDone(success:Boolean):Voyage {
    require(phase==Phase.MOON)
    val r=rng(61)
    var v=this
    if(success)v=when(moon!!) {
        Moon.STATION->if(hulls<hullsMax)copy(hulls=hulls+1) else copy(funds=funds+4)
        Moon.FOUND->copy(funds=funds+6)
        Moon.RUSH->copy(funds=funds+8)
        Moon.LAB->Format.entries[r.nextInt(Format.entries.size)].let { copy(stars=stars+(it to (stars[it] ?: 0)+1)) }
        Moon.WORKSHOP->{
            val plain=modules.indices.filter { modules[it].edition==Edition.NONE }
            if(plain.isEmpty())copy(funds=funds+5) else {
                val i=plain[r.nextInt(plain.size)]
                val ed=listOf(Edition.CHROME,Edition.NEBULA,Edition.AURORA)[r.nextInt(3)]
                copy(modules=modules.mapIndexed { k,m->if(k==i)m.copy(edition=ed) else m })
            }
        }
        Moon.ECHO->this
    }
    return v.openShop(0)
}
/** The cipher of the lab moon: set the byte that equals the shown number. */
fun Voyage.cipher()=Random(seed xor system*31337 xor stop*109 xor fights*77).nextInt(5,255)

private fun Voyage.rollModules(r:Random,count:Int,exclude:Set<String>,legendary:Boolean=false):List<String> {
    val pool=catalog.filter { it.key !in locked && it.key !in exclude && !owns(it.key) &&
        (legendary || it.rarity!=Rarity.LEGENDARY) && (system>1 || it.rarity!=Rarity.EPIC) }
    val chosen=ArrayList<String>()
    repeat(count) {
        val open=pool.filter { it.key !in chosen }
        if(open.isEmpty())return chosen
        // Epic modules become more frequent in later systems, when builds need their multipliers.
        val weights=open.map { d->when(d.rarity){Rarity.LEGENDARY->if(legendary)3.0 else 0.0;Rarity.EPIC->if(legendary)12.0 else 3.0+system.coerceAtMost(8);else->d.rarity.weight.toDouble()} }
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
    val offers=moduleOffers(r)+packs+voucher
    val skonto=has("skonto") && outcome?.stop==Stop.SUN && outcome.won
    val shop=Shop(offers,0,if(Signal.RADIO in signals)1 else 0,Signal.FREE_MODULE in signals,discount,skonto)
    return copy(phase=Phase.SHOP,shop=shop,signals=signals-Signal.FREE_MODULE-Signal.RADIO,moon=null,nonce=nonce+1,
        discovered=discovered+offers.filter { it.kind==OfferKind.MODULE }.map { it.key })
}
private fun Voyage.packFor(kind:PackKind,r:Random):PackOpen=when(kind) {
    PackKind.STARS->PackOpen(kind,Format.entries.shuffled(r).take(3).map { it.name })
    PackKind.TOOLS->PackOpen(kind,Tool.entries.shuffled(r).take(3).map { it.name })
    PackKind.MODULES->rollModules(r,3,emptySet(),legendary=true).let { keys->PackOpen(kind,keys,keys.map { editionRoll(r,true) }) }
}
fun Voyage.buy(index:Int,build:Boolean=false):Voyage {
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
        OfferKind.MODULE->{
            require(modules.size<slots){"Alle Modulplätze sind belegt."}
            var key=o.key
            var lease=0
            if(key=="leasing") {
                key=catalog.filter { it.rarity==Rarity.RARE && it.key!="leasing" && it.key !in locked && !owns(it.key) }.map { it.key }
                    .ifEmpty { listOf("tagesgeld") }.random(r)
                lease=6
            }
            val aurora=Signal.AURORA in signals
            val owned=Owned(nextUid,key,if(aurora)Edition.AURORA else o.edition,lease=lease,idle=if(build)2 else 0,
                life=if(comet>=7)8 else -1,paid=if(lease>0)0 else cost,param=0)
            copy(funds=funds-cost,shop=sold,modules=modules+owned,nextUid=nextUid+1,signals=signals-Signal.AURORA,discovered=discovered+key)
        }
        OfferKind.PACK->copy(funds=funds-cost,shop=sold,pack=packFor(PackKind.valueOf(o.key),r),nonce=nonce+1)
        OfferKind.VOUCHER->copy(funds=funds-cost,shop=sold,vouchers=vouchers+Voucher.valueOf(o.key))
    }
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
            require(modules.size<slots){"Alle Modulplätze sind belegt."}
            val ed=p.editions.getOrElse(choice){Edition.NONE}
            copy(modules=modules+Owned(nextUid,key,ed,life=if(comet>=7)8 else -1,paid=moduleByKey.getValue(key).price),
                nextUid=nextUid+1,pack=null,discovered=discovered+key)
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
        freeRerolls=max(0,s.freeRerolls-1),freeModule=false),nonce=nonce+1,discovered=discovered+fresh.map { it.key })
}
fun Voyage.sellValue(m:Owned)=if(m.lease>0)0 else max(1,m.paid/2)
fun Voyage.sell(uid:Int):Voyage {
    require(phase!=Phase.FIGHT || fight?.active==-1)
    val m=modules.first { it.uid==uid }
    return copy(funds=funds+sellValue(m),modules=modules-m)
}
fun Voyage.leave():Voyage {
    require(phase==Phase.SHOP && pack==null)
    val retry=outcome?.retry==true
    val (sys,st)=when {
        retry->system to 2
        stop==2->system+1 to 0
        else->system to stop+1
    }
    return copy(phase=Phase.MAP,shop=null,outcome=null,system=sys,stop=st)
}
/** Planets may be skipped for a signal. The skipped tasks remain in the learning plan. */
fun Voyage.skip():Voyage {
    require(phase==Phase.MAP && stop<2 && pack==null)
    val signal=signalAt(system,stop)
    val r=rng(91)
    var v=copy(stop=stop+1,stats=stats.copy(skipped=stats.skipped+1),nonce=nonce+1)
    v=when(signal) {
        Signal.STARDUST->v.copy(pack=packFor(PackKind.STARS,r))
        Signal.TOOLBOX->v.copy(pack=packFor(PackKind.TOOLS,r))
        Signal.INVEST->v.copy(funds=funds+min(funds,10))
        else->v.copy(signals=v.signals+signal)
    }
    return v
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
        Tool.STAMP->copy(tools=rest,fight=mapCard { it.copy(seal=if(it.seal==Seal.REMATCH)Seal.REMATCH else Seal.FOCUS) })
        Tool.CAPSULE->copy(tools=rest,fight=f.copy(turns=f.turns+1,turnsMax=f.turnsMax+1))
        Tool.CRIB->copy(tools=rest,fight=mapCard { it.copy(aided=true) })
        Tool.LOOKUP->copy(tools=rest,fight=mapCard { it.copy(seal=Seal.NEW,peek=true) })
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

/** Energy and focus of a card before certainty and modules, as printed on the card. */
fun Voyage.printed(card:Card,q:Exercise,lfStar:Int):Pair<Int,Int> {
    val star=stars[card.format] ?: 0
    var e=card.format.energy+star*card.format.starEnergy+15*(q.level-1)+5*lfStar+(if(card.edition==Edition.CHROME)50 else 0)
    var x=card.format.focus+star*card.format.starFocus+(if(card.edition==Edition.NEBULA)10 else 0)
    if(pilot==Pilot.NOVA && card.format==Format.FREE)x+=2
    if(pilot==Pilot.NOVA && card.format==Format.CHOICE)e/=2
    if(card.aided)e/=2
    if(card.seal==Seal.FOCUS)x*=2
    if(card.seal==Seal.REMATCH)x*=3
    if(card.case)x*=2
    return e to x
}
