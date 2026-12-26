package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Color as AColor
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Luna's expressions and the smiley the crew draws on the window. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FaceTest {
    private fun paint(w:Int,h:Int,name:String?=null,draw:DrawScope.()->Unit):Bitmap {
        val image=ImageBitmap(w,h)
        CanvasDrawScope().draw(Density(1f),LayoutDirection.Ltr,Canvas(image),Size(w.toFloat(),h.toFloat())) {
            drawRect(artLoft)
            draw()
        }
        val b=image.asAndroidBitmap()
        if(name!=null)File(File("build/screens-extra").also { it.mkdirs() },"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        return b
    }

    /** All eleven decorations and the weekly lights together, including the bare metal ring. */
    @Test fun noSeasonOrStreakCoversTheGlass() {
        val cell=336
        val zoom=10f
        val occasions=Feast.entries+listOf<Feast?>(null)
        val rows=(occasions.size+2)/3
        fun sheet(week:Boolean)=paint(cell*3,cell*rows,if(week)"Festfenster" else null) {
            occasions.forEachIndexed { i,feast->
                translate(cell*(i%3+.5f),cell*(i/3+.5f)) {
                    clipRect(-cell/2f,-cell/2f,cell/2f,cell/2f) {
                        scale(zoom,Offset.Zero) {
                            val p=Pilot.entries[i%Pilot.entries.size]
                            ship(p,1f,true) { cabin(p,Crew(),1f,true) }
                            windowTrim(feast,week,1f)
                        }
                    }
                }
            }
        }
        val plain=sheet(false)
        val lights=sheet(true)
        occasions.forEachIndexed { i,feast->
            val cx=cell*(i%3)+cell/2
            val cy=cell*(i/3)+cell/2
            var changed=0
            for(x in -124..124)for(y in -124..124) {
                if(plain.getPixel(cx+x,cy+y)==lights.getPixel(cx+x,cy+y))continue
                check(x*x+y*y>=(GLASS*zoom-1)*(GLASS*zoom-1)) { "$feast – Licht im Glas" }
                changed++
            }
            check(changed>240) { "$feast – Lichter fehlen" }
        }
        // Check the decoration itself on a uniform surface, independently of the cockpit underneath.
        val bare=paint(240,240) {}
        for(feast in Feast.entries)for(t in listOf(0f,1f,3.8f)) {
            val trim=paint(240,240) {
                translate(120f,120f) { scale(zoom,Offset.Zero) { windowTrim(feast,true,t) } }
            }
            for(x in -79..79)for(y in -79..79)if(x*x+y*y<=79*79) {
                check(trim.getPixel(120+x,120+y)==bare.getPixel(120+x,120+y)) { "$feast – Schmuck im Glas bei $x, $y" }
            }
        }
    }

    private val faces=Mood.entries.map { it to Pose() }+listOf(
        Mood.CALM to Pose().apply { blink=1f },Mood.CHEER to Pose().apply { blink=1f },
        Mood.CALM to Pose().apply { blink=1f;gasp=true },Mood.CALM to Pose().apply { gasp=true },
        Mood.CALM to Pose().apply { blink=.5f },Mood.FOCUS to Pose().apply { lookX=.65f;lookY=-.75f },
        Mood.HAPPY to Pose().apply { lookX=-1f },Mood.CALM to Pose().apply { lookX=1f;lookY=-.35f })

    private fun Bitmap.count(x:IntRange,y:IntRange,matches:(r:Int,g:Int,b:Int)->Boolean):Int {
        var n=0
        for(j in y)for(i in x) { val c=getPixel(i,j);if(matches(AColor.red(c),AColor.green(c),AColor.blue(c)))n++ }
        return n
    }
    private fun luna(mood:Mood,pose:Pose)=paint(400,400) { scale(4f,Offset.Zero) { pilotFigure(Pilot.LUNA,mood,.1f,pose) } }
    /** Pixels of the golden-green iris in the band of the eyes. */
    private fun iris(b:Bitmap)=b.count(116..284,140..200) { r,g,bl-> g>200 && r in 180..240 && bl in 90..150 }

    /** Closed eyes must never leave a glowing slit, open ones are bright and round. */
    @Test fun lunaClosesHerEyesGently() {
        for(mood in Mood.entries) {
            check(iris(luna(mood,Pose().apply { blink=1f }))==0) { "$mood: Lunas geschlossene Augen leuchten" }
            check(iris(luna(mood,Pose().apply { blink=1f;gasp=true }))==0) { "$mood: Lunas Augen leuchten beim Gähnen" }
            if(mood!=Mood.HAPPY)check(iris(luna(mood,Pose()))>200) { "$mood: Lunas Augen fehlen" }
        }
        val s=420
        paint(s*4,s*4,"Luna-Gesichter") {
            faces.forEachIndexed { i,(mood,pose)->
                translate(s*(i%4).toFloat(),s*(i/4).toFloat()) { scale(s/76f,Offset.Zero) { translate(-12f,-4f) { pilotFigure(Pilot.LUNA,mood,.1f,pose) } } }
            }
        }
    }

    private fun window(p:Pilot,drawn:Float)=Crew().also { crew->
        runBlocking {
            crew.near.snapTo(ASIDE_NEAR);crew.x.snapTo(ASIDE.x);crew.y.snapTo(ASIDE.y)
            crew.fog.snapTo(1f);crew.doodle.snapTo(drawn);crew.armR.snapTo(if(drawn<1f)88f else 160f)
        }
        crew.mood=if(drawn<1f)Mood.FOCUS else Mood.DELIGHT
    }.let { crew-> { scope:DrawScope-> with(scope) { ship(p,1f,true,0f) { cabin(p,crew,1f,true) } } } }

    /** The smiley grows from the round face over the eyes to the smile and stands clear in the mist for everyone. */
    @Test fun crewDrawsASmiley() {
        fun ink(drawn:Float)=paint(200,200) { drawRect(Color.White);smiley(Offset(100f,100f),80f,drawn,Color.Black) }
        fun dark(b:Bitmap,x:IntRange,y:IntRange)=b.count(x,y) { r,_,_-> r<100 }
        val eyes=60..140 to 55..95
        val smile=60..140 to 118..145
        check(dark(ink(0f),0..199,0..199)==0)
        val face=ink(.52f)
        check(dark(face,0..199,0..199)>2000 && dark(face,eyes.first,eyes.second)==0 && dark(face,smile.first,smile.second)==0)
        val seeing=ink(.75f)
        check(dark(seeing,eyes.first,eyes.second)>400 && dark(seeing,smile.first,smile.second)==0)
        check(dark(ink(1f),smile.first,smile.second)>600)
        val s=560
        paint(s*4,s*2,"Smiley") {
            (Pilot.entries.map { it to 1f }+(Pilot.LUNA to .7f)).forEachIndexed { i,(p,drawn)->
                translate(s*(i%4+.5f),s*(i/4+.5f)) { clipRect(-s/2f,-s/2f,s/2f,s/2f) { scale(s/22f,Offset.Zero) { window(p,drawn)(this) } } }
            }
        }
    }
}
