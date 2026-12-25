package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/*
 * The start page looks at the chosen pilot's rocket from close by: a piece of the hull with its round window, the
 * nose narrowing above it and the rest fading out below. Behind the glass the pilot floats in the cabin and keeps
 * busy: waving, winking, laughing, nodding, thinking, peeking, knocking on the glass, drawing a smiley into their breath
 * and more. The figures are the same as everywhere else; only their pose and expression change.
 */

/** Where the pilot waits while the smiley gets the free half of the glass. */
internal val ASIDE=Offset(-3.1f,-1f)
internal const val ASIDE_NEAR=.86f
internal val MIST=Offset(3.5f,2.9f)

/** Everything the pilot in the window is doing right now. */
internal class Crew {
    /** Position in design units of the rocket, scale (closer to the glass above 1) and tilt in degrees. */
    val x=Animatable(0f)
    val y=Animatable(0f)
    val near=Animatable(1f)
    val tilt=Animatable(0f)
    /** Arm angles as in [Pose], and how strongly each arm swings back and forth. */
    val armL=Animatable(160f)
    val armR=Animatable(160f)
    val swingL=Animatable(0f)
    val swingR=Animatable(0f)
    val lookX=Animatable(0f)
    val lookY=Animatable(0f)
    /** Strength of a nod, a bounce and a sway, each an oscillation. */
    val nod=Animatable(0f)
    val bounce=Animatable(0f)
    val sway=Animatable(0f)
    /** Breath on the glass, the smiley drawn into it, and a knock. */
    val fog=Animatable(0f)
    val doodle=Animatable(0f)
    val knock=Animatable(0f)
    var mood by mutableStateOf(Mood.CALM)
    var shut by mutableStateOf(false)
    var gasp by mutableStateOf(false)
    val mutex=MutatorMutex()

    suspend fun arms(l:Float,r:Float,millis:Int=320)=coroutineScope {
        launch { armL.animateTo(l,tween(millis,easing=FastOutSlowInEasing)) }
        armR.animateTo(r,tween(millis,easing=FastOutSlowInEasing))
    }
    suspend fun look(x:Float,y:Float,millis:Int=280)=coroutineScope {
        launch { lookX.animateTo(x,tween(millis)) }
        lookY.animateTo(y,tween(millis))
    }
    /** Back to floating calmly. */
    suspend fun rest()=coroutineScope {
        mood=Mood.CALM;shut=false;gasp=false
        launch { arms(160f,160f,420) }
        launch { look(0f,0f,320) }
        launch { swingL.animateTo(0f,tween(260)) }
        launch { swingR.animateTo(0f,tween(260)) }
        launch { nod.animateTo(0f,tween(260)) }
        launch { bounce.animateTo(0f,tween(260)) }
        launch { sway.animateTo(0f,tween(300)) }
        launch { x.animateTo(0f,spring(.7f,140f)) }
        launch { y.animateTo(0f,spring(.7f,140f)) }
        launch { near.animateTo(1f,spring(.7f,160f)) }
        tilt.animateTo(0f,spring(.7f,120f))
    }
}

/** A friendly hello: the arm up, a big wave and a smile. */
private suspend fun Crew.wave() {
    mood=Mood.HAPPY
    coroutineScope {
        launch { tilt.animateTo(-6f,tween(300)) }
        launch { swingR.animateTo(24f,tween(300)) }
        arms(160f,62f)
    }
    delay(1700)
}

private suspend fun Crew.wink() {
    look(.35f,-.1f)
    coroutineScope {
        launch { tilt.animateTo(9f,spring(.5f,200f)) }
        mood=Mood.DELIGHT
        arms(160f,120f)
    }
    delay(1100)
}

private suspend fun Crew.cheer() {
    mood=Mood.CHEER
    coroutineScope {
        launch { swingL.animateTo(10f,tween(200)) }
        launch { swingR.animateTo(10f,tween(200)) }
        launch { bounce.animateTo(.9f,tween(250)) }
        arms(16f,16f,260)
    }
    delay(1500)
}

private suspend fun Crew.laugh() {
    mood=Mood.CHEER
    shut=true
    coroutineScope {
        launch { tilt.animateTo(-8f,spring(.5f,180f)) }
        launch { bounce.animateTo(.45f,tween(200)) }
        arms(128f,128f)
    }
    delay(1600)
    shut=false
}

