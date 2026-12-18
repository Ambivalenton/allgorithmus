package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlin.random.Random

private const val TAU=(2*PI).toFloat()
private val rock=Color(0xff8f8174)
private val frost=Color(0xffd5f1ff)
private val dust=Color(0xffb9a998)
private val ember=Color(0xffff9a4a)

/** Seconds of sky time, running endlessly. With reduced motion the system stands still in a fixed pose. */
@Composable fun orbitClock(pose:Float=21f):State<Float> {
    if(LocalCalm.current)return remember { mutableFloatStateOf(pose) }
    return rememberInfiniteTransition(label="Himmelsuhr").animateFloat(pose,pose+3600f,
        infiniteRepeatable(tween(3_600_000,easing=LinearEasing)),label="Sekunden")
}

/** Surface colour of a body: the field colour, weathered by its kind. */
fun surface(kind:Stop,tone:Color)=when(kind) {
    Stop.SMALL->lerp(tone,rock,.42f)
    Stop.ICE->lerp(tone,frost,.5f)
    Stop.DWARF->lerp(tone,dust,.64f)
    else->tone
}

private fun DrawScope.ringHalf(o:Offset,r:Float,tone:Color,tilt:Float,back:Boolean,alpha:Float) {
    rotate(tilt,o) {
        for((k,w) in listOf(2.25f to .12f,1.85f to .2f)) {
            val box=Size(2*k*r,2*k*r*.3f)
            val corner=o-Offset(box.width/2,box.height/2)
            drawArc(lerp(tone,Color.White,.35f).copy(.75f*alpha),if(back)180f else 0f,180f,false,corner,box,style=Stroke(w*r))
        }
    }
}

/**
 * A body lit by its star: [light] points from the body towards the star. Gas giants carry bands and a storm,
 * ice giants a polar cap, rocky planets craters, dwarf planets a bright plain.
 */
fun DrawScope.planet(o:Offset,r:Float,kind:Stop,tone:Color,light:Offset,rings:Boolean,spin:Float,seed:Int,alpha:Float=1f) {
    val base=surface(kind,tone)
    val tilt=-24f+(seed%7)*7f
    if(rings)ringHalf(o,r,base,tilt,true,alpha)
    drawCircle(Brush.radialGradient(listOf(base.copy(.26f*alpha),Color.Transparent),o,r*2f),r*2f,o)
    val shine=o+light*(r*.42f)
    drawCircle(Brush.radialGradient(listOf(lerp(base,Color.White,.45f),base,lerp(base,Color.Black,.55f)),shine,r*1.6f),r,o,alpha)
    val disk=Path().apply { addOval(Rect(o,r)) }
    clipPath(disk) {
        val rand=Random(seed)
        when(kind) {
            Stop.BIG->rotate(tilt,o) {
                for(i in -4..4) {
                    val band=if(i%2==0)lerp(base,Color.White,.2f) else lerp(base,Color.Black,.22f)
                    drawRect(band.copy(.55f*alpha),Offset(o.x-r,o.y+i*r*.24f-r*.07f),Size(2*r,r*(.1f+.05f*((i+seed).mod(3)))))
                }
                val x=o.x+(((spin+seed*.37f)%1f)*2.8f-1.4f)*r
                drawOval(lerp(base,ember,.45f).copy(.8f*alpha),Offset(x-r*.24f,o.y+r*.18f),Size(r*.48f,r*.24f))
            }
            Stop.ICE->{
                rotate(tilt,o) { for(i in -1..1)drawRect(Color.White.copy(.12f*alpha),Offset(o.x-r,o.y+i*r*.42f-r*.06f),Size(2*r,r*.12f)) }
                drawOval(Color.White.copy(.55f*alpha),Offset(o.x-r*.5f,o.y-r*1.05f),Size(r,r*.42f))
            }
            Stop.SMALL->repeat(3) {
                val c=o+Offset((rand.nextFloat()-.5f)*r*1.2f,(rand.nextFloat()-.5f)*r*1.2f)
                val s=r*(.12f+rand.nextFloat()*.12f)
                drawCircle(Color.Black.copy(.2f*alpha),s,c)
                drawCircle(Color.White.copy(.12f*alpha),s,c+Offset(-s*.25f,-s*.25f),style=Stroke(s*.3f))
            }
            else->drawOval(Color.White.copy(.3f*alpha),Offset(o.x-r*.1f,o.y-r*.05f),Size(r*.7f,r*.55f))
        }
        // Night side: the half turned away from the star.
        drawCircle(Brush.linearGradient(0f to Color.Transparent,.5f to Color.Transparent,1f to Color.Black.copy(.72f*alpha),
            start=o+light*r,end=o-light*r),r,o)
    }
    if(rings)ringHalf(o,r,base,tilt,false,alpha)
}

