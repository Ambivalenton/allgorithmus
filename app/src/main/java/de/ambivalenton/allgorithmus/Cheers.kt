package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

/*
 * Small celebrations and moving details. Each plays once and never covers a button for long, and none of them runs
 * with reduced motion.
 */

/**
 * A right answer in the quiz. The cheer changes from question to question: stars burst, bubbles rise or the rocket
 * of the round races past. Every fifth right answer in a row brings the rocket and the stars together.
 */
@Composable internal fun Cheer(variant:Int,run:Int,pilot:Pilot,modifier:Modifier=Modifier) {
    if(LocalCalm.current)return
    val big=run>0 && run%5==0
    if(big || variant.mod(3)==0)Constellation(variant,modifier)
    if(big || variant.mod(3)==1)Flyby(variant,pilot,modifier)
    if(!big && variant.mod(3)==2)Fizz(variant,modifier)
}

/** The rocket crosses the screen on a looping path and leaves a trail of dust. */
@Composable private fun Flyby(seed:Int,pilot:Pilot,modifier:Modifier) {
    val time=remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) { time.animateTo(1f,tween(1500,easing=CubicBezierEasing(.3f,.1f,.6f,.95f))) }
    val colors=palette
    val left=seed%2==0
    Canvas(modifier.clearAndSetSemantics {}) {
        val t=time.value
        if(t>=1f)return@Canvas
        fun at(u:Float):Offset {
            // A straight climb with one loop in the middle.
            val x=-.12f+1.24f*u
            val loop=((u-.32f)/.3f).coerceIn(0f,1f)
            val turn=loop*2*PI.toFloat()
            val o=Offset(size.width*x-sin(turn)*46.dp.toPx(),size.height*(.62f-.34f*u)-(1-cos(turn))*46.dp.toPx())
            return if(left)o else Offset(size.width-o.x,o.y)
        }
        for(i in 1..16) {
            val u=t-i*.016f
            if(u<=0f)break
            val fade=(1f-i/17f)*(1f-t).coerceAtMost(.3f)/.3f
            star(at(u)+Offset(0f,sin(i*2.1f)*3.dp.toPx()),(5.5f-.25f*i).dp.toPx(),colors[i%6].copy(.75f*fade))
        }
        val o=at(t)
        val next=at(t+.006f)
        rocket(o,atan2(next.y-o.y,next.x-o.x),t*6f,1.25f,1f,pilot)
    }
}

/** Coloured bubbles rise from below, wobble and burst into a ring. */
@Composable private fun Fizz(seed:Int,modifier:Modifier) {
    val time=remember(seed) { Animatable(0f) }
    LaunchedEffect(seed) { time.animateTo(1f,tween(1300,easing=LinearEasing)) }
    val colors=palette
    val drops=remember(seed) { Random(seed).let { r->List(18) { List(4) { r.nextFloat() } } } }
    Canvas(modifier.clearAndSetSemantics {}) {
        val t=time.value
        if(t>=1f)return@Canvas
        for((i,d) in drops.withIndex()) {
            val u=((t-d[0]*.25f)/.75f).coerceIn(0f,1f)
            if(u<=0f || u>=1f)continue
            val o=Offset(size.width*(.06f+.88f*d[1])+sin(u*9f+d[2]*6f)*7.dp.toPx(),size.height*(1.02f-(.35f+.5f*d[2])*(1-(1-u)*(1-u))))
            val r=(4f+9f*d[3]).dp.toPx()
            val c=colors[i%6]
            if(u<.82f) {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(.5f),c.copy(.42f),c.copy(.12f)),o-Offset(r*.35f,r*.4f),r*1.5f),r*min(1f,u*6f),o)
                drawCircle(c.copy(.8f),r*min(1f,u*6f),o,style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            } else {
                val b=(u-.82f)/.18f
                for(k in 0 until 6)drawCircle(c.copy(1f-b),(1.7f*(1f-b)+.3f).dp.toPx(),o+Offset(cos(k*1.047f),sin(k*1.047f))*(r*(1f+1.1f*b)))
            }
        }
    }
}

