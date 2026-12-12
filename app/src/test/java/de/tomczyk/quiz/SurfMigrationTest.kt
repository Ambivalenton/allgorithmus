package de.tomczyk.quiz

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class SurfMigrationTest {
    @Test fun reloadEachBossAfterEveryWave() {
        val app: Application=RuntimeEnvironment.getApplication()
        val cards=Catalog(app).open()
        val bank=LearningState(cards=cards)
        val scope="reopen"
        var book=Logbook()
        for(boss in Boss.entries) {
            val seed=boss.ordinal
            val deck=course(bank,0,null,kotlin.random.Random(seed),boss)
            var ride=Ride("ride$seed",deck,0,emptyList(),emptyList(),book.best,Pilot.entries[seed%20],
                boss,ghost=book.ghost)
            Progress(app,scope).use { it.launchRide(ride) }
            for(i in 0..11) {
                Progress(app,scope).use { db ->
                    if(ride.phase==Phase.DRAFT) {
                        if(ride.index==3+3*(seed%3)) {
                            db.redraw(ride)
                            ride=ride.copy(redrawAt=ride.index)
                        }
                        val pick=ride.nextChoices[(i+seed)%3]
                        db.takePower(ride,pick)
                        ride=ride.copy(picks=ride.picks+pick)
                    }
                    val attempt=Attempt("$seed-$i",deck[i].key,i.toLong(),if(i==seed%12)0 else 100,-1,
                        deck[i].solution,emptyList(),DAY,ride.id)
                    db.rideAnswer(ride,attempt)
                    ride=ride.copy(attempts=ride.attempts+attempt)
                    db.advanceRide(ride)
                    ride=ride.copy(index=i+1)
                }
                if(i%3==2) {
                    book=Progress(app,scope).use { it.state(cards).book }
                    assertEquals("$boss after $i",ride,book.ride)
                    assertEquals(ride.nextChoices,book.ride!!.nextChoices)
                    if(i==11) assertEquals(seed+1,book.runs)
                }
            }
        }
        assertEquals(20,book.sailed.size)
        assertEquals(12,book.ghost.size)
        assertEquals(10,book.latest.size)
        assertEquals(book.best,book.ghost.last())
    }

    @Test fun allPowersReachableOnBundledQuestions() {
        val app: Application=RuntimeEnvironment.getApplication()
        val state=LearningState(cards=Catalog(app).open())
        assertEquals(1908,state.cards.count {it.format in formatsForRide})
        val seen=mutableSetOf<Power>()
        for(seed in 0 until 1500) {
            val boss=Boss.entries[seed%25]
            val cards=course(state,0,null,kotlin.random.Random(seed),boss)
            assertEquals(boss.finale,cards.takeLast(3).map(Card::format))
            var picks=emptyList<Power>()
            for(i in 3..9 step 3) {
                val attempts=List(i) { j -> Attempt("$j",cards[j].key,1L,100,-1,"",emptyList(),0L,"$seed") }
                val ride=Ride("$seed",cards,i,picks,attempts,0,boss=boss)
                seen.addAll(ride.nextChoices)
                seen.addAll(ride.copy(redrawAt=i).nextChoices)
                picks=picks+ride.nextChoices.first()
            }
            if(seed>=24 && seen.size==Power.entries.size) {
                println("All powers seen after ${seed+1} simulated courses")
                return
            }
        }
        fail("No opportunity to find ${Power.entries.toSet()-seen} on bundled questions")
    }

    @Test fun v1RetainsAnswersSessionDeviceAndFavorites() {
        val app: Application=RuntimeEnvironment.getApplication()
        val cards=Catalog(app).open()
        val card=cards.first()
        val run=Round("prior",Mode.PRACTICE,listOf(card))
        val answer=Attempt("one",card.key,123L,100,2,"A",emptyList(),DAY,run.id)
        val scope="migration"
        Progress(app,scope).use { db ->
            db.begin(run)
            db.submit(run,answer,false)
            db.star(card.id,true)
        }
        // Recreate the exact pre-game schema in this isolated test database.
        val file=app.getDatabasePath("learning-$scope.db")
        SQLiteDatabase.openDatabase(file.path,null,SQLiteDatabase.OPEN_READWRITE).use { db ->
            for(table in listOf("found","ride","records")) db.execSQL("DROP TABLE $table")
            db.version=1
        }
        Progress(app,scope).use { db ->
            val old=db.state(cards)
            assertEquals(answer,old.checked)
            assertEquals(setOf(card.id),old.stars)
            assertEquals(1,old.pending)
            assertEquals(run,old.round)
            assertEquals(Logbook(),old.book)
            val fresh=Ride("fresh",course(old,123L,null),0,emptyList(),emptyList(),0)
            db.launchRide(fresh)
            val response=Attempt("new",fresh.cards.first().key,555L,0,-1,"",emptyList(),600000L,fresh.id)
            db.rideAnswer(fresh,response)
            assertTrue(runCatching {db.rideAnswer(fresh,response)}.isFailure)
            val resumed=db.state(cards)
            assertEquals(2,resumed.history.size)
            assertEquals(Phase.FEEDBACK,resumed.book.ride?.phase)
            assertEquals(run,resumed.round)
            assertEquals(answer,resumed.checked)
            assertEquals(2,resumed.pending)
            assertNull(db.state(cards.filterNot {it.id==fresh.cards.first().id}).book.ride)
        }
    }
}
