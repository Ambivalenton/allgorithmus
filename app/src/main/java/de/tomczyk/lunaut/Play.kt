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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import java.math.BigInteger

private fun actual(q:Exercise)=if(q.kind==Kind.NUMBER)q.solution.replace('.',',')+" "+q.unit else q.solution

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
    Screen {
        Line {
            Tool(6,if(r.game)"Reise aufgeben" else "Quiz beenden",click=exit)
            Column(Modifier.weight(1f)) {
                Label(if(f==null)"QUIZ" else f.rival?.name ?: f.route?.title ?: f.map.worlds.getOrNull(f.site)?.name ?: "SYSTEM ${f.sector}")
                Title("${r.index+1} / ${r.ids.size}",20)
            }
            if(f!=null) {
                if(f.boss>=0)Sun(f.boss,f.black,Modifier.size(46.dp))
                else if(f.site>=0)Planet(f.map.worlds[f.site],Modifier.size(44.dp),f.route)
                Column { Label("♥ ${f.hp}",Rose);Label("◆ ${f.money}",Sea) }
            }
            Tool(9,if(mark)"Markierung entfernen" else "Frage merken",on=mark){vm.mark(q.id)}
        }
        val progress by animateFloatAsState((r.index+if(r.feedback)1f else .35f)/r.ids.size,spring(.72f,300f),label="Fortschritt")
        LinearWavyProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth(),color=Sea)
        Line {
            Column(Modifier.weight(1f)) {
                Label("${q.focus}  ·  ${q.levelName}")
                Copy(q.subject+"  /  "+q.topic,size=13)
            }
            if(r.clock>0 && !r.feedback)Title("$left s",20,if(left<=10)Rose else Honey)
        }
        if(f!=null && !r.feedback)Line {
            Label(number(f.score)+" Punkte",Honey,Modifier.weight(1f))
            Label(if(f.boss>=0)"Ziel ${r.correct} / ${f.target}" else "Serie ${f.combo}",Sea)
        }
        val parts=(if(type)q.recall else q.prompt).split("\n\nAnlage · ",limit=2)
        Title(parts.first(),if(parts.first().length>155)19 else 22)
        if(parts.size==2)Fold("Anlage",parts.last().substringBefore('\n'),initial=true) {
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
        AnimatedContent(r.feedback,transitionSpec={
            (fadeIn()+expandVertically(spring(.84f,480f))) togetherWith (shrinkVertically(tween(190))+fadeOut(tween(110)))
        },label="Auswertung") { feedback->
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(feedback && r.feedback) {
                    if(f!=null && r.steps.isNotEmpty())Counter(r,f)
                    val points=r.results.last()
                    val color=when { q.open->Iris;points==100->Sea;else->Rose }
                    Tile(tint=color.copy(.10f)) {
                        Title(when { r.expired->"Zeit abgelaufen";q.open->"Begriffsabgleich · $points %";points==100->"Richtig";else->"Noch nicht ganz" },21,color)
                        if(r.answer.isNotBlank() && (q.open || points<100))Copy("Deine Antwort · ${r.answer}")
                        Label(if(q.open)"MUSTERLÖSUNG" else "LÖSUNG",color)
                        Copy(actual(q),Milk,17)
                        if(q.why.isNotBlank())Copy(q.why)
                        if(q.open) {
                            val missing=evaluate(q,r.answer).missing
                            if(missing.isNotEmpty())Copy("Nicht erkannt · "+missing.joinToString(),Honey)
                            Copy("Verglichen werden Stichwörter. Andere Formulierungen können genauso richtig sein.",size=13)
                        }
                        if(f!=null && f.message.isNotBlank())Copy(f.message,Honey,14)
                        Copy("${r.spent/1000} s  ·  ${q.task}"+if(r.aid)"  ·  mit Hilfe" else "",size=13)
                    }
                    val end=r.results.size==r.ids.size
                    Action(when {f?.dead==true->"Reise auswerten";!end->"Weiter";f==null->"Auswertung";f.cleared->"Zur Sprungstation";else->"Zur Sternenkarte"},!vm.busy){vm.next()}
                } else if(!r.feedback) {
                    if(q.choice && !focus)Line {
                        Label(if(q.right.size==2)"ZWEI ANTWORTEN" else "EINE ANTWORT",modifier=Modifier.weight(1f))
                        TextButton({type=!type;picks=intArrayOf();value=""}){Text(if(type)"Zur Auswahl" else "Selbst schreiben")}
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
                                keyboardOptions=KeyboardOptions(keyboardType=if(q.kind==Kind.NUMBER)KeyboardType.Decimal else KeyboardType.Text))
                            if(q.open)Copy("Du bekommst anschließend eine Musterlösung und einen Stichwortvergleich.",size=13)
                            if(r.aid)Copy("Anfang · "+q.right.map { q.options[it] }.ifEmpty { listOf(q.solution) }.joinToString(" / "){it.take(1)+"…"},Honey)
                        } else Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            for((pos,i) in order.withIndex()) {
                                val chosen=i in picks
                                val tint by animateColorAsState(if(chosen)Iris else Panel,label="Auswahl")
                                val shape by animateDpAsState(if(chosen)28.dp else 15.dp,spring(.56f,410f),label="Form")
                                val ink=if(chosen)Ink else Milk
                                Line(Modifier.testTag("option-$i").clip(RoundedCornerShape(shape)).background(tint)
                                    .clickable(enabled=i !in removed) {
                                        picks=when {
                                            i in picks->picks.filterNot { it==i }.toIntArray()
                                            q.right.size==1->intArrayOf(i)
                                            picks.size<q.right.size->picks+i
                                            else->picks
                                        }
                                    }.heightIn(min=58.dp).padding(horizontal=14.dp,vertical=10.dp)) {
                                    Box(Modifier.size(36.dp).background(ink.copy(.10f),CircleShape),contentAlignment=Alignment.Center) {
                                        if(chosen)Glyph(5,ink)
                                        else if(namedOffers)Box(Modifier.size(16.dp).border(1.dp,Haze,CircleShape))
                                        else Label(('A'+pos).toString(),ink)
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
                    Action("Prüfen",canAnswer && !vm.busy,Sea,5){submit()}
                    Line {
                        TextButton({vm.answer(r,"",emptySet(),type,elapsed())},enabled=!vm.busy,modifier=Modifier.weight(1f)){Text("Weiß ich nicht")}
                        if(f!=null && !r.aid)TextButton({
                            picks=intArrayOf()
                            vm.aid(elapsed())
                        },enabled=f.money>=5 && !vm.busy){Text("Tipp · 5 ◆",color=Haze)}
                    }
                }
            }
        }
    }
}
@Composable private fun Counter(r:Round,f:Flight) {
    val calm=LocalCalm.current
    val total=r.steps.last().second
    val animation=remember { Animatable(if(calm)1f else 0f) }
    val bump=remember { Animatable(1f) }
    var step by remember { mutableIntStateOf(if(calm)r.steps.lastIndex else 0) }
    LaunchedEffect(r.steps) {
        if(!calm)for((i,row) in r.steps.withIndex()) {
            step=i
            bump.snapTo(1.13f)
            kotlinx.coroutines.coroutineScope {
                launch {bump.animateTo(1f,spring(.54f,560f))}
                animation.animateTo(java.math.BigDecimal(row.second).divide(total.toBigDecimal(),8,java.math.RoundingMode.HALF_UP).toFloat(),
                    tween(if(i==0)320 else 175))
            }
        }
    }
    val delta=total*(animation.value*1_000_000).toInt().toBigInteger()/1_000_000.toBigInteger()
    Tile(tint=Honey.copy(.1f)) {
        Label(r.steps[step].first+"   +"+number(delta),Honey)
        Title(number(f.score-total+delta),if(f.score.toString().length>9)24 else 34,Honey,Modifier.graphicsLayer {
            scaleX=bump.value;scaleY=bump.value;transformOrigin=TransformOrigin(0f,.5f)
        })
        if(r.steps.size>1)Copy(r.steps.drop(1).joinToString("   "){it.first},size=13)
    }
}
@Composable fun Summary(vm:Cabin,r:Round) {
    val wrong=r.ids.filterIndexed { i,_->r.results[i]<100 }
    Screen {
        Label("QUIZ  /  AUSWERTUNG")
        Title("${r.correct} von ${r.ids.size} richtig",32)
        LinearWavyProgressIndicator(progress={r.results.average().toFloat()/100},modifier=Modifier.fillMaxWidth(),color=Sea)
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
