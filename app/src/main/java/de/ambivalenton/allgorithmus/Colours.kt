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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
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
 * Under the colour as under the ash lies the same ground (Globes.kt), and a gas giant streams.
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

/** The moving surface of the colour in one world. All lengths are shares of its radius, y points down. */
internal class Flood {
    private val n=41
    private val h=FloatArray(n)
    private val v=FloatArray(n)
    /** What has been thrown up and is on its way back. */
    val spray=Spray()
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
        spray.crown(x,y,power,colours)
    }
    /** The world is full: its skin rises in tongues of colour on all sides, which tear into drops and fall home. */
    fun burst(colours:Int) {
        for(i in v.indices)v[i]+=(rnd.nextFloat()-.5f)*1.2f
        spray.erupt(colours)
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
            spray.advance(dt)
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
    /** The liquid in the air above a world that has [level] of its colour back. */
    fun DrawScope.beads(o:Offset,r:Float,colors:List<Color>,level:Float,t:Float) {
        spray.crest=1.02f-2.2f*level+at(.18f,t)
        with(spray) { spray(o,r,colors,t) }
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
                    // Every drop that comes home is felt, like rain that is easing off.
                    launch {
                        var felt=f.flood.spray.landed
                        repeat(70) {
                            delay(48)
                            val now=f.flood.spray.landed
                            if(now>felt)fx.tick((.10f+.05f*(now-felt)).coerceAtMost(.28f))
                            felt=now
                        }
                    }
                }
            }
        } else if(goal<from-.001f) { f.flood.shake();f.level.animateTo(goal,spring(.9f,26f)) }
    }
    return f
}
private const val STEPS=22

// ---- Paint ----------------------------------------------------------------------------------

/** How far the winds of a giant carry each latitude in one breath. Around the great storm they pass on both sides, so it stays and turns. */
private fun wind(lat:Float)=sin((lat-STORM_LAT)*7.6f)*.30f*cos(lat)
private const val GUST=9f
/** The ground of a world in its colours or as ash. [spin] in radians. */
private fun DrawScope.ground(o:Offset,r:Float,kind:Stop,tone:Color,spin:Float,t:Float,seed:Int,coat:Coat,fine:Boolean,drag:((Float)->Float)?=null) {
    val ground=groundOf(kind,tone,seed)
    val map=Globes.of(ground,tone,seed,fine,coat)
    if(map==null) { drawCircle(if(coat==Coat.FRESH)tone else ashen(tone),r,o);return }
    // A dwarf with a heart only sways, so that the heart never turns away.
    val heart=ground==Ground.HEART
    val lean=leanOf(seed)*(if(heart).4f else 1f)
    if(kind==Stop.BIG && fine) {
        // The bands stream past each other for ever: two pictures are drawn out by the wind, and one takes over while the other begins again.
        for(k in 0..1) {
            val p=(t/GUST+.5f*k).mod(1f)
            globe(map,o,r,spin*.6f+seed,lean,if(k==0)1f else 1f-abs(2f*((t/GUST).mod(1f))-1f).let { 1f-it },drag) { (p-.5f)*wind(it) }
        }
        return
    }
    globe(map,o,r,if(heart).32f*sin(spin*.9f) else spin+seed,lean,1f,drag)
}
/** How far the axis of a world leans over. */
private fun leanOf(seed:Int)=-.38f+(seed%7)*.105f

