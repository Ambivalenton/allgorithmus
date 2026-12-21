package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/*
 * Every pilot flies a rocket of their own, with its own hull, fins, window and markings. One drawing serves every
 * size: the small ship on the star map, in orbit and on the fight stage, and the close-up on the start page, where
 * seams, rivets, scratches and the light on the metal show. The drawing works in design units: the window sits at
 * (0,0) with an outer radius of [WINDOW], the nose points up to about y -50, the fins end near y 54.
 */

/** Outer radius of the window ring and radius of the glass, in design units. */
const val WINDOW=10f
const val GLASS=8f

/** Colours and outline of one rocket. [profile] lists (half width, y) from the nose down to the base. */
private class Hull(
    val profile:List<Offset>,
    val metal:Color,
    val paint:Color,
    val trim:Color,
    val ring:Color,
    val light:Color,
    val seams:List<Float>,
    /** The lowest point of the fins or feet, where the rocket stands. */
    val foot:Float
)

private val ink=Color(0xff1e1937)
private val honeyPaint=Color(0xffe7b24a)
private val skyPaint=Color(0xff6fb3e0)
private val rosePaint=Color(0xffef8a93)
private val seaPaint=Color(0xff5fd3b6)

private fun pts(vararg v:Float)=v.toList().chunked(2).map { Offset(it[1],it[0]) }

private val looks=listOf(
    // Luna, the space cat: a round bullet with ears on the nose, whiskers beside the window and a paw on the hull.
    Hull(pts(-50f,0f,-46f,4.5f,-38f,9.5f,-28f,14f,-16f,17.5f,-4f,19f,14f,19f,30f,18f,40f,14.5f,44f,12f),
        Color(0xffb7b1cc),Color(0xff8d78e0),Color(0xff7663cf),Color(0xffd9d2f0),Color(0xffc7b5ff),listOf(-24f,13f,31f),53f),
    // Bit, the clock robot: a blunt can with an antenna, a square bezel, rows of rivets and blinking lights.
    Hull(pts(-41f,0f,-40.5f,7f,-37f,11.5f,-30f,15.5f,-22f,18.5f,-10f,19.5f,30f,19.5f,40f,18f,44f,15f),
        Color(0xffa7b2bc),Color(0xff3fb8a0),Color(0xff2f9a86),Color(0xffc4ccd3),Color(0xff87f1d2),listOf(-22f,-17f,17f,29f,36f),51f),
    // Vega, the star ray: a slender needle with wide ray wings, chevrons on the nose and a star on the hull.
    Hull(pts(-57f,0f,-48f,3f,-36f,7.5f,-22f,12.5f,-8f,15.5f,10f,16f,28f,15f,40f,12f,44f,10.5f),
        Color(0xffe4dacb),honeyPaint,Color(0xffe0895b),Color(0xfff0c75e),Color(0xffffdc86),listOf(-14f,24f),56f),
    // Nova, the owl: an egg that is widest high up, feather tufts, a frame like reading glasses and scalloped plumage.
    Hull(pts(-46f,0f,-43f,6f,-36f,12.5f,-26f,17.5f,-12f,20.5f,2f,21f,18f,19f,32f,15.5f,42f,12f,45f,11f),
        Color(0xff8fb2d4),Color(0xff4f7fb8),honeyPaint,Color(0xfff0c75e),Color(0xff94ceff),listOf(-28f,12f),52f),
    // Kernel, the tardigrade in a protective suit: a ribbed body in segments that stands on four stubby legs.
    Hull(pts(-46f,0f,-42f,6f,-34f,11.5f,-26f,15.5f,-21f,16.6f,-17f,15.6f,-12f,18.5f,-2f,19.5f,10f,19.5f,15f,18.6f,
        18f,19.8f,24f,20f,28f,19f,31f,20f,37f,19.5f,42f,16f,45f,14f),
        Color(0xffd27c88),Color(0xfff1e4d4),Color(0xffa95563),Color(0xff5a3a48),Color(0xffffacb0),listOf(-30f,22f),54f),
    // Pixel, the chameleon: a crest on the nose, a band of pixels, scales on the hull and a curled tail fin.
    Hull(pts(-50f,0f,-45f,5f,-36f,10.5f,-24f,15f,-10f,18f,6f,18.5f,26f,18f,38f,15f,44f,12.5f),
        Color(0xff8fcc5e),Color(0xff4f9a3a),Color(0xff4f9a3a),Color(0xffc8d0c0),Color(0xffb9ec85),listOf(-20f,26f),55f),
    // Otta, the otter with a coin: a chubby barrel with paddle fins, a stripe of waves and a coin emblem.
    Hull(pts(-40f,0f,-38f,7f,-33f,13f,-25f,18f,-14f,21.5f,0f,22.5f,16f,22.5f,28f,21f,37f,17.5f,42f,14f,44f,12f),
        Color(0xffd39a6c),skyPaint,Color(0xff8a5a3c),Color(0xffe3b45a),Color(0xffffaf82),listOf(-24f,24f,34f),52f)
)

/** Half the width of the hull at height [y], straight between the points of the outline. */
private fun Hull.halfAt(y:Float):Float {
    val p=profile
    if(y<=p.first().y || y>p.last().y)return 0f
    for(i in 1 until p.size)if(y<=p[i].y) {
        val a=p[i-1]
        val b=p[i]
        return a.x+(b.x-a.x)*(y-a.y)/(b.y-a.y)
    }
    return 0f
}

