package de.ambivalenton.allgorithmus

import java.time.Instant
import java.time.ZoneId
import kotlin.math.*

/** Where an answer was given. [tag] is what the answer log says. */
enum class Origin(val title:String,val tag:String) {
    VOYAGE("Reise","Reise"), QUIZ("Quiz","Quiz"), CARDS("Karten",ANKI), EXAM("Prüfungsprobe","Probe");
    companion object { fun of(tag:String)=entries.firstOrNull { it.tag==tag } ?: CARDS.takeIf { tag==NAMING } ?: QUIZ }
}

/** Longer looks at a single task are breaks and don't count as learning. */
const val LONGEST_LOOK=5*60_000L

/** One day of learning. [tries] and [right] leave out cards, which the learner rates, and repeats right after the solution. */
class Day(val day:Long) {
    val answers=IntArray(Origin.entries.size)
    var tries=0
        internal set
    var right=0
        internal set
    var ms=0L
        internal set
    val total get()=answers.sum()
}
/** Several days in one column of a chart. */
data class Slot(val from:Long,val to:Long,val answers:List<Int>,val tries:Int,val right:Int,val ms:Long) {
    val total get()=answers.sum()
    val rate get()=if(tries==0)null else right.toFloat()/tries
}
/** Terms met so far and terms that sat at the end of [day], as the algorithm saw it back then. */
data class Height(val day:Long,val met:Int,val sure:Int)
/** Hits out of [tries] and the time they took. */
data class Hits(val tries:Int=0,val right:Int=0,val ms:Long=0) {
    val rate get()=if(tries==0)0f else right.toFloat()/tries
    fun plus(hit:Boolean,time:Long)=Hits(tries+1,right+(if(hit)1 else 0),ms+time)
}
/** A term with the number that makes it remarkable. */
data class Marked(val term:String,val subject:String,val value:Double)
/** The last answered term, with the state of its memory for the worked example. */
data class Specimen(val term:String,val trace:Trace)

/** How long a memory lasts until its next review, in classes a person can picture. */
val Spans=listOf("bis 3 Tage" to 3.0,"bis 1 Woche" to 7.0,"bis 1 Monat" to 30.0,"bis 3 Monate" to 91.0,"länger" to Double.MAX_VALUE)

/** Days from the last answer to the next review as planned, never more than a year. */
private val Trace.lasts get()=(due-last)/DAY.toDouble()

