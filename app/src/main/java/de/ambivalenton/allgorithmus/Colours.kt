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
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The heart of the game: grey worlds that fill with liquid colour. A right answer becomes a drop that flies from the
 * pilot into the planet; the colour rises, sloshes, glows and settles. The liquid is a real little surface: columns
 * on springs that pass their motion on, leaning with the phone. Every kind of world has a paint of its own: streams
 * on gas giants, glowing pools on rock, auroras on ice, a beating heart on dwarf planets.
 */

private const val TURN=(2*PI).toFloat()
/** The grey that lay down over everything. */
internal val Ash=Color(0xff868a96)
private val sky=Color(0xff4fb8ff)
private val pink=Color(0xffff5fa2)
private val sun=Color(0xffffc94a)
private val mint=Color(0xff5ef0c0)
private val coral=Color(0xffff7d4d)
private val grape=Color(0xff9d74ff)
private val ice=Color(0xff8fe9ff)
private val leaf=Color(0xff8be04e)

/** A grey place keeps the faintest breath of its colour, so its subject can still be guessed. */
internal fun ashen(tone:Color)=lerp(Ash,tone,.1f)

/** The colours a world gets back: its own first, then the whole spectrum in the mood of its kind. */
internal fun paints(kind:Stop,tone:Color):List<Color> =listOf(tone)+when(kind) {
    Stop.SMALL->listOf(coral,sun,pink,sky,mint,grape)
    Stop.BIG->listOf(sun,coral,pink,grape,sky,mint)
    Stop.ICE->listOf(ice,mint,sky,grape,pink,sun)
    Stop.DWARF->listOf(pink,sun,mint,sky,grape,coral)
    Stop.SUN->listOf(sun,pink,sky,mint,coral,grape)
}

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
    private var swing=0f

    /** Something falls into the liquid at [x] (−1 to 1). */
    fun splash(x:Float,y:Float,power:Float,colours:Int) {
        val at=((x+1f)/2f*(n-1)).toInt()
        for(d in -3..3)(at+d).let { if(it in 0 until n)v[it]+=power*2.4f*(1f-abs(d)/4f) }
        swing+=.9f*power*(if(x>0f)1f else -1f)
        repeat((10+14*power).toInt()) {
            beads+=Bead(x+(rnd.nextFloat()-.5f)*.16f,y,(rnd.nextFloat()-.5f)*1.5f,-(.7f+rnd.nextFloat()*1.7f)*(.7f+.5f*power),.018f+rnd.nextFloat()*.034f,rnd.nextInt(colours),.9f+rnd.nextFloat()*.5f)
        }
    }
    /** The world is full: drops of colour burst out of it on all sides. */
    fun burst(colours:Int) {
        for(i in v.indices)v[i]+=(rnd.nextFloat()-.5f)*2.4f
        repeat(46) {
            val a=rnd.nextFloat()*TURN
            val s=1.1f+rnd.nextFloat()*1.9f
            beads+=Bead(cos(a)*.96f,sin(a)*.96f,cos(a)*s,sin(a)*s-.8f,.022f+rnd.nextFloat()*.045f,rnd.nextInt(colours),1.1f+rnd.nextFloat()*.8f)
        }
    }
    /** A shiver, as after a wrong answer. */
    fun shake() { swing+=1.6f }

    /** Moves the liquid on to second [t]. [tilt] is the way the phone leans, [rush] how fast the level changes. */
    fun advance(t:Float,tilt:Float,rush:Float) {
        if(last.isNaN() || t<last){ last=t;return }
        var left=min(t-last,.1f)
        last=t
        while(left>0f) {
            val dt=min(left,1/120f)
            left-=dt
            swing+=((tilt-lean)*26f-swing*2.1f)*dt
            lean+=swing*dt
            for(i in 0 until n) {
                val l=h[if(i==0)1 else i-1]
                val r=h[if(i==n-1)n-2 else i+1]
                v[i]+=((l+r-2*h[i])*520f-h[i]*22f-v[i]*1.5f+rush*(rnd.nextFloat()-.5f)*9f)*dt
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
        return h[i]+(h[i+1]-h[i])*k+calm*(.030f*sin(x*3.3f+t*1.5f)+.016f*sin(x*6.1f-t*2.1f+1.3f)+.008f*sin(x*10.7f+t*3.1f))
    }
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
            f.level.animateTo(goal,spring(if(goal>=1f).8f else .52f,46f,.0008f)) {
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
        } else if(goal<from-.001f) { f.flood.shake();f.level.animateTo(goal,spring(.6f,60f)) }
    }
    return f
}
private const val STEPS=22

