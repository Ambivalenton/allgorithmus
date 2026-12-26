package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlin.math.*

/*
 * The charts of the statistics. Each one draws itself once, when it scrolls into view: columns grow one after the other
 * with a small swing, curves run from left to right. A finger on a chart reads the value under it; it stands in the
 * heading, so nothing covers the chart.
 */

/** The four places of an answer. The order is fixed: neighbours stay apart for every kind of colour vision. */
internal val Origin.tone @Composable get()=(Night.luminance()>.5f).let { bright-> when(this) {
    Origin.VOYAGE->if(bright)Color(0xff2a78d6) else Color(0xff3987e5)
    Origin.QUIZ->if(bright)Color(0xffb87400) else Color(0xffc98500)
    Origin.CARDS->if(bright)Color(0xff7a5fd0) else Color(0xff9085e9)
    Origin.EXAM->if(bright)Color(0xff12805a) else Color(0xff199e70)
} }

/** The entrances that have already played on this visit. */
internal class Entrances { val done=hashSetOf<String>() }

/**
 * A block that rises when it scrolls into view and hands its chart the progress of the drawing, 0 to 1. It plays once per
 * visit: whoever scrolls back finds the chart standing.
 */
@Composable internal fun Entrance(book:Entrances,key:String,millis:Int=1250,content:@Composable ColumnScope.(()->Float)->Unit) {
    val calm=LocalCalm.current
    val known=calm || key in book.done
    val draw=remember { Animatable(if(known)1f else 0f) }
    val lift=remember { Animatable(if(known)1f else 0f) }
    var seen by remember { mutableStateOf(known) }
    var started by remember { mutableStateOf(known) }
    if(started)LaunchedEffect(calm) {
        book.done+=key
        if(calm){ lift.snapTo(1f);draw.snapTo(1f);return@LaunchedEffect }
        if(draw.value<1f)draw.animateTo(1f,tween(millis,120,LinearEasing))
    }
    if(seen)LaunchedEffect(Unit) { lift.animateTo(1f,spring(.74f,170f,visibilityThreshold=.001f)) }
    Column(Modifier.fillMaxWidth().then(if(started)Modifier else Modifier.onGloballyPositioned { at->
        val page=at.findRootCoordinates()
        // The block comes as soon as its edge shows. The chart waits until a good part of it can be seen.
        val open=at.boundsInRoot().height
        if(open>1f)seen=true
        if(open>min(at.size.height*.45f,page.size.height*.35f))started=true
    }).graphicsLayer {
        alpha=smoothstep(0f,.6f,lift.value)
        translationY=(1f-lift.value)*34.dp.toPx()
    },verticalArrangement=Arrangement.spacedBy(10.dp)) { content { draw.value } }
}

/** The progress of part [i] of [n]: one starts after the other, and each swings a little past its goal. */
internal fun cascade(k:Float,i:Int,n:Int):Float {
    if(k>=1f)return 1f
    val p=(k*1.7f-.7f*i/max(1,n-1)).coerceIn(0f,1f)-1f
    return 1f+2.4f*p*p*p+1.4f*p*p
}
/** The progress of something that moves as a whole: quick at first, then settling. */
internal fun settling(k:Float)=1f-(1f-k).pow(3)

/** Round steps for an axis up to [top], two or three of them above zero. */
internal fun ticks(top:Float):List<Int> {
    if(top<=2f)return listOf(1,2)
    var step=1
    while(true) {
        for(f in listOf(1,2,5))if(top/(step*f)<=3f)return (1..ceil(top/(step*f)).toInt()).map { it*step*f }
        step*=10
    }
}

