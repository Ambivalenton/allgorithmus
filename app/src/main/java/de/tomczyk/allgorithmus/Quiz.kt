package de.tomczyk.allgorithmus

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable private fun <T> Chips(items:List<T>,chosen:Set<T>,name:(T)->String={it.toString()},update:(Set<T>)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for(value in items) {
            val selected=value in chosen
            FilterChip(selected,{update(if(selected)chosen-value else chosen+value)},{Text(name(value))})
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Quiz(vm:Cabin,lab:()->Unit) {
    val fx=LocalSound.current
    val f=vm.filter
    val mind=vm.mind
    val bank=mind.bank
    val marks=vm.state.marks
    val total=remember(mind,f,marks) { f.pool(mind,marks).size }
    val subjects=remember(bank){bank.map { it.subject }.distinct().sorted()}
    val topics=remember(bank,f.subjects) {
        bank.filter { f.subjects.isEmpty() || it.subject in f.subjects }.map { it.topic }.distinct().sorted()
    }
    val dossiers=remember(mind,f,marks) { if(f.mode==Mode.CASE)
        f.copy(file="").pool(mind,marks).groupBy { it.family } else emptyMap() }
    val startLabel=if(f.mode!=Mode.CASE) "Quiz starten · ${minOf(f.count,total)}"
        else dossiers[f.file]?.let { "Fallakte starten · ${it.roundSize(f.count)}" } ?: "Fallakte starten"
    var section by rememberSaveable {mutableIntStateOf(-1)}
    val sheetNames=listOf("Fächer & Themen","Prüfung & Niveau","Format & Umfang","Fallakte")
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=9.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Line {
                Title("Quiz",32,modifier=Modifier.weight(1f))
                Tool(20,"Zurücksetzen"){vm.filter=Filter()}
                Tool(2,"Lernprofil und Pakete",Iris) {vm.profilePage=0;lab()}
            }
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                val symbols=listOf(2,0,9,15,13,1)
                Mode.entries.chunked(2).forEach { pair->
                    Line {
                        for(m in pair) {
                            val active=f.mode==m
                            val tone=palette[m.ordinal]
                            val bg by animateColorAsState(if(active)tone else Panel,label="Quizfarbe")
                            val r by androidx.compose.animation.core.animateDpAsState(if(active)34.dp else 17.dp,
                                androidx.compose.animation.core.spring(.59f,330f),label="Spielart")
                            val ink=if(active)Ink else Milk
                            Row(Modifier.weight(1f).clip(RoundedCornerShape(r)).background(bg)
                                .clickable {fx.cue(Cue.TAP);vm.filter=f.copy(mode=m,focus=null,file="")}.heightIn(min=59.dp)
                                .padding(horizontal=13.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(9.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                val turn by androidx.compose.animation.core.animateFloatAsState(if(active)1f else 0f,
                                    androidx.compose.animation.core.spring(.44f,350f),label="Quizmodus")
                                Glyph(symbols[m.ordinal],if(active)ink else tone,Modifier.size(22.dp).graphicsLayer {
                                    scaleX=1f+.14f*turn;scaleY=scaleX;rotationZ=12f*(1-turn)
                                })
                                Text(m.label,color=ink,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            AnimatedContent(f.mode,label="Fokus") { mode->
                Copy(when(mode) {
                    Mode.ADAPT->if(f.guided) {
                        if(mind.advancedPercent==0)"AP1 · zuerst neue Aufgaben" else "AP1 und AP2 · ${mind.reviewPercent} % Wiederholung bei Fälligkeit"
                    } else f.focus?.label ?: mind.target?.takeIf { it in f.pool(mind,marks) }?.let { "Fokus · ${it.topic}" } ?: "Neue Fragen und fällige Wiederholungen"
                    Mode.RANDOM->"Zufall aus deiner Auswahl"
                    Mode.MARKS->"Deine gespeicherten Fragen"
                    Mode.ERRORS->"Zuletzt noch unsicher"
                    Mode.OWN->"Deine aktivierten Fragenpakete"
                    Mode.CASE->"Zusammenhängende Teilaufgaben mit gemeinsamen Unterlagen"
                },size=14)
            }
            val hints=listOf((f.subjects+f.topics).joinToString().ifEmpty{"Alle Fächer"},
                (f.exams+listOf(f.paper).filter { it.isNotBlank() }+f.fields.map { "LF $it" }+f.levels.map { "Stufe $it" }).joinToString().ifEmpty{"Alle Lernfelder"},
                "${f.count} Aufgaben · "+if(f.visual)"Schaubilder" else if(f.kinds.isEmpty())"Gemischt" else f.kinds.joinToString { it.title },
                dossiers[f.file]?.firstOrNull()?.caseTitle ?: "Zufall")
            Column(Modifier.clip(RoundedCornerShape(24.dp)),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                for(i in 0..if(f.mode==Mode.CASE)3 else 2) {
                    Line(Modifier.background(Panel).clickable {section=i}.heightIn(min=60.dp).padding(horizontal=16.dp,vertical=8.dp)) {
                        Glyph(listOf(0,11,17,1)[i],Iris)
                        Column(Modifier.weight(1f)) {
                            Title(sheetNames[i],16)
                            Text(hints[i],color=Haze,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=13.sp)
                        }
                        Glyph(3,Haze)
                    }
                }
            }
            Line {
                FilterChip(f.recall,{vm.filter=f.copy(recall=!f.recall)},{ Text("Freitext") },Modifier.weight(1f),
                    leadingIcon={Glyph(if(f.recall)5 else 1,Iris,Modifier.size(18.dp))})
                FilterChip(f.timer,{vm.filter=f.copy(timer=!f.timer)},{Text("Zeitlimit")},Modifier.weight(1f),
                    leadingIcon={Glyph(if(f.timer)5 else 15,Honey,Modifier.size(18.dp))})
            }
            if(f.mode==Mode.OWN)TextButton({vm.profilePage=1;lab()}){Text("Fragenpakete verwalten")}
        }
        if(total==0)Copy("Keine Treffer · Auswahl ändern",Honey,14)
        Action(startLabel,total>0 && !vm.busy,Sea){vm.quiz()}
        Spacer(Modifier.height(6.dp))
    }
    if(section>=0)ModalBottomSheet(onDismissRequest={section=-1},containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=18.dp),
            verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Line {
                Title(sheetNames[section],22,modifier=Modifier.weight(1f))
                TextButton({vm.filter=when(section){
                    0->f.copy(subjects=emptySet(),topics=emptySet(),file="")
                    1->f.copy(exams=emptySet(),paper="",levels=emptySet(),fields=emptySet(),file="")
                    2->f.copy(kinds=emptySet(),count=10,visual=false)
                    else->f.copy(file="")
                }}){Text("Alle")}
            }
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                when(section) {
                    0->{
                        Label("Fächer")
                        Chips(subjects,f.subjects){vm.filter=f.copy(subjects=it,topics=emptySet(),focus=null,file="")}
                        Label("Unterthemen")
                        Chips(topics,f.topics){vm.filter=f.copy(topics=it,focus=null,file="")}
                    }
                    1->{
                        Label("Prüfungsbezug")
                        Chips(remember(bank){bank.map { it.exam }.distinct().sorted()},f.exams){vm.filter=f.copy(exams=it,paper="",file="")}
                        if(f.exams.isEmpty() || "AP2" in f.exams) {
                            Label("Schriftliche AP2")
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                for(paper in listOf("Digitales Geschäftsmodell","Kaufmännische Unterstützung")) {
                                    FilterChip(f.paper==paper,{
                                        vm.filter=f.copy(paper=if(f.paper==paper)"" else paper,file="")
                                    },{Text(paper)})
                                }
                            }
                        }
                        Label("Lernfelder")
                        Chips((1..12).toList(),f.fields,{"LF $it"}){vm.filter=f.copy(fields=it,file="")}
                        Label("Niveau")
                        Chips(listOf(1,2,3),f.levels,{listOf("Einstieg","Grundlagen","Anwendung")[it-1]}){vm.filter=f.copy(levels=it,file="")}
                    }
                    2->{
                        if(f.mode==Mode.CASE)Copy("Prüfungsfälle starten mit allen Teilaufgaben. Die Filter helfen bei der Auswahl.",size=13)
                        Label("Aufgaben pro Quiz")
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            for(n in listOf(5,10,15,20,30,50))FilterChip(f.count==n,{vm.filter=f.copy(count=n)},{Text(n.toString())})
                        }
                        Toggle("Nur mit Schaubild",f.visual){vm.filter=f.copy(visual=it)}
                        Label("Fragetypen")
                        Chips(Kind.entries,f.kinds,{it.title}){vm.filter=f.copy(kinds=it)}
                    }
                    3->{
                        TextButton({vm.filter=f.copy(file="")}){Text("Zufälliger Auftrag")}
                        dossiers.entries.sortedByDescending { it.value.first().dossier!=null }.forEach { (k,rows)->
                            val first=rows.first()
                            TextButton({vm.filter=f.copy(file=k);section=-1}) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(first.caseTitle)
                                    if(first.dossier!=null)Copy(first.exam+" · "+first.tags.first()+" · "+
                                        rows.size+" Teilaufgaben",size=13)
                                    else Copy(rows.roundSize(f.count).toString()+" Teilaufgaben",size=13)
                                }
                            }
                        }
                    }
                }
            }
            Action("Fertig · $total Fragen",icon=5){section=-1}
        }
    }
}

