package de.ambivalenton.allgorithmus

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class Exhibit(val style:String,val title:String,val rows:List<List<String>>,val columns:List<String> = emptyList())

@Composable fun FigurePreview(figure:Exhibit) {
    var zoom by rememberSaveable(figure){mutableStateOf(false)}
    ChartCard(figure,false){zoom=true}
    if(zoom)Dialog(onDismissRequest={zoom=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.padding(12.dp).widthIn(max=600.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
            ChartCard(figure,true){zoom=false}
        }
    }
}

@Composable private fun ChartCard(fig:Exhibit,large:Boolean,click:()->Unit) {
    val items=fig.rows
    val accent=Sea
    val edges=Haze
    val calm=LocalCalm.current
    val grow=remember(fig,calm){Animatable(if(calm)1f else 0f)}
    LaunchedEffect(grow){ if(!calm)grow.animateTo(1f,tween(490)) }
    val shape=RoundedCornerShape(20.dp)
    val size=if(large)17 else 14
    val zoomAction=if(large)Modifier else Modifier.clickable(onClickLabel="Schaubild vergrößern",onClick=click)
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(Loft,Panel)))
        .border(1.dp,accent.copy(.34f),shape).testTag(if(large)"chart-large" else "chart")
        .then(zoomAction).padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Line {
            Glyph(16,accent,Modifier.size(20.dp))
            Title(fig.title,size+1,Milk,Modifier.weight(1f),prose=true)
            if(large)Knob(6,"Schaubild schließen",accent,click=click)
            else Glyph(12,accent,Modifier.size(18.dp))
        }
        when(fig.style) {
            "table"->DataTable(fig,size)
            "line"->TrendChart(fig,size,accent,grow.value)
            "bars"-> {
                val max=items.maxOf {it[1].toFloat()}
                for((i,row) in items.withIndex())Line {
                    Copy(row[0],Milk,size,Modifier.weight(.85f))
                    val tone=if(i%2==0)accent else Iris
                    Canvas(Modifier.weight(1.45f).height(if(large)21.dp else 13.dp)) {
                        val radius=CornerRadius(3.dp.toPx())
                        drawRoundRect(edges.copy(.14f),cornerRadius=radius)
                        drawRoundRect(Brush.horizontalGradient(listOf(tone.copy(.55f),tone)),
                            size=Size(this.size.width*row[1].toFloat()/max*grow.value,this.size.height),cornerRadius=radius)
                    }
                    Title(row[1],size,Milk,Modifier.widthIn(min=36.dp),prose=true)
                }
            }
            "fork"->ForkChart(items,size,accent)
            "chain","clock"->Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                for((i,row) in items.withIndex()) {
                    Line(Modifier.background(Night.copy(.43f),RoundedCornerShape(12.dp)).padding(horizontal=10.dp,vertical=5.dp)) {
                        Glyph(if(fig.style=="clock")15 else if(i==items.lastIndex)5 else 4,accent,Modifier.size(16.dp))
                        Copy(row[0],Milk,size,Modifier.weight(.85f))
                        Title(row[1],size,accent,Modifier.weight(1f),prose=true)
                    }
                }
            }
            else->for((label,value) in items) {
                Line(Modifier.background(Night.copy(.48f),RoundedCornerShape(9.dp)).padding(8.dp)) {
                    Copy(label,Haze,size,Modifier.weight(.85f))
                    Copy(value,Milk,size,Modifier.weight(1.3f))
                }
            }
        }
    }
}

