@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

/** How the subject list is ordered. */
enum class Order(val title:String) { NEED("Bedarf"), FIELD("Lernfeld"), NAME("A–Z") }

/** A subject with its learning modules: the two levels the quiz can be narrowed to. */
class Branch(val subject:String,val index:Int,val modules:List<Leaf>,val mastery:Mastery,val field:Int)
class Leaf(val module:String,val title:String,val field:Int,val mastery:Mastery)

/** Subjects and their modules with the memory state of their task families. Imported packs stay in their own mode. */
fun Mind.atlas(now:Long):List<Branch> {
    val memory=mastery(now)
    val rows=bank.filter { !it.id.startsWith("local-") }
    val names=rows.map { it.subject }.distinct().sorted()
    return rows.groupBy { it.subject }.map { (subject,items)->
        val leaves=items.groupBy { it.module }.map { (module,list)->
            Leaf(module,modules[module] ?: list.first().topic,list.groupingBy { it.field }.eachCount().maxBy { it.value }.key,memory[module] ?: Mastery())
        }.sortedBy { it.module }
        Branch(subject,names.indexOf(subject),leaves,leaves.fold(Mastery()) { a,l->a+l.mastery },leaves.minOf { it.field })
    }
}

/** Selecting a whole subject or single modules. A subject with all modules checked becomes the subject itself. */
internal fun Filter.toggle(b:Branch):Filter {
    val ids=b.modules.mapTo(hashSetOf()) { it.module }
    return if(b.subject in subjects)copy(subjects=subjects-b.subject,modules=modules-ids,topics=emptySet(),focus=null,file="")
        else copy(subjects=subjects+b.subject,modules=modules-ids,topics=emptySet(),focus=null,file="")
}
internal fun Filter.toggle(b:Branch,module:String):Filter {
    val ids=b.modules.mapTo(hashSetOf()) { it.module }
    val next=when {
        b.subject in subjects->modules+(ids-module)
        module in modules->modules-module
        else->modules+module
    }
    return if(ids.all { it in next })copy(subjects=subjects+b.subject,modules=next-ids,topics=emptySet(),focus=null,file="")
        else copy(subjects=subjects-b.subject,modules=next,topics=emptySet(),focus=null,file="")
}

private val modeGlyphs=mapOf(Mode.ADAPT to 21,Mode.RANDOM to G.DICE,Mode.MARKS to 9,Mode.ERRORS to 20,Mode.OWN to 13,Mode.CASE to 1)
@Composable private fun modeTone(m:Mode)=when(m) {
    Mode.ADAPT->Iris; Mode.RANDOM->Volt; Mode.MARKS->Honey; Mode.ERRORS->Rose; Mode.OWN->Lime; Mode.CASE->Flare
}
/** The colours of the game's seals: a mistake returns as a rematch, a gap is the learning focus. */
@Composable internal fun motiveTone(m:Motive)=when(m) { Motive.SLIP->Rose; Motive.GAP->Flare; Motive.DUE->Honey; Motive.FRESH->Sea }
private val motiveGlyphs=mapOf(Motive.SLIP to 20,Motive.GAP to G.TARGET,Motive.DUE to G.TIME,Motive.FRESH to 8)
private val light @Composable get()=Night.luminance()>.5f
/** Planet colours are pastel for dark skies. On light glass they darken so bars and borders stay visible. */
@Composable private fun subjectTone(index:Int):Color {
    val tone=planetTone(index+1)
    return if(light)lerp(tone,Color.Black,.38f) else tone
}