/** The weather of a rocky world: banks of cloud that run ahead of the ground. */
private fun DrawScope.weather(o:Offset,r:Float,tone:Color,spin:Float,t:Float,seed:Int,drag:((Float)->Float)?) {
    val at=spin+t*.014f+seed*1.7f;val lean=leanOf(seed)
    Globes.clouds(seed,tone)?.let { globe(it,o,r,at,lean,1f,drag) }
}
/** On the night side of a world that has its colour back the lamps are lit again. */
private fun DrawScope.lamps(o:Offset,r:Float,light:Offset,spin:Float,seed:Int,power:Float) {
    val map=Globes.lights(seed) ?: return
    val box=Rect(o,r*1.02f)
    drawIntoCanvas { it.saveLayer(box,Paint()) }
    globe(map,o,r,spin+seed,leanOf(seed),power)
    drawRect(Brush.radialGradient(.48f to Color.Transparent,.72f to Color.Black,center=o+light*r*.46f,radius=r*1.50f),box.topLeft,box.size,blendMode=BlendMode.DstIn)
    drawIntoCanvas { it.restore() }
}
/** Curtains of light that stand in a ring around the pole: the far side rises over the edge, the near one hangs above the ground. */
private fun DrawScope.aurora(o:Offset,r:Float,tone:Color,t:Float,seed:Int,power:Float) {
    val map=Globes.aurora(tone) ?: return
    val lean=leanOf(seed)*.9f
    val up=Offset(sin(lean),-cos(lean));val side=Offset(cos(lean),sin(lean))
    for(k in 0..1) {
        val far=k==0
        hang(map,power*(if(far).95f else .80f)*(.85f+.15f*sin(t*.7f+k))) { p,foot->
            val a=(if(far)PI.toFloat() else 0f)+PI.toFloat()*p
            val sway=1f+.05f*sin(a*3f+t*.35f)+.025f*sin(a*7f-t*.6f)
            val x=.50f*cos(a)*sway;val y=.80f-.135f*sin(a)*sway
            val high=if(foot)0f else .30f+.05f*sin(a*4f+t*.5f)
            // Rays point away from the middle of the world.
            o+(side*x+up*y)*(r*(1f+high*(if(far)1f else .75f)))
        }
    }
}
/** Now and then lightning lights up a cloud from inside on the night side of a giant. */
private fun DrawScope.lightning(o:Offset,r:Float,light:Offset,t:Float,seed:Int,power:Float) {
    for(k in 0..1) {
        val lap=(t/(2.3f+k)).toInt();val p=(t/(2.3f+k)).mod(1f)*(2.3f+k)
        if(p>.42f)continue
        val on=power*exp(-p*9f)*(.55f+.45f*sin(p*70f))
        val a=((lap*37+seed*11+k*53)%100)/100f-.5f
        val dir=light*-1f/light.getDistance().coerceAtLeast(.01f)
        val at=o+Offset(dir.x*cos(a*2f)-dir.y*sin(a*2f),dir.x*sin(a*2f)+dir.y*cos(a*2f))*(r*(.62f+.2f*((lap*17+seed)%10)/10f))
        drawCircle(Brush.radialGradient(0f to Color.White.copy(.9f*on.coerceIn(0f,1f)),.25f to Color(0xffcfe0ff).copy(.45f*on.coerceIn(0f,1f)),1f to Color.Transparent,center=at,radius=r*.26f),r*.26f,at,blendMode=BlendMode.Screen)
    }
}
/** Fountains of ice that rise from the south of a frozen world and hang above it as a veil. */
private fun DrawScope.geysers(o:Offset,r:Float,color:Color,t:Float,seed:Int,power:Float) {
    val lean=leanOf(seed)+PI.toFloat()/2
    for(i in 0..5) {
        val a=lean+(i-2.5f)*.085f+.02f*sin(t*.3f+i)
        val on=power*(.30f+.70f*(.5f+.5f*sin(t*(.5f+.11f*i)+i*2.1f)))
        val foot=o+Offset(cos(a),sin(a))*(r*.975f);val tall=r*(.16f+.20f*on)
        // A thin jet that widens into a veil. Two soft clouds of light, stretched along the way up.
        rotate(a*180f/PI.toFloat(),foot) {
            scale(1f,.11f,foot) { drawCircle(Brush.radialGradient(0f to Color.White.copy(.85f*on),1f to Color.Transparent,center=foot,radius=tall),tall,foot,blendMode=BlendMode.Screen) }
            val top=foot+Offset(tall*.62f,0f)
            scale(1f,.52f,top) { drawCircle(Brush.radialGradient(0f to lerp(color,Color.White,.6f).copy(.30f*on),1f to Color.Transparent,center=top,radius=tall*.72f),tall*.72f,top,blendMode=BlendMode.Screen) }
        }
    }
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
    drawCircle(Brush.radialGradient(.40f to Color.Transparent,.72f to Deep.copy(.46f),1f to Deep.copy(.93f),center=o+light*r*.46f,radius=r*1.50f),r*1.02f,o)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(.26f),Color.White.copy(.07f),Color.Transparent),o+light*r*.52f,r*.72f),r*1.02f,o)
    drawCircle(Brush.radialGradient(.80f to Color.Transparent,.93f to air.copy(.12f),1f to air.copy(.38f),center=o,radius=r),r*1.01f,o)
    // On the side of the sun the air itself shines, thinnest at the very edge.
    val lit=o-light*r*.085f
    drawCircle(Brush.radialGradient(.86f to Color.Transparent,.95f to lerp(air,Color.White,.35f).copy(.26f),1f to Color.White.copy(.55f),center=lit,radius=r*1.085f),r*1.01f,o)
}

