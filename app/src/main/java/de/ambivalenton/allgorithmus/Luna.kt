package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
            drawPath(earBrush,artIris.copy(.78f),style=Stroke(.65f))
            drawPath(earShell,soot)
            drawPath(earBrush,soot)
            drawPath(earVelvet,if(i==0)Color(0xff916571) else Color(0xffac7171))
            drawPath(earTuft,if(i==0)Color(0xffebb2a9) else Color(0xffffbf91))
            drawPath(earGleam,if(i==0)walnut else copper)
        }
    }
}

private val head="M20 45C20 33 32 25 50 25C68 25 80 33 80 45Q80 52 75 55L77 55Q71 62 63 63Q50 68 37 63Q29 62 23 55L25 55Q20 52 20 45Z".shape()
private val ruff="M27 58C30 62 68 62 73 57Q69 66 61 68L64 68Q60 72 55 73L56 70Q53 74 49 76L45 71L45 73Q39 71 35 67L39 67Q31 65 27 58Z".shape()
// The patches flow in soft curves. Points around eyes and mouth quickly look like teeth or a scowl.
private val leftFlank="M16 41C23 36 31 38 35 43C38 47 43 47 46 51L50 67H16Z".shape()
private val leftGold="M16 50C25 44 34 47 38 51C43 54 47 56 52 67H16Z".shape()
private val rightFlank="M84 39C76 38 70 42 66 47C62 52 56 54 51 67H84Z".shape()
private val rightGold="M84 50C76 46 70 50 65 54C60 58 55 60 49 67H84Z".shape()
private val blaze="M46.4 24C49 23 52.4 24 52 27.4C51.6 30.6 50.4 33 48.6 35C47.8 32 45 28 46.4 24Z".shape()
private val dapple="M50 44C54 46.4 55 51.4 58.8 52.6C63 53.6 68 47.6 77 42L60 37Z".shape()
private val browLight="M27 37Q31 31 39 30".shape()
private val whiskers="M31 54Q23 52 16 53.4M32 56.6Q25 56.4 19 59".shape()
private val nose="M46.9 49.7C46.9 48.1 53.1 48.1 53.1 49.7C53.1 51.3 51.1 53 50 53C48.9 53 46.9 51.3 46.9 49.7Z".shape()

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
        drawPath(blaze,copper)
        rotate(-14f,Offset(63f,32f)) { drawOval(walnut,Offset(59.6f,30.6f),Size(6.8f,2.8f)) }
        // Two soft puffs and a chin carry the mouth, so every smile reads on one light ground.
        drawOval(biscuit,Offset(36.4f,49.4f),Size(15.4f,12.6f))
        drawOval(biscuit,Offset(48.2f,49.4f),Size(15.4f,12.6f))
        drawOval(biscuit,Offset(41f,53f),Size(18f,12f))
        drawPath(dapple,soot)
        for(x in listOf(26.4f,67.2f))drawOval(artRose.copy(.5f),Offset(x,50.4f),Size(6.4f,3.6f))
        drawCircle(copper,.6f,Offset(40.2f,54.4f))
        drawCircle(copper,.6f,Offset(42.4f,56.2f))
        drawCircle(copper,.6f,Offset(39.6f,57f))
    }
    for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,55f)) {
        drawPath(whiskers,snow.copy(.8f),style=Stroke(.7f,cap=StrokeCap.Round))
    }
    drawPath(browLight,artMilk.copy(.34f),style=Stroke(1.3f))
    drawPath(nose,Color(0xffee9a92))
    drawOval(Color.White.copy(.6f),Offset(47.9f,49.1f),Size(2f,.9f))
}

private val lidJoy="M-4.6 1.6Q0 -5 4.6 1.6".shape()
private val lidRest="M-4.6 -.4Q0 3.8 4.6 -.4".shape()

/** A closed eye: a bow for joy, a relaxed curve for a blink, a yawn or a nap. The dark edge keeps it clear on every patch. */
internal fun DrawScope.lunaLid(joy:Boolean) {
    val lid=if(joy)lidJoy else lidRest
    drawPath(lid,soot,style=Stroke(4.6f,cap=StrokeCap.Round))
    drawPath(lid,biscuit,style=Stroke(2f,cap=StrokeCap.Round))
}

/** Large round pupils: narrow slits make a cat look as if it were about to pounce. */
internal fun DrawScope.lunaEye(mood:Mood) {
    val w=5.9f
    val h=6.3f
    drawOval(charcoal,Offset(-w-1.1f,-h-1.1f),Size(2*w+2.2f,2*h+2.2f))
    drawOval(lunaGold,Offset(-w,-h),Size(2*w,2*h))
    drawArc(irisLight,8f,164f,false,Offset(-w,-h),Size(2*w,2*h))
    val r=when(mood) {
        Mood.CHEER,Mood.DELIGHT->4.5f
        Mood.WORRY,Mood.SAD->4.4f
        Mood.FOCUS,Mood.FRUSTRATED->3.4f
        else->3.8f
    }
    drawOval(charcoal,Offset(-r,-r*1.1f),Size(2*r,2.2f*r))
    drawCircle(Color.White,1.75f,Offset(-1.5f,-2.1f))
    drawCircle(snow,.85f,Offset(1.7f,1.9f))
}
