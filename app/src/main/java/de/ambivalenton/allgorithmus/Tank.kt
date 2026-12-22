package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.*

/**
 * A round glass filled with living liquid up to [level]. It fills up when it appears, sloshes when its level changes
 * or a finger touches it, and small bubbles rise in it. [line] marks a level to reach, such as the points to pass.
 * [filled] starts at the level at once, for a picture of a glass that is already standing there.
 */
@Composable internal fun Tank(level:Float,tone:Color,modifier:Modifier=Modifier,line:Float=-1f,seed:Int=0,delay:Int=0,filled:Boolean=false,
                               click:(()->Unit)?=null,content:@Composable BoxScope.()->Unit={}) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val scope=rememberCoroutineScope()
    val fill=remember { Animatable(if(calm || filled)level else 0f) }
    val kick=remember { Animatable(0f) }
    LaunchedEffect(level,calm) {
        if(calm){ fill.snapTo(level);return@LaunchedEffect }
        if(!filled)kotlinx.coroutines.delay(delay.toLong())
        fill.animateTo(level,spring(.55f,38f,visibilityThreshold=.001f))
    }
    val source=remember { MutableInteractionSource() }
    val press=if(click==null)Modifier else Modifier.springy(source).clickable(source,null) {
        if(!calm)scope.launch { kick.snapTo(1f);kick.animateTo(0f,spring(.2f,60f)) }
        click()
    }
    val glass=remember { Path() }
    val wave=remember { Path() }
    Box(modifier.then(press),contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r=size.minDimension/2-1.dp.toPx()
            val rush=(abs(fill.velocity)*.9f+abs(kick.value)).coerceAtMost(1f)
            tank(glass,wave,center,r,fill.value,tone,clock.value+seed*3.7f,rush,kick.value,line,calm)
        }
        content()
    }
}

/** Draws the glass and its liquid. [t] is in seconds, [rush] stirs the surface and [tilt] leans it. */
internal fun DrawScope.tank(glass:Path,wave:Path,c:Offset,r:Float,level:Float,tone:Color,t:Float,rush:Float,tilt:Float,line:Float,still:Boolean) {
    glass.rewind()
    glass.addOval(Rect(c,r))
    val top=c.y+r-2*r*level.coerceIn(0f,1f)
    val bright=lerp(tone,Color.White,.35f)
    val dark=lerp(tone,Deep,.55f)
    clipPath(glass) {
        drawRect(Brush.radialGradient(listOf(lerp(Deep,tone,.16f),Deep),c-Offset(r*.3f,r*.4f),r*1.5f),c-Offset(r,r),Size(2*r,2*r))
        if(level>.004f)for(layer in 0..1) {
            // The far surface runs the other way, a little higher and paler.
            val amp=r*(.035f+.11f*rush)*(if(layer==0)1.15f else 1f)
            val way=if(layer==0)-1.13f else 1f
            wave.rewind()
            val steps=28
            for(i in 0..steps) {
                val x=c.x-r+2*r*i/steps
                val u=(x-c.x)/r
                val y=top+tilt*u*r*.22f+amp*(sin(u*3.1f+t*1.7f*way)+.45f*sin(u*5.7f-t*2.3f*way+1.3f))-(if(layer==0)amp*.8f else 0f)
                if(i==0)wave.moveTo(x,y) else wave.lineTo(x,y)
            }
            wave.lineTo(c.x+r,c.y+r);wave.lineTo(c.x-r,c.y+r);wave.close()
            if(layer==0)drawPath(wave,tone.copy(.34f))
            else drawPath(wave,Brush.verticalGradient(listOf(bright,tone,dark),top-amp,c.y+r))
        }
        if(!still && level>.08f)for(i in 0 until 5) {
            // Bubbles are born at the bottom and burst at the surface: size zero at both ends, so none ever pops up.
            val life=(t*(.13f+.05f*(i%3))+i*.37f).let { it-floor(it) }
            val x=c.x+r*(.62f*sin(i*2.4f+1f)+.05f*sin(t*1.9f+i))
            val y=c.y+r-(c.y+r-top)*life
            drawCircle(Color.White.copy(.34f),r*(.035f+.018f*(i%3))*sin(PI.toFloat()*life),Offset(x,y))
        }
        if(line in 0f..1f) {
            val y=c.y+r-2*r*line
            val half=sqrt((r*r-(y-c.y)*(y-c.y)).coerceAtLeast(0f))
            drawLine(Color.White.copy(.55f),Offset(c.x-half,y),Offset(c.x+half,y),1.2.dp.toPx(),
                pathEffect=PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),4.dp.toPx())))
        }
        drawOval(Brush.radialGradient(listOf(Color.White.copy(.30f),Color.Transparent),c-Offset(r*.38f,r*.5f),r*.5f),c-Offset(r*.88f,r),Size(r,r))
    }
    drawCircle(Brush.linearGradient(listOf(bright.copy(.85f),tone.copy(.35f)),c-Offset(r,r),c+Offset(r,r)),r,c,style=Stroke(1.4.dp.toPx()))
}