/** Light that streams out from behind a world: beams, a bloom and a ring that runs outwards as [bloom] goes 0 to 1. */
internal fun DrawScope.radiance(o:Offset,r:Float,colors:List<Color>,t:Float,flash:Float,bloom:Float,level:Float) {
    val c=colors[0]
    val rest=.12f+.24f*level
    drawCircle(Brush.radialGradient(.5f to colors[1].copy(rest+.32f*flash),.72f to colors[2].copy((rest+.3f*flash)*.5f),1f to Color.Transparent,center=o,radius=r*1.75f),r*1.75f,o)
    val open=if(bloom>0f && bloom<1f)sin(PI.toFloat()*min(1f,bloom*1.15f).coerceIn(0f,1f)).coerceAtLeast(0f) else 0f
    val beam=max(flash*.55f,open)
    if(beam>.01f)for(i in 0 until 14) {
        val a=i*TURN/14+t*.10f+.16f*sin(t*.5f+i*2.3f)
        val wide=.10f+.06f*(.5f+.5f*sin(t*1.1f+i*2.1f))
        val long=r*(1.4f+(.5f+.55f*open)*(.6f+.4f*sin(i*2.7f+t*.8f)))
        shaft(o,a,wide,r*.9f,long,lerp(colors[i%colors.size],Color.White,.35f),.62f*beam)
    }
    if(bloom>0f && bloom<1f) {
        val p=1f-(1f-bloom)*(1f-bloom)
        shock(o,r*(1f+1.25f*p),r*(.16f+.30f*p),lerp(colors[1],Color.White,.25f),(1f-bloom)*.5f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.7f*(1f-bloom)),c.copy(.3f*(1f-bloom)),Color.Transparent),o,r*2f),r*2f,o)
    }
}

