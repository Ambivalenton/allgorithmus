package de.ambivalenton.allgorithmus

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The heart of the game: grey worlds that fill with liquid colour. A right answer becomes a drop that flies from the
 * pilot into the planet; the colour rises, sloshes, glows and settles. The liquid is thick as oil: its surface is a
 * row of columns on slow springs, the top leans with the phone, and what lies below follows late and hardly at all.
 * Under the colour as under the ash lies the same ground (Globes.kt), only a gas giant is all streams.
 */

private const val TURN=(2*PI).toFloat()
/** The grey that lay down over everything. */
internal val Ash=Color(0xff868a96)
/** All colours at once. They belong to the suns; a planet keeps to the relatives of its own colour. */
internal val spectrum=listOf(Color(0xffff3f62),Color(0xffff8b2c),Color(0xffffd426),Color(0xff3fe287),Color(0xff29c6ff),Color(0xff8a5dff),Color(0xffff55c2))

/** A grey place keeps the faintest breath of its colour, so its subject can still be guessed. */
internal fun ashen(tone:Color)=lerp(Ash,tone,.1f)

/** The colours a world gets back: the relatives of its subject's colour. Only a sun shines in all of them. */
internal fun paints(kind:Stop,tone:Color):List<Color> =if(kind==Stop.SUN)spectrum else family(tone)

// ---- The liquid -----------------------------------------------------------------------------

private class Bead(var x:Float,var y:Float,var vx:Float,var vy:Float,val size:Float,val color:Int,val span:Float) { var age=0f }

/** The moving surface of the colour in one world. All lengths are shares of its radius, y points down. */
internal class Flood {
    private val n=41
    private val h=FloatArray(n)
    private val v=FloatArray(n)
    private val beads=ArrayList<Bead>()
    private val rnd=Random(7)
    private var last=Float.NaN
    /** How far the surface leans, in radians. */
    var lean=0f
        private set
    /** How far the depths have followed. They are late and never go the whole way. */
    var under=0f
        private set
    private var swing=0f

    /** Something falls into the liquid at [x] (−1 to 1). */
    fun splash(x:Float,y:Float,power:Float,colours:Int) {
        val at=((x+1f)/2f*(n-1)).toInt()
        for(d in -3..3)(at+d).let { if(it in 0 until n)v[it]+=power*1.5f*(1f-abs(d)/4f) }
        swing+=.55f*power*(if(x>0f)1f else -1f)
        repeat((5+7*power).toInt()) {
            beads+=Bead(x+(rnd.nextFloat()-.5f)*.16f,y,(rnd.nextFloat()-.5f)*1.0f,-(.6f+rnd.nextFloat()*1.1f)*(.7f+.5f*power),.024f+rnd.nextFloat()*.040f,rnd.nextInt(colours),.9f+rnd.nextFloat()*.5f)
        }
    }
    /** The world is full: drops of colour burst out of it on all sides. */
    fun burst(colours:Int) {
        for(i in v.indices)v[i]+=(rnd.nextFloat()-.5f)*1.2f
        repeat(46) {
            val a=rnd.nextFloat()*TURN
            val s=1.1f+rnd.nextFloat()*1.9f
            beads+=Bead(cos(a)*.96f,sin(a)*.96f,cos(a)*s,sin(a)*s-.8f,.022f+rnd.nextFloat()*.045f,rnd.nextInt(colours),1.1f+rnd.nextFloat()*.8f)
        }
    }
    /** A shiver, as after a wrong answer. */
    fun shake() { swing+=.75f }

