package de.ambivalenton.allgorithmus

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The suns. Each is a real ball of plasma, and in its middle works an Allgorithmus: a clockwork that turns understood
 * questions into light. It lives in a liquid window in the sun. Round the window runs a flow chart in a circle, inside it
 * turns a cog, and in the cog sits a small face with the sign of its trade. When nobody asked any more, the works stopped and the suns burnt out.
 *
 * [wake] says how far the right answers on the planets have set the works going again: the ring creeps, the plasma
 * takes on faded pastels, the eyelids twitch. [level] is the last push on the sun itself: it fills with all colours
 * from below, and when it is full the Allgorithmus opens its eyes.
 */

private const val TAU=(2*PI).toFloat()
/** The Allgorithmus of a sun without a trade of its own, as in the story. */
internal const val HEART_ID=-1

/** Adds up the turns of a works whose speed changes. Multiplying time by speed would throw the ring around instead. */
internal class Clockwork(start:Float=.4f) {
    var turn=start
        private set
    private var last=Float.NaN
    fun run(t:Float,speed:Float):Float {
        if(!last.isNaN() && t>last)turn+=min(t-last,.1f)*speed
        last=t
        return turn
    }
}
/** Radians per second: nothing while it sleeps, a crawl after the first answers, a brisk walk when it is awake. */
internal fun pace(wake:Float,level:Float)=.50f*wake*(.35f+.65f*wake)+.75f*level+(if(level>=1f).55f else 0f)

/** The corona: two pictures of streamers glide past each other, so the light flows without ever repeating. */
private fun DrawScope.corona(o:Offset,r:Float,coat:Coat,t:Float,power:Float,seed:Int) {
    if(power<=.01f)return
    val map=Globes.of(Ground.HALO,Color.White,3,r>26.dp.toPx(),coat)?.asImageBitmap() ?: return
    for(k in 0..1) {
        val reach=r*HALO*(1f+.035f*sin(t*(.41f+.13f*k)+k*2f+seed))
        rotate((if(k==0)t*1.7f else -t*1.3f+140f)+seed*31f,o) {
            drawImage(map,dstOffset=IntOffset((o.x-reach).roundToInt(),(o.y-reach).roundToInt()),dstSize=IntSize((2*reach).roundToInt(),(2*reach).roundToInt()),
                alpha=min(1f,power*(if(k==0)1f else .72f)),blendMode=BlendMode.Screen)
        }
    }
}

/**
 * A sun with its Allgorithmus. [turn] comes from a [Clockwork]. [open] opens the eyes, by default as far as the light
 * has come; [cog] is the size of the works as a share of the sun, 0 leaves it out. [glow] is the light of its class.
 */
