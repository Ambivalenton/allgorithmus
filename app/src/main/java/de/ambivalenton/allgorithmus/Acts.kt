package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * What the pilot does on the stage between two cards. Everyone walks, dances, sits down, kicks pebbles and dozes off;
 * besides that each has a number of their own that goes with who they are. The designs of the figures stay untouched:
 * acts only move them and add small props around them.
 */

/** A little story with a prop, drawn from [Actor.act]. */
internal enum class Act { NONE, CHASE, BEAT, GLIDE, READ, ROLL, HIDE, COIN, SNOOZE, PEBBLE, COMET, HUM, PAINT, JUGGLE }

// ---- Shared turns ---------------------------------------------------------------------------

internal suspend fun Actor.greet() {
    look(0f,0f)
    gesture=Gesture.WAVE;expression=Mood.HAPPY
    delay(1500)
    clear()
}
private suspend fun Actor.stroll(rnd:Random) {
    val target=-.105f+rnd.nextFloat()*.085f
    look(if(target>walk.value).7f else -.7f,0f,200)
    walkTo(target,radius,unit)
    look(0f,0f)
}
private suspend fun Actor.lookAround() {
    look(-1f,-.2f,320);delay(600)
    look(1f,-.3f,420);delay(700)
    look(0f,0f,300)
}
private suspend fun Actor.hops() { expression=Mood.HAPPY;jump(.8f);delay(140);jump(.55f);clear() }
private suspend fun Actor.stretch() { gesture=Gesture.STRETCH;eyesShut=true;gasp=true;delay(1200);clear() }
private suspend fun Actor.salute() {
    face(1f)
    expression=Mood.HAPPY;gesture=Gesture.SALUTE
    squash.animateTo(-.12f,tween(160));delay(900)
    squash.animateTo(0f,spring(.4f,400f))
    clear()
}
/** Sits down, dangles the feet and looks at the sky for a while. */
private suspend fun Actor.sitDown() {
    squash.animateTo(.4f,tween(160))
    coroutineScope { launch { sit.animateTo(1f,spring(.55f,300f)) };squash.animateTo(0f,spring(.4f,360f)) }
    expression=Mood.HAPPY
    look(-.5f,-.7f,500);delay(1400)
    look(.6f,-.6f,600);delay(1200)
    look(0f,0f)
    clear()
    sit.animateTo(0f,tween(200))
    jump(.35f)
}
private suspend fun Actor.dance() {
    gesture=Gesture.DANCE;expression=Mood.CHEER
    play(Act.HUM,3000)
    clear()
}
/** Around the own axis in the air, twice as quick as a look. */
private suspend fun Actor.twirl() {
    expression=Mood.DELIGHT;gesture=Gesture.FLAP
    val start=if(facing.value<0f)-1f else 1f
    coroutineScope {
        launch { jump(1f) }
        repeat(2) { facing.animateTo(-start,tween(170,easing=LinearEasing));facing.animateTo(start,tween(170,easing=LinearEasing)) }
    }
    clear()
}
/** A backflip, off the ground. */
private suspend fun Actor.flip() {
    expression=Mood.CHEER
    coroutineScope {
        launch { jump(1.7f) }
        delay(130)
        spin.snapTo(0f)
        spin.animateTo(-360f,tween(620,easing=FastOutSlowInEasing))
    }
    spin.snapTo(0f)
    clear()
}
/** Kicks a pebble that sails off slowly, as gravity is weak here. */
private suspend fun Actor.kick() {
    face(-1f)
    look(.3f,1f,200);delay(250)
    play(Act.PEBBLE,1900) {
        squash.animateTo(.25f,tween(120));squash.animateTo(0f,spring(.4f,500f))
        expression=Mood.DELIGHT
        look(.8f,-.6f,900)
    }
    look(0f,0f)
    clear()
}
/** Nods off standing up, wakes with a start. */
private suspend fun Actor.snooze(floating:Boolean) {
    face(1f)
    eyesShut=true
    if(!floating)squash.animateTo(.18f,tween(700))
    play(Act.SNOOZE,3400)
    eyesShut=false
    if(floating) { gasp=true;delay(400) } else jump(.4f,true)
    lookAround()
    clear()
}
/** A shooting star crosses the sky, the eyes follow it. */
private suspend fun Actor.wish() {
    look(-1f,-1f,250)
    play(Act.COMET,1500) { gasp=true;look(1f,-.8f,1100) }
    gasp=false
    eyesShut=true;expression=Mood.HAPPY
    delay(700)
    clear();look(0f,0f)
}
/** Walks backwards while looking ahead. */
private suspend fun Actor.moonwalk() {
    val target=if(walk.value<-.065f)0f else -.13f
    face(if(target>walk.value)-1f else 1f)
    expression=Mood.DELIGHT
    walk.animateTo(target,tween(1700,easing=LinearEasing))
    clear()
}
/** Goes over to the rocket and gives it a friendly pat. */
private suspend fun Actor.patRocket() {
    walkTo(.02f,radius,unit)
    face(1f)
    look(.9f,-.1f)
    gesture=Gesture.TOSS
    repeat(2) { nudge.snapTo(1f);nudge.animateTo(0f,tween(420));delay(80) }
    gesture=Gesture.NONE;expression=Mood.HAPPY
    delay(700)
    clear();look(0f,0f)
    walkTo(-.07f,radius,unit)
}
/** Paints a rainbow over the own head and is proud of it. That is the job, after all. */
private suspend fun Actor.paintSky() {
    face(1f)
    gesture=Gesture.TOSS
    play(Act.PAINT,4000) { look(-1f,-.6f,250);look(0f,-1f,900);look(1f,-.6f,900);expression=Mood.DELIGHT;look(0f,-.9f,500) }
    clear();look(0f,0f)
}
/** Keeps three drops of colour in the air. */
private suspend fun Actor.juggle() {
    face(1f)
    gesture=Gesture.CHEER;expression=Mood.HAPPY
    play(Act.JUGGLE,4200) { repeat(4) { look(-.6f,-1f,420);look(.6f,-1f,420) } }
    clear();look(0f,0f)
}
private suspend fun Actor.swim() { gesture=Gesture.SWIM;expression=Mood.HAPPY;delay(2600);clear() }
private suspend fun Actor.facepalm() { gesture=Gesture.FACEPALM;look(0f,.8f);delay(1900);clear();look(0f,0f) }

