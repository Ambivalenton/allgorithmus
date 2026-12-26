package de.ambivalenton.allgorithmus

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * Liquid light. Drops are not circles: together they form one skin that swells, necks, tears and closes again, as real
 * drops do. Every drop adds to a field, and the liquid is wherever the field is strong enough. From the slope of the
 * field follow the light on the skin, the bright spot where light leaves a drop again, and the way its paints mix.
 * From Android 13 on a shader does this for every pixel. Before that a layer with a hard alpha edge gives the same shape.
 */

private const val TURN=(2*PI).toFloat()

/** The drops of one picture, in pixels. Reused from frame to frame. */
internal class Drops {
    val at=FloatArray(3*MOST)
    val tint=FloatArray(3*MOST)
    var n=0
        private set
    fun clear() { n=0 }
    fun add(p:Offset,r:Float,c:Color) {
        if(n>=MOST || r<.35f)return
        at[3*n]=p.x;at[3*n+1]=p.y;at[3*n+2]=r
        tint[3*n]=c.red;tint[3*n+1]=c.green;tint[3*n+2]=c.blue
        n++
    }
    fun colour(i:Int)=Color(tint[3*i],tint[3*i+1],tint[3*i+2])
    fun spot(i:Int)=Offset(at[3*i],at[3*i+1])
    fun radius(i:Int)=at[3*i+2]
    companion object { const val MOST=60 }
}

/** What the drops cling to: the skin of a world at [o] that has [swell] of liquid on it, or a level surface at [top] inside it. */
internal class Shore(val o:Offset,val r:Float,val swell:Float,val tint:Color,val top:Float=Float.NaN,val slope:Float=0f)

/** Tests switch the shader off to see what older phones draw. */
internal object Molten {
    var shader=Build.VERSION.SDK_INT>=33
    /** On the light sky added light would only be white. There it is laid on like thin paint. */
    var paper=false
    val light get()=if(paper)BlendMode.SrcOver else BlendMode.Plus
    /** One set of drops for everything that is drawn: drawing happens on one thread. */
    val drops=Drops()
}

/** How far the field of a drop reaches, in its radii, and the strength that makes the skin. A lone drop is exactly as large as its radius. */
private const val REACH=1.9f
private const val SKIN=.5227f

private const val MOLTEN="""
uniform float3 drop[${Drops.MOST}];
uniform float3 tint[${Drops.MOST}];
uniform float count;
uniform float4 ball;
uniform float3 ballTint;
uniform float4 pool;
uniform float power;

half4 main(float2 p) {
    float f=0.0;
    float2 g=float2(0.0);
    float3 c=float3(0.0);
    for(int i=0;i<${Drops.MOST};i++) {
        if(float(i)>=count)break;
        float2 d=p-drop[i].xy;
        float s=drop[i].z*drop[i].z*3.61;
        float q=dot(d,d);
        if(q<s) {
            float k=1.0-q/s;
            f+=k*k;
            g-=d*(4.0*k/s);
            c+=tint[i]*k*k;
        }
    }
    if(f<=0.002 && ball.w<0.5)return half4(0.0);
    float own=f;
    float show=1.0;
    if(pool.w>0.5) {
        // A level surface: drops rise from it on necks and vanish below it.
        float d=pool.x+pool.y*(p.x-ball.x)-p.y;
        float w=pool.z;
        float k=clamp(1.0-abs(d)/w,0.0,1.0);
        f+=0.46*k*k;
        if(d>0.0)g+=float2(0.0,0.92*k/w);
        c+=ballTint*0.46*k*k;
        show=smoothstep(-0.45*w,0.05*w,d);
    } else if(ball.z>0.0) {
        // The round skin of a world.
        float2 e=p-ball.xy;
        float l=max(length(e),0.001);
        float d=l-ball.z;
        float w=ball.z*(d>0.0 ? 0.20 : 0.12);
        float k=clamp(1.0-abs(d)/w,0.0,1.0);
        f+=ball.w*k*k;
        if(d>0.0)g-=e/l*(2.0*ball.w*k/w);
        c+=ballTint*ball.w*k*k;
        // Over the world itself only what stands out of it is liquid.
        show=max(smoothstep(-0.11,0.0,d/ball.z),smoothstep(0.35,0.75,own));
    }
    float slope=max(length(g),0.0001);
    float edge=clamp((f-$SKIN)/slope+0.5,0.0,1.0)*show;
    if(edge<=0.0)return half4(0.0);
    c/=max(f,0.001);

    // Height and slope of the skin, as on a lens.
    float t=clamp((f-$SKIN)/${1f-SKIN},0.0,1.0);
    float h=sqrt(t*(2.0-t));
    float2 side=-g/slope*sqrt(max(0.0,1.0-h*h));
    float3 n=float3(side,h);
    float3 light=float3(-0.52,-0.62,0.587);
    float3 mid=normalize(light+float3(0.0,0.0,1.0));
    float rim=1.0-h;
    float3 deep=c*c*(0.55+0.45*c);
    float3 pale=mix(c,float3(1.0),0.55);
    // Light goes in at the top left, where the paint looks deep, and gathers at the bottom right before it leaves.
    float along=dot(side,float2(0.64,0.77));
    float3 col=mix(deep,c*1.08,smoothstep(-0.85,0.30,along));
    col=mix(col,deep*1.05,smoothstep(0.45,1.0,rim)*0.45);
    col=mix(col,pale*1.12,smoothstep(0.30,0.92,along)*0.88);
    // A thin line of light where the skin turns away.
    col+=pale*rim*rim*rim*rim*0.42;
    // The lamp itself: a sharp window, a soft sheen around it and a small answer on the far side.
    float glint=max(0.4,dot(n,mid));
    col+=float3(1.0)*(smoothstep(0.955,0.985,glint)*0.92+pow(glint,18.0)*0.20);
    float back=max(0.0,dot(n,normalize(float3(0.50,0.60,0.62))));
    col+=pale*smoothstep(0.985,0.998,back)*0.40;
    float a=edge*power*mix(0.90,1.0,rim);
    return half4(half3(clamp(col,0.0,1.0)*a),half(a));
}
"""

