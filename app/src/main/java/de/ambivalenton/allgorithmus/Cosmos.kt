package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

/**
 * The sky behind every screen. A deep ink gradient, layered nebulae, three star layers and a fine film grain, so
 * flat screens read as a place. The nebulae take their light from the current system: a red dwarf glows warm, a
 * blue giant cold, a double star in two colours, the black hole hardly at all. Each layer is drawn once and only
 * moves through its graphics layer: a frame costs no new drawing. With reduced motion everything stands still.
 */
private class Tones(val top:Color,val bottom:Color,val star:Color,val warm:Color,val cool:Color,val shine:Float,val glow:Float)

/** Light of the sky: up to three nebula colours and how strongly they glow. */
@Immutable data class Skylight(val clouds:List<Color>,val glow:Float=1f) {
    companion object {
        /** Away from a system: aurora green and ember, two quiet lights. */
        val Calm=Skylight(listOf(Color(0xff2f8f86),Color(0xffc0603a),Color(0xff3a5f9a)),.9f)
        fun of(sky:StarSystem):Skylight {
            val tones=sky.stars.map { Color(it.tone) }
            return when(sky.center) {
                Center.HOLE->Skylight(listOf(Color(0xff3b2a6e),Color(0xffd9822b),Color(0xff1d2a52)),.55f)
                Center.NOVA->Skylight(listOf(Color(0xffff4f3a),Color(0xffd1357a),Color(0xffffa04d)),1.35f)
                else->Skylight(listOf(tones.getOrElse(0){Calm.clouds[0]},tones.getOrElse(1){Calm.clouds[0]},
                    tones.getOrElse(2){Calm.clouds[2]}),if(sky.center==Center.SINGLE)1f else 1.15f)
            }
        }
    }
}

@Composable private fun tones(look:Look):Tones {
    val bg=Night
    val light=bg.luminance()>.5f
    return when {
        look==Look.OLED->Tones(Color.Black,Color.Black,Color.White,Color(0xffffd27a),Color(0xff7be0b8),.62f,.45f)
        light->Tones(lerp(bg,Color.White,.35f),lerp(bg,Color(0xffd9cdb4),.35f),Color(0xff3d4650),Color(0xffa25a12),Color(0xff1f6f66),.42f,.55f)
        look==Look.POP->Tones(lerp(bg,Iris,.08f),lerp(bg,Color.Black,.55f),Color.White,Honey,Sea,.92f,1.2f)
        else->Tones(lerp(bg,Color(0xff1d3346),.35f),lerp(bg,Color.Black,.6f),Color(0xfffff6e6),Color(0xffffc98a),Color(0xff9fd8ff),.86f,1f)
    }
}

@Composable fun Backdrop(look:Look,calm:Boolean,mood:Skylight=Skylight.Calm) {
    val t=tones(look)
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val sky=Brush.verticalGradient(listOf(t.top,t.bottom))
            onDrawBehind { drawRect(sky) }
        })
        if(look!=Look.OLED && look!=Look.MONO)Nebulae(t,mood,calm)
        StarLayer(11,70,.45f,1.1f,420_000,t,calm,.55f)
        StarLayer(23,42,.8f,1.7f,260_000,t,calm,.75f)
        StarLayer(37,14,1.3f,2.4f,150_000,t,calm,.95f)
        if(!calm) {
            Meteor(t)
            // A long series draws shooting stars, and so does a wish.
            if(Eggs.signs.series>=COMET_SERIES)repeat(2) { key(it) { Meteor(t,700,2600) } }
            var wished by remember { mutableIntStateOf(Eggs.wishes) }
            if(Eggs.wishes!=wished) {
                repeat(7) { key(it) { Meteor(t,0,900) } }
                LaunchedEffect(Eggs.wishes) { delay(12_000);wished=Eggs.wishes }
            }
        }
        Grain(if(t.top.luminance()>.5f).05f else .07f)
        // A soft vignette pulls the eye to the middle, where questions and the system live.
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val shade=Brush.radialGradient(listOf(Color.Transparent,Color.Transparent,t.bottom.copy(.55f)),
                Offset(size.width/2,size.height*.42f),size.maxDimension*.78f)
            onDrawBehind { drawRect(shade) }
        })
    }
}

/**
 * Three nebula layers at different depths. Each cloud is a few overlapping, stretched glows rather than one circle,
 * and every layer drifts at its own speed. A new system cross-fades its light over two seconds.
 */
