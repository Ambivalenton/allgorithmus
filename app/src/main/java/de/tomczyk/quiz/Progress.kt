package de.tomczyk.quiz

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun uid() = UUID.randomUUID().toString()

data class Round(val id: String, val mode: Mode, val cards: List<Card>, val index: Int = 0) {
    val current get() = cards.getOrNull(index)
    val finished get() = index >= cards.size
}

data class LearningState(
    val scope: String? = null, val cards: List<Card> = emptyList(),
    val history: List<Attempt> = emptyList(), val stars: Set<String> = emptySet(),
    val round: Round? = null, val pending: Int = 0, val book: Logbook = Logbook(),
    val trip: Expedition = Expedition(),val own:List<Own> = emptyList()
) {
    val coach by lazy { Coach(this) }
    val base by lazy { cards.filterNot { it.id.startsWith("own-") } }
    val byKey by lazy { cards.associateBy(Card::key) }
    val memory by lazy { history.filterNot { it.trace.excluded }.groupBy(Attempt::key).mapValues { Memory(it.value) } }
    val session by lazy { history.filter { it.run == round?.id } }
    val checked by lazy { session.lastOrNull()?.takeIf { it.key == round?.current?.key } }
    val retry by lazy { cards.filter { memory[it.key]?.last?.unsure == true } }
    val sample get() = scope == SAMPLE
    fun due(now: Long) = cards.filter { (memory[it.key]?.due ?: Long.MAX_VALUE) <= now }
}

