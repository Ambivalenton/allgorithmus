package de.ambivalenton.allgorithmus

import org.junit.Test
import kotlin.math.abs

/** The planetary systems: generation rules, Kepler motion and what the centre and the bodies change in a run. */
class SystemsTest {
    private val bank=VoyageTest.bank
    private val byId=VoyageTest.byId
    private val mind=Mind(bank,emptyList())
    private fun run(seed:Int=5)=voyage(seed,Pilot.BIT,Tour.ENDLESS,0,emptySet(),0L,"sys").copy(modules=emptyList())
    /** Seed and system of the first stage whose centre is [center]. */
    private fun find(center:Center):Pair<Int,Int> {
        for(seed in 1..2000)for(system in 3..24)if(starSystem(seed,system).center==center)return seed to system
        error("Kein System mit $center")
    }
    /** Wins the running fight with one correct answer. */
    private fun Voyage.win():Voyage {
        val f=fight!!
        val v=copy(fight=f.copy(target=1.0))
        val card=v.fight!!.hand.first()
        return v.play(card.uid).resolve(byId.getValue(card.id),100)
    }

    @Test fun systemsAreVariedButFollowTheRules() {
        val centres=HashMap<Center,Int>()
        for(seed in 1..300)for(system in 1..16) {
            val sky=starSystem(seed,system)
            check(sky.bodies.size in 3..5 && sky.bodies.map { it.index }==sky.bodies.indices.toList())
            check(sky.bodies.zipWithNext().all { (a,b)->a.orbit<b.orbit })
            check(sky.bodies.any { it.kind==Stop.SMALL } && sky.bodies.none { it.kind==Stop.SUN })
            if(sky.bodies.size>=3)check(sky.bodies.any { it.kind==Stop.BIG || it.kind==Stop.ICE })
            check(sky.bodies.all { it.moons.size==minOf(3,it.moonCount) && it.moons.distinct().size==it.moons.size })
            check(sky.bodies.all { it.rings==false || it.kind==Stop.BIG || it.kind==Stop.ICE })
            if(system<=2)check(sky.bodies.size in 3..4 && sky.bodies.count { it.kind==Stop.BIG }<=1 && sky.bodies.all { it.subject in Subject.gentle })
            check(sky.bodies.map { it.subject }.distinct().size==sky.bodies.size)
            if(system%EXAM_EVERY==0)check(sky.center==Center.SINGLE)
            when(sky.center) {
                Center.SINGLE->check(sky.stars.size==1)
                Center.BINARY->check(sky.stars.size==2 && system>=3)
                Center.TRINARY->check(sky.stars.size==3 && system>=5 && sky.bodies.all { it.orbit*(1+it.eccentricity)<FAR_STAR })
                Center.HOLE->check(sky.stars.isEmpty() && system>=6)
                Center.NOVA->check(sky.stars==listOf(StarClass.SUPERGIANT) && system>=7)
            }
            centres.merge(sky.center,1,Int::plus)
            // Dwarf planets run on eccentric, inclined orbits; planets on flatter ellipses that never cross.
            for(b in sky.bodies) {
                if(b.kind==Stop.DWARF)check((b.eccentricity>=.18f || sky.center==Center.TRINARY) && abs(b.inclination)>=.14f)
                else check(b.eccentricity in 0f..0.16f && abs(b.inclination)<.05f)
            }
            for((a,b) in sky.bodies.zipWithNext())if(a.kind!=Stop.DWARF && b.kind!=Stop.DWARF)
                check(a.orbit*(1+a.eccentricity)<b.orbit*(1-b.eccentricity))
        }
        val total=centres.values.sum().toDouble()
        // Rare centres stay rare, but they appear.
        check(centres.getValue(Center.HOLE)/total in .02..0.07)
        check(centres.getValue(Center.NOVA)/total in .01..0.05)
        check(centres.getValue(Center.BINARY)/total in .1..0.25)
        check(centres.getValue(Center.TRINARY)/total in .03..0.12)
        check(starSystem(9,3)==starSystem(9,3) && starSystem(9,3)!=starSystem(10,3))
    }

