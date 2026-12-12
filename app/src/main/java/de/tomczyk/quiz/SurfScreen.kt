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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.random.Random

@Composable
fun SurfCounter(m: Study) {
    val ride = m.state.book.ride ?: return
    val current by animateIntAsState(ride.score.points,tween(420))
    Row(Modifier.clip(CircleShape).background(c.primaryContainer).padding(horizontal=14.dp,vertical=9.dp),
        horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
        Glyph(Mark.Star,tint=c.onPrimaryContainer,size=18.dp)
        Text("$current Pkt.",style=type.titleSmall,color=c.onPrimaryContainer,fontWeight=scoreText)
    }
}

@Composable
fun SurfScreen(m: Study) {
    val ride = m.state.book.ride ?: return
    val slide = motion.defaultSpatialSpec<IntOffset>()
    AnimatedContent(ride,transitionSpec={
        (fadeIn(tween(190)) + slideInHorizontally(slide) { it/8 }) togetherWith
            (fadeOut(tween(95)) + slideOutHorizontally(slide) { -it/10 })
    },contentKey={Triple(it.id,it.index,it.phase)},label="Wellenritt") { current ->
        key(current.id,current.index,current.phase) {
            when(current.phase) {
                Phase.DRAFT -> Draft(m,current)
                Phase.RESULT -> SurfResult(m,current)
                else -> SurfQuestion(m,current)
            }
        }
    }
}

@Composable
private fun Draft(m: Study, ride: Ride) {
    val haptic = LocalHapticFeedback.current
    Sheet {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
            Sea(Modifier.matchParentSize(),ride.wave==3)
            Row(Modifier.fillMaxWidth().padding(19.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text("WELLE ${ride.wave} GESCHAFFT",color=Color.White,style=type.labelMedium,
                        letterSpacing=1.1.sp,fontWeight=FontWeight.Bold)
                    Text("${ride.waveHits} von 3 richtig",color=Color.White,style=type.headlineSmall,fontWeight=scoreText)
                    Text(if(ride.wave==3)"Finale gegen ${ride.boss.title}" else "Weiter mit ${waveNames[ride.wave]}",color=Color.White,style=type.bodyMedium)
                }
                Portrait(88.dp,ride.pilot,ride.boss.takeIf { ride.wave==3 },ride.wave,active=true)
            }
        }
        Section("Wähle einen Joker","${ride.wave} von 3")
        Caption(if(ride.wave==3) "${ride.boss.gate.goal} für +${ride.boss.gate.prize} Punkte. Deine drei Joker wirken zusammen."
            else "Der Joker wirkt automatisch bis zum Ende deines Wellenritts.")
        ride.nextChoices.forEach { power -> key(power) {
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val down by interaction.collectIsPressedAsState()
            val radius by animateDpAsState(if(down) 36.dp else 22.dp,motion.fastSpatialSpec())
            Surface(onClick={
                if(!m.busy) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); m.choose(ride,power) }
            },modifier=Modifier.fillMaxWidth(),color=c.surfaceContainer,shape=RoundedCornerShape(radius.coerceAtLeast(1.dp)),
                interactionSource=interaction) {
                Row(Modifier.padding(15.dp),horizontalArrangement=Arrangement.spacedBy(13.dp),
                    verticalAlignment=Alignment.CenterVertically) {
                    Badge(power,54.dp,animate=true)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text(power.title,style=type.titleMedium,fontWeight=scoreText)
                        Caption(power.rule)
                        if(power !in m.state.book.seen) Text("Neu",color=c.primary,style=type.labelMedium,fontWeight=scoreText)
                    }
                    Glyph(Mark.Next,size=18.dp)
                }
            }
        } }
        if(ride.redrawAt==0) OutlinedButton({ m.shuffle(ride) },enabled=!m.busy,
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
            Glyph(Mark.Reload,size=17.dp)
            Spacer(Modifier.width(8.dp))
            Text("Neu ziehen · 1× pro Lauf")
        }
        if(ride.picks.isNotEmpty()) PowerStrip(ride)
    }
}

