package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/*
 * The little shows of the help page. Every one is a loop of a few steps that plays each sentence of its page, drawn from nothing but the step, how far it
 * has run and the clock, with the worlds, figures and rockets of the game itself. A tap plays the next step at once.
 * Each layer lies at a depth: near ones move further than far ones when the page is swiped or the phone is tilted.
 */

private const val TAU=(2*PI).toFloat()
private const val UP=(-PI/2).toFloat()
private val Daylight=Offset(-.62f,-.78f)
private val Right=Color(0xff58e38c)
private val Wrong=Color(0xffff6476)
private val Blue=Color(0xff62c6ff)
private val Gold=Color(0xffffcf3f)
private val Dull=Color(0xff8b90a0)
private val Cream=Color(0xfffff3dc)

/** What one frame of a show depends on. [slide] is how far the page is from the middle, in pages, [lean] the tilt. */
internal class Shot(val step:Int,val p:Float,val t:Float,val slide:Float,val lean:Float,
    /** Runs from 1 to 0 after a tap: whoever is on stage jumps for joy. */ val joy:Float=0f,
    /** The very first run after the page was opened: nothing is left over from an earlier round that would have to leave. */ val fresh:Boolean=false)

/** A drop of nebula that can be drawn anywhere on a canvas. */
private class Blob {
    private val n=56
    private val x=FloatArray(n)
    private val y=FloatArray(n)
    private val pts=FloatArray(2*n)
    private val path=Path()
    private val gas=Gas()
    fun draw(scope:DrawScope,o:Offset,r:Float,colors:List<Color>,t:Float,seed:Int)=with(scope) {
        if(r<1f)return@with
        // The gas fills the size of its canvas, so the drop gets a canvas of its own.
        inset(o.x-r,o.y-r,size.width-o.x-r,size.height-o.y-r) {
            for(i in 0 until n) { val a=TAU*i/n;x[i]=r+cos(a)*r*.93f;y[i]=r+sin(a)*r*.93f }
            path.skin(x,y,pts) { _,u-> r*.05f*(.6f*sin(3*u+t*1.3f+seed)+.4f*sin(5*u-t*.9f+seed)) }
            fluidBody(path,colors,t+seed,1f,.06f,seed,null,core=true,gas=gas)
        }
    }
}

/** Everything the shows use again from frame to frame. */
internal class Props(val measurer:TextMeasurer,private val light:Boolean=false) {
    /** For thin lines straight on the sky. */
    val ink=if(light)Color(0xff4a4f63) else Color.White
    /** [tone] as a colour for words straight on the sky. */
    fun words(tone:Color,more:Float=0f)=if(light)lerp(tone,Deep,.62f-.2f*more) else lerp(tone,Color.White,.42f+.4f*more)
    val shade=if(light)null else NebulaShadow
    val vessels=List(5) { Vessel() }
    val works=Clockwork(.4f)
    val pen=StarPen()
    /** A galaxy with a few terms that sit, some that fade and many still to come. */
    val galaxy by lazy { GalaxyArt(FloatArray(90) { if(it%5==0)1f else if(it%3==0).4f else 0f },Subject.ARBEITSPLATZ.color,Form.HOME) }
    /** Three subjects of the glossary. In the first one a few terms are still to be lit. */
    val glossary by lazy { listOf(Subject.WISO,Subject.NETZWERKE,Subject.SICHERHEIT).mapIndexed { k,x->
        val stars=FloatArray(110-15*k) { if(it%3==0)1f else if(it%4==0).4f else 0f }
        GalaxyArt(stars,x.color,Form.of(x.title),if(k==0)stars.indices.filter { it%15==0 }.toSet() else emptySet())
    } }
    val blue=mediumColors(Blue)
    val red=mediumColors(Wrong)
    val gold=mediumColors(Gold)
    val green=mediumColors(Right)
    private val blobs=List(6) { Blob() }
    fun blob(scope:DrawScope,i:Int,o:Offset,r:Float,colors:List<Color>,t:Float)=blobs[i].draw(scope,o,r,colors,t,i*13+5)
    val poses=List(2) { Pose() }
}

private fun part(p:Float,from:Float,to:Float)=((p-from)/(to-from)).coerceIn(0f,1f)
private fun soft(p:Float,from:Float=0f,to:Float=1f)=smoothstep(from,to,p)
/** Swings a little past 1 and settles there. */
private fun pop(x:Float)=if(x<=0f)0f else if(x>=1f)1f else 1f-exp(-6.5f*x)*cos(10f*x)
private fun mix(a:Offset,b:Offset,k:Float)=a+(b-a)*k
/** A throw from [a] to [b] that rises [lift] above the straight line. */
private fun arc(a:Offset,b:Offset,k:Float,lift:Float)=mix(a,b,k)-Offset(0f,lift*4f*k*(1f-k))

/**
 * The shift of a layer: [z] is -1 far away, 0 with the page and 1 right in front of you. Far layers lag behind only while
 * the page is on its way. When it has gone they have caught up and gone with it: a world that is still in the picture of
 * the next page would vanish at once when the pager lets go of its page.
 */
private fun DrawScope.depth(z:Float,s:Shot)=Offset(s.slide*size.width*(.55f*z*(1f-s.slide*s.slide)+.35f*s.slide*s.slide)+(s.lean*30f+3f*sin(s.t*.31f)).dp.toPx()*z,2.5f.dp.toPx()*sin(s.t*.43f+1f)*z)

/** Text in the face for numbers, its middle at [o]. [scale] grows it without measuring again. */
private fun DrawScope.figures(measurer:TextMeasurer,text:String,o:Offset,px:Float,color:Color,scale:Float=1f,face:FontFamily=Mono,shade:Shadow?=NebulaShadow) {
    if(scale<=.01f)return
    val layout=measurer.measure(text,TextStyle(color=color,fontFamily=face,fontWeight=FontWeight.ExtraBold,fontSize=(px/density/fontScale).toSp0(),shadow=shade),softWrap=false,maxLines=1)
    withTransform({ scale(scale,scale,o) }) { drawText(layout,topLeft=o-Offset(layout.size.width/2f,layout.size.height/2f)) }
}
private fun Float.toSp0()=androidx.compose.ui.unit.TextUnit(this,androidx.compose.ui.unit.TextUnitType.Sp)

/** A word straight on the sky. */
private fun DrawScope.label(props:Props,text:String,o:Offset,px:Float,color:Color,scale:Float=1f)=figures(props.measurer,text,o,px,color,scale,Prose,props.shade)

/** One of the app's signs with its middle at [o]. */
private fun DrawScope.mark(icon:Int,o:Offset,s:Float,color:Color) {
    if(s<1f)return
    inset(o.x-s/2,o.y-s/2,size.width-o.x-s/2,size.height-o.y-s/2) { sign(icon,color) }
}
private fun DrawScope.gleam(o:Offset,s:Float,t:Float,seed:Int) {
    if(s<1f)return
    inset(o.x-s/2,o.y-s/2,size.width-o.x-s/2,size.height-o.y-s/2) { spark((t/3.6f+seed*.21f)%1f,true,Gold,seed) }
}

/** A figure of the crew, [h] tall, standing on [feet]. On firm [ground] it casts a shadow, which stays there when it jumps. */
private fun DrawScope.crew(pilot:Pilot,feet:Offset,h:Float,s:Shot,mood:Mood,pose:Pose,turn:Float=0f,squash:Float=0f,ground:Boolean=false) {
    val k=1f-s.joy
    val glee=s.joy>0f
    val hop=if(glee)h*.2f*sin(PI.toFloat()*min(1f,k*1.35f)) else 0f
    if(glee)pose.cheer(s.t,min(1f,s.joy*4f))
    if(ground) {
        val wide=h*(.46f-.5f*hop/h)
        drawOval(Color(0xff0a0e1a).copy(.34f),feet-Offset(wide/2,wide*.10f),Size(wide,wide*.2f))
    }
    val press=squash+if(glee)-.5f*sin(TAU*k)*s.joy else 0f
    withTransform({
        translate(feet.x-h/2,feet.y-h*.94f-hop)
        scale(h/100f,h/100f,Offset.Zero)
        rotate(turn,Offset(50f,56f))
        scale(1f+.16f*press,1f-.16f*press,Offset(50f,94f))
    }) { pilotFigure(pilot,if(glee)Mood.DELIGHT else mood,(s.t/4.9f)%1f,pose) }
}

private fun Pose.rest(t:Float) { legL=0f;legR=0f;armL=156f+4f*sin(t*2.1f);armR=156f-4f*sin(t*2.1f);lookX=0f;lookY=0f;blink=-1f;gasp=false }
private fun Pose.float(t:Float) { rest(t);legL=14f*sin(t*.9f);legR=14f*sin(t*.9f+1.7f);armL=112f+24f*sin(t*.8f);armR=112f+24f*sin(t*.8f+2f) }
private fun Pose.cheer(t:Float,k:Float=1f) { armL+=(20f+10f*sin(t*13f)-armL)*k;armR+=(20f-10f*sin(t*13f)-armR)*k }

/** A question card, [h] tall, with its middle at [o]. [turn] flips it around its upright axis, 0 shows the front. */
private fun DrawScope.quizCard(o:Offset,h:Float,tone:Color,icon:Int,alpha:Float=1f,tilt:Float=0f,turn:Float=0f,ink:Color=tone) {
    val w=h*.72f
    val c=cos(turn)
    withTransform({ rotate(tilt,o);scale(kotlin.math.abs(c).coerceAtLeast(.04f),1f,o) }) {
        val at=o-Offset(w/2,h/2)
        val round=CornerRadius(h*.13f)
        drawRoundRect(Color.Black.copy(.22f*alpha),at+Offset(0f,h*.04f),Size(w,h),round)
        drawRoundRect(lerp(Deep,tone,.24f).copy(alpha),at,Size(w,h),round)
        drawRoundRect(tone.copy(.9f*alpha),at,Size(w,h),round,style=Stroke(h*.032f))
        if(c>0f) {
            mark(icon,o-Offset(0f,h*.09f),h*.42f,ink.copy(alpha))
            for(i in 0..1)drawLine(tone.copy(.5f*alpha),o+Offset(-w*.28f,h*(.24f+.11f*i)),o+Offset(w*(if(i==0).28f else .1f),h*(.24f+.11f*i)),h*.034f,StrokeCap.Round)
        }
    }
}

/** The bookmark on a card, [h] tall. [k] says how far it hangs down. */
private fun DrawScope.ribbon(o:Offset,h:Float,k:Float,alpha:Float=1f) {
    if(k<=0f)return
    val w=h*.17f
    val top=o+Offset(h*.14f,-h*.53f)
    val long=h*.36f*k
    drawPath(Path().apply { moveTo(top.x,top.y);lineTo(top.x+w,top.y);lineTo(top.x+w,top.y+long);lineTo(top.x+w/2,top.y+long-w*.45f*min(1f,k));lineTo(top.x,top.y+long);close() },
        Brush.verticalGradient(listOf(Color(0xffffe48a),Color(0xfff0b02a)),top.y,top.y+long.coerceAtLeast(1f)),alpha)
}

/** A ring of small drops that fly apart, [k] from 0 to 1. */
private fun DrawScope.burst(o:Offset,r:Float,k:Float,colors:List<Color>,n:Int=12) {
    if(k<=0f || k>=1f)return
    for(i in 0 until n) {
        val a=TAU*i/n+.4f*hash(i,7)
        val far=r*(.55f+.75f*k*(.7f+.6f*hash(i,8)))
        drawCircle(colors[i%colors.size].copy(1f-k),r*.09f*(1f-k*.6f)*(.7f+.6f*hash(i,9)),o+Offset(cos(a),sin(a))*far+Offset(0f,r*.35f*k*k))
    }
}

