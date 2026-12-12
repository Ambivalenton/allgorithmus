@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.tomczyk.quiz

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.*
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.*

val LocalCalm = staticCompositionLocalOf { false }

private fun vector(data: String) = PathParser().parsePathString(data).toPath()
internal val tones = listOf(foam,Color(0xFFFFD489),lilac,Color(0xFFABCFFF),lime,
    Color(0xFFFFBCDB),peach,Color(0xFFD8B8FF),Color(0xFFFFEB77))

private fun outline(index: Int): RoundedPolygon = with(MaterialShapes) {
    when(index%15) {
        0 -> Cookie9Sided; 1 -> Puffy; 2 -> Square; 3 -> Arch; 4 -> ClamShell
        5 -> PuffyDiamond; 6 -> Ghostish; 7 -> Cookie4Sided; 8 -> Circle; 9 -> Gem
        10 -> SoftBurst; 11 -> Slanted; 12 -> Flower; 13 -> Cookie7Sided; else -> SoftBoom
    }
}

@Composable
fun Badge(power: Power, dim: Dp, fired: Boolean=false, animate: Boolean=false) {
    val group=power.family.ordinal
    val glyph=remember(power) { vector(power.symbol) }
    val shape=remember(group) { outline(intArrayOf(0,8,7,5,13,12,2,1,10)[group]) }.toPath()
    val enter=remember { Animatable(if(!animate && !fired) 1f else if(fired)1.42f else .1f) }
    val calm=LocalCalm.current
    if(animate || fired) LaunchedEffect(power,fired,calm) {
        if(calm)enter.snapTo(1f)
        else enter.animateTo(1f,spring(dampingRatio=.55f,stiffness=425f))
    }
    Canvas(Modifier.size(dim)) {
        val scale=if(calm)1f else enter.value
        rotate((scale-1f)*65f) {
            scale(scale) {
                scale(size.width,pivot=Offset.Zero) { drawPath(shape,tones[group]) }
                translate(size.width*.238f,size.height*.238f) {
                    scale(size.width*.524f/24f,pivot=Offset.Zero) {
                        drawPath(glyph,ink,style=Stroke(2.15f,cap=StrokeCap.Round,join=StrokeJoin.Round))
                    }
                }
            }
        }
    }
}

// Vector silhouettes use a 100 × 100 drawing space. Back pieces, brows and foreground
// props remain independent so the face stays readable while the polygon changes shape.
private enum class Eyes { COOL, CAT, SQUARE, DOT, LENS, WINK, JOY, CYCLOPS, GLARE, MASK, SLEEP, GOGGLES }
private data class Art(val shape:Int,val eyes:Eyes,val back:String="",val trim:String="",val line:String="")

