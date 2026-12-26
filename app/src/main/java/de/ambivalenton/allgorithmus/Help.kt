package de.ambivalenton.allgorithmus

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The help page: a small sky chart with one stop for every rule, and behind every stop a little show that plays the
 * rule instead of describing it (HelpScenes.kt). It lies in a window of its own above everything else, so a fight or a
 * question waits below exactly as it was left.
 */

/** One rule of the game. The show has [steps] steps of [pace] milliseconds; [still] is the one that tells the most in a single picture.
 * [cues] says for each step which tokens of the short sum below light up with it, one bit for each token. */
internal enum class Topic(val title:String,val text:String,val steps:Int,val pace:Int,val still:Int,vararg val cues:Int) {
    GOAL("Ziel","Richtige Antworten füllen den Planeten mit Farbe. Wird er nicht voll, bevor deine Versuche aufgebraucht sind, verlierst du ein Leben.",7,1900,2, 0,3,3,3,0,0,0),
    POINTS("Punkte","Jede Karte bringt Farbe und einen Multiplikator. Schwere Fragen bringen von beidem mehr.",5,1600,4, 3,4,3,4,4),
    SERIES("Serie","Richtige Antworten in Folge zählen mehr. Ein Fehler beendet die Serie, bei neuen Fragen bleibt sie. Für Luna und Pixel gelten eigene Regeln.",6,1500,2, 1,2,4,4,4,1),
    SUBJECTS("Drei Fächer","Drei richtige Antworten in Folge aus drei verschiedenen Fächern erhöhen den Multiplikator.",5,1600,4, 0,1,1,1,3),
    REMATCH("Revanche","Falsch beantwortete Fragen kommen wieder. Dann zählen sie dreifach.",4,1800,3, 1,0,0,2),
    MOONS("Monde","Auf einem Mond wartet ein kurzes Spiel mit einer Belohnung. Lässt du ihn aus, ist der Shop günstiger.",6,2100,2, 0,1,1,0,0,2),
    MODULES("Module","Sie verstärken deine Antworten und wirken von links nach rechts. Die Farbe zeigt, wie selten ein Modul ist.",5,1600,3, 0,1,2,8,0),
    FUNDS("Funken","Damit kaufst du im Shop ein. Nach einem Sieg bekommst du Zinsen auf alles, was du gespart hast.",5,2400,1, 1,2,1,2,0),
    SUN("Sonne","Leuchten alle Planeten, weckst du den Allgorithmus in der Mitte. Danach fliegst du weiter ins nächste System.",6,1900,4, 0,1,1,1,2,0),
    PRACTICE("Üben","Im Quiz übst du ohne Reise. Unsicher bei einer Lösung? Tippe auf das Lesezeichen, dann findest du die Frage unter „Gemerkt“ wieder.",4,2200,1, 0,1,4,6),
    GLOSSARY("Lexikon","Hier schlägst du alle Fachbegriffe nach. Jeder ist ein Stern und leuchtet, sobald er sitzt. Der Galaxien-Knopf oben rechts bringt dich hin.",5,2200,4, 1,2,2,4,4)
}

/** The colour of a topic, the same on the chart and on its page. */
@Composable private fun tone(t:Topic)=when(t) {
    Topic.GOAL->Sea;Topic.POINTS->Volt;Topic.SERIES->Chain;Topic.SUBJECTS->Flare;Topic.REMATCH->Rose
    Topic.MOONS->Sea;Topic.MODULES->Orchid;Topic.FUNDS->Honey;Topic.SUN->Honey;Topic.PRACTICE->Iris;Topic.GLOSSARY->Orchid
}

/**
 * Opens the help above everything. [interest] is the most Funken a win brings on this flight. [story] leads to the
 * story of how it all began, where there is room for it.
 */