    /** Moves the liquid on to second [t]. [tilt] is the way the phone leans, [rush] how fast the level changes. */
    fun advance(t:Float,tilt:Float,rush:Float) {
        if(last.isNaN() || t<last){ last=t;return }
        var left=min(t-last,.1f)
        last=t
        while(left>0f) {
            val dt=min(left,1/120f)
            left-=dt
            // Oil: the top gives way slowly and stops without a second swing, the depths creep after it.
            swing+=((tilt*LEAN-lean)*5.2f-swing*3.7f)*dt
            lean+=swing*dt
            under+=(lean*.28f-under)*.55f*dt
            for(i in 0 until n) {
                val l=h[if(i==0)1 else i-1]
                val r=h[if(i==n-1)n-2 else i+1]
                v[i]+=((l+r-2*h[i])*150f-h[i]*8f-v[i]*2.6f+rush*(rnd.nextFloat()-.5f)*4f)*dt
            }
            for(i in 0 until n)h[i]=(h[i]+v[i]*dt).coerceIn(-.4f,.4f)
            val gone=beads.iterator()
            while(gone.hasNext()) {
                val b=gone.next()
                b.age+=dt
                if(b.age>b.span){ gone.remove();continue }
                b.vy+=2.6f*dt
                b.x+=b.vx*dt;b.y+=b.vy*dt
            }
        }
    }
    /** The surface at [x] (−1 to 1): the springs and a slow swell that never quite rests. */
    fun at(x:Float,t:Float,calm:Float=1f):Float {
        val p=((x.coerceIn(-1f,1f)+1f)/2f)*(n-1)
        val i=p.toInt().coerceIn(0,n-2)
        val k=p-i
        return h[i]+(h[i+1]-h[i])*k+calm*(.026f*sin(x*2.7f+t*.50f)+.012f*sin(x*4.9f-t*.68f+1.3f))
    }
    /** How far the liquid at [depth] below the surface is pushed aside: all of it on top, next to nothing further down. */
    fun drag(depth:Float):Float { val k=exp(-3.2f*max(0f,depth));return -(lean*k+under*(1f-k))*.55f }
    fun DrawScope.beads(o:Offset,r:Float,colors:List<Color>) {
        for(b in beads) {
            val k=1f-b.age/b.span
            val p=o+Offset(b.x,b.y)*r
            val s=b.size*r*(.35f+.65f*k)
            val c=colors[b.color%colors.size]
            drawCircle(c.copy(.28f*k),s*2.6f,p)
            drawCircle(lerp(c,Color.White,.25f).copy(min(1f,k*2f)),s,p)
            drawCircle(Color.White.copy(.8f*k),s*.34f,p-Offset(s*.3f,s*.35f))
        }
    }
}

/** The share of the phone's lean that thick liquid follows. */
internal const val LEAN=.5f

/** Which way is down: the phone's lean in radians, zero while it lies flat, without a sensor or with reduced motion. */
@Composable internal fun rememberLean():State<Float> {
    val calm=LocalCalm.current
    val context=LocalContext.current
    val lean=remember { mutableFloatStateOf(0f) }
    LifecycleResumeEffect(calm) {
        val sensors=context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gravity=if(calm)null else sensors?.getDefaultSensor(Sensor.TYPE_GRAVITY) ?: sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener=object:SensorEventListener {
            override fun onSensorChanged(e:SensorEvent) {
                val x=e.values[0];val y=e.values[1]
                // Lying on a table there is no "down" on the screen: the lean fades out.
                val upright=(sqrt(x*x+y*y)/9.81f).coerceIn(0f,1f)
                lean.floatValue=(atan2(x,max(y,2f))*upright).coerceIn(-.6f,.6f)
            }
            override fun onAccuracyChanged(s:Sensor?,accuracy:Int) {}
        }
        if(gravity!=null)sensors!!.registerListener(listener,gravity,SensorManager.SENSOR_DELAY_GAME) else lean.floatValue=0f
        onPauseOrDispose { sensors?.unregisterListener(listener) }
    }
    return lean
}

/** The last level shown per place, so the colour rises from there when the table comes back after an answer. */
private val shownLevels=HashMap<String,Float>()
internal fun lastShown(key:String)=shownLevels[key] ?: .6f
/** The place has been seen full, so it does not fill a second time. */
internal fun showFull(key:String) { shownLevels[key]=1f }

/** One world on screen: its level, the drop on its way and the light it gives. */
internal class Filling(start:Float) {
    val level=Animatable(start)
    /** The drop flying from the pilot into the world, 0 to 1. */
    val pour=Animatable(0f)
    /** Light after a hit, 1 to 0. */
    val flash=Animatable(0f)
    /** Light when the last grey is gone: 0 nothing yet, then 0 to 1. */
    val bloom=Animatable(0f)
    /** How much one answer brought, 0 to 1. */
    var weight=.5f
    val flood=Flood()
}

