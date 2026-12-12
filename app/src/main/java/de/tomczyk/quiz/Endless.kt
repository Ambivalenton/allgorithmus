@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun EndlessTile(m:Study) {
    val trip=m.state.trip
    val current=trip.active
    val progress=when {
        current==null -> "Pfade, Shops und immer mehr Freitext"
        current.step==Stop.FINISH -> "Rekord · ${compact(trip.best)} Punkte"
        else -> "Welle ${current.wave} · ${compact(current.points)} Punkte"
    }
    val pressed=remember { MutableInteractionSource() }
    val down by pressed.collectIsPressedAsState()
    val radius by animateDpAsState(if(down)42.dp else 24.dp,motion.fastSpatialSpec())
    Surface({m.voyage()},Modifier.fillMaxWidth(),color=foam,shape=RoundedCornerShape(radius.coerceAtLeast(0.dp)),
        interactionSource=pressed) {
        Row(Modifier.padding(15.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),
            verticalAlignment=Alignment.CenterVertically) {
            val clock=seaClock()
            Canvas(Modifier.size(51.dp)) {
                val path=Path()
                val t=clock.value
                for(i in 0..96) {
                    val a=i*PI.toFloat()/48
                    val x=center.x+size.width*.44f*cos(a)
                    val y=center.y+size.height*(.21f+.028f*sin(t))*sin(a*2)
                    if(i==0)path.moveTo(x,y) else path.lineTo(x,y)
                }
                drawPath(path,nightSea,style=Stroke(5.dp.toPx(),cap=StrokeCap.Round))
                drawCircle(Color.White,3.8.dp.toPx(),Offset(center.x+size.width*.44f*cos(t),
                    center.y+size.height*(.21f+.028f*sin(t))*sin(2*t)))
            }
            Column(Modifier.weight(1f)) {
                Text("Endlos",style=type.titleLarge,color=ink,fontWeight=scoreText)
                Text(progress,style=type.bodyMedium,color=ink)
            }
            Glyph(Mark.Forward,tint=ink)
        }
    }
}

@Composable
private fun RollingScore(v:Voyage) {
    val calm=LocalCalm.current
    val bump=v.step==Stop.FEEDBACK && v.lastGain.signum()>0 && !calm
    val counter=remember(v.points,v.step) { Animatable(if(bump)0f else 1f) }
    val haptic=LocalHapticFeedback.current
    LaunchedEffect(counter) {
        if(bump) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            counter.animateTo(1f,tween(720,easing=FastOutSlowInEasing))
        }
    }
    val value by remember(counter,v.points) { derivedStateOf {
        val part=(counter.value*1000f).roundToInt()
        compact(if(part==1000)v.points else v.points-v.lastGain+v.lastGain*part.toBigInteger()/1000.toBigInteger())
    } }
    Text(value,style=type.headlineMedium,fontWeight=scoreText,color=lime,letterSpacing=(-1).sp,
        modifier=Modifier.graphicsLayer {
            val pop=1f+.085f*sin(counter.value*PI.toFloat())
            scaleX=pop;scaleY=pop
        })
}

@Composable
private fun VoyageMeter(v:Voyage) {
    val radius by animateDpAsState(if(v.step==Stop.MAP)32.dp else 22.dp,motion.defaultSpatialSpec())
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(radius.coerceAtLeast(0.dp)))) {
        Sea(Modifier.matchParentSize(),v.route==Route.BOSS && v.step!=Stop.MAP)
        Row(Modifier.fillMaxWidth().padding(horizontal=17.dp,vertical=13.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text("WELLE ${v.wave}    ·    ${compact(v.tide)} %",style=type.labelMedium,color=Color.White,letterSpacing=1.sp)
                RollingScore(v)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    repeat(5) { i ->
                        val size by animateDpAsState(if(i<v.hearts)18.dp else 12.dp,motion.fastSpatialSpec())
                        Glyph(Mark.Heart,tint=if(i<v.hearts)sunset else Color.White.copy(alpha=.45f),
                            name=if(i==0)"${v.hearts} Herzen" else null,size=size.coerceIn(8.dp,22.dp))
                    }
                    if(v.shields>0) Text("+${v.shields}",color=foam,style=type.labelLarge)
                }
            }
            Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.clip(CircleShape).background(nightSea).padding(horizontal=10.dp,vertical=6.dp),
                    horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
                    Glyph(Mark.Shell,tint=sunset,size=19.dp,name="Muscheln")
                    AnimatedContent(v.shells,label="Muscheln") { Text(it.toString(),color=Color.White,fontWeight=scoreText) }
                }
                Text("Serie  ${v.streak}",Modifier.clip(CircleShape).background(nightSea.copy(alpha=.74f)).padding(horizontal=10.dp,vertical=3.dp),style=type.labelLarge,color=Color.White)
            }
        }
    }
}

