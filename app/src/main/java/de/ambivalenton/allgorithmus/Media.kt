package de.ambivalenton.allgorithmus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/*
 * Modules look like real storage media. The family decides the medium, so a glance at the rail shows what a module
 * does: a disc always changes the multiplier by factor, a memory card always adds energy. The medium is pure
 * decoration and never named. All media fill about the same tile and keep the liquid feel of the buttons, only much
 * calmer: the edge barely breathes, a finger draws it in, a tap makes it wobble and light runs over the surface.
 */

/** The look of a module family. */
enum class Medium { CARD, MICRO, DISC, STICK, FLOPPY, DRIVE }

val Family.medium get()=when(this) {
    Family.ENERGY->Medium.CARD; Family.FOCUS->Medium.MICRO; Family.MULTIPLIER->Medium.DISC
    Family.ECONOMY->Medium.STICK; Family.RULE->Medium.FLOPPY; Family.GROWTH->Medium.DRIVE
}

/** Every module and every empty place on the rail has this size. */
val TileWidth=62.dp
val TileHeight=84.dp

/** Size of the medium itself, centred in the tile. Round and square media are a little shorter but just as wide. */
private val Medium.body get()=when(this) {
    Medium.CARD->58f to 76f; Medium.MICRO->56f to 76f; Medium.DISC->62f to 62f
    Medium.STICK->40f to 82f; Medium.FLOPPY->62f to 65f; Medium.DRIVE->54f to 80f
}

/** The label field as shares of the body: where a real medium carries its sticker. */
private val Medium.label get()=when(this) {
    Medium.CARD->Rect(.12f,.34f,.88f,.93f)
    Medium.MICRO->Rect(.09f,.49f,.79f,.93f)
    Medium.FLOPPY->Rect(.1f,.47f,.9f,.95f)
    Medium.DRIVE->Rect(.13f,.13f,.87f,.73f)
    Medium.STICK->Rect(.15f,.28f,.85f,.84f)
    Medium.DISC->Rect(0f,0f,1f,1f)
}

/**
 * The outline of a medium, clockwise from the top left, in a box of [w] × [h] pixels. [u] is one dp in pixels.
 * Corners are sharp here; the liquid skin rounds them softly.
 */
private fun outlineOf(m:Medium,w:Float,h:Float,u:Float):Path=Path().apply {
    fun arc(l:Float,t:Float,r:Float,b:Float,start:Float)=arcTo(Rect(l,t,r,b),start,90f,false)
    when(m) {
        Medium.CARD->{
            val r=3*u;val c=.24f*w;val n=2.2f*u
            moveTo(r,0f);lineTo(w-c,0f);lineTo(w,c*.8f);lineTo(w,h-r);arc(w-2*r,h-2*r,w,h,0f)
            lineTo(r,h);arc(0f,h-2*r,2*r,h,90f)
            // The lock switch sits in a step on the left edge.
            lineTo(0f,.31f*h);lineTo(n,.31f*h);lineTo(n,.17f*h);lineTo(0f,.17f*h)
            lineTo(0f,r);arc(0f,0f,2*r,2*r,180f)
        }
        Medium.MICRO->{
            val r=3*u;val s=.12f*w
            moveTo(r,0f);lineTo(w-r,0f);arc(w-2*r,0f,w,2*r,-90f);lineTo(w,.33f*h)
            // The narrower lower part and the small notch on the left make the outline unmistakable.
            cubicTo(w,.39f*h,w-s,.38f*h,w-s,.45f*h)
            lineTo(w-s,h-r);arc(w-s-2*r,h-2*r,w-s,h,0f);lineTo(r,h);arc(0f,h-2*r,2*r,h,90f)
            lineTo(0f,.37f*h);lineTo(1.8f*u,.32f*h);lineTo(0f,.27f*h);lineTo(0f,r);arc(0f,0f,2*r,2*r,180f)
        }
        Medium.DISC->{
            val o=Rect(0f,0f,w,h)
            moveTo(w/2,0f);arcTo(o,-90f,180f,false);arcTo(o,90f,180f,false)
        }
        Medium.STICK->{
            val pw=.55f*w;val px=(w-pw)/2;val ph=.21f*h;val rp=1.5f*u;val rb=9*u
            moveTo(px+rp,0f);lineTo(px+pw-rp,0f);arc(px+pw-2*rp,0f,px+pw,2*rp,-90f);lineTo(px+pw,ph)
            lineTo(w-rb,ph);arc(w-2*rb,ph,w,ph+2*rb,-90f);lineTo(w,h-rb);arc(w-2*rb,h-2*rb,w,h,0f)
            lineTo(rb,h);arc(0f,h-2*rb,2*rb,h,90f);lineTo(0f,ph+rb);arc(0f,ph,2*rb,ph+2*rb,180f)
            lineTo(px,ph);lineTo(px,rp);arc(px,0f,px+2*rp,2*rp,180f)
        }
        Medium.FLOPPY->{
            val r=2.5f*u;val c=.11f*w
            moveTo(r,0f);lineTo(w-c,0f);lineTo(w,c);lineTo(w,h-r);arc(w-2*r,h-2*r,w,h,0f)
            lineTo(r,h);arc(0f,h-2*r,2*r,h,90f);lineTo(0f,r);arc(0f,0f,2*r,2*r,180f)
        }
        Medium.DRIVE->{
            val r=3*u;val k=2.6f*u
            moveTo(r,0f);lineTo(w-r,0f);arc(w-2*r,0f,w,2*r,-90f);lineTo(w,h-r);arc(w-2*r,h-2*r,w,h,0f)
            // The connector sits in a recess along the bottom edge.
            lineTo(.8f*w,h);lineTo(.8f*w,h-k);lineTo(.2f*w,h-k);lineTo(.2f*w,h)
            lineTo(r,h);arc(0f,h-2*r,2*r,h,90f);lineTo(0f,r);arc(0f,0f,2*r,2*r,180f)
        }
    }
    close()
}

