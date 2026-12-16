@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay

@Composable
fun Register(size:Dp,smile:Boolean=true) {
    val clock=seaClock()
    Canvas(Modifier.size(size)) {
        val w=this.size.width
        fun p(x:Float,y:Float)=Offset(x*w,y*w)
        fun rect(x:Float,y:Float,a:Float,b:Float,tone:Color,r:Float=.06f) {
            drawRoundRect(tone,p(x,y),Size(w*a,w*b),CornerRadius(w*r))
        }
        rect(.31f,.04f,.4f,.27f,foam)
        rect(.36f,.09f,.3f,.14f,nightSea,.03f)
        repeat(3) { rect(.41f+it*.07f,.13f,.043f,.06f,lime,.01f) }
        rect(.1f,.26f,.8f,.59f,sunset,.17f)
        rect(.04f,.72f,.92f,.21f,Color(0xFFE47783))
        rect(.15f,.76f,.7f,.085f,nightSea)
        val t=.04f*sin(clock.value)
        rect(.23f,.8f,.54f,.15f+t,Color.White,.01f)
        rect(.3f,.85f,.4f,.02f,iris)
        for(x in listOf(.34f,.66f))drawCircle(nightSea,.047f*w,p(x,.44f))
        val mouth=Path().apply { moveTo(.33f*w,.55f*w);quadraticTo(.5f*w,(if(smile).79f else .49f)*w,.67f*w,.55f*w) }
        drawPath(mouth,nightSea,style=Stroke(.036f*w,cap=StrokeCap.Round))
    }
}
@Composable
fun Chart(m:Study,v:Voyage,help:()->Unit) {
    val h=v.helm?:return
    val calm=LocalCalm.current
    val rows=remember(v.seed,v.chapter) { List(7) { v.lanes(it) } }
    val rival=v.rival(m.state)
    val office=m.state.cards.firstOrNull { it.office==v.encounter }
    var peek by rememberSaveable { mutableStateOf("") }
    val clock=seaClock()
    val reveal=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(reveal) { if(!calm)reveal.animateTo(1f,spring(.73f,165f)) }
    Row(verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Kurs auf $rival",style=type.titleLarge,fontWeight=scoreText)
            Caption("Karte ${v.chapter+1} · Abschnitt ${v.segment+1} von 7")
        }
        IconAction(Mark.Book,"Spielregeln",onClick=help)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(442.dp).clip(RoundedCornerShape(34.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF21184D),Color(0xFF493DA7),Color(0xFF27235F))))) {
        val span=maxWidth
        fun x(i:Int,j:Int)=if(i==6).5f else .19f+j*.31f+.034f*sin(i*2.7f)
        fun y(i:Int)=42f+(6-i)*53f
        Canvas(Modifier.fillMaxSize()) {
            val scale=size.height/442
            fun point(i:Int,j:Int)=Offset(x(i,j)*size.width,y(i)*scale)
            val rng=kotlin.random.Random(v.seed)
            repeat(60) { drawCircle(Color.White.copy(alpha=.2f),rng.nextFloat()*1.8.dp.toPx(),Offset(rng.nextFloat()*size.width,rng.nextFloat()*size.height)) }
            fun connect(a:Offset,b:Offset,selected:Boolean,next:Boolean,dashed:Boolean=false) {
                val path=Path().apply {
                    moveTo(a.x,a.y)
                    cubicTo(a.x+scale*24,a.y-30*scale,b.x-24*scale,b.y+30*scale,b.x,b.y)
                }
                val tone=when { selected->lime;next->foam;else->lilac.copy(alpha=.37f) }
                drawPath(path,tone,style=Stroke((if(selected)4.2f else if(next)2.2f else 1.4f)*scale,
                    cap=StrokeCap.Round,pathEffect=if(dashed || next)PathEffect.dashPathEffect(floatArrayOf(4*scale,6*scale),if(calm)0f else -clock.value*5*scale) else null))
            }
            for(i in 0..5)for(j in rows[i].indices) {
                val chosen=h.trail.getOrNull(i)?.digitToInt()==j
                val following=h.trail.getOrNull(i+1)?.digitToInt()
                val ends=v.exitLanes(i,j)
                ends.forEach { k->connect(point(i,j),point(i+1,k),chosen && following==k,chosen && v.segment==i+1) }
                if(chosen && following!=null && following !in ends)connect(point(i,j),point(i+1,following),true,false,true)
                if(chosen && v.segment==i+1 && v.shortcuts)rows[i+1].indices.filterNot { it in ends }.forEach { k->connect(point(i,j),point(i+1,k),false,true,true) }
            }
            for(j in 0..2)connect(Offset(center.x,410*scale),point(0,j),h.trail.firstOrNull()?.digitToInt()==j,v.segment==0)
        }
        rows.forEachIndexed { i,row->row.forEachIndexed { j,route->
            val ready=i==v.segment && route in v.paths
            val visited=h.trail.getOrNull(i)?.digitToInt()==j
            val boss=route==Route.BOSS
            val dim=if(boss)66.dp else 48.dp
            val name=if(boss)rival else route.title
            val extra=if(boss)"${office?.topic?:"Wissensmix"} · 2 Treffer · Joker und Gutschein" else route.rule
            Box(Modifier.offset(span*x(i,j)-dim/2,y(i).dp-dim/2).size(dim)
                .graphicsLayer {
                    val f=(reveal.value*1.35f-.05f*i).coerceIn(0f,1.08f)
                    scaleX=f;scaleY=f;alpha=if(ready || visited || boss)1f else .67f
                }.clip(CircleShape).background(if(visited)lime else if(ready)foam else nightSea)
                .clickable { if(ready)m.route(v,route) else peek="$name · $extra" }
                .semantics { contentDescription="$name · Abschnitt ${i+1}" },contentAlignment=Alignment.Center) {
                when {
                    visited->Glyph(Mark.Check,tint=ink)
                    boss && v.encounter==0 && office!=null->Register(59.dp)
                    boss->Portrait(58.dp,v.pilot,Boss.entries[v.encounter%Boss.entries.size])
                    else->Badge(route.badge,if(ready)42.dp else 36.dp)
                }
            }
        } }
        val loc=if(v.segment==0).5f else x(v.segment-1,h.trail.last().digitToInt())
        val position=if(v.segment==0)409f else y(v.segment-1)
        Box(Modifier.offset(span*loc-28.dp,position.dp-28.dp).graphicsLayer {
            translationY=(1-reveal.value)*size.height
        }) { Portrait(56.dp,v.pilot,active=true,board=true) }
    }
    if(peek.isNotEmpty()) AlertDialog(onDismissRequest={peek=""},title={Text("Vorausblick")},text={ Text(peek) },
        confirmButton={ TextButton({peek=""}) { Text("Zur Karte") } })
    if(h.knot.isNotEmpty())Caption("Lunas Knoten · ${m.state.byKey[h.from]?.topic.orEmpty()} · Löse einen anderen Fall frei.")
    if(v.pilot==Pilot.RUBY)FilterChip(h.stake>0,{m.adjust(v,h.copy(stake=if(h.stake==0)2 else 0))},{Text("2 Muscheln setzen · zwei Treffer für 4")},enabled=v.shells>=2 || h.stake>0)
    if(v.pilot==Pilot.BYTE && v.bag.isNotEmpty())Selector("Byte",v.bag.firstOrNull { it.name==h.link }?.title?:"Joker verbinden",v.bag.map { it.title }) { title->m.adjust(v,h.copy(link=v.bag.first { it.title==title }.name)) }
    if(h.held.isNotEmpty())TextButton({m.cash(v)}) { Text("Bo · ${compact(h.held.toBigInteger())} einlösen") }
    if(Charm.LINK in v.bag && v.segment==3 && h.forge==0) {
        Section("Werkstatt · Querverweis")
        Choices(listOf("Auch bei Thema","Fachwechsel ×4"),-1) { m.adjust(v,h.copy(forge=it+1)) }
    }
    if(Route.ELITE in v.paths) {
        FilterChip(h.timed,{m.adjust(v,h.copy(timed=!h.timed))},{Text("Sturmfront mit Zeitlimit")})
        if(h.timed && h.snack)TextButton({m.adjust(v,h.copy(snack=false,pause=true))}) {Text("Pausenbrot · Uhr anhalten")}
    }
    v.paths.forEachIndexed { i,r->
        val special=rows[v.segment].indexOf(r) !in v.reachable
        Island(i,if(r==Route.BOSS)rival else r.title,when {
            special->"Pips Abkürzung · einmal pro Karte"
            r==Route.BOSS->"${office?.topic?:"Wissensmix"} · 2 Treffer für Joker und Gutschein"
            else->r.rule
        },r.badge) {m.route(v,r)}
    }
}

