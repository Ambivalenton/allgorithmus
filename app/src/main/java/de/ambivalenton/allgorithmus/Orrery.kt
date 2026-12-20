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

private val ink=Color(0xff1e1937)

/** The colour of a body is the colour of its subject; the kind only adds a hint of rock, frost or dust. */
fun surface(kind:Stop,tone:Color)=when(kind) {
    Stop.SMALL->lerp(tone,rock,.12f)
    Stop.ICE->lerp(tone,frost,.16f)
    Stop.DWARF->lerp(tone,dust,.18f)
    else->tone
}

/** A bold two-tone ring band, split into the half behind the planet and the half in front of it. */
private fun DrawScope.ringBand(o:Offset,r:Float,tone:Color,tilt:Float,back:Boolean,alpha:Float) {
    rotate(tilt,o) {
        for((k,w,c) in listOf(Triple(2.15f,.2f,lerp(tone,Color.White,.5f)),Triple(1.72f,.16f,lerp(tone,ink,.25f)))) {
            val box=Size(2*k*r,2*k*r*.32f)
            val corner=o-Offset(box.width/2,box.height/2)
            drawArc(c.copy(.92f*alpha),if(back)180f else 0f,180f,false,corner,box,style=Stroke(w*r,cap=StrokeCap.Round))
        }
    }
}

/**
 * A body in the playful style of the game: a glossy toy ball in its subject colour with a hard-edged shadow on
 * the side away from its star ([light] points towards it), a rim light and a shine. Gas giants carry wavy bands
 * and a storm, ice giants a snow cap and a sparkle, rocky planets cartoon craters, dwarf planets a bright heart.
 */
fun DrawScope.planet(o:Offset,r:Float,kind:Stop,tone:Color,light:Offset,rings:Boolean,spin:Float,seed:Int,alpha:Float=1f) {
    val base=surface(kind,tone)
    val deep=lerp(base,ink,.55f)
    val bright=lerp(base,Color.White,.55f)
    val tilt=-22f+(seed%7)*6f
    if(rings)ringBand(o,r,base,tilt,true,alpha)
    drawCircle(base.copy(.2f*alpha),r*1.5f,o)
    drawCircle(base,r,o,alpha)
    val disk=Path().apply { addOval(Rect(o,r)) }
    clipPath(disk) {
        val rand=Random(seed)
        when(kind) {
            Stop.BIG->rotate(tilt,o) {
                // Wavy bands drift slowly around the giant.
                for(i in -3..3) {
                    val y=o.y+i*r*.3f
                    val wave=Path().apply {
                        moveTo(o.x-r*1.2f,y)
                        var x=-1.2f
                        while(x<1.2f) {
                            val nx=x+.3f
                            quadraticTo(o.x+(x+.15f)*r,y+(if(((x*10).toInt()+i).mod(2)==0)1 else -1)*r*.07f,o.x+nx*r,y)
                            x=nx
                        }
                    }
                    drawPath(wave,(if(i%2==0)bright else deep).copy(.5f*alpha),style=Stroke(r*(.1f+.04f*((i+seed).mod(3)))))
                }
                val x=o.x+(((spin+seed*.37f)%1f)*2.8f-1.4f)*r
                drawOval(lerp(base,ember,.55f).copy(.9f*alpha),Offset(x-r*.26f,o.y+r*.16f),Size(r*.52f,r*.28f))
                drawOval(bright.copy(.7f*alpha),Offset(x-r*.26f,o.y+r*.16f),Size(r*.52f,r*.28f),style=Stroke(r*.05f))
            }
            Stop.ICE->{
                rotate(tilt,o) { for(i in -1..1)drawRect(Color.White.copy(.16f*alpha),Offset(o.x-r,o.y+i*r*.44f-r*.05f),Size(2*r,r*.1f)) }
                drawOval(Color.White.copy(.85f*alpha),Offset(o.x-r*.55f,o.y-r*1.1f),Size(r*1.1f,r*.52f))
            }
            Stop.SMALL->repeat(3) {
                val c=o+Offset((rand.nextFloat()-.5f)*r*1.1f,(rand.nextFloat()-.5f)*r*1.1f)
                val s=r*(.14f+rand.nextFloat()*.1f)
                drawCircle(deep.copy(.55f*alpha),s,c)
                drawArc(bright.copy(.8f*alpha),200f,140f,false,c-Offset(s,s),Size(2*s,2*s),style=Stroke(s*.32f,cap=StrokeCap.Round))
            }
            else->{
                // A bright heart-shaped plain, the way the dwarf planets of picture books look.
                val h=r*.34f
                val c=o+Offset(r*.12f,r*.1f)
                drawPath(Path().apply {
                    moveTo(c.x,c.y+h*.9f)
                    cubicTo(c.x-h*1.4f,c.y,c.x-h*.6f,c.y-h,c.x,c.y-h*.35f)
                    cubicTo(c.x+h*.6f,c.y-h,c.x+h*1.4f,c.y,c.x,c.y+h*.9f)
                    close()
                },bright.copy(.85f*alpha))
                repeat(4) { drawCircle(deep.copy(.4f*alpha),r*.07f,o+Offset((rand.nextFloat()-.5f)*r*1.4f,(rand.nextFloat()-.5f)*r*1.4f)) }
            }
        }
        // Cartoon shading: a hard edge between day and night instead of a soft gradient.
        val day=Path().apply { addOval(Rect(o+light*r*.42f,r*1.08f)) }
        clipPath(day,ClipOp.Difference) { drawRect(deep.copy(.62f*alpha),o-Offset(r,r),Size(2*r,2*r)) }
    }
    // Rim light on the day side, a thin outline, and a glossy shine.
    val angle=Math.toDegrees(atan2(light.y,light.x).toDouble()).toFloat()
    drawArc(bright.copy(.75f*alpha),angle-55f,110f,false,o-Offset(r*.9f,r*.9f),Size(r*1.8f,r*1.8f),style=Stroke(r*.12f,cap=StrokeCap.Round))
    drawCircle(deep.copy(.7f*alpha),r,o,style=Stroke(max(1f,r*.07f)))
    val shine=o+light*r*.5f
    drawOval(Color.White.copy(.85f*alpha),shine-Offset(r*.2f,r*.12f),Size(r*.4f,r*.24f))
    drawCircle(Color.White.copy(.9f*alpha),r*.07f,shine+Offset(r*.26f,r*.14f))
    if(rings)ringBand(o,r,base,tilt,false,alpha)
}

