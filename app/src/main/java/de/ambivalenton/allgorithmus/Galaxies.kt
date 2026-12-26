package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.*

/*
 * The glossary as a sky to travel through. Every subject is a galaxy of its own kind (Islands.kt), the larger the more
 * terms it holds, every term a star in it. Gas is painted once into pictures that are only tilted and turned afterwards; the stars go to
 * the screen in a few batches. That keeps a frame cheap however many terms the catalog holds.
 */

/** A subject on the map: how well each of its [terms] sits ([stars], 0 to 1) and what the learner knows of the subject. */
internal class Cluster(val subject:String,val stars:FloatArray,val mastery:Mastery,val terms:List<String> = emptyList()) {
    val known=stars.count { it>=Fsrs.RETENTION }
    val studied get()=mastery.seen>0f || stars.any { it>0f }
}
/** What needs the most work comes first. Subjects nobody has touched yet follow in alphabetical order. */
internal fun List<Cluster>.byNeed()=sortedWith(compareBy<Cluster> { !it.studied }.thenBy { if(it.studied)it.mastery.share else 0f }
    .thenBy { if(it.studied)it.mastery.seen else 0f }.thenBy { it.subject.lowercase(java.util.Locale.GERMAN) })

/** How wide a galaxy of [count] terms is, 1 for the largest subject of the catalog. Twice the terms, half as wide again. */
internal fun span(count:Int)=(count/358f).pow(.58f).coerceIn(.34f,1.1f)

/** What a galaxy looks like for one state of learning. The picture itself comes from [Islands] and is shared. */
internal class GalaxyArt(private val stars:FloatArray,val tone:Color,val form:Form,private val fresh:Set<Int> = emptySet()) {
    val share=if(stars.isEmpty())0f else stars.sum()/stars.size
    /** Many stars are drawn finer than few, so a full galaxy stays a galaxy and does not turn into a white patch. */
    val grain=(span(stars.size)*1.25f).coerceIn(.72f,1.15f)*sqrt(110f/stars.size.coerceAtLeast(1)).coerceIn(.62f,1f)
    /** How fast it turns, in radians a second. Small ones are quicker than large ones. */
    val pace=.09f/sqrt(span(stars.size))
    val count=stars.size.coerceAtLeast(1)
    val pale=lerp(tone,Color.White,.62f)
    val halo=lerp(tone,Color.White,.28f)
    /** Pale colours turn white soon when light is added, deep ones can take more. */
    val room=1.15f-.75f*tone.luminance()
    val kin=family(tone).let { listOf(it[5],it[6],it[1]) }
    private var from:Island?=null
    /** Places before turning, as x, y and the sheet they lie on: new terms, fading ones and, in rings from the middle outwards, those that sit. */
    var dust=NONE;var faint=NONE;var bright=List(RINGS) { NONE }
    /** A few of the lit stars are giants with rays of their own. */
    var giants=NONE
    /** Stars that begin to shine right now, from the middle outwards. */
    var born=NONE
    fun settle(island:Island) {
        if(from===island)return
        val groups=List(3+RINGS) { ArrayList<Float>() }
        val lit=ArrayList<Int>()
        for((i,recall) in stars.withIndex()) {
            if(2*i+1>=island.places.size)break
            val x=island.places[2*i];val y=island.places[2*i+1]
            val group=if(recall<=0f)0 else if(recall<Fsrs.RETENTION)1 else if(i in fresh)2 else { lit+=i;3+(sqrt(x*x+y*y)*RINGS).toInt().coerceIn(0,RINGS-1) }
            groups[group]+=x;groups[group]+=y;groups[group]+=island.on[i].toFloat()
        }
        dust=groups[0].toFloatArray();faint=groups[1].toFloatArray();born=groups[2].toFloatArray()
        bright=List(RINGS) { groups[3+it].toFloatArray() }
        // Which star becomes a giant depends on the star, so none of them ever loses its rays when another one is learned.
        giants=lit.filter { hash(it,form.ordinal+91)<.16f }.take(26).flatMap { listOf(island.places[2*it],island.places[2*it+1],island.on[it].toFloat()) }.toFloatArray()
        from=island
    }
    companion object { const val RINGS=5;private val NONE=FloatArray(0) }
    fun island()=Islands.of(form,tone,stars.size)?.also(::settle)
}
@Composable internal fun rememberGalaxy(c:Cluster,fresh:Set<Int> = emptySet()):GalaxyArt {
    val tone=subjectColor(c.subject)
    return remember(c,tone,fresh) { GalaxyArt(c.stars,tone,Form.of(c.subject),fresh) }
}

