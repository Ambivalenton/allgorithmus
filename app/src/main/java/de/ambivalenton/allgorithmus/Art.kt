package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

internal val artInk=Color(0xff1e1937)
internal val artLoft=Color(0xff292e4b)
internal val artMilk=Color(0xfff5f2ff)
internal val artIris=Color(0xffc7b5ff)
internal val artSea=Color(0xff87f1d2)
internal val artHoney=Color(0xffffdc86)
internal val artRose=Color(0xffffacb0)
internal val artSky=Color(0xff94ceff)
internal val artPeach=Color(0xffffaf82)
internal val artLime=Color(0xffb9ec85)
private val artpalette=listOf(artIris,artSea,artHoney,artSky,artRose,artPeach)
internal val pilotTint=listOf(artIris,artSea,artHoney,artSky,artRose,artLime,artPeach)
val LocalWave=staticCompositionLocalOf<State<Float>?> { null }
val LocalCalm=staticCompositionLocalOf { false }

@Composable fun drift(period:Int=4000):State<Float> {
    if(LocalCalm.current)return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label="Umlauf").animateFloat(0f,1f,
        infiniteRepeatable(tween(period,easing=LinearEasing)),label="Phase")
}
internal fun String.shape()=PathParser().parsePathString(this).toPath()
private val icons=listOf(
    "M4 13A8 8 0 1 1 19 16 M4 13A8 8 0 0 0 19 16 M2 17Q-1 23 14 15Q26 8 21 7",
    "M5 4H19V20H5Z M9 9L11 11L15 7 M9 15H15",
    "M3 19V12M10 19V5M17 19V9M20 3V7M18 5H22",
    "M5 12H20M14 6L20 12L14 18",
    "M5 9L12 16L19 9",
    "M4 13L9 18L20 6",
    "M6 6L18 18M6 18L18 6",
    "M12 20L4 12C-1 5 7 1 12 7C17 1 25 5 20 12Z",
    "M12 2Q13 10 22 12Q13 13 12 22Q11 13 2 12Q11 11 12 2Z M19 2V6M17 4H21",
    "M6 4H18V21L12 17L6 21Z",
    "M5 9V20H19V9Z M8 9V7A4 4 0 0 1 16 7V9 M12 13V16",
    "M6 20H18 M4 6H20 M8 6Q8 16 12 16Q16 16 16 6 M4 6V10L8 12M20 6V10L16 12M12 16V20",
    "M4 12H20M12 4V20",
    "M12 3V16M7 11L12 16L17 11M4 17V21H20V17",
    "M9 8H20V21H9Z M5 16H4V3H15",
    "M13 2L5 14H11L10 22L20 9H14Z",
    "M5 5H19V19H5Z M8 13L11 10L14 13L18 9",
    "M7 4V20M17 4V20M3 9H11M13 15H21",
    "M4 20L5 15L17 3L21 7L9 19L4 20ZM14 6L18 10",
    "M12 2L15 9L22 12L15 15L12 22L9 15L2 12L9 9Z",
    "M5 10A8 8 0 1 1 6 18M5 4V10H11",
    "M8 16Q8 14 6 12A7 7 0 1 1 18 12Q16 14 16 16ZM10 20H14",
    "M5 9Q5 3 12 3Q19 3 19 9Q19 12 15 13Q12 14 12 16M12 20V21",
    "M4 16L7 12Q11 3 21 3Q21 13 12 17L8 20L4 16ZM6 18L3 21M14 9L15 10",
    "M3 5H21V19H3ZM7 9H8M12 9H13M17 9H18M8 15H16",
    "M4 12H20M12 4V20M5 5L19 19M5 19L19 5",
    "M4 6H11M7.5 2.5V9.5M15 6H21M5 15L10 20M10 15L5 20M15 16H21M15 20H21",
    "M3 5H21M3 12H7M17 12H21M3 19H17",
    "M3 6L6 9L10 4M14 7H21M3 16L6 19L10 14M14 17H21",
    "M4 8H18L14 4M20 16H6L10 20",
    "M12 3L4 6V12Q5 18 12 21Q19 18 20 12V6Z",
    "M20 12A8 8 0 1 1 4 12A8 8 0 1 1 20 12 M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12",
    "M7 4H17V20H7Z M4 7V18 M20 7V18",
    "M6 3H18M6 21H18M7 3Q7 10 12 12Q17 10 17 3M7 21Q7 14 12 12Q17 14 17 21",
    "M5 21V4H17L14 8L17 12H5",
    "M4 6H20V20H4Z M4 10H20 M8 3V7 M16 3V7",
    "M18 8A3 3 0 1 0 18 2A3 3 0 1 0 18 8M6 15A3 3 0 1 0 6 9A3 3 0 1 0 6 15M18 22A3 3 0 1 0 18 16A3 3 0 1 0 18 22M8.6 13.5L15.4 17.5M15.4 6.5L8.6 10.5",
    "M20 14A8 8 0 1 1 10 4A6 6 0 0 0 20 14Z",
    "M5 8H19L18 21H6Z M9 8V6A3 3 0 0 1 15 6V8",
    "M4 4H20V20H4Z M8 8H8.1 M16 8H16.1 M12 12H12.1 M8 16H8.1 M16 16H16.1",
    "M3.5 12.8L9.2 18.6L20.5 5.6",
    "M2 12Q12 3 22 12Q12 21 2 12Z M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12",
    "M5 12H19",
    "M19 12H4M10 6L4 12L10 18",
    "M17 10.5A6.5 6.5 0 1 1 4 10.5A6.5 6.5 0 1 1 17 10.5M15.3 15.3L21 21",
    "M12 3Q18 10 18 14.5A6 6 0 0 1 6 14.5Q6 10 12 3Z",
    "M4 5L11 12L4 19M12 5L19 12L12 19M22 5V19",
    "M13.5 9.9Q14.6 10.3 15.0 10.8Q15.4 11.3 15.5 12.0Q15.6 12.7 15.3 13.5Q15.0 14.4 14.2 15.2Q13.5 16.0 12.3 16.6Q11.1 17.1 9.6 17.2Q8.1 17.3 6.7 16.8Q5.2 16.3 4.2 15.0Q3.2 13.8 2.6 10.1 M10.5 14.1Q9.4 13.7 9.0 13.2Q8.6 12.7 8.5 12.0Q8.4 11.3 8.7 10.5Q9.0 9.6 9.8 8.8Q10.5 8.0 11.7 7.4Q12.9 6.9 14.4 6.8Q15.9 6.7 17.3 7.2Q18.8 7.7 19.8 9.0Q20.8 10.2 21.4 13.9 M12 11.9V12.1"
).map { it.shape() }
/** A point on the waving cloth of the finish flag: [x] and [y] run from 0 to 1. */
private fun cloth(x:Float,y:Float)=Offset(4f+18.5f*x,3.4f+11.6f*y+1.3f*sin(x*6.28f))
private fun patch(path:Path,x0:Float,x1:Float,y0:Float,y1:Float) {
    val n=8
    for(i in 0..n)cloth(x0+(x1-x0)*i/n,y0).let { if(i==0)path.moveTo(it.x,it.y) else path.lineTo(it.x,it.y) }
    for(i in n downTo 0)cloth(x0+(x1-x0)*i/n,y1).let { path.lineTo(it.x,it.y) }
    path.close()
}
private val flagRim=Path().also { patch(it,0f,1f,0f,1f) }
private val flagChecks=Path().also { for(c in 0..3)for(r in 0..2)if((c+r)%2==0)patch(it,c/4f,(c+1)/4f,r/3f,(r+1)/3f) }
object G {
    const val SWAP=29; const val SHIELD=30; const val COIN=31; const val CARDS=32; const val TIME=33; const val FLAG=34
    const val CALENDAR=35; const val SHARE=36; const val MOON=37; const val SHOP=38; const val DICE=39; /** The check mark of a running series. */ const val SERIES=40; const val EYE=41; const val MINUS=42; const val BACK=43; const val SEARCH=44
    /** The chequered flag: the goal, and nothing else. */
    const val TARGET=48
    /** A drop of colour, what a right answer brings. */
    const val DROP=45
    /** Straight to the end. */
    const val SKIP=46
    /** A small spiral: the sky of the glossary. */
    const val GALAXY=47
}
@Composable fun Glyph(i:Int,color:Color=Milk,modifier:Modifier=Modifier.size(22.dp)) {
    // Funken are a golden spark everywhere in the app.
    if(i==G.COIN){ Spark(modifier,color);return }
    Canvas(modifier) { sign(i,color) }
}
/** Sign [i] in its own 24-unit box, for scenes that scale it themselves. */
internal fun DrawScope.emblem(i:Int,color:Color)=drawPath(icons[i],color,style=Stroke(2.2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
/** The bare sign, for places whose colour changes from frame to frame. */
internal fun DrawScope.sign(i:Int,color:Color)=scale(size.minDimension/24,Offset.Zero) {
    if(i==G.TARGET) {
        drawPath(flagChecks,color)
        drawPath(flagRim,color,style=Stroke(1.5f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        drawLine(color,Offset(4f,2.5f),Offset(4f,22.5f),2.2f,StrokeCap.Round)
    } else drawPath(icons[i],color,style=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
}
/**
 * The signs of the headers never stand quite still: the galaxy turns, the sliders of the settings travel, everything
 * else sways, all of it very slowly. [t] is in seconds; at 0 every sign rests in its usual place.
 */
internal fun DrawScope.livingSign(i:Int,color:Color,t:Float) {
    val u=size.minDimension/24
    val middle=Offset(12*u,12*u)
    when(i) {
        // One turn takes half a minute. Its arms trail behind.
        G.GALAXY->rotate((-t*12f)%360f,middle) { sign(i,color) }
        // Two sliders, each at a pace of its own.
        17->scale(u,u,Offset.Zero) {
            for((k,x) in floatArrayOf(7f,17f).withIndex()) {
                val y=if(k==0)9f+3.4f*sin(t*.47f) else 15f-3.4f*sin(t*.37f)
                drawLine(color,Offset(x,4f),Offset(x,20f),2f,StrokeCap.Round)
                drawLine(color,Offset(x-4f,y),Offset(x+4f,y),2f,StrokeCap.Round)
            }
        }
        // The question mark rocks on its dot, like someone thinking.
        22->rotate(8f*sin(t*.7f),Offset(12*u,20*u)) { sign(i,color) }
        G.BACK->translate(-1.3f*u*sin(t*.8f)) { sign(i,color) }
        6->rotate(10f*sin(t*.5f),middle) { sign(i,color) }
        20->rotate(-16f*sin(t*.5f),middle) { sign(i,color) }
        9->rotate(5f*sin(t*.6f),Offset(12*u,4*u)) { sign(i,color) }
        else->sign(i,color)
    }
}
fun DrawScope.star(o:Offset,r:Float,c:Color) {
    val p=Path().apply {
        moveTo(o.x,o.y-r)
        quadraticTo(o.x,o.y,o.x+r,o.y)
        quadraticTo(o.x,o.y,o.x,o.y+r)
        quadraticTo(o.x,o.y,o.x-r,o.y)
        quadraticTo(o.x,o.y,o.x,o.y-r)
    }
    drawPath(p,c)
}
fun DrawScope.world(o:Offset,r:Float,index:Int,rings:Boolean=false,color:Color?=null) {
    val tone=color ?: artpalette[index%6]
    drawCircle(Brush.radialGradient(listOf(tone.copy(.21f),Color.Transparent),o,r*1.72f),r*1.72f,o)
    val ellipse=Path().apply { addOval(Rect(o-Offset(r,r),Size(r*2,r*2))) }
    rotate(-21f,o) {
        val corner=o-Offset(1.48f*r,.29f*r)
        val box=Size(2.96f*r,.58f*r)
        if(rings)drawOval(tone.copy(.6f),corner,box,style=Stroke(r*.105f))
        drawCircle(Brush.radialGradient(listOf(lerp(tone,artMilk,.38f),tone,lerp(tone,artInk,.68f)),
            o-Offset(.35f*r,.45f*r),r*1.5f),r,o)
        clipPath(ellipse) {
            when(index%3) {
                1->listOf(-.36f to .42f,.27f to -.42f,.51f to .17f).forEachIndexed { j,(x,y)->
                    drawCircle(artInk.copy(.14f),r*(.21f-.04f*j),o+Offset(x*r,y*r))
                }
                else->for(i in -1..1)drawArc(artMilk.copy(.22f),0f,180f,false,o+Offset(-1.3f*r,(-.84f+i*.41f)*r),
                    Size(2.6f*r,r*.83f),style=Stroke(if(i==0)r*.22f else r*.085f))
            }
        }
        if(rings)drawArc(artMilk.copy(.84f),0f,180f,false,corner,box,style=Stroke(r*.085f))
    }
}
/** A planet of a subject, used where no system body exists. Big planets carry a ring. */
@Composable fun Planet(subject:String,modifier:Modifier,rings:Boolean=false,label:String=subject) {
    val t by drift(9000+subject.length*130)
    Canvas(modifier.semantics { contentDescription=label }) {
        val r=size.minDimension*.3f
        val o=Offset(size.width/2,size.height/2+r*.06f*sin(t*6.283f))
        world(o,r,subject.length,rings,subjectColor(subject))
    }
}
@Composable fun Sky(modifier:Modifier=Modifier,decor:Boolean=true) {
    val tick by drift(8200)
    val cloud=when {
        LocalLook.current==Look.OLED->Color(0xff090c16)
        LocalLook.current==Look.POP->Color(0xff774995)
        Night.luminance()>.5f->Iris.copy(.23f)
        else->lerp(Night,Iris,.26f)
    }
    val dot=Haze
    val stars=remember { val rand=Random(87); List(86){Offset(rand.nextFloat(),rand.nextFloat())} }
    Canvas(modifier) {
        val t=tick*6.283f
        val w=size.width
        val h=size.height
        drawCircle(Brush.radialGradient(listOf(cloud,Color.Transparent),center,w*.62f),w*.62f)
        for((i,pt) in stars.withIndex()){
            val o=Offset(w*pt.x,h*pt.y)
            val col=(if(i%3==0)artHoney else dot).copy(.4f+.32f*sin(i+t))
            if(i%11==0)star(o,w*.016f,col) else drawCircle(col,w*(.001f+(i%4)*.0007f),o)
        }
        if(decor) {
            rotate(-18f) {
                drawOval(artIris.copy(.26f),Offset(w*.043f,h*.31f),Size(w*.914f,h*.39f),style=Stroke(1.dp.toPx()))
                drawOval(artIris.copy(.15f),Offset(w*-.06f,h*.22f),Size(w*1.12f,h*.55f),style=Stroke(.7.dp.toPx()))
            }
            world(Offset(w*.177f,h*(.665f+.038f*sin(t))),w*.079f,0,true)
            world(Offset(w*.82f,h*(.274f+.032f*cos(t))),w*.054f,2)
            star(Offset(w*.25f,h*.218f),w*.029f,artSea)
            star(Offset(w*.76f,h*.76f),w*.024f,artHoney)
        }
    }
}

/** The expression is shared across the hangar, table and answer feedback. */
enum class Mood(val description:String) {
    CALM("Gelassen"), HAPPY("Freut sich"), CHEER("Jubelt"), DELIGHT("Strahlt"),
    FOCUS("Konzentriert"), WORRY("Besorgt"), SAD("Enttäuscht"), FRUSTRATED("Verärgert")
}

internal fun answerMood(correct:Boolean,skipped:Boolean,count:Int):Mood=when {
    skipped->Mood.FOCUS
    correct->when((count-1).mod(3)) { 0->Mood.HAPPY;1->Mood.CHEER;else->Mood.DELIGHT }
    count%2!=0->Mood.SAD
    else->Mood.FRUSTRATED
}

private val wing="M50 25C23 36 18 13 4 21Q3 46 24 61L48 88Q58 75 78 63Q99 46 96 20C79 12 72 35 50 25".shape()
private val bitMouth="M43 52H46V54H54V52H57".shape()
private val kernelMouth="M46 51Q50 56 54 52".shape()
private val pixelMouth="M44 53Q51 56 57 50".shape()
private val softSmile="M44 51Q50 57 56 51".shape()
private val tailPath="M66 79Q91 86 87 69".shape()
private val tufts="M18 30Q17 15 23 12Q28 11 38 25L62 25Q72 11 77 12Q83 15 82 30Z".shape()
private val feather="M23 27Q21 20 24 16L32 24L28 23L28 26Z".shape()
private val finLine="M10 26Q13 37 19 41".shape()
private val crest="M28 29Q30 15 45 13Q58 11 73 22L72 30Z".shape()
private val curl="M68 80Q92 84 90 68Q88 58 80 62Q75 66 80 70".shape()
private val beak="M44 50Q50 47 56 50Q54 54 51 56Q50 57 49 56Q46 54 44 50Z".shape()
private val traderCap="M12 32Q18 19 29 18L68 16Q81 16 89 30Q90 36 83 36L19 38Q10 38 12 32Z".shape()
private val traderApron="M21 71Q25 64 34 64H67Q75 64 78 72L82 83Q81 92 70 92H31Q19 92 18 84Z".shape()
private val tealEnamel=Color(0xff267b77)
private val traderPorcelain=Color(0xffffdfaa)

private fun DrawScope.ellipse(x:Float,y:Float,w:Float,h:Float,color:Color)=drawOval(color,Offset(x,y),Size(w,h))
private fun DrawScope.block(x:Float,y:Float,w:Float,h:Float,r:Float,color:Color)=
    drawRoundRect(color,Offset(x,y),Size(w,h),CornerRadius(r))
private fun roundStroke(width:Float)=Stroke(width,cap=StrokeCap.Round,join=StrokeJoin.Round)

private enum class Eye(val width:Float,val height:Float,val radius:Float) {
    LED(6.5f,7f,1.3f), RAY(5.5f,9f,3f), OWL(10f,11f,5f), DOT(5.5f,5.5f,3f),
    GECKO(10f,8f,4f), OTTER(6.3f,7f,3.3f), SENSOR(8.5f,8f,4f), TRADER(8f,9f,4f)
}

private val pixelArch="M-4 2V-1H-2V-3H2V-1H4V2".shape()
private val pixelWink="M-4 -1H-1V1H4".shape()
private val heartEye="M0 4Q-6 0 -4 -3Q-2 -5 0 -2Q2 -5 4 -3Q6 0 0 4Z".shape()
private val featherLid="M-5 0Q0 5 5 -1L6 -3".shape()
private val wingLid="M-5 2Q-1 -4 5 -1L3 1".shape()
private val squint="M-3 -3L3 0L-3 3".shape()
private val wetLid="M-4 -2Q0 4 4 -2".shape()

/** Lids and pupils stay in eye-local coordinates, so even the special expressions follow the pilot's gaze. */
private fun DrawScope.eyes(mood:Mood,t:Float,color:Color,eye:Eye,pose:Pose?=null) {
    val blink=if(pose!=null && pose.blink>=0f)pose.blink else sin(PI.toFloat()*((t-.94f)/.06f).coerceIn(0f,1f))
    val beat=sin(t*6*PI.toFloat())
    val gasp=pose?.gasp==true
    for(i in 0..1) {
        val side=if(i==0)1f else -1f
        val gaze=if(eye==Eye.OWL).85f else 2.3f
        val x=38f+i*24f+(pose?.lookX ?: 0f)*gaze
        val y=44.5f+(pose?.lookY ?: 0f)*gaze*.75f
        translate(x,y) {
            val tilt=when(mood) {
                Mood.FRUSTRATED->if(eye==Eye.LED)0f else 16f
                Mood.SAD->-13f
                Mood.WORRY->-7f
                else->0f
            }
            val height=when {
                gasp->1.18f
                mood==Mood.FOCUS->if(eye==Eye.GECKO && i==0)1.1f else .56f
                mood==Mood.FRUSTRATED->.66f
                mood==Mood.SAD->.72f
                else->1f
            }
            rotate(side*tilt,Offset.Zero) {
                scale(1f,(1f-.87f*blink)*height,Offset.Zero) {
                    faceEye(eye,if(gasp)Mood.CALM else mood,side,color,beat)
                }
            }
            if(!gasp && blink<.8f) {
                val worried=mood==Mood.SAD || mood==Mood.WORRY
                val angry=mood==Mood.FRUSTRATED
                if((worried || angry) && eye!=Eye.LED && eye!=Eye.SENSOR) {
                    val slope=if(angry)2f else if(mood==Mood.SAD)-1.9f else -1.3f
                    val top=if(eye==Eye.OWL)-5.6f else -6.6f
                    drawLine(color,Offset(-3.6f*side,top-slope),Offset(3.6f*side,top+slope),
                        if(eye==Eye.DOT)1.2f else 1.65f,StrokeCap.Round)
                }
                if(mood==Mood.SAD && i==1 && eye in tearful)
                    ellipse(1.3f,3.8f+.5f*beat,2.4f,3.5f,artSky)
            }
        }
    }
}

private val tearful=setOf(Eye.DOT,Eye.OTTER)

private fun DrawScope.faceEye(eye:Eye,mood:Mood,side:Float,color:Color,beat:Float) {
    val right=side<0
    val wink=mood==Mood.DELIGHT && right
    fun lid(path:Path,width:Float=2.3f) {
        scale(side,1f,Offset.Zero) { drawPath(path,color,style=roundStroke(width)) }
    }
    fun open()=block(-eye.width/2,-eye.height/2,eye.width,eye.height,eye.radius,color)
    fun shine()=drawCircle(artMilk,1.08f,Offset(-1.1f,-1.45f))
    when(eye) {
        Eye.LED->scale(side,1f,Offset.Zero) {
            when {
                mood==Mood.HAPPY || mood==Mood.CHEER->drawPath(pixelArch,color,style=Stroke(2.4f))
                wink->drawPath(pixelWink,color,style=Stroke(2.4f))
                mood==Mood.DELIGHT->{
                    block(-4f,-1.4f,8f,2.8f,.3f,color)
                    block(-1.4f,-4f,2.8f,8f,.3f,color)
                }
                mood==Mood.SAD || mood==Mood.WORRY || mood==Mood.FRUSTRATED->{
                    val slope=if(mood==Mood.FRUSTRATED)2.2f else -2.2f
                    for(k in -1..1)block(2.7f*k-1.4f,k*slope-2f,2.8f,4f,.3f,color)
                    if(mood==Mood.SAD)block(-4f,4.4f,2.6f,2.6f,.2f,artSky)
                }
                else->open()
            }
        }
        Eye.RAY->when {
            wink->lid(wingLid)
            mood==Mood.CHEER || mood==Mood.DELIGHT->{
                star(Offset.Zero,6.6f+.85f*beat,color)
                drawCircle(artMilk,1.44f,Offset.Zero)
            }
            mood==Mood.HAPPY->lid(wingLid,2.5f)
            else->{ open();shine() }
        }
        Eye.OWL->when {
            wink || mood==Mood.HAPPY->lid(featherLid,2.2f)
            else->{
                open()
                val radius=when(mood) { Mood.CHEER->4f; Mood.WORRY->1.8f; Mood.FOCUS->3.6f; else->2.9f }
                drawCircle(artLoft,radius,Offset(.5f*side,0f))
                drawCircle(artMilk,1.05f,Offset(-.7f,-1.3f))
            }
        }
        Eye.DOT->when {
            mood==Mood.CHEER->drawPath(heartEye,color)
            wink || mood==Mood.HAPPY->lid(squint,2f)
            else->{open();drawCircle(artMilk,.86f,Offset(-.85f,-.9f))}
        }
        Eye.GECKO->when {
            wink->lid(squint)
            else->{
                val gaze=when(mood) {
                    Mood.CHEER->2.1f*side
                    Mood.HAPPY->1.5f*beat*side
                    Mood.FOCUS->if(right)1.9f else .4f
                    else->0f
                }
                open()
                val w=if(mood==Mood.DELIGHT || mood==Mood.CHEER)3.5f else 1.8f
                block(gaze-w/2,-3.3f,w,6.6f,w/2,artLoft)
                drawCircle(artMilk,.88f,Offset(gaze-.7f,-1.65f))
            }
        }
        Eye.OTTER->when {
            mood==Mood.HAPPY || wink->lid(wetLid)
            else->{
                if(mood==Mood.CHEER)drawCircle(color,4.3f,Offset.Zero) else open()
                shine()
                if(mood==Mood.CHEER)drawCircle(artMilk,.75f,Offset(1.5f,1f))
            }
        }
        Eye.SENSOR->{
            val radius=when(mood) { Mood.CHEER->5.2f+.45f*beat; Mood.SAD->3f; else->4.1f }
            if(wink || mood==Mood.HAPPY)drawArc(color,180f,180f,false,Offset(-4f,-3f),Size(8f,7f),style=roundStroke(2f))
            else {
                drawCircle(color,radius,Offset.Zero,style=Stroke(1.65f))
                drawCircle(color,if(mood==Mood.WORRY)1.9f else 1.05f,Offset(.75f*side,beat*.68f))
            }
        }
        Eye.TRADER->when {
            wink->lid(featherLid)
            mood==Mood.CHEER || mood==Mood.HAPPY->{
                drawCircle(color,4.65f,Offset.Zero)
                star(Offset.Zero,4.1f,artHoney)
            }
            else->{ open();shine() }
        }
    }
}

/** Outlines are compiled once, in the same 100-unit space as the helmet. */
private class Mouths(val calm:Path,happy:String,cheer:String,delight:String,focus:String,worry:String,sad:String,angry:String,surprise:String) {
    val shapes=mapOf(Mood.CALM to calm,Mood.HAPPY to happy.shape(),Mood.CHEER to cheer.shape(),
        Mood.DELIGHT to delight.shape(),Mood.FOCUS to focus.shape(),Mood.WORRY to worry.shape(),
        Mood.SAD to sad.shape(),Mood.FRUSTRATED to angry.shape())
    val gasp=surprise.shape()
}

private val mouths=mapOf(
    Eye.LED to Mouths(bitMouth,
        happy="M42 51V53H45V55H55V53H58V51",cheer="M42 51H58V55H55V58H45V55H42Z",
        delight="M43 52V54H53V52H56V50",focus="M44 53H48M51 53H56",worry="M46 54V52H54V54",
        sad="M43 56V54H46V52H54V54H57V56",angry="M43 54H47V52H53V54H57",surprise="M46 50H54V57H46Z"),
    Eye.RAY to Mouths("M47 53C47 50 53 50 53 53C53 56 47 56 47 53Z".shape(),
        happy="M43 50Q50 61 57 50",cheer="M44 50Q50 52 56 50Q50 66 44 50Z",
        delight="M45 51Q50 59 55 51",focus="M47 52L50 53L53 52",worry="M47 54Q50 50 53 54",
        sad="M44 56Q50 49 56 56",angry="M45 54L50 52L55 54",surprise="M50 49L54 53L50 58L46 53Z"),
    Eye.DOT to Mouths(kernelMouth,
        happy="M46 51C46 57 54 57 54 51",cheer="M45 51C45 60 55 60 55 51Z",
        delight="M45 52Q49 58 55 50",focus="M48 53H52",worry="M48 54Q50 51 52 54",
        sad="M46 55C46 51 54 51 54 55",angry="M46 54L48 52L51 54L54 52",surprise="M48 53C48 50 52 50 52 53C52 56 48 56 48 53Z"),
    Eye.GECKO to Mouths(pixelMouth,
        happy="M41 52Q51 58 60 49",cheer="M41 51Q51 55 60 49Q57 61 46 58Z",
        delight="M43 54Q53 55 59 50",focus="M45 53Q51 54 56 52",worry="M46 53Q51 51 56 54",
        sad="M43 55Q50 49 58 56",angry="M43 53L48 52L53 52L57 55",surprise="M45 53Q49 49 55 52Q52 58 45 53Z"),
    Eye.OTTER to Mouths(softSmile,
        happy="M43 51Q50 58 57 51",cheer="M44 50Q50 51 56 50Q54 59 46 55Z",
        delight="M45 51Q51 57 56 50",focus="M47 52H53",worry="M47 52Q50 50 53 52",
        sad="M45 53Q50 49 55 53",angry="M45 52L48 51H52L55 52",surprise="M47 52Q50 48 53 52Q50 57 47 52Z"),
    Eye.TRADER to Mouths(softSmile,
        happy="M43 51Q50 59 57 51",cheer="M43 51H57Q55 58 50 58Q45 58 43 51Z",
        delight="M44 52Q50 56 56 50L59 51",focus="M47 53L53 52",worry="M47 54Q50 52 53 54",
        sad="M44 56Q50 50 56 56",angry="M45 55Q47 52 55 53",surprise="M47 53Q50 49 53 53Q50 57 47 53Z")
)

private fun DrawScope.expressionMouth(mood:Mood,color:Color,eye:Eye,t:Float,gasp:Boolean=false) {
    val pulse=sin(t*8*PI.toFloat())
    when(eye) {
        Eye.OWL->{
            val gap=when {
                gasp->4.5f
                mood==Mood.CHEER->3.7f+.55f*pulse
                mood==Mood.HAPPY || mood==Mood.DELIGHT->2.3f
                mood==Mood.WORRY->1.5f
                else->0f
            }
            if(gap>0f)ellipse(46.4f,51f,7.2f,5.4f+gap,artPeach)
            val tilt=when(mood) { Mood.SAD->.86f; Mood.FRUSTRATED,Mood.FOCUS->.65f;else->1f }
            scale(1f,tilt,Offset(50f,50f)) { drawPath(beak,artHoney) }
            if(gap>0f)drawLine(artInk,Offset(46.5f,53f),Offset(53.5f,53f),1.25f,StrokeCap.Round)
        }
        Eye.SENSOR->{
            val energy=when(mood) {
                Mood.CALM->0f; Mood.HAPPY->2f; Mood.CHEER->3.2f; Mood.DELIGHT->2.6f
                Mood.SAD->.6f; Mood.FRUSTRATED->1.5f; Mood.FOCUS->.4f; Mood.WORRY->1f
            }
            for(i in -2..2) {
                val h=1.6f+energy*(1f+.68f*sin(t*12*PI.toFloat()+i*1.6f))
                block(49.1f+2.7f*i,53f-h/2,1.8f,h,.8f,color)
            }
        }
        else->{
            val set=mouths.getValue(eye)
            val shape=if(gasp)set.gasp else set.shapes.getValue(mood)
            val stroke=if(eye==Eye.LED)Stroke(1.9f) else roundStroke(1.75f)
            if(!gasp && mood==Mood.CHEER) {
                scale(1f,1f+.075f*pulse,Offset(50f,51f)) { drawPath(shape,color) }
                if(eye==Eye.OTTER)block(48.5f,53f,3f,2.2f,.6f,artMilk)
                if(eye==Eye.LED)block(46f,53f,8f,2f,0f,artLoft)
            } else drawPath(shape,color,style=stroke)
            if(eye==Eye.GECKO && mood==Mood.DELIGHT && !gasp)
                block(51f,53.5f,3.4f,4.4f+.9f*pulse,1.7f,artRose)
        }
    }
}

@Composable private fun portraitPulse(mood:Mood,event:Int,enabled:Boolean):State<Float> {
    val pulse=remember { Animatable(0f) }
    LaunchedEffect(mood,event,enabled) {
        pulse.snapTo(0f)
        if(enabled && mood!=Mood.CALM) {
            pulse.animateTo(1f,tween(135,easing=FastOutSlowInEasing))
            pulse.animateTo(0f,tween(650,easing=FastOutSlowInEasing))
        }
    }
    return pulse.asState()
}

private fun DrawScope.portraitMotion(t:Float,pulse:Float,mood:Mood,tallEars:Boolean=false,draw:DrawScope.()->Unit) {
    val phase=t*6.283f
    val lift=when(mood) { Mood.HAPPY,Mood.CHEER,Mood.DELIGHT->-4.5f;Mood.SAD,Mood.WORRY->3.8f;else->0f }
    val nod=when(mood) { Mood.SAD,Mood.WORRY->9f;Mood.CHEER,Mood.DELIGHT->-5f;else->0f }
    val shake=if(mood==Mood.FRUSTRATED)sin(pulse*13f)*pulse*3.2f else 0f
    val unit=size.minDimension/100
    translate((size.width-100*unit)/2,(size.height-100*unit)/2) {
        scale(unit,Offset.Zero) {
            // The cat's ear tips extend above the helmet. Keep room for them as she tilts and jumps.
            val bob=3.6f*sin(phase)+lift*pulse
            val tilt=-6f+sin(phase)*4+nod*pulse
            translate(shake,if(tallEars)1.5f+.55f*bob else bob) {
                rotate(if(tallEars).65f*tilt else tilt,Offset(50f,50f)) {
                    scale(if(tallEars).92f+.012f*pulse else 1f+.045f*pulse,Offset(50f,50f),draw)
                }
            }
        }
    }
}

private fun DrawScope.cheeks(tint:Color=artRose) {
    for(x in listOf(29f,65f))block(x,51f,6f,2.4f,1.2f,tint)
}

// Keep the fixed light and visor shapes out of the animation loop.
private val porcelain=enamel(artMilk,Offset(28f,19f),Offset(52f,71f))
private val glass=Brush.radialGradient(
    0f to Color(0xff424966),.57f to artLoft,1f to Color(0xff14142a),center=Offset(39f,33f),radius=37f)
private val glassShine="M27 37Q30 30 43 29Q33 31 30 37Z".shape()
private val suits=pilotTint.map { enamel(it,Offset(36f,64f),Offset(43f,86f)) }

private fun DrawScope.bubbleHelmet(tint:Color,earpieces:Color=artHoney) {
    // Coloured gasket, porcelain shell and recessed glass. Keep the centre clear for expressions.
    ellipse(13f,20.5f,74f,51f,artInk)
    ellipse(14f,21f,72f,49.5f,tint)
    drawOval(porcelain,Offset(15.2f,20f),Size(69.6f,47.5f))
    drawArc(Color.White,208f,80f,false,Offset(16f,21f),Size(68f,45f),style=roundStroke(2.1f))
    ellipse(19.4f,24.5f,61.2f,39.8f,lerp(tint,artInk,.34f))
    drawOval(glass,Offset(21f,26.5f),Size(58f,36.5f))
    drawArc(tint.copy(.68f),22f,52f,false,Offset(21f,26.5f),Size(58f,36.5f),style=roundStroke(1.1f))
    for(x in listOf(10f,81f)) {
        block(x-1f,38f,11f,19f,5.5f,artInk)
        block(x,39f,9f,17f,4.5f,lerp(earpieces,artInk,.32f))
        block(x,39f,8.6f,14f,4.3f,earpieces)
        block(x+1.6f,41f,2.1f,5.5f,1.05f,Color.White.copy(.65f))
        block(x+2f,50f,4.6f,1.5f,.75f,artInk.copy(.28f))
    }
    drawPath(glassShine,artMilk.copy(.58f))
    drawCircle(artMilk.copy(.65f),1f,Offset(46.4f,29.4f))
}

/** The same seams, cuffs and controls in a portrait and on the moving suit. */
private fun DrawScope.boot(x:Float,tint:Color) {
    block(x-.8f,78f,14.6f,16.8f,6.8f,artInk)
    block(x,78f,13f,16f,6f,tint)
    block(x,81f,13f,8f,3f,artInk.copy(.17f))
    block(x,85f,13f,7f,3f,artMilk)
    block(x+2f,86f,6f,2f,1f,Color.White)
}

private fun DrawScope.glove(x:Float,y:Float,w:Float,h:Float,tint:Color,up:Boolean) {
    block(x-.8f,y-.8f,w+1.6f,h+1.6f,6.8f,artInk)
    block(x,y,w,h,6f,lerp(artMilk,tint,.28f))
    block(x+.6f,y+.35f,w-2f,h-2.6f,5.6f,artMilk)
    val band=if(up)y+8f else y+h-11f
    block(x,band,w,3f,1f,tint)
    block(x,band+2f,w,1f,.5f,artInk.copy(.16f))
    block(x+2f,if(up)y+2f else y+h-5f,3f,3f,1.5f,Color.White)
}

private fun DrawScope.crewSuit(pilot:Pilot,wave:Float,pose:Pose?=null) {
    val tint=pilotTint[pilot.ordinal]
    if(pose==null) {
        boot(33f,tint)
        boot(56f,tint)
        rotate(32f,Offset(29f,71f)){glove(20f,61f,13f,22f,tint,false)}
        rotate(wave,Offset(71f,71f)){glove(66f,48f,13f,24f,tint,true)}
    } else {
        rotate(pose.legL,Offset(39.5f,80f)) { boot(33f,tint) }
        rotate(pose.legR,Offset(62.5f,80f)) { boot(56f,tint) }
        rotate(-pose.armL,Offset(31f,64f)) { glove(25f,42f,12f,26f,tint,true) }
        rotate(pose.armR,Offset(69f,64f)) { glove(63f,42f,12f,26f,tint,true) }
    }
    block(28f,56f,44f,30f,14f,artInk)
    drawRoundRect(suits[pilot.ordinal],Offset(29f,56f),Size(42f,29f),CornerRadius(13f))
    drawArc(artInk.copy(.16f),13f,154f,false,Offset(30f,58f),Size(40f,26f),style=roundStroke(2f))
    block(32f,68f,2.3f,7f,1.1f,Color.White.copy(.53f))
    block(33f,73.4f,34f,6.5f,3.2f,artLoft)
    block(35f,75.4f,30f,2.4f,1.2f,tint)
    insignia(pilot,Offset(50f,76.8f),7.1f)
}

/**
 * The pose of a figure that stands, walks and jumps on a planet. [blink] from 0 to 1 closes the eyes (negative: the
 * usual blink of the portrait), [lookX] and [lookY] move the eyes, [gasp] opens the mouth in surprise.
 */
class Pose {
    var legL=0f; var legR=0f
    var armL=155f; var armR=155f
    var lookX=0f; var lookY=0f
    var blink=-1f
    var gasp=false
}

/** Draws a pilot as a whole figure in a box of 100 units, feet at y 94. */
internal fun DrawScope.pilotFigure(pilot:Pilot,mood:Mood,t:Float,pose:Pose)=pilotPortrait(pilot,mood,t,pose)

private fun DrawScope.coin(at:Offset,r:Float) {
    drawCircle(artHoney,r,at)
    drawCircle(Color(0xff9b671c),r*.83f,at,style=Stroke(r*.15f))
    drawArc(artMilk,205f,56f,false,Offset(at.x-r*.8f,at.y-r*.8f),Size(r*1.6f,r*1.6f),style=roundStroke(r*.18f))
    star(at,r*.52f,artMilk)
}

private fun DrawScope.pilotPortrait(pilot:Pilot,mood:Mood,t:Float,pose:Pose?=null) {
    val tint=pilotTint[pilot.ordinal]
    when(pilot) {
        Pilot.LUNA->lunaTail(t)
        Pilot.VEGA->{
            drawPath(wing,artInk,style=roundStroke(2.2f))
            drawPath(wing,tint)
            scale(.84f,.72f,Offset(50f,29f)){drawPath(wing,enamel(artPeach,Offset(35f,17f),Offset(55f,64f)))}
            for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,30f)) {
                drawPath(finLine,artMilk.copy(.66f),style=roundStroke(1.8f))
                drawCircle(artMilk,1.6f,Offset(15f,27f))
                drawCircle(artMilk,.94f,Offset(19f,30f))
            }
        }
        Pilot.PIXEL->{
            drawPath(curl,artInk,style=roundStroke(9f))
            drawPath(curl,tint,style=roundStroke(7f))
            drawLine(artSea,Offset(86.7f,71f),Offset(93.3f,71f),2.6f)
            drawLine(artSky,Offset(84f,65f),Offset(84f,58.4f),2.6f)
        }
        Pilot.OTTA->{
            drawPath(tailPath,artInk,style=roundStroke(12f))
            drawPath(tailPath,tint,style=roundStroke(10f))
            drawPath(tailPath,artMilk.copy(.52f),style=roundStroke(2f))
        }
        Pilot.KERNEL->{
            // Small extra mitts give the tardigrade a silhouette of its own.
            ellipse(22f,72f,12f,12f,tint)
            ellipse(66f,72f,12f,12f,tint)
            for(x in listOf(26f,70f))ellipse(x,78f,4f,3f,artMilk.copy(.55f))
        }
        else->Unit
    }
    crewSuit(pilot,32f+16f*sin(t*6.283f)-(if(mood==Mood.CHEER || mood==Mood.DELIGHT)40f else 0f),pose)

    var eyeColor=artSea
    var mouthColor=artMilk
    val eye=when(pilot) {
        Pilot.LUNA->{
            lunaEars(t,mood)
            bubbleHelmet(tint)
            lunaFace(mood,t,pose)
            return
        }
        Pilot.BIT->{
            block(47f,10f,6f,15f,3f,artMilk)
            bead(Offset(50f,10f),6f,artHoney)
            block(9f,18f,82f,51f,15f,artInk)
            drawRoundRect(enamel(tint,Offset(30f,18f),Offset(45f,69f)),Offset(10f,19f),Size(80f,49f),CornerRadius(14f))
            block(12f,22f,76f,45f,13f,artInk.copy(.16f))
            block(22f,20.5f,23f,1.8f,.9f,Color.White.copy(.73f))
            for(i in 0..2)block(68f+4f*i,21f,2f,2f,.4f,artInk.copy(.5f))
            block(15f,25f,70f,36f,11f,artInk)
            drawRoundRect(glass,Offset(16.5f,26.5f),Size(67f,33f),CornerRadius(10f))
            for(x in listOf(5f,88f))for(y in listOf(33f,46f))block(x,y,7f,9f,3f,tint)
            drawLine(artMilk.copy(.54f),Offset(25f,32f),Offset(43f,32f),2.2f,StrokeCap.Round)
            for(x in listOf(6f,89f))block(x,35f,5f,2f,1f,Color.White.copy(.64f))
            for(i in 0..2)block(66f+i*3f,35f-i*1.6f,1.6f,1.8f+i*1.6f,.2f,artSea.copy(.65f))
            mouthColor=artSea
            Eye.LED
        }
        Pilot.VEGA->{
            bubbleHelmet(tint,artPeach)
            star(Offset(50f,22.7f),11f,Color(0xffc67441))
            star(Offset(50f,22f),9.5f,artHoney)
            star(Offset(50f,22f),4.3f,artMilk)
            eyeColor=artHoney
            Eye.RAY
        }
        Pilot.NOVA->{
            drawPath(tufts,artInk,style=roundStroke(2.1f))
            drawPath(tufts,tint)
            drawPath(feather,artMilk.copy(.66f))
            scale(-1f,1f,Offset(50f,25f)){drawPath(feather,artMilk.copy(.66f))}
            bubbleHelmet(tint,artSky)
            for(x in listOf(38f,62f)) {
                drawCircle(artSky.copy(.14f),9f,Offset(x,44f))
                drawCircle(artHoney,9.5f,Offset(x,44f),style=roundStroke(2.3f))
                drawArc(Color.White,211f,41f,false,Offset(x-9.5f,34.5f),Size(19f,19f),style=roundStroke(1.45f))
            }
            drawLine(artHoney,Offset(47f,43f),Offset(53f,43f),1.6f,StrokeCap.Round)
            eyeColor=artMilk
            Eye.OWL
        }
        Pilot.KERNEL->{
            ellipse(22f,13f,13f,21f,tint)
            ellipse(43.5f,10f,13f,22f,tint)
            ellipse(65f,13f,13f,21f,tint)
            for(x in listOf(27f,48f,70f))ellipse(x-1f,if(x==48f)12f else 15f,4.2f,4.2f,artMilk.copy(.65f))
            bubbleHelmet(tint,artRose)
            eyeColor=artRose
            Eye.DOT
        }
        Pilot.PIXEL->{
            drawPath(crest,artInk,style=roundStroke(2f))
            drawPath(crest,tint)
            drawArc(artMilk.copy(.72f),226f,56f,false,Offset(32f,14f),Size(34f,23f),style=roundStroke(1.55f))
            bubbleHelmet(tint,artLime)
            for((i,c) in listOf(artSky,artHoney,artRose).withIndex())bead(Offset(40f+i*10f,20f),2.65f,c)
            eyeColor=artLime
            Eye.GECKO
        }
        Pilot.OTTA->{
            for(x in listOf(23f,77f)) {
                drawCircle(artInk,10f,Offset(x,25f))
                drawCircle(tint,9f,Offset(x,25f))
                drawCircle(artRose,4.6f,Offset(x,25f))
            }
            bubbleHelmet(tint,artPeach)
            ellipse(23f,28f,54f,32f,Color(0xfffce4c5))
            ellipse(27f,30f,46f,13f,artPeach.copy(.42f))
            ellipse(38f,48f,24f,11.8f,Color(0xfffff4d8))
            ellipse(46f,49f,8f,4f,Color(0xff824e3f))
            ellipse(47.6f,49.6f,3f,1.25f,artMilk.copy(.8f))
            for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,50f)) {
                drawLine(artInk.copy(.68f),Offset(36f,53f),Offset(29f,54.2f),1f,StrokeCap.Round)
                drawLine(artInk.copy(.68f),Offset(36f,54.8f),Offset(32f,56.5f),1f,StrokeCap.Round)
            }
            if(pose==null)coin(Offset(80f,72f),8f)
            eyeColor=artInk
            mouthColor=artInk
            Eye.OTTER
        }
    }
    cheeks(if(pilot==Pilot.KERNEL)artPeach else artRose)
    eyes(mood,t,eyeColor,eye,pose)
    if(pilot==Pilot.KERNEL)drawCircle(artPeach,1.35f,Offset(50f,48f))
    translate(0f,if(pilot==Pilot.OTTA)3f else 0f){expressionMouth(mood,mouthColor,eye,t,pose?.gasp==true)}
}

@Composable fun Mascot(p:Pilot,modifier:Modifier,animate:Boolean=true,mood:Mood=Mood.CALM,event:Int=0) {
    val moving=animate && !LocalCalm.current
    val t by if(moving)drift(4900) else remember { mutableFloatStateOf(.1f) }
    val pulse by portraitPulse(mood,event,moving)
    Canvas(modifier.semantics {
        contentDescription=p.title
        if(mood!=Mood.CALM)stateDescription=mood.description
    }) {
        val a=t*6.283f
        portraitMotion(if(moving)t else 0f,pulse,mood,p==Pilot.LUNA) {
            pilotPortrait(p,mood,t)
            star(if(p==Pilot.LUNA)Offset(94f,21f) else Offset(84f,9f),5f+2f*cos(a),artMilk)
            if(mood==Mood.CHEER || mood==Mood.DELIGHT)star(Offset(14f,23f),3f+2f*pulse,artHoney)
        }
    }
}

internal fun DrawScope.trader(mood:Mood,t:Float,pulse:Float) {
    val brass=Color(0xffdda044)
    block(57f,8f,16f,20f,2.4f,artMilk)
    for(y in listOf(12f,16f,20f))block(60f,y,10f,1.25f,.6f,tealEnamel)
    block(30f,83f,15f,8f,3.8f,brass)
    block(55f,83f,15f,8f,3.8f,brass)
    drawPath(traderApron,tealEnamel)
    block(38f,72f,24f,10f,3f,artInk)
    block(44f,75f,12f,3f,1.5f,artHoney)
    ellipse(10f,66f,16f,13f,brass)
    ellipse(74f,62f,16f,13f,brass)
    block(15f,24f,70f,42f,16f,brass)
    block(19f,27f,62f,35f,13f,traderPorcelain)
    drawPath(traderCap,artInk,style=roundStroke(2f))
    drawPath(traderCap,enamel(tealEnamel,Offset(31f,16f),Offset(43f,38f)))
    drawArc(artSea.copy(.5f),214f,44f,false,Offset(14f,19f),Size(45f,30f),style=roundStroke(1.8f))
    star(Offset(68f,24f),5.2f,artHoney)
    drawCircle(artMilk,1.45f,Offset(68f,24f))
    for(x in listOf(29f,71f))bead(Offset(x,73f),2.3f,artHoney)
    drawLine(artSea,Offset(23f,32f),Offset(78f,29f),1.6f,StrokeCap.Round)
    block(26f,50f,6f,2.4f,1.2f,artRose)
    block(68f,50f,6f,2.4f,1.2f,artRose)
    ellipse(48f,48f,4f,2.4f,brass)
    eyes(mood,t,artInk,Eye.TRADER)
    expressionMouth(mood,artInk,Eye.TRADER,t)
    val coinLift=if(mood==Mood.CHEER || mood==Mood.DELIGHT)9f*pulse else 0f
    coin(Offset(86f,66f-coinLift),8f)
}

/** Ada guides the trial flight, Mira runs the shop. */
enum class Guide(val title:String,val role:String) { ADA("Ada","Bordintelligenz"), MIRA("Mira","Händlerin im Orbit") }

@Composable fun Face(g:Guide,modifier:Modifier,mood:Mood=Mood.CALM,event:Int=0) {
    val t by drift(5300)
    val pulse by portraitPulse(mood,event,!LocalCalm.current)
    Canvas(modifier.semantics {
        contentDescription=g.title+" · "+g.role
        if(mood!=Mood.CALM)stateDescription=mood.description
    }) {
        portraitMotion(t,pulse,mood) {
                when(g) {
                    Guide.ADA->{
                        rotate(-19f,Offset(50f,54f)) {
                            drawOval(artSea.copy(.65f),Offset(7f,44f),Size(86f,26f),style=roundStroke(1.8f))
                            star(Offset(11f,61f),4.1f,artHoney)
                        }
                        ellipse(31f,63f,38f,22f,artSea)
                        for(x in listOf(35f,54f))block(x,76f,11f,8f,4f,artMilk)
                        bead(Offset(50f,74f),3.8f,artHoney)
                        bubbleHelmet(artSea,artSea)
                        star(Offset(50f,34f),3.2f,artHoney)
                        drawCircle(artHoney,2.7f,Offset(89f,35f))
                        drawCircle(artMilk,1.15f,Offset(88f,34.2f))
                        drawArc(artSea.copy(.7f),18f,48f,false,Offset(25f,29f),Size(50f,31f),style=roundStroke(1.2f))
                        eyes(mood,t,artSea,Eye.SENSOR)
                        expressionMouth(mood,artSea,Eye.SENSOR,t)
                    }
                    Guide.MIRA->trader(mood,t,pulse)
                }
        }
    }
}

/** Six module families, six emblem shapes. */
/**
 * What a module does, readable at a glance. The large sign names what changes: a bolt for energy, a cross for the
 * multiplier, a coin for sparks, a shield for rules, rising bars for lasting growth. The small badge names how: plus
 * adds, times multiplies.
 */
@Composable fun Emblem(f:Family,color:Color,modifier:Modifier)=Canvas(modifier) { emblem(f,color) }
/** The sign of a module family, as large as the drawing area. */
internal fun DrawScope.emblem(f:Family,color:Color) {
    val s=size.minDimension
    val o=Offset(size.width/2,size.height/2)
    val r=s*.4f
    val fill=color.copy(.2f)
    val line=Stroke(s*.085f,cap=StrokeCap.Round,join=StrokeJoin.Round)
    val heavy=Stroke(s*.13f,cap=StrokeCap.Round)
    fun times(c:Offset,k:Float,stroke:Stroke,tone:Color) {
        drawLine(tone,Offset(c.x-k,c.y-k),Offset(c.x+k,c.y+k),stroke.width,StrokeCap.Round)
        drawLine(tone,Offset(c.x-k,c.y+k),Offset(c.x+k,c.y-k),stroke.width,StrokeCap.Round)
    }
    fun badge(plus:Boolean) {
        val c=Offset(o.x+r*.86f,o.y-r*.86f)
        val br=s*.17f
        drawCircle(color,br,c)
        val ink=Color(0xff0a0e1a)
        val w=s*.055f
        if(plus){ drawLine(ink,Offset(c.x-br*.55f,c.y),Offset(c.x+br*.55f,c.y),w,StrokeCap.Round)
            drawLine(ink,Offset(c.x,c.y-br*.55f),Offset(c.x,c.y+br*.55f),w,StrokeCap.Round) }
        else times(c,br*.4f,Stroke(w),ink)
    }
    when(f) {
        Family.ENERGY->{
            // A drop of colour.
            val bead=Path().apply { moveTo(o.x-r*.08f,o.y-r*.95f);cubicTo(o.x+r*.2f,o.y-r*.4f,o.x+r*.62f,o.y-r*.08f,o.x+r*.62f,o.y+r*.34f)
                cubicTo(o.x+r*.62f,o.y+r*.74f,o.x+r*.3f,o.y+r,o.x-r*.08f,o.y+r);cubicTo(o.x-r*.46f,o.y+r,o.x-r*.78f,o.y+r*.74f,o.x-r*.78f,o.y+r*.34f)
                cubicTo(o.x-r*.78f,o.y-r*.08f,o.x-r*.36f,o.y-r*.4f,o.x-r*.08f,o.y-r*.95f);close() }
            drawPath(bead,color)
            badge(true)
        }
        Family.FOCUS->{ times(Offset(o.x-r*.1f,o.y+r*.1f),r*.55f,heavy,color);badge(true) }
        Family.MULTIPLIER->{ times(Offset(o.x-r*.1f,o.y+r*.1f),r*.55f,heavy,color);badge(false) }
        Family.ECONOMY->{
            drawCircle(fill,r,o);drawCircle(color,r,o,style=line);drawCircle(color,r*.42f,o,style=Stroke(s*.07f))
        }
        Family.RULE->{
            val shield=Path().apply { moveTo(o.x,o.y-r);lineTo(o.x+r*.8f,o.y-r*.62f);lineTo(o.x+r*.8f,o.y+r*.02f)
                quadraticTo(o.x+r*.7f,o.y+r*.72f,o.x,o.y+r);quadraticTo(o.x-r*.7f,o.y+r*.72f,o.x-r*.8f,o.y+r*.02f)
                lineTo(o.x-r*.8f,o.y-r*.62f);close() }
            drawPath(shield,fill);drawPath(shield,color,style=line)
            drawLine(color,Offset(o.x,o.y-r*.55f),Offset(o.x,o.y+r*.6f),s*.07f,StrokeCap.Round)
        }
        Family.GROWTH->{
            val w=r*.42f
            for((i,h) in listOf(.55f,.95f,1.4f).withIndex()) {
                val x=o.x-r*.95f+i*(w+r*.12f)
                drawRoundRect(if(i==2)color else color.copy(.55f),Offset(x,o.y+r-h*r),Size(w,h*r),CornerRadius(s*.03f))
            }
            drawLine(color,Offset(o.x-r*.9f,o.y-r*.05f),Offset(o.x+r*.55f,o.y-r*.95f),s*.07f,StrokeCap.Round)
            val head=Path().apply { moveTo(o.x+r*.72f,o.y-r*1.05f);lineTo(o.x+r*.22f,o.y-r*1.02f);lineTo(o.x+r*.58f,o.y-r*.6f);close() }
            drawPath(head,color)
        }
    }
}

// The crest is a separate 24 × 24 pictogram for each profession; the last one belongs to the commission.
private val crests=listOf(
    "M5 19L19 5M8 6A2 2 0 1 1 4 6A2 2 0 1 1 8 6M20 17A2 2 0 1 1 16 17A2 2 0 1 1 20 17",
    "M4 20L16 8M12 5H20V13M4 3V9M1 6H7",
    "M7 3V8M16 3V8M4 8H19V12Q12 22 4 12ZM12 17V22",
    "M11 8A4 4 0 1 1 3 8A4 4 0 1 1 11 8M10 11L19 20L22 17M15 16L18 13",
    "M8 3H16V9H8ZM12 9V13M4 17V13H20V17M2 17H7V22H2ZM17 17H22V22H17Z",
    "M2 13H6L10 3L14 21L18 13H22",
    "M3 5H21V9Q16 12 21 15V19H3V15Q8 12 3 9ZM14 6V18",
    "M8 8H20V20H8ZM4 15V4H15",
    "M15 12A6 6 0 1 1 3 12A6 6 0 1 1 15 12M21 12A6 6 0 1 1 9 12A6 6 0 1 1 21 12",
    "M20 12A8 8 0 1 1 4 12A8 8 0 1 1 20 12M4 20L20 4",
    "M6 4V20M12 4V20M18 7V14L15 19",
    "M5 10Q6 1 17 6L20 9M14 9H20V3M19 14Q18 23 7 18L4 15M10 15H4V21",
    "M12 3L3 7V13Q4 18 12 22Q20 18 21 13V7ZM8 12L11 15L16 9",
    "M12 3V21M3 6H21M6 6L2 15H10ZM18 6L14 15H22Z",
    "M3 19L10 12L13 15L21 5M14 5H21V12",
    "M4 4V20H22M5 18L20 4M5 11H21",
    "M2 4H8V10H14V16H21M2 20H21",
    "M4 5H20V20H4ZM4 10H20M8 3V7M16 3V7M8 15H15",
    "M7 9V3H17V9M7 17H3V9H21V17H17M7 13H17V21H7Z",
    "M4 7L12 3L20 7V17L12 21L4 17ZM4 7L12 11L20 7M12 11V21",
    "M3 4H21L14 12V19L10 21V12Z",
    "M3 4V21M4 5H20L16 10L20 15H4",
    "M4 5H20M4 12H20M4 19H20M9 3V7M15 10V14M8 17V21",
    "M3 11L9 17L21 5M9 7L12 10",
    "M4 12A8 8 0 0 1 19 8M14 8H19V3M20 12A8 8 0 0 1 5 16M5 21V16H10",
    "M16 10A6 6 0 1 1 4 10A6 6 0 1 1 16 10M15 15L21 21M10 8V12",
    "M6 11V8A6 6 0 0 1 18 8V11M4 11H20V21H4ZM12 15V17",
    "M4 7C4 2 20 2 20 7C20 12 4 12 4 7V17C4 22 20 22 20 17V7M4 12Q12 19 20 12",
    "M5 3H19V21H5ZM9 8H15M9 13H14M9 17L15 15",
    "M3 19V5L8 10L12 3L16 10L21 5V19ZM5 15H19",
    "M4 21H14M9 21V17M5 17H13M14 3L21 10M11 6L18 13M14.5 9.5L6 18"
).map { it.shape() }
/** The colour of a rival: the colour of its subject. The examination board keeps its violet, unknown rivals a pastel. */
fun rivalColor(id:Int):Color=when(id) {
    COMMISSION_ID->artIris
    else->rivalOf(id)?.subject?.color ?: artpalette[(id+2).mod(6)]
}

/** The sign of a trade on the forehead of an Allgorithmus. The heart of the story carries the question mark it lives on. */
internal fun DrawScope.tradeSign(id:Int) {
    val line=Stroke(2.6f,cap=StrokeCap.Round,join=StrokeJoin.Round)
    if(id==HEART_ID) {
        drawPath(question,artInk,style=line)
        drawCircle(artInk,1.8f,Offset(12f,21.5f))
    } else drawPath(crests[id.coerceIn(0,crests.lastIndex)],artInk,style=line)
}
private val question="M7.5 7.5C7.5 1.5 17 1.5 16.7 7.6C16.5 11.4 12 11.2 12 16".shape()
