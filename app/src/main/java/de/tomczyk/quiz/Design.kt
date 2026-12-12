@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Dp
import androidx.graphics.shapes.Morph

val iris = Color(0xFF5545CA)
val lime = Color(0xFFD8FF87)
val ink = Color(0xFF231F45)
val peach = Color(0xFFFFC5AC)
val lilac = Color(0xFFE0DCFF)
val c @Composable get() = MaterialTheme.colorScheme
val type @Composable get() = MaterialTheme.typography
val motion @Composable get() = MaterialTheme.motionScheme

private val day = lightColorScheme(
    primary=iris, onPrimary=Color.White, primaryContainer=lilac, onPrimaryContainer=ink,
    secondary=Color(0xFF605796), secondaryContainer=Color(0xFFE1DFFF), onSecondaryContainer=ink,
    tertiary=Color(0xFF406300), onTertiary=Color.White, tertiaryContainer=lime, onTertiaryContainer=Color(0xFF253709),
    surface=Color(0xFFF8F7FF), background=Color(0xFFF8F7FF), surfaceContainerLowest=Color.White,
    surfaceContainerLow=Color(0xFFF2F0FC), surfaceContainer=Color(0xFFEEECF9),
    surfaceContainerHigh=Color(0xFFE8E6F4), surfaceContainerHighest=Color(0xFFE2E0F1),
    onSurface=Color(0xFF1F1E33), onSurfaceVariant=Color(0xFF5C596F),
    outlineVariant=Color(0xFFD1CEE3), outline=Color(0xFF77728D)
)
private val night = darkColorScheme(
    primary=Color(0xFFC4BDFF), onPrimary=Color(0xFF29216D), primaryContainer=Color(0xFF403689),
    onPrimaryContainer=lilac, secondary=Color(0xFFC4BDFF),
    secondaryContainer=Color(0xFF413A6D), onSecondaryContainer=lilac,
    tertiary=lime, onTertiary=ink, tertiaryContainer=Color(0xFF344C10), onTertiaryContainer=lime,
    surface=Color(0xFF12121E), background=Color(0xFF12121E), surfaceContainerLowest=Color(0xFF1A1927),
    surfaceContainerLow=Color(0xFF1B1B2B), surfaceContainer=Color(0xFF222233),
    surfaceContainerHigh=Color(0xFF2C2B3E), surfaceContainerHighest=Color(0xFF363549),
    onSurface=Color(0xFFF3F0FF), onSurfaceVariant=Color(0xFFC6C2D9), outlineVariant=Color(0xFF474457)
)

@Composable
fun LernTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(colorScheme=if (dark) night else day, motionScheme=MotionScheme.expressive(),
        content=content)
}

@Composable
fun Flower(size: Dp, joyful: Boolean = true, sad: Boolean = false) {
    val morph = remember { Morph(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie9Sided) }
    val path = remember { Path() }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { ready = true }
    val progress by animateFloatAsState(if (ready && joyful) 1f else 0f, motion.slowSpatialSpec())
    val face by animateFloatAsState(if (sad) -1f else 1f, motion.defaultSpatialSpec())
    Canvas(Modifier.size(size)) {
        rotate(-18f + 32f * progress) {
            scale(this.size.width,pivot=Offset.Zero) {
                val shape = morph.toPath(progress.coerceIn(0f,1f),path)
                drawPath(shape, if (sad) peach else lime)
                for (x in listOf(.405f,.585f)) {
                    drawLine(ink,Offset(x,.398f),Offset(x,.466f),.055f,StrokeCap.Round)
                }
                val mouth = Path().apply {
                    moveTo(.375f,.593f)
                    quadraticTo(.49f,.59f+.15f * face,.615f,.593f)
                }
                drawPath(mouth,ink,style=Stroke(.036f,cap=StrokeCap.Round))
                drawOval(Color(0xFFFFA38B),Offset(.26f,.509f),Size(.09f,.048f))
                drawOval(Color(0xFFFFA38B),Offset(.642f,.509f),Size(.09f,.048f))
            }
        }
    }
}

@Composable
private fun Flourish(modifier: Modifier) {
    val star = MaterialShapes.Sunny.toPath()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sweep = Path().apply {
            moveTo(-.1f*w,.87f*h)
            cubicTo(.46f*w,1.31f*h,.59f*w,.35f*h,1.11f*w,.91f*h)
        }
        drawPath(sweep,Color(0xFF7769EE),style=Stroke(h*.33f))
        translate(.84f*w,.69f*h) {
            scale(.19f*w,pivot=Offset.Zero) { drawPath(star,peach) }
        }
        val glint = Path().apply {
            moveTo(0f,-1f)
            quadraticTo(.12f,-.1f,.8f,0f)
            quadraticTo(.12f,.1f,0f,1f)
            quadraticTo(-.12f,.1f,-.8f,0f)
            quadraticTo(-.12f,-.1f,0f,-1f)
        }
        fun gleam(x: Float,y: Float,r: Float, color: Color) {
            translate(x*w,y*h) { scale(w*r,pivot=Offset.Zero) { drawPath(glint,color) } }
        }
        gleam(.61f,.22f,.039f,peach)
        gleam(.92f,.1f,.026f,Color.White)
        gleam(.57f,.76f,.032f,Color.White)
        drawCircle(lilac, w*.011f,Offset(w*.66f,h*.1f))
    }
}

