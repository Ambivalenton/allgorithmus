package de.ambivalenton.allgorithmus

import org.junit.Test

class EngineTest {
    private val q=Exercise("A","BWL","Bilanzen","C05",10,"AP2","EK","EK","berechnen",2,
        Kind.NUMBER,"Differenz","1234.5","Rechnung",unit="€")
    @Test fun gradeAndPersonalize() {
        check(evaluate(q,"1.234,50 €").correct && !evaluate(q,"12xx34,50").correct)
        val now=100L*DAY
        val bank=List(16) {q.copy(id="$it",family="$it",skill="$it")}
        val fresh=Mind(bank,emptyList())
        val attempts=bank.take(13).mapIndexed { i,row->fresh.record(row,Grade(0),10000,true,false,"Quiz",now-(13-i)*DAY) }
        val model=Mind(bank,attempts)
        check(model.gaps.any {it.label=="Bilanzen"})
        val member=bank.last()
        val p=model.predict(member,now)
        check(p.evidence==13 && p.probability<fresh.predict(member,now).probability)
        check(p==Mind(bank,attempts).predict(member,now))
        val deck=model.plan(bank,10,23,now)
        check(deck.size==10 && deck.distinct().size==10 && deck.any { it.id !in model.last })
        check(model.record(q,Grade(0),1000,false,false,"Quiz",now).due==now+600000)
        val copy=model.promptFor()
        check("Bilanzen" in copy && copy==model.promptFor())
    }
    @Test fun incrementalMatchesReplayAndIgnoresRapidRepeats() {
        val bank=List(31) {q.copy(id="u$it",family="g$it",skill="s$it")}
        var brain=Mind(bank,emptyList())
        val a=brain.record(q,Grade(100),9000,true,false,"Probe",0L)
        val repeated=Mind(listOf(q),listOf(a)).record(q,Grade(100),5000,true,false,"Probe",10000L)
        check(repeated.retry && repeated.due==a.due)
        val learned=Mind(listOf(q),listOf(a))
        check(learned.predict(q,DAY).probability>learned.predict(q,20*DAY).probability)
        repeat(675) { i->
            val row=bank[i%bank.size]
            val now=i*600001L
            val before=brain
            val attempt=brain.record(row,Grade(if(i%4==0)0 else 100),4000+i.toLong(),true,false,"Quiz",now)
            brain=before.after(attempt)
            check(before.history.size==i)
            if(i in listOf(1,63,511,512,513,640,674)) {
                val cold=Mind(bank,brain.history)
                check(cold.predict(row,now)==brain.predict(row,now))
                check(cold.plan(bank,12,74,now)==brain.plan(bank,12,74,now))
            }
        }
        check(brain.plan(List(55){q.copy(id="v$it")},50,123,DAY).distinct().size==50)
    }
    @Test fun daysBoundariesAndTimeChanges() {
        check(streak(emptySet(),100)==Streak(0,0,false))
        val days=setOf(94L,95L,96L,99L,100L)
        check(streak(days,100)==Streak(2,3,true))
        check(streak(days,101)==Streak(2,3,false))
        check(streak(days,102)==Streak(0,3,false))
        check(streak(days+101L+102L,102)==Streak(4,4,true))
        val zone=java.time.ZoneId.of("Europe/Berlin")
        val winter=java.time.ZonedDateTime.of(2026,3,28,18,0,0,0,zone)
        val summer=java.time.ZonedDateTime.of(2026,10,24,18,0,0,0,zone)
        for(now in listOf(winter,summer)) {
            val trigger=nextTime(now,18*60)
            check(trigger.hour==18 && trigger.dayOfMonth==now.dayOfMonth+1)
            check(nextTime(now,18*60+1)==now.plusMinutes(1))
        }
        check(nextTime(winter,150).hour==3)
    }
    @Test fun examDatesPullFadingMemoriesForward() {
        val t=Trace(20.0,5.0,0L,20*DAY,2,0,3)
        check(Brain.examUrgency(t,10*DAY,null)==0.0)
        check(Brain.examUrgency(t,10*DAY,80*DAY)==0.0)
        check(Brain.examUrgency(t,10*DAY,18*DAY)==0.0)
        check(Brain.examUrgency(t,1*DAY,8*DAY)==0.0)
        val urgent=Brain.examUrgency(t,10*DAY,17*DAY)
        // Any due review has an urgency of at least .15, so a memory pulled forward never displaces it.
        check(urgent>0 && urgent<.15){"$urgent"}
        check(Brain.examUrgency(Trace(900.0,5.0,0L,900*DAY,6,0,3),10*DAY,17*DAY)==0.0)
        // Through the planner: a memory that is not due yet is pulled forward only with an exam ahead.
        val bank=listOf(q.copy(id="a",family="a",skill="a",exam="AP1"),q.copy(id="b",family="b",skill="b",exam="AP1"))
        val log=listOf(0L,3*DAY,12*DAY).map { at->Attempt("a",at,100,9000,true,false,.5,0,"Quiz",grade=3) }
        val mind=Mind(bank,log)
        val trace=mind.brain.trace("a")!!
        val now=trace.due-6*DAY
        check(now-trace.last>2*DAY){"${trace.due/DAY.toDouble()}"}
        check(mind.brain.plan(bank,1,7,now,reviewShare=1.0).single().id=="b")
        check(mind.brain.plan(bank,1,7,now,reviewShare=1.0,exam={now+7*DAY}).single().id=="a")
        check(mind.brain.plan(bank,1,7,now,reviewShare=1.0,exam={now+20*DAY}).single().id=="b")
        check(Goals(ap1=30,ap2=90).examDay(bank[0],20)==30L && Goals(ap1=10,ap2=90).examDay(bank[0],20)==null)
        check(Goals(ap1=10,ap2=90).examDay(q,20)==90L)
    }
    @Test fun newMaterialIsInterleavedAcrossTopics() {
        val pool=List(30){ i->q.copy(id="n$i",family="n$i",skill="n$i",topic="T${i/10}",subject="F${i/10}") }
        // Scores favour topic T0 slightly. Blocking would pick T0 ten times.
        val ranked=pool.map { it to (if(it.topic=="T0")1.0 else .8)-it.id.drop(1).toInt()*.001 }.sortedByDescending { it.second }
        val chosen=Brain.interleaved(ranked,6)
        check(chosen.map { it.topic }.toSet()==setOf("T0","T1","T2") && chosen.count { it.topic=="T0" }<=3)
        check(Brain.interleaved(ranked,40).size==30)
    }
}
