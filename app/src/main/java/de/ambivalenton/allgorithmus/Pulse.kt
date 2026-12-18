package de.ambivalenton.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

internal fun echoWave(x:Float,phase:Float)=cos(.69f*x-2f*phase)

/**
 * The multi-wave: a value, two harmonics and a quieter third voice, with a moving impulse on each hit.
 * With [slots] it also carries one bead per question, coloured by its result. Only drawing reads the idle clock.
 */
@Composable fun WaveTrack(fraction:Float,modifier:Modifier=Modifier,signal:Int=0,beat:Float=0f,slots:Int=0,marks:List<Int> = emptyList(),
                          height:Dp=24.dp) {
    val t by (LocalWave.current ?: drift(2850))
    val calm=LocalCalm.current
    val high by animateColorAsState(when {signal<0->Rose;signal>0->Honey;else->Sea},tween(if(calm)0 else 240),label="Sternenspur")
    val low=if(signal<0)Haze else Iris
    val third=Volt
    val bg=Haze.copy(.23f)
    val good=Sea
    val half=Honey
    val miss=Rose
    val now=Iris
    val progress by animateFloatAsState(fraction,if(calm)snap() else spring(.71f,270f),label="Kurs")
    // A hit sends a surge through the wave and a burst of stars from its head; a miss damps it for a moment.
    val burst=remember { Animatable(0f) }
    val damp=remember { Animatable(1f) }
    LaunchedEffect(signal) {
        if(calm)return@LaunchedEffect
        if(signal>0){burst.snapTo(1f);burst.animateTo(0f,tween(1100,easing=LinearOutSlowInEasing))}
        if(signal<0){damp.snapTo(.25f);damp.animateTo(1f,spring(.35f,90f))}
    }
    val path=remember { Path() }
    val echo=remember { Path() }
    val voice=remember { Path() }
    Canvas(modifier.fillMaxWidth().height(height).semantics {
        progressBarRangeInfo=ProgressBarRangeInfo(fraction.coerceIn(0f,1f),0f..1f)
        if(slots>0)stateDescription="${marks.size} von $slots beantwortet, ${marks.count { it>=100 }} richtig"
    }) {
        val h=center.y
        val w=size.width
        if(w<=h*2)return@Canvas
        val start=h*.76f
        val length=w-2*start
        val len=length*progress.coerceIn(0f,1f)
        val time=t*6.283185f
        val strength=if(calm)0f else max(beat.coerceIn(0f,1f),burst.value)
        val calmWave=damp.value
        val end=Offset(start+len,h)
        drawLine(bg,Offset(start,h),Offset(w-start,h),2.dp.toPx(),StrokeCap.Round)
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
            path.rewind();echo.rewind();voice.rewind()
            val samples=(len/2.dp.toPx()).roundToInt().coerceIn(15,240)
            for(i in 0..samples) {
                val u=i.toFloat()/samples
                val x=len*u
                val fall=sin(u*PI.toFloat()).coerceAtLeast(0f).pow(.67f)
                // The surge travels from the head backwards along the wave.
                val surge=strength*exp(-((1f-u)*4.5f-(1f-strength)*3f).pow(2))
                val crest=h*fall*(if(signal<0).16f else .32f+.28f*strength+.3f*surge)*calmWave
                val theta=x/10.dp.toPx()-time
                val y=h+crest*(sin(theta)+.22f*sin(theta*2-time))
                val y2=h-crest*.74f*echoWave(x/10.dp.toPx(),time)
                val y3=h+crest*.5f*sin(x/6.5.dp.toPx()+time*1.6f+1.3f)
                if(i==0){path.moveTo(start,y);echo.moveTo(start,y2);voice.moveTo(start,y3)}
                else {path.lineTo(x+start,y);echo.lineTo(x+start,y2);voice.lineTo(x+start,y3)}
            }
            drawPath(voice,third.copy(.28f),style=Stroke(1.dp.toPx(),cap=StrokeCap.Round))
            drawPath(echo,low.copy(.55f),style=Stroke(1.45.dp.toPx(),cap=StrokeCap.Round))
            drawPath(path,high.copy(.13f+.1f*strength),style=Stroke((6+5*strength).dp.toPx(),cap=StrokeCap.Round))
            drawPath(path,Brush.horizontalGradient(listOf(low,high),start,end.x),
                style=Stroke(2.7.dp.toPx(),cap=StrokeCap.Round))
        }
        if(slots>0) {
            val pulse=.5f+.5f*sin(time*2f)
            for(i in 0 until slots) {
                val p=Offset(start+length*(i+1)/slots,h)
                val result=marks.getOrNull(i)
                when {
                    result!=null->{
                        val c=when { result>=100->good; result>0->half; else->miss }
                        drawCircle(c.copy(.28f),h*.42f,p)
                        drawCircle(c,h*.2f,p)
                        drawCircle(Color.White.copy(.6f),h*.07f,p-Offset(h*.06f,h*.06f))
                    }
                    i==marks.size->drawCircle(now.copy(.55f+.35f*pulse),h*(.17f+.05f*pulse),p,style=Stroke(1.6.dp.toPx()))
                    else->drawCircle(bg.copy(.9f),h*.13f,p,style=Stroke(1.2.dp.toPx()))
                }
            }
        }
        val glow=h*(.84f+.15f*sin(time)+strength*.6f)
        drawCircle(Brush.radialGradient(listOf(high.copy(.54f),Color.Transparent),end,glow),glow,end)
        rotate(11f*sin(time)+120*strength,end){ star(end,h*(.6f+strength*.3f),high) }
        if(strength>0f)for(i in 0..6) {
            val a=i*2.39f+time*.2f
            val point=end+Offset(cos(a),sin(a))*h*(2.4f-1.6f*strength)
            star(point,h*.2f*strength,lerp(high,Color.White,.3f).copy(strength))
        }
    }
}

