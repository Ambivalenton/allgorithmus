package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

/** The end of a landing: the points climb once more, and when they pass the goal the world throws its colours into the sky. */
@Stable internal class Tally(done:Boolean) {
    /** How much of the points has been counted, 0..1. */
    val count=Animatable(if(done)1f else 0f)
    val hop=Animatable(0f)
    /** The light behind the world, 0..1. It only rises for a win. */
    val light=Animatable(if(done)1f else 0f)
    var cheering by mutableStateOf(done)
    /** When the cheering began on the shared clock. */
    var since=Float.NaN
}

@Composable internal fun rememberTally(key:String,won:Boolean):Tally {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    // After a turn of the phone nothing is counted again.
    var told by rememberSaveable(key) { mutableStateOf(false) }
    val tally=remember(key) { Tally(calm || told) }
    LaunchedEffect(tally,calm) {
        if(calm || told) { tally.count.snapTo(1f);tally.light.snapTo(1f);tally.cheering=true;told=true;return@LaunchedEffect }
        delay(650)
        tally.count.animateTo(1f,tween(1350,easing=FastOutSlowInEasing))
        told=true
        tally.cheering=true
        if(!won)return@LaunchedEffect
        fx.cue(Cue.SOLVED,haptic=false)
        coroutineScope {
            launch { tally.hop.animateTo(1f,tween(260,easing=FastOutSlowInEasing));tally.hop.animateTo(0f,spring(.34f,200f)) }
            // The first shells are felt as they open.
            launch {
                var last=0f
                for(k in 0..7) {
                    val at=shellAt(k)+RISE
                    delay(((at-last)*1000).toLong());last=at
                    fx.tick(if(k==GRAND)1f else .5f-.04f*k,heavy=k==GRAND)
                }
            }
            tally.light.animateTo(1f,tween(900,easing=LinearOutSlowInEasing))
        }
    }
    return tally
}

/** Lines that rise into place one after the other. They can be read and tapped from the start. */
@Composable internal fun Rising(order:Int,content:@Composable ()->Unit) {
    val calm=LocalCalm.current
    var told by rememberSaveable { mutableStateOf(false) }
    val rise=remember { Animatable(if(calm || told)1f else 0f) }
    LaunchedEffect(Unit) { if(!calm && !told)delay(420L+130L*order);told=true;rise.animateTo(1f,spring(.72f,210f)) }
    Box(Modifier.graphicsLayer { alpha=rise.value.coerceIn(0f,1f);translationY=(1f-rise.value)*18.dp.toPx() },propagateMinConstraints=true) { content() }
}

/**
 * The sky behind a world that has just been won: soft beams that turn slowly, a wave of light, and a firework of its
 * own liquid paint. [light] fades it in, [age] is the time since the goal was passed. With reduced motion only the
 * still beams remain.
 */
internal fun DrawScope.triumph(o:Offset,r:Float,colors:List<Color>,light:Float,age:Float,t:Float,seed:Int,calm:Boolean) {
    if(light<=0f)return
    val far=r*2.9f
    val beams=11
    for(i in 0 until beams) {
        val a=i*TURN/beams+t*.045f+.09f*sin(t*.31f+i*1.9f)
        val half=.12f+.06f*(.5f+.5f*sin(t*.43f+i*2.3f))
        val reach=far*(.72f+.28f*sin(i*2.7f+1f).absoluteValue)*(.55f+.45f*light)
        shaft(o,a,half,r*.9f,reach,lerp(colors[i%colors.size],Color.White,.25f),(if(calm)1f else .62f)*light)
    }
    if(calm || age<0f)return
    if(age<1.8f) {
        val x=age/1.8f
        val p=1f-(1f-x)*(1f-x)
        shock(o,r*(1f+2f*p),r*(.2f+.5f*p),lerp(colors[1],Color.White,.3f),(1f-x)*.8f)
    }
    shells(age) { k,x->shell(shellOf(k,seed,colors.size),o,r,colors,x,t) }
}

