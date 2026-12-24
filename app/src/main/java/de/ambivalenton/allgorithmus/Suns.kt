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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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
 * questions into light. Its outer ring is a flow chart that runs in a circle, inside it turns a cog, and in the cog
 * sits a small face with the sign of its trade. When nobody asked any more, the works stopped and the suns burnt out.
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
    glow:Color?=null,open:Float=if(level>=1f)1f else .22f*wake+.5f*level,cog:Float=.42f,beat:Float=0f,shine:Float=if(level>=1f)1f else .5f*level) {
    if(r<.5f)return
    val fine=r>26.dp.toPx()
    val seed=abs(id*7+3)
    val pale=remembered
    val dawn=max(wake,level)
    // Light around it: next to nothing at first, then a pastel breath, in the end all colours.
    val warm=glow ?: Color(0xffffc27a)
    drawCircle(Brush.radialGradient(.38f to lerp(warm,Color.White,.45f).copy(.04f+.20f*wake*(1f-level)+.50f*shine),.56f to warm.copy(.01f+.07f*wake*(1f-level)+.17f*shine),.78f to warm.copy(.05f*shine),1f to Color.Transparent,center=o,radius=r*2.3f),r*2.3f,o)
    corona(o,r,Coat.PASTEL,t,.50f*wake*(1f-shine),seed)
    corona(o,r,Coat.FRESH,t,shine,seed)
    vessel.disk.rewind()
    vessel.disk.addOval(Rect(o,r))
    val map=Globes.of(Ground.FIRE,Color.White,5,fine)
    val cold=Globes.of(Ground.FIRE,Color.White,5,fine,Coat.CINDER)
    clipPath(vessel.disk) {
        val spin=t*.035f+seed
        if(level<1f) {
            // Burnt out it stands still. The pastels come through it as the works begins to turn.
            val slow=seed+turn*.12f
            if(cold==null)drawCircle(Ash,r,o) else globe(cold,o,r,slow,.2f)
            if(wake>0f)Globes.of(Ground.FIRE,Color.White,5,fine,Coat.PASTEL)?.let { globe(it,o,r,slow,.2f,.14f*min(1f,wake*8f)+.68f*wake) }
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
                }
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(.10f+.24f*shine),Color.Transparent),o,r*.95f),r,o,blendMode=BlendMode.Screen)
            }
        }
        // Plasma is darker at the edge than in the middle, but it has no night side.
        drawCircle(Brush.radialGradient(.60f to Color.Transparent,1f to Deep.copy(.62f-.42f*shine),center=o,radius=r),r*1.01f,o)
        if(dawn>0f)drawCircle(Brush.sweepGradient((if(level>.5f)spectrum else pale).let { it+it[0] },o),r*.99f,o,alpha=.25f*wake+.6f*shine,style=Stroke(r*.035f))
        if(level>0f)oil(o,r,level,t,vessel,flood,Color(0xfffff0cf),flash)
    }
    if(cog>0f)allgorithmus(o,r*cog*(1f+.07f*beat),id,turn,max(.55f*wake,level),open,t)
}
/** The colours of a sun that only begins to remember them. */
private val remembered=spectrum.map { lerp(it,Color(0xffd9d6e4),.52f) }

/**
 * The Allgorithmus itself. [life] is how much of its colour it has, [open] how far its eyes are. The ring is a flow
 * chart without an end: start, step, input and decision wander round, and sparks run ahead of them.
 */
