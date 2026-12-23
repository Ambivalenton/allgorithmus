package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import java.io.File
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The colour that comes back: how worlds fill, and that the liquid behaves. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ColourTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    private val light=Offset(-.62f,-.78f)

    private fun picture():Bitmap {
        val view=ui.activity.window.decorView
        return Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
    }
    private fun show(name:String,body:@Composable ()->Unit):Bitmap {
        ui.runOnUiThread { ui.activity.setContent { SpaceTheme(Look.DARK,true) { Box(Modifier.fillMaxSize().background(Night)) { body() } } } }
        ui.waitForIdle()
        return ui.runOnIdle { picture() }.also { b->
            File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    /** Mean saturation of a square of the picture. */
    private fun colour(b:Bitmap,cx:Float,cy:Float,r:Float):Float {
        val hsv=FloatArray(3);var sum=0f;var n=0
        for(x in -4..4)for(y in -4..4) {
            android.graphics.Color.colorToHSV(b.getPixel((cx+x*r/4).toInt(),(cy+y*r/4).toInt()),hsv)
            sum+=hsv[1];n++
        }
        return sum/n
    }

    /** Every kind of world, from grey to full: colour stands only below the surface. */
    @Test fun worldsFillFromTheBottom() {
        val kinds=listOf(Stop.SMALL to Subject.BWL,Stop.BIG to Subject.PROJEKTE,Stop.ICE to Subject.NETZWERKE,Stop.DWARF to Subject.WISO)
        val levels=listOf(0f,.33f,.66f,1f)
        val b=show("Farben-Welten") {
            Canvas(Modifier.fillMaxSize()) {
                kinds.forEachIndexed { row,(kind,subject)->
                    levels.forEachIndexed { i,level->
                        val o=Offset(size.width*(i+.5f)/4,size.height*(row+.5f)/5)
                        world(o,size.width*.095f,kind,subject.color,light,kind==Stop.BIG,.2f,row*7+3,level,4f+row,Vessel())
                    }
                }
                levels.forEachIndexed { i,level->
                    val o=Offset(size.width*(i+.5f)/4,size.height*4.5f/5)
                    revived(o,size.width*.09f,level,3f,Vessel(),null,paints(Stop.SUN,rivalColor(4))) { boss(o,size.width*.09f,4,spin=.1f,glad=level>=1f) }
                }
            }
        }
        for(row in kinds.indices) {
            val y=b.height*(row+.5f)/5
            val r=b.width*.095f
            val at=levels.indices.map { i->colour(b,b.width*(i+.5f)/4,y+r*.6f,r*.2f) to colour(b,b.width*(i+.5f)/4,y-r*.6f,r*.2f) }
            check(at[0].first<.2f && at[0].second<.2f) { "Welt $row ist nicht grau: ${at[0]}" }
            check(at[1].first>at[1].second+.1f) { "Welt $row füllt sich nicht von unten: ${at[1]}" }
            check(at[3].first>.25f) { "Welt $row leuchtet nicht: ${at[3]}" }
        }
    }

    /** The liquid moves when something falls in, leans with the phone and always comes to rest. */
    @Test fun theLiquidSloshesAndSettles() {
        val f=Flood()
        var t=0f
        fun run(seconds:Float,tilt:Float=0f) { repeat((seconds*60).toInt()) { t+=1/60f;f.advance(t,tilt,0f) } }
        fun height()=(-10..10).maxOf { kotlin.math.abs(f.at(it/10f,0f,0f)) }
        run(.1f)
        check(height()==0f)
        f.splash(.2f,0f,1f,7)
        run(.12f)
        val hit=height()
        check(hit>.01f) { "Kein Spritzer: $hit" }
        run(8f)
        check(height()<hit*.1f && kotlin.math.abs(f.lean)<.02f) { "Kommt nicht zur Ruhe: ${height()} ${f.lean}" }
        run(6f,.5f)
        check(f.lean in .4f..(.6f))
        // A long pause, as after a stay in another app, must not throw the liquid about.
        t+=600f;f.advance(t,0f,1f)
        check(height()<.4f)
    }

    /** From the pilot's hands into the world: written as single frames with STAGE_FILM. */
    @Test fun aRightAnswerFillsTheWorld() {
        val film=System.getenv("STAGE_FILM")!=null
        ui.mainClock.autoAdvance=false
        for(kind in listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF,Stop.SUN)) {
            val v=(1..60).map { voyage(it,Pilot.entries[it%7],Tour.ENDLESS,0,emptySet(),0L,"c$it$kind") }.first { x->kind==Stop.SUN || x.here.bodies.any { it.kind==kind } }
            val body=v.here.bodies.firstOrNull { it.kind==kind }
            val fight=mutableStateOf(Fight(kind,200.0,4,4,3,emptyList(),emptyList(),rival=if(body==null)4 else -1,subject=body?.subject?.title ?: "",site=body?.index ?: -1,score=50.0))
            var from=0
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night).padding(16.dp)) {
                    FightStage(v.copy(fight=fight.value,phase=Phase.FIGHT,stop=if(body==null)2 else 0),fight.value,StageFrame(358.dp,436.dp,1f))
                } } }
            } }
            val folder=File("build/film-farben").also { it.mkdirs() }
            fun run(frames:Int) { repeat(frames) {
                ui.mainClock.advanceTimeBy(if(film)50 else 100)
                if(film)ui.runOnUiThread {
                    val whole=picture()
                    val b=Bitmap.createBitmap(whole,0,0,whole.width,740)
                    File(folder,"$kind-%03d.jpg".format(from++)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,88,it) }
                }
            } }
            fun score(x:Double) { ui.runOnUiThread { fight.value=fight.value.copy(score=x,turns=fight.value.turns-1);Snapshot.sendApplyNotifications() } }
            run(8)
            score(120.0);run(50)
            score(200.0);run(70)
        }
    }
}
