package de.ambivalenton.allgorithmus

import kotlinx.serialization.Serializable
import kotlin.math.*
import kotlin.random.Random

/** The written examinations of the ordinance with their real durations. [forms] is the mix of the tasks beside the case. */
enum class Rehearsal(val title:String,val minutes:Int,val share:Int,val text:String,val forms:Map<Kind,Int>) {
    AP1("AP1 · IT-Arbeitsplatz",90,20,"Einrichten eines IT-gestützten Arbeitsplatzes",
        mapOf(Kind.TEXT to 8,Kind.NUMBER to 7,Kind.TERM to 5,Kind.MULTI to 6,Kind.SINGLE to 8)),
    MODEL("AP2 · Geschäftsmodell",90,10,"Entwicklung eines digitalen Geschäftsmodells",
        mapOf(Kind.TEXT to 9,Kind.NUMBER to 6,Kind.TERM to 5,Kind.MULTI to 6,Kind.SINGLE to 8)),
    SUPPORT("AP2 · Unterstützungsprozesse",90,10,"Kaufmännische Unterstützungsprozesse",
        mapOf(Kind.TEXT to 6,Kind.NUMBER to 12,Kind.TERM to 4,Kind.MULTI to 5,Kind.SINGLE to 7)),
    WISO("WiSo",60,10,"Wirtschafts- und Sozialkunde",
        mapOf(Kind.TEXT to 4,Kind.NUMBER to 4,Kind.TERM to 5,Kind.MULTI to 9,Kind.SINGLE to 18));
    /** Plain glossary terms stay out: they are easier than an exam and would flatter both the paper and the forecast. */
    fun fits(q:Exercise)=!q.id.startsWith("local-") && !q.lookup && when(this) {
        AP1->q.exam=="AP1" || "AP1" in q.tags
        MODEL->q.exam=="AP2" && q.field in setOf(9,11,12)
        SUPPORT->q.exam=="AP2" && q.field in setOf(8,10)
        WISO->q.exam=="WiSo"
    }
}
/** The mark of a rehearsal: area, time and points out of 100. */
@Serializable data class Sheet(val area:String,val at:Long,val points:Int)
/** An exam is passed with half of the points. */
const val PASS=50

/** Shorter looks at a task count as not looked at. */
const val GLANCE=2_000L
/** Tapped options are stored by number behind this sign, so an answer never depends on wording. */
private const val TAPPED='\u0001'
internal fun tapped(picks:Collection<Int>)=if(picks.isEmpty())"" else TAPPED+picks.sorted().joinToString(",")
internal fun String.picked():Set<Int> =if(startsWith(TAPPED))drop(1).split(',').mapNotNull { it.toIntOrNull() }.toSet() else emptySet()
/** An exam answer in words. */
internal fun Exercise.said(answer:String)=answer.picked().let { p->if(p.isEmpty())answer.trimStart(TAPPED) else p.sorted().joinToString(" · ") { options.getOrElse(it){""} } }

/** Books [answer] and the time [ms] on the open task. */
internal fun Round.jot(answer:String,ms:Long)=copy(given=given.mapIndexed { i,x->if(i==at)answer else x },
    times=times.mapIndexed { i,x->if(i==at)x+ms else x },elapsed=elapsed+ms,spent=0)

/** What a task is worth compared with others: writing and calculating bring more than ticking. */
private fun worth(kind:Kind)=when(kind) { Kind.TEXT->8;Kind.NUMBER->5;Kind.MULTI->3;else->2 }
private val Exercise.worth get()=worth(kind)+(if(level>=4)1 else 0)
/** Shares out the 100 points of a paper in whole numbers (largest remainders). */
fun pointsOf(rows:List<Exercise>):List<Int> {
    val sum=rows.sumOf { it.worth }
    if(sum==0)return emptyList()
    val exact=rows.map { 100.0*it.worth/sum }
    val out=exact.map { floor(it).toInt() }.toMutableList()
    for(i in exact.indices.sortedByDescending { exact[it]-out[it] }.take(100-out.sum()))out[i]++
    return out
}
/** Points out of 100. Tasks without an answer bring nothing. */
fun mark(rows:List<Exercise>,results:List<Int>)=pointsOf(rows).withIndex().sumOf { (i,p)->p*results.getOrElse(i){0}.coerceAtLeast(0)/100.0 }.roundToInt()