/**
 * Follows [fraction] of the goal. More colour arrives as a drop: it flies, falls in, and the level rises with a spring,
 * with light and a touch that grows with it. When nothing grey is left the whole world blooms.
 * [settle] waits for the screen to open before anything moves.
 */
@Composable internal fun rememberFilling(key:String,fraction:Float,colours:Int,settle:Long=280):Filling {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val goal=fraction.coerceIn(0f,1f)
    val f=remember(key) { Filling(if(calm)goal else shownLevels[key] ?: goal) }
    LaunchedEffect(f,goal,calm) {
        shownLevels[key]=goal
        if(calm) { f.level.snapTo(goal);f.pour.snapTo(0f);f.flash.snapTo(0f);return@LaunchedEffect }
        val from=f.level.value
        if(goal>from+.001f) {
            f.weight=((goal-from)/.5f).coerceIn(.25f,1f)
            delay(settle)
            fx.tick(.3f)
            f.pour.snapTo(0f)
            f.pour.animateTo(1f,tween(780,easing=FastOutLinearInEasing))
            fx.tick(.5f+.4f*f.weight)
            f.flood.splash(.18f,1f-2f*from,f.weight,colours)
            launch { f.pour.animateTo(2f,tween(420));f.pour.snapTo(0f) }
            launch { f.flash.snapTo(1f);f.flash.animateTo(0f,tween(1500,easing=LinearOutSlowInEasing)) }
            // The touch rises with the colour: one small step for every bit of it, firmer towards the top.
            var step=(from*STEPS).toInt()
            var full=false
            f.level.animateTo(goal,spring(if(goal>=1f).95f else .82f,24f,.0008f)) {
                val now=(value*STEPS).toInt()
                if(now>step && value<=goal){ step=now;fx.tick((.12f+.55f*value).coerceAtMost(.7f)) }
                if(goal>=1f && !full && value>.985f) {
                    full=true
                    f.flood.burst(colours)
                    fx.tick(1f,heavy=true)
                    launch { f.bloom.snapTo(0f);f.bloom.animateTo(1f,tween(2600,easing=LinearOutSlowInEasing)) }
                    launch { for(k in 1..4) { delay(95L+22*k);fx.tick(.62f-.12f*k) } }
                }
            }
        } else if(goal<from-.001f) { f.flood.shake();f.level.animateTo(goal,spring(.9f,26f)) }
    }
    return f
}
private const val STEPS=22

// ---- Paint ----------------------------------------------------------------------------------

/** Jet streams of a gas giant: neighbouring bands glide against each other, slowly, and a great storm turns between them. */
private fun DrawScope.jets(o:Offset,r:Float,colors:List<Color>,t:Float,seed:Int) {
    val m=colors.size
    drawCircle(colors[2],r*1.02f,o)
    rotate(-22f+(seed%7)*6f,o) {
        val order=intArrayOf(0,4,2,1,3,5,0,6,1)
        for(i in -4..4) {
            val y=o.y+i*r*.235f
            val way=(if(i%2==0)1f else -1f)*(.040f+.013f*abs(i))
            val shift=(t*way+i*.37f)*r
            val band=Path()
            val half=r*.128f
            fun edge(x:Float,side:Float)=y+side*half+r*.045f*sin(x/r*4.4f+t*way*6f+i*1.9f+side)
            val s=16
            for(j in 0..s) { val x=o.x-r*1.05f+2.1f*r*j/s;if(j==0)band.moveTo(x,edge(x,-1f)) else band.lineTo(x,edge(x,-1f)) }
            for(j in s downTo 0) { val x=o.x-r*1.05f+2.1f*r*j/s;band.lineTo(x,edge(x,1f)) }
            band.close()
            val a=colors[order[(i+4+seed).mod(9)]%m];val b=colors[order[(i+5+seed).mod(9)]%m]
            drawPath(band,Brush.linearGradient(listOf(a,lerp(a,b,.55f),a,lerp(a,colors[3],.28f),a),Offset(o.x+shift,0f),Offset(o.x+shift+r*2.6f,0f),TileMode.Repeated),alpha=.94f)
            // Fine threads inside each band, as clouds are drawn out by the wind.
            for(k in 0..1) {
                val thread=Path()
                val off=(k-.5f)*half*.95f
                for(j in 0..s) { val x=o.x-r*1.05f+2.1f*r*j/s;val yy=(edge(x,-1f)+edge(x,1f))/2+off+r*.018f*sin(x/r*7.1f-t*way*9f+k*2f+i);if(j==0)thread.moveTo(x,yy) else thread.lineTo(x,yy) }
                drawPath(thread,(if(k==0)Color.White else colors[3]).copy(.16f),style=Stroke(r*.022f))
            }
        }
        val eye=o+Offset(r*.46f*sin(t*.02f+seed),r*.50f)
        for(k in 0..4) {
            val q=1f-k*.19f
            rotate(6f*sin(t*.25f+k*.8f),eye) { drawOval(lerp(colors[2],colors[4],k*.22f),eye-Offset(r*.25f*q,r*.14f*q),Size(r*.5f*q,r*.28f*q)) }
        }
    }
}
/** The same colour with nothing but its brightness left. */
private fun faded(c:Color):Color { val g=(.30f*c.red+.59f*c.green+.11f*c.blue)*.74f;return lerp(Color(g+.05f,g+.055f,g+.085f),c,.08f) }

