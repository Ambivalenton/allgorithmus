package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/*
 * The end of a system, in one move: the last colour fills the sun, the picture draws back until the whole system is in
 * view, the Allgorithmus opens its eyes and the sun lights up. Its light runs outwards along the plane of the orbits,
 * and every planet flares up when it gets there, the nearest first and the farthest last.
 */

private const val FULL=2.1f
private const val BACK=2.3f
private const val WIDE=4.5f
/** The moment the eyes open and the light starts. */
private const val WAKE=4.7f
private const val REACH=3.4f
internal const val DAWN=WAKE+REACH+1.9f
private fun ease(x:Float,a:Float,b:Float):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*k*(k*(k*6-15)+10) }

/** When the light arrives at distance [d], the farthest point being [far]. It starts fast and takes its time further out. */
internal fun arrival(d:Float,far:Float)=WAKE+REACH*(d/far).coerceIn(0f,1f).pow(1.15f)

/** Plays the awakening of the sun of [v] once, then [done]. A tap leads on at once. [from] is the colour it had before. */
@Composable internal fun Dawn(v:Voyage,f:Fight,from:Float,done:()->Unit) {
    val fx=LocalSound.current
    val time=remember { mutableFloatStateOf(0f) }
    val scene=remember(v.id,v.system) { Daybreak(v,f,from) }
    LaunchedEffect(scene) {
        val start=withInfiniteAnimationFrameNanos { it }
        var felt=0
        var step=0
        while(true) {
            val t=withInfiniteAnimationFrameNanos { ((it-start)/1e9).toFloat() }
            time.floatValue=t
            // The colour rises in small steps, the works wakes with a knock, each planet answers with a touch.
            val now=(scene.level(t)*14).toInt()
            if(now>step){ step=now;fx.tick(.2f+.03f*now) }
            while(felt<scene.touches.size && t>=scene.touches[felt].first) { val (_,power,firm)=scene.touches[felt++];fx.tick(power,firm);if(firm)fx.cue(Cue.SUNRISE,haptic=false) }
            if(t>=DAWN)break
        }
        done()
    }
    Canvas(Modifier.fillMaxSize().testTag("dawn").pointerInput(Unit) { detectTapGestures { fx.notch(.3f);done() } }
        .semantics { contentDescription="Der Allgorithmus erwacht, und sein Licht erreicht jeden Planeten.";onClick("Weiter") { done();true } }) {
        with(scene) { play(time.floatValue) }
    }
}

/** Everything the awakening needs, laid out once. */
internal class Daybreak(private val v:Voyage,private val f:Fight,private val from:Float) {
    private val sky=v.here
    private val outlines=sky.bodies.map { b->List(97) { b.point(it*2*PI.toFloat()/96) } }
    private val far=sky.extent*1.02f
    /** The planets hang still enough to follow: their places at one moment, drifting on slowly. */
    private fun at(b:Body,t:Float)=b.at(21f+t*1.4f)
    private val hits=sky.bodies.map { b->arrival(b.distance(21f+(WAKE+REACH*.6f)*1.4f),far) }
    /** Moments that can be felt: seconds, strength, firm or not. */
    val touches=(listOf(Triple(FULL-.15f,.8f,false),Triple(WAKE,1f,true))+hits.map { Triple(it,.62f,false) }).sortedBy { it.first }
    private val flood=Flood()
    private val vessels=List(sky.bodies.size+3) { Vessel() }
    private val works=List(3) { Clockwork(.4f+it) }
    private val dust=Random(9).let { r->List(90) { floatArrayOf(r.nextFloat(),r.nextFloat(),.4f+r.nextFloat()*1.1f,r.nextFloat()*6f) } }
    fun level(t:Float)=from+(1f-from)*ease(t,.25f,FULL)
    private var splashed=false

