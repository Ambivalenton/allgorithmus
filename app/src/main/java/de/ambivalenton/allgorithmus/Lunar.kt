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
@Composable private fun PlanetSystem(b:Body,o:Orbit,chosen:Int,select:(Int)->Unit,flight:()->Float,pilot:Pilot,modifier:Modifier=Modifier) {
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
        // The target: a reticle around the planet or the chosen moon.
        val target=if(chosen<0)c else spots.getOrNull(chosen)?.first ?: c
        val ring=if(chosen<0)r+9.dp.toPx() else moonSize+8.dp.toPx()
        val flying=flight()
        // After a moon visit the rocket stands on that moon's rim, nose towards the target. It moves with the moon and
        // hides behind the planet together with it.
        val parked=if(o.moon>=0 && !o.landed)spots.getOrNull(o.moon) else null
        fun dock(spot:Offset):Offset {
            val d=target-spot
            val l=d.getDistance()
            return if(l<1f)spot+Offset(0f,-(moonSize+3.dp.toPx())) else spot+d/l*(moonSize+3.dp.toPx())
        }
        fun heading(from:Offset)=(target-from).let { if(it.getDistance()<1f)-PI.toFloat()/2 else atan2(it.y,it.x) }
        fun drawMoon(spot:Offset,depth:Float,k:Int) {
            val s=moonSize*(1f+.12f*depth)*(1f+.06f*k.coerceAtMost(1))
            val done=k==o.moon
            moon(spot,s,moonTones[k],light,if(done).5f else 1f)
            // Two small craters make the moons more than dots.
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).25f else .45f),s*.22f,spot+Offset(-s*.3f,s*.25f))
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).2f else .35f),s*.14f,spot+Offset(s*.35f,s*.05f))
            if(done)badge(spot+Offset(s*.85f,-s*.85f),glass,haze)
            if(done && parked!=null && flying<=0f && depth<0)dock(spot).let { rocket(it,heading(it),time,pilot=pilot) }
        }
        for((p,d,k) in spots)if(d<0)drawMoon(p,d,k)
        planet(c,r,b.kind,tone,light,b.rings,time/40f,b.index*7,if(o.landed).6f else 1f)
        if(o.landed)badge(c+Offset(r*.8f,-r*.8f),glass,haze)
        for((p,d,k) in spots)if(d>=0)drawMoon(p,d,k)
        reticle(target,ring,gold,time)
        // The rocket waits at the last place it visited and shows its course.
        val home=when {
            parked!=null->dock(parked.first)
            o.landed->c+Offset(r*.75f,-r*1.05f)
            else->null
        } ?: Offset(26.dp.toPx(),size.height-24.dp.toPx())
        // Between a moon and its planet the way is often shorter than the reticle: then the nose alone points the way,
        // and behind the planet nothing is drawn over it.
        val gap=(target-home).getDistance()-ring
        when {
            flying>0f->course(home,target,gold,time,flying,(ring/density+2f),pilot)
            parked!=null && parked.second<0->{}
            parked!=null && gap<36.dp.toPx()->rocket(home,heading(home),time,pilot=pilot)
            else->course(home,target,gold,time,0f,(ring/density+2f),pilot)
        }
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
        Text(value,color=tint,fontSize=15.sp,lineHeight=18.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

/**
 * The orbit of a planet with moons. The rocket flies to the planet (the landing, the fight) or to one moon (a short
 * game with a reward). The fuel reaches one moon, before or after the landing. After the landing the flight goes on
 * to the shop. Once the orbit is entered there is no way back to the system: the choice is made.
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
            PlanetSystem(b,o,chosen,{ if(!flight.isRunning)chosen=it },{ flight.value },v.pilot,Modifier.fillMaxSize().testTag("orbit"))
        }
        // The card of the target: the planet or one moon. Arrow keys step through them without aiming at moving bodies.
        val targets=listOf(-1)+b.moons.indices
        Line {
            OrbitArrow(false,lerp(tone,Sea,.3f)) { chosen=targets[(targets.indexOf(chosen)-1).mod(targets.size)] }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(if(chosen<0)b.kind.title else "Mond · ${b.moons[chosen].title}",color=Milk,fontWeight=FontWeight.Bold,fontSize=17.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("${targets.indexOf(chosen)+1} von ${targets.size}",color=Haze,fontSize=12.sp)
            }
            OrbitArrow(true,tone) { chosen=targets[(targets.indexOf(chosen)+1).mod(targets.size)] }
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
                    val spec=v.moonSpec(b.index,k)
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.Bottom) {
                        Fact("Spiel",spec.game.title,Milk,Modifier.weight(1.3f))
                        Column(Modifier.weight(.6f)) { Text("Stufe",color=Haze,fontSize=12.sp,fontWeight=FontWeight.Medium);Box(Modifier.padding(vertical=6.dp)) { Level(spec.level) } }
                        Fact("Belohnung",m.reward(spec.level),Sea,Modifier.weight(1.3f))
                    }
                    if(!tight)Text(spec.game.text,color=Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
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
        }
    }
}
@Composable private fun OrbitArrow(forward:Boolean,tint:Color,step:()->Unit) {
    FluidArrow(forward,tint,if(forward)"Nächstes Ziel im Orbit" else "Vorheriges Ziel im Orbit",extent=52.dp,click=step)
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

/** The seed of the moon game at this stop: the same moon always deals the same tasks. */
internal val Voyage.moonSeed get()=seed*31+system*977+stop*61+fights*13+(orbit?.planet ?: -1)*101+(orbit?.moon ?: 0)*7
/** What the visited moon deals. Term games need the catalog; null when it is missing. */
internal fun Voyage.moonPlay(lex:List<Entry>):Play? {
    val spec=moonHere
    if(spec.game.words && lex.size<16)return null
    return deal(spec,lex,orbiting?.subject,moonSeed)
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
 * The landing on a moon: the surface with the planet in its sky, then the moon's game at its level. The result
 * stays on screen until the learner continues.
 */
@Composable fun MoonLanding(vm:Cabin,v:Voyage) {
    val m=v.moon ?: return
    val b=v.orbiting
    val spec=v.moonHere
    val lex=remember(vm.hasGame,vm.mind.bank.size) { lexicon(vm.mind.bank) }
    val play=remember(lex,v.moonSeed,spec) { v.moonPlay(lex) }
    var end by remember(v.nonce) { mutableStateOf<MoonEnd?>(null) }
    val fx=LocalSound.current
    val finish:(Boolean,Int,String)->Unit={ ok,score,text->
        if(end==null) { end=MoonEnd(ok,score,text);fx.cue(if(ok)Cue.SPARK else Cue.LEARN) }
    }
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=18.dp),verticalArrangement=Arrangement.spacedBy(if(tight)8.dp else 10.dp)) {
        Line {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    Label(spec.game.title,Iris)
                    Level(spec.level)
                }
                Title("Mond · ${m.title}",if(tight)20 else 24)
            }
            FluidBadge(Sea,"Belohnung: "+m.reward(spec.level)) {
                Text(m.reward(spec.level),color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=13.sp,maxLines=1,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
            }
        }
        MoonSurface(b,v.pilot,Modifier.fillMaxWidth().height(if(tight)44.dp else 64.dp).bleed(20.dp))
        val e=end
        Box(Modifier.fillMaxWidth().weight(1f)) {
            val frozen=end!=null
            val seed=v.moonSeed
            if(play==null)Text("Dieser Mond braucht den KDM-Katalog.",color=Milk,fontSize=15.sp)
            else PlayGame(play,seed,frozen,finish)
            // A solved game earns a real moment: a drop of light springs up with the cheering pilot and the rewards.
            if(e!=null && e.success)SolvedBubble(cheer(v.moonSeed,e.verdict.contains("ohne Fehler")),e.verdict,
                if(m==Moon.RUSH)emptyList() else m.reward(spec.level).split(" · "),v.pilot,Modifier.align(Alignment.BottomCenter).testTag("moon-verdict"))
        }
        if(e!=null) {
            if(!e.success)Text(e.verdict,color=Rose,fontWeight=FontWeight.Bold,fontSize=16.sp,lineHeight=20.sp,modifier=Modifier.testTag("moon-verdict"))
            Action(v.afterMoon,!vm.busy,Iris) { vm.moonResult(e.success,e.score) }
        } else if(play==null) Action(v.afterMoon,!vm.busy,Iris) { vm.moonResult(false) }
        else Ghost("Ohne Belohnung weiter",3,Haze) { vm.moonResult(false) }
    }
}

/** The level as three small dots, filled up to [level]. */
@Composable fun Level(level:Int,tint:Color=Honey) {
    val faint=Haze
    Row(horizontalArrangement=Arrangement.spacedBy(3.dp),modifier=Modifier.semantics(mergeDescendants=true) { contentDescription="Stufe $level von 3" }) {
        repeat(3) { i->
            Canvas(Modifier.size(7.dp)) { if(i<level)drawCircle(tint) else drawCircle(faint.copy(.6f),style=Stroke(1.2.dp.toPx())) }
        }
    }
}

/** The moon's horizon: grey dust with craters, the rocket landed on it, the planet low in the black sky. */
@Composable private fun MoonSurface(b:Body?,pilot:Pilot,modifier:Modifier) {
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
        rocket(foot-Offset(0f,(shipFoot(pilot)*.19f-3f)*1.25f.dp.toPx()),-PI.toFloat()/2,time,1.25f,0f,pilot)
    }
}