/** A soft light behind the action. */
private fun DrawScope.lamp(o:Offset,r:Float,color:Color,alpha:Float) {
    if(alpha>0f && r>1f)drawCircle(Brush.radialGradient(0f to color.copy(alpha),.5f to color.copy(alpha*.36f),1f to color.copy(0f),center=o,radius=r),r,o)
}
/** Lets a wide light run out softly at the lower edge of the show, so that the words below stay on a calm ground. */
private fun DrawScope.fading(u:Float,draw:DrawScope.()->Unit) {
    val far=size.width
    drawContext.canvas.saveLayer(Rect(-far,-far,size.width+far,size.height+8f*u),Paint())
    draw()
    drawRect(Brush.verticalGradient(listOf(Color.Black,Color.Transparent),size.height-16f*u,size.height+4f*u),Offset(-far,-far),Size(3*far,far+size.height+8f*u),blendMode=BlendMode.DstIn)
    drawContext.canvas.restore()
}
/** A dashed orbit whose dashes wander along it. */
private fun DrawScope.orbit(o:Offset,rx:Float,ry:Float,u:Float,t:Float,ink:Color,alpha:Float=.16f)=
    drawOval(ink.copy(alpha),o-Offset(rx,ry),Size(2*rx,2*ry),style=Stroke(.5f*u,cap=StrokeCap.Round,pathEffect=PathEffect.dashPathEffect(floatArrayOf(1.2f*u,2.6f*u),t*2f*u)))
/** What a canvas is higher than wide, in hundredths of its width; tall pages spread their shows out. */
private fun DrawScope.spare(u:Float)=(size.height/u-100f).coerceIn(0f,50f)

private val heart="M12 20.5L4 12.4C-1.4 5.6 7 1 12 7C17 1 25.4 5.6 20 12.4Z".shape()
/** A life, [s] wide. With [broken] above 0 it cracks and its halves fall apart. */
private fun DrawScope.life(o:Offset,s:Float,broken:Float=0f) {
    if(s<1f || broken>=1f)return
    val fade=1f-broken*broken
    fun half(side:Int)=withTransform({
        translate(o.x+side*s*.42f*broken,o.y+s*(1.5f*broken*broken-.25f*broken))
        rotate(side*46f*broken,Offset.Zero)
        scale(s/24f,s/24f,Offset.Zero)
        translate(-12f,-12f)
    }) {
        val seam=Path().apply {
            moveTo(12f,-2f);lineTo(12f,6f);lineTo(9.4f,10f);lineTo(14f,13.4f);lineTo(11f,17f);lineTo(12f,26f)
            lineTo(12f+side*20f,26f);lineTo(12f+side*20f,-2f);close()
        }
        clipPath(seam) { flesh(fade) }
    }
    if(broken>0f) { half(-1);half(1) } else withTransform({ translate(o.x-s/2,o.y-s/2);scale(s/24f,s/24f,Offset.Zero) }) { flesh(1f) }
}
private fun DrawScope.flesh(alpha:Float) {
    drawPath(heart,Brush.verticalGradient(listOf(Color(0xffff8d8f),Color(0xffe8405c)),3f,20f),alpha)
    drawPath(heart,Color(0xffffc0bd).copy(.6f*alpha),style=Stroke(1f))
    drawOval(Color.White.copy(.6f*alpha),Offset(5.2f,6f),Size(4.4f,2.7f))
}

/** Mira's stand: a small station with a striped awning, [h] tall, its middle at [o]. */
private fun DrawScope.stand(o:Offset,h:Float,s:Shot,mood:Mood) {
    if(h<2f)return
    val w=h*1.02f
    lamp(o,h*1.05f,Gold,.24f)
    // Two quiet jets keep it in its place.
    for(side in intArrayOf(-1,1)) {
        val jet=o+Offset(side*w*.28f,h*.46f)
        lamp(jet+Offset(0f,h*.05f),h*(.15f+.02f*sin(s.t*19f+side)),Blue,.75f)
        drawRoundRect(Color(0xff596381),jet-Offset(w*.07f,h*.06f),Size(w*.14f,h*.08f),CornerRadius(h*.02f))
    }
    val mast=o+Offset(w*.32f,-h*.46f)
    drawLine(Color(0xff8d97b5),mast,mast-Offset(0f,h*.16f),h*.016f,StrokeCap.Round)
    lamp(mast-Offset(0f,h*.17f),h*.08f,Wrong,.4f+.4f*sin(s.t*3f))
    drawCircle(Color(0xffffb3ae),h*.018f,mast-Offset(0f,h*.17f))
    val hull=o-Offset(w/2,h*.38f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xff4b557a),Color(0xff232a43)),hull.y,hull.y+h*.82f),hull,Size(w,h*.82f),CornerRadius(h*.17f))
    drawRoundRect(Color(0xff8792b8).copy(.7f),hull,Size(w,h*.82f),CornerRadius(h*.17f),style=Stroke(h*.012f))
    // The lit room behind the counter.
    val room=o-Offset(w*.39f,h*.26f)
    val wide=Size(w*.78f,h*.52f)
    val pane=Path().apply { addRoundRect(RoundRect(Rect(room,wide),CornerRadius(h*.08f))) }
    drawPath(pane,Brush.radialGradient(listOf(Color(0xff86592f),Color(0xff291f2c)),o,w*.5f))
    clipPath(pane) {
        for(i in 0..2)drawLine(Color(0xffffd9a0).copy(.22f),room+Offset(wide.width*(.12f+.38f*i),0f),room+Offset(wide.width*(.12f+.38f*i),wide.height),h*.01f)
        val k=h*.0060f
        withTransform({ translate(o.x-49f*k,o.y-h*.235f+h*.008f*sin(s.t*2.2f));scale(k,k,Offset.Zero) }) { trader(mood,(s.t/5.3f)%1f,.5f+.5f*sin(s.t*5f)) }
    }
    drawRoundRect(Color(0xffd89a45),o+Offset(-w*.53f,h*.245f),Size(w*1.06f,h*.085f),CornerRadius(h*.03f))
    drawRoundRect(Cream.copy(.55f),o+Offset(-w*.5f,h*.255f),Size(w,h*.018f),CornerRadius(h*.01f))
    // The awning stirs in a wind that nobody can explain up here.
    val n=7
    val stripe=w*1.14f/n
    for(i in 0 until n) {
        val x=o.x-w*.57f+i*stripe
        val fall=h*(.17f+.012f*sin(s.t*2.4f+i*.9f))
        val top=o.y-h*.45f
        val cloth=Path().apply {
            moveTo(o.x+(x-o.x)*.88f,top);lineTo(o.x+(x+stripe-o.x)*.88f,top);lineTo(x+stripe,top+fall)
            arcTo(Rect(x,top+fall-stripe/2,x+stripe,top+fall+stripe/2),0f,180f,false);close()
        }
        drawPath(cloth,Brush.verticalGradient(if(i%2==0)listOf(Color(0xffff9569),Color(0xffd95a4a)) else listOf(Color.White,Color(0xffe9d6b8)),top,top+fall+stripe/2))
    }
    drawRoundRect(Color(0xffffc36b),o+Offset(-w*.51f,-h*.475f),Size(w*1.02f,h*.045f),CornerRadius(h*.02f))
}
/** A price: a spark and a number on a dark label. [cut] strikes the old one out and brings the new one. */
private fun DrawScope.price(o:Offset,h:Float,old:String,new:String,cut:Float,s:Shot,props:Props) {
    if(h<2f)return
    val w=h*1.9f
    drawRoundRect(Color(0xf2161c30),o-Offset(w/2,h/2),Size(w,h),CornerRadius(h*.36f))
    drawRoundRect(Gold.copy(.85f),o-Offset(w/2,h/2),Size(w,h),CornerRadius(h*.36f),style=Stroke(h*.055f))
    gleam(o-Offset(h*.42f,0f),h*.86f,s.t,2)
    val at=o+Offset(h*.38f,0f)
    if(cut<.5f) {
        figures(props.measurer,old,at,h*.58f,Color.White)
        if(cut>0f)drawLine(Wrong,at+Offset(-h*.34f,h*.22f),at+Offset(-h*.34f+h*.68f*min(1f,cut*2.6f),h*.22f-h*.44f*min(1f,cut*2.6f)),h*.08f,StrokeCap.Round)
    } else figures(props.measurer,new,at,h*.58f,Right,pop((cut-.5f)*2f))
}
/** A module as it comes over the counter, [h] tall. */
private fun DrawScope.wares(o:Offset,h:Float,tone:Color,family:Family,tilt:Float) {
    if(h<2f)return
    val w=h*.76f
    rotate(tilt,o) {
        val a=o-Offset(w/2,h/2)
        val body=Path().apply {
            moveTo(a.x+h*.09f,a.y);lineTo(a.x+w*.7f,a.y);lineTo(a.x+w,a.y+w*.3f);lineTo(a.x+w,a.y+h*.92f);lineTo(a.x+w-h*.08f,a.y+h)
            lineTo(a.x+h*.08f,a.y+h);lineTo(a.x,a.y+h*.92f);lineTo(a.x,a.y+h*.09f);close()
        }
        lamp(o,h*.95f,tone,.4f)
        drawPath(body,Brush.linearGradient(listOf(lerp(tone,Color.White,.35f),lerp(tone,Deep,.45f)),a,a+Offset(w,h)))
        drawPath(body,lerp(tone,Color.White,.5f).copy(.8f),style=Stroke(h*.022f))
        for(i in 0..4)drawRoundRect(Color(0xffffe2a0),a+Offset(w*(.12f+.11f*i),h*.07f),Size(w*.065f,h*.15f),CornerRadius(h*.01f))
        drawRoundRect(Deep.copy(.72f),a+Offset(w*.13f,h*.34f),Size(w*.74f,h*.54f),CornerRadius(h*.06f))
        val e=h*.42f
        inset(o.x-e/2,o.y+h*.11f-e/2,size.width-o.x-e/2,size.height-o.y-h*.11f-e/2) { emblem(family,lerp(tone,Color.White,.4f)) }
    }
}

/** Dust so close that it drifts past in front of everything, far faster than the page itself. */
private fun DrawScope.motes(seed:Int,s:Shot,u:Float) {
    for(i in 0..8) {
        val z=.9f+1.1f*hash(i,seed+140)
        val push=depth(z,s)
        val wide=size.width*1.2f
        val x=(hash(i,seed+141)*wide+push.x+s.t*u*(.5f+hash(i,seed+142))).mod(wide)-size.width*.1f
        val y=size.height*hash(i,seed+143)+push.y+2f*u*sin(s.t*.5f+i*1.3f)
        val r=(.35f+.75f*hash(i,seed+144))*u*z*.7f
        val glow=.10f+.10f*sin(s.t*.8f+i*2f)
        drawCircle(hue(seed).copy(glow*.5f),r*2f,Offset(x,y))
        drawCircle(Color.White.copy(glow+.10f),r*.8f,Offset(x,y))
    }
}
private fun hue(i:Int)=when(Topic.entries[i]) {
    Topic.GOAL->Subject.PROJEKTE.color;Topic.POINTS->Blue;Topic.SERIES->Right;Topic.SUBJECTS->Wrong;Topic.REMATCH->Color(0xffff8a9a)
    Topic.MOONS->Subject.DATENANALYSE.color;Topic.MODULES->Subject.SOFTWARE.color;Topic.FUNDS->Gold;Topic.SUN->Color(0xffffa552);Topic.PRACTICE->Color(0xffb9a6ff);Topic.GLOSSARY->Subject.WISO.color
}
/** The light in the sky behind a topic. Two of the three clouds change from page to page, one stays. */
internal fun skyOf(topic:Topic):Skylight {
    val tone=hue(topic.ordinal)
    val other=when(topic) {
        Topic.GOAL->Color(0xff2f6f9a);Topic.POINTS->Color(0xff8f3550);Topic.SERIES->Color(0xff2f7f9a);Topic.SUBJECTS->Color(0xffc0703a);Topic.REMATCH->Color(0xff34548f)
        Topic.MOONS->Color(0xffc0703a);Topic.MODULES->Color(0xff2f7f9a);Topic.FUNDS->Color(0xffb0552f);Topic.SUN->Color(0xffb04a55);Topic.PRACTICE->Color(0xff2f8f86);Topic.GLOSSARY->Color(0xff34548f)
    }
    return Skylight(listOf(lerp(tone,Color(0xff16203a),.42f),other,Skylight.Calm.clouds[2]),1f)
}

