package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/*
 * The little shows of the help page. Every one is a loop of a few steps, drawn from nothing but the step, how far it
 * has run and the clock, with the worlds, figures and rockets of the game itself. A tap plays the next step at once.
 * Each layer lies at a depth: near ones move further than far ones when the page is swiped or the phone is tilted.
 */

private const val TAU=(2*PI).toFloat()
private val Daylight=Offset(-.62f,-.78f)
private val Right=Color(0xff58e38c)
private val Wrong=Color(0xffff6476)
private val Blue=Color(0xff62c6ff)
private val Gold=Color(0xffffcf3f)

/** What one frame of a show depends on. [slide] is how far the page is from the middle, in pages, [lean] the tilt. */
internal class Shot(val step:Int,val p:Float,val t:Float,val slide:Float,val lean:Float)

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
internal class Props(val measurer:TextMeasurer) {
    val vessels=List(5) { Vessel() }
    val works=Clockwork(.4f)
    val pen=StarPen()
    /** A galaxy with a few terms that sit, some that fade and many still to come. */
    val galaxy by lazy { GalaxyArt(FloatArray(90) { if(it%5==0)1f else if(it%3==0).4f else 0f },Subject.DATENBANKEN.color,4) }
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

/** The shift of a layer: [z] is -1 far away, 0 with the page and 1 right in front of you. */
private fun DrawScope.depth(z:Float,s:Shot)=Offset(s.slide*size.width*.55f*z+(s.lean*30f+3f*sin(s.t*.31f)).dp.toPx()*z,2.5f.dp.toPx()*sin(s.t*.43f+1f)*z)

/** Text in the face for numbers, its middle at [o]. [scale] grows it without measuring again. */
private fun DrawScope.figures(measurer:TextMeasurer,text:String,o:Offset,px:Float,color:Color,scale:Float=1f) {
    if(scale<=.01f)return
    val layout=measurer.measure(text,TextStyle(color=color,fontFamily=Mono,fontWeight=FontWeight.ExtraBold,fontSize=(px/density/fontScale).toSp0(),shadow=NebulaShadow),softWrap=false,maxLines=1)
    withTransform({ scale(scale,scale,o) }) { drawText(layout,topLeft=o-Offset(layout.size.width/2f,layout.size.height/2f)) }
}
private fun Float.toSp0()=androidx.compose.ui.unit.TextUnit(this,androidx.compose.ui.unit.TextUnitType.Sp)

/** One of the app's signs with its middle at [o]. */
private fun DrawScope.mark(icon:Int,o:Offset,s:Float,color:Color) {
    if(s<1f)return
    inset(o.x-s/2,o.y-s/2,size.width-o.x-s/2,size.height-o.y-s/2) { sign(icon,color) }
}
private fun DrawScope.gleam(o:Offset,s:Float,t:Float,seed:Int) {
    if(s<1f)return
    inset(o.x-s/2,o.y-s/2,size.width-o.x-s/2,size.height-o.y-s/2) { spark((t/3.6f+seed*.21f)%1f,true,Gold,seed) }
}

/** A figure of the crew, [h] tall, standing on [feet]. */
private fun DrawScope.crew(pilot:Pilot,feet:Offset,h:Float,t:Float,mood:Mood,pose:Pose,left:Boolean=false,turn:Float=0f,squash:Float=0f)=withTransform({
    translate(feet.x-h/2,feet.y-h*.94f)
    scale(h/100f,h/100f,Offset.Zero)
    rotate(turn,Offset(50f,56f))
    scale((if(left)-1f else 1f)*(1f+.16f*squash),1f-.16f*squash,Offset(50f,94f))
}) { pilotFigure(pilot,mood,(t/4.9f)%1f,pose) }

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

/** A ring of small drops that fly apart, [k] from 0 to 1. */
private fun DrawScope.burst(o:Offset,r:Float,k:Float,colors:List<Color>,n:Int=12) {
    if(k<=0f || k>=1f)return
    for(i in 0 until n) {
        val a=TAU*i/n+.4f*hash(i,7)
        val far=r*(.55f+.75f*k*(.7f+.6f*hash(i,8)))
        drawCircle(colors[i%colors.size].copy(1f-k),r*.09f*(1f-k*.6f)*(.7f+.6f*hash(i,9)),o+Offset(cos(a),sin(a))*far+Offset(0f,r*.35f*k*k))
    }
}

/** Small worlds and dust far behind the action, different on every page. */
private fun DrawScope.distance(seed:Int,s:Shot,props:Props) {
    val far=depth(-.75f,s)
    val u=min(size.width,size.height)/100f
    val tones=Subject.entries
    // Where the show itself needs the upper right corner, only one of them is there.
    for(i in 0..(if(seed==Topic.GOAL.ordinal || seed==Topic.MOONS.ordinal)0 else 1)) {
        val o=Offset(size.width*((if(i==0).06f else .80f)+.14f*hash(seed,30+i)),size.height*((if(i==0).08f else .12f)+.16f*hash(seed,32+i)))+far*(1f+.3f*i)
        world(o,u*(3.2f+2.4f*hash(seed,34+i)),Stop.SMALL,tones[(seed*5+i*4)%tones.size].color,Daylight,i==1 && seed%2==0,s.t*.02f,seed+i,1f,s.t,props.vessels[4],alpha=.8f)
    }
}

/** Draws the show of [topic]. */
internal fun DrawScope.show(topic:Topic,s:Shot,props:Props) {
    distance(topic.ordinal,s,props)
    val u=min(size.width,size.height)/100f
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
    }
}

