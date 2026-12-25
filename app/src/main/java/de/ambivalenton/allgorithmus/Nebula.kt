package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * Liquid nebulae: every button is a small window into space. Its edge moves in slow, uneven waves like the skin of
 * a drop, and coloured gas clouds drift through it. A press makes the liquid slosh. A finger resting on it draws the
 * liquid towards itself, and a full tap sets the whole drop wobbling. The label always sits on a dark core in light
 * letters with a soft shadow, so it stays readable whatever the clouds are doing.
 */

/** Seconds on one clock shared by every nebula surface. With reduced motion the clock stands still. */
val LocalNebula=staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(7f) }

/** The shared clock, created once in the theme. */
@Composable internal fun rememberNebulaClock(calm:Boolean):State<Float> = endlessClock(calm,7f)

/**
 * Seconds that only ever count up. A looping clock would jump back to its start, and with it every colour and cloud
 * that does not happen to complete a whole number of waves in one loop. With [calm] it stands still at [pose].
 */
@Composable internal fun endlessClock(calm:Boolean,pose:Float=0f):State<Float> {
    val time=remember { mutableFloatStateOf(pose) }
    LaunchedEffect(calm) {
        if(calm){ time.floatValue=pose;return@LaunchedEffect }
        // Picks up where it stands, so switching reduced motion off never jumps either.
        val from=time.floatValue
        val start=withInfiniteAnimationFrameNanos { it }
        while(true)withInfiniteAnimationFrameNanos { time.floatValue=from+((it-start)/1e9).toFloat() }
    }
    return time
}

/** The deep blue-black every nebula sits on: a dark window keeps light text legible in every theme. */
internal val Deep=Color(0xff0a0e1a)
/** Light label colour on a nebula, with its shadow. */
internal val NebulaInk=Color(0xfffff8ee)
internal val NebulaShadow=Shadow(Color(0xb3000000),Offset(0f,2f),10f)

/** The default sky for colourless tints: teal, violet, rose and amber. */
internal val Sky=listOf(Color(0xff4fd6c4),Color(0xff8f6bff),Color(0xffff6fa8),Color(0xffffc36b))
/** Fire for the engine key: amber, orange, coral and a violet edge. */
internal val Fire=listOf(Color(0xffffc04a),Color(0xffff7b3a),Color(0xffff4f6e),Color(0xffb85cff))

/**
 * Four related colours for a nebula, turned around the colour wheel from a button's tint, so every button keeps its
 * meaning (honey stays warm, sea stays cool) and still glows in several colours.
 */
internal fun nebulaOf(tint:Color):List<Color> {
    val hsv=FloatArray(3)
    android.graphics.Color.colorToHSV(tint.copy(alpha=1f).toArgb(),hsv)
    if(hsv[1]<.25f)return Sky
    fun turn(degrees:Float,saturation:Float=1f,value:Float=1f)=Color(android.graphics.Color.HSVToColor(floatArrayOf(
        (hsv[0]+degrees+360f)%360f,(hsv[1]*saturation).coerceIn(.4f,1f),(hsv[2]*value).coerceIn(.6f,1f))))
    return listOf(turn(0f),turn(40f,1.05f),turn(-56f,1.1f),turn(155f,.85f,.95f))
}

private fun asleep(colors:List<Color>)=colors.map { lerp(Color(0xff6c7180),it,.18f) }

/**
 * The press of a liquid: it gives way while held and gently springs back after release.
 */
@Composable internal fun rememberSlosh(pressed:Boolean,calm:Boolean):Animatable<Float,AnimationVector1D> {
    val slosh=remember { Animatable(0f) }
    LaunchedEffect(pressed,calm) {
        if(calm){ slosh.snapTo(0f);return@LaunchedEffect }
        // The finger compresses the surface first. The released rim follows with a single soft rebound.
        if(pressed)slosh.animateTo(1f,spring(1f,420f)) else slosh.animateTo(0f,spring(.68f,245f))
    }
    return slosh
}

/**
 * How a nebula answers a finger: the edge swells slightly towards it and one small ring of light ripples out from where
 * it came down. Nothing else lights up, so a touch without a click never makes the colours pulse. Releasing lets the
 * swell settle without swinging. A full tap sets the whole drop wobbling like jelly. Positions are local pixels.
 * With reduced motion nothing moves.
 */
