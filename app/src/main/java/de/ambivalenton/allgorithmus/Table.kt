@file:OptIn(ExperimentalMaterial3Api::class,ExperimentalLayoutApi::class)
package de.ambivalenton.allgorithmus

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.foundation.Canvas

/**
 * Eight clear, nameable colours for the task formats: blue, yellow, violet, orange, green, red, turquoise and pink. They are fuller than
 * the pastel subject colours, so a card's frame (format) and face (subject) read apart.
 */
@Composable fun formatTint(f:Format):Color {
    val light=Night.luminance()>.5f
    return Color(when(f) {
        Format.CHOICE->if(light)0xff1f5fd6 else 0xff4f8dff
        Format.GAP->if(light)0xff9a7400 else 0xffffd23f
        Format.MULTI->if(light)0xff7a3fd1 else 0xffae78ff
        Format.NUMBER->if(light)0xffb85400 else 0xffff8c2e
        Format.TYPED->if(light)0xff1d8a4a else 0xff3fdc86
        Format.FREE->if(light)0xffc4203a else 0xffff4f62
        Format.TRUTH->if(light)0xff0b7f7a else 0xff2fd6d0
        Format.RUSH->if(light)0xffb52a78 else 0xffff6ec7
    })
}

// ---- Shared pieces --------------------------------------------------------------------------

/** The hulls as hearts in a reddish drop. A tap explains them in a bubble. */
@Composable fun Hulls(v:Voyage) {
    val heart=lerp(Rose,Color.White,.35f)
    InfoBadge("hud-hulls",Rose,"Leben ${v.hulls} von ${v.hullsMax}","Leben",info={
        BubbleText("${v.hulls} von ${v.hullsMax}",17,weight=FontWeight.SemiBold)
        BubbleText("Ziel verfehlt: ein Leben weniger. Beim letzten endet die Reise.")
    }) {
        repeat(v.hullsMax) { i->
            val whole=i<v.hulls
            val beat by animateFloatAsState(if(whole)1f else .78f,spring(.4f,500f),label="Hülle")
            Glyph(7,if(whole)heart else NebulaInk.copy(.35f),Modifier.size(18.dp).graphicsLayer { scaleX=beat;scaleY=beat }
                .drawWithContent { drawContent();if(whole && v.guarded)helmet() })
        }
    }
}
/** The Funken lie on dark drops in every look. The dark gold of the light looks would vanish there. */
private val SparkTone @Composable get()=if(Night.luminance()>.5f)artHoney else Honey
/** The Funken in a golden drop. A tap explains what they are for; with a voyage, how interest works. */
@Composable fun Funds(n:Int,v:Voyage?=null) {
    val calm=LocalCalm.current
    val coin=SparkTone
    InfoBadge("hud-funds",coin,"$n Funken","Funken",info={
        BubbleText("$n Funken",17,weight=FontWeight.SemiBold)
        BubbleText("Damit kaufst du im Shop ein.")
        if(n==ANSWER)BubbleText("$ANSWER. Die Antwort steht also fest. Jetzt fehlt nur noch die Frage.")
        if(v!=null)BubbleText("Zinsen: Je 5 gesparte Funken bringen nach jedem Sieg 1 dazu. Höchstens ${v.interestCap}.")
    }) {
        when(n) { 0->Moth(Modifier.size(16.dp));ANSWER->Towel(Modifier.size(16.dp));else->Spark(Modifier.size(16.dp),coin) }
        AnimatedContent(n,transitionSpec={
            if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
            else if(targetState>initialState)(slideInVertically { it }+fadeIn()) togetherWith (slideOutVertically { -it }+fadeOut())
            else (slideInVertically { -it }+fadeIn()) togetherWith (slideOutVertically { it }+fadeOut())
        },label="Funken") { Digit("$it",16,NebulaInk) }
    }
}
/** The bodies of the system as a row of tiny worlds: grey, half full or shining. The sun closes the row. */
@Composable internal fun WorldRow(v:Voyage,modifier:Modifier=Modifier) {
    val clock=LocalNebula.current
    val vessel=remember { Vessel() }
    val works=remember { Clockwork() }
    val bodies=v.here.bodies
    val fight=v.fight
    fun level(i:Int)=if(fight!=null && fight.site==i)fight.tint else v.tintOf(i)
    Canvas(modifier.size((bodies.size*17+17).dp,14.dp).semantics { contentDescription="${v.coloured} von ${bodies.size} Planeten leuchten" }) {
        val t=clock.value
        val r=5.4.dp.toPx()
        for((i,b) in bodies.withIndex())
            world(Offset(17.dp.toPx()*i+r+1.dp.toPx(),size.height/2),r,Stop.SMALL,b.subject.color,Offset(-.62f,-.78f),false,0f,b.grain,level(b.index),t,vessel)
        val o=Offset(17.dp.toPx()*bodies.size+r+2.dp.toPx(),size.height/2)
        // The sun of the system closes the row: it gets a little faster and warmer with every right answer.
        val lit=if(v.stop>=2)fight?.tint ?: v.starTint() else 0f
        sunny(o,r*1.12f,v.rivalAt(v.system),v.wake,lit,t,works.run(t,pace(v.wake,lit)),vessel,cog=.66f)
    }
}
/** The heads-up display of a run: menu, mode and system, hulls and funds. */
@Composable fun VoyageBar(v:Voyage,board:()->Unit) {
    Line {
        Knob(17,"Bordcomputer",click=board)
        Column(Modifier.weight(1f)) {
            WorldRow(v,Modifier.padding(vertical=2.dp))
            Text("System ${v.system}",color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=18.sp,lineHeight=22.sp,maxLines=1)
        }
        if(v.streak>0 && v.pilot!=Pilot.PIXEL)StreakBadge(v.streak)
        Hulls(v)
        Funds(v.funds,v)
    }
}
/** Whether the tip [key] is still to be shown. */
private fun hinting(s:Save,v:Voyage?,key:String)=key !in s.meta.hints && (v?.tutorial==true || s.meta.runs<=2)
/**
 * Ada's short tip during the first flights: her face, one sentence and a close key on a quiet, evenly rounded panel.
 * It disappears for good once dismissed.
 */
@Composable fun AdaHint(s:Save,v:Voyage?,key:String,text:String,vm:Cabin) {
    val show=hinting(s,v,key)
    AnimatedVisibility(show,enter=expandVertically(spring(.8f,400f))+fadeIn(),exit=shrinkVertically()+fadeOut()) {
        val shape=RoundedCornerShape(16.dp)
        Row(Modifier.fillMaxWidth().clip(shape).background(Panel.copy(.72f)).border(1.dp,Milk.copy(.08f),shape)
            .padding(start=10.dp,top=6.dp,bottom=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Face(Guide.ADA,Modifier.size(32.dp),Mood.HAPPY)
            Text(text,Modifier.weight(1f),color=Milk.copy(.9f),fontSize=13.sp,lineHeight=17.sp)
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(role=Role.Button) { vm.hint(key) }
                .semantics { contentDescription="Hinweis schließen" },contentAlignment=Alignment.Center) {
                Glyph(6,Haze,Modifier.size(14.dp))
            }
        }
    }
}

/** The coloured edge of a card with a special edition. */
@Composable private fun editionBrush(e:Edition):Brush? {
    val t by drift(3600)
    return when(e) {
        Edition.NONE->null
        Edition.CHROME->Brush.linearGradient(listOf(Color(0xffe8ecf5),Color(0xff8a93a8),Color(0xfff7f9ff)))
        Edition.NEBULA->Brush.linearGradient(listOf(Iris,Flare.copy(.8f),Iris))
        // The aurora colours glide round the ring continuously instead of stepping from one stop to the next.
        Edition.AURORA->listOf(Sea,Iris,Honey,Volt).let { c->
            val shift=t*c.size
            val stops=List(c.size) { i-> val at=i+shift;val k=at.toInt();lerp(c[k%c.size],c[(k+1)%c.size],at-k) }
            Brush.sweepGradient(stops+stops[0])
        }
        Edition.ANTIMATTER->Brush.linearGradient(listOf(Milk,Night,Milk))
    }
}

