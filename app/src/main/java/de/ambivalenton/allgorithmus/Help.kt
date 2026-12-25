package de.ambivalenton.allgorithmus

import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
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
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/*
 * The help page: a small sky chart with one stop for every rule, and behind every stop a little show that plays the
 * rule instead of describing it (HelpScenes.kt). It lies in a window of its own above everything else, so a fight or a
 * question waits below exactly as it was left.
 */

/** One rule of the game. The show has [steps] steps of [pace] milliseconds; [still] is the one that tells the most in a single picture. */
internal enum class Topic(val title:String,val text:String,val steps:Int,val pace:Int,val still:Int) {
    GOAL("Ziel","Richtige Antworten füllen den Planeten mit Farbe. Wird er nicht voll, bevor deine Versuche aufgebraucht sind, verlierst du ein Leben.",5,1900,2),
    POINTS("Punkte","Jede Karte bringt Farbe und einen Multiplikator. Schwere Fragen bringen von beidem mehr.",4,1500,1),
    SERIES("Serie","Richtige Antworten in Folge zählen mehr. Ein Fehler beendet die Serie, bei neuen Fragen bleibt sie.",5,1300,2),
    SUBJECTS("Drei Fächer","Drei richtige Antworten in Folge aus drei verschiedenen Fächern erhöhen den Multiplikator.",5,1500,4),
    REMATCH("Revanche","Falsch beantwortete Fragen kommen wieder. Dann zählen sie dreifach.",4,1700,3),
    MOONS("Monde","Auf einem Mond wartet ein kurzes Spiel mit einer Belohnung. Lässt du ihn aus, ist der Shop günstiger.",4,2100,2),
    MODULES("Module","Sie verstärken deine Antworten und wirken von links nach rechts. Die Farbe zeigt, wie selten ein Modul ist.",5,1500,3),
    FUNDS("Funken","Damit kaufst du im Shop ein. Nach einem Sieg bekommst du Zinsen auf alles, was du gespart hast.",4,2300,1),
    SUN("Sonne","Leuchten alle Planeten, weckst du den Allgorithmus in der Mitte. Danach fliegst du weiter ins nächste System.",5,1700,4),
    PRACTICE("Üben","Im Quiz übst du ohne Reise. Unsicher bei einer Lösung? Tippe auf das Lesezeichen, dann findest du die Frage unter „Gemerkt“ wieder.",3,2100,1)
}

/** The colour of a topic, the same on the chart and on its page. */
@Composable private fun tone(t:Topic)=when(t) {
    Topic.GOAL->Sea;Topic.POINTS->Volt;Topic.SERIES->Chain;Topic.SUBJECTS->Flare;Topic.REMATCH->Rose
    Topic.MOONS->Sea;Topic.MODULES->Orchid;Topic.FUNDS->Honey;Topic.SUN->Honey;Topic.PRACTICE->Iris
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
                Backdrop(look,calm)
                HelpPages(interest,story?.let { { leave(it) } }) { leave(null) }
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

@Composable private fun HelpPages(interest:Int,story:(()->Unit)?,close:()->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    var chart by rememberSaveable { mutableStateOf(true) }
    /** Where the rocket waits on the chart: behind the topic that was looked at last. */
    var seen by rememberSaveable { mutableIntStateOf(-1) }
    var from by remember { mutableStateOf(TransformOrigin.Center) }
    val pager=rememberPagerState { Topic.entries.size }
    val lean=rememberLean()
    val measurer=rememberTextMeasurer(48)
    val props=remember(measurer) { Props(measurer) }
    val far by animateFloatAsState(if(chart)0f else 1f,if(calm)snap() else spring(1f,120f),label="Himmel")
    val back={ fx.cue(Cue.CLOSE);chart=true }
    LaunchedEffect(pager,chart) { if(!chart)snapshotFlow { pager.currentPage }.collect { seen=it } }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1).collect { if(!chart)fx.notch(.3f) } }
    BackHandler(!chart) { back() }
    DeepSky({ far*(1.5f+pager.currentPage+pager.currentPageOffsetFraction) },{ far },lean)
    AnimatedContent(chart,Modifier.fillMaxSize().safeDrawingPadding(),label="Hilfe",contentAlignment=Alignment.TopCenter,
        transitionSpec={ flight(!targetState,from,calm) }) { map->
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.TopCenter) {
            if(map)Chart(seen,lean,props,story,close) { topic,at->
                from=at;fx.cue(Cue.OPEN)
                pager.requestScrollToPage(topic.ordinal)
                seen=topic.ordinal;chart=false
            } else Pages(pager,interest,lean,props,!chart,back,close)
        }
    }
}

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

