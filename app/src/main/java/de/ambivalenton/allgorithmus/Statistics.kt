package de.ambivalenton.allgorithmus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

/*
 * The fourth tab of the results: what the answer log tells about the learner, how the algorithm sees them right now, and
 * how it works. The numbers come from Chronicle.kt, the charts from Charts.kt, the explanations from Workings.kt.
 */

private val dayMonth=DateTimeFormatter.ofPattern("d. MMM",Locale.GERMANY)
private val dayFull=DateTimeFormatter.ofPattern("d. MMMM yyyy",Locale.GERMANY)
private fun date(day:Long)=LocalDate.ofEpochDay(day).format(dayMonth).trimEnd('.')
private fun dated(s:Slot)=if(s.from==s.to)date(s.to) else date(s.from)+" bis "+date(s.to)
internal fun percent(x:Double)="${(x*100).roundToInt()} %"
/** "1.535 Antworten". */
internal fun many(n:Int,one:String,more:String)=number(n.toDouble())+" "+if(n==1)one else more
/** At most [count] places spread evenly over [n]. */
private fun spread(n:Int,count:Int=4)=if(n<=count)(0 until n).toList() else List(count) { (it*(n-1f)/(count-1)).roundToInt() }

/** The time a chart covers. */
private enum class Reach(val title:String,val days:Int) { WEEK("Woche",7), MONTH("Monat",30), ALL("Alles",0) }

@Composable internal fun Statistics(vm:Cabin,modifier:Modifier=Modifier) {
    val c by produceState(vm.chronicle?.takeIf { it.first===vm.mind }?.second,vm.mind) { value=vm.recall() }
    val book=remember { Entrances() }
    val list=rememberLazyListState()
    val shown=c ?: return Box(modifier)
    val deck=remember(shown,vm.state.meta.decks) { deckSize(vm.mind.deckInput(vm.state.meta,vm.state.days,shown.today)) }
    var reach by rememberSaveable { mutableStateOf(Reach.MONTH) }
    LazyColumn(modifier.testTag("statistics").graphicsLayer { compositingStrategy=CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val e=22.dp.toPx()
        if(list.canScrollForward)drawRect(Brush.verticalGradient(listOf(Color.Black,Color.Transparent),size.height-e,size.height),Offset(0f,size.height-e),Size(size.width,e),blendMode=BlendMode.DstIn)
        if(list.canScrollBackward)drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color.Black),0f,e),size=Size(size.width,e),blendMode=BlendMode.DstIn)
    },list,PaddingValues(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        fun block(key:String,content:@Composable ColumnScope.(()->Float)->Unit)=item(key) { Entrance(book,key,content=content) }
        fun heading(text:String)=item("title-$text") { Title(text,21,modifier=Modifier.padding(top=14.dp,start=2.dp).semantics { heading() }) }

        block("time") { k->Total(shown,vm.state,k) }
        if(shown.total>0) {
            item("reach") { Segments(Reach.entries,reach,{ it.title },Iris,40.dp) { reach=it } }
            block("growth") { k->Growth(shown,reach,k) }
            block("activity") { k->Activity(shown,reach,k) }
            if(shown.tries>0)block("rate") { k->Rate(shown,reach,k) }

            heading("Deine Gewohnheiten")
            block("calendar") { k->Days(shown,k) }
            block("clock") { k->Clock(shown,k) }
            if(shown.tries>0)block("records") { Finds(shown) }

            heading("Fächer und Fragen")
            block("subjects") { k->Subjects(shown,k) }
            if(shown.kinds.isNotEmpty())block("kinds") { k->Kinds(shown,k) }

            heading("Dein Gedächtnis")
            block("forgetting") { k->Forgetting(vm.mind.brain,k) }
            block("stairs") { k->Stairs(vm.mind.brain,k) }
            if(shown.spans.sum()>0) {
                block("spans") { k->Lifespans(shown,k) }
                block("returning") { k->Returning(shown,k) }
            }

            if(shown.cards.looks>0) {
                heading("Deine Karten")
                block("cards") { k->Cards(shown.cards,vm.state.meta.deckCount,k) }
                if(vm.state.meta.decks.isNotEmpty())block("decks") { k->Decks(vm.state.meta.decks,k) }
                block("size") { k->NextDeck(deck,k) }
            }

            heading("So schätzt dich der Algorithmus ein")
            block("level") { k->Level(vm.mind.brain,k) }
            if(shown.modules.size>=2)block("modules") { k->Strengths(shown,vm.mind.brain,k) }
            block("aim") { k->Forecasts(shown,k) }
            if(shown.cards.looks>0)block("trust") { k->Honest(vm.mind.brain.trust,k) }
        }
        if(vm.state.meta.sheets.isNotEmpty())block("sheets") { k->Papers(vm.state.meta.sheets,k) }
        if(vm.state.meta.runs>0) {
            heading("Deine Reisen")
            block("flights") { Flights(vm.state.meta) }
        }
        heading("So funktioniert es")
        workings(vm.mind,shown,deck)
    }
}

