package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/*
 * A key that becomes a whole page. Its liquid swells until it covers the screen, the place changes behind it, and the
 * liquid clears up over the new page. On the way back the page fills with liquid again and contracts into the key.
 */

/** The one passage between a key and its page. */
@Stable class Tide {
    internal class Passage(val from:Rect,val colors:List<Color>,val opening:Boolean,val change:()->Unit)
    internal var passage by mutableStateOf<Passage?>(null)
    private var home:Pair<Rect,List<Color>>?=null
    /** While the liquid covers the screen, the pages below change places without a movement of their own. */
    val covering get()=passage!=null
    /**
     * Lets the element at [from], in window pixels, grow over the screen and calls [change] while it covers everything.
     * [home] is the key to return to, when the way leads through a bubble.
     */
    fun open(from:Rect,colors:List<Color>,home:Rect=from,change:()->Unit) {
        if(passage!=null)return
        this.home=home to colors
        passage=Passage(from,colors,true,change)
    }
    /** The way back into the key it came from. Without one the place just changes. */
    fun close(change:()->Unit) {
        if(passage!=null)return
        val (to,colors)=home ?: return change()
        passage=Passage(to,colors,false,change)
    }
}
val LocalTide=staticCompositionLocalOf { Tide() }

/** Draws the passage above everything. It takes every touch, so nothing is hit twice on the way. */
@Composable internal fun TideLayer(tide:Tide) {
    val p=tide.passage ?: return
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val clock=LocalNebula.current
    val grow=remember(p) { Animatable(if(p.opening)0f else 1f) }
    val veil=remember(p) { Animatable(if(p.opening)1f else 0f) }
    LaunchedEffect(p) {
        var changed=false
        try {
            if(calm)return@LaunchedEffect
            if(p.opening) {
                fx.cue(Cue.OPEN)
                // Its edge lies outside the screen, so everything is covered a little before it has arrived.
                launch { grow.animateTo(1f,spring(1f,250f,visibilityThreshold=.004f)) }
                snapshotFlow { grow.value }.first { it>.955f }
                changed=true;p.change()
                // The new page is built behind the liquid, so its first frames never show.
                repeat(3) { withFrameNanos {} }
                veil.animateTo(0f,tween(300))
            } else {
                veil.animateTo(1f,tween(150))
                changed=true;p.change()
                repeat(3) { withFrameNanos {} }
                fx.cue(Cue.CLOSE,haptic=false)
                var home=false
                grow.animateTo(0f,spring(.74f,230f,visibilityThreshold=.003f)) { if(!home && value<=.03f) { home=true;fx.notch(.3f) } }
            }
        } finally {
            if(!changed)p.change()
            if(tide.passage===p)tide.passage=null
        }
    }
    var layer by remember { mutableStateOf<Offset?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { layer=it.positionInWindow() }
        .pointerInput(p) { awaitEachGesture { awaitPointerEvent().changes.forEach { it.consume() } } }) {
        val at=layer ?: return@BoxWithConstraints
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        val path=remember { Path() }
        val points=remember { FloatArray(2*144) }
        val gas=remember { Gas() }
        Box(Modifier.fillMaxSize().graphicsLayer {
            // Back at the key, the liquid hands over to the key itself.
            alpha=veil.value*(if(p.opening)1f else smoothstep(-.02f,.10f,grow.value))
        }.drawBehind {
            val k=grow.value
            val edge=48.dp.toPx()
            val r=bubbleBounds(p.from.translate(-at),Rect(-edge,-edge,w+edge,h+edge),k)
            if(r.width<1f || r.height<1f)return@drawBehind
            val transit=sin(PI.toFloat()*k.coerceIn(0f,1f))
            val t=clock.value
            inset(r.left,r.top,size.width-r.right,size.height-r.bottom) {
                outline(path,points,size,(28f+40f*transit).dp.toPx(),(2f+9f*transit).dp.toPx(),t+2f*k,31)
                fluidBody(path,p.colors,t,.9f,.12f+.45f*k.coerceIn(0f,1f),31,null,core=true,gas=gas)
            }
        })
    }
}
