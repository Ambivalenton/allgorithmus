package de.ambivalenton.allgorithmus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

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
                FilterChip(selected==index,{ if(view.selected!=index)fx.notch();view.selected=index },{Text(letter.toString())},
                    modifier=Modifier.semantics {
                        contentDescription="Anlage $letter · "+attachment.title.substringAfter(" · ")
                    })
            }
        }
        FigurePreview(dossier.attachments[selected])
    }
}
