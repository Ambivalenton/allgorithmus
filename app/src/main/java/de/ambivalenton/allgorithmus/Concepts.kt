@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.flow.drop
import kotlin.math.*

/** A term of the trade with its meaning. All of them come from the definition tasks of the catalog. */
class Concept(val family:String,val term:String,val meaning:String,val example:String,val module:String,val subject:String) {
    private val key=fold(term)
    private val words=fold("$meaning $example")
    /** How well a folded query fits: smaller is better, null does not fit. A search through all terms folds it only once. */
    internal fun match(q:String):Int?=when { q.isEmpty()->null;key==q->0;key.startsWith(q)->1;key.split(' ').any { it.startsWith(q) }->2;q in key->3;q.length>2 && q in words->4;else->null }
    internal companion object {
        fun fold(s:String)=s.lowercase().replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss").trim()
    }
}
fun concepts(bank:List<Exercise>):List<Concept> =bank.filter { it.kind==Kind.SINGLE && "-G" in it.id }.map { q->
    val (first,rest)=q.why.split('\n',limit=2).let { it[0] to it.getOrElse(1){""} }
    Concept(q.family,q.solution,first.removePrefix(q.solution+" – "),rest.removePrefix("Beispiel: "),q.module,q.subject)
}

/**
 * All terms to look up. Every subject is a galaxy and every term a star in it, which begins to shine once it sits.
 * A tap flies into the subject, the search finds any term at once.
 */
@Composable internal fun Glossary(vm:Cabin,close:()->Unit) {
    val mind=vm.mind
    val report=rememberReport(vm)
    val all=report?.terms.orEmpty()
    val light=report?.light.orEmpty()
    var query by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    // The map keeps its place while a subject is open, and the way back leads out of the same point.
    val scroll=rememberScrollState()
    var entry by remember { mutableStateOf(TransformOrigin.Center) }
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val manager=LocalFocusManager.current
    val back={ if(query.isNotBlank())query="" else if(subject.isNotEmpty())subject="" else close() }
    BackHandler { back() }
    Column(Modifier.fillMaxSize().padding(top=8.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line(Modifier.padding(horizontal=18.dp)) {
            if(subject.isNotEmpty() && query.isBlank())Knob(G.BACK,"Alle Fächer") { subject="" }
            val inside=query.isBlank() && subject.isNotEmpty()
            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Title(if(inside)subject else "Lexikon",26,modifier=Modifier.weight(1f))
                // How many terms sit: of the open subject, or of all of them.
                val shown=report?.clusters.orEmpty().filter { !inside || it.subject==subject }
                if(shown.isNotEmpty())Text("${shown.sumOf { it.known }}/${shown.sumOf { it.stars.size }}",color=Haze,style=numerals,fontWeight=FontWeight.Light,
                    fontSize=14.sp,lineHeight=18.sp,maxLines=1,softWrap=false,modifier=Modifier.testTag("known").semantics { contentDescription="${shown.sumOf { it.known }} von ${shown.sumOf { it.stars.size }} Begriffen sitzen" })
            }
            Knob(6,"Lexikon schließen",click=close)
        }
        OutlinedTextField(query,{ query=it.take(40) },Modifier.fillMaxWidth().padding(horizontal=18.dp).testTag("search"),placeholder={ Text("Begriff suchen",color=Haze) },singleLine=true,
            leadingIcon={ Glyph(G.SEARCH,Iris) },trailingIcon=if(query.isEmpty())null else {{ IconButton({ fx.cue(Cue.TAP);query="" }) { Glyph(6,Haze,Modifier.size(18.dp)) } }},
            shape=RoundedCornerShape(20.dp),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={ manager.clearFocus() }),
            textStyle=TextStyle(fontSize=17.sp,color=Milk),
            colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Iris,unfocusedBorderColor=Haze.copy(.35f),focusedContainerColor=Panel.copy(.72f),
                unfocusedContainerColor=Panel.copy(.55f),cursorColor=Iris))
        val view=if(query.isNotBlank())"?" else subject
        AnimatedContent(view,Modifier.weight(1f).fillMaxWidth(),label="Lexikon",transitionSpec={
            // Into a subject the map rushes past, back out it falls together again. The search only cross-fades.
            if("?" in listOf(initialState,targetState))fadeIn(tween(if(calm)90 else 160)) togetherWith fadeOut(tween(90))
            else flight(targetState.isNotEmpty(),entry,calm)
        }) { place->
            when(place) {
                ""->GalaxyField(report?.clusters.orEmpty(),scroll) { s,at-> fx.cue(Cue.OPEN);entry=at;subject=s }
                "?"->{
                    val hits=remember(query,all) { val q=Concept.fold(query);all.mapNotNull { c->c.match(q)?.let { c to it } }.sortedWith(compareBy({ it.second },{ it.first.term })).take(40).map { it.first } }
                    val friend=remember(query) { lookedUp(query) }
                    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        if(friend!=null)CrewEntry(friend,vm.pilotOpen(friend))
                        if(hits.isNotEmpty())Terms(vm,hits,light)
                        else if(query.isNotBlank() && friend==null)Copy("Nichts gefunden.",Haze,15,Modifier.padding(horizontal=18.dp))
                    }
                }
                else->{
                    val pages=remember(place,all) { all.filter { it.subject==place }.groupBy { it.module }.toList() }
                    val pager=rememberPagerState { pages.size }
                    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.drop(1).collect { fx.notch(.3f) } }
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        HorizontalPager(pager,Modifier.weight(1f),verticalAlignment=Alignment.Top) { i->
                            val (module,rows)=pages[i]
                            Column(Modifier.graphicsLayer {
                                // Neighbouring pages tilt away a little, like leaves of a book.
                                val off=(pager.currentPage-i+pager.currentPageOffsetFraction)
                                if(!calm) { rotationY=off.coerceIn(-1f,1f)*-14f;alpha=1f-abs(off).coerceAtMost(1f)*.5f;cameraDistance=14*density }
                            },verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Label(mind.modules[module] ?: "",subjectTone(place),Modifier.padding(horizontal=18.dp))
                                Terms(vm,rows,light)
                            }
                        }
                        PageDrops(pages.size,{ pager.currentPage+pager.currentPageOffsetFraction },subjectTone(place))
                    }
                }
            }
        }
    }
}

