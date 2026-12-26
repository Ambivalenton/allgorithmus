package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable
import kotlin.math.*
import kotlin.random.Random

/*
 * The card trainer behind the glossary. It owns no memory of its own: a card reads and writes the same traces as the
 * quiz and the journeys (Memory.kt). What it adds are three things: which terms go into a stack, how large the stack is,
 * and how far the learner's own verdict can be trusted. Reasons and sources are in docs/lernen.md.
 */

/** Origin of an answer the learner judged alone, on a card. */
const val ANKI="anki"
/** The same with the meaning on the front: the term itself had to be named. */
const val NAMING="anki-nennen"
val Attempt.card get()=origin==ANKI || naming
val Attempt.naming get()=origin==NAMING

/**
 * How far "weiß ich" can be trusted. Whoever swipes a term as known is checked by the next real question about it: the
 * hits are compared with what the model expected. One hit too few now and then says nothing, so [CALM] imagined
 * confirmed cards hold the factor near 1 at first. It never rises above 1: a card is no better proof than a question.
 */
class Trust(val hits:Double=0.0,val expected:Double=0.0,val n:Int=0) {
    val factor get()=((CALM+hits)/(CALM+expected)).coerceIn(LOW,1.0)
    /** Position between "mühsam" (0) and "gewusst" (1) that a card counts for. */
    val weight get()=(factor-LOW)/(1-LOW)
    fun after(correct:Boolean,chance:Double)=Trust(hits+(if(correct)1 else 0),expected+chance,n+1)
    companion object { const val CALM=6.0;const val LOW=.6 }
}

/** One finished or broken off stack. [known] counts the cards known at the first go, [seen] the different cards. */
@Serializable data class DeckLog(val at:Long,val size:Int,val seen:Int,val known:Int,val ms:Long,val done:Boolean,val subjects:List<String> = emptyList())
/** The number of stacks the log keeps. */
const val DECK_LOG=200
fun Meta.filed(d:DeckLog)=copy(decks=(decks+d).takeLast(DECK_LOG),deckCount=deckCount+if(d.done)1 else 0)

/**
 * What the size of a stack depends on: [right] of the last [answers] answers, [active] days with practice out of the
 * last fourteen, [done] of the last [stacks] stacks played to the end, seconds per card, the [last] size, and how many of
 * the last [spaced] terms met again were [kept].
 */
data class DeckInput(val right:Int=0,val answers:Int=0,val active:Int=0,val done:Int=0,val stacks:Int=0,val seconds:Double=SECONDS,val last:Int=0,
                     val kept:Int=0,val spaced:Int=0) {
    companion object { const val SECONDS=9.0 }
}
/** The size of the next stack with everything it was worked out from. */
data class DeckSize(val size:Int,val rate:Double,val skill:Double,val diligence:Double,val stamina:Double,val raw:Double,
    /** Most cards that fit into [DECK_MINUTES] at the learner's pace. */
    val time:Int,
    /** Most cards after the last stack, because a stack only grows step by step. 0 without a last stack. */
    val step:Int,
    /** New terms a day, and their largest share of one stack. */
    val fresh:Int,val share:Double,
    /** Share of the terms met again that were still there. */
    val keep:Double)