/** The outline as a smooth Catmull-Rom curve down the right side, across the base and up the left side. */
private fun outline(p:List<Offset>):Path=Path().apply {
    fun side(q:List<Offset>,first:Boolean) {
        if(first)moveTo(q[0].x,q[0].y) else lineTo(q[0].x,q[0].y)
        for(i in 0 until q.size-1) {
            val p0=q[(i-1).coerceAtLeast(0)]
            val p1=q[i]
            val p2=q[i+1]
            val p3=q[(i+2).coerceAtMost(q.size-1)]
            val c1=p1+(p2-p0)/6f
            val c2=p2-(p3-p1)/6f
            cubicTo(c1.x,c1.y,c2.x,c2.y,p2.x,p2.y)
        }
    }
    side(p,true)
    side(p.reversed().map { Offset(-it.x,it.y) },false)
    close()
}

private val hulls=looks.map { outline(it.profile) }

/** How far below the window the rocket reaches, in design units: where it stands on the ground. */
fun shipFoot(p:Pilot)=looks[p.ordinal].foot

private fun Color.lit(k:Float)=lerp(this,Color.White,k)
private fun Color.dim(k:Float)=lerp(this,Color.Black,k)

/**
 * The rocket of [p] in design units around the window. [detail] adds what only the close-up shows; [thrust] lights the
 * engine; [cabin] draws what sits behind the glass, clipped to it, before the reflections.
 */
internal fun DrawScope.ship(p:Pilot,t:Float,detail:Boolean,thrust:Float=0f,cabin:(DrawScope.()->Unit)?=null) {
    val look=looks[p.ordinal]
    // The chameleon's paint shifts slowly between lime and sea green.
    val metal=if(p==Pilot.PIXEL)lerp(look.metal,Color(0xff63cba6),.28f*(.5f+.5f*sin(t*.45f))) else look.metal
    if(thrust>0f)flame(thrust,t)
    nozzle(look)
    fins(p,look,metal,detail,true)
    val hull=hulls[p.ordinal]
    drawPath(hull,metal)
    clipPath(hull) {
        markings(p,look,metal,t,detail)
        if(detail) {
            seams(look,metal)
            wear(p,look,metal)
        }
        light(look,detail,t)
        if(detail)drawPath(brushing[p.ordinal],Color.White.copy(.115f),style=Stroke(.045f))
    }
    drawPath(hull,metal.dim(.55f).copy(if(detail).5f else .35f),style=Stroke(if(detail).22f else .6f))
    fins(p,look,metal,detail,false)
    crown(p,look,metal,t,detail)
    window(p,look,t,detail,cabin)
}

/** The flame of the engine, flickering. */
private fun DrawScope.flame(thrust:Float,t:Float) {
    val len=(7f+2.5f*sin(t*23f)+1.5f*sin(t*37f))*thrust*10.5f
    val path=Path().apply { moveTo(-8f,49f);quadraticTo(0f,49f+len*1.9f,8f,49f);close() }
    drawPath(path,Brush.verticalGradient(listOf(Color(0xffffe7a8),Color(0xffffb15c),Color(0xffff6476).copy(0f)),48f,49f+len*1.5f))
    drawPath(Path().apply { moveTo(-4f,49f);quadraticTo(0f,49f+len*.9f,4f,49f);close() },Color.White.copy(.55f))
}

private fun DrawScope.nozzle(look:Hull) {
    val top=look.profile.last().y-1.5f
    val w=look.profile.last().x*.62f
    val path=Path().apply { moveTo(-w,top);lineTo(w,top);lineTo(w+2.6f,50f);lineTo(-w-2.6f,50f);close() }
    drawPath(path,Brush.horizontalGradient(listOf(Color(0xff2a2d3c),Color(0xff6d7388),Color(0xffb3b9cc),Color(0xff5d6377),Color(0xff23252f)),-w-2.6f,w+2.6f))
    drawLine(Color(0xff1b1d27),Offset(-w-2.6f,50f),Offset(w+2.6f,50f),.8f)
}

/** Fills a fin with light from the upper left and a darker edge. */
private fun DrawScope.fin(path:Path,color:Color,detail:Boolean) {
    val b=path.getBounds()
    drawPath(path,Brush.linearGradient(0f to color.lit(.52f),.2f to color,.39f to color.lit(.32f),
        .47f to color,.72f to color.dim(.38f),.92f to color,.99f to color.dim(.28f),start=b.topLeft,end=b.bottomRight))
    if(detail)drawPath(path,color.lit(.68f).copy(.54f),style=Stroke(.46f))
    drawPath(path,color.dim(.55f).copy(.6f),style=Stroke(if(detail).25f else .6f))
}

private fun mirrored(path:Path)=Path().apply { addPath(path) }.also { it.transform(androidx.compose.ui.graphics.Matrix().apply { scale(-1f,1f) }) }

private fun shape(build:Path.()->Unit)=Path().apply(build)

