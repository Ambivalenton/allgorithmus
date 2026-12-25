package de.ambivalenton.allgorithmus

import androidx.compose.ui.layout.layout
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * Swallows what a list inside a sheet leaves over. Without it, a fling that reaches the end of the list is handed to
 * the sheet, which then moves on its own a moment later.
 */
internal val SheetGuard=object:NestedScrollConnection {
    override fun onPostScroll(consumed:Offset,available:Offset,source:NestedScrollSource)=available
    override suspend fun onPostFling(consumed:Velocity,available:Velocity)=available
}

/** The on-board computer: equipment, rules of the run, sound and help, each on its own tab and without scrolling. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Board(vm:Cabin,v:Voyage,close:()->Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val calm=LocalCalm.current
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) { BubbleLayer(fill=false) {
        Column(Modifier.fillMaxWidth().padding(horizontal=18.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Line {
                Mascot(v.pilot,Modifier.size(44.dp))
                Column(Modifier.weight(1f)) {
                    Title(v.pilot.title,20)
                    Copy(v.pilot.power,size=13)
                }
            }
            Segments(listOf(0,1,2),tab,{ listOf("Ausrüstung","So geht's","Optionen")[it] },Iris) { tab=it }
            AnimatedContent(tab,Modifier.fillMaxWidth().weight(1f,false),transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) },
                label="Bordcomputer") { page->
                Column(Modifier.fillMaxWidth().nestedScroll(SheetGuard).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    when(page) {
                        0->{
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                Stat("System","${v.system}",Milk,Modifier.weight(1f))
                                Stat("Punkte",short(v.score.toDouble()),Honey,Modifier.weight(1f))
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) { Copy("Leben",size=12); Hulls(v) }
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) { Copy("Funken",size=12); Funds(v.funds) }
                            }
                            Label("Module · ${v.modules.size}/${v.slots}",Haze)
                            if(v.modules.isEmpty())Copy("Module gibt es im Shop.",size=13)
                            ModuleRail(vm,v,v.fight?.active?.let { it<0 } ?: true)
                            ToolShelf(vm,v,-1,false)
                            Label("Sternkarten",Haze)
                            StarLevels(v)
                            if(v.vouchers.isNotEmpty())Copy("Gutscheine · "+v.vouchers.joinToString { it.title },Milk,13)
                            if(v.revenge.isNotEmpty())Copy("Revanche · ${v.revenge.size}",Rose,13)
                        }
                        1->HowTo(v.interestCap)
                        else->{
                            AudioOptions()
                            Toggle("Weniger Bewegung",vm.state.calm){vm.opt(calm=it)}
                            Standings(vm.state)
                            Ghost("Alle Einstellungen",17,Iris,ready=!vm.busy,modifier=Modifier.testTag("all-settings")) { close();vm.openSettings() }
                        }
                    }
                }
            }
            GiveUpKey(!vm.busy,Modifier.padding(bottom=12.dp)) { close();vm.retire() }
        }
    } }
}

/** Bright red fire for the one key that ends the flight. */
private val Alarm=listOf(Color(0xffff2b3f),Color(0xffff5a2e),Color(0xffe0103a),Color(0xffff4f7a))

