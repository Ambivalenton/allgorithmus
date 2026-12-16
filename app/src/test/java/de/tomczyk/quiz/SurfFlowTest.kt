package de.tomczyk.quiz

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SurfFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val study get() = ViewModelProvider(ui.activity)[Study::class.java]

    private fun settle() {
        val m = study
        ui.waitUntil(15000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            !m.loading && !m.busy
        }
        ui.waitForIdle()
    }

    @org.junit.Before fun freshSession() {
        settle()
        val m=study
        ui.runOnIdle {
            m.setRecall(false)
            m.chooseBoss(null)
            m.choosePilot(Pilot.FINN)
            m.appearance("Hell")
            if(m.state.sample)m.clearTest()
        }
        settle()
    }

    private fun render(name: String) {
        settle()
        ui.runOnIdle {
            val view = ui.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder = File("build/screens").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            bitmap.recycle()
        }
    }

    private fun tap(text: String) {
        ui.onNodeWithText(text).performScrollTo().performClick()
        settle()
    }

    @Test fun rideFromStartToBoss() {
        settle()
        val m=study
        ui.runOnIdle { m.appearance("Hell"); m.clearTest() }
        render("SurfStart")
        ui.runOnIdle { m.go(Page.SETTINGS) }
        settle()
        tap("Crew")
        render("SurfCrew")
        tap("Luna")
        check(m.pilot==Pilot.LUNA)
        render("SurfLuna")
        ui.onNodeWithText("Bosse").performClick()
        settle()
        render("SurfFleet")
        ui.onNodeWithText("Joker").performClick()
        settle()
        render("SurfChest")
        ui.onNode(hasSetTextAction()).performTextInput("rechensch")
        settle()
        ui.onNodeWithText("Rechenschieber").assertExists()
        ui.runOnIdle { m.back() }
        settle()
        tap("Spielen")
        render("SurfQ")
        for (i in 0..11) {
            var r=m.state.book.ride!!
            if (r.phase==Phase.DRAFT) {
                val hits=if(i==3)2 else 3
                ui.onNodeWithText("$hits von 3 richtig").assertExists()
                render("SurfDraft$i")
                if(i==3) {
                    val before=r.nextChoices
                    tap("Neu ziehen · 1× pro Lauf")
                    r=m.state.book.ride!!
                    check(r.redrawAt==3 && r.nextChoices.none {it in before})
                }
                val power=r.nextChoices.first()
                tap(power.title)
                r=m.state.book.ride!!
            }
            check(r.index==i && r.phase==Phase.QUESTION)
            if (i==3) render("SurfRain")
            if (i==6) render("SurfDeep")
            if (i==9) {
                ui.onNodeWithText("0 / 2 Treffer").assertExists()
                render("SurfBoss")
            }
            if (i==7) {
                ui.runOnIdle { m.back() }
                render("SurfPause")
                tap("Fortsetzen")
                check(r == m.state.book.ride)
            }
            val card=r.cards[i]
            if(i==2 || i==9) tap("Weiß ich nicht") else {
                if(card.options.isEmpty()) ui.onNode(hasSetTextAction()).performTextInput(card.solution)
                else card.right.forEach { tap(card.options[it].label) }
                if(r.wave!=1 || card.format!=Format.SINGLE) tap("Antwort prüfen")
            }
            check(m.state.book.ride!!.phase==Phase.FEEDBACK)
            if (i==11) render("SurfHit")
            tap(when {i==11 -> "Zur Auswertung"; i%3==2 -> "Joker wählen"; else -> "Weiter"})
        }
        render("SurfResult")
        val end=m.state.book
        check(end.best>0 && end.runs==1 && end.victories==1 && end.ride?.wrong?.size==2)
        check(m.state.history.size==12 && m.state.pending==0)
        check(end.masters==setOf(Boss.VORTEX))
        check(end.seen.size==3 && end.sailed==setOf(Pilot.LUNA) && end.beaten==setOf(Boss.VORTEX))
        // Use the same application context and IO dispatcher as on a cold start.
        ui.runOnIdle { m.load() }
        settle()
        val restored=m.state.book
        org.junit.Assert.assertEquals(end.copy(ride=null),restored.copy(ride=null))
        val r=checkNotNull(restored.ride)
        val expected=checkNotNull(end.ride)
        org.junit.Assert.assertEquals(expected.index,r.index)
        org.junit.Assert.assertEquals(expected.redrawAt,r.redrawAt)
        org.junit.Assert.assertEquals(expected.picks,r.picks)
        org.junit.Assert.assertEquals(expected.attempts.size,r.attempts.size)
        r.attempts.forEachIndexed { index,a -> org.junit.Assert.assertEquals(expected.attempts[index],a) }
        org.junit.Assert.assertEquals(expected,r)
        tap("Noch ein Wellenritt")
        check(m.state.book.ride?.score?.points==0 && m.state.book.best==end.best)
        ui.runOnIdle { m.back(); m.appearance("Dunkel") }
        render("SurfDark")
    }
}
