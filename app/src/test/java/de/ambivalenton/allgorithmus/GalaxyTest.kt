package de.ambivalenton.allgorithmus

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-port-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GalaxyTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    init { Globes.bakeAtOnce=true }
    /** The number of terms of each subject in the bundled catalog. */
    private val counts=mapOf("WiSo" to 358,"BWL" to 218,"Projekte" to 215,"IT-Arbeitsplatz" to 180,"Beschaffung" to 179,"IT-Sicherheit" to 155,
        "Netzwerke" to 153,"Prozesse" to 150,"Digitalisierung" to 134,"Datenbanken" to 129,"Software" to 92,"Marketing" to 86,"Datenanalyse" to 73)
    private fun cluster(name:String,stars:FloatArray)=Cluster(name,stars,Mastery(),stars.indices.map { "$name-$it" })
    private fun picture(name:String,w:Int,h:Int,draw:DrawScope.()->Unit):Bitmap {
        val b=ImageBitmap(w,h)
        CanvasDrawScope().draw(Density(2f),LayoutDirection.Ltr,Canvas(b),Size(w.toFloat(),h.toFloat())) { drawRect(Deep);draw() }
        val out=b.asAndroidBitmap()
        File("build/screens").mkdirs()
        File("build/screens/$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG,100,it) }
        return out
    }

    /** Every subject has a colour that cannot be taken for another one, and is readable on the dark sky. */
    @Test fun everySubjectHasAColourOfItsOwn() {
        val lab=Subject.entries.map { it to it.color.convert(ColorSpaces.Oklab) }
        for((i,a) in lab.withIndex()) {
            for(b in lab.drop(i+1)) {
                val d=sqrt((a.second.red-b.second.red).pow(2)+(a.second.green-b.second.green).pow(2)+(a.second.blue-b.second.blue).pow(2))
                check(d>.108f) { "${a.first} und ${b.first} sind zu ähnlich: $d" }
            }
            val contrast=(a.first.color.luminance()+.05f)/(Deep.luminance()+.05f)
            check(contrast>4.5f) { "${a.first}: Kontrast $contrast" }
        }
    }

    /** Thirteen subjects, thirteen kinds of galaxies, each in the colour of its subject with all its stars inside. */
    @Test fun everySubjectIsAGalaxyOfItsOwnKind() {
        check(Subject.entries.map { Form.of(it.title) }.toSet().size==Subject.entries.size)
        for(s in Subject.entries) {
            val n=counts.getValue(s.title)
            val island=Islands.paint(Form.of(s.title),s.color,n)
            check(island.places.size==2*n)
            val far=List(n) { hypot(island.places[2*it],island.places[2*it+1]) }
            check(far.max()<1f && far==far.sorted()) { "${s.title}: Sterne außerhalb" }
            // The mean colour of the gas stays near the colour of the subject.
            var red=0f;var green=0f;var blue=0f
            for(b in island.gas.map { it.asAndroidBitmap() })for(y in 0 until b.height step 3)for(x in 0 until b.width step 3) { val c=Color(b.getPixel(x,y));red+=c.red*c.alpha;green+=c.green*c.alpha;blue+=c.blue*c.alpha }
            val top=max(red,max(green,blue))
            fun hue(c:Color)=FloatArray(3).also { android.graphics.Color.colorToHSV(c.toArgb(),it) }[0]
            val off=abs((hue(Color(red/top,green/top,blue/top))-hue(s.color)+540f).mod(360f)-180f)
            check(off<24f) { "${s.title}: Farbton $off Grad daneben" }
        }
    }

    /** Every galaxy turns about its axis. Stars stay on their disc: on the screen each one runs along its own ellipse. */
    @Test fun everyGalaxyTurns() {
        val pen=StarPen()
        for(form in Form.entries)check(form.sheets.any { it.way!=0f }) { form.name }
        val names=counts.keys.toList()
        val cell=300
        val shots=List(5) { k-> picture("Galaxien-Drehung-$k",cell*5,cell*3) { names.forEachIndexed { i,name->
            galaxy(GalaxyArt(FloatArray(counts.getValue(name)) { if(hash(it,3)<.4f)1f else 0f },subjectColor(name),Form.of(name)),pen,Offset(cell*(i%5+.5f),cell*(i/5+.5f)),cell*.47f,3f+k*5f) } } }
        for(i in names.indices) {
            var moved=0
            for(y in 0 until cell step 2)for(x in 0 until cell step 2) {
                val a=Color(shots[0].getPixel(cell*(i%5)+x,cell*(i/5)+y));val b=Color(shots[1].getPixel(cell*(i%5)+x,cell*(i/5)+y))
                if(abs(a.red-b.red)+abs(a.green-b.green)+abs(a.blue-b.blue)>.12f)moved++
            }
            check(moved>cell*cell/4/40) { "${names[i]} steht still: $moved" }
        }
    }

    /** Larger subjects are larger galaxies, and no galaxy lies on the name of another one, on any phone. */
    @Test fun galaxiesKeepTheirDistance() {
        check(span(358)>1.9f*span(92))
        for((w,h) in listOf(320f to 420f,390f to 640f,411f to 700f,640f to 900f))for(turn in 0..12) {
            val names=counts.keys.toList().let { it.drop(turn)+it.take(turn) }
            val label=28f
            val (spots,length)=moor(names.map { cluster(it,FloatArray(counts.getValue(it))) },w,min(w*.84f,h*.52f),label,14f)
            check(length<h*6.2f) { "$w x $h: $length" }
            check(spots.zipWithNext().all { (a,b)->b.y>a.y })
            for((i,a) in spots.withIndex()) {
                check(a.x-a.reach>=-1f && a.x+a.reach<=w+1f)
                for((j,b) in spots.withIndex())if(i!=j) {
                    // The name of a, a line below its picture, against the ellipse of b.
                    val y=a.y+a.half+label*.4f
                    for(k in -2..2) { val dx=(a.x+k*22f-b.x)/(b.reach*.86f);val dy=(y-b.y)/(b.half*.86f);check(dx*dx+dy*dy>1f) { "$w x $h: ${names[i]} liegt unter ${names[j]}" } }
                }
            }
        }
    }

    /** A star is lit once in front of the learner, and again after it had faded. */
    @Test fun newStarsAreLitOnce() {
        val memory=Kindled(RuntimeEnvironment.getApplication().getSharedPreferences("probe",Context.MODE_PRIVATE))
        val first=cluster("BWL",floatArrayOf(1f,.4f,0f))
        check(memory.fresh(first)==setOf(0))
        memory.keep(first)
        check(memory.fresh(first).isEmpty())
        val more=cluster("BWL",floatArrayOf(.5f,1f,1f))
        check(memory.fresh(more)==setOf(1,2))
        memory.keep(more)
        check(memory.fresh(cluster("BWL",floatArrayOf(1f,1f,1f)))==setOf(0))
    }

    /** With every term the galaxy gets brighter: untouched, a third, everything. And the moment the stars are lit. */
    @Test fun learningLightsTheGalaxy() {
        val pen=StarPen()
        fun light(b:Bitmap,x0:Int,y0:Int,n:Int):Double { var s=0.0;for(y in y0 until y0+n step 3)for(x in x0 until x0+n step 3)s+=Color(b.getPixel(x,y)).luminance();return s }
        val cell=400
        val names=counts.keys.toList()
        val sheets=listOf(0f,.35f,1f).map { part->
            picture("Galaxien-${(part*100).roundToInt()}",cell*4,cell*4) {
                names.forEachIndexed { i,name->
                    val stars=FloatArray(counts.getValue(name)) { if(hash(it,3)<part)1f else if(part>0f && hash(it,5)<.2f).5f else 0f }
                    galaxy(GalaxyArt(stars,subjectColor(name),Form.of(name)),pen,Offset(cell*(i%4+.5f),cell*(i/4+.5f)),cell*.47f,3f)
                }
            }
        }
        for(i in names.indices) {
            val at=sheets.map { light(it,cell*(i%4),cell*(i/4),cell) }
            check(at[0]<at[1] && at[1]<at[2]) { "${names[i]}: $at" }
        }
        picture("Galaxien-Zuendung",600*3,600*2) {
            for(i in 0..5) {
                val stars=FloatArray(153) { if(hash(it,3)<.3f)1f else 0f }
                val fresh=stars.indices.filter { stars[it]>0f && hash(it,8)<.35f }.toSet()
                galaxy(GalaxyArt(stars,subjectColor("Netzwerke"),Form.of("Netzwerke"),fresh),pen,Offset(600*(i%3+.5f),600*(i/3+.5f)),285f,3f+i*.4f,1f,i/5f)
            }
        }
    }

    /** The map as it opens, lights the new stars and glides past. Written as single frames with STAGE_FILM, otherwise only a few steps. */
    @Test fun theMapComesAlive() {
        val film=System.getenv("STAGE_FILM")!=null
        val part=mapOf("Netzwerke" to .5f,"BWL" to .35f,"Software" to .9f,"IT-Sicherheit" to .4f,"Marketing" to .6f,"WiSo" to .25f,"Prozesse" to .5f)
        val fields=counts.map { (name,n)->cluster(name,FloatArray(n) { if(hash(it,7)<(part[name] ?: .15f))1f else 0f }) }.sortedBy { listOf("BWL","Netzwerke","Software").indexOf(it.subject).let { i->if(i<0)9 else i } }
        val sky=ui.activity.getSharedPreferences("sky",Context.MODE_PRIVATE)
        sky.edit().clear().commit()
        // Most stars have been seen before, a few in each galaxy are new.
        val memory=Kindled(sky)
        for(c in fields)memory.keep(Cluster(c.subject,FloatArray(c.stars.size) { if(it%5==1)0f else c.stars[it] },Mastery(),c.terms))
        ui.mainClock.autoAdvance=false
        val scroll=ScrollState(0)
        var go by mutableStateOf(false)
        ui.runOnUiThread { ui.activity.setContent { val deck=LocalView.current.let { x->remember { SoundDeck(x) } };CompositionLocalProvider(LocalSound provides deck) { SpaceTheme(Look.DARK,false) {
            LaunchedEffect(go) { if(go)scroll.animateScrollTo(scroll.maxValue,tween(6500)) }
            Column(Modifier.fillMaxSize().padding(top=10.dp)) { GalaxyField(fields,scroll) { _,_-> } }
        } } } }
        val folder=File("build/film-galaxien").also { it.deleteRecursively();it.mkdirs() }
        for(i in 0 until if(film)380 else 24) {
            ui.mainClock.advanceTimeBy(if(film)32 else 260)
            if(i==if(film)125 else 14)ui.runOnUiThread { go=true }
            if(!film && i%6!=5)continue
            ui.runOnUiThread {
                val view=ui.activity.window.decorView
                val b=Bitmap.createBitmap(view.width,view.height,Bitmap.Config.ARGB_8888)
                view.draw(android.graphics.Canvas(b))
                File(folder,"%04d.jpg".format(i)).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG,93,it) }
                b.recycle()
            }
        }
        // What has been lit is remembered.
        check(memory.fresh(fields.first()).isEmpty())
        check(scroll.value>0)
    }
}