/** The time spent learning, large, and three counts below. */
@Composable private fun Total(c:Chronicle,s:Save,k:()->Float) {
    val context=LocalContext.current
    val today=rememberToday()
    val open=remember(c) { Playtime.total(context) }
    val since=remember(c) { Playtime.since(context) }
    Tile {
        Label("Zeit an Aufgaben",Haze)
        Digit(lasting((c.ms*settling(k())).toLong()),46)
        if(open>=60_000)Copy("App geöffnet: ${lasting(open)}"+(if(since<today)" seit ${LocalDate.ofEpochDay(since).format(dayFull)}" else " heute"),size=13)
        Spacer(Modifier.height(4.dp))
        for(pair in listOf("Antworten" to c.total,(if(max(c.days.size,s.days.size)==1)"Lerntag" else "Lerntage") to max(c.days.size,s.days.size),(if(c.met==1)"Begriff geübt" else "Begriffe geübt") to c.met,"davon sitzen" to c.sure).chunked(2))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) { for((name,n) in pair)Fact(number((n*settling(k())).toDouble()),name,13.sp,Modifier.weight(1f)) }
    }
}
@Composable private fun Fact(value:String,name:String,size:TextUnit,modifier:Modifier) {
    Column(modifier.semantics(mergeDescendants=true) {}) {
        Digit(value,22)
        OneLine(name,size.value,Haze)
    }
}

@Composable private fun Growth(c:Chronicle,reach:Reach,k:()->Float) {
    val rows=remember(c,reach) { c.growth(reach.days) }
    var pick by remember(rows) { mutableStateOf<Int?>(null) }
    val at=rows[pick ?: rows.lastIndex]
    val marks=remember(rows) { ticks(rows.maxOf { it.met }.toFloat()) }
    val top=marks.last().toFloat()
    val gained=at.sure-rows.first().sure
    Tile {
        ChartHead("Begriffe, die sitzen","${at.sure}",when { pick!=null->"${date(at.day)} · ${at.met} geübt";gained>0->"+$gained in dieser Zeit";else->"von ${at.met} geübten" })
        Curves(listOf(Strand(rows.map { it.met/top },Haze,thin=true),Strand(rows.map { it.sure/top },Sea,wash=true)),marks,
            spread(rows.size).map { it to date(rows[it].day) },k,pick,{ pick=it },"${rows.last().sure} von ${rows.last().met} geübten Begriffen sitzen, am Anfang ${rows.first().sure}")
        Legend(listOf("sitzt" to Sea,"schon geübt" to Haze))
    }
}

@Composable private fun Activity(c:Chronicle,reach:Reach,k:()->Float) {
    val rows=remember(c,reach) { c.slots(reach.days) }
    var pick by remember(rows) { mutableStateOf<Int?>(null) }
    val at=pick?.let { rows[it] }
    val sum=rows.sumOf { it.total }
    val used=Origin.entries.filter { o->rows.any { it.answers[o.ordinal]>0 } }
    Tile {
        ChartHead("Antworten",number((at?.total ?: sum).toDouble()),at?.let { dated(it)+" · "+lasting(it.ms) } ?: ("in "+lasting(rows.sumOf { it.ms })))
        Columns(rows.map { it.answers },Origin.entries.map { it.tone },spread(rows.size).map { it to date(rows[it].from) },k,pick,{ pick=it },"$sum Antworten in dieser Zeit")
        Legend(used.map { o->(if(at!=null)"${o.title} ${at.answers[o.ordinal]}" else o.title) to o.tone })
    }
}

