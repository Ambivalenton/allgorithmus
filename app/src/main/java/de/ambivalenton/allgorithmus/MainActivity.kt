@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package de.ambivalenton.allgorithmus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.*
import androidx.compose.ui.composed
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.geometry.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin

class MainActivity:ComponentActivity() {
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        setContent { SoundEnvironment { Allgorithmus() } }
    }
}

fun number(v:BigInteger):String {
    val digits=v.toString()
    return if(digits.length>12)digits.take(1)+","+digits.substring(1,4)+" × 10^"+(digits.length-1)
    else NumberFormat.getIntegerInstance(Locale.GERMANY).format(v)
}
fun number(x:Double)=number(thrust(x))
/** Short form for tight spaces: 1,2 Tsd., 3,4 Mio. From a million on it is the form that stands on the worlds. */
fun short(x:Double):String {
    val f=NumberFormat.getNumberInstance(Locale.GERMANY).apply { maximumFractionDigits=1 }
    return when {
        x>=1e6->worldly(x)
        x>=1e4->f.format(x/1e3)+" Tsd."
        else->number(x)
    }
}
val digits=TextStyle(fontFamily=Prose,fontFeatureSettings="tnum")
/** Numbers that count are instrument readouts: a monospaced face keeps every digit the same width, so nothing jumps. */
val numerals=TextStyle(fontFamily=Mono,fontFeatureSettings="tnum")
private val bright @Composable get()=Night.luminance()>.5f

/**
 * Headings in the soft serif; long words shrink instead of breaking in the middle.
 * Sentences such as questions stay in the text face, where they read best.
 */
/**
 * German syllables for the rare word that is longer than its line: soft hyphens (U+00AD) go between syllables,
 * so "Taschenrechner" breaks as "Ta-schen-rech-ner" instead of after an arbitrary letter. Consonant groups such as
 * "sch", "ch" and "ck" stay together and the last consonant of a cluster starts the next syllable.
 */
internal fun syllables(word:String):String {
    if(word.length<7)return word
    val vowel="aeiouäöüyAEIOUÄÖÜY"
    val units=ArrayList<String>()
    var i=0
    while(i<word.length) {
        val rest=word.substring(i).lowercase()
        val n=when {
            rest.startsWith("sch")->3
            listOf("ch","ck","ph","th","qu","ei","ie","au","eu","äu","ai").any { rest.startsWith(it) }->2
            else->1
        }
        units+=word.substring(i,i+n);i+=n
    }
    fun isVowel(u:String)=u[0] in vowel
    fun isLetter(u:String)=u[0].isLetter()
    val cuts=HashSet<Int>()
    var last=-1
    for((k,u) in units.withIndex()) {
        if(!isLetter(u)){ last=-1;continue }
        if(!isVowel(u))continue
        if(last>=0) {
            val consonants=k-last-1
            if(consonants>=1 && (last+1 until k).all { isLetter(units[it]) }) {
                // A consonant with l or r starts a German syllable together: Arbeits-platz, Be-trieb, Ma-schi-ne.
                val onset=units[k-1].lowercase()
                val before=units[k-2].lowercase()
                val pair=consonants>=2 && ((onset=="l" && before in setOf("p","b","k","g","f","sch")) ||
                    (onset=="r" && before in setOf("p","b","k","g","f","t","d","sch")))
                // The prefixes ver- and zer- stay whole before a vowel: Ver-ord-nung, not Ve-rord-nung.
                val prefix=consonants==1 && onset=="r" && k>=3 && units[k-2].lowercase()=="e" &&
                    units[k-3].lowercase() in setOf("v","z") && (k-3==0 || !isLetter(units[k-4]) || units[k-4].lowercase() !in setOf("a","e","i","o","u"))
                cuts+=if(prefix)k else if(pair)k-2 else k-1
            }
        }
        last=k
    }
    val out=StringBuilder()
    var done=0
    for((k,u) in units.withIndex()) {
        val left=done
        val right=word.length-done
        if(k in cuts && left>=2 && right>=2)out.append('\u00AD')
        out.append(u);done+=u.length
    }
    return out.toString()
}

/** Second halves of the compounds that name modules, goods and terms. */
private val compoundTails=listOf("diagramm","paradigma","prüfung","verwaltung","entwicklung","rechnung","sicherung","verarbeitung","forschung",
    "wertung","paket","kiste","börse","vertrag","verträge","modell","system","analyse","management","marketing","verfahren","kosten","ermittlung",
    "stellung","stellungen","software","preis","preise","leitung","prinzip","gesetz","protokoll","planung","vergleich","tabelle","programm","programmierung",
    "programming","bericht","betrieb","zeichen","schluss","kalkulation","strategie","fähigkeit","organisation","ordnung","wirtschaft","gesellschaft",
    "funktion","bereich","speicher","prozess","bedingungen","meldung","pflicht","leistung","kennung","gespräch","struktur","nummer","technik","bestand",
    "verzeichnis","zahlung","konzept","adresse","schutz","auftrag","aufgabe","aufgaben","datenbank","betrag","bildung","nachweis","forderung","forderungen",
    "wechsel","aufwand","ergebnis","kriterium","topologie","pyramide","matrix","gerechtigkeit","verteilung","beziehung","beziehungen","schreibung",
    "erfassung","gestaltung","auswahl","bewertung","optimierung","automatisierung","virtualisierung","verschlüsselung","freigabe","schnittstelle",
    "netzwerk","netzplan","dienste","kapital","finanzierung","abschreibung","lieferung","lieferant","versicherung","verordnung","vereinbarung","kontrolle",
    "stelle","stellen","kredit","konto","dienst","daten","rahmen","portal","anlage","quote","dauer")
    .sortedByDescending { it.length }