@Composable fun ModuleTile(m:Owned,v:Voyage,modifier:Modifier=Modifier,buff:(()->Float)?=null) {
    val d=m.def
    val f=v.fight
    val off=m.idle>0 || (f!=null && (m.uid in f.disabled || (Rule.PRIVACY in f.rules && d.family==Family.ECONOMY)))
    val status=when {
        m.lease>0->"Rate ${m.lease}"
        m.idle>0->"im Bau ${m.idle}"
        else->null
    }
    MediumTile(d,modifier,off,m.edition,status,m.upgrades,remember(v,m) { v.readings(m) },buff)
}
/** Modules act from left to right. Long press and drag to reorder; TalkBack offers the same as actions. */
@Composable fun ModuleRail(vm:Cabin,v:Voyage,editable:Boolean=true,empty:Boolean=true) {
    val density=LocalDensity.current
    val bubbles=LocalBubbles.current
    val slot=with(density){ 70.dp.toPx() }
    val modules=v.modules
    // A new order is a fresh start: whatever was dragged now simply lies at its new place.
    val order=remember(modules) { modules.map { it.uid } }
    var dragging by remember(order) { mutableIntStateOf(-1) }
    var held by remember(order) { mutableStateOf(false) }
    var offset by remember(order) { mutableFloatStateOf(0f) }
    val scope=rememberCoroutineScope()
    val target=if(dragging<0)-1 else (dragging+(offset/slot).roundToInt()).coerceIn(0,(modules.size-1).coerceAtLeast(0))
    val fx=LocalSound.current
    val clock=LocalNebula.current
    val full=modules.size>=5 && v.freeSlots==0
    val scroll=rememberScrollState()
    // A long rail brings the module that climbed into view.
    val risen=modules.indexOfFirst { it.uid in vm.buffs.running }
    LaunchedEffect(risen) { if(risen>=0)scroll.animateScrollTo((slot*(risen+.5f)-scroll.viewportSize/2f).roundToInt().coerceAtLeast(0)) }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).testTag("modules")
        .drawBehind { if(full && dragging<0)patchCables(modules.size,TileWidth.toPx(),8.dp.toPx(),clock.value) },horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        modules.forEachIndexed { i,m->
            key(m.uid) {
                val anchor=rememberAnchor()
                val shift=when {
                    dragging<0 || i==dragging->0f
                    i in (dragging+1)..target->-slot
                    i in target until dragging->slot
                    else->0f
                }
                val moved by key(order) { animateFloatAsState(shift,spring(.8f,500f),label="Platz") }
                val lift by animateFloatAsState(if(i==dragging && held)1.08f else 1f,spring(.7f,500f),label="Griff")
                val buff=vm.buffs.running[m.uid]
                ModuleTile(m,v,Modifier.zIndex(if(i==dragging || buff!=null)1f else 0f).testTag("module-$i").anchor(anchor,"module-${m.uid}")
                    .graphicsLayer {
                        translationX=if(i==dragging)offset else moved
                        scaleX=lift;scaleY=lift
                    }
                    .semantics {
                        if(editable)customActions=listOfNotNull(
                            if(i>0)CustomAccessibilityAction("Nach links"){vm.moveModule(i,i-1);true} else null,
                            if(i<modules.lastIndex)CustomAccessibilityAction("Nach rechts"){vm.moveModule(i,i+1);true} else null)
                    }
                    .pointerInput(m.uid,i,editable,order) {
                        // Let go, the module glides into the slot it hangs over and stays there until the new order is saved.
                        fun settle(to:Int) {
                            held=false
                            scope.launch {
                                Animatable(offset).animateTo((to-i)*slot,tween(130)) { offset=value }
                                if(to!=i) { vm.moveModule(i,to);delay(600) }
                                // Nothing came of it: back to the old place.
                                if(!held) { dragging=-1;offset=0f }
                            }
                        }
                        if(editable)detectDragGesturesAfterLongPress(
                            onDragStart={ dragging=i;held=true;offset=0f;fx.cue(Cue.TAP) },
                            onDrag={ change,amount->
                                change.consume()
                                val was=(offset/slot).roundToInt()
                                offset+=amount.x
                                // A notch each time the module passes a neighbour's slot.
                                if((offset/slot).roundToInt()!=was && (i+(offset/slot).roundToInt()) in modules.indices)fx.notch()
                            },
                            onDragEnd={ settle((i+(offset/slot).roundToInt()).coerceIn(0,modules.lastIndex)) },
                            onDragCancel={ settle(i) })
                    }
                    .clickable(onClickLabel="Details") {
                        bubbles?.fromMedium("module-${m.uid}",anchor,m.def,m.def.label,{ ModuleTile(m,v) }) { close-> ModuleInfo(vm,v,m,close) }
                    },buff?.let { run-> { run.value } })
            }
        }
        if(empty)repeat(v.freeSlots) { MediumSlot(seed=modules.size+it) }
    }
}

/** Opens a bubble that grows out of a module's medium. */
fun Bubbles.fromMedium(key:String,a:Anchor,d:ModuleDef,title:String,ghost:@Composable ()->Unit,content:@Composable ColumnScope.(close:()->Unit)->Unit) {
    show(BubbleSpec(key,a.bounds,{ s,den-> mediumOutline(d.family.medium,s,den) },nebulaOf(rarityColor(d.rarity)),ghost,title,
        { k->
            // The family's sign fills most of the window from the upper right corner, very pale and cut by the edge like the sign on a card.
            val s=size.width*.92f
            // One layer for the whole sign, so crossing strokes do not show through each other.
            drawContext.canvas.saveLayer(Rect(Offset.Zero,size),Paint().apply { alpha=.15f*k })
            withTransform({ translate(size.width-s*.84f,-s*.1f) }) { inset(0f,0f,size.width-s,size.height-s) { emblem(d.family,lerp(rarityColor(d.rarity),Color.White,.3f)) } }
            drawContext.canvas.restore()
        },content))
}
/** A small line above the text of a bubble, in the colour of what it describes. */
@Composable fun BubbleLabel(s:String,color:Color) {
    Text(s,color=lerp(color,Color.White,.35f),fontWeight=FontWeight.SemiBold,fontSize=13.sp,lineHeight=17.sp,fontFamily=Prose,
        style=TextStyle(shadow=NebulaShadow))
}

/** What a module on board does, and what you can do with it: inside the bubble that grows out of it. */
@Composable fun ColumnScope.ModuleInfo(vm:Cabin,v:Voyage,m:Owned,close:()->Unit) {
    val d=m.def
    val fx=LocalSound.current
    val index=v.modules.indexOfFirst { it.uid==m.uid }
    val canEdit=v.fight?.active?.let { it<0 } ?: true
    BubbleLabel(d.rarity.title+" · "+d.family.title,tint(d.rarity))
    BubbleText(d.effect,17,weight=FontWeight.SemiBold)
    if(m.upgrades>0)BubbleText(m.upgradeDetail(),14,tint(d))
    Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
        BubbleText(d.term,14,NebulaInk.copy(.8f))
    }
    val notes=listOfNotNull(
        if(m.edition!=Edition.NONE)m.edition.title+": "+m.edition.effect else null,
        if(m.counter>0)"Bisher gesammelt: +${m.counter}" else null,
        if(m.bonus.isNotEmpty())"Bisher gesammelt: "+m.bonus.entries.joinToString { "${it.key.title} +${it.value}" } else null,
        if(m.lease>0)"Noch ${m.lease} Raten zu je 2 Funken" else null)
    for(n in notes)BubbleText(n,14,NebulaInk.copy(.9f))
    if(d.key=="nutzwertanalyse") {
        BubbleLabel("Deine Fragenart",Iris)
        FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            for(f in Format.entries) {
                val on=m.param==f.ordinal
                val source=remember { MutableInteractionSource() }
                Text(f.title,Modifier.springy(source).choice(on,formatTint(f),14.dp,f.ordinal*7+3)
                    .clickable(source,null,enabled=canEdit,role=Role.RadioButton) { fx.notch();vm.weigh(m.uid,f) }
                    .semantics { selected=on }.padding(horizontal=12.dp,vertical=7.dp),
                    color=NebulaInk,fontWeight=FontWeight.SemiBold,fontSize=13.sp,style=TextStyle(shadow=NebulaShadow))
            }
        }
    }
    if(index>=0 && v.modules.size>1 && canEdit)Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        if(index>0)NebulaChip("Nach links",Iris,Modifier.weight(1f)) { vm.moveModule(index,index-1);close() }
        if(index<v.modules.lastIndex)NebulaChip("Nach rechts",Iris,Modifier.weight(1f)) { vm.moveModule(index,index+1);close() }
    }
    val value=v.sellValue(m)
    if(!v.canRemove(m))BubbleText("Verkaufe zuerst ein anderes Modul.",14)
    Action(if(m.lease>0)"Zurückgeben" else "Verkaufen für $value Funken",canEdit && !vm.busy && v.canRemove(m),Rose,-1) { fx.cue(Cue.BUY);close();vm.sell(m.uid) }
}

/** A tool within reach during a fight: only its sign, a tap says what it does. */
@Composable private fun ToolKey(t:Tool,modifier:Modifier,click:()->Unit) {
    val sound=LocalSound.current
    val tint=Sea
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(true,colors,modifier.size(42.dp),energy=.6f,veil=.12f,corner=21.dp,amp=1.4.dp,glow=false,seed=seedOf(t.title),minHeight=42.dp,pad=PaddingValues(0.dp),
        semantics={ contentDescription=t.title;role=Role.Button },onClick={ sound.cue(Cue.TAP);click() }) { ink->Glyph(t.glyph,ink,Modifier.size(20.dp)) }
}
@Composable fun ToolShelf(vm:Cabin,v:Voyage,selected:Int,fight:Boolean) {
    var open by remember { mutableIntStateOf(-1) }
    // Empty slots say nothing worth the room; the shelf appears with the first tool.
    if(v.tools.isEmpty())return
    // On the table the tools stand beside the modules, two above each other: a line of their own would push them off the screen.
    if(fight)Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        v.tools.withIndex().chunked(2).forEach { pair->
            Column(verticalArrangement=Arrangement.spacedBy(4.dp)) { pair.forEach { (i,t)->ToolKey(t,Modifier.testTag("tool-$i")) { open=i } } }
        }
    } else Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Label("Werkzeug ${v.tools.size}/${v.toolSlots}",Haze)
        v.tools.forEachIndexed { i,t->
            NebulaChip(t.title,Sea,Modifier.testTag("tool-$i")) { open=i }
        }
    }
    val tool=v.tools.getOrNull(open)
    if(tool!=null)AlertDialog(onDismissRequest={open=-1},icon={Glyph(tool.glyph,Sea,Modifier.size(28.dp))},
        title={Title(tool.title,22)},
        text={Copy(tool.text+if(tool.target)"\n\nGilt für die gewählte Handkarte." else "",Milk)},
        dismissButton={TextButton({vm.discard(open);open=-1}){Text("Abwerfen",color=Rose)}},
        confirmButton={TextButton({vm.use(open,selected);open=-1},enabled=fight && !vm.busy && (!tool.target || selected>=0)){
            Text(if(fight)"Einsetzen" else "Nur im Kampf")
        }})
}

// ---- Cards ----------------------------------------------------------------------------------

private val formatCode=mapOf(Format.CHOICE to "A",Format.GAP to "L",Format.MULTI to "M",Format.NUMBER to "R",Format.TYPED to "G",Format.FREE to "F",Format.TRUTH to "W",Format.RUSH to "H")
/**
 * A hand card in the manner of a playing card: topic and learning field at the top, colour × multiplier at the foot.
 * Seals sit as a ribbon across the corner, editions add a moving foil. [room] is the part of the card that stays visible in the fan; the face lays out its text
 * only there, so no word ever disappears under the neighbouring card.
 */
