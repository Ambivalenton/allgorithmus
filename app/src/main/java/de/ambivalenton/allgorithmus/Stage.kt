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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/*
 * The stage of a fight. The pilot stands on the planet it landed on: a huge curve on the right with the rocket
 * parked beside them. They breathe, blink, look around, walk, jump and wave, and react to every answer. Over a gas
 * giant or a star there is nothing to stand on: the view zooms out, the rocket hovers and the pilot floats on a
 * cable outside it. The score is a coloured liquid drop that grows inside a thin target ring until it spills over.
 */

/** The last score the drop showed per fight, so it grows from there when the table comes back after an answer. */
private val shownScores=HashMap<String,Float>()

/** Moons are lit like the art of the figures, whatever the theme. */
private val Moonlight=Color(0xfff5f2ff)

private enum class Gesture { NONE, WAVE, CHEER, SLUMP, SHRUG, THINK, STRETCH, POINT }

/** Everything the pilot is doing right now. Animations only; the game never reads it. */
private class Actor {
    /** Position on the surface: radians from the top of the planet, positive to the right. */
    val walk=Animatable(-.06f)
    /** Progress through one jump, 0 to 1. */
    val hop=Animatable(0f)
    var hopHeight=1f
    /** Crouch before and squash after a jump; springs back with a small overshoot. */
    val squash=Animatable(0f)
    /** Facing: 1 right, -1 left, passing through 0 for a quick turn. */
    val facing=Animatable(1f)
    /** A somersault, in degrees. */
    val spin=Animatable(0f)
    val lookX=Animatable(0f)
    val lookY=Animatable(0f)
    var gesture by mutableStateOf(Gesture.NONE)
    var expression by mutableStateOf<Mood?>(null)
    var gasp by mutableStateOf(false)
    var eyesShut by mutableStateOf(false)
    val mutex=MutatorMutex()
    /** Where the figure was drawn last, for taps. */
    var hit=Rect.Zero

    suspend fun face(dir:Float) {
        if(dir*facing.value>0f)return
        facing.animateTo(dir,tween(170,easing=FastOutSlowInEasing))
    }
    suspend fun jump(height:Float=1f,surprised:Boolean=false) {
        hopHeight=height
        squash.animateTo(.55f,tween(110))
        gasp=surprised
        coroutineScope {
            launch { squash.animateTo(0f,spring(.5f,700f)) }
            hop.snapTo(0f)
            hop.animateTo(1f,tween((420+220*height).toInt(),easing=LinearEasing))
        }
        hop.snapTo(0f)
        gasp=false
        squash.snapTo(.7f*min(1f,height))
        squash.animateTo(0f,spring(.32f,420f))
    }
    /** Walks to [target] at an easy pace; the legs follow the distance, not the clock. */
    suspend fun walkTo(target:Float,radius:Float,unit:Float) {
        val d=target-walk.value
        if(abs(d)<.005f)return
        face(if(d>0)1f else -1f)
        val millis=(abs(d)*radius/(unit*.55f)*1000f).toInt().coerceIn(380,2600)
        walk.animateTo(target,tween(millis,easing=FastOutSlowInEasing))
    }
    suspend fun look(x:Float,y:Float,millis:Int=260)=coroutineScope {
        launch { lookX.animateTo(x,tween(millis)) }
        lookY.animateTo(y,tween(millis))
    }
    suspend fun somersault() {
        spin.snapTo(0f)
        gasp=true
        spin.animateTo(360f,tween(1300,easing=FastOutSlowInEasing))
        spin.snapTo(0f)
        gasp=false
    }
    /** Planet radius and figure height in pixels, from the last frame, so idle walks know the scale. */
    var radius=600f
    var unit=200f
}

/**
 * The pilot's mood on the table: it reacts for a moment after an answer, concentrates while a card is open, and is
 * calm otherwise. Tests read it from the state description of the figure.
 */
@Composable private fun stageMood(v:Voyage,f:Fight):Pair<Mood,Boolean> {
    val last=f.last
    val turn=f.played.size
    var react by remember(f.active,turn) { mutableStateOf(last!=null && f.active<0) }
    LaunchedEffect(f.active,turn) { if(react) { delay(3600);react=false } }
    val mood=when {
        f.active>=0->Mood.FOCUS
        react && last!=null->answerMood(last.correct,last.skipped,if(last.correct)v.stats.right else v.stats.miss)
        else->Mood.CALM
    }
    return mood to react
}

