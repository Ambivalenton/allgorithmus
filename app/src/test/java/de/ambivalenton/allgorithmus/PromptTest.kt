package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The AI prompt: subjects only, refined by the learning model, every answer form, and an import that keeps all feedback. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class PromptTest {
    private fun ex(id:String,subject:String,topic:String,module:String,kind:Kind=Kind.SINGLE)=Exercise(id,subject,topic,module,1,"AP1",
        "skill-$topic","fam-$id","aufgabe",1,kind,"Frage $id zu $topic",if(kind==Kind.NUMBER)"12.0" else "Alpha","Weil.",
        options=if(kind==Kind.SINGLE)listOf("Alpha","Beta","Gamma","Delta") else emptyList(),right=if(kind==Kind.SINGLE)setOf(0) else emptySet())
    private val bank=buildList {
        for((s,subject) in listOf("BWL","Netzwerke","WiSo").withIndex())for(m in 0..2)for(i in 0..5)
            add(ex("$s$m$i",subject,"$subject Thema $m","M$s$m",if(subject=="BWL" && m==0 && i==0)Kind.NUMBER else Kind.SINGLE))
    }
    private val now=100*DAY

    @Test fun sharesAddUpAndEveryFormAppears() {
        check(apportion(10,listOf(1.0,1.0,1.0))==listOf(4,3,3) && apportion(7,listOf(.6,.2,.2))==listOf(4,2,1))
        for(n in listOf(1,5,7,20,63,100)) {
            val kinds=promptKinds(n,true,emptySet())
            check(kinds.values.sum()==n)
            if(n>=5)check(kinds.keys==Kind.entries.toSet()-setOf(Kind.TRUTH,Kind.RUSH))
        }
        check(promptKinds(20,true,emptySet())==mapOf(Kind.SINGLE to 8,Kind.MULTI to 3,Kind.TERM to 3,Kind.NUMBER to 2,Kind.TEXT to 4))
        val noMath=promptKinds(20,false,setOf(Kind.TERM))
        check(Kind.NUMBER !in noMath && noMath.values.sum()==20 && noMath.getValue(Kind.TERM)>promptKinds(20,false,emptySet()).getValue(Kind.TERM))
    }

    @Test fun withoutEvidenceThePromptSpreadsOverTheModules() {
        val plan=Mind(bank,emptyList()).promptPlan(emptySet(),12,now)
        check(!plan.learned && plan.topics.size==9 && plan.topics.all { it.reason==PromptReason.BASE })
        check(plan.topics.sumOf { it.count }==12 && plan.kinds.values.sum()==12)
        check(plan.topics.take(3).map { it.subject }==listOf("BWL","Netzwerke","WiSo"))
        val wiso=Mind(bank,emptyList()).promptPlan(setOf("WiSo"),30,now)
        check(wiso.topics.map { it.count }==listOf(10,10,10) && wiso.topics.all { it.subject=="WiSo" })
        // Calculations only where a topic has them.
        check(Kind.NUMBER !in wiso.kinds && Kind.NUMBER in Mind(bank,emptyList()).promptPlan(setOf("BWL"),20,now).kinds)
        val text=promptFor(wiso)
        check("„WiSo Thema 0“" in text && "10 Aufgaben" in text && "rueckmeldung" in text && "fehler" in text)
    }

    @Test fun withEvidenceThePromptAimsAtWeakTopics() {
        var mind=Mind(bank,emptyList())
        val bwl=bank.filter { it.subject=="BWL" }
        for(i in 0 until 26) {
            val q=bwl[i%bwl.size]
            val wrong=q.topic=="BWL Thema 1"
            mind=mind.after(mind.record(q,Grade(if(wrong)0 else 100),9000,!q.choice,false,"Quiz",now-(26-i)*3_600_000L))
        }
        val plan=mind.promptPlan(setOf("BWL"),20,now)
        check(plan.learned && plan.answers==26)
        val first=plan.topics.first()
        check(first.topic=="BWL Thema 1" && first.reason==PromptReason.MISTAKES && first.sample.startsWith("Frage"))
        check(first.count==plan.topics.maxOf { it.count } && plan.topics.sumOf { it.count }==20)
        check(plan.topics.none { it.subject!="BWL" })
        check("Diese Aufgabe sitzt noch nicht" in promptFor(plan))
        // Other subjects know nothing yet and stay broad.
        check(!mind.promptPlan(setOf("Netzwerke"),20,now).learned)
    }

    @Test fun importKeepsFeedbackRecallAndTolerance() {
        val f="```"
        val bundle="""Hier sind deine Aufgaben:
# Allgorithmus 1
${f}json
[{"thema":"BWL Thema 1","stufe":2,"typ":"mehrfach","frage":"Welche zwei passen? Wähle zwei.","optionen":["Alpha","Beta","Gamma","Delta"],"loesung":["Alpha","Beta"],"rueckmeldung":["a","b","c","d"],"grund":"Weil.","fehler":"Oft verwechselt."}]
$f
Viel Erfolg beim Lernen!

# Allgorithmus 1
${f}json
[{"thema":"bwl thema 0","stufe":1,"typ":"wahl","frage":"Welche der folgenden Antworten stimmt?","abruf":"Nenne den richtigen Begriff.","optionen":["Alpha","Beta","Gamma","Delta"],"loesung":"Alpha","grund":"Weil."},
 {"thema":"Ganz neu","stufe":2,"typ":"zahl","frage":"Wie viel kostet es?","einheit":"€","loesung":"12.5","toleranz":"0.1","grund":"Rechnung."},
 {"thema":"BWL Thema 2","stufe":1,"typ":"wahl","frage":"Welche zwei sind richtig?","optionen":["Alpha","Beta","Gamma","Delta"],"loesung":"Alpha · Gamma","grund":"Weil."}]
$f"""
        val preview=parseBundle(bundle,bank)
        check(preview.problems.isEmpty() && preview.exercises.size==4){preview.problems.joinToString()}
        val (multi,single,number,legacy)=preview.exercises
        check(multi.kind==Kind.MULTI && multi.right==setOf(0,1) && multi.optionFeedback==listOf("a","b","c","d"))
        check(multi.pitfall=="Oft verwechselt." && multi.module=="M01" && multi.skill=="skill-BWL Thema 1")
        check(single.topic=="BWL Thema 0" && single.recall=="Nenne den richtigen Begriff." && single.prompt.startsWith("Welche"))
        check(number.tolerance==0.1 && evaluate(number,"12,45").correct && !evaluate(number,"12,3").correct && number.subject=="Eigene Pakete")
        // Numbers are stored in plain digits, however large or round they are.
        for((given,kept) in listOf("12000000" to "12000000","15.0" to "15","0,50" to "0.5"))
            check(parseBundle(bundle.replace("\"12.5\"","\"$given\""),bank).exercises[2].solution==kept){given}
        check(legacy.kind==Kind.MULTI && legacy.right==setOf(0,2))
        // Feedback must name every option, and only choice tasks have options.
        check(parseBundle(bundle.replace("\"rueckmeldung\":[\"a\",\"b\",\"c\",\"d\"]","\"rueckmeldung\":[\"a\"]"),bank).problems.size==1)
        check(parseBundle(bundle.replace("\"loesung\":[\"Alpha\",\"Beta\"]","\"loesung\":[\"Alpha\"]"),bank).problems.size==1)
        check(runCatching { parseBundle("Nur Text ohne Block",bank) }.isFailure)
    }
}
