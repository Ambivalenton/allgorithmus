package de.tomczyk.lunaut

import org.junit.Test

class EngineTest {
    private val q=Exercise("A","BWL","Bilanzen","C05",10,"AP2","EK","EK","berechnen",2,
        Kind.NUMBER,"Differenz","1234.5","Rechnung",unit="€")
    @Test fun proceduralCoverageAndLandingInvariant() {
        val shapes=mutableSetOf<Int>()
        val cores=mutableSetOf<Int>()
        var holes=0
        val ids=mutableSetOf<Int>()
        repeat(3000) { i->
            val f=Flight(i,Pilot.LUNA,3+i%91)
            val g=f.map
            check(g==galaxy(i,f.sector) && g.suns.toSet().size==g.suns.size)
            ids+=g.suns
            if(g.hole)holes++
            shapes+=g.worlds.size;cores+=g.suns.size
            var a=f
            for((j,w) in g.worlds.withIndex()) {
                check(runCatching { a.challenge(g.suns.first()) }.isFailure)
                val route=w.moons.lastIndex
                a=a.enter(j,route)
                repeat(a.count) { k->a=a.resolve(q,true,true,2500,k,k,false).flight}
                check(a.trail[j]==route && runCatching {a.enter(j)}.isFailure)
            }
            val b=a.challenge(g.suns.first())
            a=b
            repeat(b.count){ k->a=a.resolve(q,true,true,5000,k,k,false).flight}
            check(a.cleared && a.jump().sector==f.sector+1 && a.jump().trail.isEmpty())
        }
        check(shapes==(0..13).toSet() && holes in 20..115)
        check(cores==setOf(1,2,3) && ids.size==30)
    }
    @Test fun scoresModulesAndShields() {
        check(stock.map(::itemName).distinct().size==108 && stock.map(::itemInfo).distinct().size==108)
        val f=Flight(1,Pilot.LUNA,sector=82,bag=listOf(1,10,8),combo=3,site=0)
        val win=f.resolve(q,true,true,5100,0,0,false)
        val plain=f.copy(bag=emptyList()).resolve(q,true,true,5100,0,0,false)
        check(win.flight.score==plain.flight.score*16.toBigInteger())
        check(win.flight.score>Long.MAX_VALUE.toBigInteger())
        val miss=f.resolve(q,false,true,1300,0,0,false).flight
        check(!miss.shield && miss.hp==4 && miss.combo==0)
        check(miss.resolve(q,false,true,1300,1,0,false).flight.hp==3)
        val shop=Flight(42,Pilot.VEGA).enter(0)
        val bought=shop.buy(shop.offers[0])
        check(runCatching{bought.buy(shop.offers[0])}.isFailure)
        check(bought.offers==shop.offers)
    }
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
    @Test fun orbitGeometry() {
        for(n in 0..13)for(seed in 0..75) {
            val layout=orbits(n,seed*4543)
            check(layout.size==n && layout.distinctBy { it.radius }.size==n)
            for((i,pt) in layout.withIndex()) {
                check(kotlin.math.abs(kotlin.math.hypot(pt.x,pt.y)-pt.radius)<.00001f)
                check(pt.radius<.42f && pt.radius>.2f)
                for(b in layout.take(i))check(kotlin.math.hypot(pt.x-b.x,pt.y-b.y)>.13f)
            }
        }
    }
}