/** Files the mark once every task of the paper is rated. */
internal fun Meta.filed(r:Round,mind:Mind,now:Long):Meta {
    if(!r.done)return this
    val area=Rehearsal.entries.firstOrNull { it.title==r.exam } ?: return this
    return copy(sheets=(sheets+Sheet(area.name,now,mark(r.ids.map { mind.byId.getValue(it) },r.results))).takeLast(40))
}

/** Modules with fewer tasks than this share one place, so a handful of side topics never fills a paper. */
private const val CORE=30
/**
 * An exam paper: one case with its documents, then tasks spread evenly over the learning modules of the area. Weak
 * spots and due dates play no part, otherwise the mark would say little. Tasks not seen for the longest time go first.
 */
fun Mind.paper(area:Rehearsal,seed:Int):List<Exercise> {
    val rng=Random(seed)
    val pool=bank.filter { area.fits(it) && it.kind in area.forms }
    fun rested(rows:List<Exercise>)=rows.minOfOrNull { brain.lastSeen(it.id) ?: Long.MIN_VALUE } ?: Long.MIN_VALUE
    val case=pool.filter { it.dossier!=null }.groupBy { it.family }.values.shuffled(rng).minByOrNull(::rested).orEmpty().sortedBy { it.id }
    val single=pool.filter { it.dossier==null }
    val size=single.groupingBy { it.module }.eachCount()
    val stacks=single.groupBy { q->q.module.takeIf { (size[it] ?: 0)>=CORE }.orEmpty() }
        .mapValues { (_,rows)->rows.shuffled(rng).sortedBy { brain.lastSeen(it.id) ?: Long.MIN_VALUE }.groupBy { it.kind } }
    val left=area.forms.toMutableMap()
    // No answer is asked for twice, and none that the case already gives away.
    val used=case.flatMapTo(hashSetOf()) { it.answers }
    val out=ArrayList<Exercise>()
    // Deal module by module. Each takes the form that is still needed most and that it can offer.
    while(left.values.any { it>0 }) {
        val before=out.size
        for((_,kinds) in stacks.entries.shuffled(rng)) {
            // What was seen before only fills in where a module has nothing new left.
            val open=left.entries.filter { it.value>0 }.sortedByDescending { it.value.toDouble()/area.forms.getValue(it.key)+rng.nextDouble()*.3 }
                .mapNotNull { (kind,_)->kinds[kind]?.firstOrNull { q->q.family !in used && q.answers.none { it in used } } }
            val q=open.firstOrNull { brain.lastSeen(it.id)==null } ?: open.minByOrNull { brain.lastSeen(it.id) ?: 0L } ?: continue
            used+=q.answers+q.family
            left[q.kind]=left.getValue(q.kind)-1
            out+=q
        }
        if(out.size==before)break
    }
    return case+variedQuestions(out.shuffled(rng),out.size).map { it.dealt(rng) }
}

/** What the answers so far promise for one written exam. */
data class Outlook(val area:Rehearsal,val points:Int,val seen:Int,val total:Int,val answers:Int,val weak:List<Topic>) {
    /** Too few answers make any forecast a guess. */
    val known get()=answers>=EVIDENCE
    data class Topic(val module:String,val title:String,val share:Double)
    companion object { const val EVIDENCE=25 }
}
/**
 * The points a paper by [paper] would bring on exam day (or today, without a date). The level comes from the answers
 * in this area alone: first one for the whole area, then one per learning module that leans on it as long as the
 * module has few answers. Many answers in one module say little about the others, so they count for less there.
 */
