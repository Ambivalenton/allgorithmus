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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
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

/** Short names of the twelve learning fields as the catalog uses them. */
fun fieldTitle(f:Int)=when(f) {
    1->"Unternehmen und Rolle"; 2->"IT-Arbeitsplatz"; 3->"Netzwerke"; 4->"IT-Sicherheit"; 5->"Software und Daten"
    6->"Service"; 7->"Projekte"; 8->"Beschaffung"; 9->"IT-Lösungen betreiben"; 10->"Kaufmännische Steuerung"
    11->"Datenanalyse"; 12->"Digitalisierung und Prozesse"; else->"Gemischt"
}
/**
 * Six clear, nameable colours for the task formats: blue, yellow, violet, orange, green and red. They are fuller than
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
    })
}
val cometRules=listOf("Ziele +25 %","Gesteinsplaneten zahlen keine Funken","Revanche erst nach drei Kämpfen","Ein Tausch weniger",
    "Rivalen mit zwei Regeln","Zeitlimit im ganzen Lauf","Module verfallen nach acht Kämpfen","Nur eine Hülle")

// ---- Shared pieces --------------------------------------------------------------------------

@Composable fun Hulls(v:Voyage) {
    Row(Modifier.semantics(mergeDescendants=true) { contentDescription="Hüllen ${v.hulls} von ${v.hullsMax}" },
        horizontalArrangement=Arrangement.spacedBy(1.dp)) {
        repeat(v.hullsMax) { i->
            val whole=i<v.hulls
            val beat by animateFloatAsState(if(whole)1f else .78f,spring(.4f,500f),label="Hülle")
            Glyph(7,if(whole)Rose else Haze.copy(.3f),Modifier.size(20.dp).graphicsLayer { scaleX=beat;scaleY=beat })
        }
    }
}
@Composable fun Funds(n:Int) {
    val calm=LocalCalm.current
    val shape=RoundedCornerShape(12.dp)
    Row(Modifier.clip(shape).background(Honey.copy(.14f)).border(1.dp,Honey.copy(.32f),shape).padding(start=7.dp,end=10.dp,top=4.dp,bottom=4.dp)
        .semantics(mergeDescendants=true) { contentDescription="$n Funken" },verticalAlignment=Alignment.CenterVertically) {
        Glyph(G.COIN,Honey,Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        AnimatedContent(n,transitionSpec={
            if(calm)fadeIn(snap()) togetherWith fadeOut(snap())
            else if(targetState>initialState)(slideInVertically { it }+fadeIn()) togetherWith (slideOutVertically { -it }+fadeOut())
            else (slideInVertically { -it }+fadeIn()) togetherWith (slideOutVertically { it }+fadeOut())
        },label="Funken") { Digit("$it",16,Honey) }
    }
}
/** The heads-up display of a run: menu, mode and system, hulls and funds. */
@Composable fun VoyageBar(v:Voyage,board:()->Unit) {
    Line {
        Knob(17,"Bordcomputer",click=board)
        Column(Modifier.weight(1f)) {
            Text("Halt ${v.stop.coerceIn(0,2)+1} von 3 · "+v.mode.title+(if(v.comet>0)" · Komet ${v.comet}" else ""),
                color=if(v.examAt(v.system))Rose else Haze,fontWeight=FontWeight.SemiBold,fontSize=12.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text("System ${v.system}",color=Milk,fontFamily=Display,fontWeight=FontWeight.Bold,fontSize=18.sp,lineHeight=22.sp,maxLines=1)
        }
        if(v.streak>0)StreakBadge(v.streak)
        Hulls(v)
        Funds(v.funds)
    }
}
/**
 * Ada's short tip during the first flights: her face, one sentence and a close key on a quiet, evenly rounded panel.
 * It disappears for good once dismissed.
 */
@Composable fun AdaHint(s:Save,v:Voyage?,key:String,text:String,vm:Cabin) {
    val show=key !in s.meta.hints && (v?.tutorial==true || s.meta.runs<=2)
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

/** Ring colours mark editions on cards and modules. */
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

@Composable fun ModuleTile(m:Owned,v:Voyage,modifier:Modifier=Modifier) {
    val d=m.def
    val f=v.fight
    val off=m.idle>0 || (f!=null && (m.uid in f.disabled || (Rule.PRIVACY in f.rules && d.family==Family.ECONOMY)))
    val status=when {
        m.lease>0->"Rate ${m.lease}" to Sea
        m.idle>0->"im Bau ${m.idle}" to Haze
        m.life>0->"noch ${m.life}" to Rose
        else->null
    }
    MediumTile(d,modifier,off,editionBrush(m.edition),m.counter+m.bonus.values.sum(),status)
}
/** Modules act from left to right. Long press and drag to reorder; TalkBack offers the same as actions. */
@Composable fun ModuleRail(vm:Cabin,v:Voyage,editable:Boolean=true,empty:Boolean=true,open:(Owned)->Unit) {
    val density=LocalDensity.current
    val slot=with(density){ 70.dp.toPx() }
    var dragging by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }
    val modules=v.modules
    val target=if(dragging<0)-1 else (dragging+(offset/slot).roundToInt()).coerceIn(0,(modules.size-1).coerceAtLeast(0))
    val fx=LocalSound.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("modules"),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        modules.forEachIndexed { i,m->
            key(m.uid) {
                val shift=when {
                    dragging<0 || i==dragging->0f
                    i in (dragging+1)..target->-slot
                    i in target until dragging->slot
                    else->0f
                }
                val moved by animateFloatAsState(shift,spring(.8f,500f),label="Platz")
                ModuleTile(m,v,Modifier.zIndex(if(i==dragging)1f else 0f).testTag("module-$i")
                    .graphicsLayer {
                        translationX=if(i==dragging)offset else moved
                        val lift=if(i==dragging)1.08f else 1f
                        scaleX=lift;scaleY=lift
                    }
                    .semantics {
                        if(editable)customActions=listOfNotNull(
                            if(i>0)CustomAccessibilityAction("Nach links"){vm.moveModule(i,i-1);true} else null,
                            if(i<modules.lastIndex)CustomAccessibilityAction("Nach rechts"){vm.moveModule(i,i+1);true} else null)
                    }
                    .pointerInput(m.uid,i,editable) {
                        if(editable)detectDragGesturesAfterLongPress(
                            onDragStart={ dragging=i;offset=0f;fx.cue(Cue.TAP) },
                            onDrag={ change,amount->
                                change.consume()
                                val was=(offset/slot).roundToInt()
                                offset+=amount.x
                                // A notch each time the module passes a neighbour's slot.
                                if((offset/slot).roundToInt()!=was && (i+(offset/slot).roundToInt()) in modules.indices)fx.notch()
                            },
                            onDragEnd={
                                val to=(i+(offset/slot).roundToInt()).coerceIn(0,modules.lastIndex)
                                dragging=-1;offset=0f
                                if(to!=i)vm.moveModule(i,to)
                            },
                            onDragCancel={ dragging=-1;offset=0f })
                    }
                    .clickable(onClickLabel="Details") { open(m) })
            }
        }
        if(empty)repeat(v.freeSlots) { MediumSlot(seed=modules.size+it) }
    }
}

