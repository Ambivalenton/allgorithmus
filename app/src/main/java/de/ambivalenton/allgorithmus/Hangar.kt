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
    val accent=palette[current%6]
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
            HangarStage(pilot,open,accent,Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.CenterStart)) { Knob(G.BACK,"Vorherige Crew",accent){current=(current-1).mod(Pilot.entries.size)} }
            Box(Modifier.align(Alignment.CenterEnd)) { Knob(3,"Nächste Crew",accent){current=(current+1)%Pilot.entries.size} }
            if(!open)Row(Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(14.dp)).background(GlassFill)
                .border(1.dp,Honey.copy(.4f),RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=7.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(10,Honey,Modifier.size(16.dp))
                Text(pilot.unlock!!.text,color=Honey,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
            }
        }
        AnimatedContent(pilot,transitionSpec={
            val dir=if(targetState.ordinal>initialState.ordinal)1 else -1
            (slideInHorizontally { it/4*dir }+fadeIn()) togetherWith (slideOutHorizontally { -it/4*dir }+fadeOut())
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
                val ring=palette[i%6]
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
                    Copy("Auf jedem Halt erreichst du mit vier Zügen eine Punktzahl. Jede Karte ist eine Prüfungsaufgabe. Schub = Energie × Fokus. Schwere Formate wie Freitext oder Rechnen bringen mehr.",Milk,14)
                    Copy("Mit der Zeit wird es härter: Eine Uhr läuft mit, es kommen mehr Aufgaben ohne Antwortvorgaben, und Rivalen bringen zwei Regeln mit. In jedem vierten System wartet die Prüfungskommission.",Milk,14)
                    Copy("Richtige Antworten in Folge bauen eine Serie auf: Die zweite gibt ×1,5 Fokus, ab der dritten ×2. Weißt du etwas nicht, tippe „Weiß ich nicht“. Der Zug ist weg, die Serie bleibt, und die Aufgabe kommt später als Revanche zurück.",Milk,14)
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

/** The hangar stage: the crew member floats over a small planet while a moon circles both. */
@Composable fun HangarStage(p:Pilot,open:Boolean,accent:Color,modifier:Modifier) {
    val t by drift(14000)
    val glow=accent
    Box(modifier,contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { stageLayer(t,glow,true) }
        AnimatedContent(p,transitionSpec={
            val dir=if(targetState.ordinal>initialState.ordinal)1 else -1
            (slideInHorizontally(spring(.7f,300f)) { it/2*dir }+scaleIn(spring(.6f,260f),initialScale=.6f)+fadeIn()) togetherWith
                (slideOutHorizontally(tween(220)) { -it/2*dir }+scaleOut(targetScale=.6f)+fadeOut(tween(180)))
        },modifier=Modifier.fillMaxSize(.62f).offset(y=(-14).dp),label="Cockpit") { pilot->
            Mascot(pilot,Modifier.fillMaxSize().graphicsLayer { alpha=if(open)1f else .55f },mood=if(open)Mood.HAPPY else Mood.WORRY)
        }
        Canvas(Modifier.fillMaxSize()) { stageLayer(t,glow,false) }
    }
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.stageLayer(t:Float,accent:Color,back:Boolean) {
    val w=size.width
    val h=size.height
    val c=Offset(w/2,h*.52f)
    val theta=t*6.2832f
    val orbit=Size(w*.94f,h*.3f)
    val tilt=-12f
    if(back) {
        drawCircle(Brush.radialGradient(listOf(accent.copy(.30f),accent.copy(.08f),Color.Transparent),c,w*.48f),w*.48f,c)
        rotate(tilt,c) {
            drawArc(Color.White.copy(.13f),180f,180f,false,c-Offset(orbit.width/2,orbit.height/2),orbit,style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            drawArc(accent.copy(.35f),180f,180f,false,c-Offset(w*.33f,h*.09f),Size(w*.66f,h*.18f),
                style=androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(6f,10f),-theta*40f)))
        }
        val podium=Offset(w/2,h*.86f)
        drawOval(Color.Black.copy(.22f),podium-Offset(w*.2f,h*.02f),Size(w*.4f,h*.07f))
        world(podium-Offset(0f,h*.04f),w*.12f,1,true,lerp(accent,Color.White,.1f))
    }
    val moon=Offset(c.x+orbit.width/2*cos(theta),c.y+orbit.height/2*sin(theta))
    val rotated=rotateAround(moon,c,tilt)
    val behind=sin(theta)<0
    if(behind==back) {
        val r=(if(behind)5f else 7.5f).dp.toPx()
        drawCircle(Brush.radialGradient(listOf(Color.White,accent,lerp(accent,Color.Black,.5f)),rotated-Offset(r*.4f,r*.4f),r*1.6f),r,rotated)
    }
    if(!back) {
        rotate(tilt,c) {
            drawArc(Color.White.copy(.22f),0f,180f,false,c-Offset(orbit.width/2,orbit.height/2),orbit,style=androidx.compose.ui.graphics.drawscope.Stroke(1.2.dp.toPx()))
            drawArc(accent.copy(.55f),0f,180f,false,c-Offset(w*.33f,h*.09f),Size(w*.66f,h*.18f),
                style=androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(6f,10f),-theta*40f)))
        }
        for(k in 0 until 5) {
            val a=theta*(if(k%2==0)1 else -1)+k*1.257f
            val o=c+Offset(cos(a)*w*.36f,sin(a)*h*.33f)
            star(o,(2f+k%3).dp.toPx(),(if(k%2==0)accent else Color.White).copy(.5f+.4f*sin(theta*3+k)))
        }
    }
}
private fun rotateAround(p:Offset,c:Offset,degrees:Float):Offset {
    val r=Math.toRadians(degrees.toDouble())
    val d=p-c
    return Offset((c.x+d.x*cos(r)-d.y*sin(r)).toFloat(),(c.y+d.x*sin(r)+d.y*cos(r)).toFloat())
}
