@file:OptIn(ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*

/*
 * The card trainer: a pile of cards on the open sky. The top card follows the finger, turns over on a tap and flies off to
 * the right when its term was known. A missed one swings out to the left and slides back under the pile. Which cards lie
 * there and how many is decided in Deck.kt.
 */

/** The subjects to choose from in two columns, inside the bubble of the key. Without a choice all of them are in. */
@Composable internal fun ColumnScope.AnkiPicker(vm:Cabin,start:(Set<String>)->Unit) {
    var chosen by rememberSaveable { mutableStateOf(listOf<String>()) }
    val fx=LocalSound.current
    val subjects=remember(vm.mind.bank) { vm.mind.bank.filter { it.isCard }.map { it.subject }.distinct().sortedBy { it.lowercase(java.util.Locale.GERMAN) } }
    Column(Modifier.fillMaxWidth().semantics { selectableGroup() },verticalArrangement=Arrangement.spacedBy(7.dp)) {
        (listOf<String?>(null)+subjects).chunked(2).forEach { pair->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                for(c in pair) {
                    val on=if(c==null)chosen.isEmpty() else c in chosen
                    val name=c ?: "Alle Fächer"
                    val source=remember { MutableInteractionSource() }
                    Box(Modifier.weight(1f).fillMaxHeight().heightIn(min=44.dp).springy(source).choice(on,c?.let { subjectColor(it) } ?: Iris,15.dp,seedOf(name))
                        .clickable(source,null) {
                            fx.cue(if(on && c!=null)Cue.UNCHOOSE else Cue.CHOOSE)
                            chosen=if(c==null)emptyList() else (if(on)chosen-c else chosen+c).let { if(it.size==subjects.size)emptyList() else it }
                        }.semantics(mergeDescendants=true) { selected=on;role=Role.Checkbox }.testTag("anki-$name")
                        .padding(horizontal=11.dp,vertical=6.dp),contentAlignment=Alignment.CenterStart) {
                        Name(name,14,if(on)FontWeight.Bold else FontWeight.Medium)
                    }
                }
                if(pair.size==1)Spacer(Modifier.weight(1f))
            }
        }
    }
    Box(Modifier.testTag("anki-start")) {
        Action(when(chosen.size) { 0->"Starten";1->"1 Fach starten";else->"${chosen.size} Fächer starten" },tint=Sea) { start(chosen.toSet()) }
    }
}
/** Names side by side keep one size. In very large type they grow only as far as the longest of them fits. */
@Composable private fun Name(s:String,size:Int,weight:FontWeight) {
    val grown=LocalDensity.current.fontScale
    val most=if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp<380)1f else 1.18f
    Text(s,color=NebulaInk,fontFamily=Prose,fontWeight=weight,fontSize=(size*min(grown,most)/grown).sp,style=TextStyle(shadow=NebulaShadow),maxLines=1,softWrap=false)
}

/** What a horizontal throw means: 1 known, -1 missed, 0 not far enough. [v] is in pixels a second, [flick] a quick one. */
internal fun throwOf(x:Float,v:Float,width:Float,flick:Float)=when {
    abs(x)>width*.25f->if(v*x<0 && abs(v)>flick)0 else sign(x).toInt()
    abs(v)>flick && x*v>0->sign(v).toInt()
    else->0
}

/** The card in the hand: where it is, how far it has turned and since when it lies open. */
@Stable private class Hand(val index:Int,private val scope:CoroutineScope,private val calm:Boolean) {
    val at=Animatable(Offset.Zero,Offset.VectorConverter)
    /** Degrees around the upright axis. Every tap adds half a turn. */
    val turn=Animatable(0f)
    var side by mutableIntStateOf(0)
        private set
    var turned by mutableStateOf(false)
        private set
    /** Held by its lower half a card swings the other way. */
    var grip=1f
    private val since=System.nanoTime()
    val ms get()=(System.nanoTime()-since)/1_000_000
    val back get()=side%2==1
    fun flip() {
        side++;turned=true
        scope.launch { if(calm)turn.snapTo(180f*side) else turn.animateTo(180f*side,spring(.6f,120f,visibilityThreshold=.05f)) }
    }
    fun move(by:Offset) { scope.launch { at.snapTo(at.value+by) } }
    fun home() { scope.launch { at.animateTo(Offset.Zero,spring(.52f,260f)) } }
}
/** A card on its way: off to the right, off to the left, or round to the left and back under the pile at [depth]. */
private class Flight(val index:Int,val card:Drawn,val from:Offset,val speed:Offset,val turn:Float,val grip:Float,val right:Boolean,val depth:Int) { val under get()=depth>=0 }

