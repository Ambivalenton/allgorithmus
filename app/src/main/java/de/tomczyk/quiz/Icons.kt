@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package de.tomczyk.quiz

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

internal enum class Mark(val path: String) {
    Heart("M12 21C9 18 2 13 2 8a5 5 0 0 1 10-1a5 5 0 0 1 10 1c0 5-7 10-10 13Z"),
    Shell("M9 21 3 12C-1 5 8 1 12 3c5-2 13 2 9 9l-6 9ZM6 6l5 13m1-15v14m6-12-5 13"),
    Wave("M2 13q3-11 8 0t12-3"),
    Stats("M4 20v-6m7 6V4m7 16V9"),
    Book("M12 7q-5-4-10-2v14q5-2 10 2 5-4 10-2V5q-5-2-10 2v14"),
    Forward("M4 12h16m-7-7 7 7-7 7"),
    Cards("M6 4h13v16H6zM2 7v10M10 9h5m-5 5h3"),
    Clock("M12 2a10 10 0 1 1 0 20 10 10 0 1 1 0-20ZM12 6v6l4 2"),
    Calendar("M4 5h16v16H4zM8 3v4m8-4v4M4 10h16M8 15l3 3 5-5"),
    Server("M5 3h14q2 0 2 2v3q0 2-2 2H5q-2 0-2-2V5q0-2 2-2ZM5 14h14q2 0 2 2v3q0 2-2 2H5q-2 0-2-2v-3q0-2 2-2ZM7 6.5h1m-1 11h1"),
    Back("M20 12H4m7-7-7 7 7 7"), Next("M9 6l6 6-6 6"), Up("M12 20V4m-7 7 7-7 7 7"),
    Setup("M3 7h3m6 0h9M6 7a3 3 0 1 0 6 0 3 3 0 1 0-6 0M3 17h9m6 0h3m-9 0a3 3 0 1 0 6 0 3 3 0 1 0-6 0"),
    History("M3 10a9 9 0 1 1 1 7M3 5v5h5m4-3v6l4 2"),
    Learn("M2 8l10-5 10 5-10 5ZM6 10v7q6 5 12 0v-7m4-2v8"),
    Model("M12 2Q13 11 22 12 13 13 12 22 11 13 2 12 11 11 12 2ZM19 2v5m-2.5-2.5h5"),
    Download("M4 16v3q0 2 2 2h12q2 0 2-2v-3M12 3v12m-5-5 5 5 5-5"),
    Search("M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0ZM15 15l6 6"),
    File("M5 3h9l5 5v13H5ZM14 3v6h5M9 13h6m-6 4h4"),
    Star("M12 3l3 6 6 1-4.5 4.5 1 6.5-5.5-3-5.5 3 1-6.5L3 10l6-1Z"),
    Reload("M21 10a9 9 0 1 0-1 7m1-12v5h-5"),
    Close("M6 6l12 12M6 18 18 6"),
    Check("M4 12l5 5L20 6"),
    Pi("M6 6h12v12H6ZM9 3v3m6-3v3m-6 12v3m6-3v3M3 9h3m-3 6h3m12-6h3m-3 6h3M10 10h4v4h-4Z"),
}

@Composable
internal fun Glyph(mark: Mark, modifier: Modifier = Modifier, name: String? = null,
                   tint: Color = LocalContentColor.current, size: Dp = 23.dp) {
    val path = remember(mark) { PathParser().parsePathString(mark.path).toPath() }
    Canvas(modifier.size(size).semantics { if (name != null) contentDescription = name }) {
        scale(this.size.width / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(path, tint, style = Stroke(1.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
