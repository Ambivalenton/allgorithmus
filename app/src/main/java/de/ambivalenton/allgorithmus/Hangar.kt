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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.geometry.*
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
    Screen(16) {
        Line {
            AllgorithmusMark()
            Column(Modifier.weight(1f)) {
                Label("ALLGORITHMUS",Milk)
                Copy("Lernflug für KDM-Azubis",size=12)
            }
            Knob(2,"Lernprofil und Pakete",Iris){vm.profilePage=0;lab()}
            Knob(17,"Design und Bewegung"){vm.profilePage=3;lab()}
        }
        if(meta.notice.isNotBlank())Tile(tint=Honey.copy(.12f)) {
            Copy(meta.notice,Milk)
            TextButton({vm.dismissNotice()}){Text("Verstanden")}
        }
        Column {
            Label("STERNENREISE",accent)
            Text("Wie weit trägt dein Wissen?",style=androidx.compose.ui.text.TextStyle(
                brush=Brush.linearGradient(listOf(Milk,lerp(Milk,accent,.75f))),fontFamily=Display,fontWeight=FontWeight.Black,
                fontSize=26.sp,lineHeight=31.sp,letterSpacing=(-.4).sp))
        }
        Box(Modifier.fillMaxWidth().heightIn(max=300.dp).aspectRatio(1.3f)) {
            HangarStage(pilot,open,accent,Modifier.fillMaxSize())
            if(!open)Row(Modifier.align(Alignment.BottomCenter).clip(RoundedCornerShape(14.dp)).background(GlassFill)
                .border(1.dp,Honey.copy(.4f),RoundedCornerShape(14.dp)).padding(horizontal=12.dp,vertical=7.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Glyph(10,Honey,Modifier.size(16.dp))
                Text(pilot.unlock!!.text,color=Honey,fontSize=12.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
            }
        }
        Line {
            Knob(G.BACK,"Vorherige Crew",accent){current=(current-1).mod(Pilot.entries.size)}
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                AnimatedContent(pilot,transitionSpec={
                    val dir=if(targetState.ordinal>initialState.ordinal)1 else -1
                    (slideInHorizontally { it/3*dir }+fadeIn()) togetherWith (slideOutHorizontally { -it/3*dir }+fadeOut())
                },label="Crewname") { p->
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Title(p.title,28)
                        Label(p.species.uppercase(),palette[p.ordinal%6])
                    }
                }
            }
            Knob(3,"Nächste Crew",accent){current=(current+1)%Pilot.entries.size}
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical=6.dp),
            horizontalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterHorizontally)) {
            Pilot.entries.forEachIndexed { i,p->
                val free=vm.pilotOpen(p)
                val on=i==current
                val ring=palette[i%6]
                val radius by animateDpAsState(if(on)16.dp else 24.dp,spring(.55f,380f),label="Helm")
                val lift by animateDpAsState(if(on)(-4).dp else 0.dp,spring(.5f,420f),label="Helmhub")
                Box(Modifier.offset { IntOffset(0,lift.roundToPx()) }.size(54.dp)
                    .semantics(mergeDescendants=true) {contentDescription=p.title+if(free)"" else ", gesperrt";selected=on}
                    .clickable { fx.cue(Cue.TAP);current=i }.testTag("pilot-$i")) {
                    Box(Modifier.size(50.dp).clip(RoundedCornerShape(radius))
                        .background(if(on)Brush.verticalGradient(listOf(ring.copy(.38f),ring.copy(.12f))) else GlassFill)
                        .border(if(on)2.dp else 1.dp,if(on)SolidColor(ring) else Hairline,RoundedCornerShape(radius))) {
                        Mascot(p,Modifier.fillMaxSize().padding(4.dp).graphicsLayer { alpha=if(free)1f else .4f },false)
                    }
                    if(!free)Box(Modifier.align(Alignment.BottomEnd).size(22.dp).background(Night,CircleShape).border(1.5.dp,Honey,CircleShape),
                        contentAlignment=Alignment.Center) { Glyph(10,Honey,Modifier.size(13.dp)) }
                }
            }
        }
        Tile {
            Line {
                Glyph(19,accent,Modifier.size(20.dp))
                Label("TALENT",accent,Modifier.weight(1f))
            }
            AnimatedContent(pilot,label="Talent") { Copy(it.power,Milk,15) }
        }
        Label("FLUGMODUS",Haze)
        val shape=RoundedCornerShape(20.dp)
        Row(Modifier.fillMaxWidth().clip(shape).background(GlassFill).border(1.dp,Hairline,shape).padding(4.dp),
            horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            for(t in Tour.entries) {
                val active=t==tour
                val tone=when(t){Tour.ENDLESS->Iris;Tour.DAILY->Honey;Tour.TRIAL->Sea}
                val bg by animateColorAsState(if(active)tone else Color.Transparent,label="Flug")
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(bg)
                    .semantics {selected=active}.clickable { fx.cue(Cue.TAP);tour=t }.testTag("tour-${t.name}")
                    .heightIn(min=56.dp).padding(horizontal=6.dp,vertical=8.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                    Glyph(when(t){Tour.ENDLESS->25;Tour.DAILY->G.CALENDAR;Tour.TRIAL->22},if(active)Ink else tone,Modifier.size(18.dp))
                    BasicText(t.title.uppercase(),style=androidx.compose.ui.text.TextStyle(color=if(active)Ink else Milk,fontFamily=Display,
                        fontWeight=FontWeight.SemiBold,fontSize=10.sp,letterSpacing=.6.sp),maxLines=1,
                        autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(7.sp,10.sp,.5.sp))
                }
            }
        }
        AnimatedContent(tour,label="Flugtext") { Copy(it.text,size=13) }
        if(meta.comet>0 && tour==Tour.ENDLESS)Tile(tint=Rose.copy(.08f)) {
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
        Action(if(vm.hasGame)"Reise starten" else "Katalog fehlt",vm.hasGame && !vm.busy && open,accent,23){vm.launch(pilot,tour,comet)}
        Records(s)
        countdown(meta,today)?.let { (name,days)->
            Line(Modifier.clip(RoundedCornerShape(22.dp)).background(Volt.copy(.12f)).border(1.dp,Volt.copy(.3f),RoundedCornerShape(22.dp))
                .clickable {vm.profilePage=0;lab()}.padding(12.dp)) {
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
            Copy("Die Reise hat kein Ende. Jedes System hat zwei Planeten und eine Sonne, und mit jedem System steigen die Ziele. Du fliegst, bis die letzte Hülle bricht.",Milk,14)
            Copy("Auf jedem Halt erreichst du mit vier Zügen eine Punktzahl. Jede Karte ist eine Prüfungsaufgabe. Schub = Energie × Fokus. Schwere Formate wie Freitext oder Rechnen bringen mehr.",Milk,14)
            Copy("Mit der Zeit wird es härter: Eine Uhr läuft mit, es kommen mehr Aufgaben ohne Antwortvorgaben, und Rivalen bringen zwei Regeln mit.",Milk,14)
            Copy("In jedem vierten System wartet die Prüfungskommission. Wer besteht, repariert eine Hülle und erhält einen Bonus.",Milk,14)
            Copy("Richtige Antworten in Folge bauen eine Serie auf: Die zweite gibt ×1,5 Fokus, ab der dritten ×2. Weißt du etwas nicht, tippe „Weiß ich nicht“. Der Zug ist weg, die Serie bleibt, und die Aufgabe kommt später als Revanche zurück. Ehrlich sein lohnt sich mehr als Raten.",Milk,14)
            Copy("Im Shop kaufst du Module. Sie wirken von links nach rechts und verstärken sich gegenseitig. Jedes Modul erklärt einen Fachbegriff.",Milk,14)
            Copy("Die Lernplanung wählt deine Karten: fällige Wiederholungen, Schwächen und Neues. Falsche Antworten kehren als Revanche zurück.",Milk,14)
        }
    }
}

/** Three records of all flights in one row. */
@Composable private fun Records(s:Save) {
    val m=s.meta
    Tile(pad=14) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            for((label,value,tone) in listOf(Triple("WEITESTES SYSTEM",if(m.endless>0)"${m.endless}" else "–",Iris),
                Triple("BESTER SCHUB",if(m.bestIgnition>0)short(m.bestIgnition) else "–",Honey),
                Triple("FLÜGE","${m.runs}",Sea))) {
                Column(Modifier.weight(1f).semantics(mergeDescendants=true){},horizontalAlignment=Alignment.CenterHorizontally) {
                    Digit(value,22,tone)
                    Text(label,color=Haze,fontFamily=Display,fontWeight=FontWeight.Medium,fontSize=8.sp,letterSpacing=.9.sp,maxLines=1)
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