/** A main-sequence star: corona, slow rays and a limb-darkened disk. */
fun DrawScope.sunDisk(o:Offset,r:Float,tone:Color,t:Float,alpha:Float=1f) {
    drawCircle(Brush.radialGradient(listOf(tone.copy(.46f*alpha),tone.copy(.12f*alpha),Color.Transparent),o,r*2.8f),r*2.8f,o)
    rotate(t*2f,o) {
        for(i in 0 until 12) {
            val a=i*TAU/12
            val d=Offset(cos(a),sin(a))
            val len=r*(if(i%2==0)2.1f else 1.6f)
            drawLine(Brush.linearGradient(listOf(tone.copy(.42f*alpha),Color.Transparent),o+d*r*.8f,o+d*len),o+d*r*.8f,o+d*len,
                r*.22f,StrokeCap.Round)
        }
    }
    drawCircle(Brush.radialGradient(listOf(Color.White,lerp(tone,Color.White,.6f),tone,lerp(tone,Color.Black,.18f)),o,r),r,o,alpha)
    val flicker=.5f+.5f*sin(t*1.1f)
    drawCircle(Color.White.copy(.16f*flicker*alpha),r*.36f,o+Offset(-r*.22f,-r*.2f))
}

/** An unstable red supergiant: it breathes, boils and sheds shells of gas. */
fun DrawScope.giant(o:Offset,r:Float,t:Float,alpha:Float=1f) {
    val tone=Color(StarClass.SUPERGIANT.tone)
    val k=1f+.06f*sin(t*TAU/9f)
    val radius=r*k
    for(i in 0..1) {
        val p=((t/8f)+i*.5f)%1f
        drawCircle(tone.copy((1-p)*.28f*alpha),radius*(1.15f+1.3f*p),o,style=Stroke(radius*.08f*(1-p)))
    }
    drawCircle(Brush.radialGradient(listOf(tone.copy(.55f*alpha),ember.copy(.12f*alpha),Color.Transparent),o,radius*3.2f),radius*3.2f,o)
    drawCircle(Brush.radialGradient(listOf(Color(0xffffd2a0),tone,lerp(tone,Color.Black,.42f)),o,radius),radius,o,alpha)
    clipPath(Path().apply { addOval(Rect(o,radius)) }) {
        repeat(6) { i->
            val a=i*TAU/6+t*.03f
            val c=o+Offset(cos(a),sin(a)*.8f)*radius*(.35f+.15f*(i%3))
            drawCircle(lerp(tone,Color.Black,.35f).copy(.32f*alpha),radius*(.22f+.05f*sin(t*.3f+i)),c)
        }
    }
}

/**
 * A black hole with its accretion disk. The far side of the disk is lensed over the shadow, the side turning
 * towards the viewer shines brighter.
 */