// ---- Ziel ------------------------------------------------------------------------------------

private val levels=floatArrayOf(0f,.36f,.70f,1f,1f)
private fun DrawScope.goal(s:Shot,props:Props,u:Float) {
    val tone=Subject.PROJEKTE.color
    val o=Offset(size.width*.5f,size.height-34f*u)+depth(0f,s)
    val r=31f*u
    val was=if(s.step==0)1f else levels[s.step-1]
    val now=levels[s.step]
    val hit=s.step in 1..3
    val level=if(hit)was+(now-was)*pop(part(s.p,.42f,1f)) else was+(now-was)*soft(s.p,0f,.7f)
    val flash=if(hit)(1f-part(s.p,.42f,.9f))*(if(s.p>.42f)1f else 0f) else 0f
    val colors=paints(Stop.SMALL,tone)
    if(level>.02f)radiance(o,r,colors,s.t,flash,if(s.step==4)s.p else 0f,level.coerceIn(0f,1f))
    world(o,r,Stop.SMALL,tone,Daylight,false,s.t*.03f,3,level.coerceIn(0f,1f),s.t,props.vessels[0],flash=flash)
    // The attempts: every answer takes one card from the fan.
    val spent=when(s.step) { 0->0;4->3;else->s.step }
    val near=depth(.55f,s)
    for(i in 0..3) {
        val used=i<spent
        val leaving=used && i==spent-1 && hit
        val k=if(leaving)soft(s.p,0f,.3f) else if(used)1f else 0f
        val at=Offset(size.width*.5f+(6f+11.5f*i)*u,size.height*.17f+2f*u*(i-1.5f)*(i-1.5f))+near
        if(k<1f)quizCard(at-Offset(0f,10f*u*k),15f*u,Subject.entries[(i*3+2)%13].color,22,1f-k,(i-1.5f)*7f)
    }
    // Luna on her world: hands up while the drop leaves, a leap when nothing grey is left.
    val a=-.62f
    val n=Offset(sin(a),-cos(a))
    val pose=props.poses[0].also { it.rest(s.t);it.lookX=.6f }
    val send=if(hit)soft(s.p,0f,.12f)*(1f-soft(s.p,.3f,.5f)) else 0f
    val party=s.step==4
    if(send>0f)pose.cheer(0f,send)
    if(party)pose.cheer(s.t)
    val leap=if(party)kotlin.math.abs(sin(part(s.p,0f,.8f)*PI.toFloat()*2f))*9f*u else 0f
    val feet=o+n*(r+leap)
    val h=30f*u
    withTransform({ rotate(a*180f/PI.toFloat(),feet) }) {
        crew(Pilot.LUNA,feet,h,s.t,if(party)Mood.DELIGHT else if(hit && s.p>.4f)Mood.HAPPY else Mood.CALM,pose)
    }
    if(hit) {
        drop(feet+n*(h*1.06f),o-Offset(0f,r),o+Offset(0f,r*(1f-2f*now)),if(s.p<.42f)s.p/.42f else 1f+part(s.p,.42f,.62f),3.1f*u,colors,s.t)
        val k=part(s.p,0f,.4f)
        if(k<1f)mark(5,feet+n*(h*1.3f)+Offset(0f,-9f*u*k),11f*u*pop(k*2f),Right.copy(1f-k*k))
    }
}

// ---- Punkte ----------------------------------------------------------------------------------