@Composable private fun Rate(c:Chronicle,reach:Reach,k:()->Float) {
    val rows=remember(c,reach) { c.slots(reach.days) }
    var pick by remember(rows) { mutableStateOf<Int?>(null) }
    val at=pick?.let { rows[it] }
    val tries=rows.sumOf { it.tries }
    val mean=if(tries==0)null else rows.sumOf { it.right }.toFloat()/tries
    val shown=if(at!=null)at.rate else mean
    Tile {
        ChartHead("Richtige Antworten",shown?.let { percent(it.toDouble()) } ?: "–",when { at==null->"$tries Antworten";at.tries==0->dated(at);else->"${dated(at)} · ${at.right} von ${at.tries}" })
        Curves(listOf(Strand(rows.map { it.rate },Volt,dots=true)),listOf(50,100),spread(rows.size).map { it to date(rows[it].from) },k,pick,{ pick=it },
            "Im Schnitt ${percent((mean ?: 0f).toDouble())} richtig",unit=" %",level=mean)
        Copy("Gestrichelt: dein Schnitt in dieser Zeit."+(if(c.answers[Origin.CARDS.ordinal]>0)" Karten zählen hier nicht mit, weil du sie selbst bewertest." else ""),size=12)
    }
}

@Composable private fun Days(c:Chronicle,k:()->Float) {
    var pick by remember(c) { mutableStateOf<Long?>(null) }
    val day=pick
    Tile {
        ChartHead("Lernkalender",if(day!=null)"${c.on(day)}" else "${c.days.size}",if(day!=null)"Antworten am ${date(day)}" else if(c.days.size==1)"Lerntag" else "Lerntage")
        Calendar(c,k,pick) { pick=it }
    }
}

@Composable private fun Clock(c:Chronicle,k:()->Float) {
    var pick by remember(c) { mutableStateOf<Int?>(null) }
    val peak=c.hours.indexOf(c.hours.max())
    val h=pick ?: peak
    Tile {
        ChartHead("Wann du lernst","")
        DayClock(c.hours,k,pick,{ pick=it },Modifier.fillMaxWidth(.78f).align(Alignment.CenterHorizontally)) {
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Digit("$h–${h+1} Uhr",17)
                OneLine(if(pick!=null)counted(c.hours[h],"Antwort","Antworten") else "beste Zeit",12f,Haze)
            }
        }
    }
}

/** Single finds of the log: records and terms that stand out. */
@Composable private fun Finds(c:Chronicle) {
    val rows=listOfNotNull(
        c.best?.let { Triple("Stärkster Tag","${it.total} Antworten",LocalDate.ofEpochDay(it.day).format(dayFull)) },
        c.run.takeIf { it>1 }?.let { Triple("Längste Serie","$it richtige","Antworten hintereinander") },
        c.stubborn?.let { Triple("Härteste Nuss",it.term,"${it.value.toInt()} Mal vergessen") },
        c.firm?.let { Triple("Sitzt am festesten",it.term,"hält etwa ${inDays(it.value)}") })
    Tile {
        for((name,value,note) in rows)Row(Modifier.fillMaxWidth().padding(vertical=3.dp).semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Copy(name,Haze,14,Modifier.weight(.8f))
            Column(Modifier.weight(1.2f)) { Copy(value,Milk,15);Copy(note,size=12) }
        }
    }
}

@Composable private fun Subjects(c:Chronicle,k:()->Float) {
    val rows=remember(c) { c.subjects.filter { it.second.terms>0 }.sortedWith(compareByDescending<Pair<String,Mastery>> { it.second.share }.thenByDescending { it.second.seen }.thenBy { it.first }) }
    Tile {
        ChartHead("Fächer","")
        rows.forEachIndexed { i,(name,m)->Bar(name,"${m.sure}/${m.terms}",m.share,subjectTone(name),k,i,rows.size,m.seen,"$name: ${m.sure} von ${m.terms} Begriffen sitzen, ${m.fading} verblasst") }
        Copy("Kräftig: sitzt. Blass: geübt, aber verblasst.",size=12)
    }
}

@Composable private fun Kinds(c:Chronicle,k:()->Float) {
    val rows=remember(c) { c.kinds.entries.sortedByDescending { it.value.rate }.map { it.key to it.value } }
    Tile {
        ChartHead("Fragenarten","")
        rows.forEachIndexed { i,(kind,t)->
            Bar(kind.title,"${percent(t.rate.toDouble())} · ${max(1,(t.ms/t.tries/1000.0).roundToInt())} s",t.rate,Volt,k,i,rows.size,
                spoken="${kind.title}: ${percent(t.rate.toDouble())} richtig, im Schnitt ${(t.ms/t.tries/1000.0).roundToInt()} Sekunden")
        }
        Copy("Anteil richtig und Zeit pro Antwort im Schnitt.",size=12)
    }
}

