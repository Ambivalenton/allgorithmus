@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import android.app.DatePickerDialog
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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable private fun <T> Chips(items:List<T>,chosen:Set<T>,name:(T)->String={it.toString()},update:(Set<T>)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for(value in items) {
            val selected=value in chosen
            FilterChip(selected,{update(if(selected)chosen-value else chosen+value)},{Text(name(value))})
        }
    }
}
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
    val due=remember(mind) { mind.dueCount(System.currentTimeMillis()) }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=9.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Line {
                Title("Quiz",32,modifier=Modifier.weight(1f))
                Knob(20,"Zurücksetzen"){vm.filter=Filter()}
                Knob(2,"Lernprofil und Pakete",Iris) {vm.profilePage=0;lab()}
            }
            if(due>0)Line(Modifier.clip(RoundedCornerShape(22.dp)).background(Honey.copy(.12f)).padding(12.dp)) {
                Glyph(G.TIME,Honey)
                Column(Modifier.weight(1f)) {
                    Title("$due Wiederholungen fällig",17,Honey)
                    Copy("Jetzt abrufen, bevor die Erinnerung unter 90 % fällt.",size=12)
                }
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
                                Text(m.label,color=ink,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,fontFamily=Grotesk)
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
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                FilterChip(f.recall,{vm.filter=f.copy(recall=!f.recall)},{ Text("Freitext") },
                    leadingIcon={Glyph(if(f.recall)5 else 1,Iris,Modifier.size(18.dp))})
                FilterChip(f.timer,{vm.filter=f.copy(timer=!f.timer)},{Text("Zeitlimit")},
                    leadingIcon={Glyph(if(f.timer)5 else 15,Honey,Modifier.size(18.dp))})
                FilterChip(vm.state.meta.certainty,{vm.meta { it.copy(certainty=!it.certainty) }},{Text("Gewissheit")},
                    leadingIcon={Glyph(if(vm.state.meta.certainty)5 else G.TARGET,Flare,Modifier.size(18.dp))})
            }
            if(f.mode==Mode.OWN)TextButton({vm.profilePage=2;lab()}){Text("Fragenpakete verwalten")}
            Fold("Prüfungsprobe","Echte Dauer, kein Spiel, Note nach IHK-Schlüssel") {
                for(area in Rehearsal.entries) {
                    Line(Modifier.clip(RoundedCornerShape(20.dp)).background(Loft).clickable(enabled=!vm.busy){vm.rehearse(area)}
                        .testTag("rehearsal-${area.name}").padding(12.dp)) {
                        Glyph(G.TIME,Volt)
                        Column(Modifier.weight(1f)) {
                            Title(area.title,16)
                            Copy("${area.minutes} Minuten · ${area.count} Aufgaben · ${area.text}",size=12)
                        }
                        Glyph(3,Haze)
                    }
                }
                Copy("Die Probe nutzt die Lernplanung, aber ohne Tipps und Gewissheit. Unbearbeitete Aufgaben zählen null Punkte.",size=12)
            }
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

private val dateFormat=DateTimeFormatter.ofPattern("d. MMMM yyyy",Locale.GERMANY)
@Composable private fun ExamDate(label:String,day:Long,set:(Long)->Unit) {
    val context=LocalContext.current
    Line {
        Glyph(G.CALENDAR,Volt)
        Column(Modifier.weight(1f)) {
            Title(label,16)
            Copy(if(day<=0)"Noch kein Termin" else LocalDate.ofEpochDay(day).format(dateFormat),size=13)
        }
        TextButton({
            val d=if(day>0)LocalDate.ofEpochDay(day) else LocalDate.now().plusMonths(3)
            DatePickerDialog(context,{_,y,m,dd->set(LocalDate.of(y,m+1,dd).toEpochDay())},d.year,d.monthValue-1,d.dayOfMonth).show()
        }){Text(if(day<=0)"Festlegen" else "Ändern")}
        if(day>0)TextButton({set(0)}){Text("Löschen",color=Haze)}
    }
}