/** How a card lies at [depth] in the pile: never quite straight, a little lower and smaller the deeper it lies. The top one lies straight. */
private class Lie(val turn:Float,val x:Float,val y:Float,val scale:Float)
private fun lie(card:Int,depth:Float,u:Float):Lie {
    val loose=depth.coerceIn(0f,1f)
    val d=min(depth,PILE.toFloat())
    return Lie((hash(card,71)-.5f)*9f*loose,(hash(card,72)-.5f)*13f*u*loose,(d*2.6f+(hash(card,73)-.5f)*5f*loose)*u,1f-.006f*d)
}
/** Cards of the pile that can be seen. */
private const val PILE=14

/** The whole page. [close] lets the liquid run back into the key it came from. */
@Composable internal fun AnkiPage(vm:Cabin,close:()->Unit) {
    // The choice stays while the page is on its way out.
    val subjects=remember { vm.anki.orEmpty() }
    val leave={ vm.putAway();close() }
    BackHandler { leave() }
    LaunchedEffect(Unit) { vm.deal(subjects) }
    val run=vm.run?.takeIf { it.subjects==subjects }
    val report=rememberReport(vm)
    val calm=LocalCalm.current
    Column(Modifier.fillMaxSize().padding(top=8.dp,bottom=12.dp).testTag("anki-page"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line(Modifier.padding(horizontal=18.dp)) {
            Title(subjects.singleOrNull() ?: "Anki",26,modifier=Modifier.weight(1f))
            if(run!=null && !run.done)Text("${run.queue.size}",color=Haze,style=numerals,fontWeight=FontWeight.Light,fontSize=16.sp,maxLines=1,
                modifier=Modifier.testTag("anki-left").semantics { contentDescription="Noch ${counted(run.queue.size,"Karte","Karten")}" })
            Knob(6,"Karten schließen",click=leave)
        }
        // The last card gets the time to leave before the result comes.
        var over by remember { mutableStateOf(run?.done==true) }
        LaunchedEffect(run?.done) { if(run?.done==true) { if(!over)delay(if(calm)120 else 520);over=true } else over=false }
        AnimatedContent(over && run?.done==true,Modifier.weight(1f).fillMaxWidth(),label="Stapel",transitionSpec={ inwards(targetState,calm) }) { done->
            val shown=remember(done) { run }
            if(done && shown!=null)Harvest(vm,shown,{ vm.deal(subjects) },leave)
            else if(run!=null)key(run.cards) { CardTable(run,report?.clusters.orEmpty(),"cards" !in vm.state.meta.hints) { known,turned,ms->
                if("cards" !in vm.state.meta.hints)vm.hint("cards")
                vm.swipe(known,turned,ms)
            } }
        }
    }
}

/** The pile and the three keys. */
@Composable private fun CardTable(run:Run,clusters:List<Cluster>,help:Boolean,swipe:(Boolean,Boolean,Long)->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val scope=rememberCoroutineScope()
    val turnNumber=run.tries.sum()
    val hand=remember(turnNumber) { Hand(run.queue.firstOrNull() ?: -1,scope,calm) }
    val flights=remember { mutableStateListOf<Flight>() }
    /** How far the pile still has to rise after its top card left. */
    val rise=remember { Animatable(0f) }
    /** The cards fall onto the table one after the other. */
    val dealt=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(Unit) { if(!calm) { fx.cue(Cue.PACK);dealt.animateTo(1f,tween(950,easing=LinearEasing)) } }
    val bright=Night.luminance()>.5f
    val art=clusters.associate { it.subject to rememberGalaxyOf(it) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val u=LocalDensity.current.density
        val keys=78.dp
        val room=maxHeight-keys
        val wide=min(min(maxWidth-56.dp,(room-44.dp)/1.18f),400.dp)
        val tall=min(room-44.dp,wide*1.42f)
        val w=wide.value*u
        val reach=constraints.maxWidth.toFloat()
        fun pull()=(hand.at.value.x/(w*.25f)).coerceIn(-1f,1f)
        fun depth(i:Int)=(i+rise.value-(if(i>0)abs(pull())*.45f else 0f)).coerceAtLeast(0f)
        fun go(right:Boolean,speed:Offset=Offset.Zero) {
            val card=run.top ?: return
            val back=!right && run.returns
            // The next card continues from where the pull had already lifted it.
            val left=1f-abs(pull())*.45f
            flights+=Flight(hand.index,card,hand.at.value,speed,hand.turn.value,hand.grip,right,if(back)run.queue.size-1 else -1)
            scope.launch { rise.snapTo(if(calm)0f else left);rise.animateTo(0f,spring(.62f,210f,visibilityThreshold=.002f)) }
            fx.answer(right)
            swipe(right,hand.turned,hand.ms)
        }
        val turnOver={ if(run.top!=null) { fx.cue(Cue.CARD_PICK);hand.flip() } }
        Box(Modifier.fillMaxWidth().height(room),contentAlignment=Alignment.Center) {
            Box(Modifier.size(wide,tall)) {
                val away=flights.mapTo(HashSet()) { it.index }
                // Everything below the second card is only edges, drawn in one go.
                val rest=run.queue.drop(2).filter { it !in away }
                Canvas(Modifier.matchParentSize().zIndex(1f)) {
                    for((k,card) in rest.withIndex().toList().take(PILE).asReversed()) {
                        val l=lie(card,depth(k+2),u)
                        val fall=falling(dealt.value,1f-(k+2f)/PILE)
                        if(fall<=0f)continue
                        withTransform({ translate(l.x,l.y-(1f-fall)*size.height*1.6f);rotate(l.turn+(1f-fall)*22f*(hash(card,74)-.5f));scale(l.scale,l.scale) }) {
                            sheet(subjectColor(run.cards[card].q.subject),false,.5f,k%3==0,bright)
                        }
                    }
                }
                // The two upper cards share one place in the composition: the second one becomes the top one without being built anew.
                for((k,i) in run.queue.take(2).withIndex())if(k==0 || i !in away)key("card",i,run.tries[i]) {
                    val card=run.cards[i]
                    val top=k==0
                    val flick=650*u
                    val hold=if(!top)Modifier.clearAndSetSemantics {} else Modifier.testTag("card").clearAndSetSemantics {
                        contentDescription=card.words(hand.back)
                        role=Role.Button
                        liveRegion=LiveRegionMode.Polite
                        onClick("Umdrehen") { turnOver();true }
                        customActions=listOf(CustomAccessibilityAction("Weiß ich") { go(true);true },CustomAccessibilityAction("Weiß ich nicht") { go(false);true })
                    }.pointerInput(hand) { detectTapGestures { turnOver() } }.pointerInput(hand) {
                        val track=VelocityTracker()
                        var armed=false
                        detectDragGestures({ p-> track.resetTracking();hand.grip=if(p.y>size.height*.6f)-1f else 1f;fx.cue(Cue.GRAB) },{
                            val v=track.calculateVelocity()
                            val to=throwOf(hand.at.value.x,v.x,w,flick)
                            if(to==0)hand.home() else go(to>0,Offset(v.x,v.y))
                        },{ hand.home() }) { change,by->
                            track.addPointerInputChange(change)
                            change.consume()
                            hand.move(by)
                            val far=abs(hand.at.value.x+by.x)>w*.25f
                            if(far!=armed) { armed=far;fx.notch(if(far).5f else .25f) }
                        }
                    }
                    TrainerCard(card,art[card.q.subject],help,Modifier.zIndex(3f-k).then(hold).graphicsLayer {
                        val l=lie(i,depth(k),u)
                        val p=if(top)hand.at.value else Offset.Zero
                        val fall=falling(dealt.value,if(top)1f else .93f)
                        translationX=p.x+l.x;translationY=p.y+l.y-(1f-fall)*size.height*1.6f
                        rotationZ=l.turn+(if(top)hand.grip*p.x/w*13f else 0f)
                        scaleX=l.scale;scaleY=l.scale
                        alpha=if(fall<=0f)0f else 1f
                    },{ if(top)hand.turn.value else 0f },{ if(top)pull() else 0f },{ if(top)hand.at.value.y/w else 0f })
                }
                for(f in flights.toList())key("flight",f) { FlyingCard(f,art[f.card.q.subject],w,reach,u) { flights-=f } }
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).widthIn(max=460.dp).fillMaxWidth().padding(horizontal=18.dp).height(keys),
            horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.Bottom) {
            val on=run.top!=null
            CardKey(6,"Falsch",Rose,on,"card-wrong",Modifier.weight(1f)) { go(false) }
            CardKey(20,"Umdrehen",Iris,on,"card-flip",Modifier.weight(1f)) { turnOver() }
            CardKey(5,"Richtig",Sea,on,"card-right",Modifier.weight(1f)) { go(true) }
        }
    }
}
@Composable private fun rememberGalaxyOf(c:Cluster)=key(c.subject) { rememberGalaxy(c) }
/** Progress of the card that falls last in line at [turn] (0 the lowest, 1 the top one), with a soft landing. */
private fun falling(t:Float,turn:Float):Float { val k=((t-turn.coerceIn(0f,1f)*.62f)/.38f).coerceIn(0f,1f);return 1f-(1f-k).pow(3) }

@Composable private fun CardKey(icon:Int,label:String,tint:Color,ready:Boolean,tag:String,modifier:Modifier,click:()->Unit) {
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(ready,colors,modifier.testTag(tag),energy=.85f,corner=26.dp,amp=2.2.dp,seed=seedOf(label),minHeight=66.dp,pad=PaddingValues(horizontal=6.dp,vertical=8.dp),
        semantics={ text=AnnotatedString(label);role=Role.Button;if(!ready)disabled() },onClick=click) { ink->
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Glyph(icon,ink,Modifier.size(24.dp))
            Name(label,14,FontWeight.Bold)
        }
    }
}

