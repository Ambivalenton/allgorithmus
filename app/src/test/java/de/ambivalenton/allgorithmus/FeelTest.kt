package de.ambivalenton.allgorithmus

import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
import android.os.VibrationEffect.Composition.PRIMITIVE_TICK
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Haptics: ticks that grow stronger, a landing knock, a fallback for simple motors, and both off switches. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class FeelTest {
    @Test fun ticksGrowStrongerAndRespectBothSwitches() {
        val activity=Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.getSharedPreferences("sound",0).edit().clear().commit()
        val view=activity.window.decorView
        val deck=SoundDeck(view)
        deck.enter()
        // Listen in at the actuator, as a phone with rich haptics would play it.
        val played=ArrayList<List<Triple<Int,Float,Int>>>()
        deck.compose={ played+=it;true }
        val scales=listOf(0f,.5f,1f).map { s-> deck.tick(s);played.last().single().also { check(it.first==PRIMITIVE_TICK) }.second }
        check(scales.zipWithNext().all { (a,b)->b>a } && scales.first()>0f && scales.last()==1f)
        deck.tick(.5f,heavy=true)
        check(played.last().single().first==PRIMITIVE_CLICK)
        deck.land(true)
        check(played.last().map { it.first }==listOf(PRIMITIVE_QUICK_RISE,PRIMITIVE_CLICK,PRIMITIVE_CLICK))
        check(played.last().map { it.third }.zipWithNext().all { (a,b)->b>a })
        deck.land(false)
        check(played.last().map { it.first }==listOf(PRIMITIVE_CLICK,PRIMITIVE_CLICK))
        deck.notch(.3f)
        check(played.last().single().let { it.first==PRIMITIVE_TICK && it.second<scales.last() })
        val count=played.size
        // The switch in the app silences every pattern.
        deck.setTouchOn(false)
        deck.tick(.2f);deck.land(true);deck.notch()
        check(played.size==count)
        // So does the system setting for touch feedback.
        deck.setTouchOn(true)
        Settings.System.putInt(activity.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,0)
        deck.tick(1f,heavy=true)
        check(played.size==count)
        // A simple motor gets the system's own clicks instead.
        Settings.System.putInt(activity.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,1)
        deck.compose={ false }
        deck.tick(.5f)
        check(shadowOf(view).lastHapticFeedbackPerformed()==HapticFeedbackConstants.CLOCK_TICK)
        deck.tick(.5f,heavy=true)
        check(shadowOf(view).lastHapticFeedbackPerformed()==HapticFeedbackConstants.CONTEXT_CLICK)
        deck.land(true)
        check(shadowOf(view).lastHapticFeedbackPerformed()==HapticFeedbackConstants.CONFIRM)
        deck.flip(true)
        check(shadowOf(view).lastHapticFeedbackPerformed()==HapticFeedbackConstants.TOGGLE_ON)
        deck.dispose()
    }
}
