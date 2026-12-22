package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlin.math.*

/*
 * The glossary as a sky to travel through. Every subject is a spiral galaxy, every term a star in it. Gas is painted
 * once into a small picture and only turned afterwards; the stars go to the screen in a few batches. That keeps a frame
 * cheap however many terms the catalog holds.
 */

/** A subject on the map: how well each of its terms sits ([stars], 0 to 1) and what the learner knows of the subject. */
internal class Cluster(val subject:String,val stars:FloatArray,val mastery:Mastery) {
    val known=stars.count { it>=Fsrs.RETENTION }
    val studied get()=mastery.seen>0f || stars.any { it>0f }
}
/** What needs the most work comes first. Subjects nobody has touched yet follow in alphabetical order. */
internal fun List<Cluster>.byNeed()=sortedWith(compareBy<Cluster> { !it.studied }.thenBy { if(it.studied)it.mastery.share else 0f }
    .thenBy { if(it.studied)it.mastery.seen else 0f }.thenBy { it.subject.lowercase(java.util.Locale.GERMAN) })

/** How a galaxy of a given [seed] is turned and tilted. */
private fun tilt(seed:Int)=-38f+76f*hash(seed,5)
private fun lean(seed:Int)=.5f+.26f*hash(seed,6)
private const val WIND=2.7f
private const val HUB=.13f

