package de.tomczyk.quiz

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class LearningTest {
    private val item = Card("a",1,"A","B","S",Format.TERM,2,"Begriff","Größe",accepted=listOf("Maß"))
    private val attempt = Attempt("a",item.key,100,100,2,"",emptyList(),DAY,"r")

    @Test fun normalizationAndWholeWords() {
        assertEquals(100,grade(item,"  G R Ö S S E  ").score)
        assertEquals(100,grade(item,"MASS").score)
        assertEquals(0,grade(item.copy(solution="C++"),"C#").score)
        val essay = item.copy(format=Format.TEXT,points=listOf(
            Point("Transport",listOf("bus")),Point("Preis",listOf("tarif","preis"))))
        assertEquals(Grade(50,listOf("Transport")),grade(essay,"Reisebus zum Tarif"))
        assertEquals(100,grade(essay,"Bus – Preis").score)
    }

    @Test fun decimalsUnitAndTolerance() {
        val n = item.copy(format=Format.NUMBER,solution="1.5",unit="GB",tolerance=.05)
        for (value in listOf("1,50 GB","1.45","1.55gb")) assertEquals(100,grade(n,value).score)
        for (value in listOf("1,6","NaN","1.5 TB","1,5,0","15e-1","")) assertEquals(0,grade(n,value).score)
    }

    @Test fun errorConfidenceAndSpacing() {
        assertEquals(600_000L,interval(attempt,0,2))
        assertEquals(3_600_000L,interval(attempt,50,2))
        assertEquals(DAY,interval(attempt,100,0))
        assertEquals(3*DAY,interval(attempt,100,2))
        assertEquals(90*DAY,interval(attempt.copy(interval=50*DAY),100,2))
        val weak = item.copy(id="b")
        val memory = mapOf(item.key to Memory(listOf(attempt)),weak.key to
            Memory(listOf(attempt.copy(key=weak.key,score=0,confidence=0,interval=600_000))))
        assertEquals(weak,select(listOf(item,weak),1,memory,900_000,null,Random(9)).single())
    }

    @Test fun onlyExplicitTailscaleOrigins() {
        assertEquals("https://foo.ts.net",Gateway.address("https://foo.ts.net:443/"))
        for (bad in listOf("http://x.ts.net","https://x.ts.net/test","https://a@x.ts.net",
            "https://x.ts.net.other","https://x.ts.net?a=1","https://x.ts.net#x")) {
            assertTrue(runCatching { Gateway.address(bad) }.isFailure)
        }
    }
}
