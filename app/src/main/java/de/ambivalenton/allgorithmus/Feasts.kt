package de.ambivalenton.allgorithmus

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/*
 * Decorations for the holidays. They come and go with the calendar, need no network and change no rules. Every feast
 * dresses the same places: the window of the rocket and the sky on the start page, the app's sign, the star map and the
 * place where the pilot has landed. The figures themselves stay as they are. Dates and places: docs/feiertage.md.
 */

enum class Feast(val greeting:String) {
    CHRISTMAS("Frohe Weihnachten!"),SILVESTER("Guten Rutsch!"),NEWYEAR("Frohes neues Jahr!"),CARNIVAL("Alaaf und Helau!"),
    EASTER("Frohe Ostern!"),MAYDAY("Schönen 1. Mai!"),ASCENSION("Schönen Feiertag!"),PENTECOST("Frohe Pfingsten!"),
    UNITY("Schönen Tag der Einheit!"),HALLOWEEN("Schaurig schönes Halloween!"),MARTIN("Schönen Martinstag!");

    companion object {
        /** Easter Sunday in the Gregorian calendar. */
        fun easter(year:Int):LocalDate {
            val a=year%19
            val b=year/100
            val c=year%100
            val h=(19*a+b-b/4-(b-(b+8)/25+1)/3+15)%30
            val l=(32+2*(b%4)+2*(c/4)-h-c%4)%7
            val m=(a+11*h+22*l)/451
            val n=h+l-7*m+114
            return LocalDate.of(year,n/31,n%31+1)
        }
        /** The fourth Sunday before Christmas Day. */
        fun advent(year:Int):LocalDate=LocalDate.of(year,12,24).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)).minusWeeks(3)

        fun on(day:LocalDate):Feast? {
            val y=day.year
            val fromEaster=day.toEpochDay()-easter(y).toEpochDay()
            fun between(month:Int,first:Int,last:Int)=day.monthValue==month && day.dayOfMonth in first..last
            return when {
                between(1,1,3)->NEWYEAR
                between(12,29,31)->SILVESTER
                !day.isBefore(advent(y))->CHRISTMAS
                // From the Thursday before Ash Wednesday to Shrove Tuesday.
                fromEaster in -52L..-47L->CARNIVAL
                fromEaster in -7L..1L->EASTER
                fromEaster==39L->ASCENSION
                fromEaster in 48L..50L->PENTECOST
                between(4,30,30) || between(5,1,1)->MAYDAY
                between(10,3,3)->UNITY
                between(10,29,31)->HALLOWEEN
                between(11,10,11)->MARTIN
                else->null
            }
        }
        /** What the start page wishes. Before Christmas Eve it is not Christmas yet. */
        fun wish(day:LocalDate):String?=on(day)?.let { if(it==CHRISTMAS && day.isBefore(LocalDate.of(day.year,12,24)))"Schöne Adventszeit!" else it.greeting }
    }
}

/** Read while drawing, like [Eggs]. */
internal object Feasts { var now by mutableStateOf<Feast?>(null) }

/** Follows the calendar, also past midnight while the app is open. */
@Composable internal fun WatchFeasts() {
    val today=rememberToday()
    SideEffect { Feasts.now=Feast.on(LocalDate.ofEpochDay(today)) }
}

private const val TAU=(2*PI).toFloat()
private val Edge=artInk
private val Cream=Color(0xfffff6e2)
private val Gold=Color(0xffffce62)
private val Red=Color(0xffe75766)
private val Green=Color(0xff469b78)
private val Fir=Color(0xff196353)
private val Wood=Color(0xff8a5a3c)
private val Blossom=Color(0xffffacc7)
private val Pumpkin=Color(0xffff964c)
private val Party=listOf(Color(0xffff8294),Gold,Color(0xff69dfbb),artSky,artIris)
private val Flag=listOf(Color(0xff24242c),Color(0xffdd2f36),Color(0xffffc94d))
private val baubles=listOf(Red,Gold,artMilk)