fun DrawScope.hole(o:Offset,r:Float,t:Float,alpha:Float=1f) {
    val hot=Color(0xfffff1c9)
    val warm=Color(0xffffb259)
    drawCircle(Brush.radialGradient(listOf(warm.copy(.22f*alpha),Color(0xff7b5cff).copy(.08f*alpha),Color.Transparent),o,r*5f),r*5f,o)
    val rx=r*3.3f
    val ry=rx*VIEW*.62f
    fun disk(back:Boolean) {
        for(k in 0 until 5) {
            val s=1f-k*.13f
            val box=Size(2*rx*s,2*ry*s)
            val corner=o-Offset(box.width/2,box.height/2)
            val brush=Brush.horizontalGradient(listOf(hot.copy((.95f-k*.12f)*alpha),warm.copy((.65f-k*.1f)*alpha),warm.copy(.25f*alpha)),
                o.x-rx,o.x+rx)
            drawArc(brush,if(back)180f else 0f,180f,false,corner,box,style=Stroke(r*(.34f-k*.04f)))
        }
        val box=Size(2*rx*.84f,2*ry*.84f)
        drawArc(Color.White.copy(.35f*alpha),if(back)180f else 0f,180f,false,o-Offset(box.width/2,box.height/2),box,
            style=Stroke(r*.07f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(r*.5f,r*.9f),-t*r*.8f)))
    }
    disk(true)
    // Lensed image of the far side, bent over the top of the shadow.
    drawArc(Brush.horizontalGradient(listOf(hot.copy(.9f*alpha),warm.copy(.5f*alpha)),o.x-r*1.5f,o.x+r*1.5f),
        195f,150f,false,o-Offset(r*1.5f,r*1.42f),Size(r*3f,r*2.84f),style=Stroke(r*.26f,cap=StrokeCap.Round))
    drawCircle(Color.Black,r,o,alpha)
    drawCircle(hot.copy(.9f*alpha),r*1.04f,o,style=Stroke(r*.09f))
    disk(false)
    drawArc(warm.copy(.35f*alpha),20f,140f,false,o-Offset(r*1.3f,r*1.2f),Size(r*2.6f,r*2.4f),style=Stroke(r*.08f))
}

private class Mote(val radius:Float,val phase:Float,val size:Float,val lift:Float)

/**
 * The system map: bodies on Kepler ellipses around the barycentre, seen slightly from above. Inner planets move
 * faster, eccentric dwarf planets speed up near their star, moons circle their planets. Tapping a body (or, at
 * the centre, a star) calls [select]. [chosen] is the highlighted target, [star] whether the centre is the goal.
 */
