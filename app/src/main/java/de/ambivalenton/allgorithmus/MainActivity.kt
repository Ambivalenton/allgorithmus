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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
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
/** Big numbers in the display face; tabular figures keep their width while they count. */
val numerals=TextStyle(fontFamily=Display,fontFeatureSettings="tnum")
private val bright @Composable get()=Night.luminance()>.5f

/**
 * Headings in the wide display face; long words shrink instead of breaking in the middle.
 * Sentences such as questions stay in the text face, where they read best.
 */
@Composable fun Title(s:String,size:Int=30,color:Color=Milk,modifier:Modifier=Modifier,prose:Boolean=s.length>40) {
    if(prose) {
        Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+5).sp,fontWeight=FontWeight.Bold,letterSpacing=(-size*.02).sp,fontFamily=Grotesk)
        return
    }
    val px=size*.84f
    BasicText(s,modifier,TextStyle(color=color,fontFamily=Display,fontWeight=if(size>=24)FontWeight.Bold else FontWeight.SemiBold,
        fontSize=px.sp,lineHeight=(px*1.2f).sp,letterSpacing=(-px*.015f).sp),
        maxLines=if(s.trim().contains(' '))2 else 1,autoSize=TextAutoSize.StepBased((px*.55f).sp,px.sp,.5.sp))
}
@Composable fun Copy(s:String,color:Color=Haze,size:Int=15,modifier:Modifier=Modifier)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+6).sp)
/** Capital labels become tracked display type, mixed case stays in the text face. */
@Composable fun Label(s:String,color:Color=Iris,modifier:Modifier=Modifier) {
    if(s.any { it.isLetter() } && s.none { it.isLowerCase() })
        Text(s,modifier,color,fontFamily=Display,fontWeight=FontWeight.SemiBold,fontSize=10.5.sp,lineHeight=15.sp,letterSpacing=1.1.sp)
    else Text(s,modifier,color,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=18.sp,letterSpacing=.35.sp,fontFamily=Grotesk)
}
/** Numbers keep their width while they count, so nothing jumps. */
@Composable fun Digit(s:String,size:Int=20,color:Color=Milk,modifier:Modifier=Modifier)=
    Text(s,modifier,color,style=numerals,fontSize=(size*.84f).sp,lineHeight=(size+4).sp,fontWeight=FontWeight.Bold,maxLines=1,
        letterSpacing=(-size*.02f).sp)
@Composable fun Pill(s:String,color:Color,modifier:Modifier=Modifier,filled:Boolean=false) {
    val shape=RoundedCornerShape(8.dp)
    Text(s,modifier.clip(shape).background(if(filled)Brush.verticalGradient(listOf(lerp(color,Color.White,.18f),color))
        else SolidColor(color.copy(.14f))).border(1.dp,color.copy(if(filled)0f else .32f),shape).padding(horizontal=9.dp,vertical=3.dp),
        if(filled)Ink else color,fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.SemiBold,fontFamily=Grotesk,maxLines=1)
}

/** A key: a darker edge below and a gradient face that sinks onto it while pressed. */
internal fun Modifier.keycap(face:Color,edge:Color,ready:Boolean,glow:Boolean,press:()->Float,radius:Dp=18.dp,depth:Dp=5.dp)=drawBehind {
    val d=depth.toPx()
    val r=CornerRadius(radius.toPx())
    val top=d*press()
    val body=Size(size.width,size.height-d)
    if(glow)drawOval(Brush.radialGradient(listOf(face.copy(.34f),Color.Transparent),Offset(size.width/2,size.height-d),size.width*.5f),
        Offset(-size.width*.04f,size.height*.35f),Size(size.width*1.08f,size.height*.9f))
    drawRoundRect(edge,Offset(0f,d),body,r)
    drawRoundRect(Brush.verticalGradient(listOf(lerp(face,Color.White,if(ready).24f else 0f),face),top,top+body.height),Offset(0f,top),body,r)
    val inset=1.5.dp.toPx()
    drawRoundRect(Color.White.copy(if(ready).3f else .06f),Offset(inset,top+inset),Size(body.width-2*inset,body.height-2*inset),
        CornerRadius(r.x-inset),style=Stroke(1.dp.toPx()))
}

/**
 * The game button: a coloured face on a darker edge. Pressing sinks the face onto the edge, like a real key.
 * The label is drawn in capitals but read and found as written.
 */
