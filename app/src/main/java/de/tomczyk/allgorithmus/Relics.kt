package de.tomczyk.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlin.math.*

// Each 24-unit engraving denotes the condition. A second silhouette and seal denote the effect.
private val engravings=listOf(
    // Fountain pen, abacus, binary star, memory chip
    "M4 20L6 10L15 4L20 9L14 18Z M4 20L10 14M14 5L19 10M13 13A1.5 1.5 0 1 1 10 13A1.5 1.5 0 1 1 13 13",
    "M3 4H21V20H3ZM4 9H20M4 15H20M8 7V11M12 7V11M16 13V17M8 13V17",
    "M9 2Q10 10 17 10Q10 11 9 19Q8 11 1 10Q8 9 9 2ZM18 12Q18 17 22 17Q18 18 18 22Q17 18 13 17Q17 17 18 12Z",
    "M6 6H18V18H6ZM9 3V6M15 3V6M9 18V21M15 18V21M3 9H6M3 15H6M18 9H21M18 15H21M10 10H14V14H10Z",
    // Pulse, comet, phoenix, crown
    "M2 12H7L10 4L14 20L17 12H22M5 18H7M17 6H19",
    "M14 15A5 5 0 1 1 4 15A5 5 0 1 1 14 15M6 11L14 3M13 7L17 3M16 10L21 5M13 18L21 10",
    "M12 21L5 15L2 6L9 11L7 3L12 8L17 3L15 11L22 6L19 15ZM8 14L12 17L16 14",
    "M3 7L8 11L12 4L16 11L21 7L18 17H6ZM7 20H17M12 12V13",
    // Tide, ringed planet, splitting prism, rising sun
    "M2 13Q7 14 10 9C13 4 19 5 21 9Q14 7 15 13Q16 17 22 15M3 18Q8 20 12 16Q15 20 21 19",
    "M19 12A7 7 0 1 1 5 12A7 7 0 1 1 19 12M4 13Q-3 21 13 14Q27 7 19 8M9 8L11 7",
    "M11 3L20 20H2ZM2 12H8L15 10M16 10L21 7M17 12H22M18 14L22 16",
    "M2 17H22M7 17A5 5 0 0 1 17 17M12 3V8M4 8L7 11M20 8L17 11M7 21H17"
).map {it.shape()}
private val cases=listOf(
    "M12 1L16 4L21 5L21 10L23 14L19 18L17 22L12 21L7 22L5 18L1 14L3 10L3 5L8 4Z",
    "M8 2H21L18 10H23L14 22H3L6 14H1Z",
    "M2 7Q2 3 6 3H18Q22 3 22 7V17Q22 21 18 21H6Q2 21 2 17Z",
    "M2 12Q1 1 13 2Q23 3 22 11Q23 22 11 22Q2 21 2 12Z",
    "M3 4Q5 1 9 3L12 5L16 3Q22 1 22 8L20 12L22 16Q22 23 16 21L12 19L8 21Q2 23 2 16L4 12L2 8Z",
    "M12 1C19 1 22 8 23 12C21 19 17 23 12 23C6 23 3 18 1 12C2 7 6 1 12 1Z",
    "M12 1L22 5L21 14Q20 19 12 23Q4 19 3 14L2 5Z",
    "M12 1L21 6L22 15L12 23L2 15L3 6Z",
    "M5 2H19L23 9L19 15L20 18L13 23L5 20L1 12Z"
).map {it.shape()}
private val seals=listOf(
    "M12 3V21M3 12H21M6 6L18 18M6 18L18 6",
    "M4 5L11 12L4 19M13 5L20 12L13 19",
    "M4 8H20V18H4ZM8 5H16M8 13H9M15 13H16",
    "M10 22C-1 19 1 3 12 3C24 3 24 19 13 19C5 19 5 8 12 8Q18 8 15 13H12",
    "M5 7Q0 12 5 17M19 7Q24 12 19 17M10 8V16M14 8V16",
    "M16 10A6 6 0 1 1 4 10A6 6 0 1 1 16 10M15 15L21 21",
    "M12 8V21M3 15Q12 25 21 15M15 6A3 3 0 1 1 9 6A3 3 0 1 1 15 6",
    "M12 2L21 11L12 22L3 11Z",
    "M4 4L12 11L20 4M4 13L12 20L20 13"
).map { it.shape() }
private val signalColors=listOf(0xffbaabff,0xff85e9ff,0xffffda72,0xff97aaff,0xffff8caa,0xffffa26e,
    0xffff8965,0xffffcf73,0xff70ecde,0xff82bfff,0xffdf8dff,0xffffe796).map {Color(it)}
