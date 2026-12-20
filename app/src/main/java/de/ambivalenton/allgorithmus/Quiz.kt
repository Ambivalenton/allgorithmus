@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.interaction.MutableInteractionSource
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
    val fx=LocalSound.current
    val mind=vm.mind
    val log=mind.history
    val meta=vm.state.meta
    val n=log.count { it.points==100 }
    val now=remember(mind) { System.currentTimeMillis() }
    val today=remember(mind){mind.dueCount(now)}
    val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){if(it!=null)vm.inspect(it)}
    var raw by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    // Only the subjects are chosen here. The learning model refines the topics inside them.
    var picked by rememberSaveable { mutableStateOf(listOf<String>()) }
    var amount by rememberSaveable { mutableIntStateOf(20) }
    val subjects=remember(mind){ mind.bank.filter { !it.id.startsWith("local-") }.map { it.subject }.distinct().sorted() }
    val plan=remember(mind,picked,amount){ mind.promptPlan(picked.toSet(),amount,now) }
    val prompt=remember(plan){ promptFor(plan) }
    var tab by rememberSaveable {mutableIntStateOf(vm.profilePage)}
    Column(Modifier.fillMaxSize().padding(top=8.dp)) {
        Line(Modifier.padding(horizontal=18.dp)) {
            Title("Bordcomputer",26,modifier=Modifier.weight(1f))
            Knob(6,"Profil schließen",click=close)
        }
        Row(Modifier.padding(horizontal=18.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Profil","Diagnose","Pakete","Design").forEachIndexed { index,name->
                val active=tab==index
                val source=remember { MutableInteractionSource() }
                Box(Modifier.weight(1f).springy(source).choice(active,Iris,20.dp,index*17+3).clickable(source,null) {tab=index}
                    .semantics { this.selected=active }.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    Text(name,color=NebulaInk,fontFamily=Prose,fontWeight=if(active)FontWeight.Bold else FontWeight.SemiBold,fontSize=14.sp,
                        maxLines=1,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
                }
            }
        }
        AnimatedContent(tab,label="Bordcomputer") { page->
          Screen {
            when(page) {
            0->{
                DailySettings(vm.state)
                Tile {
                    Label("Prüfungstermine",Volt)
                    ExamDate("AP1 · Teil 1",meta.ap1){d->vm.meta { it.copy(ap1=d) }}
                    ExamDate("AP2 · Teil 2",meta.ap2){d->vm.meta { it.copy(ap2=d) }}
                    Copy("Mit Termin gewichtet die Lernplanung den nächsten Prüfungsteil stärker, je näher er rückt.",size=12)
                }
                Tile {
                    Label("Auf diesem Gerät",Sea)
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
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title("Neue Aufgaben von einer KI",22)
                    Copy("Wähle Fächer und Anzahl. Den Feinschliff übernimmt dein Lernprofil: Es lenkt die Aufgaben auf die Themen, die bei dir noch nicht sitzen. Kopiert werden nur Themen, Bedarf und Dateiformat, keine Einzelantworten.",size=14)
                    Label("Fächer",Haze)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        Chip("Alle Fächer",picked.isEmpty(),Honey){ picked=emptyList();copied=false }
                        for(s in subjects)Chip(s,s in picked,Honey){ picked=if(s in picked)picked-s else picked+s;copied=false }
                    }
                    Line {
                        Label("Anzahl",Haze,Modifier.weight(1f))
                        Digit("$amount",20,Honey)
                    }
                    NebulaSlider(amount.toFloat(),{
                            val next=((it/5f).roundToInt()*5).coerceIn(5,PROMPT_MAX)
                            if(next!=amount)fx.notch(.2f+.6f*next/PROMPT_MAX)
                            amount=next;copied=false
                        },5f..PROMPT_MAX.toFloat(),PROMPT_MAX/5-2,Honey,
                        Modifier.fillMaxWidth().testTag("prompt-amount").semantics { contentDescription="Anzahl der Aufgaben" })
                    PromptPreview(plan)
                    Fold("Prompt ansehen") { SelectionContainer { Copy(prompt,size=13) } }
                    Action(if(copied)"Kopiert" else "Prompt kopieren",icon=if(copied)5 else 14) {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText("Allgorithmus",prompt))
                        copied=true
                    }
                }
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title("Antwort der KI übernehmen",22)
                    Copy("Lade die Markdown-Antwort oder füge sie als Text ein, auch mehrere Blöcke auf einmal. Prüfe jede Musterlösung vor dem Übernehmen. Eigene Aufgaben kommen ins Quiz und in die Schnellrunde und lernen dort mit, die Reise nutzt nur den geprüften Katalog.")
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
                    Label("Zündung")
                    Toggle("Schnelle Kaskade",meta.speed>=2,"Spielt die Zündung doppelt so schnell ab"){on->vm.meta { it.copy(speed=if(on)2 else 1) }}
                }
                Tile(pad=14) {
                    Label("Klang und Haptik")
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

/** What the learning model makes of the chosen subjects: the topics with their share and the mix of answer forms. */
@Composable private fun PromptPreview(plan:PromptPlan) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Honey.copy(.07f))
        .padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Label(if(plan.learned)"So verfeinert dein Lernprofil" else "Breite Grundlage",Honey)
        if(!plan.learned)Copy("Noch wenig Daten in diesen Fächern: "+(if(plan.answers==1)"1\u00A0Antwort" else "${plan.answers}\u00A0Antworten")+". Ab etwa $PROMPT_EVIDENCE\u00A0Antworten zielt der Prompt auf deine Schwachstellen.",size=13)
        for(t in plan.topics.take(5))Line {
            Text("${t.count}",Modifier.widthIn(min=30.dp),color=Honey,style=numerals,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold,fontSize=16.sp)
            Column(Modifier.weight(1f)) {
                Text(t.topic,color=Milk,fontFamily=Prose,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,fontSize=14.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(t.subject+" · "+t.reason.title,color=Haze,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
        if(plan.topics.size>5)Copy("und ${plan.topics.size-5} weitere Themen",size=12)
        Text(plan.kinds.entries.joinToString("  ·  ") { (k,c)->"$c "+when(k){Kind.SINGLE->"Auswahl";Kind.MULTI->"Mehrfachwahl";Kind.TERM->"Lücke";Kind.NUMBER->"Rechnen";Kind.TEXT->"Freitext"} },
            color=Haze,fontSize=12.sp,lineHeight=16.sp)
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
        Line { Copy("Längste Serie",modifier=Modifier.weight(1f)); Digit("${meta.bestStreak}",17,Flare) }
        if(meta.endless>0)Line { Copy("Weitestes System",modifier=Modifier.weight(1f)); Digit("${meta.endless}",17,Iris) }
        Label("Rivalen",Rose)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            for(id in 0..COMMISSION_ID) {
                val beaten=id in meta.rivals
                Sun(id,Modifier.size(40.dp).graphicsLayer { alpha=if(beaten)1f else .22f },
                    (rivalOf(id)?.name ?: "")+if(beaten)", besiegt" else ", noch offen")
            }
        }
        Label("Modul-Almanach",Volt)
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
        Label("Crew",Sea)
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
            Label("So könnte die Kommission fragen",Rose)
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
        Label("Vorhersagegüte",Iris)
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
        Label("Kalibrierung des Mischers",Iris)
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
    if(certain.isNotEmpty())Tile {
        Label("Gewissheit",Flare)
        run {
            val calib=MutableList(6){0}
            for(a in certain)calib[(a.certainty-1)*2+(if(a.outcome>=1.0)0 else 1)]++
            Calibration(calib)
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
        Label("Gedächtnis",Sea)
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
        Copy("Sicherheit: Wie flüssig du antwortest, zählt mit. Ein schneller, getippter Treffer verlängert den Abstand bis zur nächsten Wiederholung, ein mühsamer verkürzt ihn. „Weiß ich nicht“ ist ehrlicher als Raten und wird genauso schnell wiederholt wie ein Fehler.",Milk,14)
        Copy("Auswahl: Abgerufen wird, was fällig ist, was dich am meisten weiterbringt und was abwechselt. Mischung über Lernfelder fördert den Transfer.",Milk,14)
        Copy("Alles bleibt auf diesem Gerät. Das alte neuronale Netz läuft nur noch als Vergleich mit.",Milk,14)
    }
}