/** A moon: a small glossy ball in a lighter shade of its planet's subject colour. */
fun DrawScope.moon(p:Offset,s:Float,tone:Color,light:Offset,alpha:Float=1f) {
    drawCircle(tone.copy(alpha),s,p)
    drawCircle(lerp(tone,ink,.5f).copy(.55f*alpha),s,p,style=Stroke(max(.8f,s*.22f)))
    drawCircle(Color.White.copy(.85f*alpha),s*.36f,p+light*s*.38f)
}

/**
 * An unstable red supergiant: it breathes, boils and sheds shells of gas. Without its [core] only the shells and
 * the glow are drawn, for the rival's face to sit inside.
 */
fun DrawScope.giant(o:Offset,r:Float,t:Float,alpha:Float=1f,core:Boolean=true) {
    val tone=Color(StarClass.SUPERGIANT.tone)
    val k=1f+.06f*sin(t*TAU/9f)
    val radius=r*k
    for(i in 0..1) {
        val p=((t/8f)+i*.5f)%1f
        drawCircle(tone.copy((1-p)*.28f*alpha),radius*(1.15f+1.3f*p),o,style=Stroke(radius*.08f*(1-p)))
    }
    drawCircle(Brush.radialGradient(listOf(tone.copy(.55f*alpha),ember.copy(.12f*alpha),Color.Transparent),o,radius*3.2f),radius*3.2f,o)
    if(!core)return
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
fun DrawScope.hole(o:Offset,r:Float,t:Float,alpha:Float=1f,face:Boolean=true) {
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
    if(face) {
        // The singularity watches from inside its shadow: two glowing eyes under stern brows, blinking now and then.
        val open=if((t%7f)>6.8f).2f else 1f
        for(side in listOf(-1f,1f)) {
            val e=o+Offset(side*r*.36f,-r*.05f)
            drawOval(Color(0xffb69cff).copy(.95f*alpha),e-Offset(r*.15f,r*.12f*open),Size(r*.3f,r*.24f*open))
            drawLine(Color(0xffb69cff).copy(.8f*alpha),e+Offset(-side*r*.2f,-r*.28f),e+Offset(side*r*.18f,-r*.18f),r*.08f,StrokeCap.Round)
        }
    }
    disk(false)
    drawArc(warm.copy(.35f*alpha),20f,140f,false,o-Offset(r*1.3f,r*1.2f),Size(r*2.6f,r*2.4f),style=Stroke(r*.08f))
}

private class Mote(val radius:Float,val phase:Float,val size:Float,val lift:Float)

/**
 * The system map: bodies on Kepler ellipses around the barycentre, seen slightly from above. Inner planets move
 * faster, eccentric dwarf planets speed up near their star, moons circle their planets. Tapping a body (or, at
 * the centre, a star) calls [select]. [chosen] is the highlighted target, [star] whether the centre is the goal.
 */
@Composable fun Orrery(sky:StarSystem,visited:List<Int>,chosen:Int,star:Boolean,select:(Int)->Unit,modifier:Modifier=Modifier,
                       rivals:List<Int> = emptyList(),flight:()->Float={0f}) {
    val clock=orbitClock()
    val time by clock
    val fx=LocalSound.current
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
    // Changing the target glides: the reticle, the course and the golden orbit move from the old target to the new
    // one instead of jumping, whether the change came from a tap or from the arrow keys.
    val calm=LocalCalm.current
    val swap=remember(sky,star) { Animatable(1f) }
    var from by remember(sky,star) { mutableIntStateOf(chosen) }
    var to by remember(sky,star) { mutableIntStateOf(chosen) }
    LaunchedEffect(chosen,sky,star) {
        if(chosen!=to) {
            from=to
            to=chosen
            if(calm)swap.snapTo(1f) else { swap.snapTo(0f);swap.animateTo(1f,tween(560,easing=FastOutSlowInEasing)) }
        }
    }
    val description="System ${sky.system} · ${sky.center.title} · ${sky.bodies.size} Himmelskörper"
    Canvas(modifier.semantics { contentDescription=description }.pointerInput(sky,visited,star) {
        detectTapGestures { tap->
            val (scale,c)=frame(Size(size.width.toFloat(),size.height.toFloat()),this)
            fun screen(s:Spot)=c+Offset(s.x,s.y)*scale
            if(star) {
                val spots=sky.starSpots(clock.value)
                if(spots.size>1)spots.indices.minByOrNull { (screen(spots[it])-tap).getDistance() }
                    ?.takeIf { (screen(spots[it])-tap).getDistance()<44.dp.toPx() }?.let { fx.cue(Cue.TAP);select(it) }
            } else {
                sky.bodies.filter { it.index !in visited }.minByOrNull { (screen(it.at(clock.value))-tap).getDistance() }
                    ?.takeIf { (screen(it.at(clock.value))-tap).getDistance()<40.dp.toPx() }?.let { fx.cue(Cue.TAP);select(it.index) }
            }
        }
    }) {
        val (scale,c)=frame(size,this)
        fun screen(s:Spot)=c+Offset(s.x,s.y)*scale
        val glide=swap.value
        val stars=sky.starSpots(time)
        val starAt=stars.map(::screen)
        // Orbits first: faint for open bodies, dashed for visited ones, golden for the target.
        for(b in sky.bodies) {
            val path=Path().apply { outlines[b.index].forEachIndexed { i,s->val p=screen(s);if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) } }
            // The golden orbit fades from the old target to the new one.
            val lit=when { star->0f; b.index==to && b.index==from->1f; b.index==to->glide; b.index==from->1f-glide; else->0f }
            when {
                lit>.01f->{
                    drawPath(path,milk.copy(.17f*(1f-lit)),style=Stroke(1.dp.toPx()))
                    drawPath(path,gold.copy(.16f*lit),style=Stroke(5.dp.toPx()))
                    drawPath(path,gold.copy(.8f*lit),style=Stroke(1.4.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(),5.dp.toPx()),-time*4.dp.toPx())))
                }
                b.index in visited->drawPath(path,haze.copy(.16f),style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),6.dp.toPx()))))
                else->{
                    drawPath(path,milk.copy(.17f),style=Stroke(1.dp.toPx()))
                    // A glint runs along every open orbit, slower on the outer ones, like light on a wire.
                    val length=PathMeasure().apply { setPath(path,false) }.length
                    if(length>0f) {
                        val glint=length*.09f
                        val speed=length/(26f+b.index*9f)
                        drawPath(path,milk.copy(.38f),style=Stroke(1.6.dp.toPx(),cap=StrokeCap.Round,
                            pathEffect=PathEffect.dashPathEffect(floatArrayOf(glint,length-glint),-(time*speed+b.index*length*.37f)%length)))
                    }
                }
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
        // Every star is its rival: a face in the rival's subject colour, the glow of the star's spectral class.
        fun face(i:Int)=rivals.getOrNull(i) ?: -1
        when(sky.center) {
            Center.HOLE->items+=Item(0f) { hole(c,12.dp.toPx(),time) }
            Center.NOVA->items+=Item(0f) {
                giant(c,20.dp.toPx(),time,core=false)
                boss(c,21.dp.toPx(),face(0),spin=time/40f,blink=(time%6f)>5.85f)
            }
            else->sky.stars.forEachIndexed { i,cls->
                val o=starAt[i]
                val r=18.dp.toPx()*(.75f+.25f*cls.size)*(if(sky.stars.size>1).78f else 1f)
                items+=Item(stars[i].depth) {
                    boss(o,r,face(i),spin=time/(36f+i*7f),blink=((time+i*2.3f)%6f)>5.85f,glow=Color(cls.tone))
                }
            }
        }
        if(star && (sky.center==Center.HOLE || sky.center==Center.NOVA || sky.stars.size==1))
            items+=Item(.001f) { reticle(c,(if(sky.center==Center.NOVA)31 else if(sky.center==Center.HOLE)30 else 27).dp.toPx(),gold,time) }
        val nearest=starAt.firstOrNull() ?: c
        // The caption of the target is drawn last, above every body and the rocket: no planet ever covers the text.
        var caption:(()->Unit)?=null
        for(b in sky.bodies) {
            val s=b.at(time)
            val o=screen(s)
            val done=b.index in visited
            // Bodies breathe a little, each in its own rhythm: the system is alive, not a diagram.
            val r=(4.5.dp.toPx()+8.dp.toPx()*b.size)*(1f+.14f*s.depth)*(1f+.035f*sin(time*1.15f+b.index*1.7f))
            val lightSource=starAt.minByOrNull { (it-o).getDistance() } ?: nearest
            val light=(lightSource-o).let { d->val l=d.getDistance().coerceAtLeast(1f);Offset(d.x/l,d.y/l) }
            val tone=b.subject.color
            val alpha=if(done).42f else if(star).7f else 1f
            items+=Item(s.depth) {
                // Moons behind the planet, the planet, then moons in front. The target shows its moon orbits.
                val target=!star && b.index==chosen
                val moons=List(b.moonCount) { k->
                    val orbit=MoonOrbit(b,k,r*(1.8f+.62f*k),17f+10f*k)
                    if(target)drawPath(orbit.outline(o),milk.copy(.13f),style=Stroke(.8.dp.toPx()))
                    orbit.at(o,time)
                }
                val moonSize=max(1.8.dp.toPx(),r*.2f)
                val moonTone=lerp(tone,milk,.45f)
                for((p,d) in moons)if(d<0)moon(p,moonSize,lerp(moonTone,haze,.3f),light,alpha*.85f)
                planet(o,r,b.kind,tone,light,b.rings,time/(34f+b.size*12f),b.index*7+sky.system,alpha)
                for((p,d) in moons)if(d>=0)moon(p,moonSize,moonTone,light,alpha)
                if(done) {
                    val badge=o+Offset(r*.85f,-r*.85f)
                    drawCircle(glass.copy(.9f),5.dp.toPx(),badge)
                    drawPath(Path().apply { moveTo(badge.x-2.4.dp.toPx(),badge.y);lineTo(badge.x-.6.dp.toPx(),badge.y+1.8.dp.toPx());lineTo(badge.x+2.6.dp.toPx(),badge.y-2.dp.toPx()) },
                        haze,style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round))
                }
                if(!star && b.index==chosen) {
                    // The subject, not the name: it tells at a glance what this landing trains.
                    val text=measurer.measure(b.subject.title,TextStyle(color=tone,fontFamily=Prose,fontWeight=FontWeight.Bold,
                        fontSize=11.sp,letterSpacing=.2.sp))
                    val w=text.size.width+14.dp.toPx()
                    val h=text.size.height+6.dp.toPx()
                    val gap=r+13.dp.toPx()
                    val above=if(s.y<0)o.y-gap-h>0 else o.y+gap+h>size.height
                    val top=if(above)o.y-gap-h else o.y+gap
                    val left=(o.x-w/2).coerceIn(2.dp.toPx(),size.width-w-2.dp.toPx())
                    // The caption appears once the reticle has nearly arrived.
                    val show=((glide-.55f)/.45f).coerceIn(0f,1f)
                    caption={
                        drawRoundRect(glass.copy(.88f*show),Offset(left,top),Size(w,h),CornerRadius(h/2))
                        drawRoundRect(tone.copy(.75f*show),Offset(left,top),Size(w,h),CornerRadius(h/2),style=Stroke(1.2.dp.toPx()))
                        drawText(text,topLeft=Offset(left+7.dp.toPx(),top+3.dp.toPx()),alpha=show)
                    }
                }
            }
        }
        items.sortedBy { it.depth }.forEach { it.draw() }
        belt(true)
        // Where a target is and how big its reticle is; the glide runs between the old and the new one.
        fun aim(i:Int):Pair<Offset,Float>?=when {
            star && sky.center!=Center.HOLE && sky.center!=Center.NOVA && starAt.size>1->starAt.getOrNull(i)?.let { o->
                val cls=sky.stars[i]
                o to 18.dp.toPx()*(.75f+.25f*cls.size)*.78f+8.dp.toPx()
            }
            star->null
            else->sky.bodies.getOrNull(i)?.let { b->
                val sp=b.at(time)
                screen(sp) to (4.5.dp.toPx()+8.dp.toPx()*b.size)*(1f+.14f*sp.depth)+9.dp.toPx()
            }
        }
        val end=aim(to)
        val start=aim(from) ?: end
        val target=if(end!=null && start!=null)lerp(start.first,end.first,glide) to (start.second+(end.second-start.second)*glide) else null
        if(target!=null)reticle(target.first,target.second,gold,time)
        // The rocket waits where the last landing was (or at the edge of the system) and shows its course to the target.
        val goal=when {
            target!=null->target.first
            star->c
            else->null
        }
        if(goal!=null) {
            val from=visited.lastOrNull()?.let { i->sky.bodies.getOrNull(i)?.let { screen(it.at(time))+Offset(14.dp.toPx(),-14.dp.toPx()) } }
                ?: Offset(24.dp.toPx(),22.dp.toPx())
            course(from,goal,gold,time,flight())
        }
        caption?.invoke()
    }
}