/** The way of a card after the verdict. */
@Composable private fun FlyingCard(f:Flight,art:GalaxyArt?,w:Float,reach:Float,u:Float,done:()->Unit) {
    val calm=LocalCalm.current
    val x=remember { Animatable(f.from.x) }
    val y=remember { Animatable(f.from.y) }
    var under by remember { mutableStateOf(false) }
    val sink=remember { Animatable(0f) }
    val lie=remember { lie(f.index,f.depth.coerceAtLeast(0).toFloat(),u) }
    // It keeps the side it showed on the way out and lies face up again under the pile.
    val flat=(f.turn/180f).roundToInt()*180f
    LaunchedEffect(f) {
        if(!calm) {
            val way=if(f.right)1f else -1f
            launch { y.animateTo(f.from.y+f.speed.y*.12f+(if(f.under)-12f else 40f)*u,spring(1f,90f),f.speed.y) }
            if(f.under) {
                x.animateTo(-w*1.06f,spring(1f,330f,visibilityThreshold=12f),f.speed.x.coerceIn(-6000f,0f))
                under=true
                launch { sink.animateTo(1f,spring(.8f,170f)) }
                launch { y.animateTo(lie.y,spring(.8f,170f)) }
                x.animateTo(lie.x,spring(.74f,170f,visibilityThreshold=1f))
            } else x.animateTo(way*(reach*.5f+w*.8f),spring(1f,130f,visibilityThreshold=30f),way*abs(f.speed.x).coerceIn(700*u,6000f))
        }
        done()
    }
    TrainerCard(f.card,art,false,Modifier.zIndex(if(under)0f else 4f).clearAndSetSemantics {}.graphicsLayer {
        val k=sink.value
        translationX=x.value;translationY=y.value
        rotationZ=(f.grip*x.value/w*13f)*(1f-k)+lie.turn*k*(if(f.under)1f else 0f)
        val s=1f+(lie.scale-1f)*k
        scaleX=s;scaleY=s
    },{ if(f.under)flat*(1f-sink.value) else flat },{ if(f.right)1f else -(1f-sink.value) },{ 0f })
}

