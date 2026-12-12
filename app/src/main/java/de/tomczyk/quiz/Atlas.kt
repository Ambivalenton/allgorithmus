@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*

@Composable
fun Atlas(m: Study) {
    val book=m.state.book
    val tab=m.atlasTab
    val pending=book.ride?.phase?.let { it!=Phase.RESULT }==true
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=5.dp).clip(CircleShape),
            horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf("Crew","Bosse","Joker").forEachIndexed { index, text ->
                val selected=index==tab
                val fill by animateColorAsState(if(selected)c.primary else c.surfaceContainer,motion.defaultEffectsSpec())
                val round by animateDpAsState(if(selected)26.dp else 7.dp,motion.fastSpatialSpec())
                Surface({ m.atlasTab=index },Modifier.weight(1f).semantics { this.selected=selected },
                    color=fill,shape=RoundedCornerShape(round.coerceAtLeast(0.dp))) {
                    Box(Modifier.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                        Text(text,style=type.titleSmall,fontWeight=scoreText,color=if(selected)c.onPrimary else c.onSurface)
                    }
                }
            }
        }
        AnimatedContent(tab,Modifier.weight(1f),transitionSpec={
            val sign=if(targetState>initialState)1 else -1
            (fadeIn(tween(190))+slideInHorizontally { sign*it/10 }) togetherWith
                (fadeOut(tween(105))+slideOutHorizontally { -sign*it/10 })
        },label="Sammlung") { page ->
            if(page==2) Collection(book)
            else Gallery(m,page==1,pending)
        }
        if(tab!=2) Box(Modifier.padding(horizontal=18.dp,vertical=10.dp)) {
            Action(if(pending)"Lauf fortsetzen" else "Mit ${m.pilot.title} spielen",!m.busy) { m.surf() }
        }
    }
}

