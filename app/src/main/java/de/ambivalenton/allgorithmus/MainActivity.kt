@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.ambivalenton.allgorithmus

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
import androidx.compose.ui.text.TextStyle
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
        setContent { SoundEnvironment { Allgorithmus() } }
    }
}

fun number(v:BigInteger):String {
    val digits=v.toString()
    return if(digits.length>12)digits.take(1)+","+digits.substring(1,4)+" × 10^"+(digits.length-1)
    else NumberFormat.getIntegerInstance(Locale.GERMANY).format(v)
}
fun number(x:Double)=number(thrust(x))
/** Short form for tight spaces: 1,2 Tsd., 3,4 Mio. */
fun short(x:Double):String {
    val f=NumberFormat.getNumberInstance(Locale.GERMANY).apply { maximumFractionDigits=1 }
    return when {
        x>=1e12->number(x)
        x>=1e9->f.format(x/1e9)+" Mrd."
        x>=1e6->f.format(x/1e6)+" Mio."
        x>=1e4->f.format(x/1e3)+" Tsd."
        else->number(x)
    }
}
val digits=TextStyle(fontFamily=Grotesk,fontFeatureSettings="tnum")

@Composable fun Title(s:String,size:Int=30,color:Color=Milk,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=FontWeight.Bold,letterSpacing=(-size*.03).sp,fontFamily=Grotesk)
@Composable fun Copy(s:String,color:Color=Haze,size:Int=15,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+6).sp)
@Composable fun Label(s:String,color:Color=Iris,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=18.sp,letterSpacing=.35.sp,fontFamily=Grotesk)
/** Numbers keep their width while they count, so nothing jumps. */
@Composable fun Digit(s:String,size:Int=20,color:Color=Milk,modifier:Modifier=Modifier)=
    Text(s,modifier,color,style=digits,fontSize=size.sp,lineHeight=(size+4).sp,fontWeight=FontWeight.Bold,maxLines=1)
