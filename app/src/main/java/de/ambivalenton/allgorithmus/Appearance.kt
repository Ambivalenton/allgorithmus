package de.ambivalenton.allgorithmus

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
val Lime @Composable get()=if(bright)Color(0xff3c6a12) else Color(0xffb9ec85)
val palette @Composable get()=listOf(Iris,Sea,Honey,if(bright)Color(0xff075a94) else Color(0xff94ceff),
    Rose,if(bright)Color(0xff954000) else Color(0xffffaf82))

/** Module families: colour and emblem shape tell them apart, also without colour vision. */
@Composable fun tint(f:Family)=when(f) {
    Family.ENERGY->Volt; Family.FOCUS->Flare; Family.MULTIPLIER->Honey
    Family.ECONOMY->Sea; Family.RULE->Iris; Family.GROWTH->Lime
}
@Composable fun tint(r:Rarity)=when(r) { Rarity.COMMON->Haze; Rarity.RARE->Volt; Rarity.EPIC->Iris; Rarity.LEGENDARY->Honey }
@Composable fun tint(s:Seal)=when(s) { Seal.FOCUS->Flare; Seal.DUE->Honey; Seal.REMATCH->Rose; Seal.NEW->Sea; Seal.NONE->Haze }

/** Space Grotesk (SIL Open Font License 1.1) for running text, small labels and inline numbers. */
val Grotesk=FontFamily(Font(R.font.space_grotesk,FontWeight.Normal),Font(R.font.space_grotesk,FontWeight.Medium),
    Font(R.font.space_grotesk,FontWeight.SemiBold),Font(R.font.space_grotesk,FontWeight.Bold))
/** Unbounded (SIL Open Font License 1.1), a wide variable face for titles, big numbers and buttons. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val Display=FontFamily(listOf(500,600,700,800,900).map { w->
    Font(R.font.unbounded,FontWeight(w),variationSettings=FontVariation.Settings(FontVariation.weight(w)))
})

/** Glass panels: a translucent fill with a light top edge, so the sky shows through. */
val GlassFill @Composable get()=if(Night.luminance()>.5f)
    Brush.verticalGradient(listOf(Color.White.copy(.82f),Panel.copy(.68f)))
    else Brush.verticalGradient(listOf(lerp(Panel,Milk,.06f).copy(.82f),Panel.copy(.66f)))
val Hairline @Composable get()=if(Night.luminance()>.5f)
    Brush.verticalGradient(listOf(Color.White,Iris.copy(.16f)))
    else Brush.verticalGradient(listOf(Milk.copy(.18f),Milk.copy(.04f)))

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
        Look.OLED->listOf(0xff000000,0xff0f1018,0xff21232c,0xffc7b5ff,0xff87f1d2,0xffffdc86,0xffffacb0)
        else->if(light)listOf(0xfff3f2ff,0xffffffff,0xffe6e5fa,0xff5943ac,0xff006957,0xff8f5000,0xffaa284c)
            else listOf(0xff0b0e1d,0xff181c33,0xff252a47,0xffc7b5ff,0xff87f1d2,0xffffdc86,0xffffacb0)
    }.map { Color(it) }
    val base=if(light)lightColorScheme() else darkColorScheme()
    val text=if(light)Color(0xff17162a) else Color(0xfff6f5ff)
    val faint=if(light)Color(0xff4c506b) else Color(0xffbfc3df)
    val inverse=if(light)Color.White else Color(0xff120e1d)
    return base.copy(primary=space[3],secondary=space[4],tertiary=space[5],error=space[6],
        onPrimary=inverse,onSecondary=inverse,onTertiary=inverse,background=space[0],onBackground=text,
        surface=space[1],surfaceVariant=space[2],onSurface=text,onSurfaceVariant=faint,
        surfaceContainerLowest=space[0],surfaceContainerLow=space[1],surfaceContainer=space[1],
        surfaceContainerHigh=space[2],surfaceContainerHighest=space[2],outline=faint,outlineVariant=lerp(space[2],faint,.32f),
        primaryContainer=space[2],onPrimaryContainer=text,secondaryContainer=lerp(space[2],space[3],.19f),onSecondaryContainer=text)
}

private fun Typography.grotesk():Typography {
    fun TextStyle.g()=copy(fontFamily=Grotesk)
    return copy(displayLarge=displayLarge.g(),displayMedium=displayMedium.g(),displaySmall=displaySmall.g(),
        headlineLarge=headlineLarge.g(),headlineMedium=headlineMedium.g(),headlineSmall=headlineSmall.g(),
        titleLarge=titleLarge.g(),titleMedium=titleMedium.g(),titleSmall=titleSmall.g(),
        labelLarge=labelLarge.g(),labelMedium=labelMedium.g(),labelSmall=labelSmall.g())
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable fun SpaceTheme(look:Look,calm:Boolean,content:@Composable ()->Unit) {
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
    val type=remember { Typography().grotesk() }
    CompositionLocalProvider(LocalLook provides look,LocalCalm provides calm) {
        MaterialExpressiveTheme(colorScheme=target,motionScheme=MotionScheme.expressive(),typography=type) {
            Box(Modifier.fillMaxSize().graphicsLayer { colorFilter=if(look==Look.MONO)mono else null }) {
                Backdrop(look,calm)
                content()
            }
        }
    }
}

@Composable fun ThemeChooser(vm:Cabin) {
    val current=vm.state.look
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        for(pair in Look.entries.chunked(2))Line {
            for(style in pair) {
                val demo=scheme(style)
                val active=style==current
                val radius by androidx.compose.animation.core.animateDpAsState(if(active)30.dp else 15.dp,label="Farbwahl")
                val shape=RoundedCornerShape(radius)
                Column(Modifier.weight(1f).clip(shape).background(demo.background)
                    .border(if(active)2.dp else 1.dp,if(active)Iris else Haze.copy(.35f),shape)
                    .semantics {selected=active}.clickable {vm.opt(look=style)}.padding(14.dp),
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
