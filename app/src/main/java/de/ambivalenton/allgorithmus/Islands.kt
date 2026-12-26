package de.ambivalenton.allgorithmus

import android.graphics.Bitmap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.*
import java.util.Random
import java.util.concurrent.Executors
import kotlin.math.*

/*
 * Island universes: every subject has a galaxy of a kind of its own, modelled on real ones. A galaxy is painted once in
 * the background from its shape, the colour of its subject and the relatives of that colour. The terms are then strewn
 * where the painting is bright, so every star lies in the structure it belongs to.
 */

/**
 * The kinds of galaxies. [flat] is how far the disc is tilted (1 seen from above), [spin] whether it turns; the others
 * are painted the way they are seen and only sway. [bulge] is the size of the glow in the middle, [lean] the angle at
 * which it lies in the sky. A painted one says itself how high it reaches ([high]), compared to its width.
 */
internal enum class Form(val flat:Float,val spin:Boolean,val bulge:Float,val lean:Float,private val high:Float=0f) {
    /** Two proud arms, as in M74. */
    GRAND(.70f,true,.20f,-22f),
    /** Four arms, a small bar and many spurs, like our own. */
    HOME(.60f,true,.17f,-19f),
    /** A long bar whose ends run out into two arms, as in NGC 1300. */
    BARRED(.72f,true,.15f,16f),
    /** A spiral that holds hands with a small neighbour, as M51 does. */
    COMPANION(.80f,true,.15f,24f),
    /** A closed ring around a glowing core, as in Hoag's Object. */
    RING(.84f,true,.24f,-30f),
    /** Hub, spokes and rim: the Cartwheel. */
    WHEEL(.72f,true,.13f,-14f),
    /** Seen almost from the side, layer upon layer, with a dark band of dust in front: the Sombrero. */
    SOMBRERO(1f,false,.30f,-17f,.44f),
    /** No order yet, but full of new stars, like the Magellanic Clouds. */
    CLOUD(1f,false,.10f,-8f,.84f),
    /** Hundreds of short pieces of arms, as in M33. */
    FLOCK(.76f,true,.13f,27f),
    /** Five wide open arms, as in the Pinwheel. */
    PINWHEEL(.86f,true,.13f,10f),
    /** Two that are merging and throw out long tails: the Antennae. */
    MERGER(1f,false,.12f,-6f,.74f),
    /** A small bright disc that sends two beams far out, as Hercules A does. */
    BEACON(1f,false,.17f,14f,.80f),
    /** A slender lens of old stars with a wide ring that runs over its poles, as in NGC 4650A. */
    POLAR(1f,false,.18f,6f,.86f);
    /** Half the height of the picture on the screen, compared to half its width. */
    val aspect=if(high>0f)high else (sin(lean*PI/180).pow(2)+(flat*cos(lean*PI/180)).pow(2)).let { sqrt(it).toFloat() }*.96f
    companion object {
        private val own=mapOf(Subject.WISO to HOME,Subject.BWL to GRAND,Subject.PROJEKTE to PINWHEEL,Subject.ARBEITSPLATZ to POLAR,
            Subject.BESCHAFFUNG to COMPANION,Subject.SICHERHEIT to RING,Subject.NETZWERKE to WHEEL,Subject.PROZESSE to BARRED,
            Subject.DIGITALISIERUNG to CLOUD,Subject.DATENBANKEN to SOMBRERO,Subject.SOFTWARE to MERGER,Subject.MARKETING to BEACON,
            Subject.DATENANALYSE to FLOCK)
        /** The galaxy of a subject. Own packs get a plain spiral. */
        fun of(subject:String)=Subject.of(subject)?.let { own[it] } ?: GRAND
    }
}

/** A finished picture and the [places] of its stars on it, as x, y from −1 to 1, from the middle outwards. */
internal class Island(val gas:ImageBitmap,val places:FloatArray)

