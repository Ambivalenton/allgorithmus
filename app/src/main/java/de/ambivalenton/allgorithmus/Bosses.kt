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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/*
 * What tells the rivals apart. All of them stay the same creature: a star with a visor, grim eyes and the crest of
 * its trade on the forehead. Each has its own mix of corona, surface, gaze and mouth and wears one thing that goes
 * with its name. Everything is drawn in the 100-unit box of [boss].
 */

internal enum class Corona { WAVES, FLAMES, RAYS, PETALS, GEAR, DROPS, DOUBLE, CRYSTAL }
internal enum class Surface { PLAIN, BANDS, SPOTS, SHADE, RIM }
internal enum class Glare { GRIM, SLIT, UNEVEN, LIDDED, SHARP }
internal enum class Sneer { FLAT, FROWN, EDGE, ZIGZAG, FANG, SLANT }
internal enum class Wear { NONE, TOPHAT, CROWN, ANTENNAS, ARMS, BUNS, CAP, TWIN, RINGS, TIARA, CURL, BOW, PENCIL, BALLS, BAND, EARS, FINS,
    PAPER, HEADSET, CORK, CAPTAIN, HALO, WIZARD, SCHOLAR, FEATHERS, MOUSTACHE, BERET, TIE }

internal class BossLook(val corona:Corona,val skin:Surface,val glare:Glare,val sneer:Sneer,val wear:Wear,val monocle:Boolean=false)

