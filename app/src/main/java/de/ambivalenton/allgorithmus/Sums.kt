package de.ambivalenton.allgorithmus

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.random.Random

/*
 * The tasks with numbers: every calculation, address and expression of the moon games is made up on the spot.
 *
 * A game has several kinds of tasks per level, each with its own typical exam wording. Every kind draws its values
 * from wide ranges, so that no level repeats itself: at least a thousand different tasks each, checked in SumsTest.
 * Only the method can be learned by heart, never the result. All rates that change by law are given in the task.
 */

internal typealias Maker=(Random)->Ask

/** The kinds of tasks of [game] at [level]; empty for games that deal from fixed sets. */
internal fun kinds(game:MoonGame,level:Int):List<Maker> = when(game) {
    MoonGame.NUMBERS->numbers
    MoonGame.SUBNET->subnets
    MoonGame.IPV6->ipv6
    MoonGame.DATA->data
    MoonGame.RAID->raids
    MoonGame.POWER->power
    MoonGame.LOGIC->logic
    MoonGame.RULE3->rule3
    MoonGame.PERCENT->percent
    MoonGame.TRADE->trade
    MoonGame.INTEREST->interest
    else->emptyList()
}.getOrElse(level.coerceIn(1,3)-1) { emptyList() }

/** [count] different tasks: each of another kind as long as there are any, from level 2 on an easier one to begin with. */
internal fun dealSums(game:MoonGame,level:Int,count:Int,r:Random):List<Ask> {
    val own=kinds(game,level).shuffled(r)
    val easy=if(level>1)kinds(game,r.nextInt(1,level)).random(r) else null
    val asks=ArrayList<Ask>()
    for(i in 0 until count) {
        val kind=if(i==0 && easy!=null)easy else own[i%own.size]
        var ask=kind(r)
        for(again in 1..8) { if(asks.none { it.prompt+it.shown==ask.prompt+ask.shown })break;ask=kind(r) }
        asks+=ask
    }
    return asks
}

// ---- Helpers ----------------------------------------------------------------------------------

/** A number between [from] and [to] in steps of [by]. */
private fun Random.step(from:Int,to:Int,by:Int=1)=from+by*nextInt((to-from)/by+1)
private fun <T> Random.of(vararg all:T)=all[nextInt(all.size)]
private fun num(x:Int)=num(x.toDouble(),0)
/** An amount in euros: whole numbers plain, everything else with cents. */
private fun eur(cents:Int)=(if(cents%100==0)num(cents/100) else String.format(Locale.GERMANY,"%,.2f",cents/100.0))+" €"
/** The factor that remains of a price after a change by [p] percent. */
private fun factor(p:Int)=num(1+p/100.0)

/** A calculation. If the result is not exact, the task itself says how to round. */
private fun sum(prompt:String,shown:String,formula:String,unit:String,why:String="",decimals:Int=2):FigureAsk {
    val exact=requireNotNull(calculate(formula)) { formula }
    val round=when {
        isExact(exact,decimals)->""
        unit=="€"->" Runde auf Cent."
        decimals==1->" Runde auf eine Nachkommastelle."
        else->" Runde auf zwei Nachkommastellen."
    }
    return FigureAsk(prompt+round,shown,formula,unit,why,decimals)
}
/** Four options: the answer and the first three distinct wrong ones, shuffled. */
private fun pick(r:Random,prompt:String,shown:String,right:String,wrong:List<String>,solution:String):PickAsk {
    val options=(listOf(right)+wrong.filter { it!=right }.distinct().take(3)).shuffled(r)
    return PickAsk(prompt,shown,options,options.indexOf(right),solution)
}
/** Two answers in a fixed order. */
private fun either(prompt:String,shown:String,yes:String,no:String,right:Boolean,solution:String)=
    PickAsk(prompt,shown,listOf(yes,no),if(right)0 else 1,solution)

private val beforeUnit=Regex("""(?<=\d) (?=(?:[€%A$]|[KMGT]i?B|Wh?|VA?|h|s|ct|m²|dpi|Bit|Byte|Mbit|kWh|P\.)(?![\p{L}]))|(?<=\b[01]{4}) (?=[01]{4}\b)""")
/** Keeps a number and its unit, or the two halves of a byte, on one line. */
internal fun glued(text:String)=beforeUnit.replace(text,"\u00a0")

// ---- Number systems ---------------------------------------------------------------------------

private fun hex(n:Int,width:Int=2)=n.toString(16).uppercase().padStart(width,'0')
private fun binarySum(n:Int):String {
    val weights=(7 downTo 0).map { 1 shl it }.filter { n and it!=0 }
    return if(weights.size==1)"1 × $n" else weights.joinToString(" + ")
}
private val bitsNeeded:Maker={ r->
    val n=r.nextInt(5,4000)
    val what=r.of("Kundennummern","Artikelnummern","Farben","Messwerte","Inventarnummern")
    val bits=(1..16).first { 1 shl it>=n }
    pick(r,"Wie viele Bits brauchst du mindestens, um alle Werte zu unterscheiden?","${num(n)} $what","$bits Bit",
        listOf(bits-1,bits+1,bits+2).map { "$it Bit" },"2^$bits = ${num(1 shl bits)} reicht für ${num(n)}, 2^${bits-1} = ${num(1 shl (bits-1))} nicht.")
}
private val numbers:List<List<Maker>> = listOf(
    listOf(
        { r->r.nextInt(17,255).let { n->DialAsk("Stelle die Dezimalzahl als Byte ein.","$n",RiddleInput.BITS,n,"$n = ${byteText(n)}") } },
        { r->r.nextInt(17,255).let { n->FigureAsk("Welche Dezimalzahl stellt dieses Byte ohne Vorzeichen dar?",byteText(n),
            binarySum(n),"","Addiere die Stellenwerte der gesetzten Bits.",0) } },
        { r->
            val a=r.nextInt(5,125); val b=r.nextInt(5,125)
            DialAsk("Addiere die beiden Binärzahlen.","${byteText(a)} + ${byteText(b)}",RiddleInput.BITS,a+b,"$a + $b = ${a+b}, binär ${byteText(a+b)}")
        }
    ),
    listOf(
        { r->r.nextInt(17,255).let { n->DialAsk("Schreibe die Dezimalzahl hexadezimal.","$n",RiddleInput.HEX,n,"$n = ${n/16} × 16 + ${n%16} = 0x${hex(n)}") } },
        { r->r.nextInt(17,255).let { n->FigureAsk("Welche Dezimalzahl entspricht diesem Hexadezimalwert?","0x${hex(n)}",
            "${n/16} × 16 + ${n%16}","","Jede Stelle zählt das 16-Fache der Stelle rechts daneben.",0) } },
        { r->r.nextInt(17,255).let { n->DialAsk("Schreibe das Byte hexadezimal.",byteText(n),RiddleInput.HEX,n,"${byteText(n)} = 0x${hex(n)}, je vier Bits eine Stelle") } },
        { r->
            val rgb=List(3) { r.nextInt(17,255) }
            val k=r.nextInt(3)
            FigureAsk("Webfarbe: Welchen Dezimalwert hat der ${listOf("Rotanteil","Grünanteil","Blauanteil")[k]}?","#"+rgb.joinToString("") { hex(it) },
                "${rgb[k]/16} × 16 + ${rgb[k]%16}","","Je zwei Stellen stehen für Rot, Grün und Blau.",0)
        },
        bitsNeeded
    ),
    listOf(
        { r->r.nextInt(17,255).let { n->DialAsk("Schreibe die Dezimalzahl als Oktalzahl.","$n",RiddleInput.OCTAL,n,"$n = ${n.toString(8).padStart(3,'0')} (oktal)") } },
        { r->r.nextInt(17,255).let { n->DialAsk("Stelle die Hexadezimalzahl als Byte ein.","0x${hex(n)}",RiddleInput.BITS,n,"0x${hex(n)} = ${byteText(n)}") } },
        { r->r.nextInt(256,4096).let { n->FigureAsk("Welche Dezimalzahl entspricht diesem Hexadezimalwert?","0x${hex(n,3)}",
            "${n/256} × 256 + ${n/16%16} × 16 + ${n%16}","","Die Stellenwerte sind 256, 16 und 1.",0) } },
        { r->
            val a=r.nextInt(17,125); val b=r.nextInt(17,125)
            DialAsk("Addiere die beiden Hexadezimalzahlen.","0x${hex(a)} + 0x${hex(b)}",RiddleInput.HEX,a+b,"$a + $b = ${a+b}, hexadezimal 0x${hex(a+b)}")
        },
        { r->
            val b=r.nextInt(5,120); val a=r.nextInt(b+3,255)
            DialAsk("Ziehe die zweite Binärzahl von der ersten ab.","${byteText(a)} − ${byteText(b)}",RiddleInput.BITS,a-b,"$a − $b = ${a-b}, binär ${byteText(a-b)}")
        },
        { r->
            val address=r.nextInt(128,255); val mask=256-(1 shl r.nextInt(3,8))
            DialAsk("IP-Oktett und Maske: Verknüpfe die Bits mit UND.","${byteText(address)} UND ${byteText(mask)}",RiddleInput.BITS,address and mask,
                "Nur wo beide Bits 1 sind, bleibt eine 1: ${byteText(address and mask)}")
        }
    )
)

// ---- IPv4 -------------------------------------------------------------------------------------