@Stable internal class Liquid(private val scope:CoroutineScope,private val calm:Boolean) {
    /** Where the finger is, or where it was last: the swell relaxes in place. */
    var at by mutableStateOf(Offset.Zero)
        private set
    /** Where the latest ring started. */
    var ringAt by mutableStateOf(Offset.Zero)
        private set
    /** How firmly the finger rests, from 0 to 1. It never swings past zero. */
    val touch=Animatable(0f)
    /** Age of the latest ring: 0 when it starts, 1 when it has faded. */
    val ring=Animatable(1f)
    /** The jelly swing after a tap, around zero and fading. */
    val wobble=Animatable(0f)

    fun down(p:Offset) {
        if(calm)return
        at=p;ringAt=p
        scope.launch { touch.animateTo(1f,spring(1f,380f)) }
        scope.launch { ring.snapTo(0f);ring.animateTo(1f,tween(700,easing=LinearOutSlowInEasing)) }
    }
    fun move(p:Offset) { if(!calm)at=p }
    fun up() { if(!calm)scope.launch { touch.animateTo(0f,spring(1f,200f)) } }
    /** A full tap: the drop is kicked and swings a few times, quickly losing energy. */
    fun splash() { if(!calm)scope.launch { wobble.animateTo(0f,spring(.41f,325f,visibilityThreshold=.001f),initialVelocity=10f) } }
}

@Composable internal fun rememberLiquid():Liquid {
    val scope=rememberCoroutineScope()
    val calm=LocalCalm.current
    return remember(scope,calm) { Liquid(scope,calm) }
}

/**
 * Follows a finger on the surface. It only listens and never consumes, so clicks, toggles and scrolling work as before.
 * A touch that stays within the touch slop counts as a tap and splashes the drop, unless [tappable] is false, as for
 * a key that is not ready: that one still feels liquid under the finger but does not wobble.
 */
internal fun Modifier.liquidTouch(liquid:Liquid,tappable:Boolean=true):Modifier=pointerInput(liquid,tappable) {
    awaitEachGesture {
        val first=awaitFirstDown(requireUnconsumed=false,pass=PointerEventPass.Initial)
        fun inside(p:Offset)=Offset(p.x.coerceIn(0f,size.width.toFloat()),p.y.coerceIn(0f,size.height.toFloat()))
        liquid.down(inside(first.position))
        var tap=true
        while(true) {
            val change=awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id==first.id } ?: break
            if(!change.pressed)break
            liquid.move(inside(change.position))
            if((change.position-first.position).getDistance()>viewConfiguration.touchSlop)tap=false
        }
        liquid.up()
        if(tap && tappable)liquid.splash()
    }
}

/** The jelly swing of a tapped drop, wider then taller, pivoting where the finger was. */
internal fun Modifier.jelly(liquid:Liquid,strength:Float=1f):Modifier=graphicsLayer {
    val w=liquid.wobble.value*strength
    if(size.width>0f && size.height>0f) {
        scaleX=1f+.09f*w
        scaleY=1f/scaleX
        transformOrigin=TransformOrigin((liquid.at.x/size.width).coerceIn(0f,1f),(liquid.at.y/size.height).coerceIn(0f,1f))
    }
}

/**
 * A rounded rectangle whose edge breathes in three overlapping waves. The wave counts per lap are whole numbers, so
 * the outline closes without a seam; the shape is inset by its amplitude and never leaves its box, unless [bend]
 * moves the points (x, y in turn) before the skin is drawn through them.
 */