/** Bright red, so it can never be mistaken for going on. A tap turns the key itself into the question. */
@Composable internal fun GiveUpKey(ready:Boolean,modifier:Modifier=Modifier,confirm:()->Unit) {
    val bubbles=LocalBubbles.current
    val place=rememberAnchor()
    GiveUpFace(ready,modifier.anchor(place,"give-up").testTag("give-up")) {
        bubbles?.fromRounded("give-up",place,Alarm,24.dp,"Reise aufgeben?",{ GiveUpFace(true) {} }) { stay->
            BubbleText("Diese Reise ist dann vorbei. Dein Rekord bleibt.",16)
            Action("Weiterfliegen",tint=Iris,icon=-1) { stay() }
            Action("Aufgeben",ready,Rose,-1,Modifier.testTag("give-up-yes")) { confirm() }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable private fun GiveUpFace(ready:Boolean,modifier:Modifier=Modifier,click:()->Unit) {
    val fx=LocalSound.current
    NebulaKey(ready,Alarm,modifier.fillMaxWidth(),energy=1f,corner=24.dp,amp=2.dp,seed=41,minHeight=54.dp,
        pad=PaddingValues(horizontal=20.dp,vertical=10.dp),
        semantics={ text=androidx.compose.ui.text.AnnotatedString("Reise aufgeben");role=Role.Button;if(!ready)disabled() },
        onClick={ fx.cue(Cue.TAP);click() }) { ink->
        Glyph(6,ink,Modifier.size(20.dp))
        Text("Reise aufgeben",color=ink,fontFamily=Prose,fontWeight=FontWeight.ExtraBold,fontSize=17.sp,
            style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow),modifier=Modifier.weight(1f))
    }
}

/** A thin line of liquid light between two paragraphs: it waves slowly and fades out at both ends. */
@Composable fun FluidDivider(modifier:Modifier=Modifier,seed:Int=0) {
    val clock=LocalNebula.current
    val path=remember { Path() }
    Canvas(modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics {}) {
        val t=clock.value+seed*1.7f
        val w=size.width
        val mid=size.height/2
        val amp=2.2.dp.toPx()
        path.rewind()
        val n=48
        for(i in 0..n) {
            val x=w*i/n
            val u=i.toFloat()/n
            val y=mid+amp*(.6f*kotlin.math.sin(u*12.6f+t*.9f)+.4f*kotlin.math.sin(u*7.1f-t*.6f+seed))
            if(i==0)path.moveTo(x,y) else path.lineTo(x,y)
        }
        val c=Sky
        val brush=Brush.horizontalGradient(0f to Color.Transparent,.15f to c[0].copy(.7f),.45f to c[1].copy(.8f),.7f to c[2].copy(.7f),
            .88f to c[3].copy(.6f),1f to Color.Transparent)
        drawPath(path,brush,style=androidx.compose.ui.graphics.drawscope.Stroke(4.dp.toPx(),cap=StrokeCap.Round),alpha=.18f)
        drawPath(path,brush,style=androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx(),cap=StrokeCap.Round))
    }
}

/** One rule of the game: an icon in its colour, a short title, a sentence and a small picture of how it works. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun HowRule(icon:Int,tint:Color,title:String,text:String,picture:@Composable FlowRowScope.()->Unit) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(38.dp).background(Brush.radialGradient(listOf(tint.copy(.34f),tint.copy(.08f))),CircleShape),contentAlignment=Alignment.Center) {
            Glyph(icon,tint,Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Text(title,color=tint,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=19.sp)
            Text(text,color=Milk,fontSize=13.5.sp,lineHeight=19.sp)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(4.dp),itemVerticalAlignment=Alignment.CenterVertically,content=picture)
        }
    }
}

@Composable private fun Token(text:String,tint:Color,icon:Int=-1) {
    Row(Modifier.clip(RoundedCornerShape(9.dp)).background(tint.copy(.16f)).border(1.dp,tint.copy(.35f),RoundedCornerShape(9.dp))
        .padding(horizontal=8.dp,vertical=3.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        if(icon>=0)Glyph(icon,tint,Modifier.size(14.dp))
        Text(text,color=tint,fontWeight=FontWeight.Bold,fontSize=12.5.sp,lineHeight=15.sp,maxLines=1)
    }
}
@Composable private fun Sign(s:String)=Text(s,color=Haze,fontWeight=FontWeight.Bold,fontSize=13.sp)

/** The rules of a flight, each with a picture, separated by fluid lines: first how a card counts, then the way through a system. */
@Composable internal fun HowTo(interest:Int=5) {
    var part by rememberSaveable { mutableIntStateOf(0) }
    val calm=LocalCalm.current
    Column(Modifier.testTag("rules"),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Segments(listOf(0,1),part,{ listOf("Karten","Reise")[it] },Sea) { part=it }
        AnimatedContent(part,Modifier.fillMaxWidth(),transitionSpec={ sideways(if(targetState>initialState)1 else -1,calm) },label="Regeln") { page->
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)) { if(page==0)PointRules() else FlightRules(interest) }
        }
    }
}
@Composable private fun PointRules() {
    val volt=Volt
    val flare=Flare
    HowRule(G.DROP,volt,"Punkte","Schwere Fragen bringen mehr.") {
        Token("Farbe",volt,G.DROP);Sign("×");Token("Multiplikator",flare);Sign("=");Token("Punkte",Honey)
    }
    FluidDivider(seed=1)
    HowRule(G.SERIES,Chain,"Serie","Richtige Antworten in Folge zählen mehr.") {
        Token("1.  ×1",Haze);Sign("→");Token("2.  ×1,5",Chain);Sign("→");Token("3.  ×2",Chain)
    }
    FluidDivider(seed=2)
    HowRule(32,Sea,"Drei Fächer","Drei verschiedene Fächer in Folge richtig: Multiplikator +3.") {
        for(sub in listOf(Subject.BWL,Subject.NETZWERKE,Subject.PROJEKTE))
            Box(Modifier.size(14.dp).background(subjectTone(sub),CircleShape))
        Sign("=");Token("+3",flare)
    }
    FluidDivider(seed=3)
    HowRule(20,tint(Seal.REMATCH),"Revanche","Falsche Fragen kommen wieder. Dann zählen sie dreifach.") {
        Token("Fehler",Haze,6);Sign("→");Token("Richtig  ×3",tint(Seal.REMATCH),5)
    }
}
@Composable private fun FlightRules(interest:Int) {
    HowRule(G.TARGET,Honey,"Ziel","Fülle den Planeten mit Farbe, bevor deine Versuche aufgebraucht sind. Sonst verlierst du ein Leben. Leuchten alle Planeten, weckst du den Allgorithmus in der Sonne.") {
        val vessel=remember { Vessel() }
        val clock=LocalNebula.current
        Canvas(Modifier.size(150.dp,34.dp).clearAndSetSemantics {}) {
            val r=15.dp.toPx()
            for((i,l) in listOf(0f,.35f,.7f,1f).withIndex())
                world(Offset(r*1.1f+i*r*2.55f,size.height/2),r,Stop.SMALL,Subject.PROJEKTE.color,Offset(-.62f,-.78f),false,0f,3,l,clock.value,vessel)
        }
    }
    FluidDivider(seed=4)
    HowRule(G.MOON,Sea,"Monde","Ein kurzes Spiel, eine Belohnung. Ohne Mond ist der Shop günstiger.") {
        Token("Mond",Sea,G.MOON);Sign("oder");Token("−1 im Shop",Honey,G.COIN)
    }
    FluidDivider(seed=5)
    HowRule(26,Iris,"Module","Sie wirken von links nach rechts. Form = Wirkung, Farbe = Seltenheit.") {
        for(r in Rarity.entries)Token(r.title,rarityColor(r))
    }
    FluidDivider(seed=6)
    HowRule(G.COIN,Honey,"Zinsen","Je 5 Funken bringen nach einem Sieg einen dazu, höchstens $interest.") {
        Token("5",Honey,G.COIN);Sign("→");Token("+1",Honey,G.COIN)
    }
}

