@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.tomczyk.lunaut

import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable fun ExercisePage(vm:Cabin,s:Save,exit:()->Unit) {
    val r=s.round ?: return
    if(r.done) { Summary(vm,r);return }
    val q=vm.mind.byId[r.current] ?: return
    val f=s.flight?.takeIf { r.game }
    val mark=q.id in s.marks
    val focus=r.index in r.typed
    val id="${r.seed}/${r.index}"
    var type by rememberSaveable(id){ mutableStateOf(focus) }
    var value by rememberSaveable(id){mutableStateOf("")}
    var picks by rememberSaveable(id){ mutableStateOf(intArrayOf()) }
    val namedOffers=q.options.any { it.length==1 && it[0] in 'A'..'D' }
    val order=remember(id) {
        if(namedOffers)q.options.indices.toList() else q.options.indices.shuffled(Random(r.seed xor q.id.hashCode()))
    }
    val removed=if(r.aid)order.filterNot { it in q.right }.take(1) else emptyList()
    var start by remember(id){mutableLongStateOf(-1L)}
    var base by remember(id){mutableLongStateOf(r.spent)}
    fun elapsed()=base+if(start>=0)SystemClock.elapsedRealtime()-start else 0L
    val live by rememberUpdatedState(r)
    var left by remember(id){mutableIntStateOf((r.clock-r.spent/1000).toInt().coerceAtLeast(0))}
    val canAnswer=type && value.isNotBlank() || !type && picks.size==q.right.size
    fun submit() {
        vm.answer(r,if(type)value else "",if(type)emptySet() else picks.toSet(),type,elapsed())
    }
    LifecycleResumeEffect(id,r.feedback) {
        if(!r.feedback)start=SystemClock.elapsedRealtime()
        onPauseOrDispose {
            if(start>=0) {
                base=elapsed();start=-1
                vm.pause(live,base)
            }
        }
    }
    LaunchedEffect(id,r.feedback,r.clock,start,r.aid) {
        if(!r.feedback && r.clock>0 && start>=0) {
            while(true) {
                left=(r.clock-elapsed()/1000).toInt().coerceAtLeast(0)
                if(left==0 && !vm.busy){vm.answer(r,"",emptySet(),type,elapsed());break}
                delay(240)
            }
        }
    }
    val manager=LocalFocusManager.current
    val sound=LocalSound.current
    var fresh by remember(id){mutableStateOf(!r.feedback)}
    val scroll=rememberScrollState()
    val variant=r.seed xor q.id.hashCode() xor r.index
    val answered=r.results.lastOrNull()==100 && r.feedback
    LaunchedEffect(id,r.feedback) {
        if(r.feedback) {
            manager.clearFocus();scroll.scrollTo(0)
            if(fresh) {
                fresh=false
                sound.cue(if(answered)Cue.entries[variant.mod(3)] else Cue.LEARN)
                if(r.newDay) {delay(970);sound.cue(Cue.DAY)}
            }
        }
    }
    val parts=(if(type)q.recall else q.prompt).split("\n\nAnlage · ",limit=2)
    val progress=(r.index+if(r.feedback)1f else .32f)/r.ids.size
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact=maxHeight<475.dp
        Column(Modifier.fillMaxSize().padding(horizontal=17.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical=3.dp),
            verticalArrangement=Arrangement.spacedBy(11.dp)) {
            Line {
                Tool(6,if(r.game)"Reise aufgeben" else "Quiz beenden",click=exit)
                Column(Modifier.weight(1f)) {
                    Label(if(f==null)"QUIZ" else if(r.place.isNotBlank())r.place else f.rival?.name ?: f.route?.title ?: f.map.worlds.getOrNull(f.site)?.name ?: "SYSTEM ${f.sector}")
                    Title("${r.index+1} / ${r.ids.size}",20)
                }
                if(f!=null) {
                    if(f.boss>=0)Sun(f.boss,f.black,Modifier.size(46.dp))
                    else if(f.site>=0)Planet(f.map.worlds[f.site],Modifier.size(44.dp),f.route)
                    Vitals(f,true)
                }
                Tool(9,if(mark)"Markierung entfernen" else "Frage merken",on=mark){vm.mark(q.id)}
            }
            if(f!=null)LiveScore(f,r,progress) else WaveTrack(progress,signal=if(answered)1 else if(r.feedback)-1 else 0)
            Line {
                Glyph(q.kind.symbol(),Iris,Modifier.size(21.dp))
                Column(Modifier.weight(1f)) {
                    Label(q.topic,Milk)
                    Text(listOf(q.subject.takeUnless { it==q.topic },q.focus,q.levelName).filterNotNull().joinToString(" · "),
                        color=Haze,fontSize=12.sp,lineHeight=16.sp)
                }
                if(r.clock>0 && !r.feedback)Title("$left s",19,if(left<=10)Rose else Honey)
            }
            Prompt(parts.first(),q,r,variant)
            if(parts.size==2)key(r.feedback) {
                Fold("Anlage",parts.last().substringBefore('\n'),initial=!r.feedback) {
                    val lines=parts.last().lines()
                    Copy(lines[1],size=14)
                    lines.drop(2).forEach { line->
                        var highlight by rememberSaveable {mutableStateOf(false)}
                        Copy(line,if(highlight)Honey else Milk,14,Modifier.fillMaxWidth()
                            .background(if(highlight)Honey.copy(.14f) else Loft,RoundedCornerShape(10.dp))
                            .clickable { highlight=!highlight }.padding(9.dp))
                    }
                    Copy("Zeile antippen, um sie hervorzuheben.",size=12)
                }
            }
            if(r.feedback) {
                Solution(q,r,f,variant)
                if(r.newDay)Arrival(variant,if(answered)570 else 820){DailyBadge(s,true)}
            } else {
                if(q.choice && !focus)Line {
                    Label(if(q.right.size==2)"Zwei Antworten" else "Eine Antwort",modifier=Modifier.weight(1f))
                    TextButton({type=!type;picks=intArrayOf();value=""}){Glyph(if(type)1 else 18,Iris,Modifier.size(18.dp)); Text(if(type)" Auswahl" else " Schreiben")}
                }
                AnimatedContent(type,label="Antwortform") { written->
                    if(written)Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        val label=when(q.kind) {
                            Kind.MULTI->"Zwei Begriffe mit Semikolon trennen"
                            Kind.NUMBER->"Ergebnis in ${q.unit}"
                            Kind.TEXT->"Dein Lösungsvorschlag"
                            Kind.TERM->"Fehlender Begriff"
                            else->"Deine Antwort"
                        }
                        OutlinedTextField(value,{if(it.length<=1800)value=it},Modifier.fillMaxWidth().testTag("answer"),
                            label={Text(label)},minLines=if(q.open)4 else 1,maxLines=8,shape=RoundedCornerShape(22.dp),
                            keyboardActions=KeyboardActions(onDone={if(canAnswer && !vm.busy)submit() else manager.clearFocus()}),
                            keyboardOptions=KeyboardOptions(imeAction=if(q.open)ImeAction.Default else ImeAction.Done,
                                keyboardType=if(q.kind==Kind.NUMBER)KeyboardType.Decimal else KeyboardType.Text))
                        if(q.open)Copy("Du bekommst anschließend eine Musterlösung und einen Stichwortvergleich.",size=13)
                        if(r.aid)Copy("Anfang · "+q.right.map { q.options[it] }.ifEmpty { listOf(q.solution) }.joinToString(" / "){it.take(1)+"…"},Honey)
                    } else Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        for((pos,i) in order.withIndex()) {
                            val chosen=i in picks
                            val tint by animateColorAsState(if(chosen)Iris else Panel,label="Auswahl")
                            val shape by animateDpAsState(if(chosen)28.dp else 15.dp,spring(.56f,410f),label="Form")
                            val ink=if(chosen)Ink else Milk
                            Arrival(variant+pos%2,35*pos) {
                                Line(Modifier.testTag("option-$i").semantics {selected=chosen}.clip(RoundedCornerShape(shape)).background(tint)
                                    .clickable(enabled=i !in removed) {
                                        sound.cue(Cue.TAP)
                                        picks=when {
                                            i in picks->picks.filterNot { it==i }.toIntArray()
                                            q.right.size==1->intArrayOf(i)
                                            picks.size<q.right.size->picks+i
                                            else->picks
                                        }
                                    }.heightIn(min=52.dp).padding(horizontal=12.dp,vertical=8.dp)) {
                                    Box(Modifier.size(36.dp).background(ink.copy(.10f),CircleShape),contentAlignment=Alignment.Center) {
                                        AnimatedContent(chosen,transitionSpec={
                                            (scaleIn(spring(.5f,420f),.25f)+fadeIn()) togetherWith (scaleOut()+fadeOut())
                                        },label="Treffer") { selected->
                                            if(selected)Glyph(5,ink)
                                            else if(namedOffers)Box(Modifier.size(16.dp).border(1.dp,Haze,CircleShape))
                                            else Label(('A'+pos).toString(),ink)
                                        }
                                    }
                                    Copy(when {
                                        i in removed->"Ausgeschlossen"
                                        q.options.all { it.length==1 && it[0] in 'A'..'D' } && "Anlage" in q.tags->"Angebot "+q.options[i]
                                        else->q.options[i]
                                    },if(i in removed)Haze else ink,16,Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
        }
        if(!r.feedback) {
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Action("Prüfen",canAnswer && !vm.busy,Sea,5){submit()}
                }
                if(f!=null && !r.aid)FilledTonalButton({
                    picks=intArrayOf();vm.aid(elapsed())
                },enabled=f.money>=5 && !vm.busy,modifier=Modifier.heightIn(min=50.dp).semantics {contentDescription="Tipp für 5 Kristalle"},
                    contentPadding=PaddingValues(horizontal=12.dp)) {
                    Glyph(21,Honey,Modifier.size(19.dp)); Text(" 5 ◆")
                }
            }
            TextButton({vm.answer(r,"",emptySet(),type,elapsed())},enabled=!vm.busy,
                modifier=Modifier.align(Alignment.CenterHorizontally).heightIn(min=if(compact)36.dp else 42.dp)) {
                Glyph(22,Haze,Modifier.size(17.dp)); Text("Weiß ich nicht",color=Haze)
            }
        } else {
            val end=r.results.size==r.ids.size
            Action(when {f?.dead==true->"Reise auswerten";!end->"Weiter";f==null->"Auswertung";f.cleared->"Zur Sprungstation";else->"Zur Sternenkarte"},
                !vm.busy,if(answered)Sea else Iris,if(end && f!=null)23 else 3){vm.next()}
        }
        }
        if(answered && !q.open)Constellation(variant,Modifier.matchParentSize())
    }
}
@Composable fun Summary(vm:Cabin,r:Round) {
    val wrong=r.ids.filterIndexed { i,_->r.results[i]<100 }
    Screen {
        Label("QUIZ  /  AUSWERTUNG")
        Title("${r.correct} von ${r.ids.size} richtig",32)
        WaveTrack(r.results.average().toFloat()/100)
        Copy("${r.results.average().toInt()} % Gesamtpunkte · Offene Fälle werden nach Stichwörtern bewertet.")
        if(wrong.isNotEmpty())Action("Unsichere wiederholen · ${wrong.size}",!vm.busy,Sea){vm.quiz(wrong)}
        Action("Zum Quiz",!vm.busy){vm.endQuiz()}
        vm.mind.target?.let { Copy("Nächster Lernfokus · ${it.topic}",Honey) }
        r.ids.forEachIndexed { i,id->
            val q=vm.mind.byId.getValue(id)
            Fold("${i+1}  ·  ${q.topic}","${r.results[i]} %   /   ${q.kind.title}") {
                Copy(q.prompt,Milk);Copy(actual(q),Sea);Copy(q.why)
            }
        }
    }
}
