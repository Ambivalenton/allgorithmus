package de.tomczyk.quiz

import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

data class Expedition(val active:Voyage?=null, val best:BigInteger=BigInteger.ZERO, val deepest:Int=0)

internal fun Voyage.snapshot()=JSONObject().apply {
    helm?.let { put("helm",it.json()) }
    put("seed",seed); put("pilot",pilot.name); put("wave",wave)
    put("step",step.name); put("route",route.name)
    put("hearts",hearts); put("shells",shells); put("shields",shields)
    put("points",points.toString()); put("tide",tide.toString()); put("streak",streak)
    put("bag",JSONArray(bag.map { it.name })); put("keys",JSONArray(keys))
    put("index",index); put("mask",mask); put("gain",lastGain.toString())
    put("detail",detail); put("response",response); put("right",lastRight)
    put("recovery",recovery); put("recent",JSONArray(recent)); put("won",won)
    put("numbers",numbers); put("essays",essays)
}.toString()

internal fun restoreVoyage(raw:String)=with(JSONObject(raw)) {
    Voyage(getInt("seed"),Pilot.valueOf(getString("pilot")),getBoolean("numbers"),getBoolean("essays"),
        getInt("wave"),Stop.valueOf(getString("step")),Route.valueOf(getString("route")),
        getInt("hearts"),getInt("shells"),getInt("shields"),getString("points").toBigInteger(),
        getString("tide").toBigInteger(),getInt("streak"),getJSONArray("bag").strings().map(Charm::valueOf),
        getJSONArray("keys").strings(),getInt("index"),getInt("mask"),getString("gain").toBigInteger(),
        getString("detail"),getString("response"),getBoolean("right"),getBoolean("recovery"),
        getJSONArray("recent").strings(),getInt("won"),optJSONObject("helm")?.let(::restoreHelm))
}

internal fun SQLiteDatabase.expedition(byKey:Map<String,Card>):Expedition =
    list("SELECT snapshot,best,deepest FROM voyage WHERE slot=1") {
        val active=if(it.isNull(0))null else restoreVoyage(it.getString(0)).takeIf { v -> v.keys.all(byKey::containsKey) }
        Expedition(active,it.getString(1).toBigInteger(),it.getInt(2))
    }.singleOrNull() ?: Expedition()

internal fun Progress.checkpoint(state:LearningState, v:Voyage, a:Attempt?=null):LearningState =
    writableDatabase.atomic {
        if(a!=null) submit(Round(a.run,Mode.PRACTICE,listOf(state.byKey.getValue(a.key))),a,false)
        val entry=Expedition(v,v.points.max(state.trip.best),maxOf(v.wave,state.trip.deepest))
        execSQL("INSERT OR REPLACE INTO voyage VALUES(1,?,?,?)",
            arrayOf<Any>(v.snapshot(),entry.best.toString(),entry.deepest))
        if(a==null) state.copy(trip=entry)
        else state.copy(trip=entry,history=state.history+a,pending=state.pending+if(state.sample || a.self || a.key.startsWith("own-"))0 else 1).also { it.coach }
    }