private const val POINTS=168

/** A closed outline sampled at even steps, with its outward normals. */
private class Contour(path:Path,dx:Float,dy:Float) {
    val x=FloatArray(POINTS);val y=FloatArray(POINTS);val nx=FloatArray(POINTS);val ny=FloatArray(POINTS)
    init {
        val measure=PathMeasure()
        measure.setPath(path,false)
        val length=measure.length
        for(i in 0 until POINTS) {
            val at=length*i/POINTS
            val p=measure.getPosition(at)
            val t=measure.getTangent(at)
            x[i]=p.x+dx;y[i]=p.y+dy
            // Clockwise on screen: the outward side is to the left of the direction of travel.
            nx[i]=t.y;ny[i]=-t.x
        }
    }
}

/**
 * Moves the contour like the skin of a drop: three slow waves, a swell towards a resting finger and quick ripples after
 * a tap. Whole wave counts per lap keep the outline closed without a seam.
 */
private fun Contour.skin(out:Path,pts:FloatArray,amp:Float,t:Float,seed:Int,liquid:Liquid?,swell:Float,reach:Float,ripple:Float) {
    for(i in 0 until POINTS) {
        val u=(2*PI*i/POINTS).toFloat()
        var d=amp*(.55f*sin(3*u+t*.9f+seed*.7f)+.3f*sin(5*u-t*.71f+seed*1.3f)+.15f*sin(8*u+t*1.37f))
        if(liquid!=null && swell!=0f) {
            val dx=x[i]-liquid.at.x
            val dy=y[i]-liquid.at.y
            d+=swell*exp(-(dx*dx+dy*dy)/(2f*reach*reach))
        }
        if(ripple!=0f)d+=ripple*sin(7*u-t*3.1f)
        pts[2*i]=x[i]+nx[i]*d
        pts[2*i+1]=y[i]+ny[i]*d
    }
    out.rewind()
    val n=POINTS
    out.moveTo((pts[2*n-2]+pts[0])/2,(pts[2*n-1]+pts[1])/2)
    for(i in 0 until n) {
        val j=(i+1)%n
        out.quadraticTo(pts[2*i],pts[2*i+1],(pts[2*i]+pts[2*j])/2,(pts[2*i+1]+pts[2*j+1])/2)
    }
    out.close()
}

/** Remembers the sampled contour until the size changes, and the moving skin built from it each frame. */
private class Skin {
    var key=Size.Zero
    var contour:Contour?=null
    val path=Path()
    val pts=FloatArray(2*POINTS)
    fun contour(size:Size,make:()->Contour):Contour {
        if(size!=key || contour==null){ key=size;contour=make() }
        return contour!!
    }
}

/**
 * Colours of a medium stay close to the rarity colour: only a narrow turn around the wheel, so a module is clearly
 * blue, red or gold and never a rainbow like the buttons.
 */
internal fun mediumColors(tint:Color):List<Color> {
    val hsv=FloatArray(3)
    android.graphics.Color.colorToHSV(tint.copy(alpha=1f).toArgb(),hsv)
    if(hsv[1]<.2f)return listOf(tint,lerp(tint,Color.White,.35f),lerp(tint,Color.Black,.25f),lerp(tint,Color.White,.15f))
    fun turn(degrees:Float,saturation:Float=1f,value:Float=1f)=Color(android.graphics.Color.HSVToColor(floatArrayOf(
        (hsv[0]+degrees+360f)%360f,(hsv[1]*saturation).coerceIn(.35f,1f),(hsv[2]*value).coerceIn(.55f,1f))))
    return listOf(turn(0f),turn(14f,.95f,1.08f),turn(-12f,1.08f,.9f),turn(26f,.7f,.85f))
}

/** Pale metal for plugs and shutters, tinted by rarity. */
private fun metal(c:Color)=Brush.verticalGradient(listOf(lerp(Color(0xffe9edf5),c,.18f).copy(.62f),lerp(Color(0xff9aa3b5),c,.12f).copy(.5f)))

