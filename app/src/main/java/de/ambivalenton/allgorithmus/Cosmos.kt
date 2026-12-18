package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.*
import kotlin.random.Random

/**
 * The sky behind every screen. A deep gradient, three slow nebulae and three star layers drift past at
 * different speeds, so flat screens read as a place. Each layer is drawn once and only moves through its
 * graphics layer: a frame costs no new drawing. With reduced motion everything stands still.
 */
private class Tones(val top:Color,val bottom:Color,val nebula:List<Color>,val star:Color,val warm:Color,val cool:Color,val shine:Float)

@Composable private fun tones(look:Look):Tones {
    val bg=Night
    val light=bg.luminance()>.5f
    return when {
        look==Look.OLED->Tones(Color.Black,Color.Black,emptyList(),Color.White,Color(0xffffdc86),Color(0xff87f1d2),.62f)
        light->Tones(lerp(bg,Color.White,.4f),lerp(bg,Iris,.13f),
            listOf(Color(0xffb7a4ff).copy(.42f),Color(0xff8fe8d0).copy(.30f),Color(0xffffc2a6).copy(.34f)),
            lerp(Iris,Color.Black,.25f),Color(0xffb86a00),Color(0xff007a66),.42f)
        look==Look.POP->Tones(lerp(bg,Iris,.08f),lerp(bg,Color.Black,.55f),
            listOf(Iris.copy(.34f),Sea.copy(.17f),Rose.copy(.22f)),Color.White,Honey,Sea,.92f)
        else->Tones(lerp(bg,Iris,.06f),lerp(bg,Color.Black,.55f),
            listOf(Iris.copy(.22f),Sea.copy(.11f),Rose.copy(.10f)),Color.White,Honey,Sea,.86f)
    }
}

@Composable fun Backdrop(look:Look,calm:Boolean) {
    val t=tones(look)
    Box(Modifier.fillMaxSize()) {
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val sky=Brush.verticalGradient(listOf(t.top,t.bottom))
            onDrawBehind { drawRect(sky) }
        })
        if(t.nebula.isNotEmpty())Nebulae(t,calm)
        StarLayer(11,70,.45f,1.1f,420_000,t,calm,.55f)
        StarLayer(23,42,.8f,1.7f,260_000,t,calm,.75f)
        StarLayer(37,16,1.3f,2.4f,150_000,t,calm,.95f)
        Sparkles(t,calm)
        if(!calm)Meteor(t)
    }
}

@Composable private fun Nebulae(t:Tones,calm:Boolean) {
    val phase=if(calm)null else rememberInfiniteTransition(label="Nebel")
        .animateFloat(0f,1f,infiniteRepeatable(tween(52_000,easing=LinearEasing)),label="Nebelphase")
    Spacer(Modifier.fillMaxSize().graphicsLayer {
        val p=(phase?.value ?: 0f)*6.2832f
        translationX=sin(p)*size.width*.05f
        translationY=cos(p)*size.height*.025f
        val s=1.08f+.05f*sin(2*p)
        scaleX=s;scaleY=s
    }.drawWithCache {
        val w=size.width
        val h=size.height
        val spots=listOf(Offset(w*.92f,h*.08f) to w*.95f,Offset(w*.02f,h*.5f) to w*.78f,Offset(w*.75f,h*.98f) to w*.9f)
        val brushes=spots.mapIndexed { i,(o,r)->
            val c=t.nebula[i]
            Brush.radialGradient(listOf(c,c.copy(c.alpha*.45f),Color.Transparent),o,r)
        }
        onDrawBehind { spots.forEachIndexed { i,(o,r)->drawCircle(brushes[i],r,o) } }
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

/** Twelve bright stars in three groups that breathe out of step. */
@Composable private fun Sparkles(t:Tones,calm:Boolean) {
    val clock=if(calm)null else rememberInfiniteTransition(label="Funkeln")
        .animateFloat(0f,1f,infiniteRepeatable(tween(6400,easing=LinearEasing)),label="Funkelphase")
    for(g in 0..2) {
        val spots=remember(g) { val r=Random(41+g); List(4) { Offset(r.nextFloat(),.04f+r.nextFloat()*.9f) } }
        Spacer(Modifier.fillMaxSize().graphicsLayer {
            val p=((clock?.value ?: .2f)+g/3f)*6.2832f
            alpha=if(clock==null).7f else .2f+.8f*(.5f+.5f*sin(p))
        }.drawWithCache {
            val unit=1.dp.toPx()
            onDrawBehind {
                spots.forEachIndexed { i,o->
                    val at=Offset(o.x*size.width,o.y*size.height)
                    val col=if((i+g)%3==0)t.warm else t.star
                    val halo=(10+4*(i%2))*unit
                    drawCircle(Brush.radialGradient(listOf(col.copy(.32f*t.shine),Color.Transparent),at,halo),halo,at)
                    star(at,(3f+1.8f*(i%2))*unit,col.copy(t.shine))
                }
            }
        })
    }
}

/** Now and then a shooting star crosses the upper sky. */
@Composable private fun Meteor(t:Tones) {
    val flight=remember { Animatable(0f) }
    var path by remember { mutableStateOf(floatArrayOf(.2f,.1f,.5f,1f)) }
    LaunchedEffect(Unit) {
        val r=Random(System.nanoTime())
        delay(2500L+r.nextLong(4000))
        while(true) {
            path=floatArrayOf(.1f+.75f*r.nextFloat(),.02f+.3f*r.nextFloat(),.32f+.38f*r.nextFloat(),if(r.nextBoolean())1f else -1f)
            flight.snapTo(0f)
            flight.animateTo(1f,tween(1050,easing=LinearOutSlowInEasing))
            flight.snapTo(0f)
            delay(8000L+r.nextLong(10_000))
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