@Composable private fun Chart(seen:Int,lean:State<Float>,props:Props,story:(()->Unit)?,close:()->Unit,open:(Topic,TransformOrigin)->Unit) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    // The rocket flies on to the topic that was open last.
    val ship=remember { Animatable(if(calm)seen+.5f else (seen-.5f).coerceAtLeast(-.5f)) }
    LaunchedEffect(seen,calm) { if(calm)ship.snapTo(seen+.5f) else { delay(260);ship.animateTo(seen+.5f,spring(.9f,28f)) } }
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
                // Stardust marks the way; what lies behind the rocket is brighter.
                val dots=n*9
                for(i in 0..dots) {
                    val k=(n-1f)*i/dots
                    val done=k<ship.value
                    val glow=.5f+.5f*sin(t*1.7f-k*2.4f)
                    drawCircle((if(done)lerp(line,Sky[(i/4)%4],.5f) else line).copy(if(done).65f+.35f*glow else .4f+.25f*glow),
                        (if(done)1.9f else 1.4f).dp.toPx(),route.at(k)+sway)
                }
                val k=ship.value
                val speed=(kotlin.math.abs(ship.velocity)/1.2f).coerceIn(0f,1f)
                val at=route.at(k)+sway+Offset(0f,2.dp.toPx()*sin(t*1.5f))
                rocket(at,route.heading(k),t,1.25f,.35f+.65f*speed)
            }
            for(topic in Topic.entries) key(topic) {
                val i=topic.ordinal
                val spot=route.stops[i]
                Landmark(topic,i,props,lean,with(density) { side.toDp() },Modifier.offset { IntOffset((spot.x-w*.23f).toInt(),(spot.y-side/2).toInt()) }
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
@Composable private fun Landmark(topic:Topic,index:Int,props:Props,lean:State<Float>,side:Dp,modifier:Modifier,click:()->Unit) {
    val clock=LocalNebula.current
    val calm=LocalCalm.current
    val vessel=remember { Vessel() }
    val source=remember { MutableInteractionSource() }
    val liquid=rememberLiquid()
    val near=.35f+.65f*hash(index,92)
    val float={ if(calm)0f else sin(clock.value*(.7f+.3f*hash(index,93))+index*1.7f) }
    Column(modifier.rise(index).springy(source).jelly(liquid,1.4f).liquidTouch(liquid)
        .clickable(source,null,role=Role.Button,onClick=click).semantics(mergeDescendants=true) {}.testTag("topic-${topic.name}"),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(side).graphicsLayer { translationX=lean.value*26.dp.toPx()*near;translationY=2.5f.dp.toPx()*near*float() },contentAlignment=Alignment.Center) {
            if(topic==Topic.MODULES) {
                val def=moduleByKey.getValue("matrixorganisation")
                MediumTile(def,Modifier.clearAndSetSemantics {}.graphicsLayer { val k=side.toPx()/size.height*.98f;scaleX=k;scaleY=k;rotationZ=-6f+3f*float() }.requiredSize(TileWidth,TileHeight))
            } else Canvas(Modifier.fillMaxSize()) { token(topic,clock.value+index,props,vessel) }
        }
        BasicText(topic.title,style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=20.sp,textAlign=TextAlign.Center,
            shadow=if(Night.luminance()>.5f)null else NebulaShadow),maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(10.sp,15.sp,.5.sp))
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
            Course({ (pager.currentPage+pager.currentPageOffsetFraction)/last },Modifier.weight(1f).height(48.dp))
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

/** A thin course from the first topic to the last with the rocket on it. */
@Composable private fun Course(place:()->Float,modifier:Modifier) {
    val clock=LocalNebula.current
    val line=if(Night.luminance()>.5f)Haze else Color.White
    Canvas(modifier.clearAndSetSemantics {}) {
        val t=clock.value
        val a=14.dp.toPx()
        val b=size.width-14.dp.toPx()
        val k=place().coerceIn(0f,1f)
        fun y(x:Float)=size.height/2+3.dp.toPx()*sin(x/size.width*9f+t*.6f)
        val n=30
        for(i in 0..n) {
            val x=a+(b-a)*i/n
            val done=i.toFloat()/n<=k
            drawCircle((if(done)Sky[(i/3)%4] else line).copy(if(done).95f else .24f),(if(done)1.6f else 1.1f).dp.toPx(),Offset(x,y(x)))
        }
        val x=a+(b-a)*k
        rocket(Offset(x,y(x)),atan2(y(x+4f)-y(x-4f),8f),t,1.1f,.8f)
    }
}

/** The step a show is at and how far it has run. */
@Stable private class Reel(val topic:Topic,calm:Boolean) {
    var step by mutableIntStateOf(if(calm)topic.still else 0)
    val p=Animatable(if(calm)1f else 0f)
    /** Counts the taps; each one starts the next step at once. */
    var taps by mutableIntStateOf(0)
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
            reel.step=(reel.step+1)%topic.steps
            reel.p.snapTo(0f)
        }
    }
    val scope=rememberCoroutineScope()
    val poke={
        fx.tick(.4f)
        scope.launch { reel.step=(reel.step+1)%topic.steps;reel.p.snapTo(if(calm)1f else 0f);reel.taps++ }
        Unit
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The words may take what they need, but a third of the page always belongs to the show.
        val words=maxHeight*.64f
        val wide=constraints.maxWidth.toFloat()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().weight(1f).clickable(remember { MutableInteractionSource() },null,onClick=poke).clearAndSetSemantics { testTag="show-${topic.name}" }) {
                Canvas(Modifier.fillMaxSize()) { show(topic,Shot(reel.step,reel.p.value,clock.value,slide().coerceIn(-1f,1f),lean.value),props) }
                if(topic==Topic.MODULES)Rack(reel,wide,slide,lean)
            }
            Column(Modifier.fillMaxWidth().heightIn(max=words).verticalScroll(rememberScrollState()).padding(horizontal=26.dp,vertical=6.dp)
                .graphicsLayer { translationX=slide()*size.width*.12f },verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Title(topic.title,30,tone(topic),Modifier.semantics { heading() })
                Text(topic.text,color=Milk,fontSize=17.sp,lineHeight=24.sp)
                Proof(topic,interest)
            }
        }
    }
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

