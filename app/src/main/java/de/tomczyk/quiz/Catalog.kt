package de.tomczyk.quiz

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.UUID

const val SAMPLE = "sample"
fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
fun sourceId(origin: String) = sha(origin.toByteArray())

inline fun <T> SQLiteDatabase.list(sql: String, vararg args: String, read: (Cursor) -> T): List<T> =
    rawQuery(sql, args).use { c -> buildList { while (c.moveToNext()) add(read(c)) } }

inline fun <T> SQLiteDatabase.atomic(block: SQLiteDatabase.() -> T): T {
    beginTransaction()
    try {
        val result = block()
        setTransactionSuccessful()
        return result
    } finally { endTransaction() }
}

fun JSONArray.strings() = List(length()) { getString(it) }
private fun JSONObject.uuid(name: String) = getString(name).also {
    val parsed = UUID.fromString(it)
    require(parsed.toString() == it && parsed.version() == 4 && parsed.variant() == 2)
}

fun decodePack(envelope: JSONObject): JSONArray {
    val data = Base64.decode(envelope.getString("data"), Base64.DEFAULT)
    require(sha(data) == envelope.getString("sha256"))
    val pack = JSONObject(String(data, Charsets.UTF_8))
    require(pack.getInt("schema") == 1)
    return pack.getJSONArray("cards").also { require(it.length() in 1..3000) }
}

// Every catalog, including the shipped fixture, goes through this single SQL reader.
class Catalog(private val context: Context) {
    private val dir = File(context.noBackupFilesDir, "catalog").apply { mkdirs() }
    private fun file(id: String) = File(dir, "$id.db")
    private val prefs = context.getSharedPreferences("catalog", 0)
    val detached get() = prefs.getBoolean("detached", false)
    val bundled get() = context.assets.list("")?.contains("sample.db") == true
    val hasSample get() = bundled && !detached
    val active: String? get() = prefs.getString("live", null) ?: SAMPLE.takeIf { hasSample }

    @android.annotation.SuppressLint("UseKtx") // Keep the commit result for the durability check.
    fun detach() {
        check(active != null && active != SAMPLE)
        check(prefs.edit().putBoolean("detached", true).commit())
        val copy = file(SAMPLE)
        if (copy.exists() && !copy.delete()) throw java.io.IOException()
    }

