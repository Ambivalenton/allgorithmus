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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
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
/** The last points shown per fight, from which the number climbs. */
private val shownPoints=HashMap<String,Double>()

/** Moons are lit like the art of the figures, whatever the theme. */
private val Moonlight=Color(0xfff5f2ff)

internal enum class Gesture { NONE, WAVE, CHEER, SLUMP, SHRUG, THINK, STRETCH, POINT, SALUTE, DANCE, BEAT, HOLD, FACEPALM, FLAP, SWIM, TUCK, TOSS }

/** Everything the pilot is doing right now. Animations only; the game never reads it. */
internal class Actor {
    /** Position on the surface: radians from the top of the planet, positive to the right. */
    val walk=Animatable(-.05f)
    /** Progress through one jump, 0 to 1. */
    val hop=Animatable(0f)
    var hopHeight=1f
    /** Crouch before and squash after a jump; springs back with a small overshoot. */
    val squash=Animatable(0f)
    /** Facing: 1 right, -1 left, passing through 0 for a quick turn. */
    val facing=Animatable(1f)
    /** The facing as a width: a turning figure gets narrow but never vanishes. */
    val width get()=facing.value.let { if(it<0f)min(it,-.16f) else max(it,.16f) }
    /** A somersault, in degrees. */
    val spin=Animatable(0f)
    val lookX=Animatable(0f)
    val lookY=Animatable(0f)
    /** Sitting on the ground, 0 to 1. */
    val sit=Animatable(0f)
    /** Hovering above the ground, in heights of the figure. */
    val rise=Animatable(0f)
    /** Fading into the background, 0 to 1. */
    val fade=Animatable(0f)
    /** A nudge the rocket gets from a pat, dying away. */
    val nudge=Animatable(0f)
    /** What is in the picture besides the figure, and how far its little story has run, 0 to 1. */
    var scene by mutableStateOf(Act.NONE)
    val act=Animatable(0f)
    /** Glow of the pilot's power when it takes effect, and the burst of a used shield. */
    val power=Animatable(0f)
    val burst=Animatable(0f)
    /** A quick glance down at the hand when another card is chosen; independent of everything else. */
    val glance=Animatable(0f)
    var gesture by mutableStateOf(Gesture.NONE)
    var expression by mutableStateOf<Mood?>(null)
    var gasp by mutableStateOf(false)
    var eyesShut by mutableStateOf(false)
    val mutex=MutatorMutex()
    /** The last few idle turns, so none repeats too soon, and the number of taps. */
    val recent=ArrayDeque<Int>()
    var taps=0
    /** Where the figure was drawn last, for taps. */
    var hit=Rect.Zero

