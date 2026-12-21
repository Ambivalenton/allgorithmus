package de.ambivalenton.allgorithmus

import java.text.Normalizer
import kotlin.math.*
import kotlin.random.Random

const val DAY = 86_400_000L
enum class Kind(val title:String) {
    SINGLE("Eine Antwort"), MULTI("Mehrfachwahl"), TERM("Lückentext"), NUMBER("Rechnen"), TEXT("Offener Fall"),
    TRUTH("Wahr oder falsch"), RUSH("Fragenhagel")
}
/** One question of a quick round: two answers, one of them right. */
data class Rapid(val prompt:String,val right:String,val wrong:String)
const val RUSH_SECONDS=10
/** Right answers a printed card and the goal assume. */
const val RUSH_PAR=4
/** The card of a quick round for [subject]. The questions come from the rush table while the clock runs. */
fun shower(subject:String)=Exercise("hagel-$subject",subject,"Fragenhagel","",0,"","hagel","hagel-$subject","hagel",1,Kind.RUSH,
    "$RUSH_SECONDS Sekunden, so viele Fragen wie möglich","","")

/** Five task levels: recall, understanding, application, analysis of a case, evaluation of alternatives. */
val LevelNames=listOf("Einstieg","Grundlagen","Anwendung","Analyse","Bewertung")

data class Exercise(
    val id:String, val subject:String, val topic:String, val module:String, val field:Int, val exam:String,
    val skill:String, val family:String, val task:String, val level:Int, val kind:Kind, val prompt:String,
    val solution:String, val why:String, val options:List<String> = emptyList(), val right:Set<Int> = emptySet(),
    val aliases:List<String> = emptyList(), val criteria:List<List<String>> = emptyList(), val unit:String="",
    val tolerance:Double=0.0, val tags:List<String> = emptyList(), val source:String="", val recall:String=prompt,
    val exhibit:Exhibit?=null, val promptPattern:String="", val optionFeedback:List<String> = emptyList(),
    val dossier:Dossier?=null, val pitfall:String=""
) {
    internal val promptStart=prompt.lineSequence().first().trim().split(Regex("\\s+"),limit=5)
        .take(4).joinToString(" ").lowercase()
    val choice get()=options.isNotEmpty()
    val open get()=kind==Kind.TEXT
    /** Statements and quick rounds are always tapped, everything without options is always typed. */
    fun writes(recall:Boolean)=kind!=Kind.TRUTH && kind!=Kind.RUSH && (!choice || recall)
    val seconds=when(kind) {
        Kind.NUMBER->65; Kind.TEXT->105; Kind.MULTI->40; Kind.TERM->28; Kind.SINGLE->22; Kind.TRUTH->14; Kind.RUSH->RUSH_SECONDS
    }+prompt.length/6+4*(level-1)+(if(dossier!=null)40 else if(exhibit!=null)18 else 0)
    val calculation=kind==Kind.NUMBER || skill.startsWith("fall.") || (choice && decimal(solution)!=null)
    val focus get()=if(field==0)exam else "$exam · LF $field"
    val levelName get()=LevelNames[level-1]
}

/**
 * Due reviews come first, but at least every tenth question is new. In the learner simulation
 * (LearningOutcomeTest) a share growing from 30 to 70 % left no more knowledge than random picks,
 * because fading memories piled up. With 90 % the planner keeps up with a Leitner box on every
 * tested exam horizon and still meets a quarter more of the material.
 */
const val REVIEW_SHARE=.9

/** Keep the priority within each lane while looking ahead for a different formulation. */
private fun wordingCost(candidate:Exercise,recent:List<Exercise>):Int {
    val previous=recent.lastOrNull() ?: return 0
    val samePattern=candidate.promptPattern.isNotEmpty() && candidate.promptPattern==previous.promptPattern
    val similarStart=candidate.promptStart==previous.promptStart
    return (if(samePattern || similarStart)80 else 0)+
        (if(candidate.promptPattern.isNotEmpty() && candidate.promptPattern==recent.getOrNull(recent.lastIndex-1)?.promptPattern)20 else 0)
}

