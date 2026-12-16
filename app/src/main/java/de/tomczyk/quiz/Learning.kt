package de.tomczyk.quiz

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.*
import kotlin.random.Random

enum class Format(val label: String, val pool: Int) {
    TERM("Lückentext", 0), SINGLE("Einfachauswahl", 1), MULTI("Mehrfachauswahl", 1),
    TEXT("Freitext", 2), NUMBER("Rechnen", 3), REVIEW("Selbstkontrolle", 2)
}

data class Option(val label: String, val correct: Boolean)
data class Point(val label: String, val terms: List<String>)
data class Card(
    val id: String, val version: Int, val subject: String, val topic: String, val source: String,
    val format: Format, val difficulty: Int, val prompt: String, val solution: String,
    val explanation: String = "", val unit: String = "", val tolerance: Double = 0.0,
    val options: List<Option> = emptyList(), val accepted: List<String> = emptyList(),
    val points: List<Point> = emptyList(),val customSkill:String="",val freePrompt:String=prompt
) {
    val skill by lazy { describe(this) }
    val key get() = "$id/$version"
    val right get() = options.indices.filter { options[it].correct }.toSet()
    val shownSolution get() = listOf(solution, unit).filter(String::isNotBlank).joinToString(" ")
    fun answerText(text: String, marked: Set<Int>) =
        if (options.isEmpty() || marked.isEmpty()) text.trim() else marked.sorted().joinToString(" · ") { options[it].label }
}

private val nonWords = Regex("[^\\p{L}\\p{N}]+")
fun normalized(value: String): String =
    Normalizer.normalize(value.lowercase(), Normalizer.Form.NFKC)
        .replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss")
        .replace(nonWords, " ").trim()

private fun termKey(value: String) = normalized(value.replace("+"," plus ").replace("#"," sharp "))
    .replace(" ","")

// Keep operators, addresses and prefix lengths intact. "COUNT(*)" must differ from "COUNT()".
private fun recallKey(s: String) = Normalizer.normalize(s.lowercase(),Normalizer.Form.NFKC)
    .replace("ä","ae").replace("ö","oe").replace("ü","ue").replace("ß","ss")
    .replace("×","*").replace(Regex("""[\s\-]+"""),"").trimEnd('.')

private fun recall(card: Card, input: String): Grade {
    val criteria = card.points.ifEmpty { card.options.filter(Option::correct).map { Point(it.label,listOf(it.label)) } }
    val parts = when {
        criteria.size==1 -> listOf(input)
        input.any { it in ",;·\n" } -> input.split(',', ';','·','\n')
        else -> input.split(Regex("""\s+und\s+""",RegexOption.IGNORE_CASE))
    }
    val entries = parts.map(::recallKey).toMutableList()
    val missing = criteria.filterNot { point ->
        val candidates = (point.terms+point.label).map(::recallKey)
        val index = entries.indexOfFirst { it.isNotEmpty() && it in candidates }
        if(index>=0) entries.removeAt(index)
        index>=0
    }.map { it.label }
    return Grade(if(missing.isEmpty() && entries.isEmpty()) 100 else 0,missing)
}

val Card.entryHint: String get() = when(format) {
    Format.MULTI -> "${right.size} Antworten mit Komma trennen"
    Format.SINGLE -> "Fachbegriff oder kurze Antwort"
    Format.NUMBER -> "Ergebnis in $unit"
    Format.TERM -> "Lücke ausfüllen"
    else -> "Deine Antwort"
}
val Card.section: String get() = source.substringBeforeLast(" · ",source)

data class Grade(val score: Int, val missing: List<String> = emptyList())
fun numeric(text: String, unit: String): Double? {
    val raw = text.trim()
    val stripped = if(unit in listOf("€","EUR")) raw.removeSuffix("€").removeSuffix("EUR").trim() else raw
    val part = if (unit.isNotBlank() && raw.endsWith(unit, ignoreCase = true)) raw.dropLast(unit.length).trim() else stripped
    if(unit in listOf("€","EUR") && Regex("""[+-]?\d{1,3}(?:\.\d{3})+(?:,\d{1,2})?""").matches(part)) return part.replace(".","").replace(',','.').toDoubleOrNull()?.takeIf(Double::isFinite)
    if (!Regex("""[+-]?(?:\d+(?:[.,]\d+)?|[.,]\d+)""").matches(part)) return null
    return part.replace(',', '.').toDoubleOrNull()?.takeIf(Double::isFinite)
}

fun grade(card: Card, text: String = "", selected: Set<Int> = emptySet()): Grade {
    fun binary(pass: Boolean) = Grade(if (pass) 100 else 0)
    return when (card.format) {
        Format.SINGLE, Format.MULTI -> if (selected.isEmpty() && text.isNotBlank()) recall(card,text) else binary(card.right == selected)
        Format.TERM -> {
            val value = termKey(text)
            binary(value.isNotEmpty() && (card.accepted + card.solution).any {
                termKey(it) == value
            })
        }
        Format.NUMBER -> binary(numeric(text, card.unit)?.let {
            abs(it - card.solution.toDouble()) <= card.tolerance + 1e-10
        } == true)
        Format.TEXT -> {
            val answer = " " + normalized(text) + " "
            val missing = card.points.filterNot { point ->
                point.terms.any { answer.contains(" " + normalized(it) + " ") }
            }.map { it.label }
            Grade((100.0 * (card.points.size - missing.size) / card.points.size).roundToInt(), missing)
        }
        Format.REVIEW -> error("Die Karte benötigt einen Selbstvergleich.")
    }
}