// ---- Paint ----------------------------------------------------------------------------------

private fun heart(c:Offset,h:Float)=Path().apply {
    moveTo(c.x,c.y+h*.9f)
    cubicTo(c.x-h*1.4f,c.y,c.x-h*.6f,c.y-h,c.x,c.y-h*.35f)
    cubicTo(c.x+h*.6f,c.y-h,c.x+h*1.4f,c.y,c.x,c.y+h*.9f)
    close()
}

/** Liquid colour over the whole disk: patches swirl and mix at their edges, then the paint of the [kind] on top. */
internal fun DrawScope.paint(o:Offset,r:Float,kind:Stop,colors:List<Color>,t:Float,seed:Int,fine:Boolean) {
    val m=colors.size
    val turn=t*.05f+seed*.13f
    val wheel=List(m+1) { i->val at=(i+turn*m).mod(m.toFloat());val k=at.toInt()%m;lerp(colors[k],colors[(k+1)%m],at-at.toInt()) }
    drawCircle(Brush.sweepGradient(wheel,o+Offset(sin(t*.31f),cos(t*.27f))*r*.3f),r*1.02f,o)
    for(k in 0 until if(fine)m else 3) {
        val a=t*(.21f+.05f*k)+k*TURN/m+seed
        val p=o+Offset(cos(a)*r*.6f,sin(a*1.19f+k)*r*.58f)
        val rr=r*(.62f+.14f*sin(t*.4f+k*1.3f))
        val c=colors[(k*3+1)%m]
        drawCircle(Brush.radialGradient(listOf(c,c.copy(.72f),c.copy(0f)),p,rr),rr,p)
    }
    if(!fine)return
    val rand=Random(seed)
    when(kind) {
        Stop.BIG->rotate(-22f+(seed%7)*6f,o) {
            // Jet streams: neighbouring bands run against each other and shear their colours.
            val loop=colors+colors[0]
            for(i in -4..4) {
                val y=o.y+i*r*.235f
                val way=(if(i%2==0)1f else -1f)*(.10f+.035f*abs(i))
                val shift=(t*way+i*.37f)*r
                val band=Path()
                val half=r*.128f
                fun edge(x:Float,side:Float)=y+side*half+r*.045f*sin(x/r*4.4f+t*way*7f+i*1.9f+side)
                val s=16
                for(j in 0..s) { val x=o.x-r*1.05f+2.1f*r*j/s;if(j==0)band.moveTo(x,edge(x,-1f)) else band.lineTo(x,edge(x,-1f)) }
                for(j in s downTo 0) { val x=o.x-r*1.05f+2.1f*r*j/s;band.lineTo(x,edge(x,1f)) }
                band.close()
                drawPath(band,Brush.linearGradient(loop,Offset(o.x+shift,0f),Offset(o.x+shift+r*2.9f,0f),TileMode.Repeated),alpha=.86f)
                val foam=Path()
                for(j in 0..s) { val x=o.x-r*1.05f+2.1f*r*j/s;if(j==0)foam.moveTo(x,edge(x,-1f)) else foam.lineTo(x,edge(x,-1f)) }
                drawPath(foam,Color.White.copy(.34f),style=Stroke(r*.018f))
            }
            // The great storm turns on the spot.
            val eye=o+Offset(r*.46f*sin(t*.07f+seed),r*.52f)
            for(k in 0..4) {
                val q=1f-k*.19f
                rotate(t*(16f+9f*k),eye) { drawOval(colors[(k+2)%m],eye-Offset(r*.25f*q,r*.17f*q),Size(r*.5f*q,r*.34f*q)) }
            }
            drawCircle(Color.White.copy(.85f),r*.035f,eye)
        }
        Stop.ICE->{
            // Auroras: curtains of light that sway and fade towards the ground.
            for(k in 0..4) {
                val c=colors[(k*2+1)%m]
                val y=o.y+r*(-.78f+.36f*k)
                val veil=Path()
                val s=20
                fun top(x:Float)=y+r*.13f*sin(x*3.1f+t*.7f+k*1.7f)+r*.05f*sin(x*7.3f-t*1.1f+k)
                for(j in 0..s) { val x=-1.05f+2.1f*j/s;val p=Offset(o.x+x*r,top(x));if(j==0)veil.moveTo(p.x,p.y) else veil.lineTo(p.x,p.y) }
                for(j in s downTo 0) { val x=-1.05f+2.1f*j/s;veil.lineTo(o.x+x*r,top(x)+r*(.36f+.1f*sin(x*5f+t*.9f+k))) }
                veil.close()
                drawPath(veil,Brush.verticalGradient(listOf(lerp(c,Color.White,.55f).copy(.85f),c.copy(.5f),c.copy(0f)),y-r*.12f,y+r*.46f))
            }
            drawOval(Color.White.copy(.82f),Offset(o.x-r*.55f,o.y-r*1.12f),Size(r*1.1f,r*.42f))
            // Frost flowers catch the light one after the other.
            for(k in 0..6) {
                val a=rand.nextFloat()*TURN
                val d=.3f+rand.nextFloat()*.55f
                val p=o+Offset(cos(a),sin(a))*r*d
                val on=max(0f,sin(t*1.1f+k*1.7f))
                for(q in 0..2)rotate(60f*q+t*6f,p) { drawLine(Color.White.copy(.8f*on),p-Offset(r*.07f,0f),p+Offset(r*.07f,0f),r*.014f,StrokeCap.Round) }
            }
        }
        Stop.DWARF->{
            // The big heart beats, and every beat sends a wave of colour across the little world.
            val c=o+Offset(r*.05f,r*.06f)
            for(k in 0..3) {
                val p=((t*.17f+k/4f)%1f)
                drawPath(heart(c,r*(.2f+1.5f*p)),colors[(k*2+1)%m].copy(.75f*(1f-p)),style=Stroke(r*(.2f-.08f*p),join=StrokeJoin.Round))
            }
            val beat=max(0f,sin(t*4.2f)).let { it*it*it }
            drawPath(heart(c,r*(.30f+.035f*beat)),Brush.verticalGradient(listOf(Color.White,lerp(colors[1],Color.White,.45f)),c.y-r*.3f,c.y+r*.3f))
        }
        else->{
            // Rivers of light run between glowing pools: the craters of the grey world, brim-full.
            val pools=List(5) { k->
                if(k<3) { val p=o+Offset((rand.nextFloat()-.5f)*r*1.1f,(rand.nextFloat()-.5f)*r*1.1f);p to r*(.14f+rand.nextFloat()*.1f) }
                else { val a=seed+k*2.2f;o+Offset(cos(a),sin(a))*r*.72f to r*(.08f+.03f*(k%2)) }
            }
            val river=Path()
            for((i,p) in pools.withIndex()) {
                val q=pools[(i+1)%pools.size].first
                val mid=(p.first+q)/2f+Offset(q.y-p.first.y,p.first.x-q.x)*(.22f*sin(t*.35f+i))
                river.moveTo(p.first.x,p.first.y);river.quadraticTo(mid.x,mid.y,q.x,q.y)
            }
            drawPath(river,Color.White.copy(.2f),style=Stroke(r*.09f,cap=StrokeCap.Round))
            drawPath(river,Color.White.copy(.5f),style=Stroke(r*.025f,cap=StrokeCap.Round))
            for((i,p) in pools.withIndex()) {
                val c=colors[(i*2+1)%m]
                val s=p.second*(1f+.05f*sin(t*1.4f+i))
                drawCircle(Brush.radialGradient(listOf(c.copy(.7f),c.copy(0f)),p.first,s*2f),s*2f,p.first)
                drawCircle(Brush.radialGradient(listOf(Color.White,lerp(c,Color.White,.35f),c),p.first+Offset(sin(t+i),cos(t*.8f+i))*s*.2f,s*1.1f),s,p.first)
                drawArc(Color.White.copy(.75f),200f,140f,false,p.first-Offset(s,s),Size(2*s,2*s),style=Stroke(s*.16f,cap=StrokeCap.Round))
            }
        }
    }
}

