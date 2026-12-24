package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.luminance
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
import androidx.compose.ui.unit.DpRect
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
 * The stage of a fight. A grey world hangs in the middle of the screen and the score stands in it: every right answer
 * fills it with liquid colour until none of the grey is left. The pilot stands on top with the rocket parked beside
 * them. They breathe, blink, look around, walk, jump and wave, and send every drop of colour on its way. Over a gas
 * giant or a sun there is nothing to stand on: the rocket hovers and the pilot floats on a cable outside it.
 */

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
    /** Hands up while a drop of colour leaves, 0 to 1; on top of every gesture. */
    val send=Animatable(0f)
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
    /** Diameter of the world that fills. */
    val globe=minOf(width*.58f,height*.6f).coerceIn(124.dp,216.dp)
    /** Heights of the lines of the score. Fixed in dp: they stand inside the world and must fit there at any font size. */
    private val grow=fontScale.coerceIn(.9f,1.15f)
    val points=(globe*.235f*grow).coerceAtMost(52.dp)
    val goal=points*.48f
    val gap=if(compact)3.dp else 5.dp
    /** The foot of the name in the upper left corner. */
    val name=50.dp*fontScale.coerceAtMost(1.4f)
    private val tight=maxOf(height*.53f,name+globe*.44f)
    /**
     * The middle of the world, the numbers and the screen. Name and pilot need the room above. Where the screen has
     * some left under the world, it hangs lower, so the speech bubble fits between the name and the world. The row of
     * modules always keeps its place.
     */
    val middle=maxOf(tight,minOf(name+SPEECH_ROOM+globe*.5f,viewport-104.dp-globe/2))
    /** Without that room the bubble takes the place of the name while it is there. */
    val cramped=middle-globe/2<name+22.dp
    /** Where the pilot's words may stand: left of the figure, under the name or in its place. */
    val speech get()=words(if(cramped).3f else .27f,cramped)
    /** The points of a sun stand higher, above its Allgorithmus, so the words end earlier. */
    val sunSpeech get()=words(if(sunCramped).375f else .395f,sunCramped)
    /** At a sun the bubble takes the place of the name sooner. */
    val sunCramped=cramped || middle-globe*.395f<name+63.dp
    private fun words(above:Float,over:Boolean)=DpRect(0.dp,if(over)0.dp else name+3.dp,width/2+globe*.02f,maxOf(middle-globe*above,if(over)name else 0.dp))
    /** Below the world the room belongs to the table. */
    val foot=middle+globe/2+4.dp
}

/** What the filling of a place is remembered by, from the table to the debriefing. */
internal fun Voyage.placeKey(f:Fight)="${id}/${system}/${stop}/${f.site}/${f.rival}"

/** Three lines of speech. */
private val SPEECH_ROOM=66.dp

