package de.tomczyk.allgorithmus

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

data class Round(
    val ids:List<String>,val seed:Int,val game:Boolean,val typed:Set<Int>,val clocks:List<Int>,
    val results:List<Int> = emptyList(),val spent:Long=0,val feedback:Boolean=false,
    val aid:Boolean=false,val answer:String="",val steps:List<Pair<String,BigInteger>> = emptyList(),
    val expired:Boolean=false,val newDay:Boolean=false,val place:String="",val options:Int=4,
    val draft:String="",val selected:List<Int> = emptyList(),val writing:Boolean=false,val record:Boolean=false
) {
    val index get()=results.size-(if(feedback)1 else 0)
    val done get()=index==ids.size
    val current get()=ids.getOrNull(index)
    val correct get()=results.count { it==100 }
    val clock get()=clocks.getOrElse(index){0}
}
data class Position(val id:String,val pilot:String,val sector:Int,val points:BigInteger,val at:Long)
fun ranked(scores:List<Position>,flight:Flight,now:Long):List<Position> {
    if(flight.score.signum()<=0)return scores
    val entry=Position(flight.runId,flight.pilot.title,flight.sector,flight.score,now)
    val existing=scores.firstOrNull { it.id==flight.runId }
    if(existing!=null && existing.points>=entry.points && existing.sector>=entry.sector)return scores
    return (scores.filterNot {it.id==entry.id}+entry).sortedWith(
        compareByDescending<Position> {it.points}.thenByDescending {it.sector}.thenBy {it.at}).take(30)
}

data class Save(val flight:Flight?=null,val round:Round?=null,val high:BigInteger=BigInteger.ZERO,
                val marks:Set<String> = emptySet(),val calm:Boolean=false,val hardcore:Boolean=false,val look:Look=Look.DARK,val days:Set<Long> = emptySet(),val ranking:List<Position> = emptyList(),val parked:Round?=null)

private fun Flight.encode()=JSONArray(listOf(seed,pilot.name,sector,JSONArray(trail.flatMap { listOf(it.key,it.value) }),
    hp,money,combo,JSONArray(bag),shield,score.toString(),site,moon,boss,JSONArray(sold.toList()),cleared,message,lastSubject,missed,capacity,mix,runId))
private fun JSONArray.flight()=Flight(getInt(0),Pilot.valueOf(getString(1)),getInt(2),
    getJSONArray(3).ints().chunked(2).associate { it.first() to it.last() },getInt(4),getInt(5),getInt(6),
    getJSONArray(7).ints(),getBoolean(8),getString(9).toBigInteger(),getInt(10),getInt(11),getInt(12),
    getJSONArray(13).ints().toSet(),getBoolean(14),getString(15),getString(16),getBoolean(17),
    optInt(18,6+(getInt(2)-1).coerceAtLeast(0)+if(getBoolean(14))1 else 0),optInt(19,-1),optString(20,"old-"+getInt(0)))
private fun Round.encode()=JSONArray(listOf(JSONArray(ids),seed,game,JSONArray(typed.toList()),JSONArray(clocks),
    JSONArray(results),spent,feedback,aid,answer,JSONArray(steps.flatMap { listOf(it.first,it.second.toString()) }),expired,newDay,place,options,draft,JSONArray(selected),writing,record))
private fun JSONArray.round()=Round(getJSONArray(0).strings(),getInt(1),getBoolean(2),getJSONArray(3).ints().toSet(),
    getJSONArray(4).ints(),getJSONArray(5).ints(),getLong(6),getBoolean(7),getBoolean(8),getString(9),
    getJSONArray(10).strings().chunked(2).map { it.first() to it.last().toBigInteger() },getBoolean(11),optBoolean(12),optString(13,""),optInt(14,4),
    optString(15,""),optJSONArray(16)?.ints().orEmpty(),optBoolean(17),optBoolean(18))
