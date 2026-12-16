package de.tomczyk.quiz

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class NewWaveTest {
    private val app get()=RuntimeEnvironment.getApplication()
    private val bank by lazy { LearningState(cards=Catalog(app).open()) }
    private fun find(id:String)=bank.cards.single { it.code==id }

    @Test fun skontoAndCounterexample() {
        val c=find("K000")
        assertEquals(0,grade(c,"5.409,60 €").score)
        assertEquals(100,grade(c,"5.412 €").score)
        assertEquals(5400.0,numeric("5.400","€")!!,0.0)
        val a=Attempt("a",c.key,1000L,0,1,"5409,60",emptyList(),600000,"r",trace=Trace(45000,prediction=.6,expected=75))
        val s=bank.copy(history=listOf(a))
        val probe=find("K300")
        assertTrue(s.coach.estimate(probe,DAY).probability<bank.coach.estimate(probe,DAY).probability)
        assertEquals(probe,s.coach.plan(s.cards,8,DAY+1001).first())
        val dbName="skonto"
        Progress(app,dbName).use { db->
            db.submit(Round(a.run,Mode.PRACTICE,listOf(c)),a,false)
            val restored=db.state(bank.cards)
            assertEquals(s.coach.estimate(probe,DAY),restored.coach.estimate(probe,DAY))
            db.changeTrace(a.id,a.trace.copy(excluded=true))
            assertEquals(bank.coach.estimate(probe,DAY),db.state(bank.cards).coach.estimate(probe,DAY))
        }
    }

    @Test fun combinationsAndKnots() {
        val v=Voyage(14,Pilot.BYTE,bag=listOf(Charm.MARGIN,Charm.CALC,Charm.CARBON,Charm.ORBIT),
            helm=Helm(link=Charm.CALC.name))
        val demo=v.chain(find("K000"),null,1,3,false,false)
        assertEquals(listOf("100","160","480","1440","2880","8640"),demo.stages)
        val deck=listOf(find("K000"),find("K300"),find("K301"))
        val luna=Voyage(3,Pilot.LUNA,step=Stop.QUESTION,keys=deck.map(Card::key),helm=Helm(trail="1"))
        val miss=luna.answer(deck,false,true,"")
        assertEquals(4,miss.hearts)
        assertEquals(BASIS,miss.helm!!.knot)
        assertEquals("",miss.advance().answer(deck,true,true,"20").helm!!.knot)
        assertEquals(BASIS,miss.advance().answer(deck,true,true,"20",true).helm!!.knot)
    }

    @Test fun mapsRemainConnectedAndOfficesNeverSwap() {
        for(seed in 0..50) {
            val v=Voyage(seed,Pilot.LUNA,helm=Helm())
            for(i in 0..5) {
                val row=v.lanes(i)
                assertEquals(3,row.toSet().size)
                for(j in row.indices) {
                    val options=v.exitLanes(i,j)
                    assertTrue(options.isNotEmpty())
                    assertTrue(options.all { it in v.lanes(i+1).indices })
                    assertTrue(options.any { v.lanes(i+1)[it]!=Route.ELITE })
                    assertTrue(options.any { v.lanes(i+1)[it]!=Route.STUDIO })
                }
            }
        }
        for(k in 0..29) {
            val v=Voyage(444,Pilot.LUNA,wave=7*(k+1),helm=Helm(trail="011111"))
            val entry=v.enter(Route.BOSS,bank,0)
            assertTrue(entry.keys.all { bank.byKey.getValue(it).office==k })
            assertEquals(entry,restoreVoyage(entry.snapshot()))
            assertTrue(entry.keys.count { bank.byKey.getValue(it).format!=Format.TEXT }>=2)
        }
    }

    @Test fun bundledExampleRoundTrip() {
        val content=java.io.File("../docs/beispiel.md").readText()
        val rows=inspect(content,bank.cards,emptyList())
        assertEquals(4,rows.size)
        assertTrue(rows.all { it.item!=null })
        val known=rows.map { Own("own-"+uid(),"Test",it.raw) }
        assertTrue(inspect(content,bank.cards,known).all { it.known })
        assertEquals(100,grade(rows[1].item!!,"Kabelkosten").score)
    }

    @Test fun sampleDoesNotCarryGradesToNewPrivateVersion() {
        val content=java.io.File("../docs/beispiel.md").readText()
        val row=Own("own-"+uid(),"Test",inspect(content,bank.cards,emptyList()).first().raw,true)
        Progress(app,SAMPLE).use { db->
            db.putOwn(listOf(row))
            val c=db.state(bank.cards).cards.last()
            db.submit(Round("personal",Mode.PRACTICE,listOf(c)),Attempt(uid(),c.key,0,100,2,"850",emptyList(),DAY,"personal"),false)
            db.putOwn(listOf(row.copy(version=2)))
            assertTrue(db.state(bank.cards).history.none { it.run=="personal" })
        }
    }

    @Test fun isolatedImportAndVersioning() {
        val prompt=promptFor(find("K000"),5,2,"gemischt")
        val markdown="\uFEFFVorspann\n# Lernwelle 1\n"+prompt.substringAfterLast("# Lernwelle 1\n")
        val verified=inspect(markdown,bank.cards,emptyList())
        assertEquals(verified.joinToString { it.reason },4,verified.count { it.item!=null })
        val raw=verified.first().raw
        val errors=inspect(markdown+"\n```json\n"+raw+"\n```",bank.cards,emptyList())
        assertNull(errors.last().item)
        assertNull(inspect(markdown.replace("850,","851,"),bank.cards,emptyList()).first().item)
        assertTrue(runCatching { inspect(markdown.replace("Lernwelle 1","Lernwelle 8"),bank.cards,emptyList()) }.isFailure)
        val host="https://quiz.ts.net"
        val item=Own("own-1","Test",raw)
        Progress(app,sourceId(host)).use { db->
            db.putOwn(listOf(item))
            assertEquals(bank.cards,db.state(bank.cards).cards)
            db.putOwn(listOf(item.copy(approved=true)))
            val c=db.state(bank.cards).cards.last()
            assertEquals(item.id,c.id)
            db.submit(Round("r",Mode.PRACTICE,listOf(c)),Attempt("a",c.key,0,100,2,"850",emptyList(),DAY,"r"),false)
            assertTrue(db.events(host).isEmpty())
            db.putOwn(listOf(item.copy(approved=true,version=2)))
            assertTrue(db.state(bank.cards).history.isEmpty())
            db.removeOwn(item.id)
            assertEquals(bank.cards,db.state(bank.cards).cards)
        }
    }
}