private val finShapes:List<Path> = listOf(
    shape { moveTo(16.5f,22f);cubicTo(26f,27f,31f,40f,30f,53f);quadraticTo(24f,49f,14f,44f);close() },
    shape { moveTo(19f,25f);lineTo(29f,33f);lineTo(29f,47f);lineTo(19f,43f);close() },
    shape { moveTo(15.6f,4f);cubicTo(22f,14f,30f,28f,33f,47f);quadraticTo(24f,43f,11.5f,41f);close() },
    shape {
        moveTo(17f,24f);quadraticTo(29f,31f,31f,44f);quadraticTo(27.5f,41.5f,26.5f,47f);quadraticTo(23f,42.5f,20.5f,49f)
        quadraticTo(17.5f,43f,13f,43f);close()
    },
    shape { addOval(Rect(Offset(17.5f,46f),Size(9f,8f)));addOval(Rect(Offset(5f,47.5f),Size(8f,6.5f))) },
    shape { moveTo(17f,24f);lineTo(21f,24f);lineTo(21f,28f);lineTo(25f,28f);lineTo(25f,32f);lineTo(29f,32f);lineTo(29f,45f);lineTo(16f,45f);close() },
    shape { moveTo(19f,27f);lineTo(22f,25f);lineTo(27.5f,35.5f);lineTo(25f,37f);close();addOval(Rect(Offset(22f,34f),Size(11f,15f))) }
)
private val finMirrors=finShapes.map { mirrored(it) }

/** Side fins behind the hull ([back]), and what stands in front of it: middle fins, legs, the tail curl. */
private fun DrawScope.fins(p:Pilot,look:Hull,metal:Color,detail:Boolean,back:Boolean) {
    val i=p.ordinal
    if(back) {
        if(p==Pilot.KERNEL) {
            // Four stubby legs with pale soles and tiny claws.
            for(leg in listOf(finShapes[i],finMirrors[i]))fin(leg,metal.dim(.12f),detail)
            for(x in listOf(-22f,-9f,9f,22f))for(k in -1..1)drawCircle(look.paint,.7f,Offset(x+k*1.6f,53.6f))
            return
        }
        fin(finShapes[i],look.trim,detail)
        fin(finMirrors[i],look.trim,detail)
        return
    }
    when(p) {
        Pilot.LUNA->fin(shape { moveTo(-2f,39f);lineTo(2f,39f);lineTo(2.6f,52f);quadraticTo(0f,54f,-2.6f,52f);close() },look.trim,detail)
        Pilot.BIT->{
            fin(shape { addRect(Rect(-2.2f,40f,2.2f,48f)) },look.trim,detail)
            for(x in listOf(-31f,26f,-2.6f))drawRoundRectSimple(Rect(x,47.5f,x+5.2f,51f),Color(0xff59616e))
        }
        Pilot.VEGA->fin(shape { moveTo(-1.8f,39f);lineTo(1.8f,39f);lineTo(0f,57f);close() },look.trim,detail)
        Pilot.NOVA->fin(shape { moveTo(-2.4f,39f);lineTo(2.4f,39f);quadraticTo(3f,46f,0f,52f);quadraticTo(-3f,46f,-2.4f,39f);close() },look.trim,detail)
        Pilot.KERNEL->{
            for(leg in listOf(Rect(-13f,46f,-4.5f,54f),Rect(4.5f,46f,13f,54f))) {
                val path=shape { addOval(leg) }
                fin(path,metal.dim(.05f),detail)
            }
        }
        Pilot.PIXEL->drawPath(shape { moveTo(0f,40f);quadraticTo(0f,55f,8f,55f);quadraticTo(14f,55f,13f,49f);quadraticTo(12f,45f,8f,46f) },
            look.trim,style=Stroke(3f,cap=StrokeCap.Round))
        Pilot.OTTA->fin(shape { moveTo(-2f,40f);lineTo(2f,40f);lineTo(2f,45f);lineTo(-2f,45f);close();addOval(Rect(-4.5f,43f,4.5f,53f)) },look.trim,detail)
    }
}

private fun DrawScope.drawRoundRectSimple(r:Rect,c:Color) {
    drawRoundRect(Brush.verticalGradient(listOf(c.lit(.3f),c.dim(.35f)),r.top,r.bottom),r.topLeft,r.size,androidx.compose.ui.geometry.CornerRadius(.8f))
}

/** A band of paint around the hull between [top] and [bottom], curved like the cylinder. */
private fun Hull.band(top:Float,bottom:Float,bow:Float=1.2f)=Path().apply {
    val wt=halfAt(top)+1f
    val wb=halfAt(bottom)+1f
    moveTo(-wt,top);quadraticTo(0f,top+2*bow,wt,top)
    lineTo(wb,bottom);quadraticTo(0f,bottom+2*bow,-wb,bottom);close()
}

/** The point on the cylinder at the angle [a] (0 faces us) and height [y], following the curve of a ring. */
private fun Hull.onHull(a:Float,y:Float,bow:Float=1.2f):Offset {
    val s=sin(a)
    return Offset(halfAt(y)*s,y+bow*(1f-s*s))
}