    fun DrawScope.play(t:Float) {
        if(!splashed && t>.1f) { splashed=true;flood.splash(.2f,1f-2f*from,.8f,spectrum.size) }
        flood.advance(t,0f,if(t<FULL).5f else 0f)
        val light=ease(t,WAKE,WAKE+1.2f)
        // How far the light has come, in the measure of the orbits.
        val front=if(t<WAKE)0f else far*(((t-WAKE)/REACH).toDouble().pow(1/1.15)).toFloat()
        for((i,d) in dust.withIndex()) {
            val c=lerp(Color(0xffb9bdca),spectrum[i%spectrum.size],.55f*ease(t,WAKE+1f,WAKE+REACH))
            drawCircle(c.copy(.25f+.35f*(.5f+.5f*sin(t*1.2f+d[3]))),d[2].dp.toPx(),Offset(size.width*d[0],size.height*d[1]))
        }
        val spots=outlines.flatten()
        val room=Size(size.width-52.dp.toPx(),size.height*.62f)
        // The camera: right in front of the sun first, then far enough away for every orbit, and looking down on them more steeply.
        val back=ease(t,BACK,WIDE)
        val above=1f+.62f*back
        val fit=min(room.width/2/spots.maxOf { kotlin.math.abs(it.x) },room.height/2/(1.62f*spots.maxOf { kotlin.math.abs(it.y) }))
        val near=size.width*.34f
        val small=min(size.width*.135f,fit*sky.bodies.minOf { it.orbit*(1-it.eccentricity) }*.64f)
        val r=near*(small/near).pow(back)
        val zoom=fit*r/small
        val centre=Offset(size.width*.5f,size.height*.43f)
        val stars=sky.starSpots(21f+t*1.4f)
        val mine=v.sun.coerceIn(stars.indices)
        // It begins at the chosen sun and ends in the middle of the system.
        val c=centre-Offset(stars[mine].x,stars[mine].y*above)*zoom*(1f-back)
        fun screen(s:Spot)=c+Offset(s.x,s.y*above)*zoom
        if(back>0f)for((i,line) in outlines.withIndex()) {
            val path=Path().apply { line.forEachIndexed { k,s->val p=screen(s);if(k==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) } }
            val lit=ease(t,hits[i]-.1f,hits[i]+1f)
            drawPath(path,Color.White.copy(.13f*back),style=Stroke(1.dp.toPx()))
            if(lit>0f)drawPath(path,sky.bodies[i].subject.color.copy(.65f*lit),style=Stroke(1.6.dp.toPx()))
        }
        if(light>0f)glare(screen(stars[mine]),r,light,ease(t,hits.max(),hits.max()+1.1f),t)
        if(front>0f)wave(screen(stars[mine]),front*zoom,VIEW*above,(1f-ease(t,WAKE+REACH*.75f,WAKE+REACH+.9f)))
        val items=ArrayList<Pair<Float,()->Unit>>()
        for((i,s) in stars.withIndex())items+=s.depth to {
            val o=screen(s)
            val own=i==mine
            // In a double or triple system the light of one wakes the others.
            val catch=if(own)0f else ease(t,WAKE+.35f+.3f*i,WAKE+1.3f+.3f*i)
            val fill=if(own)level(t) else catch
            val shine=if(own).35f*ease(t,FULL-.4f,FULL+.3f)+.65f*light else catch
            val rr=r*(if(own)1f else .8f*sky.stars[i].size/sky.stars[mine].size.coerceAtLeast(.5f))
            val beat=if(own && t>WAKE)exp(-2.2f*(t-WAKE)) else 0f
            val turn=works[i].run(t,if(own)pace(1f,min(.99f,fill))+2.4f*light else pace(1f,catch))
            if(own)radiance(o,rr,spectrum,t,beat,((t-WAKE)/2.4f).coerceIn(0f,.999f),fill)
            sunny(o,rr*(1f+.10f*beat),v.rivalsAt(v.system).getOrElse(i) { HEART_ID },1f,fill,t,turn,vessels[sky.bodies.size+i],if(own)flood else null,beat,
                sky.stars.getOrNull(i)?.let { Color(it.tone) },if(own).3f+.7f*ease(t,WAKE-.35f,WAKE+.1f) else catch,.50f+.16f*back,beat,shine)
            if(own)with(flood) { beads(o,rr,spectrum,fill,t) }
        }
        if(sky.center==Center.HOLE)items+=0f to {
            val fill=level(t)
            val beat=if(t>WAKE)exp(-2.2f*(t-WAKE)) else 0f
            radiance(c,r,spectrum,t,beat,((t-WAKE)/2.4f).coerceIn(0f,.999f),fill)
            revived(c,r*1.25f,fill,t,vessels.last(),flood,spectrum,beat,rest=.45f) { hole(c,r*.62f,t,open=if(t>WAKE)1f else .3f) }
        }
        if(back>0f)for((i,b) in sky.bodies.withIndex()) {
            val s=at(b,t)
            items+=s.depth to {
                val o=screen(s)
                val since=t-hits[i]
                val lit=ease(since,-.05f,.7f)
                val flare=if(since<0f)0f else exp(-1.5f*since)
                val size=(8.5.dp.toPx()+13.dp.toPx()*b.size)*(1f+.14f*s.depth)*(zoom/fit).pow(.55f)*(1f+.42f*flare*min(1f,since*7f))
                val sun=screen(stars[mine])
                val to=(sun-o)/(sun-o).getDistance().coerceAtLeast(1f)
                val hues=paints(b.kind,b.subject.color)
                if(lit>0f) {
                    val glow=size*(2.1f+1.9f*flare)
                    drawCircle(Brush.radialGradient(listOf(lerp(hues[1],Color.White,.4f).copy(.30f*lit+.6f*flare),hues[0].copy(.14f*lit+.2f*flare),Color.Transparent),o,glow),glow,o)
                    radiance(o,size,hues,t,flare,(since/1.9f).coerceIn(0f,.999f),.8f*lit)
                }
                world(o,size,b.kind,b.subject.color,to,b.rings,t/34f,b.grain,1f,t,vessels[i],alpha=.15f+.85f*lit)
                // Until the light arrives the colours lie in the dark.
                if(lit<1f)drawCircle(Deep.copy(.58f*(1f-lit)),size*1.02f,o)
                if(flare>.02f)drawCircle(Color.White.copy(.55f*flare),size,o)
            }
        }
        items.sortedBy { it.first }.forEach { it.second() }
    }

