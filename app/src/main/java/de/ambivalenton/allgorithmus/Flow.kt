package de.ambivalenton.allgorithmus

import androidx.compose.runtime.*
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlin.math.*

/*
 * One liquid for everything that glides to and fro: the drop in the dock, the segments of a choice, switches, sliders
 * and the two keys of the glossary. A drop draws long on its way, is compressed as it brakes, overshoots a little and
 * swings back, and the skin of its groove swells around it and gives way a moment later.
 */

/** Like [x] near zero, but it approaches [low] and [high] softly instead of stopping there. */
internal fun giveIn(x:Float,low:Float,high:Float)=if(x<0f)low*tanh(x/low) else high*tanh(x/high)

/**
 * The drop as one simulated body. Every part of its motion grows out of the one before, so nothing waits for a stage
 * to end, and a new target never costs it its speed. Places are counted in stations: docks, segments, the two ends of a switch. Time is in seconds.
 */
@Stable internal class Flow(start:Float) {
    /** The middle of the drop. The pull towards the target stops growing beyond [REACH], so far jumps glide evenly. */
    var place by mutableFloatStateOf(start); private set
    var speed by mutableFloatStateOf(0f); private set
    /** How far the front runs ahead of the back. Follows the speed. */
    var lead by mutableFloatStateOf(0f); private set
    /** Positive while speeding up stretches the drop, negative while braking compresses it. Swings back by itself. */
    var squash by mutableFloatStateOf(0f); private set
    /** How far the skin of the pill swells around the drop; it answers a little later. */
    var bulge by mutableFloatStateOf(0f); private set
    private var aim=start
    private var leadSpeed=0f
    private var squashSpeed=0f
    private var bulgeSpeed=0f

    fun rests(target:Float)=abs(target-place)<.001f && abs(target-aim)<.001f && abs(speed)<.01f && abs(lead)<.002f && abs(leadSpeed)<.05f &&
        abs(squash)<.002f && abs(squashSpeed)<.05f && abs(bulge)<.004f && abs(bulgeSpeed)<.05f
    fun settle(target:Float) { aim=target;place=target;speed=0f;lead=0f;leadSpeed=0f;squash=0f;squashSpeed=0f;bulge=0f;bulgeSpeed=0f }

    /** Moves on by [seconds] in fixed small steps, so the motion looks the same at 60 and at 120 frames. */
    fun step(seconds:Float,target:Float,held:Boolean) {
        if(seconds<=0f)return
        val n=ceil(seconds*RATE).toInt()
        val h=seconds/n
        var x=place;var v=speed;var l=lead;var s=squash;var b=bulge
        repeat(n) {
            // Pages under a finger already move smoothly. Only the jump of a tap is eased.
            aim=if(held)target else aim+(target-aim)*(h/.03f).coerceAtMost(1f)
            val a=PULL*REACH*tanh((aim-x)/REACH)-1.2f*sqrt(PULL)*v
            val push=280f*tanh(a*tanh(v/4f)/300f)
            leadSpeed+=(40f*40f*(.72f*tanh(v/9f)-l)-2*.85f*40f*leadSpeed)*h
            squashSpeed+=(push-17f*17f*s-2*.4f*17f*squashSpeed)*h
            bulgeSpeed+=(16f*16f*(.95f*tanh(abs(v)/6f)+3f*s-b)-2*.5f*16f*bulgeSpeed)*h
            v+=a*h
            x+=v*h;l+=leadSpeed*h;s+=squashSpeed*h;b+=bulgeSpeed*h
        }
        place=x;speed=v;lead=l;squash=s;bulge=b
    }
    private companion object { const val RATE=480f;const val PULL=640f;const val REACH=.5f }
}

/** Lets the body follow [aim]. It runs once per frame while something moves and sleeps while everything rests. */
@Composable internal fun rememberFlow(aim:()->Float,held:()->Boolean):Flow {
    val calm=LocalCalm.current
    val target by rememberUpdatedState(aim)
    val finger by rememberUpdatedState(held)
    val body=remember { Flow(aim()) }
    LaunchedEffect(calm) {
        val pace=coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        while(true) {
            val still=snapshotFlow { target() }.first { !body.rests(it) }
            if(calm || pace==0f){ body.settle(still);continue }
            var last=withFrameNanos { it }
            while(!body.rests(target()))withFrameNanos { now->
                body.step(((now-last)/1e9f/pace).coerceIn(0f,.1f),target(),finger())
                last=now
            }
            body.settle(target())
        }
    }
    return body
}

