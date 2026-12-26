package de.ambivalenton.allgorithmus

import kotlin.math.*
import kotlin.random.Random

/**
 * Certainty-based marking after Gardner-Medwin: 1/2/3 points for a correct answer,
 * 0/−2/−6 for a wrong one. Honest uncertainty is never punished.
 */
enum class Certainty(val title:String,val hint:String,val right:Int,val wrong:Int) {
    UNSURE("Ahnung","Eher geraten",1,0),
    LIKELY("Ziemlich sicher","Ich denke schon",2,-2),
    SURE("Todsicher","Darauf wette ich",3,-6);
    val level get()=ordinal+1
    fun points(correct:Boolean)=if(correct)right else wrong
    companion object { fun of(level:Int)=entries.getOrNull(level-1) }
}

/**
 * FSRS-6 with the published default parameters (fsrs-rs, FSRS6_DEFAULT_PARAMETERS).
 * Ratings: 1 again, 2 hard, 3 good, 4 easy. Elapsed days are rounded like the reference.
 */
object Fsrs {
    val w=doubleArrayOf(0.212,1.2931,2.3065,8.2956,6.4133,0.8334,3.0194,0.001,1.8722,0.1666,0.796,
        1.4835,0.0614,0.2629,1.6483,0.6014,1.8729,0.5425,0.0912,0.0658,0.1542)
    const val S_MIN=0.0001
    const val S_MAX=36500.0
    /**
     * Chance of recall at which a memory comes up again. The syllabus is larger than the time before an exam, so the
     * last points of certainty cost more reviews than they are worth: with 90 % a learner met only two thirds of the
     * material in 90 days, with 80 % nearly all of it (LearningOutcomeTest, docs/lernen.md).
     */
    const val RETENTION=0.8
    internal val decay=-w[20]
    internal val factor=0.9.pow(1/decay)-1
    fun retrievability(days:Double,stability:Double)=(1+factor*max(0.0,days)/max(S_MIN,stability)).pow(decay)
    fun interval(stability:Double,retention:Double=RETENTION)=
        (max(S_MIN,stability)/factor*(retention.coerceIn(.0001,.9999).pow(1/decay)-1)).coerceIn(0.0,S_MAX)
    fun initStability(rating:Int)=w[rating.coerceIn(1,4)-1].coerceIn(S_MIN,S_MAX)
    fun initDifficulty(rating:Int)=w[4]-exp(w[5]*(rating.coerceIn(1,4)-1))+1
    private fun nextDifficulty(d:Double,rating:Int):Double {
        val next=d+(10-d)/9*(-w[6]*(rating-3))
        return (w[7]*initDifficulty(4)+(1-w[7])*next).coerceIn(1.0,10.0)
    }
    /** Returns (stability, difficulty) after a review [days] after the previous one. */
    fun next(stability:Double,difficulty:Double,days:Double,rating:Int):Pair<Double,Double> {
        val g=rating.coerceIn(1,4)
        val t=floor(max(0.0,days)+.5)
        val s=stability.coerceIn(S_MIN,S_MAX)
        val d=difficulty.coerceIn(1.0,10.0)
        val r=retrievability(t,s)
        val updated=when {
            t==0.0->{
                val inc=exp(w[17]*(g-3+w[18]))*s.pow(-w[19])
                s*(if(g>=2)max(1.0,inc) else inc)
            }
            g==1->min(w[11]*d.pow(-w[12])*((s+1).pow(w[13])-1)*exp((1-r)*w[14]),s/exp(w[17]*w[18]))
            else->s*(exp(w[8])*(11-d)*s.pow(-w[9])*(exp((1-r)*w[10])-1)*
                (if(g==2)w[15] else 1.0)*(if(g==4)w[16] else 1.0)+1)
        }
        return updated.coerceIn(S_MIN,S_MAX) to nextDifficulty(d,g)
    }
    fun first(rating:Int)=initStability(rating) to initDifficulty(rating).coerceIn(1.0,10.0)
}