    private fun replace(tmp: File, id: String) {
        Files.move(tmp.toPath(), file(id).toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    }

    fun open(): List<Card> {
        val id = active ?: return emptyList()
        if (id == SAMPLE) {
            val tmp = File(dir, "sample.new")
            context.assets.open("sample.db").use { input -> tmp.outputStream().use { input.copyTo(it) } }
            replace(tmp, id)
        }
        return read(file(id))
    }

    @android.annotation.SuppressLint("UseKtx") // Keep the commit result for the durability check.
    fun install(origin: String, envelope: JSONObject, ready: () -> Unit = {}): List<Card> {
        val id = sourceId(origin)
        val rows = decodePack(envelope)
        val tmp = File.createTempFile("download", ".db", dir)
        try {
            SQLiteDatabase.openOrCreateDatabase(tmp, null).use { db ->
                db.setForeignKeyConstraintsEnabled(true)
                db.atomic {
                    context.assets.open("catalog.sql").bufferedReader().use { it.readText() }
                        .split(';').filter(String::isNotBlank).forEach { execSQL(it) }
                    repeat(rows.length()) { insertRow(rows.getJSONObject(it)) }
                }
            }
            val cards = read(tmp)
            if (file(id).exists()) {
                val previous = read(file(id)).associateBy { it.id }
                for (card in cards) previous[card.id]?.let {
                    require(it.version < card.version || it == card)
                }
            }
            ready()
            replace(tmp, id)
            check(prefs.edit().putString("live", id).commit())
            return cards
        } finally { tmp.delete() }
    }

    private fun SQLiteDatabase.insertRow(row: JSONObject) {
        val id = row.uuid("id")
        val job = row.uuid("job")
        require(row.getString("state") == "approved")
        val kind = row.getString("kind")
        val topic = row.optString("topic").ifBlank { "Allgemein" }
        val subject = row.optString("subject").ifBlank { "Ohne Fach" }
        require(subject.length <= 100 && topic.length <= 100)
        execSQL("INSERT OR IGNORE INTO lessons VALUES(?,?,?,?,'done',0,'','')",
            arrayOf(job, row.optString("document"), subject, topic))
        require(list("SELECT id FROM lessons WHERE id=? AND document=? AND subject=? AND topic=?",
            job,row.optString("document"),subject,topic) { it.getString(0) }.singleOrNull() == job)
        val format = row.optString("format", if (kind == "term") "term" else "review")
        require((format == "term") == (kind == "term"))
        val question = row.getString("question")
        val answer = row.getString("answer")
        val source = row.getString("source")
        require(question.length <= 400 && answer.length <= 1400 && source.length <= 700)
        execSQL("INSERT INTO cards VALUES(?,?,?,?,?,?,?,'approved',?)", arrayOf(id, job, kind,
            question, answer, source, row.getInt("version"), row.optLong("changed")))
        execSQL("INSERT INTO assessment VALUES(?,?,?,?,?,?)", arrayOf(id, format, row.optInt("difficulty",3),
            row.optString("explanation"), row.optString("unit"), row.optDouble("tolerance",0.0)))
        val options = row.optJSONArray("options")?.strings().orEmpty()
        val correct = row.optJSONArray("correct") ?: JSONArray()
        val indices = List(correct.length()) { correct.getInt(it) }
        require(indices.all { it in options.indices } && indices.distinct() == indices)
        options.forEachIndexed { i, label ->
            execSQL("INSERT INTO choices VALUES(?,?,?,?)", arrayOf(id, i, label, if (i in indices) 1 else 0))
        }
        row.optJSONArray("accepted_answers")?.strings()?.forEach {
            execSQL("INSERT INTO accepted_answers VALUES(?,?)", arrayOf(id, it))
        }
        row.optJSONArray("key_points")?.let { points ->
            repeat(points.length()) { i ->
                val point = points.getJSONObject(i)
                execSQL("INSERT INTO key_points VALUES(?,?,?)", arrayOf(id, i, point.getString("label")))
                point.getJSONArray("terms").strings().forEach {
                    execSQL("INSERT INTO point_terms VALUES(?,?,?)", arrayOf(id, i, it))
                }
            }
        }
    }

    private fun read(file: File): List<Card> = SQLiteDatabase.openDatabase(
        file.path, null, SQLiteDatabase.OPEN_READONLY
    ).use { db ->
        require(db.version == 1 && db.isDatabaseIntegrityOk)
        require(db.list("PRAGMA foreign_key_check") { true }.isEmpty())
        val choices = db.list("SELECT card,label,correct FROM choices ORDER BY card,position") {
            it.getString(0) to Option(it.getString(1), it.getInt(2) == 1)
        }.groupBy({ it.first }, { it.second })
        val aliases = db.list("SELECT card,value FROM accepted_answers ORDER BY card,value") {
            it.getString(0) to it.getString(1)
        }.groupBy({ it.first }, { it.second })
        val terms = db.list("SELECT card,position,value FROM point_terms ORDER BY card,position,value") {
            (it.getString(0) to it.getInt(1)) to it.getString(2)
        }.groupBy({ it.first }, { it.second })
        val points = db.list("SELECT card,position,label FROM key_points ORDER BY card,position") {
            val id = it.getString(0)
            id to Point(it.getString(2), terms.getValue(id to it.getInt(1)))
        }.groupBy({ it.first }, { it.second })
        db.list("""SELECT c.id,c.version,l.subject,l.topic,c.source,a.format,a.difficulty,c.question,c.answer,
                    a.explanation,a.unit,a.tolerance FROM cards c JOIN lessons l ON l.id=c.job
                    JOIN assessment a ON c.id=a.card WHERE c.state='approved' ORDER BY c.rowid""") {
            val id = it.getString(0)
            val format = Format.valueOf(it.getString(5).uppercase())
            val inverted = format == Format.TERM
            val items = choices[id].orEmpty()
            val expected = if (items.isEmpty()) it.getString(if (inverted) 7 else 8)
                else items.filter(Option::correct).joinToString(" · ") { item -> item.label }
            Card(id,it.getInt(1),it.getString(2),it.getString(3),it.getString(4),format,it.getInt(6),
                it.getString(if (inverted) 8 else 7),expected,it.getString(9),it.getString(10),it.getDouble(11),
                items,aliases[id].orEmpty(),points[id].orEmpty()).also(::validate)
        }.also { require(it.isNotEmpty()) }
    }

    private fun validate(c: Card) {
        require(c.version > 0 && c.prompt.isNotBlank() && c.solution.isNotBlank())
        require(c.explanation.length <= 2000 && c.unit.length <= 40 && c.tolerance.isFinite())
        require(c.options.all { it.label.isNotBlank() && it.label.length <= 500 })
        require(c.accepted.all { normalized(it).isNotBlank() } && c.accepted.size <= 50)
        require(c.points.all { p -> p.label.isNotBlank() && p.terms.all { normalized(it).isNotBlank() } })
        require(c.points.all { it.terms.isNotEmpty() })
        if (c.format == Format.TEXT) require(c.points.isNotEmpty())
        if (c.options.isNotEmpty() && c.points.isNotEmpty()) require(c.points.size == c.right.size)
        require((c.format == Format.SINGLE || c.format == Format.MULTI) == c.options.isNotEmpty())
        when (c.format) {
            Format.SINGLE -> require(c.options.size in 2..12 && c.right.size == 1)
            Format.MULTI -> require(c.options.size in 3..12 && c.right.size in 2 until c.options.size)
            Format.NUMBER -> require(c.solution.toDouble().isFinite())
            Format.TEXT -> require(c.points.size <= 30)
            else -> Unit
        }
    }
}
