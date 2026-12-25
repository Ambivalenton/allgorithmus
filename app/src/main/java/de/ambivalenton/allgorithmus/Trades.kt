package de.ambivalenton.allgorithmus

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/*
 * The life of the Allgorithmen in their windows. Each has things of its trade that float around it, a face of its own
 * and two hands. Asleep the things drift, the hands lie on the belly and it dreams. Awake it looks around, waves,
 * and throws one of its things from hand to hand. All in the 100-unit box of [allgorithmus].
 */

private const val TAU=(2*PI).toFloat()

/** Shape of the eyes, of the mouth, and how the things of the trade move through the window. */
internal enum class Eyes { ROUND, TALL, WIDE, HALF, LASH, BROW, SQUARE, UNEVEN, BEAD }
internal enum class Mouth { SMILE, GRIN, CAT, SMIRK, OH, TOOTH }
internal enum class Drift { RAIN, ORBIT, RISE, FLOAT, PARADE }
internal class Nature(val eyes:Eyes,val mouth:Mouth,val drift:Drift)

/** In the order of [rivals]. */
internal val natures=listOf(
    Nature(Eyes.BROW,Mouth.SMIRK,Drift.RAIN),        // Graf Skonto: coins
    Nature(Eyes.ROUND,Mouth.OH,Drift.RAIN),            // Wünschdirwas: presents
    Nature(Eyes.UNEVEN,Mouth.TOOTH,Drift.FLOAT),     // Docktor Wackelkontakt: plugs
    Nature(Eyes.WIDE,Mouth.CAT,Drift.RISE),           // Lizenzkrake: keys
    Nature(Eyes.LASH,Mouth.SMILE,Drift.ORBIT),        // Sub-Netti: nodes
    Nature(Eyes.HALF,Mouth.SMIRK,Drift.FLOAT),        // Lord Latenz: hourglasses
    Nature(Eyes.TALL,Mouth.GRIN,Drift.PARADE),       // Ticketoni: tickets
    Nature(Eyes.ROUND,Mouth.GRIN,Drift.ORBIT),        // Doppelmoppel: copies
    Nature(Eyes.BROW,Mouth.SMILE,Drift.ORBIT),         // Jochen Join: overlapping sets
    Nature(Eyes.LASH,Mouth.OH,Drift.FLOAT),            // Gräfin NULL: empty circles
    Nature(Eyes.BEAD,Mouth.TOOTH,Drift.RAIN),         // Komma Kalle: commas
    Nature(Eyes.WIDE,Mouth.GRIN,Drift.ORBIT),         // Schleifenheinz: loops
    Nature(Eyes.LASH,Mouth.SMIRK,Drift.PARADE),       // Frau Freigabe: seals
    Nature(Eyes.LASH,Mouth.GRIN,Drift.RISE),           // Bilanzakrobatin: juggling balls
    Nature(Eyes.TALL,Mouth.TOOTH,Drift.RISE),          // Rudi Rendite: charts
    Nature(Eyes.HALF,Mouth.SMILE,Drift.PARADE),       // Deckungsbeiträger: blocks
    Nature(Eyes.BEAD,Mouth.CAT,Drift.FLOAT),           // Abschreibär: honey pots
    Nature(Eyes.LASH,Mouth.CAT,Drift.RISE),            // Leasingsirene: notes
    Nature(Eyes.SQUARE,Mouth.SMILE,Drift.RAIN),        // Faximilian: sheets
    Nature(Eyes.WIDE,Mouth.SMILE,Drift.ORBIT),         // Else ERP: cubes
    Nature(Eyes.HALF,Mouth.OH,Drift.RAIN),             // Flaschenhals: drops
    Nature(Eyes.BROW,Mouth.GRIN,Drift.PARADE),        // Käpt'n Kritischer Pfad: paper boats
    Nature(Eyes.LASH,Mouth.TOOTH,Drift.FLOAT),       // Frau Änderungswunsch: notes to self
    Nature(Eyes.TALL,Mouth.OH,Drift.FLOAT),            // Abnahmegeist: little ghosts
    Nature(Eyes.WIDE,Mouth.SMIRK,Drift.ORBIT),        // Abo-Kadabra: cards
    Nature(Eyes.ROUND,Mouth.SMILE,Drift.PARADE),      // Professor Stichprobe: lenses
    Nature(Eyes.BEAD,Mouth.SMIRK,Drift.RISE),         // Datenelster: gems
    Nature(Eyes.SQUARE,Mouth.SMIRK,Drift.FLOAT),      // Baron Backup: disks
    Nature(Eyes.LASH,Mouth.SMILE,Drift.RAIN),          // Tarif Tanja: scrolls
    Nature(Eyes.BROW,Mouth.CAT,Drift.PARADE)          // Geschäftsführung: briefcases
)
private val calm=Nature(Eyes.ROUND,Mouth.SMILE,Drift.ORBIT)
internal fun natureOf(id:Int)=natures.getOrNull(id) ?: calm

