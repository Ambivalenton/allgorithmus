package de.ambivalenton.allgorithmus

import org.junit.Test
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.floor
import kotlin.random.Random

/** Rules of the run: dealing, ignition, modules, shop, hulls, saving and a balance simulation. */
class VoyageTest {
    companion object {
        private val split=listOf(Kind.SINGLE to 11,Kind.MULTI to 3,Kind.TERM to 2,Kind.NUMBER to 2,Kind.TEXT to 2,Kind.TRUTH to 2)
        private val modules=(rivals.map { it.module }+"D05").distinct()
        /** A synthetic course with the format mix of the real catalog: 54 % single choice, the rest in equal parts. */
        val bank:List<Exercise> =buildList {
            var n=0
            for(copy in 0..1)for(field in 1..12)for((kind,count) in split)repeat(count) { j->
                val id="S${n++}"
                val choice=kind==Kind.SINGLE || kind==Kind.MULTI || kind==Kind.TRUTH
                val module=modules[(field*7+j+copy) % modules.size]
                add(Exercise(id,moduleSubject.getValue(module).title,"Thema $field ${kind.name}",module,field,
                    if(field<=6)"AP1" else "AP2","skill-$field-${kind.name}-$j","family-$id","aufgabe",1+(j+copy)%3,kind,
                    "Frage $id","Lösung $id","Begründung",
                    options=if(kind==Kind.TRUTH)listOf("Wahr","Falsch") else if(choice)listOf("Alpha","Beta","Gamma","Delta") else emptyList(),
                    right=when(kind){Kind.SINGLE,Kind.TRUTH->setOf(0);Kind.MULTI->setOf(0,1);else->emptySet()},
                    criteria=if(kind==Kind.TEXT)listOf(listOf("lösung")) else emptyList()))
            }
        }
        val byId=bank.associateBy { it.id }
        val showers=Subject.entries.map { shower(it.title) }
    }

    /** Without a stake Otta changes nothing about an answer, so the plain rules show. */
    private fun fresh(pilot:Pilot=Pilot.OTTA,mode:Tour=Tour.ENDLESS,seed:Int=5)=
        voyage(seed,pilot,mode,emptySet(),0L,"test").copy(modules=emptyList())
    /** A fight with exactly the given cards in hand. */
    private fun table(v:Voyage,vararg cards:Card,turns:Int=4,target:Double=1e12,rules:List<Rule> = emptyList(),rival:Int=-1):Voyage {
        val f=Fight(Stop.SMALL,target,turns,turns,3,cards.toList(),emptyList(),rival=rival,rules=rules)
        return v.copy(phase=Phase.FIGHT,fight=f,nextUid=100)
    }
    private fun q(kind:Kind,field:Int=1,level:Int=1)=bank.first { it.kind==kind && it.field==field && it.level==level }
    private fun card(q:Exercise,format:Format,uid:Int=1,seal:Seal=Seal.NONE,edition:Edition=Edition.NONE)=Card(uid,q.id,format,seal,edition)
    private fun owned(vararg keys:String)=keys.mapIndexed { i,k->Owned(50+i,k,paid=moduleByKey.getValue(k).price) }
    /** Plays the first hand card and returns the voyage after the ignition. */
    private fun Voyage.answer(points:Int,skip:Boolean=false,uid:Int=fight!!.hand.first().uid):Voyage {
        val c=fight!!.hand.first { it.uid==uid }
        return play(uid).resolve(byId.getValue(c.id),points,skip)
    }

    /** The running difficulty rises gently after clear wins, falls after defeats and stays within its bounds. */
    @Test fun difficultyFollowsThePlayer() {
        check(adapt(1.0,500.0,300.0,true,4,4)>1.0 && adapt(1.0,310.0,300.0,true,4,4)<1.0 && adapt(1.0,200.0,300.0,false,4,4)<1.0)
        // Piece by piece: one huge win or one defeat moves the difficulty by a few percent only.
        check(adapt(1.0,3000.0,300.0,true,1,4)<=1.05 && adapt(1.0,0.0,300.0,false,4,4)>=.94)
        // Reaching the goal with turns to spare counts as beating it.
        check(adapt(1.0,310.0,300.0,true,2,4)>1.0)
        check((1..50).fold(1.0) { e,_->adapt(e,900.0,300.0,true,1,4) }==1.5)
        check((1..50).fold(1.0) { e,_->adapt(e,0.0,300.0,false,4,4) }==.7)
        val start=fresh()
        check(start.copy(ease=1.3).target(2,0)>start.target(2,0) && start.copy(ease=.8).target(2,0)<start.target(2,0))
    }

    /**
     * Every goal can be reached with the dealt cards when all answers are right, even at the highest difficulty:
     * the player keeps the strongest cards for the end of the series and swaps weak ones away.
     */
    @Test fun everyGoalIsReachableWithTheDealtCards() {
        val mind=Mind(bank,emptyList())
        var fights=0
        for(seed in 1..25)for(system in listOf(1,2,3,5,8,12)) {
            var v=voyage(seed,Pilot.BIT,Tour.ENDLESS,emptySet(),0L,"reach").copy(modules=emptyList(),system=system,ease=1.5)
            v=v.enter(mind,0L)
            val f0=v.fight!!
            if(Rule.COMMISSION in f0.rules || Rule.SINGULARITY in f0.rules || Rule.AUDIT in f0.rules)continue
            fun value(c:Card)=v.printed(c,byId.getValue(c.id),0).let { (e,x)->e*x }
            val all=f0.hand+f0.draw
            val reach=all.take(f0.hand.size+f0.swaps)
            val chosen=if(Rule.PROJECT in f0.rules)all.take(f0.turns).map { it.uid }.toSet()
                else reach.sortedByDescending { value(it) }.take(f0.turns).map { it.uid }.toSet()
            while(v.phase==Phase.FIGHT) {
                val f=v.fight!!
                // First swap the weak cards for the chosen ones, then play the chosen ones from weakest to strongest.
                val missing=chosen.size-f.hand.count { it.uid in chosen }-f.played.size
                if(Rule.PROJECT !in f.rules && missing>0 && f.swaps>0 && f.hand.any { it.uid !in chosen }) {
                    v=v.swap(f.hand.first { it.uid !in chosen }.uid);continue
                }
                val next=if(Rule.PROJECT in f.rules)f.hand.first() else f.hand.filter { it.uid in chosen }.minByOrNull { value(it) } ?: f.hand.first()
                v=v.play(next.uid).resolve(byId.getValue(next.id),100)
            }
            check(v.outcome?.won==true) { "Seed $seed, System $system: ${v.outcome?.score} von ${f0.target}, Regeln ${f0.rules}, Werte ${all.map { value(it) }}, gewählt ${all.filter { it.uid in chosen }.map { value(it) }}, Hand ${f0.hand.size} Züge ${f0.turns} Tausch ${f0.swaps}, Zündungen ${v.fight?.played?.map { it.gain }}" }
            fights++
        }
        check(fights>=100) { "nur $fights Kämpfe geprüft" }
    }

    /** A newcomer's first landing: four new level-1 choice cards reach the goal, and one mistake still wins. */
    @Test fun firstLandingForgivesOneMistake() {
        val start=voyage(11,Pilot.BIT,Tour.ENDLESS,emptySet(),0L,"test").copy(modules=emptyList())
        val target=start.target(1,0,start.open.first { it.kind==Stop.SMALL }.index)
        check(target==200.0) { "Ziel $target" }
        val q1=q(Kind.SINGLE,1,1)
        val hand=List(4) { card(q1,Format.CHOICE,uid=it+1,seal=Seal.NEW) }
        check(start.printed(hand[0],q1,0).let { it.first*it.second }*4>=target) { "Die Karten zeigen zu wenig Punkte" }
        for(miss in 0..3) {
            var v=table(start,*hand.toTypedArray(),target=target)
            for(turn in 0..3)if(v.phase==Phase.FIGHT)v=v.answer(if(turn==miss)0 else 100,uid=v.fight!!.hand.first().uid)
            check(v.outcome?.won==true) { "Fehler in Zug ${miss+1}: ${v.fight?.score ?: v.outcome?.score}" }
        }
    }

    /** In the first systems one wrong answer, wherever it happens, never decides a fight: also on gas giants and at top difficulty. */
    @Test fun earlyGoalsSurviveOneMissAnywhere() {
        check(forgiving(listOf(60,60,60,60),4,4,false,false)==210.0)
        val mind=Mind(bank,emptyList())
        var fights=0
        for(pilot in Pilot.entries)for(seed in 1..12)for(system in 1..FORGIVING_SYSTEMS)for(miss in 0..3) {
            val base=voyage(seed,pilot,Tour.ENDLESS,emptySet(),0L,"miss").copy(modules=emptyList(),system=system,ease=1.5)
            for(body in base.open) {
                var v=base.copy(site=body.index).enter(mind,0L)
                val f0=v.fight!!
                if(f0.rules.isNotEmpty())continue
                fun value(c:Card)=v.printed(c,byId.getValue(c.id),0).let { (e,x)->e*x }
                val all=f0.hand+f0.draw
                val chosen=all.take(f0.hand.size+f0.swaps).sortedByDescending { value(it) }.take(f0.turns).map { it.uid }.toSet()
                var turn=0
                while(v.phase==Phase.FIGHT) {
                    val f=v.fight!!
                    val missing=chosen.size-f.hand.count { it.uid in chosen }-f.played.size
                    if(missing>0 && f.swaps>0 && f.hand.any { it.uid !in chosen }) { v=v.swap(f.hand.first { it.uid !in chosen }.uid);continue }
                    // Weak cards first, so the series lifts the strong ones; on Bit's beat the strong ones come first.
                    val mine=f.hand.filter { it.uid in chosen }
                    val next=(if(pilot==Pilot.BIT && f.onBeat)mine.maxByOrNull { value(it) } else mine.minByOrNull { value(it) }) ?: f.hand.first()
                    v=v.play(next.uid).resolve(byId.getValue(next.id),if(turn==miss)0 else 100)
                    turn++
                }
                check(v.outcome?.won==true) { "$pilot, Seed $seed, System $system, ${body.kind}, Fehler in Zug ${miss+1}: ${v.outcome?.score} von ${f0.target}" }
                fights++
            }
        }
        check(fights>=200) { "nur $fights Kämpfe geprüft" }
    }

    @Test fun arithmeticUsesTheTaskPrecisionAndAcceptsEquivalentCalculations() {
        val task=FigureAsk("Wie viel?","12 mal 12","12 × 12","",decimals=0)
        for(entry in listOf("144","12x12","12*12","12 × 12","(3+9)×12","12×(15−3)","1,5 × 96","288/2"))
            check(task.accepts(entry)) { entry }
        for(entry in listOf("144,1","3+9×12","12×11","2−146","144÷0"))check(!task.accepts(entry)) { entry }
        for(entry in listOf("","12×","(3+9","3+9)","()","4÷(2−2)","12,","1,2,3","1 2","12xx12","9".repeat(97)))
            check(calculate(entry)==null) { entry }
        check(FigureAsk("","","1","",decimals=0).accepts("1÷3×3"))
        check(FigureAsk("","","3 × 4","",decimals=0).accepts("4 × 3"))
        check(FigureAsk("","","12 ÷ 3 ÷ 2","",decimals=0).accepts("2"))
        val cents=FigureAsk("","","1.234,5 ÷ 100","€")
        check(cents.accepts("12,35") && cents.accepts("1234,5÷100") && !cents.accepts("12,34"))
        check(cents.solution.endsWith("≈ 12,35 €"))
        check(enterFigure("3,4",",")=="3,4" && enterFigure("12×","÷")=="12×")
        check(enterFigure("1,1+2",",")=="1,1+2," && enterFigure("12×","⌫")=="12")
    }