    @Test fun orbitsFollowKeplersLaws() {
        for(e in listOf(0f,.1f,.3f,.6f))for(k in 0..40) {
            val m=k*.157f
            val anomaly=kepler(m,e)
            check(abs(anomaly-e*kotlin.math.sin(anomaly)-((m%6.2832f)+6.2832f)%6.2832f)<1e-4)
        }
        val b=Body(0,Stop.DWARF,Subject.WISO,"Probe",.8f,.25f,0f,0f,0f,emptyList(),0,false,.4f,Signal.RADIO)
        // Closed orbit: after one period the body is back.
        val start=b.at(0f)
        val back=b.at(b.period)
        check(abs(start.x-back.x)<1e-3 && abs(start.y-back.y)<1e-3)
        // First law: the barycentre sits in a focus, so the distance swings between a(1−e) and a(1+e).
        val samples=List(800) { b.distance(it*b.period/800) }
        check(abs(samples.min()-.6f)<2e-3 && abs(samples.max()-1f)<2e-3)
        // Second law: the body spends less time on the near half of its orbit (0.5 − e/π of the period).
        val near=samples.count { it<.8f }/800.0
        check(abs(near-(.5-.25/Math.PI))<.01)
        // Third law: half the orbit, a period shorter by 2^1.5.
        check(abs(b.period/b.copy(orbit=.4f).period-2.8284f)<1e-3)
        // Seen from slightly above: depth and height belong together.
        val front=project(0f,.5f)
        check(front.depth>0 && front.y>0 && abs(front.y-.5f*VIEW)<1e-6)
    }

    @Test fun landingsAreChosenAndCostWhatTheBodyIs() {
        val v=run()
        val sky=v.here
        val easy=v.suggestion()
        check(easy.kind==Stop.SMALL && v.site==-1 && v.body()==easy && v.kind==Stop.SMALL)
        val giant=sky.bodies.first { it.kind==Stop.BIG || it.kind==Stop.ICE }
        val aimed=v.select(giant.index)
        check(aimed.kind==giant.kind && aimed.target()==nice(baseTarget(1)*giant.kind.factor) && aimed.destination()==giant.name)
        val fight=aimed.enter(mind,0L)
        check(fight.fight!!.stop==giant.kind && fight.fight!!.site==giant.index && fight.arena==giant && giant.index !in fight.visited)
        check(fight.fight!!.subject==giant.subject.title && fight.kind==giant.kind)
        // A third of the hand and more comes from the subject of the body.
        val cards=(fight.fight!!.hand+fight.fight!!.draw).map { mind.byId.getValue(it.id) }
        check(cards.count { it.subject==giant.subject.title }*3>=cards.size){"${giant.subject}: ${cards.map { it.subject }}"}
        // Only a win colours the body, and a coloured body cannot be chosen again.
        val won=fight.win()
        check(giant.index in won.visited && won.tintOf(giant.index)==1f && won.tintOf(easy.index)==0f)
        check(runCatching { won.copy(phase=Phase.MAP,fight=null).select(giant.index) }.isFailure)
        // Due reviews decide between equal bodies, but never send a beginner to a giant by default.
        check(v.suggestion { if(it==giant.subject)5 else 0 }.kind==Stop.SMALL)
        val (seed2,pair)=(1..500).firstNotNullOf { s->run(s).here.bodies.filter { it.kind==Stop.SMALL }.takeIf { it.size>=2 }?.let { s to it } }
        check(run(seed2).suggestion { if(it==pair[1].subject)2 else 0 }==pair[1] && run(seed2).suggestion()==pair[0])
        // A new system starts fresh.
        val next=won.copy(stop=2,phase=Phase.SHOP,shop=Shop(emptyList()),pack=null).leave()
        check(next.system==2 && next.stop==0 && next.visited.isEmpty() && next.site==-1 && next.sun==0)
    }

    /** The rule of the story: no planet and no star stays behind grey. */
    @Test fun everyPlanetIsColouredBeforeTheStar() {
        fun Voyage.shopped()=when(phase) {
            Phase.RESULT->proceed().let { if(it.phase==Phase.ORBIT)it.leaveOrbit() else if(it.phase==Phase.ROUTE)it.chooseRoute(false) else it }
            else->this
        }.copy(pack=null).leave()
        for(seed in 1..20)for(system in listOf(1,3,6)) {
            var v=run(seed).copy(system=system)
            val n=v.here.bodies.size
            repeat(n) { i->
                check(v.stop==(if(i==0)0 else 1) && v.coloured==i && v.open.size==n-i && v.kind!=Stop.SUN)
                v=v.enter(mind,0L).win().shopped()
            }
            check(v.stop==2 && v.open.isEmpty() && v.system==system && v.kind==Stop.SUN)
            v=v.enter(mind,0L).win().shopped()
            check(v.system==system+1 && v.stop==0 && v.visited.isEmpty() && v.tints.isEmpty())
        }
    }