@Composable internal fun Help(interest:Int=5,story:(()->Unit)?=null,close:()->Unit) {
    val calm=LocalCalm.current
    val look=LocalLook.current
    val light=Night.luminance()>.5f
    val open=remember { MutableTransitionState(false).apply { targetState=true } }
    var after by remember { mutableStateOf<(()->Unit)?>(null) }
    val leave={ then:(()->Unit)?-> after=then;open.targetState=false }
    // The window goes only when the page has flown away.
    LaunchedEffect(open.isIdle,open.currentState) { if(open.isIdle && !open.currentState && !open.targetState) { close();after?.invoke() } }
    Dialog(onDismissRequest={ leave(null) },properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false,dismissOnClickOutside=false)) {
        val view=LocalView.current
        SideEffect { dress(view,light) }
        AnimatedVisibility(open,enter=if(calm)fadeIn(snap()) else fadeIn(tween(220))+scaleIn(spring(.8f,300f),initialScale=.92f),
            exit=if(calm)fadeOut(snap()) else fadeOut(tween(190))+scaleOut(tween(220),targetScale=.93f)) {
            val grey=remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
            Box(Modifier.fillMaxSize().graphicsLayer { colorFilter=if(look==Look.MONO)grey else null }.semantics { paneTitle="So geht's" }.testTag("help")) {
                HelpPages(look,interest,story?.let { { leave(it) } }) { leave(null) }
            }
        }
    }
}

/** The page paints its own sky from edge to edge, so the window brings neither a shadow nor a movement of its own. */
private fun dress(view:View,light:Boolean) {
    val window=(view.parent as? DialogWindowProvider)?.window ?: return
    window.setDimAmount(0f)
    window.setWindowAnimations(0)
    WindowCompat.getInsetsController(window,view).apply { isAppearanceLightStatusBars=light;isAppearanceLightNavigationBars=light }
}

@Composable private fun HelpPages(look:Look,interest:Int,story:(()->Unit)?,close:()->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    var chart by rememberSaveable { mutableStateOf(true) }
    /** Where the rocket waits on the chart: behind the topic that was looked at last. */
    var seen by rememberSaveable { mutableIntStateOf(-1) }
    var from by remember { mutableStateOf(TransformOrigin.Center) }
    val pager=rememberPagerState { Topic.entries.size }
    val lean=rememberLean()
    val measurer=rememberTextMeasurer(48)
    val light=Night.luminance()>.5f
    val props=remember(measurer,light) { Props(measurer,light) }
    val far by animateFloatAsState(if(chart)0f else 1f,if(calm)snap() else spring(1f,120f),label="Himmel")
    val log=rememberLog()
    val back={ fx.cue(Cue.CLOSE);chart=true }
    LaunchedEffect(pager,chart) { if(!chart)snapshotFlow { pager.currentPage }.collect { seen=it } }
    // Whoever stays for a moment has read the page; leafing through does not count.
    LaunchedEffect(pager,chart) { if(!chart)snapshotFlow { pager.settledPage }.collectLatest { delay(1600);log.add(Topic.entries[it]) } }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1).collect { if(!chart)fx.notch(.3f) } }
    // The signs of the chart come first.
    LaunchedEffect(Unit) { delay(700);withContext(Dispatchers.Default) { warmDistance() } }
    BackHandler(!chart) { back() }
    // Every topic has a light of its own; the sky fades over while the page is still being turned.
    Backdrop(look,calm,if(chart)Skylight.Calm else skyOf(Topic.entries[pager.targetPage]))
    DeepSky({ far*(1.5f+pager.currentPage+pager.currentPageOffsetFraction) },{ far },lean)
    AnimatedContent(chart,Modifier.fillMaxSize().safeDrawingPadding(),label="Hilfe",contentAlignment=Alignment.TopCenter,
        transitionSpec={ flight(!targetState,from,calm) }) { map->
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
            if(map)Chart(seen,log,lean,props,story,close) { topic,at->
                from=at;fx.cue(Cue.OPEN)
                pager.requestScrollToPage(topic.ordinal)
                seen=topic.ordinal;chart=false
            } else Pages(pager,interest,lean,props,!chart,back,close)
        }
    }
}

/** Which topics have been read. It stays on the phone, so that the chart still shows it next time. */
@Stable private class Log(private val prefs:SharedPreferences) {
    var read by mutableStateOf(prefs.getStringSet("read",emptySet()).orEmpty().toSet())
        private set
    /** True from the moment the last topic was read until the chart has celebrated it. */
    var fresh by mutableStateOf(false)
    val whole get()=Topic.entries.all { it.name in read }
    operator fun contains(t:Topic)=t.name in read
    fun add(t:Topic) {
        if(t in this)return
        read=read+t.name
        prefs.edit().putStringSet("read",read).apply()
        if(whole)fresh=true
    }
}
@Composable private fun rememberLog():Log { val context=LocalContext.current;return remember { Log(context.getSharedPreferences("help",Context.MODE_PRIVATE)) } }

