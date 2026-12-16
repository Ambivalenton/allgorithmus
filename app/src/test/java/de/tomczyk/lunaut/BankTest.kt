package de.tomczyk.lunaut

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class BankTest {
    @Test fun allAnswersAndBossDecks() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val wrong=mutableListOf<String>()
        val mind=Mind(bank,emptyList())
        for(q in bank) {
            if(q.choice) {
                check(evaluate(q,"",q.right).correct)
                check(!evaluate(q,"",q.options.indices.toSet()-q.right).correct)
            }
            val answer=if(q.kind==Kind.NUMBER)q.solution.replace('.',',') else q.solution
            if(!evaluate(q,answer).correct)wrong+=q.id
        }
        check(wrong.isEmpty()){wrong.joinToString()}
        for(i in 0..29) {
            val f=Flight(4,Pilot.BIT,sector=40,boss=i)
            val deck=f.deck(mind,10L)
            check(deck.size==f.count && deck.all { it.module==rivals[i].module && !it.open })
        }
    }
    @Test fun importPreviewDuplicatesMistakesAndResume() {
        val fresh=Mind(emptyList(),emptyList())
        val sample=fresh.promptFor().substringAfter("eigene passende Fälle.\n")
        val pack=parseBundle(sample,emptyList())
        val example=java.io.File("../docs/beispiel.md").readText()
        check(parseBundle(example,emptyList()).exercises.size==4)
        check(pack.exercises.size==4){pack.problems.joinToString()}
        check(parseBundle(sample,pack.exercises).duplicates==4)
        val malformed=parseBundle(sample.replace("\"15\"","\"xyz\""),emptyList())
        check(malformed.problems.size==1)
        check(runCatching {parseBundle("X"+sample,emptyList())}.isFailure)
        check(runCatching {parseBundle("a".repeat(524289),emptyList())}.isFailure)
        val f=Flight(-8,Pilot.BIT,score=123.toBigInteger().pow(28),trail=mapOf(0 to 1,1 to -1)).enter(2)
        val r=Round(listOf("q1","q2"),867,true,setOf(1),listOf(10,11),listOf(100),6152,true,
            steps=listOf("Serie" to f.score))
        val state=Save(f,r,f.score,setOf("q2"),calm=true)
        check(decode(state.json())==state)
    }
}
