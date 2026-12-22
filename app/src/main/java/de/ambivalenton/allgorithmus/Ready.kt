@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Rehearsal.short get()=when(this) {
    Rehearsal.AP1->"AP1";Rehearsal.MODEL->"Geschäftsmodell";Rehearsal.SUPPORT->"Unterstützung";Rehearsal.WISO->"WiSo"
}
/** Each written exam keeps one colour. */
internal val Rehearsal.tone get()=Color(when(this) {
    Rehearsal.AP1->0xff4f9dff;Rehearsal.MODEL->0xff3fd6a0;Rehearsal.SUPPORT->0xffffb13d;Rehearsal.WISO->0xffff7fae
})

/** Readiness for the final exam: four glasses with the points to expect, the dates and the project talk. */
@Composable internal fun Readiness(vm:Cabin,report:Report?) {
    val meta=vm.state.meta
    val day=countdown(meta,rememberToday())
    Label(if(day!=null)"Erwartete Punkte am Prüfungstag" else "Erwartete Punkte heute",Haze)
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { Rehearsal.entries.forEachIndexed { i,area->
        Forecast(vm,area,report?.outlook?.firstOrNull { it.area==area },i,Modifier.weight(1f))
    } }
    Tile {
        ExamDate("AP1",meta.ap1){d->vm.meta { it.copy(ap1=d) }}
        ExamDate("AP2",meta.ap2){d->vm.meta { it.copy(ap2=d) }}
    }
    Tile {
        Label("So zählt die Abschlussprüfung",Haze)
        Weights()
    }
    Trainer(vm)
}

