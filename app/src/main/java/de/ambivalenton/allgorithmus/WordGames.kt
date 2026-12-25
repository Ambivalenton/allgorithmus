@file:OptIn(ExperimentalLayoutApi::class)

package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.random.Random

/*
 * The screens of the word games. Letters are sized in dp, because their boxes are: a large system font must not
 * push them out. Like the other games they never scroll and report their end through finish(success, score, verdict).
 */

/** Type of [dp] height whatever the font scale is. */
@Composable private fun fixed(dp:Dp)=with(LocalDensity.current) { dp.toSp() }

/**
 * A letter's drop: the breathing skin of the nebula buttons with one calm fill, light enough to draw thirty of them.
 * Without [live] it keeps its shape and is only drawn once. [dashed] tells two colours apart without seeing them.
 */
@Composable private fun Modifier.drop(tint:Color,fill:Float,rim:Float,seed:Int,corner:Dp,live:Boolean=true,dashed:Boolean=false,wave:Dp=1.3.dp):Modifier {
    val clock=LocalNebula.current
    val path=remember { Path() }
    val points=remember { FloatArray(2*48) }
    return drawBehind {
        outline(path,points,size,corner.toPx(),wave.toPx(),if(live)clock.value+seed*.4f else seed*.9f,seed)
        drawPath(path,Brush.linearGradient(listOf(lerp(Deep,tint,fill),lerp(Deep,tint,fill*.55f)),Offset.Zero,Offset(size.width,size.height)),alpha=.35f+.65f*(fill*1.6f).coerceAtMost(1f))
        drawPath(path,tint.copy(rim),style=Stroke((if(dashed)2.dp else 1.5.dp).toPx(),
            pathEffect=if(dashed)PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(),4.dp.toPx())) else null))
    }
}
private val inkShadow=TextStyle(shadow=NebulaShadow)

/** One quiet line that says what just went wrong, or nothing. It keeps its height, so nothing moves. */
@Composable private fun Notice(text:String,modifier:Modifier=Modifier) {
    Text(text,color=Rose,fontSize=fixed(13.dp),lineHeight=fixed(17.dp),fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center,maxLines=1,
        modifier=modifier.fillMaxWidth().height(18.dp).semantics { liveRegion=LiveRegionMode.Polite })
}
/** Runs a short shake every time [count] rises. */
@Composable private fun shake(count:Int):Animatable<Float,AnimationVector1D> {
    val shift=remember { Animatable(0f) }
    LaunchedEffect(count) { if(count>0)for(x in listOf(9f,-8f,6f,-3f,0f))shift.animateTo(x,tween(45)) }
    return shift
}
private fun points(n:Int)=counted(n,"Punkt","Punkte")

// ---- Codewort --------------------------------------------------------------------------------

private val keyRows=listOf("QWERTZUIOP","ASDFGHJKL","YXCVBNM")
/** How long the tiles of a guess take to turn, one after the other. */
private const val TURN=300
private const val STAGGER=130