    /** Drops every prop and gesture at once and glides back to a plain stance. Starts every new turn. */
    suspend fun relax() {
        clear()
        coroutineScope {
            for(a in listOf(sit,rise,fade,squash))if(a.value!=0f)launch { a.animateTo(0f,tween(180)) }
            if(spin.value!=0f)launch { spin.animateTo(if(spin.value>180f)360f else 0f,tween(180));spin.snapTo(0f) }
            if(hop.value!=0f)launch { hop.animateTo(if(hop.value>.5f)1f else 0f,tween(140));hop.snapTo(0f) }
        }
    }
    /**
     * Plays one turn from a plain stance. It tidies up before the next one may begin, so an interrupted or refused turn
     * never wipes the props of the one that took over.
     */
    suspend fun turn(priority:MutatePriority,what:suspend Actor.()->Unit)=mutex.mutate(priority) {
        try { relax();what() } finally { clear() }
    }
    fun clear() { scene=Act.NONE;gesture=Gesture.NONE;expression=null;gasp=false;eyesShut=false }
    /** Runs the story of [what] in [millis] while [also] plays alongside. */
    suspend fun play(what:Act,millis:Int,also:suspend ()->Unit={}) {
        act.snapTo(0f)
        scene=what
        coroutineScope {
            launch { also() }
            act.animateTo(1f,tween(millis,easing=LinearEasing))
        }
        scene=Act.NONE
    }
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

/**
 * Where everything on the stage goes. It depends on the size of the screen only, never on what the table below has to
 * say: the planet, the pilot and the score stay put whichever card is chosen.
 */
internal class StageFrame(val width:Dp,viewport:Dp,fontScale:Float) {
    val height=(viewport*.8f).coerceIn(206.dp,344.dp)
    val compact=width<320.dp
    /** Diameter of the target ring. */
    val ring=minOf(width*.315f,height*.42f).coerceIn(84.dp,130.dp)
    /** Heights of the lines of the score. Fixed in dp: they stand between ring and pilot and must fit there at any font size. */
    private val grow=fontScale.coerceIn(.9f,1.15f)
    val points=(ring*.35f*grow).coerceAtMost(50.dp)
    val goal=points*.48f
    val label=(if(compact)12.dp else 15.dp)*grow
    val gap=if(compact)3.dp else 5.dp
    private val block=maxOf(ring,points*1.1f+goal*1.2f+(if(compact)11.dp else 14.dp)+label*1.25f+gap*3)
    /** The middle of the ring, the numbers and the pilot. */
    val middle=maxOf(height*.52f,48.dp*fontScale+block/2+6.dp)
    /** From here on the table may use the room; only the planet fades out below. */
    val foot=middle+block/2+10.dp
}

/** The top of the table: the name, the score in the middle, the scene with the pilot on the right. */
@Composable internal fun FightStage(v:Voyage,f:Fight,frame:StageFrame,selected:Int=-1,modifier:Modifier=Modifier,
    actor:Actor=remember { Actor() }) {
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
    val w=frame.width
    Box(modifier.fillMaxWidth().height(frame.height)) {
        // The scene runs from edge to edge of the screen, behind the words.
        Box(Modifier.fillMaxSize().bleed(16.dp)) {
            if(starFight) {
                val big=minOf(w*.385f,frame.height*.46f)
                Box(Modifier.align(Alignment.TopEnd).offset(big*.02f,frame.middle-big*.47f).size(big)) {
                    if(f.rival==SINGULARITY_ID)HolePortrait(Modifier.fillMaxSize())
                    else Sun(f.rival,Modifier.fillMaxSize(),rival!!.name,v.star.takeIf { f.rival!=COMMISSION_ID })
                }
            }
            Scene(v,f,arena,kind,tone,floating,starFight,mood,react,frame.middle,selected,actor,Modifier.fillMaxSize())
        }
        Column(Modifier.width(w*.62f).padding(top=2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Label(if(rival!=null)rival.topic else f.subject,if(rival!=null)Haze else subjectTone(f.subject))
            if(rival==null && arena!=null)Lettered(arena.name,v.here.tongue,v.here.script,20) else Title(rival?.name ?: v.destination(),20)
        }
        // The drawing keeps a margin around the ring for its glow and the spill: the ring takes 80 % of the canvas.
        val canvas=frame.ring/.8f
        ScoreDrop(f,key,tone,Modifier.offset(-(canvas-frame.ring)/2,frame.middle-canvas/2).size(canvas).semantics {
            val fraction=(f.score/f.target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)
            contentDescription="Ziel ${number(f.score)} von ${number(f.target)}"
            progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
        })
        // Exactly in the middle of the screen, as wide as the ring on the left allows.
        val room=w-(frame.ring+(if(frame.compact)4.dp else 8.dp))*2
        Box(Modifier.align(Alignment.TopCenter).offset(y=frame.middle-frame.height/2).height(frame.height).width(room),contentAlignment=Alignment.Center) {
            Score(f,key,frame)
        }
    }
}

/** The reached points large, the goal under them, then the moves left as liquid drops. */
@Composable private fun Score(f:Fight,key:String,frame:StageFrame) {
    val calm=LocalCalm.current
    val done=f.score>=f.target
    val honey=Honey
    val from=remember(key) { shownPoints[key] ?: f.score }
    val run=remember(key,f.score) { Animatable(if(calm || (shownPoints[key] ?: f.score)==f.score)1f else 0f) }
    val base=remember(key,f.score) { shownPoints[key] ?: from }
    // The number climbs together with the drop and gives a small hop when it arrives.
    val hop=remember(key) { Animatable(0f) }
    LaunchedEffect(key,f.score,calm) {
        shownPoints[key]=f.score
        if(calm) { run.snapTo(1f);return@LaunchedEffect }
        if(run.value<1f) {
            delay(320)
            launch { hop.animateTo(1f,tween(420,easing=FastOutSlowInEasing));hop.animateTo(0f,spring(.38f,240f)) }
            run.animateTo(1f,tween(760,easing=FastOutSlowInEasing))
        }
    }
    val density=LocalDensity.current
    fun Dp.text()=with(density) { toSp() }
    Column(Modifier.wrapContentHeight(unbounded=true),verticalArrangement=Arrangement.spacedBy(frame.gap),horizontalAlignment=Alignment.CenterHorizontally) {
        BasicText(number(base+(f.score-base)*run.value),Modifier.fillMaxWidth().graphicsLayer {
                val k=1f+.12f*hop.value
                scaleX=k;scaleY=k;transformOrigin=TransformOrigin(.5f,.6f)
            },numerals.merge(TextStyle(color=if(done)honey else Milk,fontWeight=FontWeight.Bold,lineHeight=(frame.points*1.1f).text(),letterSpacing=(-.03f).em,textAlign=TextAlign.Center)),
            maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(10.dp.text(),frame.points.text(),.5.sp))
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Glyph(G.TARGET,honey,Modifier.size(frame.goal))
            BasicText(short(f.target),Modifier.weight(1f,false),numerals.merge(TextStyle(color=honey,fontWeight=FontWeight.SemiBold,lineHeight=(frame.goal*1.2f).text())),
                maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(9.dp.text(),frame.goal.text(),.5.sp))
        }
        Turns(f.turns,f.turnsMax,frame.compact,frame.label.text())
    }
}

private val turnRed=Color(0xffff607b)
private val turnGold=Color(0xffffc15a)
private val turnGreen=Color(0xff52edaa)

/** Slots drain from the right. The last move always occupies the red drop on the left. */
@Composable private fun Turns(left:Int,total:Int,compact:Boolean,font:TextUnit) {
    val clock=LocalNebula.current
    val haze=Haze
    val colors=remember(total) {
        List(total) { i->
            val k=i.toFloat()/(total-1).coerceAtLeast(1)
            if(k<.5f)lerp(turnRed,turnGold,k*2f) else lerp(turnGold,turnGreen,k*2f-1f)
        }
    }
    val shape=remember { Path() }
    // Many moves share the width that four of them take.
    val width=min(if(compact)13f else 17f,(if(compact)78f else 98f)/total.coerceAtLeast(1)-4f)
    Canvas(Modifier.size(((width+4f)*total-4f).coerceAtLeast(1f).dp,if(compact)11.dp else 14.dp)) {
        if(total<1 || size.minDimension<=0f)return@Canvas
        val gap=min(4.dp.toPx(),size.width/(total*4))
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
    BasicText(if(left==1)"1 Versuch übrig" else "$left Versuche übrig",Modifier.testTag("turns-left"),
        TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,lineHeight=font*1.25f),
        maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(font*.6f,font,.5.sp))
}

/** Seconds on the shared nebula clock; still with reduced motion. */
@Composable private fun stageClock()=LocalNebula.current

@Composable private fun Scene(v:Voyage,f:Fight,arena:Body?,kind:Stop,tone:Color,floating:Boolean,starFight:Boolean,
    mood:Mood,react:Boolean,middle:Dp,selected:Int,actor:Actor,modifier:Modifier) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val clock=stageClock()
    val scope=rememberCoroutineScope()
    val turn=f.played.size
    // Idle life: small turns with pauses in between. A new fight starts with a hello.
    LaunchedEffect(actor,calm,floating) {
        if(calm)return@LaunchedEffect
        val rnd=Random(v.id.hashCode()+turn)
        var hello=turn==0
        delay(700)
        while(true) {
            if(!hello)delay(900L+rnd.nextLong(1900))
            try {
                actor.turn(MutatePriority.Default) { if(hello)greet() else idle(rnd,floating,v.pilot) }
            } catch(e:CancellationException) {
                // Refused or interrupted by a reaction or a tap; the next pause is due anyway.
                ensureActive()
            }
            hello=false
        }
    }
    // Reactions to an answer win over whatever the pilot was doing.
    LaunchedEffect(actor,turn,react,mood,calm) {
        if(calm || !react)return@LaunchedEffect
        try {
            actor.turn(MutatePriority.UserInput) { react(mood,floating,v.pilot,turn) }
        } catch(e:CancellationException) {
            ensureActive()
        }
    }
    // The pilot's power shows on the pilot: a shield that bursts, or a glow when it lifted the last answer.
    LaunchedEffect(actor,turn,react,calm) {
        val last=f.last
        if(calm || !react || last==null)return@LaunchedEffect
        if(last.shield)actor.burst.run { snapTo(0f);animateTo(1f,tween(900,easing=FastOutSlowInEasing));snapTo(0f) }
        else if(last.correct && last.steps.any { it.label.startsWith(v.pilot.title+" ·") })
            actor.power.run { snapTo(1f);animateTo(0f,tween(1700,easing=FastOutSlowInEasing)) }
    }
    val first=remember(turn) { selected }
    LaunchedEffect(selected) {
        if(calm || selected==first)return@LaunchedEffect
        actor.glance.animateTo(1f,tween(150));delay(420);actor.glance.animateTo(0f,tween(260))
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
                            actor.turn(MutatePriority.UserInput) { poke(floating,v.pilot) }
                        } catch(_:CancellationException) {}
                    }
                }
            }
        }) {
        val t=clock.value
        val shield=v.pilot.title in f.shields
        if(floating)hover(v,arena,kind,tone,starFight,actor,mood,t,middle.toPx(),shield)
        else surface(v,arena,kind,tone,actor,mood,t,middle.toPx(),shield)
    }
}

