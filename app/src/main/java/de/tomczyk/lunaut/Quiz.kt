package de.tomczyk.lunaut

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable private fun <T> Chips(items:List<T>,chosen:Set<T>,name:(T)->String={it.toString()},update:(Set<T>)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for(value in items) {
            val selected=value in chosen
            FilterChip(selected,{update(if(selected)chosen-value else chosen+value)},{Text(name(value))})
        }
    }
}
@Composable fun Quiz(vm:Cabin,lab:()->Unit) {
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
    val startCount=if(f.mode==Mode.CASE && f.file.isEmpty())dossiers.values.minOfOrNull { it.size } ?: 0 else total
    Screen(16) {
        Brand(lab)
        Line {
            Title(f.focus?.label ?: "Quiz",if(f.focus==null)34 else 22,modifier=Modifier.weight(1f))
            TextButton({vm.filter=Filter()}) { Text("Zurücksetzen") }
        }
        Tile {
            Line {
                Column(Modifier.weight(1f)) {
                    Label("AUSWAHL  /  $total AUFGABEN",Sea)
                    AnimatedContent(f.mode,label="Quizart"){mode->Title(mode.label,26)}
                }
                Glyph(1,Sea,Modifier.size(42.dp))
            }
            Copy(when(f.mode) {
                Mode.ADAPT->mind.target?.let { "Im Fokus · ${it.topic}. Dazu kommen fällige Wiederholungen und neue Fälle." }
                    ?: "Eine Mischung aus neuen Aufgaben und Wiederholungen, die sich an deine Antworten anpasst."
                Mode.RANDOM->"Zufällige Reihenfolge innerhalb deiner Filter."
                Mode.MARKS->"Im Quiz oder auf der Reise gespeicherte Aufgaben."
                Mode.ERRORS->"Aufgaben, die beim letzten Versuch noch offen waren."
                Mode.CASE->"Zusammenhängende Aufträge mit Anlage. Ohne Auswahl zieht Lunaut einen passenden Fall."
                Mode.OWN->"Nur aktivierte, lokal importierte Fragenpakete."
            },size=14)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                for(m in Mode.entries)FilterChip(f.mode==m,{vm.filter=f.copy(mode=m,focus=null,file="")},{Text(m.label)})
            }
        }
        if(f.mode==Mode.CASE)Fold("Auftrag wählen",dossiers[f.file]?.firstOrNull()?.prompt?.substringBefore(" · ") ?: "Zufall") {
            TextButton({vm.filter=f.copy(file="")}){Text("Zufälliger Auftrag")}
            dossiers.forEach { (k,rows)->
                TextButton({vm.filter=f.copy(file=k)}){Text(rows.first().prompt.substringBefore(" · ")+"  ·  "+rows.size)}
            }
        }
        Fold("Fächer & Themen",(f.subjects+f.topics).joinToString().ifEmpty{"Alle Fächer"}) {
            Label("Fächer")
            Chips(subjects,f.subjects){vm.filter=f.copy(subjects=it,topics=emptySet())}
            Label("Unterthemen")
            Chips(topics,f.topics){vm.filter=f.copy(topics=it)}
        }
        Fold("Prüfung & Niveau",(f.exams+f.fields.map { "LF $it" }+f.levels.map { "Stufe $it" }).joinToString().ifEmpty { "Alle Lernfelder und Stufen" }){
            Label("Prüfungsbezug")
            Chips(remember(bank){bank.map { it.exam }.distinct().sorted()},f.exams){vm.filter=f.copy(exams=it)}
            Label("Lernfelder")
            Chips((1..12).toList(),f.fields,{"LF $it"}){vm.filter=f.copy(fields=it)}
            Label("Niveau")
            Chips(listOf(1,2,3),f.levels,{listOf("Einstieg","Grundlagen","Anwendung")[it-1]}){vm.filter=f.copy(levels=it)}
        }
        Fold("Format & Umfang","${f.count} Aufgaben · "+if(f.recall)"Freier Abruf" else if(f.kinds.isEmpty())"Gemischt" else f.kinds.joinToString { it.title }) {
            Label("Aufgaben pro Quiz")
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                for(n in listOf(5,10,15,20,30,50))FilterChip(f.count==n,{vm.filter=f.copy(count=n)},{Text(n.toString())})
            }
            Label("Fragetypen")
            Chips(Kind.entries,f.kinds,{it.title}){vm.filter=f.copy(kinds=it)}
            Toggle("Hardcore",f.recall,"Optionen ausblenden und selbst schreiben."){vm.filter=f.copy(recall=it)}
            Toggle("Zeitlimit",f.timer,"Je nach Länge, Format und Niveau."){vm.filter=f.copy(timer=it)}
        }
        if(total==0)Copy("Keine passenden Aufgaben. Ändere die Filter oder öffne das Lernprofil für neue Pakete.",Honey)
        Action("Quiz starten · ${minOf(f.count,startCount)}",total>0 && !vm.busy,Sea){vm.quiz()}
        TextButton(lab){Text("Lernprofil und Fragenpakete")}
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
    Screen {
        Line {
            Title("Lernprofil",30,modifier=Modifier.weight(1f))
            Tool(6,"Profil schließen",click=close)
        }
        Tile {
            Label("AUF DIESEM GERÄT",Sea)
            Title("$n / ${log.size}",34)
            Copy("Volltreffer in den letzten ${log.size} Versuchen · $today fällig")
            LinearProgressIndicator(progress={n.toFloat()/log.size.coerceAtLeast(1)},Modifier.fillMaxWidth(),color=Sea)
            if(mind.gaps.isEmpty())Copy("Für eine Tendenz brauche ich mehrere unabhängige Aufgaben. Bis dahin bekommst du eine breite Mischung.")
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
        Fold("Wie lernt Lunaut?") {
            Copy("Ein kleines neuronales Netz lernt auf dem Gerät aus Treffern, Bearbeitungszeit, Aufgabenmerkmalen und Antwortform. Neue Fälle prüfen, ob der Transfer klappt. Schnelle Wiederholungen und offene Antworten zählen weniger.")
            Copy("Das sind Übungshinweise und keine Prüfungsprognosen. Der nächste Abruf liegt je nach Ergebnis zwischen zehn Minuten und 60 Tagen. Zeitvergleiche beruhen auf geschätzten Richtzeiten.")
            Copy("${mind.bank.size} aktive Aufgaben · eigene Übungsfälle zu den KDM-Lernfeldern. Keine offiziellen IHK-Prüfungsfragen.")
        }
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
                    .setPrimaryClip(ClipData.newPlainText("Lunaut",prompt))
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
        Tile {
            Toggle("Bewegung reduzieren",vm.state.calm,"Himmel und Figuren anhalten, Zähler direkt anzeigen."){vm.opt(calm=it)}
            Copy("Lunaut ${androidx.compose.ui.res.stringResource(R.string.release_name)}  ·  ${mind.bank.size} Aufgaben",size=13)
        }
    }
}