internal fun DrawScope.sunny(o:Offset,r:Float,id:Int,wake:Float,level:Float,t:Float,turn:Float,vessel:Vessel,flood:Flood?=null,flash:Float=0f,
    glow:Color?=null,open:Float=if(level>=1f)1f else .22f*wake+.5f*level,cog:Float=.50f,beat:Float=0f,shine:Float=if(level>=1f)1f else .5f*level) {
    if(r<.5f)return
    val fine=r>26.dp.toPx()
    val seed=abs(id*7+3)
    val pale=remembered
    // Three different plasmas, so neighbours in the sky do not look alike.
    val grain=5+abs(id)%3
    val dawn=max(wake,level)
    // Light around it: next to nothing at first, then a pastel breath, in the end all colours.
    val warm=glow ?: Color(0xffffc27a)
    drawCircle(Brush.radialGradient(.38f to lerp(warm,Color.White,.45f).copy(.04f+.20f*wake*(1f-level)+.50f*shine),.56f to warm.copy(.01f+.07f*wake*(1f-level)+.17f*shine),.78f to warm.copy(.05f*shine),1f to Color.Transparent,center=o,radius=r*2.3f),r*2.3f,o)
    corona(o,r,Coat.PASTEL,t,.50f*wake*(1f-shine),seed)
    corona(o,r,Coat.FRESH,t,shine,seed)
    if(fine)arches(o,r,id,if(id==HEART_ID)warm else rivalColor(id),t,max(.45f*wake*wake,shine),1f-shine)
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r))
    val map=Globes.of(Ground.FIRE,Color.White,grain,fine)
    val cold=Globes.of(Ground.FIRE,Color.White,grain,fine,Coat.CINDER)
    clipPath(vessel.disk) {
        val spin=t*.035f+seed
        if(level<1f) {
            // Burnt out it stands still. The pastels come through it as the works begins to turn.
            val slow=seed+turn*.12f
            if(cold==null)drawCircle(Ash,r,o) else globe(cold,o,r,slow,.2f)
            if(wake>0f)Globes.of(Ground.FIRE,Color.White,grain,fine,Coat.PASTEL)?.let { globe(it,o,r,slow,.2f,.14f*min(1f,wake*8f)+.68f*wake) }
            // It is only asleep: under the ash glows what is left, and it breathes with the sleeper.
            if(fine) {
                val breath=.72f+.28f*sin(t*1.1f)
                Globes.of(Ground.EMBER,Color.White,5,true,Coat.PALE)?.let { globe(it,o,r,slow,.2f,.95f*breath*(1f-wake)) }
                if(wake>0f)Globes.of(Ground.EMBER,Color.White,5,true)?.let { globe(it,o,r,slow,.2f,min(1f,.35f+wake)*breath) }
            }
        }
        if(level>0f) {
            surface(vessel.body,vessel.skin,o,r,level,t,flood)
            clipPath(vessel.body) {
                val top=1.02f-2.2f*level
                val drag:((Float)->Float)?=if(flood==null || !fine)null else { y->flood.drag(y-top) }
                if(map==null)drawCircle(Brush.sweepGradient(spectrum+spectrum[0],o),r,o) else {
                    globe(map,o,r,spin,.2f,1f,drag)
                    // A second layer drifts the other way: the plasma boils.
                    if(fine)globe(map,o,r,-spin*1.3f+2f,-.3f,.40f+.10f*sin(t*.6f),drag)
                    // All colours burn in every sun, but its own burns strongest.
                    if(id!=HEART_ID)drawCircle(rivalColor(id),r,o,alpha=.34f,blendMode=BlendMode.Overlay)
                }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(.10f+.24f*shine),Color.Transparent),o,r*.95f),r,o,blendMode=BlendMode.Screen)
            }
        }
        // Plasma is darker at the edge than in the middle, but it has no night side.
        drawCircle(Brush.radialGradient(.60f to Color.Transparent,1f to Deep.copy(.62f-.42f*shine),center=o,radius=r),r*1.01f,o)
        if(dawn>0f)drawCircle(Brush.sweepGradient((if(level>.5f)spectrum else pale).let { it+it[0] },o),r*.99f,o,alpha=.25f*wake+.6f*shine,style=Stroke(r*.035f))
        if(level>0f)oil(o,r,level,t,vessel,flood,Color(0xfffff0cf),flash)
    }
    if(cog>0f && fine) {
        // What burns in the window shines out over the plasma around it.
        val own=if(id==HEART_ID)warm else rivalColor(id)
        val far=min(1f,cog*1.75f)
        val hot=.10f+.30f*wake*(1f-level)+.62f*level
        drawCircle(Brush.radialGradient(.52f to lerp(own,Color.White,.35f).copy(hot),.72f to own.copy(hot*.42f),1f to own.copy(0f),center=o,radius=r*far),r*far,o,blendMode=BlendMode.Screen)
    }
    if(cog>0f)allgorithmus(o,r*cog*(1f+.07f*beat),id,turn,max(.55f*wake,level),open,t)
}
/** The colours of a sun that only begins to remember them. */
private val remembered=spectrum.map { lerp(it,Color(0xffd9d6e4),.52f) }

/** Colours of the liquid window behind each Allgorithmus, turned from the colour of its trade like those of every key. */
private val windows=HashMap<Int,List<Color>>()
private fun windowOf(id:Int,color:Color)=windows.getOrPut(id) { nebulaOf(color) }
private val pane=Path()
private val token=Path()

/**
 * The Allgorithmus itself. [life] is how much of its colour it has, [open] how far its eyes are. It lives in a liquid
 * window into space, like the keys of the app. Round the window runs a flow chart without an end: start, step, decision
 * and input wander along, and the step that is being worked on lights up while the spark runs on to the next.
 */