/** A rocket takes off over the whole screen, for example when an exam paper is handed in. */
@Composable internal fun Liftoff(pilot:Pilot,done:()->Unit) {
    val time=remember { Animatable(0f) }
    val sound=LocalSound.current
    LaunchedEffect(Unit) {
        sound.cue(Cue.START)
        time.animateTo(1f,tween(1350,easing=CubicBezierEasing(.55f,.05f,.75f,.5f)))
        done()
    }
    val smoke=remember { Random(4).let { r->List(54) { List(3) { r.nextFloat() } } } }
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val t=time.value
        val x=size.width/2+sin(t*5f)*10.dp.toPx()
        val y=size.height*(1.08f-1.3f*t)
        for((i,s) in smoke.withIndex()) {
            // Every puff stays where the engine left it, grows and thins out.
            val born=i/54f*.85f
            val age=t-born
            if(age<=0f)continue
            val at=Offset(size.width/2+sin(born*5f)*10.dp.toPx()+(s[0]-.5f)*(30f+190f*age).dp.toPx(),size.height*(1.13f-1.3f*born)+age*60.dp.toPx())
            val r=(12f+84f*age*(.6f+s[2])).dp.toPx()
            val c=lerp(artMilk,if(i%3==0)artHoney else artIris,.4f*s[1]).copy((.5f*(1f-age*1.35f)).coerceAtLeast(0f))
            drawCircle(Brush.radialGradient(listOf(c,c.copy(c.alpha*.55f),Color.Transparent),at,r),r,at)
        }
        rocket(Offset(x,y),-PI.toFloat()/2+cos(t*5f)*.08f,t*9f,4.2f,1f,pilot)
    }
}

/** Waiting: a small rocket circles its planet, passing in front of it and behind it. */
@Composable internal fun Orbiting(modifier:Modifier=Modifier) {
    val clock=LocalNebula.current
    Canvas(modifier.size(120.dp).semantics { contentDescription="Lädt" }) {
        val a=clock.value*2.4f
        val o=center+Offset(cos(a)*size.width*.44f,sin(a)*size.height*.15f)
        val heading=atan2(cos(a)*.15f,-sin(a)*.44f)
        val near=sin(a)>0f
        if(!near)rocket(o,heading,clock.value,.85f)
        world(center,size.minDimension*.2f,4)
        if(near)rocket(o,heading,clock.value,1.1f)
    }
}

/** A switch as a drop in a groove: it stretches while it changes sides, pushes the groove out where it lands and glows when it is on. */
@Composable internal fun DropSwitch(on:Boolean,label:String,modifier:Modifier=Modifier,change:(Boolean)->Unit) {
    val body=rememberFlow({ if(on)1f else 0f },{ false })
    val pen=remember { FlowPen(72) }
    val lit=Sea
    val rest=Haze
    val groove=Haze.copy(.18f)
    Canvas(modifier.size(54.dp,32.dp).toggleable(on,remember { MutableInteractionSource() },null,role=Role.Switch,onValueChange=change)
        .semantics { contentDescription=label }) { drop(body,pen,lit,rest,groove) }
}
private fun DrawScope.drop(body:Flow,pen:FlowPen,lit:Color,rest:Color,groove:Color) {
    val r=size.height/2
    val k=body.place.coerceIn(0f,1f)
    val span=size.width-2*r
    val over=giveIn(body.place-k,-.12f,.12f)*span
    val pressed=giveIn(body.squash,-.24f,.2f)
    val w=2*r*.7f*(1f+pressed)+abs(body.lead)*span*.9f
    val h=2*r*.7f/(1f+.34f*abs(body.lead)+.8f*pressed)
    val x=(r+span*k).coerceIn(r*.3f+w/2,(size.width-r*.3f-w/2).coerceAtLeast(r*.3f+w/2))+over
    outline(pen.shell,pen.points,size,r,0f,0f,0) { swell(it,size,x,2*r,giveIn(body.bulge,-.35f,1.2f)*3.dp.toPx(),over) }
    drawPath(pen.shell,lerp(groove,lit.copy(.34f),k))
    drawPath(pen.shell,lerp(rest.copy(.35f),lit.copy(.7f),k),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
    val tone=lerp(rest,lit,k)
    inset(x-w/2,r-h/2,size.width-x-w/2,r-h/2) {
        outline(pen.drop,pen.points,size,size.minDimension/2,0f,0f,0) { trail(it,size,body.lead) }
        drawPath(pen.drop,Brush.verticalGradient(listOf(lerp(tone,Color.White,.45f),tone)))
        drawCircle(Color.White.copy(.5f),h*.11f,Offset(w/2-h*.16f,h*.32f))
    }
}
