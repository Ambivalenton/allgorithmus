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
    val round: Round? = null, val pending: Int = 0
) {
    val byKey = cards.associateBy(Card::key)
    val memory = history.groupBy(Attempt::key).mapValues { Memory(it.value) }
    val session = history.filter { it.run == round?.id }
    val checked = session.lastOrNull()?.takeIf { it.key == round?.current?.key }
    val retry = cards.filter { memory[it.key]?.last?.unsure == true }
    val sample get() = scope == SAMPLE
    fun due(now: Long) = cards.filter { (memory[it.key]?.due ?: Long.MAX_VALUE) <= now }
}

// One file per catalog origin. Only the authenticated origin can obtain a sync payload.
class Progress(context: Context, private val scope: String) :
    SQLiteOpenHelper(context, "learning-$scope.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE answers(event TEXT PRIMARY KEY,device TEXT,card TEXT,version INTEGER,
          correct INTEGER,at INTEGER,score INTEGER,confidence INTEGER,response TEXT,missing TEXT,
          interval INTEGER,run TEXT,self INTEGER,sent INTEGER,UNIQUE(run,card))""")
        db.execSQL("CREATE TABLE stars(id TEXT PRIMARY KEY)")
        db.execSQL("CREATE TABLE session(id TEXT,mode TEXT,cards TEXT,position INTEGER)")
        db.execSQL("CREATE TABLE identity(device TEXT)")
        db.execSQL("INSERT INTO identity VALUES(?)", arrayOf(uid()))
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = error("Unbekannte Version")

    fun state(cards: List<Card>): LearningState {
        val db = readableDatabase
        val byKey = cards.associateBy(Card::key)
        val history = db.list("SELECT * FROM answers ORDER BY rowid") {
            Attempt(it.getString(0), it.getString(2) + "/" + it.getInt(3), it.getLong(5),
                it.getInt(6),it.getInt(7),it.getString(8),JSONArray(it.getString(9)).strings(),
                it.getLong(10),it.getString(11),it.getInt(12) == 1)
        }.filter { it.key in byKey }
        val stars = db.list("SELECT id FROM stars") { it.getString(0) }.toSet()
        val round = db.list("SELECT * FROM session") {
            val keys = JSONArray(it.getString(2)).strings()
            if (keys.all(byKey::containsKey)) Round(it.getString(0), Mode.valueOf(it.getString(1)),
                keys.map(byKey::getValue), it.getInt(3)) else null
        }.singleOrNull()
        val pending = db.list("SELECT COUNT(*) FROM answers WHERE sent=0") { it.getInt(0) }.single()
        return LearningState(scope,cards,history,stars,round,pending)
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
                if (scope == SAMPLE) 1 else 0))
        if (advance) next(round)
    }

    fun next(round: Round) = writableDatabase.execSQL(
        "UPDATE session SET position=position+1 WHERE id=? AND position=?", arrayOf<Any>(round.id,round.index))
    fun end() = writableDatabase.execSQL("DELETE FROM session")
    fun star(id: String, value: Boolean) = writableDatabase.execSQL(
        if (value) "INSERT OR IGNORE INTO stars VALUES(?)" else "DELETE FROM stars WHERE id=?",arrayOf(id))
    fun resetSample() = writableDatabase.atomic {
        check(scope == SAMPLE)
        execSQL("DELETE FROM answers")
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
