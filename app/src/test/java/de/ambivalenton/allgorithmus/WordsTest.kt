package de.ambivalenton.allgorithmus

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Topics on the cards: with a large system font a word only breaks where the app put a break. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w411dp-h890dp-port-xhdpi",fontScale=1.3f)
class WordsTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()

    @Test fun topicsNeverBreakInsideAPart() {
        val topics=(bundled(ApplicationProvider.getApplicationContext()).map { it.topic }.distinct()+"Angebotsprüfung").distinct()
        var room by mutableStateOf(60)
        var shown by mutableStateOf(topics.take(1))
        ui.runOnUiThread { ui.activity.setContent { SpaceTheme(Look.DARK,true) { Column { for(t in shown)FitWords(t,Color.White,14.5f,8.5f,5,Modifier.width(room.dp).height(110.dp)) } } } }
        val torn=ArrayList<String>()
        for(w in 62..94 step 4)for(part in topics.chunked(40)) {
            room=w;shown=part
            ui.waitForIdle()
            for(node in ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)).fetchSemanticsNodes()) {
                val out=ArrayList<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
                val layout=out.single()
                val text=layout.layoutInput.text.text
                for(i in 0 until layout.lineCount-1) {
                    val end=layout.getLineEnd(i)
                    if(end<text.length && text[end-1] !in " -/\u00AD" && text[end]!='\u00AD')
                        torn+="$w: "+text.take(end).replace("\u00AD","")+"|"+text.drop(end).replace("\u00AD","")
                }
            }
        }
        check(torn.isEmpty()) { "${torn.size} "+torn.take(30).joinToString() }
    }
}