private fun DrawScope.points(s:Shot,props:Props,u:Float) {
    val hard=s.step>=2
    val colour=if(hard)50 else 30
    val times=if(hard)3 else 1
    val merge=s.step%2==1
    val tone=if(hard)Color(0xffff9f4a) else Color(0xff5aa8ff)
    val mid=Offset(size.width*.5f,size.height*.5f-3f*u)+depth(.15f,s)
    val card=Offset(size.width*.5f,size.height*.5f-31f*u)+depth(-.25f,s)
    val shown=if(merge)1f else pop(part(s.p,0f,.5f))
    quizCard(card,25f*u*shown.coerceAtLeast(.01f),tone,if(hard)26 else 1,1f,3f*sin(s.t*.8f))
    // Colour and multiplier fall out of the card, then run into each other.
    val out=if(merge)1f else pop(part(s.p,.25f,1f))
    val near=if(merge)soft(s.p,0f,.34f) else 0f
    val gap=26f*u*out*(1f-near)
    val y=mid.y+mixed(card.y-mid.y,8f*u,out.coerceIn(0f,1.1f))
    val bob=2f*u
    val left=Offset(mid.x-gap,y+bob*sin(s.t*1.3f))
    val right=Offset(mid.x+gap,y+bob*sin(s.t*1.3f+2f))
    val size1=(if(hard)16.5f else 14f)*u
    if(near<1f) {
        props.blob(this,0,left,size1*out.coerceIn(0f,1.15f),props.blue,s.t)
        props.blob(this,1,right,size1*.92f*out.coerceIn(0f,1.15f),props.red,s.t)
        figures(props.measurer,"$colour",left,11f*u,Color.White,out)
        figures(props.measurer,"×$times",right,11f*u,Color.White,out)
        if(near<=0f && out>.8f)drawCircle(Color.White.copy(.3f*(out-.8f)*5f),.9f*u,mix(left,right,.5f))
    } else {
        val k=part(s.p,.34f,1f)
        val o=Offset(mid.x,y)
        val r=(if(hard)25f else 17.5f)*u*(.55f+.45f*pop(k))
        for(i in 0..1)drawCircle((if(i==0)Blue else Wrong).copy(.5f*(1f-k)),r*(1f+(.6f+.5f*i)*k),o,style=Stroke(1.4f*u*(1f-k)+.5f))
        burst(o,r,k,props.gold)
        props.blob(this,2,o,r,props.gold,s.t)
        figures(props.measurer,"${colour*times}",o,(if(hard)16f else 12f)*u,Color.White,pop(k))
    }
    val pose=props.poses[0].also { it.float(s.t);it.lookX=.5f }
    val glad=merge && s.p>.34f
    if(glad)pose.cheer(s.t)
    crew(Pilot.BIT,Offset(14f*u+(size.width-100f*u)*.18f,size.height-4f*u+2f*u*sin(s.t*.9f))+depth(.6f,s),25f*u,s.t,if(glad)Mood.HAPPY else Mood.FOCUS,pose,turn=5f*sin(s.t*.6f))
}
private fun mixed(a:Float,b:Float,k:Float)=a+(b-a)*k

// ---- Serie -----------------------------------------------------------------------------------

private val factors=listOf("×1","×1,5","×2")
private fun DrawScope.series(s:Shot,props:Props,u:Float) {
    val w=size.width
    val spots=List(3) { Offset(w*(.2f+.3f*it),size.height-(17f+15f*it)*u) }
    val r=13f*u
    val fall=s.step==4
    val on=when(s.step) { 0,1,2->s.step;else->2 }
    // The stones rise and sink by themselves, each in its own time.
    fun stone(i:Int)=spots[i]+depth(.1f+.2f*i,s)+Offset(0f,1.3f*u*sin(s.t*1.1f+i*1.9f))
    val land=.46f
    for(i in 0..2) {
        val lit=when { fall->1f-soft(s.p,.1f+.12f*(2-i),.5f+.12f*(2-i));i<on->1f;i==on->if(s.step==3)1f else pop(part(s.p,land,.95f)).coerceIn(0f,1f);else->0f }
        val dip=if(i==on && !fall && s.step<3)4f*u*sin(part(s.p,land,.85f)*PI.toFloat()) else 0f
        val o=stone(i)+Offset(0f,dip)
        if(lit>0f)drawCircle(Brush.radialGradient(listOf(Right.copy(.4f*lit),Color.Transparent),o,r*1.8f),r*1.8f,o)
        world(o,r,Stop.SMALL,Right,Daylight,false,s.t*.02f+i,i+4,lit,s.t,props.vessels[i])
        val beat=if(s.step==3 && i==2)1f+.18f*sin(part(s.p,0f,.6f)*PI.toFloat()*3f) else 1f
        figures(props.measurer,factors[i],o+Offset(0f,r*.1f),(if(i==1)7.4f else 9f)*u,lerp(Color(0xffc4c8d2),Color.White,lit),beat)
    }
    val h=27f*u
    val pose=props.poses[0].also { it.rest(s.t) }
    val top=Offset(0f,-r*.97f)
    if(fall) {
        // A wrong answer: over the edge it goes, rolled up like every sensible tardigrade.
        val k=part(s.p,.12f,.9f)
        val from=stone(2)+top
        val at=from+Offset(20f*u*k,-60f*u*k*(1f-k)*1.5f+(size.height-from.y+h*1.2f)*k*k)
        pose.armL=172f;pose.armR=172f;pose.gasp=true
        crew(Pilot.KERNEL,at,h,s.t,Mood.WORRY,pose,turn=-560f*k)
        val x=pop(part(s.p,0f,.3f))*(1f-soft(s.p,.7f,1f))
        mark(6,from+Offset(-16f*u,-h*.9f),13f*u*x,Wrong)
        return
    }
    val hop=if(s.step<3)part(s.p,0f,land) else 0f
    val to=stone(on)+top
    val from=if(s.step==0)Offset(-h*.7f,to.y+12f*u) else if(s.step<3)stone(on-1)+top else to
    val flying=hop>0f && hop<1f
    val at=if(s.step<3)arc(from,to,soft(hop)*.4f+hop*.6f,17f*u) else to-Offset(0f,8f*u*kotlin.math.abs(sin(part(s.p,0f,.8f)*TAU)))
    val glad=!flying && s.p<.98f && s.p>land
    if(flying) { pose.legL=-18f;pose.legR=18f;pose.armL=55f;pose.armR=55f } else if(glad || s.step==3)pose.cheer(s.t)
    pose.lookX=.5f
    crew(Pilot.KERNEL,at,h,s.t,if(s.step==3)Mood.DELIGHT else if(glad)Mood.HAPPY else Mood.CALM,pose,squash=if(s.step<3)sin(part(s.p,land,.7f)*PI.toFloat()) else 0f)
    if(s.step<3 && s.p>land) {
        val k=part(s.p,land,1f)
        if(k<1f)mark(G.SERIES,at+Offset(13f*u,-h-6f*u*k),12f*u*pop(k*1.6f),Right.copy(1f-k*k*k))
    }
}

