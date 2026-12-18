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
@Composable private fun CertaintyButton(level:Int,enabled:Boolean,modifier:Modifier,click:()->Unit) {
    val c=Certainty.of(level)!!
    val tone=listOf(Sea,Volt,Flare)[level-1]
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val t by animateFloatAsState(if(pressed || calm)1f else .35f,if(calm)snap() else spring(.42f,520f),label="Gewissheit")
    val press by animateFloatAsState(if(pressed && enabled)1f else 0f,if(calm)snap() else spring(.5f,1100f),label="Gewissheitstaste")
    val morph=remember(level) { Morph(neutral,shapeOf(level)) }
    val ink=if(enabled)Ink else Haze
    val hint="+${c.right} / ${c.wrong}"
    Box(modifier.heightIn(min=70.dp).testTag("certainty-$level")
        .clickable(source,null,enabled=enabled,onClick=click)
        .clearAndSetSemantics { contentDescription=c.title+", "+hint;role=Role.Button;if(!enabled)disabled() }
        .keycap(if(enabled)tone else Haze.copy(.2f),if(enabled)lerp(tone,Color.Black,.45f) else Haze.copy(.12f),enabled,false,{press})
        .padding(bottom=5.dp).graphicsLayer { translationY=press*5.dp.toPx() }.padding(horizontal=4.dp,vertical=7.dp),
        contentAlignment=Alignment.Center) {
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
            Text(c.title,color=ink,fontSize=13.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,fontFamily=Grotesk,maxLines=1)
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
    // Stated certainty is an opt-in of the quiz. The game rewards a series instead and never asks.
    val certaintyOn=!r.game && r.exam.isBlank() && s.meta.certainty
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
    val progress=if(r.index>=r.planned)1f else (r.index+if(r.feedback)1f else .32f)/r.planned.coerceAtLeast(1)
    val accent=if(playing!=null)formatTint(playing.format) else subjectTone(q.subject)
    val picked=!type && q.choice && !focus
    val message=when {
        r.expired->"Zeit abgelaufen"
        q.open->"Selbstbewertung · ${r.results.lastOrNull() ?: 0} %"
        answered->listOf("Richtig!","Volltreffer!","Genau richtig!")[variant.mod(3)]
        r.answer.isBlank()->"Nicht beantwortet"
        else->"Antwort falsch"
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical=3.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Line {
                if(r.game)Knob(17,"Bordcomputer"){manager.clearFocus();board=true}
                else Knob(6,if(r.exam.isNotBlank())"Probe beenden" else "Quiz beenden",click=exit)
                Column(Modifier.weight(1f)) {
                    Label(when {
                        r.moon->"MOND · "+r.place.uppercase()
                        r.game->r.place.uppercase()
                        r.exam.isNotBlank()->"PRÜFUNGSPROBE"
                        r.index>=r.planned->r.label.ifBlank { "QUIZ" }+" · ZWEITER ANLAUF"
                        else->r.label.ifBlank { "QUIZ" }
                    },if(r.game)Haze else Iris)
                    // Shrinks instead of cutting off when the badges on the right need room.
                    BasicText(when {
                        fight!=null->"Zug ${(fight.turnsMax-fight.turns+(if(r.feedback)0 else 1)).coerceAtMost(fight.turnsMax)} von ${fight.turnsMax}"
                        r.moon->"Mondaufgabe"
                        r.index>=r.planned->"Fehler ${r.index-r.planned+1} von ${r.extra}"
                        else->"Frage ${r.index+1} von ${r.planned}"
                    },style=TextStyle(color=Milk,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=16.sp,lineHeight=20.sp),
                        maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(10.sp,16.sp,.5.sp))
                }
                if(v!=null && !r.moon && v.streak>0)StreakBadge(v.streak)
                if(v!=null)Funds(v.funds)
                if(r.budget>0)Text("%d:%02d".format(budget/60000,(budget/1000)%60),color=if(budget<300_000)Rose else Honey,style=numerals,
                    fontWeight=FontWeight.Bold,fontSize=16.sp)
                if(r.clock>0 && !r.feedback)ClockRing(left,r.clock)
                Knob(9,if(mark)"Markierung entfernen" else "Frage merken",on=mark){vm.mark(q.id)}
            }
            val last=fight?.last?.takeIf { r.feedback && it.card.id==q.id }
            when {
                last!=null->IgnitionCascade(last,fight.target,s.meta.speed)
                fight!=null->TargetGauge(fight.score,fight.target)
                else->WaveTrack(progress,signal=if(answered)1 else if(r.feedback)-1 else 0,slots=if(r.exam.isBlank())r.planned else 0,
                    marks=r.results.take(r.planned),height=30.dp)
            }
            QuestionCard(accent) {
                Line {
                    Box(Modifier.size(38.dp).background(Brush.verticalGradient(listOf(lerp(accent,Color.White,.2f),accent)),RoundedCornerShape(12.dp)),
                        contentAlignment=Alignment.Center) {
                        if(playing!=null)Text(playing.format.title.take(1),color=Ink,fontFamily=Display,fontWeight=FontWeight.Black,fontSize=17.sp)
                        else Glyph(q.kind.symbol(),Ink,Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(q.topic,color=Milk,fontFamily=Grotesk,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=18.sp)
                        Text(listOf(q.subject.takeUnless { it==q.topic },q.focus,q.levelName).filterNotNull().joinToString(" · "),
                            color=Haze,fontSize=12.sp,lineHeight=16.sp)
                    }
                    Text("LF ${q.field}",Modifier.background(accent.copy(.16f),RoundedCornerShape(8.dp)).padding(horizontal=7.dp,vertical=3.dp),
                        accent,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=10.sp)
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
                                .background(if(highlight)Honey.copy(.14f) else Loft.copy(.6f),RoundedCornerShape(10.dp))
                                .clickable { highlight=!highlight }.padding(9.dp))
                        }
                        Copy("Zeile antippen, um sie hervorzuheben.",size=12)
                    }
                }
            }
            if(r.rating) {
                SelfRating(q,r,vm.busy){vm.rate(it)}
            } else if(r.feedback) {
                if(picked && !r.expired && r.answer.isNotBlank()) Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    for((pos,i) in order.withIndex()) {
                        val right=i in q.right
                        val chose=i in picks
                        val reason=if(chose && !right)q.optionFeedback.getOrNull(i).orEmpty() else ""
                        OptionTile(pos,optionText(q,i,removed),if(namedOffers)null else ('A'+pos).toString(),
                            when { right->Pick.RIGHT;chose->Pick.WRONG;else->Pick.MUTED },variant,reason,"option-$i",null)
                    }
                }
                Solution(q,r,v?.pilot,variant,listed=picked && !r.expired && r.answer.isNotBlank())
                if(r.newDay)Arrival(variant,if(answered)570 else 820){DailyBadge(s,true)}
            } else if(!revealed && !type) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(GlassFill).background(Iris.copy(.1f)).padding(18.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Glyph(G.SHIELD,Iris,Modifier.size(30.dp))
                    Title("Firewall",19)
                    Copy("Erst erinnern, dann wiedererkennen: Die Optionen erscheinen gleich.",Milk,14)
                }
            } else {
                if(q.choice && !focus)Line {
                    Label(if(q.right.size==2)"ZWEI ANTWORTEN" else "EINE ANTWORT",Haze,Modifier.weight(1f))
                    Text(if(type)"Auswahl zeigen" else "Selbst schreiben",Modifier.clip(RoundedCornerShape(12.dp)).background(Iris.copy(.12f))
                        .clickable { type=!type;picks=intArrayOf();value="" }.padding(horizontal=10.dp,vertical=6.dp),Iris,
                        fontWeight=FontWeight.SemiBold,fontSize=13.sp)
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
                            label={Text(label)},minLines=if(q.open)4 else 1,maxLines=8,shape=RoundedCornerShape(20.dp),
                            textStyle=androidx.compose.ui.text.TextStyle(fontSize=18.sp,lineHeight=24.sp,color=Milk),
                            colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=accent,unfocusedBorderColor=Haze.copy(.4f),
                                focusedContainerColor=Panel.copy(.72f),unfocusedContainerColor=Panel.copy(.55f),focusedLabelColor=accent,cursorColor=accent),
                            keyboardActions=KeyboardActions(onDone={if(canAnswer && !vm.busy && !certaintyOn)submit(0) else manager.clearFocus()}),
                            keyboardOptions=KeyboardOptions(imeAction=if(q.open)ImeAction.Default else ImeAction.Done,
                                keyboardType=if(q.kind==Kind.NUMBER)KeyboardType.Decimal else KeyboardType.Text))
                        if(q.open)Copy("Danach vergleichst du mit der Musterlösung und bewertest deine Antwort selbst.",size=13)
                        if(r.aid)Copy("Anfang · "+q.right.map { q.options[it] }.ifEmpty { listOf(q.solution) }.joinToString(" / "){it.take(1)+"…"},Honey)
                    } else Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        for((pos,i) in order.withIndex()) {
                            val chosen=i in picks
                            Arrival(variant+pos%2,35*pos) {
                                OptionTile(pos,optionText(q,i,removed),if(namedOffers)null else ('A'+pos).toString(),
                                    if(i in removed)Pick.MUTED else if(chosen)Pick.CHOSEN else Pick.IDLE,variant,"","option-$i",
                                    if(i in removed)null else {{
                                        sound.cue(Cue.TAP)
                                        picks=when {
                                            i in picks->picks.filterNot { it==i }.toIntArray()
                                            q.right.size==1->intArrayOf(i)
                                            picks.size<q.right.size->picks+i
                                            else->picks
                                        }
                                    }})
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
            // One row: pass honestly, answer, or buy a tip. The game's tip costs three sparks.
            val paid=r.game && !r.moon
            val tipShown=!r.aid && (r.options>2 || type) && r.exam.isBlank() && !(r.game && Rule.COMMISSION in rules)
            if(certaintyOn) {
                Label("WIE SICHER BIST DU? · LERNPUNKTE",Haze)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for(level in 1..3)CertaintyButton(level,canAnswer && !vm.busy,Modifier.weight(1f)){ sound.cue(Cue.TAP);submit(level) }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                SkipKey(paid,!vm.busy){vm.answer(r,"",emptySet(),type,elapsed(),0)}
                if(certaintyOn)Spacer(Modifier.weight(1f))
                else Box(Modifier.weight(1f)) {
                    Action(if(paid)"Zünden" else "Prüfen",canAnswer && !vm.busy,Sea,if(paid)15 else 5){submit(0)}
                }
                if(tipShown)KeyButton(21,if(paid)"Tipp für 3 Funken" else "Tipp",Honey,!vm.busy && (!paid || (v?.funds ?: 0)>=3),
                    badge=if(paid)"3" else null){picks=intArrayOf();vm.aid(elapsed())}
            }
        } else {
            val end=r.results.size==r.ids.size && !vm.relearns(r)
            val tone=if(q.open)Iris else if(answered)Sea else Rose
            FeedbackDock(message,tone,answered,q.open,r,v?.pilot) {
                Action(when {
                    r.moon->"Zum Shop"
                    r.game && v?.phase==Phase.RESULT->"Zur Auswertung"
                    r.game->"Zurück zum Tisch"
                    end || (r.budget>0 && r.elapsed>=r.budget)->"Auswertung"
                    vm.relearns(r)->"Weiter · am Ende noch einmal"
                    else->"Weiter"
                },!vm.busy,tone,3){vm.next()}
            }
        }
        }
        if(answered && !q.open && fight==null)Constellation(variant,Modifier.matchParentSize())
    }
}

