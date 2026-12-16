package de.tomczyk.quiz

import org.json.JSONObject
import java.math.BigInteger
import kotlin.random.Random

// Version 1 of the linked chart. A null helm is reserved for pre-2.0 saves.
data class Helm(
    val trail:String="",val knot:String="",val from:String="",val jump:Boolean=false,
    val link:String="",val copied:Boolean=false,val stake:Int=0,val held:String="",val subject:String="",
    val high:String="0",val receipt:String="",val tickets:Int=0,val reserve:Int=0,
    val revision:String="",val paid:Boolean=false,val bestLine:String="",val forge:Int=0,
    val roller:Boolean=true,val snack:Boolean=true,val timed:Boolean=false,val pause:Boolean=false,
    val gentle:Boolean=true,val hard:Boolean=true,val stages:String=""
) {
    fun json()=JSONObject().apply {
        put("trail",trail);put("knot",knot);put("from",from);put("jump",jump);put("link",link)
        put("copied",copied);put("stake",stake);put("held",held);put("subject",subject)
        put("high",high);put("receipt",receipt);put("tickets",tickets);put("reserve",reserve)
        put("revision",revision);put("paid",paid);put("line",bestLine);put("forge",forge)
        put("roller",roller);put("snack",snack);put("timed",timed);put("pause",pause)
        put("gentle",gentle);put("hard",hard);put("stages",stages)
    }
}
fun restoreHelm(o:JSONObject)=with(o) {
    Helm(getString("trail"),getString("knot"),getString("from"),getBoolean("jump"),getString("link"),
        getBoolean("copied"),getInt("stake"),getString("held"),getString("subject"),getString("high"),
        getString("receipt"),getInt("tickets"),getInt("reserve"),getString("revision"),getBoolean("paid"),
        getString("line"),getInt("forge"),getBoolean("roller"),getBoolean("snack"),getBoolean("timed"),
        getBoolean("pause"),getBoolean("gentle"),getBoolean("hard"),getString("stages"))
}
val Voyage.segment get()=(wave-1)%7
val Voyage.chapter get()=(wave-1)/7
val Voyage.capacity get()=if(pilot==Pilot.BYTE)4 else 5
val Voyage.encounter get()=chapter%30
fun Voyage.rival(s:LearningState)=if(helm==null)boss.title else s.cards.firstOrNull { it.office==encounter }?.officeName ?: "Prüfungskommission"
fun Voyage.lanes(row:Int):List<Route> {
    val h=requireNotNull(helm)
    if(row==6)return listOf(Route.BOSS)
    val quiet=if(h.gentle)Route.REEF else Route.LIBRARY
    val lab=if(numbers)Route.LAB else Route.INK
    val hard=if(h.hard)Route.ELITE else Route.INK
    val studio=if(essays)Route.STUDIO else Route.VAULT
    val options=when(row) {
        0->listOf(quiet,Route.VAULT,hard)
        1->listOf(Route.MARKET,Route.LIBRARY,lab)
        2->listOf(studio,Route.REST,hard)
        3->listOf(Route.LIBRARY,Route.MARKET,Route.VAULT)
        4->listOf(quiet,studio,lab)
        else->listOf(Route.REST,Route.MARKET,hard)
    }.distinct().toMutableList()
    for(x in listOf(Route.MARKET,Route.LIBRARY,Route.REST,Route.VAULT))
        if(options.size<3 && x !in options)options+=x
    val shuffled=options.shuffled(Random(seed xor (chapter*173+row*217))).toMutableList()
    // The central market is reachable even when the previous fork was on an outer lane.
    if(row==1)java.util.Collections.swap(shuffled,1,shuffled.indexOf(Route.MARKET))
    return shuffled
}
fun Voyage.exitLanes(row:Int,col:Int):List<Int> {
    if(row>=5)return listOf(0)
    val other=if(col==1)Random(seed+chapter*97+row).nextInt(2)*2 else 1
    return listOf(col,other)
}
val Voyage.reachable get()=if(segment==0)listOf(0,1,2) else exitLanes(segment-1,helm!!.trail.last().digitToInt())
val Voyage.shortcuts get()=pilot==Pilot.PIP && helm?.jump==false && segment in 1..5
val Voyage.available get()=lanes(segment).filterIndexed { i,_ ->i in reachable || shortcuts }