/**
 * Maps one observed answer to an FSRS rating. Assisted or guessed hits stay "hard".
 * Without a stated certainty the response time stands in for it, after the response-time based
 * sequencing of Mettler, Massey and Kellman: a hit far beyond the expected time was hard work, a
 * written answer in well under half of it is fluent recall. [expected] is in seconds.
 */
fun rating(points:Int,aided:Boolean,written:Boolean,certainty:Int,open:Boolean,ms:Long=-1,expected:Int=0)=when {
    open->when { points>=100->3; points>=50->2; else->1 }
    points<100->1
    aided || certainty==1->2
    certainty==3 && written->4
    certainty>=2->3
    ms<=0 || expected<=0->3
    ms>expected*1600L->2
    written && ms<=expected*400L->4
    else->3
}
/** Seconds a learner may take for an exercise in the given answer form. Typing an answer to a choice task takes longer. */
fun expectedSeconds(q:Exercise,written:Boolean)=q.seconds+(if(written && q.choice)12 else 0)

/** Memory of one exercise family. Variants of the same concept share it. [soon] marks a short wait after a mistake. */
data class Trace(val stability:Double,val difficulty:Double,val last:Long,val due:Long,
                 val reviews:Int,val lapses:Int,val rating:Int,val soon:Boolean=false) {
    fun recall(now:Long)=Fsrs.retrievability((now-last)/DAY.toDouble(),stability)
    /** The same memory in a learner who keeps things [hold] times as long as the average. */
    internal fun held(hold:Double):Trace {
        val s=(stability*hold).coerceIn(Fsrs.S_MIN,Fsrs.S_MAX)
        return copy(stability=s,due=if(soon)due else last+pause(s))
    }
    companion object {
        internal fun pause(stability:Double)=(Fsrs.interval(stability)*DAY).toLong().coerceIn(DAY/2,365*DAY)
    }
}

/**
 * How long this learner keeps things compared with the average the FSRS parameters stand for. A grid of factors
 * from 1/16 to 16 collects the likelihood of every spaced answer; the estimate is the mean of the posterior, held near 1
 * until the answers say otherwise. One number needs far fewer answers than fitting all 21 parameters.
 */
internal class Hold(private val odds:DoubleArray=DoubleArray(SIZE) { -(ln(grid(it))/1.2).pow(2)/2 },var n:Int=0) {
    fun copy()=Hold(odds.copyOf(),n)
    val factor:Double by lazy {
        val top=odds.max()
        val w=odds.map { exp(it-top) }
        exp(w.indices.sumOf { w[it]*ln(grid(it)) }/w.sum())
    }
    /** The learner after one more spaced answer, [days] after the last one of a memory with average [stability]. */
    fun after(days:Double,stability:Double,guess:Double,correct:Boolean,weight:Double=1.0)=Hold(DoubleArray(SIZE) { i->
        // Even fresh memories slip now and then, and faded ones can still be worked out.
        val known=.15+.83*Fsrs.retrievability(days,stability*grid(i))
        val p=(guess+(1-guess)*known).coerceIn(.01,.99)
        odds[i]+weight*(if(correct)ln(p) else ln(1-p))
    },n+1)
    private companion object {
        const val SIZE=17
        fun grid(i:Int)=2.0.pow((i-SIZE/2)*.5)
    }
}

/** Chance to hit the right answer without knowing it. */
internal fun luck(q:Exercise,written:Boolean)=when {
    written || !q.choice->.02
    q.kind==Kind.MULTI->1/6.0
    q.kind==Kind.TRUTH->.5
    else->.25
}

/** Independent estimates before an answer. Values below zero mean "not available". */
data class Forecast(val mix:Double,val fsrs:Double,val elo:Double)

private class Rating(var value:Double=0.0,var n:Int=0) { fun copy()=Rating(value,n) }
private fun sigmoid(z:Double)=1/(1+exp(-z))
private fun logit(p:Double)=ln(p/(1-p))
private fun uncertainty(n:Int,alpha:Double)=alpha/(1+.06*n)

