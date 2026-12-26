package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * Fluid shapes beyond the rounded buttons: big liquid arrows, small liquid badges in the heads-up display, and the
 * bubble. A bubble grows out of the element that was tapped: a module, an item in the shop, a badge. The element's own
 * outline melts into a round drop that swells to a small window with text and keys, and on closing it contracts back
 * into the element with a short springy wobble.
 */

private const val SAMPLES=144

/** A closed outline sampled at even steps along its length, clockwise on screen. */
internal class Outline(val x:FloatArray,val y:FloatArray) { val n get()=x.size }

internal fun sampleOutline(path:Path,n:Int=SAMPLES,smoothing:Int=0):Outline {
    val m=PathMeasure()
    m.setPath(path,false)
    val length=m.length
    var x=FloatArray(n)
    var y=FloatArray(n)
    for(i in 0 until n) { val p=m.getPosition(length*i/n);x[i]=p.x;y[i]=p.y }
    // A few passes of neighbour averaging round sharp corners into soft ones, as on a drop of liquid.
    repeat(smoothing) {
        val nx=FloatArray(n);val ny=FloatArray(n)
        for(i in 0 until n) {
            val a=(i-1+n)%n;val b=(i+1)%n
            nx[i]=(x[a]+2*x[i]+x[b])/4f;ny[i]=(y[a]+2*y[i]+y[b])/4f
        }
        x=nx;y=ny
    }
    return Outline(x,y)
}

/** A rounded rectangle clockwise from the end of its top left corner, like the outlines of the media. */
internal fun roundedPath(w:Float,h:Float,corner:Float):Path=Path().apply {
    val r=min(corner,min(w,h)/2f)
    moveTo(r,0f);lineTo(w-r,0f);arcTo(Rect(w-2*r,0f,w,2*r),-90f,90f,false)
    lineTo(w,h-r);arcTo(Rect(w-2*r,h-2*r,w,h),0f,90f,false)
    lineTo(r,h);arcTo(Rect(0f,h-2*r,2*r,h),90f,90f,false)
    lineTo(0f,r);arcTo(Rect(0f,0f,2*r,2*r),180f,90f,false)
    close()
}

/**
 * Builds a soft skin through the points, each pushed along its outward normal by [push]: the same three slow waves as
 * the buttons, plus whatever the caller adds. Curves run through the midpoints, so no corner is ever sharp.
 */
internal fun Path.skin(x:FloatArray,y:FloatArray,pts:FloatArray,push:(Int,Float)->Float) {
    val n=x.size
    for(i in 0 until n) {
        val a=(i-1+n)%n;val b=(i+1)%n
        var tx=x[b]-x[a];var ty=y[b]-y[a]
        val len=sqrt(tx*tx+ty*ty).coerceAtLeast(1e-3f)
        tx/=len;ty/=len
        val u=(2*PI*i/n).toFloat()
        val d=push(i,u)
        pts[2*i]=x[i]+ty*d
        pts[2*i+1]=y[i]-tx*d
    }
    rewind()
    moveTo((pts[2*n-2]+pts[0])/2,(pts[2*n-1]+pts[1])/2)
    for(i in 0 until n) {
        val j=(i+1)%n
        quadraticTo(pts[2*i],pts[2*i+1],(pts[2*i]+pts[2*j])/2,(pts[2*i+1]+pts[2*j+1])/2)
    }
    close()
}

private fun breathe(u:Float,t:Float,seed:Int)=.55f*sin(3*u+t*1.05f+seed*.7f)+.3f*sin(5*u-t*.83f+seed*1.3f)+.15f*sin(8*u+t*1.61f)
internal fun smoothstep(a:Float,b:Float,x:Float):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*(3-2*k) }

/** The glow, gas and rim of a nebula around any closed [path]. */
internal fun DrawScope.fluidBody(path:Path,colors:List<Color>,t:Float,energy:Float,veil:Float,seed:Int,liquid:Liquid?,core:Boolean,glow:Boolean=true,gas:Gas=Gas()) {
    if(glow)for((width,alpha) in listOf(14f to .05f,7f to .08f,3f to .12f))drawPath(path,colors[0].copy(alpha*energy),style=Stroke(width.dp.toPx()))
    clouds(path,colors,t,energy,veil,seed,liquid,core,gas)
    val rim=androidx.compose.ui.graphics.Brush.linearGradient(listOf(colors[0].copy(.95f*energy),colors[1].copy(.5f*energy),colors[2].copy(.9f*energy),colors[3].copy(.45f*energy)),
        Offset(size.width*(.5f+.5f*sin(t*.3f)),0f),Offset(size.width*(.5f-.5f*sin(t*.3f)),size.height))
    drawPath(path,rim,style=Stroke(1.4.dp.toPx()))
}