/** Everything about one galaxy that does not change from frame to frame. */
internal class GalaxyArt(stars:FloatArray,tone:Color,val seed:Int) {
    val way=if(seed%2==0)1f else -1f
    val share=if(stars.isEmpty())0f else stars.sum()/stars.size
    /** Many stars are drawn finer than few, so a full galaxy stays a galaxy and does not turn into a white patch. */
    val grain=sqrt(70f/stars.size.coerceAtLeast(1)).coerceIn(.5f,1f)
    /** Places on the disc before turning, as x, y. New terms, fading ones and those that sit lie apart. */
    val dust:FloatArray
    val faint:FloatArray
    val bright:FloatArray
    val gas:ImageBitmap
    init {
        val groups=List(3) { ArrayList<Float>() }
        for((i,recall) in stars.withIndex()) {
            // The first terms sit near the hub. Both arms wind outwards like the gas they lie in.
            val r=.14f+.8f*sqrt((i+.6f)/stars.size)
            val spread=(hash(i,seed+3)+hash(i,seed+4)-1f)*(.75f-.3f*r)
            val a=way*WIND*ln(r+HUB)+(i%2)*PI.toFloat()+spread
            val group=groups[if(recall<=0f)0 else if(recall<Fsrs.RETENTION)1 else 2]
            group+=cos(a)*r
            group+=sin(a)*r
        }
        dust=groups[0].toFloatArray();faint=groups[1].toFloatArray();bright=groups[2].toFloatArray()
        gas=paint(tone)
    }
    private fun paint(tone:Color):ImageBitmap {
        val n=112
        val rim=nebulaOf(tone)[1]
        val heart=lerp(Color(0xfffff1d6),tone,.12f)
        val pixels=IntArray(n*n)
        for(row in 0 until n)for(col in 0 until n) {
            val x=(col+.5f)/n*2-1
            val y=(row+.5f)/n*2-1
            val r=sqrt(x*x+y*y)
            if(r>=1f)continue
            val th=atan2(y,x)
            val arm=.5f+.5f*cos(2f*(th-way*WIND*ln(r+HUB)))
            // Uneven clouds along the arms. Whole numbers of waves per lap, so there is no seam.
            val cloud=.72f+.28f*sin(3*th+9f*r+seed)*sin(5*th-13f*r+seed*1.7f)
            val edge=1f-smoothstep(.62f,1f,r)
            val body=(arm*arm*exp(-1.55f*r)*1.05f*cloud+.24f*exp(-2.6f*r))*edge
            val core=exp(-(r/.12f).pow(2))+.55f*exp(-(r/.25f).pow(2))
            val c=lerp(lerp(tone,rim,smoothstep(.25f,.95f,r)*.6f),heart,core.coerceIn(0f,1f))
            pixels[row*n+col]=c.copy((body+core).coerceIn(0f,1f)).toArgb()
        }
        return android.graphics.Bitmap.createBitmap(pixels,n,n,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}
@Composable internal fun rememberGalaxy(c:Cluster,seed:Int):GalaxyArt {
    val tone=subjectTone(c.subject)
    return remember(c,seed,tone) { GalaxyArt(c.stars,tone,seed) }
}

/** The pens and point lists of one canvas, used again in every frame. */
internal class StarPen {
    private val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { strokeCap=android.graphics.Paint.Cap.ROUND }
    private var buffer=FloatArray(512)
    private var rays=FloatArray(512)
    /** Turns, tilts and places [disc] and draws it as round dots; [spark] adds a fine cross of that length. */
    fun dots(scope:DrawScope,disc:FloatArray,o:Offset,m:FloatArray,color:Color,width:Float,spark:Float=0f) {
        if(disc.isEmpty())return
        if(buffer.size<disc.size)buffer=FloatArray(disc.size)
        for(i in 0 until disc.size/2) {
            val x=disc[2*i];val y=disc[2*i+1]
            buffer[2*i]=o.x+m[0]*x+m[1]*y
            buffer[2*i+1]=o.y+m[2]*x+m[3]*y
        }
        points(scope,buffer,disc.size,color,width)
        if(spark<=0f)return
        val need=disc.size*4
        if(rays.size<need)rays=FloatArray(need)
        for(i in 0 until disc.size/2) {
            val x=buffer[2*i];val y=buffer[2*i+1]
            // Neighbours sparkle in turn, not all at once.
            val s=spark*(if(i%3==0)1.25f else .85f)
            var k=8*i
            rays[k++]=x-s;rays[k++]=y;rays[k++]=x+s;rays[k++]=y
            rays[k++]=x;rays[k++]=y-s;rays[k++]=x;rays[k]=y+s
        }
        lines(scope,rays,need,color.copy(color.alpha*.6f),width*.28f)
    }
    fun points(scope:DrawScope,at:FloatArray,count:Int,color:Color,width:Float) {
        paint.color=color.toArgb();paint.strokeWidth=width
        scope.drawIntoCanvas { it.nativeCanvas.drawPoints(at,0,count,paint) }
    }
    fun lines(scope:DrawScope,at:FloatArray,count:Int,color:Color,width:Float) {
        paint.color=color.toArgb();paint.strokeWidth=width
        scope.drawIntoCanvas { it.nativeCanvas.drawLines(at,0,count,paint) }
    }
}

/** Draws the galaxy around [o]. [t] is in seconds, [power] dims everything together. */
internal fun DrawScope.galaxy(art:GalaxyArt,pen:StarPen,o:Offset,reach:Float,t:Float,dust:Color,power:Float=1f) {
    if(reach<1f || power<=.01f)return
    val spin=art.way*t*.055f+art.seed*1.3f
    val angle=tilt(art.seed)
    val flat=lean(art.seed)
    withTransform({ translate(o.x,o.y);rotate(angle,Offset.Zero);scale(1f,flat,Offset.Zero);rotate(spin*180f/PI.toFloat(),Offset.Zero) }) {
        val d=(2*reach).roundToInt()
        drawImage(art.gas,dstOffset=IntOffset(-d/2,-d/2),dstSize=IntSize(d,d),alpha=(power*(.62f+.38f*art.share)).coerceIn(0f,1f))
    }
    val a=angle*PI.toFloat()/180f
    val m=floatArrayOf(reach*(cos(a)*cos(spin)-sin(a)*flat*sin(spin)),reach*(-cos(a)*sin(spin)-sin(a)*flat*cos(spin)),
        reach*(sin(a)*cos(spin)+cos(a)*flat*sin(spin)),reach*(-sin(a)*sin(spin)+cos(a)*flat*cos(spin)))
    val unit=1.dp.toPx()*art.grain
    pen.dots(this,art.dust,o,m,dust.copy(.5f*power),1.7f*unit)
    pen.dots(this,art.faint,o,m,Color.White.copy(.62f*power),2.2f*unit)
    if(art.bright.isNotEmpty()) {
        val shine=.8f+.2f*sin(t*1.7f+art.seed)
        pen.dots(this,art.bright,o,m,Color.White.copy(.16f*power*shine),8f*unit)
        pen.dots(this,art.bright,o,m,Color.White.copy(power),2.9f*unit,4.6f*unit*shine)
    }
}

/** Where a galaxy lies on the long map, in pixels, and how near it is: near ones overtake the far ones. */
private class Berth(val x:Float,val y:Float,val near:Float)

/**
 * The map of all subjects, scattered over a sky about three screens high. Whatever passes the middle comes closer, new
 * galaxies rise out of the dark at the bottom and old ones fade away at the top, near ones faster than far ones.
 */
@Composable internal fun GalaxyField(clusters:List<Cluster>,scroll:ScrollState,open:(String,TransformOrigin)->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density=LocalDensity.current
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        // About five at once, whatever the size of the screen.
        val step=(h/5.3f).coerceIn(with(density) { 88.dp.toPx() },with(density) { 160.dp.toPx() })
        val side=min(w*.56f,step*1.6f)
        val label=with(density) { 36.sp.toPx() }
        val box=side*.72f+label
        val lead=box*.5f+step*.12f
        val spots=remember(clusters.size,w,h,step) {
            List(clusters.size) { i->
                // Room at both edges for the closest look at a galaxy and its name.
                val margin=side*.08f
                val free=(w-side-2*margin).coerceAtLeast(0f)
                // Left and right in turn, but never in line: every place is shifted by its own amount.
                val x=if(i%2==0)free*.26f*hash(i,41) else free*(1f-.26f*hash(i,41))
                Berth(margin+x+side/2,lead+i*step+step*.26f*(hash(i,42)-.5f),.05f+.17f*hash(i,43))
            }
        }
        val length=lead*2+step*(clusters.size-1).coerceAtLeast(0)
        // The line of focus starts at the first galaxy, rests in the middle and ends at the last one.
        val focus={ s:Float->
            val room=(length-h).coerceAtLeast(0f)
            val ease=h*.7f
            val a=(h/2-lead).coerceAtLeast(0f)
            h/2-a*(1f-s/ease).coerceIn(0f,1f)+a*(1f-(room-s)/ease).coerceIn(0f,1f)*(if(room>0f)1f else 0f)
        }
        ParallaxStars(scroll)
        if(clusters.isNotEmpty())LaunchedEffect(spots) {
            // A quiet notch in the hand for every galaxy that passes the middle.
            snapshotFlow { val s=scroll.value.toFloat();val f=focus(s);spots.indices.minBy { abs(spots[it].y-s-f) } }
                .distinctUntilChanged().drop(1).collect { fx.notch(.2f) }
        }
        // The edges of the map dissolve into the sky, so no galaxy is ever cut off by a line.
        Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy=CompositingStrategy.Offscreen }.drawWithCache {
            val mask=Brush.verticalGradient(0f to Color.Transparent,.11f to Color.Black,.93f to Color.Black,1f to Color.Transparent)
            onDrawWithContent { drawContent();drawRect(mask,blendMode=BlendMode.DstIn) }
        }.verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(with(density) { max(length,h).toDp() })) {
                clusters.forEachIndexed { i,c->
                    val spot=spots[i]
                    val rise=remember { Animatable(if(calm || scroll.value>0)1f else 0f) }
                    LaunchedEffect(Unit) {
                        if(rise.value<1f) { kotlinx.coroutines.delay(55L*i.coerceAtMost(8));rise.animateTo(1f,spring(.66f,120f,visibilityThreshold=.001f)) }
                    }
                    // Place on the screen after the shift of its depth. At the line of focus it lies exactly where it belongs.
                    val place={ val s=scroll.value.toFloat();val f=focus(s);val d=spot.y-s-f;f+d*(1f+if(calm)0f else spot.near) }
                    val seen={ val y=place();smoothstep(-.03f*h,.13f*h,y)*(1f-smoothstep(.93f*h,1.08f*h,y)) }
                    key(c.subject) {
                        Galaxy(c,i,seen,Modifier
                            .offset { IntOffset((spot.x-side/2).roundToInt(),(spot.y-box/2).roundToInt()) }
                            .size(with(density) { side.toDp() },with(density) { box.toDp() })
                            .graphicsLayer {
                                val s=scroll.value.toFloat()
                                val y=place()
                                val d=(y-focus(s))/h
                                val close=if(calm)0f else exp(-(d/.27f).pow(2))
                                translationY=y-(spot.y-s)
                                // Far from the middle they also give way a little to the side.
                                translationX=if(calm)0f else (spot.x-w/2)*.12f*(close-.5f)
                                val k=(.8f+.32f*close)*(.4f+.6f*rise.value)
                                scaleX=k;scaleY=k
                                alpha=seen()*rise.value.coerceIn(0f,1f)
                            }) { open(c.subject,TransformOrigin(spot.x/w,(place()/h).coerceIn(0f,1f))) }
                    }
                }
            }
        }
    }
}