internal fun DrawScope.allgorithmus(o:Offset,r:Float,id:Int,turn:Float,life:Float,open:Float,t:Float) {
    val color=if(id==HEART_ID)Color(0xffffc85a) else rivalColor(id)
    val hues=windowOf(id,color)
    val fine=r>13.dp.toPx()
    val k=r/50f
    colourless(Rect(o,r*1.75f),(.16f+life).coerceIn(0f,1f)) {
        translate(o.x-50f*k,o.y-50f*k) { scale(k,Offset.Zero) {
            val c=Offset(50f,50f)
            window(c,hues,life,t+id*3f,fine) { home(id,color,turn,life,t) }
            val rail=lerp(color,Color.White,.45f)
            drawCircle(rail.copy(.30f+.15f*life),RAIL,c,style=Stroke(if(fine)1.1f else 2.6f))
            val n=4+abs(id)%3
            // The program: one step after the other is carried out.
            val clock=turn*1.5f
            val now=clock.toInt().mod(n)
            val part=clock.mod(1f)
            fun spot(at:Float):Offset { val a=turn*.35f+at*TAU/n;return c+Offset(cos(a),sin(a))*RAIL }
            if(life>.02f)for(j in (if(fine)13 else 4) downTo 0) {
                val q=j/14f
                drawCircle(lerp(Color.White,hues[1],q).copy(min(1f,life*2f)*(1f-q)*(1f-q)),2.5f*(1f-.7f*q),spot(now+part-j*(if(fine).045f else .09f)))
            }
            for(i in 0 until n) {
                val since=(now-i).mod(n)+part
                step(i,spot(i.toFloat()),if(fine)5.3f else 6.8f,lerp(color,Color.White,.25f),max(0f,1f-since*.8f)*min(1f,life*1.6f),fine)
            }
            if(fine)creature(id,color,hues,turn,life,open,t) else scale(.80f,c) { figure(id,color,turn,life,open,t,false) }
        } }
    }
}
private const val RAIL=44.5f

/** A drop of space: dark in its depth, coloured gas in it, and a skin in which all its colours run round. */
private fun DrawScope.window(c:Offset,hues:List<Color>,life:Float,t:Float,fine:Boolean,home:DrawScope.()->Unit) {
    val n=if(fine)44 else 20
    pane.rewind()
    var before=Offset.Zero
    for(i in 0..n+1) {
        val a=i*TAU/n
        val d=50.6f+1.1f*sin(3*a+t*.9f)+.7f*sin(5*a-t*.7f)
        val p=c+Offset(cos(a),sin(a))*d
        if(i==1)pane.moveTo((before.x+p.x)/2,(before.y+p.y)/2) else if(i>1)pane.quadraticTo(before.x,before.y,(before.x+p.x)/2,(before.y+p.y)/2)
        before=p
    }
    pane.close()
    val skin=Brush.sweepGradient(hues+hues[0],c)
    if(fine)drawPath(pane,Deep.copy(.34f),style=Stroke(7f))
    drawPath(pane,Deep)
    clipPath(pane) {
        for(i in 0..3) {
            val a=t*(.11f+.03f*i)*(if(i%2==0)1 else -1)+i*1.9f
            val p=c+Offset(cos(a),sin(a*1.2f))*25f
            drawCircle(Brush.radialGradient(0f to hues[i].copy(.46f+.36f*life),.55f to hues[i].copy(.20f+.18f*life),1f to hues[i].copy(0f),center=p,radius=34f),34f,p)
        }
        if(fine)for(i in 0 until 15) {
            val a=i*2.399f;val d=20f+27f*((i*.618f)%1f)
            drawCircle(Color.White.copy(.25f+.45f*(.5f+.5f*sin(t*1.3f+i*2f))),.45f+.35f*(i%3),c+Offset(cos(a),sin(a))*d)
        }
        if(fine)home()
        // The far wall lies deeper than the skin.
        drawCircle(Brush.radialGradient(.78f to Color.Transparent,1f to Color.Black.copy(.58f),center=c+Offset(1.5f,3f),radius=54f),60f,c)
    }
    if(fine)drawPath(pane,skin,alpha=.42f,style=Stroke(7f))
    drawPath(pane,skin,style=Stroke(if(fine)2.5f else 3f))
    if(fine)drawArc(Color.White.copy(.70f),212f,46f,false,Offset(c.x-48.2f,c.y-48.2f),Size(96.4f,96.4f),style=Stroke(1.3f,cap=StrokeCap.Round))
}

