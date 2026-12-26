package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/*
 * The story before the first flight, told in six moving pictures. Colour is a question that somebody understood. In the
 * middle of every sun an Allgorithmus turned such questions into light, until all answers came on their own and nobody
 * asked any more. The works stopped, the suns burnt out, everything went grey. One last "Warum?" became the last drop,
 * and it woke the crew.
 */

/** The key under which a learner has seen the story. */
const val PROLOGUE="geschichte"

/**
 * One picture: what is said, how long it plays, the moment that stands still with reduced motion, and how long the words
 * [wait]. The music in story_music.m4a follows these times, see tools/filmscore.py.
 */
internal enum class Scene(private val words:String,val seconds:Float,val still:Float,val wait:Float) {
    GALAXY("Früher leuchtete die Galaxie in allen Farben.",9f,6f,2.4f),
    HEART("In jeder Sonne arbeitete ein Allgorithmus. Aus jeder verstandenen Frage machte er Licht und Farbe.",9f,5.2f,.2f),
    GREY("Dann kamen die Antworten von allein. Niemand fragte mehr. Der Allgorithmus blieb stehen, und alles wurde grau.",10.5f,8.5f,0f),
    ASK("Nur %s fragte noch: „Warum?“ Daraus wurde der letzte Tropfen Farbe.",10.5f,8.6f,.2f),
    CREW("Er weckte einen nach dem anderen. Sieben Helden, ein Versprechen:",9f,8.2f,0f),
    LAUNCH("Wir bringen die Farben zurück, Planet für Planet. Und wir wecken den Allgorithmus in jeder Sonne.",Float.MAX_VALUE,12f,6f);

    /** [teller] is the one who still asks. */
    fun text(teller:Pilot)=words.replace("%s",teller.title)
    /** Where it begins in the music. */
    val begin get()=entries.take(ordinal).sumOf { it.seconds.toDouble() }.toFloat()
}

private const val TAU=(2*PI).toFloat()
private val light=Offset(-.62f,-.78f)
private val rainbow=spectrum
private fun smooth(x:Float,a:Float=0f,b:Float=1f):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*(3-2*k) }

/** When something in a scene happens that can be felt: seconds, strength, and whether it is a firm knock. */
private fun touches(s:Scene):List<Triple<Float,Float,Boolean>> =when(s) {
    Scene.GALAXY->listOf(Triple(.15f,.3f,false),Triple(.85f,.45f,false),Triple(BURST,1f,true))
    Scene.HEART->(0..5).flatMap { listOf(Triple(it*BEAT+.05f,.5f,false),Triple(it*BEAT+.27f,.3f,false)) }
    // The works stutters and stops.
    Scene.GREY->listOf(Triple(.05f,.45f,false),Triple(.27f,.28f,false),Triple(1.6f,.32f,false),Triple(3.3f,.2f,false),Triple(WAVE,.9f,true))
    Scene.ASK->listOf(Triple(1.5f,.25f,false),Triple(4.5f,.3f,false),Triple(5f,.4f,false),Triple(HIT,1f,true))
    Scene.CREW->Pilot.entries.indices.map { Triple(hopAt(it),.4f+.08f*it,it==6) }+Triple(LEAP,1f,true)
    // Ignition builds up, then they are off, then each of them arrives.
    Scene.LAUNCH->(0..8).map { Triple(.1f+it*.15f,.2f+.06f*it,false) }+Triple(LIFT,1f,true)+Pilot.entries.indices.map { Triple(landAt(it),.5f,false) }+Triple(TITLE,1f,true)
}
// Moments within their pictures, all on a beat of the music: 80 a minute.
private const val BURST=1.5f
private const val BEAT=1.5f
private const val WAVE=4f
private const val HIT=6f
private const val LEAP=7.5f
private const val LIFT=1.5f
private const val TITLE=6f
private const val FLIGHT=3f
private fun hopAt(i:Int)=1.5f+i*.75f
private fun startAt(i:Int)=LIFT+i*.1875f
private fun landAt(i:Int)=startAt(i)+FLIGHT

/**
 * Plays the story. Taps go on, "Überspringen" and the last key leave it. Whoever has [known] it already gets a large key
 * in the lower right corner instead, there from the first frame, which leads to the flight at once ([skip]).
 */
@Composable fun Prologue(teller:Pilot=Pilot.LUNA,known:Boolean=false,skip:()->Unit={},done:()->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    val scene=Scene.entries[index]
    val time=remember { mutableFloatStateOf(0f) }
    // The title card waits for a tap indefinitely. Keep the screen on only through the film.
    var playing by remember(scene) { mutableStateOf(true) }
    var leaving by remember { mutableStateOf(false) }
    if(playing && !leaving) {
        val view=LocalView.current
        LifecycleResumeEffect(view) {
            val previous=view.keepScreenOn
            view.keepScreenOn=true
            onPauseOrDispose { view.keepScreenOn=previous }
        }
    }
    // Where the previous picture stood when the next one came in, so it goes on moving while it fades.
    var left by remember { mutableFloatStateOf(0f) }
    // How far the picture is already past its start when it follows on its own.
    var late by remember { mutableFloatStateOf(0f) }
    var led by remember { mutableIntStateOf(-1) }
    // The last frame that was counted. A cut must not lose one, or the picture falls behind the music.
    val tick=remember { LongArray(1) }
    fun go(to:Int,flow:Boolean) {
        if(to !in Scene.entries.indices)return
        late=if(flow)(time.floatValue-scene.seconds).coerceIn(0f,.1f) else 0f
        // On its own the music simply plays on. Whoever taps takes it along.
        led=if(flow)to else -1
        left=time.floatValue
        time.floatValue=late
        index=to
    }
    fun next()=go(index+1,false)
    fun leave(then:()->Unit) {
        if(leaving)return
        leaving=true
        fx.closeStory()
        then()
    }
    BackHandler { if(index>0)go(index-1,false) else leave(done) }
    DisposableEffect(fx) { onDispose { fx.closeStory() } }
    LaunchedEffect(scene,calm,fx.stage,leaving) {
        if(leaving)return@LaunchedEffect
        // Let the first picture reach the screen before opening the audio resources.
        var last=tick[0]
        if(led!=index)last=withFrameNanos { it }
        fx.openStory(!calm)
        if(calm) {
            time.floatValue=scene.still
            fx.playStory(scene.begin)
            // Still pictures advance by hand. Bound the awake time by the remaining soundtrack.
            delay(((Scene.LAUNCH.begin+Scene.LAUNCH.still-scene.begin)*1000).toLong())
            playing=false
            return@LaunchedEffect
        }
        // Start the animation on the first frame. A late decoder joins at the current position.
        val begin=scene.begin
        var now=if(led==index)late else time.floatValue
        if(led!=index)fx.playStory(begin+now)
        led=-1
        val cues=touches(scene)
        var felt=cues.count { it.first<now-.05f }
        var frames=0
        while(true) {
            val at=withInfiniteAnimationFrameNanos { it }
            // After a pause the story goes on where it was.
            now+=((at-last)/1e9).toFloat().coerceIn(0f,.5f)
            last=at
            tick[0]=at
            if(!fx.storyReady)fx.playStory(begin+now)
            if(scene==Scene.LAUNCH && now>=scene.still && playing)playing=false
            // The ear notices a tenth of a second. The picture leans towards the music, too little at once to be seen.
            if(++frames%20==0)fx.storyAt()?.let { heard->
                val off=heard-begin-now
                if(abs(off) in .03f..1.2f)now=max(0f,now+off*.12f)
            }
            time.floatValue=now
            while(felt<cues.size && now>=cues[felt].first) {
                val (_,strength,firm)=cues[felt++]
                fx.tick(strength,firm)
            }
            if(now>=scene.seconds) { go(index+1,true);break }
        }
    }
    // The large pictures are painted in the background while the first words are still coming in.
    val stage=remember(teller) { Stagecraft(teller) }
    LaunchedEffect(stage) { stage.warm() }
    Box(Modifier.fillMaxSize().background(Color(0xff070a13)).testTag("prologue")
        .pointerInput(Unit) { detectTapGestures { fx.notch(.3f);next() } }
        .semantics { onClick("Weiter") { next();true } }) {
        // Read here and not while drawing: scene and time change together, so no picture ever shows the wrong moment.
        val t=time.floatValue
        val before=left
        val fade=if(calm || scene==Scene.GALAXY)1f else smooth(t,0f,.9f)
        if(fade<1f && scene.ordinal>0)Canvas(Modifier.fillMaxSize().graphicsLayer { alpha=1f-smooth(t,.2f,.9f);val k=1f+.10f*fade;scaleX=k;scaleY=k }) {
            with(stage) { play(Scene.entries[scene.ordinal-1],before+t) }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha=fade;val k=.94f+.06f*fade;scaleX=k;scaleY=k }) {
            with(stage) { play(scene,t) }
        }
        // The large key takes room from the words. On a short screen they get smaller, so they stay clear of the picture.
        val tight=known && scene!=Scene.LAUNCH && LocalConfiguration.current.screenHeightDp<700
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max=560.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal=28.dp,vertical=26.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(if(tight)12.dp else 22.dp)) {
            if(scene==Scene.LAUNCH) {
                val titleTime=if(calm)3f else (t-TITLE).coerceIn(0f,3f)
                BasicText(remember(titleTime) { headline(titleTime) },Modifier.graphicsLayer { translationY=(1f-smooth(titleTime,0f,1.2f))*18.dp.toPx() },
                    TextStyle(fontFamily=Display,fontWeight=FontWeight.Black,fontSize=46.sp,letterSpacing=(-1).sp),
                    maxLines=1,autoSize=TextAutoSize.StepBased(24.sp,46.sp,1.sp))
            }
            val words=remember(scene,teller) { scene.text(teller) }
            // Stop updating the text once the last word has faded in.
            val lastWord=remember(words) { 1.15f+.13f*words.count { it==' ' } }
            Caption(words,if(calm)99f else (t-scene.wait).coerceIn(0f,lastWord),Modifier.heightIn(min=if(tight)0.dp else 96.dp),if(tight)15.5f else 21f)
            if(scene==Scene.LAUNCH)Action("Los geht's",tint=Color(0xff5ef0c0),icon=23,modifier=Modifier.testTag("prologue-start")) { leave(done) }
            else if(known)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                // The key keeps its size, the drops move closer together where it is narrow.
                Box(Modifier.weight(1f)) { Steps(index,(t/scene.seconds).coerceIn(0f,1f),15) }
                InstaSkip { leave(skip) }
            } else Steps(index,(t/scene.seconds).coerceIn(0f,1f))
        }
        if(scene!=Scene.LAUNCH && !known)Box(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .clickable(role=Role.Button) { fx.notch();leave(done) }.testTag("prologue-skip").padding(horizontal=16.dp,vertical=13.dp)) {
            Text("Überspringen",color=Color(0xffc3c7d6),fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
        }
    }
}

