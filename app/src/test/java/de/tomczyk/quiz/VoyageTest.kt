package de.tomczyk.quiz

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class VoyageTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val bank by lazy { LearningState(cards=Catalog(app).open()) }

    @Test fun loopAllPathsAndHugeScores() {
        var v=Voyage(153,Pilot.LUNA)
        val seen=mutableSetOf<Route>()
        val cards=bank.byKey
        repeat(270) {
            assertEquals(Stop.MAP,v.step)
            assertEquals(3,v.paths.toSet().size)
            val path=v.paths.firstOrNull { it !in seen } ?: v.paths[it%3]
            seen+=path
            v=v.enter(path,bank,0)
            if(v.buying) v=v.pick(v.offers.firstOrNull { it.cost<=v.shells })
            assertEquals(3,v.keys.toSet().size)
            if(path==Route.BOSS)assertEquals(v.boss.finale,v.keys.map { cards.getValue(it).format })
            repeat(3) {
                val deck=v.keys.map(cards::getValue)
                if(v.wave>=11)assertTrue(v.locked)
                val before=v.points
                val result=v.answer(deck,true,v.locked,"ok")
                assertTrue(result.points>=before)
                assertEquals(result,restoreVoyage(result.snapshot()))
                v=result.advance()
            }
            if(v.step==Stop.REWARD) v=v.pick(v.offers.firstOrNull())
            assertTrue(v.shields in 0..3 && v.hearts in 1..5 && v.shells>=0)
        }
        assertEquals(Route.entries.toSet(),seen)
        assertEquals(Charm.entries.drop(3).toSet(),v.bag.toSet())
        assertTrue(v.points>Long.MAX_VALUE.toBigInteger())
        assertTrue(compact(v.points).isNotBlank())
        assertTrue(v.won>0)
    }

    @Test fun atomicResumeAndCosts() {
        val scope="voyage_resume"
        val state=bank.copy(scope=scope)
        val v=Voyage(42,Pilot.BYTE,wave=2,shells=0).enter(Route.MARKET,state,0)
        assertTrue(runCatching { v.pick(v.offers.first()) }.isFailure)
        val fresh=v.pick(null)
        val card=state.byKey.getValue(v.keys.first())
        val attempt=Attempt(uid(),card.key,10,100,-1,"Beispiel",emptyList(),DAY,uid())
        val hit=fresh.answer(v.keys.map(state.byKey::getValue),true,true,"Beispiel")
        Progress(app,scope).use {
            it.checkpoint(state,fresh)
            it.checkpoint(state,hit,attempt)
            assertTrue(runCatching { it.checkpoint(state,fresh,attempt) }.isFailure)
        }
        Progress(app,scope).use {
            val resumed=it.state(bank.cards)
            assertEquals(hit,resumed.trip.active)
            assertEquals(hit.points,resumed.trip.best)
            assertEquals(1,resumed.pending)
            assertEquals(attempt,resumed.history.single())
            assertNull(it.state(bank.cards.filterNot { c->c.key==card.key }).trip.active)
        }
    }

    @Test fun guardAndSynergy() {
        val deck=bank.cards.filter { it.format==Format.NUMBER }.take(3)
        val base=Voyage(42,Pilot.FINN,step=Stop.QUESTION,keys=deck.map(Card::key),hearts=1)
        val combined=base.copy(bag=listOf(Charm.NIB,Charm.CALC,Charm.MARGIN,Charm.ORBIT))
        assertEquals(BigInteger.valueOf((100L+10+50+60)*3*2*2),combined.answer(deck,true,true,"4").points)
        assertEquals(Stop.FINISH,base.answer(deck,false,true,"").advance().step)
        assertEquals(1,base.copy(shields=1).answer(deck,false,true,"").advance().hearts)
        assertEquals(5,base.copy(wave=3,hearts=4).enterMap().enter(Route.REST,bank,0).hearts)
    }
    private fun Voyage.enterMap()=copy(step=Stop.MAP)

    @Test fun typedAnswersPreserveOperatorsAndAliases() {
        fun find(code:String)=bank.cards.single {it.source.endsWith(" · "+code)}
        assertEquals(100,grade(find("N16"),"10/8, 192.168/16").score)
        assertEquals(0,grade(find("N16"),"10/8, 10.0.0.0/8").score)
        assertEquals(0,grade(find("D15"),"HAVING COUNT(*) < 3").score)
        assertEquals(0,grade(find("D17"),"COUNT(), COUNT(1)").score)
        assertEquals(100,grade(find("D17"),"count(1), count(*)").score)
        val old=find("N01")
        val run=Round("prior",Mode.PRACTICE,listOf(old.copy(version=1)))
        Progress(app,SAMPLE).use { db ->
            db.begin(run)
            db.submit(run,Attempt(uid(),run.current!!.key,0,100,2,"DNS",emptyList(),DAY,"prior"),false)
            val upgraded=db.state(bank.cards)
            assertEquals(old.key,upgraded.checked?.key)
            assertEquals(old,upgraded.round?.current)
        }
    }
}
