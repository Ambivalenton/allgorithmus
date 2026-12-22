package de.ambivalenton.allgorithmus

import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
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

/** Name, sign and share of the width of each destination. */
private val docks=listOf(Triple("Reise",23,1.03f),Triple("Quiz",1,.93f),Triple("Ergebnisse",2,1.42f))
/** Where the docks begin, as shares of the width, and the end of the last one. */
private val dockEdges=docks.runningFold(0f) { sum,d->sum+d.third }.let { list->list.map { it/list.last() } }
private fun dockEdge(at:Float):Float {
    val x=at.coerceIn(0f,docks.size.toFloat())
    val i=x.toInt().coerceAtMost(docks.size-1)
    return dockEdges[i]+(dockEdges[i+1]-dockEdges[i])*(x-i)
}

/**
 * The dock: three destinations and a drop of light that flows between them. It follows the pages, also under a finger:
 * the front of the drop springs ahead, the back follows more slowly, so it stretches thin while it moves and rounds
 * out again when it arrives.
 */
@Composable fun NavigationPill(at:()->Float,page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val ahead=remember { Animatable(at()) }
    val behind=remember { Animatable(at()) }
    val place by rememberUpdatedState(at)
    LaunchedEffect(calm) {
        snapshotFlow { place() }.collectLatest { x->
            if(calm){ ahead.snapTo(x);behind.snapTo(x);return@collectLatest }
            coroutineScope {
                launch { ahead.animateTo(x,spring(.6f,1100f,.001f)) }
                launch { behind.animateTo(x,spring(.74f,230f,.001f)) }
            }
        }
    }
    val shape=RoundedCornerShape(30.dp)
    Box(modifier.padding(start=14.dp,end=14.dp,bottom=12.dp).widthIn(max=346.dp).fillMaxWidth().clip(shape).background(GlassFill).padding(5.dp)) {
      // The drop is a little nebula: it stretches towards the new tab and keeps its volume, longer means flatter.
      Box(Modifier.matchParentSize().layout { measurable,constraints->
            val w=constraints.maxWidth
            val low=minOf(ahead.value,behind.value)
            val high=maxOf(ahead.value,behind.value)
            val from=dockEdge(low)*w
            val to=dockEdge(high+1)*w
            val h=(constraints.maxHeight*(1f-.26f*(high-low).coerceIn(0f,1f))).roundToInt().coerceAtLeast(1)
            val p=measurable.measure(androidx.compose.ui.unit.Constraints.fixed((to-from).roundToInt().coerceAtLeast(1),h))
            layout(constraints.maxWidth,constraints.maxHeight) { p.place(from.roundToInt(),(constraints.maxHeight-h)/2) }
        }.nebula(Sky,true,.95f,amp=1.4.dp,corner=24.dp,glow=false,seed=7))
      Row {
        docks.forEachIndexed { index,(name,sign,share)->
            val active=page==index
            val ink by animateColorAsState(if(active)NebulaInk else Haze,if(calm)snap() else tween(220),label="Tinte")
            val source=remember { MutableInteractionSource() }
            Row(Modifier.weight(share).heightIn(min=48.dp).springy(source).clip(RoundedCornerShape(24.dp))
                .clickable(source,null) { fx.cue(Cue.TAP);select(index) }
                .clearAndSetSemantics { selected=active;text=androidx.compose.ui.text.AnnotatedString(name);role=Role.Tab }.padding(horizontal=6.dp),
                horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.4f,420f),label="Kippmoment")
                Glyph(sign,ink,Modifier.size(20.dp).graphicsLayer {rotationZ=-16*(1-tip);scaleX=1+.12f*tip;scaleY=scaleX})
                BasicText(name,Modifier.weight(1f,false),androidx.compose.ui.text.TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,
                    shadow=if(active)NebulaShadow else null),maxLines=1,softWrap=false,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(9.sp,15.sp,.25.sp))
            }
        }
      }
    }
}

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

/** The rules of a flight, each with a picture, separated by fluid lines. */
@Composable internal fun HowTo(interest:Int=5) {
    val volt=Volt
    val flare=Flare
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        HowRule(15,volt,"Punkte","Schwere Fragen bringen mehr.") {
            Token("Energie",volt,15);Sign("×");Token("Multiplikator",flare);Sign("=");Token("Punkte",Honey)
        }
        FluidDivider(seed=1)
        HowRule(19,flare,"Serie","Richtige Antworten in Folge zählen mehr.") {
            Token("1.  ×1",Haze);Sign("→");Token("2.  ×1,5",Honey);Sign("→");Token("3.  ×2",flare)
        }
        FluidDivider(seed=2)
        HowRule(32,Sea,"Drei Fächer","Drei verschiedene Fächer in Folge richtig: Multiplikator +3.") {
            for(sub in listOf(Subject.BWL,Subject.NETZWERKE,Subject.PROJEKTE))
                Box(Modifier.size(14.dp).background(subjectTone(sub),CircleShape))
            Sign("=");Token("+3",flare)
        }
        FluidDivider(seed=3)
        HowRule(40,Honey,"Ziel","Erreiche das Ziel, bevor deine Züge aufgebraucht sind. Sonst verlierst du ein Leben.") {}
        FluidDivider(seed=4)
        HowRule(26,Iris,"Module","Sie wirken von links nach rechts. Form = Wirkung, Farbe = Seltenheit.") {
            for(r in Rarity.entries)Token(r.title,rarityColor(r))
        }
        FluidDivider(seed=5)
        HowRule(G.COIN,Honey,"Zinsen","Nach jedem Sieg. Höchstens $interest.") {
            Token("5",Honey,G.COIN);Sign("→");Token("+1",Honey,G.COIN)
        }
    }
}

/** A number with a small caption, without a box. */
@Composable private fun Stat(label:String,value:String,tone:Color,modifier:Modifier=Modifier) {
    Column(modifier,verticalArrangement=Arrangement.spacedBy(2.dp)) {
        Copy(label,size=12)
        Digit(value,18,tone)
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
                            Copy("Ein Projekt von Erik ambivalenton",Milk)
                        }
                    }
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