    /** The sun lights up the whole sky around it, wider still once [all] planets have their light, and long quiet beams turn with its works. */
    private fun DrawScope.glare(o:Offset,r:Float,power:Float,all:Float,t:Float) {
        val far=size.width*(.62f+.38f*all)*(1f+.03f*sin(t*2.1f))
        drawCircle(Brush.radialGradient(0f to Color(0xffffe2a0).copy(.55f*power),.22f to Color(0xffffb14a).copy(.24f*power),.55f to Color(0xffff6fa8).copy(.07f*power),1f to Color.Transparent,center=o,radius=far),far,o,blendMode=BlendMode.Plus)
        val core=r*(2.7f+.5f*all)
        drawCircle(Brush.radialGradient(.30f to Color(0xfffff3cf).copy(.75f*power),.55f to Color(0xffffc766).copy(.34f*power),1f to Color.Transparent,center=o,radius=core),core,o,blendMode=BlendMode.Plus)
        // Broad where they leave the sun and drawn out to nothing.
        for(i in 0 until 21) {
            val a=i*2*PI.toFloat()/21+.09f*sin(i*3.1f)+t*(if(i%2==0).07f else -.05f)
            val long=r*(3.2f+1.3f*sin(i*2.3f+t*.7f))*(1f+.9f*all)
            val ray=Offset(kotlin.math.cos(a),sin(a))
            val side=Offset(-ray.y,ray.x)*r*(.20f+.07f*sin(i*1.7f+t))
            val tip=o+ray*long
            drawPath(Path().apply { moveTo(o.x+side.x,o.y+side.y);lineTo(tip.x,tip.y);lineTo(o.x-side.x,o.y-side.y);close() },
                Brush.radialGradient(.15f to lerp(spectrum[i%spectrum.size],Color.White,.25f).copy(.50f*power),1f to Color.Transparent,center=o,radius=long),blendMode=BlendMode.Plus)
        }
    }

    /** The light on its way: a ring in the plane of the orbits with all colours at its front and a glow behind it. */
    private fun DrawScope.wave(o:Offset,reach:Float,flat:Float,power:Float) {
        if(power<=0f || reach<1f)return
        scale(1f,flat,o) {
            drawCircle(Brush.radialGradient(0f to Color(0xffffb84a).copy(.30f*power),.70f to Color(0xffff9a3c).copy(.10f*power),.95f to Color(0xffffd98a).copy(.30f*power),1f to Color.Transparent,center=o,radius=reach),reach,o,blendMode=BlendMode.Plus)
            val ring=Brush.sweepGradient(spectrum+spectrum[0],o)
            drawCircle(ring,reach,o,alpha=.22f*power,style=Stroke(18.dp.toPx()))
            drawCircle(ring,reach,o,alpha=.60f*power,style=Stroke(6.dp.toPx()))
            drawCircle(Color.White.copy(.85f*power),reach,o,style=Stroke(1.8.dp.toPx()))
        }
    }
}
