package de.ambivalenton.allgorithmus

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import kotlin.math.floor

data class Round(
    val ids:List<String>,val seed:Int,val game:Boolean,val typed:Set<Int>,val clocks:List<Int>,
    val results:List<Int> = emptyList(),val spent:Long=0,val feedback:Boolean=false,
    val aid:Boolean=false,val answer:String="",val expired:Boolean=false,val newDay:Boolean=false,val place:String="",val options:Int=4,
    val draft:String="",val selected:List<Int> = emptyList(),val writing:Boolean=false,val record:Boolean=false,
    val certainty:Int=0,val pending:Int=-1,val budget:Long=0,val elapsed:Long=0,val exam:String="",val moon:Boolean=false,
    val extra:Int=0,val label:String="",
    /** Mini games of the quiz ("GAME:level"), each before the question at the same place in [breaks]. */
    val games:List<String> = emptyList(),val breaks:List<Int> = emptyList(),val played:Int=0,val won:Int=0,
    /** An exam paper: the answers so far, the time spent on each task and the task that lies open. */
    val given:List<String> = emptyList(),val times:List<Long> = emptyList(),val at:Int=0
) {
    val paper get()=exam.isNotBlank()
    /** The paper was handed in. Until then nothing is checked. */
    val handed get()=paper && results.isNotEmpty()
    /** The next open answer the learner has to rate, or -1. */
    val unrated get()=if(paper)results.indexOfFirst { it<0 } else -1
    val index get()=if(paper)at else results.size-(if(feedback)1 else 0)
    val done get()=if(paper)handed && unrated<0 else index==ids.size && played>=breaks.size
    /** A mini game comes before the current question. */
    val gameDue get()=!feedback && played<breaks.size && breaks[played]<=index
    /** The mini game due now, as game and level. */
    val nextGame get()=games.getOrNull(played)?.split(':')?.let { (g,l)->MoonGame.entries.firstOrNull { it.name==g }?.let { MoonSpec(it,l.toIntOrNull() ?: 1) } }
    val current get()=ids.getOrNull(index)
    val correct get()=results.count { it==100 }
    /** Exercises asked a second time at the end of the round (successive relearning) follow the planned ones. */
    val planned get()=ids.size-extra
    val clock get()=clocks.getOrElse(index){0}
    /** Open answers wait for the learner's own rating before anything is recorded. */
    val rating get()=pending>=0
}
data class Position(val id:String,val pilot:String,val sector:Int,val points:BigInteger,val at:Long)
/** Progress counts more than raw numbers: the ranking sorts by system first and by thrust second. */
fun ranked(scores:List<Position>,v:Voyage,now:Long):List<Position> {
    if(v.score<=0.0)return scores
    val entry=Position(v.id,v.pilot.title+" · "+v.mode.title+(if(v.comet>0)" · K${v.comet}" else ""),v.system,thrust(v.score),now)
    val existing=scores.firstOrNull { it.id==v.id }
    if(existing!=null && existing.points>=entry.points && existing.sector>=entry.sector)return scores
    return (scores.filterNot {it.id==entry.id}+entry).sortedWith(
        compareByDescending<Position> {it.sector}.thenByDescending {it.points}.thenBy {it.at}).take(30)
}
fun thrust(x:Double):BigInteger=java.math.BigDecimal(floor(x.coerceAtLeast(0.0))).toBigInteger()

@Serializable data class Project(val title:String="",val goal:String="",val methods:String="",val result:String="",
    val start:String="",val choices:String="",val numbers:String="",val trouble:String="",val worry:String="")
/** Progress across runs: unlocks, logbook, records, exam dates and settings. */
@Serializable data class Meta(
    val comet:Int=0,val wins:Int=0,val runs:Int=0,val bestSystem:Int=0,
    val modules:Set<String> = emptySet(),val rivals:Set<Int> = emptySet(),val editions:Set<String> = emptySet(),
    val bestIgnition:Double=0.0,val bestNote:String="",val bestStreak:Int=0,val endless:Int=0,
    val hints:Set<String> = emptySet(),val notice:String="",val ap1:Long=0,val ap2:Long=0,val project:Project=Project(),
    val daily:Map<Long,Double> = emptyMap(),val certainty:Boolean=false,val speed:Int=1,
    /** The running difficulty of the last endless flight; the next one picks it up. */
    val ease:Double=1.0,
    /** Marks of the exam rehearsals, oldest first. */
    val sheets:List<Sheet> = emptyList(),
    /** The choices of the prompt kit for the project talk. */
    val talk:TalkSetup=TalkSetup(),
    /** The most right answers in one quick round of the usual length. */
    val bestRush:Int=0
)

