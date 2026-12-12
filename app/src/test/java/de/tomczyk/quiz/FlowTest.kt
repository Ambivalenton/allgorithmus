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
class FlowTest {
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

    @Test fun trainingReviewAndSwitchingTheme() {
        settle()
        ui.runOnIdle { study.clearTest() }
        render("Start")
        ui.onNodeWithText("Runde planen").performClick()
        render("Builder")
        val m = study
        val card = m.state.cards.first { it.format == Format.MULTI }
        ui.runOnIdle { m.start(listOf(card),1) }
        render("Frage")
        card.right.forEach { ui.onNodeWithText(card.options[it].label).performClick() }
        ui.onNodeWithText("Sicher").performScrollTo().performClick()
        ui.onNodeWithText("Prüfen").performScrollTo().performClick()
        render("Feedback")
        ui.onNodeWithText("Richtig!").assertExists()
        ui.onNodeWithText("Zur Auswertung").performScrollTo().performClick()
        render("Ergebnis")
        check(m.state.round?.finished == true && m.state.session.single().score==100)
        ui.onNodeWithText("Zum Start").performClick()
        settle()
        ui.onNodeWithText("Verlauf").performClick()
        render("Verlauf")
        ui.onNodeWithText("Mehr").performClick()
        settle()
        ui.onNodeWithText("Dunkel").performClick()
        ui.onNodeWithText("Lernen").performClick()
        render("Dunkel")
        ui.onNodeWithText("Testdaten").performClick()
        render("Daten")
    }

    @Test fun termEntryAndExam() {
        settle()
        val m = study
        val card = m.state.cards.first { it.format==Format.TERM }
        ui.runOnIdle { m.start(listOf(card),1,Mode.EXAM) }
        settle()
        ui.onNode(hasSetTextAction()).performTextInput(card.solution.lowercase())
        ui.onNodeWithText("Prüfung abschließen").performScrollTo().performClick()
        settle()
        check(m.state.session.single().score==100 && m.state.round?.finished==true)
        ui.onNodeWithText("Zum Start").assertExists()
    }

    @Test fun firstStartReflectsBundledCatalog() {
        settle()
        if (Catalog(ui.activity).bundled) {
            check(study.state.sample && study.state.cards.size == 2120)
        } else {
            check(study.state.scope == null && study.state.cards.isEmpty())
            ui.onNodeWithText("Einrichten").performClick()
            settle()
            ui.onNodeWithText("Noch keine Datenquelle").assertExists()
        }
    }

    @Test fun flipAndSelfGrade() {
        settle()
        val m = study
        ui.runOnIdle { m.start(m.state.cards,1,Mode.FLASH) }
        settle()
        ui.onNodeWithText("Karte aufdecken").performScrollTo().performClick()
        ui.onNodeWithText("Gewusst").performScrollTo().performClick()
        settle()
        check(m.state.round?.finished == true && m.state.session.single().self)
    }
}