// ---- Each pilot's own number ----------------------------------------------------------------

internal suspend fun Actor.signature(pilot:Pilot,floating:Boolean) {
    when(pilot) {
        // The cat chases a point of light until it catches it.
        Pilot.LUNA->{
            face(1f)
            play(Act.CHASE,3400) {
                expression=null
                repeat(3) { look(if(it%2==0).9f else -.9f,-.7f,420);delay(380) }
                look(0f,-1f,200)
                if(!floating)jump(1.3f) else delay(500)
                expression=Mood.DELIGHT
            }
            delay(300)
        }
        Pilot.BIT->{ face(1f);gesture=Gesture.BEAT;expression=Mood.HAPPY;play(Act.BEAT,4200) }
        // The ray spreads its wings and glides.
        Pilot.VEGA->{
            gesture=Gesture.FLAP;expression=Mood.HAPPY
            play(Act.GLIDE,3600) {
                if(!floating) {
                    rise.animateTo(.42f,tween(900,easing=FastOutSlowInEasing))
                    walk.animateTo(if(walk.value<-.065f)0f else -.13f,tween(1700,easing=FastOutSlowInEasing))
                    rise.animateTo(0f,tween(800,easing=FastOutSlowInEasing))
                    squash.snapTo(.35f);squash.animateTo(0f,spring(.35f,400f))
                }
            }
        }
        Pilot.NOVA->{
            face(1f)
            gesture=Gesture.HOLD
            play(Act.READ,4600) {
                repeat(4) { look(-.7f,.9f,200);look(.7f,.9f,850) }
                expression=Mood.DELIGHT
            }
            look(0f,0f)
        }
        // Tardigrades curl up when it gets serious, and roll.
        Pilot.KERNEL->{
            face(1f)
            gesture=Gesture.TUCK;eyesShut=true
            squash.animateTo(.5f,tween(200))
            squash.snapTo(0f)
            play(Act.ROLL,2700) {
                if(floating)spin.animateTo(720f,tween(2600,easing=FastOutSlowInEasing)) else {
                    val home=walk.value
                    val away=if(home<-.065f)0f else -.13f
                    // One turn per circumference, so the ball never slides.
                    val turn=Math.toDegrees(((away-home)*radius/(unit*.36f)).toDouble()).toFloat()
                    coroutineScope { launch { spin.animateTo(turn,tween(1250,easing=FastOutSlowInEasing)) };walk.animateTo(away,tween(1250,easing=FastOutSlowInEasing)) }
                    coroutineScope { launch { spin.animateTo(0f,tween(1250,easing=FastOutSlowInEasing)) };walk.animateTo(home,tween(1250,easing=FastOutSlowInEasing)) }
                }
            }
            spin.snapTo(0f)
            eyesShut=false;gesture=Gesture.CHEER;expression=Mood.CHEER
            delay(800)
        }
        // The chameleon blends in and is quite pleased about it.
        Pilot.PIXEL->{
            look(-1f,0f);look(1f,0f,400);look(0f,0f)
            play(Act.HIDE,3200) {
                fade.animateTo(1f,tween(800));delay(1300)
                expression=Mood.DELIGHT
                fade.animateTo(0f,spring(.6f,160f))
            }
            delay(500)
        }
        Pilot.OTTA->{
            face(1f)
            gesture=Gesture.TOSS
            repeat(2) { play(Act.COIN,1350) { look(.6f,-1f,480);look(.6f,.5f,560) } }
            expression=Mood.DELIGHT
            delay(700);look(0f,0f)
        }
    }
    clear()
}

