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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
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
    val stage=remember(teller) { Stagecraft(teller) }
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
            if(scene==Scene.LAUNCH)BasicText("Allgorithmus",Modifier.graphicsLayer { val k=if(calm)1f else smooth(t,2.7f,3.7f);alpha=k;translationY=(1f-k)*18.dp.toPx() },
                TextStyle(color=Color(0xfffff8ee),fontFamily=Display,fontWeight=FontWeight.Black,fontSize=46.sp,letterSpacing=(-1).sp),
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
    private class Dot(val a:Float,val d:Float,val y:Float,val size:Float,val hue:Color,val beat:Float)
    private val rnd=Random(2027)
    /** Stars of a spiral with three arms: dense in the middle, frayed at the edge. */
    private val spiral=List(520) { i->
        val d=rnd.nextFloat().pow(.72f)
        val arm=(i%3)*TAU/3
        val wild=(rnd.nextFloat()+rnd.nextFloat()-1f)*(.75f-.35f*d)
        Dot(arm+d*4.3f+wild,d,(rnd.nextFloat()-.5f)*.05f*(1.2f-d),.5f+rnd.nextFloat().pow(3)*2f,rainbow[((d*4.2f+i%3*2f+rnd.nextFloat()).toInt()).mod(rainbow.size)],rnd.nextFloat()*TAU)
    }
    private val far=List(150) { Dot(rnd.nextFloat(),rnd.nextFloat(),0f,.4f+rnd.nextFloat().pow(3)*1.3f,rainbow[it%rainbow.size],rnd.nextFloat()*TAU) }
    private class Place(val x:Float,val y:Float,val r:Float,val kind:Stop,val tone:Color,val rings:Boolean)
    private val places=listOf(
        Place(.17f,.14f,.085f,Stop.BIG,Subject.PROJEKTE.color,true),Place(.84f,.20f,.062f,Stop.DWARF,Subject.MARKETING.color,false),
        Place(.13f,.55f,.07f,Stop.ICE,Subject.ARBEITSPLATZ.color,false),Place(.87f,.53f,.095f,Stop.SMALL,Subject.BWL.color,false),
        Place(.46f,.085f,.04f,Stop.SMALL,Subject.PROZESSE.color,false),Place(.40f,.585f,.045f,Stop.DWARF,Subject.BESCHAFFUNG.color,false))
    private val vessels=List(8) { Vessel() }
    private val cut=Vessel()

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

    /** The sky behind everything; [colour] says how much of it is left. */
    private fun DrawScope.sky(x:Float,colour:Float) {
        for(s in far) {
            val on=.35f+.65f*(.5f+.5f*sin(x*1.3f+s.beat))
            drawCircle(lerp(Color(0xffb9bdca),s.hue,.75f*colour).copy(.75f*on),s.size*density,Offset(size.width*s.a,size.height*s.d+x*density*.6f))
        }
    }
    /** The spiral galaxy around [c]. [colour] tells for a distance from the middle (0 to 1) how much of it glows. */
    private fun DrawScope.spiral(c:Offset,reach:Float,x:Float,alpha:Float=1f,tilt:Float=.52f,colour:(Float)->Float) {
        rotate(-16f,c) {
            for(i in 0 until 14) {
                // Clouds of light along the arms.
                val d=.12f+.8f*((i/14f))
                val a=(i%3)*TAU/3+d*4.3f+x*.10f/(.35f+d)
                val p=c+Offset(cos(a)*d*reach,sin(a)*d*reach*tilt)
                val k=colour(d)
                val rr=reach*(.34f-.12f*d)
                drawCircle(Brush.radialGradient(listOf(lerp(Ash,rainbow[(i*2)%rainbow.size],k).copy((.05f+.17f*k)*alpha),Color.Transparent),p,rr),rr,p)
            }
            val core=colour(0f)
            drawCircle(Brush.radialGradient(listOf(lerp(Ash,Color.White,core).copy((.3f+.6f*core)*alpha),lerp(Ash,Color(0xffffc94a),core).copy((.1f+.3f*core)*alpha),Color.Transparent),c,reach*.34f),reach*.34f,c)
            for(s in spiral) {
                val a=s.a+x*.10f/(.35f+s.d)
                val k=colour(s.d)
                val on=.55f+.45f*sin(x*1.9f+s.beat)
                val p=c+Offset(cos(a)*s.d*reach,sin(a)*s.d*reach*tilt+s.y*reach)
                val hue=lerp(Color(0xff9a9eac),lerp(s.hue,Color.White,.18f),k)
                if(s.size>1.5f && k>.4f)drawCircle(hue.copy(.22f*on*alpha),s.size*density*3f,p)
                drawCircle(hue.copy((.35f+.65f*on)*(.45f+.55f*k)*alpha),s.size*density*(.75f+.25f*k),p)
            }
        }
    }

    // ---- 1: how it was ----
    private fun DrawScope.galaxy(x:Float) {
        sky(x,1f)
        val c=Offset(size.width*.5f,size.height*.38f)
        val zoom=1f+.045f*x
        spiral(c,size.width*.66f*zoom,x+4f) { 1f }
        for((i,p) in places.withIndex()) {
            val come=smooth(x,.2f+i*.22f,1.5f+i*.22f)
            val o=Offset(size.width*(.5f+(p.x-.5f)*(1.5f-.5f*come+.01f*x)),size.height*(.38f+(p.y-.38f)*(1.4f-.4f*come+.012f*x)))+Offset(0f,sin(x*.8f+i)*4f*density)
            val r=size.width*p.r*come
            if(r<1f)continue
            radiance(o,r,paints(p.kind,p.tone),x+i,0f,0f,.6f)
            world(o,r,p.kind,p.tone,light,p.rings,x/30f,i*7+3,1f,x+i*3f,vessels[i],alpha=1f)
        }
    }

    // ---- 2 and 3: the heart, and how it stopped ----
    /** [x] runs through both pictures; [end] is the time in the second one, 0 before it. */
    private fun DrawScope.heart(x:Float,end:Float) {
        val c=Offset(size.width*.5f,size.height*.36f)
        val wave=if(end<=WAVE)0f else (end-WAVE)*size.width*.46f
        fun alive(p:Offset)=if(end<=0f)1f else 1f-smooth(wave-(p-c).getDistance(),0f,size.width*.16f)
        sky(x,1f-smooth(end,WAVE,WAVE+2.2f))
        spiral(c,size.width*1.05f,x+10f,.55f) { d->if(end<=0f)1f else 1f-smooth(wave-d*size.width*.9f,0f,size.width*.2f) }
        for((i,p) in places.withIndex()) {
            val o=Offset(size.width*p.x,size.height*p.y)+Offset(0f,sin(x*.8f+i)*4f*density)
            world(o,size.width*p.r,p.kind,p.tone,light,p.rings,x/30f,i*7+3,alive(o),x+i*3f,vessels[i])
        }
        // Two knocks per beat. In the end they come late, then not at all.
        fun knock(at:Float,power:Float)=(x-at).let { if(it<0f)0f else power*exp(-7f*it)*min(1f,it*22f) }
        val first=Scene.HEART.seconds
        val pulse=if(end<=0f){ val b=(x/BEAT).toInt()*BEAT;knock(b,1.5f)+knock(b+.22f,.9f) }
            else knock(first,1.4f)+knock(first+.22f,.8f)+knock(first+1.55f,1f)+knock(first+3.25f,.6f)
        val level=1f-smooth(end,1.7f,WAVE)
        val r=size.width*.20f*(1f+.05f*pulse)
        if(level>0f)radiance(c,r,rainbow,x,.65f*pulse.coerceAtMost(1f)*level,0f,level)
        // Questions fly in, and each one leaves as a drop of colour.
        val asked=if(end<=0f)1f else 1f-smooth(end,.1f,1.4f)
        for(i in 0 until 11) {
            val span=3.4f
            val run=(x/span+i*.389f)
            val k=run-run.toInt()
            val a=(i*2.399f+run.toInt()*1.1f)
            val dir=Offset(cos(a),sin(a)*1.15f)
            if(k<.56f) {
                val q=k/.56f
                val d=size.width*(.78f-(.78f-.17f)*q*q)
                val at=c+dir*d
                // Nothing flies behind the words.
                val clear=1f-smooth(at.y/size.height,.55f,.63f)
                mark(at,size.width*(.062f-.022f*q),'?',Color.White.copy(clear*asked*min(1f,q*5f)*(1f-smooth(q,.93f,1f))),sin(x*2f+i)*12f)
            } else {
                val q=(k-.56f)/.44f
                val hue=rainbow[(i+run.toInt())%rainbow.size]
                for(j in 0..7) {
                    val b=max(0f,q-j*.022f)
                    val p=c+dir*(size.width*(.17f+.75f*b))
                    drawCircle(hue.copy(asked*(1f-q)*(1f-j/8f)*.9f),size.width*(.019f-.0019f*j),p)
                }
                val p=c+dir*(size.width*(.17f+.75f*q))
                drawCircle(hue.copy(.25f*asked*(1f-q)),size.width*.045f,p)
                drawCircle(Color.White.copy(.8f*asked*(1f-q)),size.width*.006f,p-Offset(size.width*.005f,size.width*.006f))
            }
        }
        // The works runs out like a wheel nobody pushes any more, and at last the eyes fall shut.
        val slow=min(end,WAVE)
        sunny(c,r,HEART_ID,0f,level,x,1.5f*(min(x,first)+slow-slow*slow/(2*WAVE)),vessels[6],flash=.25f*pulse*level,open=1f-smooth(end,.4f,WAVE-.3f),cog=.60f,beat=pulse,shine=level)
        // Answers rain down on their own, pale and countless, and nothing comes of them.
        if(end>.3f)for(i in 0 until 46) {
            val born=.3f+i*.075f
            val q=(end-born)/2.6f
            if(q<=0f || q>=1f)continue
            val px=size.width*((i*.618f)%1f)
            mark(Offset(px,size.height*(-.05f+.70f*q)),size.width*(.036f+.02f*(i%3)),'!',Color(0xffc9ccd6).copy(.65f*min(1f,(1f-q)*3f)),((i%5)-2)*7f)
        }
        // The grey runs outwards from the silent heart.
        if(wave>0f) {
            val k=1f-smooth(end,WAVE,WAVE+3f)
            drawCircle(Color(0xffd6d8e0).copy(.55f*k),wave,c,style=Stroke(size.width*.012f))
            drawCircle(Brush.radialGradient(.6f to Color.Transparent,.95f to Ash.copy(.30f*k),1f to Color.Transparent,center=c,radius=max(1f,wave)),max(1f,wave),c)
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
        spiral(Offset(size.width*.5f,size.height*.20f),size.width*.60f,x+6f,.8f) { 0f }
        val o=Offset(size.width*.5f,size.height*.56f)
        val r=size.width*.25f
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

    private fun DrawScope.crew(x:Float) {
        val lit=smooth(x,hopAt(0),hopAt(6)+.8f)
        sky(x,.4f+.4f*lit)
        // The grey galaxy hangs above them. That is where they have to go.
        spiral(Offset(size.width*.5f,size.height*.20f),size.width*.52f,x+14f,.9f) { 0f }
        val big=size.width*1.12f
        val ground=size.height*.47f
        val o=Offset(size.width*.5f,ground+big)
        val seats=Pilot.entries.indices.map { i->
            val a=(i-3)*.118f
            val p=o+Offset(sin(a),-cos(a))*big
            p to a
        }
        // The ground takes the colour of whoever was woken on it.
        for((i,s) in seats.withIndex()) {
            val k=smooth(x,hopAt(i),hopAt(i)+.7f)
            if(k>0f)drawCircle(Brush.radialGradient(listOf(tints[i].copy(.5f*k),Color.Transparent),s.first,size.width*.3f),size.width*.3f,s.first)
        }
        drawCircle(Brush.verticalGradient(listOf(Color(0xff6f7380),Color(0xff2b2e3a),Color(0xff0b0e18)),ground,ground+size.height*.42f),big,o)
        vessels[7].disk.rewind();vessels[7].disk.addOval(Rect(o,big))
        clipPath(vessels[7].disk) {
            for((i,s) in seats.withIndex()) {
                val k=smooth(x,hopAt(i),hopAt(i)+1.3f)
                if(k<=0f)continue
                val rr=size.width*.42f*k
                drawCircle(Brush.radialGradient(listOf(lerp(tints[i],Color.White,.2f).copy(.95f),tints[i].copy(.6f),Color.Transparent),s.first,rr),rr,s.first)
            }
        }
        drawCircle(Color.White.copy(.25f+.4f*lit),big,o,style=Stroke(1.6f*density))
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
        val dawn=.42f*smooth(x,3.4f,7f)
        sky(x,.6f)
        spiral(c,size.width*.60f,x+20f) { d->(1f-smooth(d,dawn*1.05f-.12f,dawn*1.05f+.12f))*min(1f,dawn*2.4f) }
        // In the middle sleeps the first sun they will wake. When they come near, its works gives a first small turn.
        sunny(c,size.width*.105f,HEART_ID,.75f*smooth(x,3.6f,7.5f),0f,x,.4f+.5f*smooth(x,4f,9f),vessels[7],cog=.70f)
        val base=size.height*.70f
        for((i,p) in crew.withIndex()) {
            val start=.35f+i*.22f
            val q=((x-start)/3.6f).coerceIn(0f,1f)
            if(q<=0f)continue
            val k=q*q*(1.6f-.6f*q)
            val side=(i-3)/3f
            val a=Offset(size.width*(.5f+side*.40f),base+size.height*.32f)
            val b=Offset(size.width*(.5f+side*.62f),size.height*.45f)
            val end=c+Offset(side*size.width*.38f,size.width*(if(i%2==0).10f else -.13f)+size.width*.05f*cos(i*2f))
            fun at(m:Float)=a*((1-m)*(1-m))+b*(2*(1-m)*m)+end*(m*m)
            val n=40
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
            } else {
                // Where one lands, a grey world takes its first colour.
                val since=x-start-3.6f
                val up=smooth(since,0f,.8f)
                radiance(end,size.width*.034f*up+1f,rainbow,x+i,exp(-1.6f*since),(since/2f).coerceIn(0f,.999f),.3f)
                world(end,size.width*.036f*up+.5f,listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF)[i%4],tints[i],light,i%3==1,x/20f,i*5+2,.34f*smooth(since,.2f,1.6f),x,vessels[i])
            }
        }
    }
}