/** What a side of the card says, for the screen reader. */
private fun Drawn.words(back:Boolean):String {
    val (meaning,example)=q.sides()
    return if(!back) { if(reverse)"$meaning. Welcher Begriff ist das?" else "${q.solution}. ${q.subject}" }
        else if(reverse)"${q.solution}. $example" else "$meaning. $example"
}
internal fun Exercise.sides()=why.split('\n',limit=2).let { it[0].removePrefix("$solution – ").replaceFirstChar { c->c.uppercase() } to it.getOrElse(1) { "" }.removePrefix("Beispiel: ") }

/**
 * One card with two sides. [turn] is its angle in degrees, [pull] the verdict it is being pulled to (-1 to 1) and [nod] how far it
 * is dragged up or down. The layers read them while drawing, so a moving card never lays anything out again.
 */
@Composable private fun TrainerCard(card:Drawn,art:GalaxyArt?,help:Boolean,modifier:Modifier,turn:()->Float,pull:()->Float,nod:()->Float) {
    val tone=subjectColor(card.q.subject)
    val (meaning,example)=remember(card) { card.q.sides() }
    val clock=LocalNebula.current
    val bright=Night.luminance()>.5f
    val good=Sea
    val bad=Rose
    fun up():Boolean=cos(turn()*PI/180)>=0
    Box(modifier.fillMaxSize()) {
        // The shadow stays on the table while the card turns above it.
        Canvas(Modifier.matchParentSize()) {
            val lift=abs(sin(turn()*PI/180)).toFloat()*.8f+abs(pull())*.35f
            val narrow=(1f-.72f*abs(sin(turn()*PI/180)).toFloat())
            val fall=(5f+20f*lift).dp.toPx()
            withTransform({ translate(0f,fall);scale(narrow,1f) }) { shade(.72f-.22f*lift,(17f+17f*lift).dp.toPx(),bright) }
        }
        Box(Modifier.matchParentSize().graphicsLayer {
            val a=turn()
            val lift=abs(sin(a*PI/180)).toFloat()
            rotationY=a%360f-pull()*7f
            rotationX=(nod()*9f).coerceIn(-10f,10f)
            cameraDistance=11f*density
            scaleX=1f+.05f*lift;scaleY=scaleX
            translationY=-14.dp.toPx()*lift
        }) {
            for(back in listOf(false,true))Box(Modifier.matchParentSize().graphicsLayer {
                alpha=if(up()!=back)1f else 0f
                if(back)scaleX=-1f
            }.drawBehind { sheet(tone,back,.5f+pull()*.5f+sin((turn()*PI/180)).toFloat()*.9f) }) {
                if(!back && art!=null && !card.reverse)Canvas(Modifier.matchParentSize()) {
                    if(up())clipRect { galaxy(art,pen,Offset(size.width/2,size.height*.34f),size.width*.42f,clock.value,.8f) }
                }
                Column(Modifier.matchParentSize().padding(horizontal=24.dp,vertical=22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    if(back!=card.reverse) {
                        // The meaning: on the back, or on the front of a card asked the other way round.
                        CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides TextStyle(shadow=NebulaShadow)) {
                            FitWords(if(back)card.q.solution else "Welcher Begriff ist das?",lerp(tone,Color.White,.45f),17f,9f,2,Modifier.fillMaxWidth(),FontWeight.Bold,TextAlign.Center)
                        }
                        Box(Modifier.weight(1.4f).fillMaxWidth().padding(vertical=12.dp),contentAlignment=Alignment.Center) { Reading(meaning,24f,FontWeight.SemiBold) }
                        if(back && example.isNotBlank()) {
                            Canvas(Modifier.width(54.dp).height(8.dp)) { drawLine(tone.copy(.7f),Offset(0f,size.height/2),Offset(size.width,size.height/2),2.dp.toPx(),StrokeCap.Round) }
                            Box(Modifier.weight(1f).fillMaxWidth().padding(top=10.dp),contentAlignment=Alignment.Center) { Reading(example,16f,FontWeight.Normal,.86f) }
                        }
                    } else {
                        // The term, below its galaxy on the front and above the example on the back.
                        if(!back)Spacer(Modifier.weight(1.15f))
                        Box(Modifier.weight(if(back)1f else .75f).fillMaxWidth(),contentAlignment=Alignment.Center) {
                            CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides TextStyle(shadow=NebulaShadow)) {
                                FitWords(card.q.solution,NebulaInk,32f,12f/LocalDensity.current.fontScale,3,Modifier.fillMaxWidth(),FontWeight.Bold,TextAlign.Center)
                            }
                        }
                        if(back)Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter) { Reading(example,16f,FontWeight.Normal,.86f) }
                    }
                    if(!back)Text(if(help)"Tippen zum Umdrehen" else card.q.subject,color=lerp(tone,Color.White,.4f).copy(.9f),fontFamily=Prose,fontWeight=FontWeight.Medium,fontSize=13.sp,
                        lineHeight=17.sp,textAlign=TextAlign.Center)
                }
                // The verdict shows on the card before the finger lets go.
                Canvas(Modifier.matchParentSize()) {
                    val p=pull()
                    if(abs(p)>.02f)drawRoundRect((if(p>0)good else bad).copy(.30f*abs(p)),cornerRadius=CornerRadius(CORNER.toPx()))
                }
                for(right in listOf(true,false))Box(Modifier.align(if(right)Alignment.TopStart else Alignment.TopEnd).padding(12.dp).graphicsLayer {
                    val p=(if(right)pull() else -pull()).coerceIn(0f,1f)
                    alpha=p;rotationZ=if(right)-11f else 11f
                    val s=1.25f-.25f*p
                    scaleX=s;scaleY=s
                }.size(70.dp).drawBehind { drawCircle(if(right)good else bad,27.dp.toPx());drawCircle(Color.White.copy(.5f),27.dp.toPx(),style=Stroke(1.5.dp.toPx())) },contentAlignment=Alignment.Center) {
                    Glyph(if(right)5 else 6,Deep,Modifier.size(30.dp))
                }
            }
        }
    }
}
private val pen=StarPen()
/** Text on a card: as large as it fits, and a long word never breaks but between its syllables. */
@Composable private fun Reading(s:String,size:Float,weight:FontWeight,strength:Float=1f)=
    CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides TextStyle(shadow=NebulaShadow)) {
        val grown=LocalDensity.current.fontScale
        FitWords(s,NebulaInk.copy(strength),size,min(size,12f/grown),12,Modifier.fillMaxWidth(),weight,TextAlign.Center)
    }

