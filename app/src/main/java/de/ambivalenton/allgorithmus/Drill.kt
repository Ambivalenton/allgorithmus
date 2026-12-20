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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
    val arcade=f.games==Games.ONLY && f.mode!=Mode.CASE
    val startLabel=if(arcade)"Minispiele starten · ${minOf(f.count,GAME_ROUND)}"
        else if(f.mode!=Mode.CASE)"Quiz starten · ${minOf(f.count,total)}"+if(f.games==Games.MIXED)" + "+counted(maxOf(1,minOf(f.count,total)/4),"Spiel","Spiele") else ""
        else dossiers[f.file]?.let { "Fallakte starten · ${it.roundSize(f.count)}" } ?: "Fallakte starten"
    var sheet by rememberSaveable { mutableIntStateOf(-1) }
    var order by rememberSaveable { mutableStateOf(Order.NEED) }
    var opened by rememberSaveable { mutableStateOf("") }
    // One screen, no scrolling: the quick round on top, then the own round in three rows, the filters as four keys.
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp).padding(top=8.dp,bottom=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Title("Was trainierst du heute?",if(tight)20 else 24,modifier=Modifier.weight(1f))
            Knob(20,"Auswahl zurücksetzen") { vm.tune(f.reset()) }
            Knob(2,"Lernprofil und Pakete",Iris) { vm.profilePage=0;lab() }
        }
        // The middle gives way first when the text is large: descriptions, then the details of the quick round, then
        // the height of the rows. The filter keys and the start key always keep their full size.
        Squeeze(6,Modifier.weight(1f).fillMaxWidth().clipToBounds()) { level->
          Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            QuickCard(quick,due,f.pace,!vm.busy,compact=level>=2,minimal=level>=4) { vm.quick(quick.map { it.first.id }) }
            if(!tight && level<1)Label("Eigene Runde",Haze)
            ModeGrid(f.mode,modes,slim=level>=5) { m-> vm.tune(f.copy(mode=m,focus=null,file="")) }
            val focus=f.focus?.label ?: f.topics.takeIf { it.isNotEmpty() }?.joinToString()
            if(!tight && level<1)AnimatedContent(f.mode to focus,transitionSpec={ fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },label="Spielart") { (mode,aim)->
                Text(when {
                    aim!=null->"Lernfokus · $aim"
                    mode==Mode.ADAPT->if(mind.advancedPercent==0)"Fälliges zuerst, jede zehnte Frage neu."
                        else "AP1 und AP2: Fälliges zuerst, jede zehnte Frage neu."
                    mode==Mode.RANDOM->"Zufällige Aufgaben aus deiner Auswahl, gut gemischt."
                    mode==Mode.MARKS->"Deine gemerkten Fragen, gemerkt per Lesezeichen."
                    mode==Mode.ERRORS->"Aufgaben, die zuletzt noch nicht saßen."
                    mode==Mode.OWN->"Deine aktivierten Fragenpakete."
                    else->"Prüfungsfälle mit gemeinsamen Unterlagen."
                },color=if(aim!=null)Flare else Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
            Settings(f,if(level>=5)28.dp else if(tight || level>=3)32.dp else 36.dp,vm::tune)
          }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            val picked=f.subjects.size+f.modules.size+f.topics.size+(if(f.focus!=null)1 else 0)
            FilterKey("Fächer",11,picked>0,Color(0xff3fd6c0),Modifier.weight(1f)) { sheet=3 }
            FilterKey("Prüfung",17,f.exams.isNotEmpty() || f.paper.isNotBlank() || f.fields.isNotEmpty() || f.levels.isNotEmpty(),Color(0xffffc84a),Modifier.weight(1f)) { sheet=0 }
            FilterKey("Typen",1,f.kinds.isNotEmpty() || f.visual || vm.state.meta.certainty,Color(0xffae78ff),Modifier.weight(1f)) { sheet=1 }
            if(f.mode==Mode.CASE)FilterKey("Fall",34,f.file.isNotBlank(),Color(0xffff6f86),Modifier.weight(1f)) { sheet=2 }
            else FilterKey("Probe",G.TIME,false,Color(0xffff6f86),Modifier.weight(1f)) { sheet=4 }
            FilterKey("Spiele",G.MOON,f.games!=Games.OFF,Color(0xff4f8dff),Modifier.weight(1f)) { sheet=5 }
        }
        AnimatedVisibility(total==0 && !arcade) { Copy("Keine Treffer · Auswahl ändern",Honey,14) }
        Action(startLabel,(total>0 || arcade) && !vm.busy,Sea) { vm.quiz() }
    }
    if(sheet>=0)FilterSheet(vm,sheet,dossiers,total,tree,counts,order,opened,{ order=it },{ opened=it }) { sheet=-1 }
}