@Composable fun Action(label:String,ready:Boolean=true,tint:Color=Iris,icon:Int=3,modifier:Modifier=Modifier,click:()->Unit) {
    val source=remember {MutableInteractionSource()}
    val pushed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val press by animateFloatAsState(if(pushed && ready)1f else 0f,if(calm)snap() else spring(.5f,1100f),label="Impuls")
    val sound=LocalSound.current
    val ink=if(ready)Ink else Haze
    Box(modifier.fillMaxWidth().heightIn(min=62.dp)
        // The click comes before the cleared semantics, so TalkBack keeps the click action of the key.
        .clickable(source,null,enabled=ready) {
            if(icon==23)sound.cue(Cue.START)
            click()
        }
        .clearAndSetSemantics {
            text=androidx.compose.ui.text.AnnotatedString(label)
            role=Role.Button
            if(!ready)disabled()
        }
        .keycap(if(ready)tint else Haze.copy(.2f),if(ready)lerp(tint,Color.Black,.45f) else Haze.copy(.12f),ready,ready && !bright,{press})
        .padding(bottom=5.dp)
        .graphicsLayer { translationY=press*5.dp.toPx() }
        .padding(horizontal=20.dp,vertical=12.dp),contentAlignment=Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            BasicText(label.uppercase(Locale.GERMANY),Modifier.weight(1f),TextStyle(color=ink,fontFamily=Display,fontWeight=FontWeight.SemiBold,
                fontSize=15.sp,letterSpacing=.8.sp),maxLines=1,autoSize=TextAutoSize.StepBased(10.sp,15.sp,.5.sp))
            if(icon>=0)Glyph(icon,ink)
        }
    }
}
/** A square key beside the main button, for example to swap a card. */
@Composable fun KeyButton(icon:Int,desc:String,tint:Color=Iris,ready:Boolean=true,badge:String?=null,modifier:Modifier=Modifier,click:()->Unit) {
    val source=remember {MutableInteractionSource()}
    val pushed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if(pushed && ready)1f else 0f,if(LocalCalm.current)snap() else spring(.5f,1100f),label="Taste")
    val sound=LocalSound.current
    val ink=if(ready)Ink else Haze
    Box(modifier.heightIn(min=62.dp).widthIn(min=62.dp)
        .clickable(source,null,enabled=ready) { sound.cue(Cue.TAP);click() }
        .clearAndSetSemantics { contentDescription=desc;role=Role.Button;if(!ready)disabled() }
        .keycap(if(ready)tint else Haze.copy(.2f),if(ready)lerp(tint,Color.Black,.45f) else Haze.copy(.12f),ready,false,{press})
        .padding(bottom=5.dp)
        .graphicsLayer { translationY=press*5.dp.toPx() }
        .padding(horizontal=14.dp),contentAlignment=Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Glyph(icon,ink,Modifier.size(20.dp))
            if(badge!=null)Text(badge,color=ink,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp)
        }
    }
}
/** Secondary action on glass, for choices that should not compete with the main button. */
@Composable fun Ghost(label:String,icon:Int,tint:Color=Iris,ready:Boolean=true,modifier:Modifier=Modifier,trail:String?=null,note:String?=null,click:()->Unit) {
    val shape=RoundedCornerShape(18.dp)
    val fx=LocalSound.current
    Row(modifier.fillMaxWidth().heightIn(min=52.dp).clip(shape).background(GlassFill).border(1.dp,tint.copy(if(ready).4f else .15f),shape)
        .clickable(enabled=ready,role=Role.Button) { fx.cue(Cue.TAP);click() }.graphicsLayer { alpha=if(ready)1f else .5f }
        .padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Glyph(icon,tint,Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(label,color=Milk,fontWeight=FontWeight.SemiBold,fontFamily=Grotesk,fontSize=15.sp,lineHeight=19.sp)
            if(note!=null)Text(note,color=Haze,fontSize=12.sp,lineHeight=16.sp)
        }
        if(trail!=null)Text(trail,color=tint,style=numerals,fontWeight=FontWeight.Bold,fontSize=13.sp)
    }
}
/** Round glass key for secondary actions. */
@Composable fun Knob(i:Int,desc:String,tint:Color=Milk,on:Boolean=false,click:()->Unit) {
    val sound=LocalSound.current
    val source=remember {MutableInteractionSource()}
    val pushed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if(pushed)1f else 0f,if(LocalCalm.current)snap() else spring(.52f,740f),label="Knopf")
    Box(Modifier.size(48.dp).graphicsLayer { scaleX=1f-.12f*press;scaleY=scaleX;rotationZ=-14*press }
        .clip(CircleShape)
        .background(if(on)Brush.verticalGradient(listOf(lerp(Iris,Color.White,.22f),Iris)) else GlassFill)
        .border(1.dp,if(on)SolidColor(Color.Transparent) else Hairline,CircleShape)
        .clickable(source,ripple(),role=Role.Button) { sound.cue(Cue.TAP);click() }
        .semantics { contentDescription=desc },contentAlignment=Alignment.Center) {
        Glyph(i,if(on)Ink else tint)
    }
}
/** Glass panel. A tint colours the glass; the border picks up the tint. */
@Composable fun Tile(modifier:Modifier=Modifier,tint:Color=Panel,pad:Int=18,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(24.dp)
    val glass=tint==Panel
    Column(modifier.fillMaxWidth().clip(shape).background(GlassFill).background(if(glass)Color.Transparent else tint)
        .border(1.dp,if(glass)Hairline else SolidColor(tint.copy((tint.alpha*2.6f).coerceIn(.18f,.5f))),shape)
        .padding(pad.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Screen(bottom:Int=28,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=10.dp,bottom=bottom.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
}
/** Lets a child reach past the side padding of its screen, for skies and maps that should run edge to edge. */
fun Modifier.bleed(x:Dp)=layout { measurable,constraints->
    val extra=(2*x).roundToPx()
    val width=constraints.maxWidth+extra
    val placeable=measurable.measure(constraints.copy(minWidth=width,maxWidth=width))
    layout(constraints.maxWidth,placeable.height) { placeable.place(-extra/2,0) }
}
@Composable fun Line(modifier:Modifier=Modifier,body:@Composable RowScope.()->Unit) {
    Row(modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically,content=body)
}
@Composable fun Fold(label:String,hint:String="",initial:Boolean=false,children:@Composable ColumnScope.()->Unit) {
    var open by rememberSaveable { mutableStateOf(initial) }
    Fold(label,hint,open,{open=!open},children)
}
@Composable internal fun Fold(label:String,hint:String,open:Boolean,onToggle:()->Unit,children:@Composable ColumnScope.()->Unit) {
    val shape by animateDpAsState(if(open)24.dp else 30.dp,spring(.7f,440f),label="Menü")
    val turn by animateFloatAsState(if(open)180f else 0f,label="Pfeil")
    val fx=LocalSound.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(shape)).background(GlassFill).border(1.dp,Hairline,RoundedCornerShape(shape))) {
        Line(Modifier.clickable { fx.flip(!open);onToggle() }.heightIn(min=58.dp).padding(horizontal=18.dp,vertical=10.dp)) {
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
    val fx=LocalSound.current
    val flip={ on:Boolean-> fx.flip(on);update(on) }
    Line(Modifier.clickable { flip(!checked) }.heightIn(min=48.dp)) {
        Column(Modifier.weight(1f)) { Copy(label,Milk,16);if(info.isNotBlank())Copy(info,size=13) }
        Switch(checked,flip)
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
    val fighting=s.voyage?.phase==Phase.FIGHT && vm.page==0
    val dock by animateDpAsState(if(fighting)0.dp else 78.dp,if(s.calm)snap() else spring(.8f,420f),label="Dock")
    LaunchedEffect(vm.page) { if(vm.page!=pager.currentPage)pager.scrollToPage(vm.page) }
    LaunchedEffect(pager.settledPage){if(!pager.isScrollInProgress)vm.page=pager.settledPage}
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager,userScrollEnabled=!fighting,modifier=Modifier.fillMaxSize().padding(bottom=dock.coerceAtLeast(0.dp)),verticalAlignment=Alignment.Top) { page->
            if(page==0)Journey(vm,s,lab) else Quiz(vm,lab)
        }
        AnimatedVisibility(!fighting,Modifier.align(Alignment.BottomCenter),
            enter=slideInVertically(spring(.8f,420f)){ it }+fadeIn(),exit=slideOutVertically(tween(180)){ it }+fadeOut(tween(140))) {
            NavigationPill(pager.currentPage) { index->
                if(index==0 && s.parked!=null)vm.resumeTrip()
                else scope.launch {pager.animateScrollToPage(index)}
            }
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
    val v=s.voyage
    val leg=v?.takeIf { !it.over }?.let { it.id to it.system }
    var seen by remember { mutableStateOf(leg) }
    var banner by remember { mutableStateOf<Voyage?>(null) }
    LaunchedEffect(leg) {
        if(leg!=null && leg!=seen && v!=null)banner=v
        seen=leg
    }
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(s,contentKey={routeOf(it.voyage)},transitionSpec={
            if(s.calm)fadeIn(tween(90)) togetherWith fadeOut(tween(70))
            else (slideInVertically(spring(.82f,380f)){ it/7 }+scaleIn(spring(.8f,380f),initialScale=.94f)+fadeIn(tween(220))) togetherWith
                (scaleOut(tween(200),targetScale=1.06f)+fadeOut(tween(160)))
        },label="Reise") { data->
            val w=data.voyage
            when {
                w==null->Hangar(vm,data,lab)
                w.phase==Phase.MAP->StarMap(vm,data,w,lab)
                w.phase==Phase.FIGHT->Table(vm,data,w,lab)
                w.phase==Phase.RESULT->Debrief(vm,w)
                w.phase==Phase.ROUTE->Crossroads(vm,w)
                w.phase==Phase.MOON->MoonView(vm,w)
                w.phase==Phase.SHOP->ShopView(vm,data,w)
                else->RunSummary(vm,data,w)
            }
        }
        banner?.let { b-> key(b.id,b.system) { SystemBanner(b){ banner=null } } }
    }
}
/**
 * The jump to a new system as a full-screen title card: the sky streaks past, the system number lands,
 * then the card opens onto the map. One timeline drives it all, so it never lingers over the content.
 */
@Composable private fun SystemBanner(v:Voyage,done:()->Unit) {
    val calm=LocalCalm.current
    val time=remember { Animatable(0f) }
    val sound=LocalSound.current
    LaunchedEffect(Unit) {
        if(v.system>1)sound.cue(Cue.START)
        time.animateTo(1f,tween(if(calm)900 else 1700,easing=LinearEasing))
        done()
    }
    val exam=v.examAt(v.system)
    val t=time.value
    val cover=when { t<.12f->t/.12f;t>.78f->((1f-t)/.22f);else->1f }.coerceIn(0f,1f)
    val land=((t-.12f)/.3f).coerceIn(0f,1f)
    val rays=remember { val r=kotlin.random.Random(9); List(80) { floatArrayOf(r.nextFloat()*6.2832f,r.nextFloat(),.5f+.5f*r.nextFloat()) } }
    val night=lerp(Night,Color.Black,.25f)
    val ray=if(Night.luminance()>.5f)Iris else Color.White
    Box(Modifier.fillMaxSize().graphicsLayer { alpha=cover }.background(night)
        .pointerInput(Unit) { awaitPointerEventScope { while(true) awaitPointerEvent() } }
        .drawBehind {
            if(calm)return@drawBehind
            val power=kotlin.math.sin((t*kotlin.math.PI).toFloat()).coerceAtLeast(0f)
            val c=Offset(size.width/2,size.height*.45f)
            val reach=kotlin.math.hypot(size.width,size.height)*.62f
            for(r in rays) {
                val dir=Offset(kotlin.math.cos(r[0]),kotlin.math.sin(r[0]))
                val d=(r[1]+t*2.2f*r[2])%1f
                val from=reach*d*d
                val to=from+reach*(.04f+.34f*power)*(.3f+d)
                drawLine(Brush.linearGradient(listOf(Color.Transparent,ray.copy(power*(.25f+.75f*d))),c+dir*from,c+dir*to),
                    c+dir*from,c+dir*to,(.6f+2.2f*d)*density,StrokeCap.Round)
            }
        }.semantics(mergeDescendants=true) { liveRegion=LiveRegionMode.Polite },contentAlignment=Alignment.Center) {
        Column(Modifier.graphicsLayer {
            val k=if(calm)1f else 1.6f-.6f*FastOutSlowInEasing.transform(land)
            scaleX=k;scaleY=k;alpha=land
        },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Label(if(v.system==1)v.mode.title.uppercase() else if(exam)"PRÜFUNGSSYSTEM" else "HYPERRAUMSPRUNG",if(exam)Rose else Sea)
            Text("SYSTEM ${v.system}",color=Milk,fontFamily=Display,fontWeight=FontWeight.Black,fontSize=44.sp,letterSpacing=(-.5).sp)
            Text(if(exam)"An der Sonne wartet die Prüfungskommission." else if(v.system==1)"Flieg so weit, wie dein Wissen trägt."
                else "Die Ziele steigen, die Uhr wird knapper.",color=Haze,fontSize=15.sp)
        }
    }
}
@Composable fun AllgorithmusMark() {
    Image(androidx.compose.ui.res.painterResource(R.drawable.allgorithmus),null,Modifier.size(44.dp))
}
