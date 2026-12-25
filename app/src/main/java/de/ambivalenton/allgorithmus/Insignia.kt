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

private val quill="M-6 7Q-8 -6 7.5 -7.5Q8 -3 6 0L2 1L5 2Q2 6 -4 5L-6 8Z".shape()
private val bolt="M0 -10L9 -5V5L0 10L-9 5V-5Z".shape()
private val pixels="M-7.5 -7.5H-1V-1H-7.5ZM1 -7.5H7.5V-1H1ZM-7.5 1H-1V7.5H-7.5ZM1 1H7.5V7.5H1Z".shape()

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
                drawLine(artInk,Offset(-5.3f,4.6f),Offset(2.8f,-3.5f),1.65f,StrokeCap.Round)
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