private val trainerQuestions=listOf(
    "Beschreiben Sie Ihr Projekt in drei Sätzen: Ausgangslage, Ziel, Ergebnis.",
    "Warum war das Ziel „%2\$s“ für Ihren Betrieb wichtig? Nennen Sie einen messbaren Nutzen.",
    "Weshalb haben Sie %3\$s gewählt? Welche Alternative haben Sie verworfen und warum?",
    "Welche Risiken gab es, und wie sind Sie damit umgegangen?",
    "Wie haben Sie die Wirtschaftlichkeit geprüft, zum Beispiel mit Kosten-Nutzen-Vergleich oder Amortisation?",
    "Wie haben Sie Datenschutz und IT-Sicherheit berücksichtigt?",
    "Wie haben Sie das Ergebnis „%4\$s“ übergeben: Schulung, Dokumentation, Abnahme?",
    "Was würden Sie heute anders machen, und was haben Sie dabei gelernt?")

/** Profile, diagnosis, packages and design. */
@Composable fun Lab(vm:Cabin,close:()->Unit) {
    val context=LocalContext.current
    val mind=vm.mind
    val log=mind.history
    val meta=vm.state.meta
    val n=log.count { it.points==100 }
    val now=remember(mind) { System.currentTimeMillis() }
    val today=remember(mind){mind.dueCount(now)}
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
            Knob(6,"Profil schließen",click=close)
        }
        Row(Modifier.padding(horizontal=18.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Profil","Diagnose","Pakete","Design").forEachIndexed { index,name->
                val active=tab==index
                val bg by animateColorAsState(if(active)Iris else Panel,label="Bereich")
                val shape by androidx.compose.animation.core.animateDpAsState(if(active)26.dp else 15.dp,label="Bereichsform")
                Box(Modifier.weight(1f).clip(RoundedCornerShape(shape)).background(bg).clickable {tab=index}
                    .semantics { this.selected=active }.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    Label(name,if(active)Ink else Milk)
                }
            }
        }
        AnimatedContent(tab,label="Bordcomputer") { page->
          Screen {
            when(page) {
            0->{
                DailySettings(vm.state)
                Tile {
                    Label("PRÜFUNGSTERMINE",Volt)
                    ExamDate("AP1 · Teil 1",meta.ap1){d->vm.meta { it.copy(ap1=d) }}
                    ExamDate("AP2 · Teil 2",meta.ap2){d->vm.meta { it.copy(ap2=d) }}
                    Copy("Mit Termin gewichtet die Lernplanung den nächsten Prüfungsteil stärker, je näher er rückt.",size=12)
                }
                Tile {
                    Label("AUF DIESEM GERÄT",Sea)
                    Title("$n / ${log.size}",34)
                    Copy("Richtig  ·  $today Wiederholungen fällig")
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
                Logbook(vm)
                Trainer(vm,close)
                if(log.isNotEmpty())Fold("Letzte Versuche","Zeit, Sicherheit und nächster Abruf") {
                    val formatter=remember { java.text.SimpleDateFormat("dd.MM. · HH:mm",Locale.GERMANY) }
                    log.takeLast(16).asReversed().forEach { a->
                        mind.byId[a.id]?.let { q->
                            Column(Modifier.fillMaxWidth().background(Loft,RoundedCornerShape(18.dp)).padding(14.dp)) {
                                Label(q.topic+"  ·  "+a.points+" %",if(a.points==100)Sea else Honey)
                                Copy(q.prompt.substringBefore("\n\n").take(110),Milk,14)
                                Copy(a.origin+"  ·  "+a.ms/1000+" s  ·  "+(if(a.written)"Frei" else "Auswahl")+
                                    (if(a.aided)"  ·  Tipp" else "")+(Certainty.of(a.certainty)?.let { "  ·  "+it.title } ?: ""),size=13)
                                Copy("Wiederholen ab "+formatter.format(java.util.Date(a.due)),size=13)
                            }
                        }
                    }
                }
            }
            1->Diagnosis(vm)
            2->{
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
            }
            else->{
                Title("Design",25)
                ThemeChooser(vm)
                Tile(pad=14) {
                    Label("ZÜNDUNG")
                    Toggle("Schnelle Kaskade",meta.speed>=2,"Spielt die Zündung doppelt so schnell ab"){on->vm.meta { it.copy(speed=if(on)2 else 1) }}
                    Toggle("Gewissheit im Quiz",meta.certainty,"Vor dem Prüfen angeben, wie sicher du bist"){on->vm.meta { it.copy(certainty=on) }}
                }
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
}

/** Collection across runs: rivals, modules and pilots. */
@Composable private fun Logbook(vm:Cabin) {
    val meta=vm.state.meta
    var shown by remember { mutableStateOf<ModuleDef?>(null) }
    val locked=remember(vm.mind,meta) { vm.lockedModules() }
    Fold("Logbuch","${meta.rivals.size}/31 Rivalen · ${meta.modules.size}/${catalog.size} Module · ${meta.wins} Siege") {
        Line { Copy("Reisen",modifier=Modifier.weight(1f)); Digit("${meta.runs}",17) }
        Line { Copy("Weitestes System",modifier=Modifier.weight(1f)); Digit("${meta.bestSystem}",17) }
        Line { Copy("Freigeschaltete Kometenstufe",modifier=Modifier.weight(1f)); Digit("${meta.comet}",17,Rose) }
        Line { Copy("Beste Zündung",modifier=Modifier.weight(1f)); Digit(number(meta.bestIgnition),17,Honey) }
        if(meta.bestNote.isNotBlank())Copy(meta.bestNote,size=12)
        Line { Copy("Längste Todsicher-Serie",modifier=Modifier.weight(1f)); Digit("${meta.sureRun}",17,Flare) }
        if(meta.endless>0)Line { Copy("Weitestes System",modifier=Modifier.weight(1f)); Digit("${meta.endless}",17,Iris) }
        if(meta.calibration>=0)Line { Copy("Beste Kalibrierung · Abweichung",modifier=Modifier.weight(1f)); Digit("${(meta.calibration*100).roundToInt()} %",17,Sea) }
        Label("RIVALEN",Rose)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            for(id in 0..COMMISSION_ID) {
                val beaten=id in meta.rivals
                Sun(id,Modifier.size(40.dp).graphicsLayer { alpha=if(beaten)1f else .22f },
                    (rivalOf(id)?.name ?: "")+if(beaten)", besiegt" else ", noch offen")
            }
        }
        Label("MODUL-ALMANACH",Volt)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            for(d in catalog) {
                val seen=d.key in meta.modules
                val color=if(seen)tint(d.family) else Haze.copy(.35f)
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(.12f)).clickable { shown=d }
                    .semantics { contentDescription=if(seen)d.name else "Unbekanntes Modul" },contentAlignment=Alignment.Center) {
                    Emblem(d.family,color,Modifier.size(28.dp))
                    if(d.key in locked)Glyph(10,Milk,Modifier.size(14.dp).align(Alignment.BottomEnd))
                }
            }
        }
        Label("CREW",Sea)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(p in Pilot.entries) {
                val open=vm.pilotOpen(p)
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Mascot(p,Modifier.size(46.dp).graphicsLayer { alpha=if(open)1f else .3f },false)
                    Text(p.title,color=if(open)Milk else Haze,fontSize=11.sp)
                }
            }
        }
    }
    shown?.let { d->
        val seen=d.key in meta.modules
        AlertDialog(onDismissRequest={shown=null},icon={Emblem(d.family,tint(d.family),Modifier.size(40.dp))},
            title={Title(if(seen)d.name else "Noch nicht entdeckt",21)},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(seen){Copy(d.effect,Milk);Copy(d.term)} else Copy("Taucht im Shop oder in Modulpaketen auf.")
                d.unlock?.let { Copy((if(d.key in locked)"Freischalten: " else "Freigeschaltet: ")+it.text,Honey,13) }
            }},
            confirmButton={TextButton({shown=null}){Text("Schließen")}})
    }
}

