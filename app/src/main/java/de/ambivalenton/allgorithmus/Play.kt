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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val neutral=RoundedPolygon(4,1f,rounding=CornerRounding(.45f))
/** Each certainty has its own shape: soft circle, hexagon, star. Pressing morphs into it. */
private fun shapeOf(level:Int)=when(level) {
    1->RoundedPolygon.circle(8,1f)
    2->RoundedPolygon(6,1f,rounding=CornerRounding(.28f))
    else->RoundedPolygon.star(5,1f,.52f,rounding=CornerRounding(.14f))
}
@Composable private fun CertaintyButton(level:Int,enabled:Boolean,modifier:Modifier,click:()->Unit) {
    val c=Certainty.of(level)!!
    val tone=listOf(Sea,Volt,Flare)[level-1]
    val colors=remember(tone) { nebulaOf(tone) }
    val calm=LocalCalm.current
    var held by remember { mutableStateOf(false) }
    val t by animateFloatAsState(if(held || calm)1f else .35f,if(calm)snap() else spring(.42f,520f),label="Gewissheit")
    val morph=remember(level) { Morph(neutral,shapeOf(level)) }
    val hint="+${c.right} / ${c.wrong}"
    NebulaKey(enabled,colors,modifier.testTag("certainty-$level"),corner=24.dp,amp=2.dp,glow=false,seed=level*19,minHeight=70.dp,
        pad=PaddingValues(horizontal=4.dp,vertical=7.dp),
        semantics={ contentDescription=c.title+", "+hint;role=Role.Button;if(!enabled)disabled() },
        onClick={ held=true;click() }) { ink->
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Canvas(Modifier.size(18.dp)) {
                val p=android.graphics.Path()
                morph.toPath(t,p)
                val m=android.graphics.Matrix()
                m.setScale(size.width/2.2f,size.height/2.2f)
                m.postTranslate(size.width/2,size.height/2)
                p.transform(m)
                drawPath(p.asComposePath(),ink)
            }
            Text(c.title,color=ink,fontSize=13.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,fontFamily=Prose,maxLines=1,style=TextStyle(shadow=NebulaShadow))
            Text(hint,color=ink.copy(.85f),fontSize=10.sp,lineHeight=12.sp,maxLines=1,style=digits)
        }
    }
}