@Composable
fun Endless(m:Study) {
    val trip=m.state.trip
    val v=trip.active ?: return
    val calm=LocalCalm.current
    var help by rememberSaveable { mutableStateOf(false) }
    if(help) AlertDialog(onDismissRequest={help=false},title={Text("Deine Reise")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("Jeder Pfad führt zu drei Fragen. Fehler kosten ein Herz. Ein Schild fängt einen Fehler ab. Bei null Herzen endet der Lauf.")
            Text("Treffer bringen Muscheln für den Markt. Alle drei Wellen gibt es einen Joker. Die Sturmfront verlangt zwei Treffer für die Zusatzchance, das Bossriff ein eigenes Ziel.")
            Text("Deine Serie steigert den Faktor bis ×10. Die Flut steigt nach jeder Welle um etwa 20 %, bei einem besiegten Boss um 50 %. Joker vervielfachen sich gegenseitig.")
            Text("Ab Welle 11 spielst du ohne Auswahl. Trenne mehrere Begriffe mit Kommas. Ab Welle 6 findest du auch außerhalb der Werkstatt kreative Fälle zum Selbstvergleich. Sie zählen weder als Treffer noch als Fehler.")
            Text("${v.pilot.title} · ${v.pilot.rule}")
        }
    },confirmButton={TextButton({help=false}) {Text("Verstanden")}})
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal=18.dp)) { VoyageMeter(v) }
        val slide=motion.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
        AnimatedContent(v,modifier=Modifier.weight(1f),contentKey={listOf(it.seed,it.wave,it.index,it.step)},
            transitionSpec={
                if(calm) fadeIn(tween(100)) togetherWith fadeOut(tween(90))
                else (slideInVertically(slide) { it/9 } + scaleIn(initialScale=.94f)+fadeIn(tween(180))) togetherWith
                    (slideOutVertically(slide) { -it/12 } + fadeOut(tween(95)))
            },label="Inselwechsel") { here ->
            key(here.seed,here.wave,here.index,here.step) {
                Sheet {
                    when(here.step) {
                        Stop.MAP -> Chart(m,here) { help=true }
                        Stop.SHOP,Stop.REWARD -> Market(m,here)
                        Stop.QUESTION,Stop.FEEDBACK -> Challenge(m,here)
                        Stop.FINISH -> {
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                Portrait(90.dp,here.pilot,active=true)
                                Column(Modifier.weight(1f)) {
                                    Text("Land in Sicht",style=type.headlineSmall,fontWeight=scoreText)
                                    Caption("Welle ${here.wave} · ${here.won} Bosse besiegt")
                                }
                            }
                            Panel {
                                Text(if(here.points==trip.best && trip.best.signum()>0)"Bestleistung!" else "Dein Rekord",style=type.titleMedium)
                                Text("${compact(trip.best)} Punkte",style=type.headlineSmall,fontWeight=scoreText)
                                Caption("Weiteste Reise · Welle ${trip.deepest}")
                            }
                            Action("Neue Reise") { m.voyage(true) }
                            TextButton({m.back()},Modifier.align(Alignment.CenterHorizontally)) { Text("Zum Start") }
                        }
                    }
                    if(here.bag.isNotEmpty()) Inventory(here)
                }
            }
        }
    }
}

