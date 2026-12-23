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
    "M12 3Q18 10 18 14.5A6 6 0 0 1 6 14.5Q6 10 12 3Z"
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
    const val TARGET=46
    /** A drop of colour, what a right answer brings. */
    const val DROP=45
}
@Composable fun Glyph(i:Int,color:Color=Milk,modifier:Modifier=Modifier.size(22.dp)) {
    // Funken are a golden spark everywhere in the app.
    if(i==G.COIN){ Spark(modifier,color);return }
    Canvas(modifier) { sign(i,color) }
}
/** The bare sign, for places whose colour changes from frame to frame. */
internal fun DrawScope.sign(i:Int,color:Color)=scale(size.minDimension/24,Offset.Zero) {
    if(i==G.TARGET) {
        drawPath(flagChecks,color)
        drawPath(flagRim,color,style=Stroke(1.5f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        drawLine(color,Offset(4f,2.5f),Offset(4f,22.5f),2.2f,StrokeCap.Round)
    } else drawPath(icons[i],color,style=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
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

private val ear="M19 48Q13 17 20 15Q26 13 43 29L55 29Q73 12 80 15Q87 18 81 49Z".shape()
private val pink="M23 39L22 22L36 33M64 33L78 22L77 39".shape()
private val wing="M50 25C23 36 18 13 4 21Q3 46 24 61L48 88Q58 75 78 63Q99 46 96 20C79 12 72 35 50 25".shape()
private val lunaMouth="M44 51Q47 55 50 51Q53 55 56 51".shape()
private val bitMouth="M43 52H46V54H54V52H57".shape()
private val kernelMouth="M46 51Q50 56 54 52".shape()
private val pixelMouth="M44 53Q51 56 57 50".shape()
private val softSmile="M44 51Q50 57 56 51".shape()
private val happyBrow="M-4 1Q0 -6 4 1".shape()
private val crescentWink="M-4 0Q0 3 4 0".shape()
private val tailPath="M66 79Q91 86 87 69".shape()
private val tufts="M18 30Q17 15 23 12Q28 11 38 25L62 25Q72 11 77 12Q83 15 82 30Z".shape()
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
    CAT(6f,10f,3f), LED(6.5f,7f,1.3f), RAY(5.5f,9f,3f), OWL(10f,11f,5f), DOT(5.5f,5.5f,3f),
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

private val tearful=setOf(Eye.CAT,Eye.DOT,Eye.OTTER)

private fun DrawScope.faceEye(eye:Eye,mood:Mood,side:Float,color:Color,beat:Float) {
    val right=side<0
    val wink=mood==Mood.DELIGHT && right
    fun lid(path:Path,width:Float=2.3f) {
        scale(side,1f,Offset.Zero) { drawPath(path,color,style=roundStroke(width)) }
    }
    fun open()=block(-eye.width/2,-eye.height/2,eye.width,eye.height,eye.radius,color)
    fun shine()=drawCircle(artMilk,1.08f,Offset(-1.1f,-1.45f))
    when(eye) {
        Eye.CAT->when {
            mood==Mood.HAPPY || (mood==Mood.CHEER && right)->lid(happyBrow,2.5f)
            wink->lid(crescentWink)
            else->open()
        }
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
            else->open()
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
    Eye.CAT to Mouths(lunaMouth,
        happy="M41 51Q50 61 59 51",cheer="M42 51Q50 54 58 51Q57 59 50 60Q43 59 42 51Z",
        delight="M44 51Q50 57 56 51",focus="M46 54H54",worry="M46 54Q50 51 54 54",
        sad="M45 55Q50 50 55 55",angry="M44 54Q50 50 56 54",surprise="M47 54C47 49 53 49 53 54C53 59 47 59 47 54Z"),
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

private fun DrawScope.portraitMotion(t:Float,pulse:Float,mood:Mood,draw:DrawScope.()->Unit) {
    val phase=t*6.283f
    val lift=when(mood) { Mood.HAPPY,Mood.CHEER,Mood.DELIGHT->-4.5f;Mood.SAD,Mood.WORRY->3.8f;else->0f }
    val nod=when(mood) { Mood.SAD,Mood.WORRY->9f;Mood.CHEER,Mood.DELIGHT->-5f;else->0f }
    val shake=if(mood==Mood.FRUSTRATED)sin(pulse*13f)*pulse*3.2f else 0f
    val unit=size.minDimension/100
    translate((size.width-100*unit)/2,(size.height-100*unit)/2) {
        scale(unit,Offset.Zero) {
            translate(shake,3.6f*sin(phase)+lift*pulse) {
                rotate(-6f+sin(phase)*4+nod*pulse,Offset(50f,50f)) {
                    scale(1f+.045f*pulse,Offset(50f,50f),draw)
                }
            }
        }
    }
}

private fun DrawScope.cheeks(tint:Color=artRose) {
    for(x in listOf(29f,65f))block(x,51f,6f,2.4f,1.2f,tint)
}

private fun DrawScope.bubbleHelmet(tint:Color,earpieces:Color=artHoney) {
    ellipse(14f,22f,72f,49f,tint)
    ellipse(15f,20f,70f,47f,artMilk)
    ellipse(21f,27f,58f,36f,artInk)
    ellipse(27f,31f,45f,23f,artLoft)
    block(11f,40f,8f,15f,4f,earpieces)
    block(81f,40f,8f,15f,4f,earpieces)
    drawArc(artMilk.copy(.6f),210f,52f,false,Offset(25f,30f),Size(48f,26f),style=roundStroke(2.2f))
}

private fun DrawScope.crewSuit(tint:Color,wave:Float,pose:Pose?=null) {
    if(pose!=null) {
        posedSuit(tint,pose)
        return
    }
    for(x in listOf(33f,56f)){
        block(x,78f,13f,16f,6f,tint)
        block(x,85f,13f,7f,3f,artMilk)
    }
    rotate(32f,Offset(29f,71f)){block(20f,61f,13f,22f,6f,artMilk)}
    rotate(wave,Offset(71f,71f)){block(66f,48f,13f,24f,6f,artMilk)}
    block(29f,56f,42f,29f,13f,tint)
    block(39f,66f,22f,15f,5f,artInk)
    block(43f,73f,9f,3f,1.5f,artSea)
    drawCircle(artHoney,1.7f,Offset(56f,74f))
}

/**
 * A whole figure in motion: the legs swing from the hips and both arms turn at the shoulders. Angles in degrees;
 * an arm at 0 points straight up, at 160 it hangs down. The torso is the same as in the portrait.
 */
private fun DrawScope.posedSuit(tint:Color,pose:Pose) {
    for((x,a) in listOf(33f to pose.legL,56f to pose.legR))rotate(a,Offset(x+6.5f,80f)) {
        block(x,78f,13f,16f,6f,tint)
        block(x,85f,13f,7f,3f,artMilk)
    }
    rotate(-pose.armL,Offset(31f,64f)) { block(25f,42f,12f,26f,6f,artMilk) }
    rotate(pose.armR,Offset(69f,64f)) { block(63f,42f,12f,26f,6f,artMilk) }
    block(29f,56f,42f,29f,13f,tint)
    block(39f,66f,22f,15f,5f,artInk)
    block(43f,73f,9f,3f,1.5f,artSea)
    drawCircle(artHoney,1.7f,Offset(56f,74f))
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
    star(at,r*.52f,artMilk)
}

private fun DrawScope.pilotPortrait(pilot:Pilot,mood:Mood,t:Float,pose:Pose?=null) {
    val tint=pilotTint[pilot.ordinal]
    when(pilot) {
        Pilot.LUNA->drawPath(tailPath,tint,style=roundStroke(8f))
        Pilot.VEGA->{
            drawPath(wing,tint)
            scale(.84f,.72f,Offset(50f,29f)){drawPath(wing,artPeach)}
        }
        Pilot.PIXEL->drawPath(curl,tint,style=roundStroke(7f))
        Pilot.OTTA->drawPath(tailPath,tint,style=roundStroke(10f))
        Pilot.KERNEL->{
            // Small extra mitts give the tardigrade a silhouette of its own.
            ellipse(22f,72f,12f,12f,tint)
            ellipse(66f,72f,12f,12f,tint)
        }
        else->Unit
    }
    crewSuit(tint,32f+16f*sin(t*6.283f)-(if(mood==Mood.CHEER || mood==Mood.DELIGHT)40f else 0f),pose)

    var eyeColor=artSea
    var mouthColor=artMilk
    when(pilot) {
        Pilot.LUNA->{
            drawPath(ear,tint)
            drawPath(pink,artRose)
            bubbleHelmet(tint)
        }
        Pilot.BIT->{
            block(47f,10f,6f,15f,3f,artMilk)
            drawCircle(artHoney,5.5f,Offset(50f,10f))
            block(10f,19f,80f,49f,14f,tint)
            block(15f,25f,70f,36f,11f,artInk)
            block(21f,29f,58f,23f,8f,artLoft)
            for(x in listOf(5f,88f))for(y in listOf(33f,46f))block(x,y,7f,9f,3f,tint)
            drawLine(artMilk.copy(.54f),Offset(25f,32f),Offset(43f,32f),2.2f,StrokeCap.Round)
            mouthColor=artSea
        }
        Pilot.VEGA->{
            bubbleHelmet(tint,artPeach)
            star(Offset(50f,22f),9.5f,artHoney)
            star(Offset(50f,22f),4.3f,artMilk)
            eyeColor=artHoney
        }
        Pilot.NOVA->{
            drawPath(tufts,tint)
            bubbleHelmet(tint,artSky)
            for(x in listOf(38f,62f))drawCircle(artHoney,9.5f,Offset(x,44f),style=roundStroke(2.3f))
            drawLine(artHoney,Offset(47f,43f),Offset(53f,43f),1.6f,StrokeCap.Round)
            eyeColor=artMilk
        }
        Pilot.KERNEL->{
            ellipse(22f,13f,13f,21f,tint)
            ellipse(43.5f,10f,13f,22f,tint)
            ellipse(65f,13f,13f,21f,tint)
            bubbleHelmet(tint,artRose)
            eyeColor=artRose
        }
        Pilot.PIXEL->{
            drawPath(crest,tint)
            bubbleHelmet(tint,artLime)
            for((i,c) in listOf(artSky,artHoney,artRose).withIndex())drawCircle(c,2.5f,Offset(40f+i*10f,20f))
            eyeColor=artLime
        }
        Pilot.OTTA->{
            for(x in listOf(23f,77f)) {
                drawCircle(tint,9f,Offset(x,25f))
                drawCircle(artRose,4.6f,Offset(x,25f))
            }
            bubbleHelmet(tint,artPeach)
            ellipse(23f,28f,54f,32f,Color(0xfffce4c5))
            ellipse(46f,49f,8f,4f,Color(0xff824e3f))
            if(pose==null)coin(Offset(80f,72f),8f)
            eyeColor=artInk
            mouthColor=artInk
        }
    }
    val eye=when(pilot) {
        Pilot.LUNA->Eye.CAT
        Pilot.BIT->Eye.LED
        Pilot.VEGA->Eye.RAY
        Pilot.NOVA->Eye.OWL
        Pilot.KERNEL->Eye.DOT
        Pilot.PIXEL->Eye.GECKO
        Pilot.OTTA->Eye.OTTER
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
        portraitMotion(if(moving)t else 0f,pulse,mood) {
            pilotPortrait(p,mood,t)
            star(Offset(84f,9f),5f+2f*cos(a),artMilk)
            if(mood==Mood.CHEER || mood==Mood.DELIGHT)star(Offset(14f,23f),3f+2f*pulse,artHoney)
        }
    }
}

private fun DrawScope.trader(mood:Mood,t:Float,pulse:Float) {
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
    drawPath(traderCap,tealEnamel)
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
                        drawCircle(artHoney,3f,Offset(50f,74f))
                        bubbleHelmet(artSea,artSea)
                        star(Offset(50f,34f),2.1f,artHoney)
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
@Composable fun Emblem(f:Family,color:Color,modifier:Modifier) {
    Canvas(modifier) {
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

/**
 * A rival as a star with a face: corona in its subject colour, visor, grim eyes and its crest on the forehead. With its colours back it is [glad]. What
 * tells the rivals apart (corona, surface, gaze, mouth and what they wear) is in Bosses.kt. The examination board sits inside a dark ring. [r] is the radius of the corona,
 * [spin] turns it (one unit is a full turn), [blink] closes the eyes for a moment, [glow] lights the sky behind it.
 */
fun DrawScope.boss(o:Offset,r:Float,id:Int,color:Color=rivalColor(id),spin:Float=0f,blink:Boolean=false,glow:Color?=null,glad:Boolean=false) {
    if(glow!=null)drawCircle(Brush.radialGradient(listOf(glow.copy(.42f),glow.copy(.12f),Color.Transparent),o,r*2.3f),r*2.3f,o)
    val k=r/46f
    translate(o.x-50f*k,o.y-50f*k) {
        scale(k,Offset.Zero) {
            val c=Offset(50f,50f)
            if(id==COMMISSION_ID) {
                drawCircle(Color.Black,55f,c)
                rotate(-25f,c){drawOval(artHoney,Offset(-16f,41f),Size(132f,18f),style=Stroke(4f))}
            }
            val look=lookOf(id)
            bossBack(look,color,spin)
            if(look.corona==Corona.DOUBLE)rotate(-spin*360+18f,c) { scale(1.09f,c) { drawPath(coronaOf(id),color.copy(.42f)) } }
            rotate(spin*360,c){drawPath(coronaOf(id),color)}
            drawCircle(lerp(color,artMilk,.32f),34f,c)
            bossSkin(look.skin,color)
            ellipse(19f,42f,62f,32f,artMilk)
            ellipse(22f,45f,56f,26f,artInk)
            ellipse(27f,47f,46f,17f,artLoft)
            drawArc(artMilk.copy(.55f),205f,45f,false,Offset(27f,47f),Size(46f,17f),style=roundStroke(1.7f))
            // Rivals look grim and keep an eye on the pilot, first to one side, then to the other.
            if(glad)gladFace(lerp(color,artMilk,.32f)) else bossEyes(look.glare,lerp(color,artMilk,.32f),blink,1.6f*sin(spin*4*PI.toFloat()))
            translate(38f,18f) { drawPath(crests[id.coerceIn(0,crests.lastIndex)],artInk,style=Stroke(2.6f,cap=StrokeCap.Round,join=StrokeJoin.Round)) }
            if(!glad)bossMouth(look.sneer)
            bossProp(look,color,spin)
        }
    }
}

/** Rivals appear as suns with their face and crest, coloured by their subject; a star class adds its glow. */
@Composable fun Sun(id:Int,modifier:Modifier,name:String,cls:StarClass?=null,level:Float=1f) {
    val vessel=remember { Vessel() }
    val t by drift(4700+id*57)
    Canvas(modifier.semantics { contentDescription=name }) {
        revived(center,size.minDimension*.46f,level,t*9f,vessel) {
            boss(center,size.minDimension*.46f,id,spin=t,blink=t>.96f,glow=cls?.let { Color(it.tone) })
        }
    }
}
