package de.tomczyk.lunaut

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.math.BigInteger
import kotlin.math.*

/** A value, two harmonics, and a moving impulse on each hit. Only drawing reads the idle clock. */
@Composable fun WaveTrack(fraction:Float,modifier:Modifier=Modifier,signal:Int=0,beat:Float=0f) {
    val t by drift(2850)
    val calm=LocalCalm.current
    val high by animateColorAsState(when {signal<0->Iris;signal>0->Honey;else->Sea},tween(if(calm)0 else 240),label="Sternenspur")
    val low=if(signal<0)Haze else Iris
    val bg=Haze.copy(.23f)
    val progress by animateFloatAsState(fraction,if(calm)snap() else spring(.71f,270f),label="Kurs")
    val path=remember { Path() }
    val echo=remember { Path() }
    Canvas(modifier.fillMaxWidth().height(24.dp).semantics {
        progressBarRangeInfo=ProgressBarRangeInfo(fraction.coerceIn(0f,1f),0f..1f)
    }) {
        val h=center.y
        val w=size.width
        if(w<=h*2)return@Canvas
        val start=h*.76f
        val length=w-2*start
        val len=length*progress.coerceIn(0f,1f)
        val time=t*6.283185f
        val strength=if(calm)0f else beat.coerceIn(0f,1f)
        val end=Offset(start+len,h)
        drawLine(bg,Offset(start,h),Offset(w-start,h),2.dp.toPx(),StrokeCap.Round)
        // The unvisited part of the track breathes quietly, including at the start of a sector.
        val next=w-start
        if(next-end.x>1f) {
            echo.rewind()
            for(i in 0..96) {
                val u=i/96f
                val x=end.x+(next-end.x)*u
                val y=h+sin(x/13.dp.toPx()-time)*h*.18f*sin(u*PI.toFloat())
                if(i==0)echo.moveTo(x,y) else echo.lineTo(x,y)
            }
            drawPath(echo,low.copy(.34f),style=Stroke(1.3.dp.toPx(),cap=StrokeCap.Round))
        }
        if(len>.1f) {
            path.rewind();echo.rewind()
            val samples=(len/2.dp.toPx()).roundToInt().coerceIn(15,240)
            for(i in 0..samples) {
                val u=i.toFloat()/samples
                val x=len*u
                val fall=sin(u*PI.toFloat()).coerceAtLeast(0f).pow(.67f)
                val crest=h*fall*(if(signal<0).16f else .32f+.4f*strength)
                val theta=x/10.dp.toPx()-time
                val y=h+crest*(sin(theta)+.22f*sin(theta*2-time))
                val y2=h-crest*.74f*cos(theta*.69f-time)
                if(i==0){path.moveTo(start,y);echo.moveTo(start,y2)}
                else {path.lineTo(x+start,y);echo.lineTo(x+start,y2)}
            }
            drawPath(echo,low.copy(.55f),style=Stroke(1.45.dp.toPx(),cap=StrokeCap.Round))
            drawPath(path,high.copy(.13f),style=Stroke((6+3*strength).dp.toPx(),cap=StrokeCap.Round))
            drawPath(path,Brush.horizontalGradient(listOf(low,high),start,end.x),
                style=Stroke(2.7.dp.toPx(),cap=StrokeCap.Round))
        }
        val glow=h*(.84f+.15f*sin(time)+strength*.46f)
        drawCircle(Brush.radialGradient(listOf(high.copy(.54f),Color.Transparent),end,glow),glow,end)
        rotate(11f*sin(time)+35*strength,end){ star(end,h*(.6f+strength*.26f),high) }
        if(strength>0f)for(i in 0..4) {
            val a=i*2.39f
            val point=end+Offset(cos(a),sin(a))*h*(1.9f-strength)
            star(point,h*.18f*strength,high.copy(strength))
        }
    }
}

// Interpolate between adjacent exact values rather than rounding a percentage of the final score.
internal fun betweenScores(a:BigInteger,b:BigInteger,fraction:Float):BigInteger {
    if(fraction<=0f)return a
    if(fraction>=1f)return b
    return a+(b-a)*(fraction*65536).roundToInt().toBigInteger()/65536.toBigInteger()
}
internal fun expression(stages:List<Pair<String,BigInteger>>):String {
    if(stages.isEmpty())return ""
    val terms=mutableListOf(number(stages.first().second))
    var group=false
    for(k in 1 until stages.size) {
        val (label,after)=stages[k]
        val before=stages[k-1].second
        if(after==before)continue
        val op=label.substringAfterLast(" ")
        if(op.startsWith("+"))group=true
        else if(group) {
            terms[0]="("+terms[0]
            terms[terms.lastIndex]+=")"
            group=false
        }
        terms+=when {
            op.startsWith("+") || op.startsWith("×") || op.startsWith("÷")->op
            else->"+"+number(after-before)
        }
    }
    return terms.joinToString("  ")
}

private val moduleIds=stock.associateBy { itemName(it) }
private fun stepItem(name:String)=moduleIds[name.substringBefore(" +").substringBefore(" ×").trim()]
private fun iconFor(name:String)=when {
    name.startsWith("Tempo")->15
    name.startsWith("Serie")->2
    name.startsWith("Mond") || name.startsWith("System")->0
    name.startsWith("Freitext")->18
    name.startsWith("Basis")->19
    else->11
}