/** The printed parts of a medium: contacts, plugs, shutters, holes and the sunken label field the number is set into. */
private fun DrawScope.details(m:Medium,w:Float,h:Float,c:List<Color>,e:Float,shade:Float) {
    val u=1.dp.toPx()
    val field=lerp(Color(0xff0a0e1a),c[0],.16f).copy(shade)
    // The field is pressed into the body: shadow falls in from its upper edge, light catches the lower one.
    val fall=listOf(Color.Black.copy(.42f),Color.Transparent)
    val edge=listOf(Color.Black.copy(.55f),lerp(c[0],Color.White,.4f).copy(.42f))
    val gold=lerp(c[1],Color.White,.55f).copy(.32f+.12f*e)
    fun sticker() {
        val l=m.label
        val r=CornerRadius(3.5f*u)
        val at=Offset(l.left*w,l.top*h)
        val area=Size(l.width*w,l.height*h)
        drawRoundRect(field,at,area,r)
        drawRoundRect(Brush.verticalGradient(fall,at.y,at.y+7*u),at,area,r)
        drawRoundRect(Brush.verticalGradient(edge,at.y,at.y+area.height),at,area,r,style=Stroke(.9f*u))
    }
    fun contacts(count:Int,from:Float,to:Float,top:Float,tall:Float) {
        val step=(to-from)*w/count
        for(i in 0 until count)drawRoundRect(gold,Offset(from*w+i*step+step*.18f,top*h),Size(step*.64f,tall*h),CornerRadius(.8f*u))
    }
    when(m) {
        Medium.CARD->{ contacts(9,.1f,.74f,.04f,.17f);sticker() }
        Medium.MICRO->{ contacts(8,.08f,.86f,.05f,.24f);sticker() }
        Medium.DISC->{
            val o=Offset(w/2,h/2)
            // Rainbow sheen of the data side, held to the family colours, turning slowly with the clock.
            drawCircle(Brush.sweepGradient(listOf(c[0].copy(0f),Color.White.copy(.22f),c[1].copy(.35f),c[0].copy(0f),
                Color.White.copy(.16f),c[2].copy(.3f),c[0].copy(0f)),o),w/2,o,blendMode=BlendMode.Screen)
            // The label fills the middle, as on a record, so the number stands large in the centre. Fine grooves run round it.
            for(k in 0 until 3)drawCircle(Color.White.copy(.09f),w*(.4f+.03f*k),o,style=Stroke(.6f*u))
            drawCircle(field,w*.365f,o)
            drawCircle(Brush.verticalGradient(fall,o.y-w*.365f,o.y-w*.365f+9*u),w*.365f,o)
            drawCircle(Brush.verticalGradient(edge,o.y-w*.365f,o.y+w*.365f),w*.365f,o,style=Stroke(.9f*u))
        }
        Medium.STICK->{
            val pw=.55f*w;val px=(w-pw)/2;val ph=.21f*h
            drawRect(metal(c[0]),Offset(px,0f),Size(pw,ph+.5f*u))
            for(k in listOf(.24f,.58f))drawRect(Color(0xff05070d).copy(.7f),Offset(px+k*pw,ph*.32f),Size(pw*.18f,ph*.26f))
            sticker()
            drawCircle(Color(0xff05070d),2.2f*u,Offset(w/2,h-5.4f*u))
            drawCircle(Color.White.copy(.2f),2.2f*u,Offset(w/2,h-5.4f*u),style=Stroke(.8f*u))
        }
        Medium.FLOPPY->{
            drawRect(metal(c[0]),Offset(.24f*w,0f),Size(.52f*w,.38f*h))
            drawRect(Color(0xff05070d).copy(.72f),Offset(.53f*w,.07f*h),Size(.13f*w,.24f*h))
            sticker()
        }
        Medium.DRIVE->{
            sticker()
            for(sx in listOf(.1f,.9f))for(sy in listOf(.06f,.82f)) {
                drawCircle(Color.White.copy(.18f),2f*u,Offset(sx*w,sy*h))
                drawCircle(Color(0xff05070d).copy(.5f),.8f*u,Offset(sx*w,sy*h))
            }
            contacts(8,.22f,.78f,(h-2.6f*u-4.6f*u)/h,3.4f*u/h)
        }
    }
}

/**
 * How light moves over an ordinary medium. Each rarity has its own shimmer: plain plastic for the common one, cut
 * glass for the rare, flowing silk for the epic and brushed metal for the legendary.
 */
private fun DrawScope.sheen(rarity:Rarity,c:List<Color>,t:Float,e:Float,seed:Int) {
    val W=size.width;val H=size.height
    val mid=Offset(W/2,H/2)
    fun band(at:Float,wide:Float,colour:Color) {
        val x=W*(at*1.8f-.4f)
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent,colour,Color.Transparent),x-W*wide,x+W*wide),
            Offset(-W,-H),Size(3*W,3*H),blendMode=BlendMode.Screen)
    }
    val glide=((t*.045f+seed*.13f)%1f)
    when(rarity) {
        Rarity.COMMON->rotate(-28f,mid) { band(glide,.18f,Color.White.copy(.13f*e)) }
        Rarity.RARE->rotate(-28f,mid) {
            // Two reflections close together, the second one thin and bright, as on the edge of a pane.
            band(glide,.2f,lerp(c[1],Color.White,.3f).copy(.42f*e))
            band(glide+.13f,.045f,Color.White.copy(.6f*e))
        }
        Rarity.EPIC->silk(c,t,e,seed)
        Rarity.LEGENDARY->{
            // Fine strokes of brushed metal; a wide warm light travels across them.
            for(i in 0 until 26) {
                val y=H*(i+hash(i,seed))/26f
                drawLine(Color.White.copy((.05f+.13f*hash(i+40,seed))*e),Offset(0f,y),Offset(W,y),1f)
            }
            rotate(-32f,mid) {
                band(((t*.07f+seed*.13f)%1f),.3f,lerp(c[1],Color.White,.45f).copy(.62f*e))
                band(((t*.07f+seed*.13f)%1f),.06f,Color.White.copy(.55f*e))
            }
        }
    }
}

/** Broad folds of light that wander through each other. */
private fun DrawScope.silk(c:List<Color>,t:Float,e:Float,seed:Int) {
    val W=size.width;val H=size.height
    val fold=Path()
    for(k in 0 until 4) {
        val base=H*(.08f+.28f*k)
        fold.rewind()
        for(i in 0..18) {
            val u=i/18f
            val y=base+H*(.11f*sin(5.2f*u+t*.42f+k*1.7f+seed)+.05f*sin(9f*u-t*.31f+k))
            if(i==0)fold.moveTo(0f,y) else fold.lineTo(W*u,y)
        }
        drawPath(fold,lerp(c[k%3],Color.White,.35f).copy(.3f*e),style=Stroke(H*.15f),blendMode=BlendMode.Screen)
        drawPath(fold,Color.White.copy(.42f*e),style=Stroke(H*.012f),blendMode=BlendMode.Screen)
    }
}

