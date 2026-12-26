package de.ambivalenton.allgorithmus

import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.*
import kotlin.random.Random

/** The rules behind the card stack: size, choice, trust in the learner's own verdict, and what they are worth to simulated learners. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class DeckRuleTest {
    private val bank by lazy { bundled(RuntimeEnvironment.getApplication()) }
    private val size=deckSize(DeckInput())
    private fun Mind.quiz(q:Exercise,right:Boolean,at:Long)=after(record(q,Grade(if(right)100 else 0),9000,false,false,"Quiz",at))
    private fun Mind.swipe(q:Exercise,known:Boolean,at:Long,turned:Boolean=true)=after(card(q,known,turned,5000,false,at))

    @Test fun theStackFitsTheLearner() {
        val start=deckSize(DeckInput())
        check(start.size in 12..18) { "$start" }
        val steady=DeckInput(57,60,12,8,8,7.0,34)
        val weak=DeckInput(27,60,3,3,8,12.0,14)
        check(deckSize(steady).size>=34 && deckSize(weak).size<=10) { "${deckSize(steady)} ${deckSize(weak)}" }
        // It grows step by step but gives way at once.
        check(deckSize(steady.copy(last=15)).size==15+DECK_STEP)
        // Slow readers get no more than ten minutes.
        check(deckSize(steady.copy(seconds=30.0)).size==20)
        // More right answers, more days and more finished stacks never make it smaller.
        for(i in 0..60)for(d in 0..14)check(deckSize(DeckInput(i,60,d)).size<=deckSize(DeckInput(min(i+1,60),60,min(d+1,14))).size)
        for(i in 0..60)check(deckSize(DeckInput(i,60,i%15,i%9,8,5.0+i,i)).size in DECK_MIN..DECK_MAX)
    }

    @Test fun missedCardsReturnAndTheStackEnds() {
        val cards=bank.filter { it.isCard }.take(3).map { Drawn(it,Pull.FRESH,false,1.0) }
        if(cards.isEmpty())return
        var r=Run(cards,size,emptySet())
        r=r.swipe(false,1000);check(r.queue==listOf(1,2,0) && r.seen==1 && r.known==0)
        r=r.swipe(true,1000).swipe(true,1000);check(r.queue==listOf(0) && r.again && r.known==2)
        // Alone on the table there is no distance left that would make a repeat useful.
        check(!r.returns && r.swipe(false,1000).done)
        var all=Run(cards,size,emptySet())
        var n=0
        while(!all.done) { all=all.swipe(false,90_000);n++ }
        check(n<=3*Run.ROUNDS && all.known==0 && all.seen==3 && all.ms==n*CARD_LONGEST)
    }

    /** What goes well in the quiz stays away from the cards, and what goes wrong there comes. */
    @Test fun quizAndCardsShareOneMemory() {
        if(bank.isEmpty())return
        val cards=bank.filter { it.isCard && it.subject=="Netzwerke" && !it.lookup }
        val good=cards.take(6)
        val bad=cards.takeLast(6)
        var mind=Mind(bank,emptyList())
        var at=100*DAY
        for(round in 0..2) { for(q in good){ at+=60_000;mind=mind.quiz(q,true,at) };at+=3*DAY }
        for(q in bad){ at+=60_000;mind=mind.quiz(q,false,at) }
        at+=DAY
        val picks=mind.deal(setOf("Netzwerke"),size,at)
        val ids=picks.map { it.q.family }
        check(bad.all { it.family in ids }) { "$ids" }
        check(good.none { it.family in ids }) { "$ids" }
        check(picks.filter { it.pull==Pull.SLIP }.size==6 && picks.map { it.q.family }.distinct().size==picks.size)
        check(picks.all { it.q.subject=="Netzwerke" })
        // A weak module sends more of its terms than a strong one.
        val trouble=mind.trouble()
        check(trouble.getValue(bad.first().home)>=trouble.getValue(good.first().home))
        // A known card pushes the term away in the quiz as well, but it does not settle the slip there.
        val before=mind.brain.trace(bad[0].family)!!
        val after=mind.swipe(bad[0],true,at)
        check(after.brain.trace(bad[0].family)!!.let { it.due>before.due && it.stability>before.stability })
        check(bad[0].family in after.struggles && after.last[bad[0].id]!!.points==0)
        // Right after the card a question proves nothing.
        check(after.record(bad[0],Grade(100),5000,false,false,"Quiz",at+60_000).retry)
        // Replaying the log gives the same memory.
        val replay=Mind(bank,after.history)
        check(replay.brain.traces()==after.brain.traces() && replay.brain.trust.factor==after.brain.trust.factor)
    }

    /** Who claims to know what the quiz then disproves gets the cards back sooner. */
    @Test fun aGenerousVerdictCountsForLess() {
        if(bank.isEmpty())return
        val cards=bank.filter { it.isCard && !it.lookup }.take(80)
        fun learner(honest:Boolean):Mind {
            var m=Mind(bank,emptyList())
            var at=100*DAY
            for(q in cards.take(40)) { at+=20_000;m=m.swipe(q,true,at) }
            at+=DAY
            for(q in cards.take(40)) { at+=20_000;m=m.quiz(q,honest,at) }
            return m
        }
        val honest=learner(true)
        val generous=learner(false)
        check(honest.brain.trust.factor>.95 && generous.brain.trust.factor==Trust.LOW && generous.brain.trust.n==40)
        val now=honest.history.last().at+DAY
        val q=cards.last()
        check(honest.brain.schedule(q,now,3,100,true).stability>1.5*generous.brain.schedule(q,now,3,100,true).stability)
        // A card swiped without turning it was not checked and is graded lower.
        check(cardGrade(true,false,3000,null)==2 && cardGrade(true,true,3000,null)==3 && cardGrade(false,true,3000,null)==1)
        check(cardGrade(true,true,20_000,5.0)==2 && cardGrade(true,true,200_000,5.0)==3)
    }

    /** Every term is asked both ways, naming it more often, and the weaker direction gets more room. */
    @Test fun bothDirectionsAreAsked() {
        if(bank.isEmpty())return
        val cards=bank.filter { it.isCard }
        // No meaning contains its own term, so every card can be turned round.
        for(q in cards)check(!Regex("(?<!\\p{L})"+Regex.escape(q.solution)+"(?!\\p{L})",RegexOption.IGNORE_CASE).containsMatchIn(q.sides().first)) { q.solution }
        fun Mind.swipe(q:Exercise,known:Boolean,at:Long,naming:Boolean)=after(card(q,known,true,5000,false,at,naming))
        val now=100*DAY
        // Some of the very first cards already open with the meaning.
        val first=(0 until 40).flatMap { Mind(bank,emptyList()).deal(setOf("Netzwerke"),size,now,seed=it) }
        check(first.count { it.reverse }/first.size.toDouble() in .2..(.4)) { "${first.count { it.reverse }} von ${first.size}" }
        // Over time a term turns up both ways, about three times out of five to be named.
        val s=Sides()
        val asked=List(10) { i->s.naming(.6,i>0,false,.9f).also { s.book(it,true) } }
        check(!asked[0] && asked[1] && asked.count { it } in 5..6) { "$asked" }
        // A term that can't be named comes back that way. After two misses in a row the easier way comes in between.
        s.book(true,false);check(s.naming(.4,true,false,0f) && !s.naming(.4,true,true,0f))
        s.book(true,false);check(!s.naming(.4,true,false,0f))
        s.book(false,true);check(s.naming(.4,true,true,0f))
        // Right answers in the quiz don't hide that a term could not be named.
        val set=cards.filter { it.subject=="Netzwerke" }.take(20)
        var m=Mind(bank,emptyList())
        var at=now
        for(q in set) { at+=20_000;m=m.swipe(q,true,at,false) }
        val before=m.ways.share
        at+=DAY
        for((i,q) in set.withIndex()) { at+=20_000;m=m.swipe(q,i%3!=0,at,true) }
        check(before>.6 && m.ways.share>before && !m.ways.hard) { "$before ${m.ways}" }
        for(i in 0 until 20 step 3)m=m.after(m.record(set[i],Grade(100),9000,false,false,"Quiz",at+DAY+i*20_000L))
        val again=m.deal(setOf("Netzwerke"),size.copy(size=40),at+3*DAY)
        check((0 until 20 step 3).all { i->again.any { it.q.family==set[i].family && it.reverse } })
        at+=4*DAY
        for(q in set) { at+=20_000;m=m.swipe(q,true,at,true) }
        check(m.sides().getValue(set[0].family).let { it.names==true && it.named==2 && it.explained==1 })
        check(m.history.count { it.card }==60 && m.last.values.none { it.card } && Origin.of(NAMING)==Origin.CARDS)
    }

    /** The cards lean towards the weaker direction little by little, and turn back while it is too hard. */
    @Test fun theWeakerDirectionIsSteeredGently() {
        check(Ways().let { it.target==it.share } && Ways().share==Ways.MIDDLE)
        // The lean grows with the distance as long as enough goes right, and gives way below that.
        check(Ways(.9,.75,40,40,.75).target>Ways(.8,.75,40,40,.75).target)
        check(Ways(.9,.6,40,40,.6).target>.8 && Ways(.9,.3,40,40,.3).target<Ways.MIDDLE && Ways(.3,.9,40,40,.3).target>Ways.MIDDLE)
        var last=1.0
        for(k in 60 downTo 20) { val x=Ways(.9,k/100.0,40,40,k/100.0).target;check(x<=last+.011) { "$k" };last=x }
        if(bank.isEmpty())return
        // A learner who explains nine of ten terms and at first names only a fifth, but gets better with every one that is asked.
        val cards=bank.filter { it.isCard }
        for(seed in 0 until 5) {
            val dice=Random(seed)
            var m=Mind(cards,emptyList())
            var skill=.2
            val shares=ArrayList<Double>()
            val felt=ArrayList<Double>()
            for(day in 0 until 40) {
                var at=(100L+day)*DAY
                val picks=m.deal(setOf("Netzwerke","BWL"),size.copy(size=15),at,seed=day)
                var hits=0
                for(c in picks) {
                    at+=20_000
                    val known=dice.nextDouble()<if(c.reverse)skill else .9
                    if(known)hits++
                    if(c.reverse)skill=min(.85,skill+.004)
                    m=m.after(m.card(c.q,known,true,5000,false,at,c.reverse))
                }
                shares+=m.ways.share;felt+=hits/picks.size.toDouble()
            }
            println("Richtungen $seed: Nennen "+shares.filterIndexed { i,_->i%5==4 }.joinToString { "%.2f".format(it) }+" · richtig "+felt.chunked(5).joinToString { "%.2f".format(it.average()) })
            check(shares.take(10).min()<.55 && shares.max()>.65) { "$shares" }
            check(shares.zipWithNext().all { (a,b)->abs(a-b)<.15 }) { "$shares" }
            check(felt.chunked(5).all { it.average()>.45 }) { "$felt" }
        }
    }

    @Test fun theLogSurvivesASave() {
        val m=Meta().filed(DeckLog(5,20,20,15,90_000,true,listOf("BWL"))).filed(DeckLog(6,20,3,1,9_000,false))
        check(m.deckCount==1 && m.decks.size==2)
        check(decode(Save(meta=m).json()).meta==m)
    }

    private enum class Rule(val label:String) { APP("Allgorithmus"), LEITNER("Leitner-Kasten"), RANDOM("Zufall") }
    /**
     * Learners who only use cards, one stack of twenty a day. They forget by a half-life or by FSRS with a third of the average stability, judge
     * themselves too kindly in one of ten cases, and only the choice of the cards differs. It is a model, not a study.
     */
    @Test fun theStackBeatsSimpleRules() {
        if(bank.isEmpty())return
        val cards=bank.filter { it.isCard && it.exam=="AP1" }
        for(days in listOf(50,120)) {
            val totals=HashMap<Rule,Double>()
            for(fsrs in listOf(false,true)) {
                val results=Rule.entries.toList().parallelStream().map { rule->rule to (0 until 12).map { seed->simulate(cards,rule,fsrs,seed,days) }.average() }.toList().toMap()
                for((rule,x) in results) { println("Kartensimulation $days Tage, ${if(fsrs)"FSRS, ein Drittel" else "Halbwertszeit"}, ${rule.label}: ${"%.1f".format(x)} von ${cards.size} Begriffen gewusst");totals.merge(rule,x,Double::plus) }
            }
            // One kind of learner can suit a simple rule, as in LearningOutcomeTest. Over both kinds the deck is ahead.
            for(rule in listOf(Rule.LEITNER,Rule.RANDOM))check(totals.getValue(Rule.APP)>totals.getValue(rule)) { "$days $totals" }
        }
    }
    private val perDay=20
    /** Another group of learners than the one the shares in the deck were chosen with. */
    private val group=4_000
    private fun simulate(cards:List<Exercise>,rule:Rule,fsrs:Boolean,seed:Int,length:Int):Double {
        val dice=Random(group+seed)
        val half=HashMap<String,Double>()
        val state=HashMap<String,Pair<Double,Double>>()
        val last=HashMap<String,Long>()
        fun recall(f:String,now:Long)=last[f]?.let { l-> val d=(now-l)/DAY.toDouble();if(fsrs)Fsrs.retrievability(d,state.getValue(f).first/3) else 2.0.pow(-d/half.getValue(f)) } ?: 0.0
        fun prior(q:Exercise)=if(hash(q.family.hashCode() and 0xfff,group+seed)<.18f).8 else .05
        fun study(q:Exercise,known:Boolean,now:Long) {
            val f=q.family;val r=recall(f,now);val g=if(known)3 else 1
            state[f]=state[f]?.let { Fsrs.next(it.first,it.second,(now-last.getValue(f))/DAY.toDouble()*3,g) } ?: Fsrs.first(g)
            half[f]=half[f]?.let { if(known)min(365.0,it*(1.6+3*(1-r))) else max(1.0,it*.45) } ?: if(known)10.0 else 4.0
            last[f]=now
        }
        var mind=Mind(cards,emptyList())
        var meta=Meta()
        val days=HashSet<Long>()
        val box=HashMap<String,Int>();val due=HashMap<String,Long>()
        val fresh=cards.shuffled(Random(group+seed)).toMutableList()
        for(day in 101L..100L+length) {
            var now=day*DAY+DAY/2
            days+=day
            val size=deckSize(mind.deckInput(meta,days,day)).copy(size=perDay)
            // The choice alone is compared, so the size is the same for every rule.
            val dealt=mind.deal(emptySet(),size,now,seed=day.toInt())
            val stack=when(rule) {
                Rule.APP->dealt.map { it.q }
                Rule.RANDOM->cards.shuffled(dice).take(size.size)
                Rule.LEITNER->due.filter { it.value<=now }.keys.sortedBy { due[it] }.take(size.size).map { f->cards.first { it.family==f } }
                    .let { it+List(min(size.size-it.size,fresh.size)) { fresh.removeAt(0) } }
            }
            var known=0
            for(q in stack) {
                now+=8000
                val truth=dice.nextDouble()<max(prior(q),recall(q.family,now))
                val said=truth || dice.nextDouble()<.1
                if(said)known++
                study(q,truth,now)
                mind=mind.after(mind.card(q,said,true,8000,false,now))
                val b=if(said)min(5,(box[q.family] ?: 0)+1) else 1
                box[q.family]=b;due[q.family]=now+(1L shl (b-1))*DAY-DAY/4
            }
            meta=meta.filed(DeckLog(now,stack.size,stack.size,known,stack.size*8000L,true))
        }
        val exam=(114L+length)*DAY
        return cards.sumOf { max(prior(it),recall(it.family,exam)) }
    }
}