@Composable
fun Banner(kicker: String, title: String, action: String, sad: Boolean = false, click: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(iris)) {
        Flourish(Modifier.matchParentSize())
        val dim = (maxWidth * .38f).coerceAtMost(164.dp)
        Box(Modifier.align(Alignment.TopEnd).padding(top=26.dp,end=maxWidth*.026f)) {
            Flower(dim,joyful=!sad,sad=sad)
        }
        Column(Modifier.fillMaxWidth().padding(23.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text(kicker,style=type.labelMedium,letterSpacing=1.6.sp,color=lilac,fontWeight=FontWeight.Bold,
                modifier=Modifier.fillMaxWidth(.65f))
            Text(title,Modifier.fillMaxWidth(.61f),color=Color.White,style=type.headlineLarge,
                fontSize=32.sp,lineHeight=34.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1).sp)
            Button(click,modifier=Modifier.heightIn(min=50.dp),shapes=ButtonDefaults.shapes(),
                colors=ButtonDefaults.buttonColors(containerColor=lime,contentColor=ink)) {
                Text(action,style=type.titleMedium,fontWeight=FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                Glyph(Mark.Forward,size=20.dp)
            }
        }
    }
}

@Composable
internal fun IconAction(mark: Mark, label: String, active: Boolean = false, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (active) 360f else 0f,motion.defaultSpatialSpec())
    IconButton(onClick,shapes=IconButtonDefaults.shapes(), colors=IconButtonDefaults.iconButtonColors(
        containerColor=if (active) c.primary else c.surfaceContainer,
        contentColor=if (active) c.onPrimary else c.onSurface)) {
        Glyph(mark,Modifier.rotate(rotation),label)
    }
}

@Composable
fun Section(label: String, note: String = "") {
    Row(Modifier.fillMaxWidth().padding(top=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f),style=type.titleLarge,fontWeight=FontWeight.Bold,letterSpacing=(-.4).sp)
        if (note.isNotEmpty()) Caption(note)
    }
}

@Composable
fun Caption(text: String, modifier: Modifier = Modifier) {
    Text(text,modifier,style=type.bodyMedium,color=c.onSurfaceVariant)
}

@Composable
fun Stack(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)),verticalArrangement=Arrangement.spacedBy(3.dp),content=content)
}

@Composable
fun Panel(modifier: Modifier = Modifier, tone: Color = c.surfaceContainer, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp)).background(tone).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}

@Composable
internal fun Tile(mark: Mark, title: String, detail: String, tint: Color = c.primaryContainer,
                  click: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val down by interaction.collectIsPressedAsState()
    val radius by animateDpAsState(if (down) 30.dp else 6.dp,motion.fastSpatialSpec())
    Surface(click,Modifier.fillMaxWidth(),color=c.surfaceContainer,shape=RoundedCornerShape(radius.coerceAtLeast(0.dp)),
        interactionSource=interaction) {
        Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(tint),contentAlignment=Alignment.Center) {
                Glyph(mark,tint=if (tint == c.primaryContainer) c.onPrimaryContainer else ink)
            }
            Column(Modifier.weight(1f)) {
                Text(title,style=type.titleMedium,fontWeight=FontWeight.Bold)
                if (detail.isNotEmpty()) Caption(detail)
            }
            Glyph(Mark.Next,size=19.dp,tint=c.onSurfaceVariant)
        }
    }
}

@Composable
fun Action(label: String, enabled: Boolean = true, clicked: () -> Unit) {
    Button(clicked,modifier=Modifier.fillMaxWidth().heightIn(min=56.dp),enabled=enabled,shapes=ButtonDefaults.shapes()) {
        Text(label,style=type.titleMedium,fontWeight=FontWeight.Bold)
    }
}

@Composable
fun Confirm(title: String, message: String, accept: String, cancel: () -> Unit, done: () -> Unit) {
    AlertDialog(onDismissRequest=cancel,title={ Text(title) },text={ Text(message) },
        dismissButton={ TextButton(cancel) { Text("Abbrechen") } },
        confirmButton={ Button(done) { Text(accept) } })
}
val margins = PaddingValues(start=18.dp,end=18.dp,top=10.dp,bottom=26.dp)

@Composable
fun Sheet(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(margins),
        verticalArrangement=Arrangement.spacedBy(14.dp),content=content)
}
