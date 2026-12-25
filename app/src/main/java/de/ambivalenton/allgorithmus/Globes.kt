package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import android.graphics.Paint as Brushwork
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import java.util.concurrent.Executors

/*
 * Ground for the worlds. Every body gets a map of its own, computed once from its seed: deserts with craters and polar
 * caps, seas with coasts under clouds, crusts with glowing cracks, ice with rifts, dwarfs with pale plains, one with a heart, and
 * the boiling plasma of the suns. The map is then wrapped around a real sphere, so the ground turns with the body and
 * gets narrow towards the edge. The colours of a map are all relatives of the subject's colour.
 */

private const val TAU=(2*PI).toFloat()

/** The relatives of a colour, 0 the colour itself: lighter and darker, a little to the left and right on the wheel. */
internal fun family(tone:Color):List<Color> {
    val hsv=FloatArray(3)
    android.graphics.Color.colorToHSV(tone.toArgb(),hsv)
    // Orange stops at gold: a step further it would already look green.
    fun hue(turn:Float)=if(hsv[0] in 15f..46f && turn>0)min(hsv[0]+turn,max(hsv[0],44f)) else hsv[0]+turn
    fun kin(turn:Float,s:Float,v:Float)=Color.hsv(hue(turn).mod(360f),(max(hsv[1],.45f)*s).coerceIn(0f,1f),v)
    return listOf(tone,kin(15f,1.0f,1f),kin(-9f,1.35f,.88f),kin(-7f,1.4f,.48f),kin(6f,.42f,1f),kin(23f,1.15f,.95f),kin(-22f,1.25f,.68f))
}

/** Smooth noise in space, −1 to 1, always the same for the same [seed]. */
private class Noise(seed:Int) {
    private val p=IntArray(512).also { a->
        val s=(0..255).shuffled(Random(seed))
        for(i in a.indices)a[i]=s[i and 255]
    }
    private fun grad(h:Int,x:Float,y:Float,z:Float):Float {
        val g=h and 15
        val u=if(g<8)x else y
        val v=if(g<4)y else if(g==12 || g==14)x else z
        return (if(g and 1==0)u else -u)+(if(g and 2==0)v else -v)
    }
    fun at(x:Float,y:Float,z:Float):Float {
        val fx=floor(x);val fy=floor(y);val fz=floor(z)
        val xi=fx.toInt() and 255;val yi=fy.toInt() and 255;val zi=fz.toInt() and 255
        val a=x-fx;val b=y-fy;val c=z-fz
        val u=a*a*a*(a*(a*6-15)+10);val v=b*b*b*(b*(b*6-15)+10);val w=c*c*c*(c*(c*6-15)+10)
        val aa=p[p[xi]+yi];val ab=p[p[xi]+yi+1];val ba=p[p[xi+1]+yi];val bb=p[p[xi+1]+yi+1]
        fun mix(k:Float,l:Float,r:Float)=l+k*(r-l)
        return mix(w,mix(v,mix(u,grad(p[aa+zi],a,b,c),grad(p[ba+zi],a-1,b,c)),mix(u,grad(p[ab+zi],a,b-1,c),grad(p[bb+zi],a-1,b-1,c))),
            mix(v,mix(u,grad(p[aa+zi+1],a,b,c-1),grad(p[ba+zi+1],a-1,b,c-1)),mix(u,grad(p[ab+zi+1],a,b-1,c-1),grad(p[bb+zi+1],a-1,b-1,c-1))))
    }
    fun cloud(x:Float,y:Float,z:Float,octaves:Int):Float {
        var s=0f;var k=.5f;var f=1f
        repeat(octaves) { s+=k*at(x*f,y*f,z*f);k*=.5f;f*=2.03f }
        return s*1.6f
    }
    /** Sharp crests: 1 on the ridge, falling to both sides. */
    fun ridge(x:Float,y:Float,z:Float,octaves:Int):Float {
        var s=0f;var k=.5f;var f=1f;var sum=0f
        repeat(octaves) { val n=1f-abs(at(x*f,y*f,z*f))*1.9f;s+=k*max(0f,n);sum+=k;k*=.5f;f*=2.1f }
        return s/sum
    }
    /** Cells such as boiling plasma has: 0 in the middle of one, about 1 on the lanes between them. */
    fun cells(x:Float,y:Float,z:Float):Float {
        val xi=floor(x).toInt();val yi=floor(y).toInt();val zi=floor(z).toInt()
        var near=9f;var next=9f
        for(i in -1..1)for(j in -1..1)for(k in -1..1) {
            val h=p[p[p[(xi+i) and 255]+((yi+j) and 255)]+((zi+k) and 255)]
            val dx=xi+i+(h and 15)/15f-x;val dy=yi+j+(h shr 4)/15f-y;val dz=zi+k+((h*7) and 15)/15f-z
            val d=dx*dx+dy*dy+dz*dz
            if(d<near){ next=near;near=d } else if(d<next)next=d
        }
        return 1f-min(1f,(sqrt(next)-sqrt(near))*2.2f)
    }
}