/** The heading of a chart. What stands on the right changes under the finger. */
@Composable internal fun ChartHead(title:String,value:String,note:String="",tone:Color=Milk) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val large=LocalDensity.current.fontScale
        val room=maxWidth.value-12-min(170f,max(note.length*7.2f,value.length*12f)*large)
        // Where the title would need three lines or lose a word beside the number, the number stands below it.
        if(title.length*9f*large>room*1.8f || title.split(' ').maxOf { it.length }*9.5f*large>room)Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Title(title,17,prose=true)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
                if(value.isNotEmpty())Digit(value,20,tone)
                if(note.isNotEmpty())OneLine(note,12f,Haze,Modifier.weight(1f))
            }
        } else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Title(title,17,modifier=Modifier.weight(1f),prose=true)
            if(value.isNotEmpty() || note.isNotEmpty())Column(Modifier.widthIn(max=170.dp),horizontalAlignment=Alignment.End) {
                if(value.isNotEmpty())Digit(value,20,tone)
                if(note.isNotEmpty())OneLine(note,12f,Haze)
            }
        }
    }
}
/** What the colours of a chart stand for. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Legend(parts:List<Pair<String,Color>>) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        for((name,tone) in parts)Row(Modifier.clearAndSetSemantics {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(8.dp).background(tone,CircleShape))
            Text(name,Haze,12)
        }
    }
}
@Composable private fun Text(s:String,color:Color,size:Int)=androidx.compose.material3.Text(s,color=color,fontSize=size.sp,lineHeight=(size+4).sp,fontFamily=Prose)

/** Reads a chart with the finger: a tap or a sideways drag picks one of [n] places, a tap on the same place lets go. Up and down still scrolls. */
@Composable internal fun Modifier.reading(n:Int,left:Dp,picked:Int?,centred:Boolean=true,pick:(Int?)->Unit):Modifier {
    val fx=LocalSound.current
    val now by rememberUpdatedState(picked)
    val then by rememberUpdatedState(pick)
    if(n<=0)return this
    return pointerInput(n,left,centred) {
        fun at(x:Float):Int {
            val l=left.toPx()
            val p=((x-l)/(size.width-l)).coerceIn(0f,1f)
            return (if(centred)floor(p*n).toInt() else (p*(n-1)).roundToInt()).coerceIn(0,n-1)
        }
        fun go(i:Int) { if(i!=now){ fx.notch(.3f);then(i) } }
        awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val drag=awaitHorizontalTouchSlopOrCancellation(down.id) { c,_->c.consume() }
            if(drag!=null) {
                go(at(drag.position.x))
                horizontalDrag(drag.id) { it.consume();go(at(it.position.x)) }
            } else currentEvent.changes.firstOrNull { it.id==down.id }?.let { up->
                if(!up.pressed && !up.isConsumed) { val i=at(up.position.x);if(i==now)then(null) else go(i) }
            }
        }
    }
}

/** Colours and type of all axes. */
private class Axes(val measurer:TextMeasurer,val text:TextStyle,val grid:Color,val base:Color,val haze:Color,val panel:Color,val milk:Color)
@Composable private fun ink()=Axes(rememberTextMeasurer(48),TextStyle(color=Haze,fontFamily=Prose,fontSize=11.sp,fontFeatureSettings="tnum"),Haze.copy(.13f),Haze.copy(.32f),Haze,Panel,Milk)
/** Room for the numbers of the axis on the left. */
private val Gutter=35.dp

/** Lines of the axis with their numbers, and the names below. Returns the room for the data. */
private fun DrawScope.frame(ink:Axes,marks:List<Int>,unit:String,names:List<Pair<Int,String>>,n:Int,centred:Boolean):Rect {
    val high=ink.measurer.measure("0",ink.text).size.height
    val plot=Rect(Gutter.toPx(),high/2f+1f,size.width,size.height-high-7.dp.toPx())
    val top=marks.last()
    for(m in listOf(0)+marks) {
        val y=plot.bottom-plot.height*m/top
        drawLine(if(m==0)ink.base else ink.grid,Offset(plot.left,y),Offset(plot.right,y),1.dp.toPx())
        val t=ink.measurer.measure("$m$unit",ink.text,softWrap=false)
        // A wide number gets smaller instead of running into the chart.
        val room=plot.left-5.dp.toPx()
        val f=min(1f,room/t.size.width)
        scale(f,Offset(0f,y)) { drawText(t,topLeft=Offset(room/f-t.size.width,y-t.size.height/2f)) }
    }
    var end=-1f
    for((i,name) in names) {
        val t=ink.measurer.measure(name,ink.text,softWrap=false)
        val x=(place(plot,i,n,centred)-t.size.width/2f).coerceIn(0f,max(0f,size.width-t.size.width))
        if(x<end+6.dp.toPx())continue
        drawText(t,topLeft=Offset(x,size.height-t.size.height))
        end=x+t.size.width
    }
    return plot
}
private fun place(plot:Rect,i:Int,n:Int,centred:Boolean)=if(centred)plot.left+plot.width*(i+.5f)/n else plot.left+plot.width*(if(n<2)1f else i/(n-1f))