// ---- Arrows ----------------------------------------------------------------------------------

/** A thick arrow pointing right (or left), clockwise, inside [w] × [h]. */
private fun arrowPath(w:Float,h:Float,forward:Boolean):Path {
    val m=.08f*w
    val cy=h/2
    val half=.15f*h
    val neck=.5f*w
    val pts=listOf(m+.04f*w to cy-half,neck to cy-half,neck to .14f*h,w-m to cy,neck to .86f*h,neck to cy+half,m+.04f*w to cy+half)
    val ordered=if(forward)pts else pts.map { (x,y)->w-x to y }.reversed()
    return Path().apply {
        moveTo(ordered[0].first,ordered[0].second)
        for(p in ordered.drop(1))lineTo(p.first,p.second)
        close()
    }
}

/**
 * A big arrow made of liquid: the edge breathes, gas drifts through it in the colours of [tint], a finger draws the
 * skin towards it and a tap makes it wobble. No circle around it, the arrow itself is the key.
 */
@Composable fun FluidArrow(forward:Boolean,tint:Color,desc:String,modifier:Modifier=Modifier,extent:Dp=60.dp,click:()->Unit) {
    // Keep a narrow hue range while letting the gas and rim flow into the new destination.
    val calm=LocalCalm.current
    val destination=remember(tint) {
        val shades=mediumColors(tint)
        listOf(tint,lerp(shades[1],Color.White,.14f),lerp(shades[2],Color.Black,.16f),lerp(tint,shades[3],.38f))
    }
    val tones=destination.map { shade->
        animateColorAsState(shade,if(calm)snap() else spring(.86f,310f),label="Pfeilfarbe")
    }
    val colors=remember(tones) { androidx.compose.runtime.derivedStateOf { tones.map { it.value } } }
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val slosh=rememberSlosh(pressed,calm)
    val liquid=rememberLiquid()
    val clock=LocalNebula.current
    val fx=LocalSound.current
    val seed=if(forward)17 else 53
    val cache=remember { arrayOfNulls<Any>(2) }
    val path=remember { Path() }
    val gas=remember { Gas() }
    val pts=remember { FloatArray(2*SAMPLES) }
    Box(modifier.size(extent).springy(source).jelly(liquid).graphicsLayer {
        translationX=(if(forward)1f else -1f)*size.width*.09f*liquid.wobble.value
    }
        .clickable(source,null,role=Role.Button) { fx.cue(if(forward)Cue.PAGE_NEXT else Cue.PAGE_BACK);click() }
        .clearAndSetSemantics { contentDescription=desc;role=Role.Button }
        .liquidTouch(liquid)
        .drawBehind {
            if(cache[0]!=size)cache[1]=sampleOutline(arrowPath(size.width,size.height,forward),SAMPLES,10).also { cache[0]=size }
            val o=cache[1] as Outline
            val t=clock.value+seed*.37f
            val amp=1.3.dp.toPx()*(1f+1.8f*abs(slosh.value))
            val reach=size.height*.4f
            val swell=liquid.touch.value*3.5.dp.toPx()
            val ripple=abs(liquid.wobble.value)*2.4.dp.toPx()
            path.skin(o.x,o.y,pts) { i,u->
                var d=amp*breathe(u,t,seed)
                if(swell!=0f) { val dx=o.x[i]-liquid.at.x;val dy=o.y[i]-liquid.at.y;d+=swell*exp(-(dx*dx+dy*dy)/(2f*reach*reach)) }
                if(ripple!=0f)d+=ripple*sin(7*u-t*3.1f)
                d
            }
            val shades=colors.value
            fluidBody(path,shades,t,1f,.1f,seed,liquid,core=false,gas=gas)
            // Preserve a coloured centre even in front of pale metal or a bright nebula.
            drawPath(path,shades[0].copy(alpha=.18f))
        })
}