@Composable fun ModuleSheet(vm:Cabin,v:Voyage,m:Owned,close:()->Unit) {
    val d=m.def
    val fx=LocalSound.current
    val color=tint(d)
    val index=v.modules.indexOfFirst { it.uid==m.uid }
    val canEdit=v.fight?.active?.let { it<0 } ?: true
    ModalBottomSheet(onDismissRequest=close,containerColor=Panel) {
        Column(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(bottom=24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Line {
                Emblem(d.family,color,Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Title(d.label,24)
                    Label(d.rarity.title+" · "+d.family.title,tint(d.rarity))
                }
            }
            Copy(d.effect,Milk,18)
            Tile(tint=Loft,pad=14) {
                Label("Fachbegriff",Sea)
                Copy(d.term,Milk,15)
            }
            if(m.edition!=Edition.NONE)Pill(m.edition.title+" · "+m.edition.effect,Iris)
            if(m.counter>0)Pill("Gewachsen · +${m.counter}",Lime)
            if(m.bonus.isNotEmpty())Copy("Kaizen · "+m.bonus.entries.joinToString { "${it.key.title} +${it.value}" },Lime,14)
            if(m.lease>0)Copy("Leasing: noch ${m.lease} Raten zu je 2 Funken. Danach gehört das Modul dir.",Sea,14)
            if(m.life>0)Copy("Verfällt nach ${m.life} weiteren Kämpfen.",Rose,14)
            if(d.key=="nutzwertanalyse") {
                Label("Gewichtetes Format")
                FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    for(f in Format.entries)FilterChip(m.param==f.ordinal,{fx.notch();vm.weigh(m.uid,f)},{Text(f.title)},enabled=canEdit)
                }
            }
            if(index>=0 && v.modules.size>1)Line {
                OutlinedButton({vm.moveModule(index,index-1)},Modifier.weight(1f),enabled=canEdit && index>0){Text("Nach links")}
                OutlinedButton({vm.moveModule(index,index+1)},Modifier.weight(1f),enabled=canEdit && index<v.modules.lastIndex){Text("Nach rechts")}
            }
            val value=v.sellValue(m)
            OutlinedButton({vm.sell(m.uid);close()},Modifier.fillMaxWidth().heightIn(min=50.dp),enabled=canEdit && !vm.busy) {
                Text(if(m.lease>0)"Zurückgeben" else "Verkaufen · +$value Funken",color=Rose)
            }
        }
    }
}

@Composable fun ToolShelf(vm:Cabin,v:Voyage,selected:Int,fight:Boolean) {
    var open by remember { mutableIntStateOf(-1) }
    // Empty slots say nothing worth the room; the shelf appears with the first tool.
    if(v.tools.isEmpty())return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Label("Werkzeug ${v.tools.size}/${v.toolSlots}",Haze)
        v.tools.forEachIndexed { i,t->
            AssistChip({open=i},{Text(t.title)},leadingIcon={Glyph(t.glyph,Sea,Modifier.size(18.dp))},modifier=Modifier.testTag("tool-$i"))
        }
    }
    val tool=v.tools.getOrNull(open)
    if(tool!=null)AlertDialog(onDismissRequest={open=-1},icon={Glyph(tool.glyph,Sea,Modifier.size(28.dp))},
        title={Title(tool.title,22)},
        text={Copy(tool.text+if(tool.target)"\n\nWirkt auf die ausgewählte Handkarte." else "",Milk)},
        dismissButton={TextButton({vm.discard(open);open=-1}){Text("Abwerfen",color=Rose)}},
        confirmButton={TextButton({vm.use(open,selected);open=-1},enabled=fight && !vm.busy && (!tool.target || selected>=0)){
            Text(if(fight)"Einsetzen" else "Nur im Kampf")
        }})
}

// ---- Cards ----------------------------------------------------------------------------------

private val formatCode=mapOf(Format.CHOICE to "A",Format.GAP to "L",Format.MULTI to "M",Format.NUMBER to "R",Format.TYPED to "G",Format.FREE to "F")
/**
 * A hand card in the manner of a playing card: format and learning field in the corner, the field's planet in the
 * window, energy × focus at the foot. Seals sit as a ribbon across the corner, editions add a moving foil.
 */
/**
 * One card of the hand. [room] is the part of the card that stays visible in the fan; the face lays out its text
 * only there, so no word ever disappears under the neighbouring card.
 */
