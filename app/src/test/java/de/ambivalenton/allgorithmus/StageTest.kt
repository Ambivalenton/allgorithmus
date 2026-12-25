package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import java.io.File
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StageTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }

    private fun show(name:String,body:@Composable ()->Unit) {
        ui.runOnUiThread { ui.activity.setContent { SpaceTheme(Look.DARK,true) { Box(Modifier.fillMaxSize().background(Night)) { body() } } } }
        shot(name)
    }
    private fun shot(name:String) {
        ui.waitForIdle()
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            bitmap.recycle()
        }
    }

    /** Thirty Allgorithmen, thirty looks: no two share cog, surface and what they wear. Half of them awake here, half asleep. */
    @Test fun everyRivalLooksDifferent() {
        check(bossLooks.size==rivals.size)
        check(bossLooks.map { listOf(it.corona,it.skin,it.wear,it.monocle) }.toSet().size==rivals.size)
        // What they wear repeats at most once, so even a small star on the map is told apart by its outline.
        check(bossLooks.groupingBy { it.wear }.eachCount().values.max()<=2 && bossLooks.none { it.wear==Wear.NONE })
        // Neighbours in the list do not share a face, and nobody shares face and movement.
        check(natures.size==rivals.size && natures.map { listOf(it.eyes,it.mouth,it.drift) }.toSet().size==rivals.size)
        for((page,ids) in (0..29).chunked(12).withIndex())show("Allgorithmen-Nah-$page") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                for((i,id) in ids.withIndex())
                    sunny(Offset(size.width*(i%3+.5f)/3,size.height*(i/3+.5f)/4),size.width*.135f,id,1f,1f,7f+i*2.3f,3f+id,Vessel(),cog=.86f)
            }
        }
        show("Rivalen-Uebersicht") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                for(id in 0..rivals.size)
                    sunny(Offset(size.width*(id%5+.5f)/5,size.height*(id/5+.5f)/7),size.width*.072f,id,id/30f,if(id%2==0)1f else 0f,4f,1f+id,Vessel(),cog=.78f)
            }
        }
    }

    /** Close up: asleep, half awake and awake. The works stays clear of the rows where the points stand. */
    @Test fun sunsWakeUpInThreeSteps() {
        show("Sonnen-Nah") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                for((row,id) in listOf(9,18,3,24).withIndex())for((col,wake) in listOf(0f,.6f,1f).withIndex())
                    sunny(Offset(size.width*(col+.5f)/3,size.height*(row+.5f)/4),size.width*.112f,id,wake,if(col==2)1f else 0f,4f+3*row,1f+id,Vessel())
            }
        }
    }

    /** Every pilot has a number of their own; the sheet shows each in the middle of it, and the shared turns below. */
    @Test fun actsOfTheCrew() {
        fun actor(act:Act,p:Float,g:Gesture,mood:Mood?=null,sit:Float=0f,fade:Float=0f,shut:Boolean=false,turn:Float=0f)=Actor().also { a->
            kotlinx.coroutines.runBlocking { a.act.snapTo(p);a.sit.snapTo(sit);a.fade.snapTo(fade);a.spin.snapTo(turn) }
            a.scene=act;a.gesture=g;a.expression=mood;a.eyesShut=shut
        }
        val own=listOf(actor(Act.CHASE,.3f,Gesture.NONE),actor(Act.BEAT,.4f,Gesture.BEAT,Mood.HAPPY),actor(Act.GLIDE,.5f,Gesture.FLAP,Mood.HAPPY),
            actor(Act.READ,.45f,Gesture.HOLD),actor(Act.ROLL,.4f,Gesture.TUCK,shut=true,turn=130f),actor(Act.HIDE,.5f,Gesture.NONE,fade=.8f),actor(Act.COIN,.35f,Gesture.TOSS))
        val shared=listOf(actor(Act.NONE,0f,Gesture.NONE,Mood.HAPPY,sit=1f),actor(Act.HUM,.4f,Gesture.DANCE,Mood.CHEER),actor(Act.SNOOZE,.5f,Gesture.NONE,shut=true),
            actor(Act.NONE,0f,Gesture.SALUTE,Mood.HAPPY),actor(Act.NONE,0f,Gesture.FACEPALM,Mood.FRUSTRATED),actor(Act.NONE,0f,Gesture.SWIM,Mood.HAPPY),actor(Act.NONE,0f,Gesture.SLUMP,Mood.SAD,sit=1f))
        val painting=listOf(actor(Act.PAINT,.3f,Gesture.TOSS),actor(Act.PAINT,.7f,Gesture.TOSS,Mood.DELIGHT),actor(Act.JUGGLE,.42f,Gesture.CHEER,Mood.HAPPY))
        show("Crew-Farben") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                painting.forEachIndexed { i,a->
                    val k=size.width/2/190f
                    withTransform({ translate(size.width*(i%2+.5f)/2-50*k,size.height*(i/2+.6f)/3-50*k);scale(k,k,Offset.Zero) }) {
                        performer(Pilot.entries[i*2+1],a,a.expression ?: Mood.CALM,1.2f,a.pose(1.2f,0f,0f,false,false),null)
                    }
                }
            }
        }
        show("Crew-Auftritte") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                (own+shared).forEachIndexed { i,a->
                    val k=size.width/3/170f
                    withTransform({ translate(size.width*(i%3+.5f)/3-50*k,size.height*(i/3+.55f)/5-50*k);scale(k,k,Offset.Zero);translate(0f,9f*a.sit.value) }) {
                        performer(Pilot.entries[i%7],a,a.expression ?: Mood.CALM,1.2f,a.pose(1.2f,0f,0f,false,false),null)
                    }
                }
            }
        }
    }

    /** Every power at the beginning and in full swing. */
    @Test fun powersAroundTheCrew() {
        val rich=listOf(Aura(3),Aura(on=true),Aura(on=true),Aura(6),Aura(glyphs=Tool.entries.take(4).map { it.glyph }),Aura(colors=listOf(artRose,artHoney,artSea,artSky)),Aura(3))
        val poor=listOf(Aura(1),Aura(),Aura(),Aura(1),Aura(glyphs=listOf(Tool.STAMP.glyph)),Aura(colors=listOf(artRose)),Aura(1))
        show("Crew-Kraefte") {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                for((side,auras) in listOf(poor,rich).withIndex())for((i,p) in Pilot.entries.withIndex()) {
                    val a=Actor()
                    val k=size.height/7/185f
                    withTransform({ translate(size.width*(side+.5f)/2-50*k,size.height*(i+.55f)/7-50*k);scale(k,k,Offset.Zero) }) {
                        performer(p,a,Mood.CALM,1.2f,a.pose(1.2f,0f,0f,false,false),auras[i])
                    }
                }
            }
        }
    }

    /** The stage depends on the screen only, and pilot, score and planet stay clear of the hand on every phone. */
    @Test fun stageKeepsItsPlace() {
        for((w,h,scale) in listOf(Triple(358,436,1f),Triple(379,440,1.3f),Triple(288,232,1f),Triple(288,232,1.3f),Triple(358,300,1.6f))) {
            val f=StageFrame(w.dp,h.dp,scale)
            // The world hangs whole in the stage, clear of the name above it.
            check(f.foot<=f.height+14.dp && f.middle-f.globe*.44f>=48.dp*scale.coerceAtMost(1.4f)) { "$w x $h bei $scale: ${f.middle} ${f.globe} ${f.height}" }
            check(f.globe>=124.dp)
        }
    }

    /** Points and goal stand exactly in the middle, and the pilot's words stand clear of them, also with a large font. */
    @Test fun scoreStandsInTheMiddle() {
        for((w,h,scale) in listOf(Triple(379,385,1.3f),Triple(379,436,1.3f),Triple(358,436,1f),Triple(288,300,1.3f),Triple(379,436,1.6f)))for(star in listOf(false,true)) {
            val screen=ui.activity.resources.displayMetrics.widthPixels.toFloat()
            val d=screen/(w+32)
            var frame:StageFrame?=null
            show("Buehne-Mitte-$w-$h-${(scale*10).toInt()}${if(star)"-Stern" else ""}") {
                val deck=androidx.compose.ui.platform.LocalView.current.let { v->remember { SoundDeck(v) } }
                CompositionLocalProvider(LocalSound provides deck,androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d,scale)) {
                    val f=Fight(if(star)Stop.SUN else Stop.SMALL,1250.0,4,4,3,emptyList(),emptyList(),rival=if(star)4 else -1,subject=Subject.BWL.title,site=if(star)-1 else 0,score=376.0)
                    Box(Modifier.padding(16.dp)) {
                        FightStage(voyage(5,Pilot.PIXEL,Tour.ENDLESS,emptySet(),0L,"m$w$h$scale$star").copy(fight=f,phase=Phase.FIGHT),f,StageFrame(w.dp,h.dp,scale).also { frame=it })
                    }
                }
            }
            val score=ui.onNode(hasStateDescription("4 Versuche übrig")).fetchSemanticsNode().boundsInRoot
            check(kotlin.math.abs((score.center.x-screen/2)/d)<1f) { "$w bei $scale: Mitte ${score.center.x/d}" }
            check(score.center.y/d-16f-frame!!.middle.value<1f)
            val words=ui.onNodeWithTag("speech").fetchSemanticsNode().boundsInRoot
            check(words.left>=8*d && words.right<=screen-8*d) { "$w bei $scale: $words" }
        }
    }

    /** After the last attempt the learner's own letters stay in their slots and the solution has a row of its own. */
    @Test fun ownLettersStayNextToTheSolution() {
        val term="EBITDA"
        val play=ForgePlay(listOf(Entry(term,"Gewinn vor Zinsen, Steuern und Abschreibungen",Subject.BWL.title),Entry("Inventar","Verzeichnis der Bestände",Subject.BWL.title)),1)
        val letters=forgeLetters(term,3)
        show("Schmiede-Start") {
            val deck=androidx.compose.ui.platform.LocalView.current.let { v->remember { SoundDeck(v) } }
            CompositionLocalProvider(LocalSound provides deck) { Box(Modifier.padding(16.dp)) { ForgeGame(play,3,false,Pilot.LUNA) {} } }
        }
        check(letters.joinToString("")!=term)
        repeat(2) {
            letters.indices.forEach { i-> ui.onNodeWithTag("letter-$i").performClick() }
            ui.mainClock.advanceTimeBy(1200)
            ui.waitForIdle()
        }
        letters.forEachIndexed { i,c->
            ui.onNodeWithTag("slot-$i").assertTextEquals(c.toString())
            ui.onNodeWithTag("solution-$i").assertTextEquals(term[i].toString())
        }
        shot("Schmiede-Falsch")
    }

    /** The same for a formula: the wrong blocks stay marked, the right formula stands below them. */
    @Test fun ownBlocksStayNextToTheFormula() {
        val parts=listOf(Part("Gesamtkosten =",false),Part("Fixkosten",true),Part("+",true),Part("variable Kosten",true))
        val pool=listOf("Tage","+","variable Kosten","Fixkosten")
        show("Formel-Start") {
            val deck=androidx.compose.ui.platform.LocalView.current.let { v->remember { SoundDeck(v) } }
            var frozen by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalSound provides deck) { Box(Modifier.padding(16.dp)) {
                FormulaGame(FormulaPlay(listOf(Formula("Gesamtkosten",parts,pool)),0),frozen) { _,_,_->frozen=true }
            } }
        }
        for(i in 0..2)ui.onNodeWithTag("block-$i").performClick()
        ui.onNodeWithTag("check").performClick()
        ui.waitForIdle()
        ui.onNodeWithTag("gap-0").assertTextEquals("Tage")
        ui.onNodeWithTag("formula-solution").assertTextEquals("Gesamtkosten = Fixkosten + variable Kosten")
        shot("Formel-Falsch")
        // No block loses its end.
        val gap=ui.onNodeWithTag("gap-2",useUnmergedTree=true).onChild().fetchSemanticsNode()
        val lines=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        gap.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(lines)
        check(lines.none { it.lineCount>1 || it.getLineEnd(0,true)<"variable Kosten".length }) { "Baustein abgeschnitten" }
    }

    private val numbers=mapOf(Pilot.LUNA to Act.CHASE,Pilot.BIT to Act.BEAT,Pilot.VEGA to Act.GLIDE,Pilot.NOVA to Act.READ,
        Pilot.KERNEL to Act.ROLL,Pilot.PIXEL to Act.HIDE,Pilot.OTTA to Act.COIN)

    /** Idle life, right and wrong answers and taps for every pilot, on the ground and on the cable. */
    @Test fun crewPlaysWithoutAPause() {
        val pilot=mutableStateOf(Pilot.LUNA)
        val fight=mutableStateOf(Fight(Stop.SMALL,180.0,4,4,3,emptyList(),emptyList(),subject=Subject.BWL.title,site=0))
        lateinit var actor:Actor
        ui.mainClock.autoAdvance=false
        ui.runOnUiThread { ui.activity.setContent {
            val deck=androidx.compose.ui.platform.LocalView.current.let { v->remember { SoundDeck(v) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night).padding(16.dp)) {
                key(pilot.value,fight.value.site) {
                    FightStage(voyage(5,pilot.value,Tour.ENDLESS,emptySet(),0L,"t${pilot.value}").copy(fight=fight.value,phase=Phase.FIGHT),fight.value,StageFrame(358.dp,436.dp,1f),
                        actor=remember { Actor() }.also { actor=it })
                }
            } } }
        } }
        val folder=File("build/film").also { it.deleteRecursively();it.mkdirs() }
        val film=System.getenv("STAGE_FILM")!=null
        fun run(name:String,millis:Int) {
            for(i in 0 until millis/100) {
                ui.mainClock.advanceTimeBy(100)
                if(film && "-t3" in name && "Kabel" !in name)ui.runOnUiThread {
                    val view=ui.activity.window.decorView
                    val b=Bitmap.createBitmap(view.width,720,Bitmap.Config.ARGB_8888)
                    view.draw(android.graphics.Canvas(b))
                    File(folder,"$name-%04d.jpg".format(i)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,85,it) }
                    b.recycle()
                }
            }
        }
        fun set(block:()->Unit) { ui.runOnUiThread { block();androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() } }
        val rock=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).here.bodies.first { it.kind!=Stop.BIG }.index
        for(p in Pilot.entries)for(floating in listOf(false,true)) {
            val f=Fight(if(floating)Stop.SUN else Stop.SMALL,180.0,4,4,3,emptyList(),emptyList(),rival=if(floating)p.ordinal else -1,
                subject=Subject.BWL.title,site=if(floating)-1 else rock)
            set { pilot.value=p;fight.value=f }
            val name=p.title+if(floating)"-Kabel" else ""
            run("$name-a",if(film)2500 else 30000)
            val card=Card(1,"x",Format.CHOICE)
            fun played(ok:Boolean)=Played("x",1,Format.CHOICE,ok,false,60.0,Seal.NONE,"IT")
            fun result(ok:Boolean,shield:Boolean=false)=Ignition(listOf(Step(p.title+" · Test",1.0,1.0,StepKind.BASE)),60.0,0.0,60.0,ok,0,card,false,if(ok)100 else 0,shield=shield)
            set { fight.value=f.copy(turns=3,score=60.0,played=listOf(played(true)),last=result(true)) }
            run("$name-b",5000)
            set { fight.value=f.copy(turns=2,score=60.0,played=listOf(played(true),played(false)),last=result(false,p==Pilot.LUNA)) }
            run("$name-c",5000)
            repeat(4) {
                ui.onNodeWithTag("table-pilot").performTouchInput { click(actor.hit.center) }
                if(it<3)run("$name-t$it",900) else {
                    // The fourth tap brings the pilot's own number, and nothing cuts it short.
                    run("$name-t3",1500)
                    check(actor.scene==numbers.getValue(p)) { "$name spielt ${actor.scene}" }
                    run("$name-t3x",4100)
                }
            }
            check(actor.taps==4) { "$name: ${actor.taps} von 4 Tipps angekommen" }
            check(actor.hit.top>=-20f) { "$name ragt oben hinaus: ${actor.hit}" }
        }
        ui.onNodeWithTag("table-pilot").assertExists()
    }
}
