package de.tomczyk.lunaut

import java.math.BigInteger
import kotlin.math.*
import kotlin.random.Random

enum class Pilot(val title:String,val power:String) {
    LUNA("Luna","Raumkatze · Ein Schutzschild pro System fängt den ersten Fehler ab."),
    BIT("Bit","Taktroboter · Jede dritte richtige Antwort in Folge zählt dreifach."),
    VEGA("Vega","Sternenrochen · Auf Monden doppelte Punkte und 6 zusätzliche Kristalle.")
}
enum class Moon(val title:String,val rule:String) {
    CACHE("Fundbüro","Eine Aufgabe. Bei Erfolg gibt es 24 Kristalle."),
    LIFE("Medizinmond","Eine Aufgabe. Bei Erfolg reparierst du zwei Herzen."),
    ECHO("Echo","Zwei Aufgaben ohne Auswahl. Dreifache Punkte."),
    RUSH("Komet","Zwei schnelle Aufgaben mit Zeitlimit. Vierfache Punkte."),
    LAB("Zahlencode","Setze ein Byte für bis zu 12 Kristalle. Danach eine Rechenaufgabe mit fünffachen Punkten."),
    GIFT("Werkstatt","Eine Aufgabe. Bei Erfolg erhältst du ein zufälliges Modul oder 20 Kristalle.")
}
data class Rival(val name:String,val topic:String,val module:String,val challenge:String,val contract:String)
private val challenges=listOf("Letzte Aufgabe frei","−15 % Zeit","Eine Zusatzaufgabe","Erste Aufgabe frei","Keine Schildhilfe","Halbe Startserie")
private val contracts=listOf("Perfekt · ×4 am Ende","Freitext · ×3","Jeder zweite Treffer · ×2","Schnelle Lösung · ×2","Finale · ×3")
val rivals=listOf(
    Rival("Graf Skonto","Angebotsvergleich","C02",challenges[0],contracts[0]),
    Rival("Wünschdirwas","Anforderungen","A15",challenges[1],contracts[0]),
    Rival("Docktor Wackelkontakt","Dockingstation","A02",challenges[2],contracts[0]),
    Rival("Lizenzkrake","Lizenzbedarf","A04",challenges[3],contracts[0]),
    Rival("Sub-Netti","Subnetze","A07",challenges[4],contracts[0]),
    Rival("Lord Latenz","Netzleistung","A06",challenges[5],contracts[0]),
    Rival("Ticketoni","Priorisierung","A05",challenges[0],contracts[1]),
    Rival("Doppelmoppel","Stammdaten","A14",challenges[1],contracts[1]),
    Rival("Jochen Join","SQL-Verknüpfungen","B07",challenges[2],contracts[1]),
    Rival("Gräfin NULL","Fehlende Werte","B07",challenges[3],contracts[1]),
    Rival("Komma Kalle","CSV-Import","B09",challenges[4],contracts[1]),
    Rival("Schleifenheinz","Schreibtischtest","A12",challenges[5],contracts[1]),
    Rival("Frau Freigabe","Rollen","A09",challenges[0],contracts[2]),
    Rival("Bilanzakrobatin","Bilanzierung","C05",challenges[1],contracts[2]),
    Rival("Rudi Rendite","Rentabilität","C08",challenges[2],contracts[2]),
    Rival("Deckungsbeiträger","Gewinnschwelle","C06",challenges[3],contracts[2]),
    Rival("Abschreibär","Abschreibung","C05",challenges[4],contracts[2]),
    Rival("Leasingsirene","Leasingvergleich","C07",challenges[5],contracts[2]),
    Rival("Faximilian","Medienbrüche","B02",challenges[0],contracts[3]),
    Rival("Else ERP","Auftragsfluss","B04",challenges[1],contracts[3]),
    Rival("Flaschenhals","Kapazität","B02",challenges[2],contracts[3]),
    Rival("Käpt’n Kritischer Pfad","Netzplan","D02",challenges[3],contracts[3]),
    Rival("Frau Änderungswunsch","Änderungen","D01",challenges[4],contracts[3]),
    Rival("Abnahmegeist","Abnahmetest","D04",challenges[5],contracts[3]),
    Rival("Abo-Kadabra","Erlösmodelle","B11",challenges[0],contracts[4]),
    Rival("Professor Stichprobe","Stichprobenauswahl","B13",challenges[1],contracts[4]),
    Rival("Datenelster","Datensparsamkeit","A11",challenges[2],contracts[4]),
    Rival("Baron Backup","Wiederherstellung","A10",challenges[3],contracts[4]),
    Rival("Tarif Tanja","Vereinbarungen","W02",challenges[4],contracts[4]),
    Rival("Geschäftsführung","Fachgespräch","D05",challenges[5],contracts[4]),
)
val disciplines=listOf("BWL","Beschaffung","Datenanalyse","Datenbanken","Digitalisierung","IT-Arbeitsplatz",
    "IT-Sicherheit","Marketing","Netzwerke","Projekte","Prozesse","Software","WiSo")