const val DECK_BASE=20
const val DECK_MIN=8
const val DECK_MAX=40
const val DECK_STEP=4
const val DECK_MINUTES=10
/** Terms met again are kept this often when old and new are in balance. */
private const val KEEP=.75
fun deckSize(i:DeckInput):DeckSize {
    val rate=(i.right+8.0)/(i.answers+10)
    val skill=(1+1.5*(rate-.8)).coerceIn(.55,1.3)
    val diligence=.75+.75*min(i.active,10)/10
    val stamina=.6+.4*(i.done+2)/(i.stacks+2)
    val keep=(i.kept+15*KEEP)/(i.spaced+15)
    val raw=DECK_BASE*skill*diligence*stamina
    val time=(DECK_MINUTES*60/i.seconds.coerceAtLeast(1.0)).toInt()
    val step=if(i.last>0)i.last+DECK_STEP else 0
    val size=min(raw.roundToInt(),min(time,if(step>0)step else DECK_MAX)).coerceIn(DECK_MIN,DECK_MAX)
    return DeckSize(size,rate,skill,diligence,stamina,raw,time,step,(DECK_BASE*skill*diligence).roundToInt(),(.4+6*(keep-KEEP)).coerceIn(.1,.8),keep)
}
/** What the size of the next stack depends on right now. [days] are the days with practice as epoch days. */
fun Mind.deckInput(meta:Meta,days:Set<Long>,today:Long):DeckInput {
    val answers=history.asReversed().asSequence().filter { !it.retry && !it.aided && byId[it.id]?.open==false }.take(60).toList()
    val recent=meta.decks.takeLast(8)
    val again=history.asReversed().asSequence().filter { !it.retry && !it.aided && it.fsrs>=0 && byId[it.id]?.open==false }.take(60).toList()
    return DeckInput(answers.count { it.points>=100 },answers.size,days.count { it in today-13..today },
        recent.count { it.done },recent.size,cardPace ?: DeckInput.SECONDS,meta.decks.lastOrNull()?.size ?: 0,
        again.count { it.points>=100 },again.size)
}
/** The usual seconds for one card, once there are ten to go by. */
val Mind.cardPace:Double? get()=history.asReversed().asSequence().filter { it.card && it.ms in 1..CARD_LONGEST }.take(50).map { it.ms/1000.0 }.toList()
    .takeIf { it.size>=10 }?.sorted()?.let { it[it.size/2] }
/** A longer look means the phone was put down, not that the learner was thinking. */
const val CARD_LONGEST=60_000L

/**
 * The memory grade of a card, 1 to 3. A term swiped as known without turning the card was never checked, and one that took
 * far longer than usual was hard work: both count as "mühsam". Nothing on a card counts as "leicht".
 */
fun cardGrade(known:Boolean,turned:Boolean,ms:Long,pace:Double?)=when {
    !known->1
    !turned->2
    pace!=null && ms<=CARD_LONGEST && ms>pace*2500->2
    else->3
}

/** Why a term is in the stack. */
enum class Pull(val title:String) { SLIP("Fehler von zuletzt"), MIXUP("Verwechslung"), DUE("Wiederholung"), WEAK("Auffrischung"), FRESH("Neu") }
/** One card. With [reverse] the meaning is on the front and the term has to come from memory. */
data class Drawn(val q:Exercise,val pull:Pull,val reverse:Boolean,val need:Double)

/** Every term has one card. It hangs on the plain definition task, so it shares the memory of all questions about the term. */
val Exercise.isCard get()=kind==Kind.SINGLE && "-G" in id

/**
 * How much more often than usual this learner slips in each module, over everything answered lately: 1 is the own average,
 * 2 twice as many mistakes. Modules with few answers stay close to 1.
 */
fun Mind.trouble():Map<String,Double> {
    val log=history.asReversed().asSequence().filter { !it.retry }.take(600).mapNotNull { a->byId[a.id]?.takeIf { !it.open }?.let { it.home to (a.outcome<1.0) } }.toList()
    val mean=(log.count { it.second }+2.0)/(log.size+8)
    return log.groupBy({ it.first },{ it.second }).mapValues { (_,l)->((l.count { it }+6*mean)/(l.size+6)/mean).coerceIn(.5,2.5) }
}

/**
 * How well both directions of the cards go: naming a term from its meaning, and explaining a term. Practice in one of them
 * hardly carries over to the other (Pan and Rickard 2017), so both are counted apart, over the last [WAYS] cards each.
 * The [target] for the share of cards that ask for the term leans towards the weaker direction, the more the further both lie apart. When
 * the weaker one goes wrong too often lately ([lately] is its rate over the last [LATELY] cards), [drive] takes that back:
 * from [EASY] on the full lean counts, at [HARD] the cards turn to what goes well instead, until it works again.
 */