    /** A lost place keeps its colour, comes first on the map and only asks for the rest. */
    @Test fun lostColourIsNeverLostAgain() {
        fun Voyage.lose(share:Double):Voyage {
            val f=fight!!
            val v=copy(fight=f.copy(score=f.target*share,turns=1,shields=emptyList()))
            val card=v.fight!!.hand.first()
            return v.play(card.uid).resolve(byId.getValue(card.id),0)
        }
        fun Voyage.home()=proceed().let { if(it.phase==Phase.ORBIT)it.visitMoon(0).moonDone(false) else if(it.phase==Phase.ROUTE)it.chooseRoute(false) else it }.copy(pack=null).leave()
        for(seed in 1..12) {
            val v=run(seed)
            val b=v.here.bodies.last()
            val lost=v.select(b.index).let { if(b.moons.isNotEmpty())it.approach(b.index) else it }.enter(mind,0L).lose(.4)
            check(!lost.outcome!!.won && lost.outcome!!.retry && b.index !in lost.visited && abs(lost.tintOf(b.index)-.4f)<.01f)
            val back=lost.home()
            check(back.phase==Phase.MAP && back.system==1 && back.stop==0 && back.suggestion()==b && back.body()==b)
            // The fuel reached one moon; the second landing goes straight down.
            check(!back.orbits(b))
            val again=back.enter(mind,0L).fight!!
            check(again.score==again.kept && again.tint in .35f..(.41f) && !again.won)
        }
        val star=run(3).let { v->v.copy(stop=2,visited=v.here.bodies.map { it.index }) }
        val lost=star.enter(mind,0L).lose(.97)
        val back=lost.home()
        check(back.stop==2 && back.system==1 && back.starTint()==KEPT.toFloat() && back.enter(mind,0L).fight!!.let { it.tint in .8f..(.86f) })
        // Even the last bit of colour needs a right answer, and with the last hull gone the flight ends.
        check(run(3).copy(hulls=1).enter(mind,0L).lose(.5).let { !it.outcome!!.retry && it.proceed().over })
    }

    /** Runs saved by older versions, which skipped planets, go on under the new rule. */
    @Test fun olderFlightsFindTheirWay() {
        val v=run(4)
        val first=v.here.bodies.first().index
        check(v.copy(stop=2,visited=listOf(first,99)).mended().let { it.stop==1 && it.visited==listOf(first) && it.body() in it.open })
        check(v.copy(stop=1,site=9).mended().site==-1)
        check(v.copy(phase=Phase.ORBIT,orbit=Orbit(9)).mended().let { it.phase==Phase.MAP && it.orbit==null })
        val done=v.copy(stop=2,visited=v.here.bodies.map { it.index })
        check(done.mended()==done && done.copy(stop=1).mended()==done)
    }

