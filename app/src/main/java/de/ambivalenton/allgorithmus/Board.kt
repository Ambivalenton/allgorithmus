package de.ambivalenton.allgorithmus

import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/**
 * The dock: two destinations and a drop of light that flows between them. The front of the drop springs ahead,
 * the back follows more slowly, so it stretches thin while it moves and rounds out again when it arrives.
 */
@Composable fun NavigationPill(page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val lead by animateFloatAsState(page.toFloat(),if(calm)snap() else spring(.62f,900f),label="Tropfen vorn")
    val tail by animateFloatAsState(page.toFloat(),if(calm)snap() else spring(.78f,170f),label="Tropfen hinten")
    val shape=RoundedCornerShape(30.dp)
    Box(modifier.padding(bottom=12.dp).width(232.dp).clip(shape).background(GlassFill).padding(5.dp)) {
      // The drop is a little nebula: it stretches towards the new tab and keeps its volume, longer means flatter.
      Box(Modifier.matchParentSize().layout { measurable,constraints->
            val w=constraints.maxWidth/2f
            val from=minOf(lead,tail)*w
            val to=(maxOf(lead,tail)+1)*w
            val stretch=((to-from)/w-1f).coerceIn(0f,1f)
            val h=(constraints.maxHeight*(1f-.26f*stretch)).roundToInt().coerceAtLeast(1)
            val p=measurable.measure(androidx.compose.ui.unit.Constraints.fixed((to-from).roundToInt().coerceAtLeast(1),h))
            layout(constraints.maxWidth,constraints.maxHeight) { p.place(from.roundToInt(),(constraints.maxHeight-h)/2) }
        }.nebula(Sky,true,.95f,amp=1.4.dp,corner=24.dp,glow=false,seed=7))
      Row {
        listOf("Reise","Quiz").forEachIndexed { index,name->
            val active=page==index
            val ink by animateColorAsState(if(active)NebulaInk else Haze,if(calm)snap() else tween(220),label="Tinte")
            Row(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(24.dp))
                .clickable { fx.cue(Cue.TAP);select(index) }
                .clearAndSetSemantics { selected=active;text=androidx.compose.ui.text.AnnotatedString(name);role=Role.Tab },
                horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.4f,420f),label="Kippmoment")
                Glyph(if(index==0)23 else 1,ink,Modifier.size(20.dp).graphicsLayer {rotationZ=-16*(1-tip);scaleX=1+.12f*tip;scaleY=scaleX})
                Text(name,color=ink,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,
                    style=androidx.compose.ui.text.TextStyle(shadow=if(active)NebulaShadow else null))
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
@Composable fun Board(vm:Cabin,v:Voyage,close:()->Unit,giveUp:()->Unit,quiz:()->Unit={vm.page=1}) {
    var detail by remember { mutableStateOf<Owned?>(null) }
    detail?.let { m->ModuleSheet(vm,v,m){detail=null} }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val calm=LocalCalm.current
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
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
            AnimatedContent(tab,Modifier.fillMaxWidth().weight(1f,false),transitionSpec={
                val dir=if(targetState>initialState)1 else -1
                if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
                else (slideInHorizontally(tween(260,easing=FastOutSlowInEasing)) { it/4*dir }+fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220,easing=FastOutSlowInEasing)) { -it/4*dir }+fadeOut(tween(140)))
            },label="Bordcomputer") { page->
                Column(Modifier.fillMaxWidth().nestedScroll(SheetGuard).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    when(page) {
                        0->{
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                Stat("System","${v.system}",Milk,Modifier.weight(1f))
                                Stat("Schub",short(v.score.toDouble()),Honey,Modifier.weight(1f))
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) { Copy("Hüllen",size=12); Hulls(v) }
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) { Copy("Funken",size=12); Funds(v.funds) }
                            }
                            if(v.comet>0)Copy("Kometenstufe ${v.comet}: "+cometRules.take(v.comet).joinToString(" · "),Rose,13)
                            Label("Module · ${v.modules.size}/${v.slots}",Haze)
                            if(v.modules.isEmpty())Copy("Noch keine Module. Im Shop findest du die ersten.",size=13)
                            ModuleRail(vm,v,v.fight?.active?.let { it<0 } ?: true){detail=it}
                            ToolShelf(vm,v,-1,false)
                            Label("Sternkarten",Haze)
                            StarLevels(v)
                            if(v.vouchers.isNotEmpty())Copy("Gutscheine · "+v.vouchers.joinToString { it.title },Milk,13)
                            if(v.revenge.isNotEmpty())Copy("${v.revenge.size} Revanche-Karten warten auf dich.",Rose,13)
                        }
                        1->{
                            Copy("Schub = Energie × Multiplikator. Die Karte bringt Grundenergie und einen Grundmultiplikator, schwerere Formate mehr.",Milk,14)
                            Copy("Mischung: Drei richtige Karten aus drei verschiedenen Fächern hintereinander geben Multiplikator +3. Die Farbe einer Karte zeigt ihr Fach.",Milk,14)
                            Copy("Serie: Zwei richtige Antworten in Folge geben Multiplikator ×1,5, ab drei ×2. Ein Fehler setzt die Serie zurück.",Milk,14)
                            Copy("Ziele: Sie passen sich dir an. Übertriffst du sie deutlich, steigen sie etwas, nach knappen Siegen und Niederlagen sinken sie. Jedes Ziel ist mit deinen Karten erreichbar, wenn alle Antworten stimmen.",Milk,14)
                            Copy("Module wirken danach von links nach rechts. Die Reihenfolge zählt.",Milk,14)
                            Copy("Zinsen: Nach jedem Sieg gibt es pro fünf gesparte Funken einen dazu, höchstens ${v.interestCap}.",Milk,14)
                        }
                        else->{
                            AudioOptions()
                            Toggle("Weniger Bewegung",vm.state.calm){vm.opt(calm=it)}
                            Standings(vm.state)
                            AboutAllgorithmus()
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                TextButton({close();giveUp()},enabled=!vm.busy) {
                    Glyph(6,Rose,Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reise aufgeben",color=Rose)
                }
                Spacer(Modifier.weight(1f))
                TextButton({ if(!vm.busy){close();quiz()} }) {
                    Glyph(1,Iris,Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Zum Quiz",color=Iris)
                }
            }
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
        if(s.ranking.isEmpty())Copy("Dein erster Schub trägt die Reise hier ein.")
        val format=remember {java.text.SimpleDateFormat("dd.MM.yy HH:mm",java.util.Locale.GERMANY)}
        for((i,place) in s.ranking.withIndex())key(place.id) {
            val accent=when(i){0->Honey;1->Sea;2->Iris;else->Haze}
            val running=place.id==s.voyage?.id && s.voyage?.over==false
            val active=running || place.id==highlight
            Line(Modifier.background(accent.copy(if(active).17f else .06f),RoundedCornerShape(18.dp)).padding(10.dp)) {
                Label("#"+(i+1),accent)
                Column(Modifier.weight(1f)) {
                    Label(place.pilot+when { running->" · aktiv"; active->" · dieser Flug"; else->"" },Milk)
                    if(place.sector>0)Copy("System ${place.sector}",size=12)
                    if(place.at>0)Copy(format.format(java.util.Date(place.at)),size=11)
                }
                Digit(number(place.points),if(place.points.toString().length>8)14 else 19,accent,Modifier.weight(1f,false))
            }
        }
    }
}