data class Ways(val explain:Double=EVEN,val name:Double=EVEN,val explained:Int=0,val named:Int=0,val lately:Double=EVEN,
                /** The share right now. It follows [target] by [STEP] with every card, so nothing changes from one stack to the next at a stroke. */
                val share:Double=MIDDLE) {
    val drive get()=((lately-HARD)/(EASY-HARD)).coerceIn(0.0,1.0)
    val target get()=(MIDDLE+(if(name<=explain)1 else -1)*(abs(explain-name)*drive-RELIEF*(1-drive))).coerceIn(.3,.85)
    /** Whether the weaker direction is too hard at the moment. */
    val hard get()=drive<.5
    companion object {
        const val EVEN=.75;const val CALM=12
        /** Without a difference three in five cards ask for the term: naming is harder and helps explaining more than the other way round. */
        const val MIDDLE=.6
        const val EASY=.6;const val HARD=.35;const val RELIEF=.2;const val STEP=.035
    }
}
private const val WAYS=40
private const val LATELY=16
val Mind.ways:Ways get() {
    // Two windows roll over the cards, the latest answers last.
    val rolls=mapOf(false to ArrayDeque<Boolean>(),true to ArrayDeque())
    fun List<Boolean>.rate(calm:Int)=(count { it }+calm*Ways.EVEN)/(size+calm)
    var w=Ways()
    for(a in history.filter { it.card && !it.retry }.takeLast(8*WAYS)) {
        rolls.getValue(a.naming).let { it+=a.points>=100;if(it.size>WAYS)it.removeFirst() }
        val e=rolls.getValue(false);val n=rolls.getValue(true)
        val explain=e.rate(Ways.CALM);val name=n.rate(Ways.CALM)
        w=Ways(explain,name,e.size,n.size,(if(name<=explain)n else e).takeLast(LATELY).rate(4),w.share)
        w=w.copy(share=w.share+Ways.STEP*(w.target-w.share))
    }
    return w
}
/** What the cards of one term have shown: how often each direction was asked, and whether it went well the last time (null: never asked). */
internal class Sides(var explained:Int=0,var named:Int=0,var explains:Boolean?=null,var names:Boolean?=null) {
    /** Times in a row the term could not be named, and whether naming was asked last. */
    var stuck=0
    var after=false
    fun book(naming:Boolean,known:Boolean) {
        if(naming) { named++;names=known;stuck=if(known)0 else stuck+1 } else { explained++;explains=known }
        after=naming
    }
    /** Whether the term is to be named next. A direction that failed comes again until it goes well. */
    fun naming(share:Double,met:Boolean,hard:Boolean,dice:Float)=when {
        // Whoever is stuck gets the easier way in between, then naming is tried once more.
        names==false->!(after && (hard || stuck>=2))
        explains==false->false
        // A new term mostly shows itself first. Now and then its meaning opens, because guessing first helps as well.
        !met->dice<share/2
        else->named<share*(named+explained+1)
    }
}
internal fun Mind.sides():Map<String,Sides> {
    val out=HashMap<String,Sides>()
    for(a in history)if(a.card && !a.retry)byId[a.id]?.let { q->
        out.getOrPut(q.family) { Sides() }.book(a.naming,a.points>=100)
    }
    return out
}

/**
 * Deals the stack: the terms of [subjects] (all with an empty set) with the greatest need. Among the terms that are due,
 * those come first that are still half there: when there are more than fit into a stack, saving them costs one card, while
 * a term long gone has to be learned anew anyway. The need of a new term is how likely the model thinks it is unknown.
 * Slips, mix-ups, repeated lapses and weak modules raise it, wherever they happened. In the last days before an exam only
 * the gain for exam day counts.
 */
