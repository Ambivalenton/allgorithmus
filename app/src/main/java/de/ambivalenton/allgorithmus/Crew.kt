package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What a power looks like around its pilot right now: how much of it there is and whether it works at this moment. */
internal class Aura(val count:Int=0,val on:Boolean=false,val glyphs:List<Int> = emptyList())

@Composable internal fun rememberAura(v:Voyage,f:Fight):Aura=remember(v.pilot,v.forgives,v.tools,f.onBeat,v.stakeOn(f)) {
    when(v.pilot) {
        Pilot.LUNA->Aura(if(v.forgives)1 else 0)
        Pilot.BIT->Aura(on=f.onBeat)
        Pilot.VEGA->Aura(on=f.swaps>0)
        Pilot.NOVA->Aura(3)
        Pilot.KERNEL->Aura(glyphs=v.tools.map { it.glyph })
        Pilot.PIXEL->Aura(2)
        Pilot.OTTA->Aura(v.stakeOn(f))
    }
}

/** Places [n] things on a tilted ring around the figure's middle; only the half behind or in front of it is drawn. */
private inline fun orbit(n:Int,t:Float,front:Boolean,rx:Float,ry:Float,draw:(Int,Offset,Float)->Unit) {
    for(i in 0 until n) {
        val a=t+i*2*PI.toFloat()/n
        val depth=sin(a)
        if(depth>=0==front)draw(i,Offset(50f+rx*cos(a),56f+ry*depth),.8f+.2f*depth)
    }
}

/** The power in the 100-unit box of the figure, once behind it and once in [front] of it. */
internal fun DrawScope.power(pilot:Pilot,aura:Aura,t:Float,front:Boolean) {
    val tint=pilotTint[pilot.ordinal]
    when(pilot) {
        // The paw is there as long as a mistake is free in this system.
        Pilot.LUNA->orbit(aura.count,t*.55f,front,63f,17f) { _,at,k->
            drawCircle(tint.copy(.3f*k),12f*k,at)
            val u=.72f*k
            withTransform({ translate(at.x-12*u,at.y-13*u);scale(u,u,Offset.Zero) }) { paw(lerp(tint,Color.White,.55f)) }
        }
        // When the next right answer counts double, rings leave Bit like from a loudspeaker; before that there is one quiet ring.
        Pilot.BIT->if(!front) {
            if(aura.on)for(i in 0..1) {
                val p=(t*1.1f+i*.5f)%1f
                drawCircle(tint.copy(.75f*(1f-p)),44f+30f*p,Offset(50f,54f),style=Stroke(3.6f*(1f-p)+.6f))
            } else drawCircle(tint.copy(.16f),48f,Offset(50f,54f),style=Stroke(1f))
        }
        // The current that carries unloved questions away.
        Pilot.VEGA->if(!front)for(i in 0..2) {
            val y=34f+20f*i
            val path=Path()
            for(k in 0..20) {
                val x=-32f+8.2f*k
                val at=y+5f*sin(k*.55f-t*(2.2f+.3f*i)+i*1.9f)
                if(k==0)path.moveTo(x,at) else path.lineTo(x,at)
            }
            val a=if(aura.on).95f else .3f
            drawPath(path,Brush.horizontalGradient(listOf(Color.Transparent,artSky.copy(a),artSea.copy(a),Color.Transparent),-32f,132f),
                style=Stroke(if(aura.on)4.6f else 2.4f,cap=StrokeCap.Round))
        }
        // Written pages: what is typed counts double.
        Pilot.NOVA->orbit(aura.count,t*.4f,front,62f,20f) { i,at,k->
            rotate(14f*sin(t*1.3f+i*2f),at) {
                val w=15f*k
                val h=19f*k
                drawRoundRect(Color(0xfff6f1e4),at-Offset(w/2,h/2),Size(w,h),CornerRadius(1.6f))
                for(l in 0..2)drawLine(tint.copy(.9f),at+Offset(-w*.3f,h*(-.22f+.22f*l)),at+Offset(w*(if(l==2).08f else .3f),h*(-.22f+.22f*l)),1.1f,StrokeCap.Round)
            }
        }
        Pilot.KERNEL->orbit(aura.glyphs.size,t*.5f,front,62f,19f) { i,at,k->
            drawCircle(Color(0xff141a2c).copy(.82f),12f*k,at)
            drawCircle(tint.copy(.9f),12f*k,at,style=Stroke(1.2f))
            val s=.7f*k
            withTransform({ translate(at.x-12*s,at.y-12*s);scale(s,s,Offset.Zero) }) { emblem(aura.glyphs[i],Color.White) }
        }
        // Two wrong answers that blend into the background and come back, one after the other.
        Pilot.PIXEL->orbit(aura.count,t*.35f,front,64f,18f) { i,at,k->
            val a=(.55f+.75f*sin(t*1.1f+i*PI.toFloat())).coerceIn(.1f,1f)
            val w=27f*k
            val h=15f*k
            drawRoundRect(Color(0xff141a2c).copy(.85f*a),at-Offset(w/2,h/2),Size(w,h),CornerRadius(h/2.6f))
            drawRoundRect(tint.copy(a),at-Offset(w/2,h/2),Size(w,h),CornerRadius(h/2.6f),Stroke(1.3f))
            val c=3.4f*k
            for(d in listOf(-1f,1f))drawLine(artRose.copy(a),at-Offset(c,c*d),at+Offset(c,c*d),2.2f,StrokeCap.Round)
        }
        // The bet lies in the air until the answer is in.
        Pilot.OTTA->if(front)for(i in 0 until aura.count) {
            val at=Offset(50f+(i-(aura.count-1)/2f)*21f,-15f+3.5f*sin(t*2.4f+i*1.1f))
            val turn=.45f+.55f*cos(t*1.7f+i).let { it*it }
            drawOval(Color(0xffb97a12),at-Offset(8.5f*turn,8.5f),Size(17f*turn,17f))
            drawOval(artHoney,at-Offset(7.2f*turn,7.2f),Size(14.4f*turn,14.4f))
            drawOval(Color.White.copy(.55f),at-Offset(4.6f*turn,5f),Size(4.2f*turn,5.5f))
        }
    }
}