private const val ALL=0xffffffffL
private fun ipText(v:Long)=(3 downTo 0).joinToString(".") { "${(v shr (8*it)) and 255}" }
private fun maskOf(p:Int)=(ALL shl (32-p)) and ALL
private fun ip(a:Int,b:Int,c:Int,d:Int)=(a.toLong() shl 24) or (b.toLong() shl 16) or (c.toLong() shl 8) or d.toLong()
/** A random address from one of the three private ranges. */
private fun privateIp(r:Random)=when(r.nextInt(3)) {
    0->ip(10,r.nextInt(1,255),r.nextInt(1,255),r.nextInt(1,255))
    1->ip(172,r.nextInt(16,32),r.nextInt(1,255),r.nextInt(1,255))
    else->ip(192,168,r.nextInt(1,255),r.nextInt(1,255))
}
/** The network with prefix [p] that holds a random private address. The 192.168 range never gets less than /16. */
private fun privateNet(r:Random,p:Int):Long {
    var v=privateIp(r)
    while((v shr 24==192L && p<16) || (v shr 24==172L && p<12))v=privateIp(r)
    return v and maskOf(p)
}
/** An address with its prefix and the borders of its network. */
private class Net(val host:Long,val p:Int) {
    val size=1L shl (32-p)
    val net=host and maskOf(p)
    val last=net+size-1
    val cidr get()="${ipText(net)}/$p"
    val span get()="Blockgröße $size: ${ipText(net)} bis ${ipText(last)}"
}
/** A host in a network from /17 to /30, most of them within the last octet, never the network or broadcast address. */
private fun someNet(r:Random):Net {
    val p=if(r.nextInt(3)==0)r.nextInt(17,25) else r.nextInt(25,31)
    while(true) { val n=Net(privateIp(r),p);if(n.host!=n.net && n.host!=n.last)return n }
}
private fun border(prompt:String,right:(Net)->Long,wrong:(Net)->List<Long>):Maker={ r->
    val n=someNet(r)
    pick(r,prompt,"${ipText(n.host)}/${n.p}",ipText(right(n)),wrong(n).map(::ipText),n.span)
}
private val subnets:List<List<Maker>> = listOf(
    listOf(
        { r->
            val p=r.nextInt(12,31)
            pick(r,"Welche Subnetzmaske gehört zu diesem Netz?","${ipText(privateNet(r,p))}/$p",ipText(maskOf(p)),
                listOf(p-1,p+1,p+2,p-2).filter { it<=32 }.map { ipText(maskOf(it)) },"/$p heißt: $p Bits stehen auf 1. Das ergibt ${ipText(maskOf(p))}.")
        },
        { r->
            val p=r.nextInt(12,31)
            pick(r,"Welche Präfixlänge entspricht dieser Subnetzmaske?","${ipText(privateNet(r,p))}, Maske ${ipText(maskOf(p))}","/$p",
                listOf(p-1,p+1,p+2,p-2).map { "/$it" },"${ipText(maskOf(p))} hat $p gesetzte Bits, also /$p.")
        },
        { r->
            val p=r.of(8,16,24)
            var v=privateIp(r)
            while(p==8 && v shr 24!=10L)v=privateIp(r)
            val nets=listOf(8,16,24).map { ipText(v and maskOf(it)) }
            pick(r,"Wie lautet die Netzadresse?","${ipText(v)}/$p",ipText(v and maskOf(p)),nets+ipText(v or (maskOf(p) xor ALL))+ipText(v+1),
                "Bei /$p ${if(p==8)"gehört das erste Oktett" else "gehören die ersten ${p/8} Oktette"} zum Netz, der Rest wird 0.")
        },
        { r->
            val near=listOf(ip(172,r.nextInt(32,60),r.nextInt(1,255),r.nextInt(1,255)),ip(192,r.nextInt(169,200),r.nextInt(1,255),r.nextInt(1,255)),
                ip(11,r.nextInt(1,255),r.nextInt(1,255),r.nextInt(1,255)),ip(172,r.nextInt(1,16),r.nextInt(1,255),r.nextInt(1,255)),
                ip(193,168,r.nextInt(1,255),r.nextInt(1,255))).shuffled(r).map(::ipText)
            pick(r,"Eine dieser Adressen ist privat und wird im Internet nicht weitergeleitet. Welche?","Private IPv4-Adresse",ipText(privateIp(r)),near,
                "Privat sind 10.x.x.x, 172.16.x.x bis 172.31.x.x und 192.168.x.x.")
        },
        { r->
            val n=Net(privateIp(r),24)
            val host=n.net+r.nextInt(1,255)
            pick(r,"Welche Adresse kannst du einem PC in diesem Netz geben?",n.cidr,ipText(host),
                listOf(n.net,n.last,(if((n.net shr 8) and 255>100)n.net-256 else n.net+256)+r.nextInt(1,255)).map(::ipText),
                "Frei sind .1 bis .254. Die .0 ist die Netzadresse, die .255 der Broadcast.")
        }
    ),
    listOf(
        { r->
            val p=r.nextInt(20,31)
            FigureAsk("Wie viele Geräte können in diesem Netz eine eigene Adresse bekommen?","${ipText(privateNet(r,p))}/$p",
                "${1 shl (32-p)} − 2","Hosts","2^${32-p} Adressen, abzüglich Netz- und Broadcastadresse.",0)
        },
        { r->
            val p=r.nextInt(22,31)
            FigureAsk("Wie viele Hostadressen sind nutzbar?","${ipText(privateNet(r,p))}, Maske ${ipText(maskOf(p))}",
                "${1 shl (32-p)} − 2","Hosts","${32-p} Hostbits ergeben 2^${32-p} Adressen, abzüglich Netz- und Broadcastadresse.",0)
        },
        { r->
            val need=if(r.nextBoolean())r.nextInt(5,250) else r.nextInt(250,2000)
            val bits=(1..16).first { (1 shl it)-2>=need }
            pick(r,"Welches Präfix ergibt das kleinste Netz, in das alle passen?","${num(need)} ${r.of("Geräte","PCs","IP-Telefone","Drucker und PCs","Sensoren")}","/${32-bits}",
                listOf("/${33-bits}","/${31-bits}","/${34-bits}","/${30-bits}"),"2^$bits − 2 = ${num((1 shl bits)-2)} reicht für ${num(need)}, also /${32-bits}.")
        },
        { r->
            val p=r.of(16,20,22,23,24,25,26); val bits=r.nextInt(1,minOf(6,30-p)+1)
            FigureAsk("Das Netz wird in gleich große Teilnetze zerlegt. Wie viele entstehen?","${ipText(privateNet(r,p))}/$p in /${p+bits}",
                if(bits==1)"1 × 2" else List(bits) { "2" }.joinToString(" × "),"Netze","${if(bits==1)"1 geliehenes Bit ergibt" else "$bits geliehene Bits ergeben"} 2^$bits Teilnetze.",0)
        },
        { r->
            val parts=r.nextInt(3,17); val bits=(1..4).first { 1 shl it>=parts }; val p=r.of(16,20,22,23,24)
            pick(r,"Das Netz soll gleich große Teilnetze bekommen. Welches Präfix haben sie mindestens?","${ipText(privateNet(r,p))}/$p für $parts ${r.of("Abteilungen","Filialen","VLANs")}",
                "/${p+bits}",listOf(p+bits-1,p+bits+1,p+bits+2).map { "/$it" },"$bits Bits ergeben ${1 shl bits} Teilnetze und reichen für $parts: $p + $bits = ${p+bits}.")
        },
        { r->
            val n=someNet(r).let { if(it.p>=25)it else Net(it.host,r.nextInt(25,29)) }
            val same=r.nextBoolean()
            val base=if(same)n.net else if(n.last and 255==255L)n.net-n.size else n.net+n.size
            var other=base+r.nextLong(1,n.size-1)
            while(other==n.host)other=base+r.nextLong(1,n.size-1)
            either("Liegen beide Adressen im selben Netz?","${ipText(n.host)}/${n.p} und ${ipText(other)}/${n.p}","Ja","Nein",same,"${n.span}. Die zweite Adresse liegt ${if(same)"darin" else "außerhalb"}.")
        }
    ),
    listOf(
        border("Wie lautet die Netzadresse?",{ it.net }) { listOf(it.net+it.size,it.last,it.net-it.size,it.net+1) },
        border("Wie lautet die Broadcastadresse?",{ it.last }) { listOf(it.net,it.last+it.size,it.last-1,it.last-it.size) },
        border("Welche Adresse ist die erste, die ein Gerät bekommen kann?",{ it.net+1 }) { listOf(it.net,it.net+2,it.last-1,it.net+it.size+1) },
        border("Der Router bekommt die letzte nutzbare Adresse. Welche ist das?",{ it.last-1 }) { listOf(it.last,it.net+1,it.last-2,it.last-1+it.size) },
        { r->
            val p=r.of(16,20,22,23,24); val bits=r.nextInt(2,6); val net=privateNet(r,p)
            val size=1L shl (32-p-bits); val k=r.nextInt(2,(1 shl bits)+1)
            pick(r,"Das Netz wird in Teilnetze mit /${p+bits} zerlegt. Welche Netzadresse hat das $k. Teilnetz?","${ipText(net)}/$p",ipText(net+(k-1)*size),
                listOf(net+k*size,net+(k-2)*size,net+(k-1)*size+1,net+k*size-1).map(::ipText),"Blockgröße $size, das $k. Netz beginnt nach ${k-1} Blöcken: ${ipText(net+(k-1)*size)}")
        },
        { r->
            val n=someNet(r).let { if(it.size>=8)it else Net(it.host,28) }
            var right=n.net+r.nextLong(1,n.size-1)
            while(right==n.host)right=n.net+r.nextLong(1,n.size-1)
            pick(r,"Welches Gerät erreicht dieser PC direkt, ohne Router?","${ipText(n.host)}/${n.p}",ipText(right),
                listOf(n.last+r.nextInt(2,5),n.net-r.nextInt(2,6),n.last+n.size/2+1).map(::ipText),n.span)
        }
    )
)

// ---- IPv6 -------------------------------------------------------------------------------------