fun Mind.deal(subjects:Set<String>,size:DeckSize,now:Long,goals:Goals=Goals(),seed:Int=0):List<Drawn> {
    val rng=Random(seed)
    val today=Math.floorDiv(now,DAY)
    val slips=struggles.toHashSet()
    val mixed=mixups.toHashSet()
    val tended=tended()
    val trouble=trouble()
    val sides=sides()
    val ways=ways
    val rows=cards.filter { subjects.isEmpty() || it.subject in subjects }
    // Without a date later content waits until the basics have been met, as in the quiz. A chosen subject is left as it is.
    val met=if(subjects.isEmpty() && goals.next(today)==null)cards.count { it.exam=="AP1" && brain.trace(it.family)!=null } else 240
    val later=.3+.7*min(1.0,met/240.0)
    val urgent=ArrayList<Pair<Drawn,Double>>()
    val due=ArrayList<Pair<Drawn,Double>>()
    val fresh=ArrayList<Pair<Drawn,Double>>()
    val waiting=ArrayList<Pair<Drawn,Double>>()
    for(q in rows) {
        val t=brain.trace(q.family)
        val side=sides[q.family] ?: Sides()
        // Right answers in the quiz only prove that the term is recognised. Who could not name it is asked again all the same.
        val unnamed=side.names==false && !ways.hard
        val base=(trouble[q.home] ?: 1.0)*goals.weight(q,today)*(if(q.exam=="AP1")1.0 else later)*
            (if(q.family in tended)(if(q.family in slips || q.family in mixed)TENDED else 1.0) else if(q.family in slips)SLIPPED else if(q.family in mixed)SLIPPED else 1.0)*(1+.2*min(t?.lapses ?: 0,5))*(if(unnamed)UNNAMED else 1.0)*(1+.05*rng.nextDouble())
        val at=goals.examDay(q,today)?.let { it*DAY+DAY/3 }
        val final=at!=null && at>now && at-now<=Brain.EXAM_WINDOW*DAY
        val pull=when { t==null->Pull.FRESH;q.family in slips && q.family !in tended->Pull.SLIP;q.family in mixed && q.family !in tended->Pull.MIXUP;now>=t.due || unnamed->Pull.DUE;else->Pull.WEAK }
        fun pick(need:Double)=Drawn(q,pull,side.naming(ways.share,t!=null,ways.hard,hash(q.family.hashCode() and 0xffff,seed)),need) to need
        when {
            final && (t==null || now>=t.due || now-t.last>=DAY/3)->urgent+=pick(base*5*brain.gain(q,now,at!!)*(if(t==null && q.lookup)EXTRA else 1.0))
            // Even a term that slipped a moment ago is new to the cards while it has no memory.
            t==null->fresh+=pick(base*(1-brain.forecast(q,now,true).mix)*(if(q.lookup)EXTRA else 1.0))
            now>=t.due || unnamed && now-t.last>=DAY*3/4->due+=pick(base*t.recall(now).pow(2))
            else->waiting+=pick(base*(1-t.recall(now))/(1-Fsrs.RETENTION))
        }
    }
    val n=min(size.size,rows.size)
    val out=LinkedHashMap<String,Drawn>()
    fun take(lane:List<Pair<Drawn,Double>>,count:Int) {
        if(count<=0 || lane.isEmpty())return
        val by=lane.associate { it.first.q.family to it.first }
        for(q in Brain.interleaved(lane.sortedByDescending { it.second }.map { it.first.q to it.second },min(count,lane.size)))out[q.family]=by.getValue(q.family)
    }
    take(urgent,n)
    val room=n-out.size
    val left=(size.fresh-freshToday(now)).coerceAtLeast(0)
    // Reviews first, but some room stays for new terms until the daily number is reached.
    val news=min(min((room*size.share).roundToInt(),left),fresh.size)
    take(due,room-news)
    take(fresh,min(n-out.size,left))
    // Then what is about to fade. A term answered a moment ago gains nothing from being asked again.
    take(waiting.filter { it.first.q.family !in out && it.second>=FADING },n-out.size)
    // Whoever still wants more after the daily number gets a small stack.
    if(out.size<min(DECK_MIN,rows.size))take(fresh.filter { it.first.q.family !in out },min(DECK_MIN,rows.size)-out.size)
    if(out.size<min(DECK_MIN,rows.size))take((due+waiting).filter { it.first.q.family !in out },min(DECK_MIN,rows.size)-out.size)
    return ordered(balanced(out.values.toList(),ways),now)
}
/** Terms whose latest answer was a card that went well. An older slip of theirs weighs less from then on, though only a question settles it. */
private fun Mind.tended():Set<String> {
    val met=HashSet<String>()
    val out=HashSet<String>()
    for(a in history.asReversed()) { val f=byId[a.id]?.family ?: continue;if(!a.retry && met.add(f) && a.card && a.points>=100)out+=f }
    return out
}
/** Terms met for the first time on a card today. */
private fun Mind.freshToday(now:Long):Int {
    val zone=java.time.ZoneId.systemDefault()
    fun day(at:Long)=java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    val today=day(now)
    return history.asReversed().asSequence().takeWhile { day(it.at)==today }.count { it.card && !it.retry && it.fsrs<0 }
}
/** Yesterday's slips can all ask for the same direction. While it is hard, no stack holds many more of them than their share. */
private fun balanced(picks:List<Drawn>,ways:Ways):List<Drawn> {
    if(!ways.hard)return picks
    val weak=ways.name<=ways.explain
    val room=ceil((if(weak)ways.share else 1-ways.share)*picks.size).toInt()
    val keep=picks.filter { it.reverse==weak }.sortedByDescending { it.need }.take(room).toSet()
    return picks.map { if(it.reverse==weak && it !in keep)it.copy(reverse=!weak) else it }
}
/** The most familiar term opens the stack. After that new and known ones mix, and neighbours come from different modules. */
private fun Mind.ordered(picks:List<Drawn>,now:Long):List<Drawn> {
    if(picks.size<3)return picks
    val first=picks.maxBy { brain.forecast(it.q,now,true).mix }
    val lanes=(picks-first).partition { it.pull==Pull.FRESH }.let { listOf(it.first.toMutableList(),it.second.toMutableList()) }
    val total=lanes.map { it.size.coerceAtLeast(1).toDouble() }
    val out=arrayListOf(first)
    while(lanes.any { it.isNotEmpty() }) {
        val lane=lanes.indices.filter { lanes[it].isNotEmpty() }.maxBy { lanes[it].size/total[it] }.let { lanes[it] }
        val i=lane.indexOfFirst { it.q.home!=out.last().q.home }.coerceAtLeast(0)
        out+=lane.removeAt(i)
    }
    return out
}
/** Weight of a term that could not be named the last time. */
private const val UNNAMED=1.3
/** Weight of a term answered wrong or mixed up lately. */
private const val SLIPPED=1.5
/** Weight of an open slip once the term has gone well on a card. */
private const val TENDED=1.2
/** Weight of terms beyond the twelve core terms of a module while they are new. */
private const val EXTRA=.35
/** Need of a memory that has lost about a tenth, half the way to being due. */
private const val FADING=.5