/** In the order of [rivals]. */
internal val bossLooks=listOf(
    BossLook(Corona.PETALS,Surface.RIM,Glare.LIDDED,Sneer.SLANT,Wear.TOPHAT,true),      // Graf Skonto
    BossLook(Corona.CRYSTAL,Surface.PLAIN,Glare.UNEVEN,Sneer.FANG,Wear.CROWN),          // Wünschdirwas
    BossLook(Corona.WAVES,Surface.SPOTS,Glare.UNEVEN,Sneer.ZIGZAG,Wear.ANTENNAS),       // Docktor Wackelkontakt
    BossLook(Corona.DROPS,Surface.SPOTS,Glare.GRIM,Sneer.FROWN,Wear.ARMS),              // Lizenzkrake
    BossLook(Corona.GEAR,Surface.BANDS,Glare.SHARP,Sneer.FLAT,Wear.BUNS),               // Sub-Netti
    BossLook(Corona.DOUBLE,Surface.SHADE,Glare.LIDDED,Sneer.FLAT,Wear.MOUSTACHE),       // Lord Latenz
    BossLook(Corona.WAVES,Surface.PLAIN,Glare.GRIM,Sneer.EDGE,Wear.CAP),                // Ticketoni
    BossLook(Corona.PETALS,Surface.PLAIN,Glare.GRIM,Sneer.FROWN,Wear.TWIN),             // Doppelmoppel
    BossLook(Corona.GEAR,Surface.RIM,Glare.GRIM,Sneer.EDGE,Wear.RINGS),                 // Jochen Join
    BossLook(Corona.CRYSTAL,Surface.SHADE,Glare.SLIT,Sneer.FLAT,Wear.TIARA),            // Gräfin NULL
    BossLook(Corona.FLAMES,Surface.PLAIN,Glare.GRIM,Sneer.SLANT,Wear.CURL),             // Komma Kalle
    BossLook(Corona.PETALS,Surface.BANDS,Glare.UNEVEN,Sneer.FROWN,Wear.BOW),            // Schleifenheinz
    BossLook(Corona.WAVES,Surface.RIM,Glare.SLIT,Sneer.EDGE,Wear.PENCIL),               // Frau Freigabe
    BossLook(Corona.RAYS,Surface.BANDS,Glare.SHARP,Sneer.FANG,Wear.BALLS),              // Bilanzakrobatin
    BossLook(Corona.FLAMES,Surface.SHADE,Glare.SLIT,Sneer.FANG,Wear.BAND),              // Rudi Rendite
    BossLook(Corona.GEAR,Surface.PLAIN,Glare.LIDDED,Sneer.EDGE,Wear.BERET),             // Deckungsbeiträger
    BossLook(Corona.FLAMES,Surface.SPOTS,Glare.GRIM,Sneer.FANG,Wear.EARS),              // Abschreibär
    BossLook(Corona.DROPS,Surface.BANDS,Glare.SHARP,Sneer.SLANT,Wear.FINS),             // Leasingsirene
    BossLook(Corona.GEAR,Surface.SHADE,Glare.UNEVEN,Sneer.ZIGZAG,Wear.PAPER),           // Faximilian
    BossLook(Corona.DOUBLE,Surface.RIM,Glare.GRIM,Sneer.FLAT,Wear.HEADSET),             // Else ERP
    BossLook(Corona.DROPS,Surface.SHADE,Glare.LIDDED,Sneer.FROWN,Wear.CORK),            // Flaschenhals
    BossLook(Corona.WAVES,Surface.BANDS,Glare.SHARP,Sneer.EDGE,Wear.CAPTAIN),           // Käpt'n Kritischer Pfad
    BossLook(Corona.PETALS,Surface.SPOTS,Glare.UNEVEN,Sneer.ZIGZAG,Wear.PENCIL),        // Frau Änderungswunsch
    BossLook(Corona.DOUBLE,Surface.PLAIN,Glare.LIDDED,Sneer.ZIGZAG,Wear.HALO),          // Abnahmegeist
    BossLook(Corona.CRYSTAL,Surface.SPOTS,Glare.SHARP,Sneer.SLANT,Wear.WIZARD),         // Abo-Kadabra
    BossLook(Corona.RAYS,Surface.PLAIN,Glare.LIDDED,Sneer.FLAT,Wear.SCHOLAR),           // Professor Stichprobe
    BossLook(Corona.FLAMES,Surface.RIM,Glare.SHARP,Sneer.EDGE,Wear.FEATHERS),           // Datenelster
    BossLook(Corona.GEAR,Surface.BANDS,Glare.SLIT,Sneer.FROWN,Wear.MOUSTACHE,true),     // Baron Backup
    BossLook(Corona.PETALS,Surface.SHADE,Glare.SHARP,Sneer.FANG,Wear.BERET),            // Tarif Tanja
    BossLook(Corona.RAYS,Surface.RIM,Glare.SLIT,Sneer.EDGE,Wear.TIE)                    // Geschäftsführung
)
/** The examination board and anyone unknown keep the plain face. */
private val plainLook=BossLook(Corona.WAVES,Surface.PLAIN,Glare.GRIM,Sneer.FLAT,Wear.NONE)
internal fun lookOf(id:Int)=bossLooks.getOrNull(id) ?: plainLook

private val coronaPaths=HashMap<Int,Path>()
/** The outline of a corona around (50, 50). Compiled once per rival; the number of tips differs too. */
internal fun coronaOf(id:Int)=coronaPaths.getOrPut(id) {
    val kind=lookOf(id).corona
    val tips=when(kind) {
        Corona.WAVES,Corona.DOUBLE->5+id.mod(7)
        Corona.FLAMES->9+id.mod(3)
        Corona.RAYS->11+id.mod(3)
        Corona.PETALS->8+id.mod(4)
        Corona.GEAR->9+id.mod(3)
        Corona.DROPS->8+id.mod(3)
        Corona.CRYSTAL->7+id.mod(3)
    }
    Path().apply {
        val n=360
        for(i in 0..n) {
            val theta=2*PI*i/n
            val share=(theta*tips/(2*PI)).mod(1.0)
            val tent=1-abs(2*share-1)
            val radius=when(kind) {
                Corona.WAVES,Corona.DOUBLE->40+(4+id.mod(4))*cos(theta*tips)
                Corona.FLAMES->36.5+11.5*share.pow(1.7)
                Corona.RAYS->36.5+(if((theta*tips/(2*PI)).toInt()%2==0)11.5 else 6.5)*tent
                Corona.PETALS->37+8*sin(PI*share).pow(.7)
                Corona.GEAR->38+7.5*((tent-.32)/.2).coerceIn(0.0,1.0)
                Corona.DROPS->38+1.4*cos(theta*tips)
                Corona.CRYSTAL->37+10.0*tent
            }
            val x=(50+radius*cos(theta)).toFloat()
            val y=(50+radius*sin(theta)).toFloat()
            if(i==0)moveTo(x,y) else lineTo(x,y)
        }
        close()
        if(kind==Corona.DROPS)repeat(tips) { i->
            val a=2*PI*(i+.5)/tips
            val r=if(i%2==0)3.4f else 2.3f
            addOval(Rect(Offset((50+44.5*cos(a)).toFloat(),(50+44.5*sin(a)).toFloat()),r))
        }
    }
}