@Composable fun Quiz(vm:Cabin,lab:()->Unit) {
    val f=vm.filter
    val mind=vm.mind
    val marks=vm.state.marks
    val now=remember(mind) { System.currentTimeMillis() }
    val pool=remember(mind,f,marks) { f.pool(mind,marks) }
    val total=pool.size
    val counts=remember(mind,f,marks) {
        f.copy(subjects=emptySet(),modules=emptySet(),topics=emptySet(),focus=null).pool(mind,marks).groupingBy { it.module }.eachCount()
    }
    val modes=remember(mind,f,marks) {
        Mode.entries.associateWith { m->
            val rows=f.copy(mode=m,file="").pool(mind,marks)
            if(m==Mode.CASE)rows.distinctBy { it.family }.size else rows.size
        }
    }
    val tree=remember(mind) { mind.atlas(now) }
    val quick=remember(mind,f.recall) { vm.quickPlan(now) }
    val due=remember(mind) { mind.dueCount(now) }
    val dossiers=remember(mind,f,marks) { if(f.mode==Mode.CASE)f.copy(file="").pool(mind,marks).groupBy { it.family } else emptyMap() }
    val startLabel=if(f.mode!=Mode.CASE)"Quiz starten · ${minOf(f.count,total)}"
        else dossiers[f.file]?.let { "Fallakte starten · ${it.roundSize(f.count)}" } ?: "Fallakte starten"
    var sheet by rememberSaveable { mutableIntStateOf(-1) }
    var order by rememberSaveable { mutableStateOf(Order.NEED) }
    var opened by rememberSaveable { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=18.dp).padding(top=8.dp,bottom=18.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Line {
                Column(Modifier.weight(1f)) {
                    Label("QUIZ · TRAINING",Iris)
                    Title("Was trainierst du heute?",26)
                }
                Knob(20,"Auswahl zurücksetzen") { vm.tune(f.reset()) }
                Knob(2,"Lernprofil und Pakete",Iris) { vm.profilePage=0;lab() }
            }
            QuickCard(quick,due,f.pace,!vm.busy) { vm.quick(quick.map { it.first.id }) }
            Label("EIGENE RUNDE",Haze,Modifier.padding(top=6.dp))
            ModeRail(f.mode,modes) { m-> vm.tune(f.copy(mode=m,focus=null,file="")) }
            AnimatedContent(f.mode,transitionSpec={
                (fadeIn(tween(220))+slideInVertically { it/3 }).togetherWith(fadeOut(tween(120)))
            },label="Spielart") { mode->
                Copy(when(mode) {
                    Mode.ADAPT->if(f.guided) {
                        if(mind.advancedPercent==0)"Die Lernplanung wählt: AP1 zuerst, neue Aufgaben und fällige Wiederholungen."
                        else "Die Lernplanung wählt: AP1 und AP2, etwa ${mind.reviewPercent} % fällige Wiederholungen."
                    } else f.focus?.label?.let { "Fokus · $it" } ?: "Die Lernplanung wählt aus deiner Auswahl, was dich am meisten weiterbringt."
                    Mode.RANDOM->"Zufällige Aufgaben aus deiner Auswahl, abwechslungsreich gemischt."
                    Mode.MARKS->"Deine gemerkten Fragen. Merken kannst du jede Frage über das Lesezeichen."
                    Mode.ERRORS->"Aufgaben, die beim letzten Versuch noch nicht saßen."
                    Mode.OWN->"Deine aktivierten Fragenpakete."
                    Mode.CASE->"Prüfungsfälle mit gemeinsamen Unterlagen und zusammenhängenden Teilaufgaben."
                },size=14)
            }
            if(f.mode==Mode.OWN)Ghost("Fragenpakete verwalten",13) { vm.profilePage=2;lab() }
            Settings(f,vm.state.meta.certainty,{ on-> vm.meta { it.copy(certainty=on) } },vm::tune)
            val focus=f.focus?.label ?: f.topics.takeIf { it.isNotEmpty() }?.joinToString()
            if(focus!=null)Ghost("Fokus · $focus",6,Flare,trail="Lösen") { vm.tune(f.copy(focus=null,topics=emptySet())) }
            Atlas(tree,counts,f,order,opened,{ order=it },{ opened=it },vm::tune)
            val hints=listOf(
                (f.exams+listOf(f.paper).filter { it.isNotBlank() }+f.fields.sorted().map { "LF $it" }+
                    f.levels.sorted().map { listOf("Einstieg","Grundlagen","Anwendung")[it-1] }).joinToString().ifEmpty { "Alle Prüfungsteile und Lernfelder" },
                (if(f.visual)listOf("Nur mit Schaubild") else emptyList<String>()).plus(f.kinds.map { it.title }).joinToString().ifEmpty { "Alle Fragetypen" },
                dossiers[f.file]?.firstOrNull()?.caseTitle ?: "Zufälliger Fall")
            Column(Modifier.clip(RoundedCornerShape(22.dp)),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                for(i in 0..if(f.mode==Mode.CASE)2 else 1)SheetRow(sheetNames[i],hints[i],listOf(11,17,1)[i]) { sheet=i }
            }
            Fold("Prüfungsprobe","Echte Dauer, kein Spiel, Note nach IHK-Schlüssel") {
                for(area in Rehearsal.entries) {
                    val shape=RoundedCornerShape(18.dp)
                    Line(Modifier.clip(shape).background(Volt.copy(.08f)).border(1.dp,Volt.copy(.24f),shape)
                        .clickable(enabled=!vm.busy,role=Role.Button) { vm.rehearse(area) }
                        .testTag("rehearsal-${area.name}").padding(12.dp)) {
                        Box(Modifier.size(38.dp).background(Volt.copy(.16f),CircleShape),contentAlignment=Alignment.Center) { Glyph(G.TIME,Volt) }
                        Column(Modifier.weight(1f)) {
                            Title(area.title,15)
                            Copy("${area.minutes} Minuten · ${area.count} Aufgaben · ${area.text}",size=12)
                        }
                        Glyph(3,Haze)
                    }
                }
                Copy("Die Probe nutzt die Lernplanung, aber ohne Tipps und Gewissheit. Unbearbeitete Aufgaben zählen null Punkte.",size=12)
            }
        }
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,Night.copy(.78f))))
            .padding(horizontal=18.dp).padding(top=6.dp,bottom=6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            AnimatedVisibility(total==0) { Copy("Keine Treffer · Auswahl ändern",Honey,14) }
            Action(startLabel,total>0 && !vm.busy,Sea) { vm.quiz() }
        }
    }
    if(sheet>=0)FilterSheet(vm,sheet,dossiers,total) { sheet=-1 }
}

private val sheetNames=listOf("Prüfung & Niveau","Fragetypen & Schaubilder","Fallakte")

@Composable private fun SheetRow(name:String,hint:String,glyph:Int,click:()->Unit) {
    val fx=LocalSound.current
    Line(Modifier.background(GlassFill).clickable(role=Role.Button) { fx.cue(Cue.TAP);click() }.heightIn(min=62.dp)
        .padding(horizontal=16.dp,vertical=9.dp)) {
        Box(Modifier.size(36.dp).background(Iris.copy(.14f),RoundedCornerShape(12.dp)),contentAlignment=Alignment.Center) { Glyph(glyph,Iris,Modifier.size(20.dp)) }
        Column(Modifier.weight(1f)) {
            Title(name,16)
            Text(hint,color=Haze,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=13.sp,fontFamily=Grotesk)
        }
        Glyph(3,Haze)
    }
}

/**
 * The quick round: one tap, seven questions chosen by the learning model. The dots preview the round in order,
 * coloured like the seals in the game.
 */