// ---- Badges ----------------------------------------------------------------------------------

/**
 * A small liquid badge for the heads-up display. Its colours stay close to [tint] (hearts red, Funken golden), it
 * answers a finger like every button and opens its bubble on a tap.
 */
@Composable fun FluidBadge(tint:Color,desc:String,modifier:Modifier=Modifier,seed:Int=seedOf(desc),click:(()->Unit)?=null,content:@Composable RowScope.()->Unit) {
    val colors=remember(tint) { mediumColors(tint) }
    val liquid=rememberLiquid()
    val source=remember { MutableInteractionSource() }
    Row(modifier.springy(source).jelly(liquid,.8f)
        .then(if(click!=null)Modifier.clickable(source,null,role=Role.Button,onClick=click) else Modifier)
        .semantics(mergeDescendants=true) { contentDescription=desc }
        .liquidTouch(liquid,click!=null)
        .nebula(colors,true,.8f,veil=.18f,amp=1.3.dp,corner=15.dp,glow=true,seed=seed,liquid=liquid)
        .padding(horizontal=9.dp,vertical=5.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp),content=content)
}

// ---- Bubbles ---------------------------------------------------------------------------------

/** What a bubble shows and where it grows from. Positions are window pixels. */
class BubbleSpec(val key:String,val origin:Rect,val outline:(Size,Density)->Path,val colors:List<Color>,
    val ghost:(@Composable ()->Unit)?,val title:String,
    /** Drawn on the liquid behind the text and cut off at its edge; the argument is how far the bubble has opened. */
    val backdrop:(DrawScope.(Float)->Unit)?=null,
    val content:@Composable ColumnScope.(close:()->Unit)->Unit)

/** The one bubble that may be open at a time. */
@Stable class Bubbles {
    var spec by mutableStateOf<BubbleSpec?>(null)
        private set
    var closing by mutableStateOf(false)
        private set
    /** How far the bubble has grown: 0 is the element, 1 the open window. */
    internal var growth by mutableStateOf(Animatable(0f))
        private set
    /** The place of the open window in window pixels, once it is measured. */
    var window by mutableStateOf(Rect.Zero)
        internal set
    fun show(s:BubbleSpec) { if(spec==null) { spec=s;closing=false } }
    fun close() { if(spec!=null)closing=true }
    /** Ends the bubble at once, wherever it is. The next one starts small again. */
    internal fun gone() { spec=null;closing=false;growth=Animatable(0f) }
}
val LocalBubbles=staticCompositionLocalOf<Bubbles?> { null }

/** Where an element sits on screen, so its bubble can grow out of it. */
@Stable class Anchor { var bounds by mutableStateOf(Rect.Zero) }
@Composable fun rememberAnchor()=remember { Anchor() }

/** Records the element's place and hides it while its bubble is out: it looks as if the element itself transforms. */
fun Modifier.anchor(a:Anchor,key:String):Modifier=composed {
    val bubbles=LocalBubbles.current
    // The full outline, also where a list cuts the element off: the bubble has to land exactly on it.
    onGloballyPositioned { a.bounds=Rect(it.localToWindow(Offset.Zero),it.localToWindow(Offset(it.size.width.toFloat(),it.size.height.toFloat()))) }
        .graphicsLayer {
            val open=bubbles?.spec?.takeIf { it.key==key }
            // Without a ghost to ride along, the element itself fades back in while the drop closes over it.
            alpha=if(open==null)1f else if(open.ghost!=null)0f else 1f-smoothstep(.02f,.3f,bubbles.growth.value)
        }
}

/** Opens a bubble from a rounded element such as a button or badge. */
fun Bubbles.fromRounded(key:String,a:Anchor,colors:List<Color>,corner:Dp,title:String,ghost:(@Composable ()->Unit)?,
    content:@Composable ColumnScope.(close:()->Unit)->Unit) {
    show(BubbleSpec(key,a.bounds,{ s,d-> roundedPath(s.width,s.height,with(d) { corner.toPx() }) },colors,ghost,title,content=content))
}

/**
 * Lays the app out with room for a bubble above everything. A sheet is a window of its own and needs its own layer;
 * there the layer is only as large as the content, with [fill] off.
 */