/** Paint, decals and emblems of each rocket, before the light falls on them. */
private fun DrawScope.markings(p:Pilot,look:Hull,metal:Color,t:Float,detail:Boolean) {
    when(p) {
        Pilot.LUNA->{
            drawPath(look.band(-27f,-22f),look.paint)
            drawPath(look.band(40f,46f),look.paint)
            // Whiskers fan out from beside the window.
            for(s in listOf(-1f,1f))for((k,dy) in listOf(-2.6f,.4f,3.4f).withIndex()) {
                val from=Offset(s*11.2f,dy)
                val to=Offset(s*look.halfAt(dy)*.97f,dy+(k-1)*2.2f)
                drawPath(shape { moveTo(from.x,from.y);quadraticTo((from.x+to.x)/2,(from.y+to.y)/2-.9f,to.x,to.y) },
                    ink.copy(.7f),style=Stroke(.55f,cap=StrokeCap.Round))
            }
            // A paw print below the window.
            translate(0f,20f) {
                drawOval(look.paint,Offset(-3.2f,-1.2f),Size(6.4f,5f))
                for((x,y) in listOf(-3.6f to -3.2f,-1.3f to -4.6f,1.3f to -4.6f,3.6f to -3.2f))drawCircle(look.paint,1.15f,Offset(x,y))
                drawOval(Color(0xffffacb0),Offset(-1.6f,.1f),Size(3.2f,2.2f))
            }
        }
        Pilot.BIT->{
            // Panels in teal on both flanks, a square bezel behind the window and a strip of status lights.
            for(s in listOf(-1f,1f))drawRect(look.paint,Offset(if(s<0)-30f else 14.5f,-16f),Size(15.5f,32f))
            drawRoundRect(look.paint.dim(.15f),Offset(-13.8f,-13.8f),Size(27.6f,27.6f),androidx.compose.ui.geometry.CornerRadius(3.4f))
            drawRoundRect(look.metal.lit(.1f),Offset(-12.8f,-12.8f),Size(25.6f,25.6f),androidx.compose.ui.geometry.CornerRadius(2.8f))
            for(x in listOf(-11f,11f))for(y in listOf(-11f,11f))screw(Offset(x,y),.85f,look.metal)
            drawRoundRect(ink,Offset(-8.5f,19.5f),Size(17f,4f),androidx.compose.ui.geometry.CornerRadius(1.5f))
            val leds=listOf(seaPaint,honeyPaint,rosePaint,skyPaint)
            for(k in 0 until 4) {
                val on=((t*2.2f+k*.7f)%2f)<1.2f
                val c=leds[k]
                drawCircle(if(on)c else c.dim(.6f),1.05f,Offset(-5.4f+k*3.6f,21.5f))
                if(on && detail)drawCircle(c.copy(.25f),1.9f,Offset(-5.4f+k*3.6f,21.5f))
            }
            if(detail)for(y in listOf(-33f,-27f,27f,33f))for(k in -5..5)rivet(look.onHull(k*.27f,y),.36f*cos(k*.27f),look.metal)
        }
        Pilot.VEGA->{
            // Three chevrons point down the nose; a slim pinstripe runs along each flank; a star below the window.
            for((k,y) in listOf(-36f,-29.5f,-23f).withIndex()) {
                val wa=look.halfAt(y)+1f
                val wb=look.halfAt(y+2.8f)+1f
                drawPath(shape { moveTo(-wa,y);lineTo(0f,y+5.5f);lineTo(wa,y);lineTo(wb,y+2.8f);lineTo(0f,y+8.3f);lineTo(-wb,y+2.8f);close() },
                    if(k==1)look.trim else look.paint)
            }
            for(s in listOf(-1f,1f))drawLine(look.trim,Offset(s*11.4f,-12f),Offset(s*10.6f,40f),.9f)
            star(Offset(0f,19f),6.2f,look.paint)
            star(Offset(0f,19f),2.8f,Color(0xfff5f2ff))
        }
        Pilot.NOVA->{
            // Rows of scallops like plumage below the window and a honey beak on the nose.
            for(row in 0 until 4) {
                val y=15f+row*5.2f
                val n=7
                for(k in 0..n) {
                    val a=-1.35f+(k+(row%2)*.5f)*2.7f/n
                    if(a>1.4f)continue
                    val c=look.onHull(a,y,.8f)
                    val r=2.6f*cos(a).coerceAtLeast(.35f)
                    drawArc(look.paint,0f,180f,false,c-Offset(r,r*.9f),Size(2*r,r*1.8f),style=Stroke(.75f))
                    drawArc(look.paint.copy(.35f),0f,180f,true,c-Offset(r,r*.9f),Size(2*r,r*1.8f))
                }
            }
            drawPath(shape { moveTo(-look.halfAt(-40f),-40f);quadraticTo(0f,-37f,look.halfAt(-40f),-40f);lineTo(0f,-48f);close() },look.trim)
            drawPath(look.band(-31f,-28.5f,.9f),look.paint)
        }
        Pilot.KERNEL->{
            // Pale rubber gaskets between the segments, vents and a pressure valve: a suit, not a can.
            for((a,b) in listOf(-19.5f to -15.8f,15.4f to 18.4f,27.8f to 30.6f,41f to 44f))drawPath(look.band(a,b),look.paint)
            if(detail)for((a,b) in listOf(-19.5f to -15.8f,15.4f to 18.4f,27.8f to 30.6f))for(k in -6..6) {
                val c=look.onHull(k*.22f,(a+b)/2)
                drawLine(look.paint.dim(.25f),c-Offset(0f,1.2f),c+Offset(0f,1.2f),.22f*cos(k*.22f))
            }
            for(k in 0 until 3)drawRoundRect(ink.copy(.75f),Offset(12.5f,4f+k*2.2f),Size(4.2f,1.1f),androidx.compose.ui.geometry.CornerRadius(.55f))
            drawCircle(look.trim,2.4f,Offset(-13f,-25f))
            drawCircle(look.paint,1.5f,Offset(-13f,-25f))
            drawLine(look.trim,Offset(-14.2f,-25f),Offset(-11.8f,-25f),.5f)
        }
        Pilot.PIXEL->{
            // A band of pixels in the three colours of the crest dots, squeezed towards the edges like on a can.
            val colors=listOf(skyPaint,honeyPaint,rosePaint,look.paint)
            for(row in 0 until 2)for(k in 0 until 12) {
                val a0=-PI.toFloat()/2+k*PI.toFloat()/12
                val a1=a0+PI.toFloat()/12
                val y=15f+row*3f
                val x0=look.halfAt(y)*sin(a0)
                val x1=look.halfAt(y)*sin(a1)
                drawRect(colors[(k+row*2)%4],Offset(x0,y+(1-sin(a0)*sin(a0))*1f),Size(x1-x0+.05f,3.05f))
            }
            for((k,c) in listOf(skyPaint,honeyPaint,rosePaint).withIndex())drawCircle(c,1.5f,Offset(-4f+k*4f,-15.5f))
            // Fine scales over the whole hull.
            if(detail)for(row in 0 until 34) {
                val y=-36f+row*2.1f
                val hw=look.halfAt(y)
                if(hw<2f)continue
                for(k in -7..7) {
                    val a=(k+(row%2)*.5f)*.2f
                    if(a>1.45f)continue
                    val c=Offset(hw*sin(a),y)
                    if(c.getDistance()<WINDOW+.6f || (y>14f && y<21.5f))continue
                    drawCircle(look.paint.copy(.28f),.42f*cos(a),c)
                }
            }
        }
        Pilot.OTTA->{
            // A stripe of waves, a brass rim on the nose and the coin.
            val waves=Path().apply {
                val top=13f
                moveTo(-24f,top)
                var x=-24f
                while(x<24f) { quadraticTo(x+2f,top-1.6f,x+4f,top);quadraticTo(x+6f,top+1.6f,x+8f,top);x+=8f }
                lineTo(24f,top+5f)
                x=24f
                while(x>-24f) { quadraticTo(x-2f,top+3.4f,x-4f,top+5f);quadraticTo(x-6f,top+6.6f,x-8f,top+5f);x-=8f }
                close()
            }
            drawPath(waves,look.paint)
            drawPath(look.band(-27f,-24.5f,1f),look.ring)
            translate(0f,28f) {
                drawCircle(look.ring,5.2f,Offset.Zero)
                drawCircle(look.ring.dim(.35f),4.3f,Offset.Zero,style=Stroke(.7f))
                star(Offset.Zero,2.6f,Color(0xfff5f2ff))
            }
        }
    }
}

