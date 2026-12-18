package de.ambivalenton.allgorithmus

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Faces that every Android phone ships; a phone without one falls back to its standard face. */
private fun shipped(name:String)=FontFamily(Typeface.create(name,Typeface.NORMAL))
private val Casual by lazy { shipped("casual") }
private val Condensed by lazy { shipped("sans-serif-condensed") }
private val SmallCaps by lazy { shipped("sans-serif-smallcaps") }

/** How a tongue is lettered. [scale] evens out faces that run wide or small, [tracking] is a share of the size. */
private class Lettering(val family:FontFamily,val weight:FontWeight,val italic:Boolean=false,val tracking:Float=0f,
                        val caps:Boolean=false,val scale:Float=1f)

private val Tongue.lettering get()=when(this) {
    Tongue.CATALOG->Lettering(FontFamily.Monospace,FontWeight.Bold,tracking=-.02f,scale=.9f)
    Tongue.PUN->Lettering(Casual,FontWeight.Bold)
    Tongue.EMOJI->Lettering(Display,FontWeight.Bold,tracking=-.015f,scale=.84f)
    Tongue.LATIN->Lettering(FontFamily.Serif,FontWeight.SemiBold,italic=true,scale=1.05f)
    Tongue.GREEK->Lettering(FontFamily.Serif,FontWeight.Medium,tracking=.18f,caps=true,scale=.84f)
    Tongue.NORSE->Lettering(Condensed,FontWeight.Bold,tracking=.1f,caps=true,scale=.95f)
    Tongue.FINNISH->Lettering(Grotesk,FontWeight.Medium,tracking=-.01f)
    Tongue.JAPANESE->Lettering(Display,FontWeight.Medium,tracking=.05f,scale=.84f)
    Tongue.HAWAIIAN->Lettering(FontFamily.Serif,FontWeight.Bold)
    Tongue.SANSKRIT->Lettering(SmallCaps,FontWeight.Normal,tracking=.06f)
    Tongue.SWAHILI->Lettering(Display,FontWeight.Black,tracking=-.01f,scale=.82f)
    Tongue.QUECHUA->Lettering(Grotesk,FontWeight.Bold,tracking=.14f,caps=true,scale=.88f)
    Tongue.ESPERANTO->Lettering(Grotesk,FontWeight.SemiBold,italic=true)
    Tongue.FANTASY->Lettering(FontFamily.Cursive,FontWeight.Bold,scale=1.12f)
    Tongue.ALIEN->Lettering(FontFamily.Monospace,FontWeight.Medium)
}

/**
 * A name in the lettering of its tongue: every system has its own face. Long names shrink instead of breaking.
 * The alien tongue draws its glyphs and reads the transliteration aloud.
 */
@Composable fun Lettered(name:String,tongue:Tongue,script:Int,size:Int,color:Color=Milk,modifier:Modifier=Modifier) {
    if(tongue.drawn) {
        AlienWord(name,script,(size*.95f).dp,color,modifier)
        return
    }
    val l=tongue.lettering
    val px=size*l.scale
    BasicText(if(l.caps)name.uppercase() else name,modifier,
        TextStyle(color=color,fontFamily=l.family,fontWeight=l.weight,fontStyle=if(l.italic)FontStyle.Italic else FontStyle.Normal,
            fontSize=px.sp,lineHeight=(px*1.22f).sp,letterSpacing=(px*l.tracking).sp),
        maxLines=1,overflow=TextOverflow.Ellipsis,autoSize=TextAutoSize.StepBased((px*.5f).sp,px.sp,.5.sp))
}

/** Width of one mark in heights of the word: letters, apostrophes, hyphens and gaps. */
private fun span(c:Char)=when { c.isLetter()->.74f; c=='\''->.3f; c=='-'->.5f; else->.42f }

/**
 * An invented script. Every letter of the transliteration has one glyph per system: repeated letters repeat their
 * glyph and a system keeps its alphabet. Three families: constellations of dots, hooks under a headline and
 * arcs around a ring.
 */
@Composable fun AlienWord(text:String,script:Int,height:Dp,color:Color,modifier:Modifier=Modifier) {
    val marks=remember(text) { text.lowercase() }
    val units=remember(marks) { marks.sumOf { span(it).toDouble() }.toFloat().coerceAtLeast(.5f) }
    BoxWithConstraints(modifier.semantics { contentDescription="$text, Alienschrift" }) {
        // The word shrinks to the width it gets.
        val h=if(constraints.hasBoundedWidth)min(height.value,maxWidth.value/units).dp else height
        Canvas(Modifier.size(h*units,h)) { drawWord(marks,script,color) }
    }
}

