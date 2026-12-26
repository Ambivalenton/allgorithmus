package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

/*
 * Small surprises that grow out of how somebody plays and learns. None of them changes the rules, none is explained in
 * the app. What is needed for them is worked out in [signs]; everything else here is drawing. All of them with their
 * triggers are listed in docs/ostereier.md.
 */

/** What the player has done, as far as the surprises care. */
@Immutable internal data class Signs(
    /** The subject with the best answers so far. Its dwarf planets carry a heart. */
    val favourite:Subject?=null,
    /** Late at night the moons wear nightcaps, early in the morning a mug floats through the cabin. */
    val night:Boolean=false,val dawn:Boolean=false,
    /** A week of learning without a gap, and a week or more without any. */
    val week:Boolean=false,val away:Boolean=false,
    /** The last three answers: all wrong, or all right and very fast. */
    val stuck:Boolean=false,val swift:Boolean=false,
    /** The last answer took its time and was right. */
    val thorough:Boolean=false,
    /** A rehearsal with the best mark, and an exam today or tomorrow. */
    val scholar:Boolean=false,val clover:Boolean=false,
    /** Right answers in a row on this flight. */
    val series:Int=0,
    val days:Int=0,val satellites:Int=0)

/** Fewer answers say nothing about a subject. */
internal const val FAVOURITE_FROM=5
/** Answers after which another satellite is launched. */
internal val SATELLITES=listOf(100,500,1000)
internal const val COMET_SERIES=5
/** The points of the best school mark. */
private const val TOP_MARK=92

/** The subject answered best. A few lucky answers do not beat a long good record, and more practice wins a tie. */
internal fun Mind.favourite():Subject? {
    val right=IntArray(Subject.entries.size)
    val all=IntArray(Subject.entries.size)
    for(a in history) {
        val s=byId[a.id]?.let { Subject.of(it.subject) } ?: continue
        all[s.ordinal]++
        if(a.outcome>=1.0)right[s.ordinal]++
    }
    return Subject.entries.filter { all[it.ordinal]>=FAVOURITE_FROM && right[it.ordinal]>0 }
        .maxWithOrNull(compareBy({ (right[it.ordinal]+2.0)/(all[it.ordinal]+4.0) },{ all[it.ordinal] }))
}

internal fun signs(s:Save,mind:Mind,today:Long,hour:Int,favourite:Subject?=mind.favourite()):Signs {
    val last=mind.history.takeLast(3).filter { !it.card }
    fun share(a:Attempt)=mind.byId[a.id]?.let { a.ms/(1000.0*expectedSeconds(it,a.written)) }
    val latest=last.lastOrNull()
    return Signs(favourite,night=hour>=23 || hour<5,dawn=hour in 5..7,
        week=streak(s.days,today).current>=7,
        away=s.days.isNotEmpty() && today-s.days.max()>=7,
        stuck=last.size==3 && last.all { it.points<100 },
        swift=last.size==3 && last.all { a->a.outcome>=1.0 && a.ms>0 && share(a)?.let { it<.35 }==true },
        thorough=latest!=null && latest.outcome>=1.0 && share(latest)?.let { it>=1.5 }==true,
        scholar=s.meta.sheets.any { it.points>=TOP_MARK },
        clover=countdown(s.meta,today)?.let { it.second in 0L..1L }==true,
        series=s.voyage?.takeIf { !it.over }?.streak ?: 0,
        days=s.days.size,satellites=SATELLITES.count { mind.history.size>=it })
}

/** Read while drawing, so a surprise appears wherever its subject is drawn. */
internal object Eggs {
    var signs by mutableStateOf(Signs())
    /** Counts the wishes made with seven taps on the app's sign; each brings a shower of shooting stars. */
    var wishes by mutableIntStateOf(0)
}

/** Keeps [Eggs] up to date with the answers and the flight. */
@Composable internal fun WatchEggs(s:Save,mind:Mind) {
    val best=remember(mind) { mind.favourite() }
    // The ground must not change under the feet of somebody who has just landed on it.
    val busy=s.voyage?.phase.let { it==Phase.FIGHT || it==Phase.RESULT || it==Phase.ORBIT }
    val held=remember { arrayOf(best) }
    if(!busy)held[0]=best
    val now=remember(s,mind) { signs(s,mind,LocalDate.now().toEpochDay(),LocalTime.now().hour,held[0]) }
    SideEffect { Eggs.signs=now }
}

private const val TAU=(2*PI).toFloat()
private val Rim=artInk
private val Cream=Color(0xfffff6e2)

// ---- On and around the planets ----------------------------------------------------------------