internal fun outline(path:Path,points:FloatArray,size:Size,corner:Float,amp:Float,t:Float,seed:Int,
    at:Offset=Offset.Zero,swell:Float=0f,reach:Float=1f,ripple:Float=0f,bend:((FloatArray)->Unit)?=null) {
    val inset=amp
    val w=size.width-2*inset
    val h=size.height-2*inset
    if(w<=0f || h<=0f){ path.rewind();return }
    val r=min(corner,min(w,h)/2f)
    val sw=w-2*r
    val sh=h-2*r
    val arc=(PI/2*r).toFloat()
    val lap=2*sw+2*sh+4*arc
    val n=points.size/2
    for(i in 0 until n) {
        var s=lap*i/n
        var x:Float
        var y:Float
        var nx:Float
        var ny:Float
        fun corner(cx:Float,cy:Float,start:Double) {
            val a=start+(s/r)
            nx=cos(a).toFloat();ny=sin(a).toFloat()
            x=cx+r*nx;y=cy+r*ny
        }
        x=0f;y=0f;nx=0f;ny=0f
        when {
            s<sw->{ x=r+s;y=0f;nx=0f;ny=-1f }
            s<sw+arc->{ s-=sw;corner(r+sw,r,-PI/2) }
            s<sw+arc+sh->{ s-=sw+arc;x=w;y=r+s;nx=1f;ny=0f }
            s<sw+2*arc+sh->{ s-=sw+arc+sh;corner(r+sw,r+sh,0.0) }
            s<2*sw+2*arc+sh->{ s-=sw+2*arc+sh;x=r+sw-s;y=h;nx=0f;ny=1f }
            s<2*sw+3*arc+sh->{ s-=2*sw+2*arc+sh;corner(r,r+sh,PI/2) }
            s<2*sw+3*arc+2*sh->{ s-=2*sw+3*arc+sh;x=0f;y=r+sh-s;nx=-1f;ny=0f }
            else->{ s-=2*sw+3*arc+2*sh;corner(r,r,PI) }
        }
        val u=(2*PI*i/n).toFloat()
        var d=amp*(.55f*sin(3*u+t*1.05f+seed*.7f)+.3f*sin(5*u-t*.83f+seed*1.3f)+.15f*sin(8*u+t*1.61f))
        // The skin swells towards a resting finger, strongest at the nearest stretch of edge.
        if(swell!=0f) {
            val dx=inset+x-at.x
            val dy=inset+y-at.y
            d+=swell*exp(-(dx*dx+dy*dy)/(2f*reach*reach))
        }
        // After a tap, quick waves run round the edge while the drop wobbles.
        if(ripple!=0f)d+=ripple*sin(7*u-t*3.1f)
        points[2*i]=inset+x+nx*d
        points[2*i+1]=inset+y+ny*d
    }
    bend?.invoke(points)
    // Smooth curve through the midpoints, so the edge is a soft skin and not a polygon.
    path.rewind()
    path.moveTo((points[2*n-2]+points[0])/2,(points[2*n-1]+points[1])/2)
    for(i in 0 until n) {
        val j=(i+1)%n
        path.quadraticTo(points[2*i],points[2*i+1],(points[2*i]+points[2*j])/2,(points[2*i+1]+points[2*j+1])/2)
    }
    path.close()
}

internal fun hash(i:Int,seed:Int):Float {
    val v=sin(i*12.9898+seed*78.233)*43758.5453
    return (v-kotlin.math.floor(v)).toFloat()
}

/**
 * The glows of one cloud, painted on a disc of radius 1 and stretched into place. They are mixed once and only again
 * when the colours or their strength change, so a resting key costs nothing new from frame to frame.
 */
internal class Gas {
    private var colors:List<Color> = emptyList()
    private var energy=-1f
    var glows=emptyList<Brush>()
        private set
    lateinit var dust:Brush
        private set
    lateinit var core:Brush
        private set
    fun mix(c:List<Color>,e:Float) {
        if(e==energy && c==colors)return
        colors=c;energy=e
        fun disc(stops:List<Color>)=Brush.radialGradient(stops,Offset.Zero,1f)
        glows=List(4) { k->c[k%c.size].let { disc(listOf(it.copy(.9f*e),it.copy(.38f*e),Color.Transparent)) } }
        dust=disc(listOf(Deep.copy(.5f*e),Color.Transparent))
        core=disc(listOf(Deep.copy(.66f*e),Deep.copy(.48f*e),Deep.copy(.14f*e),Color.Transparent))
    }
}
/** The unit disc of a [Gas] as an ellipse around [at]. */
private fun DrawScope.puff(brush:Brush,at:Offset,rx:Float,ry:Float,turn:Float=0f,mode:BlendMode=BlendMode.SrcOver)=withTransform({
    translate(at.x,at.y)
    if(turn!=0f)rotate(turn,Offset.Zero)
    scale(rx,ry,Offset.Zero)
}) { drawCircle(brush,1f,Offset.Zero,blendMode=mode) }

