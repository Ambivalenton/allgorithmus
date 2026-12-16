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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CoachPage(m:Study) {
    val s=m.state
    val target=s.coach.target
    val active=s.history.filterNot { it.trace.excluded || it.self }
    val same=active.filter { s.byKey[it.key]?.skill?.id==target?.skill?.id }.takeLast(10)
    Sheet {
        Panel(tone=c.primaryContainer) {
            Text(target?.topic?:"Erst einmal kennenlernen",style=type.headlineSmall,fontWeight=scoreText)
            if(target!=null) {
                val n=s.coach.estimate(target,m.now)
                Text("${same.count { it.score==100 }} von ${same.size} zuletzt gelöst · ${target.skill.task}")
                if(target.skill.id==BASIS)Text("Welche Positionen gehören zur Bezugsgröße? Prüfe den Nachlass an einem anderen Angebot.")
                Caption(if(n.evidence<3)"Noch zu wenige unabhängige Fälle für eine sichere Einschätzung." else
                    "Schätzung ohne Hilfe · ${(n.probability*100).roundToInt()} % · etwa ${n.seconds} Sekunden · ${n.evidence} Fallgruppen")
                Action("Gegenprobe starten") { m.probe(target) }
            } else Text("Mit unterschiedlichen Fällen lerne ich, wo du noch üben möchtest. Dein Modell bleibt auf diesem Gerät.")
        }
        Action("Passende Fragen erstellen") { m.selectedSkill=target?.skill?.id.orEmpty();m.go(Page.PACKS) }
        Tile(Mark.Stats,"Verlauf","${s.history.size} Antworten · Statistik und Fälligkeiten") { m.go(Page.STATS) }
        Section("Wie kommt das zustande?")
        Caption("Das lokale Netz gewichtet ähnliche Versuche, Hilfen und zeitliche Abstände. Punkte und Joker fließen nicht ein. Ausgeschlossene Antworten bleiben im Verlauf.")
        s.history.takeLast(12).reversed().forEach { a->
            val card=s.byKey[a.key] ?: return@forEach
            var open by rememberSaveable(a.id) { mutableStateOf(false) }
            Panel {
                TextButton({open=!open}) { Text("${card.topic} · ${if(a.trace.excluded)"ausgenommen" else "${a.score} %"}") }
                AnimatedVisibility(open) {
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(card.prompt)
                        Caption(a.response.ifBlank { "Übersprungen" })
                        if(a.trace.expected>0)Caption("${a.trace.time/1000} s aktiv · vorher ${a.trace.expected} s geschätzt · "+when {
                            a.self->"Selbsteinschätzung"
                            a.trace.hinted->"mit Hilfe"
                            a.trace.options->"Auswahl sichtbar"
                            else->"freie Eingabe"
                        })
                        if(a.trace.step.isNotBlank())Text(a.trace.step)
                        if(a.score==100 && !a.self && a.confidence!=0)TextButton({m.guess(a)}) { Text("Richtig geraten") }
                        TextButton({m.exclude(a,"Einschätzung korrigiert")}) { Text(if(a.trace.excluded)"Wieder berücksichtigen" else "Passt für mich nicht") }
                        if(!a.trace.excluded)TextButton({m.exclude(a,"Darstellung war schwierig")}) { Text("Darstellung war schwierig") }
                    }
                }
            }
        }
    }
}