/** A pennant on a planet that got its colours back without a single mistake. */
internal fun DrawScope.pennant(o:Offset,r:Float,t:Float) {
    val u=1.dp.toPx()
    val foot=o+Offset(r*.34f,-r*.90f)
    val top=foot-Offset(0f,11*u)
    drawLine(Cream,foot,top,1.3f*u,StrokeCap.Round)
    val wave=1.1f*u*sin(t*4f)
    val cloth=Path().apply {
        moveTo(top.x,top.y)
        quadraticTo(top.x+4*u,top.y+wave,top.x+8.5f*u,top.y+3*u+wave)
        quadraticTo(top.x+4*u,top.y+5*u+wave*.5f,top.x,top.y+6*u)
        close()
    }
    drawPath(cloth,enamel(artHoney,top,top+Offset(4*u,6*u)))
    bead(top,1.22f*u,artHoney)
    drawPath(cloth,Rim.copy(.5f),style=Stroke(.6f*u))
}

/** A plaster on a planet that needed a second attempt. */
internal fun DrawScope.plaster(o:Offset,r:Float) {
    val w=r*1.05f
    val h=r*.40f
    val at=o+Offset(-r*.30f,-r*.28f)
    rotate(-38f,at) {
        drawRoundRect(enamel(artPeach,at-Offset(0f,h/2),at+Offset(0f,h/2)),at-Offset(w/2,h/2),Size(w,h),CornerRadius(h/2))
        drawRoundRect(Rim.copy(.35f),at-Offset(w/2,h/2),Size(w,h),CornerRadius(h/2),style=Stroke(max(.6f,r*.05f)))
        drawRect(Color(0xfff7dcbd),at-Offset(h*.48f,h/2),Size(h*.96f,h))
        for(x in listOf(-.2f,.2f))for(y in listOf(-.2f,.2f))drawCircle(Color(0xffb98560),max(.4f,h*.07f),at+Offset(x*h,y*h))
    }
}

/** A nightcap for a moon of radius [s]. Moons too small to wear one stay bare. */
internal fun DrawScope.nightcap(p:Offset,s:Float,alpha:Float) {
    if(s<2.6.dp.toPx())return
    val cloth=Color(0xff6f8cff).copy(alpha)
    rotate(20f,p) {
        val cap=Path().apply {
            moveTo(p.x-s*.92f,p.y-s*.42f)
            quadraticTo(p.x-s*.5f,p.y-s*1.9f,p.x+s*.7f,p.y-s*1.75f)
            quadraticTo(p.x+s*1.7f,p.y-s*1.5f,p.x+s*1.55f,p.y-s*.6f)
            quadraticTo(p.x+s*1.2f,p.y-s*1.15f,p.x+s*.92f,p.y-s*.42f)
            close()
        }
        drawPath(cap,Rim.copy(.65f*alpha),style=Stroke(s*.16f,join=StrokeJoin.Round))
        drawPath(cap,cloth)
        star(p+Offset(0f,-s*1.04f),s*.39f,artHoney.copy(alpha))
        drawLine(Cream.copy(alpha),Offset(p.x-s*.95f,p.y-s*.42f),Offset(p.x+s*.95f,p.y-s*.42f),s*.34f,StrokeCap.Round)
        drawCircle(Cream.copy(alpha),s*.27f,Offset(p.x+s*1.55f,p.y-s*.45f))
    }
}

/** Programmers explain what does not work to a rubber duck. After three misses in a row one drifts by to listen. */
internal fun DrawScope.duck(o:Offset,s:Float,t:Float) {
    val at=o+Offset(0f,s*.16f*sin(t*1.1f))
    rotate(9f*sin(t*.8f),at) {
        fun p(x:Float,y:Float)=at+Offset(x,y)*s
        val body=Path().apply {
            moveTo(p(-.95f,-.10f).x,p(-.95f,-.10f).y)
            cubicTo(p(-.85f,.75f).x,p(-.85f,.75f).y,p(.75f,.85f).x,p(.75f,.85f).y,p(.80f,.05f).x,p(.80f,.05f).y)
            cubicTo(p(.55f,-.20f).x,p(.55f,-.20f).y,p(-.35f,.10f).x,p(-.35f,.10f).y,p(-.95f,-.10f).x,p(-.95f,-.10f).y)
            close()
        }
        val yellow=Color(0xffffd962)
        drawPath(body,enamel(yellow,p(0f,0f),p(.1f,.88f)))
        drawPath(body,Rim.copy(.45f),style=Stroke(s*.07f,join=StrokeJoin.Round))
        drawCircle(yellow,s*.46f,p(.34f,-.42f))
        drawCircle(Rim.copy(.45f),s*.46f,p(.34f,-.42f),style=Stroke(s*.07f))
        // The neck hides the line between head and body.
        drawCircle(yellow,s*.34f,p(.34f,-.14f))
        drawPath(Path().apply { moveTo(p(.72f,-.50f).x,p(.72f,-.50f).y);quadraticTo(p(1.18f,-.44f).x,p(1.18f,-.44f).y,p(1.12f,-.28f).x,p(1.12f,-.28f).y);quadraticTo(p(.90f,-.18f).x,p(.90f,-.18f).y,p(.72f,-.26f).x,p(.72f,-.26f).y);close() },Color(0xffff8b2c))
        drawCircle(Rim,s*.102f,p(.46f,-.52f))
        drawCircle(Cream,s*.032f,p(.43f,-.56f))
        drawOval(artRose,p(.2f,-.4f),Size(.22f*s,.115f*s))
        drawOval(artHoney,p(-.55f,-.02f),Size(s*.75f,s*.42f))
        drawArc(Color(0xffe8b400),20f,140f,false,p(-.55f,-.02f),Size(s*.75f,s*.42f),style=Stroke(s*.08f,cap=StrokeCap.Round))
        drawCircle(Color.White.copy(.7f),s*.09f,p(.18f,-.66f))
    }
}