internal fun variedQuestions(priority:List<Exercise>,count:Int):List<Exercise> {
    val remaining=priority.toMutableList()
    val families=hashSetOf<String>()
    return buildList {
        repeat(min(count,remaining.size)) {
            val candidates=remaining.asSequence().withIndex().take(32)
            val chosen=candidates.minBy { (index,question)->
                index+wordingCost(question,this)+(if(question.family in families)120 else 0)
            }
            add(remaining.removeAt(chosen.index))
            families+=chosen.value.family
        }
    }
}

private fun clean(s:String)=Normalizer.normalize(s,Normalizer.Form.NFKC).lowercase()
    .replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss").trim().trimEnd('.')
fun signature(s:String)=clean(s).replace(Regex("""\s+"""),"")
private val thousands=Regex("""[+-]?\d{1,3}(?:\.\d{3})+(?:,\d+)?""")
private val numeric=Regex("""[+-]?(?:\d+[.,]?\d*|[.,]\d+)""")
fun decimal(s:String,unit:String=""):Double? {
    val v=s.trim().let { if(unit.isNotBlank())it.removeSuffix(unit) else it }.trim()
    val n=if(unit in setOf("€","EUR"))v.removeSuffix("EUR").removeSuffix("€").trim() else v
    val norm=if(thousands.matches(n))n.replace(".","") else n
    if(!numeric.matches(norm))return null
    return norm.replace(',','.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
data class Grade(val score:Int,val missing:List<String> = emptyList()) { val correct get()=score==100 }
// Single edit or adjacent swap, only in sufficiently long words. Never fuzz codes or quantities.
internal fun nearWord(a:String,b:String):Boolean {
    if(a==b)return true
    if(min(a.length,b.length)<5 || max(a.length,b.length)<6 || abs(a.length-b.length)>1 ||
        a.any {!it.isLetter()} || b.any {!it.isLetter()})return false
    val i=a.commonPrefixWith(b).length
    if(a.length!=b.length) {
        val longer=if(a.length>b.length)a else b
        val shorter=if(a.length>b.length)b else a
        return longer.substring(i+1)==shorter.substring(i)
    }
    return a.substring(i+1)==b.substring(i+1) || (i+1<a.length && a[i]==b[i+1] && a[i+1]==b[i] &&
        a.substring(i+2)==b.substring(i+2))
}
private fun matches(raw:String,target:String,blocked:Set<String>):Boolean {
    val a=signature(raw)
    val b=signature(target)
    if(a==b)return true
    if(a in blocked || target.any {it.isDigit()} || target.uppercase()==target || a.length>90 || b.length>90)return false
    val words=clean(raw).split(" ")
    val keys=clean(target).split(" ")
    if(words.size!=keys.size)return false
    val mismatches=words.indices.filter {words[it]!=keys[it]}
    if(mismatches.size!=1)return false
    val i=mismatches.first()
    return nearWord(words[i],keys[i])
}
// Reserve exact matches before trying a typo, so a response can never fill two slots.
internal fun choiceReview(q:Exercise,raw:String):List<Pair<String,Boolean>> {
    val parts=if(q.right.size==1)listOf(raw) else raw.split(Regex("""\s*(?:;|·|\n|,)\s*"""))
    val blocked=q.options.filterIndexed {i,_->i !in q.right}.map(::signature).toSet()
    val keys=q.criteria.toMutableList()
    val found=BooleanArray(parts.size)
    for(exact in listOf(true,false))for((i,item) in parts.withIndex()) {
        if(found[i])continue
        val idx=keys.indexOfFirst {group->group.any {
            if(exact)signature(it)==signature(item) else !q.calculation && matches(item,it,blocked)
        }}
        if(idx>=0){keys.removeAt(idx);found[i]=true}
    }
    return parts.mapIndexed {i,item->item to found[i]}
}
fun evaluate(q:Exercise,raw:String,picks:Set<Int> = emptySet()):Grade {
    fun check(hit:Boolean)=Grade(if(hit)100 else 0)
    if(q.choice && picks.isNotEmpty())return check(picks==q.right)
    if(raw.isBlank())return Grade(0)
    return when(q.kind) {
        Kind.NUMBER->check(decimal(raw,q.unit)?.let { abs(it-q.solution.toDouble())<=q.tolerance+1e-9 }==true)
        Kind.TRUTH->check(raw.trim().equals(q.solution,true))
        Kind.RUSH->Grade(0)
        Kind.TERM->check((q.aliases+q.solution).any { matches(raw,it,emptySet()) })
        Kind.SINGLE,Kind.MULTI-> {
            if(q.calculation && q.right.size==1 && decimal(q.solution)!=null && decimal(raw)!=null)
                return check(decimal(raw)==decimal(q.solution))
            val parts=choiceReview(q,raw)
            check(parts.size==q.right.size && parts.all { it.second })
        }
        Kind.TEXT-> {
            val text=" "+clean(raw).replace(Regex("""[^\p{L}\d]+""")," ")+" "
            val missing=q.criteria.filterNot { words->words.any { w->
                val token=clean(w).replace(Regex("""[^\p{L}\d]+""")," ").trim()
                token.isNotBlank() && (" $token " in text || (token.length>=6 && text.split(" ").any {nearWord(it,token)}))
            } }.map { it.first() }
            Grade(100-100*missing.size/q.criteria.size.coerceAtLeast(1),missing)
        }
    }
}

/** One answer. [forecast] is the legacy network's shadow estimate, [mix], [fsrs] and [elo] the new models'. */
data class Attempt(val id:String,val at:Long,val points:Int,val ms:Long,val written:Boolean,val aided:Boolean,
                   val forecast:Double,val due:Long,val origin:String,val retry:Boolean=false,
                   val certainty:Int=0,val grade:Int=0,val mix:Double=-1.0,val fsrs:Double=-1.0,val elo:Double=-1.0) {
    val outcome get()=if(points>=100 && !aided)1.0 else 0.0
}
data class Prediction(val probability:Double,val seconds:Int,val evidence:Int)
/** Why the quick round picked an exercise. */
enum class Motive(val title:String) { SLIP("Fehler von zuletzt"), GAP("Schwachstelle"), DUE("Wiederholung"), FRESH("Neu") }
/** Memory of a group of task families: sure (at least 90 % recall), fading, and all of them. */
data class Mastery(val families:Int=0,val sure:Int=0,val fading:Int=0) {
    val share get()=if(families==0)0f else sure.toFloat()/families
    val seen get()=if(families==0)0f else (sure+fading).toFloat()/families
    operator fun plus(o:Mastery)=Mastery(families+o.families,sure+o.sure,fading+o.fading)
}
data class Gap(val label:String,val count:Int,val errors:Int,val slow:Boolean,val group:String) {
    val summary get()=if(slow)"$count sichere Lösungen, mehrfach über dem Zeitbudget"
        else "$errors von $count Versuchen noch unsicher"
    fun fits(q:Exercise)=when(group) {
        "subject"->q.subject==label
        "topic"->q.topic==label
        "kind"->q.kind.title==label
        "task"->q.task==label
        else->label in q.tags
    }
}
private data class Observation(val q:Exercise,val a:Attempt) {
    val quality=a.points/100.0*(if(a.aided).55 else if(q.choice && !a.written).82 else 1.0)
    val weight=if(a.retry).18 else if(q.open).22 else 1.0
}

/**
 * Learner state. [brain] (FSRS, Elo, mixer) schedules and selects. The small legacy network is
 * replayed causally as before, but only as a shadow forecast for the diagnosis screen.
 */
class Mind private constructor(val bank:List<Exercise>,val history:List<Attempt>,previous:Mind?,archive:Map<String,Attempt>,log:List<Attempt>,
                               showers:List<Exercise>) {
    /** [showers] are the quick rounds, one per subject. They can be dealt but never enter the learning plan. */
    constructor(bank:List<Exercise>,history:List<Attempt>,archive:Map<String,Attempt> = emptyMap(),log:List<Attempt> = history,showers:List<Exercise> = emptyList()):
        this(bank,history,null,archive,log,showers)
    fun after(a:Attempt)=Mind(bank,(history+a).takeLast(4096),this,emptyMap(),emptyList(),showers)
    val showers:List<Exercise> =showers
    val byId:Map<String,Exercise> =previous?.byId ?: (bank+showers).associateBy { it.id }
    val brain:Brain =previous?.brain?.copy()?.also { b-> history.lastOrNull()?.let { a->byId[a.id]?.let { b.observe(it,a) } } }
        ?: Brain.replay(byId,log)
    val last:Map<String,Attempt> =if(previous==null)archive+history.associateBy {it.id}
        else previous.last+(history.last().id to history.last())
    val ap1Breadth by lazy { last.keys.count {byId[it]?.exam=="AP1" && !it.startsWith("local-")} }
    val advancedPercent get()=((ap1Breadth-80)*65/320).coerceIn(0,65)
    val reviewPercent get()=(REVIEW_SHARE*100).roundToInt()
    fun dueCount(now:Long)=brain.traces().count { (family,t)->t.due<=now && family in liveFamilies }
    private val liveFamilies by lazy { bank.mapTo(hashSetOf()) { it.family } }
    fun forecast(q:Exercise,now:Long,written:Boolean=true)=brain.forecast(q,now,written,predict(q,now,written).probability)
    /** Families due for review, counted per subject: the planets of the map show them. */
    fun dueBySubject(now:Long):Map<Subject,Int> {
        val out=HashMap<Subject,Int>()
        for((family,items) in bank.filter { !it.id.startsWith("local-") && it.dossier==null }.groupBy { it.family }) {
            val t=brain.trace(family) ?: continue
            val subject=Subject.of(items.first().subject) ?: continue
            if(now>=t.due)out.merge(subject,1,Int::plus)
        }
        return out
    }
    private val seen=ArrayList<Observation>()
    private val random=Random(311)
    private val layer=Array(12) { DoubleArray(20) { random.nextDouble(-.37,.37) } }
    private val head=DoubleArray(12)
    private var bias=0.0
    private val replay=ArrayList<Pair<DoubleArray,Observation>>()
    private fun flag(b:Boolean)=if(b)1.0 else 0.0
    // Estimate retention at the current interval. Only earlier attempts are available during replay.
    private val prior=hashMapOf<String,Attempt>()
    private fun retention(last:Attempt?,now:Long):Double {
        if(last==null || last.points<100 || last.aided)return 0.0
        val ratio=(now-last.at).coerceAtLeast(0L).toDouble()/(last.due-last.at).coerceAtLeast(600000L)
        return .85.pow(ratio)
    }
    private fun inputs(q:Exercise,now:Long,written:Boolean):DoubleArray {
        var mass=.42
        var gain=0.0
        var seconds=.6
        var valid=.6
        val support=hashSetOf<String>()
        var raw=0.0
        var speed=0.0
        for(i in seen.lastIndex downTo max(0,seen.size-96)) {
            val e=seen[i]
            val old=e.q
            val age=max(0.0,(now-e.a.at)/DAY.toDouble())
            val shared=q.skill==old.skill
            val sim=3.0*flag(shared)+1.55*flag(q.topic==old.topic)+.55*flag(q.subject==old.subject)+
                .8*flag(q.task==old.task)+.9*flag(q.kind==old.kind)+.7*flag(q.calculation && old.calculation)+
                .5*flag(written==e.a.written)+.42*q.tags.count { it in old.tags }-abs(q.level-old.level)*.38
            val w=exp(sim-5.8-age/18)*e.weight
            mass+=w
            gain+=w*(e.quality-.7)
            if(e.a.written)raw+=w*(e.quality-.7)
            if((shared || old.topic==q.topic) && !e.a.retry && !old.open && age<35)support+=old.family
            if(e.a.ms in 1500L..900000L && e.a.points==100 && !e.a.aided && !e.a.retry && e.a.written==written) {
                val ratio=(e.a.ms/1000.0/old.seconds).coerceIn(.35,3.0)
                valid+=w; seconds+=w*ratio; speed+=w*(ratio-1.0)
            }
        }
        return doubleArrayOf(gain/mass,raw/mass,speed/valid,flag(written),q.level/5.0,flag(q.calculation),
            flag(q.kind==Kind.TERM),flag(q.kind==Kind.MULTI),flag(q.open),flag("mehrstufig" in q.tags),
            flag("Einheiten" in q.tags),flag("Prozent" in q.tags),flag("Belegauswahl" in q.tags || "Anlage" in q.tags),
            flag("Praxisfall" in q.tags),min(1.0,q.prompt.length/250.0),flag(q.exam=="AP1"),
            flag(q.exam=="AP2"),q.field/12.0,1.0,retention(prior[q.id],now),seconds/valid,support.size.toDouble())
    }
    private fun hidden(x:DoubleArray)=DoubleArray(layer.size) { i->
        var sum=0.0
        for(j in layer[i].indices)sum+=layer[i][j]*x[j]
        tanh(sum)
    }
    private fun read(x:DoubleArray,h:DoubleArray):Double {
        var z=1.38-1.25*x[4]-.32*x[3]+2.7*x[0]+.5*x[1]+.65*x[19]+bias
        for(i in h.indices)z+=h[i]*head[i]
        return 1/(1+exp(-z))
    }
    private fun adapt(x:DoubleArray,e:Observation,rate:Double) {
        val h=hidden(x)
        val delta=rate*e.weight*(e.quality-read(x,h))
        bias=(bias+delta).coerceIn(-.8,.8)
        for(i in head.indices) {
            val d=delta*head[i]*(1-h[i]*h[i])
            head[i]=(head[i]*.999+delta*h[i]).coerceIn(-.8,.8)
            for(j in layer[i].indices)layer[i][j]=(layer[i][j]+d*x[j]).coerceIn(-1.0,1.0)
        }
    }
    private fun observe(a:Attempt) {
        val q=byId[a.id] ?: return
        val x=inputs(q,a.at,a.written)
        val e=Observation(q,a)
        adapt(x,e,.043)
        if(replay.size>=8) {
            val index=Random(311 xor replay.size).nextInt(replay.size)
            replay[index].let { adapt(it.first,it.second,.012) }
        }
        seen+=e
        replay+=x to e
        prior[q.id]=a
    }
    init {
        // Sliding window with a 128-example stride. Copy only learned parameters and
        // immutable observations. Rebase periodically so reloads reproduce the same state.
        val start=((history.size-512).coerceAtLeast(0)+127)/128*128
        if(previous!=null && previous.history.size<4096 && history.size-start==previous.seen.size+1) {
            for(i in layer.indices)previous.layer[i].copyInto(layer[i])
            previous.head.copyInto(head)
            bias=previous.bias
            seen.addAll(previous.seen)
            replay.addAll(previous.replay)
            prior.putAll(previous.prior)
            observe(history.last())
        } else history.drop(start).forEach(::observe)
    }
    fun predict(q:Exercise,now:Long,written:Boolean=true):Prediction {
        val x=inputs(q,now,written)
        return Prediction(read(x,hidden(x)),(x[20]*q.seconds).roundToInt(),x[21].toInt())
    }
    fun record(q:Exercise,g:Grade,ms:Long,written:Boolean,aided:Boolean,origin:String,now:Long,certainty:Int=0):Attempt {
        val previous=last[q.id]
        val retry=previous!=null && now-previous.at<600000
        val f=forecast(q,now,written)
        val grade=rating(g.score,aided,written,certainty,q.open,ms,expectedSeconds(q,written))
        val due=if(retry)previous!!.due else brain.schedule(q,now,grade,g.score).second
        return Attempt(q.id,now,g.score,ms,written,aided,f.net,due,origin,retry,certainty,grade,f.mix,f.fsrs,f.elo)
    }
    val gaps:List<Gap> by lazy {
        val recent=seen.takeLast(150).asReversed().filterNot { it.a.retry || it.q.open }
        val sets=linkedMapOf<Pair<String,String>,MutableList<Observation>>()
        for(e in recent) {
            val q=e.q
            val keys=listOf("topic" to q.topic,"kind" to q.kind.title,"task" to q.task,"subject" to q.subject)+q.tags.map { "tag" to it }
            for(k in keys)sets.getOrPut(k){ mutableListOf() }.add(e)
        }
        sets.mapNotNull { (k,list)->
            val unique=list.distinctBy { it.q.family }.take(12)
            val misses=unique.count { it.quality<.7 }
            val slow=unique.filter { it.quality>=.8 && it.a.ms>it.q.seconds*1500L }
            when {
                misses>=2 && misses*4>=unique.size->Gap(k.second,unique.size,misses,false,k.first)
                slow.size>=3 && misses==0->Gap(k.second,unique.size,0,true,k.first)
                else->null
            }
        }.sortedByDescending { (it.errors+1.0)/(it.count+2)+(if(it.group=="topic").25 else 0.0) }
    }
    val target by lazy {
        val unresolved=seen.takeLast(64).asReversed().firstOrNull { e->
            e.quality<.7 && !e.q.open && seen.none { it.a.at>e.a.at && it.q.skill==e.q.skill &&
                it.q.id!=e.q.id && it.quality>=.8 }
        }
        unresolved?.q ?: gaps.firstOrNull()?.let { gap->seen.lastOrNull { gap.fits(it.q) }?.q }
    }
    /** Families answered wrong (or only with a tip) and not solved since, newest first. Open cases rate themselves and stay out. */
    val struggles:List<String> by lazy {
        val solved=hashSetOf<String>()
        val out=LinkedHashSet<String>()
        for(a in history.asReversed()) {
            val q=byId[a.id] ?: continue
            if(q.open || a.retry)continue
            if(a.points>=100 && !a.aided)solved+=q.family
            else if(q.family !in solved)out+=q.family
            if(out.size>=40)break
        }
        out.toList()
    }
    /**
     * A short round aimed at weak spots: unresolved mistakes first, asked as a sibling variant where the family has one,
     * then the largest gaps, then due reviews and well-dosed new tasks from the regular plan. It opens and closes with the
     * most likely successes; the hard part sits in the middle.
     */
    fun quick(pool:List<Exercise>,count:Int,seed:Int,now:Long,recall:Boolean=false,goals:Goals=Goals()):List<Pair<Exercise,Motive>> {
        if(pool.isEmpty() || count<=0)return emptyList()
        val rng=Random(seed)
        val families=pool.groupBy { it.family }
        val chosen=LinkedHashMap<String,Pair<Exercise,Motive>>()
        // A different wording of the same family tests the idea instead of the remembered sentence.
        fun variant(items:List<Exercise>)=items.minBy { (brain.lastSeen(it.id) ?: (Long.MIN_VALUE/2))+rng.nextInt(1000) }
        for(family in struggles) {
            if(chosen.size>=(count*3+3)/7)break
            families[family]?.let { chosen[family]=variant(it) to Motive.SLIP }
        }
        for(gap in gaps) {
            if(chosen.size>=(count*5+3)/7)break
            val inside=pool.filter { gap.fits(it) && it.family !in chosen }
            plan(inside,1,rng.nextInt(),now,recall=recall,goals=goals).firstOrNull()?.let { chosen[it.family]=it to Motive.GAP }
        }
        for(q in plan(pool.filter { it.family !in chosen },count-chosen.size,rng.nextInt(),now,recall=recall,goals=goals)) {
            val trace=brain.trace(q.family)
            chosen.putIfAbsent(q.family,q to if(trace==null)Motive.FRESH else Motive.DUE)
        }
        val ranked=chosen.values.sortedByDescending { brain.forecast(it.first,now,recall || !it.first.choice).mix }
        if(ranked.size<3)return ranked
        // Interleave the reasons and keep neighbours apart by topic where possible.
        val lanes=ranked.subList(2,ranked.size).groupBy { it.second }.toSortedMap(compareBy { it.ordinal }).values.map { it.toMutableList() }
        val order=ArrayList<Pair<Exercise,Motive>>(ranked.size)
        order+=ranked[1]
        while(lanes.any { it.isNotEmpty() })for(lane in lanes) {
            if(lane.isEmpty())continue
            val i=lane.indexOfFirst { it.first.topic!=order.last().first.topic }.takeIf { it>=0 } ?: 0
            order+=lane.removeAt(i)
        }
        order+=ranked[0]
        return order
    }
    /** Titles of the learning modules: the topic most of their exercises belong to. */
    val modules:Map<String,String> by lazy {
        bank.filter { !it.id.startsWith("local-") }.groupBy { it.module }.mapValues { (_,rows)->
            rows.groupingBy { it.topic }.eachCount().maxBy { it.value }.key
        }
    }
    /** Memory per learning module: families above 90 % recall, families in memory but fading, all families. */
    fun mastery(now:Long):Map<String,Mastery> =bank.filter { !it.id.startsWith("local-") }.groupBy { it.module }.mapValues { (_,rows)->
        var sure=0
        var fading=0
        val families=rows.mapTo(hashSetOf()) { it.family }
        for(family in families) {
            val r=brain.trace(family)?.recall(now) ?: continue
            if(r>=.9)sure++ else fading++
        }
        Mastery(families.size,sure,fading)
    }
    /**
     * Without an exam date, the first journeys stay with AP1 and later content grows with breadth.
     * With a date, the next exam's areas gain weight as it approaches.
     */
    fun plan(pool:List<Exercise>,count:Int,seed:Int,now:Long,level:Int=2,recall:Boolean=false,course:Boolean=false,
             goals:Goals=Goals()):List<Exercise> {
        if(pool.isEmpty() || count<=0)return emptyList()
        val today=Math.floorDiv(now,DAY)
        val share=REVIEW_SHARE
        val weight:(Exercise)->Double={ q->goals.weight(q,today)*(if(abs(q.level-level)>1).6 else 1.0) }
        // Exams are written in the morning. Memories must still hold then.
        val exam:(Exercise)->Long?={ q->goals.examDay(q,today)?.let { it*DAY+DAY/3 } }
        if(course && goals.next(today)==null) {
            val first=pool.filter {it.exam=="AP1" && !it.id.startsWith("local-")}
            if(first.isNotEmpty()) {
                val upper=pool.filter {it.exam!="AP1" && !it.id.startsWith("local-")}
                val quota=(count*advancedPercent+Random(seed).nextInt(100))/100
                val high=min(upper.size,max(quota,count-first.size))
                val basics=brain.plan(first,count-high,seed,now,recall,weight,share,exam)
                if(high==0)return basics
                val later=brain.plan(upper,high,seed xor 7867,now,recall,weight,share,exam)
                return variedQuestions((basics+later).shuffled(Random(seed)),basics.size+later.size)
            }
        }
        return brain.plan(pool,count,seed,now,recall,weight,share,exam)
    }
}