/** The top of the table: name, score drop and moves on the left, the scene with the pilot on the right. */
@Composable fun FightStage(v:Voyage,f:Fight,modifier:Modifier=Modifier) {
    val rival=rivalOf(f.rival)
    val arena=v.arena
    val starFight=f.rival==SINGULARITY_ID || rival!=null
    val kind=arena?.kind ?: f.stop
    val floating=starFight || kind==Stop.BIG
    val tone=when {
        rival!=null && f.rival!=SINGULARITY_ID->rivalColor(f.rival)
        arena!=null->arena.subject.color
        else->subjectColor(f.subject)
    }
    val (mood,react)=stageMood(v,f)
    val key="${v.id}/${v.system}/${v.stop}/${f.site}/${f.rival}"
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val w=maxWidth
        val h=maxHeight
        val compact=w<340.dp
        // The scene runs from edge to edge of the screen, behind the words.
        Box(Modifier.fillMaxSize().bleed(16.dp)) {
            if(starFight) {
                val big=min(w.value*.48f,h.value*.78f).dp
                Box(Modifier.align(Alignment.BottomEnd).offset(big*.24f,big*.04f).size(big)) {
                    if(f.rival==SINGULARITY_ID)HolePortrait(Modifier.fillMaxSize())
                    else Sun(f.rival,Modifier.fillMaxSize(),rival!!.name,v.star.takeIf { f.rival!=COMMISSION_ID })
                }
            }
            Scene(v,f,arena,kind,tone,floating,starFight,mood,react,Modifier.fillMaxSize())
        }
        Column(Modifier.width(w*(if(compact).6f else .56f)).padding(top=2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Label(if(rival!=null)rival.topic else f.subject,if(rival!=null)Haze else subjectTone(f.subject))
            if(rival==null && arena!=null)Lettered(arena.name,v.here.tongue,v.here.script,20) else Title(rival?.name ?: v.destination(),20)
            Row(Modifier.padding(top=4.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(if(compact)6.dp else 10.dp)) {
                ScoreDrop(f,key,tone,Modifier.size(if(compact)76.dp else 92.dp).semantics {
                    val fraction=(f.score/f.target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)
                    contentDescription="Ziel ${number(f.score)} von ${number(f.target)}"
                    progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
                })
                Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    val done=f.score>=f.target
                    Digit(number(f.score),if(compact)22 else 26,if(done)Honey else Milk)
                    Text("von "+short(f.target),color=Haze,style=numerals,fontSize=12.sp)
                    Turns(f.turns,f.turnsMax,compact)
                }
            }
        }
    }
}

private val turnRed=Color(0xffff607b)
private val turnGold=Color(0xffffc15a)
private val turnGreen=Color(0xff52edaa)

/** Slots drain from the right. The last move always occupies the red drop on the left. */
@Composable private fun Turns(left:Int,total:Int,compact:Boolean) {
    val clock=LocalNebula.current
    val haze=Haze
    val colors=remember(total) {
        List(total) { i->
            val k=i.toFloat()/(total-1).coerceAtLeast(1)
            if(k<.5f)lerp(turnRed,turnGold,k*2f) else lerp(turnGold,turnGreen,k*2f-1f)
        }
    }
    val shape=remember { Path() }
    val width=if(compact)10 else 12
    Canvas(Modifier.size(((width+3)*total-3).coerceAtLeast(1).dp,10.dp)) {
        if(total<1 || size.minDimension<=0f)return@Canvas
        val gap=min(3.dp.toPx(),size.width/(total*4))
        val cell=(size.width-gap*(total-1))/total
        val r=min(size.height*.39f,cell*.55f)
        for(i in colors.indices) {
            val center=Offset(cell*.5f+(cell+gap)*i,size.height/2)
            val color=colors[i]
            val active=i<left
            val t=clock.value+i*1.6f
            scale(cell*.47f/r,1f,center) {
                blob(shape,center,r,if(active)r*.115f else 0f,t,i)
                if(active) {
                    drawPath(shape,color.copy(.22f),style=Stroke(1.8.dp.toPx()))
                    drawPath(shape,Brush.verticalGradient(listOf(lerp(color,Color.White,.45f),color,
                        lerp(color,Deep,.23f)),center.y-r,center.y+r))
                    drawOval(Color.White.copy(.65f),center+Offset((-.55f+.10f*sin(t))*r,-.65f*r),Size(.78f*r,.34f*r))
                } else {
                    drawPath(shape,haze.copy(.12f))
                    drawPath(shape,haze.copy(.36f),style=Stroke(.75.dp.toPx()))
                }
            }
        }
    }
    Text(if(left==1)"1 Zug" else "$left Züge",Modifier.testTag("turns-left"),color=Milk,
        fontWeight=FontWeight.Bold,fontSize=13.sp,lineHeight=15.sp,maxLines=1)
}

