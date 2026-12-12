package de.tomczyk.quiz

import kotlin.math.*
import kotlin.random.Random

enum class Phase { QUESTION, FEEDBACK, DRAFT, RESULT }

data class Gain(val base: Int=0, val chain: Int=0, val powers: Map<Power,Int> = emptyMap(),
                val boss: Int=0, val saved: Boolean=false, val pilot: Int=0) {
    val total = base + chain + powers.values.sum() + boss + pilot
}

data class Score(val points: Int=0, val streak: Int=0, val peak: Int=0, val bits: Int=0,
                 val last: Gain=Gain(), val rescue: Boolean=false) {
    val bossMask get() = bits ushr 9
}

fun scoreStep(previous: Score, index: Int, right: Boolean, cards: List<Card>, picks: List<Power>,
              pilot: Pilot, boss: Boss): Score {
    val activeCount = minOf(index/3,picks.size)
    val waveStart = index/3*3
    if (!right) {
        val shield = (0 until activeCount).any { picks[it]==Power.BUOY } &&
            (previous.bits ushr waveStart).countOneBits()==index%3
        return previous.copy(streak=if(shield)previous.streak else 0,last=Gain(saved=shield),
            rescue=shield || previous.rescue)
    }
    val bits = previous.bits or (1 shl index)
    val streak = previous.streak+1
    val cleared = index>=9 && boss.gate.passed(bits ushr 9) && !boss.gate.passed(previous.bossMask)
    fun beat(from: Int, a: Int=0, b: Int=0) =
        Beat(cards,index,bits,streak,previous.rescue,a,b,cleared,from)
    val event = beat(3)
    val a = if(activeCount>=1) picks[0].grant(event) else 0
    val b = if(activeCount>=2) picks[1].grant(beat(6)) else 0
    val extra = if(activeCount==3) picks[2].grant(beat(9,a,b)) else 0
    val powers = buildMap {
        if (a>0) put(picks[0],a)
        if (b>0) put(picks[1],b)
        if (extra>0) put(picks[2],extra)
    }
    val gain = Gain(100,minOf(3,previous.streak)*20,powers,if(cleared)boss.gate.prize else 0,
        pilot=pilot.gain(event))
    return Score(previous.points+gain.total,streak,maxOf(previous.peak,streak),bits,gain)
}

data class Ride(val id: String, val cards: List<Card>, val index: Int, val picks: List<Power>,
                val attempts: List<Attempt>, val oldBest: Int, val pilot: Pilot = Pilot.FINN,
                val boss: Boss = Boss.VORTEX, val redrawAt: Int = 0, val ghost: List<Int> = emptyList()) {
    val phase = when {
        index >= 12 -> Phase.RESULT
        attempts.size > index -> Phase.FEEDBACK
        picks.size < index / 3 -> Phase.DRAFT
        else -> Phase.QUESTION
    }
    val wave = minOf(index/3,3)
    val trail = attempts.runningFoldIndexed(Score()) { i, previous, response ->
        scoreStep(previous,i,response.score==100,cards,picks,pilot,boss)
    }
    val score = trail.last()
    val waveHits get() = ((score.bits ushr (if(phase==Phase.DRAFT)index-3 else wave*3)) and 7).countOneBits()
    val mastered get() = won && boss.mastery.meets(score.bits)
    val bossHits get() = score.bossMask.countOneBits()
    val cleared get() = boss.gate.passed(score.bossMask)
    val won get() = attempts.size==12 && cleared
    val wrong get() = attempts.indices.filter { attempts[it].score<100 }.map(cards::get)
    val record get() = attempts.size==12 && score.points>oldBest
    val ghostDelta get() = ghost.getOrNull(attempts.size-1)?.let { score.points-it }
    val nextChoices = if(phase==Phase.DRAFT) draft(this) else emptyList()
}