/** The pose for this frame from the gesture, the walk and the jump. */
internal fun Actor.pose(t:Float,moving:Float,phase:Float,air:Boolean,floating:Boolean):Pose {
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
        Gesture.SALUTE->{ p.armR=150f;p.armL=168f }
        // Both arms swing to the same side, the hips follow.
        Gesture.DANCE->{ val s=sin(t*6.5f);p.armL=80f+58f*s;p.armR=80f-58f*s;p.legL=13f*s;p.legR=13f*s }
        // In steps, like a machine that counts along.
        Gesture.BEAT->{
            val k=(t*3.2f).toInt()%4
            p.armL=floatArrayOf(90f,20f,90f,160f)[k];p.armR=floatArrayOf(90f,160f,90f,20f)[k]
            p.legL=if(k%2==0)12f else 0f;p.legR=if(k%2==0)0f else -12f
        }
        Gesture.HOLD->{ p.armL=140f;p.armR=140f }
        Gesture.FACEPALM->{ p.armR=150f;p.armL=170f }
        Gesture.FLAP->{ val s=sin(t*7f);p.armL=86f+30f*s;p.armR=86f+30f*s;p.legL=6f;p.legR=-6f }
        Gesture.SWIM->{ val s=sin(t*3.4f);p.armL=70f+62f*s;p.armR=70f+62f*s;p.legL=22f*sin(t*6.8f);p.legR=-22f*sin(t*6.8f) }
        Gesture.TUCK->{ p.armL=172f;p.armR=172f;p.legL=0f;p.legR=0f }
        Gesture.TOSS->{ p.armR=if(act.value<.12f || act.value>.86f)96f else 122f;p.armL=164f }
        Gesture.NONE->Unit
    }
    if(sit.value>0f) {
        // Legs forward and apart, feet dangling.
        val k=sit.value
        p.legL=p.legL*(1f-k)+k*(34f+7f*sin(t*2.6f));p.legR=p.legR*(1f-k)-k*(34f+7f*sin(t*2.6f+1.3f))
    }
    p.lookX=lookX.value-.55f*glance.value*facing.value
    p.lookY=(lookY.value+glance.value).coerceIn(-1f,1f)
    if(moving>0f && abs(lookX.value)<.2f)p.lookX=.6f*facing.value
    p.gasp=gasp
    if(eyesShut)p.blink=1f
    return p
}