/** A random IPv6 address as eight groups with some zero groups and leading zeros. */
private fun v6groups(r:Random):List<Int> {
    val g=MutableList(8) { if(r.nextInt(3)==0)r.nextInt(1,16) else r.nextInt(16,65536) }
    g[0]=0x2001; g[1]=0xdb8
    // One longer and one shorter run of zero groups.
    val longStart=r.nextInt(2,5); val longLen=r.nextInt(2,4)
    for(i in longStart until (longStart+longLen).coerceAtMost(8))g[i]=0
    val single=(longStart+longLen+1).coerceAtMost(7)
    if(r.nextBoolean())g[single]=0
    return g
}
/** An address without zero groups. */
private fun v6dense(r:Random)=listOf(0x2001,0xdb8)+List(6) { r.nextInt(16,65536) }
private fun full(g:List<Int>)=g.joinToString(":") { it.toString(16).padStart(4,'0') }
private fun bare(g:List<Int>)=g.joinToString(":") { it.toString(16) }
/** The canonical short form: leading zeros away, the longest run of zero groups (at least two) as "::". */
internal fun short6(g:List<Int>):String {
    var bestStart=-1; var bestLen=0; var i=0
    while(i<8) { if(g[i]==0) { var j=i;while(j<8 && g[j]==0)j++;if(j-i>bestLen && j-i>=2){bestStart=i;bestLen=j-i};i=j } else i++ }
    if(bestStart<0)return bare(g)
    return bare(g.subList(0,bestStart))+"::"+bare(g.subList(bestStart+bestLen,8))
}
private val ipv6:List<List<Maker>> = listOf(
    listOf(
        { r->
            val g=v6groups(r); val right=bare(g)
            pick(r,"Welche Schreibweise entfernt nur die führenden Nullen jeder Gruppe?",full(g),right,listOf(
                g.joinToString(":") { it.toString(16).padStart(4,'0').trimEnd('0').ifEmpty { "0" } },bare(g.filter { it!=0 }),
                g.joinToString(":") { it.toString(16).padStart(4,'0').drop(1) },full(g)),"Führende Nullen je Gruppe entfallen: $right")
        },
        { r->
            val names=listOf("Link-Local","Global Unicast","Unique Local","Multicast")
            val k=r.nextInt(4)
            val tail=List(4) { r.nextInt(16,65536) }
            val text=when(k) {
                0->"fe80::"+bare(tail)
                1->bare(listOf(0x2001,0xdb8)+List(2) { r.nextInt(16,65536) })+"::"+bare(tail.take(2))
                2->bare(listOf(0xfd00+r.nextInt(256))+List(3) { r.nextInt(16,65536) })+"::"+bare(tail.take(1))
                else->"ff02::"+bare(tail.take(2))
            }
            PickAsk("Welche Art von IPv6-Adresse ist das?",text,names,k,"fe80 ist Link-Local, 2 oder 3 am Anfang Global Unicast, fc oder fd Unique Local, ff Multicast.")
        }
    ),
    listOf(
        { r->
            val g=v6groups(r); val right=short6(g)
            val (head,tail)=right.split("::").let { it[0] to it.getOrElse(1) { "" } }
            fun padded(t:String)=t.split(":").filter { it.isNotEmpty() }.joinToString(":") { it.padStart(4,'0') }
            pick(r,"Wie lautet die kürzeste gültige Schreibweise?",full(g),right,listOf(right.replace("::",":"),"${padded(head)}::${padded(tail)}",
                "$head::0:$tail",bare(g),right.replaceFirst(":","::")),"Führende Nullen weg, längste Nullfolge als ::  $right")
        },
        { r->
            val x=List(6) { r.nextInt(16,65536).toString(16) }
            pick(r,"Nur eine Schreibweise ist gültig. Welche?","IPv6-Adresse","2001:db8:${x[0]}::${x[1]}",listOf("2001:db8::${x[2]}::${x[3]}",
                "2001:db8:${x[4]}:${x[5]}","2001:db8:${x[0]}::${x[2].dropLast(1)}g"),"Das :: darf nur einmal vorkommen, ohne :: braucht es acht Gruppen, und erlaubt sind nur 0 bis 9 und a bis f.")
        },
        { r->
            val g=v6dense(r)
            pick(r,"Welcher Teil bezeichnet bei /64 das Gerät (Interface-ID)?",bare(g),bare(g.drop(4)),listOf(bare(g.take(4)),bare(g.subList(2,6)),bare(g.drop(6))),
                "Vorn vier Gruppen Netz, hinten vier Gruppen Gerät.")
        }
    ),
    listOf(
        { r->
            val g=v6groups(r); val right=full(g)
            pick(r,"Wie lautet die Adresse vollständig ausgeschrieben?",short6(g),right,listOf(full(g.drop(1)+0),full(listOf(0)+g.dropLast(1)),
                g.joinToString(":") { it.toString(16).padEnd(4,'0') },full(g).replaceFirst("0db8","db80")),"Das :: füllt mit 0000 auf acht Gruppen auf: $right")
        },
        { r->
            val from=r.of(48,52,56,60); val to=if(from<56)r.of(56,60,64) else 64
            val site="2001:db8:"+r.nextInt(16,65536).toString(16)
            val steps=(to-from)/4
            FigureAsk("Wie viele Teilnetze dieser Größe entstehen?","$site::/$from in /$to",
                if(steps==1)"2 × 2 × 2 × 2" else List(steps) { "16" }.joinToString(" × "),"Netze","${to-from} zusätzliche Bits ergeben 2^${to-from} Netze.",0)
        },
        { r->
            val g=v6dense(r)
            fun cut(n:Int)=bare(g.take(n))+"::/64"
            pick(r,"Zu welchem Netz gehört diese Adresse?",bare(g)+"/64",cut(4),listOf(cut(3),cut(5),bare(g.take(3)+r.nextInt(16,65536))+"::/64"),
                "Bei /64 bilden die ersten vier Gruppen das Netz.")
        }
    )
)

// ---- Data -------------------------------------------------------------------------------------

private val data:List<List<Maker>> = listOf(
    listOf(
        { r->num(r.step(12,900)/10.0).let { sum("Wie groß ist die Sicherung in Megabyte? Rechne mit 1 GB = 1000 MB.","$it GB","$it × 1000","MB") } },
        { r->r.nextInt(2,129).let { sum("Wie viel Arbeitsspeicher ist das in Mebibyte?","$it GiB","$it × 1024","MiB") } },
        { r->num(r.step(20,4000,10)).let { sum("Ein Datensatz hat diese Größe. Wie viele Bit sind das?","$it Byte","$it × 8","Bit") } },
        { r->num(r.step(16,1000,2)).let { sum("Wie viele Megabyte überträgt der Anschluss höchstens pro Sekunde?","$it Mbit/s","$it ÷ 8","MB/s","8 Bit sind 1 Byte.") } },
        { r->
            val n=num(r.step(50,900,10)); val x=r.nextInt(3,16)
            sum("Wie viel Speicherplatz brauchen die ${r.of("Fotos","Scans","Belege","Präsentationen")} in Gigabyte? (1 GB = 1000 MB)","$n Dateien zu je $x MB","$n × $x ÷ 1000","GB")
        }
    ),
    listOf(
        { r->
            val rate=r.of(10,16,20,25,40,50,80,100,200,250,400,500,1000); val size=r.step(20,3000,10)
            sum("Wie viele Sekunden dauert die Übertragung? (1 Byte = 8 Bit)","${num(size)} MB bei ${num(rate)} Mbit/s","${num(size)} × 8 ÷ ${num(rate)}","s","Erst Megabyte in Megabit umrechnen.")
        },
        { r->
            val pages=r.step(20,900,10); val kb=r.step(100,800,20); val days=r.of(5,20,21,22)
            sum("Wie viele Gigabyte Scans entstehen? (1 GB = 1.000.000 KB)","${num(pages)} Seiten am Tag, $kb KB je Seite, $days Tage","${num(pages)} × $kb × $days ÷ 1.000.000","GB","Erst alle Kilobyte, dann in Gigabyte.")
        },
        { r->
            val x=r.nextInt(2,40); val n=r.nextInt(5,120)
            sum("Wie viele ${r.of("Videos","Sicherungen","Projektordner","Datenbank-Exporte")} passen auf den Datenträger?","${num(x*n)} GB, je Datei $x GB","${num(x*n)} ÷ $x","Dateien",decimals=0)
        },
        { r->
            val day=r.nextInt(3,90); val days=r.of(20,30,60,90,180,220,250,365)
            sum("Wie viele Terabyte kommen zusammen? (1 TB = 1000 GB)","$day GB am Tag, $days Tage","$day × $days ÷ 1000","TB")
        },
        { r->
            val rate=r.step(8,400,4); val s=r.nextInt(4,90)
            // The size follows from the wanted rate, so the result is a whole number.
            sum("Die Datei soll in dieser Zeit übertragen sein. Welche Datenrate ist nötig?","${num(rate*s/8.0)} MB in $s s","${num(rate*s/8.0)} × 8 ÷ $s","Mbit/s")
        }
    ),
    listOf(
        { r->
            val (w,h)=r.of(1920 to 1080,1280 to 720,2560 to 1440,1024 to 768,3840 to 2160,800 to 600,1600 to 900,1920 to 1200,3000 to 2000,4000 to 3000,6000 to 4000)
            val depth=r.of(8,16,24,32); val n=r.nextInt(1,13)
            sum("Wie viel Speicher brauchen die Bilder unkomprimiert in MiB?","${if(n==1)"1 Bild" else "$n Bilder"}, $w × $h Pixel, $depth Bit",
                "$n × $w × $h × $depth ÷ 8 ÷ 1024 ÷ 1024","MiB","Pixel mal Farbtiefe, dann Bit in Byte und Byte in MiB.")
        },
        { r->
            val dpi=r.of(100,150,200,300,400,600); val w=r.nextInt(4,13); val h=r.nextInt(5,18); val depth=r.of(1,8,24)
            sum("Wie groß ist der unkomprimierte Scan in MiB?","$w × $h Zoll, $dpi dpi, $depth Bit",
                "$w × $dpi × $h × $dpi × $depth ÷ 8 ÷ 1024 ÷ 1024","MiB","dpi heißt Pixel je Zoll. Breite und Höhe erst in Pixel umrechnen.")
        },
        { r->
            val gb=r.nextInt(2,60); val rate=r.of(16,25,50,100,175,200,250,500)
            sum("Wie viele Minuten dauert der Download?","$gb GB bei $rate Mbit/s","$gb × 8000 ÷ $rate ÷ 60","min","1 GB sind 8.000 Mbit, 1 Minute sind 60 Sekunden.",1)
        },
        { r->
            val gb=r.step(20,900,10); val rate=r.of(20,40,50,100,200,250,500,1000); val use=r.of(50,60,75,80,90)
            sum("Wie viele Stunden dauert die Sicherung in die Cloud?","$gb GB, Leitung ${num(rate)} Mbit/s, davon $use % nutzbar","$gb × 8000 ÷ (${num(rate)} × ${num(use/100.0)}) ÷ 3600","h","Erst die nutzbare Datenrate bestimmen.")
        },
        { r->
            val whole=r.step(100,900,20); val inc=r.nextInt(5,60); val n=r.of(4,5,6); val weeks=r.nextInt(2,9)
            sum("Jede Woche: eine Vollsicherung und $n inkrementelle Sicherungen. Wie viele TB brauchst du?","Voll $whole GB, inkrementell je $inc GB, $weeks Wochen aufbewahren",
                "($whole + $n × $inc) × $weeks ÷ 1000","TB","Erst eine Woche, dann mal Anzahl der Wochen.")
        },
        { r->
            val rate=r.nextInt(2,26); val h=r.nextInt(2,25); val cams=r.nextInt(1,9)
            sum("Wie viele Gigabyte zeichnen die Kameras auf?","${if(cams==1)"1 Kamera" else "$cams Kameras"}, je $rate Mbit/s, $h Stunden","$cams × $rate × $h × 3600 ÷ 8 ÷ 1000","GB","1 Stunde hat 3.600 Sekunden, 8 Mbit sind 1 MB.")
        }
    )
)

