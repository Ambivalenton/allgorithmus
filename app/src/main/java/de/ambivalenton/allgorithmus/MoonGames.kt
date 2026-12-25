@file:OptIn(ExperimentalLayoutApi::class)

package de.ambivalenton.allgorithmus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/*
 * The screens of the moon games. Each one gets what [deal] prepared and reports its end through
 * finish(success, score, verdict). Nothing here scrolls: rows share the height with weights.
 */

/** The answer that ended a game: whether it was right and what is worth knowing about it. */
internal data class LastAnswer(val ok:Boolean,val solution:String,val count:Int)
/**
 * [last] is set when the end of the game does not say how the last answer was. Then the answer gets its own feedback
 * first and the verdict follows with the next tap: a won game never makes a wrong answer look right.
 */
internal data class GameEnd(val success:Boolean,val score:Int,val detail:String,val last:LastAnswer?=null)

/** Quiz and moon games share the same footer. Reserve its space so it never covers a solution. */
@Composable internal fun ColumnScope.GameBoard(play:Play?,seed:Int,pilot:Pilot,tag:String,action:String,skip:String,
    ready:Boolean,rewards:(Int)->List<String> = { emptyList() },advance:(Boolean,Int)->Unit) {
    val fx=LocalSound.current
    var end by remember(seed,play) { mutableStateOf<GameEnd?>(null) }
    // The feedback on the last answer has been read; the verdict of the whole game may follow.
    var read by remember(seed,play) { mutableStateOf(false) }
    // A game that hands over its last answer has already sounded for it.
    val close:(GameEnd)->Unit={ if(end==null) { end=it;if(it.last==null)fx.finishGame(it.success) } }
    val finish:(Boolean,Int,String)->Unit={ ok,score,detail->close(GameEnd(ok,score,detail)) }
    val result=end
    Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
        val frozen=result!=null
        key(seed,play) {
            when(play) {
                null->Text("Dieses Spiel braucht den KDM-Katalog.",color=Milk,fontSize=15.sp)
                is MatchPlay->MatchGame(play,frozen,finish)
                is MemoryPlay->MemoryGame(play,seed,frozen,finish)
                is ForgePlay->ForgeGame(play,seed,frozen,pilot,close)
                is RushPlay->RushGame(play,frozen,finish)
                is LadderPlay->LadderGame(play,seed,frozen,finish)
                is SeriesPlay->SeriesGame(play,frozen,pilot,close)
                is FormulaPlay->FormulaGame(play,frozen,finish)
                is BinsPlay->BinsGame(play,frozen,close)
                is CodePlay->CodeGame(play,frozen,finish)
                is RackPlay->RackGame(play,frozen,finish)
            }
        }
    }
    if(result==null && play!=null) {
        Ghost(skip,3,Haze,ready) { if(end==null)advance(false,-1) }
        return
    }
    val last=result?.last
    if(last!=null && !read) {
        StepFeedback(last.ok,last.solution,pilot,last.count-1,"Zum Ergebnis") {
            if(!read) {
                read=true
                // A lost game after a wrong answer has had its sound.
                if(result.success || last.ok)fx.finishGame(result.success) else fx.cue(Cue.TAP)
            }
        }
        return
    }
    val next={ advance(result?.success==true,result?.score ?: -1) }
    if(result!=null)key(seed,result) {
        val ok=result.success
        val title=if(ok)cheer(seed,result.detail.contains("ohne Fehler")) else "Nicht geschafft"
        val chips=remember(result) { if(ok)rewards(result.score) else emptyList() }
        GameBubble(title,result.detail,ok,pilot,if(ok)Mood.CHEER else Mood.SAD,action,
            Modifier.testTag("$tag-verdict"),chips,ready,next)
    }
    Action(action,ready,if(tag=="moon")Iris else Sea,3,Modifier.testTag("$tag-next"),click=next)
}

/** Both taps advance the same step. The caller checks that the verdict is still current. */
@Composable private fun StepFeedback(ok:Boolean,detail:String,pilot:Pilot,index:Int,action:String="Nächste Aufgabe",next:()->Unit) {
    // The button takes its room first: with a large font on a small screen the solution scrolls instead of pushing it away.
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f,false).softScroll(rememberScrollState())) {
            GameBubble(if(ok)"Richtig!" else "Nicht ganz",detail,ok,pilot,answerMood(ok,false,index+1),
                action,Modifier.testTag("ask-solution"),advance=next)
        }
        Action(action,true,Sea,3,Modifier.testTag("next"),click=next)
    }
}

/** The tasks a mini game of the quiz deals; null when a term game finds no catalog. */
internal fun quizPlay(spec:MoonSpec,lex:List<Entry>,subjects:Set<String>,seed:Int,book:Wordbook):Play? {
    if(!spec.game.ready(lex,book))return null
    val subject=Subject.entries.filter { it.title in subjects }.randomOrNull(Random(seed))
    return deal(spec,lex,subject,seed,book)
}
internal val Round.gameSeed get()=seed*31+played*7919

/**
 * A mini game inside a quiz round: between the questions when mixed, one after another in a round of games. It
 * counts for the round only. The verdict stays until the learner goes on.
 */
@Composable fun QuizGame(vm:Cabin,r:Round) {
    val spec=r.nextGame ?: MoonSpec(MoonGame.SORT,1)
    val lex=remember(vm.mind.bank.size) { lexicon(vm.mind.bank) }
    val seed=r.gameSeed
    val play=remember(r.seed,r.played) { quizPlay(spec,lex,vm.filter.subjects,seed,vm.words) }
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    val only=r.ids.isEmpty()
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(if(tight)8.dp else 10.dp)) {
        Column {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Label((if(only)"Minispiel" else "Zwischenspiel")+" ${r.played+1} von ${r.breaks.size}",Iris)
                Level(spec.level)
            }
            Title(spec.game.title,if(tight)20 else 24)
            if(!tight)Text(spec.game.text,color=Haze,fontSize=13.sp,lineHeight=17.sp)
        }
        GameBoard(play,seed,vm.state.voyage?.pilot ?: Pilot.LUNA,"game","Weiter","Überspringen",!vm.busy) { ok,_->
            if(vm.state.round==r)vm.gameDone(ok)
        }
    }
}

private enum class CellState { IDLE, SELECTED, LINKED, WRONG, SHOWN }