/**
 * Remembers on this phone which terms have already been seen shining. A star that was learned since the last visit is lit
 * in front of the learner's eyes. A term that has faded is forgotten here, so it is lit again once it is back.
 */
internal class Kindled(private val prefs:android.content.SharedPreferences) {
    private fun lit(c:Cluster)=c.terms.filterIndexed { i,_->c.stars[i]>=Fsrs.RETENTION }.toSet()
    fun fresh(c:Cluster):Set<Int> {
        val known=prefs.getStringSet(c.subject,emptySet()).orEmpty()
        return c.terms.indices.filterTo(HashSet()) { c.stars[it]>=Fsrs.RETENTION && c.terms[it] !in known }
    }
    fun keep(c:Cluster) { val now=lit(c);if(prefs.getStringSet(c.subject,emptySet()).orEmpty()!=now)prefs.edit().putStringSet(c.subject,now).apply() }
}

/** A soft round light and a giant star with its rays, painted once in white and tinted where they are used. */
private object Flares {
    private fun picture(n:Int,light:(Float,Float)->Float)=android.graphics.Bitmap.createBitmap(IntArray(n*n) { k->
        val x=(k%n+.5f)/n*2-1;val y=(k/n+.5f)/n*2-1
        ((light(x,y).coerceIn(0f,1f)*255f+.5f).toInt() shl 24) or 0xffffff
    },n,n,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
    val glow by lazy { picture(64) { x,y-> val d=sqrt(x*x+y*y);(exp(-d*d*7f)*.55f+exp(-d*9f)*.6f)*(1f-smoothstep(.7f,1f,d)) } }
    val giant by lazy { picture(128) { x,y->
        val d=sqrt(x*x+y*y)
        fun ray(along:Float,off:Float,len:Float)=exp(-(off/(.016f+.012f*(1f-abs(along)))).pow(2))*(1f-abs(along)/len).coerceAtLeast(0f).pow(1.8f)
        val s=.7071f
        (ray(x,y,1f)+ray(y,x,1f)+.45f*(ray((x+y)*s,(x-y)*s,.5f)+ray((x-y)*s,(x+y)*s,.5f))+exp(-d*d*150f)*1.4f+exp(-d*8f)*.42f)*(1f-smoothstep(.8f,1f,d))
    } }
}
private fun DrawScope.flare(image:ImageBitmap,x:Float,y:Float,r:Float,color:Color) {
    val d=(2*r).roundToInt()
    if(d>0)drawImage(image,dstOffset=IntOffset((x-r).roundToInt(),(y-r).roundToInt()),dstSize=IntSize(d,d),alpha=color.alpha,
        colorFilter=ColorFilter.tint(color.copy(1f)),blendMode=BlendMode.Plus)
}

/** The pens and point lists of one canvas, used again in every frame. */
internal class StarPen {
    private val paint=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { strokeCap=android.graphics.Paint.Cap.ROUND }
    private val add=android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.ADD)
    private var buffer=FloatArray(512)
    /** Turns, tilts and places the stars of [disc], each with the matrix of its sheet. The result stays valid until the next call. */
    fun place(disc:FloatArray,o:Offset,sheets:List<FloatArray>):FloatArray {
        if(buffer.size<disc.size)buffer=FloatArray(disc.size)
        for(i in 0 until disc.size/3) {
            val x=disc[3*i];val y=disc[3*i+1];val m=sheets[disc[3*i+2].toInt()]
            buffer[2*i]=o.x+m[0]*x+m[1]*y
            buffer[2*i+1]=o.y+m[2]*x+m[3]*y
        }
        return buffer
    }
    /** Points of light that add up where they overlap. */
    fun light(scope:DrawScope,at:FloatArray,count:Int,color:Color,width:Float) {
        paint.xfermode=add
        points(scope,at,count,color,width)
        paint.xfermode=null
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

/**
 * Draws the galaxy around [o], [reach] wide to each side. [t] is in seconds, [power] dims everything together, [dawn] runs
 * from 0 to 1 while the stars in [GalaxyArt.born] light up one after the other.
 */
internal fun DrawScope.galaxy(art:GalaxyArt,pen:StarPen,o:Offset,reach:Float,t:Float,power:Float=1f,dawn:Float=1f) {
    if(reach<1f || power<=.01f)return
    val island=art.island() ?: return
    val form=art.form
    val turn=(t*art.pace).mod(2*PI.toFloat())
    fun spin(s:Plane)=if(s.way==0f)0f else s.way*turn+form.ordinal*1.3f
    val lit=art.share
    val d=(2*reach).roundToInt()
    val at=IntOffset(-d/2,-d/2);val size=IntSize(d,d)
    /** One sheet, tilted and turned about its own axis. [half] is −1 for the far half only, 1 for the near one and 0 for all of it. */
    fun sheet(k:Int,half:Int) {
        val s=form.sheets[k]
        withTransform({
            translate(o.x,o.y);rotate(form.lean,Offset.Zero);scale(1f,form.flat,Offset.Zero);rotate(s.lean,Offset.Zero);scale(1f,s.flat,Offset.Zero)
            if(half!=0)clipRect(-reach,if(half<0)-reach else 0f,reach,if(half<0)0f else reach)
            rotate(spin(s)*180f/PI.toFloat(),Offset.Zero)
        }) {
            drawImage(island.gas[k],dstOffset=at,dstSize=size,alpha=(power*(.94f+.06f*lit)).coerceIn(0f,1f))
            // The more of it sits, the more light the gas itself gives off. It breathes very slowly.
            if(lit>.01f)drawImage(island.gas[k],dstOffset=at,dstSize=size,alpha=(power*(.08f+.40f*lit)*art.room*(.88f+.12f*sin(t*.6f+form.ordinal))).coerceIn(0f,1f),blendMode=BlendMode.Plus)
        }
    }
    for(k in form.sheets.indices)if(form.sheets[k].split)sheet(k,-1)
    for(k in form.sheets.indices)if(!form.sheets[k].split)sheet(k,0)
    for(k in form.sheets.indices)if(form.sheets[k].split)sheet(k,1)
    if(form==Form.BEACON) {
        // Its beams stand still, but bright knots run along them, away from the disc on both sides.
        val a=(form.lean-60f)*PI.toFloat()/180f
        for(i in 0 until 10) {
            val k=(t*.07f+i*.1f).mod(1f)
            val z=(if(i%2==0)1f else -1f)*reach*(.10f+.58f*k)
            flare(Flares.glow,o.x+cos(a)*z,o.y+sin(a)*z,reach*(.05f+.05f*k),art.halo.copy((.75f*sin(PI.toFloat()*k)*power*art.room).coerceIn(0f,1f)))
        }
    }
    if(lit>.01f)flare(Flares.glow,o.x,o.y,reach*form.bulge*2.6f,art.halo.copy((power*.55f*art.room*sqrt(lit)).coerceIn(0f,1f)))
    val m=form.sheets.map { s->
        // The same steps as above, as one matrix.
        val a=spin(s);val b=s.lean*PI.toFloat()/180f;val c=form.lean*PI.toFloat()/180f
        fun tilt(m:FloatArray,by:Float,flat:Float)=floatArrayOf(cos(by)*m[0]-sin(by)*flat*m[2],cos(by)*m[1]-sin(by)*flat*m[3],
            sin(by)*m[0]+cos(by)*flat*m[2],sin(by)*m[1]+cos(by)*flat*m[3])
        tilt(tilt(floatArrayOf(reach*cos(a),-reach*sin(a),reach*sin(a),reach*cos(a)),b,s.flat),c,form.flat)
    }
    val unit=1.dp.toPx()*art.grain
    // What is still to come is there already, as a fine grain of the galaxy's own colour.
    if(art.dust.isNotEmpty())pen.points(this,pen.place(art.dust,o,m),art.dust.size/3*2,art.pale.copy(.42f*power),1.35f*unit)
    if(art.faint.isNotEmpty()) {
        val at=pen.place(art.faint,o,m)
        pen.light(this,at,art.faint.size/3*2,art.tone.copy(.20f*power),5.5f*unit)
        pen.points(this,at,art.faint.size/3*2,art.pale.copy(.85f*power),2f*unit)
    }
    // Where hundreds shine, each one spreads less light. The galaxy keeps its colour even when every term sits.
    // So it does in a disc seen from the side, where they stand close together, and in a pale one.
    val thin=sqrt(95f/art.count).coerceIn(.42f,1f)*(if(form==Form.SOMBRERO).5f else 1f)*(.45f+.6f*art.room).coerceAtMost(1f)
    for((k,ring) in art.bright.withIndex())if(ring.isNotEmpty()) {
        // A soft wave of light runs from the middle to the rim, over and over.
        val shine=.74f+.26f*sin(t*1.25f-k*1.05f+form.ordinal)
        val at=pen.place(ring,o,m)
        val near=art.kin[k%art.kin.size]
        // Many thin layers instead of a few strong ones: the light has no edge.
        val glow=power*shine*thin
        pen.light(this,at,ring.size/3*2,near.copy(.045f*glow),23f*unit)
        pen.light(this,at,ring.size/3*2,near.copy(.05f*glow),17.5f*unit)
        pen.light(this,at,ring.size/3*2,art.tone.copy(.07f*glow),13f*unit)
        pen.light(this,at,ring.size/3*2,art.tone.copy(.11f*glow),9.4f*unit)
        pen.light(this,at,ring.size/3*2,art.tone.copy(.21f*glow),6.4f*unit)
        pen.light(this,at,ring.size/3*2,art.halo.copy(.50f*glow),3.9f*unit)
        pen.points(this,at,ring.size/3*2,Color.White.copy(power),(1.9f+.35f*shine)*unit)
    }
    if(art.giants.isNotEmpty()) {
        val at=pen.place(art.giants,o,m)
        for(i in 0 until art.giants.size/3) {
            // Each one twinkles at its own pace.
            val beat=.5f+.5f*sin(t*(.9f+.8f*hash(i,17))+6.28f*hash(i,18))
            val r=(10f+9f*hash(i,19)+4f*beat)*unit
            flare(Flares.giant,at[2*i],at[2*i+1],r,lerp(art.pale,Color.White,.45f).copy((power*(.55f+.45f*beat)).coerceIn(0f,1f)))
        }
    }
    val born=art.born
    if(born.isNotEmpty()) {
        val at=pen.place(born,o,m)
        val n=born.size/3
        for(i in 0 until n) {
            val p=((dawn-birth(i,n))/LABOUR).coerceIn(0f,1f)
            val x=at[2*i];val y=at[2*i+1]
            if(p<=0f) { drawCircle(art.pale.copy(.42f*power),.7f*unit,Offset(x,y));continue }
            if(p<1f) {
                // It gathers light, flares up with rays and sends out a ring.
                val flash=if(p<.22f)p/.22f else (1f-(p-.22f)/.78f).pow(1.7f)
                flare(Flares.glow,x,y,(10f+26f*flash)*unit,art.tone.copy((.95f*flash*power).coerceIn(0f,1f)))
                flare(Flares.giant,x,y,(9f+30f*flash)*unit,Color.White.copy((flash*power).coerceIn(0f,1f)))
                val q=((p-.16f)/.84f).coerceIn(0f,1f)
                if(q>0f)drawCircle(art.pale.copy(.75f*(1f-q).pow(1.5f)*power),(2f+21f*(1f-(1f-q).pow(2.4f)))*unit,Offset(x,y),style=androidx.compose.ui.graphics.drawscope.Stroke((1.5f*(1f-q)+.2f)*unit))
            }
            flare(Flares.glow,x,y,8.5f*unit*p,art.tone.copy(.62f*p*power))
            drawCircle(Color.White.copy(smoothstep(0f,.2f,p)*power),1.05f*unit,Offset(x,y))
        }
    }
}
/** The part of the whole dawn that one star takes, and when star [i] of [n] begins. */
private const val LABOUR=.34f
private fun birth(i:Int,n:Int)=if(n<2)0f else (1f-LABOUR)*i/(n-1)

/**
 * Where a galaxy lies on the long map, in pixels, and how near it is: near ones overtake the far ones. [reach] is half its
 * width, [half] half the height of its picture; the name follows below.
 */
internal class Berth(val x:Float,val y:Float,val reach:Float,val half:Float,val near:Float,val name:Float)

/** Scatters the galaxies so that they nestle against each other without one covering the name of another. */
internal fun moor(clusters:List<Cluster>,w:Float,widest:Float,label:Float,gap:Float):Pair<List<Berth>,Float> {
    val out=ArrayList<Berth>()
    var side=if(hash(clusters.size,40)<.5f)-1 else 1
    for((i,c) in clusters.withIndex()) {
        val k=span(c.stars.size)
        val form=Form.of(c.subject)
        val reach=widest*k/2
        val half=reach*form.aspect
        // The name needs its room as well, however small the galaxy is.
        val wide=max(reach,label*2.1f)
        val margin=wide+gap*.4f
        val free=(w/2-margin).coerceAtLeast(0f)
        val x=w/2+side*free*(.62f+.38f*hash(i,41))
        side=-side
        var y=half+gap*.4f
        for(o in out) {
            val room=max(o.reach,label*2.1f)+wide-abs(o.x-x)
            if(room<=0f)continue
            // Side by side they may overlap a little in height, one below the other not at all.
            val press=smoothstep(0f,wide*.55f,room)
            y=max(y,o.y+(o.half+label+half+gap*.35f)*(.42f+.58f*press))
        }
        out.lastOrNull()?.let { y=max(y,it.y+max(gap*2.4f,min(it.half,half)*.8f)) }
        out+=Berth(x,y,reach,half,.03f+.10f*k+.03f*hash(i,43),label)
    }
    return out to (out.maxOfOrNull { it.y+it.half+label }?:0f)
}

/**
 * The map of all subjects, scattered over a sky a few screens high. Whatever passes the middle comes closer, new galaxies
 * rise out of the dark at the bottom and old ones fade away at the top, near ones faster than far ones. The names lie in
 * front of the dark, so they stay clear as long as they are on the screen.
 */
@Composable internal fun GalaxyField(clusters:List<Cluster>,scroll:ScrollState,open:(String,TransformOrigin)->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val light=Night.luminance()>.5f
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density=LocalDensity.current
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        val widest=min(w*.84f,h*.52f)
        val label=with(density) { 28.sp.toPx() }
        val gap=with(density) { 14.dp.toPx() }
        val head=label*.5f
        val (spots,deep)=remember(clusters,w,h,label) { moor(clusters,w,widest,label,gap) }
        val length=head+deep+gap
        // The line of focus starts at the first galaxy, rests in the middle and ends at the last one.
        val lead=(spots.firstOrNull()?.y ?: 0f)+head
        val tail=length-(spots.lastOrNull()?.y ?: 0f)-head
        val focus={ s:Float->
            val room=(length-h).coerceAtLeast(0f)
            val ease=h*.7f
            h/2-(h/2-lead).coerceAtLeast(0f)*(1f-s/ease).coerceIn(0f,1f)+(h/2-tail).coerceAtLeast(0f)*(1f-(room-s)/ease).coerceIn(0f,1f)*(if(room>0f)1f else 0f)
        }
        // Place on the screen after the shift of its depth. At the line of focus it lies exactly where it belongs.
        val place={ b:Berth-> val s=scroll.value.toFloat();val f=focus(s);val d=b.y+head-s-f;f+d*(1f+if(calm)0f else b.near) }
        val close={ y:Float-> if(calm)0f else exp(-((y-focus(scroll.value.toFloat()))/(h*.27f)).pow(2)) }
        val sway={ b:Berth,near:Float-> if(calm)0f else (b.x-w/2)*.10f*(near-.5f) }
        // The galaxies need the dark. On a light sky the map is a window into space, like every key of the app.
        if(light)Box(Modifier.fillMaxSize().padding(horizontal=10.dp).background(Deep,androidx.compose.foundation.shape.RoundedCornerShape(30.dp)))
        ParallaxStars(scroll)
        if(clusters.isNotEmpty())LaunchedEffect(spots) {
            // A quiet notch in the hand for every galaxy that passes the middle.
            snapshotFlow { val s=scroll.value.toFloat();val f=focus(s);spots.indices.minBy { abs(spots[it].y+head-s-f) } }
                .distinctUntilChanged().drop(1).collect { fx.notch(.2f) }
        }
        val context=androidx.compose.ui.platform.LocalContext.current
        val kindled=remember { Kindled(context.getSharedPreferences("sky",android.content.Context.MODE_PRIVATE)) }
        val rises=clusters.map { c->key(c.subject) { remember { Animatable(if(calm || scroll.value>0)1f else 0f) } } }
        LaunchedEffect(clusters.size) {
            rises.forEachIndexed { i,rise->if(rise.value<1f)launch { delay(55L*i.coerceAtMost(8));rise.animateTo(1f,spring(.66f,120f,visibilityThreshold=.001f)) } }
        }
        // The edges of the map dissolve into the sky, so no galaxy is ever cut off by a line.
        Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy=CompositingStrategy.Offscreen }.drawWithCache {
            val mask=Brush.verticalGradient(0f to Color.Transparent,.07f to Color.Black,.92f to Color.Black,1f to Color.Transparent)
            onDrawWithContent { drawContent();drawRect(mask,blendMode=BlendMode.DstIn) }
        }.verticalScroll(scroll)) {
            Box(Modifier.fillMaxWidth().height(with(density) { max(length,h).toDp() })) {
                clusters.forEachIndexed { i,c->
                    val spot=spots[i]
                    val rise=rises[i]
                    val seen={ val y=place(spot);smoothstep(-spot.half,-spot.half*.4f,y)*(1f-smoothstep(h+spot.half*.4f,h+spot.half,y)) }
                    key(c.subject) {
                        Galaxy(c,kindled,seen,{ val y=place(spot);rise.value>.9f && y>h*.06f && y<h*.94f },spot.reach,Modifier
                            .offset { IntOffset((spot.x-spot.reach).roundToInt(),(spot.y+head-spot.half).roundToInt()) }
                            .size(with(density) { (2*spot.reach).toDp() },with(density) { (2*spot.half+spot.name).toDp() })
                            .graphicsLayer {
                                val y=place(spot)
                                val near=close(y)
                                transformOrigin=TransformOrigin(.5f,spot.half/(2*spot.half+spot.name))
                                translationY=y-(spot.y+head-scroll.value)
                                translationX=sway(spot,near)
                                val k=(.90f+.16f*near)*(.4f+.6f*rise.value)
                                scaleX=k;scaleY=k
                                alpha=seen()*rise.value.coerceIn(0f,1f)
                            }) { open(c.subject,TransformOrigin(spot.x/w,(place(spot)/h).coerceIn(0f,1f))) }
                    }
                }
            }
        }
        // The names lie above the fading edge: a name is either clear or gone.
        Box(Modifier.fillMaxSize().clearAndSetSemantics {}) {
            clusters.forEachIndexed { i,c->
                val spot=spots[i]
                key(c.subject) {
                    GalaxyName(c,Modifier.layout { measurable,_->
                        val p=measurable.measure(Constraints(maxWidth=w.roundToInt()))
                        layout(0,0) {
                            p.placeWithLayer(0,0) {
                                val y=place(spot)
                                val near=close(y)
                                val k=.90f+.16f*near
                                val top=y+spot.half*k
                                val x=spot.x+sway(spot,near)-p.width/2f
                                translationX=x.coerceIn(gap*1.3f,max(gap*1.3f,w-p.width-gap*1.3f))
                                translationY=top
                                alpha=smoothstep(-p.height*.7f,-p.height*.1f,top)*(1f-smoothstep(h-p.height*.75f,h-p.height*.25f,top))*
                                    // Without its galaxy a name would hang in the sky alone.
                                    smoothstep(-spot.half*.75f,-spot.half*.55f,y)*rises[i].value.coerceIn(0f,1f)
                            }
                        }
                    })
                }
            }
        }
    }
}