/** The four special finishes. Each fills the whole medium, always in the colour of its rarity. */
private fun DrawScope.surface(edition:Edition,c:List<Color>,t:Float,e:Float,seed:Int) {
    val W=size.width;val H=size.height
    val mid=Offset(W/2,H/2)
    val deep=Color(0xff05070d)
    when(edition) {
        Edition.NONE->Unit
        Edition.CHROME->{
            // Polished metal mirrors a bright sky above a dark horizon. The mirrored line bends and sways like on a curved body.
            val tone=c[0]
            val sky=listOf(lerp(tone,Color.White,.92f),lerp(tone,Color.White,.45f),tone,lerp(tone,deep,.35f))
            val ground=listOf(lerp(tone,deep,.88f),lerp(tone,deep,.5f),lerp(tone,Color.White,.2f),lerp(tone,Color.White,.8f))
            drawRect(Brush.verticalGradient(sky,0f,H*.56f))
            val line=Path()
            for(k in 0 until 2) {
                line.rewind()
                val at=if(k==0).5f else .82f
                for(i in 0..20) {
                    val u=i/20f
                    val y=H*(at+.075f*sin(3.6f*u+t*.5f+seed+k*2f)+.03f*sin(8.2f*u-t*.36f+k))
                    if(i==0)line.moveTo(0f,y) else line.lineTo(W*u,y)
                }
                line.lineTo(W,H);line.lineTo(0f,H);line.close()
                drawPath(line,if(k==0)Brush.verticalGradient(ground,H*.42f,H*.9f)
                    else Brush.verticalGradient(listOf(lerp(tone,deep,.7f),tone,lerp(tone,Color.White,.6f)),H*.76f,H))
            }
            val x=W*(((t*.06f+seed*.13f)%1f)*1.8f-.4f)
            rotate(-24f,mid) {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.White.copy(.85f*e),Color.Transparent),x-W*.11f,x+W*.11f),
                    Offset(-W,-H),Size(3*W,3*H))
            }
        }
        Edition.NEBULA->{
            // A window into space: gas in the rarity colour turns slowly round a bright core, stars shine through.
            drawRect(lerp(deep,c[0],.1f))
            rotate(t*4f+seed*20f,mid) {
                for(k in 0 until 5) {
                    val a=k*1.2566f
                    val far=max(W,H)*(.24f+.08f*sin(t*.35f+k))
                    val o=mid+Offset(cos(a)*far,sin(a)*far)
                    val r=max(W,H)*(.34f+.06f*sin(t*.27f+k*2f))
                    withTransform({ rotate(a*57.3f+60f,o);scale(1.35f,.62f,o) }) {
                        drawCircle(Brush.radialGradient(listOf(lerp(c[k%4],Color.White,.2f).copy(e),c[k%4].copy(.42f*e),Color.Transparent),o,r),r,o,blendMode=BlendMode.Screen)
                    }
                }
            }
            for(i in 0 until 16) {
                val a=.35f+.65f*(.5f+.5f*sin(t*(.8f+hash(i,seed))+i*2.1f))
                drawCircle(Color.White.copy(a*e),(.35f+.75f*hash(i+9,seed)).dp.toPx(),Offset(W*hash(i,seed),H*hash(i+31,seed)))
            }
        }
        Edition.AURORA->{
            // Curtains of light hang in a dark sky, green at the foot like the real ones and in the rarity colour above.
            drawRect(Brush.verticalGradient(listOf(lerp(deep,c[0],.34f),lerp(deep,c[0],.08f))))
            val foot=Color(0xff5dffb0)
            for(k in 0 until 3) {
                val n=54
                for(i in 0 until n) {
                    val u=(i+.5f)/n
                    val fold=sin(6.3f*u+t*(.5f+.13f*k)+k*2.1f+seed)
                    val low=H*(.62f+.13f*k-.12f*k*k/2f+.11f*fold+.04f*sin(13f*u-t*.6f))
                    val tall=H*(.5f+.13f*sin(4.4f*u-t*.41f+k))
                    val glow=(.38f+.46f*(.5f+.5f*sin(9.4f*u+t*.9f+k*1.3f)))*e
                    drawRect(Brush.verticalGradient(0f to Color.Transparent,.45f to lerp(c[0],c[1],u).copy(.6f*glow),
                        .82f to lerp(foot,c[0],.25f).copy(glow),1f to Color.Transparent,startY=low-tall,endY=low+H*.05f),
                        Offset(W*i/n,low-tall),Size(W/n+.5f,tall+H*.05f),blendMode=BlendMode.Screen)
                }
            }
        }
        Edition.ANTIMATTER->{
            // The opposite of light: rings of it fall inwards and vanish in a black core.
            drawRect(Color.Black)
            val far=max(W,H)*.78f
            for(k in 0 until 6) {
                val p=1f-((t*.09f+k/6f+seed*.07f)%1f)
                val r=far*p*p+1f
                val a=(sin(p*PI.toFloat())*.9f).coerceAtLeast(0f)*e
                drawCircle(Brush.sweepGradient(listOf(Color.White.copy(a),c[0].copy(a*.5f),Color.Transparent,c[1].copy(a*.7f),Color.White.copy(a)),mid),
                    r,mid,style=Stroke((.8f+2.4f*p).dp.toPx()))
            }
            drawCircle(Brush.radialGradient(0f to Color.Black,.6f to Color.Black,1f to Color.Transparent,center=mid,radius=W*.3f),W*.3f,mid)
        }
    }
}