/** A tappable card with a quiet nebula that lights up when chosen. */
@Composable private fun GameCell(text:String,state:CellState,tint:Color,tag:String,term:Boolean,modifier:Modifier=Modifier,click:()->Unit) {
    val fx=LocalSound.current
    val color=if(state==CellState.WRONG)Rose else tint
    val shift=remember { Animatable(0f) }
    LaunchedEffect(state) {
        if(state==CellState.WRONG)for(x in listOf(8f,-7f,5f,-3f,0f))shift.animateTo(x,tween(45))
    }
    Box(modifier.offset { IntOffset(shift.value.dp.roundToPx(),0) }
        .choice(state==CellState.SELECTED || state==CellState.LINKED || state==CellState.WRONG,color,16.dp,tag.hashCode() and 63)
        .clickable(enabled=state==CellState.IDLE || state==CellState.SELECTED,role=Role.Button) { fx.cue(if(state==CellState.SELECTED)Cue.UNCHOOSE else Cue.CHOOSE);click() }
        .semantics { selected=state==CellState.SELECTED || state==CellState.LINKED }
        .testTag(tag).padding(horizontal=10.dp,vertical=6.dp),contentAlignment=Alignment.Center) {
        if(term)FitWords(text,NebulaInk,16f,10f,2,weight=FontWeight.Bold,align=TextAlign.Center)
        else FitWords(text,NebulaInk,13.5f,8f,3,align=TextAlign.Center)
    }
}

/** The allowed mistakes as dots: filled ones are used up. With none allowed, a short note says so. */
@Composable internal fun Misses(used:Int,allowed:Int,label:String="Fehler",tint:Color=Rose) {
    if(allowed<=0) { Text("Fehlerfrei lösen",color=Haze,fontSize=12.sp);return }
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp),
        modifier=Modifier.semantics(mergeDescendants=true) { contentDescription="$label: ${used.coerceAtMost(allowed)} von $allowed" }) {
        Text(label,color=Haze,fontSize=12.sp)
        val haze=Haze
        repeat(allowed) { i->
            Canvas(Modifier.size(9.dp)) {
                if(i<used)drawCircle(tint) else drawCircle(haze.copy(.6f),style=Stroke(1.2.dp.toPx()))
            }
        }
    }
}

/** A question or task in its frame. */
@Composable private fun Frame(modifier:Modifier=Modifier,body:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(18.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(Panel.copy(.7f)).border(1.dp,Hairline,shape).padding(horizontal=14.dp,vertical=10.dp),
        verticalArrangement=Arrangement.spacedBy(6.dp),content=body)
}

/** The leading question of a game, large in a glowing nebula frame. */
@Composable private fun Question(text:String,tag:String) {
    Box(Modifier.fillMaxWidth().heightIn(min=56.dp).choice(true,Iris,20.dp,seedOf(text)).semantics { heading() }.testTag(tag)
        .padding(horizontal=16.dp,vertical=10.dp),contentAlignment=Alignment.Center) {
        FitWords(text,NebulaInk,20f,14f,2,weight=FontWeight.Bold,align=TextAlign.Center)
    }
}

@Composable private fun Hint(text:String,modifier:Modifier=Modifier)=
    Text(text,color=Milk,fontSize=13.sp,lineHeight=17.sp,modifier=modifier)

// ---- Connect ----------------------------------------------------------------------------------

/**
 * Two columns: the left side in order, the right side shuffled. A cable joins a left card to the right card chosen
 * for it. More mistakes than allowed and the game ends with the right cables shown.
 */
@Composable fun MatchGame(play:MatchPlay,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val n=play.left.size
    // order[j] is the left card whose partner stands at row j on the right.
    val order=remember(play) { play.left.indices.shuffled(Random(play.hashCode())) }
    val links=remember(play) { mutableStateMapOf<Int,Int>() }
    var left by remember(play) { mutableIntStateOf(-1) }
    var right by remember(play) { mutableIntStateOf(-1) }
    var wrong by remember(play) { mutableStateOf<Pair<Int,Int>?>(null) }
    var misses by remember(play) { mutableIntStateOf(0) }
    var revealed by remember(play) { mutableStateOf(false) }
    val tint=Sea
    val fx=LocalSound.current
    fun judge() {
        if(left<0 || right<0 || frozen || wrong!=null)return
        if(order[right]==left) {
            links[left]=right
            if(links.size==n)finish(true,n,if(misses==0)"Alle $n Verbindungen stimmen, ohne Fehler." else "Alle $n Verbindungen stimmen.")
            else fx.cue(Cue.LINK,haptic=false)
        } else {
            wrong=left to right
            misses++
            if(misses<=play.misses)fx.answer(false)
        }
        left=-1;right=-1
    }
    LaunchedEffect(wrong) {
        if(wrong==null)return@LaunchedEffect
        delay(450)
        wrong=null
        if(misses>play.misses && !revealed) { revealed=true;finish(false,links.size,"Zu viele Fehler. Die richtigen Verbindungen sind jetzt markiert.") }
    }
    val line=tint
    val miss=Rose
    val faint=Haze
    val share=if(play.wordy).4f else .55f
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Hint(play.hint,Modifier.weight(1f))
            Misses(misses,play.misses)
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.weight(share).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                for(i in 0 until n) {
                    val state=when {
                        wrong?.first==i->CellState.WRONG
                        i in links || revealed->CellState.LINKED
                        left==i->CellState.SELECTED
                        frozen->CellState.SHOWN
                        else->CellState.IDLE
                    }
                    GameCell(play.left[i],state,tint,"match-left-$i",play.wordy,Modifier.fillMaxWidth().weight(1f)) { left=if(left==i)-1 else i;judge() }
                }
            }
            Canvas(Modifier.width(26.dp).fillMaxHeight()) {
                val gap=8.dp.toPx()
                val cell=(size.height-gap*(n-1))/n
                fun y(i:Int)=i*(cell+gap)+cell/2
                val shown=if(revealed)(0 until n).associateWith { i->order.indexOf(i) } else links
                for((i,j) in shown) {
                    val a=Offset(0f,y(i))
                    val z=Offset(size.width,y(j))
                    val path=Path().apply { moveTo(a.x,a.y);cubicTo(size.width*.55f,a.y,size.width*.45f,z.y,z.x,z.y) }
                    val c=if(i in links)line else faint
                    drawPath(path,c.copy(.9f),style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round))
                    drawCircle(c,3.dp.toPx(),a)
                    drawCircle(c,3.dp.toPx(),z)
                }
                wrong?.let { (i,j)->
                    drawLine(miss,Offset(0f,y(i)),Offset(size.width,y(j)),2.dp.toPx(),StrokeCap.Round,
                        PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),4.dp.toPx())))
                }
            }
            Column(Modifier.weight(1f-share).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                for(j in 0 until n) {
                    val state=when {
                        wrong?.second==j->CellState.WRONG
                        order[j] in links || revealed->CellState.LINKED
                        right==j->CellState.SELECTED
                        frozen->CellState.SHOWN
                        else->CellState.IDLE
                    }
                    GameCell(play.right[order[j]],state,tint,"match-right-$j",!play.wordy,Modifier.fillMaxWidth().weight(1f)) {
                        right=if(right==j)-1 else j;judge()
                    }
                }
            }
        }
    }
}

