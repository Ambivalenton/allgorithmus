package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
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
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.random.Random

/** A made-up learner: [days] days with breaks, a few dozen answers each, better and better at what comes back. */
internal fun pastOf(bank:List<Exercise>,days:Int,now:Long,seed:Int=5):List<Attempt> {
    val rng=Random(seed)
    val pool=bank.filter { it.kind!=Kind.TEXT && it.dossier==null && !it.lookup }.shuffled(rng).take(900)
    val brain=Brain()
    val times=hashMapOf<String,Int>()
    val last=hashMapOf<String,Long>()
    val out=ArrayList<Attempt>()
    val origins=listOf("Reise","Reise","Quiz","anki","Quiz","Probe")
    for(d in days downTo 0) {
        if(d>0 && rng.nextInt(10)<3)continue
        var at=now-d*DAY-rng.nextLong(3*3_600_000L)-(if(rng.nextInt(4)==0)8*3_600_000L else 0L)
        repeat(8+rng.nextInt(26)) {
            val known=brain.traces().filterValues { it.due<=at }.keys
            val q=(if(rng.nextBoolean())pool.filter { it.family in known }.randomOrNull(rng) else null) ?: pool[rng.nextInt(pool.size)]
            val f=brain.forecast(q,at,!q.choice)
            // Learns with every look: what was seen often and lately is known, the rest is worked out more and more often.
            val seen=times[q.family] ?: 0
            val recall=if(seen==0)0.0 else Fsrs.retrievability((at-last.getValue(q.family))/DAY.toDouble(),1.1*Math.pow(1.8,seen.toDouble()))
            val hit=rng.nextDouble()<1-(1-recall*.92)*(1-(.35+.3*(days-d)/days.coerceAtLeast(1)))
            times[q.family]=seen+1;last[q.family]=at
            val a=Attempt(q.id,at,if(hit)100 else 0,(6000+rng.nextInt(24000)).toLong(),!q.choice,false,0,origins[(d/9+rng.nextInt(3))%6],mix=f.mix,fsrs=f.fsrs,elo=f.elo)
            brain.observe(q,a)
            out+=a
            at+=a.ms+4000
        }
    }
    return out.sortedBy { it.at }.filter { it.at<=now }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w411dp-h891dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatisticsTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    private val vm get()=ViewModelProvider(ui.activity)[Cabin::class.java]
    private fun settle() {
        ui.waitUntil(30000) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            check(vm.issue==null){vm.issue!!}
            vm.ready && !vm.busy
        }
        ui.waitForIdle()
    }
    private fun shot(name:String) {
        ui.runOnUiThread {
            val view=ui.activity.window.decorView
            val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
            view.draw(Canvas(b))
            val file=File("build/screens/$name").also { it.parentFile!!.mkdirs() }
            file.outputStream().use { b.compress(if(name.endsWith("jpg"))Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG,93,it) }
            b.recycle()
        }
    }
    /** No text on the screen loses letters. */
    private fun whole(name:String) {
        for(node in ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),useUnmergedTree=true).fetchSemanticsNodes()) {
            val out=ArrayList<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(out)
            val layout=out.firstOrNull() ?: continue
            if((0 until layout.lineCount).any(layout::isLineEllipsized))continue
            val text=layout.layoutInput.text.text
            check(layout.getLineEnd(layout.lineCount-1,true)>=text.trimEnd().length) { "$name: abgeschnitten: $text" }
        }
    }
    private fun open(days:Int,look:Look=Look.DARK) {
        settle()
        val now=System.currentTimeMillis()
        val log=if(days<0)emptyList() else pastOf(vm.mind.bank,days,now)
        val today=LocalDate.now().toEpochDay()
        val meta=if(days<0)Meta() else Meta(runs=14,bestSystem=7,rivals=(0..8).toSet(),modules=catalog.take(43).map { it.key }.toSet(),
            sheets=listOf(41,48,55,63,61,74).mapIndexed { i,p->Sheet(Rehearsal.entries[i%2].name,now-(60-i*10)*DAY,p) },
            decks=List(17) { i->(12+i*3/4+i%3).let { n->DeckLog(now-(34-i*2)*DAY,n,if(i==6)n-5 else n,(if(i==6)n-5 else n)*(5+i/4)/10,n*8_500L,i!=6) } },deckCount=16)
        ui.runOnIdle {
            vm.ledger.writableDatabase.execSQL("DELETE FROM log")
            vm.ledger.write(Save(look=look,days=log.map { it.at/DAY }.toSet()-today,meta=meta),log)
            vm.load()
        }
        settle()
        ui.onNode(hasText("Ergebnisse") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).performClick()
        settle()
        ui.onNodeWithText("Statistiken").performClick()
        ui.waitUntil(30000) { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();vm.chronicle?.first===vm.mind && ui.onAllNodesWithTag("statistics").fetchSemanticsNodes().isNotEmpty() }
        settle()
    }
    /** Walks down the whole page and saves every screen of it. */
    private fun walk(name:String,open:Boolean=false) {
        var i=0
        while(i<60) {
            whole("$name $i")
            shot("$name-${i.toString().padStart(2,'0')}.png")
            val page=ui.onNodeWithTag("statistics").fetchSemanticsNode()
            val range=page.config[SemanticsProperties.VerticalScrollAxisRange]
            if(range.value()>=range.maxValue())break
            ui.runOnUiThread { page.config[SemanticsActions.ScrollBy].action!!.invoke(0f,page.size.height*.86f) }
            settle()
            if(open)for(title in listOf("Vergessen","Bewertung","Behalten","Wiederholung","Dein Faktor","Können","Vorhersage","Auswahl","Kartenstapel","Prognose","Was dahintersteckt"))
                if(title !in opened) {
                    val fold=ui.onAllNodes(hasText(title) and hasAnyAncestor(hasTestTag("statistics")))
                    if(fold.fetchSemanticsNodes().isNotEmpty()) { opened+=title;fold.onFirst().performScrollTo().performClick();settle() }
                }
            i++
        }
        check(i in 1..59) { "$i Seiten" }
    }
    private val opened=hashSetOf<String>()

    @Test fun aLongHistoryFillsEveryChart() {
        open(110)
        val c=vm.chronicle!!.second
        // The chart ends where the memory page stands.
        val all=vm.mind.atlas(c.now).fold(Mastery()) { a,b->a+b.mastery }
        check(c.sure==all.sure && c.met==all.sure+all.fading) { "${c.sure}/${c.met} statt $all" }
        walk("Statistiken",true)
        check(opened.size==11) { "$opened" }
    }
    @Test @Config(qualifiers="w320dp-h640dp-port-xhdpi",fontScale=1.3f) fun largeTypeFitsNarrowScreens() { open(40,Look.LIGHT);walk("Statistiken-schmal",true) }
    @Test fun aNewLearnerSeesHowItWorks() {
        open(-1)
        ui.onNodeWithText("So funktioniert es").assertExists()
        ui.onNodeWithText("Lernkalender").assertDoesNotExist()
        walk("Statistiken-leer")
    }
    @Test fun theFirstDayAlreadyDraws() { open(0);walk("Statistiken-Tag-1") }

    /** The page as it scrolls past. Written as single frames with STAGE_FILM, otherwise only a few steps. */
    @Test fun chartsDrawThemselvesWhileScrolling() {
        val film=System.getenv("STAGE_FILM")!=null
        open(110)
        ui.onNodeWithText("Prüfung").performClick()
        settle()
        ui.mainClock.autoAdvance=false
        ui.onNodeWithText("Statistiken").performClick()
        val steps=if(film)760 else 12
        for(i in 0 until steps) {
            ui.mainClock.advanceTimeBy(if(film)32 else 400)
            val t=i.toFloat()/steps
            if(t>.08f)ui.onNodeWithTag("statistics").fetchSemanticsNode().let { page->ui.runOnUiThread { page.config[SemanticsActions.ScrollBy].action!!.invoke(0f,if(film)75f else 500f) } }
            if(film || i%4==3)shot("film-statistiken/%04d.jpg".format(i))
        }
        ui.mainClock.autoAdvance=true
    }
}

