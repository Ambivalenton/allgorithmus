package de.ambivalenton.allgorithmus

import org.junit.Test
import kotlin.math.abs

/** The drop in the dock is fast, moves without a pause and behaves like a liquid at every frame rate. */
class DockTest {
    private class Frame(val time:Float,val place:Float,val lead:Float,val squash:Float,val bulge:Float)
    private fun run(to:Float,rate:Int,aim:(Float)->Float={ to }):List<Frame> {
        val b=DockBody(0f)
        val frames=ArrayList<Frame>()
        var t=0f
        while(!b.rests(aim(t)) && t<3f) { t+=1f/rate;b.step(1f/rate,aim(t),false);frames+=Frame(t,b.place,b.lead,b.squash,b.bulge) }
        return frames
    }

    @Test fun arrivesQuicklyAndSwingsBack() {
        for((to,limit) in listOf(1f to .24f,2f to .36f)) {
            val f=run(to,120)
            val there=f.first { abs(it.place-to)<.1f }.time
            check(there<limit) { "Sprung $to dauert $there s" }
            check(f.last().time<1.6f) { "Ruhe erst nach ${f.last().time} s" }
            check(f.maxOf { it.place } in to+.01f..to+.12f) { "Überschwingen ${f.maxOf { it.place }-to}" }
            check(f.maxOf { it.lead }>.25f && f.minOf { it.squash }< -.05f && f.maxOf { it.squash }>.02f)
            check(f.maxOf { it.bulge }>.6f && f.minOf { it.bulge }< -.03f)
        }
    }

    @Test fun looksTheSameAt60And120Frames() {
        val slow=run(2f,60)
        val fast=run(2f,120)
        for(i in 0 until 30)check(abs(slow[i].place-fast[2*i+1].place)<.01f) { "Bild $i" }
    }

    /** The old drop lost its speed with every new target of the moving pages and crept behind them. */
    @Test fun keepsUpWithMovingPages() {
        val f=run(1f,120) { t->(t/.3f).coerceAtMost(1f) }
        for(frame in f)check(abs(frame.place-(frame.time/.3f).coerceAtMost(1f))<.3f) { "${frame.time}: ${frame.place}" }
    }
}