@Composable fun GameCard(card:Card,q:Exercise?,printed:Pair<Int,Int>,selected:Boolean,locked:Boolean,modifier:Modifier,room:Dp=Dp.Unspecified,strip:Boolean=false,
    gain:Double=1.0,lifted:Color?=null) {
    val color=formatTint(card.format)
    val shape=RoundedCornerShape(14.dp)
    val ring=editionBrush(card.edition)
    val seal=tint(card.seal)
    val foil=if(card.edition!=Edition.NONE && !LocalCalm.current)drift(2600) else null
    val base=Panel
    // The face carries the subject's colour, the frame the task format's: subject and format read apart at a glance.
    val face=if(q!=null)subjectColor(q.subject) else color
    Box(modifier
        .drawBehind {
            if(selected)drawOval(Brush.radialGradient(listOf(color.copy(.45f),Color.Transparent)),Offset(-size.width*.25f,size.height*.55f),
                Size(size.width*1.5f,size.height*.7f))
        }
        .shadow(if(selected)14.dp else 4.dp,shape,ambientColor=color,spotColor=color).clip(shape)
        .background(Brush.verticalGradient(listOf(lerp(base,face,.32f),lerp(base,face,.14f),lerp(base,face,.06f))))
        .drawWithContent {
            drawContent()
            val p=foil?.value ?: return@drawWithContent
            // The shine fades in and out with the sweep, so the loop restarts invisibly instead of jumping back.
            val shine=.22f*sin(PI.toFloat()*p).let { it*it }
            val x=(p*1.8f-.4f)*size.width
            drawRect(Brush.linearGradient(listOf(Color.Transparent,Color.White.copy(shine),Color.Transparent),
                Offset(x-size.width*.35f,0f),Offset(x+size.width*.35f,size.height)))
        }
        .then(if(ring!=null)Modifier.border(3.dp,ring,shape) else Modifier.border(if(selected)2.dp else 1.dp,color.copy(if(selected)1f else .45f),shape))
        .graphicsLayer { alpha=if(locked).5f else 1f }) {
        Glyph(card.format.glyph,color.copy(.09f),Modifier.size(118.dp).align(Alignment.BottomEnd).offset(26.dp,12.dp))
        Column(Modifier.fillMaxHeight().then(if(room!=Dp.Unspecified)Modifier.width(room) else Modifier.fillMaxWidth())
            .padding(horizontal=8.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            val narrow=room!=Dp.Unspecified && room<120.dp
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(formatCode[card.format] ?: "",color=color,fontFamily=Display,fontWeight=FontWeight.Black,fontSize=14.sp,lineHeight=14.sp)
                // The subject tag only where the whole card shows; in a covered strip the planet's colour says it.
                if(q!=null && !strip)BasicText(Subject.of(q.subject)?.short ?: q.subject,
                    Modifier.weight(1f,false).padding(end=if(card.seal!=Seal.NONE)22.dp else 0.dp),
                    TextStyle(color=subjectTone(q.subject),fontSize=8.5.sp,fontFamily=Prose,fontWeight=FontWeight.Bold),
                    maxLines=1,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(6.5.sp,8.5.sp,.5.sp))
            }
            // Shrinks instead of cutting the word when the system font is large or only a strip shows.
            BasicText(card.format.title,style=TextStyle(color=color,fontSize=9.sp,lineHeight=11.sp,fontFamily=Prose,fontWeight=FontWeight.Bold),
                maxLines=1,softWrap=false,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(5.sp,9.sp,.25.sp))
            FitWords(q?.let { if(it.kind==Kind.RUSH)it.subject else it.topic } ?: "",Milk,14.5f,8.5f,if(narrow)6 else 5,Modifier.fillMaxWidth().weight(1f))
            Box(Modifier.fillMaxWidth()) {
                // Only the points the card is worth, energy times multiplier already worked out. The raised card names the unit.
                val rush=card.format==Format.RUSH
                val points=(if(rush)printed.first-card.energy+Format.RUSH.energy else printed.first)*printed.second*gain
                // One line that shrinks to fit: with a large system font "60 Punkte" must not wrap and lose its unit.
                BasicText((if(rush && selected)"ab " else "")+number(kotlin.math.floor(points))+(if(selected)" Punkte" else if(rush)"+" else ""),Modifier.align(Alignment.Center).testTag("points"),
                    numerals.merge(TextStyle(color=lifted?.let { if(Night.luminance()>.5f)lerp(it,Color.Black,.5f) else lerp(it,Color.White,.25f) } ?: Milk,fontSize=if(selected)13.sp else 12.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)),
                    maxLines=1,softWrap=false,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(7.sp,if(selected)13.sp else 12.sp,.5.sp))
                Row(Modifier.align(Alignment.CenterEnd)) {
                    if(card.peek)Glyph(G.EYE,Sea,Modifier.size(13.dp))
                    if(card.aided)Glyph(21,Honey,Modifier.size(13.dp))
                    if(card.case)Glyph(16,Honey,Modifier.size(13.dp))
                }
            }
        }
        if(card.seal!=Seal.NONE)Text(card.seal.title.uppercase(),Modifier.align(Alignment.TopEnd).offset(x=26.dp,y=12.dp).rotate(42f)
            .background(seal).padding(horizontal=28.dp,vertical=1.dp),Ink,fontSize=7.sp,lineHeight=10.sp,fontWeight=FontWeight.Bold,
            letterSpacing=.3.sp,maxLines=1)
        if(locked)Glyph(10,Milk,Modifier.size(22.dp).align(Alignment.Center))
    }
}

/** The hand as a fan. Cards are dealt in one by one; the chosen card rises and sways gently. */
@Composable fun Hand(vm:Cabin,v:Voyage,f:Fight,selected:Int,select:(Int)->Unit) {
    val calm=LocalCalm.current
    val fx=LocalSound.current
    val n=f.hand.size
    val project=Rule.PROJECT in f.rules
    val sway=if(calm)null else drift(5200)
    BoxWithConstraints(Modifier.fillMaxWidth().height(206.dp).testTag("hand")) {
        val width=min(maxWidth*(if(n>=5).3f else .34f),114.dp)
        val height=width*1.46f
        val step=if(n<=1)0.dp else min(width+6.dp,(maxWidth-width)/(n-1))
        val start=(maxWidth-(width+step*(n-1)))/2
        f.hand.forEachIndexed { i,card->
            key(card.uid) {
                val q=vm.mind.byId[card.id]
                val active=card.uid==selected
                val centre=i-(n-1)/2f
                val deal=remember { Animatable(if(calm)1f else 0f) }
                LaunchedEffect(Unit) { if(!calm){ kotlinx.coroutines.delay(75L*i);deal.animateTo(1f,spring(.7f,240f)) } }
                val angle by animateFloatAsState(if(calm || active)0f else centre*4.5f,spring(.7f,300f),label="Fächer")
                val lift by animateDpAsState(if(active)0.dp else 28.dp+(abs(centre)*abs(centre)*3).dp,spring(.55f,320f),label="Anheben")
                val x by animateDpAsState(start+step*i,spring(.8f,380f),label="Lage")
                val printed=remember(card,v.stars,q) { if(q==null)0 to 0 else v.printed(card,q,vm.stars[q.field] ?: 0) }
                // Points the pilot's power lifts are printed in the pilot's colour.
                val gain=v.crewFactor(card,f)
                val lifted=if(gain>1 || v.pilot==Pilot.NOVA && v.pages>0)pilotTint[v.pilot.ordinal] else null
                val locked=project && i>0
                // A card lies under its right neighbour; only its left strip shows. The chosen and the last card are whole.
                val room=if(active || i==n-1)width else min(width,step)
                GameCard(card,q,printed,active,locked,room=room,strip=room<width,gain=gain,lifted=lifted,modifier=Modifier.zIndex(if(active)10f else i.toFloat()).offset { IntOffset(x.roundToPx(),lift.roundToPx()) }
                    .size(width,height).graphicsLayer {
                        val d=deal.value
                        translationY=(1-d)*320.dp.toPx()
                        translationX=(1-d)*(-centre)*40.dp.toPx()
                        rotationZ=angle+(1-d)*(-18f+centre*6f)
                        alpha=d.coerceIn(0f,1f)
                        transformOrigin=TransformOrigin(.5f,1.2f)
                        val p=(sway?.value ?: 0f)*6.2832f
                        if(active && sway!=null){ rotationY=7f*sin(p);rotationX=4f*cos(p);cameraDistance=14*density }
                    }
                    .testTag("card-$i")
                    .semantics {
                        this.selected=active
                        contentDescription="${card.format.title}, ${q?.subject}, Lernfeld ${q?.field}, ${q?.topic}, ${(printed.first*printed.second*gain).toInt()} Punkte"+
                            (if(card.seal!=Seal.NONE)", Siegel ${card.seal.title}" else "")+(if(locked)", gesperrt" else "")
                    }
                    .clickable(enabled=!locked) { fx.cue(Cue.TAP);select(card.uid) })
            }
        }
    }
}

// ---- Screens --------------------------------------------------------------------------------

/** One instrument readout of a target: a small label above a number, no box. */
@Composable private fun Readout(icon:Int,label:String,value:String,tint:Color,modifier:Modifier=Modifier) {
    Column(modifier.semantics(mergeDescendants=true) {},verticalArrangement=Arrangement.spacedBy(1.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            Glyph(icon,tint.copy(.8f),Modifier.size(12.dp))
            Text(label,color=Haze,fontWeight=FontWeight.Medium,fontSize=12.sp,maxLines=1)
        }
        Text(value,color=tint,style=numerals,fontWeight=FontWeight.Bold,fontSize=18.sp,maxLines=1)
    }
}
/** A row of readouts, divided by thin rules like the gauges of a cockpit. */
@Composable private fun Readouts(content:@Composable RowScope.()->Unit) {
    val rule=Milk.copy(.12f)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).drawBehind {
        drawLine(rule,Offset(0f,0f),Offset(size.width,0f),1f)
    }.padding(top=10.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),content=content)
}

/**
 * Arrow keys at the foot of the map for stepping through the open targets without aiming at a moving body.
 */