/** Three depths of stars behind all pages. They glide when a page is swiped, the phone is tilted or the chart opens up.
 * On a page they rise above the text, so that no star reads as a dot on a letter. */
@Composable private fun DeepSky(place:()->Float,lift:()->Float,lean:State<Float>) {
    val clock=LocalNebula.current
    val tone=if(Night.luminance()>.5f)Haze else Color.White
    val pen=remember { StarPen() }
    val fields=remember { List(3) { k-> FloatArray(2*(30-8*k)) { hash(it,81+k) } } }
    val dots=remember { FloatArray(60) }
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val t=clock.value
        for((k,field) in fields.withIndex()) {
            val near=.35f+.35f*k
            val dx=-place()*size.width*.16f*near-lean.value*46.dp.toPx()*near
            val dy=3.dp.toPx()*near*sin(t*.4f+k)
            for(i in 0 until field.size/2) {
                dots[2*i]=(field[2*i]*size.width*1.1f+dx).mod(size.width*1.1f)-size.width*.05f
                dots[2*i+1]=field[2*i+1]*size.height*(1f-.3f*lift())+dy
            }
            pen.points(this,dots,field.size,tone.copy(.20f+.12f*k),(1.1f+.5f*k).dp.toPx())
        }
    }
}

// ---- The chart -------------------------------------------------------------------------------

/** The way through all topics: a soft curve that swings from side to side. Positions between two stops are allowed. */
private class Route(val stops:List<Offset>) {
    fun at(k:Float):Offset {
        // Before the first stop it waits in the open sky beside it.
        if(k<=0f)return stops.first()+Offset((stops[1].x-stops[0].x)*-k*1.2f,(stops[1].y-stops[0].y)*k*.5f)
        val i=floor(k).toInt().coerceIn(0,stops.lastIndex)
        if(i>=stops.lastIndex)return stops.last()+Offset((stops[stops.lastIndex-1].x-stops.last().x)*(k-stops.lastIndex)*.8f,0f)
        val f=k-i
        val a=stops[i];val b=stops[i+1]
        // Across quickly in the middle, level at both stops.
        return Offset(a.x+(b.x-a.x)*f,a.y+(b.y-a.y)*smoothstep(0f,1f,f))
    }
    fun heading(k:Float):Float { val d=at(k+.02f)-at(k-.02f);return atan2(d.y,d.x) }
}