@Composable internal fun ExercisePage(vm:Cabin,s:Save,dossierView:DossierViewState,exit:()->Unit) {
    val r=s.round ?: return
    if(r.paper) { ExamPage(vm,r,dossierView,exit);return }
    if(r.done) { Summary(vm,r);return }
    if(r.gameDue) { QuizGame(vm,r);return }
    val q=vm.mind.byId[r.current] ?: return
    if(q.kind==Kind.RUSH) { ShowerPage(vm,s,r,q,exit);return }
    val v=s.voyage?.takeIf { r.game }
    val fight=v?.fight
    val playing=fight?.activeCard ?: fight?.last?.card?.takeIf { r.feedback && it.id==q.id.task }
    val peeked=playing?.peek==true && !r.feedback
    var board by remember { mutableStateOf(false) }
    val mark=q.id.task in s.marks
    val focus=r.index in r.typed
    val id="${r.seed}/${r.index}"
    var type by rememberSaveable(id){ mutableStateOf(focus || r.writing) }
    var value by rememberSaveable(id){mutableStateOf(r.draft)}
    var picks by rememberSaveable(id){ mutableStateOf(r.selected.toIntArray()) }
    val order=remember(id) { choicesFor(q,r.seed,r.options) }
    // Pixel lets wrong options vanish; what is left always holds one of them, so a tip has nothing more to take.
    val hidden=remember(id,v?.pilot) { v?.hides(q,order).orEmpty() }
    val removed=if(r.aid && hidden.isEmpty())order.filterNot { it in q.right }.take(1) else emptyList()
    var start by remember(id){mutableLongStateOf(-1L)}
    var base by remember(id){mutableLongStateOf(r.spent)}
    fun elapsed()=base+if(start>=0)SystemClock.elapsedRealtime()-start else 0L
    val live by rememberUpdatedState(r)
    var left by remember(id){mutableIntStateOf((r.clock-r.spent/1000).toInt().coerceAtLeast(0))}
    val rules=fight?.rules.orEmpty()
    val canAnswer=type && value.isNotBlank() || !type && picks.size==q.right.size
    // Stated certainty is an opt-in of the quiz. The game rewards a series instead and never asks.
    val certaintyOn=!r.game && s.meta.certainty
    fun submit(certainty:Int) {
        vm.answer(r,if(type)value else "",if(type)emptySet() else picks.toSet(),type,elapsed(),certainty)
    }
    val firewall=Rule.FIREWALL in rules && !r.feedback && q.kind!=Kind.TRUTH
    var revealed by remember(id){ mutableStateOf(!firewall) }
    LaunchedEffect(id,firewall) { if(firewall && !revealed){ delay(3000);revealed=true } }
    if(board && v!=null)Board(vm,v,{board=false})
    LifecycleResumeEffect(id,r.feedback,board) {
        if(!r.feedback && !board && !r.rating)start=SystemClock.elapsedRealtime()
        onPauseOrDispose {
            if(start>=0) {
                base=elapsed();start=-1
                vm.pause(live,base)
            }
        }
    }
    LaunchedEffect(id,r.feedback,r.clock,start,r.aid,r.rating) {
        if(!r.feedback && !r.rating && r.clock>0 && start>=0) {
            while(true) {
                left=(r.clock-elapsed()/1000).toInt().coerceAtLeast(0)
                if(left==0 && !vm.busy){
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
    // Set when question, answers and explanation do not fit together: then only the answers that matter stay.
    val calm=LocalCalm.current
    var crowded by remember(id) { mutableStateOf(false) }
    val answered=r.results.lastOrNull()?.let { it==100 || (q.open && it>=50) }==true && r.feedback
    LaunchedEffect(id,r.feedback,r.rating) {
        if(r.feedback || r.rating || q.dossier!=null)scroll.scrollTo(0)
        if(r.feedback) {
            // The right answer has to be in sight: first the other options leave, then the page moves up to it.
            repeat(2) { withFrameNanos {} }
            if(scroll.maxValue>0) {
                crowded=true
                repeat(2) { withFrameNanos {} }
                if(scroll.maxValue>0)launch { if(calm)scroll.scrollTo(scroll.maxValue) else scroll.animateScrollTo(scroll.maxValue,tween(420)) }
            }
            manager.clearFocus()
            if(fresh) {
                fresh=false
                if(fight==null && (r.expired || r.answer.isNotBlank()))sound.answer(answered)
                if(r.newDay) {delay(970);sound.cue(Cue.DAY)}
            }
        }
    }
    val parts=(if(type)q.recall else q.prompt).split("\n\nAnlage · ",limit=2)
    val progress=if(r.index>=r.planned)1f else (r.index+if(r.feedback)1f else .32f)/r.planned.coerceAtLeast(1)
    val accent=if(playing!=null)formatTint(playing.format) else subjectTone(q.subject)
    val picked=!type && q.choice && !focus
    val message=when {
        r.expired->"Zeit abgelaufen"
        q.open->"Selbstbewertung · ${r.results.lastOrNull() ?: 0} %"
        answered->listOf("Richtig!","Stimmt genau!","Genau richtig!")[variant.mod(3)]
        r.answer.isBlank()->"Nicht beantwortet"
        else->"Antwort falsch"
    }
    // A crew member rides along on the progress wave, another one in every round.
    val rider=v?.pilot ?: remember(r.seed) { Pilot.entries.filter(vm::pilotOpen).let { it[r.seed.mod(it.size)] } }
    val run=r.results.asReversed().takeWhile { it==100 }.size
    var ignitions by remember(id) { mutableIntStateOf(0) }
    val listed=picked && !r.expired && r.answer.isNotBlank()
    Box(Modifier.fillMaxSize()) {
        EnergyWave(ignitions)
        Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        // The top stays put: menu, where you are, the badges and the bookmark.
        Line {
            if(r.game)Knob(17,"Bordcomputer"){manager.clearFocus();board=true}
            else Knob(6,"Quiz beenden",click=exit)
            Column(Modifier.weight(1f)) {
                Label(when {
                    r.game->r.place
                    r.index>=r.planned->r.label.ifBlank { "Quiz" }+" · Zweiter Versuch"
                    else->r.label.ifBlank { "Quiz" }
                },Haze)
                // Shrinks instead of cutting off when the badges on the right need room.
                BasicText(when {
                    fight!=null->"Versuch ${(fight.turnsMax-fight.turns+(if(r.feedback && fight.last?.saved!=true)0 else 1)).coerceAtMost(fight.turnsMax)} von ${fight.turnsMax}"
                    r.index>=r.planned->"Fehler ${r.index-r.planned+1} von ${r.extra}"
                    else->"Frage ${r.index+1} von ${r.planned}"
                },style=TextStyle(color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp),
                    maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(7.sp,16.sp,.5.sp))
            }
            if(v!=null && v.streak>0)StreakBadge(v.streak)
            if(v!=null)Funds(v.funds,v)
            if(!r.game && run>1)RunBadge(run)
            if(r.clock>0 && !r.feedback)ClockRing(left,r.clock)
            Knob(9,if(mark)"Markierung entfernen" else "Frage merken",on=mark){vm.mark(q.id.task)}
        }
        val last=fight?.last?.takeIf { r.feedback && it.card.id==q.id.task }
        when {
            last!=null->IgnitionCascade(last,fight.target,s.meta.speed,pilot=v?.pilot)
            fight!=null->TargetGauge(fight.score,fight.target)
            else->WaveTrack(progress,signal=if(answered)1 else if(r.feedback)-1 else 0,slots=r.planned,
                marks=r.results.take(r.planned),height=28.dp,rider=rider)
        }
        // The middle holds the question and the answers. It is laid out to fit; only a very long case scrolls.
        Column(Modifier.weight(1f).fillMaxWidth().softScroll(scroll),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            QuestionCard(accent) {
                TopicLine(q,accent,playing?.format?.title?.take(1)) {
                    if(playing!=null && !r.feedback && v!=null) {
                        val printed=remember(playing,v.stars) { v.printed(playing,q,vm.stars[q.field] ?: 0) }
                        Thrust(printed.first.toDouble(),printed.second.toDouble(),13)
                    } else if(q.field>0)Text("LF ${q.field}",color=accent,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=12.sp)
                }
                if(playing!=null && !r.feedback && v!=null && (playing.seal!=Seal.NONE || v.ping)) {
                    val p=if(v.ping)remember(q.id) { vm.mind.forecast(q,System.currentTimeMillis(),playing.format.typed).mix } else null
                    Text(listOfNotNull(playing.seal.takeIf { it!=Seal.NONE }?.title,p?.let { "Erfolgsprognose ${(it*100).roundToInt()} %" }).joinToString(" · "),
                        color=if(playing.seal!=Seal.NONE)tint(playing.seal) else Sea,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                }
                Prompt(parts.first(),q,r,variant)
                Documents(q,parts.getOrNull(1),dossierView,!r.feedback)
                // The reference book: the explanation lies open before the answer.
                if(peeked)Row(Modifier.testTag("peek"),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(Tool.LOOKUP.glyph,Sea,Modifier.size(18.dp))
                    Copy(q.why.substringBefore('\n'),Milk,14)
                }
            }
            if(r.rating) {
                SelfRating(q,r,vm.busy){vm.rate(it)}
            } else if(r.feedback) {
                // After the check the answers shrink: the right one and your choice stay readable, the rest step back.
                if(listed) Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    for((pos,i) in order.withIndex()) {
                        val right=i in q.right
                        val chose=i in picks
                        if(crowded && !right && !chose)continue
                        val reason=if(chose && !right)q.optionFeedback.getOrNull(i).orEmpty() else ""
                        OptionTile(pos,optionText(q,i,removed),letterOf(q,i,pos),
                            when { right->Pick.RIGHT;chose->Pick.WRONG;else->Pick.MUTED },variant,reason,"option-$i",true,null)
                    }
                } else Solution(q,r,v?.pilot,variant)
            } else if(!revealed && !type) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(GlassFill).border(1.dp,Hairline,RoundedCornerShape(20.dp)).padding(18.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(G.SHIELD,Iris,Modifier.size(30.dp))
                    Title("Firewall",19)
                    Copy("Erst erinnern, dann wiedererkennen: Die Optionen erscheinen gleich.",Milk,14)
                }
            } else {
                AnimatedContent(type,label="Antwortform") { written->
                    if(written)Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        WriteField(q,value,accent,{ if(canAnswer && !vm.busy && !certaintyOn)submit(0) else manager.clearFocus() }) { value=it }
                        if(q.open)Copy("Danach vergleichst du mit der Musterlösung und bewertest deine Antwort selbst.",size=13)
                        if(r.aid)Copy("Anfang · "+q.right.map { q.options[it] }.ifEmpty { listOf(q.solution) }.joinToString(" / "){it.take(1)+"…"},Honey)
                    } else ChoiceList(q,order,picks,removed,variant,hidden) { picks=it }
                }
                // Writing instead of choosing: a quiet text link, so the keys below keep their room.
                if(q.choice && !focus && q.kind!=Kind.TRUTH)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                    TextButton({ sound.cue(Cue.TAP);type=!type;picks=intArrayOf();value="" },Modifier.heightIn(min=40.dp)) {
                        Glyph(if(type)1 else 18,Iris,Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if(type)"Auswahl zeigen" else if(r.game && v?.pilot==Pilot.NOVA)"Selbst schreiben · zählt doppelt" else "Selbst schreiben",color=Iris,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                    }
                }
            }
        }
        if(r.rating) {
            // The rating buttons sit inside the panel above.
        } else if(!r.feedback) {
            // One row: pass honestly, answer, or buy a tip. The game's tip costs three sparks.
            val paid=r.game
            val tipShown=!r.aid && !peeked && q.kind!=Kind.TRUTH && (r.options>2 && hidden.isEmpty() || type) && !(r.game && Rule.COMMISSION in rules)
            if(certaintyOn) {
                Label("Wie sicher bist du?",Haze)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for(level in 1..3)CertaintyButton(level,canAnswer && !vm.busy,Modifier.weight(1f)){ sound.cue(Cue.TAP);submit(level) }
                }
            }
            // Three keys share the row. On a narrow phone the word matters more than its sign.
            val narrow=androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenWidthDp/it.fontScale<340 }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                // In the game every turn counts for the highscore, so there is no "Weiß ich nicht". The quiz keeps it.
                if(!r.game)SkipKey(!vm.busy){vm.answer(r,"",emptySet(),type,elapsed(),0)}
                if(certaintyOn)Spacer(Modifier.weight(1f))
                else Box(Modifier.weight(1f)) {
                    if(paid)Ignite(canAnswer && !vm.busy){ ignitions++;submit(0) }
                    else Action("Prüfen",canAnswer && !vm.busy,Sea,if(narrow)-1 else 5){submit(0)}
                }
                if(tipShown)KeyButton(21,if(paid)"Tipp für 3 Funken" else "Tipp",Honey,!vm.busy && (!paid || (v?.funds ?: 0)>=3),
                    badge=if(paid)"3" else null){picks=intArrayOf();vm.aid(elapsed())}
            }
        } else {
            val end=r.results.size==r.ids.size && !vm.relearns(r)
            val tone=if(q.open)Iris else if(answered)Sea else Rose
            val skipped=last?.skipped ?: (!r.expired && r.answer.isBlank())
            val correct=last?.correct ?: answered
            val count=if(last!=null){if(correct)v.stats.right else v.stats.miss} else r.results.size
            val reaction=answerMood(correct,skipped,count)
            FeedbackDock(message,tone,answered,q.open,r,q,v?.pilot?.takeIf { r.game },reaction,if(r.newDay)s else null) {
                Action(when {
                    r.game && v?.phase==Phase.RESULT->"Zur Auswertung"
                    r.game->"Zurück zum Tisch"
                    end->"Auswertung"
                    vm.relearns(r)->"Weiter · am Ende noch einmal"
                    else->"Weiter"
                },!vm.busy,tone,3){sound.cue(Cue.PAGE_NEXT,haptic=false);vm.next()}
            }
        }
        }
        if(answered && !q.open && fight==null)Cheer(variant,run,rider,Modifier.matchParentSize())
    }
}