// ---- Memory -----------------------------------------------------------------------------------

/** Face-down cards, terms and their meanings. Two at a time; a matching pair stays open. */
@Composable fun MemoryGame(play:MemoryPlay,seed:Int,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val n=play.pairs.size
    // Card c shows the term of pair c/2 when c is even, its meaning when odd.
    val deck=remember(play,seed) { (0 until n*2).shuffled(Random(seed)) }
    val found=remember(play) { mutableStateListOf<Int>() }
    val open=remember(play) { mutableStateListOf<Int>() }
    var tries by remember(play) { mutableIntStateOf(0) }
    var revealed by remember(play) { mutableStateOf(false) }
    val limit=play.tries
    val fx=LocalSound.current
    LaunchedEffect(open.size) {
        if(open.size<2)return@LaunchedEffect
        val (a,b)=open[0] to open[1]
        tries++
        if(a/2==b/2) {
            found+=a/2
            open.clear()
            if(found.size==n)finish(true,n,"Alle Paare gefunden, in $tries Versuchen.")
            else fx.cue(Cue.LINK,haptic=false)
        } else {
            if(tries<limit)fx.answer(false)
            delay(900)
            open.clear()
            if(tries>=limit) { revealed=true;finish(false,found.size,"Die Versuche sind aufgebraucht. ${found.size} von $n Paaren gefunden.") }
        }
    }
    val tint=Honey
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Hint("Finde zu jedem Begriff seine Bedeutung.",Modifier.weight(1f))
            Text("Versuch ${(tries+if(open.size==1)1 else 0).coerceAtMost(limit)} von $limit",color=Haze,fontSize=12.sp)
        }
        for(row in deck.chunked(2)) {
            Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                for(card in row) {
                    val face=card/2 in found || card in open || revealed
                    val (term,meaning)=play.pairs[card/2]
                    MemoryCard(if(card%2==0)term else meaning,card%2==0,face,card/2 in found,tint,"pair-$card",
                        Modifier.weight(1f).fillMaxHeight()) {
                        if(!frozen && !face && open.size<2)open+=card
                    }
                }
            }
        }
    }
}
@Composable private fun MemoryCard(text:String,term:Boolean,face:Boolean,matched:Boolean,tint:Color,tag:String,modifier:Modifier,click:()->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val turn by animateFloatAsState(if(face)180f else 0f,if(calm)snap() else tween(320,easing=FastOutSlowInEasing),label="Karte")
    val shape=RoundedCornerShape(16.dp)
    val back=Panel
    val haze=Haze
    Box(modifier.graphicsLayer { rotationY=turn;cameraDistance=12*density }
        .clickable(enabled=!face,role=Role.Button) { fx.cue(Cue.CARD_PICK);click() }
        .semantics { contentDescription=if(face)text else "Verdeckte Karte" }.testTag(tag)) {
        if(turn<90f) {
            Box(Modifier.fillMaxSize().clip(shape).background(back).border(1.dp,Hairline,shape).drawBehind {
                // The back of a card: a small moon with craters.
                val c=center
                val r=size.minDimension*.18f
                drawCircle(haze.copy(.25f),r,c)
                drawCircle(haze.copy(.35f),r*.28f,c+Offset(-r*.3f,r*.2f))
                drawCircle(haze.copy(.3f),r*.18f,c+Offset(r*.38f,-r*.25f))
            })
        } else {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationY=180f }.choice(true,if(matched)tint else Iris,16.dp,tag.hashCode() and 63)
                .padding(horizontal=10.dp,vertical=4.dp),contentAlignment=Alignment.Center) {
                if(term)FitWords(text,NebulaInk,16f,10f,2,weight=FontWeight.Bold,align=TextAlign.Center)
                else FitWords(text,NebulaInk,13.5f,8f,3,align=TextAlign.Center)
            }
        }
    }
}

// ---- Letters ----------------------------------------------------------------------------------

/**
 * The meaning is given, the term lies in shuffled letters. A letter goes into the next free slot, a slot gives
 * its letter back. Two attempts per word; [ForgePlay.need] solved words win.
 */