/** Answer form for calibration offsets: choice formats are easier than free recall. */
internal fun form(q:Exercise,written:Boolean)=when {
    q.kind==Kind.TEXT->5
    written && q.choice->4
    q.kind==Kind.NUMBER->3
    q.kind==Kind.TERM->2
    q.kind==Kind.MULTI->1
    else->0
}
private val formPrior=doubleArrayOf(1.15,.55,.1,-.15,-.45,-.8)

/**
 * The background learner: FSRS memory per family, a hierarchical Elo model for unseen material
 * and an online logistic mixer that calibrates both on the learner's own answers. Every
 * prediction is made before the outcome is known, so replaying the ledger is causal.
 */
class Brain private constructor(
    private val traces:HashMap<String,Trace>,
    private val seen:HashMap<String,Long>,
    private val global:Rating,
    private val modules:HashMap<String,Rating>,
    private val skills:HashMap<String,Rating>,
    private val families:HashMap<String,Rating>,
    private val forms:DoubleArray,
    private val mixer:DoubleArray,
    private var updates:Int,
    private var keep:Hold,
    /** Terms last swiped as known on a card that no real question has checked since. */
    private val claims:HashSet<String>,
    /** When a term was last shown on a card. */
    private val shown:HashMap<String,Long>,
    trust:Trust
) {
    /** How far the learner's own verdict on the cards can be trusted. */
    var trust=trust
        private set

    constructor():this(hashMapOf(),hashMapOf(),Rating(),hashMapOf(),hashMapOf(),hashMapOf(),formPrior.copyOf(),mixPrior.copyOf(),0,Hold(),hashSetOf(),hashMapOf(),Trust())
    fun copy()=Brain(HashMap(traces),HashMap(seen),global.copy(),modules.mapValuesTo(hashMapOf()){it.value.copy()},
        skills.mapValuesTo(hashMapOf()){it.value.copy()},families.mapValuesTo(hashMapOf()){it.value.copy()},
        forms.copyOf(),mixer.copyOf(),updates,keep.copy(),HashSet(claims),HashMap(shown),trust)

    /** How long this learner keeps things compared with the average, and the number of answers behind it. */
    val hold get()=keep.factor
    val holdEvidence get()=keep.n
    /** The general level on the scale of the tasks, 0 before the first answer, and the answers behind it. */
    val level get()=global.value
    val answers get()=global.n
    /** What the mixer multiplies with: a base, the estimate itself, a known term and a typed answer. */
    internal val blend get()=mixer.toList()
    /** How much easier an answer form is, see [form]. */
    internal fun offset(form:Int)=forms[form]
    /** The chance to solve a task never met, of difficulty [level] (1 to 5) and answer form [form], where a module lies [ahead] of the general level. */
    internal fun fresh(level:Int,form:Int,ahead:Double=0.0)=sigmoid(global.value+ahead-(-.9+.55*(level-1))+forms[form])
    fun trace(family:String)=traces[family]?.held(keep.factor)
    fun lastSeen(id:String)=seen[id]
    /** The solution stood on a card a few minutes ago, so an answer now proves nothing. */
    fun justShown(family:String,now:Long)=shown[family]?.let { now-it<600_000L }==true
    fun traces():Map<String,Trace> =traces.mapValues { it.value.held(keep.factor) }

    private fun prior(q:Exercise)=-.9+.55*(q.level-1)+(if(q.dossier!=null || "mehrstufig" in q.tags).35 else 0.0)
    private fun eloLogit(q:Exercise,written:Boolean)=(global.value+(modules[q.module]?.value ?: 0.0)+
        (skills[q.skill]?.value ?: 0.0)-(families[q.family]?.value ?: prior(q))+forms[form(q,written)]).coerceIn(-6.0,6.0)
    /** Recall from memory or solve it from general competence: p = 1 − (1 − ability) · (1 − 0.9 · R). */
    private fun structural(q:Exercise,now:Long,written:Boolean):Triple<Double,Double,Double> {
        val ability=sigmoid(eloLogit(q,written))
        val memory=trace(q.family)?.recall(now) ?: 0.0
        return Triple(1-(1-ability)*(1-.9*memory),ability,memory)
    }
    private fun features(q:Exercise,now:Long,written:Boolean):DoubleArray {
        val p=structural(q,now,written).first.coerceIn(.01,.99)
        return doubleArrayOf(1.0,logit(p),if(traces[q.family]==null)0.0 else 1.0,if(written)1.0 else 0.0)
    }
    fun forecast(q:Exercise,now:Long,written:Boolean):Forecast {
        val x=features(q,now,written)
        var z=0.0
        for(i in x.indices)z+=mixer[i]*x[i]
        val (_,ability,_)=structural(q,now,written)
        return Forecast(sigmoid(z),trace(q.family)?.recall(now) ?: -1.0,ability)
    }
    /** Ability of a module relative to the population prior, with evidence count. */
    fun ability(module:String)=modules[module]?.let { it.value to it.n } ?: (0.0 to 0)

    /** The memory after an answer, for an average learner. */
    private fun next(q:Exercise,now:Long,grade:Int,points:Int,card:Boolean=false):Trace {
        val old=traces[q.family]
        fun step(g:Int)=if(old==null)Fsrs.first(g) else Fsrs.next(old.stability,old.difficulty,(now-old.last)/DAY.toDouble(),g)
        val (full,d)=step(grade)
        // A term judged by the learner alone lasts as long as the verdict can be trusted: between "mühsam" and "gewusst".
        val s=if(card && grade==3)exp((1-trust.weight)*ln(step(2).first)+trust.weight*ln(full)) else full
        val short=when { grade==1->600_000L; q.open && points<100->3_600_000L; else->0L }
        return Trace(s,d,now,now+if(short>0)short else Trace.pause(s),(old?.reviews ?: 0)+1,
            (old?.lapses ?: 0)+(if(grade==1 && old!=null)1 else 0),grade,short>0)
    }
    /** Simulates the memory after this answer without changing the model. */
    fun schedule(q:Exercise,now:Long,grade:Int,points:Int,card:Boolean=false)=next(q,now,grade,points,card).held(keep.factor)

    /** A card moves the same memory as a question. Its weaker proof moves the abilities half as much and never the mixer. */
    private fun turn(q:Exercise,a:Attempt) {
        val known=a.points>=100
        val old=traces[q.family]
        shown[q.family]=a.at
        seen[q.id.task]=a.at
        if(a.retry && old!=null)return
        val (p,_,memory)=structural(q,a.at,true)
        val e=((if(known)trust.factor else 0.0)-p)*(1-.9*memory)*CARD
        val module=modules.getOrPut(q.module){Rating()}
        val skill=skills.getOrPut(q.skill){Rating()}
        val family=families.getOrPut(q.family){Rating(prior(q))}
        global.value+=uncertainty(global.n,.3)*e;global.n++
        module.value+=uncertainty(module.n,.5)*e;module.n++
        skill.value+=uncertainty(skill.n,.6)*e;skill.n++
        family.value-=uncertainty(family.n,.7)*e;family.n++
        val days=if(old==null)0.0 else (a.at-old.last)/DAY.toDouble()
        if(old!=null && days>=.25)keep=keep.after(days,old.stability,.02,known,CARD)
        traces[q.family]=next(q,a.at,a.grade,a.points,true)
        if(known)claims+=q.family else claims-=q.family
    }

    fun observe(q:Exercise,a:Attempt) {
        if(a.card){ turn(q,a);return }
        val grade=if(a.grade in 1..4)a.grade else rating(a.points,a.aided,a.written,a.certainty,q.open)
        // Rapid repeats after the solution was shown, assisted and open answers do not move abilities.
        if(!a.retry && !a.aided && !q.open) {
            val y=if(a.points>=100)1.0 else 0.0
            val x=features(q,a.at,a.written)
            var z=0.0
            for(i in x.indices)z+=mixer[i]*x[i]
            if(claims.remove(q.family))trust=trust.after(y>=1.0,sigmoid(z))
            val error=y-sigmoid(z)
            val rate=.06/(1+updates/150.0)+.006
            for(i in x.indices)mixer[i]+=rate*(error*x[i]-.002*(mixer[i]-mixPrior[i]))
            // Abilities learn from what memory does not already explain.
            val (p,_,memory)=structural(q,a.at,a.written)
            val e=(y-p)*(1-.9*memory)
            val module=modules.getOrPut(q.module){Rating()}
            val skill=skills.getOrPut(q.skill){Rating()}
            val family=families.getOrPut(q.family){Rating(prior(q))}
            global.value+=uncertainty(global.n,.3)*e;global.n++
            module.value+=uncertainty(module.n,.5)*e;module.n++
            skill.value+=uncertainty(skill.n,.6)*e;skill.n++
            family.value-=uncertainty(family.n,.7)*e;family.n++
            forms[form(q,a.written)]+=.02*e
            updates++
        }
        val old=traces[q.family]
        val days=if(old==null)0.0 else (a.at-old.last)/DAY.toDouble()
        if(old!=null && days>=.25 && !a.retry && !a.aided && !q.open)
            keep=keep.after(days,old.stability,luck(q,a.written),a.points>=100)
        // A repeat within minutes after the solution was shown is relearning, not a spaced review.
        if(!a.retry || old==null)traces[q.family]=next(q,a.at,grade,a.points)
        seen[q.id.task]=a.at
    }

    /** The chance to know the answer at [at] without guessing, if nothing more is studied until then. */
    fun knows(q:Exercise,at:Long):Double {
        // Without evidence most of the syllabus is still unknown, so the prior ability counts only in part.
        val ability=sigmoid(eloLogit(q,true))
        val met=trace(q.family) ?: return UNSEEN*ability
        return 1-(1-UNSEEN*ability)*(1-met.recall(at))
    }
    /** What one more answer [now] adds to the knowledge on exam day [at]. */
    internal fun gain(q:Exercise,now:Long,at:Long):Double {
        val days=(at-now)/DAY.toDouble()
        val hold=keep.factor
        val raw=traces[q.family]
        if(raw==null) {
            val p=forecast(q,now,!q.choice).mix
            return UNSEEN*(p*Fsrs.retrievability(days,Fsrs.first(3).first*hold)+(1-p)*Fsrs.retrievability(days,Fsrs.first(1).first*hold))
        }
        val gone=(now-raw.last)/DAY.toDouble()
        val r=Fsrs.retrievability(gone,raw.stability*hold)
        val hit=Fsrs.next(raw.stability,raw.difficulty,gone,3).first*hold
        val miss=Fsrs.next(raw.stability,raw.difficulty,gone,1).first*hold
        return r*Fsrs.retrievability(days,hit)+(1-r)*Fsrs.retrievability(days,miss)-Fsrs.retrievability(gone+days,raw.stability*hold)
    }

    /**
     * Picks a session. Far from an exam, memories that faded to the target retention come first, the most
     * promising ones ahead; the rest is new material in the productive zone of roughly 60 to 90 percent predicted
     * success. In the last [EXAM_WINDOW] days before [exam] every question competes by what it adds to the
     * knowledge on exam day. Every family appears once, and topics are interleaved instead of blocked
     * (Rohrer & Taylor 2007, Brunmair & Richter 2019).
     */
    fun plan(pool:List<Exercise>,count:Int,seed:Int,now:Long,recall:Boolean=false,
             weight:(Exercise)->Double={1.0},reviewShare:Double=REVIEW_SHARE,exam:(Exercise)->Long?={null}):List<Exercise> {
        if(pool.isEmpty() || count<=0)return emptyList()
        val rng=Random(seed)
        val due=ArrayList<Pair<Exercise,Double>>()
        val fresh=ArrayList<Pair<Exercise,Double>>()
        val waiting=ArrayList<Pair<Exercise,Double>>()
        val final=ArrayList<Pair<Exercise,Double>>()
        for((family,items) in pool.groupBy { it.family }) {
            val t=trace(family)
            val q=if(t==null)items.map { q->
                val p=forecast(q,now,recall || !q.choice).mix
                q to weight(q)*(.15+exp(-((p-.78)/.14).pow(2)))*(1+.08*rng.nextDouble())
            }.maxBy { it.second } else items.minBy { (seen[it.id] ?: (Long.MIN_VALUE/2))+rng.nextInt(1000) } to t.recall(now)
            val at=exam(q.first)
            val rested=t==null || now>=t.due || now-t.last>=DAY/3
            when {
                at!=null && at>now && at-now<=EXAM_WINDOW*DAY && rested->final+=q.first to weight(q.first)*gain(q.first,now,at)*(1+.05*rng.nextDouble())
                t==null->fresh+=q
                now>=t.due->due+=q.first to weight(q.first)*(.2+q.second)*(1+.05*rng.nextDouble())
                else->waiting+=q.first to q.second+rng.nextDouble()*.01
            }
        }
        due.sortByDescending { it.second }
        fresh.sortByDescending { it.second }
        waiting.sortBy { it.second }
        final.sortByDescending { it.second }
        val n=min(count,pool.size)
        val urgent=interleaved(final,min(final.size,n))
        val rest=n-urgent.size
        // Who keeps things longer needs fewer reviews, which leaves more room for new material.
        // Without spaced answers there is nothing to go by yet, so reviews keep their full share.
        // The same goes once only plain glossary terms are new: they must not crowd out what the exam asks.
        val freed=if(fresh.any { !it.first.lookup })FREED else 0.0
        val share=reviewShare-freed*((ln(keep.factor/HOLD_SHORT)/ln(HOLD_LONG/HOLD_SHORT)).coerceIn(0.0,1.0))*keep.n/(keep.n+30)
        val reviews=min(due.size,max((rest*share+rng.nextDouble()).toInt(),rest-fresh.size)).coerceAtMost(rest)
        val news=min(fresh.size,rest-reviews)
        val reviewLane=due.take(reviews).map { it.first }
        val newLane=interleaved(fresh,news)
        val chosen=ArrayList<Exercise>(n)
        chosen+=urgent
        val total=reviewLane.size+newLane.size
        var a=0
        var b=0
        for(i in 0 until total) {
            val review=(i+1)*reviewLane.size/total>i*reviewLane.size/total
            if(review && a<reviewLane.size || b>=newLane.size)chosen+=reviewLane[a++] else chosen+=newLane[b++]
        }
        // Not enough distinct families: refresh the weakest waiting memories, then allow variants.
        val ids=chosen.mapTo(hashSetOf()) { it.id }
        val families=chosen.mapTo(hashSetOf()) { it.family }
        for((q,_) in waiting+due.drop(reviews)+fresh.drop(news)) {
            if(chosen.size>=n)break
            if(families.add(q.family)){chosen+=q;ids+=q.id}
        }
        for(q in pool.shuffled(rng)) {
            if(chosen.size>=n)break
            if(ids.add(q.id))chosen+=q
        }
        return variedQuestions(chosen,n)
    }

    companion object {
        private val mixPrior=doubleArrayOf(0.0,1.0,0.0,0.0)
        /** Share of the estimated ability that counts as knowledge before a concept was ever practised. */
        private const val UNSEEN=.7
        /** How much a self-judged card counts next to a checked answer. */
        private const val CARD=.5
        /** Share of the reviews that turns into new material as the personal memory factor goes from short to long. */
        private const val FREED=.5
        private const val HOLD_SHORT=.12
        private const val HOLD_LONG=.35
        /** Days before an exam in which every question is chosen for exam day alone. */
        const val EXAM_WINDOW=10
        /**
         * Greedy selection with diminishing returns per topic and subject: the best candidates come
         * first, but a second card of the same topic has to be clearly better than a fresh topic.
         */
        internal fun interleaved(ranked:List<Pair<Exercise,Double>>,count:Int):List<Exercise> {
            val pool=ranked.take(max(count*4,count+8)).toMutableList()
            val topics=hashMapOf<String,Int>()
            val subjects=hashMapOf<String,Int>()
            val chosen=ArrayList<Exercise>(count)
            while(chosen.size<count && pool.isNotEmpty()) {
                val i=pool.indices.maxBy { k->
                    val q=pool[k].first
                    pool[k].second/(1+.6*(topics[q.topic] ?: 0)+.3*(subjects[q.subject] ?: 0))
                }
                val q=pool.removeAt(i).first
                chosen+=q
                topics.merge(q.topic,1,Int::plus)
                subjects.merge(q.subject,1,Int::plus)
            }
            return chosen
        }
        fun replay(byId:Map<String,Exercise>,log:List<Attempt>)=Brain().also { brain->
            for(a in log)byId[a.id]?.let { brain.observe(it,a) }
        }
    }
}

