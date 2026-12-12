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
    BUILDER("Runde planen"), PLAY("Training"), SERVER("Homelab")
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

    init { load() }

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
        val self = round.mode == Mode.FLASH || card.format == Format.REVIEW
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
