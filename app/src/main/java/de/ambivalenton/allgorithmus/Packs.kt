package de.ambivalenton.allgorithmus

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

internal fun JSONArray.strings()=List(length()){ getString(it) }
internal fun JSONArray.ints()=List(length()){ getInt(it) }
private fun digest(value:String)=MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
private const val header="# Allgorithmus 1"
private val fence="```"

/** Most exercises one prompt asks for. */
const val PROMPT_MAX=100
/** Answers within the chosen subjects before the prompt aims at weak spots instead of spreading evenly. */
const val PROMPT_EVIDENCE=20

/** Why the learning model puts a topic into the prompt. */
enum class PromptReason(val title:String) {
    MISTAKES("Fehler noch offen"), SHAKY("noch unsicher"), FADING("verblasst gerade"), FRESH("noch nicht geübt"), BASE("Grundlage")
}
/** One learning topic of a prompt and the number of exercises the AI writes for it. [sample] is a task that does not sit yet. */
data class PromptTopic(val topic:String,val subject:String,val focus:String,val count:Int,val reason:PromptReason,
                       val numbers:Boolean,val sample:String="")
/**
 * What the learning model makes of the chosen subjects. With enough evidence ([learned]) most exercises go to the
 * weakest topics, some to fading ones and a few to topics not practised yet; before that they spread evenly over
 * the main topics of the learning modules. [answers] counts the evidence inside the chosen subjects.
 */
data class PromptPlan(val subjects:Set<String>,val count:Int,val topics:List<PromptTopic>,val kinds:Map<Kind,Int>,
                      val answers:Int,val learned:Boolean)

/** Splits [total] into whole parts proportional to [weights], largest remainders first. */
internal fun apportion(total:Int,weights:List<Double>):List<Int> {
    if(weights.isEmpty())return emptyList()
    val sum=weights.sum()
    if(sum<=0)return List(weights.size){ if(it==0)total else 0 }
    val raw=weights.map { it/sum*total }
    val parts=raw.map { kotlin.math.floor(it).toInt() }.toMutableList()
    var left=total-parts.sum()
    for(i in raw.indices.sortedByDescending { raw[it]-kotlin.math.floor(raw[it]) }) { if(left<=0)break; parts[i]++; left-- }
    return parts
}

/** Exercises per type. Every available type appears from five exercises on; weak answer forms get a little more. */
internal fun promptKinds(count:Int,numbers:Boolean,weak:Set<Kind>):Map<Kind,Int> {
    val kinds=listOf(Kind.SINGLE,Kind.MULTI,Kind.TERM,Kind.NUMBER,Kind.TEXT).filter { it!=Kind.NUMBER || numbers }
    val base=mapOf(Kind.SINGLE to .40,Kind.MULTI to .15,Kind.TERM to .15,Kind.NUMBER to .12,Kind.TEXT to .18)
    val parts=apportion(count,kinds.map { base.getValue(it)+(if(it in weak).08 else 0.0) }).toMutableList()
    if(count>=kinds.size)for(i in kinds.indices)if(parts[i]==0) {
        val donor=parts.indices.maxBy { parts[it] }
        parts[donor]--;parts[i]++
    }
    return kinds.zip(parts).filter { it.second>0 }.toMap()
}

