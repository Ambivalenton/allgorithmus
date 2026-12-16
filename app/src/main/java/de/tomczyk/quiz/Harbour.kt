@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.pager.*
import org.json.JSONArray
import org.json.JSONObject

val skippers=listOf(Pilot.LUNA,Pilot.BYTE,Pilot.PIP,Pilot.RUBY,Pilot.BO)
val Pilot.trait get()=when(this) {
    Pilot.LUNA->"Fängt einen Fehler ab. Löse einen anderen Fall derselben Fähigkeit ohne Hilfe, um den Knoten zu lösen."
    Pilot.BYTE->"Verdoppelt den ersten passenden Effekt des verbundenen Jokers. Vier Plätze."
    Pilot.PIP->"Einmal pro Karte ist eine gestrichelte Abkürzung frei."
    Pilot.RUBY->"Setze zwei Muscheln. Zwei Treffer bringen vier zurück."
    Pilot.BO->"Speichert den ersten Treffer. Ein Fachwechsel bei einer weiteren Insel verdoppelt die Reserve."
    else->rule
}

@Composable
fun Harbour(m:Study) {
    if(m.state.cards.isEmpty()) {
        Sheet { Banner("DATENQUELLE","Verbinde dein\nHomelab","Einrichten") { m.go(Page.SERVER) } }
        return
    }
    val pager=rememberPagerState(m.landing) { 2 }
    val calm=LocalCalm.current
    LaunchedEffect(pager.settledPage) { m.landing=pager.settledPage }
    val scope=rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager,Modifier.fillMaxSize().padding(bottom=82.dp),userScrollEnabled=!calm) { i->
            Box(Modifier.fillMaxSize().graphicsLayer {
                val phase=(pager.currentPage-i)+pager.currentPageOffsetFraction
                if(!calm) { val s=1-.075f*abs(phase);scaleX=s;scaleY=s;alpha=1-.35f*abs(phase) }
            }) {
                if(i==0) Launch(m) { m.expandPlanner=true;scope.launch { if(calm)pager.scrollToPage(1) else pager.animateScrollToPage(1) } }
                else Planner(m)
            }
        }
        val slide by animateFloatAsState(if(m.page==Page.HOME)1f else 0f,if(calm)snap() else spring(.68f,380f))
        BoxWithConstraints(Modifier.align(Alignment.BottomCenter).padding(bottom=12.dp).widthIn(max=300.dp)
            .fillMaxWidth(.87f).graphicsLayer { scaleX=slide.coerceAtLeast(.02f);translationY=(1-slide)*size.height }
            .shadow(12.dp,CircleShape).background(nightSea,CircleShape).padding(6.dp)) {
            val width=maxWidth/2
            val progress=pager.targetPage.toFloat()
            val left by animateFloatAsState(progress,if(calm)snap() else spring(.76f,if(pager.targetPage==0)800f else 270f))
            val right by animateFloatAsState(progress,if(calm)snap() else spring(.76f,if(pager.targetPage==1)800f else 270f))
            Box(Modifier.matchParentSize().drawBehind {
                val x=size.width/2
                drawRoundRect(lime,androidx.compose.ui.geometry.Offset(x*left,0f),
                    androidx.compose.ui.geometry.Size(x*(1+right-left).coerceIn(.75f,1.8f),size.height),
                    androidx.compose.ui.geometry.CornerRadius(size.height/2))
            })
            Row {
                listOf(Mark.Wave,Mark.Book).forEachIndexed { index,icon->
                    val active=pager.currentPage==index
                    val color=if(active)ink else Color.White
                    val label=if(index==0)"Welle" else "Quiz"
                    Row(Modifier.width(width).heightIn(min=52.dp).clip(CircleShape).clickable {
                        scope.launch { if(calm)pager.scrollToPage(index) else pager.animateScrollToPage(index,animationSpec=spring(.76f,410f)) }
                    }.semantics { selected=active;contentDescription=label },horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
                        Glyph(icon,Modifier.rotate(if(calm)0f else 16f*(progress-index)),tint=color)
                        AnimatedVisibility(active,enter=fadeIn()+expandHorizontally(),exit=fadeOut()+shrinkHorizontally()) {
                            Text(label,Modifier.padding(start=7.dp),style=type.titleSmall,fontWeight=scoreText,color=color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Launch(m:Study,configure:()->Unit) {
    val s=m.state
    val v=s.trip.active
    val ongoing=v?.takeUnless { it.step==Stop.FINISH }
    val captain=ongoing?.pilot ?: m.pilot.takeIf { it in skippers } ?: Pilot.LUNA
    val current=s.round?.takeUnless { it.finished }
    var choose by rememberSaveable { mutableStateOf(false) }
    val target=s.coach.target
    val time=remember(s.cards) { ceil(s.cards.sumOf { it.skill.seconds }*min(8,s.cards.size)/(60.0*s.cards.size)).toInt() }
    Sheet {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp))) {
            Sea(Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(ongoing==null)"ENDLOSREISE" else "WELLE  ${ongoing.wave}",Modifier.weight(1f),style=type.labelMedium,color=foam,letterSpacing=2.sp)
                    Glyph(Mark.Star,tint=lime,size=18.dp)
                    Text("  "+compact(s.trip.best),fontWeight=scoreText,color=lime)
                }
                Text("Wellenritt",style=type.displaySmall,color=Color.White,fontWeight=FontWeight.Black,letterSpacing=(-1.5).sp)
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(13.dp)) {
                    Box(Modifier.clickable(enabled=ongoing==null) { choose=!choose }) { Portrait(98.dp,captain,active=true,board=true) }
                    Column(Modifier.weight(1f)) {
                        Text(if(ongoing==null)captain.title else "${captain.title} · ${compact(ongoing.points)}",style=type.titleLarge,color=Color.White,fontWeight=scoreText)
                        if(ongoing==null)TextButton({choose=!choose}) { Text("Figur wählen",color=lime);Glyph(Mark.Next,tint=lime,size=15.dp) }
                        else Text(if(ongoing.step==Stop.MAP)"Seekarte" else if(ongoing.route==Route.BOSS)ongoing.rival(s) else ongoing.route.title,color=foam)
                    }
                }
                AnimatedVisibility(choose && ongoing==null) {
                    Column {
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            skippers.forEach { pilot->
                                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(if(captain==pilot)iris else Color.Transparent)
                                    .clickable { m.choosePilot(pilot) }.padding(9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Portrait(47.dp,pilot);Text(pilot.title,color=Color.White)
                                }
                            }
                        }
                        Text(captain.trait,Modifier.padding(vertical=8.dp),color=Color.White,style=type.bodyMedium)
                    }
                }
                Button({m.voyage(v?.step==Stop.FINISH)},modifier=Modifier.fillMaxWidth().heightIn(min=56.dp),colors=ButtonDefaults.buttonColors(lime,ink),
                    shapes=ButtonDefaults.shapes(),enabled=!m.busy) {
                    Text(if(ongoing==null)"Lossegeln" else "Weiterspielen",fontWeight=scoreText,style=type.titleMedium)
                    Spacer(Modifier.width(10.dp));Glyph(Mark.Forward)
                }
            }
        }
        Surface({if(current!=null)m.go(Page.PLAY) else m.planQuiz(s.cards,8,Mode.PRACTICE)},shape=RoundedCornerShape(31.dp),color=c.primaryContainer) {
            Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(current==null)"Quiz" else "Quiz fortsetzen",Modifier.weight(1f),style=type.headlineMedium,fontWeight=scoreText)
                    Glyph(Mark.Forward,tint=c.primary)
                }
                Text(if(current==null)"${min(8,s.cards.size)} Fragen · ca. $time Min. · ${target?.topic?:"Tagesmix"}" else
                    "${current.mode.label} · Frage ${current.index+1} von ${current.cards.size}")
                FilledTonalButton(configure,colors=ButtonDefaults.filledTonalButtonColors(c.surface,c.onSurface)) {
                    Glyph(Mark.Setup,size=19.dp);Text("  Anpassen")
                }
            }
        }
        Tile(Mark.Stats,"Lernstand","${s.due(m.now).size} fällig · ${s.history.size} Antworten",foam) { m.go(Page.COACH) }

    }
}