@Composable internal fun ForgeGame(play:ForgePlay,seed:Int,frozen:Boolean,pilot:Pilot,finish:(GameEnd)->Unit) {
    val items=play.words
    var word by remember(play) { mutableIntStateOf(0) }
    var solved by remember(play) { mutableIntStateOf(0) }
    var attempts by remember(play) { mutableIntStateOf(0) }
    var state by remember(play) { mutableStateOf(CellState.IDLE) }
    val entry=items.getOrNull(word) ?: items.last()
    val letters=remember(play,word) { forgeLetters(entry.term,seed+word) }
    val placed=remember(play,word) { mutableStateListOf<Int>() }
    val fx=LocalSound.current
    LaunchedEffect(placed.size,word) {
        if(frozen || placed.size<letters.size || state!=CellState.IDLE)return@LaunchedEffect
        val guess=placed.map { letters[it] }.joinToString("")
        val correct=guess.equals(entry.term,ignoreCase=true)
        if(correct) {
            state=CellState.LINKED
            solved++
        } else {
            attempts++
            state=if(attempts>=2)CellState.SHOWN else CellState.WRONG
        }
        if(state==CellState.WRONG) {
            fx.answer(false)
            delay(650)
            placed.clear()
            state=CellState.IDLE
            return@LaunchedEffect
        }
        fx.answer(correct)
        if(word==items.lastIndex) {
            val ok=solved>=play.need
            val summary=if(ok)"$solved von ${items.size} Begriffen richtig zusammengesetzt." else "$solved von ${items.size} Begriffen richtig. ${play.need} waren nötig."
            finish(GameEnd(ok,solved,summary,LastAnswer(correct,"Gesucht war „${entry.term}“.",word+1)))
        }
    }
    val shift=remember { Animatable(0f) }
    LaunchedEffect(state) { if(state==CellState.WRONG)for(x in listOf(9f,-8f,6f,-3f,0f))shift.animateTo(x,tween(45)) }
    val slotTint=when(state) { CellState.LINKED->Sea; CellState.WRONG,CellState.SHOWN->Rose; else->Milk }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Text("Begriff ${word+1} von ${items.size} · ${play.need} nötig",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(attempts,2,"Versuche")
        }
        Frame { Text(entry.meaning,color=Milk,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold) }
        // After the last attempt the learner's own letters stay, red where they were wrong; the solution has its own row.
        val missed=state==CellState.SHOWN
        if(missed)Label("Deine Antwort",Rose)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val n=letters.size
            val cell=minOf(36.dp,(maxWidth-4.dp*(n-1))/n)
            Row(Modifier.fillMaxWidth().offset { IntOffset(shift.value.dp.roundToPx(),0) },horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally)) {
                for(i in 0 until n) {
                    val own=placed.getOrNull(i)?.let { letters[it] }
                    val tint=if(missed && own==entry.term[i].uppercaseChar())Milk else slotTint
                    LetterSlot(own?.toString() ?: "",tint,cell,Modifier.testTag("slot-$i"),!frozen && state==CellState.IDLE && i<placed.size) {
                        fx.cue(Cue.ERASE_KEY);placed.removeAt(i)
                    }
                }
            }
        }
        if(missed) {
            Label("Richtige Lösung",Sea)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val n=letters.size
                val cell=minOf(36.dp,(maxWidth-4.dp*(n-1))/n)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally)) {
                    entry.term.forEachIndexed { i,c->LetterSlot(c.uppercaseChar().toString(),Sea,cell,Modifier.testTag("solution-$i")) }
                }
            }
        }
        if(state==CellState.SHOWN || state==CellState.LINKED) {
            Spacer(Modifier.weight(1f))
            if(!frozen)key(word) {
                val current=word
                StepFeedback(state==CellState.LINKED,"Gesucht war „${entry.term}“.",pilot,word,"Nächster Begriff") {
                    if(current==word && current<items.lastIndex) {
                        word++
                        attempts=0
                        state=CellState.IDLE
                    }
                }
            }
            return@Column
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Up to twelve letters in at most two rows.
            val perRow=if(letters.size<=6)letters.size else (letters.size+1)/2
            val size=minOf(46.dp,(maxWidth-8.dp*(perRow-1))/perRow)
            FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalArrangement=Arrangement.spacedBy(8.dp),
                maxItemsInEachRow=perRow) {
                letters.forEachIndexed { i,c->
                    val used=i in placed
                    Box(Modifier.size(size).alpha(if(used).25f else 1f).choice(false,Honey,14.dp,i*13+word)
                        .clickable(enabled=!frozen && !used && state==CellState.IDLE,role=Role.Button) { fx.cue(Cue.WRITE_KEY);placed+=i }
                        .semantics { contentDescription="Buchstabe $c" }.testTag("letter-$i"),contentAlignment=Alignment.Center) {
                        Text(c.toString(),color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=(size.value*.43f).sp)
                    }
                }
            }
        }
    }
}

@Composable private fun LetterSlot(letter:String,tint:Color,cell:androidx.compose.ui.unit.Dp,modifier:Modifier=Modifier,enabled:Boolean=false,click:()->Unit={}) {
    val s=RoundedCornerShape(8.dp)
    Box(Modifier.width(cell).height(cell*1.25f).clip(s).background(Night.copy(.5f)).border(1.5.dp,tint.copy(if(letter.isEmpty()).25f else .8f),s)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).then(modifier),contentAlignment=Alignment.Center) {
        Text(letter,color=tint,fontWeight=FontWeight.Bold,fontSize=(cell.value*.5f).sp,maxLines=1)
    }
}

// ---- Lightning round --------------------------------------------------------------------------

/** A term and a meaning: right or not? As many answers as possible before the time runs out. */
@Composable fun RushGame(play:RushPlay,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val cards=play.cards
    val seconds=play.seconds
    var started by remember(play) { mutableStateOf(false) }
    var left by remember(play) { mutableIntStateOf(seconds*10) }
    var index by remember(play) { mutableIntStateOf(0) }
    var right by remember(play) { mutableIntStateOf(0) }
    var flash by remember(play) { mutableStateOf<Boolean?>(null) }
    val fx=LocalSound.current
    var over by remember(play) { mutableStateOf(false) }
    fun stop() {
        if(over)return
        over=true
        finish(right>0,right,if(right>0)"$right richtig in $seconds Sekunden." else "Keine richtige Antwort. Diesmal keine Belohnung.")
    }
    LaunchedEffect(started) {
        if(!started)return@LaunchedEffect
        while(left>0 && !over) { delay(100);left-- }
        // An answer given just before the end still shows whether it was right; the flash then ends the round.
        if(flash==null)stop()
    }
    fun answer(says:Boolean) {
        if(!started || over || frozen || flash!=null || left<=0)return
        val ok=cards[index].third==says
        if(ok)right++
        flash=ok
        if(ok)fx.cue(Cue.LINK) else fx.answer(false)
    }
    LaunchedEffect(flash) {
        if(flash==null)return@LaunchedEffect
        delay(380)
        flash=null
        if(index>=cards.lastIndex || left<=0)stop() else index++
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Text("$right richtig",color=Sea,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Digit("${(left+9)/10} s",18,if(left<=50)Rose else Honey,Modifier.semantics { contentDescription="${(left+9)/10} Sekunden übrig" })
        }
        Question("Passt die Bedeutung zum Begriff?","blitz-question")
        val sea=Sea
        val track=Haze.copy(.2f)
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            drawRoundRect(track,cornerRadius=CornerRadius(size.height/2))
            drawRoundRect(sea,size=Size(size.width*left/(seconds*10f),size.height),cornerRadius=CornerRadius(size.height/2))
        }
        val tone=when(flash) { true->Sea; false->Rose; null->Iris }
        val lit=flash!=null
        Column(Modifier.fillMaxWidth().weight(1f).choice(lit,tone,22.dp,index*31+11).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally) {
            if(!started) {
                Text("$seconds Sekunden, so viele Antworten wie möglich. Jede richtige zählt.",color=Milk,
                    fontSize=15.sp,lineHeight=21.sp,textAlign=TextAlign.Center)
            } else {
                val (term,meaning,_)=cards[index]
                FitWords(term,if(lit)NebulaInk else Milk,24f,16f,2,Modifier.testTag("blitz-term"),weight=FontWeight.Bold,align=TextAlign.Center)
                FitWords(meaning,if(lit)NebulaInk else Haze,17f,12f,4,align=TextAlign.Center)
            }
        }
        if(!started)Action("Blitzrunde starten",!frozen,Honey,23,Modifier.testTag("blitz-start")) { started=true }
        else Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { Action("Stimmt nicht",!over && !frozen,Rose,-1,Modifier.testTag("blitz-no")) { answer(false) } }
            Box(Modifier.weight(1f)) { Action("Stimmt",!over && !frozen,Sea,-1,Modifier.testTag("blitz-yes")) { answer(true) } }
        }
    }
}