/** The outline of the liquid up to [level] and its [skin], the line of the surface. */
private fun surface(body:Path,skin:Path,o:Offset,r:Float,level:Float,t:Float,flood:Flood?,span:Float=1.1f) {
    val lean=flood?.lean ?: 0f
    val ca=cos(lean);val sa=sin(lean)
    // A full world is under water to the last wave, an empty one shows none.
    val base=1.02f-2.2f*level
    val quiet=min(1f,level*9f)
    val s=44
    body.rewind();skin.rewind()
    fun at(x:Float,y:Float)=Offset(o.x+(x*ca-y*sa)*r,o.y+(x*sa+y*ca)*r)
    for(i in 0..s) {
        val x=-span+2*span*i/s
        val wave=flood?.at(x,t,quiet) ?: (quiet*(.05f*sin(x*3.3f+t*1.5f)+.02f*sin(x*6.1f-t*2.1f)))
        val p=at(x,base+wave*(if(flood==null)1f else .4f+.6f*quiet))
        if(i==0){ body.moveTo(p.x,p.y);skin.moveTo(p.x,p.y) } else { body.lineTo(p.x,p.y);skin.lineTo(p.x,p.y) }
    }
    for(p in listOf(at(span,2f),at(-span,2f)))body.lineTo(p.x,p.y)
    body.close()
}

