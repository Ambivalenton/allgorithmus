package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import java.io.File
import java.time.LocalDate
import kotlin.random.Random
import org.junit.After
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The decorations of the holidays: the right days, and visible in every place without covering the numbers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeastTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    @After fun forget() { Feasts.now=null;Eggs.signs=Signs() }

    @Test fun theCalendarIsRight() {
        fun on(y:Int,m:Int,d:Int)=Feast.on(LocalDate.of(y,m,d))
        for((y,m,d) in listOf(Triple(2024,3,31),Triple(2025,4,20),Triple(2026,4,5),Triple(2027,3,28),Triple(2028,4,16),Triple(2038,4,25)))
            check(Feast.easter(y)==LocalDate.of(y,m,d)) { "$y: ${Feast.easter(y)}" }
        check(Feast.advent(2026)==LocalDate.of(2026,11,29) && Feast.advent(2027)==LocalDate.of(2027,11,28) && Feast.advent(2023)==LocalDate.of(2023,12,3))
        check(on(2026,11,28)==null && on(2026,11,29)==Feast.CHRISTMAS && on(2026,12,24)==Feast.CHRISTMAS && on(2026,12,28)==Feast.CHRISTMAS)
        check(on(2026,12,29)==Feast.SILVESTER && on(2026,12,31)==Feast.SILVESTER && on(2027,1,1)==Feast.NEWYEAR && on(2027,1,3)==Feast.NEWYEAR && on(2027,1,4)==null)
        // 2027: Weiberfastnacht 4 February, Shrove Tuesday 9 February.
        check(on(2027,2,3)==null && on(2027,2,4)==Feast.CARNIVAL && on(2027,2,9)==Feast.CARNIVAL && on(2027,2,10)==null)
        check(on(2027,3,26)==Feast.EASTER && on(2027,3,29)==Feast.EASTER && on(2027,3,30)==null)
        check(on(2027,5,1)==Feast.MAYDAY && on(2027,5,6)==Feast.ASCENSION && on(2027,5,16)==Feast.PENTECOST && on(2027,5,17)==Feast.PENTECOST && on(2027,5,18)==null)
        check(on(2027,10,3)==Feast.UNITY && on(2027,10,31)==Feast.HALLOWEEN && on(2027,11,1)==null && on(2027,11,11)==Feast.MARTIN)
        check(Feast.wish(LocalDate.of(2026,12,23))=="Schöne Adventszeit!" && Feast.wish(LocalDate.of(2026,11,30))=="Schöne Adventszeit!")
        check(Feast.wish(LocalDate.of(2026,12,24))=="Frohe Weihnachten!" && Feast.wish(LocalDate.of(2026,7,1))==null)
        // Every feast comes round every year, whenever Easter is.
        for(y in 2026..2060)check((1..LocalDate.of(y,1,1).lengthOfYear()).mapNotNull { Feast.on(LocalDate.ofYearDay(y,it)) }.toSet().size==Feast.entries.size) { "$y" }
    }

    /** The crew mentions the holiday now and then, and only while it lasts. */
    @Test fun theCrewKnowsTheDay() {
        val v=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
        val f=Fight(Stop.SMALL,300.0,4,4,2,emptyList(),emptyList(),subject=Subject.BWL.title,site=v.here.bodies.first().index)
        fun heard(feast:Feast?)=(0 until 60).flatMap { val c=Chatter(Random(it)) { feast };listOf(c.hello(v,f))+List(8) { c.aside(v,f) } }.map { it.text }
        val fixed={ x:Feast->Script.byFeast.getValue(x).filter { '{' !in it } }
        check(heard(null).none { said->Feast.entries.any { said in fixed(it) } })
        for(x in Feast.entries) {
            val said=heard(x)
            check(said.count { it in fixed(x) } in 20..said.size/3) { "$x: ${said.count { it in fixed(x) }} von ${said.size}" }
            check(said.none { s->Feast.entries.any { it!=x && s in fixed(it) } })
        }
    }

    private fun show(name:String,feast:Feast?,look:Look=Look.DARK,body:@Composable ()->Unit):Bitmap {
        ui.runOnUiThread {
            Feasts.now=feast
            ui.activity.setContent {
                val deck=LocalView.current.let { v->remember { SoundDeck(v) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(look,true) { Box(Modifier.fillMaxSize().background(Night)) { body() } } }
            }
        }
        ui.waitForIdle()
        return shoot(name)
    }
    private fun shoot(name:String):Bitmap=ui.runOnIdle {
        val view=ui.activity.window.decorView
        Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { b->
            view.draw(android.graphics.Canvas(b))
            File(File("build/screens-extra").also { it.mkdirs() },"Fest-$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    private fun differing(a:Bitmap,b:Bitmap,left:Int=0,top:Int=0,width:Int=a.width,height:Int=a.height):Int {
        val x=IntArray(width*height).also { a.getPixels(it,0,width,left,top,width,height) }
        val y=IntArray(width*height).also { b.getPixels(it,0,width,left,top,width,height) }
        return x.indices.count { x[it]!=y[it] }
    }
    private val home=(1..80).map { voyage(it,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L,"fest") }.first { x->x.here.center==Center.SINGLE && x.here.bodies.any { it.kind==Stop.BIG } && x.here.bodies.any { it.kind!=Stop.BIG } }
    @Composable private fun Start(window:Int=330,map:Int=270) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                AllgorithmusMark()
                Column { Title("Allgorithmus",18);Copy(Feasts.now?.greeting ?: "",size=12) }
            }
            Porthole(Pilot.LUNA,true,0.dp,Modifier.fillMaxWidth().height(window.dp))
            Orrery(home.here,listOf(0),1,false,{},Modifier.fillMaxWidth().height(map.dp))
            Box(Modifier.fillMaxWidth().padding(top=12.dp),contentAlignment=Alignment.Center) { NavigationPill({0f},{false},0) {} }
        }
    }
    @Composable private fun Landed(big:Boolean) {
        val b=home.here.bodies.first { (it.kind==Stop.BIG)==big }
        val f=Fight(b.kind,200.0,4,4,3,emptyList(),emptyList(),subject=b.subject.title,site=b.index,score=90.0)
        Box(Modifier.padding(16.dp)) { FightStage(home.copy(phase=Phase.FIGHT,fight=f),f,StageFrame(358.dp,436.dp,1f)) }
    }
    @Composable private fun Stages() { Column { Landed(false);Landed(true) } }

    @Test fun everyFeastDressesTheStartPageAndTheMap() {
        val plain=show("ohne-Start",null) { Start() }
        for(f in Feast.entries) {
            val dressed=show("$f-Start",f) { Start() }
            // Sign, window and map are each different; the glass with the pilot stays free.
            check(differing(plain,dressed,0,0,140,170)>150) { "$f Zeichen" }
            check(differing(plain,dressed,0,170,plain.width,660)>4000) { "$f Fenster" }
            check(differing(plain,dressed,0,830,plain.width,540)>400) { "$f Karte" }
        }
    }
    /** The real start page wears what the calendar says today, and the lights of a week of learning lie on the wreath. */
    @Test fun theAppFollowsTheCalendar() {
        val vm=androidx.lifecycle.ViewModelProvider(ui.activity)[Cabin::class.java]
        ui.waitUntil(30000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();vm.ready && !vm.busy }
        ui.waitForIdle()
        ui.runOnIdle { check(Feasts.now==Feast.on(LocalDate.now())) }
        // Another test may have left a flight behind in the saved game. This one is about the start page.
        // Giving up ends the flight, a second time leaves its summary.
        repeat(2) {
            if(vm.state.voyage!=null)ui.runOnIdle { vm.retire() }
            ui.waitUntil(30000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();!vm.busy }
            ui.waitForIdle()
        }
        check(vm.state.voyage==null)
        for(f in listOf(Feast.CHRISTMAS,Feast.SILVESTER,Feast.NEWYEAR)) {
            ui.runOnIdle { Feasts.now=f;Eggs.signs=Eggs.signs.copy(week=false) }
            ui.waitForIdle()
            shoot("$f-App")
        }
    }
    /** Everything in motion: no moment of any animation fails, and the sky really moves. */
    @Test fun everythingMoves() {
        val clock=mutableFloatStateOf(0f)
        var last:Bitmap?=null
        ui.runOnUiThread { ui.activity.setContent { Canvas(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xff0b0f1c))) {
            Feast.entries.forEachIndexed { i,f->
                val w=size.width/3;val h=size.height/4
                inset(w*(i%3),h*(i/3),size.width-w*(i%3+1),size.height-h*(i/3+1)) {
                    clipRect { feastSky(f,clock.floatValue,false);feastRock(f,Offset(w*.3f,h*.7f),w*.4f,clock.floatValue);feastHat(f,Offset(w*.75f,h*.6f),w*.12f,clock.floatValue)
                        scale(w/90f,w/90f,Offset.Zero) { translate(68f,25f) { feastWindow(f,clock.floatValue) } } }
                }
            }
        } } }
        for(t in listOf(0f,.3f,1.1f,2.4f,5.7f,63.2f,3600.5f)) {
            ui.runOnIdle { clock.floatValue=t }
            ui.waitForIdle()
            val now=shoot("Bewegung-$t")
            last?.let { b->for(i in Feast.entries.indices)check(differing(b,now,b.width/3*(i%3),b.height/4*(i/3),b.width/3,b.height/4)>30) { "${Feast.entries[i]} steht bei $t" } }
            last=now
        }
    }
    @Test fun everyFeastSetsSomethingUpWhereThePilotLands() {
        val plain=show("ohne-Planet",null) { Stages() }
        for(f in Feast.entries) {
            val dressed=show("$f-Planet",f) { Stages() }
            check(differing(plain,dressed)>1500) { "$f" }
            // The numbers in the middle of the world stay as they were.
            check(differing(plain,dressed,plain.width/2-120,420,240,160)==0) { "$f verdeckt die Punkte" }
        }
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun theyFitSmallPhonesAndLightLooks() {
        for(f in listOf(Feast.CHRISTMAS,Feast.SILVESTER,Feast.EASTER,Feast.HALLOWEEN)) {
            show("$f-hell",f,Look.LIGHT) { Start(240,200) }
            show("$f-klein",f) { val b=home.here.bodies.first { it.kind!=Stop.BIG }
                val x=Fight(b.kind,200.0,4,4,3,emptyList(),emptyList(),subject=b.subject.title,site=b.index,score=90.0)
                Box(Modifier.padding(16.dp)) { FightStage(home.copy(phase=Phase.FIGHT,fight=x),x,StageFrame(288.dp,232.dp,1.3f)) } }
        }
    }
}
