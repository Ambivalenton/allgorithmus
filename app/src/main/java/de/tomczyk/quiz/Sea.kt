@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.Morph
import kotlin.math.*

val nightSea = Color(0xFF211853)
val ocean = Color(0xFF4A3FCA)
val foam = Color(0xFF89F0DD)
val sunset = Color(0xFFFFBCA7)
private val sun = Color(0xFFFFE6A0)
private val sky = Color(0xFFAB9CFF)
val scoreText = FontWeight.ExtraBold

@Composable
fun Sea(modifier: Modifier, boss: Boolean = false) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered=true }
    val calm=LocalCalm.current
    val tide by seaClock()
    val arrive by animateFloatAsState(if(entered||calm) 1f else 0f,tween(1250,easing=FastOutSlowInEasing))
    val fill=remember(boss) { Brush.linearGradient(if (boss) listOf(nightSea,Color(0xFF6D286D)) else
        listOf(Color(0xFF3527A4),Color(0xFF6550EA))) }
    val wave=remember { Path() }
    val star=remember { Path().apply {
        moveTo(0f,-1f)
        quadraticTo(.12f,-.12f,.8f,0f)
        quadraticTo(.12f,.12f,0f,1f)
        quadraticTo(-.12f,.12f,-.8f,0f)
        quadraticTo(-.12f,-.12f,0f,-1f)
    } }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val drift=arrive+sin(tide)*.4f
        drawRect(fill)
        fun glint(x: Float,y: Float,r: Float, color: Color) {
            translate(x*w,y*h) { scale(r*w*(.7f+.3f*drift),pivot=Offset.Zero) { drawPath(star,color) } }
        }
        glint(.6f,.19f,.032f,sunset)
        glint(.94f,.13f,.021f,Color.White)
        glint(.53f,.52f,.018f,sun)
        glint(.67f,.09f,.012f,Color.White)
        drawCircle(sky,.006f*w,Offset(.88f*w,.065f*h))
        drawCircle(Color.White,.005f*w,Offset(.56f*w,.31f*h))
        fun swell(y: Float, amp: Float, phase: Float, color: Color, crest: Color) {
            val p = wave.apply { rewind() }
            for(i in 0..52) {
                val x = i/52f
                val py = h*(y + sin(x*6.6f+phase+drift)*amp - .22f*x)
                if(i==0) p.moveTo(0f,py) else p.lineTo(x*w,py)
            }
            drawPath(p,crest,style=Stroke(2.4.dp.toPx()))
            p.lineTo(w,h); p.lineTo(0f,h); p.close()
            drawPath(p,color)
        }
        swell(.91f,.103f,-2.62f,if(boss) Color(0xFF964573) else Color(0xFF7F70F1),sky)
        swell(.975f,.10f,-1.23f,if(boss) Color(0xFFE77F91) else Color(0xFF4BB9D5),if(boss)peach else foam)
        swell(1.07f,.09f,-2.28f,if(boss) Color(0xFFB63F6B) else Color(0xFF2756AC),Color.White)
        swell(1.14f,.10f,-3.18f,nightSea,sky)
    }
}

@Composable
fun SurfHome(m: Study) {
    val book = m.state.book
    val current = book.ride?.takeIf { it.phase!=Phase.RESULT }
    var help by rememberSaveable { mutableStateOf(false) }
    val pilot=current?.pilot?:m.pilot
    val boss=current?.boss?:m.nextBoss
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp,34.dp,12.dp,12.dp))) {
        Sea(Modifier.matchParentSize())
        val dim = (maxWidth*.415f).coerceAtMost(190.dp)
        Box(Modifier.align(Alignment.CenterEnd).padding(end=3.dp,bottom=6.dp)) {
            Portrait(dim,pilot,beat=current?.picks?.size?:0,active=true,board=true)
        }
        Column(Modifier.fillMaxWidth().padding(21.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(Mark.Star,tint=lime,size=18.dp)
                Text(if(book.runs==0) "ERSTER LAUF" else "REKORD  ${book.best}",color=lime,
                    style=type.labelMedium,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp)
            }
            Text("Wellenritt",style=type.headlineLarge,color=Color.White,fontWeight=scoreText,
                letterSpacing=(-1.5).sp,modifier=Modifier.fillMaxWidth(.65f))
            Text(if(current==null)"12 Fragen, 3 Joker\nund ein Boss." else
                "Welle ${current.wave+1} von 4\n${current.score.points} Punkte",color=Color.White,
                modifier=Modifier.fillMaxWidth(.56f),style=type.bodyLarge,lineHeight=21.sp)
            Spacer(Modifier.height(2.dp))
            Button({m.surf()},shapes=ButtonDefaults.shapes(),modifier=Modifier.heightIn(min=52.dp),
                colors=ButtonDefaults.buttonColors(containerColor=lime,contentColor=ink)) {
                Text(if(current==null)"Spielen" else "Fortsetzen",style=type.titleMedium,fontWeight=scoreText)
                Spacer(Modifier.width(10.dp))
                Glyph(Mark.Forward,size=20.dp)
            }
        }
        Box(Modifier.align(Alignment.TopEnd).padding(end=7.dp,top=6.dp)) {
            IconButton({help=true},modifier=Modifier.semantics { contentDescription="Spielregeln" }) {
                Text("?",color=nightSea,modifier=Modifier.clip(CircleShape).background(lilac).padding(horizontal=9.dp,vertical=2.dp),
                    fontWeight=FontWeight.Bold)
            }
        }
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp,10.dp,27.dp,27.dp)),
        horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        listOf("Crew" to pilot.title,"Bosse" to boss.title,"Joker" to "${book.seen.size} / ${Power.entries.size}").forEachIndexed { index, pair ->
            Surface({m.atlas(index)},Modifier.weight(1f),shape=RoundedCornerShape(9.dp),color=c.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(vertical=11.dp,horizontal=3.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    when(index) {
                        0 -> Portrait(39.dp,pilot)
                        1 -> Portrait(39.dp,pilot,boss)
                        else -> Badge(Power.NOVA,39.dp)
                    }
                    Text(pair.first,style=type.labelMedium,color=c.primary,fontWeight=FontWeight.Bold)
                    Text(pair.second,style=type.labelLarge,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
    }
    if (help) AlertDialog(onDismissRequest={help=false}, title={Text("So geht der Wellenritt")},
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text("Spiel vier Wellen mit je drei Fragen. Du hast so viel Zeit, wie du brauchst.")
                Text("Jeder Treffer bringt 100 Punkte. In Serie steigt der Wert um je 20 bis auf 160.")
                Text("Nach jeder der ersten drei Wellen wählst du einen Joker. Sie wirken zusammen bis zum Ende.")
                Text("Jeder Boss hat eine eigene Aufgabe. Gegen ${boss.title} gilt die Regel „${boss.gate.goal}“ für +${boss.gate.prize} Punkte.")
                Text("Freitext kannst du jederzeit wählen. Bei Bossen mit drei Pflichttreffern sind die Auswahlhilfen im Finale ausgeblendet.")
                Text("Im Atlas wählst du eine Figur und einen Gegner. Einmal pro Lauf kannst du drei andere Joker ziehen.")
                Text("Dein Rekord bleibt. Beim nächsten Start sammelst du neue Joker.")
            }
        },confirmButton={TextButton({help=false}) { Text("Verstanden") }})
}