/** How a fresh memory fades, for the average and for this learner. */
@Composable private fun Forgetting(brain:Brain,k:()->Float) {
    val days=21
    val s=Fsrs.first(3).first
    var pick by remember { mutableStateOf<Int?>(null) }
    val mine=remember(brain) { List(days+1) { Fsrs.retrievability(it.toDouble(),s*brain.hold).toFloat() } }
    val usual=remember { List(days+1) { Fsrs.retrievability(it.toDouble(),s).toFloat() } }
    val d=pick ?: 7
    Tile {
        ChartHead("So schnell vergisst du",percent(mine[d].toDouble()),"nach ${counted(d,"Tag","Tagen")}")
        Curves(listOf(Strand(usual,Haze,thin=true),Strand(mine,Flare)),listOf(50,100),listOf(0 to "heute",7 to "7",14 to "14",21 to "21 Tage"),k,pick,{ pick=it },
            "Nach sieben Tagen weißt du einen neuen Begriff noch mit ${percent(mine[7].toDouble())}",unit=" %",level=Fsrs.RETENTION.toFloat())
        Legend(listOf("du" to Flare,"Durchschnitt" to Haze))
        Copy("Chance, einen Begriff noch zu wissen, den du einmal richtig hattest. Gestrichelt: Ab 80 % kommt er wieder.",size=12)
    }
}

/** The same term over months: every review comes later than the one before. */
@Composable private fun Stairs(brain:Brain,k:()->Float) {
    val rows=remember(brain) { staircase(brain.hold,4) }
    val end=rows.last().let { it.days+it.next*.35 }
    val steps=120
    val curve=remember(rows) { List(steps+1) { i->
        val t=end*i/steps
        rows.last { it.days<=t+1e-9 }.let { Fsrs.retrievability(t-it.days,it.next/Fsrs.interval(1.0)).toFloat() }
    } }
    var pick by remember { mutableStateOf<Int?>(null) }
    val names=rows.map { (it.days/end*steps).roundToInt() to (if(it.days==0.0)"heute" else "Tag ${it.days.roundToInt()}") }
    Tile {
        ChartHead("Jede Wiederholung hält länger",pick?.let { percent(curve[it].toDouble()) }.orEmpty(),pick?.let { "nach "+counted((end*it/steps).roundToInt(),"Tag","Tagen") }.orEmpty())
        Curves(listOf(Strand(curve,Sea,wash=true)),listOf(50,100),names,k,pick,{ pick=it },"Pausen zwischen den Wiederholungen: "+rows.joinToString { inDays(it.next) },unit=" %",level=Fsrs.RETENTION.toFloat(),height=140.dp)
        Copy("Pausen, wenn du einen Begriff jedes Mal weißt: "+rows.map { inDays(it.next) }.distinct().joinToString(", dann ")+"."+if(rows.last().next>=365)" Länger wird keine." else "",size=13)
    }
}

@Composable private fun Lifespans(c:Chronicle,k:()->Float) {
    var pick by remember(c) { mutableStateOf<Int?>(null) }
    val i=pick
    Tile {
        ChartHead("So lange halten deine Begriffe",i?.let { "${c.spans[it]}" }.orEmpty(),i?.let { Spans[it].first }.orEmpty())
        Columns(c.spans.map { listOf(it) },listOf(Sea),listOf("3 Tage","1 Woche","1 Monat","3 Mon.","länger").mapIndexed { n,x->n to x },k,pick,{ pick=it },
            Spans.indices.joinToString { "${Spans[it].first}: ${c.spans[it]}" },height=140.dp)
        Copy("Zeit von der letzten Antwort bis zur nächsten Wiederholung.",size=12)
    }
}

@Composable private fun Returning(c:Chronicle,k:()->Float) {
    var pick by remember(c) { mutableStateOf<Int?>(null) }
    val i=pick
    Tile {
        ChartHead("Was zurückkommt","${if(i!=null)c.returning[i] else c.returning.sum()}",when(i) { null->"in 14 Tagen";0->"jetzt fällig";1->"morgen";else->"am "+date(c.today+i) })
        Columns(c.returning.map { listOf(it) },listOf(Honey),listOf(0 to "heute",7 to date(c.today+7),13 to date(c.today+13)),k,pick,{ pick=it },
            "Heute ${c.returning[0]} Wiederholungen, in den nächsten 14 Tagen ${c.returning.sum()}",height=130.dp)
    }
}

