package de.ambivalenton.allgorithmus

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.edit
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.time.*
import java.time.format.TextStyle
import java.util.Locale

internal data class Streak(val current:Int,val best:Int,val today:Boolean)
internal fun streak(days:Set<Long>,today:Long):Streak {
    var day=if(today in days)today else today-1
    var run=0
    while(day-- in days)run++
    var best=0
    for(first in days)if(first<=today && first-1 !in days) {
        var end=first
        while(end<=today && end in days)end++
        best=maxOf(best,(end-first).toInt())
    }
    return Streak(run,best,today in days)
}
internal fun nextTime(now:ZonedDateTime,minute:Int):ZonedDateTime {
    val clock=LocalTime.of(minute/60,minute%60)
    fun at(date:LocalDate)=date.atTime(clock).atZone(now.zone)
    val today=at(now.toLocalDate())
    return if(today.isAfter(now))today else at(now.toLocalDate().plusDays(1))
}
private const val DAILY="day_check"
private const val NOTICE=112
private const val SETTINGS="daily_settings"
private fun prefs(ctx:Context)=ctx.getSharedPreferences(SETTINGS,Context.MODE_PRIVATE)
private fun allowed(ctx:Context):Boolean {
    val manager=ctx.getSystemService(NotificationManager::class.java) ?: return false
    return (Build.VERSION.SDK_INT<33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
        && manager.areNotificationsEnabled() && manager.getNotificationChannel(DAILY)?.importance!=NotificationManager.IMPORTANCE_NONE
}

/** One inexact alarm at a time. Recalculate wall-clock time after DST, a reboot or a zone change. */
class LearningReminder:BroadcastReceiver() {
    companion object {
        private fun intent(ctx:Context,whenDue:Long)=PendingIntent.getBroadcast(ctx,NOTICE,
            Intent(ctx,LearningReminder::class.java).setAction(DAILY).putExtra("due",whenDue),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        fun clearNotification(ctx:Context) {ctx.getSystemService(NotificationManager::class.java)?.cancel(NOTICE)}
        fun set(ctx:Context,enabled:Boolean,minute:Int) {
            require(minute in 0..1439)
            val active=enabled && allowed(ctx)
            prefs(ctx).edit { putBoolean("active",active);putInt("minute",minute) }
            if(!active)clearNotification(ctx)
            plan(ctx)
        }
        fun plan(ctx:Context) {
            val p=prefs(ctx)
            val alarms=ctx.getSystemService(AlarmManager::class.java) ?: return
            if(!p.getBoolean("active",false) || !allowed(ctx)) {
                alarms.cancel(intent(ctx,0));return
            }
            val due=nextTime(ZonedDateTime.now(),p.getInt("minute",18*60))
            alarms.setWindow(AlarmManager.RTC_WAKEUP,due.toInstant().toEpochMilli(),30*60_000L,
                intent(ctx,due.toInstant().toEpochMilli()))
        }
    }
    override fun onReceive(context:Context,intent:Intent) {
        if(!prefs(context).getBoolean("active",false))return
        plan(context)
        if(intent.action!=DAILY || !allowed(context))return
        val now=System.currentTimeMillis()
        val due=intent.getLongExtra("due",0L)
        val today=LocalDate.now().toEpochDay()
        if(now-due !in 0L..90*60_000L || Instant.ofEpochMilli(due).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()!=today)return
        val completion=goAsync()
        Thread {
            try {
                val p=prefs(context)
                val state=Ledger(context).use { it.read() }
                if(today in state.days || p.getLong("sent",-1)==today || !p.getBoolean("active",false) || !allowed(context))return@Thread
                val manager=context.getSystemService(NotificationManager::class.java) ?: return@Thread
                manager.createNotificationChannel(NotificationChannel(DAILY,"Lernerinnerungen",NotificationManager.IMPORTANCE_LOW))
                val launch=PendingIntent.getActivity(context,NOTICE,Intent(context,MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE)
                val note=Notification.Builder(context,DAILY).setSmallIcon(R.drawable.allgorithmus_note)
                    .setContentTitle("Zeit für eine kurze Lernrunde?")
                    .setContentText("Eine Frage reicht für deinen Tagesstern.")
                    .setAutoCancel(true).setOnlyAlertOnce(true).setTimeoutAfter(90*60_000L).setContentIntent(launch).build()
                if(Build.VERSION.SDK_INT>=33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return@Thread
                manager.notify(NOTICE,note)
                p.edit { putLong("sent",today) }
            } catch(_:SecurityException) {
                // Permission can be revoked while the database is being read.
            } finally {completion.finish()}
        }.start()
    }
}

@Composable fun rememberToday():Long {
    var today by remember { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    LifecycleResumeEffect(Unit) {
        today=LocalDate.now().toEpochDay()
        onPauseOrDispose { }
    }
    LaunchedEffect(today) {
        while(true) {
            kotlinx.coroutines.delay(60_000)
            today=LocalDate.now().toEpochDay()
        }
    }
    return today
}

@Composable fun DailyBadge(s:Save,celebrate:Boolean=false,open:(()->Unit)?=null) {
    val today=rememberToday()
    val run=remember(s.days,today){streak(s.days,today)}
    val color=if(run.today)Honey else Iris
    val phase by drift(3900)
    val calm=LocalCalm.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(color.copy(.105f))
        .then(if(open!=null)Modifier.clickable {open()} else Modifier).padding(horizontal=13.dp,vertical=10.dp),
        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
        Glyph(19,color,Modifier.size(28.dp).graphicsLayer {
            if(!calm){rotationZ=12f*kotlin.math.sin(phase*6.28f);scaleX=1f+.09f*kotlin.math.cos(phase*6.28f);scaleY=scaleX}
        })
        Column(Modifier.weight(1f)) {
            Title(when {run.current==0->"Dein erster Stern";run.current==1->"1 Lerntag";else->"${run.current} Tage in Folge"},17,color)
            Copy(when {celebrate->"Tagesstern erhalten!";run.today->"Heute geschafft";else->"Heute eine Aufgabe lösen"},size=12)
        }
        if(open!=null)Glyph(3,color)
        else if(celebrate)Label("+1",Honey)
        else Label("Bestwert ${run.best}",Haze)
    }
}

/** The learning days in a row and the last seven of them. */
@Composable fun LearningWeek(s:Save) {
    val today=rememberToday()
    DailyBadge(s)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) {
        for(i in 6 downTo 0) {
            val date=LocalDate.ofEpochDay(today-i)
            val filled=today-i in s.days
            Column(Modifier.semantics {contentDescription="$date · "+if(filled)"gelernt" else "offen"},
                horizontalAlignment=Alignment.CenterHorizontally) {
                Label(date.dayOfWeek.getDisplayName(TextStyle.SHORT,Locale.GERMANY).take(2),if(i==0)Iris else Haze)
                val calm=LocalCalm.current
                val pop=remember { androidx.compose.animation.core.Animatable(if(calm || !filled)1f else 0f) }
                LaunchedEffect(filled) {
                    if(filled && !calm) { kotlinx.coroutines.delay(60L*(6-i));pop.animateTo(1f,androidx.compose.animation.core.spring(.42f,300f)) }
                }
                Box(Modifier.size(32.dp).background(if(filled)Honey else Panel,CircleShape),contentAlignment=Alignment.Center){
                    if(filled)Glyph(19,Ink,Modifier.size(17.dp).graphicsLayer { scaleX=pop.value;scaleY=pop.value;rotationZ=(1f-pop.value)*-140f })
                    else Box(Modifier.size(5.dp).background(Haze.copy(.6f),CircleShape))
                }
            }
        }
    }
}

/** The daily reminder, off until the learner wants it. */
@Composable fun ReminderSettings() {
    val ctx=LocalContext.current
    val p=remember(ctx){prefs(ctx)}
    var minute by remember {mutableIntStateOf(p.getInt("minute",18*60))}
    var enabled by remember {mutableStateOf(false)}
    var denied by remember {mutableStateOf(false)}
    LifecycleResumeEffect(ctx) {
        enabled=p.getBoolean("active",false) && allowed(ctx)
        if(enabled)LearningReminder.plan(ctx)
        onPauseOrDispose { }
    }
    fun update(on:Boolean) {
        LearningReminder.set(ctx,on,minute)
        enabled=on && allowed(ctx)
        denied=on && !enabled
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {grant->
        update(grant); denied=!enabled
    }
    Toggle("Lernerinnerung",enabled,"Nur wenn der Tagesstern noch fehlt.") { on->
        if(on && Build.VERSION.SDK_INT>=33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else update(on)
    }
    if(enabled)OutlinedButton({
        TimePickerDialog(ctx,{_,hour,min->minute=hour*60+min;update(true)},minute/60,minute%60,true).show()
    }) { Text("Etwa %02d:%02d Uhr".format(minute/60,minute%60)) }
    if(denied)TextButton({
        ctx.startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,ctx.packageName))
    }){Text("Benachrichtigungen in Android erlauben")}
}