/** The top of the table: the name, the world with the score in the middle, the pilot on top of it. */
@Composable internal fun FightStage(v:Voyage,f:Fight,frame:StageFrame,selected:Int=-1,modifier:Modifier=Modifier,
    actor:Actor=remember { Actor() },guide:Boolean=false,guided:()->Unit={}) {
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
    val key=v.placeKey(f)
    val colors=remember(kind,tone) { paints(if(starFight)Stop.SUN else kind,tone) }
    val filling=rememberFilling(key,(f.score/f.target.coerceAtLeast(1.0)).toFloat(),colors.size)
    val w=frame.width
    val cramped=if(starFight)frame.sunCramped else frame.cramped
    val talk=rememberTalk(v,f,react,guide,cramped,guided)
    Box(modifier.fillMaxWidth().height(frame.height)) {
        // The scene runs from edge to edge of the screen, behind the words.
        Box(Modifier.fillMaxSize().bleed(16.dp)) {
            Scene(v,f,arena,kind,tone,floating,starFight,mood,react,frame,selected,actor,filling,colors,Modifier.fillMaxSize()) { talk.poke(v,f) }
        }
        val aside by animateFloatAsState(if(cramped && talk.line!=null)0f else 1f,if(LocalCalm.current)snap() else tween(220),label="Name")
        Column(Modifier.graphicsLayer { alpha=aside }.width(w*.5f).padding(top=2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Label(rival?.topic ?: f.subject,if(rival!=null)Haze else subjectTone(f.subject))
            if(rival==null && arena!=null)Lettered(arena.name,v.here.tongue,v.here.script,20) else Title(rival?.name ?: v.destination(),20)
        }
        // Exactly in the middle of the screen, on the world or around the Allgorithmus of a sun.
        Box(Modifier.align(Alignment.TopCenter).offset(y=frame.middle-frame.height/2).height(frame.height).width(frame.globe).semantics {
            contentDescription="Ziel ${number(f.score)} von ${number(f.target)}"
            stateDescription=counted(f.turns,"Versuch","Versuche")+" übrig"
            progressBarRangeInfo=ProgressBarRangeInfo(f.tint,0f..1f)
        },contentAlignment=Alignment.Center) {
            Score(f,key,frame,starFight)
        }
        SpeechBubble(talk,actor,if(starFight)frame.sunSpeech else frame.speech,pilotTint[v.pilot.ordinal],tone,16.dp) { talk.poke(v,f) }
    }
}

/** The reached points in the upper half of the world and the goal in the lower one, bent as if they were painted on it. */
@Composable private fun Score(f:Fight,key:String,frame:StageFrame,works:Boolean) {
    val calm=LocalCalm.current
    val from=remember(key) { shownPoints[key] ?: f.score }
    val run=remember(key,f.score) { Animatable(if(calm || (shownPoints[key] ?: f.score)==f.score)1f else 0f) }
    val base=remember(key,f.score) { shownPoints[key] ?: from }
    // The number climbs together with the drop and gives a small hop when it arrives.
    val hop=remember(key) { Animatable(0f) }
    LaunchedEffect(key,f.score,calm) {
        shownPoints[key]=f.score
        if(calm) { run.snapTo(1f);return@LaunchedEffect }
        if(run.value<1f) {
            // The number climbs once the drop has reached the colour.
            delay(1060)
            launch { hop.animateTo(1f,tween(420,easing=FastOutSlowInEasing));hop.animateTo(0f,spring(.38f,240f)) }
            run.animateTo(1f,tween(760,easing=FastOutSlowInEasing))
        }
    }
    val hands=rememberHands()
    val clock=stageClock()
    val board=remember { Scoreboard() }
    Canvas(Modifier.size(frame.globe)) {
        val shown=base+(f.score-base)*run.value
        scoreOnBall(hands,board,center,size.minDimension/2,worldly(shown),worldly(f.target),(shown/f.target.coerceAtLeast(1.0)).toFloat(),works,hop.value,if(calm)0f else clock.value)
    }
}

/** Keeps the numbers readable whatever colour flows behind them. */
internal val ScoreShadow=androidx.compose.ui.graphics.Shadow(Color(0xe6060912),Offset(0f,1.5f),18f)

/** Seconds on the shared nebula clock; still with reduced motion. */
@Composable private fun stageClock()=LocalNebula.current

@Composable private fun Scene(v:Voyage,f:Fight,arena:Body?,kind:Stop,tone:Color,floating:Boolean,starFight:Boolean,
    mood:Mood,react:Boolean,frame:StageFrame,selected:Int,actor:Actor,filling:Filling,colors:List<Color>,modifier:Modifier,poked:()->Unit) {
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
    // Sending the drop is the pilot's part: the hands go up and the eyes follow it into the world.
    LaunchedEffect(actor,filling,calm) {
        if(calm)return@LaunchedEffect
        snapshotFlow { filling.pour.value>0f && filling.pour.value<1f }.collect { sending->
            if(sending)actor.send.animateTo(1f,spring(.6f,300f)) else actor.send.animateTo(0f,tween(320))
        }
    }
    val lean=rememberLean()
    val vessel=remember { Vessel() }
    val far=remember { Vessel() }
    val works=remember(v.id,v.system) { Clockwork(.4f+v.wake*TURNS) }
    val pilot=v.pilot
    Canvas(modifier
        .testTag("table-pilot")
        .semantics {
            contentDescription=pilot.title
            if(mood!=Mood.CALM)stateDescription=mood.description
        }
        .pointerInput(calm) {
            detectTapGestures { at->
                if(actor.hit.inflate(12.dp.toPx()).contains(at)) {
                    fx.tick(.45f)
                    poked()
                    if(!calm)scope.launch {
                        try {
                            actor.turn(MutatePriority.UserInput) { poke(floating,v.pilot) }
                        } catch(_:CancellationException) {}
                    }
                }
            }
        }) {
        val t=clock.value
        val shield=v.pilot.title in f.shields
        val level=filling.level.value
        filling.flood.advance(t,lean.value,abs(filling.level.velocity).coerceAtMost(1f))
        val o=Offset(size.width/2,frame.middle.toPx())
        val r=frame.globe.toPx()/2
        if(!starFight)farSun(v,f,works,t,Offset(size.width*.105f,o.y+r*.80f),r*.155f,far,filling.flash.value)
        when {
            starFight->starStage(v,f.rival,actor,mood,t,o,r,shield,filling,vessel,colors,works)
            floating->giantStage(v,arena,kind,tone,o,r,actor,mood,t,shield,filling,vessel,colors)
            else->groundStage(v,arena,kind,tone,o,r,actor,mood,t,shield,filling,vessel,colors)
        }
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
    if(send.value>0f) {
        // Both hands up around the drop, then after it.
        val k=send.value
        p.armL+=(24f-p.armL)*k;p.armR+=(24f-p.armR)*k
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

private val Daylight=Offset(-.62f,-.78f)
/** The little world is walked in bigger angles than the turns in Acts.kt are written for. */
private const val STRIDE=2.5f
/** Where the decoration of a holiday stands, as an angle from the top of the world. */
private const val FEAST_AT=-1.12f

/** Moons on their way around the world, behind it or in front. They wake up with it. */
private fun DrawScope.moons(count:Int,o:Offset,r:Float,tone:Color,t:Float,level:Float,front:Boolean) {
    for(k in 0 until min(count,4)) {
        val a=t*(.15f-.025f*k)+k*1.9f
        if((sin(a)>=0f)!=front)continue
        val reach=r*(1.34f+.15f*k)
        val c=lerp(ashen(tone),lerp(tone,Moonlight,.35f),level)
        moon(o+Offset(cos(a)*reach,sin(a)*reach*.82f),r*(.075f-.008f*k),c,Daylight)
    }
}

/** The drop on its way from the pilot's hands at [from] into the world. */
private fun DrawScope.sending(f:Filling,from:Offset,o:Offset,r:Float,colors:List<Color>,t:Float) {
    val p=f.pour.value
    if(p<=0f)return
    val lean=.10f
    drop(from,o+Offset(sin(lean),-cos(lean))*r,Offset(o.x+r*.18f,o.y+r*min(.9f,1.02f-2.2f*f.level.value)),p,r*(.055f+.05f*f.weight),colors,t)
}

/** Landed: the pilot walks on top of the little world, the rocket stands beside them. */
private fun DrawScope.groundStage(v:Voyage,arena:Body?,kind:Stop,tone:Color,o:Offset,r:Float,a:Actor,mood:Mood,t:Float,shield:Boolean,
    f:Filling,vessel:Vessel,colors:List<Color>,core:Float=1f) {
    val u=1.dp.toPx()
    val level=f.level.value.coerceIn(0f,1f)
    val figure=(r*.68f).coerceIn(42*u,70*u)
    a.radius=r*STRIDE
    a.unit=figure
    // A full world breathes out once.
    val pulse=1f+.05f*sin(PI.toFloat()*f.bloom.value.coerceIn(0f,1f))*(1f-f.bloom.value)
    val rr=r*pulse
    radiance(o,rr,colors,t,f.flash.value,f.bloom.value,level)
    moons(arena?.moonCount ?: 0,o,r,tone,t,level,false)
    world(o,rr,kind,tone,Daylight,arena?.rings ?: false,t/40f,arena?.grain ?: 21,level,t,vessel,f.flood,colors,f.flash.value,core)
    with(f.flood) { beads(o,rr,colors) }

    // The rocket stands on its legs to the right of the pilot.
    val rocketAt=1.16f
    val rs=figure/(19f*u)*.86f
    val ground=o+Offset(sin(rocketAt),-cos(rocketAt))*rr
    shadow(ground,rocketAt,figure*.32f)
    rotate(Math.toDegrees(rocketAt.toDouble()).toFloat()+a.nudge.value*5f*sin(t*26f),ground) {
        // The pilot's own rocket stands on its fins (or feet).
        rocket(ground-Offset(0f,(shipFoot(v.pilot)*.19f-3f)*u*rs),-PI.toFloat()/2,t,rs,0f,v.pilot)
    }

    // On holidays something is set up on the other side, out of the pilot's way.
    Feasts.now?.let {
        val at=o+Offset(sin(FEAST_AT),-cos(FEAST_AT))*rr
        shadow(at,FEAST_AT,figure*.3f)
        rotate(Math.toDegrees(FEAST_AT.toDouble()).toFloat(),at) { feastProp(it,at,figure*.86f,t) }
    }

    // The pilot on the surface.
    val walk=.62f+(a.walk.value+.05f)*STRIDE
    val rolling=a.scene==Act.ROLL
    val moving=if(a.walk.isRunning && !rolling)1f else 0f
    val phase=a.walk.value*a.radius/(figure*.16f)
    val hop=a.hop.value
    val air=hop>0f && hop<1f
    val lift=4f*hop*(1f-hop)*figure*.42f*a.hopHeight+(if(moving>0f)abs(sin(phase))*figure*.03f else 0f)+
        a.rise.value*figure*(1f+.08f*sin(t*3f))
    val pn=Offset(sin(walk),-cos(walk))
    val feet=o+pn*rr
    // Where the pilot has walked, the ground glows for a moment in the colours of the world.
    if(moving>0f && level>0f)for(i in 1..5) {
        val b=walk-(if(a.facing.value>0f)1f else -1f)*i*.075f
        drawCircle(colors[i%colors.size].copy(.5f*(1f-i/6f)),figure*.045f,o+Offset(sin(b),-cos(b))*(rr+1.5f*u))
    }
    shadow(feet,walk,figure*.3f*(1f-.5f*(lift/figure).coerceIn(0f,1f)))
    rotate(Math.toDegrees(walk.toDouble()).toFloat(),feet) { groundProp(a,feet,figure,t) }
    val pose=a.pose(t,moving,phase,air,false)
    val k=figure/100f
    val sq=a.squash.value
    val sway=if(moving>0f || rolling)0f else if(a.gesture==Gesture.DANCE)6f*sin(t*6.5f) else 2.5f*sin(t*.9f)
    withTransform({
        translate(feet.x+pn.x*lift,feet.y+pn.y*lift)
        rotate(Math.toDegrees(walk.toDouble()).toFloat()*.8f+sway,Offset.Zero)
        scale(k*a.width*(1f+.12f*sq),k*(1f-.16f*sq+.012f*sin(t*2.1f)),Offset.Zero)
        translate(-50f,-94f+9f*a.sit.value)
    }) { performer(v.pilot,a,mood,t,pose,shield) }
    val body=feet+pn*(lift+figure*.5f)
    a.hit=Rect(body-Offset(figure*.5f,figure*.5f),Size(figure,figure))
    moons(arena?.moonCount ?: 0,o,r,tone,t,level,true)
    if(Eggs.signs.stuck)duck(o+Offset(r*1.36f,r*.50f),r*.17f,t)
    sending(f,feet+pn*(lift+figure*1.02f),o,rr,colors,t)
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

private fun DrawScope.shadow(at:Offset,angle:Float,width:Float) {
    rotate(Math.toDegrees(angle.toDouble()).toFloat(),at) {
        drawOval(Color(0xff0a0e1a).copy(.32f),at-Offset(width/2,width*.09f),Size(width,width*.18f))
    }
}

/** Over a gas giant: the rocket hovers beside it and the pilot floats above on a cable. */
private fun DrawScope.giantStage(v:Voyage,arena:Body?,kind:Stop,tone:Color,o:Offset,r:Float,a:Actor,mood:Mood,t:Float,shield:Boolean,
    f:Filling,vessel:Vessel,colors:List<Color>,core:Float=1f) {
    val u=1.dp.toPx()
    val level=f.level.value.coerceIn(0f,1f)
    val rr=r*(1f+.05f*sin(PI.toFloat()*f.bloom.value.coerceIn(0f,1f))*(1f-f.bloom.value))
    radiance(o,rr,colors,t,f.flash.value,f.bloom.value,level)
    moons(arena?.moonCount ?: 2,o,r,tone,t,level,false)
    world(o,rr,kind,tone,Daylight,arena?.rings ?: true,t/40f,arena?.grain ?: 35,level,t,vessel,f.flood,colors,f.flash.value,core)
    with(f.flood) { beads(o,rr,colors) }
    moons(arena?.moonCount ?: 2,o,r,tone,t,level,true)
    val figure=(r*.62f).coerceIn(40*u,62*u)
    val centre=Offset(o.x+r*.42f+sin(t*.37f)*r*.07f,max(o.y-r-figure*.5f+sin(t*.53f+1f)*r*.05f,figure*.62f))
    afloat(v,a,mood,t,shield,Offset(min(o.x+r*1.42f,size.width-20*u),o.y-r*.86f),centre,figure)
    Feasts.now?.let { feastRock(it,o+Offset(-r*1.30f,r*.34f),figure*.74f,t) }
    if(Eggs.signs.stuck)duck(o+Offset(r*1.36f,r*.50f),r*.17f,t)
    sending(f,centre-Offset(0f,figure*.6f),o,rr,colors,t)
}

/** The works has already turned this far when the wake is complete, so it does not start over on every screen. */
private const val TURNS=9f

/**
 * The sun of the system, far behind the planet. With every right answer its works gets a little faster and its
 * pastels a little stronger; [flash] is the greeting when a drop has just arrived.
 */
private fun DrawScope.farSun(v:Voyage,f:Fight,works:Clockwork,t:Float,o:Offset,r:Float,vessel:Vessel,flash:Float) {
    val wake=v.wake
    val turn=works.run(t,pace(wake,0f)+1.6f*flash)
    if(v.here.center==Center.HOLE)revived(o,r*1.7f,0f,t,vessel,rest=.45f*wake) { hole(o,r*.62f,t,open=.3f*wake) }
    else sunny(o,r*(1f+.06f*flash),v.rivalAt(v.system),wake,0f,t,turn,vessel,glow=v.here.stars.firstOrNull()?.let { Color(it.tone) },cog=.74f,open=.22f*wake+.4f*flash)
}

/** Before a sun: it hangs in the middle like any world, its Allgorithmus at work between the numbers. */
private fun DrawScope.starStage(v:Voyage,rival:Int,a:Actor,mood:Mood,t:Float,o:Offset,r:Float,shield:Boolean,f:Filling,vessel:Vessel,colors:List<Color>,works:Clockwork) {
    val u=1.dp.toPx()
    val rr=r*(1f+.05f*sin(PI.toFloat()*f.bloom.value.coerceIn(0f,1f))*(1f-f.bloom.value))
    sunAt(v,rival,o,rr,t,f,vessel,colors,works,.42f)
    val figure=(r*.62f).coerceIn(40*u,62*u)
    val centre=Offset(o.x+r*.62f+sin(t*.37f)*r*.07f,max(o.y-r-figure*.42f+sin(t*.53f+1f)*r*.05f,figure*.62f))
    afloat(v,a,mood,t,shield,Offset(min(o.x+r*1.48f,size.width-20*u),o.y-r*.72f),centre,figure)
    Feasts.now?.let { feastRock(it,o+Offset(-r*1.36f,r*.40f),figure*.74f,t) }
    if(Eggs.signs.stuck)duck(o+Offset(r*1.40f,r*.62f),r*.17f,t)
    sending(f,centre-Offset(0f,figure*.6f),o,rr,colors,t)
}

/** The sun of a fight with all its light: the last push fills it, and once full its Allgorithmus is awake. */
private fun DrawScope.sunAt(v:Voyage,rival:Int,o:Offset,r:Float,t:Float,f:Filling,vessel:Vessel,colors:List<Color>,works:Clockwork,cog:Float) {
    val level=f.level.value.coerceIn(0f,1f)
    val wake=v.wake
    val turn=works.run(t,pace(wake,level)+1.4f*f.flash.value)
    radiance(o,r,colors,t,f.flash.value,f.bloom.value,level)
    if(rival==SINGULARITY_ID) {
        val k=r*.62f
        revived(o,r*1.25f,level,t,vessel,f.flood,colors,f.flash.value,rest=.45f*wake) { hole(o,k,t,open=if(level>=1f)1f else .22f*wake+.5f*level) }
    } else sunny(o,r,rival,wake,level,t,turn,vessel,f.flood,f.flash.value,v.star.takeIf { rival!=COMMISSION_ID }?.let { Color(it.tone) },cog=cog,beat=f.flash.value)
    with(f.flood) { beads(o,r,colors) }
}

/** The rocket hovers at [rocketAt] and the pilot floats around [centre] on a cable outside it. */
private fun DrawScope.afloat(v:Voyage,a:Actor,mood:Mood,t:Float,shield:Boolean,rocketAt:Offset,centre:Offset,figure:Float) {
    val u=1.dp.toPx()
    // The rocket hovers on a calm flame, rocking gently.
    val rs=figure/(19f*u)*1.0f
    val ro=rocketAt+Offset(0f,sin(t*1.3f)*3f*u)
    rocket(ro,-PI.toFloat()/2+.07f*sin(t*.7f),t,rs,.55f,v.pilot)
    // The hatch on the side of the hull, where the cable leaves.
    val hatch=ro+Offset((if(centre.x<ro.x)-3.6f else 3.6f)*u*rs,-1f*u*rs)
    drawCircle(Color(0xffc9c2d8),1.4f*u*rs,hatch)

    // The pilot drifts on the cable, slowly turning, and tumbles when happy.
    val k=figure/100f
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
    a.radius=size.width
    a.unit=figure
}

/**
 * After a fight: the last drop falls, the world blooms and the pilot celebrates. In a sun the Allgorithmus is awake
 * and its planets turn in its light. A lost place shows how far it got.
 */
@Composable internal fun Aftermath(v:Voyage,f:Fight,nova:Boolean,modifier:Modifier=Modifier,actor:Actor=remember { Actor() }) {
    val calm=LocalCalm.current
    val clock=stageClock()
    val arena=v.arena
    val rival=f.rival
    val star=rival>=0 || rival==SINGULARITY_ID || f.stop==Stop.SUN
    val kind=arena?.kind ?: f.stop
    val tone=if(star && rival!=SINGULARITY_ID)rivalColor(rival) else arena?.subject?.color ?: subjectColor(f.subject)
    val colors=remember(kind,tone) { paints(if(star)Stop.SUN else kind,tone) }
    val filling=rememberFilling(v.placeKey(f),(f.score/f.target.coerceAtLeast(1.0)).toFloat(),colors.size,520)
    val vessel=remember { Vessel() }
    val works=remember { Clockwork(.4f+v.wake*TURNS) }
    val lean=rememberLean()
    val hands=rememberHands()
    val board=remember { Scoreboard() }
    val tally=rememberTally("${v.id}:${v.placeKey(f)}",f.won)
    // A goal left far behind: once the world is full, it puts on sunglasses.
    val cool=remember { Animatable(0f) }
    LaunchedEffect(calm) { if(v.dazzling) { if(calm)cool.snapTo(1f) else { delay(2600);cool.animateTo(1f,spring(.55f,90f)) } } }
    LaunchedEffect(actor,calm) {
        if(calm)return@LaunchedEffect
        delay(if(f.won)1900 else 500)
        var n=0
        while(true) {
            actor.turn(MutatePriority.Default) { react(if(f.won)Mood.CHEER else Mood.SAD,star || kind==Stop.BIG,v.pilot,n) }
            n++
            delay(700)
        }
    }
    LaunchedEffect(filling,calm) {
        if(!calm)snapshotFlow { filling.pour.value>0f && filling.pour.value<1f }.collect { actor.send.animateTo(if(it)1f else 0f,tween(260)) }
    }
    val what=(arena?.name ?: rivalOf(rival)?.name ?: f.stop.title)
    Canvas(modifier.semantics { contentDescription=if(f.won)"$what leuchtet in allen Farben, ${number(f.score)} von ${number(f.target)} Punkten" else "$what ist noch nicht ganz bunt, ${number(f.score)} von ${number(f.target)} Punkten" }) {
        val t=clock.value
        filling.flood.advance(t,lean.value,abs(filling.level.velocity).coerceAtMost(1f))
        val mood=if(f.won)Mood.CHEER else Mood.WORRY
        if(tally.cheering && tally.since.isNaN())tally.since=t
        val age=if(tally.since.isNaN())-1f else t-tally.since
        // The points stand on the world as they did during the landing, the goal below them.
        fun score(o:Offset,r:Float,works:Boolean) {
            val shown=f.score*tally.count.value
            scoreOnBall(hands,board,o,r,worldly(shown),worldly(f.target),(shown/f.target.coerceAtLeast(1.0)).toFloat(),works,tally.hop.value,if(calm)0f else t)
        }
        val r=min(size.height*.36f,size.width*.31f)
        val o=Offset(size.width/2,size.height*.6f)
        if(!star) {
            if(f.won)triumph(o,r,colors,tally.light.value,age,t,v.fights+7,calm)
            if(kind==Stop.BIG)giantStage(v,arena,kind,tone,o,r,actor,mood,t,false,filling,vessel,colors,0f)
            else groundStage(v,arena,kind,tone,o,r,actor,mood,t,false,filling,vessel,colors,0f)
            // Pushed up on the forehead, so the points stay free.
            sunglasses(o-Offset(0f,r*.72f),r*.56f,cool.value)
            score(o,r,false)
            return@Canvas
        }
        val c=Offset(size.width*.5f,size.height*.52f)
        val s=min(size.height*.32f,size.width*.29f)
        val ball=s*(if(rival==SINGULARITY_ID).7f else .92f)
        if(f.won)triumph(c,ball,colors,tally.light.value,age,t,v.fights+7,calm)
        // The planets of the system, all in colour, on one wide ring around their star.
        fun planets(front:Boolean) {
            for((i,b) in v.here.bodies.withIndex()) {
                val a=t*.22f+i*2f*PI.toFloat()/v.here.bodies.size
                if((sin(a)>=0f)!=front)continue
                val p=c+Offset(cos(a)*size.width*.42f,sin(a)*s*(if(front)1.3f else .9f))
                val l=(c-p)/(c-p).getDistance().coerceAtLeast(1f)
                world(p,s*(.15f+.09f*b.size)*(1f+.15f*sin(a)),b.kind,b.subject.color,l,b.rings,t/40f,b.grain,v.tintOf(b.index),t,vessel)
            }
        }
        planets(false)
        if(nova)giant(c,s*.9f,t,core=false)
        sunAt(v,rival,c,ball,t,filling,vessel,colors,works,.62f)
        planets(true)
        score(c,ball,true)
        val figure=s*.72f
        val centre=Offset(size.width*.14f+sin(t*.37f)*size.width*.015f,size.height*.2f+sin(t*.53f+1f)*size.height*.03f)
        afloat(v,actor,mood,t,false,Offset(size.width*.1f,size.height*.82f),centre,figure)
        val p=filling.pour.value
        if(p>0f)drop(centre-Offset(0f,figure*.6f),c-Offset(s*.2f,s*.74f),Offset(c.x,c.y+s*min(.9f,1.02f-2.2f*filling.level.value)),p,s*.14f,colors,t)
    }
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