// ---- RAID -------------------------------------------------------------------------------------

private const val USABLE="Wie viel Speicherplatz bleibt für Nutzdaten?"
private fun disk(r:Random)=r.of(1,2,3,4,6,8,10,12,14,16,18,20,22,24)
private val raids:List<List<Maker>> = listOf(
    listOf(
        { r->val s=disk(r);val n=r.nextInt(2,9);sum(USABLE,"RAID 0 aus $n × $s TB","$n × $s","TB","Ohne Redundanz zählt jede Platte.",0) },
        { r->
            val s=disk(r); val price=r.step(60,480,5)
            sum("Was kostet ein nutzbares Terabyte?","RAID 1 aus 2 × $s TB, je Platte $price €","2 × $price ÷ $s","€","Beide Platten enthalten dieselben Daten, nutzbar ist nur eine.")
        },
        { r->
            val s=disk(r); val n=r.nextInt(2,9); val price=r.step(60,480,5)
            sum("Was kostet ein nutzbares Terabyte?","RAID 0 aus $n × $s TB, je Platte $price €","$n × $price ÷ ($n × $s)","€","Ohne Redundanz ist die ganze Kapazität nutzbar.")
        },
        { r->
            val s=disk(r); val n=r.nextInt(2,13)
            sum("$n Server bekommen je ein RAID 1 aus zwei Platten. $USABLE","$n Server, je 2 × $s TB","$n × 2 × $s ÷ 2","TB","Beim Spiegeln bleibt die Hälfte.",0)
        }
    ),
    listOf(
        { r->val s=disk(r);val n=r.nextInt(3,13);sum(USABLE,"RAID 5 aus $n × $s TB","($n − 1) × $s","TB","Die Parität braucht die Kapazität einer Platte.",0) },
        { r->
            val s=disk(r); val n=r.nextInt(2,12)
            sum("Wie viele Platten braucht das RAID 5 mindestens?","${n*s} TB nutzbar, Platten zu $s TB","${n*s} ÷ $s + 1","Platten","Zu den Datenplatten kommt eine für die Parität.",0)
        },
        { r->
            val s=disk(r); val n=r.nextInt(3,10); val price=r.step(60,480,10)
            sum("Was kostet ein nutzbares Terabyte?","RAID 5 aus $n × $s TB, je Platte $price €","$n × $price ÷ (($n − 1) × $s)","€","Alle Platten bezahlen, eine weniger nutzen.")
        },
        { r->val s=disk(r);val n=r.nextInt(4,13);sum(USABLE,"$n × $s TB: RAID 5, davon 1 Platte als Hot Spare","($n − 1 − 1) × $s","TB","Eine Platte wartet als Reserve, eine weitere geht für die Parität ab.",0) },
        { r->val s=disk(r);val n=r.nextInt(3,13);sum("Wie viel Prozent der gekauften Kapazität sind nutzbar?","RAID 5 aus $n × $s TB","($n − 1) ÷ $n × 100","%","Nutzbar sind ${n-1} von $n Platten.") }
    ),
    listOf(
        { r->val s=disk(r);val n=r.nextInt(4,17);sum(USABLE,"RAID 6 aus $n × $s TB","($n − 2) × $s","TB","Die Parität braucht die Kapazität zweier Platten.",0) },
        { r->val s=disk(r);val n=2*r.nextInt(2,9);sum(USABLE,"RAID 10 aus $n × $s TB","$n ÷ 2 × $s","TB","Pro gespiegeltem Paar zählt eine Platte.",0) },
        { r->
            val s=disk(r); val n=r.nextInt(2,13)
            sum("Wie viele Platten braucht das RAID 6 mindestens?","${n*s} TB nutzbar, Platten zu $s TB","${n*s} ÷ $s + 2","Platten","Zu den Datenplatten kommen zwei für die Parität.",0)
        },
        { r->
            val s=disk(r); val n=2*r.nextInt(3,8)
            sum("Wie viele Terabyte mehr bietet RAID 5 gegenüber RAID 10?","$n × $s TB","($n − 1) × $s − $n ÷ 2 × $s","TB","RAID 5 verliert eine Platte, RAID 10 die Hälfte.",0)
        },
        { r->
            val s=disk(r); val n=2*r.nextInt(2,7); val price=r.step(60,480,10); val six=r.nextBoolean()
            sum("Was kostet ein nutzbares Terabyte?","RAID ${if(six)6 else 10} aus $n × $s TB, je Platte $price €",
                if(six)"$n × $price ÷ (($n − 2) × $s)" else "$n × $price ÷ ($n ÷ 2 × $s)","€",if(six)"Zwei Platten gehen für die Parität ab." else "Die Hälfte geht für die Spiegelung ab.")
        },
        { r->
            val kinds=listOf("RAID 0" to 0,"RAID 1" to 1,"RAID 5" to 1,"RAID 6" to 2)
            val (name,ok)=kinds.random(r); val n=if(name=="RAID 1")2 else r.nextInt(4,13); val words=listOf("keine","eine","zwei","drei")
            PickAsk("Wie viele Platten dürfen gleichzeitig ausfallen, ohne dass Daten verloren gehen?","$name aus $n × ${disk(r)} TB",words,ok,"$name verkraftet ${if(ok==0)"keinen Ausfall" else if(ok==1)"den Ausfall einer Platte" else "den Ausfall zweier Platten"}.")
        }
    )
)

// ---- Power ------------------------------------------------------------------------------------

private fun load(r:Random)=r.of("PC" to r.step(80,400,10),"Monitor" to r.step(15,60,5),"Drucker" to r.step(200,900,20),"Notebook" to r.step(30,90,5),
    "Switch" to r.step(20,150,5),"Server" to r.step(200,900,10))