private fun DrawScope.drawWord(marks:String,script:Int,color:Color) {
    val h=size.height
    val w=h*.62f
    val family=script%3
    val line=h*.075f
    val stroke=Stroke(line,cap=StrokeCap.Round,join=StrokeJoin.Round)
    var x=0f
    var runStart=0f
    fun headline(end:Float) { if(family==1 && end>runStart)drawLine(color,Offset(runStart,h*.16f),Offset(end,h*.16f),line,StrokeCap.Round) }
    for(c in marks) {
        val step=span(c)*h
        when {
            c.isLetter()->glyph(c,family,script,x+h*.06f,w,h,color,stroke)
            c=='\''->{ headline(x); drawLine(color,Offset(x+step*.6f,h*.04f),Offset(x+step*.35f,h*.3f),line,StrokeCap.Round); runStart=x+step }
            c=='-'->{
                headline(x)
                val m=Offset(x+step/2,h*.55f)
                val d=h*.09f
                drawPath(Path().apply { moveTo(m.x,m.y-d);lineTo(m.x+d,m.y);lineTo(m.x,m.y+d);lineTo(m.x-d,m.y);close() },color)
                runStart=x+step
            }
            else->{ headline(x); runStart=x+step }
        }
        x+=step
    }
    headline(x)
}

private fun DrawScope.glyph(c:Char,family:Int,script:Int,left:Float,w:Float,h:Float,color:Color,stroke:Stroke) {
    val r=Random(script*131+c.code*7919)
    when(family) {
        0->{
            // A small constellation: three to five stars on a grid of three by four, joined in order.
            val nodes=(0 until 12).shuffled(r).take(3+r.nextInt(3)).map { n->Offset(left+w*(.16f+.34f*(n%3)),h*(.12f+.25f*(n/3))) }
            val path=Path().apply { nodes.forEachIndexed { i,p->if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) } }
            drawPath(path,color.copy(.62f),style=Stroke(h*.05f,cap=StrokeCap.Round,join=StrokeJoin.Round))
            nodes.forEachIndexed { i,p->drawCircle(color,h*(if(i==0).095f else .06f),p) }
        }
        1->{
            // A stem hanging from the headline, a hook at its foot, sometimes a tick and a dot.
            val x0=left+w*(.3f+.4f*r.nextFloat())
            val foot=h*(.6f+.24f*r.nextFloat())
            val turn=if(r.nextBoolean())1f else -1f
            val path=Path().apply {
                moveTo(x0,h*.16f)
                lineTo(x0,foot)
                if(r.nextInt(3)>0)quadraticTo(x0,foot+h*.14f,x0+turn*w*.34f,foot+h*.06f)
                if(r.nextBoolean()) { val y=h*(.3f+.22f*r.nextFloat()); moveTo(x0,y); lineTo(x0-turn*w*.36f,y+h*.16f) }
                if(r.nextInt(4)==0) { moveTo(x0+turn*w*.1f,h*.16f); quadraticTo(x0+turn*w*.45f,h*.24f,x0+turn*w*.38f,h*.46f) }
            }
            drawPath(path,color,style=stroke)
            if(r.nextInt(3)==0)drawCircle(color,h*.07f,Offset(x0-turn*w*.3f,h*.9f))
        }
        else->{
            // An open ring with spokes or dots, sometimes a core.
            val centre=Offset(left+w/2,h*.55f)
            val radius=h*.29f
            val start=r.nextInt(8)*45f
            val sweep=180f+r.nextInt(4)*45f
            drawArc(color,start,sweep,false,Offset(centre.x-radius,centre.y-radius),Size(2*radius,2*radius),style=stroke)
            repeat(1+r.nextInt(3)) {
                val a=Math.toRadians((start+sweep*r.nextFloat()).toDouble())
                val dir=Offset(cos(a).toFloat(),sin(a).toFloat())
                if(r.nextBoolean())drawLine(color,centre+dir*radius,centre+dir*(radius*1.5f),stroke.width,StrokeCap.Round)
                else drawCircle(color,h*.06f,centre+dir*(radius*.45f))
            }
            if(r.nextInt(3)==0)drawCircle(color,h*.075f,centre)
        }
    }
}
