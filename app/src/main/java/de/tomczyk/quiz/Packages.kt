package de.tomczyk.quiz

import android.util.JsonReader
import android.util.JsonToken
import org.json.JSONArray
import org.json.JSONObject
import java.io.StringReader
import kotlin.math.abs

const val LIMIT_BYTES=512*1024
data class Own(val id:String,val name:String,val raw:String,val approved:Boolean=false,val version:Int=1)
data class RowCheck(val raw:String,val item:Card?,val reason:String="",val known:Boolean=false)
private fun JsonReader.value(depth:Int):Any {
    require(depth<6) { "Zu tief verschachtelt" }
    return when(peek()) {
        JsonToken.BEGIN_OBJECT->JSONObject().apply {
            beginObject()
            while(hasNext()) {
                val key=nextName()
                require(!has(key)) { "Doppeltes Feld $key" }
                put(key,value(depth+1))
            }
            endObject()
        }
        JsonToken.BEGIN_ARRAY->JSONArray().apply {
            beginArray()
            while(hasNext()) { require(length()<50); put(value(depth+1)) }
            endArray()
        }
        JsonToken.STRING->nextString()
        JsonToken.NUMBER->nextDouble().also { require(it.isFinite()) }
        else->error("Nur Text, Zahlen, Listen und Objekte verwenden")
    }
}
private fun JSONObject.str(key:String)= (opt(key) as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length<=2000 }
    ?: error("Textfeld $key fehlt oder ist zu lang")
private fun JSONObject.number(key:String)=(opt(key) as? Number)?.toDouble() ?: error("Zahl $key fehlt")
private fun JSONObject.array(key:String):List<String> {
    val a=optJSONArray(key) ?: error("Liste $key fehlt")
    val list=List(a.length()) { (a[it] as? String)?.trim().orEmpty() }
    require(list.isNotEmpty() && list.all { it.length in 1..500 } && list.distinct().size==list.size) { "Liste $key ist leer oder doppelt" }
    return list
}
private val legal=Regex("[a-zA-Z0-9_-]{1,48}")
fun readItem(raw:String,skills:Map<String,Card>,key:String?=null,version:Int=1):Card {
    val o=JsonReader(StringReader(raw)).use { r->
        val obj=r.value(0) as? JSONObject ?: error("Ein Objekt je Block")
        require(r.peek()==JsonToken.END_DOCUMENT)
        obj
    }
    with(o) {
        val id=str("id").also { require(it.matches(legal)) { "Ungültige Kennung" } }
        val skill=str("kompetenz")
        val related=skills[skill] ?: error("Unbekannte Kompetenz $skill")
        val d=number("niveau")
        require(d in 1.0..5.0 && d%1==0.0) { "Niveau muss zwischen 1 und 5 liegen" }
        val question=str("frage")
        val base=Card(key?:id,version,related.subject,related.topic,"Eigene Fragen · $id",Format.TERM,d.toInt(),question,"",str("erklaerung"),customSkill=skill)
        return when(str("typ")) {
            "zahl"-> {
                val unit=str("einheit")
                require(unit in listOf("EUR","€","%","Stück","Tage","Std","h","min","s","ms","kWh","MB","MiB","GB","Mbit/s","Adressen","Lizenzen","Anzahl","W","Byte","Bit")) { "Einheit unbekannt" }
                val result=number("wert")
                val tolerance=number("toleranz")
                require(abs(result)<=1e12 && tolerance in 0.0..0.5) { "Wert oder Toleranz außerhalb des Bereichs" }
                if(has("rabatt")) {
                    val r=getJSONObject("rabatt")
                    val rate=r.number("prozent")
                    require(unit in setOf("€","EUR") && rate in 0.0..100.0)
                    val due=r.number("basis")*(1-rate/100)+r.number("extra")
                    require(abs(due-result)<=.0050001) { "Rabattrechnung stimmt nicht" }
                }
                base.copy(format=Format.NUMBER,solution=result.toString().removeSuffix(".0"),unit=unit,tolerance=tolerance)
            }
            "luecke"-> {
                require(question.split("___").size==2) { "Genau eine Lücke ___ erforderlich" }
                val terms=array("loesungen")
                require(terms.all { normalized(it).isNotBlank() })
                base.copy(solution=terms.first(),accepted=terms)
            }
            "offen"->base.copy(format=Format.TEXT,solution=str("musterantwort"),points=array("kriterien").map { Point(it,listOf(it)) })
            "auswahl"-> {
                val a=optJSONArray("optionen") ?: error("Optionen fehlen")
                require(a.length() in 2..8)
                val right=array("richtig")
                val ids=List(a.length()) { a.getJSONObject(it).str("id") }
                require(ids.all { legal.matches(it) } && ids.distinct()==ids && ids.containsAll(right) && right.size<ids.size) { "Ungültige Antwortverweise" }
                val options=ids.mapIndexed { i,k-> Option(a.getJSONObject(i).str("text"),k in right) }
                require(options.distinctBy { it.label.lowercase() }.size==ids.size) { "Doppelte Antwort" }
                val criteria=ids.mapIndexedNotNull { i,k->if(k !in right)null else Point(options[i].label,a.getJSONObject(i).array("loesungen")) }
                base.copy(format=if(right.size==1)Format.SINGLE else Format.MULTI,options=options,
                    solution=criteria.joinToString(" · ") { it.label },points=criteria,freePrompt=str("freitext"))
            }
            else->error("Unbekannter Typ")
        }
    }
}

