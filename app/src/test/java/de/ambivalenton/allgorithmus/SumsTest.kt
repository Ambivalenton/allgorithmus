package de.ambivalenton.allgorithmus

import java.io.File
import kotlin.random.Random
import org.junit.Test

/** The generated tasks of the moon games: enough of them, always solvable, and right by a second way of calculating. */
class SumsTest {
    private val games=MoonGame.entries.filter { kinds(it,1).isNotEmpty() }
    private fun key(a:Ask)=a.prompt+"|"+a.shown+"|"+if(a is PickAsk)a.options.sorted().joinToString() else ""

    /** No level repeats itself: at least a thousand different tasks, and hardly a repetition within 200 in a row. */
    @Test fun everyLevelHasThousandsOfTasks() {
        check(games.size==11) { "$games" }
        for(game in games)for(level in 1..3) {
            val r=Random(level*31+game.ordinal)
            val all=List(6000) { key(kinds(game,level).random(r)(r)) }
            println("Aufgaben $game/$level: ${all.toSet().size} von 6000 verschieden, ${all.take(200).toSet().size} von 200")
            check(all.toSet().size>=1000) { "$game/$level: nur ${all.toSet().size} verschiedene Aufgaben" }
            check(all.take(200).toSet().size>=170) { "$game/$level: nur ${all.take(200).toSet().size} von 200 verschieden" }
        }
    }

    /** Texts short enough for the frame, values a learner can type, and options that are really different. */
    @Test fun everyTaskIsWellFormed() {
        val out=File("build/aufgaben.txt").apply { parentFile?.mkdirs() }
        val sample=StringBuilder()
        for(game in games)for(level in 1..3)kinds(game,level).forEachIndexed { k,kind->
            val r=Random(k*101+level)
            repeat(800) { i->
                val a=kind(r)
                val info="$game/$level/$k $a"
                check(a.prompt.length<=130 && a.shown.length<=100) { "${a.prompt.length}/${a.shown.length} $info" }
                check(listOf("null","NaN","  ").none { it in a.prompt+a.shown }) { info }
                when(a) {
                    is FigureAsk->{
                        check(a.answer>=0 && a.accepts(a.formula)) { info }
                        // The rounded result alone is accepted, and the task says so whenever it has to be rounded.
                        val typed=calculate(a.formula)!!.setScale(a.decimals,java.math.RoundingMode.HALF_UP)
                        check(a.accepts(typed.toPlainString().replace('.',','))) { info }
                        check(isExact(calculate(a.formula)!!,a.decimals)!=("Runde" in a.prompt)) { info }
                        check(a.decimals>0 || isExact(calculate(a.formula)!!,0)) { info }
                        check(a.answer!=0.0) { info }
                    }
                    is PickAsk->check(a.options.size in 2..4 && a.options.distinct().size==a.options.size && a.answer in a.options.indices) { info }
                    is DialAsk->check(a.answer in 0 until Math.pow(a.input.base.toDouble(),a.input.digits.toDouble()).toInt()) { info }
                }
                if(i<3)sample.append("$game $level.$k | ${a.prompt} | ${a.shown} | ${if(a is PickAsk)a.options.joinToString(" / ")+" -> "+a.options[a.answer] else ""} | ${a.solution.replace('\n',' ')}\n")
            }
        }
        out.writeText(sample.toString())
    }

