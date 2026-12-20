@file:OptIn(ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.*
import kotlin.random.Random

private const val TAU=(2*PI).toFloat()

/** The key that ends a moon game: back into the orbit before the landing, otherwise on to the shop. */
val Voyage.afterMoon get()=if(orbit?.landed==false)"Zurück in den Orbit" else "Weiter zum Shop"

// ---- Orbit -----------------------------------------------------------------------------------

/** Where a moon of the orbit view circles: a flat ellipse around the planet, inner moons faster. */
private class LunarPath(val k:Int,val count:Int,seed:Int) {
    val period=22f+11f*k
    val start=((seed*37+k*101)%360)/360f*TAU
    val tilt=(((seed*13+k*29)%9)-4)*.035f
    fun angle(time:Float)=start+TAU*time/period
    /** Position relative to the planet in units of its radius, and depth (positive: in front). */
    fun at(time:Float,reach:Float):Triple<Float,Float,Float> {
        val a=angle(time)
        val x=cos(a)*reach
        val y=sin(a)*reach*FLAT
        return Triple(x*cos(tilt)-y*sin(tilt),x*sin(tilt)+y*cos(tilt),sin(a))
    }
}
private fun reachOf(k:Int)=1.95f+.78f*k
/** How flat the moon orbits look. Steep enough that no moon ever hides completely behind its planet. */
private const val FLAT=.6f

/**
 * The macro view of a planet with moons, like the system map one level closer: the planet in the middle, its moons
 * on their orbits, the rocket parked at the edge. Tapping the planet or a moon chooses it as the target ([chosen]
 * -1 is the planet). [flight] moves the rocket along its course to the target.
 */
@Composable private fun PlanetSystem(b:Body,o:Orbit,chosen:Int,select:(Int)->Unit,flight:()->Float,modifier:Modifier=Modifier) {
    val time by orbitClock()
    val fx=LocalSound.current
    val gold=Honey
    val milk=Milk
    val haze=Haze
    val glass=Night
    val measurer=rememberTextMeasurer()
    val count=b.moons.size
    val paths=remember(b) { List(count) { LunarPath(it,count,b.index*7+b.subject.ordinal) } }
    val tone=b.subject.color
    val moonTones=remember(b) { List(count) { k->lerp(lerp(tone,Color(0xffeef0ff),.5f),Color(0xff9aa0b8),.12f*k) } }
    fun radius(size:Size,density:Density):Float {
        val margin=with(density) { 26.dp.toPx() }
        val wide=(size.width-2*margin)/(2*reachOf(count-1)+.5f)
        val high=(size.height-2*margin)/(2*reachOf(count-1)*FLAT+.6f)
        return min(min(wide,high),size.minDimension*.2f)*(.86f+.12f*b.size.coerceAtMost(1.2f))
    }
    val centre:(Size)->Offset={ s->Offset(s.width/2,s.height*.5f) }
    Canvas(modifier.semantics { contentDescription="${b.kind.title} ${b.name} mit ${count} ${if(count==1)"Mond" else "Monden"}" }
        .pointerInput(b,o) {
            detectTapGestures { tap->
                val s=Size(size.width.toFloat(),size.height.toFloat())
                val r=radius(s,this)
                val c=centre(s)
                val now=time
                val hits=paths.mapIndexed { k,p->
                    val (x,y,_)=p.at(now,reachOf(k))
                    k to (c+Offset(x*r,y*r)-tap).getDistance()
                }.filter { it.second<34.dp.toPx() }
                val moon=hits.minByOrNull { it.second }?.first
                when {
                    moon!=null->{ fx.cue(Cue.TAP);select(moon) }
                    (c-tap).getDistance()<r+14.dp.toPx()->{ fx.cue(Cue.TAP);select(-1) }
                }
            }
        }) {
        val r=radius(size,this)
        val c=centre(size)
        val light=Offset(-.62f,-.78f)
        // Orbits: faint ellipses, the chosen moon's in gold, a visited moon's dotted.
        paths.forEachIndexed { k,p->
            val path=Path().apply {
                for(i in 0..64) {
                    val a=i*TAU/64
                    val x=cos(a)*reachOf(k)*r
                    val y=sin(a)*reachOf(k)*r*FLAT
                    val px=c.x+x*cos(p.tilt)-y*sin(p.tilt)
                    val py=c.y+x*sin(p.tilt)+y*cos(p.tilt)
                    if(i==0)moveTo(px,py) else lineTo(px,py)
                }
                close()
            }
            when {
                k==chosen->drawPath(path,gold.copy(.7f),style=Stroke(1.3.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(),5.dp.toPx()),-time*4.dp.toPx())))
                k==o.moon->drawPath(path,haze.copy(.2f),style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),6.dp.toPx()))))
                else->drawPath(path,milk.copy(.16f),style=Stroke(1.dp.toPx()))
            }
        }
        val spots=paths.mapIndexed { k,p->
            val (x,y,d)=p.at(time,reachOf(k))
            Triple(c+Offset(x*r,y*r),d,k)
        }
        val moonSize=r*.27f
        fun drawMoon(spot:Offset,depth:Float,k:Int) {
            val s=moonSize*(1f+.12f*depth)*(1f+.06f*k.coerceAtMost(1))
            val done=k==o.moon
            moon(spot,s,moonTones[k],light,if(done).5f else 1f)
            // Two small craters make the moons more than dots.
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).25f else .45f),s*.22f,spot+Offset(-s*.3f,s*.25f))
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).2f else .35f),s*.14f,spot+Offset(s*.35f,s*.05f))
            if(done)badge(spot+Offset(s*.85f,-s*.85f),glass,haze)
        }
        for((p,d,k) in spots)if(d<0)drawMoon(p,d,k)
        planet(c,r,b.kind,tone,light,b.rings,time/40f,b.index*7,if(o.landed).6f else 1f)
        if(o.landed)badge(c+Offset(r*.8f,-r*.8f),glass,haze)
        for((p,d,k) in spots)if(d>=0)drawMoon(p,d,k)
        // The target: a reticle around the planet or the chosen moon, with its name.
        val target=if(chosen<0)c else spots.getOrNull(chosen)?.first ?: c
        val ring=if(chosen<0)r+9.dp.toPx() else moonSize+8.dp.toPx()
        reticle(target,ring,gold,time)
        // The rocket waits at the last place it visited and shows its course.
        val home=when {
            o.moon>=0 && !o.landed->spots.getOrNull(o.moon)?.first?.let { it+Offset(16.dp.toPx(),-16.dp.toPx()) }
            o.landed->c+Offset(r*.75f,-r*1.05f)
            else->null
        } ?: Offset(26.dp.toPx(),size.height-24.dp.toPx())
        course(home,target,gold,time,flight(),(ring/density+2f))
        val name=if(chosen<0)b.name else b.moons.getOrNull(chosen)?.title.orEmpty()
        if(name.isNotEmpty()) {
            val text=measurer.measure(name,TextStyle(color=if(chosen<0)tone else milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=11.sp))
            val w=text.size.width+14.dp.toPx()
            val h=text.size.height+6.dp.toPx()
            val below=target.y+ring+6.dp.toPx()+h<size.height
            val top=if(below)target.y+ring+6.dp.toPx() else target.y-ring-6.dp.toPx()-h
            val left=(target.x-w/2).coerceIn(2.dp.toPx(),size.width-w-2.dp.toPx())
            drawRoundRect(glass.copy(.88f),Offset(left,top),Size(w,h),CornerRadius(h/2))
            drawRoundRect((if(chosen<0)tone else gold).copy(.75f),Offset(left,top),Size(w,h),CornerRadius(h/2),style=Stroke(1.2.dp.toPx()))
            drawText(text,topLeft=Offset(left+7.dp.toPx(),top+3.dp.toPx()))
        }
    }
}
private fun androidx.compose.ui.graphics.drawscope.DrawScope.badge(at:Offset,glass:Color,haze:Color) {
    drawCircle(glass.copy(.9f),6.dp.toPx(),at)
    drawPath(Path().apply { moveTo(at.x-2.6f.dp.toPx(),at.y);lineTo(at.x-.6f.dp.toPx(),at.y+2f.dp.toPx());lineTo(at.x+2.8f.dp.toPx(),at.y-2.2f.dp.toPx()) },
        haze,style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
}

/** One short fact beside others: a small label above a value. */
@Composable private fun Fact(label:String,value:String,tint:Color,modifier:Modifier=Modifier) {
    Column(modifier.semantics(mergeDescendants=true) {}) {
        Text(label,color=Haze,fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1)
        Text(value,color=tint,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/**
 * The orbit of a planet with moons. The rocket flies to the planet (the landing, the fight) or to one moon (a short
 * game with a reward). The fuel reaches one moon, before or after the landing. After the landing the flight goes on
 * to the shop; before it, the rocket may still turn back to the system.
 */
@Composable fun OrbitView(vm:Cabin,s:Save,v:Voyage) {
    val b=v.orbiting ?: return
    val o=v.orbit ?: return
    var board by remember { mutableStateOf(false) }
    if(board)Board(vm,v,{board=false},{vm.retire()})
    val tone=subjectTone(b.subject)
    var chosen by rememberSaveable(v.nonce) { mutableIntStateOf(if(o.landed && o.moon<0)0 else -1) }
    val flight=remember(v.nonce) { Animatable(0f) }
    val calm=LocalCalm.current
    val scope=rememberCoroutineScope()
    fun go(arrive:()->Unit) {
        if(flight.isRunning || vm.busy)return
        if(calm)arrive() else scope.launch {
            flight.snapTo(0f)
            flight.animateTo(1f,tween(1100,easing=LinearEasing))
            arrive()
        }
    }
    val sky=v.here
    // On short screens the descriptions step aside, so the planet keeps room.
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(if(tight)8.dp else 10.dp)) {
        VoyageBar(v){board=true}
        if(!tight)AdaHint(s,v,"orbit","Im Orbit fliegst du den Planeten oder einen Mond an. Der Treibstoff reicht für einen Mond, vor oder nach der Landung.",vm)
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {},verticalAlignment=Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Label(b.subject.title,tone)
                Lettered(b.name,sky.tongue,sky.script,18,Milk.copy(.92f))
            }
            Column(horizontalAlignment=Alignment.End) {
                Label("Treibstoff",Haze)
                Text(if(o.moon<0)"Reicht für einen Mond" else "Mond besucht",color=if(o.moon<0)Sea else Haze,fontSize=12.sp,lineHeight=15.sp)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min=150.dp).bleed(20.dp)) {
            PlanetSystem(b,o,chosen,{ if(!flight.isRunning)chosen=it },{ flight.value },Modifier.fillMaxSize().testTag("orbit"))
        }
        // The card of the target: the planet or one moon. Arrow keys step through them without aiming at moving bodies.
        val targets=listOf(-1)+b.moons.indices
        Line {
            OrbitArrow(false) { chosen=targets[(targets.indexOf(chosen)-1).mod(targets.size)] }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(if(chosen<0)b.kind.title else "Mond · ${b.moons[chosen].title}",color=Milk,fontWeight=FontWeight.Bold,fontSize=17.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("${targets.indexOf(chosen)+1} von ${targets.size}",color=Haze,fontSize=12.sp)
            }
            OrbitArrow(true) { chosen=targets[(targets.indexOf(chosen)+1).mod(targets.size)] }
        }
        AnimatedContent(chosen,transitionSpec={ fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },label="Orbitziel") { k->
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(k<0) {
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Fact("Ziel",if(o.landed)"erledigt" else short(v.target(site=b.index)),Honey,Modifier.weight(1f))
                        Fact("Beute",if(b.kind==Stop.DWARF)"Paket" else "+${if(v.comet>=2 && b.kind==Stop.SMALL)0 else b.kind.reward}",Sea,Modifier.weight(1f))
                        Fact("Kampf",b.kind.text.substringBefore(',').substringBefore(" ·"),Milk,Modifier.weight(1.4f))
                    }
                    if(o.landed)Text("Gelandet. Fliege jetzt einen Mond an oder weiter zum Shop.",color=Haze,fontSize=13.sp,lineHeight=17.sp)
                    else Action("Landen",vm.hasGame && !vm.busy,Iris,23) { go { vm.enter() } }
                } else {
                    val m=b.moons[k]
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Fact("Spiel",m.game,Milk,Modifier.weight(1.2f))
                        Fact("Belohnung",m.reward,Sea,Modifier.weight(1f))
                    }
                    if(!tight)Text(m.text,color=Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    when {
                        o.moon==k->Text("Diesen Mond hast du schon besucht.",color=Haze,fontSize=13.sp)
                        o.moon>=0->Text("Der Treibstoff reichte nur für einen Mond.",color=Haze,fontSize=13.sp)
                        else->Action("Mond anfliegen",!vm.busy,Iris,23) { go { vm.visitMoon(k) } }
                    }
                }
            }
        }
        when {
            o.landed->Ghost("Weiterfliegen",G.SHOP,Sea,!vm.busy && !flight.isRunning,Modifier.testTag("orbit-leave"),note=if(o.moon>=0)null else if(tight)"Im Shop alles −1 Funken" else "Ohne Mond: im Shop alles 1 Funken billiger") { vm.leaveOrbit() }
            o.moon<0->TextButton({ if(!flight.isRunning)vm.leaveOrbit() },Modifier.fillMaxWidth().testTag("orbit-back")) {
                Text("Zurück ins System",color=Haze)
            }
        }
    }
}
@Composable private fun OrbitArrow(forward:Boolean,step:()->Unit) {
    val fx=LocalSound.current
    Box(Modifier.size(44.dp).clip(CircleShape).background(Night.copy(.6f)).border(1.dp,Hairline,CircleShape)
        .clickable(role=Role.Button) { fx.cue(Cue.TAP);step() }
        .semantics { contentDescription=if(forward)"Nächstes Ziel im Orbit" else "Vorheriges Ziel im Orbit" },contentAlignment=Alignment.Center) {
        Glyph(if(forward)3 else G.BACK,Milk,Modifier.size(18.dp))
    }
}