private suspend fun Crew.nodAlong() {
    mood=Mood.HAPPY
    look(0f,.2f)
    nod.animateTo(1f,tween(220))
    delay(1300)
    nod.animateTo(0f,tween(260))
}

private suspend fun Crew.lookAround() {
    look(-1f,-.25f,360);delay(650)
    look(1f,-.35f,480);delay(750)
    look(.2f,.5f,360);delay(500)
}

/** Hand to the chin, eyes up, then the idea: a raised finger and a grin. */
private suspend fun Crew.think() {
    mood=Mood.FOCUS
    coroutineScope {
        launch { look(.65f,-.75f,420) }
        launch { tilt.animateTo(7f,tween(420)) }
        arms(160f,132f,420)
    }
    delay(1700)
    gasp=true
    arms(160f,8f,180)
    delay(350)
    gasp=false
    mood=Mood.HAPPY
    delay(900)
}

private suspend fun Crew.surprise() {
    gasp=true
    coroutineScope {
        launch { near.animateTo(1.1f,spring(.4f,500f)) }
        launch { y.animateTo(-.8f,spring(.4f,500f)) }
        arms(92f,92f,160)
    }
    delay(800)
    gasp=false
    mood=Mood.HAPPY
    delay(700)
}

/** Ducks out of sight below the window and pops back up. */
private suspend fun Crew.peekaboo() {
    look(0f,1f,200)
    y.animateTo(11f,tween(420,easing=FastOutSlowInEasing))
    delay(900)
    mood=Mood.CHEER
    gasp=true
    coroutineScope {
        launch { arms(30f,30f,200) }
        y.animateTo(-.4f,spring(.38f,260f))
    }
    look(0f,0f)
    delay(500)
    gasp=false
    delay(700)
}

/** Comes close and knocks on the glass twice. */
private suspend fun Crew.knockKnock() {
    mood=Mood.HAPPY
    coroutineScope {
        launch { near.animateTo(1.22f,spring(.7f,160f)) }
        launch { x.animateTo(-1f,tween(300)) }
        arms(160f,70f)
    }
    repeat(2) {
        armR.animateTo(52f,tween(90))
        knock.snapTo(0f)
        coroutineScope {
            launch { knock.animateTo(1f,tween(520,easing=LinearEasing)) }
            armR.animateTo(70f,tween(140))
        }
        delay(80)
    }
    delay(500)
}

/** Breathes on the glass, moves aside and draws a smiley into the mist. */
private suspend fun Crew.breathe() {
    coroutineScope {
        launch { near.animateTo(1.32f,spring(.8f,150f)) }
        launch { x.animateTo(1.2f,tween(300)) }
        launch { look(0f,0f) }
        gasp=true
        delay(250)
        fog.animateTo(1f,tween(700))
    }
    gasp=false
    mood=Mood.HAPPY
    coroutineScope {
        launch { near.animateTo(ASIDE_NEAR,tween(420)) }
        launch { y.animateTo(ASIDE.y,tween(420)) }
        x.animateTo(ASIDE.x,tween(420))
    }
    mood=Mood.FOCUS
    coroutineScope {
        launch { swingR.animateTo(9f,tween(200)) }
        launch { look(.9f,.35f) }
        launch { arms(160f,88f) }
        doodle.animateTo(1f,tween(1700,easing=LinearEasing))
    }
    swingR.animateTo(0f,tween(200))
    mood=Mood.DELIGHT
    coroutineScope {
        launch { arms(160f,160f) }
        look(0f,0f)
    }
    delay(1100)
    fog.animateTo(0f,tween(2200))
    doodle.snapTo(0f)
}

private suspend fun Crew.yawn() {
    shut=true
    gasp=true
    coroutineScope {
        launch { tilt.animateTo(-5f,tween(600)) }
        arms(10f,14f,600)
    }
    delay(1100)
    gasp=false
    arms(160f,160f,600)
    delay(300)
    shut=false
}

private suspend fun Crew.shrug() {
    mood=Mood.HAPPY
    coroutineScope {
        launch { tilt.animateTo(10f,spring(.5f,200f)) }
        launch { look(-.6f,0f) }
        arms(102f,102f,240)
    }
    delay(900)
    look(.6f,0f)
    tilt.animateTo(-8f,spring(.5f,200f))
    delay(700)
}

