package de.tomczyk.allgorithmus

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable fun Vitals(f:Flight,stack:Boolean=false) {
    val items:@Composable ()->Unit={
        for(i in 0..1)Row(Modifier.semantics {
            contentDescription=if(i==0)"${f.hp} Herzen" else "${f.money} Funken"
        },horizontalArrangement=Arrangement.spacedBy(4.dp),verticalAlignment=Alignment.CenterVertically) {
            val tint=if(i==0)Rose else Sea
            Glyph(7+i,tint,Modifier.size(17.dp))
            AnimatedContent(if(i==0)f.hp else f.money,transitionSpec={
                (scaleIn(spring(.53f,420f),.65f)+fadeIn()) togetherWith fadeOut(tween(100))
            },label="Bordvorrat"){Label(it.toString(),tint)}
        }
    }
    if(stack)Column {items()} else Row(horizontalArrangement=Arrangement.spacedBy(9.dp)){items()}
}
@Composable fun Status(f:Flight,exit:()->Unit) {
    Line {
        Mascot(f.pilot,Modifier.size(42.dp),false)
        Column(Modifier.weight(1f)) {
            Label("SYSTEM ${f.sector}")
            Title(number(f.score),19)
        }
        Glyph(7,Rose);Title(f.hp.toString(),16,Rose)
        Glyph(8,Sea);Title(f.money.toString(),16,Sea)
        Tool(17,"Bordcomputer",click=exit)
    }
}
@Composable fun Journey(vm:Cabin,f:Flight,lab:()->Unit) {
    var confirm by remember { mutableStateOf(false) }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Title("Reise aufgeben?",23)},
        text={Copy("Der Highscore und das Lernprofil bleiben erhalten.")},
        confirmButton={TextButton({confirm=false;vm.retire()}){Text("Aufgeben",color=Rose)}},
        dismissButton={TextButton({confirm=false}){Text("Weiterreisen")}})
    if(!f.dead && !f.cleared && !f.shopping && f.route!=Moon.LAB) {
        StarMap(vm,f,lab){confirm=true}
        return
    }
    var panel by remember { mutableStateOf(false) }
    if(panel)Board(vm,f,{panel=false},{confirm=true})
    Screen(16) {
        if(f.dead || f.cleared) {
            if(f.dead)Brand(lab) else Status(f){panel=true}
            Label("SYSTEM ${f.sector}  /  ${f.map.name}")
            Title(if(f.dead)"Signal verloren" else "Sprung bereit",34)
            Box(Modifier.fillMaxWidth().height(218.dp),contentAlignment=Alignment.Center) {
                Sky(Modifier.fillMaxSize())
                Mascot(f.pilot,Modifier.size(174.dp).rotate(if(f.dead)144f else -18f))
            }
            Tile {
                Label(if(f.score==vm.state.high && f.score.signum()>0)"BESTLEISTUNG" else "PUNKTE",Honey)
                Title(number(f.score),32,Honey)
                Copy(f.message)
                if(!f.dead)Copy("Sieg bei ${f.locationName}. Nächster Sprung bringt doppelte Basis, ein Herz und 12 Funken.")
            }
            Standings(vm.state)
            if(f.dead) {
                Action("Noch eine Reise"){vm.launch(f.pilot)}
                TextButton({vm.retire()}){Text("Pilot wechseln")}
            } else Action("Ins nächste System",tint=Honey){vm.move(f.jump())}
        } else {
            Status(f){panel=true}
            when {
                f.shopping->Shop(vm,f)
                f.route==Moon.LAB->Cipher(vm,f)
                else->Unit
            }
        }
    }
}

