package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.random.Random
import org.junit.Rule as JRule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeechTest {
    @get:JRule val ui=createAndroidComposeRule<MainActivity>()

    private val rock=voyage(5,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L).here.bodies.first { it.kind!=Stop.BIG }.index
    private fun flight(pilot:Pilot,f:Fight,id:String="s")=voyage(5,pilot,Tour.ENDLESS,0,emptySet(),0L,id).copy(fight=f,phase=Phase.FIGHT)
    private fun landing(turns:Int=4)=Fight(Stop.SMALL,300.0,turns,4,2,emptyList(),emptyList(),subject=Subject.BWL.title,site=rock)
    private fun answered(f:Fight,ok:Boolean,shield:Boolean=false)=f.copy(turns=f.turns-1,score=f.score+if(ok)60.0 else 0.0,
        played=f.played+Played("x",1,Format.CHOICE,ok,false,60.0,Seal.NONE,"BWL"),
        last=Ignition(emptyList(),if(ok)60.0 else 0.0,f.score,f.score,ok,0,Card(1,"x",Format.CHOICE),false,if(ok)100 else 0,shield=shield))

    /** Many different short lines, none twice, the emphasis always closed and the glossary respected. */
    @Test fun linesAreManyShortAndDifferent() {
        val all=Script.all
        check(all.size>=450) { "nur ${all.size}" }
        val twice=all.groupingBy { it.lowercase() }.eachCount().filter { it.value>1 }.keys
        check(twice.isEmpty()) { "doppelt: $twice" }
        for(s in all) {
            check(s.count { it=='*' }%2==0) { s }
            check(s.length<=76) { "zu lang (${s.length}): $s" }
            for(word in listOf("Treffer","Energie","Rivale","Zug ","Hülle"," - "))check(word !in s) { "$word in: $s" }
        }
        check(Script.many.size>=12 && Script.two.size>=12 && Script.one.size>=12)
        check(Pilot.entries.all { it in Script.byPilot && it in Script.pilotRight && it in Script.pilotWrong } && Subject.entries.all { it in Script.bySubject })
        check(Rule.entries.all { it in Script.rules })
    }

    /** Not everybody who learns here is a trainee, so nobody talks about the training itself. */
    @Test fun nobodyTalksAboutTheTraining() {
        val words=Regex("ausbild|azubi|probezeit|berufsschul|lehrjahr|lehrling|\\bdual|umschul",RegexOption.IGNORE_CASE)
        val found=Script.all.filter { words.containsMatchIn(it) }
        check(found.isEmpty()) { found }
    }

    /** Facts from space come up regularly, fit the place, and use the names of this universe. */
    @Test fun factsFitThePlace() {
        val places=listOf(Script.rocky,Script.gassy,Script.icy,Script.dwarf,Script.sunny,Script.pulling)
        val real=Regex("\\b(Merkur|Venus|Erde|Mars|Jupiter|Saturn|Uranus|Neptun|Pluto|Milchstraße|Andromeda|Voyager)\\b")
        val odd=Script.all.filter { real.containsMatchIn(it) }
        check(odd.isEmpty()) { odd }
        fun heard(f:Fight)=(0 until 40).flatMap { seed->val c=Chatter(Random(seed));List(12) { c.aside(flight(Pilot.NOVA,f),f).text } }
        val sun=landing().copy(stop=Stop.SUN,site=-1,rival=3)
        for((f,mine) in listOf(landing() to Script.rocky,sun to Script.sunny,sun.copy(rival=SINGULARITY_ID) to Script.pulling)) {
            val said=heard(f)
            check(said.any { it in mine } && said.any { it in Script.space }) { mine.first() }
            check(said.none { line->places.any { it!==mine && line in it } }) { mine.first() }
        }
        check(heard(sun).none { "Planet" in it })
    }

    /** The count is always right, always marked, and worded differently each time. No placeholder is left over. */
    @Test fun triesAreToldInManyWays() {
        val chat=Chatter(Random(3))
        val words=mapOf(1 to Regex("[Ee]in|[Ll]etzte|eins|einer|Einmal|Alles oder nichts"),2 to Regex("[Zz]wei|2"))
        for(n in 1..6) {
            val f=landing(n).copy(played=List(2) { Played("x",1,Format.CHOICE,true,false,60.0,Seal.NONE,"BWL") })
            val said=List(12) { chat.count(flight(Pilot.BIT,f),f) }
            check(said.map { it.text }.distinct().size==12) { "$n: ${said.map { it.plain }}" }
            for(l in said) {
                val bold=l.text.split('*').filterIndexed { i,_-> i%2==1 }.joinToString(" ")
                check((words[n] ?: Regex("$n")).containsMatchIn(bold)) { "$n: ${l.text}" }
            }
        }
        for(seed in 0 until 60)for(p in Pilot.entries) {
            val c=Chatter(Random(seed))
            var f=landing()
            val spoken=mutableListOf(c.hello(flight(p,f),f))
            f=answered(f,seed%2==0);spoken+=c.reaction(flight(p,f),f)!!
            repeat(6) { spoken+=c.aside(flight(p,f),f) }
            repeat(2) { spoken+=c.poke(flight(p,f),f,it) }
            spoken+=c.end(flight(p,f),f)
            for(l in spoken)check('{' !in l.text && '}' !in l.text) { l.text }
            check(spoken.map { it.text }.distinct().size==spoken.size) { spoken }
        }
    }

    /** Good and bad answers get fitting words; a kept series is told as such. */
    @Test fun reactionsFitTheAnswer() {
        for(seed in 0 until 80) {
            val c=Chatter(Random(seed))
            val good=answered(landing(),true)
            check(c.reaction(flight(Pilot.NOVA,good),good)!!.say==Say.RIGHT)
            val bad=answered(landing(),false)
            val line=c.reaction(flight(Pilot.NOVA,bad),bad)!!
            check(line.say==Say.WRONG && line.text !in Script.saved)
            val caught=answered(landing(),false,true)
            check(c.reaction(flight(Pilot.LUNA,caught),caught)!!.text in Script.saved)
        }
        // In the middle of a system nobody claims to stand on a planet.
        val sun=landing().copy(stop=Stop.SUN,site=-1,rival=3)
        for(seed in 0 until 200)check(Chatter(Random(seed)).let { c->listOf(c.hello(flight(Pilot.BIT,sun),sun),c.count(flight(Pilot.BIT,sun),sun)) }
            .none { "diesem Planeten" in it.text || "Die Sonne sieht" in it.text })
    }

    /** Every line fits its place in readable letters, on small and large phones and with a large system font. */
    @Test fun everyLineFits() {
        val chat=TextMeasurer(createFontFamilyResolver(ui.activity),Density(2f),LayoutDirection.Ltr,0)
        val lines=Script.all.map { it.replace("{n}","4").replace("{p}","12.400").replace("{ort}","Backuparadies").replace("{serie}","12").replace("{plus}","1.250").replace("{tausch}","2") }
        for((w,h,scale) in listOf(Triple(379,385,1.3f),Triple(358,436,1f),Triple(358,400,1.6f),Triple(328,330,1f),Triple(288,232,1.3f))) {
            val frame=StageFrame(w.dp,h.dp,scale)
            val d=Density(2f,scale)
            for(room in listOf(frame.speech,frame.sunSpeech))for(s in lines) {
                val height=((room.bottom-room.top).value-18f)*2
                val set=chat.speech(s,((room.right-room.left).value*2-52).toInt(),height.toInt(),d,(14.5f*scale.coerceIn(.95f,1.15f)).dp)
                val size=set.layoutInput.style.fontSize.value*scale
                // Above a sun there is a little less room, as its points stand higher.
                check(size>=(if(room==frame.sunSpeech)10.5f else 11f) && set.size.height<=height+1) { "$w x $h bei $scale in $room: $size dp, ${set.size.height} von $height: $s" }
            }
        }
    }

    private fun show(name:String,look:Look=Look.DARK,calm:Boolean=true,body:@Composable ()->Unit) {
        ui.runOnUiThread { ui.activity.setContent {
            val deck=LocalView.current.let { v->remember { SoundDeck(v) } }
            CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(look,calm) { Box(Modifier.fillMaxSize().background(Night).padding(16.dp)) { body() } } }
        } }
        if(calm)ui.waitForIdle()
        if(calm)shot(name)
    }
    private fun shot(name:String) {
        ui.runOnUiThread {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,900,Bitmap.Config.ARGB_8888)
            view.draw(android.graphics.Canvas(bitmap))
            File(File("build/screens").also { it.mkdirs() },"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            bitmap.recycle()
        }
    }
    private fun said()=ui.onAllNodesWithTag("speech").fetchSemanticsNodes().firstOrNull()?.config?.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()

    /** From touchdown to the last try: hello, tries, reaction, tries again. A tap on the bubble always gets an answer. */
    @Test fun thePilotTalksThroughALanding() {
        ui.mainClock.autoAdvance=false
        val fight=mutableStateOf(landing())
        show("",calm=false) { FightStage(flight(Pilot.LUNA,fight.value,"talk"),fight.value,StageFrame(379.dp,385.dp,1.3f)) }
        val film=System.getenv("STAGE_FILM")!=null
        val folder=File("build/film-sprechblase").also { it.deleteRecursively();it.mkdirs() }
        var frame=0
        fun listen(millis:Int):List<String> {
            val heard=mutableListOf<String>()
            for(i in 0 until millis/50) {
                ui.mainClock.advanceTimeBy(50)
                if(i%4==0)said()?.let { if(heard.lastOrNull()!=it)heard+=it }
                if(film && frame<580)ui.runOnUiThread {
                    val view=ui.activity.window.decorView
                    val b=Bitmap.createBitmap(view.width,760,Bitmap.Config.ARGB_8888)
                    view.draw(android.graphics.Canvas(b))
                    File(folder,"%05d.jpg".format(frame++)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,88,it) }
                    b.recycle()
                }
            }
            return heard
        }
        fun set(f:Fight)=ui.runOnUiThread { fight.value=f;androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications() }
        fun List<String>.tells(n:Int)=any { l->Regex(when(n) { 1->"[Ee]in|[Ll]etzte|eins|nichts";2->"[Zz]wei|2";else->"$n" }).containsMatchIn(l) }
        val hello=listen(11_000)
        check(hello.size>=2 && hello.tells(4)) { hello }
        shot("Sprechblase-Ankunft")
        set(answered(fight.value,true))
        val right=listen(8_500)
        check(right.size>=2 && right.tells(3)) { right }
        shot("Sprechblase-Richtig")
        set(answered(fight.value,false))
        val wrong=listen(8_500)
        check(wrong.size>=2 && wrong.tells(2)) { wrong }
        val before=said()
        ui.onNodeWithTag("speech").performTouchInput { click() }
        val answer=listen(600)
        check(answer.last()!=before) { answer }
        // Left alone, the pilot keeps talking for a while, then rests on the tries.
        val alone=listen(120_000)
        check(alone.size>=8 && alone.takeLast(1).tells(2)) { alone }
        check(listen(20_000).size==1)
    }

    /** The bubble in every theme, on a gas giant, before a star and over a world that shines again. */
    @Test fun bubblesInEveryPlace() {
        val gas=voyage(5,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L).here.bodies.firstOrNull { it.kind==Stop.BIG }?.index ?: rock
        for((i,p) in Pilot.entries.withIndex()) {
            val f=when(i%3) { 0->landing();1->landing().copy(stop=Stop.BIG,site=gas,score=160.0);else->landing().copy(stop=Stop.SUN,site=-1,rival=i,score=90.0) }
            show("Sprechblase-${p.title}",if(i==3)Look.LIGHT else if(i==4)Look.POP else Look.DARK) { FightStage(flight(p,f,"b$i"),f,StageFrame(379.dp,385.dp,1.3f)) }
            ui.onNodeWithTag("speech").assertIsDisplayed()
        }
        val f=landing()
        show("Sprechblase-klein") { FightStage(flight(Pilot.OTTA,f,"klein"),f,StageFrame(288.dp,232.dp,1.3f),modifier=Modifier.width(288.dp)) }
        ui.onNodeWithTag("speech").assertIsDisplayed()
    }
}
