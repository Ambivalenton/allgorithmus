package de.tomczyk.allgorithmus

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
        val item=ui.onNodeWithText(text)
        if(!item.isDisplayed())item.performScrollTo()
        item.performClick()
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
        check(vm.mind.bank.size==if(sample)5808 else 0){"count=${vm.mind.bank.size} packs=${vm.packs.size}"}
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
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun examDossierKeepsItsAttachmentsAndAllPartsAfterFiltering() {
        settle()
        val files=vm.mind.bank.mapNotNull { it.dossier }.distinctBy { it.id }
        check(files.size==6 && files.sumOf { it.attachments.size }==20)
        check(Filter().pool(vm.mind,emptySet()).none { it.dossier!=null })
        step {
            filter=Filter(Mode.CASE,file="F01",count=5,kinds=setOf(Kind.NUMBER),fields=setOf(3))
            quiz()
        }
        check(vm.state.round!!.ids==List(6){ "F01"+(it+1) })
        tap("Unterlagen")
        fun attachment(description:String) {
            val item=ui.onNodeWithContentDescription(description)
            if(!item.isDisplayed())item.performScrollTo()
            item.performClick()
            settle()
        }
        attachment("Anlage B · Eingetragene IPv4-Adressen")
        ui.onNodeWithText("B · Eingetragene IPv4-Adressen").assertExists()
        render("Fallakte-Anlage")
        step { answer(state.round!!,mind.byId.getValue("F011").solution,emptySet(),true,5000) }
        step { next() }
        ui.onNodeWithText("IPv4-Reserve berechnen").assertExists()
        ui.onNodeWithText("B · Eingetragene IPv4-Adressen").assertExists()
        attachment("Anlage C · Vorgaben der Leitung")
        val chart=ui.onNodeWithTag("chart")
        if(!chart.isDisplayed())chart.performScrollTo()
        chart.performClick()
        settle()
        ui.onNodeWithTag("chart-large").assertIsDisplayed()
        ui.onNodeWithContentDescription("Schaubild schließen").performClick()
        settle()
        step { answer(state.round!!,"10",emptySet(),true,5000) }
        check(vm.state.round!!.results==listOf(100,100))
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
        val seed=(0..200).first { Moon.LAB in galaxy(it,7,0).worlds[0].moons }
        step { move(Flight(seed,Pilot.VEGA,7,mix=0)) }
        render("Schmal")
        val m=vm.state.flight!!.map.worlds[0].moons.indexOf(Moon.LAB)
        ui.onNodeWithTag("planet-0").performClick()
        settle()
        ui.onNodeWithTag("moon-$m").performClick()
        render("Mond")
        tap("Zum Mond fliegen")
        val puzzle=vm.state.flight!!
        render("Byte")
        step { unlock(puzzle.cipher) }
        check(vm.state.flight!!.money==30 && vm.state.round!!.ids.size==1)
        step { aid(397) }
        step { answer(state.round!!,"",emptySet(),true,15000) }
        step { next() }
        check(vm.state.flight!!.trail==mapOf(0 to m))
        step { retire() }
        step { filter=Filter(timer=true,count=1);quiz() }
        val r=vm.state.round!!
        step { answer(r,mind.byId.getValue(r.current!!).solution,emptySet(),true,r.clock*1000L) }
        check(vm.state.round!!.expired && vm.state.round!!.correct==0)
    }
    @Test fun allLooksAndDenseOrbits() {
        settle()
        val seed=(0..9999).first {val map=galaxy(it,77);map.worlds.size==13 && map.suns.size==3}
        step { move(Flight(seed,Pilot.BIT,77)) }
        for(look in Look.entries) {
            step {opt(look=look)}
            render("Map"+look.name)
            check(vm.ledger.read().look==look)
        }
        step {opt(look=Look.DARK)}
        ui.onNodeWithTag("planet-11").performClick()
        settle()
        ui.onNodeWithText("Im Shop landen").assertExists()
        ui.onNodeWithContentDescription("Zurück zur Karte").performClick()
        settle()
        ui.onNodeWithTag("planet-11").assertExists()
        val second=(0..9999).first { val m=galaxy(it,5);m.worlds.size==6 && m.suns.size==1 }
        step {move(Flight(second,Pilot.LUNA,5))}
        render("System5")
        val worlds=vm.state.flight!!.map.worlds
        for(i in worlds.indices) {
            ui.onNodeWithTag("planet-$i").performClick()
            settle()
            ui.onNodeWithText(worlds[i].name).assertIsDisplayed()
            ui.onNodeWithText("Im Shop landen").assertIsDisplayed()
            ui.onNodeWithContentDescription("Zurück zur Karte").performClick()
            settle()
        }
    }
    @Test fun launcherThemeAndPaperFilters() {
        settle()
        val icon=ui.activity.getDrawable(R.mipmap.allgorithmus) as android.graphics.drawable.AdaptiveIconDrawable
        check(icon.monochrome!=null)
        val old=org.json.JSONObject(Save(Flight(4,Pilot.LUNA)).json()).apply { remove("look") }
        val fallback=decode(old.toString())
        check(fallback.look==Look.DARK && fallback.flight?.seed==4)
        ui.onNodeWithContentDescription("Design und Bewegung").performClick()
        settle()
        ui.onNodeWithText("AMOLED").assertIsDisplayed()
        ui.onNodeWithContentDescription("Profil schließen").performClick()
        settle()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        ui.onNodeWithText("Prüfung & Niveau").performClick()
        settle()
        ui.onNodeWithText("Digitales Geschäftsmodell").performClick()
        settle()
        val selected=vm.filter.pool(vm.mind,emptySet())
        check(selected.isNotEmpty() && selected.all {it.exam=="AP2" && "Digitales Geschäftsmodell" in it.tags})
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun helpIsAvailableInSettingsAndDuringTravel() {
        settle()
        ui.onNodeWithContentDescription("Design und Bewegung").performClick()
        settle()
        tap("Impressum & Hilfe")
        ui.onNodeWithText("Ein Projekt von Erik Tomczyk").assertIsDisplayed()
        ui.onNodeWithText("vollständig mit künstlicher Intelligenz",substring=true).assertExists()
        ui.onNodeWithText("keine Garantie",substring=true).assertExists()
        ui.onNodeWithText("Unter „Quiz“",substring=true).performScrollTo().assertIsDisplayed()
        tap("Verstanden")
        ui.onNodeWithContentDescription("Profil schließen").performClick()
        settle()
        step {launch(Pilot.LUNA,827)}
        val runId=vm.state.flight!!.runId
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        tap("Impressum & Hilfe")
        ui.onNodeWithText("Ein Projekt von Erik Tomczyk").assertIsDisplayed()
        tap("Verstanden")
        ui.onNodeWithText("Reise aufgeben").assertIsDisplayed()
        check(vm.state.flight!!.runId==runId)
    }
    @Test fun travelShopAndQuiz() {
        settle()
        step {launch(Pilot.LUNA,827)}
        render("Map")
        val map=vm.state.flight!!.map
        ui.onNodeWithTag("planet-0").performClick()
        render("Zoom")
        ui.onNodeWithText(map.worlds.first().name).assertIsDisplayed()
        val moon=map.worlds.first().moonNames.first()
        ui.onNodeWithContentDescription(moon,substring=true).assertExists()
        tap("Im Shop landen")
        render("Shop")
        ui.onNodeWithText("Quiz").assertDoesNotExist()
        ui.onRoot().performTouchInput {swipeLeft()}
        settle()
        check(vm.page==0)
        ui.onNodeWithText("Orbit-Shop").assertExists()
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
        ui.onNodeWithTag("sun-2").performClick()
        render("Sonne")
        ui.onNodeWithText(map.sunNames.getValue(2)).assertIsDisplayed()
        tap("Herausfordern")
        render("Fight")
        check(vm.state.round!!.ids.all {id->vm.mind.byId.getValue(id).let {it.exam=="AP1" && it.kind==Kind.SINGLE && it.module=="A02"}})
        check(vm.state.round!!.options==2 && vm.state.round!!.clocks.all {it==0})
        ui.onNodeWithText(map.sunNames.getValue(2)).assertIsDisplayed()
        repeat(3) {
            step { val r=state.round!!;answer(r,mind.byId.getValue(r.current!!).solution,emptySet(),true,15000) }
            step { next() }
        }
        check(vm.state.flight!!.cleared)
        tap("Ins nächste System")
        check(vm.state.flight!!.sector==2 && vm.state.flight!!.capacity==7)
        ui.onNodeWithText("Quiz").assertDoesNotExist()
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        ui.onNodeWithText("Reise aufgeben").assertExists()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("Quiz")
        step { filter=Filter(Mode.RANDOM,subjects=setOf("Datenbanken"),count=2,recall=true) }
        ui.onNodeWithText("Quiz starten · 2").performClick()
        settle()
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
        ui.onNodeWithText("Design").performClick()
        render("Design")
        ui.onNodeWithText("Hell").performClick()
        settle()
        check(vm.state.look==Look.LIGHT)
        ui.onNodeWithContentDescription("Profil schließen").performClick()
        render("Light")
        check(vm.state.flight!!.sector==2)
        check(vm.mind.history.size==7)
        val expected=vm.state
        check(vm.ledger.read()==expected)
        step { ledger.close(); load() }
        check(vm.state==expected && vm.mind.history.size==7)
    }

    @Test fun correctAndFallingGapAndDailyRecord() {
        settle()
        val cards=vm.mind.bank.filter {it.kind==Kind.TERM}
        val gap=cards.first {it.solution=="Workflow"}
        val long=cards.maxBy {it.solution.length}
        step { quiz(listOf(gap.id,long.id,gap.id)) }
        tap("Weiß ich nicht")
        check(vm.state.days.isEmpty())
        tap("Weiter")
        ui.onNodeWithTag("answer").performTextInput("Datenzugriff")
        settle()
        ui.mainClock.autoAdvance=false
        try {
            tap("Prüfen")
            ui.mainClock.advanceTimeBy(332)
            render("Letters")
        } finally {ui.mainClock.autoAdvance=true}
        settle()
        check(vm.state.days.size==1 && vm.state.round!!.newDay)
        ui.onNodeWithTag("sentence").assertTextContains(long.solution,substring=true)
        render("GapMiss")
        tap("Weiter")
        ui.onNodeWithTag("answer").performTextInput("Workflow")
        tap("Prüfen")
        check(vm.state.days.size==1 && !vm.state.round!!.newDay)
        ui.onNodeWithTag("sentence").assertTextContains("Workflow",substring=true)
        render("GapHit")
        check(vm.ledger.read()==vm.state)
        tap("Auswertung")
        tap("Zum Quiz")
    }
    @Test fun scoringReplayAndTray() {
        settle()
        val flight=Flight(827,Pilot.BIT,combo=2,bag=listOf(81,82,83,84,86,89)).enter(0)
        step {move(flight)}
        render("Modules")
        ui.onNodeWithTag("module-0").performScrollTo().performClick()
        settle()
        ui.onNodeWithText("Verkauf +5").assertExists()
        step {depart()}
        val r=vm.state.round!!
        val q=vm.mind.byId.getValue(r.current!!)
        ui.mainClock.autoAdvance=false
        try {
            step {answer(r,"",q.right,false,1000)}
            ui.mainClock.advanceTimeBy(665)
            render("Resonance")
        } finally {ui.mainClock.autoAdvance=true}
        settle()
        check(vm.state.round!!.steps.size>=8)
        val after=vm.state
        render("Award")
        ui.onNodeWithTag("score-details").performClick()
        render("Receipt")
        tap("Erneut")
        check(after==vm.state && vm.ledger.read()==after && vm.mind.history.size==1)
        tap("Weiter")
        check(vm.state.flight!!.score==after.flight!!.score)
    }

    @Test fun alertsAreOptInAndHaveNoExactAlarmRequirement() {
        settle()
        val ctx=ui.activity
        val alerts=ctx.getSharedPreferences("daily_settings",0)
        check(!alerts.getBoolean("active",false))
        val app=ctx.application
        val perm=android.Manifest.permission.POST_NOTIFICATIONS
        val alarm=org.robolectric.Shadows.shadowOf(ctx.getSystemService(android.app.AlarmManager::class.java)!!)
        org.robolectric.Shadows.shadowOf(app).denyPermissions(perm)
        LearningReminder.set(ctx,true,1200)
        check(!alerts.getBoolean("active",false))
        org.robolectric.Shadows.shadowOf(app).grantPermissions(perm)
        LearningReminder.set(ctx,true,1200)
        try {
            check(alerts.getBoolean("active",false))
            val first=alarm.scheduledAlarms.size
            check(first>=1)
            LearningReminder.plan(ctx)
            check(alarm.scheduledAlarms.size==first)
            LearningReminder.set(ctx,false,1200)
            check(alarm.scheduledAlarms.size==first-1)
        } finally {LearningReminder.set(ctx,false,1200)}
        ui.onNodeWithContentDescription("Design und Bewegung").performClick()
        settle()
        tap("Haptik")
        tap("Effekttöne")
        val audio=ctx.getSharedPreferences("sound",0)
        check(!audio.getBoolean("touch",true) && !audio.getBoolean("effects",true))
        check(!audio.getBoolean("music",false))
    }

    @Test fun feedbackInEveryFormatAndQuietMode() {
        settle()
        val cards=listOf(Kind.MULTI,Kind.NUMBER,Kind.TEXT,Kind.TERM).map {kind->
            vm.mind.bank.first {it.kind==kind && (kind!=Kind.MULTI || it.promptPattern=="pair-example")}
        }
        step { quiz(cards.map {it.id}) }
        for((i,card) in cards.withIndex()) {
            if(i==3)step {opt(calm=true)}
            if(i==0)render("Double")
            val r=vm.state.round!!
            step {answer(r,if(card.choice)"" else if(card.open)"Eine erste Idee" else card.solution,card.right,!card.choice,7000)}
            render("Solution"+card.kind.name)
            if(!card.open)check(vm.state.round!!.results.last()==100)
            if(i==3)ui.onNodeWithTag("sentence").assertTextContains(card.solution,substring=true)
            step {next()}
        }
        check(vm.state.round!!.done)
    }
    @Test fun pauseAndReturnWithAnswerAndScores() {
        settle()
        step {launch(Pilot.LUNA,80)}
        step {land(0,-1)}
        step {depart()}
        val r=vm.state.round!!
        val correct=vm.mind.byId.getValue(r.current!!).right.first()
        ui.onNodeWithTag("option-$correct").performClick()
        settle()
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        tap("Quiz")
        check(vm.state.parked?.ids==r.ids && vm.state.parked?.selected==listOf(correct))
        step {filter=Filter(count=1);quiz()}
        step {endQuiz()}
        step {ledger.close();load()}
        check(vm.state.parked?.ids==r.ids)
        tap("Reise")
        check(vm.state.parked==null && vm.state.round!!.ids==r.ids)
        ui.onNodeWithTag("option-$correct").assertIsSelected()
        tap("Prüfen")
        check(vm.state.ranking.single().points==vm.state.high)
        step {next()}
        step {retire()}
        tap("Lokale Rangliste")
        ui.onNodeWithText("#1").assertExists()
        render("Ranking")
    }
    @Test fun illustratedCardsAndErrorDetails() {
        settle()
        val visual=Filter(visual=true)
        check(visual.pool(vm.mind,emptySet()).size==86)
        val cards=listOf("V00A","V01B","V02A","V15A","V04A","V19A","B06-M1","Z01A","Z03A","U018")
        step {quiz(cards)}
        for((i,id) in cards.withIndex()) {
            val q=vm.mind.byId.getValue(id)
            if(q.exhibit!=null) {
                ui.onNodeWithTag("chart").assertExists()
                render("Grafik$i")
                if(id=="Z01A")ui.onNodeWithText("Kasse komplett").assertExists()
                if(id=="Z03A")ui.onNodeWithText("89").assertExists()
                if(i==0 || id=="Z01A" || id=="Z03A") {
                    ui.onNodeWithTag("chart").performClick()
                    settle()
                    ui.onNodeWithTag("chart-large").assertIsDisplayed()
                    ui.onNodeWithContentDescription("Schaubild schließen").performClick()
                    settle()
                    ui.onNodeWithTag("chart-large").assertDoesNotExist()
                }
            }
            val response=when {
                id=="U018"->"WHERE AVG(Dauer) > 20"
                q.kind==Kind.MULTI->"SELECT · GROUP BY"
                else->"falsch"
            }
            step {answer(state.round!!,response,emptySet(),true,4000)}
            ui.onNodeWithText("Antwort falsch").assertExists()
            if(id=="U018") {
                ui.onNodeWithText("WHERE filtert einzelne Zeilen vor der Gruppierung.").assertExists()
            }
            if(i==5 || i==6)render("Falsch$i")
            step {next()}
        }
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun newExhibitsStayInTheQuizOnNarrowScreens() {
        settle()
        val cards=vm.mind.bank.filter { it.id.matches(Regex("Z[0-9]{2}A")) }
        check(cards.size==22)
        step { quiz(cards.map { it.id }) }
        for(q in cards) {
            val figure=checkNotNull(q.exhibit)
            val chart=ui.onNodeWithTag("chart")
            chart.performScrollTo()
            chart.assertIsDisplayed()
            if(q.id in setOf("Z01A","Z03A","Z16A")) {
                render("AnlageSchmal-${figure.style}")
                chart.performClick()
                settle()
                ui.onNodeWithTag("chart-large").assertIsDisplayed()
                ui.onNodeWithContentDescription("Schaubild schließen").performClick()
                settle()
            }
            step { answer(state.round!!,q.solution,emptySet(),true,4000) }
            step { next() }
        }
    }

}