/**
 * The light on the edge. A special finish keeps a bright, steady edge. Every upgrade adds a drop of light that runs
 * round the medium and draws a tail; five of them close to a full ring, further levels only make it brighter.
 */
private fun DrawScope.rimLight(o:Contour,edition:Edition,upgrades:Long,c:List<Color>,t:Float,e:Float,seed:Int) {
    if(edition==Edition.NONE && upgrades<=0)return
    val u=1.dp.toPx()
    val white=lerp(c[1],Color.White,.72f)
    fun stretch(from:Float,length:Float,colour:Color,width:Float) {
        val steps=26
        for(i in 0 until steps) {
            val k=i/steps.toFloat()
            fun at(f:Float):Offset {
                val s=((from-f*length)%1f+1f)%1f*POINTS
                val a=s.toInt()%POINTS;val b=(a+1)%POINTS;val m=s-s.toInt()
                return Offset(o.x[a]+(o.x[b]-o.x[a])*m,o.y[a]+(o.y[b]-o.y[a])*m)
            }
            drawLine(colour.copy(alpha=colour.alpha*(1f-k)*(1f-k)),at(k),at(k+1f/steps),width*(1f-.6f*k),androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
    if(edition!=Edition.NONE) {
        stretch(t*.05f+seed*.1f,.5f,white.copy(.9f*e),1.7f*u)
        stretch(t*.05f+seed*.1f+.5f,.5f,white.copy(.9f*e),1.7f*u)
    }
    if(upgrades>0) {
        val drops=min(upgrades,5L).toInt()
        val power=(1f+(upgrades-5).coerceIn(0,20)*.04f)
        for(k in 0 until drops) {
            val head=t*.085f+k/drops.toFloat()+seed*.17f
            stretch(head,.2f,c[0].copy(.34f*e),6f*u*power)
            stretch(head,.2f,white.copy(e),2.1f*u*power)
        }
    }
}

/**
 * Draws a medium behind the content: a faint glow, the liquid outline filled with slow light in the family colours,
 * its printed details, a light that follows the finger, a ripple from the touch and a luminous rim.
 */
private fun Modifier.medium(m:Medium,colors:List<Color>,ready:Boolean,rarity:Rarity,edition:Edition,upgrades:Long,seed:Int,liquid:Liquid,buff:()->Float):Modifier=composed {
    val clock=LocalNebula.current
    // A reroll can replace a USB drive by a microSD at exactly the same measured size.
    val skin=remember(m,androidx.compose.ui.platform.LocalDensity.current.density) { Skin() }
    val calm=LocalCalm.current
    val awake by androidx.compose.animation.core.animateFloatAsState(if(ready)1f else 0f,
        if(calm)androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(450),label="Modul bereit")
    drawBehind {
        val u=1.dp.toPx()
        val (bw,bh)=m.body
        val amp=.7f*u
        val w=bw*u-2*amp
        val h=bh*u-2*amp
        val left=(size.width-w)/2
        val top=(size.height-h)/2
        val contour=skin.contour(size) { Contour(outlineOf(m,w,h,u),left,top) }
        val t=clock.value+seed*.37f
        contour.skin(skin.path,skin.pts,amp,t,seed,liquid,liquid.touch.value*3f*u,max(18*u,size.height*.3f),abs(liquid.wobble.value)*1.6f*u)
        val path=skin.path
        val grey=Color(0xff6c7180)
        val c=colors.map { lerp(lerp(grey,it,.2f),it,awake) }
        val e=.35f+.65f*awake
        val blaze=blaze(buff())
        if(blaze>0f) {
            val mid=Offset(size.width/2,size.height/2)
            val r=max(w,h)*(.7f+.2f*blaze)
            drawCircle(Brush.radialGradient(0f to lerp(c[0],Color.White,.3f).copy(.75f*blaze),.55f to c[0].copy(.4f*blaze),1f to Color.Transparent,center=mid,radius=r),r,mid)
        }
        for((width,alpha) in listOf(8f to .05f,3.5f to .08f))drawPath(path,c[0].copy(alpha*e*awake),style=Stroke(width*u))
        clipPath(path) {
            val W=size.width;val H=size.height
            drawRect(lerp(Color(0xff0a0e1a),c[0],.24f))
            // Three slow clouds of light drift through the body, calmer than in a button.
            for(k in 0 until 3) {
                val cc=c[k]
                val cx=W*(.5f+.45f*sin(t*(.17f+.05f*k)+k*2.1f+seed))
                val cy=H*(.5f+.5f*sin(t*(.23f+.04f*k)+k*2.9f+seed*.5f))
                val r=max(W,H)*(.5f+.08f*sin(t*.31f+k))
                drawCircle(Brush.radialGradient(listOf(cc.copy(.7f*e),cc.copy(.26f*e),Color.Transparent),Offset(cx,cy),r),r,Offset(cx,cy),
                    blendMode=BlendMode.Screen)
            }
            if(edition==Edition.NONE)sheen(rarity,c,t,e,seed) else surface(edition,c,t,e,seed)
            translate(left,top) { details(m,w,h,c,e,when {
                // The number has the colour of the body, so the field has to be clearly darker. It steps back where the finish is dark itself.
                edition==Edition.CHROME->.7f
                edition!=Edition.NONE->.5f
                rarity==Rarity.COMMON->.6f
                else->.62f
            }) }
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(.12f),Color.Transparent),0f,H*.28f))
            if(blaze>0f)drawRect(Brush.verticalGradient(listOf(lerp(c[0],Color.White,.4f).copy(.06f*blaze),lerp(c[0],Color.White,.4f).copy(.42f*blaze))),blendMode=BlendMode.Screen)
            // A soft light gathers where the finger rests.
            val touch=liquid.touch.value
            if(touch>0f) {
                val r=26*u
                drawCircle(Brush.radialGradient(listOf(lerp(c[1],Color.White,.5f).copy(.32f*touch),Color.Transparent),liquid.at,r),r,liquid.at,
                    blendMode=BlendMode.Screen)
            }
            val age=liquid.ring.value
            if(age<1f) {
                val fade=(1f-age)*(1f-age)
                val band=(5f+3f*age)*u
                val r=3*u+age*(40*u+H*.3f)
                val outer=r+band
                drawCircle(Brush.radialGradient(0f to Color.Transparent,((r-band)/outer).coerceAtLeast(0f) to Color.Transparent,
                    (r/outer) to lerp(c[0],Color.White,.45f).copy(.5f*fade),1f to Color.Transparent,center=liquid.ringAt,radius=outer),
                    outer,liquid.ringAt,blendMode=BlendMode.Screen)
            }
        }
        val rim=Brush.linearGradient(listOf(lerp(c[0],Color.White,.25f).copy(.9f*e),c[2].copy(.45f*e),c[1].copy(.85f*e),c[3].copy(.4f*e)),
            Offset(size.width*(.5f+.5f*sin(t*.25f)),0f),Offset(size.width*(.5f-.5f*sin(t*.25f)),size.height))
        drawPath(path,rim,style=Stroke(1.2f*u))
        rimLight(contour,edition,upgrades,c,t,e,seed)
        if(blaze>0f)drawPath(path,lerp(c[0],Color.White,.7f).copy(blaze),style=Stroke(2.4f*u))
    }
}

