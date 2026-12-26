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
const val RUSH_SECONDS=20
/** Seconds a Pufferzeit module adds to a quick round; every upgrade adds half as many again. */
const val RUSH_EXTRA=10
/** Right answers a printed card and the goal assume. */
const val RUSH_PAR=6
/** The card of a quick round for [subject]. The questions come from the rush table while the clock runs. */
fun shower(subject:String)=Exercise("hagel-$subject",subject,"Fragenhagel","",0,"","hagel","hagel-$subject","hagel",1,Kind.RUSH,
    rushPrompt(RUSH_SECONDS),"","")

fun rushPrompt(seconds:Int)="$seconds Sekunden, so viele Fragen wie möglich"

/** Five task levels: recall, understanding, application, analysis of a case, evaluation of alternatives. */
val LevelNames=listOf("Einstieg","Grundlagen","Anwendung","Analyse","Bewertung")

/** Another number set of a calculation: same way, new result. */
data class Take(val prompt:String,val solution:String,val why:String)
/** The task behind a number set: "R001#5" belongs to "R001". Learning histories only know the task. */
val String.task get()=substringBefore('#')
/** All tasks by id. "R001#5" finds the task R001 with its fifth number set. */
class Catalogue(private val rows:Map<String,Exercise>):Map<String,Exercise> by rows {
    constructor(list:List<Exercise>):this(list.associateBy { it.id })
    override fun get(key:String)=rows[key] ?: key.substringAfter('#',"").toIntOrNull()?.let { k->rows[key.task]?.take(k) }
    override fun containsKey(key:String)=key in rows || key.task in rows
}

data class Exercise(
    val id:String, val subject:String, val topic:String, val module:String, val field:Int, val exam:String,
    val skill:String, val family:String, val task:String, val level:Int, val kind:Kind, val prompt:String,
    val solution:String, val why:String, val options:List<String> = emptyList(), val right:Set<Int> = emptySet(),
    val aliases:List<String> = emptyList(), val criteria:List<List<String>> = emptyList(), val unit:String="",
    val tolerance:Double=0.0, val tags:List<String> = emptyList(), val source:String="", val recall:String=prompt,
    val exhibit:Exhibit?=null, val promptPattern:String="", val optionFeedback:List<String> = emptyList(),
    val dossier:Dossier?=null, val pitfall:String="", val takes:List<Take> = emptyList(),
    val terms:List<String> = emptyList()
) {
    /** The same task with number set [k], stored under "id#k". Set 0 is the printed one. */
    fun take(k:Int):Exercise {
        if(takes.isEmpty())return this
        val n=Math.floorMod(k,takes.size+1)
        val t=if(n==0)return copy(id="$id#0",takes=emptyList()) else takes[n-1]
        return copy(id="$id#$n",prompt=t.prompt,recall=t.prompt,solution=t.solution,why=t.why,
            aliases=if(kind==Kind.TERM)listOf(t.solution) else aliases,takes=emptyList())
    }
    /** One of the number sets by chance. Tasks without further sets stay as they are. */
    fun dealt(rng:Random)=if(takes.isEmpty())this else take(rng.nextInt(takes.size+1))
    /** The first words of the question, to keep two alike from following each other. Worked out only when a round is dealt. */
    internal val promptStart by lazy(LazyThreadSafetyMode.PUBLICATION) {
        prompt.lineSequence().first().trim().split(spaces,limit=5).take(4).joinToString(" ").lowercase()
    }
    val choice get()=options.isNotEmpty()
    val open get()=kind==Kind.TEXT
    /** Statements and quick rounds are always tapped, everything without options is always typed. */
    fun writes(recall:Boolean)=kind!=Kind.TRUTH && kind!=Kind.RUSH && (!choice || recall)
    val seconds=when(kind) {
        Kind.NUMBER->65; Kind.TEXT->105; Kind.MULTI->40; Kind.TERM->28; Kind.SINGLE->22; Kind.TRUTH->14; Kind.RUSH->RUSH_SECONDS
    }+prompt.length/6+4*(level-1)+(if(dossier!=null)40 else if(exhibit!=null)18 else 0)
    val calculation=kind==Kind.NUMBER || skill.startsWith("fall.") || (choice && decimal(solution)!=null)
    /** A term of the glossary beyond the twelve core terms of its module: worth knowing, but only asked in plain questions. */
    val lookup=("-G" in id || "-V" in id) && (family.substringAfterLast('.').toIntOrNull() ?: 0)>=12
    /**
     * What this task gives away: the glossary terms it asks for and, where the answer is a name, that name. Two tasks
     * that share an entry ask for the same answer in other words.
     */
    val answers:Set<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val name=if((kind==Kind.SINGLE || kind==Kind.TERM) && decimal(solution)==null)signature(solution).takeIf { it.length>2 } else null
        (terms+listOfNotNull(name?.let { "=$it" })).ifEmpty { listOf(family) }.toSet()
    }
    /** The one entry that counts for the learner: many questions, one term. */
    val bundle get()=terms.firstOrNull() ?: answers.first()
    /** The learning module of the term, which can differ from the module that asks for it. */
    val home get()=terms.firstOrNull()?.substringBefore('.') ?: module
    val focus get()=if(field==0)exam else "$exam · LF $field"
    val levelName get()=LevelNames[level-1]
}