/** A long compound breaks at its seam, "Werkzeug-kiste", before any of its syllables: that reads best. */
internal fun seam(word:String):String {
    val tail=compoundTails.firstOrNull { word.endsWith(it) && word.length-it.length>=2 } ?: return word
    return word.dropLast(tail.length)+"\u00AD"+tail
}

/**
 * One size for a row of labels: the largest at which each of them fits into [room]. Labels that belong together
 * would look uneven if each one shrank on its own.
 */
@Composable fun evenSize(labels:List<String>,room:Dp,max:Float,min:Float,weight:FontWeight=FontWeight.SemiBold):androidx.compose.ui.unit.TextUnit {
    val measurer=androidx.compose.ui.text.rememberTextMeasurer()
    val width=with(androidx.compose.ui.platform.LocalDensity.current) { room.toPx() }
    val density=androidx.compose.ui.platform.LocalDensity.current
    return remember(labels,width,max,min,weight,density) {
        var size=max
        while(size>min && labels.any { measurer.measure(it,TextStyle(fontFamily=Prose,fontWeight=weight,fontSize=size.sp),softWrap=false,maxLines=1).size.width>width })size-=.25f
        size.sp
    }
}

/** As many of [parts] as fit on one line, joined by dots. Whole parts only: a cut word tells nothing. */
@Composable fun WholeParts(parts:List<String>,size:Float,color:Color=Haze,modifier:Modifier=Modifier,lead:String="")=BoxWithConstraints(modifier) {
    val measurer=androidx.compose.ui.text.rememberTextMeasurer()
    val style=LocalTextStyle.current.merge(TextStyle(fontSize=size.sp,lineHeight=(size*1.3f).sp))
    val shown=remember(parts,lead,constraints.maxWidth,style) {
        (parts.size downTo 2).firstOrNull { n->
            measurer.measure(lead+parts.take(n).joinToString(" · "),style,softWrap=false,maxLines=1).size.width<=constraints.maxWidth
        } ?: 1
    }
    Text(lead+parts.take(shown).joinToString(" · "),color=color,style=style,maxLines=1,overflow=TextOverflow.Ellipsis)
}

/**
 * Text for narrow places that never cuts a word in the middle. It shrinks from [max] towards [min] until its longest
 * word fits on one line; a word that is still too long gets soft hyphens between its syllables.
 */
@Composable fun FitWords(text:String,color:Color,max:Float,min:Float,lines:Int,modifier:Modifier=Modifier,weight:FontWeight=FontWeight.Medium,
    align:androidx.compose.ui.text.style.TextAlign=androidx.compose.ui.text.style.TextAlign.Start) {
    val measurer=androidx.compose.ui.text.rememberTextMeasurer()
    val base=LocalTextStyle.current.merge(TextStyle(fontFamily=Prose,fontWeight=weight))
    BoxWithConstraints(modifier) {
        val room=constraints.maxWidth
        val tall=constraints.maxHeight
        val (size,shown)=remember(text,room,tall,max,min,weight,base,lines) {
            fun widest(t:String,sp:Float):Int {
                val style=base.copy(fontSize=sp.sp)
                // Before a break stands a hyphen, and it needs room as well: otherwise the system tears the part apart once more.
                return t.replace("\u00AD","-\u00AD").split(' ','\n','\u00AD').flatMap { it.split(Regex("(?<=[-/])")) }.filter { it.isNotBlank() }
                    .maxOfOrNull { measurer.measure(it,style,softWrap=false,maxLines=1).size.width } ?: 0
            }
            fun fits(t:String,sp:Float):Boolean {
                val r=measurer.measure(t,base.copy(fontSize=sp.sp,lineHeight=(sp*1.2f).sp),
                    constraints=androidx.compose.ui.unit.Constraints(maxWidth=room))
                return r.lineCount<=lines && (constraints.maxHeight==androidx.compose.ui.unit.Constraints.Infinity || r.size.height<=constraints.maxHeight)
            }
            var sp=max
            // With a second line to spare a compound may break at its seam and keep its size.
            val soft=if(lines>1)text.split(' ').joinToString(" ") { if(widest(it,max)>room)seam(it) else it } else text
            while(sp>min && widest(soft,sp)>room)sp-=.5f
            val shown=if(widest(soft,sp)<=room)soft else text.split(' ').joinToString(" ") { syllables(it) }
            // Then the whole text has to fit its lines and its height; shrink a little more if it does not.
            while(sp>min && !fits(shown,sp))sp-=.5f
            if(!fits(shown,sp) && shown==soft)sp to text.split(' ').joinToString(" ") { syllables(it) } else sp to shown
        }
        Text(shown,Modifier.fillMaxWidth(),color=color,style=base.copy(fontSize=size.sp,lineHeight=(size*1.2f).sp,textAlign=align),
            maxLines=lines,overflow=TextOverflow.Ellipsis)
    }
}

@Composable fun Title(s:String,size:Int=30,color:Color=Milk,modifier:Modifier=Modifier,prose:Boolean=s.length>40,align:TextAlign=TextAlign.Start) {
    if(prose) {
        Text(s,modifier,color,fontSize=size.sp,lineHeight=(size*1.25f).sp,fontWeight=FontWeight.Bold,letterSpacing=(-size*.008).sp,fontFamily=Prose,textAlign=align)
        return
    }
    val px=size*.96f
    BasicText(s,modifier,TextStyle(color=color,fontFamily=Display,fontWeight=if(size>=24)FontWeight.Bold else FontWeight.SemiBold,
        fontSize=px.sp,lineHeight=(px*1.14f).sp,letterSpacing=(-px*.012f).sp,textAlign=align),
        maxLines=if(s.trim().contains(' '))2 else 1,autoSize=TextAutoSize.StepBased((px*.55f).sp,px.sp,.5.sp))
}
@Composable fun Copy(s:String,color:Color=Haze,size:Int=15,modifier:Modifier=Modifier,align:TextAlign?=null)=
    Text(s,modifier,color,fontSize=size.sp,lineHeight=(size+6).sp,textAlign=align)