/** The light of the firework on the world below it, drawn over the world. */
internal fun DrawScope.fireLight(o:Offset,r:Float,colors:List<Color>,age:Float,seed:Int) {
    if(age<0f)return
    shells(age) { k,x->
        val y=x-RISE
        if(y>0f) {
            val s=shellOf(k,seed,colors.size)
            val on=exp(-3.2f*y)*min(1f,y*30f)*s.size
            if(on>.02f) {
                val way=s.at/s.at.getDistance().coerceAtLeast(.1f)
                val from=o+way*r*.96f
                val c=lerp(vivid(colors,s.first),Color.White,.25f)
                // It only touches the side that faces the shell, and never leaves the ball.
                clipPath(Path().apply { addOval(Rect(o,r)) }) {
                    drawCircle(Brush.radialGradient(0f to c.copy(.62f*on),.45f to c.copy(.22f*on),1f to c.copy(0f),center=from,radius=r*1.25f),r*1.25f,from,blendMode=Molten.light)
                }
            }
        }
    }
}

// ---- Firework -------------------------------------------------------------------------------

/** How long a shell climbs and how long its drops live after that, in seconds. */
private const val RISE=.62f
private const val LIVE=2.2f
/** The big one that ends the opening. */
private const val GRAND=4
private val opening=floatArrayOf(0f,.34f,.80f,1.12f,1.75f)
/** When shell [k] leaves the world: a quick opening with the big one at its end, a pause to marvel, then one after the other. */
private fun shellAt(k:Int)=if(k<opening.size)opening[k] else 3.7f+(k-opening.size)*1.15f
private inline fun shells(age:Float,each:(Int,Float)->Unit) {
    var k=if(age<8f)0 else ((age-3.7f)/1.15f).toInt()+opening.size-4
    while(shellAt(k)<=age) { val x=age-shellAt(k);if(x<RISE+LIVE)each(k,x);k++ }
}

/** The ways a shell can open: a full ball, a tilted ring around a core, a willow that hangs down, and a ball within a ball. */
private enum class Bloom { BALL, RING, WILLOW, DOUBLE }
/** One shell. [at] is where it opens, in radii of the world from its middle. */
private class Shell(val at:Offset,val size:Float,val bloom:Bloom,val first:Int,val second:Int,val gold:Boolean,val seed:Int)
private fun shellOf(k:Int,seed:Int,colours:Int):Shell {
    val rnd=Random(seed*131+k*17)
    if(k==GRAND)return Shell(Offset(-.10f,-1.42f),1.5f,Bloom.DOUBLE,rnd.nextInt(colours),4%colours,true,seed+k)
    val side=if(k%2==0)-1f else 1f
    // Beside the world only its upper half has room for a whole flower.
    val at=Offset(side*(.62f+.62f*rnd.nextFloat()),-(.95f+.62f*rnd.nextFloat()))
    val first=rnd.nextInt(colours)
    return Shell(at,1.0f+.25f*rnd.nextFloat(),Bloom.entries[(k+seed)%Bloom.entries.size],first,(first+1+rnd.nextInt(colours-1))%colours,k%2==1,seed*7+k)
}