/** Letters set along a circle: [top] runs over the hole, otherwise along the bottom edge, both read left to right. */
internal fun DrawScope.arcText(measurer:androidx.compose.ui.text.TextMeasurer,text:String,style:TextStyle,radius:Float,top:Boolean) {
    if(text.isEmpty())return
    val o=Offset(size.width/2,size.height/2)
    var s=style
    var glyphs=text.map { measurer.measure(it.toString(),s) }
    // Shrink the letters until the text takes at most a little more than half the circle.
    while(glyphs.sumOf { it.size.width }>radius*PI*1.3 && (s.fontSize.value>6f)) {
        s=s.copy(fontSize=(s.fontSize.value-.5f).sp)
        glyphs=text.map { measurer.measure(it.toString(),s) }
    }
    val total=glyphs.sumOf { it.size.width }.toFloat()
    var run=0f
    for(g in glyphs) {
        val mid=run+g.size.width/2f
        val a=if(top)(-PI/2-total/2/radius+mid/radius) else (PI/2+total/2/radius-mid/radius)
        val p=Offset(o.x+radius*cos(a).toFloat(),o.y+radius*sin(a).toFloat())
        val turn=Math.toDegrees(a).toFloat()+if(top)90f else -90f
        rotate(turn,p) { drawText(g,topLeft=Offset(p.x-g.size.width/2f,p.y-g.firstBaseline)) }
        run+=g.size.width
    }
}

/** How brightly a module blazes at the moment [p] of its buff: up at once, down slowly. */
private fun blaze(p:Float)=if(p<=0f || p>=1f)0f else smoothstep(0f,.14f,p)*(1f-smoothstep(.55f,1f,p))

/**
 * The arrows of a buff: a column of wide chevrons climbs through the module and out at the top, small ones run along
 * on both sides. With reduced motion three of them only fade in and out.
 */
private fun DrawScope.chevrons(p:Float,tint:Color,m:Medium,calm:Boolean) {
    val u=1.dp.toPx()
    val w=m.body.first*u
    val h=m.body.second*u
    val low=(size.height+h)/2
    val light=lerp(tint,Color.White,.75f)
    val arrow=Path()
    fun one(x:Float,y:Float,half:Float,a:Float) {
        if(a<=0f)return
        arrow.rewind()
        arrow.moveTo(x-half,y+half*.62f);arrow.lineTo(x,y);arrow.lineTo(x+half,y+half*.62f)
        val cap=androidx.compose.ui.graphics.StrokeCap.Round
        val join=androidx.compose.ui.graphics.StrokeJoin.Round
        val thick=max(2.2f*u,half*.3f)
        // A dark seam keeps the arrows readable on a pale module.
        drawPath(arrow,Color(0xff0a0e1a).copy(.6f*a),style=Stroke(thick+2.6f*u,cap=cap,join=join))
        drawPath(arrow,light.copy(a),style=Stroke(thick,cap=cap,join=join))
    }
    if(calm) {
        for(k in 0 until 3)one(size.width/2,low-h*(.28f+.24f*k),w*.27f,blaze(p))
        return
    }
    fun column(count:Int,x:Float,half:Float,delay:Float,strength:Float) {
        for(k in 0 until count) {
            val q=(p-delay-k*.56f/count)/.4f
            if(q<=0f || q>=1f)continue
            one(x,low-7*u-(h+8*u)*q*(.7f+.3f*q),half*(.82f+.18f*q),strength*smoothstep(0f,.18f,q)*(1f-smoothstep(.62f,1f,q)))
        }
    }
    column(5,size.width/2-w*.4f,w*.1f,.05f,.75f)
    column(5,size.width/2+w*.4f,w*.1f,.02f,.75f)
    column(8,size.width/2,w*.27f,0f,1f)
}