/** The way into the glossary, next to the settings on every page that has them. */
@Composable internal fun GalaxyKnob(vm:Cabin) {
    val fx=LocalSound.current
    Box(Modifier.testTag("glossary")) { Knob(G.GALAXY,"Lexikon",Subject.SOFTWARE.color) { fx.notch(.3f);vm.glossary=true } }
}

/** Small drops for the pages; the current one stretches while the hand swipes on. */
@Composable private fun PageDrops(count:Int,where:()->Float,tone:Color) {
    if(count<2)return
    val rest=Haze.copy(.4f)
    Canvas(Modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics {}) {
        val at=where()
        val gap=min(18.dp.toPx(),size.width*.8f/count)
        val r=3.dp.toPx()
        val x0=center.x-gap*(count-1)/2
        for(i in 0 until count)drawCircle(rest,r,Offset(x0+gap*i,center.y))
        val f=at-floor(at)
        val a=x0+gap*(floor(at)+(2*f-1).coerceAtLeast(0f))
        val b=x0+gap*(floor(at)+(2*f).coerceAtMost(1f))
        drawLine(tone,Offset(a,center.y),Offset(b,center.y),r*2.6f,StrokeCap.Round)
    }
}

/** Terms as drops in two columns. A tap lets one grow into its explanation. */
@Composable private fun Terms(vm:Cabin,rows:List<Concept>,light:Map<String,Float>) {
    val list=rememberLazyListState()
    val pairs=remember(rows) { rows.chunked(2) }
    // Room for two lines of the term, whatever font size the phone uses.
    val tall=with(LocalDensity.current) { 34.sp.toDp() }.coerceAtLeast(34.dp)+18.dp
    CompositionLocalProvider(LocalNebula provides rememberRestingClock(list)) {
        LazyColumn(Modifier.fillMaxSize(),list,PaddingValues(start=18.dp,end=18.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(pairs,{ it[0].family },{ "terms" }) { pair->
                Row(Modifier.fillMaxWidth().height(tall),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for(c in pair)key(c.family) { TermDrop(vm,c,light[c.family] ?: 0f,Modifier.weight(1f)) }
                    if(pair.size==1)Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
@Composable private fun TermDrop(vm:Cabin,c:Concept,recall:Float,modifier:Modifier) {
    val bubbles=LocalBubbles.current
    val anchor=rememberAnchor()
    val tint=subjectColor(c.subject)
    val colors=remember(tint) { mediumColors(tint) }
    val key="term-${c.family}"
    val fx=LocalSound.current
    val manager=LocalFocusManager.current
    val face:@Composable (Modifier)->Unit={ m->
        Row(m.heightIn(min=52.dp).nebula(colors,true,.22f+.6f*recall,veil=.16f,amp=1.3.dp,corner=17.dp,glow=recall>=Fsrs.RETENTION,seed=seedOf(c.family))
            .padding(horizontal=11.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            Canvas(Modifier.size(12.dp)) { if(recall>=Fsrs.RETENTION)star(center,size.minDimension*.55f,Color.White) else drawCircle(Color.White.copy(.2f+.5f*recall),size.minDimension*.22f) }
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(shadow=NebulaShadow)) {
                FitWords(c.term,NebulaInk,14f,9f,2,Modifier.weight(1f),FontWeight.SemiBold)
            }
        }
    }
    val source=remember { MutableInteractionSource() }
    Box(modifier.fillMaxHeight().springy(source).anchor(anchor,key).clickable(source,null,role=Role.Button) {
        fx.cue(Cue.TAP)
        manager.clearFocus()
        val tasks=vm.mind.bank.filter { it.family==c.family }.map { it.id }
        bubbles?.fromRounded(key,anchor,colors,17.dp,c.term,{ face(Modifier.fillMaxWidth()) }) { shut->
            BubbleText(c.meaning,17)
            if(c.example.isNotBlank())BubbleText(c.example,14,NebulaInk.copy(.82f))
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { BubbleText(when { recall>=Fsrs.RETENTION->"Sitzt";recall>0f->"Verblasst · ${(recall*100).roundToInt()} %";else->"Noch neu" },14,NebulaInk.copy(.9f),FontWeight.SemiBold) }
                NebulaChip("Üben · ${tasks.size}",Sea,Modifier.testTag("practise")) { shut();vm.glossary=false;vm.page=1;vm.quiz(tasks) }
            }
        }
    }) { face(Modifier.fillMaxSize()) }
}