    /** Every moon game deals solvable tasks at every level, and the computed answers are right. */
    @Test fun moonGamesDealSolvableTasks() {
        val lex=(0 until 80).map { i->
            var x=i*7919+12345
            val term=buildString { repeat(4+i%8) { append('a'+x%26);x=x/26+i+3 } }.replaceFirstChar { it.uppercase() }+('a'+i%26)
            Entry(term,"Bedeutung Nummer $i des Tests",Subject.entries[i%Subject.entries.size].title)
        }
        val seen=HashSet<String>()
        for(game in MoonGame.entries.filterNot { it.scored })for(level in 1..3)for(seed in 1..120) {
            val subject=if(seed%3==0)null else Subject.entries[seed%Subject.entries.size]
            val play=deal(MoonSpec(game,level),lex,subject,seed)
            val where="$game/$level/$seed"
            seen+="${play::class.simpleName}"
            when(play) {
                is MatchPlay->check(play.left.size==play.right.size && play.left.size>=3 && play.left.distinct().size==play.left.size &&
                    play.right.distinct().size==play.right.size && play.misses>=1) { "$where $play" }
                is MemoryPlay->check(play.pairs.size==level+2 && play.tries>play.pairs.size) { where }
                is ForgePlay->check(play.words.size>=3 && play.need in 1..play.words.size && play.words.all(::forgeable)) { "$where $play" }
                is RushPlay->check(play.cards.size>=10 && play.seconds>=15) { where }
                is LadderPlay->check(play.items.size in 4..8 && play.items.distinct().size==play.items.size && play.labels.size==play.items.size) { where }
                is BinsPlay->check(play.bins.size in 2..3 && play.items.size>=6 && play.items.distinct().size==play.items.size &&
                    play.items.all { it.second in play.bins.indices } && play.bins.indices.all { b->play.items.any { it.second==b } }) { "$where $play" }
                is FormulaPlay->for(f in play.formulas) {
                    val right=f.parts.filter { it.slot }.map { it.text }
                    check(right.isNotEmpty() && f.check(right).all { it }) { "$where $f" }
                    val pool=f.pool.toMutableList()
                    check(right.all { pool.remove(it) } && pool.isNotEmpty()) { "$where $f" }
                    // A decoy in the first gap is never accepted.
                    check(!f.check(listOf(pool.first())+right.drop(1)).first()) { "$where $f" }
                }
                is CodePlay,is RackPlay->error("WordTest prüft die Wortspiele")
                is SeriesPlay->{
                    check(play.asks.size>=3 && play.need in 1..play.asks.size) { where }
                    for(ask in play.asks)checkAsk(ask,where)
                }
            }
        }
        check(seen.size==8) { "$seen" }
        // Every game turns up at the station across stops, at every level across systems.
        val specs=(1..9).flatMap { sys->(0..40).map { k->fresh(seed=5).copy(system=sys,stop=k).moonSpec(-1,k) } }.toSet()
        check(specs.map { it.game }.toSet()==MoonGame.entries.toSet() && specs.map { it.level }.toSet()==setOf(1,2,3))
        check(short6(listOf(0x2001,0xdb8,0,0,0,0xff00,0x42,0x8329))=="2001:db8::ff00:42:8329")
        check(short6(listOf(0x2001,0xdb8,0,0,1,0,0,1))=="2001:db8::1:0:0:1")
        check(short6(listOf(0x2001,0xdb8,1,0,1,0,2,1))=="2001:db8:1:0:1:0:2:1")
        check(num(1234.5)=="1.234,5" && num(7.0)=="7")
        check(byteText(183)=="1011 0111")
    }
    private fun checkAsk(ask:Ask,where:String) {
        val info="$where $ask"
        when(ask) {
            is PickAsk->check(ask.options.size in 2..4 && ask.options.distinct().size==ask.options.size && ask.answer in ask.options.indices) { info }
            is DialAsk->{
                val limit=Math.pow(ask.input.base.toDouble(),ask.input.digits.toDouble()).toInt()
                check(ask.answer in 0 until limit) { info }
                fun read(text:String)=when {
                    text.startsWith("0x")->text.drop(2).toInt(16)
                    ' ' in text->text.replace(" ","").toInt(2)
                    else->text.toInt()
                }
                // Two numbers joined by a sign or a gate, or one to convert.
                val sign=Regex(""" (\+|−|UND|ODER|XOR) """).find(ask.shown)
                val value=if(sign==null)read(ask.shown) else {
                    val x=read(ask.shown.substring(0,sign.range.first)); val y=read(ask.shown.substring(sign.range.last+1))
                    when(sign.groupValues[1]) { "+"->x+y; "−"->x-y; "UND"->x and y; "ODER"->x or y; else->x xor y }
                }
                check(value==ask.answer) { info }
            }
            is FigureAsk->{
                check(ask.accepts(ask.formula)) { info }
                val keys=ask.formula.filterNot { it.isWhitespace() || it=='.' }
                val typed=keys.fold("") { text,key->enterFigure(text,key.toString()) }
                check(typed==keys && ask.accepts(typed)) { "Tastatur: $typed, $info" }
                check(ask.answer>=0 && ask.answer.isFinite() && ask.accepts(num(ask.answer,ask.decimals)) && !ask.accepts(num(ask.answer*1.2+1,4))) { info }
                if(ask.prompt.startsWith("Welche Dezimalzahl"))
                    check(ask.answer.toInt()==(if(ask.shown.startsWith("0x"))ask.shown.drop(2).toInt(16) else ask.shown.replace(" ","").toInt(2))) { info }
                if(ask.prompt.contains("Hosts sind in diesem Netz"))
                    check(ask.answer.toInt()==(1 shl (32-ask.shown.drop(1).toInt()))-2) { info }
            }
        }
    }

    @Test fun startingConditionsAndRivalOrder() {
        for(p in Pilot.entries) {
            val v=voyage(7,p,Tour.ENDLESS,emptySet(),0L,"a")
            check(v.hulls==2 && v.hullsMax==2 && v.funds==4)
            check(v.modules.size==1)
            check(v.tools.size==if(p==Pilot.KERNEL)1 else 0)
            check(v.order.size==30 && v.order.toSet().size==30 && v.order.take(2).all { it in earlyRivals })
            check(v.rivalAt(1) in earlyRivals && v.rivalAt(1,0)==-1)
            // The examination board waits in every fourth system, forever.
            check((1..40).all { (v.rivalAt(it)==COMMISSION_ID)==(it%4==0) })
        }
        val locked=setOf("taschenrechner","glossar","checkliste","zehnfinger","primaerschluessel","changemanagement","ticketsystem","sla")
        check(voyage(1,Pilot.LUNA,Tour.ENDLESS,locked,0L).modules.single().key=="dailyscrum")
        check(rivals.size==30 && rivals.map { it.name }.toSet().size==30 && commission.rule==Rule.COMMISSION)
        check(catalog.map { it.key }.toSet().size==catalog.size && catalog.all { it.effect.isNotBlank() && it.term.isNotBlank() })
    }

    @Test fun targetsRiseAndStayReadable() {
        check(Stop.DWARF.factor<Stop.SMALL.factor && Stop.SMALL.factor<Stop.ICE.factor && Stop.ICE.factor<Stop.BIG.factor && Stop.BIG.factor<Stop.SUN.factor)
        for(system in 1..60) {
            val v=fresh().copy(system=system)
            if(system>1)check(baseTarget(system)>baseTarget(system-1))
            // Every body asks for its own share of the system target; the rival of a star asks for more than any body.
            val bodies=v.here.bodies.map { b->v.target(site=b.index).also { check(it==nice(baseTarget(system)*b.kind.factor)) } }
            val star=v.copy(stop=2)
            // The board allows only three turns, so it asks for less than a gas giant.
            if(!v.examAt(system) && star.rivalAt(system)!=SINGULARITY_ID)check(star.target()>bodies.max())
            for(t in bodies+star.target())check(t==nice(t))
        }
        // Endless, but never out of reach: after system 8 the targets grow polynomially, not exponentially.
        check(baseTarget(9)>baseTarget(8) && baseTarget(9)<baseTarget(8)*1.5)
        check(baseTarget(60)/baseTarget(59)<1.05 && baseTarget(60)<1e7)
        check(nice(1234.0)==1200.0 && nice(87.4)==87.0 && nice(150_123.0)==150_000.0)
    }