private val gold=Color(0xffffcf6b)
private fun ease(x:Float)=x.coerceIn(0f,1f).let { it*it*(3-2*it) }
private fun loose(i:Int)=(sin(i*127.1f+11.7f)*43758.547f).let { it-floor(it) }
private val round=Stroke(1.5f,cap=StrokeCap.Round,join=StrokeJoin.Round)

private fun path(d:Path.()->Unit)=Path().apply(d)
private val comma=path { moveTo(-1f,-5f);cubicTo(4.5f,-5.5f,5.5f,1f,-2.5f,6.5f);cubicTo(-1f,3.5f,-.5f,2.4f,-1.4f,1.6f);cubicTo(-5.5f,1f,-5f,-5f,-1f,-5f);close() }
private val ghost=path { moveTo(-5f,6f);lineTo(-5f,-1f);cubicTo(-5f,-8f,5f,-8f,5f,-1f);lineTo(5f,6f);quadraticTo(3.3f,3.6f,1.7f,6f);quadraticTo(0f,3.6f,-1.7f,6f);quadraticTo(-3.3f,3.6f,-5f,6f);close() }
private val drop=path { moveTo(0f,-7f);cubicTo(2f,-3f,4.8f,-1f,4.8f,2f);cubicTo(4.8f,7.6f,-4.8f,7.6f,-4.8f,2f);cubicTo(-4.8f,-1f,-2f,-3f,0f,-7f);close() }
private val gem=path { moveTo(-3.6f,-5f);lineTo(3.6f,-5f);lineTo(6.6f,-1.2f);lineTo(0f,6.4f);lineTo(-6.6f,-1.2f);close() }
private val facets=path { moveTo(-6.6f,-1.2f);lineTo(6.6f,-1.2f);moveTo(-3.6f,-5f);lineTo(-1.8f,-1.2f);lineTo(0f,6.4f);lineTo(1.8f,-1.2f);lineTo(3.6f,-5f) }
private val boat=path { moveTo(-7.5f,1f);lineTo(7.5f,1f);lineTo(4.4f,5.4f);lineTo(-4.4f,5.4f);close() }
private val sail=path { moveTo(0f,-6.5f);lineTo(4.6f,.2f);lineTo(-4.6f,.2f);close() }
private val loop=path { moveTo(0f,0f);cubicTo(3f,-5.4f,8f,-4f,8f,0f);cubicTo(8f,4f,3f,5.4f,0f,0f);cubicTo(-3f,-5.4f,-8f,-4f,-8f,0f);cubicTo(-8f,4f,-3f,5.4f,0f,0f);close() }
private val glass=path { moveTo(-4f,-6f);lineTo(4f,-6f);cubicTo(4f,-2f,.8f,-1.4f,.8f,0f);cubicTo(.8f,1.4f,4f,2f,4f,6f);lineTo(-4f,6f);cubicTo(-4f,2f,-.8f,1.4f,-.8f,0f);cubicTo(-.8f,-1.4f,-4f,-2f,-4f,-6f);close() }
private val cubeTop=path { moveTo(0f,-6.4f);lineTo(5.6f,-3.2f);lineTo(0f,0f);lineTo(-5.6f,-3.2f);close() }
private val cubeLeft=path { moveTo(-5.6f,-3.2f);lineTo(0f,0f);lineTo(0f,6.4f);lineTo(-5.6f,3.2f);close() }
private val cubeRight=path { moveTo(5.6f,-3.2f);lineTo(0f,0f);lineTo(0f,6.4f);lineTo(5.6f,3.2f);close() }
private val tickLine=path { moveTo(-2.6f,.2f);lineTo(-.6f,2.2f);lineTo(2.8f,-2f) }
private val percent=path { moveTo(2f,-2.6f);lineTo(-2f,2.6f) }