private val power:List<List<Maker>> = listOf(
    listOf(
        { r->
            val u=r.of(5,12,20,48,230,230); val i=num(r.step(2,50)/10.0)
            sum("Welche Leistung nimmt das Gerät auf?","$u V, $i A","$u × $i","W","Leistung = Spannung × Stromstärke.")
        },
        { r->
            val u=r.of(5,12,20,48,230,230); val i=r.step(2,50)
            sum("Welche Stromstärke fließt?","${num(u*i/10.0)} W an $u V","${num(u*i/10.0)} ÷ $u","A","Stromstärke = Leistung ÷ Spannung.")
        },
        { r->
            val a=r.nextInt(2,13); val pc=r.step(80,400,10); val b=r.nextInt(2,25); val screen=r.step(15,60,5)
            sum("Wie viel Leistung brauchen alle Geräte zusammen?","$a PCs zu $pc W, $b Monitore zu $screen W","$a × $pc + $b × $screen","W")
        }
    ),
    listOf(
        { r->
            val (name,p)=load(r); val h=r.nextInt(2,25); val d=r.of(1,5,7,20,22,30)
            sum("Wie viele Kilowattstunden verbraucht das Gerät?","$name $p W, $h h am Tag, ${if(d==1)"1 Tag" else "$d Tage"}","$p × $h × $d ÷ 1000","kWh","Wattstunden durch 1.000 teilen.")
        },
        { r->
            val kwh=r.step(50,4000,10); val ct=r.nextInt(25,43)
            sum("Was kostet dieser Verbrauch?","${num(kwh)} kWh zu $ct ct/kWh","${num(kwh)} × $ct ÷ 100","€","100 Cent sind 1 Euro.")
        },
        { r->
            val wh=r.step(100,2000,50); val w=r.step(100,900,50)
            sum("Wie viele Minuten überbrückt die USV einen Stromausfall?","Akku ${num(wh)} Wh, Last $w W","${num(wh)} ÷ $w × 60","min","Energie ÷ Leistung ergibt Stunden.")
        },
        { r->
            val cams=r.nextInt(3,13); val a=r.of(4,7,13); val phones=r.nextInt(3,20); val b=r.of(3,5,6); val spare=r.step(10,200,5)
            sum("Der Switch versorgt Geräte per PoE. Wie viel Watt bleiben frei?","Budget ${cams*a+phones*b+spare} W, $cams Kameras zu $a W, $phones Telefone zu $b W",
                "${cams*a+phones*b+spare} − $cams × $a − $phones × $b","W")
        }
    ),
    listOf(
        { r->
            val (name,p)=load(r); val h=r.nextInt(4,25); val d=r.of(220,230,250,365); val ct=r.nextInt(25,43)
            sum("Wie hoch sind die Stromkosten im Jahr?","$name $p W, $h h am Tag, $d Tage, $ct ct/kWh","$p × $h × $d ÷ 1000 × $ct ÷ 100","€","Erst die Kilowattstunden, dann mal Preis in Euro.")
        },
        { r->
            val new=r.step(30,150,5); val old=new+r.step(20,200,5); val h=r.nextInt(6,25); val d=r.of(220,250,365); val ct=r.nextInt(25,43)
            sum("Wie viel Euro Stromkosten spart das neue Gerät im Jahr?","Alt $old W, neu $new W, $h h an $d Tagen, $ct ct/kWh","($old − $new) × $h × $d ÷ 1000 × $ct ÷ 100","€","Nur der Unterschied der Leistung zählt.")
        },
        { r->
            val out=r.step(100,900,10); val eta=r.of(80,85,87,90,92,94)
            sum("Wie viel Leistung zieht das Netzteil aus der Steckdose?","Abgabe $out W, Wirkungsgrad $eta %","$out ÷ ${num(eta/100.0)}","W","Aufnahme = Abgabe ÷ Wirkungsgrad.")
        },
        { r->
            val w=r.step(200,3000,20); val phi=r.of(70,80,90,95)
            sum("Welche Scheinleistung muss die USV mindestens liefern?","${num(w)} W, Leistungsfaktor ${num(phi/100.0)}","${num(w)} ÷ ${num(phi/100.0)}","VA","Scheinleistung = Wirkleistung ÷ Leistungsfaktor.")
        },
        { r->
            val save=r.step(20,300,5); val extra=save*r.nextInt(2,9)/2
            sum("Nach wie vielen Jahren hat sich der Mehrpreis gelohnt?","${eur(extra*100)} Mehrpreis, ${eur(save*100)} Stromersparnis im Jahr","${num(extra)} ÷ $save","Jahre","Mehrpreis ÷ jährliche Ersparnis.")
        }
    )
)

// ---- Logic ------------------------------------------------------------------------------------

/** A logic expression over A, B and C with its value. [outer] says whether it needs brackets inside another one. */
private class Gate(val text:String,val outer:Boolean,val value:(Boolean,Boolean,Boolean)->Boolean)
private val gates=listOf<Pair<String,(Boolean,Boolean)->Boolean>>("UND" to { a,b->a && b },"ODER" to { a,b->a || b },"XOR" to { a,b->a!=b },
    "NAND" to { a,b->!(a && b) },"NOR" to { a,b->!(a || b) })
private val inputs=listOf(Gate("A",false) { a,_,_->a },Gate("B",false) { _,b,_->b },Gate("C",false) { _,_,c->c })
private fun Gate.inner()=if(outer)"($text)" else text
private fun not(g:Gate)=Gate("NICHT ${g.inner()}",false) { a,b,c->!g.value(a,b,c) }
private fun join(r:Random,x:Gate,y:Gate,upTo:Int):Gate {
    val (name,f)=gates[r.nextInt(upTo)]
    return Gate("${x.inner()} $name ${y.inner()}",true) { a,b,c->f(x.value(a,b,c),y.value(a,b,c)) }
}
/** Two gates over all three inputs; with [hard] also NAND, NOR and one more NICHT or a third gate. */
private fun expression(r:Random,hard:Boolean):Gate {
    val (x,y,z)=inputs.shuffled(r)
    val kinds=if(hard)5 else 3
    fun leaf(g:Gate)=if(r.nextInt(if(hard)2 else 4)==0)not(g) else g
    val first=join(r,leaf(x),leaf(y),kinds).let { if(hard && r.nextInt(3)==0)not(it) else it }
    val rest=if(hard && r.nextBoolean())join(r,leaf(z),leaf(x),kinds) else leaf(z)
    return if(r.nextBoolean())join(r,first,rest,kinds) else join(r,rest,first,kinds)
}
private fun bit(x:Boolean)=if(x)"1" else "0"
private fun evaluate(g:Gate,r:Random,names:Int):Ask {
    val (a,b,c)=List(3) { r.nextBoolean() }
    val shown="A = ${bit(a)}, B = ${bit(b)}"+if(names>2)", C = ${bit(c)}" else ""
    return PickAsk("Welchen Wert liefert ${g.text}?",shown,listOf("0","1"),if(g.value(a,b,c))1 else 0,"${g.text} ergibt bei $shown: ${bit(g.value(a,b,c))}")
}
/** A comparison of [name] with [limit]: its text, its opposite and its value. */
private class Test(val name:String,val limit:Int,val op:String) {
    val text="$name $op ${num(limit)}"
    val opposite="$name ${mapOf(">" to "≤","<" to "≥","≥" to "<","≤" to ">")[op]} ${num(limit)}"
    /** The usual mistake: the direction turned, the border left as it was. */
    val turned="$name ${mapOf(">" to "<","<" to ">","≥" to "≤","≤" to "≥")[op]} ${num(limit)}"
    fun holds(v:Int)=when(op) { ">"->v>limit; "<"->v<limit; "≥"->v>=limit; else->v<=limit }
}
private val measures=listOf(Triple("Menge",5,100),Triple("Rabatt",2,30),Triple("Bestand",5,200),Triple("Alter",16,65),Triple("Umsatz",100,900),Triple("Tage",3,60),Triple("Punkte",10,100))
private fun tests(r:Random)=measures.shuffled(r).take(2).map { (name,from,to)->Test(name,r.nextInt(from,to),r.of(">","<","≥","≤")) }
private fun near(r:Random,t:Test)=(t.limit+r.of(-3,-1,0,0,1,4)).coerceAtLeast(0)
private fun condition(r:Random,negate:Boolean):Ask {
    val (x,y)=tests(r)
    val vx=near(r,x); val vy=near(r,y)
    val and=r.nextBoolean()
    val inner="(${x.text}) ${if(and)"UND" else "ODER"} (${y.text})"
    val plain=if(and)x.holds(vx) && y.holds(vy) else x.holds(vx) || y.holds(vy)
    fun word(b:Boolean)=if(b)"wahr" else "falsch"
    return either("Ist die Bedingung wahr? ${if(negate)"NICHT [$inner]" else inner}","${x.name} = ${num(vx)}, ${y.name} = ${num(vy)}","wahr","falsch",plain!=negate,
        "${x.text} ist ${word(x.holds(vx))}, ${y.text} ist ${word(y.holds(vy))}. Zusammen: ${word(plain!=negate)}")
}
private val logic:List<List<Maker>> = listOf(
    listOf(
        { r->
            val (x,y)=inputs.take(2).shuffled(r).map { if(r.nextInt(3)==0)not(it) else it }
            evaluate(join(r,x,y,3),r,2)
        },
        { r->condition(r,false) },
        { r->
            val a=r.nextInt(1,16); val b=r.nextInt(1,16); val k=r.nextInt(3)
            fun text(n:Int)=(n and 15).toString(2).padStart(4,'0')
            val all=listOf(a and b,a or b,a xor b)
            pick(r,"Verknüpfe jede Stelle einzeln. Was kommt heraus?","${text(a)} ${gates[k].first} ${text(b)}",text(all[k]),
                (all+a.inv()+(all[k] xor 1)+(all[k] xor 8)+(all[k] xor 4)).map(::text),listOf("UND: 1 nur, wenn beide 1 sind.","ODER: 1, wenn mindestens eine 1 ist.","XOR: 1, wenn beide verschieden sind.")[k]+" ${text(a)} ${gates[k].first} ${text(b)} = ${text(all[k])}")
        }
    ),
    listOf(
        { r->evaluate(expression(r,false),r,3) },
        { r->condition(r,true) },
        { r->
            val a=r.nextInt(5,255) or 4; val b=r.nextInt(5,255) or 4; val k=r.nextInt(3)
            val n=listOf(a and b,a or b,a xor b)[k]
            DialAsk("Verknüpfe die beiden Bytes Bit für Bit.","${byteText(a)} ${gates[k].first} ${byteText(b)}",RiddleInput.BITS,n,"Ergebnis: ${byteText(n)}")
        }
    ),
    listOf(
        { r->evaluate(expression(r,true),r,3) },
        { r->
            val (x,y)=tests(r)
            val and=r.nextBoolean(); val op=if(and)"UND" else "ODER"; val other=if(and)"ODER" else "UND"
            pick(r,"Welche Bedingung bedeutet dasselbe?","NICHT (${x.text} $op ${y.text})","${x.opposite} $other ${y.opposite}",
                listOf("${x.opposite} $op ${y.opposite}","${x.turned} $other ${y.turned}","${x.text} $other ${y.text}"),"NICHT dreht jeden Vergleich um, und aus $op wird $other (De Morgan).")
        },
        { r->
            val g=expression(r,r.nextBoolean())
            val n=(0..7).count { g.value(it and 4!=0,it and 2!=0,it and 1!=0) }
            pick(r,"Wahrheitstabelle mit A, B und C: Wie viele der 8 Zeilen ergeben 1?",g.text,"$n",listOf(n+1,n-1,n+2,n-2,n+3,n-3).filter { it in 0..8 }.map { "$it" },"Alle 8 Kombinationen durchgehen. Eine 1 ergibt sich $n-mal.")
        }
    )
)

// ---- Rule of three, distribution, stock -------------------------------------------------------