/**
 * Score towards the target of the current fight. The bar turns gold once the target is reached; crossing it flashes once.
 * [animate] off means the caller already counts the score up. A new [surge] sends a short pulse through the bar.
 */
@Composable fun TargetGauge(score:Double,target:Double,modifier:Modifier=Modifier,label:String="Ziel",animate:Boolean=true,surge:Int=0) {
    val calm=LocalCalm.current
    val fraction=(score/target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)
    val shown by animateFloatAsState(fraction,if(calm || !animate)snap() else spring(.78f,190f),label="Zielbalken")
    val done=score>=target
    val flash=remember { Animatable(0f) }
    var reached by remember { mutableStateOf(done) }
    LaunchedEffect(done) {
        if(done && !reached && !calm) { flash.snapTo(1f);flash.animateTo(0f,tween(900,easing=LinearOutSlowInEasing)) }
        reached=done
    }
    LaunchedEffect(surge) {
        if(surge>0 && !calm && flash.value<.5f) { flash.snapTo(.55f);flash.animateTo(0f,tween(520,easing=LinearOutSlowInEasing)) }
    }
    // Every gain makes the bar wobble like a liquid that was poured in.
    val wobble=remember { Animatable(0f) }
    var last by remember { androidx.compose.runtime.mutableDoubleStateOf(score) }
    LaunchedEffect(score) {
        if(score>last && !calm){ wobble.snapTo(1f);wobble.animateTo(0f,spring(.22f,260f)) }
        last=score
    }
    val fill=if(done)Honey else Volt
    val track=Haze.copy(.18f)
    val gap=Night.copy(.4f)
    val t by (LocalWave.current ?: drift(2850))
    Column(modifier.fillMaxWidth().semantics(mergeDescendants=true) {
        contentDescription="$label ${number(score)} von ${number(target)}"
        progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
    },verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.Bottom) {
            Label(label,Haze,Modifier.weight(1f))
            Digit(number(score),18,if(done)Honey else Milk,Modifier.graphicsLayer {
                scaleX=1f+.16f*flash.value;scaleY=scaleX;transformOrigin=TransformOrigin(1f,1f)
            })
            Text(" / "+number(target),color=Haze,style=digits,fontSize=14.sp)
        }
        Canvas(Modifier.fillMaxWidth().height(12.dp).graphicsLayer { scaleY=1f+.3f*flash.value+.45f*wobble.value;scaleX=1f-.012f*wobble.value }) {
            val r=CornerRadius(size.height/2)
            drawRoundRect(track,cornerRadius=r)
            if(shown>0f) {
                val w=size.width*shown
                // A soft glow under the head of the bar breathes with the shimmer.
                if(!calm)drawOval(Brush.radialGradient(listOf(fill.copy(.28f+.12f*kotlin.math.sin(t*6.2832f)),Color.Transparent),
                    Offset(w,size.height/2),size.height*1.6f),Offset(w-size.height*1.6f,-size.height*.3f),Size(size.height*3.2f,size.height*1.6f))
                drawRoundRect(Brush.horizontalGradient(listOf(fill.copy(.7f),fill)),size=Size(w,size.height),cornerRadius=r)
                val x=(w*((t*1.7f)%1f))
                if(!calm && w>24f)drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(.35f),Color.Transparent),
                    x-18f,x+18f),Offset(max(0f,x-18f),0f),Size(min(36f,w-max(0f,x-18f)),size.height))
                if(flash.value>0f) {
                    drawRoundRect(Color.White.copy(.5f*flash.value),size=Size(w,size.height),cornerRadius=r)
                    // The glow stays a flat oval around the head of the bar, never over the numbers above it.
                    val g=size.height*(1.1f+1.6f*flash.value)
                    drawOval(Brush.radialGradient(listOf(Color.White.copy(.8f*flash.value),fill.copy(.45f*flash.value),Color.Transparent),
                        Offset(w,size.height/2),g),Offset(w-g,size.height*-.2f),Size(2*g,size.height*1.4f))
                }
            }
            for(q in 1..3)drawLine(gap,Offset(size.width*q/4,2f),Offset(size.width*q/4,size.height-2f),1.dp.toPx())
        }
    }
}