// ---- Drei Fächer -----------------------------------------------------------------------------

private val trio=listOf(Subject.BWL,Subject.NETZWERKE,Subject.PROJEKTE)
private fun DrawScope.subjects(s:Shot,props:Props,u:Float) {
    val c=Offset(size.width*.5f,size.height*.56f)+depth(0f,s)
    val rx=min(37f*u,size.width*.40f)
    val ry=18f*u
    fun lit(i:Int)=when { s.step==0->1f-soft(s.p,0f,.5f);s.step==i+1->pop(part(s.p,0f,.7f)).coerceIn(0f,1f);s.step>i+1->1f;else->0f }
    val bond=when(s.step) { 3->soft(s.p,.45f,1f);4->1f;0->1f-soft(s.p,0f,.3f);else->0f }
    val angles=FloatArray(3) { s.t*.42f+it*TAU/3 }
    val spots=List(3) { c+Offset(cos(angles[it])*rx,sin(angles[it])*ry)+depth(.5f*sin(angles[it]),s) }
    withTransform({ rotate(-7f,c) }) {
        drawOval(Color.White.copy(.16f),c-Offset(rx,ry),Size(2*rx,2*ry),style=Stroke(.5f*u,pathEffect=PathEffect.dashPathEffect(floatArrayOf(1.2f*u,2.6f*u),s.t*2f*u)))
    }
    fun ball(i:Int) {
        val z=sin(angles[i])
        val r=9.5f*u*(1f+.26f*z)
        val k=lit(i)
        val hop=if(s.step==i+1)sin(part(s.p,0f,.5f)*PI.toFloat())*.18f else 0f
        if(k>0f)drawCircle(Brush.radialGradient(listOf(trio[i].color.copy(.45f*k),Color.Transparent),spots[i],r*2f),r*2f,spots[i])
        world(spots[i],r*(1f+hop),if(i==1)Stop.ICE else Stop.SMALL,trio[i].color,Daylight,i==1,s.t*.05f,i+2,k,s.t,props.vessels[i])
        if(s.step==i+1) { val q=part(s.p,.1f,.9f);if(q<1f)mark(5,spots[i]-Offset(0f,r*1.5f+5f*u*q),9f*u*pop(q*2f),Right.copy(1f-q*q)) }
    }
    fun ribbon(i:Int) {
        if(bond<=0f)return
        val a=spots[i];val b=spots[(i+1)%3]
        val end=mix(a,b,bond)
        val brush=Brush.linearGradient(listOf(trio[i].color,trio[(i+1)%3].color),a,b)
        for((w,f) in listOf(3.6f to .16f,1.1f to .95f))drawLine(brush,a,end,w*u,StrokeCap.Round,alpha=f)
    }
    val back=(0..2).sortedBy { sin(angles[it]) }
    // Half of it all passes behind the ray, the other half in front of it.
    for(i in 0..2)ribbon(i)
    for(i in back)if(sin(angles[i])<0f)ball(i)
    val pose=props.poses[0].also { it.float(s.t);val b=sin(s.t*3.2f);it.armL=86f+26f*b;it.armR=86f+26f*b }
    crew(Pilot.VEGA,c+Offset(0f,9f*u+2.4f*u*sin(s.t*1.2f)),32f*u,s.t,if(s.step>=3 && (s.step==4 || s.p>.4f))Mood.HAPPY else Mood.CALM,pose,turn=5f*sin(s.t*.7f))
    for(i in back)if(sin(angles[i])>=0f)ball(i)
    val gain=when(s.step) { 4->pop(part(s.p,0f,.7f));0->1f-soft(s.p,0f,.25f);else->0f }
    if(gain>0f) {
        val o=Offset(c.x,size.height*.56f-40f*u)+depth(.45f,s)
        burst(o,13f*u,if(s.step==4)part(s.p,.05f,.9f) else 0f,trio.map { it.color })
        props.blob(this,0,o,12.5f*u*gain,props.red,s.t)
        figures(props.measurer,"+3",o,11f*u,Color.White,gain)
    }
}