private val toes=listOf(Offset(2.5f,7.7f),Offset(7.1f,3.1f),Offset(12.7f,3.1f),Offset(17.3f,7.7f))
/** The paw in its 24-unit box. */
internal fun DrawScope.paw(color:Color) {
    drawOval(color,Offset(6.4f,11.6f),Size(11.2f,9.4f))
    for(at in toes)drawOval(color,at,Size(4.2f,5.4f))
}
/** A paw: Luna's sign for a life. */
@Composable private fun Paw(color:Color,modifier:Modifier) {
    Canvas(modifier) { scale(size.minDimension/24,Offset.Zero) { paw(color) } }
}
/** Small, large, small, large: the bar whose turn it is stands out. */
@Composable private fun Beat(color:Color,on:Boolean,modifier:Modifier) {
    Canvas(modifier) {
        val u=size.minDimension/24
        for(i in 0..3) {
            val h=if(i%2==1)18f else 8f
            val a=if((i%2==1)==on)1f else .4f
            drawLine(color.copy(a),Offset((3.6f+5.6f*i)*u,(12-h/2)*u),Offset((3.6f+5.6f*i)*u,(12+h/2)*u),3*u,StrokeCap.Round)
        }
    }
}

/**
 * The power of the pilot as a badge beside the modules. A tap says in plain words what the next answer gets from it.
 * Kernel's tools lie on their shelf, Vega's swaps on the key below and Otta's bet is a key itself, so they need none.
 */
@Composable internal fun CrewBadge(v:Voyage,f:Fight) {
    val state=when(v.pilot) {
        Pilot.LUNA->"${v.paws}"
        Pilot.BIT->if(f.onBeat)"×2" else "×1"
        Pilot.NOVA->"×2"
        Pilot.PIXEL->"50:50"
        else->return
    }
    // Without the paw of this system the badge steps back.
    val asleep=v.pilot==Pilot.LUNA && !v.forgives || v.pilot==Pilot.BIT && !f.onBeat
    val news=when(v.pilot) {
        Pilot.LUNA->if(v.forgives)"Dein nächster Fehler ist egal." else if(v.paws>0)"Im nächsten System ist wieder ein Fehler egal." else "Alle neun Leben sind verbraucht."
        Pilot.BIT->if(f.onBeat)"Die nächste richtige Antwort zählt doppelt." else "Nach der nächsten richtigen Antwort zählt eine doppelt."
        Pilot.NOVA->"Selbst getippt zählt doppelt."
        else->"Zwei falsche Antworten verschwinden."
    }
    val rule=when(v.pilot) {
        Pilot.LUNA->if(v.paws>0)"Noch "+counted(v.paws,"Leben","Leben")+", höchstens eins pro System." else "Ab jetzt zählt jeder Fehler."
        Pilot.BIT->"Spiel dann deine beste Karte. Ein Fehler ändert nichts daran."
        Pilot.NOVA->"Auch bei Auswahl kannst du „Selbst schreiben“ antippen."
        else->"Das passiert bei jeder Frage mit Auswahl."
    }
    val calm=LocalCalm.current
    val pop=remember { Animatable(1f) }
    val first=remember(v.pilot) { state }
    LaunchedEffect(state) { if(!calm && state!=first) { pop.snapTo(1.28f);pop.animateTo(1f,spring(.34f,420f)) } }
    val ink=NebulaInk.copy(if(asleep).5f else 1f)
    InfoBadge("crew",pilotTint[v.pilot.ordinal],"${v.pilot.title}: $news",v.pilot.title,Modifier.graphicsLayer { scaleX=pop.value;scaleY=pop.value },info={
        BubbleText(news,17,weight=FontWeight.SemiBold)
        BubbleText(rule)
    }) {
        when(v.pilot) {
            Pilot.LUNA->Paw(ink,Modifier.size(17.dp))
            Pilot.BIT->Beat(NebulaInk,f.onBeat,Modifier.size(17.dp))
            Pilot.NOVA->Glyph(18,ink,Modifier.size(16.dp))
            else->{}
        }
        Text(state,color=ink,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1)
    }
}

/** Otta's bet on the next answer: one tap places it, another one takes it back. */
@Composable internal fun BetKey(v:Voyage,f:Fight,ready:Boolean,bet:(Int)->Unit) {
    val now=v.stakeOn(f)
    val most=min(OTTA_STAKE,v.funds)
    if(most<=0 || !ready && now==0)return
    val label=if(now>0)"Wette läuft" else "Wette $most"
    NebulaChip(label,if(now>0)Honey else pilotTint[Pilot.OTTA.ordinal],Modifier.testTag("bet")) { bet(if(now>0)0 else most) }
}