private fun farTone(seed:Int,i:Int)=Subject.entries[(seed*5+i*4)%Subject.entries.size].color
/** Has the far worlds of all pages ready, so that none of them starts as a bare disc. */
internal fun warmDistance() { for(seed in Topic.entries.indices)for(i in 0..1) { val tone=farTone(seed,i);Globes.of(groundOf(Stop.SMALL,tone,seed+i),tone,seed+i,false) } }
/** Small worlds and dust far behind the action, different on every page. */
private fun DrawScope.distance(seed:Int,s:Shot,props:Props) {
    val far=depth(-.75f,s)
    val u=min(size.width,size.height)/100f
    // Some shows need a corner of the sky for themselves.
    val taken=when(Topic.entries[seed]) { Topic.GOAL,Topic.GLOSSARY->3;Topic.MOONS,Topic.MODULES,Topic.FUNDS,Topic.SUN->2;else->0 }
    for(i in 0..1) {
        if(taken shr i and 1==1)continue
        val o=Offset(size.width*((if(i==0).06f else .80f)+.14f*hash(seed,30+i)),size.height*((if(i==0).08f else .12f)+.16f*hash(seed,32+i)))+far*(1f+.3f*i)
        world(o,u*(3.2f+2.4f*hash(seed,34+i)),Stop.SMALL,farTone(seed,i),Daylight,i==1 && seed%2==0,s.t*.02f,seed+i,1f,s.t,props.vessels[4],alpha=.8f)
    }
}

/** Draws the show of [topic]. On its last way out it fades, so that no light reaches over into the page beside it. */
internal fun DrawScope.show(topic:Topic,s:Shot,props:Props) {
    val seen=(1f-kotlin.math.abs(s.slide))/.35f
    if(seen<=0f)return
    if(seen>=1f) { play(topic,s,props);return }
    drawContext.canvas.saveLayer(Rect(-size.width,-size.height*.5f,size.width*2f,size.height*1.5f),Paint().apply { alpha=seen })
    play(topic,s,props)
    drawContext.canvas.restore()
}
private fun DrawScope.play(topic:Topic,s:Shot,props:Props) {
    val u=min(size.width,size.height)/100f
    lamp(Offset(size.width*.5f,size.height*.56f)+depth(-.4f,s),size.minDimension*.78f,hue(topic.ordinal),.17f+.02f*sin(s.t*.7f))
    distance(topic.ordinal,s,props)
    when(topic) {
        Topic.GOAL->goal(s,props,u)
        Topic.POINTS->points(s,props,u)
        Topic.SERIES->series(s,props,u)
        Topic.SUBJECTS->subjects(s,props,u)
        Topic.REMATCH->rematch(s,props,u)
        Topic.MOONS->moons(s,props,u)
        Topic.MODULES->parcel(s,props,u)
        Topic.FUNDS->funds(s,props,u)
        Topic.SUN->sunrise(s,props,u)
        Topic.PRACTICE->practice(s,props,u)
        Topic.GLOSSARY->glossary(s,props,u)
    }
    motes(topic.ordinal,s,u)
}

// ---- Ziel ------------------------------------------------------------------------------------

/** How full the world is after each step: three hits win the first one, the second one runs out of attempts. */
private val levels=floatArrayOf(0f,.36f,.70f,1f,1f,.36f,.36f)
private val spent=intArrayOf(0,1,2,3,3,3,4)
private fun DrawScope.goal(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val r=(27.5f+.16f*more)*u
    val mid=Offset(size.width*.5f,size.height-r-(3f+.16f*more)*u)+depth(0f,s)
    val lost=s.step>=5
    val tone=if(lost)Subject.MARKETING.color else Subject.PROJEKTE.color
    val colors=paints(Stop.SMALL,tone)
    val hit=s.step in 1..3
    val party=s.step==4
    // The next world rolls in from the right while the old one leaves.
    val travels=s.step==0 || s.step==5
    val move=if(travels && !s.fresh)soft(s.p,0f,.66f) else 1f
    val o=mid+Offset(size.width*1.2f*(1f-move),0f)
    val was=if(s.step==0)0f else levels[s.step-1]
    val now=levels[s.step]
    val level=if(hit)was+(now-was)*pop(part(s.p,.42f,1f)) else now
    val flash=if(hit && s.p>.42f)1f-part(s.p,.42f,.9f) else 0f
    fun banner(at:Offset,k:Float) {
        if(k<=0f)return
        val foot=at+Offset(r*.34f,-r*.90f)
        withTransform({ scale(3.1f*k,3.1f*k,foot) }) { pennant(at,r,s.t) }
    }
    if(move<1f) {
        val gone=mid-Offset(size.width*1.2f*move,0f)
        if(lost) { banner(gone,1f);world(gone,r,Stop.SMALL,Subject.PROJEKTE.color,Daylight,false,s.t*.03f,3,1f,s.t,props.vessels[1]) }
        else world(gone,r,Stop.SMALL,Subject.MARKETING.color,Daylight,false,s.t*.03f,6,levels[6],s.t,props.vessels[1])
    }
    if(party)fading(u) { triumph(o,r,colors,soft(s.p,0f,.25f)*(1f-soft(s.p,.82f,1f)),s.p*2.7f,s.t,5,false) }
    if(level>.02f)radiance(o,r,colors,s.t,flash,if(party)s.p else 0f,level.coerceIn(0f,1f))
    // A small moon keeps the first world company.
    val turn=s.t*.5f
    val round=o+Offset(cos(turn)*r*1.42f,sin(turn)*r*.34f)+depth(.35f*sin(turn),s)
    fun companion(front:Boolean) { if(!lost && sin(turn)>0f==front)moon(round,(2.7f+.6f*sin(turn))*u,lerp(Color(0xffb9bfcf),Subject.BESCHAFFUNG.color,level.coerceIn(0f,1f)),Daylight) }
    companion(false)
    if(party)banner(o,pop(part(s.p,.12f,.6f)))
    world(o,r,Stop.SMALL,tone,Daylight,false,s.t*.03f,if(lost)6 else 3,level.coerceIn(0f,1f),s.t,props.vessels[0],flash=flash)
    companion(true)

    // The attempts: every answer takes one card from the fan. The last one of the second world goes wrong.
    val row=size.height*(.09f+.0016f*more)
    val near=depth(.55f,s)
    for(i in 0..3) {
        val fails=s.step==6 && i==3
        val leaving=(hit && i==spent[s.step]-1)
        val born=if(s.step==0 && !s.fresh)pop(part(s.p,.40f+.09f*i,.72f+.09f*i)) else 1f
        val k=if(leaving)soft(s.p,.16f,.46f) else if(i<spent[s.step] && !fails)1f else 0f
        if(k>=1f || born<=0f)continue
        var at=Offset(size.width*.5f+(5f+11.5f*i)*u,row+2f*u*(i-1.5f)*(i-1.5f)+.7f*u*sin(s.t*1.2f+i))+near
        var tilt=(i-1.5f)*7f
        var paint=Subject.entries[(i*3+2)%13].color
        var sign=22
        if(leaving && s.p>.07f) { paint=Right;sign=5 }
        if(fails) {
            if(s.p>.16f) { paint=Wrong;sign=6 }
            val drop=part(s.p,.34f,.8f)
            at+=Offset(1.6f*u*sin(s.p*90f)*(1f-part(s.p,.12f,.32f))*part(s.p,.1f,.14f),size.height*.55f*drop*drop)
            tilt+=70f*drop
        }
        quizCard(at-Offset(0f,10f*u*k),15f*u*born,paint,sign,1f-k,tilt,if(fails)TAU*soft(s.p,.05f,.25f) else if(leaving)TAU*soft(s.p,0f,.16f) else 0f)
    }
    // Three lives beside them. The third one breaks when the attempts are used up.
    for(i in 0..2) {
        val broken=if(i==2)when(s.step) { 6->part(s.p,.56f,.98f);0->if(s.fresh)0f else 1f;else->0f } else 0f
        val back=if(i==2 && s.step==0 && !s.fresh)pop(part(s.p,.62f,.95f)) else 0f
        val beat=1f+.05f*sin(s.t*3.1f-i*.5f)
        val shiver=if(i==2 && s.step==6)1.1f*u*sin(s.t*47f)*part(s.p,.4f,.5f)*(1f-part(s.p,.56f,.6f)) else 0f
        val at=Offset(size.width*.5f+(-39f+10.5f*i)*u+shiver,row+.7f*u*sin(s.t*1.3f+i*1.4f))+near
        if(back>0f)life(at,9.5f*u*back) else life(at,9.5f*u*beat,broken)
    }

    // Luna on her world: hands up while the drop leaves, a leap when nothing grey is left, a hop from world to world.
    val a=-.62f
    val n=Offset(sin(a),-cos(a))
    val pose=props.poses[0].also { it.rest(s.t);it.lookX=.6f }
    val send=if(hit)soft(s.p,0f,.12f)*(1f-soft(s.p,.3f,.5f)) else 0f
    if(send>0f)pose.cheer(0f,send)
    if(party)pose.cheer(s.t)
    val sorry=s.step==6 && s.p>.18f
    if(sorry) { pose.armL=174f;pose.armR=174f;pose.lookX=0f;pose.lookY=.5f }
    val air=if(travels && !s.fresh)sin(PI.toFloat()*part(s.p,.04f,.70f)) else 0f
    if(air>0f) { pose.legL=-20f*air;pose.legR=20f*air;pose.armL=60f;pose.armR=60f }
    val leap=if(party)kotlin.math.abs(sin(part(s.p,0f,.8f)*TAU))*9f*u else 15f*u*air
    val feet=mid+n*(r+leap)
    val h=(29f+.02f*more)*u
    withTransform({ rotate(a*180f/PI.toFloat()*(1f-air),feet) }) {
        crew(Pilot.LUNA,feet,h,s,if(party)Mood.DELIGHT else if(sorry)Mood.SAD else if(hit && s.p>.4f || air>0f)Mood.HAPPY else Mood.CALM,pose,ground=leap<=0f)
    }
    if(hit) {
        drop(feet+n*(h*1.06f),o-Offset(0f,r),o+Offset(0f,r*(1f-2f*now)),if(s.p<.42f)s.p/.42f else 1f+part(s.p,.42f,.62f),3.1f*u,colors,s.t)
    }
}

// ---- Punkte ----------------------------------------------------------------------------------

