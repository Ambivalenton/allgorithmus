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

/** Five moods for every face: calm, happy, focused, worried and cheering. */
enum class Mood { CALM, HAPPY, FOCUS, WORRY, CHEER }

private val ear="M19 48Q13 17 20 15Q26 13 43 29L55 29Q73 12 80 15Q87 18 81 49Z".shape()
private val pink="M23 39L22 22L36 33M64 33L78 22L77 39".shape()
private val wing="M50 25C23 36 18 13 4 21Q3 46 24 61L48 88Q58 75 78 63Q99 46 96 20C79 12 72 35 50 25".shape()
private val smile="M44 51Q47 55 50 51Q53 55 56 51".shape()
private val grin="M41 51Q50 60 59 51".shape()
private val tailPath="M66 79Q91 86 87 69".shape()
private val tufts="M18 30L24 10L36 24M82 30L76 10L64 24".shape()
private val beak="M46 49L50 57L54 49Z".shape()
private val crest="M30 22Q34 4 50 8Q66 4 70 22".shape()
private val curl="M68 80Q92 84 90 68Q88 58 80 62Q75 66 80 70".shape()
private val whiskers="M28 50L14 47M28 54L14 56M72 50L86 47M72 54L86 56".shape()
private val hose="M71 30Q88 30 86 50Q84 62 72 64".shape()
private fun DrawScope.ellipse(x:Float,y:Float,w:Float,h:Float,color:Color)=drawOval(color,Offset(x,y),Size(w,h))
private fun DrawScope.block(x:Float,y:Float,w:Float,h:Float,r:Float,color:Color)=
    drawRoundRect(color,Offset(x,y),Size(w,h),CornerRadius(r))
