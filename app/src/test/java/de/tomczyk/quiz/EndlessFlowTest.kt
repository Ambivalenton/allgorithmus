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
class EndlessFlowTest {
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

    @Test fun chooseIslandCollectAndVisitShop() {
        settle()
        val m=study
        tap("Lossegeln")
        render("VoyageMap")
        tap("Schatzinsel")
        for(i in 0..2) {
            val v=requireNotNull(m.state.trip.active)
            val card=m.state.byKey.getValue(v.keys[i])
            if(i==0) {
                render("VoyageQuestion")
                tap("Freitext")
                render("VoyageWrite")
                ui.onNode(hasSetTextAction()).performTextInput(card.solution)
            } else if(card.options.isEmpty()) ui.onNode(hasSetTextAction()).performTextInput(card.solution)
            else card.right.forEach { tap(card.options[it].label) }
            tap("Antwort prüfen")
            check(m.state.trip.active!!.lastRight)
            if(i==0) {
                render("VoyageGain")
                ui.runOnIdle { m.load() }
                settle()
                check(m.state.trip.active!!.step==Stop.FEEDBACK)
            }
            tap(if(i<2)"Weiter" else "Belohnung wählen")
        }
        render("VoyageDraft")
        val item=m.state.trip.active!!.offers.first()
        tap(item.title)
        tap("Nachtmarkt")
        render("VoyageShop")
        val shop=m.state.trip.active!!
        val buy=shop.offers.first()
        tap(buy.title)
        check(m.state.trip.active!!.bag==listOf(item,buy))
        check(m.state.trip.active!!.shells==shop.shells-buy.cost)
        ui.runOnIdle { m.back() }
        settle()
        tap("Weiterspielen")
        check(m.state.trip.active!!.step==Stop.QUESTION && m.state.history.size==3)
    }

    @Test fun recoverSkontoThenResume() {
        val m=study
        fun drive(action:()->Unit) {
            ui.runOnIdle { action() }
            settle()
        }
        drive { m.voyage() }
        repeat(6) {
            val map=requireNotNull(m.state.trip.active)
            // Even a fork with only storm and studio has a path with three graded decisions.
            val next=map.paths.first { it!=Route.STUDIO }
            drive { m.route(map,next) }
            val dock=requireNotNull(m.state.trip.active)
            if(dock.buying)drive { m.collect(dock,null) }
            repeat(3) {
                val v=requireNotNull(m.state.trip.active)
                val c=m.state.byKey.getValue(v.keys[v.index])
                drive { m.solve(v,c.solution,emptySet()) }
                val feedback=requireNotNull(m.state.trip.active)
                check(feedback.lastRight)
                drive { m.sail(feedback) }
            }
            val reward=requireNotNull(m.state.trip.active)
            if(reward.step==Stop.REWARD)drive { m.collect(reward,null) }
        }
        val trip=requireNotNull(m.state.trip.active)
        check(trip.wave==7 && trip.step==Stop.MAP)
        drive { m.back() }
        drive { m.load() }
        check(m.state.trip.active==trip)
        render("Resume")
        tap("Weiterspielen")
        tap("Graf Skonto")
        render("Graf")
        ui.onNode(hasSetTextAction()).performTextInput("5409,60")
        tap("Antwort prüfen")
        render("Bon")
        ui.onNode(hasSetTextAction()).performTextInput("5400")
        tap("Bon prüfen")
        render("Skonto")
        ui.onNodeWithText("Summe    5.412 €").assertExists()
        check(m.state.history.last().score==0)
        check(m.state.history.last().trace.step.contains("richtig"))
        check(m.state.trip.active!!.hearts==trip.hearts)
        val snapshot=m.state.trip.active
        ui.runOnIdle { m.back() }
        settle()
        ui.runOnIdle { m.probe(m.state.coach.target!!) }
        settle()
        check(m.state.trip.active==snapshot)
        ui.runOnIdle { m.load() }
        settle()
        check(m.state.trip.active==snapshot)
    }

    @Test fun recallAndOpenResponse() {
        settle()
        val m=study
        val multi=m.state.cards.first { it.format==Format.MULTI }
        ui.runOnIdle { m.setRecall(true); m.start(listOf(multi),1) }
        settle()
        ui.onNodeWithText("Auswahl").assertDoesNotExist()
        ui.onNode(hasSetTextAction()).performTextInput(multi.solution)
        tap("Prüfen")
        check(m.state.checked?.score==100)
        tap("Zur Auswertung")
        val essay=m.state.cards.first { it.format==Format.TEXT }
        ui.runOnIdle { m.start(listOf(essay),1) }
        settle()
        ui.onNode(hasSetTextAction()).performTextInput("Eine eigene Lösung")
        tap("Mit Lösung vergleichen")
        tap("Teilweise")
        check(m.state.session.single().self && m.state.session.single().score==50)
    }
}