// ---- Choosing the next turn -----------------------------------------------------------------

/** One idle turn: a pilot's own number now and then, otherwise one that was not seen lately. */
internal suspend fun Actor.idle(rnd:Random,floating:Boolean,pilot:Pilot) {
    val own=0
    val pool=if(floating)listOf(own,1,2,3,4,5,6,7,8,17,18) else listOf(own,1,2,10,10,3,5,7,8,9,11,12,13,14,15,16,17,17,18,18)
    val turn=pool.filter { it !in recent }.random(rnd)
    recent.addLast(turn)
    while(recent.size>(if(floating)4 else 6))recent.removeFirst()
    when(turn) {
        own->signature(pilot,floating)
        1->lookAround()
        2->greet()
        3->stretch()
        4->{ expression=Mood.DELIGHT;somersault();clear() }
        5->{ gesture=Gesture.POINT;look(-1f,.6f);delay(1300);clear();look(0f,0f) }
        6->swim()
        7->wish()
        8->snooze(floating)
        9->sitDown()
        10->stroll(rnd)
        11->hops()
        12->dance()
        13->twirl()
        14->kick()
        17->paintSky()
        18->juggle()
        15->if(rnd.nextBoolean())moonwalk() else patRocket()
        else->salute()
    }
}

/** The answer to an answer. [turn] picks the variant, so two in a row never look the same. */
internal suspend fun Actor.react(mood:Mood,floating:Boolean,pilot:Pilot,turn:Int) {
    when(mood) {
        Mood.HAPPY,Mood.CHEER,Mood.DELIGHT->{
            look(0f,-.4f)
            if(floating)when(turn%3) {
                0->{ gesture=Gesture.CHEER;somersault() }
                1->swim()
                else->{ gesture=Gesture.CHEER;delay(700);somersault() }
            } else when(turn%4) {
                0->{ gesture=Gesture.CHEER;jump(1.2f,true);delay(90);jump(.8f) }
                1->flip()
                2->twirl()
                else->dance()
            }
            gesture=Gesture.CHEER
            delay(800)
        }
        Mood.SAD,Mood.WORRY->if(!floating && turn%2==0) {
            look(0f,1f,300)
            sit.animateTo(1f,spring(.6f,240f))
            gesture=Gesture.SLUMP
            delay(2100)
            gesture=Gesture.NONE
            sit.animateTo(0f,tween(260))
        } else {
            gesture=Gesture.SLUMP
            look(0f,1f,420)
            squash.animateTo(.28f,tween(380));delay(2100)
            squash.animateTo(0f,spring(.6f,300f))
        }
        Mood.FRUSTRATED->if(turn%2==0)facepalm() else {
            gesture=Gesture.SHRUG
            if(!floating)jump(.35f)
            look(-.8f,.3f,160);look(.8f,.3f,200);look(-.5f,.3f,200);look(0f,.4f,200)
            delay(1500)
        }
        Mood.FOCUS->{ gesture=Gesture.THINK;look(.6f,-.6f);delay(2400) }
        Mood.CALM->Unit
    }
    clear()
    look(0f,0f)
}

