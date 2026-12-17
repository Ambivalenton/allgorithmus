package de.tomczyk.allgorithmus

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

@Composable fun NavigationPill(page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val color=Iris
    val progress by animateFloatAsState(page.toFloat(),if(calm)snap() else spring(.64f,340f),label="Ziel")
    Row(modifier.padding(bottom=14.dp).width(264.dp).shadow(14.dp,CircleShape)
        .background(Loft,CircleShape).border(1.dp,Milk.copy(.1f),CircleShape).padding(6.dp)
        .drawBehind {
            val w=size.width/2
            val d=(.5f-kotlin.math.abs(progress-.5f))*w*.19f
            drawRoundRect(color,Offset(progress*w-d,0f),Size(w+2*d,size.height),CornerRadius(size.height/2))
        }) {
        listOf("Reise","Quiz").forEachIndexed { index,name->
            val active=page==index
            val tint=if(active)Ink else Haze
            Row(Modifier.weight(1f).heightIn(min=50.dp).clip(CircleShape).semantics {selected=active}
                .clickable { fx.cue(Cue.TAP);select(index) },
                horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.45f,400f),label="Kippmoment")
                Glyph(index,tint,Modifier.size(22.dp).graphicsLayer {rotationZ=-14*(1-tip);scaleX=1+.13f*tip;scaleY=scaleX})
                Text(name,color=tint,fontWeight=FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Board(vm:Cabin,f:Flight,close:()->Unit,giveUp:()->Unit,
                      quiz:()->Unit={vm.page=1},content:@Composable ColumnScope.()->Unit={}) {
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel,
        sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Line {
                Mascot(f.pilot,Modifier.size(46.dp))
                Spacer(Modifier.weight(1f))
                TextButton({close();giveUp()},enabled=!vm.busy) {
                    Text("Reise aufgeben",color=Rose)
                    Spacer(Modifier.width(6.dp))
                    Glyph(6,Rose,Modifier.size(22.dp))
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f,false).verticalScroll(rememberScrollState()).padding(vertical=10.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Title(f.pilot.title+" · System "+f.sector,23)
                Label("${f.bag.size}/${f.capacity} Module   ·   Serie ${f.combo}   ·   ${f.stage.label}",Sea)
                Copy(f.pilot.power,Milk,14)
                if(f.message.isNotBlank() && f.bag.none {f.message.startsWith(itemName(it))})Copy(f.message,if(f.missed)Rose else Sea)
                if(f.bag.isNotEmpty())ModuleTray(f)
                Fold("Musik & Bewegung") {
                    AudioOptions()
                    Toggle("Weniger Bewegung",vm.state.calm){vm.opt(calm=it)}
                }
                Standings(vm.state)
                content()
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
                            Copy("Ein Projekt von Erik Tomczyk",Milk)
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
                }
                Action("Verstanden",icon=5){visible=false}
            }
        }
    }
}

@Composable fun Standings(s:Save) {
    Fold("Lokale Rangliste",if(s.ranking.isEmpty())"Noch keine Punkte" else "Top 30   ·   Rekord "+number(s.high)) {
        if(s.ranking.isEmpty())Copy("Dein erster Treffer trägt die Reise hier ein.")
        val format=remember {java.text.SimpleDateFormat("dd.MM.yy HH:mm",java.util.Locale.GERMANY)}
        for((i,place) in s.ranking.withIndex())key(place.id) {
            val accent=when(i){0->Honey;1->Sea;2->Iris;else->Haze}
            val active=place.id==s.flight?.runId && s.flight?.dead==false
            Line(Modifier.background(accent.copy(if(active).17f else .06f),RoundedCornerShape(18.dp)).padding(10.dp)) {
                Label("#"+(i+1),accent)
                Column(Modifier.weight(1f)) {
                    Label(place.pilot+if(active)" · aktiv" else "",Milk)
                    if(place.sector>0)Copy("System ${place.sector}",size=12)
                    if(place.at>0)Copy(format.format(java.util.Date(place.at)),size=11)
                }
                Title(number(place.points),if(place.points.toString().length>8)14 else 19,accent,Modifier.weight(1f,false))
            }
        }
    }
}
