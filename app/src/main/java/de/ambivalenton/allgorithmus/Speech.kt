package de.ambivalenton.allgorithmus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

/*
 * The speech bubble of the crew. It is made of the same liquid as the buttons, only light: a pale drop with pastel
 * clouds, dark letters and a tail that flows out of its skin towards the pilot and follows them when they walk.
 * What is said comes from Lines.kt.
 */

/** One memory for the whole app, so no line comes back soon, whichever planet is next. */
private val chatter=Chatter(feast={ Feasts.now })

/** What the pilot is saying. Null while they keep quiet. */
@Stable internal class Talk(first:Line?=null) {
    var line by mutableStateOf(first)
    /** Taps on pilot or bubble; each one starts the words anew. */
    var taps by mutableIntStateOf(0)
        private set
    /** The attempt whose news has been told: answers so far and tries left. */
    var told:Pair<Int,Int>?=null
    fun poke(v:Voyage,f:Fight) { line=chatter.poke(v,f,taps);taps++ }
}

/** Time to read a line and to enjoy it a little. */
internal fun readingTime(text:String)=1500L+58L*text.length

/** Asides before the pilot rests on the number of tries, so a table left alone gets quiet. */
private const val ASIDES=6

/**
 * The running order of a landing: hello or reaction, what is special here, the tries left, then small talk that keeps
 * coming back to the tries. [cramped] stages have no room of their own for the bubble, so it goes away in between.
 * With reduced motion the words stop at the tries and only change after an answer or a tap.
 */
@Composable internal fun rememberTalk(v:Voyage,f:Fight,react:Boolean,guide:Boolean,cramped:Boolean,guided:()->Unit):Talk {
    val calm=LocalCalm.current
    val turn=f.played.size
    val talk=remember(v.id,v.system,f.site,f.rival) { Talk() }
    val voyage by rememberUpdatedState(v)
    val fight by rememberUpdatedState(f)
    val done by rememberUpdatedState(guided)
    // A tried capsule adds a try: that is news as well.
    LaunchedEffect(talk,turn,f.turns,talk.taps) {
        suspend fun hold() { talk.line?.let { delay(readingTime(it.plain)) } }
        suspend fun rest(millis:Long) { if(cramped)talk.line=null;delay(millis) }
        val before=talk.told
        // Otherwise it was a tap: its answer is already there.
        if(before!=turn to f.turns) {
            talk.told=turn to f.turns
            if(turn==0 && before==null) {
                if(!calm)delay(650)
                talk.line=chatter.hello(voyage,fight);hold()
                for(rule in chatter.rules(voyage,fight)) { talk.line=rule;hold() }
                if(guide) { talk.line=chatter.guide(voyage,fight);hold();delay(1500);done() }
            } else if(react && before?.first!=turn) {
                // The drop flies first, then the pilot has something to say about it.
                talk.line=null
                if(!calm)delay(if(fight.last?.correct==true)900 else 350)
                talk.line=chatter.reaction(voyage,fight);hold()
            }
            talk.line=chatter.count(voyage,fight)
        }
        hold()
        if(calm)return@LaunchedEffect
        repeat(ASIDES) { n->
            rest(if(cramped)6500 else 3200)
            talk.line=chatter.aside(voyage,fight);hold()
            rest(if(cramped)5000 else 2200)
            // Every second time the tries again, and always at the end.
            if(n%2==1 || n==ASIDES-1) { talk.line=chatter.count(voyage,fight);hold() }
        }
        if(cramped)talk.line=null
    }
    return talk
}

/** One last line over a place after the fight. */
@Composable internal fun rememberFarewell(v:Voyage,f:Fight):Talk {
    val calm=LocalCalm.current
    val talk=remember(v.id,f.site) { Talk() }
    LaunchedEffect(talk,calm) {
        if(!calm)delay(if(f.won)2100 else 700)
        talk.line=chatter.end(v,f)
    }
    return talk
}

private val SpeechInk=Color(0xff1a2036)
private val SpeechPaper=Color(0xfffffdf7)