private val easy=Color(0xff5aa8ff)
private val tough=Color(0xffff9f4a)
private fun DrawScope.points(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val pose=props.poses[0].also { it.float(s.t);it.lookX=.6f;it.lookY=-.2f }
    fun bit(glad:Boolean) {
        if(glad)pose.cheer(s.t)
        val at=Offset(15f*u+(size.width-100f*u)*.18f,size.height-3f*u+2f*u*sin(s.t*.9f))+depth(.6f,s)
        lamp(at+Offset(0f,1f*u),9f*u,Blue,.30f+.08f*sin(s.t*17f))
        crew(Pilot.BIT,at,26f*u,s,if(glad)Mood.HAPPY else Mood.FOCUS,pose,turn=5f*sin(s.t*.6f))
    }
    if(s.step==4) {
        // Both results next to each other: what a hard question is worth can be seen from afar.
        val floor=maxOf(size.height*.5f+(10f+.1f*more)*u,min(72f*u,size.height-3f*u))
        for(side in 0..1) {
            val k=pop(part(s.p,.03f+.22f*side,.42f+.22f*side))
            if(k<=0f)continue
            val r=(if(side==0)10.5f else 23.5f)*u
            val x=size.width*.5f+(if(side==0)-28f else 17f)*u
            val o=Offset(x,floor-r+1.2f*u*sin(s.t*1.4f+side*2f))+depth(.1f+.3f*side,s)
            lamp(o,r*2f,Gold,.22f*k)
            quizCard(o-Offset(0f,r+13f*u),17f*u*k,if(side==0)easy else tough,if(side==0)1 else 26,1f,(side*2-1)*4f)
            burst(o,r,part(s.p,.10f+.22f*side,.7f+.22f*side),props.gold,10+6*side)
            props.blob(this,2+side,o,r*k,props.gold,s.t)
            figures(props.measurer,if(side==0)"30" else "150",o,(if(side==0)8f else 15f)*u,Color.White,k)
        }
        bit(s.p>.3f)
        return
    }
    val hard=s.step>=2
    val colour=if(hard)50 else 30
    val times=if(hard)3 else 1
    val merge=s.step%2==1
    val tone=if(hard)tough else easy
    val mid=Offset(size.width*.5f,size.height*.5f-3f*u)+depth(.15f,s)
    val card=Offset(size.width*.5f,size.height*.5f-(32f+.12f*more)*u)+depth(-.25f,s)
    val shown=if(merge || s.fresh)1f else pop(part(s.p,0f,.5f))
    val turn=if(merge || s.fresh)0f else PI.toFloat()*(1f-soft(s.p,0f,.36f))
    lamp(card,24f*u,tone,.30f*shown.coerceIn(0f,1f))
    // The card before this one makes room.
    if(!merge && !s.fresh && s.p<.3f) { val k=soft(s.p,0f,.3f);quizCard(card+Offset(-34f*u*k,3f*u*k),(26f-8f*k)*u,if(hard)easy else tough,if(hard)1 else 26,1f-k,-16f*k) }
    quizCard(card,26f*u*shown.coerceAtLeast(.01f),tone,if(hard)26 else 1,1f,3f*sin(s.t*.8f),turn)
    // Colour and multiplier fall out of the card, then run into each other.
    val out=if(merge)1f else pop(part(s.p,.30f,1f))
    val near=if(merge)soft(s.p,0f,.34f) else 0f
    val gap=26f*u*out*(1f-near)
    val y=mid.y+mixed(card.y-mid.y,8f*u,out.coerceIn(0f,1.1f))
    val bob=2f*u
    val left=Offset(mid.x-gap,y+bob*sin(s.t*1.3f))
    val right=Offset(mid.x+gap,y+bob*sin(s.t*1.3f+2f))
    val size1=(if(hard)16.5f else 14f)*u
    if(near<1f) {
        if(!merge && out>0f)for((side,at) in listOf(left,right).withIndex())for(i in 1..5) {
            // Beads still hang between the card and what has just left it.
            val q=i/6f
            drawCircle((if(side==0)Blue else Wrong).copy(.75f*(1f-part(s.p,.45f,.8f))),(1.9f-.22f*i)*u,mix(at,card,q)+Offset((side*2-1)*5f*u*sin(q*PI.toFloat()),0f))
        }
        props.blob(this,0,left,size1*out.coerceIn(0f,1.15f),props.blue,s.t)
        props.blob(this,1,right,size1*.92f*out.coerceIn(0f,1.15f),props.red,s.t)
        figures(props.measurer,"$colour",left,11f*u,Color.White,out*(1f-soft(near,.1f,.75f)))
        figures(props.measurer,"×$times",right,11f*u,Color.White,out*(1f-soft(near,.1f,.75f)))
        mark(G.DROP,left+Offset(0f,size1*.60f),5f*u*out*(1f-near),Color.White.copy(.8f))
        if(near<=0f && out>.8f)drawCircle(Color.White.copy(.3f*(out-.8f)*5f),.9f*u,mix(left,right,.5f))
    } else {
        val k=part(s.p,.34f,1f)
        val o=Offset(mid.x,y)
        val r=(if(hard)25f else 17.5f)*u*(.55f+.45f*pop(k))
        lamp(o,r*2.1f,Gold,.30f)
        for(i in 0..1)drawCircle((if(i==0)Blue else Wrong).copy(.5f*(1f-k)),r*(1f+(.6f+.5f*i)*k),o,style=Stroke(1.4f*u*(1f-k)+.5f))
        burst(o,r,k,props.gold,if(hard)20 else 12)
        props.blob(this,2,o,r,props.gold,s.t)
        figures(props.measurer,"${colour*times}",o,(if(hard)16f else 12f)*u,Color.White,pop(k))
    }
    bit(merge && s.p>.34f)
}
private fun mixed(a:Float,b:Float,k:Float)=a+(b-a)*k

// ---- Serie -----------------------------------------------------------------------------------

private val factors=listOf("×1","×1,5","×2")
private fun DrawScope.series(s:Shot,props:Props,u:Float) {
    val w=size.width
    val more=spare(u)
    val climb=15f+.26f*more
    val spots=List(3) { Offset(w*(.2f+.3f*it),size.height-(17f+.06f*more+climb*it)*u) }
    val r=13f*u
    val kept=s.step==4
    val fall=s.step==5
    val on=if(s.step<3)s.step else 2
    // The stones rise and sink by themselves, each in its own time.
    fun stone(i:Int)=spots[i]+depth(.1f+.2f*i,s)+Offset(0f,1.3f*u*sin(s.t*1.1f+i*1.9f))
    val land=.46f
    fun lit(i:Int)=when { fall->1f-soft(s.p,.1f+.12f*(2-i),.5f+.12f*(2-i));i<on->1f;i==on->if(s.step>=3)1f else pop(part(s.p,land,.95f)).coerceIn(0f,1f);else->0f }
    // Light runs up from stone to stone.
    for(i in 0..1) {
        val k=min(lit(i),if(fall || s.step>i+1)1f else if(s.step==i+1)part(s.p,.1f,land) else 0f)
        val a=stone(i);val b=stone(i+1)
        for(j in 1..9) {
            val q=j/10f
            val at=arc(a,b,q,7f*u)
            val done=k>=q || fall && k>.5f
            drawCircle(if(done)Right.copy(.5f+.4f*sin(s.t*5f-j*.8f-i*4f)) else props.ink.copy(.22f),(if(done)1f else .6f)*u,at)
        }
    }
    for(i in 0..2) {
        val k=lit(i)
        val dip=if(i==on && !fall && s.step<3)4f*u*sin(part(s.p,land,.85f)*PI.toFloat()) else 0f
        val o=stone(i)+Offset(0f,dip)
        lamp(o,r*2f,Right,.42f*k)
        if(i==on && s.step<3 && s.p>land) {
            val q=part(s.p,land,1f)
            drawOval(Right.copy(.8f*(1f-q)),o-Offset(r*(1f+q),r*(.30f+.3f*q)+r*.55f),Size(2*r*(1f+q),r*(.6f+.6f*q)),style=Stroke(1.1f*u*(1f-q)+.5f))
            burst(o-Offset(0f,r*.7f),r*.9f,q,props.green,10)
        }
        world(o,r,Stop.SMALL,Right,Daylight,false,s.t*.02f+i,i+4,k,s.t,props.vessels[i])
        val beat=if(s.step==3 && i==2)1f+.18f*sin(part(s.p,0f,.6f)*PI.toFloat()*3f) else 1f
        figures(props.measurer,factors[i],o+Offset(0f,r*.1f),(if(i==1)7.4f else 9f)*u,lerp(Color(0xffc4c8d2),Color.White,k),beat)
    }
    val h=27f*u
    val pose=props.poses[0].also { it.rest(s.t) }
    val top=Offset(0f,-r*.97f)
    if(kept || fall) {
        // The question that goes wrong: a new one bounces off, one that is known already does not.
        val come=pop(part(s.p,0f,.24f))
        val go=soft(s.p,if(kept).74f else .42f,if(kept).96f else .7f)
        val wrong=s.p>(if(kept).30f else .12f)
        val at=stone(2)+top+Offset(-27f*u,-h*.9f)+depth(.3f,s)
        val size=19f*u*come*(1f-go)
        quizCard(at,size,if(wrong)Wrong else if(kept)Blue else easy,if(wrong)6 else 22,1f,-8f+3f*sin(s.t*2f))
        if(kept && size>2f) {
            val tag=at+Offset(0f,-size*.62f)
            drawRoundRect(Blue,tag-Offset(size*.36f,size*.16f),Size(size*.72f,size*.32f),CornerRadius(size*.16f))
            figures(props.measurer,"Neu",tag,size*.23f,Deep,face=Prose)
        }
    }
    if(fall) {
        // A wrong answer: over the edge it goes, rolled up like every sensible tardigrade.
        val k=part(s.p,.16f,.94f)
        val from=stone(2)+top
        val at=from+Offset(20f*u*k,-60f*u*k*(1f-k)*1.5f+(size.height-from.y+h*1.2f)*k*k)
        pose.armL=172f;pose.armR=172f;pose.gasp=true
        crew(Pilot.KERNEL,at,h,s,Mood.WORRY,pose,turn=-560f*k)
        return
    }
    val hop=if(s.step<3)part(s.p,0f,land) else 0f
    val to=stone(on)+top
    val from=if(s.step==0)Offset(-h*.7f,to.y+12f*u) else if(s.step<3)stone(on-1)+top else to
    val flying=hop>0f && hop<1f
    // Until the show begins Kernel waits outside the picture.
    if(s.step==0 && hop<=0f)return
    val at=if(s.step<3)arc(from,to,soft(hop)*.4f+hop*.6f,17f*u) else if(kept)to+Offset(1.3f*u*sin(s.p*80f)*part(s.p,.3f,.34f)*(1f-part(s.p,.34f,.6f)),0f)
        else to-Offset(0f,8f*u*kotlin.math.abs(sin(part(s.p,0f,.8f)*TAU)))
    val glad=!flying && s.p<.98f && s.p>land
    if(flying) { pose.legL=-18f;pose.legR=18f;pose.armL=55f;pose.armR=55f } else if(kept) { if(s.p in .28f.. .6f) { pose.armL=172f;pose.armR=172f } } else if(glad || s.step==3)pose.cheer(s.t)
    pose.lookX=if(kept)-.6f else .5f
    crew(Pilot.KERNEL,at,h,s,if(s.step==3)Mood.DELIGHT else if(kept && s.p in .28f.. .55f)Mood.WORRY else if(glad)Mood.HAPPY else Mood.CALM,pose,
        squash=if(s.step<3).7f*sin(part(s.p,land,.7f)*PI.toFloat()) else 0f,ground=!flying && s.step!=3)
    if(kept) {
        // The shield that a new question brings along.
        val k=pop(part(s.p,.18f,.42f))*(1f-soft(s.p,.86f,1f))
        val o=at-Offset(0f,h*.46f)
        val rr=h*.68f*k
        val blow=if(s.p>.32f)1f-part(s.p,.32f,.7f) else 0f
        if(rr>1f) {
            drawCircle(Brush.radialGradient(0f to Blue.copy(0f),.72f to Blue.copy(.08f+.2f*blow),1f to Blue.copy(.36f+.4f*blow),center=o,radius=rr),rr,o)
            drawCircle(lerp(Blue,Color.White,.4f+.5f*blow).copy(.9f),rr,o,style=Stroke(.8f*u))
            drawArc(Color.White.copy(.8f),195f,52f,false,o-Offset(rr*.82f,rr*.82f),Size(rr*1.64f,rr*1.64f),style=Stroke(1.3f*u,cap=StrokeCap.Round))
            if(blow>0f)for(i in 0..1)drawArc(Blue.copy(.8f*blow),170f,80f,false,o-Offset(rr,rr)*(1.1f+.5f*(1f-blow)+.16f*i),Size(2*rr,2*rr)*(1.1f+.5f*(1f-blow)+.16f*i),style=Stroke(1.2f*u*blow,cap=StrokeCap.Round))
        }
    }
    if(s.step<3 && s.p>land) {
        val k=part(s.p,land,1f)
        if(k<1f)mark(G.SERIES,at+Offset(13f*u,-h-6f*u*k),12f*u*pop(k*1.6f),Right.copy(1f-k*k*k))
    }
}

// ---- Drei Fächer -----------------------------------------------------------------------------

