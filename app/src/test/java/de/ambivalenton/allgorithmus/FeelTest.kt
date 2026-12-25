package de.ambivalenton.allgorithmus

import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
import android.os.VibrationEffect.Composition.PRIMITIVE_TICK
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import org.junit.Assert.assertEquals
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
        deck.finishGame(true)
        check(played.last().map { it.first }==listOf(PRIMITIVE_CLICK,PRIMITIVE_CLICK,PRIMITIVE_QUICK_RISE,PRIMITIVE_CLICK))
        check(played.last().zipWithNext().all { (a,b)->a.second<b.second })
        deck.notch(.3f)
        check(played.last().single().let { it.first==PRIMITIVE_TICK && it.second<scales.last() })
        val count=played.size
        // The switch in the app silences every pattern.
        deck.setTouchOn(false)
        deck.tick(.2f);deck.land(true);deck.notch();deck.finishGame(true)
        check(played.size==count)
        // So does the system setting for touch feedback.
        deck.setTouchOn(true)
        Settings.System.putInt(activity.contentResolver,Settings.System.HAPTIC_FEEDBACK_ENABLED,0)
        deck.tick(1f,heavy=true);deck.finishGame(true)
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

    @Test fun answersRotateSeparatelyWithoutRepeating() {
        val sounds=AnswerSounds(kotlin.random.Random(91))
        val correct=mutableListOf<Cue>()
        val wrong=mutableListOf<Cue>()
        repeat(112) {
            correct+=sounds.next(true)
            wrong+=sounds.next(false)
        }
        check(correct.all { it.role==CueRole.HIT } && wrong.all { it.role==CueRole.MISS })
        check(correct.chunked(16).all { it.distinct().size==16 })
        check(wrong.chunked(14).all { it.distinct().size==14 })
        check(correct.zipWithNext().none { it.first==it.second })
        check(wrong.zipWithNext().none { it.first==it.second })
        check(correct.intersect(wrong.toSet()).isEmpty())
        check(Cue.entries.map { it.resource }.distinct().size==78)
        check(Pilot.entries.map { it.signature }.distinct().size==7)
    }

    @Test fun everyEncounterAndTheOrbitHaveSeparateMusic() {
        val ctx=Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val files=(-1..SINGULARITY_ID).map { musicFor(it) }
        check(files.distinct().size==33)
        check(musicFor(-2)==R.raw.orbit_music && musicFor(32)==R.raw.orbit_music)
        check(musicFor(COMMISSION_ID)==R.raw.rival_30 && musicFor(SINGULARITY_ID)==R.raw.rival_31)
        val titles=ctx.resources.getStringArray(R.array.orbit_tracks)
        check(titles.size==files.size && titles.distinct().size==files.size)
        check(titles.all { it.isNotBlank() && "BPM" !in it && "/4" !in it })
        ctx.getSharedPreferences("sound",0).edit().clear().commit()
        val deck=SoundDeck(ctx.window.decorView)
        deck.selectTheme(4)
        deck.previewTheme(COMMISSION_ID)
        check(deck.resource==R.raw.rival_30)
        deck.selectTheme(SINGULARITY_ID)
        check(deck.resource==R.raw.rival_30)
        deck.previewTheme(null)
        check(deck.resource==R.raw.rival_31 && !deck.music)
        deck.dispose()
    }

    /** Compounds break at their seam first, so names of goods and terms stay readable in narrow tiles. */
    @Test fun compoundsBreakAtTheirSeam() {
        fun show(w:String)=seam(w).replace('\u00AD','-')
        assertEquals("Werkzeug-kiste",show("Werkzeugkiste"))
        assertEquals("Kollaborations-diagramm",show("Kollaborationsdiagramm"))
        assertEquals("Beziehungs-marketing",show("Beziehungsmarketing"))
        assertEquals("Bezugsquellen-ermittlung",show("Bezugsquellenermittlung"))
        assertEquals("Paket",show("Paket"))
        assertEquals("SÜD und Süd","Süd",keyword("süd","Set Süd scheidet aus."))
        assertEquals("qhd",keyword("qhd","Set Süd scheidet aus."))
    }
    /** Solutions write their numbers like the tasks do. */
    @Test fun solutionsGroupThousands() {
        assertEquals("1.560",german("1560"));assertEquals("999",german("999"))
        assertEquals("12.345,5",german("12345.5"));assertEquals("0,25",german("0.25"));assertEquals("1.234.567",german("1234567"));assertEquals("-1.500",german("-1500"))
    }
    /** Long German words break between syllables, never inside "sch", "ch" or "ck", and short words stay whole. */
    @Test fun longWordsBreakBetweenSyllables() {
        fun show(w:String)=syllables(w).replace('\u00AD','-')
        assertEquals("Ta-schen-rech-ner",show("Taschenrechner"))
        assertEquals("An-pas-sungs-fort-bil-dung",show("Anpassungsfortbildung"))
        assertEquals("Be-rufs-schul-tag",show("Berufsschultag"))
        assertEquals("Zu-cker-ma-schi-ne",show("Zuckermaschine"))
        assertEquals("WLAN",show("WLAN"))
        assertEquals("Be-triebs-rat",show("Betriebsrat"))
        assertEquals("Wirt-schaft-lich-keit",show("Wirtschaftlichkeit"))
        assertEquals("Da-ten-schutz-grund-ver-ord-nung",show("Datenschutzgrundverordnung"))
        assertEquals("IT-Ar-beits-platz",show("IT-Arbeitsplatz"))
        for(w in listOf("Datenschutzgrundverordnung","Mitbestimmung","Sozialversicherung"))
            assertEquals(w,syllables(w).replace("\u00AD",""))
    }
}
