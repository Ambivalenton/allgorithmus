package de.ambivalenton.allgorithmus

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.text.BreakIterator
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

internal fun Kind.symbol()=when(this) {
    Kind.TERM->27; Kind.NUMBER->26; Kind.TEXT->18; Kind.SINGLE->1; Kind.MULTI->28
}
internal fun actual(q:Exercise)=if(q.kind==Kind.NUMBER)q.solution.replace('.',',')+" "+q.unit else q.solution

@Composable fun Arrival(variant:Int,delay:Int=0,content:@Composable ()->Unit) {
    val calm=LocalCalm.current
    val phase=remember { Animatable(if(calm)1f else 0f) }
    LaunchedEffect(phase) {
        if(!calm) {
            kotlinx.coroutines.delay(delay.toLong())
            phase.animateTo(1f,spring(.68f,395f))
        }
    }
    Box(Modifier.fillMaxWidth().graphicsLayer {
        val p=1f-phase.value
        alpha=phase.value.coerceIn(0f,1f)
        translationX=when(variant.mod(3)){0->-17f;1->17f;else->0f}*p*density
        translationY=if(variant.mod(3)==2)15f*p*density else 0f
        scaleX=1f-.045f*p;scaleY=scaleX
    }){content()}
}

private data class Fragment(val layout:TextLayoutResult,val launch:Float,val sideways:Float,val spin:Float,val delay:Float)
private fun fragments(value:String,measure:TextMeasurer,style:TextStyle):List<Fragment> {
    val rng=Random(value.hashCode())
    val iterator=BreakIterator.getCharacterInstance(Locale.GERMAN)
    iterator.setText(value)
    var head=iterator.first()
    return buildList {
        while(size<28) {
            val end=iterator.next()
            if(end==BreakIterator.DONE)break
            val grapheme=value.substring(head,end)
            head=end
            if(grapheme.isNotBlank())add(Fragment(measure.measure(grapheme,style=style),
                8f+rng.nextFloat()*62f,rng.nextFloat()*116f-58f,rng.nextFloat()*310-155,rng.nextFloat()*.135f))
        }
    }
}