    @Test fun moonsOfThePlanetFollowTheFight() {
        var checked=0
        for(seed in 1..40) {
            val v=run(seed)
            for(b in v.here.bodies) {
                // Echo only waits near the star: a planet's moons are always games.
                check(Moon.ECHO !in b.moons && b.moons.size==minOf(3,b.moonCount))
                if(b.moons.isEmpty()) {
                    // Without moons the rocket lands straight from the system and flies on to the shop with the discount.
                    check(runCatching { v.approach(b.index) }.isFailure)
                    val won=v.select(b.index).enter(mind,0L).win()
                    check(won.phase==Phase.RESULT && won.outcome!!.won && won.outcome!!.stop==b.kind)
                    val next=won.proceed()
                    check(next.phase==Phase.SHOP && next.shop!!.discount==1)
                    check(won.outcome!!.items.first().value==b.kind.reward)
                    continue
                }
                // A planet with moons opens its orbit first. The rocket may turn back before anything happened.
                val orbit=v.approach(b.index)
                check(orbit.phase==Phase.ORBIT && orbit.orbit==Orbit(b.index) && orbit.orbiting==b && orbit.site==b.index)
                check(orbit.leaveOrbit().let { it.phase==Phase.MAP && it.orbit==null && b.index !in it.visited })
                // Landing first: back in the orbit afterwards, then one moon, then the shop without discount.
                val won=orbit.enter(mind,0L).win()
                check(won.phase==Phase.RESULT && won.outcome!!.won && won.fight!!.site==b.index && b.index in won.visited)
                val back=won.proceed()
                check(back.phase==Phase.ORBIT && back.orbit==Orbit(b.index,landed=true) && back.fight==null)
                check(runCatching { back.enter(mind,0L) }.isFailure)
                check(back.leaveOrbit().let { it.phase==Phase.SHOP && it.shop!!.discount==1 && it.orbit==null })
                val last=b.moons.lastIndex
                val landed=back.visitMoon(last)
                check(landed.phase==Phase.MOON && landed.moon==b.moons[last] && landed.orbit!!.moon==last)
                val shop=landed.moonDone(true,5)
                check(shop.phase==Phase.SHOP && shop.shop!!.discount==0 && shop.orbit==null && shop.moon==null)
                // A moon first: back into the orbit, the fuel is spent, the landing still waits and leads to the shop.
                val first=orbit.visitMoon(0)
                val after=first.moonDone(false)
                check(after.phase==Phase.ORBIT && after.orbit==Orbit(b.index,moon=0) && after.funds==v.funds && after.hulls==v.hulls)
                check(runCatching { after.visitMoon(last) }.isFailure && runCatching { after.leaveOrbit() }.isFailure)
                val fought=after.enter(mind,0L).win().proceed()
                check(fought.phase==Phase.SHOP && fought.shop!!.discount==0)
                // Gas giants pay the most, dwarf planets pay with a pack that waits for the shop.
                check(won.outcome!!.items.first().value==b.kind.reward)
                if(b.kind==Stop.DWARF) {
                    check(won.outcome!!.prize!=null && won.pack!=null && won.fight!!.turnsMax==won.turnsFor(emptyList())-1)
                    check(back.leaveOrbit().pack!=null)
                }
                checked++
            }
        }
        check(checked>20)
    }

    @Test fun moonRewardsGrowWithTheLevel() {
        val base=run(3).copy(hulls=1,hullsMax=2,funds=4,phase=Phase.MOON,orbit=null,modules=listOf(Owned(1,"taschenrechner")))
        fun at(level:Int,moon:Moon):Voyage {
            val v=(1..9).flatMap { s->(0..30).map { base.copy(system=s,stop=it) } }.first { it.moonHere.level==level && !it.moonHere.game.scored }
            return v.copy(moon=moon)
        }
        for(l in 1..3) {
            check(at(l,Moon.STATION).moonDone(true).let { it.hulls==2 && it.funds==4+listOf(0,3,6)[l-1] })
            check(at(l,Moon.STATION).moonDone(false).let { it.hulls==1 && it.funds==4 })
            check(at(l,Moon.FOUND).moonDone(true).funds==4+foundSparks[l-1])
            check(at(l,Moon.RUSH).moonDone(true,2).funds==4+2*l)
            check(at(l,Moon.RUSH).moonDone(true,20).funds==4+rushCap[l-1])
            check(at(l,Moon.LAB).moonDone(true).let { it.stars.values.sum()==(if(l==3)2 else 1) && it.funds==4+(if(l==2)3 else 0) })
            check(at(l,Moon.WORKSHOP).moonDone(true).modules.single().edition==listOf(Edition.CHROME,Edition.NEBULA,Edition.AURORA)[l-1])
            check(at(l,Moon.FOUND).moonDone(false).funds==4)
        }
        check(Moon.FOUND.reward(3)=="+9 Funken" && Moon.WORKSHOP.reward(1).contains(Edition.CHROME.title))
    }

    @Test fun binaryStarsLetTheLearnerChooseTheRival() {
        val (seed,system)=find(Center.BINARY)
        val v=run(seed).copy(system=system,stop=2)
        val options=v.rivalsAt(system)
        check(options.size==2 && options.distinct().size==2 && COMMISSION_ID !in options)
        val second=v.select(1)
        check(v.rivalAt(system)==options[0] && second.rivalAt(system)==options[1] && second.star==v.here.stars[1])
        check(second.target()==nice(baseTarget(system)*2.0*v.here.stars[1].factor*(if(Rule.CONTROLLER in second.rulesFor(options[1]))1.5 else 1.0)))
        check(second.enter(mind,0L).fight!!.rival==options[1])
        val (seed3,system3)=find(Center.TRINARY)
        check(run(seed3).rivalsAt(system3).distinct().size==3)
    }