/** Preparation for the oral exam on the company project. */
@Composable private fun Trainer(vm:Cabin,close:()->Unit) {
    val project=vm.state.meta.project
    var title by rememberSaveable { mutableStateOf(project.title) }
    var goal by rememberSaveable { mutableStateOf(project.goal) }
    var methods by rememberSaveable { mutableStateOf(project.methods) }
    var result by rememberSaveable { mutableStateOf(project.result) }
    val changed=Project(title,goal,methods,result)!=project
    Fold("Fachgespräch-Trainer","Fragen zu deinem betrieblichen Projekt") {
        Copy("Trage Stichworte zu deinem Projekt ein. Die Fragen orientieren sich am Ablauf des Fachgesprächs: Ziel, Vorgehen, Wirtschaftlichkeit, Ergebnis, Reflexion.",size=13)
        OutlinedTextField(title,{title=it.take(120)},Modifier.fillMaxWidth(),label={Text("Projekttitel")},singleLine=true)
        OutlinedTextField(goal,{goal=it.take(200)},Modifier.fillMaxWidth(),label={Text("Ziel")})
        OutlinedTextField(methods,{methods=it.take(200)},Modifier.fillMaxWidth(),label={Text("Methoden und Werkzeuge")})
        OutlinedTextField(result,{result=it.take(200)},Modifier.fillMaxWidth(),label={Text("Ergebnis")})
        if(changed)TextButton({vm.meta { it.copy(project=Project(title.trim(),goal.trim(),methods.trim(),result.trim())) }}){Text("Speichern")}
        if(project.title.isNotBlank()) {
            Label("SO KÖNNTE DIE KOMMISSION FRAGEN",Rose)
            trainerQuestions.forEachIndexed { i,template->
                val text=template.format(project.title,project.goal.ifBlank { "dieses Ziel" },project.methods.ifBlank { "Ihr Vorgehen" },project.result.ifBlank { "Ihr Ergebnis" })
                Line(Modifier.background(Loft,RoundedCornerShape(16.dp)).padding(10.dp)) {
                    Label("${i+1}",Rose)
                    Copy(text,Milk,14,Modifier.weight(1f))
                }
            }
            Copy("Antworte laut und in ganzen Sätzen. Begründe jede Entscheidung mit einem Kriterium.",size=12)
        }
        val talk=remember(vm.mind) { vm.mind.bank.filter { it.module=="D05" }.map { it.topic }.toSet() }
        if(talk.isNotEmpty())OutlinedButton({vm.filter=Filter(topics=talk);vm.page=1;close()},Modifier.fillMaxWidth()){Text("Kommissionsfragen im Quiz üben")}
    }
}