private fun line(w:Float)=Stroke(w,cap=StrokeCap.Round,join=StrokeJoin.Round)
private fun DrawScope.oval(x:Float,y:Float,w:Float,h:Float,c:Color)=drawOval(c,Offset(x,y),Size(w,h))
private fun DrawScope.box(x:Float,y:Float,w:Float,h:Float,r:Float,c:Color)=drawRoundRect(c,Offset(x,y),Size(w,h),CornerRadius(r))

private val disc=Path().apply { addOval(Rect(Offset(50f,50f),34f)) }
/** Markings on the disc. They keep clear of the forehead, where the crest sits. */
internal fun DrawScope.bossSkin(skin:Surface,color:Color) {
    val face=lerp(color,artMilk,.32f)
    val deep=lerp(face,color,.75f)
    clipPath(disc) {
        when(skin) {
            Surface.PLAIN->Unit
            Surface.BANDS->for((y,w) in listOf(76f to 3.4f,82f to 2.6f))
                drawArc(deep,20f,140f,false,Offset(12f,y-44f),Size(76f,48f),style=Stroke(w))
            Surface.SPOTS->for((x,y,r) in listOf(Triple(24f,35f,3.6f),Triple(29.5f,29f,1.9f),Triple(75f,34f,2.6f),Triple(62f,79f,3.2f),Triple(36f,78f,2.2f)))
                drawCircle(deep,r,Offset(x,y))
            Surface.SHADE->drawPath(Path().apply { addOval(Rect(Offset(50f,50f),34f));addOval(Rect(Offset(44f,43f),35f));fillType=androidx.compose.ui.graphics.PathFillType.EvenOdd },deep)
            Surface.RIM->drawCircle(deep,31.2f,Offset(50f,50f),style=Stroke(1.9f))
        }
    }
}

private val visor=Path().apply { addOval(Rect(27f,47f,73f,64f)) }
/** Both eyes with their heavy brows; [gaze] shifts them sideways. */
internal fun DrawScope.bossEyes(glare:Glare,eye:Color,blink:Boolean,gaze:Float) {
    for(i in 0..1) {
        val side=if(i==0)1f else -1f
        val c=Offset((if(i==0)39f else 61f)+gaze,56f)
        // Eye-local coordinates: x grows towards the nose on both sides.
        fun at(x:Float,y:Float)=Offset(c.x+side*x,c.y+y)
        val (w,h)=when(glare) {
            Glare.GRIM->6f to 9f
            Glare.SLIT->10f to 5f
            Glare.UNEVEN->if(i==0)8f to 10.5f else 5f to 7f
            Glare.LIDDED->8f to 8.5f
            Glare.SHARP->9f to 9f
        }
        if(blink)box(c.x-w/2,c.y-1f,w,2f,1f,eye)
        else if(glare==Glare.SHARP)drawPath(Path().apply {
            val a=at(-5f,-3.4f);val b=at(4.6f,1.4f);val d=at(-1f,4.8f);val e=at(-5.4f,1.6f)
            moveTo(a.x,a.y);lineTo(b.x,b.y);quadraticTo(d.x,d.y,e.x,e.y);close()
        },eye)
        else box(c.x-w/2,c.y-h/2,w,h,minOf(w,h)/2,eye)
        if(!blink && glare==Glare.LIDDED)drawCircle(artInk,1.7f,at(1.2f,1.4f))
        // The top of each eye is cut off, steeper or flatter, with a brow along the cut.
        val (outer,inner)=when(glare) {
            Glare.GRIM->-6.6f to -1.8f
            Glare.SLIT->-3.4f to -1f
            Glare.UNEVEN->if(i==0)-6.4f to -3f else -5.2f to -.6f
            Glare.LIDDED->-2.6f to -1f
            Glare.SHARP->-6f to -.8f
        }
        val reach=if(glare==Glare.SLIT)6.4f else 5.2f
        val p=at(-reach,outer);val q=at(reach,inner)
        if(glare!=Glare.SHARP)clipPath(visor) {
            drawPath(Path().apply { moveTo(p.x,40f);lineTo(q.x,40f);lineTo(q.x,q.y);lineTo(p.x,p.y);close() },artLoft)
        }
        drawLine(eye,p,q,if(glare==Glare.LIDDED)3.2f else if(glare==Glare.SLIT)2.2f else 2.7f,StrokeCap.Round)
    }
}