private val goods=listOf("Lizenzen","Druckerpatronen","Monitore","Headsets","Webcams","Tastaturen","Dockingstations","Toner","Netzteile","Schulungsplätze")
private val rule3:List<List<Maker>> = listOf(
    listOf(
        { r->
            val a=r.nextInt(2,13); val price=r.step(5,300,5); var b=r.nextInt(2,25); if(b==a)b++
            val what=goods.random(r)
            sum("Der Einzelpreis bleibt gleich. Was kosten $b $what?","$a $what kosten ${num(a*price)} €","${num(a*price)} ÷ $a × $b","€","Erst den Einzelpreis berechnen.")
        },
        { r->
            val a=r.nextInt(3,16); val each=r.nextInt(2,13); var b=r.nextInt(10,80); if(b==a)b++
            val what=r.of("Rechnungen","Tickets","Bestellungen","Datensätze")
            sum("Wie viele Minuten dauern $b $what bei gleichem Tempo?","$a $what in ${a*each} Minuten","${a*each} ÷ $a × $b","min","Erst die Zeit für einen Vorgang berechnen.")
        },
        { r->
            val rate="1,"+"${r.nextInt(2,25)}".padStart(2,'0'); val x=r.step(20,900,5)
            if(r.nextBoolean())sum("Was kostet die Software in Euro?","$x $, Kurs: 1 € = $rate $","$x ÷ $rate","€","Dollar durch den Kurs teilen.")
            else sum("Wie viele Dollar sind das?","$x €, Kurs: 1 € = $rate $","$x × $rate","$","Euro mal Kurs.")
        }
    ),
    listOf(
        { r->
            val work=r.of(12,18,24,30,36,40,48,60,72,80,84,90,96,120,144,180); val teams=(2..15).filter { work%it==0 }.shuffled(r)
            val what=r.of("Leute brauchen für den Rollout","Leute brauchen für die Inventur","Leute brauchen für die Umstellung","Leute brauchen für den Umzug")
            sum("Wie viele Tage brauchen ${teams[1]} Leute bei gleichem Tempo?","${teams[0]} $what ${work/teams[0]} Tage","${teams[0]} × ${work/teams[0]} ÷ ${teams[1]}","Tage","Mehr Leute, weniger Tage: Die Arbeit in Personentagen bleibt gleich.")
        },
        { r->
            val a=r.nextInt(5,60); val p=r.step(10,200,2); val b=r.nextInt(5,60); val q=p+r.step(2,60,2)
            sum("Wie hoch ist der durchschnittliche Preis je Stück?","$a Stück zu $p €, $b Stück zu $q €","($a × $p + $b × $q) ÷ ($a + $b)","€","Gesamtwert ÷ Gesamtmenge.")
        },
        { r->
            val day=r.nextInt(3,60); val lead=r.nextInt(2,16); val min=r.step(10,300,5)
            sum("Bei welchem Bestand muss nachbestellt werden (Meldebestand)?","$day Stück am Tag, $lead Tage Lieferzeit, Mindestbestand $min","$day × $lead + $min","Stück","Tagesverbrauch × Lieferzeit + Mindestbestand.",0)
        },
        { r->
            val day=r.nextInt(3,40); val days=r.nextInt(4,45); val min=r.step(10,200,5)
            sum("Nach wie vielen Tagen ist der Mindestbestand erreicht?","Bestand ${num(day*days+min)}, Mindestbestand $min, Verbrauch $day am Tag","(${num(day*days+min)} − $min) ÷ $day","Tage",decimals=0)
        },
        { r->
            val n=r.nextInt(2,7); val part=r.of(50,60,75,80); val days=r.nextInt(4,40)
            val work=n*part*days/100.0
            sum("Wie viele Arbeitstage dauert das Projekt?","${num(work)} Personentage, $n Leute zu je $part % verfügbar","${num(work)} ÷ ($n × ${num(part/100.0)})","Tage","Aufwand ÷ verfügbare Leistung je Tag.")
        }
    ),
    listOf(
        { r->
            val per=r.nextInt(2,20)*50; val a=r.nextInt(2,7); val h=r.nextInt(2,6); val b=r.nextInt(2,9); val k=r.nextInt(2,9)
            sum("Wie viele Seiten schaffen $b gleiche Drucker in $k Stunden?","$a Drucker: ${num(a*h*per)} Seiten in $h Stunden","${num(a*h*per)} ÷ $a ÷ $h × $b × $k","Seiten","Erst die Leistung je Drucker und Stunde berechnen.",0)
        },
        { r->
            val a=r.nextInt(2,9); val h=r.nextInt(5,9); val d=r.nextInt(4,21); var b=r.nextInt(2,9); if(b==a)b++; val k=r.nextInt(4,9)
            sum("Wie viele Tage brauchen $b Leute, die $k Stunden am Tag arbeiten?","$a Leute, $h Stunden am Tag, $d Tage","$a × $h × $d ÷ ($b × $k)","Tage","Erst alle Arbeitsstunden berechnen, dann neu verteilen.")
        },
        { r->
            val parts=List(3) { r.step(20,200,10) }; val each=r.nextInt(8,60); val k=r.nextInt(3); val name=listOf("Vertrieb","IT","Lager")
            val all=parts.sum()
            sum("Die Miete wird nach Fläche verteilt. Wie viel trägt ${listOf("der Vertrieb","die IT","das Lager")[k]}?","${num(all*each)} € · ${name.indices.joinToString(", ") { "${name[it]} ${parts[it]} m²" }}",
                "${num(all*each)} ÷ (${parts.joinToString(" + ")}) × ${parts[k]}","€","Erst die Miete je Quadratmeter berechnen.")
        },
        { r->
            val turn=r.of(3,4,5,6,8,9,10,12); val stock=r.step(2000,60000,500)
            sum("Wie viele Tage liegt die Ware im Durchschnitt im Lager? (1 Jahr = 360 Tage)","Wareneinsatz ${num(turn*stock)} €, Ø Lagerbestand ${num(stock)} €","360 ÷ (${num(turn*stock)} ÷ ${num(stock)})","Tage","Lagerdauer = 360 ÷ Umschlagshäufigkeit.")
        },
        { r->
            val lot=r.step(50,600,50); val n=r.nextInt(2,25); val cost=r.step(20,90,5); val keep=r.step(20,200,10)/10.0
            sum("Bestellkosten plus Lagerkosten im Jahr? Im Schnitt liegt die halbe Bestellmenge im Lager.","${num(lot*n)} Stück im Jahr, je Bestellung $lot Stück und $cost €, Lagerung ${num(keep)} € je Stück",
                "${num(lot*n)} ÷ $lot × $cost + $lot ÷ 2 × ${num(keep)}","€","Bestellungen × Kosten + halbe Menge × Lagerung.")
        }
    )
)

// ---- Percentages ------------------------------------------------------------------------------