private val trio=listOf(Subject.BWL,Subject.NETZWERKE,Subject.PROJEKTE)
private fun DrawScope.subjects(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val c=Offset(size.width*.5f,size.height*.57f)+depth(0f,s)
    val rx=min(33f*u,size.width*.38f)
    val ry=(18f+.14f*more)*u
    fun lit(i:Int)=when { s.step==0->if(s.fresh)0f else 1f-soft(s.p,0f,.5f);s.step==i+1->pop(part(s.p,0f,.7f)).coerceIn(0f,1f);s.step>i+1->1f;else->0f }
    val bond=when(s.step) { 3->soft(s.p,.45f,1f);4->1f;0->if(s.fresh)0f else 1f-soft(s.p,0f,.3f);else->0f }
    val angles=FloatArray(3) { s.t*.42f+it*TAU/3 }
    val spots=List(3) { c+Offset(cos(angles[it])*rx,sin(angles[it])*ry)+depth(.5f*sin(angles[it]),s) }
    withTransform({ rotate(-7f,c) }) { orbit(c,rx,ry,u,s.t,props.ink) }
    fun ball(i:Int) {
        val z=sin(angles[i])
        val r=(9.8f+.03f*more)*u*(1f+.26f*z)
        val k=lit(i)
        val hop=if(s.step==i+1)sin(part(s.p,0f,.5f)*PI.toFloat())*.18f else 0f
        lamp(spots[i],r*2.2f,trio[i].color,.46f*k)
        if(s.step==i+1) {
            val q=part(s.p,.12f,.95f)
            if(q<1f)drawCircle(trio[i].color.copy(.7f*(1f-q)),r*(1f+1.2f*q),spots[i],style=Stroke(1.1f*u*(1f-q)+.5f))
            burst(spots[i],r*1.1f,q,paints(Stop.SMALL,trio[i].color),12)
        }
        world(spots[i],r*(1f+hop),if(i==1)Stop.ICE else Stop.SMALL,trio[i].color,Daylight,i==1,s.t*.05f,i+2,k,s.t,props.vessels[i])
        if(s.step==i+1) { val q=part(s.p,.1f,.9f);if(q<1f)mark(5,spots[i]-Offset(0f,r*1.5f+5f*u*q),9f*u*pop(q*2f),Right.copy(1f-q*q)) }
        // The name stands on the outer side, away from the ray in the middle.
        val seen=k*(kotlin.math.abs(z)*4f).coerceAtMost(1f)*(if(s.step==i+1 && z<0f)part(s.p,.7f,1f) else 1f)*
            // Under the prize there is no room for a name.
            (if(s.step==4 && z<0f)smoothstep(15f*u,27f*u,kotlin.math.abs(spots[i].x-c.x)) else 1f)
        if(seen>.01f)label(props,trio[i].title,spots[i]+Offset(0f,if(z<0f)-r-(if(i==1)5.5f else 4f)*u else r+(if(i==1)6f else 4.6f)*u),4.5f*u,props.words(trio[i].color).copy(seen.coerceIn(0f,1f)))
    }
    if(bond>0f) {
        val field=Path().apply { moveTo(spots[0].x,spots[0].y);lineTo(spots[1].x,spots[1].y);lineTo(spots[2].x,spots[2].y);close() }
        drawPath(field,Brush.linearGradient(trio.map { it.color.copy(.20f*bond) },spots[0],mix(spots[1],spots[2],.5f)))
    }
    for(i in 0..2)if(bond>0f) {
        val a=spots[i];val b=spots[(i+1)%3]
        val end=mix(a,b,bond)
        val brush=Brush.linearGradient(listOf(trio[i].color,trio[(i+1)%3].color),a,b)
        for((w,f) in listOf(3.6f to .16f,1.1f to .95f))drawLine(brush,a,end,w*u,StrokeCap.Round,alpha=f)
        // A pulse runs around the whole triangle.
        if(s.step==4) { val q=(s.t*.55f+i/3f)%1f;lamp(mix(a,b,q),5f*u,Color.White,.9f) }
    }
    val back=(0..2).sortedBy { sin(angles[it]) }
    // Half of it all passes behind the ray, the other half in front of it.
    for(i in back)if(sin(angles[i])<0f)ball(i)
    val pose=props.poses[0].also { it.float(s.t);val b=sin(s.t*3.2f);it.armL=86f+26f*b;it.armR=86f+26f*b }
    if(s.step in 1..3) { pose.lookX=cos(angles[s.step-1]);pose.lookY=sin(angles[s.step-1])*.7f }
    crew(Pilot.VEGA,c+Offset(0f,9f*u+2.4f*u*sin(s.t*1.2f)),(32f+.1f*more)*u,s,if(s.step>=3 && (s.step==4 || s.p>.4f))Mood.HAPPY else Mood.CALM,pose,turn=5f*sin(s.t*.7f))
    for(i in back)if(sin(angles[i])>=0f)ball(i)
    val gain=when(s.step) { 4->pop(part(s.p,0f,.7f));0->if(s.fresh)0f else 1f-soft(s.p,0f,.25f);else->0f }
    if(gain>0f) {
        val o=Offset(c.x,size.height*.57f-ry-(23f+.03f*more)*u)+depth(.45f,s)
        lamp(o,24f*u*gain,Wrong,.34f)
        burst(o,13f*u,if(s.step==4)part(s.p,.05f,.9f) else 0f,trio.map { it.color },18)
        props.blob(this,0,o,12.5f*u*gain,props.red,s.t)
        figures(props.measurer,"+3",o,11f*u,Color.White,gain)
    }
}

// ---- Revanche --------------------------------------------------------------------------------

private fun DrawScope.rematch(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val c=Offset(size.width*.56f,size.height*.42f)
    val front=c+Offset(-2f*u,13f*u)+depth(.4f,s)
    val planet=c+Offset(8f*u,-6f*u)+depth(-.35f,s)
    val r=(15f+.08f*more)*u
    // Where the card is on its lap around the world: 0 in front, .5 far behind.
    val lap=when(s.step) { 0->0f;1->.5f*soft(s.p);2->.5f+.5f*soft(s.p);else->1f }
    val a=PI.toFloat()/2+TAU*lap
    val near=(sin(a)+1f)/2f
    val at=mix(planet+Offset(cos(a)*34f*u,sin(a)*7f*u),front,near*near)
    val h=(10f+(30f+.06f*more)*near)*u
    val shaken=if(s.step==0 && s.p in .3f.. .7f)2f*u*sin(s.p*70f)*(1f-part(s.p,.3f,.7f)) else 0f
    val back=lap>.12f && lap<.88f
    val card={
        val solved=s.step==3
        val flip=if(solved)TAU*soft(s.p,0f,.45f) else if(s.step==0)TAU*(1f-soft(s.p,0f,.24f)) else 0f
        val paint=when { solved && s.p>.22f->Right;s.step==2 || solved->Wrong;s.step==0 && s.p<.3f->easy;else->Dull }
        lamp(at,h*1.15f,paint,(if(s.step>=2).40f else .20f)*near)
        quizCard(at+Offset(shaken,0f),h*(if(s.step==0)pop(part(s.p,0f,.24f)).coerceAtLeast(.02f) else 1f),paint,when { solved && s.p>.22f->5;s.step>=2->20;s.step==0 && s.p<.3f->22;else->6 },1f,
            4f*sin(s.t*.9f)+(if(lap>0f && lap<1f)14f*cos(a) else 0f),flip)
    }
    fun way(b:Float):Offset { val q=(sin(b)+1f)/2f;return mix(planet+Offset(cos(b)*34f*u,sin(b)*7f*u),front,q*q) }
    fun lane(from:Float,to:Float) {
        // The lane around the world on which every mistake comes back.
        for(i in 0..11) {
            val b=from+(to-from)*(i+(s.t*.35f)%1f)/12f
            val q=(sin(b)+1f)/2f
            drawCircle(props.ink.copy(.12f+.18f*q),(.35f+.5f*q)*u,way(b))
        }
    }
    lane(PI.toFloat(),TAU)
    if(lap>0f && lap<1f)for(i in 1..16) {
        // A trail of dust along its way.
        val b=a-i*.075f
        val q=(sin(b)+1f)/2f
        drawCircle(lerp(if(s.step==2)Wrong else Color.White,Color.White,.4f).copy(.55f*(1f-i/17f)),(.6f+1.7f*q)*u*(1f-i/20f),way(b)+Offset(0f,.8f*u*sin(i*1.7f+s.t*4f)*q))
    }
    if(back)card()
    lamp(planet,r*2f,Subject.SOFTWARE.color,.26f)
    world(planet,r,Stop.ICE,Subject.SOFTWARE.color,Daylight,true,s.t*.04f,5,1f,s.t,props.vessels[0])
    lane(0f,PI.toFloat())
    if(s.step==3) { val q=part(s.p,.22f,.9f);if(q>0f && q<1f)for(i in 0..1)drawCircle(Right.copy(.55f*(1f-q)),h*(.6f+(.5f+.25f*i)*q),at,style=Stroke(1.3f*u*(1f-q)+.5f)) }
    if(!back)card()
    if(s.step==0 && s.p>.3f) { val k=part(s.p,.3f,1f);mark(6,at+Offset(16f*u,-18f*u),15f*u*pop(k),Wrong) }
    if(s.step==3) {
        val k=part(s.p,.4f,1f)
        val o=at+Offset(17f*u,-18f*u)
        burst(o,12f*u,k,props.green,18)
        props.blob(this,0,o,11.5f*u*pop(k),props.red,s.t)
        figures(props.measurer,"×3",o,10.5f*u,Color.White,pop(k))
    }
    val pose=props.poses[0].also { it.rest(s.t) }
    val glad=s.step==3 && s.p>.3f
    val sad=s.step==0 && s.p>.3f
    // Nova follows the card with her eyes.
    pose.lookX=((at.x-size.width*.2f)/(40f*u)).coerceIn(-1f,1f);pose.lookY=if(back)-.7f else 0f
    if(glad)pose.cheer(s.t) else if(sad) { pose.armL=174f;pose.armR=174f }
    // She waits on a small rock of her own.
    val rock=Offset(20f*u+(size.width-100f*u)*.2f,size.height-(18.5f+.05f*more)*u+1.2f*u*sin(s.t*.8f))+depth(.65f,s)
    world(rock+Offset(0f,8.6f*u),9f*u,Stop.DWARF,Color(0xff7fa6d8),Daylight,false,s.t*.015f,7,1f,s.t,props.vessels[1])
    crew(Pilot.NOVA,rock,(31f+.05f*more)*u,s,if(glad)Mood.CHEER else if(sad)Mood.SAD else Mood.FOCUS,pose,ground=true)
}

// ---- Monde -----------------------------------------------------------------------------------