fun Mind.promptPlan(subjects:Set<String>,count:Int,now:Long):PromptPlan {
    val n=count.coerceIn(1,PROMPT_MAX)
    val pool=bank.filter { !it.id.startsWith("local-") && it.dossier==null && (subjects.isEmpty() || it.subject in subjects) }
    val byTopic=pool.groupBy { it.topic }
    // The latest answer per family inside the chosen subjects. Retries and self-rated cases are no evidence.
    val latest=LinkedHashMap<String,Attempt>()
    var answers=0
    for(a in history) {
        val q=byId[a.id] ?: continue
        if(q.topic !in byTopic || q.id.startsWith("local-"))continue
        answers++
        if(!a.retry && !q.open)latest[q.family]=a
    }
    val open=struggles.toHashSet()
    class Score(val topic:String,val tries:Int,val misses:Int,val recall:Double,val stuck:Exercise?) {
        val weakness=.6*misses/tries+.4*(1-recall)+(if(stuck!=null).15 else 0.0)
    }
    val scores=latest.entries.groupBy { byId.getValue(it.value.id).topic }.map { (topic,entries)->
        Score(topic,entries.size,entries.count { it.value.points<100 || it.value.aided },
            entries.map { brain.trace(it.key)?.recall(now) ?: 0.0 }.average(),
            entries.lastOrNull { it.key in open }?.let { byId[it.value.id] })
    }
    // Main topics of the learning modules, taken in turns from each subject so a small prompt still spans the subjects.
    val lanes=pool.groupBy { it.subject }.toSortedMap().values.map { rows->
        rows.map { it.module }.distinct().sorted().mapNotNull { modules[it]?.takeIf { t->t in byTopic } }.distinct().toMutableList()
    }
    val main=ArrayList<String>()
    while(lanes.any { it.isNotEmpty() })for(lane in lanes)if(lane.isNotEmpty())main+=lane.removeAt(0)
    val learned=answers>=PROMPT_EVIDENCE && scores.count { it.tries>=2 }>=2
    val picks=ArrayList<Triple<String,PromptReason,Double>>()
    if(learned) {
        val weak=scores.filter { it.tries>=2 && it.weakness>=.3 }.sortedByDescending { it.weakness }.take(6)
        val fading=scores.filter { s->s.tries>=2 && weak.none { it.topic==s.topic } && s.recall<.85 }.sortedBy { it.recall }.take(3)
        val fresh=main.filter { t->scores.none { it.topic==t } }.take(4)
        val share=apportion(n,listOf(if(weak.isEmpty())0.0 else .6,if(fading.isEmpty())0.0 else .2,if(fresh.isEmpty())0.0 else .2))
        for((part,group) in listOf(
            share[0] to weak.map { Triple(it.topic,if(it.stuck!=null)PromptReason.MISTAKES else PromptReason.SHAKY,it.weakness) },
            share[1] to fading.map { Triple(it.topic,PromptReason.FADING,1.0) },
            share[2] to fresh.map { Triple(it,PromptReason.FRESH,1.0) })) {
            val counts=apportion(part,group.map { it.third })
            group.zip(counts).forEach { (g,c)->if(c>0)picks+=Triple(g.first,g.second,c.toDouble()) }
        }
    }
    if(picks.isEmpty()) {
        val spread=main.take(minOf(n,12))
        apportion(n,spread.map { 1.0 }).zip(spread).forEach { (c,t)->if(c>0)picks+=Triple(t,PromptReason.BASE,c.toDouble()) }
    }
    val topics=picks.map { (topic,reason,c)->
        val rows=byTopic.getValue(topic)
        val first=rows.first()
        val stuck=scores.firstOrNull { it.topic==topic }?.stuck?.takeIf { reason==PromptReason.MISTAKES }
        PromptTopic(topic,first.subject,first.focus,c.toInt(),reason,rows.any { it.kind==Kind.NUMBER || it.calculation },
            stuck?.prompt?.substringBefore("\n\n")?.replace('\n',' ')?.take(180).orEmpty())
    }
    val weakKinds=gaps.filter { it.group=="kind" }.mapNotNull { g->Kind.entries.firstOrNull { it.title==g.label } }.toSet()
    val numbers=topics.isEmpty() || topics.any { it.numbers }
    return PromptPlan(subjects,n,topics,promptKinds(n,numbers,weakKinds),answers,learned)
}

private val kindWords=mapOf(Kind.SINGLE to "wahl",Kind.MULTI to "mehrfach",Kind.TERM to "luecke",Kind.NUMBER to "zahl",Kind.TEXT to "offen")
private val kindHints=mapOf(Kind.SINGLE to "eine richtige von vier Optionen",Kind.MULTI to "genau zwei richtige von vier Optionen",
    Kind.TERM to "ein Satz mit genau einer Lücke ___",Kind.NUMBER to "Rechenaufgabe mit eindeutigem Ergebnis",
    Kind.TEXT to "kurzer Praxisfall mit Musterlösung")

/** A prompt for an AI of the learner's choice: the plan, the quality rules of the exam and the import format. */
fun Mind.promptFor(subjects:Set<String> = emptySet(),count:Int=10,now:Long=System.currentTimeMillis())=promptFor(promptPlan(subjects,count,now))

