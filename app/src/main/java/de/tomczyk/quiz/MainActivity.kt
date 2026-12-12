@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model = viewModel<Study>()
            val dark = when(model.theme) {
                "Dunkel" -> true
                "Hell" -> false
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val bars = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0,0)
                enableEdgeToEdge(bars,bars)
            }
            LifecycleResumeEffect(model) {
                model.tick()
                onPauseOrDispose {}
            }
            LernTheme(dark) { CompositionLocalProvider(LocalCalm provides model.calm) { App(model) } }
        }
    }
}

private val tabs = listOf(Page.HOME to Mark.Wave,Page.BANK to Mark.Book,Page.STATS to Mark.Stats,
    Page.SETTINGS to Mark.Setup)

@Composable
private fun App(m: Study) {
    val page = m.page
    val isTab = tabs.any { it.first == page }
    BackHandler(page != Page.HOME) { m.back() }
    val host = remember { SnackbarHostState() }
    LaunchedEffect(m.note) { m.note?.let { host.showSnackbar(it); m.note = null } }
    val holder = rememberSaveableStateHolder()
    Scaffold(containerColor=c.surface, snackbarHost={ SnackbarHost(host) },
        bottomBar={
            AnimatedVisibility(isTab,enter=expandVertically(),exit=shrinkVertically()) {
                NavigationBar(containerColor=c.surfaceContainerLow) {
                    tabs.forEach { (target, icon) ->
                        val active = page == target
                        val size by animateDpAsState(if (active) 26.dp else 22.dp, motion.defaultSpatialSpec())
                        val label = if (target == Page.SETTINGS) "Mehr" else target.title
                        NavigationBarItem(selected=active,onClick={ m.go(target) },
                            icon={ Glyph(icon,size=size) },label={ Text(label) })
                    }
                }
            }
        }
    ) { pads ->
        Box(Modifier.fillMaxSize().padding(pads).consumeWindowInsets(pads).imePadding(),contentAlignment=Alignment.TopCenter) {
            Column(Modifier.widthIn(max=700.dp).fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=6.dp),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    if (page == Page.HOME) {
                        Box(Modifier.size(39.dp).clip(MaterialShapes.Cookie7Sided.toShape()).background(iris),
                            contentAlignment=Alignment.Center) { Glyph(Mark.Wave,tint=lime,size=27.dp) }
                    } else if (!isTab) {
                        IconAction(Mark.Back,if (page == Page.PLAY) "Zur Startseite" else "Zurück") { m.back() }
                    }
                    val title = when(page) {
                        Page.HOME -> "Lernwelle"
                        Page.PLAY -> if (m.state.round?.finished == true) "Auswertung" else m.state.round?.mode?.label.orEmpty()
                        else -> page.title
                    }
                    Text(title,Modifier.weight(1f),style=type.headlineSmall,fontWeight=FontWeight.ExtraBold,letterSpacing=(-.8).sp)
                    if (page == Page.HOME && !m.loading) {
                        FilledTonalButton({ m.go(Page.SERVER) }, contentPadding=PaddingValues(horizontal=12.dp),
                            shapes=ButtonDefaults.shapes()) {
                            Glyph(Mark.Server,size=17.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(if (m.state.sample) "Testdaten" else "Homelab")
                        }
                    }
                    if (page == Page.SURF) SurfCounter(m)
                    if (page == Page.PLAY) m.state.round?.current?.let { Star(m,it) }
                    if (page == Page.BUILDER) TextButton({ m.filter=Filter() }) { Text("Zurücksetzen") }
                }
                if (m.loading) {
                    Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) { LoadingIndicator() }
                } else {
                    val spring = motion.defaultSpatialSpec<IntOffset>()
                    AnimatedContent(page, modifier=Modifier.fillMaxSize(), transitionSpec={
                        val sign = if (targetState.ordinal > initialState.ordinal) 1 else -1
                        (slideInHorizontally(spring) { sign * it / 7 } + fadeIn(tween(190))) togetherWith
                            (slideOutHorizontally(spring) { -sign * it / 8 } + fadeOut(tween(115)))
                    },label="Bereich") { target ->
                        holder.SaveableStateProvider(target.name + m.state.scope + if (target==Page.PLAY) m.state.round?.id.orEmpty() else "") {
                            when(target) {
                                Page.HOME -> Home(m)
                                Page.BANK -> Bank(m)
                                Page.BUILDER -> Builder(m)
                                Page.SETTINGS -> Settings(m)
                                Page.SERVER -> Server(m)
                                Page.STATS -> History(m)
                                Page.PLAY -> Play(m)
                                Page.SURF -> SurfScreen(m)
                                Page.ATLAS -> Atlas(m)
                                Page.VOYAGE -> Endless(m)
                            }
                        }
                    }
                }
            }
            if (m.busy && !m.loading && page == Page.SERVER) LinearWavyProgressIndicator(Modifier.fillMaxWidth())
        }
    }
    m.proposed?.let { round ->
        Confirm("Laufende Runde beenden?","Deine gewerteten Antworten bleiben im Verlauf. Die neue Runde ersetzt die aktuelle.",
            "Neu starten",{ m.proposed=null }) { m.beginRound(round) }
    }
    m.plan?.let { p ->
        Confirm("Quiz versenden?", "${p.count} Fragen zu „${p.topic.ifBlank { "Alle Themen" }}“ über ${p.channels.joinToString()}. Der Quizbot nutzt die Serverdatenbank.",
            "Jetzt senden",{ m.plan=null }) { m.confirm(p) }
    }
}

@Composable
fun Star(m: Study, card: Card) {
    val active = card.id in m.state.stars
    IconAction(Mark.Star,if(active) "Markierung entfernen" else "Frage merken",active) { m.mark(card) }
}