private fun soft(x:Float,a:Float,b:Float):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*(3-2*k) }

/** What a map shows. EMBER is what glows through the crust of a sleeping sun, ARCH one white
 * prominence, GALAXY the spiral of the story seen from above. */
internal enum class Ground { DESERT, SEAS, CRUST, ICE, HEART, BANDS, FIRE, HALO, DWARF, EMBER, ARCH, GALAXY }
/** Only in the subject the player answers best does a dwarf planet carry a heart. */
internal fun groundOf(kind:Stop,tone:Color,seed:Int)=when(kind) {
    Stop.SMALL->Ground.entries[seed.mod(3)]
    Stop.ICE->Ground.ICE
    Stop.DWARF->if(Eggs.signs.favourite?.color==tone)Ground.HEART else Ground.DWARF
    Stop.BIG->Ground.BANDS
    Stop.SUN->Ground.FIRE
}

internal object Globes {
    /** Tests wait for the map, on a phone the frame never does. */
    @Volatile var bakeAtOnce=false
    private data class Key(val ground:Ground,val tone:Int,val seed:Int,val fine:Boolean,val coat:Coat)
    private val maps=object:LinkedHashMap<Key,Bitmap>(16,.75f,true) {
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<Key,Bitmap>?)=size>44
    }
    private val asked=HashSet<Key>()
    private val baker=Executors.newSingleThreadExecutor { Thread(it,"Globes").apply { isDaemon=true;priority=Thread.NORM_PRIORITY-1 } }
    /** Counts finished maps. Reading it while drawing brings the picture back once a map is there. */
    private val baked=mutableIntStateOf(0)

    /** The map of a world, or null while it is still being drawn in the background. */
    fun of(ground:Ground,tone:Color,seed:Int,fine:Boolean,coat:Coat=Coat.FRESH):Bitmap? {
        baked.intValue
        val key=Key(ground,tone.toArgb(),seed,fine,coat)
        synchronized(maps) {
            maps[key]?.let { return it }
            if(!bakeAtOnce) {
                if(asked.add(key))baker.execute {
                    make(key,tone)
                    synchronized(maps) { asked-=key }
                    androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { baked.intValue++ }
                }
                // The small map stands in for the large one.
                return if(fine)maps[key.copy(fine=false)] else null
            }
        }
        return make(key,tone)
    }
    /** Bakes a map once; the coats are washed out of the fresh one. */
    private fun make(key:Key,tone:Color):Bitmap {
        val plain=key.copy(coat=Coat.FRESH)
        val base=synchronized(maps) { maps[plain] } ?: bake(key.ground,tone,key.seed,if(key.fine)640 else 144).also { synchronized(maps) { maps[plain]=it } }
        return if(key.coat==Coat.FRESH)base else washed(base,key.coat).also { synchronized(maps) { maps[key]=it } }
    }
    private fun washed(from:Bitmap,coat:Coat):Bitmap {
        val px=IntArray(from.width*from.height)
        from.getPixels(px,0,from.width,0,0,from.width,from.height)
        for(i in px.indices) {
            val c=px[i];val r=(c shr 16) and 255;val g=(c shr 8) and 255;val b=c and 255
            val grey=.30f*r+.59f*g+.11f*b
            fun part(v:Int,more:Float)=((grey+(v-grey)*coat.saturation)*coat.gain+coat.lift+more).toInt().coerceIn(0,255)
            px[i]=(c and (255 shl 24)) or (part(r,0f) shl 16) or (part(g,coat.blue*.4f) shl 8) or part(b,coat.blue)
        }
        return Bitmap.createBitmap(px,from.width,from.height,Bitmap.Config.ARGB_8888)
    }
    /** Has the large map of a place ready before the rocket gets there. */
    fun warm(kind:Stop,tone:Color,seed:Int) { if(kind!=Stop.BIG)for(c in listOf(Coat.FRESH,Coat.ASH))of(groundOf(kind,tone,seed),tone,seed,true,c) }

    private class Crater(val x:Float,val y:Float,val z:Float,val size:Float)

    /** The corona of a sun as a square picture, the sun itself 1/[HALO] of it: streamers of uneven length that dissolve outwards. */
    private fun halo(seed:Int,w:Int):Bitmap {
        val noise=Noise(seed)
        val px=IntArray(w*w)
        for(j in 0 until w)for(i in 0 until w) {
            val x=(i+.5f)/w*2-1;val y=(j+.5f)/w*2-1
            val d=sqrt(x*x+y*y)*HALO
            if(d<.86f || d>=HALO)continue
            val a=kotlin.math.atan2(y,x);val ca=cos(a);val sa=sin(a)
            // Streamers follow the ray and bend a little with the distance.
            val bend=.16f*noise.at(ca*2f,sa*2f,d*1.6f)
            val cb=cos(a+bend);val sb=sin(a+bend)
            val broad=.5f+.5f*noise.cloud(cb*2.2f,sb*2.2f,d*.35f,2)
            val thin=noise.ridge(cb*5.5f,sb*5.5f,d*.55f+4f,3)
            val out=(d-1f).coerceAtLeast(0f)
            val reach=.16f+.46f*broad*broad
            val power=(exp(-out/reach)*(.30f+.95f*thin*thin)+.45f*exp(-out*9f))*(1f-soft(d,HALO*.70f,HALO))*soft(d,.86f,1f)
            val turn=(a/TAU+.10f*broad+1f).mod(1f)*spectrum.size
            val k=turn.toInt()%spectrum.size
            val c=lerp(lerp(spectrum[k],spectrum[(k+1)%spectrum.size],turn-turn.toInt()),Color.White,.42f*exp(-out*5f))
            px[j*w+i]=c.copy(alpha=power.coerceIn(0f,1f)).toArgb()
        }
        return Bitmap.createBitmap(px,w,w,Bitmap.Config.ARGB_8888)
    }

    /** Light in the cracks of a cooled crust, everything between them transparent. */
    private fun ember(seed:Int,w:Int):Bitmap {
        val h=w/2
        val noise=Noise(seed*31+77)
        val px=IntArray(w*h)
        for(j in 0 until h) {
            val lat=((.5f-(j+.5f)/h)*PI).toFloat();val y=sin(lat);val q=cos(lat)
            for(i in 0 until w) {
                val lon=((i+.5f)/w-.5f)*TAU;val x=q*sin(lon);val z=q*cos(lon)
                val bend=noise.cloud(x*1.6f,y*1.6f,z*1.6f,3)
                val vein=noise.ridge(x*1.7f+bend*.8f,y*1.7f-bend*.5f,z*1.7f+bend*.6f,3)
                val hot=soft(noise.cloud(x*1.3f+20f,y*1.3f,z*1.3f,2),-.25f,.45f)
                val power=(soft(vein,.74f,.94f)+.42f*soft(vein,.50f,.90f))*(.25f+.75f*hot)
                val turn=(bend*.62f+y*.30f+lon/TAU).mod(1f)*spectrum.size
                val k=turn.toInt()%spectrum.size
                val c=lerp(lerp(spectrum[k],spectrum[(k+1)%spectrum.size],turn-turn.toInt()),Color.White,.65f*soft(vein,.92f,1f)*hot)
                px[j*w+i]=c.copy(alpha=power.coerceIn(0f,1f)).toArgb()
            }
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888)
    }

    /** Threads of plasma that hang in an arch over the edge of a sun, white on nothing. The feet stand on the lower edge. */
    private fun arch(seed:Int,w:Int):Bitmap {
        val h=w*3/4
        val noise=Noise(seed*31+13)
        val px=IntArray(w*h)
        for(j in 0 until h)for(i in 0 until w) {
            val u=(i+.5f)/w*2-1;val v=1f-(j+.5f)/h
            val bend=.10f*noise.cloud(u*2.2f,v*2.2f,seed*3f,3)*(.4f+v)
            val x=u/.74f+bend;val y=v/.86f+bend*.6f
            val s=sqrt(x*x+y*y)
            val a=kotlin.math.atan2(y,x)
            // Closer together at the feet, loose at the top.
            val loose=.075f+.10f*sin(a.coerceIn(0f,PI.toFloat()))*(.6f+.4f*noise.at(a*2f,2f,seed+1f))
            val q=(s-.80f)/loose
            val band=exp(-q*q)
            val thread=soft(noise.ridge(s*7.5f+bend*4f,a*.55f,seed+5f,3),.42f,.98f)
            // Some of it rains back inside the arch.
            val rain=if(s<.80f).34f*soft(noise.ridge(u*6f+bend*5f,v*.9f,seed+9f,2),.72f,1f)*soft(s,.30f,.75f) else 0f
            val wisp=if(s>.80f).30f*thread*exp(-(s-.80f)*9f) else 0f
            val power=(band*(.22f+1.05f*thread)+rain+wisp)*soft(1f-abs(u),0f,.12f)*soft(1f-v,0f,.10f)
            px[j*w+i]=Color.White.copy(alpha=power.coerceIn(0f,1f)).toArgb()
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888)
    }

    /**
     * A spiral galaxy from above: a warm core, two strong arms and two faint ones that fray, dark lanes of dust on their
     * inner side, glowing clouds where stars are born, and thousands of small stars.
     */
    private fun galaxy(seed:Int,w:Int):Bitmap {
        val noise=Noise(seed*31+5)
        val red=FloatArray(w*w);val green=FloatArray(w*w);val blue=FloatArray(w*w)
        fun wound(a:Float,d:Float)=a-3.1f*kotlin.math.ln(d+.09f)
        fun tint(a:Float,d:Float):Color { val turn=((a/TAU)*2f+d*1.9f+2f).mod(1f)*spectrum.size;val k=turn.toInt()%spectrum.size;return lerp(spectrum[k],spectrum[(k+1)%spectrum.size],turn-turn.toInt()) }
        for(j in 0 until w)for(i in 0 until w) {
            val x=(i+.5f)/w*2-1;val y=(j+.5f)/w*2-1
            val d=sqrt(x*x+y*y)
            if(d>=1f)continue
            val warp=noise.cloud(x*2.6f,y*2.6f,3f,4)
            val a=kotlin.math.atan2(y,x)
            val u=wound(a,d)+warp*.85f
            val arm=.5f+.5f*cos(2*u);val side=.5f+.5f*cos(2*u+PI.toFloat())
            val lane=soft(.5f+.5f*cos(2*u+1.15f),.62f,1f)*soft(noise.ridge(x*5f+warp,y*5f,9f,3),.35f,.85f)
            val gas=soft(noise.cloud(x*5.5f+warp*2f,y*5.5f,1f,4),-.35f,.55f)
            val edge=1f-soft(d,.62f,1f)
            val shine=(arm*arm*(.25f+1.05f*gas)+.34f*side*side*side*gas+.07f)*edge*(1.05f-.55f*d)*soft(d,.02f,.22f)
            val core=exp(-d*d*42f)*1.25f+exp(-d*7.5f)*.75f
            val knot=soft(noise.at(x*13f,y*13f,4f),.42f,.75f)*arm*arm*edge*.55f
            val c=lerp(tint(a,d),Color.White,.14f+.30f*gas*arm)
            val cut=1f-.78f*lane*soft(d,.05f,.2f)
            val n=j*w+i
            red[n]=(c.red*shine+knot+core)*cut;green[n]=(c.green*shine+.30f*knot+core*.86f)*cut;blue[n]=(c.blue*shine+.55f*knot+core*.62f)*cut
        }
        val rnd=Random(seed*17+5)
        repeat(w*7) {
            val d=rnd.nextFloat().let { kotlin.math.sqrt(it) }*.93f
            val a=rnd.nextInt(2)*PI.toFloat()+3.1f*kotlin.math.ln(d+.09f)+(rnd.nextFloat()+rnd.nextFloat()-1f)*1.3f
            val i=((cos(a)*d+1)/2*w).toInt().coerceIn(1,w-2);val j=((sin(a)*d+1)/2*w).toInt().coerceIn(1,w-2)
            val c=lerp(tint(a,d),Color.White,.55f);val on=rnd.nextFloat().let { it*it*it }*1.1f+.10f
            fun put(n:Int,k:Float) { red[n]+=c.red*k;green[n]+=c.green*k;blue[n]+=c.blue*k }
            put(j*w+i,on)
            if(on>.7f)for(n in intArrayOf(j*w+i-1,j*w+i+1,j*w+i-w,j*w+i+w))put(n,on*.35f)
        }
        // How bright it is becomes how solid it is, so the sky shows through.
        val px=IntArray(w*w) { n->
            val top=max(red[n],max(green[n],blue[n]))
            if(top<=.004f)0 else Color(min(1f,red[n]/top),min(1f,green[n]/top),min(1f,blue[n]/top),1f-exp(-1.75f*top)).toArgb()
        }
        return Bitmap.createBitmap(px,w,w,Bitmap.Config.ARGB_8888)
    }

    internal fun bake(ground:Ground,tone:Color,seed:Int,w:Int):Bitmap {
        if(ground==Ground.HALO)return halo(seed,if(w>300)420 else 150)
        if(ground==Ground.EMBER)return ember(seed,w)
        if(ground==Ground.ARCH)return arch(seed,if(w>300)240 else 90)
        if(ground==Ground.GALAXY)return galaxy(seed,if(w>300)600 else 160)
        val h=w/2
        val noise=Noise(seed*31+ground.ordinal)
        val rnd=Random(seed*17+5)
        val kin=family(tone)
        val craters=List(when(ground) { Ground.DESERT->34;Ground.CRUST->9;Ground.HEART,Ground.DWARF->22;else->0 }) {
            val z=rnd.nextFloat()*1.8f-.9f;val a=rnd.nextFloat()*TAU;val q=sqrt(1-z*z)
            Crater(q*sin(a),z,q*cos(a),.05f+rnd.nextFloat().let { it*it*it }*(if(ground==Ground.DESERT).26f else .15f))
        }
        val relief=FloatArray(w*h)
        val hue=IntArray(w*h)
        // From the valleys to the peaks.
        val steps=listOf(kin[3],kin[6],kin[2],kin[0],kin[5],kin[1],kin[4])
        fun ramp(x:Float):Color { val at=x.coerceIn(0f,.9999f)*(steps.size-1);val i=at.toInt();return lerp(steps[i],steps[i+1],at-i) }
        for(j in 0 until h) {
            val lat=((.5f-(j+.5f)/h)*PI).toFloat()
            val y=sin(lat);val q=cos(lat)
            for(i in 0 until w) {
                val lon=((i+.5f)/w-.5f)*TAU
                val x=q*sin(lon);val z=q*cos(lon)
                var up:Float
                val c:Color
                when(ground) {
                    Ground.DESERT,Ground.CRUST,Ground.HEART,Ground.DWARF->{
                        val bend=noise.cloud(x*1.3f+7f,y*1.3f,z*1.3f,2)*.7f
                        up=noise.cloud(x*1.7f+bend,y*1.7f-bend,z*1.7f+bend,5)*.62f
                        var bowl=0f
                        for(k in craters) {
                            val dot=x*k.x+y*k.y+z*k.z
                            if(dot<.9f)continue
                            val d=acos(min(1f,dot))/k.size*(1f+.10f*noise.at(x*9f,y*9f,z*9f))
                            if(d<1.7f) {
                                // A flat floor, a steep wall, a raised rim that runs out.
                                bowl+=if(d<1f)-.34f+.60f*soft(d,.55f,1f) else .26f*exp(-5f*(d-1f))
                            }
                        }
                        val crack=if(ground==Ground.CRUST)soft(noise.ridge(x*1.5f+bend*.6f,y*1.5f,z*1.5f+3f,3),.80f,.95f) else if(ground==Ground.DESERT)soft(noise.ridge(x*.8f+bend*.5f,y*2.2f,z*.8f,2),.93f,.99f)*.7f else 0f
                        var tint=ramp(.46f+up*.62f+bowl*.42f+(if(ground==Ground.CRUST)-.16f else 0f))
                        if(ground==Ground.CRUST) {
                            // Light from below shines through the crust.
                            tint=lerp(tint,lerp(kin[1],kin[4],soft(crack,.6f,1f)),crack)
                            up-=crack*.10f
                        } else if(crack>0f) { tint=lerp(tint,kin[3],crack*.8f);up-=crack*.30f }
                        if(ground==Ground.HEART) {
                            // The wide bright plain of the dwarf, shaped like a heart.
                            val hx=lon/.52f;val hy=(lat+.02f)/.50f+.12f
                            val inside=hx*hx+hy*hy-1f-Math.cbrt((hx*hx).toDouble()).toFloat()*hy+.10f*noise.at(x*5f,y*5f,z*5f)
                            val plain=if(abs(lon)<1.2f)1f-soft(inside,-.07f,.07f) else 0f
                            tint=lerp(tint,lerp(kin[4],Color.White,.25f+.2f*noise.at(x*7f,y*7f,z*7f)),plain*.94f)
                            up=up*(1f-.85f*plain)+bowl*(1f-plain)+plain*.10f
                        } else if(ground==Ground.DWARF) {
                            // Smooth pale plains of old ice between the craters, each with a ragged shore.
                            val plain=soft(noise.cloud(x*1.1f+15f,y*1.4f,z*1.1f+bend,4),.10f,.20f)
                            tint=lerp(tint,lerp(kin[4],Color.White,.12f+.15f*noise.at(x*7f,y*7f,z*7f)),plain*.72f)
                            up=up*(1f-.6f*plain)+bowl*(1f-.5f*plain)+plain*.06f
                        } else {
                            up+=bowl
                            val cap=soft(abs(y)+.10f*noise.cloud(x*3f,y*3f,z*3f,3),.88f,.94f)
                            if(ground==Ground.DESERT)tint=lerp(tint,lerp(kin[4],Color.White,.55f),cap)
                        }
                        c=tint
                    }
                    Ground.SEAS->{
                        val bend=noise.cloud(x*1.1f+3f,y*1.1f,z*1.1f+9f,2)*.6f
                        val land=noise.cloud(x*1.35f+bend,y*1.35f,z*1.35f-bend,6)*.9f
                        val cap=soft(abs(y)+.12f*noise.cloud(x*3f,y*3f,z*3f,3),.86f,.92f)
                        var tint=if(land<0f)lerp(kin[2],kin[3],soft(-land,0f,.34f)) else ramp(.52f+land*1.15f)
                        if(land in -.045f..0f)tint=lerp(tint,kin[1],1f-(-land/.045f))
                        tint=lerp(tint,lerp(kin[4],Color.White,.6f),cap)
                        up=max(0f,land)*.9f
                        val veil=soft(noise.cloud(x*2.1f+bend*2.2f,y*4.4f,z*2.1f+20f,5),.12f,.52f)
                        c=lerp(tint,lerp(kin[4],Color.White,.62f),veil*.82f)
                        up=up*(1f-.7f*veil)+veil*.10f
                    }
                    Ground.ICE->{
                        val bend=noise.cloud(x*1.2f,y*1.2f+5f,z*1.2f,3)
                        val belt=.5f+.5f*sin((y*5.2f+bend*1.5f)*2.1f)
                        val torn=.5f+.5f*noise.at(x*2.3f+11f,y*2.3f,z*2.3f)
                        val rift=soft(noise.ridge(x*1.15f+bend*.55f,y*1.7f,z*1.15f,2),.80f,1f)*soft(torn,.25f,.70f)
                        val fine=soft(noise.ridge(x*2.6f+bend*.8f,y*3.6f,z*2.6f+4f,2),.62f,1f)*.40f
                        val cap=soft(y+.12f*bend+.04f*noise.at(x*8f,y*8f,z*8f),.70f,.78f)
                        var tint=lerp(lerp(kin[0],kin[2],.35f),lerp(kin[4],kin[1],.45f),belt*.72f+.16f*bend)
                        tint=lerp(tint,kin[3],max(rift,fine)*.72f)
                        c=lerp(tint,lerp(kin[4],Color.White,.72f),cap)
                        up=-.05f*max(rift,fine)+.05f*bend+cap*.06f
                    }
                    Ground.BANDS->{
                        val bend=noise.cloud(x*1.5f,y*3.4f,z*1.5f,4)
                        val at=(y+.075f*bend)*4.6f+seed*.31f
                        val i0=floor(at);val f=soft(at-i0,.30f,.70f)
                        val order=intArrayOf(0,4,2,1,3,5,0,6)
                        var tint=lerp(kin[order[i0.toInt().mod(8)]],kin[order[(i0.toInt()+1).mod(8)]],f)
                        val dx=(lon-.35f)/.42f;val dy=(lat+.42f)/.20f;val eye=sqrt(dx*dx+dy*dy)
                        if(eye<1.25f)tint=lerp(lerp(kin[2],kin[4],.5f+.5f*sin(eye*9f+bend*2f)),tint,soft(eye,.85f,1.2f))
                        c=lerp(tint,kin[3],.12f*max(0f,bend));up=0f
                    }
                    Ground.HALO,Ground.EMBER,Ground.ARCH,Ground.GALAXY->{ c=tone;up=0f }
                    Ground.FIRE->{
                        // Fine boiling grain, long flames that wind through it, bright fields and a few cooler spots.
                        val bend=noise.cloud(x*1.2f,y*1.2f,z*1.2f,3)
                        val lane=noise.cells(x*15f+bend*2f,y*15f,z*15f-bend)
                        val flame=noise.ridge(x*2.1f+bend*1.5f,y*2.1f-bend,z*2.1f+bend,4)
                        val field=noise.cloud(x*2.0f+bend,y*2.0f,z*2.0f+8f,3)
                        val spot=soft(noise.cloud(x*1.9f+30f,y*2.6f,z*1.9f,2),.46f,.60f)
                        val light=(.68f-.12f*lane*lane+.28f*field+.46f*(flame-.55f)-.30f*spot).coerceIn(.24f,1f)
                        val turn=(bend*.62f+y*.30f+.10f*field+lon/TAU).mod(1f)*spectrum.size
                        val n=spectrum.size;val a=turn.toInt()%n
                        val tint=lerp(spectrum[a],spectrum[(a+1)%n],turn-turn.toInt())
                        c=if(light<.55f)lerp(lerp(tint,Color.Black,.60f),tint,light/.55f) else lerp(tint,Color.White,(light-.55f)*1.35f)
                        up=0f
                    }
                }
                relief[j*w+i]=up
                hue[j*w+i]=c.toArgb()
            }
        }
        // Light from the upper left brings out crater walls and mountains.
        val pixels=IntArray(w*h)
        val gain=w/640f*7.5f
        for(j in 0 until h)for(i in 0 until w) {
            val here=relief[j*w+i]
            val slope=(here-relief[j*w+(i+w-1)%w])+(here-relief[max(0,j-1)*w+i])
            val k=(1f+slope*gain).coerceIn(.45f,1.5f)
            val c=hue[j*w+i]
            fun part(shift:Int):Int { val v=(c shr shift) and 255;return (if(k<=1f)v*k else v+(255-v)*(k-1f)*.8f).toInt().coerceIn(0,255) }
            pixels[j*w+i]=(255 shl 24) or (part(16) shl 16) or (part(8) shl 8) or part(0)
        }
        return Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888)
    }
}