/** What a task is about: a glowing mark, topic, subject and level, and a [corner] for its value or learning field. */
@Composable internal fun TopicLine(q:Exercise,accent:Color,letter:String?=null,corner:@Composable RowScope.()->Unit) {
    Line {
        Box(Modifier.size(30.dp).drawBehind { orb(accent,true) },contentAlignment=Alignment.Center) {
            if(letter!=null)Text(letter,color=Deep,fontFamily=Display,fontWeight=FontWeight.Black,fontSize=14.sp)
            else Glyph(q.kind.symbol(),Deep,Modifier.size(16.dp))
        }
        Column(Modifier.weight(1f)) {
            FitWords(q.topic,Milk,14f,9f,2,weight=FontWeight.Bold)
            WholeParts(listOfNotNull(q.subject.takeUnless { it==q.topic },q.levelName),12f)
        }
        corner()
    }
}
/** Case files, figures and the attachment of a task. [open] unfolds the attachment. */
@Composable internal fun Documents(q:Exercise,attachment:String?,view:DossierViewState,open:Boolean) {
    q.dossier?.let { dossier->key(dossier.id){ DossierPanel(dossier,view) } }
    q.exhibit?.let {FigurePreview(it)}
    if(attachment!=null)key(open) {
        val lines=attachment.lines()
        Fold("Anlage",lines.first(),initial=open) {
            val head=lines.getOrElse(1){""}.split(" · ").map { it.trim().replaceFirstChar(Char::uppercase) }
            val rows=lines.drop(2).map { line->line.split(" · ").map { it.trim() } }
            // Offers side by side: one column for each criterion, so the numbers can be compared at a glance.
            val table=rows.isNotEmpty() && rows.all { it.size==head.size+1 }
            if(table)OfferRow(listOf("")+head,true)
            else Copy(lines.getOrElse(1){""},size=14)
            rows.forEachIndexed { i,row->
                var highlight by rememberSaveable {mutableStateOf(false)}
                val frame=Modifier.fillMaxWidth()
                    .background(if(highlight)Honey.copy(.14f) else Loft.copy(.6f),RoundedCornerShape(10.dp))
                    .clickable { highlight=!highlight }
                if(table)OfferRow(row,false,frame.padding(vertical=9.dp),if(highlight)Honey else Milk)
                else Copy(lines[i+2],if(highlight)Honey else Milk,14,frame.padding(9.dp))
            }
            Copy("Zeile antippen, um sie hervorzuheben.",size=12)
        }
    }
}
/** One line of the table of offers. The first column holds the letter of the offer. */
@Composable private fun OfferRow(cells:List<String>,head:Boolean,modifier:Modifier=Modifier,color:Color=Haze)=
    Row(modifier.fillMaxWidth().semantics(mergeDescendants=true) {},verticalAlignment=if(head)Alignment.Bottom else Alignment.CenterVertically) {
        cells.forEachIndexed { i,cell->
            Box(Modifier.weight(if(i==0).45f else 1f).padding(horizontal=3.dp),contentAlignment=Alignment.Center) {
                if(cell.isNotEmpty())FitWords(cell,color,if(head)9.5f else 14f,if(head)8f else 10f,if(head)5 else 1,
                    weight=if(head || i==0)FontWeight.SemiBold else FontWeight.Medium,align=TextAlign.Center)
            }
        }
    }