// ---- Order ------------------------------------------------------------------------------------

/**
 * Slots from top to bottom on the left, the shuffled items on the right. The tapped item goes into the next free
 * slot if it belongs there; otherwise it shakes and counts as a mistake.
 */
@Composable fun LadderGame(play:LadderPlay,seed:Int,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val n=play.items.size
    val pool=remember(play,seed) {
        var p=play.items.indices.shuffled(Random(seed))
        if(p==play.items.indices.toList())p=p.reversed()
        p
    }
    val placed=remember(play) { mutableStateListOf<Int>() }
    var wrong by remember(play) { mutableStateOf<Int?>(null) }
    var misses by remember(play) { mutableIntStateOf(0) }
    var revealed by remember(play) { mutableStateOf(false) }
    val fx=LocalSound.current
    fun tap(i:Int) {
        if(frozen || revealed || wrong!=null)return
        if(i==placed.size) {
            placed+=i
            if(placed.size==n)finish(true,n,if(misses==0)"Die Reihenfolge stimmt, ohne Fehler." else "Die Reihenfolge stimmt.")
            else fx.cue(Cue.LINK,haptic=false)
        } else {
            wrong=i
            misses++
            if(misses<=play.misses)fx.answer(false)
        }
    }
    LaunchedEffect(wrong) {
        if(wrong==null)return@LaunchedEffect
        delay(500)
        wrong=null
        if(misses>play.misses && !revealed) { revealed=true;finish(false,placed.size,"Zu viele Fehler. So lautet die richtige Reihenfolge.") }
    }
    val tint=Sea
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Text(play.title,color=Milk,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Misses(misses,play.misses)
        }
        Hint("Tippe rechts, was auf den nächsten freien Platz gehört.")
        Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                for(k in 0 until n) {
                    val filled=k<placed.size
                    val next=k==placed.size && !revealed && !frozen
                    Row(Modifier.fillMaxWidth().weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        Text(play.labels.getOrElse(k) { "" },color=Haze,fontSize=12.sp,style=digits,textAlign=TextAlign.End,modifier=Modifier.width(16.dp))
                        Slot(if(filled || revealed)play.items[k] else "",filled,next,"ladder-slot-$k",Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                for(i in pool) {
                    val used=i<placed.size || revealed
                    if(used)Spacer(Modifier.fillMaxWidth().weight(1f))
                    else GameCell(play.items[i],if(wrong==i)CellState.WRONG else if(frozen)CellState.SHOWN else CellState.IDLE,tint,"ladder-item-$i",false,
                        Modifier.fillMaxWidth().weight(1f)) { tap(i) }
                }
            }
        }
    }
}

/** A place for one item: dashed while empty, the next free one outlined. */
@Composable private fun Slot(text:String,filled:Boolean,next:Boolean,tag:String,modifier:Modifier=Modifier) {
    val shape=RoundedCornerShape(12.dp)
    val edge=when { filled->Sea; next->Honey; else->Haze.copy(.45f) }
    Box(modifier.clip(shape).background(if(filled)Sea.copy(.16f) else Night.copy(.35f))
        .then(if(filled || text.isNotEmpty())Modifier.border(1.dp,edge.copy(.7f),shape) else Modifier.dashed(edge,12.dp))
        .testTag(tag).padding(horizontal=8.dp,vertical=2.dp),contentAlignment=Alignment.CenterStart) {
        if(text.isNotEmpty())FitWords(text,if(filled)Milk else Haze,14f,9.5f,2,weight=FontWeight.SemiBold)
    }
}

private fun Modifier.dashed(color:Color,corner:Dp)=drawBehind {
    val w=1.3.dp.toPx()
    drawRoundRect(color,topLeft=Offset(w/2,w/2),size=Size(size.width-w,size.height-w),cornerRadius=CornerRadius(corner.toPx()),
        style=Stroke(w,pathEffect=PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),4.dp.toPx()))))
}

// ---- Tasks ------------------------------------------------------------------------------------

/**
 * Tasks one after another: choose an answer, type a number or set bits and digits. After each answer the solution
 * path stays on screen, after the last one as well. More mistakes than [SeriesPlay.asks] minus [SeriesPlay.need] end the game.
 */
@Composable internal fun SeriesGame(play:SeriesPlay,frozen:Boolean,pilot:Pilot,finish:(GameEnd)->Unit) {
    val n=play.asks.size
    val allowed=n-play.need
    var index by remember(play) { mutableIntStateOf(0) }
    var right by remember(play) { mutableIntStateOf(0) }
    var wrongs by remember(play) { mutableIntStateOf(0) }
    var verdict by remember(play) { mutableStateOf<Boolean?>(null) }
    val fx=LocalSound.current
    val ask=play.asks[index]
    fun answer(ok:Boolean) {
        if(verdict!=null || frozen)return
        verdict=ok
        if(ok)right++ else wrongs++
        fx.answer(ok)
        val last=LastAnswer(ok,ask.solution,index+1)
        when {
            wrongs>allowed->finish(GameEnd(false,right,"Zu viele Fehler. $right von $n richtig.",last))
            index==n-1->finish(GameEnd(true,right,if(right==n)"Alle $n Aufgaben richtig." else "$right von $n Aufgaben richtig.",last))
        }
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Text("Aufgabe ${index+1} von $n",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(wrongs,allowed)
        }
        Frame {
            // On a small screen a large system font grows less here, or no room is left for the number pad below.
            val config=androidx.compose.ui.platform.LocalConfiguration.current
            val k=if(config.screenHeightDp<720)min(1f,(if(ask is FigureAsk)1f else 1.1f)/config.fontScale) else 1f
            Text(ask.prompt,color=Milk,fontSize=(14*k).sp,lineHeight=(19*k).sp)
            val big=(when { ask.shown.length>14->24; ask.shown.length>8->28; else->34 })*k
            // Long addresses shrink to one line, sentences may take two.
            BasicText(glued(ask.shown),Modifier.fillMaxWidth().testTag("ask-shown"),numerals.copy(color=Honey,fontWeight=FontWeight.Bold,
                fontSize=(big*.86f).sp,lineHeight=1.15.em,letterSpacing=(-big*.03f).sp),maxLines=if(' ' in ask.shown)2 else 1,
                autoSize=TextAutoSize.StepBased(7.sp,(big*.86f).sp,.5.sp))
        }
        Box(Modifier.fillMaxWidth().weight(1f)) {
            key(index) {
                when(ask) {
                    is PickAsk->PickInput(ask,verdict,frozen) { answer(it==ask.answer) }
                    is FigureAsk->FigureInput(ask,verdict,frozen) { answer(ask.accepts(it)) }
                    is DialAsk->DialInput(ask,verdict,frozen) { answer(it==ask.answer) }
                }
            }
        }
        val v=verdict
        if(v!=null && !frozen)key(index) {
            val current=index
            StepFeedback(v,ask.solution,pilot,index) {
                if(verdict!=null && current==index && current<n-1) {
                    verdict=null
                    index++
                }
            }
        }
    }
}

