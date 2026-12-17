package de.tomczyk.allgorithmus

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
                check(pt.ratio in .91f..1f && pt.drift>0)
                for(frame in 0..15) {
                    val angle=pt.current(frame/16f)
                    val x=pt.xAt(angle)
                    val y=pt.yAt(angle)
                    check(kotlin.math.hypot(x,y) in pt.radius*.909f..pt.radius*1.0001f)
                    for(b in layout.take(i)) {
                        val t=b.current(frame/16f)
                        check(kotlin.math.hypot(x-b.xAt(t),y-b.yAt(t))>.13f)
                    }
                }
                check(pt.radius<.42f && pt.radius>.2f)
                for(b in layout.take(i))check(kotlin.math.hypot(pt.x-b.x,pt.y-b.y)>.13f)
            }
        }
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
    @Test fun scoringReceiptMatchesRulesEvenForHugeScores() {
        val f=Flight(1,Pilot.BIT,sector=3,bag=listOf(9,1,8,2,3,5),combo=3,site=0)
        val res=f.resolve(q,true,true,2500,0,0,true)
        // 100 + 45 + 25 + 180 + (6 × 80), system 4, streak 3, Bit 3, relay 2, cascade 32, tip / 2.
        check(res.flight.score==(830*4*3*3*2*32/2).toBigInteger())
        check(res.stages.last().second==res.flight.score && res.flight.combo==6)
        check(res.flight.money==f.money+11)
        check(res.stages.take(3).map {it.second.toInt()}==listOf(100,145,170))
        for(id in f.bag)check(res.stages.any { it.first.startsWith(itemName(id)) })
        val big=java.math.BigInteger.ONE.shiftLeft(4096)
        check(betweenScores(big,big*2.toBigInteger(),.5f)==big+big.shiftRight(1))
        check(betweenScores(big,123.toBigInteger(),1f)==123.toBigInteger())
        check(betweenScores(big,123.toBigInteger(),0f)==big)
        check(!f.resolve(q,false,true,2500,0,0,false).stages.any())
    }
}
