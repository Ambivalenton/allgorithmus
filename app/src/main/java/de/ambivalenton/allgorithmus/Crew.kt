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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What a power looks like around its pilot right now: how much of it there is and whether it works at this moment. */
internal class Aura(val count:Int=0,val on:Boolean=false,val colors:List<Color> = emptyList(),val glyphs:List<Int> = emptyList())

@Composable internal fun rememberAura(v:Voyage,f:Fight):Aura {
    val bow=f.rainbow.map { formatTint(it) }
    return remember(v.pilot,v.lives,v.pages,v.tools,v.funds,f.onBeat,f.flowed,f.stake,bow) {
        when(v.pilot) {
            Pilot.LUNA->Aura(v.lives)
            Pilot.BIT->Aura(on=f.onBeat)
            Pilot.VEGA->Aura(on=f.flowed>0)
            Pilot.NOVA->Aura(min(v.pages,7))
            Pilot.KERNEL->Aura(glyphs=v.tools.map { it.glyph })
            Pilot.PIXEL->Aura(colors=bow)
            Pilot.OTTA->Aura(v.stakeOn(f))
        }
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
        // One paw for each life she has left.
        Pilot.LUNA->orbit(aura.count,t*.55f,front,63f,17f) { _,at,k->
            drawCircle(tint.copy(.3f*k),12f*k,at)
            val u=.72f*k
            withTransform({ translate(at.x-12*u,at.y-13*u);scale(u,u,Offset.Zero) }) { paw(lerp(tint,Color.White,.55f)) }
        }
        // On the beat rings leave Bit like from a loudspeaker, off the beat there is one quiet ring.
        Pilot.BIT->if(!front) {
            if(aura.on)for(i in 0..1) {
                val p=(t*1.1f+i*.5f)%1f
                drawCircle(tint.copy(.75f*(1f-p)),44f+30f*p,Offset(50f,54f),style=Stroke(3.6f*(1f-p)+.6f))
            } else drawCircle(tint.copy(.16f),48f,Offset(50f,54f),style=Stroke(1f))
        }
        // The current runs past her; it is strong while it has just brought colour along.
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
        // The pages she has written so far, the first few of them.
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
        // The rainbow grows band by band, each in the colour of a kind of question.
        Pilot.PIXEL->if(!front)aura.colors.forEachIndexed { i,c->
            val r=50f+6.2f*i+.8f*sin(t*1.6f+i)
            drawArc(c.copy(.28f),188f,164f,false,Offset(50f-r,64f-r),Size(2*r,2*r),style=Stroke(8.5f,cap=StrokeCap.Round))
            drawArc(c,188f,164f,false,Offset(50f-r,64f-r),Size(2*r,2*r),style=Stroke(4.6f,cap=StrokeCap.Round))
        }
        // The stake lies in the air until the answer is in.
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
private fun DrawScope.paw(color:Color) {
    drawOval(color,Offset(6.4f,11.6f),Size(11.2f,9.4f))
    for(at in toes)drawOval(color,at,Size(4.2f,5.4f))
}
/** A paw: Luna's sign for a life. */
@Composable private fun Paw(color:Color,modifier:Modifier) {
    Canvas(modifier) { scale(size.minDimension/24,Offset.Zero) { paw(color) } }
}
/** Loud, soft, loud, soft; the bar that comes next stands out. */
@Composable private fun Beat(color:Color,on:Boolean,modifier:Modifier) {
    Canvas(modifier) {
        val u=size.minDimension/24
        for(i in 0..3) {
            val h=if(i%2==0)18f else 8f
            val a=if((i%2==0)==on)1f else .4f
            drawLine(color.copy(a),Offset((3.6f+5.6f*i)*u,(12-h/2)*u),Offset((3.6f+5.6f*i)*u,(12+h/2)*u),3*u,StrokeCap.Round)
        }
    }
}
/** The colours collected in this fight as small arcs. */
@Composable private fun Bow(colors:List<Color>,rest:Color,modifier:Modifier) {
    Canvas(modifier) {
        val w=size.minDimension/9
        for(i in 0..2) {
            val r=size.minDimension/2-w*(.6f+1.45f*i)
            // Beyond three colours the newest ones show.
            val c=colors.getOrNull(maxOf(0,colors.size-3)+2-i) ?: rest
            drawArc(c,180f,180f,false,Offset(size.width/2-r,size.height*.72f-r),Size(2*r,2*r),style=Stroke(w,cap=StrokeCap.Round))
        }
    }
}

/**
 * The power of the pilot as a badge beside the modules: how much is left and what the next answer gets from it.
 * Kernel's tools lie on their shelf and Otta's stake has a key of its own, so they need none.
 */
@Composable internal fun CrewBadge(v:Voyage,f:Fight) {
    val state=when(v.pilot) {
        Pilot.LUNA->"${v.lives}"
        Pilot.BIT->"×"+factorText(if(f.onBeat)BIT_BEAT else BIT_REST)
        Pilot.VEGA->if(f.flowed>0)"+"+number(f.flowed) else return
        Pilot.NOVA->"+"+number(NOVA_PAGE.toDouble()*v.pages)
        Pilot.PIXEL->"×${f.rainbow.size+2}"
        Pilot.KERNEL,Pilot.OTTA->return
    }
    val news=when(v.pilot) {
        Pilot.LUNA->counted(v.lives,"Katzenleben","Katzenleben")+" übrig."
        Pilot.BIT->if(f.onBeat)"Die nächste richtige Antwort zählt doppelt." else "Die nächste richtige Antwort zählt halb."
        Pilot.VEGA->"Die Strömung hat ${number(f.flowed)} Farbe mitgebracht."
        Pilot.NOVA->if(v.pages==0)"Das Buch ist noch leer." else counted(v.pages,"Seite","Seiten")+": jede Karte +${NOVA_PAGE*v.pages} Farbe."
        else->"Die nächste neue Fragenart zählt ×${f.rainbow.size+2}."
    }
    val rule=when(v.pilot) {
        Pilot.LUNA->"Ein Fehler kostet eins davon. Versuch und Serie bleiben. Jede geweckte Sonne gibt eins zurück, mehr als drei werden es nie."
        Pilot.BIT->"Der Takt wechselt mit jeder richtigen Antwort. Ein Fehler ändert ihn nicht."
        Pilot.VEGA->"Alles über dem Ziel fließt weiter und füllt bis zu ein Fünftel des nächsten."
        Pilot.NOVA->"Tipp Antworten selbst, auch wenn es Auswahl gibt. Jede richtige schreibt eine Seite."
        else->"Schon gezeigte Fragenarten zählen einfach. Ein Fehler nimmt dir keine Farbe weg."
    }
    val calm=LocalCalm.current
    val pop=remember { Animatable(1f) }
    val first=remember(v.pilot) { state }
    LaunchedEffect(state) { if(!calm && state!=first) { pop.snapTo(1.28f);pop.animateTo(1f,spring(.34f,420f)) } }
    val tint=pilotTint[v.pilot.ordinal]
    val bow=f.rainbow.map { formatTint(it) }
    InfoBadge("crew",tint,"${v.pilot.title}: $news",v.pilot.title,Modifier.graphicsLayer { scaleX=pop.value;scaleY=pop.value },info={
        BubbleText(news,17,weight=FontWeight.SemiBold)
        BubbleText(rule)
    }) {
        when(v.pilot) {
            Pilot.LUNA->Paw(NebulaInk,Modifier.size(17.dp))
            Pilot.PIXEL->Bow(bow,NebulaInk.copy(.3f),Modifier.size(20.dp))
            Pilot.BIT->Beat(NebulaInk,f.onBeat,Modifier.size(17.dp))
            Pilot.NOVA->Glyph(18,NebulaInk,Modifier.size(16.dp))
            else->Glyph(G.DROP,NebulaInk,Modifier.size(16.dp))
        }
        Text(state,color=NebulaInk,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1)
    }
}

/** Otta's stake on the next answer: every tap adds a Funken, after the last one it starts again without. */
@Composable internal fun StakeKey(v:Voyage,f:Fight,ready:Boolean,bet:(Int)->Unit) {
    val now=v.stakeOn(f)
    val most=min(OTTA_STAKE,v.funds)
    KeyButton(G.COIN,"Einsatz: ${counted(now,"Funken","Funken")}. Antippen ändert ihn.",pilotTint[Pilot.OTTA.ordinal],ready && most>0,"$now") {
        bet(if(now>=most)0 else now+1)
    }
}
