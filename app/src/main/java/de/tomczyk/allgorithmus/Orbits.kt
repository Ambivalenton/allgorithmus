package de.tomczyk.allgorithmus

import kotlin.math.*
import kotlin.random.Random

/** Coordinates are fractions of the shorter edge, never of the viewport height. */
data class Orbit(val radius:Float,val ratio:Float,val tilt:Float,val angle:Float,val drift:Float) {
    private val ct=cos(tilt)
    private val st=sin(tilt)
    fun xAt(t:Float)=radius*(ct*cos(t)-st*ratio*sin(t))
    fun yAt(t:Float)=radius*(st*cos(t)+ct*ratio*sin(t))
    val x=xAt(angle)
    val y=yAt(angle)
    // A shared revolution preserves separation. Individual periodic drift adds variation.
    fun current(phase:Float)=angle+phase*6.283185f+drift*(sin(phase*6.283185f+tilt)-sin(tilt))
}

fun orbits(n:Int,seed:Int):List<Orbit> {
    require(n in 0..13)
    val rng=Random(seed xor 0x3aa42)
    val phase=rng.nextFloat()*6.283185f
    val paths=ArrayList<Orbit>(n)
    val samples=ArrayList<FloatArray>(n)
    fun sample(o:Orbit,t:Float)=FloatArray(24).also { xy->
        for(j in 0..11) {
            val u=t+o.current(j/12f)-o.angle
            xy[j*2]=o.xAt(u); xy[j*2+1]=o.yAt(u)
        }
    }
    for(i in 0 until n) {
        val r=when {n==1->.335f;n<=6->.245f+.156f*i/(n-1);else->.229f+.178f*i/(n-1)}
        val ratio=1f-rng.nextFloat()*(if(n<=6).088f else .045f)
        val tilt=phase+1.19998f*i+rng.nextFloat()*.38f
        val orbit=Orbit(r,ratio,tilt,0f,(if(n>6).018f else .068f)*(.23f/r).pow(.72f))
        var best=-1f
        var theta=phase
        // Distribute at comparable distances, considering motion at twelve points in the cycle.
        for(k in 0 until 96) {
            val a=phase+6.283185f*k/96f+i*2.39996323f
            val candidate=sample(orbit,a)
            var score=1f
            for(b in samples) {
                for(j in 0..11) {
                    val dx=candidate[2*j]-b[2*j]
                    val dy=candidate[2*j+1]-b[2*j+1]
                    score=min(score,dx*dx+dy*dy)
                }
                if(score<=best)break
            }
            if(score>best) { best=score; theta=a }
        }
        paths+=orbit.copy(angle=theta)
        samples+=sample(orbit,theta)
    }
    return paths
}