@RequiresApi(33)
private object Lens {
    private val shader by lazy { RuntimeShader(MOLTEN) }
    private val paint=android.graphics.Paint()
    private fun set(name:String,vararg v:Float)=shader.setFloatUniform(name,v)
    fun draw(canvas:android.graphics.Canvas,d:Drops,shore:Shore?,box:Rect,power:Float) {
        shader.setFloatUniform("drop",d.at)
        shader.setFloatUniform("tint",d.tint)
        set("count",d.n.toFloat())
        val level=shore!=null && !shore.top.isNaN()
        val c=shore?.tint ?: Color.White
        // Always as arrays of floats: the renderer of the tests loses everything else.
        set("ball",shore?.o?.x ?: 0f,shore?.o?.y ?: 0f,if(shore==null || level)0f else shore.r,if(shore==null || level)0f else shore.swell)
        set("ballTint",c.red,c.green,c.blue)
        set("pool",if(level)shore!!.top else 0f,shore?.slope ?: 0f,if(level)shore!!.r*.13f else 1f,if(level)1f else 0f)
        set("power",power)
        paint.shader=shader
        canvas.drawRect(box.left,box.top,box.right,box.bottom,paint)
    }
}

/**
 * Draws all drops as one liquid. [glow] is the light they throw around themselves, [power] fades everything.
 */
internal fun DrawScope.molten(d:Drops,shore:Shore?=null,glow:Float=1f,power:Float=1f) {
    val film=shore!=null && shore.top.isNaN() && shore.swell>SKIN
    if((d.n==0 && !film) || power<=.004f)return
    var box=if(film)Rect(shore!!.o,shore.r*1.24f) else Rect(d.spot(0),d.radius(0)*2f)
    for(i in 0 until d.n) {
        val p=d.spot(i);val s=d.radius(i)*2f
        box=Rect(min(box.left,p.x-s),min(box.top,p.y-s),max(box.right,p.x+s),max(box.bottom,p.y+s))
    }
    if(glow>0f)for(i in 0 until d.n) {
        val p=d.spot(i);val s=d.radius(i)*3.4f;val c=d.colour(i)
        drawCircle(Brush.radialGradient(0f to c.copy(.42f*glow*power),.35f to c.copy(.20f*glow*power),.7f to c.copy(.05f*glow*power),1f to c.copy(0f),center=p,radius=s),s,p,blendMode=Molten.light)
    }
    // Only the screen itself can run a shader, a picture drawn in memory cannot.
    if(Molten.shader && Build.VERSION.SDK_INT>=33 && drawContext.canvas.nativeCanvas.isHardwareAccelerated)
        drawIntoCanvas { Lens.draw(it.nativeCanvas,d,shore,box,power) }
    else poured(d,shore,box,power)
}