/** Tapped: every tap gets another answer, the fourth one the pilot's own number. */
internal suspend fun Actor.poke(floating:Boolean,pilot:Pilot) {
    val n=taps++%4
    expression=Mood.DELIGHT
    when {
        n==3->signature(pilot,floating)
        floating->if(n==1)swim() else somersault()
        n==0->jump(1.15f,true)
        n==1->twirl()
        else->flip()
    }
    clear()
}

// ---- Props ----------------------------------------------------------------------------------

private fun round(w:Float)=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round)
/** Fades a prop in at the start of its story and out at the end. */
private fun ends(p:Float,edge:Float=.1f)=(minOf(p,1f-p)/edge).coerceIn(0f,1f)

/** Props behind the figure, in its 100-unit box. */
internal fun DrawScope.actBehind(a:Actor,t:Float) {
    val p=a.act.value
    when(a.scene) {
        Act.GLIDE->for(i in 0 until 5) {
            val q=(p*3f+i*.2f)%1f
            star(Offset(50f+22f*sin(i*2.1f),92f+34f*q),4.6f*(1f-q)*ends(p),artHoney)
        }
        Act.HIDE->for(i in 0 until 6) {
            val q=(t*.5f+i/6f)%1f
            val ang=i*1.05f+t*.4f
            drawCircle(listOf(artSky,artHoney,artRose)[i%3].copy(.8f*ends(p)*(1f-q)),2.4f,Offset(50f+cos(ang)*(36f+16f*q),50f+sin(ang)*(36f+16f*q)))
        }
        else->Unit
    }
}

/** A raised hand hides behind the helmet; saluting and covering the eyes need it in front. */
internal fun DrawScope.handInFront(a:Actor,t:Float) {
    val (to,w)=when(a.gesture) {
        Gesture.SALUTE->Offset(75f,37f) to 10f
        Gesture.FACEPALM->Offset(56f+1.6f*sin(t*5f),45f) to 13f
        else->return
    }
    val from=Offset(73f,66f)
    val elbow=Offset(88f,58f)
    val arm=Path().apply { moveTo(from.x,from.y);quadraticTo(elbow.x,elbow.y,to.x,to.y) }
    drawPath(arm,artInk.copy(.22f),style=round(w+2.4f))
    drawPath(arm,artMilk,style=round(w))
}