/** TextLayoutResult supplies the real glyph path, including wrapping, font scale and punctuation. */
@Composable private fun Cloze(text:String,q:Exercise,r:Round,variant:Int) {
    val start=text.indexOf("___")
    if(start<0){Title(text,20);return}
    val ok=r.feedback && r.results.last()==100
    val wrong=r.feedback && !ok && !r.expired && r.answer.isNotBlank()
    val fill=if(r.feedback)q.solution else "                  "
    val tone=if(r.feedback)Sea else Iris
    val accent=Honey
    val calm=LocalCalm.current
    val measure=rememberTextMeasurer()
    val ink=Rose
    val pieces=remember(wrong,r.answer,measure,ink,calm) {
        if(!wrong || calm)emptyList() else fragments(r.answer,measure,TextStyle(color=ink,fontWeight=FontWeight.Bold,fontSize=18.sp))
    }
    val sentence=buildAnnotatedString {
        append(text.substring(0,start))
        withStyle(SpanStyle(color=tone,background=tone.copy(.13f),fontWeight=FontWeight.Bold,
            textDecoration=if(!r.feedback)androidx.compose.ui.text.style.TextDecoration.Underline else null)) {append(fill)}
        append(text.substring(start+3))
    }
    var layout by remember(sentence){mutableStateOf<TextLayoutResult?>(null)}
    val clock=remember(r.feedback){Animatable(if(calm || !r.feedback)1f else 0f)}
    LaunchedEffect(clock) {
        if(!calm && r.feedback)clock.animateTo(1f,tween(if(wrong)1240 else 880,easing=LinearEasing))
    }
    val size=if(text.length>154)18 else 21
    Text(sentence,Modifier.fillMaxWidth().testTag("sentence").drawWithCache {
        val result=layout
        val path=result?.getPathForRange(start,start+fill.length)
        val rect=result?.getBoundingBox(start)
        val width=pieces.sumOf { it.layout.size.width }
        val origin=if(rect==null)0f else (rect.left-width*.18f).coerceIn(0f,(this.size.width-width).coerceAtLeast(0f))
        onDrawWithContent {
            val t=clock.value
            if(t>=1f || path==null || rect==null)drawContent()
            else {
                val fly=if(wrong)((t-.385f)/.46f).coerceIn(0f,1f) else (t/.68f).coerceIn(0f,1f)
                clipPath(path,ClipOp.Difference) { this@onDrawWithContent.drawContent() }
                if(fly>0f) {
                    val y=(1-fly).pow(2)*57f-sin(fly*PI.toFloat())*8
                    val x=sin(fly*PI.toFloat())*(if(variant%2==0)12f else -9f)
                    translate(x.dp.toPx(),y.dp.toPx()) {
                        val shine=sin(((fly-.46f)/.54f).coerceIn(0f,1f)*PI.toFloat()).coerceAtLeast(0f)
                        drawPath(path,accent.copy(.29f*shine))
                        drawPath(path,tone.copy(.22f*shine),style=Stroke(7.dp.toPx(),join=StrokeJoin.Round))
                        clipPath(path){this@onDrawWithContent.drawContent()}
                    }
                }
                if(wrong && t<.69f) {
                    var x=origin
                    for(part in pieces) {
                        val dt=(t*1.24f-part.delay).coerceAtLeast(0f)
                        val alpha=(1f-((dt-.27f)/.32f)).coerceIn(0f,1f)
                        val y=rect.top+(720f*dt*dt-part.launch*dt).dp.toPx()
                        val pos=Offset(x+(dt*part.sideways).dp.toPx(),y)
                        if(alpha>0f && x<this.size.width)rotate(dt*part.spin,pos+Offset(part.layout.size.width/2f,part.layout.size.height/2f)) {
                            drawText(part.layout,topLeft=pos,alpha=alpha)
                        }
                        x+=part.layout.size.width
                    }
                }
            }
        }
    },color=Milk,fontSize=size.sp,lineHeight=(size+7).sp,fontWeight=FontWeight.SemiBold,onTextLayout={layout=it})
}

@Composable fun Prompt(text:String,q:Exercise,r:Round,variant:Int) {
    if(q.kind==Kind.TERM) { Cloze(text,q,r,variant);return }
    val parts=text.lines()
    if(parts.size==3 && parts[1].startsWith("A · ") && parts[2].startsWith("B · ")) {
        Title(parts.first(),20)
        for(i in 1..2)Arrival(variant+i,55*i) {
            Line(Modifier.background(Panel.copy(.62f),RoundedCornerShape(17.dp)).padding(12.dp)) {
                Label(parts[i].take(1),if(i==1)Sea else Honey)
                Copy(parts[i].drop(4),Milk,16,Modifier.weight(1f))
            }
        }
    } else Arrival(variant){Title(text,when { text.length>200->17;text.length>130->19;else->21 })}
}

@Composable fun Constellation(seed:Int,modifier:Modifier=Modifier) {
    if(LocalCalm.current)return
    val phase=remember(seed){Animatable(0f)}
    LaunchedEffect(phase){phase.animateTo(1f,tween(970,easing=LinearEasing))}
    val colors=palette
    val rand=remember(seed) {Random(seed).let { rng->List(32){List(4){rng.nextFloat()}} } }
    Canvas(modifier) {
        val t=phase.value
        if(t>=1f)return@Canvas
        for((i,p) in rand.withIndex()) {
            val u=(t-p[0]*.15f).coerceAtLeast(0f)
            val a=p[1]*PI.toFloat()*.84f+.25f
            val v=190f+116f*p[2]
            val x=size.width*(if(seed%2==0).5f else if(i%2==0).17f else .83f)+cos(a)*v*u*density
            val y=130.dp.toPx()+(u*u*228f-u*v*sin(a)).dp.toPx()
            val c=colors[i%6].copy(((1f-t)*1.9f).coerceIn(0f,1f))
            val o=Offset(x,y)
            val rad=(2+4*p[3]).dp.toPx()*sin(u*PI.toFloat())
            if(i%3==0)drawCircle(c,rad*.66f,o) else rotate(180*u,o){star(o,rad,c)}
        }
    }
}

