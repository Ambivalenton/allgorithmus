@file:OptIn(ExperimentalMaterial3Api::class)
package de.ambivalenton.allgorithmus

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlin.math.*

/** The rehearsal of a written exam: work through the paper, rate the open answers, then see the mark. */
@Composable internal fun ExamPage(vm:Cabin,r:Round,view:DossierViewState,exit:()->Unit) {
    when {
        r.done->ExamResult(vm,r)
        r.handed->ExamRating(vm,r)
        else->ExamTask(vm,r,view,exit)
    }
}

/** One task of the paper. As in the real exam nothing is checked here: every answer can be changed until the end. */
@Composable private fun ExamTask(vm:Cabin,r:Round,view:DossierViewState,exit:()->Unit) {
    val q=vm.mind.byId[r.current] ?: return
    val rows=remember(r.seed) { r.ids.mapNotNull { vm.mind.byId[it] } }
    val points=remember(rows) { pointsOf(rows) }
    val id="${r.seed}/${r.index}"
    val before=r.given.getOrElse(r.index){""}
    var value by rememberSaveable(id){ mutableStateOf(if(q.choice)"" else before) }
    var picks by rememberSaveable(id){ mutableStateOf(before.picked().toIntArray()) }
    val order=remember(id) { choicesFor(q,r.seed,4) }
    var start by remember(id){ mutableLongStateOf(-1L) }
    fun spent()=if(start>=0)SystemClock.elapsedRealtime()-start else 0L
    fun answer()=if(q.choice)tapped(picks.toList()) else value.trim()
    val live by rememberUpdatedState(r)
    var left by remember(id){ mutableLongStateOf((r.budget-r.elapsed).coerceAtLeast(0)) }
    LifecycleResumeEffect(id) {
        start=SystemClock.elapsedRealtime()
        onPauseOrDispose { if(start>=0) { val ms=spent();start=-1;vm.rest(live,answer(),ms) } }
    }
    LaunchedEffect(id,start) {
        while(start>=0) {
            left=(live.budget-live.elapsed-spent()).coerceAtLeast(0)
            if(left==0L && !vm.busy){ vm.handIn(live,answer(),spent());break }
            delay(240)
        }
    }
    val manager=LocalFocusManager.current
    val bubbles=LocalBubbles.current
    val map=rememberAnchor()
    val finish=rememberAnchor()
    val accent=subjectTone(q.subject)
    val filled=r.given.mapIndexed { i,x->if(i==r.index)answer().isNotBlank() else x.isNotBlank() }
    val sea=Sea
    val haze=Haze
    val iris=Iris
    val curtain=LocalCurtain.current
    val calm=LocalCalm.current
    val pilot=remember(r.seed) { Pilot.entries.filter(vm::pilotOpen).let { it[r.seed.mod(it.size)] } }
    fun submit() {
        if(!calm)curtain.content={ Liftoff(pilot) { curtain.content=null } }
        vm.handIn(live,answer(),spent())
    }
    fun go(to:Int) { manager.clearFocus();vm.turn(r,answer(),spent(),to) }
    fun overview(key:String,from:Anchor) {
        manager.clearFocus()
        val done=filled
        bubbles?.fromRounded(key,from,mediumColors(iris),18.dp,"Übersicht",null) { close->
            val open=done.count { !it }
            BubbleText(if(open==0)"Alles beantwortet." else "Noch offen: $open")
            Numbers(done.size,{ i->if(done[i])sea else haze },{ i->"Aufgabe ${i+1}, "+if(done[i])"beantwortet" else "offen" },r.index,NebulaInk) { i->close();go(i) }
            Action("Abgeben",!vm.busy,Sea,5,Modifier.testTag("hand-in")) { close();submit() }
        }
    }
    val variant=r.seed xor q.id.hashCode() xor r.index
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Knob(6,"Probe beenden",click=exit)
            Column(Modifier.weight(1f)) {
                Label("Prüfungsprobe",Haze)
                BasicText("Aufgabe ${r.index+1} von ${r.ids.size}",style=TextStyle(color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp),
                    maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(10.sp,16.sp,.5.sp))
            }
            val late=left<300_000
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Tank(left.toFloat()/r.budget.coerceAtLeast(1),if(late)Rose else Honey,Modifier.size(22.dp),seed=3)
                Text("%d:%02d".format(left/60000,(left/1000)%60),color=if(late)Rose else Honey,style=numerals,fontWeight=FontWeight.Bold,fontSize=16.sp)
            }
        }
        Beads(filled,r.index,Modifier.anchor(map,"exam-map").testTag("exam-map")) { overview("exam-map",map) }
        val scroll=rememberScrollState()
        Column(Modifier.weight(1f).fillMaxWidth().softScroll(scroll),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            val parts=q.prompt.split("\n\nAnlage · ",limit=2)
            QuestionCard(accent) {
                TopicLine(q,accent) { Text(counted(points.getOrElse(r.index){0},"Punkt","Punkte"),color=Honey,style=numerals,fontWeight=FontWeight.Bold,fontSize=13.sp) }
                Prompt(parts.first(),q,r,variant)
                Documents(q,parts.getOrNull(1),view,true)
            }
            if(q.choice)ChoiceList(q,order,picks,emptyList(),variant) { picks=it }
            else WriteField(q,value,accent,{ manager.clearFocus() }) { value=it }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
            KeyButton(G.BACK,"Vorige Aufgabe",Iris,r.index>0 && !vm.busy) { go(r.index-1) }
            Box(Modifier.weight(1f)) {
                if(r.index<r.ids.lastIndex)Action("Weiter",!vm.busy,if(filled[r.index])Sea else Iris) { go(r.index+1) }
                else Action("Abgeben",!vm.busy,Sea,5,Modifier.anchor(finish,"exam-end")) { overview("exam-end",finish) }
            }
        }
    }
}