private val percent:List<List<Maker>> = listOf(
    listOf(
        { r->
            val price=r.step(40,1900,10); val p=r.of(3,5,8,10,12,15,20,25,30)
            sum("Wie viele Euro sparst du durch den Rabatt?","${num(price)} € Listenpreis, $p % Rabatt","${num(price)} × $p ÷ 100","€","Prozentwert = Grundwert × Prozentsatz ÷ 100.")
        },
        { r->
            val net=r.step(20,1900,5)
            sum("Wie viel zahlst du einschließlich Umsatzsteuer?","${num(net)} € netto zuzüglich 19 % USt","${num(net)} × 1,19","€","Brutto sind 119 % vom Nettopreis.")
        },
        { r->
            val p=r.nextInt(2,96); val all=r.of(50,100,200,300,400,500,600,800,1000,1200,1500,2000)
            val what=r.of("Tickets sind gelöst","Kunden haben gekündigt","Rechnungen kommen digital","Befragten sind zufrieden")
            sum("Wie viel Prozent sind das?","${num(all*p/100)} von ${num(all)} $what","${num(all*p/100)} ÷ ${num(all)} × 100","%","Prozentsatz = Prozentwert ÷ Grundwert × 100.")
        }
    ),
    listOf(
        { r->
            val net=r.step(20,1900,5)
            sum("Wie hoch ist der Preis ohne Umsatzsteuer?","${eur(net*119)} brutto inkl. 19 % USt","${num(net*1.19)} ÷ 1,19","€","Der Bruttopreis entspricht 119 %.")
        },
        { r->
            val bill=r.step(200,9000,50); val s=r.of(2,3)
            sum("Du zahlst rechtzeitig mit Skonto. Welchen Betrag überweist du?","Rechnung ${num(bill)} €, $s % Skonto","${num(bill)} × (100 − $s) ÷ 100","€","Nach Skonto bleiben ${100-s} % zu zahlen.")
        },
        { r->
            val list=r.step(40,1900,20); val p=r.of(5,10,15,20,25,30,40)
            sum("Wie teuer war das Gerät vor dem Rabatt?","${eur(list*(100-p))} nach $p % Rabatt","${num(list*(100-p)/100.0)} ÷ ${factor(-p)}","€","Der neue Preis entspricht ${100-p} %, nicht 100 %.")
        },
        { r->
            val old=r.step(20,900,10); val p=r.nextInt(4,61)
            sum("Um wie viel Prozent ist der Umsatz gewachsen?","von ${num(old*100)} € auf ${num(old*(100+p))} €","(${num(old*(100+p))} − ${num(old*100)}) ÷ ${num(old*100)} × 100","%","Teile die Änderung immer durch den alten Wert.")
        },
        { r->
            val gross=r.step(1200,5500,20); val (name,rate)=r.of("Rentenversicherung" to "9,3","Arbeitslosenversicherung" to "1,3","Krankenversicherung" to "7,3","Krankenversicherung mit Zusatzbeitrag" to "8,75")
            sum("Wie viel wird vom Bruttolohn abgezogen?","${num(gross)} € brutto, $name $rate % Arbeitnehmeranteil","${num(gross)} × $rate ÷ 100","€","Der Arbeitnehmer trägt nur seinen Anteil.")
        },
        { r->
            val visits=r.step(1000,30000,1000); val p=r.nextInt(4,61)
            sum("Wie hoch ist die Conversion-Rate des Onlineshops?","${num(visits)} Besuche, ${num(visits/1000*p)} Bestellungen","${num(visits/1000*p)} ÷ ${num(visits)} × 100","%","Bestellungen ÷ Besuche × 100.")
        }
    ),
    listOf(
        { r->
            val list=r.step(300,9000,50); val rab=r.of(5,8,10,12,15,20,25); val s=r.of(2,3)
            sum("Erst Rabatt, dann Skonto. Welchen Betrag überweist du?","${num(list)} € Liste, $rab % Rabatt, $s % Skonto","${num(list)} × ${factor(-rab)} × ${factor(-s)}","€","Das Skonto gilt für den bereits rabattierten Betrag.")
        },
        { r->
            val from=r.nextInt(2,31); val to=from+r.nextInt(1,15)
            sum("Um wie viel Prozent (nicht Prozentpunkte) ist die Quote gestiegen?","${r.of("Retourenquote","Klickrate","Ausfallquote","Rücklaufquote")} von $from % auf $to %","($to − $from) ÷ $from × 100","%","${if(to-from==1)"Es ist 1 Prozentpunkt" else "Es sind ${to-from} Prozentpunkte"}. Für Prozent durch die alte Quote teilen.")
        },
        { r->
            val a=r.of(30,35,40,45,50); val b=r.of(20,25,30); val c=100-a-b; val (x,y,z)=List(3) { r.nextInt(1,11) }
            sum("Nutzwertanalyse: Wie viele Punkte erreicht das Angebot insgesamt?","Preis $a %: $x P. · Service $b %: $y P. · Qualität $c %: $z P.",
                "$x × ${num(a/100.0)} + $y × ${num(b/100.0)} + $z × ${num(c/100.0)}","Punkte","Jede Bewertung mit ihrem Gewicht malnehmen, dann zusammenzählen.")
        },
        { r->
            val sla=r.of(980,985,990,992,995,997,998,999); val (hours,span)=r.of(8760 to "Jahr mit 8.760 Stunden",720 to "Monat mit 720 Stunden",168 to "Woche mit 168 Stunden",2000 to "Jahr mit 2.000 Servicestunden",4380 to "Halbjahr mit 4.380 Stunden",2160 to "Quartal mit 2.160 Stunden")
            sum("Wie viele Stunden darf der Dienst laut SLA höchstens ausfallen?","${num(sla/10.0)} % Verfügbarkeit, $span","${num(hours)} × (100 − ${num(sla/10.0)}) ÷ 100","h","Erlaubt ist nur der Rest bis 100 %.")
        },
        { r->
            val hours=r.of(720,744,2000,2160,8760); val out=r.step(1,60)
            sum("Welche Verfügbarkeit hatte der Server?","${num(hours)} Stunden Servicezeit, $out Stunden Ausfall","(${num(hours)} − $out) ÷ ${num(hours)} × 100","%","Tatsächliche Laufzeit ÷ vereinbarte Zeit × 100.")
        },
        { r->
            val x=r.step(20,900,10)*100; val p=r.nextInt(2,21); val q=r.nextInt(2,21); val down=r.nextInt(3)==0
            sum("Wie hoch ist der Umsatz nach zwei Jahren?","${num(x)} €, erst +$p %, dann ${if(down)"−" else "+"}$q %","${num(x)} × ${factor(p)} × ${factor(if(down)-q else q)}","€","Die zweite Änderung gilt für den schon veränderten Wert.")
        },
        { r->
            val spend=r.step(200,6000,100); val roi=r.step(10,300,5)
            if(r.nextBoolean())sum("Werbung: Welchen ROI in Prozent hat die Kampagne?","${num(spend)} € Kosten, ${num(spend/100*(100+roi))} € zusätzlicher Gewinn vor Werbekosten","(${num(spend/100*(100+roi))} − ${num(spend)}) ÷ ${num(spend)} × 100","%","(Ertrag − Kosten) ÷ Kosten × 100.")
            else { val orders=r.nextInt(8,200);sum("Was kostet ein gewonnener Kunde (CPA)?","${num(spend)} € Werbekosten, $orders neue Kunden","${num(spend)} ÷ $orders","€","Werbekosten ÷ Zahl der gewonnenen Kunden.") }
        }
    )
)

// ---- Trade calculation ------------------------------------------------------------------------

private val trade:List<List<Maker>> = listOf(
    listOf(
        { r->
            val list=r.step(100,4000,20); val p=r.of(5,10,15,20,25,30)
            sum("Wie hoch ist der Zieleinkaufspreis?","Listeneinkaufspreis ${num(list)} €, $p % Liefererrabatt","${num(list)} × ${factor(-p)}","€","Listeneinkaufspreis − Rabatt = Zieleinkaufspreis.")
        },
        { r->
            val ziel=r.step(100,4000,50); val s=r.of(2,3)
            sum("Wie hoch ist der Bareinkaufspreis?","Zieleinkaufspreis ${num(ziel)} €, $s % Liefererskonto","${num(ziel)} × ${factor(-s)}","€","Zieleinkaufspreis − Skonto = Bareinkaufspreis.")
        },
        { r->
            val bez=r.step(40,1500,20); val p=r.of(10,15,20,25,30,35,40)
            sum("Wie hoch sind die Selbstkosten?","Bezugspreis ${num(bez)} €, $p % Handlungskosten","${num(bez)} × ${factor(p)}","€","Bezugspreis + Handlungskosten = Selbstkosten.")
        },
        { r->
            val v=r.step(5,400,5); val db=r.step(5,200,5)
            sum("Wie hoch ist der Deckungsbeitrag je Stück?","Verkaufspreis ${v+db} €, variable Kosten $v €","${v+db} − $v","€","Verkaufspreis − variable Kosten je Stück.")
        }
    ),
    listOf(
        { r->
            val list=r.step(200,4000,50); val rab=r.of(5,10,15,20,25); val s=r.of(2,3); val bk=r.step(10,120,5)
            sum("Wie hoch ist der Bezugspreis?","Liste ${num(list)} €, $rab % Rabatt, $s % Skonto, $bk € Bezugskosten","${num(list)} × ${factor(-rab)} × ${factor(-s)} + $bk","€","Bezugskosten erst nach Rabatt und Skonto addieren.")
        },
        { r->
            val bez=r.step(100,2000,20); val hk=r.of(10,15,20,25,30,40); val g=r.of(5,8,10,12,15,20,25)
            sum("Wie hoch ist der Barverkaufspreis?","Bezugspreis ${num(bez)} €, $hk % Handlungskosten, $g % Gewinn","${num(bez)} × ${factor(hk)} × ${factor(g)}","€","Den Gewinn auf die Selbstkosten aufschlagen.")
        },
        { r->
            val v=r.step(5,150,5); val db=r.step(5,80,5); val n=r.step(20,900,10)
            sum("Ab wie vielen Stück entsteht kein Verlust mehr (Break-even)?","Fixkosten ${num(db*n)} €, Preis ${v+db} €, variable Kosten $v € je Stück","${num(db*n)} ÷ (${v+db} − $v)","Stück","Fixkosten ÷ Deckungsbeitrag je Stück.",0)
        },
        { r->
            val v=r.step(5,150,5); val db=r.step(5,80,5); val n=r.step(50,900,10); val fix=r.step(5,(db*n*8/1000).coerceAtLeast(5))*100
            if(db*n>fix)sum("Wie hoch ist der Gewinn?","${num(n)} Stück zu ${v+db} €, variable Kosten $v € je Stück, Fixkosten ${num(fix)} €","${num(n)} × (${v+db} − $v) − ${num(fix)}","€","Gesamter Deckungsbeitrag − Fixkosten.")
            else sum("Wie hoch ist der gesamte Deckungsbeitrag?","${num(n)} Stück zu ${v+db} €, variable Kosten $v € je Stück","${num(n)} × (${v+db} − $v)","€","Menge × Deckungsbeitrag je Stück.")
        },
        { r->
            val goods=r.step(40,900,10)*1000; val p=r.nextInt(8,61)
            sum("Mit welchem Handlungskostenzuschlag rechnet der Betrieb?","Wareneinsatz ${num(goods)} €, Handlungskosten ${num(goods/100*p)} €","${num(goods/100*p)} ÷ ${num(goods)} × 100","%","Handlungskosten ÷ Wareneinsatz × 100.")
        },
        ::offers
    ),
    listOf(
        { r->
            val list=r.step(200,3000,50); val rab=r.of(5,10,15,20); val s=r.of(2,3); val bk=r.step(10,100,5); val hk=r.of(20,25,30,40)
            sum("Wie hoch sind die Selbstkosten?","Liste ${num(list)} €, $rab % Rabatt, $s % Skonto, $bk € Bezugskosten, $hk % Handlungskosten",
                "(${num(list)} × ${factor(-rab)} × ${factor(-s)} + $bk) × ${factor(hk)}","€","Erst der Bezugspreis, dann die Handlungskosten darauf.")
        },
        { r->
            val bar=r.step(80,2000,20); val s=r.of(2,3); val rab=r.of(5,10,15,20)
            sum("Welcher Listenverkaufspreis (netto) gehört in die Preisliste?","Barverkaufspreis ${num(bar)} €, $s % Kundenskonto, $rab % Kundenrabatt","${num(bar)} ÷ ${factor(-s)} ÷ ${factor(-rab)}","€","Skonto und Rabatt gehen vom höheren Preis ab, deshalb teilen.")
        },
        { r->
            val price=r.step(100,3000,20); val g=r.of(5,8,10,12,15,20,25); val hk=r.of(15,20,25,30,40)
            sum("Der Markt gibt den Preis vor. Wie hoch darf der Bezugspreis höchstens sein?","Barverkaufspreis ${num(price)} €, $g % Gewinn, $hk % Handlungskosten","${num(price)} ÷ ${factor(g)} ÷ ${factor(hk)}","€","Rückwärts rechnen: Zuschläge teilt man heraus.")
        },
        { r->
            val bez=r.step(100,1500,20); val hk=r.of(15,20,25,30,40); val g=r.nextInt(3,31); val self=bez*(100+hk)
            sum("Wie viel Prozent Gewinn bleiben, gemessen an den Selbstkosten?","Bezugspreis ${num(bez)} €, $hk % Handlungskosten, Verkauf bar für ${eur(self*(100+g)/100)}",
                "(${num(self*(100+g)/100/100.0)} − ${num(self/100.0)}) ÷ ${num(self/100.0)} × 100","%","Selbstkosten: ${num(bez)} × ${factor(hk)} = ${eur(self)}.")
        },
        { r->
            val buy=r.step(40,900,10); val sell=buy+r.step(10,600,10); val margin=r.nextBoolean()
            if(margin)sum("Wie hoch ist die Handelsspanne?","Bezugspreis ${num(buy)} €, Verkaufspreis netto ${num(sell)} €","(${num(sell)} − ${num(buy)}) ÷ ${num(sell)} × 100","%","Die Spanne bezieht sich auf den Verkaufspreis.")
            else sum("Wie hoch ist der Kalkulationszuschlag?","Bezugspreis ${num(buy)} €, Verkaufspreis netto ${num(sell)} €","(${num(sell)} − ${num(buy)}) ÷ ${num(buy)} × 100","%","Der Zuschlag bezieht sich auf den Bezugspreis.")
        },
        { r->
            val v=r.step(5,150,5); val db=r.step(10,80,5); val n=r.step(40,900,20); val gain=r.nextInt(1,(db*n/200).coerceAtLeast(2))*100
            sum("Wie viele Stück bringen genau den gewünschten Gewinn?","Fixkosten ${num(db*n-gain)} €, Gewinnziel ${num(gain)} €, Preis ${v+db} €, variabel $v € je Stück",
                "(${num(db*n-gain)} + ${num(gain)}) ÷ (${v+db} − $v)","Stück","Der Deckungsbeitrag muss Fixkosten und Gewinn decken.",0)
        }
    )
)
/** Two offers with different terms: which one is cheaper in the end? */
private fun offers(r:Random):Ask {
    while(true) {
        val a=r.step(400,3000,20); val rab=r.of(5,10,15,20); val b=a*(100-rab)/100+r.step(-60,80,5); val s=r.of(2,3); val post=r.step(5,60,5)
        val first=a*(100-rab); val second=b*(100-s)+post*100
        if(kotlin.math.abs(first-second)<200)continue
        return either("Welches Angebot ist am Ende günstiger?","A: ${num(a)} €, $rab % Rabatt, frei Haus · B: ${num(b)} €, $s % Skonto, $post € Fracht","Angebot A","Angebot B",first<second,
            "A kostet ${eur(first)}, B kostet ${eur(second)}.")
    }
}