private fun DrawScope.moons(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    // Who leaves the moon out flies straight on: the view travels along until the shop comes in.
    val pan=when(s.step) { 4->soft(s.p,.08f,.92f);5->1f;0->if(s.fresh)0f else 1f-soft(s.p,0f,.26f);else->0f }
    val away=Offset(-size.width*1.35f*pan,0f)
    val planet=Offset(size.width*.5f-22f*u,size.height-(26f+.05f*more)*u)+depth(-.2f,s)+away
    val r=(25f+.08f*more)*u
    val moon=Offset(size.width*.5f+27f*u,size.height*.44f+2f*u*sin(s.t*.7f))+depth(.35f,s)+away*1.12f
    val m=13f*u
    val pad=moon+Offset(0f,-m-7.2f*u)
    val scale=17f*u/20.dp.toPx()
    if(pan<1f) {
        orbit(planet,58f*u,30f*u,u,s.t,props.ink,.14f)
        lamp(planet,r*1.9f,Subject.BWL.color,.26f)
        world(planet,r,Stop.BIG,Subject.BWL.color,Daylight,true,s.t*.03f,2,1f,s.t,props.vessels[0])
        lamp(moon,m*2.2f,Subject.DATENANALYSE.color,.36f)
        world(moon,m,Stop.DWARF,Subject.DATENANALYSE.color,Daylight,false,s.t*.05f,6,1f,s.t,props.vessels[1])
        if(s.step==0 && s.p>.86f || s.step==3 && s.p<.3f) {
            // Dust flies up where the rocket stands on its jet.
            val k=if(s.step==0)part(s.p,.86f,1f)*.5f else .5f+.5f*part(s.p,0f,.3f)
            for(i in 0..9) { val side=if(i%2==0)-1f else 1f;drawCircle(Color.White.copy(.34f*(1f-k)),(1f+2.4f*k)*u*(.6f+.6f*hash(i,61)),moon+Offset(side*(2f+13f*k*hash(i,62))*u,-m-(.5f+4f*k*hash(i,63))*u)) }
        }
        // Beacons show where to land.
        for(i in intArrayOf(-1,1))lamp(moon+Offset(i*7f*u,-m*.86f),3f*u,Gold,.5f+.5f*sin(s.t*5f+i))
    }
    if(pan>0f) {
        val shop=Offset(size.width*.5f+5f*u+size.width*1.25f*(1f-pan),size.height*.56f+1.6f*u*sin(s.t*.9f))+depth(.25f,s)
        val glad=s.step==5 && s.p>.4f || s.step==0
        stand(shop,(56f+.16f*more)*u,s,if(glad)Mood.CHEER else Mood.HAPPY)
        val cut=if(s.step==5)part(s.p,.12f,.72f) else if(s.step==0)1f else 0f
        val tag=shop+Offset(8f*u,-(56f+.16f*more)*u*.5f-14f*u)+depth(.3f,s)
        burst(tag,13f*u,if(s.step==5)part(s.p,.42f,1f) else 0f,props.gold,16)
        price(tag,13f*u,"5","4",cut,s,props)
        val at=shop+Offset(-44f*u-26f*u*(1f-pan),(6f+2f*sin(s.t*1.1f))*u)
        // Streaks tell how fast it goes.
        val fast=if(s.step==4)sin(PI.toFloat()*s.p) else 0f
        if(fast>.02f)for(i in 0..12) {
            val y=size.height*(.08f+.86f*hash(i,71))
            val x=size.width*(1.3f-1.6f*((s.t*(1.1f+hash(i,72))+hash(i,73))%1f))
            drawLine(props.ink.copy(.34f*fast),Offset(x,y),Offset(x+(10f+26f*hash(i,74))*u*fast,y),.6f*u,StrokeCap.Round)
        }
        if(s.step!=0)rocket(if(s.step==4)mix(Offset(-14f*u,size.height*.62f),at,soft(s.p,0f,.8f)) else at,-.12f*(1f-pan),s.t,scale,if(s.step==4)1f-.7f*soft(s.p,.7f,1f) else .3f,Pilot.PIXEL)
    }
    val start=planet+Offset(-3f*u,-r-7f*u)
    if(s.step==0 || s.step==3) {
        val k=if(s.step==0)soft(s.p,.24f,.96f) else soft(s.p,.04f,.9f)
        val from=if(s.step==0)start else pad
        val to=if(s.step==0)pad else Offset(size.width+16f*u,-10f*u)
        val lift=if(s.step==0)13f*u else -6f*u
        val at=arc(from,to,k,lift)
        val dir=arc(from,to,min(1f,k+.03f),lift)-at
        val way=if(dir.getDistance()<.01f)UP else atan2(dir.y,dir.x)
        // It turns upright before it touches down and only leans into its course after the start.
        val upright=if(s.step==0)soft(s.p,.68f,.93f)+(1f-soft(s.p,.24f,.4f)) else 1f-soft(s.p,0f,.4f)
        val heading=way+(UP-way)*upright.coerceIn(0f,1f)
        for(i in 1..14) {
            val q=k-i*.018f
            if(q<=0f)break
            drawCircle(lerp(Color(0xffffd27a),Wrong,i/14f).copy(.6f*(1f-i/14f)),(1.9f-.11f*i)*u,arc(from,to,q,lift))
        }
        rocket(at,heading,s.t,scale,if(s.step==0)part(s.p,.2f,.3f)*(1f-soft(s.p,.9f,.98f)) else 1f,Pilot.PIXEL)
    } else if(s.step<3) {
        rocket(pad,UP,s.t,scale,0f,Pilot.PIXEL)
        // Four tiles of a little puzzle: they turn over in pairs until all of them match.
        val game=if(s.step==1)1f else 1f-soft(s.p,0f,.25f)
        for(i in 0..3) {
            val o=Offset(size.width*.5f+(-31f+15f*i)*u,size.height*.17f+1.4f*u*sin(s.t*1.6f+i))+depth(.6f,s)
            val open=part(s.p,if(i%2==0).15f else .5f,if(i%2==0).45f else .8f)
            val up=if(s.step==1)open else 1f
            val tone=if(i%2==0)Blue else Gold
            val size=17f*u*game*(if(s.step==1)pop(part(s.p,.05f*i,.3f+.05f*i)) else 1f)
            val match=if(s.step==1)part(s.p,if(i%2==0).46f else .81f,1f) else 1f
            if(size>1f) {
                lamp(o,size*.95f,tone,.34f*match)
                quizCard(o-Offset(0f,3f*u*sin(PI.toFloat()*soft(up))),size,if(up>.5f)tone else Dull,if(i%2==0)15 else 7,1f,0f,PI.toFloat()*(1f-soft(up)))
            }
        }
        val won=if(s.step==2)pop(part(s.p,.2f,.9f)) else 0f
        if(won>0f) {
            val o=Offset(size.width*.5f-10f*u,size.height*.22f)+depth(.6f,s)
            lamp(o,30f*u*won,Gold,.34f)
            burst(o,15f*u,part(s.p,.2f,1f),props.gold,20)
            gleam(o,25f*u*won,s.t,3)
            for(i in 0..1)gleam(o+Offset((if(i==0)-17f else 17f)*u,(6f+2f*sin(s.t*1.7f+i))*u),13f*u*won,s.t,5+i)
        }
    }
}

// ---- Module ----------------------------------------------------------------------------------

/** What an answer is worth before the first module and after each of the three. */
private val worth=listOf(20 to 2,55 to 2,55 to 6,55 to 18)
private val grades=listOf(Color(0xffc3cbdc),Blue,Gold)
/** The points on their way across the modules, which stand below as real tiles ([Topic.MODULES]). */
private fun DrawScope.parcel(s:Shot,props:Props,u:Float) {
    val at={ i:Int-> Offset(size.width*.5f+(i-2)*moduleStep(size.width),size.height*.40f)+depth(.35f,s) }
    // The rail below the modules: its lights run the way the points go.
    val y=size.height*.72f+min(moduleStep(size.width)*.70f,size.height*.25f)
    val rail=Offset(size.width*.5f,y)+depth(.2f,s)
    val half=moduleStep(size.width)*1.55f
    drawLine(Brush.horizontalGradient(listOf(props.ink.copy(0f),props.ink.copy(.26f),props.ink.copy(.26f),props.ink.copy(0f)),rail.x-half,rail.x+half),rail-Offset(half,0f),rail+Offset(half,0f),.6f*u,StrokeCap.Round)
    for(i in 0..11) {
        val k=(i/12f+s.t*.09f)%1f
        val edge=smoothstep(0f,.15f,min(k,1f-k))
        val o=rail+Offset((2f*k-1f)*half,0f)
        val c=Path().apply { moveTo(o.x-1.1f*u,o.y-1.5f*u);lineTo(o.x+.5f*u,o.y);lineTo(o.x-1.1f*u,o.y+1.5f*u) }
        drawPath(c,props.ink.copy(.65f*edge),style=Stroke(.7f*u,cap=StrokeCap.Round))
    }
    // A cone of light in the colour of the module that works right now.
    for(i in 1..3) {
        val on=if(s.step==i)soft(s.p,.1f,.4f)*(1f-soft(s.p,.8f,1f)) else 0f
        val under=Offset(at(i).x,size.height*.72f)
        lamp(under,moduleStep(size.width)*1.05f,grades[i-1],.16f+.5f*on)
        if(on>0f) {
            val beam=Path().apply { moveTo(at(i).x-6f*u,at(i).y);lineTo(at(i).x+6f*u,at(i).y);lineTo(under.x+15f*u,under.y);lineTo(under.x-15f*u,under.y);close() }
            drawPath(beam,Brush.verticalGradient(listOf(grades[i-1].copy(.5f*on),grades[i-1].copy(0f)),at(i).y,under.y))
        }
    }
    // Pixel hangs upside down in the corner and watches.
    val pose=props.poses[0].also { it.float(s.t);it.lookX=if(s.step in 1..3)(s.step-3)*.45f else -.4f;it.lookY=.5f }
    val glad=s.step==4 && s.p>.3f
    if(glad)pose.cheer(s.t)
    crew(Pilot.PIXEL,Offset(size.width*.5f+35f*u,size.height*.10f+(16f+1.8f*sin(s.t*.8f))*u)+depth(-.3f,s),23f*u,s,if(glad)Mood.DELIGHT else Mood.FOCUS,pose,turn=14f+7f*sin(s.t*.5f))
    if(s.step==4) {
        val k=part(s.p,0f,1f)
        val o=mix(at(3),Offset(size.width*.5f-4f*u,size.height*.31f)+depth(.35f,s),soft(s.p,0f,.4f))
        val r=(12f+10f*pop(k))*u
        lamp(o,r*2.2f,Gold,.40f)
        burst(o,r,part(s.p,.3f,1f),spectrum,24)
        props.blob(this,2,o,r,props.gold,s.t)
        // The sum counts up while it grows.
        figures(props.measurer,number((55+(990-55)*soft(s.p,.1f,.6f)).toInt().toDouble()),o,14f*u,Color.White,.7f+.3f*pop(k))
        return
    }
    val hop=soft(s.p,.05f,.45f)
    // It waits above the first module and then drops onto one after the other.
    val wait=at(1)-Offset(0f,12f*u)
    val from=if(s.step==0)wait-Offset(0f,60f*u) else if(s.step==1)wait else at(s.step-1)
    val to=if(s.step==0)wait else at(s.step)
    val lift=if(s.step<=1)0f else 14f*u
    val x=arc(from,to,hop,lift)+Offset(0f,1.2f*u*sin(s.t*1.8f))
    val done=s.p>.45f
    val (colour,times)=worth[if(done)s.step else (s.step-1).coerceAtLeast(0)]
    val bump=if(s.step>0)sin(part(s.p,.45f,.8f)*PI.toFloat()) else 0f
    if(hop>0f && hop<1f)for(i in 1..8) { val q=hop-i*.05f;if(q>0f)drawCircle((if(i%2==0)Blue else Wrong).copy(.45f*(1f-i/9f)),(2.2f-.2f*i)*u,arc(from,to,q,lift)) }
    if(s.step>0)burst(x,15f*u,part(s.p,.45f,1f),if(s.step==1)props.blue else props.red,16)
    val hitColour=if(s.step==1)bump else 0f
    val hitTimes=if(s.step>1)bump else 0f
    val a=x-Offset(8.6f*u,3f*u)
    val b=x+Offset(8.6f*u,-3f*u+1.4f*u*sin(s.t*2.1f))
    props.blob(this,0,a,9.6f*u*(1f+.3f*hitColour),props.blue,s.t)
    props.blob(this,1,b,9.6f*u*(1f+.3f*hitTimes),props.red,s.t)
    figures(props.measurer,"$colour",a,7f*u,Color.White,1f+.3f*hitColour)
    figures(props.measurer,"×$times",b,6.4f*u,Color.White,1f+.3f*hitTimes)
}
/** From the middle of one module to the next. */
internal fun moduleStep(width:Float)=width*.27f

// ---- Funken ----------------------------------------------------------------------------------