/** A fixed chance between 0 and 1 for the [k]th property of thing [i]. */
private fun lot(i:Int,k:Int):Float { val x=sin(i*12.9898+k*78.233)*43758.5453;return (x-floor(x)).toFloat() }
private inline fun shape(draw:Path.()->Unit)=Path().apply(draw)
private fun poly(vararg v:Float)=shape { moveTo(v[0],v[1]);for(i in 2 until v.size step 2)lineTo(v[i],v[i+1]);close() }
private fun around(o:Offset,r:Float)=Rect(o,r).let { it.topLeft to it.size }
private fun DrawScope.starlet(o:Offset,r:Float,c:Color,turn:Float=0f) {
    drawPath(shape {
        for(i in 0 until 10) {
            val a=turn+i*TAU/10
            val k=if(i%2==0)r else r*.45f
            if(i==0)moveTo(o.x+sin(a)*k,o.y-cos(a)*k) else lineTo(o.x+sin(a)*k,o.y-cos(a)*k)
        }
        close()
    },c)
}
private fun DrawScope.flower(o:Offset,r:Float,c:Color,turn:Float=0f) {
    for(i in 0 until 6) {
        val a=turn+i*TAU/6
        val petal=o+Offset(sin(a),-cos(a))*(r*.56f)
        drawCircle(lerp(c,Edge,.28f),r*.48f,petal+Offset(0f,r*.06f))
        drawCircle(c,r*.43f,petal)
    }
    for(i in 0 until 5) { val a=turn+.4f+i*TAU/5;drawCircle(lerp(c,Color.White,.35f),r*.30f,o+Offset(sin(a),-cos(a))*(r*.30f)) }
    bead(o,r*.27f,Gold)
}
/** An egg of height 2 [r], painted in stripes, waves or dots. */
private fun DrawScope.egg(o:Offset,r:Float,i:Int) {
    val egg=shape {
        moveTo(o.x,o.y-r)
        cubicTo(o.x+r*.55f,o.y-r,o.x+r*.80f,o.y-r*.05f,o.x+r*.78f,o.y+r*.25f)
        cubicTo(o.x+r*.74f,o.y+r*1.25f,o.x-r*.74f,o.y+r*1.25f,o.x-r*.78f,o.y+r*.25f)
        cubicTo(o.x-r*.80f,o.y-r*.05f,o.x-r*.55f,o.y-r,o.x,o.y-r);close()
    }
    drawPath(egg,Edge.copy(.55f),style=Stroke(r*.15f))
    drawPath(egg,enamel(Party[i%Party.size],o-Offset(.35f,.86f)*r,o+Offset(.28f,1f)*r))
    clipPath(egg) {
        val light=Cream.copy(.92f)
        when(i%3) {
            0->for(y in listOf(-.25f,.45f))drawLine(light,o+Offset(-r,y*r),o+Offset(r,y*r),r*.22f)
            1->drawPath(shape { moveTo(o.x-r,o.y+r*.1f);for(k in 0 until 6)lineTo(o.x-r+r*(k+1)/3f,o.y+r*(if(k%2==0)-.2f else .25f)) },light,style=Stroke(r*.2f,join=StrokeJoin.Round))
            else->for(k in 0 until 7)drawCircle(light,r*.14f,o+Offset((lot(k,3)-.5f)*1.2f*r,(k/6f-.4f)*1.4f*r))
        }
        drawCircle(Color.White.copy(.35f),r*.22f,o+Offset(-r*.32f,-r*.38f))
    }
}
private fun DrawScope.pumpkin(o:Offset,r:Float,face:Boolean,glow:Float=1f) {
    drawLine(Color(0xff4d7a3a),o-Offset(0f,r*.7f),o+Offset(r*.18f,-r*1.12f),r*.24f,StrokeCap.Round)
    for((x,c) in listOf(-.52f to .16f,.52f to .16f,-.26f to .07f,.26f to .07f,0f to 0f)) {
        val half=Size(r*1.0f,r*1.64f)
        drawOval(lerp(Pumpkin,Color(0xffa8430f),c*2.2f),Offset(o.x+x*r-half.width/2,o.y-half.height/2),half)
    }
    drawArc(Cream.copy(.56f),211f,41f,false,o-Offset(.86f,.76f)*r,Size(r*1.35f,r*1.42f),style=Stroke(r*.09f,cap=StrokeCap.Round))
    if(!face)return
    val light=lerp(Color(0xffffb52e),Color(0xfffff0a0),glow)
    for(s in listOf(-1f,1f))drawPath(poly(o.x+s*r*.16f,o.y-r*.06f,o.x+s*r*.58f,o.y-r*.06f,o.x+s*r*.40f,o.y-r*.42f),light)
    drawPath(shape {
        moveTo(o.x-r*.62f,o.y+r*.16f)
        lineTo(o.x-r*.24f,o.y+r*.26f);lineTo(o.x-r*.14f,o.y+r*.42f);lineTo(o.x-r*.02f,o.y+r*.28f);lineTo(o.x+r*.24f,o.y+r*.26f);lineTo(o.x+r*.62f,o.y+r*.16f)
        quadraticTo(o.x+r*.36f,o.y+r*.66f,o.x,o.y+r*.64f);quadraticTo(o.x-r*.36f,o.y+r*.66f,o.x-r*.62f,o.y+r*.16f);close()
    },light)
}
/** A round paper lantern hanging from [o]. */
private fun DrawScope.lampion(o:Offset,r:Float,c:Color,glow:Float) {
    val m=o+Offset(0f,r*1.25f)
    drawCircle(c.copy(.20f*glow),r*1.55f,m)
    drawCircle(Edge.copy(.57f),r*1.07f,m)
    drawCircle(lerp(c,Color(0xfffff3b8),.25f+.2f*glow),r,m)
    drawCircle(Cream.copy(.24f*glow),r*.68f,m-Offset(.06f,.08f)*r)
    for(k in listOf(.36f,.76f))drawOval(c.copy(.75f),m-Offset(r*k,r),Size(2*r*k,2*r),style=Stroke(r*.09f))
    for(y in listOf(-1f,1f))drawLine(Edge,m+Offset(-r*.36f,y*r*.95f),m+Offset(r*.36f,y*r*.95f),r*.22f,StrokeCap.Round)
    drawLine(Edge,o,m-Offset(0f,r),r*.1f)
    drawLine(Gold,m+Offset(0f,r),m+Offset(0f,r*1.31f),r*.16f,StrokeCap.Round)
}
/** Snow, or white petals: pale on dark, bluish on a light background. */
private fun snowTone(light:Boolean)=if(light)Color(0xff8fb0d6) else Color.White

// ---- In the sky -------------------------------------------------------------------------------

/**
 * What drifts behind everything on the start page and the star map, in the upper [height] of the canvas. It stays small
 * and quiet: the numbers, names and planets in front of it come first. With [sides] it keeps to the left and right,
 * because the rocket hides the middle.
 */