fun Voyage.land(path:Route,state:LearningState,now:Long,focus:String?):Voyage {
    val h=requireNotNull(helm)
    val lane=lanes(segment).indexOf(path)
    val eligible=state.cards.filter { it.format in formatsForRide }
    val all=eligible.filter { it.code!="K300" }.takeIf { it.size>=3 } ?: eligible
    val normal=all.filter { it.office==null }.takeIf { it.size>=3 } ?: all
    val pool=when(path) {
        Route.REEF->eligible.filter { it.difficulty==1 }
        Route.ELITE->all.filter { it.difficulty>=3 }
        Route.LAB->all.filter { it.format==Format.NUMBER && it.office==null }.takeIf { it.size>=3 } ?: eligible.filter { it.format==Format.NUMBER }
        Route.LIBRARY->all
        else->normal
    }
    val office=state.cards.filter { it.office==encounter }.sortedBy { it.code }
    val n=minOf(3+minOf(chapter/2,2),pool.size)
    val candidates=pool.filter { it.key !in recent }.takeIf { it.size>=n } ?: pool
    val ranked=if(path==Route.BOSS && office.size==3) office else state.coach.plan(candidates,n+5,now,focus,seed+wave)
    val chosen=when {
        path==Route.BOSS && office.size==3->office
        path==Route.STUDIO->listOf(ranked.first(),state.cards.filter { it.format==Format.TEXT }.random(Random(seed+wave)))+ranked.drop(1).take(n-2)
        path==Route.LIBRARY->(pool.filter { state.memory[it.key]?.last?.unsure==true }.take(1)+ranked).distinctBy { it.id }.take(n)
        path==Route.VAULT->(ranked.firstOrNull { it.options.isNotEmpty() }?.let { listOf(it) }
            ?: candidates.firstOrNull { it.options.isNotEmpty() }?.let { listOf(it) }.orEmpty()).plus(ranked).distinctBy { it.id }.take(n)
        else->ranked.take(n)
    }
    require(chosen.size>=3)
    val skip=lane !in reachable
    return copy(route=path,keys=chosen.map { it.key },index=0,mask=0,
        step=if(path==Route.MARKET)Stop.SHOP else Stop.QUESTION,
        hearts=minOf(5,hearts+if(path==Route.REST)2 else 0),
        shells=shells+if(path==Route.VAULT && !skip)4 else 0,
        shields=minOf(3,shields+if(path==Route.LIBRARY)1 else 0),
        helm=h.copy(trail=h.trail+lane,jump=skip || h.jump,copied=false))
}

fun Voyage.cost(c:Charm)=(c.cost-if((helm?.tickets?:0)>0)2 else 0).coerceAtLeast(1)
fun Voyage.purchase(c:Charm?,slot:Int):Voyage {
    val h=requireNotNull(helm)
    require(c==null || (c in offers && (!buying || cost(c)<=shells)))
    val list=bag.toMutableList()
    val price=if(buying && c!=null)cost(c) else 0
    if(c!=null) {
        if(list.size>=capacity)list.removeAt(slot.coerceIn(0,list.lastIndex))
        list.add(slot.coerceIn(0,list.size),c)
    }
    val newMoney=shells-price+if(!buying && c==null)4 else 0
    val loss=if(Charm.BANK in bag && price>0)10*(minOf(shells,30)-minOf(newMoney,30)) else h.reserve
    val next=copy(bag=list,shells=newMoney,helm=h.copy(reserve=loss,
        tickets=if(price>0)maxOf(h.tickets-1,0) else h.tickets,
        link=h.link.takeIf { k->list.any { it.name==k } } ?: list.firstOrNull()?.name.orEmpty()))
    return if(buying)next.copy(step=Stop.QUESTION) else next.castOff()
}
fun Voyage.castOff():Voyage {
    val h=requireNotNull(helm)
    return copy(step=Stop.MAP,wave=wave+1,keys=emptyList(),index=0,mask=0,
        tide=tide+tide/(if(cleared)2 else 5).toBigInteger(),recent=(recent+keys).takeLast(60),
        lastGain=BigInteger.ZERO,response="",detail="",helm=h.copy(
            trail=if(segment==6)"" else h.trail,jump=segment!=6 && h.jump,paid=segment!=6 && h.paid,
            revision=if(segment==6 && h.paid)"" else h.revision,reserve=if(segment==6)0 else h.reserve,pause=false,roller=segment==6 || h.roller,snack=segment==6 || h.snack))
}

