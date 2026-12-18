package de.ambivalenton.allgorithmus

import org.junit.Test
import kotlin.math.*
import kotlin.random.Random

class MemoryTest {
    private val base=Exercise("A","IT-Arbeitsplatz","Hardware","A01",2,"AP1","s","f","test",1,Kind.TERM,
        "Der ___","Arbeitsspeicher","RAM",aliases=listOf("Arbeitsspeicher"),tags=listOf("IT-Arbeitsplatz"))

    /** Reference values from py-fsrs 6.3.4 (default FSRS-6 parameters, no learning steps, no fuzz). */
    @Test fun fsrsMatchesTheReferenceImplementation() {
        val cases=mapOf(
            listOf(0 to 3,3 to 3,8 to 3,20 to 3,60 to 1,61 to 3,70 to 4) to listOf(
                2.3065 to 2.118104,13.826904 to 2.111214,32.946554 to 2.104331,72.643727 to 2.097455,
                3.304653 to 7.387716,5.324233 to 7.375556,26.275191 to 6.483818),
            listOf(0 to 1,0 to 3,1 to 2,5 to 3,5 to 3,30 to 4) to listOf(
                0.212 to 6.4133,0.246689 to 6.402115,1.314047 to 7.596785,5.901561 to 7.584416,
                5.901561 to 7.57206,41.573361 to 6.745984),
            listOf(0 to 4,15 to 3,16 to 1,40 to 2) to listOf(
                8.2956 to 1.0,54.860918 to 1.0,2.800778 to 7.02699,12.397701 to 8.011606))
        for((reviews,expected) in cases) {
            var state:Pair<Double,Double>?=null
            var day=0
            for((i,review) in reviews.withIndex()) {
                val (at,grade)=review
                state=if(state==null)Fsrs.first(grade) else Fsrs.next(state.first,state.second,(at-day).toDouble(),grade)
                day=at
                check(abs(state.first-expected[i].first)<1e-4 && abs(state.second-expected[i].second)<1e-4) {
                    "$reviews step $i: $state != ${expected[i]}"
                }
            }
        }
        check(abs(Fsrs.interval(10.0)-10.0)<1e-9)
        check(abs(Fsrs.retrievability(5.0,10.0)-0.9403442888929227)<1e-12)
        check(abs(Fsrs.interval(121.01552)-121.01551)<1e-4)
    }

    @Test fun ratingsKeepGuessesAndHelpModest() {
        check(rating(0,false,true,3,false)==1)
        check(rating(100,true,true,3,false)==2)
        check(rating(100,false,false,1,false)==2)
        check(rating(100,false,false,3,false)==3)
        check(rating(100,false,true,3,false)==4)
        check(rating(100,false,true,0,false)==3)
        // Without a stated certainty the response time decides: fluent typing is easy, a long struggle is hard.
        check(rating(100,false,true,0,false,8_000,30)==4 && rating(100,false,false,0,false,8_000,30)==3)
        check(rating(100,false,true,0,false,60_000,30)==2 && rating(100,false,true,0,false,20_000,30)==3)
        check(rating(100,false,true,2,false,8_000,30)==3 && rating(0,false,true,0,false,3_000,30)==1)
        check(rating(67,false,true,0,true)==2 && rating(30,false,true,0,true)==1)
        check(Certainty.entries.map { it.points(true) }==listOf(1,2,3))
        check(Certainty.entries.map { it.points(false) }==listOf(0,-2,-6))
        // Expected CBM score is maximised by the level that matches the true probability.
        for(p in listOf(.5,.75,.9)) {
            val best=Certainty.entries.maxBy { p*it.right+(1-p)*it.wrong }
            check(best==when { p<.67->Certainty.UNSURE; p<.8->Certainty.LIKELY; else->Certainty.SURE })
        }
    }

    @Test fun incrementalBrainEqualsReplayAndSchedulesWithFsrs() {
        val bank=List(40){ i->base.copy(id="q$i",family="f${i/2}",skill="k${i%7}",module="M${i%4}",level=1+i%3) }
        val rng=Random(5)
        var mind=Mind(bank,emptyList())
        var now=0L
        repeat(300) { i->
            now+=rng.nextLong(60_000,2*DAY)
            val q=bank[rng.nextInt(bank.size)]
            val g=Grade(if(rng.nextDouble()<.7)100 else 0)
            val a=mind.record(q,g,9000,rng.nextBoolean(),i%17==0,"Quiz",now,1+i%3)
            check(a.mix in 0.0..1.0 && a.elo in 0.0..1.0 && a.grade in 1..4)
            mind=mind.after(a)
            if(i%50==49) {
                val cold=Mind(bank,mind.history)
                for(x in bank)check(cold.brain.forecast(x,now,true)==mind.brain.forecast(x,now,true))
                check(cold.plan(bank,10,i,now)==mind.plan(bank,10,i,now))
            }
        }
        val fresh=Mind(bank,emptyList())
        val miss=fresh.record(bank[0],Grade(0),1000,true,false,"Quiz",0L,2)
        check(miss.due==600_000L && miss.grade==1)
        val hit=fresh.record(bank[0],Grade(100),1000,true,false,"Quiz",0L,2)
        check(hit.grade==3 && hit.due==(Fsrs.interval(Fsrs.w[2])*DAY).toLong())
        // Families share one memory: a variant inherits the reviewed concept.
        val learned=fresh.after(hit)
        check(learned.brain.trace("f0")!!.reviews==1 && learned.brain.forecast(bank[1],DAY,true).fsrs>.9)
    }