/** Gas clouds, dust lanes, stars and a dark reading core, all inside the outline. */
internal fun DrawScope.clouds(path:Path,colors:List<Color>,t:Float,energy:Float,veil:Float,seed:Int,liquid:Liquid?=null,core:Boolean=true,gas:Gas=Gas()) {
    gas.mix(colors,energy)
    val w=size.width
    val h=size.height
    clipPath(path) {
        drawRect(lerp(Deep,colors[0],.16f))
        for(k in 0 until 4) {
            val cx=w*(.5f+.5f*sin(t*(.21f+.06f*k)+k*1.9f+seed))
            val cy=h*(.5f+.62f*sin(t*(.29f+.05f*k)+k*2.7f+seed*.5f))
            val rx=max(w*(.34f+.07f*sin(t*.37f+k)),h*.85f)
            val ry=h*(.8f+.15f*sin(t*.5f+k*1.3f))
            puff(gas.glows[k],Offset(cx,cy),rx,ry,mode=BlendMode.Screen)
        }
        // A dark lane of dust drifting through the glow gives the gas depth.
        val lx=w*(.5f+.45f*sin(t*.17f+seed*1.1f))
        val lr=max(w*.22f,h*.6f)
        puff(gas.dust,Offset(lx,h/2),lr,lr*.32f,18f*sin(t*.13f+seed))
        // Stars twinkle in the gas.
        for(i in 0 until 7) {
            val a=.25f+.45f*(.5f+.5f*sin(t*(1.4f+hash(i,seed))+i*2.1f))
            drawCircle(Color.White.copy(a*(.4f+.6f*energy)),(.6f+.7f*hash(i+9,seed)).dp.toPx(),Offset(w*hash(i,seed),h*hash(i+31,seed)))
        }
        if(veil>0f)drawRect(Deep.copy(veil))
        // The reading core: a soft darkness behind the label, wide enough for the whole line. The colour lives at the edges.
        if(core)puff(gas.core,Offset(w/2,h/2),w*.62f,h*.62f*2.3f)
        // A wet sheen along the very top, above the letters.
        drawRect(Brush.verticalGradient(listOf(Color.White.copy(.13f),Color.Transparent),0f,h*.3f))
        if(liquid!=null) {
            // One small ripple runs outwards above the reading core, from where the finger came down and fades as it widens.
            val age=liquid.ring.value
            if(age<1f) {
                val fade=(1f-age)*(1f-age)
                val band=(6f+4f*age).dp.toPx()
                val r=4.dp.toPx()+age*(48.dp.toPx()+h*.4f)
                val outer=r+band
                val c=lerp(colors[0],Color.White,.4f)
                drawCircle(Brush.radialGradient(0f to Color.Transparent,((r-band)/outer).coerceAtLeast(0f) to Color.Transparent,
                    (r/outer) to c.copy(.55f*fade),1f to Color.Transparent,center=liquid.ringAt,radius=outer),outer,liquid.ringAt,
                    blendMode=BlendMode.Screen)
            }
        }
    }
}

/**
 * Draws a living nebula behind the content: glow, waving outline, gas clouds and a luminous rim.
 * [energy] is how vivid the gas is, [veil] darkens it evenly for surfaces with long text, [slosh] is the press.
 */