/** A star that has its colours back remembers how to laugh. */
internal fun DrawScope.gladFace(eye:Color) {
    for(x in listOf(39f,61f))drawArc(eye,200f,140f,false,Offset(x-5.6f,52f),Size(11.2f,9.5f),style=line(3f))
    drawPath(Path().apply { moveTo(44f,63.6f);quadraticTo(50f,65.2f,56f,63.6f);quadraticTo(50f,73f,44f,63.6f);close() },artMilk)
}

internal fun DrawScope.bossMouth(sneer:Sneer) {
    val ink=artMilk
    when(sneer) {
        Sneer.FLAT->drawPath(Path().apply { moveTo(45f,67f);quadraticTo(50f,65f,55f,67f) },ink,style=line(1.75f))
        Sneer.FROWN->drawArc(ink,200f,140f,false,Offset(44.5f,64.5f),Size(11f,7f),style=line(1.7f))
        Sneer.EDGE->drawPath(Path().apply { moveTo(44.5f,67.7f);lineTo(47.5f,65.4f);lineTo(52.5f,65.4f);lineTo(55.5f,67.7f) },ink,style=line(1.6f))
        Sneer.ZIGZAG->drawPath(Path().apply { moveTo(43.5f,67.4f);for(k in 1..5)lineTo(43.5f+2.6f*k,if(k%2==1)65.2f else 67.4f) },ink,style=line(1.5f))
        Sneer.FANG->{
            drawPath(Path().apply { moveTo(43.5f,65.2f);quadraticTo(50f,67.8f,56.5f,65.2f) },ink,style=line(1.6f))
            drawPath(Path().apply { moveTo(45.8f,66.1f);lineTo(49f,66.7f);lineTo(47.6f,69.6f);close() },ink)
        }
        Sneer.SLANT->drawPath(Path().apply { moveTo(44.5f,67.4f);quadraticTo(50f,67.6f,55.8f,64.6f) },ink,style=line(1.75f))
    }
}