/** Honest numbers about the learning models, computed from real answers on this device. */
@Composable private fun Diagnosis(vm:Cabin) {
    val mind=vm.mind
    val history=mind.history
    val scores=remember(history) {
        fun pairs(p:(Attempt)->Double)=history.filter { p(it) in 0.0..1.0 && !it.retry }.map { p(it) to it.outcome }
        listOf(quality("Mischer (aktiv)",pairs { it.mix }),quality("FSRS-6",pairs { it.fsrs }),
            quality("Elo",pairs { it.elo }),quality("Altes Netz (Schatten)",pairs { it.forecast }))
    }
    val now=remember(mind) { System.currentTimeMillis() }
    val traces=remember(mind) { mind.brain.traces().values.toList() }
    Title("Diagnose",25)
    Copy("Vor jeder Antwort speichert Allgorithmus, wie wahrscheinlich ein Treffer ist. Hier siehst du, wie gut diese Vorhersagen später gepasst haben.",Milk,14)
    Tile {
        Label("VORHERSAGEGÜTE",Iris)
        Line {
            Copy("Modell",size=12,modifier=Modifier.weight(1.6f))
            Copy("n",size=12,modifier=Modifier.weight(.6f))
            Copy("Log-Loss",size=12,modifier=Modifier.weight(1f))
            Copy("AUC",size=12,modifier=Modifier.weight(.8f))
            Copy("ECE",size=12,modifier=Modifier.weight(.8f))
        }
        for(q in scores)Line {
            Copy(q.model,Milk,13,Modifier.weight(1.6f))
            Text("${q.n}",Modifier.weight(.6f),Haze,style=digits,fontSize=13.sp)
            Text(if(q.n==0)"–" else "%.3f".format(Locale.GERMANY,q.logLoss),Modifier.weight(1f),Milk,style=digits,fontSize=13.sp)
            Text(if(q.auc.isNaN())"–" else "%.2f".format(Locale.GERMANY,q.auc),Modifier.weight(.8f),Milk,style=digits,fontSize=13.sp)
            Text(if(q.n==0)"–" else "%.3f".format(Locale.GERMANY,q.ece),Modifier.weight(.8f),Milk,style=digits,fontSize=13.sp)
        }
        Copy("Log-Loss und ECE: kleiner ist besser. AUC: größer ist besser, 0,5 wäre Raten. Erst ab etwa 200 Antworten sind die Werte aussagekräftig.",size=12)
    }
    val mix=scores.first()
    if(mix.n>0)Tile {
        Label("KALIBRIERUNG DES MISCHERS",Iris)
        val line=Haze.copy(.3f)
        val dot=Sea
        val bar=Iris.copy(.25f)
        Canvas(Modifier.fillMaxWidth().aspectRatio(1.6f).semantics { contentDescription="Kalibrierungsdiagramm: vorhergesagte gegen beobachtete Trefferquote" }) {
            val w=size.width
            val h=size.height
            drawLine(line,Offset(0f,h),Offset(w,0f),2f)
            drawLine(line,Offset(0f,h),Offset(w,h),2f)
            drawLine(line,Offset(0f,0f),Offset(0f,h),2f)
            val most=mix.bins.maxOf { it.third }.coerceAtLeast(1)
            for((i,b) in mix.bins.withIndex()) {
                val bw=w/10
                drawRect(bar,Offset(i*bw+2f,h-h*.25f*b.third/most),Size(bw-4f,h*.25f*b.third/most))
                if(b.third>0)drawCircle(dot,(4+8*b.third.toFloat()/most).dp.toPx()/2,Offset((b.first*w).toFloat(),(h-b.second*h).toFloat()))
            }
        }
        Copy("Punkte auf der Diagonale bedeuten: Eine Vorhersage von 70 % trifft auch in 70 % der Fälle zu.",size=12)
    }
    val certain=history.filter { it.certainty in 1..3 }
    Tile {
        Label("GEWISSHEIT",Flare)
        if(certain.isEmpty())Copy("Noch keine Antworten mit Gewissheit. Im Spiel und im Quiz kannst du vor dem Prüfen angeben, wie sicher du bist.",size=13)
        else {
            val calib=List(7){0}.toMutableList()
            for(a in certain)calib[(a.certainty-1)*2+(if(a.outcome>=1.0)0 else 1)]++
            Calibration(Stats(calib=calib))
            val sure=certain.filter { it.certainty==3 }
            val rate=if(sure.isEmpty())1.0 else sure.count { it.outcome>=1.0 }.toDouble()/sure.size
            Copy(when {
                sure.size<5->"Sammle noch ein paar „Todsicher“-Antworten für eine Einschätzung."
                rate<.8->"Bei „Todsicher“ liegst du öfter daneben als gedacht. Prüfe dort genauer oder wähle „Ziemlich sicher“."
                else->"Deine „Todsicher“-Antworten sind verlässlich. Das ist echtes, abrufbares Wissen."
            },Milk,13)
        }
    }
    Tile {
        Label("GEDÄCHTNIS",Sea)
        val strong=traces.count { it.recall(now)>=.9 }
        val fading=traces.count { it.recall(now) in .7..<.9 }
        val weak=traces.size-strong-fading
        Line { Copy("Aufgabenfamilien im Gedächtnismodell",modifier=Modifier.weight(1f)); Digit("${traces.size}",17) }
        Line { Copy("Sicher abrufbar (≥ 90 %)",modifier=Modifier.weight(1f)); Digit("$strong",17,Sea) }
        Line { Copy("Verblassend (70 bis 90 %)",modifier=Modifier.weight(1f)); Digit("$fading",17,Honey) }
        Line { Copy("Gefährdet (unter 70 %)",modifier=Modifier.weight(1f)); Digit("$weak",17,Rose) }
        val median=traces.map { it.stability }.sorted().let { if(it.isEmpty())0.0 else it[it.size/2] }
        Line { Copy("Mittlere Stabilität",modifier=Modifier.weight(1f)); Digit("${median.roundToInt()} Tage",17) }
    }
    Fold("Wie lernt Allgorithmus?") {
        Copy("Gedächtnis: Für jede Aufgabenfamilie schätzt ein FSRS-6-Modell Stabilität und Schwierigkeit. Wiederholt wird kurz bevor die Abrufwahrscheinlichkeit unter 90 % sinkt.",Milk,14)
        Copy("Können: Ein hierarchisches Elo-Modell schätzt deine Fähigkeit je Modul und die Schwierigkeit jeder Aufgabe. Neue Aufgaben werden so passend dosiert.",Milk,14)
        Copy("Mischer: Ein kleines, lokal lernendes logistisches Modell kombiniert beide Schätzungen, Antwortform und Zeit zu einer kalibrierten Trefferwahrscheinlichkeit.",Milk,14)
        Copy("Gewissheit: Die Angabe vor dem Prüfen trennt sicheres Wissen von Glückstreffern. Ein sicherer Irrtum wird früher wiederholt als ein unsicherer.",Milk,14)
        Copy("Auswahl: Abgerufen wird, was fällig ist, was dich am meisten weiterbringt und was abwechselt. Mischung über Lernfelder fördert den Transfer.",Milk,14)
        Copy("Alles bleibt auf diesem Gerät. Das alte neuronale Netz läuft nur noch als Vergleich mit.",Milk,14)
    }
}
