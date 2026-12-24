package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale

// Head-on, as seen through the helmet. Keep the two sides deliberately different.
// Large masses describe the coat first, so the markings survive even on the tiny crew keys.
private val soot=Color(0xff211d2b)
private val sable=Color(0xff403243)
private val walnut=Color(0xff704239)
private val copper=Color(0xffca7542)
private val toffee=Color(0xfff0a760)
private val biscuit=Color(0xffffd6a1)
private val snow=Color(0xfffff6e8)
private val charcoal=Color(0xff151321)
private val silk=Color(0xffddd8ee)
internal val lunaGold=Color(0xffe6da73)
private val irisLight=Color(0xffc7ea87)

private val plume="M59 81Q66 73 74 75C84 77 84 68 82 62Q88 62 91 67L91 63C101 78 87 90 76 89L78 91Q63 91 59 81Z".shape()
private val plumeTip="M81 64L81 59Q87 59 90 64L91 61Q95 66 95 73L91 70L90 76Q87 72 83 72Z".shape()
private val plumeBand="M70 75Q78 77 78 83L75 81L76 87L71 84L70 88L64 80Z".shape()
private val earShell="M18 37Q14 26 15 9Q16 6 20 8Q34 13 42 25Z".shape()
private val earBrush="M15 12Q15 9 11 4Q15 6 17 9L15 5L19 9L19 12Z".shape()
private val earVelvet="M21 32Q18 20 18 12Q26 14 35 25Z".shape()
private val earTuft="M22 30L20 17L25 22L24 19Q30 22 32 27Z".shape()
private val earGleam="M19 11Q28 14 34 21Q26 16 19 14Z".shape()

internal fun DrawScope.lunaTail(t:Float) {
    rotate(4f*kotlin.math.sin(t*6.283f),Offset(66f,80f)) {
        drawPath(plume,artIris.copy(.68f),style=Stroke(1.7f))
        drawPath(plume,sable)
        drawPath(plumeBand,walnut)
        drawPath(plumeTip,copper)
        scale(.72f,.66f,Offset(84f,61f)) { drawPath(plumeTip,toffee) }
    }
}

internal fun DrawScope.lunaEars(t:Float,mood:Mood) {
    val tilt=when(mood) {
        Mood.WORRY,Mood.SAD->-11f
        Mood.FOCUS,Mood.FRUSTRATED->-5f
        Mood.DELIGHT,Mood.CHEER->5f
        else->0f
    }
    for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,25f)) {
        // A brief flick, first one ear and then the other.
        val q=((t-.68f-i*.065f)/.12f).coerceIn(0f,1f)
        rotate(tilt-4f*kotlin.math.sin(q*6.283f),Offset(27f,28f)) {
            drawPath(earShell,artIris,style=Stroke(2.4f))
            drawPath(earShell,soot)
            drawPath(earBrush,artIris.copy(.78f),style=Stroke(.65f))
            drawPath(earBrush,soot)
            drawPath(earVelvet,if(i==0)Color(0xff916571) else Color(0xffac7171))
            drawPath(earTuft,if(i==0)Color(0xffebb2a9) else Color(0xffffbf91))
            drawPath(earGleam,if(i==0)walnut else copper)
        }
    }
}

