package de.tomczyk.quiz

import org.json.JSONArray
import kotlin.math.*
import kotlin.random.Random

const val BASIS="bwl.bezugskalkulation.basis"
val Card.code get()=if(customSkill.isNotEmpty())id else source.substringAfterLast(" · ")
val Card.office get()=code.takeIf { it.length==4 && it.startsWith("K") }?.substring(1,3)?.toIntOrNull()
val Card.officeName get()=section.substringAfterLast(" · ")
private val lesson=Regex("""LF (\d+)""")
private val slug=Regex("[^a-z0-9]+")
private fun String.slug()=normalized(this).replace(slug,"_").trim('_').take(50)
data class Skill(val id:String,val family:String,val lf:String,val exam:String,val task:String,
                 val seconds:Int,val documents:Boolean,val extra:Boolean,val derive:Boolean)
fun describe(card:Card):Skill=with(card) {
    val action=when(format) {
        Format.NUMBER->"berechnen"
        Format.TEXT,Format.REVIEW->"begründen"
        Format.TERM->"ergänzen"
        else->if(code.contains("-G")) "benennen" else "zuordnen"
    }
    val family=when {
        office==30->code
        office!=null->code.take(3)
        code.matches(Regex("R[0-9]{3}"))->topic+unit+prompt.replace(Regex("[0-9.,]+"),"X").take(40)
        '-' in code->code.substringBefore('-')+code.substringAfter('-').drop(1)
        else->id
    }
    val skill=customSkill.ifBlank { when {
        code in listOf("K000","K002","K312") || office==30 -> BASIS
        code=="K001" -> "bwl.skonto.frist"
        format==Format.NUMBER && unit in setOf("s","min","h","kWh","MB","MiB") -> "it.einheiten.umrechnen"
        else->subject.slug()+"."+topic.slug()+"."+action.slug()
    } }
    val field=lesson.find(source)?.value?:"Ergänzung"
    val exam=source.substringBefore(" · ").takeIf { it in setOf("AP1","AP2","Projekt","WiSo") && field!="Ergänzung" }?:"Ergänzung"
    Skill(skill,family,field,exam,action,
        when(format) { Format.TEXT,Format.REVIEW->105; Format.NUMBER->65; Format.MULTI->45;else->25 }+5*difficulty,
        office==31,code in setOf("K000","K141","K300","K301","K312"),format==Format.NUMBER && prompt.length>80)
}

data class Signal(val probability:Double,val seconds:Int,val evidence:Int)
data class Trace(val time:Long=0,val options:Boolean=false,val hinted:Boolean=false,val retry:Boolean=false,
                 val prediction:Double=0.0,val expected:Int=0,val excluded:Boolean=false,val step:String="") {
    fun json()=JSONArray(listOf(time,options,hinted,retry,prediction,expected,excluded,step)).toString()
    companion object {
        fun read(raw:String)=with(JSONArray(raw)) {
            Trace(getLong(0),getBoolean(1),getBoolean(2),getBoolean(3),getDouble(4),getInt(5),getBoolean(6),getString(7))
        }
    }
}
private data class Event(val item:Card,val a:Attempt) {
    val weight=(if(a.self) .22 else if(a.trace.retry) .25 else 1.0)
    val result=if(item.code=="K000" && a.score==0 && a.trace.step.startsWith("Bezugsgröße richtig")) .35 else a.score/100.0*(if(a.trace.hinted) .45 else if(a.trace.options) .8 else 1.0)*
        (if(a.confidence==0) .45 else 1.0)
}

