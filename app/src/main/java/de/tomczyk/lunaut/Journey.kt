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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import kotlin.math.*

@Composable fun Vitals(f:Flight,stack:Boolean=false) {
    val items:@Composable ()->Unit={
        for(i in 0..1)Row(Modifier.semantics {
            contentDescription=if(i==0)"${f.hp} Herzen" else "${f.money} Kristalle"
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
        Tool(6,"Reise beenden",click=exit)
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
                else->Unit
            }
            Fold("Bordcomputer","${f.bag.size} / 6 Module  ·  Serie ${f.combo}  ·  "+if(f.shield)"Schild aktiv" else f.pilot.title) {
                Copy(f.pilot.power)
                if(f.bag.isEmpty())Copy("Auf Planeten kannst du Module kaufen. Alle passenden Effekte lösen gemeinsam aus.")
                if(!f.shopping && f.bag.isNotEmpty())ModuleTray(f)
                TextButton(lab){Text("Lernprofil öffnen")}
            }
        }
    }
}

@Composable fun Shop(vm:Cabin,f:Flight) {
    val site=f.map.worlds[f.site]
    val sound=LocalSound.current
    Line {
        Planet(site,Modifier.size(64.dp))
        Column(Modifier.weight(1f)) {
            Label(site.name+" · "+site.subject+" · "+site.kind.title,Sea)
            Title("Orbit-Shop",26)
        }
    }
    for(i in f.offers) {
        val sold=i in f.sold
        val price=f.price(i)
        val radius by animateDpAsState(if(sold)36.dp else 21.dp,spring(.64f,340f),label="Kauf")
        val background by animateColorAsState(if(sold)Sea.copy(.1f) else Panel,label="Modul")
        Column(Modifier.fillMaxWidth().background(background,androidx.compose.foundation.shape.RoundedCornerShape(radius)).padding(12.dp)) {
            Line {
                Relic(i,Modifier.size(53.dp),sold)
                Column(Modifier.weight(1f)) {Title(itemName(i),16);Copy(itemInfo(i),size=13)}
                FilledTonalButton({sound.cue(Cue.BUY);vm.move(f.buy(i))},modifier=Modifier.testTag("buy-$i").semantics {
                    contentDescription=if(sold)"Gekauft" else "Für $price Kristalle kaufen"
                },enabled=!sold && f.money>=price && f.bag.size<6 && !vm.busy,
                    contentPadding=PaddingValues(horizontal=12.dp)) {
                    AnimatedContent(sold,transitionSpec={
                        (scaleIn(spring(.5f,300f),.3f)+fadeIn()) togetherWith (scaleOut()+fadeOut())
                    },label="Kauf") { bought->
                        if(bought)Glyph(5,Sea) else Row(verticalAlignment=Alignment.CenterVertically){Glyph(8,Sea,Modifier.size(16.dp)); Text(" $price")}
                    }
                }
            }
        }
    }
    Line {
        Copy(if(f.bag.size==6)"Lager voll · Module unten verkaufen" else "${f.bag.size} / 6 Module",modifier=Modifier.weight(1f))
        TextButton({vm.move(f.heal())},enabled=f.hp<5 && f.money>=12 && !vm.busy){Text("+1 Herz für 12")}
    }
    Action("Weiter · ${f.count} Aufgaben",!vm.busy,Sea){vm.depart()}
    if(f.bag.isNotEmpty())ModuleTray(f) {id-> if(!vm.busy)vm.move(f.recycle(id)) }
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