/** A small heading in the reading face, written as a sentence: no capitals, no monospace. */
@Composable fun Label(s:String,color:Color=Iris,modifier:Modifier=Modifier) {
    Text(s,modifier,color,fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=17.sp,fontFamily=Prose)
}
/** One line that gets smaller before it would lose a letter, for places whose width depends on what stands beside. */
@Composable internal fun OneLine(s:String,size:Float,color:Color=Milk,modifier:Modifier=Modifier,weight:FontWeight=FontWeight.Medium,min:Float=size*.6f,
    style:TextStyle=TextStyle(fontFamily=Prose))=
    BasicText(s,modifier,LocalTextStyle.current.merge(style).merge(TextStyle(color=color,fontWeight=weight,fontSize=size.sp,lineHeight=(size*1.25f).sp)),
        maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(min.sp,size.sp,.25.sp))
/** Numbers keep their width while they count, so nothing jumps. A long one, such as an IPv6 address, shrinks to its line. */
@Composable fun Digit(s:String,size:Int=20,color:Color=Milk,modifier:Modifier=Modifier)=
    OneLine(s,size*.86f,color,modifier,FontWeight.Bold,size*.4f,numerals.copy(letterSpacing=(-size*.03f).sp))
@Composable fun Pill(s:String,color:Color,modifier:Modifier=Modifier,filled:Boolean=false) {
    val shape=RoundedCornerShape(8.dp)
    Text(s,modifier.clip(shape).background(if(filled)Brush.verticalGradient(listOf(lerp(color,Color.White,.18f),color))
        else SolidColor(color.copy(.14f))).border(1.dp,color.copy(if(filled)0f else .32f),shape).padding(horizontal=9.dp,vertical=3.dp),
        if(filled)Ink else color,fontSize=12.5.sp,lineHeight=15.sp,fontWeight=FontWeight.SemiBold,fontFamily=Prose,maxLines=1)
}

/**
 * Press feedback for everything that can be tapped: the element squashes a little and springs back with a small
 * overshoot. Together with the ripple, a tap feels like pressing something soft.
 */
fun Modifier.springy(source:InteractionSource,enabled:Boolean=true):Modifier=composed {
    val pressed by source.collectIsPressedAsState()
    val calm=LocalCalm.current
    val k by animateFloatAsState(if(pressed && enabled)1f else 0f,if(calm)snap() else spring(.36f,560f),label="Feder")
    graphicsLayer { scaleX=1f-.04f*k;scaleY=1f-.06f*k }
}

/**
 * The game button: a small living nebula. Its edge moves in slow waves, coloured gas drifts through it and a press
 * makes the liquid slosh. The label stays as written, light on a dark core: a calm sentence, no shouting capitals.
 */