@Composable private fun MapArrows(index:Int,count:Int,what:String,tint:(Int)->Color,modifier:Modifier=Modifier,step:(Int)->Unit) {
    Row(modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        val back=(index-1).mod(count)
        val next=(index+1).mod(count)
        FluidArrow(false,tint(back),"Vorheriges Ziel: $what ${back+1} von $count",Modifier.offset(x=(-8).dp)) { step(back) }
        Spacer(Modifier.weight(1f))
        FluidArrow(true,tint(next),"Nächstes Ziel: $what ${next+1} von $count",Modifier.offset(x=8.dp)) { step(next) }
    }
}

@Composable internal fun landingText(vm:Cabin,v:Voyage,site:Int=-1):String=key(v,site,vm.mind,vm.goals) {
    val result by produceState("…") { value=vm.landingGoal(v,site)?.let { short(it) } ?: "–" }
    result
}

/** A landing site: what it trains, what it costs, what it pays. Open on the sky, without a frame. */
@Composable private fun PlanetCard(vm:Cabin,v:Voyage,b:Body,due:Int,go:(()->Unit)->Unit) {
    val tone=subjectTone(b.subject)
    val sky=v.here
    val reward=b.kind.reward
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            BodyPortrait(b,Modifier.size(54.dp),v.tintOf(b.index))
            Column(Modifier.weight(1f)) {
                Text(b.subject.title,color=tone,fontWeight=FontWeight.Bold,fontSize=13.sp,lineHeight=16.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                // The name hides its origin: a tap dissolves it into random signs that settle as the explanation and back.
                ScrambleSwap(b.name,b.gloss,Modifier.testTag("planet-name")) { shown,showing->
                    if(!showing)Lettered(shown,sky.tongue,sky.script,22,modifier=Modifier.padding(vertical=1.dp))
                    else Text(shown,Modifier.heightIn(min=28.dp),color=Milk,fontFamily=numerals.fontFamily,fontSize=13.sp,lineHeight=16.sp,maxLines=3)
                }
                Text(buildAnnotatedString {
                    pushStyle(SpanStyle(color=Milk,fontWeight=FontWeight.SemiBold)); append(b.kind.title); pop()
                    append(" · "+b.kind.text)
                },color=Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        if(v.flow>0)Text("Die Strömung bringt bis zu ${number(v.flow)} Farbe mit.",color=pilotTint[Pilot.VEGA.ordinal],fontWeight=FontWeight.SemiBold,fontSize=13.sp)
        if(due>0)Text(if(due==1)"1 Wiederholung fällig" else "$due Wiederholungen fällig",color=Rose,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
        Readouts {
            Readout(G.TARGET,"Ziel",landingText(vm,v,b.index),Honey,Modifier.weight(1f).testTag("landing-goal"))
            Readout(G.COIN,"Belohnung",if(b.kind==Stop.DWARF)"Paket" else "+$reward",Sea,Modifier.weight(1f))
            Readout(G.MOON,"Monde","${b.moonCount}",Milk,Modifier.weight(1f))
        }
    }
    // A planet with moons opens its orbit first, one without is landed on straight away. Either way the rocket flies there.
    Action(if(v.orbits(b))"Anfliegen" else "Landen",vm.hasGame && !vm.busy,Iris,23){ go { vm.approach(b.index) } }
}

/** The centre: the Allgorithmus of the chosen sun, the singularity or the examination board. */
@Composable private fun StarCard(vm:Cabin,v:Voyage,go:(()->Unit)->Unit) {
    val rivals=v.rivalsAt(v.system)
    val rival=v.rivalAt(v.system)
    val boss=rivalOf(rival) ?: return
    val cls=v.star
    val exam=rival==COMMISSION_ID
    val hole=rival==SINGULARITY_ID
    val tint=when { hole->Iris; exam->Honey; else->Honey }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            if(hole)HolePortrait(Modifier.size(64.dp),v.starTint(),v.wake) else Sun(rival,Modifier.size(64.dp),boss.name,cls.takeIf { !exam },v.starTint(),v.wake)
            Column(Modifier.weight(1f)) {
                Label(when { exam->"Prüfung"; hole->"Schwarzes Loch"; else->cls?.title ?: "Sonne" },tint)
                Title(boss.name,24)
            }
        }
        Copy(if(hole)"Du tippst alle Antworten selbst." else "Thema: ${boss.topic}",Milk,14)
        Copy("Murmelt im Schlaf: „${boss.quote}“",Haze,13)
        // Rules stay short: only their names as small drops. A tap explains what they do.
        val rules=v.rulesFor(rival)
        if(rules.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            for(rule in rules)InfoBadge("rule-${rule.name}",tint,"Regel ${rule.title}: ${rule.text}",rule.title,info={
                BubbleText(rule.text,17,weight=FontWeight.SemiBold)
            }) {
                Glyph(19,NebulaInk,Modifier.size(13.dp))
                Text(rule.title,color=NebulaInk,fontWeight=FontWeight.SemiBold,fontSize=13.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
            }
        }
        Readouts {
            Readout(G.TARGET,"Ziel",landingText(vm,v),Honey,Modifier.weight(1f))
            Readout(G.COIN,"Belohnung",when { hole->"+5 und Modul"; exam->"+10"; else->"+${Stop.SUN.reward+(cls?.bonus ?: 0)}" },Sea,Modifier.weight(1f))
            if(cls!=null && !exam)Readout(19,"Klasse",cls.letter,Color(cls.tone),Modifier.weight(1f))
        }
    }
    Action("Wecken",vm.hasGame && !vm.busy,tint,23){ go { vm.enter() } }
}

/** The system map: the living orrery on top, the chosen target below. */
@Composable fun StarMap(vm:Cabin,s:Save,v:Voyage,lab:()->Unit) {
    var board by remember { mutableStateOf(false) }
    if(board)Board(vm,v,{board=false})
    if(v.pack!=null)PackOverlay(vm,v)
    val sky=v.here
    val centre=v.stop>=2
    val due=remember(vm.mind,v.system,v.stop) { vm.mind.dueBySubject(System.currentTimeMillis()) }
    val open=v.open
    val target=if(centre)null else open.firstOrNull { it.index==v.site } ?: v.suggestion { due[it] ?: 0 }
    // The rocket flies the course before the next screen opens. With reduced motion it arrives at once.
    val flight=remember(v.system,v.stop,v.nonce) { Animatable(0f) }
    val calmFlight=LocalCalm.current
    val scope=rememberCoroutineScope()
    val go:(()->Unit)->Unit={ arrive->
        if(!flight.isRunning && !vm.busy) {
            if(calmFlight)arrive() else scope.launch {
                flight.snapTo(0f)
                flight.animateTo(1f,tween(1250,easing=LinearEasing))
                arrive()
            }
        }
    }
    // The sky takes the room the screen leaves: on a phone the whole map, target and landing key fit without scrolling.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val viewport=maxHeight-22.dp
    // The ground of the target is ready before the rocket gets there.
    LaunchedEffect(target?.name) { target?.let { Globes.warm(it.kind,it.subject.color,it.grain) } }
    val rivals=v.rivalsAt(v.system)
    Screen(12) {
      SkyColumn(viewport,14.dp,200.dp,440.dp,above={
        VoyageBar(v){board=true}
        AdaHint(s,v,"map","Gib jedem Planeten seine Farbe zurück. Mit jeder richtigen Antwort läuft der Allgorithmus in der Sonne wieder an.",vm)
        if(centre && rivals.size>1)AdaHint(s,v,"suns","Wähle die Sonne, die du weckst.",vm)
        // The caption sits above the sky, never on it: no orbit can run behind the text.
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {},verticalAlignment=Alignment.Bottom,
            horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Label(sky.center.title,if(sky.center==Center.HOLE || sky.center==Center.NOVA)Rose else Haze)
                if(sky.title.text.isNotEmpty())Lettered(sky.title.text,sky.tongue,sky.script,16,Milk.copy(.92f))
            }
            if(v.examAt(v.system+1))Column(horizontalAlignment=Alignment.End) {
                Label("Nächstes System",Haze)
                Text("Prüfungskommission",color=Rose,fontSize=12.sp,lineHeight=15.sp)
            }
        }
      },sky={
        // The sky runs from edge to edge, the arrow keys keep the margins of the screen.
        Box(Modifier.fillMaxWidth().bleed(20.dp)) {
            Orrery(sky,v.visited,if(centre)v.sun else target?.index ?: -1,centre,{ if(!vm.busy && !flight.isRunning)vm.select(it) },Modifier.fillMaxSize(),rivals,v.pilot,v::tintOf,v::starTint,v.wake,v.flawless,v.patched) { flight.value }
            Box(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
            if(centre && rivals.size>1)MapArrows(v.sun,rivals.size,"Sonne",
                { Color(sky.stars[it].tone) },Modifier.align(Alignment.BottomCenter)) { if(!vm.busy && !flight.isRunning)vm.select(it) }
            else if(target!=null && open.size>1)MapArrows(open.indexOfFirst { it.index==target.index }.coerceAtLeast(0),open.size,"Planet",
                { open[it].subject.color },Modifier.align(Alignment.BottomCenter)) { if(!vm.busy && !flight.isRunning)vm.select(open[it].index) }
            }
        }
      },below={
        // The card below slides with the arrow keys: forward from the right, back from the left.
        val key=if(target!=null)target.index else -1-v.sun
        val calm=LocalCalm.current
        AnimatedContent(key,transitionSpec={
            val order=open.map { it.index }
            val dir=if(targetState<0 && initialState<0)(if(-targetState>-initialState)1 else -1)
                else if(order.indexOf(targetState)>=order.indexOf(initialState))1 else -1
            if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
            else ((slideInHorizontally(spring(.74f,335f)) { it/3*dir }+fadeIn(tween(260,delayMillis=60))) togetherWith
                (slideOutHorizontally(tween(280,easing=FastOutSlowInEasing)) { -it/3*dir }+fadeOut(tween(160)))).using(SizeTransform(clip=false))
        },label="Ziel") { k->
            val body=if(k>=0)sky.bodies.firstOrNull { it.index==k } else null
            Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                if(body!=null)PlanetCard(vm,v,body,due[body.subject] ?: 0,go) else StarCard(vm,v,go)
            }
        }
      })
    }
    }
}