// ---- Moon games ------------------------------------------------------------------------------

/** A term and its short meaning, taken from the definition tasks of the catalog. */
data class Entry(val term:String,val meaning:String,val subject:String)

/**
 * All term pairs of the catalog: every definition task explains its options as "Term – meaning". Pairs whose
 * meaning repeats the term or is too long for a small card are left out.
 */
fun lexicon(bank:List<Exercise>):List<Entry> {
    val seen=HashSet<String>()
    val out=ArrayList<Entry>()
    for(q in bank) {
        if(q.promptPattern!="definition" || q.dossier!=null)continue
        for(f in q.optionFeedback) {
            val parts=f.split(" – ",limit=2)
            if(parts.size!=2)continue
            val term=parts[0].trim()
            val meaning=parts[1].trim().removeSuffix(".").trim()
            if(term.isEmpty() || term.length>26 || meaning.length !in 8..64)continue
            if(meaning.contains(term,ignoreCase=true))continue
            if(seen.add(term.lowercase()))out+=Entry(term,meaning,q.subject)
        }
    }
    return out
}
/** [n] pairs, first from the planet's subject, then from the rest. Terms and meanings never repeat. */
fun pickEntries(lex:List<Entry>,subject:String?,n:Int,r:Random,fits:(Entry)->Boolean={ true }):List<Entry> {
    val pool=lex.filter(fits)
    val first=pool.filter { it.subject==subject }.shuffled(r)
    val rest=pool.filter { it.subject!=subject }.shuffled(r)
    val out=ArrayList<Entry>()
    for(e in first+rest) {
        if(out.size>=n)break
        if(out.none { it.meaning.equals(e.meaning,true) || it.term.equals(e.term,true) })out+=e
    }
    return out
}
/** A word for the letter forge: letters only, four to eleven of them. */
internal fun forgeable(e:Entry)=e.term.length in 4..11 && e.term.all { it.isLetter() }

