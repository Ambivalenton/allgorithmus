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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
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

/** The drawing and the controls share the same orbital palette. Index -1 denotes the planet. */
internal fun Body.orbitTint(index:Int):Color {
    if(index<0)return subject.color
    val dust=lerp(subject.color,Color(0xffeef0ff),.5f)
    return lerp(dust,Color(0xff9aa0b8),(.12f*index).coerceAtMost(1f))
}

/**
 * The macro view of a planet with moons, like the system map one level closer: the planet in the middle, its moons
 * on their orbits, the rocket parked at the edge. Tapping the planet or a moon chooses it as the target ([chosen]
 * -1 is the planet). [flight] moves the rocket along its course to the target.
 */
@Composable private fun PlanetSystem(b:Body,o:Orbit,chosen:Int,select:(Int)->Unit,flight:()->Float,pilot:Pilot,level:Float,modifier:Modifier=Modifier) {
    val time by orbitClock()
    val vessel=remember { Vessel() }
    val fx=LocalSound.current
    val gold=Honey
    val milk=Milk
    val haze=Haze
    val glass=Night
    val measurer=rememberTextMeasurer()
    val count=b.moons.size
    val paths=remember(b) { List(count) { LunarPath(it,count,b.index*7+b.subject.ordinal) } }
    val tone=b.subject.color
    val moonTones=remember(b) { List(count) { b.orbitTint(it) } }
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
            val wide=reachOf(k)*r
            val corner=c-Offset(wide,wide*FLAT)
            val oval=Size(wide*2,wide*FLAT*2)
            rotate(p.tilt*360f/TAU,c) {
                when {
                    k==chosen->drawOval(gold.copy(.7f),corner,oval,style=Stroke(1.3.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(),5.dp.toPx()),-time*4.dp.toPx())))
                    k==o.moon->drawOval(haze.copy(.2f),corner,oval,style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(),6.dp.toPx()))))
                    else->drawOval(milk.copy(.16f),corner,oval,style=Stroke(1.dp.toPx()))
                }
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
            // The moons wake up together with their planet.
            moon(spot,s,lerp(ashen(moonTones[k]),moonTones[k],level),light,if(done).5f else 1f)
            // Two small craters make the moons more than dots.
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).25f else .45f),s*.22f,spot+Offset(-s*.3f,s*.25f))
            drawCircle(lerp(moonTones[k],Color.Black,.25f).copy(if(done).2f else .35f),s*.14f,spot+Offset(s*.35f,s*.05f))
            if(done)badge(spot+Offset(s*.85f,-s*.85f),glass,haze)
            if(done && parked!=null && flying<=0f && depth<0)dock(spot).let { rocket(it,heading(it),time,pilot=pilot) }
        }
        for((p,d,k) in spots)if(d<0)drawMoon(p,d,k)
        if(level>0f)radiance(c,r,paints(b.kind,tone),time,0f,0f,level)
        world(c,r,b.kind,tone,light,b.rings,time/40f,b.grain,level,time,vessel)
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
            val ink=if(glass.luminance()>.5f)lerp(tone,Color.Black,.45f) else tone
            val text=measurer.measure(name,TextStyle(color=if(chosen<0)ink else milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=11.sp))
            val w=text.size.width+14.dp.toPx()
            val h=text.size.height+6.dp.toPx()
            val below=target.y+ring+6.dp.toPx()+h<size.height
            val top=if(below)target.y+ring+6.dp.toPx() else target.y-ring-6.dp.toPx()-h
            val left=(target.x-w/2).coerceIn(2.dp.toPx(),size.width-w-2.dp.toPx())
            drawRoundRect(glass.copy(.88f),Offset(left,top),Size(w,h),CornerRadius(h/2))
            drawRoundRect((if(chosen<0)ink else gold).copy(.75f),Offset(left,top),Size(w,h),CornerRadius(h/2),style=Stroke(1.2.dp.toPx()))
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
@Composable private fun Fact(icon:Int,label:String,value:String,tint:Color,modifier:Modifier=Modifier) {
    Column(modifier.semantics(mergeDescendants=true) {}) {
        FactLabel(icon,label,tint)
        Text(value,color=tint,fontSize=15.sp,lineHeight=18.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun FactLabel(icon:Int,label:String,tint:Color)=
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
        Glyph(icon,tint.copy(.8f),Modifier.size(12.dp))
        Text(label,color=Haze,fontSize=12.sp,fontWeight=FontWeight.Medium,maxLines=1)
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
    if(board)Board(vm,v,{board=false})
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
        if(!tight)AdaHint(s,v,"orbit","Du kannst einen Mond besuchen, vor oder nach der Landung.",vm)
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {},verticalAlignment=Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Label(b.subject.title,tone)
                Lettered(b.name,sky.tongue,sky.script,18,Milk.copy(.92f))
            }
            Column(horizontalAlignment=Alignment.End) {
                Label("Monde",Haze)
                Text(if(o.moon<0)"Einer möglich" else "Besucht",color=if(o.moon<0)Sea else Haze,fontSize=12.sp,lineHeight=15.sp)
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).heightIn(min=150.dp).bleed(20.dp)) {
            PlanetSystem(b,o,chosen,{ if(!flight.isRunning)chosen=it },{ flight.value },v.pilot,v.tintOf(b.index),Modifier.fillMaxSize().testTag("orbit"))
        }
        // The card of the target: the planet or one moon. Arrow keys step through them without aiming at moving bodies.
        val targets=listOf(-1)+b.moons.indices
        val back=targets[(targets.indexOf(chosen)-1).mod(targets.size)]
        val next=targets[(targets.indexOf(chosen)+1).mod(targets.size)]
        Line {
            OrbitArrow(false,b.orbitTint(back)) { if(!flight.isRunning)chosen=back }
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(if(chosen<0)b.kind.title else "Mond · ${b.moons[chosen].title}",color=Milk,fontWeight=FontWeight.Bold,fontSize=17.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Text("${targets.indexOf(chosen)+1} von ${targets.size}",color=Haze,fontSize=12.sp)
            }
            OrbitArrow(true,b.orbitTint(next)) { if(!flight.isRunning)chosen=next }
        }
        AnimatedContent(chosen,transitionSpec={
            if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
            else (fadeIn(tween(190))+scaleIn(spring(.65f,360f),initialScale=.94f)) togetherWith
                (fadeOut(tween(125))+scaleOut(tween(140),targetScale=.96f))
        },label="Orbitziel") { k->
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                if(k<0) {
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Fact(G.TARGET,"Ziel",if(o.landed)(if(b.index in v.visited)"leuchtet" else "${(v.tintOf(b.index)*100).roundToInt()} % bunt") else landingText(vm,v,b.index),Honey,Modifier.weight(1f))
                        Fact(G.COIN,"Belohnung",if(b.kind==Stop.DWARF)"Paket" else "+${b.kind.reward}",Sea,Modifier.weight(1f))
                        Fact(G.SHIELD,"Kampf",b.kind.text.substringBefore(','),Milk,Modifier.weight(1.4f))
                    }
                    if(o.landed)Text("Noch einen Mond besuchen oder weiter zum Shop?",color=Haze,fontSize=13.sp,lineHeight=17.sp)
                    else Action("Landen",vm.hasGame && !vm.busy,Iris,23) { go { vm.enter() } }
                } else {
                    val m=b.moons[k]
                    val spec=v.moonSpec(b.index,k)
                    Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        Fact(G.MOON,"Spiel",spec.game.title,Milk,Modifier.weight(1.3f))
                        Column(Modifier.weight(.75f)) { FactLabel(2,"Stufe",Honey);Box(Modifier.padding(vertical=6.dp)) { Level(spec.level) } }
                        Fact(G.COIN,"Belohnung",spec.reward(m),Sea,Modifier.weight(1.3f))
                    }
                    if(!tight)Text(spec.game.text,color=Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    when {
                        o.moon==k->Text("Schon besucht",color=Haze,fontSize=13.sp)
                        o.moon>=0->Text("Nur ein Mond je Planet",color=Haze,fontSize=13.sp)
                        else->Action("Mond anfliegen",!vm.busy,Iris,23) { go { vm.visitMoon(k) } }
                    }
                }
            }
        }
        when {
            o.landed->Ghost("Weiterfliegen",G.SHOP,Sea,!vm.busy && !flight.isRunning,Modifier.testTag("orbit-leave"),note=if(o.moon>=0)null else if(tight)"Im Shop alles −1 Funken" else "Ohne Mond ist im Shop alles 1 Funken billiger") { vm.leaveOrbit() }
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
internal fun Voyage.moonPlay(lex:List<Entry>,book:Wordbook):Play? {
    val spec=moonHere
    if(!spec.game.ready(lex,book))return null
    return deal(spec,lex,orbiting?.subject,moonSeed,book)
}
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

private fun Voyage.rewardChips(score:Int):List<String> {
    val paid=withMoonReward(score)
    return buildList {
        if(paid.hulls>hulls)add("+1 Leben")
        if(paid.stars!=stars)add(if(moonHere.level==3)"2 Sternkarten" else "Sternkarte")
        if(paid.modules!=modules)add(Moon.WORKSHOP.reward(moonHere.level))
        if(paid.funds>funds)add("+${paid.funds-funds} Funken")
    }
}

/**
 * The landing on a moon: the surface with the planet in its sky, then the moon's game at its level. The result
 * stays on screen until the learner continues.
 */
@Composable fun MoonLanding(vm:Cabin,v:Voyage) {
    val m=v.moon ?: return
    val b=v.orbiting
    val spec=v.moonHere
    val lex=remember(vm.hasGame,vm.mind.bank.size) { lexicon(vm.mind.bank) }
    val play=remember(lex,v.moonSeed,spec) { v.moonPlay(lex,vm.words) }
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
            FluidBadge(Sea,"Belohnung: "+spec.reward(m)) {
                Text(spec.reward(m),color=NebulaInk,fontWeight=FontWeight.Bold,fontSize=13.sp,maxLines=1,style=androidx.compose.ui.text.TextStyle(shadow=NebulaShadow))
            }
        }
        // On short screens the letters need the room of the horizon.
        if(!tight || !spec.game.scored)MoonSurface(b,v.pilot,b?.let { v.tintOf(it.index) } ?: 1f,Modifier.fillMaxWidth().height(if(tight)44.dp else 64.dp).bleed(20.dp))
        GameBoard(play,v.moonSeed,v.pilot,"moon",v.afterMoon,"Ohne Belohnung weiter",!vm.busy,v::rewardChips) { ok,score->
            if(vm.state.voyage==v)vm.moonResult(ok,score)
        }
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
@Composable private fun MoonSurface(b:Body?,pilot:Pilot,level:Float,modifier:Modifier) {
    val vessel=remember { Vessel() }
    val time by orbitClock()
    val tone=b?.subject?.color ?: Color(0xffc9cfe8)
    Canvas(modifier.clipToBounds().clearAndSetSemantics {}) {
        val w=size.width
        val h=size.height
        if(b!=null)world(Offset(w*.8f,h*.42f),h*.3f,b.kind,tone,Offset(-.62f,-.78f),b.rings,time/40f,b.grain,level,time,vessel)
        val dust=lerp(lerp(tone,Color(0xffeef0ff),.55f),Color(0xff8b8fa6),.35f)
        // The ground runs from edge to edge and sinks into the dark below, so the horizon has no ends and no cut.
        val top=h*.7f
        val sag=h*.16f
        val c0=w*.42f
        val big=(w-c0)*(w-c0)/(2*sag)
        val c=Offset(c0,top+big)
        drawCircle(Brush.verticalGradient(0f to dust,.55f to lerp(dust,Color.Black,.5f),1f to dust.copy(0f),startY=top,endY=h),big,c)
        drawCircle(Color.White.copy(.22f),big,c,style=Stroke(1.5.dp.toPx()))
        fun ground(x:Float)=c.y-sqrt((big*big-(x-c.x)*(x-c.x)).coerceAtLeast(0f))
        for((x,s) in listOf(.08f to .05f,.55f to .07f,.7f to .035f,.92f to .05f)) {
            val p=Offset(w*x,ground(w*x)+h*.1f)
            drawOval(lerp(dust,Color.Black,.3f).copy(.6f),p-Offset(w*s,h*.05f),Size(2*w*s,h*.1f))
        }
        val foot=Offset(w*.24f,ground(w*.24f))
        rocket(foot-Offset(0f,(shipFoot(pilot)*.19f-3f)*1.25f.dp.toPx()),-PI.toFloat()/2,time,1.25f,0f,pilot)
    }
}