@Composable
fun Packages(m:Study) {
    val s=m.state
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val skills=remember(s.base) { s.base.associateBy { it.skill.id } }
    val initial=m.selectedSkill.takeIf { it in skills } ?: s.coach.target?.skill?.id?.takeIf { it in skills } ?: BASIS.takeIf { it in skills } ?: skills.keys.firstOrNull()
    if(initial==null) { Sheet { Caption("Verbinde zuerst eine Datenquelle.") };return }
    var selected by rememberSaveable { mutableStateOf(initial) }
    val chosen=skills[selected] ?: skills.getValue(initial)
    var quantity by rememberSaveable { mutableIntStateOf(12) }
    var level by rememberSaveable { mutableIntStateOf((s.coach.target?.difficulty ?: 2).coerceIn(1,5)) }
    var kind by rememberSaveable { mutableStateOf("gemischt") }
    val prompt=remember(chosen,quantity,level,kind) { promptFor(chosen,quantity,level,kind) }
    var draft by remember(prompt) { mutableStateOf(prompt) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var source by remember { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("Mein Paket") }
    var preview by remember { mutableStateOf<List<RowCheck>>(emptyList()) }
    var change by remember { mutableStateOf<Own?>(null) }
    var error by remember { mutableStateOf("") }
    fun checkFile(input:String) {
        preview=emptyList();error=""
        scope.launch {
            runCatching { withContext(Dispatchers.Default) { inspect(input,s.base,s.own.filterNot { it.id==change?.id }) } }
                .onSuccess { if(input==source)preview=it }.onFailure { error=it.message?:"Datei prüfen" }
        }
    }
    val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri->
        if(uri!=null)scope.launch {
            runCatching { withContext(Dispatchers.IO) {
                require(uri.scheme=="content")
                requireNotNull(context.contentResolver.openInputStream(uri)).use { stream->
                    val bytes=ByteArray(LIMIT_BYTES+1)
                    var n=0
                    while(n<bytes.size) {
                        val read=stream.read(bytes,n,bytes.size-n)
                        if(read<=0)break
                        n+=read
                    }
                    require(n<=LIMIT_BYTES) { "Die Datei ist größer als 512 KiB." }
                    bytes.decodeToString(0,n,throwOnInvalidSequence=true)
                }
            } }.onSuccess { source=it;checkFile(it) }.onFailure { error=it.message?:"Datei nicht lesbar" }
        }
    }
    fun copyText(value:String) {
        context.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Lernwelle",value))
        m.note="Kopiert"
    }
    Column {
        Box(Modifier.padding(horizontal=18.dp)) { Choices(listOf("Auftrag","Import","Eigene"),tab) { tab=it } }
        key(tab) { Sheet {
            when(tab) {
                0-> {
                    Section("Prompt-Schreiber")
                    Caption("Nur Thema, Fähigkeit und deine Vorgaben. Du entscheidest, an wen du den Text weitergibst.")
                    val labels=remember(skills) { skills.mapValues { (_,card)->"${card.subject} · ${card.topic} · ${card.skill.task} (${card.skill.id})" } }
                    Selector("Thema",chosen.topic,labels.values.sorted()) { label->selected=labels.entries.first { it.value==label }.key }
                    Caption(chosen.skill.id)
                    Selector("Umfang","$quantity Fragen",listOf("5","12","20","40")) { quantity=it.toInt() }
                    Selector("Niveau",level.toString(),(1..5).map { it.toString() }) { level=it.toInt() }
                    Selector("Typ",kind,listOf("gemischt","zahl","auswahl","luecke","offen")) { kind=it }
                    OutlinedTextField(draft,{draft=it},Modifier.fillMaxWidth(),minLines=6,maxLines=12,label={Text("Vorschau bearbeiten")})
                    Action("Auftrag kopieren") { copyText(draft) }
                }
                1-> {
                    if(change!=null)TextButton({change=null;source="";preview=emptyList()}) { Text("Korrektur abbrechen") }
                    else OutlinedTextField(name,{name=it.take(60)},Modifier.fillMaxWidth(),label={Text("Paketname")})
                    OutlinedButton({ open.launch(arrayOf("*/*")) }) { Text("Markdown-Datei öffnen") }
                    OutlinedTextField(source,{source=it.take(LIMIT_BYTES+1);preview=emptyList()},Modifier.fillMaxWidth(),minLines=4,maxLines=10,label={Text("Oder Antwort einfügen")})
                    Action("Offline prüfen",source.isNotBlank()) { checkFile(source) }
                    if(error.isNotBlank())Text(error,color=c.error)
                    if(preview.isNotEmpty()) {
                        val good=preview.filter { it.item!=null }
                        val bad=preview.filter { it.item==null && !it.known }
                        Section("${good.size} neu · ${preview.count { it.known }} bekannt · ${bad.size} fehlerhaft")
                        if(bad.isNotEmpty())TextButton({copyText("Repariere ausschließlich diese Aufgaben gemäß folgendem Format.\n"+prompt+"\n"+bad.joinToString("\n") { it.reason+"\n"+it.raw })}) { Text("Reparaturprompt kopieren") }
                        preview.forEachIndexed { i,row->Panel {
                            Text("${i+1} · "+(row.item?.prompt ?: row.reason))
                            row.item?.let { Solution(it) }
                        } }
                        Action(if(change==null)"${good.size} ungeprüft speichern" else "Neue Version speichern",good.isNotEmpty() && (change==null || good.size==1) && !m.busy) {
                            m.editItems(good.map { row->change?.let { it.copy(raw=row.raw,approved=false,version=it.version+1) } ?: Own("own-"+uid(),name.trim().ifBlank { "Mein Paket" },row.raw) })
                            change=null;tab=2;preview=emptyList();source=""
                        }
                    }
                }
                else-> {
                    Caption("Ungeprüfte Fragen sind nur hier sichtbar. Erst eine Freigabe aktiviert Quiz, Spiel und Lernmodell. Eigene Antworten bleiben lokal.")
                    s.own.groupBy { it.name }.forEach { (title,list)->
                        Section(title,"${list.size} Aufgaben")
                        list.forEach { row->
                            val card=remember(row) { runCatching { readItem(row.raw,skills,row.id,row.version) }.getOrNull() }
                            var show by remember(row) { mutableStateOf(false) }
                            var answer by remember(row) { mutableStateOf("") }
                            var remove by remember(row) { mutableStateOf(false) }
                            Panel {
                                Caption("Version ${row.version} · "+if(row.approved)"Freigegeben" else "Ungeprüft")
                                Text(card?.freePrompt?:"Thema nicht mehr verfügbar")
                                if(card!=null) {
                                    OutlinedTextField(answer,{answer=it.take(2000)},label={Text("Probeantwort")})
                                    TextButton({show=!show}) { Text(if(show)"Schließen" else "Lösung prüfen") }
                                    if(show) {
                                        Solution(card)
                                        if(answer.isNotBlank() && card.format!=Format.TEXT)Caption(if(grade(card,answer).score==100)"Richtig" else "Vergleiche deine Antwort mit der Lösung.")
                                        TextButton({m.editItems(listOf(row.copy(approved=!row.approved)))}) { Text(if(row.approved)"Sperren" else "Geprüft · freigeben") }
                                    }
                                }
                                Row {
                                    TextButton({change=row;source="# Lernwelle 1\n```json\n"+row.raw+"\n```";preview=emptyList();tab=1}) { Text("Korrigieren") }
                                    TextButton({remove=true}) { Text("Löschen") }
                                }
                            }
                            if(remove)Confirm("Aufgabe löschen?","Die zugehörigen Versuche gehen aus der Einschätzung heraus.","Löschen",{remove=false}) { m.editItems(listOf(row),true);remove=false }
                        }
                    }
                }
            }
        } }
    }
}