/** The seed of the moon game at this stop: the same moon always deals the same terms. */
internal val Voyage.moonSeed get()=seed*31+system*977+stop*61+(moon?.ordinal ?: 0)*7+fights*13
/** The terms a moon game deals: four pairs, three words or sixteen statements, first from the planet's subject. */
internal fun Voyage.moonDeck(lex:List<Entry>):List<Entry> {
    val subject=orbiting?.subject?.title
    val r=Random(moonSeed)
    return when(moon) {
        Moon.STATION->pickEntries(lex,subject,4,r) { it.meaning.length<=56 }
        Moon.FOUND->pickEntries(lex,subject,4,r) { it.meaning.length<=48 && it.term.length<=18 }
        Moon.WORKSHOP->pickEntries(lex,subject,3,r,::forgeable)
        Moon.RUSH->pickEntries(lex,subject,16,r)
        else->emptyList()
    }
}
/** The order of the meanings on the right side of the docking game. */
internal fun dockOrder(items:List<Entry>)=items.indices.shuffled(Random(items.hashCode()))
/** The face-down cards of the pairs game: card c is the term of pair c/2 when even, its meaning when odd. */
internal fun pairDeck(items:List<Entry>,seed:Int)=(0 until items.size*2).shuffled(Random(seed))
/** The shuffled letters of a forge word, never in the right order already. */
internal fun forgeLetters(term:String,seed:Int):List<Char> {
    val chars=term.map { it.uppercaseChar() }
    var mixed=chars.indices.shuffled(Random(seed))
    if(mixed==chars.indices.toList() && chars.size>1)mixed=mixed.reversed()
    return mixed.map { chars[it] }
}
/** The statements of the lightning round: term, shown meaning and whether it is the term's own. */
internal fun blitzCards(items:List<Entry>,seed:Int):List<Triple<String,String,Boolean>> {
    val r=Random(seed)
    return items.mapIndexed { i,e->
        val honest=r.nextBoolean()
        val other=items[(i+1+r.nextInt(items.size-1))%items.size]
        Triple(e.term,if(honest)e.meaning else other.meaning,honest)
    }
}