/** Six guesses for a secret word. Each guess turns over: right place, in the word, or not in it. */
@Composable fun CodeGame(play:CodePlay,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val word=play.code.word
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val tight=LocalConfiguration.current.screenHeightDp<720
    val guesses=remember(play) { mutableStateListOf<String>() }
    /** Guesses whose tiles have turned. The keys learn their colour only then. */
    var open by remember(play) { mutableIntStateOf(0) }
    var entry by remember(play) { mutableStateOf("") }
    var notice by remember(play) { mutableStateOf("") }
    var slips by remember(play) { mutableIntStateOf(0) }
    val shift=shake(slips)
    val turning=open<guesses.size
    LaunchedEffect(guesses.size) {
        if(open>=guesses.size)return@LaunchedEffect
        val guess=guesses.last()
        if(!calm)repeat(CODE_LENGTH) { i->
            delay(if(i==0)TURN/2L else STAGGER.toLong())
            fx.notch(if(guess[i]==word[i]).7f else .3f)
        }
        if(!calm)delay(TURN/2L)
        open=guesses.size
        val solution="„$word“: ${play.code.clue}"
        if(guess==word)codeScore(open).let { finish(true,it,"${points(it)} · Versuch $open von $CODE_GUESSES\n$solution") }
        else if(open==CODE_GUESSES)finish(false,0,solution)
        else fx.cue(if(guess.any { it in word })Cue.LINK else Cue.TAP,haptic=false)
    }
    fun type(c:Char) {
        if(frozen || turning || entry.length>=CODE_LENGTH)return
        fx.cue(Cue.WRITE_KEY);notice="";entry+=c
    }
    fun erase() { if(!frozen && !turning && entry.isNotEmpty()) { fx.cue(Cue.ERASE_KEY);notice="";entry=entry.dropLast(1) } }
    fun submit() {
        if(frozen || turning || entry.length<CODE_LENGTH)return
        if(entry in guesses) { slips++;notice="Schon versucht";return }
        guesses+=entry;entry=""
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(if(tight)6.dp else 10.dp)) {
        Line {
            Text(play.code.subject,color=subjectTone(play.code.subject),fontSize=13.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
            Text("Versuch ${(guesses.size+if(turning || frozen)0 else 1).coerceIn(1,CODE_GUESSES)} von $CODE_GUESSES",color=Haze,fontSize=12.sp)
        }
        if(play.hint!=null && !frozen) {
            val shown=open>=play.hint
            // The place of the hint is there from the start, so the tiles stay where they are.
            Box(Modifier.fillMaxWidth().height(if(tight)34.dp else 42.dp).testTag("code-hint"),contentAlignment=Alignment.Center) {
                FitWords(if(shown)play.code.clue else "Hinweis nach ${play.hint} Versuchen",if(shown)Milk else Haze.copy(.75f),
                    if(shown)16f else 13f,11f,2,weight=if(shown)FontWeight.SemiBold else FontWeight.Medium,align=TextAlign.Center)
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            val gap=if(tight)4.dp else 6.dp
            val cell=minOf(58.dp,(maxWidth-gap*(CODE_LENGTH-1))/CODE_LENGTH,(maxHeight-gap*(CODE_GUESSES-1))/CODE_GUESSES).coerceAtLeast(12.dp)
            Column(verticalArrangement=Arrangement.spacedBy(gap)) {
                for(row in 0 until CODE_GUESSES) {
                    val guess=guesses.getOrNull(row)
                    val current=row==guesses.size && !frozen
                    val marks=guess?.let { marks(it,word) }
                    Row(Modifier.offset { IntOffset(if(current)shift.value.dp.roundToPx() else 0,0) }
                        .then(if(guess==null)Modifier else Modifier.clearAndSetSemantics {
                            contentDescription="Versuch ${row+1}: "+guess.indices.joinToString { i->"${guess[i]} "+spoken(marks!![i]) }
                        }),horizontalArrangement=Arrangement.spacedBy(gap)) {
                        for(i in 0 until CODE_LENGTH)CodeTile(guess?.get(i) ?: entry.getOrNull(i).takeIf { current },marks?.get(i),i,
                            current && i==entry.length,cell,row*5+i)
                    }
                }
            }
        }
        if(frozen)return@Column
        Notice(notice)
        val known=remember(open) { buildMap<Char,Mark> {
            for(g in guesses.take(open))marks(g,word).forEachIndexed { i,m-> put(g[i],maxOf(m,this[g[i]] ?: Mark.ABSENT)) }
        } }
        val height=if(tight)38.dp else 48.dp
        Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
            keyRows.forEachIndexed { r,row->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    if(r==1)Spacer(Modifier.weight(.5f))
                    if(r==2)WordKey("OK","Wort prüfen",Sea,entry.length==CODE_LENGTH && !turning,1.5f,height,"code-check",strong=true) { submit() }
                    for(c in row) {
                        val mark=known[c]
                        WordKey("$c","$c"+(mark?.let { ", "+spoken(it) } ?: ""),tone(mark) ?: Haze,true,1f,height,"code-$c",mark) { type(c) }
                    }
                    if(r==1)Spacer(Modifier.weight(.5f))
                    if(r==2)WordKey("⌫","Buchstabe löschen",Haze,entry.isNotEmpty() && !turning,1.5f,height,"code-erase") { erase() }
                }
            }
        }
    }
}
private fun spoken(m:Mark)=when(m) { Mark.RIGHT->"richtig"; Mark.NEAR->"an anderer Stelle"; Mark.ABSENT->"nicht enthalten" }
@Composable private fun tone(m:Mark?)=when(m) { Mark.RIGHT->Sea; Mark.NEAR->Honey; else->null }