private fun DrawScope.slab(x:Float,y:Float,w:Float,h:Float,r:Float,c:Color)=drawRoundRect(c,Offset(x,y),Size(w,h),CornerRadius(r))
private fun DrawScope.rod(c:Color,x:Float,y:Float,x2:Float,y2:Float,w:Float=1.3f)=drawLine(c,Offset(x,y),Offset(x2,y2),w,StrokeCap.Round)

/** One thing of the trade of [id], about 14 units wide around the origin. [k] tells several of them apart. */
internal fun DrawScope.thing(id:Int,color:Color,k:Int) {
    val o=Offset.Zero
    val light=lerp(color,Color.White,.62f);val body=lerp(color,Color.White,.22f);val dark=lerp(color,artInk,.55f)
    when(id) {
        0->{ drawCircle(lerp(gold,artInk,.28f),6.2f,Offset(0f,.7f));drawCircle(gold,6.2f,o);drawCircle(lerp(gold,Color.White,.5f),4.8f,o,style=Stroke(.8f))
            drawPath(percent,dark,style=round);drawCircle(dark,1f,Offset(-1.8f,-1.7f));drawCircle(dark,1f,Offset(1.8f,1.7f)) }
        1->{ val c=listOf(body,artRose,gold)[k%3];slab(-5.5f,-2.6f,11f,8.6f,1.2f,c);slab(-6.3f,-4.2f,12.6f,3f,1f,lerp(c,Color.White,.35f));slab(-1.1f,-4.2f,2.2f,10.2f,0f,artMilk)
            for(s in listOf(-1f,1f))drawOval(artMilk,Offset(if(s<0)-4.4f else .4f,-7.2f),Size(4f,3f),style=Stroke(1.2f)) }
        2->{ rod(dark,0f,5f,0f,9f,2f);slab(-4f,-1.5f,8f,7f,2.2f,body);rod(light,-2f,-5.8f,-2f,-2f,1.7f);rod(light,2f,-5.8f,2f,-2f,1.7f) }
        3->{ drawCircle(gold,3.2f,Offset(0f,-3.6f),style=Stroke(2f));rod(gold,0f,-.2f,0f,6.4f,2f);rod(gold,.4f,6f,3f,6f,1.7f);rod(gold,.4f,3.2f,2.4f,3.2f,1.7f) }
        4->{ val p=listOf(Offset(0f,-5f),Offset(5f,4f),Offset(-5f,4f));for(i in 0..2)drawLine(light.copy(.7f),p[i],p[(i+1)%3],1.2f);for((i,q) in p.withIndex())drawCircle(if(i==k%3)gold else light,2.3f,q) }
        5->{ drawPath(glass,light.copy(.30f));drawPath(glass,light,style=Stroke(1f));rod(gold,-4.6f,-6.4f,4.6f,-6.4f,1.7f);rod(gold,-4.6f,6.4f,4.6f,6.4f,1.7f)
            drawPath(path { moveTo(-3f,5.6f);quadraticTo(0f,1.4f,3f,5.6f);close() },gold);rod(gold,0f,-2f,0f,3f,.7f) }
        6->{ slab(-7f,-4f,14f,8f,1.6f,if(k%3==0)artHoney else light);for(s in listOf(-7f,7f))drawCircle(Deep,1.7f,Offset(s,0f));for(y in listOf(-2.4f,0f,2.4f))rod(dark,2.4f,y-.4f,2.4f,y+.4f,.9f);rod(dark,-4f,-1.2f,-.4f,-1.2f,1f);rod(dark,-4f,1.4f,-1.4f,1.4f,1f) }
        7->for(d in listOf(1.8f,-1.8f)) { slab(d-4.4f,d-4.4f,8.8f,8.8f,1.8f,if(d>0)dark else light);if(d<0)for(x in listOf(-3.4f,-.2f))drawCircle(dark,.8f,Offset(x,-2.4f)) }
        8->{ drawCircle(body.copy(.75f),4.4f,Offset(-2.5f,0f));drawCircle(gold.copy(.70f),4.4f,Offset(2.5f,0f));for(s in listOf(-2.5f,2.5f))drawCircle(light,4.4f,Offset(s,0f),style=Stroke(.9f)) }
        9->rotate(k*40f,o) { drawArc(light,0f,70f,false,Offset(-5f,-5f),Size(10f,10f),style=round);drawArc(light,120f,70f,false,Offset(-5f,-5f),Size(10f,10f),style=round);drawArc(light,240f,70f,false,Offset(-5f,-5f),Size(10f,10f),style=round) }
        10->drawPath(comma,if(k%3==0)gold else light)
        11->{ drawPath(loop,dark,style=Stroke(3.4f));drawPath(loop,if(k%2==0)gold else light,style=Stroke(1.9f)) }
        12->{ for(s in listOf(-1f,1f))rod(artRose,s*1.6f,3f,s*3f,7.4f,2.4f);drawCircle(gold,5f,o);drawCircle(lerp(gold,Color.White,.55f),3.8f,o,style=Stroke(.8f));drawPath(tickLine,dark,style=round) }
        13->{ val c=listOf(artRose,artSea,gold)[k%3];drawCircle(c,5f,o);drawArc(artMilk,60f,90f,false,Offset(-2.6f,-2.6f),Size(5.2f,5.2f),style=Stroke(2f));drawCircle(Color.White.copy(.8f),1.1f,Offset(-1.9f,-2.2f)) }
        14->{ for((i,h) in listOf(3.6f,6.4f,10f).withIndex())slab(-5.6f+i*4f,5f-h,3.1f,h,.8f,if(i==2)gold else light);rod(light,-6.4f,6.4f,6.6f,6.4f,1.2f) }
        15->{ slab(-6.4f,1.4f,6f,5f,1f,body);slab(.4f,1.4f,6f,5f,1f,light);slab(-3f,-4.6f,6f,5f,1f,gold) }
        16->{ slab(-5f,-3.6f,10f,9.8f,3.4f,Color(0xffd98a3c));slab(-5.6f,-5.8f,11.2f,3.4f,1.5f,artMilk);drawPath(path { moveTo(-4.4f,-2.6f);lineTo(4.4f,-2.6f);quadraticTo(4f,2.6f,2.2f,.2f);quadraticTo(.6f,4.4f,-1f,.4f);quadraticTo(-3.4f,2f,-4.4f,-2.6f);close() },gold) }
        17->{ rod(light,2.6f,-6f,2.6f,3.6f,1.4f);drawPath(path { moveTo(2.6f,-6.6f);quadraticTo(7f,-4.6f,5.4f,0f);quadraticTo(5.4f,-3f,2.6f,-3f);close() },light);rotate(-20f,Offset(.3f,4f)) { drawOval(if(k%2==0)gold else light,Offset(-3f,1.8f),Size(6f,4.4f)) } }
        18->{ slab(-4.6f,-6f,9.2f,12f,1f,artMilk);for((i,w) in listOf(5.6f,6.4f,3.6f).withIndex())rod(dark.copy(.7f),-3f,-3f+i*2.6f,-3f+w,-3f+i*2.6f,.9f) }
        19->{ drawPath(cubeTop,light);drawPath(cubeLeft,body);drawPath(cubeRight,dark) }
        20->{ drawPath(drop,body);drawArc(Color.White.copy(.85f),110f,70f,false,Offset(-3f,-1.4f),Size(6f,6f),style=Stroke(1.1f,cap=StrokeCap.Round)) }
        21->{ drawPath(sail,artMilk);drawPath(boat,if(k%2==0)artRose else light);rod(artInk.copy(.4f),0f,-5.4f,0f,0f,.7f) }
        22->rotate(-6f+k*4f,o) { slab(-5f,-5f,10f,10f,.8f,listOf(gold,artRose,light)[k%3]);for((i,w) in listOf(6f,4f).withIndex())rod(dark.copy(.7f),-3f,-1.4f+i*2.6f,-3f+w,-1.4f+i*2.6f,1f);rod(artRose,-3f,-1.4f,3f,-1.4f,.8f) }
        23->{ drawPath(ghost,artMilk.copy(.90f));for(x in listOf(-1.8f,1.8f))drawOval(artInk,Offset(x-.8f,-2.8f),Size(1.6f,2.4f));drawCircle(artInk,.8f,Offset(0f,1.2f)) }
        24->{ slab(-4.4f,-6f,8.8f,12f,1.4f,artMilk);star(o,3.8f,listOf(artRose,color,gold)[k%3]) }
        25->{ rod(gold,2.4f,2.4f,6.4f,6.4f,2.2f);drawCircle(light.copy(.35f),4f,Offset(-1f,-1f));drawCircle(light,4f,Offset(-1f,-1f),style=Stroke(1.5f)) }
        26->{ val c=listOf(artSky,artRose,gold,artSea)[k%4];drawPath(gem,c);drawPath(facets,Color.White.copy(.75f),style=Stroke(.7f,join=StrokeJoin.Round)) }
        27->{ slab(-5.6f,-5.6f,11.2f,11.2f,1.2f,body);slab(-3f,-5.6f,6f,3.8f,.4f,artMilk);slab(.6f,-5f,1.4f,2.6f,.2f,dark);slab(-3.8f,.4f,7.6f,5.2f,.6f,light) }
        28->{ slab(-4.4f,-5f,8.8f,10f,.4f,artMilk);for(y in listOf(-5.6f,5.6f)) { slab(-6f,y-1.3f,12f,2.6f,1.3f,lerp(gold,artMilk,.3f)) };for(i in 0..2)rod(dark.copy(.65f),-2.8f,-2.4f+i*2.2f,if(i==2)1f else 2.8f,-2.4f+i*2.2f,.9f) }
        29->{ drawRoundRect(gold,Offset(-2.4f,-6f),Size(4.8f,4f),CornerRadius(1.4f),style=Stroke(1.4f));slab(-6.6f,-4f,13.2f,9.6f,1.6f,Color(0xffa8683f));slab(-6.6f,-4f,13.2f,4.4f,1.6f,Color(0xffc4824f));slab(-1.4f,-.8f,2.8f,2.6f,.6f,gold) }
        HEART_ID->drawPath(path { val n=10;for(i in 0..n*2) { val a=i*PI.toFloat()/n;val d=if(i%2==0)6.4f else 4.4f;if(i==0)moveTo(d,0f) else lineTo(d*cos(a),d*sin(a)) };close() },if(k%2==0)gold else light,style=Fill)
        else->{ slab(-4.6f,-6f,9.2f,12f,1.2f,artMilk);drawPath(tickLine,artSea,style=round);rod(dark.copy(.5f),-2.6f,-4f,2.6f,-4f,.9f) }
    }
}