// ---- Revanche --------------------------------------------------------------------------------

private fun DrawScope.rematch(s:Shot,props:Props,u:Float) {
    val c=Offset(size.width*.56f,size.height*.44f)
    val front=c+Offset(-2f*u,13f*u)+depth(.4f,s)
    val planet=c+Offset(8f*u,-6f*u)+depth(-.35f,s)
    val r=15f*u
    val tone=tones[0]
    // Where the card is on its lap around the world: 0 in front, .5 far behind.
    val lap=when(s.step) { 0->0f;1->.5f*soft(s.p);2->.5f+.5f*soft(s.p);else->1f }
    val a=PI.toFloat()/2+TAU*lap
    val near=(sin(a)+1f)/2f
    val at=mix(planet+Offset(cos(a)*34f*u,sin(a)*7f*u),front,near*near)
    val h=(10f+30f*near)*u
    val shaken=if(s.step==0 && s.p in .3f.. .7f)2f*u*sin(s.p*70f)*(1f-part(s.p,.3f,.7f)) else 0f
    val back=lap>.12f && lap<.88f
    val card={
        val solved=s.step==3
        val flip=if(solved)TAU*soft(s.p,0f,.45f) else 0f
        val paint=when { solved && s.p>.22f->Right;s.step==2 || solved->Wrong;s.step==0 && s.p<.3f->tone;else->Color(0xff8b90a0) }
        if(s.step>=2)drawCircle(Brush.radialGradient(listOf(paint.copy(.35f*near),Color.Transparent),at,h),h,at)
        quizCard(at+Offset(shaken,0f),h,paint,when { solved && s.p>.22f->5;s.step>=2->20;s.step==0 && s.p<.3f->22;else->6 },1f,
            4f*sin(s.t*.9f)+(if(lap>0f && lap<1f)14f*cos(a) else 0f),flip)
    }
    if(lap>0f && lap<1f)for(i in 1..9) {
        // A trail of dust along its way.
        val b=a-i*.09f
        val q=(sin(b)+1f)/2f
        drawCircle(Color.White.copy(.35f*(1f-i/10f)),(.5f+1.1f*q)*u*(1f-i/14f),mix(planet+Offset(cos(b)*34f*u,sin(b)*7f*u),front,q*q))
    }
    if(back)card()
    world(planet,r,Stop.ICE,Subject.SOFTWARE.color,Daylight,true,s.t*.04f,5,1f,s.t,props.vessels[0])
    if(!back)card()
    if(s.step==0 && s.p>.3f) { val k=part(s.p,.3f,1f);mark(6,at+Offset(16f*u,-18f*u),15f*u*pop(k),Wrong) }
    if(s.step==3) {
        val k=part(s.p,.4f,1f)
        val o=at+Offset(17f*u,-18f*u)
        burst(o,12f*u,k,props.green)
        props.blob(this,0,o,11.5f*u*pop(k),props.red,s.t)
        figures(props.measurer,"×3",o,10.5f*u,Color.White,pop(k))
    }
    val pose=props.poses[0].also { it.rest(s.t) }
    val glad=s.step==3 && s.p>.3f
    val sad=s.step==0 && s.p>.3f
    // Nova follows the card with her eyes.
    pose.lookX=((at.x-size.width*.2f)/(40f*u)).coerceIn(-1f,1f);pose.lookY=if(back)-.7f else 0f
    if(glad)pose.cheer(s.t) else if(sad) { pose.armL=174f;pose.armR=174f }
    crew(Pilot.NOVA,Offset(20f*u+(size.width-100f*u)*.2f,size.height-7f*u)+depth(.65f,s),31f*u,s.t,if(glad)Mood.CHEER else if(sad)Mood.SAD else Mood.FOCUS,pose)
}
private val tones=listOf(Color(0xff5aa8ff))

