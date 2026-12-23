package de.ambivalenton.allgorithmus

import kotlin.math.*
import kotlin.random.Random

/**
 * Every system of a flight is a small planetary system, generated from the run seed: one to three stars, rarely a
 * black hole or an unstable supergiant, three to five bodies on Kepler ellipses, moons, rings and sometimes an
 * asteroid belt. The bodies are the landing sites of the system, the centre holds the rival.
 */
enum class Center(val title:String,val text:String) {
    SINGLE("Einzelstern","Eine Sonne, in der ein Allgorithmus schläft."),
    BINARY("Doppelstern","Zwei Sonnen umkreisen ihren gemeinsamen Schwerpunkt. Du wählst, wen du weckst."),
    TRINARY("Dreifachstern","Ein enges Sonnenpaar und eine ferne Begleiterin. Eine davon weckst du."),
    HOLE("Schwarzes Loch","Eine Sonne, die in ihr eigenes Schweigen gestürzt ist: keine Antwortoptionen. Wer sie weckt, wählt ein legendäres Modul."),
    NOVA("Instabiler Überriese","Kurz vor der Supernova: Multiplikator ×2, aber die Uhr läuft doppelt so schnell.")
}

/** Spectral classes from cool to hot. Hotter stars raise the target of their rival and pay more sparks. */
enum class StarClass(val title:String,val letter:String,val tone:Long,val size:Float,val factor:Double,val bonus:Int) {
    RED("Roter Zwerg","M",0xffff8466,.62f,.85,0),
    ORANGE("Oranger Zwerg","K",0xffffb05e,.76f,.95,0),
    YELLOW("Gelber Zwerg","G",0xffffdc86,.88f,1.0,1),
    WHITE("Weißer Stern","A",0xfff3f0ff,1f,1.1,2),
    BLUE("Blauer Riese","B",0xff9cc6ff,1.2f,1.25,3),
    SUPERGIANT("Roter Überriese","M",0xffff6b4f,1.5f,1.2,3);
    /** What the class changes, for example "Ziel ×1,25 · +3 Funken". */
    val text get()=listOfNotNull(
        if(factor!=1.0)"Ziel ×"+factorText(factor) else null,
        if(bonus>0)"+$bonus Funken" else null
    ).joinToString(" · ").ifEmpty { "Ziel ×1" }
}

/**
 * A landing site of one [subject]: its colour, its tasks. [orbit] is the semi-major axis as a share of the
 * drawing radius, [eccentricity] and [inclination] stay planet-like except for dwarf planets. [moons] offer their
 * services after a fight here, [moonCount] is the number drawn around the body.
 */
data class Body(val index:Int,val kind:Stop,val subject:Subject,val name:String,val orbit:Float,val eccentricity:Float,
                val periapsis:Float,val inclination:Float,val phase:Float,val moons:List<Moon>,val moonCount:Int,
                val rings:Boolean,val size:Float,val signal:Signal,val gloss:String="") {
    /** Kepler's third law: the period grows with the semi-major axis to the power of 1.5. */
    val period get()=ORBIT_SECONDS*orbit.pow(1.5f)
    /** The seed of its ground, so a body looks the same from the map, from its orbit and when landed on. */
    val grain get()=name.hashCode() and 0x3fff
}

/** [tongue] names the system and its bodies; [script] picks the glyphs when the tongue is drawn. */
data class StarSystem(val system:Int,val center:Center,val stars:List<StarClass>,val bodies:List<Body>,val belt:Float,
                      val tongue:Tongue=Tongue.LATIN,val title:Name=Name(""),val script:Int=0) {
    /** The outermost point any orbit reaches, for scaling the drawing. */
    val extent get()=max(bodies.maxOf { it.orbit*(1+it.eccentricity) },if(center==Center.TRINARY)FAR_STAR else 0f)
}

/** A point of the system as seen by the viewer: x to the right, y downwards, depth towards the viewer, in orbit units. */
data class Spot(val x:Float,val y:Float,val depth:Float)

/** Seconds per revolution at orbit 1: the innermost planets need about fifty seconds, the outer ones minutes. */
const val ORBIT_SECONDS=320f
/** Sine of the viewing elevation: the orbital plane is seen from about 33 degrees above. */
const val VIEW=.54f
private val VIEW_COS=sqrt(1-VIEW*VIEW)
/** Orbit of the far companion in a triple system. */
const val FAR_STAR=1f
private const val TAU=(2*PI).toFloat()