/** The creature in the window, breathing, with light from the upper left on everything it wears. */
private fun DrawScope.creature(id:Int,color:Color,hues:List<Color>,turn:Float,life:Float,open:Float,t:Float) {
    val c=Offset(50f,50f)
    val breath=.012f*sin(t*(if(open>=1f)2.1f else 1.1f))
    // Its own light falls on the back of the window.
    drawCircle(Brush.radialGradient(.45f to color.copy(.55f*(.25f+.75f*life)),1f to color.copy(0f),center=c,radius=46f),46f,c)
    withTransform({ translate(0f,if(open>=1f)-1.4f*abs(sin(t*2.1f)) else 0f);scale(.78f*(1f-breath),.78f*(1f+breath),Offset(50f,76f)) }) {
        val box=Rect(-16f,-38f,116f,118f)
        drawIntoCanvas { it.saveLayer(box,Paint()) }
        figure(id,color,turn,life,open,t,true)
        drawRect(Brush.radialGradient(0f to Color.White.copy(.42f),.30f to Color.White.copy(.10f),.52f to Color.Transparent,1f to hues[2].let { lerp(it,Deep,.62f) }.copy(.66f),center=Offset(33f,24f),radius=88f),
            box.topLeft,box.size,blendMode=BlendMode.SrcAtop)
        drawIntoCanvas { it.restore() }
        // The visor is glass in front of all that and keeps its own light.
        face(id,color,open,t)
        drawArc(Color.White.copy(.85f),208f,40f,false,Offset(19.5f,19.5f),Size(61f,61f),style=Stroke(2.2f,cap=StrokeCap.Round))
        drawCircle(Color.White.copy(.85f),1.2f,Offset(56f,20.6f))
        // The bridge of a monocle and the like belongs over the glass.
        if(id!=HEART_ID)bossGlass(lookOf(id),turn/TAU)
        hands(id,color,open,t)
    }
    dreams(t,1f-open*2.2f)
}
private fun DrawScope.figure(id:Int,color:Color,turn:Float,life:Float,open:Float,t:Float,fine:Boolean) {
    val c=Offset(50f,50f)
    val look=lookOf(id)
    val phase=turn/TAU
    if(id!=HEART_ID)bossBack(look,color,phase)
    val dark=lerp(color,artInk,.34f)
    if(look.corona==Corona.DOUBLE)rotate(phase*360*.8f+18f,c) { scale(1.10f,c) { drawPath(coronaOf(id),dark.copy(.60f)) } }
    rotate(-phase*360*.8f,c) {
        if(fine) {
            // Liquid metal: glowing at the root, deep at the tips, with a bright edge.
            drawPath(coronaOf(id),Brush.radialGradient(.62f to lerp(color,Color.White,.40f),.80f to color,1f to dark,center=c,radius=49f))
            drawPath(coronaOf(id),lerp(color,Color.White,.62f).copy(.75f),style=Stroke(1.1f))
        } else drawPath(coronaOf(id),dark)
    }
    if(fine)drawCircle(artInk.copy(.28f),35.6f,c)
    drawCircle(lerp(color,artMilk,.32f),34f,c)
    bossSkin(look.skin,color)
    drawOval(artMilk,Offset(19f,42f),Size(62f,32f))
    if(!fine)face(id,color,open,t)
    translate(38f,18f) { tradeSign(id) }
    if(id!=HEART_ID)bossProp(look,color,.25f*sin(t*.5f)*life)
}
private fun DrawScope.face(id:Int,color:Color,open:Float,t:Float) {
    drawOval(artInk,Offset(22f,45f),Size(56f,26f))
    drawOval(Brush.radialGradient(listOf(lerp(artLoft,color,.42f),artLoft),Offset(50f,72f),30f),Offset(25f,46.6f),Size(50f,21f))
    drawArc(artMilk.copy(.55f),205f,45f,false,Offset(27f,47f),Size(46f,17f),style=Stroke(1.7f,cap=StrokeCap.Round))
    val eye=lerp(color,artMilk,.48f)
    if(open>=.99f)livelyFace(id,eye,t) else drowsyFace(open,eye,t)
}
/** One element of a flow chart, always upright: start, step, decision, input. A pane of glass that lights up while it is [lit]. */
private fun DrawScope.step(i:Int,p:Offset,s:Float,c:Color,lit:Float,fine:Boolean) {
    val body=token.apply { rewind();when(i%4) {
        0->addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p.x-s*1.15f,p.y-s*.72f,p.x+s*1.15f,p.y+s*.72f),androidx.compose.ui.geometry.CornerRadius(s*.72f)))
        1->addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p.x-s*1.05f,p.y-s*.72f,p.x+s*1.05f,p.y+s*.72f),androidx.compose.ui.geometry.CornerRadius(s*.22f)))
        2->{ moveTo(p.x,p.y-s*1.05f);lineTo(p.x+s*1.05f,p.y);lineTo(p.x,p.y+s*1.05f);lineTo(p.x-s*1.05f,p.y);close() }
        else->{ moveTo(p.x-s*.75f,p.y-s*.72f);lineTo(p.x+s*1.25f,p.y-s*.72f);lineTo(p.x+s*.75f,p.y+s*.72f);lineTo(p.x-s*1.25f,p.y+s*.72f);close() }
    } }
    if(!fine){ drawPath(body,lerp(c,Color.White,.5f*lit));return }
    if(lit>.02f)drawCircle(Brush.radialGradient(listOf(c.copy(.75f*lit),c.copy(0f)),p,s*2.6f),s*2.6f,p)
    drawPath(body,Deep,style=Stroke(3.4f))
    drawPath(body,lerp(lerp(Deep,c,.42f),lerp(c,Color.White,.55f),lit))
    drawPath(body,lerp(c,Color.White,.25f+.6f*lit),style=Stroke(1.15f))
}

