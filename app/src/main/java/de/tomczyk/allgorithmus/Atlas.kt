package de.tomczyk.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

private val celestial=listOf(0xffffb576,0xffffdb79,0xff76e1ed,0xff9fa9ff,0xffff92e3,0xff99cdfa,
    0xff8ef3bf,0xffff90a9,0xff5ddefd,0xffffac75,0xffa3e68b,0xffc7a8ff,0xffe6da92).map { Color(it) }
private val lunar=listOf(0xffffdb78,0xffff9ab1,0xffc3adff,0xffffa46e,0xff85defa,0xff80f2cf).map {Color(it)}
private val shadow=Color(0xff141730)
private val emblems=listOf(
    "M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12M14 12A2 2 0 1 1 10 12A2 2 0 1 1 14 12",
    "M3 6L5 8L9 4M13 6H21M3 16L5 18L9 14M13 16H21",
    "M4 5H20M4 12H8M16 12H20M4 19H17",
    "M4 6H11M7.5 2.5V9.5M15 6H21M5 15L10 20M10 15L5 20M15 16H21M15 20H21",
    "M4 18L5 13L16 2L22 8L11 19L4 20Z",
    "M12 2Q13 10 22 12Q13 13 12 22Q11 13 2 12Q11 11 12 2Z M19 2V6M17 4H21",
    "M12 4V20M4 12H20",
    "M3 9L8 4L13 9M8 4V20M12 14L16 19L21 14M16 19V5",
    "M14 2L4 14H11L10 22L20 9H13Z",
    "M3 6V18M10 6Q6 6 6 12Q6 18 10 18Q14 18 14 12Q14 6 10 6M20 6V18",
    "M3 6L12 2L21 6V17L12 22L3 17ZM4 7L12 12L20 7M12 12V21"
).map { it.shape() }
private val settled="M4 13L9 18L20 6".shape()
private val rewards=listOf("+24 ✦","+2 ♥","×3 · frei","×4 · Zeit","×5 · Byte","+1 Modul")
private fun Kind.short()=when(this){
    Kind.SINGLE->"Auswahl";Kind.MULTI->"Zwei Treffer";Kind.TERM->"Lücke";Kind.NUMBER->"Rechnen";Kind.TEXT->"Freitext"
}
private fun DrawScope.orb(r:Float,c:Color,mark:Int,moon:Boolean,t:Float,done:Boolean,ring:Boolean) {
    val o=center
    val hi=lerp(c,Color.White,.62f)
    val low=lerp(c,shadow,.57f)
    drawCircle(Brush.radialGradient(listOf(c.copy(.30f),Color.Transparent),o,r*1.52f),r*1.52f)
    fun belt(front:Boolean) {
        if(!ring || moon || done)return
        rotate(-21f+t*3f,o) {
            for((idx,factor) in listOf(1.13f,1.26f,1.38f).withIndex()){
                val radius=r*factor
                drawArc(lerp(c,Color.White,.42f).copy(if(front && idx==1).95f else .52f),
                    if(front)0f else 180f,180f,false,o-Offset(radius,radius*.32f),
                    Size(radius*2,radius*.64f),style=Stroke(r*if(idx==1).087f else .025f))
            }
            if(front)star(o+Offset(-1.19f*r,.14f*r),.093f*r,hi)
        }
    }
    belt(false)
    drawCircle(Brush.radialGradient(listOf(hi,c,low),o-Offset(r*.26f,r*.36f),1.42f*r),r)
    val outline=Path().apply {addOval(Rect(o,r))}
    clipPath(outline) {
        if(moon) {
            for(i in 0..3)drawCircle(shadow.copy(.16f),r*(.11f+.045f*i),
                o+Offset(cos(i*1.8f+mark),sin(i*1.8f+mark))*r*.82f)
        } else rotate(-24f+3f*t) {
            for(i in -1..1)drawArc(Color.White.copy(.24f),5f,170f,false,
                o+Offset(-1.3f*r,(-.68f+i*.65f+t*.05f)*r),Size(r*2.6f,r*1.04f),
                style=Stroke(if(i==0)r*.27f else r*.11f))
        }
    }
    drawCircle(hi.copy(.72f),r,style=Stroke(r*.035f))
    belt(true)
    val k=r*.052f
    translate(o.x-12*k,o.y-12*k) {
        scale(k,Offset.Zero) {
            drawPath(if(done)settled else emblems[mark],shadow,style=Stroke(if(done)4.5f else 3.1f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

@Composable fun Planet(w:World,modifier:Modifier,moon:Moon?=null,done:Boolean=false,mini:Boolean=false,phase:Float=0f) {
    val tick by drift(if(mini)42000 else 9600)
    val tone=if(done)Color(0xff9ca7be) else if(moon==null)celestial[w.color] else lunar[moon.ordinal]
    Canvas(modifier) {
        val a=tick*6.283f+phase
        val r=size.minDimension*if(mini).335f else if(w.rings && moon==null).35f else .407f
        orb(r,tone,if(moon==null)w.kind.ordinal else 5+moon.ordinal,moon!=null,sin(a),done,w.rings)
        if(mini && !done)for(j in w.moons.indices) {
            val p=a+6.283185f*j/w.moons.size
            val c=lunar[w.moons[j].ordinal]
            val satellite=center+Offset(cos(p),sin(p))*r*1.295f
            drawCircle(shadow.copy(.85f),r*.188f,satellite)
            drawCircle(c,r*.152f,satellite)
            drawCircle(Color.White.copy(.66f),r*.046f,satellite-Offset(r*.043f,r*.046f))
        }
    }
}

@Composable private fun Chart(f:Flight,choose:(Int,Int,Offset)->Unit) {
    val sys=f.map
    val fx=LocalSound.current
    val n=sys.worlds.size
    val coords=remember(f.seed,f.sector) { orbits(n,f.seed xor (f.sector*291)) }
    val lines=Haze
    val trail=Sea
    val accent=Honey
    val phase by drift(128000)
    val calm=LocalCalm.current
    val enter=remember { Animatable(if(calm)1f else .56f) }
    LaunchedEffect(Unit){if(!calm)enter.animateTo(1f,spring(.74f,175f))}
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { scaleX=enter.value;scaleY=enter.value }) {
        val w=maxWidth
        val h=maxHeight
        val diameter=minOf(w,h)
        val side=when {
            n>=10->minOf(48.dp,diameter*.145f)
            n>6->minOf(56.dp,diameter*.162f)
            else->(diameter*.18f).coerceIn(48.dp,78.dp)
        }
        fun anchor(x:Float,y:Float,d:Dp)=Modifier.offset(w/2+diameter*x-d/2,h/2+diameter*y-d/2).size(d)
        val textStyle=TextStyle(fontSize=12.sp,lineHeight=16.sp)
        val measure=rememberTextMeasurer()
        val density=LocalDensity.current
        val showNames=n<=6 && !f.finished && h>=338.dp && w>=300.dp && density.fontScale<=1.28f
        val names=remember(sys,density,measure,showNames){
            if(!showNames)emptyList() else sys.worlds.map { world->
                val m=measure.measure(world.name,style=textStyle).size
                with(density){ Size(m.width.toDp().value+16f,m.height.toDp().value+6f) }
            }
        }
        // Recompute only drawn coordinates, leaving the hit targets and composables stable.
        val labels=remember(sys,coords,w,h,side,names,f.trail) { derivedStateOf {
            val span=diameter.value
            val centers=coords.map { val t=it.current(phase); Offset(w.value/2+it.xAt(t)*span,h.value/2+it.yAt(t)*span) }
            buildMap<Int,Rect> {
                for((i,dim) in names.withIndex()) {
                    if(i in f.trail)continue
                    val c=centers[i]
                    val half=side.value*.51f
                    val down=if(c.y<h.value/2)-1f else 1f
                    val x=(c.x-dim.width/2).coerceIn(2f,w.value-dim.width-2f)
                    for(sign in listOf(down,-down)) {
                        val y=c.y+sign*(half+dim.height/2+2)-dim.height/2
                        val rect=Rect(Offset(x,y),dim)
                        if(y<1 || rect.bottom>h.value-1 || values.any {it.overlaps(rect.inflate(3f))})continue
                        if(centers.any {rect.inflate(half).contains(it)})continue
                        if(rect.inflate(if(sys.suns.size==1)span*.115f else span*.15f).contains(Offset(w.value/2,h.value/2)))continue
                        put(i,rect)
                        break
                    }
                }
            }
        } }
        Canvas(Modifier.fillMaxSize()) {
            val a=phase*6.283f
            val span=size.minDimension
            for((i,ring) in coords.withIndex()) {
                val radius=ring.radius*span
                val top=center-Offset(radius,radius*ring.ratio)
                val extent=Size(radius*2,radius*2*ring.ratio)
                val color=if(i in f.trail)trail else lines
                rotate(ring.tilt*180f/PI.toFloat()) {
                    drawOval(color.copy(if(n>8).18f else .30f),top,extent,style=Stroke(.85.dp.toPx()))
                    val angle=ring.current(phase)*180f/PI.toFloat()
                    drawArc(color.copy(.65f),angle-31,28f,false,top,extent,style=Stroke(1.45.dp.toPx(),cap=StrokeCap.Round))
                    val alpha=ring.current(phase)+PI.toFloat()+sin(a+i)*.3f
                    drawCircle(color.copy(.56f),1.5.dp.toPx(),center+Offset(cos(alpha),sin(alpha)*ring.ratio)*radius)
                }
            }
            val r=span*(if(f.finished).31f else .19f)
            drawCircle(Brush.radialGradient(listOf(accent.copy(.18f),Color.Transparent),center,r),r)
        }
        for((i,point) in coords.withIndex()) {
            val planet=sys.worlds[i]
            val done=i in f.trail
            val d=side.coerceAtLeast(48.dp)
            val actual=if(done)32.dp else side
            val name=names.getOrNull(i)
            if(name!=null && !done)Box(Modifier.size(name.width.dp,name.height.dp).graphicsLayer {
                    val rect=labels.value[i]
                    alpha=if(rect==null)0f else 1f
                    translationX=(rect?.left ?: 0f).dp.toPx()
                    translationY=(rect?.top ?: 0f).dp.toPx()
                }
                .background(Night.copy(.87f),CircleShape),contentAlignment=Alignment.Center) {
                Text(planet.name,color=lines,style=textStyle,maxLines=1)
            }
            Box(anchor(point.x,point.y,d).graphicsLayer {
                if(!calm) {
                    val t=point.current(phase)
                    translationX=diameter.toPx()*(point.xAt(t)-point.x)
                    translationY=diameter.toPx()*(point.yAt(t)-point.y)
                }
                alpha=if(f.finished).38f else if(done).6f else 1f
            },contentAlignment=Alignment.Center) {
                Planet(planet,Modifier.size(actual),done=done,mini=true,phase=i.toFloat())
                // Only the touch surface clips its ripple. Satellites have independent bounds.
                Box(Modifier.matchParentSize().clip(CircleShape).testTag("planet-$i").semantics {
                    contentDescription="${planet.name} · ${planet.subject} · ${planet.kind.short()} · ${planet.moons.size} Monde"+if(done)" · besucht" else ""
                }.clickable(enabled=!done) {
                    fx.cue(Cue.TAP)
                    val angle=point.current(phase)
                    choose(i,-1,Offset(point.xAt(angle)*diameter.value/w.value,point.yAt(angle)*diameter.value/h.value))
                })
            }
        }
        for((i,id) in sys.suns.withIndex()) {
            val multi=sys.suns.size>1
            val size=if(f.finished) {
                if(multi)(diameter*.28f).coerceAtMost(114.dp) else (diameter*.45f).coerceAtMost(174.dp)
            } else if(multi)40.dp else (diameter*.22f).coerceIn(52.dp,84.dp)
            val angle=-PI/2+i*2*PI/3
            val shift=if(f.finished).184f else if(sys.suns.size==2).068f else .078f
            val dx=when(sys.suns.size){1->0f;2->(i-.5f)*shift*1.9f;else->cos(angle).toFloat()*shift}
            val dy=if(sys.suns.size<3)0f else sin(angle).toFloat()*shift
            val touch=if(f.finished)size else size.coerceAtMost(56.dp)
            val extra=if(f.finished)Modifier.clip(CircleShape).clickable { fx.cue(Cue.START);choose(-1,id,Offset(dx,dy)) } else Modifier
            Box(anchor(dx,dy,touch).then(extra).testTag("sun-$id"),contentAlignment=Alignment.Center) {
                Sun(id,sys.hole,Modifier.requiredSize(size).graphicsLayer {
                    translationY=if(calm)0f else sin(phase*6.28f+i)*2.dp.toPx()
                },sys.sunNames.getValue(id))
            }
        }
    }
}

@Composable private fun FocusPlanet(vm:Cabin,f:Flight,site:Int,back:()->Unit) {
    val w=f.map.worlds[site]
    val fx=LocalSound.current
    var choice by rememberSaveable(site) { mutableIntStateOf(-1) }
    val moon=w.moons.getOrNull(choice)
    val tick by drift(5100)
    val calm=LocalCalm.current
    val tint=if(moon==null)celestial[w.color] else lunar[moon.ordinal]
    val halo=Haze
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            Column(Modifier.weight(1f)) {
                Label(w.subject.uppercase(),Sea)
                Title(w.name,30)
            }
            Tool(6,"Zurück zur Karte",click=back)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            val moonClock by drift(64000)
            val span=minOf(maxWidth,maxHeight)
            val orbit=(span*.378f).coerceAtLeast(1.dp)
            val planetSize=(span*if(w.moons.isEmpty()).74f else .48f).coerceIn(45.dp,228.dp)
            val moonSize=(span*.21f).coerceIn(48.dp,88.dp)
            val landing=remember(choice,calm){Animatable(if(calm)1f else 0f)}
            LaunchedEffect(landing){if(!calm)landing.animateTo(1f,tween(640,easing=LinearEasing))}
            val active by animateFloatAsState(if(choice==-1)1.03f else .86f,if(calm)snap() else spring(.51f,300f),label="Anflug")
            Canvas(Modifier.fillMaxSize()) {
                val r=span.toPx().coerceAtLeast(1f)
                val t=landing.value
                if(t<1f) {
                    val angle=(moonClock+choice.toFloat()/w.moons.size.coerceAtLeast(1))*6.283185f+.47124f
                    val dest=if(choice<0)center else center+Offset(cos(angle),sin(angle))*orbit.toPx()
                    for(i in 0..15) {
                        val u=i*2.39996f
                        val o=dest+Offset(cos(u),sin(u))*r*(.11f+t*(.16f+.02f*(i%4)))
                        star(o,(1f-t)*5.dp.toPx(),tint.copy(1f-t))
                    }
                    drawCircle(tint.copy(.75f*(1f-t)),r*(.12f+t*.18f),dest,style=Stroke(2.dp.toPx()))
                }
                drawCircle(Brush.radialGradient(listOf(tint.copy(.29f),Color.Transparent),center,r*.55f),r*.55f)
                if(w.moons.isNotEmpty()){
                    val radius=orbit.toPx()
                    drawCircle(halo.copy(.19f),radius,style=Stroke(.8.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),6.dp.toPx()))))
                    for(j in w.moons.indices) {
                        val angle=(moonClock+j.toFloat()/w.moons.size)*360+27
                        drawArc(lunar[w.moons[j].ordinal].copy(.65f),angle-44,40f,false,
                            center-Offset(radius,radius),Size(radius*2,radius*2),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
                    }
                }
            }
            Box(Modifier.size(planetSize).graphicsLayer {
                scaleX=active;scaleY=active;translationY=if(calm)0f else 3.dp.toPx()*sin(tick*6.28f)
            }.testTag("focus-planet").semantics {contentDescription="Planet · Shop";selected=choice==-1}
                .clickable {fx.cue(Cue.TAP);choice=-1}) {
                Planet(w,Modifier.fillMaxSize())
            }
            w.moons.forEachIndexed { index,m->
                val picked=index==choice
                val growth by animateFloatAsState(if(picked)1.13f else .91f,if(calm)snap() else spring(.49f,350f),label="Mondlandung")
                val color=lunar[m.ordinal]
                Box(Modifier.size(moonSize).graphicsLayer {
                    val angle=(moonClock+index.toFloat()/w.moons.size)*6.283185f+.47124f
                    translationX=orbit.toPx()*cos(angle);translationY=orbit.toPx()*sin(angle)
                    scaleX=growth;scaleY=growth
                }.testTag("moon-$index").semantics {
                    selected=picked
                    contentDescription="${w.moonNames[index]} · ${m.title} · ${m.rule}"
                }
                    .clickable {fx.cue(Cue.TAP);choice=index},contentAlignment=Alignment.Center) {
                    Planet(w,Modifier.fillMaxSize().then(if(picked)Modifier.border(2.dp,color,CircleShape) else Modifier),moon=m)
                }
            }
        }
        if(w.moons.isNotEmpty())Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            w.moons.forEachIndexed {index,m->
                val picked=choice==index
                val color=if(picked)Iris else Panel
                val fg=if(picked)Ink else Milk
                Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(color)
                    .clickable {fx.cue(Cue.TAP);choice=if(picked)-1 else index}.padding(vertical=6.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Planet(w,Modifier.size(26.dp),moon=m)
                    Text(w.moonNames[index],color=fg,fontSize=12.sp,lineHeight=14.sp,maxLines=2)
                    Text(rewards[m.ordinal],color=if(picked)Ink else Sea,fontSize=12.sp,lineHeight=15.sp)
                }
            }
        }
        AnimatedContent(moon,transitionSpec={
            (fadeIn()+slideInVertically(spring(.72f,390f)){it/3}) togetherWith fadeOut(tween(100))
        },label="Landepunkt") { selected->
            val index=w.moons.indexOf(selected)
            val dest=f.enter(site,index)
            val kind=w.format(selected)
            Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(26.dp)).padding(14.dp),
                verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Line {
                    Column(Modifier.weight(1f)) {
                        Title(w.moonNames.getOrNull(index) ?: "Planet · Shop",20)
                        if(selected!=null)Label(selected.title,Sea)
                    }
                    val free=(0 until dest.count).count { vm.state.hardcore || dest.force(it) }
                    val form=when {
                        kind!=Kind.SINGLE && kind!=Kind.MULTI->kind.short()
                        free==dest.count->"Freitext"
                        free>0->"$free frei"
                        else->kind.short()
                    }
                    Label(if(dest.count==1)"1 × $form" else "${dest.count} × $form",Sea)
                }
                if(selected!=null)Copy(when(selected) {
                    Moon.CACHE->"Richtig lösen und 24 Funken bergen."
                    Moon.LIFE->"Ein Treffer heilt zwei Herzen."
                    Moon.ECHO->"Ohne Auswahl · dreifache Punkte."
                    Moon.RUSH->"Mit Zeitlimit · vierfache Punkte."
                    Moon.LAB->"Byte setzen, dann rechnen · fünffache Punkte."
                    Moon.GIFT->"Ein Treffer bringt ein zufälliges Modul."
                },size=14)
                else if(w.moons.isNotEmpty())Copy("Shop oder Mond · nur ein Ziel pro Bahn",size=14)
                Action(if(selected==null)"Im Shop landen" else "Zum Mond fliegen",!vm.busy && selected==moon,
                    if(selected==null)Iris else Sea){vm.land(site,index)}
            }
        }
    }
}
@Composable private fun FocusSun(vm:Cabin,f:Flight,sun:Int,back:()->Unit) {
    val dest=f.challenge(sun)
    val b=rivals[sun]
    val name=f.map.sunNames.getValue(sun)
    Column(Modifier.fillMaxSize().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Label(if(dest.black)"SCHWARZES LOCH" else "SONNE  ·  ${b.topic}",Honey,Modifier.weight(1f))
            Tool(6,"Zurück zur Karte",click=back)
        }
        Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            Sun(sun,dest.black,Modifier.sizeIn(maxWidth=235.dp,maxHeight=235.dp).aspectRatio(1f),name)
        }
        Tile {
            Title(name,26)
            Copy("Gegner · ${b.name}",Milk,14)
            Label("${dest.target} von ${dest.count} richtig  ·  "+if(dest.stage.rules)b.challenge else dest.stage.label,Honey)
            if(dest.stage.rules || sun/6!=1)Copy(b.contract,Sea)
            if(dest.black)Copy("Freitext · Zeitdruck · achtfache Punkte")
            Action("Herausfordern",!vm.busy,Honey){vm.fight(sun)}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun StarMap(vm:Cabin,f:Flight,lab:()->Unit,retire:()->Unit) {
    var site by rememberSaveable(f.sector,f.trail.size) { mutableIntStateOf(-1) }
    var sun by rememberSaveable(f.sector,f.trail.size) { mutableIntStateOf(-1) }
    var anchor by remember { mutableStateOf(Offset.Zero) }
    var sheet by remember { mutableStateOf(false) }
    val focused=site>=0 || sun>=0
    fun close(){ site=-1; sun=-1 }
    val calm=LocalCalm.current
    val fontScale=androidx.compose.ui.platform.LocalDensity.current.fontScale
    val zoom by animateFloatAsState(if(focused)1f else 0f,if(calm)snap() else spring(.83f,350f),label="Anflug")
    val map=f.map
    val clean=if(focused)Modifier.clearAndSetSemantics { } else Modifier
    val dark=Night
    BackHandler(focused){ close() }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minBoardHeight=if(focused)545.dp+300.dp*(fontScale-1f).coerceIn(0f,1f) else 432.dp+260.dp*(fontScale-1f).coerceIn(0f,1f)
        val board=if(maxHeight<minBoardHeight)Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .height(minBoardHeight+45.dp) else Modifier.fillMaxSize()
        BoxWithConstraints(board) {
        val compact=maxHeight<475.dp
        val showTray=maxHeight>=550.dp
        Sky(Modifier.fillMaxSize(),false)
        Column(Modifier.fillMaxSize().then(clean).graphicsLayer {
            scaleX=1f+.24f*zoom;scaleY=scaleX
            translationX=-anchor.x*size.width*.25f*zoom
            translationY=-anchor.y*size.height*.25f*zoom
            if(android.os.Build.VERSION.SDK_INT>=31 && zoom>.04f)
                renderEffect=BlurEffect(10.dp.toPx()*zoom,10.dp.toPx()*zoom,TileMode.Clamp)
            else renderEffect=null
            alpha=1f-.76f*zoom.coerceIn(0f,1f)
        }.padding(vertical=6.dp)) {
            Line(Modifier.padding(horizontal=16.dp)) {
                Column(Modifier.weight(1f)) {
                    Label("SYSTEM ${f.sector}  ·  ${f.trail.size}/${map.worlds.size}")
                    Title(map.name,if(compact)21 else 27)
                }
                Vitals(f)
                Tool(17,"Bordcomputer"){sheet=true}
            }
            if(!compact)WaveTrack(if(f.finished)1f else f.trail.size.toFloat()/map.worlds.size,Modifier.padding(horizontal=20.dp,vertical=5.dp))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Chart(f) { i,id,p->anchor=p;site=i;sun=id }
            }
            if(f.bag.isNotEmpty() && showTray) {
                Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).clip(CircleShape)
                    .background(Panel.copy(.7f)).clickable {sheet=true}.padding(horizontal=10.dp,vertical=4.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
                    for(id in f.bag.take(5)) Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                        Relic(id,Modifier.size(42.dp))
                    }
                    Label("${f.bag.size}/${f.capacity}",Iris)
                    Glyph(3,Iris)
                }
            }
            Line(Modifier.padding(horizontal=19.dp,vertical=5.dp)) {
                Mascot(f.pilot,Modifier.size(if(compact)36.dp else 52.dp),false)
                Column(Modifier.weight(1f)) {
                    Label(if(f.finished)if(map.hole)"Schwarzes Loch" else "Sonne antippen" else "Planet antippen",
                        if(f.finished)Honey else Milk)
                    if(!compact)Copy(if(f.finished)"${map.suns.size} Boss"+if(map.suns.size==1)"" else "e"
                        else "Farbe = Fach · Symbol = Aufgabe",size=12)
                }
                Column(horizontalAlignment=Alignment.End) {
                    Label(number(f.score),Honey)
                    if(!compact)Copy("Punkte",size=12)
                }
            }
        }
        if(focused)Box(Modifier.matchParentSize().background(dark.copy(.52f)).clickable(
            interactionSource=remember { androidx.compose.foundation.interaction.MutableInteractionSource() },indication=null){close()})
        AnimatedContent(site to sun,modifier=Modifier.fillMaxSize(),transitionSpec={
            if(calm)fadeIn(tween(100)) togetherWith fadeOut(tween(90))
            else {
                val pivot=TransformOrigin((.5f+anchor.x).coerceIn(0f,1f),(.5f+anchor.y).coerceIn(0f,1f))
                (scaleIn(spring(.67f,235f),.14f,pivot)+fadeIn(tween(210))+slideInVertically(spring(.73f,350f)){it/16}) togetherWith
                    (scaleOut(tween(220),.22f,pivot)+fadeOut(tween(150)))
            }
        },label="Umlaufbahn") { (i,id)->
            when {
                i>=0 && i !in f.trail->FocusPlanet(vm,f,i,::close)
                id>=0 && f.finished->FocusSun(vm,f,id,::close)
                else->Spacer(Modifier.fillMaxSize())
            }
        }
    }
    }
    if(sheet)Board(vm,f,{sheet=false},retire) {
            TextButton({sheet=false;lab()}){Glyph(2,Iris); Text("  Lernprofil und Pakete")}
            Title("Kurs wählen",20)
            val columns=if(fontScale>1.18f)1 else 2
            for(group in map.worlds.indices.toList().chunked(columns))Line {
                for(index in group) {
                    val w=map.worlds[index]
                    val done=index in f.trail
                    val tint=if(done)Haze else celestial[w.color]
                    val button=RoundedCornerShape(21.dp)
                    Column(Modifier.weight(1f).clip(button).background(tint.copy(if(done).04f else .11f))
                        .border(1.dp,tint.copy(.18f),button)
                        .clickable(enabled=!done) {sheet=false;anchor=Offset.Zero;site=index}
                        .padding(11.dp)) {
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                            Planet(w,Modifier.size(46.dp),done=done,mini=true)
                            Glyph(if(done)5 else 3,if(done)Haze else Sea)
                        }
                        Title(w.name,18)
                        Label(w.subject,if(done)Haze else Milk)
                        Copy(if(done)"Besucht" else w.kind.short()+" · ${w.moons.size} "+if(w.moons.size==1)"Mond" else "Monde",size=12)
                    }
                }
                if(group.size<columns)Spacer(Modifier.weight(1f))
            }
            map.suns.forEach { id->
                Line(Modifier.clickable(enabled=f.finished) {sheet=false;anchor=Offset.Zero;sun=id}) {
                    val name=map.sunNames.getValue(id)
                    Sun(id,map.hole,Modifier.size(48.dp),name)
                    Column(Modifier.weight(1f)){Label(name,Honey);Copy(rivals[id].topic)}
                    Glyph(if(f.finished)3 else 10)
                }
            }
    }
}
