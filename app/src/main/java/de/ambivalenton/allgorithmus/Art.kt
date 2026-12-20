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

private val artInk=Color(0xff1e1937)
private val artLoft=Color(0xff292e4b)
private val artMilk=Color(0xfff5f2ff)
private val artIris=Color(0xffc7b5ff)
private val artSea=Color(0xff87f1d2)
private val artHoney=Color(0xffffdc86)
private val artRose=Color(0xffffacb0)
private val artSky=Color(0xff94ceff)
private val artPeach=Color(0xffffaf82)
private val artLime=Color(0xffb9ec85)
private val artpalette=listOf(artIris,artSea,artHoney,artSky,artRose,artPeach)
private val pilotTint=listOf(artIris,artSea,artHoney,artSky,artRose,artLime,artPeach)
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
    "M12 21A9 9 0 1 1 12 3A9 9 0 1 1 12 21M12 16A4 4 0 1 1 12 8A4 4 0 1 1 12 16M12 12H12.1",
    "M2 12Q12 3 22 12Q12 21 2 12Z M15 12A3 3 0 1 1 9 12A3 3 0 1 1 15 12",
    "M5 12H19",
    "M19 12H4M10 6L4 12L10 18"
).map { it.shape() }
object G {
    const val SWAP=29; const val SHIELD=30; const val COIN=31; const val CARDS=32; const val TIME=33; const val FLAG=34
    const val CALENDAR=35; const val SHARE=36; const val MOON=37; const val SHOP=38; const val DICE=39; const val TARGET=40; const val EYE=41; const val MINUS=42; const val BACK=43
}
@Composable fun Glyph(i:Int,color:Color=Milk,modifier:Modifier=Modifier.size(22.dp)) {
    // Funken are a golden spark everywhere in the app.
    if(i==G.COIN){ Spark(modifier,color);return }
    Canvas(modifier) { scale(size.minDimension/24,Offset.Zero) {
        drawPath(icons[i],color,style=Stroke(2f,cap=StrokeCap.Round,join=StrokeJoin.Round))
    } }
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
private val wideSmile="M41 51Q50 61 59 51".shape()
private val laugh="M42 51Q50 54 58 51Q57 59 50 60Q43 59 42 51Z".shape()
private val frown="M45 55Q50 50 55 55".shape()
private val grimace="M45 54Q50 52 55 54".shape()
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

private fun DrawScope.eyes(mood:Mood,t:Float,color:Color,eye:Eye,pose:Pose?=null) {
    val blink=if(pose!=null && pose.blink>=0f)1f-.9f*pose.blink else 1f-.84f*sin(PI.toFloat()*((t-.94f)/.06f).coerceIn(0f,1f))
    val wide=if(pose?.gasp==true)1.25f else 1f
    for((i,x) in listOf(38f,62f).withIndex())translate(x+(pose?.lookX ?: 0f)*2.6f,44.5f+(pose?.lookY ?: 0f)*1.8f) {
        when {
            mood==Mood.HAPPY->drawPath(happyBrow,color,style=roundStroke(2.5f))
            mood==Mood.CHEER && i==1->drawPath(happyBrow,color,style=roundStroke(2.5f))
            mood==Mood.DELIGHT && i==1->drawPath(crescentWink,color,style=roundStroke(2.4f))
            else->{
                val h=wide*eye.height*blink*when(mood) { Mood.SAD->.66f; Mood.FRUSTRATED->.74f; Mood.FOCUS->.56f;else->1f }
                val w=eye.width
                block(-w/2,-h/2,w,h,eye.radius.coerceAtMost(h/2),color)
                if(h>4f)when(eye) {
                    Eye.OWL,Eye.SENSOR->drawCircle(artLoft,h*.27f,Offset(.7f,-.2f))
                    Eye.GECKO->block(-.8f,-h*.38f,1.6f,h*.76f,.8f,artLoft)
                    Eye.OTTER,Eye.TRADER->drawCircle(artMilk,1.15f,Offset(-1.3f,-1.7f))
                    Eye.RAY->drawCircle(artMilk.copy(.8f),1f,Offset(-1f,-2f))
                    else->Unit
                }
            }
        }
        val brow=when(mood) { Mood.SAD,Mood.WORRY->-1.6f;Mood.FRUSTRATED->2.1f;else->0f }
        if(brow!=0f) {
            val slope=if(i==0)brow else -brow
            drawLine(color,Offset(-4.3f,-7f-slope),Offset(4.3f,-7f+slope),1.65f,StrokeCap.Round)
        }
    }
}

private fun DrawScope.expressionMouth(mood:Mood,color:Color,eye:Eye,gasp:Boolean=false) {
    if(gasp && eye!=Eye.OWL) {
        // Surprise: a small round mouth, the same on every face.
        ellipse(46.5f,50.5f,7f,7.5f,artInk)
        drawOval(color,Offset(46.5f,50.5f),Size(7f,7.5f),style=Stroke(1.5f))
        return
    }
    if(eye==Eye.OWL) {
        if(mood==Mood.CHEER || mood==Mood.DELIGHT)ellipse(46f,51f,8f,7f,artInk)
        drawPath(beak,artHoney)
        return
    }
    if(mood==Mood.CALM && eye==Eye.RAY) {
        drawOval(color,Offset(47f,51f),Size(6f,3.8f),style=Stroke(1.55f))
        return
    }
    if(mood==Mood.CALM && eye==Eye.SENSOR) {
        block(45f,52f,10f,2f,1f,color)
        return
    }
    val shape=when(mood) {
        Mood.HAPPY->wideSmile
        Mood.CHEER->laugh
        Mood.DELIGHT->softSmile
        Mood.SAD,Mood.WORRY->frown
        Mood.FOCUS,Mood.FRUSTRATED->grimace
        Mood.CALM->when(eye) {
            Eye.CAT->lunaMouth
            Eye.LED->bitMouth
            Eye.DOT->kernelMouth
            Eye.GECKO->pixelMouth
            else->softSmile
        }
    }
    drawPath(shape,color,style=if(mood==Mood.CHEER)Fill else roundStroke(1.75f))
    if(mood==Mood.CHEER && eye==Eye.OTTER)block(48.5f,52f,3f,2.4f,.7f,artMilk)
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
    translate(0f,if(pilot==Pilot.OTTA)3f else 0f){expressionMouth(mood,mouthColor,eye,pose?.gasp==true)}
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
    expressionMouth(mood,artInk,Eye.TRADER)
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
                        expressionMouth(mood,artSea,Eye.SENSOR)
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
                val bolt=Path().apply { moveTo(o.x+r*.2f,o.y-r*.95f);lineTo(o.x-r*.5f,o.y+r*.12f);lineTo(o.x-r*.02f,o.y+r*.12f)
                    lineTo(o.x-r*.22f,o.y+r*.95f);lineTo(o.x+r*.52f,o.y-r*.18f);lineTo(o.x+r*.04f,o.y-r*.18f);close() }
                drawPath(bolt,color)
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
/** Unit outline of a rival's corona in a 100 × 100 box: a wobbly ring, a little different for every rival. */
private val coronas=HashMap<Int,Path>()
private fun corona(id:Int)=coronas.getOrPut(id) {
    Path().apply {
        for(i in 0..180) {
            val theta=i*PI/90
            val radius=40+(4+id%4)*cos(theta*(5+id%7))
            val x=(50+radius*cos(theta)).toFloat()
            val y=(50+radius*sin(theta)).toFloat()
            if(i==0)moveTo(x,y) else lineTo(x,y)
        }
        close()
    }
}

/** The colour of a rival: the colour of its subject. The examination board keeps its violet, unknown rivals a pastel. */
fun rivalColor(id:Int):Color=when(id) {
    COMMISSION_ID->artIris
    else->rivalOf(id)?.subject?.color ?: artpalette[(id+2).mod(6)]
}

/**
 * A rival as a star with a face: wobbly corona in its subject colour, visor, expressive eyes and
 * its crest on the forehead. The examination board sits inside a dark ring. [r] is the radius of the corona,
 * [spin] turns it (one unit is a full turn), [blink] closes the eyes for a moment, [glow] lights the sky behind it.
 */
fun DrawScope.boss(o:Offset,r:Float,id:Int,color:Color=rivalColor(id),spin:Float=0f,blink:Boolean=false,glow:Color?=null) {
    if(glow!=null)drawCircle(Brush.radialGradient(listOf(glow.copy(.42f),glow.copy(.12f),Color.Transparent),o,r*2.3f),r*2.3f,o)
    val k=r/46f
    translate(o.x-50f*k,o.y-50f*k) {
        scale(k,Offset.Zero) {
            val c=Offset(50f,50f)
            if(id==COMMISSION_ID) {
                drawCircle(Color.Black,55f,c)
                rotate(-25f,c){drawOval(artHoney,Offset(-16f,41f),Size(132f,18f),style=Stroke(4f))}
            }
            rotate(spin*360,c){drawPath(corona(id),color)}
            drawCircle(lerp(color,artMilk,.32f),34f,c)
            ellipse(19f,42f,62f,32f,artMilk)
            ellipse(22f,45f,56f,26f,artInk)
            ellipse(27f,47f,46f,17f,artLoft)
            drawArc(artMilk.copy(.55f),205f,45f,false,Offset(27f,47f),Size(46f,17f),style=roundStroke(1.7f))
            val eye=lerp(color,artMilk,.32f)
            val eyeHeight=if(blink)2f else 9f
            // Rivals look grim: the top of each eye is cut off towards the nose, with a heavy brow above it.
            for(i in 0..1) {
                val x=36f+22*i
                block(x,56f-eyeHeight/2,6f,eyeHeight,3f,eye)
                val outer=if(i==0)x-1.5f else x+7.5f
                val inner=if(i==0)x+7.5f else x-1.5f
                clipPath(Path().apply { addOval(Rect(27f,47f,73f,64f)) }) {
                    drawPath(Path().apply { moveTo(outer,46f);lineTo(inner,46f);lineTo(inner,56f);lineTo(outer,51.2f);close() },artLoft)
                }
                drawLine(eye,Offset(outer-(if(i==0)1f else -1f),49.4f),Offset(inner,54.2f),2.8f,StrokeCap.Round)
            }
            translate(38f,18f) { drawPath(crests[id.coerceIn(0,crests.lastIndex)],artInk,style=Stroke(2.6f,cap=StrokeCap.Round,join=StrokeJoin.Round)) }
            when(id%3) {
                0->translate(0f,13f){expressionMouth(Mood.FRUSTRATED,artMilk,Eye.TRADER)}
                1->drawArc(artMilk,200f,140f,false,Offset(44.5f,64f),Size(11f,7f),style=roundStroke(1.7f))
                else->drawPath(Path().apply { moveTo(44.5f,67.5f);lineTo(47.5f,65f);lineTo(52.5f,65f);lineTo(55.5f,67.5f) },artMilk,style=roundStroke(1.6f))
            }
        }
    }
}

/** Rivals appear as suns with their face and crest, coloured by their subject; a star class adds its glow. */
@Composable fun Sun(id:Int,modifier:Modifier,name:String,cls:StarClass?=null) {
    val t by drift(4700+id*57)
    Canvas(modifier.semantics { contentDescription=name }) {
        boss(Offset(size.width/2,size.height/2),size.minDimension*.46f,id,spin=t,blink=t>.96f,glow=cls?.let { Color(it.tone) })
    }
}