@Composable fun BubbleLayer(fill:Boolean=true,content:@Composable ()->Unit) {
    val bubbles=remember { Bubbles() }
    androidx.compose.runtime.CompositionLocalProvider(LocalBubbles provides bubbles) {
        Box(if(fill)Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
            content()
            bubbles.spec?.let { s-> key(s) { Box(Modifier.matchParentSize()) { BubbleStage(bubbles,s) } } }
        }
    }
}

/** The rim leads on the horizontal axis and catches up vertically. Bound recoil in
 * the local size of each endpoint, so a tiny badge never flips or drifts off screen. */
internal fun bubbleBounds(a:Rect,b:Rect,k:Float):Rect {
    if(k==0f)return a
    if(k==1f)return b
    if(k<0f || k>1f) {
        val end=if(k<0f)a else b
        val delta=if(k<0f)k else k-1f
        val amount=delta/(1f+abs(delta)*if(k<0f)9f else 22f)
        val dx=end.width*amount*.52f
        val dy=end.height*amount*.72f
        return Rect(end.left-dx,end.top-dy,end.right+dx,end.bottom+dy)
    }
    val wave=.115f*k*(1f-k)
    val x=k+wave
    val y=k-wave
    return Rect(a.left+(b.left-a.left)*x,a.top+(b.top-a.top)*y,
        a.right+(b.right-a.right)*x,a.bottom+(b.bottom-a.bottom)*y)
}