/** How a moon game ended: success, the right answers of a lightning round, and the verdict to show. */
private data class MoonEnd(val success:Boolean,val score:Int,val verdict:String)

/**
 * The landing on a moon: the surface with the planet in its sky, then the moon's game. Every game takes its terms
 * from the planet's subject. The result stays on screen until the learner continues.
 */
@Composable fun MoonLanding(vm:Cabin,v:Voyage) {
    val m=v.moon ?: return
    val b=v.orbiting
    val lex=remember(vm.hasGame,vm.mind.bank.size) { lexicon(vm.mind.bank) }
    val seed=v.moonSeed
    val deck=remember(lex,seed) { v.moonDeck(lex) }
    var end by remember(v.nonce) { mutableStateOf<MoonEnd?>(null) }
    val fx=LocalSound.current
    val finish:(Boolean,Int,String)->Unit={ ok,score,text->
        if(end==null) { end=MoonEnd(ok,score,text);fx.cue(if(ok)Cue.SPARK else Cue.LEARN) }
    }
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Line {
            Column(Modifier.weight(1f)) {
                Label(m.game.ifEmpty { m.title },Iris)
                Title("Mond · ${m.title}",24)
            }
            Pill(m.reward.ifEmpty { "Belohnung" },Sea)
        }
        MoonSurface(b,Modifier.fillMaxWidth().height(64.dp).bleed(20.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            val need=if(m==Moon.RUSH)16 else 4
            if(lex.size<need)Text("Dieser Mond braucht den KDM-Katalog.",color=Milk,fontSize=15.sp)
            else when(m) {
                Moon.STATION->Docking(deck,end!=null,finish)
                Moon.FOUND->Pairs(deck,seed,end!=null,finish)
                Moon.WORKSHOP->Forge(deck,seed,end!=null,finish)
                Moon.RUSH->Blitz(deck,seed,end!=null,finish)
                else->Text(m.text,color=Milk,fontSize=15.sp)
            }
        }
        val e=end
        if(e!=null) {
            Text(e.verdict,color=if(e.success)Sea else Rose,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp,modifier=Modifier.testTag("moon-verdict"))
            Action(v.afterMoon,!vm.busy,Iris) { vm.moonResult(e.success,e.score) }
        } else if(lex.size<(if(m==Moon.RUSH)16 else 4) || m==Moon.ECHO) Action(v.afterMoon,!vm.busy,Iris) { vm.moonResult(false) }
        else TextButton({ vm.moonResult(false) },Modifier.fillMaxWidth()) { Text("Ohne Belohnung weiter",color=Haze) }
    }
}