@Composable private fun QuickCard(plan:List<Pair<Exercise,Motive>>,due:Int,pace:Pace,ready:Boolean,start:()->Unit) {
    val shape=RoundedCornerShape(28.dp)
    val calm=LocalCalm.current
    val weak=plan.count { it.second==Motive.SLIP || it.second==Motive.GAP }
    val title=when {
        plan.isEmpty()->"Noch keine Aufgaben"
        weak>0->"Gezielt auf deine Schwachstellen"
        plan.any { it.second==Motive.DUE }->"Fällige Wiederholungen festigen"
        else->"Dein Einstieg mit neuen Aufgaben"
    }
    // The clock budget is generous; a typical answer takes about 60 % of it, and never more than the clock allows.
    val seconds=plan.sumOf { (q,_)->if(pace==Pace.OFF)q.seconds*.6 else min(q.seconds*.6,q.seconds*pace.factor) }
    val minutes=ceil(seconds/60).toInt().coerceAtLeast(1)
    val focus=plan.filter { it.second==Motive.SLIP || it.second==Motive.GAP }.map { it.first.topic }.distinct().take(3)
    val glow=Iris
    val edge=Flare
    Column(Modifier.fillMaxWidth().clip(shape)
        .background(GlassFill)
        .background(Brush.linearGradient(listOf(glow.copy(.20f),edge.copy(.08f),Sea.copy(.10f))))
        .border(1.dp,Brush.linearGradient(listOf(glow.copy(.75f),edge.copy(.35f),Sea.copy(.55f))),shape)
        .padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment=Alignment.Top) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Label("SCHNELLRUNDE",Iris)
                    if(due>0)Pill("$due fällig",Honey)
                }
                Title(title,22)
                Copy("${plan.size} Fragen · ca. $minutes Min"+if(pace!=Pace.OFF)" · Zeit ${pace.title.lowercase()}" else "",size=13)
            }
            Radar(plan,calm,Modifier.size(78.dp))
        }
        if(plan.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().semantics { contentDescription=plan.joinToString { it.second.title } },
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                plan.forEachIndexed { i,(_,motive)->
                    val grow=remember { Animatable(if(calm)1f else 0f) }
                    LaunchedEffect(Unit) { if(!calm)grow.animateTo(1f,tween(420,delayMillis=90+i*70,easing=EaseOutBack)) }
                    val tone=motiveTone(motive)
                    Box(Modifier.weight(1f).aspectRatio(1f).widthIn(max=40.dp).graphicsLayer { scaleX=grow.value;scaleY=grow.value;alpha=grow.value.coerceIn(0f,1f) }
                        .background(Brush.verticalGradient(listOf(lerp(tone,Color.White,.22f),tone)),CircleShape),
                        contentAlignment=Alignment.Center) {
                        Glyph(motiveGlyphs.getValue(motive),Ink,Modifier.fillMaxSize(.52f))
                    }
                }
            }
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    for(m in Motive.entries) {
                        val n=plan.count { it.second==m }
                        if(n==0)continue
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).background(motiveTone(m),CircleShape))
                            Text("$n × ${m.title}",color=Milk,fontSize=12.sp,fontFamily=Grotesk,fontWeight=FontWeight.Medium)
                        }
                    }
                }
                if(focus.isNotEmpty())Copy("Zielt auf: "+focus.joinToString(" · "),Milk,13)
                else if(plan.isEmpty())Copy("Sobald der Katalog geladen ist, stellt der Lernkern hier deine Runde zusammen.",size=13)
            }
            PlayDisk(ready && plan.isNotEmpty(),start)
        }
    }
}

/** A sweeping radar with a blip for every question of the quick round. Still in calm mode. */
@Composable private fun Radar(plan:List<Pair<Exercise,Motive>>,calm:Boolean,modifier:Modifier) {
    val sweep by (if(calm)remember { mutableFloatStateOf(.12f) } else drift(3600))
    val tones=plan.map { motiveTone(it.second) }
    val line=Haze.copy(.28f)
    val beam=Iris
    Canvas(modifier.semantics { contentDescription="Radar: Ziele der Schnellrunde" }) {
        val c=center
        val r=size.minDimension/2*.94f
        for(k in 1..3)drawCircle(line,r*k/3,c,style=Stroke(1.dp.toPx()))
        drawLine(line,c-Offset(r,0f),c+Offset(r,0f),1.dp.toPx())
        drawLine(line,c-Offset(0f,r),c+Offset(0f,r),1.dp.toPx())
        val a=sweep*360f
        rotate(a,c) {
            drawArc(Brush.sweepGradient(listOf(Color.Transparent,beam.copy(.0f),beam.copy(.42f)),c),-60f,60f,true,
                c-Offset(r,r),Size(r*2,r*2))
            drawLine(beam.copy(.9f),c,c+Offset(r,0f),1.6.dp.toPx(),StrokeCap.Round)
        }
        tones.forEachIndexed { i,tone->
            val angle=(i*137.5f+23f)
            val dist=r*(.32f+.6f*((i*.618f)%1f))
            val p=c+Offset(cos(Math.toRadians(angle.toDouble()).toFloat()),sin(Math.toRadians(angle.toDouble()).toFloat()))*dist
            // A blip lights up when the beam passes and fades until the next turn.
            val behind=((a-angle).mod(360f))/360f
            val light=if(calm).8f else (1f-behind).pow(2.2f)*.85f+.15f
            drawCircle(tone.copy(.25f*light),r*.16f,p)
            drawCircle(tone.copy(light),r*.07f,p)
        }
    }
}