/** Light that streams out from behind a world: beams, a bloom and a ring that runs outwards as [bloom] goes 0 to 1. */
internal fun DrawScope.radiance(o:Offset,r:Float,colors:List<Color>,t:Float,flash:Float,bloom:Float,level:Float) {
    val c=colors[0]
    val rest=.12f+.24f*level
    drawCircle(Brush.radialGradient(.5f to colors[1].copy(rest+.32f*flash),.72f to colors[3%colors.size].copy((rest+.3f*flash)*.5f),1f to Color.Transparent,center=o,radius=r*1.75f),r*1.75f,o)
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
internal class Vessel { val body=Path();val skin=Path();val disk=Path() }

/**
 * A world with [level] of its colour back. Below the surface the paint of its kind flows, above it lies the grey.
 * [core] darkens the middle for numbers to stand on.
 */
internal fun DrawScope.world(o:Offset,r:Float,kind:Stop,tone:Color,light:Offset,rings:Boolean,spin:Float,seed:Int,level:Float,t:Float,
    vessel:Vessel,flood:Flood?=null,colors:List<Color> = paints(kind,tone),flash:Float=0f,core:Float=0f,alpha:Float=1f) {
    val fine=r>26.dp.toPx()
    val grey=ashen(tone)
    val tilt=-22f+(seed%7)*6f
    val ring=if(level>=1f)tone else lerp(grey,tone,level*.7f)
    if(rings)worldRing(o,r,ring,colors,tilt,true,level,t,fine)
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r))
    if(!fine && level>0f)drawCircle(Brush.radialGradient(.4f to tone.copy(.5f*level),.65f to colors[2].copy(.2f*level),1f to Color.Transparent,center=o,radius=r*2.3f),r*2.3f,o)
    if(level<1f)planet(o,r,kind,grey,light,false,spin,seed,alpha,halo=!fine)
    if(level>0f) {
        surface(vessel.body,vessel.skin,o,r,level,t,flood)
        clipPath(vessel.disk) {
            clipPath(vessel.body) {
                if(fine)paint(o,r,kind,colors,t,seed,true) else {
                    // Small on the map: the world itself in its colour, with the spectrum gliding over it.
                    planet(o,r,kind,tone,light,false,spin,seed,halo=false)
                    val wheel=colors+colors[0]
                    rotate(t*9f,o) { drawCircle(Brush.sweepGradient(wheel,o),r*1.02f,o,alpha=.5f) }
                }
                // Depth: the night side and the bottom of the glass are darker, the light side catches the sun.
                drawCircle(Brush.radialGradient(.5f to Color.Transparent,1f to Deep.copy(.5f),center=o+light*r*.36f,radius=r*1.36f),r*1.02f,o)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(.34f),Color.Transparent),o+light*r*.62f,r*.75f),r*1.02f,o)
                if(fine)for(i in 0 until 7) {
                    // Bubbles rise and burst at the surface.
                    val life=(t*(.10f+.035f*(i%3))+i*.37f).let { it-it.toInt() }
                    val x=o.x+r*(.74f*sin(i*2.4f+1f)+.04f*sin(t*1.9f+i))
                    val top=o.y+r*(1.02f-2.2f*level)
                    drawCircle(Color.White.copy(.5f),r*(.02f+.012f*(i%3))*sin(PI.toFloat()*life),Offset(x,o.y+r-(o.y+r-max(top,o.y-r))*life))
                }
                if(fine)for(i in 0 until 9) {
                    val on=(sin(t*(1.1f+i*.13f)+i*2.3f)-.35f).coerceAtLeast(0f)*1.5f
                    if(on>0f)star(o+Offset(cos(i*2.4f+t*.05f)*r*.78f,sin(i*1.7f+t*.04f)*r*.78f),r*.075f*on,Color.White.copy(.95f))
                }
                if(flash>0f)drawCircle(Brush.radialGradient(listOf(Color.White.copy(.8f*flash),Color.White.copy(.18f*flash),Color.Transparent),
                    Offset(o.x+r*.18f,o.y+r*(1.02f-2.2f*level)),r*1.5f),r*1.5f,o,blendMode=BlendMode.Screen)
            }
            // The surface itself shines: light gathers where the colour ends and the grey begins.
            if(level<1f)for((w,a) in listOf(.16f to .10f,.08f to .2f,.024f to .95f))
                drawPath(vessel.skin,Color.White.copy(min(1f,a*(1f+1.4f*flash))),style=Stroke(r*w,cap=StrokeCap.Round))
            if(core>0f)drawCircle(Brush.radialGradient(0f to Deep.copy(.46f*core),.4f to Deep.copy(.36f*core),.8f to Deep.copy(0f),center=o,radius=r),r,o)
        }
        if(fine) {
            val rim=Brush.sweepGradient(List(colors.size+1) { colors[it%colors.size] },o)
            clipPath(vessel.body) {
                drawCircle(rim,r,o,style=Stroke(r*.05f))
                drawCircle(Color.White.copy(.45f),r*.985f,o,style=Stroke(r*.014f))
            }
            drawOval(Color.White.copy(.75f),o+light*r*.8f-Offset(r*.13f,r*.07f),Size(r*.26f,r*.14f))
        } else drawOval(Color.White.copy(.8f*alpha),o+light*r*.5f-Offset(r*.2f,r*.12f),Size(r*.4f,r*.24f))
    } else if(core>0f)drawCircle(Brush.radialGradient(0f to Deep.copy(.62f*core),.55f to Deep.copy(.5f*core),1f to Deep.copy(0f),center=o,radius=r),r,o)
    if(rings)worldRing(o,r,ring,colors,tilt,false,level,t,fine)
}