/** The text field for a written answer, with the keyboard that fits the task. */
@Composable internal fun WriteField(q:Exercise,value:String,accent:Color,done:()->Unit,change:(String)->Unit) {
    val label=when(q.kind) {
        Kind.MULTI->"Zwei Begriffe mit Semikolon trennen"
        Kind.NUMBER->if(q.unit.isBlank())"Ergebnis" else "Ergebnis in ${q.unit}"
        Kind.TEXT->"Dein Lösungsvorschlag"
        Kind.TERM->"Fehlender Begriff"
        else->"Deine Antwort"
    }
    OutlinedTextField(value,{if(it.length<=1800)change(it)},Modifier.fillMaxWidth().testTag("answer"),
        label={Text(label)},minLines=if(q.open)4 else 1,maxLines=8,shape=RoundedCornerShape(16.dp),
        textStyle=androidx.compose.ui.text.TextStyle(fontSize=18.sp,lineHeight=24.sp,color=Milk),
        colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=accent,unfocusedBorderColor=Haze.copy(.4f),
            focusedContainerColor=Panel.copy(.72f),unfocusedContainerColor=Panel.copy(.55f),focusedLabelColor=accent,cursorColor=accent),
        keyboardActions=KeyboardActions(onDone={done()}),
        keyboardOptions=KeyboardOptions(imeAction=if(q.open)ImeAction.Default else ImeAction.Done,
            keyboardType=if(q.kind==Kind.NUMBER)KeyboardType.Decimal else KeyboardType.Text))
}
/** The options of a task in their dealt [order]. [removed] ones were ruled out by a tip, [hidden] ones vanish after a moment. */
@Composable internal fun ChoiceList(q:Exercise,order:List<Int>,picks:IntArray,removed:List<Int>,variant:Int,hidden:List<Int> = emptyList(),change:(IntArray)->Unit) {
    val sound=LocalSound.current
    val calm=LocalCalm.current
    // First all of them stand there, then Pixel makes the wrong ones melt into the background.
    var there by rememberSaveable(q.id.task) { mutableStateOf(!calm) }
    LaunchedEffect(q.id.task) { if(there && hidden.isNotEmpty()) { delay(850);there=false } }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        if(q.right.size==2)Label("Zwei Antworten",Haze)
        for((pos,i) in order.withIndex()) {
            val chosen=i in picks
            AnimatedVisibility(there || i !in hidden,exit=fadeOut(tween(420))+scaleOut(tween(420),.9f)+shrinkVertically(tween(520,120))) { Arrival(variant+pos%2,35*pos) {
                OptionTile(pos,optionText(q,i,removed),letterOf(q,i,pos),
                    if(i in removed)Pick.MUTED else if(chosen)Pick.CHOSEN else Pick.IDLE,variant,"","option-$i",false,
                    if(i in removed || i in hidden)null else {{
                        sound.cue(if(chosen)Cue.UNCHOOSE else Cue.CHOOSE)
                        change(when {
                            i in picks->picks.filterNot { it==i }.toIntArray()
                            q.right.size==1->intArrayOf(i)
                            // With all places taken the oldest choice makes room.
                            else->(picks.toList()+i).takeLast(q.right.size).toIntArray()
                        })
                    }})
            } }
        }
    }
}
/** Named offers carry their letter in the text already, statements use W and F. */
private fun letterOf(q:Exercise,i:Int,pos:Int)=when {
    q.options.any { it.length==1 && it[0] in 'A'..'D' }->null
    q.kind==Kind.TRUTH->q.options[i].take(1)
    else->('A'+pos).toString()
}
private fun optionText(q:Exercise,i:Int,removed:List<Int>)=when {
    i in removed->"Ausgeschlossen"
    q.options.all { it.length==1 && it[0] in 'A'..'D' } && "Anlage" in q.tags->"Angebot "+q.options[i]
    else->q.options[i]
}

