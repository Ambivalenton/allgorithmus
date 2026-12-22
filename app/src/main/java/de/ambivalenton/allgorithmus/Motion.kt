package de.ambivalenton.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/*
 * One hand for all movement between places. Things that belong together move with the same springs: what arrives
 * swings in softly, what leaves gives way quickly and never swings, so two texts are not readable at the same time.
 */

private fun <T> arrive(visibility:T?=null)=spring(.74f,330f,visibility)
private val shiftIn=arrive(IntOffset(1,1))
private val shiftOut=spring(1f,520f,IntOffset(1,1))
private val sizing=SizeTransform(clip=false) { _,_-> spring(.82f,420f,IntSize(1,1)) }
private val still=fadeIn(tween(90)) togetherWith fadeOut(tween(70))

/** Neighbours side by side, such as tabs: [dir] is 1 towards the right and -1 towards the left. */
internal fun sideways(dir:Int,calm:Boolean):ContentTransform=if(calm)still else
    ContentTransform(slideInHorizontally(shiftIn) { it/5*dir }+scaleIn(arrive(),initialScale=.96f)+fadeIn(tween(200,delayMillis=50)),
        slideOutHorizontally(shiftOut) { -it/7*dir }+fadeOut(tween(110)),sizeTransform=sizing)

/** One level [deeper] into the app or back out: the new place comes towards you, or the old one falls back behind it. */
internal fun inwards(deeper:Boolean,calm:Boolean):ContentTransform=if(calm)still else if(deeper)
    (scaleIn(arrive(),initialScale=.9f)+slideInVertically(shiftIn) { it/14 }+fadeIn(tween(210,delayMillis=40))) togetherWith
        (scaleOut(spring(1f,420f),targetScale=1.05f)+fadeOut(tween(130)))
    else (scaleIn(arrive(),initialScale=1.05f)+fadeIn(tween(210,delayMillis=40))) togetherWith
        (scaleOut(spring(1f,420f),targetScale=.91f)+slideOutVertically(shiftOut) { it/14 }+fadeOut(tween(130)))

/** A flight into the point [at] of a map, or back out of it. */
internal fun flight(into:Boolean,at:TransformOrigin,calm:Boolean):ContentTransform=if(calm)still else
    (scaleIn(spring(.8f,260f),if(into).45f else 1.9f,at)+fadeIn(tween(240,delayMillis=if(into)90 else 30))) togetherWith
        (scaleOut(spring(1f,300f),if(into)2.6f else .45f,at)+fadeOut(tween(if(into)220 else 150)))

/** Blocks of a page swing up one after the other when the page first appears. */
internal fun Modifier.rise(order:Int):Modifier=composed {
    val calm=LocalCalm.current
    val k=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(calm) {
        if(calm){ k.snapTo(1f);return@LaunchedEffect }
        kotlinx.coroutines.delay(45L*order)
        k.animateTo(1f,spring(.72f,240f,visibilityThreshold=.001f))
    }
    graphicsLayer {
        val v=k.value
        alpha=smoothstep(0f,.7f,v)
        translationY=(1f-v)*26.dp.toPx()
        scaleX=.965f+.035f*v;scaleY=scaleX
    }
}

/**
 * A nebula clock for long lists. It rests while the list is moving and then goes on from the same moment: the drops
 * keep their shape under the finger, every frame belongs to the scrolling, and no cloud ever jumps.
 */
@Composable internal fun rememberRestingClock(list:LazyListState):State<Float> {
    val source=LocalNebula.current
    val calm=LocalCalm.current
    val own=remember { mutableFloatStateOf(source.value) }
    LaunchedEffect(calm,list) {
        if(calm)return@LaunchedEffect
        var last=0L
        while(true)withInfiniteAnimationFrameNanos { now->
            if(last!=0L && !list.isScrollInProgress)own.floatValue+=((now-last)/1e9f).coerceAtMost(.05f)
            last=now
        }
    }
    return own
}