fun promptFor(plan:PromptPlan):String {
    val anchor=plan.topics.firstOrNull()?.topic ?: "Angebotsvergleich"
    val n=plan.count
    fun tasks(c:Int)=if(c==1)"1 Aufgabe" else "$c Aufgaben"
    val profile=buildString {
        if(plan.topics.isEmpty()) {
            appendLine("Verteile die Aufgaben auf zentrale Lernfelder der Ausbildung.")
            return@buildString
        }
        if(plan.learned) {
            appendLine("Die App kennt den Lernstand aus ${plan.answers} Antworten in diesen Fächern. Die Themen sind nach Bedarf sortiert, das schwächste zuerst. Halte die Anzahl je Thema genau ein.")
        } else {
            appendLine("Die App kennt den Lernstand in diesen Fächern noch kaum. Verteile die Aufgaben genau so auf die Lernthemen und beginne je Thema mit einer leichten Einstiegsaufgabe.")
        }
        for((i,t) in plan.topics.withIndex()) {
            appendLine("${i+1}. „${t.topic}“ (${t.subject}, ${t.focus}) – ${tasks(t.count)} – ${t.reason.title}"+if(t.numbers)" – Rechnen möglich" else "")
            if(t.sample.isNotBlank())appendLine("   Diese Aufgabe sitzt noch nicht: „${t.sample}“")
        }
        if(plan.topics.any { it.sample.isNotBlank() })appendLine("Zu solchen Beispielen schreibst du neue Varianten desselben Konzepts mit anderen Zahlen, Branchen und Blickwinkeln, keine Kopien.")
    }.trimEnd()
    val mix=plan.kinds.entries.joinToString("\n") { (k,c)->"- ${kindWords.getValue(k)}: $c (${kindHints.getValue(k)})" }
    return """
Du bist erfahrene IHK-Prüferin oder erfahrener IHK-Prüfer und schreibst Übungsaufgaben für die Ausbildung „Kaufmann/Kauffrau für Digitalisierungsmanagement“ (Ausbildungsordnung 2020, Abschlussprüfung Teil 1 und Teil 2). Erstelle genau ${tasks(n)} auf Deutsch für die Lern-App Allgorithmus. Keine kopierten Prüfungsaufgaben.

THEMEN AUS DEM LERNPROFIL
$profile

AUFGABENTYPEN (genau diese Anzahl je typ)
$mix
Rechenaufgaben nur bei Themen, in denen tatsächlich gerechnet wird.

QUALITÄT AUF IHK-NIVEAU
- Fachlich korrekt und aktuell (Stand 2026). Gesetze, Normen und Fachbegriffe richtig verwenden, nichts erfinden.
- Handlungsorientierte Situationen aus wechselnden Branchen, wie in der Prüfung.
- Eindeutig: genau eine fachlich vertretbare Lösung, bei mehrfach genau zwei.
- Ablenker sind plausibel, ähnlich lang und aus derselben Kategorie. Kein „alle“ oder „keine der genannten“, keine doppelte Verneinung.
- Jede wahl-Aufgabe muss auch ohne sichtbare Optionen lösbar sein, denn die App fragt sie auch frei ab. Nennt die frage die Optionen („Welche der folgenden …“), gib in abruf dieselbe Frage ohne Bezug auf Optionen an.
- stufe 1 Grundwissen, 2 Verständnis an einem einfachen Beispiel, 3 Anwendung in einer Prüfungssituation, 4 Analyse eines Falls mit mehreren Angaben (verknüpfen, Fehler finden, mehrstufig rechnen), 5 Bewertung von Alternativen mit begründeter Empfehlung. Mische etwa 25 % / 30 % / 25 % / 12 % / 8 %.
- Höchstens jede zehnte Aufgabe darf dezent im Raumfahrt-Umfeld spielen, etwa mit einem Satellitendienst als Kunden, und nur, wenn die Frage dadurch realistisch und verständlich bleibt.

RÜCKMELDUNGEN FÜR DIE APP
- grund: 1 bis 3 Sätze, warum die Lösung stimmt. Bei zahl der vollständige Rechenweg mit Einheiten.
- rueckmeldung (nur wahl und mehrfach): genau 4 kurze Sätze in der Reihenfolge der optionen. Bei richtigen Optionen, warum sie stimmen; bei falschen, warum sie nicht passen oder womit man sie verwechselt.
- fehler: der typische Denkfehler bei dieser Aufgabe in einem Satz. Die App zeigt ihn nach einer falschen Antwort.

DATEIFORMAT (verbindlich)
Antworte nur mit Markdown. Erste Zeile exakt „$header“, darunter ein Codeblock ${fence}json mit einem JSON-Array. Bei mehr als 25 Aufgaben teile auf mehrere solche Blöcke auf, jeder mit eigener Zeile „$header“ davor.
Felder je Aufgabe, alle Texte als Strings ohne HTML:
- thema: exakt einer der oben genannten Themennamen
- stufe: 1 bis 5 als Zahl
- typ: wahl, mehrfach, luecke, zahl oder offen
- frage, loesung, grund und fehler
- wahl: optionen (4 verschiedene Texte), loesung ist der exakte Text der richtigen Option, rueckmeldung (4), varianten (übliche Schreibweisen und Synonyme der Lösung, optional), abruf (optional)
- mehrfach: optionen (4), loesung ist eine Liste mit den zwei exakten Optionstexten, rueckmeldung (4). Die frage fordert ausdrücklich zwei Antworten.
- luecke: genau ein ___ in frage, loesung ist der Fachbegriff, varianten (Synonyme und Schreibweisen)
- zahl: einheit, loesung als Dezimalzahl ohne Einheit und ohne Tausenderpunkt, toleranz (optional, etwa "0.01")
- offen: loesung ist eine Musterlösung in 2 bis 4 Sätzen, kriterien sind 2 bis 4 Stichwörter, die wörtlich in der Musterlösung stehen
Prüfe vor der Ausgabe jede Lösung, jeden Rechenweg und die Anzahl je typ und thema.
Muster, nur für die Struktur. Ersetze alle Inhalte durch eigene passende Fälle.
$header
${fence}json
[
{"thema":"$anchor","stufe":1,"typ":"wahl","frage":"Wie heißt ein Preisnachlass bei Zahlung innerhalb einer Frist?","optionen":["Skonto","Rabatt","Bonus","Zins"],"loesung":"Skonto","rueckmeldung":["Richtig: Skonto belohnt die Zahlung innerhalb der Skontofrist.","Rabatt gibt es unabhängig vom Zahlungszeitpunkt, etwa für Menge oder Treue.","Ein Bonus wird nachträglich für den Umsatz eines Zeitraums gewährt.","Zinsen sind ein Preis für Kapital, kein Nachlass."],"varianten":["Skontoabzug"],"grund":"Die Zahlung innerhalb der Frist löst den Abzug aus.","fehler":"Skonto wird oft mit Rabatt verwechselt, der nicht an eine Zahlungsfrist gebunden ist."},
{"thema":"$anchor","stufe":2,"typ":"mehrfach","frage":"Welche zwei Angaben braucht ein Angebotsvergleich, um den Bezugspreis zu ermitteln? Wähle zwei.","optionen":["Bezugskosten","Lieferantenskonto","Firmensitz des Lieferanten","Gründungsjahr"],"loesung":["Bezugskosten","Lieferantenskonto"],"rueckmeldung":["Richtig: Fracht und Verpackung erhöhen den Bezugspreis.","Richtig: Skonto senkt den Preis bei rechtzeitiger Zahlung.","Der Sitz ändert den Preis nicht.","Das Alter des Unternehmens ist für den Preis unerheblich."],"grund":"Der Bezugspreis entsteht aus dem Listenpreis abzüglich Nachlässen und zuzüglich Bezugskosten.","fehler":"Qualitative Merkmale gehören in die Nutzwertanalyse, nicht in die Preisrechnung."},
{"thema":"$anchor","stufe":1,"typ":"luecke","frage":"Ein Nachlass nur für schnelle Zahlung heißt ___.","loesung":"Skonto","varianten":["Skontoabzug"],"grund":"Die Skontofrist muss eingehalten werden.","fehler":"Rabatt ist kein Nachlass für schnelle Zahlung."},
{"thema":"$anchor","stufe":2,"typ":"zahl","frage":"2 % Skonto auf 750 € netto. Wie hoch ist der Skontobetrag?","einheit":"€","loesung":"15","grund":"750 € × 0,02 = 15 €","fehler":"Skonto wird vom Zieleinkaufspreis berechnet, nicht vom Listenpreis vor Rabatt."},
{"thema":"$anchor","stufe":3,"typ":"offen","frage":"Wie prüfst du eine Skontovereinbarung auf einer Eingangsrechnung?","loesung":"Ich prüfe die Frist ab Rechnungsdatum und die Basis des Abzugs. Danach vergleiche ich den Skontoertrag mit den Kosten eines Kredits.","kriterien":["Frist","Basis"],"grund":"Nicht alle Positionen sind skontofähig, und die Frist entscheidet über den Abzug.","fehler":"Viele rechnen Skonto auf den Bruttobetrag samt Fracht, obwohl die Vereinbarung oft nur den Warenwert erfasst."}
]
$fence
""".trim()
}