internal fun DrawScope.feastSky(f:Feast?,t:Float,light:Boolean,height:Float=size.height,sides:Boolean=false) {
    when(f) {
        null->Unit
        Feast.CHRISTMAS->falling(26,t,height,11f,sides) { i,o->
            val r=(1f+1.5f*lot(i,4)).dp.toPx()
            if(i%4==0)flake(o,r*2.1f,snowTone(light).copy(.75f),t*.3f+i) else drawCircle(snowTone(light).copy(.35f+.45f*lot(i,5)),r,o)
        }
        Feast.SILVESTER,Feast.NEWYEAR->fireworks(t,height,Party,sides)
        Feast.UNITY->fireworks(t,height,listOf(Flag[1],Flag[2]),sides)
        Feast.CARNIVAL->falling(30,t,height,17f,sides) { i,o->
            val u=1.dp.toPx()
            rotate(t*70f*(lot(i,6)-.5f)*2f+i*40f,o) { drawRect(Party[i%Party.size].copy(.85f),o-Offset(2*u,1.1f*u),Size(4*u,2.2f*u*(.35f+.65f*abs(sin(t*1.7f+i))))) }
        }
        Feast.EASTER,Feast.MAYDAY,Feast.PENTECOST->falling(16,t,height,8f,sides) { i,o->
            val u=1.dp.toPx()
            val c=if(f==Feast.MAYDAY)Color(0xff86d46b) else if(f==Feast.EASTER)lerp(Blossom,Color.White,.5f) else Blossom
            rotate(40f*sin(t*.8f+i)+i*50f,o) { drawOval((if(light)lerp(c,Edge,.15f) else c).copy(.8f),o-Offset(3.2f*u,1.7f*u),Size(6.4f*u,3.4f*u)) }
        }
        Feast.ASCENSION->for(i in 0 until 3) {
            val w=size.width*1.3f
            val x=(lot(i,1)*w+t*(2.2f+i).dp.toPx()).mod(w)-size.width*.15f
            balloon(Offset(x,height*(.13f+.27f*i)+4.dp.toPx()*sin(t*.5f+i*2f)),(7f+2.5f*lot(i,2)).dp.toPx(),i)
        }
        Feast.HALLOWEEN->for(i in 0 until 6) {
            val w=size.width*1.2f
            val x=(lot(i,1)*w+t*(9f+8f*lot(i,2)).dp.toPx()).mod(w)-size.width*.1f
            bat(Offset(x,height*(.08f+.8f*lot(i,3))+7.dp.toPx()*sin(t*1.1f+i*1.7f)),(5f+4f*lot(i,4)).dp.toPx(),t*7f+i,if(light)Color(0xff4b3a78) else Color(0xff8f7cc9))
        }
        Feast.MARTIN->for(i in 0 until 6) {
            val o=Offset(size.width*(.06f+.88f*((i*.382f+.08f)%1f))+5.dp.toPx()*sin(t*.5f+i),(height*(lot(i,3)-t*.008f)).mod(height*1.1f))
            lampion(o,(3.6f+1.6f*lot(i,2)).dp.toPx(),Party[i%Party.size],.75f+.25f*sin(t*2f+i*1.3f))
        }
    }
}
/** Moves [x], 0 to 1, out of the middle. */
private fun aside(x:Float,sides:Boolean)=if(!sides)x else if(x<.5f)x*.32f else 1f-(1f-x)*.32f
/** [n] things that sink with about [speed] dp a second and sway while they do. */
private inline fun DrawScope.falling(n:Int,t:Float,height:Float,speed:Float,sides:Boolean,draw:DrawScope.(Int,Offset)->Unit) {
    val way=height+20.dp.toPx()
    for(i in 0 until n) {
        val y=(lot(i,1)*way+t*speed*(.6f+.8f*lot(i,2)).dp.toPx()).mod(way)-10.dp.toPx()
        draw(i,Offset(size.width*aside(lot(i,3),sides)+9.dp.toPx()*sin(t*(.3f+.4f*lot(i,2))+i*2f),y))
    }
}
private fun DrawScope.flake(o:Offset,r:Float,c:Color,turn:Float) {
    for(i in 0 until 3) {
        val d=Offset(cos(turn+i*TAU/6),sin(turn+i*TAU/6))*r
        drawLine(c,o-d,o+d,r*.2f,StrokeCap.Round)
        val side=Offset(-d.y,d.x)*.28f
        for(s in listOf(-1f,1f)) { drawLine(c,o+d*(s*.5f),o+d*(s*.8f)+side,r*.15f,StrokeCap.Round);drawLine(c,o+d*(s*.5f),o+d*(s*.8f)-side,r*.15f,StrokeCap.Round) }
    }
}
/** Rockets climb and burst one after the other, each time somewhere else. No flash ever fills the screen. */
private fun DrawScope.fireworks(t:Float,height:Float,colors:List<Color>,sides:Boolean) {
    val u=1.dp.toPx()
    for(k in 0 until 4) {
        val beat=t/(3.6f+.7f*k)+.31f*k
        val n=floor(beat).toInt()
        val f=beat-n
        val seed=n*7+k
        val top=Offset(size.width*(.07f+.86f*aside(lot(seed,1),sides)),height*(.10f+.50f*lot(seed,2)))
        val c=colors[(seed.mod(colors.size))]
        if(f<.22f) {
            val p=top+Offset(0f,(1f-f/.22f)*(1f-f/.22f)*height*.4f)
            drawLine(Gold.copy(.5f),p,p+Offset(0f,9*u*(1f-f/.3f)),1.2f*u,StrokeCap.Round)
            continue
        }
        val g=(f-.22f)/.78f
        val open=1f-(1f-g)*(1f-g)*(1f-g)
        val fade=((1f-g)*1.6f).coerceAtMost(1f)
        val far=(20f+16f*lot(seed,3))*u
        for(ring in 0..1) {
            val rays=if(ring==0)14 else 8
            for(i in 0 until rays) {
                val a=i*TAU/rays+lot(seed,4)*3f
                val d=Offset(cos(a),sin(a))*(far*(if(ring==0)1f else .55f))
                val drop=Offset(0f,9*u*g*g)
                val tone=if(ring==0)c else lerp(c,Color.White,.55f)
                drawLine(tone.copy(.55f*fade),top+d*(open*.72f)+drop,top+d*open+drop,1.1f*u,StrokeCap.Round)
                drawCircle(lerp(tone,Color.White,.3f).copy(fade),1.25f*u,top+d*open+drop)
            }
        }
    }
}
private fun DrawScope.balloon(o:Offset,r:Float,i:Int) {
    val a=Party[(i*2)%Party.size]
    val hull=shape { moveTo(o.x-r*.28f,o.y+r*1.35f);cubicTo(o.x-r*1.5f,o.y+r*.1f,o.x-r*.95f,o.y-r,o.x,o.y-r);cubicTo(o.x+r*.95f,o.y-r,o.x+r*1.5f,o.y+r*.1f,o.x+r*.28f,o.y+r*1.35f);close() }
    drawPath(hull,a)
    clipPath(hull) {
        drawOval(Cream,Offset(o.x-r*.62f,o.y-r*1.1f),Size(r*1.24f,r*2.7f))
        drawOval(a,Offset(o.x-r*.26f,o.y-r*1.1f),Size(r*.52f,r*2.7f))
    }
    drawPath(hull,Edge.copy(.48f),style=Stroke(r*.075f))
    drawCircle(Cream.copy(.76f),r*.13f,o-Offset(.45f,.48f)*r)
    for(s in listOf(-1f,1f))drawLine(Wood,o+Offset(s*r*.26f,r*1.35f),o+Offset(s*r*.22f,r*1.72f),r*.06f)
    drawRoundRect(Wood,o+Offset(-r*.28f,r*1.68f),Size(r*.56f,r*.40f),CornerRadius(r*.1f))
}
private fun DrawScope.bat(o:Offset,s:Float,beat:Float,c:Color) {
    val up=.45f*sin(beat)
    for(side in listOf(-1f,1f))drawPath(shape {
        moveTo(o.x,o.y-s*.22f)
        quadraticTo(o.x+side*s*.6f,o.y-s*(.5f+up),o.x+side*s*1.5f,o.y-s*(.15f+up))
        quadraticTo(o.x+side*s*1.15f,o.y-s*up*.5f,o.x+side*s*1.0f,o.y+s*(.28f-up*.5f))
        quadraticTo(o.x+side*s*.72f,o.y-s*.02f,o.x+side*s*.48f,o.y+s*.28f)
        quadraticTo(o.x+side*s*.3f,o.y+s*.02f,o.x,o.y+s*.3f);close()
    },c)
    drawOval(c,o-Offset(s*.2f,s*.32f),Size(s*.4f,s*.76f))
    for(side in listOf(-1f,1f))drawPath(poly(o.x+side*s*.18f,o.y-s*.2f,o.x+side*s*.16f,o.y-s*.54f,o.x,o.y-s*.28f),c)
}