/** Sunglasses for a world whose goal was left far behind. [down] slides them into place. They follow the curve of the globe. */
internal fun DrawScope.sunglasses(o:Offset,r:Float,down:Float) {
    if(down<=0f)return
    val a=min(1f,down*2.5f)
    withTransform({ translate(o.x,o.y-r*.10f-(1f-down)*r*1.5f);rotate(-7f*down,Offset.Zero);scale(r,r,Offset.Zero) }) {
        val black=Color(0xff14141c).copy(a)
        // One side, mirrored for the other: the outer corner rises, the lens is round below.
        fun rim(side:Float,grow:Float)=Path().apply {
            val x={ v:Float->side*(.40f+(v-.40f)*grow) };val y={ v:Float->.08f+(v-.08f)*grow }
            moveTo(x(.12f),y(-.12f))
            cubicTo(x(.30f),y(-.19f),x(.56f),y(-.21f),x(.74f),y(-.17f))
            cubicTo(x(.79f),y(-.15f),x(.77f),y(-.04f),x(.73f),y(.10f))
            cubicTo(x(.68f),y(.29f),x(.56f),y(.35f),x(.42f),y(.34f))
            cubicTo(x(.24f),y(.33f),x(.13f),y(.20f),x(.10f),y(.02f))
            cubicTo(x(.09f),y(-.06f),x(.09f),y(-.10f),x(.12f),y(-.12f));close()
        }
        // The shade they throw on the ground.
        translate(.02f,.05f) { for(side in listOf(-1f,1f))drawPath(rim(side,1f),Color.Black.copy(.22f*a)) }
        for(side in listOf(-1f,1f)) {
            // The arm runs back around the globe and gets thinner towards the edge.
            drawPath(Path().apply {
                moveTo(side*.72f,-.17f);quadraticTo(side*.88f,-.17f,side*.965f,-.12f)
                lineTo(side*.955f,-.08f);quadraticTo(side*.87f,-.10f,side*.74f,-.05f);close()
            },black)
            drawPath(rim(side,1f),black)
            val lens=rim(side,.84f)
            drawPath(lens,Brush.verticalGradient(listOf(Color(0xff232a45),Color(0xff3c5a80),Color(0xffe59a6b)),-.14f,.36f),alpha=a)
            clipPath(lens) {
                for((x,w) in listOf(-.10f to .10f,.06f to .035f))drawPath(Path().apply {
                    val m=side*.42f+x
                    moveTo(m+.12f,-.3f);lineTo(m+.12f+w,-.3f);lineTo(m-.14f+w,.4f);lineTo(m-.14f,.4f);close()
                },Color.White.copy(.26f*a))
            }
            // Light on the upper edge of the frame.
            drawPath(Path().apply { moveTo(side*.20f,-.135f);cubicTo(side*.34f,-.175f,side*.56f,-.185f,side*.70f,-.15f) },Color.White.copy(.35f*a),style=Stroke(.014f,cap=StrokeCap.Round))
        }
        drawPath(Path().apply { moveTo(-.13f,-.08f);quadraticTo(0f,-.15f,.13f,-.08f) },black,style=Stroke(.075f,cap=StrokeCap.Round))
    }
}

// ---- In the sky of the star map ---------------------------------------------------------------

