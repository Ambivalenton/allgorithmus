package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

/** Many questions ask for one term. The learner sees the terms, and no round asks for the same answer twice. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class BundleTest {
    private val mind by lazy { Mind(bundled(RuntimeEnvironment.getApplication()),emptyList()) }
    private fun List<Exercise>.unique()=flatMap { it.answers }.let { it.size==it.toSet().size }

    @Test fun everyTaskBelongsToATermOfTheGlossary() {
        val terms=mind.bank.filter { "-G" in it.id }
        check(mind.bank.bundles()==terms.size)
        check(mind.bank.bundles()<mind.bank.size/2)
        check(mind.bank.all { it.terms.isNotEmpty() })
        // The memory on the results page counts the same terms.
        check(mind.mastery(DAY).values.sumOf { it.terms }==terms.size)
    }
    @Test fun aSecondQuestionIsAVariantOfTheFirst() {
        val byId=mind.bank.associateBy { it.id }
        val variants=mind.bank.filter { "-V" in it.id }
        check(variants.isNotEmpty())
        for(q in variants) {
            val first=byId.getValue(q.id.replace("-V","-G"))
            check(q.prompt!=first.prompt && q.solution==first.solution && q.options.toSet()==first.options.toSet()) { q.id }
            // One unit of learning: shared history, shared term, and just as absent from the exam rehearsal.
            check(q.family==first.family && q.bundle==first.bundle && q.lookup && first.lookup) { q.id }
        }
    }
    @Test fun noRoundAsksForAnAnswerTwice() {
        val free=mind.bank.filter { it.dossier==null }
        val pools=listOf(free,free.filter { it.module=="C02" },free.filter { it.module=="B06" },free.filter { it.module=="C02" && it.kind==Kind.MULTI })+
            Kind.entries.filter { it!=Kind.RUSH }.map { kind->free.filter { it.kind==kind && it.exam=="AP1" } }
        for(pool in pools)for(count in listOf(5,20,50))repeat(4) { seed->
            val deck=Dealer(pool)
            val shuffled=deck.deal(count,Random(seed))
            val planned=deck.deal(count,Random(seed)) { rows,n->mind.plan(rows,n,seed,DAY,course=true) }
            for(round in listOf(shuffled,planned)) {
                check(round.unique()) { "$count "+round.map { it.id } }
                // The start key names this length before the round is dealt.
                check(round.size==minOf(count,deck.size)) { "${round.size} statt $count von ${deck.size}" }
            }
        }
    }
    @Test fun quickRoundsAndRehearsalsAskOnceToo() {
        var learner=mind
        repeat(6) { seed->
            val round=learner.quick(learner.bank.filter { it.dossier==null },7,seed,(seed+1)*DAY).map { it.first }
            check(round.size==7 && round.unique()) { round.map { it.id } }
            for((i,q) in round.withIndex())learner=learner.after(learner.record(q,Grade(if(i%3==0)0 else 100),9000,false,false,"Quiz",(seed+1)*DAY+i*20_000))
        }
        for(area in Rehearsal.entries)repeat(4) { seed-> check(mind.paper(area,seed).filter { it.dossier==null }.unique()) { area } }
    }
    @Test fun ownQuestionsAreBundledByTheirAnswer() {
        fun own(id:String,solution:String,kind:Kind=Kind.TERM)=Exercise("local-$id","Netzwerke","Router","KI",3,"AP1","r","local-$id","ergänzen",1,kind,
            "Frage $id",solution,"",aliases=listOf(solution))
        val pool=listOf(own("a","Router"),own("b","router "),own("c","Switch"),own("d","4",Kind.NUMBER),own("e","4",Kind.NUMBER))
        check(pool.bundles()==4)
        check(Dealer(pool).deal(10,Random(1)).size==4)
    }
}