/**
 * The flight path to the target, a curved dashed line that flows forward, and the rocket at its start. While
 * [flight] runs from 0 to 1 the rocket flies the course: it speeds up, leaves a fading trail, swings into the
 * target's direction and shrinks as it reaches the planet.
 */
internal fun DrawScope.course(from:Offset,to:Offset,color:Color,t:Float,flight:Float=0f,stop:Float=20f) {
    val d=to-from
    val l=d.getDistance()
    // Right beside the target there is no course to show, only the waiting rocket.
    if(l<30.dp.toPx()) { rocket(from,-PI.toFloat()/4,t);return }
    val normal=Offset(-d.y/l.coerceAtLeast(1f),d.x/l.coerceAtLeast(1f))
    val bend=from+d*.5f+normal*(l*.22f)
    // Stop short of the target so the line ends at the reticle, not inside the planet.
    val end=to-(to-bend)*(stop.dp.toPx()/(to-bend).getDistance().coerceAtLeast(1f))
    fun at(k:Float)=from*((1-k)*(1-k))+bend*(2*(1-k)*k)+end*(k*k)
    fun tangent(k:Float)=(bend-from)*(2*(1-k))+(end-bend)*(2*k)
    val k=flightEase(flight)
    if(flight<=0f) {
        val path=Path().apply { moveTo(from.x,from.y);quadraticTo(bend.x,bend.y,end.x,end.y) }
        drawPath(path,color.copy(.55f),style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round,
            pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),7.dp.toPx()),-t*14.dp.toPx())))
        rocket(from,atan2(bend.y-from.y,bend.x-from.x),t)
        return
    }
    // The part still ahead stays dashed; behind the rocket a trail of sparks fades out.
    val ahead=Path().apply { for(i in 0..24) { val p=at(k+(1-k)*i/24f); if(i==0)moveTo(p.x,p.y) else lineTo(p.x,p.y) } }
    drawPath(ahead,color.copy(.55f*(1-k)),style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round,
        pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),7.dp.toPx()),-t*14.dp.toPx())))
    for(i in 1..14) {
        val back=k-i*.018f
        if(back<0f)break
        drawCircle(lerp(Color(0xffffd27a),Color(0xffff6476),i/14f).copy(.7f*(1f-i/14f)),(2.6f-.14f*i).dp.toPx(),at(back))
    }
    val dir=tangent(k)
    // The rocket grows a little in the middle of its flight and sinks into the planet at the end.
    val scale=1f+.5f*sin(PI.toFloat()*k)-.55f*((k-.82f)/.18f).coerceIn(0f,1f)
    rocket(at(k),atan2(dir.y,dir.x),t,scale)
}
/** Starts gently, cruises, and brakes before the arrival. */
internal fun flightEase(x:Float):Float {
    val c=x.coerceIn(0f,1f)
    return c*c*(3-2*c)
}