/** One little satellite for every hundred, five hundred and thousand answers, around the middle of the system. */
internal fun DrawScope.satellites(count:Int,o:Offset,t:Float,front:Boolean) {
    val u=1.dp.toPx()
    for(i in 0 until count) {
        val a=t*(.34f-.07f*i)+i*2.3f
        if((sin(a)>=0f)!=front)continue
        val reach=(36f+7f*i)*u
        val p=o+Offset(cos(a)*reach,sin(a)*reach*.48f)
        rotate(24f*i-18f,p) {
            for(side in listOf(-1f,1f)) {
                val at=p+Offset(side*4.4f*u,0f)
                drawRoundRect(Color(0xff527bda),at-Offset(2.2f*u,1.6f*u),Size(4.4f*u,3.2f*u),CornerRadius(.4f*u))
                drawLine(artSky,at-Offset(0f,1.5f*u),at+Offset(0f,1.5f*u),.52f*u)
            }
            drawLine(Cream,p-Offset(3*u,0f),p+Offset(3*u,0f),.9f*u)
            drawRoundRect(Color(0xffd9dfec),p-Offset(1.7f*u,2.3f*u),Size(3.4f*u,4.6f*u),CornerRadius(u))
            bead(p,1.23f*u,artIris)
            if(sin(t*3f+i)>.75f)bead(p-Offset(0f,3.2f*u),1.1f*u,artRose)
        }
    }
}

/** The outline of a rocket. Every day of learning adds one star to it. */
private val figure=listOf(Offset(.50f,0f),Offset(.68f,.20f),Offset(.70f,.55f),Offset(.94f,.76f),Offset(.90f,.96f),Offset(.66f,.82f),
    Offset(.50f,.90f),Offset(.34f,.82f),Offset(.10f,.96f),Offset(.06f,.76f),Offset(.30f,.55f),Offset(.32f,.20f))
internal fun DrawScope.constellation(days:Int,color:Color,t:Float) {
    // One or two stars are just stars.
    if(days<3)return
    val s=62.dp.toPx()
    val at=Offset(size.width-s-26.dp.toPx(),10.dp.toPx())
    val n=min(days,figure.size)
    fun p(i:Int)=at+Offset(figure[i].x*s*.72f,figure[i].y*s)
    for(i in 1 until n)drawLine(color.copy(.20f),p(i-1),p(i),.8.dp.toPx())
    if(n==figure.size)drawLine(color.copy(.20f),p(n-1),p(0),.8.dp.toPx())
    for(i in 0 until n)drawCircle(color.copy(.55f+.25f*sin(t*(.7f+.09f*i)+i*1.9f)),(if(i%3==0)1.7f else 1.25f).dp.toPx(),p(i))
}

/** Seconds on the map without a touch until somebody comes to look. */
private const val DAWDLE=20_000L
/** How far a visitor has crossed the sky, 0 to 1. Every change of [touch] starts the wait anew. */
@Composable internal fun rememberVisitor(touch:Any?):Animatable<Float,*> {
    val calm=LocalCalm.current
    val way=remember { Animatable(0f) }
    LaunchedEffect(touch,calm) {
        way.snapTo(0f)
        if(calm)return@LaunchedEffect
        // Two visits are enough: a phone left on the table should come to rest.
        repeat(2) { delay(DAWDLE);way.snapTo(0f);way.animateTo(1f,tween(7000,easing=LinearEasing)) }
        way.snapTo(0f)
    }
    return way
}
internal fun DrawScope.saucer(way:Float,t:Float) {
    if(way<=0f || way>=1f)return
    val u=1.dp.toPx()
    // It comes in, stops in the middle to have a look, and hurries off.
    val x=if(way<.4f)way/.4f*.5f else if(way<.7f).5f else .5f+(way-.7f)/.3f*.5f
    val p=Offset(size.width*(-.08f+1.16f*x),size.height*(.20f+.03f*sin(t*2.2f)))
    val look=if(way in .42f..(.68f))sin((way-.42f)/.26f*PI.toFloat()) else 0f
    if(look>0f) {
        val beam=Path().apply { moveTo(p.x-5*u,p.y+4*u);lineTo(p.x+5*u,p.y+4*u);lineTo(p.x+20*u,p.y+58*u);lineTo(p.x-20*u,p.y+58*u);close() }
        drawPath(beam,Brush.verticalGradient(listOf(Color(0xffb9ffd9).copy(.42f*look),Color(0xffb9ffd9).copy(0f)),p.y,p.y+58*u))
    }
    rotate(if(look>0f)4f*sin(t*3f) else 9f,p) {
        drawArc(Color(0xffa8e6ff).copy(.85f),180f,180f,true,p-Offset(7*u,9*u),Size(14*u,17*u))
        drawArc(artMilk,197f,43f,false,p-Offset(6*u,8*u),Size(12*u,15*u),style=Stroke(.92f*u,cap=StrokeCap.Round))
        drawCircle(artSea,3.4f*u,p-Offset(0f,3.6f*u))
        for(e in listOf(-1.2f,1.2f))drawCircle(Rim,.75f*u,p+Offset(e*u,-4f*u))
        drawOval(Rim,p-Offset(15.7f*u,3.5f*u),Size(31.4f*u,9.3f*u))
        drawOval(enamel(artIris,p-Offset(4*u,3*u),p+Offset(2*u,4*u)),p-Offset(15*u,3f*u),Size(30*u,8f*u))
        drawOval(artLoft,p-Offset(14*u,-.35f*u),Size(28*u,4.2f*u))
        for(i in -2..2)bead(p+Offset(i*5.2f*u,1.85f*u),1.1f*u,if((t*4f).toInt().mod(5)==i+2)artHoney else artSea)
    }
}