/**
 * A key that opens one group of filters, as a liquid drop. Without a filter it rests colourless; once something in
 * it is chosen it takes on its own colour, so a glance shows where the round is narrowed.
 */
@Composable private fun FilterKey(label:String,glyph:Int,active:Boolean,tint:Color,modifier:Modifier=Modifier,click:()->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val lit by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.7f,200f),label="Filterfarbe")
    val vivid=remember(tint) { nebulaOf(tint) }
    val grey=remember { List(4) { i-> listOf(Color(0xff7d8396),Color(0xff9aa0b2),Color(0xff676c7c),Color(0xff8d92a3))[i] } }
    val colors=List(4) { lerp(grey[it],vivid[it],lit) }
    val liquid=rememberLiquid()
    val source=remember { MutableInteractionSource() }
    Column(modifier.fillMaxHeight().heightIn(min=56.dp).springy(source).jelly(liquid)
        .clickable(source,null,role=Role.Button) { fx.cue(Cue.TAP);click() }.semantics { contentDescription=label+if(active)", gefiltert" else "" }
        .liquidTouch(liquid)
        .nebula(colors,true,.3f+.65f*lit,veil=.12f,amp=1.3.dp,corner=16.dp,glow=active,seed=seedOf(label),liquid=liquid)
        .padding(vertical=7.dp,horizontal=3.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp,Alignment.CenterVertically)) {
        Glyph(glyph,NebulaInk.copy(.75f+.25f*lit),Modifier.size(19.dp))
        BasicText(label,style=TextStyle(color=NebulaInk.copy(.82f+.18f*lit),fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=12.sp,shadow=NebulaShadow),
            maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(7.sp,12.sp,.25.sp))
    }
}

private val sheetNames=listOf("Prüfung und Niveau","Fragetypen","Fallakte","Fächer und Themen","Prüfungsprobe","Minispiele")

/**
 * The quick round: one tap, seven questions chosen by the learning model. The dots preview the round in order,
 * coloured like the seals in the game.
 */
@Composable private fun QuickCard(plan:List<Pair<Exercise,Motive>>,due:Int,pace:Pace,ready:Boolean,compact:Boolean=false,minimal:Boolean=false,start:()->Unit) {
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
    // On short screens the bar alone tells the mix, so the quiz settings and the start button keep their room.
    val tight=compact || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    Column(Modifier.fillMaxWidth().clip(shape).background(Panel.copy(.82f)).border(1.dp,Milk.copy(.1f),shape)
        .padding(if(tight)12.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(if(tight)8.dp else 10.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Label("Blitzrunde",Iris)
                Title(title,if(minimal)17 else 20)
                if(!minimal)Copy(listOfNotNull(counted(plan.size,"Frage","Fragen"),"ca. $minutes Min",
                    if(pace!=Pace.OFF)"Zeit ${pace.title.lowercase()}" else null,if(due>0)"$due fällig" else null).joinToString(" · "),size=13)
            }
            PlayDisk(ready && plan.isNotEmpty(),start)
        }
        if(plan.isNotEmpty() && !minimal) {
            // The round in order as one quiet bar: each question a segment in the colour of why it was chosen.
            Row(Modifier.fillMaxWidth().height(6.dp).semantics { contentDescription=plan.joinToString { it.second.title } },
                horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                plan.forEachIndexed { i,(_,motive)->
                    val grow=remember { Animatable(if(calm)1f else 0f) }
                    LaunchedEffect(Unit) { if(!calm)grow.animateTo(1f,tween(320,delayMillis=60+i*50,easing=FastOutSlowInEasing)) }
                    Box(Modifier.weight(1f).fillMaxHeight().graphicsLayer { scaleX=grow.value;transformOrigin=TransformOrigin(0f,.5f) }
                        .background(motiveTone(motive),CircleShape))
                }
            }
            if(!tight)FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                for(m in Motive.entries) {
                    val n=plan.count { it.second==m }
                    if(n==0)continue
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        Box(Modifier.size(7.dp).background(motiveTone(m),CircleShape))
                        Text("$n × ${m.title}",color=Milk,fontSize=12.sp,fontFamily=Prose,fontWeight=FontWeight.Medium)
                    }
                }
            }
            if(focus.isNotEmpty() && !tight)Text("Zielt auf: "+focus.joinToString(" · "),color=Haze,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        } else if(!minimal)Copy("Sobald der Katalog geladen ist, stellt der Lernkern hier deine Runde zusammen.",size=13)
    }
}