// Build the actual result from individual columns. No intermediate, incorrect amounts are shown.
@Composable private fun NumericReveal(value:String,variant:Int) {
    val calm=LocalCalm.current
    val phase=remember(value){Animatable(if(calm)1f else 0f)}
    LaunchedEffect(phase){if(!calm)phase.animateTo(1f,tween(620,easing=LinearEasing))}
    var layout by remember(value){mutableStateOf<TextLayoutResult?>(null)}
    val tone=Sea
    Text(value,Modifier.fillMaxWidth().drawWithCache {
        val result=layout
        val paths=result?.let {List(value.length){idx->it.getPathForRange(idx,idx+1)}}.orEmpty()
        onDrawWithContent {
            val t=phase.value
            if(t>=1f || result==null || value.length>48)drawContent()
            else for(i in paths.indices) {
                val order=if(variant%2==0)i else paths.lastIndex-i
                val u=(t*1.85f-order*.84f/paths.size).coerceIn(0f,1f)
                if(u==0f)continue
                val offset=(1f-u).pow(2)*22f-sin(u*PI.toFloat())*4
                translate(0f,offset.dp.toPx()*(if(variant%3==0)-1f else 1f)) {
                    clipPath(paths[i]){this@onDrawWithContent.drawContent()}
                }
            }
        }
    },color=tone,fontWeight=FontWeight.Bold,fontSize=28.sp,lineHeight=34.sp,onTextLayout={layout=it})
}

@Composable fun Solution(q:Exercise,r:Round,pilot:Pilot?,variant:Int) {
    val points=r.results.last()
    val ok=points==100 && !r.expired
    val shade=if(q.open)Iris else if(ok)Sea else Rose
    val message=when {
        r.expired->"Zeit abgelaufen"
        q.open->"Selbstbewertung · $points %"
        ok->listOf("Richtig!","Volltreffer!","Genau richtig!")[variant.mod(3)]
        r.answer.isBlank()->"Ausgelassen"
        else->"Falsch"
    }
    Arrival(variant,if(q.kind==Kind.TERM && !ok)325 else 30) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(shade.copy(.115f),Panel)),
            RoundedCornerShape(25.dp)).then(if(ok || q.open)Modifier else Modifier.border(1.5.dp,Rose,RoundedCornerShape(25.dp))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
            Line {
                if(ok && !q.open) {
                    val calm=LocalCalm.current
                    val pop=remember{Animatable(if(calm)1f else .38f)}
                    LaunchedEffect(Unit){if(!calm)pop.animateTo(1f,spring(.42f,305f))}
                    Mascot(pilot ?: Pilot.LUNA,Modifier.size(52.dp).graphicsLayer {
                        scaleX=pop.value;scaleY=scaleX;rotationZ=(1f-pop.value)*48f
                    })
                } else Box(Modifier.size(37.dp).background(shade.copy(.17f),CircleShape),contentAlignment=Alignment.Center) {
                    Glyph(if(q.open)18 else 6,shade)
                }
                Title(message,20,shade,Modifier.weight(1f))
                Label("${r.spent/1000} s",Haze)
            }
            if(!ok && !q.open && r.answer.isNotBlank()) {
                Label("DEINE ANTWORT",Rose)
                val entries=if(q.kind==Kind.MULTI)choiceReview(q,r.answer) else listOf(r.answer to false)
                for((part,hit) in entries) {
                    val accent=if(hit)Sea else Rose
                    Line(Modifier.background(accent.copy(.14f),RoundedCornerShape(15.dp)).padding(10.dp)) {
                        Glyph(if(hit)5 else 6,accent,Modifier.size(21.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                            Copy(part.ifEmpty {"–"},accent,16)
                            if(!hit) {
                                val option=q.options.indexOfFirst { signature(it)==signature(part) }
                                val reason=q.optionFeedback.getOrNull(option).orEmpty()
                                if(reason.isNotBlank())Copy(reason,Milk,14)
                            }
                        }
                        Label(if(hit)"Richtig" else "Falsch",accent)
                    }
                }
            }
            if(!ok && !q.open && q.kind!=Kind.TERM)Label("RICHTIGE LÖSUNG",Sea)
            if(q.kind==Kind.TERM && "___" in q.prompt) {
                if(!ok)Label("Lösung im Satz",Sea)
            } else if(q.choice) {
                val correct=q.right.sorted().map {q.options[it]}
                for((i,answer) in correct.withIndex())Arrival(variant+i,80+i*105) {
                    Line(Modifier.background(Sea.copy(.11f),RoundedCornerShape(17.dp)).padding(11.dp)) {
                        Glyph(5,Sea,Modifier.size(19.dp))
                        Copy(answer,Sea,17,Modifier.weight(1f))
                    }
                }
            } else if(q.kind==Kind.NUMBER) {
                NumericReveal(actual(q),variant)
            } else {
                Label("MUSTERLÖSUNG",Sea)
                Arrival(variant+1,75){Copy(actual(q),Milk,17)}
            }
            if(q.why.isNotBlank())Arrival(variant+2,130) {
                Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    Label(when(q.kind) {
                        Kind.NUMBER->"Rechenweg"
                        Kind.TEXT->"Worauf es ankommt"
                        else->"Erklärung"
                    },shade)
                    Copy(q.why,Milk,16)
                }
            }
            if(q.open) {
                val missing=remember(q,r.answer){ evaluate(q,r.answer).missing }
                if(missing.isNotEmpty()) {
                    Label("Noch nicht erkannt",Honey)
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        for(word in missing)Label(word,Honey,Modifier.background(Honey.copy(.12f),CircleShape)
                            .padding(horizontal=11.dp,vertical=5.dp))
                    }
                }
                Copy("Der Stichwortvergleich war nur ein Vorschlag. Gezählt hat deine eigene Bewertung.",size=13)
            }
            if(r.answer.isNotBlank() && q.open)
                Copy("Deine Antwort · ${r.answer}",size=13)
            if(r.aid)Copy("Tipp verwendet",size=13)
            if(r.certainty>0 && !q.open)Copy("Sicherheit: "+Certainty.of(r.certainty)!!.title+" · "+
                Certainty.of(r.certainty)!!.points(ok).let { if(it>0)"+$it" else "$it" }+" Lernpunkte",if(ok)Sea else Rose,13)
        }
    }
}