// ---- Around the window of the rocket. Design units as in Rockets.kt, the window has its middle at (0,0). ----

private inline fun DrawScope.ring(n:Int,r:Float,shift:Float=.5f,draw:DrawScope.(Int,Offset,Float)->Unit) {
    for(i in 0 until n) { val a=(i+shift)*TAU/n;draw(i,Offset(sin(a),-cos(a))*r,a) }
}
// Two curved leaves growing from the same stem, laid along the tangent of the wreath.
private val sprig="M-1 0Q-.3 -1.26 1.24 -1.05Q.74 -.12 -1 0ZM-.72 .06Q.44 .02 1.14 .85Q-.18 1.03 -.72 .06Z".shape()
private val vein="M-.72 0Q.06 -.51 .76 -.78M-.64 .08Q.08 .25 .71 .64".shape()

private fun DrawScope.greens(tone:Color,r:Float,n:Int) {
    val shade=lerp(tone,Edge,.42f)
    val gleam=lerp(tone,artSea,.45f)
    drawCircle(shade,r,Offset.Zero,style=Stroke(1.38f))
    ring(n,r) { i,p,a->
        val k=1.12f+.25f*lot(i,3)
        withTransform({ translate(p.x,p.y);rotate(a*360f/TAU,Offset.Zero);scale(k,k,Offset.Zero) }) {
            drawPath(sprig,shade,style=Stroke(.13f,join=StrokeJoin.Round))
            drawPath(sprig,if(i%2==0)tone else lerp(tone,gleam,.4f))
            drawPath(vein,gleam,style=Stroke(.09f,cap=StrokeCap.Round))
        }
    }
}
private fun DrawScope.bow(o:Offset,s:Float,c:Color) {
    val dark=lerp(c,Color.Black,.28f)
    for(k in listOf(-1f,1f)) {
        drawPath(poly(o.x,o.y,o.x+k*s*.75f,o.y+s*1.5f,o.x+k*s*.42f,o.y+s*1.36f,o.x+k*s*.22f,o.y+s*1.6f),dark)
        drawPath(shape { moveTo(o.x,o.y);cubicTo(o.x+k*s*.5f,o.y-s*1.0f,o.x+k*s*1.5f,o.y-s*.75f,o.x+k*s*1.3f,o.y);cubicTo(o.x+k*s*1.4f,o.y+s*.6f,o.x+k*s*.5f,o.y+s*.5f,o.x,o.y);close() },c)
        drawPath(shape { moveTo(o.x+k*s*.25f,o.y-s*.04f);quadraticTo(o.x+k*s*.7f,o.y-s*.4f,o.x+k*s*.95f,o.y-s*.1f) },dark,style=Stroke(s*.09f,cap=StrokeCap.Round))
    }
    bead(o,s*.34f,c)
}
private fun DrawScope.pennants(n:Int,r:Float,colors:List<Color>,t:Float) {
    drawCircle(Cream,r,Offset.Zero,style=Stroke(.22f))
    ring(n,r) { i,p,a->
        rotate(Math.toDegrees(a.toDouble()).toFloat()+180f+5f*sin(t*1.6f+i),p) {
            val flag=poly(p.x-1.35f,p.y,p.x+1.35f,p.y,p.x,p.y+2.7f)
            drawPath(flag,colors[i%colors.size])
            drawPath(poly(p.x,p.y,p.x+1.35f,p.y,p.x,p.y+2.7f),Edge.copy(.19f))
            drawPath(flag,Edge.copy(.5f),style=Stroke(.12f,join=StrokeJoin.Round))
            drawLine(Cream.copy(.7f),p-Offset(1.05f,-.2f),p+Offset(1.05f,.2f),.13f,StrokeCap.Round)
        }
    }
}
/** The decoration around the porthole. It stays on the hull and never covers the glass. */
internal fun DrawScope.feastWindow(f:Feast?,t:Float) {
    val r=WINDOW+1.5f
    when(f) {
        null->Unit
        Feast.CHRISTMAS->{
            greens(Fir,r,36)
            ring(12,r) { i,p,_->
                bead(p,.94f,baubles[i%3],.72f+.24f*sin(t*1.4f+i*2f))
            }
            bow(Offset(0f,r+.2f),2.15f,Red)
        }
        Feast.SILVESTER,Feast.NEWYEAR->{
            drawCircle(Edge.copy(.52f),r,Offset.Zero,style=Stroke(.42f))
            drawCircle(Gold,r,Offset.Zero,style=Stroke(.2f))
            ring(16,r) { i,p,a->
                val big=i%2==0
                val turn=a+.12f*sin(t*1.3f+i)
                starlet(p+Offset(.04f,.09f),if(big)1.68f else 1.12f,Edge.copy(.64f),turn)
                starlet(p,if(big)1.5f else .95f,if(big)Gold else artMilk,turn)
                drawCircle(Color.White.copy((.5f+.5f*sin(t*2.1f+i*1.9f))*.9f),.26f,p)
            }
            if(f==Feast.NEWYEAR) {
                // Luck for the year: a horseshoe, open to the top so nothing falls out.
                val p=Offset(0f,r+1.4f)
                rotate(5f*sin(t*.9f),p-Offset(0f,2f)) {
                    val (at,box)=around(p,2.3f)
                    drawArc(Color(0xff5e6b82),-40f,260f,false,at,box,style=Stroke(1.55f,cap=StrokeCap.Butt))
                    drawArc(Color(0xffb9c5d8),-37f,254f,false,at,box,style=Stroke(1.15f,cap=StrokeCap.Butt))
                    for(k in 0..5) { val a=Math.toRadians(-20.0+44*k).toFloat();drawCircle(Color(0xff4b566b),.24f,p+Offset(cos(a),sin(a))*2.3f) }
                }
            } else for(s in listOf(-1f,1f))for(k in 0..2) {
                // Paper streamers curl down on both sides.
                val x=s*(8.6f+1.5f*k)
                drawPath(shape { moveTo(x,7.6f-k);for(j in 0 until 5)quadraticTo(x+(if(j%2==0)1.1f else -1.1f)+.3f*sin(t+j+k),8.6f-k+1.7f*j,x,9.4f-k+1.7f*j) },Party[(k+(if(s>0)2 else 0))%Party.size],style=Stroke(.42f,cap=StrokeCap.Round))
            }
        }
        Feast.CARNIVAL->{
            for(k in 0..2)drawPath(shape {
                for(i in 0..96) { val a=i*TAU/96;val q=Offset(sin(a),-cos(a))*(r+.85f*sin(a*9+k*TAU/3+.3f*sin(t*.7f)));if(i==0)moveTo(q.x,q.y) else lineTo(q.x,q.y) }
            },Party[k*2%Party.size],style=Stroke(.55f,cap=StrokeCap.Round,join=StrokeJoin.Round))
            ring(18,r+.2f) { i,p,_->bead(p*(1f+.09f*(lot(i,2)-.5f)),.66f,Party[(i*3+1)%Party.size]) }
        }
        Feast.EASTER->{
            greens(Color(0xff59b47f),r,32)
            ring(10,r) { i,p,a-> rotate(Math.toDegrees(a.toDouble()).toFloat()+4f*sin(t*1.1f+i),p) { egg(p,1.45f,i) } }
        }
        Feast.MAYDAY->{
            greens(Color(0xff67ba73),r,32)
            for((k,c) in Party.withIndex()) {
                val x=(k-2)*.9f
                drawPath(shape { moveTo(x*.4f,r);cubicTo(x*1.4f,r+2f,x*2.2f+.8f*sin(t*1.2f+k),r+3.4f,x*1.9f+.9f*sin(t*1.2f+k+.8f),r+5.6f) },c,style=Stroke(.55f,cap=StrokeCap.Round))
            }
            ring(8,r) { i,p,_->flower(p,.95f,Color.White,i*.5f) }
        }
        Feast.ASCENSION->pennants(18,r-.6f,listOf(Color(0xff5cb8ff),Cream),t)
        Feast.PENTECOST->{
            greens(Green,r,32)
            ring(11,r) { i,p,_->flower(p,if(i%2==0)1.75f else 1.25f,if(i%2==0)Color(0xffef5f8f) else Blossom,i+.05f*sin(t+i)) }
        }
        Feast.UNITY->pennants(18,r-.6f,Flag,t)
        Feast.HALLOWEEN->{
            drawPath(shape { for(i in 0..96) { val a=i*TAU/96;val q=Offset(sin(a),-cos(a))*(r+.4f*sin(a*11));if(i==0)moveTo(q.x,q.y) else lineTo(q.x,q.y) } },Color(0xff4a3a2c),style=Stroke(.5f))
            ring(16,r) { i,p,a->
                withTransform({ translate(p.x,p.y);rotate(a*360f/TAU,Offset.Zero) }) {
                    drawPath(sprig,if(i%2==0)Green else Fir)
                }
            }
            ring(8,r) { i,p,_->pumpkin(p,1.35f,true,.5f+.5f*sin(t*3f+i*2.1f)) }
        }
        Feast.MARTIN->{
            drawCircle(Wood,r-.4f,Offset.Zero,style=Stroke(.3f))
            ring(12,r-.4f) { i,p,_->rotate(6f*sin(t*1.2f+i),p) { lampion(p-Offset(0f,.72f),.98f,Party[i%Party.size],.6f+.4f*sin(t*2f+i*1.7f)) } }
        }
    }
}