// ---- Monde -----------------------------------------------------------------------------------

private fun DrawScope.moons(s:Shot,props:Props,u:Float) {
    val planet=Offset(size.width*.5f-22f*u,size.height-26f*u)+depth(-.2f,s)
    val r=25f*u
    val moon=Offset(size.width*.5f+27f*u,size.height*.44f+2f*u*sin(s.t*.7f))+depth(.35f,s)
    val m=13f*u
    drawOval(Color.White.copy(.13f),planet-Offset(58f*u,30f*u),Size(116f*u,60f*u),style=Stroke(.5f*u,pathEffect=PathEffect.dashPathEffect(floatArrayOf(1.2f*u,2.6f*u),s.t*2f*u)))
    world(planet,r,Stop.BIG,Subject.BWL.color,Daylight,true,s.t*.03f,2,1f,s.t,props.vessels[0])
    world(moon,m,Stop.DWARF,Subject.DATENANALYSE.color,Daylight,false,s.t*.05f,6,1f,s.t,props.vessels[1])
    val start=planet+Offset(-3f*u,-r-7f*u)
    val pad=moon+Offset(0f,-m-7.2f*u)
    val scale=17f*u/20.dp.toPx()
    val flying=s.step==0 || s.step==3
    val k=soft(s.p,.04f,.9f)
    if(flying) {
        val from=if(s.step==0)start else pad
        val to=if(s.step==0)pad else Offset(size.width+16f*u,-10f*u)
        val lift=if(s.step==0)13f*u else -6f*u
        val at=arc(from,to,k,lift)
        val ahead=arc(from,to,min(1f,k+.03f),lift)
        val dir=ahead-at
        val way=if(dir.getDistance()<.01f)-PI.toFloat()/2 else atan2(dir.y,dir.x)
        // It turns upright before it touches down and only leans into its course after the start.
        val upright=if(s.step==0)soft(s.p,.6f,.9f)+(1f-soft(s.p,.0f,.2f)) else 1f-soft(s.p,0f,.4f)
        val heading=way+(-PI.toFloat()/2-way)*upright.coerceIn(0f,1f)
        for(i in 1..10) {
            val q=k-i*.022f
            if(q<=0f)break
            drawCircle(lerp(Color(0xffffd27a),Wrong,i/10f).copy(.6f*(1f-i/10f)),(1.7f-.12f*i)*u,arc(from,to,q,lift))
        }
        rocket(at,heading,s.t,scale,1f-soft(s.p,.86f,.96f)*(if(s.step==0)1f else 0f),Pilot.PIXEL)
    } else {
        rocket(pad,-PI.toFloat()/2,s.t,scale,0f,Pilot.PIXEL)
        // Four tiles of a little puzzle: they turn over in pairs until all of them match.
        val game=if(s.step==1)1f else 1f-soft(s.p,0f,.25f)
        for(i in 0..3) {
            val o=Offset(size.width*.5f+(-31f+15f*i)*u,size.height*.17f+1.4f*u*sin(s.t*1.6f+i))+depth(.6f,s)
            val open=part(s.p,if(i%2==0).15f else .5f,if(i%2==0).45f else .8f)
            val up=if(s.step==1)open else 1f
            val tone=if(i%2==0)Blue else Gold
            val size=17f*u*game*(if(s.step==1)pop(part(s.p,0f,.3f)) else 1f)
            if(size>1f)quizCard(o,size,if(up>.5f)tone else Color(0xff8b90a0),if(i%2==0)15 else 7,1f,0f,PI.toFloat()*(1f-soft(up)))
        }
        val won=if(s.step==2)pop(part(s.p,.2f,.9f)) else 0f
        if(won>0f) {
            val o=Offset(size.width*.5f-10f*u,size.height*.22f)+depth(.6f,s)
            burst(o,15f*u,part(s.p,.2f,1f),props.gold,16)
            gleam(o,25f*u*won,s.t,3)
            for(i in 0..1)gleam(o+Offset((if(i==0)-17f else 17f)*u,(6f+2f*sin(s.t*1.7f+i))*u),13f*u*won,s.t,5+i)
        }
    }
}

// ---- Module ----------------------------------------------------------------------------------