@Composable fun Orrery(sky:StarSystem,visited:List<Int>,chosen:Int,star:Boolean,select:(Int)->Unit,modifier:Modifier=Modifier) {
    val clock=orbitClock()
    val time by clock
    val gold=Honey
    val milk=Milk
    val haze=Haze
    val glass=Night
    val measurer=rememberTextMeasurer()
    val motes=remember(sky) {
        val r=Random(sky.system*131+sky.bodies.size)
        if(sky.belt<=0f)emptyList() else List(120) { Mote(sky.belt*(.92f+r.nextFloat()*.16f),r.nextFloat()*TAU,.5f+r.nextFloat()*.9f,(r.nextFloat()-.5f)*.03f) }
    }
    val outlines=remember(sky) { sky.bodies.map { b->List(97) { b.point(it*TAU/96) } } }
    val bounds=remember(sky,outlines) {
        val spots=outlines.flatten()+(if(sky.center==Center.TRINARY)List(36) { project(cos(it*TAU/36)*FAR_STAR,sin(it*TAU/36)*FAR_STAR) } else emptyList())
        Rect(spots.minOf { it.x },spots.minOf { it.y },spots.maxOf { it.x },spots.maxOf { it.y })
    }
    /** Scale and screen position of the barycentre: the orbits fill the canvas, small margins keep bodies whole. */
    fun frame(size:Size,density:Density):Pair<Float,Offset> {
        val mx=with(density) { 24.dp.toPx() }
        val my=with(density) { 30.dp.toPx() }
        val scale=min((size.width-2*mx)/bounds.width,(size.height-2*my)/bounds.height)
        return scale to Offset(size.width/2f,size.height/2f)-bounds.center*scale
    }
    val description="System ${sky.system} · ${sky.center.title} · ${sky.bodies.size} Himmelskörper"
    Canvas(modifier.semantics { contentDescription=description }.pointerInput(sky,visited,star) {
        detectTapGestures { tap->
            val (scale,c)=frame(Size(size.width.toFloat(),size.height.toFloat()),this)
            fun screen(s:Spot)=c+Offset(s.x,s.y)*scale
            if(star) {
                val spots=sky.starSpots(clock.value)
                if(spots.size>1)spots.indices.minByOrNull { (screen(spots[it])-tap).getDistance() }
                    ?.takeIf { (screen(spots[it])-tap).getDistance()<44.dp.toPx() }?.let(select)
            } else {
                sky.bodies.filter { it.index !in visited }.minByOrNull { (screen(it.at(clock.value))-tap).getDistance() }
                    ?.takeIf { (screen(it.at(clock.value))-tap).getDistance()<40.dp.toPx() }?.let { select(it.index) }
            }
        }
    }) {
        val (scale,c)=frame(size,this)
        fun screen(s:Spot)=c+Offset(s.x,s.y)*scale
        val stars=sky.starSpots(time)
        val starAt=stars.map(::screen)
        // Orbits first: faint for open bodies, dashed for visited ones, golden for the target.
        for(b in sky.bodies) {
            val path=Path().apply { outlines[b.index].forEachIndexed { i,s->val p=screen(s);if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) } }
            val target=!star && b.index==chosen
            when {
                target->{
                    drawPath(path,gold.copy(.16f),style=Stroke(5.dp.toPx()))
                    drawPath(path,gold.copy(.8f),style=Stroke(1.4.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(),5.dp.toPx()),-time*4.dp.toPx())))
                }
                b.index in visited->drawPath(path,haze.copy(.16f),style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),6.dp.toPx()))))
                else->drawPath(path,milk.copy(.2f),style=Stroke(1.dp.toPx()))
            }
        }
        if(sky.center==Center.TRINARY) {
            val box=Size(2*FAR_STAR*scale,2*FAR_STAR*VIEW*scale)
            drawOval(Color(sky.stars[2].tone).copy(.14f),c-Offset(box.width/2,box.height/2),box,style=Stroke(1.dp.toPx(),
                pathEffect=PathEffect.dashPathEffect(floatArrayOf(1.dp.toPx(),5.dp.toPx()))))
        }
        fun belt(front:Boolean) {
            for(m in motes) {
                val a=m.phase+TAU*time/(ORBIT_SECONDS*m.radius.pow(1.5f))
                val s=project(cos(a)*m.radius,sin(a)*m.radius,m.lift)
                if((s.depth>=0)!=front)continue
                drawCircle(dust.copy(if(front).62f else .32f),m.size.dp.toPx(),screen(s))
            }
        }
        belt(false)
        class Item(val depth:Float,val draw:()->Unit)
        val items=ArrayList<Item>()
        // The centre: one to three stars, the black hole or the dying giant.
        when(sky.center) {
            Center.HOLE->items+=Item(0f) { hole(c,11.dp.toPx(),time) }
            Center.NOVA->items+=Item(0f) { giant(c,22.dp.toPx(),time) }
            else->sky.stars.forEachIndexed { i,cls->
                val o=starAt[i]
                val r=15.dp.toPx()*cls.size*(if(sky.stars.size>1).8f else 1f)
                items+=Item(stars[i].depth) {
                    sunDisk(o,r,Color(cls.tone),time+i*3f)
                    if(star && sky.stars.size>1 && i==chosen)reticle(o,r+8.dp.toPx(),gold,time)
                }
            }
        }
        if(star && (sky.center==Center.HOLE || sky.center==Center.NOVA || sky.stars.size==1))
            items+=Item(.001f) { reticle(c,(if(sky.center==Center.NOVA)31 else if(sky.center==Center.HOLE)29 else 23).dp.toPx(),gold,time) }
        val nearest=starAt.firstOrNull() ?: c
        for(b in sky.bodies) {
            val s=b.at(time)
            val o=screen(s)
            val done=b.index in visited
            val r=(4.5.dp.toPx()+8.dp.toPx()*b.size)*(1f+.14f*s.depth)
            val lightSource=starAt.minByOrNull { (it-o).getDistance() } ?: nearest
            val light=(lightSource-o).let { d->val l=d.getDistance().coerceAtLeast(1f);Offset(d.x/l,d.y/l) }
            val tone=planetTone(b.field)
            val alpha=if(done).42f else if(star).7f else 1f
            items+=Item(s.depth) {
                // Moons behind the planet, the planet, then moons in front. The target shows its moon orbits.
                val target=!star && b.index==chosen
                val moons=List(b.moonCount) { k->
                    val orbit=MoonOrbit(b,k,r*(1.8f+.62f*k),17f+10f*k)
                    if(target)drawPath(orbit.outline(o),milk.copy(.13f),style=Stroke(.8.dp.toPx()))
                    orbit.at(o,time)
                }
                val moonSize=max(1.4.dp.toPx(),r*.17f)
                for((p,d) in moons)if(d<0)drawCircle(lerp(milk,haze,.35f).copy(alpha*.8f),moonSize,p)
                planet(o,r,b.kind,tone,light,b.rings,time/(34f+b.size*12f),b.index*7+sky.system,alpha)
                for((p,d) in moons)if(d>=0)drawCircle(milk.copy(alpha),moonSize,p)
                if(done) {
                    val badge=o+Offset(r*.85f,-r*.85f)
                    drawCircle(glass.copy(.9f),5.dp.toPx(),badge)
                    drawPath(Path().apply { moveTo(badge.x-2.4.dp.toPx(),badge.y);lineTo(badge.x-.6.dp.toPx(),badge.y+1.8.dp.toPx());lineTo(badge.x+2.6.dp.toPx(),badge.y-2.dp.toPx()) },
                        haze,style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round))
                }
                if(!star && b.index==chosen) {
                    reticle(o,r+9.dp.toPx(),gold,time)
                    val text=measurer.measure(b.name.uppercase(),TextStyle(color=milk,fontFamily=Display,fontWeight=FontWeight.SemiBold,
                        fontSize=10.sp,letterSpacing=1.sp))
                    val w=text.size.width+14.dp.toPx()
                    val h=text.size.height+6.dp.toPx()
                    val gap=r+13.dp.toPx()
                    val above=if(s.y<0)o.y-gap-h>0 else o.y+gap+h>size.height
                    val top=if(above)o.y-gap-h else o.y+gap
                    val left=(o.x-w/2).coerceIn(2.dp.toPx(),size.width-w-2.dp.toPx())
                    drawRoundRect(glass.copy(.82f),Offset(left,top),Size(w,h),CornerRadius(h/2))
                    drawRoundRect(gold.copy(.6f),Offset(left,top),Size(w,h),CornerRadius(h/2),style=Stroke(1.dp.toPx()))
                    drawText(text,topLeft=Offset(left+7.dp.toPx(),top+3.dp.toPx()))
                }
            }
        }
        items.sortedBy { it.depth }.forEach { it.draw() }
        belt(true)
    }
}