/** Everything the statistics show, worked out once from the complete answer log. */
class Chronicle internal constructor(
    val now:Long,val today:Long,
    /** Days with answers, oldest first. */
    val days:List<Day>,
    val heights:List<Height>,
    val hours:List<Int>,
    val kinds:Map<Kind,Hits>,
    val subjects:List<Pair<String,Mastery>>,
    val quality:Quality,
    /** What was forecast and what came true, on average over all answers of [quality]. */
    val predicted:Double,val actual:Double,
    /** Terms per class of [Spans]. */
    val spans:List<Int>,
    /** Terms that come back per day, today with everything overdue first. */
    val returning:List<Int>,
    /** Learning modules that lie furthest above and below the learner's own level, best first. */
    val modules:List<Pair<String,Double>>,
    val stubborn:Marked?,val firm:Marked?,
    val run:Int,val specimen:Specimen?,val cards:Shuffled=Shuffled()
) {
    val answers=Origin.entries.map { o->days.sumOf { it.answers[o.ordinal] } }
    val total=answers.sum()
    val ms=days.sumOf { it.ms }
    val tries=days.sumOf { it.tries }
    val right=days.sumOf { it.right }
    val met get()=heights.lastOrNull()?.met ?: 0
    val sure get()=heights.lastOrNull()?.sure ?: 0
    val best=days.maxByOrNull { it.total }
    private val byDay=days.associateBy { it.day }
    fun on(day:Long)=byDay[day]?.total ?: 0

    /** The last [length] days in columns of one day, or everything (0) in columns of days, weeks or longer that fit side by side. */
    fun slots(length:Int):List<Slot> {
        if(days.isEmpty())return emptyList()
        val span=if(length>0)length else (today-days.first().day+1).toInt().coerceAtLeast(7)
        val step=when { span<=42->1;span<=30*7->7;else->((span+29)/30+6)/7*7 }
        val n=(span+step-1)/step
        return List(n) { i->
            val to=today-(n-1-i)*step.toLong()
            val inside=(to-step+1..to).mapNotNull(byDay::get)
            Slot(to-step+1,to,Origin.entries.map { o->inside.sumOf { it.answers[o.ordinal] } },inside.sumOf { it.tries },inside.sumOf { it.right },inside.sumOf { it.ms })
        }
    }
    /** The growth within the last [length] days, or all of it (0). It always starts from a point before the first one shown. */
    fun growth(length:Int):List<Height> {
        val first=heights.firstOrNull() ?: return emptyList()
        val rows=if(length==0 || first.day>=today-length)heights else heights.filter { it.day>=today-length }
        return if(rows.first().day==first.day)listOf(Height(first.day-1,0,0))+rows else rows
    }

    companion object {
        /** Points of the growth curve beyond the last month. */
        private const val POINTS=60
        /** Answers a module needs before its level says anything. */
        const val MODULE_EVIDENCE=8

        fun of(mind:Mind,log:List<Attempt>,now:Long,zone:ZoneId=ZoneId.systemDefault()):Chronicle {
            fun local(at:Long)=Instant.ofEpochMilli(at).atZone(zone)
            val today=local(now).toLocalDate().toEpochDay()
            val days=sortedMapOf<Long,Day>()
            val hours=IntArray(24)
            val kinds=hashMapOf<Kind,Hits>()
            val forecasts=ArrayList<Pair<Double,Double>>()
            val cards=log.filter { it.card }
            var run=0
            var longest=0
            for(a in log) {
                val at=local(a.at)
                val date=at.toLocalDate().toEpochDay()
                val origin=Origin.of(a.origin)
                val day=days.getOrPut(date) { Day(date) }
                val ms=a.ms.coerceIn(0,LONGEST_LOOK)
                day.answers[origin.ordinal]++
                day.ms+=ms
                hours[at.hour]++
                if(a.retry || origin==Origin.CARDS)continue
                val hit=a.outcome>=1.0
                day.tries++
                if(hit)day.right++
                run=if(hit)run+1 else 0
                longest=max(longest,run)
                val q=mind.byId[a.id] ?: continue
                kinds[q.kind]=(kinds[q.kind] ?: Hits()).plus(hit,ms)
                if(!a.aided && !q.open && a.mix>=0)forecasts+=a.mix to a.outcome
            }

            // The brain learns the log once more, day by day, and is asked at the end of each day shown.
            // What is practised together can belong to several terms, and all of them count, as on the memory page.
            val bundles=mind.bank.filter { !it.id.startsWith("local-") }.groupBy({ it.family },{ it.home+"/"+it.bundle }).mapValues { it.value.distinct() }
            fun count(brain:Brain,at:Long):Pair<Int,Int> {
                val weakest=hashMapOf<String,Double>()
                for((family,t) in brain.traces())bundles[family]?.forEach { b->weakest.merge(b,t.recall(at)) { x,y->min(x,y) } }
                return weakest.size to weakest.values.count { it>=Fsrs.RETENTION }
            }
            val heights=ArrayList<Height>()
            days.keys.firstOrNull()?.let { first->
                val step=max(1L,(today-first+POINTS-1)/POINTS)
                val shown=((first..today step step)+(max(first,today-30)..today)).toSortedSet()
                val brain=Brain()
                var i=0
                for(day in shown) {
                    val end=min(now,java.time.LocalDate.ofEpochDay(day+1).atStartOfDay(zone).toInstant().toEpochMilli()-1)
                    while(i<log.size && log[i].at<=end) { mind.byId[log[i].id]?.let { q->brain.observe(q,log[i]) };i++ }
                    val (met,sure)=count(brain,end)
                    heights+=Height(day,met,sure)
                }
            }

            val traces=mind.brain.traces().filterKeys { it in bundles }
            // A term is due as soon as the first thing practised about it is.
            val due=hashMapOf<String,Long>()
            val last=hashMapOf<String,Double>()
            for((family,t) in traces)for(b in bundles.getValue(family)) {
                due.merge(b,t.due,::min)
                last.merge(b,t.lasts,::min)
            }
            val returning=IntArray(14)
            for(at in due.values)(local(at).toLocalDate().toEpochDay()-today).coerceAtLeast(0).let { if(it<returning.size)returning[it.toInt()]++ }
            val spans=IntArray(Spans.size)
            for(d in last.values)spans[Spans.indexOfFirst { d<=it.second }]++

            val terms=concepts(mind.bank).associateBy { it.family }
            fun marked(by:(Trace)->Double)=traces.entries.filter { it.key in terms }.maxByOrNull { by(it.value) }
                ?.let { (family,t)->terms.getValue(family).let { Marked(it.term,it.subject,by(t)) } }
            val pairs=quality("mix",forecasts)
            return Chronicle(now,today,days.values.toList(),heights,hours.toList(),kinds,
                mind.atlas(now).map { it.subject to it.mastery },pairs,
                if(forecasts.isEmpty())0.0 else forecasts.sumOf { it.first }/forecasts.size,if(forecasts.isEmpty())0.0 else forecasts.sumOf { it.second }/forecasts.size,
                spans.toList(),returning.toList(),
                mind.modules.mapNotNull { (id,title)->mind.brain.ability(id).takeIf { it.second>=MODULE_EVIDENCE }?.let { title to it.first } }.sortedByDescending { it.second },
                marked { it.lapses.toDouble() }?.takeIf { it.value>=2 },marked { it.lasts }?.takeIf { it.value>=1 },
                longest,log.asReversed().firstNotNullOfOrNull { a->mind.byId[a.id]?.let { q->traces[q.family]?.let { Specimen(terms[q.family]?.term ?: q.topic,it) } } },
                cards.filter { !it.retry }.let { first->Shuffled(cards.size,cards.distinctBy { it.id }.size,first.size,first.count { it.points>=100 }) })
        }
    }
}