/** The things of the trade in the window behind the Allgorithmus, small and dim far away, larger in front. */
internal fun DrawScope.home(id:Int,color:Color,turn:Float,life:Float,t:Float) {
    val n=9
    for(k in 0 until n) {
        val depth=(k+.5f)/n
        // Asleep they hardly move, awake they are in full swing.
        val go=turn*(.10f+.10f*depth)+t*.012f
        val own=loose(k*7+id*3+5);val other=loose(k*13+id+2)
        var fade=1f
        val at=when(natureOf(id).drift) {
            Drift.RAIN->{ val p=(go*.55f+own).mod(1f);fade=ease(min(p,1-p)*7f);Offset(12f+76f*((k*.618f+other*.1f)%1f)+3f*sin(t*.5f+k),2f+96f*p) }
            Drift.RISE->{ val p=(go*.45f+own).mod(1f);fade=ease(min(p,1-p)*7f);Offset(12f+76f*((k*.618f+other*.1f)%1f)+5f*sin(p*9f+k*2f),98f-96f*p) }
            Drift.PARADE->{ val p=(go*.45f+k/n.toFloat()).mod(1f);fade=ease(min(p,1-p)*8f);Offset(-2f+104f*p,(if(k%2==0)23f else 80f)+(if(k%2==0)-1f else 1f)*8f*other+2.4f*sin(p*14f+k)) }
            Drift.ORBIT->{ val a=k*TAU/n+go*1.4f;val d=35.5f+4.5f*sin(k*2.4f);Offset(50f+cos(a)*d,50f+sin(a)*d) }
            Drift.FLOAT->{ val a=k*TAU/n+.3f*sin(go*2f+k);val d=36f+4f*sin(go*3f+k*1.7f);Offset(50f+cos(a)*d,50f+sin(a)*d) }
        }
        val size=(.52f+.46f*depth)*(.4f+.6f*fade)
        val lean=when(natureOf(id).drift) { Drift.PARADE->8f*sin(go*6f+k);Drift.RAIN,Drift.RISE->24f*sin(go*3f+k*2f);else->16f*sin(t*.4f+k*2f) }
        val far=(.40f+.60f*depth)*fade*(.55f+.45f*life)
        withTransform({ translate(at.x,at.y);rotate(lean,Offset.Zero);scale(size,size,Offset.Zero) }) { thing(id,lerp(Deep,color,.35f+.65f*far),k) }
    }
}