/** The moon's horizon: grey dust with craters, the rocket landed on it, the planet low in the black sky. */
@Composable private fun MoonSurface(b:Body?,modifier:Modifier) {
    val time by orbitClock()
    val tone=b?.subject?.color ?: Color(0xffc9cfe8)
    Canvas(modifier.clipToBounds().clearAndSetSemantics {}) {
        val w=size.width
        val h=size.height
        if(b!=null)planet(Offset(w*.8f,h*.42f),h*.3f,b.kind,tone,Offset(-.62f,-.78f),b.rings,time/40f,b.index*7)
        val dust=lerp(lerp(tone,Color(0xffeef0ff),.55f),Color(0xff8b8fa6),.35f)
        val big=w*1.6f
        val top=h*.7f
        val c=Offset(w*.42f,top+big)
        drawCircle(Brush.verticalGradient(listOf(dust,lerp(dust,Color.Black,.45f)),top,h),big,c)
        drawCircle(Color.White.copy(.18f),big,c,style=Stroke(1.5.dp.toPx()))
        fun ground(x:Float)=c.y-sqrt((big*big-(x-c.x)*(x-c.x)).coerceAtLeast(0f))
        for((x,s) in listOf(.08f to .05f,.55f to .07f,.7f to .035f,.92f to .05f)) {
            val p=Offset(w*x,ground(w*x)+h*.1f)
            drawOval(lerp(dust,Color.Black,.3f).copy(.6f),p-Offset(w*s,h*.05f),Size(2*w*s,h*.1f))
        }
        val foot=Offset(w*.24f,ground(w*.24f))
        rocket(foot-Offset(0f,13.dp.toPx()),-PI.toFloat()/2,time,1.25f)
    }
}

/** A tappable card of a moon game, with a quiet nebula that lights up when chosen. */
@Composable private fun GameCell(text:String,state:CellState,tint:Color,tag:String,term:Boolean,modifier:Modifier=Modifier,click:()->Unit) {
    val fx=LocalSound.current
    val color=when(state) { CellState.WRONG->Rose; CellState.LINKED->tint; else->tint }
    val shift=remember { Animatable(0f) }
    LaunchedEffect(state) {
        if(state==CellState.WRONG)for(x in listOf(8f,-7f,5f,-3f,0f))shift.animateTo(x,tween(45))
    }
    Box(modifier.offset { IntOffset(shift.value.dp.roundToPx(),0) }
        .choice(state==CellState.SELECTED || state==CellState.LINKED || state==CellState.WRONG,color,16.dp,tag.hashCode() and 63)
        .clickable(enabled=state==CellState.IDLE || state==CellState.SELECTED,role=Role.Button) { fx.cue(Cue.TAP);click() }
        .semantics { selected=state==CellState.SELECTED || state==CellState.LINKED }
        .testTag(tag).padding(horizontal=10.dp,vertical=6.dp),contentAlignment=Alignment.Center) {
        if(term)FitWords(text,NebulaInk,16f,11f,2,weight=FontWeight.Bold,align=TextAlign.Center)
        else FitWords(text,NebulaInk,13.5f,10f,3,align=TextAlign.Center)
    }
}
private enum class CellState { IDLE, SELECTED, LINKED, WRONG, SHOWN }

/** Three dots for the allowed mistakes: filled ones are used up. */
@Composable private fun Misses(used:Int,allowed:Int,label:String="Fehlversuche") {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp),
        modifier=Modifier.semantics(mergeDescendants=true) { contentDescription="$label: $used von $allowed" }) {
        Text(label,color=Haze,fontSize=12.sp)
        val rose=Rose
        val haze=Haze
        repeat(allowed) { i->
            Canvas(Modifier.size(9.dp)) {
                if(i<used)drawCircle(rose) else drawCircle(haze.copy(.6f),style=Stroke(1.2.dp.toPx()))
            }
        }
    }
}

/**
 * Docking at the station: four terms on the left, their meanings shuffled on the right. A cable connects a term to
 * the meaning chosen for it. Three wrong connections and the docking fails; otherwise a hull is repaired.
 */