/** Stacked columns. [rows] holds one list of parts per column, from the baseline up, each in its own of [tones]. */
@Composable internal fun Columns(rows:List<List<Int>>,tones:List<Color>,names:List<Pair<Int,String>>,k:()->Float,picked:Int?,pick:(Int?)->Unit,
                                 spoken:String,modifier:Modifier=Modifier,top:Int=0,unit:String="",height:Dp=150.dp) {
    val ink=ink()
    val marks=remember(rows,top) { if(top>0)listOf(top/2,top) else ticks((rows.maxOfOrNull { it.sum() } ?: 0).toFloat()) }
    Canvas(modifier.fillMaxWidth().height(height).reading(rows.size,Gutter,picked,true,pick).semantics { contentDescription=spoken }) {
        val plot=frame(ink,marks,unit,names,rows.size,true)
        val band=plot.width/rows.size
        val w=min(band*.68f,24.dp.toPx()).coerceAtLeast(2f)
        val gap=2.dp.toPx()
        val round=CornerRadius(min(4.dp.toPx(),w/2))
        val p=k()
        rows.forEachIndexed { i,parts->
            val sum=parts.sum()
            if(sum==0)return@forEachIndexed
            val full=plot.height*sum/marks.last()*cascade(p,i,rows.size)
            if(full<=0f)return@forEachIndexed
            val x=place(plot,i,rows.size,true)-w/2
            val dim=if(picked==null || picked==i)1f else .38f
            var y=plot.bottom
            val last=parts.indexOfLast { it>0 }
            parts.forEachIndexed { j,v->
                if(v>0) {
                    val h=max(full*v/sum,1.5f)
                    val lift=if(j==last || h<=gap*2)0f else gap
                    val box=Rect(x,y-h+lift,x+w,y)
                    val r=if(j==last)round else CornerRadius.Zero
                    drawPath(Path().apply { addRoundRect(RoundRect(box,topLeft=r,topRight=r)) },tones[j].copy(alpha=dim))
                    y-=h
                }
            }
        }
    }
}