private val gold=Color(0xffffcf6b)
private val cloth=Color(0xff2b2547)
/** Things behind the star: arms, ears and whatever reaches out from under the corona. */
internal fun DrawScope.bossBack(look:BossLook,color:Color,phase:Float) {
    val dark=lerp(color,artInk,.38f)
    val sway=sin(phase*2*PI.toFloat())
    when(look.wear) {
        Wear.ARMS->for(i in 0..5) {
            val a=20f+28f*i
            rotate(a+3f*sway*(if(i%2==0)1 else -1),Offset(50f,50f)) {
                drawPath(Path().apply { moveTo(84f,50f);quadraticTo(98f,46f,101f,54f);quadraticTo(103f,61f,97f,60f) },dark,style=line(5.5f))
            }
        }
        Wear.EARS->for(x in listOf(20f,80f)) {
            drawCircle(dark,12.5f,Offset(x,17f))
            drawCircle(lerp(color,artMilk,.45f),6.5f,Offset(x,18f))
        }
        Wear.TWIN->translate(41f+1.5f*sway,-36f) {
            drawPath(Path().apply { addPath(coronaOf(7)) }.scaled(.42f),dark)
            drawCircle(lerp(color,artMilk,.32f),14f,Offset(50f,50f))
            oval(39f,48f,22f,10f,artInk)
            for(x in listOf(45f,55f))drawCircle(lerp(color,artMilk,.4f),1.7f,Offset(x,53f))
        }
        Wear.FINS->for(s in listOf(1f,-1f))drawPath(Path().apply {
            val c=50f
            moveTo(c+s*36f,34f);quadraticTo(c+s*58f,24f+2f*sway,c+s*57f,38f);quadraticTo(c+s*52f,43f,c+s*57f,49f)
            quadraticTo(c+s*51f,53f,c+s*53f,61f);quadraticTo(c+s*44f,63f,c+s*36f,58f);close()
        },dark)
        Wear.FEATHERS->for((k,a) in listOf(-26f,-9f,8f).withIndex())rotate(a+2f*sway,Offset(50f,20f)) {
            drawPath(Path().apply { moveTo(46f,16f);quadraticTo(40f,-2f,50f,-14f+3f*k);quadraticTo(59f,-2f,54f,16f);close() },if(k==1)artMilk else dark)
        }
        Wear.CORK->{
            box(38f,-7f,24f,24f,4f,dark)
            box(41f,-13f,18f,10f,2.5f,Color(0xffd9a56b))
            box(36f,-3f,28f,5f,2.5f,lerp(color,artMilk,.45f))
        }
        Wear.PAPER->rotate(-5f+1.5f*sway,Offset(50f,14f)) {
            box(33f,-12f,34f,32f,1.6f,artMilk)
            for((y,w) in listOf(-6f to 22f,-1.5f to 26f,3f to 16f))box(37f,y,w,1.7f,.8f,Color(0xffa9a3c4))
        }
        else->Unit
    }
}
private fun Path.scaled(k:Float)=apply {
    transform(androidx.compose.ui.graphics.Matrix().apply { translate(50f,50f);scale(k,k);translate(-50f,-50f) })
}