/** Game cartridges for the six ways to put a round together. */
@Composable private fun ModeRail(active:Mode,counts:Map<Mode,Int>,pick:(Mode)->Unit) {
    val scroll=rememberScrollState()
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(top=8.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        for(m in Mode.entries)Cartridge(m,m==active,counts[m] ?: 0) { pick(m) }
    }
}
@Composable private fun Cartridge(m:Mode,on:Boolean,count:Int,click:()->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val tone=modeTone(m)
    val lift by animateFloatAsState(if(on)1f else 0f,if(calm)snap() else spring(.5f,420f),label="Spielart")
    val shape=RoundedCornerShape(22.dp)
    val ink=if(on)Ink else Milk
    Column(Modifier.width(100.dp).graphicsLayer { translationY=-6.dp.toPx()*lift;scaleX=1f+.04f*lift;scaleY=scaleX }
        .clip(shape)
        .background(if(on)Brush.verticalGradient(listOf(lerp(tone,Color.White,.2f),tone)) else GlassFill)
        .border(1.dp,if(on)tone else tone.copy(.28f),shape)
        .clickable(role=Role.Tab) { fx.cue(Cue.TAP);click() }
        .semantics { selected=on;contentDescription="${m.label}, $count" }
        .padding(horizontal=12.dp,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(36.dp).background(if(on)Ink.copy(.14f) else tone.copy(.16f),CircleShape),contentAlignment=Alignment.Center) {
            Glyph(modeGlyphs.getValue(m),if(on)Ink else tone,Modifier.size(20.dp).graphicsLayer { rotationZ=-12f*(1f-lift);scaleX=1f+.12f*lift;scaleY=scaleX })
        }
        BasicText(m.label,style=TextStyle(color=ink,fontFamily=Grotesk,fontWeight=FontWeight.Bold,fontSize=15.sp),maxLines=1,
            autoSize=TextAutoSize.StepBased(10.sp,15.sp,.5.sp))
        Text(if(m==Mode.CASE)"$count Fälle" else "$count Fragen",color=if(on)Ink.copy(.75f) else Haze,style=numerals,fontSize=11.sp,maxLines=1)
    }
}

/** Count, clock and answer form stay visible: the three choices that shape a round the most. */
@Composable private fun Settings(f:Filter,certainty:Boolean,setCertainty:(Boolean)->Unit,tune:(Filter)->Unit) {
    Tile(pad=16) {
        Label("EINSTELLUNGEN",Haze)
        Setting("Fragen",28) { Segments(listOf(5,10,15,20,30,50),f.count,{ it.toString() },Iris) { tune(f.copy(count=it)) } }
        Setting("Zeit",G.TIME) { Segments(Pace.entries,f.pace,{ it.title },Honey) { tune(f.copy(pace=it)) } }
        AnimatedContent(f.pace,label="Tempo") { Copy(it.hint,size=12,modifier=Modifier.padding(start=30.dp)) }
        Setting("Antwort",24) { Segments(listOf(false,true),f.recall,{ if(it)"Freitext" else "Auswahl" },Sea) { tune(f.copy(recall=it)) } }
        Copy(if(f.recall)"Auch Auswahlfragen tippst du frei. Das festigt am stärksten." else "Auswahlfragen zeigen Optionen, alles andere tippst du.",
            size=12,modifier=Modifier.padding(start=30.dp))
        Toggle("Gewissheit angeben",certainty,"Vor dem Prüfen sagen, wie sicher du bist",setCertainty)
    }
}
@Composable private fun Setting(label:String,glyph:Int,body:@Composable ()->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Glyph(glyph,Haze,Modifier.size(18.dp))
            Text(label,color=Milk,fontFamily=Grotesk,fontWeight=FontWeight.SemiBold,fontSize=14.sp)
        }
        body()
    }
}
/** A segmented choice with a sliding, springy indicator. */
@Composable internal fun <T> Segments(items:List<T>,chosen:T,name:(T)->String,tone:Color,pick:(T)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val shape=RoundedCornerShape(15.dp)
    val index=items.indexOf(chosen).coerceAtLeast(0)
    val slide by animateFloatAsState(index.toFloat(),if(calm)snap() else spring(.62f,520f),label="Segment")
    val face=Brush.verticalGradient(listOf(lerp(tone,Color.White,.22f),tone))
    BoxWithConstraints(Modifier.fillMaxWidth().height(46.dp).clip(shape).background(Haze.copy(.10f)).border(1.dp,Hairline,shape).selectableGroup()) {
        val w=maxWidth/items.size
        Box(Modifier.offset { IntOffset((w.toPx()*slide).roundToInt(),0) }.width(w).fillMaxHeight().padding(3.dp)
            .clip(RoundedCornerShape(12.dp)).background(face))
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i,item->
                val on=i==index
                val ink by animateColorAsState(if(on)Ink else Milk,tween(if(calm)0 else 160),label="Segmentfarbe")
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                    .selectable(on,role=Role.RadioButton) { if(!on){fx.cue(Cue.TAP);pick(item)} },contentAlignment=Alignment.Center) {
                    BasicText(name(item),Modifier.padding(horizontal=4.dp),TextStyle(color=ink,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=12.5.sp),
                        maxLines=1,autoSize=TextAutoSize.StepBased(8.sp,12.5.sp,.5.sp))
                }
            }
        }
    }
}

/** Subjects as planets with a memory ring; each opens into its learning modules. */
@Composable private fun Atlas(tree:List<Branch>,counts:Map<String,Int>,f:Filter,order:Order,opened:String,
                              setOrder:(Order)->Unit,open:(String)->Unit,tune:(Filter)->Unit) {
    val fx=LocalSound.current
    val sorted=when(order) {
        Order.NEED->tree.sortedWith(compareBy<Branch> { it.mastery.share }.thenBy { it.mastery.seen }.thenBy { it.subject })
        Order.FIELD->tree.sortedWith(compareBy<Branch> { it.field }.thenBy { it.subject })
        Order.NAME->tree.sortedBy { it.subject }
    }
    val picked=f.subjects.size+f.modules.size
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line(Modifier.padding(top=4.dp)) {
            Column(Modifier.weight(1f)) {
                Label("FÄCHER & THEMEN",Haze)
                Text(when {
                    picked==0->"Alle ${tree.size} Fächer"
                    else->listOfNotNull(f.subjects.size.takeIf { it>0 }?.let { if(it==1)"1 Fach" else "$it Fächer" },
                        f.modules.size.takeIf { it>0 }?.let { if(it==1)"1 Modul" else "$it Module" }).joinToString(" + ")+" gewählt"
                },color=Milk,fontSize=13.sp,fontFamily=Grotesk)
            }
            if(picked>0)TextButton({ fx.cue(Cue.TAP);tune(f.copy(subjects=emptySet(),modules=emptySet(),file="")) }) { Text("Alle",color=Iris) }
            val shape=RoundedCornerShape(14.dp)
            Row(Modifier.clip(shape).background(GlassFill).border(1.dp,Hairline,shape)
                .clickable(role=Role.Button) { fx.cue(Cue.TAP);setOrder(Order.entries[(order.ordinal+1)%Order.entries.size]) }
                .semantics { contentDescription="Sortierung: ${order.title}" }
                .padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(27,Iris,Modifier.size(16.dp))
                AnimatedContent(order,transitionSpec={ (slideInVertically { -it }+fadeIn()).togetherWith(slideOutVertically { it }+fadeOut()) },
                    label="Sortierung") { Text(it.title,color=Milk,fontSize=13.sp,fontFamily=Grotesk,fontWeight=FontWeight.SemiBold) }
            }
        }
        for(b in sorted)key(b.subject) {
            BranchRow(b,counts,f,opened==b.subject,order,{ open(if(opened==b.subject)"" else b.subject) },tune)
        }
    }
}