/** A line of a chart. Values are shares of the axis, null where nothing was measured. */
internal class Strand(val values:List<Float?>,val tone:Color,val wash:Boolean=false,val dots:Boolean=false,val thin:Boolean=false)
/** Lines over time. [level] is a dashed line to compare with. */
@Composable internal fun Curves(threads:List<Strand>,marks:List<Int>,names:List<Pair<Int,String>>,k:()->Float,picked:Int?,pick:(Int?)->Unit,
                                spoken:String,modifier:Modifier=Modifier,unit:String="",level:Float?=null,height:Dp=170.dp) {
    val ink=ink()
    val n=threads.maxOfOrNull { it.values.size } ?: 0
    Canvas(modifier.fillMaxWidth().height(height).reading(n,Gutter,picked,false,pick).semantics { contentDescription=spoken }) {
        val inner=frame(ink,marks,unit,names,n,false).let { Rect(it.left+3.dp.toPx(),it.top,it.right-6.dp.toPx(),it.bottom) }
        if(level!=null)(inner.bottom-inner.height*level).let { y->
            drawLine(ink.haze,Offset(inner.left,y),Offset(inner.right,y),1.5.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(),4.dp.toPx())))
        }
        val p=settling(k())
        val head=inner.left+inner.width*p
        for(t in threads) {
            val points=t.values.mapIndexedNotNull { i,v->v?.let { Offset(place(inner,i,n,false),inner.bottom-inner.height*it.coerceIn(0f,1.02f)) } }
            if(points.isEmpty())continue
            val path=smooth(points)
            clipRect(right=if(p>=1f)size.width else head) {
                if(t.wash && points.size>1)drawPath(Path().apply { addPath(path);lineTo(points.last().x,inner.bottom);lineTo(points.first().x,inner.bottom);close() },
                    Brush.verticalGradient(listOf(t.tone.copy(.24f),t.tone.copy(.03f)),inner.top,inner.bottom))
                drawPath(path,t.tone,style=Stroke((if(t.thin)1.5f else 2.4f).dp.toPx(),cap=StrokeCap.Round,join=StrokeJoin.Round))
                if(t.dots || points.size==1)for(o in points) { drawCircle(ink.panel,5.dp.toPx(),o);drawCircle(t.tone,3.4.dp.toPx(),o) }
            }
            // The drawing end of the line, which comes to rest on the last value.
            if(!t.dots && picked==null) {
                val o=along(points,head)
                drawCircle(ink.panel,6.5.dp.toPx(),o);drawCircle(t.tone,4.5.dp.toPx(),o)
            }
        }
        if(picked!=null && picked<n) {
            val x=place(inner,picked,n,false)
            drawLine(ink.haze.copy(.6f),Offset(x,inner.top),Offset(x,inner.bottom),1.dp.toPx())
            for(t in threads)t.values.getOrNull(picked)?.let { v->
                val o=Offset(x,inner.bottom-inner.height*v.coerceIn(0f,1.02f))
                drawCircle(ink.panel,7.dp.toPx(),o);drawCircle(t.tone,5.dp.toPx(),o)
            }
        }
    }
}
/** A line through all [points] that never rises above or falls below its neighbours (monotone cubic). */
private fun smooth(points:List<Offset>)=Path().apply {
    moveTo(points[0].x,points[0].y)
    if(points.size<3) { points.drop(1).forEach { lineTo(it.x,it.y) };return@apply }
    val d=List(points.size-1) { i->(points[i+1].y-points[i].y)/(points[i+1].x-points[i].x).coerceAtLeast(.01f) }
    val m=List(points.size) { i->when(i) { 0->d[0];points.lastIndex->d.last();else->if(d[i-1]*d[i]<=0)0f else 2*d[i-1]*d[i]/(d[i-1]+d[i]) } }
    for(i in 0 until points.lastIndex) {
        val a=points[i];val b=points[i+1];val h=(b.x-a.x)/3
        cubicTo(a.x+h,a.y+m[i]*h,b.x-h,b.y-m[i+1]*h,b.x,b.y)
    }
}
private fun along(points:List<Offset>,x:Float):Offset {
    if(x<=points.first().x)return points.first()
    val i=points.indexOfFirst { it.x>=x }
    if(i<=0)return points.last()
    val a=points[i-1];val b=points[i]
    return Offset(x,a.y+(b.y-a.y)*(x-a.x)/(b.x-a.x).coerceAtLeast(.01f))
}

/** A named bar: what is reached in [tone], what is only partly there paler behind it. */
@Composable internal fun Bar(name:String,value:String,share:Float,tone:Color,k:()->Float,i:Int,n:Int,behind:Float=0f,spoken:String="$name, $value") {
    val track=Haze.copy(.13f)
    Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription=spoken },verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            OneLine(name,14f,Milk,Modifier.weight(1f))
            OneLine(value,12.5f,Haze,style=numerals)
        }
        Canvas(Modifier.fillMaxWidth().height(9.dp)) {
            val r=CornerRadius(size.height/2)
            drawRoundRect(track,cornerRadius=r)
            val p=cascade(k(),i,n).coerceAtLeast(0f)
            fun part(x:Float,a:Float) { if(x>0f && p>0f)drawRoundRect(tone.copy(alpha=a),size=Size((size.width*x*p).coerceIn(size.height*min(1f,p),size.width),size.height),cornerRadius=r) }
            part(behind,.34f)
            part(share,1f)
        }
    }
}

