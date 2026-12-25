package de.ambivalenton.allgorithmus

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.ceil
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * What a quick round brought: the right answers, every missed question with its solution and every one that was known.
 * [best] is the longest run without a mistake, [seconds] how long the round took and [record] the best round before it.
 */
data class Shower(val hits:Int,val missed:List<Pair<String,String>> = emptyList(),val known:List<Pair<String,String>> = emptyList(),
                  val best:Int=0,val seconds:Int=RUSH_SECONDS,val record:Int=0) {
    val solved get()=hits>missed.size
    val answered get()=hits+missed.size
    fun encode()=(listOf("$hits\t$best\t$seconds\t$record")+missed.map { (q,a)->"$q\t$a" }+known.map { (q,a)->"$q\t$a\t+" }).joinToString("\n")
    companion object {
        /** Reads results saved before 1.2.0.4 too: those hold only the number and the missed questions. */
        fun decode(s:String):Shower {
            val lines=s.lines().map { it.split('\t') }
            val head=lines.first().map { it.toIntOrNull() ?: 0 }
            val rows=lines.drop(1).filter { it.size>=2 }
            return Shower(head[0],rows.filter { it.size==2 }.map { it[0] to it[1] },rows.filter { it.size>2 }.map { it[0] to it[1] },
                head.getOrElse(1) { 0 },head.getOrElse(2) { RUSH_SECONDS },head.getOrElse(3) { 0 })
        }
    }
}

