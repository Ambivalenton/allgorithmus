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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.roundToInt

@Composable
fun Settings(m: Study) {
    val s = m.state
    var reset by rememberSaveable { mutableStateOf(false) }
    var endTrip by rememberSaveable { mutableStateOf(false) }
    var info by rememberSaveable { mutableStateOf(false) }
    Sheet {
        Section("Bibliothek")
        Stack {
            Tile(Mark.File,"Fragenpakete","Prompt-Schreiber und Import · ${s.own.size} eigene",foam) { m.selectedSkill="";m.go(Page.PACKS) }
            Tile(Mark.Book,"Fragenkatalog","${s.cards.size} Aufgaben und Lösungen",lilac) { m.go(Page.BANK) }
            Tile(Mark.Model,"Atlas","Sammlung und Crew des klassischen Laufs",peach) { m.atlas(0) }
        }
        Section("Daten und Verbindung")
        Stack {
            Tile(Mark.Server,"Homelab",when {
                s.sample -> "Testdatenbank · ${s.cards.size} Fragen"
                s.cards.isEmpty() -> "Gateway einrichten"
                else -> "${s.cards.size} Fragen · ${s.pending} ausstehend"
            }) { m.go(Page.SERVER) }
            if (s.sample) Tile(Mark.Reload,"Testfortschritt löschen","Fragen bleiben erhalten",peach) { reset=true }
        }
        Section("Darstellung")
        val themes = listOf("System","Hell","Dunkel")
        Choices(themes,themes.indexOf(m.theme)) { m.appearance(themes[it]) }
        Section("Spiel und Training")
        RecallSetting(m)
        Panel {
            for ((name,desc,active) in listOf(
                Triple("Geisterwelle","Vergleiche dich mit deinem besten Lauf.",m.showGhost),
                Triple("Ruhige See","Stoppt das Wiegen und Blinzeln der Figuren und die Wellen im Hintergrund.",m.calm)
            )) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(name,fontWeight=FontWeight.Bold)
                        Caption(desc)
                    }
                    Switch(active,{if(name=="Geisterwelle")m.showPace(it) else m.calmSea(it)},
                        Modifier.semantics { contentDescription=name })
                }
            }
        }
        if(s.trip.active!=null) {
            OutlinedButton({endTrip=true}) { Text("Aktuelle Reise beenden") }
            if(endTrip)Confirm("Reise beenden?","Deine Route, Muscheln und Joker gehen verloren. Lernverlauf und Rekorde bleiben erhalten.","Reise beenden",{endTrip=false}) { endTrip=false;m.retire() }
        }
        Section("Lernplanung")
        Stack {
            Selector("Fokusfach",m.focus?:"Keins",listOf("Keins")+s.cards.map(Card::subject).distinct().sorted()) {
                m.priority(it.takeUnless { it=="Keins" })
            }
            Tile(Mark.Model,"So lernst du","Auswahl, Abstände und Bewertung",lime) { info=!info }
        }
        AnimatedVisibility(info) {
            Panel {
                Text("Dein Tagesmix",fontWeight=FontWeight.Bold)
                Text("Im persönlichen Mix aus zehn Fragen sind vier gezielte Übungen, drei Wiederholungen, zwei neue Fälle und eine Gegenprobe vorgesehen. Bei knappen Beständen rücken andere Fragen nach.")
                Text("Fälligkeit, Fehler, Schwierigkeit, Fokusfach und Sicherheit bestimmen die Reihenfolge. Selten geübte Fragen bekommen einen Bonus.")
                Text("Fehler werden nach 10 Minuten fällig, Teiltreffer nach einer Stunde. Bei richtigen Antworten reicht der Abstand von einem bis zu 90 Tagen.")
                Text("Nur die vollständig richtige Auswahl zählt. Offene Fälle bewertest du im Training selbst. In der Prüfung kannst du offene Antworten nachträglich selbst bewerten. Prüfe deine Aussage anhand der Musterlösung.")
            }
        }
        if(s.cards.size>=12) {
            Section("Archiv · klassischer Lauf")
            SurfHome(m)
        }
        Caption("Lernwelle · 2.0 · Lokaler Lernverlauf")
    }
    if(reset) Confirm("Testfortschritt löschen?",
        "Alle Testantworten, Markierungen, Rekorde und laufenden Testrunden gehen dauerhaft verloren. Die Fragen bleiben erhalten.",
        "Löschen",{reset=false}) { reset=false; m.clearTest() }
}