/** Largest share of due reviews in a session. At least every tenth question is new. */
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

/** How many terms these tasks are about. This is the number the learner sees, never the number of questions. */
fun Collection<Exercise>.bundles()=mapTo(hashSetOf()) { it.bundle }.size

private fun Exercise.unasked(taken:Set<String>)=answers.none { it in taken }

/** Adds what fits behind [chosen] without asking for an answer twice. */
private fun fill(chosen:MutableList<Exercise>,taken:MutableSet<String>,rows:Iterable<Exercise>,count:Int) {
    for(q in rows) {
        if(chosen.size>=count)return
        if(q.unasked(taken)){chosen+=q;taken+=q.answers}
    }
}

/**
 * A pool from which no round may ask for the same answer twice. [size] is the longest round it is good for: tasks
 * with few answers go first, so the start key can promise the length before the round is dealt.
 */
class Dealer(val pool:List<Exercise>) {
    private val stacks=run {
        val taken=hashSetOf<String>()
        pool.groupBy { it.answers }.toList().sortedWith(compareBy({ it.first.size },{ it.first.min() }))
            .filter { (answers,_)->answers.none { it in taken }.also { free->if(free)taken+=answers } }.map { it.second }
    }
    val size get()=stacks.size
    /** Deals [count] tasks, fewer when the pool has fewer answers. [next] proposes tasks from what is still free. */
    fun deal(count:Int,rng:Random,next:(List<Exercise>,Int)->List<Exercise> = { free,_->free.shuffled(rng) }):List<Exercise> {
        val chosen=ArrayList<Exercise>()
        val taken=hashSetOf<String>()
        while(size>count && chosen.size<count) {
            val before=chosen.size
            fill(chosen,taken,next(pool.filter { it.unasked(taken) },count-before),count)
            if(chosen.size==before)break
        }
        if(chosen.size>=count)return variedQuestions(chosen,count)
        val rows=stacks.shuffled(rng).take(count).map { stack->next(stack,1).first() }
        return variedQuestions(rows,rows.size)
    }
}

private fun clean(s:String)=Normalizer.normalize(s,Normalizer.Form.NFKC).lowercase()
    .replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss").trim().trimEnd('.')
private val spaces=Regex("""\s+""")
fun signature(s:String)=clean(s).replace(spaces,"")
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

/**
 * One answer. [mix], [fsrs] and [elo] are the forecasts made before it. [mixup] is the family of the concept
 * that was chosen by mistake.
 */
data class Attempt(val id:String,val at:Long,val points:Int,val ms:Long,val written:Boolean,val aided:Boolean,
                   val due:Long,val origin:String,val retry:Boolean=false,
                   val certainty:Int=0,val grade:Int=0,val mix:Double=-1.0,val fsrs:Double=-1.0,val elo:Double=-1.0,val mixup:String="") {
    val outcome get()=if(points>=100 && !aided)1.0 else 0.0
}
/** Why the quick round picked an exercise. */
enum class Motive(val title:String) { SLIP("Fehler von zuletzt"), MIXUP("Verwechslung"), GAP("Schwachpunkt"), DUE("Wiederholung"), FRESH("Neu") }
/** Memory of a group of terms: sure (not due yet), fading, and all of them. */
data class Mastery(val terms:Int=0,val sure:Int=0,val fading:Int=0) {
    val share get()=if(terms==0)0f else sure.toFloat()/terms
    val seen get()=if(terms==0)0f else (sure+fading).toFloat()/terms
    operator fun plus(o:Mastery)=Mastery(terms+o.terms,sure+o.sure,fading+o.fading)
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
    val quality=a.points/100.0*(if(a.aided).55 else if(q.choice && !a.written).82 else if(a.card).9 else 1.0)
}