@Composable private fun Chart(seen:Int,log:Log,lean:State<Float>,props:Props,story:(()->Unit)?,close:()->Unit,open:(Topic,TransformOrigin)->Unit) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    // The rocket flies on to the topic that was open last.
    val ship=remember { Animatable(if(calm)seen+.5f else (seen-.5f).coerceAtLeast(-.5f)) }
    LaunchedEffect(seen,calm) { if(calm)ship.snapTo(seen+.5f) else { delay(260);ship.animateTo(seen+.5f,spring(.9f,28f)) } }
    // The way draws itself from the first stop to the last while the signs pop up along it.
    val drawn=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(calm) { if(calm)drawn.snapTo(1f) else drawn.animateTo(1f,tween(1100,easing=LinearOutSlowInEasing)) }
    val fx=LocalSound.current
    val party=remember { Animatable(0f) }
    LaunchedEffect(log.fresh) {
        if(!log.fresh)return@LaunchedEffect
        if(!calm) { delay(900);fx.cue(Cue.DAY);party.animateTo(1f,tween(5200,easing=LinearEasing));party.snapTo(0f) }
        log.fresh=false
    }
    val joy=remember { Animatable(0f) }
    val scope=rememberCoroutineScope()
    val tones=Topic.entries.map { tone(it) }
    val line=if(Night.luminance()>.5f)Haze else Color.White
    Column(Modifier.widthIn(max=640.dp).fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=12.dp)) {
        Line {
            Title("So geht's",26,modifier=Modifier.weight(1f).semantics { heading() })
            Knob(6,"Hilfe schließen",click=close)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val density=LocalDensity.current
            val w=constraints.maxWidth.toFloat()
            val h=constraints.maxHeight.toFloat()
            val n=Topic.entries.size
            // Two stops side by side share about one and a half rows, so signs and names never meet.
            val name=with(density) { 22.sp.toPx() }
            val row=h/(n+1.1f)
            val side=(row*2-name-with(density) { 5.dp.toPx() }).coerceIn(with(density) { 34.dp.toPx() },with(density) { 92.dp.toPx() })
            val route=remember(w,h) { Route(List(n) { i->
                val x=if(i%2==0).25f-.055f*hash(i,91) else .75f+.055f*hash(i,91)
                Offset(w*x,(h-name-side)*i/(n-1)+side/2)
            }) }
            Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
                val t=clock.value
                val sway=Offset(-lean.value*14.dp.toPx(),0f)
                // Every stop lies in a small cloud of its own colour, brighter once it has been read.
                for((i,stop) in route.stops.withIndex()) {
                    val glow=(if(Topic.entries[i] in log).26f else .10f)*smoothstep(0f,1f,(drawn.value*n-i).coerceIn(0f,1f))
                    val r=side*(1.05f+.05f*sin(t*.8f+i))
                    drawCircle(Brush.radialGradient(0f to tones[i].copy(glow),1f to tones[i].copy(0f),center=stop+sway,radius=r),r,stop+sway)
                }
                // Stardust marks the way; what lies behind the rocket has taken on the colours of its stops.
                val dots=n*14
                val end=drawn.value*(n-1)
                for(i in 0..dots) {
                    val k=(n-1f)*i/dots
                    if(k>end)break
                    val done=k<ship.value || log.whole
                    val glow=.5f+.5f*sin(t*(if(log.whole)3.4f else 1.7f)-k*2.4f)
                    val from=floor(k).toInt().coerceAtMost(n-2)
                    val hue=if(done)lerp(tones[from],tones[from+1],k-from) else line
                    val off=Offset(hash(i,95)-.5f,hash(i,96)-.5f)*3.4f.dp.toPx()
                    val grain=.7f+.8f*hash(i,97)
                    drawCircle(hue.copy(if(done).62f+.38f*glow else .30f+.24f*glow),(if(done)1.6f else 1.2f).dp.toPx()*grain,route.at(k)+sway+off)
                    if(i%5==0)drawCircle(hue.copy(.18f+.2f*glow),.7f.dp.toPx(),route.at(k)+sway-off*2.6f)
                }
                // Below the last stop but one Luna floats on her line and waves; when everything has been read she celebrates.
                val low=route.stops[n-2].y+side/2+name
                val tall=((h-low)*.98f).coerceAtMost(70.dp.toPx())
                if(tall>26.dp.toPx()) {
                    // She keeps to the side that the last stop leaves free.
                    val o=Offset(w*.87f,h-tall*.55f)+sway*2.2f
                    jubilee(o,tall,party.value,tones,t)
                    scale(-1f,1f,o) { stowaway(o,tall,t,drawn.value,joy.value,log.whole,props) }
                }
                val k=ship.value
                val speed=(kotlin.math.abs(ship.velocity)/1.2f).coerceIn(0f,1f)
                val at=route.at(k)+sway+Offset(0f,2.dp.toPx()*sin(t*1.5f))
                rocket(at,route.heading(k),t,1.25f,.35f+.65f*speed)
            }
            // A tap on Luna makes her jump for joy.
            Box(Modifier.align(Alignment.BottomEnd).size(with(density) { (w*.27f).toDp() },with(density) { (row*.8f).toDp() }).clearAndSetSemantics {}
                .pointerInput(calm) { detectTapGestures { if(!calm) { fx.tick(.5f);scope.launch { joy.snapTo(1f);joy.animateTo(0f,tween(720,easing=LinearEasing)) } } } })
            for(topic in Topic.entries) key(topic) {
                val i=topic.ordinal
                val spot=route.stops[i]
                Landmark(topic,i,topic in log,props,lean,with(density) { side.toDp() },Modifier.offset { IntOffset((spot.x-w*.23f).toInt(),(spot.y-side/2).toInt()) }
                    .width(with(density) { (w*.46f).toDp() })) { open(topic,TransformOrigin(spot.x/w,(spot.y/h).coerceIn(0f,1f))) }
            }
        }
        if(story!=null) {
            Spacer(Modifier.height(8.dp))
            Ghost("Die Vorgeschichte",19,Sea,modifier=Modifier.testTag("story"),click=story)
        }
    }
}