@Composable fun LiveScore(f:Flight,r:Round,fraction:Float) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val stages=r.steps
    val win=stages.isNotEmpty()
    val key=r.seed to r.index
    val goal=stages.size
    var replay by remember(key) { mutableIntStateOf(0) }
    var details by remember(key) { mutableStateOf(false) }
    val time=remember(key,stages,replay,calm){ Animatable(if(calm)goal+1f else 0f) }
    LaunchedEffect(time) {
        if(!calm && win) {
            val stepMs=(2150/goal).coerceIn(155,350)
            time.animateTo(goal.toFloat(),tween(stepMs*goal,easing=LinearEasing))
            time.animateTo(goal+1f,tween(495,easing=LinearEasing))
        }
    }
    val i=floor(time.value).toInt().coerceAtMost(goal)
    LaunchedEffect(i) { if(!calm && i in 1 until goal && stages[i].first.contains("×"))fx.cue(Cue.SPARK) }
    val progress=(time.value-i).coerceIn(0f,1f)
    val pulse=if(!calm && win)sin(progress*PI.toFloat()).coerceAtLeast(0f) else 0f
    val finished=i==goal
    val delta=stages.lastOrNull()?.second ?: BigInteger.ZERO
    val gain=if(finished)delta else betweenScores(stages.getOrNull(i-1)?.second ?: BigInteger.ZERO,
        stages[i].second,FastOutSlowInEasing.transform(progress))
    val score=if(win)betweenScores(f.score-delta,f.score,if(finished)FastOutSlowInEasing.transform(progress) else 0f) else f.score
    val badge=if(finished)"Gutschrift" else stages[i].first
    val tone=if(win)Honey else if(r.feedback)Iris else Sea
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.horizontalGradient(listOf(Panel,tone.copy(if(win).14f else .055f))))
        .then(if(win)Modifier.testTag("score-details").semantics {
            contentDescription="Punkteberechnung · ${number(delta)} Punkte hinzugefügt"
        }.clickable {details=!details} else Modifier)
        .padding(start=13.dp,end=13.dp,top=9.dp,bottom=3.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Label("PUNKTE",Haze)
                val value=number(score)
                Title(value,if(value.length<=8)27 else if(value.length<=12)21 else 16,Honey,Modifier.graphicsLayer {
                    scaleX=1f+if(finished)pulse*.115f else 0f;scaleY=scaleX;transformOrigin=TransformOrigin(0f,.5f)
                })
            }
            if(win) {
                val item=remember(badge){stepItem(badge)}
                if(item!=null)Relic(item,Modifier.size(38.dp),true)
                else Glyph(if(finished)5 else iconFor(badge),tone,Modifier.size(23.dp).graphicsLayer {
                    rotationZ=pulse*13;scaleX=1+.2f*pulse;scaleY=scaleX
                })
                Column(Modifier.weight(1.14f),horizontalAlignment=Alignment.End) {
                    Text(if(finished)"Gutgeschrieben" else badge,color=if(finished)Sea else Milk,
                        fontSize=13.sp,lineHeight=16.sp,fontWeight=FontWeight.SemiBold)
                    Title("+"+number(gain),if(gain.toString().length>8)16 else 22,Sea,Modifier.graphicsLayer {
                        translationY=-pulse*3.dp.toPx();scaleX=1+.1f*pulse;scaleY=scaleX
                        transformOrigin=TransformOrigin(1f,.5f)
                    })
                }
                Glyph(4,Haze,Modifier.size(16.dp).rotate(if(details)180f else 0f))
            } else {
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.End) {
                    Label(if(f.boss>=0)"BOSS" else "SERIE",Haze)
                    Title(if(f.boss>=0)"${r.correct} / ${f.target}" else "${f.combo}",21,tone)
                }
            }
        }
        WaveTrack(fraction,signal=if(win)1 else if(r.feedback)-1 else 0,beat=pulse)
        if(win) {
            Row(Modifier.fillMaxWidth().padding(bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                repeat(stages.size) { k->
                    Box(Modifier.weight(1f).height(3.dp).background(when {k<i->Sea;k==i->Honey;else->Haze.copy(.18f)},CircleShape))
                }
            }
            val arithmetic=remember(stages,i){expression(stages.take(min(i+1,goal)))}
            if(goal>1 && arithmetic.any {it in "+×÷"})Text(arithmetic,modifier=Modifier.padding(bottom=5.dp),
                color=Milk,fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold)
            AnimatedVisibility(details) {
                Column(Modifier.fillMaxWidth().padding(bottom=7.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    for((idx,stage) in stages.withIndex())Line {
                        val item=stepItem(stage.first)
                        if(item!=null)Relic(item,Modifier.size(32.dp),idx==i)
                        else Glyph(iconFor(stage.first),if(idx==i)Honey else Iris,Modifier.size(21.dp))
                        Copy(stage.first,if(idx==i)Honey else Milk,14,Modifier.weight(1f))
                        Label(number(stage.second),Sea)
                    }
                    Line {
                        Copy("Vorher  "+number(f.score-delta),size=13,modifier=Modifier.weight(1f))
                        if(!calm)TextButton({replay++;details=false}) { Glyph(20,Iris); Spacer(Modifier.width(6.dp)); Text("Erneut") }
                    }
                }
            }
        }
    }
}
