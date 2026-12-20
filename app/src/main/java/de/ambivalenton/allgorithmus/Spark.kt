package de.ambivalenton.allgorithmus

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * Funken, the currency of a flight, are a small golden spark: a four-pointed star of polished gold with a soft halo.
 * Light runs across its face, its points flare in turn, a tiny second spark winks beside it, and now and then the
 * whole spark flashes. Every spark on screen keeps its own rhythm, so a row of prices never blinks in step.
 * With reduced motion it stays still but keeps its gold and halo. A greyed tint (an offer you cannot afford) draws a
 * quiet, unlit spark in that tint.
 */

private val GoldLight=Color(0xfffff6c8)
private val Gold=Color(0xffffcf3f)
private val GoldDeep=Color(0xffe08a00)
private val GoldEdge=Color(0xffa85f00)

/** A four-pointed star with gently curved sides, its long points up and down. */
private fun sparkPath(o:Offset,r:Float,waist:Float,squeeze:Float=.92f)=Path().apply {
    val w=r*waist
    moveTo(o.x,o.y-r)
    quadraticTo(o.x+w*.35f,o.y-w*.35f,o.x+r*squeeze,o.y)
    quadraticTo(o.x+w*.35f,o.y+w*.35f,o.x,o.y+r)
    quadraticTo(o.x-w*.35f,o.y+w*.35f,o.x-r*squeeze,o.y)
    quadraticTo(o.x-w*.35f,o.y-w*.35f,o.x,o.y-r)
    close()
}

private fun saturation(c:Color):Float {
    val hsv=FloatArray(3)
    android.graphics.Color.colorToHSV(c.copy(alpha=1f).toArgb(),hsv)
    return hsv[1]
}

/** Draws one golden spark filling the size. [t] is 0..1 of its loop, [lit] whether it glows. */
private fun DrawScope.spark(t:Float,lit:Boolean,tint:Color,seed:Int) {
    val s=size.minDimension
    val o=Offset(size.width/2,size.height/2)
    val r=s*.47f
    if(!lit) {
        val p=sparkPath(o,r*.92f,.55f)
        drawPath(p,tint.copy(.25f))
        drawPath(p,tint,style=Stroke(s*.07f))
        return
    }
    val a=2*PI.toFloat()*t
    // A flash every loop, short and bright, at a moment of its own.
    val flash=((sin(a+seed*1.7f)+1f)/2f).pow(14)
    val breathe=.5f+.5f*sin(a*2+seed)
    // Halo: warm light around the spark, brighter in a flash.
    val halo=r*(1.25f+.12f*breathe+.25f*flash)
    drawCircle(Brush.radialGradient(listOf(Gold.copy(.42f+.25f*flash),GoldDeep.copy(.16f),Color.Transparent),o,halo),halo,o)
    // Long rays that flare in turn, like light catching a cut edge.
    rotate(8f*sin(a+seed)) {
        for(k in 0 until 4) {
            val ang=k*PI.toFloat()/2
            val flare=((sin(a*2+k*1.6f+seed)+1f)/2f).pow(3)
            val len=r*(1.05f+.45f*flare+.4f*flash)
            val dir=Offset(cos(ang-PI.toFloat()/2),sin(ang-PI.toFloat()/2))
            drawLine(Brush.linearGradient(listOf(GoldLight.copy(.85f),Color.Transparent),o,o+dir*len),o,o+dir*len,
                s*(.05f+.03f*flare),blendMode=BlendMode.Screen)
        }
        // The body: polished gold, light at the top left, deep amber at the bottom right.
        val body=sparkPath(o,r*(.9f+.04f*breathe+.06f*flash),.5f)
        drawPath(body,Brush.linearGradient(listOf(GoldLight,Gold,GoldDeep),Offset(o.x-r,o.y-r),Offset(o.x+r*.8f,o.y+r)))
        clipPath(body) {
            // A band of light glides across the face once per loop.
            val sweep=-1.4f+2.8f*((t*1.3f+seed*.13f)%1f)
            withTransform({ rotate(-35f,o) }) {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(.85f),Color.Transparent),
                    o.x+r*sweep-r*.3f,o.x+r*sweep+r*.3f),Offset(o.x-2*r,o.y-2*r),androidx.compose.ui.geometry.Size(4*r,4*r))
            }
            // Facets: the upper left half catches more light.
            drawPath(Path().apply { moveTo(o.x,o.y-r);lineTo(o.x,o.y);lineTo(o.x-r,o.y);close() },Color.White.copy(.22f))
            drawPath(Path().apply { moveTo(o.x,o.y+r);lineTo(o.x,o.y);lineTo(o.x+r,o.y);close() },GoldEdge.copy(.28f))
        }
        drawPath(body,lerp(GoldEdge,GoldDeep,.4f),style=Stroke(s*.035f))
        // A white-hot heart.
        val heart=s*(.07f+.04f*breathe+.06f*flash)
        drawCircle(Brush.radialGradient(listOf(Color.White,GoldLight.copy(.7f),Color.Transparent),o,heart*2.4f),heart*2.4f,o)
    }
    // A tiny second spark winks at the upper right.
    val wink=max(0f,sin(a*3+seed*2.3f)).pow(2)
    if(wink>.02f) {
        val p=Offset(o.x+r*.78f,o.y-r*.72f)
        val wr=s*.16f*wink
        drawCircle(Brush.radialGradient(listOf(GoldLight.copy(.7f*wink),Color.Transparent),p,wr*1.8f),wr*1.8f,p)
        drawPath(sparkPath(p,wr,.4f,1f),Color.White.copy(.95f*wink))
    }
}

/** The golden Funken spark. [tint] decides whether it glows: a grey tint draws a quiet, unlit spark. */
@Composable fun Spark(modifier:Modifier=Modifier,tint:Color=Gold) {
    val lit=remember(tint) { saturation(tint)>.3f }
    val seed=remember { (Math.random()*97).toInt() }
    val t by drift(3400+seed*7)
    Canvas(modifier) { spark(t,lit,tint,seed) }
}
