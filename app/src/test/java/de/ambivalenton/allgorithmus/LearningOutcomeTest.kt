package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Simulated learners on the shipped AP1 catalog. The learners forget by a half-life model (in the spirit of
 * Settles and Meeder, 2016), not by the FSRS formulas inside the app, so the planner is not graded by its own
 * assumptions. Every policy gets the same learners, days and number of questions. Feedback after each answer
 * counts as study, as it does in the app. The result is evidence from a model, not a study with people.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class LearningOutcomeTest {
    private enum class Policy(val label:String) { APP("Allgorithmus"), LEITNER("Leitner-Kasten"), RANDOM("Zufall"), NEW("nur Neues") }
    private class Outcome(val exam:Double,val covered:Double,val kept:Double,val pairs:Map<String,List<Pair<Double,Double>>>)

    /** Ground truth of one learner: prior knowledge per family, half-life once studied. */
    private class Learner(seed:Int,modules:Collection<String>) {
        private val rng=Random(seed)
        private val ability=modules.associateWith { gauss(rng)*.6 }
        private val half=HashMap<String,Double>()
        private val last=HashMap<String,Long>()
        fun difficulty(q:Exercise)=Random(q.family.hashCode()).let { .4*(q.level-2)+gauss(it)*.7 }
        private fun prior(q:Exercise)=1/(1+exp(-((ability[q.module] ?: 0.0)-difficulty(q)-1.5)))
        /** Chance that the content is actually known at [now], without guessing. */
        fun know(q:Exercise,now:Long):Double {
            val memory=half[q.family]?.let { 2.0.pow(-(now-last.getValue(q.family))/DAY.toDouble()/it) } ?: 0.0
            return 1-(1-prior(q))*(1-memory)
        }
        fun studied(family:String)=family in half
        fun answer(q:Exercise,now:Long,dice:Random):Boolean {
            val known=know(q,now).let { if(q.choice)it else it.pow(1.4) }
            val guess=when { !q.choice->0.0; q.kind==Kind.MULTI->1/6.0; q.kind==Kind.TRUTH->.5; else->.25 }
            val correct=dice.nextDouble()<guess+(1-guess)*known
            // Feedback follows every answer. A hard but successful retrieval strengthens memory the most.
            val before=half[q.family]
            val recall=before?.let { 2.0.pow(-(now-last.getValue(q.family))/DAY.toDouble()/it) } ?: 0.0
            half[q.family]=when {
                before==null->if(correct)2.0 else .8
                correct->min(365.0,before*(1.6+3.0*(1-recall)))
                else->max(.4,before*.45)
            }
            last[q.family]=now
            return correct
        }
        companion object {
            fun gauss(r:Random):Double { var s=0.0; repeat(12) { s+=r.nextDouble() }; return s-6 }
        }
    }

    private fun run(pool:List<Exercise>,policy:Policy,learner:Int,days:Int=30,perDay:Int=20,gap:Int=14,goals:Goals=Goals()):Outcome {
        val families=pool.groupBy { it.family }
        val modules=pool.map { it.module }.toSet()
        val person=Learner(500+learner,modules)
        val dice=Random(900+learner)
        val order=Random(77+learner)
        var mind=Mind(pool,emptyList())
        val pairs=mapOf("mix" to ArrayList<Pair<Double,Double>>(),"fsrs" to ArrayList(),"elo" to ArrayList(),"netz" to ArrayList(),"flat" to ArrayList())
        val box=HashMap<String,Int>()
        val due=HashMap<String,Long>()
        val fresh=families.keys.shuffled(order).toMutableList()
        var answers=0
        var hits=0.0
        for(day in 1..days) {
            var now=day*DAY+order.nextLong(8*3_600_000L,20*3_600_000L)
            val session:List<Exercise> = when(policy) {
                Policy.APP->mind.plan(pool,perDay,day*31+learner,now,goals=goals)
                Policy.RANDOM->families.keys.shuffled(order).take(perDay).map { families.getValue(it).random(order) }
                Policy.NEW->List(min(perDay,fresh.size)) { fresh.removeAt(0) }.map { families.getValue(it).random(order) }
                Policy.LEITNER->{
                    val ready=due.filter { it.value<=now }.keys.sortedBy { due[it] }.take(perDay)
                    (ready+List(min(perDay-ready.size,fresh.size)) { fresh.removeAt(0) }).map { families.getValue(it).random(order) }
                }
            }
            for(q in session) {
                now+=40_000
                val correct=person.answer(q,now,dice)
                val a=mind.record(q,Grade(if(correct)100 else 0),9000,!q.choice,false,"Quiz",now)
                if(answers>=100) {
                    pairs.getValue("mix")+=a.mix to a.outcome
                    pairs.getValue("fsrs")+=a.fsrs to a.outcome
                    pairs.getValue("elo")+=a.elo to a.outcome
                    pairs.getValue("netz")+=a.forecast to a.outcome
                    pairs.getValue("flat")+=hits/answers to a.outcome
                }
                answers++
                if(correct)hits++
                mind=mind.after(a)
                if(policy==Policy.LEITNER) {
                    // Five boxes with 1, 2, 4, 8 and 16 days. A mistake sends the card back to the first box.
                    val next=if(correct)min(5,(box[q.family] ?: 0)+1) else 1
                    box[q.family]=next
                    due[q.family]=now+(1L shl (next-1))*DAY
                }
            }
        }
        val exam=(days+gap)*DAY+9*3_600_000L
        val all=families.values.map { it.first() }
        val studied=all.filter { person.studied(it.family) }
        return Outcome(all.map { person.know(it,exam) }.average(),studied.size.toDouble()/all.size,
            studied.map { person.know(it,exam) }.average(),pairs)
    }

    @Test fun thePlannerLeavesMoreKnowledgeThanSimpleRules() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val pool=bank.filter { it.exam=="AP1" && !it.open }
        val learners=0 until 6
        val results=Policy.entries.associateWith { p->learners.map { run(pool,p,it) } }
        for((p,runs) in results) {
            println("Lernsimulation ${p.label}: Prüfungswissen ${"%.1f".format(runs.map { it.exam }.average()*100)} %"+
                " · geübt ${"%.0f".format(runs.map { it.covered }.average()*100)} % der Familien"+
                " · davon behalten ${"%.1f".format(runs.map { it.kept }.average()*100)} %")
        }
        val app=results.getValue(Policy.APP).flatMap { it.pairs.entries }.groupBy({ it.key },{ it.value }).mapValues { it.value.flatten() }
        val q=app.mapValues { (k,v)->quality(k,v) }
        for((k,m) in q)println("Prognose $k: n=${m.n} LogLoss ${"%.3f".format(m.logLoss)} · Brier ${"%.3f".format(m.brier)} · AUC ${"%.3f".format(m.auc)} · ECE ${"%.3f".format(m.ece)}")
        fun mean(p:Policy)=results.getValue(p).map { it.exam }.average()
        check(mean(Policy.APP)>mean(Policy.RANDOM) && mean(Policy.APP)>mean(Policy.NEW))
        check(q.getValue("mix").logLoss<q.getValue("flat").logLoss && q.getValue("mix").auc>q.getValue("flat").auc)
        // The legacy network stays a shadow: the mixer that steers the selection forecasts better.
        check(q.getValue("mix").logLoss<q.getValue("netz").logLoss && q.getValue("mix").ece<q.getValue("netz").ece)
    }

    /** Practice every day up to the exam: with the date entered, fading memories are pulled forward in the last weeks. */
    @Test fun anExamDateProtectsWhatWasLearned() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val pool=bank.filter { it.exam=="AP1" && !it.open }
        val learners=0 until 30
        val days=43
        fun mean(runs:List<Outcome>,f:(Outcome)->Double)=runs.map(f).average()*100
        val dated=learners.map { run(pool,Policy.APP,it,days,gap=1,goals=Goals(ap1=(days+1).toLong())) }
        val plain=learners.map { run(pool,Policy.APP,it,days,gap=1) }
        val leitner=learners.map { run(pool,Policy.LEITNER,it,days,gap=1) }
        for((label,runs) in listOf("mit Prüfungstermin" to dated,"ohne Termin" to plain,"Leitner-Kasten" to leitner))
            println("Lernsimulation bis zur Prüfung, $label: Prüfungswissen ${"%.1f".format(mean(runs){it.exam})} %"+
                " · geübt ${"%.0f".format(mean(runs){it.covered})} % · davon behalten ${"%.1f".format(mean(runs){it.kept})} %")
        check(mean(dated){it.exam}>=mean(plain){it.exam}-.3)
    }
}