/** The chance to solve something new, by difficulty: tapped or typed. */
@Composable private fun Level(brain:Brain,k:()->Float) {
    val tapped=List(5) { brain.fresh(it+1,0) }
    val typed=List(5) { brain.fresh(it+1,4) }
    var pick by remember { mutableStateOf<Int?>(null) }
    val i=pick ?: 1
    Tile {
        ChartHead("Dein Können bei neuen Fragen",percent(tapped[i]),"${LevelNames[i]}, Auswahl")
        Curves(listOf(Strand(tapped.map { it.toFloat() },Volt,dots=true),Strand(typed.map { it.toFloat() },Ember,dots=true)),listOf(50,100),
            LevelNames.mapIndexed { n,x->n to (if(n==0 || n==4 || n==2)x else "") }.filter { it.second.isNotEmpty() },k,pick,{ pick=it },
            LevelNames.indices.joinToString { "${LevelNames[it]}: ${percent(tapped[it])} mit Auswahl, ${percent(typed[it])} getippt" },unit=" %")
        Legend(listOf("Auswahl"+(if(pick!=null)" ${percent(tapped[i])}" else "") to Volt,"selbst getippt"+(if(pick!=null)" ${percent(typed[i])}" else "") to Ember))
        Copy("Geschätzt aus ${many(brain.answers,"Antwort","Antworten")}. "+(if(brain.answers<50)"Noch liegt viel am Startwert, mit jeder Antwort wird es genauer." else "Gilt für Begriffe, die du noch nie geübt hast."),size=12)
    }
}

@Composable private fun Strengths(c:Chronicle,brain:Brain,k:()->Float) {
    val rows=remember(c) {
        val base=brain.fresh(2,0)
        val n=c.modules.size
        (if(n<=6)c.modules else c.modules.take(3)+c.modules.takeLast(3)).map { (name,ahead)->name to ((brain.fresh(2,0,ahead)-base)*100).roundToInt() }
    }
    Tile {
        ChartHead("Stärker und schwächer als dein Schnitt","")
        Balance(rows,Volt,Ember,k)
        Copy("Abstand in Prozentpunkten bei einer Frage der Stufe „Grundlagen“.",size=12)
    }
}

@Composable private fun Forecasts(c:Chronicle,k:()->Float) {
    val q=c.quality
    Tile {
        ChartHead("Trifft die Vorhersage zu?","")
        if(q.n<NEEDED) {
            Copy("Vor jeder Antwort sagt der Algorithmus voraus, ob du sie weißt. Noch ${counted(NEEDED-q.n,"Antwort","Antworten")}, dann siehst du hier, wie gut er dich kennt.",Milk,15)
        } else {
            Row(Modifier.fillMaxWidth()) {
                Fact(percent(c.predicted),"vorhergesagt",13.sp,Modifier.weight(1f))
                Fact(percent(c.actual),"eingetroffen",13.sp,Modifier.weight(1f))
            }
            Aim(q,k)
            Copy("Je näher die Punkte an der Linie liegen, desto besser kennt er dich. Große Punkte stehen für viele Antworten. Mittlere Abweichung: ${(q.ece*100).roundToInt()} Prozentpunkte bei ${number(q.n.toDouble())} Antworten.",size=12)
        }
    }
}
/** Answers before the quality of the forecasts can be shown. */
private const val NEEDED=30

@Composable private fun Papers(sheets:List<Sheet>,k:()->Float) {
    var pick by remember(sheets) { mutableStateOf<Int?>(null) }
    val rows=sheets.takeLast(12)
    val at=rows[pick?.coerceAtMost(rows.lastIndex) ?: rows.lastIndex]
    val area=Rehearsal.entries.firstOrNull { it.name==at.area }
    val used=Rehearsal.entries.filter { a->rows.any { it.area==a.name } }
    Tile {
        ChartHead("Prüfungsproben","${at.points}",(area?.short ?: "")+" · "+date(java.time.Instant.ofEpochMilli(at.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()))
        Curves(used.map { a->Strand(rows.map { s->if(s.area==a.name)s.points/100f else null },a.tone,dots=true) },listOf(50,100),listOf(0 to "älteste",rows.lastIndex to "neueste").distinctBy { it.first },
            k,pick,{ pick=it },rows.joinToString { "${it.points} Punkte" })
        Legend(used.map { it.short to it.tone })
    }
}

@Composable private fun Cards(c:Shuffled,stacks:Int,k:()->Float) {
    Tile {
        for(pair in listOf((if(c.looks==1)"Karte beantwortet" else "Karten beantwortet") to c.looks,(if(c.terms==1)"Begriff gesehen" else "Begriffe gesehen") to c.terms,
            "Stapel geschafft" to stacks,"auf Anhieb gewusst" to -1).chunked(2))
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                for((name,n) in pair)Fact(if(n<0)percent(c.known/c.asked.coerceAtLeast(1).toDouble()*settling(k())) else number((n*settling(k())).toDouble()),name,13.sp,Modifier.weight(1f))
            }
    }
}

