package de.ambivalenton.allgorithmus

import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class Look(val title:String) {
    LIGHT("Hell"), DARK("Dunkel"), OLED("AMOLED"), SYSTEM("Systemfarbe"), POP("Bunt"), MONO("Schwarz-Weiß")
}
val LocalLook=staticCompositionLocalOf { Look.DARK }
val Night @Composable get()=MaterialTheme.colorScheme.background
val Ink @Composable get()=MaterialTheme.colorScheme.onPrimary
val Panel @Composable get()=MaterialTheme.colorScheme.surface
val Loft @Composable get()=MaterialTheme.colorScheme.surfaceVariant
val Milk @Composable get()=MaterialTheme.colorScheme.onSurface
val Haze @Composable get()=MaterialTheme.colorScheme.onSurfaceVariant
val Iris @Composable get()=MaterialTheme.colorScheme.primary
val Sea @Composable get()=MaterialTheme.colorScheme.secondary
val Honey @Composable get()=MaterialTheme.colorScheme.tertiary
val Rose @Composable get()=MaterialTheme.colorScheme.error
private val bright @Composable get()=Night.luminance()>.5f
/** Energy is blue and focus is red: the two numbers of every ignition. */
val Volt @Composable get()=if(bright)Color(0xff0b5fa5) else Color(0xff62c6ff)
val Flare @Composable get()=if(bright)Color(0xffc0243c) else Color(0xffff6476)
/** A running series: the green of a glowing nebula, far from the gold of the sparks and the red of lives and mistakes. */
val Chain @Composable get()=if(bright)Color(0xff0f7440) else Color(0xff58e38c)
val Lime @Composable get()=if(bright)Color(0xff3c6a12) else Color(0xffb9ec85)
/** The warmer red of additive multiplier modules, next to the crimson of factors. */
val Ember @Composable get()=if(bright)Color(0xffa8431a) else Color(0xffff9466)
/** A clear violet for rule breakers, so they stand apart from the neutral frame. */
val Orchid @Composable get()=if(bright)Color(0xff5b3cb0) else Color(0xffb89cff)
val palette @Composable get()=listOf(Iris,Sea,Honey,if(bright)Color(0xff075a94) else Color(0xff94ceff),
    Rose,if(bright)Color(0xff954000) else Color(0xffffaf82))

/**
 * Category colours for headings. The modules themselves use rarity colours, with the
 * medium and emblem indicating the family independently of colour.
 */
@Composable fun tint(f:Family)=when(f) {
    Family.ENERGY->Volt; Family.FOCUS->Ember; Family.MULTIPLIER->Flare
    Family.ECONOMY->Honey; Family.RULE->Orchid; Family.GROWTH->Lime
}
/** Consistent rarity colours on every storage medium, independent of subject and edition. */
internal fun rarityColor(r:Rarity)=when(r) {
    Rarity.COMMON->Color(0xffc7cfdf)
    Rarity.RARE->Color(0xff59baff)
    Rarity.EPIC->Color(0xffb188ff)
    Rarity.LEGENDARY->Color(0xffffce58)
}
@Composable fun tint(d:ModuleDef)=rarityColor(d.rarity)
@Composable fun tint(r:Rarity)=when(r) { Rarity.COMMON->Haze; Rarity.RARE->Volt; Rarity.EPIC->Iris; Rarity.LEGENDARY->Honey }
@Composable fun tint(s:Seal)=when(s) { Seal.FOCUS->Flare; Seal.DUE->Honey; Seal.REMATCH->Rose; Seal.NEW->Sea; Seal.NONE->Haze }

/**
 * Two faces, each with one job (both SIL Open Font License 1.1):
 * Atkinson Hyperlegible Next for everything that is read and for titles. Its letters were drawn so that I, l and 1
 * or O and 0 never look alike. Titles use its heavy weights, so the whole app speaks with one voice.
 * Martian Mono only for numbers that count: points, sparks, timers.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Prose=FontFamily(listOf(400,500,600,700,800).map { w->
    Font(R.font.atkinson_next,FontWeight(w),variationSettings=FontVariation.Settings(FontVariation.weight(w)))
})
/** Titles: the reading face in its heavy weights. */
val Display=Prose
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Mono=FontFamily(listOf(400,500,600,700,800).map { w->
    Font(R.font.martian_mono,FontWeight(w),variationSettings=FontVariation.Settings(FontVariation.weight(w),FontVariation.width(87.5f)))
})

/**
 * Panels are matte ink, not frosted glass: one flat, slightly translucent tone without a light edge. Structure comes
 * from spacing and type; a frame is the exception.
 */
val GlassFill @Composable get()=SolidColor(if(Night.luminance()>.5f)Panel.copy(.9f) else Panel.copy(.8f)) as Brush
val Hairline @Composable get()=SolidColor(if(Night.luminance()>.5f)Color.Black.copy(.08f) else Milk.copy(.07f)) as Brush