/** The rings of a world: grey dust, or bands of colour that run around it. On the stage they pass below the numbers. */
private fun DrawScope.worldRing(o:Offset,r:Float,ring:Color,colors:List<Color>,tilt:Float,back:Boolean,level:Float,t:Float,fine:Boolean) {
    val flat=if(fine).56f else .32f
    rotate(if(fine)tilt*.5f else tilt,o) {
        for((k,w,m) in listOf(Triple(if(fine)1.5f else 2.15f,if(fine).075f else .2f,.45f),Triple(if(fine)1.34f else 1.72f,if(fine).05f else .16f,.1f))) {
            val box=Size(2*k*r,2*k*r*flat)
            val corner=o-Offset(box.width/2,box.height/2)
            val from=if(back)180f else 0f
            val style=Stroke(w*r,cap=StrokeCap.Butt)
            drawArc(lerp(ring,Color.White,m).copy(.9f),from,180f,false,corner,box,style=style)
            if(level>0f)drawArc(Brush.linearGradient(colors+colors[0],Offset(o.x+t*r*.12f,o.y),Offset(o.x+t*r*.12f+r*2.4f,o.y),TileMode.Repeated),
                from,180f,false,corner,box,alpha=level,style=style)
        }
    }
}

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
 * Any figure of the sky that is drawn in full colour by [draw], with only [level] of it back: a star with its face or a
 * black hole. The colour rises through it just like through a planet.
 */
internal fun DrawScope.revived(o:Offset,r:Float,level:Float,t:Float,vessel:Vessel,flood:Flood?=null,colors:List<Color> = emptyList(),flash:Float=0f,draw:DrawScope.()->Unit) {
    val reach=r*2.4f
    if(level<1f)colourless(Rect(o,reach),draw=draw)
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
