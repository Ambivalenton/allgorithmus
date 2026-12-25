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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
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

/** One picture: what is said, how long it plays, and the moment that stands still with reduced motion. */
internal enum class Scene(private val words:String,val seconds:Float,val still:Float) {
    GALAXY("Früher leuchtete die Galaxie in allen Farben.",6.5f,4f),
    HEART("In jeder Sonne arbeitete ein Allgorithmus. Aus jeder verstandenen Frage machte er Licht und Farbe.",9f,5.2f),
    GREY("Dann kamen die Antworten von allein. Niemand fragte mehr. Der Allgorithmus blieb stehen, und alles wurde grau.",9.5f,7f),
    ASK("Nur %s fragte noch: „Warum?“ Daraus wurde der letzte Tropfen Farbe.",9f,7.4f),
    CREW("Er weckte einen nach dem anderen. Sieben Helden, ein Versprechen:",8.5f,7.6f),
    LAUNCH("Wir bringen die Farben zurück, Planet für Planet. Und wir wecken den Allgorithmus in jeder Sonne.",Float.MAX_VALUE,7f);

    /** [teller] is the one who still asks. */
    fun text(teller:Pilot)=words.replace("%s",teller.title)
}

private const val TAU=(2*PI).toFloat()
private val light=Offset(-.62f,-.78f)
private val rainbow=spectrum
private fun smooth(x:Float,a:Float=0f,b:Float=1f):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*(3-2*k) }

