package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class ExamTest {
    private val bank by lazy { bundled(RuntimeEnvironment.getApplication()) }

    /** A paper has to be as broad as the exam itself, or its mark says nothing. */
    @Test fun papersCoverTheirWholeArea() {
        if(bank.isEmpty())return
        val mind=Mind(bank,emptyList())
        for(area in Rehearsal.entries) {
            val pool=bank.filter { area.fits(it) && it.dossier==null }
            val core=pool.groupBy { it.module }.filter { it.value.size>=30 }.keys
            for(seed in 1..12) {
                val rows=mind.paper(area,seed)
                val single=rows.filter { it.dossier==null }
                check(rows.map { it.id.task }.distinct().size==rows.size)
                check(single.map { it.family }.distinct().size==single.size)
                check(single.size==area.forms.values.sum()){"${area.name}: ${single.size}"}
                check(single.groupingBy { it.kind }.eachCount()==area.forms)
                val spread=single.filter { it.module in core }.groupingBy { it.module }.eachCount()
                check(spread.keys==core){"${area.name}: ${core-spread.keys} fehlt"}
                check(spread.values.max()-spread.values.min()<=2){"${area.name}: $spread"}
                check(pointsOf(rows).sum()==100)
                if(area!=Rehearsal.WISO)check(rows.take(6).all { it.dossier!=null && it.family==rows[0].family })
                if(seed<4)println("PAPER ${area.name} n=${rows.size} min=${rows.sumOf { it.seconds }/60} pts=${pointsOf(rows)} mods=${spread.values.sorted()}")
            }
        }
    }
    /** The next paper brings other questions and the other case. */
    @Test fun aSecondPaperIsNew() {
        if(bank.isEmpty())return
        var mind=Mind(bank,emptyList())
        val first=mind.paper(Rehearsal.AP1,1)
        for(q in first)mind=mind.after(mind.record(q,Grade(100),20_000,true,false,"Probe",DAY))
        val second=mind.paper(Rehearsal.AP1,2)
        val again=second.map { it.id.task }.filter { id->first.any { it.id.task==id } }
        check(again.isEmpty()){"$again"}
        check(second.first().family!=first.first().family)
    }
    @Test fun answersSurviveSavingAndOnlyCountAfterHandingIn() {
        val r=Round(listOf("a","b"),1,false,setOf(1),listOf(0,0),budget=60_000,exam="WiSo",given=listOf("",""),times=listOf(0L,0L))
        val s=r.jot(tapped(listOf(2,0)),4000).copy(at=1).jot("Antwort",2500)
        check(s.given[0].picked()==setOf(0,2) && s.given[1]=="Antwort" && s.elapsed==6500L && s.times==listOf(4000L,2500L))
        check(!s.done && !s.handed && s.index==1)
        val back=decode(Save(round=s).json()).round!!
        check(back==s)
        check(s.copy(results=listOf(100,-1)).let { it.handed && !it.done && it.unrated==1 })
        check(s.copy(results=listOf(100,50)).done)
    }
    @Test fun theOutlookGrowsWithKnowledge() {
        if(bank.isEmpty())return
        var mind=Mind(bank,emptyList())
        val empty=mind.outlook(DAY,Goals())
        check(empty.none { it.known } && empty.all { it.seen==0 && it.total>150 })
        println("OUTLOOK leer ${empty.map { it.points }}")
        val rows=bank.filter { Rehearsal.WISO.fits(it) }.distinctBy { it.family }
        for((i,q) in rows.withIndex())for(k in 0..2)mind=mind.after(mind.record(q,Grade(100),9000,true,false,"Quiz",DAY*(1+4*k)+i*1000))
        val full=mind.outlook(DAY*10,Goals())
        println("OUTLOOK WiSo gelernt ${full.map { it.points }}")
        check(full.last().points>80 && full.last().known)
        // Practice in one area is no reason to promise points in another.
        check(full.first().points-empty.first().points<=2)
        val later=mind.outlook(DAY*10,Goals(ap2=300)).last().points
        check(later<full.last().points){"$later"}
    }
}
