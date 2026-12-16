package de.tomczyk.lunaut

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable fun Status(f:Flight,exit:()->Unit) {
    Line {
        Mascot(f.pilot,Modifier.size(42.dp),false)
        Column(Modifier.weight(1f)) {
            Label("SYSTEM ${f.sector}")
            Title(number(f.score),19)
        }
        Glyph(7,Rose);Title(f.hp.toString(),16,Rose)
        Glyph(8,Sea);Title(f.money.toString(),16,Sea)
        Tool(6,"Reise beenden",click=exit)
    }
}
@Composable fun Journey(vm:Cabin,f:Flight,lab:()->Unit) {
    var confirm by remember { mutableStateOf(false) }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Title("Reise aufgeben?",23)},
        text={Copy("Der Highscore und das Lernprofil bleiben erhalten.")},
        confirmButton={TextButton({confirm=false;vm.retire()}){Text("Aufgeben",color=Rose)}},
        dismissButton={TextButton({confirm=false}){Text("Weiterreisen")}})
    Screen(16) {
        if(f.dead || f.cleared) {
            Brand(lab)
            Label("SYSTEM ${f.sector}  /  ${f.map.name.uppercase()}")
            Title(if(f.dead)"Signal verloren" else "Sprung bereit",34)
            Box(Modifier.fillMaxWidth().height(218.dp),contentAlignment=Alignment.Center) {
                Sky(Modifier.fillMaxSize())
                Mascot(f.pilot,Modifier.size(174.dp).rotate(if(f.dead)144f else -18f))
            }
            Tile {
                Label(if(f.score==vm.state.high && f.score.signum()>0)"BESTLEISTUNG" else "PUNKTE",Honey)
                Title(number(f.score),32,Honey)
                Copy(f.message)
                if(!f.dead)Copy("${f.rival?.name} besiegt. Nächster Sprung bringt doppelte Basis, ein Herz und 12 Kristalle.")
            }
            if(f.dead) {
                Action("Noch eine Reise"){vm.launch(f.pilot)}
                TextButton({vm.retire()}){Text("Pilot wechseln")}
            } else Action("Ins nächste System",tint=Honey){vm.move(f.jump())}
        } else {
            Status(f){confirm=true}
            when {
                f.shopping->Shop(vm,f)
                f.route==Moon.LAB->Cipher(vm,f)
                else->StarMap(vm,f)
            }
            Fold("Bordcomputer","${f.bag.size} / 6 Module  ·  Serie ${f.combo}  ·  "+if(f.shield)"Schild aktiv" else f.pilot.title) {
                Copy(f.pilot.power)
                if(f.bag.isEmpty())Copy("Auf Planeten kannst du Module kaufen. Alle passenden Effekte lösen gemeinsam aus.")
                for(i in f.bag) {
                    Line {
                        Column(Modifier.weight(1f)) {Label(itemName(i));Copy(itemInfo(i))}
                        if(f.shopping)TextButton({vm.move(f.recycle(i))}) {Text("Verkauf +5")}
                    }
                }
                TextButton(lab){Text("Lernprofil öffnen")}
            }
        }
    }
}

