package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class BankTest {
    /**
     * A newcomer without any history meets the first landing with recognition cards only. Whoever answers every card
     * correctly must still win it, even when always playing the leftmost card.
     */
    @Test fun aNewcomerWhoAnswersEverythingWinsTheFirstLanding() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val mind=Mind(bank,emptyList(),showers=showers(RuntimeEnvironment.getApplication()).keys.map(::shower))
        val totals=Array(2){ ArrayList<Double>() }
        val wins=IntArray(2)
        val seeds=1..240
        for(seed in seeds)for(policy in 0..1) {
            var v=voyage(seed,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L,"n").enter(mind,10L)
            while(v.phase==Phase.FIGHT) {
                val f=v.fight!!
                val card=if(policy==0)f.hand.first() else f.hand.maxBy { c->v.printed(c,mind.byId.getValue(c.id),0).let { it.first*it.second } }
                v=v.play(card.uid).let { if(card.format==Format.RUSH)it.showered(RUSH_PAR) else it }.resolve(mind.byId.getValue(card.id),100)
            }
            totals[policy]+=v.stats.let { v.score }
            if(v.outcome?.won==true)wins[policy]++
        }
        val n=seeds.count()
        if(System.getenv("BALANCE_DIAG")!=null)for(p in 0..1) {
            val s=totals[p].sorted()
            println("Erster Kampf ${if(p==0)"linke Karte" else "stärkste Karte"}: Sieg ${wins[p]*100/n} % · Median ${s[s.size/2].toInt()} · 10 % ${s[s.size/10].toInt()}")
        }
        check(wins[1]==n){"stärkste Karte: ${wins[1]} von $n"}
        check(wins[0]>=n*95/100){"linke Karte: ${wins[0]} von $n"}
    }

    @Test fun everySubjectHasEnoughQuestionsForQuickRounds() {
        val app=RuntimeEnvironment.getApplication()
        val bank=bundled(app)
        if(bank.isEmpty())return
        val rapid=showers(app)
        check(rapid.keys==bank.map { it.subject }.toSet()){"${rapid.keys}"}
        for((subject,rows) in rapid) {
            check(rows.size>=200){"$subject: ${rows.size}"}
            check(rows.all { it.right!=it.wrong && it.prompt.isNotBlank() } && rows.distinct().size==rows.size){subject}
        }
        val truths=bank.filter { it.kind==Kind.TRUTH }
        check(truths.size>=300 && truths.all { it.options==listOf("Wahr","Falsch") && it.right.size==1 && it.why.isNotBlank() })
        check(truths.count { 0 in it.right }==truths.size/2)
        // Every deck of an ordinary landing brings two quick rounds and at least one statement.
        val mind=Mind(bank,emptyList(),showers=rapid.keys.map(::shower))
        for(seed in 1..30) {
            val f=voyage(seed,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L,"n").enter(mind,10L).fight!!
            val deck=f.hand+f.draw
            check(deck.count { it.format==Format.RUSH }==2 && deck.any { it.format==Format.TRUTH }){"$seed: ${deck.map { it.format }}"}
        }
    }

    @Test fun moonGamesFindTermsInTheCatalog() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val lex=lexicon(bank)
        check(lex.size>300){"${lex.size} Begriffspaare"}
        check(lex.all { it.meaning.length in 8..64 && !it.meaning.contains(it.term,ignoreCase=true) })
        check(lex.map { it.term.lowercase() }.distinct().size==lex.size)
        for(subject in Subject.entries) {
            val r=kotlin.random.Random(subject.ordinal)
            val four=pickEntries(lex,subject.title,4,r)
            check(four.size==4 && four.map { it.meaning }.distinct().size==4)
            check(four.all { it.subject==subject.title }){"$subject: ${four.map { it.subject }}"}
            val words=pickEntries(lex,subject.title,3,r,::forgeable)
            check(words.size==3 && words.all { it.term.length in 4..11 && it.term.all(Char::isLetter) })
            check(pickEntries(lex,subject.title,16,r).size==16)
        }
    }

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
        // Every rival deals a full deck from the catalog and favours its own module.
        for(i in 0..29) {
            val v=voyage(4,Pilot.BIT,Tour.ENDLESS,0,emptySet(),0L,"r").let { it.copy(order=List(30){k->(i+k)%30},stop=2) }
            check(v.rivalAt(1)==i)
            val f=v.enter(mind,10L).fight!!
            val cards=(f.hand+f.draw).map { mind.byId.getValue(it.id) }
            val rival=rivals[i]
            check(cards.size>=12 && f.hand.size==v.handSize(f.rules)){"${rival.name}: ${cards.size}"}
            when(rival.rule) {
                Rule.CLIENT->check(cards.count { it.module==rival.module }>=4 && cards.count { !it.choice }>=12)
                Rule.CONTROLLER->check(cards.all { it.kind==Kind.NUMBER } || f.hand.all { it.format==Format.TYPED || it.format==Format.NUMBER })
                else->check(cards.count { it.module==rival.module }>=minOf(8,bank.count { it.module==rival.module && !it.open && it.dossier==null }))
            }
        }
    }
    @Test fun repeatedQuestionFormsAlternateWhenThePoolAllowsIt() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val definitions=bank.filter { it.promptPattern=="definition" }.take(8)
        // Other families, so that the one-per-family rule does not decide the order instead of the wording.
        val pairs=bank.filter { it.promptPattern=="pair-example" && definitions.none { d->d.family==it.family } }.take(8)
        val pool=definitions+pairs
        val deck=variedQuestions(pool,10)
        check(deck.size==10 && deck.distinctBy { it.id }.size==10)
        check(deck.zipWithNext().all { (a,b)->a.promptPattern!=b.promptPattern })
        check(variedQuestions(definitions,10).size==definitions.size)
    }
    @Test fun importPreviewDuplicatesMistakesAndResume() {
        val fresh=Mind(emptyList(),emptyList())
        val sample=fresh.promptFor().substringAfter("eigene passende Fälle.\n")
        val pack=parseBundle(sample,emptyList())
        val example=java.io.File("../docs/beispiel.md").readText()
        check(parseBundle(example,emptyList()).exercises.size==4)
        check(pack.exercises.size==5){pack.problems.joinToString()}
        check(pack.exercises.map { it.kind }.toSet()==Kind.entries.toSet()-setOf(Kind.TRUTH,Kind.RUSH))
        check(parseBundle(sample,pack.exercises).duplicates==5)
        val malformed=parseBundle(sample.replace("\"15\"","\"xyz\""),emptyList())
        check(malformed.problems.size==1)
        check(runCatching {parseBundle("X"+sample,emptyList())}.isFailure)
        check(runCatching {parseBundle("a".repeat(524289),emptyList())}.isFailure)
    }
    @Test fun planningIsFastAndMixesReviewsWithNewMaterial() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val history=bank.shuffled(kotlin.random.Random(42)).take(256).mapIndexed { i,q->
            Attempt(q.id,i*DAY,if(i%3==0)0 else 100,15000,!q.choice,false,(i+2)*DAY,"Quiz")
        }
        val model=Mind(bank,history)
        val now=258*DAY
        val full=kotlin.system.measureNanoTime {for(q in bank)model.forecast(q,now)}
        val plan=kotlin.system.measureNanoTime {
            val deck=model.plan(bank,10,42,now)
            check(deck.size==10 && deck.distinctBy { it.family }.size==10)
            // Reviews may bring back another variant of a family, so reviews and new material are told apart by family.
            val seen=model.last.keys.mapNotNullTo(hashSetOf()) { id->bank.firstOrNull { it.id==id }?.family }
            check(deck.any { it.family in seen } && deck.any { it.family !in seen })
        }
        println("Allgorithmus: Prognose aller Aufgaben ${full/1_000_000} ms, Planung ${plan/1_000_000} ms")
        check(full<20_000_000_000L && plan<5_000_000_000L)
    }
    @Test fun decksMatchTheCatalogInEverySystem() {
        val bank=bundled(RuntimeEnvironment.getApplication())
        if(bank.isEmpty())return
        val mind=Mind(bank,emptyList())
        for(system in 1..8)for(seed in 0..2) {
            val base=voyage(seed*977+system,Pilot.LUNA,Tour.ENDLESS,0,emptySet(),0L,"k").copy(system=system)
            for(stop in 0..2) {
                val v=base.copy(stop=stop)
                val f=v.enter(mind,0L).fight!!
                val cards=(f.hand+f.draw).map { mind.byId.getValue(it.id) }
                check(f.hand.isNotEmpty() && cards.map { it.id }.toSet().size==cards.size){"$system/$stop"}
                check(cards.none { it.id.startsWith("local-") })
                if(Rule.COMMISSION in f.rules)check(cards.size==3 && f.turns==3)
                else check(cards.none { it.dossier!=null })
                if(system<=2 && Rule.CLIENT !in f.rules && Rule.COMMISSION !in f.rules)check(cards.none { it.open } && cards.all { it.exam=="AP1" || it.exam=="WiSo" }){"$system/$stop/$seed ${v.body()?.subject} ${f.rules}: "+cards.filter { it.open || it.exam!="AP1" && it.exam!="WiSo" }.map { "${it.id} ${it.exam} ${it.subject} ${it.kind}" }}
            }
        }
    }
    @Test fun savesSurviveAndOldFlightsEndPolitely() {
        val mind=Mind(VoyageTest.bank,emptyList())
        val v=voyage(11,Pilot.NOVA,Tour.DAILY,0,setOf("ping"),1234L,"run").enter(mind,0L)
        val r=Round(listOf("S1","S2","S1"),9,false,setOf(0,2),listOf(0,0,0),listOf(0),feedback=true,certainty=3,pending=-1,
            budget=5_400_000,elapsed=1000,exam="AP1 · IT-Arbeitsplatz",extra=1)
        val meta=Meta(comet=3,wins=2,modules=setOf("ping"),rivals=setOf(1,30),hints=setOf("x"),ap1=20000,project=Project("Titel","Ziel"))
        val save=Save(v,r,java.math.BigInteger.TEN,setOf("S3"),true,Look.LIGHT,setOf(1L,2L),emptyList(),null,meta)
        check(decode(save.json())==save)
        // A save of the former map-based flight: the run ends, records and marks stay.
        val legacy=org.json.JSONObject(save.copy(voyage=null).json())
        legacy.put("flight",org.json.JSONArray(listOf(1,2,3)))
        legacy.put("round",org.json.JSONArray(listOf(org.json.JSONArray(listOf("S1")),1,true,org.json.JSONArray(),org.json.JSONArray(listOf(0)),
            org.json.JSONArray(),0,false,false,"",org.json.JSONArray(),false)))
        val rebuilt=decode(legacy.toString())
        check(rebuilt.voyage==null && rebuilt.round==null && rebuilt.meta.notice==REBUILT && rebuilt.marks==setOf("S3"))
        check(rebuilt.high==java.math.BigInteger.TEN && rebuilt.meta.comet==3)
    }

}
