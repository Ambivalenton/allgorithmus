@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.tomczyk.lunaut

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*

import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { SoundEnvironment { Lunaut() } }
    }
}

fun number(v:BigInteger):String {
    val digits=v.toString()
    return if(digits.length>12)digits.take(1)+","+digits.substring(1,4)+" × 10^"+(digits.length-1)
    else NumberFormat.getIntegerInstance(Locale.GERMANY).format(v)
}
@Composable fun Title(s:String,size:Int=30,color:Color=Milk,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=FontWeight.Bold,letterSpacing=(-size*.037).sp)
@Composable fun Copy(s:String,color:Color=Haze,size:Int=15,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+6).sp)
@Composable fun Label(s:String,color:Color=Iris,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=18.sp,letterSpacing=.35.sp)
@Composable fun Action(label:String,ready:Boolean=true,tint:Color=Iris,icon:Int=3,click:()->Unit) {
    val source=remember {MutableInteractionSource()}
    val pushed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if(pushed).94f else 1f,if(LocalCalm.current)snap() else spring(.51f,680f),label="Impuls")
    val sound=LocalSound.current
    Button(onClick={
        if(icon==23)sound.cue(Cue.START)
        click()
    },interactionSource=source,modifier=Modifier.fillMaxWidth().heightIn(min=55.dp)
        .graphicsLayer {scaleX=scale;scaleY=scale},enabled=ready,
        shapes=ButtonDefaults.shapes(),colors=ButtonDefaults.buttonColors(containerColor=tint,contentColor=Ink)) {
        Text(label,Modifier.weight(1f),fontSize=17.sp,fontWeight=FontWeight.Bold)
        if(icon>=0)Glyph(icon,Ink)
    }
}
@Composable fun Tool(i:Int,desc:String,tint:Color=Milk,on:Boolean=false,click:()->Unit) {
    val sound=LocalSound.current
    val source=remember {MutableInteractionSource()}
    val pushed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if(pushed)1f else 0f,if(LocalCalm.current)snap() else spring(.52f,740f),label="Knopf")
    FilledIconButton(onClick={sound.cue(Cue.TAP);click()},interactionSource=source,
        modifier=Modifier.size(48.dp).graphicsLayer {
            scaleX=1f-.13f*press;scaleY=scaleX;rotationZ=-16*press
        }.semantics { contentDescription=desc },
        colors=IconButtonDefaults.filledIconButtonColors(containerColor=if(on)Iris else Panel)) {
        Glyph(i,if(on)Ink else tint)
    }
}
@Composable fun Tile(modifier:Modifier=Modifier,tint:Color=Panel,pad:Int=18,content:@Composable ColumnScope.()->Unit) {
    Column(modifier.fillMaxWidth().background(tint,RoundedCornerShape(26.dp)).padding(pad.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Screen(bottom:Int=28,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=10.dp,bottom=bottom.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
}
@Composable fun Line(modifier:Modifier=Modifier,body:@Composable RowScope.()->Unit) {
    Row(modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically,content=body)
}
@Composable fun Fold(label:String,hint:String="",initial:Boolean=false,children:@Composable ColumnScope.()->Unit) {
    var open by rememberSaveable { mutableStateOf(initial) }
    val shape by animateDpAsState(if(open)24.dp else 34.dp,spring(.7f,440f),label="Menü")
    val turn by animateFloatAsState(if(open)180f else 0f,label="Pfeil")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(shape)).background(Panel)) {
        Line(Modifier.clickable { open=!open }.heightIn(min=58.dp).padding(horizontal=18.dp,vertical=10.dp)) {
            Column(Modifier.weight(1f)) {
                Title(label,17)
                if(hint.isNotBlank())Copy(hint,size=13)
            }
            Glyph(4,Iris,Modifier.size(22.dp).rotate(turn))
        }
        AnimatedVisibility(open,enter=expandVertically(spring(.73f,460f))+fadeIn(),exit=shrinkVertically()+fadeOut()) {
            Column(Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=children)
        }
    }
}
@Composable fun Toggle(label:String,checked:Boolean,info:String="",update:(Boolean)->Unit) {
    Line(Modifier.clickable { update(!checked) }.heightIn(min=48.dp)) {
        Column(Modifier.weight(1f)) { Copy(label,Milk,16);if(info.isNotBlank())Copy(info,size=13) }
        Switch(checked,update)
    }
}

@Composable fun Lunaut(vm:Cabin=viewModel()) {
    val s=vm.state
    var lab by rememberSaveable { mutableStateOf(false) }
    var leave by rememberSaveable { mutableStateOf(false) }
    val r=s.round
    BackHandler(lab || r!=null || vm.page==1) {
        when { lab->{lab=false;vm.profilePage=0};r!=null->leave=true;else->vm.page=0 }
    }
    SpaceTheme(s.look,s.calm) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter) {
                val route=when {
                    !vm.ready->"load";lab->"lab"
                    r!=null->"${r.seed}-${r.index}"
                    else->"main"
                }
                AnimatedContent(targetState=s to route,contentKey={it.second},
                    modifier=Modifier.widthIn(max=640.dp).fillMaxSize(),label="Faltung",transitionSpec={
                        if(s.calm)fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        else (scaleIn(spring(.72f,360f),initialScale=.86f)+fadeIn(tween(230))+
                            slideInVertically(spring(.78f,410f)){ it/9 }) togetherWith
                            (shrinkVertically(tween(190),shrinkTowards=Alignment.CenterVertically)+fadeOut(tween(140)))
                    }) { (saved,dest)->
                    when(dest) {
                        "load"->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){ CircularProgressIndicator() }
                        "lab"->Lab(vm){lab=false;vm.profilePage=0}
                        "main"->MainPages(vm,saved){lab=true}
                        else->ExercisePage(vm,saved){leave=true}
                    }
                }
                var takingTime by remember { mutableStateOf(false) }
            LaunchedEffect(vm.busy) {
                if(vm.busy){kotlinx.coroutines.delay(325);takingTime=true}else takingTime=false
            }
            if(vm.busy && takingTime && vm.ready)WaveTrack(1f,Modifier.align(Alignment.TopCenter))
            }
            if(leave && r!=null)AlertDialog(onDismissRequest={leave=false},
                title={Title(if(r.game)"Reise aufgeben?" else "Quiz beenden?",23)},
                text={Copy(if(r.game)"Beim Schließen der App bleibt die Reise gespeichert. Aufgeben beendet den ganzen Lauf. Der Rekord bleibt." else "Alle bisherigen Antworten bleiben im Lernprofil.")},
                dismissButton={TextButton({leave=false}){Text("Weiterlernen")}},
                confirmButton={TextButton({leave=false;if(r.game)vm.retire() else vm.endQuiz()}){Text(if(r.game)"Aufgeben" else "Beenden",color=Rose)}})
            vm.issue?.let { message->
                AlertDialog(onDismissRequest={vm.issue=null},title={Title("Hinweis",22)},text={Copy(message)},
                    confirmButton={TextButton({vm.issue=null;if(!vm.ready)vm.load()}){Text(if(vm.ready)"Schließen" else "Neu laden")}})
            }
    }
}
@Composable private fun MainPages(vm:Cabin,s:Save,lab:()->Unit) {
    val fx=LocalSound.current
    val pager=rememberPagerState(vm.page){2}
    val scope=rememberCoroutineScope()
    LaunchedEffect(vm.page){if(vm.page!=pager.currentPage)pager.animateScrollToPage(vm.page)}
    LaunchedEffect(pager.settledPage){vm.page=pager.settledPage}
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager,modifier=Modifier.fillMaxSize().padding(bottom=86.dp),verticalAlignment=Alignment.Top) { page->
            if(page==0) {
                val f=s.flight
                val route=routeFor(f)
                AnimatedContent(s,contentKey={routeFor(it.flight)},transitionSpec={
                    (slideInHorizontally(spring(.8f,420f)){it/3}+fadeIn()) togetherWith (scaleOut(targetScale=.78f)+fadeOut())
                },label=route){ data->
                    val flight=data.flight
                    if(flight==null)Home(vm,data,lab) else Journey(vm,flight,lab)
                }
            } else Quiz(vm,lab)
        }
        val pillColor=Iris
        val progress by animateFloatAsState(pager.currentPage.toFloat(),spring(.64f,340f),label="Ziel")
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom=14.dp).width(264.dp).shadow(14.dp,CircleShape)
            .background(Loft,CircleShape).border(1.dp,Milk.copy(.1f),CircleShape).padding(6.dp)
            .drawBehind {
                val w=size.width/2
                val d=(.5f-absDistance(progress))*w*.19f
                drawRoundRect(pillColor,androidx.compose.ui.geometry.Offset(progress*w-d,0f),
                    androidx.compose.ui.geometry.Size(w+2*d,size.height),androidx.compose.ui.geometry.CornerRadius(size.height/2))
            }) {
            listOf("Reise","Quiz").forEachIndexed { index,name->
                val active=pager.currentPage==index
                val tint=if(active)Ink else Haze
                Row(Modifier.weight(1f).heightIn(min=50.dp).clip(CircleShape).semantics { selected=active }
                    .clickable { fx.cue(Cue.TAP); scope.launch { pager.animateScrollToPage(index) } },
                    horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    val tip by animateFloatAsState(if(active)1f else 0f,if(s.calm)snap() else spring(.45f,400f),label="Kippmoment")
                    Glyph(index,tint,Modifier.size(22.dp).graphicsLayer { rotationZ=-14*(1-tip);scaleX=1+.13f*tip;scaleY=scaleX })
                    Text(name,color=tint,fontWeight=FontWeight.Bold)
                }
            }
        }
    }
}
private fun absDistance(x:Float)=kotlin.math.abs(x-.5f)
private fun routeFor(f:Flight?)=when { f==null->"start";f.dead->"over";f.cleared->"win";f.shopping->"shop";f.route==Moon.LAB->"cipher";else->"map${f.sector}" }
@Composable fun Brand(lab:()->Unit) {
    Line {
        Glyph(0,Iris,Modifier.size(32.dp))
        Title("Lunaut",26,modifier=Modifier.weight(1f))
        Tool(2,"Lernprofil und Pakete",Iris,click=lab)
    }
}