internal object Islands {
    private data class Key(val form:Form,val tone:Int,val count:Int)
    private val done=HashMap<Key,Island>()
    private val asked=HashSet<Key>()
    private val painters=Executors.newFixedThreadPool((Runtime.getRuntime().availableProcessors()/2).coerceIn(1,3)) {
        Thread(it,"Islands").apply { isDaemon=true;priority=Thread.NORM_PRIORITY-1 } }
    private val painted=mutableIntStateOf(0)
    /** Nothing is being painted any more. */
    val idle get()=synchronized(done) { asked.isEmpty() }

    fun has(form:Form,tone:Color,count:Int)=synchronized(done) { Key(form,tone.toArgb(),count) in done }
    /** The picture of a galaxy, or null while it is still being painted. Reading this while drawing brings the picture once it is there. */
    fun of(form:Form,tone:Color,count:Int):Island? {
        painted.intValue
        val key=Key(form,tone.toArgb(),count)
        synchronized(done) {
            done[key]?.let { return it }
            if(!Globes.bakeAtOnce) {
                if(asked.add(key))painters.execute {
                    val island=paint(form,tone,count)
                    synchronized(done) { done[key]=island;asked-=key }
                    androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { painted.intValue++ }
                }
                return null
            }
        }
        return paint(form,tone,count).also { synchronized(done) { done[key]=it } }
    }

    private fun soft(a:Float,b:Float,x:Float)=smoothstep(a,b,x)
    private fun bell(x:Float,w:Float):Float { val k=x/w;return exp(-k*k) }

    /** What one point of a galaxy is made of. */
    private class Matter {
        /** Bright structure, the thin disc between, darkness of dust, light of old stars. */
        var arm=0f;var disc=0f;var lane=0f;var old=0f
        /** Where on the scale of related colours the gas lies, 0 to 1, and how many young stars glow in it. */
        var hue=0f;var young=0f
        /** Where its clouds are looked up, for discs that are painted at a slant. */
        var gx=0f;var gy=0f
        fun clear(x:Float,y:Float) { arm=0f;disc=0f;lane=0f;old=0f;hue=0f;young=1f;gx=x;gy=y }
    }

    /** The long tails of the two merging galaxies, as points with their width. */
    private val tails=List(2) { k-> List(46) { i->
        val s=i/45f
        val side=if(k==0)1f else -1f
        // Out of the far side of each core, around the other one and off into the dark.
        val a=-.5f+3.35f*s
        val r=.17f+.76f*s.pow(.92f)
        floatArrayOf(side*(.10f+cos(a)*r*(1f-.12f*s)),side*(.05f-sin(a)*r*.78f),.085f*(1f-.62f*s))
    } }