/**
 * What a map looks like: in its colours, as ash with the faintest breath of them, as the burnt-out cinder of a sun, or
 * as the faded pastel of one that begins to wake, or as the pale light that is left without its colours.
 */
internal enum class Coat(val saturation:Float,val gain:Float,val lift:Float,val blue:Float) {
    FRESH(1f,1f,0f,0f), ASH(.10f,.78f,14f,8f), CINDER(.04f,.52f,4f,10f), PASTEL(.74f,.68f,60f,4f), PALE(.34f,.85f,46f,0f)
}
private val laying=Brushwork(Brushwork.FILTER_BITMAP_FLAG or Brushwork.ANTI_ALIAS_FLAG)

/** How far a corona reaches, in radii of its sun. */
internal const val HALO=2.1f

private const val COLS=48
private const val ROWS=16
private val verts=FloatArray((COLS+1)*(ROWS+1)*2)

/**
 * Wraps [map] around the ball at [o]. [spin] turns it in radians, [tilt] leans its axis. [drag] moves a height (−1 top
 * to 1 bottom) sideways in shares of the radius, the way thick liquid gives. The part behind the ball folds into its edge.
 */
internal fun DrawScope.globe(map:Bitmap,o:Offset,r:Float,spin:Float,tilt:Float,alpha:Float=1f,drag:((Float)->Float)?=null)=drawIntoCanvas { c->
    val canvas=c.nativeCanvas
    laying.alpha=(255*alpha).toInt().coerceIn(0,255)
    val ct=cos(tilt);val st=sin(tilt)
    val rr=r*1.012f
    // The map is laid on twice, a full turn apart, so its seam never shows.
    val from=(spin+PI.toFloat()).mod(TAU)-PI.toFloat()
    for(lap in 0..1) {
        val start=from-PI.toFloat()+(if(from>0f)-lap else lap)*TAU
        if(start>PI/2 || start+TAU<-PI/2)continue
        var n=0
        for(j in 0..ROWS) {
            val lat=PI.toFloat()*(.5f-j/ROWS.toFloat())
            val y=-sin(lat);val q=cos(lat)
            for(i in 0..COLS) {
                val lon=(start+TAU*i/COLS).coerceIn(-TAU/4,TAU/4)
                val x=q*sin(lon)
                var px=x*ct-y*st;val py=x*st+y*ct
                if(drag!=null)px+=drag(py)*(1f-px*px-py*py).coerceAtLeast(0f)
                verts[n++]=o.x+px*rr
                verts[n++]=o.y+py*rr
            }
        }
        canvas.drawBitmapMesh(map,COLS,ROWS,verts,0,null,0,laying)
    }
}