/** Exam dates as epoch days. Zero means "not set". */
data class Goals(val ap1:Long=0,val ap2:Long=0) {
    fun next(today:Long)=listOf("AP1" to ap1,"AP2" to ap2).filter { it.second>=today }.minByOrNull { it.second }
    /** The exam day an exercise prepares for, if it still lies ahead. AP1 content stops counting after AP1. */
    fun examDay(q:Exercise,today:Long)=(if(q.exam=="AP1")ap1 else ap2).takeIf { it>0 && it>=today }
    /** Practice weight of an exercise for the next exam. Empty goals keep every area equal. */
    fun weight(q:Exercise,today:Long):Double {
        val upcoming=next(today) ?: return 1.0
        val days=(upcoming.second-today).toDouble()
        val urgency=1+2*exp(-days/30)
        val first=q.exam=="AP1"
        return when(upcoming.first) {
            "AP1"->if(first)urgency else .45
            else->when {
                first->.55
                q.exam=="Projekt"->.8*urgency
                else->urgency
            }
        }
    }
}

/** Forecast quality of one model on the attempts where it made a prediction. */
data class Quality(val model:String,val n:Int,val logLoss:Double,val brier:Double,val auc:Double,val ece:Double,
                   val bins:List<Triple<Double,Double,Int>>)
