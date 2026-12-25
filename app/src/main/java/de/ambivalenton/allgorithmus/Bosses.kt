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
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * What tells the Allgorithmen of the suns apart. All of them are the same creature: a face behind a visor in the cog
 * of its works, with the sign of its trade on the forehead. None of them is angry, they only fell asleep. Each has its
 * own mix of cog and surface and wears one thing that goes with its name. Drawn in the 100-unit box of [allgorithmus].
 */

internal enum class Corona { WAVES, FLAMES, RAYS, PETALS, GEAR, DROPS, DOUBLE, CRYSTAL }
internal enum class Surface { PLAIN, BANDS, SPOTS, SHADE, RIM }
internal enum class Wear { NONE, TOPHAT, CROWN, ANTENNAS, ARMS, BUNS, CAP, TWIN, RINGS, TIARA, CURL, BOW, PENCIL, BALLS, BAND, EARS, FINS,
    PAPER, HEADSET, CORK, CAPTAIN, HALO, WIZARD, SCHOLAR, FEATHERS, MOUSTACHE, BERET, TIE }

internal class BossLook(val corona:Corona,val skin:Surface,val wear:Wear,val monocle:Boolean=false)

/** In the order of [rivals]. */
internal val bossLooks=listOf(
    BossLook(Corona.PETALS,Surface.RIM,Wear.TOPHAT,true),      // Graf Skonto
    BossLook(Corona.CRYSTAL,Surface.PLAIN,Wear.CROWN),          // Wünschdirwas
    BossLook(Corona.WAVES,Surface.SPOTS,Wear.ANTENNAS),       // Docktor Wackelkontakt
    BossLook(Corona.DROPS,Surface.SPOTS,Wear.ARMS),              // Lizenzkrake
    BossLook(Corona.GEAR,Surface.BANDS,Wear.BUNS),               // Sub-Netti
    BossLook(Corona.DOUBLE,Surface.SHADE,Wear.MOUSTACHE),       // Lord Latenz
    BossLook(Corona.WAVES,Surface.PLAIN,Wear.CAP),                // Ticketoni
    BossLook(Corona.PETALS,Surface.PLAIN,Wear.TWIN),             // Doppelmoppel
    BossLook(Corona.GEAR,Surface.RIM,Wear.RINGS),                 // Jochen Join
    BossLook(Corona.CRYSTAL,Surface.SHADE,Wear.TIARA),            // Gräfin NULL
    BossLook(Corona.FLAMES,Surface.PLAIN,Wear.CURL),             // Komma Kalle
    BossLook(Corona.PETALS,Surface.BANDS,Wear.BOW),            // Schleifenheinz
    BossLook(Corona.WAVES,Surface.RIM,Wear.PENCIL),               // Frau Freigabe
    BossLook(Corona.RAYS,Surface.BANDS,Wear.BALLS),              // Bilanzakrobatin
    BossLook(Corona.FLAMES,Surface.SHADE,Wear.BAND),              // Rudi Rendite
    BossLook(Corona.GEAR,Surface.PLAIN,Wear.BERET),             // Deckungsbeiträger
    BossLook(Corona.FLAMES,Surface.SPOTS,Wear.EARS),              // Abschreibär
    BossLook(Corona.DROPS,Surface.BANDS,Wear.FINS),             // Leasingsirene
    BossLook(Corona.GEAR,Surface.SHADE,Wear.PAPER),           // Faximilian
    BossLook(Corona.DOUBLE,Surface.RIM,Wear.HEADSET),             // Else ERP
    BossLook(Corona.DROPS,Surface.SHADE,Wear.CORK),            // Flaschenhals
    BossLook(Corona.WAVES,Surface.BANDS,Wear.CAPTAIN),           // Käpt'n Kritischer Pfad
    BossLook(Corona.PETALS,Surface.SPOTS,Wear.PENCIL),        // Frau Änderungswunsch
    BossLook(Corona.DOUBLE,Surface.PLAIN,Wear.HALO),          // Abnahmegeist
    BossLook(Corona.CRYSTAL,Surface.SPOTS,Wear.WIZARD),         // Abo-Kadabra
    BossLook(Corona.RAYS,Surface.PLAIN,Wear.SCHOLAR),           // Professor Stichprobe
    BossLook(Corona.FLAMES,Surface.RIM,Wear.FEATHERS),           // Datenelster
    BossLook(Corona.GEAR,Surface.BANDS,Wear.MOUSTACHE,true),     // Baron Backup
    BossLook(Corona.PETALS,Surface.SHADE,Wear.BERET),            // Tarif Tanja
    BossLook(Corona.RAYS,Surface.RIM,Wear.TIE)                    // Geschäftsführung
)
/** The examination board and anyone unknown keep the plain face. */
private val plainLook=BossLook(Corona.WAVES,Surface.PLAIN,Wear.NONE)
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