@Composable private fun BranchRow(b:Branch,counts:Map<String,Int>,f:Filter,open:Boolean,order:Order,expand:()->Unit,tune:(Filter)->Unit) {
    val fx=LocalSound.current
    val tone=subjectTone(b.index)
    val state=when {
        b.subject in f.subjects->ToggleableState.On
        b.modules.any { it.module in f.modules }->ToggleableState.Indeterminate
        else->ToggleableState.Off
    }
    val count=b.modules.sumOf { counts[it.module] ?: 0 }
    val shape=RoundedCornerShape(22.dp)
    val turn by animateFloatAsState(if(open)180f else 0f,spring(.7f,400f),label="Fachpfeil")
    Column(Modifier.fillMaxWidth().clip(shape).background(GlassFill)
        .border(1.dp,if(state!=ToggleableState.Off)SolidColor(tone.copy(.7f)) else Hairline,shape)
        .animateContentSize(spring(.8f,420f))) {
        Row(Modifier.fillMaxWidth().clickable(onClickLabel=if(open)"Zuklappen" else "Module zeigen") { fx.cue(Cue.TAP);expand() }
            .padding(start=12.dp,top=10.dp,bottom=10.dp,end=6.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Orb(b.index,b.mastery,Modifier.size(46.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Title(b.subject,16)
                Text("${b.modules.size} Module · $count Fragen",color=Haze,fontSize=12.sp,fontFamily=Grotesk,maxLines=1,overflow=TextOverflow.Ellipsis)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    MasteryBar(b.mastery,tone,Modifier.weight(1f))
                    Text("${(b.mastery.share*100).roundToInt()} % sicher",color=Haze,style=digits,fontSize=11.sp,maxLines=1)
                }
            }
            Glyph(4,Haze,Modifier.size(18.dp).rotate(turn))
            Gem(state,tone,"${b.subject} auswählen") { tune(f.toggle(b)) }
        }
        if(open) {
            val leaves=when(order) {
                Order.NEED->b.modules.sortedWith(compareBy<Leaf> { it.mastery.share }.thenBy { it.title })
                Order.FIELD->b.modules.sortedWith(compareBy<Leaf> { it.field }.thenBy { it.title })
                Order.NAME->b.modules.sortedBy { it.title }
            }
            Column(Modifier.padding(start=10.dp,end=6.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                for(leaf in leaves) {
                    val on=b.subject in f.subjects || leaf.module in f.modules
                    LeafRow(leaf,counts[leaf.module] ?: 0,on,tone) { tune(f.toggle(b,leaf.module)) }
                }
            }
        }
    }
}

@Composable private fun LeafRow(leaf:Leaf,count:Int,on:Boolean,tone:Color,click:()->Unit) {
    val fx=LocalSound.current
    val shape=RoundedCornerShape(16.dp)
    val bg by animateColorAsState(if(on)tone.copy(.13f) else Color.Transparent,label="Modulwahl")
    Row(Modifier.fillMaxWidth().clip(shape).background(bg)
        .toggleable(on,role=Role.Checkbox) { fx.cue(Cue.TAP);click() }
        .graphicsLayer { alpha=if(count==0).55f else 1f }
        .padding(horizontal=8.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Column(Modifier.size(width=38.dp,height=38.dp).background(tone.copy(.14f),RoundedCornerShape(12.dp)),
            verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
            Text("LF",color=tone,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=8.sp,lineHeight=9.sp)
            Text("${leaf.field}",color=Milk,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=15.sp)
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(leaf.title,color=Milk,fontFamily=Grotesk,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,maxLines=2)
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                MasteryBar(leaf.mastery,tone,Modifier.weight(1f))
                Text("$count · ${(leaf.mastery.share*100).roundToInt()} %",color=Haze,style=digits,fontSize=11.sp,maxLines=1)
            }
        }
        Gem(if(on)ToggleableState.On else ToggleableState.Off,tone,null,null)
    }
}

/** Sure memories as a solid bar, fading ones lighter, the rest still open. */
@Composable internal fun MasteryBar(m:Mastery,tone:Color,modifier:Modifier=Modifier.fillMaxWidth()) {
    val track=Haze.copy(.18f)
    val sure by animateFloatAsState(m.share,spring(.8f,160f),label="Sicher")
    val seen by animateFloatAsState(m.seen,spring(.8f,160f),label="Gesehen")
    Canvas(modifier.height(6.dp)) {
        val r=CornerRadius(size.height/2)
        drawRoundRect(track,cornerRadius=r)
        if(seen>0f)drawRoundRect(tone.copy(.38f),size=Size(size.width*seen,size.height),cornerRadius=r)
        if(sure>0f)drawRoundRect(tone,size=Size(size.width*sure,size.height),cornerRadius=r)
    }
}

/** A subject planet inside a ring: the solid arc are sure memories, the light arc fading ones. */
@Composable private fun Orb(index:Int,m:Mastery,modifier:Modifier) {
    val tone=planetTone(index+1)
    val ring=subjectTone(index)
    val track=Haze.copy(.18f)
    val spin by (if(LocalCalm.current)remember { mutableFloatStateOf(0f) } else drift(24000+index*1700))
    Canvas(modifier) {
        val c=center
        val r=size.minDimension/2
        val stroke=3.dp.toPx()
        val box=Size(2*(r-stroke/2),2*(r-stroke/2))
        val corner=Offset(stroke/2,stroke/2)
        drawArc(track,0f,360f,false,corner,box,style=Stroke(stroke))
        if(m.seen>0f)drawArc(ring.copy(.4f),-90f,360f*m.seen,false,corner,box,style=Stroke(stroke,cap=StrokeCap.Round))
        if(m.share>0f)drawArc(ring,-90f,360f*m.share,false,corner,box,style=Stroke(stroke,cap=StrokeCap.Round))
        rotate(spin*360f,c) { world(c,r*.5f,index,rings=index%4==1,color=tone) }
    }
}

/** A selection gem: empty, half or full. With a description it is its own checkbox; without, its row is. */
@Composable private fun Gem(state:ToggleableState,tone:Color,desc:String?,click:(()->Unit)?) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val fill by animateFloatAsState(when(state){ ToggleableState.On->1f; ToggleableState.Indeterminate->.5f; else->0f },
        if(calm)snap() else spring(.45f,600f),label="Auswahl")
    val shape=RoundedCornerShape(9.dp)
    val ink=Ink
    Box(Modifier.size(44.dp).then(if(click!=null)Modifier.clip(CircleShape).toggleable(state==ToggleableState.On,role=Role.Checkbox) {
            fx.cue(Cue.TAP);click()
        }.semantics { toggleableState=state;if(desc!=null)contentDescription=desc } else Modifier),contentAlignment=Alignment.Center) {
        Box(Modifier.size(26.dp).graphicsLayer { val s=1f+.16f*sin(fill*PI.toFloat());scaleX=s;scaleY=s }
            .clip(shape).background(tone.copy(.16f*(1f-fill)))
            .background(Brush.verticalGradient(listOf(lerp(tone,Color.White,.2f).copy(fill.coerceIn(0f,1f)),tone.copy(fill.coerceIn(0f,1f)))))
            .border(1.5.dp,tone.copy(.8f),shape),contentAlignment=Alignment.Center) {
            when(state) {
                ToggleableState.On->Glyph(5,ink,Modifier.size(16.dp))
                ToggleableState.Indeterminate->Glyph(G.MINUS,ink,Modifier.size(16.dp))
                else->{}
            }
        }
    }
}

/** Chips in the game's style: glass, tinted when chosen, a little bounce on every change. */
@Composable internal fun Chip(text:String,on:Boolean,tone:Color=Iris,click:()->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val shape=RoundedCornerShape(14.dp)
    val pop by animateFloatAsState(if(on)1f else 0f,if(calm)snap() else spring(.42f,520f),label="Chip")
    Row(Modifier.graphicsLayer { val s=1f+.06f*sin(pop*PI.toFloat());scaleX=s;scaleY=s }.clip(shape)
        .background(if(on)Brush.verticalGradient(listOf(lerp(tone,Color.White,.2f),tone)) else GlassFill)
        .border(1.dp,if(on)tone else tone.copy(.3f),shape)
        .toggleable(on,role=Role.Checkbox) { fx.cue(Cue.TAP);click() }
        .heightIn(min=40.dp).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        if(on)Glyph(5,Ink,Modifier.size(14.dp))
        Text(text,color=if(on)Ink else Milk,fontFamily=Grotesk,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp)
    }
}
@Composable private fun <T> Chips(items:List<T>,chosen:Set<T>,name:(T)->String={ it.toString() },tone:Color=Iris,update:(Set<T>)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        for(value in items) {
            val selected=value in chosen
            Chip(name(value),selected,tone) { update(if(selected)chosen-value else chosen+value) }
        }
    }
}