/**
 * A moon on its own small Kepler ellipse with the planet in a focus, seen from the same height as the system.
 * Eccentricity, orientation and phase follow from the planet, so every moon keeps its orbit.
 */
private class MoonOrbit(b:Body,k:Int,val reach:Float,val period:Float) {
    val e=.04f+((b.index*31+k*17+b.field*7)%9)*.02f
    val turn=b.periapsis*1.7f+k*1.9f
    val start=b.phase*3f+k*2.1f
    private fun spot(o:Offset,anomaly:Float):Pair<Offset,Float> {
        val px=reach*(cos(anomaly)-e)
        val py=reach*sqrt(1-e*e)*sin(anomaly)
        val x=px*cos(turn)-py*sin(turn)
        val y=px*sin(turn)+py*cos(turn)
        return o+Offset(x,y*VIEW) to y
    }
    /** Position and depth (positive: in front of the planet). */
    fun at(o:Offset,time:Float)=spot(o,kepler(start+TAU*time/period,e))
    fun outline(o:Offset)=Path().apply {
        for(i in 0..48) { val p=spot(o,i*TAU/48).first; if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) }
        close()
    }
}

/** The targeting ring of the game: a turning dashed circle with four ticks. */
fun DrawScope.reticle(o:Offset,r:Float,color:Color,t:Float) {
    val pulse=.5f+.5f*sin(t*1.6f)
    drawCircle(color.copy(.12f+.1f*pulse),r+3.dp.toPx()*pulse,o)
    rotate(t*12f,o) {
        drawCircle(color,r,o,style=Stroke(1.6.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(r*.42f,r*.36f))))
    }
    for(i in 0 until 4) {
        val a=i*TAU/4+TAU/8
        val d=Offset(cos(a),sin(a))
        drawLine(color,o+d*(r+2.dp.toPx()),o+d*(r+6.dp.toPx()),2.dp.toPx(),StrokeCap.Round)
    }
}

