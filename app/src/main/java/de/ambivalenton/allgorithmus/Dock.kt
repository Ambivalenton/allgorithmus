package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.first
import kotlin.math.*

/* The dock at the bottom: a pill with a drop of nebula inside. How they move together is written in Flow.kt. */

/** Name, sign and share of the width of each destination. */
private val docks=listOf(Triple("Reise",23,1.03f),Triple("Quiz",1,.93f),Triple("Ergebnisse",2,1.42f))
/** Where the docks begin, as shares of the width, and the end of the last one. */
private val dockEdges=docks.runningFold(0f) { sum,d->sum+d.third }.let { list->list.map { it/list.last() } }
private fun dockEdge(at:Float):Float {
    val x=at.coerceIn(0f,docks.size.toFloat())
    val i=x.toInt().coerceAtMost(docks.size-1)
    return dockEdges[i]+(dockEdges[i+1]-dockEdges[i])*(x-i)
}

private val dockGroove=Groove(5.dp,30.dp,24.dp,10.dp)

/**
 * Three destinations and the drop that flows between them. [aim] is where the drop belongs, between the pages while a
 * finger moves them ([held]). Only the drawing reads the motion, so a moving drop neither composes nor measures anything.
 */
@Composable fun NavigationPill(aim:()->Float,held:()->Boolean,page:Int,modifier:Modifier=Modifier,select:(Int)->Unit) {
    val fx=LocalSound.current
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val body=rememberFlow(aim,held)
    val light=Night.luminance()>.5f
    val fill=GlassFill
    val pen=remember { FlowPen() }
    Box(modifier.padding(start=14.dp,end=14.dp,bottom=12.dp).widthIn(max=346.dp).fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            flow(body,pen,docks.size,::dockEdge,dockGroove,fill,Sky,clock.value+7*.37f,7)
            feastDock(Feasts.now,.5.dp.toPx(),light)
            if(Eggs.signs.thorough)snail(.5.dp.toPx(),clock.value)
        }
        Row(Modifier.padding(5.dp)) {
            docks.forEachIndexed { index,(name,sign,share)->
                val active=page==index
                val source=remember { MutableInteractionSource() }
                // Letters and sign take the light of the drop while it lies beneath them.
                val lit={ 1f-smoothstep(.15f,.75f,abs(body.place-index)) }
                val rest=Haze
                Row(Modifier.weight(share).heightIn(min=48.dp).springy(source)
                    .clickable(source,null) { fx.cue(Cue.TAP);select(index) }
                    .clearAndSetSemantics { selected=active;text=AnnotatedString(name);role=Role.Tab }.padding(horizontal=6.dp),
                    horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                    val tip by animateFloatAsState(if(active)1f else 0f,if(calm)snap() else spring(.4f,420f),label="Kippmoment")
                    Canvas(Modifier.size(20.dp).graphicsLayer { rotationZ=-16*(1-tip);scaleX=1+.12f*tip;scaleY=scaleX }) { sign(sign,lerp(rest,NebulaInk,lit())) }
                    BasicText(name,Modifier.weight(1f,false),TextStyle(fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,
                        shadow=if(active)NebulaShadow else null),maxLines=1,softWrap=false,color={ lerp(rest,NebulaInk,lit()) },
                        autoSize=TextAutoSize.StepBased(9.sp,15.sp,.25.sp))
                }
            }
        }
    }
}