@Composable private fun scheme(look:Look):ColorScheme {
    val context=LocalContext.current
    val dark=isSystemInDarkTheme()
    val light=look==Look.LIGHT || (look==Look.SYSTEM && !dark)
    if(look==Look.SYSTEM && Build.VERSION.SDK_INT>=31) {
        val sys=if(dark)dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return sys.copy(surface=sys.surfaceContainer,surfaceVariant=sys.surfaceContainerHigh)
    }
    val space=when(look) {
        Look.MONO->listOf(0xff101010,0xff1e1e1e,0xff303030,0xfff8f8f8,0xffdadada,0xffefefef,0xffd0d0d0)
        Look.POP->listOf(0xff1e0e37,0xff36184e,0xff522875,0xffffa7dc,0xff5dffe4,0xffffe66b,0xffffa899)
        Look.OLED->listOf(0xff000000,0xff0c1013,0xff1a2026,0xfff1e4c8,0xff7be0b8,0xffffd27a,0xffff7a85)
        // Ink and moonlight: the frame stays neutral, so colour always means something (subject, energy, focus, gain, right or wrong).
        else->if(light)listOf(0xfff4efe4,0xfffffcf5,0xffe9e1d1,0xff1f2b35,0xff006b55,0xff8a5800,0xffb3263e)
            else listOf(0xff0a1016,0xff121b22,0xff1b2730,0xfff1e4c8,0xff7be0b8,0xffffd27a,0xffff7a85)
    }.map { Color(it) }
    val base=if(light)lightColorScheme() else darkColorScheme()
    val text=if(light)Color(0xff1b1a17) else Color(0xfff3eee5)
    val faint=if(light)Color(0xff55524b) else Color(0xffb1b3ad)
    val inverse=if(light)Color(0xfffffcf5) else Color(0xff10161b)
    return base.copy(primary=space[3],secondary=space[4],tertiary=space[5],error=space[6],
        onPrimary=inverse,onSecondary=inverse,onTertiary=inverse,background=space[0],onBackground=text,
        surface=space[1],surfaceVariant=space[2],onSurface=text,onSurfaceVariant=faint,
        surfaceContainerLowest=space[0],surfaceContainerLow=space[1],surfaceContainer=space[1],
        surfaceContainerHigh=space[2],surfaceContainerHighest=space[2],outline=faint,outlineVariant=lerp(space[2],faint,.32f),
        primaryContainer=space[2],onPrimaryContainer=text,secondaryContainer=lerp(space[2],space[3],.19f),onSecondaryContainer=text)
}

/**
 * Every style speaks Atkinson Hyperlegible Next and hyphenates German words, so long compounds like
 * "Taschenrechner" break as "Taschen-rechner" in narrow cards instead of being cut in the middle of a syllable.
 */
private fun Typography.prose():Typography {
    val german=LocaleList("de-DE")
    fun TextStyle.g()=copy(fontFamily=Prose,hyphens=Hyphens.Auto,lineBreak=LineBreak.Paragraph,localeList=german)
    return copy(displayLarge=displayLarge.g(),displayMedium=displayMedium.g(),displaySmall=displaySmall.g(),
        headlineLarge=headlineLarge.g(),headlineMedium=headlineMedium.g(),headlineSmall=headlineSmall.g(),
        titleLarge=titleLarge.g(),titleMedium=titleMedium.g(),titleSmall=titleSmall.g(),
        bodyLarge=bodyLarge.g(),bodyMedium=bodyMedium.g(),bodySmall=bodySmall.g(),
        labelLarge=labelLarge.g(),labelMedium=labelMedium.g(),labelSmall=labelSmall.g())
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SpaceTheme(look:Look,calm:Boolean,mood:Skylight=Skylight.Calm,content:@Composable ()->Unit) {
    val view=LocalView.current
    val target=scheme(look)
    val light=target.background.luminance()>.5f
    SideEffect {
        val window=(view.context as? Activity)?.window
        if(window!=null)WindowCompat.getInsetsController(window,view).apply {
            isAppearanceLightStatusBars=light
            isAppearanceLightNavigationBars=light
        }
    }
    val mono=remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    val type=remember { Typography().prose() }
    val nebula=rememberNebulaClock(calm)
    CompositionLocalProvider(LocalLook provides look,LocalCalm provides calm,LocalNebula provides nebula) {
        MaterialExpressiveTheme(colorScheme=target,motionScheme=MotionScheme.expressive(),typography=type) {
            Box(Modifier.fillMaxSize().graphicsLayer { colorFilter=if(look==Look.MONO)mono else null }) {
                Backdrop(look,calm,mood)
                content()
            }
        }
    }
}

@Composable fun ThemeChooser(vm:Cabin) {
    val current=vm.state.look
    val fx=LocalSound.current
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        for(pair in Look.entries.chunked(2))Line {
            for(style in pair) {
                val demo=scheme(style)
                val active=style==current
                val radius by androidx.compose.animation.core.animateDpAsState(if(active)30.dp else 15.dp,if(vm.state.calm)androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(.55f,420f),label="Farbwahl")
                val shape=RoundedCornerShape(radius)
                Column(Modifier.weight(1f).clip(shape).background(demo.background)
                    .border(if(active)2.dp else 1.dp,if(active)Iris else Haze.copy(.35f),shape)
                    .semantics {selected=active}.clickable { fx.cue(Cue.TAP);vm.opt(look=style) }.padding(14.dp),
                    verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Line {
                        Row(Modifier.weight(1f)) {
                            listOf(demo.primary,demo.secondary,demo.tertiary).forEach {
                                Box(Modifier.size(19.dp).background(it,CircleShape))
                            }
                        }
                        if(active)Glyph(5,demo.primary,Modifier.size(19.dp))
                    }
                    Label(style.title,demo.onSurface)
                }
            }
        }
        Toggle("Bewegung reduzieren",vm.state.calm,"Ruhige Übergänge, keine Partikel und kein Wackeln"){vm.opt(calm=it)}
    }
}