// ---- At the window of the rocket. Design units as in Rockets.kt, the window has its middle at (0,0). ----

private val bulbs=listOf(artRose,artHoney,artSea,artSky)
private const val lampCount=14
private val lampCord=Path().apply {
    for(i in 0..lampCount) {
        val a=i*TAU/lampCount
        val p=Offset(sin(a),-cos(a))*(WINDOW+.9f)
        if(i==0)moveTo(p.x,p.y) else {
            val m=a-TAU/lampCount/2
            val q=Offset(sin(m),-cos(m))*(WINDOW+2.1f)
            quadraticTo(q.x,q.y,p.x,p.y)
        }
    }
}

/** With a wreath already in place, the weekly lights sit in the metal rim, clear of the glass. */
internal fun DrawScope.garland(t:Float,festive:Boolean) {
    val r=if(festive)(GLASS+WINDOW)*.5f else WINDOW+1.24f
    val bulb=if(festive).49f else .72f
    if(festive)drawCircle(Rim.copy(.56f),r,Offset.Zero,style=Stroke(.25f))
    else drawPath(lampCord,artLoft,style=Stroke(.26f,cap=StrokeCap.Round))
    for(i in 0 until lampCount) {
        val a=(i+.5f)*TAU/lampCount
        val p=Offset(sin(a),-cos(a))*r
        val lit=.6f+.4f*sin(t*1.8f+i*1.7f)
        val c=bulbs[i%bulbs.size]
        drawCircle(c.copy(.26f*lit),bulb*1.86f,p)
        drawCircle(Rim,bulb*1.13f,p)
        bead(p,bulb,lerp(c,Color.White,.45f*lit))
    }
}

/** Nobody looked in for a week: a web in the corner of the window, its owner on a thread. */
internal fun DrawScope.cobweb(t:Float) {
    val corner=Offset(-GLASS*.71f,-GLASS*.71f)
    val silk=Color.White.copy(.62f)
    val rays=listOf(-.62f,-.12f,.42f,.95f,1.48f,2.0f).map { Offset(cos(it),sin(it)) }
    val long=listOf(3.9f,4.7f,5.1f,5.1f,4.7f,3.9f)
    for((i,d) in rays.withIndex())drawLine(silk,corner,corner+d*long[i],.13f)
    for(k in 1..4)for(i in 0 until rays.size-1) {
        val a=corner+rays[i]*(long[i]*k/4.4f)
        val b=corner+rays[i+1]*(long[i+1]*k/4.4f)
        val sag=corner+(a+b-corner*2f)*.44f
        drawPath(Path().apply { moveTo(a.x,a.y);quadraticTo(sag.x,sag.y,b.x,b.y) },silk,style=Stroke(.11f))
    }
    val from=corner+rays[4]*(4.7f*.68f)
    val p=Offset(from.x+.3f*sin(t*.9f),from.y+2.2f+.5f*sin(t*.6f))
    drawLine(silk,from,p,.1f)
    for(side in listOf(-1f,1f))for(k in 0..2)drawLine(Color(0xff2a2438),p,p+Offset(side*(1.15f-.1f*k),-.55f+.55f*k),.14f,StrokeCap.Round)
    drawCircle(artIris,.8f,p)
    drawCircle(artLoft,.68f,p)
    for(e in listOf(-.24f,.24f))drawCircle(Color.White,.17f,p+Offset(e,.12f))
}

/** Up before everyone else: a mug floats through the cabin. */
internal fun DrawScope.mug(t:Float) {
    val p=Offset(-4.4f+.4f*sin(t*.6f),3.2f+.4f*sin(t*.9f+1f))
    rotate(14f*sin(t*.5f),p) {
        drawArc(Color(0xffff8b6b),-80f,160f,false,p+Offset(.5f,-.8f),Size(1.7f,1.7f),style=Stroke(.42f))
        drawRoundRect(Rim,p-Offset(1.44f,1.4f),Size(2.88f,3.04f),CornerRadius(.6f))
        drawRoundRect(enamel(artPeach,p-Offset(1.3f,1f),p+Offset(1.3f,1.4f)),p-Offset(1.3f,1.3f),Size(2.6f,2.8f),CornerRadius(.5f))
        star(p+Offset(0f,.2f),.92f,Cream)
        drawOval(Cream,p-Offset(1.3f,1.73f),Size(2.6f,.96f))
        drawOval(Color(0xff5a3422),p-Offset(1.15f,1.6f),Size(2.3f,.7f))
        for(k in 0..1) {
            val x=p.x-.45f+.9f*k
            drawPath(Path().apply { moveTo(x,p.y-1.8f);cubicTo(x+.7f*sin(t+k),p.y-2.5f,x-.7f*sin(t+k),p.y-3.1f,x+.2f,p.y-3.9f) },Color.White.copy(.5f),style=Stroke(.26f,cap=StrokeCap.Round))
        }
    }
}

