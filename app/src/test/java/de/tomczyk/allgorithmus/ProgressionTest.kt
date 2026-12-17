package de.tomczyk.allgorithmus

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
    @Test fun stageAndBossCapacity() {
        for(i in 1..13) {
            val f=Flight(i,Pilot.LUNA,i,mix=0)
            for(w in f.map.worlds) {
                check(!w.advanced!! && f.stage.accepts(w.kind))
                if(i<=3)check(w.kind==Kind.SINGLE)
                if(i<9)check(Moon.RUSH !in w.moons)
                if(i<7)check(Moon.LAB !in w.moons)
                if(i<6)check(Moon.ECHO !in w.moons)
            }
            check((f.seconds(card,false)>0)==(i>=9))
            if(i<10)check(!f.map.hole)
            val picked=card.copy(kind=Kind.SINGLE,options=listOf("a","b","c","d"),right=setOf(2))
            val choices=choicesFor(picked,i,f.stage.choices)
            check(2 in choices && choices.distinct().size==min(i+1,4))
        }
        for(hole in listOf(true,false)) {
            var f=(0..2000).asSequence().map {Flight(it,Pilot.LUNA,11,capacity=12)}.first {it.map.hole==hole}
            f=f.copy(trail=f.map.worlds.indices.associateWith {-1}).challenge(f.map.suns.first())
            val lost=f.copy(hp=5).resolve(card,false,false,2000,f.count-1,0,false).flight
            check(!lost.cleared && lost.capacity==12)
            repeat(f.count) { i->f=f.resolve(card,true,true,2000,i,i,false).flight }
            val slots=if(hole)15 else 13
            check(f.capacity==slots && f.jump().capacity==slots)
            check(runCatching{f.resolve(card,true,true,2000,0,0,false)}.isFailure)
            val shop=Flight(8,Pilot.BIT,capacity=slots,bag=(0..5).toList()).enter(0)
            check(shop.buy(shop.offers.first()).bag.size==7)
        }
    }
    @Test fun learningBroadensBeforeRemediation() {
        val bank=List(1300){i->card.copy(id="q$i",subject="F${i%6}",topic="T${i%42}",family="U$i",skill="K$i",exam=if(i<700)"AP1" else "AP2")}
        fun at(n:Int):Mind {
            val attempts=bank.take(n).mapIndexed {i,q->Attempt(q.id,DAY,if(i%3==0)0 else 100,5000,false,false,.8,2*DAY,"Reise")}
            return Mind(bank,attempts)
        }
        for(n in listOf(0,60,240,400)) {
            val brain=at(n)
            val plan=brain.plan(bank,20,45,5*DAY,course=true)
            check(plan.distinctBy {it.id}.size==20)
            val upper=plan.count {it.exam!="AP1"}
            check(abs(upper-brain.advancedPercent*.20)<=1)
            if(n<=60)check(upper==0 && plan.count {it.id in brain.last}<=4 && plan.map {it.subject}.distinct().size==6)
            if(n==400)check(upper==13 && brain.reviewPercent==65)
        }
        val errors=List(4){i->Attempt("q0",(402+i)*DAY,0,3000,true,false,.8,(403+i)*DAY,"Quiz")}
        val trained=Mind(bank,at(400).history+errors)
        val planned=trained.plan(bank,10,5,500*DAY)
        check(planned.first {it.id in trained.last}.id=="q0")
        check(planned.count {it.id in trained.last} in 6..7)
        check(Mind(bank,List(100){errors.first()}).ap1Breadth==1)
    }
    @Test fun noWaveOrOrbitDiscontinuity() {
        for(x in 0..50)check(abs(echoWave(x.toFloat(),0f)-echoWave(x.toFloat(),(2*PI).toFloat()))<.00001f)
        for(pt in orbits(13,847)) {
            check(abs(pt.xAt(pt.current(1f))-pt.x)<.00001f && abs(pt.yAt(pt.current(1f))-pt.y)<.00001f)
            check(hypot(pt.xAt(pt.current(.5f))-pt.x,pt.yAt(pt.current(.5f))-pt.y)>.3f)
        }
    }
    @Test fun celestialNamesUseOneStylePerSystem() {
        val seen=hashSetOf<NameStyle>()
        repeat(450){idx->
            val seed=(idx-225)*14627
            val sector=1+idx%57
            val system=galaxy(seed,sector)
            check(galaxy(seed,sector)==system)
            check(system.sunNames.keys==system.suns.toSet())
            check(system.worlds.all {it.moonNames.size==it.moons.size})
            val names=listOf(system.name)+system.sunNames.values+system.worlds.flatMap {listOf(it.name)+it.moonNames}
            check(names.size==names.toSet().size)
            val style=system.nameStyle
            seen+=style
            for(name in names)check(when(style) {
                NameStyle.LATIN,NameStyle.WORDPLAY->name.matches(Regex("[A-Za-zÄÖÜäöüß]+"))
                NameStyle.CALL_SIGN->name.matches(Regex("[A-Z]{2}-[0-9]{2,3}"))
                NameStyle.ASCII->name.matches(Regex("\\([o^>T*x=\\-][_~.=v][o^<T*x=\\-]\\)"))
                else->name.replace(Regex(style.symbols.joinToString("|",transform=Regex::escape)),"").isEmpty()
            }){"$style: $name"}
        }
        check(seen==NameStyle.entries.toSet())

        val old=Flight(12,Pilot.VEGA,5,mix=-1)
        check(old.map.worlds.all {it.name.all(Char::isLetter)})
        check(old.map.sunNames.keys==old.map.suns.toSet())
    }
    @Test fun exactLocalRanking() {
        val f=Flight(42,Pilot.LUNA,score=java.math.BigInteger.ONE.shiftLeft(1024))
        val one=ranked(emptyList(),f,0)
        check(ranked(one,f,30)==one)
        val better=ranked(one,f.copy(score=f.score+1.toBigInteger()),40)
        check(better.size==1 && better.first().points>one.first().points)
        val result=(1..50).fold(better){scores,i->ranked(scores,Flight(42,Pilot.BIT,score=i.toBigInteger()),i.toLong())}
        check(result.size==30 && result[1].points==50.toBigInteger() && result.first()==better.first())
    }
}