fun project(x:Float,y:Float,z:Float=0f)=Spot(x,y*VIEW-z*VIEW_COS,y*VIEW_COS+z*VIEW)

/** Solves Kepler's equation E − e·sin E = M with Newton's method. */
fun kepler(mean:Float,e:Float):Float {
    val m=((mean%TAU)+TAU)%TAU
    var anomaly=if(e<.8f)m else PI.toFloat()
    repeat(6) { anomaly-=(anomaly-e*sin(anomaly)-m)/(1-e*cos(anomaly)) }
    return anomaly
}

/** The point of the orbit at eccentric anomaly [anomaly], with the barycentre in a focus. */
fun Body.point(anomaly:Float):Spot {
    val px=orbit*(cos(anomaly)-eccentricity)
    val py=orbit*sqrt(1-eccentricity*eccentricity)*sin(anomaly)
    val c=cos(periapsis)
    val s=sin(periapsis)
    val x=px*c-py*s
    val y=px*s+py*c
    return project(x,y*cos(inclination),y*sin(inclination))
}
/** Where the body is after [time] seconds. */
fun Body.at(time:Float)=point(kepler(phase+TAU*time/period,eccentricity))
/** Distance from the barycentre in orbit units: smallest at periapsis, largest at apoapsis. */
fun Body.distance(time:Float)=orbit*(1-eccentricity*cos(kepler(phase+TAU*time/period,eccentricity)))

/** The stars of the centre: an inner pair around the barycentre, in a triple system also a far companion. */
fun StarSystem.starSpots(time:Float):List<Spot> {
    if(stars.size<2)return listOf(Spot(0f,0f,0f))
    val a=stars[0].size
    val b=stars[1].size
    val separation=.12f
    val theta=TAU*time/40f
    // The heavier star moves on the smaller circle around the barycentre.
    val near=separation*b/(a+b)
    val far=separation*a/(a+b)
    val spots=mutableListOf(project(cos(theta)*near,sin(theta)*near),project(-cos(theta)*far,-sin(theta)*far))
    if(stars.size>2) {
        val outer=TAU*time/(ORBIT_SECONDS*1.6f)+1.1f
        spots+=project(cos(outer)*FAR_STAR,sin(outer)*FAR_STAR)
    }
    return spots
}

private val systems=object:LinkedHashMap<Long,StarSystem>(16,.75f,true) {
    override fun removeEldestEntry(eldest:MutableMap.MutableEntry<Long,StarSystem>?)=size>24
}

/** System [system] of the run with seed [seed]: always the same for the same pair. */
fun starSystem(seed:Int,system:Int):StarSystem {
    val key=(seed.toLong() shl 32) or (system.toLong() and 0xffffffffL)
    synchronized(systems) { systems[key]?.let { return it } }
    val made=generate(seed,system)
    synchronized(systems) { systems[key]=made }
    return made
}