fun inspect(markdown:String,bank:List<Card>,known:List<Own>):List<RowCheck> {
    require(markdown.toByteArray().size<=LIMIT_BYTES) { "Maximal 512 KiB" }
    val lines=markdown.removePrefix("\uFEFF").lines()
    val start=lines.indexOfFirst { it.trim().startsWith("# Lernwelle") }
    require(start>=0 && lines[start].trim()=="# Lernwelle 1") { "Überschrift # Lernwelle 1 fehlt oder Version unbekannt" }
    val skills=bank.associateBy { it.skill.id }
    val prompts=bank.mapTo(mutableSetOf()) { normalized(it.prompt) }
    known.forEach { runCatching { prompts+=normalized(JSONObject(it.raw).getString("frage")) } }
    val ids=mutableSetOf<String>()
    val results=mutableListOf<RowCheck>()
    var block:StringBuilder?=null
    for(line in lines.drop(start+1)) {
        if(line.trim().equals("```json",true)) {
            block?.let { results+=RowCheck(it.toString(),null,"Block nicht geschlossen") }
            block=StringBuilder()
        } else if(line.trim()=="```" && block!=null) {
            val raw=block.toString()
            results+=try {
                require(raw.length<=16000) { "Block zu lang" }
                val card=readItem(raw,skills)
                require(ids.add(card.id)) { "Doppelte Kennung" }
                if(!prompts.add(normalized(card.prompt)))RowCheck(raw,null,"Bereits vorhanden",true)
                else RowCheck(raw,card)
            } catch(e:Exception) { RowCheck(raw,null,e.message?:"JSON prüfen") }
            block=null
        } else block?.appendLine(line)
        require(results.size<=100) { "Höchstens 100 Aufgaben pro Datei" }
    }
    block?.let { results+=RowCheck(it.toString(),null,"Block nicht geschlossen") }
    require(results.isNotEmpty()) { "Keine JSON-Blöcke gefunden" }
    return results
}

fun promptFor(c:Card,n:Int,d:Int,kind:String):String {
    val skill=c.skill.id
    val examples=linkedMapOf(
        "zahl" to """"frage":"Wie viel kosten 800 € mit 5 % Rabatt plus 90 € ohne Rabatt?","wert":850,"einheit":"EUR","toleranz":0.005,"rabatt":{"basis":800,"prozent":5,"extra":90},"erklaerung":"800 × 0,95 + 90 ergibt 850 €." """,
        "auswahl" to """"frage":"Nur Service ist rabattfähig. Was zählt?","optionen":[{"id":"a","text":"Service","loesungen":["Service","Dienstleistung"]},{"id":"b","text":"Fracht"}],"richtig":["a"],"freitext":"Nur der Service, keine Fracht, erhält Rabatt. Benenne die Basis.","erklaerung":"Fracht ist ausgeschlossen." """,
        "luecke" to """"frage":"Der Nachlass für frühe Zahlung heißt ___.","loesungen":["Skonto"],"erklaerung":"Skonto hängt vom Zahlungszeitpunkt ab." """,
        "offen" to """"frage":"Wie prüfst du eine Skontofrist?","musterantwort":"Ich vergleiche Zahlungstag und Fristende.","kriterien":["Zahlungstag bestimmen","Fristende prüfen"],"erklaerung":"Nur fristgerechte Zahlung berechtigt hier zum Abzug." """
    )
    val spec=examples.filter { kind=="gemischt" || it.key==kind }.entries.mapIndexed { i,(type,body)->
        "```json\n"+"""{"id":"q0${i+1}","typ":"$type","kompetenz":"$skill","niveau":$d,$body}"""+"\n```"
    }.joinToString("\n")
    val aim=if(skill==BASIS) "Variiere die Bezugsgröße. Lass Positionen auswählen, fehlerhafte Rechnungen prüfen und auf Wartungsverträge übertragen. Keine Tablets. Ausnahmen explizit nennen."
        else "Übe ${c.skill.task} im Betrieb. Verwende neue Situationen und Entscheidungen."
    return """Erstelle $n eigenständige KDM-Aufgaben zu ${c.subject} / ${c.topic} auf Niveau $d von 5. $aim
Gib ausschließlich UTF-8-Markdown aus. Beginne mit # Lernwelle 1. Ein gültiges JSON-Objekt pro json-Block. Nutze nur die folgenden Typen und die exakte Kompetenzkennung. Vergib eindeutige fortlaufende IDs. Die Beispiele zeigen nur das Format. Erfinde neue Inhalte. Erkläre falsche Alternativen. Jede richtige Option braucht loesungen, freitext muss auch ohne Optionen lösbar sein. Bei einfachen Rabattrechnungen die Daten unter rabatt angeben, sonst dieses Feld weglassen. Ergebnisse unabhängig nachrechnen. Erlaubte Einheiten unter anderem EUR, %, Stück, Tage, h, min, s, MB, MiB, GB, kWh und Anzahl.

# Lernwelle 1
$spec"""
}