private fun DrawScope.rivet(c:Offset,r:Float,metal:Color) {
    if(r<.05f)return
    drawOval(Color.Black.copy(.32f),c+Offset(.12f-r,.16f-r),Size(2*r,2*r))
    drawOval(Brush.linearGradient(listOf(metal.lit(.5f),metal.dim(.25f)),c-Offset(r,r),c+Offset(r,r)),c-Offset(r,r),Size(2*r,2*r))
    drawCircle(Color.White.copy(.55f),r*.35f,c-Offset(r*.35f,r*.35f))
}

private fun DrawScope.screw(c:Offset,r:Float,metal:Color) {
    rivet(c,r,metal)
    drawLine(Color.Black.copy(.45f),c+Offset(-r*.6f,r*.3f),c+Offset(r*.6f,-r*.3f),r*.28f)
}

/** Seams between the plates with rows of rivets, and one upright seam. */
private fun DrawScope.seams(look:Hull,metal:Color) {
    for(y in look.seams) {
        val hw=look.halfAt(y)
        if(hw<3f)continue
        val path=shape { moveTo(-hw-1f,y);quadraticTo(0f,y+2.4f,hw+1f,y) }
        drawPath(path,Color.Black.copy(.38f),style=Stroke(.22f))
        translate(0f,.28f) { drawPath(path,Color.White.copy(.28f),style=Stroke(.16f)) }
        for(k in -5..5) {
            val a=k*.26f
            rivet(look.onHull(a,y+1.1f),.34f*cos(a),metal)
        }
    }
    val a=-.62f
    val ys=look.seams.filter { it>WINDOW+2f }
    if(ys.size>=2) {
        val top=ys[0]+1.6f
        val bottom=ys[1]-.4f
        val path=shape { moveTo(look.halfAt(top)*sin(a),top);lineTo(look.halfAt(bottom)*sin(a),bottom) }
        drawPath(path,Color.Black.copy(.32f),style=Stroke(.2f))
        translate(.24f,0f) { drawPath(path,Color.White.copy(.22f),style=Stroke(.14f)) }
    }
}

