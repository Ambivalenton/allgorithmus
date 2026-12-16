package de.tomczyk.lunaut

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
import androidx.compose.ui.text.style.TextAlign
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
    "M3 9L8 4H16L21 9L12 21Z M3 9H21M9 10L12 20L15 10",
    "M12 4V20M4 12H20",
    "M3 9L8 4L13 9M8 4V20M12 14L16 19L21 14M16 19V5",
    "M14 2L4 14H11L10 22L20 9H13Z",
    "M3 6V18M10 6Q6 6 6 12Q6 18 10 18Q14 18 14 12Q14 6 10 6M20 6V18",
    "M3 6L12 2L21 6V17L12 22L3 17ZM4 7L12 12L20 7M12 12V21"
).map { it.shape() }
private val settled="M4 13L9 18L20 6".shape()
private val rewards=listOf("+24 ◆","+2 ♥","×3 · frei","×4 · Zeit","×5 · Byte","+1 Modul")
private fun Kind.short()=when(this){
    Kind.SINGLE->"Auswahl";Kind.MULTI->"Zwei Treffer";Kind.TERM->"Lücke";Kind.NUMBER->"Rechnen";Kind.TEXT->"Freitext"
}
private fun DrawScope.orb(r:Float,c:Color,mark:Int,moon:Boolean,t:Float,done:Boolean) {
    val o=center
    val hi=lerp(c,Color.White,.62f)
    val low=lerp(c,shadow,.57f)
    drawCircle(Brush.radialGradient(listOf(c.copy(.30f),Color.Transparent),o,r*1.52f),r*1.52f)
    if(!moon && mark==Kind.NUMBER.ordinal)rotate(-26f) {
        drawOval(c.copy(.7f),o-Offset(1.34f*r,.29f*r),Size(2.68f*r,.58f*r),style=Stroke(r*.07f))
    }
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
    val k=r*.052f
    translate(o.x-12*k,o.y-12*k) {
        scale(k,Offset.Zero) {
            drawPath(if(done)settled else emblems[mark],shadow,style=Stroke(if(done)4.5f else 3.1f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

@Composable fun Planet(w:World,modifier:Modifier,moon:Moon?=null,done:Boolean=false,mini:Boolean=false,phase:Float=0f) {
    val tick by drift(6100)
    val tone=if(done)Color(0xff9ca7be) else if(moon==null)celestial[w.color] else lunar[moon.ordinal]
    Canvas(modifier) {
        val a=tick*6.283f+phase
        val r=size.minDimension*.407f
        orb(r,tone,if(moon==null)w.kind.ordinal else 5+moon.ordinal,moon!=null,sin(a),done)
        if(mini && !done)for(j in w.moons.indices) {
            val p=a+2.0944f*j
            drawCircle(lunar[w.moons[j].ordinal],r*.145f,center+Offset(cos(p),sin(p))*r*1.23f)
        }
    }
}

@Composable fun WaveTrack(fraction:Float,modifier:Modifier=Modifier) {
    val t by drift(2250)
    val c=Sea
    val bg=Haze.copy(.23f)
    val progress by animateFloatAsState(fraction,spring(.68f,320f),label="Reiseroute")
    Canvas(modifier.fillMaxWidth().height(13.dp)) {
        val h=size.height/2
        drawLine(bg,Offset(0f,h),Offset(size.width,h),3.dp.toPx(),StrokeCap.Round)
        val len=size.width*progress.coerceIn(0f,1f)
        if(len>0f) {
            val path=Path()
            for(i in 0..110) {
                val x=len*i/110f
                val y=h+sin(x/5.dp.toPx()-6.283f*t)*h*.47f*sin(i*PI.toFloat()/110)
                if(i==0)path.moveTo(0f,y) else path.lineTo(x,y)
            }
            drawPath(path,c,style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
        }
        drawCircle(c,4.5.dp.toPx(),Offset(len,h))
    }
}

@Composable private fun Chart(f:Flight,choose:(Int,Int,Offset)->Unit) {
    val sys=f.map
    val n=sys.worlds.size
    val coords=remember(f.seed,f.sector) { orbits(n,f.seed xor (f.sector*291)) }
    val lines=Haze
    val trail=Sea
    val accent=Honey
    val phase by drift(8100)
    val calm=LocalCalm.current
    val enter=remember { Animatable(if(calm)1f else .56f) }
    LaunchedEffect(Unit){if(!calm)enter.animateTo(1f,spring(.74f,175f))}
    BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { scaleX=enter.value;scaleY=enter.value }) {
        val w=maxWidth
        val h=maxHeight
        val diameter=minOf(w,h)
        val side=when {
            n>=10->44.dp
            n>6->50.dp
            else->(diameter*.161f).coerceIn(48.dp,70.dp)
        }
        fun anchor(x:Float,y:Float,d:Dp)=Modifier.offset(w*(x+.5f)-d/2,h*(y+.5f)-d/2).size(d)
        Canvas(Modifier.fillMaxSize()) {
            val a=phase*6.283f
            for((i,ring) in coords.withIndex()) {
                val rad=ring.radius
                val top=Offset(size.width*(.5f-rad),size.height*(.5f-rad))
                val extent=Size(size.width*2*rad,size.height*2*rad)
                val color=if(i in f.trail)trail else lines
                drawOval(color.copy(if(n>8).18f else .28f),top,extent,style=Stroke(.8.dp.toPx()))
                val angle=ring.angle*180f/PI.toFloat()
                drawArc(color.copy(.65f),angle-30+5*sin(a+i),27f,false,top,extent,style=Stroke(1.4.dp.toPx(),cap=StrokeCap.Round))
                val alpha=angle*.01745329f+PI.toFloat()+sin(a+i)*.3f
                drawCircle(color.copy(.58f),1.6.dp.toPx(),center+Offset(size.width*cos(alpha)*rad,size.height*sin(alpha)*rad))
            }
            val r=diameter.toPx()*(if(f.finished).31f else .19f)
            drawCircle(Brush.radialGradient(listOf(accent.copy(.18f),Color.Transparent),center,r),r)
        }
        for((i,point) in coords.withIndex()) {
            val planet=sys.worlds[i]
            val done=i in f.trail
            val d=side.coerceAtLeast(48.dp)
            val actual=if(done)32.dp else side
            if(n<=6 && !done && !f.finished && h>=385.dp && w>=310.dp) {
                val textWidth=90.dp
                val x=(w*(point.x+.5f)-textWidth/2).coerceIn(0.dp,w-textWidth)
                val above=point.y>.315f
                val y=h*(point.y+.5f)+(if(above)-side/2-30.dp else side/2+6.dp)
                Box(Modifier.offset(x,y).width(textWidth),contentAlignment=Alignment.Center) {
                    Text(planet.subject,color=lines,fontSize=11.sp,maxLines=1,
                        modifier=Modifier.background(Night.copy(.87f),CircleShape).padding(horizontal=5.dp,vertical=2.dp))
                }
            }
            Box(anchor(point.x,point.y,d).graphicsLayer {
                if(!calm) {
                    val angle=point.angle+.041f*sin(phase*6.283185f)
                    translationX=w.toPx()*(point.radius*cos(angle)-point.x)
                    translationY=h.toPx()*(point.radius*sin(angle)-point.y)
                }
                alpha=if(f.finished).38f else if(done).6f else 1f
            }.clip(CircleShape).testTag("planet-$i").semantics {
                contentDescription="${planet.name} · ${planet.subject} · ${planet.kind.short()} · ${planet.moons.size} Monde"+if(done)" · besucht" else ""
            }.clickable(enabled=!done){choose(i,-1,Offset(point.x,point.y))},contentAlignment=Alignment.Center) {
                Planet(planet,Modifier.size(actual),done=done,mini=true,phase=i.toFloat())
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
            val extra=if(f.finished)Modifier.clip(CircleShape).clickable { choose(-1,id,Offset(dx,dy)) } else Modifier
            Box(anchor(dx,dy,touch).then(extra).testTag("sun-$id"),contentAlignment=Alignment.Center) {
                Sun(id,sys.hole,Modifier.requiredSize(size).graphicsLayer { translationY=if(calm)0f else sin(phase*6.28f+i)*2.dp.toPx() })
            }
        }
    }
}

@Composable private fun FocusPlanet(vm:Cabin,f:Flight,site:Int,back:()->Unit) {
    val w=f.map.worlds[site]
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
            val sheetHeight=maxHeight
            val short=sheetHeight<242.dp
            val span=minOf(maxWidth,maxHeight)
            val planetSize=(span*if(w.moons.isEmpty()).74f else .5f).coerceIn(62.dp,202.dp)
            val rise=if(w.moons.isEmpty())0.dp else -maxHeight*.118f
            val on by animateFloatAsState(if(choice==-1)1.06f else .88f,spring(.56f,280f),label="Planet")
            Canvas(Modifier.fillMaxSize()) {
                val c=center+Offset(0f,rise.toPx())
                val r=span.toPx()*.48f
                drawCircle(Brush.radialGradient(listOf(tint.copy(.35f),Color.Transparent),c,r),r,c)
                rotate(-14f,c) {
                    drawOval(halo.copy(.45f),c-Offset(r,.34f*r),Size(r*2,r*.68f),style=Stroke(1.dp.toPx()))
                    val a=tick*6.28f
                    star(c+Offset(cos(a)*r,sin(a)*.34f*r),6.dp.toPx(),halo)
                }
            }
            Box(Modifier.offset(y=rise).size(planetSize).graphicsLayer {
                scaleX=on;scaleY=on;translationY=if(calm)0f else 4.dp.toPx()*sin(tick*6.28f)
            }.clip(CircleShape).testTag("focus-planet").semantics {contentDescription="Planet · Shop";selected=choice==-1}
                .clickable {choice=-1}) {
                Planet(w,Modifier.fillMaxSize())
            }
            if(w.moons.isNotEmpty())Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.Bottom) {
                w.moons.forEachIndexed { index,m->
                    val active=choice==index
                    val size=if(short)48.dp else minOf(78.dp,sheetHeight*.21f)
                    val scale by animateFloatAsState(if(active)1.12f else .89f,spring(.54f,345f),label="Mond")
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                        .background(if(active)Panel.copy(.91f) else Color.Transparent)
                        .testTag("moon-$index").semantics {selected=active;contentDescription=m.title+" · "+m.rule}
                        .clickable {choice=index}.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                        Planet(w,Modifier.size(size).graphicsLayer {
                            scaleX=scale;scaleY=scale
                            translationY=if(calm)0f else 3.dp.toPx()*cos(tick*6.28f+index*1.9f)
                        },moon=m)
                        if(!short)Text(m.title,fontSize=12.sp,color=Milk,maxLines=1)
                        Label(rewards[m.ordinal],if(active)Sea else Haze)
                    }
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
                    Title(selected?.title ?: "Planet · Shop",20,modifier=Modifier.weight(1f))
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
                    Moon.CACHE->"Richtig lösen und 24 Kristalle bergen."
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
    Column(Modifier.fillMaxSize().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Line {
            Label(if(dest.black)"SCHWARZES LOCH" else "SONNE  ·  ${b.topic}",Honey,Modifier.weight(1f))
            Tool(6,"Zurück zur Karte",click=back)
        }
        Box(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
            Sun(sun,dest.black,Modifier.sizeIn(maxWidth=235.dp,maxHeight=235.dp).aspectRatio(1f))
        }
        Tile {
            Title(b.name,26)
            Label("${dest.target} von ${dest.count} richtig  ·  ${b.challenge}",Honey)
            Copy(b.contract,Sea)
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
        val minBoardHeight=432.dp+260.dp*(fontScale-1f).coerceIn(0f,1f)
        val board=if(maxHeight<minBoardHeight)Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .height(minBoardHeight+45.dp) else Modifier.fillMaxSize()
        BoxWithConstraints(board) {
        val compact=maxHeight<475.dp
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
                Label("♥ ${f.hp}",Rose)
                Label("◆ ${f.money}",Sea)
                Tool(17,"Bordcomputer"){sheet=true}
            }
            if(!compact)WaveTrack(if(f.finished)1f else f.trail.size.toFloat()/map.worlds.size,Modifier.padding(horizontal=20.dp,vertical=5.dp))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Chart(f) { i,id,p->anchor=p;site=i;sun=id }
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
                val pivot=TransformOrigin(.5f+anchor.x,.5f+anchor.y)
                (scaleIn(spring(.72f,290f),.25f,pivot)+fadeIn(tween(160))) togetherWith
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
    if(sheet)ModalBottomSheet(onDismissRequest={sheet=false},containerColor=Panel) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=22.dp,end=22.dp,bottom=28.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Line {
                Mascot(f.pilot,Modifier.size(62.dp))
                Column(Modifier.weight(1f)) { Title(f.pilot.title,24);Copy("Serie ${f.combo}  ·  ${f.bag.size}/6 Module") }
                Tool(2,"Lernprofil und Pakete"){sheet=false;lab()}
            }
            Copy(f.pilot.power)
            if(f.message.isNotBlank())Copy(f.message,Sea)
            f.bag.forEach { i->Label(itemName(i)+"  ·  "+itemInfo(i)) }
            Title("Kurs wählen",20)
            map.worlds.forEachIndexed { index,w->
                val done=index in f.trail
                Line(Modifier.clickable(enabled=!done) {sheet=false;site=index}) {
                    Planet(w,Modifier.size(48.dp),done=done)
                    Column(Modifier.weight(1f)) {
                        Label(w.name+" · "+w.subject,Milk)
                        Copy(if(done)"Besucht" else w.kind.short()+" · ${w.moons.size} Monde",size=13)
                    }
                    Glyph(if(done)5 else 3,Sea)
                }
            }
            map.suns.forEach { id->
                Line(Modifier.clickable(enabled=f.finished) {sheet=false;sun=id}) {
                    Sun(id,map.hole,Modifier.size(48.dp))
                    Column(Modifier.weight(1f)){Label(rivals[id].name,Honey);Copy(rivals[id].topic)}
                    Glyph(if(f.finished)3 else 10)
                }
            }
            TextButton({sheet=false;retire()}){Text("Reise aufgeben",color=Rose)}
        }
    }
}
