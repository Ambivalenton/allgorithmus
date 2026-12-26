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
 * Ground for the worlds. Every body gets a map of its own, computed once from its seed. On a rocky world the subject
 * shapes the land: security lies under interlocking plates, networks under a web of canyons that shine where they meet,
 * processes under rivers. Giants have torn bands, ice worlds long double ridges, dwarfs pale plains, one a heart, and the
 * suns boiling plasma. The map is then wrapped around a real sphere, so the ground turns with the body and
 * gets narrow towards the edge. The colours of a map are all relatives of the subject's colour.
 */

private const val TAU=(2*PI).toFloat()

/** The relatives of a colour, 0 the colour itself: lighter and darker, a little to the left and right on the wheel. */
internal fun family(tone:Color):List<Color> {
    val hsv=FloatArray(3)
    android.graphics.Color.colorToHSV(tone.toArgb(),hsv)
    // Orange and yellow stop at gold: a step further they would already look green.
    fun hue(turn:Float)=if(hsv[0] in 15f..56f && turn>0)min(hsv[0]+turn,max(hsv[0]+2f,36f)) else hsv[0]+turn
    // Ivory stays pale, with more colour its relatives would belong to yellow.
    // A deep colour such as bronze has deep relatives, otherwise they would belong to orange.
    fun kin(turn:Float,s:Float,v:Float)=Color.hsv(hue(turn).mod(360f),(max(hsv[1],if(hsv[1]<.25f).30f else .45f)*s).coerceIn(0f,1f),v*(.45f+.55f*hsv[2]))
    return listOf(tone,kin(15f,1.0f,1f),kin(-9f,1.35f,.88f),kin(-7f,1.4f,.48f),kin(6f,.42f,1f),kin(23f,1.15f,.95f),kin(-22f,1.25f,.68f))
}

/** Smooth noise in space, −1 to 1, always the same for the same [seed]. */
internal class Noise(seed:Int) {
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
    fun cells(x:Float,y:Float,z:Float):Float { cell(x,y,z);return 1f-min(1f,(second-first)*2.2f) }
    /** What [cell] found: the distances to the three nearest seeds, the nearest one itself and a number of its own, 0 to 1. */
    var first=0f;var second=0f;var third=0f;var cx=0f;var cy=0f;var cz=0f;var own=0f
    fun cell(x:Float,y:Float,z:Float) {
        val xi=floor(x).toInt();val yi=floor(y).toInt();val zi=floor(z).toInt()
        var near=9f;var next=9f;var far=9f
        for(i in -1..1)for(j in -1..1)for(k in -1..1) {
            val h=p[p[p[(xi+i) and 255]+((yi+j) and 255)]+((zi+k) and 255)]
            val dx=xi+i+(h and 15)/15f-x;val dy=yi+j+(h shr 4)/15f-y;val dz=zi+k+((h*7) and 15)/15f-z
            val d=dx*dx+dy*dy+dz*dz
            if(d<near){ far=next;next=near;near=d;cx=-dx;cy=-dy;cz=-dz;own=p[(h+91) and 255]/255f } else if(d<next){ far=next;next=d } else if(d<far)far=d
        }
        first=sqrt(near);second=sqrt(next);third=sqrt(far)
    }
}

private fun soft(x:Float,a:Float,b:Float):Float { val k=((x-a)/(b-a)).coerceIn(0f,1f);return k*k*(3-2*k) }

/** What a map shows. EMBER is what glows through the crust of a sleeping sun, ARCH one white
 * prominence, GALAXY the spiral of the story seen from above. */
internal enum class Ground { DESERT, SEAS, CRUST, ICE, HEART, BANDS, FIRE, HALO, DWARF, EMBER, ARCH, GALAXY,
    PLATES, DUNES, TERRACES, RIVERS, GROVE, STRATA, ATOLLS, WEB, CRYSTAL, BASINS, MARBLE, FIELDS, CLOUDS, LIGHTS, AURORA }
/** The land of each subject. It hints at what is taught there, but stays geology. */
internal val lands=mapOf(
    Subject.SICHERHEIT to Ground.PLATES, Subject.BWL to Ground.DUNES, Subject.BESCHAFFUNG to Ground.TERRACES,
    Subject.PROZESSE to Ground.RIVERS, Subject.DIGITALISIERUNG to Ground.GROVE, Subject.DATENANALYSE to Ground.STRATA,
    Subject.PROJEKTE to Ground.ATOLLS, Subject.ARBEITSPLATZ to Ground.SEAS, Subject.NETZWERKE to Ground.WEB,
    Subject.SOFTWARE to Ground.CRYSTAL, Subject.DATENBANKEN to Ground.BASINS, Subject.MARKETING to Ground.MARBLE, Subject.WISO to Ground.FIELDS)