@Composable private fun BubbleStage(b:Bubbles,spec:BubbleSpec) {
    val calm=LocalCalm.current
    val density=LocalDensity.current
    val fx=LocalSound.current
    val clock=LocalNebula.current
    val p=remember { b.growth }
    var layer by remember { mutableStateOf<Offset?>(null) }
    var contentHeight by remember { mutableIntStateOf(0) }
    BackHandler(!b.closing) { b.close() }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { layer=it.positionInWindow() }) {
        val at=layer
        val W=constraints.maxWidth.toFloat()
        val H=constraints.maxHeight.toFloat()
        val insets=WindowInsets.safeDrawing
        val top=insets.getTop(density)+with(density) { 16.dp.toPx() }
        val bottom=H-insets.getBottom(density)-with(density) { 16.dp.toPx() }
        val width=min(W-with(density) { 32.dp.toPx() },with(density) { 420.dp.toPx() })
        val origin=if(at==null)spec.origin else spec.origin.translate(-at)
        val target=if(contentHeight<=0)null else {
            val h=contentHeight.toFloat().coerceAtMost(bottom-top)
            val y=(origin.center.y-h/2).coerceIn(top,(bottom-h).coerceAtLeast(top))
            Rect((W-width)/2,y,(W+width)/2,y+h)
        }
        LaunchedEffect(target!=null,b.closing,calm) {
            if(target==null)return@LaunchedEffect
            if(!b.closing) {
                fx.cue(Cue.OPEN)
                p.snapTo(if(calm)1f else 0f)
                if(!calm) p.animateTo(1f,spring(.73f,210f,visibilityThreshold=.001f))
            } else {
                fx.cue(Cue.CLOSE,haptic=false)
                // A soft tick in the hand when the drop is back in its place, not when the finger lets go.
                var home=false
                if(calm){ p.snapTo(0f);fx.notch(.3f) } else p.animateTo(0f,spring(.74f,330f,visibilityThreshold=.002f)) {
                    if(!home && value<=.04f){ home=true;fx.notch(.3f) }
                }
                b.gone()
            }
        }
        androidx.compose.runtime.SideEffect { if(target!=null && at!=null)b.window=target.translate(at) }
        // The rest of the screen dims; a tap outside the bubble closes it.
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(.55f*p.value.coerceIn(0f,1f))) }
            .pointerInput(Unit) { detectTapGestures { b.close() } })
        if(target!=null) {
            // Sample each endpoint once. Only the interpolated points change during a frame.
            val goal=remember(target.size,density) {
                sampleOutline(roundedPath(target.width,target.height,with(density) { 28.dp.toPx() }))
            }
            val source=remember(origin.size,goal) {
                val w=origin.width.coerceAtLeast(1f);val h=origin.height.coerceAtLeast(1f)
                val o=sampleOutline(spec.outline(Size(w,h),density))
                // Shift the start so the first point of the element meets the first point of the bubble.
                val gx=goal.x[0]/target.width;val gy=goal.y[0]/target.height
                var best=0;var dist=Float.MAX_VALUE
                for(i in 0 until o.n) { val dx=o.x[i]/w-gx;val dy=o.y[i]/h-gy;val d=dx*dx+dy*dy;if(d<dist){ dist=d;best=i } }
                Outline(FloatArray(o.n) { o.x[(it+best)%o.n]/w },FloatArray(o.n) { o.y[(it+best)%o.n]/h })
            }
            val path=remember { Path() }
            val gas=remember { Gas() }
            val pts=remember { FloatArray(2*SAMPLES) }
            val mx=remember { FloatArray(SAMPLES) }
            val my=remember { FloatArray(SAMPLES) }
            val seed=seedOf(spec.key)
            // Keep the layout fixed. Drawing in the moving rectangle also keeps subpixel motion.
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha=smoothstep(0f,.18f,p.value)
            }.drawBehind {
                val k=p.value
                val r=bubbleBounds(origin,target,k)
                if(r.width<1f || r.height<1f)return@drawBehind
                val s=smoothstep(0f,.85f,k)
                val sx=r.width/target.width
                val sy=r.height/target.height
                for(i in 0 until SAMPLES) {
                    mx[i]=source.x[i]*r.width*(1f-s)+goal.x[i]*sx*s
                    my[i]=source.y[i]*r.height*(1f-s)+goal.y[i]*sy*s
                }
                val t=clock.value+seed*.37f
                val transit=sin(PI.toFloat()*k.coerceIn(0f,1f))
                val amp=(1.4f+3.1f*transit).dp.toPx()
                val ripple=transit*2.6.dp.toPx()
                path.skin(mx,my,pts) { _,u-> amp*breathe(u,t+transit*.4f,seed)+ripple*sin(2*u-4f*k) }
                inset(r.left,r.top,size.width-r.right,size.height-r.bottom) {
                    fluidBody(path,spec.colors,t,.88f,.5f*s,seed,null,core=true,gas=gas)
                    spec.backdrop?.let { draw-> clipPath(path) { draw(smoothstep(.6f,1f,k)) } }
                }
            })
            // The element itself rides along at first and melts into the drop.
            spec.ghost?.let { ghost->
                val ow=max(1,origin.width.roundToInt());val oh=max(1,origin.height.roundToInt())
                // The layer spans the screen and the drawing is scaled inside it: a layer of the element's own size would
                // cut the glass at its old edges while it is still larger.
                Box(Modifier.fillMaxSize().graphicsLayer { alpha=1f-smoothstep(.06f,.34f,p.value) }.drawWithContent {
                    val r=bubbleBounds(origin,target,p.value)
                    withTransform({ translate(r.left,r.top);scale(r.width/ow,r.height/oh,Offset.Zero) }) {
                        this@drawWithContent.drawContent()
                    }
                }.layout { m,c->
                    val pl=m.measure(Constraints.fixed(ow,oh))
                    layout(c.maxWidth,c.maxHeight) { pl.place(0,0) }
                }.clearAndSetSemantics {}) { ghost() }
            }
        }
        // The window's text and keys. Measured first, then faded in once the drop has grown.
        Box(Modifier.layout { m,c->
            val pl=m.measure(Constraints(minWidth=width.roundToInt(),maxWidth=width.roundToInt(),maxHeight=(bottom-top).roundToInt().coerceAtLeast(1)))
            if(pl.height!=contentHeight)contentHeight=pl.height
            val r=target
            layout(c.maxWidth,c.maxHeight) { pl.place(((W-width)/2).roundToInt(),(r?.top ?: top).roundToInt()) }
        }.graphicsLayer {
            val k=p.value
            alpha=if(target==null)0f else smoothstep(.8f,1f,k)
            // Fade on the moving surface, including when a tap reverses the opening.
            if(target!=null) {
                val r=bubbleBounds(origin,target,k)
                val fit=min(r.width/target.width,r.height/target.height).coerceIn(0f,1f)
                val sc=fit+.35f*(k-1f).coerceIn(0f,.05f)
                scaleX=sc;scaleY=sc
                translationX=r.center.x-target.center.x
                translationY=r.center.y-target.center.y
            }
        }.pointerInput(Unit) { detectTapGestures { } }.semantics { paneTitle=spec.title }) {
            Column(Modifier.fillMaxWidth().padding(start=20.dp,end=14.dp,top=14.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top=6.dp)) { BubbleTitle(spec.title) }
                    CloseDrop(spec.colors) { b.close() }
                }
                Column(Modifier.padding(end=6.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) { spec.content(this) { b.close() } }
            }
        }
    }
}

