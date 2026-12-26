package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.rememberTextMeasurer
import java.io.File
import org.junit.Before
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The help page: every topic can be reached and read on every screen, and every show plays all of its steps. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HelpTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    private var open by mutableStateOf(true)

    private fun stage(look:Look=Look.DARK,calm:Boolean=true,body:@Composable ()->Unit) {
        ui.runOnUiThread {
            ui.activity.setContent {
                val deck=LocalView.current.let { v->remember { SoundDeck(v) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(look,calm) { body() } }
            }
        }
        ui.waitForIdle()
    }
    @Before fun forget() { ui.activity.getSharedPreferences("help",android.content.Context.MODE_PRIVATE).edit().clear().commit() }
    private fun help(look:Look=Look.DARK,calm:Boolean=true)=stage(look,calm) { if(open)Help(story={}) { open=false } }
    /** Saves the topmost window. */
    private fun shoot(name:String):Bitmap {
        val root=ui.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as ViewRootForTest
        return ui.runOnUiThread<Bitmap> {
            val view=root.view.rootView
            Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { b->
                view.draw(android.graphics.Canvas(b))
                File(File("build/screens").also { it.mkdirs() },"Hilfe-$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
            }
        }
    }
    private fun box(tag:String)=ui.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
    /** No word on the page is cut off. */
    private fun whole(name:String) {
        for(node in ui.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult),useUnmergedTree=true).fetchSemanticsNodes()) {
            val found=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            ui.runOnUiThread { node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(found) }
            val layout=found.firstOrNull() ?: continue
            val text=layout.layoutInput.text.text
            check(layout.getLineEnd(layout.lineCount-1,true)>=text.trimEnd().length && (0 until layout.lineCount).none(layout::isLineEllipsized)) { "$name: abgeschnitten: $text" }
        }
    }
    private fun rests(topic:Topic) { ui.waitForIdle();ui.onNodeWithText(topic.text).assertIsDisplayed() }

    /** Goes from the chart through all topics and back. With [whole] nothing on a page may need scrolling. */
    private fun journey(name:String,look:Look=Look.DARK,whole:Boolean=true,shots:List<Topic> =Topic.entries) {
        help(look)
        val screen=ui.onAllNodes(isRoot()).onLast().fetchSemanticsNode().boundsInRoot
        val spots=Topic.entries.map { box("topic-${it.name}") }
        for((i,a) in spots.withIndex()) {
            check(a.left>=0 && a.right<=screen.right && a.bottom<=box("story").top) { "$name ${Topic.entries[i]}: $a in $screen" }
            for(b in spots.drop(i+1))check(!a.deflate(1f).overlaps(b.deflate(1f))) { "$name: $a und $b" }
        }
        shoot("$name-Karte")
        whole("$name Karte")
        ui.onNodeWithTag("topic-GOAL").performClick()
        for(topic in Topic.entries) {
            rests(topic)
            whole("$name $topic")
            check(box("show-${topic.name}").height>=screen.height*.2f) { "$name $topic: ${box("show-${topic.name}")}" }
            if(whole) {
                val scroll=ui.onNode(hasScrollAction() and hasAnyDescendant(hasText(topic.text)) and !hasTestTag("help-pager")).fetchSemanticsNode()
                check(scroll.config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange].maxValue()==0f) { "$name $topic scrollt" }
            }
            if(topic in shots)shoot("$name-${topic.name}")
            if(topic!=Topic.entries.last())ui.onNodeWithContentDescription("Weiter:",substring=true).performClick()
        }
        ui.onNodeWithContentDescription("Weiter:",substring=true).assertDoesNotExist()
        ui.onNodeWithContentDescription("Alle Themen").performClick()
        ui.waitForIdle()
        ui.onNodeWithTag("topic-SUN").performClick()
        rests(Topic.SUN)
        ui.onNodeWithContentDescription("Hilfe schließen").performClick()
        ui.waitForIdle()
        check(!open)
    }

    @Test fun everyTopicFitsOnePage()=journey("normal")
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun largeType()=journey("gross")
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi") fun smallPhone()=journey("schmal")
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.5f) fun smallPhoneWithHugeType()=journey("eng",whole=false,shots=listOf(Topic.GOAL,Topic.MODULES))
    @Test fun lightLook()=journey("hell",Look.LIGHT,shots=listOf(Topic.GOAL,Topic.POINTS,Topic.MODULES,Topic.PRACTICE,Topic.GLOSSARY))

    /** On its page a show runs by itself, a tap starts its next step at once, and a swipe turns the page. */
    @Test fun theShowsPlay() {
        ui.mainClock.autoAdvance=false
        help(calm=false)
        // The first picture of a new window is still empty.
        ui.mainClock.advanceTimeBy(2400);shoot("lebendig-Karte")
        ui.mainClock.advanceTimeBy(100);shoot("lebendig-Karte")
        ui.onNodeWithTag("topic-GOAL").performClick()
        ui.mainClock.advanceTimeBy(2400)
        val a=shoot("lebendig-1")
        ui.mainClock.advanceTimeBy(500)
        val b=shoot("lebendig-2")
        check(!a.sameAs(b)) { "Die Szene steht." }
        ui.onNodeWithTag("show-GOAL").performClick()
        ui.mainClock.advanceTimeBy(500)
        ui.onNodeWithTag("help-pager").performTouchInput { down(centerRight-percentOffset(.05f));moveBy(percentOffset(-.3f,0f));moveBy(percentOffset(-.15f,0f)) }
        ui.mainClock.advanceTimeBy(60)
        shoot("lebendig-Wischen")
        ui.onNodeWithTag("help-pager").performTouchInput { moveBy(percentOffset(-.3f,0f));up() }
        ui.mainClock.advanceTimeBy(2500)
        ui.onNodeWithText(Topic.POINTS.text).assertIsDisplayed()
        // Both topics were open long enough to count as read, and the chart remembers them.
        ui.onNodeWithContentDescription("Alle Themen").performClick()
        ui.mainClock.advanceTimeBy(2500)
        for(t in Topic.entries)ui.onNodeWithTag("topic-${t.name}").assert(
            if(t<=Topic.POINTS)hasStateDescription("Gelesen") else hasStateDescription("Gelesen").not())
        ui.onNodeWithContentDescription("Hilfe schließen").performClick()
        ui.mainClock.advanceTimeBy(1500)
        check(!open)
    }

    /** A page that has just been turned away takes everything with it: nothing of it may still stand in the next page and then vanish. */
    @Test @Config(qualifiers="w1400dp-h1450dp-port-mdpi") fun nothingStaysBehindWhenAPageIsTurned() {
        val left=StringBuilder()
        for(side in listOf(-.98f,.98f))for(topics in Topic.entries.chunked(5)) {
            fun picture(on:Boolean):Bitmap {
                stage {
                    val measurer=rememberTextMeasurer(64)
                    val props=remember { Props(measurer) }
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color(0xff101420))
                        val w=size.width/most
                        val h=size.height/5
                        if(on)for((row,topic) in topics.withIndex())for(step in 0 until topic.steps)
                            clipRect(step*w,row*h,(step+1)*w,(row+1)*h) {
                                // The page next door, a moment before the pager lets go of it.
                                inset((step+side)*w,row*h,size.width-(step+side+1)*w,size.height-(row+1)*h) { show(topic,Shot(step,.6f,3f+step*1.7f,side,0f),props) }
                            }
                    }
                }
                return shoot("Rand-${if(side<0)"links" else "rechts"}-${topics[0]}-$on")
            }
            val a=picture(true);val b=picture(false)
            val w=a.width/most;val h=a.height/5
            for((row,topic) in topics.withIndex())for(step in 0 until topic.steps) {
                val x=IntArray(w*h).also { a.getPixels(it,0,w,step*w,row*h,w,h) }
                val y=IntArray(w*h).also { b.getPixels(it,0,w,step*w,row*h,w,h) }
                fun far(p:Int,q:Int)=listOf(0,8,16).maxOf { kotlin.math.abs(((p shr it) and 255)-((q shr it) and 255)) }
                val worst=x.indices.maxOf { far(x[it],y[it]) }
                if(worst>16)left.append("$topic $step $side: $worst\n")
            }
        }
        check(left.isEmpty()) { "\n"+left }
    }

    private val most=Topic.entries.maxOf { it.steps }
    /** Every step knows which tokens light up with it. */
    @Test fun everyStepHasItsCue() { for(t in Topic.entries)check(t.cues.size==t.steps && t.still<t.steps) { t.name } }

    /** All steps of all shows side by side: each step looks different from the one before it. */
    @Test @Config(qualifiers="w1400dp-h1450dp-port-mdpi") fun everyStepDraws() {
        for((part,topics) in Topic.entries.chunked(5).withIndex())for(at in listOf(.3f,.6f,1f)) {
            stage {
                val measurer=rememberTextMeasurer(64)
                val props=remember { Props(measurer) }
                Canvas(Modifier.fillMaxSize()) {
                    val w=size.width/most
                    val h=size.height/5
                    for((row,topic) in topics.withIndex())for(step in 0 until topic.steps)
                        inset(step*w,row*h,size.width-(step+1)*w,size.height-(row+1)*h) { clipRect { show(topic,Shot(step,at,3f+step*1.7f+at,0f,0f),props) } }
                }
            }
            val b=shoot("Szenen-$part-${(at*100).toInt()}")
            val w=b.width/most
            val h=b.height/5
            fun cell(row:Int,step:Int)=IntArray(w*h).also { b.getPixels(it,0,w,step*w,row*h,w,h) }
            for((row,topic) in topics.withIndex())for(step in 1 until topic.steps)check(!cell(row,step).contentEquals(cell(row,step-1))) { "$topic $step" }
        }
    }
}