private val landOf=lands.entries.associate { it.key.color to it.value }
/** Only in the subject the player answers best does a dwarf planet carry a heart. */
internal fun groundOf(kind:Stop,tone:Color,seed:Int)=when(kind) {
    Stop.SMALL->landOf[tone] ?: Ground.entries[seed.mod(3)]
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
        override fun removeEldestEntry(eldest:MutableMap.MutableEntry<Key,Bitmap>?)=size>40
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
                    // Something to look at first, then the fine one.
                    if(fine && synchronized(maps) { maps[key.copy(fine=false)]==null }) {
                        make(key.copy(fine=false),tone)
                        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { baked.intValue++ }
                    }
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
        val base=synchronized(maps) { maps[plain] } ?: bake(key.ground,tone,key.seed,if(!key.fine)208 else if(key.ground==Ground.LIGHTS || key.ground==Ground.CLOUDS || key.ground==Ground.AURORA)512 else 720).also { synchronized(maps) { maps[plain]=it } }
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
    fun warm(kind:Stop,tone:Color,seed:Int) {
        for(c in listOf(Coat.FRESH,Coat.ASH))of(groundOf(kind,tone,seed),tone,seed,true,c)
        if(kind==Stop.SMALL) { clouds(seed,tone);lights(seed) } else if(kind!=Stop.DWARF)aurora(tone)
    }
    /** Clouds for a rocky world, white with a breath of [tone]. */
    fun clouds(seed:Int,tone:Color)=of(Ground.CLOUDS,tone,seed.mod(3),true)
    /** The curtain of a polar light, wide along the map and rising from its lower edge. */
    fun aurora(tone:Color)=of(Ground.AURORA,tone,0,true)
    /** Towns that light up on the night side once a world has its colour back. */
    fun lights(seed:Int)=of(Ground.LIGHTS,Color.White,seed.mod(3),true)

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

    /** Banks of cloud, torn along the winds and wound up around a few lows. */
    private fun clouds(tone:Color,seed:Int,w:Int):Bitmap {
        val h=w/2
        val noise=Noise(seed*31+41)
        val rnd=Random(seed*7+3)
        val white=lerp(Color.White,family(tone)[4],.22f)
        val lows=List(4) { floatArrayOf((rnd.nextFloat()-.5f)*TAU,(if(it%2==0)1 else -1)*(.45f+rnd.nextFloat()*.5f),.16f+rnd.nextFloat()*.12f) }
        val px=IntArray(w*h)
        for(j in 0 until h)for(i in 0 until w) {
            var lat=((.5f-(j+.5f)/h)*PI).toFloat();var lon=((i+.5f)/w-.5f)*TAU
            var wound=0f
            for(l in lows) {
                val dx=((lon-l[0]+3*PI.toFloat()).mod(TAU)-PI.toFloat())*cos(l[1]);val dy=lat-l[1]
                val d=sqrt(dx*dx+dy*dy)/l[2]
                if(d<2.2f) {
                    val a=2.3f*exp(-d*d*.9f)*(if(l[1]>0f)1f else -1f)
                    val nx=dx*cos(a)-dy*sin(a);val ny=dx*sin(a)+dy*cos(a)
                    lon=l[0]+nx/cos(l[1]);lat=l[1]+ny
                    wound=max(wound,exp(-d*d*1.3f))
                }
            }
            val y=sin(lat);val q=cos(lat);val x=q*sin(lon);val z=q*cos(lon)
            val bend=noise.cloud(x*1.3f,y*1.6f,z*1.3f,3)
            val bank=noise.cloud(x*1.7f+bend*1.2f,y*4.4f+bend*.6f,z*1.7f,4)
            // Thin at the edges and torn into flakes and threads, thick only in a few cores.
            val flake=noise.cloud(x*7f+bend*3f,y*15f+bend*2f,z*7f,5)
            val body=soft(bank+.10f*wound,-.06f,.46f)*(.35f+.65f*soft(noise.at(x*1.4f+9f,y*1.8f,z*1.4f),-.30f,.30f))
            val on=(body*.80f+flake*.75f-.16f).coerceIn(0f,1f)
            px[j*w+i]=white.copy(alpha=(on*1.35f).coerceAtMost(.78f)).toArgb()
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888)
    }

    /** Rays side by side, each with its own height: bright and sharp below, fading into another colour above. */
    private fun aurora(tone:Color,w:Int):Bitmap {
        val h=w/4;val kin=family(tone);val noise=Noise(77)
        val px=IntArray(w*h)
        for(i in 0 until w) {
            val a=(i+.5f)/w*TAU;val x=cos(a);val z=sin(a)
            val fold=soft(noise.cloud(x*1.6f,1f,z*1.6f,2),-.35f,.40f)
            val ray=.5f+.5f*noise.cloud(x*13f,3f,z*13f,4)*2f
            val tall=.38f+.40f*fold+.24f*noise.at(x*7f,6f,z*7f)
            for(j in 0 until h) {
                val up=1f-(j+.5f)/h
                val on=soft(up,.02f,.12f)*exp(-(up/tall).let { it*it }*2.6f)*(.25f+.75f*fold)*(.42f+.58f*ray.coerceIn(0f,1f))*soft(sin(PI.toFloat()*(i+.5f)/w),.02f,.45f)
                px[j*w+i]=lerp(lerp(kin[1],Color.White,.55f*exp(-up*7f)),kin[5],soft(up,.10f,.62f)).copy(alpha=on.coerceIn(0f,1f)).toArgb()
            }
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888)
    }

    /** Small towns with roads between them, warm on nothing. */
    private fun lights(seed:Int,w:Int):Bitmap {
        val h=w/2
        val noise=Noise(seed*31+23)
        val px=IntArray(w*h)
        for(j in 0 until h) {
            val lat=((.5f-(j+.5f)/h)*PI).toFloat();val y=sin(lat);val q=cos(lat)
            for(i in 0 until w) {
                val lon=((i+.5f)/w-.5f)*TAU;val x=q*sin(lon);val z=q*cos(lon)
                val lived=soft(noise.cloud(x*1.9f,y*1.9f,z*1.9f,3),-.10f,.35f)*(1f-soft(abs(y),.72f,.9f))
                noise.cell(x*4.6f,y*4.6f,z*4.6f)
                val road=(1f-soft(noise.second-noise.first,.0f,.050f))*.42f
                val town=exp(-noise.first*noise.first*26f)*(.35f+.65f*noise.own)
                noise.cell(x*25f,y*25f,z*25f)
                val lamp=(1f-soft(noise.first,.10f,.42f))*(.4f+.6f*noise.own)
                val on=lived*(road+lamp*(2.6f*town+.16f)+.55f*town*town)
                px[j*w+i]=lerp(Color(0xffffb45c),Color(0xfffff3cf),min(1f,on)).copy(alpha=min(1f,on)).toArgb()
            }
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888)
    }

    internal fun bake(ground:Ground,tone:Color,seed:Int,w:Int):Bitmap {
        if(ground==Ground.CLOUDS)return clouds(tone,seed,w)
        if(ground==Ground.LIGHTS)return lights(seed,w)
        if(ground==Ground.AURORA)return aurora(tone,w)
        if(ground==Ground.HALO)return halo(seed,if(w>300)420 else 150)
        if(ground==Ground.EMBER)return ember(seed,w)
        if(ground==Ground.ARCH)return arch(seed,if(w>300)240 else 90)
        if(ground==Ground.GALAXY)return galaxy(seed,if(w>300)600 else 160)
        val h=w/2
        val rnd=Random(seed*17+5)
        val kin=family(tone)
        val craters=List(when(ground) { Ground.DESERT->34;Ground.CRUST->9;Ground.HEART,Ground.DWARF->22;Ground.DUNES,Ground.STRATA->6;Ground.FIELDS->4;else->0 }) {
            val z=rnd.nextFloat()*1.8f-.9f;val a=rnd.nextFloat()*TAU;val q=sqrt(1-z*z)
            Crater(q*sin(a),z,q*cos(a),.05f+rnd.nextFloat().let { it*it*it }*(if(ground==Ground.DESERT).26f else .15f))
        }
        // The long ridges of an ice world: great circles, each with its own width and where it fades.
        val lines=if(ground!=Ground.ICE)emptyList() else List(20) {
            val z=rnd.nextFloat()*2f-1f;val a=rnd.nextFloat()*TAU;val q=sqrt(1-z*z)
            floatArrayOf(q*sin(a),z,q*cos(a),.009f+.017f*rnd.nextFloat().let { it*it },rnd.nextFloat()*20f,(rnd.nextFloat()-.5f)*.9f)
        }
        val relief=FloatArray(w*h)
        val hue=IntArray(w*h)
        // From the valleys to the peaks.
        val steps=listOf(kin[3],kin[6],kin[2],kin[0],kin[5],kin[1],kin[4])
        fun ramp(x:Float):Color { val at=x.coerceIn(0f,.9999f)*(steps.size-1);val i=at.toInt();return lerp(steps[i],steps[i+1],at-i) }
        // The rows are shared among a few threads. Each has a noise of its own, which remembers the last cell it looked at.
        fun rows(part:Int,parts:Int) {
            val noise=Noise(seed*31+ground.ordinal)
            for(j in part until h step parts) {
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
                            c=lerp(tint,lerp(kin[4],Color.White,.62f),veil*.30f)
                            up=up*(1f-.3f*veil)
                        }
                        Ground.PLATES->{
                            // Interlocking shields, each at a height of its own, light in some of the joints.
                            val bend=noise.cloud(x*1.6f,y*1.6f,z*1.6f,3)
                            val rough=noise.cloud(x*6f,y*6f,z*6f,4)
                            noise.cell(x*3.0f+bend*.45f,y*3.0f,z*3.0f-bend*.45f)
                            val own=noise.own;val gap=noise.second-noise.first
                            val wall=soft(gap,.05f,.17f)
                            val inner=1f-soft(gap,.20f,.26f)
                            up=(.16f+.42f*own)*wall+.10f*rough+.05f*soft(gap,.26f,.30f)
                            val lit=(1f-soft(gap,.015f,.075f))*soft(noise.at(x*1.5f+5f,y*1.5f,z*1.5f),-.05f,.30f)
                            var tint=ramp(.26f+.44f*own+.26f*rough+.05f*inner)
                            tint=lerp(kin[3],tint,wall)
                            c=lerp(tint,lerp(kin[1],kin[4],.65f),lit)
                        }
                        Ground.DUNES->{
                            // A sea of sand: long crests that run and fork, fine ripples across, a rocky island here and there.
                            val bend=noise.cloud(x*1.1f,y*1.1f+4f,z*1.1f,3)
                            val run=(y*1.0f+x*.35f+bend*.42f)*15f+noise.cloud(x*3f,y*3f,z*3f,2)*1.4f
                            val k=run/TAU-floor(run/TAU)
                            // A gentle windward side and a steep lee.
                            val crest=if(k<.74f)k/.74f else (1f-k)/.26f
                            val high=.35f+.65f*soft(noise.cloud(x*1.7f+8f,y*1.7f,z*1.7f,3),-.4f,.3f)
                            val ripple=sin(run*6.5f+bend*9f)
                            val rock=soft(noise.cloud(x*1.9f+20f,y*1.9f,z*1.9f,5),.30f,.40f)
                            up=(.30f*crest*high+.012f*ripple)*(1f-rock)+rock*(.22f+.5f*noise.cloud(x*5f,y*5f,z*5f,4))
                            var tint=ramp(.50f+.34f*crest*high+.16f*bend)
                            if(k>.74f)tint=lerp(tint,kin[2],.50f*high)
                            c=lerp(tint,ramp(.18f+.5f*noise.cloud(x*4f,y*4f,z*4f,3)),rock*.85f)
                        }
                        Ground.TERRACES->{
                            // Canyon country in steps, every layer of rock with its own shade.
                            val bend=noise.cloud(x*1.2f,y*1.2f,z*1.2f+3f,3)*.8f
                            val land=(noise.cloud(x*1.25f+bend*.8f,y*1.25f,z*1.25f-bend*.8f,3)*.80f+.02f*noise.cloud(x*9f,y*9f,z*9f,3)+.5f).coerceIn(0f,.999f)*9f
                            val step=floor(land);val part=land-step
                            val high=(step+soft(part,0f,.22f))/9f
                            up=high*1.35f+.05f*noise.cloud(x*8f,y*8f,z*8f,4)
                            val tint=ramp(.02f+.94f*high+(if(step.toInt()%2==0).09f else -.07f)+.12f*noise.cloud(x*5f,y*9f,z*5f,4))
                            c=lerp(tint,if(step<2.5f)kin[4] else kin[3],if(step<2.5f).55f*(1f-soft(part,.0f,.9f)) else .55f*(1f-soft(part,.02f,.20f)))
                        }
                        Ground.RIVERS->{
                            // Water finds its way: side arms join wide streams between green heights.
                            val bend=noise.cloud(x*1.4f,y*1.4f,z*1.4f+7f,3)
                            val land=noise.cloud(x*2.1f+bend*.6f,y*2.1f,z*2.1f,5)
                            val main=noise.ridge(x*.95f+bend*.55f,y*1.15f,z*.95f+bend*.35f,1)
                            val arms=noise.ridge(x*2.5f+bend*1.1f,y*2.7f+bend*.6f,z*2.5f,2)
                            val low=soft(main,.62f,.95f)
                            val water=max(soft(main,.905f,.945f),soft(arms,.84f,.90f)*soft(low+.35f*bend,.16f,.55f))
                            up=(.55f*land-.38f*low)*(1f-water)-.32f*water
                            var tint=ramp(.44f+.62f*land-.16f*low)
                            tint=lerp(tint,kin[2],.35f*low)
                            c=lerp(tint,lerp(kin[4],Color.White,.28f+.18f*noise.at(x*9f,y*9f,z*9f)),water)
                        }
                        Ground.GROVE->{
                            // Crowns of giant trees as far as one can see, with bright clearings and dark lakes.
                            val bend=noise.cloud(x*1.5f,y*1.5f+2f,z*1.5f,4)
                            noise.cell(x*19f+bend*3f,y*19f,z*19f-bend*3f)
                            val crown=1f-min(1f,noise.first*1.25f);val own=noise.own
                            val lake=soft(noise.cloud(x*1.5f+12f,y*1.5f,z*1.5f+bend*.5f,5),.24f,.27f)
                            val open=soft(noise.cloud(x*1.9f+31f,y*1.9f,z*1.9f,4),.18f,.30f)*(1f-lake)
                            up=(.10f*crown*(1f-open)+.50f*bend+.09f*(1f-open))*(1f-lake)-.10f*lake
                            var tint=ramp(.14f+.26f*crown+.22f*own+.72f*bend+.26f*noise.cloud(x*4f,y*4f,z*4f,3))
                            tint=lerp(tint,lerp(kin[1],kin[4],.45f),open*.75f)
                            c=lerp(tint,lerp(kin[3],kin[6],.55f),lake)
                        }
                        Ground.STRATA->{
                            // The heights of the land drawn by nature itself: bright veins along every level.
                            val bend=noise.cloud(x*1.1f+2f,y*1.1f,z*1.1f,3)
                            val land=noise.cloud(x*1.35f+bend*.7f,y*1.35f,z*1.35f-bend*.5f,4)
                            val at=land*13f;val part=at-floor(at)
                            val main=floor(at).toInt().mod(4)==0
                            val vein=1f-soft(min(part,1f-part),.03f,if(main).17f else .09f)
                            up=.62f*land+.03f*vein
                            for(k in craters) { val dot=x*k.x+y*k.y+z*k.z;if(dot>.9f){ val d=acos(min(1f,dot))/k.size;if(d<1.7f)up+=if(d<1f)-.30f+.5f*soft(d,.5f,1f) else .20f*exp(-5f*(d-1f)) } }
                            c=lerp(ramp(.40f+.95f*land),lerp(kin[4],Color.White,.30f),vein*(if(main).85f else .42f))
                        }
                        Ground.ATOLLS->{
                            // Rings of islands in a warm sea, light water inside, deep water outside.
                            val bend=noise.cloud(x*2.2f,y*2.2f,z*2.2f,4);val fine=noise.cloud(x*9f,y*9f,z*9f,4)
                            val deep=noise.cloud(x*1.5f,y*2.2f,z*1.5f+4f,5)
                            var land=0f;var shoal=0f;var pool=0f
                            // Wide old rings and many small young ones between them.
                            for((f,big) in ATOLLS) {
                                noise.cell(x*f+bend*.75f,y*f+bend*.55f,z*f-bend*.5f)
                                val rare=if(big>.25f).10f else .25f
                                if(noise.own<rare)continue
                                val d=noise.first+.10f*fine;val size=big*(.62f+.62f*noise.own)
                                val torn=soft(noise.at(x*5.5f+f,y*5.5f,z*5.5f),-.34f,.10f)
                                land=max(land,(1f-soft(abs(d-size),.005f+.05f*torn,.07f+.09f*torn))*torn)
                                shoal=max(shoal,1f-soft(d,size,size+.26f));pool=max(pool,1f-soft(d,size*.55f,size))
                            }
                            var tint=lerp(lerp(kin[3],kin[2],.30f),lerp(kin[2],kin[0],.75f),(.45f+1.5f*deep).coerceIn(0f,1f))
                            tint=lerp(tint,lerp(kin[1],kin[0],.4f),shoal*.72f);tint=lerp(tint,lerp(kin[4],kin[1],.55f),pool*.75f)
                            up=.055f*land*(1f+1.6f*fine)+.05f*deep+.012f*noise.at(x*18f,y*30f,z*18f)
                            c=lerp(tint,lerp(lerp(kin[4],Color.White,.30f),kin[5],soft(fine,-.10f,.22f)*.80f),land)
                        }
                        Ground.WEB->{
                            // Canyons that run from basin to basin. Where three of them meet, the ground shines.
                            val bend=noise.cloud(x*1.7f,y*1.7f,z*1.7f,3)
                            val rough=noise.cloud(x*4f,y*4f,z*4f,5)
                            noise.cell(x*2.25f+bend*.30f,y*2.25f-bend*.24f,z*2.25f)
                            val gap=noise.second-noise.first;val knot=exp(-(noise.third-noise.first).let { it*it }*230f)
                            val bed=1f-soft(gap,.030f,.080f);val slope=1f-soft(gap,.06f,.24f)
                            up=.40f*rough-.34f*slope-.12f*bed
                            var tint=ramp(.42f+.42f*rough-.22f*slope+.12f*noise.own)
                            tint=lerp(tint,lerp(kin[1],kin[4],.55f),bed*.88f)
                            c=lerp(tint,lerp(kin[4],Color.White,.75f),min(1f,knot*1.25f))
                        }
                        Ground.CRYSTAL->{
                            // Grown crystals: every facet leans its own way and catches the light on its own.
                            val bend=noise.cloud(x*1.3f,y*1.3f,z*1.3f,2)
                            val big=noise.at(x*1.4f+6f,y*1.4f,z*1.4f)>.02f
                            val f=if(big)3.4f else 6.8f
                            noise.cell(x*f+bend*.5f,y*f,z*f-bend*.5f)
                            val own=noise.own;val a=own*TAU*3f
                            val lean=(noise.cx*cos(a)+noise.cy*sin(a)+noise.cz*cos(a*1.7f))
                            val edge=1f-soft(noise.second-noise.first,.0f,.055f)
                            up=lean*(if(big).52f else .30f)+.12f*own
                            val tint=ramp(.24f+.52f*own+.30f*lean)
                            c=lerp(tint,lerp(kin[4],Color.White,.45f),edge*.62f)
                        }
                        Ground.BASINS->{
                            // Round basins, layer in layer, like stores that have been filled one after the other.
                            val bend=noise.cloud(x*2f,y*2f,z*2f,3)
                            noise.cell(x*1.75f+bend*.14f,y*1.75f,z*1.75f+bend*.14f)
                            val own=noise.own
                            val at=((noise.first+.045f*noise.cloud(x*5f,y*5f,z*5f,4))*(7.5f+3f*own)).coerceAtMost(9f);val step=floor(at);val part=at-step
                            val gap=noise.second-noise.first
                            up=(step+soft(part,.0f,.30f))*.10f+.16f*noise.cloud(x*4f+own*9f,y*4f,z*4f,5)
                            var tint=ramp(.10f+.085f*step+.30f*own+(if(step.toInt()%2==0).05f else -.03f)+.34f*noise.cloud(x*4f+own*9f,y*4f,z*4f,5))
                            tint=lerp(tint,lerp(kin[4],Color.White,.35f),(1f-soft(part,.02f,.20f))*.34f)
                            if(step<1f)tint=lerp(tint,lerp(kin[4],kin[1],.35f),.70f)
                            c=lerp(tint,kin[3],(1f-soft(gap,.0f,.07f))*.6f)
                        }
                        Ground.MARBLE->{
                            // Molten colours folded into each other again and again.
                            val a=noise.cloud(x*1.1f,y*1.1f,z*1.1f,4)
                            val b=noise.cloud(x*1.3f+a*1.9f+4f,y*1.3f+a*1.4f,z*1.3f,4)
                            val n=noise.cloud(x*1.5f+b*2.2f,y*1.5f-b*1.8f+9f,z*1.5f+a*1.2f,5)
                            val vein=noise.ridge(x*1.1f+b*1.7f,y*1.1f+a*1.5f,z*1.1f,2)
                            up=.34f*n+.10f*vein
                            val tint=ramp(.50f+.85f*n)
                            c=lerp(lerp(tint,kin[4],.55f*soft(b,.10f,.42f)),lerp(kin[4],Color.White,.5f),soft(vein,.86f,.99f)*.7f)
                        }
                        Ground.FIELDS->{
                            // Rolling country in a patchwork of fields, with woods, hedges and one bright river.
                            val bend=noise.cloud(x*1.3f,y*1.3f,z*1.3f+5f,4)
                            val hill=1f-abs(noise.at(x*2.3f+bend,y*2.3f,z*2.3f))*2f
                            noise.cell(x*7f+bend*1.6f,y*9.5f,z*7f)
                            val own=noise.own;val gap=noise.second-noise.first
                            val wild=soft(noise.cloud(x*1.6f+14f,y*1.6f,z*1.6f,5),.02f,.10f)
                            val furrow=sin((noise.cx*cos(own*9f)+noise.cy*sin(own*9f))*46f)
                            val river=soft(noise.ridge(x*.9f+bend*.5f,y*1.1f+11f,z*.9f,1),.93f,.965f)
                            up=.20f*hill+(1f-wild)*(.012f*furrow+.03f*own)+wild*.30f*noise.cloud(x*6f,y*6f,z*6f,4)-.10f*river
                            for(k in craters) { val dot=x*k.x+y*k.y+z*k.z;if(dot>.9f){ val d=acos(min(1f,dot))/k.size;if(d<1.7f)up+=if(d<1f)-.26f+.44f*soft(d,.5f,1f) else .18f*exp(-5f*(d-1f)) } }
                            var tint=lerp(ramp(.36f+.60f*own),kin[2],(1f-soft(gap,.02f,.07f))*.55f)
                            tint=lerp(tint,ramp(.20f+.32f*noise.cloud(x*5f,y*5f,z*5f,4)+.14f*hill),wild)
                            c=lerp(tint,lerp(kin[4],Color.White,.6f),river)
                        }
                        Ground.ICE->{
                            // A shell of ice over a dark sea. It has torn along great lines, and what rose there froze in pairs of ridges.
                            val bend=noise.cloud(x*1.3f,y*1.3f+5f,z*1.3f,4)
                            val fine=noise.cloud(x*5f,y*5f,z*5f,4)
                            var ridge=0f;var stain=0f
                            for(l in lines) {
                                val d=x*l[0]+y*l[1]+z*l[2]-l[5]+.075f*bend+.010f*fine
                                if(abs(d)>.10f)continue
                                val far=soft(noise.at(x*1.1f+l[4],y*1.1f,z*1.1f),-.28f,.10f)
                                if(far<=0f)continue
                                val q=d/l[3]
                                ridge=max(ridge,far*exp(-(abs(q)-1.05f).let { it*it }*5f))
                                stain=max(stain,far*exp(-q*q*.42f))
                            }
                            // Broken ground, where floes have drifted and frozen again.
                            val torn=soft(noise.cloud(x*1.5f+17f,y*1.5f,z*1.5f,4),.16f,.30f)
                            noise.cell(x*8f+bend,y*8f,z*8f)
                            val joint=1f-soft(noise.second-noise.first,.03f,.14f);val own=noise.own
                            val cap=soft(abs(y)+.10f*bend+.03f*fine,.76f,.86f)
                            var tint=lerp(lerp(kin[0],kin[2],.30f),lerp(kin[4],kin[1],.30f),(.52f+.95f*bend+.55f*fine).coerceIn(0f,1f))
                            tint=lerp(tint,lerp(ramp(.30f+.62f*own),kin[3],joint*.75f),torn*.80f)
                            tint=lerp(tint,lerp(kin[3],kin[6],.45f),stain*.62f*(1f-cap*.6f))
                            tint=lerp(tint,lerp(kin[4],Color.White,.55f),ridge*.80f)
                            c=lerp(tint,lerp(kin[4],Color.White,.72f),cap*.88f)
                            up=.075f*ridge-.02f*stain+.12f*bend+.05f*fine+torn*(.20f*own-.14f*joint)+.06f*cap
                        }
                        Ground.BANDS->{
                            // Bands in a hurry: their borders curl, threads are drawn out, a great storm and a chain of small ones turn between them.
                            var la=lat;var lo=lon
                            val sx=(lon-STORM_LON)/.46f;val sy=(lat-STORM_LAT)/.215f;val eye=sqrt(sx*sx+sy*sy)
                            if(eye<2.4f) { val a=2.6f*exp(-eye*eye*.75f);lo=STORM_LON+.46f*(sx*cos(a)-sy*sin(a));la=STORM_LAT+.215f*(sx*sin(a)+sy*cos(a)) }
                            val yy=sin(la);val qq=cos(la);val xx=qq*sin(lo);val zz=qq*cos(lo)
                            val w1=noise.cloud(xx*2.1f,yy*4.6f,zz*2.1f,4)
                            val w2=noise.cloud(xx*4.4f+w1*2.4f,yy*9f+w1*1.2f,zz*4.4f,4)
                            val at=(yy+.055f*w1+.034f*w2)*5.4f+seed*.31f
                            val i0=floor(at);val f=soft(at-i0,.36f,.64f)
                            val order=intArrayOf(0,4,2,1,3,5,0,6)
                            var tint=lerp(kin[order[i0.toInt().mod(8)]],kin[order[(i0.toInt()+1).mod(8)]],f)
                            val thread=noise.cloud(xx*1.5f+w2*.7f,yy*24f+w1*2.5f,zz*1.5f,3)
                            tint=if(thread>0f)lerp(tint,kin[4],min(1f,thread*.62f)) else lerp(tint,kin[3],min(1f,-thread*.55f))
                            // Plumes hang from the borders like garlands.
                            val border=1f-abs(f-.5f)*2f
                            tint=lerp(tint,lerp(kin[4],Color.White,.25f),border*soft(noise.ridge(xx*3.2f+w1*2f,yy*6f,zz*3.2f,3),.52f,.86f)*.75f)
                            if(eye<1.3f) {
                                val a=kotlin.math.atan2(sy,sx)
                                val whirl=.5f+.5f*sin(eye*9.5f-a*2f+w2*2.2f)
                                tint=lerp(lerp(lerp(kin[2],kin[6],.4f),kin[4],whirl*(.35f+.5f*eye)),tint,soft(eye,.82f,1.16f))
                                tint=lerp(tint,kin[4],.62f*exp(-(eye-1.04f).let { it*it }*55f))
                            }
                            for(k in 0..5) {
                                val dx=((lon-k*TAU/6f-.4f*sin(k*2.3f)+3*PI.toFloat()).mod(TAU)-PI.toFloat())/.115f;val dy=(lat-.47f-.03f*sin(k*1.9f))/.066f
                                val d=sqrt(dx*dx+dy*dy)
                                if(d<1.6f)tint=lerp(lerp(kin[4],Color.White,.35f+.25f*sin(d*7f)),lerp(tint,kin[3],.35f*exp(-(d-1.15f).let { it*it }*14f)),soft(d,.65f,1.0f))
                            }
                            c=lerp(tint,kin[3],.55f*soft(abs(y),.80f,.98f));up=.035f*w2+.02f*thread
                        }
                        Ground.HALO,Ground.EMBER,Ground.ARCH,Ground.GALAXY,Ground.CLOUDS,Ground.LIGHTS,Ground.AURORA->{ c=tone;up=0f }
                        Ground.FIRE->{
                            // Fine boiling grain, long flames that wind through it, bright fields and a few cooler spots.
                            val bend=noise.cloud(x*1.2f,y*1.2f,z*1.2f,3)
                            val lane=noise.cells(x*15f+bend*2f,y*15f,z*15f-bend)
                            val flame=noise.ridge(x*2.1f+bend*1.5f,y*2.1f-bend,z*2.1f+bend,4)
                            val field=noise.cloud(x*2.0f+bend,y*2.0f,z*2.0f+8f,3)
                            val spot=soft(noise.cloud(x*1.9f+30f,y*2.6f,z*1.9f,2),.46f,.60f)
                            val light=(.62f-.14f*lane*lane+.28f*field+.78f*(flame-.55f)-.30f*spot).coerceIn(.24f,1f)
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
        }
        val parts=if(w<300)1 else 3
        val helpers=(1 until parts).map { Thread { rows(it,parts) }.apply { isDaemon=true;priority=Thread.NORM_PRIORITY-1;start() } }
        rows(0,parts)
        helpers.forEach { it.join() }
        // Light from the upper left brings out crater walls and mountains.
        val pixels=IntArray(w*h)
        val gain=w/640f*7.5f
        for(j in 0 until h)for(i in 0 until w) {
            val here=relief[j*w+i]
            val slope=(here-relief[j*w+(i+w-1)%w])+(here-relief[max(0,j-1)*w+i])
            // Steep walls keep some light, so nothing looks punched.
            val k=1f+.50f*kotlin.math.tanh(slope*gain*1.5f)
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

/** Where the great storm of a giant stands on its map. */
internal const val STORM_LON=.35f
internal const val STORM_LAT=-.42f
/** How far a corona reaches, in radii of its sun. */
internal const val HALO=2.1f

/** How close the rings of atolls stand and how wide they are. */
private val ATOLLS=listOf(1.9f to .30f,4.6f to .20f)
private const val COLS=48
private const val ROWS=24
private val verts=FloatArray((COLS+1)*(ROWS+1)*2)

/**
 * Wraps [map] around the ball at [o]. [spin] turns it in radians, [tilt] leans its axis. [drag] moves a height (−1 top
 * to 1 bottom) sideways in shares of the radius, the way thick liquid gives, [flow] turns a latitude further by itself. The part behind the ball folds into its edge.
 */
internal fun DrawScope.globe(map:Bitmap,o:Offset,r:Float,spin:Float,tilt:Float,alpha:Float=1f,drag:((Float)->Float)?=null,flow:((Float)->Float)?=null)=drawIntoCanvas { c->
    val canvas=c.nativeCanvas
    laying.alpha=(255*alpha).toInt().coerceIn(0,255)
    val ct=cos(tilt);val st=sin(tilt)
    val rr=r*1.012f
    // The map is laid on twice, a full turn apart, so its seam never shows.
    val from=(spin+PI.toFloat()).mod(TAU)-PI.toFloat()
    for(lap in 0..1) {
        val start=from-PI.toFloat()+(if(from>0f)-lap else lap)*TAU
        if(start>PI/2+.5f || start+TAU<-PI/2-.5f)continue
        var n=0
        for(j in 0..ROWS) {
            val lat=PI.toFloat()*(.5f-j/ROWS.toFloat())
            val y=-sin(lat);val q=cos(lat);val more=flow?.invoke(lat) ?: 0f
            for(i in 0..COLS) {
                val lon=(start+more+TAU*i/COLS).coerceIn(-TAU/4,TAU/4)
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

private const val WIDE=36
private val curtain=FloatArray((WIDE+1)*2*2)
private val shining=android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG).apply { xfermode=android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SCREEN) }
/** Hangs [map] between two lines of light: [at] gives the place for a share of the way along (0 to 1), once for the foot and once for the top. */
internal fun DrawScope.hang(map:Bitmap,alpha:Float,at:(Float,Boolean)->Offset)=drawIntoCanvas { c->
    shining.alpha=(255*alpha).toInt().coerceIn(0,255)
    var n=0
    for(j in 0..1)for(i in 0..WIDE) { val p=at(i/WIDE.toFloat(),j==1);curtain[n++]=p.x;curtain[n++]=p.y }
    c.nativeCanvas.drawBitmapMesh(map,WIDE,1,curtain,0,null,0,shining)
}