private val CORNER=28.dp
/** The soft edge of a shadow, worked out once: full in the middle, gone at the rim. */
private val soft by lazy {
    val n=2*SOFT
    val px=IntArray(n*n) { i->
        fun off(v:Int)=(if(v<SOFT)SOFT-1-v else v-SOFT).toFloat()
        val k=((hypot(off(i%n),off(i/n))/(SOFT-1)-.2f)/.8f).coerceIn(0f,1f)
        val a=1f-k*k*(3f-2f*k)
        (a*255).roundToInt() shl 24
    }
    android.graphics.Bitmap.createBitmap(px,n,n,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
}
private const val SOFT=48
/** The shadow of a card, stretched out of [soft] in nine parts. It reaches about [spread] beyond the edge and is fainter on a bright sky. */
private fun DrawScope.shade(strength:Float,spread:Float,bright:Boolean) {
    val x=intArrayOf(-spread.roundToInt(),(1.5f*spread).roundToInt(),(size.width-1.5f*spread).roundToInt(),(size.width+spread).roundToInt())
    val y=intArrayOf((-spread*.7f).roundToInt(),(1.8f*spread).roundToInt(),(size.height-1.2f*spread).roundToInt(),(size.height+1.3f*spread).roundToInt())
    val from=intArrayOf(0,SOFT-1,SOFT+1,2*SOFT)
    for(i in 0..2)for(j in 0..2)drawImage(soft,IntOffset(from[i],from[j]),IntSize(from[i+1]-from[i],from[j+1]-from[j]),
        IntOffset(x[i],y[j]),IntSize(x[i+1]-x[i],y[j+1]-y[j]),alpha=(if(bright).45f else 1f)*strength)
}
/** The stock of a card: a visible edge, dark glass in the colour of the subject and a light that runs over it as it tilts ([light], 0 to 1). */
private fun DrawScope.sheet(tone:Color,back:Boolean,light:Float,soft:Boolean=false,bright:Boolean=false) {
    val r=CornerRadius(CORNER.toPx())
    val u=1.dp.toPx()
    if(soft)shade(.45f,11*u,bright)
    drawRoundRect(lerp(tone,Color.Black,.62f),Offset(0f,2.4f*u),size,r)
    val a=lerp(Deep,tone,if(back).34f else .24f)
    val b=lerp(Deep,tone,if(back).15f else .07f)
    drawRoundRect(Brush.linearGradient(listOf(a,b),Offset(size.width*.1f,0f),Offset(size.width*.8f,size.height)),cornerRadius=r)
    drawRoundRect(Brush.radialGradient(listOf(tone.copy(if(back).26f else .20f),Color.Transparent),Offset(size.width*(if(back).15f else .9f),size.height*(if(back)1f else .98f)),size.width*.95f),cornerRadius=r)
    val x=size.width*(light*1.7f-.35f)
    drawRoundRect(Brush.linearGradient(0f to Color.Transparent,.5f to Color.White.copy(.10f),1f to Color.Transparent,
        start=Offset(x-size.width*.34f,0f),end=Offset(x+size.width*.34f,size.height*.32f)),cornerRadius=r)
    drawRoundRect(Brush.linearGradient(listOf(lerp(tone,Color.White,.55f).copy(.95f),tone.copy(.45f),lerp(tone,Color.White,.2f).copy(.7f)),Offset.Zero,Offset(size.width,size.height)),
        Offset(.7f*u,.7f*u),Size(size.width-1.4f*u,size.height-1.4f*u),r,style=Stroke(1.4f*u))
}

/** The result of a stack: how many terms were there at once, and which ones come back soon. */
@Composable private fun Harvest(vm:Cabin,run:Run,again:()->Unit,close:()->Unit) {
    val missed=run.cards.filterIndexed { i,_->run.first[i]==false }
    val share=run.known.toFloat()/run.cards.size.coerceAtLeast(1)
    val pilot=vm.state.voyage?.pilot ?: Pilot.LUNA
    val fx=LocalSound.current
    LaunchedEffect(Unit) { fx.cue(Cue.DAY) }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp).testTag("anki-done"),horizontalAlignment=Alignment.CenterHorizontally) {
        Column(Modifier.weight(1f).fillMaxWidth().softScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterVertically)) {
            Mascot(pilot,Modifier.size(132.dp).rise(0),mood=if(share>=.8f)Mood.CHEER else Mood.HAPPY)
            Title("Stapel geschafft",28,modifier=Modifier.rise(1),align=TextAlign.Center)
            Copy(if(missed.isEmpty())"Du wusstest alle ${run.cards.size} Karten auf Anhieb." else "${run.known} von ${run.cards.size} Karten wusstest du auf Anhieb.",Milk,17,Modifier.rise(2),TextAlign.Center)
            if(missed.isNotEmpty()) {
                Copy(if(missed.size==1)"Dieser Begriff kommt bald wieder:" else "Diese Begriffe kommen bald wieder:",size=14,modifier=Modifier.rise(3),align=TextAlign.Center)
                FlowRow(Modifier.rise(4),horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    for(p in missed.take(8)) {
                        val tint=subjectColor(p.q.subject)
                        Text(p.q.solution,Modifier.nebula(remember(tint) { mediumColors(tint) },true,.6f,veil=.16f,amp=1.2.dp,corner=15.dp,glow=false,seed=seedOf(p.q.id))
                            .padding(horizontal=13.dp,vertical=8.dp),color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=18.sp,style=TextStyle(shadow=NebulaShadow))
                    }
                }
                if(missed.size>8)Copy("und ${missed.size-8} weitere",size=13)
            }
        }
        Column(Modifier.widthIn(max=460.dp).padding(top=8.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Action("Noch ein Stapel",!vm.busy,Sea,icon=G.CARDS,click=again)
            Ghost("Zurück zum Lexikon",G.BACK,click=close)
        }
    }
}
