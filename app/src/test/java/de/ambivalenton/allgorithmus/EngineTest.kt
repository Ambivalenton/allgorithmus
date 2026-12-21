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
        // Thirteen mistakes in the same topic lower the forecast for a task never seen.
        val p=model.forecast(member,now)
        check(p.mix<fresh.forecast(member,now).mix && p==Mind(bank,attempts).forecast(member,now))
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
        check(learned.forecast(q,DAY).mix>learned.forecast(q,20*DAY).mix)
        repeat(675) { i->
            val row=bank[i%bank.size]
            val now=i*600001L
            val before=brain
            val attempt=brain.record(row,Grade(if(i%4==0)0 else 100),4000+i.toLong(),true,false,"Quiz",now)
            brain=before.after(attempt)
            check(before.history.size==i)
            if(i in listOf(1,63,511,512,513,640,674)) {
                val cold=Mind(bank,brain.history)
                check(cold.forecast(row,now)==brain.forecast(row,now))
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
    @Test fun theLastDaysCountForExamDayAlone() {
        val bank=List(12){ i->q.copy(id="m$i",family="m$i",skill="m$i",topic="T$i",exam="AP1") }
        // m0 is solid, m1 was learned two days ago and will fade before the exam, the rest is new.
        val log=listOf(0L,3*DAY,20*DAY).map { at->Attempt("m0",at,100,9000,true,false,0,"Quiz",grade=3) }+
            Attempt("m1",28*DAY,100,9000,true,false,0,"Quiz",grade=3)
        val mind=Mind(bank,log)
        val now=30*DAY
        val exam=now+9*DAY
        check(mind.brain.trace("m0")!!.due>now && mind.brain.trace("m1")!!.due>now)
        fun gain(i:Int)=mind.brain.gain(bank[i],now,exam)
        check(gain(5)>gain(1) && gain(1)>gain(0) && gain(0)>=0)
        // Without a date nothing is due, so every place goes to new material. With one, m1 competes and m0 comes last.
        check(mind.brain.plan(bank,10,7,now).none { it.id=="m0" || it.id=="m1" })
        val dated=mind.brain.plan(bank,11,7,now,exam={exam}).map { it.id }
        check("m1" in dated && "m0" !in dated){"$dated"}
        // A task answered minutes ago rests, however much another look would add.
        check(mind.brain.plan(bank,10,7,28*DAY+60_000,exam={exam}).none { it.id=="m1" })
        check(Goals(ap1=30,ap2=90).examDay(bank[0],20)==30L && Goals(ap1=10,ap2=90).examDay(bank[0],20)==null)
        check(Goals(ap1=10,ap2=90).examDay(q,20)==90L)
    }
    @Test fun theModelLearnsHowLongThisPersonKeepsThings() {
        val bank=List(60){ i->q.copy(id="h$i",family="h$i",skill="h$i") }
        fun after(correct:(Int)->Boolean)=Mind(bank,bank.flatMapIndexed { i,row->listOf(
            Attempt(row.id,i*60_000L,100,9000,true,false,0,"Quiz",grade=3),
            Attempt(row.id,8*DAY+i*60_000L,if(correct(i))100 else 0,9000,true,false,0,"Quiz",grade=if(correct(i))3 else 1)) }
            .sortedBy { it.at }).brain
        val steady=after { true }
        val quick=after { it%3==0 }
        check(Brain().hold==1.0 && steady.hold>1.5 && quick.hold<.5){"${steady.hold} ${quick.hold}"}
        // Whoever forgets faster sees the same memory again sooner.
        check(steady.trace("h0")!!.let { it.due-it.last }>quick.trace("h0")!!.let { it.due-it.last }*2)
        check(steady.holdEvidence==60)
    }
    @Test fun mixedUpConceptsReturnInTheQuickRound() {
        val names=listOf("RAM","Cache","SSD","HDD")
        val terms=names.mapIndexed { i,name->q.copy(id="A01-G0$i",module="A01",topic="Rechner",family="A01.$i",skill="A01.$i",kind=Kind.SINGLE,
            solution=name,options=names,right=setOf(i),criteria=listOf(listOf(name)),unit="") }
        val bank=terms+List(30){ q.copy(id="z$it",family="z$it",skill="z$it",topic="Z$it") }
        val fresh=Mind(bank,emptyList())
        check(fresh.mixup(terms[0],setOf(1))=="A01.1" && fresh.mixup(terms[0],setOf(0)).isEmpty())
        val slip=fresh.after(fresh.record(terms[0],Grade(0),4000,false,false,"Quiz",DAY,mixup=fresh.mixup(terms[0],setOf(1))))
        check(slip.mixups==listOf("A01.1"))
        val round=slip.quick(bank,7,3,2*DAY).associate { it.first.family to it.second }
        check(round["A01.0"]==Motive.SLIP && round["A01.1"]==Motive.MIXUP)
        val settled=slip.after(slip.record(terms[1],Grade(100),4000,false,false,"Quiz",2*DAY))
        check(settled.mixups.isEmpty())
    }
    @Test fun numberSetsKeepOneHistory() {
        val sets=q.copy(id="R1",prompt="2 × 3 = ?",solution="6",why="2 × 3 = 6",takes=listOf(Take("4 × 5 = ?","20","4 × 5 = 20"),Take("7 × 8 = ?","56","7 × 8 = 56")))
        val mind=Mind(listOf(sets),emptyList())
        check(mind.byId.getValue("R1#0").solution=="6" && mind.byId.getValue("R1#2").solution=="56" && mind.byId["R1#4"]!!.solution=="20")
        check("R1#1" in mind.byId && "R2#1" !in mind.byId && mind.byId["x#y"]==null)
        val row=sets.take(1)
        check(evaluate(row,"20").correct && !evaluate(row,"6").correct && row.family==sets.family)
        val after=mind.after(mind.record(row,Grade(100),5000,true,false,"Quiz",DAY))
        check(after.last.keys==setOf("R1") && after.brain.lastSeen("R1")==DAY)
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