@Composable
private fun PowerStrip(ride: Ride) {
    var reveal by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(if(reveal)90f else 0f,motion.fastSpatialSpec())
    val fired = if (ride.phase==Phase.FEEDBACK) ride.score.last.powers.keys else emptySet()
    Column {
        Surface({reveal=!reveal},Modifier.fillMaxWidth(),shape=RoundedCornerShape(24.dp),color=c.surfaceContainerLow) {
            Row(Modifier.padding(horizontal=12.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                ride.picks.forEach { p -> Badge(p,36.dp,p in fired) }
                Text(if(ride.picks.size==1)"1 Joker" else "${ride.picks.size} Joker",Modifier.weight(1f),style=type.labelLarge)
                Glyph(Mark.Next,Modifier.rotate(turn),size=19.dp)
            }
        }
        AnimatedVisibility(reveal) {
            Panel {
                ride.picks.forEach {
                    Text(it.title,style=type.titleSmall,fontWeight=FontWeight.Bold)
                    Caption(it.rule)
                }
            }
        }
    }
}

@Composable
private fun SurfQuestion(m: Study, ride: Ride) {
    val card = ride.cards[ride.index]
    val feedback = ride.phase==Phase.FEEDBACK
    val boss = ride.wave==3
    val pos = ride.index%3
    val fraction=remember { Animatable((ride.index+if(feedback).5f else 0f)/12f) }
    val waveSpec=motion.defaultEffectsSpec<Float>()
    LaunchedEffect(ride.index,feedback) {
        fraction.animateTo((ride.index+if(feedback)1f else .5f)/12f,waveSpec)
    }
    Sheet {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text("${ride.wave+1} / 4   ${if(boss) ride.boss.title else waveNames[ride.wave]}",Modifier.weight(1f),style=type.titleMedium,fontWeight=scoreText)
            Text("${pos+1} von 3",style=type.labelLarge,color=c.onSurfaceVariant)
        }
        if(LocalCalm.current) LinearProgressIndicator(progress={fraction.value},modifier=Modifier.fillMaxWidth())
        else LinearWavyProgressIndicator(progress={ fraction.value },modifier=Modifier.fillMaxWidth(),amplitude={1f},
            trackColor=c.surfaceContainerHighest)
        if (boss) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))) {
                Sea(Modifier.matchParentSize(),true)
                Row(Modifier.padding(horizontal=16.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        val hits = ride.bossHits
                        val gate=ride.boss.gate
                        val status=when {
                            ride.cleared -> "Besiegt!"
                            gate==Gate.TWO -> "$hits / 2 Treffer"
                            gate==Gate.ALL -> "$hits / 3 Treffer"
                            else -> "${ride.boss.title} · +${gate.prize}"
                        }
                        Text(status,style=type.titleLarge,color=Color.White,
                            fontWeight=scoreText)
                        Text(if(ride.cleared) "+${gate.prize} Bossbonus" else gate.goal,style=type.bodyMedium,color=Color.White)
                        Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            repeat(3) { j ->
                                val hit=ride.score.bossMask and (1 shl j)!=0
                                val played=ride.attempts.size>9+j
                                val width by animateDpAsState(if(!played && j==pos)35.dp else 22.dp,motion.fastSpatialSpec())
                                Box(Modifier.width(width).height(18.dp).clip(CircleShape)
                                    .background(if(hit)lime else if(played)peach else Color.White.copy(alpha=.21f)),
                                    contentAlignment=Alignment.Center) {
                                    if(played) Glyph(if(hit)Mark.Check else Mark.Close,
                                        name="Frage ${j+1} "+if(hit)"richtig" else "falsch",size=14.dp,tint=ink)
                                    else Text("${j+1}",style=type.labelSmall,color=Color.White)
                                }
                            }
                        }
                    }
                    Portrait(79.dp,ride.pilot,ride.boss,ride.bossHits,ride.cleared,active=true)
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.primaryContainer).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Text("${card.subject}  ·  ${card.format.label}",color=c.onPrimaryContainer,style=type.labelLarge)
            Text(card.prompt,color=c.onPrimaryContainer,style=if(card.prompt.length>105)type.titleLarge else type.headlineSmall,
                fontWeight=FontWeight.SemiBold,letterSpacing=(-.4).sp)
        }
        if(feedback) {
            val a = ride.attempts.last()
            val gain = ride.score.last
            val haptics=LocalHapticFeedback.current
            val calm=LocalCalm.current
            LaunchedEffect(a.id) {
                if(!calm && gain.total>0) haptics.performHapticFeedback(
                    if(gain.boss>0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
            }
            val tone = if(a.score==100)lime else sunset
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(tone).padding(16.dp),
                verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(if (a.score==100) "+${gain.total} Punkte" else if(gain.saved) "Rettungsring aktiv" else "Noch nicht richtig",
                    color=ink,style=type.headlineSmall,fontWeight=scoreText)
                if (a.score==100) {
                    val details = listOf("100 Basis") + listOfNotNull(
                        if(gain.chain>0)"${gain.chain} Serie" else null,
                        if(gain.pilot>0)"${gain.pilot} ${ride.pilot.title}" else null,
                        if(gain.boss>0)"${gain.boss} Boss" else null
                    ) + gain.powers.map { "${it.value} ${it.key.title}" }
                    Text(details.joinToString(" + "),color=ink,style=type.bodyMedium)
                } else Text("${a.response.ifBlank { "Übersprungen" }} · 0 Punkte",color=ink,style=type.bodyMedium)
            }
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text("Lösung",color=c.primary,style=type.labelLarge)
                Solution(card)
            }
            Action(when { ride.index==11 -> "Zur Auswertung"; pos==2 -> "Joker wählen"; else -> "Weiter" },!m.busy) {
                m.nextWave(ride)
            }
        } else {
            SurfInput(m,ride,card)
        }
        Companion(ride)
        if(ride.picks.isNotEmpty()) PowerStrip(ride)
        if (feedback && m.showGhost && ride.ghostDelta!=null) {
            val delta = requireNotNull(ride.ghostDelta)
            Caption(when {
                delta>0 -> "$delta vor deiner Geisterwelle"
                delta<0 -> "${-delta} hinter deiner Geisterwelle"
                else -> "Gleichauf mit deiner Geisterwelle"
            })
        }
        if (!feedback) {
            val streak = ride.score.streak
            Caption(if(streak==0) "Kein Zeitlimit · 100 Punkte für einen Treffer" else
                "$streak in Serie · Nächster Treffer ${100+minOf(streak,3)*20} Punkte vor Jokern")
        }
    }
}

