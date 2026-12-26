package de.ambivalenton.allgorithmus

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.LocalDate

/** The time the app was in front. It stays on the phone and counts from the first start of a version that knows it. */
internal object Playtime {
    private var since=-1L
    private fun prefs(context:Context)=context.getSharedPreferences("playtime",Context.MODE_PRIVATE)
    fun begin(context:Context) {
        since=SystemClock.elapsedRealtime()
        val p=prefs(context)
        if("since" !in p)p.edit { putLong("since",LocalDate.now().toEpochDay()) }
    }
    fun rest(context:Context) {
        if(since<0)return
        val total=total(context)
        since=-1
        prefs(context).edit { putLong("total",total) }
    }
    /** All of it, the running visit included. */
    fun total(context:Context)=prefs(context).getLong("total",0)+(if(since<0)0 else SystemClock.elapsedRealtime()-since)
    /** The day the count began. */
    fun since(context:Context)=prefs(context).getLong("since",LocalDate.now().toEpochDay())
}
@Composable internal fun KeepTime() {
    val context=LocalContext.current.applicationContext
    LifecycleResumeEffect(context) {
        Playtime.begin(context)
        onPauseOrDispose { Playtime.rest(context) }
    }
}
