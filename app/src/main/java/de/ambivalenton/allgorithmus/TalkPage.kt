@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Each kind of prompt keeps one colour. */
@Composable private fun talkTone(k:TalkKind)=when(k) { TalkKind.LEARN->Honey;TalkKind.ASK->Volt;TalkKind.TALK->Rose }
@Composable private fun reasonTone(r:TalkReason)=if(r==TalkReason.STUCK)Rose else Sea

/**
 * The prompt kit in three steps: the project, the extra topics from the learning model and the prompt itself. Every
 * change is kept at once, so the way back never asks for anything.
 */
@Composable internal fun TalkKit(vm:Cabin,close:()->Unit) {
    val calm=LocalCalm.current
    val focus=LocalFocusManager.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var project by remember { mutableStateOf(vm.state.meta.project) }
    var setup by remember { mutableStateOf(vm.state.meta.talk) }
    val tune={ s:TalkSetup-> setup=s;vm.keepTalk(project,s) }
    // Typing is kept after a short rest, and in any case when the page goes away.
    LaunchedEffect(project) { if(project!=vm.state.meta.project) { kotlinx.coroutines.delay(500);vm.keepTalk(project,setup) } }
    DisposableEffect(Unit) { onDispose { vm.keepTalk(project,setup) } }
    val go={ to:Int-> focus.clearFocus();step=to }
    BackHandler { if(step>0)go(step-1) else close() }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp).padding(top=8.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Title("Fachgespräch",26,modifier=Modifier.weight(1f))
            Knob(6,"Fachgespräch schließen",click=close)
        }
        Segments(listOf(0,1,2),step,{ listOf("Projekt","Themen","Prompt")[it] },Iris,44.dp) { go(it) }
        AnimatedContent(step,Modifier.weight(1f).fillMaxWidth(),label="Baukasten",
            transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) }) { page->
            when(page) {
                0->ProjectStep(project) { project=it }
                1->TopicStep(vm,project,setup,tune)
                else->PromptStep(vm,project,setup,tune)
            }
        }
        if(step<2)Action("Weiter",modifier=Modifier.testTag("kit-next")) { go(step+1) }
    }
}

/** The fields as slim rows. Only the one in work is open, so the whole project stays in view. */
@Composable private fun ProjectStep(project:Project,change:(Project)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    var open by rememberSaveable { mutableStateOf(ProjectField.entries.firstOrNull { it.get(project).isBlank() }?.takeIf { project.filled>0 }?.name ?: ProjectField.TITLE.name) }
    var asked by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Copy("Stichworte genügen. Bitte keine Namen und nichts Vertrauliches, denn der Text geht an die KI deiner Wahl.",size=13)
        for(f in ProjectField.entries)key(f) {
            val text=f.get(project)
            val on=open==f.name
            val shape=RoundedCornerShape(18.dp)
            Column(Modifier.fillMaxWidth().clip(shape).background(GlassFill).border(1.dp,if(on)androidx.compose.ui.graphics.SolidColor(Iris.copy(.55f)) else Hairline,shape)
                .then(if(calm)Modifier else Modifier.animateContentSize(androidx.compose.animation.core.spring(.8f,420f)))) {
                Row(Modifier.fillMaxWidth().clickable(role=Role.Button,onClickLabel=if(on)"Zuklappen" else "Ausfüllen") { fx.cue(Cue.TAP);asked=!on;open=if(on)"" else f.name }
                    .testTag("field-${f.name}").heightIn(min=44.dp).padding(horizontal=14.dp,vertical=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text(f.title,color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=15.sp,lineHeight=19.sp,maxLines=1)
                    Text(if(on)"" else text.replace('\n',' '),Modifier.weight(1f),color=Haze,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    if(text.isNotBlank())Glyph(5,Sea,Modifier.size(18.dp)) else Glyph(4,Haze,Modifier.size(18.dp))
                }
                if(on) {
                    val field=remember { FocusRequester() }
                    // The keyboard comes only after a tap, not when the page opens.
                    LaunchedEffect(Unit) { if(asked)field.requestFocus() }
                    OutlinedTextField(text,{ change(f.set(project,it.take(f.limit))) },
                        Modifier.fillMaxWidth().padding(start=10.dp,end=10.dp,bottom=10.dp).focusRequester(field).testTag("input-${f.name}")
                            .semantics { contentDescription=f.title },
                        placeholder={ Text(f.hint,color=Haze,fontSize=15.sp,lineHeight=20.sp) },minLines=if(f==ProjectField.TITLE)1 else 2,maxLines=6,
                        textStyle=TextStyle(fontSize=16.sp,lineHeight=21.sp,color=Milk,fontFamily=Prose),shape=RoundedCornerShape(14.dp),
                        keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Sentences),
                        colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Iris,unfocusedBorderColor=Haze.copy(.3f),cursorColor=Iris))
                }
            }
        }
    }
}

