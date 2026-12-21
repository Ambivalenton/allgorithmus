package de.ambivalenton.allgorithmus

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.ceil
import kotlin.random.Random
import kotlinx.coroutines.delay

/** What a quick round brought: the right answers and every missed question with its solution. */
data class Shower(val hits:Int,val missed:List<Pair<String,String>> = emptyList()) {
    val solved get()=hits>missed.size
    fun encode()=(listOf("$hits")+missed.map { (q,a)->"$q\t$a" }).joinToString("\n")
    companion object {
        fun decode(s:String):Shower {
            val lines=s.lines()
            return Shower(lines.first().toIntOrNull() ?: 0,lines.drop(1).filter { '\t' in it }.map { it.substringBefore('\t') to it.substringAfter('\t') })
        }
    }
}

/**
 * The quick round: ten seconds, one question after the other, two answers each. The clock starts with the button.
 * A wrong answer shows the right one for a moment, which costs time and makes blind tapping pointless.
 */
@Composable internal fun ShowerPage(vm:Cabin,s:Save,r:Round,q:Exercise,exit:()->Unit) {
    val v=s.voyage?.takeIf { r.game }
    val fight=v?.fight
    val id="${r.seed}/${r.index}"
    val fx=LocalSound.current
    val tint=formatTint(Format.RUSH)
    var board by remember { mutableStateOf(false) }
    // Every start draws its own order, so leaving and coming back does not reveal the questions.
    var seed by rememberSaveable(id) { mutableIntStateOf(0) }
    var until by rememberSaveable(id) { mutableLongStateOf(0L) }
    var index by rememberSaveable(id) { mutableIntStateOf(0) }
    var hits by rememberSaveable(id) { mutableIntStateOf(0) }
    var missed by rememberSaveable(id) { mutableStateOf(arrayListOf<String>()) }
    var chosen by remember(id) { mutableIntStateOf(-1) }
    var left by remember(id) { mutableLongStateOf(RUSH_SECONDS*1000L) }
    val pool=remember(id,seed) { vm.rapid[q.subject].orEmpty().shuffled(Random(seed)) }
    val started=until>0
    val card=pool.getOrNull(index%pool.size.coerceAtLeast(1))
    val swapped=remember(id,seed,index) { Random(seed*31+index).nextBoolean() }
    val current by rememberUpdatedState(r)
    fun result()=Shower(hits,missed.map { it.substringBefore('\t') to it.substringAfter('\t') })
    if(board && v!=null)Board(vm,v,{board=false})
    LaunchedEffect(id,until,r.feedback) {
        if(!started || r.feedback)return@LaunchedEffect
        while(true) {
            left=(until-SystemClock.elapsedRealtime()).coerceIn(0L,RUSH_SECONDS*1000L)
            if(left==0L && !vm.busy) { vm.shower(current,result());break }
            delay(50)
        }
    }
    LaunchedEffect(chosen) {
        if(chosen<0)return@LaunchedEffect
        delay(if(chosen==0)130 else 750)
        index++
        chosen=-1
    }
    /** [side] 0 is the right answer, 1 the wrong one. */
    fun answer(side:Int) {
        if(card==null || chosen>=0 || left==0L || r.feedback)return
        chosen=side
        if(side==0) { hits++;fx.cue(Cue.LINK) }
        else { missed=ArrayList(missed+(card.prompt+"\t"+card.right));fx.answer(false) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            if(r.game)Knob(17,"Bordcomputer") { board=true } else Knob(6,"Quiz beenden",click=exit)
            Column(Modifier.weight(1f)) {
                Label(if(r.game)r.place else r.label.ifBlank { "Quiz" },Haze)
                Title(if(fight!=null)"Zug ${(fight.turnsMax-fight.turns+(if(r.feedback)0 else 1)).coerceAtMost(fight.turnsMax)} von ${fight.turnsMax}"
                    else "Frage ${r.index+1} von ${r.planned}",16)
            }
            if(v!=null && v.streak>0)StreakBadge(v.streak)
            if(v!=null)Funds(v.funds,v)
        }
        val last=fight?.last?.takeIf { r.feedback && it.card.id==q.id }
        if(last!=null)IgnitionCascade(last,fight.target,s.meta.speed)
        else if(fight!=null)TargetGauge(fight.score,fight.target)
        val shape=RoundedCornerShape(20.dp)
        val frame=Modifier.fillMaxWidth().weight(1f).clip(shape).background(Panel.copy(.82f)).border(1.dp,tint.copy(.28f),shape)
        if(r.feedback) {
            val sum=remember(r.answer) { Shower.decode(r.answer) }
            Column(frame.verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Title(counted(sum.hits,"richtige Antwort","richtige Antworten"),24,if(sum.solved)Sea else Rose,Modifier.testTag("shower-result"))
                if(sum.missed.isNotEmpty())Copy(counted(sum.missed.size,"Fehler","Fehler"),size=14)
                for((prompt,right) in sum.missed)Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text(prompt,color=Milk,fontSize=15.sp,lineHeight=20.sp)
                    Text(right,color=Sea,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold)
                }
            }
            Action(when {
                r.game && v?.phase==Phase.RESULT->"Zur Auswertung"
                r.game->"Zurück zum Tisch"
                r.results.size==r.ids.size->"Auswertung"
                else->"Weiter"
            },!vm.busy,if(sum.solved)Sea else Rose,3) { vm.next() }
        } else if(!started || card==null) {
            Column(frame.padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally) {
                Glyph(G.TIME,tint,Modifier.size(44.dp))
                Title("Fragenhagel",28)
                Copy(q.subject,Haze,14)
                Text(q.prompt,color=Milk,fontSize=16.sp,lineHeight=22.sp,textAlign=TextAlign.Center)
            }
            Action("Start",card!=null && !vm.busy,tint,23,Modifier.testTag("shower-start")) {
                seed=Random.nextInt()
                until=SystemClock.elapsedRealtime()+RUSH_SECONDS*1000L
            }
        } else {
            Line {
                Text("$hits richtig",Modifier.weight(1f),color=Sea,fontWeight=FontWeight.Bold,fontSize=18.sp)
                val seconds=ceil(left/1000f).toInt()
                Digit("$seconds s",22,if(seconds<=3)Rose else Milk,Modifier.semantics { contentDescription="$seconds Sekunden übrig" })
            }
            val track=Haze.copy(.2f)
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                drawRoundRect(track,cornerRadius=CornerRadius(size.height/2))
                drawRoundRect(tint,size=Size(size.width*left/(RUSH_SECONDS*1000f),size.height),cornerRadius=CornerRadius(size.height/2))
            }
            Box(frame.padding(20.dp),contentAlignment=Alignment.Center) {
                FitWords(card.prompt,Milk,26f,15f,7,Modifier.testTag("shower-prompt"),weight=FontWeight.Bold,align=TextAlign.Center)
            }
            Row(Modifier.fillMaxWidth().height(140.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                for(side in if(swapped)listOf(1,0) else listOf(0,1)) {
                    val text=if(side==0)card.right else card.wrong
                    // After the tap green marks the right answer and red a wrong choice.
                    val tone=if(chosen<0)Iris else if(side==0)Sea else if(chosen==1)Rose else Iris
                    val colors=remember(tone) { nebulaOf(tone) }
                    NebulaKey(chosen<0 || side==0 || chosen==1,colors,Modifier.weight(1f).fillMaxHeight().testTag(if(side==0)"shower-right" else "shower-wrong"),
                        seed=side*17+3,minHeight=132.dp,pad=PaddingValues(horizontal=10.dp,vertical=12.dp),
                        semantics={ this.text=androidx.compose.ui.text.AnnotatedString(text);role=Role.Button },onClick={ answer(side) }) { ink->
                        Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                            FitWords(text,ink,20f,12f,4,weight=FontWeight.Bold,align=TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