@Composable private fun DataTable(fig:Exhibit,size:Int) {
    val fontScale=LocalDensity.current.fontScale
    val cellShape=RoundedCornerShape(8.dp)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact=maxWidth < (100 * fig.columns.size).dp * fontScale
        Column(verticalArrangement=Arrangement.spacedBy(if(compact)6.dp else 3.dp)) {
            if(compact) {
                for(values in fig.rows)Column(Modifier.fillMaxWidth()
                    .background(Night.copy(.43f),cellShape).padding(9.dp),
                    verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Title(fig.columns.first()+" · "+values.first(),size,Sea,Modifier.semantics { heading() },prose=true)
                    for(i in 1 until values.size)Line {
                        Copy(fig.columns[i],Haze,size,Modifier.weight(1f))
                        Copy(values[i],Milk,size,Modifier.weight(1f))
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().background(Sea.copy(.12f),cellShape)
                    .semantics { heading() }.padding(7.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for(text in fig.columns)Copy(text,Sea,size,Modifier.weight(1f))
                }
                for(values in fig.rows)Row(Modifier.fillMaxWidth().background(Night.copy(.43f),cellShape)
                    .padding(7.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for((i,text) in values.withIndex())Copy(text,if(i==0)Haze else Milk,size,Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable private fun TrendChart(fig:Exhibit,textSize:Int,accent:Color,progress:Float) {
    val values=fig.rows.map { it[1].toFloat() }
    val max=values.max()
    val gridColor=Haze.copy(.27f)
    Canvas(Modifier.fillMaxWidth().height(86.dp).semantics { hideFromAccessibility() }) {
        val halfCell=size.width/(2*values.size)
        val left=halfCell
        val right=size.width-halfCell
        val top=7.dp.toPx()
        val bottom=size.height-top
        for(i in 0..4) {
            val y=bottom-(bottom-top)*i/4
            drawLine(gridColor,Offset(left,y),Offset(right,y),1.dp.toPx())
        }
        val points=values.mapIndexed { i,value->
            Offset(left+(right-left)*i/values.lastIndex,bottom-(bottom-top)*value/max*progress)
        }
        for((a,b) in points.zipWithNext())drawLine(accent,a,b,2.5.dp.toPx(),StrokeCap.Round)
        for(point in points)drawCircle(accent,3.8.dp.toPx(),point)
    }
    val fontScale=LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if(maxWidth < (62 * fig.rows.size).dp * fontScale) {
            Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                for((label,value) in fig.rows)Line {
                    Copy(label,Haze,textSize,Modifier.weight(1f))
                    Copy(value,Milk,textSize)
                }
            }
        } else Row(Modifier.fillMaxWidth()) {
            for((label,value) in fig.rows)Column(Modifier.weight(1f).semantics(mergeDescendants=true) {},
                horizontalAlignment=Alignment.CenterHorizontally) {
                Copy(value,Milk,textSize)
                androidx.compose.material3.Text(label,color=Haze,fontSize=(textSize-2).sp,
                    lineHeight=textSize.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable private fun ForkChart(items:List<List<String>>,size:Int,accent:Color) {
    Column(Modifier.fillMaxWidth().semantics {
        val (start,first,second,finish)=items
        contentDescription="${start[0]} führt zu ${first[0]} und ${second[0]}. Beide Wege führen zu ${finish[0]}."
    },horizontalAlignment=Alignment.CenterHorizontally) {
        Node(items[0],Modifier.fillMaxWidth(.65f),size)
        ForkConnector(accent,split=true)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            Node(items[1],Modifier.weight(1f).fillMaxHeight(),size)
            Node(items[2],Modifier.weight(1f).fillMaxHeight(),size)
        }
        ForkConnector(accent,split=false)
        Node(items[3],Modifier.fillMaxWidth(.65f),size)
    }
}

@Composable private fun Node(item:List<String>,modifier:Modifier,size:Int) {
    Column(modifier.background(Night,RoundedCornerShape(13.dp)).border(1.dp,Sea.copy(.65f),RoundedCornerShape(13.dp))
        .padding(7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Label(item[0],Sea)
        androidx.compose.material3.Text(item[1],color=Milk,fontSize=size.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable private fun ForkConnector(tint:Color,split:Boolean) {
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val top=0f
        val bottom=size.height
        val mid=center.y
        val x1=(size.width-8.dp.toPx())/4
        val x2=size.width-x1
        val stroke=1.35.dp.toPx()
        fun line(xa:Float,ya:Float,xb:Float,yb:Float)=drawLine(tint,Offset(xa,ya),Offset(xb,yb),stroke,StrokeCap.Round)
        fun arrow(x:Float) {
            line(x-3.dp.toPx(),bottom-5.dp.toPx(),x,bottom)
            line(x+3.dp.toPx(),bottom-5.dp.toPx(),x,bottom)
        }
        line(x1,mid,x2,mid)
        line(center.x,mid,center.x,if(split)top else bottom)
        for(x in listOf(x1,x2)) {
            line(x,mid,x,if(split)bottom else top)
            if(split)arrow(x)
        }
        if(!split)arrow(center.x)
    }
}