    /** Addresses calculated a second time, octet by octet and without the generator's helpers. */
    @Test fun addressesAreRight() {
        fun bits(ip:String)=ip.split('.').joinToString("") { it.toInt().toString(2).padStart(8,'0') }
        fun ip(b:String)=b.chunked(8).joinToString(".") { it.toInt(2).toString() }
        fun net(ip:String,p:Int)=bits(ip).take(p)
        val done=HashSet<String>()
        for(level in 1..3)for(kind in kinds(MoonGame.SUBNET,level)) {
            val r=Random(level)
            repeat(600) {
                val a=kind(r)
                val right=if(a is PickAsk)a.options[a.answer] else num((a as FigureAsk).answer,0)
                val address=Regex("""\d+\.\d+\.\d+\.\d+""").findAll(a.shown).map { it.value }.toList()
                val p=Regex("""/(\d+)""").findAll(a.shown).map { it.groupValues[1].toInt() }.toList()
                val info="$a"
                done+=a.prompt.filter { !it.isDigit() }
                when {
                    a.prompt.startsWith("Welche Subnetzmaske")->check(bits(right)=="1".repeat(p[0]).padEnd(32,'0')) { info }
                    a.prompt.startsWith("Welche Präfixlänge")->check("/"+bits(address[1]).count { it=='1' }==right) { info }
                    a.prompt=="Wie lautet die Netzadresse?"->check(right==ip(net(address[0],p[0]).padEnd(32,'0'))) { info }
                    a.prompt=="Wie lautet die Broadcastadresse?"->check(right==ip(net(address[0],p[0]).padEnd(32,'1'))) { info }
                    a.prompt.startsWith("Welche Adresse ist die erste")->check(right==ip(net(address[0],p[0]).padEnd(31,'0')+"1")) { info }
                    a.prompt.startsWith("Der Router bekommt")->check(right==ip(net(address[0],p[0]).padEnd(31,'1')+"0")) { info }
                    a.prompt.startsWith("Welche Adresse kannst du")||a.prompt.startsWith("Welches Gerät erreicht")->{
                        a as PickAsk
                        fun fits(o:String)=net(o,p[0])==net(address[0],p[0]) && bits(o).drop(p[0]).let { '0' in it && '1' in it }
                        check(a.options.indices.filter { fits(a.options[it]) }==listOf(a.answer)) { info }
                    }
                    a.prompt.startsWith("Eine dieser Adressen ist privat")->check((a as PickAsk).options.filter { java.net.InetAddress.getByName(it).isSiteLocalAddress }==listOf(right)) { info }
                    a.prompt.startsWith("Wie viele Geräte können")->check((1 shl (32-p[0]))-2==(a as FigureAsk).answer.toInt()) { info }
                    a.prompt.startsWith("Wie viele Hostadressen")->check((1 shl bits(address[1]).count { it=='0' })-2==(a as FigureAsk).answer.toInt()) { info }
                    a.prompt.startsWith("Welches Präfix ergibt")->{
                        val need=a.shown.substringBefore(' ').replace(".","").toInt()
                        check((1..30).last { (1 shl (32-it))-2>=need }=="$right".drop(1).toInt()) { info }
                    }
                    a.prompt.startsWith("Das Netz wird in gleich große")->check((a as FigureAsk).answer.toInt()==1 shl (p[1]-p[0])) { info }
                    a.prompt.startsWith("Das Netz soll gleich große")->{
                        val parts=Regex("für (\\d+)").find(a.shown)!!.groupValues[1].toInt()
                        check((p[0]..32).first { 1 shl (it-p[0])>=parts }==right.drop(1).toInt()) { info }
                    }
                    a.prompt.startsWith("Liegen beide")->check((net(address[0],p[0])==net(address[1],p[1]))==(right=="Ja")) { info }
                    a.prompt.startsWith("Das Netz wird in Teilnetze")->{
                        val to=Regex("/(\\d+)").find(a.prompt)!!.groupValues[1].toInt(); val k=Regex("das (\\d+)\\.").find(a.prompt)!!.groupValues[1].toInt()
                        check(right==ip((net(address[0],p[0])+(k-1).toString(2).padStart(to-p[0],'0')).padEnd(32,'0'))) { info }
                    }
                    else->error("Ungeprüfte Aufgabe: $info")
                }
            }
        }
        check(done.size>=16) { "$done" }
        for(kind in listOf(0,2))repeat(300) { seed->
            // IPv6: the options mean the address only when the platform reads them as the same one.
            val a=kinds(MoonGame.IPV6,if(kind==0)2 else 3)[0](Random(seed)) as PickAsk
            check(java.net.InetAddress.getByName(a.options[a.answer])==java.net.InetAddress.getByName(a.shown)) { "$a" }
        }
    }

