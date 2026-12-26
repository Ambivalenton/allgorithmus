package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The small celebrations: every kind draws something, leaves the screen empty again and stays away with reduced motion. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CheerTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    private fun stage(calm:Boolean=false,content:@Composable BoxScope.()->Unit) {
        ui.mainClock.autoAdvance=true
        ui.runOnUiThread {
            ui.activity.setContent {
                val view=LocalView.current
                val deck=remember { SoundDeck(view) }
                CompositionLocalProvider(LocalSound provides deck) {
                    SpaceTheme(Look.DARK,calm) { Box(Modifier.fillMaxSize().background(Night),content=content) }
                }
            }
        }
        ui.waitForIdle()
        ui.mainClock.autoAdvance=false
    }
    private fun capture(name:String=""):Bitmap {
        lateinit var bitmap:Bitmap
        ui.runOnUiThread {
            val view=ui.activity.window.decorView
            bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            if(name.isNotEmpty())File(File("build/screens-extra").also { it.mkdirs() },"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
        return bitmap
    }
    private fun change(block:()->Unit) {
        ui.runOnUiThread { block();androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
        ui.waitForIdle()
        ui.mainClock.advanceTimeByFrame()
    }
    /** Pixels of the drawing on the plain night sky. */
    private fun ink(b:Bitmap):Int {
        val plain=b.getPixel(2,b.height/2)
        var n=0
        for(y in 0 until b.height step 4)for(x in 0 until b.width step 4)if(b.getPixel(x,y)!=plain)n++
        return n
    }

    @Test fun everyCheerPlaysOnceAndLeaves() {
        var show by mutableStateOf(-1 to 0)
        stage { if(show.first>=0)key(show) { Cheer(show.first,show.second,Pilot.entries[show.first%Pilot.entries.size],Modifier.matchParentSize()) } }
        for((variant,run) in listOf(0 to 1,1 to 1,2 to 1,4 to 2,7 to 5)) {
            change { show=variant to run }
            ui.mainClock.advanceTimeBy(620)
            check(ink(capture("Jubel-$variant-$run"))>40) { "Jubel $variant bleibt unsichtbar" }
            ui.mainClock.advanceTimeBy(1500)
            check(ink(capture())==0) { "Jubel $variant lässt etwas stehen" }
        }
    }
    @Test fun reducedMotionStaysStill() {
        var show by mutableStateOf(false)
        stage(true) { if(show)Cheer(1,5,Pilot.LUNA,Modifier.matchParentSize()) }
        change { show=true }
        ui.mainClock.advanceTimeBy(500)
        check(ink(capture())==0)
    }
    @Test fun theRocketLiftsOffAndCallsBack() {
        var show by mutableStateOf(false)
        var calls=0
        stage { if(show)Liftoff(Pilot.VEGA) { calls++;show=false } }
        change { show=true }
        ui.mainClock.advanceTimeBy(500);capture("Abgabe-1")
        ui.mainClock.advanceTimeBy(400);check(ink(capture("Abgabe-2"))>400)
        ui.mainClock.advanceTimeBy(1200)
        check(calls==1 && ink(capture())==0) { "$calls" }
    }
    @Test fun waitingAndSwitches() {
        var on by mutableStateOf(false)
        stage {
            Column(Modifier.padding(40.dp),verticalArrangement=Arrangement.spacedBy(30.dp)) {
                Orbiting()
                DropSwitch(on,"Test",Modifier.testTag("switch")) { on=it }
                DropSwitch(!on,"Gegenstück") {}
            }
        }
        ui.onNodeWithTag("switch").assertIsOff().performClick()
        ui.mainClock.advanceTimeBy(130);capture("Schalter")
        ui.mainClock.advanceTimeBy(900)
        ui.onNodeWithTag("switch").assertIsOn()
    }
}