@Composable
private fun Chart(m:Study,v:Voyage,help:()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text("Wähle deinen Pfad",Modifier.weight(1f),style=type.headlineSmall,fontWeight=scoreText,letterSpacing=(-.7).sp)
        IconAction(Mark.Book,"Spielregeln",onClick=help)
    }
    val pct=if(m.hardcore)100 else v.lockedPercent
    Caption(when(pct) {
        0 -> "3 Fragen je Insel · Freitext nach Wahl"
        100 -> "3 Fragen je Insel · Ohne Auswahlhilfe"
        else -> "3 Fragen je Insel · Bis Welle 11 sinkt die Auswahlhilfe. Aktuell sind etwa $pct % frei zu lösen."
    })
    val clock=seaClock()
    val paths=remember(v.seed,v.wave) { v.paths }
    val tone=c.primary
    val calm=LocalCalm.current
    val visible=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(visible) { if(!calm)visible.animateTo(1f,tween(480)) }
    Box(Modifier.fillMaxWidth().height(104.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val x=size.width*.14f
            paths.indices.forEach { i ->
                val y=size.height*(.19f+.31f*i)
                val target=size.width*listOf(.63f,.85f,.55f)[i]
                repeat(18) { j ->
                    val t=(j+clock.value/(2*PI.toFloat()))/18f
                    if(t<visible.value) drawCircle(tone.copy(alpha=.45f),2.dp.toPx(),
                        Offset(x+(target-x)*t,center.y+(y-center.y)*t*t*(3-2*t)+sin(2*PI.toFloat()*t)*7.dp.toPx()))
                }
            }
        }
        Box(Modifier.align(Alignment.CenterStart)) { Portrait(92.dp,v.pilot,active=true,board=true) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width=maxWidth
            paths.forEachIndexed { i,r ->
                Box(Modifier.offset(x=width*listOf(.63f,.85f,.55f)[i]-19.dp,y=(i*32).dp)) {
                    if(r==Route.BOSS) Portrait(40.dp,v.pilot,v.boss,active=true)
                    else Badge(r.badge,39.dp,animate=true)
                }
            }
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
        paths.forEachIndexed { i,r ->
            val summary=when(r) {
                Route.BOSS -> "${v.boss.title} · ${v.boss.gate.goal} · ×2"
                Route.REST -> "${minOf(5,v.hearts+2)} von 5 Herzen vor dem Start"
                Route.ELITE -> "×3 Punkte · Joker ab zwei Treffern"
                else -> r.rule
            }
            Island(i,r.title,summary,r.badge,boss=if(r==Route.BOSS)v.boss else null) {m.route(v,r)}
        }
    }
    val best=m.state.trip.best
    if(best.signum()>0) Caption("Rekord ${compact(best)}   ·   ${v.won} Bosse besiegt")
    if(v.wave==1) RecallSetting(m)
}

@Composable
private fun Island(rank:Int,title:String,detail:String,icon:Power,boss:Boss?=null,enabled:Boolean=true,click:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val reveal=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(reveal) {
        if(!calm) { delay(rank*54L); reveal.animateTo(1f,spring(.68f,380f)) }
    }
    val corner by animateDpAsState(if(pressed)40.dp else 15.dp,motion.fastSpatialSpec())
    val tone=when(rank) {0->lilac;1->lime;else->peach}
    Surface(click,Modifier.fillMaxWidth().graphicsLayer {
        translationX=(1-reveal.value)*size.width*.18f
        scaleY=.87f+.13f*reveal.value
        alpha=reveal.value.coerceIn(0f,1f)*(if(enabled)1f else .62f)
    },enabled=enabled,shape=RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        color=tone,interactionSource=source,contentColor=ink) {
        Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            if(boss==null) Badge(icon,46.dp,animate=true) else Portrait(46.dp,Pilot.FINN,boss)
            Column(Modifier.weight(1f)) {
                Text(title,style=type.titleMedium,fontWeight=scoreText)
                Text(detail,style=type.bodyMedium)
            }
            if(enabled)Glyph(Mark.Next,size=18.dp)
        }
    }
}

@Composable
private fun Market(m:Study,v:Voyage) {
    val shop=v.buying
    Row(verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if(shop)"Nachtmarkt" else "Deine Beute",style=type.headlineSmall,fontWeight=scoreText)
            Caption(if(v.offers.isEmpty())"Du hast alle Joker gesammelt." else if(shop)"Kaufe einen Joker mit Muscheln." else "Wähle einen Joker für den Rest der Reise.")
        }
        Badge(if(shop) Power.BANK else Power.LOOT,68.dp,animate=true)
    }
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        v.offers.forEachIndexed { i,item ->
            Island(i,item.title,item.rule+if(shop)" · ${item.cost} Muscheln" else "",item.badge,
                enabled=!m.busy && (!shop || item.cost<=v.shells)) { m.collect(v,item) }
        }
    }
    Action(if(shop)"Ohne Kauf weiter" else "4 Muscheln nehmen",!m.busy) { m.collect(v,null) }
}

