package de.tomczyk.allgorithmus

import java.text.Normalizer
import kotlin.math.*
import kotlin.random.Random

const val DAY = 86_400_000L
enum class Kind(val title:String) {
    SINGLE("Eine Antwort"), MULTI("Mehrfachwahl"), TERM("Lückentext"), NUMBER("Rechnen"), TEXT("Offener Fall")
}
data class Exercise(
    val id:String, val subject:String, val topic:String, val module:String, val field:Int, val exam:String,
    val skill:String, val family:String, val task:String, val level:Int, val kind:Kind, val prompt:String,
    val solution:String, val why:String, val options:List<String> = emptyList(), val right:Set<Int> = emptySet(),
    val aliases:List<String> = emptyList(), val criteria:List<List<String>> = emptyList(), val unit:String="",
    val tolerance:Double=0.0, val tags:List<String> = emptyList(), val source:String="", val recall:String=prompt,
    val exhibit:Exhibit?=null, val promptPattern:String="", val optionFeedback:List<String> = emptyList(),
    val dossier:Dossier?=null
) {
    internal val promptStart=prompt.lineSequence().first().trim().split(Regex("\\s+"),limit=5)
        .take(4).joinToString(" ").lowercase()
    val choice get()=options.isNotEmpty()
    val open get()=kind==Kind.TEXT
    val seconds=when(kind) {
        Kind.NUMBER->65; Kind.TEXT->105; Kind.MULTI->40; Kind.TERM->28; Kind.SINGLE->22
    }+prompt.length/6+4*(level-1)+(if(dossier!=null)40 else if(exhibit!=null)18 else 0)
    val calculation=kind==Kind.NUMBER || skill.startsWith("fall.") || (choice && decimal(solution)!=null)
    val focus get()=if(field==0)exam else "$exam · LF $field"
    val levelName get()=listOf("Einstieg","Grundlagen","Anwendung","Transfer","Vertiefung")[level-1]
}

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

data class Attempt(val id:String,val at:Long,val points:Int,val ms:Long,val written:Boolean,val aided:Boolean,
                   val forecast:Double,val due:Long,val origin:String,val retry:Boolean=false)
data class Prediction(val probability:Double,val seconds:Int,val evidence:Int)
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

