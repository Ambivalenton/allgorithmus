@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.ambivalenton.allgorithmus

import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val neutral=RoundedPolygon(4,1f,rounding=CornerRounding(.45f))
/** Each certainty has its own shape: soft circle, hexagon, star. Pressing morphs into it. */
private fun shapeOf(level:Int)=when(level) {
    1->RoundedPolygon.circle(8,1f)
    2->RoundedPolygon(6,1f,rounding=CornerRounding(.28f))
    else->RoundedPolygon.star(5,1f,.52f,rounding=CornerRounding(.14f))
}
@Composable private fun CertaintyButton(level:Int,game:Boolean,enabled:Boolean,modifier:Modifier,click:()->Unit) {
    val c=Certainty.of(level)!!
    val tone=listOf(Sea,Volt,Flare)[level-1]
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val t by animateFloatAsState(if(pressed || calm)1f else .35f,if(calm)snap() else spring(.42f,520f),label="Gewissheit")
    val morph=remember(level) { Morph(neutral,shapeOf(level)) }
    val ink=if(enabled)Ink else Haze
    Button(click,modifier.heightIn(min=66.dp).testTag("certainty-$level"),enabled=enabled,interactionSource=source,
        shape=RoundedCornerShape(22.dp),contentPadding=PaddingValues(horizontal=4.dp,vertical=6.dp),
        colors=ButtonDefaults.buttonColors(containerColor=tone,contentColor=Ink)) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Canvas(Modifier.size(20.dp)) {
                val p=android.graphics.Path()
                morph.toPath(t,p)
                val m=android.graphics.Matrix()
                m.setScale(size.width/2.2f,size.height/2.2f)
                m.postTranslate(size.width/2,size.height/2)
                p.transform(m)
                drawPath(p.asComposePath(),ink)
            }
            Text(c.title,color=ink,fontSize=13.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,fontFamily=Grotesk,maxLines=1)
            val hint=if(game)when(level){1->"×1 · kein Abzug";2->"×2 · Irrtum −2×";else->"×3 · Irrtum −6×"} else "+${c.right} / ${c.wrong}"
            Text(hint,color=ink.copy(.85f),fontSize=10.sp,lineHeight=12.sp,maxLines=1,style=digits)
        }
    }
}