@Composable fun Pill(s:String,color:Color,modifier:Modifier=Modifier,filled:Boolean=false) {
    Text(s,modifier.background(if(filled)color else color.copy(.15f),CircleShape).padding(horizontal=10.dp,vertical=4.dp),
        if(filled)Ink else color,fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.SemiBold,fontFamily=Grotesk,maxLines=1)
}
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
        Text(label,Modifier.weight(1f),fontSize=17.sp,fontWeight=FontWeight.Bold,fontFamily=Grotesk)
        if(icon>=0)Glyph(icon,Ink)
    }
}
@Composable fun Knob(i:Int,desc:String,tint:Color=Milk,on:Boolean=false,click:()->Unit) {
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
    Fold(label,hint,open,{open=!open},children)
}
@Composable internal fun Fold(label:String,hint:String,open:Boolean,onToggle:()->Unit,children:@Composable ColumnScope.()->Unit) {
    val shape by animateDpAsState(if(open)24.dp else 34.dp,spring(.7f,440f),label="Menü")
    val turn by animateFloatAsState(if(open)180f else 0f,label="Pfeil")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(shape)).background(Panel)) {
        Line(Modifier.clickable(onClick=onToggle).heightIn(min=58.dp).padding(horizontal=18.dp,vertical=10.dp)) {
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

@Composable fun Allgorithmus(vm:Cabin=viewModel()) {
    val s=vm.state
    var lab by rememberSaveable { mutableStateOf(false) }
    var leave by rememberSaveable { mutableStateOf(false) }
    val r=s.round
    val dossierId=r?.current?.let { vm.mind.byId[it]?.dossier?.id }
    val dossierView=rememberSaveable(r?.seed,dossierId,saver=DossierViewState.Saver){DossierViewState()}
    val deck=LocalSound.current
    val v=s.voyage
    val theme=v?.fight?.takeIf { v.phase==Phase.FIGHT && it.rival>=0 }?.rival ?: -1
    LaunchedEffect(deck,theme){deck.selectTheme(theme)}
    BackHandler(lab || r!=null || vm.page==1) {
        when { lab->{lab=false;vm.profilePage=0};r!=null->leave=true;else->vm.resumeTrip() }
    }
    SpaceTheme(s.look,s.calm) {
        CompositionLocalProvider(LocalWave provides drift(2850)) {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter) {
                val route=when {
                    !vm.ready->"load";lab->"lab"
                    r!=null->"${r.seed}-${r.index}"
                    else->"main"
                }
                AnimatedContent(targetState=s to route,contentKey={it.second},
                    modifier=Modifier.widthIn(max=640.dp).fillMaxSize(),label="Faltung",transitionSpec={
                        if(s.calm)fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                        else (scaleIn(spring(.72f,360f),initialScale=.9f)+fadeIn(tween(230))+
                            slideInVertically(spring(.78f,410f)){ it/12 }) togetherWith
                            (scaleOut(tween(190),targetScale=.96f)+fadeOut(tween(140)))
                    }) { (saved,dest)->
                    when(dest) {
                        "load"->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){ CircularProgressIndicator() }
                        "lab"->Lab(vm){lab=false;vm.profilePage=0}
                        "main"->MainPages(vm,saved){lab=true}
                        else->ExercisePage(vm,saved,dossierView){leave=true}
                    }
                }
                var takingTime by remember { mutableStateOf(false) }
                LaunchedEffect(vm.busy) {
                    if(vm.busy){kotlinx.coroutines.delay(325);takingTime=true}else takingTime=false
                }
                if(vm.busy && takingTime && vm.ready)WaveTrack(1f,Modifier.align(Alignment.TopCenter))
            }
        }
        if(leave && r!=null)AlertDialog(onDismissRequest={leave=false},
            title={Title(if(r.game)"Reise aufgeben?" else if(r.exam.isNotBlank())"Probe abbrechen?" else "Quiz beenden?",23)},
            text={Copy(if(r.game)"Die Reise bleibt gespeichert, auch wenn du die App schließt. Aufgeben beendet den ganzen Lauf. Rangliste und Rekord bleiben."
                else "Alle bisherigen Antworten bleiben im Lernprofil.")},
            dismissButton={TextButton({leave=false}){Text("Weiterlernen")}},
            confirmButton={TextButton({leave=false;if(r.game)vm.retire() else vm.endQuiz()}){Text(if(r.game)"Aufgeben" else "Beenden",color=Rose)}})
        vm.issue?.let { message->
            AlertDialog(onDismissRequest={vm.issue=null},title={Title("Hinweis",22)},text={Copy(message)},
                confirmButton={TextButton({vm.issue=null;if(!vm.ready)vm.load()}){Text(if(vm.ready)"Schließen" else "Neu laden")}})
        }
    }
}
@Composable private fun MainPages(vm:Cabin,s:Save,lab:()->Unit) {
    val pager=rememberPagerState(vm.page){2}
    val scope=rememberCoroutineScope()
    val fighting=s.voyage?.phase==Phase.FIGHT
    LaunchedEffect(vm.page) { if(vm.page!=pager.currentPage)pager.scrollToPage(vm.page) }
    LaunchedEffect(pager.settledPage){if(!pager.isScrollInProgress)vm.page=pager.settledPage}
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager,userScrollEnabled=!fighting,modifier=Modifier.fillMaxSize().padding(bottom=82.dp),verticalAlignment=Alignment.Top) { page->
            if(page==0)Journey(vm,s,lab) else Quiz(vm,lab)
        }
        NavigationPill(pager.currentPage,Modifier.align(Alignment.BottomCenter)) { index->
            if(index==0 && s.parked!=null)vm.resumeTrip()
            else scope.launch {pager.animateScrollToPage(index)}
        }
    }
}
private fun routeOf(v:Voyage?)=when {
    v==null->"hangar"
    v.phase==Phase.MAP->"map-${v.system}-${v.stop}-${v.pack!=null}"
    v.phase==Phase.SHOP->"shop-${v.system}-${v.stop}"
    else->v.phase.name+v.system+"-"+v.stop
}
@Composable fun Journey(vm:Cabin,s:Save,lab:()->Unit) {
    AnimatedContent(s,contentKey={routeOf(it.voyage)},transitionSpec={
        if(s.calm)fadeIn(tween(90)) togetherWith fadeOut(tween(70))
        else (slideInHorizontally(spring(.8f,420f)){it/4}+fadeIn()) togetherWith (scaleOut(targetScale=.86f)+fadeOut())
    },label="Reise") { data->
        val v=data.voyage
        when {
            v==null->Hangar(vm,data,lab)
            v.phase==Phase.MAP->StarMap(vm,data,v,lab)
            v.phase==Phase.FIGHT->Table(vm,data,v,lab)
            v.phase==Phase.RESULT->Debrief(vm,v)
            v.phase==Phase.ROUTE->Crossroads(vm,v)
            v.phase==Phase.MOON->MoonView(vm,v)
            v.phase==Phase.SHOP->ShopView(vm,data,v)
            else->RunSummary(vm,data,v)
        }
    }
}
@Composable fun AllgorithmusMark() {
    Image(androidx.compose.ui.res.painterResource(R.drawable.allgorithmus),null,Modifier.size(44.dp))
}