// Explore the remaining course once, then evaluate all candidate triggers on the same snapshots.
// A perfect suffix witnesses that an offered item can actually activate. The shield also has
// a guaranteed passive bonus. No scoring state or correct answer is exposed to the UI here.
private fun draft(ride: Ride): List<Power> = with(ride) {
    var state = score
    val future = (index..11).map { i ->
        val old = state
        state = scoreStep(old,i,true,cards,picks,pilot,boss)
        Beat(cards,i,state.bits,state.streak,old.rescue,
            state.last.powers[picks.getOrNull(0)]?:0,state.last.powers[picks.getOrNull(1)]?:0,
            state.last.boss>0,index)
    }
    val random = Random(id.hashCode() xor (index*7817))
    val pool = Power.entries.filter { (it.family==Family.CROWN)==(index==9) && it !in picks }
        .map { p -> p to future.sumOf { p.grant(it) } }.filter { it.second>0 }.shuffled(random)
    val used = mutableSetOf<Power>()
    fun draw(): List<Power> {
        val candidates = pool.filter { it.first !in used }
        val safe = candidates.firstOrNull { (p,_) -> future.all { p.grant(it)>0 } }
            ?: candidates.first()
        val spicy = candidates.firstOrNull { (p,points) ->
            p!=safe.first && points >= (if(index==9) 200 else future.size*38) && future.any { p.grant(it)==0 }
        } ?: candidates.first { it!=safe }
        val other = candidates.firstOrNull { (p,_) -> p.family!=safe.first.family && p.family!=spicy.first.family }
            ?: candidates.first { it!=safe && it!=spicy }
        return listOf(safe.first,spicy.first,other.first).also { used.addAll(it) }.shuffled(random)
    }
    val first = draw()
    if(redrawAt==index) draw() else first
}

data class Logbook(val ride: Ride? = null, val best: Int=0, val runs: Int=0, val victories: Int=0,
                   val seen: Set<Power> = emptySet(), val beaten: Set<Boss> = emptySet(),
                   val sailed: Set<Pilot> = emptySet(), val ghost: List<Int> = emptyList(),
                   val latest: List<Int> = emptyList(), val masters: Set<Boss> = emptySet())

val waveNames = listOf("Anlauf","Fragenhagel","Tauchgang","Finale")
val formatsForRide = setOf(Format.SINGLE,Format.MULTI,Format.TERM,Format.NUMBER)

// Exponential forgetting heuristic calibrated to 85% at the scheduled interval.
// This is a ranking factor, not a trained probability or a replacement for the review scheduler.
internal fun recallPriority(memory: Memory, now: Long): Double {
    val last=memory.last ?: return 0.0
    val elapsed=(now-last.at).coerceAtLeast(0)
    val ratio=elapsed.toDouble()/last.interval.coerceAtLeast(1L)
    val risk=1.0-exp(ln(.85)*ratio)
    return 32*risk - if(elapsed<minOf(last.interval,600_000L)) 32.0 else 0.0
}

fun course(state: LearningState, now: Long, focus: String?, random: Random = Random.Default,
           boss: Boss = Boss.VORTEX): List<Card> {
    val pool = state.cards.filter { it.format in formatsForRide }.distinctBy { it.id }
    require(pool.size >= 12)
    val kinds = listOf(Format.SINGLE,Format.TERM,Format.SINGLE, Format.SINGLE,Format.MULTI,Format.SINGLE,
        Format.TERM,Format.NUMBER,Format.TERM) + boss.finale
    val levels = intArrayOf(1,1,1,1,2,2,2,2,2,2,3,3)
    val chosen = arrayOfNulls<Card>(12)
    val used=BooleanArray(pool.size)
    val subjects=mutableMapOf<String,Int>()
    val base=DoubleArray(pool.size) { i ->
        val candidate=pool[i]
        val memory=state.memory[candidate.key] ?: Memory(emptyList())
        memory.priority(candidate,now,focus)+recallPriority(memory,now)+random.nextDouble(24.0)
    }
    // Always reserve the intended boss and rapid-fire formats before applying fallbacks.
    fun choose(i: Int, exact: Boolean) {
        var best=-1
        var rank=Double.NEGATIVE_INFINITY
        for(j in pool.indices) {
            val card=pool[j]
            if(used[j] || (exact && card.format!=kinds[i])) continue
            val value=base[j]-13*abs(levels[i]-card.difficulty)-7*(subjects[card.subject]?:0)
            if(value>rank) { best=j; rank=value }
        }
        if(best<0)return
        used[best]=true
        val pick=pool[best]
        chosen[i]=pick
        subjects[pick.subject]=(subjects[pick.subject]?:0)+1
    }
    for(i in intArrayOf(9,10,11,3,4,5,7,0,1,2,6,8)) choose(i,true)
    for(i in kinds.indices) if(chosen[i]==null) choose(i,false)
    return chosen.map { requireNotNull(it) }
}