private fun optionText(q:Exercise,i:Int,removed:List<Int>)=when {
    i in removed->"Ausgeschlossen"
    q.options.all { it.length==1 && it[0] in 'A'..'D' } && "Anlage" in q.tags->"Angebot "+q.options[i]
    else->q.options[i]
}

/** The question as the hero card: a coloured edge for format or learning field, the text large and calm. */
@Composable private fun QuestionCard(accent:Color,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(26.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(GlassFill)
        .background(Brush.verticalGradient(listOf(accent.copy(.16f),Color.Transparent),0f,420f))
        .border(1.dp,Brush.verticalGradient(listOf(accent.copy(.7f),accent.copy(.1f))),shape)
        .padding(18.dp),verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
}

internal enum class Pick { IDLE, CHOSEN, RIGHT, WRONG, MUTED }
private val letterTints @Composable get()=listOf(Iris,Sea,Honey,Flare,Volt,Lime)

/**
 * One answer as a tile with a coloured letter. Choosing pops it; after the check the right answer turns green,
 * a wrong choice turns red, shakes once and explains itself.
 */
@Composable internal fun OptionTile(pos:Int,text:String,letter:String?,state:Pick,variant:Int,reason:String,tag:String,click:(()->Unit)?) {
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
    val fill by animateColorAsState(if(active)tone.copy(.2f) else Color.Transparent,label="Kachel")
    val shape=RoundedCornerShape(18.dp)
    val ink=Milk
    Column(Modifier.fillMaxWidth().testTag(tag).graphicsLayer {
        val dt=pop.value
        val kick=kotlin.math.sin(dt*9.425f)*(1f-dt)
        scaleX=1f+kick*.035f;scaleY=1f+kick*.07f
        translationX=kotlin.math.sin(shake.value*28f)*shake.value*9.dp.toPx()
        alpha=if(state==Pick.MUTED).5f else 1f
    }.semantics { selected=state==Pick.CHOSEN }
        .clip(shape).background(GlassFill).background(fill)
        .border(if(active)2.dp else 1.dp,if(active)SolidColor(tone) else Hairline,shape)
        .drawBehind {
            val dt=pop.value
            if(dt<1f) {
                drawCircle(tone.copy(.36f*(1-dt)),size.width*dt,Offset(30.dp.toPx(),size.height/2))
                val sweep=dt*size.width*1.35f
                drawLine(Color.White.copy(.22f),Offset(sweep,0f),Offset(sweep-42.dp.toPx(),size.height),24.dp.toPx())
            }
        }
        .then(if(click!=null)Modifier.clickable(onClick=click) else Modifier)
        .heightIn(min=54.dp).padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(36.dp).background(if(active)SolidColor(tone) else Brush.verticalGradient(listOf(mark.copy(.28f),mark.copy(.14f))),
                RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
                AnimatedContent(state,transitionSpec={
                    (scaleIn(spring(.5f,420f),.25f)+fadeIn()) togetherWith (scaleOut()+fadeOut())
                },label="Treffer") { st->
                    when(st) {
                        Pick.CHOSEN,Pick.RIGHT->Glyph(5,Ink)
                        Pick.WRONG->Glyph(6,Ink)
                        else->if(letter==null)Box(Modifier.size(14.dp).border(1.5.dp,mark,CircleShape))
                            else Text(letter,color=mark,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=15.sp)
                    }
                }
            }
            Text(text,Modifier.weight(1f),color=ink,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.Medium)
            if(state==Pick.RIGHT && click==null)Label("RICHTIG",Sea)
            if(state==Pick.WRONG)Label("DEINE WAHL",Rose)
        }
        if(reason.isNotBlank())Text(reason,Modifier.padding(start=48.dp),color=Milk.copy(.85f),fontSize=14.sp,lineHeight=19.sp)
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

/** "Weiß ich nicht": a quiet key that sits lower than the main button. In the game it keeps the series. */
@Composable private fun SkipKey(game:Boolean,ready:Boolean,click:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val pushed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val press by animateFloatAsState(if(pushed && ready)1f else 0f,if(calm)snap() else spring(.5f,1100f),label="Passen")
    val sound=LocalSound.current
    val ink=if(ready)Milk else Haze
    Box(Modifier.heightIn(min=62.dp).widthIn(min=96.dp,max=128.dp).testTag("skip")
        .clickable(source,null,enabled=ready) { sound.cue(Cue.TAP);click() }
        .clearAndSetSemantics { contentDescription=if(game)"Weiß ich nicht. Die Serie bleibt." else "Weiß ich nicht";role=Role.Button;if(!ready)disabled() }
        .keycap(Loft,lerp(Loft,Color.Black,.55f),ready,false,{press})
        .padding(bottom=5.dp).graphicsLayer { translationY=press*5.dp.toPx() }.padding(horizontal=10.dp,vertical=6.dp),
        contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            BasicText("Weiß ich nicht",style=TextStyle(color=ink,fontFamily=Grotesk,fontWeight=FontWeight.SemiBold,fontSize=13.sp,
                lineHeight=15.sp,textAlign=TextAlign.Center),maxLines=2,autoSize=TextAutoSize.StepBased(9.sp,13.sp,.5.sp))
            if(game)Text("Serie bleibt",color=Haze,fontSize=10.sp,lineHeight=12.sp,maxLines=1)
        }
    }
}

/** After the check: the verdict stays in view at the bottom, with the way on. */
@Composable private fun FeedbackDock(message:String,tone:Color,ok:Boolean,open:Boolean,r:Round,pilot:Pilot?,action:@Composable ()->Unit) {
    val calm=LocalCalm.current
    val rise=remember(r.seed,r.index) { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(rise) { if(!calm)rise.animateTo(1f,spring(.62f,330f)) }
    val shape=RoundedCornerShape(26.dp)
    Column(Modifier.fillMaxWidth().graphicsLayer { translationY=(1f-rise.value)*60.dp.toPx();alpha=rise.value.coerceIn(0f,1f) }
        .clip(shape).background(GlassFill).background(Brush.verticalGradient(listOf(tone.copy(.24f),tone.copy(.08f))))
        .border(1.dp,tone.copy(.5f),shape).padding(12.dp)
        .semantics(mergeDescendants=false) { liveRegion=LiveRegionMode.Polite },verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            if(ok && !open && pilot!=null) {
                val pop=remember{Animatable(if(calm)1f else .38f)}
                LaunchedEffect(Unit){if(!calm)pop.animateTo(1f,spring(.42f,305f))}
                Mascot(pilot,Modifier.size(44.dp).graphicsLayer { scaleX=pop.value;scaleY=scaleX;rotationZ=(1f-pop.value)*48f },mood=Mood.CHEER)
            } else Box(Modifier.size(40.dp).background(tone,CircleShape),contentAlignment=Alignment.Center) {
                Glyph(if(open)18 else if(ok)5 else 6,Ink,Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(message,color=tone,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=19.sp,maxLines=1)
                val points=Certainty.of(r.certainty)?.points(ok)
                Text(listOfNotNull("${r.spent/1000} s",points?.takeIf { r.certainty>0 && !open }?.let { (if(it>0)"+$it" else "$it")+" Lernpunkte" },
                    if(r.aid)"mit Tipp" else null).joinToString(" · "),color=Milk.copy(.8f),fontSize=13.sp)
            }
        }
        action()
    }
}
/** IHK grading key: points in percent to the school grade. */
internal fun grade(percent:Int)=when {
    percent>=92->"1 · sehr gut"; percent>=81->"2 · gut"; percent>=67->"3 · befriedigend"
    percent>=50->"4 · ausreichend"; percent>=30->"5 · mangelhaft"; else->"6 · ungenügend"
}