private fun crew(p: Pilot) = when(p) {
    Pilot.FINN -> Art(0,Eyes.COOL,line="M16 28l-5-7m12 3-1-8")
    Pilot.LUNA -> Art(1,Eyes.CAT,"M17 38Q8-2 23 9L46 24H57L78 7Q94-1 84 41Z",
        "M20 24 19 14 31 22ZM78 24l2-11-12 9ZM53 18q-9 10 5 10-18 9-14-6Z","M30 54l-14-2m13 7-10 3m51-8 14-2m-13 7 11 3")
    Pilot.BYTE -> Art(2,Eyes.SQUARE,"M8 36h11v24H8ZM81 36h11v24H81ZM46 4h8v9h-8Z",
        "M25 35Q25 32 30 32H70Q75 32 75 37V55H25Z","M50 12v8M40 68h20")
    Pilot.PIP -> Art(3,Eyes.DOT,"M24 42Q-3 52 11 74L32 62M76 42Q103 52 89 74L68 62",
        "M24 57Q21 27 38 32L50 40 62 32Q84 28 76 57Q49 87 24 57Z","M46 55h8l-4 4Z")
    Pilot.RUBY -> Art(4,Eyes.JOY,"M25 54Q-3 46 8 21L15 34 23 21Q30 34 18 42L27 48ZM75 54Q103 46 92 21L85 34 77 21Q70 34 82 42L73 48Z",
        "M44 21h12l-6 7Z","M19 54l-8 4-3 8m14-5-7 9m66-16 8 4 3 8m-14-5 7 9")
    Pilot.KAI -> Art(5,Eyes.WINK,"M18 45Q10 10 50 9Q90 10 82 45L74 43Q76 18 50 18Q24 18 26 43Z",
        "M9 33h14v26H9ZM77 33h14v26H77Z","M86 56Q84 68 64 68M60 68h4")
    Pilot.MOCHI -> Art(6,Eyes.SLEEP,"M26 30Q-3 23 9 10Q19 27 33 16M74 30Q103 23 91 10Q81 27 67 16",
        "M34 22Q48 5 61 19Q53 16 48 28Z","M20 61l7-1m46 0 7 1")
    Pilot.SENA -> Art(7,Eyes.LENS,trim="M15 22 49 6 85 22 49 34Z",line="M81 24v13m-2 0h4")
    Pilot.NEO -> Art(8,Eyes.GOGGLES,"M12 45h11v18H12ZM77 45h11v18H77Z",
        "M75 41V12H88V18H82V48Z","M37 67q13-8 26 0M47 64v6m6-6v6")
    Pilot.ZORA -> Art(9,Eyes.CAT,"M25 44Q4 14 12 4L43 22H57L88 4Q96 14 75 44Z",
        "M21 45Q42 47 50 59Q58 47 79 45Q51 100 21 45ZM19 15l13 8-7 4Zm62 0-13 8 7 4Z","M47 54h6l-3 3Z")
    Pilot.ORI -> Art(10,Eyes.DOT,"M8 35Q-5 12 47 13Q106 16 93 34Q90 15 46 19Q12 20 8 35Z",
        "M50 7l4 10 10 3-10 4-4 11-4-11-10-4 10-3Z")
    Pilot.MIKA -> Art(11,Eyes.SQUARE,trim="M28 20H71V33H28Z",line="M34 26h8m-4-4v8m15-4h10M63 63l5 5m0-5-5 5")
    Pilot.TAO -> Art(8,Eyes.SLEEP,"M19 39C-8 20 1 77 22 63L20 54Q5 52 14 40ZM76 37 97 27Q94 54 74 61Z",
        "M25 25Q48 4 75 25Z","M43 14q-7-6 1-10m11 10q-6-6 2-10")
    Pilot.NYX -> Art(1,Eyes.LENS,"M20 37 11 9 41 22H59L89 9 80 37Z",
        "M20 26Q39 23 50 37Q61 23 80 26L64 32 50 48 36 32Z","M48 54l2 5 3-5")
    Pilot.SOL -> Art(14,Eyes.COOL,trim="M28 22 22 6 41 15 50 2 59 15 78 6 72 22Z")
    Pilot.IVY -> Art(12,Eyes.JOY,"M50 19Q48 0 77 3Q69 23 50 19Q31 22 26 3Q45 0 50 19Z",
        "M47 24 38 11 49 17 61 9 53 24Z","M50 13v13")
    Pilot.JO -> Art(13,Eyes.WINK,"M23 41 2 27Q4 48 23 52M77 41 98 27Q96 48 77 52",
        "M22 30Q29 5 61 14Q77 12 83 27L57 29Z","M47 16l2 8m-4-3h8")
    Pilot.DOT -> Art(3,Eyes.JOY,"M25 64Q12 87 34 85L41 69Q35 98 55 88L60 68Q60 89 76 84L73 64Z",
        "M32 25a5 5 0 1 0 1 0M47 19a4 4 0 1 0 1 0M61 25a4 4 0 1 0 1 0")
    Pilot.UMA -> Art(5,Eyes.GOGGLES,trim="M10 26Q37 11 54 23L83 11 90 23 61 33Z",line="M30 26h20")
    Pilot.BO -> Art(4,Eyes.DOT,"M22 42Q-3 39 5 22L17 30Q15 16 25 14L30 44M73 53Q94 45 93 68L76 63Z",
        "M25 60Q50 68 75 60Q49 90 25 60Z","M50 21Q44 3 32 9m18 12Q58-1 67 8M50 15V4")
}
private fun monster(b: Boss) = when(b) {
    Boss.VORTEX -> Art(10,Eyes.GLARE,line="M29 24Q49 12 68 20M38 27q9-6 21-4")
    Boss.SHELL -> Art(4,Eyes.CYCLOPS,"M14 48Q-3 15 23 19Q29 1 43 12Q56-3 68 14Q96 6 86 47Z",
        "M25 35 33 12 46 32 56 10 69 34Z","M25 56l10 8m40-8-10 8")
    Boss.RAY -> Art(5,Eyes.MASK,"M49 32Q27 11 1 14Q6 54 42 65Q48 90 61 95L56 65Q97 46 99 14Q72 11 49 32Z",
        "M10 24 30 41 21 41ZM90 24 70 41 79 41Z")
    Boss.CORAL -> Art(13,Eyes.GLARE,"M19 48H9V29H4V13H12V23H19V5H26V37ZM81 48H91V29H96V13H88V23H81V5H74V37Z",
        "M32 31 27 9 44 19 50 4 56 19 73 9 68 31Z")
    Boss.KRAKEN -> Art(6,Eyes.MASK,"M21 39Q-2 22 5 66Q8 86 25 71Q36 99 49 76Q62 102 73 72Q103 81 93 41L85 30 77 58Z",
        "M41 14 49 30 58 14Z","M9 49Q8 70 21 63M91 46Q93 68 78 64M37 67v11m26-11v11")
    Boss.CACHE -> Art(6,Eyes.SQUARE,trim="M26 18H73V31H26ZM18 64H32V74H18ZM72 69H86V78H72Z",line="M33 25h10M57 25h9")
    Boss.PIXEL -> Art(2,Eyes.CYCLOPS,"M8 32H27V13H44V4H55V13H75V33H92V62H75V82H49V73H22V61H8Z",
        "M16 20h15v16H16Zm53 42h17v15H69Z","M36 22h28M35 64h8m12 0h8")
    Boss.ROOT -> Art(1,Eyes.GLARE,"M20 33Q-4 12 36 14Q48-5 60 14Q100 8 79 41L75 73 86 92 55 74 40 95 33 74 12 82Z",
        "M39 28Q44 8 66 8Q65 26 39 28Z","M24 64l-9 12m58-10 8 13M44 74l-3 11")
    Boss.LOOP -> Art(8,Eyes.LENS,"M44 36C-4-32-14 91 32 60L34 50C4 70 12 10 41 47ZM56 36C104-32 114 91 68 60L66 50C96 70 88 10 59 47Z",
        "M38 18Q22 8 30 24L63 21Q73 8 61 15L39 26Z")
    Boss.GLITCH -> Art(11,Eyes.SQUARE,"M8 23h86v9H8ZM2 54h94v8H2ZM22 73h48v9H22Z",
        "M23 18h42v8H23ZM62 56h32v8H62Z","M34 34h10M60 26h17M13 57h18")
    Boss.ABACUS -> Art(7,Eyes.GLARE,trim="M30 54l7 19 7-16h12l7 16 7-19ZM25 20h49v10H25Z",
        line="M31 25h38M38 22v6m8-6v6m14-6v6")
    Boss.FRACTAL -> Art(5,Eyes.CYCLOPS,"M50 2 97 48 50 94 3 48ZM9 8H29V28H9ZM75 64H95V84H75Z",
        "M50 5 62 17 50 29 38 17ZM9 61l10 10-10 10Z")
    Boss.PI -> Art(0,Eyes.WINK,"M16 29Q23 3 49 8Q76 4 82 30L95 34H5Z",
        "M28 34h20v17H28Z","M15 31l33 12M39 17h22m-17 0-3 9m15-9 2 9")
    Boss.DELTA -> Art(9,Eyes.MASK,"M50 3 96 81H4Z","M50 10 61 31H39ZM11 77l8-16 9 16ZM72 77l9-16 8 16Z")
    Boss.ZERO -> Art(8,Eyes.CYCLOPS,"M50 3A44 44 0 1 1 49 3Z",
        "M45 10H55V25H45ZM44 70H56V86H44Z","M16 42h6m56 0h6M47 64h6")
    Boss.INK -> Art(14,Eyes.GLARE,"M20 51Q2 65 19 77Q35 72 35 81Q49 103 58 75Q97 101 84 54Z",
        "M20 12Q7 27 20 29Q32 26 20 12ZM83 6Q69 23 83 23Q92 20 83 6Z")
    Boss.FOLD -> Art(9,Eyes.CAT,"M25 19 2 6 15 43 3 67 34 62 47 94 66 63 96 67 85 43 98 7 76 21Z",
        "M5 12 24 37 26 23ZM95 12 76 37 74 23ZM50 14l9 15h-18Z")
    Boss.BOOK -> Art(2,Eyes.LENS,"M7 16 48 24 93 16V77L50 87 7 77Z",
        "M12 22 51 31 88 22V14L51 22 12 14ZM66 65v27l6-8 7 8V64Z","M14 31v36m72-36v30")
    Boss.QUILL -> Art(12,Eyes.GLARE,"M28 36Q-5 9 14 6L34 25Q27 3 42 4L51 22Q64-6 69 8L65 26Q84-1 88 14L74 43Z",
        "M20 32Q50 19 80 32L50 38Z","M50 14v16M20 16l11 12m49-12L69 28")
    Boss.RUNE -> Art(7,Eyes.MASK,"M7 30 17 13 27 30 16 48ZM73 30 83 13 93 30 84 48Z",
        "M34 16h32L50 35Z","M43 19l7 8 7-8M30 56l7 7-7 6m40-13-7 7 7 6")
    Boss.COMET -> Art(0,Eyes.GLARE,"M14 37Q37 9 97 4L77 21 93 18 69 48Z",
        "M33 25 74 12 54 29Z","M13 57l-7 5m12 4-6 7")
    Boss.TWIN -> Art(13,Eyes.LENS,"M12 8l6 9 12 3-10 7-3 11-7-10-9-4 9-5ZM85 53l5 8 9 4-8 5-6 12-5-12-10-5 10-5Z",
        "M32 25l9-12 8 12ZM52 25l9-12 8 12Z")
    Boss.MOON -> Art(8,Eyes.SLEEP,"M73 7Q15-9 8 43Q4 99 81 86Q44 57 73 7Z",
        "M69 14Q36 27 65 34Q48 20 69 14ZM18 53l6 7-7 5Z")
    Boss.SUN -> Art(14,Eyes.MASK,"M50 0 59 18 81 8 79 31 99 39 81 53 89 78 66 73 50 94 37 75 10 85 17 57 0 40 21 32 13 8 41 18Z",
        "M47 9 60 19 46 31 54 20Z")
    Boss.VOID -> Art(10,Eyes.CYCLOPS,"M50 4A43 43 0 1 1 49 4Z",
        "M7 61Q48 73 97 41Q74 74 7 66Z","M24 32Q43 1 76 28M37 24Q49 15 60 22")
}
@Composable
internal fun seaClock(): State<Float> {
    if(LocalCalm.current) return remember { mutableFloatStateOf(0f) }
    val clock=rememberInfiniteTransition(label="Gezeiten")
    return clock.animateFloat(0f,2f*PI.toFloat(),infiniteRepeatable(tween(8400,easing=LinearEasing)),label="Phase")
}