/** One beam of light that leaves a world [from] its middle and reaches [to]: a cloud drawn out along the way, so it has no edge anywhere. */
internal fun DrawScope.shaft(o:Offset,a:Float,wide:Float,from:Float,to:Float,color:Color,power:Float) {
    val foot=o+Offset(cos(a),sin(a))*from
    val long=to-from
    if(long<1f)return
    withTransform({ rotate(a*180f/PI.toFloat(),foot);scale(1f,(wide*to*.95f/long).coerceAtMost(1f),foot) }) {
        drawCircle(Brush.radialGradient(0f to color.copy(.85f*power),.35f to color.copy(.42f*power),.7f to color.copy(.11f*power),1f to color.copy(0f),center=foot,radius=long),long,foot,blendMode=Molten.light)
    }
}
/** A wave of light that runs outwards: bright at its front, drawn out behind it, without any line. */
internal fun DrawScope.shock(o:Offset,at:Float,deep:Float,color:Color,power:Float) {
    val far=at+deep*.9f
    fun stop(k:Float)=((at+deep*k)/far).coerceIn(0f,1f)
    drawCircle(Brush.radialGradient(stop(-1f) to color.copy(0f),stop(-.45f) to color.copy(.10f*power),stop(-.1f) to color.copy(.30f*power),stop(.1f) to color.copy(.30f*power),stop(.45f) to color.copy(.09f*power),1f to color.copy(0f),center=o,radius=far),far,o,blendMode=Molten.light)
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
    // The sky plays only over a world that has nearly all of its colour back.
    val alive=((level-.55f)/.45f).coerceIn(0f,1f).let { it*it }*alpha
    if(fine && alive>.01f && kind==Stop.ICE)geysers(o,r,colors[4],t,seed,alive)
    if(rings)worldRing(o,r,ring,colors,tilt,true,level,t,fine,seed,light)
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r))
    // The air around it.
    val air=lerp(Color(0xffaab0c2),colors[1],level)
    drawCircle(Brush.radialGradient(.55f to air.copy((.10f+.34f*level)*alpha),1f to Color.Transparent,center=o,radius=r*(if(fine)1.22f else 1.9f)),r*(if(fine)1.22f else 1.9f),o)
    clipPath(vessel.disk) {
        if(level<1f)ground(o,r,kind,tone,turn,t,seed,Coat.ASH,fine)
        if(level>0f) {
            surface(vessel.body,vessel.skin,o,r,level,t,flood)
            clipPath(vessel.body) {
                val top=1.02f-2.2f*level
                val drag:((Float)->Float)?=if(flood==null || !fine)null else { y->flood.drag(y-top) }
                ground(o,r,kind,tone,turn,t,seed,Coat.FRESH,fine,drag)
                // With the colour the weather comes back.
                if(fine && kind==Stop.SMALL)weather(o,r,tone,turn,t,seed,drag)
            }
        }
        if(rings && fine)rotate(tilt*.5f,o) {
            // The rings throw a thin shadow on the ground below them.
            val c=o+Offset(0f,r*.115f)
            for((k,w) in listOf(1.47f to .085f,1.32f to .05f))drawArc(Deep.copy(.42f),0f,180f,false,c-Offset(k*r,k*r*.56f),Size(2*k*r,2*k*r*.56f),style=Stroke(w*r))
        }
        ball(o,r,light,air)
        if(fine && level>.35f)clipPath(vessel.body) {
            val power=((level-.35f)/.4f).coerceIn(0f,1f)
            if(kind==Stop.SMALL)lamps(o,r,light,turn,seed,power) else if(kind==Stop.BIG)lightning(o,r,light,t,seed,power)
        }
        if(level>0f)oil(o,r,level,t,vessel,flood,colors[4],flash)
        if(core>0f)drawCircle(Brush.radialGradient(0f to Deep.copy(.40f*core),.6f to Deep.copy(.26f*core),1f to Deep.copy(0f),center=o,radius=r),r,o)
    }
    if(fine && alive>.01f && (kind==Stop.BIG || kind==Stop.ICE))aurora(o,r,tone,t,seed,alive)
    if(rings)worldRing(o,r,ring,colors,tilt,false,level,t,fine,seed,light)
}