/** Seconds on the shared nebula clock; still with reduced motion. */
@Composable private fun stageClock()=LocalNebula.current

@Composable private fun Scene(v:Voyage,f:Fight,arena:Body?,kind:Stop,tone:Color,floating:Boolean,starFight:Boolean,
    mood:Mood,react:Boolean,modifier:Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val clock=stageClock()
    val actor=remember { Actor() }
    val scope=rememberCoroutineScope()
    val turn=f.played.size
    // Idle life: walking, looking around, waving, jumping and stretching, with pauses in between.
    LaunchedEffect(actor,calm,floating) {
        if(calm)return@LaunchedEffect
        val rnd=Random(v.id.hashCode()+turn)
        delay(900)
        while(true) {
            delay(1400L+rnd.nextLong(2600))
            try {
                actor.mutex.mutate(MutatePriority.Default) { idle(actor,rnd,floating) }
            } catch(e:CancellationException) {
                ensureActive()
                actor.gesture=Gesture.NONE;actor.expression=null;actor.gasp=false;actor.eyesShut=false
            }
        }
    }
    // Reactions to an answer win over whatever the pilot was doing.
    LaunchedEffect(actor,turn,react,mood,calm) {
        if(calm || !react)return@LaunchedEffect
        try {
            actor.mutex.mutate(MutatePriority.UserInput) { reaction(actor,mood,floating) }
        } catch(e:CancellationException) {
            ensureActive()
        }
    }
    val pilot=v.pilot
    Canvas(modifier
        .graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen)
        .testTag("table-pilot")
        .semantics {
            contentDescription=pilot.title
            if(mood!=Mood.CALM)stateDescription=mood.description
        }
        .pointerInput(calm) {
            detectTapGestures { at->
                if(!calm && actor.hit.inflate(12.dp.toPx()).contains(at)) {
                    fx.tick(.45f)
                    scope.launch {
                        try {
                            actor.mutex.mutate(MutatePriority.UserInput) {
                                actor.expression=Mood.DELIGHT
                                if(floating)actor.somersault() else actor.jump(1.15f,true)
                                actor.expression=null
                            }
                        } catch(_:CancellationException) {}
                    }
                }
            }
        }) {
        val t=clock.value
        if(floating)hover(v,f,arena,kind,tone,starFight,actor,mood,t)
        else surface(v,arena,kind,tone,actor,mood,t)
    }
}

private suspend fun idle(a:Actor,rnd:Random,floating:Boolean) {
    val roll=rnd.nextFloat()
    when {
        floating && roll<.3f->{ a.expression=Mood.DELIGHT;a.somersault();a.expression=null }
        !floating && roll<.42f->{
            val target=-.22f+rnd.nextFloat()*.22f
            a.look(if(target>a.walk.value).7f else -.7f,0f,200)
            a.walkTo(target,a.radius,a.unit)
            a.look(0f,0f)
        }
        roll<.58f->{
            a.look(-1f,-.2f,320);delay(700)
            a.look(1f,-.3f,420);delay(800)
            a.look(0f,0f,300)
        }
        roll<.7f->{ a.gesture=Gesture.WAVE;a.expression=Mood.HAPPY;a.look(0f,0f);delay(1700);a.gesture=Gesture.NONE;a.expression=null }
        roll<.8f && !floating->{ a.expression=Mood.HAPPY;a.jump(.8f);delay(160);a.jump(.55f);a.expression=null }
        roll<.9f->{ a.gesture=Gesture.STRETCH;a.eyesShut=true;delay(1300);a.eyesShut=false;a.gesture=Gesture.NONE }
        else->{ a.gesture=Gesture.POINT;a.look(-1f,.6f);delay(1500);a.gesture=Gesture.NONE;a.look(0f,0f) }
    }
}

