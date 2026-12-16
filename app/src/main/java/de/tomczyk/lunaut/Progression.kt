package de.tomczyk.lunaut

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

internal class StarNames(seed:Int,sector:Int) {
    private val r=Random(seed.toLong()*97537+sector*113L)
    private val used=hashSetOf<String>()
    private fun syllable(pool:String)=pool.split(" ").random(r)
    fun next():String {
        repeat(30) {
            val name=when(r.nextInt(20)) {
                0->r.nextInt(10_000_000).toString().padStart(7,'0')
                1,2->syllable("IO KDM XD ZN RAM PRT CX DMX")+syllable("- / . :")+r.nextInt(1,999)
                3,4->List(r.nextInt(3,6)){"ΔΞΘλΩϞϟϠЖФЮᚠᚱᚨᛟᛞᚾ".random(r)}.joinToString("")
                5->syllable("🪐 🌑 🌈 💾 🌌 🐱 🚀 🦊 🐙")+syllable("✨ 🛰️ 🍕 🌕 ☄️ 🧊 🧲")+syllable("🛸 💫 ☀️ 🪩 💻")
                6->listOf("(-_-)","<*.*>","/o_o\\","[+_+]","(o.O)","[*_*]","<:3 )~","(^-^)","<404>","(>_<)").random(r)
                7,8,9->syllable("Skontopia Byteburg WLANtis Bilanzo Umlaut-8 PinguinIP Kassenova Buchhalley Sollara Habenius Pingpong Nullheim Cashiopeia LANdung Cachemir Kostmos Excelion RAMbula Bitissimo EBITer MwSturm Abschreibärchen Portuna Cloudorado")
                10->syllable("Neu Alt Groß Klein Ober")+"-"+syllable("Bit Cache Feld Bond Orbit RAM Nebel")
                else->syllable("Alo Cer Il Ul Ven Nox Tyr Ki Xy Ely Sol Iri Or Phae Ze Mi Sa Va O Ny Ae Bela Trel Ca Ly")+
                    (if(r.nextBoolean())syllable("la ru ti vi ce xe lo ma en ao ra") else "")+
                    syllable("ra n tis on us ix ea ia a um os is ae un er onia ara io yl")
            }
            if(used.add(name))return name
        }
        return "KDM-"+used.size.also {used.add("KDM-$it")}
    }
}

val earlySubjects=listOf(5,8,6,11,3,9)
val earlyRivals=listOf(1,2,3,4,5,6,7,11,12,26,27)
internal fun nextSystem(seed:Int,sector:Int,mix:Int,base:SystemMap):SystemMap {
    val stage=Stage(sector)
    val r=Random(seed.toLong()*413+sector*27539)
    val names=StarNames(seed,sector)
    val name=names.next()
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
        World(names.next(),color,allowed.shuffled(r).take(moons),style,high,r.nextInt(100)<31)
    }
    val suns=if(sector==1)listOf(2,4) else {
        val earlyBoss=earlyRivals.shuffled(r)
        val later=rivals.indices.filter {it !in earlyRivals}.shuffled(r)
        List(if(hole)1 else base.suns.size){i->if(r.nextInt(100)<rate)later[i] else earlyBoss[i]}
    }
    return SystemMap(name,worlds,suns,hole)
}
