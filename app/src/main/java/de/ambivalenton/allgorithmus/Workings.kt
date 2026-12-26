package de.ambivalenton.allgorithmus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.*
import java.util.Locale
import kotlin.math.*

/*
 * How the algorithm works, step by step: what each part is for, its formula, and the learner's own numbers in it. Every
 * constant is read from the code that uses it, so the page cannot tell anything else than what happens.
 */

private fun d(x:Double,places:Int=2)="%.${places}f".format(Locale.GERMANY,x).replace('-','−')

/** A formula on lines of its own. "^{…}" raises. A long line shrinks, it never breaks. */
@Composable private fun Formula(vararg lines:String) {
    val measurer=rememberTextMeasurer()
    val style=numerals.copy(color=Milk,fontWeight=FontWeight.Medium)
    BoxWithConstraints(Modifier.fillMaxWidth().background(Loft,RoundedCornerShape(16.dp)).padding(horizontal=14.dp,vertical=11.dp)) {
        // All lines of a formula share one size.
        val size=remember(lines.toList(),constraints.maxWidth,style) {
            generateSequence(14f) { it-.25f }.first { sp->sp<=5f || lines.all { measurer.measure(typeset(it),style.copy(fontSize=sp.sp),softWrap=false).size.width<=constraints.maxWidth } }
        }
        Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
            for(l in lines)BasicText(typeset(l),Modifier.semantics { contentDescription=l.trim().replace("^{"," hoch ").replace("}","") },
                style.copy(fontSize=size.sp,lineHeight=(size*1.6f).sp),maxLines=1,softWrap=false)
        }
    }
}
internal fun typeset(s:String)=buildAnnotatedString {
    var i=0
    while(i<s.length) {
        val end=if(i+1<s.length && s[i+1]=='{' && s[i]=='^')s.indexOf('}',i) else -1
        if(end<0){ append(s[i]);i++;continue }
        withStyle(SpanStyle(fontSize=.72.em,baselineShift=BaselineShift(.42f))) { append(s.substring(i+2,end)) }
        i=end+1
    }
}
/** The learner's own numbers. */
@Composable private fun Yours(text:String)=Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
    Label("Bei dir",Sea,Modifier.padding(top=2.dp));Copy(text,Milk,14)
}
@Composable private fun Rows(rows:List<Pair<String,String>>) {
    for((a,b) in rows)Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
        Copy(a,Milk,14,Modifier.weight(1f))
        OneLine(b,13f,Haze,style=numerals)
    }
}