/** The ground of a world in its colours or as ash. [spin] in radians. */
private fun DrawScope.ground(o:Offset,r:Float,kind:Stop,tone:Color,colors:List<Color>,spin:Float,t:Float,seed:Int,coat:Coat,fine:Boolean,drag:((Float)->Float)?=null) {
    if(kind==Stop.BIG && fine) { jets(o,r,if(coat==Coat.FRESH)colors else colors.map(::faded),t,seed);return }
    val ground=groundOf(kind,tone,seed)
    val map=Globes.of(ground,tone,seed,fine,coat)
    if(map==null) { drawCircle(if(coat==Coat.FRESH)tone else ashen(tone),r,o);return }
    // A dwarf with a heart only sways, so that the heart never turns away.
    val heart=ground==Ground.HEART
    globe(map,o,r,if(heart).32f*sin(spin*.9f) else spin+seed,(-.38f+(seed%7)*.105f)*(if(heart).4f else 1f),1f,drag)
}

/** The outline of the liquid up to [level] and its [skin], the line of the surface. [deep] lies that far below it and moves less. */
internal fun surface(body:Path,skin:Path,o:Offset,r:Float,level:Float,t:Float,flood:Flood?,span:Float=1.1f,deep:Float=0f) {
    val k=exp(-3.2f*deep)
    val lean=if(flood==null)0f else flood.lean*k+flood.under*(1f-k)
    // A full world is under water to the last wave, an empty one shows none.
    val base=1.02f-2.2f*level+deep
    val quiet=min(1f,level*9f)
    val s=44
    body.rewind();skin.rewind()
    for(i in 0..s) {
        val x=-span+2*span*i/s
        val wave=flood?.at(x,t-deep*2.4f,quiet) ?: (quiet*(.026f*sin(x*2.7f+t*.5f)+.012f*sin(x*4.9f-t*.68f)))
        // The liquid clings to the edge, so its surface bends instead of tipping like a plate.
        val y=base+wave*k*(if(flood==null)1f else .4f+.6f*quiet)+lean*x*(1f-.24f*x*x)
        val px=o.x+x*r;val py=o.y+y*r
        if(i==0){ body.moveTo(px,py);skin.moveTo(px,py) } else { body.lineTo(px,py);skin.lineTo(px,py) }
    }
    body.lineTo(o.x+span*r,o.y+2.4f*r);body.lineTo(o.x-span*r,o.y+2.4f*r)
    body.close()
}