/** Learner state: the answers so far and the [brain] (FSRS, Elo, mixer) that schedules and selects. */
class Mind private constructor(val bank:List<Exercise>,val history:List<Attempt>,previous:Mind?,archive:Map<String,Attempt>,log:List<Attempt>,
                               showers:List<Exercise>) {
    /** [showers] are the quick rounds, one per subject. They can be dealt but never enter the learning plan. */
    constructor(bank:List<Exercise>,history:List<Attempt>,archive:Map<String,Attempt> = emptyMap(),log:List<Attempt> = history,showers:List<Exercise> = emptyList()):
        this(bank,history,null,archive,log,showers)
    fun after(a:Attempt)=Mind(bank,(history+a).takeLast(4096),this,emptyMap(),emptyList(),showers)
    val showers:List<Exercise> =showers
    val byId:Map<String,Exercise> =previous?.byId ?: Catalogue(bank+showers)
    val brain:Brain =previous?.brain?.copy()?.also { b-> history.lastOrNull()?.let { a->byId[a.id]?.let { b.observe(it,a) } } }
        ?: Brain.replay(byId,log)
    /** The family of every workplace concept by learning module and name, to recognise mix-ups. */
    private val concepts:Map<String,String> =previous?.concepts ?: bank.filter { it.kind==Kind.SINGLE && "-G" in it.id }
        .associate { it.module+"/"+it.solution to it.family }
    /** The concept behind a wrong choice, as long as it has a family of its own. */
    fun mixup(q:Exercise,picks:Collection<Int>)=picks.filter { it !in q.right }
        .firstNotNullOfOrNull { i->q.options.getOrNull(i)?.let { concepts[q.module+"/"+it] } }?.takeIf { it!=q.family }.orEmpty()
    /** The last checked answer to each task. Cards are judged by the learner alone, so they never solve a task here. */
    val last:Map<String,Attempt> =if(previous==null)archive.filterValues { !it.card }+history.filter { !it.card }.associateBy {it.id}
        else history.last().let { if(it.card)previous.last else previous.last+(it.id to it) }
    /** One card per term. */
    val cards:List<Exercise> =previous?.cards ?: bank.filter { it.isCard }
    val ap1Breadth by lazy { last.keys.count {byId[it]?.exam=="AP1" && !it.startsWith("local-")} }
    val advancedPercent get()=((ap1Breadth-80)*65/320).coerceIn(0,65)
    val reviewPercent get()=(REVIEW_SHARE*100).roundToInt()
    fun dueCount(now:Long)=brain.traces().filter { (_,t)->t.due<=now }.mapNotNullTo(hashSetOf()) { (family,_)->liveFamilies[family] }.size
    private val liveFamilies by lazy { bank.associate { it.family to it.bundle } }
    fun forecast(q:Exercise,now:Long,written:Boolean=true)=brain.forecast(q,now,written)
    /** Terms due for review, counted per subject: the planets of the map show them. */
    fun dueBySubject(now:Long):Map<Subject,Int> {
        val out=HashMap<Subject,HashSet<String>>()
        for((family,items) in bank.filter { !it.id.startsWith("local-") && it.dossier==null }.groupBy { it.family }) {
            val t=brain.trace(family) ?: continue
            val subject=Subject.of(items.first().subject) ?: continue
            if(now>=t.due)out.getOrPut(subject) { hashSetOf() }+=items.first().bundle
        }
        return out.mapValues { it.value.size }
    }
    private val seen by lazy { history.takeLast(512).mapNotNull { a->byId[a.id]?.let { Observation(it,a) } } }
    fun record(q:Exercise,g:Grade,ms:Long,written:Boolean,aided:Boolean,origin:String,now:Long,certainty:Int=0,mixup:String="",halved:Boolean=false):Attempt {
        val previous=last[q.id.task]
        val fresh=previous!=null && now-previous.at<600000
        val retry=fresh || brain.justShown(q.family,now)
        val f=forecast(q,now,written)
        val grade=rating(g.score,aided,written,certainty,q.open,ms,expectedSeconds(q,written)).let { if(halved)it.coerceAtMost(2) else it }
        val due=if(fresh)previous!!.due else if(retry)brain.trace(q.family)!!.due else brain.schedule(q,now,grade,g.score).due
        return Attempt(q.id.task,now,g.score,ms,written,aided,due,origin,retry,certainty,grade,f.mix,f.fsrs,f.elo,if(g.correct)"" else mixup)
    }
    /** A card the learner judged alone. [again] marks one that came back in the same stack. */
    fun card(q:Exercise,known:Boolean,turned:Boolean,ms:Long,again:Boolean,now:Long,naming:Boolean=false):Attempt {
        val t=brain.trace(q.family)
        val retry=t!=null && (again || now-t.last<600_000L)
        val f=forecast(q,now,true)
        val grade=cardGrade(known,turned,ms,cardPace)
        val points=if(known)100 else 0
        return Attempt(q.id.task,now,points,ms,true,false,if(retry)t!!.due else brain.schedule(q,now,grade,points,true).due,if(naming)NAMING else ANKI,retry,
            0,grade,f.mix,f.fsrs,f.elo)
    }
    val gaps:List<Gap> by lazy {
        val recent=seen.takeLast(150).asReversed().filterNot { it.a.retry || it.q.open }
        val sets=linkedMapOf<Pair<String,String>,MutableList<Observation>>()
        for(e in recent) {
            val q=e.q
            // A card says something about the term, but nothing about the form of the question.
            val keys=if(e.a.card)listOf("topic" to q.topic,"subject" to q.subject)
                else listOf("topic" to q.topic,"kind" to q.kind.title,"task" to q.task,"subject" to q.subject)+q.tags.map { "tag" to it }
            for(k in keys)sets.getOrPut(k){ mutableListOf() }.add(e)
        }
        sets.mapNotNull { (k,list)->
            val unique=list.distinctBy { it.q.family }.take(12)
            val misses=unique.count { it.quality<.7 }
            val slow=unique.filter { !it.a.card && it.quality>=.8 && it.a.ms>it.q.seconds*1500L }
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
            // A slip on a card calls for a question, but only a question settles a slip.
            if(q.open || a.retry || a.card && a.points>=100)continue
            if(a.points>=100 && !a.aided)solved+=q.family
            else if(q.family !in solved)out+=q.family
            if(out.size>=40)break
        }
        out.toList()
    }
    /** Concepts chosen by mistake in place of another one and not answered since, newest first. */
    val mixups:List<String> by lazy {
        val settled=hashSetOf<String>()
        val out=LinkedHashSet<String>()
        for(a in history.takeLast(200).asReversed()) {
            if(a.mixup.isNotEmpty() && a.mixup !in settled)out+=a.mixup
            if(!a.card)byId[a.id]?.let { settled+=it.family }
        }
        out.toList()
    }
    /**
     * A short round aimed at weak spots: unresolved mistakes first, asked as a sibling variant where the family has one,
     * with the concept it was mixed up with next to it (telling similar things apart, Kang & Pashler 2012), then the largest gaps, then due reviews and well-dosed new tasks from the regular plan. It opens and closes with the
     * most likely successes; the hard part sits in the middle.
     */
    fun quick(pool:List<Exercise>,count:Int,seed:Int,now:Long,recall:Boolean=false,goals:Goals=Goals()):List<Pair<Exercise,Motive>> {
        if(pool.isEmpty() || count<=0)return emptyList()
        val rng=Random(seed)
        val families=pool.groupBy { it.family }
        val chosen=LinkedHashMap<String,Pair<Exercise,Motive>>()
        val taken=hashSetOf<String>()
        fun add(q:Exercise,motive:Motive) {
            if(q.family !in chosen && q.unasked(taken)){chosen[q.family]=q to motive;taken+=q.answers}
        }
        // A different wording of the same family tests the idea instead of the remembered sentence.
        fun variant(items:List<Exercise>)=items.minBy { (brain.lastSeen(it.id) ?: (Long.MIN_VALUE/2))+rng.nextInt(1000) }
        for(family in struggles) {
            if(chosen.size>=(count*3+3)/7)break
            families[family]?.let { add(variant(it),Motive.SLIP) }
        }
        for(family in mixups) {
            if(chosen.size>=(count*4+3)/7)break
            families[family]?.let { add(variant(it),Motive.MIXUP) }
        }
        for(gap in gaps) {
            if(chosen.size>=(count*5+3)/7)break
            val inside=pool.filter { gap.fits(it) && it.family !in chosen && it.unasked(taken) }
            plan(inside,1,rng.nextInt(),now,recall=recall,goals=goals).firstOrNull()?.let { add(it,Motive.GAP) }
        }
        while(chosen.size<count) {
            val before=chosen.size
            for(q in plan(pool.filter { it.family !in chosen && it.unasked(taken) },count-before,rng.nextInt(),now,recall=recall,goals=goals))
                add(q,if(brain.trace(q.family)==null)Motive.FRESH else Motive.DUE)
            if(chosen.size==before)break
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
    /**
     * Memory per learning module: terms not due yet, terms in memory but fading, all terms. A term counts as sure
     * while everything practised about it still holds.
     */
    fun mastery(now:Long):Map<String,Mastery> =bank.filter { !it.id.startsWith("local-") }.groupBy { it.home }.mapValues { (_,rows)->
        var sure=0
        var fading=0
        val terms=rows.groupBy({ it.bundle },{ it.family }).values
        for(families in terms) {
            val weakest=families.distinct().mapNotNull { brain.trace(it)?.recall(now) }.minOrNull() ?: continue
            if(weakest>=Fsrs.RETENTION)sure++ else fading++
        }
        Mastery(terms.size,sure,fading)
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
        val weight:(Exercise)->Double={ q->goals.weight(q,today)*(if(abs(q.level-level)>1).6 else 1.0)*(if(q.lookup).1 else 1.0) }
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