fun quality(model:String,pairs:List<Pair<Double,Double>>):Quality {
    val data=pairs.filter { it.first in 0.0..1.0 }
    if(data.isEmpty())return Quality(model,0,Double.NaN,Double.NaN,Double.NaN,Double.NaN,emptyList())
    var loss=0.0
    var brier=0.0
    for((p,y) in data) {
        val q=p.coerceIn(1e-4,1-1e-4)
        loss-=y*ln(q)+(1-y)*ln(1-q)
        brier+=(p-y)*(p-y)
    }
    // Mann-Whitney rank statistic with averaged ties.
    val sorted=data.sortedBy { it.first }
    val ranks=DoubleArray(sorted.size)
    var i=0
    while(i<sorted.size) {
        var j=i
        while(j+1<sorted.size && sorted[j+1].first==sorted[i].first)j++
        val average=(i+j)/2.0+1
        for(k in i..j)ranks[k]=average
        i=j+1
    }
    val positives=sorted.count { it.second>=.5 }
    val negatives=sorted.size-positives
    val auc=if(positives==0 || negatives==0)Double.NaN else {
        val sum=sorted.indices.filter { sorted[it].second>=.5 }.sumOf { ranks[it] }
        (sum-positives*(positives+1)/2.0)/(positives.toDouble()*negatives)
    }
    val bins=(0 until 10).map { b->
        val inside=data.filter { min(9,(it.first*10).toInt())==b }
        Triple(inside.map { it.first }.average(),inside.map { it.second }.average(),inside.size)
    }
    val ece=bins.filter { it.third>0 }.sumOf { it.third*abs(it.first-it.second) }/data.size
    return Quality(model,data.size,loss/data.size,brier/data.size,auc,ece,bins)
}