private fun DrawScope.funds(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val h=(36f+.06f*more)*u
    val r=16f*u
    val many=s.step>=2
    val pays=s.step==1 || s.step==3
    val buys=s.step==4
    // For the purchase the shop flies in and Otta makes a little room.
    val visit=when(s.step) { 4->soft(s.p,0f,.24f);0->if(s.fresh)0f else 1f-soft(s.p,0f,.3f);else->0f }
    val feet=Offset(size.width*.5f-14f*u*visit,size.height-(31f+.08f*more)*u)+depth(0f,s)
    val shop=Offset(size.width*.5f+28f*u+size.width*.8f*(1f-visit),size.height*.5f-(30f+.18f*more)*u+1.5f*u*sin(s.t*.9f))+depth(.2f,s)
    val got=if(buys)pop(part(s.p,.58f,.8f)) else if(s.step==0 && !s.fresh)1f-soft(s.p,0f,.25f) else 0f
    if(visit>0f)stand(shop,35f*u,s,if(got>.3f)Mood.CHEER else Mood.HAPPY)
    lamp(feet+Offset(0f,r*.95f),r*2.3f,Gold,.24f)
    world(feet+Offset(0f,r*.95f),r,Stop.SMALL,Subject.BESCHAFFUNG.color,Daylight,false,s.t*.02f,4,1f,s.t,props.vessels[0])
    // Otta juggles: the sparks run in a high arc from hand to hand and low back again.
    val pose=props.poses[0].also { it.rest(s.t);it.armL=100f+24f*sin(s.t*6f);it.armR=100f-24f*sin(s.t*6f);it.lookY=-.8f }
    if(buys && s.p>.16f) { pose.lookX=.8f;pose.lookY=-.5f;pose.armR=60f+10f*sin(s.t*5f);pose.armL=120f }
    if(got>.3f && buys)pose.cheer(s.t)
    crew(Pilot.OTTA,feet+Offset(0f,-.4f*u),h,s,if(pays || got>.3f)Mood.CHEER else Mood.HAPPY,pose,ground=true)
    val joined=if(!pays && !buys && !s.fresh)pop(part(s.p,if(s.step==0).2f else 0f,.8f)) else 1f
    val n=if(many)10 else 5
    for(i in 0 until n) {
        val born=if(s.step==2 && i<5 || pays || buys)1f else joined
        val k=(s.t*.23f+i/n.toFloat())%1f
        val a=PI.toFloat()*(1f+k)
        val inner=if(i%2==0 || !many)1f else .74f
        var o=feet+Offset(cos(a)*29f*u*inner,-h*.52f+sin(a)*44f*u*inner)+depth(.3f+.2f*(i%3),s)
        var big=(if(many)11.5f else 14f)*u*born*(.35f+.65f*smoothstep(0f,.08f,min(k,1f-k)))
        if(buys && i%2==0) {
            // Every second one hops over the counter.
            val go=soft(s.p,.20f+.05f*(i/2),.40f+.05f*(i/2))
            o=arc(o,shop+Offset(0f,4f*u),go,9f*u)
            big*=1f-.9f*soft(go,.8f,1f)
            if(go>=1f)continue
        }
        gleam(o,big,s.t,i)
    }
    if(got>0f) {
        val fly=if(buys)soft(s.p,.58f,.9f) else 1f
        val o=arc(shop+Offset(0f,6f*u),feet+Offset(18f*u,-h*.62f),fly,10f*u)+Offset(0f,1.2f*u*sin(s.t*2f))+depth(.4f,s)
        burst(o,12f*u,if(buys)part(s.p,.72f,1f) else 0f,props.blue,14)
        wares(o,19f*u*got,Subject.ARBEITSPLATZ.color,Family.FOCUS,8f*sin(s.t*1.4f))
    }
    if(pays) {
        val k=part(s.p,0f,.8f)
        val o=feet+Offset(0f,-h-(8f+7f*soft(k))*u)+depth(.6f,s)
        lamp(o,26f*u*pop(k),Gold,.36f)
        burst(o,13f*u,k,props.gold,18)
        props.blob(this,0,o,12.5f*u*pop(k),props.gold,s.t)
        figures(props.measurer,if(many)"+2" else "+1",o,11f*u,Color.White,pop(k))
    }
}

// ---- Sonne -----------------------------------------------------------------------------------

private val court=listOf(Subject.MARKETING,Subject.DATENANALYSE,Subject.ARBEITSPLATZ)
private fun DrawScope.sunrise(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val mid=Offset(size.width*.5f,size.height*.48f)+depth(-.15f,s)
    val leaves=s.step==5
    val lit=when(s.step) { 0->0f;1,2,3->s.step-1+soft(s.p,.1f,.7f);else->3f }
    val wake=if(s.step>=4)1f else lit/3f*.9f
    val level=if(s.step==4)pop(part(s.p,0f,.75f)).coerceIn(0f,1f) else if(leaves)1f else 0f
    val turn=props.works.run(s.t,pace(wake,level))
    fun system(o:Offset,k:Float,lit:Float,wake:Float,level:Float) {
        val r=(25f+.06f*more)*u*k
        if(r<2f)return
        val rx=FloatArray(3) { (30f+4.4f*it)*u*k }
        val flat=.36f+.002f*more
        fun angle(i:Int)=s.t*(.34f-.07f*i)+i*2.3f+.6f
        fun ball(i:Int) {
            val a=angle(i)
            val p=o+Offset(cos(a)*rx[i],sin(a)*rx[i]*flat)+depth(.55f*sin(a),s)*k
            val on=(lit-i).coerceIn(0f,1f)
            val size=(5.6f+1.1f*i)*u*k*(1f+.24f*sin(a))
            lamp(p,size*2.3f,court[i].color,.45f*on)
            if(s.step==i+1) {
                val q=part(s.p,.3f,1f)
                drawCircle(court[i].color.copy(.6f*(1f-q)),size*(1f+2f*q),p,style=Stroke(.8f*u))
                burst(p,size*1.2f,q,paints(Stop.SMALL,court[i].color),10)
                // Its light runs to the middle and wakes the works a little more.
                for(j in 0..5) { val e=part(s.p,.35f+.05f*j,.75f+.05f*j);if(e>0f && e<1f)drawCircle(court[i].color.copy(.9f*(1f-j/7f)),(1.5f-.15f*j)*u,arc(p,o,e,6f*u)) }
            }
            world(p,size,Stop.SMALL,court[i].color,(o-p).let { d->d/d.getDistance().coerceAtLeast(1f) },i==2,s.t*.06f,i+1,on,s.t,props.vessels[i+1])
        }
        fun tracks(front:Boolean) { for(i in 0..2)drawArc(lerp(props.ink,court[i].color,(lit-i).coerceIn(0f,1f)).copy(.15f+.25f*(lit-i).coerceIn(0f,1f)),if(front)0f else 180f,180f,false,o-Offset(rx[i],rx[i]*flat),Size(2*rx[i],2*flat*rx[i]),style=Stroke(.5f*u*k)) }
        tracks(false)
        for(i in 0..2)if(sin(angle(i))<0f)ball(i)
        sunny(o,r,HEART_ID,wake,level,s.t,turn,props.vessels[0],cog=.62f)
        tracks(true)
        for(i in 0..2)if(sin(angle(i))>=0f)ball(i)
    }
    if(leaves) {
        // On to the next system: this one falls behind while a grey one rises ahead.
        val go=soft(s.p,.10f,.62f)
        val come=soft(s.p,.42f,1f)
        val rush=sin(PI.toFloat()*part(s.p,.08f,.95f))
        val dir=Offset(.80f,-.60f)
        for(i in 0..27) {
            val lane=(hash(i,51)-.5f)*2f
            val run=((s.t*(.7f+.9f*hash(i,52))+hash(i,53))%1f)*2.4f-1.2f
            val o=center+Offset(-dir.y,dir.x)*(-lane*size.maxDimension*.62f)-dir*(run*size.maxDimension*.7f)
            val z=.4f+hash(i,54)
            drawLine(lerp(props.ink,spectrum[i%spectrum.size],.35f).copy(.55f*rush*z.coerceAtMost(1f)),o,o+dir*(26f*u*rush*z),.7f*u*z,StrokeCap.Round)
        }
        if(come>0f)system(mix(Offset(size.width*1.05f,size.height*.06f),mid,come),.06f+.94f*come*come,0f,0f,0f)
        if(go<1f)system(mix(mid,Offset(-size.width*.30f,size.height*1.12f),go*go),1f-.62f*go,3f,1f,1f)
        val enter=soft(s.p,.0f,.24f)
        val gone=soft(s.p,.70f,.98f)
        val a=Offset(size.width*.5f-7f*u,size.height*.70f)
        val at=mix(mix(Offset(-12f*u,size.height+10f*u),a,enter),mid+Offset(6f*u,-3f*u),gone)+Offset(0f,1.2f*u*sin(s.t*7f))*rush
        val big=27f*u/20.dp.toPx()*(1f-gone)
        for(i in 1..16)drawCircle(lerp(Color(0xffffe09a),Wrong,i/16f).copy(.6f*(1f-i/17f)*(1f-gone)),(2.6f-.13f*i)*u*(1f-gone),at-dir*(8f*u+i*2.1f*u*(.5f+rush)))
        if(big>.02f)rocket(at,atan2(dir.y,dir.x),s.t,big,1f,Pilot.LUNA)
        return
    }
    if(s.step==4)fading(u) { triumph(mid,25f*u,spectrum,soft(s.p,.3f,.6f)*(1f-soft(s.p,.86f,1f))*.6f,(s.p-.35f)*2.4f,s.t,9,false) }
    system(mid,1f,lit,wake,level)
    if(s.step==4) { val k=part(s.p,.45f,1f);if(k<1f && k>0f)for(i in 0..2)drawCircle(spectrum[i*2].copy(.5f*(1f-k)),25f*u*(1f+(1.2f+.35f*i)*k),mid,style=Stroke(1.6f*u*(1f-k)+.5f)) }
}

// ---- Üben ------------------------------------------------------------------------------------

private fun DrawScope.practice(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    galaxy(props.galaxy,props.pen,Offset(size.width*.52f,size.height*.40f)+depth(-.55f,s),min((48f+.2f*more)*u,size.width*.56f),s.t*1.6f)
    val base=Offset(size.width*.5f,size.height*.5f)
    val pile=base+Offset(29f*u,(22f+.12f*more)*u)+depth(.25f,s)
    val open=base+Offset(3f*u,-(8f+.05f*more)*u)+depth(.45f,s)
    val tone=Subject.ARBEITSPLATZ.color
    // Marked questions wait on the pile; the new one goes there and comes back from it.
    val away=when(s.step) { 2->soft(s.p,.1f,.75f);3->1f-soft(s.p,.08f,.5f);else->0f }
    val calls=if(s.step==3)sin(PI.toFloat()*part(s.p,0f,.4f)) else if(s.step==2)part(s.p,.6f,.8f)*(1f-part(s.p,.8f,1f)) else 0f
    lamp(pile,24f*u,Gold,.18f+.5f*calls)
    for(i in 0..1) {
        val at=pile+Offset(-2.2f*u*(1-i),-1.8f*u*(1-i)-2f*u*calls)
        val tilt=(i*2-1)*6f
        quizCard(at,25f*u,Subject.entries[i*5+3].color,G.MINUS,.95f,tilt)
        withTransform({ rotate(tilt,at) }) { ribbon(at,25f*u,1f,.95f) }
    }
    label(props,"Gemerkt",pile+Offset(0f,17.5f*u),5f*u,props.words(Gold,calls),1f+.12f*calls)
    // A question that was solved leaves to the left, the next one falls into its place.
    val solved=s.step==3 && s.p>.62f
    if(s.step==0 && !s.fresh && s.p<.4f) { val k=soft(s.p,0f,.4f);quizCard(open-Offset(size.width*.7f*k,-6f*u*k),39f*u,Right,5,1f-k,-22f*k) }
    val come=if(s.step==0 && !s.fresh)pop(part(s.p,.22f,.9f)) else 1f
    val at=arc(open,pile,away,16f*u)-Offset(0f,if(s.step==0)30f*u*(1f-come) else 0f)
    val h=(39f-14f*away)*u*come.coerceAtLeast(.01f)
    val sway=3f*sin(s.t*.8f)*(1f-away)+4f*away
    lamp(at,h*1.1f,if(solved)Right else tone,.26f*come.coerceIn(0f,1f))
    val flip=if(s.step==3)TAU*soft(s.p,.5f,.74f) else 0f
    if(come>0f)quizCard(at,h,if(solved)Right else tone,if(solved)5 else 22,1f,sway,flip)
    val drop=when(s.step) { 0->0f;1->pop(part(s.p,.25f,.95f));3->1f-soft(s.p,.44f,.54f);else->1f }
    withTransform({ rotate(sway,at) }) { ribbon(at,h,drop) }
    if(s.step==1) {
        // Where the finger comes down.
        val k=part(s.p,.05f,.6f)
        for(i in 0..1)if(k<1f)drawCircle(Color.White.copy((.7f-.3f*i)*(1f-k)),(2f+(9f+5f*i)*k)*u,at+Offset(h*.22f,-h*.4f),style=Stroke(.9f*u))
    }
    if(s.step==3)burst(at,27f*u,part(s.p,.62f,1f),props.green,18)
    val pose=props.poses[0].also { it.float(s.t);it.lookX=.7f;it.lookY=-.2f+.5f*away }
    if(solved)pose.cheer(s.t) else if(s.step==0) { pose.armR=70f+10f*sin(s.t*3f) }
    val happy=solved || s.step==2 && s.p>.6f
    crew(Pilot.LUNA,Offset(20f*u+(size.width-100f*u)*.2f,size.height-(6f+.08f*more)*u+2f*u*sin(s.t*.8f))+depth(.7f,s),(30f+.08f*more)*u,s,if(solved)Mood.DELIGHT else if(happy)Mood.HAPPY else if(s.step==0)Mood.FOCUS else Mood.CALM,pose,turn=-5f+4f*sin(s.t*.6f))
}

