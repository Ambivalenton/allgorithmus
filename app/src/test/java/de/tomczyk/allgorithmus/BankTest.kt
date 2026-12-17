package de.tomczyk.allgorithmus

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
    @Test fun repeatedQuestionFormsAlternateWhenThePoolAllowsIt() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val gaps=bank.filter { it.promptPattern=="gap" }.take(8)
        val cases=bank.filter { it.promptPattern=="gap-case" }.take(8)
        val pool=gaps+cases
        val deck=variedQuestions(pool,10)
        check(deck.size==10 && deck.distinctBy { it.id }.size==10)
        check(deck.zipWithNext().all { (a,b)->a.promptPattern!=b.promptPattern })
        check(variedQuestions(gaps,10).size==gaps.size)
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
    @Test fun iconsAndTopicsArePromises() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val brain=Mind(bank,emptyList())
        val subjects=hashSetOf<String>()
        val kinds=hashSetOf<Kind>()
        repeat(18) {seed->
            val f=Flight(seed,Pilot.LUNA,25)
            f.map.worlds.forEachIndexed { index,world->
                subjects.add(world.subject)
                kinds.add(world.kind)
                for(j in -1..world.moons.lastIndex) {
                    val flight=f.enter(index,j)
                    val cards=flight.deck(brain,0L)
                    check(cards.size==flight.count && cards.all {
                        it.subject==world.subject && it.kind==world.format(flight.route)
                    })
                }
            }
        }
        check(subjects.size==13 && kinds.size==4)
        val history=bank.shuffled(kotlin.random.Random(42)).take(256).mapIndexed { i,q->
            Attempt(q.id,i*DAY,if(i%3==0)0 else 100,15000,!q.choice,false,.65,(i+2)*DAY,"Quiz")
        }
        val model=Mind(bank,history)
        val now=258*DAY
        val full=kotlin.system.measureNanoTime {for(q in bank)model.predict(q,now)}
        val plan=kotlin.system.measureNanoTime {
            val deck=model.plan(bank,10,42,now)
            check(deck.size==10 && deck.distinctBy { it.family }.size==10)
            check(deck.any { it.id in model.last } && deck.any { it.id !in model.last })
        }
        println("Allgorithmus full prediction $full ns, shortlist and plan $plan ns")
    }
    @Test fun migratedSaveAndReversibleSwitch() {
        val original=Flight(12,Pilot.VEGA,5,score=500.toBigInteger(),mix=-1)
        val old=org.json.JSONObject(Save(original,high=2000.toBigInteger()).json())
        old.remove("ranking")
        val array=old.getJSONArray("flight")
        while(array.length()>18)array.remove(18)
        val migrated=decode(old.toString())
        check(migrated.flight!!.map==original.map && migrated.flight.capacity==10)
        check(migrated.ranking.single().points==2000.toBigInteger())
        check(decode(migrated.json())==migrated)
        val resumed=migrated.copy(parked=Round(listOf("q"),1,true,setOf(0),listOf(70),spent=1444,draft="abc",writing=true))
        check(decode(resumed.json())==resumed)
    }
    @Test fun courseMapsAlwaysMatchTheBank() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val m=Mind(bank,emptyList())
        for(sector in 1..13) for(mix in listOf(0,65))for(seed in 0..3) {
            val f=Flight(seed,Pilot.LUNA,sector,mix=mix)
            val system=f.map
            check(system.worlds.map {it.name}.toSet().size==system.worlds.size && system.worlds.none {it.name==system.name})
            fun valid(dest:Flight) {
                val deck=dest.deck(m,0L)
                check(deck.size==dest.count && deck.all {f.stage.accepts(it.kind)}){"$sector $mix $seed ${dest.site}"}
                if(mix==0 || sector<4)check(deck.all {it.exam=="AP1"})
                if(sector<=2)check(deck.all {it.level==1})
            }
            system.worlds.forEachIndexed { index,planet->
                valid(f.enter(index))
                val lab=planet.moons.indexOf(Moon.LAB)
                if(lab>=0)valid(f.enter(index,lab))
            }
            for(b in system.suns)valid(f.copy(boss=b))
        }
    }
}