@Composable
private fun SurfInput(m: Study, ride: Ride, card: Card) {
    val id = ride.id+card.key
    val focus = LocalFocusManager.current
    var mask by rememberSaveable(id) { mutableIntStateOf(0) }
    var text by rememberSaveable(id) { mutableStateOf("") }
    val selected = card.options.indices.filter { (mask and (1 shl it))!=0 }.toSet()
    var free by rememberSaveable(id) { mutableStateOf(false) }
    val locked = m.hardcore || (ride.wave==3 && ride.boss.gate==Gate.ALL)
    val written = (free || locked) && card.options.isNotEmpty()
    if(card.options.isNotEmpty()) RecallToggle(written,locked) { free=it }
    val fast = ride.wave==1 && card.format==Format.SINGLE && !written
    if (card.options.isNotEmpty() && !written) {
        val single = card.format==Format.SINGLE
        Caption(when { fast -> "Ein Tipp gibt deine Antwort direkt ab."; single -> "Wähle eine Antwort."; else -> "Wähle alle richtigen Antworten." })
        val order = remember(id) { card.options.indices.shuffled(Random(id.hashCode())) }
        Stack {
            order.forEachIndexed { index,option ->
                Answer(('A'+index).toString(),card.options[option].label,option in selected,single) {
                    when {
                        fast -> m.surfAnswer(ride,"",setOf(option))
                        single -> mask=1 shl option
                        else -> mask = mask xor (1 shl option)
                    }
                }
            }
        }
    } else {
        val number = card.format==Format.NUMBER
        OutlinedTextField(text,{ if(it.length<=300) text=it },Modifier.fillMaxWidth(),singleLine=true,
            shape=RoundedCornerShape(20.dp),label={ Text(card.entryHint) },
            keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Decimal else KeyboardType.Text,
                autoCorrectEnabled=false))
    }
    val valid = when(card.format) {
        Format.SINGLE,Format.MULTI -> if(written) text.isNotBlank() else selected.isNotEmpty()
        Format.NUMBER -> numeric(text,card.unit)!=null
        else -> text.isNotBlank()
    }
    if (!fast) Action("Antwort prüfen",valid && !m.busy) {
        focus.clearFocus()
        m.surfAnswer(ride,if(written || card.options.isEmpty()) text else "",if(written) emptySet() else selected)
    }
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        TextButton({focus.clearFocus();m.surfAnswer(ride,"",emptySet())},enabled=!m.busy) { Text("Weiß ich nicht") }
    }
}