@Composable
private fun Gallery(m: Study, enemies: Boolean, pending: Boolean) {
    val book=m.state.book
    val enemy=m.nextBoss
    val hero=m.pilot
    val amount=if(enemies)"${book.beaten.size} / 25 besiegt" else "${book.sailed.size} / 20 gespielt"
    LazyVerticalGrid(GridCells.Adaptive(97.dp),Modifier.fillMaxSize(),contentPadding=margins,
        verticalArrangement=Arrangement.spacedBy(7.dp),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        item(span={ GridItemSpan(maxLineSpan) }) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(29.dp))) {
                Sea(Modifier.matchParentSize(),enemies)
                AnimatedContent(if(enemies)enemy.ordinal else hero.ordinal,label="Profil",
                    transitionSpec={ (scaleIn(initialScale=.8f)+fadeIn()) togetherWith fadeOut(tween(85)) }) { n ->
                    val b=if(enemies) Boss.entries[n] else null
                    val p=if(enemies)hero else Pilot.entries[n]
                    Row(Modifier.fillMaxWidth().padding(start=19.dp,end=8.dp,top=18.dp,bottom=22.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(b?.zone?:p.role,color=lime,style=type.labelLarge,fontWeight=scoreText)
                            Text(b?.title?:p.title,color=Color.White,style=type.headlineSmall,fontWeight=scoreText)
                            Text(if(b==null)p.rule else "${b.gate.goal} · +${b.gate.prize}",style=type.bodyMedium,color=Color.White)
                        }
                        Portrait(107.dp,p,b,active=true)
                    }
                }
            }
        }
        if(enemies) item(span={ GridItemSpan(maxLineSpan) }) {
            Column {
                Caption(enemy.finale.joinToString("  ·  ") { when(it) {
                    Format.SINGLE -> "Einzelwahl"; Format.MULTI -> "Mehrfachwahl"; else -> it.label
                } })
                Row(Modifier.fillMaxWidth().padding(vertical=6.dp).clip(RoundedCornerShape(17.dp))
                    .background(c.secondaryContainer).padding(horizontal=13.dp,vertical=10.dp),
                    horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Glyph(Mark.Star,tint=c.primary)
                    Column(Modifier.weight(1f)) {
                        Text(if(enemy in book.masters)"Meisterstern verdient" else "Meisterstern · ${book.masters.size} / 25",
                            style=type.labelLarge,fontWeight=scoreText)
                        Text("${enemy.mastery.goal} und siegen.",
                            style=type.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Automatischer Wechsel",fontWeight=FontWeight.Bold,style=type.titleSmall)
                        Caption(if(m.targetBoss==null)"Jeder Lauf bringt einen neuen Gegner." else "${enemy.title} bleibt ausgewählt.")
                    }
                    Switch(m.targetBoss==null,{ m.chooseBoss(if(it)null else enemy) })
                }
            }
        }
        item(span={ GridItemSpan(maxLineSpan) }) {
            Column {
                if(pending) Caption("Änderungen gelten ab dem nächsten Lauf.")
                Section(if(enemies)"Gegner" else "Deine Crew",amount)
            }
        }
        items(if(enemies) Boss.entries.size else Pilot.entries.size,key={it}) { i ->
            val b=if(enemies)Boss.entries[i] else null
            val p=if(enemies)hero else Pilot.entries[i]
            val active=if(b!=null)b==enemy else p==hero
            val done=if(b!=null)b in book.beaten else p in book.sailed
            val desc=if(b!=null)"${b.title}, ${b.gate.goal}" else "${p.title}, ${p.rule}"
            val radius by animateDpAsState(if(active)32.dp else 17.dp,motion.fastSpatialSpec())
            val tone by animateColorAsState(if(active)c.primaryContainer else c.surfaceContainer,motion.defaultEffectsSpec())
            Surface({if(b!=null)m.chooseBoss(b) else m.choosePilot(p)},
                Modifier.fillMaxWidth().semantics {
                    selected=active
                    contentDescription=desc+if(done) { if(b!=null)", besiegt" else ", gespielt" } else ""
                },color=tone,shape=RoundedCornerShape(radius.coerceAtLeast(0.dp)),
                border=if(active) BorderStroke(2.dp,c.primary) else null) {
                Box {
                    Column(Modifier.fillMaxWidth().padding(horizontal=3.dp,vertical=10.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Portrait(63.dp,p,b)
                        Text(b?.title?:p.title,style=type.labelLarge,fontWeight=FontWeight.Bold,
                            maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    if(done) Glyph(if(b!=null && b in book.masters)Mark.Star else Mark.Check,Modifier.align(Alignment.TopEnd).padding(7.dp),tint=c.primary,size=16.dp)
                }
            }
        }
    }
}

@Composable
private fun Collection(book: Logbook) {
    var term by rememberSaveable { mutableStateOf("") }
    var family by rememberSaveable { mutableIntStateOf(-1) }
    var owned by rememberSaveable { mutableStateOf(false) }
    val rows=remember(term,family,owned,book.seen) {
        Power.entries.filter {
            (!owned || it in book.seen) && (family<0 || it.family.ordinal==family) &&
                (it.title.contains(term.trim(),true)||it.rule.contains(term.trim(),true))
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Section("Joker","${book.seen.size} / ${Power.entries.size} gesammelt")
        OutlinedTextField(term,{term=it.take(60)},Modifier.fillMaxWidth(),singleLine=true,shape=RoundedCornerShape(21.dp),
            leadingIcon={Glyph(Mark.Search)},placeholder={Text("Name oder Effekt")},
            trailingIcon={if(term.isNotEmpty())IconAction(Mark.Close,"Leeren"){term=""}})
        LazyRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            item { FilterChip(owned,{owned=!owned},{Text("Gesammelt")}) }
            item { FilterChip(family<0,{family=-1},{Text("Alle Gruppen")}) }
            items(Family.entries.size) { i ->
                FilterChip(family==i,{family=if(family==i)-1 else i},{Text(Family.entries[i].title)})
            }
        }
        if(rows.isEmpty()) {
            Caption(if(owned && book.seen.isEmpty())"Wähle im ersten Lauf einen Joker, um ihn hier zu sammeln." else "Kein passender Joker.")
            TextButton({owned=false;family=-1;term=""}) {Text("Alle anzeigen")}
        }
        key(term,family,owned) {
            LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(5.dp),
                contentPadding=PaddingValues(bottom=20.dp)) {
                items(rows,key={it.name}) { power ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(c.surfaceContainer).padding(13.dp),
                        horizontalArrangement=Arrangement.spacedBy(13.dp),verticalAlignment=Alignment.CenterVertically) {
                        Badge(power,49.dp)
                        Column(Modifier.weight(1f)) {
                            Text(power.family.title,style=type.labelSmall,color=c.primary)
                            Text(power.title,style=type.titleMedium,fontWeight=scoreText)
                            Caption(power.rule)
                        }
                        if(power in book.seen)Glyph(Mark.Check,name="Gesammelt",tint=c.primary,size=18.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun Trace(ride: Ride, show: Boolean) {
    val ghost=ride.ghost.takeIf { show && it.size==12 }.orEmpty()
    val points=remember(ride){ride.trail.drop(1).map { it.points }}
    val ceiling=maxOf(points.last(),ghost.lastOrNull()?:0,100)
    val color=c.primary
    val muted=c.onSurfaceVariant
    val calm=LocalCalm.current
    val reveal=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(ride.id) { reveal.animateTo(1f,tween(720,easing=FastOutSlowInEasing)) }
    Panel {
        Text(if(ghost.isEmpty())"Dein Lauf" else "Deine Geisterwelle",style=type.titleMedium,fontWeight=scoreText)
        Canvas(Modifier.fillMaxWidth().height(83.dp)) {
            val dx=size.width/12
            fun line(values:List<Int>,tone:Color, dashed:Boolean) {
                val path=Path()
                path.moveTo(0f,size.height)
                var y=size.height
                values.forEachIndexed { i,v ->
                    val next=size.height*(1f-v.toFloat()/ceiling)
                    val x=dx*(i+.5f)
                    path.cubicTo(x,y,x,next,dx*(i+1),next)
                    y=next
                }
                drawPath(path,tone,style=Stroke(if(dashed)2.dp.toPx() else 3.dp.toPx(),cap=StrokeCap.Round,
                    pathEffect=if(dashed)PathEffect.dashPathEffect(floatArrayOf(11f,10f))else null))
            }
            for(i in 1..3)drawLine(muted.copy(alpha=.2f),Offset(i*3*dx,0f),Offset(i*3*dx,size.height),2f)
            if(ghost.isNotEmpty())line(ghost,muted,true)
            clipRect(right=size.width*reveal.value) { line(points,color,false) }
        }
        Caption(if(ghost.isEmpty()) "Vier Wellen · ${points.last()} Punkte"
            else "Durchgezogen  ${points.last()}   ·   Gestrichelt  ${ghost.last()} (Rekord)")
    }
}
@Composable
fun RideHistory(m:Study, book:Logbook) {
    val latest=book.latest
    var index by rememberSaveable(book.runs) { mutableIntStateOf(0) }
    Panel {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Badge(Power.VICTOR,47.dp)
            Column(Modifier.weight(1f)) {
                Text("Wellenritt · ${book.best} Punkte",style=type.titleLarge,fontWeight=scoreText)
                Caption("Persönlicher Rekord · ${book.victories} von ${book.runs} gewonnen")
            }
        }
        if(latest.isNotEmpty()) {
            val score=latest.getOrElse(index){latest.first()}
            Caption("Lauf ${book.runs-index} · $score Punkte")
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                for(i in latest.indices.reversed()) {
                    val active=i==index
                    var ready by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { ready=true }
                    val progress by animateFloatAsState(
                        if(ready) latest[i].toFloat()/maxOf(1,book.best) else 0f,motion.slowSpatialSpec())
                    val shade by animateColorAsState(if(active)c.primary else c.outlineVariant,motion.defaultEffectsSpec())
                    Box(Modifier.weight(1f).height(66.dp).clip(RoundedCornerShape(14.dp))
                        .background(c.surfaceContainerHighest)
                        .semantics { contentDescription="Lauf ${book.runs-i}, ${latest[i]} Punkte";selected=active }
                        .clickable { index=i },contentAlignment=Alignment.BottomCenter) {
                        Spacer(Modifier.fillMaxWidth().fillMaxHeight(progress.coerceIn(.08f,1f)).clip(RoundedCornerShape(12.dp)).background(shade))
                    }
                }
            }
        }
        Caption("${book.masters.size} Meistersterne  ·  ${book.seen.size} Joker  ·  ${book.sailed.size} Figuren")
        TextButton({ m.atlas(1) },Modifier.fillMaxWidth()) { Text("Zum Boss-Atlas") }
    }
}