@Composable internal fun ExercisePage(vm:Cabin,s:Save,dossierView:DossierViewState,exit:()->Unit) {
    val r=s.round ?: return
    if(r.done) { Summary(vm,r);return }
    val q=vm.mind.byId[r.current] ?: return
    val v=s.voyage?.takeIf { r.game }
    val fight=v?.fight?.takeIf { !r.moon }
    val playing=fight?.activeCard ?: fight?.last?.card?.takeIf { r.feedback && it.id==q.id }
    var board by remember { mutableStateOf(false) }
    val mark=q.id in s.marks
    val focus=r.index in r.typed
    val id="${r.seed}/${r.index}"
    var type by rememberSaveable(id){ mutableStateOf(focus || r.writing) }
    var value by rememberSaveable(id){mutableStateOf(r.draft)}
    var picks by rememberSaveable(id){ mutableStateOf(r.selected.toIntArray()) }
    val namedOffers=q.options.any { it.length==1 && it[0] in 'A'..'D' }
    val order=remember(id) { choicesFor(q,r.seed,r.options) }
    val removed=if(r.aid)order.filterNot { it in q.right }.take(1) else emptyList()
    var start by remember(id){mutableLongStateOf(-1L)}
    var base by remember(id){mutableLongStateOf(r.spent)}
    fun elapsed()=base+if(start>=0)SystemClock.elapsedRealtime()-start else 0L
    val live by rememberUpdatedState(r)
    var left by remember(id){mutableIntStateOf((r.clock-r.spent/1000).toInt().coerceAtLeast(0))}
    var budget by remember(id){mutableLongStateOf((r.budget-r.elapsed-r.spent).coerceAtLeast(0))}
    val rules=fight?.rules.orEmpty()
    val canAnswer=type && value.isNotBlank() || !type && picks.size==q.right.size
    val certaintyOn=(r.game && !r.moon) || (!r.game && r.exam.isBlank() && s.meta.certainty)
    fun submit(certainty:Int) {
        vm.answer(r,if(type)value else "",if(type)emptySet() else picks.toSet(),type,elapsed(),certainty)
    }
    val firewall=Rule.FIREWALL in rules && !r.feedback
    var revealed by remember(id){ mutableStateOf(!firewall) }
    LaunchedEffect(id,firewall) { if(firewall && !revealed){ delay(3000);revealed=true } }
    if(board && v!=null)Board(vm,v,{board=false},exit,{vm.park(r,elapsed(),value,picks.toList(),type)})
    LifecycleResumeEffect(id,r.feedback,board) {
        if(!r.feedback && !board && !r.rating)start=SystemClock.elapsedRealtime()
        onPauseOrDispose {
            if(start>=0) {
                base=elapsed();start=-1
                vm.pause(live,base)
            }
        }
    }
    LaunchedEffect(id,r.feedback,r.clock,r.budget,start,r.aid,r.rating) {
        if(!r.feedback && !r.rating && (r.clock>0 || r.budget>0) && start>=0) {
            while(true) {
                if(r.clock>0)left=(r.clock-elapsed()/1000).toInt().coerceAtLeast(0)
                if(r.budget>0)budget=(r.budget-r.elapsed-elapsed()).coerceAtLeast(0)
                if(((r.clock>0 && left==0) || (r.budget>0 && budget==0L)) && !vm.busy){
                    vm.answer(r,if(type)value else "",if(type)emptySet() else picks.toSet(),type,elapsed(),0);break
                }
                delay(240)
            }
        }
    }
    val manager=LocalFocusManager.current
    val sound=LocalSound.current
    var fresh by remember(id){mutableStateOf(!r.feedback)}
    val scroll=rememberScrollState()
    val variant=r.seed xor q.id.hashCode() xor r.index
    val answered=r.results.lastOrNull()?.let { it==100 || (q.open && it>=50) }==true && r.feedback
    LaunchedEffect(id,r.feedback,r.rating) {
        if(r.feedback || r.rating || q.dossier!=null)scroll.scrollTo(0)
        if(r.feedback) {
            manager.clearFocus()
            if(fresh) {
                fresh=false
                if(fight==null)sound.cue(if(answered)Cue.entries[variant.mod(3)] else Cue.LEARN)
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
                if(r.game)Knob(17,"Bordcomputer"){manager.clearFocus();board=true}
                else Knob(6,if(r.exam.isNotBlank())"Probe beenden" else "Quiz beenden",click=exit)
                Column(Modifier.weight(1f)) {
                    Label(when {
                        r.moon->"MOND · "+r.place.uppercase()
                        r.game->r.place.uppercase()
                        r.exam.isNotBlank()->"PRÜFUNGSPROBE"
                        r.index>=r.planned->"QUIZ · ZWEITER ANLAUF"
                        else->"QUIZ"
                    })
                    Title(when {
                        fight!=null->"Zug ${(fight.turnsMax-fight.turns+(if(r.feedback)0 else 1)).coerceAtMost(fight.turnsMax)} von ${fight.turnsMax}"
                        r.moon->"Mondaufgabe"
                        r.index>=r.planned->"Fehler ${r.index-r.planned+1} von ${r.extra}"
                        else->"${r.index+1} / ${r.planned}"
                    },20)
                }
                if(v!=null)Funds(v.funds)
                if(r.budget>0)Digit("%d:%02d".format(budget/60000,(budget/1000)%60),18,if(budget<300_000)Rose else Honey)
                Knob(9,if(mark)"Markierung entfernen" else "Frage merken",on=mark){vm.mark(q.id)}
            }
            val last=fight?.last?.takeIf { r.feedback && it.card.id==q.id }
            when {
                last!=null->IgnitionCascade(last,fight.target,s.meta.speed)
                fight!=null->TargetGauge(fight.score,fight.target)
                else->WaveTrack(progress,signal=if(answered)1 else if(r.feedback)-1 else 0)
            }
            if(playing!=null && !r.feedback && v!=null) {
                val printed=remember(playing,v.stars) { v.printed(playing,q,vm.stars[q.field] ?: 0) }
                Line {
                    Pill(playing.format.title,formatTint(playing.format),filled=true)
                    if(playing.seal!=Seal.NONE)Pill(playing.seal.title,tint(playing.seal))
                    Spacer(Modifier.weight(1f))
                    Thrust(printed.first.toDouble(),printed.second.toDouble(),14)
                }
                if(v.ping) {
                    val p=remember(q.id) { vm.mind.forecast(q,System.currentTimeMillis(),playing.format.typed).mix }
                    Copy("Ping · Erfolgsprognose ${(p*100).roundToInt()} %",Sea,13)
                }
            }
            Line {
                Glyph(q.kind.symbol(),Iris,Modifier.size(21.dp))
                Column(Modifier.weight(1f)) {
                    Label(q.topic,Milk)
                    Text(listOf(q.subject.takeUnless { it==q.topic },q.focus,q.levelName).filterNotNull().joinToString(" · "),
                        color=Haze,fontSize=12.sp,lineHeight=16.sp)
                }
                if(r.clock>0 && !r.feedback)Title("$left s",19,if(left<=10)Rose else Honey)
            }
            if(r.feedback && !answered && !q.open)Line(Modifier.fillMaxWidth().background(Rose.copy(.17f),RoundedCornerShape(17.dp)).padding(11.dp)) {
                Glyph(6,Rose)
                Label(when {r.expired->"Zeit abgelaufen";r.answer.isBlank()->"Nicht beantwortet";else->"Antwort falsch"},Rose,Modifier.weight(1f))
            }
            Prompt(parts.first(),q,r,variant)
            q.dossier?.let { dossier->
                key(dossier.id){ DossierPanel(dossier,dossierView) }
            }
            q.exhibit?.let {FigurePreview(it)}
            if(parts.size==2)key(r.feedback) {
                Fold("Anlage",parts.last().substringBefore('\n'),initial=!r.feedback) {
                    val lines=parts.last().lines()
                    Copy(lines.getOrElse(1){""},size=14)
                    lines.drop(2).forEach { line->
                        var highlight by rememberSaveable {mutableStateOf(false)}
                        Copy(line,if(highlight)Honey else Milk,14,Modifier.fillMaxWidth()
                            .background(if(highlight)Honey.copy(.14f) else Loft,RoundedCornerShape(10.dp))
                            .clickable { highlight=!highlight }.padding(9.dp))
                    }
                    Copy("Zeile antippen, um sie hervorzuheben.",size=12)
                }
            }
            if(r.rating) {
                SelfRating(q,r,vm.busy){vm.rate(it)}
            } else if(r.feedback) {
                Solution(q,r,v?.pilot,variant)
                if(r.newDay)Arrival(variant,if(answered)570 else 820){DailyBadge(s,true)}
            } else if(!revealed && !type) {
                Column(Modifier.fillMaxWidth().background(Iris.copy(.1f),RoundedCornerShape(22.dp)).padding(18.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(G.SHIELD,Iris,Modifier.size(30.dp))
                    Title("Firewall",19)
                    Copy("Erst erinnern, dann wiedererkennen: Die Optionen erscheinen gleich.",Milk,14)
                }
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
                            keyboardActions=KeyboardActions(onDone={if(canAnswer && !vm.busy && !certaintyOn)submit(0) else manager.clearFocus()}),
                            keyboardOptions=KeyboardOptions(imeAction=if(q.open)ImeAction.Default else ImeAction.Done,
                                keyboardType=if(q.kind==Kind.NUMBER)KeyboardType.Decimal else KeyboardType.Text))
                        if(q.open)Copy("Danach vergleichst du mit der Musterlösung und bewertest deine Antwort selbst.",size=13)
                        if(r.aid)Copy("Anfang · "+q.right.map { q.options[it] }.ifEmpty { listOf(q.solution) }.joinToString(" / "){it.take(1)+"…"},Honey)
                    } else Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                        for((pos,i) in order.withIndex()) {
                            val chosen=i in picks
                            val calm=LocalCalm.current
                            val pop=remember(i){Animatable(1f)}
                            LaunchedEffect(chosen,calm){
                                if(chosen && !calm) {
                                    pop.snapTo(0f);pop.animateTo(1f,tween(535,easing=LinearEasing))
                                } else pop.snapTo(1f)
                            }
                            val spark=Honey
                            val tint by animateColorAsState(if(chosen)Iris else Panel,label="Auswahl")
                            val shape by animateDpAsState(if(chosen)28.dp else 15.dp,spring(.56f,410f),label="Form")
                            val ink=if(chosen)Ink else Milk
                            Arrival(variant+pos%2,35*pos) {
                                Line(Modifier.testTag("option-$i").graphicsLayer {
                                    val dt=pop.value
                                    val kick=kotlin.math.sin(dt*9.425f)*(1f-dt)
                                    scaleX=1f+kick*.041f;scaleY=1f+kick*.095f;translationY=-kick*3.dp.toPx()
                                }.semantics {selected=chosen}.clip(RoundedCornerShape(shape)).background(tint).drawBehind {
                                    val dt=pop.value
                                    if(dt<1f) {
                                        val origin=androidx.compose.ui.geometry.Offset(30.dp.toPx(),center.y)
                                        drawCircle(spark.copy(.42f*(1-dt)),size.width*dt,origin)
                                        val sweep=dt*size.width*1.35f
                                        drawLine(Color.White.copy(.28f),androidx.compose.ui.geometry.Offset(sweep,0f),
                                            androidx.compose.ui.geometry.Offset(sweep-42.dp.toPx(),size.height),24.dp.toPx())
                                    }
                                }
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
        if(r.rating) {
            // The rating buttons sit inside the panel above.
        } else if(!r.feedback) {
            if(certaintyOn) {
                Line {
                    Label(if(r.game)"WIE SICHER BIST DU?" else "WIE SICHER BIST DU? · LERNPUNKTE",Haze,Modifier.weight(1f))
                    if(!r.aid && (r.options>2 || type) && !(r.game && Rule.COMMISSION in rules))TextButton({picks=intArrayOf();vm.aid(elapsed())},
                        enabled=(!r.game || r.moon || (v?.funds ?: 0)>=3) && !vm.busy,
                        modifier=Modifier.semantics { contentDescription=if(r.game && !r.moon)"Tipp für 3 Funken" else "Tipp" }) {
                        Glyph(21,Honey,Modifier.size(18.dp)); Text(if(r.game && !r.moon)" Tipp · 3 ✦" else " Tipp",color=Honey)
                    }
                }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                    for(level in 1..3) {
                        val blocked=level==1 && Rule.AUDIT in rules
                        CertaintyButton(level,r.game,canAnswer && !vm.busy && !blocked,Modifier.weight(1f)){ sound.cue(Cue.TAP);submit(level) }
                    }
                }
            } else Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Action("Prüfen",canAnswer && !vm.busy,Sea,5){submit(0)}
                }
                if(!r.aid && (r.options>2 || type) && r.exam.isBlank())FilledTonalButton({
                    picks=intArrayOf();vm.aid(elapsed())
                },enabled=!vm.busy,modifier=Modifier.heightIn(min=50.dp).semantics {contentDescription="Tipp"},
                    contentPadding=PaddingValues(horizontal=12.dp)) {
                    Glyph(21,Honey,Modifier.size(19.dp)); Text(" Tipp")
                }
            }
            TextButton({vm.answer(r,"",emptySet(),type,elapsed(),0)},enabled=!vm.busy,
                modifier=Modifier.align(Alignment.CenterHorizontally).heightIn(min=if(compact)36.dp else 42.dp)) {
                Glyph(22,Haze,Modifier.size(17.dp)); Text(if(r.game && !r.moon)"Weiß ich nicht · kein Einsatz" else "Weiß ich nicht",color=Haze)
            }
        } else {
            val end=r.results.size==r.ids.size && !vm.relearns(r)
            Action(when {
                r.moon->"Zum Shop"
                r.game && v?.phase==Phase.RESULT->"Zur Auswertung"
                r.game->"Zurück zum Tisch"
                end || (r.budget>0 && r.elapsed>=r.budget)->"Auswertung"
                vm.relearns(r)->"Weiter · am Ende noch einmal"
                else->"Weiter"
            },!vm.busy,if(answered)Sea else Iris,3){vm.next()}
        }
        }
        if(answered && !q.open && fight==null)Constellation(variant,Modifier.matchParentSize())
    }
}