data class Save(val voyage:Voyage?=null,val round:Round?=null,val high:BigInteger=BigInteger.ZERO,
                val marks:Set<String> = emptySet(),val calm:Boolean=false,val look:Look=Look.DARK,val days:Set<Long> = emptySet(),
                val ranking:List<Position> = emptyList(),val parked:Round?=null,val meta:Meta=Meta())

internal val store=Json { ignoreUnknownKeys=true;encodeDefaults=true }
// Index 10 held the receipt of the former scoring. It stays empty so older versions can still read the array.
private fun Round.encode()=JSONArray(listOf(JSONArray(ids),seed,game,JSONArray(typed.toList()),JSONArray(clocks),
    JSONArray(results),spent,feedback,aid,answer,JSONArray(),expired,newDay,place,options,draft,JSONArray(selected),writing,record,
    certainty,pending,budget,elapsed,exam,moon,extra,label,JSONArray(games),JSONArray(breaks),played,won,
    JSONArray(given),JSONArray(times),at))
private fun JSONArray.round()=Round(getJSONArray(0).strings(),getInt(1),getBoolean(2),getJSONArray(3).ints().toSet(),
    getJSONArray(4).ints(),getJSONArray(5).ints(),getLong(6),getBoolean(7),getBoolean(8),getString(9),
    getBoolean(11),optBoolean(12),optString(13,""),optInt(14,4),
    optString(15,""),optJSONArray(16)?.ints().orEmpty(),optBoolean(17),optBoolean(18),
    optInt(19,0),optInt(20,-1),optLong(21,0),optLong(22,0),optString(23,""),optBoolean(24),optInt(25,0),optString(26,""),
    optJSONArray(27)?.strings().orEmpty(),optJSONArray(28)?.ints().orEmpty(),optInt(29,0),optInt(30,0),
    optJSONArray(31)?.strings().orEmpty(),optJSONArray(32)?.let { t->List(t.length()) { t.getLong(it) } }.orEmpty(),optInt(33,0))
fun Save.json()=JSONObject().put("voyage",voyage?.let { store.encodeToString(Voyage.serializer(),it) })
    .put("round",round?.encode()).put("parked",parked?.encode()).put("high",high.toString())
    .put("marks",JSONArray(marks.toList())).put("calm",calm).put("look",look.name).put("days",JSONArray(days.toList()))
    .put("ranking",JSONArray(ranking.map {JSONArray(listOf(it.id,it.pilot,it.sector,it.points.toString(),it.at))}))
    .put("meta",store.encodeToString(Meta.serializer(),meta)).toString()
const val REBUILT="Die Reise wurde neu gebaut. Deine alte Reise ist beendet, Rangliste und Rekord bleiben."
fun decode(raw:String)=JSONObject(raw).run {
    val legacy=has("flight") && !isNull("flight")
    val meta=optString("meta","").takeIf { it.isNotBlank() }?.let { runCatching { store.decodeFromString(Meta.serializer(),it) }.getOrNull() } ?: Meta()
    val voyage=optString("voyage","").takeIf { it.isNotBlank() && it!="null" }?.let { runCatching { store.decodeFromString(Voyage.serializer(),it) }.getOrNull() }
    val round=optJSONArray("round")?.round()
    Save(voyage,if(legacy && round?.game==true)null else round,getString("high").toBigInteger(),
        getJSONArray("marks").strings().toSet(),getBoolean("calm"),Look.entries.find { it.name==optString("look") } ?: Look.DARK,
        optJSONArray("days")?.let { row->(0 until row.length()).map {row.getLong(it)}.toSet() }.orEmpty(),
        optJSONArray("ranking")?.let { row->List(row.length()){i->row.getJSONArray(i).run {
            Position(getString(0),getString(1),getInt(2),getString(3).toBigInteger(),getLong(4))
        }}}?.sortedWith(compareByDescending<Position> {it.sector}.thenByDescending {it.points}.thenBy {it.at})
            ?: if(getString("high").toBigInteger().signum()>0)
            listOf(Position("legacy","Bisheriger Rekord",0,getString("high").toBigInteger(),0)) else emptyList(),
        optJSONArray("parked")?.round()?.takeUnless { legacy },if(legacy)meta.copy(notice=REBUILT) else meta)
}