@Composable fun Action(label:String,ready:Boolean=true,tint:Color=Iris,icon:Int=3,modifier:Modifier=Modifier,centred:Boolean=false,click:()->Unit) {
    val sound=LocalSound.current
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(ready,colors,modifier.fillMaxWidth(),seed=seedOf(label),
        semantics={ text=androidx.compose.ui.text.AnnotatedString(label);role=Role.Button;if(!ready)disabled() },
        onClick={ if(icon==23)sound.cue(Cue.START);click() }) { ink->
        BasicText(label,Modifier.weight(1f),TextStyle(color=ink,fontFamily=Prose,fontWeight=FontWeight.ExtraBold,
            fontSize=18.sp,letterSpacing=.1.sp,shadow=NebulaShadow,textAlign=if(centred)TextAlign.Center else TextAlign.Start),maxLines=1,softWrap=false,autoSize=TextAutoSize.StepBased(9.sp,18.sp,.5.sp))
        if(icon>=0)Glyph(icon,ink)
    }
}
/** A round nebula beside the main button, for example to swap a card. */
@Composable fun KeyButton(icon:Int,desc:String,tint:Color=Iris,ready:Boolean=true,badge:String?=null,modifier:Modifier=Modifier,click:()->Unit) {
    val sound=LocalSound.current
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(ready,colors,modifier,corner=30.dp,amp=2.2.dp,seed=seedOf(desc),minWidth=62.dp,
        pad=PaddingValues(horizontal=14.dp),gap=5.dp,
        semantics={ contentDescription=desc;role=Role.Button;if(!ready)disabled() },
        onClick={
            sound.cue(when(icon) {
                G.SWAP->Cue.SWAP
                G.DICE->Cue.REROLL
                G.BACK->Cue.PAGE_BACK
                21->Cue.HINT
                else->Cue.TAP
            })
            click()
        }) { ink->
        Glyph(icon,ink,Modifier.size(20.dp))
        if(badge!=null)Text(badge,color=ink,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=14.sp)
    }
}
/** Secondary action: a quieter nebula, so it never competes with the main button. */
@Composable fun Ghost(label:String,icon:Int,tint:Color=Iris,ready:Boolean=true,modifier:Modifier=Modifier,trail:String?=null,note:String?=null,click:()->Unit) {
    val fx=LocalSound.current
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(ready,colors,modifier.fillMaxWidth(),energy=.5f,veil=.12f,corner=22.dp,amp=1.8.dp,glow=false,seed=seedOf(label),minHeight=52.dp,
        pad=PaddingValues(horizontal=18.dp,vertical=10.dp),
        semantics={ text=androidx.compose.ui.text.AnnotatedString(listOfNotNull(label,note,trail).joinToString(", "));role=Role.Button;if(!ready)disabled() },
        onClick={ fx.cue(Cue.TAP);click() }) { ink->
        Glyph(icon,lerp(colors[0],Color.White,.35f),Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(label,color=ink,fontWeight=FontWeight.SemiBold,fontFamily=Prose,fontSize=15.sp,lineHeight=19.sp,style=TextStyle(shadow=NebulaShadow))
            if(note!=null)Text(note,color=ink.copy(.78f),fontSize=12.sp,lineHeight=16.sp)
        }
        if(trail!=null)Text(trail,color=lerp(colors[0],Color.White,.45f),style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=13.sp)
    }
}
/** The length of a slider, counted in stations of its [Flow]. */
private const val SLIDE=3f
/**
 * A slider whose filled track is a band of nebula and whose thumb is a glowing orb. The orb is liquid: it draws long
 * when it is pulled and is compressed when it stops. While it moves, a short trail of
 * sparks follows the orb and fades as soon as the hand rests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun NebulaSlider(value:Float,onChange:(Float)->Unit,range:ClosedFloatingPointRange<Float>,steps:Int,tint:Color,modifier:Modifier=Modifier) {
    val colors=remember(tint) { nebulaOf(tint) }
    val calm=LocalCalm.current
    val source=remember { MutableInteractionSource() }
    val dragged by source.collectIsDraggedAsState()
    val pressed by source.collectIsPressedAsState()
    val grow by animateFloatAsState(if(dragged || pressed)1f else 0f,if(calm)snap() else spring(.5f,500f),label="Regler")
    val wake=remember { Animatable(value) }
    LaunchedEffect(value,calm) { if(calm)wake.snapTo(value) else wake.animateTo(value,tween(560,easing=FastOutSlowInEasing)) }
    val clock=LocalNebula.current
    val groove=Haze.copy(.14f)
    val span=(range.endInclusive-range.start).coerceAtLeast(1e-6f)
    val at by rememberUpdatedState(((value-range.start)/span).coerceIn(0f,1f)*SLIDE)
    val body=rememberFlow({ at },{ dragged })
    val pen=remember { FlowPen() }
    Slider(value,onChange,modifier,interactionSource=source,steps=steps,valueRange=range,
        // The orb is drawn with the track, where it can lag behind the finger and change its shape.
        thumb={ Box(Modifier.size(28.dp)) },
        track={ _->
            Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                val f=body.place/SLIDE
                val x=size.width*f
                val t=clock.value+29*.37f
                val pressed=giveIn(body.squash,-.26f,.22f)
                val orb=28.dp.toPx()*(1f+.22f*grow)
                val w=orb*(1f+pressed+1.1f*abs(body.lead))
                val h=orb/(1f+.42f*abs(body.lead)+.8f*pressed)
                outline(pen.shell,pen.points,size,8.dp.toPx(),0f,0f,0) { swell(it,size,x,orb,(giveIn(body.bulge,-.35f,1.2f)+.5f*grow)*4.dp.toPx()) }
                drawPath(pen.shell,groove)
                inset(0f,0f,size.width-x.coerceIn(size.width*.05f,size.width),0f) {
                    outline(pen.drop,pen.points,size,8.dp.toPx(),1.dp.toPx(),t,29)
                    fluidBody(pen.drop,colors,t,.95f,0f,29,null,core=true,glow=false,gas=pen.gas)
                }
                // The comet tail: sparks between where the orb was a moment ago and where it is now.
                val tail=size.width*((wake.value-range.start)/span).coerceIn(0f,1f)
                if(abs(x-tail)>2f)for(k in 0 until 8) {
                    val y=size.height/2+sin(clock.value*7f+k*1.3f)*2.dp.toPx()
                    drawCircle(lerp(colors[1],Color.White,.35f).copy(.75f*(1f-k/8f)),(2.8f-.25f*k).dp.toPx(),Offset(x+(tail-x)*k/7f,y))
                }
                withTransform({ translate(x-orb/2,(size.height-orb)/2);scale(w/orb,h/orb,Offset(orb/2,orb/2)) }) {
                    inset(0f,0f,size.width-orb,size.height-orb) { orb(colors[0],true) }
                }
            }
        })
}

/** A small nebula for switches inside a screen, such as "Selbst schreiben". */
@Composable fun NebulaChip(label:String,tint:Color=Iris,modifier:Modifier=Modifier,click:()->Unit) {
    val fx=LocalSound.current
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(true,colors,modifier,energy=.55f,veil=.1f,corner=16.dp,amp=1.4.dp,glow=false,seed=seedOf(label),minHeight=40.dp,
        pad=PaddingValues(horizontal=14.dp,vertical=6.dp),
        semantics={ text=androidx.compose.ui.text.AnnotatedString(label);role=Role.Button },
        onClick={ fx.cue(Cue.TAP);click() }) { ink->
        Text(label,color=ink,fontWeight=FontWeight.SemiBold,fontSize=13.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
    }
}
/** Round liquid key for secondary actions: a small, quieter drop of nebula that lights up when it is on. */
@Composable fun Knob(i:Int,desc:String,tint:Color=Milk,on:Boolean=false,click:()->Unit) {
    val sound=LocalSound.current
    // Switching on makes the sign hop out of its drop once.
    val calm=LocalCalm.current
    val clock=LocalNebula.current
    val hop=remember { Animatable(0f) }
    var was by remember { mutableStateOf(on) }
    LaunchedEffect(on) { if(on && !was && !calm) { hop.animateTo(1f,tween(130,easing=FastOutSlowInEasing));hop.animateTo(0f,spring(.32f,520f)) };was=on }
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(true,colors,Modifier.size(48.dp),energy=if(on)1f else .5f,veil=if(on).05f else .16f,corner=24.dp,amp=1.6.dp,glow=on,
        seed=seedOf(desc),minHeight=48.dp,pad=PaddingValues(0.dp),
        semantics={ contentDescription=desc;role=Role.Button;if(on)selected=true },
        onClick={ sound.cue(if(i==9) { if(on)Cue.UNCHOOSE else Cue.BOOKMARK } else Cue.TAP);click() }) { ink->
        Canvas(Modifier.size(22.dp).graphicsLayer { translationY=-9.dp.toPx()*hop.value;rotationZ=-14f*hop.value;scaleX=1f+.18f*hop.value;scaleY=scaleX }) {
            livingSign(i,ink,if(calm)0f else clock.value)
        }
    }
}
/** Glass panel. A tint colours the glass; the border picks up the tint. */
@Composable fun Tile(modifier:Modifier=Modifier,tint:Color=Panel,pad:Int=18,content:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(24.dp)
    val glass=tint==Panel
    Column(modifier.fillMaxWidth().clip(shape).background(GlassFill).background(if(glass)Color.Transparent else tint)
        .then(if(glass)Modifier else Modifier.border(1.dp,SolidColor(tint.copy((tint.alpha*2.6f).coerceIn(.18f,.5f))),shape))
        .padding(pad.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
}
@Composable fun Screen(bottom:Int=28,content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().softScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,top=10.dp,bottom=bottom.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
}
/**
 * Scrolling content that fades out where it goes on, instead of being cut through the middle of a line. While
 * everything fits, nothing is drawn differently.
 */
fun Modifier.softScroll(scroll:ScrollState,edge:Dp=22.dp)=graphicsLayer {
    compositingStrategy=if(scroll.canScrollForward || scroll.canScrollBackward)CompositingStrategy.Offscreen else CompositingStrategy.Auto
}.drawWithContent {
    drawContent()
    val e=minOf(edge.toPx(),size.height/4)
    if(scroll.canScrollForward)drawRect(Brush.verticalGradient(listOf(Color.Black,Color.Transparent),size.height-e,size.height),
        Offset(0f,size.height-e),Size(size.width,e),blendMode=BlendMode.DstIn)
    if(scroll.canScrollBackward)drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color.Black),0f,e),size=Size(size.width,e),blendMode=BlendMode.DstIn)
}.verticalScroll(scroll)
/** Lets a child reach past the side padding of its screen, for skies and maps that should run edge to edge. */
fun Modifier.bleed(x:Dp)=layout { measurable,constraints->
    val extra=(2*x).roundToPx()
    val width=constraints.maxWidth+extra
    val placeable=measurable.measure(constraints.copy(minWidth=width,maxWidth=width))
    layout(constraints.maxWidth,placeable.height) { placeable.place(-extra/2,0) }
}
@Composable fun Line(modifier:Modifier=Modifier,body:@Composable RowScope.()->Unit) {
    Row(modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically,content=body)
}
@Composable fun Fold(label:String,hint:String="",initial:Boolean=false,children:@Composable ColumnScope.()->Unit) {
    var open by rememberSaveable { mutableStateOf(initial) }
    Fold(label,hint,open,{open=!open},children)
}
@Composable internal fun Fold(label:String,hint:String,open:Boolean,onToggle:()->Unit,children:@Composable ColumnScope.()->Unit) {
    val shape by animateDpAsState(if(open)24.dp else 30.dp,spring(.7f,440f),label="Menü")
    val turn by animateFloatAsState(if(open)180f else 0f,spring(.58f,380f),label="Pfeil")
    val fx=LocalSound.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(shape)).background(GlassFill).border(1.dp,Hairline,RoundedCornerShape(shape))) {
        Line(Modifier.clickable { fx.flip(!open);onToggle() }.heightIn(min=58.dp).padding(horizontal=18.dp,vertical=10.dp)) {
            Column(Modifier.weight(1f)) {
                Title(label,17)
                if(hint.isNotBlank())Copy(hint,size=13)
            }
            Glyph(4,Iris,Modifier.size(22.dp).rotate(turn))
        }
        AnimatedVisibility(open,enter=expandVertically(spring(.73f,460f))+fadeIn(tween(200,delayMillis=40)),exit=shrinkVertically(spring(.9f,520f))+fadeOut(tween(110))) {
            Column(Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=children)
        }
    }
}
@Composable fun Toggle(label:String,checked:Boolean,info:String="",update:(Boolean)->Unit) {
    val fx=LocalSound.current
    val flip={ on:Boolean-> fx.flip(on);update(on) }
    Line(Modifier.clickable(remember { MutableInteractionSource() },null) { flip(!checked) }.heightIn(min=48.dp)) {
        Column(Modifier.weight(1f)) { Copy(label,Milk,16);if(info.isNotBlank())Copy(info,size=13) }
        DropSwitch(checked,label,change=flip)
    }
}

