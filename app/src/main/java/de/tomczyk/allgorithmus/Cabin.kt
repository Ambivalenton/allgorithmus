package de.tomczyk.allgorithmus

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlin.random.Random

enum class Mode(val label:String) { ADAPT("Lernbedarf"), RANDOM("Zufall"), MARKS("Gemerkt"), ERRORS("Fehler"), OWN("Import"), CASE("Fallakte") }
data class Filter(val mode:Mode=Mode.ADAPT,val paper:String="",val focus:Gap?=null,val file:String="",val subjects:Set<String> = emptySet(),val topics:Set<String> = emptySet(),
    val kinds:Set<Kind> = emptySet(),val exams:Set<String> = emptySet(),val fields:Set<Int> = emptySet(),
    val levels:Set<Int> = emptySet(),val count:Int=10,val timer:Boolean=false,val recall:Boolean=false,val visual:Boolean=false) {
    val guided get()=mode==Mode.ADAPT && exams.isEmpty() && fields.isEmpty() && paper.isBlank() && subjects.isEmpty() && topics.isEmpty() && focus==null && !visual
    fun pool(mind:Mind,marks:Set<String>):List<Exercise> {
        val matches=mind.bank.filter { q->
            (!visual || q.exhibit!=null || q.dossier!=null) && (focus?.fits(q)!=false) &&
            (subjects.isEmpty() || q.subject in subjects) && (topics.isEmpty() || q.topic in topics) &&
            (kinds.isEmpty() || q.kind in kinds) && (levels.isEmpty() || q.level in levels) &&
            (paper.isEmpty() || paper in q.tags) && (fields.isEmpty() || q.field in fields) && (exams.isEmpty() || q.exam in exams) &&
            when(mode) {
                Mode.MARKS->q.id in marks
                Mode.ERRORS->(mind.last[q.id]?.points ?: 100)<100
                Mode.CASE->(q.dossier!=null || q.id.startsWith("E")) && (file.isBlank() || q.family==file)
                Mode.OWN->q.id.startsWith("local-")
                else->q.dossier==null
            }
        }
        if(mode!=Mode.CASE)return matches
        // Search filters find relevant dossiers. Their connected tasks travel as a unit.
        val files=matches.mapNotNull { it.dossier?.id }.toSet()
        return if(files.isEmpty())matches else matches.filter { it.dossier==null }+
            mind.bank.filter { it.dossier?.id in files }
    }
}

class Cabin(app:Application):AndroidViewModel(app) {
    internal val ledger=Ledger(app)
    var mind by mutableStateOf(Mind(emptyList(),emptyList()))
        private set
    var state by mutableStateOf(Save())
        private set
    var packs by mutableStateOf(emptyList<Pack>())
        private set
    var preview by mutableStateOf<BundlePreview?>(null)
    var busy by mutableStateOf(false)
        private set
    var ready by mutableStateOf(false)
        private set
    var issue by mutableStateOf<String?>(null)
    var filter by mutableStateOf(Filter())
    var page by mutableIntStateOf(0)
    var profilePage by mutableIntStateOf(0)
    private var base=listOf<Exercise>()
    val hasGame get()=base.isNotEmpty()
    private val io=Dispatchers.IO.limitedParallelism(1)

