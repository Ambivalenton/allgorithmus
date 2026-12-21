@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import java.util.Locale
import kotlin.math.roundToInt

/** Profile, exam, packages and design. */
@Composable fun Lab(vm:Cabin,close:()->Unit) {
    val context=LocalContext.current
    val fx=LocalSound.current
    val mind=vm.mind
    val log=mind.history
    val meta=vm.state.meta
    val now=remember(mind) { System.currentTimeMillis() }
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
            listOf("Profil","Prüfung","Pakete","Design").forEachIndexed { index,name->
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
                Memory(vm,close)
                Logbook(vm)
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
            1->Readiness(vm,close)
            2->{
                Title("Fragenpakete",24)
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title("Neue Aufgaben von einer KI",22)
                    Copy("Wähle Fächer und Anzahl. Kopiere den Text und gib ihn einer KI.",size=14)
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
                    Copy("Füge die Antwort der KI ein und prüfe die Lösungen. Die Fragen erscheinen danach im Quiz.")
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
                    Label("Punkte-Animation")
                    Toggle("Schnelle Kaskade",meta.speed>=2,"Spielt die Zündung doppelt so schnell ab"){on->vm.meta { it.copy(speed=if(on)2 else 1) }}
                }
                Tile(pad=14) {
                    Label("Klang und Haptik")
                    AudioOptions()
                }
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
        Text(plan.kinds.entries.joinToString("  ·  ") { (k,c)->"$c "+when(k){Kind.SINGLE->"Auswahl";Kind.MULTI->"Mehrfachwahl";Kind.TERM->"Lücke";Kind.NUMBER->"Rechnen";Kind.TEXT->"Freitext";else->k.title} },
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
        Line { Copy("Weitestes System",modifier=Modifier.weight(1f)); Digit("${maxOf(meta.bestSystem,meta.endless)}",17) }
        Line { Copy("Beste Karte",modifier=Modifier.weight(1f)); Digit(number(meta.bestIgnition),17,Honey) }
        if(meta.bestNote.isNotBlank())Copy(meta.bestNote,size=12)
        Line { Copy("Längste Serie",modifier=Modifier.weight(1f)); Digit("${meta.bestStreak}",17,Flare) }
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
                val color=if(seen)tint(d) else Haze.copy(.35f)
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(.12f)).clickable { shown=d }
                    .semantics { contentDescription=if(seen)d.label else "Unbekanntes Modul" },contentAlignment=Alignment.Center) {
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
        AlertDialog(onDismissRequest={shown=null},icon={Emblem(d.family,tint(d),Modifier.size(40.dp))},
            title={Title(if(seen)d.label else "Noch nicht entdeckt",21)},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(seen){Copy(d.effect,Milk);Copy(d.term)} else Copy("Noch nicht entdeckt.")
                d.unlock?.let { Copy((if(d.key in locked)"Freischalten: " else "Freigeschaltet: ")+it.text,Honey,13) }
            }},
            confirmButton={TextButton({shown=null}){Text("Schließen")}})
    }
}

/** What sits, what fades and what is still new, then the topics that need practice. */
@Composable private fun Memory(vm:Cabin,close:()->Unit) {
    val mind=vm.mind
    val now=remember(mind) { System.currentTimeMillis() }
    val all=remember(mind) { mind.mastery(now).values.fold(Mastery()) { a,b->a+b } }
    val due=remember(mind) { mind.dueCount(now) }
    val fresh=all.families-all.sure-all.fading
    Tile {
        Title(if(all.sure+all.fading==0)"Dein Gedächtnis" else counted(all.sure,"Thema sitzt","Themen sitzen"),22)
        val parts=listOf(Triple("sicher",all.sure,Sea),Triple("verblasst",all.fading,Honey),Triple("neu",fresh,Haze))
        Row(Modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { contentDescription=parts.joinToString { "${it.second} ${it.first}" } },
            horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            parts.filter { it.second>0 }.forEachIndexed { i,(_,n,tone)->
                Box(Modifier.weight(n.toFloat().coerceAtLeast(all.families*.04f)).fillMaxHeight()
                    .nebula(remember(tone) { mediumColors(tone) },true,if(tone==Haze).25f else .85f,veil=.12f,amp=.8.dp,corner=9.dp,glow=false,seed=i*7+5))
            }
        }
        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            for((name,n,tone) in parts)Row(Modifier.clearAndSetSemantics {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(8.dp).background(tone,CircleShape))
                Text("$n $name",color=Milk,fontSize=13.sp,fontFamily=Prose,fontWeight=FontWeight.Medium)
            }
        }
        if(due>0)Copy(counted(due,"Wiederholung","Wiederholungen")+" fällig",Honey,14)
        for(gap in mind.gaps.take(3))Line {
            Column(Modifier.weight(1f)) { Title(gap.label,16);Copy(gap.summary,size=12) }
            NebulaChip("Üben",Flare) {
                val q=mind.bank.firstOrNull(gap::fits)
                vm.filter=when(gap.group) {
                    "kind"->Filter(kinds=setOfNotNull(q?.kind))
                    "subject"->Filter(subjects=setOf(gap.label))
                    "topic"->Filter(topics=setOf(gap.label))
                    else->Filter(focus=gap)
                }
                vm.page=1;close()
            }
        }
    }
    val certain=mind.history.filter { it.certainty in 1..3 }
    if(certain.isNotEmpty())Tile {
        Label("Gewissheit",Flare)
        val calib=MutableList(6){0}
        for(a in certain)calib[(a.certainty-1)*2+(if(a.outcome>=1.0)0 else 1)]++
        Calibration(calib)
        val sure=certain.filter { it.certainty==3 }
        if(sure.size>=5)Copy(if(sure.count { it.outcome>=1.0 }<sure.size*.8)"Bei „Todsicher“ liegst du öfter daneben, als du denkst." else "Auf dein „Todsicher“ ist Verlass.",Milk,13)
    }
}