@Composable fun Home(vm:Cabin,s:Save,lab:()->Unit) {
    var current by rememberSaveable { mutableIntStateOf(0) }
    val chosen=Pilot.entries[current]
    val fx=LocalSound.current
    Screen(16) {
        Line {
            Glyph(0,Iris,Modifier.size(32.dp))
            Title("Lunaut",26,modifier=Modifier.weight(1f))
            Tool(2,"Lernprofil und Pakete",Iris){vm.profilePage=0;lab()}
            Tool(17,"Design und Bewegung"){vm.profilePage=2;lab()}
        }
        Line {
            Title("Sternenreise",33,modifier=Modifier.weight(1f))
            Glyph(11,Honey);Title(number(s.high),18,Honey)
        }
        Box(Modifier.fillMaxWidth().heightIn(max=230.dp).aspectRatio(1.96f),contentAlignment=Alignment.Center) {
            Sky(Modifier.fillMaxSize())
            AnimatedContent(chosen,transitionSpec={
                (scaleIn(spring(.58f,255f),initialScale=.4f)+fadeIn()) togetherWith (scaleOut(targetScale=.55f)+fadeOut())
            },label="Cockpit"){p->Mascot(p,Modifier.fillMaxHeight(.95f).aspectRatio(1f))}
        }
        Tile {
            Line {
                Column(Modifier.weight(1f)) {
                    Label("PILOT",palette[current])
                    Title(chosen.title,28)
                }
                Pilot.entries.forEachIndexed { i,p->
                    val radius by animateDpAsState(if(i==current)18.dp else 28.dp,spring(.55f,380f),label="Helm")
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(radius)).background(if(i==current)palette[i].copy(.25f) else Loft)
                        .border(if(i==current)2.dp else 0.dp,if(i==current)palette[i] else Color.Transparent,RoundedCornerShape(radius))
                        .semantics {contentDescription=p.title;selected=current==i}.clickable { fx.cue(Cue.TAP); current=i }) { Mascot(p,Modifier.fillMaxSize().padding(3.dp),false) }
                }
            }
            AnimatedContent(chosen,label="Talent") { Copy(it.power,size=14) }
            Toggle("Hardcore",s.hardcore,"Ohne Antwortvorgaben"){vm.opt(hard=it)}
        }
        Action(if(vm.hasGame)"Reise starten" else "Katalog fehlt",vm.hasGame && !vm.busy,palette[current],23){vm.launch(chosen)}
        DailyBadge(s){vm.profilePage=0;lab()}
        if(!vm.hasGame)Copy("In diesem Build kannst du über das Lernprofil eigene Pakete ins Quiz laden.")
        Fold("So funktioniert die Reise") {
            Copy("Besuche jede Umlaufbahn einmal. Wähle dort den Planeten mit Shop oder einen seiner Monde. Sobald alle Ziele erledigt sind, forderst du eine Sonne heraus.")
            Copy("Treffer bringen Kristalle. Jede dritte richtige Antwort steigert den Faktor. Module können sich gegenseitig verstärken. Nach einem Sieg verdoppelt sich die Punktebasis.")
            Copy("Mit jedem System werden Aufgaben länger, Zeitlimits enger und die Auswahl seltener. Ein seltenes schwarzes Loch fordert fast perfekte Antworten.")
        }
    }
}