/** The six ways to put a round together, as a grid of three by two: all visible, nothing to scroll sideways. */
@Composable private fun ModeGrid(active:Mode,counts:Map<Mode,Int>,slim:Boolean=false,pick:(Mode)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        for(row in Mode.entries.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(m in row)Cartridge(m,m==active,counts[m] ?: 0,Modifier.weight(1f),slim) { pick(m) }
        }
    }
}
@Composable private fun Cartridge(m:Mode,on:Boolean,count:Int,modifier:Modifier=Modifier,slim:Boolean=false,click:()->Unit) {
    val fx=LocalSound.current
    val tone=modeTone(m)
    val source=remember { MutableInteractionSource() }
    Row(modifier.heightIn(min=if(slim)40.dp else 52.dp).springy(source).choice(on,tone,16.dp,m.ordinal*13+7)
        .clickable(source,null,role=Role.Tab) { fx.cue(Cue.TAP);click() }
        .semantics(mergeDescendants=true) { selected=on;contentDescription="${m.label}, $count" }
        .padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        Glyph(modeGlyphs.getValue(m),if(on)NebulaInk else lerp(tone,Color.White,.25f),Modifier.size(18.dp))
        Column {
            BasicText(m.label,style=TextStyle(color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=14.sp,shadow=NebulaShadow),maxLines=1,
                softWrap=false,autoSize=TextAutoSize.StepBased(6.sp,14.sp,.25.sp))
            if(!slim)Text("$count",color=NebulaInk.copy(.72f),style=numerals,fontSize=11.sp,maxLines=1)
        }
    }
}