    @Test fun planPrefersDueMemoriesAndKeepsFamiliesApart() {
        val bank=List(120){ i->base.copy(id="q$i",family="f$i",skill="k${i%9}",module="M${i%5}",topic="T${i%11}") }
        var mind=Mind(bank,emptyList())
        for(i in 0 until 30)mind=mind.after(mind.record(bank[i],Grade(100),5000,true,false,"Quiz",i*1000L,2))
        val now=40*DAY
        val plan=mind.plan(bank,12,3,now)
        check(plan.size==12 && plan.distinctBy { it.family }.size==12)
        val due=plan.count { mind.brain.trace(it.family)!=null }
        // Due memories come first; at least every tenth card stays new.
        check(due in 9..11) { "due=$due" }
        check(plan.zipWithNext().none { (a,b)->a.family==b.family })
        val early=mind.plan(bank,12,3,2000L*30)
        check(early.count { mind.brain.trace(it.family)!=null }==0)
        // More requested than families: variants fill the remainder without duplicates.
        val tiny=List(6){ i->base.copy(id="t$i",family="g${i%2}") }
        check(Mind(tiny,emptyList()).plan(tiny,6,1,0L).map { it.id }.toSet().size==6)
    }

    @Test fun examDatesShiftTheWeight() {
        val goals=Goals(ap1=100,ap2=400)
        val ap1=base
        val ap2=base.copy(exam="AP2",tags=listOf("Digitales Geschäftsmodell"))
        check(goals.weight(ap1,90)>2.4 && goals.weight(ap2,90)<.5)
        check(goals.weight(ap1,200)<.6 && goals.weight(ap2,200)>1)
        check(Goals().weight(ap2,10)==1.0)
        check(goals.next(500)==null)
    }

    @Test fun forecastQualityMetrics() {
        val perfect=quality("x",listOf(.9 to 1.0,.8 to 1.0,.2 to 0.0,.1 to 0.0))
        check(perfect.auc==1.0 && perfect.n==4 && perfect.logLoss<.2)
        val tied=quality("x",List(10){ .5 to (it%2).toDouble() })
        check(tied.auc==.5 && abs(tied.ece)<1e-12 && abs(tied.brier-.25)<1e-12)
        check(quality("x",emptyList()).n==0)
        check(quality("x",listOf(-1.0 to 1.0)).n==0)
    }

    /**
     * Synthetic learners with item difficulty, topic ability and forgetting. The new mixer must
     * beat a constant forecast and the legacy network on future answers it has not seen.
     */
    @Test fun mixerOutperformsLegacyNetworkOnSyntheticLearners() {
        val bank=List(260){ i->base.copy(id="q$i",family="f${i/2}",skill="k${i%23}",module="M${i%8}",
            topic="T${i%8}",level=1+i%3,kind=if(i%3==0)Kind.SINGLE else Kind.TERM,
            options=if(i%3==0)listOf("a","b","c","d") else emptyList(),right=if(i%3==0)setOf(0) else emptySet()) }
        val mixed=ArrayList<Pair<Double,Double>>()
        val legacy=ArrayList<Pair<Double,Double>>()
        val flat=ArrayList<Pair<Double,Double>>()
        repeat(5) { learner->
            val rng=Random(100+learner)
            val ability=DoubleArray(8){ rng.nextDouble(-1.2,1.4) }
            val hardness=DoubleArray(130){ rng.nextDouble(-1.5,1.5) }
            val strength=HashMap<String,Double>()
            val seen=HashMap<String,Long>()
            var mind=Mind(bank,emptyList())
            var now=0L
            var hits=0.0
            repeat(900) { step->
                now+=rng.nextLong(20*60_000L,DAY/2)
                val q=mind.plan(bank,1,step*31+learner,now).first()
                val family=q.family
                val f=family.drop(1).toInt()
                val written=!q.choice
                val base=1/(1+exp(-(ability[q.module.drop(1).toInt()]-hardness[f]+(if(q.choice)1.0 else 0.0))))
                val memory=seen[family]?.let { 0.9.pow((now-it)/DAY.toDouble()/(strength[family] ?: 1.0)) } ?: 0.0
                val p=1-(1-base)*(1-.85*memory)
                val correct=rng.nextDouble()<p
                val a=mind.record(q,Grade(if(correct)100 else 0),8000,written,false,"Sim",now,2)
                if(step>=150) {
                    mixed+=a.mix to a.outcome
                    legacy+=a.forecast to a.outcome
                    flat+=hits/step to a.outcome
                }
                if(correct)hits++
                seen[family]=now
                strength[family]=(strength[family] ?: 1.0)*(if(correct)2.2 else .6)
                mind=mind.after(a)
            }
        }
        val m=quality("mix",mixed)
        val l=quality("net",legacy)
        val c=quality("flat",flat)
        println("Synthetic forecast quality: mix ${m.logLoss} / AUC ${m.auc}, legacy ${l.logLoss} / AUC ${l.auc}, flat ${c.logLoss}")
        check(m.logLoss<c.logLoss && m.logLoss<l.logLoss){"log loss"}
        // Most answers are reviews near their due date, so outcomes are similar and AUC stays moderate.
        check(m.auc>.6 && m.auc>l.auc && m.ece<l.ece){"AUC ${m.auc} / ECE ${m.ece} vs ${l.ece}"}
    }
}