/** The same shape without a shader: soft drops in a layer whose alpha is then cut off at the skin. */
private fun DrawScope.poured(d:Drops,shore:Shore?,box:Rect,power:Float) {
    val hard=11f
    val cut=ColorMatrix(floatArrayOf(1f,0f,0f,0f,0f, 0f,1f,0f,0f,0f, 0f,0f,1f,0f,0f, 0f,0f,0f,hard,-hard*SKIN*255f+110f))
    fun field(c:Color,k:Float=1f)=Array(9) { i->val q=i/8f;q to c.copy(k*(1f-q*q)*(1f-q*q)) }
    drawIntoCanvas { canvas->
        canvas.saveLayer(box,Paint().apply { alpha=power;colorFilter=ColorFilter.colorMatrix(cut) })
        if(shore!=null && shore.top.isNaN() && shore.swell>0f) {
            val far=shore.r*1.2f
            val c=shore.tint
            drawCircle(Brush.radialGradient(.72f to c.copy(0f),.80f to c.copy(shore.swell*.6f),.834f to c.copy(shore.swell),.87f to c.copy(shore.swell*.61f),.92f to c.copy(shore.swell*.24f),1f to c.copy(0f),center=shore.o,radius=far),far,shore.o)
        }
        for(i in 0 until d.n) {
            val p=d.spot(i);val s=d.radius(i)*REACH
            drawCircle(Brush.radialGradient(*field(d.colour(i)),center=p,radius=s),s,p)
        }
        for(i in 0 until d.n) {
            val p=d.spot(i);val r=d.radius(i);val c=d.colour(i)
            // A drop that has melted into a larger one has no skin of its own.
            var free=1f
            for(j in 0 until d.n)if(j!=i && (d.radius(j)>r || d.radius(j)==r && j<i))
                free=min(free,((d.spot(j)-p).getDistance()/(r+d.radius(j))-.55f)/.4f)
            if(free<=.02f)continue
            // Shade where the light goes in, a gleam where it comes out, and the lamp.
            val low=p+Offset(r*.42f,r*.50f);val high=p-Offset(r*.34f,r*.40f)
            drawCircle(Brush.radialGradient(.45f to Color.Transparent,1f to lerp(c,Color.Black,.6f).copy(.55f*free),center=p,radius=r*1.05f),r*1.05f,p,blendMode=BlendMode.SrcAtop)
            drawCircle(Brush.radialGradient(0f to lerp(c,Color.White,.6f).copy(.85f*free),1f to lerp(c,Color.White,.6f).copy(0f),center=low,radius=r*.7f),r*.7f,low,blendMode=BlendMode.SrcAtop)
            drawCircle(Brush.radialGradient(.35f to Color.White.copy(.95f*free),1f to Color.White.copy(0f),center=high,radius=r*.30f),r*.30f,high,blendMode=BlendMode.SrcAtop)
        }
        canvas.restore()
    }
}

/** A paint that is bright enough to be light: the dark relatives of a colour are lifted, the pale ones stay. */
internal fun lucid(c:Color):Color {
    val top=max(c.red,max(c.green,c.blue)).coerceAtLeast(.01f)
    val lift=if(top<.92f).92f/top else 1f
    return Color(min(1f,c.red*lift),min(1f,c.green*lift),min(1f,c.blue*lift))
}

/** Paint number [i] as light. The palest relative of a colour would look like milk among the others, so it takes some of their colour. */
internal fun vivid(colors:List<Color>,i:Int)=(i%colors.size).let { k->lucid(if(colors===spectrum || k!=4)colors[k] else lerp(colors[4],colors[1],.55f)) }

// ---- What is thrown up ----------------------------------------------------------------------

private class Drip(var x:Float,var y:Float,var vx:Float,var vy:Float,var size:Float,val color:Int,var next:Drip?) { var age=0f;var sunk=0f }
private class Fleck(val a:Float,val reach:Float,val size:Float,val color:Int,val span:Float,val swirl:Float) { var age=0f }
private class Touch(val x:Float,val y:Float,val size:Float,val color:Int) { var age=0f }