@Composable fun Lab(vm:Cabin,close:()->Unit) {
    val context=LocalContext.current
    val mind=vm.mind
    val log=mind.history
    val n=log.count { it.points==100 }
    val today=remember(log){mind.last.values.count { it.due<=System.currentTimeMillis() }}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)vm.inspect(it)}
    var raw by remember { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    val topics=remember(mind){mind.bank.filter { !it.id.startsWith("local-") }.distinctBy { it.topic }.sortedBy { it.topic }}
    val anchor=topics.find { it.topic==selected } ?: mind.target?.takeUnless { it.id.startsWith("local-") }
        ?: topics.find { it.module=="C02" }
    val prompt=remember(mind,anchor){mind.promptFor(anchor)}
    var tab by rememberSaveable {mutableIntStateOf(vm.profilePage)}
    Column(Modifier.fillMaxSize().padding(top=8.dp)) {
        Line(Modifier.padding(horizontal=18.dp)) {
            Title("Bordcomputer",26,modifier=Modifier.weight(1f))
            Tool(6,"Profil schließen",click=close)
        }
        Line(Modifier.padding(horizontal=18.dp,vertical=10.dp)) {
            listOf("Profil","Pakete","Design").forEachIndexed { index,name->
                val active=tab==index
                val bg by animateColorAsState(if(active)Iris else Panel,label="Bereich")
                val shape by androidx.compose.animation.core.animateDpAsState(if(active)26.dp else 15.dp,label="Bereichsform")
                Box(Modifier.weight(1f).clip(RoundedCornerShape(shape)).background(bg).clickable {tab=index}
                    .heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    Label(name,if(active)Ink else Milk)
                }
            }
        }
        AnimatedContent(tab,label="Bordcomputer") { page->
          Screen {
            if(page==0) {
        DailySettings(vm.state)
        Tile {
            Label("AUF DIESEM GERÄT",Sea)
            Title("$n / ${log.size}",34)
            Copy("Richtig  ·  $today fällig")
            WaveTrack(n.toFloat()/log.size.coerceAtLeast(1))
            Label("${mind.ap1Breadth} verschiedene AP1-Aufgaben",Sea)
            Copy(if(mind.advancedPercent==0)"Ab 85 verschiedenen AP1-Aufgaben mischen sich weitere Prüfungsbereiche dazu." else "Anteil weiterer Prüfungsbereiche · ca. ${mind.advancedPercent} %",size=13)
            if(mind.gaps.isEmpty())Copy("Nach ein paar unterschiedlichen Aufgaben siehst du hier deinen Lernbedarf.")
            mind.gaps.take(4).forEach { gap->
                Line {
                    Column(Modifier.weight(1f)) { Title(gap.label,17);Copy(gap.summary,size=13) }
                    TextButton({
                        val q=mind.bank.firstOrNull(gap::fits)
                        vm.filter=when(gap.group) {
                            "kind"->Filter(kinds=setOfNotNull(q?.kind))
                            "subject"->Filter(subjects=setOf(gap.label))
                            "topic"->Filter(topics=setOf(gap.label))
                            else->Filter(focus=gap)
                        }
                        vm.page=1;close()
                    }){Text("Üben")}
                }
            }
        }
        if(log.isNotEmpty())Fold("Letzte Versuche","Zeit, Hilfe und nächster Abruf") {
            val formatter=remember { java.text.SimpleDateFormat("dd.MM. · HH:mm",java.util.Locale.GERMANY) }
            log.takeLast(16).asReversed().forEach { a->
                mind.byId[a.id]?.let { q->
                    Column(Modifier.fillMaxWidth().background(Loft,RoundedCornerShape(18.dp)).padding(14.dp)) {
                        Label(q.topic+"  ·  "+a.points+" %",if(a.points==100)Sea else Honey)
                        Copy(q.prompt.substringBefore("\n\n").take(110),Milk,14)
                        Copy(a.origin+"  ·  "+a.ms/1000+" s  ·  "+(if(a.written)"Frei" else "Auswahl")+
                            (if(a.aided)"  ·  Tipp" else ""),size=13)
                        Copy("Wiederholen ab "+formatter.format(java.util.Date(a.due)),size=13)
                    }
                }
            }
        }
        Fold("Wie lernt Allgorithmus?") {
            Copy("Ein kleines neuronales Netz lernt auf dem Gerät aus Treffern, Bearbeitungszeit, Aufgabenmerkmalen und Antwortform. Neue Fälle prüfen, ob der Transfer klappt. Schnelle Wiederholungen und offene Antworten zählen weniger.")
            Copy("Das sind Übungshinweise und keine Prüfungsprognosen. Der nächste Abruf liegt je nach Ergebnis zwischen zehn Minuten und 60 Tagen. Zeitvergleiche beruhen auf geschätzten Richtzeiten.")
            Copy("${mind.bank.size} aktive Aufgaben · eigene Übungsfälle zu den KDM-Lernfeldern. Keine offiziellen IHK-Prüfungsfragen.")
        }
            } else if(page==1) {
        Title("Fragenpakete",24)
        Tile {
            Label("01  /  PROMPT",Honey)
            Title(anchor?.topic ?: "Angebotsvergleich",22)
            Copy("Lass dir von einer KI deiner Wahl zehn neue Fälle erstellen. Kopiert werden Thema, Übungsbedarf und Dateiformat. Einzelantworten bleiben hier.",size=14)
            Fold("Thema ändern") {
                TextButton({selected="";copied=false}){Text("Automatisch wählen")}
                FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    topics.forEach { q->FilterChip(selected==q.topic,{selected=q.topic;copied=false},{Text(q.topic)}) }
                }
            }
            Fold("Prompt ansehen") { SelectionContainer { Copy(prompt,size=13) } }
            Action(if(copied)"Kopiert" else "Prompt kopieren",icon=if(copied)5 else 14) {
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Allgorithmus",prompt))
                copied=true
            }
        }
        Tile {
            Label("02  /  IMPORT",Sea)
            Copy("Lade die Markdown-Antwort oder füge sie als Text ein. Prüfe jede Musterlösung vor dem Übernehmen. Eigene Pakete werden nur im Quiz abgefragt.")
            Action("Datei prüfen",!vm.busy,Sea,13){picker.launch(arrayOf("*/*"))}
            Fold("Text einfügen"){
                OutlinedTextField(raw,{if(it.length<=524288)raw=it},Modifier.fillMaxWidth(),minLines=3,maxLines=7,label={Text("Markdown")})
                TextButton({vm.inspect(raw)},enabled=raw.isNotBlank() && !vm.busy){Text("Text prüfen")}
            }
            vm.preview?.let { check->
                Title("${check.exercises.size} neu · ${check.duplicates} doppelt",19)
                check.problems.forEach { Copy(it,Rose) }
                for(q in check.exercises)Fold(q.prompt) {
                    if(q.choice)Copy(q.options.joinToString("\n"))
                    Copy(q.solution+" "+q.unit,Sea);Copy(q.why)
                }
                Action("Geprüft übernehmen",check.exercises.isNotEmpty() && check.problems.isEmpty() && !vm.busy){vm.adopt();raw=""}
                TextButton({vm.preview=null}){Text("Verwerfen")}
            }
            vm.packs.forEach { pack->
                Toggle(pack.rows.firstOrNull()?.topic ?: "Paket",pack.active,"${pack.rows.size} Aufgaben · ${pack.key.take(6)}"){vm.toggle(pack)}
            }
        }
            } else {
                Title("Design",25)
                ThemeChooser(vm)
                Tile(pad=14) {
                    Label("KLANG & HAPTIK")
                    AudioOptions()
                }
                Copy("Systemfarbe folgt deinem Gerät. Die Farbe des App-Symbols stellst du im Launcher ein.",size=14)
                AboutAllgorithmus()
                Label("Allgorithmus ${androidx.compose.ui.res.stringResource(R.string.release_name)}  ·  ${mind.bank.size} Aufgaben")
            }
          }
        }
    }
}
