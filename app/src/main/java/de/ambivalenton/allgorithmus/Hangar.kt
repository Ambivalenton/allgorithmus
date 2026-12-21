@file:OptIn(ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.geometry.*
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlin.math.*

/** Days until the next exam, if the learner entered one. */
internal fun countdown(meta:Meta,today:Long):Pair<String,Long>? {
    val goals=Goals(meta.ap1,meta.ap2)
    return goals.next(today)?.let { (name,day)->name to day-today }
}

/** How far the rocket on the start page reaches below its slot: the height of the description. */
private val RocketSpill=88.dp

/** Start of every run: choose a crew member and a flight. Every flight is endless. */
@Composable fun Hangar(vm:Cabin,s:Save,lab:()->Unit) {
    val meta=s.meta
    var current by rememberSaveable { mutableIntStateOf(0) }
    var tour by rememberSaveable { mutableStateOf(if(meta.runs==0)Tour.TRIAL else Tour.ENDLESS) }
    var comet by rememberSaveable { mutableIntStateOf(meta.comet) }
    val pilot=Pilot.entries[current]
    val open=vm.pilotOpen(pilot)
    val fx=LocalSound.current
    val today=rememberToday()
    val calm=LocalCalm.current
    val accent=pilotTint[current]
    val back=(current-1).mod(Pilot.entries.size)
    val next=(current+1)%Pilot.entries.size
    var log by rememberSaveable { mutableStateOf(false) }
    if(log)Logbook(vm,s,today,lab) { log=false }
    // One screen: crew on the stage, choice of crew and flight below, the start key at the bottom. Records, ranking
    // and the guide live in the logbook.
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            AllgorithmusMark()
            Column(Modifier.weight(1f)) {
                Title("Allgorithmus",18)
                Copy("Lernflug für KDM-Azubis",size=12)
            }
            Knob(G.FLAG,"Logbuch: Rekorde, Rangliste und Anleitung"){log=true}
            Knob(2,"Lernprofil und Pakete",Iris){vm.profilePage=0;lab()}
            Knob(17,"Design und Bewegung"){vm.profilePage=3;lab()}
        }
        if(meta.notice.isNotBlank())Tile(tint=Honey.copy(.12f)) {
            Copy(meta.notice,Milk)
            TextButton({vm.dismissNotice()}){Text("Verstanden")}
        }
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min=140.dp)) {
            // The chosen pilot's rocket from close by; it reaches down behind the description and fades out there.
            AnimatedContent(pilot,transitionSpec={
                val dir=if((targetState.ordinal-initialState.ordinal).mod(Pilot.entries.size)<=Pilot.entries.size/2)1 else -1
                if(calm)fadeIn(snap()) togetherWith fadeOut(snap()) else (slideInHorizontally(spring(.72f,255f)) { it*dir }+fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it*dir }+fadeOut(tween(260))) using SizeTransform(clip=false)
            },modifier=Modifier.fillMaxSize().spill(RocketSpill),label="Rakete") { p->
                Porthole(p,vm.pilotOpen(p),RocketSpill,Modifier.fillMaxSize())
            }
            FluidArrow(false,pilotTint[back],"Vorherige Crew",Modifier.align(Alignment.CenterStart).offset(x=(-6).dp),extent=64.dp) { current=back }
            FluidArrow(true,pilotTint[next],"Nächste Crew",Modifier.align(Alignment.CenterEnd).offset(x=6.dp),extent=64.dp) { current=next }
            if(!open)Row(Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(14.dp)).background(GlassFill)
                .border(1.dp,Honey.copy(.4f),RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=7.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(10,Honey,Modifier.size(16.dp))
                Text(pilot.unlock!!.text,color=Honey,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
            }
        }
        AnimatedContent(pilot,transitionSpec={
            val dir=if((targetState.ordinal-initialState.ordinal).mod(Pilot.entries.size)<=Pilot.entries.size/2)1 else -1
            if(calm)fadeIn(snap()) togetherWith fadeOut(snap()) else (slideInHorizontally(spring(.74f,310f)) { it/4*dir }+fadeIn()) togetherWith (slideOutHorizontally { -it/4*dir }+fadeOut())
        },label="Crewname") { p->
            Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Title(p.title,24)
                    Text(p.species,Modifier.padding(bottom=3.dp),color=palette[p.ordinal%6],fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                }
                Text(p.power,color=Milk.copy(.85f),fontSize=14.sp,lineHeight=19.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center,
                    minLines=2,maxLines=2)
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            Pilot.entries.forEachIndexed { i,p->
                val free=vm.pilotOpen(p)
                val on=i==current
                val ring=pilotTint[i]
                Box(Modifier.weight(1f).aspectRatio(1f).widthIn(max=50.dp)
                    .semantics(mergeDescendants=true) {contentDescription=p.title+if(free)"" else ", gesperrt";selected=on}
                    .clickable { fx.cue(Cue.TAP);current=i }.testTag("pilot-$i")) {
                    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                        .background(if(on)SolidColor(ring.copy(.2f)) else GlassFill)
                        .border(if(on)2.dp else 1.dp,if(on)SolidColor(ring) else Hairline,RoundedCornerShape(14.dp))) {
                        Mascot(p,Modifier.fillMaxSize().padding(4.dp).graphicsLayer { alpha=if(free)1f else .4f },false)
                    }
                    if(!free)Box(Modifier.align(Alignment.BottomEnd).size(18.dp).background(Night,CircleShape).border(1.5.dp,Honey,CircleShape),
                        contentAlignment=Alignment.Center) { Glyph(10,Honey,Modifier.size(11.dp)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(t in Tour.entries) key(t) {
                val active=t==tour
                val tone=when(t){Tour.ENDLESS->Iris;Tour.DAILY->Honey;Tour.TRIAL->Sea}
                val source=remember { MutableInteractionSource() }
                Row(Modifier.weight(1f).springy(source).choice(active,tone,16.dp,t.ordinal*31+5)
                    .semantics {selected=active}.clickable(source,null) { fx.cue(Cue.TAP);tour=t }.testTag("tour-${t.name}")
                    .heightIn(min=48.dp).padding(horizontal=8.dp,vertical=6.dp),
                    horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    Glyph(when(t){Tour.ENDLESS->25;Tour.DAILY->G.CALENDAR;Tour.TRIAL->22},if(active)NebulaInk else lerp(tone,Color.White,.3f),Modifier.size(16.dp))
                    BasicText(t.title,style=androidx.compose.ui.text.TextStyle(color=NebulaInk,fontFamily=Prose,
                        fontWeight=FontWeight.Bold,fontSize=13.sp,shadow=NebulaShadow),maxLines=1,
                        autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp,13.sp,.5.sp))
                }
            }
        }
        if(meta.comet>0 && tour==Tour.ENDLESS)Line {
            Column(Modifier.weight(1f)) {
                Text(if(comet==0)"Ohne Kometen" else "Kometenstufe $comet",color=if(comet>0)Rose else Milk,fontWeight=FontWeight.Bold,fontSize=15.sp)
                Text(if(comet>0)cometRules.take(comet).joinToString(" · ") else Tour.ENDLESS.text,color=Haze,fontSize=12.sp,maxLines=1,
                    overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Knob(G.MINUS,"Stufe senken"){if(comet>0)comet--}
            Knob(12,"Stufe erhöhen",Rose){if(comet<meta.comet)comet++}
        } else AnimatedContent(tour,label="Flugtext") { Text(it.text,color=Haze,fontSize=13.sp,maxLines=1) }
        Action(if(vm.hasGame)"Reise starten" else "Katalog fehlt",vm.hasGame && !vm.busy && open,accent,23){vm.launch(pilot,tour,comet)}
        if(!vm.hasGame)Copy("In diesem Build kannst du über das Lernprofil eigene Pakete ins Quiz laden.",size=12)
    }
}

/** Records, exam countdown, learning days, the local ranking and the guide to the journey, in one sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun Logbook(vm:Cabin,s:Save,today:Long,lab:()->Unit,close:()->Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Title("Logbuch",22)
            Segments(listOf(0,1),tab,{ if(it==0)"Rekorde" else "So geht's" },Iris) { tab=it }
            Column(Modifier.fillMaxWidth().weight(1f,false).nestedScroll(SheetGuard).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(tab==0) {
                    Records(s)
                    countdown(s.meta,today)?.let { (name,days)->
                        Line(Modifier.clickable { close();vm.profilePage=0;lab() }) {
                            Glyph(G.CALENDAR,Volt)
                            Column(Modifier.weight(1f)) {
                                Text(if(days==0L)"$name ist heute" else "$name in $days Tagen",color=Volt,fontWeight=FontWeight.Bold,fontSize=16.sp)
                                Copy("Die Lernplanung gewichtet die Prüfungsbereiche danach.",size=12)
                            }
                        }
                    }
                    DailyBadge(s){ close();vm.profilePage=0;lab() }
                    Standings(s)
                } else {
                    Copy("Die Reise hat kein Ende. Jedes System hat zwei Planeten und eine Sonne, und mit jedem System steigen die Ziele. Du fliegst, bis die letzte Hülle bricht.",Milk,14)
                    Copy("Auf jedem Halt erreichst du mit vier Zügen eine Punktzahl. Jede Karte ist eine Prüfungsaufgabe. Schub = Energie × Multiplikator. Schwere Formate wie Freitext oder Rechnen bringen mehr.",Milk,14)
                    Copy("Mit der Zeit wird es härter: Eine Uhr läuft mit, es kommen mehr Aufgaben ohne Antwortvorgaben, und Rivalen bringen zwei Regeln mit. In jedem vierten System wartet die Prüfungskommission.",Milk,14)
                    Copy("Richtige Antworten in Folge bauen eine Serie auf: Die zweite gibt Multiplikator ×1,5, ab der dritten ×2. Ein Fehler setzt die Serie zurück, und die Aufgabe kommt später als Revanche zurück.",Milk,14)
                    Copy("Im Shop kaufst du Module. Sie wirken von links nach rechts und verstärken sich gegenseitig. Jedes Modul erklärt einen Fachbegriff.",Milk,14)
                }
            }
        }
    }
}

/** Three records of all flights in one row. */
@Composable private fun Records(s:Save) {
    val m=s.meta
    Tile(pad=14) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            for((label,value,tone) in listOf(Triple("Weitestes System",if(m.endless>0)"${m.endless}" else "–",Iris),
                Triple("Bester Schub",if(m.bestIgnition>0)short(m.bestIgnition) else "–",Honey),
                Triple("Flüge","${m.runs}",Sea))) {
                Column(Modifier.weight(1f).semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally) {
                    Digit(value,22,tone)
                    Text(label,color=Haze,fontWeight=FontWeight.Medium,fontSize=12.sp,maxLines=1)
                }
            }
        }
    }
}