/** A shell at [x] seconds: a drop climbs, trembles, and bursts into strands of liquid light that part, bend and go out glittering. */
private fun DrawScope.shell(s:Shell,o:Offset,r:Float,colors:List<Color>,x:Float,t:Float) {
    val at=o+s.at*r
    val one=vivid(colors,s.first);val two=if(s.gold)Gold else vivid(colors,s.second)
    val set=Molten.drops
    if(x<RISE) {
        // It leaves behind the edge of the world and slows down as it rises.
        val from=o+s.at/s.at.getDistance()*r*.82f
        val bend=Offset(-(at-from).y,(at-from).x)*(.10f*sin(s.seed*1.7f))
        fun spot(y:Float):Offset { val p=(y/RISE).coerceIn(0f,1f);val e=1f-(1f-p)*(1f-p);return from+(at-from)*e+bend*sin(PI.toFloat()*e) }
        set.clear()
        val fade=min(1f,(RISE-x)*9f)
        for(i in 9 downTo 0) {
            val y=x-i*.020f
            if(y<=0f)continue
            val thin=1f-i/10f
            set.add(spot(y),r*s.size*(.008f+.038f*thin*thin)*(1f+.16f*sin(i*1.7f-t*23f)),lerp(two,one,thin))
        }
        val p=spot(x)
        drawCircle(Brush.radialGradient(0f to Color.White.copy(.5f),.3f to one.copy(.28f),1f to one.copy(0f),center=p,radius=r*.26f),r*.26f,p,blendMode=Molten.light)
        val rnd=Random(s.seed)
        repeat(12) { i->
            val y=x-rnd.nextFloat()*.34f
            val side=rnd.nextFloat()-.5f
            if(y>0f) { val q=(x-y)/.34f;drawCircle(lerp(Gold,Color.White,.4f).copy((1f-q)*(.5f+.5f*sin(t*31f+i*2f))),r*.009f,spot(y)+Offset(side*r*.10f*q,r*.12f*q*q),blendMode=Molten.light) }
        }
        molten(set,power=fade.coerceAtLeast(.3f))
        return
    }
    val y=x-RISE
    val life=(y/LIVE).coerceIn(0f,1f)
    val rnd=Random(s.seed)
    val willow=s.bloom==Bloom.WILLOW
    val grand=s.size>1.3f
    val count=if(grand)24 else when(s.bloom) { Bloom.BALL->17;Bloom.RING->19;Bloom.WILLOW->15;Bloom.DOUBLE->20 }
    val slow=if(willow)2.1f else 3.0f
    val fall=r*(if(willow).40f else .24f)
    val turn=rnd.nextFloat()*TURN
    val tip=(rnd.nextFloat()-.5f)*1.2f
    val dim=(1f-life).pow(.8f)
    // It opens white hot and cools down to its own paint.
    val hot=exp(-3.6f*y)
    fun spot(dir:Offset,wide:Float,z:Float)=at+dir*(wide*(1f-exp(-slow*z)))+Offset(0f,fall*z*z)
    /** The light a drop draws behind it: it narrows to nothing and grows longer while the drop still flies fast. */
    fun trail(dir:Offset,wide:Float,long:Float,w:Float,c:Color,power:Float) {
        val n=7
        val spine=Array(n+1) { k->spot(dir,wide,(y-long*k/n).coerceAtLeast(0f)) }
        val end=spine[n]
        if((spine[0]-end).getDistance()<2f)return
        for((broad,strong) in listOf(2.7f to .24f,1f to .85f)) {
            val ribbon=Path()
            fun side(k:Int,s:Float):Offset {
                val d=(if(k<n)spine[k]-spine[k+1] else spine[k-1]-spine[k]).let { it/it.getDistance().coerceAtLeast(.01f) }
                return spine[k]+Offset(-d.y,d.x)*(s*.5f*w*(if(k==0)min(broad,1f)*.6f else broad*(1f-.94f*k/n)))
            }
            for(k in 0..n)side(k,1f).let { if(k==0)ribbon.moveTo(it.x,it.y) else ribbon.lineTo(it.x,it.y) }
            for(k in n downTo 0)side(k,-1f).let { ribbon.lineTo(it.x,it.y) }
            ribbon.close()
            val lit=strong*power
            drawPath(ribbon,Brush.linearGradient(0f to lerp(c,Color.White,.45f).copy(lit),.35f to c.copy(.52f*lit),1f to c.copy(0f),start=spine[0],end=end),blendMode=Molten.light)
        }
    }
    /** The same as a hair of light. */
    fun thread(dir:Offset,wide:Float,long:Float,c:Color,power:Float) {
        var last=spot(dir,wide,y)
        for(k in 1..4) {
            val q=k/4f
            val p=spot(dir,wide,(y-long*q).coerceAtLeast(0f))
            drawLine(lerp(c,Color.White,.45f*(1f-q)).copy((1f-.78f*q)*power),last,p,r*.0095f*(1f-.6f*q),StrokeCap.Butt,blendMode=Molten.light)
            last=p
        }
    }
    // Between the drops fly many fine threads of light. They end in sparks.
    val threads=if(grand)46 else if(willow)34 else 26
    if(life<.86f)for(i in 0 until threads) {
        val a=turn+i*2.39996f
        var dir=Offset(cos(a),sin(a))
        if(s.bloom==Bloom.RING)dir=Offset(dir.x*cos(tip)-dir.y*.42f*sin(tip),dir.x*sin(tip)+dir.y*.42f*cos(tip))
        val wide=r*s.size*(.30f+.62f*sqrt((i+.5f)/threads))*(.9f+.2f*rnd.nextFloat())
        val c=if(i%3==0)two else one
        val on=(1f-life/.86f)
        thread(dir,wide,(if(willow).62f else .36f)*min(1f,y*2.4f),c,on*.8f)
        val p=spot(dir,wide,y)
        val spark=on*(.35f+.65f*(.5f+.5f*sin(t*24f+i*2.7f)))
        gleam(p,r*.060f,c,.55f*spark)
        drawCircle(lerp(c,Color.White,.7f).copy(spark),r*.010f,p,blendMode=Molten.light)
    }
    set.clear()
    for(i in 0 until count) {
        val inner=when(s.bloom) { Bloom.DOUBLE->i%3==0;Bloom.RING->i>=14;else->false }
        val a=turn+(if(s.bloom==Bloom.RING && !inner)i*TURN/14 else if(s.bloom==Bloom.RING)i*TURN/5 else i*TURN/count+(rnd.nextFloat()-.5f)*.22f)
        val wide=r*s.size*(if(inner).44f else if(s.bloom==Bloom.RING).90f else .74f+.30f*rnd.nextFloat())
        var dir=Offset(cos(a),sin(a))
        // The ring is a circle seen from the side.
        if(s.bloom==Bloom.RING && !inner)dir=Offset(dir.x*cos(tip)-dir.y*.42f*sin(tip),dir.x*sin(tip)+dir.y*.42f*cos(tip))
        val base=if(inner)two else if(s.bloom==Bloom.DOUBLE || i%4!=3)one else lerp(one,two,.6f)
        val tone=lerp(base,Color.White,.45f*hot)
        val own=.75f+.5f*rnd.nextFloat()
        // A drop spends itself: it gives its paint to the thread behind it and is gone before it could hang still.
        val size=r*s.size*(if(inner).034f else .043f)*own*min(1f,.22f+y*4f)*(1f-life).pow(1.15f)
        trail(dir,wide,(if(willow).85f else .55f)*min(1f,y*2.2f),size*1.25f,base,dim)
        // Head and neck are liquid. At first all of them are one trembling clot, then it tears.
        val links=if(grand)2 else 3
        for(k in 0 until links)set.add(spot(dir,wide,(y-.050f*k*(1f+.6f*k)).coerceAtLeast(0f)),size*(1f-.27f*k)*(1f+.10f*sin(t*15f+i*2.1f+k)*exp(-1.2f*y)),if(k==0)tone else lerp(tone,two,.18f*k))
        // Glitter hangs where it has passed and sinks slowly.
        for(k in 0..3) {
            val born=.35f+.26f*k+.3f*rnd.nextFloat()
            val side=Offset(rnd.nextFloat()-.5f,rnd.nextFloat()-.5f)*(r*.11f)
            val z=(y-born)/.9f
            if(z<=0f || z>1f)continue
            val on=(.5f+.5f*sin(t*27f+i*3.1f+k*5f)).let { it*it }*(1f-z)
            val p=spot(dir,wide,born)+side*(.4f+z)+Offset(0f,r*.10f*z)
            if(on>.05f)gleam(p,r*.055f,base,.55f*on)
            drawCircle(lerp(base,Color.White,.65f).copy(on),r*.0090f,p,blendMode=Molten.light)
        }
    }
    molten(set,glow=.9f*dim,power=min(1f,(1f-life)*4f)*min(1f,.25f+y*5.5f))
    // The flash lies over everything and lights up the sky.
    val flash=exp(-5f*y)
    if(flash>.01f) {
        val wide=r*s.size*1.5f
        drawCircle(Brush.radialGradient(0f to Color.White.copy(.95f*flash),.07f to lerp(one,Color.White,.75f).copy(.80f*flash),.20f to lerp(one,Color.White,.3f).copy(.38f*flash),.5f to one.copy(.13f*flash),1f to one.copy(0f),center=at,radius=wide),wide,at,blendMode=Molten.light)
    }
}
/** A point of light that ends nowhere. */
private fun DrawScope.gleam(p:Offset,r:Float,c:Color,power:Float)=
    drawCircle(Brush.radialGradient(0f to c.copy(power),.3f to c.copy(.38f*power),1f to c.copy(0f),center=p,radius=r),r,p,blendMode=Molten.light)
private const val TURN=6.2831855f
private val Gold=Color(0xffffc85c)