/** One subject with its name and how many of its terms sit. */
@Composable private fun Galaxy(c:Cluster,index:Int,seen:()->Float,modifier:Modifier,click:()->Unit) {
    val clock=LocalNebula.current
    val art=rememberGalaxy(c,index)
    val pen=remember { StarPen() }
    val dust=Haze
    val source=remember { MutableInteractionSource() }
    Column(modifier.springy(source).clickable(source,null,role=Role.Button,onClick=click).testTag("galaxy-${c.subject}")
        .semantics(mergeDescendants=true) { contentDescription="${c.subject}, ${c.known} von ${c.stars.size} Begriffen sitzen" },
        horizontalAlignment=Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) {
            // Galaxies out of sight cost nothing.
            if(seen()>0f)galaxy(art,pen,center,size.width*.5f,clock.value,dust)
        }
        Row(Modifier.clearAndSetSemantics {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            BasicText(c.subject,Modifier.weight(1f,false),TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=16.sp,textAlign=TextAlign.Center,
                shadow=if(Night.luminance()>.5f)null else NebulaShadow),maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(8.sp,16.sp,.5.sp))
            Text("${c.known}/${c.stars.size}",color=Haze,style=numerals,fontSize=10.sp,lineHeight=13.sp,maxLines=1,softWrap=false)
        }
    }
}