/**
 * The quick round: twenty seconds, one question after the other, two answers each. The clock starts with the button.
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
    var known by rememberSaveable(id) { mutableStateOf(arrayListOf<String>()) }
    var run by rememberSaveable(id) { mutableIntStateOf(0) }
    var best by rememberSaveable(id) { mutableIntStateOf(0) }
    // A Pufferzeit module lengthens the round. The length stays as it was at the start.
    val span=remember(id) { v?.rushSeconds ?: RUSH_SECONDS }
    var chosen by remember(id) { mutableIntStateOf(-1) }
    var left by remember(id) { mutableLongStateOf(span*1000L) }
    val pool=remember(id,seed) { vm.rapid[q.subject].orEmpty().shuffled(Random(seed)) }
    val started=until>0
    val card=pool.getOrNull(index%pool.size.coerceAtLeast(1))
    val swapped=remember(id,seed,index) { Random(seed*31+index).nextBoolean() }
    val current by rememberUpdatedState(r)
    fun List<String>.pairs()=map { it.substringBefore('\t') to it.substringAfter('\t') }
    fun result()=Shower(hits,missed.pairs(),known.pairs(),best,span,s.meta.bestRush)
    if(board && v!=null)Board(vm,v,{board=false})
    LaunchedEffect(id,until,r.feedback) {
        if(!started || r.feedback)return@LaunchedEffect
        while(true) {
            left=(until-SystemClock.elapsedRealtime()).coerceIn(0L,span*1000L)
            // The colours of the last answer stay for their moment before the result.
            if(left==0L && chosen<0 && !vm.busy) { vm.shower(current,result());break }
            delay(50)
        }
    }
    LaunchedEffect(chosen) {
        if(chosen<0)return@LaunchedEffect
        delay(if(chosen==0)130 else 750)
        if(left>0L)index++
        chosen=-1
    }
    /** [side] 0 is the right answer, 1 the wrong one. */
    fun answer(side:Int) {
        if(card==null || chosen>=0 || left==0L || r.feedback)return
        chosen=side
        if(side==0) { hits++;run++;best=maxOf(best,run);known=ArrayList(known+(card.prompt+"\t"+card.right));fx.cue(Cue.LINK) }
        else { run=0;missed=ArrayList(missed+(card.prompt+"\t"+card.right));fx.answer(false) }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            if(r.game)Knob(17,"Bordcomputer") { board=true } else Knob(6,"Quiz beenden",click=exit)
            Column(Modifier.weight(1f)) {
                Label(if(r.game)r.place else r.label.ifBlank { "Quiz" },Haze)
                Title(if(fight!=null)"Versuch ${(fight.turnsMax-fight.turns+(if(r.feedback && fight.last?.saved!=true)0 else 1)).coerceAtMost(fight.turnsMax)} von ${fight.turnsMax}"
                    else "Frage ${r.index+1} von ${r.planned}",16)
            }
            if(v!=null && v.streak>0 && v.pilot!=Pilot.PIXEL)StreakBadge(v.streak)
            if(v!=null)Funds(v.funds,v)
        }
        val last=fight?.last?.takeIf { r.feedback && it.card.id==q.id }
        if(last!=null)IgnitionCascade(last,fight.target,s.meta.speed,pilot=v?.pilot)
        else if(fight!=null)TargetGauge(fight.score,fight.target)
        val shape=RoundedCornerShape(20.dp)
        val frame=Modifier.fillMaxWidth().weight(1f).clip(shape).background(Panel.copy(.82f)).border(1.dp,tint.copy(.28f),shape)
        if(r.feedback) {
            val sum=remember(r.answer) { Shower.decode(r.answer) }
            ShowerResult(sum,subjectColor(q.subject),frame)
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
                Text(rushPrompt(span),color=Milk,fontSize=16.sp,lineHeight=22.sp,textAlign=TextAlign.Center)
            }
            Action("Start",card!=null && !vm.busy,tint,23,Modifier.testTag("shower-start")) {
                seed=Random.nextInt()
                until=SystemClock.elapsedRealtime()+span*1000L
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
                drawRoundRect(tint,size=Size(size.width*left/(span*1000f),size.height),cornerRadius=CornerRadius(size.height/2))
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

/**
 * The end of a quick round. Every right answer falls as a drop of colour into a glass that fills with them, every
 * mistake as a grey one that adds nothing. Beside it the run, the pace and the record; below what to look at again
 * and what was known.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun ShowerResult(sum:Shower,tone:Color,modifier:Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    // Right and wrong drops in turn, so the grey ones are spread over the rain.
    val drops=remember(sum) { List(sum.answered) { i->(i+1)*sum.missed.size/sum.answered==i*sum.missed.size/sum.answered } }
    val beat=(1700/drops.size.coerceAtLeast(1)).coerceIn(70,170)
    val total=drops.size*beat+FALL
    val rain=remember(sum) { Animatable(if(calm)total.toFloat() else 0f) }
    LaunchedEffect(sum,calm) { if(calm)rain.snapTo(total.toFloat()) else rain.animateTo(total.toFloat(),tween(total,300,LinearEasing)) }
    val landed by remember(sum) { derivedStateOf { drops.withIndex().count { (i,right)->right && rain.value>=i*beat+FALL } } }
    LaunchedEffect(landed) { if(landed>0 && !calm && rain.isRunning)fx.tick(.15f+.5f*landed/sum.hits) }
    val clean=sum.missed.isEmpty()
    val fresh=sum.seconds==RUSH_SECONDS && sum.hits>sum.record
    val head=when {
        sum.answered==0->"Keine Antwort"
        clean && sum.hits>=8->"Kein einziger Fehler!"
        clean->"Alles richtig!"
        sum.hits>=3*sum.missed.size->"Stark!"
        sum.solved->"Geschafft!"
        else->"Zu viele Fehler"
    }
    val shades=remember(tone) { mediumColors(tone) }
    BoxWithConstraints(modifier) {
        val orb=if(clean)minOf(maxWidth*.58f,maxHeight*.4f) else minOf(maxWidth*.42f,maxHeight*.3f,170.dp)
        @Composable fun Glass() {
            Box(Modifier.width(orb+24.dp).height(orb+34.dp),contentAlignment=Alignment.BottomCenter) {
                Canvas(Modifier.matchParentSize()) {
                    val r=orb.toPx()/2
                    val c=Offset(size.width/2,size.height-r)
                    for((i,right) in drops.withIndex()) {
                        val p=(rain.value-i*beat)/FALL
                        if(p<=0f || p>=1f)continue
                        val x=c.x+r*.62f*kotlin.math.sin(i*2.4f+.6f)
                        val y=c.y-r*.75f-(1f-p*p)*(r*.5f+30.dp.toPx())
                        val fade=minOf(1f,p*5f,(1f-p)*6f)
                        val d=(if(right)6.5f else 4.5f).dp.toPx()
                        val colour=if(right)lerp(shades[i%shades.size],Color.White,.2f) else Color(0xff8a909c)
                        // A falling drop: round below, drawn out above.
                        val drop=Path().apply { moveTo(x,y-d*2.3f);cubicTo(x+d*.3f,y-d,x+d,y-d*.6f,x+d,y);arcTo(Rect(Offset(x,y),d),0f,180f,false);cubicTo(x-d,y-d*.6f,x-d*.3f,y-d,x,y-d*2.3f);close() }
                        drawPath(drop,colour,alpha=fade)
                    }
                    if(clean && sum.hits>=UMBRELLA_FROM)umbrella(Offset(c.x+r*1.12f,size.height),r*.95f)
                }
                Tank(if(sum.answered==0)0f else .94f*landed/sum.answered,tone,Modifier.size(orb),seed=sum.hits) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        val big=orb.value*.36f
                        with(androidx.compose.ui.platform.LocalDensity.current) {
                            Text("$landed",color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=big.dp.toSp(),lineHeight=(big*1.05f).dp.toSp())
                            Text("richtig",color=NebulaInk,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow),fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=(orb.value*.1f).dp.toSp(),lineHeight=(orb.value*.13f).dp.toSp())
                        }
                    }
                }
            }
        }
        @Composable fun Facts(modifier:Modifier) {
            Fact(G.SERIES,"${sum.best}","in Folge",Chain,modifier)
            val pace=if(sum.answered==0)"–" else "%.1f s".format(java.util.Locale.GERMANY,sum.seconds.toFloat()/sum.answered)
            Fact(G.TIME,pace,"je Antwort",Volt,modifier)
            Fact(2,maxOf(sum.record,if(sum.seconds==RUSH_SECONDS)sum.hits else 0).let { if(it>0)"$it" else "–" },if(fresh)"neuer Rekord" else "Rekord",Honey,modifier)
        }
        val title=Modifier.testTag("shower-result").semantics { contentDescription="$head "+counted(sum.hits,"richtige Antwort","richtige Antworten")+", "+counted(sum.missed.size,"Fehler","Fehler") }
        Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(clean)Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Glass()
                Title(head,24,if(sum.solved)Sea else Rose,title)
                Row(Modifier.fillMaxWidth()) { Facts(Modifier.weight(1f)) }
            } else Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                Glass()
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Title(head,20,if(sum.solved)Sea else Rose,title)
                    Facts(Modifier.fillMaxWidth())
                }
            }
            if(sum.answered>0)FluidDivider(seed=sum.hits)
            Column(Modifier.fillMaxWidth().weight(1f).softScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(!clean) {
                    Label("Noch mal ansehen",Rose)
                    for((prompt,right) in sum.missed)Solved(prompt,right,Sea)
                }
                val known=sum.known.map { it.second }.distinct()
                // Without mistakes, or after a short round, there is room for the questions too. Otherwise the answers are enough.
                if(known.isNotEmpty() && (clean || sum.answered<=8)) {
                    Label("Gewusst",Haze)
                    KnownGrid(sum.known)
                } else if(known.isNotEmpty()) {
                    Label("Gewusst",Haze)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        known.forEachIndexed { i,word->
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                val dot=shades[i%shades.size]
                                Canvas(Modifier.size(9.dp)) { drawCircle(dot) }
                                Text(word,color=Milk,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}
/** Right answers without a mistake that earn an umbrella. */
private const val UMBRELLA_FROM=5
/** Milliseconds a drop needs from the sky into the glass. */
private const val FALL=460

/** Known answers side by side. One with a word too long for half the width gets a line of its own, so no word is torn apart. */
@Composable private fun KnownGrid(known:List<Pair<String,String>>)=BoxWithConstraints(Modifier.fillMaxWidth()) {
    val measurer=rememberTextMeasurer()
    val style=LocalTextStyle.current.merge(TextStyle(fontSize=16.sp,fontWeight=FontWeight.Bold))
    val room=with(LocalDensity.current) { ((maxWidth-10.dp)/2-27.dp).toPx() }
    val (narrow,wide)=remember(known,room,style) {
        known.partition { (_,right)->right.split(' ').all { measurer.measure(it,style).size.width<=room } }
    }
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        for(pair in narrow.chunked(2))Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            for((prompt,right) in pair)Solved(prompt,right,Milk,Modifier.weight(1f))
            if(pair.size==1)Spacer(Modifier.weight(1f))
        }
        for((prompt,right) in wide)Solved(prompt,right,Milk)
    }
}

/** A question with its right answer, the answer first. */
@Composable private fun Solved(prompt:String,right:String,tone:Color,modifier:Modifier=Modifier) {
    Row(modifier.semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Glyph(5,Sea,Modifier.padding(top=2.dp).size(17.dp))
        Column(Modifier.weight(1f)) {
            Text(right,color=tone,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold)
            Text(prompt,color=if(tone==Milk)Haze else Milk,fontSize=14.sp,lineHeight=19.sp)
        }
    }
}

/** One number of a round with its sign and a short caption. */
@Composable private fun Fact(icon:Int,value:String,caption:String,tone:Color,modifier:Modifier=Modifier) {
    Row(modifier.semantics(mergeDescendants=true) {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        Glyph(icon,tone,Modifier.size(19.dp))
        Column {
            Digit(value,18,Milk)
            Text(caption,color=Haze,fontSize=12.sp,lineHeight=15.sp,maxLines=1)
        }
    }
}