@Composable fun Shop(vm:Cabin,f:Flight) {
    val site=f.map.worlds[f.site]
    val sound=LocalSound.current
    val calm=LocalCalm.current
    val offers=remember(f.salt,f.bag,f.sold){ f.offers }
    var selected by rememberSaveable(f.salt){mutableIntStateOf(offers.firstOrNull() ?: -1)}
    val active=selected.takeIf {it in offers} ?: offers.firstOrNull()
    val full=f.bag.size>=f.capacity
    Line {
        Planet(site,Modifier.size(52.dp))
        Column(Modifier.weight(1f)) {
            Label(site.name,Sea)
            Title("Orbit-Shop",25)
        }
        Label("${f.bag.size}/${f.capacity} Module",if(full)Rose else Haze)
    }
    if(active!=null) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            for(i in offers)key(i) {
                val picked=i==active
                val sold=i in f.sold
                val c=if(sold)Sea else palette[(i/9)%palette.size]
                val lift by animateFloatAsState(if(picked)1f else 0f,if(calm)snap() else spring(.51f,380f),label="Schweben")
                val shape=androidx.compose.foundation.shape.RoundedCornerShape(23.dp)
                val label=itemName(i)
                Column(Modifier.weight(1f).graphicsLayer {
                    translationY=-lift*4.dp.toPx();scaleX=.95f+.05f*lift;scaleY=scaleX
                }.clip(shape).background(Brush.verticalGradient(listOf(c.copy(if(picked).34f else .09f),Panel)))
                    .border(if(picked)2.dp else 1.dp,c.copy(if(picked).95f else .20f),shape)
                    .semantics{this.selected=picked;contentDescription=label}
                    .clickable {selected=i;sound.cue(Cue.TAP)}.padding(vertical=11.dp,horizontal=3.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Relic(i,Modifier.fillMaxWidth(.83f).aspectRatio(1f),picked)
                    Text(cores[i%9],color=Milk,fontSize=13.sp,lineHeight=16.sp,
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    Row(Modifier.heightIn(min=27.dp),verticalAlignment=Alignment.CenterVertically) {
                        Glyph(if(sold)5 else 8,if(sold)Sea else Honey,Modifier.size(17.dp))
                        if(!sold)Label(" "+f.price(i),Honey)
                    }
                }
            }
        }
        AnimatedContent(active to (active in f.sold),transitionSpec={
            (fadeIn()+scaleIn(spring(.65f,360f),.88f)) togetherWith fadeOut(tween(110))
        },label="Modulvorschau") { (id,sold)->
            val price=f.price(id)
            Tile(pad=14) {
                Title(itemName(id),20)
                Label(triggers[id/9],Haze)
                Title(boosts[id%9],21,Sea)
                Button({sound.cue(Cue.BUY);vm.move(f.buy(id))},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)
                    .testTag("buy-$id"),enabled=id==active && !sold && !full && f.money>=price && !vm.busy) {
                    Glyph(if(sold)5 else 8,if(sold)Sea else if(!full && f.money>=price)Ink else Haze)
                    Text(when {
                        sold->if(id in f.bag)"  An Bord" else "  Verkauft"
                        full->"  Erst ein Modul verkaufen"
                        f.money<price->"  ${price-f.money} fehlen"
                        else->"  Kaufen · $price Funken"
                    })
                }
            }
        }
    } else Label("Alle Module an Bord",Sea)
    Line {
        Column(Modifier.weight(1f)) {Label(site.subject,Milk);Copy(site.kind.title,size=13)}
        FilledTonalButton({sound.cue(Cue.BUY);vm.move(f.heal())},enabled=f.hp<5 && f.money>=12 && !vm.busy) {
            Glyph(7,Rose,Modifier.size(17.dp)); Text(" +1   ");Glyph(8,Sea,Modifier.size(17.dp));Text(" 12")
        }
    }
    Action("Weiter · ${f.count} Aufgaben",!vm.busy,Sea){vm.depart()}
    if(f.bag.isNotEmpty())ModuleTray(f) {id-> if(!vm.busy)vm.move(f.recycle(id)) }
}

@Composable private fun Cipher(vm:Cabin,f:Flight) {
    var bits by rememberSaveable(f.salt){ mutableIntStateOf(0) }
    var checked by rememberSaveable(f.salt){mutableStateOf(false)}
    Label("${f.locationName} · Zahlencode",Sea)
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
                Title(if(bits==f.cipher)"Gelöst · +12 Funken" else "Dein Wert war $bits",20,Sea)
                Copy("${f.cipher} = "+(7 downTo 0).map { 1 shl it }.filter { it and f.cipher != 0 }.joinToString(" + "))
            }
        }
    }
    if(!checked)Action("Code prüfen",tint=Honey){checked=true}
    else Action("Zur Rechenaufgabe",!vm.busy){vm.unlock(bits)}
}