@Composable
fun Receipt(attempt:Attempt,m:Study) {
    val wrong=numeric(attempt.response,"€")?.let { abs(it-5409.60)<.001 }==true
    var base by rememberSaveable(attempt.id) { mutableStateOf("") }
    val checked=attempt.trace.step.isNotBlank()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFF8E9))
        .animateContentSize(motion.defaultSpatialSpec()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            Text("GRAF SKONTO     /     01",fontWeight=scoreText,letterSpacing=2.sp)
            HorizontalDivider()
            Text("12 × 500 €                 6.000 €\nRabatt 10 %               −600 €",style=type.titleMedium)
            Text("Warenwert     5.400 €",fontWeight=scoreText,style=type.titleLarge)
            if(attempt.score!=100 && !checked) {
                Text(if(wrong)"+ 120 € Fracht vor dem Skonto? Das würde deine 5.409,60 € erklären." else "Dein Ergebnis · ${attempt.response.ifBlank { "offen" }}")
                Text("Auf welchen Betrag darfst du 2 % anwenden?")
                Surface(shape=RoundedCornerShape(18.dp)) {
                    OutlinedTextField(base,{base=it.take(20)},Modifier.fillMaxWidth(),label={Text("Basis in €")},singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.Decimal))
                }
                Action("Bon prüfen",!m.busy && numeric(base,"€")!=null) { m.receipt(attempt,base) }
                TextButton({m.receipt(attempt,"")},enabled=!m.busy) { Text("Rechenweg aufdecken",color=iris) }
            } else {
                if(checked)Text(attempt.trace.step)
                Text("− 108 € Skonto\n+ 120 € Fracht",style=type.titleMedium)
                HorizontalDivider()
                Text("Summe    5.412 €",style=type.headlineMedium,fontWeight=scoreText)
                if(wrong)Text("2 % von 120 € sind genau die 2,40 € Differenz. Die Fracht ist ausgeschlossen.")
            }
        }
    }
}

