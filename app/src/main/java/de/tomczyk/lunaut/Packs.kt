package de.tomczyk.lunaut

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

internal fun JSONArray.strings()=List(length()){ getString(it) }
internal fun JSONArray.ints()=List(length()){ getInt(it) }
private fun digest(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
private const val header="# Learnaut 1"
private val fence="```"

fun Mind.promptFor(course:Exercise?=target ?: bank.firstOrNull { it.module=="C02" }):String {
    val topic=course?.topic ?: "Angebotsvergleich"
    val focus=course?.focus ?: "AP1 · LF 2"
    val reason=gaps.filter { course!=null && it.fits(course) }.take(3)
    val profile=reason.joinToString("\n") { "• ${it.label} – ${it.summary}." }
        .ifBlank { "Noch wenig Evidenz. Beginne mit zwei kurzen diagnostischen Fällen." }
    val guidance=buildList {
        if(course?.calculation==true)add("Verlange zuerst die richtige Bezugsgröße, dann Rechnung, dann Plausibilitätskontrolle mit Einheiten.")
        if(reason.any { it.slow })add("Trainiere Routine mit mehreren kurzen, einstufigen Fällen. Erkläre jeweils einen effizienten Weg.")
        if(course?.kind==Kind.MULTI)add("Trainiere die Unterscheidung ähnlicher Begriffe mit zwei richtigen Optionen und zwei plausiblen Ablenkern.")
        if(course?.choice==true)add("Jede Auswahlfrage muss auch als reiner Abruf ohne sichtbare Optionen lösbar sein.")
        add("Variiere Branche, Daten und Fragestellung. Schließe mit einem neuen Anwendungsfall ab.")
    }.joinToString("\n")
    return """
Erstelle 10 eigene deutschsprachige Übungsaufgaben für Kaufleute für Digitalisierungsmanagement.
Lernziel „$topic“, $focus. Niveau ${course?.levelName ?: "Grundlagen"}. Keine kopierten Prüfungen.
$profile
$guidance
Prüfe Lösungen, Eindeutigkeit und Rechenwege. Gib nur eine UTF-8-Markdown-Datei zurück.
Erste Zeile exakt „$header“. Darunter genau ein JSON-Array in einem json-Codeblock.
Jedes Objekt braucht thema (genau „$topic“), stufe (1 bis 3), typ, frage, loesung und grund (Lösungsweg).
Alle Texte sind Strings. Keine Listen außer im angegebenen Format. Keine HTML-Tags.
7 × wahl mit 4 verschiedenen optionen. loesung ist der exakte richtige Optionstext.
Für zwei Treffer verbinde beide Texte mit „ · “ und fordere ausdrücklich zwei Begriffe.
1 × luecke mit genau einem ___, loesung als Fachbegriff. Optional bei wahl mit einem Treffer oder luecke ein Array varianten.
1 × zahl mit einheit und loesung als Dezimalstring ohne Einheit oder Tausendertrennzeichen.
1 × offen mit Musterlösung und 2 bis 4 kurzen Stichwörtern in kriterien, die wörtlich in der Musterlösung vorkommen.
Muster nur für die Struktur, ersetze alle Inhalte durch eigene passende Fälle.
$header
${fence}json
[
{"thema":"$topic","stufe":1,"typ":"wahl","frage":"Wie heißt ein Preisnachlass bei früher Zahlung?","optionen":["Skonto","Miete","Bonus","Zins"],"loesung":"Skonto","grund":"Die Bedingung ist die Zahlung innerhalb der Skontofrist."},
{"thema":"$topic","stufe":1,"typ":"luecke","frage":"Ein Nachlass nur für schnelle Zahlung heißt ___.","loesung":"Skonto","grund":"Die Skontofrist muss eingehalten werden."},
{"thema":"$topic","stufe":2,"typ":"zahl","frage":"2 % von 750 Euro in Euro?","einheit":"€","loesung":"15","grund":"750 × 0,02 ergibt 15."},
{"thema":"$topic","stufe":3,"typ":"offen","frage":"Wie prüfst du eine Skontovereinbarung?","loesung":"Frist und Basis anhand der Rechnung prüfen.","kriterien":["Frist","Basis"],"grund":"Nicht alle Positionen sind skontofähig."}
]
$fence
""".trim()
}

data class BundlePreview(val raw:String,val exercises:List<Exercise>,val problems:List<String>,val duplicates:Int) {
    val key get()=digest(raw).take(16)
}
data class Pack(val key:String,val active:Boolean,val rows:List<Exercise>)

fun parseBundle(raw:String,bank:List<Exercise>):BundlePreview {
    require(raw.toByteArray().size<=524288){"Maximal 512 KiB pro Datei."}
    val lines=raw.removePrefix("\uFEFF").trim().lines()
    require(lines.size>=4 && lines.first().trim() in listOf(header,"# Lunaut 1") && lines[1].trim().equals(fence+"json",true) && lines.last().trim()==fence) {
        "Es fehlen die Überschrift „$header“ oder der JSON-Codeblock."
    }
    val data=lines.drop(2).dropLast(1).joinToString("\n")
    var nesting=0
    var quote=false
    var slash=false
    for(c in data) {
        if(slash){slash=false;continue}
        if(c=='\\' && quote){slash=true;continue}
        if(c=='"')quote=!quote
        if(!quote)when(c) { '[','{'->nesting++;']','}'->nesting-- }
        require(nesting in 0..5 && (quote || c !in "'/#")){"Ungültige JSON-Struktur."}
    }
    val parser=org.json.JSONTokener(data)
    val arr=runCatching { parser.nextValue() as JSONArray }.getOrNull()
    require(arr!=null && parser.nextClean()=='\u0000' && arr.length() in 1..100){"Erwartet wird ein JSON-Array mit 1 bis 100 Aufgaben."}
    val signatures=bank.mapTo(hashSetOf()) { signature(it.prompt) }
    val accepted=mutableListOf<Exercise>()
    val errors=mutableListOf<String>()
    var dup=0
    repeat(arr.length()) { n->
        try {
            val obj=arr.getJSONObject(n)
            fun string(value:Any?,key:String,max:Int):String {
                require(value is String && value.trim().length in 1..max && value.none { it=='\u0000' || it in '\u202A'..'\u202E' }){"Feld $key prüfen"}
                return value.trim()
            }
            fun text(key:String,max:Int=600)=string(obj.opt(key),key,max)
            fun list(key:String):List<String> {
                if(!obj.has(key))return emptyList()
                val a=obj.optJSONArray(key)
                require(a!=null && a.length()<=10){"$key muss eine Liste sein"}
                return List(a.length()){ string(a.opt(it),key,140) }
            }
            val level=obj.opt("stufe")
            require(level is Int && level in 1..3){"Stufe 1, 2 oder 3 angeben"}
            val topic=text("thema",85)
            val anchor=bank.firstOrNull { !it.id.startsWith("local-") && it.topic.equals(topic,true) }
            val prompt=text("frage")
            val solution=text("loesung")
            val why=text("grund",900)
            val options=list("optionen")
            val aliases=list("varianten")
            val parts=solution.split(" · ")
            val kind=when(text("typ")) {
                "wahl"->if(parts.size==1)Kind.SINGLE else Kind.MULTI
                "luecke"->Kind.TERM
                "zahl"->Kind.NUMBER
                "offen"->Kind.TEXT
                else->error("Typ unbekannt")
            }
            val choice=kind==Kind.SINGLE || kind==Kind.MULTI
            val keys=if(choice)parts.map { options.indexOf(it) }.toSet() else emptySet()
            if(choice) {
                require(options.size==4 && options.distinctBy(::signature).size==4 && keys.size==parts.size &&
                    keys.size<=2 && -1 !in keys && options.none { " · " in it } &&
                    aliases.none { v->options.any { it !in parts && signature(v)==signature(it) } }){"Auswahl oder Lösung mehrdeutig"}
            } else require(options.isEmpty()){"Nur wahl darf Optionen enthalten"}
            if(kind==Kind.TERM)require(prompt.split("___").size==2){"Genau eine Lücke ___ erforderlich"}
            val criteria=when {
                choice->parts.map { if(keys.size==1)listOf(it)+aliases else listOf(it) }
                kind==Kind.TEXT->list("kriterien").also { require(it.size in 2..4 && it.distinctBy(::signature).size==it.size){"2–4 Kriterien angeben"} }.map { listOf(it) }
                else->emptyList()
            }
            val number=if(kind==Kind.NUMBER) {
                require(Regex("""-?\d{1,12}([,.]\d{1,8})?""").matches(solution)){"Zahl ohne Einheit angeben"}
                solution.replace(',','.').toDouble().toString()
            } else solution
            val id="local-"+digest(signature(prompt)+"\n"+solution).take(32)
            val q=Exercise(id,anchor?.subject ?: "Eigene Pakete",topic,anchor?.module ?: "KI",anchor?.field ?: 0,
                anchor?.exam ?: "Eigen",anchor?.skill ?: topic,id,anchor?.task ?: kind.title,level,kind,prompt,number,
                why,options,keys,aliases,criteria,if(kind==Kind.NUMBER)text("einheit",18) else "",source="Eigener Import")
            require(evaluate(q,if(kind==Kind.NUMBER)number.replace('.',',') else solution).correct){"Musterlösung passt nicht zu den Kriterien"}
            if(signatures.add(signature(prompt)))accepted+=q else dup++
        } catch(e:Exception) {
            errors+="Aufgabe ${n+1} · ${e.message?.take(100)}"
        }
    }
    return BundlePreview(raw,accepted,errors,dup)
}