/** What the cards have brought: [looks] in all, on [terms] different ones, and how many of the first looks in a stack ([asked]) were [known]. */
data class Shuffled(val looks:Int=0,val terms:Int=0,val asked:Int=0,val known:Int=0)

/** One stop of a memory: practised again after [days], then it lasts [next] days. */
data class Repeat(val days:Double,val next:Double)
/** The reviews of a term that is always known, each on the day it is due, for a learner who keeps things [hold] times as long. */
fun staircase(hold:Double,count:Int=5):List<Repeat> {
    var (s,d)=Fsrs.first(3)
    var at=0.0
    return List(count) {
        val wait=Fsrs.interval(s*hold).coerceIn(.5,365.0)
        val stop=Repeat(at,wait)
        at+=wait
        Fsrs.next(s,d,wait,3).let { (a,b)->s=a;d=b }
        stop
    }
}

/** "3 h 12 min", "12 min" or "40 s". */
fun lasting(ms:Long):String {
    val m=ms/60_000
    return when { m>=60->"${number(java.math.BigInteger.valueOf(m/60))} h ${m%60} min";m>0->"$m min";else->"${ms/1000} s" }
}
/** A number of days as people say it: "12 Stunden", "5 Tage", "3 Wochen", "4 Monate". */
fun inDays(d:Double):String=when {
    d<1->counted((d*24).roundToInt().coerceAtLeast(1),"Stunde","Stunden")
    d<14->counted(d.roundToInt(),"Tag","Tage")
    d<60->counted((d/7).roundToInt(),"Woche","Wochen")
    d<365->counted((d/30.4).roundToInt(),"Monat","Monate")
    else->(d/365).let { if(it>=10)"${it.roundToInt()} Jahre" else factorText((it*10).roundToInt()/10.0)+(if(it<1.05)" Jahr" else " Jahre") }
}