/** Energy (blue) times focus (red): the printed value of a card or the running value of an ignition. */
@Composable fun Thrust(energy:Double,focus:Double,size:Int=16,modifier:Modifier=Modifier,highlight:Int=0) {
    Row(modifier.semantics(mergeDescendants=true) { contentDescription="${number(energy)} Energie mal ${fmt(focus)} Fokus" },
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        val e=Volt
        val f=Flare
        Box(Modifier.clip(RoundedCornerShape(9.dp)).background(if(highlight==1)e else e.copy(.18f)).padding(horizontal=7.dp,vertical=2.dp)) {
            Digit(number(energy),size,if(highlight==1)Ink else e)
        }
        Text("×",color=Haze,fontSize=size.sp,fontWeight=FontWeight.Bold)
        Box(Modifier.clip(RoundedCornerShape(9.dp)).background(if(highlight==2)f else f.copy(.18f)).padding(horizontal=7.dp,vertical=2.dp)) {
            Digit(fmt(focus),size,if(highlight==2)Ink else f)
        }
    }
}
/** The running series: hits in a row and the focus factor the next hit brings. Pops on every new hit. */
@Composable fun StreakBadge(streak:Int,modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val pop=remember { Animatable(1f) }
    LaunchedEffect(streak) { if(!calm && streak>0){ pop.snapTo(1.28f);pop.animateTo(1f,spring(.34f,420f)) } }
    val next=streakFactor(streak+1)
    val tone=if(streak>=2)Flare else Honey
    val shape=RoundedCornerShape(12.dp)
    Row(modifier.graphicsLayer { scaleX=pop.value;scaleY=pop.value }.clip(shape).background(tone.copy(.15f)).border(1.dp,tone.copy(.4f),shape)
        .semantics(mergeDescendants=true) { contentDescription="Serie $streak. Nächster Treffer: Fokus mal ${factorText(next)}" }
        .padding(horizontal=8.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        Glyph(19,tone,Modifier.size(14.dp))
        Digit("$streak",15,tone)
        Text("×"+factorText(next),color=Milk.copy(.78f),style=digits,fontSize=11.sp,maxLines=1)
    }
}
internal fun fmt(x:Double):String=if(abs(x-round(x))<.05)round(x).toLong().toString() else String.format(java.util.Locale.GERMANY,"%.1f",x)

private fun icon(kind:StepKind)=when(kind) {
    StepKind.BASE->19; StepKind.CHAIN->2; StepKind.SEAL->9; StepKind.STREAK->G.TARGET; StepKind.MODULE->15
    StepKind.EDITION->8; StepKind.PENALTY->6; StepKind.SHIELD->G.SHIELD; StepKind.MONEY->G.COIN; StepKind.RESULT->25
}
@Composable private fun stepColor(kind:StepKind)=when(kind) {
    StepKind.MODULE->Volt; StepKind.SEAL,StepKind.STREAK->Flare; StepKind.PENALTY->Rose; StepKind.EDITION->Iris
    StepKind.MONEY->Sea; else->Honey
}

/** Dwell time per step: slow at first, then faster and faster, like a counter gathering speed. Long cascades are squeezed. */
internal fun cascadeTimes(n:Int,speed:Int):LongArray {
    val first=if(speed>=2)250.0 else 440.0
    val least=if(speed>=2)75.0 else 125.0
    val raw=DoubleArray(n) { k->max(least,first*.8.pow(k)) }
    val cap=if(speed>=2)1900.0 else 3300.0
    // Only the part above 60 ms shrinks: the order stays, no step gets shorter than 60 ms.
    val floor=60.0
    val squeeze=((cap-floor*n)/(raw.sum()-floor*n).coerceAtLeast(1.0)).coerceIn(0.0,1.0)
    return LongArray(n) { k->(floor+(raw[k]-floor)*squeeze).roundToLong() }
}

/** The thrust after step [k]: energy times focus, after the last step the floored gain. */
internal fun Ignition.thrustAt(k:Int):Double {
    if(k<0 || !correct)return 0.0
    val s=steps[k]
    return if(s.kind==StepKind.RESULT)gain else max(0.0,s.energy*s.focus)
}

/**
 * What a step changed, as short tags: energy ("+15", second = false) and focus ("+3" or "×2", second = true).
 * Tags the label already shows, such as "Lernfokus ×2", stay out.
 */
internal fun stepChanges(prev:Step?,s:Step):List<Pair<String,Boolean>> {
    if(prev==null || s.kind==StepKind.RESULT || s.kind==StepKind.PENALTY || s.kind==StepKind.SHIELD)return emptyList()
    val out=ArrayList<Pair<String,Boolean>>()
    val de=s.energy-prev.energy
    if(abs(de)>=.5)out+=(if(de>0)"+"+fmt(de) else "−"+fmt(-de)) to false
    val times=if(s.times>0)s.times else 1.0
    val added=s.focus/times-prev.focus
    if(abs(added)>=.05)out+=(if(added>0)"+"+fmt(added) else "−"+fmt(-added)) to true
    if(abs(times-1)>1e-9)out+=("×"+factorText(times)) to true
    return out.filter { it.first !in s.label }
}

/** The pop of a step: bigger jumps kick harder, a loss shrinks for a moment. */
private fun kickOf(ratio:Double)=if(ratio<.999)-.07f else (.04+.22*(ln(ratio)/ln(4.0)).coerceIn(0.0,1.0)).toFloat()

/** A readout in the colour of its channel; it lights up while its value changes. */
@Composable private fun Channel(text:String,color:Color,lit:Boolean,scale:Float) {
    Box(Modifier.graphicsLayer { scaleX=scale;scaleY=scale }.clip(RoundedCornerShape(12.dp)).background(if(lit)color else color.copy(.16f))
        .padding(horizontal=9.dp,vertical=3.dp)) { Digit(text,20,if(lit)Ink else color) }
}

/**
 * The ignition counts up step by step: card, mixing, seals, series and modules from left to right.
 * Every step pushes energy (blue) or focus (red) and with them the thrust, which climbs the target gauge at once,
 * faster and faster, with a tick that grows stronger. The last step lands with a knock; crossing the target flashes.
 * A tap during the count jumps to the end, a tap afterwards opens the steps. Reduced motion shows the result at once.
 */
@Composable fun IgnitionCascade(ig:Ignition,target:Double,speed:Int=1,modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val steps=ig.steps
    val n=steps.size
    val counting=ig.correct && !calm && n>1
    val staged=counting || (ig.penalty>0 && !calm)
    var replay by remember(ig) { mutableIntStateOf(0) }
    var open by remember(ig) { mutableStateOf(false) }
    var rushed by remember(ig,replay) { mutableStateOf(false) }
    var index by remember(ig,replay) { mutableIntStateOf(if(counting)0 else n-1) }
    var done by remember(ig,replay) { mutableStateOf(!staged) }
    var landed by remember(ig,replay) { mutableStateOf(false) }
    val roll=remember(ig,replay) { Animatable(if(counting)0f else 1f) }
    val kick=remember(ig,replay) { Animatable(0f) }
    val crossing=ig.before<target && ig.after>=target
    fun land() {
        if(landed)return
        landed=true
        when {
            ig.correct->{ fx.land(crossing);fx.cue(if(crossing)Cue.DAY else Cue.HIT_A,haptic=false) }
            ig.skipped->fx.tick(.35f)
            else->fx.cue(Cue.LEARN)
        }
    }
    LaunchedEffect(ig,replay,rushed) {
        if(!counting || rushed) {
            if(!rushed && staged)delay(380)
            index=n-1;roll.snapTo(1f);kick.snapTo(0f);done=true
            land()
            return@LaunchedEffect
        }
        val times=cascadeTimes(n,speed)
        for(k in 0 until n) {
            index=k
            roll.snapTo(0f)
            val from=ig.thrustAt(k-1)
            val to=ig.thrustAt(k)
            val ratio=if(from>0)to/from else 2.0
            val heavy=k>0 && (steps[k].times>=1.5 || ratio>=1.8)
            fx.tick(.2f+.8f*k/(n-1).coerceAtLeast(1),heavy)
            if(heavy)fx.cue(Cue.SPARK)
            launch { kick.snapTo(kickOf(ratio));kick.animateTo(0f,spring(.32f,420f)) }
            roll.animateTo(1f,tween((times[k]*.7).toInt().coerceAtLeast(40),easing=FastOutSlowInEasing))
            delay((times[k]*.3).toLong())
        }
        delay(if(speed>=2)110 else 200)
        done=true
        land()
    }
    val current=steps[index]
    val previous=steps.getOrNull(index-1)
    val r=roll.value
    val thrust=ig.thrustAt(index-1)+(ig.thrustAt(index)-ig.thrustAt(index-1))*r
    val score=when { ig.correct->ig.before+thrust; done->ig.after; else->ig.before }
    val fresh=steps.any { it.kind==StepKind.SHIELD } && !ig.shield
    val tone=when { ig.correct->Honey; ig.penalty>0->Rose; ig.skipped->Iris; ig.shield || fresh->Sea; else->Rose }
    val spoken=when {
        ig.correct && done->"Zündung: Schub plus ${number(ig.gain)}. Ziel ${number(ig.after)} von ${number(target)}"
        ig.correct->"Zündung läuft"
        else->"${missTitle(ig,fresh)}. ${missText(ig,fresh)} Ziel ${number(score)} von ${number(target)}"
    }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(Brush.verticalGradient(listOf(tone.copy(.10f),tone.copy(.03f)))),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Column(Modifier.fillMaxWidth().testTag("ignition")
            .clickable(onClickLabel=if(done)(if(open)"Schritte schließen" else "Schritte zeigen") else "Überspringen") {
                if(!done)rushed=true else open=!open
            }
            .clearAndSetSemantics {
                contentDescription=spoken
                if(done)liveRegion=LiveRegionMode.Polite
                progressBarRangeInfo=ProgressBarRangeInfo((score/target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f),0f..1f)
                onClick(if(done)(if(open)"Schritte schließen" else "Schritte zeigen") else "Überspringen") {
                    if(!done)rushed=true else open=!open
                    true
                }
            }
            .padding(start=14.dp,end=14.dp,top=12.dp,bottom=if(open)4.dp else 12.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            if(ig.correct) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(icon(current.kind),stepColor(current.kind),Modifier.size(20.dp).graphicsLayer { rotationZ=kick.value*120f })
                    AnimatedContent(index,Modifier.weight(1f).clipToBounds(),transitionSpec={
                        if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
                        else (slideInVertically(tween(150)) { it }+fadeIn(tween(110))) togetherWith (slideOutVertically(tween(120)) { -it }+fadeOut(tween(80)))
                    },label="Schritt") { k->
                        val s=steps[k]
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                            BasicText(if(s.kind==StepKind.RESULT)"Schub" else s.label,Modifier.weight(1f,fill=false),
                                TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=15.sp,lineHeight=19.sp),
                                maxLines=1,autoSize=TextAutoSize.StepBased(11.sp,15.sp,.5.sp))
                            for((text,focus) in stepChanges(steps.getOrNull(k-1),s))
                                Text(text,color=if(focus)Flare else Volt,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1)
                        }
                    }
                }
                val changedE=previous!=null && current.energy!=previous.energy && !done
                val changedF=previous!=null && current.focus!=previous.focus && !done
                val e=(previous?.energy ?: current.energy)+(current.energy-(previous?.energy ?: current.energy))*r
                val f=(previous?.focus ?: current.focus)+(current.focus-(previous?.focus ?: current.focus))*r
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Channel(number(max(0.0,e)),Volt,changedE,if(changedE)1f+kick.value else 1f)
                    Text("×",Modifier.padding(horizontal=6.dp),Haze,fontSize=18.sp,fontWeight=FontWeight.Bold)
                    Channel(fmt(max(0.0,f)),Flare,changedF,if(changedF)1f+kick.value else 1f)
                    Text("=",Modifier.padding(start=10.dp,end=8.dp),Haze,fontSize=18.sp,fontWeight=FontWeight.Bold)
                    BasicText("+"+number(thrust),Modifier.weight(1f).graphicsLayer {
                        scaleX=1f+kick.value*.8f;scaleY=scaleX;transformOrigin=TransformOrigin(1f,.5f)
                    },numerals.copy(color=if(done)Honey else Milk,fontWeight=FontWeight.Bold,fontSize=30.sp,lineHeight=34.sp,
                        textAlign=androidx.compose.ui.text.style.TextAlign.End),maxLines=1,autoSize=TextAutoSize.StepBased(15.sp,30.sp,1.sp))
                }
            } else {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Glyph(when { ig.skipped->22; ig.shield || fresh->G.SHIELD; else->6 },tone,Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(missTitle(ig,fresh),color=tone,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp)
                        Copy(missText(ig,fresh),Milk.copy(.78f),13)
                    }
                    if(ig.penalty>0)Digit("−"+number(ig.penalty),20,Rose)
                }
            }
            TargetGauge(score,target,animate=!ig.correct,surge=if(done && ig.correct)1 else 0)
            if(ig.correct)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                repeat(n) { k->
                    Box(Modifier.weight(1f).height(3.dp).background(if(k<=index)stepColor(steps[k].kind) else Haze.copy(.18f),CircleShape))
                }
            }
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start=14.dp,end=14.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                for((k,s) in steps.withIndex())Line {
                    Glyph(icon(s.kind),if(k==index)stepColor(s.kind) else Haze,Modifier.size(18.dp))
                    Copy(s.label,if(k==index)Milk else Haze,14,Modifier.weight(1f))
                    if(s.kind==StepKind.PENALTY)Digit(number(-s.energy),14,Rose)
                    else if(s.kind!=StepKind.RESULT || ig.correct)Text(number(s.energy)+" × "+fmt(s.focus),color=Haze,style=digits,fontSize=13.sp)
                }
                if(!calm && ig.correct)TextButton({replay++}) { Glyph(20,Iris,Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Erneut abspielen") }
            }
        }
    }
}
private fun missTitle(ig:Ignition,fresh:Boolean)=when {
    ig.skipped->"Weiß ich nicht"
    ig.shield->"Abgefangen"
    fresh->"Neue Karte"
    ig.penalty>0->"Abzug"
    else->"Kein Schub"
}
private fun missText(ig:Ignition,fresh:Boolean)=when {
    ig.skipped->"Der Zug ist verbraucht, deine Serie bleibt."
    ig.shield->ig.steps.first { it.kind==StepKind.SHIELD }.label.substringBefore(" · ")+". Deine Serie bleibt."
    fresh->"Erste Begegnung: kein Schub, aber deine Serie bleibt."
    ig.penalty>0->"Die Auditorin nimmt 25 % deines Kampfstands."
    else->"Diesmal kein Schub. Die Serie beginnt von vorn."
}