/** Bars to both sides of a middle line: ahead of the learner's own level to the right, behind it to the left. */
@Composable internal fun Balance(rows:List<Pair<String,Int>>,ahead:Color,behind:Color,k:()->Float,unit:String="Prozentpunkte") {
    val top=max(8,rows.maxOf { abs(it.second) })
    val line=Haze.copy(.35f)
    rows.forEachIndexed { i,(name,v)->
        Column(Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription="$name, ${if(v<0)"minus" else "plus"} ${abs(v)} $unit" },verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                OneLine(name,14f,Milk,Modifier.weight(1f))
                OneLine((if(v>0)"+" else if(v<0)"−" else "")+"${abs(v)}",12.5f,Haze,style=numerals)
            }
            Canvas(Modifier.fillMaxWidth().height(9.dp)) {
                val mid=size.width/2
                val w=mid*abs(v)/top*cascade(k(),i,rows.size).coerceAtLeast(0f)
                if(w>0f)drawRoundRect(if(v<0)behind else ahead,Offset(if(v<0)mid-w else mid,0f),Size(w,size.height),CornerRadius(min(4.dp.toPx(),w/2)))
                drawLine(line,Offset(mid,-3.dp.toPx()),Offset(mid,size.height+3.dp.toPx()),1.dp.toPx())
            }
        }
    }
}

/** A year of days as small tiles, one column a week, as many weeks as fit. The darker colour of light: more answers. */
@Composable internal fun Calendar(c:Chronicle,k:()->Float,picked:Long?,pick:(Long?)->Unit) {
    val ink=ink()
    val fx=LocalSound.current
    val tone=Sea
    val empty=Haze.copy(.11f)
    val spoken="Kalender: an ${counted(c.days.size,"Tag","Tagen")} gelernt"
    BoxWithConstraints {
        val step=17.dp
        val weeks=(maxWidth/step).toInt()
        val cell=maxWidth/weeks
        val first=c.today-(java.time.LocalDate.ofEpochDay(c.today).dayOfWeek.value-1)-7L*(weeks-1)
        val top=remember(c) { c.days.filter { it.day>=first }.map { it.total }.sorted().let { if(it.isEmpty())1 else it[(it.size*.9f).toInt().coerceAtMost(it.lastIndex)].coerceAtLeast(1) } }
        val months=remember(first,weeks) { (0 until weeks).filter { w->(0..6).any { java.time.LocalDate.ofEpochDay(first+7L*w+it).dayOfMonth==1 } }
            .map { w->w to java.time.LocalDate.ofEpochDay(first+7L*w+6).month.getDisplayName(java.time.format.TextStyle.SHORT,java.util.Locale.GERMANY).trimEnd('.') } }
        val head=20.dp
        Canvas(Modifier.fillMaxWidth().height(head+cell*7).pointerInput(first,cell) {
            detectTapGestures { o->
                val w=(o.x/cell.toPx()).toInt();val d=((o.y-head.toPx())/cell.toPx()).toInt()
                val day=first+7L*w+d
                if(o.y>=head.toPx() && w<weeks && d<7 && day<=c.today){ fx.notch(.3f);pick(if(day==picked)null else day) }
            }
        }.semantics { contentDescription=spoken }) {
            val s=cell.toPx();val g=1.5.dp.toPx();val p=k()
            var end=-1f
            for((w,name) in months) {
                val t=ink.measurer.measure(name,ink.text,softWrap=false)
                val x=min(w*s,size.width-t.size.width)
                if(x>end+4.dp.toPx()){ drawText(t,topLeft=Offset(x,0f));end=x+t.size.width }
            }
            for(w in 0 until weeks)for(d in 0..6) {
                val day=first+7L*w+d
                if(day>c.today)continue
                val v=c.on(day)
                // The days light up from the past to today.
                val on=cascade(p,w*7+d*3,weeks*7+18)
                val o=Offset(w*s+s/2,head.toPx()+d*s+s/2)
                val r=s/2-g
                fun tile(color:Color,r:Float)=drawRoundRect(color,o-Offset(r,r),Size(2*r,2*r),CornerRadius(r*.5f))
                tile(empty,r)
                if(v>0 && on>0f)tile(tone.copy(alpha=.28f+.72f*ceil(4f*min(1f,v/top.toFloat()))/4f),r*on)
                if(day==picked || day==c.today)drawRoundRect(if(day==picked)ink.milk else ink.haze,o-Offset(r,r),Size(2*r,2*r),CornerRadius(r*.5f),style=Stroke(1.4.dp.toPx()))
            }
        }
    }
}

