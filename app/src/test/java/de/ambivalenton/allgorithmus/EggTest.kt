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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import java.io.File
import org.junit.After
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The small surprises: when they appear, and that they can be seen where they belong. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EggTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    @After fun forget() { Eggs.signs=Signs() }
    private val vm get()=ViewModelProvider(ui.activity)[Cabin::class.java]
    private fun settle() {
        val cabin=vm
        ui.waitUntil(30000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            check(cabin.issue==null) { cabin.issue!! }
            cabin.ready && !cabin.busy
        }
        ui.waitForIdle()
    }
    private fun picture(name:String):Bitmap=ui.runOnIdle {
        val view=ui.activity.window.decorView
        Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { b->
            view.draw(android.graphics.Canvas(b))
            File(File("build/screens").also { it.mkdirs() },"Ei-$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
        }
    }
    private fun show(name:String,signs:Signs,look:Look=Look.DARK,calm:Boolean=true,body:@Composable ()->Unit):Bitmap {
        ui.runOnUiThread {
            Eggs.signs=signs
            ui.activity.setContent {
                val deck=LocalView.current.let { v->remember { SoundDeck(v) } }
                CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(look,calm) { Box(Modifier.fillMaxSize().background(Night)) { body() } } }
            }
        }
        ui.waitForIdle()
        return picture(name)
    }
    /** How many pixels two pictures of the same place do not share. */
    private fun differing(a:Bitmap,b:Bitmap):Int {
        val x=IntArray(a.width*a.height).also { a.getPixels(it,0,a.width,0,0,a.width,a.height) }
        val y=IntArray(b.width*b.height).also { b.getPixels(it,0,b.width,0,0,b.width,b.height) }
        return x.indices.count { x[it]!=y[it] }
    }

    @Test fun signsFollowThePlayer() {
        settle()
        val bank=vm.mind.bank
        val wiso=bank.first { it.subject=="WiSo" && it.kind==Kind.SINGLE }
        val bwl=bank.first { it.subject=="BWL" && it.kind==Kind.SINGLE }
        fun answer(q:Exercise,right:Boolean,ms:Long=20_000,aided:Boolean=false)=Attempt(q.id,1L,if(right)100 else 0,ms,false,aided,2L,"Quiz")
        fun mind(vararg a:Attempt)=Mind(bank,a.toList())
        fun many(n:Int,make:(Int)->Attempt)=Array(n,make)
        val day=20_000L
        fun look(m:Mind=mind(),s:Save=Save(),hour:Int=12)=signs(s,m,day,hour)

        // Nothing at all for somebody who has just started.
        check(look()==Signs())
        // The heart needs a few answers and belongs to the better subject, not to the one practised most.
        check(mind(*many(4) { answer(wiso,true) }).favourite()==null)
        check(mind(*many(6) { answer(wiso,true) },*many(12) { answer(bwl,it%2==0) }).favourite()==Subject.WISO)
        check(mind(*many(5) { answer(wiso,true) },*many(60) { answer(bwl,it!=0) }).favourite()==Subject.BWL)
        check(mind(*many(8) { answer(wiso,false) }).favourite()==null)
        // Hints do not count as known.
        check(mind(*many(8) { answer(wiso,true,aided=true) }).favourite()==null)

        check(look(hour=23).night && look(hour=4).night && !look(hour=5).night && look(hour=6).dawn && !look(hour=8).dawn)
        check(look(s=Save(days=(day-6..day).toSet())).week && look(s=Save(days=(day-7..day-1).toSet())).week)
        check(!look(s=Save(days=(day-5..day).toSet())).week)
        check(look(s=Save(days=setOf(day-7))).away && !look(s=Save(days=setOf(day-6))).away && !look(s=Save(days=setOf(day-30,day))).away)

        check(look(mind(*many(3) { answer(wiso,false) })).stuck)
        check(!look(mind(*many(3) { answer(wiso,false) },answer(wiso,true))).stuck)
        check(look(mind(*many(3) { answer(wiso,true,2000) })).swift && !look(mind(*many(3) { answer(wiso,true,60_000) })).swift)
        check(look(mind(answer(wiso,true,200_000))).thorough && !look(mind(answer(wiso,false,200_000))).thorough)

        check(look(s=Save(meta=Meta(sheets=listOf(Sheet("AP1",1,92))))).scholar && !look(s=Save(meta=Meta(sheets=listOf(Sheet("AP1",1,91))))).scholar)
        check(look(s=Save(meta=Meta(ap1=day+1))).clover && look(s=Save(meta=Meta(ap1=day))).clover && !look(s=Save(meta=Meta(ap1=day+2))).clover)
        check(look(mind(*many(99) { answer(wiso,true) })).satellites==0 && look(mind(*many(500) { answer(wiso,true) })).satellites==2)
        check(lookedUp(" luna ")==Pilot.LUNA && lookedUp("lun")==null)
    }

    /** Pennant and plaster are kept for one system. A flight saved before they existed still opens. */
    @Test fun planetsRememberHowTheyWereWon() {
        val v=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
        val b=v.here.bodies.first()
        fun won(vararg right:Boolean,before:Voyage=v):Voyage {
            val q=vm.mind.bank.first { it.kind==Kind.SINGLE }
            val card=Card(1,q.id,Format.CHOICE)
            val played=right.map { Played(q.id,1,Format.CHOICE,it,false,10.0,Seal.NONE) }
            val f=Fight(b.kind,20.0,2,4,0,listOf(card),emptyList(),subject=b.subject.title,site=b.index,played=played,active=1,score=0.0)
            return before.copy(phase=Phase.FIGHT,site=b.index,fight=f).resolve(q,100)
        }
        settle()
        won(true,true).let { check(it.phase==Phase.RESULT && b.index in it.flawless && b.index !in it.patched) }
        check(b.index !in won(true,false).flawless)
        check(b.index in won(true,before=v.copy(tints=mapOf(b.index to .4))).patched)
        val gone=won(true,true).copy(phase=Phase.SHOP,shop=Shop(emptyList()),stop=2,flawless=setOf(0),patched=setOf(1)).leave()
        check(gone.system==2 && gone.flawless.isEmpty() && gone.patched.isEmpty())
        val old=store.encodeToString(Voyage.serializer(),v).replace(",\"flawless\":[]","").replace(",\"patched\":[]","")
        check("flawless" !in old && store.decodeFromString(Voyage.serializer(),old)==v)
    }

    /** Hard hat and sunglasses wait for system 6, and the glasses for ten times the goal with one attempt. */
    @Test fun theRareOnesWait() {
        val v=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
        fun won(system:Int=6,score:Double=1000.0,answers:Int=1,kept:Double=0.0,rival:Int=-1)=v.copy(system=system,
            fight=Fight(Stop.SMALL,100.0,2,4,0,emptyList(),emptyList(),score=score,kept=kept,played=List(answers) { Played("x",1,Format.CHOICE,true,false,score,Seal.NONE) }),
            outcome=Outcome(true,Stop.SMALL,emptyList(),0.0,false,false,false,rival,score,100.0)).dazzling
        check(won() && !won(system=5) && !won(score=999.0) && !won(answers=2) && !won(kept=40.0) && !won(rival=1))
        val last=v.copy(system=6,hulls=1)
        check(last.guarded && !last.copy(system=5).guarded && !last.copy(hulls=2).guarded)
    }

    /** The dwarf planet has a heart in the best subject and nowhere else. */
    @Test fun onlyTheFavouriteCarriesAHeart() {
        val subjects=listOf(Subject.WISO,Subject.NETZWERKE,Subject.BWL)
        @Composable fun dwarfs()=Canvas(Modifier.fillMaxSize()) {
            subjects.forEachIndexed { row,s-> for(i in 0..1)
                world(Offset(size.width*(.27f+.46f*i),size.height*(row+.5f)/3),size.width*.2f,Stop.DWARF,s.color,Offset(-.62f,-.78f),false,.2f,row*7+3,i.toFloat(),4f,Vessel()) }
        }
        val none=show("Zwerge-ohne",Signs()) { dwarfs() }
        val one=show("Zwerge-WiSo",Signs(favourite=Subject.WISO)) { dwarfs() }
        fun part(b:Bitmap,row:Int)=Bitmap.createBitmap(b,0,b.height*row/3,b.width,b.height/3)
        check(differing(part(none,0),part(one,0))>5000)
        for(row in 1..2)check(differing(part(none,row),part(one,row))==0) { "Herz auch bei ${subjects[row]}" }
    }

    @Test fun theyShowUpWhereTheyBelong() {
        val v=(1..80).map { voyage(it,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L,"ei") }.first { x->x.here.center==Center.SINGLE && x.here.bodies.any { it.moonCount>1 } }
        val body=v.here.bodies.first { it.moonCount>1 }
        fun compare(name:String,signs:Signs,least:Int=60,body:@Composable ()->Unit) {
            val plain=show("$name-ohne",Signs(),body=body)
            val egg=show(name,signs,body=body)
            check(differing(plain,egg)>least) { "$name ist nicht zu sehen: ${differing(plain,egg)}" }
        }
        val f=Fight(body.kind,200.0,4,4,3,emptyList(),emptyList(),subject=body.subject.title,site=body.index,score=90.0)
        compare("Buehne",Signs(stuck=true,night=true)) { Box(Modifier.padding(16.dp)) { FightStage(v.copy(phase=Phase.FIGHT,fight=f),f,StageFrame(358.dp,436.dp,1f)) } }
        compare("Fenster-Woche",Signs(week=true,dawn=true)) { Porthole(Pilot.LUNA,true,0.dp,Modifier.fillMaxWidth().height(400.dp)) }
        compare("Fenster-Pause",Signs(away=true)) { Porthole(Pilot.BIT,true,0.dp,Modifier.fillMaxWidth().height(400.dp)) }
        compare("Karte",Signs(days=12,satellites=3,swift=true)) {
            Orrery(v.here,listOf(0,1),2,false,{},Modifier.fillMaxWidth().height(420.dp),v.rivalsAt(1),flawless=setOf(0),patched=setOf(1))
        }
        compare("Dock",Signs(thorough=true)) { Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { NavigationPill({0f},{false},0) {} } }
        compare("Kopf",Signs(scholar=true)) { Box(Modifier.padding(60.dp).graphicsLayer { scaleX=2f;scaleY=2f }) { AllgorithmusMark() } }
        show("Kleinkram",Signs()) {
            Column(Modifier.padding(40.dp),verticalArrangement=Arrangement.spacedBy(26.dp)) {
                Row(Modifier.graphicsLayer { scaleX=1.6f;scaleY=1.6f;transformOrigin=androidx.compose.ui.graphics.TransformOrigin(0f,0f) },horizontalArrangement=Arrangement.spacedBy(8.dp)) { Hulls(v.copy(system=6,hulls=1));Funds(0);Funds(ANSWER);Funds(7) }
                Canvas(Modifier.size(110.dp)) { helmet() }
                DizzyDie(Milk,Modifier.size(60.dp))
                Canvas(Modifier.size(60.dp)) { fourLeaves(1f) }
                Canvas(Modifier.size(100.dp)) { umbrella(Offset(size.width/2,size.height),size.width*.8f) }
                CrewEntry(Pilot.LUNA,true)
                Canvas(Modifier.fillMaxWidth().height(110.dp)) { saucer(.55f,1f) }
            }
        }
    }

    /** In the running app: the shop with a full rack and a dizzy die, and the debriefing of a runaway win. */
    @Test fun theyLiveInTheApp() {
        settle()
        val base=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
        val rack=listOf("taschenrechner","glossar","checkliste","sla","dailyscrum").mapIndexed { i,k->Owned(i+1,k) }
        ui.runOnIdle { vm.travel(base.copy(system=6,phase=Phase.SHOP,funds=ANSWER,hulls=1,modules=rack,nextUid=9,shop=Shop(listOf(Offer(OfferKind.MODULE,"kanban",5)),rerolls=DIZZY))) }
        settle()
        picture("Shop")
        ui.onNodeWithContentDescription("$ANSWER Funken").performClick()
        ui.waitForIdle()
        ui.mainClock.advanceTimeBy(1500)
        ui.onNodeWithText("$ANSWER. Die Antwort",substring=true).assertExists()
        ui.onNodeWithContentDescription("Schließen").performClick()
        ui.mainClock.advanceTimeBy(1500)
        val b=base.here.bodies.first { it.kind!=Stop.BIG }
        for((score,target) in listOf(2400.0 to 200.0,202.0 to 200.0)) {
            val f=Fight(b.kind,target,2,4,0,emptyList(),emptyList(),subject=b.subject.title,site=b.index,score=score,played=listOf(Played("x",1,Format.CHOICE,true,false,score,Seal.NONE)))
            ui.runOnIdle { vm.travel(base.copy(system=6,phase=Phase.RESULT,site=b.index,visited=listOf(b.index),fight=f,outcome=Outcome(true,b.kind,listOf(Item("Sieg",3)),0.0,false,false,false,-1,score,target))) }
            settle()
            ui.mainClock.advanceTimeBy(6000)
            picture(if(score>300)"Sonnenbrille" else "Punktlandung")
            if(score<300)ui.onNodeWithText("Punktlandung!").assertExists() else ui.onNodeWithText("Punktlandung!").assertDoesNotExist()
        }
        ui.runOnIdle { vm.travel(base);vm.glossary=true }
        settle()
        ui.waitUntil(20000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();vm.report!=null }
        ui.onNodeWithTag("find").performClick()
        settle()
        ui.onNodeWithTag("search").performTextInput("Kernel")
        settle()
        ui.onNodeWithTag("crew-entry").assertExists()
        picture("Lexikon")
    }

    /** The start page on the evening before the exam, after a very good rehearsal, on a phone with large type. */
    @Test @Config(qualifiers="w360dp-h740dp-port-xhdpi",fontScale=1.3f)
    fun theStartPageKeepsItsRoom() {
        settle()
        // Tests in one process share the saved game, so an earlier one may have left a voyage behind.
        ui.runOnIdle { vm.ledger.write(Save());vm.load() }
        settle()
        ui.runOnIdle { vm.meta { it.copy(ap1=java.time.LocalDate.now().toEpochDay()+1,sheets=listOf(Sheet("AP1",1,95))) } }
        settle()
        check(Eggs.signs.clover && Eggs.signs.scholar)
        ui.onNodeWithText("morgen",substring=true).assertIsDisplayed()
        picture("Startseite-gross")
        // The seventh tap on the sign is a wish.
        val before=Eggs.wishes
        repeat(7) { ui.onNodeWithTag("sign").performClick() }
        ui.waitForIdle()
        ui.runOnIdle { check(Eggs.wishes==before+1) }
    }

    @Test @Config(qualifiers="w360dp-h740dp-port-xhdpi",fontScale=1.3f)
    fun theyFitLargeTypeAndLightLooks() {
        settle()
        for(look in listOf(Look.DARK,Look.LIGHT))show("Regen-$look",Signs(),look) {
            ShowerResult(Shower(9,emptyList(),listOf("RAID 1" to "a","Skonto" to "b","VPN" to "c"),2,30,7),Subject.NETZWERKE.color,Modifier.fillMaxSize().padding(20.dp))
        }
        show("Hell",Signs(thorough=true,scholar=true,days=12),Look.LIGHT) {
            val v=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(24.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) { AllgorithmusMark();Hulls(v.copy(system=6,hulls=1));Funds(0);Funds(ANSWER) }
                DizzyDie(Milk,Modifier.size(40.dp))
                CrewEntry(Pilot.BIT,true)
                Orrery(v.here,listOf(0),1,false,{},Modifier.fillMaxWidth().height(300.dp),flawless=setOf(0))
                NavigationPill({0f},{false},0) {}
            }
        }
    }
}
