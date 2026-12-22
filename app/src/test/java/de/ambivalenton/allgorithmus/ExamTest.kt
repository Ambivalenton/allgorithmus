package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.random.Random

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
        // Everything is new and wrong at first, then learned from the solution.
        for(k in 0..2)for((i,q) in rows.withIndex())mind=mind.after(mind.record(q,Grade(if(k==0)0 else 100),9000,true,false,"Quiz",DAY*(1+4*k)+i*1000))
        val full=mind.outlook(DAY*10,Goals())
        println("OUTLOOK WiSo gelernt ${full.map { it.points }}")
        check(full.last().points>80 && full.last().known)
        // Practice in one area is no reason to promise points in another.
        check(full.first().points-empty.first().points<=2)
        val later=mind.outlook(DAY*10,Goals(ap2=300)).last().points
        check(later<full.last().points){"$later"}
    }

    /** Simulated learners from weak to strong: what the outlook promises after one paper is what the next papers bring. */
    @Test fun theOutlookPromisesWhatThePapersBring() {
        if(bank.isEmpty())return
        val rows=Rehearsal.entries.toList().parallelStream().map { area->
            val pool=bank.filter { area.fits(it) }
            (0 until 15).map { n->
                val rng=Random(area.ordinal*100+n)
                val general=-2.0+n%5
                val module=pool.map { it.module }.distinct().associateWith { general+gauss(rng)*.6 }
                fun chance(q:Exercise):Double {
                    val own=gauss(Random(q.family.hashCode()))*.7
                    val known=1/(1+kotlin.math.exp(.4*(q.level-2)+own-module.getValue(q.module)+(if(q.choice)0.0 else .3)))
                    return luck(q,!q.choice).let { it+(1-it)*known }
                }
                var mind=Mind(bank,emptyList())
                for((i,q) in mind.paper(area,n).withIndex())
                    mind=mind.after(mind.record(q,Grade(if(rng.nextDouble()<chance(q))100 else 0),20_000,!q.choice,false,"Probe",DAY+i*60_000L))
                val real=(50..55).map { seed->mind.paper(area,seed).let { p->pointsOf(p).zip(p) { w,q->w*chance(q) }.sum() } }.average()
                Triple(general,real,mind.outlook(DAY*2,Goals()).first { it.area==area }.points.toDouble())
            }
        }.toList().flatten()
        for((g,list) in rows.groupBy { it.first }.toSortedMap())println("PROGNOSE Niveau $g: echt ${"%.0f".format(list.map { it.second }.average())}, versprochen ${"%.0f".format(list.map { it.third }.average())}, Abweichung ${"%.1f".format(list.map { kotlin.math.abs(it.second-it.third) }.average())}")
        val off=rows.map { it.third-it.second }
        println("PROGNOSE Versatz ${"%.1f".format(off.average())}, mittlere Abweichung ${"%.1f".format(off.map { kotlin.math.abs(it) }.average())}, größte ${"%.1f".format(off.maxOf { kotlin.math.abs(it) })}")
        check(kotlin.math.abs(off.average())<4 && off.map { kotlin.math.abs(it) }.average()<8)
    }
    private fun gauss(r:Random):Double { var s=0.0;repeat(12) { s+=r.nextDouble() };return s-6 }
}