// ---- On heads and planets ---------------------------------------------------------------------

/** A hat for something round: [o] is the middle of its brim, [w] half the width of the head. */
internal fun DrawScope.feastHat(f:Feast,o:Offset,w:Float,t:Float) {
    withTransform({ translate(o.x,o.y);scale(w,w,Offset.Zero) }) {
        when(f) {
            Feast.CHRISTMAS->{
                drawPath(shape { moveTo(-.9f,0f);quadraticTo(-.6f,-1.5f,.45f,-1.45f);quadraticTo(1.35f,-1.25f,1.35f,-.35f);quadraticTo(1.0f,-.95f,.65f,-.85f);lineTo(.9f,0f);close() },Red)
                drawLine(Color.White,Offset(-.88f,0f),Offset(.88f,0f),.38f,StrokeCap.Round)
                drawCircle(Color.White,.26f,Offset(1.34f,-.24f))
            }
            Feast.SILVESTER,Feast.CARNIVAL->{
                val cone=poly(-.72f,0f,.72f,0f,.05f,-1.65f)
                drawPath(cone,if(f==Feast.CARNIVAL)Party[4] else Party[3])
                clipPath(cone) { for(k in 0..2)drawLine(Gold,Offset(-1f,-.15f-.55f*k),Offset(1f,-.5f-.55f*k),.17f) }
                for(k in 0..4) { val a=k*TAU/5+t*.4f;drawCircle(Party[k],.15f,Offset(.05f,-1.68f)+Offset(cos(a),sin(a))*.16f) }
            }
            Feast.NEWYEAR->{
                // The hat of a chimney sweep brings luck.
                drawRect(Color(0xff4a5170),Offset(-.58f,-1.25f),Size(1.16f,1.25f))
                drawOval(Color(0xff6a7394),Offset(-.58f,-1.40f),Size(1.16f,.30f))
                drawRect(Red,Offset(-.58f,-.38f),Size(1.16f,.22f))
                drawLine(Color(0xff4a5170),Offset(-.95f,0f),Offset(.95f,0f),.22f,StrokeCap.Round)
            }
            Feast.EASTER->for(s in listOf(-1f,1f))rotate(s*(13f+2f*sin(t*1.7f)),Offset(s*.4f,.1f)) {
                drawOval(Color(0xffe9e2f2),Offset(s*.4f-.25f,-1.65f),Size(.50f,1.8f))
                drawOval(Blossom,Offset(s*.4f-.12f,-1.42f),Size(.24f,1.3f))
            }
            Feast.MAYDAY,Feast.PENTECOST->{
                for(k in 0..5) { val x=-.85f+.34f*k;rotate(-40f+16f*k,Offset(x,-.1f)) { drawOval(if(k%2==0)Green else Color(0xff6fc46a),Offset(x-.15f,-.62f+.12f*abs(k-2.5f)),Size(.30f,.55f)) } }
                for(k in listOf(-1,1,0))flower(Offset(k*.60f,if(k==0)-.32f else -.12f),if(k==0).50f else .42f,
                    if(f==Feast.MAYDAY)(if(k==0)Color.White else Color(0xffffe08a)) else if(k==0)Color(0xffef5f8f) else Blossom,k.toFloat())
            }
            Feast.ASCENSION->{
                drawOval(Color(0xffe3bd6c),Offset(-1.25f,-.24f),Size(2.5f,.48f))
                drawArc(Color(0xfff0cf85),180f,180f,true,Offset(-.68f,-.95f),Size(1.36f,1.8f))
                drawLine(Color(0xff5cb8ff),Offset(-.66f,-.12f),Offset(.66f,-.12f),.2f)
            }
            Feast.UNITY->{
                drawLine(Color(0xffd9dfec),Offset(-.4f,.2f),Offset(-.4f,-1.75f),.11f,StrokeCap.Round)
                for((k,c) in Flag.withIndex())drawPath(shape {
                    val y=-1.72f+.31f*k
                    val dip=.10f*sin(t*2.4f)
                    moveTo(-.36f,y);quadraticTo(.3f,y+.16f+dip,.95f,y+dip);lineTo(.95f,y+.33f+dip);quadraticTo(.3f,y+.49f+dip,-.36f,y+.33f);close()
                },c)
            }
            Feast.HALLOWEEN->{
                drawPath(shape { moveTo(-.68f,0f);quadraticTo(-.3f,-.9f,.05f,-1.35f);quadraticTo(.3f,-1.75f,.85f,-1.55f);quadraticTo(.45f,-1.35f,.5f,-1.0f);lineTo(.68f,0f);close() },Color(0xff5a4390))
                drawOval(Color(0xff6d53ab),Offset(-1.2f,-.2f),Size(2.4f,.42f))
                drawLine(Pumpkin,Offset(-.6f,-.2f),Offset(.6f,-.2f),.2f)
            }
            Feast.MARTIN->{
                drawLine(Wood,Offset(.35f,.2f),Offset(-.3f,-1.5f),.1f,StrokeCap.Round)
                rotate(8f*sin(t*1.4f),Offset(-.3f,-1.5f)) { lampion(Offset(-.3f,-1.5f),.42f,Gold,.7f+.3f*sin(t*2.2f)) }
            }
        }
    }
}
/** What a planet of radius [r] wears on the star map. */
internal fun DrawScope.feastPlanet(f:Feast?,o:Offset,r:Float,t:Float,i:Int) {
    if(f==null)return
    if(f==Feast.CHRISTMAS) {
        // Fresh snow on the upper side, with a wavy edge.
        val snow=shape {
            val (at,box)=around(o,r*1.05f)
            arcTo(Rect(at,box),205f,130f,true)
            for(k in 0 until 4) {
                val a=Math.toRadians(335.0-130.0*(k+1)/4).toFloat()
                val m=Math.toRadians(335.0-130.0*(k+.5)/4).toFloat()
                val low=if((k+i)%2==0).42f else .62f
                quadraticTo(o.x+cos(m)*r*low,o.y+sin(m)*r*low,o.x+cos(a)*r*(if(k==3)1.05f else .80f),o.y+sin(a)*r*(if(k==3)1.05f else .80f))
            }
            close()
        }
        drawPath(snow,Color(0xfff4f9ff))
        drawPath(snow,artSky.copy(.6f),style=Stroke(r*.046f))
        return
    }
    val lean=-16f+32f*lot(i,8)
    rotate(lean,o) { feastHat(f,o-Offset(0f,r*.90f),r*.66f,t) }
}

