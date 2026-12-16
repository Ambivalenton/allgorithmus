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
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.LifecycleResumeEffect
import android.os.SystemClock

@Composable
fun rememberTrace(m:Study,card:Card,key:String,options:Boolean,reading:Boolean):()->Trace {
    val estimate=remember(key) { m.state.coach.estimate(card,m.now) }
    var seen by rememberSaveable(key) { mutableStateOf(options) }
    var elapsed by rememberSaveable(key) { mutableLongStateOf(0L) }
    var start by remember(key) { mutableLongStateOf(0L) }
    SideEffect { if(options)seen=true }
    LifecycleResumeEffect(key,reading) {
        if(reading)start=SystemClock.elapsedRealtime()
        onPauseOrDispose {
            if(start!=0L)elapsed+=SystemClock.elapsedRealtime()-start
            start=0L
        }
    }
    return {
        val ago=if(start==0L)0L else SystemClock.elapsedRealtime()-start
        Trace(elapsed+ago,seen,seen && !options,
            m.state.memory[card.key]?.last?.let { System.currentTimeMillis()-it.at<600000 }==true,
            estimate.probability,estimate.seconds)
    }
}

@Composable
fun Criteria(card:Card,initial:List<String> = card.points.map { it.label },rate:(Int,List<String>)->Unit) {
    var missing by rememberSaveable(card.key,initial) { mutableStateOf(initial) }
    Caption("Prüfe den Inhalt in deinen eigenen Worten. Auch andere schlüssige Lösungen zählen.")
    card.points.forEach { p->
        Row(Modifier.fillMaxWidth().clickable { missing=if(p.label in missing)missing-p.label else missing+p.label },
            verticalAlignment=Alignment.CenterVertically) {
            Checkbox(p.label !in missing,null,Modifier.padding(10.dp));Text(p.label)
        }
    }
    Action("Selbstbewertung speichern") { rate(100-100*missing.size/card.points.size,missing) }
}

@Composable
fun Dossier(m:Study,round:Round) {
    var open by rememberSaveable(round.id) { mutableStateOf(false) }
    var highlights by rememberSaveable(round.id) { mutableIntStateOf(0) }
    Column(Modifier.padding(horizontal=18.dp)) {
        TextButton({open=!open}) { Glyph(Mark.File);Text("  Sperrmüll digital · Unterlagen") }
        AnimatedVisibility(open) {
            Column(Modifier.heightIn(max=212.dp).verticalScroll(rememberScrollState())) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    round.cards.forEachIndexed { i,c->
                        val done=m.state.session.any { it.key==c.key }
                        FilterChip(i==round.index,{m.jumpTo(i)},{Text("Teil ${i+1}"+if(done)" ✓" else "")},enabled=!done && !m.busy)
                    }
                }
                round.cards.forEachIndexed { i,c->
                    val bit=1 shl i
                    Text(c.prompt,Modifier.fillMaxWidth().background(if(highlights and bit!=0)MaterialTheme.colorScheme.tertiaryContainer else Color.Transparent)
                        .clickable { highlights=highlights xor bit }.padding(9.dp),style=type.bodySmall)
                }
            }
        }
    }
}