@Composable fun GameCard(card:Card,q:Exercise?,printed:Pair<Int,Int>,selected:Boolean,locked:Boolean,modifier:Modifier,room:Dp=Dp.Unspecified,strip:Boolean=false) {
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
            Text(card.format.title,color=color,fontSize=9.sp,lineHeight=11.sp,fontWeight=FontWeight.Bold,maxLines=1)
            FitWords(q?.topic ?: "",Milk,14.5f,8.5f,if(narrow)6 else 5,Modifier.fillMaxWidth().weight(1f))
            Box(Modifier.fillMaxWidth()) {
                // Only the points the card is worth, energy times multiplier already worked out. The raised card names the unit.
                val points=printed.first*printed.second
                // One line that shrinks to fit: with a large system font "60 Punkte" must not wrap and lose its unit.
                BasicText(if(selected)"${number(points.toDouble())} Punkte" else number(points.toDouble()),Modifier.align(Alignment.Center).testTag("points"),
                    numerals.merge(TextStyle(color=Milk,fontSize=if(selected)13.sp else 12.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)),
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
                val locked=project && i>0
                // A card lies under its right neighbour; only its left strip shows. The chosen and the last card are whole.
                val room=if(active || i==n-1)width else min(width,step)
                GameCard(card,q,printed,active,locked,room=room,strip=room<width,modifier=Modifier.zIndex(if(active)10f else i.toFloat()).offset { IntOffset(x.roundToPx(),lift.roundToPx()) }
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
                        contentDescription="${card.format.title}, ${q?.subject}, Lernfeld ${q?.field}, ${q?.topic}, ${printed.first*printed.second} Punkte"+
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
@Composable private fun MapArrows(index:Int,count:Int,what:String,modifier:Modifier=Modifier,step:(Int)->Unit) {
    val fx=LocalSound.current
    @Composable fun Arrow(forward:Boolean) {
        val next=(index+(if(forward)1 else -1)).mod(count)
        Box(Modifier.size(46.dp).clip(CircleShape).background(Night.copy(.6f)).border(1.dp,Hairline,CircleShape)
            .clickable(role=Role.Button) { fx.cue(Cue.TAP);step(next) }
            .semantics { contentDescription=(if(forward)"Nächstes Ziel" else "Vorheriges Ziel")+": $what ${next+1} von $count" },
            contentAlignment=Alignment.Center) {
            Glyph(if(forward)3 else G.BACK,Milk,Modifier.size(18.dp))
        }
    }
    Row(modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Arrow(false)
        Spacer(Modifier.weight(1f))
        Arrow(true)
    }
}

/** A landing site: what it trains, what it costs, what it pays. Open on the sky, without a frame. */
@Composable private fun PlanetCard(vm:Cabin,v:Voyage,b:Body,due:Int,go:(()->Unit)->Unit) {
    val tone=subjectTone(b.subject)
    val sky=v.here
    val reward=if(v.comet>=2 && b.kind==Stop.SMALL)0 else b.kind.reward
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            BodyPortrait(b,Modifier.size(54.dp))
            Column(Modifier.weight(1f)) {
                Text(b.subject.title,color=tone,fontWeight=FontWeight.Bold,fontSize=13.sp,lineHeight=16.sp,
                    maxLines=1,overflow=TextOverflow.Ellipsis)
                Lettered(b.name,sky.tongue,sky.script,22,modifier=Modifier.padding(vertical=1.dp))
                Text(buildAnnotatedString {
                    pushStyle(SpanStyle(color=Milk,fontWeight=FontWeight.SemiBold)); append(b.kind.title); pop()
                    append(" · "+b.kind.text)
                },color=Haze,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        if(due>0)Text(if(due==1)"1 Wiederholung fällig" else "$due Wiederholungen fällig",color=Rose,fontWeight=FontWeight.SemiBold,fontSize=13.sp)
        Readouts {
            Readout(G.TARGET,"Ziel",short(v.target(site=b.index)),Honey,Modifier.weight(1f))
            Readout(G.COIN,"Beute",if(b.kind==Stop.DWARF)"Paket" else "+$reward",Sea,Modifier.weight(1f))
            Readout(G.MOON,"Monde",if(b.moonCount==0)"keine" else "${b.moonCount}",Milk,Modifier.weight(1f))
        }
        if(b.moons.isNotEmpty())Text("Im Orbit: "+b.moons.joinToString(" · ") { it.title },color=Haze,fontSize=12.sp,lineHeight=16.sp,
            maxLines=1,overflow=TextOverflow.Ellipsis)
        if(b.gloss.isNotEmpty())Text(b.gloss,color=Haze.copy(.8f),fontSize=11.sp,lineHeight=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
    // A planet with moons opens its orbit first, one without is landed on straight away. Either way the rocket flies there.
    Action(if(b.moons.isNotEmpty())"Anfliegen" else "Landen",vm.hasGame && !vm.busy,Iris,23){ go { vm.approach(b.index) } }
}

/** The centre: the rival of the chosen star, the singularity or the examination board. */
@Composable private fun StarCard(vm:Cabin,v:Voyage,go:(()->Unit)->Unit) {
    val rivals=v.rivalsAt(v.system)
    val rival=v.rivalAt(v.system)
    val boss=rivalOf(rival) ?: return
    val cls=v.star
    val exam=rival==COMMISSION_ID
    val hole=rival==SINGULARITY_ID
    val tint=when { hole->Iris; exam->Honey; else->Rose }
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Line {
            if(hole)HolePortrait(Modifier.size(58.dp)) else Sun(rival,Modifier.size(58.dp),boss.name,cls.takeIf { !exam })
            Column(Modifier.weight(1f)) {
                Label(when { exam->"Prüfung"; hole->"Schwarzes Loch"; else->cls?.title ?: "Stern" },tint)
                Title(boss.name,24)
            }
        }
        Copy(if(hole)"Ereignishorizont · keine Antwortoptionen" else "Thema: ${boss.topic}",Milk,14)
        Copy("„${boss.quote}“",Haze,13)
        for(rule in v.rulesFor(rival)) {
            Row(verticalAlignment=Alignment.Top,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Glyph(19,tint,Modifier.padding(top=3.dp).size(13.dp))
                Text(buildAnnotatedString {
                    pushStyle(SpanStyle(color=tint,fontWeight=FontWeight.SemiBold)); append(rule.title); pop()
                    append(" · "+rule.text)
                },color=Milk,fontSize=14.sp,lineHeight=19.sp)
            }
        }
        Readouts {
            Readout(G.TARGET,"Ziel",short(v.target()),Honey,Modifier.weight(1f))
            Readout(G.COIN,"Beute",when { hole->"+5 · Legende"; exam->"+10"; else->"+${Stop.SUN.reward+(cls?.bonus ?: 0)}" },Sea,Modifier.weight(1f))
            if(cls!=null && !exam)Readout(19,"Klasse",cls.letter,Color(cls.tone),Modifier.weight(1f))
        }
    }
    Action("Herausfordern",vm.hasGame && !vm.busy,tint,23){ go { vm.enter() } }
}

/** The system map: the living orrery on top, the chosen target below. */
@Composable fun StarMap(vm:Cabin,s:Save,v:Voyage,lab:()->Unit) {
    var board by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Owned?>(null) }
    if(board)Board(vm,v,{board=false},{vm.retire()})
    detail?.let { m->ModuleSheet(vm,v,m){detail=null} }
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
    val rivals=v.rivalsAt(v.system)
    Screen(12) {
      SkyColumn(viewport,14.dp,200.dp,440.dp,above={
        VoyageBar(v){board=true}
        AdaHint(s,v,"map","Wähle mit den Pfeilen ein Ziel. Gasriesen sind schwer, zahlen aber mehr. Nach zwei Landungen wartet der Stern.",vm)
        if(centre && rivals.size>1)AdaHint(s,v,"suns","Jeder Stern hat eine eigene Rivalin oder einen eigenen Rivalen. Tippe einen Stern an oder blättere mit den Pfeilen.",vm)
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
            Orrery(sky,v.visited,if(centre)v.sun else target?.index ?: -1,centre,{ if(!vm.busy && !flight.isRunning)vm.select(it) },Modifier.fillMaxSize(),rivals) { flight.value }
            Box(Modifier.fillMaxSize().padding(horizontal=20.dp)) {
            if(centre && rivals.size>1)MapArrows(v.sun,rivals.size,"Stern",Modifier.align(Alignment.BottomCenter)) { vm.select(it) }
            else if(target!=null && open.size>1)MapArrows(open.indexOfFirst { it.index==target.index }.coerceAtLeast(0),open.size,"Planet",
                Modifier.align(Alignment.BottomCenter)) { vm.select(open[it].index) }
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
            else ((slideInHorizontally(tween(340,easing=FastOutSlowInEasing)) { it/3*dir }+fadeIn(tween(260,delayMillis=60))) togetherWith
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

/** The opponent in the centre of the table: its planet or sun inside an orbit that fills with the score. */
@Composable private fun Opponent(v:Voyage,f:Fight,modifier:Modifier=Modifier) {
    val calm=LocalCalm.current
    val rival=rivalOf(f.rival)
    val fraction=(f.score/f.target.coerceAtLeast(1.0)).toFloat().coerceIn(0f,1f)
    val shown by animateFloatAsState(fraction,if(calm)snap() else spring(.8f,140f),label="Umlauf")
    val done=f.score>=f.target
    val ring=if(done)Honey else Volt
    val track=Haze.copy(.18f)
    val gap=Night.copy(.7f)
    val spin=if(calm)null else drift(9000)
    BoxWithConstraints(modifier) {
    val compact=maxWidth<275.dp
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants=true) {
        contentDescription="Ziel ${number(f.score)} von ${number(f.target)}"
        progressBarRangeInfo=ProgressBarRangeInfo(fraction,0f..1f)
    },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(compact)8.dp else 12.dp)) {
        Box(Modifier.size(if(compact)80.dp else 104.dp).drawBehind {
            val stroke=7.dp.toPx()
            val inset=stroke/2+3.dp.toPx()
            val box=Size(size.width-2*inset,size.height-2*inset)
            val corner=Offset(inset,inset)
            drawCircle(Brush.radialGradient(listOf(ring.copy(if(done).35f else .16f),Color.Transparent)),size.minDimension*.62f)
            drawArc(track,0f,360f,false,corner,box,style=Stroke(stroke))
            for(q in 0 until 4)rotate(q*90f) { drawLine(gap,Offset(size.width/2,inset-stroke/2),Offset(size.width/2,inset+stroke/2),2.dp.toPx()) }
            if(shown>0f) {
                drawArc(ring.copy(.25f),-90f,360f*shown,false,corner,box,style=Stroke(stroke*2.2f,cap=StrokeCap.Round))
                drawArc(ring,-90f,360f*shown,false,corner,box,style=Stroke(stroke,cap=StrokeCap.Round))
                val a=Math.toRadians((-90.0+360.0*shown))
                val r=box.width/2
                val head=center+Offset((r*kotlin.math.cos(a)).toFloat(),(r*kotlin.math.sin(a)).toFloat())
                star(head,6.dp.toPx(),Color.White)
            }
            val t=(spin?.value ?: 0f)*360f
            rotate(t) { star(Offset(size.width/2,inset-9.dp.toPx()+2.dp.toPx()),2.5.dp.toPx(),ring.copy(.8f)) }
        },contentAlignment=Alignment.Center) {
            val arena=v.arena
            when {
                f.rival==SINGULARITY_ID->HolePortrait(Modifier.fillMaxSize(.94f))
                rival!=null->Sun(f.rival,Modifier.fillMaxSize(.7f),rival.name,v.star.takeIf { f.rival!=COMMISSION_ID })
                arena!=null->BodyPortrait(arena,Modifier.fillMaxSize(.94f))
                else->Planet(f.subject,Modifier.fillMaxSize(.86f),f.stop==Stop.BIG)
            }
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Label(if(rival!=null)rival.topic else f.subject,if(rival!=null)Haze else subjectTone(f.subject))
            val arena=v.arena
            if(rival==null && arena!=null)Lettered(arena.name,v.here.tongue,v.here.script,20) else Title(rival?.name ?: v.destination(),20)
            Row(verticalAlignment=Alignment.Bottom) {
                Digit(number(f.score),26,if(done)Honey else Milk)
                Text(" / "+short(f.target),color=Haze,style=numerals,fontSize=12.sp,modifier=Modifier.padding(bottom=3.dp))
            }
            FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                Text("Züge",color=Volt,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                Row(Modifier.heightIn(min=16.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                    repeat(f.turnsMax) { k->
                        Box(Modifier.size(width=if(compact)9.dp else 12.dp,height=6.dp).clip(CircleShape)
                            .background(if(k<f.turns)Volt else Haze.copy(.22f)))
                    }
                }
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                    Glyph(G.SWAP,Haze,Modifier.size(14.dp))
                    Text("${f.swaps}",color=Haze,style=numerals,fontWeight=FontWeight.Bold,fontSize=11.sp)
                }
            }
        }
    }
    }
}

@Composable private fun TablePilot(v:Voyage,f:Fight) {
    val last=f.last
    val turn=f.played.size
    var react by remember(f.active,turn) { mutableStateOf(last!=null && f.active<0) }
    LaunchedEffect(f.active,turn) { if(react) { delay(3600);react=false } }
    val mood=when {
        f.active>=0->Mood.FOCUS
        react && last!=null->answerMood(last.correct,last.skipped,if(last.correct)v.stats.right else v.stats.miss)
        else->Mood.CALM
    }
    val tone=when {
        !react || last==null || last.skipped->Iris
        last.correct->Sea
        else->Rose
    }
    val edge by animateColorAsState(tone.copy(.38f),if(LocalCalm.current)snap() else tween(240),label="Pilotenrahmen")
    Box(Modifier.size(56.dp).background(edge.copy(alpha=.12f),CircleShape).border(1.dp,edge,CircleShape),contentAlignment=Alignment.Center) {
        Mascot(v.pilot,Modifier.size(52.dp).testTag("table-pilot"),mood=mood,event=turn)
    }
}

@Composable fun Table(vm:Cabin,s:Save,v:Voyage,lab:()->Unit) {
    val f=v.fight ?: return
    var board by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Owned?>(null) }
    var chosen by rememberSaveable(v.id) { mutableIntStateOf(-1) }
    val project=Rule.PROJECT in f.rules
    val selected=when {
        project->f.hand.firstOrNull()?.uid ?: -1
        f.hand.any { it.uid==chosen }->chosen
        else->f.hand.firstOrNull()?.uid ?: -1
    }
    if(board)Board(vm,v,{board=false},{vm.retire()})
    detail?.let { m->ModuleSheet(vm,v,m){detail=null} }
    val rival=rivalOf(f.rival)
    Column(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        VoyageBar(v){board=true}
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.Top) {
                Opponent(v,f,Modifier.weight(1f))
                TablePilot(v,f)
            }
            if(f.rules.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                for(rule in f.rules)Pill(rule.title+" · "+rule.text,Rose)
            }
            if(rival!=null && f.played.isEmpty())Copy("„${rival.quote}“",Haze,14)
            AdaHint(s,v,"table","Wähle eine Karte und spiele sie. Richtige Antworten in Folge erhöhen den Multiplikator.",vm)
            // In a fight only the modules that act are shown; free slots matter in the shop.
            if(v.modules.isNotEmpty())ModuleRail(vm,v,f.active<0,empty=false){detail=it}
            ToolShelf(vm,v,selected,true)
            if(f.shields.isNotEmpty())Line {
                Glyph(G.SHIELD,Sea,Modifier.size(18.dp))
                Copy("Schutz bereit: "+f.shields.joinToString(),Sea,13)
            }
        }
        if(f.active>=0) {
            Tile(tint=Honey.copy(.12f)) {
                Copy("Eine Karte liegt schon im Spiel.",Milk)
                Action("Antwort fortsetzen",!vm.busy,Honey){vm.resumeTrip()}
            }
        } else {
            Hand(vm,v,f,selected){chosen=it}
            val card=f.hand.firstOrNull { it.uid==selected }
            val q=card?.let { vm.mind.byId[it.id] }
            if(card!=null && q!=null) {
                Line {
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Label(card.format.title+" · "+q.levelName,formatTint(card.format))
                        Text(q.topic,color=Milk,fontFamily=Prose,fontWeight=FontWeight.Bold,fontSize=15.sp,lineHeight=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text(if(card.seal!=Seal.NONE)card.seal.hint else q.subject,color=Haze,fontSize=12.5.sp,lineHeight=16.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                    }
                    if(v.ping) {
                        val p=remember(card.uid,vm.mind) { vm.mind.forecast(q,System.currentTimeMillis(),card.format.typed).mix }
                        Pill("Ping · ${(p*100).roundToInt()} %",Sea)
                    }
                    Column(horizontalAlignment=Alignment.End) {
                        Glyph(G.CARDS,Haze,Modifier.size(16.dp))
                        Text("${f.draw.size}",color=Haze,style=numerals,fontSize=11.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Action("Karte spielen",card!=null && !vm.busy && f.turns>0,formatTint(card?.format ?: Format.CHOICE),3){vm.play(selected)}
                }
                KeyButton(G.SWAP,"Karte tauschen, ${f.swaps} übrig",Iris,card!=null && f.swaps>0 && !vm.busy,"${f.swaps}"){vm.swap(selected)}
            }
        }
    }
}

@Composable fun Debrief(vm:Cabin,v:Voyage) {
    val o=v.outcome ?: return
    val ending=v.hulls<=0
    val fx=LocalSound.current
    // Win: a rising swell with a firm knock. Loss: the short double buzz of a miss.
    LaunchedEffect(v.id,v.system,o.won) { delay(260);if(o.won)fx.land(true) else fx.cue(Cue.LEARN) }
    Screen {
        Box(Modifier.fillMaxWidth().height(130.dp),contentAlignment=Alignment.Center) {
            if(o.nova)Supernova(Modifier.fillMaxSize()) else Sky(Modifier.fillMaxSize(),false)
            Mascot(v.pilot,Modifier.size(112.dp),mood=if(o.won)Mood.CHEER else Mood.WORRY)
        }
        if(o.nova)Copy("Der Überriese ist explodiert. Zurück bleibt ein Pulsar.",Honey)
        Title(if(o.won)"Ziel erreicht!" else "Ziel verfehlt",32,if(o.won)Honey else Rose)
        TargetGauge(o.score,o.target,label=o.stop.title)
        if(!o.won)Copy("Es fehlten ${number(o.missing)} Punkte. Falsche Antworten kommen als Revanche zurück.",Milk)
        if(o.backup)Line { Glyph(G.SHIELD,Sea); Copy("Das Backup hat die Hülle gerettet und ist verbraucht.",Milk,modifier=Modifier.weight(1f)) }
        if(o.hull)Line { Glyph(7,Rose); Copy("Hülle beschädigt · noch ${v.hulls} von ${v.hullsMax}",Milk,modifier=Modifier.weight(1f)) }
        if(o.retry)Copy("Die Prüfungskommission gibt dir eine zweite Chance.",Honey)
        o.prize?.let { prize->
            Line {
                Glyph(if(prize==PackKind.MODULES)G.FLAG else 19,Iris)
                Column(Modifier.weight(1f)) {
                    Label(if(o.rival==SINGULARITY_ID)"Legendäre Beute" else "Fund auf dem Zwergplaneten",Iris)
                    Copy(prize.title+(if(o.rival==SINGULARITY_ID)" mit legendären Modulen" else "")+". Es öffnet sich im Shop.",Milk,14)
                }
            }
        }
        if(o.items.isNotEmpty())Tile {
            Label("Abrechnung",Haze)
            for(item in o.items)Line {
                Copy(item.label,Milk,15,Modifier.weight(1f))
                Digit((if(item.value>0)"+" else "")+item.value,17,if(item.value>=0)Sea else Rose)
            }
            HorizontalDivider(color=Haze.copy(.2f))
            Line { Copy("Funken",Milk,15,Modifier.weight(1f)); Funds(v.funds) }
        }
        Action(if(ending)"Zur Laufbilanz" else "Weiter",!vm.busy,if(o.won)Honey else Iris,3){vm.proceed()}
    }
}

@Composable private fun RouteOption(icon:Int,title:String,text:String,tint:Color,tag:String,click:()->Unit) {
    val fx=LocalSound.current
    val shape=RoundedCornerShape(20.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(Panel.copy(.82f))
        .border(1.dp,Milk.copy(.1f),shape).clickable { fx.cue(Cue.TAP);click() }.testTag(tag).padding(16.dp),
        horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).background(tint.copy(.14f),CircleShape),contentAlignment=Alignment.Center) {
            Glyph(icon,tint,Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) { Title(title,20); Copy(text,Milk,14) }
        Glyph(3,tint)
    }
}
@Composable fun Crossroads(vm:Cabin,v:Voyage) {
    var board by remember { mutableStateOf(false) }
    if(board)Board(vm,v,{board=false},{vm.retire()})
    val options=v.moons.ifEmpty { listOf(v.moon ?: Moon.FOUND) }
    val planet=if(v.stop<2)v.here.bodies.getOrNull(v.site) else null
    val count=listOf("Kein Mond ist","Ein Mond ist","Zwei Monde sind","Drei Monde sind")[options.size.coerceIn(0,3)]
    Screen {
        VoyageBar(v){board=true}
        Title("Kurs wählen",30)
        Copy(if(planet!=null)"$count um ${planet.name} in Reichweite. Jeder hilft dir mit einer Aufgabe, kostet aber den Rabatt."
            else "Vor dem Shop liegt eine Station. Sie hilft dir mit einer Aufgabe, kostet aber den Rabatt.",Milk)
        RouteOption(G.SHOP,"Direkt zum Shop","Alles kostet 1 Funken weniger.",Sea,"route-shop"){ if(!vm.busy)vm.route(false) }
        options.forEachIndexed { i,moon->
            RouteOption(G.MOON,"Mond · ${moon.title}",moon.text,Iris,if(i==0)"route-moon" else "route-moon-$i"){ if(!vm.busy)vm.route(true,i) }
        }
    }
}
@Composable fun MoonView(vm:Cabin,v:Voyage) {
    if(v.moon==Moon.LAB) { Cipher(vm,v);return }
    MoonLanding(vm,v)
}
@Composable private fun Cipher(vm:Cabin,v:Voyage) {
    val riddle=remember(v.nonce) { v.riddle() }
    val input=riddle.input
    // The entered number. Nothing on screen adds it up: the riddle is solved by converting, not by trying.
    var value by rememberSaveable(v.nonce) { mutableIntStateOf(if(input==RiddleInput.CHOICE)-1 else 0) }
    var sent by rememberSaveable(v.nonce) { mutableStateOf(false) }
    val fx=LocalSound.current
    val right=value==riddle.answer
    Column(Modifier.fillMaxSize().padding(start=20.dp,end=20.dp,top=10.dp,bottom=22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Line {
            Face(Guide.ADA,Modifier.size(52.dp),if(!sent)Mood.FOCUS else if(right)Mood.CHEER else Mood.WORRY)
            Column(Modifier.weight(1f)) { Label("Mondlabor",Iris); Title(riddle.title,26) }
        }
        Copy(riddle.task,Milk)
        Box(Modifier.fillMaxWidth().padding(vertical=6.dp),contentAlignment=Alignment.Center) {
            Digit(riddle.shown,if(riddle.shown.length>9)34 else if(riddle.shown.length>5)44 else 56,Honey,Modifier.testTag("riddle"))
        }
        when(input) {
            RiddleInput.BITS->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                for(b in 7 downTo 0) {
                    val weight=1 shl b
                    val on=value and weight!=0
                    val bg by animateColorAsState(if(on)Iris else Panel,label="Bit")
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(bg).border(1.dp,Hairline,RoundedCornerShape(14.dp))
                        .semantics { selected=on;contentDescription="Bit $weight ${if(on)"an" else "aus"}" }
                        .clickable(enabled=!sent) { fx.cue(Cue.TAP);value=value xor weight }.testTag("bit-$b").padding(vertical=12.dp),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Digit(if(on)"1" else "0",22,if(on)Ink else Milk)
                        Text("$weight",color=if(on)Ink else Haze,fontSize=10.sp,style=digits)
                    }
                }
            }
            RiddleInput.HEX,RiddleInput.OCTAL->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp,Alignment.CenterHorizontally)) {
                val base=input.base
                for(i in input.digits-1 downTo 0) {
                    val place=(0 until i).fold(1) { a,_->a*base }
                    val digit=value/place%base
                    fun turn(by:Int) { fx.cue(Cue.TAP);value+=(((digit+by)%base+base)%base-digit)*place }
                    Column(Modifier.width(72.dp).clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp,Hairline,RoundedCornerShape(18.dp)),
                        horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().height(44.dp).clickable(enabled=!sent,role=Role.Button) { turn(1) }
                            .semantics { contentDescription="Stelle ${input.digits-i} erhöhen" }.testTag("digit-$i-up"),contentAlignment=Alignment.Center) {
                            Glyph(3,Haze,Modifier.size(18.dp).graphicsLayer { rotationZ=-90f })
                        }
                        Digit(digit.toString(base).uppercase(),40,Milk,Modifier.semantics { contentDescription="Stelle ${input.digits-i}: ${digit.toString(base).uppercase()}" })
                        Box(Modifier.fillMaxWidth().height(44.dp).clickable(enabled=!sent,role=Role.Button) { turn(-1) }
                            .semantics { contentDescription="Stelle ${input.digits-i} verringern" }.testTag("digit-$i-down"),contentAlignment=Alignment.Center) {
                            Glyph(3,Haze,Modifier.size(18.dp).graphicsLayer { rotationZ=90f })
                        }
                    }
                }
            }
            RiddleInput.CHOICE->Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                riddle.options.chunked(2).forEachIndexed { row,pair->
                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        pair.forEachIndexed { k,option->
                            val i=row*2+k
                            val on=value==option
                            Box(Modifier.weight(1f).height(56.dp).choice(on,Iris,16.dp,i*17+3)
                                .clickable(enabled=!sent,role=Role.Button) { fx.cue(Cue.TAP);value=option }
                                .semantics { selected=on }.testTag("choice-$i"),contentAlignment=Alignment.Center) {
                                Text(riddle.labels[i],color=NebulaInk,style=numerals,fontWeight=FontWeight.Bold,fontSize=18.sp)
                            }
                        }
                    }
                }
            }
        }
        if(sent) {
            Text(if(right)"Richtig. Eine Sternkarte geht an Bord." else "Leider nicht richtig.",color=if(right)Sea else Rose,
                fontWeight=FontWeight.Bold,fontSize=16.sp)
            Copy("Lösung: ${riddle.solution}",Milk,14)
        }
        Spacer(Modifier.weight(1f))
        if(!sent) {
            Action("Lösung senden",!vm.busy && value>=0,Sea,5) { sent=true;fx.cue(if(right)Cue.SPARK else Cue.LEARN) }
            TextButton({vm.cipher(-1)},Modifier.fillMaxWidth()){Text("Ohne Lösung weiter",color=Haze)}
        } else Action(v.afterMoon,!vm.busy,Iris) { vm.cipher(value) }
    }
}