/** The last stacks: how large they were and how much of them was known at the first go. */
@Composable private fun Decks(all:List<DeckLog>,k:()->Float) {
    val rows=remember(all) { all.takeLast(24) }
    var pick by remember(rows) { mutableStateOf<Int?>(null) }
    val at=rows[pick ?: rows.lastIndex]
    val day=java.time.Instant.ofEpochMilli(at.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
    Tile {
        ChartHead("Deine Stapel","${at.known} von ${at.seen}","${date(day)} · ${lasting(at.ms)}")
        Columns(rows.map { listOf(it.known,it.seen-it.known,it.size-it.seen) },listOf(Sea,Ember,Haze),listOf(0 to "älteste",rows.lastIndex to "neuester").distinctBy { it.first }.takeIf { rows.size>1 }.orEmpty(),k,pick,{ pick=it },
            rows.joinToString { "${it.known} von ${it.size} gewusst" },height=130.dp)
        Legend(listOfNotNull("gewusst" to Sea,"nicht gewusst" to Ember,if(rows.any { it.seen<it.size })"abgebrochen" to Haze else null))
    }
}

/** How large the next stack will be, and what pulls it up or down. */
@Composable private fun NextDeck(s:DeckSize,k:()->Float) {
    Tile {
        ChartHead("Dein nächster Stapel","${s.size}","Karten")
        Balance(listOf("Trefferquote ${percent(s.rate)}" to s.skill,"Übungstage" to s.diligence,"Stapel beendet" to s.stamina).map { (name,x)->name to ((x-1)*100).roundToInt() },Volt,Ember,k,"Prozent")
        val plain=s.raw.roundToInt().coerceIn(DECK_MIN,DECK_MAX)
        Copy("Prozent mehr oder weniger als der Grundwert von $DECK_BASE Karten."+
            (if(s.size<plain)(if(s.time<=s.size)" Mehr passt bei deinem Tempo nicht in $DECK_MINUTES Minuten." else " Ein Stapel wächst um höchstens $DECK_STEP Karten auf einmal.") else ""),size=12)
    }
}

/** How far "gewusst" on a card can be trusted. */
@Composable private fun Honest(t:Trust,k:()->Float) {
    Tile {
        ChartHead("Deine Selbsteinschätzung","")
        Bar("Vertrauen",percent(t.factor),t.factor.toFloat(),Volt,k,0,1)
        Copy(if(t.n==0)"Sagst du bei einer Karte „gewusst“, prüft das die nächste Quizfrage zu dem Begriff. So lernt der Algorithmus, wie weit er deinem Urteil folgen kann."
            else "So weit folgt der Algorithmus dir, wenn du „gewusst“ sagst. Von ${t.n} geprüften Karten stimmten ${t.hits.roundToInt()}, erwartet waren ${d1(t.expected)}.",size=12)
    }
}
private fun d1(x:Double)="%.1f".format(java.util.Locale.GERMANY,x)

/** What the flights have brought, as glasses that fill. */
@Composable private fun Flights(m:Meta) {
    Tile {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            val rows=listOf(Triple("Sonnen geweckt",m.rivals.size to 31,Honey),Triple("Module gesehen",m.modules.size to catalog.size,Orchid))
            rows.forEachIndexed { i,(name,n,tone)->
                Column(Modifier.weight(1f).semantics(mergeDescendants=true) {},horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Tank(n.first/n.second.toFloat(),tone,Modifier.fillMaxWidth(.72f).aspectRatio(1f),seed=i*5+2,delay=i*140) {
                        OneLine("${n.first}/${n.second}",17f,NebulaInk,Modifier.padding(horizontal=5.dp),FontWeight.Black,style=numerals.copy(shadow=NebulaShadow))
                    }
                    Copy(name,Milk,13,align=TextAlign.Center)
                }
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Fact("${m.runs}",if(m.runs==1)"Reise" else "Reisen",13.sp,Modifier)
                Fact("${m.bestSystem}",if(m.bestSystem==1)"System weit" else "Systeme weit",12.sp,Modifier)
            }
        }
    }
}