/** Count, clock and answer form: the three choices that shape a round the most, one row each. */
@Composable private fun Settings(f:Filter,h:Dp,tune:(Filter)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Setting("Fragen") { Segments(listOf(5,10,15,20,30,50),f.count,{ it.toString() },Iris,h) { tune(f.copy(count=it)) } }
        Setting("Zeit") { Segments(Pace.entries,f.pace,{ it.title },Honey,h) { tune(f.copy(pace=it)) } }
        Setting("Antwort") { Segments(listOf(false,true),f.recall,{ if(it)"Freitext" else "Auswahl" },Sea,h) { tune(f.copy(recall=it)) } }
    }
}
@Composable private fun Setting(label:String,body:@Composable ()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        BasicText(label,Modifier.width(62.dp),TextStyle(color=Haze,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp),
            maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(8.sp,13.sp,.25.sp))
        Box(Modifier.weight(1f)) { body() }
    }
}
/** A segmented choice with a sliding, springy indicator. */
@Composable internal fun <T> Segments(items:List<T>,chosen:T,name:(T)->String,tone:Color,height:Dp=40.dp,pick:(T)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val shape=RoundedCornerShape(15.dp)
    val index=items.indexOf(chosen).coerceAtLeast(0)
    val slide by animateFloatAsState(index.toFloat(),if(calm)snap() else spring(.62f,520f),label="Segment")
    // The chosen value is a drop of nebula that slides along a quiet groove.
    val colors=remember(tone) { nebulaOf(tone) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).clip(shape).background(Haze.copy(.10f)).selectableGroup()) {
        val w=maxWidth/items.size
        Box(Modifier.offset { IntOffset((w.toPx()*slide).roundToInt(),0) }.width(w).fillMaxHeight().padding(3.dp)
            .nebula(colors,true,.95f,amp=1.3.dp,corner=13.dp,glow=false,seed=items.size*11))
        Row(Modifier.fillMaxSize()) {
            items.forEachIndexed { i,item->
                val on=i==index
                val ink by animateColorAsState(if(on)NebulaInk else Milk,tween(if(calm)0 else 160),label="Segmentfarbe")
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                    .selectable(on,role=Role.RadioButton) { if(!on){fx.cue(Cue.TAP);pick(item)} },contentAlignment=Alignment.Center) {
                    BasicText(name(item),Modifier.padding(horizontal=4.dp),TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp),
                        maxLines=1,autoSize=TextAutoSize.StepBased(8.sp,13.sp,.5.sp))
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
                Label("Fächer und Themen",Haze)
                Text(when {
                    picked==0->"Alle ${tree.size} Fächer"
                    else->listOfNotNull(f.subjects.size.takeIf { it>0 }?.let { if(it==1)"1 Fach" else "$it Fächer" },
                        f.modules.size.takeIf { it>0 }?.let { counted(it,"Modul","Module") }).joinToString(" + ")+" gewählt"
                },color=Milk,fontSize=13.sp,fontFamily=Prose)
            }
            if(picked>0)TextButton({ fx.cue(Cue.TAP);tune(f.copy(subjects=emptySet(),modules=emptySet(),file="")) }) { Text("Alle",color=Iris) }
            val shape=RoundedCornerShape(14.dp)
            Row(Modifier.clip(shape).background(GlassFill).border(1.dp,Hairline,shape)
                .clickable(role=Role.Button) { fx.cue(Cue.TAP);setOrder(Order.entries[(order.ordinal+1)%Order.entries.size]) }
                .semantics { contentDescription="Sortierung: ${order.title}" }
                .padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(27,Iris,Modifier.size(16.dp))
                AnimatedContent(order,transitionSpec={ (slideInVertically { -it }+fadeIn()).togetherWith(slideOutVertically { it }+fadeOut()) },
                    label="Sortierung") { Text(it.title,color=Milk,fontSize=13.sp,fontFamily=Prose,fontWeight=FontWeight.SemiBold) }
            }
        }
        for(b in sorted)key(b.subject) {
            BranchRow(b,counts,f,opened==b.subject,order,{ open(if(opened==b.subject)"" else b.subject) },tune)
        }
    }
}

