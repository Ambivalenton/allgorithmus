package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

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
private val honey=Color(0xffefcf69)
private val lime=Color(0xffcbe473)
private val apricot=Color(0xffffc57f)
private val rose=Color(0xffec8d8a)
private val lidInk=Stroke(4f,cap=StrokeCap.Round)
private val lidShine=Stroke(1.95f,cap=StrokeCap.Round)
private val lipLine=Stroke(1.36f,cap=StrokeCap.Round,join=StrokeJoin.Round)
private val hair=Stroke(.62f,cap=StrokeCap.Round)

private val plume="M59 81Q66 73 74 75C84 77 84 68 82 62Q88 62 91 67L91 63C101 78 87 90 76 89L78 91Q63 91 59 81Z".shape()
private val plumeTip="M81 64L81 59Q87 59 90 64L91 61Q95 66 95 73L91 70L90 76Q87 72 83 72Z".shape()
private val plumeBand="M70 75Q78 77 78 83L75 81L76 87L71 84L70 88L64 80Z".shape()
private val earFringe="M18 15Q20 18 23 19L21 18Q25 19 29 24Q22 20 20 22Z".shape()
private val earShell="M18 37Q14 26 15 9Q16 6 20 8Q34 13 42 25Z".shape()
private val earBrush="M15 12Q15 9 11 4Q15 6 17 9L15 5L19 9L19 12Z".shape()
private val earVelvet="M21 32Q18 20 18 12Q26 14 35 25Z".shape()
private val earTuft="M22 30L20 17L25 22L24 19Q30 22 32 27Z".shape()
private val earGleam="M19 11Q28 14 34 21Q26 16 19 14Z".shape()

internal fun DrawScope.lunaTail(t:Float) {
    rotate(4f*sin(t*6.283f),Offset(66f,80f)) {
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
        rotate(tilt-4f*sin(q*6.283f),Offset(27f,28f)) {
            drawPath(earShell,artIris,style=Stroke(2.4f))
            drawPath(earBrush,artIris.copy(.78f),style=Stroke(.65f))
            drawPath(earShell,soot)
            drawPath(earBrush,soot)
            drawPath(earVelvet,if(i==0)Color(0xff916571) else Color(0xffac7171))
            drawPath(earTuft,if(i==0)Color(0xffebb2a9) else Color(0xffffbf91))
            drawPath(earFringe,artMilk.copy(.26f))
            drawPath(earGleam,if(i==0)walnut else copper)
        }
    }
}

// The only glimpse of the white bib is *inside* the helmet. The chest panel starts at y=66.
private val bib="M38 61Q49 63 62 61Q60 64 54 65L55 64Q52 65.6 50 65.6L49 64.7L47 65.4Q40 64 38 61Z".shape()
private val head="M20 45C20 33 32 25 50 25C68 25 80 33 80 45Q80 49 81 51L78.5 51Q77 54 80 55Q76 58 71 59L73 59.6Q68 63 61 63Q50 67 38 63Q31 63 26 59L29 59Q22 58 19 54L22 54Q19 50 20 45Z".shape()

// In the photographs the flame is off centre. The two sides of the tortoiseshell coat never mirror.
private val flame="M41.5 34Q45 32 45 29.8L45.9 31Q49 29 49.8 26Q50.3 30 48.6 32L49.3 31.7Q47.8 34 46 35L45.4 33.4Q43.5 34.3 41.5 34Z".shape()
private val ember="M44.7 32.3Q47.5 31.7 48.7 29.7Q48.2 32.6 46.5 33.4Z".shape()
private val flecks="M54.6 30Q57 28.5 56.4 26Q58.4 28 59.5 27.1L59.5 30L58 29L57.1 31ZM61 33.6Q63 30.5 67 31L65.6 31.8L67.2 32Q65.3 33.6 61 33.6Z".shape()
private val leftFlank="M18 36Q21 39 27 38L25 39Q32 39 36 45L46 46L51 64L14 65Z".shape()
private val leftHoney="M17 41Q25 46 29 45L26 43Q34 47 43 47L50 57L48 67H18L25 57L19 52L24 53Z".shape()
private val leftLight="M25 47L32 49L30 47C35 49 42 46 46 50L50 53L51 63L39 64Q33 62 30 58L34 59Q29 55 27 52L31 53Z".shape()
private val rightFlank="M53 51Q64 44 71 39L70 41L83 34V66L50 67Z".shape()
private val rightHoney="M57 48C63 50 72 43 74 42L71 46Q75 45 81 42L77 50L74 53L79 52L70 60L59 63Z".shape()
private val rightLight="M57 55Q64 50 70 48L68 50Q73 48 77 47L69 54L73 53L67 60L58 63Z".shape()
private val cheekTufts="M20 45L25 48L23 47.8Q26 51 31 52Q24 52 20 50ZM24 54L32 56Q30 57 29 57L33 59Q27 58 24 54ZM81 49Q77 51 72 52L74 51L68 53Q77 48 81 49ZM72 55Q71 57 66 59L69 59L65 63L73 61L77 54Z".shape()
private val chin="M30 55Q37 51 42 52L54 54L68 55L65 58L69 57C66 62 60 65 51 66Q38 66 31 59L35 60Z".shape()
private val pad="M35 53Q37 49 44 48L50 51L51 55Q46 60 40 58Q36 57 35 53Z".shape()
private val mask="M42 42L47 37L56 40L55 44Q56 47 59 48L58 48.4Q59 50 64 51.3L62 52Q64 53 64.5 54Q61 56.8 57.2 56.5Q54 56.4 52 54L50 52L48 51Q45 49 45 46L44 46Z".shape()
private val chinSpot="M52.3 59Q54.5 59.8 56.4 58.5Q57 60.7 58.8 61.6L57.1 61.5Q54 62.4 52.3 59Z".shape()
private val speckle="M54.6 47L57.5 49.3L55.2 48.9L54.9 49.6L53.9 48.2ZM56.8 52.3Q59.8 52.2 60.8 54.5L59.2 53.8L59.3 54.4Q57.9 54 56.8 52.3Z".shape()
private val visor="M27 37Q31 31 39 30".shape()
private val whiskers="M34 53Q24 50.7 15.4 53M34.8 55Q25 54.6 17 58.8M36.2 56.6Q28 58 23.2 62.4".shape()