data class World(val name:String,val color:Int,val moons:List<Moon>,val kind:Kind) {
    val subject get()=disciplines[color]
    fun format(moon:Moon?)=if(moon==Moon.LAB)Kind.NUMBER else kind
}
data class SystemMap(val name:String,val worlds:List<World>,val suns:List<Int>,val hole:Boolean)
private val front="Al Ce Lo Or Ti Ne Ve Cy Ma Ze Mi Io Ke Du Fa Phi".split(" ")
private val tail="ra on ris nus si os na tis ron mia via io ka da lis ly".split(" ")
fun galaxy(seed:Int,sector:Int):SystemMap {
    val r=Random(seed.toLong()*1000003+sector)
    val ids=(0..255).shuffled(r)
    fun name(i:Int)=front[ids[i]/16]+tail[ids[i]%16]
    val n=if(sector==1)3 else when(r.nextInt(100)) {
        in 0..3->0; in 4..12->r.nextInt(11,14); in 13..36->r.nextInt(1,4); else->r.nextInt(4,11)
    }
    val hole=sector>2 && r.nextInt(50)==0
    // A separate RNG preserves the layout of saved 1.0 flights, including their moon indices.
    val courseRandom=Random(seed.toLong()*7789+sector)
    val subjects=disciplines.indices.shuffled(courseRandom)
    val formats=listOf(Kind.SINGLE,Kind.SINGLE,Kind.MULTI,Kind.TERM,Kind.NUMBER)
    val sequence=List(3){formats.shuffled(courseRandom)}.flatten()
    val worlds=List(n) { i->
        val count=if(sector==1 && i==0)2 else listOf(0,0,1,1,2,2,3).random(r)
        r.nextInt(6) // retain the original procedural stream
        val format=if(sector==1 && i==0)Kind.SINGLE else sequence[i]
        World(name(i+1),subjects[i],Moon.entries.shuffled(r).take(count),format)
    }
    val stars=when { hole->1; sector==1->2; else->listOf(1,1,1,2,2,3).random(r) }
    val bosses=if(sector==1)listOf(0,4) else rivals.indices.shuffled(r).take(stars)
    return SystemMap(name(0),worlds,bosses,hole)
}

// Twelve activation conditions combine with nine effects. A sector's effects are always explicit.
val signals=listOf("Tinte","Abakus","Doppelstern","Speicher","Puls","Komet","Phönix","Krone","Gezeiten","Orbit","Prisma","Zenit")
val triggers=listOf("Ohne Auswahl","Beim Rechnen","Bei Mehrfachwahl","Bei Lücken","Ab Serie 3",
    "Unter halber Richtzeit","Nach einem Fehler","Beim Boss","Auf Monden","Auf Planeten","Bei Fachwechsel","Letzte Aufgabe")
val cores=listOf("Funke","Relais","Kasse","Spirale","Echo","Linse","Anker","Kristall","Kaskade")
val boosts=listOf("+180 Basis","×2 Punkte","+7 Kristalle","+2 Serie","×3 ab Serie 4","+80 je Modul","+60 je Herz","×3 ab 30 Kristallen","×2 je weiterem aktiven Modul")
fun itemName(i:Int)=signals[i/9]+" · "+cores[i%9]
fun itemInfo(i:Int)=triggers[i/9]+" → "+boosts[i%9]
val stock=(0 until 108).toList()

