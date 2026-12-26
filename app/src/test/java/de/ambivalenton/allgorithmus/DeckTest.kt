package de.ambivalenton.allgorithmus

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

/** The page of the card trainer: turning, swiping, the choice of subjects and the end of a stack. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeckTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    private val vm get()=ViewModelProvider(ui.activity)[Cabin::class.java]
    private fun settle(ms:Long=2500) { repeat(3) { ui.mainClock.advanceTimeBy(ms/3);ui.waitForIdle() } }
    private fun shot(name:String,view:android.view.View=ui.activity.window.decorView) = ui.runOnUiThread {
        val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(b))
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    private fun open(subjects:Set<String>) {
        ui.mainClock.autoAdvance=false
        ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);vm.ready }
        ui.runOnUiThread { vm.glossary=true;vm.anki=subjects }
        ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);vm.run!=null && Islands.idle }
        settle()
    }
    private fun booked(n:Int)=ui.waitUntil(20000) { ui.mainClock.advanceTimeBy(50);vm.mind.history.count { it.card }==n && !vm.busy }

    @Test fun aStackIsPlayedToTheEnd() {
        if("sample.db" !in org.robolectric.RuntimeEnvironment.getApplication().assets.list("").orEmpty())return
        open(setOf("BWL"))
        val start=vm.run!!
        check(start.cards.size>=DECK_MIN && start.cards.all { it.q.subject=="BWL" })
        shot("Anki-Karte")
        ui.onNodeWithTag("card-flip").performClick()
        ui.mainClock.advanceTimeBy(190);shot("Anki-Drehung")
        settle();shot("Anki-Rueckseite")
        // A short pull lets the card spring back.
        ui.onNodeWithTag("card").performTouchInput { down(center);repeat(6) { moveBy(androidx.compose.ui.geometry.Offset(10f,2f),40) };advanceEventTime(300);move();up() }
        settle()
        check(vm.run!!.queue==start.queue)
        ui.onNodeWithTag("card").performTouchInput { down(center);repeat(10) { moveBy(androidx.compose.ui.geometry.Offset(26f,4f),16) } }
        ui.mainClock.advanceTimeBy(60);shot("Anki-Wischen")
        ui.onNodeWithTag("card").performTouchInput { up() }
        ui.mainClock.advanceTimeBy(120)
        settle();booked(1)
        check(vm.run!!.queue==start.queue.drop(1) && vm.run!!.known==1)
        vm.mind.history.last().let { check(it.card && it.points==100 && it.grade==3 && it.id==start.cards[0].q.id) { "$it" } }
        // A missed card goes back under the pile.
        ui.onNodeWithTag("card").performTouchInput { swipeLeft(center.x,center.x-width*.7f,120) }
        ui.mainClock.advanceTimeBy(150);shot("Anki-Falsch")
        ui.mainClock.advanceTimeBy(260);shot("Anki-Darunter")
        settle();booked(2)
        check(vm.run!!.queue.last()==start.queue[1] && vm.run!!.queue.size==start.queue.size-1)
        // Quick taps are all booked, in order.
        while(vm.run!!.queue.size>1) { ui.onNodeWithTag("card-right").performClick();ui.mainClock.advanceTimeBy(40) }
        settle();shot("Anki-Letzte")
        check(vm.run!!.again)
        ui.onNodeWithTag("card-right").performClick()
        settle(4000);booked(start.cards.size+1)
        ui.onNodeWithTag("anki-done").assertExists()
        shot("Anki-Ergebnis")
        val log=vm.mind.history.filter { it.card }
        check(log.count { it.retry }==1 && log.zipWithNext().all { (a,b)->a.at<=b.at })
        vm.state.meta.let { check(it.deckCount==1 && it.decks.single().done && it.decks.single().known==start.cards.size-1) { "${it.decks}" } }
        // The answers count nowhere as solved questions.
        check(vm.mind.last.isEmpty())
    }

    /** The longest texts of the catalog on both sides, and the choice of subjects in its bubble. */
    private fun fits(name:String,look:Look=Look.DARK) {
        if("sample.db" !in org.robolectric.RuntimeEnvironment.getApplication().assets.list("").orEmpty())return
        ui.mainClock.autoAdvance=false
        ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);vm.ready }
        ui.runOnUiThread { vm.opt(look=look);vm.glossary=true }
        settle();ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);Islands.idle }
        settle()
        ui.onNodeWithTag("anki").performClick()
        settle()
        val root=ui.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest
        shot("Anki-$name-Auswahl",root.view.rootView)
        // Everything can be reached without scrolling, and the start key is in the bubble.
        val room=root.view.rootView.height
        for(subject in vm.mind.bank.filter { it.isCard }.map { it.subject }.distinct())ui.onNodeWithTag("anki-$subject").fetchSemanticsNode().let { n->
            check(n.boundsInRoot.height>=44*n.layoutInfo.density.density-1 && n.boundsInRoot.bottom<=room) { "$subject ${n.boundsInRoot}" }
        }
        ui.onNodeWithTag("anki-Netzwerke").performClick();ui.onNodeWithTag("anki-BWL").performClick()
        settle()
        ui.onNodeWithTag("anki-start").performClick()
        ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);vm.run!=null }
        check(vm.anki==setOf("Netzwerke","BWL") && vm.run!!.cards.all { it.q.subject in vm.anki!! })
        val cards=vm.mind.bank.filter { it.isCard }
        val worst=listOf(cards.maxBy { it.solution.length },cards.maxBy { q->q.solution.split(' ','-').maxOf { it.length } },cards.maxBy { it.sides().first.length+it.sides().second.length })
        ui.runOnUiThread { vm.run=vm.run!!.let { r->Run(worst.map { Drawn(it,Pull.DUE,false,1.0) }+Drawn(worst[2],Pull.DUE,true,1.0),r.size,r.subjects) } }
        settle()
        for(i in 0..3) {
            shot("Anki-$name-$i-vorn")
            ui.onNodeWithTag("card-flip").performClick();settle();shot("Anki-$name-$i-hinten")
            ui.onNodeWithTag("card-right").performClick();settle()
        }
        ui.onNodeWithTag("anki-done").assertExists()
    }
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun largeType()=fits("gross")
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi") fun smallPhone()=fits("schmal")
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.5f) fun smallPhoneWithHugeType()=fits("eng")
    @Test fun lightLook()=fits("hell",Look.LIGHT)
    @Test fun colourfulLook()=fits("bunt",Look.POP)

    /** Films the deal, a turn and both ways off the pile: STAGE_FILM=1 writes the frames to build/film-karten. */
    @Test fun theCardsMove() {
        if(System.getenv("STAGE_FILM")==null || "sample.db" !in org.robolectric.RuntimeEnvironment.getApplication().assets.list("").orEmpty())return
        ui.mainClock.autoAdvance=false
        ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);vm.ready }
        ui.runOnUiThread { vm.glossary=true }
        settle();ui.waitUntil(30000) { ui.mainClock.advanceTimeBy(50);Islands.idle }
        val folder=File("build/film-karten").also { it.deleteRecursively();it.mkdirs() }
        var n=0
        fun film(frames:Int) = repeat(frames) {
            ui.mainClock.advanceTimeBy(33)
            ui.runOnUiThread {
                val view=ui.activity.window.decorView
                val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                view.draw(Canvas(b))
                File(folder,"%04d.jpg".format(n++)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,92,it) }
                b.recycle()
            }
        }
        ui.runOnUiThread { vm.anki=emptySet() }
        ui.waitUntil(30000) { Thread.sleep(20);ui.mainClock.advanceTimeBy(1);vm.run!=null }
        film(54)
        fun card()=ui.onNodeWithTag("card")
        fun drag(way:Float) {
            card().performTouchInput { down(center) }
            repeat(9) { card().performTouchInput { moveBy(androidx.compose.ui.geometry.Offset(way*36f,6f),33) };film(1) }
            card().performTouchInput { up() }
        }
        card().performClick();film(40)
        drag(1f);film(30)
        card().performClick();film(34)
        drag(-1f);film(38)
        for(tag in listOf("card-right","card-flip","card-right")) { ui.onNodeWithTag(tag).performClick();film(28) }
    }
}