/** Scratches, chipped paint, dents and soot: a ship that has flown a lot. */
private fun DrawScope.wear(p:Pilot,look:Hull,metal:Color) {
    val rnd=Random(p.ordinal*97+5)
    repeat(30) {
        val y=-30f+rnd.nextFloat()*66f
        val hw=look.halfAt(y)
        if(hw<3f)return@repeat
        val x=(rnd.nextFloat()*2f-1f)*hw*.86f
        val len=.8f+rnd.nextFloat()*4.2f
        val a=(rnd.nextFloat()-.5f)*1.1f+(if(rnd.nextFloat()<.3f)1.1f else 0f)
        val d=Offset(cos(a),sin(a))*len
        val bend=Offset(-d.y,d.x)*(.12f*(rnd.nextFloat()-.5f))
        val from=Offset(x,y)
        val lines=if(rnd.nextFloat()<.25f)3 else 1
        for(k in 0 until lines) {
            val o=Offset(-d.y,d.x)*(k*.09f)
            val path=shape { moveTo(from.x+o.x,from.y+o.y);quadraticTo(from.x+d.x/2+bend.x+o.x,from.y+d.y/2+bend.y+o.y,from.x+d.x+o.x,from.y+d.y+o.y) }
            translate(.07f,.09f) { drawPath(path,Color.Black.copy(.22f),style=Stroke(.07f,cap=StrokeCap.Round)) }
            drawPath(path,Color.White.copy(.2f+.16f*rnd.nextFloat()),style=Stroke(.08f+.06f*rnd.nextFloat(),cap=StrokeCap.Round))
        }
    }
    // Chipped paint shows the bare metal underneath.
    repeat(7) {
        val y=-26f+rnd.nextFloat()*60f
        val hw=look.halfAt(y)
        if(hw<3f)return@repeat
        val c=Offset((rnd.nextFloat()*2f-1f)*hw*.8f,y)
        if(c.getDistance()<WINDOW+1f)return@repeat
        val r=.22f+rnd.nextFloat()*.38f
        val chip=shape {
            for(k in 0 until 7) {
                val ang=k*2*PI.toFloat()/7
                val q=c+Offset(cos(ang),sin(ang))*(r*(.6f+.5f*rnd.nextFloat()))
                if(k==0)moveTo(q.x,q.y) else lineTo(q.x,q.y)
            }
            close()
        }
        drawPath(chip,Color(0xffc9ccd6))
        drawPath(chip,Color.Black.copy(.3f),style=Stroke(.08f))
    }
    // Soft dents.
    repeat(3) {
        val c=Offset((rnd.nextFloat()*2f-1f)*10f,-20f+rnd.nextFloat()*50f)
        val r=1.4f+rnd.nextFloat()*1.6f
        drawCircle(Brush.radialGradient(listOf(Color.Black.copy(.16f),Color.Transparent),c+Offset(.3f,.4f),r),r,c+Offset(.3f,.4f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.14f),Color.Transparent),c-Offset(.4f,.5f),r*.7f),r*.7f,c-Offset(.4f,.5f))
    }
    drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color(0xff1b1510).copy(.32f)),30f,46f),Offset(-30f,30f),Size(60f,16f))
}

// Brushed grain follows the curvature of each hull. Build it once, never in the frame loop.
private val brushing=looks.mapIndexed { i,look->
    val rng=Random(284+i)
    shape {
        repeat(340) {
            val y=-36f+rng.nextFloat()*76f
            val a=rng.nextFloat()*2.9f-1.45f
            val length=.035f+rng.nextFloat()*.37f
            val start=look.onHull(a,y)
            val mid=look.onHull(a+length*.5f,y)
            val end=look.onHull(a+length,y)
            moveTo(start.x,start.y)
            quadraticTo(mid.x,mid.y,end.x,end.y)
        }
    }
}

/** A curved ribbon of reflected light, narrow at the nose and broad at the shoulders. */
private fun Hull.reflection(left:Float,right:Float)=shape {
    for((i,point) in profile.withIndex()) {
        val x=point.x*left
        if(i==0)moveTo(x,point.y) else lineTo(x,point.y)
    }
    for(point in profile.asReversed())lineTo(point.x*right,point.y)
    close()
}

private val reflections=looks.associateWith { hull->
    listOf(hull.reflection(-.84f,-.79f),hull.reflection(-.77f,-.63f),hull.reflection(.7f,.73f),
        hull.reflection(.86f,.95f))
}

/** The sky, the dark horizon and warm bounce light share a moving axis across paint and metal. */
private fun DrawScope.light(look:Hull,detail:Boolean,t:Float) {
    val w=look.profile.maxOf { it.x }
    val drift=if(detail).023f*sin(t*.58f) else 0f
    val navy=Color(0xff11132c)
    val sky=Color(0xffc7e9ff)
    val chrome=Brush.horizontalGradient(
        0f to navy.copy(.67f),.045f to sky.copy(.45f),.098f to navy.copy(.4f),
        .17f to navy.copy(.19f),(.235f+drift) to sky.copy(.36f),(.264f+drift) to Color.White.copy(.67f),
        (.31f+drift) to Color.White.copy(.23f),.45f to Color.Transparent,.6f to navy.copy(.21f),
        .76f to navy.copy(.49f),.83f to navy.copy(.32f),.88f to look.light.copy(.29f),
        .939f to Color.White.copy(.4f),1f to navy.copy(.62f),startX=-w,endX=w)
    drawRect(chrome,Offset(-w-1f,-60f),Size(2*w+2f,110f))
    if(detail) {
        val (edge,bank,slit,rim)=reflections.getValue(look)
        translate(drift*w,0f) {
            drawPath(edge,sky.copy(.32f))
            drawPath(bank,Brush.verticalGradient(listOf(Color.Transparent,sky.copy(.2f),Color.Transparent),-24f,23f))
            drawPath(slit,Color.White.copy(.29f))
            drawPath(rim,look.light.lit(.58f).copy(.28f))
        }
        // A planet reflected in the convex side panels. The two sides catch the horizon at different heights.
        val level=1.5f*sin(t*.42f)
        for(side in listOf(-1f,1f)) {
            val center=Offset(side*w*1.25f,22f+side*2f+level)
            drawCircle(Brush.radialGradient(.5f to Color.Transparent,.83f to navy.copy(.13f),
                .955f to navy.copy(.28f),.977f to look.light.copy(.26f),.99f to sky.copy(.4f),
                1f to Color.Transparent,center=center,radius=24f),24f,center)
        }
        val glint=Offset(-w*.54f+drift*2f*w,-8.5f+3.8f*sin(t*.36f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(.45f),Color.Transparent),glint,4.6f),4.6f,glint)
    }
    drawRect(Brush.verticalGradient(listOf(Color.Transparent,navy.copy(.33f)),-10f,46f),Offset(-30f,-10f),Size(60f,56f))
}