/**
 * The question sits in a calm frame: a dark, even panel with a fine edge in its subject colour. The frame holds the
 * text together against the moving sky without competing with it.
 */
@Composable internal fun QuestionCard(accent:Color,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Panel.copy(.82f)).border(1.dp,accent.copy(.28f),shape)
        .padding(horizontal=14.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}

/** A glowing orb that carries a letter or mark: the same round light everywhere a choice is named. */
internal fun DrawScope.orb(tone:Color,lit:Boolean) {
    val r=size.minDimension/2
    val c=Offset(size.width/2,size.height/2)
    if(lit) {
        drawCircle(tone.copy(.28f),r*1.35f,c)
        drawCircle(Brush.radialGradient(listOf(lerp(tone,Color.White,.5f),tone,lerp(tone,Deep,.35f)),c+Offset(-r*.3f,-r*.35f),r*1.5f),r,c)
    } else {
        drawCircle(Brush.radialGradient(listOf(tone.copy(.5f),tone.copy(.2f)),c+Offset(-r*.3f,-r*.35f),r*1.4f),r,c)
        drawCircle(tone.copy(.55f),r-.6.dp.toPx(),c,style=Stroke(1.2.dp.toPx()))
    }
}

internal enum class Pick { IDLE, CHOSEN, RIGHT, WRONG, MUTED }
private val letterTints @Composable get()=listOf(Iris,Sea,Honey,Flare,Volt,Lime)

