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
        ui.onNodeWithContentDescription("Quiz").performClick()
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
        ui.runOnIdle { m.go(Page.COACH) }
        settle()
        ui.onNodeWithText("Verlauf").performScrollTo().performClick()
        render("Verlauf")
        ui.runOnIdle { m.go(Page.SETTINGS) }
        settle()
        ui.onNodeWithText("Dunkel").performClick()
        ui.runOnIdle { m.go(Page.HOME) }
        render("Dunkel")
        ui.onNodeWithContentDescription("Profil").performClick()
        settle()
        ui.onNodeWithText("Homelab").performScrollTo().performClick()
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
            check(study.state.sample && study.state.cards.size == 2220)
        } else {
            check(study.state.scope == null && study.state.cards.isEmpty())
            ui.onNodeWithText("Einrichten").performClick()
            settle()
            ui.onNodeWithText("Noch keine Datenquelle").assertExists()
        }
    }

    @Test fun linkedCaseCanBeAnsweredOutOfOrder() {
        val m=study
        val cards=m.state.cards.filter { it.office==31 }.sortedBy { it.code }
        check(cards.size==6)
        ui.runOnIdle { m.study(cards,Mode.EXAM) }
        settle()
        ui.onNodeWithText("Sperrmüll digital · Unterlagen",substring=true).performClick()
        settle()
        ui.onNodeWithText("Teil 3").performClick()
        settle()
        check(m.state.round?.index==2)
        repeat(cards.size) {
            val current=m.state.round!!.current!!
            ui.runOnIdle { m.submit(current.key,"Vorschlag",emptySet(),2) }
            settle()
        }
        check(m.state.round!!.finished && m.state.session.map { it.key }.distinct().size==6)
        val a=m.state.session.first()
        check(a.self)
        ui.runOnIdle { m.assess(a,100,emptyList()) }
        settle()
        check(m.state.session.first().score==100)
    }

    @Config(sdk=[34],qualifiers="w320dp-h568dp-port-xhdpi")
    @Test fun planningWithLargeText() {
        val m=study
        ui.runOnIdle { m.calmSea(true);org.robolectric.RuntimeEnvironment.setFontScale(1.3f) }
        render("Schmal")
        ui.onNodeWithText("Anpassen",substring=true).performScrollTo().performClick()
        settle()
        ui.onNodeWithText("BWL").performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Bilanzierung").performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Rentabilität").performScrollTo().performClick()
        render("SchmalFilter")
        ui.onAllNodesWithText("WiSo")[0].performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Nach Lernbedarf").performScrollTo().performClick()
        render("SchmalFrage")
        check(m.state.round!!.cards.all { it.subject=="WiSo" || it.subject=="BWL" && it.topic in setOf("Rentabilität","Bilanzierung") })
        ui.runOnIdle { m.go(Page.PACKS) }
        render("SchmalPrompt")
        val layouts=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        ui.onNodeWithText("Angebotsvergleich",useUnmergedTree=true)
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val measured=layouts.single()
        check(measured.lineCount==1 && !measured.isLineEllipsized(0) &&
            measured.getLineEnd(0,visibleEnd=true)=="Angebotsvergleich".length)
        ui.runOnIdle { org.robolectric.RuntimeEnvironment.setFontScale(1f) }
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