@Composable private fun CodeTile(letter:Char?,mark:Mark?,column:Int,next:Boolean,cell:Dp,seed:Int) {
    val calm=LocalCalm.current
    val turn=remember { Animatable(0f) }
    val pop=remember { Animatable(1f) }
    LaunchedEffect(mark!=null) { if(mark!=null)turn.animateTo(1f,if(calm)snap() else tween(TURN,column*STAGGER,LinearEasing)) else turn.snapTo(0f) }
    LaunchedEffect(letter) { if(letter!=null && mark==null && !calm) { pop.snapTo(.82f);pop.animateTo(1f,spring(.45f,620f)) } }
    // The colour appears while the tile stands on edge.
    val seen=if(turn.value>=.5f)mark else null
    val tint=tone(seen) ?: Haze
    val fill=when(seen) { Mark.RIGHT->.62f; Mark.NEAR->.36f; Mark.ABSENT->.1f; null->if(letter!=null).2f else .06f }
    val rim=when { seen==Mark.ABSENT->.22f; seen!=null->.95f; letter!=null->.6f; next->.55f; else->.25f }
    Box(Modifier.size(cell).graphicsLayer {
            scaleY=abs(cos(turn.value*PI).toFloat()).coerceAtLeast(.02f)*pop.value;scaleX=pop.value
        }.drop(tint,fill,rim,seed,cell*.3f,live=letter!=null,dashed=seen==Mark.NEAR),contentAlignment=Alignment.Center) {
        if(letter!=null)Text("$letter",color=if(seen==Mark.ABSENT)NebulaInk.copy(.55f) else NebulaInk,fontWeight=FontWeight.Bold,
            fontSize=fixed(cell*.5f),lineHeight=fixed(cell*.6f),style=inkShadow)
    }
}

@Composable private fun RowScope.WordKey(label:String,spoken:String,tint:Color,ready:Boolean,weight:Float,height:Dp,tag:String,
    mark:Mark?=null,strong:Boolean=false,click:()->Unit) {
    val source=remember { MutableInteractionSource() }
    val fill=when { mark==Mark.RIGHT->.58f; mark==Mark.NEAR->.34f; mark==Mark.ABSENT->.03f; strong && ready->.5f; else->.24f }
    Box(Modifier.weight(weight).height(height).springy(source,ready).clickable(source,null,enabled=ready,role=Role.Button,onClick=click)
        .semantics { contentDescription=spoken }.testTag(tag)
        .drop(tint,fill,if(mark==Mark.ABSENT).12f else if(mark!=null || strong && ready).85f else .3f,label.hashCode() and 63,12.dp,
            live=mark==Mark.RIGHT || strong && ready,dashed=mark==Mark.NEAR,wave=.7.dp),contentAlignment=Alignment.Center) {
        if(label=="⌫")Glyph(3,NebulaInk.copy(if(ready)1f else .5f),Modifier.size(20.dp).graphicsLayer { rotationZ=180f })
        else Text(label,color=NebulaInk.copy(if(mark==Mark.ABSENT).42f else if(ready)1f else .5f),fontWeight=FontWeight.Bold,
            fontSize=fixed(18.dp),maxLines=1,style=inkShadow,modifier=Modifier.clearAndSetSemantics {})
    }
}

// ---- Wortwerft -------------------------------------------------------------------------------