    init { load() }
    override fun onCleared() {
        ledger.close()
        super.onCleared()
    }
    private fun work(block:suspend ()->Unit) {
        if(busy)return
        busy=true
        viewModelScope.launch {
            try { block() }
            catch(e:CancellationException){throw e}
            catch(e:Exception){issue=e.message?.take(210) ?: "Vorgang fehlgeschlagen."}
            finally {busy=false}
        }
    }
    fun load()=work {
        base=withContext(io) { bundled(getApplication()) }
        reload()
        val saved=withContext(io){ledger.read()}
        val missing=saved.round?.ids?.any { it !in mind.byId }==true
        val invalidPause=!hasGame || saved.parked?.ids?.any { it !in mind.byId }==true
        state=saved.copy(ranking=saved.flight?.let {ranked(saved.ranking,it,System.currentTimeMillis())} ?: saved.ranking,round=if(missing)null else saved.round,
            parked=if(invalidPause)null else saved.parked,
            flight=if(invalidPause || (missing && saved.round?.game==true))null else saved.flight)
        if(state.round?.game==false || state.parked!=null)page=1
        ready=true
    }
    private suspend fun reload() {
        val (all,brain)=withContext(io) {
            val all=ledger.packs(base)
            val rows=base+all.filter { it.active }.flatMap { it.rows }
            val enabled=rows.mapTo(hashSetOf()) { it.id }
            val attempts=ledger.history()
            val archive=if(attempts.size==4096)ledger.history(true).filter {it.id in enabled}.associateBy {it.id} else emptyMap()
            all to Mind(rows,attempts.filter {it.id in enabled},archive)
        }
        packs=all
        mind=brain
    }
    private suspend fun commit(s:Save,attempt:Attempt?=null) {
        val before=mind
        val updated=s.copy(ranking=s.flight?.let {ranked(s.ranking,it,System.currentTimeMillis())} ?: s.ranking,high=maxOf(s.high,s.flight?.score ?: s.high))
        val after=withContext(io) {
            val brain=if(attempt==null)before else before.after(attempt)
            ledger.write(updated,attempt)
            brain
        }
        mind=after
        state=updated
    }
    fun opt(calm:Boolean=state.calm,hard:Boolean=state.hardcore,look:Look=state.look)=work {commit(state.copy(calm=calm,hardcore=hard,look=look))}
    fun mark(id:String)=work {commit(state.copy(marks=if(id in state.marks)state.marks-id else state.marks+id))}
    fun launch(pilot:Pilot,seed:Int=Random.nextInt())=work { commit(state.copy(flight=Flight(seed,pilot,mix=mind.advancedPercent),round=null)) }
    fun retire()=work {commit(state.copy(flight=null,round=null,parked=null));page=0}
    fun park(r:Round,ms:Long,value:String,picks:List<Int>,writing:Boolean)=work {
        if(state.round!=r || !r.game)return@work
        val paused=if(r.feedback)r else r.copy(spent=ms,draft=value,selected=picks,writing=writing)
        commit(state.copy(round=null,parked=paused))
        page=1
    }
    fun resumeTrip() {
        val parked=state.parked
        if(parked==null)page=0
        else work {commit(state.copy(round=parked,parked=null));page=0}
    }
    fun move(f:Flight)=work {
        val changed=f.sector!=state.flight?.sector && state.flight?.cleared==true
        commit(state.copy(flight=if(changed)f.copy(mix=mind.advancedPercent) else f))
    }
    fun land(i:Int,m:Int)=work {
        val f=state.flight!!.enter(i,m)
        if(f.shopping || f.route==Moon.LAB)commit(state.copy(flight=f)) else fly(f)
    }
    fun unlock(bits:Int)=work {
        require(state.round==null)
        fly(state.flight!!.unlock(bits))
    }
    fun fight(boss:Int)=work { fly(state.flight!!.challenge(boss)) }
    fun depart()=work { fly(state.flight!!.also { require(it.shopping) }) }
    private suspend fun fly(f:Flight) {
        val cards=withContext(io) { f.deck(mind,System.currentTimeMillis()) }
        require(cards.size==f.count){"Dieser Flug braucht den KDM-Katalog."}
        val typed=cards.indices.filter { !cards[it].choice || state.hardcore || f.force(it) }.toSet()
        val clocks=cards.mapIndexed { i,q-> f.seconds(q,i in typed) }
        commit(state.copy(flight=f,round=Round(cards.map { it.id },f.salt,true,typed,clocks,options=f.stage.choices)))
    }
    fun quiz(repeat:List<String>?=null)=work {
        require(state.round?.game!=true)
        val f=filter
        val seed=Random.nextInt()
        val rows=withContext(io) {
            if(repeat!=null)repeat.mapNotNull { mind.byId[it] }
            else {
                val pool=f.pool(mind,state.marks)
                if(f.mode==Mode.CASE && pool.isNotEmpty()) {
                    val group=pool.groupBy { it.family }.values.toList().random(Random(seed)).sortedBy { it.id }
                    group.take(group.roundSize(f.count))
                } else if(f.mode==Mode.ADAPT)mind.plan(pool,f.count,seed,System.currentTimeMillis(),recall=f.recall,course=f.guided)
                else variedQuestions(pool.shuffled(Random(seed)),f.count)
            }
        }
        require(rows.isNotEmpty()){"Die Filter treffen auf keine Aufgabe zu."}
        val typed=rows.indices.filter { !rows[it].choice || f.recall }.toSet()
        commit(state.copy(round=Round(rows.map { it.id },seed,false,typed,rows.map { if(f.timer)it.seconds else 0 })))
    }
    fun endQuiz()=work { require(state.round?.game==false);commit(state.copy(round=null)) }
    fun pause(r:Round,ms:Long) {
        if(r!=state.round || busy || r.feedback || r.done)return
        val s=state.copy(round=r.copy(spent=ms))
        state=s
        viewModelScope.launch(io) {
            try {ledger.write(s)}
            catch(_:Exception){withContext(Dispatchers.Main){issue="Zeitstand konnte nicht gespeichert werden."}}
        }
    }
    fun aid(ms:Long)=work {
        val r=state.round!!
        val f=state.flight!!
        require(r.game && !r.feedback && !r.aid && f.money>=5)
        commit(state.copy(flight=f.copy(money=f.money-5),round=r.copy(aid=true,spent=ms)))
    }
    fun answer(r:Round,raw:String,picks:Set<Int>,written:Boolean,ms:Long)=work {
        if(state.round!=r || r.feedback || r.done)return@work
        val q=mind.byId.getValue(r.current!!)
        val expired=r.clock!=0 && ms>=r.clock*1000L
        val grade=if(expired)Grade(0) else evaluate(q,raw,picks)
        // Switching to text after seeing the alternatives is still recognition practice.
        val recalled=written && (!q.choice || r.index in r.typed)
        val a=withContext(io) {
            mind.record(q,grade,ms,recalled,r.aid,if(r.game)"Reise" else "Quiz",System.currentTimeMillis())
        }
        val outcome=if(r.game)state.flight!!.resolve(q,grade.correct,recalled,ms,r.index,r.correct,r.aid) else null
        val response=if(picks.isEmpty())raw else picks.sorted().joinToString(" · "){q.options[it]}
        val day=java.time.LocalDate.now().toEpochDay()
        val newDay=!expired && (raw.isNotBlank() || picks.isNotEmpty()) && day !in state.days
        val place=state.flight?.takeIf {r.game}?.locationName.orEmpty()
        val result=r.copy(record=outcome!=null && outcome.flight.score>state.high,newDay=newDay,place=place,results=r.results+grade.score,feedback=true,draft="",selected=emptyList(),writing=false,answer=response,expired=expired,
            steps=outcome?.stages.orEmpty(),spent=ms)
        commit(state.copy(flight=outcome?.flight ?: state.flight,round=result,days=if(newDay)state.days+day else state.days),a)
        if(newDay)LearningReminder.clearNotification(getApplication())
    }
    fun next()=work {
        val r=state.round!!
        require(r.feedback)
        val next=r.copy(feedback=false,record=false,newDay=false,place="",answer="",steps=emptyList(),spent=0,aid=false,expired=false)
        commit(state.copy(round=if(r.game && (next.done || state.flight!!.dead))null else next))
    }
    fun inspect(uri:Uri)=work {
        preview=null
        preview=withContext(io) {
            val data=getApplication<Application>().contentResolver.openInputStream(uri)?.use { src->
                val out=java.io.ByteArrayOutputStream()
                val buf=ByteArray(8192)
                while(true) {
                    val n=src.read(buf)
                    if(n<0)break
                    require(out.size()+n<=524288){"Datei größer als 512 KiB."}
                    out.write(buf,0,n)
                }
                out.toString("UTF-8")
            } ?: error("Datei nicht lesbar.")
            checkPackage(data)
        }
    }
    private fun checkPackage(raw:String)=parseBundle(raw,base+packs.flatMap { it.rows })
    fun inspect(raw:String)=work {preview=null;preview=withContext(io){checkPackage(raw)}}
    fun adopt()=work {
        val pending=preview!!
        withContext(io){ledger.add(pending)}
        reload()
        preview=null
        filter=Filter(Mode.OWN)
        page=1
    }
    fun toggle(pack:Pack)=work {withContext(io){ledger.toggle(pack)};reload()}
}