/**
 * A column of [above], the sky and [below] in which the sky gets exactly the height the viewport leaves, between
 * [least] and [most]. However much the card below has to say, the landing key stays on screen; on very small screens
 * the sky keeps its least height and the page scrolls.
 */
@Composable private fun SkyColumn(viewport:Dp,gap:Dp,least:Dp,most:Dp,above:@Composable ()->Unit,sky:@Composable ()->Unit,below:@Composable ()->Unit) {
    Layout(contents=listOf(above,sky,below)) { (top,middle,bottom),constraints->
        val free=constraints.copy(minHeight=0,maxHeight=Constraints.Infinity)
        val g=gap.roundToPx()
        val upper=top.map { it.measure(free) }
        val lower=bottom.map { it.measure(free) }
        val count=upper.size+lower.size+middle.size
        val used=upper.sumOf { it.height }+lower.sumOf { it.height }+g*(count-1).coerceAtLeast(0)
        val h=(viewport.roundToPx()-used).coerceIn(least.roundToPx(),most.roundToPx())
        val sky=middle.map { it.measure(free.copy(minHeight=h,maxHeight=h)) }
        val all=upper+sky+lower
        layout(constraints.maxWidth,all.sumOf { it.height }+g*(all.size-1).coerceAtLeast(0)) {
            var y=0
            for(p in all){ p.place(0,y);y+=p.height+g }
        }
    }
}

/** A format as a key: its colour name in colour, the format itself neutral, framed in the format colour. */
@Composable fun FormatKey(f:Format,level:Int=0) {
    val color=formatTint(f)
    val shape=RoundedCornerShape(8.dp)
    Text(buildAnnotatedString {
        pushStyle(SpanStyle(color=color,fontWeight=FontWeight.Bold));append(f.hue);pop()
        append(" = ${f.title}")
        if(level>0){ pushStyle(SpanStyle(color=Haze));append(" · Stufe $level");pop() }
    },Modifier.clip(shape).background(color.copy(if(level>0).16f else .07f)).border(1.dp,color.copy(.7f),shape).padding(horizontal=9.dp,vertical=3.dp),
        Milk,fontSize=12.5.sp,lineHeight=15.sp,fontWeight=FontWeight.SemiBold,fontFamily=Prose,maxLines=1)
}
@Composable fun StarLevels(v:Voyage) {
    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
        for(f in Format.entries) {
            val level=v.stars[f] ?: 0
            FormatKey(f,level)
        }
    }
}

/** The mistakes that are still caught, as a badge like lives and Funken. A tap says who catches them. */
@Composable private fun ShieldBadge(shields:List<String>) {
    InfoBadge("shields",Sea,"Fängt ${counted(shields.size,"Fehler","Fehler")} ab: ${shields.joinToString()}","Schild",info={
        BubbleText(shields.joinToString(),17,weight=FontWeight.SemiBold)
        BubbleText(if(shields.size==1)"Fängt den nächsten Fehler ab. Deine Serie bleibt." else "Fangen die nächsten ${shields.size} Fehler ab. Deine Serie bleibt.")
    }) {
        Glyph(G.SHIELD,NebulaInk,Modifier.size(18.dp))
        if(shields.size>1)Text("${shields.size}",color=NebulaInk,style=numerals,fontWeight=FontWeight.Bold,fontSize=14.sp)
    }
}

/**
 * The [stage] at the top, always in the same place, and [below] along the lower edge of the viewport. The lower part
 * may cover the stage down to [foot], where only the planet fades out; if that is not enough, the page scrolls.
 */
@Composable private fun StageColumn(viewport:Dp,foot:Dp,stage:@Composable ()->Unit,below:@Composable ColumnScope.()->Unit) {
    Layout(contents=listOf(stage,{ Column(verticalArrangement=Arrangement.spacedBy(10.dp),content=below) })) { (scene,rest),constraints->
        val free=constraints.copy(minHeight=0,maxHeight=Constraints.Infinity)
        val top=scene.first().measure(free)
        val low=rest.first().measure(free)
        val y=maxOf(viewport.roundToPx()-low.height,foot.roundToPx())
        layout(constraints.maxWidth,maxOf(viewport.roundToPx(),y+low.height)) { top.place(0,0);low.place(0,y) }
    }
}

@Composable fun Table(vm:Cabin,s:Save,v:Voyage,lab:()->Unit) {
    val f=v.fight ?: return
    var board by remember { mutableStateOf(false) }
    var chosen by rememberSaveable(v.id) { mutableIntStateOf(-1) }
    val project=Rule.PROJECT in f.rules
    val selected=when {
        project->f.hand.firstOrNull()?.uid ?: -1
        f.hand.any { it.uid==chosen }->chosen
        else->f.hand.firstOrNull()?.uid ?: -1
    }
    BuffWatch(vm.buffs,v)
    if(board)Board(vm,v,{board=false})
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        VoyageBar(v){board=true}
        // The stage stands still at the top; what the table has to say gathers at the bottom, over the fading planet.
        BoxWithConstraints(Modifier.weight(1f)) {
        val frame=StageFrame(maxWidth,maxHeight,LocalDensity.current.fontScale)
        val viewport=maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
          StageColumn(viewport,frame.foot,{ FightStage(v,f,frame,selected,guide=hinting(s,v,"table")) { vm.hint("table") } }) {
            // In a fight only the modules that act are shown; free slots matter in the shop.
            Line {
                Box(Modifier.weight(1f)) { if(v.modules.isNotEmpty())ModuleRail(vm,v,f.active<0,empty=false) }
                if(f.shields.isNotEmpty())ShieldBadge(f.shields)
                ToolShelf(vm,v,selected,true)
                CrewBadge(v,f)
            }
          }
        }
        }
        if(f.active>=0) {
            Tile(tint=Honey.copy(.12f)) {
                Copy("Diese Karte ist noch offen.",Milk)
                Action("Antwort fortsetzen",!vm.busy,Honey){vm.resumeTrip()}
            }
        } else {
            Hand(vm,v,f,selected){chosen=it}
            val card=f.hand.firstOrNull { it.uid==selected }
            val q=card?.let { vm.mind.byId[it.id] }
            if(card!=null && q!=null) {
                Line {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Label(card.format.title+(if(q.kind==Kind.RUSH)"" else " · "+q.levelName),formatTint(card.format))
                        // Always one line for the topic and two for the hint: the table must not jump from card to card.
                        BasicText(if(q.kind==Kind.RUSH)q.subject else q.topic,style=TextStyle(color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,lineHeight=19.sp),
                            maxLines=1,overflow=TextOverflow.Ellipsis,autoSize=androidx.compose.foundation.text.TextAutoSize.StepBased(10.sp,15.sp,.5.sp))
                        Text(if(card.seal!=Seal.NONE)card.seal.hint else if(q.kind==Kind.RUSH)rushPrompt(v.rushSeconds) else q.subject,color=Haze,fontSize=12.5.sp,lineHeight=16.sp,minLines=2,maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                    if(v.ping && q.kind!=Kind.RUSH) {
                        val p=remember(card.uid,vm.mind) { vm.mind.forecast(q,System.currentTimeMillis(),card.format.typed).mix }
                        Pill("Ping · ${(p*100).roundToInt()} %",Sea)
                    }
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Action("Karte spielen",card!=null && !vm.busy && f.turns>0,formatTint(card?.format ?: Format.CHOICE),3){vm.play(selected)}
                }
                if(v.pilot==Pilot.OTTA)StakeKey(v,f,!vm.busy && f.turns>0) { vm.bet(it) }
                KeyButton(G.SWAP,"Karte tauschen, ${f.swaps} übrig",Iris,card!=null && f.swaps>0 && f.draw.isNotEmpty() && !vm.busy,"${f.swaps}"){vm.swap(selected)}
            }
        }
    }
}

