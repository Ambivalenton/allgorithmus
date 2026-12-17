package de.tomczyk.lunaut

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

data class Dossier(val id:String,val title:String,val brief:String,val attachments:List<Exhibit>)

internal val Exercise.caseTitle get()=dossier?.title ?: prompt.substringBefore(" · ")
internal fun List<Exercise>.roundSize(limit:Int)=if(first().dossier!=null)size else minOf(size,limit)

@Composable internal fun DossierPanel(dossier:Dossier) {
    var selected by rememberSaveable(dossier.id){mutableIntStateOf(0)}
    Fold("Unterlagen",dossier.title) {
        Copy(dossier.brief,Milk,14)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            dossier.attachments.forEachIndexed { index,attachment->
                val letter='A'+index
                FilterChip(selected==index,{selected=index},{Text(letter.toString())},
                    modifier=Modifier.semantics {
                        contentDescription="Anlage $letter · "+attachment.title.substringAfter(" · ")
                    })
            }
        }
        FigurePreview(dossier.attachments[selected])
    }
}
