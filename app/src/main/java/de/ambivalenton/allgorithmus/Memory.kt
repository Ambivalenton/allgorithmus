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
    const val RETENTION=0.9
    private val decay=-w[20]
    private val factor=0.9.pow(1/decay)-1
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

/** Memory of one exercise family. Variants of the same concept share it. */
data class Trace(val stability:Double,val difficulty:Double,val last:Long,val due:Long,
                 val reviews:Int,val lapses:Int,val rating:Int) {
    fun recall(now:Long)=Fsrs.retrievability((now-last)/DAY.toDouble(),stability)
}

/** Independent estimates before an answer. Values below zero mean "not available". */
data class Forecast(val mix:Double,val fsrs:Double,val elo:Double,val net:Double=-1.0)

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
    private var updates:Int
) {
    constructor():this(hashMapOf(),hashMapOf(),Rating(),hashMapOf(),hashMapOf(),hashMapOf(),formPrior.copyOf(),mixPrior.copyOf(),0)
    fun copy()=Brain(HashMap(traces),HashMap(seen),global.copy(),modules.mapValuesTo(hashMapOf()){it.value.copy()},
        skills.mapValuesTo(hashMapOf()){it.value.copy()},families.mapValuesTo(hashMapOf()){it.value.copy()},
        forms.copyOf(),mixer.copyOf(),updates)

    val familyCount get()=traces.size
    val observations get()=updates
    fun trace(family:String)=traces[family]
    fun lastSeen(id:String)=seen[id]
    fun traces():Map<String,Trace> =traces

    private fun prior(q:Exercise)=-.9+.55*(q.level-1)+(if(q.dossier!=null || "mehrstufig" in q.tags).35 else 0.0)
    private fun eloLogit(q:Exercise,written:Boolean)=(global.value+(modules[q.module]?.value ?: 0.0)+
        (skills[q.skill]?.value ?: 0.0)-(families[q.family]?.value ?: prior(q))+forms[form(q,written)]).coerceIn(-6.0,6.0)
    /** Recall from memory or solve it from general competence: p = 1 − (1 − ability) · (1 − 0.9 · R). */
    private fun structural(q:Exercise,now:Long,written:Boolean):Triple<Double,Double,Double> {
        val ability=sigmoid(eloLogit(q,written))
        val memory=traces[q.family]?.recall(now) ?: 0.0
        return Triple(1-(1-ability)*(1-.9*memory),ability,memory)
    }
    private fun features(q:Exercise,now:Long,written:Boolean):DoubleArray {
        val p=structural(q,now,written).first.coerceIn(.01,.99)
        return doubleArrayOf(1.0,logit(p),if(traces[q.family]==null)0.0 else 1.0,if(written)1.0 else 0.0)
    }
    fun forecast(q:Exercise,now:Long,written:Boolean,net:Double=-1.0):Forecast {
        val x=features(q,now,written)
        var z=0.0
        for(i in x.indices)z+=mixer[i]*x[i]
        val (_,ability,_)=structural(q,now,written)
        return Forecast(sigmoid(z),traces[q.family]?.recall(now) ?: -1.0,ability,net)
    }
    /** Ability of a module relative to the population prior, with evidence count. */
    fun ability(module:String)=modules[module]?.let { it.value to it.n } ?: (0.0 to 0)

    /** Simulates the memory after this answer without changing the model. */
    fun schedule(q:Exercise,now:Long,grade:Int,points:Int):Pair<Trace,Long> {
        val old=traces[q.family]
        val (s,d)=if(old==null)Fsrs.first(grade) else Fsrs.next(old.stability,old.difficulty,(now-old.last)/DAY.toDouble(),grade)
        val gap=when {
            grade==1->600_000L
            q.open && points<100->3_600_000L
            else->(Fsrs.interval(s)*DAY).toLong().coerceIn(DAY/2,365*DAY)
        }
        val trace=Trace(s,d,now,now+gap,(old?.reviews ?: 0)+1,(old?.lapses ?: 0)+(if(grade==1 && old!=null)1 else 0),grade)
        return trace to now+gap
    }

    fun observe(q:Exercise,a:Attempt) {
        val grade=if(a.grade in 1..4)a.grade else rating(a.points,a.aided,a.written,a.certainty,q.open)
        // Rapid repeats after the solution was shown, assisted and open answers do not move abilities.
        if(!a.retry && !a.aided && !q.open) {
            val y=if(a.points>=100)1.0 else 0.0
            val x=features(q,a.at,a.written)
            var z=0.0
            for(i in x.indices)z+=mixer[i]*x[i]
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
        // A repeat within minutes after the solution was shown is relearning, not a spaced review.
        if(!a.retry || traces[q.family]==null)traces[q.family]=schedule(q,a.at,grade,a.points).first
        seen[q.id]=a.at
    }

    /**
     * Picks a session: due families first (below the target retention), then new material in the
     * productive zone of roughly 60 to 90 percent predicted success. Every family appears once.
     * With an exam date [exam] less than [EXAM_WINDOW] days away, a memory that would fade below 95 % by exam day
     * is pulled forward, but only after at least 15 % of the time between its last review and the exam
     * has passed (spacing ridgeline after Cepeda et al. 2008), and never ahead of a review that is due. New material is interleaved across
     * topics and subjects instead of being blocked (Rohrer & Taylor 2007, Brunmair & Richter 2019).
     */
    fun plan(pool:List<Exercise>,count:Int,seed:Int,now:Long,recall:Boolean=false,
             weight:(Exercise)->Double={1.0},reviewShare:Double=.6,exam:(Exercise)->Long?={null}):List<Exercise> {
        if(pool.isEmpty() || count<=0)return emptyList()
        val rng=Random(seed)
        val due=ArrayList<Pair<Exercise,Double>>()
        val fresh=ArrayList<Pair<Exercise,Double>>()
        val waiting=ArrayList<Pair<Exercise,Double>>()
        for((family,items) in pool.groupBy { it.family }) {
            val t=traces[family]
            if(t==null) {
                val best=items.map { q->
                    val p=forecast(q,now,recall || !q.choice).mix
                    q to weight(q)*(.15+exp(-((p-.78)/.14).pow(2)))*(1+.08*rng.nextDouble())
                }.maxBy { it.second }
                fresh+=best
            } else {
                val q=items.minBy { (seen[it.id] ?: Long.MIN_VALUE/2)+rng.nextInt(1000) }
                val r=t.recall(now)
                val urgency=if(now>=t.due)1.15-r else examUrgency(t,now,exam(q))
                if(urgency>0)due+=q to weight(q)*urgency*(1+.35*min(t.lapses,5))*(1+.05*rng.nextDouble())
                else waiting+=q to r+rng.nextDouble()*.01
            }
        }
        due.sortByDescending { it.second }
        fresh.sortByDescending { it.second }
        waiting.sortBy { it.second }
        val n=min(count,pool.size)
        val reviews=min(due.size,max((n*reviewShare+rng.nextDouble()).toInt(),n-fresh.size))
        val news=min(fresh.size,n-reviews)
        val reviewLane=due.take(reviews).map { it.first }
        val newLane=interleaved(fresh,news)
        val chosen=ArrayList<Exercise>(n)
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
        /** Retention aimed for on exam day: higher than the everyday target of 90 %. */
        const val EXAM_RETENTION=.95
        /**
         * Days before an exam in which fading memories are pulled forward. Over 30 simulated learners a window of
         * 30 days crowded out due reviews and new material and cost half a point of exam knowledge.
         */
        const val EXAM_WINDOW=7
        /** Above zero when a memory would fall below [EXAM_RETENTION] on exam day and enough time has passed since its last review. */
        internal fun examUrgency(t:Trace,now:Long,examAt:Long?):Double {
            if(examAt==null || examAt<=now || examAt-now>EXAM_WINDOW*DAY)return 0.0
            val atExam=t.recall(examAt)
            if(atExam>=EXAM_RETENTION || now-t.last<.15*(examAt-t.last))return 0.0
            return .1*(1.0-atExam)
        }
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
