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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.roundToInt

/** Settings and question packages. What the learner has reached is shown under Ergebnisse. */
@Composable fun Lab(vm:Cabin,close:()->Unit) {
    val context=LocalContext.current
    val fx=LocalSound.current
    val mind=vm.mind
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
            Knob(6,"Bordcomputer schließen",click=close)
        }
        Row(Modifier.padding(horizontal=18.dp,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            listOf("Einstellungen","Fragenpakete").forEachIndexed { index,name->
                val active=tab==index
                val source=remember { MutableInteractionSource() }
                Box(Modifier.weight(1f).springy(source).choice(active,Iris,20.dp,index*17+3).clickable(source,null) { if(!active)fx.cue(Cue.TAP);tab=index }
                    .semantics { this.selected=active }.heightIn(min=48.dp),contentAlignment=Alignment.Center) {
                    androidx.compose.foundation.text.BasicText(name,Modifier.padding(horizontal=5.dp),androidx.compose.ui.text.TextStyle(color=NebulaInk,
                        fontFamily=Prose,fontWeight=if(active)FontWeight.Bold else FontWeight.SemiBold,fontSize=14.sp,shadow=NebulaShadow),maxLines=1,softWrap=false,
                        autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(8.sp,14.sp,.5.sp))
                }
            }
        }
        val calm=LocalCalm.current
        AnimatedContent(tab,label="Bordcomputer",transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) }) { page->
          Screen {
            when(page) {
            1->{
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title("Neue Aufgaben von einer KI",22)
                    Copy("Text kopieren, einer KI geben, Antwort hier einfügen.",size=14)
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
                    Fold("Text ansehen") { SelectionContainer { Copy(prompt,size=13) } }
                    Action(if(copied)"Kopiert" else "Text kopieren",icon=if(copied)5 else 14) {
                        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                            .setPrimaryClip(ClipData.newPlainText("Allgorithmus",prompt))
                        copied=true
                    }
                }
                Spacer(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title("Antwort der KI einfügen",22)
                    Action("Datei öffnen",!vm.busy,Sea,13){picker.launch(arrayOf("*/*"))}
                    Fold("Text einfügen"){
                        OutlinedTextField(raw,{if(it.length<=524288)raw=it},Modifier.fillMaxWidth(),minLines=3,maxLines=7,label={Text("Antwort der KI")})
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
                ThemeChooser(vm)
                Tile(pad=14) {
                    Label("Punkte zählen")
                    Toggle("Doppelt so schnell",meta.speed>=2){on->vm.meta { it.copy(speed=if(on)2 else 1) }}
                }
                Tile(pad=14) {
                    Label("Klang und Haptik")
                    AudioOptions()
                    SoundCheck(fx)
                }
                Tile(pad=14) { ReminderSettings() }
                AboutAllgorithmus()
                Label("Allgorithmus ${androidx.compose.ui.res.stringResource(R.string.release_name)}  ·  ${remember(mind) { mind.bank.bundles() }} Begriffe")
            }
            }
          }
        }
    }
}

/** Audition a song without playing through a whole system. The app's two sound switches still apply. */
@Composable private fun SoundCheck(fx:SoundDeck) {
    Fold("Probehören","Musik und Antworttöne") {
        if(fx.music) {
            val titles=androidx.compose.ui.res.stringArrayResource(R.array.orbit_tracks)
            var slot by rememberSaveable { mutableIntStateOf(fx.themeIndex+1) }
            val name=rivalOf(slot-1)?.name ?: "Hauptthema"
            DisposableEffect(fx) { onDispose { fx.previewTheme(null) } }
            LaunchedEffect(fx,slot) { fx.previewTheme(slot-1) }
            Line {
                FluidArrow(false,Iris,"Vorheriges Stück",extent=46.dp) { slot=(slot-1).mod(titles.size) }
                Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                    Label("${slot+1} / ${titles.size}",Iris)
                    Title(name,16,align=androidx.compose.ui.text.style.TextAlign.Center)
                }
                FluidArrow(true,Iris,"Nächstes Stück",extent=46.dp) { slot=(slot+1)%titles.size }
            }
            Copy(titles[slot],Milk,14,Modifier.fillMaxWidth(),align=androidx.compose.ui.text.style.TextAlign.Center)
        } else Copy("Schalte Musik ein, um die Stücke durchzuhören.",size=13)
        if(fx.effects) {
            Line {
                for(ok in listOf(true,false))Box(Modifier.weight(1f)) {
                    Action(if(ok)"Richtig" else "Falsch",tint=if(ok)Sea else Rose,icon=-1,centred=true) {
                        fx.answer(ok)
                    }
                }
            }
        } else Copy("Schalte Effekttöne ein, um die Antworten zu hören.",size=13)
    }
}

/** What the learning model makes of the chosen subjects: the topics with their share and the mix of answer forms. */
@Composable private fun PromptPreview(plan:PromptPlan) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Honey.copy(.07f))
        .padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Label(if(plan.learned)"Passend zu deinen Schwachpunkten" else "Von allem etwas",Honey)
        if(!plan.learned)Copy("Ab $PROMPT_EVIDENCE\u00A0Antworten in diesen Fächern passend zu deinen Schwachpunkten.",size=13)
        for(t in plan.topics.take(5))Line {
            Text("${t.count}",Modifier.widthIn(min=30.dp),color=Honey,style=numerals,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold,fontSize=16.sp)
            Column(Modifier.weight(1f)) {
                Text(t.topic,color=Milk,fontFamily=Prose,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,
                    maxLines=2,overflow=TextOverflow.Ellipsis)
                Text(t.subject+" · "+t.reason.title,color=Haze,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
        if(plan.topics.size>5)Copy("und ${plan.topics.size-5} weitere Themen",size=12)
        Text(plan.kinds.entries.joinToString("  ·  ") { (k,c)->"$c "+when(k){Kind.SINGLE->"Auswahl";Kind.MULTI->"Mehrfachwahl";Kind.TERM->"Lücke";Kind.NUMBER->"Rechnen";Kind.TEXT->"Freitext";else->k.title} },
            color=Haze,fontSize=12.sp,lineHeight=16.sp)
    }
}