/** Landed: the planet as a huge curve on the right, the rocket parked on it and the pilot beside it. */
private fun DrawScope.surface(v:Voyage,arena:Body?,kind:Stop,tone:Color,a:Actor,mood:Mood,t:Float,middle:Float,shield:Boolean) {
    val w=size.width
    val h=size.height
    val u=1.dp.toPx()
    // Pilot and rocket stand level with the score, small enough to leave it the middle of the screen.
    val figure=(h*.245f).coerceIn(52*u,82*u)
    val r=max(w*.62f,h*.86f)
    val top=middle+figure*.52f
    val c=Offset(w*.8f,top+r)
    val light=Offset(-.62f,-.78f)
    a.radius=r
    a.unit=figure
    // A soft glow of atmosphere above the horizon.
    drawCircle(Brush.radialGradient(listOf(tone.copy(.0f),tone.copy(.26f),Color.Transparent),c,r*1.16f),r*1.16f,c)
    // Moons rise in the sky behind the pilot.
    val moons=arena?.moonCount ?: 0
    for(k in 0 until min(moons,3)) {
        val drift=(t*.012f+k*.31f)%1f
        val p=Offset(w*(.6f+.36f*drift),h*(.12f+.06f*k)-sin(drift*PI.toFloat())*h*.05f)
        moon(p,(5.5f-k)*u,lerp(tone,Moonlight,.45f),light,.9f)
    }
    planet(c,r,kind,tone,light,false,0f,(arena?.index ?: 3)*7)
    groundDetail(c,r,kind,tone,arena?.index ?: 3)
    // The planet melts into space at the bottom and towards the words on the left.
    drawRect(Brush.verticalGradient(0f to Color.Black,.62f to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
    drawRect(Brush.horizontalGradient(0f to Color.Transparent,.42f to Color.Transparent,.74f to Color.Black,1f to Color.Black),blendMode=BlendMode.DstIn)

    // The rocket stands on its legs to the right of the pilot.
    val rocketAt=(w*.905f-c.x)/r
    val rs=figure/(19f*u)*.92f
    val n=Offset(sin(rocketAt),-cos(rocketAt))
    val ground=c+n*r
    shadow(ground,rocketAt,figure*.34f)
    rotate(Math.toDegrees(rocketAt.toDouble()).toFloat()+a.nudge.value*5f*sin(t*26f),ground) {
        // The pilot's own rocket stands on its fins (or feet).
        val o=ground-Offset(0f,(shipFoot(v.pilot)*.19f-3f)*u*rs)
        rocket(o,-PI.toFloat()/2,t,rs,0f,v.pilot)
    }

    // The pilot on the surface.
    val walk=a.walk.value
    val rolling=a.scene==Act.ROLL
    val moving=if(a.walk.isRunning && !rolling)1f else 0f
    val phase=walk*r/(figure*.16f)
    val hop=a.hop.value
    val air=hop>0f && hop<1f
    val lift=4f*hop*(1f-hop)*figure*.55f*a.hopHeight+(if(moving>0f)abs(sin(phase))*figure*.03f else 0f)+
        a.rise.value*figure*(1f+.08f*sin(t*3f))
    val pn=Offset(sin(walk),-cos(walk))
    val feet=c+pn*r
    shadow(feet,walk,figure*.3f*(1f-.5f*(lift/figure).coerceIn(0f,1f)))
    groundProp(a,feet,figure,t)
    val pose=a.pose(t,moving,phase,air,false)
    val k=figure/100f
    val sq=a.squash.value
    val sway=if(moving>0f || rolling)0f else if(a.gesture==Gesture.DANCE)6f*sin(t*6.5f) else 2.5f*sin(t*.9f)
    withTransform({
        translate(feet.x+pn.x*lift,feet.y+pn.y*lift)
        rotate(Math.toDegrees(walk.toDouble()).toFloat()+sway,Offset.Zero)
        scale(k*a.width*(1f+.12f*sq),k*(1f-.16f*sq+.012f*sin(t*2.1f)),Offset.Zero)
        translate(-50f,-94f+9f*a.sit.value)
    }) { performer(v.pilot,a,mood,t,pose,shield) }
    a.hit=Rect(feet.x-figure*.45f,feet.y-lift-figure,feet.x+figure*.45f,feet.y-lift)
}

/** The figure in its 100-unit box with everything it holds, wears or conjures up. */
internal fun DrawScope.performer(pilot:Pilot,a:Actor,mood:Mood,t:Float,pose:Pose,shield:Boolean) {
    val tint=pilotTint[pilot.ordinal]
    if(a.power.value>0f) {
        val p=a.power.value
        drawCircle(Brush.radialGradient(listOf(tint.copy(.55f*p),tint.copy(.2f*p),Color.Transparent),Offset(50f,52f),78f),78f,Offset(50f,52f))
        for(i in 0 until 7) {
            val ang=i*.9f+t*.6f
            star(Offset(50f+cos(ang)*(40f+44f*(1f-p)),50f+sin(ang)*(40f+44f*(1f-p))),6.5f*p,lerp(tint,Color.White,.4f))
        }
    }
    actBehind(a,t)
    val face=a.expression?.takeIf { mood==Mood.CALM || a.scene!=Act.NONE } ?: mood
    val draw:DrawScope.()->Unit={
        // Rolled up, the figure is a ball that turns around its own middle.
        val ball=a.scene==Act.ROLL
        if(ball)withTransform({ translate(0f,14f);rotate(a.spin.value,Offset(50f,58f));scale(.82f,.74f,Offset(50f,58f)) }) { pilotFigure(pilot,face,(t/4.9f)%1f,pose) }
        else rotate(a.spin.value,Offset(50f,56f)) { pilotFigure(pilot,face,(t/4.9f)%1f,pose) }
    }
    if(a.fade.value>0f)drawIntoCanvas { canvas->
        canvas.saveLayer(Rect(-60f,-60f,160f,160f),Paint().apply { alpha=1f-.88f*a.fade.value })
        draw()
        canvas.restore()
    } else draw()
    handInFront(a,t)
    actFront(a,pilot,t)
    // Luna's shield: a thin bubble with a wandering highlight that bursts when it has caught a mistake.
    val o=Offset(50f,52f)
    if(shield) {
        val rr=57f+1.2f*sin(t*1.7f)
        drawCircle(Brush.radialGradient(.72f to Color.Transparent,1f to artSea.copy(.2f),center=o,radius=rr),rr,o)
        drawCircle(artSea.copy(.4f),rr,o,style=Stroke(1.1f))
        drawArc(Color.White.copy(.7f),200f+14f*sin(t*.8f),38f,false,o-Offset(rr-4f,rr-4f),Size(2*rr-8f,2*rr-8f),style=Stroke(2.2f,cap=StrokeCap.Round))
    }
    val b=a.burst.value
    if(b>0f) {
        drawCircle(artSea.copy(.7f*(1f-b)),57f+22f*b,o,style=Stroke(3f*(1f-b)+.4f))
        for(i in 0 until 12) {
            val ang=i*.5236f
            drawCircle(lerp(artSea,Color.White,.4f).copy(1f-b),2.8f*(1f-b)+.4f,o+Offset(cos(ang),sin(ang))*(57f+40f*b)+Offset(0f,16f*b*b))
        }
    }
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
private fun DrawScope.hover(v:Voyage,arena:Body?,kind:Stop,tone:Color,starFight:Boolean,a:Actor,mood:Mood,t:Float,middle:Float,shield:Boolean) {
    val w=size.width
    val h=size.height
    val u=1.dp.toPx()
    val light=Offset(-.62f,-.78f)
    val figure=(h*.215f).coerceIn(44*u,64*u)
    val rocketAt:Offset
    if(!starFight) {
        val pr=min(w*.125f,h*.17f)
        val o=Offset(w*.81f,middle+pr*1.15f)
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
        rocketAt=Offset(w*.72f,middle-h*.23f)
    } else rocketAt=Offset(w*.67f,middle-h*.36f)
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
    val centre=Offset(w*.875f+sin(t*.37f)*w*.02f,max(ro.y+(if(starFight)-.03f else .03f)*h,figure*.8f)+sin(t*.53f+1f)*h*.025f)
    val tilt=14f*sin(t*.29f)
    val pose=a.pose(t,0f,0f,false,true)
    val facing=a.width
    // Waist of the figure in screen space, where the cable is clipped on.
    val rad=Math.toRadians(tilt.toDouble())
    val local=Offset(-14f*k*facing,8f*k)
    val waist=centre+Offset((local.x*cos(rad)-local.y*sin(rad)).toFloat(),(local.x*sin(rad)+local.y*cos(rad)).toFloat())
    if(a.scene==Act.COMET)comet(a.act.value)
    tether(hatch,waist,t)
    val sq=a.squash.value
    withTransform({
        translate(centre.x,centre.y)
        rotate(tilt,Offset.Zero)
        scale(k*facing*(1f+.1f*sq),k*(1f-.12f*sq),Offset.Zero)
        translate(-50f,-60f)
    }) { performer(v.pilot,a,mood,t,pose,shield) }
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