private fun generate(seed:Int,system:Int):StarSystem {
    val r=Random(seed*1_000_033L+system*7_919L+5)
    val exam=system%EXAM_EVERY==0
    val roll=r.nextDouble()
    // The examination board always waits at a single star. Special centres stay rare and appear later.
    val center=when {
        exam->Center.SINGLE
        system>=6 && roll<.07->Center.HOLE
        system>=7 && roll<.12->Center.NOVA
        system>=5 && roll<.22->Center.TRINARY
        system>=3 && roll<.44->Center.BINARY
        else->Center.SINGLE
    }
    fun star():StarClass {
        val weights=when {
            system<=3->doubleArrayOf(.3,.3,.3,.1,0.0)
            system<=7->doubleArrayOf(.24,.24,.26,.16,.1)
            else->doubleArrayOf(.18,.2,.24,.2,.18)
        }
        var x=r.nextDouble()*weights.sum()
        for(i in weights.indices) { x-=weights[i]; if(x<0)return StarClass.entries[i] }
        return StarClass.YELLOW
    }
    val stars=when(center) {
        Center.SINGLE->listOf(star())
        Center.BINARY->List(2){ star() }.sortedByDescending { it.size }
        Center.TRINARY->List(3){ star() }.let { s->s.take(2).sortedByDescending { it.size }+s[2] }
        Center.HOLE->emptyList()
        Center.NOVA->listOf(StarClass.SUPERGIANT)
    }
    val count=when {
        // Every body has to get its colours back before the star, so a system stays a short trip.
        system<=2->3
        else->3+r.nextInt(3)
    }.let { if(center!=Center.SINGLE)min(it,4) else it }
    // Close pairs, accretion disks and swollen giants need room before the first stable orbit.
    val inner=when(center) { Center.SINGLE->.27f; Center.BINARY,Center.TRINARY->.34f; Center.HOLE->.36f; Center.NOVA->.4f }
    val outer=if(center==Center.TRINARY).8f else .93f
    val step=(outer/inner).pow(1f/(count-1))
    val orbits=List(count) { k->inner*step.pow(k)*(if(k==0 || k==count-1)1f else 1f+(r.nextFloat()-.5f)*.1f) }
    val kinds=MutableList(count) { k->
        val p=k/(count-1f)
        val x=r.nextDouble()
        when {
            p<.34f->if(x<.86)Stop.SMALL else Stop.DWARF
            p<.7f->if(x<.48)Stop.BIG else if(x<.66)Stop.ICE else Stop.SMALL
            else->if(x<.45)Stop.ICE else if(x<.75)Stop.BIG else Stop.DWARF
        }
    }
    // Every system offers an easy landing, and from three bodies on also a giant.
    if(kinds.none { it==Stop.SMALL })kinds[0]=Stop.SMALL
    if(count>=3 && kinds.none { it==Stop.BIG || it==Stop.ICE })kinds[kinds.lastIndex]=Stop.BIG
    // The first systems stay gentle: at most one gas giant.
    if(system<=2)while(kinds.count { it==Stop.BIG }>1)kinds[kinds.lastIndexOf(Stop.BIG)]=Stop.ICE
    val frost=kinds.indexOfFirst { it==Stop.BIG || it==Stop.ICE }
    val belt=if(frost>=1 && r.nextDouble()<.55)sqrt(orbits[frost-1]*orbits[frost]) else 0f
    // Every body of a system belongs to another subject; the first systems keep to the first training year.
    val subjects=(if(system<=2)Subject.gentle else Subject.entries).shuffled(r)
    val naming=nameSystem(seed,system,List(count) { k->subjects[k%subjects.size] })
    // Neighbouring planets never cross: each eccentricity stays below the relative gap to its neighbours.
    // Dwarf planets may cross, as Pluto crosses Neptune, but in a triple system they stay inside the far star.
    val gaps=List(count) { k->
        val lower=if(k>0)(orbits[k]-orbits[k-1])/(orbits[k]+orbits[k-1]) else 1f
        val upper=if(k<count-1)(orbits[k+1]-orbits[k])/(orbits[k+1]+orbits[k]) else 1f
        min(lower,upper)
    }
    val bodies=List(count) { k->
        val kind=kinds[k]
        val moonCount=when(kind) {
            Stop.SMALL->listOf(0,0,1,1,2).random(r)
            Stop.ICE->1+r.nextInt(3)
            Stop.BIG->2+r.nextInt(3)
            else->if(r.nextDouble()<.35)1 else 0
        }
        val dwarf=kind==Stop.DWARF
        Body(k,kind,subjects[k%subjects.size],naming.bodies[k].text,orbits[k],
            eccentricity=(if(dwarf).18f+r.nextFloat()*.16f else (.02f+r.nextFloat()*.14f).coerceAtMost(gaps[k]*.8f))
                .coerceAtMost(if(center==Center.TRINARY)FAR_STAR*.9f/orbits[k]-1f else 1f).coerceAtLeast(0f),
            periapsis=r.nextFloat()*TAU,
            inclination=(if(dwarf).14f+r.nextFloat()*.14f else r.nextFloat()*.05f)*(if(r.nextBoolean())1 else -1),
            phase=r.nextFloat()*TAU,
            moons=Moon.entries.shuffled(r).filter { it!=Moon.ECHO }.take(min(3,moonCount)),moonCount=moonCount,
            rings=when(kind) { Stop.BIG->r.nextDouble()<.55; Stop.ICE->r.nextDouble()<.3; else->false },
            size=when(kind) { Stop.DWARF->.36f+r.nextFloat()*.06f; Stop.SMALL->.52f+r.nextFloat()*.16f; Stop.ICE->.8f+r.nextFloat()*.1f; else->1f+r.nextFloat()*.2f },
            signal=Signal.entries[r.nextInt(Signal.entries.size)],gloss=naming.bodies[k].gloss)
    }
    return StarSystem(system,center,stars,bodies,belt,naming.tongue,naming.title,naming.script)
}