/** One glass. A tap lets it grow into a bubble with the weakest topics and the rehearsal. */
@Composable private fun Forecast(vm:Cabin,area:Rehearsal,o:Outlook?,index:Int,modifier:Modifier) {
    val bubbles=LocalBubbles.current
    val anchor=rememberAnchor()
    val key="outlook-${area.name}"
    val colors=remember(area) { mediumColors(area.tone) }
    val sheets=vm.state.meta.sheets.filter { it.area==area.name }.takeLast(5)
    val fx=LocalSound.current
    val known=o?.known==true
    val level=if(known)o!!.points/100f else .06f
    val label:@Composable ()->Unit={
        Text(if(known)"${o!!.points}" else if(o==null)"" else "?",color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Black,fontSize=24.sp)
    }
    // The glass itself rides along with its bubble, so it is the glass that opens and the glass that comes back.
    val glass:@Composable ()->Unit={ Tank(level,area.tone,Modifier.fillMaxSize(),seed=index,filled=true) { label() } }
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Tank(level,area.tone,Modifier.fillMaxWidth().aspectRatio(1f).anchor(anchor,key).testTag(key)
            .semantics(mergeDescendants=true) { role=Role.Button;contentDescription=area.title+": "+if(known)"${o!!.points} Punkte erwartet" else "noch zu wenig Antworten" },
            seed=index,delay=index*110,click={
                fx.cue(Cue.TAP)
                if(o!=null)bubbles?.fromRounded(key,anchor,colors,200.dp,area.title,glass) { shut->
                    if(o.known) {
                        BubbleText("${o.seen} von ${o.total} Themen kennst du schon.")
                        BubbleText("Hier holst du am meisten",13,NebulaInk.copy(.8f),FontWeight.SemiBold)
                        for(t in o.weak.take(3))TopicBar(t.title,t.share) {
                            shut();vm.tune(vm.filter.reset().copy(modules=setOf(t.module)));vm.page=1
                        }
                    } else BubbleText("Noch ${Outlook.EVIDENCE-o.answers} Antworten aus diesem Bereich, dann steht hier deine Prognose.")
                    if(sheets.isNotEmpty())BubbleText("Letzte Proben: "+sheets.joinToString(" · ") { "${it.points}" },14)
                    Action("Probe · ${area.minutes} Min",!vm.busy,area.tone,23,Modifier.testTag("start-${area.name}")) { shut();vm.rehearse(area) }
                }
            }) { label() }
        androidx.compose.foundation.text.BasicText(area.short,style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp,textAlign=TextAlign.Center),
            maxLines=1,softWrap=false,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(5.sp,13.sp,.25.sp))
    }
}
/** A topic with what the learner knows of it as a thin liquid line. */
@Composable private fun TopicBar(title:String,share:Double,click:()->Unit) {
    val fx=LocalSound.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(.22f)).clickable(role=Role.Button,onClickLabel="Üben") { fx.cue(Cue.TAP);click() }
        .padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(title,Modifier.weight(1f),color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,style=TextStyle(shadow=NebulaShadow))
            Text("${(share*100).toInt()} %",color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=13.sp)
            Glyph(3,NebulaInk.copy(.8f),Modifier.size(15.dp))
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(NebulaInk.copy(.16f))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(share.toFloat().coerceIn(.02f,1f)).clip(RoundedCornerShape(3.dp)).background(NebulaInk.copy(.85f)))
        }
    }
}
/** The weights of the ordinance as one line: the project with its talk counts half. */
@Composable private fun Weights() {
    val parts=listOf(Triple("AP1",20,Rehearsal.AP1.tone),Triple("Projekt",50,Color(0xff9a8bff)),Triple("Geschäftsmodell",10,Rehearsal.MODEL.tone),
        Triple("Unterstützung",10,Rehearsal.SUPPORT.tone),Triple("WiSo",10,Rehearsal.WISO.tone))
    Row(Modifier.fillMaxWidth().height(22.dp).clearAndSetSemantics { contentDescription=parts.joinToString { "${it.first} ${it.second} Prozent" } },
        horizontalArrangement=Arrangement.spacedBy(3.dp)) {
        parts.forEachIndexed { i,(_,share,tone)->
            Box(Modifier.weight(share.toFloat()).fillMaxHeight().nebula(remember(tone) { mediumColors(tone) },true,.85f,veil=.12f,amp=.8.dp,corner=9.dp,glow=false,seed=i*13+3),
                contentAlignment=Alignment.Center) {
                androidx.compose.foundation.text.BasicText("$share %",Modifier.padding(horizontal=3.dp),style=numerals.copy(color=NebulaInk,shadow=NebulaShadow,fontWeight=FontWeight.Bold,fontSize=10.sp,lineHeight=12.sp),
                    maxLines=1,softWrap=false,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(5.sp,10.sp,.25.sp))
            }
        }
    }
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        for((name,_,tone) in parts)Row(Modifier.clearAndSetSemantics {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(8.dp).background(tone,androidx.compose.foundation.shape.CircleShape))
            Text(name,color=Milk,fontSize=12.sp,fontFamily=Prose,fontWeight=FontWeight.Medium)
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
/** Preparation for the oral exam on the company project. */
@Composable private fun Trainer(vm:Cabin) {
    val project=vm.state.meta.project
    var title by rememberSaveable { mutableStateOf(project.title) }
    var goal by rememberSaveable { mutableStateOf(project.goal) }
    var methods by rememberSaveable { mutableStateOf(project.methods) }
    var result by rememberSaveable { mutableStateOf(project.result) }
    val changed=Project(title,goal,methods,result)!=project
    Fold("Fachgespräch-Trainer","Fragen zu deinem betrieblichen Projekt") {
        Copy("Trage Stichworte zu deinem Projekt ein.",size=13)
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
            Copy("Antworte laut und begründe deine Entscheidungen.",size=12)
        }
        val talk=remember(vm.mind) { vm.mind.bank.filter { it.module=="D05" }.map { it.topic }.toSet() }
        if(talk.isNotEmpty())OutlinedButton({vm.filter=Filter(topics=talk);vm.page=1},Modifier.fillMaxWidth()){Text("Kommissionsfragen im Quiz üben")}
    }
}