/** Modules that climbed a level. Kept outside the screens, so a level gained during a question shows on the table. */
@androidx.compose.runtime.Stable class Buffs {
    private var flight=""
    private val seen=HashMap<Int,Long>()
    /** The running buffs by module, each from 0 to 1. */
    internal val running=androidx.compose.runtime.mutableStateMapOf<Int,androidx.compose.animation.core.Animatable<Float,androidx.compose.animation.core.AnimationVector1D>>()
    /** Which modules rose since the last call. A module seen for the first time has not risen. */
    internal fun climbed(v:Voyage):List<Int> {
        if(flight!=v.id){ flight=v.id;seen.clear() }
        return v.modules.filter { m->(seen.put(m.uid,m.upgrades) ?: m.upgrades)<m.upgrades }.map { it.uid }
    }
}
/** Plays the buff on every module that climbed, once no bubble covers it any more. Belongs above the rail on a screen. */
@Composable internal fun BuffWatch(buffs:Buffs,v:Voyage) {
    val bubbles=LocalBubbles.current
    val fx=LocalSound.current
    val scope=androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(v.id,v.modules.map { it.uid to it.upgrades }) {
        val risen=buffs.climbed(v)
        if(risen.isNotEmpty())scope.launch {
            androidx.compose.runtime.snapshotFlow { bubbles?.spec==null }.first { it }
            fx.cue(Cue.SPARK,haptic=false)
            fx.tick(.7f,true)
            for(uid in risen)launch {
                val run=androidx.compose.animation.core.Animatable(0f)
                buffs.running[uid]=run
                try { run.animateTo(1f,androidx.compose.animation.core.tween(1700,easing=androidx.compose.animation.core.LinearEasing)) }
                finally { if(buffs.running[uid]===run)buffs.running.remove(uid) }
            }
        }
    }
}

/**
 * The number printed on a medium, as large as its label allows. One number stands above its sign; several stand in
 * rows, each with its sign beside it. Sizes are in dp: the label does not grow with the system font.
 * The number has the colour of the module and is cut into the label: a dark edge above, a light one below.
 */
@Composable private fun MediumNumber(readings:List<Reading>,color:Color,modifier:Modifier=Modifier) {
    val measurer=rememberTextMeasurer()
    val calm=LocalCalm.current
    val base=numerals.copy(fontWeight=FontWeight.Bold)
    val bright=lerp(color,Color.White,.68f)
    val deep=lerp(color,Color.White,.16f)
    // A number that changes swells for a moment, so a growing module is seen to grow.
    val pop=remember { androidx.compose.animation.core.Animatable(0f) }
    val seen=remember { arrayOf(readings) }
    androidx.compose.runtime.LaunchedEffect(readings,calm) {
        if(readings==seen[0])return@LaunchedEffect
        seen[0]=readings
        if(calm)return@LaunchedEffect
        pop.snapTo(1f)
        pop.animateTo(0f,androidx.compose.animation.core.spring(.42f,190f))
    }
    val cache=remember(readings) { arrayOfNulls<Any>(2) }
    Spacer(modifier.graphicsLayer { val k=1f+.3f*pop.value;scaleX=k;scaleY=k }.drawBehind {
        val u=1.dp.toPx()
        val n=readings.size
        val stacked=n==1
        val gap=1.5f*u
        // The largest letters with which every row fits the label in both directions.
        fun sign(h:Float)=if(stacked)maxOf(h*.62f,8.5f*u) else h*.66f
        fun lay(px:Float)=readings.map { measurer.measure(it.text,base.copy(fontSize=px.toSp(),letterSpacing=(-px*(if(it.text.length>4).09f else .045f)).toSp()),softWrap=false,maxLines=1) }
        fun wide(px:Float,rows:List<androidx.compose.ui.text.TextLayoutResult>)=rows.withIndex().maxOf { (i,t)->
            t.size.width+(if(!stacked && readings[i].measure.glyph>=0)gap+sign(px) else 0f) }
        fun tall(px:Float)=if(stacked)px*.76f+(if(readings[0].measure.glyph>=0)gap*1.6f+sign(px) else 0f) else n*px*.76f+(n-1)*px*.34f
        if(cache[0]!=size) {
            var px=19f*u
            var rows=lay(px)
            while(px>6f*u && (wide(px,rows)>size.width || tall(px)>size.height)) { px-=.5f*u;rows=lay(px) }
            cache[0]=size
            cache[1]=px to rows
        }
        @Suppress("UNCHECKED_CAST") val fit=cache[1] as Pair<Float,List<androidx.compose.ui.text.TextLayoutResult>>
        val (px,rows)=fit
        var y=(size.height-tall(px))/2
        for((i,t) in rows.withIndex()) {
            val r=readings[i]
            val s=sign(px)
            val beside=!stacked && r.measure.glyph>=0
            val x=(size.width-t.size.width-(if(beside)gap+s else 0f))/2
            // Digits stand on the base line and are about three quarters of the font size tall.
            val at=Offset(x,y+px*.76f-t.firstBaseline)
            drawText(t,Color.White.copy(.3f),at+Offset(0f,.7f*u))
            drawText(t,Color.Black.copy(.8f),at-Offset(0f,.7f*u))
            drawText(t,Brush.verticalGradient(listOf(bright,deep),t.firstBaseline-px*.76f,t.firstBaseline),at)
            if(r.measure.glyph>=0) {
                val spot=if(beside)Offset(x+t.size.width+gap,y+(px*.76f-s)/2) else Offset((size.width-s)/2,y+px*.76f+gap*1.6f)
                for((shift,tone) in listOf(-.6f to Color.Black.copy(.7f),0f to deep))translate(0f,shift*u) {
                    inset(spot.x,spot.y,size.width-spot.x-s,size.height-spot.y-s) {
                        if(r.measure==Measure.SPARK)star(Offset(s/2,s/2),s/2,tone) else sign(r.measure.glyph,tone)
                    }
                }
            }
            y+=px*1.1f
        }
    })
}

