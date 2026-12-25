package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

/** The end of a landing: the points climb once more, and when they pass the goal the world throws its colours into the sky. */
@Stable internal class Tally(done:Boolean) {
    /** How much of the points has been counted, 0..1. */
    val count=Animatable(if(done)1f else 0f)
    val hop=Animatable(0f)
    /** The light behind the world, 0..1. It only rises for a win. */
    val light=Animatable(if(done)1f else 0f)
    var cheering by mutableStateOf(done)
    /** When the cheering began on the shared clock. */
    var since=Float.NaN
}

@Composable internal fun rememberTally(key:String,won:Boolean):Tally {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    // After a turn of the phone nothing is counted again.
    var told by rememberSaveable(key) { mutableStateOf(false) }
    val tally=remember(key) { Tally(calm || told) }
    LaunchedEffect(tally,calm) {
        if(calm || told) { tally.count.snapTo(1f);tally.light.snapTo(1f);tally.cheering=true;told=true;return@LaunchedEffect }
        delay(650)
        tally.count.animateTo(1f,tween(1350,easing=FastOutSlowInEasing))
        told=true
        tally.cheering=true
        if(!won)return@LaunchedEffect
        fx.cue(Cue.SOLVED,haptic=false)
        coroutineScope {
            launch { tally.hop.animateTo(1f,tween(260,easing=FastOutSlowInEasing));tally.hop.animateTo(0f,spring(.34f,200f)) }
            tally.light.animateTo(1f,tween(900,easing=LinearOutSlowInEasing))
        }
    }
    return tally
}

/** Lines that rise into place one after the other. They can be read and tapped from the start. */
@Composable internal fun Rising(order:Int,content:@Composable ()->Unit) {
    val calm=LocalCalm.current
    var told by rememberSaveable { mutableStateOf(false) }
    val rise=remember { Animatable(if(calm || told)1f else 0f) }
    LaunchedEffect(Unit) { if(!calm && !told)delay(420L+130L*order);told=true;rise.animateTo(1f,spring(.72f,210f)) }
    Box(Modifier.graphicsLayer { alpha=rise.value.coerceIn(0f,1f);translationY=(1f-rise.value)*18.dp.toPx() },propagateMinConstraints=true) { content() }
}

/**
 * The sky behind a world that has just been won: broad soft beams that turn slowly, waves of colour that run outwards,
 * and drops of its own paint that burst like quiet fireworks. [light] fades it in, [age] is the time since the goal
 * was passed. With reduced motion only the still beams remain.
 */
internal fun DrawScope.triumph(o:Offset,r:Float,colors:List<Color>,light:Float,age:Float,t:Float,seed:Int,calm:Boolean) {
    if(light<=0f)return
    val far=r*2.9f
    val beams=11
    for(i in 0 until beams) {
        val a=i*TURN/beams+t*.045f+.09f*sin(t*.31f+i*1.9f)
        val half=.075f+.045f*(.5f+.5f*sin(t*.43f+i*2.3f))
        val tone=lerp(colors[i%colors.size],Color.White,.25f)
        val reach=far*(.72f+.28f*sin(i*2.7f+1f).absoluteValue)*(.55f+.45f*light)
        val beam=Path().apply {
            moveTo(o.x,o.y)
            lineTo(o.x+cos(a-half)*reach,o.y+sin(a-half)*reach)
            quadraticTo(o.x+cos(a)*reach*1.06f,o.y+sin(a)*reach*1.06f,o.x+cos(a+half)*reach,o.y+sin(a+half)*reach)
            close()
        }
        drawPath(beam,Brush.radialGradient(0f to tone.copy(.52f*light),.36f to tone.copy(.42f*light),1f to tone.copy(0f),center=o,radius=reach))
    }
    if(calm || age<0f)return
    // Three quick waves at first, then one now and then.
    for(k in 0..2) {
        val x=if(age<3.2f)(age-k*.32f)/1.9f else ((age-3.2f)/5.4f+k/3f)%1f
        if(x<=0f || x>=1f)continue
        val ring=Path()
        val rr=r*(1f+1.9f*(1f-(1f-x)*(1f-x)))
        for(j in 0..72) {
            val a=j*TURN/72
            val d=rr*(1f+.018f*sin(a*5f+t*1.4f+k)+.012f*sin(a*8f-t))
            if(j==0)ring.moveTo(o.x+cos(a)*d,o.y+sin(a)*d) else ring.lineTo(o.x+cos(a)*d,o.y+sin(a)*d)
        }
        ring.close()
        drawPath(ring,colors[(k*2+1)%colors.size].copy((if(age<3.2f).75f else .32f)*(1f-x)),style=Stroke(r*(.055f*(1f-x)+.008f)))
    }
    // The first burst comes from the world itself, later ones open beside it.
    fun burst(at:Offset,x:Float,count:Int,wide:Float,rnd:Random) {
        for(i in 0 until count) {
            val a=(i+rnd.nextFloat()*.8f)*TURN/count
            val speed=wide*(.62f+.38f*rnd.nextFloat())
            val size=r*(.042f+.05f*rnd.nextFloat())
            val tone=if(rnd.nextInt(4)==0)Gold else colors[rnd.nextInt(colors.size)]
            fun spot(y:Float):Offset { val go=1f-(1f-y).pow(3);return at+Offset(cos(a)*speed*go,sin(a)*speed*go+r*.62f*y*y) }
            val p=spot(x);val tail=spot((x-.07f).coerceAtLeast(0f))
            val fade=(1f-x).pow(.7f)
            drawLine(tone.copy(.45f*fade),tail,p,size*1.1f*fade,StrokeCap.Round)
            drawCircle(tone.copy(fade),size*fade,p)
            drawCircle(Color.White.copy(.7f*fade),size*.3f*fade,p-Offset(size,size)*.3f*fade)
        }
    }
    if(age<2.6f)burst(o,age/2.6f,46,r*2f,Random(seed))
    val step=1.7f
    for(k in 0..1) {
        val n=((age-1.1f)/step).toInt()-k
        if(age<1.1f || n<0)continue
        val x=(age-1.1f-n*step)/2.4f
        if(x>=1f)continue
        val rnd=Random(seed*31+n)
        val side=if(n%2==0)-1f else 1f
        burst(o+Offset(side*r*(1.12f+.4f*rnd.nextFloat()),-r*(.25f+.75f*rnd.nextFloat())),x,15,r*.62f,rnd)
    }
}
private const val TURN=6.2831855f
private val Gold=Color(0xffffd47a)