    private fun shape(form:Form,n:Noise,x:Float,y:Float,m:Matter) {
        m.clear(x,y)
        val d=sqrt(x*x+y*y)
        val a=atan2(y,x)
        val warp=n.cloud(x*2.6f,y*2.6f,3f,3)
        /** A set of [arms] wound up by [pitch]; the second result is the dark lane on their inner side. */
        fun spiral(d:Float,a:Float,arms:Int,pitch:Float,ragged:Float,sharp:Float) {
            val u=a-pitch*ln(d+.09f)+warp*ragged
            m.arm=max(m.arm,(.5f+.5f*cos(arms*u)).pow(sharp))
            m.lane=max(m.lane,soft(.66f,1f,.5f+.5f*cos(arms*u+1.25f)))
            m.hue=(.5f+.5f*sin(arms*u+.6f))*.55f+.45f*d
        }
        val rim=1f-soft(.62f,.98f,d+.10f*warp)
        when(form) {
            Form.GRAND->{
                spiral(d,a,2,3.0f,.62f,2.2f)
                m.arm*=rim*(1.1f-.5f*d);m.disc=.16f*rim;m.old=exp(-d*7f)
            }
            Form.HOME->{
                spiral(d,a,4,3.5f,.95f,1.7f)
                // Two arms are strong, the two between them faint.
                val u=a-3.5f*ln(d+.09f)+warp*.95f
                m.arm*=(.62f+.38f*cos(2*u))*rim*(1.4f-.5f*d);m.lane*=.7f
                val turned=a-.5f;val bx=d*cos(turned);val by=d*sin(turned)
                val bar=bell(by,.07f)*(1f-soft(.16f,.27f,abs(bx)))
                m.arm=max(m.arm*soft(.10f,.26f,d),bar*.8f);m.disc=.20f*rim;m.old=exp(-d*8f)+.5f*bar
            }
            Form.BARRED->{
                val bar=bell(y+.02f*warp,.062f)*(1f-soft(.36f,.46f,abs(x)))
                val u=a-2.5f*ln(max(d,.05f)/.42f)+warp*.26f
                val wing=(.5f+.5f*cos(2*u)).pow(4.2f)*soft(.33f,.45f,d)*rim*(1.75f-.95f*d)
                m.arm=max(wing,bar*.95f)
                m.lane=max(soft(.7f,1f,.5f+.5f*cos(2*u+1.1f))*soft(.4f,.5f,d),bell(y-.035f*sign(x),.016f)*(1f-soft(.3f,.4f,abs(x)))*.8f)
                m.hue=.5f*d+.35f*(.5f+.5f*sin(2*u));m.disc=.10f*rim;m.old=exp(-d*8f)+.45f*bar;m.young=if(d>.36f)1.2f else .3f
            }
            Form.COMPANION->{
                // The large one sits a little to the side, the arm nearest to its neighbour reaches over to it.
                val px=x+.13f;val py=y-.10f
                val e=sqrt(px*px+py*py)/.80f
                val b=atan2(py,px)
                spiral(e,b,2,2.75f,.5f,2.3f)
                m.arm*=(1f-soft(.70f,1f,e+.08f*warp))*(1.15f-.5f*e);m.disc=.17f*(1f-soft(.6f,1f,e));m.old=exp(-e*7f)
                val qx=x-.66f;val qy=y+.56f
                val q=sqrt(qx*qx+qy*qy)+.02f*warp
                val along=((x-.40f)*.26f+(y+.38f)*-.18f)/.1f
                val off=abs((x-.40f)*.18f+(y+.38f)*.26f)/.316f
                val bridge=bell(off,.05f)*soft(-.6f,0f,along)*(1f-soft(1f,1.5f,along))
                val swirl=.55f+.45f*cos(2*(atan2(qy,qx)-2.2f*ln(q+.03f)))
                m.arm=max(max(m.arm,bridge*.55f),bell(q,.13f)*swirl);m.disc+=.35f*bell(q,.15f);m.old+=1.1f*exp(-q*17f)
                if(q<.3f)m.hue=lerp(m.hue,.95f,1f-soft(.12f,.3f,q))
            }
            Form.RING->{
                val r=d+.022f*warp
                val ring=bell(r-.74f,.105f)
                val twist=.62f+.38f*cos(5*(a-3f*ln(d+.1f))+warp*2.4f)
                m.arm=ring*(.55f+.65f*twist)*(1f-soft(.88f,.98f,d));m.arm=max(m.arm,.20f*bell(r-.47f,.035f)*twist)
                m.lane=.45f*bell(r-.655f,.028f);m.hue=.15f+.8f*soft(.60f,.90f,r)
                m.disc=.035f*(1f-soft(.8f,1f,d));m.old=1.1f*exp(-d*6.4f);m.young=1.25f
            }
            Form.WHEEL->{
                val r=d+.018f*warp
                val rim2=bell(r-.83f,.062f)*(1f-soft(.92f,.99f,d))
                val hub=bell(r-.27f,.050f)
                // The spokes bend and none is like the next.
                val u=a+.55f*(d-.3f)+warp*.22f
                val spoke=(.5f+.5f*cos(9*u+.7f*sin(2*a))).pow(4.5f)*(.55f+.45f*sin(3*a+1f))*soft(.27f,.36f,d)*(1f-soft(.76f,.84f,d))
                m.arm=max(max(rim2*1.15f,hub*.8f),spoke*.62f)
                m.hue=if(d>.7f).85f else .25f+.4f*d;m.disc=.07f*(1f-soft(.8f,.95f,d));m.old=exp(-d*9f)+.25f*hub;m.young=if(d>.7f)1.6f else .5f
            }
            Form.SOMBRERO->{
                // Seen almost from the side. Distances in the disc, front and back.
                val e=sqrt(x*x+(y/.20f)*(y/.20f))
                val front=soft(-.02f,.03f,y)
                val halo=exp(-sqrt(x*x*1.25f+(y*1.5f)*(y*1.5f))*4.4f)
                m.gx=x*1.1f+.03f*e;m.gy=y/.20f*1.1f
                val rings=.5f+.5f*cos(e*42f+warp*.8f)
                val plate=(1f-soft(.88f,.99f,e))*soft(.12f,.45f,e)
                // The far half of the disc lies behind the glow of the middle.
                m.arm=plate*(.30f+.70f*rings)*(.45f+.55f*front+.35f*e)
                val band=bell(e-.76f+.03f*warp,.085f)*(.18f+.82f*front)
                m.lane=band*1.6f+.35f*(1f-rings)*plate
                m.hue=.25f+.65f*e;m.disc=.55f*halo;m.old=1.25f*halo*halo+.42f*halo;m.young=.35f
            }
            Form.CLOUD->{
                // One broad crooked bar, torn clouds around it, one loose arm that starts and gives up.
                val bend=n.cloud(x*1.7f+4f,y*1.7f,8f,3)
                val bx=x*.90f+y*.44f;val by=-x*.44f+y*.90f+.22f*bx*bx-.05f+bend*.22f
                val bar=bell(by,.19f)*(1f-soft(.40f,.78f,abs(bx+.06f)))
                val lump=soft(.02f,.42f,n.cloud(x*2.5f+bend,y*2.5f-bend,5f,3))*(1f-soft(.42f,.88f,d+.25f*bend))
                val stray=bell(sqrt((x-.12f)*(x-.12f)+(y+.05f)*(y+.05f))-.62f+.12f*bend,.075f)*soft(.2f,.9f,cos(a+1.1f))
                m.arm=max(max(bar*1.25f,lump*.68f),stray*.45f);m.hue=(.5f+.9f*bend+.25f*x).coerceIn(0f,1f)
                m.lane=.55f*soft(.55f,.9f,n.ridge(x*2.6f+bend,y*2.6f,2f,2));m.disc=.13f*(1f-soft(.4f,.95f,d));m.old=.55f*bar*exp(-d*3f);m.young=1.9f
            }
            Form.FLOCK->{
                // Clouds drawn out along the turn: each piece of an arm begins and ends on its own.
                val u=a-2.7f*ln(d+.12f)
                val piece=n.cloud(cos(u)*3.1f,sin(u)*3.1f,d*2.3f,3)
                val fine=n.cloud(cos(u)*6.4f+3f,sin(u)*6.4f,d*3.6f,2)
                m.arm=soft(.0f,.52f,piece+.35f*fine)*rim*(1.15f-.45f*d)*soft(.03f,.16f,d);m.lane=.8f*soft(.05f,.45f,-piece)
                m.hue=(.5f+.8f*fine).coerceIn(0f,1f)*.7f+.3f*d;m.disc=.18f*rim;m.old=.9f*exp(-d*9f);m.young=1.5f
            }
            Form.PINWHEEL->{
                val u=a-1.65f*ln(d+.10f)+warp*.42f
                val fifth=(.5f+.5f*cos(5*u)).pow(2.6f)
                // Never quite even: some arms reach further than others.
                val reach=.80f+.17f*sin(a*2f+1f)
                m.arm=fifth*(1f-soft(reach-.24f,reach+.06f,d+.06f*warp))*(1.25f-.6f*d)*soft(.04f,.20f,d)
                m.lane=soft(.72f,1f,.5f+.5f*cos(5*u+1.4f))*.8f;m.hue=.25f*(.5f+.5f*sin(5*u))+.75f*d
                m.disc=.12f*rim;m.old=exp(-d*9f);m.young=1.5f
            }
            Form.MERGER->{
                for(k in 0..1) {
                    val x=x*.80f;val y=y*.80f
                    val s=if(k==0)1f else -1f
                    val px=x-s*.155f;val py=y+s*.085f
                    // Both discs are already pulled out of shape towards each other.
                    val vx=px*.86f+py*.50f*s;val vy=(-px*.50f*s+py*.86f)*1.55f
                    val e=sqrt(vx*vx+vy*vy)/.34f
                    val b=atan2(vy,vx)
                    val w=(.5f+.5f*cos(2*(b-s*2.4f*ln(e+.12f))+warp*2f)).pow(1.6f)*(1f-soft(.70f,1.15f,e+.2f*warp))
                    if(w>m.arm) { m.arm=w;m.hue=if(k==0).15f+.3f*e else .95f-.3f*e }
                    m.old+=.95f*exp(-e*4.2f);m.disc+=.22f*bell(e,.8f)
                    var near=9f;var at=0
                    val tail=tails[k]
                    for(i in tail.indices) { val p=tail[i];val q=(x-p[0]-.03f*warp).pow(2)+(y-p[1]+.03f*warp).pow(2);if(q<near) { near=q;at=i } }
                    val f=at/(tail.size-1f)
                    val t=bell(sqrt(near),tail[at][2])*(1f-.72f*f)*soft(.0f,.12f,f)*(1f-soft(.9f,1f,f))
                    if(t>m.arm) { m.arm=t;m.hue=if(k==0).30f else .75f }
                }
                m.lane=.7f*soft(.6f,.9f,n.ridge(x*4f+warp,y*4f,6f,2))*(1f-soft(.3f,.55f,d));m.young=1.4f
            }
            Form.BEACON->{
                // Along and across the beams, which leave the disc at a right angle.
                val u=x*.50f-y*.866f;val v=x*.866f+y*.50f
                val z=abs(u)
                val wide=.018f+.10f*z*z+.012f*warp
                val beam=bell(v+.030f*sin(z*9f+warp*2f)*z,wide)*soft(.05f,.14f,z)*(1f-soft(.62f,.95f,z))
                val knot=.62f+.38f*cos(z*31f+warp*3f)
                // Far out each beam runs into the gas between the galaxies and swells up.
                val qx=(z-.72f)/.20f;val qy=v/.27f
                val lobe=sqrt(qx*qx+qy*qy)+.35f*n.cloud(x*4.4f,y*4.4f,7f,3)
                val swell=bell(lobe-.72f,.33f)*.62f+.20f*(1f-soft(.6f,1.1f,lobe))
                val e=sqrt((v/.40f).pow(2)+(u/.125f).pow(2))
                val b=atan2(u/.125f,v/.40f)
                val disc=(1f-soft(.72f,1.02f,e))*(.55f+.45f*cos(2*(b-2.6f*ln(e+.1f))+warp))
                m.arm=max(max(beam*knot*1.25f,swell),disc);m.hue=if(disc>=swell && disc>beam).2f+.3f*e else if(beam>swell).62f else .95f
                m.disc=.25f*bell(e,.8f);m.old=exp(-d*8f)+.35f*beam;m.lane=.6f*bell(e-.82f,.10f)*soft(0f,.02f,u);m.young=.8f
            }
            Form.POLAR->{
                val turned=.62f;val u=x*cos(turned)+y*sin(turned);val v=-x*sin(turned)+y*cos(turned)
                val lens=sqrt((u/.56f).pow(2)+(v/.135f).pow(2))
                val r=sqrt((v/.93f).pow(2)+(u/.34f).pow(2))
                val b=atan2(u/.34f,v/.93f)
                // The near half of the ring passes in front of the lens, the far half behind it.
                val front=soft(-.03f,.05f,u)
                val behind=1f-.92f*(1f-front)*(1f-soft(.45f,1.05f,lens))
                val strand=.60f+.40f*cos(3*b+r*20f+warp*2f)
                val ring=(bell(r-.80f+.05f*warp,.15f)*(.55f+.65f*strand)+.30f*bell(r-.52f,.05f)*strand)*(1f-soft(.92f,1.03f,r))*behind
                m.gx=x*1.15f+.4f;m.gy=y*1.15f
                m.arm=ring*1.15f;m.hue=.2f+.7f*(.5f+.5f*sin(b+.8f));m.disc=.26f*(1f-soft(.7f,1f,r))*behind+.95f*exp(-lens*1.7f)
                m.old=1.0f*exp(-lens*3f);m.lane=.9f*bell(r-.80f,.05f)*front*(1f-soft(.5f,1f,lens));m.young=1.3f
            }
        }
    }
    private fun lerp(a:Float,b:Float,k:Float)=a+(b-a)*k