data class Flight(
    val seed:Int,val pilot:Pilot,val sector:Int=1,val trail:Map<Int,Int> = emptyMap(),
    val hp:Int=4,val money:Int=18,val combo:Int=0,val bag:List<Int> = emptyList(),
    val shield:Boolean=pilot==Pilot.LUNA,val score:BigInteger=BigInteger.ZERO,
    val site:Int=-1,val moon:Int=-1,val boss:Int=-1,val sold:Set<Int> = emptySet(),
    val cleared:Boolean=false,val message:String="",val lastSubject:String="",val missed:Boolean=false
) {
    val map by lazy { galaxy(seed,sector) }
    val dead get()=hp<=0
    val shopping get()=site>=0 && moon==-1 && !cleared && !dead
    val finished get()=trail.size==map.worlds.size
    val rival get()=rivals.getOrNull(boss)
    val route get()=map.worlds.getOrNull(site)?.moons?.getOrNull(moon)
    val black get()=boss>=0 && map.hole
    val salt get()=seed xor sector*31337 xor ((site+1)*109) xor ((moon+1)*77) xor ((boss+1)*357)
    val cipher get()=Random(salt).nextInt(5,255)
    fun unlock(bits:Int):Flight {
        require(route==Moon.LAB && bits in 0..255)
        return copy(money=money+if(bits==cipher)12 else 0)
    }
    val offers get()=stock.shuffled(Random(salt)).filter { it !in bag || it in sold }.take(3)
    val count get()=when {
        boss>=0->min(8,3+sector/3)+(if(black)2 else 0)+(if(boss%6==2)1 else 0)
        route==Moon.ECHO || route==Moon.RUSH->2
        moon>=0->1
        else->min(5,2+sector/5)
    }
    val target get()=if(black)count-1 else if(boss>=0)(count*2+2)/3 else 0
    fun enter(i:Int,m:Int=-1):Flight {
        require(site<0 && boss<0 && !dead && !cleared && i in map.worlds.indices && i !in trail)
        require(m == -1 || m in map.worlds[i].moons.indices)
        return copy(site=i,moon=m,message="")
    }
    fun challenge(id:Int):Flight {
        require(site<0 && boss<0 && finished && !dead && !cleared && id in map.suns)
        return copy(boss=id,combo=if(id%6==5)combo/2 else combo,message="")
    }
    fun price(i:Int)=10+i%9
    fun buy(i:Int):Flight {
        require(shopping && i !in sold && i in offers && money>=price(i) && bag.size<6)
        return copy(bag=bag+i,sold=sold+i,money=money-price(i))
    }
    fun recycle(i:Int):Flight {
        require(shopping && i in bag)
        return copy(bag=bag-i,money=money+5)
    }
    fun heal():Flight {
        require(shopping && hp<5 && money>=12)
        return copy(hp=hp+1,money=money-12)
    }
    fun jump():Flight {
        require(cleared && !dead)
        return copy(sector=sector+1,trail=emptyMap(),boss=-1,cleared=false,hp=min(5,hp+1),money=money+12,
            shield=pilot==Pilot.LUNA,message="Systemwechsel · +1 Herz und 12 Kristalle")
    }
    fun force(i:Int):Boolean {
        if(route==Moon.ECHO || black || boss%6==0 && i==count-1 || boss%6==3 && i==0)return true
        return Random(salt+17*i).nextInt(100)<min(95,(sector-1)*6+if(boss>=0)10 else 0)
    }
    fun seconds(q:Exercise,free:Boolean):Int {
        if(sector<3 && route!=Moon.RUSH && boss%6!=1)return 0
        val scale=when { route==Moon.RUSH->.64;black->.6;boss%6==1->.85;else->1.0 }
        return max(12,((q.seconds+(if(free && q.choice)12 else 0))*scale*max(.52,1.36-sector*.04)).roundToInt())
    }
    fun deck(mind:Mind,now:Long):List<Exercise> {
        val bank=mind.bank.filter { !it.open && !it.id.startsWith("local-") }
        val candidates=when {
            boss>=0->bank.filter { it.module==rival!!.module }
            site>=0->map.worlds[site].let { world->
                bank.filter { it.subject==world.subject && it.kind==world.format(route) }
            }
            else->bank
        }
        val dossier=if(boss<0)emptyList() else candidates.filter { it.id.startsWith("K"+boss.toString().padStart(2,'0')) }
            .sortedBy { it.id }
        val pool=candidates
        val first=if(sector<=2)dossier else dossier.shuffled(Random(salt))
            .sortedBy { mind.last[it.id]?.at ?: 0L }.take(1)
        return first+mind.plan(pool-first.toSet(),count-first.size,salt,now,min(3,1+sector/3),black || route==Moon.ECHO)
    }
}