private fun DrawScope.eyes(mood:Mood,t:Float,color:Color,square:Boolean,y:Float=45f) {
    for(x in listOf(35f,59f)) {
        when(mood) {
            Mood.HAPPY->drawArc(color,200f,140f,false,Offset(x-1f,y-4f),Size(8f,8f),style=Stroke(2.6f,cap=StrokeCap.Round))
            Mood.CHEER->star(Offset(x+3f,y),5.5f,artHoney)
            Mood.FOCUS->block(x,y-1.5f,6f,3f,1.5f,color)
            Mood.WORRY->{
                block(x+1f,y-3f,4f,7f,2f,color)
                drawLine(color,Offset(x-1f,y-8f+(if(x<50f)0f else 3f)),Offset(x+7f,y-8f+(if(x<50f)3f else 0f)),1.8f,StrokeCap.Round)
            }
            Mood.CALM->{
                val h=if(t>.956f)2f else 10f
                block(x,y-h/2,6f,h,if(square)1f else 3f,color)
            }
        }
    }
}
private fun DrawScope.mouth(mood:Mood,color:Color) {
    when(mood) {
        Mood.HAPPY,Mood.CHEER->drawPath(grin,color,style=Stroke(1.8f,cap=StrokeCap.Round))
        Mood.WORRY->drawCircle(color,2.2f,Offset(50f,55f),style=Stroke(1.5f))
        Mood.FOCUS->drawLine(color,Offset(46f,54f),Offset(54f,54f),1.6f,StrokeCap.Round)
        Mood.CALM->drawPath(smile,color,style=Stroke(1.6f))
    }
}
@Composable fun Mascot(p:Pilot,modifier:Modifier,animate:Boolean=true,mood:Mood=Mood.CALM) {
    val t by if(animate)drift(4900) else remember { mutableFloatStateOf(.1f) }
    Canvas(modifier.semantics { contentDescription=p.title }) {
        val a=t*6.283f
        val bounce=if(mood==Mood.CHEER)7f else 3.8f
        scale(size.minDimension/100,Offset.Zero) {
            translate(0f,bounce*sin(a)) {
                rotate(-6f+sin(a)*4,Offset(50f,50f)) {
                    val tint=pilotTint[p.ordinal]
                    when(p) {
                        Pilot.LUNA->drawPath(tailPath,artIris,style=Stroke(8f,cap=StrokeCap.Round))
                        Pilot.PIXEL->drawPath(curl,artLime,style=Stroke(7f,cap=StrokeCap.Round))
                        Pilot.OTTA->drawPath(tailPath,artPeach,style=Stroke(10f,cap=StrokeCap.Round))
                        else->{}
                    }
                    for(x in listOf(33f,56f)){
                        block(x,78f,13f,16f,6f,tint)
                        block(x,85f,13f,7f,3f,artMilk)
                    }
                    rotate(32f,Offset(29f,71f)){block(20f,61f,13f,22f,6f,artMilk)}
                    val wave=if(mood==Mood.CHEER)-40f else 0f
                    rotate(32f+wave+16f*sin(a),Offset(71f,71f)){block(66f,48f,13f,24f,6f,artMilk)}
                    block(29f,56f,42f,29f,13f,tint)
                    block(39f,66f,22f,15f,5f,artInk)
                    block(43f,73f,9f,3f,1f,artSea)
                    drawCircle(artHoney,1.7f,Offset(56f,74f))
                    var eye=artSea
                    var square=false
                    when(p) {
                        Pilot.LUNA->{
                            drawPath(ear,artIris);drawPath(pink,artRose)
                            ellipse(14f,22f,72f,49f,artIris)
                            ellipse(15f,20f,70f,47f,artMilk)
                            ellipse(21f,27f,58f,36f,artInk)
                            ellipse(27f,31f,45f,23f,artLoft)
                            block(11f,40f,8f,15f,4f,artHoney);block(81f,40f,8f,15f,4f,artHoney)
                            drawArc(artMilk.copy(.6f),210f,52f,false,Offset(25f,30f),Size(48f,26f),style=Stroke(2.2f,cap=StrokeCap.Round))
                            for(x in listOf(29f,65f))block(x,51f,6f,2.4f,1f,artRose)
                            mouth(mood,artMilk)
                        }
                        Pilot.BIT->{
                            block(47f,10f,6f,15f,2f,artMilk);drawCircle(artHoney,6f,Offset(50f,10f))
                            block(10f,19f,80f,49f,11f,artSea)
                            block(15f,25f,70f,36f,9f,artInk)
                            for(i in 0..3)block(3f+90f*(i%2),31f+(i/2)*12,5f,10f,1f,artSea)
                            if(mood==Mood.CALM)block(46f,52f,8f,3f,1f,artSea) else mouth(mood,artSea)
                            square=true
                        }
                        Pilot.VEGA->{
                            drawPath(wing,artHoney)
                            scale(.84f,.72f,Offset(50f,29f)){drawPath(wing,Color(0xfff58368))}
                            ellipse(21f,22f,58f,44f,artMilk)
                            ellipse(26f,28f,48f,34f,artInk)
                            star(Offset(50f,24f),11f,artHoney)
                            star(Offset(50f,24f),5f,artMilk)
                            eye=artHoney
                        }
                        Pilot.NOVA->{
                            drawPath(tufts,artSky)
                            ellipse(14f,18f,72f,52f,artSky)
                            ellipse(20f,24f,60f,42f,artMilk)
                            for(x in listOf(26f,52f)){
                                drawCircle(artInk,11f,Offset(x+12f,45f))
                                drawCircle(artHoney,11f,Offset(x+12f,45f),style=Stroke(2.4f))
                            }
                            drawLine(artHoney,Offset(49f,44f),Offset(51f,44f),2.4f)
                            drawPath(beak,artPeach)
                            eye=artMilk
                        }
                        Pilot.KERNEL->{
                            drawPath(hose,artMilk.copy(.8f),style=Stroke(4f,cap=StrokeCap.Round))
                            block(15f,14f,70f,56f,26f,artMilk)
                            block(21f,24f,58f,38f,18f,artInk)
                            drawArc(artSky.copy(.55f),200f,60f,false,Offset(25f,27f),Size(40f,26f),style=Stroke(2.4f,cap=StrokeCap.Round))
                            for(i in 0..2)drawCircle(artRose,2.4f,Offset(36f+i*14f,66f))
                            mouth(mood,artRose)
                            eye=artRose
                        }
                        Pilot.PIXEL->{
                            drawPath(crest,artLime,style=Stroke(6f,cap=StrokeCap.Round))
                            ellipse(14f,18f,72f,52f,artLime)
                            ellipse(20f,25f,60f,40f,artInk)
                            for((i,c) in listOf(artSky,artHoney,artRose).withIndex())drawCircle(c.copy(.7f),3f,Offset(30f+i*20f,22f))
                            mouth(mood,artLime)
                            eye=artLime
                        }
                        Pilot.OTTA->{
                            drawCircle(artPeach,7f,Offset(24f,24f));drawCircle(artPeach,7f,Offset(76f,24f))
                            ellipse(16f,18f,68f,52f,artPeach)
                            ellipse(26f,36f,48f,30f,artMilk)
                            ellipse(22f,26f,56f,34f,artInk.copy(.0f))
                            drawPath(whiskers,artInk.copy(.5f),style=Stroke(1.4f,cap=StrokeCap.Round))
                            ellipse(45f,47f,10f,6f,artInk)
                            drawCircle(artHoney,9f,Offset(78f,64f))
                            drawCircle(Color(0xffc8932e),9f,Offset(78f,64f),style=Stroke(1.6f))
                            star(Offset(78f,64f),4.5f,artMilk)
                            eye=artInk
                        }
                    }
                    eyes(mood,t,eye,square)
                    star(Offset(84f,9f),5f+2f*cos(a),artMilk)
                }
            }
        }
    }
}

