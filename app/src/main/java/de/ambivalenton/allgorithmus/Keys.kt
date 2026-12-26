package de.ambivalenton.allgorithmus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.*

/*
 * The two keys of the glossary: the search on the left and the cards on the right. The search swells into a field as
 * wide as the screen and pushes the cards out of it. When it draws back, they rush in again, run into it, are
 * compressed by the impact and swing out.
 */

/** One of the two drops at a moment, in pixels of the row. [lead] thins its tail, [press] is how much it is compressed. */
internal class Globule(val left:Float,val right:Float,val height:Float,val lead:Float,val press:Float)

/** Where the search lies in a row [w] wide, whose keys rest [half] wide and [tall] high. */
internal fun searchBlob(body:Flow,w:Float,half:Float,tall:Float):Globule {
    val way=w-half
    // Past the edge of the row it only leans, there is no room behind it.
    val right=half+body.place.coerceAtMost(1f)*way+giveIn((body.place-1f).coerceAtLeast(0f)*way,-1f,tall*.12f)
    val press=giveIn(body.squash,-.22f,.2f)
    return Globule(0f,right,tall/(1f+.26f*abs(body.lead)+.5f*press),body.lead,press)
}
/** Where the cards lie. They keep [gap] from the search at [wall], and what the wall takes from their width they gain in height. */
internal fun cardsBlob(body:Flow,w:Float,half:Float,tall:Float,gap:Float,wall:Float,travel:Float):Globule {
    val press=giveIn(body.squash,-.22f,.2f)
    val wide=half*(1f+.55f*abs(body.lead)+.7f*press)
    // They come back with more weight than the row has room for, so the impact is felt.
    val middle=w-half/2+body.place*travel*(if(body.place<0f)1.7f else 1f)
    val free=middle-wide/2
    val left=max(free,wall+gap)
    // Liquid gives way, but not without end: from there on the cards are pushed along.
    val right=max(middle+wide/2,left+half*.74f)
    val dent=((right-left)/half).coerceIn(.7f,1.5f)
    return Globule(left,right,tall*dent.pow(-.55f),body.lead,press+(1f-dent).coerceAtLeast(0f))
}

private val CORNER=27.dp

@Composable private fun Modifier.blob(liquid:Liquid,colors:List<androidx.compose.ui.graphics.Color>,seed:Int,origin:Float,veil:()->Float,at:()->Globule):Modifier {
    val pen=remember { FlowPen(128) }
    val clock=LocalNebula.current
    return drawBehind {
        val b=at()
        val dy=(size.height-b.height)/2
        inset(b.left-origin,dy,size.width-(b.right-origin),dy) {
            val t=clock.value+seed*.37f
            outline(pen.drop,pen.points,size,CORNER.toPx(),2.2.dp.toPx()+abs(b.press)*size.height*.14f,t,seed,liquid.at,liquid.touch.value*4.5.dp.toPx(),
                max(24.dp.toPx(),size.height*.42f),abs(liquid.wobble.value)*3.dp.toPx()) { trail(it,size,b.lead*.6f) }
            fluidBody(pen.drop,colors,t,.9f,veil(),seed,liquid,core=true,gas=pen.gas)
        }
    }
}

/** What stands on a key: its sign and its name. */
@Composable private fun Legend(sign:Int,name:String,word:()->Float,modifier:Modifier=Modifier) {
    Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Canvas(Modifier.size(22.dp)) { sign(sign,NebulaInk) }
        Text(name,Modifier.graphicsLayer { alpha=word() },color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=17.sp,lineHeight=22.sp,
            maxLines=1,softWrap=false,style=TextStyle(shadow=NebulaShadow))
    }
}

/**
 * Search and cards. [subject] is the one that is open, blank on the map: both keys only work inside it, or in all of
 * them. [cards] is called with the place of the key and its colours.
 */
