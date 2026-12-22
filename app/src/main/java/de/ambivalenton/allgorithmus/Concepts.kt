@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

/** A term of the trade with its meaning. All of them come from the definition tasks of the catalog. */
class Concept(val family:String,val term:String,val meaning:String,val example:String,val module:String,val subject:String) {
    private val key=fold(term)
    private val words=fold("$meaning $example")
    /** Smaller fits better, null does not fit. */
    fun rank(query:String):Int? {
        val q=fold(query)
        return when { q.isEmpty()->null;key==q->0;key.startsWith(q)->1;key.split(' ').any { it.startsWith(q) }->2;q in key->3;q.length>2 && q in words->4;else->null }
    }
    private companion object {
        fun fold(s:String)=s.lowercase().replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss").trim()
    }
}
fun concepts(bank:List<Exercise>):List<Concept> =bank.filter { it.kind==Kind.SINGLE && "-G" in it.id }.map { q->
    val (first,rest)=q.why.split('\n',limit=2).let { it[0] to it.getOrElse(1){""} }
    Concept(q.family,q.solution,first.removePrefix(q.solution+" – "),rest.removePrefix("Beispiel: "),q.module,q.subject)
}

/** The rows of galaxies on the map: thirteen subjects, business and technology mixed so the colours stay apart. */
private val galaxies=listOf(3,3,3,4)

/**
 * All terms to look up. Every subject is a galaxy and every term a star in it, which begins to shine once it sits.
 * A tap flies into the subject, the search finds any term at once.
 */
@Composable internal fun Glossary(vm:Cabin,close:()->Unit) {
    val mind=vm.mind
    val all=remember(mind.bank) { concepts(mind.bank) }
    val now=remember(mind) { System.currentTimeMillis() }
    val light=remember(mind) { all.associate { it.family to (mind.brain.trace(it.family)?.recall(now) ?: 0.0).toFloat() } }
    var query by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("") }
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val manager=LocalFocusManager.current
    val back={ if(query.isNotBlank())query="" else if(subject.isNotEmpty())subject="" else close() }
    BackHandler { back() }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp).padding(top=8.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            if(subject.isNotEmpty() && query.isBlank())Knob(G.BACK,"Alle Fächer") { subject="" }
            Title(if(query.isBlank() && subject.isNotEmpty())subject else "Lexikon",26,modifier=Modifier.weight(1f))
            Knob(6,"Lexikon schließen",click=close)
        }
        OutlinedTextField(query,{ query=it.take(40) },Modifier.fillMaxWidth().testTag("search"),placeholder={ Text("Begriff suchen",color=Haze) },singleLine=true,
            leadingIcon={ Glyph(G.SEARCH,Iris) },trailingIcon=if(query.isEmpty())null else {{ IconButton({ query="" }) { Glyph(6,Haze,Modifier.size(18.dp)) } }},
            shape=RoundedCornerShape(20.dp),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={ manager.clearFocus() }),
            textStyle=TextStyle(fontSize=17.sp,color=Milk),
            colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=Iris,unfocusedBorderColor=Haze.copy(.35f),focusedContainerColor=Panel.copy(.72f),
                unfocusedContainerColor=Panel.copy(.55f),cursorColor=Iris))
        val view=if(query.isNotBlank())"?" else subject
        AnimatedContent(view,Modifier.weight(1f).fillMaxWidth(),label="Lexikon",transitionSpec={
            // Into a subject the map rushes past, back out it falls together again.
            val into=targetState.isNotEmpty()
            if(calm)fadeIn(tween(90)) togetherWith fadeOut(tween(70))
            else (scaleIn(spring(.8f,300f),initialScale=if(into).72f else 1.5f)+fadeIn(tween(220))) togetherWith
                (scaleOut(tween(260),targetScale=if(into)1.7f else .7f)+fadeOut(tween(180)))
        }) { place->
            when(place) {
                ""->GalaxyMap(all,light) { fx.cue(Cue.OPEN);subject=it }
                "?"->{
                    val hits=remember(query,all) { all.mapNotNull { c->c.rank(query)?.let { c to it } }.sortedWith(compareBy({ it.second },{ it.first.term })).take(14).map { it.first } }
                    if(hits.isEmpty() && query.isNotBlank())Copy("Nichts gefunden.",Haze,15) else Terms(vm,hits,light)
                }
                else->{
                    val pages=remember(place,all) { all.filter { it.subject==place }.groupBy { it.module }.toList() }
                    val pager=rememberPagerState { pages.size }
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        HorizontalPager(pager,Modifier.weight(1f),pageSpacing=18.dp,verticalAlignment=Alignment.Top) { i->
                            val (module,rows)=pages[i]
                            Column(Modifier.graphicsLayer {
                                // Neighbouring pages tilt away a little, like leaves of a book.
                                val off=(pager.currentPage-i+pager.currentPageOffsetFraction)
                                if(!calm) { rotationY=off.coerceIn(-1f,1f)*-14f;alpha=1f-abs(off).coerceAtMost(1f)*.5f;cameraDistance=14*density }
                            },verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Label(mind.modules[module] ?: "",subjectTone(place))
                                Terms(vm,rows,light)
                            }
                        }
                        PageDrops(pages.size,pager.currentPage+pager.currentPageOffsetFraction,subjectTone(place))
                    }
                }
            }
        }
    }
}