@Composable
private fun Chips(labels:List<String>,active:List<String>,set:(String)->Unit) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        labels.forEach { label->
            val on=label in active
            val twist by animateFloatAsState(if(on)0f else -80f,motion.fastSpatialSpec())
            FilterChip(on,{set(label)},label={Text(label)},modifier=Modifier.animateContentSize(motion.fastSpatialSpec()),
                leadingIcon=if(on){{Glyph(Mark.Check,Modifier.rotate(twist),size=16.dp)}}else null)
        }
    }
}
@Composable
private fun Planner(m:Study) {
    val s=m.state
    var json by rememberSaveable { mutableStateOf("{}") }
    val plan=remember(json) { JSONObject(json) }
    var open by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(m.expandPlanner) { if(m.expandPlanner) { open=true;m.expandPlanner=false } }
    var name by rememberSaveable { mutableStateOf("") }
    fun get(k:String)=plan.optJSONArray(k)?.strings().orEmpty()
    fun set(k:String,v:Any) { json=plan.put(k,v).toString() }
    fun toggle(k:String,v:String) { val list=get(k);set(k,JSONArray(if(v in list)list-v else list+v)) }
    val subjects=get("subjects")
    val mode=Mode.entries[plan.optInt("mode",0)]
    val filtered=remember(json,s) {
        val allowed=plan.keys().asSequence().filter { plan.optJSONArray(it)!=null }.associateWith { get(it).toSet() }
        fun match(key:String,v:String)=allowed[key].let { it.isNullOrEmpty() || v in it }
        s.cards.filter { card->match("subjects",card.subject) && match("in."+card.subject,card.topic) &&
            match("exam",card.skill.exam) && match("lf",card.skill.lf) && match("level",card.difficulty.toString()) &&
            match("type",card.format.label) && (!plan.optBoolean("star") || card.id in s.stars) &&
            (mode!=Mode.EXAM || card.format!=Format.REVIEW) }
    }
    val minutes=plan.optBoolean("minutes")
    val amount=plan.optInt("size",8)
    val seconds=if(filtered.isEmpty())45 else filtered.sumOf { it.skill.seconds }/filtered.size
    val count=min(filtered.size,if(minutes)max(1,amount*60/seconds) else amount).coerceAtMost(100)
    Sheet {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Dein Quiz",Modifier.weight(1f),style=type.headlineLarge,fontWeight=scoreText)
            TextButton({json="{}"}) { Text("Zurücksetzen") }
        }
        if(m.presets.isNotEmpty())Row(Modifier.horizontalScroll(rememberScrollState())) {
            m.presets.forEach { (key,value)->AssistChip({json=value;name=key;open=false},{Text(key)}) }
        }
        Section("$count Fragen · ca. ${ceil(count*seconds/60.0).toInt()} Min.","${filtered.size} passend")
        Action("Nach Lernbedarf",count>0 && !m.busy) { m.planQuiz(filtered,count,mode) }
        OutlinedButton({m.planQuiz(filtered,count,mode,true)},Modifier.fillMaxWidth(),enabled=count>0 && !m.busy) { Glyph(Mark.Reload);Text("  Zufällig mischen") }
        val radius by animateDpAsState(if(open)25.dp else 36.dp,motion.defaultSpatialSpec())
        Column(Modifier.clip(RoundedCornerShape(radius.coerceAtLeast(0.dp))).background(c.surfaceContainer).animateContentSize(motion.defaultSpatialSpec()).padding(14.dp)) {
            Row(Modifier.clickable { open=!open }.fillMaxWidth().heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically) {
                Glyph(Mark.Setup,tint=c.primary)
                Text(if(open || subjects.isEmpty())"Anpassen" else subjects.joinToString(" + "),Modifier.weight(1f).padding(start=10.dp),style=type.titleLarge,fontWeight=scoreText)
                if(!open)subjects.take(3).forEachIndexed { i,_->Box(Modifier.size(13.dp).background(listOf(iris,foam,sunset)[i],CircleShape)) }
                Glyph(Mark.Next,Modifier.rotate(if(open)90f else 0f))
            }
            AnimatedVisibility(open) {
                Column(verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Choices(listOf("Fragen","Minuten"),if(minutes)1 else 0) { set("minutes",it==1) }
                    Slider(amount.toFloat(),{set("size",it.roundToInt())},valueRange=1f..60f,steps=58)
                    Caption("$amount "+if(minutes)"Minuten" else "Fragen")
                    Selector("Modus",mode.label,Mode.entries.map { it.label }) { label->set("mode",Mode.entries.indexOfFirst { it.label==label }) }
                    RecallSetting(m)
                    FilterChip(plan.optBoolean("star"),{set("star",!plan.optBoolean("star"))},{Text("Nur markierte Fragen")})
                    Section("Fächer")
                    Chips(s.cards.map { it.subject }.distinct().sorted(),subjects) { toggle("subjects",it) }
                    subjects.forEach { sub->
                        Text("$sub · leer bedeutet alle Themen",style=type.titleSmall)
                        Chips(s.cards.filter { it.subject==sub }.map { it.topic }.distinct(),get("in.$sub")) { toggle("in.$sub",it) }
                    }
                    Section("Prüfungsbezug")
                    Chips(s.cards.map { it.skill.exam }.distinct(),get("exam")) { toggle("exam",it) }
                    Chips(s.cards.map { it.skill.lf }.distinct().sortedBy { it.length },get("lf")) { toggle("lf",it) }
                    Section("Schwierigkeit")
                    Chips((1..5).map { it.toString() },get("level")) { toggle("level",it) }
                    Section("Aufgabenarten")
                    Chips(s.cards.map { it.format.label }.distinct(),get("type")) { toggle("type",it) }
                    OutlinedTextField(name,{name=it.take(45)},label={Text("Name für diese Auswahl")},singleLine=true)
                    Row {
                        TextButton({ m.savePreset(name.trim(),json);open=false },enabled=name.isNotBlank()) { Text("Speichern") }
                        if(name in m.presets)TextButton({m.savePreset(name,null)}) { Text("Entfernen") }
                    }
                    Action("$count Fragen starten",count>0 && !m.busy) { m.planQuiz(filtered,count,mode) }
                }
            }
        }
        val offices=remember(s.cards) { s.cards.filter { (it.office?:-1) in 0..29 }.groupBy { it.officeName } }
        if(offices.isNotEmpty()) {
            Section("Boss-Training","Ohne Einsatz")
            var boss by rememberSaveable { mutableStateOf(offices.keys.first()) }
            val group=offices[boss] ?: offices.values.first()
            Surface(shape=RoundedCornerShape(28.dp),color=nightSea) {
                Row(Modifier.fillMaxWidth().padding(15.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    if(group.first().office==0)Register(72.dp) else Portrait(72.dp,m.pilot,Boss.entries[(group.first().office?:0)%Boss.entries.size])
                    Column(Modifier.weight(1f)) {
                        Text(group.first().officeName,color=lime,style=type.titleLarge,fontWeight=scoreText)
                        Text(group.first().topic,color=Color.White)
                        TextButton({m.study(group.sortedBy { it.code })}) { Text("Fälle üben",color=foam) }
                    }
                }
            }
            Selector("Begegnung",boss,offices.keys.toList()) { boss=it }
        }
        val case=s.cards.filter { it.office==31 }.sortedBy { it.code }
        if(case.size==6)Tile(Mark.File,"Sperrmüll digital","Fallakte · sechs Schritte · Auflösung am Ende",peach) { m.study(case,Mode.EXAM) }
        Tile(Mark.Stats,"Lernstand","Gegenproben und Fragen erstellen",foam) { m.go(Page.COACH) }

    }
}
