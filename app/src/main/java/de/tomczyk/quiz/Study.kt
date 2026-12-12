package de.tomczyk.quiz

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import androidx.core.content.edit
import java.io.IOException
import java.security.GeneralSecurityException

enum class Page(val title: String) {
    HOME("Lernen"), BANK("Fragen"), STATS("Verlauf"), SETTINGS("Einstellungen"),
    BUILDER("Runde planen"), PLAY("Training"), SERVER("Homelab"), SURF("Wellenritt"), ATLAS("Atlas"), VOYAGE("Endlos")
}

class Study(private val app: Application) : AndroidViewModel(app) {
    private val catalog = Catalog(app)
    private val key = ConnectionStore(app)
    private val config = app.getSharedPreferences("prefs",0)
    var theme by mutableStateOf(config.getString("theme","System") ?: "System")
        private set
    var focus by mutableStateOf<String?>(null)
        private set
    var sampleIncluded by mutableStateOf(false)
        private set
    var detached by mutableStateOf(catalog.detached)
        private set
    var connected by mutableStateOf(key.origin())
        private set
    var page by mutableStateOf(Page.HOME)
        private set
    var state by mutableStateOf(LearningState())
        private set
    var loading by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var note by mutableStateOf<String?>(null)
    var filter by mutableStateOf(Filter())
    var proposed by mutableStateOf<Round?>(null)
    var plan by mutableStateOf<Plan?>(null)
    var now by mutableLongStateOf(System.currentTimeMillis())
        private set



    fun tick() { now = System.currentTimeMillis() }
    fun appearance(value: String) {
        config.edit { putString("theme",value) }
        theme = value
    }
    fun priority(value: String?) {
        config.edit { putString("focus-" + state.scope,value) }
        focus = value
    }
    fun go(target: Page) {
        if (!busy) { tick(); page = target }
    }
    fun back() {
        go(if (page == Page.SERVER) Page.SETTINGS else Page.HOME)
    }
    fun builder(subject: String? = null, mode: Mode = Mode.PRACTICE) {
        filter = Filter(subject=subject, mode=mode)
        go(Page.BUILDER)
    }