/**
 * Prominences: arches of plasma that rise from the edge, stand for a while and sink back. How many there are, how wide
 * and in which colours differs from sun to sun. Two pictures of threads sway against each other in every arch.
 */
private fun DrawScope.arches(o:Offset,r:Float,id:Int,color:Color,t:Float,power:Float,pale:Float) {
    if(power<=.02f)return
    val n=4+abs(id)%3
    for(i in 0 until n) {
        val time=t*(.075f+.014f*((i*3+abs(id))%4))+i*.37f+abs(id)*.21f
        val lap=time.toInt()
        val life=sin(PI.toFloat()*(time-lap))
        val on=power*min(1f,life*1.8f)
        if(on<=.02f)continue
        val at=i*360f/n+lap*97f+abs(id)*51f+5f*sin(t*.2f+i)
        val wide=r*(.40f+.26f*((i*5+lap+abs(id))%3)/2f)
        val high=r*(.30f+.36f*((i*7+lap*3+abs(id))%4)/3f)*(.25f+.75f*life)*(.6f+.4f*power)
        val hue=if(i%2==0)color else spectrum[(i*2+abs(id)).mod(spectrum.size)]
        val tone=lerp(hue,Color(0xffd9d6e4),.45f*pale)
        rotate(at,o) {
            for(k in 0..1) {
                val map=Globes.of(Ground.ARCH,Color.White,(i+k*2+lap).mod(3),true)?.asImageBitmap() ?: continue
                val lean=1f+.07f*sin(t*(.5f+.2f*k)+i*1.7f+k*2.5f)
                val w=wide*lean*(1f-.12f*k);val h=high*(2f-lean)*(1f+.10f*k)
                // The feet stand under the edge, which is lower beside the middle.
                val foot=r*(1f-.5f*(w*.72f/r)*(w*.72f/r))-r*.02f
                val corner=IntOffset((o.x-w).roundToInt(),(o.y-foot-h).roundToInt())
                val size=IntSize((2*w).roundToInt().coerceAtLeast(1),h.roundToInt().coerceAtLeast(1))
                drawImage(map,dstOffset=corner,dstSize=size,alpha=on*(if(k==0)1f else .8f),colorFilter=ColorFilter.tint(tone),blendMode=BlendMode.Screen)
                if(k==0)drawImage(map,dstOffset=corner,dstSize=size,alpha=.45f*on,blendMode=BlendMode.Screen)
            }
        }
    }
}

/** The Allgorithmus of rival [id] in its sun. [level] 1 shines awake, below that it sleeps with [wake] of its pastels. [still] draws it once. */
@Composable fun Sun(id:Int,modifier:Modifier,name:String,cls:StarClass?=null,level:Float=1f,wake:Float=level,still:Boolean=false) {
    val vessel=remember { Vessel() }
    val works=remember { Clockwork(.4f+id*.3f) }
    val clock=orbitClock(21f+id*.7f)
    Canvas(modifier.semantics { contentDescription=name }) {
        // What sleeps in a long list need not be drawn again and again.
        val t=if(still)21f else clock.value
        // Portraits are small: the works takes most of the sun.
        sunny(center,size.minDimension*.41f,id,wake,level,t,works.run(t,pace(wake,level)),vessel,glow=cls?.let { Color(it.tone) },cog=.80f)
    }
}