private suspend fun Crew.dance() {
    mood=Mood.CHEER
    coroutineScope {
        launch { sway.animateTo(1f,tween(300)) }
        launch { bounce.animateTo(.5f,tween(300)) }
        arms(40f,140f,260)
    }
    repeat(3) {
        arms(140f,40f,330)
        arms(40f,140f,330)
    }
}

/** Zero gravity: a slow somersault with a happy face at the end. */
private suspend fun Crew.tumble() {
    gasp=true
    arms(70f,70f,200)
    tilt.animateTo(360f,tween(1500,easing=FastOutSlowInEasing))
    tilt.snapTo(0f)
    gasp=false
    mood=Mood.DELIGHT
    delay(700)
}

/** Points down at the start key, eyes on it, then back with a grin. */
private suspend fun Crew.pointDown() {
    mood=Mood.HAPPY
    coroutineScope {
        launch { look(.5f,1f) }
        launch { x.animateTo(-1.2f,tween(320)) }
        arms(160f,138f,320)
    }
    delay(1400)
    look(0f,0f)
    delay(400)
}

private suspend fun Crew.doze() {
    shut=true
    coroutineScope {
        launch { tilt.animateTo(12f,tween(1200)) }
        launch { y.animateTo(.8f,tween(1200)) }
        arms(168f,168f,1200)
    }
    delay(900)
    gasp=true
    shut=false
    coroutineScope {
        launch { tilt.animateTo(0f,spring(.4f,400f)) }
        y.animateTo(0f,spring(.4f,400f))
    }
    delay(300)
    gasp=false
    mood=Mood.HAPPY
    delay(600)
}

private suspend fun Crew.blowKiss() {
    mood=Mood.DELIGHT
    arms(160f,140f,260)
    delay(300)
    arms(160f,40f,220)
    delay(700)
}

private val idles:List<suspend Crew.()->Unit> = listOf(
    Crew::wave,Crew::wink,Crew::cheer,Crew::laugh,Crew::nodAlong,Crew::lookAround,Crew::think,Crew::surprise,
    Crew::peekaboo,Crew::knockKnock,Crew::breathe,Crew::yawn,Crew::shrug,Crew::dance,Crew::tumble,Crew::pointDown,
    Crew::doze,Crew::blowKiss
)

/** Lets the content draw [extra] further down than its own height, behind what follows below it. */
fun Modifier.spill(extra:Dp)=layout { measurable,constraints->
    val more=extra.roundToPx()
    val height=constraints.maxHeight
    val placeable=measurable.measure(constraints.copy(minHeight=height+more,maxHeight=height+more))
    layout(placeable.width,height) { placeable.place(0,0) }
}

/**
 * The close-up of [p]'s rocket with the pilot behind the window. The canvas reaches [spill] below its slot and the
 * hull fades out there. A tap on the window gets a reaction.
 */
