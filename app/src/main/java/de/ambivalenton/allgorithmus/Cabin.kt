package de.ambivalenton.allgorithmus

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Mode(val label:String) { ADAPT("Lernbedarf"), RANDOM("Zufall"), MARKS("Gemerkt"), ERRORS("Fehler"), OWN("Import"), CASE("Fallakte") }
/** Time per question relative to the exercise's own estimate. */
enum class Pace(val title:String,val hint:String,val factor:Double) {
    OFF("Aus","Ohne Zeitlimit",0.0), CALM("Locker","Anderthalbfache Richtzeit",1.5),
    NORMAL("Normal","Richtzeit je Aufgabe",1.0), SPRINT("Sprint","Nur 70 % der Richtzeit",.7)
}
/** Mini games in a quiz round: none, now and then between the questions, or only games. */
enum class Games(val title:String,val single:MoonGame?=null) {
    OFF("Aus"), MIXED("Gemischt"), ONLY("Nur Spiele"), CODE("Codewort",MoonGame.CODE), RACK("Wortwerft",MoonGame.RACK);
    /** A round without questions. */
    val arcade get()=this==ONLY || single!=null
    /** At most this many games in such a round. A word game takes longer than the others. */
    val cap get()=if(single!=null)WORD_ROUND else GAME_ROUND
}
/** At most this many games in a round of games only. */
const val GAME_ROUND=10
/** At most this many games in a round of one word game. */
const val WORD_ROUND=5
/** Questions in a quick round: about four minutes. */
const val QUICK=7
data class Filter(val mode:Mode=Mode.ADAPT,val paper:String="",val focus:Gap?=null,val file:String="",val subjects:Set<String> = emptySet(),val topics:Set<String> = emptySet(),
    val kinds:Set<Kind> = emptySet(),val exams:Set<String> = emptySet(),val fields:Set<Int> = emptySet(),
    val levels:Set<Int> = emptySet(),val count:Int=10,val pace:Pace=Pace.OFF,val recall:Boolean=false,val visual:Boolean=false,
    val modules:Set<String> = emptySet(),val games:Games=Games.OFF) {
    val guided get()=mode==Mode.ADAPT && exams.isEmpty() && fields.isEmpty() && paper.isBlank() && subjects.isEmpty() && modules.isEmpty() &&
        topics.isEmpty() && focus==null && !visual
    /** Whole subjects and single learning modules add up, like checking a folder or a few files inside it. */
    fun area(q:Exercise)=subjects.isEmpty() && modules.isEmpty() || q.subject in subjects || q.module in modules
    /** Seconds for one exercise at this pace. Typing the answer to a choice question takes a little longer. */
    fun clock(q:Exercise,typed:Boolean)=if(pace==Pace.OFF)0 else
        (expectedSeconds(q,typed)*pace.factor).roundToInt().coerceAtLeast(10)
    /** A fresh selection that keeps the personal settings. */
    fun reset()=Filter(count=count,pace=pace,recall=recall,games=games)
    fun pool(mind:Mind,marks:Set<String>):List<Exercise> {
        val matches=(if(Kind.RUSH in kinds)mind.bank+mind.showers else mind.bank).filter { q->
            (!visual || q.exhibit!=null || q.dossier!=null) && (focus?.fits(q)!=false) &&
            area(q) && (topics.isEmpty() || q.topic in topics) &&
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

/** Achievements that unlock pilots and modules come only from learning and from the runs themselves. */
fun Unlock.met(mind:Mind,meta:Meta,days:Int):Boolean {
    val answers=mind.last.values
    if(correct>0 && answers.count { a->a.points>=100 && !a.aided && (field==0 || mind.byId[a.id]?.field==field) }<correct)return false
    if(typed>0 && answers.count { a->a.points>=100 && a.written && mind.byId[a.id]?.choice==true }<typed)return false
    return meta.wins>=wins && meta.bestSystem>=system && meta.runs>=runs && mind.last.size>=seen && days>=this.days
}
/** Learning-field stars: one per tenth, three tenths and six tenths of the field's families that are not due yet. */
fun Mind.fieldStars(now:Long):Map<Int,Int> {
    val families=bank.filter { !it.id.startsWith("local-") }.groupBy { it.field }.mapValues { (_,list)->list.map { it.family }.toSet() }
    return families.mapValues { (_,names)->
        val strong=names.count { (brain.trace(it)?.recall(now) ?: 0.0)>=Fsrs.RETENTION }.toDouble()/names.size.coerceAtLeast(1)
        when { strong>=.6->3;strong>=.3->2;strong>=.1->1;else->0 }
    }
}

class Cabin(app:Application):AndroidViewModel(app) {
    internal val ledger=Ledger(app)
    val buffs=Buffs()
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
    private val habits=app.getSharedPreferences("quiz",android.content.Context.MODE_PRIVATE)
    var filter by mutableStateOf(Filter(count=habits.getInt("count",10).coerceIn(1,50),
        pace=Pace.entries.find { it.name==habits.getString("pace","") } ?: Pace.OFF,recall=habits.getBoolean("recall",false),
        games=Games.entries.find { it.name==habits.getString("games","") } ?: Games.OFF))
    var page by mutableIntStateOf(0)
    var profilePage by mutableIntStateOf(0)
    /** Set to open the settings page from anywhere, for example from the on-board computer during a flight. */
    var settingsWanted by mutableStateOf(false)
    /** The glossary covers the screen, above the pages it is opened from. */
    var glossary by mutableStateOf(false)
    /** The subject open in the glossary, blank on the map of all galaxies, and how far the map is scrolled. Kept while the cards cover it. */
    var shelf by mutableStateOf("")
    var shelfAt=0
    /** The titles of the subjects whose cards are being learned, empty for all of them. Null while the cards are away. */
    var anki by mutableStateOf<Set<String>?>(null)
    /** The stack in play. */
    var run by mutableStateOf<Run?>(null)
        internal set
    /** The prompt kit for the project talk covers the screen, above the results. */
    var kit by mutableStateOf(false)
    /** Whose story is being told. It covers everything, the flight waits below. */
    var story by mutableStateOf<Pilot?>(null)
        private set
    /** The story has been seen before, so it can be left at once. Fixed while it is being told. */
    var storyKnown by mutableStateOf(false)
        private set
    /** The last story was cut short: the flight has to be there without any transition. */
    var storyCut by mutableStateOf(false)
        private set
    fun tellStory(pilot:Pilot) { storyKnown=PROLOGUE in state.meta.hints;storyCut=false;story=pilot }
    fun storyTold(cut:Boolean=false) { storyCut=cut;story=null;if(PROLOGUE !in state.meta.hints)hint(PROLOGUE) }
    fun openSettings() { profilePage=0;settingsWanted=true }
    /** What the results show. Counting takes a moment with a long history, so it never holds up a frame. */
    var report by mutableStateOf<Report?>(null)
        private set
    suspend fun takeStock() {
        val m=mind
        val g=goals
        val now=System.currentTimeMillis()
        report?.let { if(it.mind===m && it.goals==g && now-it.at<5*60_000L)return }
        report=withContext(Dispatchers.Default) { m.report(now,g) }
    }
    /** The statistics with the state of memory they belong to. Replaying the whole log takes a moment, so it waits until the page is opened. */
    internal var chronicle:Pair<Mind,Chronicle>?=null
        private set
    internal suspend fun recall():Chronicle {
        val m=mind
        chronicle?.let { (of,c)->if(of===m && System.currentTimeMillis()-c.now<5*60_000L)return c }
        val log=withContext(io) { ledger.log() }
        return withContext(Dispatchers.Default) { Chronicle.of(m,log,System.currentTimeMillis()) }.also { chronicle=m to it }
    }
    private var base=listOf<Exercise>()
    /** The questions of the quick rounds, per subject. */
    internal var rapid=emptyMap<String,List<Rapid>>()
        private set
    /** The word lists of the word games. */
    internal var words=Wordbook()
        private set
    val hasGame get()=base.isNotEmpty()
    private val io=Dispatchers.IO.limitedParallelism(1)
    // Declared before the first load below, which already needs it.
    private val turns=Mutex()
    val goals get()=Goals(state.meta.ap1,state.meta.ap2)
    var stars by mutableStateOf(emptyMap<Int,Int>())
        private set

    init { load() }
    override fun onCleared() {
        ledger.close()
        super.onCleared()
    }
    /** A move in the game or the quiz. While another one is still being saved, a tap does nothing. */
    private fun work(block:suspend ()->Unit) {
        if(busy)return
        busy=true
        later(block)
    }
    /** Settings, bookmarks and read hints must never get lost: they wait for their turn. */
    private fun later(block:suspend ()->Unit) {
        viewModelScope.launch {
            turns.withLock {
                busy=true
                try { block() }
                catch(e:CancellationException){throw e}
                catch(e:Exception){issue=e.message?.take(210) ?: "Vorgang fehlgeschlagen."}
                finally {busy=false}
            }
        }
    }
    fun load()=work {
        // Three independent reads of the catalogue: side by side the start takes only as long as the longest.
        coroutineScope {
            val questions=async(Dispatchers.IO) { bundled(getApplication()) }
            val rush=async(Dispatchers.IO) { showers(getApplication()) }
            val lists=async(Dispatchers.IO) { wordbook(getApplication()) }
            base=questions.await()
            rapid=rush.await()
            words=lists.await()
        }
        reload()
        val saved=withContext(io){ledger.read()}
        // Rehearsals of older versions checked every answer at once and can't be continued.
        val missing=saved.round?.let { r->r.ids.any { it !in mind.byId } || r.paper && r.given.size!=r.ids.size }==true
        val invalidPause=!hasGame || saved.parked?.ids?.any { it !in mind.byId }==true
        val lost=saved.voyage?.let { v->!hasGame || v.fight?.let { f->(f.hand+f.draw).any { it.id !in mind.byId } }==true }==true
        val voyage=if(lost || (missing && saved.round?.game==true && saved.voyage?.fight?.active!=-1))null else saved.voyage?.mended()
        // An open card belongs to its flight. Without the flight nothing could take the answer.
        state=saved.copy(round=saved.round?.takeUnless { missing || it.game && voyage==null },
            parked=saved.parked?.takeUnless { invalidPause || voyage==null },voyage=voyage)
        if(state.round?.game==false || state.parked!=null)page=1
        ready=true
    }
    private suspend fun reload() {
        val (all,brain)=withContext(io) {
            val all=ledger.packs(base)
            val rows=base+all.filter { it.active }.flatMap { it.rows }
            val enabled=rows.mapTo(hashSetOf()) { it.id }
            val log=ledger.log().filter { it.id in enabled }
            val attempts=log.takeLast(4096)
            val archive=if(log.size>attempts.size)log.associateBy {it.id} else emptyMap()
            all to Mind(rows,attempts,archive,log,rapid.keys.sorted().map(::shower))
        }
        packs=all
        mind=brain
        stars=withContext(io){brain.fieldStars(System.currentTimeMillis())}
    }
    /** Records reached by a run flow into the persistent meta progress. */
    private fun progress(meta:Meta,v:Voyage?):Meta {
        if(v==null)return meta
        val s=v.stats
        var m=meta.copy(bestSystem=max(meta.bestSystem,v.system),modules=meta.modules+v.discovered+v.modules.map { it.key },
            editions=meta.editions+v.modules.filter { it.edition!=Edition.NONE }.map { it.edition.name },
            bestStreak=max(meta.bestStreak,s.bestStreak),endless=if(v.mode!=Tour.TRIAL)max(meta.endless,v.system) else meta.endless)
        if(s.bestGain>m.bestIgnition)m=m.copy(bestIgnition=s.bestGain,bestNote=s.bestNote)
        v.outcome?.takeIf { it.won && it.rival>=0 }?.let { m=m.copy(rivals=m.rivals+it.rival) }
        // The result belongs to the day whose seed was flown, even if the flight ends after midnight.
        val day=java.time.Instant.ofEpochMilli(v.started).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        if(v.mode==Tour.DAILY)m=m.copy(daily=(m.daily+(day to max(m.daily[day] ?: 0.0,v.score)))
            .entries.sortedBy { it.key }.takeLast(60).associate { it.key to it.value })
        return m
    }
    private suspend fun commit(s:Save,attempts:List<Attempt> = emptyList()) {
        val before=mind
        val v=s.voyage
        val updated=s.copy(ranking=v?.let {ranked(s.ranking,it,System.currentTimeMillis())} ?: s.ranking,
            high=maxOf(s.high,v?.let { thrust(it.score) } ?: s.high),meta=progress(s.meta,v))
        val after=withContext(io) {
            val brain=attempts.fold(before) { m,a->m.after(a) }
            ledger.write(updated,attempts)
            brain
        }
        mind=after
        state=updated
    }
    fun opt(calm:Boolean=state.calm,look:Look=state.look)=later {commit(state.copy(calm=calm,look=look))}
    fun meta(change:(Meta)->Meta)=later {
        val next=change(state.meta)
        if(next!=state.meta)commit(state.copy(meta=next))
    }
    /** Keeps what is typed in the prompt kit. */
    fun keepTalk(project:Project,setup:TalkSetup)=meta { it.copy(project=project,talk=setup) }
    fun hint(key:String)=meta { it.copy(hints=it.hints+key) }
    fun mark(id:String)=later {commit(state.copy(marks=if(id in state.marks)state.marks-id else state.marks+id))}
    fun pilotOpen(p:Pilot)=p.unlock?.met(mind,state.meta,state.days.size) ?: true
    fun lockedModules()=catalog.filter { d->d.unlock?.met(mind,state.meta,state.days.size)==false }.map { it.key }.toSet()

    // ---- Game -------------------------------------------------------------------------------
    /** The difficulty adapts in the background (ease), so there are no stages to pick. */
    fun launch(pilot:Pilot,mode:Tour)=work {
        // Start the film immediately. Saving the trip still owns the same turn as before,
        // so even an immediate skip cannot race the write of the first-flight marker.
        tellStory(pilot)
        try {
            val locked=lockedModules()
            val started=System.currentTimeMillis()
            val ease=state.meta.ease
            val v=withContext(Dispatchers.Default) {
                val today=java.time.Instant.ofEpochMilli(started).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
                val seed=when(mode){Tour.DAILY->today.toInt()*7919+2027;Tour.TRIAL->1843;else->Random.nextInt()}
                val trip=voyage(seed,pilot,mode,locked,started)
                // Fill the system cache off the UI thread, ready for a quick skip.
                starSystem(seed,trip.system)
                if(mode==Tour.ENDLESS)trip.copy(ease=ease) else trip
            }
            commit(state.copy(voyage=v,round=null,meta=state.meta.copy(runs=state.meta.runs+1)))
        } catch(e:Exception) {
            storyCut=true
            story=null
            throw e
        }
    }
    private suspend fun change(transform:(Voyage)->Voyage) {
        val v=state.voyage ?: error("Keine Reise aktiv.")
        commit(state.copy(voyage=transform(v)))
    }
    // Plan off the UI thread, once per selection. Keep the shown goal and the actual deal together.
    private data class Landing(val start:Voyage,val course:Mind,val goals:Goals,val next:Voyage)
    private var landing:Landing?=null
    private suspend fun prepare(v:Voyage):Voyage {
        val course=mind
        val plan=goals
        return withContext(io) {
            val cached=landing
            if(cached!=null && cached.start==v && cached.course===course && cached.goals==plan)cached.next
            else v.enter(course,System.currentTimeMillis(),plan).also { landing=Landing(v,course,plan,it) }
        }
    }
    suspend fun landingGoal(base:Voyage,site:Int):Double? {
        if(!hasGame || base.pack!=null || base.phase !in listOf(Phase.MAP,Phase.ORBIT) || base.orbit?.landed==true)return null
        val dest=if(base.phase==Phase.MAP && site>=0 && base.stop<2 && site!=base.site)base.select(site) else base
        val v=if(dest.phase==Phase.MAP && dest.stop<2 && dest.orbits(dest.body()))dest.approach(dest.body().index) else dest
        return prepare(v).fight?.target
    }
    /** Lands on body [site] (or, at the centre, challenges the chosen star). */
    fun enter(site:Int=-1)=work {
        val base=state.voyage!!
        val v=if(site>=0 && base.stop<2 && base.site!=site)base.select(site) else base
        val next=prepare(v)
        require(next.fight!!.hand.isNotEmpty()){"Der Fragenkatalog fehlt."}
        commit(state.copy(voyage=next))
    }
    /** Places a prepared run on the table. Used by tests and for restoring a shared seed. */
    internal fun travel(v:Voyage)=work { commit(state.copy(voyage=v,round=null,parked=null)) }
    fun select(index:Int)=work { change { it.select(index) } }
    fun bet(stake:Int)=work { change { it.bet(stake) } }
    fun swap(uid:Int)=work { change { it.swap(uid) } }
    fun moveModule(from:Int,to:Int)=work { change { it.move(from,to) } }
    fun weigh(uid:Int,format:Format)=work { change { it.weigh(uid,format) } }
    fun sell(uid:Int)=work { change { it.sell(uid) } }
    fun use(slot:Int,target:Int)=work { change { it.use(slot,target,mind,System.currentTimeMillis()) } }
    fun discard(slot:Int)=work { change { it.discard(slot) } }
    fun play(uid:Int)=work {
        val v=state.voyage!!.play(uid)
        val card=v.fight!!.activeCard!!
        val seed=v.seed xor (v.fights*7919) xor card.uid
        val q=mind.byId.getValue(card.id).dealt(Random(seed))
        val p=mind.brain.forecast(q,System.currentTimeMillis(),card.format.typed).mix
        val typed=if(q.writes(card.format.typed))setOf(0) else emptySet()
        val clock=v.clockFor(q)
        commit(state.copy(voyage=v,round=Round(listOf(q.id),seed,true,typed,listOf(clock),options=if(p<.45 && v.pilot!=Pilot.PIXEL)3 else 4,
            aid=card.aided,place=v.destination())))
    }
    fun proceed()=work { change { it.proceed() } }
    /** Every moon plays its own game on its own screen: the route only sets the course. */
    fun route(viaMoon:Boolean,index:Int=0)=work { change { it.chooseRoute(viaMoon,index) } }
    /** Flies to planet [index]: into its orbit if it has moons, otherwise straight down to the landing. */
    fun approach(index:Int) {
        val b=state.voyage?.here?.bodies?.getOrNull(index)
        if(b!=null && state.voyage!!.orbits(b))work { change { it.approach(index) } } else enter(index)
    }
    fun visitMoon(index:Int)=work { change { it.visitMoon(index) } }
    fun leaveOrbit()=work { change { it.leaveOrbit() } }
    /** The end of a moon game: [score] counts the right answers of a lightning round. */
    fun moonResult(success:Boolean,score:Int=-1)=work { change { it.moonDone(success,score) } }
    fun buy(index:Int,build:Boolean=false,targetUid:Int?=null)=work { change { it.buy(index,build,targetUid) } }
    fun reroll()=work { change { it.reroll() } }
    fun pick(choice:Int)=work { change { it.pick(choice) } }
    fun skipPack()=work { change { it.skipPack() } }
    fun leaveShop()=work { change { it.leave() } }
    /** Closes the summary of a finished run. Passing the board in system 8 counts as a win. */
    fun endRun()=work {
        val v=state.voyage
        var meta=state.meta
        if(v!=null && v.over) {
            val win=v.stats.exams>=2
            if(win && v.mode!=Tour.DAILY && v.mode!=Tour.TRIAL)meta=meta.copy(wins=meta.wins+1)
        }
        // The difficulty carries over to the next endless flight, so it keeps adapting game by game.
        if(v!=null && v.mode==Tour.ENDLESS)meta=meta.copy(ease=v.ease)
        commit(state.copy(voyage=null,round=null,parked=null,meta=meta))
        page=0
    }
    fun retire()=work {
        val v=state.voyage
        if(v==null || v.over){commit(state.copy(voyage=null,round=null,parked=null,meta=if(v?.mode==Tour.ENDLESS)state.meta.copy(ease=v.ease) else state.meta));page=0;return@work}
        commit(state.copy(voyage=v.copy(phase=Phase.OVER,finale=Finale(false,v.system,v.stop),fight=null,shop=null,pack=null),round=null,parked=null))
        page=0
    }
    fun park(r:Round,ms:Long,value:String,picks:List<Int>,writing:Boolean)=work {
        if(state.round!=r || !r.game)return@work
        val paused=if(r.feedback || r.rating)r else r.copy(spent=ms,draft=value,selected=picks,writing=writing)
        commit(state.copy(round=null,parked=paused))
        page=1
    }
    fun resumeTrip() {
        val parked=state.parked
        if(parked==null)page=0
        else work {commit(state.copy(round=parked,parked=null));page=0}
    }

    // ---- Quiz -------------------------------------------------------------------------------
    fun quiz(repeat:List<String>?=null)=work {
        require(state.round?.game!=true)
        val f=filter
        val seed=Random.nextInt()
        val chosen=Subject.entries.filter { it.title in f.subjects }
        if(repeat==null && f.games.arcade) {
            val games=quizGames(chosen,minOf(f.count,f.games.cap),seed,ramp=true,single=f.games.single)
            commit(state.copy(round=Round(emptyList(),seed,false,emptySet(),emptyList(),games=games,breaks=games.map { 0 },label=f.games.single?.title ?: "Minispiele")))
            return@work
        }
        val rows=withContext(io) {
            if(repeat!=null)repeat.mapNotNull { mind.byId[it] }
            else {
                val all=f.pool(mind,state.marks)
                val showers=all.filter { it.kind==Kind.RUSH }.shuffled(Random(seed))
                val pool=all-showers.toSet()
                // Next to other questions about every fifth place is a quick round.
                if(showers.isNotEmpty()) {
                    val n=if(pool.isEmpty())min(f.count,showers.size) else min((f.count/5).coerceAtLeast(1),showers.size)
                    val others=if(pool.isEmpty() || f.count<=n)emptyList() else Dealer(pool).deal(f.count-n,Random(seed))
                    (others+showers.take(n)).shuffled(Random(seed))
                } else if(f.mode==Mode.CASE && pool.isNotEmpty()) {
                    val group=pool.groupBy { it.family }.values.toList().random(Random(seed)).sortedBy { it.id }
                    group.take(group.roundSize(f.count))
                } else if(f.mode==Mode.ADAPT) {
                    val now=System.currentTimeMillis()
                    Dealer(pool).deal(f.count,Random(seed)) { free,n->mind.plan(free,n,seed,now,recall=f.recall,course=f.guided,goals=goals) }
                } else Dealer(pool).deal(f.count,Random(seed))
            }
        }
        require(rows.isNotEmpty()){"Dazu gibt es keine Fragen."}
        val dice=Random(seed)
        val dealt=rows.map { it.dealt(dice) }
        val typed=rows.indices.filter { rows[it].writes(f.recall) }.toSet()
        // Mixed: about one game after every four questions, never before the first one.
        val many=maxOf(1,rows.size/4)
        val breaks=if(repeat==null && f.games==Games.MIXED && rows.size>=2)(1..many).map { k->k*rows.size/(many+1) }.filter { it>0 }.distinct()
            else emptyList()
        commit(state.copy(round=Round(dealt.map { it.id },seed,false,typed,dealt.mapIndexed { i,q->f.clock(q,i in typed) },
            label=if(repeat!=null)"Wiederholung" else "",games=quizGames(chosen,breaks.size,seed,ramp=false),breaks=breaks)))
    }
    /** The quick round shown on the quiz page, so the start button plays exactly what the card promised. */
    fun quickPlan(now:Long)=mind.quick(mind.bank.filter { it.dossier==null },QUICK,quickSeed(),now,filter.recall,goals)
    private fun quickSeed()=mind.history.size*7919+(System.currentTimeMillis()/DAY).toInt()
    /** One tap: a short round on the learner's weak spots with the remembered pace and answer form. */
    fun quick(ids:List<String>)=work {
        require(state.round?.game!=true)
        val f=filter
        val rows=ids.mapNotNull { mind.byId[it]?.dealt(Random) }
        require(rows.isNotEmpty()){"Noch keine Aufgaben verfügbar."}
        val typed=rows.indices.filter { rows[it].writes(f.recall) }.toSet()
        commit(state.copy(round=Round(rows.map { it.id },Random.nextInt(),false,typed,rows.mapIndexed { i,q->f.clock(q,i in typed) },
            label="Blitzrunde")))
    }
    /** Settings act at once. Count, pace and answer form are remembered for the next start. */
    fun tune(f:Filter) {
        filter=f
        habits.edit().putInt("count",f.count).putString("pace",f.pace.name).putBoolean("recall",f.recall).putString("games",f.games.name).apply()
    }
    /** Exam rehearsal: a balanced paper with the real duration. Nothing is checked before it is handed in. */
    fun rehearse(area:Rehearsal)=work {
        require(state.round?.game!=true)
        val seed=Random.nextInt()
        val rows=withContext(io) { mind.paper(area,seed) }
        require(rows.isNotEmpty()){"Für diesen Prüfungsbereich fehlen Aufgaben."}
        commit(state.copy(round=Round(rows.map { it.id },seed,false,rows.indices.filter { !rows[it].choice }.toSet(),rows.map { 0 },
            budget=area.minutes*60_000L,exam=area.title,given=rows.map { "" },times=rows.map { 0L })))
    }
    /** Books the answer of the open exam task and turns to task [to]. */
    fun turn(r:Round,answer:String,ms:Long,to:Int)=work {
        if(state.round!=r || !r.paper || r.handed)return@work
        commit(state.copy(round=r.jot(answer,ms).copy(at=to.coerceIn(r.ids.indices))))
    }
    /** The clock of an exam stops with the app; the answer so far is kept. */
    fun rest(r:Round,answer:String,ms:Long) {
        if(r!=state.round || busy || !r.paper || r.handed)return
        val s=state.copy(round=r.jot(answer,ms))
        state=s
        keep(s)
    }
    /** Hands the paper in: everything is checked at once, open answers wait for the learner's own rating. */
    fun handIn(r:Round,answer:String,ms:Long)=work {
        if(state.round!=r || !r.paper || r.handed)return@work
        val sheet=r.jot(answer,ms)
        val now=System.currentTimeMillis()
        val log=ArrayList<Attempt>()
        val results=withContext(io) {
            var m=mind
            sheet.ids.mapIndexed { i,id->
                val q=m.byId.getValue(id)
                val raw=sheet.given[i]
                val time=sheet.times[i]
                // A task nobody looked at says nothing about memory. It only costs points.
                if(raw.isBlank() && time<GLANCE)return@mapIndexed 0
                if(raw.isNotBlank() && q.open)return@mapIndexed -1
                val picks=raw.picked()
                val g=if(raw.isBlank())Grade(0) else evaluate(q,if(picks.isEmpty())raw else "",picks)
                val a=m.record(q,g,time,!q.choice,false,"Probe",now+i,0,m.mixup(q,picks))
                m=m.after(a)
                log+=a
                g.score
            }
        }
        val day=java.time.LocalDate.now().toEpochDay()
        val done=sheet.copy(results=results)
        commit(state.copy(round=done,days=if(day in state.days || done.given.all { it.isBlank() })state.days else state.days+day,meta=state.meta.filed(done,mind,now)),log)
        LearningReminder.clearNotification(getApplication())
    }
    /** Deals a stack for [subjects]. One that is still being played stays as it is. */
    fun deal(subjects:Set<String>)=later {
        if(run?.let { it.subjects==subjects && !it.done && !it.filed }==true)return@later
        file()
        val now=System.currentTimeMillis()
        val m=mind
        val size=deckSize(m.deckInput(state.meta,state.days,java.time.LocalDate.now().toEpochDay()))
        val picks=withContext(Dispatchers.Default) { m.deal(subjects,size,now,goals,Random.nextInt()) }
        require(picks.isNotEmpty()){"Dazu gibt es keine Karten."}
        run=Run(picks,size,subjects)
    }
    /** The verdict on the top card. The next card lies open at once, the answer is booked in order behind it. */
    fun swipe(known:Boolean,turned:Boolean,ms:Long) {
        val r=run ?: return
        val card=r.top ?: return
        val now=System.currentTimeMillis()
        val next=r.swipe(known,ms)
        run=next.copy(filed=next.done)
        later {
            val a=withContext(io) { mind.card(card.q,known,turned,ms,r.again,now,card.reverse) }
            val day=java.time.LocalDate.now().toEpochDay()
            val newDay=day !in state.days
            commit(state.copy(days=if(newDay)state.days+day else state.days,meta=if(next.done)state.meta.filed(next.log(now)) else state.meta),listOf(a))
            if(newDay)LearningReminder.clearNotification(getApplication())
        }
    }
    /** Puts the cards away. A stack that was begun but not finished is remembered as such; the next time a new one is dealt. */
    fun putAway()=later { file() }
    private suspend fun file() {
        val r=run ?: return
        if(r.filed)return
        run=r.copy(filed=true)
        if(r.seen>0)commit(state.copy(meta=state.meta.filed(r.log(System.currentTimeMillis()))))
    }
    /** A mini game of the quiz has ended; it counts for the round only, not for the learning profile. */
    fun gameDone(success:Boolean)=work {
        val r=state.round!!
        require(!r.game && r.gameDue)
        commit(state.copy(round=r.copy(played=r.played+1,won=r.won+if(success)1 else 0)))
    }
    fun endQuiz()=work { require(state.round?.game==false);commit(state.copy(round=null)) }
    fun pause(r:Round,ms:Long) {
        if(r!=state.round || busy || r.feedback || r.done)return
        val s=state.copy(round=r.copy(spent=ms))
        state=s
        keep(s)
    }
    private fun keep(s:Save) {
        viewModelScope.launch(io) {
            try {ledger.write(s)}
            catch(_:Exception){withContext(Dispatchers.Main){issue="Zeitstand konnte nicht gespeichert werden."}}
        }
    }
    /** A tip halves the card's energy in the game and costs three sparks. */
    fun aid(ms:Long)=work {
        val r=state.round!!
        val v=state.voyage
        require(!r.feedback && !r.aid)
        if(r.game) {
            require(v!=null && v.funds>=3){"Ein Tipp kostet 3 Funken."}
            val f=v.fight!!
            commit(state.copy(voyage=v.copy(funds=v.funds-3,fight=f.copy(hand=f.hand.map { if(it.uid==f.active)it.copy(aided=true) else it })),
                round=r.copy(aid=true,spent=ms)))
        } else commit(state.copy(round=r.copy(aid=true,spent=ms)))
    }
    fun answer(r:Round,raw:String,picks:Set<Int>,written:Boolean,ms:Long,certainty:Int=0)=work {
        if(state.round!=r || r.feedback || r.done || r.rating)return@work
        val q=mind.byId.getValue(r.current!!)
        val expired=r.clock!=0 && ms>=r.clock*1000L
        val skipped=certainty==0 && raw.isBlank() && picks.isEmpty()
        val grade=if(expired)Grade(0) else evaluate(q,raw,picks)
        // Open answers: the keyword match is only a suggestion until the learner rates the answer.
        if(q.open && !expired && !skipped) {
            commit(state.copy(round=r.copy(pending=grade.score,answer=raw,certainty=certainty,spent=ms,draft=raw)))
            return@work
        }
        finish(r,q,grade,raw,picks,written,ms,certainty,expired)
    }
    /**
     * The result of a quick round. More right than wrong answers count as solved. It never enters the learning
     * profile, because a guess between two answers says little about a single concept.
     */
    fun shower(r:Round,result:Shower)=work {
        if(state.round!=r || r.feedback || r.done)return@work
        val q=mind.byId.getValue(r.current!!)
        val score=if(result.solved)100 else 0
        val now=state.voyage
        val v=if(r.game && now!=null)now.showered(result.hits).resolve(q,score) else now
        val day=java.time.LocalDate.now().toEpochDay()
        val newDay=result.hits+result.missed.size>0 && day !in state.days
        val ms=result.seconds*1000L
        commit(state.copy(voyage=v,days=if(newDay)state.days+day else state.days,
            // Only rounds of the usual length count for the record.
            meta=if(result.seconds==RUSH_SECONDS && result.hits>state.meta.bestRush)state.meta.copy(bestRush=result.hits) else state.meta,
            round=r.copy(record=v!=null && r.game && thrust(v.score)>state.high,newDay=newDay,results=r.results+score,feedback=true,
                answer=result.encode(),spent=ms,elapsed=r.elapsed+ms)))
        if(newDay)LearningReminder.clearNotification(getApplication())
    }
    fun rate(points:Int)=work {
        val r=state.round ?: return@work
        if(r.paper){ rateSheet(r,points);return@work }
        if(!r.rating)return@work
        val q=mind.byId.getValue(r.current!!)
        finish(r.copy(pending=-1),q,Grade(points,evaluate(q,r.answer).missing),r.answer,emptySet(),true,r.spent,r.certainty,false)
    }
    /** The learner rates the open answers of a handed-in paper one after the other. */
    private suspend fun rateSheet(r:Round,points:Int) {
        val i=r.unrated
        if(i<0)return
        val q=mind.byId.getValue(r.ids[i])
        val now=System.currentTimeMillis()
        val a=withContext(io) { mind.record(q,Grade(points,evaluate(q,r.given[i]).missing),r.times[i],true,false,"Probe",now) }
        val done=r.copy(results=r.results.mapIndexed { k,x->if(k==i)points else x })
        commit(state.copy(round=done,meta=state.meta.filed(done,mind,now)),listOf(a))
    }
    private suspend fun finish(r:Round,q:Exercise,grade:Grade,raw:String,picks:Set<Int>,written:Boolean,ms:Long,certainty:Int,expired:Boolean) {
        // Switching to text after seeing the alternatives is still recognition practice.
        val recalled=written && (!q.choice || r.index in r.typed)
        val now=System.currentTimeMillis()
        val skipped=!expired && raw.isBlank() && picks.isEmpty()
        // Whoever read the explanation first has not remembered the answer: that is no proof of knowledge.
        val helped=r.aid || r.game && state.voyage?.fight?.activeCard?.peek==true
        // With only one wrong option left a right answer proves less, so the question returns earlier.
        val halved=r.game && state.voyage?.hides(q,choicesFor(q,r.seed,r.options)).orEmpty().isNotEmpty()
        val a=withContext(io) {
            mind.record(q,grade,ms,recalled,helped,if(r.game)"Reise" else "Quiz",now,if(skipped)0 else certainty,
                mind.mixup(q,picks),picks.isNotEmpty() && halved)
        }
        var v=state.voyage
        if(r.game && v!=null) {
            val lf=stars[q.field] ?: 0
            v=v.resolve(q,if(expired)0 else grade.score,skipped,a.mix,lf,written)
        }
        val response=if(picks.isEmpty())raw else picks.sorted().joinToString(" · "){q.options[it]}
        val day=java.time.LocalDate.now().toEpochDay()
        val newDay=!expired && (raw.isNotBlank() || picks.isNotEmpty()) && day !in state.days
        val record=v!=null && r.game && thrust(v.score)>state.high
        val result=r.copy(record=record,newDay=newDay,results=r.results+grade.score,feedback=true,draft="",selected=emptyList(),writing=false,
            answer=response,expired=expired,spent=ms,certainty=certainty,pending=-1,elapsed=r.elapsed+ms)
        commit(state.copy(voyage=v,round=result,days=if(newDay)state.days+day else state.days),listOf(a))
        if(newDay)LearningReminder.clearNotification(getApplication())
    }
    fun next()=work {
        val r=state.round!!
        require(r.feedback)
        val next=relearn(r).copy(feedback=false,record=false,newDay=false,answer="",spent=0,aid=false,expired=false,certainty=0)
        commit(state.copy(round=if(r.game)null else next))
    }
    /**
     * Successive relearning: a missed exercise returns once at the end of a quiz round, after the
     * explanation was read, a calculation with other numbers. The repeat counts as practice but does not move the memory model.
     */
    fun relearns(r:Round)=r.feedback && relearn(r)!==r
    private fun relearn(r:Round):Round {
        val i=r.index
        val id=r.ids[i]
        val q=mind.byId[id]
        val first=r.ids.indexOfFirst { it.task==id.task }==i
        val again=!r.game && q!=null && !q.open && q.kind!=Kind.RUSH && r.results.last()<100 && first && r.extra<3 &&
            r.ids.drop(i+1).none { it.task==id.task }
        if(!again)return r
        val other=id.substringAfter('#',"").toIntOrNull()?.let { mind.byId["${id.task}#${it+1}"]?.id } ?: id
        return r.copy(ids=r.ids+other,clocks=r.clocks+r.clock,typed=if(i in r.typed)r.typed+r.ids.size else r.typed,extra=r.extra+1)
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
