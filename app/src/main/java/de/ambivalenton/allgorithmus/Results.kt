@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Everything the results show, worked out once per state of the memory and off the main thread. */
class Report internal constructor(val mind:Mind,val goals:Goals,val at:Long,val outlook:List<Outlook>,val mastery:Mastery,val due:Int,
    val gaps:List<Gap>,val terms:List<Concept>,val light:Map<String,Float>,internal val clusters:List<Cluster>)
internal fun Mind.report(now:Long,goals:Goals):Report {
    val terms=concepts(bank)
    val light=terms.associate { it.family to (brain.trace(it.family)?.recall(now) ?: 0.0).toFloat() }
    val memory=atlas(now)
    val known=memory.associate { it.subject to it.mastery }
    val clusters=terms.groupBy { it.subject }.map { (subject,rows)->
        Cluster(subject,FloatArray(rows.size) { light[rows[it].family] ?: 0f },known[subject] ?: Mastery(),rows.map { it.family }) }.byNeed()
    return Report(this,goals,now,outlook(now,goals),memory.fold(Mastery()) { a,b->a+b.mastery },dueCount(now),
        gaps.filter { it.group=="topic" || it.group=="subject" }.take(3),terms,light,clusters)
}
/** The current report, or the one before it for the moment the new one takes. */
@Composable internal fun rememberReport(vm:Cabin):Report? {
    LaunchedEffect(vm.mind,vm.goals) { vm.takeStock() }
    return vm.report
}

private val tabs=listOf("Prüfung","Gedächtnis","Statistiken","Reisen")
/**
 * What the learner has reached: exam, memory, statistics and journeys side by side.
 */
@Composable fun Results(vm:Cabin,lab:()->Unit) {
    val report=rememberReport(vm)
    val calm=LocalCalm.current
    val tight=LocalConfiguration.current.screenHeightDp<720
    var part by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp).padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Title("Ergebnisse",if(tight)20 else 24,modifier=Modifier.weight(1f))
            GalaxyKnob(vm)
            Knob(17,"Bordcomputer") { vm.profilePage=0;lab() }
        }
        Box(Modifier.rise(0)) { Segments(tabs.indices.toList(),part,{ tabs[it] },Iris,44.dp) { part=it } }
        AnimatedContent(part,Modifier.weight(1f).fillMaxWidth().rise(1),label="Ergebnisse",
            transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) }) { page->
            // The statistics are long: they only build what can be seen.
            if(page==2)Statistics(vm,Modifier.fillMaxSize()) else Column(Modifier.fillMaxSize().softScroll(rememberScrollState()).padding(bottom=14.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                when(page) {
                    0->Readiness(vm,report)
                    1->{
                        LearningWeek(vm.state)
                        Memory(vm,report)
                        RecentAnswers(vm)
                    }
                    else->{
                        Records(vm.state)
                        Standings(vm.state)
                        Collection(vm)
                    }
                }
            }
        }
    }
}

/** The last answers with the day they come back. */
@Composable private fun RecentAnswers(vm:Cabin) {
    val mind=vm.mind
    val log=mind.history
    if(log.isEmpty())return
    Fold("Letzte Antworten") {
        val formatter=remember { java.text.SimpleDateFormat("dd.MM. · HH:mm",Locale.GERMANY) }
        log.takeLast(16).asReversed().forEach { a->
            mind.byId[a.id]?.let { q->
                Column(Modifier.fillMaxWidth().background(Loft,RoundedCornerShape(18.dp)).padding(14.dp)) {
                    Label(q.topic+"  ·  "+a.points+" %",if(a.points==100)Sea else Honey)
                    Copy(q.prompt.substringBefore("\n\n").take(110),Milk,14)
                    Copy("Wiederholung ab "+formatter.format(java.util.Date(a.due)),size=13)
                }
            }
        }
    }
}