/** The words with the marked parts in bold. */
internal fun spoken(text:String):AnnotatedString=buildAnnotatedString {
    text.split('*').forEachIndexed { i,part-> if(i%2==1)withStyle(SpanStyle(fontWeight=FontWeight.Black)) { append(part) } else append(part) }
}

/** Sets [text] as large as it fits into [width] × [height] without cutting a word, in evenly long lines. */
internal fun TextMeasurer.speech(text:String,width:Int,height:Int,density:Density,large:Dp):TextLayoutResult {
    val words=spoken(text)
    var size=large
    while(true) {
        val style=with(density) {
            TextStyle(color=SpeechInk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=size.toSp(),lineHeight=(size*1.22f).toSp(),lineBreak=LineBreak.Heading)
        }
        val set=measure(words,style,constraints=Constraints(maxWidth=width),density=density)
        val whole=(0 until set.lineCount-1).all { l-> set.getLineEnd(l).let { words[it-1].isWhitespace() || words[it-1]=='-' || words.getOrNull(it)?.isWhitespace()==true } }
        if(whole && set.size.height<=height || size<=9.dp)return set
        size-=.5.dp
    }
}

/**
 * The bubble within [room], leaning against the side where the pilot is. [inset] is how far the stage reaches beyond
 * this box on each side, as the figure is found in the coordinates of the stage.
 */
@Composable internal fun SpeechBubble(talk:Talk,actor:Actor,room:DpRect,tint:Color,tone:Color,inset:Dp,tap:()->Unit={}) {
    val calm=LocalCalm.current
    val density=LocalDensity.current
    val measurer=rememberTextMeasurer()
    val liquid=rememberLiquid()
    val clock=LocalNebula.current
    val shown=remember { Animatable(0f) }
    val line=talk.line
    // While the bubble shrinks away it keeps its last words.
    var last by remember(talk) { mutableStateOf(line) }
    if(line!=null && last!=line)last=line
    LaunchedEffect(line==null,calm) {
        val goal=if(line==null)0f else 1f
        if(calm)shown.snapTo(goal) else shown.animateTo(goal,if(goal>0f)spring(.52f,260f) else tween(170))
    }
    // Every new line sends a wave through the skin.
    LaunchedEffect(line) { if(line!=null)liquid.splash() }
    val said=last ?: return
    val large=14.5.dp*density.fontScale.coerceIn(.95f,1.15f)
    val padX=13.dp
    val padY=9.dp
    // The figure stands to the right of its words on a planet and to the left before a star.
    val left=room.left>8.dp
    val art=remember { SpeechArt() }
    val click by rememberUpdatedState(tap)
    Box(Modifier.offset(room.left,room.top).width(room.width).height(room.height),
        contentAlignment=if(left)Alignment.TopStart else Alignment.TopEnd) {
        Box(Modifier.testTag("speech")
            .onPlaced { art.at=it.positionInParent() }
            .graphicsLayer {
                val k=shown.value
                alpha=(k*1.6f).coerceIn(0f,1f)
                scaleX=.35f+.65f*k;scaleY=.35f+.65f*k
                transformOrigin=TransformOrigin(if(left)0f else 1f,.6f)
            }
            .jelly(liquid,.5f)
            .liquidTouch(liquid)
            .pointerInput(Unit) { detectTapGestures { click() } }
            .clearAndSetSemantics { if(line!=null)contentDescription=line.plain }
            .drawBehind {
                val shift=with(density) { Offset(room.left.toPx()+inset.toPx(),room.top.toPx()) }+art.at
                art.draw(this,actor.hit.translate(-shift),left,clock.value,tint,tone,liquid,calm)
            }
            .padding(horizontal=padX,vertical=padY)) {
            AnimatedContent(said,transitionSpec={
                if(calm)fadeIn(snap()) togetherWith fadeOut(snap()) using SizeTransform(false) { _,_->snap() }
                else fadeIn(tween(240,130)) togetherWith fadeOut(tween(110)) using SizeTransform(false) { _,_->spring(.6f,240f) }
            },contentAlignment=Alignment.Center,label="Sprechblase") { words->
                val set=remember(words,room,density) {
                    with(density) { measurer.speech(words.text,(room.width-padX*2).roundToPx(),(room.height-padY*2).roundToPx(),density,large) }
                }
                val from=(0 until set.lineCount).minOf { set.getLineLeft(it) }
                val to=(0 until set.lineCount).maxOf { set.getLineRight(it) }
                Canvas(with(density) { Modifier.size((to-from).toDp(),set.size.height.toDp()) }) { drawText(set,topLeft=Offset(-from,0f)) }
            }
        }
    }
}

