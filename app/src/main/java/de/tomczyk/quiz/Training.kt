@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import kotlin.random.Random

@Composable
fun Play(m: Study) {
    val state = m.state
    val round = state.round ?: return
    val slide = motion.defaultSpatialSpec<IntOffset>()
    val calm=LocalCalm.current
    Column {
        if(!round.finished && round.mode==Mode.EXAM && round.cards.all { it.office==31 })Dossier(m,round)
        if (!round.finished) {
            val position by animateFloatAsState((round.index+1f)/round.cards.size,motion.defaultEffectsSpec())
            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=10.dp),
                horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
                LinearWavyProgressIndicator(progress={position.coerceIn(0f,1f)},modifier=Modifier.weight(1f),
                    trackColor=c.surfaceContainerHighest,amplitude={ 1f })
                Text("${round.index+1} / ${round.cards.size}",style=type.titleSmall)
            }
        }
        AnimatedContent(round,transitionSpec={
            if(calm)fadeIn() togetherWith fadeOut() else (slideInHorizontally(slide) { it/3 } + fadeIn()) togetherWith
                (slideOutHorizontally(slide) { -it/3 } + fadeOut(tween(110)))
        },contentKey={it.id to it.index},label="Frage") { run ->
            if (run.finished) Result(m,run) else {
                val card = requireNotNull(run.current)
                val attempt = state.session.firstOrNull { it.run==run.id && it.key==card.key }
                Question(m,run,card,attempt)
            }
        }
    }
}

@Composable
private fun Question(m: Study, round: Round, card: Card, attempt: Attempt?) {
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val key = round.id+card.key
    val self = round.mode==Mode.FLASH || card.format==Format.REVIEW
    var revealed by rememberSaveable(key) { mutableStateOf(false) }
    var text by rememberSaveable(key) { mutableStateOf("") }
    var mask by rememberSaveable(key) { mutableIntStateOf(0) }
    var confidence by rememberSaveable(key) { mutableIntStateOf(1) }
    var free by rememberSaveable(key) { mutableStateOf(false) }
    val written = (free || m.hardcore) && card.options.isNotEmpty()
    val compare = card.format==Format.TEXT && round.mode==Mode.PRACTICE
    val trace=rememberTrace(m,card,key,!written && !self && card.options.isNotEmpty(),attempt==null && !revealed)
    val selected = card.options.indices.filter { (mask and (1 shl it))!=0 }.toSet()
    val order = remember(key) { card.options.indices.shuffled(Random(key.hashCode())) }
    val ready = when(card.format) {
        Format.SINGLE, Format.MULTI -> if(written) text.isNotBlank() else selected.isNotEmpty()
        Format.NUMBER -> numeric(text,card.unit)!=null
        else -> text.isNotBlank()
    }
    LaunchedEffect(attempt) { if (attempt!=null) scroll.animateScrollTo(0) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(margins),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.primaryContainer).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(11.dp)) {
            Text("${card.subject}  /  ${card.topic}",style=type.labelLarge,fontWeight=FontWeight.Bold,
                color=c.onPrimaryContainer)
            Text(if(written || self)card.freePrompt else card.prompt,style=if (card.prompt.length>135) type.titleLarge else type.headlineSmall,
                color=c.onPrimaryContainer,fontWeight=FontWeight.SemiBold,letterSpacing=(-.4).sp)
            if(card.id.startsWith("own-"))Caption(card.source)
            Text("${card.format.label}   ·   Stufe ${card.difficulty} / 5",color=c.onPrimaryContainer,style=type.labelMedium)
        }

        AnimatedContent(when {
            attempt!=null -> 2
            revealed -> 1
            else -> 0
        },label="Auflösung",transitionSpec={
            (fadeIn(tween(210)) + scaleIn(initialScale=.93f)) togetherWith fadeOut(tween(85))
        }) { step ->
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                if (step == 2 && attempt!=null) {
                    if(card.code=="K000")Receipt(attempt,m) else Feedback(card,attempt)
                    Action(if(round.index==round.cards.lastIndex) "Zur Auswertung" else "Weiter",!m.busy && (card.code!="K000" || attempt.score==100 || attempt.trace.step.isNotBlank())) { m.advance() }
                } else if (step == 1) {
                    Panel {
                        if(compare) { Caption("Dein Vorschlag"); Text(text); HorizontalDivider() }
                        Caption("Musterlösung")
                        Solution(card)
                    }
                    if(compare)Criteria(card) { score,missing->m.submit(card.key,text,emptySet(),-1,score,trace(),missing) }
                    Text("Wie gut wusstest du es?",style=type.titleMedium)
                    Choices(listOf("Noch nicht","Teilweise","Gewusst"),-1) {
                        m.submit(card.key,text,emptySet(),it,it*50,trace())
                    }
                } else if (self) {
                    Caption("Überlege dir deine Antwort. Vergleiche sie anschließend mit der Rückseite.")
                    Action("Karte aufdecken") { revealed=true }
                } else {
                    if (card.options.isNotEmpty()) RecallToggle(written,m.hardcore) { free=it }
                    Column(Modifier.fillMaxWidth().animateContentSize(motion.defaultSpatialSpec())) {
                    if (card.options.isNotEmpty() && !written) {
                        val single = card.format == Format.SINGLE
                        Caption(if(single) "Wähle eine Antwort." else "Wähle alle richtigen Antworten.")
                        Stack {
                            order.forEachIndexed { index,id ->
                                Answer(('A'+index).toString(),card.options[id].label,id in selected,single) {
                                    mask = if(single) 1 shl id else mask xor (1 shl id)
                                }
                            }
                        }
                    } else {
                        val numeric = card.format == Format.NUMBER
                        OutlinedTextField(text,{ if(it.length<=2000) text=it },Modifier.fillMaxWidth(),
                            label={ Text(card.entryHint) },
                            minLines=if(card.format==Format.TEXT) 4 else 1,singleLine=card.format!=Format.TEXT,
                            shape=RoundedCornerShape(22.dp),
                            keyboardOptions=KeyboardOptions(keyboardType=if(numeric) KeyboardType.Decimal else KeyboardType.Text,
                                autoCorrectEnabled=false),
                            supportingText={
                                if(numeric) Text("Dezimalkomma oder Punkt, ohne Tausendertrennzeichen.")
                                else if(compare) Text("Schreibe frei und vergleiche mit dem Lösungsbeispiel.")
                                else if(card.format==Format.TEXT) Text("Selbstbewertung nach dem letzten Teil.")
                            })
                    }
                    }
                    if(!compare) Text("Wie sicher bist du?",style=type.titleSmall)
                    if(!compare) Choices(listOf("Geraten","Unsicher","Sicher"),confidence) { confidence=it }
                    Action(if (round.mode==Mode.EXAM) {
                        if (round.index==round.cards.lastIndex) "Prüfung abschließen" else "Antwort abgeben"
                    } else if(compare) "Mit Lösung vergleichen" else "Prüfen",ready && !m.busy) {
                        focus.clearFocus()
                        if(compare) revealed=true else m.submit(card.key,if(written || card.options.isEmpty()) text else "",if(written) emptySet() else selected,confidence,trace=trace())
                    }
                    TextButton({
                        focus.clearFocus()
                        m.submit(card.key,"",emptySet(),0,trace=trace())
                    },Modifier.align(Alignment.CenterHorizontally),enabled=!m.busy) { Text("Weiß ich nicht") }
                }
            }
        }
    }
}