// ---- Small things in the interface ------------------------------------------------------------

/** Nothing left in the purse but a moth. */
@Composable internal fun Moth(modifier:Modifier=Modifier) {
    val clock=LocalNebula.current
    Canvas(modifier) {
        val t=clock.value
        val s=size.minDimension
        val p=center+Offset(sin(t*1.3f)*s*.12f,cos(t*1.9f)*s*.10f)
        val open=.55f+.45f*abs(sin(t*6f))
        rotate(12f*sin(t*1.1f),p) {
            for(side in listOf(-1f,1f)) {
                val wing=Path().apply {
                    moveTo(p.x,p.y-s*.10f)
                    cubicTo(p.x+side*s*.20f*open,p.y-s*.48f,p.x+side*s*.56f*open,p.y-s*.36f,p.x+side*s*.46f*open,p.y+s*.02f)
                    cubicTo(p.x+side*s*.42f*open,p.y+s*.34f,p.x+side*s*.12f*open,p.y+s*.34f,p.x,p.y+s*.14f)
                    close()
                }
                drawPath(wing,Rim,style=Stroke(s*.06f))
                drawPath(wing,enamel(artHoney,p-Offset(0f,s*.35f),p+Offset(0f,s*.34f)))
                drawCircle(Color(0xff8a6a48),s*.06f,Offset(p.x+side*s*.28f*open,p.y-s*.10f))
                drawLine(Color(0xffd9c4a0),Offset(p.x,p.y-s*.18f),Offset(p.x+side*s*.12f,p.y-s*.42f),s*.05f,StrokeCap.Round)
            }
            drawLine(Color(0xff6d5238),Offset(p.x,p.y-s*.17f),Offset(p.x,p.y+s*.22f),s*.13f,StrokeCap.Round)
        }
    }
}

/** Whoever saves exactly this many Funken should always know where the towel is. */
internal const val ANSWER=42
@Composable internal fun Towel(modifier:Modifier=Modifier) {
    val clock=LocalNebula.current
    Canvas(modifier) {
        val s=size.minDimension
        val sway=s*.05f*sin(clock.value*2f)
        val cloth=Path().apply {
            moveTo(s*.16f,s*.12f);lineTo(s*.84f,s*.12f)
            quadraticTo(s*.80f+sway,s*.5f,s*.86f+sway,s*.90f)
            quadraticTo(s*.5f,s*.82f,s*.14f+sway,s*.90f)
            quadraticTo(s*.20f+sway,s*.5f,s*.16f,s*.12f);close()
        }
        drawPath(cloth,enamel(artSky,Offset(s*.3f,s*.12f),Offset(s*.55f,s*.9f)))
        for(y in listOf(.62f,.74f))drawLine(Color.White,Offset(s*.19f+sway,s*y),Offset(s*.81f+sway,s*y),s*.07f)
        drawLine(Cream,Offset(s*.06f,s*.12f),Offset(s*.94f,s*.12f),s*.09f,StrokeCap.Round)
    }
}

/** The last life is taken care of: a hard hat sits at a slant on the heart, so that its tip and sides stay in view. */
internal fun DrawScope.helmet() {
    val s=size.minDimension
    val shell=Color(0xffffc53d)
    val shade=Color(0xffc98a10)
    withTransform({ translate(s*.46f,s*.15f);rotate(-12f,Offset.Zero);scale(s*.86f,s*.86f,Offset.Zero) }) {
        val dome=Path().apply { moveTo(-.33f,.02f);cubicTo(-.34f,-.26f,-.17f,-.37f,0f,-.37f);cubicTo(.17f,-.37f,.34f,-.26f,.33f,.02f);close() }
        val brim=Path().apply { moveTo(-.42f,.0f);quadraticTo(0f,-.09f,.42f,.0f);quadraticTo(.50f,.05f,.43f,.09f);quadraticTo(0f,.01f,-.43f,.09f);quadraticTo(-.50f,.05f,-.42f,.0f);close() }
        // A dark edge keeps the hat apart from the heart.
        for(p in listOf(dome,brim))drawPath(p,Rim,style=Stroke(.13f,join=StrokeJoin.Round))
        drawPath(dome,Brush.horizontalGradient(listOf(Color(0xffffe08a),shell,Color(0xffeda91f)),-.33f,.33f))
        // Three ribs over the top.
        drawLine(shade,Offset(0f,-.36f),Offset(0f,-.06f),.09f,StrokeCap.Round)
        for(side in listOf(-1f,1f))drawPath(Path().apply { moveTo(side*.15f,-.30f);quadraticTo(side*.21f,-.18f,side*.20f,-.06f) },shade,style=Stroke(.05f,cap=StrokeCap.Round))
        drawPath(brim,shell)
    }
}

