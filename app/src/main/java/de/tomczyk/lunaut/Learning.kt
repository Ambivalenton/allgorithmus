package de.tomczyk.lunaut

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
    val tolerance:Double=0.0, val tags:List<String> = emptyList(), val source:String="", val recall:String=prompt
) {
    val choice get()=options.isNotEmpty()
    val open get()=kind==Kind.TEXT
    val seconds=when(kind) {
        Kind.NUMBER->65; Kind.TEXT->105; Kind.MULTI->40; Kind.TERM->28; Kind.SINGLE->22
    }+prompt.length/6+4*(level-1)
    val calculation=kind==Kind.NUMBER || skill.startsWith("fall.") || (choice && decimal(solution)!=null)
    val focus get()=if(field==0)exam else "$exam · LF $field"
    val levelName get()=listOf("Einstieg","Grundlagen","Anwendung","Transfer","Vertiefung")[level-1]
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
fun evaluate(q:Exercise,raw:String,picks:Set<Int> = emptySet()):Grade {
    fun check(hit:Boolean)=Grade(if(hit)100 else 0)
    if(q.choice && picks.isNotEmpty())return check(picks==q.right)
    if(raw.isBlank())return Grade(0)
    return when(q.kind) {
        Kind.NUMBER->check(decimal(raw,q.unit)?.let { abs(it-q.solution.toDouble())<=q.tolerance+1e-9 }==true)
        Kind.TERM->check((q.aliases+q.solution).any { signature(it)==signature(raw) })
        Kind.SINGLE,Kind.MULTI-> {
            if(q.calculation && q.right.size==1 && decimal(q.solution)!=null && decimal(raw)!=null)
                return check(decimal(raw)==decimal(q.solution))
            val parts=if(q.right.size==1)listOf(raw) else raw.split(Regex("""\s*(?:;|·|\n|,)\s*"""))
            val values=parts.map(::signature).toMutableList()
            val pass=q.criteria.all { group->
                val k=values.indexOfFirst { item-> group.any { signature(it)==item } }
                if(k>=0)values.removeAt(k)
                k>=0
            }
            check(pass && values.isEmpty())
        }
        Kind.TEXT-> {
            val text=" "+clean(raw).replace(Regex("""[^\p{L}\d]+""")," ")+" "
            val missing=q.criteria.filterNot { words->words.any { w->
                val token=clean(w).replace(Regex("""[^\p{L}\d]+""")," ").trim()
                token.isNotBlank() && " $token " in text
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
class Mind private constructor(val bank:List<Exercise>,val history:List<Attempt>,previous:Mind?) {
    constructor(bank:List<Exercise>,history:List<Attempt>):this(bank,history,null)
    fun after(a:Attempt)=Mind(bank,(history+a).takeLast(4096),this)
    val byId:Map<String,Exercise> =previous?.byId ?: bank.associateBy { it.id }
    val last=history.associateBy { it.id }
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
    fun plan(pool:List<Exercise>,count:Int,seed:Int,now:Long,level:Int=2,recall:Boolean=false):List<Exercise> {
        val rng=Random(seed)
        val weak=target
        val gap=gaps.take(3)
        if(pool.isEmpty() || count<=0)return emptyList()
        val rough=pool.map { q->
            val old=last[q.id]
            val value=when {
                old==null->18.0
                old.due<=now->30.0+(100-old.points)*.15+8*(1-retention(old,now))
                else->-16.0
            }
            val rank=value+when {
                q.skill==weak?.skill && q.id!=weak.id->32
                weak?.topic==q.topic->20
                gap.any { it.fits(q) }->12
                else->0
            }-7*abs(q.level-level)+rng.nextDouble(18.0)
            q to rank
        }.sortedByDescending { it.second }
        // Keep separate retrieval lanes for overdue, unseen and transfer questions.
        // Expensive similarity and neural scoring only run on the shortlist.
        val width=max(96,count*6)
        val shortlist=if(rough.size<=width || seen.isEmpty())rough else {
            val candidates=linkedMapOf<String,Pair<Exercise,Double>>()
            fun keep(k:Int,accept:(Exercise)->Boolean) {
                val unique=hashSetOf<String>()
                for(item in rough) {
                    val q=item.first
                    if(accept(q) && unique.add(q.family))candidates[q.id]=item
                    if(unique.size>=k)break
                }
            }
            keep(width){true}
            keep(width/3){(last[it.id]?.due ?: Long.MAX_VALUE)<=now}
            keep(width/3){it.id !in last}
            if(weak!=null)keep(count){it.skill==weak.skill && it.family!=weak.family && it.id !in last}
            if(candidates.size<count)rough.take(count).forEach { candidates[it.first.id]=it }
            candidates.values.toList()
        }
        val priority=if(seen.isEmpty())shortlist.map { it.first } else shortlist.map { (q,rank)->
            val p=predict(q,now,recall || !q.choice).probability
            q to rank-min(1.0,seen.size/16.0)*abs(p-.66)*45
        }.sortedByDescending { it.second }.map { it.first }
        val fresh=priority.filter { it.id !in last }
        val due=priority.filter { (last[it.id]?.due?:Long.MAX_VALUE)<=now }
        val probe=fresh.filter { it.skill==weak?.skill && it.family!=weak.family }
        val ids=hashSetOf<String>()
        val families=hashSetOf<String>()
        return buildList {
            repeat(minOf(count,priority.size)) { i->
                val requested=when(i%10) {0->probe;2,5,8->due;3,7->fresh;else->priority}
                val prev=lastOrNull()
                fun diverse(q:Exercise)=q.family !in families && (prev?.topic!=q.topic || prev.kind!=q.kind)
                val pick=requested.firstOrNull(::diverse) ?: requested.firstOrNull { it.family !in families }
                    ?: priority.firstOrNull(::diverse) ?: priority.firstOrNull { it.family !in families }
                    ?: priority.first { it.id !in ids }
                add(pick);ids+=pick.id;families+=pick.family
            }
        }
    }
}