/** Two or four answers; the tap is the answer. Afterwards the right one is green and a wrong choice red. */
@Composable private fun PickInput(ask:PickAsk,verdict:Boolean?,frozen:Boolean,choose:(Int)->Unit) {
    var chosen by remember(ask) { mutableIntStateOf(-1) }
    val wide=ask.options.size<=2 || ask.options.any { it.length>16 }
    val columns=if(ask.options.size<=2)2 else if(wide)1 else 2
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        ask.options.indices.chunked(columns).forEach { row->
            Row(Modifier.fillMaxWidth().weight(1f,fill=false).heightIn(min=40.dp,max=64.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                for(i in row) {
                    val shown=verdict!=null
                    val tint=when { shown && i==ask.answer->Sea; shown && i==chosen->Rose; else->Iris }
                    val on=chosen==i || (shown && i==ask.answer)
                    Box(Modifier.weight(1f).fillMaxHeight().choice(on,tint,16.dp,i*17+3)
                        .clickable(enabled=!shown && !frozen,role=Role.Button) { chosen=i;choose(i) }
                        .semantics { selected=on }.testTag("option-$i").padding(horizontal=10.dp,vertical=4.dp),contentAlignment=Alignment.Center) {
                        FitWords(ask.options[i],NebulaInk,18f,8f,2,weight=FontWeight.Bold,align=TextAlign.Center)
                    }
                }
            }
        }
    }
}

private val numberRows=listOf(
    listOf("+","−","×","÷","(",")"),
    listOf("1","2","3","⌫"),
    listOf("4","5","6",","),
    listOf("7","8","9","0")
)
private val keyNames=mapOf("+" to "Plus","−" to "Minus","×" to "Mal","÷" to "Geteilt durch",
    "(" to "Klammer auf",")" to "Klammer zu","," to "Komma","⌫" to "Löschen")

/** A learner may submit the result or a complete calculation. Long expressions follow the last key. */
@Composable private fun FigureInput(ask:FigureAsk,verdict:Boolean?,frozen:Boolean,check:(String)->Unit) {
    var text by remember(ask) { mutableStateOf("") }
    val fx=LocalSound.current
    val open=verdict==null && !frozen
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    val value=remember(text) { calculate(text) }
    val result=if(verdict!=null && value!=null && text.any { it in "+−×÷" })
        calculationResult(value,if(verdict==true)ask.decimals else max(4,ask.decimals)) else ""
    val scroll=rememberScrollState()
    LaunchedEffect(text,result,scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    val invalid=value==null && text.isNotEmpty() && (text.last().isDigit() || text.last()==')') &&
        text.count { it=='(' }==text.count { it==')' }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Where a wide button would leave the keys too low to hit, checking moves beside the number.
        val beside=open && maxHeight<230.dp
        Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(if(beside)3.dp else if(tight)4.dp else 6.dp)) {
            val shape=RoundedCornerShape(14.dp)
            val edge=when(verdict) { true->Sea; false->Rose; null->if(invalid)Rose else Honey }
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.weight(1f).height(if(tight)38.dp else 46.dp).clip(shape).background(Night.copy(.45f))
                    .border(1.5.dp,edge.copy(.8f),shape).padding(horizontal=12.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(text.isEmpty())OneLine("Ergebnis oder Rechenweg",14f,Haze,Modifier.weight(1f).testTag("figure"),FontWeight.Normal)
                    else Box(Modifier.weight(1f).horizontalScroll(scroll)) {
                        Digit(text+result,if(text.length>14)18 else 23,Milk,Modifier.testTag("figure"))
                    }
                    if(ask.unit.isNotEmpty())Text(ask.unit,color=Haze,fontSize=14.sp)
                }
                if(beside)Box(Modifier.width(56.dp).height(if(tight)38.dp else 46.dp).alpha(if(value!=null)1f else .45f)
                    .choice(value!=null,Sea,14.dp,5).clickable(enabled=value!=null,role=Role.Button) { check(text) }
                    .semantics { contentDescription=if(invalid)"Teilen durch null geht nicht" else "Prüfen" }.testTag("check"),
                    contentAlignment=Alignment.Center) { Glyph(5,NebulaInk,Modifier.size(20.dp)) }
            }
            if(open) {
                numberRows.forEachIndexed { index,row->
                    Row(Modifier.fillMaxWidth().weight(1f).heightIn(max=52.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                        for(k in row) {
                            val tint=when { index==0->Sea; k=="⌫"->Rose; else->Iris }
                            val active=enterFigure(text,k)!=text
                            Box(Modifier.weight(1f).fillMaxHeight().alpha(if(active)1f else .45f)
                                .choice(index==0,tint,14.dp,k.hashCode() and 63)
                                .clickable(enabled=active,role=Role.Button) {
                                    fx.cue(if(k=="⌫")Cue.ERASE_KEY else Cue.WRITE_KEY)
                                    text=enterFigure(text,k)
                                }.semantics { contentDescription=keyNames[k] ?: k }.testTag("key-$k"),
                                contentAlignment=Alignment.Center) {
                                if(k=="⌫")Glyph(3,NebulaInk,Modifier.size(18.dp).graphicsLayer { rotationZ=180f })
                                else Text(k,color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=if(tight)17.sp else 20.sp,
                                    lineHeight=if(tight)19.sp else 22.sp,maxLines=1)
                            }
                        }
                    }
                }
                if(!beside)Action(if(invalid)"Teilen durch null geht nicht" else "Prüfen",value!=null,Sea,5,Modifier.testTag("check")) { check(text) }
            }
        }
    }
}