/** IHK grading key: points in percent to the school grade. */
internal fun grade(percent:Int)=when {
    percent>=92->"1 · sehr gut"; percent>=81->"2 · gut"; percent>=67->"3 · befriedigend"
    percent>=50->"4 · ausreichend"; percent>=30->"5 · mangelhaft"; else->"6 · ungenügend"
}
@Composable fun Summary(vm:Cabin,r:Round) {
    // Scores count the first attempt. Repeats at the end of the round are shown separately.
    val total=r.planned
    val first=r.results.take(total)
    val points=first.sum()
    val percent=if(total==0)0 else points/total
    val repeats=r.results.drop(total)
    val wrong=r.ids.take(total).filterIndexed { i,id->(first.getOrNull(i) ?: 100)<100 &&
        r.ids.drop(total).indexOf(id).let { k->k<0 || (repeats.getOrNull(k) ?: 0)<100 } }.distinct()
    val exam=r.exam.isNotBlank()
    Screen {
        Label(if(exam)"PRÜFUNGSPROBE  /  ${r.exam.uppercase()}" else "QUIZ  /  AUSWERTUNG")
        Title(if(exam)"$percent von 100 Punkten" else "${first.count { it==100 }} von ${first.size} richtig",32)
        WaveTrack(percent/100f)
        if(exam) {
            Tile(tint=if(percent>=50)Sea.copy(.12f) else Rose.copy(.12f)) {
                Line { Copy("Note nach IHK-Schlüssel",modifier=Modifier.weight(1f)); Title(grade(percent),20,if(percent>=50)Sea else Rose) }
                Copy("${r.results.size} von $total Aufgaben bearbeitet. Unbearbeitete zählen mit null Punkten. Bestanden ab 50 Punkten.",size=13)
            }
        } else Copy("$percent % Gesamtpunkte · Offene Antworten zählen mit deiner Selbstbewertung.")
        if(repeats.isNotEmpty())Tile(tint=Iris.copy(.1f)) {
            Label("ZWEITER ANLAUF",Iris)
            Copy("${repeats.count { it==100 }} von ${repeats.size} Fehlern direkt nach der Erklärung gelöst. "+
                "Die Wiederholung festigt, zählt aber nicht als neuer Abruf. Das Gedächtnismodell plant sie später erneut ein.",Milk,13)
        }
        if(wrong.isNotEmpty())Action("Unsichere wiederholen · ${wrong.size}",!vm.busy,Sea){vm.quiz(wrong)}
        Action(if(exam)"Zurück zum Quiz" else "Zum Quiz",!vm.busy){vm.endQuiz()}
        vm.mind.target?.let { Copy("Nächster Lernfokus · ${it.topic}",Honey) }
        r.ids.take(total).forEachIndexed { i,id->
            val q=vm.mind.byId[id] ?: return@forEachIndexed
            val result=r.results.getOrNull(i)
            val second=r.ids.drop(total).indexOf(id).takeIf { it>=0 }?.let { repeats.getOrNull(it) }
            Fold("${i+1}  ·  ${q.topic}",(if(result==null)"nicht bearbeitet" else "$result %")+
                (second?.let { "  →  $it %" } ?: "")+"   /   ${q.kind.title}") {
                Copy(q.prompt,Milk);q.exhibit?.let {FigurePreview(it)};Copy(actual(q),Sea);Copy(q.why)
            }
        }
    }
}