@Composable private fun BubbleTitle(s:String) {
    Text(s,color=NebulaInk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=22.sp,lineHeight=26.sp,
        style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
}

/** The small round close key in the corner of a bubble: a drop with an ×. */
@Composable private fun CloseDrop(colors:List<Color>,click:()->Unit) {
    val muted=remember(colors) { colors.map { lerp(it,Color(0xff8a90a6),.45f) } }
    NebulaKey(true,muted,Modifier.size(44.dp),energy=.6f,veil=.2f,corner=22.dp,amp=1.4.dp,glow=false,seed=71,minHeight=44.dp,
        pad=androidx.compose.foundation.layout.PaddingValues(0.dp),
        semantics={ contentDescription="Schließen";role=Role.Button },onClick=click) { ink->
        Glyph(6,ink,Modifier.size(16.dp))
    }
}

/** Text on a bubble: light letters with the soft nebula shadow. */
@Composable fun BubbleText(s:String,size:Int=15,color:Color=NebulaInk,weight:FontWeight=FontWeight.Normal) {
    Text(s,color=color,fontSize=size.sp,lineHeight=(size+6).sp,fontWeight=weight,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
}

// ---- Scrambled text --------------------------------------------------------------------------

private const val NOISE="#%&*+=?<>/\\|[]{}~^@$0123456789ABCDEFXYZ"

/**
 * Text that dissolves into random signs and settles as other text: each letter flickers through a few random
 * characters before it lands, from left to right. Shows [main], and [alt] for a few seconds after each tap.
 */
@Composable fun ScrambleSwap(main:String,alt:String,modifier:Modifier=Modifier,hold:Long=4200,content:@Composable (String,Boolean)->Unit) {
    var showing by remember(main,alt) { mutableStateOf(false) }
    var shown by remember(main) { mutableStateOf(main) }
    var trigger by remember { mutableIntStateOf(0) }
    val calm=LocalCalm.current
    suspend fun morph(from:String,to:String) {
        if(calm){ shown=to;return }
        val n=max(from.length,to.length)
        val r=Random(n*31+to.hashCode())
        val frames=18
        for(f in 1..frames) {
            val settled=(n*f/frames.toFloat()).toInt()
            shown=buildString {
                for(i in 0 until n) {
                    if(i<settled) { to.getOrNull(i)?.let { append(it) };continue }
                    val c=to.getOrNull(i) ?: from.getOrNull(i) ?: continue
                    append(if(c==' ')' ' else NOISE[r.nextInt(NOISE.length)])
                }
            }
            delay(34)
        }
        shown=to
    }
    LaunchedEffect(trigger) {
        if(trigger==0)return@LaunchedEffect
        showing=true
        morph(main,alt)
        delay(hold)
        morph(alt,main)
        showing=false
    }
    Box(modifier.clickable(enabled=alt.isNotBlank() && !showing,onClickLabel="Namensherkunft zeigen") { trigger++ }) { content(shown,showing) }
}

// ---- Rewards ---------------------------------------------------------------------------------

private val successLights=listOf(Color(0xff60efb2),Color(0xff21bf91),Color(0xff92f8db),Color(0xff269b87))
private val retryLights=listOf(Color(0xffff8094),Color(0xffdf536b),Color(0xffffb29e),Color(0xffc9486d))

/** One accessible surface for an answer or a final result, laid out above its matching button. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable internal fun GameBubble(title:String,detail:String,positive:Boolean,pilot:Pilot,mood:Mood,
    action:String,modifier:Modifier=Modifier,rewards:List<String> = emptyList(),enabled:Boolean=true,advance:()->Unit) {
    val calm=LocalCalm.current
    val screen=androidx.compose.ui.platform.LocalConfiguration.current
    val tight=screen.screenHeightDp<720 || screen.screenWidthDp<360 || LocalDensity.current.fontScale>1.2f
    val grow=remember(calm) { Animatable(if(calm)1f else 0f) }
    val chips=remember(rewards,calm) { rewards.map { Animatable(if(calm)1f else 0f) } }
    LaunchedEffect(grow) {
        if(!calm)grow.animateTo(1f,spring(.69f,230f))
    }
    LaunchedEffect(chips) {
        if(calm)return@LaunchedEffect
        delay(190)
        for(c in chips)c.animateTo(1f,spring(.8f,440f))
    }
    val liquid=rememberLiquid()
    val source=remember { MutableInteractionSource() }
    val colors=if(positive)successLights else retryLights
    Row(modifier.fillMaxWidth().graphicsLayer {
            val g=grow.value
            scaleX=.93f+.07f*g;scaleY=.78f+.22f*g;alpha=g.coerceIn(0f,1f)
            transformOrigin=TransformOrigin(.5f,1f)
        }.jelly(liquid,.45f)
        .clickable(source,null,enabled=enabled,role=Role.Button,onClickLabel=action,onClick=advance)
        .clearAndSetSemantics {
            contentDescription=(listOf(title,detail)+rewards).joinToString(" ")
            liveRegion=LiveRegionMode.Polite
        }
        .liquidTouch(liquid,enabled)
        .nebula(colors,true,1f,veil=.12f,amp=2.4.dp,corner=28.dp,glow=true,seed=37,liquid=liquid)
        .padding(horizontal=if(tight)12.dp else 16.dp,vertical=if(tight)10.dp else 14.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(tight)8.dp else 12.dp)) {
        Mascot(pilot,Modifier.size(if(tight)44.dp else 60.dp),mood=mood)
        Column(Modifier.weight(1f).heightIn(max=(screen.screenHeightDp*.26f).dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,color=NebulaInk,fontFamily=Display,fontWeight=FontWeight.Bold,
                fontSize=if(tight)18.sp else 22.sp,lineHeight=if(tight)21.sp else 25.sp,
                style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
            Text(detail,color=NebulaInk.copy(.94f),fontSize=if(tight)13.sp else 14.sp,lineHeight=if(tight)16.sp else 18.sp,
                style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
            if(rewards.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),
                verticalArrangement=Arrangement.spacedBy(4.dp),modifier=Modifier.padding(top=3.dp)) {
                rewards.forEachIndexed { i,r->
                    val c=chips[i]
                    Text(r,Modifier.graphicsLayer { val v=c.value;scaleX=.7f+.3f*v;scaleY=scaleX;alpha=v.coerceIn(0f,1f) }
                        .nebula(mediumColors(if(r.contains("Funken"))Color(0xffffc84a) else if(r.contains("Leben"))Color(0xffff6f86) else Color(0xff8fd3ff)),
                            true,.9f,veil=.2f,amp=1.dp,corner=12.dp,glow=false,seed=i*11+5)
                        .padding(horizontal=9.dp,vertical=4.dp),
                        color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=13.sp,lineHeight=16.sp,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
                }
            }
        }
        Glyph(3,NebulaInk.copy(.84f),Modifier.size(if(tight)15.dp else 19.dp))
    }
}

/** A short cheer for a solved game, never the same twice in a row. */
internal fun cheer(seed:Int,perfect:Boolean):String {
    val pool=if(perfect)listOf("Fehlerfrei!","Perfekt!","Makellos!") else listOf("Geschafft!","Gelöst!","Stark!")
    return pool[seed.mod(pool.size)]
}

/**
 * A liquid badge that opens a bubble with its explanation. The bubble grows out of the badge and shrinks back into
 * it; while it is open the badge itself is hidden, so it looks as if the badge transforms.
 */
@Composable fun InfoBadge(key:String,tint:Color,desc:String,title:String,modifier:Modifier=Modifier,
    info:@Composable ColumnScope.(close:()->Unit)->Unit,content:@Composable RowScope.()->Unit) {
    val bubbles=LocalBubbles.current
    val a=rememberAnchor()
    val colors=remember(tint) { mediumColors(tint) }
    FluidBadge(tint,desc,modifier.anchor(a,key),click=bubbles?.let { b-> {
        b.fromRounded(key,a,colors,15.dp,title,ghost={ FluidBadge(tint,desc) { content() } },content=info)
    } },content=content)
}