@Composable fun Allgorithmus(vm:Cabin=viewModel()) {
    val s=vm.state
    var lab by rememberSaveable { mutableStateOf(false) }
    var leave by rememberSaveable { mutableStateOf(false) }
    WatchEggs(s,vm.mind)
    WatchFeasts()
    KeepTime()
    LaunchedEffect(vm.settingsWanted) { if(vm.settingsWanted) { lab=true;vm.settingsWanted=false } }
    val r=s.round
    val dossierId=r?.current?.let { vm.mind.byId[it]?.dossier?.id }
    val dossierView=rememberSaveable(r?.seed,dossierId,saver=DossierViewState.Saver){DossierViewState()}
    val deck=LocalSound.current
    val v=s.voyage
    // Keep the encounter under its last answer. Return to orbit with the summary.
    val fighting=r?.game==true || (r==null && vm.page==0 && v?.phase==Phase.FIGHT)
    val theme=if(fighting)v?.fight?.rival ?: -1 else -1
    LaunchedEffect(deck,theme){deck.selectTheme(theme)}
    BackHandler(lab || r!=null || vm.page>0) {
        when { lab->{lab=false;vm.profilePage=0};r!=null->leave=true;else->vm.resumeTrip() }
    }
    // On a flight the sky takes the light of the current system; elsewhere it rests.
    val mood=if(vm.story==null && v!=null && !v.over && (r?.game==true || (r==null && vm.page==0 && !lab)))Skylight.of(v.here) else Skylight.Calm
    val curtain=remember { Curtain() }
    val tide=remember { Tide() }
    SpaceTheme(s.look,s.calm,mood) {
        CompositionLocalProvider(LocalWave provides drift(2850),LocalCurtain provides curtain,LocalTide provides tide) {
          BubbleLayer {
            Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(),contentAlignment=Alignment.TopCenter) {
                val route=when {
                    !vm.ready->"load";vm.anki!=null->"anki";vm.glossary->"glossary";vm.kit->"kit";lab->"lab"
                    r!=null->"${r.seed}-${r.index}-${r.played}"
                    else->"main"
                }
                AnimatedContent(targetState=s to route,contentKey={it.second},
                    modifier=Modifier.widthIn(max=640.dp).fillMaxSize(),label="Faltung",transitionSpec={
                        // Into a task, the settings or the glossary the way leads forwards, back to the pages it falls back.
                        fun depth(place:String)=when(place) { "load"->0;"main"->1;else->2 }
                        val from=depth(initialState.second)
                        val to=depth(targetState.second)
                        // The liquid of the key covers the change to the cards and back.
                        if(tide.covering)EnterTransition.None togetherWith ExitTransition.None
                        else if(from==2 && to==2)sideways(1,s.calm) else inwards(to>from,s.calm)
                    }) { (saved,dest)->
                    when(dest) {
                        "load"->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){ Orbiting() }
                        "lab"->Lab(vm){lab=false;vm.profilePage=0}
                        "anki"->AnkiPage(vm) { tide.close { vm.anki=null } }
                        "glossary"->Glossary(vm) { vm.glossary=false }
                        "kit"->TalkKit(vm) { vm.kit=false }
                        "main"->MainPages(vm,saved){lab=true}
                        else->ExercisePage(vm,saved,dossierView){leave=true}
                    }
                }
                var takingTime by remember { mutableStateOf(false) }
                LaunchedEffect(vm.busy) {
                    if(vm.busy){kotlinx.coroutines.delay(325);takingTime=true}else takingTime=false
                }
                if(vm.busy && takingTime && vm.ready)WaveTrack(1f,Modifier.align(Alignment.TopCenter))
            }
            // Full-screen moments cover the whole window, behind the status bar and down to the bottom edge.
            curtain.content?.invoke()
            // Stays the same while the story fades out.
            var teller by remember { mutableStateOf(Pilot.LUNA) }
            vm.story?.let { teller=it }
            // The first spark already fades in from black. Do not fade the entire film a second time.
            AnimatedVisibility(vm.story!=null,enter=EnterTransition.None,exit=if(s.calm || vm.storyCut)fadeOut(snap()) else fadeOut(tween(700))+scaleOut(tween(700),1.12f)) { Prologue(teller,vm.storyKnown,{ vm.storyTold(true) }) { vm.storyTold() } }
          }
          TideLayer(tide)
        }
        if(leave && r!=null)AlertDialog(onDismissRequest={leave=false},
            title={Title(if(r.game)"Reise aufgeben?" else if(r.paper && !r.done)"Probe abbrechen?" else "Quiz beenden?",23)},
            text={Copy(if(r.game)"Diese Reise ist dann vorbei. Dein Rekord bleibt."
                else if(r.paper && !r.handed)"Ohne Abgabe gibt es keine Note." else "Deine Antworten bleiben gespeichert.")},
            dismissButton={TextButton({leave=false}){Text(if(r.game)"Weiterfliegen" else "Weiter")}},
            confirmButton={TextButton({leave=false;if(r.game)vm.retire() else vm.endQuiz()}){Text(if(r.game)"Aufgeben" else "Beenden",color=Rose)}})
        vm.issue?.let { message->
            AlertDialog(onDismissRequest={vm.issue=null},title={Title("Hinweis",22)},text={Copy(message)},
                confirmButton={TextButton({vm.issue=null;if(!vm.ready)vm.load()}){Text(if(vm.ready)"Schließen" else "Neu laden")}})
        }
    }
}
@Composable private fun MainPages(vm:Cabin,s:Save,lab:()->Unit) {
    val pager=rememberPagerState(vm.page){3}
    val scope=rememberCoroutineScope()
    val fighting=s.voyage?.phase==Phase.FIGHT && vm.page==0
    val fx=LocalSound.current
    // The page leans in with a soft spring; swiping by hand gives the same short tick as a tap on the dock.
    val glide=remember { spring<Float>(.86f,260f) }
    var near by remember { mutableIntStateOf(vm.page) }
    val held by pager.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(pager) { snapshotFlow { pager.targetPage to held }.collect { (page,byHand)-> if(byHand && page!=near)fx.notch(.35f);near=page } }
    val dock by animateDpAsState(if(fighting)0.dp else 78.dp,if(s.calm)snap() else spring(.8f,420f),label="Dock")
    // The page a tap leads to. The capsule in the dock heads straight for it instead of waiting for the pages.
    var goal by remember { mutableStateOf<Int?>(null) }
    suspend fun go(index:Int) {
        goal=index
        try { if(s.calm)pager.scrollToPage(index) else pager.animateScrollToPage(index,animationSpec=glide) }
        // A second tap interrupts the first one and has already set its own goal.
        finally { if(goal==index)goal=null }
    }
    LaunchedEffect(vm.page) { if(vm.page!=pager.currentPage)go(vm.page) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage to pager.isScrollInProgress }.collect { (page,moving)-> if(!moving)vm.page=page } }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager,userScrollEnabled=!fighting,modifier=Modifier.fillMaxSize().padding(bottom=dock.coerceAtLeast(0.dp)),verticalAlignment=Alignment.Top) { page->
            when(page) { 0->Journey(vm,s,lab);1->Quiz(vm,lab);else->Results(vm,lab) }
        }
        AnimatedVisibility(!fighting,Modifier.align(Alignment.BottomCenter),
            enter=slideInVertically(spring(.8f,420f)){ it }+fadeIn(),exit=slideOutVertically(tween(180)){ it }+fadeOut(tween(140))) {
            NavigationPill({ goal?.toFloat() ?: (pager.currentPage+pager.currentPageOffsetFraction) },{ goal==null && pager.isScrollInProgress },pager.targetPage) { index->
                if(index==0 && s.parked!=null)vm.resumeTrip() else scope.launch { go(index) }
            }
        }
    }
}
private fun routeOf(v:Voyage?)=when {
    v==null->"hangar"
    v.phase==Phase.MAP->"map-${v.system}-${v.stop}-${v.pack!=null}"
    v.phase==Phase.SHOP->"shop-${v.system}-${v.stop}"
    else->v.phase.name+v.system+"-"+v.stop
}
/** Starts the collect animation of a reward: a glyph and its colour fly to the funds in the top bar. */
val LocalLoot=staticCompositionLocalOf<(Int,Color)->Unit> { { _,_->} }