/** Small drops for the pages; the current one stretches while the hand swipes on. */
@Composable private fun PageDrops(count:Int,at:Float,tone:Color) {
    if(count<2)return
    val rest=Haze.copy(.4f)
    Canvas(Modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics {}) {
        val gap=18.dp.toPx()
        val r=3.dp.toPx()
        val x0=center.x-gap*(count-1)/2
        for(i in 0 until count)drawCircle(rest,r,Offset(x0+gap*i,center.y))
        val f=at-floor(at)
        val a=x0+gap*(floor(at)+(2*f-1).coerceAtLeast(0f))
        val b=x0+gap*(floor(at)+(2*f).coerceAtMost(1f))
        drawLine(tone,Offset(a,center.y),Offset(b,center.y),r*2.6f,StrokeCap.Round)
    }
}

@Composable private fun GalaxyMap(all:List<Concept>,light:Map<String,Float>,open:(String)->Unit) {
    val groups=remember(all) { all.groupBy { it.subject }.toList() }
    val calm=LocalCalm.current
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        var at=0
        for(n in galaxies) {
            val row=groups.drop(at).take(n)
            val first=at
            at+=n
            Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                row.forEachIndexed { k,(subject,rows)->
                    val rise=remember { Animatable(if(calm)1f else 0f) }
                    LaunchedEffect(Unit) { if(!calm) { kotlinx.coroutines.delay(40L*(first+k));rise.animateTo(1f,spring(.6f,120f)) } }
                    Galaxy(subject,rows.map { light[it.family] ?: 0f },first+k,{ rise.value },Modifier.weight(1f).fillMaxHeight()) { open(subject) }
                }
            }
        }
    }
}
/** One subject: its terms wind around a glowing core. Known ones shine in the subject's colour, the others wait as dust. */
@Composable private fun Galaxy(subject:String,stars:List<Float>,seed:Int,rise:()->Float,modifier:Modifier,click:()->Unit) {
    val clock=LocalNebula.current
    val tone=subjectTone(subject)
    val dust=Haze
    val source=remember { MutableInteractionSource() }
    val known=stars.count { it>=Fsrs.RETENTION }
    Column(modifier.springy(source).clickable(source,null,role=Role.Button,onClick=click).testTag("galaxy-$subject")
        .semantics(mergeDescendants=true) { contentDescription="$subject, $known von ${stars.size} Begriffen sitzen" },horizontalAlignment=Alignment.CenterHorizontally) {
        Canvas(Modifier.weight(1f).fillMaxWidth()) { galaxy(stars,tone,dust,clock.value,seed,rise()) }
        BasicText(Subject.of(subject)?.short ?: subject,style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=13.sp,textAlign=TextAlign.Center),
            maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(7.sp,13.sp,.25.sp))
        Text("$known/${stars.size}",color=Haze,style=numerals,fontSize=11.sp,lineHeight=14.sp)
    }
}
private fun DrawScope.galaxy(stars:List<Float>,tone:Color,dust:Color,t:Float,seed:Int,rise:Float) {
    val reach=min(size.width,size.height*1.25f)*.46f
    val turn=t*.05f*(if(seed%2==0)1f else -1f)+seed
    val share=stars.sumOf { it.toDouble() }.toFloat()/stars.size.coerceAtLeast(1)
    drawCircle(Brush.radialGradient(listOf(tone.copy(.16f+.4f*share),tone.copy(.05f+.12f*share),Color.Transparent),center,reach*rise.coerceAtLeast(.01f)),reach*rise,center)
    // Two arms: the angle grows with the root of the distance, seen slightly from the side.
    for((i,recall) in stars.withIndex()) {
        val u=sqrt((i+1f)/stars.size)
        val a=turn+(i%2)*PI.toFloat()+u*4.4f*(if(seed%2==0)1f else -1f)+.35f*sin(i*12.9f+seed)
        val d=reach*(.16f+.8f*u)*rise
        val o=center+Offset(cos(a)*d,sin(a)*d*.72f)
        if(recall<=0f) { drawCircle(dust.copy(.38f),1.3.dp.toPx(),o);continue }
        val shine=.75f+.25f*sin(t*(1.1f+.13f*(i%7))+i*2.1f)
        val r=(1.6f+1.9f*recall).dp.toPx()
        drawCircle(tone.copy(.24f*recall*shine),r*2.6f,o)
        if(recall>=Fsrs.RETENTION)star(o,r*(1.5f+.35f*shine),lerp(tone,Color.White,.45f)) else drawCircle(lerp(dust,tone,recall),r*.8f,o)
    }
}

/** Terms as drops in two columns. A tap lets one grow into its explanation. */
@Composable private fun Terms(vm:Cabin,rows:List<Concept>,light:Map<String,Float>) {
    Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        for(pair in rows.chunked(2))Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(c in pair)key(c.family) { TermDrop(vm,c,light[c.family] ?: 0f,Modifier.weight(1f)) }
            if(pair.size==1)Spacer(Modifier.weight(1f))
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
            BasicText(c.term,Modifier.weight(1f),TextStyle(color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.SemiBold,fontSize=14.sp,lineHeight=17.sp,shadow=NebulaShadow),
                maxLines=2,overflow=TextOverflow.Ellipsis,autoSize=TextAutoSize.StepBased(9.sp,14.sp,.5.sp))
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