@Composable
fun Server(m: Study) {
    val s = m.state
    var url by rememberSaveable(m.connected) { mutableStateOf(m.connected) }
    var secret by remember { mutableStateOf("") }
    var detach by rememberSaveable { mutableStateOf(false) }
    var disconnect by rememberSaveable { mutableStateOf(false) }
    var topic by rememberSaveable { mutableStateOf("") }
    var count by rememberSaveable { mutableIntStateOf(10) }
    val live = s.scope!=null && !s.sample
    val known = live && m.connected.isNotBlank() && s.scope==sourceId(m.connected)
    Sheet {
        Panel {
            Text(when {
                s.sample -> "Testdatenbank aktiv"
                live -> "Homelab-Katalog aktiv"
                else -> "Noch keine Datenquelle"
            },style=type.titleLarge,fontWeight=FontWeight.Bold)
            if (s.cards.isNotEmpty()) {
                Text("${s.cards.size} Fragen · ${s.cards.map(Card::subject).distinct().size} Fächer")
                s.cards.groupingBy { it.format }.eachCount().forEach { (kind,n) ->
                    Row { Caption(kind.label,Modifier.weight(1f)); Text("$n",style=type.labelLarge) }
                }
            }
            Caption(if(s.sample) "Die Testdaten bleiben auf diesem Gerät. Das erste gültige Paket schaltet auf den echten Bestand um. Dein Testverlauf wird dabei getrennt."
                else "Nach dem ersten Abruf steht der letzte gültige Stand offline bereit. Es gibt keinen automatischen Wechsel auf Testdaten.")
        }
        Section("Gateway")
        OutlinedTextField(url,{url=it.trim()},Modifier.fillMaxWidth(),singleLine=true,label={Text("HTTPS-Adresse")},
            placeholder={Text("https://dell.beispiel.ts.net")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Uri))
        OutlinedTextField(secret,{secret=it},Modifier.fillMaxWidth(),singleLine=true,
            label={Text(if(known && url==m.connected) "Gespeicherten Schlüssel nutzen" else "Gateway-Schlüssel")},
            visualTransformation=PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
        Caption("Zugriff über Tailscale. Der Schlüssel wird mit dem Android Keystore verschlüsselt.")
        if (s.round?.finished==false) {
            Caption("Bei einem Wechsel der Datenquelle oder einer neuen Kartenversion kann die laufende Runde entfallen. Beende sie vor dem Abruf.")
        }
        Action(if(known) "Fragen aktualisieren" else "Verbinden und Fragen laden",
            !m.busy && url.isNotBlank() && (secret.isNotBlank() || known && url==m.connected)) {
            m.connect(url,secret)
            secret=""
        }
        if (known) {
            Section("Lernfortschritt")
            Caption("Überträgt nur Kennungen, Zeitpunkt, Kartenversion und richtig oder falsch. Deine Texte bleiben lokal.")
            Action("${s.pending} Ergebnisse senden",!m.busy && s.pending>0) { m.sync() }
            Section("Quizbot")
            Panel {
                Caption("Die Zielkanäle kommen vom Server. Erst in der Vorschau bestätigst du den Versand.")
                OutlinedTextField(topic,{if(it.length<=100)topic=it},Modifier.fillMaxWidth(),
                    label={Text("Thema (optional)")},singleLine=true)
                Text("$count Fragen")
                Slider(count.toFloat(),{count=it.roundToInt()},valueRange=1f..30f,steps=28)
                FilledTonalButton({m.preview(topic,count)},enabled=!m.busy) { Text("Versandvorschau") }
            }
        }
        if (live && !m.detached && m.sampleIncluded) {
            Section("Testdaten")
            Caption("Die Testdatenbank ist inaktiv. Beim Entfernen gehen auch die mit dieser Quelle gespeicherten eigenen Fragenpakete verloren.")
            OutlinedButton({detach=true},enabled=!m.busy) { Text("Testdatenbank abkoppeln") }
        }
        if(m.detached) Caption("Testdatenbank abgekoppelt")
        if(m.connected.isNotBlank()) TextButton({disconnect=true},enabled=!m.busy) { Text("Zugang entfernen") }
    }
    if(detach) Confirm("Testdatenbank abkoppeln?",
        "Das löscht den Testverlauf, eigene Pakete dieser Quelle und die lokale Kopie. Sichere deine Markdown-Dateien vorher. Die App öffnet den Testbestand danach nicht mehr. Die Originaldatei bleibt im installierten APK-Paket enthalten.",
        "Abkoppeln",{detach=false}) { detach=false; m.detach() }
    if(disconnect) Confirm("Zugang entfernen?",
        "Der gespeicherte Schlüssel wird gelöscht. Dein echter Offline-Bestand und ausstehende Ergebnisse bleiben auf dem Gerät.",
        "Entfernen",{disconnect=false}) { disconnect=false; m.forget() }
}