@Composable fun Journey(vm:Cabin,s:Save,lab:()->Unit) {
    val v=s.voyage
    // No hidden map, landing preview or system banner under the full-screen film.
    // A replay from Help has no voyage and keeps the selected pilot in the hangar.
    if(vm.story!=null && v!=null)return
    var loot by remember { mutableStateOf<Pair<Int,Color>?>(null) }
    val calmSky=LocalCalm.current
    val leg=v?.takeIf { !it.over }?.let { it.id to it.system }
    var seen by remember { mutableStateOf(leg) }
    var banner by remember { mutableStateOf<Voyage?>(null) }
    LaunchedEffect(leg) {
        if(leg!=null && leg!=seen)banner=v
        seen=leg
    }
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalLoot provides { g,c-> if(!calmSky)loot=g to c }) {
        AnimatedContent(s,contentKey={routeOf(it.voyage)},transitionSpec={
            // Every arrival of the rocket dives in: system to planet, orbit to planet or moon, the route to its moon.
            val before=initialState.voyage?.phase
            val after=targetState.voyage?.phase
            val landing=(before==Phase.MAP && (after==Phase.FIGHT || after==Phase.ORBIT)) ||
                (before==Phase.ORBIT && (after==Phase.FIGHT || after==Phase.MOON)) || (before==Phase.ROUTE && after==Phase.MOON)
            when {
                s.calm->fadeIn(tween(90)) togetherWith fadeOut(tween(70))
                // Landing is a camera dive: the system rushes towards you, the table rises out of it.
                landing->(scaleIn(spring(.8f,300f),initialScale=.84f)+fadeIn(tween(260,delayMillis=140))) togetherWith
                    (scaleOut(tween(440,easing=FastOutSlowInEasing),targetScale=2.4f,transformOrigin=TransformOrigin(.5f,.36f))+
                        fadeOut(tween(300,delayMillis=120)))
                else->(slideInVertically(spring(.82f,380f)){ it/7 }+scaleIn(spring(.8f,380f),initialScale=.94f)+fadeIn(tween(220))) togetherWith
                    (scaleOut(tween(200),targetScale=1.06f)+fadeOut(tween(160)))
            }
        },label="Reise") { data->
            val w=data.voyage
            when {
                w==null->Hangar(vm,data,lab)
                w.phase==Phase.MAP->StarMap(vm,data,w,lab)
                w.phase==Phase.FIGHT->Table(vm,data,w,lab)
                w.phase==Phase.RESULT->Debrief(vm,w)
                w.phase==Phase.ROUTE->Crossroads(vm,w)
                w.phase==Phase.ORBIT->OrbitView(vm,data,w)
                w.phase==Phase.MOON->MoonView(vm,w)
                w.phase==Phase.SHOP->ShopView(vm,data,w)
                else->RunSummary(vm,data,w)
            }
        }
        }
        loot?.let { (glyph,tone)-> key(glyph,tone) { LootFlight(glyph,tone){ loot=null } } }
    }
    // The jump to a new system covers the whole screen, not only the part above the navigation.
    val curtain=LocalCurtain.current
    val jump=banner
    DisposableEffect(jump) {
        val show:(@Composable ()->Unit)?=jump?.let { b-> { key(b.id,b.system) { SystemBanner(b){ banner=null } } } }
        curtain.content=show
        onDispose { if(curtain.content===show)curtain.content=null }
    }
}