/** Open answers: the learner compares with the model solution and rates the answer. The keyword match is only a hint. */
@Composable fun SelfRating(q:Exercise,r:Round,busy:Boolean,rate:(Int)->Unit) {
    val missing=remember(q,r.answer){ evaluate(q,r.answer).missing }
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Iris.copy(.12f),Panel)),RoundedCornerShape(25.dp)).padding(16.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Label("DEINE ANTWORT",Iris)
        Copy(r.answer,Milk,15)
        Label("MUSTERLÖSUNG",Sea)
        Copy(actual(q),Milk,16)
        if(q.why.isNotBlank())Copy(q.why,size=14)
        Line {
            Glyph(G.TARGET,Honey,Modifier.size(20.dp))
            Copy("Stichwortvergleich schlägt ${r.pending} % vor",Honey,14,Modifier.weight(1f))
        }
        if(missing.isNotEmpty())FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            for(word in missing)Label(word,Honey,Modifier.background(Honey.copy(.12f),CircleShape).padding(horizontal=11.dp,vertical=5.dp))
        }
        Title("Wie vollständig war deine Antwort?",18)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for((label,points,tone) in listOf(Triple("Daneben",0,Rose),Triple("Teilweise",50,Honey),Triple("Vollständig",100,Sea))) {
                Button({rate(points)},Modifier.weight(1f).heightIn(min=52.dp).testTag("rate-$points"),enabled=!busy,
                    colors=ButtonDefaults.buttonColors(containerColor=tone,contentColor=Ink),contentPadding=PaddingValues(horizontal=6.dp)) {
                    Text(label,fontWeight=FontWeight.Bold,fontFamily=Grotesk,fontSize=14.sp,maxLines=1)
                }
            }
        }
        Copy("Ehrlich bewerten lohnt sich: Die Lernplanung richtet die Wiederholung danach aus.",size=12)
    }
}