@Composable
private fun Inventory(v:Voyage) {
    var open by rememberSaveable { mutableStateOf(false) }
    Surface({open=!open},shape=RoundedCornerShape(24.dp),color=c.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text("Joker · ${v.bag.size} / ${Charm.entries.size}",fontWeight=scoreText)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                v.bag.forEach { Badge(it.badge,36.dp,fired=v.step==Stop.FEEDBACK && it.title in v.detail) }
            }
            AnimatedVisibility(open) {
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    v.bag.forEach { Text("${it.title} · ${it.rule}",style=type.bodyMedium) }
                }
            }
        }
    }
}
@Composable
private fun Challenge(m:Study,v:Voyage) {
    val card=m.state.byKey[v.keys[v.index]] ?: return
    val feedback=v.step==Stop.FEEDBACK
    val essay=card.format==Format.TEXT
    val boss=v.route==Route.BOSS
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if(boss)v.boss.title else v.route.title,style=type.titleLarge,fontWeight=scoreText)
            if(boss) Caption(v.boss.gate.goal+" · "+v.mask.countOneBits()+" richtig")
            else Caption("${card.subject} · ${card.format.label}")
        }
        if(boss)Portrait(62.dp,v.pilot,v.boss,v.mask.countOneBits(),v.cleared,active=true)
        else Text("${v.index+1} / 3",style=type.titleMedium,fontWeight=scoreText)
    }
    val pos=if(feedback)(v.index+1f)/3 else (v.index+.42f)/3
    if(LocalCalm.current) LinearProgressIndicator(progress={pos},modifier=Modifier.fillMaxWidth())
    else LinearWavyProgressIndicator(progress={pos},amplitude={1f},modifier=Modifier.fillMaxWidth())
    if(feedback) {
        Panel(tone=if(v.lastRight || essay)lime else sunset) {
            Text(when {
                essay -> "Dein Lösungsweg"
                v.lastGain.signum()>0 -> "+${compact(v.lastGain)} Punkte"
                else -> "Noch nicht richtig"
            },style=type.headlineSmall,fontWeight=scoreText,color=ink)
            Text(v.detail,style=type.bodyMedium,color=ink)
        }
        Panel {
            Caption(card.prompt)
            if(!v.lastRight || essay) {
                Text(v.response.ifEmpty { "Übersprungen" },style=type.bodyLarge)
                HorizontalDivider()
            }
            Solution(card)
        }
        Action(when {
            v.hearts<=0 -> "Zur Auswertung"
            v.index<2 -> "Weiter"
            v.earned -> "Belohnung wählen"
            else -> "Nächste Insel"
        },!m.busy) { m.sail(v) }
        return
    }
    Panel(tone=c.primaryContainer) {
        Text(card.prompt,color=c.onPrimaryContainer,fontWeight=scoreText,
            style=if(card.prompt.length>105)type.titleLarge else type.headlineSmall)
    }
    val key="${v.seed}/${v.wave}/${v.index}/${card.key}"
    val focus=LocalFocusManager.current
    var manual by rememberSaveable(key) { mutableStateOf(false) }
    var mask by rememberSaveable(key) { mutableIntStateOf(0) }
    var answer by rememberSaveable(key) { mutableStateOf("") }
    val lock=m.hardcore || v.locked
    if(card.options.isNotEmpty())RecallToggle(manual || lock,lock) {manual=it}
    val typed=lock || manual || card.options.isEmpty()
    val selected=if(typed)emptySet() else card.options.indices.filter { (mask and (1 shl it))!=0 }.toSet()
    AnimatedContent(typed,label="Antwort wechseln",transitionSpec={
        (scaleIn(initialScale=.9f)+fadeIn()) togetherWith fadeOut(tween(100))
    }) { writing ->
        if(writing) {
            val number=card.format==Format.NUMBER
            OutlinedTextField(answer,{ if(it.length<=2000)answer=it },Modifier.fillMaxWidth(),
                label={Text(card.entryHint)},singleLine=!essay,minLines=if(essay)4 else 1,
                supportingText={ Text(when {
                    essay -> "Selbstvergleich · ohne Punkte oder Herzverlust"
                    number -> "Dezimalkomma oder Punkt"
                    else -> "Richtig eingetippt gibt +50 Basispunkte"
                }) },shape=RoundedCornerShape(22.dp),
                keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Decimal else KeyboardType.Text,
                    autoCorrectEnabled=false))
        } else Stack {
            val order=remember(key) {card.options.indices.shuffled(Random(key.hashCode()))}
            order.forEachIndexed { i,k ->
                val single=card.format==Format.SINGLE
                Answer(('A'+i).toString(),card.options[k].label,k in selected,single) {
                    mask=if(single)1 shl k else mask xor (1 shl k)
                }
            }
        }
    }
    val valid=when {
        card.format==Format.NUMBER -> numeric(answer,card.unit)!=null
        typed -> answer.isNotBlank()
        else -> selected.isNotEmpty()
    }
    Action(if(essay)"Vergleichen" else "Antwort prüfen",valid && !m.busy) {
        focus.clearFocus()
        m.solve(v,if(typed)answer else "",selected)
    }
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        TextButton({focus.clearFocus();m.solve(v,"",emptySet())},enabled=!m.busy) { Text("Weiß ich nicht") }
    }
}