@Composable private fun Docking(items:List<Entry>,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val n=items.size
    val order=remember(items) { dockOrder(items) }
    val links=remember(items) { mutableStateMapOf<Int,Int>() }
    var left by remember(items) { mutableIntStateOf(-1) }
    var right by remember(items) { mutableIntStateOf(-1) }
    var wrong by remember(items) { mutableStateOf<Pair<Int,Int>?>(null) }
    var misses by remember(items) { mutableIntStateOf(0) }
    var revealed by remember(items) { mutableStateOf(false) }
    val allowed=3
    val tint=Sea
    // A pair is judged the moment both sides are chosen; a wrong cable flashes red for a moment.
    fun judge() {
        if(left<0 || right<0 || frozen)return
        if(order[right]==left) {
            links[left]=right
            if(links.size==n)finish(true,n,"Angedockt. Alle vier Verbindungen stimmen.")
        } else { wrong=left to right;misses++ }
        left=-1;right=-1
    }
    LaunchedEffect(wrong) {
        if(wrong==null)return@LaunchedEffect
        delay(450)
        wrong=null
        if(misses>=allowed && !revealed) { revealed=true;finish(false,links.size,"Andocken fehlgeschlagen. Die richtigen Verbindungen sind jetzt markiert.") }
    }
    val line=tint
    val miss=Rose
    val faint=Haze
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Text("Tippe einen Begriff und dann seine Bedeutung.",color=Milk,fontSize=13.sp,lineHeight=17.sp,modifier=Modifier.weight(1f))
            Misses(misses,allowed)
        }
        Row(Modifier.fillMaxWidth().weight(1f)) {
            Column(Modifier.weight(.4f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                for(i in 0 until n) {
                    val state=when {
                        wrong?.first==i->CellState.WRONG
                        i in links || revealed->CellState.LINKED
                        left==i->CellState.SELECTED
                        else->CellState.IDLE
                    }
                    GameCell(items[i].term,if(frozen && state==CellState.IDLE)CellState.SHOWN else state,tint,"dock-term-$i",true,Modifier.fillMaxWidth().weight(1f)) { left=if(left==i)-1 else i;judge() }
                }
            }
            // The cables between both columns.
            Canvas(Modifier.width(30.dp).fillMaxHeight()) {
                val gap=8.dp.toPx()
                val cell=(size.height-gap*(n-1))/n
                fun y(i:Int)=i*(cell+gap)+cell/2
                val shown=if(revealed)(0 until n).associateWith { i->order.indexOf(i) } else links
                for((i,j) in shown) {
                    val a=Offset(0f,y(i))
                    val z=Offset(size.width,y(j))
                    val path=Path().apply { moveTo(a.x,a.y);cubicTo(size.width*.55f,a.y,size.width*.45f,z.y,z.x,z.y) }
                    drawPath(path,(if(i in links)line else faint).copy(.9f),style=Stroke(2.4.dp.toPx(),cap=StrokeCap.Round))
                    drawCircle(if(i in links)line else faint,3.dp.toPx(),a)
                    drawCircle(if(i in links)line else faint,3.dp.toPx(),z)
                }
                wrong?.let { (i,j)->
                    drawLine(miss,Offset(0f,y(i)),Offset(size.width,y(j)),2.dp.toPx(),StrokeCap.Round,
                        PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),4.dp.toPx())))
                }
            }
            Column(Modifier.weight(.6f).fillMaxHeight(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                for(j in 0 until n) {
                    val state=when {
                        wrong?.second==j->CellState.WRONG
                        order[j] in links || revealed->CellState.LINKED
                        right==j->CellState.SELECTED
                        else->CellState.IDLE
                    }
                    GameCell(items[order[j]].meaning,if(frozen && state==CellState.IDLE)CellState.SHOWN else state,tint,"dock-meaning-$j",false,Modifier.fillMaxWidth().weight(1f)) {
                        right=if(right==j)-1 else j;judge()
                    }
                }
            }
        }
    }
}

/**
 * The lost-property office: eight face-down cards, four terms and their four meanings. Two cards are turned at a
 * time; a matching pair stays open. All pairs within ten attempts bring six sparks.
 */