/** One stop on the chart: its living sign and its name. Each floats at a depth of its own. */
@Composable private fun Landmark(topic:Topic,index:Int,read:Boolean,props:Props,lean:State<Float>,side:Dp,modifier:Modifier,click:()->Unit) {
    val clock=LocalNebula.current
    val calm=LocalCalm.current
    val vessel=remember { Vessel() }
    val source=remember { MutableInteractionSource() }
    val liquid=rememberLiquid()
    val near=.35f+.65f*hash(index,92)
    val float={ if(calm)0f else sin(clock.value*(.7f+.3f*hash(index,93))+index*1.7f) }
    Column(modifier.rise(index).springy(source).jelly(liquid,1.4f).liquidTouch(liquid)
        .clickable(source,null,role=Role.Button,onClick=click).semantics(mergeDescendants=true) { if(read)stateDescription="Gelesen" }.testTag("topic-${topic.name}"),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(side).graphicsLayer { translationX=lean.value*26.dp.toPx()*near;translationY=2.5f.dp.toPx()*near*float() },contentAlignment=Alignment.Center) {
            if(topic==Topic.MODULES) {
                val def=moduleByKey.getValue("matrixorganisation")
                MediumTile(def,Modifier.clearAndSetSemantics {}.graphicsLayer { val k=side.toPx()/size.height*.98f;scaleX=k;scaleY=k;rotationZ=-6f+3f*float() }.requiredSize(TileWidth,TileHeight))
            } else Canvas(Modifier.fillMaxSize()) { token(topic,clock.value+index,props,vessel) }
        }
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            BasicText(topic.title,Modifier.weight(1f,false),style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=20.sp,textAlign=TextAlign.Center,
                shadow=if(Night.luminance()>.5f)null else NebulaShadow),maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(10.sp,15.sp,.5.sp))
            if(read)Glyph(G.SERIES,tone(topic),Modifier.size(12.dp))
        }
    }
}

// ---- The pages -------------------------------------------------------------------------------

/** All topics side by side. The course at the top shows how far along they are, the arrows lead on. */
@Composable private fun Pages(pager:PagerState,interest:Int,lean:State<Float>,props:Props,live:Boolean,back:()->Unit,close:()->Unit) {
    val calm=LocalCalm.current
    val scope=rememberCoroutineScope()
    val last=Topic.entries.lastIndex
    val go={ page:Int-> scope.launch { if(calm)pager.scrollToPage(page) else pager.animateScrollToPage(page,animationSpec=spring(.86f,200f)) };Unit }
    Column(Modifier.widthIn(max=640.dp).fillMaxSize().padding(top=10.dp,bottom=8.dp)) {
        Line(Modifier.padding(horizontal=20.dp)) {
            Knob(G.BACK,"Alle Themen",click=back)
            Course({ (pager.currentPage+pager.currentPageOffsetFraction)/last },Modifier.weight(1f).height(48.dp),
                { at-> val page=at.roundToInt();pager.requestScrollToPage(page,at-page) },go)
            Knob(6,"Hilfe schließen",click=close)
        }
        HorizontalPager(pager,Modifier.fillMaxWidth().weight(1f).testTag("help-pager")) { page->
            val topic=Topic.entries[page]
            TopicPage(topic,interest,lean,props,live && pager.settledPage==page,{ page-pager.currentPage-pager.currentPageOffsetFraction })
        }
        val here=pager.targetPage
        Line(Modifier.padding(horizontal=20.dp)) {
            Box(Modifier.size(60.dp)) { if(here>0)FluidArrow(false,tone(Topic.entries[here-1]),"Zurück: ${Topic.entries[here-1].title}") { go(here-1) } }
            Text(if(here<last)"Weiter: ${Topic.entries[here+1].title}" else "",Modifier.weight(1f).clearAndSetSemantics {},color=Haze,fontSize=14.sp,lineHeight=18.sp,textAlign=TextAlign.End)
            Box(Modifier.size(60.dp)) { if(here<last)FluidArrow(true,tone(Topic.entries[here+1]),"Weiter: ${Topic.entries[here+1].title}") { go(here+1) } }
        }
    }
}