/** A number with a small caption, without a box. */
@Composable private fun Stat(label:String,value:String,tone:Color,modifier:Modifier=Modifier) {
    Column(modifier,verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Copy(label,size=12)
        Digit(value,18,tone)
    }
}

/** Erik's own logo: the ribbon A is the first letter of the name. A tap opens the website. */
@Composable private fun Wordmark() {
    val sound=LocalSound.current
    val browser=androidx.compose.ui.platform.LocalUriHandler.current
    // Small corners: larger ones would cut the foot of the A.
    Row(Modifier.clip(RoundedCornerShape(8.dp))
        .clickable(onClickLabel="Website öffnen",role=Role.Button) {
            sound.cue(Cue.TAP)
            // A device without a browser throws; the imprint simply stays open then.
            runCatching { browser.openUri("https://ambivalenton.github.io/") }
        }
        .semantics(mergeDescendants=true) { contentDescription="Ambivalenton" }
        .testTag("ambivalenton").heightIn(min=56.dp).padding(end=8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        // Both share a base line: the name's lies 0.5 dp above the lower edge of its picture.
        Row(verticalAlignment=Alignment.Bottom) {
            Image(androidx.compose.ui.res.painterResource(R.drawable.ambivalenton),null,Modifier.size(50.dp,42.dp))
            Image(androidx.compose.ui.res.painterResource(R.drawable.ambivalenton_name),null,
                Modifier.size(164.dp,21.6.dp),colorFilter=ColorFilter.tint(Milk))
        }
    }
}

@Composable fun AboutAllgorithmus() {
    var visible by rememberSaveable { mutableStateOf(false) }
    val sound=LocalSound.current
    val title="Impressum & Hilfe"
    Line(Modifier.clip(RoundedCornerShape(24.dp)).background(Iris.copy(.10f))
        .clickable(role=Role.Button) { sound.cue(Cue.TAP);visible=true }
        .heightIn(min=56.dp).padding(horizontal=16.dp,vertical=10.dp)) {
        Glyph(22,Iris)
        Title(title,17,modifier=Modifier.weight(1f))
        Glyph(3,Iris)
    }
    if(visible)Dialog(onDismissRequest={visible=false}) {
        Surface(shape=RoundedCornerShape(30.dp),color=Panel) {
            Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f,false).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Title(title,22,modifier=Modifier.semantics { heading() })
                    Line {
                        Mascot(Pilot.LUNA,Modifier.size(50.dp))
                        Column(Modifier.weight(1f)) {
                            Label("Allgorithmus ${androidx.compose.ui.res.stringResource(R.string.release_name)}",Sea)
                            Copy("Ein Projekt von Erik",Milk)
                        }
                    }
                    Wordmark()
                    Copy("Allgorithmus wurde vollständig mit künstlicher Intelligenz (KI) erstellt und dient ausschließlich als Lernhilfe.",Milk)
                    Copy("Aufgaben, Lösungen und Erklärungen können Fehler enthalten. Für die Richtigkeit und Vollständigkeit der Inhalte gibt es keine Garantie.")
                    Tile(tint=Sea.copy(.08f),pad=14) {
                        Line {
                            Glyph(9,Sea,Modifier.size(18.dp))
                            Label("Unsicher bei einer Lösung?",Sea,Modifier.weight(1f))
                        }
                        Copy("Tippe auf das Lesezeichen. Unter „Quiz“ → „Gemerkt“ findest du die Aufgabe wieder und kannst die Lösung mit deinen Unterrichtsunterlagen vergleichen.",Milk,14)
                    }
                    Copy("Schriften: Atkinson Hyperlegible Next und Martian Mono, beide SIL Open Font License 1.1. Die Lizenzen liegen der App bei.",size=13)
                }
                Action("Verstanden",icon=5){visible=false}
            }
        }
    }
}