    @Test fun theSingularityTakesTheOptionsAndLeavesALegend() {
        val (seed,system)=find(Center.HOLE)
        val v=run(seed).copy(system=system,stop=2)
        check(v.rivalAt(system)==SINGULARITY_ID && v.rulesFor(SINGULARITY_ID)==listOf(Rule.SINGULARITY))
        check(v.target()==nice(baseTarget(system)*2.0*1.2))
        val fight=v.enter(mind,0L)
        val cards=fight.fight!!.hand+fight.fight!!.draw
        check(cards.isNotEmpty() && cards.none { it.format==Format.CHOICE || it.format==Format.MULTI })
        val won=fight.win()
        val prize=won.pack!!
        check(won.outcome!!.prize==PackKind.MODULES && prize.choices.isNotEmpty())
        check(prize.choices.all { moduleByKey.getValue(it).rarity==Rarity.LEGENDARY })
    }

    @Test fun theSupernovaDoublesFocusButHurriesTheClock() {
        val (seed,system)=find(Center.NOVA)
        val v=run(seed).copy(system=system,stop=2)
        val rival=v.rivalAt(system)
        check(Rule.NOVA in v.rulesFor(rival))
        val fight=v.enter(mind,0L)
        check(Rule.NOVA in fight.fight!!.rules)
        // A statement has no clock, so take a card that has one.
        val card=fight.fight!!.hand.first { byId.getValue(it.id).kind!=Kind.TRUTH }
        val q=byId.getValue(card.id)
        val calm=fight.copy(fight=fight.fight!!.copy(rules=fight.fight!!.rules-Rule.NOVA))
        check(fight.clockFor(q) in 8..calm.clockFor(q)/2+1)
        val ignited=fight.copy(fight=fight.fight!!.copy(target=1e12)).play(card.uid).resolve(q,100).fight!!.last!!
        check(ignited.steps.any { it.label=="Supernova ×2" })
        val won=fight.win()
        check(won.outcome!!.nova)
        // Nowhere else.
        check(Rule.NOVA !in run(seed).rulesFor(run(seed).rivalAt(1)))
    }

    @Test fun everySystemSpeaksOneTongueWithNamesOfManyLengths() {
        val plain=setOf(Tongue.PUN,Tongue.CATALOG,Tongue.LATIN)
        val lengths=HashSet<Int>()
        val heard=HashSet<Tongue>()
        for(seed in 1..60) {
            // The first system reads plainly, and no tongue returns before all others were heard.
            check(tongueOf(seed,1) in plain)
            check((1..Tongue.entries.size).map { tongueOf(seed,it) }.toSet().size==Tongue.entries.size)
            check(tongueOf(seed,2)!=Tongue.ALIEN)
            for(system in 1..18) {
                val sky=starSystem(seed,system)
                check(sky.tongue==tongueOf(seed,system) && sky.title.text.isNotBlank())
                heard+=sky.tongue
                val names=sky.bodies.map { it.name }
                check(names.all { it.isNotBlank() } && names.toSet().size==names.size){"$seed/$system: $names"}
                check(sky.bodies.all { it.gloss.isNotBlank() })
                names.forEach { lengths+=it.length }
                if(sky.tongue==Tongue.CATALOG)
                    check(sky.bodies.withIndex().all { (k,b)->b.name==sky.title.text+" "+('b'+k) })
                if(sky.tongue==Tongue.EMOJI)
                    check(sky.bodies.all { b->!b.name.first().isLetterOrDigit() })
            }
        }
        check(heard==Tongue.entries.toSet())
        // Short and long names alike, not one fixed length.
        check(lengths.min()<=4 && lengths.max()>=14 && lengths.size>=10){"$lengths"}
    }

    @Test fun inventedWordsStayFriendly() {
        val blocked=listOf("nazi","hitler","heil","fick","fuck","shit","arsch","nigg","neger","hure","porn","sex")
        for(seed in 1..400)for(system in 1..15) {
            val sky=starSystem(seed,system)
            if(sky.tongue!=Tongue.FANTASY && sky.tongue!=Tongue.ALIEN)continue
            for(name in sky.bodies.map { it.name }+sky.title.text)check(blocked.none { it in name.lowercase() }){name}
        }
    }
}