/**
 * Liquid that leaves a world and comes back to it. Drops hang together in strands that stretch, neck and tear. All
 * lengths are shares of the radius of the world, y points down.
 */
internal class Spray {
    private val drips=ArrayList<Drip>()
    private val flecks=ArrayList<Fleck>()
    private val touches=ArrayList<Touch>()
    private val rnd=Random(11)
    /** Drops fall to the centre of a full world, or down onto the level surface of one that is still filling. */
    private var round=false
    /** The skin of liquid on a full world, 0 to 1. */
    private var film=0f
    private var filmTo=0f
    /** Where the level surface stands. */
    var crest=0f
    /** How many drops have fallen back so far. Each can be felt. */
    var landed=0
        private set
    val idle get()=drips.isEmpty() && flecks.isEmpty() && touches.isEmpty() && film<.004f && filmTo<=0f

    /** Something fell into the level surface at [x], [y]: a crown of strands and one column in the middle that follows. */
    fun crown(x:Float,y:Float,power:Float,colours:Int) {
        if(drips.size>24)return
        round=false
        crest=y
        for(i in 0 until 5) {
            val lean=(i-2)*.40f+(rnd.nextFloat()-.5f)*.16f
            val tall=(if(i==2)1.16f else .82f+.22f*rnd.nextFloat())*(.72f+.42f*power)
            var next:Drip?=null
            val c=rnd.nextInt(colours)
            for(k in 0..3) {
                val v=(.55f+.45f*k/3f)*tall*1.5f
                val d=Drip(x+lean*.16f,y+.05f-.02f*k,sin(lean)*v*.8f,-cos(lean)*v,(if(k==3).050f else .058f-.008f*k)*(.8f+.4f*power),c+(if(k>1)1 else 0),next)
                drips+=d;next=d
            }
        }
        repeat(10) { flecks+=Fleck((rnd.nextFloat()-.5f)*2f-PI.toFloat()/2,.35f+.5f*rnd.nextFloat(),.008f+.008f*rnd.nextFloat(),rnd.nextInt(colours),.7f+.5f*rnd.nextFloat(),0f) }
        origin=Offset(x,y)
    }
    private var origin=Offset.Zero

    /** Nothing grey is left: the skin of the world swells and rises in long tongues that tear into drops, float and fall home. */
    fun erupt(colours:Int) {
        drips.clear()
        round=true
        origin=Offset.Zero
        filmTo=1f
        val arms=11
        val begin=rnd.nextFloat()*TURN
        for(i in 0 until arms) {
            val a=begin+(i+(rnd.nextFloat()-.5f)*.55f)*TURN/arms
            val tall=if(i%3==0)1.12f+.22f*rnd.nextFloat() else .62f+.34f*rnd.nextFloat()
            val thick=.62f+.72f*rnd.nextFloat()
            // Nearly all bend the same way, so the whole crown seems to turn. No two do it alike.
            val curl=(.10f+.85f*rnd.nextFloat())*(if(i%5==4)-.6f else 1f)
            val c=rnd.nextInt(colours)
            var next:Drip?=null
            for(k in 0..3) {
                val v=(.42f+.58f*k/3f)*tall*2.7f
                val turn=curl*(k/3f).let { it*it }+.10f
                val from=.95f-.035f*(3-k)
                drips+=Drip(cos(a)*from,sin(a)*from,cos(a)*v-sin(a)*turn,sin(a)*v+cos(a)*turn,(if(k==3).060f+.034f*rnd.nextFloat() else .100f-.020f*k+.014f*rnd.nextFloat())*thick,c+(if(k>=2)1 else 0),next).also { next=it }
            }
        }
        repeat(64) { flecks+=Fleck(rnd.nextFloat()*TURN,.5f+1.15f*rnd.nextFloat(),.007f+.011f*rnd.nextFloat(),rnd.nextInt(colours),1.1f+1.5f*rnd.nextFloat(),.15f+.3f*rnd.nextFloat()) }
    }