@Composable fun Standings(s:Save,highlight:String?=null) {
    Fold("Lokale Rangliste",if(s.ranking.isEmpty())"Noch keine Punkte" else "Top 30   ·   Rekord "+number(s.high)) {
        if(s.ranking.isEmpty())Copy("Hier stehen deine besten Reisen.")
        val format=remember {java.text.SimpleDateFormat("dd.MM.yy HH:mm",java.util.Locale.GERMANY)}
        for((i,place) in s.ranking.withIndex())key(place.id) {
            val accent=when(i){0->Honey;1->Sea;2->Iris;else->Haze}
            val running=place.id==s.voyage?.id && s.voyage?.over==false
            val active=running || place.id==highlight
            Line(Modifier.background(accent.copy(if(active).17f else .06f),RoundedCornerShape(18.dp)).padding(10.dp)) {
                Label("#"+(i+1),accent)
                Column(Modifier.weight(1f)) {
                    Label(place.pilot+when { running->" · aktiv"; active->" · diese Reise"; else->"" },Milk)
                    if(place.sector>0)Copy("System ${place.sector}",size=12)
                    if(place.at>0)Copy(format.format(java.util.Date(place.at)),size=11)
                }
                Digit(number(place.points),if(place.points.toString().length>8)14 else 19,accent,Modifier.weight(1f,false))
            }
        }
    }
}