fun Save.json()=JSONObject().put("flight",flight?.encode()).put("round",round?.encode()).put("parked",parked?.encode()).put("high",high.toString())
    .put("marks",JSONArray(marks.toList())).put("calm",calm).put("hardcore",hardcore).put("look",look.name).put("days",JSONArray(days.toList()))
    .put("ranking",JSONArray(ranking.map {JSONArray(listOf(it.id,it.pilot,it.sector,it.points.toString(),it.at))})).toString()
fun decode(raw:String)=JSONObject(raw).run {
    Save(optJSONArray("flight")?.flight(),optJSONArray("round")?.round(),getString("high").toBigInteger(),
        getJSONArray("marks").strings().toSet(),getBoolean("calm"),getBoolean("hardcore"),Look.entries.find { it.name==optString("look") } ?: Look.DARK,
        optJSONArray("days")?.let { row->(0 until row.length()).map {row.getLong(it)}.toSet() }.orEmpty(),
        optJSONArray("ranking")?.let { row->List(row.length()){i->row.getJSONArray(i).run {
            Position(getString(0),getString(1),getInt(2),getString(3).toBigInteger(),getLong(4))
        }}} ?: if(getString("high").toBigInteger().signum()>0 && optJSONArray("flight")?.optString(9)!=getString("high"))
            listOf(Position("legacy","Bisheriger Rekord",0,getString("high").toBigInteger(),0)) else emptyList(),optJSONArray("parked")?.round())
}

private fun JSONObject.exhibit():Exhibit {
    val rows=getJSONArray("rows")
    return Exhibit(getString("style"),getString("title"),List(rows.length()){ rows.getJSONArray(it).strings() },
        optJSONArray("columns")?.strings().orEmpty())
}

fun bundled(context:Context):List<Exercise> {
    if("sample.db" !in context.assets.list("").orEmpty())return emptyList()
    val db=context.cacheDir.resolve("course-"+context.getString(R.string.release_name)+".db")
    synchronized(Ledger::class.java) {
        if(!db.exists()) {
            val tmp=context.cacheDir.resolve("course.part")
            context.assets.open("sample.db").use { src->tmp.outputStream().use { src.copyTo(it) } }
            check(tmp.renameTo(db))
        }
    }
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
                        optionFeedback=d.optJSONArray("optionFeedback")?.strings().orEmpty(),dossier=dossier))
                }
            }
        }
    }
}

class Ledger(context:Context):SQLiteOpenHelper(context,"allgorithmus.db",null,1) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE state(k INTEGER PRIMARY KEY, payload TEXT NOT NULL)")
        db.execSQL("CREATE TABLE log(q TEXT, at INTEGER, points INTEGER, ms INTEGER, written INTEGER, aid INTEGER, prediction REAL, due INTEGER, origin TEXT, retry INTEGER)")
        db.execSQL("CREATE TABLE pack(k TEXT PRIMARY KEY, active INTEGER, payload TEXT)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int)=error("Unbekanntes Format")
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
    fun history(latest:Boolean=false)=readableDatabase.rawQuery(if(latest)
        "SELECT * FROM log WHERE rowid IN (SELECT MAX(rowid) FROM log GROUP BY q)"
        else "SELECT * FROM log ORDER BY rowid DESC LIMIT 4096",null).use { c->
        buildList { while(c.moveToNext())add(Attempt(c.getString(0),c.getLong(1),c.getInt(2),c.getLong(3),
            c.getInt(4)!=0,c.getInt(5)!=0,c.getDouble(6),c.getLong(7),c.getString(8),c.getInt(9)!=0)) }.reversed()
    }
    fun write(save:Save,a:Attempt?=null) {
        val db=writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("INSERT OR REPLACE INTO state VALUES(1,?)",arrayOf(save.json()))
            if(a!=null)db.execSQL("INSERT INTO log VALUES(?,?,?,?,?,?,?,?,?,?)",
                arrayOf<Any>(a.id,a.at,a.points,a.ms,if(a.written)1 else 0,if(a.aided)1 else 0,a.forecast,a.due,a.origin,if(a.retry)1 else 0))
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