class ChronicleTest {
    private val zone=ZoneId.of("Europe/Berlin")
    private fun q(id:String,family:String)=Exercise(id,"IT-Arbeitsplatz","Hardware","A01",2,"AP1","s",family,"test",1,Kind.TERM,"Der ___","Wort $family","",aliases=listOf("Wort $family"))
    private val bank=listOf(q("A","fa"),q("B","fb"),q("C","fc"))
    private fun at(day:String,hour:Int)=LocalDate.parse(day).atTime(hour,30).atZone(zone).toInstant().toEpochMilli()
    private fun a(id:String,at:Long,points:Int=100,origin:String="Quiz",ms:Long=10_000,retry:Boolean=false)=Attempt(id,at,points,ms,true,false,0,origin,retry,mix=.5)

    @Test fun daysFollowTheClockOnTheWall() {
        // Half past midnight in Berlin is still the day before in UTC.
        val log=listOf(a("A",at("2026-10-24",23)),a("B",at("2026-10-25",0),0),a("B",at("2026-10-25",1),100,retry=true),a("C",at("2026-10-26",8),100,"anki",ms=3_600_000))
        val c=Chronicle.of(Mind(bank,log),log,at("2026-10-27",12),zone)
        check(c.days.map { it.total }==listOf(1,2,1))
        check(c.tries==2 && c.right==1) { "Karten und Wiederholungen direkt nach der Lösung zählen nicht als Treffer" }
        check(c.ms==30_000+LONGEST_LOOK && c.hours[23]==1 && c.hours[0]==1 && c.hours[8]==1)
        check(c.answers==listOf(0,3,1,0) && c.met==3 && c.run==1)
        val week=c.slots(7)
        check(week.size==7 && week.sumOf { it.total }==4 && week.last().to==c.today && week.last().total==0 && week.last().rate==null)
        check(c.growth(0).first().let { it.met==0 && it.day==c.days.first().day-1 } && c.growth(0).last().met==3)
        check(c.returning.sum()<=3 && c.spans.sum()==3)
    }
    @Test fun longHistoriesFitTheChart() {
        val start=at("2025-01-10",12)
        for(days in listOf(5,29,30,31,41,42,43,200,209,210,211,400,900)) {
            val log=(0..days).map { a(bank[it%3].id,start+it*DAY) }
            val now=log.last().at+1
            val c=Chronicle.of(Mind(bank,log),log,now,zone)
            val all=c.slots(0)
            check(all.size in 7..42 && all.sumOf { it.total }==log.size) { "$days Tage: ${all.size} Säulen, ${all.sumOf { it.total }} von ${log.size}" }
            check(all.zipWithNext().all { (x,y)->y.from==x.to+1 })
            check(c.heights.size<=92 && c.heights.zipWithNext().all { (x,y)->x.day<y.day && x.met<=y.met })
            check(c.slots(30).size==30 && c.growth(30).first().day>=c.today-31)
        }
    }
    @Test fun nothingYetIsNoProblem() {
        val c=Chronicle.of(Mind(bank,emptyList()),emptyList(),at("2026-12-26",18),zone)
        check(c.total==0 && c.slots(0).isEmpty() && c.growth(0).isEmpty() && c.best==null && c.specimen==null && c.quality.n==0)
    }
    @Test fun everyReviewLastsLonger() {
        val stairs=staircase(1.0)
        check(stairs.zipWithNext().all { (a,b)->b.next>=a.next && b.next<=365 && abs(b.days-a.days-a.next)<1e-9 }) { "$stairs" }
        check(staircase(.5)[0].next<stairs[0].next && staircase(2.0)[0].next>stairs[0].next)
    }
    @Test fun spansReadNaturally() {
        check(listOf(.5,1.0,5.2,15.0,90.0,365.0,900.0).map(::inDays)==listOf("12 Stunden","1 Tag","5 Tage","2 Wochen","3 Monate","1 Jahr","2,5 Jahre"))
        check(lasting(40_000)=="40 s" && lasting(720_000)=="12 min" && lasting(11_520_000)=="3 h 12 min")
        check(ticks(7f)==listOf(5,10) && ticks(60f)==listOf(20,40,60) && ticks(3f)==listOf(1,2,3) && ticks(1200f)==listOf(500,1000,1500)) { "${ticks(7f)} ${ticks(60f)} ${ticks(3f)} ${ticks(1200f)}" }
        check(typeset("a^{2} + b^{x}").text=="a2 + bx")
        check((0..40).all { cascade(it/40f,3,9) in -.01f..1.12f } && cascade(1f,8,9)==1f && cascade(0f,0,9)<=0.01f)
    }
    @Test fun cardsAreCountedOnTheirOwn() {
        val day=at("2026-12-20",10)
        val log=listOf(a("A",day,100,ANKI),a("B",day+20_000,0,ANKI),a("B",day+60_000,100,ANKI,retry=true),a("A",day+DAY,100,ANKI),a("C",day+DAY+9_000,0))
        val c=Chronicle.of(Mind(bank,log),log,day+2*DAY,zone)
        check(c.cards==Shuffled(4,2,3,2)) { "${c.cards}" }
        check(c.tries==1)
        check(c.quality.n==1) { "Karten sind eine Selbsteinschätzung und fehlen in der Prognosegüte" }
    }
}