    @Test fun dealingFollowsTheLearnerAndTheRival() {
        val mind=Mind(bank,emptyList())
        for(seed in 0..30) {
            var v=voyage(seed,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L,"d")
            for(stop in 0..2) {
                v=v.copy(stop=stop,phase=Phase.MAP)
                val dealt=v.enter(mind,0L)
                val f=dealt.fight!!
                val all=f.hand+f.draw
                check(f.hand.size==dealt.handSize(f.rules) && all.map { it.id }.toSet().size==all.size)
                check(all.map { it.uid }.toSet().size==all.size && dealt.nextUid>all.maxOf { it.uid })
                check(all.all { it.id in byId } && all.count { it.seal==Seal.FOCUS }<=1)
                check(all.all { it.seal==Seal.NEW || it.seal==Seal.FOCUS })
                // The old nominal target no longer includes the equipment premium. Test the deal itself.
                check(f.turns==dealt.turnsFor(f.rules) && f.target>0)
                for(miss in 0 until f.turns)check(f.target<=dealt.trialScore(mind,miss))
                val plain=v.copy(modules=emptyList()).enter(mind,0L)
                check(plain.fight!!.target<=v.target())
                // The first two systems stay away from open cases.
                if(Rule.CLIENT !in f.rules && Rule.COMMISSION !in f.rules)check(all.none { it.format==Format.FREE })
                if(Rule.CONTROLLER in f.rules)check(all.all { it.format==Format.NUMBER || it.format==Format.TYPED })
            }
        }
        val board=voyage(3,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(system=4,stop=2)
        val exam=board.enter(mind,0L).fight!!
        check(exam.rules==listOf(Rule.COMMISSION) && exam.hand.size==3 && exam.swaps==0 && exam.turns==3)
        // Later systems deal more open answers.
        val late=voyage(3,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L).copy(system=9,stop=0).enter(mind,0L).fight!!
        check((late.hand+late.draw).count { it.format==Format.FREE }>=3)
    }

    @Test fun clocksLevelsAndFormatsTightenWithEverySystem() {
        val single=q(Kind.SINGLE)
        val v=fresh()
        check(v.copy(system=1).clockFor(single)==0 && v.copy(system=2).clockFor(single)==0)
        val clocks=(3..30).map { v.copy(system=it).clockFor(single) }
        check(clocks.zipWithNext().all { (a,b)->b<=a } && clocks.first()>clocks.last() && clocks.all { it>=12 })
        check(clocks.first()>=single.seconds)
        check((1..20).map { levelAt(it) }.zipWithNext().all { (a,b)->b>=a } && levelAt(1)==1 && levelAt(4)==2 && levelAt(13)==5)
        check((1..20).map { typedFrom(it) }.zipWithNext().all { (a,b)->b<=a } && typedFrom(1)==.8 && typedFrom(12)==0.0)
        check(openCards(1)==0 && openCards(3)==1 && openCards(7)==5)
    }

    @Test fun ignitionFollowsThePrintedRules() {
        val single=q(Kind.SINGLE)
        val v=fresh()
        // Base and series: the second hit in a row ×1,5, from the third on ×2.
        check(table(v,card(single,Format.CHOICE)).answer(100).fight!!.last!!.gain==30.0)
        check(table(v.copy(streak=1),card(single,Format.CHOICE)).answer(100).let { it.fight!!.last!!.gain==45.0 && it.streak==2 })
        check(table(v.copy(streak=2),card(single,Format.CHOICE)).answer(100).fight!!.last!!.gain==60.0)
        check(table(v.copy(streak=4),card(single,Format.CHOICE)).answer(100).fight!!.last!!.gain==60.0)
        check(table(v.copy(streak=20),card(single,Format.CHOICE)).answer(100).let { it.fight!!.last!!.gain==60.0 && it.stats.bestStreak==21 })
        check(table(v.copy(streak=1),card(single,Format.CHOICE)).answer(100).fight!!.last!!.steps.any { it.kind==StepKind.STREAK && it.label=="Serie 2 · ×1,5" })
        // "Weiß ich nicht" costs the turn but keeps the series. The card returns later as a rematch.
        val skip=table(v.copy(streak=3),card(single,Format.CHOICE),card(single,Format.CHOICE,2)).answer(0,skip=true)
        check(skip.fight!!.last!!.gain==0.0 && skip.fight!!.last!!.skipped && skip.fight!!.turns==3 && skip.streak==3)
        check(skip.stats.unknown==1 && skip.stats.miss==0 && skip.revenge.single().id==single.id)
        // Wrong answers: no thrust and the series breaks, but the score stays.
        val scored=table(v.copy(streak=3,mix=listOf("WiSo","BWL")),card(single,Format.CHOICE),card(single,Format.CHOICE,2)).let { it.copy(fight=it.fight!!.copy(score=100.0)) }
        val miss=scored.answer(0)
        check(miss.fight!!.score==100.0 && miss.fight!!.last!!.penalty==0.0 && miss.streak==0 && miss.mix.isEmpty())
        check(miss.stats.miss==1 && miss.revenge.single().due==miss.fights+2)
        // New cards and shields keep the series. A shield waits while there is nothing to protect.
        check(table(v.copy(streak=3),card(single,Format.CHOICE,seal=Seal.NEW),card(single,Format.CHOICE,2)).answer(0).streak==3)
        fun walled(streak:Int)=table(v.copy(streak=streak),card(single,Format.CHOICE),card(single,Format.CHOICE,2))
            .let { it.copy(fight=it.fight!!.copy(shields=listOf("Firewall"))) }
        val caught=walled(3).answer(0)
        check(caught.fight!!.last!!.shield && caught.fight!!.shields.isEmpty() && caught.streak==3 && caught.stats.caught==1)
        check(walled(0).answer(0).fight!!.shields==listOf("Firewall"))
        // The auditor takes a quarter of the fight score for a mistake, never for an honest "Weiß ich nicht".
        val audit=table(v,card(single,Format.CHOICE),card(single,Format.CHOICE,2),rules=listOf(Rule.AUDIT)).let { it.copy(fight=it.fight!!.copy(score=400.0)) }
        check(audit.answer(0).fight!!.let { it.score==300.0 && it.last!!.penalty==100.0 })
        check(audit.answer(0,skip=true).fight!!.score==400.0)
        check(walled(0).copy(fight=audit.fight!!.copy(shields=listOf("Firewall"))).answer(0).fight!!.score==400.0)
        // Open answers count from half the points with proportional energy.
        val text=q(Kind.TEXT)
        check(table(v,card(text,Format.FREE)).answer(50).fight!!.last!!.gain==160.0)
        check(!table(v,card(text,Format.FREE)).answer(40).fight!!.last!!.correct)
        // Seals, editions and the level bonus.
        check(table(v,card(single,Format.CHOICE,seal=Seal.FOCUS)).answer(100).fight!!.last!!.gain==60.0)
        check(table(v,card(single,Format.CHOICE,seal=Seal.NEW)).answer(100).fight!!.last!!.gain==60.0)
        check(table(v,card(single,Format.CHOICE,seal=Seal.REMATCH)).answer(100).fight!!.last!!.gain==90.0)
        check(table(v,card(single,Format.CHOICE,edition=Edition.CHROME)).answer(100).fight!!.last!!.gain==80.0)
        check(table(v,card(single,Format.CHOICE,edition=Edition.AURORA)).answer(100).fight!!.last!!.gain==45.0)
        check(table(v,card(q(Kind.SINGLE,level=3),Format.CHOICE)).answer(100).fight!!.last!!.gain==60.0)
        val due=table(v,card(single,Format.CHOICE,seal=Seal.DUE)).answer(100)
        check(due.funds==v.funds+2 && due.stats.due==1)
        // Three subject colours in a row add three focus; a repeated colour does not.
        val others=Subject.entries.map { it.title }.filter { it!=single.subject }
        val mixed=table(v.copy(mix=others.take(2)),card(single,Format.CHOICE)).answer(100)
        check(mixed.fight!!.last!!.gain==30.0*4 && mixed.mix==others.take(2)+single.subject)
        check(mixed.fight!!.last!!.steps.any { it.kind==StepKind.CHAIN && it.label=="Mischung · drei Fächer" })
        check(table(v.copy(mix=listOf(others[0],single.subject)),card(single,Format.CHOICE)).answer(100).fight!!.last!!.gain==30.0)
        check(table(v.copy(mix=others.take(2)),card(single,Format.CHOICE),rules=listOf(Rule.LEGACY)).answer(100).fight!!.last!!.gain==30.0)
        // The tip halves the energy.
        check(table(v,card(single,Format.CHOICE).copy(aided=true)).answer(100).fight!!.last!!.gain==15.0)
    }

    /** The ignition counts what the printed rules add: every multiplication carries its factor, the count ends on the gain. */
    @Test fun theCascadeCountsEveryStepUpToTheGain() {
        val single=q(Kind.SINGLE)
        val v=fresh().copy(streak=2,modules=owned("kanban","datensparsamkeit"))
        val ig=table(v,card(single,Format.CHOICE,seal=Seal.FOCUS)).answer(100).fight!!.last!!
        // 30 energy × (1 ×2 seal ×2 series +4 Kanban ×4 data minimisation with three free slots) = 30 × 32.
        check(v.freeSlots==3 && ig.gain==960.0)
        val steps=ig.steps
        fun at(label:String)=steps.indexOfFirst { it.label==label }
        val seal=at("Schwachpunkt ×2")
        val series=at("Serie 3 · ×2")
        val kanban=at("Kanban")
        val data=at("Datensparsamkeit")
        check(listOf(seal,series,kanban,data).all { it>0 } && seal<series && series<kanban && kanban<data)
        check(steps[seal].times==2.0 && steps[series].times==2.0 && steps[kanban].times==1.0 && steps[data].times==4.0)
        // The thrust climbs step by step and lands exactly on the gain.
        val thrust=steps.indices.map { ig.thrustAt(it) }
        check(ig.thrustAt(-1)==0.0 && thrust.last()==ig.gain && thrust.zipWithNext().all { (a,b)->b>=a })
        check(thrust[kanban]==30.0*8 && thrust[data]==960.0)
        // A miss counts nothing.
        val miss=table(v,card(single,Format.CHOICE)).answer(0).fight!!.last!!
        check(miss.steps.indices.all { miss.thrustAt(it)==0.0 })
    }

    /** The count starts slowly and gathers speed; long cascades stay short enough not to bore. */
    @Test fun theCascadeGathersSpeed() {
        val t=cascadeTimes(8,1)
        check(t.first()==440L && t.toList().zipWithNext().all { (a,b)->b<=a } && t.last()>=125L)
        check(cascadeTimes(8,2).sum()<t.sum() && cascadeTimes(1,1).single()==440L)
        // Squeezed to about 3,3 s (1,9 s fast), but no step shorter than 60 ms, so even 60 steps stay readable.
        for(n in listOf(1,5,12,30,60)) {
            check(cascadeTimes(n,1).sum()<=max(3300L,60L*n)+n && cascadeTimes(n,2).sum()<=max(1900L,60L*n)+n)
            check(cascadeTimes(n,1).all { it>=60L } && cascadeTimes(n,2).all { it>=60L })
        }
        check(cascadeTimes(30,1).sum()<=3330L)
    }

    @Test fun modulesStackFromLeftToRight() {
        val number=q(Kind.NUMBER)
        val text=q(Kind.TEXT)
        fun gain(vararg keys:String,format:Format=Format.NUMBER,question:Exercise=number,streak:Int=0,turns:Int=4,voy:Voyage=fresh()):Double {
            val v=table(voy.copy(modules=owned(*keys),streak=streak),card(question,format),card(question,format,2),turns=turns)
            return v.answer(100).fight!!.last!!.gain
        }
        check(gain()==150.0)
        check(gain("taschenrechner")==(50+35)*3.0)
        check(gain("raid0","taschenrechner")==(50+70)*3.0)
        check(gain("raid1","taschenrechner")==(50+35+35)*3.0)
        check(gain("taschenrechner","digitalerzwilling")==(50+35+35)*3.0)
        check(gain("kritischerpfad",turns=1)==150.0*3 && gain("kritischerpfad",turns=2)==150.0)
        check(gain("datensparsamkeit")==150.0*5)
        check(gain("kanban")==50*7.0 && gain("adakern","kanban")==50*(3+10+4).toDouble())
        // Series modules: SLA from the third hit, the second factor on every second one.
        check(gain("sla",streak=2)==50*(3*2+3).toDouble() && gain("sla",streak=1)==50*3*1.5)
        check(gain("zweifaktor",streak=1)==50*3*1.5*2 && gain("zweifaktor",streak=2)==50*3*2.0)
        // The examination office triples answers without options.
        check(gain("pruefungsamt")==50*3*3.0 && gain("pruefungsamt",format=Format.CHOICE,question=q(Kind.SINGLE))==30.0)
        // Contracts: three in the build triple the focus once.
        check(gain("kaufvertrag","werkvertrag","dienstvertrag",format=Format.FREE,question=text)==(80+80)*4*3.0)
        check(gain("kaufvertrag","werkvertrag",format=Format.FREE,question=text)==(80+60)*4.0)
        // Pareto doubles the strongest module and weakens the others by a fifth.
        check(gain("pareto","taschenrechner","pflichtenheft")==(50+70)*(3+1.6))
        // Growth modules keep what they learned.
        var grown=table(fresh().copy(modules=owned("kaizen")),card(number,Format.NUMBER),card(number,Format.NUMBER,2))
        grown=grown.answer(100)
        check(grown.modules.single().bonus[Format.NUMBER]==4)
        check(grown.answer(100).fight!!.last!!.gain==(50+4)*3*streakFactor(2))
        // RAID 0 fails with its neighbours after a mistake.
        val broken=table(fresh().copy(modules=owned("taschenrechner","raid0")),card(number,Format.NUMBER),card(number,Format.NUMBER,2)).answer(0)
        check(broken.fight!!.disabled.size==1 && broken.answer(100).fight!!.last!!.gain==150.0)
        // Data protection silences economy modules.
        val privacy=table(fresh().copy(modules=owned("crowdfunding")),card(number,Format.NUMBER),card(number,Format.NUMBER,2),rules=listOf(Rule.PRIVACY))
        check(privacy.answer(100).funds==fresh().funds)
        check(table(fresh().copy(modules=owned("crowdfunding")),card(number,Format.NUMBER),card(number,Format.NUMBER,2)).answer(100).funds==fresh().funds+1)
    }

    @Test fun victoriesDefeatsHullsAndRetries() {
        val single=q(Kind.SINGLE)
        val v=fresh().copy(funds=12)
        val won=table(v,card(single,Format.CHOICE),card(single,Format.CHOICE,2),target=30.0).answer(100)
        val o=won.outcome!!
        check(won.phase==Phase.RESULT && o.won && o.items.first().value==Stop.SMALL.reward)
        check(won.funds==12+3+3+2 && o.items.any { it.label=="Zinsen" && it.value==2 })
        check(won.proceed().phase==Phase.ROUTE)
        val lost=table(v,card(single,Format.CHOICE),turns=1,target=500.0).answer(0)
        check(lost.phase==Phase.RESULT && !lost.outcome!!.won && lost.hulls==1 && lost.outcome!!.hull)
        val saved=table(v.copy(modules=owned("backup")),card(single,Format.CHOICE),turns=1,target=500.0).answer(0)
        check(saved.hulls==2 && saved.outcome!!.backup && saved.modules.isEmpty())
        val gone=table(v.copy(hulls=1),card(single,Format.CHOICE),turns=1,target=500.0).answer(0).proceed()
        check(gone.over && gone.finale==Finale(false,1,0))
        // Nothing stays grey: a defeat with a hull left means another attempt, at the board and everywhere else.
        val board=fresh().copy(system=4,stop=2)
        val retry=table(board,card(single,Format.CHOICE),turns=1,target=500.0,rival=COMMISSION_ID).answer(0)
        check(retry.outcome!!.retry && retry.hulls==1 && retry.proceed().chooseRoute(false).leave().let { it.system==4 && it.stop==2 })
        // Passing it repairs a hull and pays a bonus, and the flight simply goes on.
        val passed=table(board.copy(hulls=1),card(single,Format.CHOICE),target=10.0,rival=COMMISSION_ID).answer(100)
        check(passed.outcome!!.exam && passed.outcome!!.repaired && passed.hulls==2 && passed.stats.exams==1)
        check(passed.outcome!!.items.any { it.label=="Prüfung bestanden" && it.value==5 })
        val next=passed.proceed()
        check(!next.over && next.phase==Phase.ROUTE && next.chooseRoute(false).leave().let { it.system==5 && it.stop==0 })
        val full=table(board,card(single,Format.CHOICE),target=10.0,rival=COMMISSION_ID).answer(100)
        check(!full.outcome!!.repaired && full.hulls==2)
    }

    @Test fun bubbleReturnsToSmallBadgeWithoutInverting() {
        val badge=androidx.compose.ui.geometry.Rect(4f,10f,22f,28f)
        val panel=androidx.compose.ui.geometry.Rect(16f,30f,396f,720f)
        check(bubbleBounds(badge,panel,0f)==badge && bubbleBounds(badge,panel,1f)==panel)
        for(i in -10..110) {
            val r=bubbleBounds(badge,panel,i/100f)
            check(r.width>0 && r.height>0)
            if(i<0)check(r.width<badge.width && (r.center-badge.center).getDistance()<.001f)
            if(i>100)check(r.width>panel.width && r.width<panel.width*1.04f)
        }
    }

    @Test fun subscriptionAddsOneUsableSlotEvenWhenFull() {
        val full=fresh().copy(phase=Phase.SHOP,modules=List(5){Owned(60+it,"ping")},funds=30,
            shop=Shop(listOf(Offer(OfferKind.MODULE,"cloudabo",4),Offer(OfferKind.MODULE,"backup",3))))
        check(runCatching { full.buy(1) }.isFailure)
        val sub=full.buy(0)
        check(sub.slots==7 && sub.modules.size==6 && sub.freeSlots==1 && sub.funds==26)
        val uid=sub.modules.last().uid
        val used=sub.buy(1)
        check(used.freeSlots==0 && runCatching { used.sell(uid) }.isFailure)
        val sold=used.sell(used.modules.last().uid).sell(uid)
        check(sold.slots==5 && sold.modules==full.modules)
        val pack=full.copy(pack=PackOpen(PackKind.MODULES,listOf("cloudabo","ping")))
        check(runCatching { pack.pick(1) }.isFailure && pack.pick(0).freeSlots==1)
        val fight=table(sub,card(q(Kind.SINGLE),Format.CHOICE),turns=1).answer(0)
        check(fight.outcome!!.items.single { it.label=="Cloud-Abo" }.value == -1)
    }

    /**
     * The numbers printed on a module are the ones it scores with: whatever it adds to an answer, in any format and
     * situation, stands on its label.
     */
    @Test fun theNumbersOnAModuleAreTheOnesItScoresWith() {
        val drawn=setOf("stichprobe","quantencomputer","raid0","mehrkern","pareto")
        for(d in catalog)check(fresh().readings(d).isNotEmpty() && readings(d).all { it.text.length<=8 }) { d.key }
        val cards=listOf(Kind.SINGLE to Format.CHOICE,Kind.TERM to Format.GAP,Kind.MULTI to Format.MULTI,Kind.NUMBER to Format.NUMBER,
            Kind.SINGLE to Format.TYPED,Kind.TEXT to Format.FREE,Kind.TRUTH to Format.TRUTH)
        val before=listOf(emptyList(),listOf(true),listOf(true,true),listOf(false),listOf(true,false))
        for(d in catalog)if(d.key !in drawn)for(level in listOf(0L,3L))for(past in before)for((kind,format) in cards)for(seal in listOf(Seal.NONE,Seal.REMATCH,Seal.FOCUS)) {
            val m=Owned(1,d.key,counter=6,bonus=Format.entries.associateWith { 8 },param=format.ordinal,upgrades=level)
            val task=q(kind,level=3)
            val played=past.map { Played("x",1,Format.GAP,it,false,0.0,Seal.NONE) }
            val v=table(fresh().copy(modules=listOf(m,Owned(2,"glossar")),funds=17,cards=34,system=4,lastEnergy=60.0,lastFormat=Format.GAP,
                streak=past.takeLastWhile { it }.size,visited=listOf(0,1)),card(task,format,seal=seal),turns=4)
                .let { t->t.copy(fight=t.fight!!.copy(played=played,turns=4-past.size,score=700.0,target=1000.0)) }
            val c=Ctx(v,v.fight!!,v.fight!!.hand[0],task,.4,v.streak+1,Random(1))
            val e=v.resolveEffect(0,c)
            val shown=v.readings(m)
            fun numbers(vararg of:Measure)=shown.filter { it.measure in of }.flatMap { r->
                r.text.trim('+','×').split('/').map { it.replace(',','.').toDouble() } }
            fun has(x:Double,list:List<Double>)=list.any { kotlin.math.abs(it-x)<.006 }
            val where="${d.key} Stufe $level $format $seal nach $past: $e, angezeigt $shown"
            // The run of one format is counted for the format just played; only that one continues it.
            if(d.key=="stapel" && format!=Format.GAP)continue
            if(e.e!=0.0)check(has(e.e,numbers(Measure.COLOUR))) { where }
            if(e.f!=0.0)check(has(e.f,numbers(Measure.MULT))) { where }
            if(e.x!=1.0)check(has(e.x,numbers(Measure.FACTOR))) { where }
            if(e.funds!=0)check(has(e.funds.toDouble(),numbers(Measure.SPARK))) { where }
        }
        // Copies show what they copy, growing modules their current worth.
        val v=fresh().copy(modules=owned("raid1","taschenrechner","digitalerzwilling"))
        check(v.readings(v.modules[0])==v.readings(v.modules[1]) && v.readings(v.modules[2]).single().text=="+35")
        check(fresh().copy(modules=owned("raid1")).let { it.readings(it.modules[0]) }.single().text=="1:1")
    }

    @Test fun legendaryModulesBreakTheRules() {
        val num=q(Kind.NUMBER)
        fun run(vararg keys:String,streak:Int=0)=table(fresh().copy(modules=owned(*keys),streak=streak),card(num,Format.NUMBER),card(num,Format.NUMBER,2))
        fun gain(vararg keys:String,streak:Int=0)=run(*keys,streak=streak).answer(100).fight!!.last!!.gain
        check(gain("mehrkern","taschenrechner","kritischerpfad")==(50+70)*3.0)
        check(gain("rekursion",streak=6)==50*3*2.0*7)
        check(gain("kaltstart")==1500.0 && run("kaltstart").answer(100).answer(100).fight!!.last!!.gain==225.0)
        // (50 + 3) / 2 for both.
        check(gain("quantencomputer")==floor(26.5*26.5))
        val open=run("opensource","taschenrechner").answer(100)
        check(open.modules.map { it.upgrades }==listOf(0L,1L) && run("opensource","taschenrechner").answer(0).modules.all { it.upgrades==0L })
        // One defeat per system is free, the next one is not.
        fun lose(v:Voyage)=table(v,card(num,Format.NUMBER),turns=1).answer(0)
        val first=lose(fresh().copy(modules=owned("hochverfuegbar")))
        check(first.hulls==2 && first.outcome!!.backup && lose(first).hulls==1)
        check(lose(lose(first).copy(system=2)).hulls==1)
        val shop=fresh().copy(phase=Phase.SHOP,funds=9,modules=owned("monopol"),shop=Shop(listOf(Offer(OfferKind.MODULE,"adakern",15),Offer(OfferKind.VOUCHER,"HAND",10)),rerolls=4))
        check(shop.price(shop.shop!!.offers[0])==1 && shop.buy(1).funds==8 && shop.rerollPrice==1)
        // Very rare in the shop and never in the first system.
        val offers=(1..3000).flatMap { seed->fresh(seed=seed).copy(system=3).openShop(0).shop!!.offers.filter { it.kind==OfferKind.MODULE } }
        val share=offers.count { moduleByKey.getValue(it.key).rarity==Rarity.LEGENDARY }.toDouble()/offers.size
        check(share in .002.. .012) { "Anteil legendär $share" }
    }

    @Test fun bufferTimeLengthensTheQuickRound() {
        check(fresh().rushSeconds==20 && fresh().copy(modules=owned("pufferzeit")).rushSeconds==30)
        check(fresh().copy(modules=listOf(Owned(1,"pufferzeit",upgrades=1))).rushSeconds==35)
        check(fresh().copy(modules=owned("raid1","pufferzeit")).rushSeconds==40)
        check(fresh().copy(modules=owned("pufferzeit","mehrkern")).rushSeconds==40)
        check(fresh().copy(modules=listOf(Owned(1,"pufferzeit",idle=2))).rushSeconds==20)
        val old=Shower.decode("5\nFrage\tAntwort")
        check(old.hits==5 && old.missed==listOf("Frage" to "Antwort") && old.known.isEmpty() && old.seconds==20)
        val now=Shower(2,listOf("a" to "b"),listOf("c" to "d","e" to "f"),2,30,7)
        check(Shower.decode(now.encode())==now)
    }

    @Test fun workshopIsRepeatableAndNeverChargesAnInvalidSelection() {
        check(catalog.all { (it.unlock?.field ?: 0)==0 && Owned(1,it.key).tuning.tenths>0 })
        val original=fresh().copy(phase=Phase.SHOP,modules=owned("zweifaktor","backup","tagesgeld","checkliste","ping"),
            funds=100,shop=Shop(listOf(Offer(OfferKind.UPGRADE,"CHOICE",9),Offer(OfferKind.UPGRADE,"RANDOM",5))))
        val uid=original.modules.first().uid
        check(runCatching { original.buy(0) }.isFailure && runCatching { original.buy(0,targetUid=-1) }.isFailure)
        check(runCatching { original.copy(funds=8).buy(0,targetUid=uid) }.isFailure)
        check(runCatching { original.copy(modules=emptyList()).buy(1) }.isFailure)
        check(runCatching { original.buy(1,targetUid=uid) }.isFailure)
        val a=original.move(0,4).buy(0,targetUid=uid)
        check(a.funds==91 && a.modules.last().upgrades==1L && a.modules.last().upgradeValue()=="Multiplikator ×2,1")
        check(runCatching { a.buy(0,targetUid=uid) }.isFailure)
        val random=a.buy(1)
        check(random.funds==86 && random.modules.sumOf { it.upgrades }==2L && random.modules==a.buy(1).modules)
        check(random.reroll().shop!!.offers.filter { it.kind==OfferKind.UPGRADE }.all { it.sold })
        val boosted=original.modules.first().copy(upgrades=10000)
        check(original.copy(modules=listOf(boosted)).buy(1).modules.single().upgrades==10001L)
        val num=q(Kind.NUMBER)
        fun boost(level:Long)=table(fresh().copy(streak=1,modules=listOf(boosted.copy(upgrades=level))),card(num,Format.NUMBER)).answer(100)
        check(boost(1).fight!!.last!!.gain==472.0 && boost(10).fight!!.last!!.gain==675.0)
        val income=original.copy(modules=listOf(Owned(1,"tagesgeld",upgrades=1)))
        fun lose(v:Voyage)=table(v,card(num,Format.NUMBER),turns=1).answer(0)
        val half=lose(income)
        check(half.modules.single().credit==5 && lose(half).funds==105)
        val lease=original.copy(modules=emptyList(),pack=PackOpen(PackKind.MODULES,listOf("leasing"))).pick(0)
        check(lease.modules.single().lease==6 && lease.modules.single().key!="leasing")
        val rolls=(1..1000).map { seed->original.copy(seed=seed).openShop(0).shop!!.offers.also { offers->
            check(offers.any { it.kind==OfferKind.PACK } && offers.any { it.kind==OfferKind.VOUCHER })
        }.find { it.kind==OfferKind.UPGRADE }?.key }
        check(rolls.count { it=="CHOICE" } in 10..55 && rolls.count { it=="RANDOM" } in 240..360)
    }

    @Test fun workshopEffectsSurviveSavingAndDoNotDependOnSubjects() {
        val json=kotlinx.serialization.json.Json
        val old=json.decodeFromString(Owned.serializer(),"""{"uid":17,"key":"zweifaktor"}""")
        check(old.upgrades==0L && old.credit==0)
        val all=fresh().copy(modules=catalog.mapIndexed { i,d->Owned(i+1,d.key,upgrades=27,credit=3) })
        val data=json.encodeToString(Voyage.serializer(),all)
        check(json.decodeFromString(Voyage.serializer(),data)==all)
        val num=q(Kind.NUMBER)
        val single=q(Kind.SINGLE)
        val first=card(single,Format.CHOICE)
        val same=card(single,Format.CHOICE,2)
        val write=card(num,Format.NUMBER,3)
        val batch=table(fresh().copy(modules=listOf(Owned(1,"stapel",upgrades=1))),first,same,write)
        val one=batch.answer(100)
        check(one.fight!!.last!!.gain==44.0)
        check(one.answer(100).fight!!.last!!.gain==87.0)
        check(batch.answer(0).answer(100).fight!!.last!!.gain==44.0)
        val change=table(fresh().copy(modules=owned("schnittstelle")),first,write)
        check(change.answer(100).answer(100).fight!!.last!!.gain==450.0)
        check(change.answer(0).answer(100).fight!!.last!!.gain==300.0)
        val growth=Owned(1,"kaizen",bonus=mapOf(Format.NUMBER to 20),upgrades=5)
        check(table(fresh().copy(modules=listOf(growth)),write).answer(100).fight!!.last!!.gain==240.0)
        // The same card and state in two different subjects and learning fields.
        for(m in all.modules) {
            val v=table(fresh().copy(modules=listOf(m)),write)
            fun run(task:Exercise)=v.ignite(v.fight!!,write,task,100,false,.5,0)
            check(run(num)==run(num.copy(subject="Anderes Fach",field=12,module="W05"))) { m.key }
        }
    }

    @Test fun perfectAnswersCoverEvenAnUnfortunateOrderButNeverAnError() {
        val single=q(Kind.SINGLE)
        val a=card(single,Format.CHOICE)
        val b=a.copy(uid=2)
        val dealt=table(fresh(),a,b,turns=2,target=180.0)
        val start=dealt.copy(fight=dealt.fight!!.copy(perfect=true))
        check(start.trialScore(Mind(bank,emptyList()))==75.0)
        val win=start.answer(100).answer(100)
        check(win.outcome!!.won && win.score==180.0 && win.fight!!.last!!.steps.any { it.label.startsWith("Fehlerfrei") })
        check(!start.answer(0).answer(100).outcome!!.won && !start.answer(100).answer(0).outcome!!.won)
        val hinted=start.copy(fight=start.fight!!.copy(hand=listOf(a.copy(aided=true),b)))
        check(!hinted.answer(100).answer(100).outcome!!.won)
        val partial=card(q(Kind.TEXT),Format.FREE)
        val free=start.copy(fight=start.fight!!.copy(target=1000.0,hand=listOf(partial,b)))
        check(!free.answer(50).answer(100).outcome!!.won)
    }

    @Test fun sameHandNeedsMoreHitsAsTheFlightProgresses() {
        // Four identical 100-point cards, same loadout throughout. Start at series 3, 10× total.
        val points=2000.0
        val goals=(1..30).map { stage->
            val v=fresh().copy(system=stage)
            v.balancedGoal(Stop.SMALL,minOf(baseTarget(stage),650.0),650.0,points*4)
        }
        check(goals.zipWithNext().all { (a,b)->b>=a })
        val hits=goals.map { kotlin.math.ceil(it/points).toInt() }
        check(hits.distinct()==listOf(1,2,3,4) && hits.last()==4) { "Treffer $hits" }
    }

    @Test fun oversizedBuildDoesNotWinWithOneHitForever() {
        // A four-turn loadout that can repeat the 38,192-point ignition from the example fight.
        val hit=38192.0
        val plain=2870.0
        val targets=(1..30).map { stage->
            val v=fresh().copy(system=stage,ease=1.5)
            v.balancedGoal(Stop.SMALL,minOf(baseTarget(stage),plain),plain,4*hit)
        }
        check(targets.zipWithNext().all { (a,b)->b>=a })
        check(targets.first()<hit && targets[4]>hit && targets.last()>3*hit)
        check(targets.all { it<=4*hit*.88 })
    }

    @Test fun continuousBuildCurveKeepsCleanPlayWinnable() {
        val mind=Mind(bank,emptyList())
        val strong=fresh().copy(modules=owned("zweifaktor","adakern","pruefungsamt","kaizen","netzwerkeffekt","raid0","vieraugen")
            .map { it.copy(upgrades=4) })
        val curve=(1..15).flatMap { stage->(0..2).map { stop->strong.copy(system=stage,stop=stop).buildShare(Stop.SMALL) } }
        check(curve.zipWithNext().all { (a,b)->b>a && b-a<.025 })
        for(seed in 1..12)for(stage in listOf(1,2,3,4,5,8,11,15,24))for(stop in listOf(0,2)) {
            val v=strong.copy(seed=seed,system=stage,stop=stop)
            val deal=v.enter(mind,0L)
            val f=deal.fight!!
            // Verify that the dealt hand is winnable even without the perfect-round fallback.
            var run=deal.copy(fight=f.copy(perfect=false))
            val plain=v.copy(modules=emptyList()).enter(mind,0L).fight!!.target
            // Early RAID failures can wipe out both adjacent modules, so the one-miss cap takes precedence.
            if(stage>FORGIVING_SYSTEMS)check(f.target>plain) { "System $stage, Seed $seed, $stop, ${f.target} / $plain" }
            check(f.target<=run.trialScore(mind)*.88)
            while(run.phase==Phase.FIGHT) {
                val turn=run.fight!!
                val c=if(Rule.PROJECT in turn.rules)turn.hand.first() else turn.hand.maxBy {
                    run.printed(it,byId.getValue(it.id),0).let { (e,x)->e.toDouble()*x }
                }
                run=run.answer(100,uid=c.uid)
            }
            check(run.outcome!!.won) { "System $stage, Seed $seed, $stop" }
        }
        val lost=table(strong,card(q(Kind.NUMBER),Format.NUMBER),turns=1).answer(0)
        check(lost.buildShare(Stop.SMALL)<strong.buildShare(Stop.SMALL))
    }

    @Test fun shopPacksSignalsAndSelling() {
        val v=fresh().copy(funds=30,phase=Phase.RESULT,outcome=Outcome(true,Stop.SMALL,emptyList(),0.0,false,false,false,-1,1.0,1.0))
        val shop=v.proceed().chooseRoute(false)
        val s=shop.shop!!
        check(shop.phase==Phase.SHOP && s.offers.count { it.kind==OfferKind.MODULE }==2 && s.offers.count { it.kind==OfferKind.PACK }==2)
        check(s.discount==1 && s.offers.filter { it.kind==OfferKind.MODULE }.all { o->moduleByKey.getValue(o.key).rarity<Rarity.EPIC })
        val i=s.offers.indexOfFirst { it.kind==OfferKind.MODULE }
        val price=shop.price(s.offers[i])
        val bought=shop.buy(i)
        check(bought.funds==30-price && bought.modules.size==1 && runCatching { bought.buy(i) }.isFailure)
        val m=bought.modules.single()
        check(bought.sell(m.uid).funds==bought.funds+bought.sellValue(m) && bought.sellValue(m)==(if(m.lease>0)0 else maxOf(1,m.paid/2)))
        // Rerolling starts at one spark and costs one more each time.
        check(shop.rerollPrice==1 && shop.reroll().let { it.funds==29 && it.rerollPrice==2 })
        val full=shop.copy(modules=List(5){Owned(60+it,"ping",paid=3)})
        check(runCatching { full.buy(i) }.isSuccess == (s.offers[i].key=="cloudabo"))
        val pack=s.offers.indexOfFirst { it.kind==OfferKind.PACK }
        val opened=shop.buy(pack)
        check(opened.pack!!.choices.size==3 && runCatching { opened.leave() }.isFailure)
        val picked=opened.pick(0)
        check(picked.pack==null && (picked.stars.isNotEmpty() || picked.tools.isNotEmpty() || picked.modules.isNotEmpty()))
        // A free module and a free reroll from signals.
        val gift=fresh().copy(signals=listOf(Signal.FREE_MODULE,Signal.RADIO),phase=Phase.ROUTE).chooseRoute(false)
        val first=gift.shop!!.offers.indexOfFirst { it.kind==OfferKind.MODULE }
        check(gift.price(gift.shop!!.offers[first])==0 && gift.rerollPrice==0 && gift.signals.isEmpty())
    }

    @Test fun toolsChangeTheTable() {
        val single=bank.first { it.kind==Kind.SINGLE }
        val mind=Mind(bank+single.copy(id="S-variante",prompt="Andere Formulierung"),emptyList())
        val v=table(fresh().copy(tools=listOf(Tool.CONVERTER,Tool.STAMP,Tool.CAPSULE,Tool.COPIER)),card(single,Format.CHOICE))
        val converted=v.use(0,1,mind,0L)
        check(converted.fight!!.hand.single().format==Format.TYPED && converted.tools.size==3)
        check(converted.use(0,1,mind,0L).fight!!.hand.single().seal==Seal.FOCUS)
        check(converted.use(1,-1,mind,0L).fight!!.turns==5)
        val copied=converted.use(2,1,mind,0L)
        check(copied.fight!!.hand.size==2 && copied.fight!!.hand[1].id=="S-variante")
        check(runCatching { table(fresh().copy(tools=listOf(Tool.COPIER)),card(bank[5],Format.CHOICE)).use(0,1,mind,0L) }.isFailure)
    }

    /** A tool is never used up for nothing: where it could not help, it stays on board. */
    @Test fun toolsStayOnBoardWhereTheyCannotHelp() {
        val single=bank.first { it.kind==Kind.SINGLE }
        val truth=bank.first { it.kind==Kind.TRUTH }
        val mind=Mind(bank,emptyList())
        fun use(tool:Tool,c:Card)=runCatching { table(fresh().copy(tools=listOf(tool)),c).use(0,1,mind,0L).fight!!.hand.single() }
        val plain=card(single,Format.CHOICE)
        check(use(Tool.CRIB,plain).getOrThrow().aided)
        for(c in listOf(plain.copy(aided=true),card(truth,Format.TRUTH),plain.copy(format=Format.RUSH)))check(use(Tool.CRIB,c).isFailure) { "$c" }
        check(use(Tool.LOOKUP,plain).getOrThrow().let { it.peek && it.seal==Seal.NEW })
        // A seal that is worth more survives the reference book.
        check(use(Tool.LOOKUP,plain.copy(seal=Seal.REMATCH)).getOrThrow().let { it.peek && it.seal==Seal.REMATCH })
        check(use(Tool.LOOKUP,plain.copy(peek=true)).isFailure)
        for(seal in listOf(Seal.FOCUS,Seal.REMATCH))check(use(Tool.STAMP,plain.copy(seal=seal)).isFailure)
    }

    @Test fun modulesUnderConstructionDoNothingYet() {
        val single=q(Kind.SINGLE)
        val built=fresh().copy(modules=owned("ping","ueberstunden","loadbalancer","skonto","backup"))
        val site=built.copy(modules=built.modules.map { it.copy(idle=2) })
        check(built.ping && !site.ping && built.turnsFor(emptyList())==5 && site.turnsFor(emptyList())==4)
        check(built.swapsFor(emptyList())==site.swapsFor(emptyList())+1)
        // A backup that is not finished cannot catch a defeat and is not used up by one either.
        fun lose(v:Voyage)=table(v.copy(modules=v.modules.filter { it.key=="backup" }),card(single,Format.CHOICE),turns=1).answer(0)
        check(lose(built).let { it.hulls==2 && it.outcome!!.backup && it.modules.isEmpty() })
        check(lose(site).let { it.hulls==1 && !it.outcome!!.backup && it.modules.single().idle==1 })
        // The subscription brings its slot along at once, or a full ship could not build it.
        check(fresh().copy(modules=owned("cloudabo").map { it.copy(idle=2) }).slots==7)
    }

    @Test fun aRematchThatWasNotPlayedComesBack() {
        val (a,b)=bank.filter { it.kind==Kind.SINGLE }.take(2)
        val done=table(fresh(),card(a,Format.CHOICE),card(b,Format.CHOICE,2,Seal.REMATCH),target=1.0).answer(100)
        check(done.phase==Phase.RESULT && done.revenge==listOf(Revenge(b.id,done.fights+0))) { "${done.revenge} ${done.fights}" }
        val played=table(fresh(),card(a,Format.CHOICE,seal=Seal.REMATCH),card(b,Format.CHOICE,2),target=1.0).answer(100)
        check(played.revenge.isEmpty())
    }

    @Test fun anEmptyPileKeepsTheHand() {
        val v=table(fresh(),card(bank[0],Format.CHOICE),card(bank[1],Format.CHOICE,2))
        check(runCatching { v.swap(1) }.isFailure)
        val next=v.copy(fight=v.fight!!.copy(draw=listOf(card(bank[2],Format.CHOICE,3)))).swap(1)
        check(next.fight!!.hand.map { it.uid }==listOf(3,2) && next.fight!!.swaps==2 && next.fight!!.draw.isEmpty())
    }

    @Test fun rankingSortsByProgressThenThrust() {
        val v=fresh().copy(score=1e300)
        val one=ranked(emptyList(),v,0)
        check(one.single().points==thrust(1e300) && ranked(one,v,30)==one)
        val further=ranked(one,v.copy(system=2,score=10.0),40)
        check(further.size==1 && further.single().sector==2)
        val result=(1..50).fold(further){scores,i->ranked(scores,fresh(seed=i).copy(id="r$i",score=i.toDouble()),i.toLong())}
        check(result.size==30 && result.first().id=="test" && result[1].points==50.toBigInteger())
        check(ranked(result,fresh().copy(id="zero",score=0.0),99)==result)
    }

    // ---- Balance -------------------------------------------------------------------------------

    /** One simulated flight: the system it ended in (above the cap: still flying), boards passed and the build. */
    private data class Run(val open:Boolean,val system:Int,val fights:Int,val score:Double,val gains:Map<Int,List<Double>> = emptyMap(),
                           val build:String="",val exams:Int=0,val modules:Set<String> = emptySet(),val offered:Set<String> = emptySet(),
                           val main:Format=Format.CHOICE,val formats:Map<Format,Int> = emptyMap(),val firstWon:Boolean=false)
    /** How a sensible player rates a module for a build that mostly plays [main]. */
    private fun worth(key:String,v:Voyage,main:Format):Double=when(key) {
        "mehrkern","rekursion","opensource","kaltstart","quantencomputer"->11.0; "monopol","hochverfuegbar"->9.0
        "adakern"->10.0; "pruefungsamt","pruefungsfieber"->9.0; "kanban","breakeven"->8.0
        "bigdata","blockchain","nutzwertanalyse"->7.0; "kritischerpfad","zweifaktor","netzwerkeffekt","raid0","raid1","digitalerzwilling","kaizen","retrospektive"->6.0
        "pflichtenheft"->if(v.has("lastenheft"))9.0 else 5.0; "lastenheft"->if(v.has("pflichtenheft"))8.0 else 4.0
        "dailyscrum","sla","primaerschluessel","volumenlizenz","pareto","farbtiefe","backup","cloudabo","zertifikat"->5.0
        "taschenrechner"->if(main==Format.NUMBER)6.0 else 1.0; "glossar"->if(main==Format.GAP)6.0 else 1.0
        "zehnfinger"->if(main==Format.TYPED)6.0 else 1.0; "checkliste","vieraugen"->if(main==Format.MULTI)6.0 else 1.0
        "paragrafenreiter"->if(main==Format.FREE)6.0 else 1.0
        "stapel","schnittstelle","changemanagement","stichprobe","matrixorganisation","cache","ergonomie","tagesgeld","crowdfunding","wissensdatenbank",
        "velocity","ausbilderin","firewall","homeoffice","leasing","kiassistent"->4.0
        else->2.0
    }
    /**
     * A simulated learner: [skill] is the chance to know a level-1 choice answer, harder formats cost a
     * little. Unknown cards are passed with "Weiß ich nicht" when a guess could not work or would risk a series.
     * The policy plays the strongest printed card, buys modules that fit its build, levels its main
     * format with star packs, keeps multipliers on the right and saves for interest.
     */
    private fun simulate(seed:Int,mode:Tour,skill:Double,pilot:Pilot=Pilot.LUNA,cap:Int=40,practice:Int=140,handy:Boolean=false):Run {
        val rnd=Random(seed*7919+13)
        var now=40*DAY
        var mind=Mind(bank,emptyList(),showers=showers)
        // A returning learner: earlier practice spread over five weeks.
        val times=List(practice){ rnd.nextLong(5*DAY,39*DAY) }.sorted()
        for((i,q) in bank.shuffled(Random(seed)).take(practice).withIndex()) {
            val a=mind.record(q,Grade(if(rnd.nextDouble()<skill)100 else 0),20000,!q.choice,false,"Quiz",times[i])
            mind=mind.after(a)
        }
        val playedFormats=HashMap<Format,Int>()
        val gains=HashMap<Int,MutableList<Double>>()
        val offered=HashSet<String>()
        fun main()=playedFormats.maxByOrNull { it.value }?.key ?: Format.CHOICE
        var v=voyage(seed,pilot,mode,emptySet(),now,"sim")
        var firstWon:Boolean?=null
        var guard=0
        while(!v.over && v.system<=cap && guard++<40000) {
            now+=45_000
            v=when(v.phase) {
                Phase.MAP->{
                    // The first landing goes to the easiest body, the second to the best-paying one, like the old big planet.
                    // At a double or triple star the player challenges the lowest target.
                    val aimed=when {
                        v.stop==1->v.open.filter { it.kind!=Stop.DWARF }.maxByOrNull { it.kind.reward }?.let { v.select(it.index) } ?: v
                        v.stop==2 && v.rivalsAt(v.system).size>1->v.select(v.rivalsAt(v.system).indices.minBy { v.target(sun=it) })
                        else->v
                    }
                    aimed.enter(mind,now)
                }
                Phase.FIGHT->{
                    if(handy && v.fight!!.active<0)v=prepare(v,mind,now)
                    val f=v.fight!!
                    if(f.active<0) {
                        fun worth(c:Card)=v.printed(c,mind.byId.getValue(c.id),0).let { (e,x)->e.toDouble()*x }*(if(handy)v.crewFactor(c,f) else 1.0)
                        val best=if(Rule.PROJECT in f.rules)f.hand.first() else f.hand.maxBy(::worth)
                        (if(handy && pilot==Pilot.OTTA)v.bet(OTTA_STAKE) else v).play(best.uid)
                    } else {
                        val c=f.activeCard!!
                        val q=mind.byId.getValue(c.id)
                        val cost=when(c.format){Format.CHOICE,Format.TRUTH,Format.RUSH->0.0;Format.GAP->.06;Format.MULTI->.08;Format.NUMBER->.1;Format.TYPED->.12;Format.FREE->.15}
                        // Shorter clocks in later systems cost a little, even for answers the learner knows.
                        val knows=rnd.nextDouble()<skill-cost-.04*(q.level-1)-.006*(v.system-2).coerceIn(0,25)
                        val lucky=!knows && rnd.nextDouble()<when(c.format){Format.CHOICE->if(pilot==Pilot.PIXEL)1.0/(q.right.size+1) else .3;Format.MULTI->if(pilot==Pilot.PIXEL).33 else 0.0;Format.TRUTH->.5;else->0.0}
                        // A known answer slips now and then. The game has no "Weiß ich nicht": every card is answered.
                        val slip=knows && rnd.nextDouble()<.04
                        val pass=false
                        val points=if(!slip && (knows || lucky))100 else 0
                        // A quick round leaves no trace in the learning profile; its right answers set the energy.
                        val a=if(c.format==Format.RUSH)null else mind.record(q,Grade(points),20000,c.format.typed,false,"Reise",now)
                        if(a!=null)mind=mind.after(a)
                        else v=v.showered(if(points==100)rnd.nextInt(7,13) else 3)
                        playedFormats.merge(c.format,1,Int::plus)
                        v.resolve(q,points,pass,a?.mix ?: -1.0).also { n->
                            gains.getOrPut(v.system){ArrayList()}+=n.fight!!.last!!.gain
                            if(v.fights==0 && firstWon==null && n.phase!=Phase.FIGHT)firstWon=n.outcome?.won==true
                        }
                    }
                }
                Phase.RESULT->v.proceed()
                Phase.ROUTE->v.chooseRoute(false)
                Phase.MOON->v.moonDone(true)
                Phase.ORBIT->v.leaveOrbit()
                Phase.SHOP->{
                    var s=v
                    val focus=main()
                    fun seen(){ offered+=s.shop!!.offers.filter { it.kind==OfferKind.MODULE }.map { it.key }; s.pack?.takeIf { it.kind==PackKind.MODULES }?.let { offered+=it.choices } }
                    seen()
                    // A prize from a dwarf planet or the singularity waits at the door.
                    s.pack?.let { p->
                        s=when(p.kind) {
                            PackKind.STARS->s.pick(p.choices.indexOf(focus.name).coerceAtLeast(0))
                            PackKind.TOOLS->if(s.tools.size<s.toolSlots)s.pick(0) else s.skipPack()
                            PackKind.MODULES->if(s.modules.size<s.slots)s.pick(p.choices.indices.maxBy { worth(p.choices[it],s,focus) }) else s.skipPack()
                        }
                    }
                    // Star packs level the format the build plays most.
                    val pack=s.shop!!.offers.indexOfFirst { !it.sold && it.kind==OfferKind.PACK && it.key==PackKind.STARS.name }
                    if(pack>=0 && s.funds>=s.price(s.shop!!.offers[pack])+3) {
                        s=s.buy(pack)
                        val choice=s.pack!!.choices.indexOf(focus.name)
                        s=if(choice>=0)s.pick(choice) else s.pick(0)
                    }
                    // Funds above the interest reserve are spent on rerolls, as a real player would.
                    var rolls=0
                    while(true) {
                        s=shopModules(s,focus)
                        if(rolls<5 && s.funds-s.rerollPrice>=s.interestCap*5+6){s=s.reroll();rolls++;seen()} else break
                    }
                    val voucher=s.shop!!.offers.indexOfFirst { !it.sold && it.kind==OfferKind.VOUCHER }
                    if(voucher>=0 && s.funds>=s.price(s.shop!!.offers[voucher])+12)s=s.buy(voucher)
                    val upgrade=s.shop!!.offers.indexOfFirst { !it.sold && it.kind==OfferKind.UPGRADE }
                    if(upgrade>=0 && s.modules.isNotEmpty() && s.funds>=s.price(s.shop!!.offers[upgrade])+5) {
                        val target=if(s.shop!!.offers[upgrade].key=="CHOICE")s.modules.maxBy { worth(it.key,s,focus) }.uid else null
                        s=s.buy(upgrade,targetUid=target)
                    }
                    // Flat bonuses first, multipliers last.
                    val order=s.modules.sortedBy { if(it.def.family==Family.MULTIPLIER)1 else 0 }
                    s=s.copy(modules=order.map { if(it.key=="nutzwertanalyse")it.copy(param=focus.ordinal) else it })
                    s.leave()
                }
                Phase.OVER->v
            }
        }
        check(v.over || v.system>cap){"Lauf hängt in ${v.phase}"}
        val build=v.modules.joinToString { it.key+(if(it.edition!=Edition.NONE)"/"+it.edition.name.take(3) else "")+(if(it.counter>0)"#"+it.counter else "") }+
            " | Sterne "+v.stars.entries.joinToString { it.key.name.take(3)+it.value }+" | Funken ${v.funds} | Haupt ${main()}"
        return Run(!v.over,v.system,v.fights,v.score,gains,build,v.stats.exams,v.modules.map { it.key }.toSet(),offered,main(),playedFormats,firstWon==true)
    }
    /** Before a card is played: use every tool that helps, then swap weak cards for the next ones in the deck. */
    private fun prepare(start:Voyage,mind:Mind,now:Long):Voyage {
        var v=start
        fun worth(c:Card)=v.printed(c,mind.byId.getValue(c.id),0).let { (e,x)->e.toDouble()*x }
        var slot=0
        while(slot<v.tools.size) {
            val hand=v.fight!!.hand
            val card=when(v.tools[slot]) {
                Tool.CONVERTER->hand.filter { c->(c.format==Format.CHOICE || c.format==Format.MULTI) && concise(mind.byId.getValue(c.id)) }.maxByOrNull(::worth)
                Tool.STAMP->hand.filter { it.seal!=Seal.FOCUS && it.seal!=Seal.REMATCH }.maxByOrNull(::worth)
                Tool.LOOKUP->hand.filter { it.seal==Seal.NONE && it.format!=Format.RUSH }.maxByOrNull(::worth)
                Tool.CRIB,Tool.COPIER,Tool.CASEFILE->null
                else->hand.first()
            }
            // Kernel finds so many that a tool nobody needs now only blocks the belt.
            if(card!=null)v=v.use(slot,card.uid,mind,now) else if(v.pilot==Pilot.KERNEL && v.tools.size==v.toolSlots)v=v.discard(slot) else slot++
        }
        // Vega may look through the whole pile once.
        var looks=v.fight!!.draw.size
        while(v.fight!!.swaps>0 && v.fight!!.draw.isNotEmpty() && v.fight!!.hand.size>1 && looks-->0)v=v.swap(v.fight!!.hand.minBy(::worth).uid)
        return v
    }
    /** Every pilot changes a rule of the game; here each of them does what its line on the start page says. */
    @Test fun crewPowersActAsDescribed() {
        val single=q(Kind.SINGLE)
        val typed=card(single,Format.TYPED)
        fun hand(p:Pilot,vararg formats:Format)=table(fresh(p),*formats.mapIndexed { i,f->card(single,f,i+1) }.toTypedArray())
        fun gain(v:Voyage)=v.fight!!.last!!.gain
        // Luna: one mistake in each system costs neither the try nor the series nor a firewall, nine times in all.
        val cat=hand(Pilot.LUNA,Format.CHOICE,Format.CHOICE).let { it.copy(streak=2,fight=it.fight!!.copy(shields=listOf("Firewall"))) }
        val landed=cat.answer(0)
        check(landed.paws==CAT_LIVES-1 && landed.streak==2 && landed.fight!!.turns==4 && landed.fight!!.shields.size==1 && landed.fight!!.last!!.saved)
        check(!landed.forgives && landed.copy(system=landed.system+1).forgives)
        check(landed.answer(0).let { it.paws==CAT_LIVES-1 && it.fight!!.turns==3 && it.fight!!.shields.isEmpty() })
        check(cat.copy(paws=0).answer(0).let { it.paws==0 && it.fight!!.turns==3 && it.fight!!.shields.isEmpty() })
        // Bit: every second right answer counts double. A mistake in between changes nothing.
        var beat=hand(Pilot.BIT,Format.CHOICE,Format.CHOICE,Format.CHOICE,Format.CHOICE)
        beat=beat.answer(100);check(gain(beat)==30.0 && beat.fight!!.onBeat)
        beat=beat.answer(0);check(beat.fight!!.onBeat)
        beat=beat.answer(100);check(gain(beat)==60.0 && !beat.fight!!.onBeat)
        // Vega: swaps never run out, and neither does the pile.
        var wave=hand(Pilot.VEGA,Format.CHOICE).let { it.copy(fight=it.fight!!.copy(draw=listOf(card(single,Format.CHOICE,8),card(single,Format.CHOICE,9)))) }
        val seen=(1..9).map { wave=wave.swap(wave.fight!!.hand.single().uid);wave.fight!!.hand.single().uid }
        check(seen==listOf(8,9,1,8,9,1,8,9,1) && wave.fight!!.swaps==3 && wave.fight!!.turns==4)
        // Nova: what is typed counts double, also when she types although there are options.
        check(gain(table(fresh(Pilot.NOVA),typed).answer(100))==2*gain(table(fresh(),typed).answer(100)))
        check(gain(hand(Pilot.NOVA,Format.CHOICE).let { it.play(it.fight!!.hand.first().uid).resolve(single,100,written=true) })==60.0)
        check(gain(hand(Pilot.NOVA,Format.CHOICE).answer(100))==30.0)
        // Kernel: a tool for every right answer while there is room.
        val belt=hand(Pilot.KERNEL,Format.CHOICE,Format.CHOICE).copy(tools=emptyList()).answer(100)
        check(belt.tools.single()==belt.fight!!.last!!.tool && belt.answer(0).tools.size==1)
        // Pixel: two wrong options vanish, never a right one, and never the last wrong one.
        val pixel=fresh(Pilot.PIXEL)
        for(x in bank.filter { it.choice })choicesFor(x,3,4).let { order->
            val gone=pixel.hides(x,order)
            check(gone.none { it in x.right } && gone.size<=2 && order.size-gone.size>x.right.size) { x.id }
            check(x.kind!=Kind.SINGLE || order.size<4 || gone.size==2)
            check(fresh().hides(x,order).isEmpty())
        }
        // Otta: the bet comes back twice or not at all, never exceeds what is there and is over after one answer.
        val coin=hand(Pilot.OTTA,Format.CHOICE,Format.CHOICE)
        check(coin.bet(3).answer(100).funds==coin.funds+3 && coin.bet(3).answer(0).funds==coin.funds-3)
        check(coin.bet(3).answer(100).fight!!.stake==0)
        check(coin.bet(99).fight!!.stake==OTTA_STAKE && coin.copy(funds=1).bet(3).answer(0).funds==0)
    }
    /** Every pilot flies about equally far: the powers differ in style, none is a trap and none a must. A rare legendary
     * module carries a single flight very far, so the means need many flights. */
    @Test fun pilotsFlyAboutEquallyFar() {
        val n=(System.getenv("PILOT_RUNS") ?: "120").toInt()
        for(skill in listOf(.75,.92).filter { System.getenv("PILOT_SKILL")?.toDouble()?.equals(it) ?: true }) {
            val runs=Pilot.entries.flatMap { p->List(n) { p to it } }.parallelStream()
                .map { (p,i)->p to simulate(6000+i,Tour.ENDLESS,skill,pilot=p,handy=true) }.toList().groupBy({ it.first },{ it.second })
            val means=runs.mapValues { (p,r)->report("${p.title} · ${(skill*100).toInt()} %",r).mean }
            println("Balance Crew ${(skill*100).toInt()} %: "+means.entries.joinToString { it.key.title+" %.2f".format(it.value) })
            if(System.getenv("PILOT_RUNS")==null)check(means.values.min()>=.75*means.values.max()) { "Eine Figur fällt zurück: $means" }
        }
    }
    /** Buys the modules that fit the build best and sells the weakest one when all slots are taken. */
    private fun shopModules(start:Voyage,focus:Format):Voyage {
        var s=start
        while(true) {
            val offer=s.shop!!.offers.withIndex().filter { (_,o)->!o.sold && o.kind==OfferKind.MODULE && s.price(o)<=s.funds }
                .maxByOrNull { worth(it.value.key,s,focus) } ?: return s
            val value=worth(offer.value.key,s,focus)
            if(s.modules.size>=s.slots) {
                // Selling an antimatter module or the cloud subscription frees no slot.
                val weakest=s.modules.filter { it.edition!=Edition.ANTIMATTER && it.key!="cloudabo" }
                    .minByOrNull { worth(it.key,s,focus) } ?: return s
                if(worth(weakest.key,s,focus)+2>value)return s
                s=s.sell(weakest.uid)
                if(s.modules.size>=s.slots)return s
            }
            if(s.price(offer.value)>s.funds)return s
            s=s.buy(offer.index)
        }
    }
    private class Spread(val mean:Double,val median:Int,val p90:Int,val best:Int,val board8:Double,val open:Double,val firstWon:Double=0.0)
    private fun report(label:String,runs:List<Run>):Spread {
        val systems=runs.map { it.system }.sorted()
        val spread=Spread(systems.average(),systems[systems.size/2],systems[(systems.size*9)/10],systems.last(),
            runs.count { it.exams>=2 }.toDouble()/runs.size,runs.count { it.open }.toDouble()/runs.size,runs.count { it.firstWon }.toDouble()/runs.size)
        println("Balance $label: erste Landung gewonnen ${"%.0f".format(runs.count { it.firstWon }*100.0/runs.size)} % · Ø System ${"%.1f".format(spread.mean)} · Median ${spread.median} · 90 % ${spread.p90} · bestes ${spread.best}"+
            " · Prüfung System 8 bestanden ${"%.0f".format(spread.board8*100)} % · noch im Flug ${"%.0f".format(spread.open*100)} %")
        return spread
    }
    @Test fun balanceDiagnostics() {
        if(System.getenv("BALANCE_DIAG")==null)return
        val runs=List(40){ simulate(1000+it,Tour.ENDLESS,.95) }
        for(system in 1..30) {
            val all=runs.flatMap { it.gains[system].orEmpty() }.sorted()
            if(all.isEmpty())continue
            val turn=all[all.size/2]
            val top=all[(all.size*9)/10]
            println("Diag System $system: n=${all.size} Median Zug ${turn.toInt()} · 90 % ${top.toInt()} · Ziel klein ${fresh().target(system,0).toInt()}")
        }
        for(r in runs.take(12))println("Diag Bau S${r.system} ${if(r.open)"offen" else "aus"}: ${r.build}")
    }
    /**
     * What each module adds to the points of a whole fight, as a factor: 1 = nothing. The same dealt hands are played with
     * and without it next to three plain modules, once without a mistake and once with one. Growing modules carry what
     * they would have gathered on the way.
     */
    private fun moduleWorth(d:ModuleDef,system:Int,minds:List<Mind>):Double {
        val plain=listOf(Owned(1,"kanban"),Owned(2,"glossar"),Owned(3,"volumenlizenz"))
        val grown=when(d.key) { "kaizen"->8;"lessonslearned"->3;"wissensdatenbank"->8;"ausbilderin"->1;"velocity","retrospektive"->2;else->0 }*system
        val m=Owned(9,d.key,counter=if(d.key=="kaizen")0 else grown,bonus=if(d.key=="kaizen")Format.entries.associateWith { grown/2 } else emptyMap())
        val ratios=ArrayList<Double>()
        for((n,mind) in minds.withIndex())for(stop in listOf(0,2))for(slip in listOf(-1,1)) {
            val v=voyage(70+n,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L,"w").copy(system=system,stop=stop,modules=plain,funds=14,cards=14*(system-1),streak=2)
            val deal=v.enter(mind,40*DAY)
            fun total(modules:List<Owned>):Double {
                val f=deal.fight!!
                val swaps=f.swaps+modules.count { it.key=="loadbalancer" }
                val extra=modules.count { it.key=="ueberstunden" }
                val hand=if(modules.any { it.key=="homeoffice" })f.hand+f.draw.take(1) else f.hand
                var run=deal.copy(modules=modules,fight=f.copy(target=1e300,perfect=false,swaps=swaps,turns=f.turns+extra,turnsMax=f.turnsMax+extra,
                    hand=hand,draw=f.draw.drop(hand.size-f.hand.size)))
                while(true) {
                    val at=run.fight!!
                    val c=if(Rule.PROJECT in at.rules)at.hand.first() else at.hand.maxBy { run.printed(it,mind.byId.getValue(it.id),0).let { (e,x)->e.toDouble()*x } }
                    val q=mind.byId.getValue(c.id)
                    if(c.format==Format.RUSH)run=run.copy(fight=at.copy(active=c.uid)).showered(RUSH_PAR).let { it.copy(fight=it.fight!!.copy(active=-1)) }
                    val points=if(at.played.size==slip)0 else 100
                    val chance=mind.forecast(q,40*DAY).mix
                    if(at.turns==1)return run.ignite(run.fight!!,run.fight!!.hand.first { it.uid==c.uid },q,points,false,chance,0).after
                    run=run.play(c.uid).resolve(q,points,false,chance)
                }
            }
            ratios+=total(plain+m)/total(plain)
        }
        return ratios.average()
    }
    @Test fun moduleDiagnostics() {
        if(System.getenv("MODULE_DIAG")==null)return
        val minds=List(8) { n->
            val r=Random(n)
            var mind=Mind(bank,emptyList(),showers=showers)
            for((i,x) in bank.shuffled(r).take(140).withIndex())mind=mind.after(mind.record(x,Grade(if(r.nextDouble()<.8)100 else 0),20000,!x.choice,false,"Quiz",5*DAY+i*DAY/4))
            mind
        }
        for(d in catalog.sortedWith(compareBy({ it.rarity },{ it.family },{ it.key })))
            println("Balance Modul ${d.rarity.title} ${d.family.title} ${d.key}: "+listOf(1,3,6,10).joinToString(" · ") { "%.2f".format(moduleWorth(d,it,minds)) })
    }
    @Test fun balanceRewardsKnowledgeAndKeepsTheEndlessFlightOpen() {
        val n=40
        val weak=report("60 %",List(n){ simulate(it,Tour.ENDLESS,.60) })
        val good=report("80 %",List(n){ simulate(1000+it,Tour.ENDLESS,.80) })
        val top=report("95 %",List(n){ simulate(1000+it,Tour.ENDLESS,.95) })
        // A newcomer without any practice must not lose the very first landing to a single mistake.
        val fresh=report("80 % · neu",List(n){ simulate(4000+it,Tour.ENDLESS,.80,cap=1,practice=0) })
        val freshWeak=report("60 % · neu",List(n){ simulate(4000+it,Tour.ENDLESS,.60,cap=1,practice=0) })
        check(fresh.firstWon>=.9 && freshWeak.firstWon>=.6) { "Die erste Landung ist für Neue zu schwer" }
        // Knowledge decides how far a flight goes.
        check(weak.mean<good.mean && good.mean<top.mean)
        check(weak.mean in 2.5..7.0 && good.mean in 5.0..12.0 && top.mean>=8.0 && top.p90>=12)
        check(weak.board8<good.board8 && good.board8<=top.board8 && top.board8 in .3..0.95)
        // Even this simple policy rarely flies on and on: depth comes from knowledge and a good build.
        check(top.open<=.25)
    }
    /**
     * Replay value: flights of equally strong players differ in sky, rivals and build. The simulated player always
     * follows the same fixed module ranking, so the measured variety is a lower bound for real players.
     */
    @Test fun flightsDifferInSkyRivalsAndBuild() {
        val n=30
        val runs=List(n){ simulate(3000+it,Tour.ENDLESS,.9,pilot=Pilot.entries[it%Pilot.entries.size]) }
        val builds=runs.map { it.modules }.filter { it.size>=2 }
        var sum=0.0; var pairs=0
        for(i in builds.indices)for(j in i+1 until builds.size) {
            sum+=(builds[i] intersect builds[j]).size.toDouble()/(builds[i] union builds[j]).size; pairs++
        }
        val overlap=sum/pairs
        val used=runs.flatMap { it.modules }.toSet()
        val offered=runs.flatMap { it.offered }.toSet()
        val identical=builds.groupingBy { it }.eachCount().values.max()
        // Rivals of the first seven systems (without the examination board) and the skies of the first twelve.
        val seeds=3000 until 3000+n
        val openings=seeds.map { seed->val v=voyage(seed,Pilot.LUNA,Tour.ENDLESS,emptySet(),0L,"r"); (1..7).filter { it%EXAM_EVERY!=0 }.map { v.rivalAt(it) } }
        val firstRival=openings.map { it.first() }.toSet().size
        var rivalShare=0.0; var rivalPairs=0
        for(i in openings.indices)for(j in i+1 until openings.size){ rivalShare+=(openings[i].toSet() intersect openings[j].toSet()).size/openings[i].size.toDouble(); rivalPairs++ }
        val skies=seeds.flatMap { seed->(1..12).map { s->starSystem(seed,s).let { k->k.center to k.bodies.map { b->b.kind to b.subject } } } }
        val distinctSkies=skies.toSet().size
        val centres=seeds.map { seed->(1..12).map { starSystem(seed,it).center }.toSet().size }.average()
        val mains=runs.groupingBy { it.main }.eachCount()
        println("Wiederspielwert: Bau-Überschneidung Ø ${"%.0f".format(overlap*100)} % (Jaccard) · ${used.size} von ${catalog.size} Modulen in Endbauten"+
            " · ${offered.size} von ${catalog.size} im Laden gesehen · gleiche Endbauten höchstens $identical×")
        println("Wiederspielwert: ${distinctSkies} verschiedene von ${skies.size} Himmeln · Ø ${"%.1f".format(centres)} Zentrumsarten in zwölf Systemen"+
            " · erster Rivale ${firstRival} verschiedene · gemeinsame Rivalen zweier Flüge Ø ${"%.0f".format(rivalShare/rivalPairs*100)} %"+
            " · Hauptformate ${mains.entries.joinToString { it.key.name+" "+it.value }}")
        check(overlap<.5){"Bauten zu ähnlich: $overlap"}
        check(identical<=2){"gleiche Endbauten: $identical"}
        check(used.size>=catalog.size/3 && offered.size>=catalog.size*9/10){"${used.size} / ${offered.size}"}
        // Only the small gentle starter systems repeat now and then.
        check(distinctSkies>=skies.size*98/100){"$distinctSkies"}
        check(centres>=2.0 && firstRival>=5 && rivalShare/rivalPairs<.5)
    }
    /** The endless flight stays winnable in theory: a build that grows with the run keeps up with the targets. */
    @Test fun aGrowingBuildKeepsUpWithTheTargetsForever() {
        val free=q(Kind.TEXT)
        for(system in listOf(12,24,48,96)) {
            val cards=system*12
            val modules=owned("paragrafenreiter","adakern","bigdata","pruefungsamt","kaizen").map {
                if(it.key=="kaizen")it.copy(bonus=mapOf(Format.FREE to cards/3)) else it
            }
            val v=fresh().copy(system=system,cards=cards,stars=mapOf(Format.FREE to system),modules=modules,streak=system)
            val target=v.target(system,2)
            val f=Fight(Stop.SUN,target,4,4,3,listOf(card(free,Format.FREE)),emptyList())
            val gain=v.ignite(f,f.hand.first(),free,100,false,-1.0,0).gain
            check(gain*3>=target){"System $system: Schub ${gain.toLong()} gegen Ziel ${target.toLong()}"}
        }
    }
}
