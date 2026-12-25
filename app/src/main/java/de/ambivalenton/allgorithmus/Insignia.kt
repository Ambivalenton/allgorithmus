package de.ambivalenton.allgorithmus

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Keep the same hue as the suit and rocket, including in the light theme. */
internal val Pilot.labelTint: Color
    @Composable get() {
        val tint=pilotTint[ordinal]
        return if(Night.luminance()>.5f)lerp(tint,artInk,.62f) else tint
    }

/** Upper-left key light, local colour in the middle, a cool return along the lower edge. */
internal fun enamel(tint:Color,from:Offset,to:Offset)=Brush.linearGradient(
    0f to lerp(tint,Color.White,.45f),.42f to tint,1f to lerp(tint,artInk,.35f),
    start=from,end=to
)

/** Small rounded details use solid layers, even on a string of moving lights. */
internal fun DrawScope.bead(at:Offset,r:Float,tone:Color,shine:Float=.8f) {
    drawCircle(lerp(tone,artInk,.45f),r,at)
    drawCircle(tone,r*.86f,at-Offset(.045f,.095f)*r)
    drawCircle(Color.White.copy(shine),r*.23f,at-Offset(.32f,.42f)*r)
}

private val quill="M-8 9Q-8 -8 10 -10Q10 -3 7 0L3 1L6 2Q3 7 -5 7L-7 10Z".shape()
private val bolt="M0 -10L9 -5V5L0 10L-9 5V-5Z".shape()
private val pixels="M-9 -9H-1V-1H-9ZM1 -9H9V-1H1ZM-9 1H-1V9H-9ZM1 1H9V9H1Z".shape()

/** One stamp for each suit and its ship. Geometry and line weights use a centred 24-unit grid. */
internal fun DrawScope.insignia(p:Pilot,at:Offset,r:Float) {
    val tint=pilotTint[p.ordinal]
    drawCircle(artInk.copy(.35f),r*1.08f,at+Offset(0f,r*.08f))
    drawCircle(tint,r,at)
    drawCircle(artInk,r*.87f,at)
    withTransform({ translate(at.x,at.y);scale(r/14f,r/14f,Offset.Zero) }) {
        when(p) {
            Pilot.LUNA->withTransform({ translate(-12f,-12f) }) { paw(tint) }
            Pilot.BIT->for(i in -1..1) {
                val h=if(i==0)8f else 4f
                drawLine(tint,Offset(i*6f,-h),Offset(i*6f,h),3.7f,StrokeCap.Round)
            }
            Pilot.VEGA->star(Offset.Zero,11f,tint)
            Pilot.NOVA->{
                drawPath(quill,tint)
                drawLine(artInk,Offset(-6f,6f),Offset(3f,-3f),1.85f,StrokeCap.Round)
            }
            Pilot.KERNEL->{
                drawPath(bolt,tint)
                drawCircle(artInk,4f,Offset.Zero)
            }
            Pilot.PIXEL->drawPath(pixels,tint)
            Pilot.OTTA->{
                drawCircle(artHoney,8.8f,Offset.Zero,style=Stroke(2.2f))
                star(Offset.Zero,6.6f,artHoney)
            }
        }
    }
}