@Composable
fun Portrait(dim: Dp, pilot: Pilot, boss: Boss?=null, beat: Int=0,
             victory: Boolean=false, active: Boolean=false, board: Boolean=false) {
    val calm=LocalCalm.current
    val phase=if(active && !calm)seaClock() else null
    val art=remember(pilot,boss) { if(boss==null)crew(pilot) else monster(boss) }
    val tone=Color(boss?.color ?: pilot.color)
    val mask=remember(art.shape) { outline(art.shape) }
    val morph=remember(mask,active) { if(active)Morph(MaterialShapes.Circle,mask) else null }
    val intro=remember(pilot,boss,beat,victory) { Animatable(if(active&&!calm)0f else 1f) }
    if(active) LaunchedEffect(intro) {
        intro.animateTo(1f, spring(dampingRatio=.61f,stiffness=315f))
    }
    val blob=if(active)remember { Path() } else mask.toPath()
    Spacer(Modifier.size(dim).drawWithCache {
        val back=art.back.takeIf(String::isNotBlank)?.let(::vector)
        val trim=art.trim.takeIf(String::isNotBlank)?.let(::vector)
        val line=art.line.takeIf(String::isNotBlank)?.let(::vector)
        val outline=Stroke(3.1f,join=StrokeJoin.Round,cap=StrokeCap.Round)
        val stroke=Stroke(2.6f,join=StrokeJoin.Round,cap=StrokeCap.Round)
        val full=Stroke(.082f,join=StrokeJoin.Round)
        val body=Brush.linearGradient(listOf(lerp(tone,Color.White,.29f),tone,lerp(tone,Color(0xFFFA7E9E),.21f)),
            Offset(.34f,.06f),Offset(.66f,.96f))
        val accent=if(boss==null)Color(0xFFFFF3BB) else Color(0xFFF9EFFF)
        var last=-1f
        onDrawBehind {
            val value=if(calm)1f else intro.value
            val progress=value.coerceIn(0f,1f)
            if(progress!=last && morph!=null) {
                morph.toPath(progress,blob)
                last=progress
            }
            val t=phase?.value ?: 0f
            val bob=if(active)sin(t*2f)*2.1f else 0f
            scale(size.width/100f,pivot=Offset.Zero) {
                translate(0f,bob) {
                    if(board) rotate(-13f+sin(t)*3f,Offset(50f,80f)) {
                        drawOval(nightSea,Offset(3f,75f),Size(94f,15f))
                        drawOval(sunset,Offset(3f,72f),Size(94f,14f))
                        drawOval(Color(0xFFFFE997),Offset(11f,74f),Size(77f,8f))
                        drawLine(Color.White,Offset(21f,76f),Offset(66f,76f),2f,StrokeCap.Round)
                        drawCircle(foam,2.1f,Offset(1f,74f))
                        drawCircle(Color.White,1.8f,Offset(19f,88f))
                    }
                    val mid=Offset(50f,46f)
                    if(active && boss!=null) {
                        for(j in 0..2) drawArc(if(j<beat)lime else Color(0xFFAC99FF),
                            120f*j + 57.296f*t + progress*60f,97f,false,Offset(4f,1f),Size(92f,92f),
                            style=Stroke(if(j<beat)2.2f else 1.2f,cap=StrokeCap.Round))
                    }
                    val amount=(.6f+.4f*value)*(if(board).92f else if(boss!=null&&active).87f else .99f)
                    scale(amount,amount+(1-value)*.2f,pivot=mid) {
                        rotate(if(board)-9f+bob else (value-1)*21f+bob,mid) {
                            if(back!=null) { drawPath(back,ink,style=outline);drawPath(back,tone) }
                            translate(13f,9f) {
                                scale(74f,pivot=Offset.Zero) {
                                    drawPath(blob,nightSea,style=full)
                                    drawPath(blob,body)
                                }
                            }
                            if(trim!=null) { drawPath(trim,ink,style=stroke);drawPath(trim,accent) }
                            if(line!=null) drawPath(line,ink,style=stroke)
                            expression(if(victory)Eyes.JOY else art.eyes,boss!=null&&!victory,
                                if(active && t in 4.1f..4.38f)abs(t-4.24f)/.14f else 1f)
                        }
                    }
                    if(active && victory && value<1f) for(j in 0..7) rotate(45f*j,mid) {
                        drawCircle(if(j%2==0)lime else foam,3.8f*(1-progress),Offset(50f,33f-39f*progress))
                    }
                }
            }
        }
    })
}