/** The extra topics the learning model proposes. A removed one makes room for the next. */
@Composable private fun TopicStep(vm:Cabin,project:Project,setup:TalkSetup,tune:(TalkSetup)->Unit) {
    val fx=LocalSound.current
    val all=remember(vm.mind,project) { vm.mind.talkTopics(project,System.currentTimeMillis()) }
    val shown=all.pick(setup.topics,setup.skip)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Copy("Dein Lernstand ergänzt den Prompt um Themen, die noch nicht gut laufen oder selten dran waren.",size=13)
        Choice("Themen") { Segments(TalkSetup.TOPICS,setup.topics,{ if(it==0)"Keine" else "$it" },Iris,40.dp) { tune(setup.copy(topics=it)) } }
        for(t in shown)key(t.module) {
            val tone=reasonTone(t.reason)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tone.copy(.09f)).testTag("topic-${t.module}")
                .heightIn(min=50.dp).padding(start=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).padding(vertical=6.dp)) {
                    Text(t.title,color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=15.sp,lineHeight=19.sp)
                    Text(listOfNotNull(when {
                        t.tries==0->"noch nie geübt"
                        t.reason==TalkReason.STUCK->"${t.tries} Antworten, zuletzt ${t.rate} % richtig"
                        else->"erst "+counted(t.tries,"Antwort","Antworten")
                    },if(t.fits)"passt zum Projekt" else null).joinToString(" · "),color=tone,fontSize=12.sp,lineHeight=16.sp,fontFamily=Prose,fontWeight=FontWeight.Medium)
                }
                Box(Modifier.size(48.dp).clip(CircleShape).clickable(role=Role.Button) { fx.cue(Cue.TAP);tune(setup.copy(skip=setup.skip+t.module)) }
                    .semantics { contentDescription="${t.title} entfernen" },contentAlignment=Alignment.Center) { Glyph(6,Haze,Modifier.size(16.dp)) }
            }
        }
        if(setup.topics>0 && shown.isEmpty())Copy("Gerade gibt es nichts zu ergänzen. Alles läuft gut.",Milk,15)
        if(setup.skip.isNotEmpty())TextButton({ fx.cue(Cue.TAP);tune(setup.copy(skip=emptySet())) },Modifier.testTag("topics-back")) {
            Text(counted(setup.skip.size,"entferntes Thema","entfernte Themen")+" zurückholen",color=Iris) }
    }
}

/** What the AI is to make of it, with the settings of that kind, and the way out of the app. */
@Composable private fun PromptStep(vm:Cabin,project:Project,setup:TalkSetup,tune:(TalkSetup)->Unit) {
    val context=LocalContext.current
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val today=rememberToday()
    val all=remember(vm.mind,project) { vm.mind.talkTopics(project,System.currentTimeMillis()) }
    val days=vm.state.meta.ap2.takeIf { it>today }?.let { (it-today).toInt() }
    val prompt=remember(all,project,setup,days) { talkPromptFor(project,setup,all.pick(setup.topics,setup.skip),days) }
    var copied by remember(prompt) { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    val tone=talkTone(setup.type)
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            if(LocalConfiguration.current.screenHeightDp>=720)Label("Was soll die KI daraus machen?",Haze)
            Segments(TalkKind.entries,setup.type,{ it.title },tone,50.dp) { tune(setup.copy(kind=it.ordinal)) }
            AnimatedContent(setup.type,Modifier.fillMaxWidth(),label="Promptart",
                transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) }) { kind->
                val c=talkTone(kind)
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Copy(kind.text,Milk,15)
                    when(kind) {
                        TalkKind.LEARN->{
                            Choice("Umfang") { Steps(TalkSetup.SIZES,setup.size,c) { tune(setup.copy(size=it)) } }
                            Choice("Tiefe") { Steps(TalkSetup.DEPTHS,setup.depth,c) { tune(setup.copy(depth=it)) } }
                        }
                        TalkKind.ASK->{
                            Choice("Anzahl") { Steps(TalkSetup.COUNTS.map { "$it" },setup.count,c) { tune(setup.copy(count=it)) } }
                            Choice("Ton") { Steps(TalkSetup.TONES,setup.tone,c) { tune(setup.copy(tone=it)) } }
                        }
                        TalkKind.TALK->{
                            Choice("Dauer") { Steps(TalkSetup.MINUTES.map { "$it Min" },setup.length,c) { tune(setup.copy(length=it)) } }
                            Choice("Ton") { Steps(TalkSetup.TONES,setup.tone,c) { tune(setup.copy(tone=it)) } }
                        }
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        for(e in TalkExtra.entries)if(e.kind==kind)Chip(e.title,setup.has(e),c) { tune(setup.toggle(e)) }
                    }
                }
            }
            if(project.filled==0)Copy("Du hast noch nichts zum Projekt eingetragen. Die KI fragt dich dann zuerst danach.",Honey,13)
        }
        Ghost("Prompt ansehen",G.EYE,tone,modifier=Modifier.testTag("kit-read"),note="${prompt.split(Regex("\\s+")).size} Wörter") { reading=true }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Action(if(copied)"Kopiert" else "Prompt kopieren",tint=tone,icon=if(copied)5 else 14,modifier=Modifier.weight(1f).testTag("kit-copy")) {
                fx.cue(Cue.TAP)
                (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Fachgespräch",prompt))
                copied=true
            }
            KeyButton(G.SHARE,"Prompt teilen",tone) {
                val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,prompt)
                runCatching { context.startActivity(Intent.createChooser(send,"Prompt teilen")) }
            }
        }
    }
    if(reading)ModalBottomSheet(onDismissRequest={ reading=false },containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Title(setup.type.title,22,modifier=Modifier.padding(horizontal=20.dp).padding(bottom=10.dp))
        Column(Modifier.fillMaxWidth().nestedScroll(SheetGuard).verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=22.dp)) {
            SelectionContainer { Copy(prompt,Milk,14,Modifier.testTag("kit-text")) }
        }
    }
}

/** A choice between named steps, stored as the position. */
@Composable private fun Steps(names:List<String>,at:Int,tone:Color,pick:(Int)->Unit)=
    Segments(names.indices.toList(),at.coerceIn(names.indices),{ names[it] },tone,40.dp,pick)
@Composable private fun Choice(label:String,body:@Composable ()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        BasicText(label,Modifier.width(62.dp),TextStyle(color=Haze,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp),
            maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(8.sp,13.sp,.25.sp))
        Box(Modifier.weight(1f)) { body() }
    }
}