private fun DrawScope.coat() {
    drawPath(head,soot)
    clipPath(head) {
        drawPath(flame,copper)
        drawPath(ember,toffee)
        drawPath(flecks,walnut)
        drawPath(leftFlank,copper)
        drawPath(leftHoney,toffee)
        drawPath(leftLight,apricot)
        drawPath(rightFlank,walnut)
        drawPath(rightHoney,copper)
        drawPath(rightLight,toffee)
        drawPath(cheekTufts,walnut.copy(.72f))
        drawPath(chin,biscuit)
        drawPath(pad,apricot)
        drawPath(mask,soot)
        drawPath(chinSpot,soot)
        drawPath(speckle,copper)
        drawCircle(walnut,.68f,Offset(38f,52f))
        drawCircle(walnut,.61f,Offset(40.4f,54.1f))
        drawCircle(walnut,.54f,Offset(42f,51.9f))
        drawCircle(toffee,.49f,Offset(54f,46.6f))
    }
    for(i in 0..1)scale(if(i==0)1f else -1f,1f,Offset(50f,55f)) {
        drawOval(rose.copy(if(i==0).52f else .62f),Offset(27.5f,49.5f),Size(6.7f,2.7f))
        drawPath(whiskers,snow.copy(.89f),style=hair)
    }
    drawPath(visor,artMilk.copy(.35f),style=Stroke(1.25f))
}

// Keep the eyelids anchored in the face. Only the pupils follow the player.
// The eye on the right mirrors the outline, but the window reflection comes from the same side.
private val almond="M-6.92 -2.64C-4.8 -6.4 1 -7.1 4.2 -4.1C6.5 -1.8 6.4 2.8 3.8 4.7C.7 7 -4.1 5.9 -5.8 2.8Q-6.6 1.3 -6.92 -2.64Z".shape()
private val iris="M-6.7 -1.8Q0 -7.3 6 -1.5L7 7H-7Z".shape()
private val greenRim="M-6.7 -.35C-4.9 3.5 3.5 4.2 6 -.5L6 7H-7Z".shape()
private val joyLid="M-4.9 1.3C-2.7 -2.9 2.7 -2.9 4.9 1.3".shape()
private val restLid="M-4.9 -.4Q-.5 3.6 4.9 -.4".shape()
private val worriedLid="M-4 -6.7Q-.2 -6.6 2 -8.7".shape()
private val drop="M0 0C-.4 1 -1.7 2 -1.7 3.3C-1.7 5.7 1.7 5.7 1.7 3.3Q1.7 2.1 0 0Z".shape()