/** What an answer is worth before the first module and after each of the three. */
private val worth=listOf(20 to 2,55 to 2,55 to 6,55 to 18)
/** The points on their way across the modules, which stand below as real tiles ([Topic.MODULES]). */
private fun DrawScope.parcel(s:Shot,props:Props,u:Float) {
    val at={ i:Int-> Offset(size.width*.5f+(i-2)*moduleStep(size.width),size.height*.40f)+depth(.35f,s) }
    if(s.step==4) {
        val k=part(s.p,0f,1f)
        val from=at(3)
        val o=mix(from,Offset(size.width*.5f,size.height*.33f)+depth(.35f,s),soft(s.p,0f,.4f))
        val r=(12f+10f*pop(k))*u
        burst(o,r,part(s.p,.3f,1f),spectrum,18)
        props.blob(this,2,o,r,props.gold,s.t)
        figures(props.measurer,number(990.0),o,14f*u,Color.White,.7f+.3f*pop(k))
        return
    }
    val hop=soft(s.p,.05f,.45f)
    // It waits above the first module and then drops onto one after the other.
    val wait=at(1)-Offset(0f,12f*u)
    val from=if(s.step==0)wait-Offset(0f,60f*u) else if(s.step==1)wait else at(s.step-1)
    val to=if(s.step==0)wait else at(s.step)
    val x=arc(from,to,hop,if(s.step<=1)0f else 14f*u)+Offset(0f,1.2f*u*sin(s.t*1.8f))
    val done=s.p>.45f
    val (colour,times)=worth[if(done)s.step else (s.step-1).coerceAtLeast(0)]
    val bump=if(s.step>0)sin(part(s.p,.45f,.8f)*PI.toFloat()) else 0f
    if(s.step>0)burst(x,15f*u,part(s.p,.45f,1f),if(s.step==1)props.blue else props.red)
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
    val feet=Offset(size.width*.5f,size.height-31f*u)+depth(0f,s)
    val h=36f*u
    val many=s.step>=2
    val pays=s.step%2==1
    val r=16f*u
    world(feet+Offset(0f,r*.95f),r,Stop.SMALL,Subject.BESCHAFFUNG.color,Daylight,false,s.t*.02f,4,1f,s.t,props.vessels[0])
    // Otta juggles: the sparks run in a high arc from hand to hand and low back again.
    val n=if(many)10 else 5
    val pose=props.poses[0].also { it.rest(s.t);it.armL=100f+24f*sin(s.t*6f);it.armR=100f-24f*sin(s.t*6f);it.lookY=-.8f }
    crew(Pilot.OTTA,feet+Offset(0f,-1.2f*u),h,s.t,if(pays)Mood.CHEER else Mood.HAPPY,pose)
    val joined=if(!pays)pop(part(s.p,0f,.8f)) else 1f
    for(i in 0 until n) {
        val born=if(s.step==2 && i<5 || pays)1f else joined
        val k=(s.t*.23f+i/n.toFloat())%1f
        val a=PI.toFloat()*(1f+k)
        val inner=if(i%2==0 || !many)1f else .74f
        val o=feet+Offset(cos(a*1f)*29f*u*inner,-h*.52f+sin(a)*44f*u*inner)+depth(.3f+.2f*(i%3),s)
        gleam(o,(if(many)11.5f else 14f)*u*born*(.35f+.65f*smoothstep(0f,.08f,min(k,1f-k))),s.t,i)
    }
    if(pays) {
        val k=part(s.p,0f,.8f)
        val o=feet+Offset(0f,-h-(8f+7f*soft(k))*u)+depth(.6f,s)
        burst(o,13f*u,k,props.gold,14)
        props.blob(this,0,o,12.5f*u*pop(k),props.gold,s.t)
        figures(props.measurer,if(many)"+2" else "+1",o,11f*u,Color.White,pop(k))
    }
}

// ---- Sonne -----------------------------------------------------------------------------------

private fun DrawScope.sunrise(s:Shot,props:Props,u:Float) {
    val o=Offset(size.width*.5f,size.height*.5f)+depth(-.15f,s)
    val r=25f*u
    val lit=when(s.step) { 0->3f*(1f-soft(s.p,0f,.5f));4->3f;else->s.step-1+soft(s.p,.1f,.7f) }
    val wake=if(s.step==4)1f else lit/3f*.9f
    val level=if(s.step==4)pop(part(s.p,0f,.75f)).coerceIn(0f,1f) else if(s.step==0)1f-soft(s.p,0f,.35f) else 0f
    val tone=listOf(Subject.MARKETING,Subject.DATENANALYSE,Subject.ARBEITSPLATZ)
    val rx=listOf(31f*u,36.5f*u,42f*u)
    val at={ i:Int->
        val a=s.t*(.34f-.07f*i)+i*2.3f+.6f
        a to o+Offset(cos(a)*rx[i],sin(a)*rx[i]*.36f)+depth(.55f*sin(a),s)
    }
    fun ball(i:Int) {
        val (a,p)=at(i)
        val k=(lit-i).coerceIn(0f,1f)
        val size=(5.6f+1.1f*i)*u*(1f+.24f*sin(a))
        if(s.step==i+1)drawCircle(tone[i].color.copy(.6f*(1f-part(s.p,.3f,1f))),size*(1f+2f*part(s.p,.3f,1f)),p,style=Stroke(.8f*u))
        world(p,size,Stop.SMALL,tone[i].color,(o-p).let { d->d/d.getDistance().coerceAtLeast(1f) },i==2,s.t*.06f,i+1,k,s.t,props.vessels[i+1])
    }
    val tracks={ front:Boolean-> for(i in 0..2)drawArc(Color.White.copy(.15f),if(front)0f else 180f,180f,false,o-Offset(rx[i],rx[i]*.36f),Size(2*rx[i],.72f*rx[i]),style=Stroke(.45f*u)) }
    tracks(false)
    for(i in 0..2)if(sin(at(i).first)<0f)ball(i)
    sunny(o,r,HEART_ID,wake,level,s.t,props.works.run(s.t,pace(wake,level)),props.vessels[0],cog=.62f)
    tracks(true)
    for(i in 0..2)if(sin(at(i).first)>=0f)ball(i)
    if(s.step==4) { val k=part(s.p,.45f,1f);if(k<1f && k>0f)for(i in 0..2)drawCircle(spectrum[i*2].copy(.5f*(1f-k)),r*(1f+(1.2f+.35f*i)*k),o,style=Stroke(1.6f*u*(1f-k)+.5f)) }
}

