@file:OptIn(ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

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

/** Days until the next exam, if the learner entered one. */
internal fun countdown(meta:Meta,today:Long):Pair<String,Long>? {
    val goals=Goals(meta.ap1,meta.ap2)
    return goals.next(today)?.let { (name,day)->name to day-today }
}

/** Start of every run: choose a pilot, a flight and, after a win, a comet stage. */
@Composable fun Hangar(vm:Cabin,s:Save,lab:()->Unit) {
    val meta=s.meta
    var current by rememberSaveable { mutableIntStateOf(0) }
    var tour by rememberSaveable { mutableStateOf(if(meta.runs==0)Tour.TRIAL else Tour.ENDLESS) }
    var comet by rememberSaveable { mutableIntStateOf(meta.comet) }
    val pilot=Pilot.entries[current]
    val open=vm.pilotOpen(pilot)
    val fx=LocalSound.current
    val today=rememberToday()
    Screen(16) {
        Line {
            AllgorithmusMark()
            Title("Allgorithmus",24,modifier=Modifier.weight(1f))
            Knob(2,"Lernprofil und Pakete",Iris){vm.profilePage=0;lab()}
            Knob(17,"Design und Bewegung"){vm.profilePage=3;lab()}
        }
        if(meta.notice.isNotBlank())Tile(tint=Honey.copy(.12f)) {
            Copy(meta.notice,Milk)
            TextButton({vm.dismissNotice()}){Text("Verstanden")}
        }
        Line {
            Title("Sternenreise",32,modifier=Modifier.weight(1f))
            Glyph(11,Honey);Digit(number(s.high),18,Honey)
        }
        Box(Modifier.fillMaxWidth().heightIn(max=230.dp).aspectRatio(1.96f),contentAlignment=Alignment.Center) {
            Sky(Modifier.fillMaxSize())
            AnimatedContent(pilot to open,transitionSpec={
                (scaleIn(spring(.58f,255f),initialScale=.4f)+fadeIn()) togetherWith (scaleOut(targetScale=.55f)+fadeOut())
            },label="Cockpit"){ (p,free)->
                Mascot(p,Modifier.fillMaxHeight(.95f).aspectRatio(1f).graphicsLayer { alpha=if(free)1f else .55f },
                    mood=if(free)Mood.HAPPY else Mood.WORRY)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Pilot.entries.forEachIndexed { i,p->
                val free=vm.pilotOpen(p)
                val radius by animateDpAsState(if(i==current)18.dp else 28.dp,spring(.55f,380f),label="Helm")
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(radius)).background(if(i==current)palette[i%6].copy(.25f) else Loft)
                    .border(if(i==current)2.dp else 0.dp,if(i==current)palette[i%6] else Color.Transparent,RoundedCornerShape(radius))
                    .semantics {contentDescription=p.title+if(free)"" else ", gesperrt";selected=current==i}
                    .clickable { fx.cue(Cue.TAP);current=i }.testTag("pilot-$i")) {
                    Mascot(p,Modifier.fillMaxSize().padding(4.dp).graphicsLayer { alpha=if(free)1f else .4f },false)
                    if(!free)Glyph(10,Milk,Modifier.size(18.dp).align(Alignment.BottomEnd).padding(2.dp))
                }
            }
        }
        Tile {
            Label("CREW",palette[current%6])
            Title(pilot.title+" · "+pilot.species,24)
            AnimatedContent(pilot,label="Talent") { Copy(it.power,Milk,15) }
            if(!open)Copy("Freischalten: "+pilot.unlock!!.text,Honey,14)
        }
        Label("FLUG",Haze)
        for(row in Tour.entries.chunked(2))Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(t in row) {
                val active=t==tour
                val bg by animateColorAsState(if(active)Iris else Panel,label="Flug")
                Column(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(bg)
                    .semantics {selected=active}.clickable { fx.cue(Cue.TAP);tour=t }.testTag("tour-${t.name}")
                    .heightIn(min=74.dp).padding(12.dp)) {
                    Text(t.title,color=if(active)Ink else Milk,fontWeight=FontWeight.Bold,fontFamily=Grotesk,fontSize=16.sp)
                    Text(t.text,color=if(active)Ink.copy(.8f) else Haze,fontSize=12.sp,lineHeight=15.sp)
                }
            }
        }
        if(meta.comet>0 && tour==Tour.ENDLESS)Tile {
            Line {
                Column(Modifier.weight(1f)) {
                    Label("KOMETENSTUFE",Rose)
                    Title(if(comet==0)"Ohne Kometen" else "Stufe $comet",20)
                }
                Knob(G.MINUS,"Stufe senken"){if(comet>0)comet--}
                Knob(12,"Stufe erhöhen",Rose){if(comet<meta.comet)comet++}
            }
            if(comet>0)Copy(cometRules.take(comet).joinToString(" · "),Milk,13)
        }
        Action(if(vm.hasGame)"Reise starten" else "Katalog fehlt",vm.hasGame && !vm.busy && open,palette[current%6],23){vm.launch(pilot,tour,comet)}
        countdown(meta,today)?.let { (name,days)->
            Line(Modifier.clip(RoundedCornerShape(22.dp)).background(Volt.copy(.12f)).clickable {vm.profilePage=0;lab()}.padding(12.dp)) {
                Glyph(G.CALENDAR,Volt)
                Column(Modifier.weight(1f)) {
                    Title(if(days==0L)"$name ist heute" else "$name in $days Tagen",17,Volt)
                    Copy("Die Lernplanung gewichtet die Prüfungsbereiche danach.",size=12)
                }
            }
        }
        DailyBadge(s){vm.profilePage=0;lab()}
        Standings(s)
        if(!vm.hasGame)Copy("In diesem Build kannst du über das Lernprofil eigene Pakete ins Quiz laden.")
        Fold("So funktioniert die Reise") {
            Copy("Jedes System hat zwei Planeten und eine Sonne. Auf jedem Halt erreichst du mit vier Zügen eine Punktzahl. Jede Karte ist eine Prüfungsaufgabe.",Milk,14)
            Copy("Schub = Energie × Fokus. Schwere Formate wie Freitext oder Rechnen bringen mehr. Drei Lernfelder hintereinander geben einen Mischungsbonus.",Milk,14)
            Copy("Vor dem Prüfen wählst du, wie sicher du bist. Sicherheit vervielfacht den Fokus, ein sicherer Irrtum kostet Punkte. So trainierst du ehrliche Selbsteinschätzung.",Milk,14)
            Copy("Im Shop kaufst du Module. Sie wirken von links nach rechts und verstärken sich gegenseitig. Jedes Modul erklärt einen Fachbegriff.",Milk,14)
            Copy("Die Lernplanung wählt deine Karten: fällige Wiederholungen, Schwächen und Neues. Falsche Antworten kehren als Revanche zurück.",Milk,14)
        }
    }
}