@Composable private fun Pairs(items:List<Entry>,seed:Int,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    // Card c shows the term of pair c/2 when c is even, its meaning when odd.
    val deck=remember(items) { pairDeck(items,seed) }
    val found=remember(items) { mutableStateListOf<Int>() }
    val open=remember(items) { mutableStateListOf<Int>() }
    var tries by remember(items) { mutableIntStateOf(0) }
    var revealed by remember(items) { mutableStateOf(false) }
    val limit=10
    LaunchedEffect(open.size) {
        if(open.size<2)return@LaunchedEffect
        val (a,b)=open[0] to open[1]
        tries++
        if(a/2==b/2) {
            found+=a/2
            open.clear()
            if(found.size==items.size)finish(true,found.size,"Alle Paare gefunden, in $tries Versuchen.")
        } else {
            delay(900)
            open.clear()
            if(tries>=limit) { revealed=true;finish(false,found.size,"Die Versuche sind aufgebraucht. ${found.size} von ${items.size} Paaren gefunden.") }
        }
    }
    val tint=Honey
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Text("Finde zu jedem Begriff seine Bedeutung.",color=Milk,fontSize=13.sp,lineHeight=17.sp,modifier=Modifier.weight(1f))
            Text("Versuch ${(tries+if(open.size==1)1 else 0).coerceAtMost(limit)} von $limit",color=Haze,fontSize=12.sp)
        }
        for(row in deck.chunked(2)) {
            Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                for(card in row) {
                    val face=card/2 in found || card in open || revealed
                    val entry=items[card/2]
                    MemoryCard(if(card%2==0)entry.term else entry.meaning,card%2==0,face,card/2 in found,tint,"pair-$card",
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
        .clickable(enabled=!face,role=Role.Button) { fx.cue(Cue.TAP);click() }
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
                .padding(horizontal=10.dp,vertical=6.dp),contentAlignment=Alignment.Center) {
                if(term)FitWords(text,NebulaInk,16f,11f,2,weight=FontWeight.Bold,align=TextAlign.Center)
                else FitWords(text,NebulaInk,13.5f,10f,3,align=TextAlign.Center)
            }
        }
    }
}

/**
 * The letter forge of the workshop: the meaning is given, the term lies in shuffled letters. Tapping a letter puts
 * it into the next free slot, tapping a slot gives it back. Each word has two attempts; two of three words refine a
 * module.
 */
@Composable private fun Forge(items:List<Entry>,seed:Int,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    var word by remember(items) { mutableIntStateOf(0) }
    var solved by remember(items) { mutableIntStateOf(0) }
    var attempts by remember(items) { mutableIntStateOf(0) }
    var state by remember(items) { mutableStateOf(CellState.IDLE) }
    val entry=items.getOrNull(word) ?: items.last()
    val letters=remember(items,word) { forgeLetters(entry.term,seed+word) }
    val placed=remember(items,word) { mutableStateListOf<Int>() }
    val fx=LocalSound.current
    LaunchedEffect(placed.size,word) {
        if(placed.size<letters.size || state!=CellState.IDLE)return@LaunchedEffect
        val guess=placed.map { letters[it] }.joinToString("")
        if(guess.equals(entry.term,ignoreCase=true)) {
            state=CellState.LINKED;solved++;fx.cue(Cue.SPARK)
        } else {
            attempts++
            state=if(attempts>=2)CellState.SHOWN else CellState.WRONG
            fx.cue(Cue.LEARN)
        }
        delay(if(state==CellState.WRONG)650 else 1300)
        if(state==CellState.WRONG) { placed.clear();state=CellState.IDLE;return@LaunchedEffect }
        if(word==items.lastIndex) {
            val ok=solved>=2
            finish(ok,solved,if(ok)"$solved von ${items.size} Begriffen geschmiedet. Ein Modul wird veredelt." else "Nur $solved von ${items.size} Begriffen. Die Werkstatt bleibt kalt.")
        } else { word++;attempts=0;state=CellState.IDLE }
    }
    val shift=remember { Animatable(0f) }
    LaunchedEffect(state) { if(state==CellState.WRONG)for(x in listOf(9f,-8f,6f,-3f,0f))shift.animateTo(x,tween(45)) }
    val slotTint=when(state) { CellState.LINKED->Sea; CellState.WRONG,CellState.SHOWN->Rose; else->Milk }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Text("Begriff ${word+1} von ${items.size}",color=Haze,fontSize=12.sp,modifier=Modifier.weight(1f))
            Misses(attempts,2,"Versuche")
        }
        // The meaning stands in a frame, like every question.
        val shape=RoundedCornerShape(18.dp)
        Box(Modifier.fillMaxWidth().clip(shape).background(Panel.copy(.7f)).border(1.dp,Hairline,shape).padding(14.dp)) {
            Text(entry.meaning,color=Milk,fontSize=17.sp,lineHeight=23.sp,fontWeight=FontWeight.SemiBold)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val n=letters.size
            val cell=minOf(36.dp,(maxWidth-4.dp*(n-1))/n)
            Row(Modifier.fillMaxWidth().offset { IntOffset(shift.value.dp.roundToPx(),0) },horizontalArrangement=Arrangement.spacedBy(4.dp,Alignment.CenterHorizontally)) {
                for(i in 0 until n) {
                    val shown=if(state==CellState.SHOWN)entry.term[i].uppercaseChar().toString() else placed.getOrNull(i)?.let { letters[it].toString() } ?: ""
                    val s=RoundedCornerShape(8.dp)
                    Box(Modifier.width(cell).height(cell*1.25f).clip(s).background(Night.copy(.5f)).border(1.5.dp,slotTint.copy(if(shown.isEmpty()).25f else .8f),s)
                        .clickable(enabled=!frozen && state==CellState.IDLE && i<placed.size,role=Role.Button) { fx.cue(Cue.TAP);placed.removeAt(i) }
                        .testTag("slot-$i"),contentAlignment=Alignment.Center) {
                        Text(shown,color=slotTint,fontWeight=FontWeight.Bold,fontSize=(cell.value*.5f).sp,maxLines=1)
                    }
                }
            }
        }
        if(state==CellState.SHOWN)Text("Gesucht war: ${entry.term}",color=Rose,fontSize=14.sp)
        else if(state==CellState.LINKED)Text("Richtig: ${entry.term}",color=Sea,fontSize=14.sp)
        FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterHorizontally),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            letters.forEachIndexed { i,c->
                val used=i in placed
                Box(Modifier.size(46.dp).alpha(if(used).25f else 1f).choice(false,Honey,14.dp,i*13+word)
                    .clickable(enabled=!frozen && !used && state==CellState.IDLE,role=Role.Button) { fx.cue(Cue.TAP);placed+=i }
                    .semantics { contentDescription="Buchstabe $c" }.testTag("letter-$i"),contentAlignment=Alignment.Center) {
                    Text(c.toString(),color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=20.sp)
                }
            }
        }
    }
}