@Composable
private fun SurfResult(m: Study, ride: Ride) {
    val score = ride.score
    val book = m.state.book
    Sheet {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp))) {
            Sea(Modifier.matchParentSize(),!ride.won)
            Row(Modifier.padding(19.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical=10.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Text(if (ride.record) "NEUER REKORD" else "WELLENRITT",color=lime,style=type.labelLarge,letterSpacing=1.2.sp)
                    Text("${score.points}",color=Color.White,style=type.displayMedium,fontWeight=scoreText)
                    Text(if(ride.won)"${ride.boss.title} besiegt!" else "${ride.boss.title} bleibt.",color=Color.White,style=type.titleMedium)
                }
                Portrait(113.dp,ride.pilot,ride.boss,3,ride.won,active=true)
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            listOf("Richtig" to "${12-ride.wrong.size}/12","Serie" to "${score.peak}","Rekord" to "${book.best}").forEach { (text,n) ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(c.surfaceContainer).padding(vertical=13.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(n,style=type.titleLarge,fontWeight=scoreText)
                    Caption(text)
                }
            }
        }
        if(ride.mastered) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(lime).padding(14.dp),
                horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                Badge(Power.NOVA,40.dp,fired=true)
                Column(Modifier.weight(1f)) {
                    Text("Meisterstern für ${ride.boss.title}",style=type.titleMedium,fontWeight=scoreText,color=ink)
                    Text(ride.boss.mastery.goal,style=type.bodyMedium,color=ink)
                }
            }
        } else Caption("Meisterstern · ${ride.boss.mastery.goal} und ${ride.boss.title} besiegen.")
        Trace(ride,m.showGhost)
        PowerStrip(ride)
        Action("Noch ein Wellenritt",!m.busy) { m.surf() }
        if(ride.wrong.isNotEmpty()) {
            OutlinedButton({ m.start(ride.wrong,12) },Modifier.fillMaxWidth().heightIn(min=52.dp)) {
                Text("Fehler nachlernen (${ride.wrong.size})")
            }
            Caption("Die Übungsrunde ist unabhängig vom Rekord. Deine Joker enden hier.")
        }
        TextButton({m.atlas(1)},Modifier.fillMaxWidth()) { Text("Nächsten Boss wählen") }
        if(ride.wrong.isNotEmpty()) {
            Section("Zum Nachlesen")
            Stack { ride.wrong.forEach { card ->
                Column(Modifier.fillMaxWidth().background(c.surfaceContainer).padding(16.dp),
                    verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(card.prompt,style=type.bodyMedium)
                    Text(card.shownSolution,style=type.titleSmall,fontWeight=scoreText)
                }
            } }
        }
        Caption("Siege  ${book.victories}   ·   Gespielt  ${book.runs}")
    }
}
@Composable
private fun Companion(ride:Ride) {
    var show by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if(show)90f else 0f,motion.fastSpatialSpec())
    val bonus=if(ride.phase==Phase.FEEDBACK)ride.score.last.pilot else 0
    Column {
        Surface({show=!show},Modifier.fillMaxWidth(),shape=RoundedCornerShape(22.dp),color=c.surfaceContainerLow) {
            Row(Modifier.padding(horizontal=11.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                Portrait(38.dp,ride.pilot,beat=bonus,active=bonus>0)
                Text(ride.pilot.title,style=type.titleSmall,fontWeight=scoreText)
                if(bonus>0)Text("+$bonus",style=type.titleSmall,color=c.primary,fontWeight=scoreText)
                Spacer(Modifier.weight(1f))
                Text(ride.boss.title,style=type.labelLarge)
                Portrait(35.dp,ride.pilot,ride.boss)
                Glyph(Mark.Next,Modifier.rotate(turn),size=17.dp)
            }
        }
        AnimatedVisibility(show) {
            Panel {
                Text("${ride.pilot.title} · ${ride.pilot.rule}",fontWeight=FontWeight.Bold)
                Caption("${ride.boss.title} · ${ride.boss.gate.goal} im Finale für +${ride.boss.gate.prize}.")
                Caption("Meisterstern · ${ride.boss.mastery.goal} und den Boss besiegen.")
            }
        }
    }
}