/**
 * Mira, the trader: a fox in the same suit as the pilots, with the bubble helmet, the chest panel and the boots, so
 * she belongs to the crew. Her ears stand out of the helmet, her tail curls behind her and she holds up a spark coin.
 */
private val foxEar="M24 40Q20 12 30 8Q38 10 46 28L54 28Q62 10 70 8Q80 12 76 40Z".shape()
private val foxInner="M28 32L30 15L40 27M60 27L70 15L72 32".shape()
private val foxTail="M64 84Q94 90 92 66Q90 54 80 60".shape()
private val muzzle="M38 52Q50 66 62 52Q56 58 50 57Q44 58 38 52Z".shape()
private fun DrawScope.mira(mood:Mood,t:Float) {
    val a=t*6.283f
    val fur=artPeach
    val suit=Color(0xffd98a5f)
    rotate(-4f+sin(a)*3,Offset(50f,50f)) {
        drawPath(foxTail,fur,style=Stroke(10f,cap=StrokeCap.Round))
        drawCircle(artMilk,5f,Offset(80f,60f))
        for(x in listOf(33f,56f)){
            block(x,78f,13f,16f,6f,suit)
            block(x,85f,13f,7f,3f,artMilk)
        }
        // The left arm rests, the right one holds the coin up and swings a little.
        rotate(32f,Offset(29f,71f)){block(20f,61f,13f,22f,6f,artMilk)}
        rotate(-28f+8f*sin(a),Offset(71f,66f)){
            block(66f,44f,13f,24f,6f,artMilk)
            drawCircle(artHoney,8f,Offset(72.5f,40f))
            drawCircle(Color(0xffc8932e),8f,Offset(72.5f,40f),style=Stroke(1.6f))
            star(Offset(72.5f,40f),4f,artMilk)
        }
        block(29f,56f,42f,29f,13f,fur)
        block(39f,66f,22f,15f,5f,artInk)
        drawCircle(artHoney,3.2f,Offset(50f,73.5f))
        drawCircle(artInk,1.4f,Offset(50f,73.5f))
        drawPath(foxEar,fur);drawPath(foxInner,artMilk.copy(.85f),style=Stroke(2.2f,cap=StrokeCap.Round))
        ellipse(14f,22f,72f,49f,fur)
        ellipse(15f,20f,70f,47f,artMilk)
        ellipse(21f,27f,58f,36f,artInk)
        ellipse(27f,31f,45f,23f,artLoft)
        drawPath(muzzle,artMilk.copy(.18f))
        block(11f,40f,8f,15f,4f,artHoney);block(81f,40f,8f,15f,4f,artHoney)
        drawArc(artMilk.copy(.6f),210f,52f,false,Offset(25f,30f),Size(48f,26f),style=Stroke(2.2f,cap=StrokeCap.Round))
        drawCircle(artPeach,2.6f,Offset(50f,50f))
        eyes(mood,t,artHoney,false)
        mouth(if(mood==Mood.CALM)Mood.HAPPY else mood,artMilk)
    }
}

/** Ada guides the trial flight, Mira runs the shop. */
enum class Guide(val title:String,val role:String) { ADA("Ada","Bordintelligenz"), MIRA("Mira","Händlerin im Orbit") }
@Composable fun Face(g:Guide,modifier:Modifier,mood:Mood=Mood.CALM) {
    val t by drift(5300)
    Canvas(modifier.semantics { contentDescription=g.title+" · "+g.role }) {
        val a=t*6.283f
        scale(size.minDimension/100,Offset.Zero) {
            translate(0f,3f*sin(a)) {
                when(g) {
                    Guide.ADA->{
                        rotate(t*360f,Offset(50f,50f)) {
                            drawOval(artSea.copy(.55f),Offset(4f,38f),Size(92f,26f),style=Stroke(2.6f))
                            star(Offset(6f,51f),4f,artHoney)
                        }
                        drawCircle(artMilk,30f,Offset(50f,48f))
                        drawCircle(artInk,24f,Offset(50f,48f))
                        drawArc(artSea,200f,140f,false,Offset(30f,30f),Size(40f,40f),style=Stroke(2f,cap=StrokeCap.Round))
                        eyes(mood,t,artSea,false,46f)
                        mouth(mood,artSea)
                    }
                    Guide.MIRA->mira(mood,t)
                }
            }
        }
    }
}