/** The opponent of a landing: the body with its rings and moons, lit from the upper left. */
@Composable fun BodyPortrait(body:Body,modifier:Modifier=Modifier) {
    val time by orbitClock()
    val milk=Milk
    val haze=Haze
    Canvas(modifier.semantics { contentDescription="${body.kind.title} ${body.name}" }) {
        val o=Offset(size.width/2,size.height/2)
        val r=size.minDimension*(.17f+.12f*body.size)
        val light=Offset(-.62f,-.78f)
        val moons=List(body.moonCount) { k->
            val orbit=MoonOrbit(body,k,r*(1.55f+.34f*k),20f+9f*k)
            drawPath(orbit.outline(o),milk.copy(.14f),style=Stroke(.8.dp.toPx()))
            orbit.at(o,time)
        }
        for((p,d) in moons)if(d<0)drawCircle(lerp(milk,haze,.4f),r*.13f,p)
        planet(o,r,body.kind,planetTone(body.field),light,body.rings,time/40f,body.index*7)
        for((p,d) in moons)if(d>=0)drawCircle(milk,r*.13f,p)
    }
}

/** The singularity as an opponent. */
@Composable fun HolePortrait(modifier:Modifier=Modifier) {
    val time by orbitClock()
    Canvas(modifier.semantics { contentDescription="Schwarzes Loch" }) { hole(Offset(size.width/2,size.height/2),size.minDimension*.15f,time) }
}

/** The star after the win: a flash, an expanding shell and a pulsar left behind. */
@Composable fun Supernova(modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val burst=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(Unit) { if(!calm)burst.animateTo(1f,tween(2600,easing=FastOutSlowInEasing)) }
    val time by orbitClock()
    Canvas(modifier.semantics { contentDescription="Supernova" }) {
        val o=Offset(size.width/2,size.height/2)
        val p=burst.value
        val reach=size.minDimension*.62f
        val flash=(1f-p*2.2f).coerceIn(0f,1f)
        drawCircle(Color.White.copy(.85f*flash),reach*(.2f+.8f*p),o)
        drawCircle(Brush.radialGradient(listOf(Color.Transparent,Color(0xff9cc6ff).copy(.55f*(1-p*.6f)),Color(0xffff6b4f).copy(.35f*(1-p*.5f)),Color.Transparent),
            o,reach*(.25f+.75f*p)),reach*(.25f+.75f*p),o)
        drawCircle(Color(0xffffd2a0).copy(.6f*(1-p*.5f)),reach*(.22f+.7f*p),o,style=Stroke(2.dp.toPx()+6.dp.toPx()*(1-p)))
        if(p>.35f) {
            val a=(p-.35f)/.65f
            drawCircle(Color.White.copy(a),3.dp.toPx(),o)
            rotate(time*90f,o) {
                for(s in listOf(-1f,1f))drawLine(Brush.linearGradient(listOf(Color(0xff9cc6ff).copy(.8f*a),Color.Transparent),o,o+Offset(0f,s*reach*.5f)),
                    o,o+Offset(0f,s*reach*.5f),2.dp.toPx(),StrokeCap.Round)
            }
        }
    }
}