/** One subject. Stars learned since the last visit are lit as soon as the galaxy is in view. */
@Composable private fun Galaxy(c:Cluster,kindled:Kindled,seen:()->Float,ready:()->Boolean,reach:Float,modifier:Modifier,click:()->Unit) {
    val clock=LocalNebula.current
    val calm=LocalCalm.current
    val fx=LocalSound.current
    var fresh by remember(c) { mutableStateOf(if(calm)emptySet() else kindled.fresh(c)) }
    val art=rememberGalaxy(c,fresh)
    val pen=remember { StarPen() }
    val dawn=remember(c) { Animatable(0f) }
    val appear=remember(art.form) { Animatable(if(Islands.has(art.form,art.tone,c.stars.size))1f else 0f) }
    LaunchedEffect(c) {
        snapshotFlow { art.island()!=null }.first { it }
        appear.animateTo(1f,tween(if(calm)0 else 420))
        if(fresh.isEmpty()) { kindled.keep(c);return@LaunchedEffect }
        snapshotFlow { ready() }.first { it }
        kindled.keep(c)
        fx.cue(Cue.SPARK)
        // A handful is lit one by one, a great many in one long wave.
        val n=fresh.size
        launch {
            var told=-1
            snapshotFlow { ((dawn.value-LABOUR*.2f)/(1f-LABOUR)*n.coerceAtMost(14)).toInt() }.collect { if(it>told && it<=n.coerceAtMost(14)) { told=it;fx.notch(.35f+.35f*dawn.value) };if(dawn.value>=1f)cancel() }
        }
        dawn.animateTo(1f,tween(900+110*n.coerceAtMost(22),easing=LinearEasing))
        // From now on they are stars like all the others.
        fresh=emptySet()
    }
    val source=remember { MutableInteractionSource() }
    Box(modifier.springy(source).clickable(source,null,role=Role.Button,onClick=click).testTag("galaxy-${c.subject}")
        .semantics(mergeDescendants=true) { contentDescription="${c.subject}, ${c.known} von ${c.stars.size} Begriffen sitzen" }) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f/art.form.aspect)) {
            // Galaxies out of sight cost nothing.
            if(seen()>0f)galaxy(art,pen,center,reach,clock.value,appear.value,dawn.value)
        }
    }
}
/** The name of a subject and how many of its terms sit. Large galaxies have larger names. */
@Composable private fun GalaxyName(c:Cluster,modifier:Modifier) {
    val size=14f+5f*span(c.stars.size)
    Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        BasicText(c.subject,Modifier.weight(1f,false),TextStyle(color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=size.sp,shadow=NameShadow),maxLines=1,softWrap=false)
        Text("${c.known}/${c.stars.size}",color=NebulaInk.copy(.82f),style=numerals.copy(shadow=NameShadow),fontWeight=FontWeight.Medium,fontSize=(size*.70f).sp,lineHeight=(size*.9f).sp,maxLines=1,softWrap=false)
    }
}
/** Dark enough to keep a name readable even in front of the gas of a neighbour. */
private val NameShadow=Shadow(Color(0xe6000000),Offset(0f,1f),12f)

/** Three depths of small stars behind the map. They follow the finger at different speeds and draw out in a fast swipe. */
@Composable private fun ParallaxStars(scroll:ScrollState) {
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val tone=Color.White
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