fun Mind.outlook(now:Long,goals:Goals):List<Outlook> {
    val today=Math.floorDiv(now,DAY)
    val log=history.asReversed().filter { !it.retry && !it.aided && !it.card && it.mix>=0 }.mapNotNull { a->byId[a.id]?.let { it to a } }
    return Rehearsal.entries.map { area->
        val rows=bank.filter { area.fits(it) && it.dossier==null }
        val size=rows.groupingBy { it.module }.eachCount()
        val at=rows.firstOrNull()?.let { goals.examDay(it,today) }?.let { it*DAY+DAY/3 }?.coerceAtLeast(now) ?: now
        val odds=HashMap<String,DoubleArray>()
        val count=HashMap<String,Double>()
        log.filter { area.fits(it.first) }.forEachIndexed { i,(q,a)->
            // The last answers count most. One from 80 answers ago counts half.
            val weight=.5.pow(i/80.0)
            val y=a.points/100.0
            val sum=odds.getOrPut(q.module) { DoubleArray(Level.SIZE) }
            for(k in sum.indices)Level.chance(q,Level.at(k),a.fsrs,a.written).let { sum[k]+=weight*(y*ln(it)+(1-y)*ln(1-it)) }
            count.merge(q.module,weight,Double::plus)
        }
        val shared=DoubleArray(Level.SIZE)
        for((module,sum) in odds) { val f=1+Level.KIN*(count.getValue(module)-1).coerceAtLeast(0.0);for(k in shared.indices)shared[k]+=sum[k]/f }
        val general=Level.mean(shared,Level.START,Level.SPREAD)
        val core=rows.filter { (size[it.module] ?: 0)>=CORE }.groupBy { it.module }
        val level=core.keys.associateWith { m->odds[m]?.let { Level.mean(it,general,Level.APART) } ?: general }
        fun chance(q:Exercise)=Level.chance(q,level.getValue(q.module),brain.trace(q.family)?.recall(at) ?: 0.0,!q.choice)
        // The points hang on the forms of the paper, the case with its three calculations and three texts included.
        val weights=area.forms.mapValues { (kind,n)->worth(kind)*(n+(if(area!=Rehearsal.WISO && (kind==Kind.TEXT || kind==Kind.NUMBER))3 else 0)) }
        val shares=weights.keys.associateWith { kind->core.values.mapNotNull { list->list.filter { it.kind==kind }.takeIf { it.isNotEmpty() }?.map(::chance)?.average() }.average() }
        val topics=core.map { (module,list)->Outlook.Topic(module,modules[module] ?: module,list.distinctBy { it.family }.map(::chance).average()) }
        val met=rows.filter { brain.trace(it.family)!=null }.bundles()
        val offered=weights.filterKeys { shares.getValue(it).isFinite() }
        Outlook(area,if(offered.isEmpty())0 else (100*offered.entries.sumOf { (kind,w)->w*shares.getValue(kind) }/offered.values.sum()).roundToInt(),
            met,rows.bundles(),rows.count { it.id in last },topics.sortedBy { it.share })
    }
}
/** A learner's level on the scale of the tasks, estimated on a grid. */
private object Level {
    const val SIZE=25
    /** Before any answer: a level at which roughly a third of the medium tasks are known. */
    const val START=-.7
    const val SPREAD=2.2
    /** How far modules of one learner lie apart, and how much two answers in one module repeat each other. */
    const val APART=.7
    const val KIN=.14
    fun at(k:Int)=-4.0+k/3.0
    /** Knows it from memory, works it out at this [level] or guesses it. */
    fun chance(q:Exercise,level:Double,recall:Double,written:Boolean):Double {
        val hard=.55*(q.level-2)+(if(written && q.kind!=Kind.SINGLE && q.kind!=Kind.MULTI).3 else if(written).6 else 0.0)
        val known=1-(1-1/(1+exp(hard-level)))*(1-.9*recall.coerceAtLeast(0.0))
        val luck=luck(q,written)
        return (luck+(1-luck)*known).coerceIn(.01,.99)
    }
    fun mean(odds:DoubleArray,center:Double,spread:Double):Double {
        val log=DoubleArray(SIZE) { odds[it]-((at(it)-center)/spread).pow(2)/2 }
        val top=log.max()
        val w=log.map { exp(it-top) }
        return w.indices.sumOf { w[it]*at(it) }/w.sum()
    }
}