private fun position(i:Int,n:Int,seed:Int):Offset {
    val split=n>8
    val inner=split && i>=n-4
    val count=if(inner)4 else if(split)n-4 else n
    val angle=2*PI*(i.toDouble()/count+((seed and 15)/16.0)+(if(inner).1 else 0.0))
    val r=if(inner).242f else if(split).419f else .388f
    return Offset(.5f+cos(angle).toFloat()*r,.5f+sin(angle).toFloat()*r)
}
@Composable private fun Chart(f:Flight,selected:Int,sun:Int,select:(Int)->Unit,pick:(Int)->Unit) {
    val sys=f.map
    val n=sys.worlds.size
    val coords=remember(sys) { List(n){position(it,n,f.seed xor f.sector)} }
    val phase by drift(6000)
    val x by animateFloatAsState(coords.getOrNull(selected)?.x ?: .5f,spring(.7f,150f),label="Flug x")
    val y by animateFloatAsState(coords.getOrNull(selected)?.y ?: .5f,spring(.7f,150f),label="Flug y")
    BoxWithConstraints(Modifier.fillMaxWidth().wrapContentWidth().widthIn(max=410.dp).aspectRatio(1f)) {
        val width=maxWidth
        Sky(Modifier.fillMaxSize(),false)
        Canvas(Modifier.fillMaxSize()) {
            val w=size.width
            val a=phase*6.283f
            for(r in if(n>8)listOf(.242f,.419f) else listOf(.388f)) {
                if(n>0)drawCircle(Haze.copy(.35f),w*r,style=Stroke(1.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(8f,9f),phase*34)))
            }
            val path=f.trail.keys.map { coords[it]*w }+Offset(x*w,y*w)
            path.zipWithNext().forEach { (from,to)->drawLine(Sea.copy(.32f),from,to,1.3.dp.toPx()) }
            if(!f.finished) {
                val p=Offset(w*x,w*y)
                drawCircle(Sea.copy(.15f),w*.089f,p)
                drawCircle(Sea,w*(.079f+.005f*sin(a)),p,style=Stroke(1.7.dp.toPx()))
                star(p-Offset(0f,.09f*w),w*.023f,Milk)
                val drone=p+Offset(cos(a),sin(a))*w*.083f
                drawCircle(Milk,.009f*w,drone)
                drawArc(Sea,phase*360-46,45f,false,p-Offset(.083f*w,.083f*w),Size(.166f*w,.166f*w),
                    style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            }
            for((i,pt) in coords.withIndex()) {
                val loc=pt*w
                val radius=w*if(i==selected).052f else .042f
                val planet=sys.worlds[i]
                if(i in f.trail) {
                    drawCircle(Loft,radius,loc)
                    drawCircle(Sea.copy(.56f),radius,loc,style=Stroke(2.5f))
                } else {
                    world(loc,radius,planet.color,i%4==0)
                    planet.moons.indices.forEach { j->
                        val theta=a+2f*j+i
                        drawCircle(Milk,.009f*w,loc+Offset(cos(theta),sin(theta))*radius*1.41f)
                    }
                }
            }
        }
        coords.forEachIndexed { i,o->
            val planet=sys.worlds[i]
            val done=i in f.trail
            Box(Modifier.offset(width*o.x-24.dp,width*o.y-24.dp).size(48.dp).clip(CircleShape)
                .semantics { contentDescription=planet.name+if(done)" · besucht" else " · ${planet.moons.size} Monde" }
                .clickable(enabled=!done){select(i)},contentAlignment=Alignment.Center) {
                if(done)Glyph(5,Sea)
            }
        }
        val span=if(sys.suns.size==1)width*.26f else if(sys.suns.size==2)width*.168f else width*.143f
        sys.suns.forEachIndexed { i,id->
            val angle=-PI/2+i*2*PI/3
            val dx=when(sys.suns.size){1->0f;2->(i-.5f)*.18f;else->cos(angle).toFloat()*.096f}
            val dy=if(sys.suns.size<3)0f else sin(angle).toFloat()*.096f
            Box(Modifier.align(Alignment.Center).offset(width*dx,width*dy).size(span.coerceAtLeast(44.dp))
                .border(1.5.dp,if(id==sun && f.finished)Honey else Color.Transparent,CircleShape)
                .clip(CircleShape).clickable(enabled=f.finished){pick(id)},contentAlignment=Alignment.Center) {
                Sun(id,sys.hole,Modifier.fillMaxSize().padding(3.dp))
            }
        }
    }
}
@Composable fun StarMap(vm:Cabin,f:Flight) {
    val map=f.map
    var site by rememberSaveable(f.sector,f.trail.size) { mutableIntStateOf(map.worlds.indices.firstOrNull { it !in f.trail } ?: -1) }
    var sun by rememberSaveable(f.sector) { mutableIntStateOf(map.suns.first()) }
    var moon by rememberSaveable(site) { mutableIntStateOf(-1) }
    Line {
        Title(map.name,31,modifier=Modifier.weight(1f))
        Label(if(f.finished)"BOSS BEREIT" else "${f.trail.size} / ${map.worlds.size} BESUCHT",if(f.finished)Honey else Sea)
    }
    Chart(f,site,sun,{site=it},{sun=it})
    if(f.finished) {
        if(map.suns.size>1)Line {
            for(id in map.suns)FilterChip(id==sun,{sun=id},{Text(rivals[id].topic,fontSize=12.sp)},Modifier.weight(1f))
        }
        AnimatedContent(sun,label="Sonnenwahl"){ id->
            val b=f.challenge(id)
            val rival=rivals[id]
            Tile {
                Label(if(b.black)"SCHWARZES LOCH" else "SONNE  ·  ${rival.topic}",Honey)
                Line {
                    Sun(id,b.black,Modifier.size(64.dp))
                    Title(rival.name,24,modifier=Modifier.weight(1f))
                }
                Copy("Ziel · ${b.target} von ${b.count} richtig. ${rival.challenge}.")
                Copy(rival.contract,Sea)
                if(b.black)Copy("Alles frei beantworten. Kürzere Zeit und achtfache Punkte.",Rose)
                Action("Herausfordern",!vm.busy,Honey){vm.fight(id)}
            }
        }
    } else {
        AnimatedContent(site,label="Planet") { i->
            val world=map.worlds[i]
            val choice=world.moons.getOrNull(moon)
            Tile {
                Line {
                    Title(world.name,24,modifier=Modifier.weight(1f))
                    Label(if(world.moons.isEmpty())"PLANET" else "EIN ZIEL WÄHLEN",Sea)
                }
                if(world.moons.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    FilterChip(moon==-1,{moon=-1},{Text("Planet")})
                    world.moons.forEachIndexed { j,m->FilterChip(j==moon,{moon=j},{Text(m.title)}) }
                }
                Copy(choice?.rule ?: "Shop und ${f.enter(i).count} Aufgaben. "+if(world.moons.isEmpty())"Keine Monde." else "Die Monde sind alternative Wege.")
                Action(if(choice==null)"Im Shop landen" else "Zum Mond · ${choice.title}",!vm.busy){
                    vm.land(i,world.moons.indexOf(choice))
                }
            }
        }
    }
    if(f.message.isNotBlank())Copy(f.message,Sea,14)
    if(!f.finished)Fold("Alle Ziele","Planeten antippen oder hier wählen") {
        map.worlds.forEachIndexed { i,w->
            val visit=f.trail[i]
            TextButton({site=i},enabled=visit==null){
                Text(w.name+"  ·  "+if(visit==null)"${w.moons.size} Monde" else (w.moons.getOrNull(visit)?.title ?: "Planet")+" besucht")
            }
        }
        Label("Sonnen")
        map.suns.forEach { Copy(rivals[it].name+" · "+rivals[it].topic) }
    }
}
@Composable fun Shop(vm:Cabin,f:Flight) {
    Label(f.map.worlds[f.site].name.uppercase()+"  /  HANDELSPOSTEN",Sea)
    Title("Orbit-Shop",30)
    Copy("Module bleiben bis zum Ende der Reise. Aktive Effekte lassen sich kombinieren.",size=14)
    for(i in f.offers) {
        val sold=i in f.sold
        val price=f.price(i)
        Tile(pad=14) {
            Line {
                Box(Modifier.size(42.dp).background(palette[i/9%6].copy(.14f),CircleShape),contentAlignment=Alignment.Center) {
                    Glyph(listOf(15,0,8,2,14,16,7,11,1)[i%9],palette[i/9%6])
                }
                Column(Modifier.weight(1f)) {Title(itemName(i),16);Copy(itemInfo(i),size=13)}
                FilledTonalButton({vm.move(f.buy(i))},enabled=!sold && f.money>=price && f.bag.size<6 && !vm.busy,
                    contentPadding=PaddingValues(horizontal=12.dp)) {
                    if(sold)Glyph(5,Sea) else {Glyph(8,Sea,Modifier.size(16.dp)); Text(" $price")}
                }
            }
        }
    }
    Line {
        Copy(if(f.bag.size==6)"Lager voll · Module unten verkaufen" else "${f.bag.size} / 6 Module",modifier=Modifier.weight(1f))
        TextButton({vm.move(f.heal())},enabled=f.hp<5 && f.money>=12 && !vm.busy){Text("+1 Herz für 12")}
    }
    Action("Weiter · ${f.count} Aufgaben",!vm.busy,Sea){vm.depart()}
}
@Composable private fun Cipher(vm:Cabin,f:Flight) {
    var bits by rememberSaveable(f.salt){ mutableIntStateOf(0) }
    var checked by rememberSaveable(f.salt){mutableStateOf(false)}
    Label("MOND  /  ZAHLENCODE",Sea)
    Title("Ein Byte für den Orbit",28)
    Copy("Schalte die passenden Stellen ein. Ihre Werte müssen zusammen die Zielzahl ergeben.")
    Tile {
        Label("ZIELZAHL",Honey)
        Title(f.cipher.toString(),40,Honey)
        for(group in 0..1)Line {
            repeat(4) { i->
                val weight=128 shr (group*4+i)
                val on=(bits and weight)!=0
                val color by animateColorAsState(if(on)Sea else Loft,label="Bit")
                val r by animateDpAsState(if(on)27.dp else 12.dp,spring(.58f,330f),label="Schalter")
                Column(Modifier.weight(1f).clip(androidx.compose.foundation.shape.RoundedCornerShape(r))
                    .background(color).clickable(enabled=!checked){bits=bits xor weight}.padding(vertical=10.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Title(if(on)"1" else "0",28,if(on)Ink else Milk)
                    Label(weight.toString(),if(on)Ink else Haze)
                }
            }
        }
        Label("DEIN BYTE   "+bits.toString(2).padStart(8,'0'))
        AnimatedVisibility(checked) {
            Column {
                Title(if(bits==f.cipher)"Gelöst · +12 Kristalle" else "Dein Wert war $bits",20,Sea)
                Copy("${f.cipher} = "+(7 downTo 0).map { 1 shl it }.filter { it and f.cipher != 0 }.joinToString(" + "))
            }
        }
    }
    if(!checked)Action("Code prüfen",tint=Honey){checked=true}
    else Action("Zur Rechenaufgabe",!vm.busy){vm.unlock(bits)}
}