/** Rerolls in one shop until the die gets dizzy. */
internal const val DIZZY=4
/** Rolled too often: the die has got eyes, and they are spinning. */
@Composable internal fun DizzyDie(ink:Color,modifier:Modifier=Modifier) {
    val clock=LocalNebula.current
    Canvas(modifier) {
        val t=clock.value
        val s=size.minDimension
        rotate(9f*sin(t*2.4f)) {
            drawRoundRect(artLoft,Offset(s*.08f,s*.08f),Size(s*.84f,s*.84f),CornerRadius(s*.2f))
            drawRoundRect(ink,Offset(s*.08f,s*.08f),Size(s*.84f,s*.84f),CornerRadius(s*.2f),style=Stroke(s*.09f))
            for((i,x) in listOf(.33f,.67f).withIndex()) {
                val e=Offset(s*x,s*.42f)
                drawCircle(Color.White,s*.15f,e)
                val a=t*5f*(if(i==0)1f else -1f)
                drawCircle(Rim,s*.07f,e+Offset(cos(a),sin(a))*(s*.07f))
            }
            drawArc(artMilk,200f,140f,false,Offset(s*.36f,s*.66f),Size(s*.28f,s*.18f),style=Stroke(s*.07f,cap=StrokeCap.Round))
        }
    }
}

/** A full rack is a network: cables run between the modules and carry packets from left to right. */
internal fun DrawScope.patchCables(count:Int,tile:Float,gap:Float,t:Float) {
    for(i in 0 until count-1) {
        val x=(i+1)*tile+i*gap
        for((k,c) in listOf(Color(0xff6fe3a0),Color(0xffffd47a),Color(0xff6cc8ff)).withIndex()) {
            val y=size.height*(.36f+.14f*k)
            drawLine(lerp(c,Color.Black,.45f),Offset(x-2.dp.toPx(),y),Offset(x+gap+2.dp.toPx(),y),2.2.dp.toPx())
            val at=(t*.9f+k*.37f-i*.22f).mod(1f)*2.2f
            if(at<1f)drawCircle(lerp(c,Color.White,.45f),1.8.dp.toPx(),Offset(x+gap*at,y))
        }
    }
}

/** Slow and right deserves an audience: a snail on the upper edge of the dock. [y] is the edge it crawls on. */
internal fun DrawScope.snail(y:Float,t:Float) {
    val u=1.dp.toPx()
    val from=34*u
    val way=(size.width-2*from).coerceAtLeast(1f)
    val x=from+(t*1.8f*u+way*.18f).mod(way)
    val s=1f+.10f*sin(t*2f)
    val skin=Color(0xffe9c79a)
    withTransform({ translate(x,y) }) {
        drawPath(Path().apply {
            moveTo(-9*u*s,0f);quadraticTo(-4*u,-3.6f*u,4*u,-3*u);quadraticTo(6*u,-8*u,9*u*s,-7*u)
            quadraticTo(11.4f*u*s,-4*u,8.5f*u*s,0f);close()
        },skin)
        for(k in listOf(7.6f,9.6f)) {
            drawLine(skin,Offset(k*u*s,-6.4f*u),Offset((k+1f)*u*s,-10.4f*u),.9f*u,StrokeCap.Round)
            drawCircle(Rim,.8f*u,Offset((k+1f)*u*s,-10.6f*u))
        }
        val shell=Offset(-1.4f*u,-5.6f*u)
        drawCircle(Rim,5.75f*u,shell)
        bead(shell,5.2f*u,artIris)
        drawArc(Color(0xff6345ac),0f,300f,false,shell-Offset(3.2f*u,3.2f*u),Size(6.4f*u,6.4f*u),style=Stroke(1.1f*u,cap=StrokeCap.Round))
        drawCircle(Color(0xff6345ac),1.1f*u,shell)
    }
}