/** When something in a scene happens that can be felt: seconds, strength, and whether it is a firm knock. */
private fun touches(s:Scene):List<Triple<Float,Float,Boolean>> =when(s) {
    Scene.HEART->(0..6).flatMap { listOf(Triple(it*BEAT+.05f,.5f,false),Triple(it*BEAT+.27f,.3f,false)) }
    // The works stutters and stops.
    Scene.GREY->listOf(Triple(.05f,.45f,false),Triple(.27f,.28f,false),Triple(1.6f,.32f,false),Triple(3.3f,.2f,false),Triple(WAVE,.9f,true))
    Scene.ASK->listOf(Triple(2.9f,.25f,false),Triple(HIT,1f,true))
    Scene.CREW->Pilot.entries.indices.map { Triple(hopAt(it),.4f+.08f*it,it==6) }
    Scene.LAUNCH->Pilot.entries.indices.map { Triple(.5f+it*.22f,.55f,false) }
    else->emptyList()
}
private const val BEAT=1.25f
private const val WAVE=4f
private const val HIT=4.9f
private fun hopAt(i:Int)=.9f+i*.72f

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
    // Where the previous picture stood when the next one came in, so it goes on moving while it fades.
    var left by remember { mutableFloatStateOf(0f) }
    fun next() { if(index<Scene.entries.lastIndex) { left=time.floatValue;time.floatValue=0f;index++ } }
    BackHandler { if(index>0) { left=time.floatValue;time.floatValue=0f;index-- } else done() }
    LaunchedEffect(scene,calm) {
        if(calm){ time.floatValue=scene.still;return@LaunchedEffect }
        time.floatValue=0f
        if(scene==Scene.LAUNCH)fx.cue(Cue.START)
        val cues=touches(scene)
        var felt=0
        val start=withInfiniteAnimationFrameNanos { it }
        while(true) {
            val now=withInfiniteAnimationFrameNanos { ((it-start)/1e9).toFloat() }
            time.floatValue=now
            while(felt<cues.size && now>=cues[felt].first) {
                val (_,strength,firm)=cues[felt++]
                fx.tick(strength,firm)
                if(scene==Scene.ASK && firm || scene==Scene.CREW && firm)fx.cue(Cue.SPARK,haptic=false)
            }
            if(now>scene.seconds)next()
        }
    }
    // The large pictures are painted in the background while the first words are still coming in.
    val stage=remember(teller) { Stagecraft(teller).also { it.warm() } }
    Box(Modifier.fillMaxSize().background(Color(0xff070a13)).testTag("prologue")
        .pointerInput(Unit) { detectTapGestures { fx.notch(.3f);next() } }
        .semantics { onClick("Weiter") { next();true } }) {
        val t=time.floatValue
        val fade=if(calm)1f else smooth(t,0f,.9f)
        if(fade<1f && index>0)Canvas(Modifier.fillMaxSize().graphicsLayer { alpha=1f-smooth(t,.2f,.9f);val k=1f+.10f*fade;scaleX=k;scaleY=k }) {
            with(stage) { play(Scene.entries[index-1],left+time.floatValue) }
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha=fade;val k=.94f+.06f*fade;scaleX=k;scaleY=k }) {
            with(stage) { play(scene,time.floatValue) }
        }
        // The large key takes room from the words. On a short screen they get smaller, so they stay clear of the picture.
        val tight=known && scene!=Scene.LAUNCH && LocalConfiguration.current.screenHeightDp<700
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max=560.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal=28.dp,vertical=26.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(if(tight)12.dp else 22.dp)) {
            if(scene==Scene.LAUNCH)BasicText(headline(if(calm)99f else t-2.5f),Modifier.graphicsLayer { translationY=(if(calm)0f else 1f-smooth(t,2.5f,3.9f))*18.dp.toPx() },
                TextStyle(fontFamily=Display,fontWeight=FontWeight.Black,fontSize=46.sp,letterSpacing=(-1).sp),
                maxLines=1,autoSize=TextAutoSize.StepBased(24.sp,46.sp,1.sp))
            Caption(scene.text(teller),if(calm)99f else t-(if(scene==Scene.LAUNCH)3f else 0f),Modifier.heightIn(min=if(tight)0.dp else 96.dp),if(tight)15.5f else 21f)
            if(scene==Scene.LAUNCH)Action("Los geht's",tint=Color(0xff5ef0c0),icon=23,modifier=Modifier.testTag("prologue-start")) { done() }
            else if(known)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                // The key keeps its size, the drops move closer together where it is narrow.
                Box(Modifier.weight(1f)) { Steps(index,(t/scene.seconds).coerceIn(0f,1f),15) }
                InstaSkip(skip)
            } else Steps(index,(t/scene.seconds).coerceIn(0f,1f))
        }
        if(scene!=Scene.LAUNCH && !known)Box(Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(8.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .clickable(role=Role.Button) { fx.notch();done() }.testTag("prologue-skip").padding(horizontal=16.dp,vertical=13.dp)) {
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
    NebulaKey(true,colors,Modifier.testTag("prologue-insta"),seed=seedOf("Insta-Skip"),
        semantics={ text=AnnotatedString("Insta-Skip");role=Role.Button },onClick={ fx.notch();skip() }) { ink->
        BasicText("Insta-Skip",style=TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.ExtraBold,fontSize=18.sp,letterSpacing=.1.sp,shadow=NebulaShadow),maxLines=1,softWrap=false)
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
        when(s) {
            Scene.GALAXY->galaxy(x)
            Scene.HEART->heart(x,0f)
            Scene.GREY->heart(x+Scene.HEART.seconds,x)
            Scene.ASK->question(x)
            Scene.CREW->crew(x)
            Scene.LAUNCH->launch(x)
        }
    }

    /** The sky behind everything: far stars and thin gas. [colour] says how much of it is left. */
    private fun DrawScope.sky(x:Float,colour:Float) {
        for((i,h) in haze.withIndex()) {
            val p=Offset(size.width*(h.first.x+.05f*sin(x*.11f+i)),size.height*h.first.y)
            val rr=size.width*(.85f+.08f*sin(x*.17f+i*2f))
            drawCircle(Brush.radialGradient(listOf(lerp(Color(0xff3a4152),h.second,colour).copy(.10f+.12f*colour),Color.Transparent),p,rr),rr,p)
        }
        for(s in far) {
            val on=.35f+.65f*(.5f+.5f*sin(x*1.3f+s.beat))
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
    private fun DrawScope.swirl(c:Offset,reach:Float,x:Float,tilt:Float,roll:Float=-18f,alpha:Float=1f,grey:Float=0f,fresh:Float=0f) {
        val turn=x*.045f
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
                    // Three steps make a soft front.
                    for(k in 0..2) {
                        if(grey<1.2f) {
                            ring.rewind();ring.addOval(Rect(c,reach*(grey+.06f*k)))
                            clipPath(ring,ClipOp.Difference) { lay(full,on*.38f) }
                        }
                        if(fresh>.06f*k) {
                            ring.rewind();ring.addOval(Rect(c,reach*(fresh-.06f*k)))
                            clipPath(ring) { lay(full,on*.38f) }
                        }
                    }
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

    // ---- 1: how it was ----
    private fun DrawScope.galaxy(x:Float) {
        sky(x,1f)
        // From its edge up over the disc, and in the end down into the core, where the next picture begins.
        val rise=smooth(x,0f,4.4f)
        val dive=smooth(x,5.35f,7f)
        val c=Offset(size.width*(.5f+.05f*(1f-rise)),size.height*(.37f-.01f*dive))
        val reach=size.width*(1.42f-.56f*rise+.012f*x)*(1f+3.2f*dive*dive)
        val tilt=.10f+.46f*rise+.30f*dive
        swirl(c,reach,x+4f,tilt,-30f+13f*rise)
        val core=size.width*(.24f+.05f*sin(x*1.1f))*(1f+3f*dive)
        drawCircle(Brush.radialGradient(0f to Color(0xfffff3d6).copy(.50f+.45f*dive),.35f to Color(0xffffc97a).copy(.16f+.30f*dive),1f to Color.Transparent,center=c,radius=core),core,c,blendMode=BlendMode.Screen)
        // Worlds drift past on both sides, the near ones faster.
        for((i,p) in passing.withIndex()) {
            val near=p.r/.17f
            val out=(1f-rise)*(.55f+.9f*near)+dive*(1.2f+2f*near)
            val way=Offset(p.x-.5f,p.y-.37f)
            val o=Offset(size.width*(.5f+way.x*(1f+out)),size.height*(.37f+way.y*(1f+out)))+Offset(0f,sin(x*.7f+i)*3f*density)
            val r=size.width*p.r*(1f+.5f*out)
            if(o.x<-r*2.6f || o.x>size.width+r*2.6f)continue
            val to=(c-o)/(c-o).getDistance().coerceAtLeast(1f)
            world(o,r,p.kind,p.tone,to,p.rings,x/30f,i*7+3,1f,x+i*3f,vessels[i])
        }
        // While the core fills the picture, the words keep a dark ground.
        if(dive>0f)drawRect(Brush.verticalGradient(0f to Color.Transparent,1f to Color(0xff070a13).copy(.86f*min(1f,dive*2.5f)),startY=size.height*.60f,endY=size.height*.78f),Offset(0f,size.height*.60f))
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
        val back=1f-.10f*smooth(end,0f,9f)
        val near=(1f+.55f*(1f-arrive))*back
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
        fun knock(at:Float,power:Float)=(x-at).let { if(it<0f)0f else power*exp(-7f*it)*min(1f,it*22f) }
        val pulse=if(end<=0f){ val b=(x/BEAT).toInt()*BEAT;knock(b,1.5f)+knock(b+.22f,.9f) }
            else knock(first,1.4f)+knock(first+.22f,.8f)+knock(first+1.55f,1f)+knock(first+3.25f,.6f)
        val level=1f-smooth(end,1.7f,WAVE)
        val r=size.width*.195f*near*(1f+.05f*pulse)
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
            for(p in places)drawCircle(lerp(Ash,p.tone,if(end<=0f)1f else 1f-smooth(wave,0f,p.orbit*size.width)).copy(.38f),p.orbit*size.width*near,c,style=Stroke(1.3f*density))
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
            drawCircle(Brush.radialGradient(.55f to Color.Transparent,.93f to Color(0xffaeb3c0).copy(.34f*k),1f to Color.Transparent,center=c,radius=max(1f,wave*1.04f)),max(1f,wave*1.04f),c)
            drawCircle(Color(0xffe4e6ee).copy(.70f*k),wave,c,style=Stroke(size.width*.006f))
        }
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
        sky(x,smooth(x,HIT,HIT+2.5f)*.55f)
        val lit=((x-HIT)/6f).coerceIn(0f,1f)
        swirl(Offset(size.width*.5f,size.height*.175f),size.width*.92f,x+6f,.40f,-14f,.85f,2f)
        // Ash falls out of the grey sky. From the moment the drop hits, it rises again as sparks.
        for(i in 0 until 34) {
            val h=.7f+.6f*((i*.377f)%1f)
            val u=(i*.618f)%1f+.03f*sin(x*.6f+i*1.7f)
            val up=max(0f,x-HIT-.012f*i)
            val v=((i*.273f)%1f+min(x,HIT)*.030f*h-up*.055f*h).mod(1f)*.74f
            val c=lerp(Color(0xff9a9eac),rainbow[i%rainbow.size],smooth(up,0f,.8f))
            drawCircle(c.copy((.30f+.40f*lit)*(1f-smooth(v,.60f,.74f))*smooth(v,0f,.06f)),(.8f+h*.9f)*density,Offset(size.width*u,size.height*v))
        }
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
                armR=155f-41f*smooth(x,1.2f,1.7f)*(1f-smooth(x,HIT-.44f,HIT))
            }
            gasp=x in 1.3f..2f || since in 0.15f..0.35f
        }
        val mood=when {
            x<1.3f->Mood.SAD
            !happy->Mood.FOCUS
            since<1.4f->Mood.CHEER
            since<1.85f->Mood.DELIGHT
            else->Mood.CALM
        }
        val lift=jump*height*.42f
        val lean=close*(-6f+6f*smooth(x,3.7f,HIT))+3f*jump
        figure(teller,feet,height,smooth(since,0f,.75f),x,mood,pose,lift,lean=lean)
        motes(feet-Offset(0f,lift),height,since,tints.first())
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
        val rise=smooth(x,1.3f,2.6f)
        val turn=smooth(x,2.7f,3.7f)
        val fall=smooth(x,4.25f,HIT)
        if(x in 1.3f..HIT) {
            val at=head-Offset(0f,size.width*(.09f+.19f*rise))+Offset(0f,sin(x*2.2f)*size.width*.008f*(1f-fall))
            val p=at+Offset(0f,(head.y+height*.18f-at.y)*fall*fall)
            val s=size.width*.085f
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(.5f*turn),rainbow[1].copy(.28f*turn),Color.Transparent),p,s*3.4f),s*3.4f,p)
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
        val lit=smooth(x,hopAt(0),hopAt(6)+.8f)
        sky(x,.4f+.4f*lit)
        // The grey galaxy hangs above them. That is where they have to go.
        swirl(Offset(size.width*.5f,size.height*.175f),size.width*.88f,x+14f,.40f,-14f,.90f,2f)
        val big=size.width*.64f
        val ground=size.height*.445f
        val o=Offset(size.width*.5f,ground+big)
        val seats=Pilot.entries.indices.map { i->
            val a=(i-3)*.206f
            val p=o+Offset(sin(a),-cos(a))*big
            p to a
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
            val hop=if(since<.08f)0f else abs(sin((since-.08f)*4.4f))*exp(-.9f*(since-.08f))+(if(x>hopAt(6)+1f)max(0f,sin((x-hopAt(6)-1f)*5.2f-i*.7f)).pow(2)*.55f else 0f)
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
        // Each rocket that arrives brings a little light with it. The rest stays grey, that is what the flight is for.
        val dawn=.46f*smooth(x,3.4f,7.5f)
        sky(x,.35f+.4f*smooth(x,3f,7f))
        swirl(c,size.width*(.98f-.10f*smooth(x,0f,6f)),x+20f,.46f,-16f,.95f,2f,dawn)
        val ends=crew.indices.map { i->
            val a=.35f+i*TAU/7
            val d=size.width*(if(i%2==0).40f else .275f)
            c+Offset(cos(a)*d,sin(a)*d*.52f)
        }
        for(d in listOf(.275f,.40f)) {
            drawOval(Color.White.copy(.13f*smooth(x,.3f,1.6f)),c-Offset(size.width*d,size.width*d*.52f),Size(size.width*2*d,size.width*2*d*.52f),style=Stroke(1.1f*density))
        }
        fun orb(i:Int) {
            // A grey world waits, and where one lands it takes its first colour.
            val end=ends[i]
            val since=x-.35f-i*.22f-3.6f
            val up=smooth(since,0f,.8f)
            val to=(c-end)/(c-end).getDistance().coerceAtLeast(1f)
            val ball=size.width*(.030f+.008f*(i%3))*smooth(x,.2f+.1f*i,1.2f+.1f*i)
            if(up>0f)radiance(end,ball,rainbow,x+i,exp(-1.6f*since),(since/2f).coerceIn(0f,.999f),.3f)
            world(end,ball,listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF)[i%4],tints[i],to,i%3==1,x/20f,i*5+2,.42f*smooth(since,.2f,1.6f),x,vessels[i])
        }
        for(i in crew.indices)if(ends[i].y<c.y)orb(i)
        // In the middle sleeps the first sun they will wake. When they come near, its works gives a first small turn.
        sunny(c,size.width*.118f,HEART_ID,.80f*smooth(x,3.6f,7.5f),0f,x,.4f+.5f*smooth(x,4f,9f),vessels[7],cog=.72f)
        for(i in crew.indices)if(ends[i].y>=c.y)orb(i)
        val base=size.height*.70f
        for((i,p) in crew.withIndex()) {
            val start=.35f+i*.22f
            val q=((x-start)/3.6f).coerceIn(0f,1f)
            val end=ends[i]
            if(q<=0f)continue
            val k=q*q*(1.6f-.6f*q)
            val side=(i-3)/3f
            val a=Offset(size.width*(.5f+side*.40f),base+size.height*.32f)
            val b=Offset(size.width*(.5f+side*.72f),size.height*.45f)
            fun at(m:Float)=a*((1-m)*(1-m))+b*(2*(1-m)*m)+end*(m*m)
            val n=44
            val fade=1f-smooth(x,start+3.9f,start+5.6f)
            for(j in 0 until n) {
                val m0=k*j/n;val m1=k*(j+1)/n
                val near=j/n.toFloat()
                val plume=lerp(rainbow[(i+j/4)%rainbow.size],tints[i],smooth(near,.25f,.9f))
                drawLine(plume.copy(.16f*near*fade),at(m0),at(m1),size.width*.034f*(1f-.55f*m1))
                drawLine(lerp(plume,Color.White,.2f).copy(.9f*near*fade),at(m0),at(m1),size.width*.0115f*(1f-.6f*m1))
            }
            if(q<1f) {
                val d=(b-a)*(2*(1-k))+(end-b)*(2*k)
                rocket(at(k),kotlin.math.atan2(d.y,d.x),x,2.1f*(1f-.82f*k),1f,p)
            }
        }
    }
}