internal fun LazyListScope.workings(mind:Mind,c:Chronicle,size:DeckSize) {
    val brain=mind.brain
    val w=Fsrs.w
    fun part(title:String,hint:String,content:@Composable ColumnScope.()->Unit)=item("how-$title") { Fold(title,hint,children=content) }

    part("Vergessen","Wie sicher du einen Begriff noch weißt") {
        Copy("Für jeden Begriff merkt sich die App eine Stabilität S in Tagen. Daraus folgt, mit welcher Chance R du ihn nach t Tagen noch weißt. Nach genau S Tagen sind es 90 %.",Milk)
        Formula("R = (1 + ${d(Fsrs.factor)} · t / S)^{${d(Fsrs.decay,3)}}")
        c.specimen?.let { (term,t)->
            val days=(c.now-t.last)/DAY.toDouble()
            Yours("„$term“ hat S = ${d(t.stability,if(t.stability<1)2 else 1)} Tage und kam zuletzt vor ${inAgo(days)} dran. R = ${percent(t.recall(c.now))}.")
        }
        Copy("Das Modell heißt FSRS-6 und ist frei verfügbar. Seine 21 Werte stammen aus vielen Millionen Wiederholungen anderer Lernender.",size=13)
    }
    part("Bewertung","Was eine Antwort über dich verrät") {
        Copy("Jede Antwort bekommt eine Note von 1 bis 4. Sie legt fest, mit welcher Stabilität ein neuer Begriff startet.",Milk)
        Rows(listOf("1 · falsch" to "S = ${d(Fsrs.initStability(1),1)} Tage","2 · mit Tipp oder sehr langsam" to "S = ${d(Fsrs.initStability(2),1)} Tage",
            "3 · richtig" to "S = ${d(Fsrs.initStability(3),1)} Tage","4 · schnell selbst getippt" to "S = ${d(Fsrs.initStability(4),1)} Tage"))
        Copy("Sehr langsam heißt: über 160 % der erwarteten Zeit. Schnell heißt: höchstens 40 %. Die erwartete Zeit hängt von Fragenart, Textlänge und Schwierigkeit ab.",size=13)
    }
    part("Behalten","Warum Pausen dein Wissen festigen") {
        Copy("Weißt du einen Begriff wieder, wächst seine Stabilität. Je knapper du dich noch erinnerst, desto mehr. D ist die Schwierigkeit des Begriffs von 1 bis 10.",Milk)
        Formula("S neu = S · (1 + Z)","Z = ${d(exp(w[8]))} · (11 − D) · S^{−${d(w[9])}}","    · (e^{${d(w[10])} · (1 − R)} − 1)")
        Copy("Bei Note 2 zählt Z nur zu ${percent(w[15])}, bei Note 4 zu ${percent(w[16])}.",size=13)
        Copy("Nach einem Fehler fällt sie, aber nicht auf null:")
        Formula("S neu = ${d(w[11])} · D^{−${d(w[12])}}","    · ((S + 1)^{${d(w[13])}} − 1)","    · e^{${d(w[14])} · (1 − R)}")
        c.specimen?.let { (term,t)->Yours("„$term“: D = ${d(t.difficulty,1)}, ${counted(t.reviews,"Mal","Mal")} geübt, ${counted(t.lapses,"Mal","Mal")} vergessen.") }
    }
    part("Wiederholung","Wann ein Begriff zurückkommt") {
        Copy("Ein Begriff kommt zurück, sobald R auf ${percent(Fsrs.RETENTION)} gefallen ist. So bleibt Zeit für Neues.",Milk)
        Formula("Pause = S / ${d(Fsrs.factor)} · (${d(Fsrs.RETENTION,1)}^{1 / ${d(Fsrs.decay,3)}} − 1)","Pause ≈ ${d(Fsrs.interval(1.0),1)} · S")
        Rows(listOf("nach einem Fehler" to "10 Minuten","mindestens" to "12 Stunden","höchstens" to "1 Jahr"))
        c.specimen?.let { (term,t)->Yours("„$term“ ist "+(t.due-c.now).let { if(it<=0)"jetzt fällig." else "in ${inAgo(it/DAY.toDouble())} wieder dran." }) }
    }
    part("Dein Faktor","h = ${d(brain.hold)}") {
        Copy("Menschen vergessen verschieden schnell. Der Faktor h streckt oder staucht deshalb alle Stabilitäten. Er startet bei 1 und bewegt sich mit jeder Antwort, die auf eine frühere folgt.",Milk)
        Formula("S von dir = h · S")
        Copy("Für 17 Werte von h zwischen 1/16 und 16 rechnet die App aus, wie gut sie zu allen deinen Antworten passen. h ist das gewichtete Mittel.")
        Formula("Gewicht = e^{−(ln h / 1,2)² / 2}","    · P(deine Antworten | h)")
        Yours(if(brain.holdEvidence==0)"Noch keine Wiederholung mit Abstand, also h = 1." else "h = ${d(brain.hold)} aus ${many(brain.holdEvidence,"Wiederholung","Wiederholungen")}. "+
            brain.hold.let { if(it in .95..1.05)"Du vergisst so schnell wie der Durchschnitt." else if(it>1)"Du behältst Begriffe ${factorText((it*10).roundToInt()/10.0)}-mal so lange wie der Durchschnitt." else "Begriffe halten bei dir ${percent(it)} der üblichen Zeit." })
    }
    part("Können","Was du bei neuen Fragen schaffst") {
        Copy("Auch ohne Übung löst du manches. Das schätzt ein Elo-Modell, wie beim Schach: Du trittst gegen die Frage an.",Milk)
        Formula("K = 1 / (1 + e^{−(N + M + F + A − G)})")
        Rows(listOf("N · dein Niveau" to d(brain.level),"M · Lernmodul" to "je Modul","F · Fertigkeit" to "je Fertigkeit","A · Form" to (0..5).map(brain::offset).let { "${d(it.min())} bis ${d(it.max())}" },"G · Schwierigkeit" to "ab −0,90"))
        Copy("Nach jeder Antwort rücken die Werte ein Stück. Überraschungen zählen mehr, und mit der Zahl n deiner Antworten werden die Schritte kleiner.")
        Formula("N neu = N + 0,3 / (1 + 0,06 · n)","    · (Ergebnis − P) · (1 − 0,9 · R)")
        Yours("N = ${d(brain.level)} nach ${many(brain.answers,"Antwort","Antworten")}.")
    }
    part("Vorhersage","Beides zusammen: Wissen und Können") {
        Copy("Entweder du erinnerst dich, oder du löst die Frage aus dem Können. Daraus wird eine Chance P.",Milk)
        Formula("P = 1 − (1 − K) · (1 − 0,9 · R)")
        Copy("Ein kleiner Mischer gleicht aus, wo diese Schätzung bei dir danebenliegt. Seine Gewichte lernt er aus deinen Antworten.")
        val b=brain.blend
        Formula("x = ${d(b[0])} + ${d(b[1])} · ln(P / (1 − P))","y = x + ${d(b[2])} · geübt + ${d(b[3])} · getippt".replace("+ −","− "),"P gemischt = 1 / (1 + e^{−y})")
        if(c.quality.n>0)Yours("Im Schnitt ${percent(c.predicted)} vorhergesagt, ${percent(c.actual)} eingetroffen.")
    }
    part("Auswahl","Welche Frage als Nächstes kommt") {
        Copy("Bis zu ${percent(REVIEW_SHARE)} einer Runde sind fällige Wiederholungen. Der Rest ist neu und soll dich fordern, aber nicht überfordern: Am liebsten sind der App Fragen, die du mit etwa 78 % Chance schaffst.",Milk)
        Formula("Wert = 0,15 + e^{−((P − 0,78) / 0,14)²}")
        Copy("Jede weitere Frage zum selben Thema verliert an Wert. So wechseln sich die Themen ab. t und f zählen, was zu diesem Thema und Fach schon in der Runde ist.")
        Formula("Wert / (1 + 0,6 · t + 0,3 · f)")
        Copy("In den letzten ${Brain.EXAM_WINDOW} Tagen vor deinem Prüfungstermin zählt nur noch, was eine Antwort am Prüfungstag bringt.")
        Formula("Gewinn = R mit Übung − R ohne Übung")
    }
    part("Kartenstapel","Stapelgröße und Selbsteinschätzung") {
        Copy("Ein Stapel startet bei $DECK_BASE Karten. Drei Faktoren machen ihn größer oder kleiner: deine Trefferquote T, die Übungstage der letzten zwei Wochen und wie oft du Stapel beendest.",Milk)
        Formula("T = (richtig + 8) / (Antworten + 10)","Können = 1 + 1,5 · (T − 0,8)")
        Formula("Fleiß = 0,75 + 0,075 · Tage","Ausdauer = 0,6 + 0,4 · (beendet + 2)","                     / (Stapel + 2)")
        Formula("Größe = $DECK_BASE · Können · Fleiß · Ausdauer")
        Copy("Es bleiben immer $DECK_MIN bis $DECK_MAX Karten, höchstens $DECK_MINUTES Minuten und höchstens $DECK_STEP mehr als beim letzten Mal.")
        Yours("$DECK_BASE · ${d(size.skill)} · ${d(size.diligence)} · ${d(size.stamina)} = ${d(size.raw,1)}. Der nächste Stapel hat ${size.size} Karten.")
        Copy("Fällige Karten kommen zuerst. Der Anteil neuer Begriffe hängt davon ab, wie viel du behältst: Q ist der Anteil der wiedergesehenen Begriffe, die noch saßen.")
        Formula("Neu = 0,4 + 6 · (Q − 0,75)")
        Yours("Q = ${percent(size.keep)}, also höchstens ${percent(size.share)} neue Begriffe im Stapel.")
        Copy("Jede Karte fragt in eine von zwei Richtungen: den Begriff erklären oder ihn nennen. Übung in die eine Richtung hilft der anderen kaum, deshalb zählt die App beide getrennt.")
        Formula("Ziel = 0,6 ± (|E − N| · S − 0,2 · (1 − S))")
        Copy("Plus gilt, wenn dir das Nennen schwerer fällt, sonst minus. S ist der Schwung: Klappt die schwächere Richtung zuletzt in mindestens 60 % der Fälle, ist er 1. Bis 35 % sinkt er auf 0, dann kommt mehr von dem, was dir liegt. Mit jeder Karte rückt der Anteil 3,5 % näher an dieses Ziel.")
        val ways=remember(mind) { mind.ways }
        Yours("E (Erklären) = ${percent(ways.explain)}, N (Nennen) = ${percent(ways.name)}, S = ${d(ways.drive)}. Deshalb fragen ${percent(ways.share)} der Karten nach dem Begriff.")
        Copy("Karten bewertest du selbst. Deshalb vergleicht die App: Wie oft stimmt die nächste Quizantwort zu einem Begriff, den du „gewusst“ hast? Je niedriger V, desto früher kommt die Karte wieder.")
        Formula("V = (${Trust.CALM.toInt()} + Treffer)","    / (${Trust.CALM.toInt()} + erwartete Treffer)")
        Yours("V = ${d(brain.trust.factor)} nach ${many(brain.trust.n,"geprüften Karte","geprüften Karten")}.")
    }
    part("Prognose","Die erwarteten Punkte unter „Prüfung“") {
        Copy("Für jeden Prüfungsteil schätzt die App ein eigenes Niveau. Neue Antworten zählen mehr: Eine, die 80 Antworten zurückliegt, zählt noch halb.",Milk)
        Formula("Gewicht = 0,5^{Antworten seitdem / 80}")
        Copy("Dann rechnet sie eine Prüfung mit echter Mischung der Fragenarten durch. Freitext und Rechnen wiegen am meisten.")
        Formula("Punkte = 100 · Summe(g · P)","         / Summe(g)")
        Rows(listOf("g · Freitext" to "8","g · Rechnen" to "5","g · Mehrfachwahl" to "3","g · alles andere" to "2"))
        Copy("Ab ${Outlook.EVIDENCE} Antworten aus einem Teil gibt es eine Zahl.",size=13)
    }
    part("Was dahintersteckt","Daten, Quellen und Grenzen") {
        Copy("Alles wird auf deinem Gerät berechnet und bleibt dort.",Milk)
        Copy("Die Formeln für das Vergessen kommen aus FSRS-6. Wie viel Neues und wie viel Wiederholung in eine Runde passt, wurde mit simulierten Lernenden eingestellt, nicht in einer Studie mit Menschen.")
        Copy("Eine Antwort zählt höchstens ${LONGEST_LOOK/60_000} Minuten Lernzeit. Wer das Handy liegen lässt, sammelt keine Stunden.")
    }
}
/** "2 Tagen", "3 Stunden": a span after "vor" and "in". */
private fun inAgo(days:Double)=if(days*24*60<60)counted((days*24*60).roundToInt().coerceAtLeast(1),"Minute","Minuten") else inDays(days).let {
    if(it.endsWith("Tage") || it.endsWith("Monate") || it.endsWith("Jahre"))it+"n" else it }