/** Six module families, six emblem shapes. */
@Composable fun Emblem(f:Family,color:Color,modifier:Modifier) {
    Canvas(modifier) {
        val s=size.minDimension
        val o=Offset(size.width/2,size.height/2)
        val r=s*.42f
        val fill=color.copy(.2f)
        val line=Stroke(s*.075f,cap=StrokeCap.Round,join=StrokeJoin.Round)
        when(f) {
            Family.ENERGY->{
                drawCircle(fill,r,o);drawCircle(color,r,o,style=line)
                val bolt=Path().apply { moveTo(o.x+r*.1f,o.y-r*.62f);lineTo(o.x-r*.34f,o.y+r*.08f);lineTo(o.x+r*.04f,o.y+r*.08f)
                    lineTo(o.x-r*.1f,o.y+r*.62f);lineTo(o.x+r*.36f,o.y-r*.1f);lineTo(o.x-r*.02f,o.y-r*.1f);close() }
                drawPath(bolt,color)
            }
            Family.FOCUS->{
                val d=Path().apply { moveTo(o.x,o.y-r);lineTo(o.x+r,o.y);lineTo(o.x,o.y+r);lineTo(o.x-r,o.y);close() }
                drawPath(d,fill);drawPath(d,color,style=line);drawCircle(color,r*.22f,o)
            }
            Family.MULTIPLIER->{
                val p=Path()
                for(i in 0 until 10) {
                    val ang=-PI/2+i*PI/5
                    val rad=if(i%2==0)r else r*.45f
                    val x=o.x+(rad*cos(ang)).toFloat()
                    val y=o.y+(rad*sin(ang)).toFloat()
                    if(i==0)p.moveTo(x,y) else p.lineTo(x,y)
                }
                p.close()
                drawPath(p,fill);drawPath(p,color,style=line)
            }
            Family.ECONOMY->{
                drawCircle(fill,r,o);drawCircle(color,r,o,style=line);drawCircle(color,r*.55f,o,style=Stroke(s*.05f))
            }
            Family.RULE->{
                val p=Path().apply { moveTo(o.x-r,o.y+r*.35f);lineTo(o.x+r*.2f,o.y+r*.35f);lineTo(o.x+r*.2f,o.y+r*.8f)
                    lineTo(o.x+r,o.y);lineTo(o.x+r*.2f,o.y-r*.8f);lineTo(o.x+r*.2f,o.y-r*.35f);lineTo(o.x-r,o.y-r*.35f);close() }
                drawPath(p,fill);drawPath(p,color,style=line)
            }
            Family.GROWTH->{
                drawCircle(fill,r,o)
                val p=Path()
                for(i in 0..60) {
                    val ang=i/60.0*PI*3.2
                    val rad=r*.08f+r*.85f*i/60f
                    val x=o.x+(rad*cos(ang)).toFloat()
                    val y=o.y+(rad*sin(ang)).toFloat()
                    if(i==0)p.moveTo(x,y) else p.lineTo(x,y)
                }
                drawPath(p,color,style=line)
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
 * A rival as a star with a face: wobbly corona in its subject colour, visor, eyes with the rival's own brows and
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
            block(20f,44f,60f,28f,14f,artInk)
            for(i in 0..1) {
                val x=32f+26*i
                rotate((id%3-1)*25f*(1-2*i),Offset(x+5f,56f)){
                    block(x,52f,10f,if(blink)2f else 10f,if(id%2==0)6f else 1f,color)
                }
            }
            translate(38f,18f) { drawPath(crests[id.coerceIn(0,crests.lastIndex)],artInk,style=Stroke(2.6f,cap=StrokeCap.Round,join=StrokeJoin.Round)) }
            if(id%3==0)block(46f,65f,8f,2f,1f,artMilk)
            if(id%3==1)drawCircle(artMilk,3f,Offset(50f,65f))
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