private val coreColors=listOf(0xffffdf69,0xff67f5d6,0xff83dbff,0xffc7b1ff,0xffff9ddb,0xff9ec6ff,
    0xffff987e,0xff78f4ff,0xffd0fa82).map {Color(it)}
private val enamel=Color(0xff15142e)
private fun DrawScope.emblem(path:Path,c:Color,thickness:Float) {
    drawPath(path,c,style=Stroke(thickness,cap=StrokeCap.Round,join=StrokeJoin.Round))
}

@Composable fun Relic(id:Int,modifier:Modifier,lit:Boolean=false) {
    val family=id/9
    val effect=id%9
    val body=signalColors[family]
    val gem=coreColors[effect]
    val t by drift(4800+id%4*390)
    val calm=LocalCalm.current
    val pulse by animateFloatAsState(if(lit)1f else 0f,if(calm)snap() else spring(.51f,380f),label="Aktivierung")
    Canvas(modifier.semantics { contentDescription=itemName(id)+" · "+itemInfo(id) }) {
        val a=6.283185f*t+id
        val s=size.minDimension/28f
        val lift=if(calm)0f else .55f*sin(a)
        translate(center.x-12*s,center.y-(12+lift)*s) {
            scale(s*(1f+pulse*.075f),Offset.Zero) {
                val c=Offset(12f,12f)
                drawCircle(Brush.radialGradient(listOf(body.copy(.35f+pulse*.35f),Color.Transparent),c,14f),14f,c)
                val shell=cases[effect]
                drawPath(shell,Brush.linearGradient(listOf(lerp(body,Color.White,.65f),body,lerp(body,enamel,.52f)),Offset(6f,2f),Offset(18f,21f)))
                emblem(shell,body,.65f)
                clipPath(shell) {
                    val sweep=if(calm)6f else 20*cos(a)+6f
                    drawLine(Color.White.copy(.24f),Offset(sweep,0f),Offset(sweep-9f,22f),2.6f)
                }
                scale(.665f,c) { emblem(engravings[family],enamel,2.1f) }
                val seal=Offset(19.2f,19.1f)
                drawCircle(enamel,5.25f,seal)
                drawCircle(gem,4.35f,seal)
                translate(seal.x-3.85f,seal.y-3.85f) {
                    scale(7.7f/24f,Offset.Zero) { emblem(seals[effect],enamel,3.2f) }
                }
                if(lit)star(Offset(20f,3.5f),2.2f+lift,Color.White)
            }
        }
    }
}

@Composable fun ModuleTray(f:Flight,onSell:((Int)->Unit)?=null) {
    var selected by remember(f.bag) {mutableIntStateOf(-1)}
    val active=selected.takeIf { it in f.bag }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        repeat(minOf(f.capacity,maxOf(6,f.bag.size+1))) { slot->
            val id=f.bag.getOrNull(slot)
            val chosen=id==active && active!=null
            val radius by animateDpAsState(if(chosen)14.dp else 30.dp,spring(.58f,390f),label="Sockel")
            val shape=RoundedCornerShape(radius)
            Box(Modifier.size(48.dp).clip(shape).background(if(chosen)Loft else Panel.copy(.78f))
                .border(1.dp,if(chosen)Iris else Haze.copy(.16f),shape)
                .then(if(id==null)Modifier else Modifier.testTag("module-$slot").semantics {this.selected=chosen}
                    .clickable { selected=if(chosen)-1 else id }),
                contentAlignment=Alignment.Center) {
                if(id==null)Glyph(12,Haze.copy(.45f),Modifier.size(14.dp)) else Relic(id,Modifier.size(44.dp),chosen)
            }
        }
    }
    AnimatedContent(active,transitionSpec={
        (expandVertically(spring(.73f,470f))+fadeIn()) togetherWith (shrinkVertically()+fadeOut())
    },label="Modul ansehen") { id->
        if(id!=null)Line(Modifier.fillMaxWidth().padding(vertical=4.dp)) {
            Column(Modifier.weight(1f)) {
                Title(itemName(id),17)
                Copy(itemInfo(id),size=14)
            }
            if(onSell!=null)androidx.compose.material3.FilledTonalButton({onSell(id)},enabled=id==active) { Label("Verkauf +5") }
        }
    }
}
