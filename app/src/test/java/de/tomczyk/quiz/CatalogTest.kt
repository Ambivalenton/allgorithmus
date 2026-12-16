package de.tomczyk.quiz

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import android.util.Base64
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class CatalogTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val server = "https://quiz.example.ts.net"
    private fun pack(vararg rows: JSONObject): JSONObject {
        val raw = JSONObject().put("schema",1).put("cards",JSONArray(rows.toList())).toString().toByteArray()
        return JSONObject().put("sha256",sha(raw)).put("data",Base64.encodeToString(raw,Base64.NO_WRAP))
    }
    private fun row() = JSONObject().put("id",uid()).put("job",uid()).put("document","1")
        .put("subject","Fach").put("topic","Thema").put("kind","term").put("source","S. 1")
        .put("question","Begriff").put("answer","Beschreibung").put("state","approved").put("version",1)

    @Test fun allCardsCanBeAnswered() {
        val cards = Catalog(context).open()
        assertEquals(2220,cards.size)
        assertEquals(2220,cards.distinctBy(Card::id).size)
        assertEquals(15,cards.groupBy(Card::subject).size)
        assertEquals(listOf(222,1300,254,222,222,0),Format.entries.map { f -> cards.count { it.format == f } })
        cards.forEach {
            assertEquals(it.source,100,grade(it,it.solution,it.right).score)
            assertEquals(it.source,0,grade(it).score)
            if (it.options.isNotEmpty()) {
                assertEquals(it.right.size,it.points.size)
                assertEquals(it.source,100,grade(it,it.solution).score)
                assertEquals(it.source,100,grade(it,it.points.reversed().joinToString(", ") { pt -> pt.terms.last() }).score)
            }
            if (it.format == Format.MULTI) assertEquals(0,grade(it,"",it.right.take(1).toSet()).score)
        }
        val session = select(cards,100,emptyMap(),0,null,Random(9))
        assertEquals(listOf(10,70,10,10),(0..3).map { i -> session.count { it.format.pool == i } })
        val day=session.take(10)
        assertEquals(listOf(1,7,1,1),(0..3).map { i -> day.count { it.format.pool==i } })
        assertTrue(day.any { it.format==Format.MULTI })
        assertEquals(100,session.distinct().size)
        assertEquals(100,select(cards.filter { it.format == Format.NUMBER },100,emptyMap(),0).size)
    }

    @Test fun swapIsAtomicAndDetachSurvivesRestart() {
        val store = Catalog(context)
        val term = row()
        val legacy = row().put("kind","quiz")
        val choice = row().put("kind","quiz").put("format","single")
            .put("options",JSONArray(listOf("A","B"))).put("correct",JSONArray(listOf(1)))
        assertTrue(runCatching { store.install(server,pack()) }.isFailure)
        assertEquals(SAMPLE,store.active)
        assertTrue(runCatching { store.install(server,pack(term)) { error("Key unavailable") } }.isFailure)
        assertEquals(SAMPLE,store.active)
        val live = store.install(server,pack(term,legacy,choice))
        assertEquals("Beschreibung",live.first().prompt)
        assertEquals(Format.REVIEW,live[1].format)
        assertEquals("B",live[2].solution)
        for (invalid in listOf(pack(),pack(row().put("state","review")),pack(row()).put("sha256","bad"),
            pack(term,term),pack(JSONObject(term.toString()).put("answer","Verändert")),
            pack(term,row().put("job",term.getString("job")).put("subject","Konflikt")),pack(choice.put("correct",JSONArray(listOf(2)))))) {
            assertTrue(runCatching { store.install(server,invalid) }.isFailure)
            assertEquals(live,store.open())
        }
        store.detach()
        assertFalse(Catalog(context).hasSample)
        assertEquals(live,Catalog(context).open())
    }

    @Test fun eventsAreScopedIdempotentAndContainNoAnswerText() {
        val cards = Catalog(context).open().take(2)
        val run = Round(uid(),Mode.PRACTICE,cards)
        val attempt = Attempt(uid(),cards.first().key,12,50,0,"privat",listOf("Teil"),600000,run.id)
        Progress(context,SAMPLE).use {
            it.begin(run)
            it.submit(run,attempt,false)
            assertEquals(0,it.state(cards).pending)
            assertTrue(runCatching { it.events(server) }.isFailure)
        }
        Progress(context,sourceId(server)).use {
            assertTrue(it.state(cards).history.isEmpty())
            it.begin(run)
            it.submit(run,attempt,true)
        }
        Progress(context,sourceId(server)).use {
            assertEquals(1,it.state(cards).round?.index)
            assertEquals(attempt,it.state(cards).history.single())
            assertTrue(runCatching { it.events("https://other.example.ts.net") }.isFailure)
            val payload = it.events(server)
            assertEquals(attempt.id,it.events(server).single().getString("event"))
            assertFalse(payload.single().toString().contains("privat"))
            assertFalse(payload.single().getBoolean("correct"))
            it.acknowledge(payload)
            assertTrue(it.events(server).isEmpty())
        }
    }

    @Test fun projectedDatabaseMatchesAllSemanticFields() {
        val proc = ProcessBuilder("python3","../tools/gateway_catalog.py","build/generated/catalog/sample.db")
            .redirectErrorStream(true).start()
        val envelope = proc.inputStream.bufferedReader().use { it.readText() }
        assertEquals(0,proc.waitFor())
        val catalog = Catalog(context)
        val before = catalog.open()
        assertEquals(before,catalog.install(server,JSONObject(envelope)))
        assertEquals(before,Catalog(context).open())
    }
}
