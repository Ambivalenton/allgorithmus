package de.tomczyk.lunaut

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog

data class Exhibit(val style:String,val title:String,val rows:List<Pair<String,String>>)

@Composable fun FigurePreview(figure:Exhibit) {
    var zoom by remember(figure){mutableStateOf(false)}
    ChartCard(figure,false){zoom=true}
    if(zoom)Dialog(onDismissRequest={zoom=false}) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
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
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(Loft,Panel)))
        .border(1.dp,accent.copy(.34f),shape).testTag(if(large)"chart-large" else "chart")
        .clickable(onClickLabel=if(large)"Schließen" else "Vergrößern",onClick=click)
        .padding(14.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        Line {
            Glyph(16,accent,Modifier.size(20.dp))
            Title(fig.title,size+1,Milk,Modifier.weight(1f))
            Glyph(if(large)6 else 12,accent,Modifier.size(18.dp))
        }
        when(fig.style) {
            "bars"-> {
                val max=items.maxOf {it.second.toFloat()}
                for((i,row) in items.withIndex())Line {
                    Copy(row.first,Milk,size,Modifier.weight(.85f))
                    val tone=if(i%2==0)accent else Iris
                    Canvas(Modifier.weight(1.45f).height(if(large)21.dp else 13.dp)) {
                        val radius=CornerRadius(3.dp.toPx())
                        drawRoundRect(edges.copy(.14f),cornerRadius=radius)
                        drawRoundRect(Brush.horizontalGradient(listOf(tone.copy(.55f),tone)),
                            size=Size(this.size.width*row.second.toFloat()/max*grow.value,this.size.height),cornerRadius=radius)
                    }
                    Title(row.second,size,Milk,Modifier.widthIn(min=36.dp))
                }
            }
            "fork"-> {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).semantics {
                    contentDescription="A führt zu B und C. Beide Wege führen zu D."
                },verticalAlignment=Alignment.CenterVertically) {
                    Node(items[0],Modifier.weight(.85f),size)
                    Branch(accent,true)
                    Column(Modifier.weight(1.3f),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                        Node(items[1],Modifier.fillMaxWidth(),size)
                        Node(items[2],Modifier.fillMaxWidth(),size)
                    }
                    Branch(accent,false)
                    Node(items[3],Modifier.weight(.85f),size)
                }
            }
            "chain","clock"->Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
                for((i,row) in items.withIndex()) {
                    Line(Modifier.background(Night.copy(.43f),RoundedCornerShape(12.dp)).padding(horizontal=10.dp,vertical=5.dp)) {
                        Glyph(if(fig.style=="clock")15 else if(i==items.lastIndex)5 else 4,accent,Modifier.size(16.dp))
                        Copy(row.first,Milk,size,Modifier.weight(1f))
                        Title(row.second,size,accent)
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

@Composable private fun Node(item:Pair<String,String>,modifier:Modifier,size:Int) {
    Column(modifier.background(Night,RoundedCornerShape(13.dp)).border(1.dp,Sea.copy(.65f),RoundedCornerShape(13.dp))
        .padding(5.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Label(item.first,Sea)
        Copy(item.second,Milk,size)
    }
}

@Composable private fun Branch(tint:Color,split:Boolean) {
    Canvas(Modifier.width(20.dp).fillMaxHeight()) {
        val x=size.width
        val w=1.35.dp.toPx()
        val h=center.y
        val offset=(h+7.dp.toPx())*.5f
        fun link(a:Offset,b:Offset)=drawLine(tint,a,b,w,StrokeCap.Round)
        fun arrow(y:Float) {
            for(sign in listOf(-1,1))link(Offset(x-5.dp.toPx(),y+sign*3.dp.toPx()),Offset(x,y))
        }
        link(Offset(x*.46f,h-offset),Offset(x*.46f,h+offset))
        for(y in listOf(h-offset,h+offset)){
            link(Offset(if(split)x else 0f,y),Offset(x*.46f,y))
            if(split)arrow(y)
        }
        link(Offset(x*.46f,h),Offset(if(split)0f else x,h))
        if(!split)arrow(h)
    }
}