/** On top of the navigation pill: snow in winter, a meadow with eggs at Easter. [y] is the edge. */
internal fun DrawScope.feastDock(f:Feast?,y:Float,light:Boolean) {
    val u=1.dp.toPx()
    val from=27*u
    val to=size.width-27*u
    when(f) {
        Feast.CHRISTMAS->{
            // Soft drifts of uneven height, with a few drops that hang over the edge.
            val n=7
            val step=(to-from)/n
            fun top(i:Int)=y-(if(i==0 || i==n)0f else 3.2f+2.6f*lot(i,1))*u
            val snow=shape {
                moveTo(from,y+u)
                lineTo(from,top(0))
                for(i in 0 until n)cubicTo(from+step*(i+.45f),top(i),from+step*(i+.55f),top(i+1),from+step*(i+1),top(i+1))
                lineTo(to,y+u)
                for(i in 13 downTo 1) {
                    val x=from+(to-from)*i/14
                    val deep=if(lot(i,3)>.45f)(3f+4f*lot(i,4))*u else 1.6f*u
                    quadraticTo(x+9*u,y+1.4f*u,x+3.4f*u,y+1.8f*u)
                    cubicTo(x+2.6f*u,y+deep*1.3f,x-2.6f*u,y+deep*1.3f,x-3.4f*u,y+1.8f*u)
                }
                close()
            }
            drawPath(snow,Color(0xfff4f9ff))
            if(light)drawPath(snow,Color(0xff8fb0d6).copy(.6f),style=Stroke(.8f*u))
        }
        Feast.EASTER->{
            for(i in 0 until 60) {
                val x=from+(to-from)*(i+lot(i,1))/60
                drawLine(lerp(Color(0xff4fae4a),Color(0xffa6df6b),lot(i,2)),Offset(x,y+u),Offset(x+(lot(i,3)-.5f)*5*u,y-(3.5f+4f*lot(i,4))*u),1.3f*u,StrokeCap.Round)
            }
            for((k,x) in listOf(.12f,.20f,.63f,.88f).withIndex())rotate(-14f+28f*lot(k,5),Offset(from+(to-from)*x,y)) { egg(Offset(from+(to-from)*x,y-3.4f*u),4.6f*u,k+1) }
        }
        else->Unit
    }
}

// ---- Where the pilot has landed ---------------------------------------------------------------