data class BundlePreview(val raw:String,val exercises:List<Exercise>,val problems:List<String>,val duplicates:Int) {
    val key get()=digest(raw).take(16)
}
data class Pack(val key:String,val active:Boolean,val rows:List<Exercise>)

/** The json blocks of an AI answer: each after a line "# Allgorithmus 1". Text around them is ignored. */
private fun blocks(raw:String):List<String> {
    val lines=raw.removePrefix("\uFEFF").lines()
    val out=ArrayList<String>()
    var i=0
    while(i<lines.size) {
        if(lines[i].trim()!=header){i++;continue}
        var j=i+1
        while(j<lines.size && lines[j].isBlank())j++
        require(j<lines.size && lines[j].trim().equals(fence+"json",true)){"Nach „$header“ fehlt der JSON-Codeblock."}
        val end=(j+1 until lines.size).firstOrNull { lines[it].trim()==fence } ?: error("Der JSON-Codeblock ist nicht geschlossen.")
        out+=lines.subList(j+1,end).joinToString("\n")
        i=end+1
    }
    require(out.isNotEmpty()){"Es fehlen die Überschrift „$header“ oder der JSON-Codeblock."}
    return out
}
private fun array(data:String):JSONArray {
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
    require(arr!=null && parser.nextClean()=='\u0000' && arr.length() in 1..PROMPT_MAX){"Erwartet wird je Block ein JSON-Array mit 1 bis $PROMPT_MAX Aufgaben."}
    return arr
}

