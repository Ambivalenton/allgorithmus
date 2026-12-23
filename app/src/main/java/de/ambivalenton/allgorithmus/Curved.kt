package de.ambivalenton.allgorithmus

import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontWeight
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Numbers painted on a ball. The outlines of the digits are bent point by point the way a sphere bends them: rows
 * above the middle arch upwards, rows below it hang down, and everything gets narrower towards the edge.
 */

private val units=listOf(1e6 to "Mio.",1e9 to "Mrd.",1e12 to "Bio.",1e15 to "Brd.",1e18 to "Trill.")
private const val RAISED="⁰¹²³⁴⁵⁶⁷⁸⁹"
/**
 * Points as they stand on a world: in full below a million, then "1,25 Mio." up to the Trillionen, then "3,4 × 10²¹".
 * Never rounded up, so a goal that is almost reached does not look reached.
 */
internal fun worldly(x:Double):String {
    if(x<1e6)return number(x)
    fun cut(v:Double):String {
        val places=if(v<10)2 else if(v<100)1 else 0
        val unit=10.0.pow(places)
        return NumberFormat.getNumberInstance(Locale.GERMANY).apply { maximumFractionDigits=places }.format(floor(v*unit+1e-6)/unit)
    }
    if(x<1e21)return units.last { x>=it.first }.let { (size,name)->cut(x/size)+"\u00a0"+name }
    var e=floor(log10(x)).toInt()
    if(x/10.0.pow(e)<1)e-- else if(x/10.0.pow(e)>=10)e++
    return cut(x/10.0.pow(e))+" × 10"+e.toString().map { RAISED[it-'0'] }.joinToString("")
}

/** The outlines of the digits as rows of points, at a size of 1 and with the middle of the digits on the line 0. */
internal class Digits(face:Typeface) {
    private class Shape(val rings:List<FloatArray>,val advance:Float)
    private val paint=android.graphics.Paint().apply { typeface=face;textSize=100f;isAntiAlias=true }
    private val shapes=HashMap<Char,Shape>()
    private val half:Float
    init {
        val box=android.graphics.Rect()
        paint.getTextBounds("0",0,1,box)
        half=-(box.top+box.bottom)/2f/100f
    }
    private fun of(c:Char)=shapes.getOrPut(c) {
        val s=c.toString()
        val path=android.graphics.Path()
        paint.getTextPath(s,0,1,0f,0f,path)
        val rings=ArrayList<FloatArray>()
        val measure=android.graphics.PathMeasure(path,true)
        val at=FloatArray(2)
        do {
            val length=measure.length
            if(length<=0f)continue
            val n=ceil(length/3.2f).toInt().coerceIn(12,120)
            rings+=FloatArray(n*2).also { a->for(i in 0 until n) { measure.getPosTan(length*i/n,at,null);a[2*i]=at[0]/100f;a[2*i+1]=at[1]/100f } }
        } while(measure.nextContour())
        // Figures of the monospaced face stand a little closer here; spaces and points take half a step.
        Shape(rings,paint.measureText(s)/100f*(if(c==' ' || c=='\u00a0').45f else if(c=='.' || c==',').62f else .95f))
    }
    fun width(text:String):Float { var w=0f;for(c in text)w+=of(c).advance;return w }
    /** Fills [into] with [text] at [size], its middle at ([u], [v]). All lengths are shares of the ball's radius [r] around [o]. */
    fun wrap(into:Path,text:String,o:Offset,r:Float,u:Float,v:Float,size:Float,bend:Float) {
        var x=u-width(text)*size/2
        for(c in text) {
            val s=of(c)
            // Points and spaces are narrower than their cell, their ink stays in the middle of it.
            val lead=(s.advance-paint.measureText(c.toString())/100f)/2*size
            for(ring in s.rings) {
                for(i in ring.indices step 2) {
                    val p=onBall(o,r,x+lead+ring[i]*size,v+(ring[i+1]+half)*size,v,bend)
                    if(i==0)into.moveTo(p.x,p.y) else into.lineTo(p.x,p.y)
                }
                into.close()
            }
            x+=s.advance*size
        }
    }
}
/** A flat point ([u], [v]) on the ball. [row] is the height of its line, whose arch is [bend]. */
internal fun onBall(o:Offset,r:Float,u:Float,v:Float,row:Float,bend:Float):Offset {
    val y=v-bend*(if(row<0f)-1f else 1f)*u*u
    val d=hypot(u,y)*1.22f
    val k=if(d<.001f)1f else sin(min(d,1.5f))/d
    return Offset(o.x+u*k*1.10f*r,o.y+y*k*1.10f*r)
}