/** A thin course from the first topic to the last: a dot in its own colour for each of them and the rocket at the one that
 * is open. Whoever takes hold of the rocket flies through the topics. */
@Composable private fun Course(place:()->Float,modifier:Modifier,drag:(Float)->Unit,go:(Int)->Unit) {
    val clock=LocalNebula.current
    val line=if(Night.luminance()>.5f)Haze else Color.White
    val tones=Topic.entries.map { tone(it) }
    val last=tones.lastIndex
    val move by rememberUpdatedState(drag)
    val settle by rememberUpdatedState(go)
    fun DrawScope.edge()=14.dp.toPx()
    Canvas(modifier.clearAndSetSemantics {}.pointerInput(Unit) {
        // The pages glide along under the finger and come to rest at the nearest topic.
        var held=0f
        val rest={ settle(held.roundToInt()) }
        detectHorizontalDragGestures(onDragStart={ held=place()*last },onDragEnd=rest,onDragCancel=rest) { change,by->
            change.consume();held=(held+by/(size.width-28.dp.toPx())*last).coerceIn(0f,last.toFloat());move(held)
        }
    }.pointerInput(Unit) { detectTapGestures { settle(((it.x-14.dp.toPx())/(size.width-28.dp.toPx())*last).roundToInt().coerceIn(0,last)) } }) {
        val t=clock.value
        val a=edge()
        val b=size.width-a
        val k=place().coerceIn(0f,1f)
        fun y(x:Float)=size.height/2+3.dp.toPx()*sin(x/size.width*9f+t*.6f)
        val n=last*4
        for(i in 0..n) {
            val x=a+(b-a)*i/n
            val done=i.toFloat()/n<=k+.001f
            val stop=i%4==0
            val hue=if(done)lerp(tones[i/4],tones[(i/4+1).coerceAtMost(last)],(i%4)/4f) else line
            val o=Offset(x,y(x))
            if(stop && done)drawCircle(hue.copy(.25f),5.dp.toPx(),o)
            drawCircle(hue.copy(if(done).95f else if(stop).55f else .22f),(if(stop)2.6f else 1.1f).dp.toPx(),o)
        }
        val x=a+(b-a)*k
        rocket(Offset(x,y(x)),atan2(y(x+4f)-y(x-4f),8f),t,1.15f,.8f)
    }
}

/** The step a show is at and how far it has run. */
@Stable private class Reel(val topic:Topic,calm:Boolean) {
    var step by mutableIntStateOf(if(calm)topic.still else 0)
    val p=Animatable(if(calm)1f else 0f)
    /** Counts the taps; each one starts the next step at once. */
    var taps by mutableIntStateOf(0)
    /** Until the first step is over nothing of an earlier round is on stage. */
    var fresh by mutableStateOf(true)
    /** Where the last tap was and how much of its joy is left. */
    var spot by mutableStateOf(Offset.Zero)
    val joy=Animatable(0f)
}