/** What the rival wears, on top of corona and disc. Hats sit above the crest, so the trade stays readable. */
internal fun DrawScope.bossProp(look:BossLook,color:Color,phase:Float) {
    val dark=lerp(color,artInk,.55f)
    val bright=lerp(color,artMilk,.5f)
    val sway=sin(phase*2*PI.toFloat())
    when(look.wear) {
        Wear.TOPHAT->rotate(11f+sway,Offset(50f,14f)) {
            box(39f,-15f,24f,28f,3f,cloth);box(39f,3f,24f,5.5f,0f,color);box(30f,10.5f,42f,5.5f,2.7f,cloth)
        }
        Wear.CROWN->rotate(-7f+sway,Offset(50f,14f)) {
            drawPath(Path().apply { moveTo(33f,15f);lineTo(30f,-3f);lineTo(40.5f,5f);lineTo(50f,-9f);lineTo(59.5f,5f);lineTo(70f,-3f);lineTo(67f,15f);close() },gold)
            for((x,y) in listOf(30f to -4f,50f to -10f,70f to -4f))drawCircle(artRose,2.6f,Offset(x,y))
            box(33f,11.5f,34f,4.5f,1.5f,lerp(gold,artInk,.22f))
        }
        Wear.ANTENNAS->for(s in listOf(-1f,1f)) {
            val tip=Offset(50f+s*25f+sway*1.6f,-9f)
            drawPath(Path().apply { moveTo(50f+s*13f,16f);quadraticTo(50f+s*12f,-3f,tip.x,tip.y) },dark,style=line(3.2f))
            // One contact is loose and sparks now and then.
            if(s<0 || phase.mod(.25f)<.17f)drawCircle(if(s<0)bright else gold,4.6f,tip) else star(tip,8.5f,gold)
        }
        Wear.BUNS->for(x in listOf(20f,80f)) {
            drawCircle(dark,10.5f,Offset(x,16f))
            for(k in listOf(-3.6f,0f,3.6f))drawLine(bright.copy(.7f),Offset(x-7f,16f+k),Offset(x+7f,16f+k),1f)
            for(k in listOf(-3.6f,0f,3.6f))drawLine(bright.copy(.7f),Offset(x+k,9f),Offset(x+k,23f),1f)
        }
        Wear.CAP->rotate(-6f,Offset(50f,14f)) {
            drawPath(Path().apply { moveTo(28f,15f);quadraticTo(30f,-7f,50f,-7f);quadraticTo(70f,-7f,72f,15f);close() },dark)
            box(18f,11.5f,55f,5f,2.5f,cloth);box(44f,-1f,12f,8f,2f,artHoney)
        }
        Wear.RINGS->for(s in listOf(-1f,1f)) {
            val x=50f+s*42f
            drawCircle(artInk.copy(.5f),7.2f,Offset(x,62f),style=Stroke(5.2f));drawCircle(gold,7.2f,Offset(x,62f),style=Stroke(3.2f))
            drawCircle(gold,5.4f,Offset(x+s*2f,73f+.8f*sway),style=Stroke(2.6f))
        }
        Wear.TIARA->{
            drawPath(Path().apply { moveTo(27f,19f);quadraticTo(38f,10f,43f,8f);lineTo(50f,-9f);lineTo(57f,8f);quadraticTo(62f,10f,73f,19f);quadraticTo(50f,6f,27f,19f);close() },artMilk)
            drawCircle(color,3.2f,Offset(50f,4f),style=Stroke(1.6f))
            for(x in listOf(37f,63f))drawCircle(artSky,1.9f,Offset(x,12f))
        }
        Wear.CURL->drawPath(Path().apply { moveTo(41f,15f);quadraticTo(42f,-8f,58f,-8f+sway);quadraticTo(69f,-5f,64f,4f);quadraticTo(58f,8f,56f,1f) },dark,style=line(7f))
        Wear.BOW->translate(0f,85f) {
            for(s in listOf(-1f,1f))drawPath(Path().apply { moveTo(50f,3f);lineTo(50f+s*17f,-6f+sway);quadraticTo(50f+s*20f,3f,50f+s*17f,12f+sway);close() },artRose)
            box(45.5f,-1f,9f,8.5f,3f,lerp(artRose,artInk,.35f))
        }
        Wear.PENCIL->rotate(-34f+sway,Offset(80f,28f)) {
            box(62f,24f,30f,6.5f,1f,gold);box(88f,24f,6f,6.5f,2f,artRose)
            drawPath(Path().apply { moveTo(62f,24f);lineTo(53f,27.2f);lineTo(62f,30.5f);close() },Color(0xffffe9c9))
            drawCircle(artInk,1.3f,Offset(54.5f,27.2f))
        }
        Wear.BALLS->{
            // A scale beam balanced on the head, tipping gently.
            rotate(6f*sway,Offset(50f,6f)) {
                drawLine(gold,Offset(14f,6f),Offset(86f,6f),3f,StrokeCap.Round)
                drawCircle(artRose,6.5f,Offset(16f,-1.5f));drawCircle(artSea,6.5f,Offset(84f,-1.5f))
            }
            drawPath(Path().apply { moveTo(50f,5f);lineTo(43f,16f);lineTo(57f,16f);close() },dark)
        }
        Wear.BAND->{
            drawArc(cloth,207f,126f,false,Offset(16.5f,14f),Size(67f,66f),style=Stroke(6.4f))
            drawArc(artRose,207f,126f,false,Offset(16.5f,14f),Size(67f,66f),style=Stroke(2.4f))
        }
        Wear.HEADSET->{
            drawArc(cloth,196f,148f,false,Offset(12f,10f),Size(76f,76f),style=Stroke(4.6f))
            for(x in listOf(8.5f,81.5f))box(x,43f,10f,18f,4.5f,cloth)
            drawPath(Path().apply { moveTo(14f,60f);quadraticTo(17f,78f,37f,76f) },cloth,style=line(2.6f));drawCircle(artRose,3f,Offset(38f,76f))
        }
        Wear.CAPTAIN->rotate(-5f,Offset(50f,12f)) {
            drawPath(Path().apply { moveTo(26f,6f);quadraticTo(22f,-10f,50f,-12f);quadraticTo(78f,-10f,74f,6f);close() },artMilk)
            box(29f,4f,42f,8f,1.5f,cloth)
            drawPath(Path().apply { moveTo(29f,12f);quadraticTo(50f,22f,71f,12f);close() },artInk)
            star(Offset(50f,3f),6.5f,gold)
        }
        Wear.HALO->translate(0f,1.8f*sway) {
            drawOval(gold.copy(.35f),Offset(28f,-9f),Size(44f,13f),style=Stroke(6.5f));drawOval(gold,Offset(28f,-9f),Size(44f,13f),style=Stroke(3f))
        }
        Wear.WIZARD->rotate(8f+sway,Offset(50f,14f)) {
            drawPath(Path().apply { moveTo(32f,14f);quadraticTo(44f,-4f,46f,-22f);quadraticTo(54f,-25f,62f,-17f);quadraticTo(55f,-14f,68f,14f);close() },cloth)
            oval(23f,9f,54f,9f,cloth);star(Offset(50f,1f),5f,gold);star(Offset(57f,-9f),3f,artMilk)
        }
        Wear.SCHOLAR->{
            drawPath(Path().apply { moveTo(50f,-12f);lineTo(82f,1f);lineTo(50f,14f);lineTo(18f,1f);close() },cloth)
            drawLine(gold,Offset(50f,1f),Offset(76f,5f),1.6f);drawLine(gold,Offset(76f,5f),Offset(76f+sway,17f),2.2f,StrokeCap.Round)
            for(x in listOf(39f,61f))drawCircle(gold,8.4f,Offset(x,56f),style=Stroke(1.9f))
            drawLine(gold,Offset(47.4f,55f),Offset(52.6f,55f),1.7f)
        }
        Wear.BERET->rotate(-9f,Offset(50f,14f)) {
            drawPath(Path().apply { moveTo(27f,14f);quadraticTo(12f,2f,38f,-5f);quadraticTo(66f,-13f,78f,4f);quadraticTo(80f,13f,69f,14f);close() },dark)
            box(29f,10.5f,42f,5f,2.5f,lerp(dark,artInk,.4f));drawLine(dark,Offset(47f,-6f),Offset(49f,-13f),3f,StrokeCap.Round)
        }
        Wear.TIE->{
            drawPath(Path().apply { moveTo(44.5f,79f);lineTo(55.5f,79f);lineTo(53f,85f);lineTo(47f,85f);close() },lerp(artRose,artInk,.35f))
            rotate(2.5f*sway,Offset(50f,84f)) { drawPath(Path().apply { moveTo(47f,85f);lineTo(53f,85f);lineTo(57f,102f);lineTo(50f,109f);lineTo(43f,102f);close() },artRose) }
        }
        Wear.MOUSTACHE->{
            for(s in listOf(-1f,1f))drawPath(Path().apply {
                moveTo(50f,72f);quadraticTo(50f+s*9f,68f,50f+s*15f,75f);quadraticTo(50f+s*20f,77f,50f+s*23f,70f+sway*.6f)
                quadraticTo(50f+s*23f,83f,50f+s*12f,81f);quadraticTo(50f+s*4f,80f,50f,75f);close()
            },cloth)
        }
        else->Unit
    }
    if(look.monocle) {
        drawCircle(gold,8.8f,Offset(61f,56f),style=Stroke(2.1f))
        drawPath(Path().apply { moveTo(69.5f,58f);quadraticTo(78f,70f,75f,82f+sway) },gold,style=line(1.3f))
    }
}