/** Nine letters and a glass that fills with the points of the word being laid. The best word counts. */
@Composable fun RackGame(play:RackPlay,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val fx=LocalSound.current
    val tight=LocalConfiguration.current.screenHeightDp<720
    val placed=remember(play) { mutableStateListOf<Int>() }
    val found=remember(play) { mutableStateListOf<String>() }
    var order by remember(play) { mutableStateOf(play.letters.indices.toList()) }
    var mixes by remember(play) { mutableIntStateOf(0) }
    var notice by remember(play) { mutableStateOf("") }
    var slips by remember(play) { mutableIntStateOf(0) }
    val shift=shake(slips)
    val word=placed.map { play.letters[it] }.joinToString("")
    val best=found.maxByOrNull { play.words.getValue(it) }
    val top=best?.let { play.words.getValue(it) } ?: 0
    fun end() {
        val mine=best ?: return
        val most=play.words.getValue(play.best)
        finish(true,top,"„$mine“ bringt ${points(top)}."+if(top>=most)" Mehr war nicht möglich."
            else "\nMöglich war „${play.best}“ mit $most"+(if(play.meaning.isEmpty())"." else ": ${play.meaning}"))
    }
    LaunchedEffect(found.size) {
        if(found.size<play.tries)return@LaunchedEffect
        // A moment to see the last word land in the glass.
        delay(500)
        end()
    }
    val over=frozen || found.size>=play.tries
    fun check() {
        if(over)return
        when {
            word in found->{ slips++;notice="Schon gelegt";fx.cue(Cue.TAP) }
            word !in play.words->{ slips++;notice="Nicht im Wortkatalog";fx.answer(false) }
            else->{ found+=word;placed.clear();notice="";fx.cue(Cue.LINK) }
        }
    }
    val shown=if(placed.isEmpty())top else wordScore(word)
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(if(tight)6.dp else 12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Line {
            Text("Das beste Wort zählt",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(found.size,play.tries,"Wörter",Sea)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            val glass=minOf(168.dp,maxHeight-(if(tight)26.dp else 38.dp)).coerceAtLeast(30.dp)
            val narrow=maxWidth<340.dp
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(if(tight)4.dp else 12.dp)) {
                Tank(shown/WORD_TOP.toFloat(),Honey,Modifier.size(glass).testTag("rack-points")
                    .semantics { contentDescription=points(shown)+" von $WORD_TOP" },seed=play.letters.hashCode() and 63) {
                    Text("$shown",Modifier.clearAndSetSemantics {},color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Black,
                        fontSize=fixed(glass*.32f))
                }
                // The words so far, the best one first. Three of nine letters still fit one line.
                Row(Modifier.height(22.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    for(w in found.sortedByDescending { play.words.getValue(it) })Row(Modifier.semantics(mergeDescendants=true) {},
                        horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically) {
                        val size=fixed(if(narrow && found.size>2)10.dp else if(found.size>2)12.dp else 15.dp)
                        Text(w,color=if(w==best)Milk else Haze,fontWeight=FontWeight.Bold,fontSize=size,maxLines=1)
                        Text("${play.words.getValue(w)}",color=if(w==best)Honey else Haze,style=digits,fontWeight=FontWeight.Bold,fontSize=size,maxLines=1)
                    }
                }
            }
        }
        if(frozen)return@Column
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cell=minOf(38.dp,(maxWidth-4.dp*(RACK_SIZE-1))/RACK_SIZE)
            Row(Modifier.fillMaxWidth().offset { IntOffset(shift.value.dp.roundToPx(),0) },
                horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally)) {
                for(i in 0 until RACK_SIZE) {
                    val c=placed.getOrNull(i)?.let { play.letters[it] }
                    Box(Modifier.width(cell).height(cell*1.25f)
                        .clickable(enabled=!over && c!=null,role=Role.Button) { fx.cue(Cue.ERASE_KEY);notice="";placed.removeAt(i) }
                        .semantics { contentDescription=if(c==null)"Freier Platz ${i+1}" else "$c zurücklegen" }.testTag("rack-slot-$i")
                        .drop(if(c==null)Haze else Honey,if(c==null).06f else .4f,if(c!=null).85f else if(i==placed.size).5f else .22f,i*7,10.dp,live=c!=null),
                        contentAlignment=Alignment.Center) {
                        if(c!=null)Text("$c",color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=fixed(cell*.56f),style=inkShadow,modifier=Modifier.clearAndSetSemantics {})
                    }
                }
            }
        }
        Notice(notice)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val size=minOf(if(tight)48.dp else 60.dp,(maxWidth-8.dp*4)/5)
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(8.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                for(row in order.chunked(5))Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for(i in row)key(i) {
                        val c=play.letters[i]
                        val used=i in placed
                        Box(Modifier.size(size).alpha(if(used).22f else 1f).choice(!used && !over,Honey,16.dp,i*13+3)
                            .clickable(enabled=!over && !used,role=Role.Button) { fx.cue(Cue.WRITE_KEY);notice="";placed+=i }
                            .semantics { contentDescription="Buchstabe $c, Wert ${letterValue(c)}" }.testTag("rack-$i"),contentAlignment=Alignment.Center) {
                            Text("$c",color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=fixed(size*.44f),style=inkShadow,modifier=Modifier.clearAndSetSemantics {})
                            Text("${letterValue(c)}",color=NebulaInk.copy(.72f),fontSize=fixed(11.dp),lineHeight=fixed(12.dp),
                                modifier=Modifier.align(Alignment.BottomEnd).padding(end=8.dp,bottom=5.dp).clearAndSetSemantics {})
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            KeyButton(G.DICE,"Buchstaben mischen",Iris,!over,modifier=Modifier.testTag("rack-mix")) { mixes++;order=order.shuffled(Random(play.letters.hashCode()+mixes)) }
            Box(Modifier.weight(1f)) {
                if(placed.isEmpty() && best!=null)Action("Fertig mit ${points(top)}",!over,Sea,3,Modifier.testTag("rack-done")) { end() }
                else Action("Wort prüfen",!over && placed.size>=3,Honey,-1,Modifier.testTag("rack-check")) { check() }
            }
        }
    }
}
