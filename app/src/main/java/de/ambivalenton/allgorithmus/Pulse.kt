package de.ambivalenton.allgorithmus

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

/** Score towards the target of the current fight. The bar turns gold once the target is reached. */
@Composable fun TargetGauge(score:Double,target:Double,modifier:Modifier=Modifier,label:String="Ziel") {
    val calm=LocalCalm.current
    val fraction=(score/target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)
    val shown by animateFloatAsState(fraction,if(calm)snap() else spring(.78f,190f),label="Zielbalken")
    val done=score>=target
    val fill=if(done)Honey else Volt
    val track=Haze.copy(.18f)
    val gap=Night.copy(.4f)
    val t by (LocalWave.current ?: drift(2850))
    Column(modifier.fillMaxWidth().semantics(mergeDescendants=true) {
        contentDescription="$label ${number(score)} von ${number(target)}"
        progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
    },verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.Bottom) {
            Label(label.uppercase(),Haze,Modifier.weight(1f))
            Digit(number(score),18,if(done)Honey else Milk)
            Text(" / "+number(target),color=Haze,style=digits,fontSize=14.sp)
        }
        Canvas(Modifier.fillMaxWidth().height(12.dp)) {
            val r=CornerRadius(size.height/2)
            drawRoundRect(track,cornerRadius=r)
            if(shown>0f) {
                val w=size.width*shown
                drawRoundRect(Brush.horizontalGradient(listOf(fill.copy(.7f),fill)),size=Size(w,size.height),cornerRadius=r)
                val x=(w*((t*1.7f)%1f))
                if(!calm && w>24f)drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(.35f),Color.Transparent),
                    x-18f,x+18f),Offset(max(0f,x-18f),0f),Size(min(36f,w-max(0f,x-18f)),size.height))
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

/**
 * The ignition plays step by step: card, chain, seals, series, modules from left to right.
 * Energy is counted in blue, focus in red, and the product lands on the target gauge.
 */
@Composable fun IgnitionCascade(ig:Ignition,target:Double,speed:Int=1,modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val steps=ig.steps
    val n=steps.size
    var replay by remember(ig) { mutableIntStateOf(0) }
    var open by remember(ig) { mutableStateOf(false) }
    val clock=remember(ig,replay) { Animatable(if(calm)n.toFloat() else 0f) }
    LaunchedEffect(clock) {
        if(!calm) {
            val per=(if(speed>=2)120 else 230).coerceAtMost(2400/n.coerceAtLeast(1))
            clock.animateTo(n.toFloat(),tween(per*n,easing=LinearEasing))
        }
    }
    val index=floor(clock.value).toInt().coerceIn(0,n-1)
    val done=clock.value>=n
    LaunchedEffect(index,done) {
        if(calm)return@LaunchedEffect
        val step=steps[index]
        when {
            done && ig.correct->fx.cue(if(ig.gain>=target)Cue.DAY else Cue.HIT_A)
            done && ig.penalty>0->fx.cue(Cue.LEARN)
            !done && step.kind==StepKind.MODULE->fx.cue(Cue.SPARK)
        }
    }
    val current=steps[index]
    val previous=steps.getOrNull(index-1)
    val shownGain=if(done)ig.gain else 0.0
    val tone=when { ig.correct->Honey; ig.penalty>0->Rose; else->Haze }
    val pop by animateFloatAsState(if(done && !calm)1f else 0f,if(calm)snap() else spring(.38f,260f),label="Schub")
    val volt=Volt
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
        .background(Brush.linearGradient(listOf(Panel,tone.copy(.13f))))
        .border(1.dp,tone.copy(.35f),RoundedCornerShape(26.dp))
        .drawBehind {
            if(pop<=0f || !ig.correct)return@drawBehind
            val o=Offset(size.width*.82f,size.height*.18f)
            for(k in 0 until 18) {
                val a=k*2.39996f
                val d=(18+pop*(40+7*(k%5))).dp.toPx()
                star(o+Offset(cos(a),sin(a))*d,(2+2*(k%3)).dp.toPx()*(1.2f-pop*.6f),(if(k%2==0)tone else volt).copy(.8f*(1.4f-pop).coerceIn(0f,1f)))
            }
        }
        .testTag("ignition").clickable { open=!open }.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Column(Modifier.weight(1f)) {
                Label(when { ig.correct->"ZÜNDUNG"; ig.skipped->"WEISS ICH NICHT"; ig.shield->"ABGEFANGEN"; ig.penalty>0->"ABZUG"; else->"KEIN SCHUB" },tone)
                AnimatedContent(current.label,Modifier.clipToBounds(),transitionSpec={
                    if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
                    else (slideInVertically { it/2 }+fadeIn()) togetherWith (slideOutVertically { -it/2 }+fadeOut())
                },label="Schritt") { text-> Copy(text,Milk,15) }
            }
            Glyph(icon(current.kind),tone,Modifier.size(26.dp).graphicsLayer { rotationZ=if(calm)0f else (clock.value%1f)*20f })
        }
        if(ig.correct || ig.skipped || current.kind!=StepKind.PENALTY) {
            val e=if(current.kind==StepKind.RESULT && !ig.correct)0.0 else current.energy
            val f=if(current.kind==StepKind.RESULT && !ig.correct)0.0 else current.focus
            val highlight=when {
                previous==null->0
                current.energy!=previous.energy->1
                current.focus!=previous.focus->2
                else->0
            }
            Thrust(e,f,20,highlight=if(done)0 else highlight)
        }
        if(ig.penalty>0)Line {
            Glyph(6,Rose,Modifier.size(20.dp))
            Copy("Abzug vom Kampfstand",Rose,14,Modifier.weight(1f))
            Digit("−"+number(ig.penalty),20,Rose)
        }
        AnimatedVisibility(done && ig.correct) {
            Line(Modifier.graphicsLayer { scaleX=1f+.12f*pop*(1-pop);scaleY=scaleX }) {
                Title("Schub",22,Honey,Modifier.weight(1f))
                Digit("+"+number(shownGain),30,Honey)
            }
        }
        if(done)TargetGauge(ig.after,target)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            repeat(n) { k->
                val c=steps[k]
                val color=when(c.kind){StepKind.MODULE->Volt;StepKind.SEAL,StepKind.STREAK->Flare;StepKind.PENALTY->Rose;StepKind.EDITION->Iris;StepKind.MONEY->Sea;else->Honey}
                Box(Modifier.weight(1f).height(4.dp).background(if(k<=index)color else Haze.copy(.18f),CircleShape))
            }
        }
        AnimatedVisibility(open) {
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                for((k,s) in steps.withIndex())Line {
                    Glyph(icon(s.kind),if(k==index)Honey else Haze,Modifier.size(18.dp))
                    Copy(s.label,if(k==index)Milk else Haze,14,Modifier.weight(1f))
                    if(s.kind==StepKind.PENALTY)Digit(number(-s.energy),14,Rose)
                    else if(s.kind!=StepKind.RESULT || ig.correct)Text(number(s.energy)+" × "+fmt(s.focus),color=Haze,style=digits,fontSize=13.sp)
                }
                if(!calm)TextButton({replay++}) { Glyph(20,Iris,Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Erneut abspielen") }
            }
        }
    }
}