/**
 * The lightning round of the rush moon: a term and a meaning, right or not? Thirty seconds, one spark for every
 * right answer, at most eight. Half of the meanings belong to another term of the round.
 */
@Composable private fun Blitz(items:List<Entry>,seed:Int,frozen:Boolean,finish:(Boolean,Int,String)->Unit) {
    val cards=remember(items) { blitzCards(items,seed) }
    val seconds=30
    var started by remember(items) { mutableStateOf(false) }
    var left by remember(items) { mutableIntStateOf(seconds*10) }
    var index by remember(items) { mutableIntStateOf(0) }
    var right by remember(items) { mutableIntStateOf(0) }
    var flash by remember(items) { mutableStateOf<Boolean?>(null) }
    val fx=LocalSound.current
    var over by remember(items) { mutableStateOf(false) }
    fun stop() {
        if(over)return
        over=true
        val sparks=right.coerceAtMost(8)
        finish(right>0,right,if(right>0)"$right richtig. +$sparks Funken." else "Keine richtige Antwort. Diesmal keine Funken.")
    }
    LaunchedEffect(started) {
        if(!started)return@LaunchedEffect
        while(left>0 && !over) { delay(100);left-- }
        stop()
    }
    fun answer(says:Boolean) {
        if(!started || over || frozen || flash!=null)return
        val ok=cards[index].third==says
        if(ok)right++
        flash=ok
        fx.cue(if(ok)Cue.TAP else Cue.LEARN)
    }
    LaunchedEffect(flash) {
        if(flash==null)return@LaunchedEffect
        delay(380)
        flash=null
        if(index>=cards.lastIndex)stop() else index++
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Text("Passt die Bedeutung zum Begriff?",color=Milk,fontSize=13.sp,modifier=Modifier.weight(1f))
            Digit("${(left+9)/10} s",18,if(left<=50)Rose else Honey,Modifier.semantics { contentDescription="${(left+9)/10} Sekunden übrig" })
        }
        val sea=Sea
        val track=Haze.copy(.2f)
        Canvas(Modifier.fillMaxWidth().height(6.dp)) {
            drawRoundRect(track,cornerRadius=CornerRadius(size.height/2))
            drawRoundRect(sea,size=Size(size.width*left/(seconds*10f),size.height),cornerRadius=CornerRadius(size.height/2))
        }
        val shape=RoundedCornerShape(20.dp)
        val edge=when(flash) { true->Sea; false->Rose; null->Milk.copy(.12f) }
        Column(Modifier.fillMaxWidth().weight(1f).clip(shape).background(Panel.copy(.72f)).border(1.5.dp,edge,shape).padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally) {
            if(!started) {
                Text("30 Sekunden, so viele Antworten wie möglich. Jede richtige bringt einen Funken, höchstens acht.",color=Milk,
                    fontSize=15.sp,lineHeight=21.sp,textAlign=TextAlign.Center)
            } else {
                val (term,meaning,_)=cards[index]
                Text(term,color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=24.sp,lineHeight=28.sp,textAlign=TextAlign.Center,
                    modifier=Modifier.testTag("blitz-term"))
                Text(meaning,color=Haze,fontSize=17.sp,lineHeight=23.sp,textAlign=TextAlign.Center)
                Text("$right richtig",color=Sea,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
            }
        }
        if(!started)Action("Blitzrunde starten",!frozen,Honey,23) { started=true }
        else Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) { Action("Stimmt nicht",!over && !frozen,Rose,-1,Modifier.testTag("blitz-no")) { answer(false) } }
            Box(Modifier.weight(1f)) { Action("Stimmt",!over && !frozen,Sea,-1,Modifier.testTag("blitz-yes")) { answer(true) } }
        }
    }
}