/**
 * Checks an AI answer before anything is stored. Accepts one or more blocks with up to 200 exercises in all.
 * Topics anchor the exercises in the catalog, so the learning model treats them like their neighbours.
 */
fun parseBundle(raw:String,bank:List<Exercise>):BundlePreview {
    require(raw.toByteArray().size<=524288){"Maximal 512 KiB pro Datei."}
    val items=blocks(raw).map(::array).flatMap { arr->List(arr.length()){ arr.opt(it) } }
    require(items.size<=2*PROMPT_MAX){"Höchstens ${2*PROMPT_MAX} Aufgaben auf einmal."}
    val signatures=bank.mapTo(hashSetOf()) { signature(it.prompt) }
    val curated=bank.filter { !it.id.startsWith("local-") }
    val topics=curated.groupBy { signature(it.topic) }
    val accepted=mutableListOf<Exercise>()
    val errors=mutableListOf<String>()
    var dup=0
    for((n,item) in items.withIndex()) {
        try {
            val obj=item as? JSONObject ?: error("Aufgabe muss ein Objekt sein")
            fun string(value:Any?,key:String,max:Int):String {
                require(value is String && value.trim().length in 1..max && value.none { it=='\u0000' || it in '\u202A'..'\u202E' }){"Feld $key prüfen"}
                return value.trim()
            }
            fun text(key:String,max:Int=600)=string(obj.opt(key),key,max)
            fun optional(key:String,max:Int)=if(obj.has(key))text(key,max) else ""
            fun list(key:String,max:Int=140):List<String> {
                if(!obj.has(key))return emptyList()
                val a=obj.optJSONArray(key)
                require(a!=null && a.length()<=10){"$key muss eine Liste sein"}
                return List(a.length()){ string(a.opt(it),key,max) }
            }
            val level=obj.opt("stufe")
            require(level is Int && level in 1..LevelNames.size){"Stufe 1 bis 5 angeben"}
            val topic=text("thema",85)
            val anchor=topics[signature(topic)]?.first()
            val prompt=text("frage")
            val typ=text("typ",12)
            // Two right options come as a list or, as in older prompts, joined by " · ".
            val parts=if(obj.opt("loesung") is JSONArray)list("loesung") else text("loesung").split(" · ")
            val solution=parts.joinToString(" · ")
            val why=text("grund",900)
            val pitfall=optional("fehler",400)
            val recall=optional("abruf",600)
            val options=list("optionen")
            val aliases=list("varianten")
            val feedback=list("rueckmeldung",300)
            val kind=when(typ) {
                "wahl","mehrfach"->if(parts.size==1 && typ=="wahl")Kind.SINGLE else Kind.MULTI
                "luecke"->Kind.TERM
                "zahl"->Kind.NUMBER
                "offen"->Kind.TEXT
                else->error("Typ unbekannt")
            }
            val choice=kind==Kind.SINGLE || kind==Kind.MULTI
            val keys=if(choice)parts.map { options.indexOf(it) }.toSet() else emptySet()
            if(choice) {
                require(options.size==4 && options.distinctBy(::signature).size==4 && keys.size==parts.size &&
                    keys.size==(if(kind==Kind.MULTI)2 else 1) && -1 !in keys && options.none { " · " in it } &&
                    aliases.none { v->options.any { it !in parts && signature(v)==signature(it) } }){"Auswahl oder Lösung mehrdeutig"}
                require(feedback.isEmpty() || feedback.size==options.size){"rueckmeldung braucht einen Satz je Option"}
            } else require(options.isEmpty() && feedback.isEmpty()){"Nur wahl und mehrfach haben Optionen"}
            if(kind==Kind.TERM)require(prompt.split("___").size==2){"Genau eine Lücke ___ erforderlich"}
            val criteria=when {
                choice->parts.map { if(keys.size==1)listOf(it)+aliases else listOf(it) }
                kind==Kind.TEXT->list("kriterien").also { require(it.size in 2..4 && it.distinctBy(::signature).size==it.size){"2–4 Kriterien angeben"} }.map { listOf(it) }
                else->emptyList()
            }
            val number=if(kind==Kind.NUMBER) {
                require(Regex("""-?\d{1,12}([,.]\d{1,8})?""").matches(solution)){"Zahl ohne Einheit angeben"}
                // Plain digits: toDouble() would store twelve million as 1.2E7 and fifteen as 15.0.
                java.math.BigDecimal(solution.replace(',','.')).let { if(it.signum()==0)"0" else it.stripTrailingZeros().toPlainString() }
            } else solution
            val tolerance=if(kind==Kind.NUMBER && obj.has("toleranz")) {
                val raw=obj.get("toleranz").toString().replace(',','.')
                raw.toDoubleOrNull()?.takeIf { it in 0.0..1e6 } ?: error("toleranz als Zahl angeben")
            } else 0.0
            val id="local-"+digest(signature(prompt)+"\n"+solution).take(32)
            val q=Exercise(id,anchor?.subject ?: "Eigene Pakete",anchor?.topic ?: topic,anchor?.module ?: "KI",anchor?.field ?: 0,
                anchor?.exam ?: "Eigen",anchor?.skill ?: topic,id,anchor?.task ?: kind.title,level,kind,prompt,number,
                why,options,keys,aliases,criteria,if(kind==Kind.NUMBER)text("einheit",18) else "",tolerance,source="Eigener Import",
                recall=recall.ifBlank { prompt },optionFeedback=feedback,pitfall=pitfall)
            require(evaluate(q,if(kind==Kind.NUMBER)number.replace('.',',') else solution).correct){"Musterlösung passt nicht zu den Kriterien"}
            if(signatures.add(signature(prompt)))accepted+=q else dup++
        } catch(e:Exception) {
            errors+="Aufgabe ${n+1} · ${e.message?.take(100)}"
        }
    }
    return BundlePreview(raw,accepted,errors,dup)
}