@Composable fun Porthole(p:Pilot,open:Boolean,spill:Dp,modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val fx=LocalSound.current
    val light=Night.luminance()>.5f
    val crew=remember(p) { Crew() }
    val scope=rememberCoroutineScope()
    val window=remember { arrayOf(Rect.Zero) }
    LaunchedEffect(crew,calm) {
        if(calm)return@LaunchedEffect
        val rnd=Random(p.ordinal*131+System.nanoTime().toInt())
        var last=-1
        delay(350)
        var first=true
        while(true) {
            val pick=if(first)0 else {
                var k=rnd.nextInt(idles.size)
                if(k==last)k=(k+1)%idles.size
                k
            }
            first=false
            last=pick
            try {
                crew.mutex.mutate(MutatePriority.Default) {
                    idles[pick](crew)
                    crew.rest()
                }
            } catch(e:CancellationException) {
                ensureActive()
            }
            delay(900L+rnd.nextLong(1800))
        }
    }
    Canvas(modifier
        .graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen)
        .testTag("porthole")
        .semantics {
            contentDescription=p.title
            if(crew.mood!=Mood.CALM)stateDescription=crew.mood.description
        }
        .pointerInput(p,calm) {
            detectTapGestures { at->
                if(window[0].contains(at)) {
                    fx.cue(p.signature,haptic=false)
                    if(calm)return@detectTapGestures
                    fx.tick(.4f)
                    scope.launch {
                        try {
                            crew.mutex.mutate(MutatePriority.UserInput) {
                                crew.rest()
                                listOf<suspend Crew.()->Unit>(Crew::surprise,Crew::laugh,Crew::tumble,Crew::cheer,Crew::wink)
                                    .random()(crew)
                                crew.rest()
                            }
                        } catch(_:CancellationException) {}
                    }
                }
            }
        }) {
        val t=clock.value
        val w=size.width
        val full=size.height
        val h=full-spill.toPx()
        // Preserve the arrow lanes beside the widest ornaments, including on narrow screens.
        val decorated=Feasts.now!=null || Eggs.signs.week
        val k=min(w*(if(decorated).222f else .25f),h*(if(decorated).287f else .31f))/WINDOW
        val drift=if(calm)0f else 1f
        val c=Offset(w/2,h*.56f+sin(t*.9f)*2.dp.toPx()*drift)
        window[0]=Rect(c,GLASS*k)
        // A few stars behind the hull.
        val rnd=Random(17)
        repeat(18) {
            val s=Offset(rnd.nextFloat()*w,rnd.nextFloat()*h*1.1f)
            val tw=.35f+.35f*sin(t*(.8f+rnd.nextFloat())+it)
            drawCircle(Color.White.copy(tw),(.7f+rnd.nextFloat()*1.1f).dp.toPx(),s)
        }
        feastSky(Feasts.now,t,light,h,sides=true)
        withTransform({
            translate(c.x,c.y)
            rotate(.8f*sin(t*.6f)*drift,Offset.Zero)
            scale(k,k,Offset.Zero)
        }) {
            ship(p,t,true,0f) {
                cabin(p,crew,t,open)
                if(Eggs.signs.dawn)mug(t)
                if(Eggs.signs.away)cobweb(t)
            }
            windowTrim(Feasts.now,Eggs.signs.week,t)
        }
        // Dim only the hull under the two arrows. Keep the pilot and the centre of the frame untouched.
        val shade=artInk.copy(.54f)
        drawRect(Brush.horizontalGradient(0f to shade,.21f to Color.Transparent,.79f to Color.Transparent,1f to shade),
            blendMode=BlendMode.SrcAtop)
        // The nose fades into the sky at the top; below, the hull fades out behind the description.
        // Ease the mask through a quarter of the visible hull. The glass starts below this transition.
        val fade=h*.25f/full
        drawRect(Brush.verticalGradient(0f to Color.Transparent,
            fade*.16f to Color.Black.copy(.055f),fade*.34f to Color.Black.copy(.24f),
            fade*.5f to Color.Black.copy(.5f),fade*.66f to Color.Black.copy(.76f),
            fade*.84f to Color.Black.copy(.945f),fade to Color.Black,h/full to Color.Black,
            (h+(full-h)*.45f)/full to Color.Black.copy(.35f),1f to Color.Transparent),blendMode=BlendMode.DstIn)
        // Darker towards the words, so they stay readable on the metal.
        drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color(0xff0d1022).copy(.7f)),h*.76f,full),Offset(0f,h*.76f),Size(w,full-h*.76f),
            blendMode=BlendMode.SrcAtop)
    }
}

internal fun DrawScope.windowTrim(feast:Feast?,week:Boolean,t:Float) {
    feastWindow(feast,t)
    if(week)garland(t,festive=feast!=null)
}