/** Asleep: two closed lids. The further [open], the more they lift, slowly and not quite together. */
internal fun DrawScope.drowsyFace(open:Float,eye:Color,t:Float) {
    val lift=(open*1.1f-.08f).coerceIn(0f,1f)
    for(i in 0..1) {
        val c=Offset(if(i==0)39f else 61f,56f)
        val h=9.5f*(lift+.10f*lift*sin(t*.9f+i*.7f)).coerceIn(0f,1f)
        if(h<1.6f)drawArc(eye,20f,140f,false,Offset(c.x-5.6f,c.y-4.2f),Size(11.2f,7.4f),style=line(2.6f))
        else {
            box(c.x-4.2f,c.y+4.6f-h,8.4f,h,min(4.2f,h/2),eye)
            drawLine(eye,Offset(c.x-5.4f,c.y+4.2f-h),Offset(c.x+5.4f,c.y+4.2f-h),2.2f,StrokeCap.Round)
            if(h>4f)drawCircle(Color.White.copy(.88f),min(1.5f,(h-4f)*.38f),Offset(c.x-1.3f,c.y+6.6f-h))
        }
    }
    // A sleeper breathes through a small round mouth, someone who wakes up begins to smile.
    if(lift<.12f)drawOval(artMilk.copy(.9f),Offset(48f,64.4f),Size(4f,2.6f+.9f*sin(t*1.1f)))
    else drawPath(Path().apply { moveTo(46f,65f);quadraticTo(50f,65f+3.4f*lift,54f,65f) },artMilk,style=line(1.7f))
}

/** Awake, and glad about it. */
internal fun DrawScope.gladFace(eye:Color) {
    for(x in listOf(39f,61f))drawArc(eye,200f,140f,false,Offset(x-5.6f,52f),Size(11.2f,9.5f),style=line(3f))
    drawPath(Path().apply { moveTo(44f,63.6f);quadraticTo(50f,65.2f,56f,63.6f);quadraticTo(50f,73f,44f,63.6f);close() },artMilk)
}

private val gold=Color(0xffffcf6b)
private val cloth=Color(0xff2b2547)
/** Things behind the cog: arms, ears and whatever reaches out from under it. */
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
            spectacles()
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
    if(look.monocle)monocle(sway)
}
/** What sits in front of the visor. [allgorithmus] draws the glass after the rest, so this comes once more on top of it. */
internal fun DrawScope.bossGlass(look:BossLook,phase:Float) {
    val sway=sin(phase*2*PI.toFloat())
    if(look.monocle)monocle(sway)
    if(look.wear==Wear.SCHOLAR)spectacles()
}
private fun DrawScope.spectacles() {
    for(x in listOf(39f,61f))drawCircle(gold,8.4f,Offset(x,56f),style=Stroke(1.9f))
    drawLine(gold,Offset(47.4f,55f),Offset(52.6f,55f),1.7f)
}
private fun DrawScope.monocle(sway:Float) {
    drawCircle(gold,8.8f,Offset(61f,56f),style=Stroke(2.1f))
    drawPath(Path().apply { moveTo(69.5f,58f);quadraticTo(78f,70f,75f,82f+sway) },gold,style=line(1.3f))
}