/** Collection across runs: suns, modules and pilots. */
@Composable internal fun Collection(vm:Cabin) {
    val meta=vm.state.meta
    val fx=LocalSound.current
    var shown by remember { mutableStateOf<ModuleDef?>(null) }
    val locked=remember(vm.mind,meta) { vm.lockedModules() }
    Fold("Sammlung","${meta.rivals.size}/31 Sonnen · ${meta.modules.size}/${catalog.size} Module") {
        Label("Geweckte Allgorithmen",Honey)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(4.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            for(id in 0..COMMISSION_ID) {
                val beaten=id in meta.rivals
                Sun(id,Modifier.size(44.dp).graphicsLayer { alpha=if(beaten)1f else .5f },
                    (rivalOf(id)?.name ?: "")+if(beaten)", wach" else ", schläft noch",level=if(beaten)1f else 0f,still=!beaten)
            }
        }
        Label("Modul-Almanach",Volt)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            for(d in catalog) {
                val seen=d.key in meta.modules
                val color=if(seen)tint(d) else Haze.copy(.35f)
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(.12f)).clickable { fx.cue(Cue.TAP);shown=d }
                    .semantics { contentDescription=if(seen)d.label else "Unbekanntes Modul" },contentAlignment=Alignment.Center) {
                    Emblem(d.family,color,Modifier.size(28.dp))
                    if(d.key in locked)Glyph(10,Milk,Modifier.size(14.dp).align(Alignment.BottomEnd))
                }
            }
        }
        Label("Crew",Sea)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(p in Pilot.entries) {
                val open=vm.pilotOpen(p)
                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                    Mascot(p,Modifier.size(46.dp).graphicsLayer { alpha=if(open)1f else .3f },false)
                    Text(p.title,color=if(open)Milk else Haze,fontSize=11.sp)
                }
            }
        }
    }
    shown?.let { d->
        val seen=d.key in meta.modules
        AlertDialog(onDismissRequest={shown=null},icon={Emblem(d.family,tint(d),Modifier.size(40.dp))},
            title={Title(if(seen)d.label else "Noch nicht entdeckt",21)},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                if(seen){Copy(d.effect,Milk);Copy(d.term)} else if(d.key !in locked)Copy("Es taucht irgendwann auf deinen Reisen auf.")
                d.unlock?.let { Copy((if(d.key in locked)"Freischalten: " else "Freigeschaltet: ")+it.text,Honey,13) }
            }},
            confirmButton={TextButton({shown=null}){Text("Schließen")}})
    }
}

/** What sits, what fades and what is still new, then the topics that need practice. */
@Composable internal fun Memory(vm:Cabin,report:Report?) {
    val mind=vm.mind
    val calm=LocalCalm.current
    val all=report?.mastery ?: Mastery()
    val due=report?.due ?: 0
    val fresh=all.terms-all.sure-all.fading
    Tile {
        Title(if(all.sure+all.fading==0)"Dein Gedächtnis" else counted(all.sure,"Begriff sitzt","Begriffe sitzen"),22)
        val parts=listOf(Triple("sicher",all.sure,Sea),Triple("verblasst",all.fading,Honey),Triple("neu",fresh,Haze))
        Row(Modifier.fillMaxWidth().height(20.dp).clearAndSetSemantics { contentDescription=parts.joinToString { "${it.second} ${it.first}" } },
            horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            parts.filter { it.second>0 }.forEachIndexed { i,(_,n,tone)->
                val share by animateFloatAsState(n.toFloat().coerceAtLeast(all.terms*.04f),if(calm)snap() else spring(.7f,120f),label="Anteil")
                Box(Modifier.weight(share.coerceAtLeast(.01f)).fillMaxHeight()
                    .nebula(remember(tone) { mediumColors(tone) },true,if(tone==Haze).25f else .85f,veil=.12f,amp=.8.dp,corner=9.dp,glow=false,seed=i*7+5))
            }
        }
        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            for((name,n,tone) in parts)if(n>0)Row(Modifier.clearAndSetSemantics {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(8.dp).background(tone,CircleShape))
                Text("$n $name",color=Milk,fontSize=13.sp,fontFamily=Prose,fontWeight=FontWeight.Medium)
            }
        }
        if(due>0)Copy(counted(due,"Wiederholung","Wiederholungen")+" fällig",Honey,14)
        for(gap in report?.gaps.orEmpty())Line {
            Column(Modifier.weight(1f)) { Title(gap.label,16);Copy(gap.summary,size=12) }
            NebulaChip("Üben",Flare) {
                vm.filter=if(gap.group=="subject")Filter(subjects=setOf(gap.label)) else Filter(topics=setOf(gap.label))
                vm.page=1
            }
        }
    }
    val certain=mind.history.filter { it.certainty in 1..3 }
    if(certain.isNotEmpty())Tile {
        Label("Gewissheit",Flare)
        val calib=MutableList(6){0}
        for(a in certain)calib[(a.certainty-1)*2+(if(a.outcome>=1.0)0 else 1)]++
        Calibration(calib)
        val sure=certain.filter { it.certainty==3 }
        if(sure.size>=5)Copy(if(sure.count { it.outcome>=1.0 }<sure.size*.8)"Bei „Todsicher“ liegst du öfter daneben, als du denkst." else "Auf dein „Todsicher“ ist Verlass.",Milk,13)
    }
}