/** Eight bit switches, or digit wheels for hexadecimal and octal numbers. Nothing adds the value up on screen. */
@Composable private fun DialInput(ask:DialAsk,verdict:Boolean?,frozen:Boolean,check:(Int)->Unit) {
    val input=ask.input
    var value by remember(ask) { mutableIntStateOf(0) }
    val fx=LocalSound.current
    val open=verdict==null && !frozen
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        when(input) {
            RiddleInput.BITS->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                for(b in 7 downTo 0) {
                    val weight=1 shl b
                    val on=value and weight!=0
                    val bg by animateColorAsState(if(on)Iris else Panel,label="Bit")
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp,Hairline,RoundedCornerShape(14.dp))
                        .semantics { selected=on;contentDescription="Bit $weight ${if(on)"an" else "aus"}" }
                        .clickable(enabled=open) { fx.cue(Cue.BINARY,rate=if(value and weight==0)1.1f else .88f);value=value xor weight }.testTag("bit-$b").padding(vertical=10.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Digit(if(on)"1" else "0",22,if(on)Ink else Milk)
                        Text("$weight",color=if(on)Ink else Haze,fontSize=10.sp,style=digits)
                    }
                }
            }
            else->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterHorizontally)) {
                val base=input.base
                for(i in input.digits-1 downTo 0) {
                    val place=(0 until i).fold(1) { a,_->a*base }
                    val digit=value/place%base
                    fun turn(by:Int) { fx.cue(Cue.BINARY,rate=if(by>0)1.06f else .94f);value+=(((digit+by)%base+base)%base-digit)*place }
                    Column(Modifier.width(68.dp).clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp,Hairline,RoundedCornerShape(18.dp)),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(40.dp).clickable(enabled=open,role=Role.Button) { turn(1) }
                            .semantics { contentDescription="Stelle ${input.digits-i} erhöhen" }.testTag("digit-$i-up"),contentAlignment=Alignment.Center) {
                            Glyph(3,Haze,Modifier.size(18.dp).graphicsLayer { rotationZ=-90f })
                        }
                        Digit(digit.toString(base).uppercase(),36,Milk,Modifier.semantics { contentDescription="Stelle ${input.digits-i}: ${digit.toString(base).uppercase()}" })
                        Box(Modifier.fillMaxWidth().height(40.dp).clickable(enabled=open,role=Role.Button) { turn(-1) }
                            .semantics { contentDescription="Stelle ${input.digits-i} verringern" }.testTag("digit-$i-down"),contentAlignment=Alignment.Center) {
                            Glyph(3,Haze,Modifier.size(18.dp).graphicsLayer { rotationZ=90f })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if(open)Action("Prüfen",true,Sea,5,Modifier.testTag("check")) { check(value) }
    }
}

// ---- Formulas ---------------------------------------------------------------------------------

/**
 * A formula with gaps and a pool of building blocks. A block goes into the first free gap, a filled gap gives its
 * block back. When all gaps are filled the formula is checked: wrong blocks return to the pool. After too many
 * mistakes the learner's blocks stay marked and the right formula stands below them.
 */