private fun JSONObject.exhibit():Exhibit {
    val rows=getJSONArray("rows")
    return Exhibit(getString("style"),getString("title"),List(rows.length()){ rows.getJSONArray(it).strings() },
        optJSONArray("columns")?.strings().orEmpty())
}

/** The questions of the quick rounds, per subject. */
fun showers(context:Context):Map<String,List<Rapid>> {
    val db=catalogue(context) ?: return emptyMap()
    return SQLiteDatabase.openDatabase(db.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { sql->
        sql.rawQuery("SELECT subject,prompt,right,wrong FROM rush",null).use { c->
            buildMap<String,MutableList<Rapid>> {
                while(c.moveToNext())getOrPut(c.getString(0)) { mutableListOf() }+=Rapid(c.getString(1),c.getString(2),c.getString(3))
            }
        }
    }
}

/** The word lists of the word games. */
fun wordbook(context:Context):Wordbook {
    val db=catalogue(context) ?: return Wordbook()
    return SQLiteDatabase.openDatabase(db.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { sql->
        val codes=sql.rawQuery("SELECT subject,word,meaning FROM code ORDER BY subject,word",null).use { c->
            buildList { while(c.moveToNext())add(CodeWord(c.getString(1),c.getString(2),c.getString(0))) }
        }
        val terms=sql.rawQuery("SELECT word,meaning FROM term ORDER BY word",null).use { c->
            buildMap { while(c.moveToNext())put(c.getString(0),c.getString(1)) }
        }
        Wordbook(codes,terms)
    }
}

private fun catalogue(context:Context):java.io.File? {
    if("sample.db" !in context.assets.list("").orEmpty())return null
    val db=context.cacheDir.resolve("course-"+context.getString(R.string.release_name)+".db")
    synchronized(Ledger::class.java) {
        if(!db.exists()) {
            val tmp=context.cacheDir.resolve("course.part")
            context.assets.open("sample.db").use { src->tmp.outputStream().use { src.copyTo(it) } }
            check(tmp.renameTo(db))
        }
    }
    return db
}

fun bundled(context:Context):List<Exercise> {
    val db=catalogue(context) ?: return emptyList()
    return SQLiteDatabase.openDatabase(db.path,null,SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS).use { sql->
        sql.rawQuery("SELECT * FROM exercise ORDER BY id",null).use { c->
            buildList {
                val dossiers=mutableMapOf<String,Dossier>()
                while(c.moveToNext()) {
                    val d=JSONObject(c.getString(14))
                    val family=c.getString(7)
                    val dossier=d.optJSONObject("dossier")?.let { file->
                        dossiers.getOrPut(family) {
                            val attachments=file.getJSONArray("attachments")
                            Dossier(family,file.getString("title"),file.getString("brief"),
                                List(attachments.length()){ attachments.getJSONObject(it).exhibit() })
                        }
                    }
                    val groups=d.getJSONArray("criteria")
                    add(Exercise(c.getString(0),c.getString(1),c.getString(2),c.getString(3),c.getInt(4),
                        c.getString(5),c.getString(6),family,c.getString(8),c.getInt(9),
                        Kind.valueOf(c.getString(10).uppercase()),c.getString(11),c.getString(12),c.getString(13),
                        d.getJSONArray("options").strings(),d.getJSONArray("right").ints().toSet(),
                        d.getJSONArray("aliases").strings(),List(groups.length()){ groups.getJSONArray(it).strings() },
                        d.getString("unit"),d.getDouble("tolerance"),d.getJSONArray("features").strings(),c.getString(15),
                        exhibit=d.optJSONObject("figure")?.exhibit(),promptPattern=d.optString("pattern"),
                        optionFeedback=d.optJSONArray("optionFeedback")?.strings().orEmpty(),dossier=dossier,
                        takes=d.optJSONArray("takes")?.let { t->List(t.length()) { i->t.getJSONArray(i).strings().let { (prompt,result,steps)->Take(prompt,result,steps) } } }.orEmpty(),
                        terms=d.optJSONArray("terms")?.strings().orEmpty()))
                }
            }
        }
    }
}

class Ledger(context:Context):SQLiteOpenHelper(context,"allgorithmus.db",null,3) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE state(k INTEGER PRIMARY KEY, payload TEXT NOT NULL)")
        db.execSQL("CREATE TABLE log(q TEXT, at INTEGER, points INTEGER, ms INTEGER, written INTEGER, aid INTEGER, prediction REAL, due INTEGER, origin TEXT, retry INTEGER)")
        db.execSQL("CREATE TABLE pack(k TEXT PRIMARY KEY, active INTEGER, payload TEXT)")
        onUpgrade(db,1,3)
    }
    /** Version 2 records certainty, the FSRS rating and the forecasts, version 3 the concept chosen by mistake. */
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
        require(oldVersion>=1 && newVersion<=3){"Unbekanntes Format"}
        if(oldVersion<2) {
            for(column in listOf("certainty INTEGER NOT NULL DEFAULT 0","grade INTEGER NOT NULL DEFAULT 0",
                "p_mix REAL NOT NULL DEFAULT -1","p_fsrs REAL NOT NULL DEFAULT -1","p_elo REAL NOT NULL DEFAULT -1"))
                db.execSQL("ALTER TABLE log ADD COLUMN $column")
        }
        if(oldVersion<3)db.execSQL("ALTER TABLE log ADD COLUMN mixup TEXT NOT NULL DEFAULT ''")
    }
    fun read()=readableDatabase.rawQuery("SELECT payload FROM state WHERE k=1",null).use {
        if(!it.moveToFirst())return@use Save()
        val raw=it.getString(0)
        val saved=decode(raw)
        if(JSONObject(raw).has("days"))saved else {
            // Previous logs do not distinguish skips from errors. Credit days with scored work.
            val dates=readableDatabase.rawQuery("SELECT DISTINCT date(at / 1000, 'unixepoch','localtime') FROM log WHERE points>0",null).use { rows->
                buildSet { while(rows.moveToNext())if(!rows.isNull(0))add(java.time.LocalDate.parse(rows.getString(0)).toEpochDay()) }
            }
            saved.copy(days=dates)
        }
    }
    /** The complete answer log in order. The column prediction belonged to a former model and is no longer read. */
    fun log(limit:Int=250_000)=readableDatabase.rawQuery(
        "SELECT q,at,points,ms,written,aid,due,origin,retry,certainty,grade,p_mix,p_fsrs,p_elo,mixup FROM log ORDER BY rowid DESC LIMIT $limit",null).use { c->
        buildList { while(c.moveToNext())add(Attempt(c.getString(0),c.getLong(1),c.getInt(2),c.getLong(3),
            c.getInt(4)!=0,c.getInt(5)!=0,c.getLong(6),c.getString(7),c.getInt(8)!=0,
            c.getInt(9),c.getInt(10),c.getDouble(11),c.getDouble(12),c.getDouble(13),c.getString(14))) }.reversed()
    }
    fun write(save:Save,attempts:List<Attempt> = emptyList()) {
        val db=writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("INSERT OR REPLACE INTO state VALUES(1,?)",arrayOf(save.json()))
            for(a in attempts)db.execSQL("INSERT INTO log(q,at,points,ms,written,aid,due,origin,retry,certainty,grade,p_mix,p_fsrs,p_elo,mixup) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                arrayOf<Any>(a.id,a.at,a.points,a.ms,if(a.written)1 else 0,if(a.aided)1 else 0,a.due,a.origin,if(a.retry)1 else 0,
                    a.certainty,a.grade,a.mix,a.fsrs,a.elo,a.mixup))
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }
    fun packs(base:List<Exercise>):List<Pack> {
        val seen=base.toMutableList()
        return readableDatabase.rawQuery("SELECT * FROM pack ORDER BY rowid",null).use { c->
            buildList {
                while(c.moveToNext()) {
                    val rows=parseBundle(c.getString(2),seen).exercises
                    seen+=rows
                    add(Pack(c.getString(0),c.getInt(1)==1,rows))
                }
            }
        }
    }
    fun add(preview:BundlePreview) {
        require(preview.problems.isEmpty() && preview.exercises.isNotEmpty())
        writableDatabase.execSQL("INSERT INTO pack VALUES(?,1,?)",arrayOf(preview.key,preview.raw))
    }
    fun toggle(pack:Pack)=writableDatabase.execSQL("UPDATE pack SET active=1-active WHERE k=?",arrayOf(pack.key))
}
