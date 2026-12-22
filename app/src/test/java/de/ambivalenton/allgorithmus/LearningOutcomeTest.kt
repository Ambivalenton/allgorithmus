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
 * Simulated learners on the shipped AP1 catalog. Nobody knows how a given person forgets, so three kinds sit the
 * exam: two by a half-life model (in the spirit of Settles and Meeder, 2016), one of them forgetting very fast, and
 * one by FSRS with a third of the average stability. The planner knows none of this. Every policy gets the same
 * learners, days and number of questions. Feedback after each answer counts as study, as it does in the app. The result is evidence from a model, not a study with people.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class LearningOutcomeTest {
    private enum class Policy(val label:String) { APP("Allgorithmus"), LEITNER("Leitner-Kasten"), RANDOM("Zufall"), NEW("nur Neues") }
    private class Outcome(val exam:Double,val covered:Double,val kept:Double,val pairs:Map<String,List<Pair<Double,Double>>>)

    private enum class Memory(val label:String,val strength:Double) {
        FAST("vergisst sehr schnell",1.0), STEADY("Halbwertszeit 16 Tage",8.0), FSRS("FSRS, ein Drittel des Durchschnitts",1/3.0)
    }
    /** Ground truth of one learner: prior knowledge per family, half-life or FSRS stability once studied. */
    private class Learner(seed:Int,modules:Collection<String>,private val memory:Memory) {
        private val fsrs=HashMap<String,Pair<Double,Double>>()
        private val rng=Random(seed)
        private val ability=modules.associateWith { gauss(rng)*.6 }
        private val half=HashMap<String,Double>()
        private val last=HashMap<String,Long>()
        fun difficulty(q:Exercise)=Random(q.family.hashCode()).let { .4*(q.level-2)+gauss(it)*.7 }
        private fun prior(q:Exercise)=1/(1+exp(-((ability[q.module] ?: 0.0)-difficulty(q)-1.5)))
        private fun recall(family:String,now:Long):Double {
            val h=half[family] ?: return 0.0
            val days=(now-last.getValue(family))/DAY.toDouble()
            return if(memory==Memory.FSRS)Fsrs.retrievability(days,fsrs.getValue(family).first*memory.strength) else 2.0.pow(-days/h)
        }
        /** Chance that the content is actually known at [now], without guessing. */
        fun know(q:Exercise,now:Long)=1-(1-prior(q))*(1-recall(q.family,now))
        fun studied(family:String)=family in half
        fun answer(q:Exercise,now:Long,dice:Random):Boolean {
            val known=know(q,now).let { if(q.choice)it else it.pow(1.4) }
            val guess=when { !q.choice->0.0; q.kind==Kind.MULTI->1/6.0; q.kind==Kind.TRUTH->.5; else->.25 }
            val correct=dice.nextDouble()<guess+(1-guess)*known
            // Feedback follows every answer. A hard but successful retrieval strengthens memory the most.
            val before=half[q.family]
            val recall=recall(q.family,now)
            val grade=if(correct)3 else 1
            fsrs[q.family]=fsrs[q.family]?.let { Fsrs.next(it.first,it.second,(now-last.getValue(q.family))/DAY.toDouble()/memory.strength,grade) } ?: Fsrs.first(grade)
            half[q.family]=when {
                before==null->(if(correct)2.0 else .8)*memory.strength
                correct->min(365.0,before*(1.6+3.0*(1-recall)))
                else->max(.4*memory.strength,before*.45)
            }
            last[q.family]=now
            return correct
        }
        companion object {
            fun gauss(r:Random):Double { var s=0.0; repeat(12) { s+=r.nextDouble() }; return s-6 }
        }
    }

    /** A second group of learners. The shares in the planner were chosen with another one. */
    private val group=40_000
    private fun run(pool:List<Exercise>,policy:Policy,memory:Memory,learner:Int,days:Int=30,perDay:Int=20,gap:Int=14,goals:Goals=Goals()):Outcome {
        val families=pool.groupBy { it.family }
        val modules=pool.map { it.module }.toSet()
        val person=Learner(group+500+learner,modules,memory)
        val dice=Random(group+900+learner)
        val order=Random(group+77+learner)
        var mind=Mind(pool,emptyList())
        val pairs=mapOf("mix" to ArrayList<Pair<Double,Double>>(),"fsrs" to ArrayList(),"elo" to ArrayList(),"flat" to ArrayList())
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
        // The exam asks no plain glossary terms, so practice spent on them brings nothing here.
        val all=families.values.map { it.first() }.filter { !it.lookup }
        val studied=all.filter { person.studied(it.family) }
        return Outcome(all.map { person.know(it,exam) }.average(),studied.size.toDouble()/all.size,
            studied.map { person.know(it,exam) }.average(),pairs)
    }

    private fun pool()=bundled(RuntimeEnvironment.getApplication()).filter { it.exam=="AP1" && !it.open }
    private fun report(title:String,runs:List<Outcome>)=println("Lernsimulation $title: Prüfungswissen ${"%.1f".format(runs.map { it.exam }.average()*100)} %"+
        " · geübt ${"%.0f".format(runs.map { it.covered }.average()*100)} % der Familien · davon behalten ${"%.1f".format(runs.map { it.kept }.average()*100)} %")
    private fun List<Outcome>.mean()=map { it.exam }.average()

    /** Thirty days of practice and an exam two weeks later, without a date in the app. */
    @Test fun thePlannerLeavesMoreKnowledgeThanSimpleRules() {
        val pool=pool()
        if(pool.isEmpty())return
        val means=Memory.entries.map { memory->
            val results=Policy.entries.toList().parallelStream().map { p->p to (0 until 6).map { run(pool,p,memory,it) } }.toList().toMap()
            for((p,runs) in results)report("30 Tage, ${memory.label}, ${p.label}",runs)
            val q=results.getValue(Policy.APP).flatMap { it.pairs.entries }.groupBy({ it.key },{ it.value }).mapValues { quality(it.key,it.value.flatten()) }
            for((k,m) in q)println("Prognose ${memory.label}, $k: n=${m.n} LogLoss ${"%.3f".format(m.logLoss)} · Brier ${"%.3f".format(m.brier)} · AUC ${"%.3f".format(m.auc)} · ECE ${"%.3f".format(m.ece)}")
            check(q.getValue("mix").logLoss<q.getValue("flat").logLoss && q.getValue("mix").auc>q.getValue("flat").auc)
            results.mapValues { it.value.mean() }
        }
        // A single kind of learner can suit a simple rule. Over all kinds the planner is ahead of the rules that repeat.
        for(p in listOf(Policy.LEITNER,Policy.RANDOM))check(means.sumOf { it.getValue(Policy.APP) }>means.sumOf { it.getValue(p) }) { "$p $means" }
        // Never repeating anything only pays off for someone who hardly forgets within the month.
        for((memory,row) in Memory.entries.zip(means))if(memory!=Memory.FSRS)check(row.getValue(Policy.APP)>row.getValue(Policy.NEW)) { "$memory $row" }
    }

    /** Practice every day up to the exam: with the date entered, the last days count for exam day alone. */
    @Test fun anExamDateRaisesTheScore() {
        val pool=pool()
        if(pool.isEmpty())return
        for(days in listOf(43,90)) {
            var gained=0.0
            for(memory in Memory.entries) {
                val goals=Goals(ap1=(days+1).toLong())
                val (dated,plain,leitner)=listOf(Policy.APP to goals,Policy.APP to Goals(),Policy.LEITNER to Goals()).parallelStream()
                    .map { (p,g)->(0 until 8).map { run(pool,p,memory,it,days,gap=1,goals=g) } }.toList()
                for((label,runs) in listOf("mit Prüfungstermin" to dated,"ohne Termin" to plain,"Leitner-Kasten" to leitner))
                    report("$days Tage bis zur Prüfung, ${memory.label}, $label",runs)
                check(dated.mean()>=plain.mean()-.02 && dated.mean()>=leitner.mean()-.01) { "$days $memory" }
                gained+=dated.mean()-plain.mean()
            }
            check(gained>0)
        }
    }
}