/** Three depths of small stars behind the map. They follow the finger at different speeds and draw out in a fast swipe. */
@Composable private fun ParallaxStars(scroll:ScrollState) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val tone=if(Night.luminance()>.5f)Haze else Color.White
    val pen=remember { StarPen() }
    val fields=remember { List(3) { k-> FloatArray(2*(34-9*k)) { hash(it,61+k) } } }
    val rays=remember { FloatArray(4*34) }
    val pace=remember { floatArrayOf(Float.NaN,0f) }
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val s=scroll.value.toFloat()
        // Reading the clock keeps frames coming until the streaks have closed again.
        if(!calm)clock.value
        val moved=if(pace[0].isNaN())0f else s-pace[0]
        pace[0]=s;pace[1]+=(moved-pace[1])*.35f
        for((k,field) in fields.withIndex()) {
            val depth=.14f+.2f*k
            val trail=if(calm)0f else (pace[1]*depth*.9f).coerceIn(-size.height*.04f,size.height*.04f)
            for(i in 0 until field.size/2) {
                val y=(field[2*i+1]*size.height-(if(calm)0f else s*depth)).mod(size.height)
                val x=field[2*i]*size.width
                rays[4*i]=x;rays[4*i+1]=y
                // A line of length zero is not drawn everywhere, so a resting star keeps a hair of length.
                rays[4*i+2]=x;rays[4*i+3]=y+trail+.5f
            }
            pen.lines(this,rays,field.size*2,tone.copy(.22f+.14f*k),(1.1f+.5f*k).dp.toPx())
        }
    }
}