/** The drop itself, with its tail. Keeps its path and points between frames. */
private class SpeechArt {
    var at=Offset.Zero
    private val path=Path()
    private val points=FloatArray(2*180)
    private var tip=Offset.Unspecified

    /** [figure] is where the pilot stands, as seen from the bubble. */
    fun draw(d:DrawScope,figure:Rect,left:Boolean,t:Float,tint:Color,tone:Color,liquid:Liquid,calm:Boolean)=with(d) {
        val u=1.dp.toPx()
        val w=size.width
        val h=size.height
        val side=if(left)0f else w
        val out=if(left)-1f else 1f
        // The tail points at the head and stays short: it says who talks and never touches the figure.
        val head=if(figure.width>0f)Offset(if(left)figure.right else figure.left,figure.top+figure.height*.42f) else Offset(side+out*14*u,h*.6f)
        val reach=((head.x-side)*out).coerceIn(9*u,20*u)
        val goal=Offset(side+out*reach,head.y.coerceIn(-6*u,h+10*u))
        tip=if(calm || tip==Offset.Unspecified)goal else tip+(goal-tip)*.14f
        val root=Offset(side,tip.y.coerceIn(min(17*u,h/2),max(h-17*u,h/2)))
        val pull=tip-root
        val wide=min(15*u,h*.42f)
        outline(path,points,size,min(20*u,h/2),1.7f*u,t*1.15f,11,liquid.at,liquid.touch.value*4*u,26*u,abs(liquid.wobble.value)*1.6f*u) { p->
            for(i in 0 until p.size/2) {
                val dx=p[2*i]-root.x
                val dy=p[2*i+1]-root.y
                val far=kotlin.math.sqrt(dx*dx+dy*dy)/wide
                if(far>=1f)continue
                // Wide at the root and drawn out to a soft point.
                val k=(1f-far)*(1f-far)*(1f+.35f*far)
                p[2*i]+=pull.x*k
                p[2*i+1]+=pull.y*k-dy*.35f*k
            }
        }
        // A soft shadow lifts the bubble off sky and planet.
        for((grow,alpha) in listOf(7f to .07f,3.5f to .13f))translate(0f,2.2f*u) { drawPath(path,Color(0xff050812).copy(alpha),style=Stroke(grow*u)) }
        drawPath(path,SpeechPaper)
        clipPath(path) {
            // The clouds of the buttons, thinned with a lot of light.
            val clouds=listOf(tint,tone,Color(0xff8fe3ff),Color(0xffffd9a0))
            for((k,c) in clouds.withIndex()) {
                val o=Offset(w*(.5f+.52f*sin(t*(.19f+.05f*k)+k*1.9f)),h*(.5f+.6f*sin(t*(.26f+.05f*k)+k*2.7f)))
                val r=max(w*.42f,h*.8f)
                val pale=lerp(c,Color.White,.38f)
                drawCircle(Brush.radialGradient(listOf(pale.copy(.62f),pale.copy(.26f),pale.copy(0f)),o,r),r,o)
            }
            // Wet light along the top.
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(.75f),Color.White.copy(0f)),0f,h*.42f),Offset(-24*u,0f),Size(w+48*u,h))
        }
        val s=.5f+.5f*sin(t*.3f)
        drawPath(path,Brush.linearGradient(listOf(lerp(tint,Color.White,.15f),lerp(tone,Color.White,.2f),Color(0xff8fe3ff),lerp(tint,Color.White,.15f)),
            Offset(w*s,0f),Offset(w*(1f-s),h)),style=Stroke(1.5f*u))
    }
}
