package de.tomczyk.lunaut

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
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val vm get()=ViewModelProvider(ui.activity)[Cabin::class.java]
    private fun settle() {
        val cabin=vm
        ui.waitUntil(30000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            check(cabin.issue==null){cabin.issue!!}
            cabin.ready && !cabin.busy
        }
        ui.waitForIdle()
    }
    private fun step(block:Cabin.()->Unit) {
        val m=vm
        ui.runOnIdle { m.block() }
        settle()
    }
    private fun tap(text:String) {
        ui.onNodeWithText(text).performScrollTo().performClick()
        settle()
    }
    private fun render(name:String) {
        settle()
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder=File("build/screens").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
            bitmap.recycle()
        }
    }
    @org.junit.After fun cleanup() {
        settle()
        step { retire() }
        for(table in listOf("state","pack","log"))vm.ledger.writableDatabase.delete(table,null,null)
    }
    @Test fun firstStartReflectsBundledCatalog() {
        settle()
        val sample="sample.db" in ui.activity.assets.list("").orEmpty()
        check(vm.mind.bank.size==if(sample)5400 else 0){"count=${vm.mind.bank.size} packs=${vm.packs.size}"}
        check(vm.state.flight==null)
        ui.onNodeWithText(if(sample)"Reise starten" else "Katalog fehlt").assertExists()
        render(if(sample)"Home" else "OhneKatalog")
    }
    @Test fun dossierShowsAttachmentAndKeepsOrder() {
        settle()
        step { filter=Filter(Mode.CASE,file="E01");quiz() }
        check(vm.state.round!!.ids==List(10){"E01$it"})
        ui.onNodeWithText("Anlage").assertExists()
        render("Fallakte")
    }
    @Test fun packsStayLocalAndCanBeDisabled() {
        settle()
        val sample=vm.mind.promptFor().substringAfter("eigene passende Fälle.\n")
        step { inspect(sample) }
        val count=vm.preview!!.exercises.size
        check(count>0)
        step { adopt() }
        check(vm.packs.single().active)
        val pack=vm.packs.single()
        step { quiz() }
        check(vm.state.round!!.ids.all { it.startsWith("local-") })
        step { endQuiz() }
        step { toggle(pack) }
        check(vm.mind.bank.none { it.id.startsWith("local-") })
        step { toggle(vm.packs.single()) }
        check(vm.mind.bank.count { it.id.startsWith("local-") }==count)
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun narrowMoonAndTimeout() {
        settle()
        val seed=(0..200).first { Moon.LAB in galaxy(it,1).worlds[0].moons }
        step { launch(Pilot.VEGA,seed) }
        render("Schmal")
        val m=vm.state.flight!!.map.worlds[0].moons.indexOf(Moon.LAB)
        step { land(0,m) }
        val puzzle=vm.state.flight!!
        render("Byte")
        step { unlock(puzzle.cipher) }
        check(vm.state.flight!!.money==30 && vm.state.round!!.ids.size==1)
        step { aid(397) }
        step { answer(state.round!!,"",emptySet(),true,15000) }
        step { next() }
        check(vm.state.flight!!.trail==mapOf(0 to m))
        step { filter=Filter(timer=true,count=1);quiz() }
        val r=vm.state.round!!
        step { answer(r,mind.byId.getValue(r.current!!).solution,emptySet(),true,r.clock*1000L) }
        check(vm.state.round!!.expired && vm.state.round!!.correct==0)
    }
    @Test fun travelShopAndQuiz() {
        settle()
        step {launch(Pilot.LUNA,827)}
        render("Map")
        tap("Im Shop landen")
        render("Shop")
        step { move(state.flight!!.let { it.buy(it.offers.first()) }) }
        tap("Weiter · 2 Aufgaben")
        render("Mission")
        repeat(2) {
            val r=vm.state.round!!
            val q=vm.mind.byId.getValue(r.current!!)
            if(r.index in r.typed)ui.onNodeWithTag("answer").performTextInput(q.solution)
            else q.right.forEach {ui.onNodeWithTag("option-$it").performScrollTo().performClick()}
            tap("Prüfen")
            check(vm.state.round!!.results.last()==100)
            render("Score")
            tap(if(it==0)"Weiter" else "Zur Sternenkarte")
        }
        check(vm.state.flight!!.trail==mapOf(0 to -1))
        step {move(state.flight!!.copy(trail=mapOf(0 to -1,1 to 0,2 to -1)))}
        render("Boss")
        tap("Herausfordern")
        render("Fight")
        check(vm.state.round!!.current=="K000")
        repeat(3) {
            step { val r=state.round!!;answer(r,mind.byId.getValue(r.current!!).solution,emptySet(),true,15000) }
            step { next() }
        }
        check(vm.state.flight!!.cleared)
        tap("Ins nächste System")
        check(vm.state.flight!!.sector==2)
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("Quiz")
        step { filter=Filter(Mode.RANDOM,subjects=setOf("Datenbanken"),count=2,recall=true) }
        tap("Quiz starten · 2")
        render("Recall")
        repeat(2) {
            tap("Weiß ich nicht")
            tap(if(it==0)"Weiter" else "Auswertung")
        }
        render("Review")
        check(vm.state.round!!.done)
        tap("Zum Quiz")
        ui.onNodeWithContentDescription("Lernprofil und Pakete").performClick()
        settle()
        render("Profil")
        check(vm.state.flight!!.sector==2)
        check(vm.mind.history.size==7)
        val expected=vm.state
        check(vm.ledger.read()==expected)
        step { ledger.close(); load() }
        check(vm.state==expected && vm.mind.history.size==7)
    }
}