@Composable private fun BranchRow(b:Branch,counts:Map<String,Int>,f:Filter,open:Boolean,order:Order,expand:()->Unit,tune:(Filter)->Unit) {
    val fx=LocalSound.current
    val tone=subjectTone(b.subject)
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
            Orb(b.subject,b.index,b.mastery,Modifier.size(46.dp))
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Title(b.subject,16)
                Text(counted(b.modules.size,"Modul","Module")+" · "+counted(count,"Frage","Fragen"),color=Haze,fontSize=12.sp,fontFamily=Prose,maxLines=1,overflow=TextOverflow.Ellipsis)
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
            Text("LF",color=tone,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=8.sp,lineHeight=9.sp)
            Text("${leaf.field}",color=Milk,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp,lineHeight=15.sp)
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(leaf.title,color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,maxLines=2)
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
@Composable private fun Orb(subject:String,index:Int,m:Mastery,modifier:Modifier) {
    val tone=subjectColor(subject)
    val ring=subjectTone(subject)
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
    val pop by animateFloatAsState(if(on)1f else 0f,if(calm)snap() else spring(.42f,520f),label="Chip")
    val source=remember { MutableInteractionSource() }
    Row(Modifier.graphicsLayer { val s=1f+.06f*sin(pop*PI.toFloat());scaleX=s;scaleY=s }.springy(source)
        .choice(on,tone,16.dp,seedOf(text))
        .toggleable(on,source,null,role=Role.Checkbox) { fx.cue(Cue.TAP);click() }
        .heightIn(min=40.dp).padding(horizontal=14.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        if(on)Glyph(5,NebulaInk,Modifier.size(14.dp))
        Text(text,color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,style=TextStyle(shadow=NebulaShadow))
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

@Composable private fun FilterSheet(vm:Cabin,section:Int,dossiers:Map<String,List<Exercise>>,total:Int,tree:List<Branch>,counts:Map<String,Int>,
                                    order:Order,opened:String,setOrder:(Order)->Unit,open:(String)->Unit,close:()->Unit) {
    val f=vm.filter
    val bank=vm.mind.bank
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Line {
                Title(sheetNames[section],22,modifier=Modifier.weight(1f))
                if(section<4)TextButton({ vm.tune(when(section) {
                    0->f.copy(exams=emptySet(),paper="",levels=emptySet(),fields=emptySet(),file="")
                    1->f.copy(kinds=emptySet(),visual=false)
                    3->f.copy(subjects=emptySet(),modules=emptySet(),topics=emptySet(),focus=null,file="")
                    else->f.copy(file="")
                }) }) { Text("Alle",color=Iris) }
            }
            Column(Modifier.weight(1f,fill=false).nestedScroll(SheetGuard).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                when(section) {
                    0->{
                        Label("Prüfungsbezug",Haze)
                        Chips(remember(bank) { bank.map { it.exam }.distinct().sorted() },f.exams) { vm.tune(f.copy(exams=it,paper="",file="")) }
                        if(f.exams.isEmpty() || "AP2" in f.exams) {
                            Label("Schriftliche AP2",Haze)
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                for(paper in listOf("Digitales Geschäftsmodell","Kaufmännische Unterstützung"))
                                    Chip(paper,f.paper==paper) { vm.tune(f.copy(paper=if(f.paper==paper)"" else paper,file="")) }
                            }
                        }
                        Label("Lernfelder",Haze)
                        Chips((1..12).toList(),f.fields,{ "LF $it" }) { vm.tune(f.copy(fields=it,file="")) }
                        Label("Niveau",Haze)
                        Chips((1..LevelNames.size).toList(),f.levels,{ LevelNames[it-1] }) { vm.tune(f.copy(levels=it,file="")) }
                    }
                    1->{
                        if(f.mode==Mode.CASE)Copy("Prüfungsfälle starten mit allen Teilaufgaben. Die Filter helfen bei der Auswahl.",size=13)
                        Toggle("Nur mit Schaubild",f.visual) { vm.tune(f.copy(visual=it)) }
                        Label("Fragetypen",Haze)
                        Chips(Kind.entries,f.kinds,{ it.title }) { vm.tune(f.copy(kinds=it)) }
                        Toggle("Gewissheit angeben",vm.state.meta.certainty,"Vor dem Prüfen sagen, wie sicher du bist") { on-> vm.meta { it.copy(certainty=on) } }
                    }
                    3->{
                        val focus=f.focus?.label ?: f.topics.takeIf { it.isNotEmpty() }?.joinToString()
                        if(focus!=null)Ghost("Lernfokus · $focus",6,Flare,trail="Lösen") { vm.tune(f.copy(focus=null,topics=emptySet())) }
                        Atlas(tree,counts,f,order,opened,setOrder,open,vm::tune)
                    }
                    4->{
                        Copy("Echte Dauer, kein Spiel, Note nach IHK-Schlüssel. Ohne Tipps und Gewissheit; unbearbeitete Aufgaben zählen null Punkte.",size=13)
                        for(area in Rehearsal.entries) {
                            val shape=RoundedCornerShape(18.dp)
                            Line(Modifier.clip(shape).background(Panel.copy(.6f)).border(1.dp,Milk.copy(.08f),shape)
                                .clickable(enabled=!vm.busy,role=Role.Button) { close();vm.rehearse(area) }
                                .testTag("rehearsal-${area.name}").padding(12.dp)) {
                                Glyph(G.TIME,Volt)
                                Column(Modifier.weight(1f)) {
                                    Title(area.title,15)
                                    Copy("${area.minutes} Minuten · ${area.count} Aufgaben · ${area.text}",size=12)
                                }
                                Glyph(3,Haze)
                            }
                        }
                    }
                    5->{
                        Copy("Die Minispiele der Mondlandungen auch im Quiz: Rechnen, Netze, Formeln, Reihenfolgen und Begriffe, passend zu den gewählten Fächern. Sie zählen nur für die Runde, nicht fürs Lernprofil.",size=13)
                        for(g in Games.entries) {
                            val text=when(g) {
                                Games.OFF->"Nur Fragen"
                                Games.MIXED->"Nach etwa jeder vierten Frage ein Zwischenspiel"
                                Games.ONLY->"Eine Runde mit bis zu $GAME_ROUND Minispielen, von leicht bis schwer"
                            }
                            Ghost(g.title+"\n"+text,if(g==Games.OFF)G.CARDS else G.MOON,if(g==Games.OFF)Iris else Flare,
                                modifier=Modifier.testTag("games-${g.name}"),trail=if(f.games==g)"✓" else null) { vm.tune(f.copy(games=g));close() }
                        }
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
            if(section<4)Action("Fertig · "+counted(total,"Frage","Fragen"),icon=5,click=close)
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
    if(r.ids.isEmpty()) { GameSummary(vm,r);return }
    // Scores count the first attempt. Repeats at the end of the round are shown separately.
    // Everything fits one screen: verdict, a few figures, one dot per question and the next step. Details open in a sheet.
    val total=r.planned
    val first=r.results.take(total)
    val points=first.sum()
    val percent=if(total==0)0 else points/total
    val repeats=r.results.drop(total)
    val wrong=r.ids.take(total).filterIndexed { i,id->(first.getOrNull(i) ?: 100)<100 &&
        r.ids.drop(total).indexOf(id).let { k->k<0 || (repeats.getOrNull(k) ?: 0)<100 } }.distinct()
    val exam=r.exam.isNotBlank()
    val quick=r.label.equals("Blitzrunde",ignoreCase=true) || r.label.equals("Schnellrunde",ignoreCase=true)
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
    var shown by remember { mutableStateOf(-1) }
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Label(if(exam)"Prüfungsprobe · ${r.exam}" else (r.label.ifBlank { "Quiz" })+" · Auswertung")
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(96.dp),contentAlignment=Alignment.Center) {
                val track=Haze.copy(.18f)
                Canvas(Modifier.fillMaxSize()) {
                    val stroke=8.dp.toPx()
                    val box=Size(size.width-stroke,size.height-stroke)
                    val corner=Offset(stroke/2,stroke/2)
                    drawArc(track,0f,360f,false,corner,box,style=Stroke(stroke))
                    drawArc(tone,-90f,360f*count.value/100f,false,corner,box,style=Stroke(stroke,cap=StrokeCap.Round))
                }
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Text("${count.value.roundToInt()}",color=Milk,style=numerals,fontWeight=FontWeight.Black,fontSize=28.sp,lineHeight=30.sp)
                    Text(if(exam)"Punkte" else "Prozent",color=Haze,fontWeight=FontWeight.SemiBold,fontSize=11.sp)
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Title(if(exam)"$percent von 100 Punkten" else "$right von ${first.size} richtig",24)
                if(!exam)Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    for(i in 0 until 3) {
                        val pop=remember { Animatable(if(calm || i>=stars)1f else 0f) }
                        LaunchedEffect(stars) { if(!calm && i<stars)pop.animateTo(1f,tween(480,delayMillis=700+i*220,easing=EaseOutBack)) }
                        val fill=if(i<stars)Honey else Haze.copy(.3f)
                        Canvas(Modifier.size(24.dp).graphicsLayer { scaleX=pop.value;scaleY=pop.value;rotationZ=(1f-pop.value)*-60f }) {
                            star(center,size.minDimension*.5f,fill)
                        }
                    }
                }
                Copy(if(exam)"Note nach IHK-Schlüssel: ${grade(percent)}. Bestanden ab 50 Punkten." else when(stars) {
                    3->"Makellos. Alles saß beim ersten Versuch."
                    2->"Stark. Die Lücken plant das Gedächtnismodell gezielt ein."
                    1->"Solide Basis. Wiederhole die unsicheren Aufgaben gleich."
                    else->"Jeder Fehler zeigt dem Lernkern, was du brauchst."
                },Milk,13)
            }
        }
        if(exam)Copy("${r.results.size} von $total Aufgaben bearbeitet. Unbearbeitete zählen mit null Punkten.",size=12)
        else Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Stat("${(r.elapsed/1000/total.coerceAtLeast(1))} s","pro Frage",Modifier.weight(1f))
            Stat("$streak","beste Serie",Modifier.weight(1f))
            Stat("$percent %","Gesamtpunkte",Modifier.weight(1f))
        }
        // One dot per question, coloured by the first attempt. A tap opens the question with its solution.
        Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Text("Aufgaben · antippen für die Lösung",color=Haze,fontFamily=Prose,fontSize=12.sp)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                r.ids.take(total).forEachIndexed { i,id->
                    val result=r.results.getOrNull(i)
                    val c=when { result==null->Haze.copy(.5f); result==100->Sea; result>=50->Honey; else->Rose }
                    val q=mind.byId[id]
                    Box(Modifier.size(32.dp).clip(CircleShape).background(c.copy(.16f)).border(1.dp,c.copy(.6f),CircleShape)
                        .clickable(enabled=q!=null) { shown=i }
                        .semantics { contentDescription="Aufgabe ${i+1}: "+(if(result==null)"nicht bearbeitet" else "$result Prozent") },
                        contentAlignment=Alignment.Center) {
                        Text("${i+1}",color=Milk,style=numerals,fontWeight=FontWeight.Bold,fontSize=12.sp)
                    }
                }
            }
        }
        if(returns.isNotEmpty())Copy("Gedächtnismodell: "+returns.entries
            .sortedBy { e->listOf("gleich noch einmal","heute","morgen").indexOf(e.key).let { if(it<0)9 else it } }
            .joinToString(" · ") { (label,n)->"$n × $label" },size=13)
        if(repeats.isNotEmpty())Line {
            Text("Zweiter Anlauf",color=Iris,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            Copy("${repeats.count { it==100 }} von ${repeats.size} nach der Erklärung gelöst",size=13,modifier=Modifier.weight(1f))
        }
        if(r.breaks.isNotEmpty())Line {
            Text("Zwischenspiele",color=Flare,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
            Copy("${r.won} von ${r.breaks.size} geschafft",size=13,modifier=Modifier.weight(1f))
        }
        Spacer(Modifier.weight(1f))
        mind.target?.let { Copy("Nächster Lernfokus · ${it.topic}",Honey,13) }
        if(wrong.isNotEmpty())Action("Unsichere wiederholen · ${wrong.size}",!vm.busy,Sea) { vm.quiz(wrong) }
        if(quick)Action("Noch eine Blitzrunde",!vm.busy,Iris,23) {
            val plan=vm.quickPlan(System.currentTimeMillis())
            if(plan.isNotEmpty())vm.quick(plan.map { it.first.id })
        }
        val back=if(exam)"Zurück zum Quiz" else "Zum Quiz"
        if(wrong.isEmpty() && !quick)Action(back,!vm.busy,Sea) { vm.endQuiz() } else Ghost(back,G.BACK,ready=!vm.busy) { vm.endQuiz() }
    }
    if(shown>=0)r.ids.getOrNull(shown)?.let { mind.byId[it] }?.let { q->
        val result=r.results.getOrNull(shown)
        val second=r.ids.drop(total).indexOf(q.id).takeIf { it>=0 }?.let { repeats.getOrNull(it) }
        ModalBottomSheet(onDismissRequest={ shown=-1 },containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
            Column(Modifier.fillMaxWidth().nestedScroll(SheetGuard).verticalScroll(rememberScrollState()).padding(horizontal=20.dp).padding(bottom=22.dp),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Title("Aufgabe ${shown+1} · ${q.topic}",20)
                Text((if(result==null)"nicht bearbeitet" else "$result %")+(second?.let { " → $it %" } ?: "")+" · ${q.kind.title}",
                    color=Haze,fontFamily=Prose,fontSize=12.sp)
                Copy(q.prompt,Milk);q.exhibit?.let { FigurePreview(it) };Copy(actual(q),Sea);Copy(q.why)
            }
        }
    }
}
/** The end of a round of mini games: how many were won, then another round or back. */
@Composable private fun GameSummary(vm:Cabin,r:Round) {
    val n=r.breaks.size
    val tone=if(r.won*4>=n*3)Sea else if(r.won*2>=n)Honey else Rose
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Label("Minispiele · Auswertung")
        Title("${r.won} von $n geschafft",28,tone)
        Copy(when {
            r.won==n->"Alles gelöst. Die nächste Runde beginnt wieder leicht und wird schwerer."
            r.won*2>=n->"Gut dabei. Die schweren Stufen am Ende erlauben weniger Fehler."
            else->"Schau dir die Lösungswege nach jeder Aufgabe genau an, dann klappt die nächste Runde besser."
        },Milk,14)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            r.games.take(n).forEachIndexed { i,code->
                val game=MoonGame.entries.firstOrNull { it.name==code.substringBefore(':') }
                Pill(game?.title ?: code,if(i<r.played)Iris else Haze)
            }
        }
        Spacer(Modifier.weight(1f))
        Action("Noch eine Runde Minispiele",!vm.busy,Flare,23) { vm.quiz() }
        Ghost("Zum Quiz",G.BACK,ready=!vm.busy) { vm.endQuiz() }
    }
}
@Composable private fun Stat(value:String,label:String,modifier:Modifier) {
    val shape=RoundedCornerShape(16.dp)
    Column(modifier.clip(shape).background(Panel.copy(.72f)).border(1.dp,Haze.copy(.18f),shape).padding(horizontal=12.dp,vertical=8.dp),
        verticalArrangement=Arrangement.spacedBy(1.dp)) {
        BasicText(value,style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=17.sp,fontFeatureSettings="tnum"),maxLines=1,
            autoSize=TextAutoSize.StepBased(11.sp,17.sp,.5.sp))
        Text(label,color=Haze,fontSize=11.sp,fontFamily=Prose,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/**
 * The round start key of the lightning round: a drop of nebula with a big lightning bolt and "starten" bent along the
 * lower rim. Bolt and word sit inside the drop, so they wobble and slosh with it. A different shape from the wide
 * start keys, so the two never compete.
 */
@Composable private fun PlayDisk(ready:Boolean,start:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val pushed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val slosh=rememberSlosh(pushed && ready,calm)
    val liquid=rememberLiquid()
    val sound=LocalSound.current
    val ink=if(ready)NebulaInk else NebulaInk.copy(.6f)
    val measurer=androidx.compose.ui.text.rememberTextMeasurer()
    val word=TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=12.sp,letterSpacing=1.2.sp,shadow=NebulaShadow)
    val bolt=remember { Path().apply { moveTo(13.5f,1.5f);lineTo(4f,13.5f);lineTo(11f,13.5f);lineTo(9.5f,22.5f);lineTo(20f,9.5f);lineTo(13f,9.5f);close() } }
    Box(Modifier.size(88.dp).testTag("quick").springy(source,ready).jelly(liquid)
        .clickable(source,null,enabled=ready) { sound.cue(Cue.START);start() }
        .clearAndSetSemantics { contentDescription="Blitzrunde starten";role=Role.Button;if(!ready)disabled() }
        .liquidTouch(liquid,ready)
        .nebula(Sky,ready,1f,amp=2.6.dp,corner=44.dp,seed=41,liquid=liquid) { slosh.value }
        .drawBehind {
            // The bolt, a little above the middle, with a soft dark shadow so it reads on every cloud.
            val k=size.minDimension*.42f/24f
            val left=size.width/2-12f*k
            val top=size.height*.42f-12f*k
            val drop=2.dp.toPx()
            withTransform({ translate(left,top+drop);scale(k,k,Offset.Zero) }) { drawPath(bolt,Color.Black.copy(.35f)) }
            withTransform({ translate(left,top);scale(k,k,Offset.Zero) }) {
                drawPath(bolt,ink)
                drawPath(bolt,Color.White.copy(.5f),style=Stroke(.8f,join=StrokeJoin.Round))
            }
            // "starten" follows the curve of the lower rim.
            arcText(measurer,"starten",word,size.minDimension/2*.7f,false)
        })
}

/** Number with the matching singular or plural noun, e.g. "1 Frage" and "3 Fragen". */
private fun counted(n:Int,one:String,many:String)="$n "+if(n==1)one else many