/** Something set up beside the pilot. It stands on [foot], [s] is its height. */
internal fun DrawScope.feastProp(f:Feast,foot:Offset,s:Float,t:Float) {
    withTransform({ translate(foot.x,foot.y);scale(s,s,Offset.Zero) }) {
        when(f) {
            Feast.CHRISTMAS->{
                drawRect(Wood,Offset(-.06f,-.18f),Size(.12f,.2f))
                for((k,y) in listOf(-.12f,-.36f,-.60f).withIndex()) {
                    val w=.38f-.09f*k
                    drawPath(shape { moveTo(0f,y-.40f);lineTo(w,y);quadraticTo(w*.5f,y+.07f,0f,y+.03f);quadraticTo(-w*.5f,y+.07f,-w,y);close() },lerp(Fir,Color(0xff6fd08a),.13f*k+.1f))
                    drawPath(shape { moveTo(-w*.80f,y-.07f);quadraticTo(0f,y+.02f,w*.62f,y-.13f) },Gold.copy(.8f),style=Stroke(.018f,cap=StrokeCap.Round))
                }
                for((k,p) in listOf(Offset(-.22f,-.16f),Offset(.05f,-.20f),Offset(.25f,-.17f),Offset(-.12f,-.42f),Offset(.15f,-.44f),Offset(-.02f,-.66f)).withIndex()) {
                    val lit=.5f+.5f*sin(t*2.2f+k*1.9f)
                    drawCircle(Party[k%4].copy(.28f*lit),.085f,p)
                    bead(p,.05f,lerp(baubles[k%3],Color.White,.3f*lit))
                }
                starlet(Offset(0f,-1.02f),.12f,Gold,.08f*sin(t))
                drawRoundRect(Color(0xff5cb8ff),Offset(.20f,-.20f),Size(.26f,.21f),CornerRadius(.02f))
                drawLine(Cream,Offset(.33f,-.20f),Offset(.33f,.01f),.045f)
                bow(Offset(.33f,-.22f),.075f,Cream)
            }
            Feast.SILVESTER->{
                // A rocket in a bottle, its fuse already burning.
                rotate(9f,Offset.Zero) {
                    drawLine(Color(0xffc99a66),Offset(0f,-.15f),Offset(0f,-.62f),.03f)
                    drawRoundRect(Red,Offset(-.09f,-.92f),Size(.18f,.34f),CornerRadius(.03f))
                    for(y in listOf(-.84f,-.72f))drawLine(Gold,Offset(-.09f,y),Offset(.09f,y+.05f),.04f)
                    drawPath(poly(-.14f,-.91f,.14f,-.91f,0f,-1.14f),Party[3])
                    val spark=Offset(.12f+.01f*sin(t*9f),-.56f)
                    drawLine(Cream,Offset(.05f,-.6f),spark,.02f)
                    for(k in 0..6) { val a=k*TAU/7+floor(t*8f)*1.3f;drawLine(Gold,spark,spark+Offset(cos(a),sin(a))*(.07f+.06f*lot(k,(t*8f).toInt())),.016f,StrokeCap.Round) }
                    drawCircle(Color.White,.03f,spark)
                }
                drawPath(shape { moveTo(-.15f,0f);lineTo(-.15f,-.30f);quadraticTo(-.14f,-.40f,-.065f,-.44f);lineTo(-.065f,-.56f);lineTo(.065f,-.56f);lineTo(.065f,-.44f);quadraticTo(.14f,-.40f,.15f,-.30f);lineTo(.15f,0f);close() },Color(0xff3f8f63).copy(.88f))
                drawRect(Cream,Offset(-.15f,-.27f),Size(.30f,.15f))
                drawLine(Color.White.copy(.5f),Offset(-.10f,-.06f),Offset(-.10f,-.10f),.03f,StrokeCap.Round)
            }
            Feast.NEWYEAR->{
                val pink=Color(0xffffa3b8)
                val dark=Color(0xffd86f8b)
                for(x in listOf(-.24f,-.10f,.12f,.25f))drawLine(dark,Offset(x,-.16f),Offset(x,-.03f),.09f,StrokeCap.Round)
                drawPath(shape { moveTo(.36f,-.42f);cubicTo(.52f,-.44f,.44f,-.62f,.38f,-.52f);cubicTo(.36f,-.44f,.5f,-.42f,.52f,-.54f) },dark,style=Stroke(.03f,cap=StrokeCap.Round))
                drawOval(enamel(pink,Offset(-.2f,-.62f),Offset(.1f,-.03f)),Offset(-.38f,-.62f),Size(.78f,.54f))
                val nod=.012f*sin(t*1.6f)
                translate(0f,nod) {
                    for(s in listOf(-1f,1f))drawPath(poly(-.30f+s*.17f-.07f,-.70f,-.30f+s*.17f+.07f,-.70f,-.30f+s*.21f,-.86f),dark)
                    drawCircle(pink,.25f,Offset(-.30f,-.52f))
                    drawOval(dark,Offset(-.42f,-.54f),Size(.24f,.17f))
                    for(s in listOf(-1f,1f)) { drawCircle(Edge,.022f,Offset(-.30f+s*.05f,-.455f));drawCircle(Edge,.028f,Offset(-.30f+s*.12f,-.61f)) }
                }
                // The coin for luck.
                drawCircle(Color(0xffd39a1e),.12f,Offset(.14f,-.38f))
                drawCircle(Gold,.095f,Offset(.14f,-.38f))
                drawLine(Color(0xffb27d10),Offset(.14f,-.43f),Offset(.14f,-.33f),.028f,StrokeCap.Round)
            }
            Feast.CARNIVAL->{
                rotate(16f,Offset(0f,-.1f)) {
                    val tube=poly(-.12f,-.04f,.12f,-.04f,.22f,-.58f,-.22f,-.58f)
                    drawPath(tube,enamel(Party[4],Offset(-.19f,-.48f),Offset(.14f,-.03f)))
                    clipPath(tube) { for(k in 0..3)drawLine(Gold,Offset(-.3f,-.1f-.17f*k),Offset(.3f,-.22f-.17f*k),.05f) }
                    drawOval(Edge,Offset(-.22f,-.63f),Size(.44f,.11f))
                    for(k in 0 until 18) {
                        val f0=(t*.42f+lot(k,1)).mod(1f)
                        val a=(lot(k,2)-.5f)*1.5f
                        val p=Offset(sin(a)*f0*.62f,-.62f-(1.25f*f0-.95f*f0*f0)*1.1f)
                        rotate(f0*500f+k*40f,p) { drawRect(Party[k%Party.size].copy(((1f-f0)*3f).coerceAtMost(1f)),p-Offset(.035f,.02f),Size(.07f,.04f)) }
                    }
                }
            }
            Feast.EASTER->{
                for(k in 0..8)drawLine(lerp(Green,Color(0xffa6df6b),lot(k,1)),Offset(-.36f+.09f*k,0f),Offset(-.40f+.10f*k,-.24f-.14f*lot(k,2)),.035f,StrokeCap.Round)
                for((k,p) in listOf(Offset(-.20f,-.28f),Offset(.20f,-.27f),Offset(0f,-.36f)).withIndex())rotate(-18f+18f*k+3f*sin(t*1.2f+k),p) { egg(p,.21f,k) }
                drawArc(Color(0xffb98548),0f,180f,true,Offset(-.44f,-.44f),Size(.88f,.46f))
                for(k in 0..5)drawLine(Color(0xff8a5a2c),Offset(-.40f+.15f*k,-.20f),Offset(-.30f+.12f*k,-.05f),.022f,StrokeCap.Round)
                drawLine(Color(0xffd8a666),Offset(-.44f,-.21f),Offset(.44f,-.21f),.06f,StrokeCap.Round)
            }
            Feast.MAYDAY->{
                drawLine(Cream,Offset(0f,0f),Offset(0f,-1.05f),.05f,StrokeCap.Round)
                for(k in 0..6)drawLine(Color(0xff5cb8ff),Offset(-.025f,-.05f-.14f*k),Offset(.025f,-.11f-.14f*k),.03f)
                for((k,c) in Party.withIndex()) {
                    val x=(k-2)*.13f
                    drawPath(shape { moveTo(x*.8f,-.80f);cubicTo(x*2.2f,-.62f,x*1.8f+.06f*sin(t*1.5f+k),-.42f,x*2.4f+.07f*sin(t*1.5f+k+1f),-.22f) },c,style=Stroke(.035f,cap=StrokeCap.Round))
                }
                drawOval(Green,Offset(-.30f,-.89f),Size(.60f,.16f),style=Stroke(.075f))
                for(k in 0..5) { val a=k*TAU/6;flower(Offset(.30f*cos(a),-.81f+.08f*sin(a)),.055f,if(k%2==0)Color.White else Blossom) }
                for(k in listOf(-1f,0f,1f))drawLine(Color(0xff86d46b),Offset(0f,-1.02f),Offset(.12f*k,-1.17f+.03f*abs(k)),.05f,StrokeCap.Round)
            }
            Feast.ASCENSION->{
                val sway=.03f*sin(t*.9f)
                drawLine(Cream,Offset(-.16f,0f),Offset(sway-.05f,-.30f),.016f)
                drawLine(Cream,Offset(.16f,0f),Offset(sway+.05f,-.30f),.016f)
                balloon(Offset(sway,-.86f),.30f,1)
            }
            Feast.PENTECOST->{
                for((k,p) in listOf(Offset(-.26f,-.42f),Offset(.27f,-.46f),Offset(0f,-.68f)).withIndex()) {
                    val q=p+Offset(.02f*sin(t*1.1f+k),0f)
                    drawPath(shape { moveTo(p.x*.25f,0f);quadraticTo(p.x*.3f,p.y*.6f,q.x,q.y) },Green,style=Stroke(.035f,cap=StrokeCap.Round))
                    for(s in listOf(-1f,1f))drawOval(lerp(Green,Color.White,.12f),Offset(p.x*.45f+s*.10f-.09f,p.y*.42f-.035f),Size(.18f,.07f))
                    flower(q,.21f,listOf(Blossom,Color(0xffffc2d4),Color(0xffef5f8f))[k],k+.05f*sin(t))
                }
            }
            Feast.UNITY->{
                drawLine(Color(0xffd9dfec),Offset(-.28f,0f),Offset(-.28f,-1.08f),.04f,StrokeCap.Round)
                drawCircle(Gold,.045f,Offset(-.28f,-1.1f))
                for((k,c) in Flag.withIndex())drawPath(shape {
                    val y=-1.02f+.15f*k
                    fun wave(x:Float)=.035f*sin(t*2.6f-x*7f)*(x*1.6f)
                    moveTo(-.26f,y)
                    for(j in 1..8)lineTo(-.26f+.085f*j,y+wave(j/8f))
                    for(j in 8 downTo 0)lineTo(-.26f+.085f*j,y+.152f+wave(j/8f))
                    close()
                },c)
            }
            Feast.HALLOWEEN->{
                val flicker=.6f+.25f*sin(t*7f)+.15f*sin(t*11.3f)
                drawCircle(Color(0xffffb52e).copy(.10f+.07f*flicker),.58f,Offset(0f,-.34f))
                pumpkin(Offset(0f,-.34f),.42f,true,flicker)
            }
            Feast.MARTIN->{
                drawPath(shape { moveTo(.24f,0f);lineTo(.10f,-1.0f);quadraticTo(.04f,-1.10f,-.10f,-1.04f) },Wood,style=Stroke(.045f,cap=StrokeCap.Round))
                val hook=Offset(-.10f,-1.04f)
                rotate(7f*sin(t*1.3f),hook) {
                    val lit=.75f+.25f*sin(t*2.4f)
                    lampion(hook,.27f,Gold,lit)
                    // The lantern smiles, as they do.
                    val m=hook+Offset(0f,.34f)
                    for(s in listOf(-1f,1f))drawCircle(Edge,.027f,m+Offset(s*.09f,-.04f))
                    val (at,box)=around(m,.10f)
                    drawArc(Edge,25f,130f,false,at,box,style=Stroke(.025f,cap=StrokeCap.Round))
                }
            }
        }
    }
}
/** Without ground to stand on it drifts by on a small rock. */
internal fun DrawScope.feastRock(f:Feast,o:Offset,s:Float,t:Float) {
    val at=o+Offset(0f,s*.07f*sin(t*.8f))
    rotate(5f*sin(t*.5f),at) {
        feastProp(f,at+Offset(0f,s*.03f),s,t)
        drawPath(shape {
            moveTo(at.x-s*.52f,at.y);quadraticTo(at.x,at.y-s*.06f,at.x+s*.52f,at.y+s*.01f)
            lineTo(at.x+s*.36f,at.y+s*.20f);lineTo(at.x+s*.10f,at.y+s*.34f);lineTo(at.x-s*.22f,at.y+s*.28f);lineTo(at.x-s*.44f,at.y+s*.14f);close()
        },Color(0xff6f7690))
        drawPath(poly(at.x-s*.44f,at.y+s*.14f,at.x+s*.36f,at.y+s*.20f,at.x+s*.10f,at.y+s*.34f,at.x-s*.22f,at.y+s*.28f),Color(0xff555b73))
        drawCircle(Color(0xff555b73),s*.045f,at+Offset(-s*.12f,s*.08f))
        drawCircle(Color(0xff555b73),s*.03f,at+Offset(s*.20f,s*.08f))
    }
}
