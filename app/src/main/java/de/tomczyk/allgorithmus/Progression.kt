package de.tomczyk.allgorithmus

import kotlin.random.Random

/** Stage governs input and pressure. Curriculum progression is independent of the player's score. */
data class Stage(val sector:Int) {
    val choices=when(sector){1->2;2->3;else->4}
    val gaps=sector>=4
    val pairs=sector>=5
    val writing=sector>=6
    val numbers=sector>=7
    val clock=sector>=9
    val rules=sector>=10
    val maxLevel=when {sector<=2->1;sector<=6->2;else->3}
    val label get()=when {
        sector<4->"$choices Optionen"
        sector==4->"Lücken"
        sector==5->"Doppelte Treffer"
        sector==6->"Freie Eingabe"
        sector<9->"Rechenaufträge"
        sector==9->"Erster Countdown"
        else->"Bossregeln aktiv"
    }
    fun accepts(kind:Kind)=when(kind){
        Kind.SINGLE->true
        Kind.TERM->gaps
        Kind.MULTI->pairs
        Kind.NUMBER->numbers
        Kind.TEXT->false
    }
    fun forced(i:Int,seed:Int):Boolean {
        if(!writing)return false
        if(sector==6)return i==1 && seed.mod(3)==0
        return Random(seed+17*i).nextInt(100)<(12+(sector-7)*4).coerceIn(12,85)
    }
}

internal fun choicesFor(q:Exercise,seed:Int,limit:Int):List<Int> {
    val rng=Random(seed xor q.id.hashCode())
    val shuffled=q.options.indices.shuffled(rng)
    val ids=if(limit<shuffled.size && q.kind==Kind.SINGLE)
        (q.right.toList()+shuffled.filterNot {it in q.right}.take(limit-1)).shuffled(rng)
    else shuffled
    return if(q.options.any {it.length==1 && it[0] in 'A'..'D'})ids.sorted() else ids
}

val earlySubjects=listOf(5,8,6,11,3,9)
val earlyRivals=listOf(1,2,3,4,5,6,7,11,12,26,27)
internal fun nextSystem(seed:Int,sector:Int,mix:Int,base:SystemMap):SystemMap {
    val stage=Stage(sector)
    val r=Random(seed.toLong()*413+sector*27539)
    val rate=if(sector<=3)0 else mix.coerceIn(0,100)
    val hole=stage.rules && base.hole
    val early=earlySubjects.shuffled(r)
    val advanced=disciplines.indices.filter {it !in earlySubjects || it==3 || it==8 || it==9}.shuffled(r)
    var a=0
    var b=0
    val count=when {
        sector==1->3
        sector<4->r.nextInt(3,5)
        sector<7->r.nextInt(3,7)
        sector<10->r.nextInt(4,9)
        else->base.worlds.size
    }
    val formats=listOf(Kind.SINGLE,Kind.SINGLE,Kind.TERM,Kind.MULTI,Kind.NUMBER).filter(stage::accepts)
    val harder=(0 until count).shuffled(r).take((count*rate+r.nextInt(100))/100).toSet()
    val worlds=List(count){i->
        val high=i in harder
        val color=if(high)advanced[b++%advanced.size] else early[a++%early.size]
        val canCount=stage.numbers && (high || color!=9)
        val style=when {
            sector==4 && i==0->Kind.TERM
            sector==5 && i==0->Kind.MULTI
            sector==6 && i==0->Kind.SINGLE
            sector==7 && i==0 && canCount->Kind.NUMBER
            else->formats.filter {it!=Kind.NUMBER || canCount}.random(r)
        }
        val allowed=Moon.entries.filter {when(it){
            Moon.LAB->canCount
            Moon.RUSH->stage.clock
            Moon.ECHO->stage.writing
            else->true
        }}
        val moons=if(sector==1 && i==0)2 else listOf(0,0,1,1,2,2,3).random(r)
        World("",color,allowed.shuffled(r).take(moons),style,high,r.nextInt(100)<31)
    }
    val suns=if(sector==1)listOf(2,4) else {
        val earlyBoss=earlyRivals.shuffled(r)
        val later=rivals.indices.filter {it !in earlyRivals}.shuffled(r)
        List(if(hole)1 else base.suns.size){i->if(r.nextInt(100)<rate)later[i] else earlyBoss[i]}
    }
    return SystemMap("",worlds,suns,hole)
}