private fun DrawScope.expression(kind:Eyes,angry:Boolean,blink:Float) {
    val stroke=Stroke(3.2f,cap=StrokeCap.Round)
    fun bar(x:Float,y:Float,u:Float,v:Float,w:Float=3.3f)=drawLine(ink,Offset(x,y),Offset(u,v),w,StrokeCap.Round)
    when(kind) {
        Eyes.COOL -> bar(26f,39f,74f,39f)
        Eyes.LENS -> bar(47f,44f,53f,44f)
        Eyes.MASK, Eyes.GOGGLES -> drawRoundRect(ink,Offset(25f,35f),Size(50f,18f),CornerRadius(10f))
        Eyes.CYCLOPS -> {
            drawCircle(ink,14f,Offset(50f,44f))
            drawCircle(Color.White,10f,Offset(50f,44f))
            drawCircle(ink,6f,Offset(52f,43f))
            drawCircle(Color.White,2f,Offset(54f,41f))
        }
        else -> Unit
    }
    for(j in 0..1) {
        val x=39f+j*22f
        if(!angry)drawOval(Color(0xFFF9878D),Offset(x-10f+j*12f,51f),Size(8f,4f))
        scale(1f,blink.coerceIn(.18f,1f),Offset(x,44f)) {
            when(kind) {
                Eyes.COOL -> {
                    drawRoundRect(ink,Offset(x-9f,38f),Size(18f,13f),CornerRadius(5f))
                    drawLine(foam,Offset(x-4f,46f),Offset(x,41.5f),2f,StrokeCap.Round)
                }
                Eyes.SQUARE -> drawRoundRect(if(angry)ink else iris,Offset(x-4f,39f),Size(8f,10f),CornerRadius(1f))
                Eyes.CAT -> { drawCircle(ink,5.6f,Offset(x,44f)); drawCircle(Color.White,2f,Offset(x-1f,42f)) }
                Eyes.CYCLOPS -> Unit
                Eyes.JOY -> drawArc(ink,200f,140f,false,Offset(x-5f,41f),Size(10f,10f),style=stroke)
                Eyes.SLEEP -> drawArc(ink,15f,150f,false,Offset(x-5f,38f),Size(10f,9f),style=stroke)
                Eyes.MASK -> drawLine(foam,Offset(x-4f,42f+j*4f),Offset(x+4f,46f-j*4f),3f,StrokeCap.Round)
                Eyes.GOGGLES -> {
                    drawCircle(foam,6f,Offset(x,44f))
                    drawCircle(ink,3.4f,Offset(x,44f))
                    drawCircle(Color.White,1.5f,Offset(x-1f,43f))
                }
                else -> {
                    if(kind==Eyes.LENS) {
                        drawCircle(ink,10f,Offset(x,44f))
                        drawCircle(Color.White,7.6f,Offset(x,44f))
                    }
                    if(kind==Eyes.GLARE)bar(x-6f,35f+6*j,x+6f,41f-6*j,4f)
                    if(kind==Eyes.WINK && j==1)bar(x-4f,45f,x+4f,43f)
                    else bar(x,43f,x,46f,5.2f)
                }
            }
        }
    }
    if(angry)drawArc(ink,200f,140f,false,Offset(43f,59f),Size(14f,8f),style=stroke)
    else drawArc(ink,15f,150f,false,Offset(42f,50f),Size(16f,12f),style=stroke)
}