private suspend fun reaction(a:Actor,mood:Mood,floating:Boolean) {
    a.expression=null
    when(mood) {
        Mood.HAPPY,Mood.CHEER,Mood.DELIGHT->{
            a.gesture=Gesture.CHEER
            a.look(0f,-.4f)
            if(floating)a.somersault() else {
                a.jump(1.2f,true)
                if(mood!=Mood.HAPPY) { delay(90);a.jump(.8f) }
            }
            delay(900)
        }
        Mood.SAD,Mood.WORRY->{
            a.gesture=Gesture.SLUMP
            a.look(0f,1f,420)
            a.squash.animateTo(.28f,tween(380))
            delay(2200)
            a.squash.animateTo(0f,spring(.6f,300f))
        }
        Mood.FRUSTRATED->{
            a.gesture=Gesture.SHRUG
            if(!floating)a.jump(.35f)
            a.look(-.8f,.3f,160);a.look(.8f,.3f,200);a.look(-.5f,.3f,200);a.look(0f,.4f,200)
            delay(1800)
        }
        Mood.FOCUS->{ a.gesture=Gesture.THINK;a.look(.6f,-.6f);delay(2400) }
        Mood.CALM->Unit
    }
    a.gesture=Gesture.NONE
    a.look(0f,0f)
}

/** The pose for this frame from the gesture, the walk and the jump. */
private fun Actor.pose(t:Float,moving:Float,phase:Float,air:Boolean,floating:Boolean):Pose {
    val p=Pose()
    val breath=sin(t*2.1f)
    p.armL=158f+4f*breath
    p.armR=158f-4f*breath
    if(moving>0f) {
        val s=sin(phase)
        p.legL=24f*s*moving
        p.legR=-24f*s*moving
        p.armL=150f+20f*s*moving
        p.armR=150f-20f*s*moving
    }
    if(floating) {
        p.legL=14f*sin(t*.9f)
        p.legR=14f*sin(t*.9f+1.7f)
        p.armL=112f+26f*sin(t*.8f)
        p.armR=112f+26f*sin(t*.8f+2f)
    }
    if(air) {
        p.legL=-16f;p.legR=16f
        p.armL=60f;p.armR=60f
    }
    when(gesture) {
        Gesture.WAVE->{ p.armR=28f+30f*sin(t*11f) }
        Gesture.CHEER->{ p.armL=18f+10f*sin(t*13f);p.armR=18f-10f*sin(t*13f) }
        Gesture.SLUMP->{ p.armL=174f;p.armR=174f }
        Gesture.SHRUG->{ p.armL=104f+8f*sin(t*9f);p.armR=104f+8f*sin(t*9f) }
        Gesture.THINK->{ p.armR=128f;p.armL=166f }
        Gesture.STRETCH->{ p.armL=8f;p.armR=8f }
        Gesture.POINT->{ p.armL=118f;p.armR=162f }
        Gesture.NONE->Unit
    }
    p.lookX=lookX.value
    p.lookY=lookY.value
    if(moving>0f && abs(lookX.value)<.2f)p.lookX=.6f*facing.value
    p.gasp=gasp
    if(eyesShut)p.blink=1f
    return p
}