@Composable fun Debrief(vm:Cabin,v:Voyage) {
    val o=v.outcome ?: return
    val ending=v.hulls<=0
    val fx=LocalSound.current
    val f=v.fight
    val place=when {
        o.rival==SINGULARITY_ID->"Das Schwarze Loch"
        o.rival>=0->rivalOf(o.rival)?.name ?: o.stop.title
        else->f?.let { v.here.bodies.getOrNull(it.site) }?.name ?: "Der Planet"
    }
    val tint=if(o.won)1f else (o.score/o.target.coerceAtLeast(1.0)).coerceIn(0.0,KEPT).toFloat()
    // The world itself answers a win with light and touch; a loss gets the short double buzz of a miss.
    LaunchedEffect(v.id,v.system,o.won) { delay(260);if(!o.won)fx.answer(false) else if(f==null)fx.land(true) }
    // A sun that has just woken up shows it first, over the whole screen and once.
    val calm=LocalCalm.current
    var dawn by rememberSaveable(v.id,v.system) { mutableStateOf(o.won && o.rival>=0 && f!=null && !calm) }
    if(dawn && f!=null && !calm) {
        val key=v.placeKey(f)
        val from=remember(key) { lastShown(key).coerceAtMost(.8f) }
        Dawn(v,f,from) { showFull(key);dawn=false }
        return
    }
    // The world takes all the room the settlement leaves, so the moment fills the screen without scrolling.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val viewport=maxHeight-26.dp
    Screen(16) { SkyColumn(viewport,8.dp,220.dp,560.dp,above={},sky={
        if(f!=null) {
            val actor=remember { Actor() }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Aftermath(v,f,o.nova,Modifier.fillMaxWidth().bleed(20.dp).fillMaxHeight(),actor)
                // The pilot has the last word, left above the world.
                if(v.arena!=null) {
                    val talk=rememberFarewell(v,f)
                    // It ends above the points and stays near the pilot, however tall the sky is.
                    val foot=maxHeight*.6f-minOf(maxHeight*.36f,(maxWidth+40.dp)*.31f)*.72f
                    SpeechBubble(talk,actor,DpRect(0.dp,(foot-maxHeight*.34f).coerceAtLeast(0.dp),maxWidth/2+6.dp,foot),pilotTint[v.pilot.ordinal],v.arena!!.subject.color,20.dp)
                }
            }
        } else Box(Modifier.fillMaxWidth())
    },below={ Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Title(when {
            o.won && o.exam->"Prüfung bestanden!"
            o.won && o.rival>=0->if(o.rival==SINGULARITY_ID)"$place erwacht!" else "$place ist wach!"
            o.won->"$place leuchtet wieder!"
            o.rival>=0->"$place ist zu ${(tint*100).roundToInt()}\u00a0%\u00a0wach"
            else->"$place ist zu ${(tint*100).roundToInt()}\u00a0%\u00a0bunt"
        },if(o.won)34 else 28,if(o.won)Honey else Milk,Modifier.fillMaxWidth(),align=TextAlign.Center)
        if(o.pinpoint)Label("Punktlandung!",Sea)
        if(o.nova)Copy("Die Supernova hat ihre Farben weit ins All getragen.",Milk,align=TextAlign.Center)
        if(o.retry)Copy("Die Farbe bleibt. Du bekommst noch einen Versuch.",Milk,align=TextAlign.Center)
        if(o.backup)Aside(G.SHIELD,Sea,"Ein Modul hat dein Leben gerettet.")
        if(o.hull)Aside(7,Rose,"Ein Leben verloren · noch\u00a0${v.hulls}")
        o.prize?.let { prize->
            Line {
                Glyph(if(prize==PackKind.MODULES)G.FLAG else 19,Iris)
                Column(Modifier.weight(1f)) {
                    Label(if(o.rival==SINGULARITY_ID)"Legendäre Belohnung" else "Fund",Iris)
                    Copy(prize.title+(if(o.rival==SINGULARITY_ID)" mit legendären Modulen" else "")+" · im Shop",Milk,14)
                }
            }
        }
        if(o.flow>0)Aside(G.DROP,pilotTint[Pilot.VEGA.ordinal],"${number(o.flow)} Farbe fließt weiter zum nächsten Ziel.")
        if(o.items.isNotEmpty())Tile {
            o.items.forEachIndexed { i,item-> Rising(i) { Line {
                Copy(item.label,Milk,15,Modifier.weight(1f))
                Digit((if(item.value>0)"+" else "")+item.value,17,if(item.value>=0)Sea else Rose)
            } } }
            HorizontalDivider(color=Haze.copy(.2f))
            Rising(o.items.size) { Line { Copy("Funken",Milk,15,Modifier.weight(1f)); Funds(v.funds) } }
        }
        Action(if(ending)"Zum Ergebnis" else "Weiter",!vm.busy,if(o.won)Honey else Iris,3){vm.proceed()}
    } }) }
    }
}

/** A short centred line with its sign. */
@Composable private fun Aside(icon:Int,tint:Color,text:String)=Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
    Glyph(icon,tint)
    Copy(text,Milk,modifier=Modifier.weight(1f,fill=false))
}

@Composable private fun RouteOption(icon:Int,title:String,text:String,tint:Color,tag:String,click:()->Unit) {
    val fx=LocalSound.current
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(true,colors,Modifier.fillMaxWidth().testTag(tag),energy=.7f,veil=.22f,corner=24.dp,amp=1.8.dp,glow=false,seed=seedOf(tag),
        minHeight=72.dp,pad=PaddingValues(16.dp),gap=14.dp,
        semantics={ contentDescription="$title. $text";role=Role.Button },onClick={ fx.cue(Cue.TAP);click() }) { ink->
        Glyph(icon,ink,Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            Text(title,color=ink,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=19.sp,lineHeight=23.sp,style=TextStyle(shadow=NebulaShadow))
            Text(text,color=ink.copy(.85f),fontSize=14.sp,lineHeight=19.sp,style=TextStyle(shadow=NebulaShadow))
        }
        Glyph(3,ink)
    }
}
@Composable fun Crossroads(vm:Cabin,v:Voyage) {
    var board by remember { mutableStateOf(false) }
    if(board)Board(vm,v,{board=false})
    val options=v.moons.ifEmpty { listOf(v.moon ?: Moon.FOUND) }
    val planet=if(v.stop<2)v.here.bodies.getOrNull(v.site) else null
    Screen {
        VoyageBar(v){board=true}
        Title("Wohin?",30)
        Copy(if(planet!=null)"Ein Mond mit Belohnung oder Rabatt im Shop?"
            else "Ein Spiel mit Belohnung oder Rabatt im Shop?",Milk)
        RouteOption(G.SHOP,"Direkt zum Shop","Alles kostet 1 Funken weniger.",Sea,"route-shop"){ if(!vm.busy)vm.route(false) }
        options.forEachIndexed { i,moon->
            val spec=v.moonSpec(-1,v.stop)
            RouteOption(G.MOON,"Mond · ${moon.title}",if(moon==Moon.ECHO)moon.text else "${spec.game.title}, Stufe ${spec.level}: ${spec.reward(moon)}",
                Iris,if(i==0)"route-moon" else "route-moon-$i"){ if(!vm.busy)vm.route(true,i) }
        }
    }
}
@Composable fun MoonView(vm:Cabin,v:Voyage)=MoonLanding(vm,v)

@Composable fun ShopView(vm:Cabin,s:Save,v:Voyage) {
    val shop=v.shop ?: return
    var board by remember { mutableStateOf(false) }
    var seenPurchases by remember { mutableIntStateOf(shop.purchases) }
    var seenRerolls by remember { mutableIntStateOf(shop.rerolls) }
    var tradeMood by remember { mutableStateOf(Mood.CALM) }
    LaunchedEffect(shop.purchases,shop.rerolls) {
        val bought=shop.purchases>seenPurchases
        val rerolled=shop.rerolls>seenRerolls
        seenPurchases=shop.purchases
        seenRerolls=shop.rerolls
        tradeMood=when {
            bought->if(shop.purchases%2==1)Mood.CHEER else Mood.DELIGHT
            rerolled->Mood.FOCUS
            else->Mood.CALM
        }
        if(tradeMood!=Mood.CALM) { delay(2400);tradeMood=Mood.CALM }
    }
    BuffWatch(vm.buffs,v)
    if(board)Board(vm,v,{board=false})
    if(v.pack!=null)PackOverlay(vm,v)
    // Everything on one screen: the modules as rows on the counter, the smaller goods beside each other, the hold below
    // and the way on last. The counter takes the first of several versions that fits the space it gets, from roomy to
    // compact, so the keys at the bottom never shrink and nothing scrolls, also with large text.
    Column(Modifier.fillMaxSize().padding(start=16.dp,end=16.dp,top=6.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        VoyageBar(v){board=true}
        val deals=listOfNotNull(if(shop.discount>0)"Alles ${shop.discount} Funken billiger" else null,
            if(shop.skonto && shop.purchases==0)"Erster Kauf $SKONTO Funken billiger" else null)
        Squeeze(5,listOf(v,s.meta.hints),Modifier.weight(1f).fillMaxWidth().testTag("counter")) { level->
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(if(level>=3)8.dp else 10.dp)) {
                if(level<2)Line {
                    Face(Guide.MIRA,Modifier.size(48.dp),tradeMood,event=shop.purchases+shop.rerolls)
                    Column(Modifier.weight(1f)) {
                        Title("Shop",20)
                    }
                }
                if(deals.isNotEmpty())Text(deals.joinToString(" · "),color=Sea,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                if(level<1)AdaHint(s,v,"shop","Module wirken von links nach rechts. Gedrückt halten und ziehen ändert die Reihenfolge.",vm)
                val modules=shop.offers.withIndex().filter { it.value.kind==OfferKind.MODULE }
                for((i,o) in modules)key(o.key,o.edition) { ModuleOffer(vm,v,o,i,level,Modifier.fillMaxWidth()) }
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    for((i,o) in shop.offers.withIndex().filter { it.value.kind!=OfferKind.MODULE })
                        OtherOffer(vm,v,o,i,level<2,Modifier.weight(1f).heightIn(min=if(level>=2)64.dp else 108.dp))
                }
                Line {
                    Label("Module · ${v.modules.size}/${v.slots}",Haze,Modifier.weight(1f))
                    if(v.tools.isNotEmpty() || v.toolSlots>0)Text("Werkzeug ${v.tools.size}/${v.toolSlots}",color=Haze,fontSize=12.sp)
                }
                ModuleRail(vm,v)
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Action("Weiterfliegen",!vm.busy,Sea,23){vm.leaveShop()} }
            RerollKey(v.rerollPrice,v.funds>=v.rerollPrice && !vm.busy,shop.rerolls>=DIZZY){vm.reroll()}
        }
    }
}
/**
 * Reroll: a die and the price in Funken, with the golden spark, so it reads as a cost and not as a number of rolls.
 * Free rerolls say "gratis".
 */
@Composable private fun RerollKey(price:Int,ready:Boolean,dizzy:Boolean,click:()->Unit) {
    val sound=LocalSound.current
    val tint=Iris
    val colors=remember(tint) { nebulaOf(tint) }
    NebulaKey(ready,colors,Modifier.testTag("reroll"),corner=30.dp,amp=2.2.dp,seed=seedOf("reroll"),minWidth=62.dp,
        pad=PaddingValues(horizontal=12.dp),gap=4.dp,
        semantics={ contentDescription="Module neu würfeln, "+if(price==0)"gratis" else "kostet $price Funken";role=Role.Button;if(!ready)disabled() },
        onClick={ sound.cue(Cue.TAP);click() }) { ink->
        if(dizzy)DizzyDie(ink,Modifier.size(20.dp)) else Glyph(G.DICE,ink,Modifier.size(20.dp))
        if(price==0)Text("gratis",color=ink,fontWeight=FontWeight.Bold,fontSize=13.sp,style=TextStyle(shadow=NebulaShadow))
        else {
            Spark(Modifier.size(15.dp),if(ready)SparkTone else Haze)
            Text("$price",color=ink,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=14.sp)
        }
    }
}
/**
 * Lays out the first of [levels] versions of its content that fits the height it gets; the last one if none does.
 * The versions are first measured as silent probes without semantics, then only the chosen one is composed for real,
 * so TalkBack and tests see each element once. The choice is kept while [subject], the room and the text size stay the
 * same, so a passing animation does not lay out every version again.
 */