// ---- Interest, depreciation, profitability ----------------------------------------------------

private val months=listOf("Januar","Februar","März","April","Mai","Juni","Juli","August","September","Oktober","November","Dezember")
/** Something to depreciate: a price that divides evenly over the years and months of its useful life. */
private fun asset(r:Random):Triple<String,Int,Int> {
    val (name,years)=r.of("Firmenwagen" to 6,"Büromöbel" to 13,"Maschine" to 8,"Kopierer" to 7,"Telefonanlage" to 10,"Stahlschränke" to 14,"Präsentationsanlage" to 8)
    return Triple(name,years,years*12*r.step(20,300,5))
}
private val interest:List<List<Maker>> = listOf(
    listOf(
        { r->
            val k=r.step(1000,40000,500); val p=num(r.step(10,90,5)/10.0)
            sum("Der Kredit läuft genau ein Jahr. Wie hoch sind die Zinsen?","${num(k)} € zu $p %","${num(k)} × $p ÷ 100","€","Zinsen = Kapital × Zinssatz ÷ 100.")
        },
        { r->
            val (name,years,price)=asset(r)
            sum("Wie hoch ist die lineare Abschreibung pro Jahr?","$name ${num(price)} €, Nutzungsdauer $years Jahre","${num(price)} ÷ $years","€","Anschaffungskosten ÷ Nutzungsdauer.")
        },
        { r->
            val k=r.step(1000,40000,500); val p=r.step(10,90,5)
            sum("Welchen Zinssatz hat das Darlehen?","${num(k)} € Darlehen, ${eur(k*p/10)} Zinsen im Jahr","${num(k*p/1000.0)} ÷ ${num(k)} × 100","%","Zinsen ÷ Kapital × 100.")
        }
    ),
    listOf(
        { r->
            val k=r.step(1000,40000,500); val p=num(r.step(20,120,5)/10.0); val t=r.step(10,330,5)
            sum("Wie hoch sind die Zinsen? Rechne mit 360 Tagen im Jahr.","${num(k)} € zu $p % für $t Tage","${num(k)} × $p × $t ÷ 36.000","€","360 Tage × 100 ergeben 36.000.")
        },
        { r->
            val (name,years,price)=asset(r); val n=r.nextInt(1,years)
            sum("Wie hoch ist der Restbuchwert nach ${if(n==1)"einem vollen Jahr" else "$n vollen Jahren"} linearer Abschreibung?","$name ${num(price)} €, Nutzungsdauer $years Jahre","${num(price)} − $n × ${num(price)} ÷ $years","€","Anschaffungskosten minus bisherige Abschreibung.")
        },
        { r->
            val ek=r.step(20,900,10)*1000; val p=r.step(20,250,5)
            sum("Wie hoch ist die Eigenkapitalrentabilität?","Gewinn ${num(ek/1000*p)} €, Eigenkapital ${num(ek)} €","${num(ek/1000*p)} ÷ ${num(ek)} × 100","%","Gewinn ÷ Eigenkapital × 100.")
        },
        { r->
            val save=r.step(1000,20000,500); val half=r.nextInt(3,17)
            sum("Nach wie vielen Jahren hat sich die Software bezahlt gemacht?","${num(save*half/2)} € Anschaffung, ${num(save)} € Einsparung im Jahr","${num(save*half/2)} ÷ ${num(save)}","Jahre","Amortisationszeit = Investition ÷ jährliche Einsparung.")
        },
        { r->
            val sales=r.step(50,900,10)*1000; val p=r.step(10,200,5)
            sum("Wie hoch ist die Umsatzrentabilität?","Gewinn ${num(sales/1000*p)} €, Umsatz ${num(sales)} €","${num(sales/1000*p)} ÷ ${num(sales)} × 100","%","Gewinn ÷ Umsatz × 100.")
        }
    ),
    listOf(
        { r->
            val (name,years,price)=asset(r); val m=r.nextInt(2,13)
            sum("Wie hoch ist die Abschreibung im Kaufjahr? Der Kaufmonat zählt mit.","$name ${num(price)} €, $years Jahre, gekauft im ${months[m-1]}","${num(price)} ÷ $years × (13 − $m) ÷ 12","€",if(m==12)"Es zählt nur ein Monat." else "Es zählen ${13-m} Monate.")
        },
        { r->
            val (name,years,price)=asset(r); val m=r.nextInt(2,13)
            sum("Wie hoch ist der Buchwert am Ende des Kaufjahres? Der Kaufmonat zählt mit.","$name ${num(price)} €, $years Jahre linear, gekauft im ${months[m-1]}","${num(price)} − ${num(price)} ÷ $years × (13 − $m) ÷ 12","€","Anschaffungskosten minus Abschreibung für ${if(m==12)"einen Monat" else "${13-m} Monate"}.")
        },
        { r->
            val s=r.of(2,3); val early=r.of(7,8,10,14); val late=r.of(30,40,45,60); val bill=r.step(500,20000,100); val p=r.nextInt(6,14)
            sum("Du zahlst per Kredit am letzten Skontotag. Wie viel bringt das nach Abzug der Zinsen?","${num(bill)} €, $s % Skonto bis Tag $early, Ziel $late Tage, Kredit $p % (360 Tage)",
                "${num(bill)} × ${num(s/100.0)} − ${num(bill)} × ${factor(-s)} × $p × (${late} − $early) ÷ 36.000","€","Skonto − Zinsen auf den überwiesenen Betrag.")
        },
        { r->
            val years=r.of(4,5,8,10); val loan=years*r.step(1000,9000,500); val p=num(r.step(20,80,5)/10.0); val n=r.nextInt(2,4)
            sum("Tilgungsdarlehen: Wie viele Zinsen fallen im $n. Jahr an?","${num(loan)} € zu $p %, jedes Jahresende ${num(loan/years)} € Tilgung","(${num(loan)} − ${n-1} × ${num(loan/years)}) × $p ÷ 100","€","Zinsen gibt es nur auf die Restschuld.")
        },
        { r->
            val total=r.step(100,900,20)*1000; val profit=r.step(5,60)*1000; val fk=r.step(1,20)*1000
            sum("Wie hoch ist die Gesamtkapitalrentabilität?","Gewinn ${num(profit)} €, Fremdkapitalzinsen ${num(fk)} €, Gesamtkapital ${num(total)} €","(${num(profit)} + ${num(fk)}) ÷ ${num(total)} × 100","%","Zum Gewinn kommen die Zinsen für das Fremdkapital dazu.")
        },
        { r->
            val rate=r.step(100,900,10); val m=r.of(24,36,48); val first=r.step(0,3000,500); val price=rate*m*r.step(70,92)/100/10*10
            sum("Um wie viel Euro ist Leasing insgesamt teurer als Kaufen?","Leasing $m Raten zu $rate €${if(first>0)" + ${num(first)} € Sonderzahlung" else ""}, Kaufpreis ${num(price)} €","$m × $rate${if(first>0)" + ${num(first)}" else ""} − ${num(price)}","€","Alle Zahlungen zusammenzählen, dann den Kaufpreis abziehen.")
        }
    )
)