/** Landed: the planet as a huge curve on the right, the rocket parked on it and the pilot beside it. */
private fun DrawScope.surface(v:Voyage,arena:Body?,kind:Stop,tone:Color,a:Actor,mood:Mood,t:Float) {
    val w=size.width
    val h=size.height
    val u=1.dp.toPx()
    val figure=(h*.4f).coerceIn(68*u,104*u)
    val r=max(w*.64f,h*1.05f)
    val top=max(h*.6f,figure*1.12f+10*u)
    val c=Offset(w*.72f,top+r)
    val light=Offset(-.62f,-.78f)
    a.radius=r
    a.unit=figure
    // A soft glow of atmosphere above the horizon.
    drawCircle(Brush.radialGradient(listOf(tone.copy(.0f),tone.copy(.26f),Color.Transparent),c,r*1.16f),r*1.16f,c)
    // Moons rise in the sky behind the pilot.
    val moons=arena?.moonCount ?: 0
    for(k in 0 until min(moons,3)) {
        val drift=(t*.012f+k*.31f)%1f
        val p=Offset(w*(.52f+.42f*drift),h*(.16f+.07f*k)-sin(drift*PI.toFloat())*h*.06f)
        moon(p,(5.5f-k)*u,lerp(tone,Moonlight,.45f),light,.9f)
    }
    planet(c,r,kind,tone,light,false,0f,(arena?.index ?: 3)*7)
    groundDetail(c,r,kind,tone,arena?.index ?: 3)
    // The planet melts into space at the bottom and towards the words on the left.
    drawRect(Brush.verticalGradient(0f to Color.Black,.62f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
    drawRect(Brush.horizontalGradient(0f to Color.Transparent,.3f to Color.Transparent,.52f to Color.Black,1f to Color.Black),blendMode=BlendMode.DstIn)

    // The rocket stands on its legs to the right of the pilot.
    val rocketAt=.2f
    val rs=figure/(19f*u)*.92f
    val n=Offset(sin(rocketAt),-cos(rocketAt))
    val ground=c+n*r
    shadow(ground,rocketAt,figure*.34f)
    rotate(Math.toDegrees(rocketAt.toDouble()).toFloat(),ground) {
        // The pilot's own rocket stands on its fins (or feet).
        val o=ground-Offset(0f,(shipFoot(v.pilot)*.19f-3f)*u*rs)
        rocket(o,-PI.toFloat()/2,t,rs,0f,v.pilot)
    }

    // The pilot on the surface.
    val walk=a.walk.value
    val moving=if(a.walk.isRunning)1f else 0f
    val phase=walk*r/(figure*.16f)
    val hop=a.hop.value
    val air=hop>0f && hop<1f
    val lift=4f*hop*(1f-hop)*figure*.55f*a.hopHeight+(if(moving>0f)abs(sin(phase))*figure*.03f else 0f)
    val pn=Offset(sin(walk),-cos(walk))
    val feet=c+pn*r
    shadow(feet,walk,figure*.3f*(1f-.5f*(lift/figure).coerceIn(0f,1f)))
    val pose=a.pose(t,moving,phase,air,false)
    val k=figure/100f
    val sq=a.squash.value
    val sway=if(moving>0f)0f else 2.5f*sin(t*.9f)
    withTransform({
        translate(feet.x+pn.x*lift,feet.y+pn.y*lift)
        rotate(Math.toDegrees(walk.toDouble()).toFloat()+sway,Offset.Zero)
        scale(k*a.facing.value*(1f+.12f*sq),k*(1f-.16f*sq+.012f*sin(t*2.1f)),Offset.Zero)
        translate(-50f,-94f)
    }) { pilotFigure(v.pilot,a.expression?.takeIf { mood==Mood.CALM } ?: mood,(t/4.9f)%1f,pose) }
    a.hit=Rect(feet.x-figure*.45f,feet.y-lift-figure,feet.x+figure*.45f,feet.y-lift)
}

/** Small craters, pebbles and frost along the horizon, where the pilot walks. */
private fun DrawScope.groundDetail(c:Offset,r:Float,kind:Stop,tone:Color,seed:Int) {
    val u=1.dp.toPx()
    val rnd=Random(seed*31+7)
    val deep=lerp(tone,Color(0xff1e1937),.5f)
    val bright=lerp(tone,Color.White,.55f)
    clipPath(Path().apply { addOval(Rect(c,r)) }) {
        repeat(9) {
            val a=-.62f+rnd.nextFloat()*1.24f
            val depth=(6f+rnd.nextFloat()*34f)*u
            val s=(3f+rnd.nextFloat()*(if(kind==Stop.SMALL)9f else 5f))*u
            val p=c+Offset(sin(a),-cos(a))*(r-depth)
            rotate(Math.toDegrees(a.toDouble()).toFloat(),p) {
                if(kind==Stop.ICE)drawOval(Color.White.copy(.35f),p-Offset(s*1.4f,s*.35f),Size(s*2.8f,s*.7f))
                else {
                    drawOval(deep.copy(.5f),p-Offset(s,s*.42f),Size(2*s,s*.84f))
                    drawArc(bright.copy(.6f),200f,140f,false,p-Offset(s,s*.42f),Size(2*s,s*.84f),style=Stroke(s*.22f,cap=StrokeCap.Round))
                }
            }
        }
        // The rim of the horizon catches the light.
        drawCircle(bright.copy(.55f),r-1.5f*u,c,style=Stroke(2.4f*u))
    }
}

private fun DrawScope.shadow(at:Offset,angle:Float,width:Float) {
    rotate(Math.toDegrees(angle.toDouble()).toFloat(),at) {
        drawOval(Color(0xff0a0e1a).copy(.32f),at-Offset(width/2,width*.09f),Size(width,width*.18f))
    }
}

/** Over a gas giant or a star: the rocket hovers and the pilot floats on a cable outside it. */
private fun DrawScope.hover(v:Voyage,f:Fight,arena:Body?,kind:Stop,tone:Color,starFight:Boolean,a:Actor,mood:Mood,t:Float) {
    val w=size.width
    val h=size.height
    val u=1.dp.toPx()
    val light=Offset(-.62f,-.78f)
    val figure=(h*.27f).coerceIn(48*u,74*u)
    val rocketAt:Offset
    if(!starFight) {
        val pr=min(w*.15f,h*.2f)
        val o=Offset(w*.75f,h-pr*1.6f)
        drawCircle(Brush.radialGradient(listOf(tone.copy(.3f),Color.Transparent),o,pr*1.8f),pr*1.8f,o)
        val moons=arena?.moonCount ?: 2
        val back=mutableListOf<Pair<Offset,Float>>()
        val front=mutableListOf<Pair<Offset,Float>>()
        for(k in 0 until min(moons,4)) {
            val ang=t*(.16f-.03f*k)+k*1.7f
            val reach=pr*(1.6f+.32f*k)
            val p=o+Offset(cos(ang)*reach,sin(ang)*reach*.3f)
            (if(sin(ang)<0)back else front).add(p to (3.6f-.4f*k)*u)
        }
        for((p,s) in back)moon(p,s,lerp(tone,Moonlight,.35f),light,.8f)
        planet(o,pr,kind,tone,light,arena?.rings ?: true,t/40f,(arena?.index ?: 5)*7)
        for((p,s) in front)moon(p,s,lerp(tone,Moonlight,.45f),light)
        drawRect(Brush.verticalGradient(0f to Color.Black,.8f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
        rocketAt=Offset(w*.66f,max(o.y-pr*1.4f-h*.26f,h*.22f))
    } else rocketAt=Offset(w*.6f,h*.3f)
    // The rocket hovers on a calm flame, rocking gently.
    val bob=sin(t*1.3f)*3f*u
    val rs=figure/(19f*u)*1.15f
    val heading=-PI.toFloat()/2+.07f*sin(t*.7f)
    val ro=rocketAt+Offset(0f,bob)
    rocket(ro,heading,t,rs,.55f,v.pilot)
    // The hatch on the side of the hull, where the cable leaves.
    val hatch=ro+Offset(3.6f*u*rs,-1f*u*rs)
    drawCircle(Color(0xffc9c2d8),1.4f*u*rs,hatch)

    // The pilot drifts on the cable, slowly turning, and tumbles when happy.
    val k=figure/100f
    val centre=Offset(w*.86f+sin(t*.37f)*w*.035f,ro.y+(if(starFight)-.02f else .08f)*h+sin(t*.53f+1f)*h*.05f)
    val tilt=14f*sin(t*.29f)+a.spin.value
    val pose=a.pose(t,0f,0f,false,true)
    val facing=a.facing.value
    // Waist of the figure in screen space, where the cable is clipped on.
    val rad=Math.toRadians(tilt.toDouble())
    val local=Offset(-14f*k*facing,8f*k)
    val waist=centre+Offset((local.x*cos(rad)-local.y*sin(rad)).toFloat(),(local.x*sin(rad)+local.y*cos(rad)).toFloat())
    tether(hatch,waist,t)
    val sq=a.squash.value
    withTransform({
        translate(centre.x,centre.y)
        rotate(tilt,Offset.Zero)
        scale(k*facing*(1f+.1f*sq),k*(1f-.12f*sq),Offset.Zero)
        translate(-50f,-60f)
    }) { pilotFigure(v.pilot,a.expression?.takeIf { mood==Mood.CALM } ?: mood,(t/4.9f)%1f,pose) }
    a.hit=Rect(centre-Offset(figure*.5f,figure*.6f),Size(figure,figure))
    a.radius=w
    a.unit=figure
}

/** A soft cable that sags a little and ripples as the pilot drifts. */
private fun DrawScope.tether(from:Offset,to:Offset,t:Float) {
    val u=1.dp.toPx()
    val mid=(from+to)/2f
    val len=(to-from).getDistance()
    val sag=len*.28f+sin(t*.8f)*4f*u
    val c1=Offset(from.x+(to.x-from.x)*.25f,mid.y+sag)
    val c2=Offset(from.x+(to.x-from.x)*.7f,mid.y+sag*.6f+sin(t*1.3f)*3f*u)
    val path=Path().apply { moveTo(from.x,from.y);cubicTo(c1.x,c1.y,c2.x,c2.y,to.x,to.y) }
    drawPath(path,Color(0xff0a0e1a).copy(.35f),style=Stroke(3.4f*u,cap=StrokeCap.Round))
    drawPath(path,Color(0xfff3eee5).copy(.9f),style=Stroke(1.6f*u,cap=StrokeCap.Round))
    drawPath(path,Color(0xffffdc86).copy(.55f),style=Stroke(.7f*u,cap=StrokeCap.Round,
        pathEffect=androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(2f*u,5f*u),-t*14f*u)))
    drawCircle(Color(0xffffdc86),1.8f*u,to)
}

/**
 * The score as a liquid drop in a thin target ring. It grows with every point with a springy fill, glows as it
 * swells and, once it spills over the ring, the target is reached.
 */
@Composable private fun ScoreDrop(f:Fight,key:String,tone:Color,modifier:Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val clock=LocalNebula.current
    val fraction=(f.score/f.target.coerceAtLeast(1.0)).toFloat().coerceAtLeast(0f)
    val goal=dropSize(fraction)
    val start=shownScores[key] ?: goal
    val size=remember(key) { Animatable(start) }
    val flash=remember(key) { Animatable(0f) }
    val jiggle=remember(key) { Animatable(0f) }
    val colors=remember(tone) { nebulaOf(tone)+listOf(Color(0xff4fb8ff),Color(0xffff5fa2),Color(0xffffc94a),Color(0xff5ef0c0)) }
    LaunchedEffect(key,goal,calm) {
        shownScores[key]=goal
        if(calm) { size.snapTo(goal);return@LaunchedEffect }
        if(goal>size.value+.002f) {
            delay(320)
            val crossing=size.value<1f && goal>1f
            fx.tick(if(crossing).8f else .5f)
            launch { flash.snapTo(1f);flash.animateTo(0f,tween(if(crossing)1600 else 1000)) }
            launch { jiggle.snapTo(1f);jiggle.animateTo(0f,tween(1400)) }
            var spilled=!crossing
            size.animateTo(goal,spring(.42f,95f)) {
                if(!spilled && value>1f) { spilled=true;fx.tick(1f,heavy=true) }
            }
        } else size.animateTo(goal,spring(.7f,160f))
    }
    val done=f.score>=f.target
    val honey=Honey
    val milk=Milk
    val path=remember { Path() }
    val ring=remember { Path() }
    Canvas(modifier) {
        val t=clock.value
        val u=1.dp.toPx()
        val o=center
        val target=this.size.minDimension*.4f
        val r=target*size.value
        val glow=flash.value
        // The target: a thin line that breathes a little, honey once the drop has spilled over it.
        // The ring turns honey the moment the drop spills over it, not before.
        val spilled=done && size.value>1f
        val lineTone=if(spilled)honey else milk.copy(.6f)
        if(spilled)drawCircle(Brush.radialGradient(listOf(honey.copy(.28f),Color.Transparent),o,target*1.35f),target*1.35f,o)
        drawCircle(Color(0xff0a0e1a).copy(.32f),target,o)
        blob(ring,o,target,.8f*u,t*.7f,11)
        drawPath(ring,lineTone,style=Stroke(1.3f*u))
        if(r<=0f)return@Canvas
        // The drop: a wobbling skin, more after every growth.
        val amp=r*(.04f+.12f*jiggle.value)+.6f*u
        blob(path,o,r,amp,t,3)
        if(glow>0f || spilled) {
            val g=max(glow,if(spilled).45f else 0f)
            drawCircle(Brush.radialGradient(listOf(colors[0].copy(.5f*g),colors[3].copy(.25f*g),Color.Transparent),o,r*1.9f),r*1.9f,o)
        }
        for((width,alpha) in listOf(10f to .05f,6f to .08f,3f to .13f))
            drawPath(path,colors[0].copy(alpha*(1f+2f*glow)),style=Stroke(width*u))
        clipPath(path) {
            drawCircle(lerp(Color(0xff0a0e1a),colors[0],.62f),r+amp,o)
            // Patches of coloured liquid swirl through the drop and mix at their edges.
            for(k in colors.indices) {
                val c=colors[k]
                val a=t*(.34f+.08f*k)+k*1.9f
                val p=o+Offset(cos(a)*r*.52f,sin(a*1.27f+k)*r*.48f)
                val rr=r*(.62f+.16f*sin(t*.45f+k))
                drawCircle(Brush.radialGradient(listOf(c,c.copy(.7f),c.copy(0f)),p,rr),rr,p)
            }
            // Sparkles in the liquid.
            for(i in 0 until 6) {
                val a=.35f+.5f*(.5f+.5f*sin(t*(1.3f+i*.21f)+i*2.3f))
                val p=o+Offset(cos(i*2.4f+t*.2f)*r*.6f,sin(i*1.7f+t*.15f)*r*.6f)
                drawCircle(Color.White.copy(a),(.6f+.15f*i)*u,p)
            }
            if(glow>0f)drawCircle(Color.White.copy(.4f*glow),r+amp,o,blendMode=BlendMode.Screen)
            // Depth: a shade towards the lower edge, a wet shine above.
            drawCircle(Brush.radialGradient(.55f to Color.Transparent,1f to Color(0xff0a0e1a).copy(.42f),center=o-Offset(r*.18f,r*.28f),radius=r*1.25f),r+amp,o)
            drawOval(Color.White.copy(.5f),o+Offset(-r*.52f,-r*.7f),Size(r*.6f,r*.3f))
            drawCircle(Color.White.copy(.8f),max(.9f*u,r*.07f),o+Offset(r*.24f,-r*.56f))
        }
        val rim=Brush.linearGradient(listOf(colors[0],colors[2],colors[4],colors[1]),
            o+Offset(cos(t*.4f)*r,sin(t*.4f)*r),o-Offset(cos(t*.4f)*r,sin(t*.4f)*r))
        drawPath(path,rim,style=Stroke(1.4f*u))
        // Once the drop has spilled over, the target still shows as a fine honey line inside it.
        if(r>target)drawPath(ring,honey.copy(.75f),style=Stroke(1.1f*u))
    }
}

/** Size of the drop relative to the target ring: inside it until the target is reached, then over its edge. */
internal fun dropSize(fraction:Float)=if(fraction>=1f)1.12f+.12f*min(fraction-1f,1f) else .16f+.76f*fraction

/** A round skin whose radius moves in three uneven waves; closes without a seam. */
private fun blob(path:Path,o:Offset,r:Float,amp:Float,t:Float,seed:Int) {
    val n=48
    val xs=FloatArray(n)
    val ys=FloatArray(n)
    for(i in 0 until n) {
        val a=(2*PI*i/n).toFloat()
        val d=r+amp*(.55f*sin(3*a+t*1.1f+seed)+.3f*sin(5*a-t*.9f+seed*1.7f)+.15f*sin(2*a+t*1.7f))
        xs[i]=o.x+cos(a)*d
        ys[i]=o.y+sin(a)*d
    }
    path.rewind()
    path.moveTo((xs[n-1]+xs[0])/2,(ys[n-1]+ys[0])/2)
    for(i in 0 until n) {
        val j=(i+1)%n
        path.quadraticTo(xs[i],ys[i],(xs[i]+xs[j])/2,(ys[i]+ys[j])/2)
    }
    path.close()
}