/** The rule once more as a short sum, in the signs and colours of the game. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Proof(topic:Topic,interest:Int) {
    FlowRow(Modifier.fillMaxWidth().padding(top=2.dp).semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(7.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp),itemVerticalAlignment=Alignment.CenterVertically) {
        when(topic) {
            Topic.GOAL->{ Token("Richtig",Chain,G.SERIES);Sign("→");Token("Farbe",Volt,G.DROP) }
            Topic.POINTS->{ Token("Farbe",Volt,G.DROP);Sign("×");Token("Multiplikator",Flare);Sign("=");Token("Punkte",Honey) }
            Topic.SERIES->{ Token("1.  ×1",Haze);Sign("→");Token("2.  ×1,5",Chain);Sign("→");Token("ab 3.  ×2",Chain) }
            Topic.SUBJECTS->{ Token("3 Fächer in Folge",Milk);Sign("=");Token("Multiplikator +3",Flare) }
            Topic.REMATCH->{ Token("Fehler",Haze,6);Sign("→");Token("Richtig  ×3",Rose,5) }
            Topic.MOONS->{ Token("Belohnung",Sea,G.MOON);Sign("oder");Token("−1 im Shop",Honey,G.COIN) }
            Topic.MODULES->for(r in Rarity.entries)Token(r.title,if(r==Rarity.EPIC)Orchid else tint(r))
            Topic.FUNDS->{ Token("je 5",Honey,G.COIN);Sign("→");Token("+1",Honey,G.COIN);Sign("höchstens $interest") }
            Topic.SUN->{ Token("Alle Planeten",Sea);Sign("→");Token("Sonne wecken",Honey) }
            Topic.PRACTICE->{ Token("Lesezeichen",Honey,9);Sign("→");Token("Quiz",Iris);Sign("→");Token("Gemerkt",Iris) }
        }
    }
}
@Composable private fun Token(text:String,tint:Color,icon:Int=-1) {
    Row(Modifier.clip(RoundedCornerShape(10.dp)).background(tint.copy(.16f)).padding(horizontal=9.dp,vertical=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        if(icon>=0)Glyph(icon,tint,Modifier.size(15.dp))
        Text(text,color=tint,fontWeight=FontWeight.Bold,fontSize=13.5.sp,lineHeight=17.sp,maxLines=1)
    }
}
@Composable private fun Sign(s:String)=Text(s,color=Haze,fontWeight=FontWeight.Bold,fontSize=14.sp)