@Composable private fun Nebulae(t:Tones,mood:Skylight,calm:Boolean) {
    val spec=if(calm)snap<Color>() else tween<Color>(2200,easing=FastOutSlowInEasing)
    val c0 by animateColorAsState(mood.clouds[0],spec,label="Nebel 1")
    val c1 by animateColorAsState(mood.clouds[1],spec,label="Nebel 2")
    val c2 by animateColorAsState(mood.clouds[2],spec,label="Nebel 3")
    val glow by animateFloatAsState(mood.glow*t.glow,if(calm)snap() else tween(2200),label="Leuchten")
    // Every cloud swings back and forth on the endless clock: there is no end of a loop that could jump to its start.
    // They creep so slowly that twenty new pictures a second look the same as a hundred and twenty. In between the
    // finished sky lies ready as a layer, which leaves the time to whatever moves in front of it.
    val clock=LocalNebula.current
    val slow by remember(clock) { derivedStateOf { floor(clock.value*20f)/20f } }
    val layers=listOf(Triple(c0,1,.24f),Triple(c1,2,.19f),Triple(c2,3,.13f))
    // All clouds are drawn on one full-screen canvas and only their centres drift. A moved layer would show its own
    // edge as a hard vertical line at the side of the screen; drawn this way, the screen edge is the only edge.
    val clouds=remember { layers.map { (_,seed,_)->
        val r=Random(seed*97)
        val centre=floatArrayOf(.12f+.76f*r.nextFloat(),.08f+.84f*r.nextFloat())
        List(3) { floatArrayOf(centre[0]+(r.nextFloat()-.5f)*.5f,centre[1]+(r.nextFloat()-.5f)*.25f,.38f+.32f*r.nextFloat(),.55f+.9f*r.nextFloat()) }
    } }
    // One glow per cloud on a disc of radius 1, mixed again only while the light of the sky changes.
    val glows=remember(c0,c1,c2,glow) { layers.map { (colour,_,strength)->
        val a=(strength*glow*2.2f).coerceIn(0f,.8f)
        Brush.radialGradient(listOf(colour.copy(.55f*a),colour.copy(.22f*a),Color.Transparent),Offset.Zero,1f)
    } }
    Spacer(Modifier.fillMaxSize().graphicsLayer { compositingStrategy=CompositingStrategy.Offscreen }.drawBehind {
        val w=size.width
        val h=size.height
        for((i,layer) in layers.withIndex()) {
            val seed=layer.second
            val p=(slow/90f*seed+seed*.31f)*6.2832f
            val shift=Offset(sin(p)*w*.035f*seed,cos(p*.8f)*h*.02f*seed)
            for(puff in clouds[i]) {
                val o=Offset(puff[0]*w,puff[1]*h)+shift
                val rad=w*puff[2]*(1.12f+.04f*sin(p*1.3f))
                val stretch=puff[3]
                withTransform({ translate(o.x,o.y);scale(rad*stretch,rad/stretch,Offset.Zero) }) {
                    drawCircle(glows[i],1f,Offset.Zero)
                }
            }
        }
    })
}

/** Fine film grain, drawn from one small noise tile. It gives the flat colours a printed, handmade surface. */
@Composable private fun Grain(alpha:Float) {
    val tile=remember {
        val n=160
        val r=Random(2027)
        val pixels=IntArray(n*n) {
            val v=r.nextInt(256)
            val a=(r.nextFloat().pow(2.2f)*255).toInt()
            (a shl 24) or (v shl 16) or (v shl 8) or v
        }
        android.graphics.Bitmap.createBitmap(pixels,n,n,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val brush=ShaderBrush(ImageShader(tile,TileMode.Repeated,TileMode.Repeated))
        onDrawBehind { drawRect(brush,alpha=alpha) }
    })
}

/** One layer of stars. It is drawn twice, one screen apart, so the drift loops without a seam. */
@Composable private fun StarLayer(seed:Int,count:Int,small:Float,big:Float,period:Int,t:Tones,calm:Boolean,alpha:Float) {
    val specks=remember(seed) {
        val r=Random(seed)
        List(count) { floatArrayOf(r.nextFloat(),r.nextFloat(),small+(big-small)*r.nextFloat().pow(2f),r.nextInt(10).toFloat()) }
    }
    val drift=if(calm)null else rememberInfiniteTransition(label="Sterne")
        .animateFloat(0f,1f,infiniteRepeatable(tween(period,easing=LinearEasing)),label="Flug")
    Spacer(Modifier.fillMaxSize().graphicsLayer { translationY=(drift?.value ?: 0f)*size.height }.drawWithCache {
        val unit=1.dp.toPx()
        onDrawBehind {
            for(s in specks) {
                val c=when(s[3].toInt()) { 0->t.warm;1->t.cool;else->t.star }
                val col=c.copy(t.shine*alpha*(.4f+.6f*s[2]/big))
                val o=Offset(s[0]*size.width,s[1]*size.height)
                drawCircle(col,s[2]*unit,o)
                drawCircle(col,s[2]*unit,o-Offset(0f,size.height))
            }
        }
    })
}

/** Now and then a shooting star crosses the upper sky. The pauses last from [least] to [least] + [more] milliseconds. */
@Composable private fun Meteor(t:Tones,least:Long=8000,more:Long=10_000) {
    val flight=remember { Animatable(0f) }
    var path by remember { mutableStateOf(floatArrayOf(.2f,.1f,.5f,1f)) }
    LaunchedEffect(Unit) {
        val r=Random(System.nanoTime())
        delay(minOf(least,2500L)+r.nextLong(minOf(more,4000L)))
        while(true) {
            path=floatArrayOf(.1f+.75f*r.nextFloat(),.02f+.3f*r.nextFloat(),.32f+.38f*r.nextFloat(),if(r.nextBoolean())1f else -1f)
            flight.snapTo(0f)
            flight.animateTo(1f,tween(1050,easing=LinearOutSlowInEasing))
            flight.snapTo(0f)
            delay(least+r.nextLong(more))
        }
    }
    Spacer(Modifier.fillMaxSize().drawBehind {
        val f=flight.value
        if(f<=0f || f>=1f)return@drawBehind
        val dir=Offset(cos(path[2])*path[3],sin(path[2]))
        val start=Offset(path[0]*size.width,path[1]*size.height)
        val head=start+dir*(size.width*.55f*f)
        val power=sin(f*PI.toFloat())
        val tail=head-dir*(size.width*(.06f+.16f*power))
        drawLine(Brush.linearGradient(listOf(Color.Transparent,t.star.copy(.85f*power*t.shine)),tail,head),tail,head,1.6.dp.toPx(),StrokeCap.Round)
        drawCircle(Brush.radialGradient(listOf(t.star.copy(.6f*power),Color.Transparent),head,6.dp.toPx()),6.dp.toPx(),head)
    })
}