/** A layer over the whole window, system bars included, for full-screen moments such as the jump to a new system. */
@Stable class Curtain { var content by mutableStateOf<(@Composable ()->Unit)?>(null) }
val LocalCurtain=staticCompositionLocalOf { Curtain() }
/**
 * A reward flies from the system up to the funds in the top bar on a curved path, shrinks into the counter and
 * leaves a short ring. It never covers a button for long: the whole flight takes under a second.
 */
@Composable private fun LootFlight(glyph:Int,tone:Color,done:()->Unit) {
    val time=remember { Animatable(0f) }
    val sound=LocalSound.current
    LaunchedEffect(Unit) {
        time.animateTo(1f,tween(900,easing=FastOutSlowInEasing))
        sound.cue(Cue.LOOT)
        done()
    }
    BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics {}) {
        val density=androidx.compose.ui.platform.LocalDensity.current
        val t=time.value
        val w=with(density) { maxWidth.toPx() }
        val start=Offset(w*.5f,with(density) { maxHeight.toPx() }*.36f)
        val end=Offset(w-with(density) { 40.dp.toPx() },with(density) { 26.dp.toPx() })
        val bend=Offset(start.x-w*.22f,end.y+(start.y-end.y)*.25f)
        val a=(1-t)*(1-t)
        val b=2*(1-t)*t
        val c=t*t
        val at=Offset(a*start.x+b*bend.x+c*end.x,a*start.y+b*bend.y+c*end.y)
        val size=40.dp
        Box(Modifier.offset { IntOffset((at.x-size.toPx()/2).let { kotlin.math.round(it).toInt() },(at.y-size.toPx()/2).let { kotlin.math.round(it).toInt() }) }.size(size)
            .graphicsLayer { val k=1.5f-.9f*t; scaleX=k;scaleY=k; alpha=if(t<.9f)1f else (1-t)*10f }
            .drawBehind { drawCircle(Brush.radialGradient(listOf(tone.copy(.45f),Color.Transparent)),size.toPx()*.7f) },
            contentAlignment=Alignment.Center) { Glyph(glyph,tone,Modifier.size(24.dp)) }
    }
}

