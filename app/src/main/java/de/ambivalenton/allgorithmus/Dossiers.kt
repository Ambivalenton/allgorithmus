package de.ambivalenton.allgorithmus

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Dossier(val id:String,val title:String,val brief:String,val attachments:List<Exhibit>)

internal val Exercise.caseTitle get()=dossier?.title ?: prompt.substringBefore(" · ")
internal fun List<Exercise>.roundSize(limit:Int)=if(first().dossier!=null)size else minOf(size,limit)

@Stable internal class DossierViewState(open:Boolean=false,selected:Int=0) {
    var open by mutableStateOf(open)
    var selected by mutableIntStateOf(selected)

    companion object {
        val Saver=listSaver<DossierViewState,Int>(
            save={listOf(if(it.open)1 else 0,it.selected)},
            restore={DossierViewState(it[0]==1,it[1])}
        )
    }
}

@Composable internal fun DossierPanel(dossier:Dossier,view:DossierViewState) {
    val fx=LocalSound.current
    val selected=view.selected.coerceIn(dossier.attachments.indices)
    Fold("Unterlagen",dossier.title,open=view.open,onToggle={view.open=!view.open}) {
        Copy(dossier.brief,Milk,14)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            dossier.attachments.forEachIndexed { index,attachment->
                val letter='A'+index
                val on=selected==index
                val source=remember { MutableInteractionSource() }
                Box(Modifier.springy(source).choice(on,Iris,16.dp,index*29+7)
                    .semantics { contentDescription="Anlage $letter · "+attachment.title.substringAfter(" · ") }
                    .selectable(on,source,null,role=Role.Tab) { if(!on)fx.notch();view.selected=index }.size(56.dp,44.dp),contentAlignment=Alignment.Center) {
                    Text(letter.toString(),Modifier.clearAndSetSemantics {},color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,style=TextStyle(shadow=NebulaShadow))
                }
            }
        }
        FigurePreview(dossier.attachments[selected])
    }
}
