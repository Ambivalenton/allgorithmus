package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The colour that comes back: how worlds fill, and that the liquid behaves. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ColourTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    private val light=Offset(-.62f,-.78f)

    private fun picture():Bitmap {
        val view=ui.activity.window.decorView
        return Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { view.draw(android.graphics.Canvas(it)) }
    }
    /** The same picture from the renderer of the screen, which also runs shaders. */
    private fun screen():Bitmap {
        val view=ui.activity.window.decorView
        val node=android.graphics.RenderNode("screen").apply { setPosition(0,0,view.width,view.height) }
        view.draw(node.beginRecording(view.width,view.height));node.endRecording()
        val reader=android.media.ImageReader.newInstance(view.width,view.height,android.graphics.PixelFormat.RGBA_8888,1)
        val renderer=android.graphics.HardwareRenderer().apply { setContentRoot(node);setSurface(reader.surface) }
        try {
            renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()
            return reader.acquireNextImage().use { image->
                val plane=image.planes[0]
                Bitmap.createBitmap(plane.rowStride/plane.pixelStride,view.height,Bitmap.Config.ARGB_8888).also { it.copyPixelsFromBuffer(plane.buffer) }
            }
        } finally { renderer.destroy();reader.close();node.discardDisplayList() }
    }
    private fun show(name:String,body:@Composable ()->Unit):Bitmap {
        ui.runOnUiThread { ui.activity.setContent { SpaceTheme(Look.DARK,true) { Box(Modifier.fillMaxSize().background(Night)) { body() } } } }
        ui.waitForIdle()
        return ui.runOnIdle { picture() }.also { b->
            File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    /** Mean saturation of a square of the picture. */
    private fun colour(b:Bitmap,cx:Float,cy:Float,r:Float):Float {
        val hsv=FloatArray(3);var sum=0f;var n=0
        for(x in -4..4)for(y in -4..4) {
            android.graphics.Color.colorToHSV(b.getPixel((cx+x*r/4).toInt(),(cy+y*r/4).toInt()),hsv)
            sum+=hsv[1];n++
        }
        return sum/n
    }

    /** Close up: every subject has a land of its own on its rocky worlds, and giants, ice worlds and dwarfs have their weather. */
    @Test fun everySubjectHasItsOwnLand() {
        assertEquals(Subject.entries.size,lands.size)
        assertEquals(lands.size,lands.values.toSet().size)
        for(s in Subject.entries)assertEquals(lands[s],groundOf(Stop.SMALL,s.color,5))
        show("Welten-Nah") { Canvas(Modifier.fillMaxSize()) {
            for((i,s) in Subject.entries.withIndex())world(Offset(size.width*(i%3+.5f)/3,size.height*(i/3+.5f)/6),size.width*.145f,Stop.SMALL,s.color,Offset(-.62f,-.72f),false,.4f,i+2,1f,6f,Vessel())
            for((i,k) in listOf(Stop.ICE to Subject.NETZWERKE,Stop.DWARF to Subject.BWL).withIndex())world(Offset(size.width*(i+1.5f)/3,size.height*4.5f/6),size.width*.145f,k.first,k.second.color,Offset(-.62f,-.72f),false,.4f,i+4,1f,6f,Vessel())
            for((i,k) in listOf(Subject.BWL to 1f,Subject.PROJEKTE to 1f).withIndex())world(Offset(size.width*(i*2+1f)/4,size.height*5.5f/6),size.width*.145f,Stop.BIG,k.first.color,Offset(-.62f,-.72f),true,.4f,i*3+4,k.second,6f,Vessel())
        } }
        show("Welten-Gross") { Canvas(Modifier.fillMaxSize()) {
            world(Offset(size.width*.5f,size.height*.17f),size.width*.27f,Stop.BIG,Subject.BESCHAFFUNG.color,Offset(-.62f,-.72f),true,.4f,5,1f,6f,Vessel())
            world(Offset(size.width*.5f,size.height*.5f),size.width*.27f,Stop.ICE,Subject.ARBEITSPLATZ.color,Offset(-.62f,-.72f),false,.4f,3,1f,6f,Vessel())
            world(Offset(size.width*.5f,size.height*.83f),size.width*.27f,Stop.SMALL,Subject.NETZWERKE.color,Offset(-.62f,-.72f),false,.4f,8,.7f,6f,Vessel())
        } }
    }

    /** Every kind of world, from grey to full: colour stands only below the surface. */
    @Test fun worldsFillFromTheBottom() {
        val kinds=listOf(Stop.SMALL to Subject.BWL,Stop.BIG to Subject.PROJEKTE,Stop.ICE to Subject.NETZWERKE,Stop.DWARF to Subject.WISO)
        val levels=listOf(0f,.33f,.66f,1f)
        val b=show("Farben-Welten") {
            Canvas(Modifier.fillMaxSize()) {
                kinds.forEachIndexed { row,(kind,subject)->
                    levels.forEachIndexed { i,level->
                        val o=Offset(size.width*(i+.5f)/4,size.height*(row+.5f)/5)
                        world(o,size.width*.095f,kind,subject.color,light,kind==Stop.BIG,.2f,row*7+3,level,4f+row,Vessel())
                    }
                }
                levels.forEachIndexed { i,level->
                    val o=Offset(size.width*(i+.5f)/4,size.height*4.5f/5)
                    sunny(o,size.width*.09f,4,.6f,level,3f,1f,Vessel(),cog=.5f)
                }
            }
        }
        for(row in kinds.indices) {
            val y=b.height*(row+.5f)/5
            val r=b.width*.095f
            val at=levels.indices.map { i->colour(b,b.width*(i+.5f)/4,y+r*.6f,r*.2f) to colour(b,b.width*(i+.5f)/4,y-r*.6f,r*.2f) }
            check(at[0].first<.2f && at[0].second<.2f) { "Welt $row ist nicht grau: ${at[0]}" }
            check(at[1].first>at[1].second+.1f) { "Welt $row füllt sich nicht von unten: ${at[1]}" }
            check(at[3].first>.25f) { "Welt $row leuchtet nicht: ${at[3]}" }
        }
    }

    /** The liquid moves when something falls in, leans with the phone and always comes to rest. */
    @Test fun theLiquidSloshesAndSettles() {
        val f=Flood()
        var t=0f
        fun run(seconds:Float,tilt:Float=0f) { repeat((seconds*60).toInt()) { t+=1/60f;f.advance(t,tilt,0f) } }
        fun height()=(-10..10).maxOf { kotlin.math.abs(f.at(it/10f,0f,0f)) }
        run(.1f)
        check(height()==0f)
        f.splash(.2f,0f,1f,7)
        run(.12f)
        val hit=height()
        check(hit>.01f) { "Kein Spritzer: $hit" }
        run(8f)
        check(height()<hit*.1f && kotlin.math.abs(f.lean)<.02f) { "Kommt nicht zur Ruhe: ${height()} ${f.lean}" }
        run(6f,.5f)
        // Oil follows the phone half the way, and what lies below hardly moves.
        check(f.lean in .4f*LEAN..(.55f*LEAN)) { "${f.lean}" }
        check(f.under in .001f..f.lean*.35f) { "${f.under}" }
        check(kotlin.math.abs(f.drag(1f))<kotlin.math.abs(f.drag(0f))*.35f)
        // A long pause, as after a stay in another app, must not throw the liquid about.
        t+=600f;f.advance(t,0f,1f)
        check(height()<.4f)
    }

    /** From the pilot's hands into the world: written as single frames with STAGE_FILM. */
    @Test fun aRightAnswerFillsTheWorld() {
        val film=System.getenv("STAGE_FILM")!=null
        ui.mainClock.autoAdvance=false
        for(kind in listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF,Stop.SUN).filter { !film || it.name in System.getenv("STAGE_FILM") || System.getenv("STAGE_FILM")=="1" }) {
            val v=(1..60).map { voyage(it,Pilot.entries[it%7],Tour.ENDLESS,emptySet(),0L,"c$it$kind") }.first { x->kind==Stop.SUN || x.here.bodies.any { it.kind==kind } }
            val body=v.here.bodies.firstOrNull { it.kind==kind }
            val fight=mutableStateOf(Fight(kind,200.0,4,4,3,emptyList(),emptyList(),rival=if(body==null)4 else -1,subject=body?.subject?.title ?: "",site=body?.index ?: -1,score=50.0))
            var from=0
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night).padding(16.dp)) {
                    FightStage(v.copy(fight=fight.value,phase=Phase.FIGHT,stop=if(body==null)2 else 0),fight.value,StageFrame(358.dp,436.dp,1f))
                } } }
            } }
            val folder=File("build/film-farben").also { it.mkdirs() }
            fun run(frames:Int) { repeat(frames) {
                ui.mainClock.advanceTimeBy(if(film)50 else 100)
                if(film)ui.runOnUiThread {
                    val whole=screen()
                    val b=Bitmap.createBitmap(whole,0,0,whole.width,740)
                    File(folder,"$kind-%03d.jpg".format(from++)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,88,it) }
                }
            } }
            fun score(x:Double) { ui.runOnUiThread { fight.value=fight.value.copy(score=x,turns=fight.value.turns-1);Snapshot.sendApplyNotifications() } }
            run(8)
            score(120.0);run(50)
            score(200.0);run(70)
        }
    }

    @Test fun everyPilotCanLeadAndKeepsTheirOwnGreeting() {
        val greetings=Pilot.entries.map { p->
            val row=introCrew(p)
            check(row.first()==p && row.size==Pilot.entries.size && row.toSet()==Pilot.entries.toSet())
            check(Scene.ASK.text(p).contains(p.title))
            val pose=Pose().apply { greeting(p,.36f) }
            check(pose.armL in -15f..160f && pose.armR in -15f..160f)
            check(Pose().apply { greeting(p,.12f) }.blink>.99f)
            pose.armL to pose.armR
        }
        check(greetings.toSet().size==Pilot.entries.size)
    }

    private fun lunaPortrait(px:Int,mood:Mood,pose:Pose,t:Float=.1f):ImageBitmap {
        val image=ImageBitmap(px,px)
        CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f),androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.graphics.Canvas(image),androidx.compose.ui.geometry.Size(px.toFloat(),px.toFloat())) {
            scale(px/100f,Offset.Zero) { pilotFigure(Pilot.LUNA,mood,t,pose) }
        }
        return image
    }

    /** Test the actual drawing even at avatar size. The mask belongs on the viewer's right. */
    @Test fun lunaKeepsHerMarkingsAtBothSizes() {
        for(px in listOf(72,320)) {
            val pixels=lunaPortrait(px,Mood.CALM,Pose()).toPixelMap()
            fun count(left:Int,right:Int,top:Int,bottom:Int,matches:(androidx.compose.ui.graphics.Color)->Boolean):Int {
                var n=0
                for(y in top*px/100 until bottom*px/100)for(x in left*px/100 until right*px/100) {
                    val c=pixels[x,y]
                    if(c.alpha>.8f && matches(c))n++
                }
                return n
            }
            fun shadow(left:Int,right:Int)=count(left,right,48,57) { it.red<.3f && it.green<.27f }
            check(shadow(53,63)>shadow(37,47)) { "Lunas dunkle Schnauzenhälfte fehlt bei $px px" }
            if(px>=200) {
                check(count(53,58,59,62) { it.red<.3f && it.green<.27f }>10) { "Lunas Kinnfleck fehlt" }
                check(count(47,50,49,51) { it.red>.8f && it.green<.68f && it.blue>.42f }>4)
                check(count(50,53,49,51) { it.red<.3f && it.green<.27f }>4)
            }
            for(x in listOf(38,62))check(count(x-7,x+7,36,48) { it.green>.68f && it.red>.53f && it.blue<.64f }>2)
            check(count(42,58,72,75) { it.red>.8f && it.green>.8f && it.blue>.8f }==0) { "Lunas Brustfell liegt über dem Anzug bei $px px" }
        }
    }

    @Test fun lunaKeepsHerBibInsideTheHelmetWhenSheLooksUp() {
        val tucked=lunaPortrait(200,Mood.CALM,Pose()).toPixelMap()
        val lifted=lunaPortrait(200,Mood.CALM,Pose().apply { lookY=-1f },.7f).toPixelMap()
        for(y in 134..151)for(x in 85..114)check(tucked[x,y]==lifted[x,y])
        check((124..131).any { y->tucked[100,y]!=lifted[100,y] })
    }

    /** Sample the awkward in-between frames as well as a blink held by the porthole animation. */
    @Test fun lunaClosesHerLidsBeforeTheIrisBecomesASlit() {
        for(blink in listOf(0f,.48f,.52f,1f))for(gasp in listOf(false,true)) {
            val pose=Pose().also { it.blink=blink;it.gasp=gasp }
            val pixels=lunaPortrait(200,Mood.FOCUS,pose).toPixelMap()
            for(cx in listOf(76,124)) {
                val rows=(73..93).count { y->
                    (cx-11..cx+11).any { x->
                        val c=pixels[x,y]
                        c.red>.67f && c.green>.69f && c.blue<.53f && c.green-c.blue>.30f
                    }
                }
                check(if(blink<.5f) rows>=11 else rows<=2) { "Luna blinzelt bei $blink mit $rows Iriszeilen" }
            }
            // Surprise and yawning keep the little curved muzzle. No ring under the nose.
            if(gasp)for(y in 114..116)for(x in 96..103)check(pixels[x,y].red>.7f)
        }
    }

    /** The story plays through all its pictures, a tap goes on, and it ends where the flight begins. */
    @Test fun theStoryIsTold() {
        val film=System.getenv("STAGE_FILM")!=null
        ui.mainClock.autoAdvance=false
        var told=false
        lateinit var screen:android.view.View
        ui.runOnUiThread { ui.activity.setContent {
            screen=LocalView.current
            val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Prologue { told=true } } }
        } }
        val folder=File("build/film-prolog").also { it.mkdirs() }
        var n=0
        // Two frames of 16 ms make 31.25 pictures a second, the speed for ffmpeg.
        fun run(seconds:Float) { repeat((seconds*(if(film)31.25f else 4f)).toInt()) {
            ui.mainClock.advanceTimeBy(if(film)32 else 250)
            if(film)ui.runOnUiThread { File(folder,"P-%03d.jpg".format(n++)).outputStream().use { picture().compress(Bitmap.CompressFormat.JPEG,86,it) } }
        } }
        run(.5f)
        ui.onNodeWithTag("prologue-skip").assertExists()
        ui.runOnUiThread { check(screen.keepScreenOn) }
        // The first picture moves on by itself, the others play to their end.
        run(Scene.entries.dropLast(1).sumOf { it.seconds.toDouble() }.toFloat()+1.5f)
        ui.onNodeWithTag("prologue-start").assertExists()
        run(7f)
        ui.runOnUiThread { check(screen.keepScreenOn) }
        if(!film) {
            run(5f)
            ui.runOnUiThread { check(!screen.keepScreenOn) { "Die Schlusskarte darf das Display nicht dauerhaft wach halten" } }
        }
        ui.onNodeWithTag("prologue-start").performClick()
        ui.mainClock.advanceTimeBy(500)
        check(told)
    }

    /** The music is composed to the picture. Whoever changes a length has to render it again, see tools/filmscore.py. */
    @Test fun theMusicKnowsTheScenes() {
        assertEquals(listOf(0f,9f,18f,28.5f,39f,48f),Scene.entries.map { it.begin })
        val score=File("../tools/filmscore.py").readText()
        for(s in Scene.entries)assertTrue(s.name,Regex("""\b${s.name}\b""").containsMatchIn(score))
    }

    /** Whoever sees the music switched off hears none in the story, also when the switch was never touched. */
    @Test fun theStoryObeysTheSwitches() {
        ui.runOnUiThread {
            ui.activity.getSharedPreferences("sound",0).edit().clear().commit()
            val deck=SoundDeck(ui.activity.window.decorView)
            assertEquals(false,deck.music)
            assertEquals(listOf(R.raw.story_effects),deck.score(true).map { it.first })
            deck.setMusicOn(true)
            assertEquals(listOf(R.raw.story_music,R.raw.story_effects),deck.score(true).map { it.first })
            assertEquals(listOf(R.raw.story_music),deck.score(false).map { it.first })
            deck.setMusicOn(false)
            assertEquals(listOf(R.raw.story_effects),deck.score(true).map { it.first })
            assertEquals(emptyList<Int>(),deck.score(false).map { it.first })
        }
    }

    @Test fun theStoryStandsStillOnRequest()=stills("Vorgeschichte",Pilot.LUNA)
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f) fun theStoryFitsASmallScreen()=stills("Vorgeschichte-klein",Pilot.VEGA)
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f) fun theKnownStoryFitsASmallScreen()=stills("Vorgeschichte-bekannt-klein",Pilot.VEGA,true)
    @Test @Config(qualifiers="w379dp-h820dp-port-xhdpi",fontScale=1.3f) fun theKnownStoryHasALargeKey()=stills("Vorgeschichte-bekannt",Pilot.LUNA,true)

    /** With reduced motion every picture stands still and waits for a tap. */
    private fun stills(name:String,teller:Pilot,known:Boolean=false) {
        var told=false
        ui.runOnUiThread { ui.activity.setContent {
            val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,true) { Prologue(teller,known) { told=true } } }
        } }
        for((i,s) in Scene.entries.withIndex()) {
            ui.waitForIdle()
            ui.onNodeWithContentDescription(s.text(teller)).assertIsDisplayed()
            val lines=mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            ui.onNodeWithContentDescription(s.text(teller)).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action!!.invoke(lines)
            check(lines.none { it.hasVisualOverflow }) { "abgeschnitten: ${s.text(teller)}" }
            ui.runOnIdle { File(File("build/screens").also { it.mkdirs() },"$name-$i.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG,100,it) } }
            // The large key stands in the lower right corner, whole and clear of the words.
            if(known && s!=Scene.LAUNCH) {
                val key=ui.onNodeWithTag("prologue-insta").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
                val root=ui.onNodeWithTag("prologue").fetchSemanticsNode().boundsInRoot
                val words=ui.onNodeWithContentDescription(s.text(teller)).fetchSemanticsNode().boundsInRoot
                check(key.left>root.width*.3f && key.right<=root.right && key.bottom<=root.bottom && key.bottom>root.height*.9f && words.bottom<=key.top) { "$key $words $root" }
                ui.onNodeWithTag("prologue-skip").assertDoesNotExist()
            }
            if(i<Scene.entries.lastIndex)ui.onNodeWithTag("prologue").performTouchInput { click(Offset(width/2f,height*.3f)) }
        }
        ui.onNodeWithTag("prologue-start").performClick()
        ui.waitForIdle()
        check(told)
    }

    /** The sun wakes up: the light leaves it and reaches the planets from the nearest to the farthest. */
    @Test fun theLightReachesEveryPlanet() {
        val film=System.getenv("STAGE_FILM")!=null
        ui.mainClock.autoAdvance=false
        val v=flight(-1,3,1.1,Phase.RESULT)
        val far=v.here.extent
        val order=v.here.bodies.sortedBy { it.distance(30f) }.map { arrival(it.distance(30f),far) }
        check(order==order.sorted() && order.last()<DAWN-1f)
        var done=false
        ui.runOnUiThread { ui.activity.setContent {
            val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night)) { Dawn(v,v.fight!!,.6f) { done=true } } } }
        } }
        val folder=File("build/film-sonne").also { it.mkdirs() }
        var n=0
        repeat(((DAWN+.5f)*(if(film)20 else 4)).toInt()) {
            check(!done || n>0 || !film)
            ui.mainClock.advanceTimeBy(if(film)50 else 250)
            if(film)ui.runOnUiThread { File(folder,"S-%03d.jpg".format(n++)).outputStream().use { picture().compress(Bitmap.CompressFormat.JPEG,88,it) } }
        }
        check(done)
    }

    /** Green belongs to the goal alone; on the way there every step looks different from the one before. */
    @Test fun pointsChangeColourOnTheWay() {
        check(nearness(1f)==nearness(3f) && nearness(.99f)!=nearness(1f) && nearness(-.2f)==nearness(0f))
        fun gap(a:androidx.compose.ui.graphics.Color,b:androidx.compose.ui.graphics.Color)=kotlin.math.abs(a.red-b.red)+kotlin.math.abs(a.green-b.green)+kotlin.math.abs(a.blue-b.blue)
        for(i in 0..3)check(gap(nearness(i/4f),nearness((i+1)/4f))>.2f) { "Bei ${i*25} % ändert sich zu wenig" }
    }

    /** Points and goal as they stand on the worlds. */
    @Test fun largeNumbersStayShort() {
        for((x,text) in listOf(0.0 to "0",999_999.0 to "999.999",1e6 to "1\u00a0Mio.",1_259_999.0 to "1,25\u00a0Mio.",12.34e6 to "12,3\u00a0Mio.",999.9e6 to "999\u00a0Mio.",
            4.5e9 to "4,5\u00a0Mrd.",7e12 to "7\u00a0Bio.",3e15 to "3\u00a0Brd.",2.5e18 to "2,5\u00a0Trill.",999e18 to "999\u00a0Trill.",3.4e21 to "3,4 × 10²¹",1e30 to "1 × 10³⁰"))
            check(worldly(x)==text) { "$x: ${worldly(x)} statt $text" }
        show("Zahlen-gewoelbt") {
            val hands=rememberHands()
            Canvas(Modifier.fillMaxSize()) {
                for((i,p) in listOf("180" to "300","12.400" to "15.000","1,25 Mio." to "2,4 Mio.","999 Trill." to "3,4 × 10²¹").withIndex())for(k in 0..1) {
                    val o=Offset(size.width*(k+.5f)/2,size.height*(i+.5f)/4);val r=size.width*.22f
                    if(k==0)world(o,r,listOf(Stop.SMALL,Stop.BIG,Stop.ICE,Stop.DWARF)[i],Subject.entries[i*3].color,light,i==1,.2f,i*7+3,.6f,4f,Vessel())
                    else sunny(o,r,i*6+1,.4f+.2f*i,i/3f,4f,1f,Vessel())
                    scoreOnBall(hands,Scoreboard(),o,r,p.first,p.second,(i+.6f*k)/3.6f,k==1,0f,2f+i)
                }
            }
        }
    }

    private fun flight(site:Int,rival:Int,share:Double,phase:Phase,nova:Boolean=false,look:String=""):Voyage {
        val v=voyage(5,Pilot.VEGA,Tour.ENDLESS,emptySet(),0L,"farbe$site$rival$share$look")
        val body=v.here.bodies.getOrNull(site)
        val stop=body?.kind ?: Stop.SUN
        val won=share>=1.0
        return v.copy(phase=phase,site=site,stop=if(rival>=0)2 else 0,
            fight=Fight(stop,1200.0,3,4,3,emptyList(),emptyList(),rival=rival,subject=body?.subject?.title.orEmpty(),site=site,score=1200*share),
            outcome=Outcome(won,stop,listOf(Item("Sieg",4),Item("Zinsen",2)).takeIf { won }.orEmpty(),0.0,!won,false,!won,rival,1200*share,1200.0,nova=nova))
    }
    /** After the fight the world shows what it has won back: all of it, or a part that stays. */
    private fun debrief(name:String,look:Look) {
        val cabin=androidx.lifecycle.ViewModelProvider(ui.activity)[Cabin::class.java]
        for((what,v) in listOf("Sieg" to flight(0,-1,1.2,Phase.RESULT),"Verlust" to flight(1,-1,.46,Phase.RESULT),
            "Stern" to flight(-1,3,1.1,Phase.RESULT),"Supernova" to flight(-1,5,1.1,Phase.RESULT,true))) {
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(look,true) { Box(Modifier.fillMaxSize().background(Night)) { key(v) { Debrief(cabin,v) } } } }
            } }
            ui.waitForIdle()
            ui.onNodeWithText("Weiter").assertExists()
            ui.runOnIdle { File(File("build/screens").also { it.mkdirs() },"$name-$what.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG,100,it) } }
        }
    }
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun theWorldShowsWhatItWonBack()=debrief("Danach",Look.DARK)
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f) fun theWorldShowsWhatItWonBackOnASmallScreen()=debrief("Danach-klein",Look.LIGHT)

    /** In motion: the points climb, the goal is passed and the sky fills with colour. */
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun aWinIsCelebrated() {
        val cabin=androidx.lifecycle.ViewModelProvider(ui.activity)[Cabin::class.java]
        for((what,v) in listOf("Sieg" to flight(0,-1,1.2,Phase.RESULT,look="fest"),"Verlust" to flight(1,-1,.46,Phase.RESULT,look="fest"))) {
            ui.mainClock.autoAdvance=false
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night)) { key(v) { Debrief(cabin,v) } } } }
            } }
            for((i,step) in listOf(1300L,900L,500L,900L,2600L).withIndex()) {
                ui.mainClock.advanceTimeBy(step)
                ui.onNodeWithText("Weiter").assertIsDisplayed()
                ui.runOnUiThread { File(File("build/screens").also { it.mkdirs() },"Feier-$what-$i.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG,100,it) } }
            }
            ui.mainClock.autoAdvance=true
        }
    }

    /** The firework of liquid light above a won world: written as single frames with STAGE_FILM, with and without the shader. */
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun aWinEndsInAFirework() {
        val film=System.getenv("STAGE_FILM")!=null
        val cabin=androidx.lifecycle.ViewModelProvider(ui.activity)[Cabin::class.java]
        ui.mainClock.autoAdvance=false
        for((name,shader,site) in listOf(Triple("Feuerwerk",true,0),Triple("Feuerwerk-alt",false,0),Triple("Feuerwerk-Stern",true,-1),Triple("Feuerwerk-hell",true,0)).filter { !film || it.first in System.getenv("STAGE_FILM").split(" ") || System.getenv("STAGE_FILM")=="1" }) {
            Molten.shader=shader
            val v=flight(site,if(site<0)3 else -1,1.2,Phase.RESULT,look="feuer$name")
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(if("hell" in name)Look.LIGHT else Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night)) { key(name) {
                    androidx.compose.foundation.layout.Column { Aftermath(v,v.fight!!,false,Modifier.weight(1.5f).fillMaxSize());Box(Modifier.weight(1f)) }
                } } } }
            } }
            val folder=File("build/film-feuerwerk").also { it.mkdirs() }
            ui.mainClock.advanceTimeBy(1950)
            for(i in 0 until (if(film)48 else 10)) {
                ui.mainClock.advanceTimeBy(if(film)64 else 640)
                ui.runOnUiThread {
                    val whole=if(shader)screen() else picture()
                    if(film)File(folder,"$name-%03d.jpg".format(i)).outputStream().use { Bitmap.createBitmap(whole,0,0,whole.width,1070).compress(Bitmap.CompressFormat.JPEG,88,it) }
                    else if(i==4)File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { whole.compress(Bitmap.CompressFormat.PNG,100,it) }
                }
            }
        }
        Molten.shader=true
    }

    /** Close up, on the renderer of a phone and in the version for older ones: drops that merge, neck and part. */
    @Test fun dropsMeltIntoEachOther() {
        for((name,shader) in listOf("Fluessigkeit" to true,"Fluessigkeit-alt" to false)) {
            Molten.shader=shader
            ui.runOnUiThread { ui.activity.setContent { SpaceTheme(Look.DARK,true) { Canvas(Modifier.fillMaxSize().background(Night)) {
                val u=size.width/10
                val set=Molten.drops
                for((row,s) in listOf(Subject.BWL,Subject.NETZWERKE,Subject.SICHERHEIT,Subject.PROZESSE).withIndex()) {
                    val c=family(s.color).map(::lucid)
                    val y=u*(2+4.2f*row)
                    set.clear()
                    set.add(Offset(u*1.6f,y),u*.9f,c[0])
                    set.add(Offset(u*4f,y),u*.8f,c[0]);set.add(Offset(u*5.35f,y+u*.3f),u*.6f,c[1]);set.add(Offset(u*6.4f,y-u*.1f),u*.35f,c[4])
                    for(i in 0..6)set.add(Offset(u*(7.6f+.22f*i),y+u*(1f-.42f*i)),u*(.2f+.045f*i),c[(i/3+1)%7])
                    set.add(Offset(u*2.6f,y+u*1.5f),u*.16f,c[5]);set.add(Offset(u*3.1f,y+u*1.3f),u*.1f,c[4])
                    molten(set)
                }
                val o=Offset(u*5,u*20);val c=family(Subject.PROJEKTE.color).map(::lucid)
                set.clear()
                for(i in 0..5)for(k in 0..3) { val a=i*1.05f;set.add(o+Offset(kotlin.math.cos(a),kotlin.math.sin(a))*(u*(2.4f+.42f*k*(1+i%2))),u*(.36f-.05f*k),c[(i+k)%7]) }
                molten(set,Shore(o,u*2.5f,.8f,c[1]))
            } } } }
            ui.waitForIdle()
            val b=ui.runOnIdle { screen() }
            File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
            // The liquid is there, and its lamp is reflected in it.
            val u=b.width/10f
            check(android.graphics.Color.luminance(b.getPixel((u*1.25f).toInt(),(u*1.55f).toInt()))>.5f) { "$name hat kein Licht" }
            check(colour(b,u*1.7f,u*2.1f,u*.2f)>.2f) { "$name hat keine Farbe" }
        }
        Molten.shader=true
    }

    /** What is thrown up on a full world hangs together, tears, and comes home to the last drop. */
    @Test fun theLiquidComesHome() {
        val s=Spray()
        check(s.idle)
        s.erupt(7)
        repeat(60*6) { s.advance(1/60f) }
        check(s.idle && s.landed==44) { "Noch in der Luft: ${s.landed}" }
        s.crown(.2f,.1f,1f,7)
        repeat(60*4) { s.advance(1/60f) }
        check(s.idle && s.landed==64) { "${s.landed}" }
    }

    /** The caption of a new target fades in once: it never shows up in full before the reticle has left. */
    @Test fun theCaptionOfANewTargetComesOnce() {
        val sky=(1..200).firstNotNullOf { seed->starSystem(seed,1).takeIf { it.bodies.map { b->b.subject }.distinct().size==it.bodies.size && it.bodies.size>1 } }
        val chosen=mutableStateOf(0)
        // Grey worlds carry no pure colour, so only the caption is written in the tone of its subject.
        val tone=sky.bodies[1].subject.color.toArgb()
        fun ink():Int { var n=0;val p=picture();val row=IntArray(p.width);for(y in 0 until p.height){ p.getPixels(row,0,p.width,0,y,p.width,1);n+=row.count { it==tone } };return n }
        var first=-1
        ui.mainClock.autoAdvance=false
        ui.runOnUiThread { ui.activity.setContent {
            val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) { Box(Modifier.fillMaxSize().background(Night)) {
                Orrery(sky,emptyList(),chosen.value,false,{},Modifier.fillMaxSize())
                // What a phone draws between the new target and the start of its animation.
                val now=chosen.value
                androidx.compose.runtime.SideEffect { if(now==1 && first<0)first=ink() }
            } } }
        } }
        fun look():Int { var n=0;ui.runOnUiThread { n=ink() };return n }
        ui.mainClock.advanceTimeBy(1500)
        val before=look()
        ui.runOnUiThread { chosen.value=1 }
        val seen=List(50) { ui.mainClock.advanceTimeByFrame();look()-before }
        ui.mainClock.autoAdvance=true
        check(first>=0 && first-before<=2) { "Beschriftung blitzt auf: $before, $first" }
        check(seen.take(12).all { it<=2 }) { "Beschriftung kommt zu früh: $seen" }
        check(seen.last()>20) { "Beschriftung fehlt: $seen" }
    }

    /** In the light theme the numbers on a world stay readable. */
    @Test fun lightSkiesKeepTheNumbersReadable() {
        for((name,v) in listOf("Hell-Planet" to flight(0,-1,.5,Phase.FIGHT,look="hell"),"Hell-Stern" to flight(-1,3,.5,Phase.FIGHT,look="hell"))) {
            ui.runOnUiThread { ui.activity.setContent {
                val deck=LocalView.current.let { x->remember { SoundDeck(x) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.LIGHT,true) { Box(Modifier.fillMaxSize().background(Night).padding(16.dp)) { FightStage(v,v.fight!!,StageFrame(358.dp,436.dp,1f)) } } }
            } }
            ui.waitForIdle()
            ui.onNodeWithTag("speech").assertIsDisplayed()
            ui.runOnIdle { File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { picture().compress(Bitmap.CompressFormat.PNG,100,it) } }
        }
    }

    /** The story comes with every flight and tells of the chosen pilot. From the second time on, one tap ends it. */
    @Test fun theStoryComesWithEveryFlight() {
        val cabin=androidx.lifecycle.ViewModelProvider(ui.activity)[Cabin::class.java]
        fun wait(done:()->Boolean)=ui.waitUntil(30_000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();done() }
        fun settle()=wait { cabin.ready && !cabin.busy }
        settle()
        if(!cabin.hasGame)return
        // Tests in one process share the saved game, so an earlier one may have left a voyage behind.
        ui.runOnIdle { cabin.ledger.write(Save());cabin.load() }
        settle()
        ui.runOnIdle { cabin.opt(true,Look.DARK) }
        settle()
        check(cabin.story==null) { "Vor dem ersten Flug bleibt es still" }
        ui.onNodeWithTag("pilot-${Pilot.BIT.ordinal}").performClick()
        ui.onNodeWithText("Reise starten").performClick()
        wait { cabin.story==Pilot.BIT && !cabin.busy }
        ui.onNodeWithText("Landen").assertDoesNotExist()
        ui.onNodeWithText("Anfliegen").assertDoesNotExist()
        repeat(3) { ui.onNodeWithTag("prologue").performTouchInput { click(Offset(width/2f,height*.3f)) };ui.waitForIdle() }
        ui.onNodeWithContentDescription(Scene.ASK.text(Pilot.BIT)).assertIsDisplayed()
        ui.onNodeWithTag("prologue-insta").assertDoesNotExist()
        ui.onNodeWithTag("prologue-skip").performClick()
        wait { cabin.story==null && !cabin.busy }
        check(cabin.state.voyage?.pilot==Pilot.BIT && PROLOGUE in cabin.state.meta.hints)
        ui.runOnIdle { cabin.launch(Pilot.VEGA,Tour.ENDLESS) }
        wait { cabin.story==Pilot.VEGA && !cabin.busy }
        ui.onNodeWithTag("prologue-insta").assertIsDisplayed().performClick()
        ui.waitForIdle()
        check(cabin.state.voyage?.pilot==Pilot.VEGA && cabin.story==null)
        ui.onNodeWithTag("prologue").assertDoesNotExist()
    }
}
