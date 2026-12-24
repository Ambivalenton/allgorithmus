package de.ambivalenton.allgorithmus

import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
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

/**
 * The outlines of the digits as rows of points, at a size of 1 and with the middle of the digits on the line 0.
 * [fat] makes every stroke wider by this share of the size.
 */
internal class Digits(face:Typeface,private val fat:Float=0f) {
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
        // An open zero: the slash of this face would fill up in a fat line and break the pattern.
        val s=if(c=='0')"O" else c.toString()
        val path=android.graphics.Path()
        paint.getTextPath(s,0,1,0f,0f,path)
        if(fat>0f) {
            // Fat lines need wider digits, or their holes would close.
            path.transform(android.graphics.Matrix().apply { setScale(1f+fat*3f,1f) })
            val wide=android.graphics.Path()
            android.graphics.Paint().apply { style=android.graphics.Paint.Style.FILL_AND_STROKE;strokeWidth=fat*100f;strokeJoin=android.graphics.Paint.Join.ROUND }.getFillPath(path,wide)
            // One clean outline instead of overlapping ones.
            if(path.op(wide,wide,android.graphics.Path.Op.UNION).not())path.set(wide)
        }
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
        Shape(rings,paint.measureText(s)/100f*(if(c==' ' || c=='\u00a0').45f else if(c=='.' || c==',').62f else .95f)*(1f+fat*3f)+fat*.7f)
    }
    fun width(text:String):Float { var w=0f;for(c in text)w+=of(c).advance;return w }
    /** Fills [into] with [text] at [size], its middle at ([u], [v]). All lengths are shares of the ball's radius [r] around [o]. */
    fun wrap(into:Path,text:String,o:Offset,r:Float,u:Float,v:Float,size:Float,bend:Float,t:Float=0f) {
        var x=u-width(text)*size/2
        for(c in text) {
            val s=of(c)
            // Points and spaces are narrower than their cell, their ink stays in the middle of it.
            val lead=(s.advance-paint.measureText(c.toString())/100f)/2*size
            for(ring in s.rings) {
                for(i in ring.indices step 2) {
                    val p=afloat(o,r,x+lead+ring[i]*size,v+(ring[i+1]+half)*size,v,bend,t)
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

/** Like [onBall], but the line swims: a slow swell runs along it. At [t] 0 it lies still. */
private fun afloat(o:Offset,r:Float,u:Float,v:Float,row:Float,bend:Float,t:Float):Offset {
    val k=min(1f,abs(t))
    return onBall(o,r,u+k*.007f*sin(v*11f+t*1.5f),v+k*.013f*sin(u*6.5f-t*1.9f),row,bend)
}

/** The two hands of the scoreboard: bold for the points, very fat for the goal, so its pattern has room. */
internal class Hands(face:Typeface) { val points=Digits(face);val goal=Digits(face,.05f) }
@Composable internal fun rememberHands():Hands {
    val face by LocalFontFamilyResolver.current.resolve(Mono,FontWeight.ExtraBold)
    return remember(face) { Hands(face as Typeface) }
}

/** Reused from frame to frame. */
internal class Scoreboard { val line=Path();val fields=Path() }

/** From far away to there: red, orange, gold, lime, green. */
private val nearing=listOf(0f to Color(0xffff6b6b),.30f to Color(0xffff9a45),.60f to Color(0xffffd53d),.85f to Color(0xffb9f04f),1f to Color(0xff3df5a0))
/** The colour of the reached points at [share] of the goal. The last green only comes with the goal itself. */
internal fun nearness(share:Float):Color {
    val x=share.coerceIn(0f,1f)
    val i=nearing.indexOfLast { it.first<=x }.coerceIn(0,nearing.size-2)
    val (a,from)=nearing[i];val (b,to)=nearing[i+1]
    return lerp(from,to,(x-a)/(b-a))
}

/** A dark edge that keeps digits readable on any ground. */
private fun DrawScope.edged(path:Path,size:Float) {
    for((w,a) in listOf(.36f to .08f,.26f to .12f,.17f to .20f,.08f to .50f))drawPath(path,Deep.copy(a),style=Stroke(size*w,cap=StrokeCap.Round,join=StrokeJoin.Round))
}

/**
 * The reached points in the upper half of the ball, in the colour of how near they are ([share]), and the goal in the
 * lower half, chequered like a finish line. Both swim a little with [t]. [hop] lifts the points for a moment when more
 * arrive. With [works] the middle belongs to an Allgorithmus and both lines move out.
 */
internal fun DrawScope.scoreOnBall(hands:Hands,board:Scoreboard,o:Offset,r:Float,points:String,goal:String,share:Float,works:Boolean,hop:Float,t:Float=0f) {
    val bend=if(works).34f else .13f
    val row=if(works)-.665f else -.34f
    val most=if(works).30f else .47f
    // The nearer to the pole, the less room a line has.
    val size=min(most,(if(works)1.12f else 1.58f)/hands.points.width(points).coerceAtLeast(.1f))*(1f+.12f*hop)
    board.line.rewind()
    hands.points.wrap(board.line,points,o,r,0f,row,size,bend,t)
    edged(board.line,size*r)
    // Light lies on the upper edge, and the colour flows slowly through the line.
    val tone=nearness(share)
    val top=o.y+(row-size*.55f)*r;val foot=o.y+(row+size*.55f)*r
    drawPath(board.line,Brush.verticalGradient(listOf(lerp(tone,Color.White,.45f),tone,lerp(tone,nearness(share-.22f),.6f)),top,foot))
    val glint=o.x+r*.9f*sin(t*.55f)
    drawPath(board.line,Brush.radialGradient(listOf(Color.White.copy(.38f),Color.Transparent),Offset(glint,(top+foot)/2),r*.42f))
    finishLine(hands.goal,board,o,r,goal,if(works).665f else .40f,min(if(works).25f else .36f,(if(works)1.14f else 1.50f)/hands.goal.width(goal).coerceAtLeast(.1f)),bend,t)
}

/** The goal: white digits with black fields, which bend and swim with them like the cloth of a finish flag. */
private fun DrawScope.finishLine(digits:Digits,board:Scoreboard,o:Offset,r:Float,text:String,row:Float,size:Float,bend:Float,t:Float) {
    board.line.rewind()
    digits.wrap(board.line,text,o,r,0f,row,size,bend,t)
    edged(board.line,size*r)
    val cell=size*CELL
    val half=digits.width(text)*size/2+cell
    val columns=ceil(half/cell).toInt()
    board.fields.rewind()
    for(j in -ROWS until ROWS)for(i in -columns until columns) {
        if((i+j).mod(2)==0)continue
        val x=i*cell;val y=row+j*cell
        fun corner(u:Float,v:Float,first:Boolean=false) { val p=afloat(o,r,u,v,row,bend,t);if(first)board.fields.moveTo(p.x,p.y) else board.fields.lineTo(p.x,p.y) }
        corner(x,y,true);corner(x+cell/2,y);corner(x+cell,y);corner(x+cell,y+cell);corner(x+cell/2,y+cell);corner(x,y+cell)
        board.fields.close()
    }
    val box=board.line.getBounds().inflate(2f)
    drawIntoCanvas { canvas->
        canvas.saveLayer(box,Paint())
        drawPath(board.line,Color.White)
        drawPath(board.fields,Color(0xff0b0d14),blendMode=BlendMode.SrcAtop)
        // A white rim inside the digits holds their shape together and leaves their holes open.
        drawPath(board.line,Color.White,style=Stroke(size*r*.085f,join=StrokeJoin.Round),blendMode=BlendMode.SrcAtop)
        canvas.restore()
    }
}
/** The side of a field as a share of the size of the digits, and how many rows lie above and below the middle. */
private const val CELL=.125f
private const val ROWS=6