/** The whole paper as a string of beads: answered ones glow, the open one swells. A tap shows all tasks. */
@Composable private fun Beads(filled:List<Boolean>,at:Int,modifier:Modifier,click:()->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val clock=LocalNebula.current
    val place by animateFloatAsState(at.toFloat(),if(calm)snap() else spring(.62f,300f),label="Perle")
    val done=Sea
    val open=Haze.copy(.4f)
    val here=Iris
    Canvas(modifier.fillMaxWidth().height(30.dp).clip(CircleShape).clickable(role=Role.Button,onClickLabel="Übersicht") { fx.cue(Cue.TAP);click() }
        .semantics { contentDescription="Übersicht, ${filled.count { it }} von ${filled.size} beantwortet" }) {
        val gap=size.width/filled.size
        val r=min(gap*.36f,5.dp.toPx())
        for((i,f) in filled.withIndex()) {
            val near=(1f-abs(i-place)).coerceAtLeast(0f)
            val y=center.y+(if(calm)0f else sin(clock.value*1.6f+i*.45f)*1.6.dp.toPx())
            val c=Offset(gap*(i+.5f),y)
            if(f)drawCircle(done.copy(.22f),r*(1.7f+near),c)
            drawCircle(if(f)done else open,r*(.8f+.75f*near),c)
            if(near>.02f)drawCircle(here.copy(near),r*(1.9f+.15f*sin(clock.value*3f)),c,style=Stroke(1.8.dp.toPx()))
        }
    }
}
/** Numbered drops, one per task. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Numbers(count:Int,tone:@Composable (Int)->Color,desc:(Int)->String,at:Int=-1,ink:Color=Milk,enabled:(Int)->Boolean={ true },click:(Int)->Unit) {
    val calm=LocalCalm.current
    val size=if(count>32)30.dp else 34.dp
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        for(i in 0 until count) {
            val pop=remember { Animatable(if(calm)1f else 0f) }
            LaunchedEffect(Unit) { if(!calm) { delay(120L+i*14L);pop.animateTo(1f,spring(.5f,420f)) } }
            val c=tone(i)
            Box(Modifier.size(size).graphicsLayer { scaleX=pop.value;scaleY=pop.value;alpha=pop.value.coerceIn(0f,1f) }.clip(CircleShape).background(c.copy(.2f))
                .border(if(i==at)2.dp else 1.dp,if(i==at)ink else c.copy(.65f),CircleShape)
                .clickable(enabled=enabled(i),role=Role.Button) { click(i) }.semantics { contentDescription=desc(i) },contentAlignment=Alignment.Center) {
                Text("${i+1}",color=ink,style=numerals,fontWeight=FontWeight.Bold,fontSize=12.sp,maxLines=1)
            }
        }
    }
}

/** After handing in: the learner compares the open answers with the model solutions. */
@Composable private fun ExamRating(vm:Cabin,r:Round) {
    val i=r.unrated
    val q=vm.mind.byId[r.ids.getOrNull(i)] ?: return
    val open=r.ids.indices.filter { vm.mind.byId[r.ids[it]]?.open==true && r.given[it].isNotBlank() }
    val scroll=rememberScrollState()
    LaunchedEffect(i) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Label("Abgegeben · Freitext ${open.indexOf(i)+1} von ${open.size}",Haze)
        WaveTrack((open.indexOf(i)+.4f)/open.size.coerceAtLeast(1))
        Column(Modifier.weight(1f).softScroll(scroll),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            val accent=subjectTone(q.subject)
            QuestionCard(accent) {
                TopicLine(q,accent) {}
                Title(q.prompt.substringBefore("\n\nAnlage · "),16,prose=true)
            }
            key(i) { SelfRating(q,r.copy(answer=r.given[i],pending=evaluate(q,r.given[i]).score),vm.busy) { vm.rate(it) } }
        }
    }
}

