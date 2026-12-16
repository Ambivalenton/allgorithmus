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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun Breakdown(rows: List<Attempt>, s: LearningState) {
    var topics by rememberSaveable { mutableStateOf(false) }
    val groups = remember(rows,topics) {
        rows.groupBy { a ->
            val card = s.byKey[a.key]
            if (topics) listOfNotNull(card?.subject,card?.topic).joinToString(" · ") else card?.subject.orEmpty()
        }.mapValues { Stats(it.value) }.toList().sortedBy { it.second.percent }
    }
    Choices(listOf("Fächer","Themen"),if(topics)1 else 0) { topics=it==1 }
    Stack {
        groups.forEach { (name,stats) ->
            Column(Modifier.fillMaxWidth().background(c.surfaceContainer).padding(16.dp),
                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(name,Modifier.weight(1f),style=type.titleSmall)
                    Text("${stats.percent} %",fontWeight=FontWeight.Bold)
                }
                LinearProgressIndicator(progress={ stats.percent/100f },modifier=Modifier.fillMaxWidth())
                Caption("${stats.points} von ${stats.rows.size} " + if (stats.rows.size==1) "Punkt" else "Punkten")
            }
        }
    }
}

@Composable
private fun Totals(stats: Stats) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        listOf(Triple("Richtig",stats.fully,lime),Triple("Teilweise",stats.partial,lilac),
            Triple("Falsch",stats.wrong,peach)).forEach { (label,count,tone) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(7.dp)).background(tone).padding(vertical=14.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Text("$count",color=ink,style=type.headlineMedium,fontWeight=FontWeight.ExtraBold)
                Text(label,style=type.labelMedium,color=ink)
            }
        }
    }
}

@Composable
private fun AttemptReview(m: Study, card: Card, attempt: Attempt) {
    var open by rememberSaveable(attempt.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(c.surfaceContainerLow)
        .animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { open=!open }.padding(16.dp),
            horizontalArrangement=Arrangement.spacedBy(11.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Caption("${card.subject} · ${attempt.score} %")
                Text(card.prompt,style=type.titleMedium)
            }
            Glyph(Mark.Next,Modifier.rotate(if(open)90f else 0f))
        }
        if(open) Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Feedback(card,attempt)
            if(attempt.self && card.format==Format.TEXT) {
                Text(attempt.response)
                Criteria(card,attempt.missing) { score,missing->m.assess(attempt,score,missing) }
            }
            if (attempt.score==100 && !attempt.self && card.format!=Format.TEXT) {
                Caption("Deine Antwort")
                Text(attempt.response)
            }
            Row(verticalAlignment=Alignment.CenterVertically) {
                TextButton({ m.start(listOf(card),1) }) { Text("Erneut üben") }
                Spacer(Modifier.weight(1f))
                Star(m,card)
            }
        }
    }
}

@Composable
fun Result(m: Study, run: Round) {
    val s = m.state
    val rows = s.history.filter { it.run==run.id }
    val stats = Stats(rows)
    val retry = rows.filter { it.unsure }.mapNotNull { s.byKey[it.key] }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=margins,verticalArrangement=Arrangement.spacedBy(13.dp)) {
        item {
            Banner("${stats.points} VON ${rows.size} " + if(rows.size==1) "PUNKT" else "PUNKTEN","${stats.percent} %\nerreicht","Zum Start",stats.percent<50) {
                m.go(Page.HOME)
            }
        }
        if(rows.any { it.self && s.byKey[it.key]?.format==Format.TEXT })item {
            Caption("Offene Antworten bitte unten aufklappen und selbst bewerten. Vor der Bewertung zählen sie mit 0 Punkten.")
        }
        item { Totals(stats) }
        if (retry.isNotEmpty()) item {
            Action("${retry.size} erneut üben") { m.start(retry,100) }
            Caption("Enthält Fehler, Teillösungen und unsichere Antworten.",Modifier.padding(top=6.dp))
        }
        item {
            OutlinedButton({ m.start(run.cards,run.cards.size,run.mode) },Modifier.fillMaxWidth().heightIn(min=50.dp)) {
                Text("Runde wiederholen")
            }
        }
        item { Section("Deine Ergebnisse") }
        item { Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { Breakdown(rows,s) } }
        item { Section("Antworten","Zum Öffnen antippen") }
        items(rows,key={it.id}) { a -> s.byKey[a.key]?.let { AttemptReview(m,it,a) } }
    }
}

@Composable
fun History(m: Study) {
    val s = m.state
    val today = LocalDate.now()
    val stats = remember(s) { Stats(s.history) }
    val dates = remember(s,today) { s.history.groupingBy { it.date }.eachCount() }
    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val max = week.maxOf { dates[it]?:0 }.coerceAtLeast(1)
    val formatter = DateTimeFormatter.ofPattern("EE",Locale.GERMAN)
    LazyColumn(Modifier.fillMaxSize(),contentPadding=margins,verticalArrangement=Arrangement.spacedBy(13.dp)) {
        if (s.book.runs>0) item {
            RideHistory(m,s.book)
        }
        if (s.history.isEmpty()) {
            item {
                Banner("DEIN VERLAUF","Die erste\nRunde wartet","Zum Start") { m.go(Page.HOME) }
                Caption("Nach der ersten Antwort siehst du hier deine Lernwoche und deine Ergebnisse pro Thema.",
                    Modifier.padding(12.dp))
            }
        } else {
            item {
                Panel {
                    Text("Deine Lernwoche",style=type.titleLarge,fontWeight=FontWeight.Bold)
                    val streak = stats.streak(today)
                    val answers = week.sumOf { dates[it]?:0 }
                    val attempts = if(answers==1) "Eine Antwort" else "$answers Antworten"
                    Caption("$attempts · " + if (streak==1) "1 Lerntag" else "$streak Tage in Folge")
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        week.forEach { day ->
                            val n = dates[day]?:0
                            var visible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) { visible=true }
                            val height by animateDpAsState(if(visible)(4+68*n/max).dp else 4.dp,motion.slowSpatialSpec())
                            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally,
                                verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                Text("$n",style=type.labelMedium)
                                Box(Modifier.height(80.dp),contentAlignment=Alignment.BottomCenter) {
                                    Spacer(Modifier.width(24.dp).height(height.coerceAtLeast(3.dp)).clip(CircleShape)
                                        .background(if(n>0)c.primary else c.outlineVariant))
                                }
                                Text(day.format(formatter),style=type.labelMedium)
                            }
                        }
                    }
                }
            }
            item { Section("Gesamt","${stats.percent} % der Punkte") }
            item { Totals(stats) }
            item { Caption("${s.memory.size} von ${s.cards.size} Fragen bearbeitet · ${s.history.size} Antworten im aktuellen Bestand") }
            item { Column(verticalArrangement=Arrangement.spacedBy(10.dp)) { Breakdown(s.history,s) } }
            item { Section("Letzte Antworten") }
            items(s.history.asReversed().take(50),key={it.id}) { a -> s.byKey[a.key]?.let { AttemptReview(m,it,a) } }
        }
    }
}