/** Everything a gliding drop draws with, kept from frame to frame. */
internal class FlowPen(points:Int=112) {
    val shell=Path()
    val drop=Path()
    val gas=Gas()
    val points=FloatArray(2*points)
}
/** The size of a groove and its drop. [give] is how far the skin of the groove can swell. */
internal class Groove(val pad:Dp,val shell:Dp,val drop:Dp,val give:Dp,val amp:Dp=1.4.dp,val lean:Dp=4.dp)

/** The tail of a drop [size] large draws thin while the front stays full. [lead] is that of its [Flow]. */
internal fun trail(p:FloatArray,size:Size,lead:Float) {
    val thin=abs(lead)*.42f
    if(thin<=0f)return
    val way=if(lead<0f)-1f else 1f
    for(i in 0 until p.size/2) {
        val nx=p[2*i]/size.width*2-1
        p[2*i+1]=size.height/2+(p[2*i+1]-size.height/2)*(1-thin*(1-way*nx))
    }
}
/** The skin around a drop with its middle at [at], [w] wide, swells by [swell] and gives way sideways at the ends. */
internal fun swell(p:FloatArray,size:Size,at:Float,w:Float,swell:Float,lean:Float=0f) {
    if(swell==0f && lean==0f)return
    for(i in 0 until p.size/2) {
        val nx=p[2*i]/size.width*2-1
        val ny=p[2*i+1]/size.height*2-1
        val far=(p[2*i]-at)/(w*.62f)
        val near=exp(-far*far)
        // At the ends the skin also gives way sideways, most of all at half height.
        val end=nx*nx*nx*nx*nx*sqrt((1-ny*ny).coerceAtLeast(0f))
        p[2*i]+=swell*near*(.9f*end+.12f*nx)+abs(lean)*near*end
        p[2*i+1]+=swell*near*ny
    }
}

/**
 * A pill with [count] stations and the drop that flows between them. [edge] tells where a station begins, as a share of
 * the width, for every place in between as well.
 */
internal fun DrawScope.flow(body:Flow,pen:FlowPen,count:Int,edge:(Float)->Float,groove:Groove,fill:Brush,colors:List<Color>,t:Float,seed:Int,energy:Float=.95f) {
    val pad=groove.pad.toPx()
    val room=size.width-2*pad
    val x=body.place
    val rest=(edge(x+1)-edge(x))*room
    if(rest<=0f || room<=0f)return
    // Past the first and the last station the drop leans against the end of the pill and pushes it out a little.
    val lean=giveIn((x-x.coerceIn(0f,count-1f))*rest,-groove.lean.toPx(),groove.lean.toPx())
    val low=x-abs(body.lead)/2
    val high=x+abs(body.lead)/2
    val drawn=(edge(high+1)-edge(low))*room
    val pressed=giveIn(body.squash,-.20f,.18f)
    val w=(drawn*(1+pressed)).coerceAtMost(room)
    // A drop keeps its volume: longer means flatter, shorter means taller.
    val tall=size.height-2*pad
    val h=(tall/(1+.38f*(drawn/rest-1).coerceAtLeast(0f)+.7f*pressed)).coerceIn(tall*.64f,tall+pad*.9f)
    val middle=(pad+(edge(low)+edge(high+1))/2*room).coerceIn(pad+w/2,size.width-pad-w/2)+lean
    outline(pen.shell,pen.points,size,groove.shell.toPx(),0f,0f,0) { swell(it,size,middle,w,giveIn(body.bulge,-.35f,1.2f)*groove.give.toPx(),lean) }
    drawPath(pen.shell,fill)
    inset(middle-w/2,(size.height-h)/2,size.width-middle-w/2,(size.height-h)/2) {
        outline(pen.drop,pen.points,size,groove.drop.toPx(),groove.amp.toPx()+abs(pressed)*tall*.2f,t,seed) { trail(it,size,body.lead) }
        fluidBody(pen.drop,colors,t,energy,0f,seed,null,core=true,glow=false,gas=pen.gas)
    }
}