@Composable internal fun GlossaryKeys(subject:String,open:Boolean,query:String,setOpen:(Boolean)->Unit,setQuery:(String)->Unit,cards:(Anchor,List<androidx.compose.ui.graphics.Color>,@Composable ()->Unit)->Unit) {
    val fx=LocalSound.current
    val manager=LocalFocusManager.current
    val density=LocalDensity.current
    val findTone=remember { mediumColors(artSky) }
    val cardTone=remember { mediumColors(artIris) }
    val find=rememberFlow({ if(open)1f else 0f },{ false })
    val deck=rememberFlow({ if(open)1f else 0f },{ false })
    val findLiquid=rememberLiquid()
    val deckLiquid=rememberLiquid()
    val anchor=rememberAnchor()
    val focus=remember { FocusRequester() }
    val tall=with(density) { 24.sp.toDp() }.coerceAtLeast(24.dp)+30.dp
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=18.dp).height(tall)) {
        val w=constraints.maxWidth.toFloat()
        val h=constraints.maxHeight.toFloat()
        val gap=with(density) { 10.dp.toPx() }
        val half=(w-gap)/2
        val inset=with(density) { 18.dp.toPx() }
        // Far enough that the glow is gone as well, also where the row ends before a wide screen does.
        val beside=((LocalConfiguration.current.screenWidthDp-640)/2).coerceAtLeast(0)
        val travel=half+gap+inset+with(density) { (24+beside).dp.toPx() }
        val search={ searchBlob(find,w,half,h) }
        val pile={ cardsBlob(deck,w,half,h,gap,search().right,travel) }
        val slot=with(density) { half.toDp() }
        val press={ setOpen(false);setQuery("");manager.clearFocus();fx.cue(Cue.CLOSE,haptic=false);fx.notch(.3f) }

        val deckSource=remember { MutableInteractionSource() }
        val ghost:@Composable ()->Unit={
            Box(Modifier.fillMaxSize().nebula(cardTone,true,.9f,amp=2.2.dp,corner=CORNER,seed=67),contentAlignment=Alignment.Center) { Legend(G.CARDS,"Anki",{ 1f }) }
        }
        Box(Modifier.align(Alignment.CenterEnd).width(slot).fillMaxHeight().anchor(anchor,"anki")
            .springy(deckSource,!open).jelly(deckLiquid)
            .clickable(deckSource,null,enabled=!open,role=Role.Button) { fx.cue(Cue.TAP);manager.clearFocus();cards(anchor,cardTone,ghost) }
            .clearAndSetSemantics { if(!open) { contentDescription=if(subject.isBlank())"Anki, Fächer wählen" else "Anki, $subject";role=Role.Button;testTag="anki" } }
            .liquidTouch(deckLiquid,!open)
            .blob(deckLiquid,cardTone,67,w-half,{ 0f },pile),contentAlignment=Alignment.Center) {
            Legend(G.CARDS,"Anki",{ 1f },Modifier.graphicsLayer { val b=pile();translationX=(b.left+b.right)/2-(w-half/2);scaleX=((b.right-b.left)/half).coerceIn(.8f,1.15f) })
        }

        val findSource=remember { MutableInteractionSource() }
        var legend by remember { mutableIntStateOf(0) }
        Box(Modifier.width(if(open)with(density) { w.toDp() } else slot).fillMaxHeight()
            .springy(findSource,!open).jelly(findLiquid,if(open).3f else 1f)
            .then(if(open)Modifier else Modifier.clickable(findSource,null,role=Role.Button) { fx.cue(Cue.OPEN);setOpen(true) }
                .clearAndSetSemantics { contentDescription=if(subject.isBlank())"In allen Fächern suchen" else "In $subject suchen";role=Role.Button;testTag="find" })
            .liquidTouch(findLiquid,!open)
            .blob(findLiquid,findTone,23,0f,{ .34f*find.place.coerceIn(0f,1f) },search),contentAlignment=Alignment.CenterStart) {
            // The sign glides to the left edge while the word gives way to the field.
            Legend(G.SEARCH,"Suche",{ 1f-smoothstep(.1f,.5f,find.place) },Modifier.onSizeChanged { legend=it.width }.graphicsLayer {
                val k=find.place.coerceIn(0f,1.05f)
                translationX=(half-legend)/2*(1f-k)+inset*k
            }.clearAndSetSemantics {})
            if(open) {
                val seen=Modifier.graphicsLayer { alpha=smoothstep(.55f,.95f,find.place) }
                val style=TextStyle(color=NebulaInk,fontFamily=Prose,fontWeight=FontWeight.Medium,fontSize=17.sp,lineHeight=22.sp,shadow=NebulaShadow)
                Row(Modifier.fillMaxSize().padding(start=52.dp,end=4.dp).then(seen),verticalAlignment=Alignment.CenterVertically) {
                    BasicTextField(query,{ setQuery(it.take(40)) },Modifier.weight(1f).focusRequester(focus).testTag("search")
                        .semantics { contentDescription=if(subject.isBlank())"Begriff in allen Fächern suchen" else "Begriff in $subject suchen" },
                        singleLine=true,textStyle=style,cursorBrush=SolidColor(NebulaInk),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
                        keyboardActions=KeyboardActions(onSearch={ if(query.isBlank())press() else manager.clearFocus() })) { field->
                        Box(contentAlignment=Alignment.CenterStart) {
                            if(query.isEmpty())Text(if(subject.isBlank())"In allen Fächern suchen" else "In $subject suchen",Modifier.padding(start=2.dp).clearAndSetSemantics {},
                                color=NebulaInk.copy(.72f),style=style,maxLines=1,overflow=TextOverflow.Ellipsis)
                            field()
                        }
                    }
                    val shut=remember { MutableInteractionSource() }
                    Box(Modifier.size(48.dp).graphicsLayer { translationX=min(0f,search().right-w) }.springy(shut).clickable(shut,null,role=Role.Button,onClick=press).semantics { contentDescription="Suche schließen" },
                        contentAlignment=Alignment.Center) { Glyph(6,NebulaInk,Modifier.size(18.dp)) }
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
            }
        }
    }
}
