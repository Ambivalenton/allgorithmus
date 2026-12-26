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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.geometry.*
import kotlin.math.*

/** Days until the next exam, if the learner entered one. */
internal fun countdown(meta:Meta,today:Long):Pair<String,Long>? {
    val goals=Goals(meta.ap1,meta.ap2)
    return goals.next(today)?.let { (name,day)->name to day-today }
}

/** How far the rocket on the start page reaches below its slot: the height of the description. */
private val RocketSpill=88.dp
private val returningTours=Tour.entries.filterNot { it==Tour.TRIAL }

/** Start of every run: choose a crew member and a flight. Every flight is endless. */
@Composable fun Hangar(vm:Cabin,s:Save,lab:()->Unit) {
    val meta=s.meta
    var current by rememberSaveable { mutableIntStateOf(0) }
    val first=meta.runs==0
    val tours=if(first)Tour.entries else returningTours
    var chosen by rememberSaveable(first) { mutableStateOf(if(first)Tour.TRIAL else Tour.ENDLESS) }
    // A restored selection can predate the first saved trip.
    val tour=if(chosen in tours)chosen else Tour.ENDLESS
    // Put the opening spiral first in the background texture queue while the pilot is chosen.
    LaunchedEffect(Unit) { Globes.of(Ground.GALAXY,Color.White,1,true) }
    val pilot=Pilot.entries[current]
    val open=vm.pilotOpen(pilot)
    val fx=LocalSound.current
    val today=rememberToday()
    val calm=LocalCalm.current
    val accent=pilotTint[current]
    val back=(current-1).mod(Pilot.entries.size)
    val next=(current+1)%Pilot.entries.size
    var guide by rememberSaveable { mutableStateOf(false) }
    if(guide)Help(story={ vm.tellStory(if(open)pilot else Pilot.LUNA) }) { guide=false }
    // One screen: crew on the stage, choice of crew and flight below, the start key at the bottom.
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            // On narrow phones the three keys need the room more than the mark beside the same name.
            if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=360)AllgorithmusMark()
            Column(Modifier.weight(1f)) {
                Title("Allgorithmus",18)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    val clock=LocalNebula.current
                    if(Eggs.signs.clover)Canvas(Modifier.size(15.dp)) { fourLeaves(clock.value) }
                    Copy(countdown(meta,today)?.let { (name,days)->when(days) { 0L->"$name heute. Viel Erfolg!";1L->"$name morgen";else->"$name in $days Tagen" } } ?: Feast.wish(java.time.LocalDate.ofEpochDay(today)) ?: "Lern-App für KDM",size=12)
                }
            }
            Knob(22,"So geht's"){guide=true}
            GalaxyKnob(vm)
            Knob(17,"Bordcomputer"){vm.profilePage=0;lab()}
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
                    Text(p.species,Modifier.padding(bottom=3.dp),color=p.labelTint,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                }
                BasicText(p.power,style=LocalTextStyle.current.merge(androidx.compose.ui.text.TextStyle(color=Milk.copy(.85f),fontSize=14.sp,lineHeight=1.36.em,
                    textAlign=androidx.compose.ui.text.style.TextAlign.Center,lineBreak=androidx.compose.ui.text.style.LineBreak.Heading)),minLines=2,maxLines=2,
                    autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(10.sp,14.sp,.5.sp))
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
            Pilot.entries.forEachIndexed { i,p->
                val free=vm.pilotOpen(p)
                val on=i==current
                val ring=pilotTint[i]
                Box(Modifier.weight(1f).aspectRatio(1f).widthIn(max=50.dp)
                    .semantics(mergeDescendants=true) {contentDescription=p.title+if(free)"" else ", gesperrt";selected=on}
                    .clickable { fx.cue(p.signature);current=i }.testTag("pilot-$i")) {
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
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap=8.dp
        val width=(maxWidth-gap*(tours.size-1))/tours.size
        // Three side by side on a narrow phone: the word matters more than the sign.
        val signs=width>=100.dp
        val size=evenSize(tours.map { it.title },width-(if(signs)40.dp else 18.dp),if(first)13f else 16f,9f,FontWeight.Bold)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(gap)) {
            for(t in tours) key(t) {
                val active=t==tour
                val tone=when(t){Tour.ENDLESS->Iris;Tour.DAILY->Honey;Tour.TRIAL->Sea}
                val source=remember { MutableInteractionSource() }
                Row(Modifier.weight(1f).springy(source).choice(active,tone,16.dp,t.ordinal*31+5)
                    .semantics {selected=active}.clickable(source,null) { fx.cue(Cue.TAP);chosen=t }.testTag("tour-${t.name}")
                    .heightIn(min=48.dp).padding(horizontal=8.dp,vertical=6.dp),
                    horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    if(signs)Glyph(when(t){Tour.ENDLESS->25;Tour.DAILY->G.CALENDAR;Tour.TRIAL->22},if(active)NebulaInk else lerp(tone,Color.White,.3f),Modifier.size(16.dp))
                    BasicText(t.title,style=androidx.compose.ui.text.TextStyle(color=NebulaInk,fontFamily=Prose,
                        fontWeight=FontWeight.Bold,fontSize=size,shadow=NebulaShadow),maxLines=1)
                }
            }
        }
        }
        Action(if(vm.hasGame)"Reise starten" else "Katalog fehlt",vm.hasGame && !vm.busy && open,accent,23){vm.launch(pilot,tour)}
        if(!vm.hasGame)Copy("Öffne im Bordcomputer „Fragenpakete“, um eigene Aufgaben zu laden.",size=12)
    }
}

/** Four records of all flights in one row. */
@Composable internal fun Records(s:Save) {
    val m=s.meta
    Tile(pad=14) {
        BoxWithConstraints {
        val rows=listOf(Triple("Weitestes System",if(m.endless>0)"${m.endless}" else "–",Iris),
                Triple("Beste Karte",if(m.bestIgnition>0)short(m.bestIgnition) else "–",Honey),
                Triple("Längste Serie",if(m.bestStreak>0)"${m.bestStreak}" else "–",Chain),Triple("Reisen","${m.runs}",Sea))
        val size=evenSize(rows.map { it.first },maxWidth/4-6.dp,12f,6f,FontWeight.Medium)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            for((label,value,tone) in rows) {
                Column(Modifier.weight(1f).semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally) {
                    Digit(value,22,tone)
                    BasicText(label,Modifier.padding(horizontal=3.dp),androidx.compose.ui.text.TextStyle(color=Haze,fontFamily=Prose,fontWeight=FontWeight.Medium,fontSize=size),
                        maxLines=1,softWrap=false)
                }
            }
        }
        }
    }
}