const val DAY = 86_400_000L
data class Attempt(
    val id: String, val key: String, val at: Long, val score: Int, val confidence: Int,
    val response: String, val missing: List<String>, val interval: Long, val run: String,
    val self: Boolean = false,val trace:Trace=Trace()
) {
    val unsure get() = score < 100 || confidence in 0..1
    val date: LocalDate get() = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate()
}

fun interval(previous: Attempt?, score: Int, confidence: Int): Long {
    if (score == 0) return 600_000L
    if (score < 100) return 3_600_000L
    if (confidence == 0) return DAY
    val old = previous?.takeIf { it.score == 100 }?.interval ?: DAY / 2
    return (old * if (confidence == 2) 3.0 else 2.0).toLong().coerceIn(DAY, DAY * 90)
}

data class Memory(val recent: List<Attempt>) {
    val last = recent.lastOrNull()
    val due = last?.run { at + interval }
    fun priority(card: Card, now: Long, focus: String?): Double {
        val overdue = due?.let { ((now - it).toDouble() / DAY).coerceIn(-1.0, 7.0) } ?: 0.0
        val error = if (last == null) 0.0 else 1 - recent.takeLast(5).map { it.score }.average() / 100
        return (if (last == null) 52.0 else if (due!! <= now) 65.0 else 0.0) +
            35 * error + 3 * overdue + 12.0 / (1 + recent.size) +
            (1 - (last?.confidence?.takeIf { it >= 0 } ?: 1)) * 8 - (card.difficulty-1) * (if(last==null) 4.5 else 0.0) +
            (if (card.subject == focus) 26 else 0)
    }
}

enum class Mode(val label: String) { PRACTICE("Training"), EXAM("Prüfung"), FLASH("Karteikarten") }
data class Filter(
    val subject: String? = null, val topic: String? = null, val source: String? = null,
    val format: Format? = null, val difficulty: Int? = null, val mode: Mode = Mode.PRACTICE,
    val count: Int = 10, val marked: Boolean = false
) {
    fun accepts(c: Card, stars: Set<String>) = (subject == null || subject == c.subject) &&
        (topic == null || topic == c.topic) && (source == null || source == c.section) &&
        (format == null || format == c.format) && (difficulty == null || difficulty == c.difficulty) &&
        (!marked || c.id in stars) && (mode != Mode.EXAM || c.format != Format.REVIEW)
}

// At each step fill the largest quota deficit among the remaining nonempty pools.
fun select(pool: List<Card>, count: Int, memory: Map<String, Memory>, now: Long,
           focus: String? = null, random: Random = Random.Default): List<Card> {
    val ratios = listOf(.10, .70, .10, .10)
    val target = when {
        memory.size < 20 -> 1
        memory.values.count { it.last?.score==100 } >= memory.size*.75 -> 2
        else -> 1
    }
    val buckets = pool.distinctBy { it.id }.groupBy { it.format.pool }.mapValues { (group,cards) ->
        val ranked = cards.map {
            it to ((memory[it.key] ?: Memory(emptyList())).priority(it,now,focus) +
                random.nextDouble(14.0) - 6*abs(it.difficulty-target))
        }.sortedByDescending { it.second }.map { it.first }
        if(group!=1) ArrayDeque(ranked) else {
            // Reserve a multi-select within the first seven choices, even with many unseen easy singles.
            val singles=ArrayDeque(ranked.filter { it.format==Format.SINGLE })
            val pairs=ArrayDeque(ranked.filter { it.format==Format.MULTI })
            val mixed=ArrayDeque<Card>()
            repeat(minOf(ranked.size,100)) { i ->
                val multi=singles.isEmpty() || (pairs.isNotEmpty() &&
                    (i%6==4 || memory[pairs.first().key]?.due?.let { due -> due<=now }==true))
                mixed.add(if(multi)pairs.removeFirst() else singles.removeFirst())
            }
            mixed
        }
    }
    val used = IntArray(ratios.size)
    return buildList {
        repeat(count.coerceIn(0,100)) { index ->
            val kind = ratios.indices.filter { buckets[it]?.isNotEmpty() == true }
                .maxByOrNull { ratios[it] * (index + 1) - used[it] } ?: return@buildList
            add(buckets.getValue(kind).removeFirst())
            used[kind]++
        }
    }
}

data class Stats(val rows: List<Attempt>) {
    val fully = rows.count { it.score == 100 }
    val partial = rows.count { it.score in 1..99 }
    val wrong = rows.count { it.score == 0 }
    val percent = if (rows.isEmpty()) 0 else rows.map { it.score }.average().roundToInt()
    val points get() = (rows.sumOf { it.score } / 100.0).toString().removeSuffix(".0").replace('.', ',')
    fun streak(today: LocalDate): Int {
        val dates = rows.mapTo(mutableSetOf()) { it.date }
        var day = if (today in dates) today else today.minusDays(1)
        var days = 0
        while (day in dates) { days++; day = day.minusDays(1) }
        return days
    }
}
