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
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt

@Composable
fun Home(m: Study) {
    val s = m.state
    val current = s.round?.takeUnless(Round::finished)
    val today = LocalDate.now()
    val done = remember(s,today) { s.history.count { it.date == today } }
    val due = remember(s,m.now) { s.due(m.now) }
    val size = minOf(10,s.cards.size)
    Sheet {
        if (s.cards.isEmpty()) {
            Banner("DATENQUELLE","Verbinde dein\nHomelab","Einrichten") { m.go(Page.SERVER) }
            Caption("Lade ein freigegebenes Fragenpaket vom Gateway. Danach kannst du auch offline lernen.")
            return@Sheet
        }
        if (s.cards.count { it.format in formatsForRide } >= 12) SurfHome(m)
        if (s.cards.count { it.format in formatsForRide } >= 3) EndlessTile(m)
        if (current!=null) Stack {
            Tile(Mark.History,"${current.mode.label} fortsetzen","Frage ${current.index+1} von ${current.cards.size}",lime) {
                m.go(Page.PLAY)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically) {
            Glyph(Mark.Calendar,tint=c.primary,size=19.dp)
            Spacer(Modifier.width(7.dp))
            Text("$done heute",style=type.labelLarge)
            Spacer(Modifier.weight(1f))
            Glyph(Mark.Clock,tint=c.primary,size=19.dp)
            Spacer(Modifier.width(7.dp))
            Text("${due.size} fällig",style=type.labelLarge)
            Spacer(Modifier.weight(1f))
            val streak = remember(s,today) { Stats(s.history).streak(today) }
            Glyph(Mark.Model,tint=c.primary,size=19.dp)
            Spacer(Modifier.width(7.dp))
            Text(if(streak==1) "1 Lerntag" else "$streak Lerntage",style=type.labelLarge)
        }
        if (due.isNotEmpty() || s.retry.isNotEmpty() || s.round?.finished == true) {
            Stack {
                if (due.isNotEmpty()) Tile(Mark.Clock,"Jetzt wiederholen",if (due.size==1) "Eine fällige Frage" else "${due.size} fällige Fragen",lime) {
                    m.start(due,100)
                }
                if (s.retry.isNotEmpty()) Tile(Mark.Reload,"Noch unsicher",if (s.retry.size==1) "Eine Frage gezielt üben" else "${s.retry.size} Fragen gezielt üben",peach) {
                    m.start(s.retry,100)
                }
                if (s.round?.finished == true) Tile(Mark.Stats,"Letzte Auswertung","${Stats(s.session).percent} % erreicht") {
                    m.go(Page.PLAY)
                }
            }
        }
        Section("Dein Training")
        Stack {
            Tile(Mark.Wave,"Tagesmix",if(size==1) "Eine Frage" else "$size Fragen für dich",Color(0xFFA9E6DC)) { m.start() }
            Tile(Mark.Setup,"Runde planen","Fächer, Fragetypen und Umfang",lilac) { m.builder() }
            Tile(Mark.Cards,"Karteikarten","Aufdecken und selbst bewerten",peach) { m.builder(mode=Mode.FLASH) }
            Tile(Mark.Learn,"Prüfung","Auswertung am Schluss",lime) { m.builder(mode=Mode.EXAM) }
        }
        Section("Fächer","${s.cards.size} Fragen")
        val subjects = remember(s) { s.cards.groupBy(Card::subject).entries.toList() }
        subjects.chunked(2).forEachIndexed { index, pair ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { j, (name,cards) ->
                    val seen = cards.count { it.key in s.memory }
                    val tone = listOf(lilac,peach,lime,Color(0xFFA9E6DC),Color(0xFFFFDB93),Color(0xFFC1DDFF))[(2*index+j)%6]
                    Surface({m.builder(name)},Modifier.weight(1f),shape=RoundedCornerShape(24.dp),color=c.surfaceContainer) {
                        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(33.dp).clip(MaterialShapes.Cookie7Sided.toShape()).background(tone),
                                contentAlignment=Alignment.Center) {
                                Text(name.take(1),color=ink,fontWeight=FontWeight.Bold)
                            }
                            Text(name,style=type.titleMedium,fontWeight=FontWeight.Bold,minLines=2)
                            Caption("$seen von ${cards.size} geübt")
                            LinearProgressIndicator(progress={ seen.toFloat()/cards.size },modifier=Modifier.fillMaxWidth())
                        }
                    }
                }
                if(pair.size==1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun Selector(title: String, value: String, options: List<String>, onChoose: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val turn by animateFloatAsState(if(open) 90f else 0f,motion.defaultSpatialSpec())
    Surface({open=!open},Modifier.fillMaxWidth(),shape=RoundedCornerShape(8.dp),color=c.surfaceContainer) {
        Row(Modifier.padding(horizontal=17.dp,vertical=16.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(title,style=type.titleSmall)
            Box(Modifier.weight(1f),contentAlignment=Alignment.CenterEnd) {
                Text(value,style=type.bodyMedium,color=c.primary,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            Glyph(Mark.Next,Modifier.rotate(turn),size=18.dp)
        }
    }
    AnimatedVisibility(open) {
        val scroll = rememberLazyListState()
        LazyColumn(Modifier.heightIn(max=248.dp).fillMaxWidth().background(c.surfaceContainerLow),state=scroll) {
            items(options.distinct()) { option ->
                Row(Modifier.fillMaxWidth().clickable { open=false; onChoose(option) }.heightIn(min=48.dp)
                    .padding(horizontal=18.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    Text(option,Modifier.weight(1f),color=if(option==value)c.primary else c.onSurface)
                    if(option==value) Glyph(Mark.Check,tint=c.primary)
                }
            }
        }
    }
}

@Composable
fun Choices(labels: List<String>, selected: Int, change: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
        labels.forEachIndexed { i, label ->
            val active = i == selected
            val radius by animateDpAsState(if(active) 26.dp else 7.dp,motion.defaultSpatialSpec())
            val weight by animateFloatAsState(if(active) 1.15f else 1f, motion.defaultSpatialSpec())
            Surface({ change(i) },Modifier.weight(weight).semantics { this.selected=active },
                color=if(active)c.primary else c.surfaceContainerHigh,
                shape=RoundedCornerShape(radius.coerceAtLeast(0.dp))) {
                Box(Modifier.heightIn(min=48.dp).padding(horizontal=4.dp,vertical=8.dp),contentAlignment=Alignment.Center) {
                    Text(label,style=type.labelLarge,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        }
    }
}

@Composable
fun Builder(m: Study) {
    val f = m.filter
    val s = m.state
    val subjects = s.cards.map(Card::subject).distinct().sorted()
    val available = s.cards.filter { f.subject == null || it.subject == f.subject }
    val pool = s.cards.filter { f.accepts(it,s.stars) }
    val count = minOf(f.count,pool.size)
    Sheet {
        Choices(Mode.entries.map { if(it==Mode.FLASH) "Karten" else it.label },f.mode.ordinal) {
            m.filter=f.copy(mode=Mode.entries[it],format=null)
        }
        Caption(when(f.mode) {
            Mode.PRACTICE -> "Nach jeder Antwort bekommst du die Lösung und eine kurze Rückmeldung."
            Mode.EXAM -> "Du siehst die Lösungen erst am Ende. Fragen mit reiner Selbstkontrolle entfallen."
            Mode.FLASH -> "Rufe die Antwort aus dem Gedächtnis ab und bewerte dich nach dem Aufdecken."
        })
        Panel(tone=c.primaryContainer) {
            Text(if(pool.size==1) "Eine Frage" else "$count von ${pool.size} Fragen",style=type.headlineSmall,fontWeight=FontWeight.Bold,color=c.onPrimaryContainer)
            val max = minOf(pool.size,100).coerceAtLeast(2)
            Slider(value=count.coerceAtLeast(1).toFloat(),onValueChange={ m.filter=f.copy(count=it.roundToInt()) },
                valueRange=1f..max.toFloat(), enabled=pool.size>1,steps=max-2)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                listOf(5,10,20,50,100).forEach { n ->
                    TextButton({ m.filter=f.copy(count=n) },enabled=pool.size>=n,contentPadding=PaddingValues(3.dp),
                        modifier=Modifier.weight(1f)) { Text("$n") }
                }
            }
        }
        if(f.mode!=Mode.FLASH) RecallSetting(m)
        val formats = Format.entries.filter { option ->
            (f.mode!=Mode.EXAM || option!=Format.REVIEW) && s.cards.any { it.format == option }
        }
        Stack {
            Selector("Fach",f.subject?:"Alle", listOf("Alle")+subjects) {
                m.filter=f.copy(subject=it.takeUnless { it=="Alle" },topic=null,source=null)
            }
            Selector("Thema",f.topic?:"Alle",listOf("Alle")+available.map(Card::topic).distinct().sorted()) {
                m.filter=f.copy(topic=it.takeUnless { it=="Alle" },source=null)
            }
            Selector("Fragetyp",f.format?.label?:"Gemischt",listOf("Gemischt")+formats.map(Format::label)) { value ->
                m.filter=f.copy(format=formats.find { it.label==value })
            }
            Selector("Schwierigkeit",f.difficulty?.toString()?:"Alle",listOf("Alle")+available.map { it.difficulty.toString() }.distinct().sorted()) {
                m.filter=f.copy(difficulty=it.toIntOrNull())
            }
            val sources = available.filter { f.topic==null || it.topic==f.topic }.map(Card::section)
                .filter(String::isNotBlank).distinct().sorted()
            Selector("Bereich",f.source?:"Alle",listOf("Alle")+sources) {
                m.filter=f.copy(source=it.takeUnless { it=="Alle" })
            }
            Row(Modifier.fillMaxWidth().background(c.surfaceContainer).padding(horizontal=17.dp,vertical=4.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text("Nur gemerkte Fragen",Modifier.weight(1f),style=type.titleSmall)
                Switch(f.marked,{m.filter=f.copy(marked=it)})
            }
        }
        if (pool.isEmpty()) Caption("Keine passenden Fragen. Ändere einen Filter oder setze die Auswahl zurück.")
        Action("Runde starten",count>0 && !m.busy) { m.start(pool,count,f.mode) }
    }
}

@Composable
fun Solution(card: Card) {
    Text(card.shownSolution,style=type.titleMedium,fontWeight=FontWeight.Bold)
    if (card.explanation.isNotBlank()) Text(card.explanation,style=type.bodyMedium)
    if (card.source.isNotBlank()) Caption(card.source)
}

@Composable
fun Bank(m: Study) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    val state = m.state
    val searchIndex by produceState<Map<String,String>>(emptyMap(),state.scope,state.cards) {
        value=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            state.cards.associate { card -> card.key to normalized(listOf(card.prompt,card.solution,card.subject,
                card.topic,card.source,card.format.label,card.accepted.joinToString(" ")).joinToString(" ")) }
        }
    }
    val shown = remember(state,query,filter,searchIndex) {
        val search=normalized(query)
        val unsure=if(filter==2) state.retry.mapTo(mutableSetOf(),Card::key) else emptySet()
        state.cards.filter {
            (filter==0 || filter==1 && it.id in state.stars || filter==2 && it.key in unsure) &&
                (search.isEmpty() || searchIndex[it.key]?.contains(search)==true)
        }
    }
    val scroll = rememberLazyListState()
    LaunchedEffect(query,filter) { if (scroll.firstVisibleItemIndex>0) scroll.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize(),state=scroll,contentPadding=margins,verticalArrangement=Arrangement.spacedBy(9.dp)) {
        item {
            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),shape=CircleShape,singleLine=true,
                placeholder={Text("Frage, Fach oder Begriff")},leadingIcon={Glyph(Mark.Search)},
                trailingIcon={if(query.isNotEmpty()) IconButton({query=""}) { Glyph(Mark.Close,name="Suche löschen") }})
        }
        item { Choices(listOf("Alle","Gemerkt","Unsicher"),filter) { filter=it } }
        item { Section("Fragenbank","${shown.size} Treffer") }
        if(shown.isEmpty()) item { Caption("Keine Treffer für diese Auswahl.") }
        items(shown,key={it.key}) { card ->
            val open = expanded==card.key
            Surface(shape=RoundedCornerShape(22.dp),color=c.surfaceContainer) {
                Column(Modifier.fillMaxWidth().animateContentSize()) {
                    Row(verticalAlignment=Alignment.CenterVertically,modifier=Modifier.padding(end=7.dp)) {
                        Column(Modifier.weight(1f).clickable { expanded=if(open)null else card.key }.padding(16.dp),
                            verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Caption("${card.subject} · ${card.format.label}")
                            Text(card.prompt,style=type.titleMedium,maxLines=if(open) Int.MAX_VALUE else 3,overflow=TextOverflow.Ellipsis)
                        }
                        Star(m,card)
                    }
                    if(open) Column(Modifier.padding(start=16.dp,end=16.dp,bottom=12.dp),
                        verticalArrangement=Arrangement.spacedBy(9.dp)) {
                        HorizontalDivider()
                        Solution(card)
                        FilledTonalButton({ m.start(listOf(card),1) }) { Text("Einzeln üben") }
                    }
                }
            }
        }
    }
}