/** Three small letters rise while it sleeps. The more has woken up, the fewer are left. */
internal fun DrawScope.dreams(t:Float,sleep:Float) {
    if(sleep<=.02f)return
    for(i in 0..2) {
        val p=(t*.16f+i/3f).mod(1f)
        val on=ease(min(p*4f,(1-p)*2.4f))*sleep
        val s=1.7f+2.6f*p
        val at=Offset(70f+13f*p+2.2f*sin(p*7f+i),38f-27f*p)
        rotate(10f*sin(t*.8f+i*2f),at) {
            drawPath(path { moveTo(at.x-s,at.y-s);lineTo(at.x+s,at.y-s);lineTo(at.x-s,at.y+s);lineTo(at.x+s,at.y+s) },artMilk.copy(.92f*on),style=Stroke(1.5f+.4f*p,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

/** Where a hand is in one of its habits. [s] is -1 for the left one, 1 for the right one. */
private fun habit(which:Int,s:Float,t:Float):Offset=when(which) {
    // Waving.
    0->if(s>0)Offset(93f+4.5f*sin(t*7f),24f-1.5f*cos(t*7f)) else Offset(17f,82f+sin(t*2f))
    // Throwing a thing from hand to hand.
    1->Offset(50f+s*30f,89f-3f*abs(sin(t*3.2f+(if(s>0)0f else PI.toFloat()/2))))
    // Both arms up for joy.
    2->Offset(50f+s*(44f+2f*sin(t*5f)),27f+4f*sin(t*5f+(if(s>0)0f else 1.2f)))
    // Holding a thing up and pointing at it.
    else->if(s<0)Offset(12f,66f+1.6f*sin(t*2.4f)) else Offset(35f+1.5f*sin(t*4.8f),88f)
}
private const val HABIT=5.6f

/** Two hands on short arms. Asleep they rest on the belly, awake each Allgorithmus runs through its habits in its own order. */
internal fun DrawScope.hands(id:Int,color:Color,open:Float,t:Float) {
    val skin=lerp(color,artMilk,.50f);val edge=lerp(color,artInk,.42f)
    val awake=ease(open*1.6f-.6f)
    val clock=t+id.mod(7)*1.9f
    val turnAt=(clock/HABIT).toInt();val since=clock-turnAt*HABIT
    val now=(turnAt+id.mod(4)).mod(4);val before=(turnAt+id.mod(4)+3).mod(4)
    val mix=ease(since/.55f)
    fun place(s:Float):Offset {
        val rest=Offset(50f+s*9.5f,84.5f+.9f*sin(t*1.1f))
        val busy=habit(before,s,t).let { a->habit(now,s,t).let { b->a+(b-a)*mix } }
        return rest+(busy-rest)*awake
    }
    for(s in listOf(-1f,1f)) {
        val p=place(s);val root=Offset(50f+s*28f,72f)
        val bend=(root+p)/2f+Offset(s*(5f+5f*awake),3f)
        val arm=path { moveTo(root.x,root.y);quadraticTo(bend.x,bend.y,p.x,p.y) }
        drawPath(arm,edge,style=Stroke(6.4f,cap=StrokeCap.Round));drawPath(arm,lerp(color,artInk,.16f),style=Stroke(4f,cap=StrokeCap.Round))
        // A mitten with a thumb towards the middle.
        rotate(if(p.y<50f)s*18f else s*-14f,p) {
            drawCircle(edge,6.9f,p);drawOval(edge,Offset(p.x-s*6.6f-3.3f,p.y-4.8f),Size(6.6f,6.6f))
            drawOval(skin,Offset(p.x-s*6.6f-2.2f,p.y-3.7f),Size(4.4f,4.4f));drawCircle(skin,5.8f,p)
            drawArc(edge.copy(.55f),if(s>0)-60f else 180f,60f,false,Offset(p.x-3f,p.y-3f),Size(6f,6f),style=Stroke(1f,cap=StrokeCap.Round))
        }
    }
    // The thing it plays with: in flight between the hands, or held up.
    fun show(which:Int,on:Float) {
        if(on<=.02f)return
        val at=if(which==1) {
            val p=(t*3.2f/PI.toFloat()).mod(2f);val q=if(p<1f)p else 2f-p
            Offset(77f-54f*q,85f-20f*q*(1-q))
        } else if(which==3)place(-1f)+Offset(-1f,-11f) else return
        withTransform({ translate(at.x,at.y);rotate(if(which==1)t*160f else 6f*sin(t*2.4f),Offset.Zero);scale(1.12f*on,1.12f*on,Offset.Zero) }) { thing(id,color,0) }
    }
    show(now,awake*mix);if(mix<1f && before!=now)show(before,awake*(1-mix))
}

/** Awake: every Allgorithmus with its own eyes and mouth. They look around, blink, and now and then beam with joy. */
internal fun DrawScope.livelyFace(id:Int,eye:Color,t:Float) {
    val nature=natureOf(id)
    val clock=t+id.mod(11)*1.3f
    // Now and then nothing but joy.
    if(clock.mod(9.4f)>7.9f) { gladFace(eye);cheeks(.9f);return }
    val g=(clock/1.9f).toInt();val p=ease((clock-g*1.9f)/.22f)
    fun aim(i:Int)=if(loose(i+id*5)<.35f)Offset.Zero else Offset((loose(i*3+id)-.5f)*5f,(loose(i*5+id+9)-.45f)*2.8f)
    val gaze=aim(g)+(aim(g+1)-aim(g))*p
    val shut=clock.mod(4.3f).let { if(it<.16f)sin(it/.16f*PI.toFloat()) else 0f }
    for(i in 0..1) {
        val s=if(i==0)-1f else 1f
        val c=Offset(50f+s*11.5f,55.4f)
        val (w,h)=when(nature.eyes) { Eyes.TALL->4.3f to 6.2f;Eyes.WIDE->6.1f to 5.2f;Eyes.BEAD->3.7f to 4.1f;Eyes.UNEVEN->if(i==0)5.9f to 6.1f else 4.3f to 4.4f;Eyes.SQUARE->5.1f to 5.1f;else->5.2f to 5.5f }
        val tall=h*(1-shut)
        if(tall<1.2f) { drawLine(eye,Offset(c.x-w,c.y),Offset(c.x+w,c.y),2.2f,StrokeCap.Round);continue }
        val white=lerp(eye,Color.White,.45f)
        if(nature.eyes==Eyes.BEAD) {
            drawOval(white,Offset(c.x-w+gaze.x*.5f,c.y-tall+gaze.y*.5f),Size(2*w,2*tall))
            drawCircle(Color.White,1.2f,c+Offset(gaze.x*.5f+1.3f,-1.6f+gaze.y*.5f))
        } else {
            val corner=if(nature.eyes==Eyes.SQUARE)CornerRadius(1.9f) else CornerRadius(w,tall)
            drawRoundRect(white,Offset(c.x-w,c.y-tall),Size(2*w,2*tall),corner)
            val pupil=c+Offset(gaze.x*.52f,gaze.y*.6f+.3f);val r=min(w,h)*.60f
            drawOval(lerp(eye,artInk,.35f),Offset(pupil.x-r,pupil.y-r*(1-shut)),Size(2*r,2*r*(1-shut)))
            drawOval(artInk,Offset(pupil.x-r*.66f,pupil.y-r*.66f*(1-shut)),Size(r*1.32f,r*1.32f*(1-shut)))
            if(shut<.3f) { drawCircle(Color.White,r*.36f,pupil+Offset(-r*.38f,-r*.42f));drawCircle(Color.White.copy(.7f),r*.17f,pupil+Offset(r*.40f,r*.36f)) }
        }
        when(nature.eyes) {
            // A heavy lid, not tired, only relaxed.
            Eyes.HALF->{ drawArc(lerp(eye,artInk,.45f),180f,180f,true,Offset(c.x-w-.5f,c.y-tall-.5f),Size(2*w+1f,2*tall+1f));drawLine(eye,Offset(c.x-w,c.y),Offset(c.x+w,c.y),1.4f,StrokeCap.Round) }
            Eyes.LASH->for(k in 0..2)drawLine(eye,Offset(c.x+s*w*(.62f+.22f*k),c.y-tall*(.80f-.28f*k)),Offset(c.x+s*(w*(.62f+.22f*k)+2.5f),c.y-tall*(.80f-.28f*k)-2.1f+.6f*k),1.4f,StrokeCap.Round)
            Eyes.BROW->{ val up=.9f*sin(clock*1.3f+i*1.4f);drawLine(eye,Offset(c.x-w*.85f,c.y-h-1.5f-(if(i==0).2f else 1.1f)-up),Offset(c.x+w*.85f,c.y-h-1.5f-(if(i==0)1.1f else .2f)-up),1.9f,StrokeCap.Round) }
            else->Unit
        }
    }
    val x=50f+gaze.x*.12f;val line=Stroke(1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round)
    when(nature.mouth) {
        Mouth.SMILE->drawPath(path { moveTo(x-4.4f,63.2f);quadraticTo(x,67.6f,x+4.4f,63.2f) },artMilk,style=line)
        Mouth.CAT->drawPath(path { moveTo(x-5f,63.2f);quadraticTo(x-2.6f,66.8f,x,63.6f);quadraticTo(x+2.6f,66.8f,x+5f,63.2f) },artMilk,style=line)
        Mouth.SMIRK->drawPath(path { moveTo(x-3.8f,64.9f);quadraticTo(x+1.6f,66.8f,x+4.8f,62.4f) },artMilk,style=line)
        Mouth.OH->drawOval(artMilk,Offset(x-2.1f,62.4f),Size(4.2f,4.4f+.5f*sin(clock*2.2f)))
        else->{
            drawPath(path { moveTo(x-5f,62.4f);quadraticTo(x,63.6f,x+5f,62.4f);quadraticTo(x,71.4f,x-5f,62.4f);close() },artMilk)
            if(nature.mouth==Mouth.TOOTH)drawLine(artInk,Offset(x+.9f,63f),Offset(x+.9f,65.4f),1.1f) else drawOval(artRose,Offset(x-2.3f,64.8f),Size(4.6f,2.2f))
        }
    }
    cheeks(.55f)
}
private fun DrawScope.cheeks(on:Float) { for(s in listOf(-1f,1f))drawOval(artRose.copy(.55f*on),Offset(50f+s*19.5f-2.8f,60f),Size(5.6f,3f)) }