@Composable private fun FilterSheet(vm:Cabin,section:Int,dossiers:Map<String,List<Exercise>>,total:Int,close:()->Unit) {
    val f=vm.filter
    val bank=vm.mind.bank
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Line {
                Title(sheetNames[section],22,modifier=Modifier.weight(1f))
                TextButton({ vm.tune(when(section) {
                    0->f.copy(exams=emptySet(),paper="",levels=emptySet(),fields=emptySet(),file="")
                    1->f.copy(kinds=emptySet(),visual=false)
                    else->f.copy(file="")
                }) }) { Text("Alle",color=Iris) }
            }
            Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                when(section) {
                    0->{
                        Label("PRÜFUNGSBEZUG",Haze)
                        Chips(remember(bank) { bank.map { it.exam }.distinct().sorted() },f.exams) { vm.tune(f.copy(exams=it,paper="",file="")) }
                        if(f.exams.isEmpty() || "AP2" in f.exams) {
                            Label("SCHRIFTLICHE AP2",Haze)
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                for(paper in listOf("Digitales Geschäftsmodell","Kaufmännische Unterstützung"))
                                    Chip(paper,f.paper==paper) { vm.tune(f.copy(paper=if(f.paper==paper)"" else paper,file="")) }
                            }
                        }
                        Label("LERNFELDER",Haze)
                        Chips((1..12).toList(),f.fields,{ "LF $it" }) { vm.tune(f.copy(fields=it,file="")) }
                        Label("NIVEAU",Haze)
                        Chips(listOf(1,2,3),f.levels,{ listOf("Einstieg","Grundlagen","Anwendung")[it-1] }) { vm.tune(f.copy(levels=it,file="")) }
                    }
                    1->{
                        if(f.mode==Mode.CASE)Copy("Prüfungsfälle starten mit allen Teilaufgaben. Die Filter helfen bei der Auswahl.",size=13)
                        Toggle("Nur mit Schaubild",f.visual) { vm.tune(f.copy(visual=it)) }
                        Label("FRAGETYPEN",Haze)
                        Chips(Kind.entries,f.kinds,{ it.title }) { vm.tune(f.copy(kinds=it)) }
                    }
                    else->{
                        Ghost("Zufälliger Fall",G.DICE,trail=if(f.file.isBlank())"✓" else null) { vm.tune(f.copy(file=""));close() }
                        dossiers.entries.sortedByDescending { it.value.first().dossier!=null }.forEach { (k,rows)->
                            val first=rows.first()
                            val detail=if(first.dossier!=null)first.exam+" · "+first.tags.first()+" · "+rows.size+" Teilaufgaben"
                                else rows.roundSize(f.count).toString()+" Teilaufgaben"
                            Ghost(first.caseTitle+"\n"+detail,1,Flare,trail=if(f.file==k)"✓" else null) { vm.tune(f.copy(file=k));close() }
                        }
                    }
                }
            }
            Action("Fertig · $total Fragen",icon=5,click=close)
        }
    }
}