/**
 * A stack in play. [queue] holds places in [cards], the top card first. A missed card goes back under the stack until it is
 * known once, at most [ROUNDS] times in all (successive relearning after Rawson and Dunlosky).
 */
data class Run(val cards:List<Drawn>,val size:DeckSize,val subjects:Set<String>,val queue:List<Int> = cards.indices.toList(),
    val tries:List<Int> = cards.map { 0 },val first:List<Boolean?> = cards.map { null },val ms:Long=0,val filed:Boolean=false) {
    val top get()=queue.firstOrNull()?.let { cards[it] }
    val again get()=queue.firstOrNull()?.let { tries[it]>0 } ?: false
    val done get()=queue.isEmpty()
    val seen get()=first.count { it!=null }
    val known get()=first.count { it==true }
    /** Whether the top card comes back if it is missed now. */
    val returns get()=queue.size>1 && tries[queue[0]]+1<ROUNDS
    fun swipe(right:Boolean,time:Long):Run {
        val i=queue.first()
        return copy(queue=queue.drop(1)+(if(!right && returns)listOf(i) else emptyList()),tries=tries.mapIndexed { k,n->if(k==i)n+1 else n },
            first=first.mapIndexed { k,f->if(k==i)f ?: right else f },ms=ms+time.coerceAtMost(CARD_LONGEST))
    }
    fun log(at:Long)=DeckLog(at,cards.size,seen,known,ms,done,subjects.sorted())
    companion object { const val ROUNDS=3 }
}