@Composable fun FormulaGame(play:FormulaPlay,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val n=play.formulas.size
    var index by remember(play) { mutableIntStateOf(0) }
    var solved by remember(play) { mutableIntStateOf(0) }
    var misses by remember(play) { mutableIntStateOf(0) }
    var marks by remember(play) { mutableStateOf<List<Boolean>?>(null) }
    var revealed by remember(play) { mutableStateOf(false) }
    val f=play.formulas[index]
    val slots=remember(f) { f.parts.withIndex().filter { it.value.slot }.map { it.index } }
    // For each slot the pool index of the block in it.
    val placed=remember(f) { mutableStateListOf<Int?>().apply { repeat(slots.size) { add(null) } } }
    val fx=LocalSound.current
    val done=marks?.all { it }==true
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    fun put(t:Int) {
        if(frozen || marks!=null || t in placed)return
        val s=placed.indexOfFirst { it==null }
        if(s>=0) { fx.cue(Cue.INSTALL);placed[s]=t }
    }
    fun check() {
        val result=f.check(placed.map { it?.let { t->f.pool[t] } })
        marks=result
        if(result.all { it }) {
            solved++
            if(index<n-1)fx.answer(true)
        } else {
            misses++
            if(misses<=play.misses)fx.answer(false)
        }
    }
    LaunchedEffect(marks) {
        val m=marks ?: return@LaunchedEffect
        if(m.all { it }) {
            if(index==n-1)finish(true,solved,if(misses==0)"Alle $n Formeln stimmen, ohne Fehler." else "Alle $n Formeln stimmen.")
            else { delay(900);index++;marks=null }
        } else if(misses>play.misses) {
            revealed=true
            finish(false,solved,"Zu viele Fehler.")
        } else {
            delay(800)
            m.forEachIndexed { s,ok-> if(!ok)placed[s]=null }
            marks=null
        }
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Text("Formel ${index+1} von $n",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(misses,play.misses)
        }
        Frame {
            // The formula stands on one line: as a whole if it fits, otherwise with its name above and the right-hand
            // side on one line, the type shrinking as far as needed. Only very long formulas still wrap.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val measurer=androidx.compose.ui.text.rememberTextMeasurer()
                val density=androidx.compose.ui.platform.LocalDensity.current
                val avail=constraints.maxWidth.toFloat()
                val filled=placed.map { it?.let { t->f.pool[t] } }
                // Measured in the look's own type, otherwise a block can come out wider than planned and lose its end.
                val type=androidx.compose.material3.LocalTextStyle.current
                val layout=remember(f,avail,filled,type) {
                    fun w(text:String,bold:Boolean,sp:Float=16f)=measurer.measure(text,type.copy(fontSize=sp.sp,
                        fontWeight=if(bold)FontWeight.Bold else FontWeight.SemiBold)).size.width.toFloat()
                    val words=f.pool.filter { it.length>1 }
                    val token=if(words.isEmpty())0f else words.sumOf { w(it,true).toDouble() }.toFloat()/words.size
                    val gap=with(density) { 6.dp.toPx() }
                    val pad=with(density) { 19.dp.toPx() }
                    // Width of the parts from index [from] at [sp]: every text is measured at that size, gaps and padding stay.
                    fun total(from:Int,sp:Float):Float {
                        val k=sp/16f
                        val parts=f.parts.withIndex().drop(from)
                        return parts.sumOf { (p,part)->
                            val width=if(!part.slot)w(part.text,p==0,sp)
                                else if(part.text.length==1)max(with(density) { 36.dp.toPx() }*k,w(part.text,true,sp)+pad)
                                else {
                                    // A filled gap is as wide as its block; an empty one is measured at a typical block.
                                    val inside=filled.getOrNull(slots.indexOf(p))?.let { w(it,true,sp) } ?: (min(token,with(density) { 96.dp.toPx() })*k)
                                    max(with(density) { 64.dp.toPx() }*k,inside+pad)
                                }
                            width.toDouble()
                        }.toFloat()+gap*(parts.size-1)
                    }
                    val sizes=generateSequence(16f) { it-.5f }.takeWhile { it>=10f }.toList()
                    val whole=sizes.firstOrNull { it>=13f && total(0,it)<=avail }
                    if(whole!=null)Triple(true,whole,false)
                    else {
                        val right=sizes.firstOrNull { total(1,it)<=avail }
                        if(right!=null)Triple(false,right,false) else Triple(false,11f,true)
                    }
                }
                val (inline,sp,wrap)=layout
                @Composable fun Piece(p:Int,part:Part) {
                    val s=slots.indexOf(p)
                    if(s<0) {
                        Text(part.text,color=if(p==0)Honey else Milk,fontSize=sp.sp,lineHeight=(sp*1.2f).sp,maxLines=1,
                            fontWeight=if(p==0)FontWeight.Bold else FontWeight.SemiBold)
                    } else {
                        val t=placed.getOrNull(s)
                        val text=t?.let { f.pool[it] } ?: ""
                        val state=marks?.getOrNull(s)
                        val edge=when { state==true || done->Sea; state==false->Rose; t!=null->Milk; else->Haze.copy(.55f) }
                        val shape=RoundedCornerShape(10.dp)
                        val op=part.text.length==1
                        val k=sp/16f
                        Box(Modifier.heightIn(min=(36*k).dp).widthIn(min=((if(op)36 else 64)*k).dp).clip(shape)
                            .background(Night.copy(.4f)).then(if(text.isEmpty())Modifier.dashed(edge,10.dp) else Modifier.border(1.5.dp,edge,shape))
                            .clickable(enabled=!frozen && t!=null && marks==null,role=Role.Button) { fx.cue(Cue.GRAB);placed[s]=null }
                            .semantics { contentDescription=if(text.isEmpty())"Lücke ${s+1}" else "Lücke ${s+1}: $text" }
                            .testTag("gap-$s").padding(horizontal=8.dp,vertical=4.dp),contentAlignment=Alignment.Center) {
                            Text(text,color=if(state==false)Rose else Milk,fontSize=(sp-1f).sp,fontWeight=FontWeight.SemiBold,lineHeight=(sp*1.15f).sp,
                                textAlign=TextAlign.Center,maxLines=1)
                        }
                    }
                }
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(!inline)Piece(0,f.parts[0])
                    val rest=f.parts.withIndex().drop(if(inline)0 else 1)
                    if(wrap)FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                        for((p,part) in rest)Box(Modifier.align(Alignment.CenterVertically)) { Piece(p,part) }
                    } else Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically) {
                        for((p,part) in rest)Piece(p,part)
                    }
                }
            }
        }
        if(revealed)Frame {
            Label("Richtige Lösung",Sea)
            Text(f.parts.joinToString(" ") { it.text },color=Sea,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,
                modifier=Modifier.testTag("formula-solution"))
        }
        if(!tight && !revealed)Hint("Tippe die Bausteine in die Lücken.")
        // The pool yields height first, so the check button always keeps its place.
        if(!revealed)FlowRow(Modifier.fillMaxWidth().weight(1f,fill=false),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            f.pool.forEachIndexed { t,token->
                val used=t in placed
                Box(Modifier.heightIn(min=if(tight)34.dp else 40.dp).widthIn(min=if(token.length==1)44.dp else 0.dp).alpha(if(used).25f else 1f)
                    .choice(false,Honey,14.dp,t*13+index)
                    .clickable(enabled=!frozen && !used && marks==null,role=Role.Button) { put(t) }
                    .semantics { contentDescription="Baustein $token" }.testTag("block-$t").padding(horizontal=if(tight)10.dp else 12.dp,vertical=if(tight)4.dp else 6.dp),contentAlignment=Alignment.Center) {
                    Text(token,color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=18.sp,textAlign=TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.weight(.001f))
        if(!frozen)Action("Formel prüfen",placed.none { it==null } && marks==null,Sea,5,Modifier.testTag("check")) { check() }
    }
}

// ---- Groups -----------------------------------------------------------------------------------

/** One example after another, sorted into two or three groups. A wrong group shows where it belongs. */
@Composable internal fun BinsGame(play:BinsPlay,frozen:Boolean,finish:(GameEnd)->Unit) {
    val n=play.items.size
    var index by remember(play) { mutableIntStateOf(0) }
    var misses by remember(play) { mutableIntStateOf(0) }
    var flash by remember(play) { mutableStateOf<Pair<Int,Boolean>?>(null) }
    val counts=remember(play) { mutableStateListOf<Int>().apply { repeat(play.bins.size) { add(0) } } }
    val fx=LocalSound.current
    val (item,bin)=play.items[index]
    fun drop(b:Int) {
        if(frozen || flash!=null)return
        val ok=b==bin
        if(!ok)misses++
        counts[bin]++
        flash=b to ok
        if(ok)fx.cue(Cue.LINK) else fx.answer(false)
    }
    LaunchedEffect(flash) {
        val f=flash ?: return@LaunchedEffect
        delay(if(f.second)380 else 1200)
        if(index==n-1) {
            val ok=misses<=play.misses
            finish(GameEnd(ok,n-misses,if(ok)"${n-misses} von $n richtig eingeordnet." else "$misses Fehler, höchstens ${play.misses} waren erlaubt.",
                if(ok==f.second)null else LastAnswer(f.second,"„$item“ gehört zu: ${play.bins[bin]}",n)))
        } else { index++;flash=null }
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Text("Karte ${index+1} von $n",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(misses,play.misses)
        }
        // The question leads, in a glowing frame; the example below rests in quiet smoke until it is sorted.
        Question(play.title,"bins-question")
        val f=flash
        val tone=when { f==null->Iris; f.second->Sea; else->Rose }
        Column(Modifier.fillMaxWidth().weight(1f).choice(f!=null,tone,22.dp,index*31+7).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally) {
            FitWords(item,if(f!=null)NebulaInk else Milk,24f,15f,3,Modifier.testTag("bins-item"),weight=FontWeight.Bold,align=TextAlign.Center)
            if(f!=null && !f.second)Text("Gehört zu: ${play.bins[bin]}",color=NebulaInk,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
        }
        Row(Modifier.fillMaxWidth().height(78.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            play.bins.forEachIndexed { b,name->
                val lit=f?.first==b || (f!=null && !f.second && b==bin)
                val tint=when { !lit->Sea; b==bin->Sea; else->Rose }
                Column(Modifier.weight(1f).fillMaxHeight().choice(true,tint,16.dp,b*29+5)
                    .clickable(enabled=!frozen && f==null,role=Role.Button) { drop(b) }
                    .semantics { contentDescription="$name, ${counts[b]} eingeordnet" }.testTag("bin-$b").padding(6.dp),
                    verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
                    FitWords(name,NebulaInk,15f,10f,2,weight=FontWeight.Bold,align=TextAlign.Center)
                    Text("${counts[b]}",color=NebulaInk.copy(.7f),fontSize=12.sp,style=digits)
                }
            }
        }
    }
}