@Composable private fun TopicPage(topic:Topic,interest:Int,lean:State<Float>,props:Props,live:Boolean,slide:()->Float) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val fx=LocalSound.current
    val reel=remember(topic,calm) { Reel(topic,calm) }
    LaunchedEffect(reel,live,reel.taps) {
        if(!live || calm)return@LaunchedEffect
        while(true) {
            // A step that was interrupted by a swipe plays to its end first.
            reel.p.animateTo(1f,tween((topic.pace*(1f-reel.p.value)).toInt().coerceAtLeast(1),easing=LinearEasing))
            delay(if(reel.step==topic.steps-1)900 else 260)
            reel.fresh=false;reel.step=(reel.step+1)%topic.steps
            reel.p.snapTo(0f)
        }
    }
    val scope=rememberCoroutineScope()
    val beat=remember { arrayOfNulls<Job>(1) }
    val poke={ at:Offset->
        fx.tick(.4f)
        reel.spot=at
        scope.launch { reel.fresh=false;reel.step=(reel.step+1)%topic.steps;reel.p.snapTo(if(calm)1f else 0f);reel.taps++ }
        if(!calm) {
            scope.launch { reel.joy.snapTo(1f);reel.joy.animateTo(0f,tween(720,easing=LinearEasing)) }
            // A step that was asked for is also felt when it hits.
            beat[0]?.cancel()
            beat[0]=scope.launch { delay(topic.pace*45L/100);fx.notch(.5f) }
        }
        Unit
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The words may take what they need, but a third of the page always belongs to the show.
        val words=maxHeight*.64f
        val wide=constraints.maxWidth.toFloat()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f).pointerInput(reel) { detectTapGestures { poke(it) } }.clearAndSetSemantics { testTag="show-${topic.name}" }) {
                Canvas(Modifier.fillMaxSize()) { show(topic,Shot(reel.step,reel.p.value,clock.value,slide().coerceIn(-1f,1f),lean.value,reel.joy.value,reel.fresh),props);sparkle(reel.spot,reel.joy.value) }
                if(topic==Topic.MODULES)Rack(reel,wide,slide,lean)
            }
            // Title, words and sum lie at depths of their own as well: they arrive one after the other.
            fun Modifier.lag(k:Float)=graphicsLayer { val x=slide().coerceIn(-1f,1f);translationX=x*size.width*k;alpha=(1f-1.15f*kotlin.math.abs(x)).coerceIn(0f,1f) }
            Column(Modifier.fillMaxWidth().heightIn(max=words).verticalScroll(rememberScrollState()).padding(horizontal=26.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Title(topic.title,30,tone(topic),Modifier.lag(.06f).semantics { heading() })
                Text(tinted(topic),Modifier.lag(.18f),color=Milk,fontSize=17.sp,lineHeight=24.sp)
                Box(Modifier.lag(.34f)) { Proof(topic,interest,if(calm || !live)0 else topic.cues[reel.step]) }
            }
        }
    }
}

/** The words of a topic. What has a colour in the game has it here too. */
@Composable private fun tinted(topic:Topic):AnnotatedString {
    val words=when(topic) {
        Topic.GOAL->listOf("Farbe" to Volt,"Leben" to Rose)
        Topic.POINTS->listOf("Farbe" to Volt,"Multiplikator" to Flare)
        Topic.SERIES->listOf("Folge" to Chain,"Serie" to Chain)
        Topic.SUBJECTS->listOf("drei verschiedenen Fächern" to Sea,"Multiplikator" to Flare)
        Topic.REMATCH->listOf("dreifach" to Rose)
        Topic.MOONS->listOf("Belohnung" to Sea,"Shop günstiger" to Honey)
        Topic.MODULES->listOf("Farbe" to Orchid)
        Topic.FUNDS->listOf("Shop" to Honey,"Zinsen" to Honey)
        Topic.SUN->listOf("Allgorithmus" to Honey)
        Topic.PRACTICE->listOf("Lesezeichen" to Honey,"„Gemerkt“" to Iris)
        Topic.GLOSSARY->listOf("Stern" to Honey,"Galaxien-Knopf" to Orchid)
    }
    return remember(topic,words) { buildAnnotatedString {
        append(topic.text)
        for((word,color) in words) { val at=topic.text.indexOf(word);if(at>=0)addStyle(SpanStyle(color=color,fontWeight=FontWeight.Bold),at,at+word.length) }
    } }
}

/** Three real modules below the points that hop across them. Whichever works right now jumps a little. */
@Composable private fun BoxScope.Rack(reel:Reel,wide:Float,slide:()->Float,lean:State<Float>) {
    val step=moduleStep(wide)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val high=constraints.maxHeight.toFloat()
        for((i,name) in listOf("taschenrechner","matrixorganisation","pruefungsamt").withIndex()) {
            MediumTile(moduleByKey.getValue(name),Modifier.align(Alignment.TopCenter).graphicsLayer {
                val k=minOf(step*.92f/size.width,high*.44f/size.height)
                val p=reel.p.value
                val work=if(reel.step==i+1 && p in .4f.. .9f)sin((p-.4f)/.5f*PI.toFloat()) else 0f
                scaleX=k*(1f+.12f*work);scaleY=scaleX
                translationX=(i-1)*step+(slide()*wide*.2f+lean.value*12.dp.toPx())
                translationY=high*.72f-size.height/2-8.dp.toPx()*work
            }.requiredSize(TileWidth,TileHeight))
        }
    }
}