@Composable
internal fun Answer(letter: String, text: String, active: Boolean, single: Boolean, click: () -> Unit) {
    val radius by animateDpAsState(if(active) 28.dp else 7.dp,motion.defaultSpatialSpec())
    val tone by animateColorAsState(if(active)c.primaryContainer else c.surfaceContainer,motion.defaultEffectsSpec())
    val dot by animateDpAsState(if(active) 13.dp else if(single) 18.dp else 6.dp,motion.fastSpatialSpec())
    Surface(click,Modifier.fillMaxWidth().semantics { selected=active },
        shape=RoundedCornerShape(radius.coerceAtLeast(0.dp)),color=tone) {
        Row(Modifier.heightIn(min=62.dp).padding(horizontal=15.dp,vertical=10.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(35.dp).clip(RoundedCornerShape(dot.coerceAtLeast(0.dp)))
                .background(if(active)c.primary else c.surfaceContainerLowest), contentAlignment=Alignment.Center) {
                if(active) Glyph(Mark.Check,tint=c.onPrimary) else Text(letter,Modifier.clearAndSetSemantics { },fontWeight=FontWeight.Bold)
            }
            Text(text,Modifier.weight(1f),style=type.titleMedium,
                color=if(active)c.onPrimaryContainer else c.onSurface)
        }
    }
}

@Composable
fun Feedback(card: Card, attempt: Attempt) {
    val score = attempt.score
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        Flower(54.dp,score>0,score==0)
        Column(Modifier.weight(1f)) {
            Text(when(score) { 0 -> "Noch nicht richtig"; 100 -> "Richtig!"; else -> "Teilweise richtig" },
                style=type.titleLarge,fontWeight=FontWeight.Bold)
            Caption("$score %  ·  ${when {
                attempt.self -> "Selbsteinschätzung"
                card.format == Format.TEXT -> "Kernpunktabgleich"
                else -> "Lösungsabgleich"
            }}")
        }
    }
    Panel {
        if (!attempt.self && (score!=100 || card.format==Format.TEXT)) {
            Caption("Deine Antwort")
            Text(attempt.response.ifBlank { "Übersprungen" })
            HorizontalDivider()
        }
        Caption("Musterlösung")
        Solution(card)
        if(card.format==Format.TEXT && !attempt.self) {
            card.points.forEach { point ->
                val missed = point.label in attempt.missing
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(if(missed) Mark.Close else Mark.Check,tint=if(missed)c.error else c.tertiary,size=19.dp)
                    Text(point.label + if(missed) " · fehlt" else " · erkannt",style=type.bodyMedium)
                }
            }
            Caption("Der Wortabgleich erkennt weder Sinn noch Widersprüche zuverlässig. Vergleiche deine Formulierung mit der Lösung.")
        }
    }
}
@Composable
fun RecallSetting(m: Study) {
    Surface({ m.setRecall(!m.hardcore) },shape=RoundedCornerShape(24.dp),
        color=if(m.hardcore)c.secondaryContainer else c.surfaceContainer) {
        Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Hardcore",style=type.titleMedium,fontWeight=scoreText)
                Caption(if(m.hardcore) "Ohne Auswahlhilfen in Spiel und Training." else "Alle Auswahlfragen frei beantworten.")
            }
            Switch(m.hardcore,{m.setRecall(it)},Modifier.semantics { contentDescription="Hardcore-Modus" })
        }
    }
}

@Composable
fun RecallToggle(written: Boolean, locked: Boolean, onChange:(Boolean)->Unit) {
    if(locked) Caption("Freitext · ohne Auswahlhilfe")
    else Choices(listOf("Auswahl","Freitext"),if(written) 1 else 0) { onChange(it==1) }
}