/**
 * The jump to a new system as a full-screen title card: the sky streaks past, the system number lands,
 * then the card opens onto the map. One timeline drives it all, so it never lingers over the content.
 */
@Composable private fun SystemBanner(v:Voyage,done:()->Unit) {
    val calm=LocalCalm.current
    val time=remember { Animatable(0f) }
    val sound=LocalSound.current
    LaunchedEffect(Unit) {
        if(v.system>1)sound.cue(Cue.JUMP)
        time.animateTo(1f,tween(if(calm)900 else 1700,easing=LinearEasing))
        done()
    }
    val exam=v.examAt(v.system)
    val t=time.value
    val cover=when { t<.12f->t/.12f;t>.78f->((1f-t)/.22f);else->1f }.coerceIn(0f,1f)
    val land=((t-.12f)/.3f).coerceIn(0f,1f)
    val rays=remember { val r=kotlin.random.Random(9); List(80) { floatArrayOf(r.nextFloat()*6.2832f,r.nextFloat(),.5f+.5f*r.nextFloat()) } }
    val night=lerp(Night,Color.Black,.25f)
    val ray=if(Night.luminance()>.5f)Iris else Color.White
    Box(Modifier.fillMaxSize().graphicsLayer { alpha=cover }.background(night)
        .pointerInput(Unit) { awaitPointerEventScope { while(true) awaitPointerEvent() } }
        .drawBehind {
            if(calm)return@drawBehind
            val power=kotlin.math.sin((t*kotlin.math.PI).toFloat()).coerceAtLeast(0f)
            val c=Offset(size.width/2,size.height*.45f)
            val reach=kotlin.math.hypot(size.width,size.height)*.62f
            for(r in rays) {
                val dir=Offset(kotlin.math.cos(r[0]),kotlin.math.sin(r[0]))
                val d=(r[1]+t*2.2f*r[2])%1f
                val from=reach*d*d
                val to=from+reach*(.04f+.34f*power)*(.3f+d)
                drawLine(Brush.linearGradient(listOf(Color.Transparent,ray.copy(power*(.25f+.75f*d))),c+dir*from,c+dir*to),
                    c+dir*from,c+dir*to,(.6f+2.2f*d)*density,StrokeCap.Round)
            }
        }.semantics(mergeDescendants=true) { liveRegion=LiveRegionMode.Polite },contentAlignment=Alignment.Center) {
        Column(Modifier.graphicsLayer {
            val k=if(calm)1f else 1.6f-.6f*FastOutSlowInEasing.transform(land)
            scaleX=k;scaleY=k;alpha=land
        },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            Label(if(v.system==1)v.mode.title else if(exam)"Prüfungssystem" else "Hyperraumsprung",if(exam)Rose else Sea)
            Text("System ${v.system}",color=Milk,fontFamily=Display,fontWeight=FontWeight.Black,fontSize=46.sp,letterSpacing=(-.6).sp)
            Text(if(exam)"Hier wartet die Prüfungskommission." else if(v.system==1)"Hier ist alles grau. Noch."
                else "Auch hier fehlt jede Farbe.",color=Haze,fontSize=15.sp)
        }
    }
}
@Composable fun AllgorithmusMark() {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val scope=rememberCoroutineScope()
    val turn=remember { Animatable(0f) }
    var taps by remember { mutableIntStateOf(0) }
    val clock=LocalNebula.current
    Image(androidx.compose.ui.res.painterResource(R.drawable.allgorithmus),null,Modifier.size(44.dp).testTag("sign")
        .pointerInput(calm) {
            detectTapGestures {
                taps++
                fx.tick(.1f*(taps%7+1))
                // Each tap turns the works one tooth further, the seventh lets go a shower of shooting stars.
                if(!calm)scope.launch { turn.animateTo(taps*360f/7,spring(.4f,200f)) }
                if(taps%7==0)Eggs.wishes++
            }
        }
        .graphicsLayer { rotationZ=turn.value }
        .drawWithContent {
            drawContent()
            // A mortarboard was earned, so it goes before any hat of the season.
            if(Eggs.signs.scholar)mortarboard() else Feasts.now?.let { Offset(size.width*.47f,size.height*.25f).let { brim-> withTransform({ rotate(-12f,brim) }) { feastHat(it,brim,size.width*.25f,clock.value) } } }
        })
}