/** The rule once more as a short sum, in the signs and colours of the game. The tokens in [cue] light up with the show. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Proof(topic:Topic,interest:Int,cue:Int) {
    FlowRow(Modifier.fillMaxWidth().padding(top=2.dp).semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(7.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp),itemVerticalAlignment=Alignment.CenterVertically) {
        when(topic) {
            Topic.GOAL->{ Token("Richtig",Chain,G.SERIES,on=cue and 1!=0);Sign("→");Token("Farbe",Volt,G.DROP,on=cue and 2!=0) }
            Topic.POINTS->{ Token("Farbe",Volt,G.DROP,on=cue and 1!=0);Sign("×");Token("Multiplikator",Flare,on=cue and 2!=0);Sign("=");Token("Punkte",Honey,on=cue and 4!=0) }
            Topic.SERIES->{ Token("1.  ×1",Haze,on=cue and 1!=0);Sign("→");Token("2.  ×1,5",Chain,on=cue and 2!=0);Sign("→");Token("ab 3.  ×2",Chain,on=cue and 4!=0) }
            Topic.SUBJECTS->{ Token("3 Fächer in Folge",Milk,on=cue and 1!=0);Sign("=");Token("Multiplikator +3",Flare,on=cue and 2!=0) }
            Topic.REMATCH->{ Token("Fehler",Haze,6,on=cue and 1!=0);Sign("→");Token("Richtig  ×3",Rose,5,on=cue and 2!=0) }
            Topic.MOONS->{ Token("Belohnung",Sea,G.MOON,on=cue and 1!=0);Sign("oder");Token("−1 im Shop",Honey,G.COIN,on=cue and 2!=0) }
            Topic.MODULES->for(r in Rarity.entries)Token(r.title,if(r==Rarity.EPIC)Orchid else tint(r),on=cue shr r.ordinal and 1==1)
            Topic.FUNDS->{ Token("je 5",Honey,G.COIN,on=cue and 1!=0);Sign("→");Token("+1",Honey,G.COIN,on=cue and 2!=0);Sign("höchstens $interest") }
            Topic.SUN->{ Token("Alle Planeten",Sea,on=cue and 1!=0);Sign("→");Token("Sonne wecken",Honey,on=cue and 2!=0) }
            Topic.PRACTICE->{ Token("Lesezeichen",Honey,9,on=cue and 1!=0);Sign("→");Token("Quiz",Iris,on=cue and 2!=0);Sign("→");Token("Gemerkt",Iris,on=cue and 4!=0) }
            Topic.GLOSSARY->{ Token("Lexikon",Orchid,G.GALAXY,on=cue and 1!=0);Sign("→");Token("Fach",Sea,on=cue and 2!=0);Sign("→");Token("Begriff",Honey,on=cue and 4!=0) }
        }
    }
}
@Composable private fun Token(text:String,tint:Color,icon:Int=-1,on:Boolean=false) {
    val lit by animateFloatAsState(if(on)1f else 0f,if(LocalCalm.current)snap() else tween(if(on)260 else 520,if(on)380 else 0),label="Marke")
    Row(Modifier.graphicsLayer { scaleX=1f+.07f*lit;scaleY=scaleX }.clip(RoundedCornerShape(10.dp)).drawBehind { drawRect(tint.copy(.16f+.24f*lit));if(lit>0f)drawRoundRect(tint.copy(.8f*lit),cornerRadius=CornerRadius(10.dp.toPx()),style=Stroke(2.4f.dp.toPx())) }.padding(horizontal=9.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        if(icon>=0)Glyph(icon,tint,Modifier.size(15.dp))
        Text(text,color=tint,fontWeight=FontWeight.Bold,fontSize=13.5.sp,lineHeight=17.sp,maxLines=1)
    }
}
@Composable private fun Sign(s:String)=Text(s,color=Haze,fontWeight=FontWeight.Bold,fontSize=14.sp)
