package de.ambivalenton.allgorithmus

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * The thirteen subjects of the catalog. Every subject owns one colour, and the whole app uses it: planets and
 * their moons, the rivals' suns, cards, the quiz and the learning profile. Business subjects sit on the warm side
 * of the colour wheel, IT subjects on the cool side, so neighbouring subjects stay apart.
 */
enum class Subject(val title:String,val short:String,val tone:Long) {
    SICHERHEIT("IT-Sicherheit","Sicherheit",0xffff5d6c),
    BWL("BWL","BWL",0xffffa155),
    BESCHAFFUNG("Beschaffung","Beschaffung",0xffffd65a),
    PROZESSE("Prozesse","Prozesse",0xffc9ea62),
    DIGITALISIERUNG("Digitalisierung","Digital",0xff78df84),
    DATENANALYSE("Datenanalyse","Analyse",0xff45e2b4),
    PROJEKTE("Projekte","Projekte",0xff3fd3dc),
    ARBEITSPLATZ("IT-Arbeitsplatz","Arbeitsplatz",0xff6cc8ff),
    NETZWERKE("Netzwerke","Netzwerke",0xff7096ff),
    SOFTWARE("Software","Software",0xff9a8bff),
    DATENBANKEN("Datenbanken","Datenbanken",0xffc17eff),
    MARKETING("Marketing","Marketing",0xffec6fe0),
    WISO("WiSo","WiSo",0xffffa6c9);

    val color get()=Color(tone)

    companion object {
        private val byTitle=entries.associateBy { it.title }
        fun of(title:String)=byTitle[title]
        /** The first systems of a flight stay with subjects of the first training year. */
        val gentle=listOf(WISO,ARBEITSPLATZ,NETZWERKE,SICHERHEIT,PROJEKTE,BWL)
    }
}

/** Own packs without a catalog subject keep a neutral silver. */
private val ownTone=Color(0xffc9cfe8)

/** The colour of a subject on dark skies. Unknown subjects, such as own packs, are silver. */
fun subjectColor(title:String)=Subject.of(title)?.color ?: ownTone

/**
 * The subject colour for the current look: pastel on dark skies, darker on light glass so bars, borders and
 * labels keep their contrast.
 */
@Composable fun subjectTone(title:String):Color {
    val tone=subjectColor(title)
    return if(Night.luminance()>.5f)lerp(tone,Color.Black,.38f) else tone
}
@Composable fun subjectTone(subject:Subject?)=subjectTone(subject?.title ?: "")

/** The subject a rival examines, from the module of its topic. The examination board and the singularity have none. */
val Rival.subject get()=if(rule==Rule.COMMISSION)null else moduleSubject[module]

/** Every learning module belongs to exactly one subject. */
val moduleSubject:Map<String,Subject> = buildMap {
    fun code(prefix:Char,n:Int)=prefix+n.toString().padStart(2,'0')
    for(m in 1..5)put(code('A',m),Subject.ARBEITSPLATZ)
    for(m in 6..8)put(code('A',m),Subject.NETZWERKE)
    for(m in 9..11)put(code('A',m),Subject.SICHERHEIT)
    for(m in 12..13)put(code('A',m),Subject.SOFTWARE)
    put("A14",Subject.DATENBANKEN)
    put("A15",Subject.PROJEKTE)
    for(m in 1..5)put(code('B',m),Subject.PROZESSE)
    for(m in 6..8)put(code('B',m),Subject.DATENBANKEN)
    for(m in 9..10)put(code('B',m),Subject.DATENANALYSE)
    for(m in listOf(11,12,15))put(code('B',m),Subject.DIGITALISIERUNG)
    for(m in 13..14)put(code('B',m),Subject.MARKETING)
    for(m in 1..4)put(code('C',m),Subject.BESCHAFFUNG)
    for(m in 5..9)put(code('C',m),Subject.BWL)
    put("C10",Subject.NETZWERKE)
    for(m in 1..5)put(code('D',m),Subject.PROJEKTE)
    for(m in 1..5)put(code('W',m),Subject.WISO)
}