/**
 * One answer as a tile with a coloured letter. Choosing pops it; after the check the right answer turns green,
 * a wrong choice turns red, shakes once and explains itself.
 */
@Composable internal fun OptionTile(pos:Int,text:String,letter:String?,state:Pick,variant:Int,reason:String,tag:String,compact:Boolean=false,click:(()->Unit)?) {
    val calm=LocalCalm.current
    val mark=letterTints[pos%6]
    val tone=when(state) { Pick.RIGHT->Sea;Pick.WRONG->Rose;Pick.CHOSEN->mark;else->mark }
    val active=state==Pick.CHOSEN || state==Pick.RIGHT || state==Pick.WRONG
    val pop=remember(tag){Animatable(1f)}
    val shake=remember(tag){Animatable(0f)}
    LaunchedEffect(state,calm) {
        if(calm)return@LaunchedEffect
        when(state) {
            Pick.CHOSEN,Pick.RIGHT->{ pop.snapTo(0f);pop.animateTo(1f,tween(520,easing=LinearEasing)) }
            Pick.WRONG->{ shake.snapTo(1f);shake.animateTo(0f,tween(520,easing=LinearEasing)) }
            else->{}
        }
    }
    val sea=Sea
    val rose=Rose
    val colors=remember(state,mark,sea,rose) { nebulaOf(when(state) { Pick.RIGHT->sea;Pick.WRONG->rose;else->mark }) }
    val glow=colors[0]
    val energy by animateFloatAsState(when(state) { Pick.CHOSEN->.85f;Pick.RIGHT->.8f;Pick.WRONG->.7f;Pick.MUTED->.14f;else->.3f },
        if(calm)snap() else spring(.7f,220f),label="Nebeldichte")
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val slosh=rememberSlosh(pressed && click!=null,calm)
    val liquid=rememberLiquid()
    Column(Modifier.fillMaxWidth().testTag(tag).springy(source,click!=null).jelly(liquid).graphicsLayer {
        val dt=pop.value
        val kick=kotlin.math.sin(dt*9.425f)*(1f-dt)
        scaleX=1f+kick*.035f;scaleY=1f+kick*.07f
        translationX=kotlin.math.sin(shake.value*28f)*shake.value*9.dp.toPx()
        alpha=if(state==Pick.MUTED).55f else 1f
    }.semantics { selected=state==Pick.CHOSEN }
        .then(if(click!=null)Modifier.clickable(source,null,onClick=click) else Modifier)
        .liquidTouch(liquid,click!=null)
        .nebula(colors,true,energy,veil=.16f,amp=1.7.dp,corner=22.dp,glow=active,seed=pos*7+3,liquid=liquid) { slosh.value }
        .heightIn(min=if(compact && state==Pick.MUTED)38.dp else if(compact)46.dp else 54.dp)
        .padding(horizontal=12.dp,vertical=if(compact)5.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(if(compact && state==Pick.MUTED)24.dp else 30.dp).drawBehind { orb(glow,active) },contentAlignment=Alignment.Center) {
                AnimatedContent(state,transitionSpec={
                    (scaleIn(spring(.5f,420f),.25f)+fadeIn()) togetherWith (scaleOut()+fadeOut())
                },label="Treffer") { st->
                    when(st) {
                        Pick.CHOSEN,Pick.RIGHT->Glyph(5,Deep)
                        Pick.WRONG->Glyph(6,Deep)
                        else->if(letter==null)Box(Modifier.size(14.dp).border(1.5.dp,lerp(glow,Color.White,.5f),CircleShape))
                            else Text(letter,color=lerp(glow,Color.White,.6f),fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=14.sp)
                    }
                }
            }
            val muted=compact && state==Pick.MUTED
            Text(text,Modifier.weight(1f),color=NebulaInk.copy(if(muted).8f else 1f),fontSize=if(muted)14.sp else if(compact)16.sp else 17.sp,
                lineHeight=if(muted)18.sp else 21.sp,fontWeight=FontWeight.Medium,style=TextStyle(shadow=NebulaShadow),
                maxLines=if(muted)1 else Int.MAX_VALUE,overflow=TextOverflow.Ellipsis)
            val verdict=lerp(glow,Color.White,.45f)
            if(state==Pick.RIGHT && click==null)Text("Richtig",color=verdict,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
            if(state==Pick.WRONG)Text("Deine Wahl",color=verdict,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
        }
        if(reason.isNotBlank())Text(reason,Modifier.padding(start=42.dp),color=NebulaInk.copy(.88f),fontSize=14.sp,lineHeight=19.sp,
            style=TextStyle(shadow=NebulaShadow))
    }
}

/** Seconds left on the clock as a shrinking ring; the last ten seconds beat. */
@Composable private fun ClockRing(left:Int,total:Int) {
    val urgent=left<=10
    val tone=if(urgent)Rose else Honey
    val track=Haze.copy(.2f)
    val shown by animateFloatAsState((left.toFloat()/total.coerceAtLeast(1)).coerceIn(0f,1f),tween(260),label="Uhr")
    val beat=remember { Animatable(1f) }
    val calm=LocalCalm.current
    val fx=LocalSound.current
    LaunchedEffect(left) {
        // The last five seconds tick, a little stronger each time.
        if(left in 1..5)fx.notch(.3f+.14f*(5-left))
        if(left in 1..3)fx.cue(Cue.CLOCK,haptic=false,rate=1f+.07f*(3-left))
        if(urgent && !calm){ beat.snapTo(1.18f);beat.animateTo(1f,spring(.4f,500f)) }
    }
    Box(Modifier.size(46.dp).graphicsLayer { scaleX=beat.value;scaleY=beat.value }.drawBehind {
        val stroke=3.5.dp.toPx()
        val inset=stroke/2
        drawArc(track,0f,360f,false,Offset(inset,inset),Size(size.width-stroke,size.height-stroke),style=Stroke(stroke))
        drawArc(tone,-90f,360f*shown,false,Offset(inset,inset),Size(size.width-stroke,size.height-stroke),style=Stroke(stroke,cap=StrokeCap.Round))
    }.semantics { contentDescription="$left Sekunden" },contentAlignment=Alignment.Center) {
        Text("$left",color=tone,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp)
    }
}

/**
 * The engine key of the game. Ready, it burns: a hot face over a flickering flame. Pressed, it recoils into its
 * edge and springs back while an energy wave rises towards the target.
 */
@Composable internal fun Ignite(ready:Boolean,click:()->Unit) {
    val calm=LocalCalm.current
    val recoil=remember { Animatable(0f) }
    val scope=rememberCoroutineScope()
    val sound=LocalSound.current
    val clock=LocalNebula.current
    val hot=Fire[1]
    NebulaKey(ready,Fire,Modifier.fillMaxWidth()
        .graphicsLayer {
            val k=recoil.value
            translationY=k*7.dp.toPx()
            scaleX=1f+.04f*k;scaleY=1f-.06f*k
        }
        .drawBehind {
            if(!ready)return@drawBehind
            // The flame licks out below the key and flickers; it never reaches the text above.
            val f=clock.value
            val lick=.85f+.1f*kotlin.math.sin(f*9.1f)+.05f*kotlin.math.sin(f*23.7f)
            val w=size.width*.8f
            val h=size.height*.9f*lick
            drawOval(Brush.radialGradient(listOf(hot.copy(.5f),Fire[2].copy(.16f),Color.Transparent),Offset(size.width/2,size.height*.9f),w*.55f),
                Offset((size.width-w)/2,size.height*.55f),Size(w,h))
        },
        veil=.1f,amp=3.dp,seed=11,
        semantics={ text=androidx.compose.ui.text.AnnotatedString("Zünden");role=Role.Button;if(!ready)disabled() },
        onClick={
            sound.cue(Cue.IGNITE)
            if(!calm)scope.launch { recoil.snapTo(1f);recoil.animateTo(0f,spring(.32f,420f)) }
            click()
        }) { ink->
        Text("Zünden",Modifier.weight(1f),color=ink,fontFamily=Prose,fontWeight=FontWeight.ExtraBold,fontSize=18.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
        Glyph(15,ink)
    }
}

/** Behind the page: after each ignition a band of energy (blue) and focus (red) rises from the engine to the target. */
@Composable private fun EnergyWave(count:Int) {
    if(LocalCalm.current)return
    val rise=remember { Animatable(1f) }
    LaunchedEffect(count) { if(count>0){ rise.snapTo(0f);rise.animateTo(1f,tween(620,easing=FastOutSlowInEasing)) } }
    val volt=Volt
    val flare=Flare
    Spacer(Modifier.fillMaxSize().drawBehind {
        val t=rise.value
        if(t>=1f)return@drawBehind
        val y=size.height*(.92f-.84f*t)
        val band=size.height*.16f
        val a=(1f-t)*.55f
        drawRect(Brush.verticalGradient(listOf(Color.Transparent,volt.copy(a),flare.copy(a*.8f),Color.Transparent),y-band/2,y+band/2),
            Offset(0f,y-band/2),Size(size.width,band))
    })
}

/** "Weiß ich nicht": a quiet key that sits lower than the main button. Only in the quiz. */
@Composable private fun SkipKey(ready:Boolean,click:()->Unit) {
    val sound=LocalSound.current
    NebulaKey(ready,Cool,Modifier.widthIn(min=96.dp,max=128.dp).testTag("skip"),energy=.6f,veil=.1f,corner=24.dp,amp=2.dp,glow=false,seed=23,
        pad=PaddingValues(horizontal=10.dp,vertical=6.dp),
        semantics={ contentDescription="Weiß ich nicht";role=Role.Button;if(!ready)disabled() },
        onClick={ sound.cue(Cue.SKIP_CARD);click() }) { ink->
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            BasicText("Weiß ich nicht",style=TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp,
                lineHeight=15.sp,textAlign=TextAlign.Center,shadow=NebulaShadow),maxLines=2,autoSize=TextAutoSize.StepBased(9.sp,13.sp,.5.sp))
        }
    }
}
/** The quiet colours of "Weiß ich nicht": dusk blue, lilac and a little teal. */
private val Cool=listOf(Color(0xff5d7bd8),Color(0xff8a6ee0),Color(0xff3fb3c4),Color(0xff9aa6c8))

