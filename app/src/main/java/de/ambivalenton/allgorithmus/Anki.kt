package de.ambivalenton.allgorithmus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Placeholder: the subjects to choose from, inside the bubble of the Anki key. */
@Composable internal fun ColumnScope.AnkiPicker(vm:Cabin,clusters:List<Cluster>,start:(Set<String>)->Unit) {
    NebulaChip("Alle Fächer",Sea,Modifier.testTag("anki-start")) { start(emptySet()) }
}
/** Placeholder: the page with the cards. */
@Composable internal fun AnkiPage(vm:Cabin,close:()->Unit) {
    BackHandler { close() }
    Column(Modifier.fillMaxSize().padding(18.dp).testTag("anki-page")) { Line { Title("Anki",26,modifier=Modifier.weight(1f));Knob(6,"Anki schließen",click=close) } }
}