/** The day as a clock of 24 rays: the longer one is, the more answers fell into its hour. */
@Composable internal fun DayClock(hours:List<Int>,k:()->Float,picked:Int?,pick:(Int?)->Unit,modifier:Modifier=Modifier,middle:@Composable ()->Unit) {
    val ink=ink()
    val fx=LocalSound.current
    val top=hours.max().coerceAtLeast(1)
    val peak=hours.indexOf(hours.max())
    val tone=Honey
    Box(modifier.aspectRatio(1f),contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize().pointerInput(hours) {
            detectTapGestures { o->
                val d=o-Offset(size.width/2f,size.height/2f)
                val h=((atan2(d.x,-d.y)/(2*PI)*24+24.5).toInt())%24
                fx.notch(.3f);pick(if(h==picked)null else h)
            }
        }.semantics { contentDescription="Die meisten Antworten zwischen $peak und ${peak+1} Uhr" }) {
            val p=k()
            val high=ink.measurer.measure("0",ink.text).size.height
            val out=size.minDimension/2-high-3.dp.toPx()
            val inner=out*.52f
            for(h in 0..23) {
                val a=(h/24f*2*PI).toFloat();val dir=Offset(sin(a),-cos(a))
                drawLine(ink.grid,center+dir*inner,center+dir*out,5.dp.toPx(),StrokeCap.Round)
                val v=hours[h]/top.toFloat()*cascade(p,h,24)
                if(hours[h]>0 && v>0f)drawLine(tone.copy(alpha=if((picked ?: peak)==h)1f else .55f),center+dir*inner,center+dir*(inner+(out-inner)*v.coerceAtMost(1.06f)),5.dp.toPx(),StrokeCap.Round)
                if(h%6==0)ink.measurer.measure("$h",ink.text).let { t->drawText(t,topLeft=center+dir*(out+high*.62f)-Offset(t.size.width/2f,t.size.height/2f)) }
            }
        }
        Box(Modifier.fillMaxWidth(.38f),contentAlignment=Alignment.Center) { middle() }
    }
}

/** What was forecast against what came true. On the diagonal both agree; a larger dot stands for more answers. */
@Composable internal fun Aim(q:Quality,k:()->Float,modifier:Modifier=Modifier) {
    val ink=ink()
    val tone=Volt
    val dots=q.bins.filter { it.third>=3 }
    val most=dots.maxOfOrNull { it.third } ?: 1
    Canvas(modifier.fillMaxWidth().height(210.dp).semantics { contentDescription=dots.joinToString { "Vorhergesagt ${(it.first*100).roundToInt()} Prozent, eingetroffen ${(it.second*100).roundToInt()} Prozent" } }) {
        val plot=frame(ink,listOf(50,100)," %",listOf(0 to "0 %",1 to "50 %",2 to "100 % vorhergesagt"),3,false)
        fun at(x:Double,y:Double)=Offset(plot.left+plot.width*x.toFloat(),plot.bottom-plot.height*y.toFloat())
        val p=k()
        drawLine(ink.haze,at(0.0,0.0),at(settling(p).toDouble(),settling(p).toDouble()),1.5.dp.toPx(),pathEffect=PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(),4.dp.toPx())))
        dots.forEachIndexed { i,(x,y,n)->
            // Every dot falls from the diagonal to where it belongs.
            val s=cascade(p,i,dots.size)
            val r=(4+9*sqrt(n/most.toFloat())).dp.toPx()*s.coerceIn(0f,1.1f)
            if(r>0f) { val o=at(x,x+(y-x)*s);drawCircle(ink.panel,r+2.dp.toPx(),o);drawCircle(tone.copy(alpha=.9f),r,o) }
        }
    }
}