private val miraLines=listOf("Frisch aus dem Lager. Alles mit Garantie, fast alles mit Rückgaberecht.",
    "Ein Modul allein ist nur ein Modul. Zwei sind eine Synergie.","Zinsen sind die einzige Magie, die ich wirklich verstehe.",
    "Neu würfeln? Gern. Mein Würfel kennt alle Wahrscheinlichkeiten.","Skonto gibt es nur für Schnellentschlossene.",
    "Lastenheft und Pflichtenheft im Doppelpack? Klassiker.","Verkaufen geht immer. Zum halben Preis, versteht sich.")

@Composable fun ShopView(vm:Cabin,s:Save,v:Voyage) {
    val shop=v.shop ?: return
    var board by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Owned?>(null) }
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
    if(board)Board(vm,v,{board=false},{vm.retire()})
    detail?.let { m->ModuleSheet(vm,v,m){detail=null} }
    if(v.pack!=null)PackOverlay(vm,v)
    // Everything on one screen: the modules as rows on the counter, the smaller goods beside each other, the hold below
    // and the way on last. On short screens Mira steps aside and the descriptions shrink, so nothing scrolls.
    val tight=androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp<720
    Column(Modifier.fillMaxSize().padding(start=16.dp,end=16.dp,top=6.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(if(tight)8.dp else 10.dp)) {
        VoyageBar(v){board=true}
        val deals=listOfNotNull(if(shop.discount>0)"Rabatt −${shop.discount} auf alles" else null,
            if(shop.skonto && shop.purchases==0)"Skonto: erster Kauf −3" else null)
        if(!tight)Line {
            Face(Guide.MIRA,Modifier.size(48.dp),tradeMood,event=shop.purchases+shop.rerolls)
            Column(Modifier.weight(1f)) {
                Title("Orbit-Shop",20)
                Text(miraLines[(v.nonce+shop.rerolls).mod(miraLines.size)],color=Milk,fontSize=13.sp,lineHeight=17.sp,
                    maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        if(deals.isNotEmpty())Text(deals.joinToString(" · "),color=Sea,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
        if(!tight)AdaHint(s,v,"shop","Module wirken von links nach rechts. Halte ein Modul gedrückt und ziehe es, um die Reihenfolge zu ändern.",vm)
        val modules=shop.offers.withIndex().filter { it.value.kind==OfferKind.MODULE }
        for((i,o) in modules)ModuleOffer(vm,v,o,i,tight,Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for((i,o) in shop.offers.withIndex().filter { it.value.kind!=OfferKind.MODULE })OtherOffer(vm,v,o,i,!tight,Modifier.weight(1f).heightIn(min=if(tight)64.dp else 108.dp))
        }
        Line {
            Label("An Bord · ${v.modules.size}/${v.slots}",Haze,Modifier.weight(1f))
            if(v.tools.isNotEmpty() || v.toolSlots>0)Text("Werkzeug ${v.tools.size}/${v.toolSlots}",color=Haze,fontSize=12.sp)
        }
        ModuleRail(vm,v){detail=it}
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Action("Weiterfliegen",!vm.busy,Sea,23){vm.leaveShop()} }
            KeyButton(G.DICE,"Module neu würfeln, "+if(v.rerollPrice==0)"gratis" else "${v.rerollPrice} Funken",Iris,
                v.funds>=v.rerollPrice && !vm.busy,if(v.rerollPrice==0)"0" else "${v.rerollPrice}",Modifier.testTag("reroll")){vm.reroll()}
        }
    }
}
/**
 * A module on the counter, as one row: the medium as it will sit on the rail, name, what it does and the buy key.
 * Tapping the row shows the technical term instead of the effect.
 */
@Composable private fun ModuleOffer(vm:Cabin,v:Voyage,o:Offer,index:Int,tight:Boolean,modifier:Modifier=Modifier) {
    val d=moduleByKey[o.key] ?: return
    val color=tint(d)
    val price=v.price(o)
    val fx=LocalSound.current
    val shape=RoundedCornerShape(20.dp)
    var term by remember { mutableStateOf(false) }
    Row(modifier.graphicsLayer { alpha=if(o.sold).45f else 1f }.clip(shape).background(Panel.copy(.82f)).border(1.dp,Milk.copy(.1f),shape)
        .clickable(onClickLabel="Fachbegriff zeigen") { term=!term }
        .testTag("offer-$index").padding(horizontal=10.dp,vertical=8.dp),
        horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
        val k=if(tight).68f else .8f
        Box(Modifier.size(TileWidth*k,TileHeight*k),contentAlignment=Alignment.Center) {
            MediumTile(d,Modifier.wrapContentSize(unbounded=true).scale(k),ring=editionBrush(o.edition))
        }
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            FitWords(d.label,Milk,16f,11f,2,Modifier.fillMaxWidth(),FontWeight.Bold)
            Text(if(!o.sold && v.freeSlots==0)"Alle Plätze belegt"
                else d.rarity.title+" · "+d.family.title+if(o.edition!=Edition.NONE)" · "+o.edition.title else "",
                color=if(!o.sold && v.freeSlots==0)Rose else tint(d.rarity),fontSize=11.sp,lineHeight=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
            AnimatedContent(term,label="Fachbegriff") { showTerm->
                if(showTerm)Text(d.term,color=Haze,fontSize=12.sp,lineHeight=15.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                else Text(d.effect,color=Milk,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.SemiBold,maxLines=if(tight)2 else 3,overflow=TextOverflow.Ellipsis)
            }
        }
        if(!o.sold)Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(6.dp)) {
            BuyKey(if(price==0)"Gratis nehmen" else "Kaufen · $price",if(price==0)null else "$price",v.funds>=price && v.freeSlots>0 && !vm.busy,color){fx.cue(Cue.BUY);vm.buy(index)}
            if(v.has("makeorbuy"))NebulaChip("Selbst bauen",Sea) { if(v.freeSlots>0 && !vm.busy)vm.buy(index,true) }
        } else Label("Verkauft",Haze)
    }
}
/** The small buy key in a shop row. */
@Composable private fun BuyKey(label:String,price:String?,ready:Boolean,tint:Color,click:()->Unit) {
    val colors=remember(tint) { nebulaOf(tint) }
    // On narrow phones the price goes under the word, so the description beside it keeps its room.
    val narrow=androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp<360
    NebulaKey(ready,colors,Modifier,corner=20.dp,amp=1.8.dp,seed=seedOf(label),minHeight=44.dp,
        pad=PaddingValues(horizontal=if(narrow)12.dp else 14.dp,vertical=6.dp),
        semantics={ text=androidx.compose.ui.text.AnnotatedString(label);role=Role.Button;if(!ready)disabled() },onClick=click) { ink->
        if(narrow && price!=null)Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Text("Kaufen",color=ink,fontWeight=FontWeight.Bold,fontSize=12.sp,lineHeight=14.sp,style=TextStyle(shadow=NebulaShadow))
            Text(price,color=ink,style=numerals.copy(shadow=NebulaShadow),fontWeight=FontWeight.Bold,fontSize=15.sp)
        } else Text(label,color=ink,fontWeight=FontWeight.ExtraBold,fontSize=14.sp,maxLines=1,style=TextStyle(shadow=NebulaShadow))
    }
}
@Composable private fun OtherOffer(vm:Cabin,v:Voyage,o:Offer,index:Int,described:Boolean,modifier:Modifier=Modifier) {
    val price=v.price(o)
    val fx=LocalSound.current
    val (title,text,glyph)=when(o.kind) {
        OfferKind.PACK->PackKind.valueOf(o.key).let { Triple(it.title,it.text,G.CARDS) }
        else->Voucher.valueOf(o.key).let { Triple(it.title,it.text,9) }
    }
    val shape=RoundedCornerShape(18.dp)
    val ready=!o.sold && v.funds>=price && !vm.busy
    Column(modifier.graphicsLayer { alpha=if(o.sold).45f else 1f }.clip(shape).background(Panel.copy(.82f)).border(1.dp,Milk.copy(.1f),shape)
        .clickable(enabled=ready,role=Role.Button,onClickLabel="Kaufen") { fx.cue(Cue.BUY);vm.buy(index) }
        .semantics { contentDescription="$title, $text, "+if(o.sold)"verkauft" else "$price Funken" }
        .testTag("offer-$index").padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            Glyph(glyph,Honey,Modifier.size(18.dp))
            Spacer(Modifier.weight(1f))
            if(o.sold)Text("Verkauft",color=Haze,fontSize=11.sp)
            else {
                Glyph(G.COIN,if(ready)Honey else Haze,Modifier.size(14.dp))
                Text("$price",color=if(ready)Honey else Haze,style=numerals,fontWeight=FontWeight.Bold,fontSize=13.sp)
            }
        }
        FitWords(title,Milk,14f,9f,2,Modifier.fillMaxWidth(),FontWeight.Bold)
        if(described)Text(text,color=Haze,fontSize=11.sp,lineHeight=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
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
                        Quad("${f.hue} = ${f.title}","Stufe $level · +${f.starEnergy} Energie und Multiplikator +${f.starFocus} für jede ${f.title}-Karte",formatTint(f),true)
                    }
                    PackKind.TOOLS->Tool.valueOf(key).let { Quad(it.title,it.text,Sea,v.tools.size<v.toolSlots) }
                    PackKind.MODULES->moduleByKey.getValue(key).let { d->
                        val ed=p.editions.getOrElse(i){Edition.NONE}
                        Quad(d.label+if(ed!=Edition.NONE)" · ${ed.title}" else "",d.rarity.title+" · "+d.effect,tint(d),v.freeSlots>0)
                    }
                }
                Row(Modifier.fillMaxWidth().graphicsLayer {
                    alpha=appear.value.coerceIn(0f,1f);rotationY=(1-appear.value)*70f;translationY=(1-appear.value)*40f
                }.clip(RoundedCornerShape(22.dp)).background(color.copy(.12f)).border(1.dp,color.copy(.4f),RoundedCornerShape(22.dp))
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

@Composable fun RunSummary(vm:Cabin,s:Save,v:Voyage) {
    val st=v.stats
    val victory=st.exams>0
    val context=LocalContext.current
    val share={
        val text=buildString {
            appendLine("Allgorithmus · Sternenreise")
            appendLine("${v.pilot.title} · ${v.mode.title}${if(v.comet>0)" · Kometenstufe ${v.comet}" else ""}")
            appendLine("Bis System ${v.system} gekommen"+if(st.exams>0)" · ${st.exams} Prüfungen bestanden" else "")
            appendLine("Schub ${number(v.score)} · beste Zündung ${number(st.bestGain)}")
            append("${st.correct} von ${st.answered} Antworten richtig")
        }
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Laufbilanz teilen"))
    }
    Screen {
        Line {
            Mascot(v.pilot,Modifier.size(84.dp),mood=if(victory)Mood.CHEER else Mood.CALM)
            Column(Modifier.weight(1f)) {
                Label("Laufbilanz",Haze)
                Title("System ${v.system}",30,if(victory)Honey else Milk)
            }
        }
        Copy(when(st.exams) {
            0->"Bis System ${v.system} geflogen. Jede Antwort hat deinen Lernplan verbessert."
            1->"Eine Prüfungskommission überzeugt, bis System ${v.system} geflogen. Deine Antworten fließen in den Lernplan ein."
            else->"${st.exams} Prüfungskommissionen überzeugt, bis System ${v.system} geflogen. Deine Antworten fließen in den Lernplan ein."
        },Milk)
        val place=s.ranking.indexOfFirst { it.id==v.id }
        if(place>=0) {
            val accent=when(place) { 0->Honey; 1->Sea; 2->Iris; else->Milk }
            val shape=RoundedCornerShape(22.dp)
            Line(Modifier.clip(shape).background(accent.copy(.1f)).border(1.dp,accent.copy(.32f),shape)
                .semantics(mergeDescendants=true) {}.padding(horizontal=16.dp,vertical=12.dp)) {
                Glyph(G.FLAG,accent,Modifier.size(22.dp))
                Column(Modifier.weight(1f)) {
                    Copy(when {
                        place==0 && s.ranking.size>1->"Neuer Rekord: Kein Flug kam weiter."
                        place==0->"Dein erster Eintrag in der Rangliste."
                        else->"Platz ${place+1} von ${s.ranking.size}"
                    },Milk,14)
                }
                Digit("#${place+1}",30,accent)
            }
        }
        // Six numbers in two rows, no box around them.
        val figures=listOf(Triple("Schub gesamt",short(v.score.toDouble()),Honey),Triple("Beste Zündung",short(st.bestGain.toDouble()),Volt),
            Triple("Richtig","${st.correct}/${st.answered}",Milk),Triple("Längste Serie","${st.bestStreak}",Flare),
            Triple("Ehrlich gepasst","${st.unknown}",Sea),Triple("Fällige gelöst","${st.due}",Honey))
        for(row in figures.chunked(3))Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            for((label,value,tone) in row)Column(Modifier.weight(1f).semantics(mergeDescendants=true) {}) {
                Digit(value,20,tone)
                Text(label,color=Haze,fontSize=12.sp,maxLines=1)
            }
        }
        if(st.bestNote.isNotBlank())Copy(st.bestNote,size=13)
        if(st.wrong.isNotEmpty())Fold("Kommt wieder · ${st.wrong.size}","Diese Aufgaben plant der Lernkern bald erneut ein") {
            for(id in st.wrong.take(12)) vm.mind.byId[id]?.let { q-> Copy("LF ${q.field} · ${q.topic}",Milk,14) }
        }
        Standings(s,v.id)
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Action("Zur Startseite",!vm.busy,Sea,3){vm.endRun()} }
            KeyButton(G.SHARE,"Bilanz teilen",Iris,click=share)
        }
    }
}