/**
 * After the check: verdict, explanation and the way on stay together at the bottom, always in view. Nobody has to
 * scroll to learn why an answer was right or wrong.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun FeedbackDock(message:String,tone:Color,ok:Boolean,open:Boolean,r:Round,q:Exercise,pilot:Pilot?,mood:Mood,day:Save?,action:@Composable ()->Unit) {
    val calm=LocalCalm.current
    val rise=remember(r.seed,r.index) { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(rise) { if(!calm)rise.animateTo(1f,spring(.8f,330f)) }
    val shape=RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxWidth().graphicsLayer { translationY=(1f-rise.value)*40.dp.toPx();alpha=rise.value.coerceIn(0f,1f) }
        .clip(shape).background(Panel.copy(.9f)).border(1.dp,tone.copy(.4f),shape).padding(14.dp)
        .semantics(mergeDescendants=false) { liveRegion=LiveRegionMode.Polite },verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            if(pilot!=null) {
                Mascot(pilot,Modifier.size(38.dp).testTag("feedback-pilot"),mood=mood)
            } else Box(Modifier.size(28.dp).background(tone,CircleShape),contentAlignment=Alignment.Center) {
                Glyph(if(open)18 else if(ok)5 else 6,Ink,Modifier.size(16.dp))
            }
            // The verdict comes first and stays whole. What does not fit beside it moves to a line of its own.
            val facts=listOfNotNull(
                "${r.spent/1000} s",
                Certainty.of(r.certainty)?.takeIf { !open }?.points(ok)?.let { "Gewissheit "+if(it>0)"+$it" else "$it" },
                if(r.aid)"mit Tipp" else null,
                day?.let { "+1 Lerntag" }).joinToString(" · ")
            FlowRow(Modifier.weight(1f),horizontalArrangement=Arrangement.SpaceBetween,verticalArrangement=Arrangement.spacedBy(1.dp)) {
                OneLine(message,18f,tone,Modifier.align(Alignment.CenterVertically).padding(end=10.dp),FontWeight.Bold,12f,TextStyle(fontFamily=Display))
                OneLine(facts,12f,Haze,Modifier.align(Alignment.CenterVertically),FontWeight.Normal,9f)
            }
        }
        if(q.why.isNotBlank() && !open) {
            Text(q.why,color=Milk,fontSize=15.sp,lineHeight=21.sp)
        }
        if(!ok && !open && q.pitfall.isNotBlank())Text("Typischer Denkfehler: "+q.pitfall,color=Honey,fontSize=13.sp,lineHeight=18.sp)
        action()
    }
}
/** IHK grading key: points in percent to the school grade. */
internal fun grade(percent:Int)=when {
    percent>=92->"1 · sehr gut"; percent>=81->"2 · gut"; percent>=67->"3 · befriedigend"
    percent>=50->"4 · ausreichend"; percent>=30->"5 · mangelhaft"; else->"6 · ungenügend"
}
