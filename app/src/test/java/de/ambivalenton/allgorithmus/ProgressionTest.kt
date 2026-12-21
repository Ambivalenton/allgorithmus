package de.ambivalenton.allgorithmus

import org.junit.Test
import kotlin.math.*

class ProgressionTest {
    private val card=Exercise("A","Test","Hardware","A01",2,"AP1","h","h","test",1,Kind.TERM,
        "Der ___","Arbeitsspeicher","RAM")
    @Test fun gradeBoundaries() {
        for(value in listOf("Arbeitsspeicher","Arbeitsspeihcer","Arbeitsspecher","Arbeitsspeixher","Arbeitsspeiicher"))
            check(evaluate(card,value).correct){value}
        check(!evaluate(card.copy(solution="IPv4"),"IPv6").correct)
        check(!evaluate(card.copy(solution="SELECT"),"DELETE").correct)
        check(!evaluate(card.copy(kind=Kind.NUMBER,solution="5412",unit="€"),"5292").correct)
        val pair=card.copy(kind=Kind.MULTI,options=listOf("FROM","GROUP BY","SELECT","WHERE"),
            right=setOf(0,1),criteria=listOf(listOf("FROM"),listOf("GROUP BY")))
        check(choiceReview(pair,"SELECT · GROUP BY").map {it.second}==listOf(false,true))
        check(evaluate(pair,"GROUP BY; FROM").correct && !evaluate(pair,"FROM;FROM").correct)
        val near=card.copy(kind=Kind.SINGLE,options=listOf("Router","Routen","DNS","Hub"),right=setOf(0),criteria=listOf(listOf("Router")))
        check(!evaluate(near,"Routen").correct)
    }
    @Test fun choicesKeepTheAnswerAndAStableOrder() {
        val picked=card.copy(kind=Kind.SINGLE,options=listOf("Router","Switch","Hub","Bridge","Repeater"),right=setOf(2))
        for(limit in 2..5)for(seed in 0..40) {
            val choices=choicesFor(picked,seed,limit)
            check(2 in choices && choices.distinct().size==minOf(limit,5) && choices==choicesFor(picked,seed,limit))
        }
        val letters=card.copy(kind=Kind.SINGLE,options=listOf("A","B","C","D"),right=setOf(1))
        check(choicesFor(letters,9,4)==listOf(0,1,2,3))
        val multi=card.copy(kind=Kind.MULTI,options=listOf("a","b","c","d"),right=setOf(0,3))
        check(choicesFor(multi,3,2).size==4)
    }
    @Test fun newMaterialStartsBroadAndDueMemoriesComeFirst() {
        val bank=List(1300){i->card.copy(id="q$i",subject="F${i%6}",topic="T${i%42}",family="U$i",skill="K$i",exam=if(i<700)"AP1" else "AP2")}
        fun at(n:Int):Mind {
            val attempts=bank.take(n).mapIndexed {i,q->Attempt(q.id,DAY,if(i%3==0)0 else 100,5000,false,false,2*DAY,"Reise")}
            return Mind(bank,attempts)
        }
        for(n in listOf(0,60,240,400)) {
            val brain=at(n)
            val plan=brain.plan(bank,20,45,5*DAY,course=true)
            check(plan.distinctBy {it.id}.size==20)
            val upper=plan.count {it.exam!="AP1"}
            check(abs(upper-brain.advancedPercent*.20)<=1)
            // Due memories come first, up to the announced share; at least every tenth card is new.
            val reviews=plan.count {it.id in brain.last}
            check(reviews<=(20*brain.reviewPercent/100.0).toInt()+1 && 20-reviews>=2){"$n: $reviews"}
            if(n>0)check(reviews>0){"$n: $reviews"}
            // A newcomer meets new material interleaved over all subjects.
            if(n==0)check(upper==0 && plan.map {it.subject}.distinct().size==6)
            if(n==60)check(upper==0)
            if(n==400)check(upper==13 && brain.reviewPercent==90)
        }
        val errors=List(4){i->Attempt("q0",(402+i)*DAY,0,3000,true,false,(403+i)*DAY,"Quiz")}
        val trained=Mind(bank,at(400).history+errors)
        val planned=trained.plan(bank,10,5,500*DAY)
        check(trained.struggles.first()=="U0" && trained.quick(bank,7,5,500*DAY).any { it.first.id=="q0" && it.second==Motive.SLIP })
        check(planned.count {it.id in trained.last} in 9..10)
        check(Mind(bank,List(100){errors.first()}).ap1Breadth==1)
    }
    @Test fun noWaveDiscontinuity() {
        for(x in 0..50)check(abs(echoWave(x.toFloat(),0f)-echoWave(x.toFloat(),(2*PI).toFloat()))<.00001f)
    }
}