/** The square cap of a graduate, tilted on the upper left corner of what it is drawn on. */
internal fun DrawScope.mortarboard() {
    val s=size.minDimension
    withTransform({ translate(s*.13f,s*.03f);scale(.82f,.82f,Offset(s*.4f,s*.1f));rotate(-12f,Offset(s*.4f,s*.1f)) }) {
        drawArc(Color(0xff23263a),0f,180f,true,Offset(s*.20f,-s*.12f),Size(s*.42f,s*.40f))
        val top=Path().apply { moveTo(s*.41f,-s*.16f);lineTo(s*.82f,s*.04f);lineTo(s*.41f,s*.22f);lineTo(0f,s*.04f);close() }
        drawPath(top,enamel(artLoft,Offset(0f,-s*.44f),Offset(s*.2f,s*.2f)))
        drawPath(top,Cream.copy(.5f),style=Stroke(s*.02f))
        drawPath(Path().apply { moveTo(s*.41f,s*.03f);lineTo(s*.14f,s*.10f);lineTo(s*.13f,s*.32f) },Color(0xffffd47a),style=Stroke(s*.04f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        drawCircle(Color(0xffffd47a),s*.05f,Offset(s*.13f,s*.35f))
    }
}

/** Four leaves on the last evening before an exam and on the day itself. */
internal fun DrawScope.fourLeaves(t:Float) {
    val s=size.minDimension
    val leaf=Color(0xff46c088)
    drawLine(Color(0xff2f8f52),center,Offset(s*.74f,s*.98f),s*.07f,StrokeCap.Round)
    rotate(6f*sin(t*1.2f)) {
        for(i in 0..3)rotate(45f+90f*i) {
            val p=center-Offset(0f,s*.27f)
            for(k in listOf(-1f,1f))drawCircle(leaf,s*.145f,p+Offset(k*s*.105f,-s*.04f))
            drawPath(Path().apply { moveTo(center.x,center.y);lineTo(p.x-s*.235f,p.y+s*.015f);lineTo(p.x+s*.235f,p.y+s*.015f);close() },leaf)
            drawLine(Color(0xffa6f0bd),center,p,s*.03f,StrokeCap.Round)
        }
    }
}

/** Dry through the hail of questions: an open umbrella leans at the foot of the glass. */
internal fun DrawScope.umbrella(foot:Offset,s:Float) {
    val wood=Color(0xffc99a66)
    rotate(24f,foot) {
        val top=foot-Offset(0f,s)
        drawLine(wood,foot,top,s*.05f,StrokeCap.Round)
        drawArc(wood,0f,180f,false,foot-Offset(s*.18f,s*.08f),Size(s*.18f,s*.16f),style=Stroke(s*.05f,cap=StrokeCap.Round))
        val r=s*.52f
        val hood=Path().apply {
            moveTo(top.x-r,top.y+r*.72f)
            cubicTo(top.x-r*.9f,top.y-r*.25f,top.x+r*.9f,top.y-r*.25f,top.x+r,top.y+r*.72f)
            for(i in 0..3) { val x=top.x+r-r*.5f*i;quadraticTo(x-r*.25f,top.y+r*.46f,x-r*.5f,top.y+r*.72f) }
            close()
        }
        drawPath(hood,Rim,style=Stroke(s*.055f,join=StrokeJoin.Round))
        drawPath(hood,enamel(Color(0xffff708e),top,top+Offset(0f,r*.78f)))
        for(x in listOf(-.5f,0f,.5f))drawPath(Path().apply { moveTo(top.x,top.y+r*.01f);quadraticTo(top.x+r*x*.95f,top.y+r*.2f,top.x+r*x,top.y+r*.70f) },Color(0xffffb3bb),style=Stroke(s*.022f))
        drawLine(wood,top+Offset(0f,r*.02f),top-Offset(0f,r*.12f),s*.05f,StrokeCap.Round)
    }
}

/** The name of somebody from the crew was looked up in the glossary. */
internal fun lookedUp(query:String)=Concept.fold(query).let { q->Pilot.entries.firstOrNull { Concept.fold(it.title)==q } }
@Composable internal fun CrewEntry(p:Pilot,open:Boolean) {
    val calm=LocalCalm.current
    val rise=remember(p) { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(p) { if(!calm)rise.animateTo(1f,spring(.45f,220f)) }
    Row(Modifier.fillMaxWidth().padding(horizontal=18.dp).testTag("crew-entry"),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Mascot(p,Modifier.size((44+20*rise.value).dp.coerceAtLeast(1.dp)),mood=if(open)Mood.DELIGHT else Mood.CALM)
        Column(Modifier.weight(1f)) {
            Title(p.title,20,p.labelTint)
            Copy(if(open)"${p.species}. Steht in keinem Lehrbuch, hilft aber beim Lernen." else "${p.species}. Woher kennst du den Namen?",Milk,14)
        }
    }
}

/** The points hit the goal almost exactly. */
internal val Outcome.pinpoint get()=won && score<target*1.03
/** The rarer surprises wait until the player has left this system behind. */
internal const val VETERAN=5
internal const val DAZZLE=10
/** Ten times the goal with one single attempt, on a planet that was grey before. */
internal val Voyage.dazzling get()=system>VETERAN && outcome?.let { it.won && it.rival==-1 && it.score>=it.target*DAZZLE }==true &&
    fight?.let { it.played.size==1 && it.kept==0.0 }==true
/** Only one of several lives is left on a long flight. */
internal val Voyage.guarded get()=system>VETERAN && hulls==1 && hullsMax>1