/** What sits on top of the nose and shoulders: ears, antenna, tufts, the crest. */
private fun DrawScope.crown(p:Pilot,look:Hull,metal:Color,t:Float,detail:Boolean) {
    when(p) {
        Pilot.LUNA->for(s in listOf(-1f,1f)) {
            val ear=shape { moveTo(s*7.2f,-43f);lineTo(s*13.5f,-49.5f);lineTo(s*12.6f,-36.5f);close() }
            fin(ear,look.trim,detail)
            drawPath(shape { moveTo(s*9.2f,-42.2f);lineTo(s*12.7f,-46.3f);lineTo(s*12.1f,-39.4f);close() },Color(0xffffacb0))
        }
        Pilot.BIT->{
            drawLine(Color(0xff9aa3ad),Offset(0f,-40f),Offset(0f,-51f),1.1f)
            val blink=.5f+.5f*sin(t*3f)
            if(detail)drawCircle(honeyPaint.copy(.25f*blink),3.6f,Offset(0f,-52.5f))
            drawCircle(Brush.radialGradient(listOf(Color(0xfffff0c2),honeyPaint,honeyPaint.dim(.3f)),Offset(-.7f,-53.2f),2.6f),2.2f,Offset(0f,-52.5f))
        }
        Pilot.NOVA->for(s in listOf(-1f,1f)) {
            val tuft=shape { moveTo(s*12f,-36f);quadraticTo(s*19f,-42f,s*21f,-51f);quadraticTo(s*21f,-41f,s*16.5f,-30.5f);close() }
            fin(tuft,look.paint,detail)
        }
        Pilot.PIXEL->{
            // A saw-tooth crest stands up along the right side of the nose.
            val path=Path()
            val ys=listOf(-46f,-42f,-38f,-34f,-30f,-26f)
            path.moveTo(look.halfAt(-47f),-47f)
            for((k,y) in ys.withIndex()) {
                val hw=look.halfAt(y)
                path.lineTo(hw+3.4f-k*.2f,y-1.4f)
                path.lineTo(hw,y+1.6f)
            }
            path.lineTo(look.halfAt(-22f)-1f,-22f)
            path.lineTo(look.halfAt(-47f)-1f,-46f)
            path.close()
            fin(path,look.trim,detail)
        }
        else->Unit
    }
}

