package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.first
import kotlin.math.*

/*
 * The dock at the bottom: a pill with a drop of nebula inside. Both move as one liquid, like the navigation of Öpen-V:
 * the drop draws long on its way, is compressed as it brakes, overshoots a little and swings back, and the skin of the
 * pill swells around it and gives way a moment later.
 */

/** Name, sign and share of the width of each destination. */
private val docks=listOf(Triple("Reise",23,1.03f),Triple("Quiz",1,.93f),Triple("Ergebnisse",2,1.42f))
/** Where the docks begin, as shares of the width, and the end of the last one. */
private val dockEdges=docks.runningFold(0f) { sum,d->sum+d.third }.let { list->list.map { it/list.last() } }
private fun dockEdge(at:Float):Float {
    val x=at.coerceIn(0f,docks.size.toFloat())
    val i=x.toInt().coerceAtMost(docks.size-1)
    return dockEdges[i]+(dockEdges[i+1]-dockEdges[i])*(x-i)
}

/** Like [x] near zero, but it approaches [low] and [high] softly instead of stopping there. */
private fun soft(x:Float,low:Float,high:Float)=if(x<0f)low*tanh(x/low) else high*tanh(x/high)

/**
 * The drop as one simulated body. Every part of its motion grows out of the one before, so nothing waits for a stage
 * to end, and a new target never costs it its speed. Places are counted in docks, time in seconds.
 */
@Stable internal class DockBody(start:Float) {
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
            leadSpeed+=(40f*40f*(.55f*tanh(v/10f)-l)-2*.85f*40f*leadSpeed)*h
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
@Composable private fun rememberDockBody(aim:()->Float,held:()->Boolean):DockBody {
    val calm=LocalCalm.current
    val target by rememberUpdatedState(aim)
    val finger by rememberUpdatedState(held)
    val body=remember { DockBody(aim()) }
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

/**
 * Three destinations and the drop that flows between them. [aim] is where the drop belongs, between the pages while a
 * finger moves them ([held]). Only the drawing reads the motion, so a moving drop neither composes nor measures anything.
 */
@Composable fun NavigationPill(aim:()->Float,held:()->Boolean,page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val body=rememberDockBody(aim,held)
    val light=Night.luminance()>.5f
    val fill=GlassFill
    val shell=remember { Path() }
    val drop=remember { Path() }
    val gas=remember { Gas() }
    val points=remember { FloatArray(2*112) }
    Box(modifier.padding(start=14.dp,end=14.dp,bottom=12.dp).widthIn(max=346.dp).fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            val pad=5.dp.toPx()
            val room=size.width-2*pad
            val x=body.place
            val rest=(dockEdge(x+1)-dockEdge(x))*room
            // Past the first and the last dock the drop leans against the end of the pill and pushes it out a little.
            val lean=soft((x-x.coerceIn(0f,docks.size-1f))*rest,-4.dp.toPx(),4.dp.toPx())
            val low=x-abs(body.lead)/2
            val high=x+abs(body.lead)/2
            val drawn=(dockEdge(high+1)-dockEdge(low))*room
            val pressed=soft(body.squash,-.15f,.14f)
            val w=(drawn*(1+pressed)).coerceAtMost(room)
            // A drop keeps its volume: longer means flatter, shorter means taller.
            val tall=size.height-2*pad
            val h=(tall/(1+.34f*(drawn/rest-1).coerceAtLeast(0f)+.55f*pressed)).coerceIn(tall*.7f,tall+3.dp.toPx())
            val middle=(pad+(dockEdge(low)+dockEdge(high+1))/2*room).coerceIn(pad+w/2,size.width-pad-w/2)+lean
            val swell=soft(body.bulge,-.35f,1.2f)*8.dp.toPx()
            outline(shell,points,size,30.dp.toPx(),0f,0f,0) { p->
                if(swell!=0f || lean!=0f)for(i in 0 until p.size/2) {
                    val nx=p[2*i]/size.width*2-1
                    val ny=p[2*i+1]/size.height*2-1
                    val far=(p[2*i]-middle)/(w*.62f)
                    val near=exp(-far*far)
                    // At the ends the skin also gives way sideways, most of all at half height.
                    val end=nx*nx*nx*nx*nx*sqrt((1-ny*ny).coerceAtLeast(0f))
                    p[2*i]+=swell*near*(.9f*end+.12f*nx)+abs(lean)*near*end
                    p[2*i+1]+=swell*near*ny
                }
            }
            drawPath(shell,fill)
            inset(middle-w/2,(size.height-h)/2,size.width-middle-w/2,(size.height-h)/2) {
                val t=clock.value+7*.37f
                // The front stays full, the tail draws thin.
                val thin=abs(body.lead)*.42f
                val way=if(body.lead<0f)-1f else 1f
                outline(drop,points,size,24.dp.toPx(),1.4.dp.toPx()+abs(pressed)*9.dp.toPx(),t,7) { p->
                    if(thin>0f)for(i in 0 until p.size/2) {
                        val nx=p[2*i]/size.width*2-1
                        p[2*i+1]=size.height/2+(p[2*i+1]-size.height/2)*(1-thin*(1-way*nx))
                    }
                }
                fluidBody(drop,Sky,t,.95f,0f,7,null,core=true,glow=false,gas=gas)
            }
            feastDock(Feasts.now,.5.dp.toPx(),light)
            if(Eggs.signs.thorough)snail(.5.dp.toPx(),clock.value)
        }
        Row(Modifier.padding(5.dp)) {
            docks.forEachIndexed { index,(name,sign,share)->
                val active=page==index
                val source=remember { MutableInteractionSource() }
                // Letters and sign take the light of the drop while it lies beneath them.
                val lit={ 1f-smoothstep(.15f,.75f,abs(body.place-index)) }
                val rest=Haze
                Row(Modifier.weight(share).heightIn(min=48.dp).springy(source)
                    .clickable(source,null) { fx.cue(Cue.TAP);select(index) }
                    .clearAndSetSemantics { selected=active;text=AnnotatedString(name);role=Role.Tab }.padding(horizontal=6.dp),
                    horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.4f,420f),label="Kippmoment")
                    Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ=-16*(1-tip);scaleX=1+.12f*tip;scaleY=scaleX }) { sign(sign,lerp(rest,NebulaInk,lit())) }
                    BasicText(name,Modifier.weight(1f,false),TextStyle(fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,
                        shadow=if(active)NebulaShadow else null),maxLines=1,softWrap=false,color={ lerp(rest,NebulaInk,lit()) },
                        autoSize=TextAutoSize.StepBased(9.sp,15.sp,.25.sp))
                }
            }
        }
    }
}