// ---- Lexikon ---------------------------------------------------------------------------------

/** The knob of the header lets the galaxies out, one of them comes close, its stars are lit and a term explains itself. */
private fun DrawScope.glossary(s:Shot,props:Props,u:Float) {
    val more=spare(u)
    val t=s.t*1.6f
    val names=listOf(Subject.WISO,Subject.NETZWERKE,Subject.SICHERHEIT)
    val middle=Offset(size.width*.5f,size.height*.42f)
    // How far the galaxies are out, how near the first one is, and how many of its new stars shine.
    val out=when(s.step) { 0->if(s.fresh)0f else 1f-soft(s.p,0f,.3f);1->pop(part(s.p,.05f,.85f));else->1f }
    val near=when(s.step) { 0->if(s.fresh)0f else 1f;1->0f;2->soft(s.p,.05f,.8f);else->1f }
    val dawn=when(s.step) { 0,4->1f;3->part(s.p,.05f,.95f);else->0f }
    val places=listOf(Offset(size.width*.28f,size.height*.33f),Offset(size.width*.71f,size.height*.40f),Offset(size.width*.69f,size.height*.75f))
    val small=(17f+.06f*more)*u
    val corner=Offset(size.width*.5f+min(size.width*.5f,72f*u)-13f*u,13f*u)
    val home=if(s.step==0)mix(corner,middle,if(s.fresh)1f else soft(s.p,.1f,.45f)) else if(s.step==1)mix(middle,corner,soft(s.p,0f,.5f)) else corner
    // Galaxies only shine in front of the dark, so the light look opens a window for them.
    if(props.shade==null)lamp(middle+depth(-.15f,s),min(size.width*.5f,(60f+.2f*more)*u),Deep,.95f*out.coerceIn(0f,1f))
    for(k in 2 downTo 0) {
        val main=k==0
        val push=if(main)0f else near
        val at=if(main)mix(places[0],middle,near) else places[k]+(places[k]-middle)*(1.3f*push)
        val o=mix(middle,at,out.coerceAtMost(1.1f))+depth(if(main)-.15f else -.5f,s)
        val r=(if(main)small*1.15f+(min((44f+.2f*more)*u,size.width*.47f)-small*1.15f)*near else small*(1f-.3f*push))*out.coerceAtLeast(0f)
        val seen=out.coerceIn(0f,1f)*(1f-push)
        galaxy(props.glossary[k],props.pen,o,r,t+k*3f,seen,dawn)
        val word=seen*(1f-near)*(if(s.step==1)part(s.p,.6f,1f) else 1f)
        if(word>.01f)label(props,names[k].title,o+Offset(0f,r*props.glossary[k].form.aspect+3.5f*u),4.8f*u,props.words(names[k].color).copy(word))
    }
    // The knob as it sits in the header.
    val o=home+depth(.4f,s)
    val press=if(s.step==0)sin(PI.toFloat()*part(s.p,.62f,.86f)) else 0f
    val big=(if(s.step==0)(if(s.fresh)1f else soft(s.p,.1f,.45f)) else if(s.step==1)1f-soft(s.p,0f,.5f) else 0f)
    val r=(8f+9f*big)*u*(1f-.12f*press)
    lamp(o,r*2.3f,Subject.WISO.color,.20f+.4f*press)
    drawCircle(lerp(Deep,Subject.WISO.color,.22f),r,o)
    drawCircle(lerp(Subject.WISO.color,Color.White,.45f).copy(.85f),r,o,style=Stroke(.7f*u))
    mark(G.GALAXY,o,r*1.15f,Color.White)
    if(s.step==0) {
        val k=part(s.p,.64f,1f)
        for(i in 0..1)if(k>0f && k<1f)drawCircle(Color.White.copy((.7f-.3f*i)*(1f-k)),r*(.5f+(.9f+.4f*i)*k),o,style=Stroke(.9f*u))
    }
    if(s.step==4 || s.step==0 && !s.fresh && s.p<.3f) {
        // The term grows out of its star.
        val k=if(s.step==4)pop(part(s.p,0f,.6f)) else 1f-soft(s.p,0f,.3f)
        val c=mix(middle,Offset(size.width*.5f+15f*u,size.height-(19f+.12f*more)*u),k.coerceAtMost(1.05f))+depth(.35f,s)
        val w=62f*u;val h=25f*u
        withTransform({ scale(k.coerceAtLeast(.01f),k.coerceAtLeast(.01f),c) }) {
            lamp(c,w*.7f,Subject.WISO.color,.30f)
            drawRoundRect(lerp(Deep,Subject.WISO.color,.20f),c-Offset(w/2,h/2),Size(w,h),CornerRadius(h*.34f))
            drawRoundRect(lerp(Subject.WISO.color,Color.White,.3f).copy(.9f),c-Offset(w/2,h/2),Size(w,h),CornerRadius(h*.34f),style=Stroke(.7f*u))
            figures(props.measurer,"Tarifvertrag",c-Offset(0f,5.2f*u),6.2f*u,Color.White,face=Prose)
            figures(props.measurer,"regelt Lohn und Arbeitszeit",c+Offset(0f,4.6f*u),4f*u,Color.White.copy(.88f),face=Prose)
        }
    }
    val pose=props.poses[0].also { it.float(s.t);it.lookX=.6f;it.lookY=-.5f }
    val glad=s.step==3 && s.p>.3f
    if(glad)pose.cheer(s.t,.8f) else if(s.step==0)pose.armR=62f+8f*sin(s.t*3f)
    crew(Pilot.VEGA,Offset(size.width*.5f-min(size.width*.35f,36.5f*u),size.height-(5f+.06f*more)*u+2f*u*sin(s.t*.8f))+depth(.7f,s),(28f+.08f*more)*u,s,if(glad)Mood.DELIGHT else if(s.step==4)Mood.HAPPY else Mood.CALM,pose,turn=-4f+4f*sin(s.t*.6f))
}

// ---- Beside the shows ------------------------------------------------------------------------

/** A ring and a few sparks where the finger touched the show. [k] runs from 1 to 0. */
internal fun DrawScope.sparkle(o:Offset,k:Float) {
    if(k<=0f)return
    val x=1f-k
    val u=1.dp.toPx()
    drawCircle(Color.White.copy(.55f*k*k),(6f+34f*soft(x))*u,o,style=Stroke(2.2f*u*k))
    for(i in 0..7) {
        val a=i*TAU/8+.3f
        star(o+Offset(cos(a),sin(a))*((12f+(34f+10f*hash(i,21))*(1f-k*k))*u),(5.5f-2f*hash(i,22))*u*k,if(i%2==0)Gold else Color.White)
    }
}
/** Quiet beams and small bursts around Luna once every topic has been read. [k] runs from 0 to 1. */
internal fun DrawScope.jubilee(o:Offset,tall:Float,k:Float,colors:List<Color>,t:Float) {
    if(k<=0f)return
    triumph(o,tall*.27f,colors,soft(k,0f,.08f)*(1f-soft(k,.85f,1f)),0f,t,4,true)
    for(i in 0..5)burst(o+Offset(tall*(.9f*hash(i,31)-.35f),-tall*(.1f+.5f*hash(i,32))),tall*.42f,part(k,.06f+.14f*i,.26f+.14f*i),colors,14)
}
/** Luna at the edge of the chart, [tall] high, on a line that leads out of the picture. */
internal fun DrawScope.stowaway(o:Offset,tall:Float,t:Float,k:Float,joy:Float,proud:Boolean,props:Props) {
    val at=o+Offset(-tall*1.4f*(1f-soft(k)),tall*.05f*sin(t*.9f))
    val line=Path().apply { moveTo(-20.dp.toPx()-size.width*.1f,at.y+tall*.75f);cubicTo(at.x-tall*.9f,at.y+tall*.2f,at.x-tall*.6f,at.y+tall*(.55f+.06f*sin(t)),at.x-tall*.08f,at.y+tall*.16f) }
    drawPath(line,Color(0xff9aa6c4).copy(.75f),style=Stroke(1.5f.dp.toPx(),cap=StrokeCap.Round))
    val pose=props.poses[1].also { it.float(t);it.armR=26f+16f*sin(t*4.2f);it.lookX=.6f;it.lookY=-.4f }
    if(proud)pose.cheer(t)
    crew(Pilot.LUNA,at+Offset(0f,tall*.44f),tall*.92f,Shot(0,0f,t,0f,0f,joy),if(proud)Mood.DELIGHT else Mood.HAPPY,pose,turn=8f+6f*sin(t*.7f))
}

// ---- The signs on the map --------------------------------------------------------------------

/** The small picture of [topic] that fills its place on the map. */
internal fun DrawScope.token(topic:Topic,t:Float,props:Props,vessel:Vessel) {
    val o=center
    val r=size.minDimension/2
    val u=r/50f
    fun ball(at:Offset,s:Float,tone:Color,level:Float=1f,rings:Boolean=false,seed:Int=2,kind:Stop=Stop.SMALL)=world(at,s,kind,tone,Daylight,rings,t*.04f,seed,level,t,vessel)
    when(topic) {
        Topic.GOAL->ball(o,34f*u,Subject.PROJEKTE.color,.56f+.05f*sin(t*.7f),seed=3)
        Topic.POINTS->{
            val k=3f*u*sin(t*1.4f)
            props.blob(this,0,o+Offset(-17f*u-k,-7f*u),24f*u,props.blue,t)
            props.blob(this,1,o+Offset(17f*u+k,9f*u),22f*u,props.red,t)
            mark(G.DROP,o+Offset(-17f*u-k,-7f*u),25f*u,Color.White)
            figures(props.measurer,"×3",o+Offset(17f*u+k,9f*u),17f*u,Color.White)
        }
        Topic.SERIES->for(i in 0..2) {
            val at=o+Offset((-28f+28f*i)*u,(19f-17f*i+3f*sin(t*2f-i*.9f))*u)
            props.blob(this,3+i,at,(15f+2.5f*i)*u,props.green,t)
            mark(G.SERIES,at,(17f+3.5f*i)*u,Color.White)
        }
        Topic.SUBJECTS->for(i in 0..2) {
            val a=t*.5f+i*TAU/3
            ball(o+Offset(cos(a)*25f*u,sin(a)*21f*u),14.5f*u,trio[i].color,seed=i+2)
        }
        Topic.REMATCH->quizCard(o,68f*u,Wrong,20,1f,-8f+5f*sin(t*1.1f))
        Topic.MOONS->{
            ball(o+Offset(-7f*u,7f*u),24f*u,Subject.BWL.color,rings=true,seed=2,kind=Stop.BIG)
            val a=t*.6f
            moon(o+Offset(cos(a)*36f*u,-10f*u+sin(a)*22f*u),9f*u,Subject.DATENANALYSE.color,Daylight)
        }
        // Its picture is a real module, see [HelpMap].
        Topic.MODULES->Unit
        Topic.FUNDS->{ gleam(o,68f*u,t,2) }
        Topic.SUN->sunny(o,27f*u,HEART_ID,1f,1f,t,t*.9f,vessel,cog=.8f)
        Topic.PRACTICE->{
            val tilt=6f+4f*sin(t*1.1f)
            quizCard(o,68f*u,Subject.ARBEITSPLATZ.color,22,1f,tilt)
            withTransform({ rotate(tilt,o) }) { ribbon(o,68f*u,1f) }
        }
        Topic.GLOSSARY->galaxy(props.glossary[0],props.pen,o,50f*u,t,dawn=1f)
    }
}