/** The name of the game: every letter comes in with a colour of its own and cools down to white. */
private fun headline(t:Float)=buildAnnotatedString {
    "Allgorithmus".forEachIndexed { i,letter->
        val at=t-i*.09f
        withStyle(SpanStyle(color=lerp(rainbow[i%rainbow.size],Color(0xfffff8ee),smooth(at,.6f,2f)).copy(alpha=smooth(at,0f,.55f)))) { append(letter) }
    }
}

/** The large key that ends the story without a word. */
@Composable private fun InstaSkip(skip:()->Unit) {
    val fx=LocalSound.current
    val colors=remember { nebulaOf(Color(0xff5ef0c0)) }
    val label="Direkt los"
    NebulaKey(true,colors,Modifier.testTag("prologue-insta"),seed=seedOf(label),
        semantics={ text=AnnotatedString(label);role=Role.Button },onClick={ fx.notch();skip() }) { ink->
        BasicText(label,style=TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.ExtraBold,fontSize=18.sp,letterSpacing=.1.sp,shadow=NebulaShadow),maxLines=1,softWrap=false)
        Glyph(G.SKIP,ink)
    }
}

/** The words come in one after the other, like someone telling a story. The lines never move while they do. */
@Composable private fun Caption(text:String,t:Float,modifier:Modifier,large:Float) {
    val ink=Color(0xfffff8ee)
    val words=remember(text) { text.split(' ') }
    BasicText(buildAnnotatedString {
        words.forEachIndexed { i,w->
            withStyle(SpanStyle(color=ink.copy(((t-.7f-i*.13f)/.45f).coerceIn(0f,1f)))) { append(w) }
            if(i<words.lastIndex)append(' ')
        }
    },modifier.semantics { contentDescription=text;liveRegion=LiveRegionMode.Polite },
        TextStyle(fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=large.sp,lineHeight=(large*1.38f).sp,textAlign=TextAlign.Center),
        maxLines=5,autoSize=TextAutoSize.StepBased(14.sp,large.sp,.5.sp))
}

/** Where the story stands: a drop per picture that fills with colour while it plays. */
@Composable private fun Steps(index:Int,share:Float,pitch:Int=20) {
    val vessel=remember { Vessel() }
    Canvas(Modifier.size((Scene.entries.size*pitch).dp,14.dp).clearAndSetSemantics {}) {
        for(i in Scene.entries.indices) {
            val level=if(i<index)1f else if(i==index)share else 0f
            world(Offset(size.width*(i+.5f)/Scene.entries.size,size.height/2),4.4.dp.toPx(),Stop.SMALL,rainbow[i%rainbow.size],light,false,0f,i,level,0f,vessel)
        }
    }
}

/** Stage directions follow the pilot, even when somebody else starts the story. */
internal fun introCrew(teller:Pilot)=listOf(teller)+(Pilot.entries-teller)

internal fun Pose.greeting(pilot:Pilot,since:Float) {
    // Brace for the drop, then unfold in the jump. After landing, settle into a small wave.
    val rise=smooth(since,.035f,.34f)
    val wave=sin(since*10f)*exp(-.85f*since)
    val ease=smooth(since,.8f,1.8f)
    val a=when(pilot) {
        Pilot.LUNA->53f+21f*wave
        Pilot.BIT->88f-26f*wave
        Pilot.VEGA->82f+17f*wave
        Pilot.NOVA->126f-30f*wave
        Pilot.KERNEL->35f+38f*wave
        Pilot.PIXEL->27f+24f*wave
        Pilot.OTTA->108f
    }
    val b=when(pilot) {
        Pilot.LUNA->20f-24f*wave
        Pilot.BIT->88f+26f*wave
        Pilot.VEGA->82f+17f*wave
        Pilot.NOVA->48f+16f*wave
        Pilot.KERNEL->35f-38f*wave
        Pilot.PIXEL->102f-30f*wave
        Pilot.OTTA->25f-30f*wave
    }
    armL=155f+(a-155f)*rise+(143f-a)*ease
    armR=155f+(b-155f)*rise+(43f-b)*ease
    legL=13f*wave*rise
    legR=-legL
    if(since<.24f)blink=sin(PI.toFloat()*(since/.24f).coerceIn(0f,1f))
}