// Fixed feature projection, causal attention over recent events, personal sigmoid readout.
// A bounded chronological replay makes the weights reproducible even after an exclusion.
class Coach(private val state:LearningState) {
    private val events=ArrayList<Event>()
    private val weights=DoubleArray(12)
    private val examples=ArrayList<Pair<DoubleArray,Event>>()
    private val projection=Random(27).let { r->Array(8) { DoubleArray(10) { r.nextDouble(-.65,.65) } } }
    private fun features(card:Card,now:Long):Pair<DoubleArray,Signal> {
        val s=card.skill
        var total=0.0
        var outcome=0.0
        var time=0.0
        var valid=0.0
        val unique=mutableSetOf<String>()
        for(i in events.lastIndex downTo maxOf(0,events.size-64)) {
            val e=events[i]
            val t=e.item.skill
            val same=s.id==t.id
            val age=max(0.0,(now-e.a.at)/DAY.toDouble())
            val similarity=(if(same)3.5 else if(e.item.topic==card.topic)1.3 else 0.0)+
                (if(s.task==t.task)1.0 else 0.0)+(if(s.documents==t.documents && s.documents)1.0 else 0.0)+
                (if(s.extra && t.extra)1.0 else 0.0)+(if(s.derive && t.derive) .7 else 0.0)-
                abs(card.difficulty-e.item.difficulty)*.4
            val w=exp(similarity-3.5-age/14)*e.weight
            total+=w
            outcome+=w*(e.result-.6)
            if(same && !e.a.self && !e.a.trace.retry && age<=30) unique+=t.family
            if(e.a.trace.time in 2000L..900000L && s.task==t.task) {
                time+=w*(e.a.trace.time/1000.0/t.seconds).coerceIn(.35,3.0)
                valid+=w
            }
        }
        val attention=outcome/(total+.6)
        fun flag(value:Boolean)=if(value)1.0 else 0.0
        val x=doubleArrayOf(attention,card.difficulty/5.0,flag(s.extra),flag(s.documents),flag(s.derive),
            flag(card.options.isNotEmpty()),flag(card.format==Format.NUMBER),flag(card.format==Format.TEXT),
            flag(card.format==Format.TERM),flag(card.format==Format.MULTI))
        val h=DoubleArray(12)
        h[0]=1.0; h[1]=attention; h[2]=x[1]; h[3]=x[2]
        for(i in projection.indices) h[i+4]=tanh(x.indices.sumOf { projection[i][it]*x[it] })
        val p=forward(h)
        return h to Signal(p,(s.seconds*(time+1)/(valid+1)).roundToInt(),unique.size)
    }
    private fun forward(h:DoubleArray)=1/(1+exp(-(.95+2.6*h[1]-1.4*h[2]-.25*h[3]+h.indices.sumOf { weights[it]*h[it] })))
    private fun train(h:DoubleArray,e:Event,rate:Double) {
        val delta=rate*e.weight*(e.result-forward(h))
        for(i in weights.indices) weights[i]=(weights[i]*.999+delta*h[i]).coerceIn(-.65,.65)
    }
    init {
        state.history.takeLast(256).filterNot { it.trace.excluded }.forEach { a->
            val card=state.byKey[a.key] ?: return@forEach
            val x=features(card,a.at).first
            val e=Event(card,a)
            train(x,e,.07)
            if(examples.size>=6) examples[(examples.size*17/3)%examples.size].let { train(it.first,it.second,.015) }
            examples.add(x to e)
            events.add(e)
        }
    }
    fun estimate(c:Card,now:Long)=features(c,now).second
    val target by lazy {
        events.takeLast(40).asReversed().firstOrNull { e->
            e.a.unsure && !e.a.self && events.none { it.a.at>e.a.at && it.item.skill.id==e.item.skill.id &&
                it.item.skill.family!=e.item.skill.family && it.result>=.95 }
        }?.item
    }
    fun plan(pool:List<Card>,n:Int,now:Long,focus:String?=null,seed:Int=now.toInt()):List<Card> {
        if(pool.isEmpty())return emptyList()
        val r=Random(seed)
        val weak=target
        val dueTomorrow=events.lastOrNull { it.item.code=="K000" && it.a.score<100 }?.a?.date
        val next=dueTomorrow!=null && dueTomorrow<java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val ranked=pool.map { card->
            val mem=state.memory[card.key] ?: Memory(emptyList())
            val p=if(events.isEmpty())Signal(.62,card.skill.seconds,0) else estimate(card,now)
            val trust=min(1.0,events.size/24.0+p.evidence*.1)
            val fresh=if(card.code=="K300" && !next && pool.size>n) -200 else if(card.skill.id==weak?.skill?.id && weak.skill.family!=card.skill.family)90 else 0
            card to (mem.priority(card,now,focus)+fresh+trust*(30-65*abs(p.probability-.62))+r.nextDouble(24.0))
        }.sortedByDescending { it.second }.map { it.first }
        val due=ranked.filter { (state.memory[it.key]?.due?:Long.MAX_VALUE)<=now }
        val new=ranked.filter { it.key !in state.memory }
        val probe=new.filter { it.skill.id==weak?.skill?.id && it.skill.family!=weak.skill.family && (it.code!="K300" || next) }
        val practice=ranked.filter { (it.skill.id==weak?.skill?.id || state.memory[it.key]?.last?.unsure==true) &&
            (it.code!="K300" || next) }
        return buildList<Card> {
            for(i in 0 until min(n,ranked.size)) {
                val group=when(i%10) {
                    0->if(next)new.filter { it.code=="K300" }.ifEmpty { probe } else probe
                    2,5,8->due
                    3,7->new
                    else->practice
                }
                val last=takeLast(2)
                fun available(c:Card)=none { it.id==c.id }
                fun diverse(c:Card)=available(c) && last.none { it.skill.family==c.skill.family } &&
                    (last.size<2 || last.any { it.topic!=c.topic })
                add(group.firstOrNull(::diverse) ?: group.firstOrNull(::available) ?:
                    ranked.firstOrNull(::diverse) ?: ranked.first(::available))
            }
        }
    }
}