data class Outcome(val flight:Flight,val stages:List<Pair<String,BigInteger>>)
fun Flight.resolve(q:Exercise,correct:Boolean,written:Boolean,ms:Long,index:Int,hits:Int,aided:Boolean):Outcome {
    require(!dead && !cleared && (site>=0 || boss>=0) && index in 0 until count)
    val end=index==count-1
    val fast=ms<q.seconds*500L
    val stages=mutableListOf<Pair<String,BigInteger>>()
    var next=this
    if(correct) {
        val flags=listOf(written,q.calculation,q.kind==Kind.MULTI,q.kind==Kind.TERM,combo>=2,fast,
            missed,boss>=0,moon>=0,site>=0 && moon<0,lastSubject.isNotBlank() && lastSubject!=q.subject,end)
        val active=bag.filter { flags[it/9] }
        val levels=active.map { it%9 }
        val streak=combo+1+2*levels.count { it==3 }
        // Save exact intermediate values. The UI can replay them without awarding a second time.
        var gain=(50+25*q.level).toBigInteger()
        stages+="Basis" to gain
        fun add(name:String,extra:Int) {
            gain+=extra.toBigInteger()
            stages+="$name +$extra" to gain
        }
        if(written)add("Freitext",45)
        if(fast)add("Tempo",25)
        for(i in active)when(i%9) {
            0->add(itemName(i),180)
            5->add(itemName(i),80*bag.size)
            6->add(itemName(i),60*hp)
            2->stages+=itemName(i)+"  +7 ◆" to gain
            3->stages+=itemName(i)+"  +2 Serie" to gain
        }
        if(sector>1) {
            val shift=min(4096,sector-1)
            gain=gain.shiftLeft(shift)
            stages+="System ×"+(if(shift<=12)(1 shl shift).toString() else "2^$shift") to gain
        }
        fun times(name:String,factor:Int) {
            if(factor<=1)return
            gain*=factor.toBigInteger()
            stages+="$name ×$factor" to gain
        }
        times("Serie",1+streak/3)
        if(pilot==Pilot.BIT && streak%3==0)times("Bit",3)
        if(pilot==Pilot.VEGA && moon>=0)times("Vega",2)
        if(boss>=0) {
            times(if(black)"Singularität" else "Sonne",if(black)8 else 2)
            times(rival!!.name,when(boss/6) {
                0->if(end && hits==index)4 else 1
                1->if(written)3 else 1
                2->if(hits%2==1)2 else 1
                3->if(fast)2 else 1
                else->if(end)3 else 1
            })
        }
        times("Mond",when(route){Moon.ECHO->3;Moon.RUSH->4;Moon.LAB->5;else->1})
        for(i in active)times(itemName(i),when(i%9) {
            1->2;4->if(streak>=4)3 else 1;7->if(money>=30)3 else 1;8->1 shl (active.size-1);else->1
        })
        if(aided){gain/=2.toBigInteger();stages+="Hilfe ÷2" to gain}
        next=copy(score=score+gain,combo=streak,money=money+4+7*levels.count { it==2 }+
            if(pilot==Pilot.VEGA && moon>=0)6 else 0,missed=false,message=active.joinToString { itemName(it) })
    } else {
        val protected=shield && boss%6!=4
        next=copy(combo=0,missed=true,hp=if(protected)hp else hp-1,shield=shield && !protected,
            message=if(protected)"Lunas Schild federt den Fehler ab." else "Ein Herz verloren")
    }
    next=next.copy(lastSubject=q.subject)
    if(end && !next.dead) {
        val total=hits+if(correct)1 else 0
        if(boss>=0) {
            next=if(total>=target)next.copy(cleared=true,message="$total von $count · Sonne befreit")
                else next.copy(hp=next.hp-1,boss=-1,message="Ziel verfehlt · −1 Herz. Wähle eine Sonne erneut.")
        } else {
            var bonus=""
            if(total==count)next=when(route) {
                Moon.LIFE->{bonus="Station · +2 Herzen, maximal 5"; next.copy(hp=min(5,next.hp+2))}
                Moon.CACHE->{bonus="Fundbüro · +24 Kristalle";next.copy(money=next.money+24)}
                Moon.GIFT->if(bag.size<6) {
                    val gift=(stock-bag.toSet()).random(Random(salt))
                    bonus="Geborgen · "+itemName(gift)
                    next.copy(bag=bag+gift)
                } else { bonus="Werkstatt · +20 Kristalle";next.copy(money=next.money+20) }
                else->next
            }
            next=next.copy(trail=trail+(site to moon),site=-1,moon=-1,sold=emptySet(),
                message=listOf(next.message,bonus).filter { it.isNotBlank() }.joinToString(" · "))
        }
    }
    return Outcome(next,stages)
}