    private fun work(task: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try { task() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                note = when (e) {
                    is Problem -> e.message
                    is IOException -> "Verbindung oder Datei nicht erreichbar. Prüfe Tailscale und den Speicherplatz."
                    is GeneralSecurityException -> "Der Schlüssel konnte nicht gelesen werden. Verbinde das Gateway erneut."
                    is SQLiteException -> "Datenbankfehler. Prüfe den Speicherplatz und die Datenquelle."
                    else -> "Das Paket ist leer, beschädigt oder inkompatibel. Bitte prüfe die Quelle."
                }
                if (loading) page = Page.SETTINGS
            } finally { busy = false; loading = false; tick() }
        }
    }

    private suspend fun refresh(cards: List<Card>) {
        state = withContext(Dispatchers.IO) {
            catalog.active?.let { Progress(app,it).use { db -> db.state(cards) } } ?: LearningState()
        }
        sampleIncluded = catalog.bundled
        connected = key.origin()
        detached = catalog.detached
        focus = config.getString("focus-" + state.scope,null)?.takeIf { value -> cards.any { it.subject == value } }
    }
    fun load() = work { refresh(withContext(Dispatchers.IO) { catalog.open() }) }
    private fun change(target: Page = page, edit: Progress.() -> Unit) = work {
        val old = state
        state = withContext(Dispatchers.IO) {
            Progress(app,requireNotNull(old.scope)).use { db ->
                db.edit()
                db.state(old.cards)
            }
        }
        page = target
    }

    fun start(pool: List<Card> = state.cards, count: Int = 10, mode: Mode = Mode.PRACTICE) {
        if (busy) return
        val cards = select(pool,count,state.memory,System.currentTimeMillis(),focus)
        if (cards.isEmpty()) { note = "Für diese Auswahl gibt es keine Fragen."; return }
        val run = Round(uid(),mode,cards)
        if (state.round?.finished == false) proposed = run else beginRound(run)
    }
    fun beginRound(run: Round) {
        proposed = null
        change(Page.PLAY) { begin(run) }
    }
    fun mark(c: Card) = change { star(c.id,c.id !in state.stars) }
    fun submit(key: String, text: String, choices: Set<Int>, confidence: Int, selfScore: Int? = null) {
        val round = state.round ?: return
        val card = round.current ?: return
        if (state.checked != null || card.key != key || busy) return
        val self = round.mode == Mode.FLASH || card.format == Format.REVIEW ||
            (card.format == Format.TEXT && round.mode == Mode.PRACTICE && selfScore!=null)
        val g = when {
            self && selfScore in listOf(0,50,100) -> Grade(requireNotNull(selfScore))
            self -> return
            else -> grade(card,text,choices)
        }
        val attempt = Attempt(uid(),card.key,System.currentTimeMillis(),g.score,confidence,
            card.answerText(text,choices),g.missing,
            interval(state.memory[card.key]?.last,g.score,confidence),round.id,self)
        change { submit(round,attempt,round.mode == Mode.EXAM || self) }
    }
    fun advance() {
        val round = state.round ?: return
        if (state.checked != null) change { next(round) }
    }
    var pilot by mutableStateOf(Pilot.entries.firstOrNull { it.name==config.getString("pilot","") } ?: Pilot.FINN)
        private set
    var targetBoss by mutableStateOf(Boss.entries.firstOrNull { it.name==config.getString("boss","") })
        private set
    var atlasTab by mutableIntStateOf(0)
    var showGhost by mutableStateOf(config.getBoolean("ghost",true))
        private set
    var hardcore by mutableStateOf(config.getBoolean("hardcore",false))
        private set
    fun setRecall(active: Boolean) {
        config.edit { putBoolean("hardcore",active) }
        hardcore=active
    }
    var calm by mutableStateOf(config.getBoolean("calm",false))
        private set
    init { load() }
    fun choosePilot(value: Pilot) { pilot=value; config.edit { putString("pilot",value.name) } }
    fun chooseBoss(value: Boss?) { targetBoss=value; config.edit { putString("boss",value?.name) } }
    fun showPace(value: Boolean) { showGhost=value; config.edit { putBoolean("ghost",value) } }
    fun calmSea(value: Boolean) { calm=value; config.edit { putBoolean("calm",value) } }
    fun atlas(index: Int) { atlasTab=index; go(Page.ATLAS) }

    // One small write per action. The deck, stats and history need no round-trip through SQLite.
    private fun gameEdit(target: Page=page, edit: Progress.(LearningState) -> LearningState) = work {
        val old=state
        state=withContext(Dispatchers.IO) {
            Progress(app,requireNotNull(old.scope)).use { db -> db.edit(old) }
        }
        page=target
    }
    val nextBoss: Boss get() {
        targetBoss?.let { return it }
        val book=state.book
        // Cycle through the five seas and avoid an immediate repeat where possible.
        val next=Boss.entries.indices.map { Boss.entries[(it+book.runs)%Boss.entries.size] }
        return next.firstOrNull { it !in book.beaten && it!=book.ride?.boss } ?: next.first()
    }
    fun surf() {
        val old=state.book.ride
        if(old!=null && old.phase!=Phase.RESULT) { go(Page.SURF); return }
        if(state.cards.count { it.format in formatsForRide }<12) {
            note="Für den Wellenritt brauchst du zwölf eindeutig bewertbare Fragen."
            return
        }
        val enemy=nextBoss
        val captain=pilot
        val fav=focus
        gameEdit(Page.SURF) { s ->
            val ride=Ride(uid(),course(s,System.currentTimeMillis(),fav,boss=enemy),0,emptyList(),
                emptyList(),s.book.best,captain,enemy,ghost=s.book.ghost)
            launchRide(ride)
            s.copy(book=s.book.copy(ride=ride))
        }
    }
    fun surfAnswer(ride: Ride, text: String, selected: Set<Int>) {
        if(busy || state.book.ride!=ride || ride.phase!=Phase.QUESTION)return
        val card=ride.cards[ride.index]
        val score=grade(card,text,selected).score
        gameEdit { s ->
            val a=Attempt(uid(),card.key,System.currentTimeMillis(),score,-1,card.answerText(text,selected),
                emptyList(),interval(s.history.lastOrNull { it.key==card.key },score,1),ride.id)
            rideAnswer(ride,a)
            val updated=ride.copy(attempts=ride.attempts+a)
            s.copy(history=s.history+a,pending=s.pending+if(s.sample)0 else 1,
                book=if(ride.index==11)logbook(updated) else s.book.copy(ride=updated))
        }
    }
    fun nextWave(ride: Ride) {
        if(ride==state.book.ride && ride.phase==Phase.FEEDBACK) gameEdit { s ->
            advanceRide(ride)
            s.copy(book=s.book.copy(ride=ride.copy(index=ride.index+1)))
        }
    }
    fun choose(ride: Ride,power: Power) {
        if(ride==state.book.ride && power in ride.nextChoices) gameEdit { s ->
            takePower(ride,power)
            s.copy(book=s.book.copy(ride=ride.copy(picks=ride.picks+power),seen=s.book.seen+power))
        }
    }
    fun shuffle(ride: Ride) {
        if(ride==state.book.ride && ride.phase==Phase.DRAFT && ride.redrawAt==0) gameEdit { s ->
            redraw(ride)
            s.copy(book=s.book.copy(ride=ride.copy(redrawAt=ride.index)))
        }
    }
    fun voyage(restart:Boolean=false) {
        if (!restart && state.trip.active!=null) { go(Page.VOYAGE); return }
        if(state.cards.count { it.format in formatsForRide }<3) {
            note="Für den Endlosmodus brauchst du mindestens drei bewertbare Fragen."
            return
        }
        val captain=pilot
        gameEdit(Page.VOYAGE) { s ->
            val trip=Voyage(kotlin.random.Random.nextInt(),captain,
                numbers=s.cards.count { it.format==Format.NUMBER }>=3,essays=s.cards.any { it.format==Format.TEXT })
            checkpoint(s,trip)
        }
    }
    fun route(v:Voyage,path:Route) {
        if(v!=state.trip.active || v.step!=Stop.MAP || path !in v.paths)return
        val fav=focus
        gameEdit { s -> checkpoint(s,v.enter(path,s,System.currentTimeMillis(),fav)) }
    }
    fun collect(v:Voyage,item:Charm?) {
        if(v!=state.trip.active || v.step !in listOf(Stop.SHOP,Stop.REWARD))return
        gameEdit { s -> checkpoint(s,v.pick(item)) }
    }
    fun sail(v:Voyage) {
        if(v!=state.trip.active || v.step!=Stop.FEEDBACK)return
        gameEdit { s -> checkpoint(s,v.advance()) }
    }
    fun solve(v:Voyage,text:String,choices:Set<Int>) {
        if(v!=state.trip.active || v.step!=Stop.QUESTION || busy)return
        val lock=v.locked || hardcore
        gameEdit { s ->
            val cards=v.keys.map(s.byKey::getValue)
            val card=cards[v.index]
            require(!lock || choices.isEmpty())
            val response=card.answerText(text,choices)
            val essay=card.format==Format.TEXT
            val g=grade(card,text,choices)
            val next=v.answer(cards,g.score==100,choices.isEmpty(),response)
            val attempt=if(essay)null else Attempt(uid(),card.key,System.currentTimeMillis(),g.score,-1,
                response,g.missing,interval(s.memory[card.key]?.last,g.score,1),uid())
            checkpoint(s,next,attempt)
        }
    }
    fun clearTest() { if (state.sample) change { resetSample() } }

    fun connect(address: String, secret: String) = work {
        val cards = withContext(Dispatchers.IO) {
            val url = Gateway.address(address)
            val client = Gateway(url, if (secret.isBlank() && key.origin() == url) key.token() else secret.trim())
            val envelope = client.download()
            catalog.install(url,envelope) {
                if (secret.isNotBlank()) key.save(url,secret.trim())
            }
        }
        refresh(cards)
        page = Page.HOME
        note = "Homelab aktiv · ${cards.size} geprüfte Fragen"
    }
    fun detach() = work {
        withContext(Dispatchers.IO) {
            catalog.detach()
            app.deleteDatabase("learning-$SAMPLE.db")
        }
        detached = catalog.detached
        note = "Testdatenbank abgekoppelt."
    }
    fun forget() = work {
        withContext(Dispatchers.IO) { key.forget() }
        connected = ""
        plan = null
        note = "Zugang entfernt. Der letzte echte Katalog bleibt offline verfügbar."
    }
    private fun gateway(): Gateway {
        check(state.scope == sourceId(key.origin()))
        return Gateway(key.origin(), key.token())
    }
    fun sync() = work {
        val count = withContext(Dispatchers.IO) {
            val client = gateway()
            Progress(app,sourceId(client.origin)).use { client.sync(it) }
        }
        refresh(state.cards)
        note = "$count Ergebnisse übertragen."
    }
    fun preview(topic: String, count: Int) = work {
        plan = withContext(Dispatchers.IO) { gateway().prepare(topic.trim(),count) }
    }
    fun confirm(value: Plan) {
        if (value != plan || busy) return
        plan = null
        work { note = withContext(Dispatchers.IO) { gateway().send(value) } }
    }
}