/** What thick liquid adds to the ground it covers: a slower swell further down that lags behind the surface, and a fat shine along the top. */
internal fun DrawScope.oil(o:Offset,r:Float,level:Float,t:Float,vessel:Vessel,flood:Flood?,light:Color,flash:Float) {
    if(level<1f) {
        // The deeper, the darker; a second, slower swell shows how little moves down there.
        val top=o.y+r*(1.02f-2.2f*level)
        drawPath(vessel.body,Brush.verticalGradient(listOf(Color.Transparent,Deep.copy(.30f)),top,top+r*1.3f))
        surface(vessel.layer,vessel.seam,o,r,level,t,flood,deep=.20f)
        drawPath(vessel.layer,Deep.copy(.075f))
        // The rounded lip of the liquid catches the light.
        drawPath(vessel.skin,Brush.verticalGradient(listOf(light.copy(.0f),light.copy(.5f)),o.y-r,o.y+r),style=Stroke(r*.17f))
        for((w,a) in listOf(.11f to .20f,.030f to .92f))
            drawPath(vessel.skin,lerp(light,Color.White,.55f).copy(min(1f,a*(1f+1.4f*flash))),style=Stroke(r*w,cap=StrokeCap.Round))
    }
    if(flash>0f) {
        val top=o.y+r*(1.02f-2.2f*level)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.7f*flash),light.copy(.22f*flash),Color.Transparent),Offset(o.x+r*.18f,top),r*1.5f),r*1.5f,o,blendMode=BlendMode.Screen)
    }
}

/** Day and night on a ball: the far side sinks into the dark, the air glows along the lit edge. */
private fun DrawScope.ball(o:Offset,r:Float,light:Offset,air:Color) {
    drawCircle(Brush.radialGradient(.40f to Color.Transparent,.76f to Deep.copy(.36f),1f to Deep.copy(.86f),center=o+light*r*.46f,radius=r*1.50f),r*1.02f,o)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(.26f),Color.White.copy(.07f),Color.Transparent),o+light*r*.52f,r*.72f),r*1.02f,o)
    drawCircle(Brush.radialGradient(.80f to Color.Transparent,.93f to air.copy(.20f),1f to air.copy(.62f),center=o,radius=r),r*1.01f,o)
}

/** Light that streams out from behind a world: beams, a bloom and a ring that runs outwards as [bloom] goes 0 to 1. */
internal fun DrawScope.radiance(o:Offset,r:Float,colors:List<Color>,t:Float,flash:Float,bloom:Float,level:Float) {
    val c=colors[0]
    val rest=.12f+.24f*level
    drawCircle(Brush.radialGradient(.5f to colors[1].copy(rest+.32f*flash),.72f to colors[2].copy((rest+.3f*flash)*.5f),1f to Color.Transparent,center=o,radius=r*1.75f),r*1.75f,o)
    val open=if(bloom>0f && bloom<1f)sin(PI.toFloat()*min(1f,bloom*1.15f).coerceIn(0f,1f)).coerceAtLeast(0f) else 0f
    val beam=max(flash*.55f,open)
    if(beam>.01f)for(i in 0 until 16) {
        val a=i*TURN/16+t*.16f+.1f*sin(t*.9f+i)
        val wide=.05f+.045f*(.5f+.5f*sin(t*1.7f+i*2.1f))
        val long=r*(1.35f+(.5f+.45f*open)*(.6f+.4f*sin(i*2.7f+t*1.1f)))
        val col=colors[i%colors.size]
        val ray=Path().apply {
            moveTo(o.x+cos(a-wide*.4f)*r*.9f,o.y+sin(a-wide*.4f)*r*.9f)
            lineTo(o.x+cos(a-wide)*long,o.y+sin(a-wide)*long)
            lineTo(o.x+cos(a+wide)*long,o.y+sin(a+wide)*long)
            lineTo(o.x+cos(a+wide*.4f)*r*.9f,o.y+sin(a+wide*.4f)*r*.9f)
            close()
        }
        drawPath(ray,Brush.radialGradient(.45f to lerp(col,Color.White,.35f).copy(.75f*beam),1f to col.copy(0f),center=o,radius=long))
    }
    if(bloom>0f && bloom<1f) {
        for(k in 0..1) {
            val p=((bloom*1.5f-k*.22f)).coerceIn(0f,1f)
            if(p>0f && p<1f)drawCircle(Brush.sweepGradient(colors+colors[0],o),r*(1f+1.1f*p),o,alpha=(1f-p)*.9f,style=Stroke(r*(.13f*(1f-p)+.01f)))
        }
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.7f*(1f-bloom)),c.copy(.3f*(1f-bloom)),Color.Transparent),o,r*2f),r*2f,o)
    }
}

/** Reused per frame so that a world costs no garbage. */
internal class Vessel { val body=Path();val skin=Path();val disk=Path();val layer=Path();val seam=Path() }