    /** Paints a galaxy and finds a place for each of its [count] stars. Large ones get a finer picture. */
    fun paint(form:Form,tone:Color,count:Int):Island {
        val w=(220+16*sqrt(count.toFloat())).roundToInt().coerceIn(240,520)
        val seed=form.ordinal*7+3
        val n=Noise(seed*31+5)
        val kin=family(tone)
        // From the shadows of the subject's colour through the colour itself to its lighter neighbours.
        val hsv=FloatArray(3).also { android.graphics.Color.colorToHSV(tone.toArgb(),it) }
        val scale=when {
            // Bronze keeps to its pale side, or it would pass for orange.
            hsv[1]<.5f && hsv[2]<.8f->listOf(kin[6],lerp(kin[2],tone,.6f),tone,tone,lerp(tone,kin[4],.4f),kin[4])
            // Thin yellow gas would look olive in front of the dark. There the neighbours towards orange take over.
            hsv[0] in 40f..64f->listOf(kin[6],kin[2],kin[2],lerp(kin[2],tone,.5f),tone,kin[1])
            // Orange must not run into the gold of its neighbour.
            hsv[0] in 18f..40f->listOf(kin[6],kin[2],tone,tone,tone,lerp(tone,kin[1],.4f))
            else->listOf(kin[6],kin[2],tone,tone,kin[1],kin[5])
        }
        fun hue(k:Float):Color { val at=k.coerceIn(0f,.9999f)*(scale.size-1);val i=at.toInt();return lerp(scale[i],scale[i+1],at-i) }
        // Mixing colours is slow, so the whole scale is mixed once, from thin gas in its full colour to dense pale gas.
        val steps=64;val pales=16
        val mix=FloatArray(steps*pales*3)
        for(p in 0 until pales)for(k in 0 until steps) {
            val c=lerp(hue((k+.5f)/steps),kin[4],p*.66f/(pales-1));val at=(p*steps+k)*3
            mix[at]=c.red;mix[at+1]=c.green;mix[at+2]=c.blue
        }
        val ember=lerp(Color(0xffffe9c8),lerp(tone,kin[4],.35f),.55f)
        val young=lerp(kin[5],Color.White,.42f)
        val red=FloatArray(w*w);val green=FloatArray(w*w);val blue=FloatArray(w*w);val body=FloatArray(w*w)
        val m=Matter()
        for(j in 0 until w)for(i in 0 until w) {
            val x=(i+.5f)/w*2-1;val y=(j+.5f)/w*2-1
            val d=sqrt(x*x+y*y)
            if(d>=1f)continue
            shape(form,n,x,y,m)
            val solid=m.arm+m.disc+m.old
            if(solid<.02f)continue
            // Runs out without a visible end.
            val out=soft(.02f,.09f,solid)
            val gas=soft(-.38f,.52f,n.cloud(m.gx*5.6f,m.gy*5.6f,1f,4))
            val thread=n.ridge(m.gx*4.6f,m.gy*4.6f,9f,2)
            val edge=(1f-soft(.84f,1f,d))*out
            val shine=(m.arm*(.26f+1.0f*gas)+m.disc*(.5f+.8f*gas))*edge
            val knot=soft(.36f,.72f,n.at(x*14f,y*14f,4f))*m.arm*m.young*edge*.62f
            val cut=1f-.80f*(m.lane*soft(.25f,.75f,thread)).coerceIn(0f,1f)*soft(.05f,.2f,d)
            // Dense gas turns pale, thin gas keeps the full colour.
            val from=(((m.arm*gas*gas).coerceIn(0f,1f)*(pales-1)).roundToInt()*steps+((m.hue*.72f+.30f*gas).coerceIn(0f,.999f)*steps).toInt())*3
            val old=m.old*edge
            val at=j*w+i
            red[at]=(mix[from]*shine+young.red*knot+ember.red*old)*cut
            green[at]=(mix[from+1]*shine+young.green*knot+ember.green*old)*cut
            blue[at]=(mix[from+2]*shine+young.blue*knot+ember.blue*old)*cut
            body[at]=(m.arm*(.35f+.65f*gas)*cut+.16f*m.disc)*edge*soft(.06f,.15f,d)
        }
        // Where along the sum of all brightness a random number falls decides the place of a star.
        val sum=FloatArray(w*w)
        var all=0f
        for(k in sum.indices) { all+=body[k]*body[k];sum[k]=all }
        val rnd=Random(seed*17L+count)
        fun place():Int { val k=java.util.Arrays.binarySearch(sum,rnd.nextFloat()*all);return (if(k<0)-k-1 else k).coerceAtMost(sum.size-1) }
        // The countless small ones that are nobody's term.
        val c=lerp(kin[4],Color.White,.35f)
        repeat(w*5) {
            val k=place()
            val i=k%w;val j=k/w
            if(i in 1..w-2 && j in 1..w-2) {
                val on=.05f+.50f*rnd.nextFloat().let { it*it*it }
                fun put(at:Int,s:Float) { red[at]+=c.red*s;green[at]+=c.green*s;blue[at]+=c.blue*s }
                put(k,on);if(on>.35f)for(at in intArrayOf(k-1,k+1,k-w,k+w))put(at,on*.3f)
            }
        }
        // How bright it is becomes how solid it is, so the sky shows through.
        val px=IntArray(w*w) { k->
            val top=max(red[k],max(green[k],blue[k]))
            fun part(v:Float)=(v/top*255f+.5f).toInt().coerceIn(0,255)
            if(top<=.004f)0 else ((1f-exp(-1.9f*top))*255f+.5f).toInt().shl(24) or part(red[k]).shl(16) or part(green[k]).shl(8) or part(blue[k])
        }
        // Of a few places the one furthest from all others wins, so the stars never clump.
        val spots=FloatArray(2*count)
        for(s in 0 until count) {
            var best=-1f
            repeat(7) {
                val k=place()
                val x=(k%w+rnd.nextFloat())/w*2-1;val y=(k/w+rnd.nextFloat())/w*2-1
                var near=9f
                for(o in 0 until s) { val dx=spots[2*o]-x;val dy=spots[2*o+1]-y;near=min(near,dx*dx+dy*dy) }
                if(near>best) { best=near;spots[2*s]=x;spots[2*s+1]=y }
            }
        }
        val order=(0 until count).sortedBy { spots[2*it]*spots[2*it]+spots[2*it+1]*spots[2*it+1] }
        val sorted=FloatArray(2*count) { spots[2*order[it/2]+it%2] }
        return Island(Bitmap.createBitmap(px,w,w,Bitmap.Config.ARGB_8888).asImageBitmap(),sorted)
    }
}