/** Props in front of the figure, in its 100-unit box. */
internal fun DrawScope.actFront(a:Actor,pilot:Pilot,t:Float) {
    val p=a.act.value
    when(a.scene) {
        Act.CHASE->{
            // The light swings above her head until she jumps for it; then it bursts.
            if(p<.78f) {
                val o=Offset(50f+44f*sin(p*13f),6f+9f*cos(p*19f))
                drawCircle(Brush.radialGradient(listOf(artHoney.copy(.6f),Color.Transparent),o,15f),15f,o)
                star(o,7f+1.4f*sin(t*9f),artHoney)
            } else {
                val q=(p-.78f)/.22f
                for(i in 0 until 8)star(Offset(50f,8f)+Offset(cos(i*.785f),sin(i*.785f))*(8f+30f*q),5f*(1f-q),if(i%2==0)artHoney else artMilk)
            }
        }
        Act.BEAT->{
            // Four bars over the antenna, one jump per beat, and notes that drift off.
            for(i in 0 until 4) {
                val v=abs(sin((t*3.2f).toInt()*1.9f+i*1.3f))
                drawRoundRect(listOf(artSea,artHoney,artRose,artSky)[i],Offset(33f+9f*i,-2f-20f*v),Size(6.4f,4f+20f*v),CornerRadius(2f),alpha=ends(p))
            }
            notes(p,2,artSea)
        }
        Act.HUM->notes(p,3,pilotTint[pilot.ordinal])
        Act.READ->{
            val e=ends(p,.07f)
            scale(e,e,Offset(50f,80f)) {
                for(s in listOf(1f,-1f))drawPath(Path().apply {
                    moveTo(50f,72f);quadraticTo(50f+s*13f,65f,50f+s*25f,70f);lineTo(50f+s*25f,90f);quadraticTo(50f+s*13f,85f,50f,92f);close()
                },if(s>0)artSky else lerp(artSky,artInk,.15f))
                for(s in listOf(1f,-1f))drawPath(Path().apply {
                    moveTo(50f,71f);quadraticTo(50f+s*12f,64f,50f+s*22.5f,68f);lineTo(50f+s*22.5f,86f);quadraticTo(50f+s*12f,82f,50f,89f);close()
                },artMilk)
                for(k in 0..2)for(s in listOf(1f,-1f))drawLine(artInk.copy(.35f),Offset(50f+s*5f,75f+4f*k),Offset(50f+s*18f,71.6f+4f*k),1.1f,StrokeCap.Round)
                // A page turns now and then.
                val q=(p*4f)%1f
                if(q>.72f) {
                    val s=cos((q-.72f)/.28f*PI.toFloat())
                    drawPath(Path().apply { moveTo(50f,71f);quadraticTo(50f+s*12f,60f,50f+s*22f,63f);lineTo(50f+s*22f,81f);quadraticTo(50f+s*12f,78f,50f,89f);close() },Color.White)
                }
            }
        }
        Act.COIN->{
            val q=((p-.1f)/.78f).coerceIn(0f,1f)
            val o=Offset(86f-6f*sin(q*PI.toFloat()),66f-84f*4f*q*(1f-q))
            val flat=abs(cos(q*PI.toFloat()*5f)).coerceAtLeast(.12f)
            scale(1f,flat,o) {
                drawCircle(artHoney,8f,o);drawCircle(Color(0xff9b671c),6.7f,o,style=Stroke(1.2f));star(o,4.2f,artMilk)
            }
        }
        Act.PAINT->{
            // The arc grows with the stroke, shimmers for a moment and runs off in drops.
            val drawn=(p/.55f).coerceIn(0f,1f)
            val gone=((p-.80f)/.20f).coerceIn(0f,1f)
            for((i,c) in colourBox.withIndex()) {
                val r=66f-4.6f*i
                val sway=1f+.02f*sin(t*5f+i)*(if(drawn>=1f)1f else 0f)
                drawArc(c.copy(.95f*(1f-gone)),180f,180f*drawn,false,Offset(50f-r*sway,40f-r*sway),Size(2*r*sway,2*r*sway),style=Stroke(4.8f,cap=StrokeCap.Butt))
            }
            if(drawn<1f) {
                val a=PI.toFloat()*(1f+drawn)
                val tip=Offset(50f+cos(a)*57f,40f+sin(a)*57f)
                rotate(Math.toDegrees(a.toDouble()).toFloat()+90f,tip) {
                    drawLine(Color(0xffb9743c),tip+Offset(6f,0f),tip+Offset(34f,9f),4f,StrokeCap.Round)
                    drawLine(artMilk,tip+Offset(4f,0f),tip+Offset(10f,2f),7f,StrokeCap.Round)
                    drawCircle(colourBox[(p*22f).toInt()%colourBox.size],6.5f,tip)
                }
            } else for(i in 0 until 5) {
                val q=(p*2.6f+i*.2f)%1f
                star(Offset(50f+cos(PI.toFloat()*(1.1f+.2f*i))*70f,40f+sin(PI.toFloat()*(1.1f+.2f*i))*70f),5f*sin(q*PI.toFloat())*(1f-gone),Color.White)
            }
        }
        Act.JUGGLE->for(i in 0 until 3) {
            val q=(p*5f+i/3f)%1f
            val cross=if(((p*5f+i/3f).toInt()+i)%2==0)1f else -1f
            val o=Offset(50f+cross*(34f-68f*q),30f-58f*4f*q*(1f-q)*.55f)
            val e=ends(p,.08f)
            val c=colourBox[(i*2+(p*5f+i/3f).toInt())%colourBox.size]
            drawCircle(c,6.4f*e,o);drawCircle(Color.White.copy(.85f),1.9f*e,o-Offset(2f,2.3f)*e)
        }
        Act.SNOOZE->for(i in 0 until 3) {
            val q=(p*1.8f+i/3f)%1f
            val s=3f+5f*q
            val o=Offset(78f+17f*q+3f*sin(q*7f),14f-32f*q)
            drawPath(Path().apply { moveTo(o.x-s*.6f,o.y-s*.6f);lineTo(o.x+s*.6f,o.y-s*.6f);lineTo(o.x-s*.6f,o.y+s*.6f);lineTo(o.x+s*.6f,o.y+s*.6f) },
                artMilk.copy(ends(q,.25f)*ends(p)),style=round(1.8f))
        }
        else->Unit
    }
}