/** The mark: a glass of points with the line to pass, every task as a drop, and where the most points were lost. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun ExamResult(vm:Cabin,r:Round) {
    val mind=vm.mind
    val rows=remember(r.ids) { r.ids.mapNotNull { mind.byId[it] } }
    val points=remember(rows) { pointsOf(rows) }
    val total=remember(rows,r.results) { mark(rows,r.results) }
    val passed=total>=PASS
    val area=Rehearsal.entries.firstOrNull { it.title==r.exam }
    val earlier=vm.state.meta.sheets.filter { it.area==area?.name }.dropLast(1).lastOrNull()?.points
    // Points lost per learning module, the largest first.
    val lost=remember(rows,r.results) {
        rows.indices.groupBy { rows[it].module }.mapValues { (_,at)->at.sumOf { points[it]*(100-r.results[it].coerceAtLeast(0))/100.0 }.roundToInt() }
            .filter { it.value>0 }.entries.sortedByDescending { it.value }.take(3).map { (mind.modules[it.key] ?: it.key) to it }
    }
    val wrong=remember(r.ids,r.results) { r.ids.filterIndexed { i,_->r.results[i]<100 }.map { it.task }.distinct() }
    val fx=LocalSound.current
    val calm=LocalCalm.current
    var shown by remember { mutableIntStateOf(-1) }
    val count=remember { Animatable(if(calm)total.toFloat() else 0f) }
    LaunchedEffect(Unit) {
        if(!calm)count.animateTo(total.toFloat(),tween(1500,easing=FastOutSlowInEasing))
        fx.cue(if(passed)Cue.SOLVED else Cue.SETBACK)
    }
    val tone=if(passed)Sea else Rose
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).softScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Label(r.exam)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                    Tank(total/100f,tone,Modifier.size(128.dp),line=PASS/100f,seed=5,click={ fx.cue(Cue.TAP) }) {
                        Text("${count.value.roundToInt()}",color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Black,fontSize=38.sp)
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Title(if(passed)"Bestanden" else "Noch nicht bestanden",24,tone)
                        Copy("Note "+grade(total),Milk,15)
                        Copy(listOfNotNull("${ceil(r.elapsed/60_000.0).toInt()} von ${r.budget/60_000} Minuten",
                            earlier?.let { "zuletzt $it Punkte" }).joinToString(" · "),size=13)
                    }
                }
                Numbers(rows.size,{ i->when { r.given[i].isBlank()->Haze;r.results[i]==100->Sea;r.results[i]>0->Honey;else->Rose } },
                    { i->"Aufgabe ${i+1}: ${r.results[i].coerceAtLeast(0)} Prozent" }) { shown=it }
                if(lost.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Label("Hier fehlen die meisten Punkte",Haze)
                    lost.forEachIndexed { i,(title,entry)-> Arrival(i,500+i*110) {
                        Ghost(title,G.TARGET,subjectTone(moduleSubject[entry.key]),!vm.busy,trail="−${entry.value}") {
                            vm.tune(vm.filter.reset().copy(modules=setOf(entry.key)));vm.endQuiz()
                        }
                    } }
                }
            }
            if(wrong.isNotEmpty())Action("Fehler üben · ${wrong.size}",!vm.busy,Sea) { vm.quiz(wrong) }
            Ghost("Zum Quiz",G.BACK,ready=!vm.busy) { vm.endQuiz() }
        }
        if(passed)Constellation(r.seed,Modifier.matchParentSize())
    }
    if(shown>=0)rows.getOrNull(shown)?.let { q->
        ModalBottomSheet(onDismissRequest={ shown=-1 },containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(Modifier.fillMaxWidth().nestedScroll(SheetGuard).softScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=22.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                val got=(points[shown]*r.results[shown].coerceAtLeast(0)/100.0).roundToInt()
                Title("Aufgabe ${shown+1} · ${q.topic}",20)
                Copy("$got von ${counted(points[shown],"Punkt","Punkten")}",if(r.results[shown]==100)Sea else Honey,14)
                Copy(q.prompt,Milk);q.exhibit?.let { FigurePreview(it) }
                val said=q.said(r.given[shown])
                if(r.results[shown]<100) { Label("Deine Antwort",Rose);Copy(said.ifBlank { "Keine" },size=15) }
                Label("Lösung",Sea);Copy(actual(q),Milk,16);if(q.why.isNotBlank())Copy(q.why)
            }
        }
    }
}