    @Test fun numbersStayWithTheirUnits() {
        fun lines(t:String)=glued(t).replace('\u00a0','_')
        check(lines("2 × 24 TB, je Platte 220 €")=="2 × 24_TB, je Platte 220_€")
        check(lines("1000 1001 UND 1111 0000")=="1000_1001 UND 1111_0000")
        check(lines("5 Server, 8 Wochen, 3 % Skonto, 25 ct/kWh")=="5 Server, 8 Wochen, 3_% Skonto, 25_ct/kWh")
    }

    /** Conditions and expressions evaluated a second time from their text. */
    @Test fun logicIsRight() {
        fun value(tokens:MutableList<String>,vars:Map<String,Boolean>):Boolean {
            fun atom():Boolean = when(val t=tokens.removeAt(0)) {
                "NICHT"->!atom()
                "(","["->{ val v=value(tokens,vars);tokens.removeAt(0);v }
                else->vars.getValue(t)
            }
            val left=atom()
            if(tokens.isEmpty() || tokens[0]==")" || tokens[0]=="]")return left
            val op=tokens.removeAt(0); val right=atom()
            return when(op) { "UND"->left && right; "ODER"->left || right; "XOR"->left!=right; "NAND"->!(left && right); "NOR"->!(left || right); else->error(op) }
        }
        fun words(t:String)=Regex("""[A-ZÄÖÜ]+|[()\[\]]""").findAll(t).map { it.value }.toMutableList()
        /** Comparisons become the names P and Q, with their values under the given numbers. */
        fun compare(text:String,numbers:Map<String,Int>):Boolean {
            val vars=HashMap<String,Boolean>()
            val plain=Regex("""\(?([A-Z][a-zä-ü]+) ([<>≤≥]) ([\d.]+)\)?""").replace(text) { m->
                val (n,op,l)=m.destructured
                val v=numbers.getValue(n); val x=l.replace(".","").toInt()
                val id=listOf("P","Q")[vars.size]
                vars[id]=when(op) { "<"->v<x; ">"->v>x; "≤"->v<=x; else->v>=x }
                (if(m.value.startsWith("(") && !m.value.endsWith(")"))"(" else "")+id+(if(m.value.endsWith(")") && !m.value.startsWith("("))")" else "")
            }
            return value(words(plain),vars)
        }
        for(level in 1..3)for(kind in kinds(MoonGame.LOGIC,level)) {
            val r=Random(level*7)
            repeat(500) {
                val a=kind(r)
                when {
                    a.prompt.startsWith("Welchen Wert liefert")->{
                        val vars=Regex("([ABC]) = ([01])").findAll(a.shown).associate { it.groupValues[1] to (it.groupValues[2]=="1") }
                        check(value(words(a.prompt.removePrefix("Welchen Wert liefert ").removeSuffix("?")),vars)==((a as PickAsk).options[a.answer]=="1")) { "$a" }
                    }
                    a.prompt.startsWith("Wahrheitstabelle")->{
                        val n=(0..7).count { i->value(words(a.shown),mapOf("A" to (i and 1!=0),"B" to (i and 2!=0),"C" to (i and 4!=0))) }
                        check((a as PickAsk).options[a.answer]=="$n") { "$a" }
                    }
                    a.prompt.startsWith("Ist die Bedingung")->{
                        val numbers=Regex("(\\p{L}+) = ([\\d.]+)").findAll(a.shown).associate { it.groupValues[1] to it.groupValues[2].replace(".","").toInt() }
                        check(compare(a.prompt.substringAfter("wahr? "),numbers)==((a as PickAsk).answer==0)) { "$a" }
                    }
                    a.prompt.startsWith("Welche Bedingung bedeutet")->{
                        a as PickAsk
                        val tests=Regex("""([A-Z]\p{L}+) [<>≤≥] ([\d.]+)""").findAll(a.shown).map { it.groupValues[1] to it.groupValues[2].replace(".","").toInt() }.toList()
                        val cases=listOf(-1,0,1).flatMap { x->listOf(-1,0,1).map { y->mapOf(tests[0].first to tests[0].second+x,tests[1].first to tests[1].second+y) } }
                        check(a.options.indices.filter { o->cases.all { compare(a.options[o],it)==compare(a.shown,it) } }==listOf(a.answer)) { "$a" }
                    }
                }
            }
        }
    }
}