/** The pilot floating behind the glass, plus mist and knocks on the glass. */
internal fun DrawScope.cabin(p:Pilot,crew:Crew,t:Float,open:Boolean) {
    val float=.35f*sin(t*1.3f)
    val bounce=crew.bounce.value*sin(t*15f)*.55f
    val nod=crew.nod.value*7f*sin(t*9f)
    val sway=crew.sway.value
    val s=.185f*crew.near.value
    val pose=Pose().apply {
        val breath=sin(t*2.1f)
        legL=10f*sin(t*.9f)
        legR=10f*sin(t*.9f+1.7f)
        armL=crew.armL.value+3f*breath+crew.swingL.value*sin(t*11f+1f)
        armR=crew.armR.value-3f*breath+crew.swingR.value*sin(t*11f)
        lookX=crew.lookX.value
        lookY=crew.lookY.value
        gasp=crew.gasp
        if(crew.shut)blink=1f
    }
    withTransform({
        translate(crew.x.value+sway*1.6f*sin(t*5.5f),1.3f+crew.y.value+float+bounce)
        rotate(crew.tilt.value+nod+sway*9f*sin(t*5.5f),Offset(0f,1f))
        scale(s,s,Offset.Zero)
        translate(-50f,-50f)
    }) { pilotFigure(p,crew.mood,(t/4.9f)%1f,pose) }
    // A locked pilot waits in a dim cabin.
    if(!open)drawCircle(Color(0xff070a18).copy(.5f),GLASS,Offset.Zero)
    val fog=crew.fog.value
    if(fog>0f) {
        drawCircle(Brush.radialGradient(0f to Color.White.copy(.92f*fog),.62f to Color.White.copy(.8f*fog),1f to Color.Transparent,
            center=MIST,radius=4.7f),4.7f,MIST)
        smiley(MIST,2.6f,crew.doodle.value,Color(0xff2b2a52).copy(.85f*fog),p.ordinal)
    }
    val knock=crew.knock.value
    if(knock>0f && knock<1f) {
        val at=Offset(2.6f+crew.x.value,-1.6f)
        drawCircle(Color.White.copy(.5f*(1f-knock)),.6f+knock*3.4f,at,style=Stroke(.3f))
        drawCircle(Color.White.copy(.3f*(1f-knock)),.3f+knock*2f,at,style=Stroke(.2f))
    }
}

/**
 * A smiley as a fingertip draws it: first the face, then both eyes, last the smile. [drawn] runs from 0 to 1.
 * Nothing is exact: the round face wobbles and its end misses its beginning, the eyes differ, the smile sits crooked
 * and the finger presses unevenly. [hand] gives every pilot a handwriting of their own.
 */
internal fun DrawScope.smiley(at:Offset,r:Float,drawn:Float,color:Color,hand:Int=0) {
    if(drawn<=0f)return
    val u=hand*1.7f
    val ink=Path()
    fun part(from:Float,to:Float)=((drawn-from)/(to-from)).coerceIn(0f,1f)
    fun stroke(done:Float,steps:Int,width:Float,point:(Float)->Offset) {
        if(done<=0f)return
        val n=(steps*done).toInt().coerceAtLeast(2)
        ink.fingerStroke(List(n+1) { at+point(done*it/n)*r }) { k->
            val q=done*k/n
            r*width*(1.1f-.24f*q+.09f*sin(q*7f+u))
        }
    }
    stroke(part(0f,.5f),72,.09f) { q->
        val a=-1.95f+.12f*sin(u)+q*6.72f
        val d=1.03f-.11f*q+.035f*sin(2f*a+u)+.022f*sin(3f*a+1.3f+u)+.008f*sin(9f*a)
        Offset(cos(a)*d*1.03f,sin(a)*d*.97f)
    }
    val lean=.05f*sin(u+1f)
    stroke(part(.55f,.63f),8,.105f) { q-> Offset(-.35f+lean+.05f*q+.02f*sin(q*3f),-.42f+.31f*q) }
    stroke(part(.65f,.73f),8,.1f) { q-> Offset(.33f+lean-.03f*q,-.47f+.25f*q-lean) }
    stroke(part(.76f,1f),28,.09f) { q->
        val x=-.56f+1.13f*q
        Offset(x,.17f-.09f*q+1.72f*q*(1f-q)*(1f+.14f*sin(q*3.1f+u))*.98f+.012f*sin(q*10f+u)-lean*x)
    }
    drawPath(ink,color)
}

/** One pull of the finger as a closed outline with round ends. Crossing itself does not make the line darker. */
private fun Path.fingerStroke(p:List<Offset>,half:(Int)->Float) {
    fun heading(i:Int):Float { val d=p[minOf(i+1,p.lastIndex)]-p[maxOf(i-1,0)];return atan2(d.y,d.x) }
    fun edge(i:Int,turn:Float)=heading(i).let { a-> p[i]+Offset(cos(a+turn),sin(a+turn))*half(i) }
    val right=PI.toFloat()/2
    val first=edge(0,-right)
    moveTo(first.x,first.y)
    for(i in 1..p.lastIndex)edge(i,-right).let { lineTo(it.x,it.y) }
    for(k in 1..7)edge(p.lastIndex,-right+k*PI.toFloat()/8).let { lineTo(it.x,it.y) }
    for(i in p.lastIndex downTo 0)edge(i,right).let { lineTo(it.x,it.y) }
    for(k in 1..7)edge(0,right+k*PI.toFloat()/8).let { lineTo(it.x,it.y) }
    close()
}