@Composable
fun Cascade(h:Helm,v:Voyage) {
    val calm=LocalCalm.current
    val numbers=remember(h.stages) { h.stages.split(',').mapNotNull { it.toBigIntegerOrNull() } }
    if(numbers.isEmpty())return
    val steps=v.detail.split(" · ").dropWhile { it!="Basis 100" }
    var i by remember { mutableIntStateOf(if(calm)numbers.lastIndex else 0) }
    LaunchedEffect(numbers) {
        while(i<numbers.lastIndex) { delay(if(steps.getOrNull(i+1)?.startsWith("Byte")==true)480 else 215);i=min(i+1,numbers.lastIndex) }
    }
    if(!calm)AnimatedContent(i,transitionSpec={
        (scaleIn(spring(.5f,360f),initialScale=.72f)+fadeIn()) togetherWith fadeOut(tween(90))
    },label="Jokerkette") { ix->
        Text("${steps.getOrNull(ix).orEmpty()}   →   ${compact(numbers[ix])}",Modifier.clickable { i=numbers.lastIndex }.padding(vertical=8.dp),color=ink,fontWeight=scoreText)
    }
}

@Composable
fun Rack(m:Study,v:Voyage) {
    val h=v.helm?:return
    var slot by remember(v.wave) { mutableIntStateOf(min(v.bag.size,v.capacity-1)) }
    var dragging by remember { mutableStateOf<Charm?>(null) }
    var distance by remember { mutableStateOf(Offset.Zero) }
    val calm=LocalCalm.current
    val density=LocalDensity.current
    Caption("Platz wählen oder Joker hochziehen · volle Plätze werden ersetzt")
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val dx=with(density) { maxWidth.toPx()/v.capacity }
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row {
                repeat(v.capacity) { i->
                    val owned=v.bag.getOrNull(i)
                    val scale by animateFloatAsState(if(slot==i && !calm)1.1f else 1f,motion.fastSpatialSpec())
                    Box(Modifier.weight(1f).height(62.dp).padding(3.dp).scale(scale).clip(RoundedCornerShape(19.dp))
                        .background(if(slot==i)foam else c.surfaceContainerHigh).clickable { slot=i }
                        .semantics { contentDescription="Platz ${i+1} · ${owned?.title ?: "leer"}" },contentAlignment=Alignment.Center) {
                        if(owned!=null)Badge(owned.badge,39.dp) else Text("${i+1}",color=if(slot==i)ink else c.onSurface)
                    }
                }
            }
            if(slot<v.bag.size && v.bag.size>1)TextButton({
                val next=v.bag.toMutableList()
                next.add(0,next.removeAt(slot));slot=0;m.adjust(v,h,next)
            }) { Text("${v.bag[slot].title} nach vorne") }
            v.offers.forEachIndexed { i,item->
                val enabled=!m.busy && (!v.buying || v.cost(item)<=v.shells)
                val previous=m.state.byKey[h.receipt]
                val preview=if(previous==null)"" else {
                    val projected=v.copy(bag=v.bag.toMutableList().apply { if(size>=v.capacity)removeAt(slot);add(item) })
                    val score=projected.chain(previous,null,1,v.streak.coerceAtLeast(1),false,false)
                    " · Beispiel ${compact(score.value)} P."
                }
                Box(Modifier.zIndex(if(dragging==item)2f else 0f).graphicsLayer {
                    if(dragging==item) { translationY=distance.y;translationX=distance.x*.35f;rotationZ=if(calm)0f else (distance.x/20f).coerceIn(-7f,7f) }
                }.pointerInput(v,item,enabled) {
                    if(enabled) detectDragGestures(onDragStart={dragging=item;distance=Offset.Zero},onDragCancel={dragging=null},
                        onDragEnd={if(distance.y < -36.dp.toPx())m.collect(v,item,slot);dragging=null}) { change,delta->
                        change.consume();distance+=delta
                        slot=(change.position.x/dx).toInt().coerceIn(0,v.capacity-1)
                    }
                }) {
                    Island(i,item.title,item.rule+(if(v.buying)" · ${v.cost(item)} Muscheln" else "")+preview,item.badge,enabled=enabled) {m.collect(v,item,slot)}
                }
            }
        }
    }
}