@Composable internal fun rememberDigits():Digits {
    val face by LocalFontFamilyResolver.current.resolve(Mono,FontWeight.ExtraBold)
    return remember(face) { Digits(face as Typeface) }
}

/** Reused from frame to frame. */
internal class Scoreboard { val line=Path();val flag=Path() }

/** Digits with a dark edge that keeps them readable on any ground, and a little light from above. */
private fun DrawScope.printed(path:Path,size:Float,color:Color) {
    for((w,a) in listOf(.36f to .08f,.26f to .12f,.17f to .20f,.08f to .50f))drawPath(path,Deep.copy(a),style=Stroke(size*w,cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(path,color)
}

/**
 * The reached points in the upper half of the ball, the goal with its flag in the lower half. [hop] lifts the points
 * for a moment when more arrive. With [works] the middle belongs to an Allgorithmus and both lines move out.
 */
internal fun DrawScope.scoreOnBall(digits:Digits,board:Scoreboard,o:Offset,r:Float,points:String,goal:String,milk:Color,honey:Color,works:Boolean,hop:Float) {
    val bend=if(works).34f else .13f
    val row=if(works)-.665f else -.34f
    val most=if(works).30f else .47f
    // The nearer to the pole, the less room a line has.
    val size=min(most,(if(works)1.12f else 1.58f)/digits.width(points).coerceAtLeast(.1f))*(1f+.12f*hop)
    board.line.rewind()
    digits.wrap(board.line,points,o,r,0f,row,size,bend)
    printed(board.line,size*r,milk)
    val low=if(works).675f else .40f
    val flag=.92f;val gap=.30f
    val wide=digits.width(goal)+flag+gap
    val small=min(if(works).20f else .27f,(if(works)1.05f else 1.35f)/wide)
    board.line.rewind()
    digits.wrap(board.line,goal,o,r,(flag+gap)/2*small,low,small,bend)
    printed(board.line,small*r,honey)
    // The flag bends with the line it stands in.
    val left=-wide/2*small
    fun bent(source:Path) {
        val path=board.flag
        path.rewind()
        val measure=PathMeasure()
        for(sub in contours(source)) {
            measure.setPath(sub,false)
            val n=ceil(measure.length/1.2f).toInt().coerceIn(4,60)
            for(i in 0..n) {
                val p=measure.getPosition(measure.length*i/n)
                val q=onBall(o,r,left+(p.x-3f)/20f*flag*small,low+(p.y-12f)/20f*small*1.02f,low,bend)
                if(i==0)path.moveTo(q.x,q.y) else path.lineTo(q.x,q.y)
            }
        }
    }
    val line=small*r*.085f
    bent(flagOutline)
    drawPath(board.flag,Deep.copy(.4f),style=Stroke(line*3.4f,cap=StrokeCap.Round,join=StrokeJoin.Round))
    drawPath(board.flag,honey,style=Stroke(line,cap=StrokeCap.Round,join=StrokeJoin.Round))
    bent(flagFields)
    drawPath(board.flag,honey)
}
private val pieces=HashMap<Path,List<Path>>()
/** The separate strokes of a path. */
private fun contours(path:Path):List<Path> =pieces.getOrPut(path) {
    val out=ArrayList<Path>()
    val m=android.graphics.PathMeasure((path as androidx.compose.ui.graphics.AndroidPath).internalPath,false)
    do { val p=android.graphics.Path();if(m.length>0f && m.getSegment(0f,m.length,p,true))out+=p.asComposePath() } while(m.nextContour())
    out
}