@Composable fun Squeeze(levels:Int,subject:Any,modifier:Modifier=Modifier,content:@Composable (Int)->Unit) {
    val known=remember(subject,LocalDensity.current) { mutableMapOf<Constraints,Int>() }
    androidx.compose.ui.layout.SubcomposeLayout(modifier) { c->
        val loose=c.copy(minHeight=0,maxHeight=Constraints.Infinity)
        val level=known.getOrPut(c) {
            (0 until levels-1).firstOrNull { l->
                val probe=subcompose("probe-$l") { Box(Modifier.clearAndSetSemantics {}) { content(l) } }.map { it.measure(loose) }
                (probe.maxOfOrNull { it.height } ?: 0)<=c.maxHeight
            } ?: (levels-1)
        }
        val chosen=subcompose("level-$level") { content(level) }.map { it.measure(loose) }
        layout(c.maxWidth,c.maxHeight) { chosen.forEach { it.place(0,0) } }
    }
}
/**
 * A module on the counter, as one row: the medium as it will sit on the rail, name, what it does and the buy key.
 * Tapping the row lets the medium grow into a bubble with everything about it and the purchase.
 */
@Composable private fun ModuleOffer(vm:Cabin,v:Voyage,o:Offer,index:Int,level:Int,modifier:Modifier=Modifier) {
    val tight=level>=3
    val d=moduleByKey[o.key] ?: return
    val color=tint(d)
    val price=v.price(o)
    val fx=LocalSound.current
    val shape=RoundedCornerShape(20.dp)
    val bubbles=LocalBubbles.current
    val anchor=rememberAnchor()
    val key="offer-$index-${o.key}"
    val fits=v.canInstall(o.key,o.edition)
    val ready=v.funds>=price && fits && !vm.busy
    val buy={ fx.cue(Cue.BUY);vm.buy(index) }
    val k=if(tight).68f else .8f
    val medium:@Composable ()->Unit={
        Box(Modifier.size(TileWidth*k,TileHeight*k),contentAlignment=Alignment.Center) {
            MediumTile(d,Modifier.wrapContentSize(unbounded=true).scale(k),edition=o.edition,readings=remember(v,d) { v.readings(d) })
        }
    }
    val open={
        bubbles?.fromMedium(key,anchor,d,d.label,medium) { close->
            BubbleLabel(d.rarity.title+" · "+d.family.title+if(o.edition!=Edition.NONE)" · "+o.edition.title else "",tint(d.rarity))
            BubbleText(d.effect,17,weight=FontWeight.SemiBold)
            if(o.edition!=Edition.NONE)BubbleText(o.edition.title+": "+o.edition.effect,14)
            Column(verticalArrangement=Arrangement.spacedBy(2.dp)) {
                BubbleText(d.term,14,NebulaInk.copy(.8f))
            }
            when {
                o.sold->BubbleText("Schon gekauft.",14,NebulaInk.copy(.8f))
                !fits->BubbleText("Kein Platz frei. Verkaufe zuerst ein Modul.",14,lerp(Rose,Color.White,.3f))
                else->BuyKey(if(price==0)"Gratis nehmen" else "Kaufen für $price Funken",if(price==0)null else "$price",ready,color,Modifier.fillMaxWidth()) { buy();close() }
            }
        }
        Unit
    }
    Row(modifier.graphicsLayer { alpha=if(o.sold).45f else 1f }.clip(shape).background(Panel.copy(.82f)).border(1.dp,Milk.copy(.1f),shape)
        .clickable(onClickLabel="Details zeigen") { open() }
        .testTag("offer-$index").padding(horizontal=10.dp,vertical=8.dp),
        horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.anchor(anchor,key)) { medium() }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            FitWords(d.name,Milk,16f,11f,2,Modifier.fillMaxWidth(),FontWeight.Bold)
            if(!o.sold && !fits)Text("Alle Plätze belegt",color=Rose,fontSize=11.sp,lineHeight=14.sp,maxLines=1)
            // The whole effect in sight: a long one gets smaller or a fourth line instead of three dots.
            FitWords(d.effect,Milk,13f,9f,when { level>=4->2;tight->3;else->4 },Modifier.fillMaxWidth(),FontWeight.SemiBold)
        }
        if(!o.sold)Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            BuyKey(if(price==0)"Gratis nehmen" else "Kaufen für $price Funken",if(price==0)null else "$price",ready,color) { buy() }
            if(v.has("makeorbuy"))NebulaChip("Selbst bauen",Sea) { if(fits && !vm.busy)vm.buy(index,true) }
        } else Label("Verkauft",Haze)
    }
}
/** The small buy key in a shop row. */
@Composable private fun BuyKey(label:String,price:String?,ready:Boolean,tint:Color,modifier:Modifier=Modifier,click:()->Unit) {
    val colors=remember(tint) { nebulaOf(tint) }
    // On narrow phones and with large text the price goes under the word, so the description beside it keeps its room.
    val narrow=androidx.compose.ui.platform.LocalConfiguration.current.let { it.screenWidthDp/it.fontScale<360 }
    NebulaKey(ready,colors,modifier,corner=20.dp,amp=1.8.dp,seed=seedOf(label),minHeight=44.dp,
        pad=PaddingValues(horizontal=if(narrow)12.dp else 14.dp,vertical=6.dp),
        semantics={ text=androidx.compose.ui.text.AnnotatedString(label);role=Role.Button;if(!ready)disabled() },onClick=click) { ink->
        if(narrow && price!=null)Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Text("Kaufen",color=ink,fontWeight=FontWeight.Bold,fontSize=12.sp,lineHeight=14.sp,style=TextStyle(shadow=NebulaShadow))
            Row(verticalAlignment=Alignment.CenterVertically) {
                Spark(Modifier.size(13.dp))
                Spacer(Modifier.width(3.dp))
                Text(price,color=ink,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=15.sp)
            }
        } else if(price!=null)Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Kaufen",color=ink,fontWeight=FontWeight.ExtraBold,fontSize=14.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
            Spacer(Modifier.width(8.dp))
            Spark(Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(price,color=ink,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.ExtraBold,fontSize=14.sp,maxLines=1)
        } else Text(label,color=ink,fontWeight=FontWeight.ExtraBold,fontSize=14.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
    }
}
/** Only what stands in the way or lasts longer than one fight, in one short line. */
private fun note(o:Offer,v:Voyage):String?=when {
    o.kind==OfferKind.UPGRADE->if(v.modules.isEmpty())"Kaufe zuerst ein Modul." else null
    o.kind==OfferKind.VOUCHER->"Gilt für die ganze Reise."
    o.key==PackKind.TOOLS.name && v.tools.size>=v.toolSlots->"Gerade ist kein Werkzeugplatz frei."
    o.key==PackKind.MODULES.name && v.freeSlots==0->"Gerade ist kein Modulplatz frei."
    else->null
}
private fun offerTint(o:Offer):Color=when(o.kind) {
    OfferKind.UPGRADE->if(o.key==Upgrade.CHOICE.name)rarityColor(Rarity.LEGENDARY) else Color(0xff56dcba)
    OfferKind.PACK->when(PackKind.valueOf(o.key)) { PackKind.STARS->Color(0xffffc84a);PackKind.TOOLS->Color(0xff4fd6c4);PackKind.MODULES->Color(0xffae78ff) }
    else->Color(0xffff6f86)
}
/** The face of a smaller good: icon, price and name on a drop of liquid in its colour. */
@Composable private fun OfferFace(title:String,glyph:Int,price:Int,sold:Boolean,ready:Boolean,compact:Boolean) {
    Column(verticalArrangement=Arrangement.spacedBy(if(compact)2.dp else 4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
            Glyph(glyph,NebulaInk,Modifier.size(18.dp))
            Spacer(Modifier.weight(1f))
            if(sold)Text("Verkauft",color=NebulaInk.copy(.7f),fontSize=11.sp)
            else {
                Spark(Modifier.size(14.dp),if(ready)SparkTone else Haze)
                Text("$price",color=NebulaInk,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=14.sp)
            }
        }
        FitWords(title,NebulaInk,15f,9f,2,Modifier.fillMaxWidth(),FontWeight.Bold)
    }
}
@Composable private fun OtherOffer(vm:Cabin,v:Voyage,o:Offer,index:Int,described:Boolean,modifier:Modifier=Modifier) {
    val price=v.price(o)
    val fx=LocalSound.current
    val (title,text,glyph)=when(o.kind) {
        OfferKind.UPGRADE->Upgrade.valueOf(o.key).let { Triple(it.title,it.text,if(it==Upgrade.RANDOM)G.DICE else 2) }
        OfferKind.PACK->PackKind.valueOf(o.key).let { Triple(it.title,it.text,G.CARDS) }
        else->Voucher.valueOf(o.key).let { Triple(it.title,it.text,9) }
    }
    val ready=!o.sold && v.funds>=price && !vm.busy && (o.kind!=OfferKind.UPGRADE || v.modules.isNotEmpty())
    val tone=offerTint(o)
    val colors=remember(tone) { nebulaOf(tone) }
    val bubbles=LocalBubbles.current
    val anchor=rememberAnchor()
    val key="other-$index-${o.key}"
    val liquid=rememberLiquid()
    val source=remember { MutableInteractionSource() }
    val corner=20.dp
    val face:@Composable ()->Unit={
        Box(Modifier.fillMaxSize().nebula(colors,!o.sold,.85f,veil=.16f,amp=1.6.dp,corner=corner,glow=false,seed=seedOf(title)).padding(12.dp)) {
            OfferFace(title,glyph,price,o.sold,ready,!described)
        }
    }
    Box(modifier.anchor(anchor,key).graphicsLayer { alpha=if(o.sold).5f else 1f }.springy(source).jelly(liquid)
        .clickable(source,null,role=Role.Button,onClickLabel="Details zeigen") {
            fx.cue(Cue.TAP)
            bubbles?.fromRounded(key,anchor,colors,corner,title,face) { close->
                BubbleText(text,17,weight=FontWeight.SemiBold)
                note(o,v)?.let { BubbleText(it,14,NebulaInk.copy(.86f)) }
                if(o.sold)BubbleText("Schon gekauft.",14,NebulaInk.copy(.8f))
                else if(o.kind==OfferKind.UPGRADE) {
                    val choose=o.key==Upgrade.CHOICE.name
                    var chosen by remember { mutableStateOf<Int?>(null) }
                    if(choose)for(m in v.modules) {
                        val on=chosen==m.uid
                        val press=remember(m.uid) { MutableInteractionSource() }
                        Column(Modifier.fillMaxWidth().testTag("tune-"+m.uid).springy(press)
                            .choice(on,tint(m.def),16.dp,m.uid)
                            .clickable(press,null,role=Role.RadioButton) { chosen=m.uid;fx.notch() }
                            .semantics { selected=on }.padding(12.dp)) {
                            BubbleText((if(on)"✓ " else "")+m.def.name+(if(m.upgrades>0)" · Stufe "+m.upgrades else ""),15,tint(m.def),FontWeight.Bold)
                            if(on)BubbleText(m.def.effect,14)
                            BubbleText(m.upgradePreview(),14)
                            if(m.lease>0)BubbleText("Geleast",13,Honey)
                        }
                    }
                    BuyKey("Aufwerten für $price Funken",null,ready && (!choose || chosen!=null),tone,Modifier.fillMaxWidth().testTag("tune-buy")) {
                        fx.cue(Cue.BUY);vm.buy(index,targetUid=chosen);close()
                    }
                }
                else BuyKey("Kaufen für $price Funken","$price",ready,tone,Modifier.fillMaxWidth()) { fx.cue(Cue.BUY);vm.buy(index);close() }
            }
        }
        .semantics { contentDescription="$title, $text, "+if(o.sold)"verkauft" else "$price Funken" }
        .testTag("offer-$index").liquidTouch(liquid)
        .nebula(colors,!o.sold,.85f,veil=.16f,amp=1.6.dp,corner=corner,glow=ready,seed=seedOf(title),liquid=liquid).padding(12.dp)) {
        OfferFace(title,glyph,price,o.sold,ready,!described)
    }
}