private fun DrawScope.catEye(mood:Mood,side:Float,blink:Float,dx:Float,dy:Float,surprised:Boolean) {
    val wink=mood==Mood.DELIGHT && side<0f
    val joyful=mood==Mood.HAPPY || mood==Mood.CHEER || mood==Mood.DELIGHT
    if(blink>=.5f || (!surprised && (mood==Mood.HAPPY || wink))) {
        val lid=if(joyful && !surprised)joyLid else restLid
        drawPath(lid,soot,style=lidInk)
        drawPath(lid,biscuit,style=lidShine)
        return
    }
    val worried=mood==Mood.WORRY || mood==Mood.SAD
    val radius=when {
        surprised->4.52f
        worried->4.38f
        mood==Mood.FOCUS->3.62f
        mood==Mood.CHEER->4.28f
        else->3.97f
    }
    // A small dip before a blink. Never squash the iris into a bright line, even during a long yawn.
    val height=when {
        surprised->1.05f
        mood==Mood.FOCUS || mood==Mood.FRUSTRATED->.91f
        else->1f
    }-.24f*blink
    scale(side,height,Offset.Zero) {
        drawPath(almond,charcoal,style=Stroke(2.2f,join=StrokeJoin.Round))
        drawPath(almond,Color(0xffc5a74c))
        clipPath(almond) {
            drawPath(iris,honey)
            drawPath(greenRim,lime)
            val x=.32f+side*dx
            drawOval(charcoal,Offset(x-radius,dy-radius*1.14f),Size(2f*radius,2.25f*radius))
            drawCircle(Color.White,1.53f,Offset(x-side*1.62f,dy-2.15f))
            drawCircle(snow,.63f,Offset(x+side*1.86f,dy+1.94f))
        }
        if(worried && !surprised)drawPath(worriedLid,apricot,style=lipLine)
    }
    if(mood==Mood.SAD && !surprised && side<0f)translate(4.5f,4.2f) {
        drawPath(drop,artSky)
        drawCircle(Color.White,.5f,Offset(-.55f,2.9f))
    }
}

private val nose="M46.9 49.8C46.5 48.2 53.5 48.2 53.1 49.8Q52.9 51.4 50 52.7Q47.1 51.4 46.9 49.8Z".shape()
private val pink="M46.9 49.8Q47 48.5 49.9 48.7L49.3 51.8Q47 51 46.9 49.8Z".shape()
private val smile="M45.3 54.2C46.1 56.4 49 56.2 50 53.9C51 56.2 53.9 56.4 54.7 54.2".shape()
private val grin="M44.7 53.8Q46.8 58.2 50 54Q53.2 58.2 55.3 53.8".shape()
private val pout="M46.5 55.2Q48.2 55.9 50 54.4Q51.8 55.9 53.5 55.2".shape()
private val smallSmile="M46.4 54.6Q48.3 56.7 50 54.1Q51.7 56.7 53.6 54.6".shape()
private val cheers="M46.5 55.6Q48.8 55.7 50 54.1Q51.2 55.7 53.5 55.6C53 60.8 47 60.8 46.5 55.6Z".shape()
private val tongue="M47.7 57Q50 55.9 52.3 57C51.5 59.8 48.5 59.8 47.7 57Z".shape()
private val lipEdge=Stroke(2.38f,cap=StrokeCap.Round,join=StrokeJoin.Round)

private fun DrawScope.muzzle(mood:Mood,surprised:Boolean) {
    drawPath(nose,biscuit.copy(.86f),style=Stroke(.84f))
    drawPath(nose,charcoal)
    drawPath(pink,rose)
    drawCircle(snow.copy(.73f),.47f,Offset(48.5f,49.6f))
    // Curiosity stays a tiny feline smile, including when she fogs up the glass or stretches.
    val line=when {
        surprised || mood==Mood.FOCUS->smallSmile
        mood==Mood.WORRY || mood==Mood.SAD || mood==Mood.FRUSTRATED->pout
        mood==Mood.CALM->smile
        else->grin
    }
    drawPath(line,biscuit,style=lipEdge)
    if(!surprised && mood==Mood.CHEER) {
        drawPath(cheers,charcoal)
        drawPath(tongue,rose)
    }
    drawPath(line,charcoal,style=lipLine)
}

internal fun DrawScope.lunaFace(mood:Mood,t:Float,pose:Pose?) {
    val surprised=pose?.gasp==true
    val blink=pose?.blink?.takeIf { it>=0f }
        ?: sin(PI.toFloat()*((t-.94f)/.06f).coerceIn(0f,1f)).coerceAtLeast(0f)
    val dx=(pose?.lookX ?: 0f).coerceIn(-1f,1f)
    val dy=(pose?.lookY ?: 0f).coerceIn(-1f,1f)
    // A quick peek inside the collar when she raises her chin. Static portraits keep the bib tucked away.
    val lift=maxOf((-dy-.35f)/.65f,1f-abs(t-.7f)/.075f).coerceIn(0f,1f)
    if(lift>0f) {
        drawPath(bib,sable.copy(.6f*lift),style=Stroke(.7f,join=StrokeJoin.Round))
        drawPath(bib,snow.copy(lift))
    }
    translate(0f,-1.22f*lift) {
        coat()
        for(i in 0..1)translate(38f+24f*i,42.1f) {
            catEye(mood,if(i==0)1f else -1f,blink,dx*.91f,dy*.78f,surprised)
        }
        muzzle(mood,surprised)
    }
}
