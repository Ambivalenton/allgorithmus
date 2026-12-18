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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog

/** The dock: two destinations on a glass bar, the active one lit from below. */
@Composable fun NavigationPill(page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val color=Iris
    val progress by animateFloatAsState(page.toFloat(),if(calm)snap() else spring(.64f,340f),label="Ziel")
    val shape=RoundedCornerShape(24.dp)
    Row(modifier.padding(bottom=12.dp).width(236.dp).clip(shape).background(GlassFill).border(1.dp,Hairline,shape).padding(5.dp)
        .drawBehind {
            val w=size.width/2
            val stretch=(.5f-kotlin.math.abs(progress-.5f))*w*.22f
            val x=progress*w-stretch
            val width=w+2*stretch
            drawRoundRect(Brush.verticalGradient(listOf(color.copy(.10f),color.copy(.30f))),Offset(x,0f),Size(width,size.height),CornerRadius(19.dp.toPx()))
            drawRoundRect(color,Offset(x+width*.3f,size.height-3.dp.toPx()),Size(width*.4f,3.dp.toPx()),CornerRadius(2.dp.toPx()))
        }) {
        listOf("Reise","Quiz").forEachIndexed { index,name->
            val active=page==index
            val tint=if(active)Milk else Haze
            Row(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(19.dp))
                .clickable { fx.cue(Cue.TAP);select(index) }
                .clearAndSetSemantics { selected=active;text=androidx.compose.ui.text.AnnotatedString(name);role=Role.Tab },
                horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.45f,400f),label="Kippmoment")
                Glyph(if(index==0)23 else 1,if(active)color else Haze,Modifier.size(20.dp).graphicsLayer {rotationZ=-14*(1-tip);scaleX=1+.13f*tip;scaleY=scaleX})
                Text(name.uppercase(),color=tint,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=11.sp,letterSpacing=1.1.sp)
            }
        }
    }
}

/** The on-board computer: equipment, rules of the run, sound and help. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Board(vm:Cabin,v:Voyage,close:()->Unit,giveUp:()->Unit,quiz:()->Unit={vm.page=1}) {
    var detail by remember { mutableStateOf<Owned?>(null) }
    detail?.let { m->ModuleSheet(vm,v,m){detail=null} }
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Line {
                Mascot(v.pilot,Modifier.size(50.dp))
                Column(Modifier.weight(1f)) {
                    Title(v.pilot.title,21)
                    Label(v.pilot.species,Haze)
                }
                TextButton({close();giveUp()},enabled=!vm.busy) {
                    Text("Reise aufgeben",color=Rose)
                    Spacer(Modifier.width(6.dp))
                    Glyph(6,Rose,Modifier.size(22.dp))
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f,false).verticalScroll(rememberScrollState()).padding(vertical=10.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Copy(v.pilot.power,Milk,14)
                Tile(tint=Loft,pad=14) {
                    Line { Copy("System",modifier=Modifier.weight(1f)); Digit("${v.system}",17) }
                    Line { Copy("Hüllen",modifier=Modifier.weight(1f)); Hulls(v) }
                    Line { Copy("Funken · Zinsdeckel ${v.interestCap}",modifier=Modifier.weight(1f)); Funds(v.funds) }
                    Line { Copy("Schub gesamt",modifier=Modifier.weight(1f)); Digit(number(v.score),17,Honey) }
                    if(v.comet>0)Copy("Kometenstufe ${v.comet}: "+cometRules.take(v.comet).joinToString(" · "),Rose,13)
                }
                Label("MODULE · ${v.modules.size}/${v.slots}",Haze)
                if(v.modules.isEmpty())Copy("Noch keine Module. Im Shop findest du die ersten.",size=13)
                ModuleRail(vm,v,v.fight?.active?.let { it<0 } ?: true){detail=it}
                ToolShelf(vm,v,-1,false)
                Label("STERNKARTEN",Haze)
                StarLevels(v)
                if(v.vouchers.isNotEmpty()) {
                    Label("GUTSCHEINE",Haze)
                    for(g in v.vouchers)Copy(g.title+" · "+g.text,Milk,14)
                }
                if(v.revenge.isNotEmpty())Copy("${v.revenge.size} Revanche-Karten warten auf dich.",Rose,14)
                Fold("So zündest du") {
                    Copy("Schub = Energie × Fokus. Die Karte bringt Grundenergie und Grundfokus, schwerere Formate mehr.",Milk,14)
                    Copy("Mischung: Drei richtige Karten aus drei verschiedenen Fächern hintereinander geben +3 Fokus. Die Farbe einer Karte zeigt ihr Fach.",Milk,14)
                    Copy("Serie: Zwei richtige Antworten in Folge geben ×1,5 Fokus, ab drei ×2. Ein Fehler setzt die Serie zurück, „Weiß ich nicht“ nicht.",Milk,14)
                    Copy("Module wirken danach von links nach rechts. Reihenfolge zählt.",Milk,14)
                }
                Fold("Musik & Bewegung") {
                    AudioOptions()
                    Toggle("Weniger Bewegung",vm.state.calm){vm.opt(calm=it)}
                }
                Standings(vm.state)
                AboutAllgorithmus()
            }
            NavigationPill(0) { if(!vm.busy){close();if(it==1)quiz()} }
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
                    Copy("Schrift: Space Grotesk, SIL Open Font License 1.1. Die Lizenz liegt der App bei.",size=13)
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