/** When the memory model plans the round's tasks again, in plain words. */
private fun soon(due:Long,now:Long):String {
    val minutes=(due-now)/60_000
    val days=Math.floorDiv(due,DAY)-Math.floorDiv(now,DAY)
    return when {
        minutes<=60->"gleich noch einmal"
        days<=0->"heute"
        days==1L->"morgen"
        days<=13->"in $days Tagen"
        days<=60->"in ${days/7} Wochen"
        else->"in ${days/30} Monaten"
    }
}

/** The end of a round: score, stars, the beads of every answer and when each task comes back. */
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
    val quick=r.label=="SCHNELLRUNDE"
    val calm=LocalCalm.current
    val mind=vm.mind
    val now=remember(mind) { System.currentTimeMillis() }
    val right=first.count { it==100 }
    val stars=when { total==0->0; right==total->3; right*4>=total*3->2; right*2>=total->1; else->0 }
    val count=remember { Animatable(if(calm)percent.toFloat() else 0f) }
    LaunchedEffect(percent) { if(!calm)count.animateTo(percent.toFloat(),tween(1100,easing=FastOutSlowInEasing)) }
    val returns=remember(mind,r.ids) {
        r.ids.take(total).mapNotNull { id->mind.byId[id]?.let { q->mind.brain.trace(q.family)?.due } }.groupingBy { soon(it,now) }.eachCount()
    }
    val streak=remember(first) { var best=0;var run=0;for(x in first){run=if(x==100)run+1 else 0;best=max(best,run)};best }
    val tone=if(exam)(if(percent>=50)Sea else Rose) else if(percent>=75)Sea else if(percent>=50)Honey else Rose
    Screen {
        Label(if(exam)"PRÜFUNGSPROBE  /  ${r.exam.uppercase()}" else (r.label.ifBlank { "QUIZ" })+"  /  AUSWERTUNG")
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(118.dp),contentAlignment=Alignment.Center) {
                val track=Haze.copy(.18f)
                Canvas(Modifier.fillMaxSize()) {
                    val stroke=9.dp.toPx()
                    val box=Size(size.width-stroke,size.height-stroke)
                    val corner=Offset(stroke/2,stroke/2)
                    drawArc(track,0f,360f,false,corner,box,style=Stroke(stroke))
                    val sweep=360f*count.value/100f
                    drawArc(tone.copy(.25f),-90f,sweep,false,corner,box,style=Stroke(stroke*2.2f,cap=StrokeCap.Round))
                    drawArc(Brush.sweepGradient(listOf(lerp(tone,Color.White,.3f),tone,lerp(tone,Color.White,.3f))),-90f,sweep,false,corner,box,
                        style=Stroke(stroke,cap=StrokeCap.Round))
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Text("${count.value.roundToInt()}",color=Milk,style=numerals,fontWeight=FontWeight.Black,fontSize=34.sp,lineHeight=36.sp)
                    Text(if(exam)"PUNKTE" else "PROZENT",color=Haze,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=9.sp,letterSpacing=1.sp)
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Title(if(exam)"$percent von 100 Punkten" else "$right von ${first.size} richtig",26)
                if(!exam)Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    for(i in 0 until 3) {
                        val pop=remember { Animatable(if(calm || i>=stars)1f else 0f) }
                        LaunchedEffect(stars) { if(!calm && i<stars)pop.animateTo(1f,tween(480,delayMillis=700+i*220,easing=EaseOutBack)) }
                        val on=i<stars
                        val gold=Honey
                        val dim=Haze.copy(.3f)
                        Canvas(Modifier.size(30.dp).graphicsLayer { scaleX=pop.value;scaleY=pop.value;rotationZ=(1f-pop.value)*-60f }) {
                            star(center,size.minDimension*.5f,if(on)gold else dim)
                        }
                    }
                }
                Copy(if(exam)"Note nach IHK-Schlüssel: ${grade(percent)}" else when(stars) {
                    3->"Makellos. Alles saß beim ersten Versuch."
                    2->"Stark. Die Lücken plant das Gedächtnismodell gezielt ein."
                    1->"Solide Basis. Wiederhole die unsicheren Aufgaben gleich noch einmal."
                    else->"Jeder Fehler zeigt dem Lernkern, was du brauchst. Gleich noch einmal üben lohnt sich."
                },Milk,13)
            }
        }
        if(!exam)WaveTrack(if(total==0)0f else 1f,signal=if(stars>=2)1 else 0,slots=total,marks=first,height=30.dp)
        else WaveTrack(percent/100f)
        if(exam) {
            Tile(tint=if(percent>=50)Sea.copy(.12f) else Rose.copy(.12f)) {
                Line { Copy("Note nach IHK-Schlüssel",modifier=Modifier.weight(1f)); Title(grade(percent),20,if(percent>=50)Sea else Rose) }
                Copy("${r.results.size} von $total Aufgaben bearbeitet. Unbearbeitete zählen mit null Punkten. Bestanden ab 50 Punkten.",size=13)
            }
        } else {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Stat("${(r.elapsed/1000/total.coerceAtLeast(1))} s","pro Frage",Iris,Modifier.weight(1f))
                Stat("$streak","beste Serie",Honey,Modifier.weight(1f))
                Stat("$percent %","Gesamtpunkte",tone,Modifier.weight(1f))
            }
            Copy("Offene Antworten zählen mit deiner Selbstbewertung.",size=12)
        }
        if(returns.isNotEmpty())Tile {
            Label("SO PLANT DEIN GEDÄCHTNISMODELL",Sea)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                for((label,n) in returns.entries.sortedBy { e->listOf("gleich noch einmal","heute","morgen").indexOf(e.key).let { if(it<0)9 else it } })
                    Pill("$n × $label",Sea)
            }
            Copy("Wiederholt wird kurz bevor du etwas vergessen würdest. So hält Wissen mit wenig Aufwand am längsten.",size=12)
        }
        if(repeats.isNotEmpty())Tile(tint=Iris.copy(.1f)) {
            Label("ZWEITER ANLAUF",Iris)
            Copy("${repeats.count { it==100 }} von ${repeats.size} Fehlern direkt nach der Erklärung gelöst. "+
                "Die Wiederholung festigt, zählt aber nicht als neuer Abruf. Das Gedächtnismodell plant sie später erneut ein.",Milk,13)
        }
        if(wrong.isNotEmpty())Action("Unsichere wiederholen · ${wrong.size}",!vm.busy,Sea) { vm.quiz(wrong) }
        if(quick)Action("Noch eine Schnellrunde",!vm.busy,Iris,23) {
            val plan=vm.quickPlan(System.currentTimeMillis())
            if(plan.isNotEmpty())vm.quick(plan.map { it.first.id })
        }
        val back=if(exam)"Zurück zum Quiz" else "Zum Quiz"
        if(wrong.isEmpty() && !quick)Action(back,!vm.busy,Sea) { vm.endQuiz() } else Ghost(back,G.BACK,ready=!vm.busy) { vm.endQuiz() }
        mind.target?.let { Copy("Nächster Lernfokus · ${it.topic}",Honey) }
        r.ids.take(total).forEachIndexed { i,id->
            val q=mind.byId[id] ?: return@forEachIndexed
            val result=r.results.getOrNull(i)
            val second=r.ids.drop(total).indexOf(id).takeIf { it>=0 }?.let { repeats.getOrNull(it) }
            Fold("${i+1}  ·  ${q.topic}",(if(result==null)"nicht bearbeitet" else "$result %")+
                (second?.let { "  →  $it %" } ?: "")+"   /   ${q.kind.title}") {
                Copy(q.prompt,Milk);q.exhibit?.let { FigurePreview(it) };Copy(actual(q),Sea);Copy(q.why)
            }
        }
    }
}
@Composable private fun Stat(value:String,label:String,tone:Color,modifier:Modifier) {
    val shape=RoundedCornerShape(18.dp)
    Column(modifier.clip(shape).background(GlassFill).border(1.dp,tone.copy(.35f),shape).padding(horizontal=12.dp,vertical=10.dp),
        verticalArrangement=Arrangement.spacedBy(2.dp)) {
        BasicText(value,style=TextStyle(color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=18.sp,fontFeatureSettings="tnum"),maxLines=1,
            autoSize=TextAutoSize.StepBased(11.sp,18.sp,.5.sp))
        Text(label,color=Haze,fontSize=11.sp,fontFamily=Grotesk,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/** The round play key of the quick round: a different shape from the wide start keys, so the two never compete. */
@Composable private fun PlayDisk(ready:Boolean,start:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val pushed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val press by animateFloatAsState(if(pushed && ready)1f else 0f,if(calm)snap() else spring(.5f,1100f),label="Los")
    val breathe by (if(calm || !ready)remember { mutableFloatStateOf(0f) } else drift(2400))
    val sound=LocalSound.current
    val face=if(ready)Iris else Haze.copy(.25f)
    val edge=if(ready)lerp(Iris,Color.Black,.45f) else Haze.copy(.12f)
    val halo=Iris
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(74.dp).testTag("quick")
            .clearAndSetSemantics { contentDescription="Schnellrunde starten";role=Role.Button;if(!ready)disabled() }
            .clickable(source,null,enabled=ready) { sound.cue(Cue.START);start() }
            .drawBehind {
                val d=5.dp.toPx()
                val r=(size.minDimension-d)/2
                val c=Offset(size.width/2,r)
                if(ready)drawCircle(halo.copy(.22f+.12f*sin(breathe*6.283f)),r*1.32f,c+Offset(0f,d*.6f))
                drawCircle(edge,r,c+Offset(0f,d))
                val top=c+Offset(0f,d*press)
                drawCircle(Brush.verticalGradient(listOf(lerp(face,Color.White,if(ready).28f else 0f),face),top.y-r,top.y+r),r,top)
                drawCircle(Color.White.copy(if(ready).32f else .06f),r-1.5.dp.toPx(),top,style=Stroke(1.dp.toPx()))
            },contentAlignment=Alignment.TopCenter) {
            Box(Modifier.padding(top=((74-5)/2-14).dp).graphicsLayer { translationY=press*5.dp.toPx() }) {
                Glyph(23,if(ready)Ink else Haze,Modifier.size(28.dp))
            }
        }
        Text("LOS",color=if(ready)Iris else Haze,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=11.sp,letterSpacing=1.4.sp)
    }
}
