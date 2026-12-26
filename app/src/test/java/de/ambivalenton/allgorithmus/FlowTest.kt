package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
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
            // The story has a test of its own.
            if(cabin.ready && !cabin.busy && cabin.story!=null)cabin.storyTold()
            cabin.ready && !cabin.busy
        }
        ui.waitForIdle()
    }
    /** Opens the results from the dock and waits until they are counted. */
    private fun results() {
        ui.onNode(hasText("Ergebnisse") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        settle()
        counted()
    }
    private fun counted() {
        ui.waitUntil(20000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();vm.report?.mind===vm.mind }
        settle()
    }
    /** Opens the glossary with the key on the page in front. The neighbouring page has one of its own, out of sight. */
    private fun glossary() {
        val keys=ui.onAllNodesWithTag("glossary")
        keys[keys.fetchSemanticsNodes().indices.first { keys[it].isDisplayed() }].performClick()
        settle()
    }
    /** Waits until every galaxy is painted and the stars learned last are lit. */
    private fun painted() {
        ui.waitUntil(20000) { Islands.idle }
        ui.mainClock.advanceTimeBy(4500)
        settle()
    }
    private fun step(block:Cabin.()->Unit) {
        val m=vm
        ui.runOnIdle { m.block() }
        settle()
    }
    /** Scrolls to a node only inside a scrolling list. Elsewhere it waits until an entering animation has brought it on screen. */
    private fun reach(item:SemanticsNodeInteraction) {
        if(item.isDisplayed())return
        val scrollable=runCatching { item.assert(hasAnyAncestor(hasScrollAction())) }.isSuccess
        if(scrollable)item.performScrollTo() else ui.waitUntil(10000) { item.isDisplayed() }
    }
    private fun tap(text:String) {
        val item=ui.onNodeWithText(text)
        reach(item)
        item.performClick()
        settle()
    }
    private fun tag(name:String) {
        val item=ui.onNodeWithTag(name)
        reach(item)
        item.performClick()
        settle()
    }
    /** No text on the screen loses letters. An ellipsis is a decision and stays allowed. */
    private fun whole(name:String) {
        for(node in ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),useUnmergedTree=true).fetchSemanticsNodes()) {
            val out=ArrayList<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out)
            val layout=out.firstOrNull() ?: continue
            if((0 until layout.lineCount).any(layout::isLineEllipsized))continue
            val text=layout.layoutInput.text.text
            val end=layout.getLineEnd(layout.lineCount-1,true)
            check(end>=text.trimEnd().length) { "$name: abgeschnitten: ${text.take(end)}|${text.drop(end)}" }
        }
    }
    private fun render(name:String) {
        settle()
        if(name!="Namen")whole(name)
        ui.runOnIdle {
            val view=ui.activity.window.decorView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder=File("build/screens").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
            bitmap.recycle()
        }
    }
    /** The picture of this very moment, without waiting for movements to end. */
    private fun shoot(name:String) {
        val view=ui.activity.window.decorView
        val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val folder=File("build/screens").also { it.mkdirs() }
        File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
        bitmap.recycle()
    }
    /** Every key of the number pad is high enough to hit. */
    private fun keysAreHigh() { for(k in listOf("+","1","4","7"))
        check(ui.onNodeWithTag("key-$k").fetchSemanticsNode().boundsInRoot.height>=28*ui.activity.resources.displayMetrics.density) { "Taste $k zu flach: ${ui.onNodeWithTag("key-$k").fetchSemanticsNode().boundsInRoot.height}" } }
    /** Saves the topmost window, such as an open bottom sheet, which lives outside the activity view. */
    private fun renderSheet(name:String) {
        settle()
        val root=ui.onAllNodes(isRoot()).onLast().fetchSemanticsNode().root as androidx.compose.ui.platform.ViewRootForTest
        ui.runOnIdle {
            val view=root.view.rootView
            val bitmap=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val folder=File("build/screens").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
            bitmap.recycle()
        }
    }
    /** Enters the correct answer for the current card through the interface. */
    private fun solve() {
        val r=vm.state.round!!
        val q=vm.mind.byId.getValue(r.current!!)
        if(r.index in r.typed)ui.onNodeWithTag("answer").performTextInput(if(q.kind==Kind.NUMBER)q.solution.replace('.',',') else q.solution)
        else q.right.forEach { tag("option-$it") }
        settle()
    }
    /** Plays the quick round on screen: [right] right answers, then [wrong] wrong ones, then the clock runs out. */
    private fun shower(right:Int,wrong:Int=0,shot:String="",seconds:Long=RUSH_SECONDS+1L) {
        if(shot.isNotEmpty())render("$shot-Start")
        tag("shower-start")
        repeat(right+wrong) { i->
            if(i==1 && shot.isNotEmpty())render("$shot-Frage")
            ui.onNodeWithTag(if(i<right)"shower-right" else "shower-wrong").performClick()
            ui.mainClock.advanceTimeBy(900)
            settle()
        }
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(seconds))
        ui.waitUntil(10000) { ui.mainClock.advanceTimeBy(100);vm.state.round!!.feedback }
        settle()
        if(shot.isNotEmpty())render("$shot-Ergebnis")
    }
    /** Waits until the rocket has flown its course and the next screen is open. */
    private fun arrive(phase:Phase) {
        ui.waitUntil(10000) { ui.mainClock.advanceTimeBy(100);vm.state.voyage?.phase==phase }
        settle()
    }
    /** Lands on the suggested planet, through its orbit if it has moons. */
    private fun land() {
        if(vm.state.voyage!!.body().moons.isNotEmpty()) { tap("Anfliegen");arrive(Phase.ORBIT) }
        tap("Landen")
        arrive(Phase.FIGHT)
    }
    /** Lands at the station moon whose game and level are [game] and [level]; null when it needs the missing catalog. */
    private fun station(game:MoonGame,level:Int,lex:List<Entry>,funds:Int=3):Play? {
        val base=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(funds=funds,hulls=1,modules=listOf(Owned(1,"taschenrechner")))
        val v=(1..9).flatMap { s->(0..90).map { base.copy(system=s,stop=it) } }.first { it.moonHere==MoonSpec(game,level) }
        step { travel(v.copy(phase=Phase.MOON,moon=Moon.FOUND,moons=listOf(Moon.FOUND),orbit=null)) }
        return vm.state.voyage!!.moonPlay(lex,vm.words)
    }
    private fun fillFormula(f:Formula) {
        val used=HashSet<Int>()
        for(text in f.parts.filter { it.slot }.map { it.text }) {
            val t=f.pool.indices.first { it !in used && f.pool[it]==text }
            used+=t
            tag("block-$t")
        }
    }
    /** Answers a task of a series correctly through the screen. */
    private fun answer(ask:Ask) {
        when(ask) {
            is PickAsk->tag("option-${ask.answer}")
            is DialAsk->{
                if(ask.input==RiddleInput.BITS) { for(b in 0..7)if(ask.answer and (1 shl b)!=0)tag("bit-$b") }
                else {
                    var place=1
                    for(i in 0 until ask.input.digits) { repeat(ask.answer/place%ask.input.base) { tag("digit-$i-up") };place*=ask.input.base }
                }
                tag("check")
            }
            is FigureAsk->{
                val x=ask.answer
                val text=if(x==Math.floor(x))x.toLong().toString() else String.format(java.util.Locale.US,"%.2f",x).trimEnd('0').trimEnd('.').replace('.',',')
                for(c in text)tag("key-$c")
                tag("check")
            }
        }
    }
    /** Types a guess and waits until its tiles have turned. */
    private fun guess(word:String) {
        for(c in word)tag("code-$c")
        tag("code-check")
        ui.mainClock.advanceTimeBy(1500)
        settle()
    }
    /** Lays [word] from the rack and has it checked. */
    private fun lay(play:RackPlay,word:String) {
        val left=play.letters.indices.toMutableList()
        for(c in word) { val i=left.first { play.letters[it]==c };left-=i;tag("rack-$i") }
        tag("rack-check")
    }
    /** Plays a moon game to a win, with the dealt tasks as the key. */
    private fun playMoon(play:Play,seed:Int) {
        when(play) {
            is MatchPlay->{
                val order=play.left.indices.shuffled(kotlin.random.Random(play.hashCode()))
                for(i in play.left.indices) { tag("match-left-$i");tag("match-right-${order.indexOf(i)}") }
            }
            is MemoryPlay->for(p in play.pairs.indices) { tag("pair-${2*p}");tag("pair-${2*p+1}") }
            is ForgePlay->play.words.forEachIndexed { w,e->
                val letters=forgeLetters(e.term,seed+w).toMutableList<Char?>()
                for(c in e.term) {
                    val at=letters.indexOf(c.uppercaseChar())
                    letters[at]=null
                    tag("letter-$at")
                }
                tag("ask-solution")
            }
            is RushPlay->{
                tag("blitz-start")
                for(card in play.cards.take(6)) { tag(if(card.third)"blitz-yes" else "blitz-no");ui.mainClock.advanceTimeBy(450) }
                ui.mainClock.advanceTimeBy(play.seconds*1000L+1000)
                settle()
            }
            is LadderPlay->for(k in play.items.indices)tag("ladder-item-$k")
            is BinsPlay->for((_,b) in play.items) { tag("bin-$b");ui.mainClock.advanceTimeBy(500);settle() }
            is FormulaPlay->for(f in play.formulas) { fillFormula(f);tag("check");ui.mainClock.advanceTimeBy(1000);settle() }
            is SeriesPlay->for(ask in play.asks) { answer(ask);tag("next") }
            is CodePlay->guess(play.code.word)
            is RackPlay->{ lay(play,play.best);tag("rack-done") }
        }
    }

    /** Every moon game at its hardest level, played to a win on screen; the reward arrives. */
    @Test fun everyMoonGamePlaysToItsReward() {
        settle()
        val lex=lexicon(vm.mind.bank)
        for(game in MoonGame.entries) {
            val play=station(game,3,lex) ?: continue
            val v=vm.state.voyage!!
            render("Mond-${game.name}")
            playMoon(play,v.moonSeed)
            ui.onNodeWithTag("moon-verdict").assertIsDisplayed()
            render("Mond-${game.name}-geschafft")
            val want=v.moonDone(true,when(play) { is CodePlay->codeScore(1);is RackPlay->play.words.getValue(play.best);else->-1 }).funds
            tap("Weiter zum Shop")
            check(vm.state.voyage!!.phase==Phase.SHOP && vm.state.voyage!!.funds==want) { "$game: ${vm.state.voyage!!.funds} statt $want" }
        }
    }

    @Test fun raidFeedbackAdvancesOnlyOnceAndKeepsTheFinalSolution() {
        settle()
        val lex=lexicon(vm.mind.bank)
        val play=station(MoonGame.RAID,1,lex) as SeriesPlay
        val before=vm.state.voyage!!
        fun wrong() { tag("key-0");tag("check") }
        wrong()
        ui.onNodeWithTag("ask-solution").assertHasClickAction().assert(hasContentDescription("Nicht ganz",substring=true))
        render("RAID-Fehler")
        tag("ask-solution")
        ui.onNodeWithText("Aufgabe 2 von 3").assertIsDisplayed()
        val ask=play.asks[1] as FigureAsk
        for(c in ask.formula.filterNot { it.isWhitespace() })tag("key-$c")
        tag("key-÷")
        ui.onNodeWithTag("check").assertIsNotEnabled()
        tag("key-0")
        ui.onNodeWithTag("check").assertIsNotEnabled()
        repeat(2) { tag("key-⌫") }
        ui.onNodeWithTag("check").assertIsEnabled()
        render("RAID-Rechenweg")
        tag("check")
        ui.onNodeWithTag("ask-solution").assertHasClickAction().assert(hasContentDescription(play.asks[1].solution,substring=true))
        render("RAID-Richtig")
        tag("next")
        answer(play.asks[2])
        // The last answer gets its own feedback before the verdict of the game.
        ui.onNodeWithTag("moon-verdict").assertDoesNotExist()
        ui.onNodeWithTag("ask-solution").assertHasClickAction().assert(hasContentDescription("Richtig!",substring=true))
            .assert(hasContentDescription(play.asks[2].solution,substring=true))
        ui.onNodeWithText("Ohne Belohnung weiter").assertDoesNotExist()
        tag("ask-solution")
        ui.onNodeWithTag("ask-solution").assertDoesNotExist()
        ui.onNodeWithTag("moon-verdict").assertHasClickAction().assert(hasContentDescription("2 von 3 Aufgaben richtig.",substring=true))
        render("RAID-Abschluss")
        tag("moon-verdict")
        check(vm.state.voyage!!.funds==before.moonDone(true).funds)
        station(MoonGame.RAID,1,lex)
        wrong()
        tag("next")
        wrong()
        ui.onNodeWithTag("moon-verdict").assertDoesNotExist()
        ui.onNodeWithTag("ask-solution").assert(hasContentDescription("Nicht ganz",substring=true))
        tag("next")
        ui.onNodeWithTag("ask-solution").assertDoesNotExist()
        ui.onNodeWithTag("moon-verdict").assert(hasContentDescription("Nicht geschafft",substring=true))
        render("RAID-Nicht-geschafft")
        tag("moon-verdict")
        check(vm.state.voyage!!.funds==before.moonDone(false).funds)
    }

    /** A wrong last answer never looks right, even when the game is won: first the answer, then the verdict. */
    @Test fun aWrongLastAnswerShowsBeforeTheWonGame() {
        settle()
        val lex=lexicon(vm.mind.bank)
        fun lastWasWrong(solution:String,shot:String) {
            ui.onNodeWithTag("moon-verdict").assertDoesNotExist()
            ui.onNodeWithTag("ask-solution").assert(hasContentDescription("Nicht ganz",substring=true)).assert(hasContentDescription(solution,substring=true))
            render("$shot-letzte-falsch")
            tag("next")
            ui.onNodeWithTag("moon-verdict").assert(hasContentDescription("richtig",substring=true))
            ui.onAllNodes(hasContentDescription("Nicht geschafft",substring=true)).assertCountEquals(0)
            render("$shot-danach-geschafft")
        }
        val percent=station(MoonGame.PERCENT,1,lex) as SeriesPlay
        check(percent.need<percent.asks.size)
        for(ask in percent.asks.dropLast(1)) { answer(ask);tag("next") }
        tag("key-0");tag("check")
        lastWasWrong(percent.asks.last().solution,"Prozente")

        val bins=station(MoonGame.SORT,1,lex) as BinsPlay
        check(bins.misses>0)
        for((_,b) in bins.items.dropLast(1)) { tag("bin-$b");ui.mainClock.advanceTimeBy(500);settle() }
        val (item,bin)=bins.items.last()
        tag("bin-${(bin+1)%bins.bins.size}")
        ui.mainClock.advanceTimeBy(1400);settle()
        lastWasWrong("„$item“ gehört zu: ${bins.bins[bin]}","Einordnen")

        val forge=(1..3).firstNotNullOfOrNull { l->(station(MoonGame.FORGE,l,lex) as? ForgePlay)?.takeIf { it.need<it.words.size } } ?: return
        val seed=vm.state.voyage!!.moonSeed
        forge.words.forEachIndexed { w,e->
            val letters=forgeLetters(e.term,seed+w)
            if(w<forge.words.lastIndex) {
                val free=letters.toMutableList<Char?>()
                for(c in e.term) { val at=free.indexOf(c.uppercaseChar());free[at]=null;tag("letter-$at") }
                tag("next")
            } else repeat(2) {
                // The dealt order is never the solution. After the second attempt the word counts as missed.
                for(i in letters.indices)tag("letter-$i")
                ui.mainClock.advanceTimeBy(800);settle()
            }
        }
        lastWasWrong("Gesucht war „${forge.words.last().term}“.","Schmiede")
    }

    @org.junit.After fun cleanup() {
        settle()
        step { retire() }
        for(table in listOf("state","pack","log"))vm.ledger.writableDatabase.delete(table,null,null)
    }

    @Test fun firstStartReflectsBundledCatalog() {
        settle()
        val sample="sample.db" in ui.activity.assets.list("").orEmpty()
        check(vm.mind.bank.size==if(sample)6676 else 0){"count=${vm.mind.bank.size} packs=${vm.packs.size}"}
        check(vm.state.voyage==null)
        ui.onNodeWithText(if(sample)"Reise starten" else "Katalog fehlt").assertExists()
        render(if(sample)"Home" else "OhneKatalog")
    }

    @Test fun crewPortraitsAtHangarAndAvatarSize() {
        settle()
        ui.runOnUiThread {
            ui.activity.setContent {
                SpaceTheme(Look.DARK,true) {
                    Column(Modifier.fillMaxSize().background(Night).padding(16.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        for(crew in Pilot.entries.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            for(pilot in crew)Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                                Mascot(pilot,Modifier.size(90.dp),animate=false)
                                Text(pilot.title,color=Milk,fontSize=13.sp)
                            }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            Pilot.entries.forEach { Mascot(it,Modifier.size(36.dp),animate=false) }
                        }
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            Guide.entries.forEach { guide ->
                                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                    Face(guide,Modifier.size(90.dp))
                                    Text(guide.title,color=Milk,fontSize=13.sp)
                                }
                            }
                            Sun(COMMISSION_ID,Modifier.size(90.dp),"Prüfungskommission")
                        }
                    }
                }
            }
        }
        Pilot.entries.forEach {
            check(ui.onAllNodesWithContentDescription(it.title).fetchSemanticsNodes().size==2)
        }
        Guide.entries.forEach { ui.onNodeWithContentDescription(it.title+" · "+it.role).assertIsDisplayed() }
        render("Crew-Portraets")
    }

    @Test fun crewExpressionsAtFeedbackSize() {
        settle()
        ui.runOnUiThread {
            ui.activity.setContent {
                SpaceTheme(Look.DARK,true) {
                    Column(Modifier.fillMaxSize().background(Night).padding(5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        for(mood in Mood.entries) {
                            Text(mood.description,color=Milk,fontSize=11.sp)
                            Row {
                                Pilot.entries.forEach { Mascot(it,Modifier.size(42.dp),animate=false,mood=mood) }
                                Guide.entries.forEach { Face(it,Modifier.size(42.dp),mood) }
                            }
                        }
                    }
                }
            }
        }
        for(mood in Mood.entries.drop(1)) {
            val state=SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,mood.description)
            ui.onAllNodes(state).assertCountEquals(Pilot.entries.size+Guide.entries.size)
        }
        render("Crew-Mimik")
    }

    @Test fun everyPilotFliesTheirOwnRocket() {
        settle()
        // The start page: each pilot behind the window of their own rocket.
        Pilot.entries.forEachIndexed { i,p->
            tag("pilot-$i")
            ui.mainClock.advanceTimeBy(1200)
            ui.onNodeWithTag("porthole").assertIsDisplayed()
            check(ui.onAllNodesWithContentDescription(p.title).fetchSemanticsNodes().isNotEmpty())
            render("Rakete-${p.title}")
        }
        ui.runOnUiThread {
            ui.activity.setContent {
                SpaceTheme(Look.DARK,true) {
                    Column(Modifier.fillMaxSize().background(Night).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        // The whole rockets in detail, then the size used on the star map, in orbit and on the stage.
                        for(row in Pilot.entries.chunked(4))Row(Modifier.fillMaxWidth().weight(1f)) {
                            for(p in row)androidx.compose.foundation.Canvas(Modifier.weight(1f).fillMaxHeight()) {
                                val k=size.height/118f
                                translate(size.width/2,size.height*.47f) { scale(k,k,androidx.compose.ui.geometry.Offset.Zero) { ship(p,3f,true,.6f) } }
                            }
                            repeat(4-row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(70.dp)) {
                            Pilot.entries.forEachIndexed { i,p->
                                rocket(androidx.compose.ui.geometry.Offset(size.width*(i+.5f)/7,size.height*.45f),-1.5708f,3f,1.6f,0f,p)
                            }
                        }
                        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                            Pilot.entries.forEachIndexed { i,p->
                                rocket(androidx.compose.ui.geometry.Offset(size.width*(i+.5f)/7,size.height*.5f),-.6f,3f,1f,1f,p)
                            }
                        }
                    }
                }
            }
        }
        render("Raketen-Uebersicht")
    }

    /** The table shows how much of the power is left, and Otta bets with one tap and takes it back with another. */
    @Test @Config(qualifiers="w379dp-h820dp-port-xhdpi",fontScale=1.3f) fun everyPowerStandsOnTheTable() {
        settle()
        val mind=vm.mind
        for(i in Pilot.entries.indices)if(ui.onAllNodesWithTag("pilot-$i").fetchSemanticsNodes().isNotEmpty()) { tag("pilot-$i");render("Wahl-$i") }
        for(p in Pilot.entries) {
            val base=voyage(4,p,Tour.ENDLESS,emptySet(),0L).copy(modules=listOf(Owned(1,"taschenrechner"),Owned(2,"pufferzeit"),Owned(3,"mehrkern")),
                tools=if(p==Pilot.KERNEL)listOf(Tool.STAMP,Tool.LOOKUP,Tool.CRIB) else if(p==Pilot.NOVA)listOf(Tool.STAMP) else emptyList()).enter(mind,0L)
            step { travel(base.copy(fight=base.fight!!.copy(target=100_000.0,played=if(p==Pilot.BIT)listOf(Format.CHOICE).map { Played("x",1,it,true,false,60.0,Seal.NONE,"IT") } else emptyList()))) }
            if(p==Pilot.OTTA) {
                for(n in listOf(OTTA_STAKE,0,OTTA_STAKE)) { tag("bet");check(vm.state.voyage!!.fight!!.stake==n) }
            } else if(p==Pilot.VEGA) {
                // Vega's speech bubble can also say "so oft du willst" during the swap.
                repeat(20) {
                    ui.onNodeWithContentDescription("Karte tauschen, so oft du willst").assertHasClickAction().performClick()
                    settle()
                }
                check(vm.state.voyage!!.fight!!.let { it.turns==it.turnsMax && it.hand.size+it.draw.size==base.fight!!.hand.size+base.fight!!.draw.size })
            } else if(p!=Pilot.KERNEL)ui.onNodeWithContentDescription("${p.title}: ",substring=true).assertIsDisplayed()
            // Every tool stays on the screen without scrolling, also with a large font.
            for(i in vm.state.voyage!!.tools.indices)check(ui.onNodeWithTag("tool-$i").fetchSemanticsNode().boundsInRoot.let { it.height>=40*ui.activity.resources.displayMetrics.density }) { "Werkzeug $i verdeckt" }
            render("Kraft-${p.title}")
        }
        val otta=vm.state.voyage!!
        step { play(otta.fight!!.hand.first { c->mind.byId.getValue(c.id).let { !it.open && it.kind!=Kind.RUSH } }.uid) }
        val r=vm.state.round!!
        step { answer(r,"daneben",emptySet(),true,1000L,2) }
        render("Kraft-Otta-verloren")
        // Pixel lets two wrong options vanish; the right one and one wrong one stay.
        val pixel=voyage(4,Pilot.PIXEL,Tour.ENDLESS,emptySet(),0L).enter(mind,0L)
        step { travel(pixel) }
        step { play(pixel.fight!!.hand.first { it.format==Format.CHOICE }.uid) }
        ui.mainClock.advanceTimeBy(2000)
        settle()
        val left=(0..5).filter { ui.onAllNodesWithTag("option-$it").fetchSemanticsNodes().isNotEmpty() }
        check(left.size==2 && mind.byId.getValue(vm.state.round!!.current!!).dealt(kotlin.random.Random(vm.state.round!!.seed)).right.any { it in left }) { "$left" }
        render("Kraft-Pixel-Frage")
        // Luna lands on her feet: the try is still there.
        val luna=voyage(4,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).enter(mind,0L)
        step { travel(luna) }
        step { play(luna.fight!!.hand.first { c->mind.byId.getValue(c.id).let { !it.open && it.kind!=Kind.RUSH } }.uid) }
        val q=vm.state.round!!
        step { answer(q,"daneben",emptySet(),true,1000L,2) }
        render("Kraft-Luna-gerettet")
        check(vm.state.voyage!!.paws==CAT_LIVES-1 && vm.state.voyage!!.fight!!.turns==luna.fight!!.turns)
    }

    @Test fun pilotReactsToAnswersInFeedbackAndOnTheTable() {
        settle()
        tag("pilot-0")
        tag("tour-ENDLESS")
        tap("Reise starten")
        land()
        val start=vm.state.voyage!!
        step { travel(start.copy(fight=start.fight!!.copy(target=100_000.0))) }
        ui.onNodeWithTag("table-pilot").assertIsDisplayed()

        fun playShortCard():Pair<Round,Exercise> {
            // A quick round has a page of its own without the pilot.
            val card=vm.state.voyage!!.fight!!.hand.first { c->vm.mind.byId.getValue(c.id).let { !it.open && it.kind!=Kind.RUSH } }
            step { play(card.uid) }
            val round=vm.state.round!!
            return round to vm.mind.byId.getValue(round.current!!)
        }
        fun checkMood(tag:String,mood:Mood) {
            ui.onNodeWithTag(tag).assertIsDisplayed()
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription,mood.description))
        }

        /**
         * The mood lasts 3.6 seconds. Waiting for idle runs as long as the pilot keeps moving, which is random and can
         * take longer, so the clock goes frame by frame until the table is there.
         */
        fun backToTheTable(mood:Mood,name:String) {
            ui.mainClock.autoAdvance=false
            try {
                ui.onNodeWithText("Zurück zum Tisch").performClick()
                var frames=0
                while(ui.onAllNodesWithTag("table-pilot").fetchSemanticsNodes().isEmpty()) {
                    check(frames++<120) { "Der Tisch erscheint nicht" }
                    org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                    Thread.sleep(5)
                    ui.mainClock.advanceTimeByFrame()
                }
                ui.mainClock.advanceTimeBy(500)
                checkMood("table-pilot",mood)
                render(name)
            } finally { ui.mainClock.autoAdvance=true }
            settle()
        }

        val (wrong,_)=playShortCard()
        step { answer(wrong,"Keine passende Lösung",emptySet(),true,500L) }
        checkMood("feedback-pilot",Mood.SAD)
        backToTheTable(Mood.SAD,"Kartentisch-Enttaeuscht")

        val (right,question)=playShortCard()
        val written=right.index in right.typed
        step { answer(right,if(written)question.solution else "",if(written)emptySet() else question.right.toSet(),written,500L) }
        checkMood("feedback-pilot",Mood.HAPPY)
        backToTheTable(Mood.HAPPY,"Kartentisch-Freude")
        check((1..3).map { answerMood(true,false,it) }.distinct().size==3)
        check(answerMood(false,false,2)==Mood.FRUSTRATED)
        check(answerMood(false,true,1)==Mood.FOCUS)
    }

    /** The pilot stands on a rocky planet, floats on a cable over a gas giant and before a star; the drop shows the score. */
    @Test fun stageShowsPilotOnPlanetOrOnCable() {
        settle()
        tag("pilot-0")
        tag("tour-ENDLESS")
        tap("Reise starten")
        land()
        val start=vm.state.voyage!!
        val f=start.fight!!
        ui.onNodeWithTag("table-pilot").assertIsDisplayed()
        // Exactly the score drop: a card topic such as "Zielgruppe" must not match as well.
        ui.onNodeWithContentDescription("Ziel ${number(f.score)} von ${number(f.target)}").assertIsDisplayed()
        ui.onNode(hasStateDescription("${f.turns} Versuche übrig")).assertIsDisplayed()
        ui.onNodeWithContentDescription("Karte tauschen, ${f.swaps} übrig").assertIsDisplayed()
        step { travel(start.copy(fight=f.copy(turns=1))) }
        ui.onNode(hasStateDescription("1 Versuch übrig")).assertIsDisplayed()
        render("Buehne-Letzter-Zug")
        val rock=start.here.bodies.firstOrNull { it.kind!=Stop.BIG }
        if(rock!=null)step { travel(start.copy(fight=f.copy(site=rock.index,stop=rock.kind,score=f.target*.55))) }
        render("Buehne-Planet")
        step { travel(start.copy(fight=f.copy(score=f.target*1.2))) }
        render("Buehne-Ziel")
        val gas=start.here.bodies.firstOrNull { it.kind==Stop.BIG }
        if(gas!=null) {
            step { travel(start.copy(fight=f.copy(site=gas.index,stop=Stop.BIG,score=f.target*.3))) }
            ui.onNodeWithTag("table-pilot").assertIsDisplayed()
            render("Buehne-Gasriese")
        }
        step { travel(start.copy(stop=2,fight=f.copy(site=-1,stop=Stop.SUN,rival=start.rivalAt(start.system),score=0.0))) }
        ui.onNodeWithTag("table-pilot").assertIsDisplayed()
        render("Buehne-Stern")
    }

    /** With a large system font the raised card still shows its points with the unit on one line. */
    @Test @Config(fontScale=1.6f)
    fun pointsFitWithLargeFont() {
        settle()
        tag("pilot-0")
        tag("tour-ENDLESS")
        tap("Reise starten")
        val start=vm.state.voyage!!
        fun preview()=ui.onNodeWithTag("landing-goal").fetchSemanticsNode().config[SemanticsProperties.Text].last().text
        ui.waitUntil(30000) { preview().any { it.isDigit() } }
        val shown=preview()
        land()
        val dealt=vm.state.voyage!!
        val f=dealt.fight!!
        check(shown==short(f.target)) { "Vor der Landung $shown, im Kampf ${f.target}" }
        check(f.target>0 && f.target<=dealt.trialScore(vm.mind))
        check(start.target(1,0,start.open.first { it.kind==Stop.SMALL }.index)==200.0)
        ui.onNodeWithTag("table-pilot").assertIsDisplayed()
        ui.onNodeWithText("Punkte",substring=true).assertIsDisplayed()
        render("KartentischGrosseSchrift")
    }

    @Test fun theTrialIsOfferedOnlyBeforeTheFirstFlight() {
        settle()
        if(!vm.hasGame)return
        fun returning() {
            ui.onNodeWithTag("tour-TRIAL").assertDoesNotExist()
            val left=ui.onNodeWithTag("tour-ENDLESS").assertIsSelected().fetchSemanticsNode().boundsInRoot
            val right=ui.onNodeWithTag("tour-DAILY").assertIsNotSelected().fetchSemanticsNode().boundsInRoot
            val start=ui.onNodeWithText("Reise starten").fetchSemanticsNode().boundsInRoot
            check(kotlin.math.abs(left.width-right.width)<=1f && left.right<right.left)
            check(kotlin.math.abs(left.left-start.left)<=1f && kotlin.math.abs(right.right-start.right)<=1f)
        }
        for(mode in Tour.entries) {
            step { meta { it.copy(runs=0) } }
            ui.onNodeWithTag("tour-TRIAL").assertIsDisplayed()
            tag("tour-${mode.name}")
            tap("Reise starten")
            check(vm.state.voyage?.mode==mode && vm.state.meta.runs==1)
            step { retire() }
            step { endRun() }
            returning()
        }
        step { load() }
        returning()
        tag("tour-DAILY")
        ui.onNodeWithTag("tour-DAILY").assertIsSelected()
    }

    @Test fun voyageFromHangarThroughFightRouteAndShop() {
        settle()
        tag("pilot-0")
        tag("tour-ENDLESS")
        render("Hangar")
        tap("Reise starten")
        val start=vm.state.voyage!!
        check(start.mode==Tour.ENDLESS && start.pilot==Pilot.LUNA && start.phase==Phase.MAP && vm.state.meta.runs==1)
        render("Sternenkarte")
        // A planet with moons opens its orbit first, a moonless one is landed on straight away.
        val planet=start.body()
        if(planet.moons.isNotEmpty()) {
            tap("Anfliegen")
            arrive(Phase.ORBIT)
            render("Orbit")
        }
        tap("Landen")
        arrive(Phase.FIGHT)
        render("Kartentisch")
        var turn=0
        var showers=0
        while(vm.state.voyage!!.phase==Phase.FIGHT && turn<6) {
            // A sensible player picks the strongest card of the hand.
            val v=vm.state.voyage!!
            val hand=v.fight!!.hand
            val best=hand.indices.filter { turn>0 || hand[it].format!=Format.RUSH }.maxBy { i-> val q=vm.mind.byId.getValue(hand[i].id); v.printed(hand[i],q,vm.stars[q.field] ?: 0).let { it.first*it.second } }
            if(best>0)tag("card-$best")
            tap("Karte spielen")
            check(vm.state.round!!.game)
            if(turn==0) { render("Aufgabe");ui.onNodeWithTag("skip").assertDoesNotExist() }
            val rush=hand[best].format==Format.RUSH
            if(rush) { showers++;shower(6) } else solve()
            if(turn==0) {
                render("Zuendbereit")
                ui.mainClock.autoAdvance=false
                try {
                    tap("Zünden")
                    ui.mainClock.advanceTimeBy(200)
                    render("Energiewelle")
                    ui.mainClock.advanceTimeBy(700)
                    render("Zuendung")
                } finally { ui.mainClock.autoAdvance=true }
                settle()
                val ig=vm.state.voyage!!.fight!!.last!!
                check(ig.correct && !ig.skipped && ig.gain>0 && ig.streak==1)
                render("Zuendung-Ende")
            } else if(!rush)tap("Zünden")
            tap(if(vm.state.voyage!!.phase==Phase.RESULT)"Zur Auswertung" else "Zurück zum Tisch")
            turn++
        }
        val result=vm.state.voyage!!
        check(result.phase==Phase.RESULT && result.outcome!!.won && result.stats.right==turn && result.streak==turn){"phase=${result.phase} won=${result.outcome?.won} right=${result.stats.right} streak=${result.streak} turn=$turn score=${result.fight?.score} target=${result.fight?.target}"}
        check(vm.mind.history.size==turn-showers && vm.mind.history.all { it.origin=="Reise" && it.certainty==0 })
        render("Auswertung")
        tap("Weiter")
        // Back in the orbit of a planet with moons, a moonless one leads straight to the shop.
        val landed=result.here.bodies[result.fight!!.site]
        if(landed.moons.isNotEmpty()) {
            check(vm.state.voyage!!.phase==Phase.ORBIT && vm.state.voyage!!.orbit!!.landed)
            render("Orbit-gelandet")
            tag("orbit-leave")
        }
        val shop=vm.state.voyage!!
        check(shop.phase==Phase.SHOP && shop.shop!!.discount==1)
        render("Shop")
        val offer=shop.shop!!.offers.indexOfFirst { it.kind==OfferKind.MODULE && shop.price(it)<=shop.funds }
        if(offer>=0) {
            // The card itself is only information, the purchase happens on its button.
            val buy=ui.onNode(hasClickAction() and (hasText("Kaufen",substring=true) or hasText("Gratis nehmen")) and hasAnyAncestor(hasTestTag("offer-$offer")))
            if(!buy.isDisplayed())buy.performScrollTo()
            buy.performClick()
            settle()
            check(vm.state.voyage!!.modules.size==shop.modules.size+1){"modules=${vm.state.voyage!!.modules.size} before=${shop.modules.size}"}
        }
        // Every key of the game keeps its click action for TalkBack.
        ui.onNodeWithText("Weiterfliegen").assertHasClickAction()
        tap("Weiterfliegen")
        val next=vm.state.voyage!!
        check(next.phase==Phase.MAP && next.stop==1 && next.system==1){"phase=${next.phase} stop=${next.stop} system=${next.system} pack=${next.pack} site=${next.site}"}
        // The run survives a restart of the app.
        val expected=vm.state
        check(vm.ledger.read()==expected)
        step { ledger.close(); load() }
        check(vm.state==expected)
    }

    @Test fun moonsOfAPlanetAndTheirGames() {
        settle()
        step { hint("map") }
        step { hint("orbit") }
        // A planet with three moons: the rocket flies there, the orbit opens, the rocket flies on to a moon.
        val (seed,index)=(1..400).firstNotNullOf { s->voyage(s,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).open.firstOrNull { it.moons.size==3 }?.let { s to it.index } }
        val base=voyage(seed,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)
        step { travel(base) }
        step { select(index) }
        // The rocket flies the course before the orbit opens.
        ui.mainClock.autoAdvance=false
        try {
            ui.onNodeWithText("Anfliegen").performClick()
            ui.mainClock.advanceTimeBy(650)
            render("Anflug")
        } finally { ui.mainClock.autoAdvance=true }
        arrive(Phase.ORBIT)
        val orbit=vm.state.voyage!!
        check(orbit.phase==Phase.ORBIT && orbit.orbit==Orbit(index))
        render("Orbit-Planet")
        ui.onNodeWithContentDescription("Nächstes Ziel im Orbit").performClick()
        settle()
        render("Orbit-Mond")
        tap("Mond anfliegen")
        arrive(Phase.MOON)
        check(vm.state.voyage!!.phase==Phase.MOON && vm.state.voyage!!.orbit!!.moon==0)
        val here=vm.state.voyage!!
        val play=here.moonPlay(lexicon(vm.mind.bank),vm.words) ?: return
        render("Mond-im-Orbit")
        playMoon(play,here.moonSeed)
        ui.onNodeWithTag("moon-verdict").assertIsDisplayed()
        render("Mond-im-Orbit-geschafft")
        ui.onNodeWithText("Zurück in den Orbit").assertIsDisplayed()
        tag("moon-verdict")
        check(vm.state.voyage!!.phase==Phase.ORBIT && vm.state.voyage!!.orbit!!.moon==0)
        // The rocket stands on the visited moon and points at the planet, wherever the moon is on its orbit.
        for(t in 0 until 4) { ui.mainClock.advanceTimeBy(2300);render("Orbit-nach-Mond-$t") }
        // After the landing the orbit leads on to the shop.
        step { travel(orbit.copy(orbit=Orbit(index,landed=true,moon=-1))) }
        render("Orbit-nach-Landung")
        tag("orbit-leave")
        check(vm.state.voyage!!.phase==Phase.SHOP && vm.state.voyage!!.shop!!.discount==1)
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun orbitAndMoonGamesFitNarrowScreens() {
        settle()
        step { hint("orbit") }
        val (seed,index)=(1..400).firstNotNullOf { s->voyage(s,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).open.firstOrNull { it.moons.size==3 }?.let { s to it.index } }
        val orbit=voyage(seed,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).select(index).approach(index)
        step { travel(orbit.copy(orbit=Orbit(index,landed=true))) }
        ui.onNodeWithTag("orbit-leave").assertIsDisplayed()
        render("OrbitSchmal")
        val lex=lexicon(vm.mind.bank)
        for(game in MoonGame.entries)for(level in if(game.words)listOf(3) else listOf(1,3)) {
            val play=station(game,level,lex) ?: continue
            ui.onNodeWithText("Ohne Belohnung weiter").assertIsDisplayed()
            val last=when(play) {
                is MatchPlay->"match-right-${play.left.lastIndex}"
                is MemoryPlay->"pair-${play.pairs.size*2-1}"
                is ForgePlay->"letter-${play.words.first().term.length-1}"
                is RushPlay->"blitz-start"
                is LadderPlay->"ladder-slot-${play.items.lastIndex}"
                is BinsPlay->"bin-${play.bins.lastIndex}"
                is FormulaPlay->"check"
                is CodePlay->"code-M"
                is RackPlay->"rack-check"
                is SeriesPlay->when(val ask=play.asks.first()) { is PickAsk->"option-${ask.options.lastIndex}"; else->"check" }
            }
            ui.onNodeWithTag(last).assertIsDisplayed()
            render("MondSchmal-${game.name}-$level")
            // The fullest states: all gaps of a formula filled, the solution of a task beside the next button.
            if(play is FormulaPlay && level==3) {
                val f=play.formulas.first()
                fillFormula(f)
                ui.onNodeWithTag("check").assertIsDisplayed()
                render("MondSchmal-${game.name}-voll")
            }
            if(play is SeriesPlay) {
                answer(play.asks.first())
                ui.onNodeWithTag("next").assertIsDisplayed()
                ui.onNodeWithText("Ohne Belohnung weiter").assertIsDisplayed()
                render("MondSchmal-${game.name}-$level-Loesung")
            }
        }
        step { travel(orbit.copy(phase=Phase.MOON,moon=Moon.FOUND,orbit=Orbit(index,moon=0))) }
        tap("Ohne Belohnung weiter")
        check(vm.state.voyage!!.phase==Phase.ORBIT)
    }

    /** The wordiest calculation of every game and level still fits a small phone, before and after the answer. */
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun longestTasksFitNarrowScreens() {
        settle()
        val base=voyage(5,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(funds=3,hulls=1,modules=listOf(Owned(1,"taschenrechner")))
        val visits=(1..12).flatMap { seed->(1..9).flatMap { s->(0..40).map { base.copy(seed=seed,system=s,stop=it,phase=Phase.MOON,moon=Moon.FOUND,moons=listOf(Moon.FOUND),orbit=null) } } }.groupBy { it.moonHere }
        for(game in MoonGame.entries.filter { kinds(it,1).isNotEmpty() })for(level in 1..3) {
            // The first task of the harder levels comes from an easier one, so the second one counts.
            val v=visits.getValue(MoonSpec(game,level)).maxBy { x->(x.moonPlay(emptyList(),vm.words) as? SeriesPlay)?.asks?.get(1)?.let { it.prompt.length+it.shown.length+it.solution.length/2 } ?: 0 }
            step { travel(v) }
            val play=vm.state.voyage!!.moonPlay(emptyList(),vm.words) as SeriesPlay
            answer(play.asks[0])
            tag("next")
            val ask=play.asks[1]
            ui.onNodeWithTag(if(ask is PickAsk)"option-${ask.options.lastIndex}" else "check").assertIsDisplayed()
            if(ask is FigureAsk)keysAreHigh()
            render("AufgabeSchmal-${game.name}-$level")
            answer(ask)
            ui.onNodeWithTag("next").assertIsDisplayed()
            ui.onNodeWithText("Ohne Belohnung weiter").assertIsDisplayed()
            render("AufgabeSchmal-${game.name}-$level-Loesung")
        }
    }

    @Test fun everyKindOfSystemHasItsMapAndCentre() {
        settle()
        step { hint("map") }
        step { hint("suns") }
        step { travel(voyage(1,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(system=EXAM_EVERY,stop=2)) }
        render("Zentrum-PRUEFUNG")
        ui.onNodeWithText("Wecken").assertIsDisplayed()
        for(center in Center.entries) {
            val (seed,system)=(1..600).firstNotNullOf { seed->(3..18).firstOrNull { it%EXAM_EVERY!=0 && starSystem(seed,it).center==center }?.let { seed to it } }
            val sky=starSystem(seed,system)
            step { travel(voyage(seed,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(system=system,stop=0)) }
            ui.onNode(hasText("Landen") or hasText("Anfliegen")).assertExists()
            if(sky.bodies.size>1)ui.onNodeWithContentDescription("Nächstes Ziel",substring=true).assertExists()
            render("System-$center")
            step { travel(vm.state.voyage!!.copy(stop=2)) }
            ui.onNodeWithText("Wecken").assertExists()
            val rivals=vm.state.voyage!!.rivalsAt(system)
            check(rivals.size==maxOf(1,if(center==Center.HOLE)1 else sky.stars.size)){"$center rivals=$rivals"}
            if(rivals.size>1) {
                ui.onNodeWithContentDescription("Nächstes Ziel",substring=true).performClick()
                settle()
                check(vm.state.voyage!!.sun==1)
            }
            render("Zentrum-$center")
            ui.onNodeWithText("Wecken").assertIsDisplayed()
        }
    }

    /** With a large system font the shop compacts its counter, and the keys at the bottom keep their full size. */
    /** Renders a few frames of an animation with the clock held, then lets it run again. */
    private fun frames(name:String,vararg at:Long,action:()->Unit) {
        ui.mainClock.autoAdvance=false
        try {
            action()
            var now=0L
            for((i,t) in at.withIndex()) { ui.mainClock.advanceTimeBy(t-now);now=t;render("$name-$i") }
        } finally { ui.mainClock.autoAdvance=true }
        settle()
    }

    @Test fun givingUpAsksInABubbleFirst() {
        settle()
        step { launch(Pilot.LUNA,Tour.ENDLESS) }
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        tap("Optionen")
        tag("give-up")
        ui.onNodeWithTag("give-up-yes").assertIsDisplayed()
        renderSheet("Aufgeben-Blase")
        check(vm.state.voyage!!.phase==Phase.MAP)
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        ui.onNodeWithTag("give-up-yes").assertDoesNotExist()
        check(vm.state.voyage!!.phase==Phase.MAP)
        tag("give-up")
        tag("give-up-yes")
        check(vm.state.voyage?.phase!=Phase.MAP)
    }

    /** The crib and the reference book show what they promise, also after the screen was closed. */
    @Test fun cribAndReferenceBookHelpOnTheCard() {
        settle()
        val (a,b)=vm.mind.bank.filter { it.kind==Kind.SINGLE && it.options.size==4 && it.exhibit==null && it.dossier==null }.take(2)
        val fight=Fight(Stop.SMALL,5000.0,4,4,2,listOf(Card(900,a.id,Format.CHOICE),Card(901,b.id,Format.CHOICE)),emptyList())
        step { travel(voyage(7,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(phase=Phase.FIGHT,fight=fight,nextUid=950,funds=9,tools=listOf(Tool.CRIB,Tool.LOOKUP))) }
        step { use(0,900) }
        step { use(0,901) }
        step { play(900) }
        check(vm.state.round!!.aid)
        ui.onNodeWithText("Ausgeschlossen").assertExists()
        ui.onNodeWithContentDescription("Tipp für 3 Funken").assertDoesNotExist()
        render("Spickzettel")
        solve()
        tap("Zünden")
        check(vm.state.voyage!!.funds==9 && vm.mind.history.last().aided)
        tap("Zurück zum Tisch")
        step { play(901) }
        ui.onNodeWithTag("peek").assertExists()
        ui.onNodeWithContentDescription("Tipp für 3 Funken").assertDoesNotExist()
        render("Nachschlagewerk")
        solve()
        tap("Zünden")
        // Reading first is no proof of knowledge, but it costs no colour.
        check(vm.mind.history.last().let { it.id==b.id && it.aided } && !vm.state.voyage!!.fight!!.last!!.card.aided)
        ui.onNodeWithTag("peek").assertDoesNotExist()
    }

    @Test fun aThirdChoiceReplacesTheOldest() {
        settle()
        var picks by mutableStateOf(intArrayOf())
        val deck=SoundDeck(ui.activity.window.decorView)
        val q=vm.mind.bank.firstOrNull { it.kind==Kind.MULTI } ?: VoyageTest.bank.first { it.kind==Kind.MULTI }
        ui.runOnUiThread { ui.activity.setContent { androidx.compose.runtime.CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,true) { ChoiceList(q,listOf(0,1,2,3),picks,emptyList(),1) { picks=it } } } } }
        settle()
        for(i in 0..2)tag("option-$i")
        check(picks.toList()==listOf(1,2)) { picks.toList().toString() }
        tag("option-2")
        check(picks.toList()==listOf(1))
    }

    /** A bookmark, a read hint and a setting made in the same moment all arrive. */
    @Test fun settingsAreNeverLostWhileSaving() {
        settle()
        step { hint("eins");mark("X1");opt(look=Look.OLED);hint("zwei");meta { it.copy(speed=2) } }
        ui.waitUntil(10000) { !vm.busy && vm.state.meta.speed==2 }
        check(vm.state.meta.hints.containsAll(listOf("eins","zwei")) && "X1" in vm.state.marks && vm.state.look==Look.OLED)
        check(vm.ledger.read()==vm.state)
    }

    /** The daily flight counts for the day it began, and an open card without its flight is put away. */
    @Test fun dailyResultsAndStrayCards() {
        settle()
        val then=java.time.LocalDate.now().minusDays(1)
        val start=then.atTime(23,50).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        step { travel(voyage(7,Pilot.LUNA,Tour.DAILY,emptySet(),start).copy(score=500.0)) }
        check(vm.state.meta.daily[then.toEpochDay()]==500.0 && java.time.LocalDate.now().toEpochDay() !in vm.state.meta.daily)
        val r=Round(listOf(vm.mind.bank.first().id),1,true,emptySet(),listOf(0))
        vm.ledger.write(vm.state.copy(voyage=null,round=r,parked=r))
        step { load() }
        check(vm.state.round==null && vm.state.parked==null)
    }

    @Test fun statementsAndQuickRoundsInTheGame() {
        settle()
        val subject=vm.mind.showers.first { it.subject=="BWL" }
        val truth=vm.mind.bank.filter { it.kind==Kind.TRUTH }.maxBy { it.prompt.length }
        val number=vm.mind.bank.first { it.kind==Kind.NUMBER }
        val cards=listOf(Card(900,truth.id,Format.TRUTH),Card(901,subject.id,Format.RUSH),Card(902,number.id,Format.NUMBER),Card(903,subject.id,Format.RUSH))
        val fight=Fight(Stop.SMALL,5000.0,4,4,2,cards,emptyList())
        step { travel(voyage(7,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(phase=Phase.FIGHT,fight=fight,nextUid=950)) }
        render("Neue-Karten")
        tap("Karte spielen")
        ui.onNodeWithText("Selbst schreiben").assertDoesNotExist()
        check(vm.state.round!!.clock==0 && vm.state.round!!.typed.isEmpty())
        render("Wahr-Falsch")
        solve()
        tap("Zünden")
        render("Wahr-Falsch-Antwort")
        check(vm.state.voyage!!.fight!!.last!!.correct)
        tap("Zurück zum Tisch")
        render("Neue-Karten-2")
        tap("Karte spielen")
        shower(5,2,"Fragenhagel")
        val ig=vm.state.voyage!!.fight!!.last!!
        check(ig.correct && ig.card.hits==5 && ig.steps.first().energy==50.0){"${ig.card} ${ig.steps.first()}"}
        check(vm.mind.history.none { it.id.startsWith("hagel") } && vm.ledger.read().round==vm.state.round)
        tap("Zurück zum Tisch")
        // More wrong than right answers count as a mistake, without a revenge card.
        tag("card-1")
        tap("Karte spielen")
        shower(1,3)
        check(!vm.state.voyage!!.fight!!.last!!.correct && vm.state.voyage!!.revenge.isEmpty())
    }

    @Test @Config(qualifiers="w411dp-h890dp-port-xxhdpi",fontScale=1.3f)
    fun quickRoundAndLegendaryModuleWithLargeFont() {
        settle()
        val subject=vm.mind.showers.first { it.subject=="Netzwerke" }
        val number=vm.mind.bank.first { it.kind==Kind.NUMBER }
        val fight=Fight(Stop.SMALL,5000.0,4,4,2,listOf(Card(901,subject.id,Format.RUSH),Card(902,number.id,Format.NUMBER)),emptyList())
        val modules=listOf(Owned(1,"pufferzeit"),Owned(2,"rekursion"),Owned(3,"kaizen",bonus=mapOf(Format.NUMBER to 12)),Owned(4,"mehrkern"),Owned(5,"ueberstunden"))
        step { travel(voyage(7,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(phase=Phase.FIGHT,fight=fight,nextUid=950,modules=modules)) }
        render("Module-Tisch-gross")
        ui.onNodeWithTag("module-1").performClick()
        settle()
        render("Modul-Legendaer-gross")
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        tap("Karte spielen")
        // Pufferzeit, doubled by the multi-core processor.
        ui.onNodeWithText(rushPrompt(40)).assertExists()
        shower(8,4,"Fragenhagel-gross",41)
        check(vm.state.voyage!!.fight!!.last!!.card.hits==8 && vm.state.meta.bestRush==0)
    }

    @Test fun quickRoundsInTheQuiz() {
        settle()
        step { tune(filter.copy(kinds=setOf(Kind.RUSH),subjects=setOf("BWL"))) }
        step { quiz() }
        check(vm.state.round!!.ids.size==1 && vm.state.round!!.typed.isEmpty())
        step { page=1 }
        shower(9,0,"Fragenhagel-fehlerfrei")
        check(vm.state.round!!.results==listOf(100) && vm.state.meta.bestRush==9)
        tap("Auswertung")
        check(vm.state.round!!.done)
        render("Fragenhagel-Auswertung")
        step { endQuiz() }
        step { tune(filter.copy(kinds=setOf(Kind.RUSH,Kind.TRUTH),subjects=emptySet(),count=10)) }
        step { quiz() }
        val kinds=vm.state.round!!.ids.map { vm.mind.byId.getValue(it).kind }
        check(kinds.count { it==Kind.RUSH }==2 && kinds.count { it==Kind.TRUTH }==8){"$kinds"}
    }

    @Test fun workshopChoiceNeedsConfirmationAndKeepsTheSlot() {
        settle()
        val base=voyage(7,Pilot.VEGA,Tour.ENDLESS,emptySet(),0L).copy(phase=Phase.SHOP,funds=28,
            modules=listOf(Owned(1,"vieraugen"),Owned(2,"zweifaktor"),Owned(3,"homeoffice"),Owned(4,"raid1"),Owned(5,"adakern")),
            shop=Shop(listOf(Offer(OfferKind.MODULE,"stichprobe",4),Offer(OfferKind.MODULE,"cache",5),
                Offer(OfferKind.PACK,"TOOLS",4),Offer(OfferKind.UPGRADE,"CHOICE",9),Offer(OfferKind.UPGRADE,"RANDOM",5))))
        step { travel(base) }
        tag("offer-3")
        ui.onNodeWithTag("tune-buy").assertIsNotEnabled()
        tag("tune-2")
        render("Feinschliff")
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        check(vm.state.voyage!!.funds==28)
        tag("offer-3")
        tag("tune-2")
        // The level shows on the module itself: it lights up and arrows climb through it, once the bubble has closed.
        frames("Modul-Aufstieg",700,1000,1250,1500,1800,2300,4200) { ui.onNodeWithTag("tune-buy").performClick() }
        check(vm.buffs.running.isEmpty())
        ui.onNodeWithText("↑",substring=true).assertDoesNotExist()
        val v=vm.state.voyage!!
        check(v.modules.size==5 && v.modules[1].upgrades==1L && v.funds==19)
        render("Modul-Ausbau")
        tag("offer-4")
        tag("tune-buy")
        check(vm.state.voyage!!.modules.sumOf { it.upgrades }==2L)
    }

    @Test fun bubblesGrowOutOfModulesGoodsAndBadges() {
        settle()
        val base=voyage(7,Pilot.VEGA,Tour.ENDLESS,emptySet(),0L).copy(modules=listOf(Owned(1,"taschenrechner"),Owned(2,"glossar")))
        step { travel(base.copy(phase=Phase.ROUTE,moon=Moon.LAB,moons=listOf(Moon.LAB),funds=12)) }
        tag("route-shop")
        check(vm.state.voyage!!.phase==Phase.SHOP)
        render("Shop-Blasen")
        val term=moduleByKey.getValue(vm.state.voyage!!.shop!!.offers.first().key).term
        // A module on the counter grows into its bubble and shrinks back into the medium.
        frames("Blase-Modul",60,160,320,900) { ui.onNodeWithTag("offer-0").performClick() }
        ui.onNodeWithText(term).assertIsDisplayed()
        frames("Blase-Modul-zu",60,160,320,900) { ui.onNodeWithContentDescription("Schließen").performClick() }
        ui.onNodeWithText(term).assertDoesNotExist()
        // A smaller good explains itself and can be bought inside its bubble.
        val other=vm.state.voyage!!.shop!!.offers.indexOfFirst { it.kind!=OfferKind.MODULE }
        frames("Blase-Ware",120,900) { ui.onNodeWithTag("offer-$other").performClick() }
        ui.onNodeWithText("Wähle 1 von 3",substring=true).assertIsDisplayed()
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        // A module on board: its bubble offers to sell it.
        frames("Blase-Inventar",120,900) { ui.onNodeWithTag("module-0").performClick() }
        ui.onNodeWithText("Verkaufen",substring=true).assertIsDisplayed()
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        // The badges of the heads-up display explain lives and Funken.
        frames("Blase-Huelle",900) { ui.onNodeWithContentDescription("Leben",substring=true).performClick() }
        ui.onNodeWithText("Leben").assertExists()
    }

    @Test @Config(qualifiers="w411dp-h890dp-port-xxhdpi",fontScale=1.3f)
    fun quizDeckFitsWithLargeFont() {
        settle()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("QuizDeckGrosseSchrift")
        // The start key, every filter key with its name and the answer setting stay whole on one screen.
        ui.onNodeWithText("Quiz starten",substring=true).assertIsDisplayed()
        for(key in listOf("Fächer","Prüfung","Arten","Spiele"))ui.onNodeWithContentDescription(key,substring=true).assertIsDisplayed()
        ui.onNodeWithText("Antwort").assertIsDisplayed()
        ui.onNodeWithText("Los").assertDoesNotExist()
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun quizDeckFitsSmallScreensWithLargeFont() {
        settle()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("QuizDeckKlein")
        ui.onNodeWithText("Quiz starten",substring=true).assertIsDisplayed()
        ui.onNodeWithTag("quick").assertIsDisplayed()
        ui.onNodeWithContentDescription("Spiele",substring=true).assertIsDisplayed()
    }

    @Test fun planetNameRevealsItsOrigin() {
        settle()
        tag("pilot-0")
        tag("tour-ENDLESS")
        tap("Reise starten")
        val b=vm.state.voyage!!.body()
        ui.onNodeWithText("Im Orbit",substring=true).assertDoesNotExist()
        if(b.gloss.isBlank())return
        frames("Namensherkunft",250,900,7000) { ui.onNodeWithTag("planet-name").performClick() }
        ui.onNodeWithText(b.gloss).assertDoesNotExist()
    }

    @Test @Config(fontScale=1.6f)
    fun shopKeysKeepTheirSizeWithLargeFont() {
        settle()
        val base=voyage(7,Pilot.VEGA,Tour.ENDLESS,emptySet(),0L)
        step { travel(base.copy(phase=Phase.ROUTE,moon=Moon.LAB,moons=listOf(Moon.LAB),funds=9)) }
        tag("route-shop")
        check(vm.state.voyage!!.phase==Phase.SHOP)
        settle()
        render("ShopGrosseSchrift")
        val go=ui.onNodeWithText("Weiterfliegen").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val roll=ui.onNodeWithTag("reroll").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val dp=ui.activity.resources.displayMetrics.density
        check(go.height>=56*dp && roll.height>=56*dp) { "Knöpfe gequetscht: ${go.height/dp} / ${roll.height/dp} dp" }
        ui.onNodeWithContentDescription("kostet 1 Funken",substring=true).assertExists()
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun moonRouteOnNarrowScreens() {
        settle()
        val base=voyage(7,Pilot.VEGA,Tour.ENDLESS,emptySet(),0L)
        step { travel(base.copy(phase=Phase.ROUTE,moon=Moon.LAB,moons=listOf(Moon.LAB),funds=9)) }
        render("KursSchmal")
        tag("route-moon")
        val puzzle=vm.state.voyage!!
        check(puzzle.phase==Phase.MOON)
        render("MondKursSchmal")
        tap("Ohne Belohnung weiter")
        val after=vm.state.voyage!!
        check(after.phase==Phase.SHOP && after.stars.values.sum()==0 && after.shop!!.discount==0)
        render("ShopSchmal")
        step { retire() }
        step { endRun() }
        step { filter=Filter(pace=Pace.NORMAL,count=1);quiz() }
        val r=vm.state.round!!
        step { answer(r,mind.byId.getValue(r.current!!).solution,emptySet(),true,r.clock*1000L) }
        check(vm.state.round!!.expired && vm.state.round!!.correct==0)
    }

    @Test fun everyTongueHasItsLettering() {
        settle()
        val samples=Tongue.entries.map { t->
            (1..400).firstNotNullOf { seed->(1..15).firstOrNull { tongueOf(seed,it)==t }?.let { starSystem(seed,it) } }
        }
        ui.runOnUiThread {
            ui.activity.setContent {
                SpaceTheme(Look.DARK,true) {
                    Column(Modifier.fillMaxSize().background(Night).padding(horizontal=16.dp,vertical=12.dp),
                        verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        for(sky in samples)Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text(sky.tongue.title,Modifier.width(84.dp),color=Haze,fontSize=10.sp,lineHeight=12.sp)
                            Column(Modifier.weight(1f)) {
                                Lettered(sky.bodies[0].name,sky.tongue,sky.script,20)
                                Text(sky.bodies[0].gloss,color=Haze,fontSize=10.sp,lineHeight=12.sp,maxLines=1)
                            }
                            Lettered(sky.title.text,sky.tongue,sky.script,12,Haze,Modifier.width(92.dp))
                        }
                    }
                }
            }
        }
        render("Namen")
        // The three families of the alien script: constellations, hooks under a headline, rings.
        val aliens=(0..2).map { family->
            (1..2000).firstNotNullOf { seed->(1..15).firstOrNull { tongueOf(seed,it)==Tongue.ALIEN }?.let { starSystem(seed,it) }?.takeIf { it.script%3==family } }
        }
        ui.runOnUiThread {
            ui.activity.setContent {
                SpaceTheme(Look.DARK,true) {
                    Column(Modifier.fillMaxSize().background(Night).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                        for(sky in aliens)for(b in sky.bodies.take(3))Column {
                            Lettered(b.name,sky.tongue,sky.script,26)
                            Text(b.gloss,color=Haze,fontSize=11.sp)
                        }
                    }
                }
            }
        }
        render("Alienschrift")
        // TalkBack reads the transliteration of the alien script.
        val alien=samples.first { it.tongue==Tongue.ALIEN }
        ui.onNodeWithContentDescription(alien.bodies[0].name+", Alienschrift").assertExists()
    }

    /** Mini games in the quiz: a round of games only, and games between the questions when mixed. */
    @Test fun quizMiniGamesOnlyAndMixed() {
        settle()
        step { tune(Filter(count=5)) }
        ui.onNodeWithText("Quiz").performClick()
        settle()
        ui.onNodeWithContentDescription("Spiele").performClick()
        settle()
        renderSheet("QuizSpiele-Auswahl")
        tag("games-ONLY")
        check(vm.filter.games==Games.ONLY)
        render("QuizSpiele")
        tap("Minispiele starten · 5")
        val lex=lexicon(vm.mind.bank)
        var k=0
        while(!vm.state.round!!.done) {
            val r=vm.state.round!!
            check(r.ids.isEmpty() && r.gameDue)
            val play=quizPlay(r.nextGame!!,lex,vm.filter.subjects,r.gameSeed,vm.words)
            if(k==0)render("QuizSpiel-Start")
            if(play==null) { tap("Weiter");k++;continue }
            playMoon(play,r.gameSeed)
            ui.onNodeWithTag("game-verdict").assertIsDisplayed()
            if(k++==0)render("QuizSpiel-geschafft")
            tag(if(k%2==1)"game-verdict" else "game-next")
        }
        val done=vm.state.round!!
        check(done.played==5 && done.won==5 && done.games.map { it.substringAfter(':') }==listOf("1","1","2","2","3")) { "$done" }
        ui.onNodeWithText("5 von 5 geschafft").assertIsDisplayed()
        render("QuizSpiele-Bilanz")
        tap("Zum Quiz")
        // Mixed: one game after the second of five questions.
        step { tune(Filter(count=5,games=Games.MIXED,mode=Mode.RANDOM)) }
        tap("Quiz starten · 5 + 1 Spiel")
        check(vm.state.round!!.breaks==listOf(2))
        while(!vm.state.round!!.done) {
            val round=vm.state.round!!
            if(round.gameDue) {
                render("QuizZwischenspiel")
                tap("Überspringen")
                continue
            }
            val q=vm.mind.byId.getValue(round.current!!)
            val typed=round.index in round.typed
            val text=if(!typed)"" else if(q.kind==Kind.NUMBER)q.solution.replace('.',',') else q.solution
            step { answer(round,text,if(!typed)q.right else emptySet(),typed,4000,2) }
            if(vm.state.round!!.rating)step { rate(100) }
            step { next() }
        }
        check(vm.state.round!!.played==1 && vm.state.round!!.won==0)
        ui.onNodeWithText("0 von 1 geschafft").assertExists()
        render("QuizGemischt-Bilanz")
        step { tune(Filter()) }
    }

    /** The word games: a wrong guess, the hint, the solution, an unknown word and an early finish. */
    private fun wordGames(shot:String) {
        settle()
        for(single in listOf(Games.CODE,Games.RACK)) {
            step { tune(Filter(count=5,games=single)) }
            step { quiz() }
            val r=vm.state.round!!
            check(r.games.size==WORD_ROUND && r.games.all { it.startsWith(single.name) })
            when(val dealt=quizPlay(r.nextGame!!,emptyList(),emptySet(),r.gameSeed,vm.words)!!) {
                is CodePlay->{
                    render("$shot-Codewort-Start")
                    val near=dealt.code.word.let { it.drop(1)+it.take(1) }
                    val tries=(listOf(near)+vm.words.codes.map { it.word }).distinct().filter { it!=dealt.code.word }.take(5)
                    guess(tries[0])
                    // The same guess again is refused and costs nothing.
                    guess(tries[0])
                    ui.onNodeWithText("Schon versucht").assertExists()
                    repeat(5) { tag("code-erase") }
                    ui.onNodeWithText("Hinweis nach 2 Versuchen").assertIsDisplayed()
                    guess(tries[1])
                    ui.onNodeWithText(dealt.code.clue,substring=true).assertIsDisplayed()
                    guess(tries[2])
                    for(c in dealt.code.word.take(3))tag("code-$c")
                    render("$shot-Codewort")
                    repeat(3) { tag("code-erase") }
                    guess(tries[3]);guess(tries[4]);guess(dealt.code.word)
                }
                is RackPlay->{
                    render("$shot-Wortwerft-Start")
                    val short=dealt.words.entries.filter { it.key!=dealt.best }.minBy { it.value }.key
                    lay(dealt,short)
                    tag("rack-mix")
                    val nonsense=dealt.letters.take(3).takeIf { it !in dealt.words } ?: dealt.letters.takeLast(4)
                    for(i in nonsense.indices)tag("rack-${dealt.letters.indexOf(nonsense)+i}")
                    tag("rack-check")
                    ui.onNodeWithText("Nicht im Wortkatalog").assertExists()
                    repeat(nonsense.length) { tag("rack-slot-0") }
                    val left=dealt.letters.indices.toMutableList()
                    for(c in dealt.best) { val i=left.first { dealt.letters[it]==c };left-=i;tag("rack-$i") }
                    render("$shot-Wortwerft")
                    tag("rack-check")
                    tag("rack-done")
                }
                else->error("$dealt")
            }
            ui.onNodeWithTag("game-verdict").assertIsDisplayed()
            ui.onNodeWithTag("game-next").assertIsDisplayed()
            render("$shot-${single.title}-Ende")
            tag("game-next")
            check(vm.state.round!!.won==1)
            step { endQuiz() }
        }
        step { tune(Filter()) }
    }
    @Test fun wordGamesOnThePhone()=wordGames("Wort")
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi") fun wordGamesOnNarrowScreens()=wordGames("WortSchmal")
    @Test @Config(qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f) fun wordGamesInLargeType()=wordGames("WortGross")

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun quizGamesKeyOnNarrowScreens() {
        settle()
        step { tune(Filter(games=Games.MIXED)) }
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("QuizSchmal-Spiele")
        // The fifth filter key shares the row with the other four, and everything fits without scrolling.
        ui.onNodeWithContentDescription("Spiele, gefiltert").assertIsDisplayed()
        ui.onNodeWithContentDescription("Fächer").assertIsDisplayed()
        ui.onNodeWithText("Quiz starten",substring=true).assertIsDisplayed()
        step { tune(Filter()) }
    }

    @Test fun quizDeckQuickRoundAndSummary() {
        settle()
        // A little history gives the quick round mistakes and gaps to aim at.
        val bank=vm.mind.bank.filter { it.dossier==null && !it.open && !it.lookup && !it.id.startsWith("local-") }
        step {
            val now=System.currentTimeMillis()
            var m=mind
            for(i in 0 until 24) {
                val q=bank[i*37]
                val a=m.record(q,Grade(if(i%3==0)0 else 100),9000,!q.choice,false,"Quiz",now-(24-i)*60_000L,2)
                ledger.write(state,listOf(a))
                m=m.after(a)
            }
            tune(filter.copy(count=10))
        }
        step { load() }
        check(vm.mind.history.size==24 && vm.mind.struggles.size==8)
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("QuizDeck")
        val plan=vm.quickPlan(System.currentTimeMillis())
        check(plan.size==QUICK && plan.map { it.first.family }.distinct().size==QUICK)
        // Unresolved mistakes come first in the plan and are asked again, as a sibling variant where possible.
        check(plan.count { it.second==Motive.SLIP }==3 && plan.filter { it.second==Motive.SLIP }.all { it.first.family in vm.mind.struggles })
        ui.onNodeWithContentDescription("Fächer").performClick()
        settle()
        val subject=vm.mind.atlas(System.currentTimeMillis()).first()
        ui.onNodeWithContentDescription("${subject.subject} auswählen").assertExists()
        step { tune(filter.toggle(subject,subject.modules.first().module)) }
        check(vm.filter.modules==setOf(subject.modules.first().module) && vm.filter.pool(vm.mind,emptySet()).all { it.module==subject.modules.first().module })
        step { tune(filter.toggle(subject)) }
        check(vm.filter.subjects==setOf(subject.subject) && vm.filter.modules.isEmpty())
        val other=vm.mind.atlas(System.currentTimeMillis()).first { it.subject=="Beschaffung" }
        ui.onNodeWithText(other.subject).performScrollTo().performClick()
        settle()
        ui.onNodeWithText(other.modules.first().title).performScrollTo()
        render("QuizDeckFaecher")
        ui.onNodeWithText("Fertig",substring=true).performClick()
        settle()
        step { tune(filter.reset().copy(pace=Pace.SPRINT)) }
        tag("quick")
        val r=vm.state.round!!
        check(r.label=="Blitzrunde" && r.ids.size==QUICK && r.clocks.all { it>0 })
        ui.onNodeWithText("Blitzrunde").assertExists()
        render("Schnellrunde")
        var k=0
        while(!vm.state.round!!.done) {
            val round=vm.state.round!!
            val q=vm.mind.byId.getValue(round.current!!)
            val typed=round.index in round.typed
            val good=k++%2==0 || round.index>=round.planned
            val text=if(!typed || !good)"" else if(q.kind==Kind.NUMBER)q.solution.replace('.',',') else q.solution
            step { answer(round,text,if(!typed && good)q.right else emptySet(),typed,4000,2) }
            if(vm.state.round!!.rating)step { rate(if(good)100 else 0) }
            if(k==3)render("SchnellrundeFeedback")
            step { next() }
        }
        settle()
        render("SchnellrundeBilanz")
        ui.onNodeWithText("Noch eine Blitzrunde").assertExists()
        step { tune(Filter()) }
    }

    @Test fun everyLookOnTheTable() {
        settle()
        step { travel(voyage(3,Pilot.NOVA,Tour.ENDLESS,emptySet(),0L)) }
        step { enter() }
        for(look in Look.entries) {
            step { opt(look=look) }
            render("Tisch"+look.name)
            check(vm.ledger.read().look==look)
        }
        step { opt(look=Look.DARK,calm=true) }
        render("TischRuhig")
    }

    @Test fun launcherThemeAndPaperFilters() {
        settle()
        val icon=ui.activity.getDrawable(R.mipmap.allgorithmus) as android.graphics.drawable.AdaptiveIconDrawable
        check(icon.monochrome!=null)
        val old=org.json.JSONObject(Save(voyage(4,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L)).json()).apply { remove("look") }
        val fallback=decode(old.toString())
        check(fallback.look==Look.DARK && fallback.voyage?.seed==4)
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        ui.onNodeWithText("AMOLED").assertIsDisplayed()
        render("Design")
        ui.onNodeWithContentDescription("Bordcomputer schließen").performClick()
        settle()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        render("Quiz")
        ui.onNodeWithContentDescription("Prüfung").performClick()
        settle()
        ui.onNodeWithText("Digitales Geschäftsmodell").performClick()
        settle()
        val selected=vm.filter.pool(vm.mind,emptySet())
        check(selected.isNotEmpty() && selected.all {it.exam=="AP2" && "Digitales Geschäftsmodell" in it.tags})
        // The level filter offers all five levels, including analysis and evaluation.
        ui.onNodeWithText("Bewertung").performScrollTo().performClick()
        settle()
        renderSheet("QuizNiveau")
        val deep=vm.filter.pool(vm.mind,emptySet())
        check(deep.isNotEmpty() && deep.all { it.level==5 && it.exam=="AP2" }){"${deep.size}"}
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun helpIsAvailableInSettingsAndDuringTravel() {
        settle()
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        tap("Impressum")
        ui.onNodeWithText("Ein Projekt von Erik").assertIsDisplayed()
        renderSheet("Impressum")
        // The logo leads to Erik's website and leaves the imprint open.
        ui.onNodeWithContentDescription("Ambivalenton").assertIsDisplayed().performClick()
        settle()
        val visit=org.robolectric.Shadows.shadowOf(ui.activity).nextStartedActivity
        check(visit?.action==android.content.Intent.ACTION_VIEW && visit.dataString=="https://ambivalenton.github.io/"){"$visit"}
        ui.onNodeWithText("vollständig mit künstlicher Intelligenz",substring=true).assertExists()
        ui.onNodeWithText("keine Garantie",substring=true).assertExists()
        tap("Verstanden")
        tap("So geht's")
        ui.onNodeWithTag("topic-PRACTICE").performClick()
        settle()
        ui.onNodeWithText("unter „Gemerkt“",substring=true).assertIsDisplayed()
        ui.onNodeWithContentDescription("Hilfe schließen").performClick()
        settle()
        ui.onNodeWithContentDescription("Bordcomputer schließen").performClick()
        settle()
        step { launch(Pilot.LUNA,Tour.ENDLESS) }
        val runId=vm.state.voyage!!.id
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        // The help lies above the on-board computer and gives it back unchanged.
        ui.onNodeWithContentDescription("So geht's").performClick()
        settle()
        ui.onNodeWithTag("topic-MOONS").performClick()
        settle()
        renderSheet("Bordcomputer-SoGehts")
        ui.onNodeWithContentDescription("Hilfe schließen").performClick()
        settle()
        ui.onNodeWithTag("help").assertDoesNotExist()
        tap("Optionen")
        ui.onNodeWithTag("give-up").assertIsDisplayed()
        ui.onNodeWithText("Zum Quiz").assertDoesNotExist()
        renderSheet("Bordcomputer-Optionen")
        // "Alle Einstellungen" leads to the full settings, where help and imprint live.
        tag("all-settings")
        tap("Impressum")
        ui.onNodeWithText("Ein Projekt von Erik").assertIsDisplayed()
        tap("Verstanden")
        ui.onNodeWithContentDescription("Bordcomputer schließen").performClick()
        settle()
        check(vm.state.voyage!!.id==runId)
    }

    @Test fun missedAnswersReturnAtTheEndOfTheRound() {
        settle()
        step { meta { it.copy(certainty=false) } }
        val cards=vm.mind.bank.filter {it.kind==Kind.TERM}
        val gap=cards.first {it.solution=="Workflow"}
        val long=cards.maxBy {it.solution.length}
        step { quiz(listOf(gap.id,long.id,gap.id)) }
        tag("skip")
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
        tap("Weiter · am Ende noch einmal")
        check(vm.state.round!!.ids==listOf(gap.id,long.id,gap.id,long.id) && vm.state.round!!.extra==1)
        ui.onNodeWithTag("answer").performTextInput("Workflow")
        tap("Prüfen")
        check(vm.state.days.size==1 && !vm.state.round!!.newDay)
        ui.onNodeWithTag("sentence").assertTextContains("Workflow",substring=true)
        render("GapHit")
        check(vm.ledger.read()==vm.state)
        tap("Weiter")
        ui.onNodeWithText("Zweiter Versuch",substring=true).assertExists()
        ui.onNodeWithTag("answer").performTextInput(long.solution)
        tap("Prüfen")
        check(vm.mind.history.last().retry && vm.state.round!!.results==listOf(0,0,100,100))
        tap("Auswertung")
        ui.onNodeWithText("1 von 3 richtig").assertExists()
        ui.onNodeWithText("Zweiter Versuch").assertExists()
        render("Auswertung-Quiz")
        tap("Zum Quiz")
    }

    @Test fun modulesCascadeAndReplay() {
        settle()
        val base=voyage(827,Pilot.BIT,Tour.ENDLESS,emptySet(),0L).copy(funds=9,nextUid=20,
            modules=listOf(Owned(10,"taschenrechner",paid=4),Owned(11,"raid0",paid=10),Owned(12,"kanban",paid=7)))
        step { travel(base) }
        step { enter() }
        render("Module")
        val f=vm.state.voyage!!.fight!!
        check(f.hand.size==base.handSize(f.rules) && f.turns==4)
        step { play(f.hand.first().uid) }
        val r=vm.state.round!!
        val q=vm.mind.byId.getValue(r.current!!)
        val typed=r.index in r.typed
        ui.mainClock.autoAdvance=false
        try {
            step { answer(r,if(typed)q.solution.replace('.',',') else "",if(typed)emptySet() else q.right,typed,4000,3) }
            ui.mainClock.advanceTimeBy(700)
            render("Kaskade")
        } finally {ui.mainClock.autoAdvance=true}
        settle()
        val ig=vm.state.voyage!!.fight!!.last!!
        check(ig.correct && "Kanban" in ig.modules && ig.steps.last().kind==StepKind.RESULT)
        tag("ignition")
        render("Kaskade-Details")
        tap("Erneut abspielen")
        check(vm.state.voyage!!.fight!!.last==ig && vm.mind.history.size==1)
        tap(if(vm.state.voyage!!.phase==Phase.RESULT)"Zur Auswertung" else "Zurück zum Tisch")
        if(vm.state.voyage!!.phase==Phase.FIGHT) {
            tag("module-0")
            ui.onNodeWithText("Verkaufen",substring=true).assertExists()
            render("Modulblatt")
        }
    }

    @Test fun auditionRespectsBothSoundSwitchesAndWraps() {
        settle()
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        ui.onNodeWithText("7/4",substring=true).assertDoesNotExist()
        ui.onNodeWithText("Musik und Antworttöne").assertDoesNotExist()
        reach(ui.onNodeWithText("Probehören"))
        render("Klangeinstellungen")
        tap("Probehören")
        ui.onNodeWithContentDescription("Nächstes Stück").assertDoesNotExist()
        tap("Richtig")
        tap("Falsch")
        tap("Musik")
        ui.onNodeWithText("Hauptthema").assertExists()
        ui.onNodeWithText("BPM",substring=true).assertDoesNotExist()
        ui.onNodeWithText("7/4",substring=true).assertDoesNotExist()
        ui.onNodeWithText(ui.activity.resources.getStringArray(R.array.orbit_tracks).first()).assertExists()
        fun arrow(name:String) {
            val button=ui.onNodeWithContentDescription(name)
            reach(button)
            button.performClick()
            settle()
        }
        arrow("Vorheriges Stück")
        ui.onNodeWithText(singularity.name).assertExists()
        arrow("Vorheriges Stück")
        ui.onNodeWithText(commission.name).assertExists()
        arrow("Nächstes Stück")
        arrow("Nächstes Stück")
        arrow("Nächstes Stück")
        ui.onNodeWithText(rivals.first().name).assertExists()
        render("Klangprobe")
        tap("Musik")
        tap("Effekttöne")
        ui.onNodeWithText("Richtig").assertDoesNotExist()
        ui.onNodeWithContentDescription("Nächstes Stück").assertDoesNotExist()
        tap("Effekttöne")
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
        ui.onNodeWithContentDescription("Bordcomputer").performClick()
        settle()
        tap("Haptik")
        tap("Effekttöne")
        val audio=ctx.getSharedPreferences("sound",0)
        check(!audio.getBoolean("touch",true) && !audio.getBoolean("effects",true))
        check(!audio.getBoolean("music",false))
    }

    @Test fun feedbackInEveryFormatSelfRatingAndQuietMode() {
        settle()
        val cards=listOf(Kind.MULTI,Kind.NUMBER,Kind.TEXT,Kind.TERM).map {kind->
            vm.mind.bank.first {it.kind==kind && (kind!=Kind.MULTI || it.promptPattern=="pair-example")}
        }
        step { quiz(cards.map {it.id}) }
        for((i,card) in cards.withIndex()) {
            if(i==3)step {opt(calm=true)}
            if(i==0)render("Antwortleiste")
            val r=vm.state.round!!
            step {answer(r,if(card.choice)"" else if(card.open)"Eine erste Idee" else card.solution,card.right,!card.choice,7000,2)}
            if(card.open) {
                check(vm.state.round!!.rating && vm.mind.history.size==i)
                render("Selbstbewertung")
                tag("rate-50")
                check(vm.state.round!!.results.last()==50 && vm.mind.history.last().grade==2)
            }
            render("Solution"+card.kind.name)
            if(!card.open)check(vm.state.round!!.results.last()==100)
            if(i==3)ui.onNodeWithTag("sentence").assertTextContains(card.solution,substring=true)
            step {next()}
        }
        check(vm.state.round!!.done && vm.mind.history.all { it.certainty==2 })
    }

    @Test fun pauseAndReturnWithAnswerAndScores() {
        settle()
        step {launch(Pilot.LUNA,Tour.ENDLESS)}
        step {enter()}
        step {play(state.voyage!!.fight!!.hand.first().uid)}
        val r=vm.state.round!!
        val q=vm.mind.byId.getValue(r.current!!)
        val typed=r.index in r.typed
        if(typed)ui.onNodeWithTag("answer").performTextInput(q.solution.replace('.',','))
        else q.right.forEach { tag("option-$it") }
        settle()
        // The on-board computer no longer offers a way to the quiz; parking itself still has to survive a restart.
        step { park(r,1000L,if(typed)q.solution.replace('.',',') else "",if(typed)emptyList() else q.right.toList(),typed) }
        check(vm.state.parked?.ids==r.ids && vm.state.round==null)
        if(!typed)check(vm.state.parked?.selected?.toSet()==q.right)
        step {filter=Filter(count=1);quiz()}
        step {endQuiz()}
        step {ledger.close();load()}
        check(vm.state.parked?.ids==r.ids)
        tap("Reise")
        check(vm.state.parked==null && vm.state.round!!.ids==r.ids)
        if(!typed)ui.onNodeWithTag("option-${q.right.first()}").assertIsSelected()
        tap("Zünden")
        check(vm.state.voyage!!.fight!!.last!!.correct)
        check(vm.state.ranking.single().points==vm.state.high)
        step {next()}
        step {retire()}
        render("Laufbilanz-Abbruch")
        // The placement banner and the highlighted row of the table both show the first place.
        ui.onNodeWithText("Dein erster Eintrag!").assertExists()
        tap("Lokale Rangliste")
        ui.onNodeWithText("diese Reise",substring=true).assertExists()
        check(ui.onAllNodesWithText("#1").fetchSemanticsNodes().size==2)
        render("Rangliste")
    }

    @Test fun finishedRunBooksWinsWithoutStages() {
        settle()
        val v=voyage(5,Pilot.OTTA,Tour.ENDLESS,emptySet(),0L).copy(phase=Phase.OVER,finale=Finale(false,9,1),system=9,stop=1,
            score=123456.0,stats=Stats(right=16,miss=3,unknown=2,won=24,bestStreak=7,bestGain=40000.0,bestNote="Kanban + RAID 0",exams=2))
        step { travel(v) }
        render("Laufbilanz")
        tap("Zur Startseite")
        check(vm.state.voyage==null && vm.state.meta.wins==1)
        check(vm.state.meta.bestStreak==7 && vm.state.ranking.first().points==thrust(123456.0))
        render("HangarNachSieg")
    }

    @Test fun rehearsalWorksLikeTheRealExam() {
        settle()
        ui.onNodeWithText("Quiz").performClick()
        settle()
        ui.onNodeWithContentDescription("Probe").performClick()
        settle()
        renderSheet("Probe-Auswahl")
        tag("rehearsal-AP1")
        val r=vm.state.round!!
        check(r.budget==90*60_000L && r.paper && r.ids.size==40 && !r.handed)
        ui.onNodeWithText("Prüfungsprobe").assertExists()
        render("Pruefungsprobe")
        // Answers stay open: go on, come back and change them. Nothing is checked yet.
        tap("Weiter")
        check(vm.state.round!!.at==1)
        ui.onNodeWithContentDescription("Vorige Aufgabe").performClick()
        settle()
        check(vm.state.round!!.at==0 && vm.mind.history.isEmpty())
        val own="Netz 192.0.2.65 und Drucker, Tastatur, zwei Monitore"
        step { turn(state.round!!,own,60_000,1) }
        check(vm.state.round!!.given[0]==own && vm.state.round!!.elapsed>=60_000)
        // Answer everything but the last task: tapped, typed and written.
        for(i in 1..38) {
            val q=vm.mind.byId.getValue(vm.state.round!!.ids[i])
            val text=when { q.choice->tapped(if(i%4==0)q.options.indices.filter { it !in q.right }.take(q.right.size) else q.right);q.kind==Kind.TEXT->"Stichworte";else->q.solution.replace('.',',') }
            step { turn(state.round!!,text,20_000,i+1) }
        }
        ui.onNodeWithTag("exam-map").performClick()
        settle()
        ui.onNodeWithText("Noch offen: 1").assertExists()
        render("Pruefungsprobe-Uebersicht")
        ui.onNodeWithTag("hand-in").performClick()
        settle()
        val handed=vm.state.round!!
        check(handed.handed && !handed.done && vm.state.meta.sheets.isEmpty())
        ui.onNodeWithText("Freitext 1 von",substring=true).assertExists()
        render("Pruefungsprobe-Freitext")
        val open=handed.results.count { it<0 }
        repeat(open) { step { rate(if(it%3==0)50 else 100) } }
        val done=vm.state.round!!
        val points=mark(done.ids.map { vm.mind.byId.getValue(it) },done.results)
        check(done.done && vm.state.meta.sheets.single().points==points && points in 60..95){"$points"}
        // The last task was never looked at, so it does not count as forgotten.
        check(vm.mind.history.size==39 && vm.mind.history.all { it.origin=="Probe" }){"${vm.mind.history.size}"}
        ui.onNodeWithText("Bestanden").assertExists()
        render("Pruefungsprobe-Ergebnis")
        ui.onNodeWithContentDescription("Aufgabe 1:",substring=true).performClick()
        settle()
        renderSheet("Pruefungsprobe-Loesung")
        step { endQuiz() }
        step { meta { it.copy(ap1=java.time.LocalDate.now().toEpochDay()+43) } }
        results()
        // The pass mark says nothing about the real exam, so it stays out of the forecast.
        ui.onNodeWithText("bestanden",substring=true).assertDoesNotExist()
        render("Pruefungsreife")
        tag("outlook-AP1")
        ui.onNodeWithText("Hier holst du am meisten").assertExists()
        render("Pruefungsreife-Blase")
        glassComesBack()
        tap("Gedächtnis")
        render("Gedaechtnis")
        tap("Reisen")
        render("Reisen")
        // The quiz page next door keeps its own knob just off the screen.
        val knobs=ui.onAllNodesWithContentDescription("Bordcomputer")
        knobs[knobs.fetchSemanticsNodes().indexOfFirst { it.positionInRoot.x>=0f }].performClick()
        settle()
        render("Einstellungen")
        ui.onNodeWithText("Fragenpakete").performClick()
        settle()
        ui.onNodeWithText("Neue Aufgaben von einer KI").assertExists()
        ui.onNodeWithTag("prompt-amount").assertExists()
        render("Pakete")
    }

    /**
     * Closes the bubble of the first glass frame by frame. The glass has to be back in its place well before the bubble
     * has come to rest: no other shape may stand there in between.
     */
    private fun glassComesBack() {
        val box=ui.onNodeWithTag("outlook-AP1").fetchSemanticsNode().boundsInWindow
        fun shot(name:String):Bitmap {
            var out:Bitmap?=null
            ui.runOnUiThread {
                val view=ui.activity.window.decorView
                out=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888).also { view.draw(Canvas(it)) }
            }
            val folder=File("build/screens").also { it.mkdirs() }
            File(folder,"$name.png").outputStream().use { out!!.compress(Bitmap.CompressFormat.PNG,100,it) }
            return out!!
        }
        /** Bright pixels in the middle of the glass: the numeral. */
        fun numeral(b:Bitmap)=(-24..24).sumOf { dx->(-16..16).count { dy->
            val c=b.getPixel((box.center.x+dx).toInt(),(box.center.y+dy).toInt())
            android.graphics.Color.red(c)>225 && android.graphics.Color.green(c)>225 && android.graphics.Color.blue(c)>215
        } }
        ui.mainClock.autoAdvance=false
        ui.onNodeWithContentDescription("Schließen").performClick()
        val seen=ArrayList<Int>()
        for(i in 0 until 14) { ui.mainClock.advanceTimeBy(48);seen+=numeral(shot("Glas-schliesst-${i.toString().padStart(2,'0')}")) }
        ui.mainClock.autoAdvance=true
        settle()
        val rest=numeral(shot("Glas-geschlossen"))
        check(rest>60){"$rest"}
        val back=seen.indexOfFirst { it>rest/2 }
        check(back in 0..8 && seen.drop(back+1).all { it>rest/2 }){"$seen / $rest"}
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun examPagesFitNarrowScreensAndLargeType() {
        settle()
        step { page=1;rehearse(Rehearsal.MODEL) }
        ui.onNodeWithTag("exam-map").assertIsDisplayed()
        ui.onNodeWithText("Weiter").assertIsDisplayed()
        render("Schmal-Probe")
        ui.onNodeWithTag("exam-map").performClick()
        settle()
        ui.onNodeWithTag("hand-in").assertIsDisplayed()
        render("Schmal-Uebersicht")
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        step { for(i in 0 until 40)turn(state.round!!,if(mind.byId.getValue(state.round!!.ids[i]).kind==Kind.TEXT)"" else "1",3000,minOf(i+1,39)) }
        step { handIn(state.round!!,"",3000) }
        check(vm.state.round!!.done)
        ui.onNodeWithText("Noch nicht bestanden").assertIsDisplayed()
        ui.onNodeWithText("Zum Quiz").assertIsDisplayed()
        render("Schmal-Ergebnis")
        step { endQuiz() }
        results()
        render("Schmal-Ergebnisse")
        glossary()
        render("Schmal-Lexikon")
        ui.onNodeWithContentDescription("Lexikon schließen").performClick()
        settle()
        tap("Gedächtnis")
        render("Schmal-Gedaechtnis")
    }

    private fun kit(prefix:String) {
        results()
        tag("talk-kit")
        render("$prefix-Projekt-leer")
        ui.onNodeWithTag("input-TITLE").performTextInput("Einführung eines Ticketsystems im Kundenservice")
        tag("field-START")
        ui.onNodeWithTag("input-TITLE").assertDoesNotExist()
        ui.onNodeWithTag("input-START").performTextInput("Handelsbetrieb mit 80 Beschäftigten. Anfragen kamen per Mail und auf Papier an.")
        tag("field-NUMBERS")
        ui.onNodeWithTag("input-NUMBERS").performTextInput("38 Stunden, 4.200 € Kosten, 6 Stunden Ersparnis pro Woche")
        render("$prefix-Projekt")
        tag("kit-next")
        render("$prefix-Themen")
        val before=vm.mind.talkTopics(vm.state.meta.project,System.currentTimeMillis()).pick(5).map { it.module }
        ui.onNodeWithTag("topic-${before[0]}").assertExists()
        val title=vm.mind.modules.getValue(before[0])
        reach(ui.onNodeWithContentDescription("$title entfernen"))
        ui.onNodeWithContentDescription("$title entfernen").performClick()
        settle()
        ui.onNodeWithTag("topic-${before[0]}").assertDoesNotExist()
        check(vm.state.meta.talk.skip==setOf(before[0]))
        render("$prefix-Themen-entfernt")
        tag("kit-next")
        for(k in TalkKind.entries) {
            ui.onNode(hasText(k.title) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
            settle()
            check(vm.state.meta.talk.type==k)
            ui.onNodeWithTag("kit-copy").assertIsDisplayed()
            render("$prefix-Prompt-${k.name}")
        }
        tap("Sprachmodus")
        check(vm.state.meta.talk.has(TalkExtra.VOICE))
        tag("kit-copy")
        val board=ui.activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val text=board.primaryClip!!.getItemAt(0).text.toString()
        check("Ticketsystems" in text && "Wir sprechen miteinander" in text && "4.200 €" in text && title !in text.substringAfter("ZUSATZTHEMEN").substringBefore("So gehst du"))
        ui.onNodeWithText("Kopiert").assertIsDisplayed()
        tag("kit-read")
        renderSheet("$prefix-Prompt-Text")
        ui.onNodeWithTag("kit-text").assertExists()
        step { kit=false }
        check(vm.state.meta.project.let { it.title.startsWith("Einführung") && it.numbers.isNotBlank() })
        reach(ui.onNodeWithTag("talk-kit"))
        render("$prefix-Ergebnisse")
        // Everything is still there after a restart.
        step { load() }
        check(vm.state.meta.project.start.startsWith("Handelsbetrieb") && vm.state.meta.talk.has(TalkExtra.VOICE))
    }
    @Test @Config(qualifiers="w411dp-h891dp-port-xhdpi",fontScale=1.3f) fun promptKitForTheProjectTalk() { settle();practise();kit("Baukasten") }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi") fun promptKitOnANarrowScreen() { settle();kit("BaukastenSchmal") }
    /** Answers that leave two modules weak. */
    private fun practise() {
        step {
            var m=mind
            val now=System.currentTimeMillis()
            for((n,module) in listOf("A11","C06").withIndex())for((i,q) in m.bank.filter { it.module==module && it.kind==Kind.SINGLE }.take(24).withIndex()) {
                val a=m.record(q,Grade(if(i%3==0)100 else 0),9000,false,false,"Quiz",now-(60-n*24-i)*3_600_000L)
                ledger.write(state,listOf(a))
                m=m.after(a)
            }
        }
        step { load() }
    }

    /** The drop in the dock swells the pill around it and has arrived after a third of a second. */
    @Test fun dockFlowsLikeALiquid() {
        settle()
        val tab=ui.onNode(hasText("Ergebnisse") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
        val box=tab.fetchSemanticsNode().boundsInRoot
        ui.mainClock.autoAdvance=false
        tab.performClick()
        for(i in 0..13) {
            ui.mainClock.advanceTimeBy(32)
            render("Dock-%02d".format(i))
        }
        ui.mainClock.autoAdvance=true
        settle()
        tab.assertIsSelected()
        render("Dock-ruhig")
        check(box==tab.fetchSemanticsNode().boundsInRoot)
    }

    @Test fun glossaryFindsEveryTerm() {
        settle()
        val terms=concepts(vm.mind.bank)
        check(terms.size==2122 && terms.all { it.meaning.length in 8..120 && it.term !in it.meaning.take(it.term.length+3) })
        check(terms.map { it.subject }.distinct().size==Subject.entries.size)
        // A few answers: these subjects come first, the ones without any answer follow from A to Z.
        step {
            val now=System.currentTimeMillis()
            var m=mind
            for((i,c) in terms.withIndex()) {
                val some=when(c.subject) { "Software"->true;"Netzwerke"->i%2==0;"BWL"->i%7==0;else->false }
                if(!some)continue
                val q=m.bank.first { it.family==c.family }
                for(k in 2 downTo 1) {
                    val a=m.record(q,Grade(100),6000,!q.choice,false,"Quiz",now-k*2*DAY+i*1000L,3)
                    ledger.write(state,listOf(a))
                    m=m.after(a)
                }
            }
        }
        step { load() }
        results()
        render("Ergebnisse")
        val order=vm.report!!.clusters
        check(order.first().studied && order.map { it.studied }==order.map { it.studied }.sortedDescending())
        check(order.filter { it.studied }.map { it.mastery.share }.let { it==it.sorted() })
        check(order.filter { !it.studied }.map { it.subject.lowercase() }.let { it==it.sorted() } && order.count { !it.studied }==10)
        glossary()
        painted()
        render("Lexikon")
        // Four or five galaxies share the screen, fewer only next to the largest one.
        val names=order.map { it.subject }
        fun visible()=names.count { ui.onNodeWithTag("galaxy-$it").isDisplayed() }
        check(visible() in 4..7){"${visible()}"}
        for((i,name) in listOf(names[4],names[8],names.last()).withIndex()) {
            ui.onNodeWithTag("galaxy-$name").performScrollTo()
            painted()
            render("Lexikon-Flug-${i+1}")
            check(visible() in 3..7){"$name ${visible()}"}
        }
        tag("galaxy-Netzwerke")
        render("Lexikon-Fach")
        ui.onNodeWithText("Switch").performClick()
        settle()
        render("Lexikon-Begriff")
        ui.onNodeWithContentDescription("Schließen").performClick()
        settle()
        // Inside a subject the search stays there, and offers the way out when it finds nothing.
        tag("find")
        ui.onNodeWithTag("search").performTextInput("ram")
        settle()
        ui.onNodeWithText("RAM").assertDoesNotExist()
        ui.onNodeWithTag("search").performTextClearance()
        ui.onNodeWithTag("search").performTextInput("mindmap")
        settle()
        render("Lexikon-Suche-Fach")
        tap("In allen Fächern suchen")
        ui.onNodeWithText("Mindmap").assertExists()
        ui.onNodeWithContentDescription("Suche schließen").performClick()
        settle()
        ui.onNodeWithTag("galaxy-Netzwerke").assertExists()
        tag("find")
        ui.onNodeWithTag("search").performTextInput("ram")
        settle()
        ui.onNodeWithText("RAM").assertExists()
        render("Lexikon-Suche")
        ui.onNodeWithText("RAM").performClick()
        settle()
        tag("practise")
        check(!vm.glossary && vm.state.round!!.ids.size in 3..4)
    }

    /** The search pushes the cards out of the screen, they come back with a bump, and they open where the learner is. */
    @Test fun glossaryKeysFlow() {
        settle()
        results()
        glossary()
        painted()
        fun film(name:String,frames:Int,every:Long=32) {
            ui.mainClock.autoAdvance=false
            for(i in 0 until frames) { ui.mainClock.advanceTimeBy(every);shoot("$name-%02d".format(i)) }
            ui.mainClock.autoAdvance=true
            settle()
        }
        ui.onNodeWithTag("find").performClick()
        film("Suche-auf",14)
        ui.onNodeWithTag("search").assertIsFocused()
        ui.onNodeWithTag("anki").assertDoesNotExist()
        shoot("Suche-offen")
        ui.onNodeWithContentDescription("Suche schließen").performClick()
        film("Suche-zu",22)
        // On the map the key asks for the subjects first.
        ui.onNodeWithTag("anki").performClick()
        settle()
        check(vm.anki==null)
        shoot("Anki-Auswahl")
        ui.onNodeWithTag("anki-start").performClick()
        film("Anki-auf",16)
        ui.onNodeWithTag("anki-page").assertExists()
        ui.onNodeWithTag("glossary").assertDoesNotExist()
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        film("Anki-zu",18)
        check(vm.anki==null && vm.glossary)
        // Inside a subject it opens at once, and the way back leads into the same subject.
        tag("galaxy-${vm.report!!.clusters.first().subject}")
        val here=vm.shelf
        check(here.isNotEmpty())
        shoot("Fach-Knoepfe")
        ui.onNodeWithTag("anki").performClick()
        settle()
        check(vm.anki==setOf(here))
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        check(vm.anki==null && vm.shelf==here)
    }

    /** Everything that glides stretches on its way and is compressed where it stops, and the signs of the headers never stand still. */
    @Test fun glidingThingsAreLiquid() {
        settle()
        var on by mutableStateOf(false)
        var at by mutableStateOf(10f)
        // Endless clocks stand still in tests, so this one is turned by hand.
        val clock=androidx.compose.runtime.mutableFloatStateOf(0f)
        ui.runOnUiThread { ui.activity.setContent { SoundEnvironment { SpaceTheme(Look.DARK,false) { androidx.compose.runtime.CompositionLocalProvider(LocalNebula provides clock) {
            Column(Modifier.fillMaxSize().padding(24.dp,60.dp),verticalArrangement=Arrangement.spacedBy(24.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) { for(i in listOf(22,G.GALAXY,17,6,G.BACK,20))Knob(i,"$i") {} }
                Segments(listOf(5,10,20,30),if(on)30 else 5,{ "$it" },Iris) {}
                Segments(listOf("Prüfung","Reisen","Statistiken","Gedächtnis"),if(on)"Reisen" else "Prüfung",{ it },Sea,44.dp) {}
                DropSwitch(on,"Schalter") {}
                NebulaSlider(at,{ at=it },0f..100f,0,Honey,Modifier.fillMaxWidth())
            }
        } } } } }
        ui.waitForIdle()
        ui.mainClock.autoAdvance=false
        shoot("Gleiten-ruhig")
        on=true;at=80f
        for(i in 0 until 16) { ui.mainClock.advanceTimeBy(32);shoot("Gleiten-%02d".format(i)) }
        for(i in 1..8) { clock.floatValue=i*1.5f;ui.mainClock.advanceTimeBy(32);shoot("Zeichen-$i") }
        ui.mainClock.autoAdvance=true
    }

    /** The way in from every page, on a small phone with large letters and a light sky. */
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f)
    fun glossaryOpensFromEveryPage() {
        settle()
        step { opt(look=Look.LIGHT) }
        for((page,name) in listOf("Start","Quiz","Ergebnisse").withIndex()) {
            step { this.page=page }
            render("Klein-Weg-$name")
            glossary()
            check(vm.glossary)
            counted()
            ui.onNodeWithTag("known").assertIsDisplayed()
            if(page==0) {
                painted()
                render("Klein-Lexikon")
                ui.onNodeWithTag("galaxy-WiSo").performScrollTo()
                painted()
                render("Klein-Lexikon-Ende")
            }
            ui.onNodeWithContentDescription("Lexikon schließen").performClick()
            settle()
            check(vm.page==page)
        }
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
        check(files.size==12 && files.sumOf { it.attachments.size }==39)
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
        check(vm.state.round!!.rating)
        step { rate(100) }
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

    @Test fun illustratedCardsAndErrorDetails() {
        settle()
        val visual=Filter(visual=true)
        val illustrated=visual.pool(vm.mind,emptySet()).size
        check(illustrated==83){"visual=$illustrated"}
        val cards=listOf("V00A","V01B","V02A","V15A","V04A","V19A","B06-X1","Z01A","Z03A","U018")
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
            val round=vm.state.round!!
            if(id=="U018" && round.index !in round.typed) {
                tag("option-${q.options.indexOf(response)}")
                tap("Prüfen")
            } else step {answer(state.round!!,response,emptySet(),true,4000)}
            ui.onNodeWithText("Antwort falsch").assertExists()
            if(id=="U018") {
                ui.onNodeWithText("WHERE filtert einzelne Zeilen vor der Gruppierung.").assertExists()
            }
            // Every right answer is in sight together with the explanation, without any scrolling.
            for(k in q.right)if(ui.onAllNodesWithTag("option-$k").fetchSemanticsNodes().isNotEmpty())ui.onNodeWithTag("option-$k").assertIsDisplayed()
            if(i==5 || i==6)render("Falsch$i")
            step {next()}
        }
        // Three missed exercises return at the end of the round.
        check(vm.state.round!!.extra==3 && vm.state.round!!.ids.size==cards.size+3)
    }

    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi")
    fun newExhibitsStayInTheQuizOnNarrowScreens() {
        settle()
        val cards=vm.mind.bank.filter { it.id.matches(Regex("Z[0-9]{2}A")) }
        check(cards.size==20)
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