/**
 * A world with [level] of its colour back. The ground is the same everywhere: ash above the surface, in full colour
 * below it. [core] darkens the middle for numbers to stand on, [spin] counts in the turns of the old maps.
 */
internal fun DrawScope.world(o:Offset,r:Float,kind:Stop,tone:Color,light:Offset,rings:Boolean,spin:Float,seed:Int,level:Float,t:Float,
    vessel:Vessel,flood:Flood?=null,colors:List<Color> = paints(kind,tone),flash:Float=0f,core:Float=0f,alpha:Float=1f) {
    if(r<.5f)return
    val fine=r>26.dp.toPx()
    val grey=ashen(tone)
    val tilt=-22f+(seed%7)*6f
    val ring=if(level>=1f)tone else lerp(grey,tone,level*.7f)
    val turn=spin*1.25f
    if(rings)worldRing(o,r,ring,colors,tilt,true,level,t,fine)
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r))
    // The air around it.
    val air=lerp(Color(0xffaab0c2),colors[1],level)
    drawCircle(Brush.radialGradient(.55f to air.copy((.10f+.34f*level)*alpha),1f to Color.Transparent,center=o,radius=r*(if(fine)1.22f else 1.9f)),r*(if(fine)1.22f else 1.9f),o)
    clipPath(vessel.disk) {
        if(level<1f)ground(o,r,kind,tone,colors,turn,t,seed,Coat.ASH,fine)
        if(level>0f) {
            surface(vessel.body,vessel.skin,o,r,level,t,flood)
            clipPath(vessel.body) {
                val top=1.02f-2.2f*level
                ground(o,r,kind,tone,colors,turn,t,seed,Coat.FRESH,fine,if(flood==null || !fine)null else { y->flood.drag(y-top) })
            }
        }
        ball(o,r,light,air)
        if(level>0f)oil(o,r,level,t,vessel,flood,colors[4],flash)
        if(core>0f)drawCircle(Brush.radialGradient(0f to Deep.copy(.40f*core),.6f to Deep.copy(.26f*core),1f to Deep.copy(0f),center=o,radius=r),r,o)
    }
    if(rings)worldRing(o,r,ring,colors,tilt,false,level,t,fine)
}

/** The rings of a world: grey dust, or bands of colour that run around it. On the stage they pass below the numbers. */
private fun DrawScope.worldRing(o:Offset,r:Float,ring:Color,colors:List<Color>,tilt:Float,back:Boolean,level:Float,t:Float,fine:Boolean) {
    val flat=if(fine).56f else .32f
    rotate(if(fine)tilt*.5f else tilt,o) {
        for((k,w,m) in if(fine)fineRings else smallRings) {
            val box=Size(2*k*r,2*k*r*flat)
            val corner=o-Offset(box.width/2,box.height/2)
            val from=if(back)180f else 0f
            val style=Stroke(w*r,cap=StrokeCap.Butt)
            drawArc(lerp(ring,Color.White,m).copy(.9f),from,180f,false,corner,box,style=style)
            if(level>0f)drawArc(Brush.linearGradient(colors+colors[0],Offset(o.x+t*r*.04f,o.y),Offset(o.x+t*r*.04f+r*2.4f,o.y),TileMode.Repeated),
                from,180f,false,corner,box,alpha=level,style=style)
        }
    }
}

private val fineRings=listOf(Triple(1.55f,.030f,.55f),Triple(1.47f,.075f,.30f),Triple(1.34f,.045f,.05f),Triple(1.27f,.018f,.40f))
private val smallRings=listOf(Triple(2.15f,.2f,.45f),Triple(1.72f,.16f,.1f))

/** Everything [draw] paints, without its colour. */
internal fun DrawScope.colourless(bounds:Rect,saturation:Float=0f,draw:DrawScope.()->Unit) {
    if(saturation>=1f){ draw();return }
    drawIntoCanvas { canvas->
        canvas.saveLayer(bounds,Paint().apply { colorFilter=ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(saturation) }) })
        draw()
        canvas.restore()
    }
}

/**
 * A black hole drawn in full colour by [draw], with only [level] of it back. The colour rises through it just like through
 * a planet; above it stands what it has at [rest], from 0 for grey.
 */