/** Causal replay. Only pre-answer features enter the hidden layer, never game rewards. */
class Mind private constructor(val bank:List<Exercise>,val history:List<Attempt>,previous:Mind?,archive:Map<String,Attempt>) {
    constructor(bank:List<Exercise>,history:List<Attempt>,archive:Map<String,Attempt> = emptyMap()):this(bank,history,null,archive)
    fun after(a:Attempt)=Mind(bank,(history+a).takeLast(4096),this,emptyMap())
    val byId:Map<String,Exercise> =previous?.byId ?: bank.associateBy { it.id }
    val last:Map<String,Attempt> =if(previous==null)archive+history.associateBy {it.id}
        else previous.last+(history.last().id to history.last())
    val ap1Breadth by lazy { last.keys.count {byId[it]?.exam=="AP1" && !it.startsWith("local-")} }
    val advancedPercent get()=((ap1Breadth-80)*65/320).coerceIn(0,65)
    private val maturity by lazy { (last.keys.count { it in byId && !it.startsWith("local-") }/400.0).coerceIn(0.0,1.0) }
    val reviewPercent get()=(10+55*maturity).roundToInt()
    // Keep an error unresolved until two separate, unassisted successes.
    private val pressure by lazy {
        val counts=hashMapOf<String,Int>()
        val streak=hashMapOf<String,Int>()
        for(a in history) {
            if(a.points<100 || a.aided) {
                counts[a.id]=min(6,(counts[a.id] ?: 0)+1)
                streak[a.id]=0
            } else if(!a.retry) {
                streak[a.id]=(streak[a.id] ?: 0)+1
                if(streak.getValue(a.id)>=2)counts.remove(a.id)
            }
        }
        counts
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
    fun record(q:Exercise,g:Grade,ms:Long,written:Boolean,aided:Boolean,origin:String,now:Long):Attempt {
        val previous=last[q.id]
        val retry=previous!=null && now-previous.at<600000
        val forecast=predict(q,now,written)
        val gap=when {
            g.score<50->600000L
            !g.correct || aided->3600000L
            retry->(previous!!.due-now).coerceIn(600000L,60*DAY)
            q.open->DAY
            previous?.points!=100 || previous.aided->DAY
            now<previous.due->(previous.due-now).coerceIn(600000L,60*DAY)
            else->{
                val surprise=(1-retention(previous,now)).coerceAtMost(.6)
                val mastery=forecast.probability.coerceIn(.35,.95)
                val gain=1+(if(written)1.3 else .85)*mastery+surprise
                ((previous.due-previous.at)*gain).toLong().coerceIn(DAY,60*DAY)
            }
        }
        return Attempt(q.id,now,g.score,ms,written,aided,forecast.probability,now+gap,origin,retry)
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
    fun plan(pool:List<Exercise>,count:Int,seed:Int,now:Long,level:Int=2,recall:Boolean=false,course:Boolean=false):List<Exercise> {
        if(pool.isEmpty() || count<=0)return emptyList()
        if(course) {
            val first=pool.filter {it.exam=="AP1" && !it.id.startsWith("local-")}
            if(first.isNotEmpty()) {
                val upper=pool.filter {it.exam!="AP1" && !it.id.startsWith("local-")}
                val quota=(count*advancedPercent+Random(seed).nextInt(100))/100
                val high=min(upper.size,max(quota,count-first.size))
                val basics=plan(first,count-high,seed,now,if(ap1Breadth<35)1 else level,recall)
                if(high==0)return basics
                val later=plan(upper,high,seed xor 7867,now,level,recall)
                return variedQuestions((basics+later).shuffled(Random(seed)),basics.size+later.size)
            }
        }
        val rng=Random(seed)
        val weak=target
        val gap=gaps.take(3)
        val progress=maturity
        val subjectCount=last.keys.mapNotNull {byId[it]?.subject}.groupingBy {it}.eachCount()
        val previousFamilies=last.keys.mapNotNullTo(hashSetOf()) {byId[it]?.family}
        val rough=pool.map { q->
            val old=last[q.id]
            val amount=pressure[q.id] ?: 0
            val value=when {
                old==null->if(q.family in previousFamilies)19.0 else 35.0
                old.due<=now->27.0+amount*16+8*(1-retention(old,now))
                else->-36.0
            }
            val focus=when {
                q.skill==weak?.skill && q.id!=weak.id->32
                weak?.topic==q.topic->20
                gap.any { it.fits(q) }->12
                else->0
            }
            val rank=value+focus*(.12+.88*progress)-10*abs(q.level-level)+rng.nextDouble(16.0)-
                min(16,subjectCount[q.subject] ?: 0)*(.8-.6*progress)
            q to rank
        }.sortedByDescending {it.second}
        val width=max(72,count*5)
        val shortlist=if(rough.size<=width)rough else {
            val selected=linkedMapOf<String,Pair<Exercise,Double>>()
            val quota=mutableMapOf<String,Int>()
            val families=hashSetOf<String>()
            var fresh=0
            var reviews=0
            for(pair in rough) {
                val q=pair.first
                val old=last[q.id]
                val k=quota.getOrDefault(q.subject,0)
                val unique=families.add(q.family)
                if(selected.size<count || unique && (old==null && (k<4 || fresh<width) ||
                        old!=null && old.due<=now && reviews<width/2)) {
                    selected[q.id]=pair
                    if(old==null){fresh++;quota[q.subject]=k+1}
                    else reviews++
                }
            }
            selected.values.toList()
        }
        val priority=shortlist.map { (q,rank)->
            val penalty=if(seen.isEmpty())0.0 else min(1.0,seen.size/24.0)*abs(predict(q,now,recall || !q.choice).probability-.68)*36
            q to rank-penalty
        }.sortedByDescending { it.second }.map { it.first }
        val fresh=priority.filter { it.id !in last }
        // Later, repeated misses take precedence over a fresh, merely overdue success.
        val due=priority.filter { (last[it.id]?.due?:Long.MAX_VALUE)<=now }.let { lane->
            if(progress<.35)lane else lane.sortedByDescending { pressure[it.id] ?: 0 }
        }
        val reviews=min(due.size,(count*reviewPercent/100.0+rng.nextDouble()).toInt())
        val ids=hashSetOf<String>()
        val families=hashSetOf<String>()
        val exposures=mutableMapOf<String,Int>()
        return buildList {
            val n=min(count,priority.size)
            repeat(n) { i->
                val review=(i+1)*reviews/n>i*reviews/n
                val lane=if(review)due else fresh
                val options=lane.filter { it.family !in families }
                val prev=lastOrNull()
                val pick=when {
                    options.isEmpty()->priority.firstOrNull {it.family !in families} ?: priority.first {it.id !in ids}
                    review->options.take(5).withIndex().minBy { (j,q)->j*24+wordingCost(q,this) }.value
                    else->options.withIndex().minBy { (j,q)->
                        (exposures[q.subject] ?: 0)*180+j+(if(prev?.topic==q.topic)45 else 0)+wordingCost(q,this)
                    }.value
                }
                add(pick);ids+=pick.id;families+=pick.family
                exposures[pick.subject]=1+(exposures[pick.subject] ?: 0)
            }
        }
    }
}
