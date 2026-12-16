package de.tomczyk.lunaut

import kotlin.math.*

data class Orbit(val x:Float,val y:Float,val radius:Float,val angle:Float)

/** Normalized ellipses, spaced by a deterministic farthest-point search.
 * A common small idle rotation keeps the relative angles and separation intact. */
fun orbits(n:Int,seed:Int):List<Orbit> {
    require(n in 0..13)
    val phase=((seed*1664525+1013904223) ushr 16)*2*PI/65536
    val paths=ArrayList<Orbit>(n)
    for(i in 0 until n) {
        val r=when {n==1->.347;n<=6->.258+.155*i/(n-1);else->.226+.192*i/(n-1)}
        var best=-1.0
        var theta=phase
        for(k in 0 until 96) {
            val a=phase+PI*2*k/96+i*2.39996323
            val x=r*cos(a)
            val y=r*sin(a)
            val score=paths.minOfOrNull { (it.x-x)*(it.x-x)+(it.y-y)*(it.y-y) } ?: 1.0
            if(score>best) { best=score; theta=a }
        }
        paths+=Orbit((r*cos(theta)).toFloat(),(r*sin(theta)).toFloat(),r.toFloat(),theta.toFloat())
    }
    return paths
}