/**
 * A module as a storage medium. Where a real medium carries its label stands what the module brings right now
 * ([readings]): "+35" with a drop, "×2,5". The family's sign is in the bubble. The full name ("Taschenrechner-Modul")
 * is in the description for TalkBack and in the bubble. [status] is an optional small line. [buff] runs from 0 to 1
 * while the module shows that it climbed a level.
 */
@Composable fun MediumTile(def:ModuleDef,modifier:Modifier=Modifier,off:Boolean=false,edition:Edition=Edition.NONE,
    status:String?=null,upgrades:Long=0,readings:List<Reading> = remember(def) { readings(def) },buff:(()->Float)?=null) {
    val m=def.family.medium
    val color=tint(def)
    val colors=remember(color) { mediumColors(color) }
    val liquid=rememberLiquid()
    val calm=LocalCalm.current
    val rise=buff ?: { 0f }
    val print=lerp(color,Color.White,.4f)
    Box(modifier.size(TileWidth,TileHeight).jelly(liquid,.55f).liquidTouch(liquid)
        .graphicsLayer { val k=if(calm)1f else 1f+.13f*blaze(rise());scaleX=k;scaleY=k }
        .drawWithContent { drawContent();rise().let { if(it>0f && it<1f)chevrons(it,color,m,calm) } }
        .medium(m,colors,!off,def.rarity,edition,upgrades,seedOf(def.key),liquid,rise).graphicsLayer { alpha=if(off).55f else 1f }
        .semantics {
            // TalkBack reads the new level when the buff plays.
            if(buff!=null)liveRegion=androidx.compose.ui.semantics.LiveRegionMode.Polite
            contentDescription=def.label+", "+readings.spoken()+", "+def.rarity.title+(if(edition!=Edition.NONE)", "+edition.title else "")+(if(upgrades>0)", Stufe $upgrades" else "")+(status?.let { ", "+it } ?: "") },contentAlignment=Alignment.Center) {
        val (bw,bh)=m.body
        val l=m.label
        when(m) {
            Medium.DISC->{
                MediumNumber(readings,color,Modifier.align(Alignment.Center).size((bw*.64f).dp,(bh*.34f).dp))
                if(status!=null) {
                    val measurer=rememberTextMeasurer()
                    val small=LocalTextStyle.current.copy(color=print,fontFamily=Prose,fontSize=7.5.sp,fontWeight=FontWeight.Medium,shadow=NebulaShadow)
                    Spacer(Modifier.matchParentSize().drawBehind { arcText(measurer,status,small,bw/2*.8f*1.dp.toPx(),false) })
                }
            }
            else->{
                val x=((TileWidth.value-bw)/2+l.left*bw).dp
                val y=((TileHeight.value-bh)/2+l.top*bh).dp
                val wide=(l.width*bw).dp
                val tall=(l.height*bh).dp
                Column(Modifier.align(Alignment.TopStart).offset(x,y).size(wide,tall),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                    MediumNumber(readings,color,Modifier.weight(1f).fillMaxWidth().padding(horizontal=1.5.dp,vertical=3.dp))
                    if(status!=null)Text(status,color=print,fontSize=7.5.sp,lineHeight=9.sp,maxLines=1,
                        style=LocalTextStyle.current.copy(shadow=NebulaShadow),modifier=Modifier.padding(bottom=2.dp))
                }
            }
        }
    }
}

/** A free place on the rail: a quiet dashed circle that breathes very slightly and gives way under the finger. */
@Composable fun MediumSlot(modifier:Modifier=Modifier,seed:Int=0,line:Color=Haze.copy(.3f),mark:Color=Haze.copy(.4f)) {
    val liquid=rememberLiquid()
    val clock=LocalNebula.current
    val skin=remember { Skin() }
    Box(modifier.size(TileWidth,TileHeight).jelly(liquid,.5f).liquidTouch(liquid).drawBehind {
        val u=1.dp.toPx()
        val amp=.5f*u
        val d=50*u
        val contour=skin.contour(size) {
            val path=Path().apply {
                val o=Rect(0f,0f,d,d)
                moveTo(d/2,0f);arcTo(o,-90f,180f,false);arcTo(o,90f,180f,false);close()
            }
            Contour(path,(size.width-d)/2,(size.height-d)/2)
        }
        contour.skin(skin.path,skin.pts,amp,clock.value+seed*.61f,seed,liquid,liquid.touch.value*3.2f*u,22*u,abs(liquid.wobble.value)*1.4f*u)
        drawPath(skin.path,line,style=Stroke(1*u,pathEffect=PathEffect.dashPathEffect(floatArrayOf(5*u,5*u))))
        val age=liquid.ring.value
        if(age<1f)drawCircle(line.copy(line.alpha*(1f-age)),6*u+age*20*u,liquid.ringAt,style=Stroke(1*u))
    },contentAlignment=Alignment.Center) {
        Glyph(12,mark,Modifier.size(18.dp))
    }
}

/** The outline of a module's medium inside a tile of [box] pixels, for the bubble that grows out of it. */
internal fun mediumOutline(m:Medium,box:Size,density:androidx.compose.ui.unit.Density):Path {
    val k=box.width/with(density) { TileWidth.toPx() }
    val u=with(density) { 1.dp.toPx() }*k
    val (bw,bh)=m.body
    val w=bw*u
    val h=bh*u
    return outlineOf(m,w,h,u).apply { translate(Offset((box.width-w)/2,(box.height-h)/2)) }
}