internal fun DrawScope.allgorithmus(o:Offset,r:Float,id:Int,turn:Float,life:Float,open:Float,t:Float) {
    val color=if(id==HEART_ID)Color(0xffffc85a) else rivalColor(id)
    val fine=r>13.dp.toPx()
    val k=r/50f
    colourless(Rect(o,r*1.75f),life.coerceIn(0f,1f)) {
        translate(o.x-50f*k,o.y-50f*k) { scale(k,Offset.Zero) {
            val c=Offset(50f,50f)
            // Dark glass keeps the works apart from the plasma.
            drawCircle(Brush.radialGradient(.72f to Deep.copy(.74f),1f to Deep.copy(0f),center=c,radius=56f),56f,c)
            val rail=lerp(color,Color.White,.35f)
            drawCircle(rail.copy(.42f),44f,c,style=Stroke(if(fine)2.2f else 3.4f))
            val n=4+abs(id)%3
            for(i in 0 until n) {
                val a=turn+i*TAU/n
                if(life>.02f)for(j in 1..(if(fine)5 else 2)) {
                    // The spark in front of each step, with its tail.
                    val b=a+((turn*1.5f+i*.21f).mod(1f))*TAU/n-j*.05f
                    drawCircle(lerp(rail,Color.White,.6f).copy(min(1f,life*2f)*(1f-j/6f)),3.1f-.4f*j,c+Offset(cos(b),sin(b))*44f)
                }
            }
            for(i in 0 until n) {
                val p=c+Offset(cos(turn+i*TAU/n),sin(turn+i*TAU/n))*44f
                step(i,p,if(fine)6.4f else 7.4f,lerp(color,artMilk,.18f+.3f*((i%2))),fine)
            }
            translate(0f,0f) { scale(.70f,c) {
                val look=lookOf(id)
                val phase=turn/TAU
                if(id!=HEART_ID)bossBack(look,color,phase)
                val dark=lerp(color,artInk,.30f)
                if(look.corona==Corona.DOUBLE)rotate(phase*360*.8f+18f,c) { scale(1.09f,c) { drawPath(coronaOf(id),dark.copy(.55f)) } }
                rotate(-phase*360*.8f,c) { drawPath(coronaOf(id),dark) }
                drawCircle(lerp(color,artMilk,.32f),34f,c)
                bossSkin(look.skin,color)
                drawOval(artMilk,Offset(19f,42f),Size(62f,32f))
                drawOval(artInk,Offset(22f,45f),Size(56f,26f))
                drawOval(artLoft,Offset(27f,47f),Size(46f,17f))
                drawArc(artMilk.copy(.55f),205f,45f,false,Offset(27f,47f),Size(46f,17f),style=Stroke(1.7f,cap=StrokeCap.Round))
                if(fine) {
                    // Same split reflection as the crew helmets. The centre stays clear of the eyelids.
                    drawCircle(artMilk.copy(.61f),1f,Offset(47f,47.6f))
                    drawArc(rail.copy(.6f),16f,39f,false,Offset(24f,46f),Size(52f,23f),style=Stroke(1.65f,cap=StrokeCap.Round))
                    drawArc(Color.White.copy(.65f),210f,33f,false,Offset(17f,17f),Size(66f,66f),style=Stroke(1.8f,cap=StrokeCap.Round))
                }
                if(open>=.99f && (t%5.3f)<5.15f)gladFace(lerp(color,artMilk,.45f)) else drowsyFace(if(open>=.99f)0f else open,lerp(color,artMilk,.32f),t)
                translate(38f,18f) { tradeSign(id) }
                if(id!=HEART_ID)bossProp(look,color,.25f*sin(t*.5f)*life)
            } }
        } }
    }
}
/** One element of a flow chart, always upright: start, step, decision, input. */
private fun DrawScope.step(i:Int,p:Offset,s:Float,c:Color,fine:Boolean) {
    val w=if(fine)1.6f else 0f
    fun shape(body:Path) { if(w>0f)drawPath(body,Deep.copy(.8f),style=Stroke(w*2));drawPath(body,c) }
    shape(Path().apply { when(i%4) {
        0->addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p.x-s*1.15f,p.y-s*.72f,p.x+s*1.15f,p.y+s*.72f),androidx.compose.ui.geometry.CornerRadius(s*.72f)))
        1->addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(p.x-s*1.05f,p.y-s*.72f,p.x+s*1.05f,p.y+s*.72f),androidx.compose.ui.geometry.CornerRadius(s*.14f)))
        2->{ moveTo(p.x,p.y-s*1.05f);lineTo(p.x+s*1.05f,p.y);lineTo(p.x,p.y+s*1.05f);lineTo(p.x-s*1.05f,p.y);close() }
        else->{ moveTo(p.x-s*.75f,p.y-s*.72f);lineTo(p.x+s*1.25f,p.y-s*.72f);lineTo(p.x+s*.75f,p.y+s*.72f);lineTo(p.x-s*1.25f,p.y+s*.72f);close() }
    } })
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
