package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The liquid answers a finger: a resting touch swells the edge and lights the gas where the finger is, a full tap
 * makes the drop wobble, and clicks still arrive exactly once. With reduced motion the surface stays still.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiquidTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    private fun stage(calm:Boolean,clicks:()->Unit) {
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(Look.DARK,calm) {
                        var picked by remember { mutableIntStateOf(-1) }
                        Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                            Action("Kurs setzen",tint=Honey) { clicks() }
                            OptionTile(0,"Eine Nutzwertanalyse gewichtet die Kriterien.","A",
                                if(picked==0)Pick.CHOSEN else Pick.IDLE,0,"","option-0") { picked=0 }
                        }
                    }
                }
            }
        }
        ui.waitForIdle()
    }

    /** Bright pixels in a band of the screen, a rough measure of how much the gas glows there. */
    private fun glow(bitmap:Bitmap,x0:Int,x1:Int,y0:Int,y1:Int):Long {
        var sum=0L
        for(y in y0 until y1 step 2)for(x in x0 until x1 step 2) {
            val c=bitmap.getPixel(x,y)
            sum+=((c shr 16) and 255)+((c shr 8) and 255)+(c and 255)
        }
        return sum
    }

    private fun capture(name:String):Bitmap {
        lateinit var bitmap:Bitmap
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder=File("build/screens-extra").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        return bitmap
    }

    @Test fun touchSwellsAndTapWobbles() {
        var clicks=0
        stage(false) { clicks++ }
        ui.mainClock.autoAdvance=false
        val key=ui.onNodeWithText("Kurs setzen")
        val box=key.fetchSemanticsNode().boundsInRoot
        val rest=capture("LiquidRuhe")
        // A finger rests on the left part of the key.
        key.performTouchInput { down(Offset(width*.2f,height*.5f)) }
        ui.mainClock.advanceTimeBy(220)
        val held=capture("LiquidBeruehrt")
        // A small ripple of light answers the touch.
        var lit=0
        for(y in box.top.toInt()+12 until box.bottom.toInt()-12)for(x in box.left.toInt()+12 until box.right.toInt()-12) {
            val a=rest.getPixel(x,y);val b=held.getPixel(x,y)
            fun sum(c:Int)=((c shr 16) and 255)+((c shr 8) and 255)+(c and 255)
            if(sum(b)-sum(a)>40)lit++
        }
        check(lit>150) { "Die Berührung bleibt ohne Antwort: $lit Pixel" }
        // The finger slides to the right and lifts: one click, and the whole drop swings.
        key.performTouchInput { moveTo(Offset(width*.22f,height*.55f));up() }
        ui.mainClock.advanceTimeBy(70)
        capture("LiquidSchwingt")
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        check(clicks==1) { "Klick kam $clicks-mal an" }
        // An answer tile reacts the same way and still takes the choice.
        ui.onNodeWithTag("option-0").performTouchInput { down(Offset(width*.8f,height*.5f)) }
        ui.mainClock.autoAdvance=false
        ui.mainClock.advanceTimeBy(220)
        capture("LiquidAntwort")
        ui.onNodeWithTag("option-0").performTouchInput { up() }
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
    }

    /** Touching without clicking (the finger slides off and lifts) must not make the colours pulse on and off. */
    @Test fun abortedTouchDoesNotPulse() {
        var clicks=0
        stage(false) { clicks++ }
        ui.mainClock.autoAdvance=false
        val key=ui.onNodeWithText("Kurs setzen")
        val box=key.fetchSemanticsNode().boundsInRoot
        val x0=box.left.toInt()+4;val x1=box.right.toInt()-4;val y0=box.top.toInt()+4;val y1=box.bottom.toInt()-4
        key.performTouchInput { down(Offset(width*.3f,height*.5f)) }
        ui.mainClock.advanceTimeBy(400)
        key.performTouchInput { moveTo(Offset(width*.3f,height*4f));up() }
        // After the ripple has faded, the light inside the key only drifts slowly with the gas, frame by frame.
        ui.mainClock.advanceTimeBy(700)
        val samples=List(14) { ui.mainClock.advanceTimeBy(50);glow(capture("LiquidAbbruch"),x0,x1,y0,y1) }
        val steps=samples.zipWithNext { a,b->kotlin.math.abs(a-b).toDouble()/a }
        check(steps.max()<.03) { "Der Knopf pulsiert nach der Berührung: $steps" }
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        check(clicks==0) { "Ein abgebrochener Tipp darf nicht klicken" }
    }

    @Test fun reducedMotionKeepsTheSurfaceStill() {
        var clicks=0
        stage(true) { clicks++ }
        ui.mainClock.autoAdvance=false
        val key=ui.onNodeWithText("Kurs setzen")
        val box=key.fetchSemanticsNode().boundsInRoot
        val rest=capture("LiquidStillRuhe")
        key.performTouchInput { down(Offset(width*.2f,height*.5f)) }
        ui.mainClock.advanceTimeBy(220)
        val held=capture("LiquidStillBeruehrt")
        val fx=(box.left+box.width*.2f).toInt()
        val fy=(box.top+box.height*.5f).toInt()
        // Only the press itself may change the key a little; nothing lights up under the finger.
        check(glow(held,fx-24,fx+24,fy-24,fy+24)<=glow(rest,fx-24,fx+24,fy-24,fy+24)*1.05)
        key.performTouchInput { up() }
        ui.mainClock.autoAdvance=true
        ui.waitForIdle()
        check(clicks==1)
    }
}