@Composable fun PackOverlay(vm:Cabin,v:Voyage) {
    val p=v.pack ?: return
    val calm=LocalCalm.current
    Dialog(onDismissRequest={},properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnClickOutside=false,dismissOnBackPress=false)) {
        Column(Modifier.padding(14.dp).widthIn(max=560.dp).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Panel)
            .border(1.dp,Hairline,RoundedCornerShape(32.dp))
            .verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Label(p.kind.title,Honey)
            Title("Wähle eine Karte",24)
            Copy(p.kind.text,Milk,14)
            p.choices.forEachIndexed { i,key->
                val appear=remember(p) { Animatable(if(calm)1f else 0f) }
                LaunchedEffect(appear) { if(!calm){kotlinx.coroutines.delay(90L*i);appear.animateTo(1f,spring(.6f,300f))} }
                val (title,text,color,enabled)=when(p.kind) {
                    PackKind.STARS->Format.valueOf(key).let { f->
                        val level=(v.stars[f] ?: 0)+1
                        Quad(f.title+" · Stufe $level","+${f.starEnergy} Farbe, Multiplikator +${f.starFocus}",formatTint(f),true)
                    }
                    PackKind.TOOLS->Tool.valueOf(key).let { Quad(it.title,it.text,Sea,v.tools.size<v.toolSlots) }
                    PackKind.MODULES->moduleByKey.getValue(key).let { d->
                        val ed=p.editions.getOrElse(i){Edition.NONE}
                        Quad(d.name+if(ed!=Edition.NONE)" · ${ed.title}" else "",d.effect,tint(d),v.canInstall(key,ed))
                    }
                }
                Row(Modifier.fillMaxWidth().graphicsLayer {
                    alpha=appear.value.coerceIn(0f,1f);rotationY=(1-appear.value)*70f;translationY=(1-appear.value)*40f
                }.choice(enabled,color,22.dp,i*17+3)
                    .clickable(enabled=enabled && !vm.busy){vm.pick(i)}.testTag("pick-$i").padding(14.dp),
                    horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    if(p.kind==PackKind.MODULES)Emblem(moduleByKey.getValue(key).family,color,Modifier.size(40.dp))
                    else Glyph(if(p.kind==PackKind.STARS)19 else Tool.valueOf(key).glyph,color,Modifier.size(30.dp))
                    Column(Modifier.weight(1f)) {
                        Title(title,17)
                        Copy(text,Milk,13)
                        if(!enabled)Copy("Kein freier Platz",Rose,12)
                    }
                }
            }
            TextButton({vm.skipPack()},Modifier.fillMaxWidth(),enabled=!vm.busy){Text("Überspringen",color=Haze)}
        }
    }
}
private data class Quad(val a:String,val b:String,val c:Color,val d:Boolean)

/** Expected hit rates for the three certainty levels in certainty-based marking. */
private val expectation=listOf("unter 67 %","67 bis 80 %","über 80 %")
/** [calib] holds right and wrong answers per stated certainty: Ahnung, Ziemlich sicher, Todsicher. */
@Composable fun Calibration(calib:List<Int>) {
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        for(level in 1..3) {
            val c=Certainty.of(level)!!
            val n=calib[(level-1)*2]+calib[(level-1)*2+1]
            val rate=if(n==0)-1.0 else calib[(level-1)*2].toDouble()/n
            Line {
                Column(Modifier.weight(1f)) {
                    Label(c.title,listOf(Sea,Volt,Flare)[level-1])
                    Copy("$n Antworten · passend wären ${expectation[level-1]}",size=12)
                }
                Digit(if(rate<0)"–" else "${(rate*100).roundToInt()} %",18)
            }
            val track=Haze.copy(.18f)
            val fill=listOf(Sea,Volt,Flare)[level-1]
            Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                drawRoundRect(track,cornerRadius=CornerRadius(size.height/2))
                if(rate>0)drawRoundRect(fill,size=Size(size.width*rate.toFloat(),size.height),cornerRadius=CornerRadius(size.height/2))
                val band=when(level){1->0f to .67f;2->.67f to .8f;else->.8f to 1f}
                drawRect(fill.copy(.25f),Offset(size.width*band.first,0f),Size(size.width*(band.second-band.first),size.height))
            }
        }
    }
}

/** What a flight has done for the galaxy, in one sentence. */
private fun lit(worlds:Int)=if(worlds==1)"Eine Welt leuchtet wieder" else "$worlds Welten leuchten wieder"
@Composable fun RunSummary(vm:Cabin,s:Save,v:Voyage) {
    val st=v.stats
    val victory=st.exams>0
    val context=LocalContext.current
    val share={
        val text=buildString {
            appendLine("Allgorithmus · Sternenreise")
            appendLine("${v.pilot.title} · ${v.mode.title}")
            appendLine("Bis System ${v.system} gekommen"+if(st.exams>0)" · ${st.exams} Prüfungen bestanden" else "")
            if(st.won>0)appendLine(lit(st.won))
            appendLine("${number(v.score)} Punkte · beste Karte ${number(st.bestGain)}")
            append("${st.correct} von ${st.answered} Antworten richtig")
        }
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Ergebnis teilen"))
    }
    // What the journey was stays in the middle, the way home always lies at the foot like on every other page.
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
      Column(Modifier.weight(1f).softScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Line {
            Mascot(v.pilot,Modifier.size(84.dp),mood=if(victory)Mood.CHEER else Mood.CALM)
            Column(Modifier.weight(1f)) {
                Label("Ergebnis",Haze)
                Title("System ${v.system}",30,if(victory)Honey else Milk)
            }
        }
        if(st.won>0)Copy(lit(st.won)+".",Milk)
        if(st.exams>0)Copy(if(st.exams==1)"Eine Prüfung bestanden" else "${st.exams} Prüfungen bestanden",Milk)
        val place=s.ranking.indexOfFirst { it.id==v.id }
        if(place>=0) {
            val accent=when(place) { 0->Honey; 1->Sea; 2->Iris; else->Milk }
            val shape=RoundedCornerShape(22.dp)
            Line(Modifier.clip(shape).background(accent.copy(.1f)).border(1.dp,accent.copy(.32f),shape)
                .semantics(mergeDescendants=true) {}.padding(horizontal=16.dp,vertical=12.dp)) {
                Glyph(G.FLAG,accent,Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Copy(when {
                        place==0 && s.ranking.size>1->"Neuer Rekord!"
                        place==0->"Dein erster Eintrag!"
                        else->"Platz ${place+1} von ${s.ranking.size}"
                    },Milk,14)
                }
                Digit("#${place+1}",30,accent)
            }
        }
        // Six numbers in two rows, no box around them.
        val figures=listOf(Triple("Punkte",short(v.score.toDouble()),Honey),Triple("Beste Karte",short(st.bestGain.toDouble()),Volt),
            Triple("Richtig","${st.correct}/${st.answered}",Milk),Triple("Längste Serie","${st.bestStreak}",Chain),
            Triple("Revanchen","${st.rematch}",Sea),Triple("Wiederholt","${st.due}",Honey))
        for(row in figures.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            for((label,value,tone) in row)Column(Modifier.weight(1f).semantics(mergeDescendants=true) {}) {
                Digit(value,20,tone)
                Text(label,color=Haze,fontSize=12.sp,maxLines=1)
            }
        }
        // The ship as it flew last, and what made its best card.
        if(v.modules.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Label("Deine Module",Haze)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                for(module in v.modules)key(module.uid) { ModuleTile(module,v) }
            }
        }
        if(st.bestNote.isNotBlank())Copy("Beste Karte mit ${st.bestNote}",size=13)
        if(st.wrong.isNotEmpty())Fold("Kommt wieder · ${st.wrong.size}","Diese Fragen übst du bald noch einmal") {
            for(id in st.wrong.take(12)) vm.mind.byId[id]?.let { q-> Copy("LF ${q.field} · ${q.topic}",Milk,14) }
        }
        Standings(s,v.id)
      }
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Action("Zur Startseite",!vm.busy,Sea,3){vm.endRun()} }
            KeyButton(G.SHARE,"Ergebnis teilen",Iris,click=share)
        }
    }
}