internal fun DrawScope.revived(o:Offset,r:Float,level:Float,t:Float,vessel:Vessel,flood:Flood?=null,colors:List<Color> = emptyList(),flash:Float=0f,rest:Float=0f,draw:DrawScope.()->Unit) {
    val reach=r*2.4f
    if(level<1f)colourless(Rect(o,reach),rest,draw)
    if(level<=0f)return
    if(level>=1f)draw()
    else {
        surface(vessel.body,vessel.skin,o,r,level,t,flood,2.4f)
        clipPath(vessel.body) { draw() }
    }
    if(colors.isEmpty())return
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r*.98f))
    clipPath(vessel.disk) {
        fun shimmer() {
            // The corona runs through all colours, the face stays readable.
            rotate(-t*14f,o) { drawCircle(Brush.sweepGradient(colors+colors[0],o),r*.86f,o,alpha=.62f,style=Stroke(r*.24f)) }
            for(k in colors.indices) {
                val a=t*(.3f+.06f*k)+k*1.4f
                val p=o+Offset(cos(a)*r*.7f,sin(a*1.2f+k)*r*.7f)
                drawCircle(Brush.radialGradient(listOf(colors[k].copy(.5f),colors[k].copy(0f)),p,r*.55f),r*.55f,p,alpha=.7f,blendMode=BlendMode.Screen)
            }
            if(flash>0f)drawCircle(Color.White.copy(.4f*flash),r,o,blendMode=BlendMode.Screen)
        }
        if(level>=1f)shimmer() else {
            clipPath(vessel.body) { shimmer() }
            for((w,a) in listOf(.16f to .12f,.07f to .25f,.022f to .95f))drawPath(vessel.skin,Color.White.copy(a),style=Stroke(r*w,cap=StrokeCap.Round))
        }
    }
}

/** The way of a drop: in an arc from the pilot to the [crest] of the world, then down to where the colour stands. */
private fun way(from:Offset,crest:Offset,end:Offset,k:Float):Offset {
    if(k>=.62f){ val q=((k-.62f)/.38f).coerceIn(0f,1f);return crest+(end-crest)*(q*q) }
    val q=k/.62f
    val top=Offset(from.x+(crest.x-from.x)*.45f,min(from.y,crest.y)-abs(crest.x-from.x)*.42f-(crest-from).getDistance()*.14f)
    return from*((1-q)*(1-q))+top*(2*(1-q)*q)+crest*(q*q)
}

/** A drop of colour on its way: a shining head, a tail of all colours and a little splash as it dips into the world. */
internal fun DrawScope.drop(from:Offset,crest:Offset,end:Offset,p:Float,size:Float,colors:List<Color>,t:Float) {
    if(p<=0f)return
    // Growing in the pilot's hands first.
    val born=(p/.22f).coerceIn(0f,1f)
    val head=((p-.18f)/.82f).coerceIn(0f,1f)
    val tail=30
    for(i in tail downTo 1) {
        val k=head-i*.013f-(p-1f).coerceAtLeast(0f)*.0f
        if(k<=0f)continue
        val fade=(1f-i/tail.toFloat())*(if(p>1f)(2f-p) else 1f)
        val c=colors[(i/4)%colors.size]
        val at=way(from,crest,end,min(1f,k+(p-1f).coerceAtLeast(0f)))
        drawCircle(c.copy(.22f*fade),size*(1.9f*fade+.3f),at)
        drawCircle(lerp(c,Color.White,.15f).copy(fade),size*(.85f*fade+.05f),at)
    }
    if(p<=1f) {
        val at=way(from,crest,end,head)
        val s=size*born*(1f+.08f*sin(t*17f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.75f),colors[1].copy(.35f),Color.Transparent),at,s*4.2f),s*4.2f,at)
        drawCircle(Brush.sweepGradient(colors+colors[0],at),s,at)
        drawCircle(Color.White.copy(.9f),s*.42f,at-Offset(s*.25f,s*.3f))
    }
    // The crust opens for it with a ring of light.
    val dip=((head-.58f)/.26f)
    if(dip>0f && dip<1f)drawOval(Color.White.copy(.8f*(1f-dip)),crest-Offset(size*(1f+3f*dip),size*(.35f+.9f*dip)),Size(size*(2f+6f*dip),size*(.7f+1.8f*dip)),style=Stroke(size*.22f*(1f-dip)+.5f))
}
