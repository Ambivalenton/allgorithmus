package de.tomczyk.quiz

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SurfRulesTest {
    private val pool=List(96) { i ->
        val f=formatsForRide.elementAt(i%4)
        val options=if(f==Format.SINGLE || f==Format.MULTI) listOf(Option("A",true),Option("B",false)) else emptyList()
        Card("$i",1,"Fach ${i%7}","B","S",f,1+i%5,"X".repeat(10+i),
            if(i%8==2)"Fachwort" else "Ja",options=options)
    }
    private val state=LearningState(cards=pool)
    private fun answer(i: Int)=Attempt("$i","$i",0,100,-1,"",emptyList(),0,"test")

    @Test fun uniqueInventory() {
        assertEquals(20,Pilot.entries.map { it.title }.distinct().size)
        assertEquals(25,Boss.entries.map { it.pattern }.distinct().size)
        assertEquals(108,Power.entries.map { it.title }.distinct().size)
        assertEquals(108,Power.entries.map { it.symbol }.distinct().size)
        assertEquals(108,Power.entries.map { it.rule }.distinct().size)
        assertEquals(25,Boss.entries.map { it.mastery }.distinct().size)
        val signatures=Mastery.entries.map { objective ->
            (0..4095).filter { objective.meets(it) }.also {
                assertTrue(4095 in it && 0 !in it)
            }
        }
        assertEquals(25,signatures.distinct().size)
        for(g in Family.entries) assertEquals(12,Power.entries.count {it.family==g})
    }
    @Test fun availableAndReplayable() {
        val seen=mutableSetOf<Power>()
        repeat(650) { seed ->
            val boss=Boss.entries[seed%25]
            val cards=course(state,1,null,Random(seed),boss)
            assertEquals(12,cards.distinctBy { it.id }.size)
            assertEquals(boss.finale,cards.takeLast(3).map { it.format })
            var picks=emptyList<Power>()
            for(i in 3..9 step 3) {
                val r=Ride("$seed",cards,i,picks,List(i,::answer),0,boss=boss)
                assertEquals(Phase.DRAFT,r.phase)
                val first=r.nextChoices
                assertEquals(first,r.copy().nextChoices)
                val more=r.copy(redrawAt=i).nextChoices
                val both=first+more
                assertEquals(6,both.distinct().size)
                assertTrue(both.none { it in picks })
                assertTrue(both.all { (it.family==Family.CROWN)==(i==9) })
                seen.addAll(both)
                picks=picks+first.first()
            }
        }
        assertEquals("Unreachable powers",emptySet<Power>(),Power.entries.toSet()-seen)
    }
    @Test fun fallbackWithOneTypeAndNoAnswers() {
        val s=LearningState(cards=pool.take(12).map {it.copy(format=Format.SINGLE)})
        for(boss in Boss.entries) {
            val deck=course(s,1,null,Random(9),boss)
            val r=Ride("id",deck,9,listOf(Power.CREST,Power.CURRENT),List(9) {answer(it).copy(score=0)},0,boss=boss)
            assertEquals(3,r.nextChoices.size)
            assertEquals(3,r.copy(redrawAt=9).nextChoices.size)
            assertEquals(0,r.score.points)
        }
        assertTrue(runCatching {course(s.copy(cards=s.cards.dropLast(1)),1,null)}.isFailure)
    }
    @Test fun echoExcludesCrewBossAndBase() {
        val deck=course(state,1,null,Random(2))
        val r=Ride("id",deck,12,listOf(Power.CREST,Power.CURRENT,Power.ECHO),List(12,::answer),0)
        assertEquals(640,r.trail[11].last.total)
        assertEquals(0,r.score.last.boss)
        assertEquals(3135,r.score.points)
    }
    @Test fun shieldDoesNotChangeLearning() {
        val r=Ride("id",course(state,1,null),6,listOf(Power.BUOY),
            List(6){ if(it==3 || it==5)answer(it).copy(score=0) else answer(it) },0)
        assertEquals(2,r.wrong.size)
        assertTrue(r.trail[4].last.saved)
        assertEquals(3,r.trail[4].streak)
        assertEquals(35,r.trail[5].last.powers[Power.BUOY])
        assertEquals(0,r.score.streak)
    }
    @Test fun everyBossMaskAndCrew() {
        val allowed=mapOf(Gate.TWO to setOf(3,5,6,7),Gate.PAIR to setOf(3,6,7),
            Gate.END to setOf(5,6,7),Gate.EDGES to setOf(5,7),Gate.ALL to setOf(7))
        for(boss in Boss.entries) for(pilot in Pilot.entries) {
            val deck=course(state,0,null,Random(73),boss)
            for(mask in 0..7) {
                val r=Ride("id",deck,12,listOf(Power.CREST,Power.CURRENT,Power.VICTOR),
                    List(12) { if(it<9 || (mask and (1 shl (it-9)))!=0) answer(it) else answer(it).copy(score=0) },
                    0,pilot,boss)
                val win=mask in allowed.getValue(boss.gate)
                assertEquals(win,r.won)
                assertEquals(if(win)boss.gate.prize else 0,r.trail.sumOf { it.last.boss })
                assertEquals(if(win)255 else 0,r.trail.sumOf { it.last.powers[Power.VICTOR]?:0 })
            }
        }
    }

    @Test fun forgettingSignalAndShortCooldown() {
        val m=Memory(listOf(answer(1).copy(interval=DAY,at=DAY)))
        assertTrue(recallPriority(m,DAY)<0)
        assertTrue(recallPriority(m,DAY*2)<recallPriority(m,DAY*3))
        assertEquals(4.8,recallPriority(m,DAY*2),0.0001)
    }

    @Test fun scoringAcrossAllAnswerPatterns() {
        var minimum=Int.MAX_VALUE
        var issue=""
        val random=Random(81)
        val normal=Power.entries.filter { it.family!=Family.CROWN }
        val finish=Power.entries.filter { it.family==Family.CROWN }
        repeat(108) { seed ->
            val boss=Boss.entries[seed%25]
            val pilot=Pilot.entries[seed%20]
            val cards=course(state,0,null,random,boss)
            val first=normal[seed%normal.size]
            val second=normal.filter { it!=first }.random(random)
            val picks=listOf(first,second,finish[seed%finish.size])
            // Traverse the binary tree once, sharing prefixes and keeping the full scores at leaves.
            val results=IntArray(4096)
            fun visit(i:Int,s:Score) {
                if(i==12) { results[s.bits]=s.points;return }
                val wrong=scoreStep(s,i,false,cards,picks,pilot,boss)
                assertEquals(0,wrong.last.total)
                visit(i+1,wrong)
                visit(i+1,scoreStep(s,i,true,cards,picks,pilot,boss))
            }
            visit(0,Score())
            assertEquals(0,results[0])
            for(mask in results.indices) for(i in 0..11) {
                val plus=mask or (1 shl i)
                if(plus!=mask && results[plus]-results[mask]<minimum) {
                    minimum=results[plus]-results[mask]
                    issue="$seed $picks $mask $i"
                }
            }
        }
        println("Minimum gain $minimum at $issue")
        assertTrue("Extra hit reduced score by $minimum at $issue",minimum>0)
    }
}