// One file per catalog origin. Only the authenticated origin can obtain a sync payload.
class Progress(context: Context, private val scope: String) :
    SQLiteOpenHelper(context, "learning-$scope.db", null, 4) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE answers(event TEXT PRIMARY KEY,device TEXT,card TEXT,version INTEGER,
          correct INTEGER,at INTEGER,score INTEGER,confidence INTEGER,response TEXT,missing TEXT,
          interval INTEGER,run TEXT,self INTEGER,sent INTEGER,UNIQUE(run,card))""")
        createSurf(db)
        createVoyage(db)
        studyTables(db)
        db.execSQL("CREATE TABLE stars(id TEXT PRIMARY KEY)")
        db.execSQL("CREATE TABLE session(id TEXT,mode TEXT,cards TEXT,position INTEGER)")
        db.execSQL("CREATE TABLE identity(device TEXT)")
        db.execSQL("INSERT INTO identity VALUES(?)", arrayOf(uid()))
    }
    private fun createSurf(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE ride(id TEXT PRIMARY KEY,keys TEXT,position INTEGER,picks TEXT,oldBest INTEGER,pilot TEXT,boss TEXT,redraw INTEGER,ghost TEXT)")
        db.execSQL("CREATE TABLE records(id TEXT PRIMARY KEY,points INTEGER,win INTEGER,pilot TEXT,boss TEXT,trail TEXT,master INTEGER)")
        db.execSQL("CREATE INDEX record_high ON records(points DESC)")
        db.execSQL("CREATE TABLE found(power TEXT PRIMARY KEY)")
    }
    private fun createVoyage(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS voyage(slot INTEGER PRIMARY KEY,snapshot TEXT,best TEXT,deepest INTEGER)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createSurf(db)
        if (oldVersion < 3) createVoyage(db)
        if (oldVersion < 4) studyTables(db)
    }

    private fun studyTables(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS traces(event TEXT PRIMARY KEY, detail TEXT)")
        db.execSQL("CREATE TABLE IF NOT EXISTS own(id TEXT PRIMARY KEY, name TEXT, raw TEXT, approved INTEGER, version INTEGER)")
    }
    fun putOwn(rows:List<Own>)=writableDatabase.atomic {
        rows.forEach { execSQL("INSERT OR REPLACE INTO own VALUES(?,?,?,?,?)",arrayOf<Any>(it.id,it.name,it.raw,if(it.approved)1 else 0,it.version)) }
    }
    fun removeOwn(id:String) {
        writableDatabase.execSQL("DELETE FROM own WHERE id=?",arrayOf(id))
    }
    fun changeTrace(id:String,trace:Trace) {
        writableDatabase.execSQL("INSERT OR REPLACE INTO traces VALUES(?,?)",arrayOf(id,trace.json()))
    }
    fun rate(a:Attempt,score:Int,missing:List<String>) {
        writableDatabase.execSQL("UPDATE answers SET score=?,missing=?,correct=?,interval=? WHERE event=? AND self=1",
            arrayOf<Any>(score,JSONArray(missing).toString(),if(score==100)1 else 0,interval(null,score,1),a.id))
    }
    fun jump(round:Round,index:Int) {
        require(index in round.cards.indices)
        writableDatabase.execSQL("UPDATE session SET position=? WHERE id=?",arrayOf<Any>(index,round.id))
    }

    fun launchRide(ride: Ride) = writableDatabase.atomic {
        require(ride.cards.size == 12 && ride.cards.distinctBy { it.id }.size==12 && ride.cards.all { it.format in formatsForRide })
        execSQL("DELETE FROM ride")
        execSQL("INSERT INTO ride VALUES(?,?,0,'[]',?,?,?,0,?)",arrayOf<Any>(
            ride.id,JSONArray(ride.cards.map { it.key }).toString(),ride.oldBest,
            ride.pilot.name,ride.boss.name,JSONArray(ride.ghost).toString()))
    }

    fun redraw(ride: Ride) {
        require(ride.phase==Phase.DRAFT && ride.redrawAt==0)
        writableDatabase.execSQL("UPDATE ride SET redraw=position WHERE id=? AND position=? AND redraw=0",
            arrayOf<Any>(ride.id,ride.index))
    }

    fun rideAnswer(ride: Ride, attempt: Attempt) = writableDatabase.atomic {
        require(ride.phase == Phase.QUESTION && attempt.score in listOf(0,100))
        val round = Round(ride.id,Mode.PRACTICE,ride.cards,ride.index)
        submit(round,attempt,false)
        if (ride.index==11) {
            val result = ride.copy(attempts=ride.attempts+attempt)
            execSQL("INSERT INTO records VALUES(?,?,?,?,?,?,?)",
                arrayOf<Any>(ride.id,result.score.points,if(result.won)1 else 0,ride.pilot.name,
                    ride.boss.name,JSONArray(result.trail.drop(1).map { it.points }).toString(),
                    if(result.mastered)1 else 0))
        }
    }

    fun advanceRide(ride: Ride) {
        require(ride.phase == Phase.FEEDBACK)
        writableDatabase.execSQL("UPDATE ride SET position=position+1 WHERE id=? AND position=?",
            arrayOf<Any>(ride.id,ride.index))
    }
    fun takePower(ride: Ride, power: Power) = writableDatabase.atomic {
        require(power in ride.nextChoices)
        execSQL("UPDATE ride SET picks=? WHERE id=? AND position=? AND picks=?",
            arrayOf<Any>(JSONArray((ride.picks+power).map { it.name }).toString(),ride.id,
                ride.index,JSONArray(ride.picks.map { it.name }).toString()))
        execSQL("INSERT OR IGNORE INTO found VALUES(?)",arrayOf(power.name))
    }

    fun state(bank: List<Card>): LearningState {
        val db = readableDatabase
        val items=db.list("SELECT * FROM own ORDER BY rowid") { Own(it.getString(0),it.getString(1),it.getString(2),it.getInt(3)==1,it.getInt(4)) }
        val core=bank.filterNot { it.id.startsWith("own-") }
        val skills=core.associateBy { it.skill.id }
        val cards=core+items.filter { it.approved }.mapNotNull { row->
            runCatching { readItem(row.raw,skills,row.id,row.version).copy(source="Eigene Fragen · ${row.name} · v${row.version}") }.getOrNull()
        }
        val traces=db.list("SELECT * FROM traces") { it.getString(0) to Trace.read(it.getString(1)) }.toMap()
        val byKey = cards.associateBy(Card::key)
        // The curated sample keeps all original IDs and formats. Only its wording changed.
        fun currentKey(key:String):String {
            val revised=key.removeSuffix("/1")+"/2"
            return if(scope==SAMPLE && !key.startsWith("own-") && key.endsWith("/1") && revised in byKey) revised else key
        }
        val history = db.list("SELECT * FROM answers ORDER BY rowid") {
            Attempt(it.getString(0), currentKey(it.getString(2) + "/" + it.getInt(3)), it.getLong(5),
                it.getInt(6),it.getInt(7),it.getString(8),JSONArray(it.getString(9)).strings(),
                it.getLong(10),it.getString(11),it.getInt(12) == 1,traces[it.getString(0)]?:Trace())
        }.filter { it.key in byKey }
        val stars = db.list("SELECT id FROM stars") { it.getString(0) }.toSet()
        val round = db.list("SELECT * FROM session") {
            val keys = JSONArray(it.getString(2)).strings().map(::currentKey)
            if (keys.all(byKey::containsKey)) Round(it.getString(0), Mode.valueOf(it.getString(1)),
                keys.map(byKey::getValue), it.getInt(3)) else null
        }.singleOrNull()
        val pending = db.list("SELECT COUNT(*) FROM answers WHERE sent=0") { it.getInt(0) }.single()
        val activeRide = db.list("SELECT * FROM ride") {
            val keys = JSONArray(it.getString(1)).strings().map(::currentKey)
            val id = it.getString(0)
            if (keys.all(byKey::containsKey)) Ride(id,keys.map(byKey::getValue),it.getInt(2),
                JSONArray(it.getString(3)).strings().map(Power::valueOf),history.filter { a -> a.run==id },
                it.getInt(4),Pilot.valueOf(it.getString(5)),Boss.valueOf(it.getString(6)),it.getInt(7),
                JSONArray(it.getString(8)).numbers()) else null
        }.singleOrNull()
        return LearningState(scope,cards,history,stars,round,pending,logbook(activeRide),db.expedition(byKey),items).also { it.coach }
    }

    private fun JSONArray.numbers() = List(length()) { getInt(it) }

    fun logbook(active: Ride?): Logbook {
        val db=readableDatabase
        val found=db.list("SELECT power FROM found") { Power.valueOf(it.getString(0)) }.toSet()
        val beaten=db.list("SELECT DISTINCT boss FROM records WHERE win=1") { Boss.valueOf(it.getString(0)) }.toSet()
        val mastered=db.list("SELECT DISTINCT boss FROM records WHERE master=1") { Boss.valueOf(it.getString(0)) }.toSet()
        val sailed=db.list("SELECT DISTINCT pilot FROM records") { Pilot.valueOf(it.getString(0)) }.toSet()
        val best=db.list("SELECT trail FROM records ORDER BY points DESC,rowid LIMIT 1") {
            JSONArray(it.getString(0)).numbers()
        }.firstOrNull().orEmpty()
        val latest=db.list("SELECT points FROM records ORDER BY rowid DESC LIMIT 10") { it.getInt(0) }
        return db.list("SELECT COUNT(*),SUM(win) FROM records") {
            Logbook(active,best.lastOrNull()?:0,it.getInt(0),it.getInt(1),found,beaten,sailed,best,latest,mastered)
        }.single()
    }

    fun begin(round: Round) = writableDatabase.atomic {
        require(round.cards.size in 1..100)
        execSQL("DELETE FROM session")
        execSQL("INSERT INTO session VALUES(?,?,?,0)", arrayOf(round.id,round.mode.name,
            JSONArray(round.cards.map(Card::key)).toString()))
    }

    fun submit(round: Round, a: Attempt, advance: Boolean) = writableDatabase.atomic {
        val card = requireNotNull(round.current)
        check(a.key == card.key && a.run == round.id && a.score in 0..100)
        execSQL("""INSERT INTO answers VALUES(?,(SELECT device FROM identity),?,?,?,?,?,?,?,?,?,?,?,?)""",
            arrayOf<Any>(a.id,card.id,card.version,if (a.score == 100) 1 else 0,a.at,a.score,a.confidence,
                a.response,JSONArray(a.missing).toString(),a.interval,a.run,if (a.self) 1 else 0,
                if (scope == SAMPLE || card.id.startsWith("own-") || a.self) 1 else 0))
        if(a.trace!=Trace()) changeTrace(a.id,a.trace)
        if (advance) next(round)
    }

    fun next(round: Round) = writableDatabase.execSQL(
        "UPDATE session SET position=position+1 WHERE id=? AND position=?", arrayOf<Any>(round.id,round.index))
    fun end() = writableDatabase.execSQL("DELETE FROM session")
    fun star(id: String, value: Boolean) = writableDatabase.execSQL(
        if (value) "INSERT OR IGNORE INTO stars VALUES(?)" else "DELETE FROM stars WHERE id=?",arrayOf(id))
    fun resetSample() = writableDatabase.atomic {
        check(scope == SAMPLE)
        execSQL("DELETE FROM voyage")
        execSQL("DELETE FROM ride")
        execSQL("DELETE FROM records")
        execSQL("DELETE FROM found")
        execSQL("DELETE FROM answers")
        execSQL("DELETE FROM traces")
        execSQL("DELETE FROM session")
        execSQL("DELETE FROM stars")
    }

    fun events(origin: String): List<JSONObject> {
        require(scope != SAMPLE && scope == sourceId(origin))
        return readableDatabase.list("SELECT * FROM answers WHERE sent=0 ORDER BY rowid LIMIT 100") {
            JSONObject().put("event",it.getString(0)).put("device",it.getString(1))
                .put("card",it.getString(2)).put("version",it.getInt(3))
                .put("correct",it.getInt(4) == 1).put("at",it.getLong(5))
        }
    }

    fun acknowledge(events: List<JSONObject>) = writableDatabase.atomic {
        events.forEach { execSQL("UPDATE answers SET sent=1 WHERE event=?", arrayOf(it.getString("event"))) }
    }
}