/** The colours the crew carries along. */
private val colourBox=listOf(Color(0xffff5d7a),Color(0xffff9f43),Color(0xffffd84d),Color(0xff4fe39a),Color(0xff45b8ff),Color(0xffa07bff))
private fun DrawScope.notes(p:Float,n:Int,tint:Color) {
    for(i in 0 until n) {
        val q=(p*2.2f+i/n.toFloat())%1f
        val side=if(i%2==0)1f else -1f
        val o=Offset(50f+side*(44f+9f*sin(q*6f)),44f-44f*q)
        val c=lerp(tint,Color.White,.25f).copy(ends(q,.2f)*ends(p))
        rotate(12f*sin(q*8f),o) {
            drawOval(c,o-Offset(4f,2.6f),Size(8f,5.4f))
            drawLine(c,o+Offset(3.2f,0f),o+Offset(3.2f,-14f),1.7f,StrokeCap.Round)
            drawLine(c,o+Offset(3.2f,-14f),o+Offset(9f,-10.5f),2.2f,StrokeCap.Round)
        }
    }
}

/** Props in the landscape: a pebble on its long way and a shooting star. [feet] is where the pilot stands. */
internal fun DrawScope.groundProp(a:Actor,feet:Offset,figure:Float,t:Float) {
    val p=a.act.value
    when(a.scene) {
        Act.PEBBLE->{
            val q=((p-.08f)/.92f).coerceIn(0f,1f)
            val o=feet+Offset(-figure*(.42f+1.15f*q),-figure*(.05f+2.2f*q*(1f-q)*1.1f)+figure*.12f*q)
            val r=figure*.052f
            rotate(-500f*q,o) {
                drawCircle(Color(0xffa9a3c4).copy(ends(1f-q,.2f).coerceAtLeast(if(q<.5f)1f else 0f)),r,o)
                drawCircle(Color(0xff6f6990).copy(if(q<.8f).8f else (1f-q)*4f),r*.36f,o+Offset(r*.3f,-r*.2f))
            }
        }
        Act.COMET->comet(p)
        else->Unit
    }
}
internal fun DrawScope.comet(p:Float) {
    val o=Offset(size.width*(.52f+.6f*p),size.height*(.03f+.2f*p))
    val tail=Offset(-size.width*.16f,-size.height*.055f)*ends(p,.25f)
    drawLine(Brush.linearGradient(listOf(Color.Transparent,Color.White.copy(.9f)),o+tail,o),o+tail,o,2.2f*density,StrokeCap.Round)
    star(o,5.5f*density*ends(p,.15f),Color.White)
}