/** Everything the pictures need, laid out once. */
internal class Stagecraft(private val teller:Pilot=Pilot.LUNA) {
    /** Whoever asked is woken first, the others follow. */
    private val crew=introCrew(teller)
    private val tints=crew.map { pilotTint[it.ordinal] }
    /** The same colours, full enough to stain stone. */
    private val strong=tints.map { tint->
        val hsv=FloatArray(3)
        android.graphics.Color.colorToHSV(tint.toArgb(),hsv)
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0],(hsv[1]*1.9f).coerceIn(.45f,.9f),hsv[2])))
    }
    private class Dot(val a:Float,val d:Float,val size:Float,val hue:Color,val beat:Float)
    private val rnd=Random(2027)
    /** Bright stars that twinkle in the two arms of the painted galaxy. */
    private val spiral=List(230) {
        val d=.06f+.86f*rnd.nextFloat().pow(.8f)
        val wild=(rnd.nextFloat()+rnd.nextFloat()-1f)*1.1f
        Dot(rnd.nextInt(2)*PI.toFloat()+3.1f*ln(d+.09f)+wild,d,.4f+rnd.nextFloat().pow(4)*1.5f,rainbow[rnd.nextInt(rainbow.size)],rnd.nextFloat()*TAU)
    }
    private val far=List(170) { Dot(rnd.nextFloat(),rnd.nextFloat(),.35f+rnd.nextFloat().pow(4)*1.4f,rainbow[it%rainbow.size],rnd.nextFloat()*TAU) }
    /** A world on its way round the sun of the story: [orbit] and [r] in shares of the width, [a] where it starts. */
    private class Place(val orbit:Float,val a:Float,val r:Float,val kind:Stop,val tone:Color,val rings:Boolean)
    private val places=listOf(
        Place(.355f,2.5f,.034f,Stop.SMALL,Subject.PROZESSE.color,false),Place(.43f,5.3f,.045f,Stop.DWARF,Subject.MARKETING.color,false),
        Place(.52f,.75f,.062f,Stop.SMALL,Subject.BWL.color,false),Place(.62f,3.55f,.070f,Stop.BIG,Subject.PROJEKTE.color,true),
        Place(.70f,1.75f,.056f,Stop.ICE,Subject.ARBEITSPLATZ.color,false),Place(.60f,6.0f,.040f,Stop.DWARF,Subject.BESCHAFFUNG.color,false))
    private val vessels=List(8) { Vessel() }
    private val cut=Vessel()
    private val ring=Path()

    fun warm() {
        for(c in listOf(Coat.FRESH,Coat.ASH))Globes.of(Ground.GALAXY,Color.White,1,true,c)
        val grain=5+abs(HEART_ID)%3
        for(c in listOf(Coat.FRESH,Coat.CINDER))Globes.of(Ground.FIRE,Color.White,grain,true,c)
        Globes.of(Ground.HALO,Color.White,3,true)
        Globes.of(Ground.EMBER,Color.White,grain,true,Coat.PALE)
        for(k in 0..2)Globes.of(Ground.ARCH,Color.White,k,true)
    }

    fun DrawScope.play(s:Scene,x:Float) {
        // Heavy moments go through the whole picture.
        val quake=when(s) {
            Scene.GALAXY->knock(x-BURST,1f,2.2f)
            Scene.GREY->.35f*smooth(x,2.8f,WAVE)*(if(x<WAVE)1f else 0f)+knock(x-WAVE,1.5f,1.7f)
            Scene.ASK->knock(x-HIT,1f,2.4f)
            Scene.CREW->Pilot.entries.indices.fold(0f) { sum,i->sum+knock(x-hopAt(i),.16f+.03f*i,6f) }
            Scene.LAUNCH->.55f*smooth(x,.05f,LIFT)*(1f-smooth(x,LIFT+.2f,LIFT+2.2f))+knock(x-LIFT,.7f,2f)+knock(x-TITLE,.7f,2.6f)
            else->0f
        }
        val shift=if(quake<.01f)Offset.Zero else Offset(sin(x*61f)+.6f*sin(x*97f+1f),sin(x*73f+2f)+.6f*sin(x*113f))*(3.4f*density*quake)
        withTransform({ if(quake>=.01f) { translate(shift.x,shift.y);scale(1f+.034f*quake,1f+.034f*quake,center) } }) {
            when(s) {
                Scene.GALAXY->galaxy(x)
                Scene.HEART->heart(x,0f)
                Scene.GREY->heart(x+Scene.HEART.seconds,x)
                Scene.ASK->question(x)
                Scene.CREW->crew(x)
                Scene.LAUNCH->launch(x)
            }
        }
    }
    /** A push at 0 that dies away. */
    private fun knock(since:Float,power:Float,fade:Float)=if(since<0f)0f else power*exp(-fade*since)
    /** A flash that comes from [c]: it leaves the corners darker and never turns the picture milky. */
    private fun DrawScope.flash(c:Offset,power:Float,tone:Color=Color(0xfffff6e2)) {
        if(power<=.01f)return
        val on=min(1f,power)
        drawRect(Brush.radialGradient(0f to tone.copy(on),.30f to tone.copy(on*on*.85f),1f to lerp(tone,Color(0xffffa860),.35f).copy(on*on*on*.55f),center=c,radius=size.height*.75f),blendMode=BlendMode.Screen)
    }
    /** An even scatter for [i] without a pattern the eye could follow, 0 to 1. */
    private fun loose(i:Int,salt:Float=0f):Float { val v=sin(i*12.9898f+salt*78.233f)*43758.547f;return v-kotlin.math.floor(v) }

    /** Out of focus dust close to the camera. It gives the picture its depth. */
    private fun DrawScope.bokeh(x:Float,power:Float,colour:Float,rise:Float=0f) {
        if(power<=.01f)return
        for(i in 0 until 15) {
            val near=.4f+.6f*((i*.367f)%1f)
            val u=((i*.618f)%1f+x*.014f*near*(if(i%2==0)1f else -1f)).mod(1f)
            val v=((i*.271f)%1f-x*(.010f+rise)*near).mod(1f)
            val rr=size.width*(.012f+.040f*near*near)
            val c=lerp(Color(0xffb9bdca),lerp(rainbow[i%rainbow.size],Color.White,.25f),colour)
            val on=power*(.07f+.07f*sin(x*.9f+i*2f))*(1f-.8f*smooth(v,.66f,.80f))
            val p=Offset((u*1.2f-.1f)*size.width,(v*1.2f-.1f)*size.height)
            drawCircle(Brush.radialGradient(.0f to c.copy(on),.78f to c.copy(on*.85f),1f to c.copy(0f),center=p,radius=rr),rr,p)
        }
    }

    /** Light that shoots out of [c], or into it with [inward]: thin streaks, each at its own pace. [go] runs from 0 on. */
    private fun DrawScope.streaks(c:Offset,go:Float,power:Float,colour:Float,count:Int=84,inward:Boolean=false,reach:Float=1.25f) {
        if(power<=.01f)return
        for(i in 0 until count) {
            val a=TAU*(i+.9f*loose(i,1f))/count
            val pace=.35f+1.25f*loose(i)
            val q=(go*pace+(if(inward)loose(i,2f) else 0f)).let { if(inward)1f-it.mod(1f) else it }
            if(q<=0f || q>1.3f)continue
            val d0=size.height*.62f*reach*q*q
            val d1=size.height*.62f*reach*(q+.05f+.09f*pace*q).pow(2)
            val dir=Offset(cos(a),sin(a))
            val c0=lerp(Color(0xffdfe2ec),lerp(rainbow[i%rainbow.size],Color.White,.30f),colour)
            val on=power*min(1f,q*4f)*(if(inward)min(1f,(1f-q)*4f) else 1f-smooth(q,.8f,1.3f))
            drawLine(c0.copy(on),c+dir*d0,c+dir*d1,(.7f+1.5f*pace*q)*density,StrokeCap.Round)
        }
    }

    /** A front of light that runs outwards: a bright edge, a coloured one behind it, a haze behind both. */
    private fun DrawScope.front(c:Offset,rr:Float,power:Float,colour:Float,flat:Float=1f,lean:Float=0f) {
        if(power<=.01f || rr<1f)return
        withTransform({ rotate(lean,c);scale(1f,flat,c) }) {
            drawCircle(Brush.radialGradient(.55f to Color.Transparent,.94f to lerp(Color(0xffaeb3c0),Color(0xffffc97a),colour).copy(.24f*power),1f to Color.Transparent,center=c,radius=rr),rr,c)
            if(colour>0f)drawCircle(Brush.sweepGradient(rainbow+rainbow[0],c),rr*.965f,c,alpha=min(1f,.55f*power*colour),style=Stroke(size.width*.030f))
            drawCircle(Color.White.copy(min(1f,.85f*power)),rr,c,style=Stroke(size.width*.005f))
        }
    }

    /** Now and then a meteor crosses the upper sky. */
    private fun DrawScope.meteor(x:Float,power:Float) {
        val lap=(x/3.4f).toInt()
        val q=(x-lap*3.4f)/.9f
        if(q>=1f || power<=0f)return
        val from=Offset(size.width*(.15f+.75f*((lap*.618f)%1f)),size.height*(.03f+.16f*((lap*.377f)%1f)))
        val way=Offset(if(lap%2==0)size.width*.55f else -size.width*.55f,size.height*.13f)
        val head=from+way*q
        val on=power*sin(PI.toFloat()*q)
        for(j in 0 until 12) {
            val a=from+way*max(0f,q-j*.022f);val b=from+way*max(0f,q-(j+1)*.022f)
            drawLine(lerp(Color.White,rainbow[lap%rainbow.size],j/12f).copy(on*(1f-j/12f)),a,b,(2f-.14f*j)*density,StrokeCap.Round)
        }
        drawCircle(Color.White.copy(on),1.6f*density,head)
    }

    /** The sky behind everything: far stars and thin gas. [colour] says how much of it is left. */
    private fun DrawScope.sky(x:Float,colour:Float,power:Float=1f) {
        if(power<=.01f)return
        for((i,h) in haze.withIndex()) {
            val p=Offset(size.width*(h.first.x+.05f*sin(x*.11f+i)),size.height*h.first.y)
            val rr=size.width*(.85f+.08f*sin(x*.17f+i*2f))
            drawCircle(Brush.radialGradient(listOf(lerp(Color(0xff3a4152),h.second,colour).copy((.10f+.12f*colour)*power),Color.Transparent),p,rr),rr,p)
        }
        for(s in far) {
            val on=power*(.35f+.65f*(.5f+.5f*sin(x*1.3f+s.beat)))
            val p=Offset(size.width*s.a,size.height*s.d+x*density*.5f*s.size)
            // Faint where the words stand.
            val quiet=1f-.62f*smooth(s.d,.70f,.80f)
            val c=lerp(Color(0xffb9bdca),s.hue,.45f*colour)
            drawCircle(c.copy(.80f*on*quiet),s.size*density,p)
            // The brightest few flare like stars in a telescope.
            if(s.size>1.25f && s.d<.74f) {
                val l=s.size*density*(3.5f+2.5f*on)
                drawLine(c.copy(.38f*on),p-Offset(l,0f),p+Offset(l,0f),.7f*density)
                drawLine(c.copy(.38f*on),p-Offset(0f,l),p+Offset(0f,l),.7f*density)
            }
        }
    }
    private val haze=listOf(Offset(.05f,.18f) to Color(0xff1f8f80),Offset(.98f,.34f) to Color(0xffa8552c),Offset(.18f,.70f) to Color(0xff3a4fae),Offset(.85f,.86f) to Color(0xff8a3352))

    /** The painting of the galaxy may need a moment longer than the first frame. Then it comes in softly. */
    private var veil=-1f
    private var seen=0f
    private fun unveil(x:Float):Float {
        if(veil<0f)veil=1f else if(veil<1f)veil=if(x==seen)1f else min(1f,veil+min(.05f,abs(x-seen))*1.4f)
        seen=x
        return veil
    }
    /**
     * The galaxy around [c], [reach] wide to each side and seen at a [tilt] from 0 (from the edge) to 1 (from above). Inside
     * the share [grey] of it the colours are gone, inside the share [fresh] they are back.
     */
    private fun DrawScope.swirl(c:Offset,reach:Float,x:Float,tilt:Float,roll:Float=-18f,alpha:Float=1f,grey:Float=0f,fresh:Float=0f,wind:Float=0f) {
        val turn=x*.045f+wind
        val full=Globes.of(Ground.GALAXY,Color.White,1,true)
        val ash=if(grey>0f)Globes.of(Ground.GALAXY,Color.White,1,true,Coat.ASH) else full
        if(full==null || ash==null){ veil=0f;seen=x } else {
            val on=alpha*unveil(x)
            val corner=IntOffset((c.x-reach).roundToInt(),(c.y-reach).roundToInt())
            val box=IntSize((2*reach).roundToInt().coerceAtLeast(1),(2*reach).roundToInt().coerceAtLeast(1))
            withTransform({ rotate(roll,c);scale(1f,tilt.coerceAtLeast(.05f),c) }) {
                fun lay(map:android.graphics.Bitmap,a:Float)=rotate(Math.toDegrees(turn.toDouble()).toFloat(),c) { drawImage(map.asImageBitmap(),dstOffset=corner,dstSize=box,alpha=a.coerceIn(0f,1f),blendMode=BlendMode.Screen) }
                if(grey<=0f)lay(full,on) else {
                    lay(ash,on*.80f)
                    // The border between grey and colour runs softly through the disc.
                    val soft=.20f
                    if(grey<1.2f)mask(full,c,reach,turn,on,floatArrayOf(0f,(grey-.02f).coerceIn(0f,.99f),(grey+soft).coerceIn(.01f,1f)),intArrayOf(0,0,-1))
                    if(fresh>.01f)mask(full,c,reach,turn,on*min(1f,fresh/soft),floatArrayOf(0f,(fresh-soft).coerceIn(0f,.98f),fresh.coerceIn(.02f,1f)),if(fresh>1f)intArrayOf(-1,-1,-1) else intArrayOf(-1,-1,0))
                }
            }
        }
        val a0=Math.toRadians(roll.toDouble()).toFloat();val ca=cos(a0);val sa=sin(a0)
        for(s in spiral) {
            val a=s.a+turn
            val px=cos(a)*s.d*reach;val py=sin(a)*s.d*reach*tilt
            val p=c+Offset(px*ca-py*sa,px*sa+py*ca)
            val k=if(grey<=0f || s.d>grey || s.d<fresh)1f else 0f
            val on=.45f+.55f*sin(x*1.9f+s.beat)
            if(on<=0f)continue
            drawCircle(lerp(Color(0xff9a9eac),lerp(s.hue,Color.White,.55f),k).copy(on*(.5f+.5f*k)*alpha),s.size*density*(.8f+.2f*k),p)
        }
    }

    private val disc=android.graphics.Paint().apply { isFilterBitmap=true;xfermode=android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN) }
    private var discOf:android.graphics.Bitmap?=null
    private var discShader:android.graphics.BitmapShader?=null
    /** Lays [map] over the disc, only as strong as the rings [stops] say in their [tones]. */
    private fun DrawScope.mask(map:android.graphics.Bitmap,c:Offset,reach:Float,turn:Float,alpha:Float,stops:FloatArray,tones:IntArray) {
        val clamp=android.graphics.Shader.TileMode.CLAMP
        if(discOf!==map){ discOf=map;discShader=android.graphics.BitmapShader(map,clamp,clamp) }
        val picture=discShader ?: return
        turned.setScale(2*reach/map.width,2*reach/map.height)
        turned.postTranslate(c.x-reach,c.y-reach)
        turned.postRotate(Math.toDegrees(turn.toDouble()).toFloat(),c.x,c.y)
        picture.setLocalMatrix(turned)
        disc.shader=android.graphics.ComposeShader(picture,android.graphics.RadialGradient(c.x,c.y,reach,tones,stops,clamp),android.graphics.PorterDuff.Mode.DST_IN)
        disc.alpha=(255*alpha.coerceIn(0f,1f)).roundToInt()
        drawContext.canvas.nativeCanvas.drawCircle(c.x,c.y,reach,disc)
    }
    private val turned=android.graphics.Matrix()

    // ---- 1: how it was ----
    private fun DrawScope.galaxy(x:Float) {
        // Darkness. One spark that draws everything in, and then there is light.
        val since=x-BURST
        sky(x,1f,.12f*smooth(x,0f,1f)+.88f*smooth(since,0f,1.6f))
        val heart=Offset(size.width*.5f,size.height*.37f)
        if(since<0f) {
            val k=smooth(x,.05f,BURST)
            val pulse=knock(x-.15f,1f,5f)+knock(x-.85f,1f,5f)
            streaks(heart,x*.8f,.55f*k,1f,46,true,.55f)
            val rr=size.width*(.05f+.10f*k+.05f*pulse)
            drawCircle(Brush.radialGradient(0f to Color.White.copy(k),.10f to Color(0xfffff0cf).copy(.85f*k),.35f to Color(0xffffc97a).copy(.22f*k),1f to Color.Transparent,center=heart,radius=rr),rr,heart)
            val l=size.width*(.06f+.34f*k*k+.10f*pulse)
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent,Color(0xfffff6e2).copy(.8f*k),Color.Transparent),heart.x-l,heart.x+l),heart-Offset(l,0f),heart+Offset(l,0f),1.4f*density)
            return
        }
        // It unwinds out of the burst, then the camera climbs from its edge up over the disc. In the end it dives into
        // the core, where the next picture begins.
        val born=1f-exp(-1.7f*since)
        val rise=smooth(x,BURST+.2f,6.6f)
        val dive=smooth(x,7.45f,9.3f)
        val c=Offset(size.width*(.5f+.05f*born*(1f-rise)),size.height*(.37f-.015f*dive))
        val reach=size.width*(1.46f-.58f*rise+.010f*x)*(.06f+.94f*born)*(1f+3.4f*dive*dive)
        val tilt=.10f+.46f*rise+.30f*dive+.55f*exp(-2.4f*since)
        swirl(c,reach,x+4f,tilt,-34f+17f*rise,wind=-5.2f*exp(-1.15f*since))
        streaks(heart,since*.62f,exp(-.75f*since),1f,110)
        front(heart,size.width*1.5f*(1f-exp(-1.1f*since)),exp(-1.5f*since)*1.6f,1f)
        front(heart,size.width*1.1f*(1f-exp(-.8f*max(0f,since-.22f))),exp(-1.8f*max(0f,since-.22f)),1f,.34f,-24f)
        // Down in the core they fly through its stars.
        if(dive>0f)streaks(c,(x-7.45f)*.75f,.75f*dive,.8f,90)
        val core=size.width*(.24f+.05f*sin(x*1.1f)+.9f*exp(-2.2f*since))*(1f+3f*dive)
        drawCircle(Brush.radialGradient(0f to Color(0xfffff3d6).copy(min(1f,.44f+.5f*dive+exp(-1.6f*since))),.35f to Color(0xffffc97a).copy(min(1f,.14f+.3f*dive+.5f*exp(-1.6f*since))),1f to Color.Transparent,center=c,radius=core),core,c,blendMode=BlendMode.Screen)
        // Worlds drift past on both sides, the near ones faster.
        for((i,p) in passing.withIndex()) {
            val near=p.r/.17f
            val climb=smooth(x,2.3f+.35f*(1f-near),6.6f)
            val out=(1f-climb)*(1.7f+1.9f*near)+dive*(1.2f+2f*near)
            val way=Offset(p.x-.5f,p.y-.37f)
            val o=Offset(size.width*(.5f+way.x*(1f+out)),size.height*(.37f+way.y*(1f+out)))+Offset(0f,sin(x*.7f+i)*3f*density)
            val r=size.width*p.r*(1f+.5f*out)
            if(o.x<-r*2.6f || o.x>size.width+r*2.6f)continue
            val to=(c-o)/(c-o).getDistance().coerceAtLeast(1f)
            world(o,r,p.kind,p.tone,to,p.rings,x/30f,i*7+3,1f,x+i*3f,vessels[i])
        }
        // While the core fills the picture, the words keep a dark ground.
        if(dive>0f)drawRect(Brush.verticalGradient(0f to Color.Transparent,1f to Color(0xff070a13).copy(.86f*min(1f,dive*2.5f)),startY=size.height*.60f,endY=size.height*.78f),Offset(0f,size.height*.60f))
        bokeh(x,smooth(since,.8f,2.5f)*(1f-dive),1f)
        meteor(x+1.2f,smooth(since,2f,3f)*(1f-dive))
        flash(heart,1.25f*exp(-3.6f*since))
    }
    private class Passer(val x:Float,val y:Float,val r:Float,val kind:Stop,val tone:Color,val rings:Boolean)
    private val passing=listOf(
        Passer(.80f,.135f,.040f,Stop.ICE,Subject.ARBEITSPLATZ.color,false),Passer(.20f,.235f,.026f,Stop.DWARF,Subject.MARKETING.color,false),
        Passer(.90f,.485f,.062f,Stop.SMALL,Subject.BWL.color,false),Passer(.30f,.580f,.034f,Stop.SMALL,Subject.PROZESSE.color,false),
        Passer(.06f,.105f,.130f,Stop.BIG,Subject.PROJEKTE.color,true),Passer(.03f,.600f,.17f,Stop.DWARF,Subject.BESCHAFFUNG.color,false))

    // ---- 2 and 3: the heart, and how it stopped ----
    /** [x] runs through both pictures; [end] is the time in the second one, 0 before it. */
    private fun DrawScope.heart(x:Float,end:Float) {
        val c=Offset(size.width*.5f,size.height*.355f)
        val first=Scene.HEART.seconds
        val slow=min(end,WAVE)
        // Everything turns on this clock: the works, and with it the worlds. In the second picture it runs down.
        val clock=min(x,first)+slow-slow*slow/(2*WAVE)
        val arrive=smooth(x,0f,1.9f)
        val back=1f-.16f*smooth(end,WAVE,WAVE+6f)
        // Never quite still: it leans in while the works runs, and is drawn in when it dies.
        val near=(1f+.55f*(1f-arrive)+.010f*min(x,first)-.10f*smooth(end,2.6f,WAVE)*(1f-smooth(end,WAVE,WAVE+.25f)))*back
        val wave=if(end<=WAVE)0f else (end-WAVE)*size.width*.46f
        fun alive(p:Offset)=if(end<=0f)1f else 1f-smooth(wave-(p-c).getDistance(),0f,size.width*.16f)
        val flat=.46f
        val lean=-9f
        val la=Math.toRadians(lean.toDouble()).toFloat()
        fun seat(p:Place):Pair<Offset,Float> {
            val a=p.a+clock*.055f/p.orbit.pow(1.5f)
            val px=cos(a)*p.orbit*size.width*near;val py=sin(a)*p.orbit*size.width*near*flat
            return c+Offset(px*cos(la)-py*sin(la),px*sin(la)+py*cos(la)) to sin(a)
        }
        sky(x,1f-smooth(end,WAVE,WAVE+2.2f))
        swirl(c,size.width*1.55f*near,x+10f,.60f,-9f,.42f,if(end<=WAVE)0f else .04f+wave/(size.width*1.2f))
        // Two knocks per beat. In the end they come late, then not at all.
        fun beat(at:Float,power:Float)=(x-at).let { if(it<0f)0f else power*exp(-7f*it)*min(1f,it*22f) }
        val pulse=if(end<=0f){ val b=(x/BEAT).toInt()*BEAT;beat(b,1.5f)+beat(b+.26f,.9f) }
            else beat(first,1.4f)+beat(first+.26f,.8f)+beat(first+1.55f,1f)+beat(first+3.25f,.7f)
        val level=1f-smooth(end,2.2f,WAVE)
        val r=size.width*.195f*near*(1f+.05f*pulse)*(1f-.10f*smooth(end,2.9f,WAVE)*(1f-smooth(end,WAVE,WAVE+.2f)))
        // The last light falls back into the sun.
        if(end>2.5f && end<WAVE)streaks(c,(end-2.5f)*.9f,.8f*smooth(end,2.6f,3.5f),1f-smooth(end,3f,WAVE),90,true,.8f)
        if(level>0f)radiance(c,r,rainbow,x,.55f*pulse.coerceAtMost(1f)*level,0f,level)
        // Every beat runs out over the orbits as a ring of light.
        if(level>.05f)for(k in 0..2) {
            val b=((min(x,first+1.6f)/BEAT).toInt()-k)*BEAT
            val q=(x-b)/(2.4f*BEAT)
            if(b<0f || q<=0f || q>=1f)continue
            withTransform({ rotate(lean,c);scale(1f,flat,c) }) {
                drawCircle(Brush.sweepGradient(rainbow+rainbow[0],c),r+size.width*.78f*q,c,alpha=.34f*(1f-q)*(1f-q)*level,style=Stroke(size.width*.030f*(1f-q)+1f))
            }
        }
        withTransform({ rotate(lean,c);scale(1f,flat,c) }) {
            for((i,p) in places.withIndex()) {
                // The orbits are drawn round the sun one after the other.
                val drawn=smooth(x,.5f+.16f*i,1.9f+.16f*i)
                val d=p.orbit*size.width*near
                drawArc(lerp(Ash,p.tone,if(end<=0f)1f else 1f-smooth(wave,0f,p.orbit*size.width)).copy(.38f),-60f+50f*i,360f*drawn,false,c-Offset(d,d),Size(2*d,2*d),style=Stroke(1.3f*density))
            }
        }
        fun orb(i:Int,p:Place,o:Offset,depth:Float) {
            val to=(c-o)/(c-o).getDistance().coerceAtLeast(1f)
            val rr=size.width*p.r*near*(1f+.16f*depth)
            val on=alive(o)
            if(on>.02f)drawCircle(Brush.radialGradient(.45f to p.tone.copy(.34f*on),1f to p.tone.copy(0f),center=o,radius=rr*1.9f),rr*1.9f,o)
            world(o,rr,p.kind,p.tone,to,p.rings,x/30f,i*7+3,on,x+i*3f,vessels[i])
        }
        val seats=places.map { seat(it) }
        for((i,s) in seats.withIndex())if(s.second<0f)orb(i,places[i],s.first,s.second)
        // The works runs out like a wheel nobody pushes any more, and at last the eyes fall shut.
        sunny(c,r,HEART_ID,0f,level,x,1.5f*clock,vessels[6],flash=.25f*pulse*level,open=1f-smooth(end,.4f,WAVE-.3f),cog=.62f,beat=pulse,shine=level)
        for((i,s) in seats.withIndex())if(s.second>=0f)orb(i,places[i],s.first,s.second)
        // Every world sends its questions, and gets each one back as a drop of colour.
        val asked=(if(end<=0f)1f else 1f-smooth(end,.1f,1.4f))*smooth(x,.9f,1.8f)
        if(asked>0f)for(i in 0 until 9) {
            val run=x/3.6f+i*.389f
            val k=run-run.toInt()
            val o=seats[i%seats.size].first
            val line=c-o
            val bow=Offset(-line.y,line.x)*(if(i%2==0).34f else -.34f)
            fun way(q:Float):Offset { val m=o+line*.5f+bow;val z=1-q;return o*(z*z)+m*(2*z*q)+c*(q*q) }
            val rim=1f-(r*.95f)/line.getDistance().coerceAtLeast(r)
            if(k<.52f) {
                val q=k/.52f
                mark(way(q*q*rim),size.width*(.050f-.016f*q),'?',Color.White.copy(asked*min(1f,q*5f)*(1f-smooth(q,.90f,1f))),sin(x*2f+i)*12f)
            } else {
                val q=(k-.52f)/.48f
                val hue=places[i%places.size].tone
                fun home(z:Float)=way(rim*(1f-z)).let { val straight=o+line*(rim*(1f-z));straight*2f-it }
                for(j in 9 downTo 1) {
                    val z=q-j*.026f
                    if(z>0f)drawCircle(lerp(hue,rainbow[(i+j)%rainbow.size],.35f).copy(asked*(1f-j/10f)*.85f*(1f-smooth(q,.94f,1f))),size.width*(.016f-.0014f*j),home(z))
                }
                val p=home(q)
                val on=asked*(1f-smooth(q,.95f,1f))
                drawCircle(Brush.radialGradient(listOf(lerp(hue,Color.White,.6f).copy(.8f*on),hue.copy(0f)),p,size.width*.045f),size.width*.045f,p)
                drawCircle(Color.White.copy(on),size.width*.008f,p)
                // It dips in, and the world shines for a moment.
                if(q>.90f)drawCircle(hue.copy(.45f*asked*sin(PI.toFloat()*(q-.90f)/.10f)),size.width*places[i%places.size].r*1.5f,o,style=Stroke(size.width*.008f))
            }
        }
        // Answers rain down on their own, pale and countless, and nothing comes of them.
        if(end>.3f)for(i in 0 until 58) {
            val born=.3f+i*.062f
            val q=(end-born)/(2.1f+.5f*(i%3))
            if(q<=0f || q>=1f)continue
            val deep=i%3
            val px=size.width*((i*.618f)%1f)
            mark(Offset(px,size.height*(-.05f+.70f*q)),size.width*(.022f+.019f*deep),'!',Color(0xffc9ccd6).copy((.34f+.18f*deep)*min(1f,(1f-q)*3f)),((i%5)-2)*7f)
        }
        // The grey runs outwards from the silent heart.
        if(wave>0f) {
            val k=1f-smooth(end,WAVE,WAVE+3f)
            front(c,wave,1.3f*k,0f)
            front(c,wave*.72f,.7f*k,0f,flat,lean)
            // Glowing scraps are thrown out, cool down and drift away as ash.
            for(i in 0 until 64) {
                val since=end-WAVE
                val a=TAU*loose(i,3f)
                val far=size.width*(.20f+(.20f+1.0f*loose(i))*(1f-exp(-.9f*since)))
                val p=c+Offset(cos(a)*far,sin(a)*far*.8f+size.width*.012f*since*since*(1f+i%3))
                val cool=smooth(since,.1f+.03f*(i%9),1.3f+.08f*(i%9))
                val on=(1f-smooth(since,2.5f,6f))*(1f-smooth(p.y/size.height,.60f,.72f))
                drawCircle(lerp(lerp(Color.White,Color(0xffffa04a),min(1f,since*2.5f)),Color(0xff8d909c),cool).copy(.85f*on),(1f+2.4f*loose(i,2f))*density*(1.25f-.35f*cool),p)
            }
        }
        // A thin flare lies across the lens and breathes with the heart.
        if(level>.02f) {
            val l=size.width*(.62f+.30f*pulse)
            drawLine(Brush.horizontalGradient(0f to Color.Transparent,.5f to Color(0xfffff0cf).copy(min(1f,(.20f+.42f*pulse)*level)),1f to Color.Transparent,startX=c.x-l,endX=c.x+l),c-Offset(l,0f),c+Offset(l,0f),(1.2f+2.2f*pulse)*density,blendMode=BlendMode.Screen)
        }
        bokeh(x+3f,1f-smooth(end,WAVE,WAVE+1f),1f)
        if(end>WAVE) {
            // What remains is dark at the edges.
            val k=smooth(end,WAVE,WAVE+3f)
            drawRect(Brush.radialGradient(.35f to Color.Transparent,1f to Color(0xff04060c).copy(.72f*k),center=c,radius=size.height*.52f))
        }
        flash(c,1.05f*knock(end-WAVE,1f,4.2f),Color(0xffeef0f6))
        // Out of the core of the galaxy straight into this sun.
        if(arrive<1f) {
            val k=(1f-arrive)*(1f-arrive)
            drawCircle(Brush.radialGradient(0f to Color(0xfffff3d6).copy(.95f*k),.4f to Color(0xffffc97a).copy(.55f*k),1f to Color.Transparent,center=c,radius=size.width*1.1f),size.width*1.1f,c)
        }
    }

    /** A question or exclamation mark, drawn as strokes so that it can bend, glow and shrink. */
    private fun DrawScope.mark(o:Offset,s:Float,kind:Char,c:Color,turn:Float=0f) {
        if(c.alpha<=.01f)return
        val w=s*.24f
        rotate(turn,o) {
            val path=Path().apply {
                if(kind=='?') { moveTo(o.x-s*.42f,o.y-s*.52f);cubicTo(o.x-s*.40f,o.y-s*1.12f,o.x+s*.52f,o.y-s*1.1f,o.x+s*.45f,o.y-s*.46f);cubicTo(o.x+s*.42f,o.y-s*.08f,o.x,o.y-s*.12f,o.x,o.y+s*.34f) }
                else { moveTo(o.x,o.y-s*.9f);lineTo(o.x,o.y+s*.3f) }
            }
            drawPath(path,c.copy(c.alpha*.22f),style=Stroke(w*2.4f,cap=StrokeCap.Round))
            drawPath(path,c,style=Stroke(w,cap=StrokeCap.Round))
            drawCircle(c,w*.62f,o+Offset(0f,s*.82f))
        }
    }

    /** One of the crew at its feet [at], grey above the height [woken] (0 to 1) has reached. */
    private fun DrawScope.figure(p:Pilot,at:Offset,height:Float,woken:Float,t:Float,mood:Mood,pose:Pose,lift:Float=0f,squash:Float=0f,lean:Float=0f) {
        val k=height/100f
        val draw:DrawScope.()->Unit={
            withTransform({
                translate(at.x,at.y-lift)
                rotate(lean,Offset.Zero)
                scale(k*(1f+.12f*squash),k*(1f-.16f*squash),Offset.Zero)
                translate(-50f,-94f)
            }) { pilotFigure(p,mood,(t/4.9f)%1f,pose) }
        }
        val box=Rect(at.x-height,at.y-lift-height*1.4f,at.x+height,at.y-lift+height*.3f)
        if(woken<1f)colourless(box,draw=draw)
        if(woken>=1f)draw() else if(woken>0f) {
            val line=box.top+box.height*woken
            cut.body.rewind()
            cut.body.moveTo(box.left,box.top)
            cut.body.lineTo(box.right,box.top)
            for(i in 0..12) { val q=1f-i/12f;cut.body.lineTo(box.left+box.width*q,line+height*.035f*sin(q*11f+t*9f)) }
            cut.body.close()
            clipPath(cut.body) { draw() }
        }
    }

    // ---- 4: one question is left ----
    private fun DrawScope.question(x:Float) {
        // The camera comes closer from far away, holds its breath with the drop and is thrown back a little.
        val zoom=.62f+.38f*smooth(x,0f,3.4f)+.07f*smooth(x,3.8f,HIT)-.07f*smooth(x,HIT,HIT+.5f)+.03f*smooth(x,HIT+1f,HIT+4f)
        sky(x,smooth(x,HIT,HIT+2.5f)*.55f)
        val lit=((x-HIT)/6f).coerceIn(0f,1f)
        swirl(Offset(size.width*.5f,size.height*.175f),size.width*(.80f+.12f*zoom),x+6f,.40f,-14f,.85f,2f,
            // For a moment the galaxy remembers what it looked like.
            if(x<HIT)0f else 1.25f*smooth(x,HIT+.15f,HIT+1.2f)*(1f-smooth(x,HIT+1.9f,HIT+4.2f)))
        // Ash falls out of the grey sky. From the moment the drop hits, it rises again as sparks.
        for(i in 0 until 34) {
            val h=.7f+.6f*((i*.377f)%1f)
            val u=(i*.618f)%1f+.03f*sin(x*.6f+i*1.7f)
            val up=max(0f,x-HIT-.012f*i)
            val v=((i*.273f)%1f+min(x,HIT)*.030f*h-up*.055f*h).mod(1f)*.74f
            val c=lerp(Color(0xff9a9eac),rainbow[i%rainbow.size],smooth(up,0f,.8f))
            drawCircle(c.copy((.30f+.40f*lit)*(1f-smooth(v,.60f,.74f))*smooth(v,0f,.06f)),(.8f+h*.9f)*density,Offset(size.width*u,size.height*v))
        }
        withTransform({ scale(zoom,zoom,Offset(size.width*.5f,size.height*.565f)) }) { alone(x) }
        bokeh(x+9f,.5f+.5f*lit,smooth(x,HIT,HIT+1f),.02f*lit)
        flash(Offset(size.width*.5f,size.height*.44f),1.1f*knock(x-HIT,1f,3.8f))
    }
    private fun DrawScope.alone(x:Float) {
        val o=Offset(size.width*.5f,size.height*.565f)
        val r=min(size.width*.27f,size.height*.124f)
        val hit=smooth(x,HIT,HIT+1.1f)
        val flash=if(x<HIT)0f else exp(-1.5f*(x-HIT))
        val glow=((x-HIT)/2.4f).coerceIn(0f,.999f)
        radiance(o-Offset(0f,r*.4f),r,rainbow,x,flash,if(x<HIT)0f else glow,.35f*hit)
        world(o,r,Stop.SMALL,rainbow[0],light,false,0f,3,.62f*smooth(x,HIT+.3f,HIT+3.2f),x,vessels[0],colors=rainbow)
        val feet=o-Offset(0f,r*.985f)
        // Let the face fill a little more of the frame as the question emerges.
        val close=smooth(x,.55f,1.7f)*(1f-smooth(x,HIT+.5f,HIT+1.6f))
        val height=min(size.width*(.30f+.043f*close),size.height*.18f)
        val since=x-HIT
        val happy=since>.35f
        // Alone and looking up; the drop lifts the figure off the ground.
        val jump=if(!happy)0f else abs(sin((x-HIT-.35f)*4.6f))*exp(-.55f*(x-HIT-.35f))
        val pose=Pose().apply {
            lookY=-.4f-.58f*close+.92f*smooth(x,HIT-.22f,HIT+.25f)
            lookX=.15f*sin(x*.9f)+.57f*smooth(since,1.9f,3.8f)
            if(since>=0f)greeting(teller,since) else {
                armR=155f-41f*smooth(x,1.4f,1.9f)*(1f-smooth(x,HIT-.44f,HIT))
            }
            gasp=x in 1.5f..2.2f || since in 0.15f..0.35f
        }
        val mood=when {
            x<1.5f->Mood.SAD
            !happy->Mood.FOCUS
            since<1.4f->Mood.CHEER
            since<1.85f->Mood.DELIGHT
            else->Mood.CALM
        }
        val lift=jump*height*.42f
        val lean=close*(-6f+6f*smooth(x,4.6f,HIT))+3f*jump
        figure(teller,feet,height,smooth(since,0f,.75f),x,mood,pose,lift,lean=lean)
        motes(feet-Offset(0f,lift),height,since,tints.first())
        if(since>=0f) {
            // Colour runs out over the whole sky.
            front(feet,size.width*1.7f*(1f-exp(-1.2f*since)),1.7f*exp(-1.3f*since),1f)
            front(feet,size.width*1.2f*(1f-exp(-.9f*max(0f,since-.25f))),exp(-1.5f*max(0f,since-.25f))*(if(since>.25f)1f else 0f),1f,.30f)
            streaks(feet,since*.75f,.8f*exp(-1.1f*since),1f,70)
        }
        // The drop bursts into a crown of smaller ones that fall back on the world and colour it.
        if(since in 0f..1.5f)for(i in 0 until 26) {
            val a=PI.toFloat()*(.08f+.84f*(i+.5f)/26f)
            val v=size.width*(.62f+.30f*((i*7)%5)/4f)
            fun at(z:Float)=feet-Offset(cos(a)*v*.62f*z,sin(a)*v*z-size.width*.78f*z*z)
            for(j in 0..4) {
                val z=since-j*.022f
                if(z<=0f)continue
                val p=at(z)
                // Gone where it touches the ground.
                if((p-o).getDistance()<r && z>.2f)continue
                drawCircle(rainbow[i%rainbow.size].copy((1f-j/5f)*(1f-smooth(since,.9f,1.5f))),size.width*(.0125f-.002f*j)*(1f-.35f*since),p)
                if(j==0)drawCircle(Color.White.copy(.8f*(1f-smooth(since,.8f,1.4f))),size.width*.004f,p)
            }
        }
        // "?" rises, begins to glow and rounds into a drop.
        val head=feet-Offset(0f,height*1.02f)
        val rise=smooth(x,1.5f,2.9f)
        val turn=smooth(x,3f,4.3f)
        val fall=smooth(x,5.3f,HIT)
        if(x in 1.5f..HIT) {
            val at=head-Offset(0f,size.width*(.09f+.19f*rise))+Offset(0f,sin(x*2.2f)*size.width*.008f*(1f-fall))
            val p=at+Offset(0f,(head.y+height*.18f-at.y)*fall*fall)
            val s=size.width*.085f
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(.5f*turn),rainbow[1].copy(.28f*turn),Color.Transparent),p,s*3.4f),s*3.4f,p)
            // Everything that is left of the colours comes together in it.
            if(x>2.9f)for(i in 0 until 40) {
                val at=loose(i)
                val q=(x-2.9f)*(.42f+.2f*loose(i,2f))+at
                if(q<at+.02f || x>5.6f && q.mod(1f)<.3f)continue
                val m=q.mod(1f)
                val a=TAU*loose(i,3f)+2.2f*m*m
                val d=size.width*.62f*(1f-m)*(1f-m)+s*.3f
                val on=min(1f,m*3f)*(1f-smooth(x,5.4f,HIT))*smooth(x,2.9f,3.8f)
                drawCircle(rainbow[i%rainbow.size].copy(on),size.width*(.0045f+.005f*m),p+Offset(cos(a),sin(a))*d)
            }
            val halo=s*(1.1f+1.5f*smooth(x,4.2f,5.3f)+.12f*sin(x*9f))
            if(turn>.5f)drawCircle(Brush.sweepGradient(rainbow+rainbow[0],p),halo,p,alpha=.5f*(1f-fall)*smooth(turn,.5f,1f),style=Stroke(s*.05f))
            if(turn>0f && turn<1f)for(i in 0 until 10) {
                val a=i*TAU/10+x*2f
                drawCircle(rainbow[i%rainbow.size].copy(1f-turn),s*.10f,p+Offset(cos(a),sin(a))*s*(2.4f*(1f-turn)+.3f))
            }
            if(turn<1f)mark(p,s*(1f-.35f*turn),'?',lerp(Color(0xffd9dbe4),Color.White,turn).copy(rise*(1f-smooth(turn,.55f,1f))),sin(x*2f)*5f)
            if(turn>.35f)tear(p,s*.62f*smooth(turn,.35f,1f)*(1f-.25f*fall),x)
        }
    }
    /** The last drop: a glass bead with all colours turning in it. */
    private fun DrawScope.tear(p:Offset,s:Float,x:Float) {
        rotate(x*50f,p) { drawCircle(Brush.sweepGradient(rainbow+rainbow[0],p),s,p) }
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.65f),Color.Transparent),p-Offset(s*.25f,s*.3f),s*.9f),s,p)
        drawCircle(Color.White.copy(.95f),s*.2f,p-Offset(s*.35f,s*.4f))
        drawCircle(Color.White.copy(.5f),s,p,style=Stroke(s*.07f))
    }

    // ---- 5: from one to the next ----
    /** The last two flecks of a drop travel past the ears, clear of the eyes. */
    private fun DrawScope.motes(at:Offset,h:Float,since:Float,tone:Color) {
        if(since<=.12f || since>=1.12f)return
        val phase=since-.12f
        for(i in 0..1) {
            val side=if(i==0)-1f else 1f
            val p=at+Offset(side*h*(.42f+.18f*phase),-h*(.67f+.48f*phase+.13f*i))
            val r=h*.067f*sin(phase*PI.toFloat())
            star(p,r,tone)
            star(p,r*.51f,Color.White)
        }
    }

    /** Where colour gathers on the world of the crew: [of] whom, how far [aside] of the feet and how far [up] the ball. */
    private class Lake(val of:Int,val aside:Float,val up:Float,val size:Float)
    private val lakes=List(28) { i->Lake((i*3)%7,.17f*sin(i*2.4f),1f-.11f*(i/7)-.03f*sin(i*1.7f),.215f-.020f*(i/7)+.045f*sin(i*3.3f)) }

    private fun DrawScope.crew(x:Float) {
        val push=1f+.05f*smooth(x,0f,hopAt(6))+.05f*smooth(x,hopAt(6),9f)
        val low=Offset(size.width*.5f,size.height*.60f)
        val since=x-LEAP
        withTransform({ scale(push,push,low) }) { gathering(x) }
        bokeh(x+20f,smooth(x,hopAt(0),hopAt(6)),1f,.03f)
        flash(Offset(size.width*.5f,size.height*.36f),.62f*knock(since,1f,3f))
    }
    private fun DrawScope.gathering(x:Float) {
        val lit=smooth(x,hopAt(0),hopAt(6)+.8f)
        sky(x,.4f+.4f*lit)
        // The grey galaxy hangs above them. That is where they have to go.
        swirl(Offset(size.width*.5f,size.height*.175f),size.width*.88f,x+14f,.40f,-14f,.90f,2f,.34f*smooth(x,LEAP+.25f,LEAP+1.3f))
        val big=size.width*.64f
        val ground=size.height*.445f
        val o=Offset(size.width*.5f,ground+big)
        val seats=Pilot.entries.indices.map { i->
            val a=(i-3)*.206f
            val p=o+Offset(sin(a),-cos(a))*big
            p to a
        }
        // Together they leap, and their light reaches up to the galaxy.
        val beam=smooth(x,LEAP,LEAP+.35f)*(1f-.45f*smooth(x,LEAP+.5f,LEAP+1.8f))
        if(beam>0f)for((i,s) in seats.withIndex()) {
            val goal=Offset(size.width*(.5f+(i-3)*.055f),size.height*.175f)
            val tip=s.first+(goal-s.first)*smooth(x,LEAP,LEAP+.55f)
            val away=(goal-s.first).let { Offset(-it.y,it.x)/it.getDistance() }
            // Three widths over each other have no hard edge.
            for(k in 1..3) {
                val w=size.width*.024f*k;val n=size.width*.006f*k
                ring.rewind()
                ring.moveTo(s.first.x-away.x*w,s.first.y-away.y*w);ring.lineTo(tip.x-away.x*n,tip.y-away.y*n)
                ring.lineTo(tip.x+away.x*n,tip.y+away.y*n);ring.lineTo(s.first.x+away.x*w,s.first.y+away.y*w);ring.close()
                drawPath(ring,Brush.linearGradient(0f to strong[i].copy(.34f*beam),.55f to lerp(strong[i],Color.White,.35f).copy(.20f*beam),1f to Color.White.copy(0f),start=s.first,end=goal),blendMode=BlendMode.Screen)
            }
        }
        // The ground takes the colour of whoever was woken on it.
        for((i,s) in seats.withIndex()) {
            val k=smooth(x,hopAt(i),hopAt(i)+.7f)
            if(k>0f)drawCircle(Brush.radialGradient(listOf(tints[i].copy(.34f*k),Color.Transparent),s.first,size.width*.32f),size.width*.32f,s.first)
        }
        // One small round world is all they have. It is grey stone, and every landing leaves a lake of colour in it.
        drawCircle(Brush.radialGradient(.80f to Color(0xffaab0c0).copy(.16f+.22f*lit),1f to Color.Transparent,center=o,radius=big*1.16f),big*1.16f,o)
        world(o,big,Stop.SMALL,rainbow[4],Offset(-.30f,-.95f),false,x/60f,3,0f,x,vessels[7])
        vessels[7].disk.rewind();vessels[7].disk.addOval(Rect(o,big))
        val won=seats.indices.map { smooth(x,hopAt(it),hopAt(it)+1.1f) }
        if(won[0]>0f)clipPath(vessels[7].disk) {
            // Every landing leaves a lake of colour that seeps into the ground and runs into its neighbours.
            val box=Rect(o,big)
            // Overlay keeps craters and mountains, a thin second layer lets the colour shine.
            for((mode,on) in listOf(BlendMode.Overlay to 1f,BlendMode.SrcOver to .40f)) {
                drawIntoCanvas { it.saveLayer(box,Paint().apply { blendMode=mode;alpha=on }) }
                for(n in lakes) {
                    val k=won[n.of]
                    if(k<=0f)continue
                    val a=seats[n.of].second+n.aside
                    val p=o+Offset(sin(a),-cos(a))*(big*n.up)
                    val rr=size.width*n.size*k
                    val c=strong[n.of]
                    drawCircle(Brush.radialGradient(0f to c,.42f to c.copy(.88f),1f to c.copy(0f),center=p,radius=rr),rr,p)
                }
                drawIntoCanvas { it.restore() }
            }
        }
        // Below it sinks into the night, where the words stand.
        drawRect(Brush.verticalGradient(0f to Color.Transparent,1f to Color(0xff070a13),startY=ground+size.width*.30f,endY=size.height*.74f),Offset(0f,ground+size.width*.30f))
        drawArc(Brush.horizontalGradient(tints.map { lerp(it,Color.White,.45f) },o.x-big*.8f,o.x+big*.8f),200f,140f,false,o-Offset(big,big),Size(2*big,2*big),alpha=.30f+.60f*lit,style=Stroke(1.8f*density,cap=StrokeCap.Round))
        val height=size.width*.152f
        val now=(0..6).lastOrNull { x>=hopAt(it) } ?: -1
        for((i,s) in seats.withIndex()) {
            val since=x-hopAt(i)
            val awake=since>0f
            val hop=if(since<.08f)0f else abs(sin((since-.08f)*4.4f))*exp(-.9f*(since-.08f))+(if(x>LEAP)1.5f*sin(PI.toFloat()*((x-LEAP)/1.05f).coerceIn(0f,1f)) else 0f)
            val flash=if(awake)exp(-3f*since) else 0f
            if(flash>.02f)radiance(s.first-Offset(0f,height*.5f),height*.62f,rainbow,x,flash,((since)/1.1f).coerceIn(0f,.999f),.2f*flash)
            val pose=Pose().apply {
                // Everybody follows the drop with their eyes.
                lookX=-.9f+1.65f*smooth(since,-.32f,.46f)-.75f*smooth(x,hopAt(6),hopAt(6)+.85f)
                lookY=-.3f-.56f*(1f-smooth(abs(since),0f,.65f))
                if(awake)greeting(crew[i],since)
            }
            val mood=when {
                !awake->if(i==0)Mood.CALM else Mood.SAD
                since<.95f->Mood.CHEER
                since<1.4f->Mood.DELIGHT
                i%2==1->Mood.HAPPY
                else->Mood.CALM
            }
            val lift=hop*height*.5f
            figure(crew[i],s.first,height,if(i==0)1f else smooth(since,0f,.45f),x+i,mood,pose,
                lift,if(since in 0f..(.12f))1f-since/.12f else 0f,Math.toDegrees(s.second.toDouble()).toFloat())
            motes(s.first-Offset(0f,lift),height,since,tints[i])
            // Splashes of the drop that woke them.
            if(since in 0f..(.9f))for(j in 0 until 9) {
                val a=PI.toFloat()*(.12f+.76f*(j+.5f)/9f)
                val v=height*(2.6f+.5f*(j%3))
                val p=s.first-Offset(cos(a)*v*.6f*since,sin(a)*v*since-height*4.2f*since*since)
                drawCircle(rainbow[(i+j)%rainbow.size].copy(1f-smooth(since,.45f,.9f)),size.width*.0085f*(1f-.4f*since),p)
            }
        }
        // The drop hops on in high arcs.
        if(now<6) {
            val from=if(now<0)seats[0].first-Offset(size.width*.14f,size.width*.2f) else seats[now].first
            val to=seats[now+1].first
            val start=if(now<0)hopAt(0)-.8f else hopAt(now)
            val q=((x-start)/(hopAt(now+1)-start)).coerceIn(0f,1f)
            fun at(k:Float)=Offset(from.x+(to.x-from.x)*k,from.y+(to.y-from.y)*k-height*1.05f-size.width*.24f*4f*k*(1f-k))
            for(j in 9 downTo 1) {
                val k=q-j*.03f
                if(k>0f)drawCircle(rainbow[j%rainbow.size].copy(.75f*(1f-j/10f)),size.width*(.026f-.002f*j),at(k))
            }
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(.6f),Color.Transparent),at(q),size.width*.10f),size.width*.10f,at(q))
            tear(at(q),size.width*.034f,x)
        }
    }

    // ---- 6: off they go ----
    private fun DrawScope.launch(x:Float) {
        val c=Offset(size.width*.5f,size.height*.27f)
        val titled=x-TITLE
        // Each rocket that arrives brings a little light with it. The rest stays grey, that is what the flight is for.
        val dawn=.30f*smooth(x,landAt(0),TITLE)+.34f*smooth(x,TITLE,TITLE+2.8f)
        sky(x,.35f+.4f*smooth(x,LIFT,TITLE))
        // The camera rushes after them, the galaxy comes closer.
        val rush=smooth(x,LIFT,TITLE)
        swirl(c,size.width*(.74f+.20f*rush+.02f*smooth(x,TITLE,20f)),x+20f,.40f+.06f*rush,-16f,.95f,2f,dawn)
        meteor(x+.4f,smooth(titled,2f,4f))
        // Stars turn into lines while they gain speed.
        val speed=smooth(x,LIFT,LIFT+.8f)*(1f-smooth(x,LIFT+2f,LIFT+3.6f))
        if(speed>.01f)for(i in 0 until 62) {
            val u=(i*.618034f)%1f
            val v=((i*.377f)%1f+(x-LIFT)*(.9f+.8f*((i*.271f)%1f))).mod(1.2f)-.1f
            val l=size.height*(.05f+.10f*((i*.459f)%1f))*speed
            val p=Offset(size.width*(.5f+(u-.5f)*(1f+.5f*v)),size.height*v)
            val lean=Offset((u-.5f)*.5f*l,l)
            drawLine(lerp(Color.White,rainbow[i%rainbow.size],.45f).copy(.42f*speed),p,p+lean,(.7f+(i%3)*.5f)*density,StrokeCap.Round)
        }
        val ends=crew.indices.map { i->
            val a=.35f+i*TAU/7
            val d=size.width*(if(i%2==0).40f else .275f)
            c+Offset(cos(a)*d,sin(a)*d*.52f)
        }
        val near=smooth(x,LIFT+.6f,LIFT+2.6f)
        for(d in listOf(.275f,.40f)) {
            drawOval(Color.White.copy(.13f*near),c-Offset(size.width*d,size.width*d*.52f),Size(size.width*2*d,size.width*2*d*.52f),style=Stroke(1.1f*density))
        }
        fun orb(i:Int) {
            // A grey world waits, and where one lands it takes its first colour.
            val end=ends[i]
            val since=x-landAt(i)
            val up=smooth(since,0f,.6f)
            val to=(c-end)/(c-end).getDistance().coerceAtLeast(1f)
            val ball=size.width*(.030f+.008f*(i%3))*smooth(x,LIFT+.6f+.1f*i,LIFT+1.7f+.1f*i)*(1f+.35f*knock(since,1f,2.6f))
            if(ball<1f)return
            if(up>0f) {
                radiance(end,ball,rainbow,x+i,exp(-1.6f*since),(since/1.6f).coerceIn(0f,.999f),.3f)
                front(end,ball*(1f+5f*(1f-exp(-2f*since))),1.3f*exp(-2.4f*since),1f)
            }
            world(end,ball,listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF)[i%4],tints[i],to,i%3==1,x/20f,i*5+2,.46f*smooth(since,.1f,1.4f),x,vessels[i])
        }
        for(i in crew.indices)if(ends[i].y<c.y)orb(i)
        // In the middle sleeps the first sun they will wake. When they come near, its works gives a first small turn.
        val wake=.45f*smooth(x,landAt(0),TITLE)+.40f*smooth(x,TITLE,TITLE+1.6f)
        if(titled>0f) {
            streaks(c,titled*.55f,.75f*exp(-.9f*titled),1f,96)
            front(c,size.width*1.6f*(1f-exp(-.9f*titled)),1.6f*exp(-1.2f*titled),1f,.52f,-8f)
        }
        sunny(c,size.width*.118f*(1f+.16f*knock(titled,1f,2.2f)),HEART_ID,wake,0f,x,.4f+1.1f*smooth(x,landAt(0),TITLE+4f)+.05f*max(0f,titled),vessels[7],cog=.72f,flash=knock(titled,.8f,2f),open=.30f*wake+.25f*knock(titled,1f,.9f))
        for(i in crew.indices)if(ends[i].y>=c.y)orb(i)
        ignition(x)
        for((i,p) in crew.withIndex()) {
            val start=startAt(i)
            val q=((x-start)/FLIGHT).coerceIn(0f,1f)
            val end=ends[i]
            val k=q*q*(1.9f-.9f*q)
            val side=(i-3)/3f
            val a=pad(i)
            val b=Offset(size.width*(.5f+side*.66f),size.height*.36f)
            fun at(m:Float)=a*((1-m)*(1-m))+b*(2*(1-m)*m)+end*(m*m)
            val n=44
            val fade=1f-smooth(x,start+FLIGHT+.2f,start+FLIGHT+1.8f)
            if(q>0f && fade>0f)for(j in 0 until n) {
                val m0=k*j/n;val m1=k*(j+1)/n
                val close=j/n.toFloat()
                val plume=lerp(rainbow[(i+j/4)%rainbow.size],tints[i],smooth(close,.25f,.9f))
                drawLine(plume.copy(.18f*close*fade),at(m0),at(m1),size.width*.040f*(1f-.62f*m1))
                drawLine(lerp(plume,Color.White,.25f).copy(.9f*close*fade),at(m0),at(m1),size.width*.013f*(1f-.65f*m1))
            }
            if(q<1f) {
                val d=(b-a)*(2*(1-k))+(end-b)*(2*k)
                val burn=smooth(x,.10f+.16f*i,.5f+.16f*i)
                val o=at(k)+(if(q<=0f)Offset(sin(x*70f+i)*burn*1.2f*density,0f) else Offset.Zero)
                // The glow of the engines.
                val g=size.width*.10f*(1f-.7f*k)*burn
                if(g>1f) { val f=o+Offset(0f,size.width*.055f*(1f-k));drawCircle(Brush.radialGradient(listOf(Color(0xffffe2a0).copy(.75f),Color(0xffff9a3c).copy(.25f),Color.Transparent),f,g),g,f,blendMode=BlendMode.Screen) }
                val up=-PI.toFloat()/2
                val steer=kotlin.math.atan2(d.y,d.x)
                rocket(o,up+(steer-up)*smooth(k,0f,.12f),x,2.0f*(1f-.80f*k),burn,p)
            }
        }
        if(titled>0f) {
            // Light runs along behind the name.
            val y=size.height*.655f
            val l=size.width*.75f*smooth(titled,0f,.6f)
            val on=exp(-.9f*titled)
            val mid=Offset(size.width/2,y)
            if(l>1f)scale(1f,.22f,mid) { drawCircle(Brush.radialGradient(listOf(Color(0xffffe2a0).copy(.40f*on),Color.Transparent),mid,l),l,mid,blendMode=BlendMode.Screen) }
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(on),Color.Transparent),size.width/2-l,size.width/2+l),Offset(size.width/2-l,y),Offset(size.width/2+l,y),1.6f*density)
        }
        bokeh(x+30f,.4f+.6f*smooth(titled,0f,2f),.35f+.65f*smooth(titled,0f,2f))
        flash(c,.85f*knock(titled,1f,3f))
        flash(Offset(size.width*.5f,size.height*.62f),.70f*knock(x-LIFT,1f,3.4f),Color(0xffffdca0))
    }
    /** Where rocket [i] stands before the start: side by side on the little world, the middle ones a bit higher. */
    private fun DrawScope.pad(i:Int):Offset { val s=(i-3)/3f;return Offset(size.width*(.5f+s*.41f),size.height*.60f+size.width*.10f*s*s) }
    /** The ground they leave, with smoke and fire on it. It falls away below them. */
    private fun DrawScope.ignition(x:Float) {
        val fall=smooth(x,LIFT,LIFT+2.2f)
        if(fall>=1f)return
        val drop=size.height*.55f*fall*fall
        val big=size.width*.92f
        val top=size.height*.60f+size.width*.055f+drop
        val o=Offset(size.width*.5f,top+big)
        val fire=smooth(x,.1f,1.3f)*(1f-smooth(x,LIFT+.8f,LIFT+2f))
        drawCircle(Brush.radialGradient(.86f to Color(0xffffb14a).copy(.36f*fire),1f to Color.Transparent,center=o,radius=big*1.18f),big*1.18f,o)
        world(o,big,Stop.SMALL,rainbow[4],Offset(-.30f,-.95f),false,.15f,3,0f,x,vessels[6])
        vessels[6].disk.rewind();vessels[6].disk.addOval(Rect(o,big))
        clipPath(vessels[6].disk) {
            for((i,c) in strong.withIndex()) {
                val p=pad(i)+Offset(0f,size.width*.08f+drop)
                drawCircle(Brush.radialGradient(listOf(c.copy(.80f),c.copy(.42f),Color.Transparent),p,size.width*.20f),size.width*.20f,p,blendMode=BlendMode.Overlay)
                drawCircle(Brush.radialGradient(listOf(lerp(c,Color(0xffffc97a),.6f*fire).copy(.34f+.4f*fire),Color.Transparent),p,size.width*.16f),size.width*.16f,p)
            }
            drawRect(Brush.verticalGradient(0f to Color.Transparent,1f to Color(0xff070a13),startY=top+size.width*.10f,endY=top+size.width*.36f),Offset(0f,top),Size(size.width,size.height))
        }
        // Clouds roll outwards from under every engine, lit from within.
        val puff=smooth(x,.15f,1.2f)*(1f-smooth(x,LIFT+.9f,LIFT+2.2f))
        if(puff>0f)for(i in 0 until 7)for(j in 0 until 7) {
            val age=((x-.15f*i*.6f)*.62f+j/7f).mod(1f)
            val dir=if(j%2==0)-1f else 1f
            val p=pad(i)+Offset(dir*size.width*(.02f+.11f*age),size.width*(.052f+.018f*sin(j*2f)-.030f*age)+drop)
            val rr=size.width*(.022f+.055f*age)
            val tone=lerp(lerp(Color(0xffffd98a),strong[i],.35f),Color(0xffb7bccb),smooth(age,0f,.55f))
            drawCircle(Brush.radialGradient(0f to tone.copy(.55f*puff*(1f-age)),.6f to tone.copy(.30f*puff*(1f-age)),1f to tone.copy(0f),center=p,radius=rr),rr,p)
        }
    }
}