data class Chain(val value:BigInteger,val notes:List<String>,val stages:List<String>,val copied:Boolean)
fun Voyage.chain(card:Card,previous:Card?,distinct:Int,combo:Int,voluntary:Boolean,rematch:Boolean):Chain {
    val h=requireNotNull(helm)
    var value=100.toBigInteger()
    val notes=mutableListOf("Basis 100")
    val stages=mutableListOf("100")
    var echo:Pair<Int,Int>?=null
    var count=0
    fun apply(title:String,add:Int,mul:Int) {
        value=(value+add.toBigInteger())*mul.toBigInteger()
        notes+=title+if(add>0)" +$add" else " ×$mul"
        stages+=value.toString()
    }
    fun hit(c:Charm,add:Int=0,mul:Int=1) {
        if(c !in bag)return
        count++
        apply(c.title,add,mul)
        if(pilot==Pilot.BYTE && !h.copied && c.name==h.link)echo=add to mul
    }
    hit(Charm.MARGIN,60)
    hit(Charm.INDEX,40*distinct)
    if(shells>0)hit(Charm.BANK,10*minOf(shells,30))
    if(route==Route.BOSS && h.reserve>0)hit(Charm.RESERVE,h.reserve)
    if(card.format==Format.TERM)hit(Charm.INK,100)
    hit(Charm.CORAL,25*minOf(combo,10))
    if(card.format==Format.NUMBER)hit(Charm.CALC,mul=3)
    if(voluntary)hit(Charm.NIB,mul=2)
    if(previous!=null && (previous.subject!=card.subject || (h.forge==1 && previous.topic!=card.topic)))
        hit(Charm.LINK,mul=if(h.forge==2)4 else 2)
    if(recovery)hit(Charm.TUTOR,mul=4)
    if(route==Route.BOSS)hit(Charm.CROWN,mul=3)
    if(card.format==Format.MULTI)hit(Charm.PAIR,mul=3)
    if(card.format==Format.TERM)hit(Charm.GLOSS,mul=3)
    if(card.difficulty>=3)hit(Charm.LENS,mul=2)
    if(rematch && !h.paid)hit(Charm.REVISIT,mul=5)
    if(combo%3==0)hit(Charm.CARBON,mul=3)
    if(count>=3)hit(Charm.ORBIT,mul=2)
    echo?.let { apply("Byte",it.first,it.second) }
    if(route.factor>1)apply(route.title,0,route.factor)
    if(tide!=100.toBigInteger()) {
        value=value*tide/100.toBigInteger()
        notes+="Flut ${compact(tide)} %";stages+=value.toString()
    }
    return Chain(value,notes,stages,echo!=null)
}

fun Voyage.resolve(deck:List<Card>,right:Boolean,written:Boolean,text:String,assisted:Boolean):Voyage {
    var h=requireNotNull(helm)
    val c=deck[index]
    val essay=c.format==Format.TEXT
    val final=index==keys.lastIndex
    val bits=if(right && !essay)mask or (1 shl index) else mask
    val combo=if(essay)streak else if(right)streak+1 else 0
    var hp=hearts
    var shield=shields
    var money=shells
    var gain=BigInteger.ZERO
    val notes=mutableListOf<String>()
    h=h.copy(stages="")
    if(essay)notes+="Selbstvergleich · Herzen und Serie bleiben erhalten"
    else if(!right) {
        if(pilot==Pilot.LUNA && h.knot.isEmpty()) {
            h=h.copy(knot=c.skill.id,from=c.key);notes+="Luna fängt den Fehler ab"
        } else if(shield>0) { shield--;notes+="Schild verbraucht" } else { hp--; notes+="Ein Herz verloren" }
        h=h.copy(held="",subject="",revision=if(!h.paid && h.revision.isBlank())c.skill.id+"|"+c.key else h.revision)
    } else {
        val independent=written && !assisted
        if(independent && h.knot==c.skill.id && h.from!=c.key) {
            h=h.copy(knot="",from="");notes+="Lunas Knoten gelöst"
        }
        val revenge=independent && h.revision.substringBefore('|')==c.skill.id && h.revision.substringAfter('|')!=c.key
        val chain=chain(c,deck.getOrNull(index-1),deck.take(index+1).distinctBy { it.subject }.size,combo,
            c.options.isNotEmpty() && written && !locked,revenge)
        gain=chain.value
        notes+=chain.notes
        money+=if(Charm.STAMP in bag)2 else 1
        if(combo%6==0 && Charm.PEARL in bag)shield=minOf(3,shield+1)
        if(pilot==Pilot.BO) {
            if(h.held.isEmpty())h=h.copy(held=gain.toString(),subject=c.subject)
            else if(index==0 && c.subject!=h.subject) {
                gain+=h.held.toBigInteger()*2.toBigInteger();notes+="Bo verdoppelt die Reserve"
                h=h.copy(held="",subject="")
            }
        }
        h=h.copy(copied=h.copied || chain.copied,paid=h.paid || (revenge && Charm.REVISIT in bag),
            stages=chain.stages.joinToString(","),receipt=c.key)
    }
    val success=bits.countOneBits()>=2
    val wonBoss=final && route==Route.BOSS && success
    if(final) {
        if(h.stake>0) {
            if(success){money+=2*h.stake;notes+="Ruby · Einsatz verdoppelt"} else notes+="Einsatz verloren"
            h=h.copy(stake=0)
        }
        if(bits.countOneBits()==keys.size) {
            if(Charm.BREAK in bag)hp=minOf(hp+1,5)
            if(Charm.CASH in bag)money+=2
        }
        if(wonBoss) {
            gain+=300.toBigInteger()*tide/100.toBigInteger()
            notes+="Boss besiegt · Gutschein −2";money+=4
            h=h.copy(tickets=h.tickets+1)
        } else if(route==Route.BOSS)notes+="Bossziel verfehlt"
    }
    if(gain>h.high.toBigInteger())h=h.copy(high=gain.toString(),bestLine=notes.joinToString(" · "))
    return copy(mask=bits,hearts=hp,shields=shield,streak=combo,step=Stop.FEEDBACK,response=text,
        lastRight=right,lastGain=gain,detail=notes.joinToString(" · "),shells=money,points=points+gain,
        recovery=if(essay)recovery else !right,won=won+if(wonBoss)1 else 0,helm=h)
}