internal fun Modifier.nebula(colors:List<Color>,ready:Boolean=true,energy:Float=1f,veil:Float=0f,amp:Dp=2.6.dp,corner:Dp=26.dp,
    glow:Boolean=true,seed:Int=0,liquid:Liquid?=null,slosh:()->Float={0f}):Modifier=composed {
    val clock=LocalNebula.current
    val path=remember { Path() }
    val points=remember { FloatArray(2*112) }
    val gas=remember { Gas() }
    val sleepy=remember(colors) { asleep(colors) }
    // A key that is briefly busy (right after a tap) fades its colours instead of switching them in one frame.
    val awake by androidx.compose.animation.core.animateFloatAsState(if(ready)1f else 0f,
        if(LocalCalm.current)androidx.compose.animation.core.snap() else tween(450),label="Bereitschaft")
    drawBehind {
        val k=slosh()
        // One steady time for every state. A press or a busy key only reshapes the drop and never moves the gas in time:
        // shifting the time made the clouds jump and the colours flicker back and forth after every touch.
        val t=clock.value+seed*.37f
        val a=amp.toPx()*(1f+2.2f*abs(k))
        if(liquid==null)outline(path,points,size,corner.toPx(),a,t,seed)
        else outline(path,points,size,corner.toPx(),a,t,seed,liquid.at,liquid.touch.value*4.5.dp.toPx(),
            max(24.dp.toPx(),size.height*.42f),abs(liquid.wobble.value)*3.dp.toPx())
        val c=if(awake>=1f)colors else if(awake<=0f)sleepy else List(colors.size) { i->lerp(sleepy[i],colors[i],awake) }
        val e=.32f+(energy-.32f)*awake
        if(glow && awake>0f)for((width,alpha) in listOf(16f to .045f,9f to .07f,4f to .11f))
            drawPath(path,c[0].copy(alpha*e*awake),style=Stroke(width.dp.toPx()))
        clouds(path,c,t,e,veil,seed,liquid,gas=gas)
        val rim=Brush.linearGradient(listOf(c[0].copy(.95f*e),c[1].copy(.5f*e),c[2].copy(.9f*e),c[3].copy(.45f*e)),
            Offset(size.width*(.5f+.5f*sin(t*.3f)),0f),Offset(size.width*(.5f-.5f*sin(t*.3f)),size.height))
        drawPath(path,rim,style=Stroke(1.4.dp.toPx()))
    }
}

/**
 * A pressable nebula: the base of every button in the app. The content gets the label colour to use; the click
 * comes before the cleared semantics, so TalkBack keeps the click action.
 */
@Composable internal fun NebulaKey(ready:Boolean,colors:List<Color>,modifier:Modifier=Modifier,energy:Float=1f,veil:Float=0f,
    corner:Dp=26.dp,amp:Dp=2.6.dp,glow:Boolean=true,seed:Int=0,minHeight:Dp=60.dp,minWidth:Dp=0.dp,
    pad:PaddingValues=PaddingValues(horizontal=22.dp,vertical=12.dp),gap:Dp=10.dp,
    semantics:SemanticsPropertyReceiver.()->Unit,onClick:()->Unit,content:@Composable RowScope.(Color)->Unit) {
    val source=remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val slosh=rememberSlosh(pressed && ready,calm)
    val liquid=rememberLiquid()
    val ink=if(ready)NebulaInk else NebulaInk.copy(.62f)
    Box(modifier.heightIn(min=minHeight).widthIn(min=minWidth)
        .springy(source,ready)
        .jelly(liquid)
        .clickable(source,null,enabled=ready,onClick=onClick)
        .clearAndSetSemantics(semantics)
        .liquidTouch(liquid,ready)
        .nebula(colors,ready,energy,veil,amp,corner,glow,seed,liquid) { slosh.value }
        .padding(pad),contentAlignment=Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(gap)) { content(ink) }
    }
}

/** A selectable nebula: chosen, its gas glows; not chosen, it rests as quiet smoke behind light text. */
@Composable internal fun Modifier.choice(active:Boolean,tint:Color,corner:Dp=18.dp,seed:Int=0):Modifier {
    val colors=remember(tint) { nebulaOf(tint) }
    val calm=LocalCalm.current
    val energy by androidx.compose.animation.core.animateFloatAsState(if(active).95f else .22f,
        if(calm)androidx.compose.animation.core.snap() else spring(.7f,200f),label="Auswahlnebel")
    val liquid=rememberLiquid()
    return jelly(liquid).liquidTouch(liquid)
        .nebula(colors,true,energy,veil=if(active).1f else .2f,amp=if(active)1.8.dp else 1.2.dp,corner=corner,glow=active,seed=seed,liquid=liquid)
}

/** A stable wave seed per label, so two buttons side by side never ripple in step. */
internal fun seedOf(s:String)=(s.hashCode() and 0x3ff)%97