/** A small rocket: a cream hull with a blue window, red fins and a flickering flame. [heading] in radians. */
fun DrawScope.rocket(o:Offset,heading:Float,t:Float,scale:Float=1f,thrust:Float=1f) {
    val u=1.dp.toPx()*scale
    rotate(Math.toDegrees(heading.toDouble()).toFloat()+90f,o) {
        val flame=(7f+2.5f*sin(t*23f)+1.5f*sin(t*37f))*thrust
        if(thrust>0f)drawPath(Path().apply { moveTo(o.x-3*u,o.y+6*u);quadraticTo(o.x,o.y+(6+flame*2)*u,o.x+3*u,o.y+6*u);close() },
            Brush.verticalGradient(listOf(Color(0xffffd27a),Color(0xffff6476).copy(.0f)),o.y+5*u,o.y+(6+flame*1.6f)*u))
        drawPath(Path().apply { moveTo(o.x-4.5f*u,o.y+5*u);lineTo(o.x-7*u,o.y+9*u);lineTo(o.x-2*u,o.y+6.5f*u);close() },Color(0xffff6476))
        drawPath(Path().apply { moveTo(o.x+4.5f*u,o.y+5*u);lineTo(o.x+7*u,o.y+9*u);lineTo(o.x+2*u,o.y+6.5f*u);close() },Color(0xffff6476))
        drawPath(Path().apply {
            moveTo(o.x,o.y-10*u)
            cubicTo(o.x+5*u,o.y-6*u,o.x+5*u,o.y+2*u,o.x+3.5f*u,o.y+7*u)
            lineTo(o.x-3.5f*u,o.y+7*u)
            cubicTo(o.x-5*u,o.y+2*u,o.x-5*u,o.y-6*u,o.x,o.y-10*u)
            close()
        },Color(0xfff3eee5))
        drawCircle(Color(0xff62c6ff),1.8f*u,Offset(o.x,o.y-3*u))
    }
}

/**
 * A moon on its own small Kepler ellipse with the planet in a focus, seen from the same height as the system.
 * Eccentricity, orientation and phase follow from the planet, so every moon keeps its orbit.
 */
private class MoonOrbit(b:Body,k:Int,val reach:Float,val period:Float) {
    val e=.04f+((b.index*31+k*17+b.subject.ordinal*7)%9)*.02f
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
        val tone=body.subject.color
        val moonTone=lerp(tone,milk,.45f)
        val moons=List(body.moonCount) { k->
            val orbit=MoonOrbit(body,k,r*(1.55f+.34f*k),20f+9f*k)
            drawPath(orbit.outline(o),milk.copy(.14f),style=Stroke(.8.dp.toPx()))
            orbit.at(o,time)
        }
        for((p,d) in moons)if(d<0)moon(p,r*.15f,lerp(moonTone,haze,.3f),light,.85f)
        planet(o,r,body.kind,tone,light,body.rings,time/40f,body.index*7)
        for((p,d) in moons)if(d>=0)moon(p,r*.15f,moonTone,light)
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