private val head="M20 45C20 33 32 25 50 25C68 25 80 33 80 45Q80 52 75 55L77 55Q71 62 63 63Q50 68 37 63Q29 62 23 55L25 55Q20 52 20 45Z".shape()
private val ruff="M27 58C30 62 68 62 73 57Q69 66 61 68L64 68Q60 72 55 73L56 70Q53 74 49 76L45 71L45 73Q39 71 35 67L39 67Q31 65 27 58Z".shape()
private val leftFlank="M16 44L22 38L26 39L23 36Q30 37 34 42L30 42Q37 49 43 46L49 52L52 65H19Z".shape()
private val rightFlank="M56 50Q64 41 73 38L71 41L79 36L85 48L78 64H52Z".shape()
private val leftGold="M22 44L30 47L28 44Q35 48 41 48L46 51L50 49L52 63L30 61L26 54L31 55Q25 51 22 44Z".shape()
private val rightGold="M58 49Q69 47 76 43L72 48L78 46Q75 52 72 54L76 52L70 61L58 63Z".shape()
private val chin="M28 53Q35 54 40 51L52 52L67 54L63 58L70 56Q67 63 52 66Q37 65 33 60Z".shape()
private val leftPad="M31 49Q40 50 44 46L50 50L50 57Q42 63 35 56L39 56Z".shape()
private val blaze="M41 32Q47 31 50 26L49 31L46 36L45 33L40 35Z".shape()
private val brow="M56 34L59 30L58 32Q62 30 65 31L61 34Z".shape()
private val mask="M42 40Q52 36 58 39L56 43L60 45L57 45Q58 48 64 51L61 51L63 53Q59 57 53 56L50 57L48 52L46 50L47 48L43 45L45 45Z".shape()
private val chinDot="M52 59Q55 60 58 58Q57 61 59 62Q54 64 52 59Z".shape()
private val fleck="M55 48L59 50L57 50L58 52L54 50Z".shape()
private val sideburn="M23 45Q20 50 18 51L22 52L19 55L24 55L23 58Q29 62 34 61L29 52Z".shape()
private val browLight="M27 37Q31 31 39 30".shape()
private val whiskers="M33 53Q24 51 15 53M34 55Q24 55 18 59M35 57Q29 58 24 62".shape()
private val nose="M46.8 49.3Q49.6 48.2 53.1 49.3Q53.6 50.2 50 52.3Q46.3 50.5 46.8 49.3Z".shape()
private val nosePink="M46.8 49.3Q48.3 48.5 49.7 48.8L49 51.4Q46.4 50.2 46.8 49.3Z".shape()

internal fun DrawScope.lunaCoat() {
    drawPath(ruff,soot,style=Stroke(1.6f))
    drawPath(ruff,silk)
    scale(.94f,.90f,Offset(49f,60f)) { drawPath(ruff,snow) }
    drawPath(head,soot)
    clipPath(head) {
        drawPath(leftFlank,copper)
        drawPath(rightFlank,walnut)
        drawPath(leftGold,toffee)
        drawPath(rightGold,Color(0xffdf8d4e))
        drawPath(chin,biscuit)
        drawPath(leftPad,Color(0xffffc484))
        drawPath(blaze,copper)
        drawPath(brow,walnut)
        drawPath(mask,soot)
        drawPath(fleck,copper)
        drawPath(chinDot,soot)
        drawCircle(toffee,1.05f,Offset(47f,31.2f))
        drawCircle(walnut,.67f,Offset(37f,52f))
        drawCircle(walnut,.62f,Offset(39.6f,53.8f))
        drawCircle(walnut,.6f,Offset(40.9f,51.3f))
    }
    for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,55f)) {
        drawPath(sideburn,if(i==0)copper else walnut)
        drawPath(whiskers,snow.copy(.86f),style=Stroke(.78f))
    }
    drawPath(browLight,artMilk.copy(.34f),style=Stroke(1.3f))
    drawPath(nose,biscuit.copy(.7f),style=Stroke(.86f))
    drawPath(nose,charcoal)
    drawPath(nosePink,Color(0xffe68d83))
}

private val almond="M-6.7 -2.4Q-4 -6.5 1 -5.3Q6.3 -4 5.8 1.8Q4.6 5.5 -.2 5.1Q-6.4 4.6 -6.7 -2.4Z".shape()
internal fun DrawScope.lunaEye(side:Float,mood:Mood) {
    scale(side,1f,Offset.Zero) {
        drawPath(almond,charcoal,style=Stroke(2.3f))
        drawPath(almond,lunaGold)
        drawArc(irisLight,6f,168f,true,Offset(-5.3f,-3.8f),Size(10.3f,8.5f))
        val r=if(mood==Mood.FOCUS)2.25f else if(mood==Mood.WORRY)3.9f else 3.35f
        drawOval(charcoal,Offset(.46f-r,-4.65f),Size(r*2,9f))
        drawCircle(Color.White,1.43f,Offset(.4f-side*1.6f,-2.16f))
        drawCircle(snow,.66f,Offset(.5f+side*1.3f,2.1f))
    }
}