// ---- Üben ------------------------------------------------------------------------------------

private fun DrawScope.practice(s:Shot,props:Props,u:Float) {
    galaxy(props.galaxy,props.pen,Offset(size.width*.52f,size.height*.40f)+depth(-.55f,s),min(48f*u,size.width*.5f),s.t*1.6f,Color.White)
    val base=Offset(size.width*.5f,size.height*.5f)
    val pile=base+Offset(29f*u,22f*u)+depth(.25f,s)
    val open=base+Offset(3f*u,-8f*u)+depth(.45f,s)
    // The pile of marked questions grows by one and is empty again when the show starts over.
    val old=if(s.step==0)1f-soft(s.p,0f,.3f) else 0f
    val leaves=if(s.step==2)soft(s.p,.1f,.75f) else 0f
    fun ribbon(o:Offset,h:Float,k:Float,alpha:Float=1f) {
        if(k<=0f)return
        val w=h*.17f
        val top=o+Offset(h*.14f,-h*.53f)
        val long=h*.36f*k
        drawPath(Path().apply { moveTo(top.x,top.y);lineTo(top.x+w,top.y);lineTo(top.x+w,top.y+long);lineTo(top.x+w/2,top.y+long-w*.45f*min(1f,k));lineTo(top.x,top.y+long);close() },Gold.copy(alpha))
    }
    for(i in 0..1)quizCard(pile+Offset(-2.2f*u*(1-i),-1.8f*u*(1-i)),25f*u,Subject.entries[i*5+3].color,G.MINUS,.9f,(i*2-1)*6f).also { ribbon(pile+Offset(-2.2f*u*(1-i),-1.8f*u*(1-i)),25f*u,1f,.9f) }
    if(old>0f) { quizCard(pile,25f*u,Subject.ARBEITSPLATZ.color,22,old,4f);ribbon(pile,25f*u,1f,old) }
    val come=if(s.step==0)pop(part(s.p,.2f,.9f)) else 1f
    val at=arc(open,pile,leaves,16f*u)
    val h=(39f-14f*leaves)*u*come.coerceAtLeast(.01f)
    val sway=3f*sin(s.t*.8f)*(1f-leaves)+4f*leaves
    quizCard(at,h,Subject.ARBEITSPLATZ.color,22,1f,sway)
    val drop=when(s.step) { 0->0f;1->pop(part(s.p,.25f,.95f));else->1f }
    withTransform({ rotate(sway,at) }) { ribbon(at,h,drop) }
    if(s.step==1) {
        // Where the finger comes down.
        val k=part(s.p,.05f,.6f)
        if(k<1f)drawCircle(Color.White.copy(.7f*(1f-k)),(2f+9f*k)*u,at+Offset(h*.22f,-h*.4f),style=Stroke(.9f*u))
    }
    val pose=props.poses[0].also { it.float(s.t);it.lookX=.7f;it.lookY=-.2f }
    if(s.step==2 && s.p>.6f)pose.cheer(s.t)
    crew(Pilot.LUNA,Offset(20f*u+(size.width-100f*u)*.2f,size.height-7f*u+2f*u*sin(s.t*.8f))+depth(.7f,s),30f*u,s.t,if(s.step==2 && s.p>.6f)Mood.HAPPY else Mood.CALM,pose,turn=-5f+4f*sin(s.t*.6f))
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
        Topic.PRACTICE->galaxy(props.galaxy,props.pen,o,48f*u,t,Color.White)
    }
}