    fun advance(dt:Float) {
        film+=(filmTo-film)*min(1f,dt*(if(filmTo>film)11f else 1.7f))
        if(filmTo>0f && film>.93f)filmTo=0f
        for(d in drips) {
            d.age+=dt
            val l=sqrt(d.x*d.x+d.y*d.y).coerceAtLeast(.01f)
            if(round) { d.vx-=d.x/l*1.30f*dt;d.vy-=d.y/l*1.30f*dt } else d.vy+=2.3f*dt
            val drag=1f-(if(round)1.55f else .5f)*dt
            d.vx*=drag;d.vy*=drag
            // The skin pulls a strand together until it is too thin: then it tears for good.
            d.next?.let { o->
                val dx=o.x-d.x;val dy=o.y-d.y
                val far=sqrt(dx*dx+dy*dy)
                if(far>(d.size+o.size)*2.6f || o.sunk>0f)d.next=null
                else if(far>.001f) {
                    val pull=(far-(d.size+o.size)*.75f)*9f*dt/far
                    d.vx+=dx*pull;d.vy+=dy*pull;o.vx-=dx*pull;o.vy-=dy*pull
                }
            }
        }
        val each=drips.iterator()
        while(each.hasNext()) {
            val d=each.next()
            d.x+=d.vx*dt;d.y+=d.vy*dt
            val home=if(round)d.x*d.x+d.y*d.y<.94f*.94f && d.x*d.vx+d.y*d.vy<0f else d.y>crest+.02f && d.vy>0f
            if(home && d.sunk==0f && d.age>.25f) {
                d.sunk=.001f
                landed++
                touches+=Touch(d.x,if(round)d.y else crest,d.size,d.color)
                if(round)film=min(1f,film+.05f)
            }
            if(d.sunk>0f){ d.sunk+=dt*5f;if(d.sunk>=1f)each.remove() }
        }
        flecks.removeAll { it.age+=dt;it.age>=it.span }
        touches.removeAll { it.age+=dt;it.age>=.8f }
    }

    fun DrawScope.spray(o:Offset,r:Float,colors:List<Color>,t:Float) {
        if(idle)return
        // Where a drop has come home, light spreads for a moment.
        for(c in touches) {
            val k=1f-c.age/.8f
            val p=o+Offset(c.x,c.y)*r
            val s=r*(c.size*3f+.34f*(1f-k*k))
            val tone=lerp(lucid(colors[c.color%colors.size]),Color.White,.12f)
            drawCircle(Brush.radialGradient(0f to tone.copy(.26f*k*k),.5f to tone.copy(.09f*k*k),1f to tone.copy(0f),center=p,radius=s),s,p,blendMode=Molten.light)
        }
        // The finest of it is only light.
        for(f in flecks) {
            val q=f.age/f.span
            fun spot(x:Float):Offset {
                val go=f.reach*(1f-exp(-3.4f*x))
                val a=f.a+f.swirl*x
                return if(round)o+Offset(cos(a),sin(a))*(r*(1f+go*(1f-.35f*q))) else o+(origin+Offset(cos(a),sin(a))*go+Offset(0f,.9f*x*x))*r
            }
            val fade=(1f-q)*(1f-q)*(.65f+.35f*sin(t*19f+f.a*40f))
            val c=lerp(lucid(colors[f.color%colors.size]),Color.White,.25f)
            val p=spot(f.age);val tail=spot((f.age-.09f*(1f-q)).coerceAtLeast(0f))
            drawLine(c.copy(.22f*fade),tail,p,f.size*r*3.2f,StrokeCap.Round,blendMode=Molten.light)
            drawLine(c.copy(fade),tail,p,f.size*r*.8f,StrokeCap.Round,blendMode=Molten.light)
        }
        val set=Molten.drops
        set.clear()
        for(d in drips) {
            val swell=min(1f,d.age*9f)*(1f-d.sunk)
            // A free drop trembles until it has found its shape.
            val quiver=1f+.10f*sin(d.age*17f+d.color)*exp(-1.1f*d.age)
            set.add(o+Offset(d.x,d.y)*r,d.size*r*swell*quiver,vivid(colors,d.color))
        }
        val skin=lucid(colors[1%colors.size])
        molten(set,if(round)Shore(o,r,.44f+.46f*film,skin).takeIf { drips.isNotEmpty() || film>.02f } else Shore(o,r,0f,skin,o.y+r*crest))
    }
}