/** The rings of a world: hundreds of fine tracks with gaps between them, grey dust or bands of colour. The world throws its shadow on them. */
private fun DrawScope.worldRing(o:Offset,r:Float,ring:Color,colors:List<Color>,tilt:Float,back:Boolean,level:Float,t:Float,fine:Boolean,seed:Int,light:Offset) {
    val from=if(back)180f else 0f
    if(!fine) {
        rotate(tilt,o) { for((k,w,m) in smallRings) {
            val box=Size(2*k*r,2*k*r*.32f)
            drawArc(if(level>0f)lerp(lerp(ring,Color.White,m),colors[if(m>.3f)4 else 0],level*.7f) else lerp(ring,Color.White,m).copy(.9f),from,180f,false,o-Offset(box.width/2,box.height/2),box,style=Stroke(w*r))
        } }
        return
    }
    rotate(tilt*.5f,o) { scale(1f,.56f,o) {
        val mid=(RING_IN+RING_OUT)/2*r;val box=Size(2*mid,2*mid);val corner=o-Offset(mid,mid)
        val style=Stroke((RING_OUT-RING_IN)*r)
        fun lay(brush:Brush,alpha:Float=1f)=drawArc(brush,from,180f,false,corner,box,alpha=alpha,style=style)
        if(level<1f)lay(tracks(o,r,listOf(ring),seed))
        if(level>0f)lay(tracks(o,r,colors,seed),level)
        // Boulders of ice twinkle in them as they go round.
        for(i in 0 until 40) {
            val a=(i*2.399f+t*(.10f+.05f*((i*.37f)%1f))).mod(TURN)
            if((a>PI.toFloat())!=back)continue
            val d=r*(RING_IN+.03f+(RING_OUT-RING_IN-.06f)*((i*.618f)%1f))
            val on=(.5f+.5f*sin(t*2f+i*1.9f)).let { it*it }
            drawCircle(Color.White.copy(.75f*on*(.3f+.7f*level)),r*.009f,o+Offset(cos(a)*d,sin(a)*d))
        }
        if(back) {
            // Behind the world, away from the light, they lie in its shadow.
            val side=if(light.x<=0f)1f else -1f
            val at=o+Offset(side*r*.78f,-r*1.15f)
            drawArc(Brush.radialGradient(.45f to Deep.copy(.86f),1f to Color.Transparent,center=at,radius=r*.72f),from,180f,false,corner,box,style=style)
        }
    } }
}
private const val RING_IN=1.24f
private const val RING_OUT=1.62f
/** The tracks from the inside out, their light and their gaps drawn by the seed. */
private fun tracks(o:Offset,r:Float,colors:List<Color>,seed:Int):Brush {
    val n=46
    val stops=Array(n+1) { i->
        val k=i/n.toFloat()
        val wave=.5f+.28f*sin(k*31f+seed)+.22f*sin(k*83f+seed*2.3f)
        // One wide gap and a narrow one, soft ends.
        val gap=min(1f,min(abs(k-.68f)*16f,abs(k-.31f)*34f).let { it*it })
        val end=min(1f,min(k*9f,(1f-k)*14f))
        val c=if(colors.size==1)lerp(colors[0],Color.White,.10f+.40f*wave) else lerp(colors[(k*colors.size*1.6f).toInt()%colors.size],colors[4],.20f+.45f*wave)
        ((RING_IN+(RING_OUT-RING_IN)*k)/RING_OUT) to c.copy((.28f+.68f*wave)*gap*end)
    }
    return Brush.radialGradient(*stops,center=o,radius=RING_OUT*r)
}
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

/** A drop of colour on its way: a trembling head that draws a strand of all colours behind it, and a little splash as it dips into the world. */
internal fun DrawScope.drop(from:Offset,crest:Offset,end:Offset,p:Float,size:Float,colors:List<Color>,t:Float) {
    if(p<=0f)return
    // Growing in the pilot's hands first.
    val born=(p/.22f).coerceIn(0f,1f)
    val head=((p-.18f)/.82f).coerceIn(0f,1f)
    val late=(p-1f).coerceIn(0f,1f)
    val at=way(from,crest,end,head)
    if(p<=1f) {
        val s=size*born*4.6f
        drawCircle(Brush.radialGradient(0f to Color.White.copy(.55f),.3f to lucid(colors[1]).copy(.32f),1f to Color.Transparent,center=at,radius=s),s,at,blendMode=Molten.light)
    }
    val set=Molten.drops
    set.clear()
    val tail=15
    for(i in tail downTo 1) {
        val k=head-i*.017f
        if(k<=0f)continue
        val thin=1f-i/(tail+1f)
        // The strand necks where it is about to tear.
        val neck=1f+.24f*sin(i*1.9f-t*9f)*(1f-thin)
        set.add(way(from,crest,end,min(1f,k+late)),size*(.16f+.74f*thin*thin)*neck*(1f-late),lucid(colors[(i/3+1)%colors.size]))
    }
    if(p<=1f) {
        // Two halves that swing against each other: the drop is never quite round.
        val sway=Offset(cos(t*13f),sin(t*13f))*(size*.20f*born)
        set.add(at+sway,size*born*.90f,lucid(colors[0]))
        set.add(at-sway,size*born*.90f,lucid(colors[1]))
    }
    molten(set,glow=.8f)
    // The crust opens for it with a ring of light.
    val dip=((head-.58f)/.26f)
    if(dip>0f && dip<1f)drawOval(Color.White.copy(.8f*(1f-dip)),crest-Offset(size*(1f+3f*dip),size*(.35f+.9f*dip)),Size(size*(2f+6f*dip),size*(.7f+1.8f*dip)),style=Stroke(size*.22f*(1f-dip)+.5f))
}