/** The window: a bevelled metal ring with bolts, the cabin behind the glass and reflections on it. */
private fun DrawScope.window(p:Pilot,look:Hull,t:Float,detail:Boolean,cabin:(DrawScope.()->Unit)?) {
    val ring=look.ring
    if(detail)drawCircle(Brush.radialGradient(listOf(Color.Black.copy(.45f),Color.Transparent),Offset(.6f,1f),WINDOW+2.4f),WINDOW+2.4f,Offset(.6f,1f))
    if(p==Pilot.NOVA) {
        // Reading glasses: a second, finer frame and temples reaching round the hull.
        drawCircle(ring.dim(.15f),WINDOW+1.6f,Offset.Zero,style=Stroke(.8f))
        for(s in listOf(-1f,1f))drawPath(shape { moveTo(s*(WINDOW+1.6f),-1.5f);quadraticTo(s*15f,-3.2f,s*look.halfAt(-3f)*1.02f,-2.2f) },
            ring.dim(.15f),style=Stroke(.9f,cap=StrokeCap.Round))
    }
    drawCircle(Brush.linearGradient(listOf(ring.lit(.55f),ring,ring.dim(.5f)),Offset(-WINDOW,-WINDOW),Offset(WINDOW,WINDOW)),WINDOW,Offset.Zero)
    drawCircle(Brush.linearGradient(listOf(ring.dim(.45f),ring.lit(.4f)),Offset(-WINDOW,-WINDOW),Offset(WINDOW,WINDOW)),WINDOW-.8f,Offset.Zero)
    drawCircle(Brush.linearGradient(listOf(ring.lit(.25f),ring.dim(.18f)),Offset(-WINDOW,-WINDOW),Offset(WINDOW,WINDOW)),WINDOW-1.3f,Offset.Zero)
    if(detail) {
        // Machined bevels: narrow specular peaks, opposite dark returns and a recessed rubber seal.
        val polish=Brush.sweepGradient(0f to ring.dim(.3f),.085f to ring.lit(.73f),.16f to ring.dim(.12f),
            .26f to ring.dim(.63f),.4f to ring.lit(.45f),.5f to ring.dim(.36f),.59f to ring.lit(.76f),
            .635f to Color.White,.68f to ring.lit(.25f),.78f to ring.dim(.42f),.93f to ring.lit(.52f),
            1f to ring.dim(.3f),center=Offset.Zero)
        rotate(4f*sin(t*.47f),Offset.Zero) {
            drawCircle(polish,WINDOW-.41f,Offset.Zero,style=Stroke(.82f))
            drawCircle(polish,WINDOW-1.52f,Offset.Zero,style=Stroke(.32f))
        }
        drawCircle(ring.lit(.72f).copy(.78f),WINDOW-.82f,Offset.Zero,style=Stroke(.062f))
        drawCircle(ink.copy(.52f),WINDOW-.96f,Offset.Zero,style=Stroke(.095f))
        val mid=(WINDOW+GLASS)/2f+.05f
        when(p) {
            Pilot.OTTA->for(k in 0 until 48) {
                // The reeded edge of a coin.
                val a=k*2*PI.toFloat()/48
                val d=Offset(cos(a),sin(a))
                drawLine(ring.dim(.45f).copy(.7f),d*(WINDOW-.15f),d*(WINDOW-.75f),.14f)
            }
            Pilot.KERNEL->for(k in 0 until 10) {
                val a=k*2*PI.toFloat()/10+.3f
                val c=Offset(cos(a),sin(a))*mid
                rivet(c,.5f,Color(0xffb5aab0))
            }
            Pilot.PIXEL->for(k in 0 until 8) {
                val a=k*2*PI.toFloat()/8+PI.toFloat()/8
                val c=Offset(cos(a),sin(a))*mid
                drawRect(Color.Black.copy(.35f),c-Offset(.45f,.38f),Size(1f,1f))
                drawRect(Brush.linearGradient(listOf(Color(0xffeef2ea),Color(0xff8e968a)),c-Offset(.5f,.5f),c+Offset(.5f,.5f)),c-Offset(.5f,.5f),Size(.95f,.95f))
            }
            Pilot.LUNA->for(k in 0 until 8) {
                val a=k*2*PI.toFloat()/8
                rivet(Offset(cos(a),sin(a))*mid,.42f,ring)
            }
            Pilot.VEGA->drawCircle(look.trim.copy(.7f),WINDOW-1.05f,Offset.Zero,style=Stroke(.2f))
            else->Unit
        }
    }
    val glass=Path().apply { addOval(Rect(Offset.Zero,GLASS)) }
    clipPath(glass) {
        if(detail) {
            drawCircle(Brush.radialGradient(listOf(lerp(look.light,Color(0xff141a33),.72f),Color(0xff0b0f20)),Offset(0f,-3.5f),GLASS*1.25f),GLASS,Offset.Zero)
            // The cabin: a light along the ceiling, a seat behind the pilot and a few small lamps.
            drawArc(look.light.copy(.42f),236f,68f,false,Offset(-7.1f,-7.1f),Size(14.2f,14.2f),style=Stroke(.7f,cap=StrokeCap.Round))
            drawRoundRect(lerp(look.metal,Color.Black,.72f),Offset(-6.4f,-1.4f),Size(12.8f,12f),androidx.compose.ui.geometry.CornerRadius(3f))
            for((k,c) in listOf(seaPaint,honeyPaint,rosePaint).withIndex()) {
                val on=((t*1.3f+k*.9f)%3f)<2f
                drawCircle(if(on)c else c.dim(.6f),.32f,Offset(-6.2f+k*.95f,4.6f+k*.15f))
            }
        } else {
            drawCircle(Brush.radialGradient(listOf(look.light.lit(.2f),Color(0xff3a7bd0)),Offset(-2f,-2f),GLASS*1.3f),GLASS,Offset.Zero)
        }
        cabin?.invoke(this)
        if(detail) {
            drawCircle(Brush.radialGradient(0f to Color.Transparent,.62f to Color.Transparent,1f to Color.Black.copy(.5f),center=Offset.Zero,radius=GLASS),GLASS,Offset.Zero)
            drawCircle(look.light.copy(.05f),GLASS,Offset.Zero)
            // A curved band of reflected sky and a few highlights on the glass.
            drawPath(shape {
                moveTo(-6.9f,-2.2f);quadraticTo(-6.2f,-6.6f,-1.6f,-7.4f);quadraticTo(-4.6f,-5.2f,-5.2f,-1.4f);close()
            },Color.White.copy(.26f))
            val shift=sin(t*.55f)*4f
            drawArc(look.light.lit(.45f).copy(.45f),14f+shift,49f,false,Offset(-7.3f,-7.3f),Size(14.6f,14.6f),style=Stroke(.24f,cap=StrokeCap.Round))
            drawArc(Color.White.copy(.72f),205f+shift,31f,false,Offset(-7.55f,-7.55f),Size(15.1f,15.1f),style=Stroke(.13f,cap=StrokeCap.Round))
            drawArc(Color.White.copy(.28f),30f+shift,16f,false,Offset(-6.85f,-6.85f),Size(13.7f,13.7f),style=Stroke(.15f,cap=StrokeCap.Round))
            drawCircle(Color.White.copy(.75f),.42f,Offset(-3.2f,-5.6f))
            drawCircle(Color.White.copy(.4f),.22f,Offset(-1.9f,-6.2f))
        } else drawCircle(Color.White.copy(.6f),2.2f,Offset(-2.6f,-2.6f))
    }
    drawCircle(ring.dim(.6f),GLASS+.3f,Offset.Zero,style=Stroke(if(detail).5f else 1f))
}

/**
 * The pilot's rocket at [o], pointing along [heading] (radians, 0 to the right), about 20 dp tall at [scale] 1.
 * [thrust] from 0 to 1 lights the engine.
 */
fun DrawScope.rocket(o:Offset,heading:Float,t:Float,scale:Float=1f,thrust:Float=1f,pilot:Pilot=Pilot.LUNA) {
    val u=1.dp.toPx()*scale
    val k=u*.19f
    rotate(Math.toDegrees(heading.toDouble()).toFloat()+90f,o) {
        translate(o.x,o.y-3f*u) { scale(k,k,Offset.Zero) { ship(pilot,t,false,thrust) } }
    }
}
