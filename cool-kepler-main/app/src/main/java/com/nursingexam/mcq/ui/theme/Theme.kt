package com.nursingexam.mcq.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.nursingexam.mcq.R

/** Light is the default. The choice is remembered on the phone. */
object ThemeMode {
    private const val PREFS = "theme_prefs"
    private const val KEY_DARK = "dark"
    var dark by mutableStateOf(false)
        private set

    fun load(context: Context) {
        dark = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DARK, false)
    }

    fun toggle(context: Context) {
        dark = !dark
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DARK, dark).apply()
    }
}

/** The whole palette. One accent colour, everything else is black, white or grey. */
object Ink {
    private val d get() = ThemeMode.dark
    val Bg get() = if (d) Color(0xFF08080A) else Color(0xFFFAFAF7)
    val Fg get() = if (d) Color(0xFFFFFFFF) else Color(0xFF08080A)
    val Dim get() = if (d) Color(0xFF8A8A90) else Color(0xFF5E5E66)      // ≥5.5:1 on Bg in both modes
    val Line get() = if (d) Color(0xFF2A2A2E) else Color(0xFFD9D9DD)     // thin dividers
    val Accent get() = if (d) Color(0xFFFF3B30) else Color(0xFFD92B20)   // red (≥4.5:1 on Bg)
    val OnAccent get() = if (d) Color(0xFF08080A) else Color(0xFFFFFFFF) // text on a red button
    val Selected get() = if (d) Color(0xFF141416) else Color(0xFFF0F0EB) // selected / pressed background
    val Raised get() = if (d) Color(0xFF111114) else Color(0xFFFFFFFF)   // dialogs / sheets
}

val InterTight = FontFamily(
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_medium, FontWeight.Medium),
    Font(R.font.inter_tight_bold, FontWeight.Bold),
    Font(R.font.inter_tight_extrabold, FontWeight.ExtraBold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

/** Text styles used by every screen (getters so they follow the light/dark choice). */
object InkText {
    val Breadcrumb get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, lineHeight = 18.sp, color = Ink.Accent)
    val Label get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 12.sp, lineHeight = 16.sp, color = Ink.Dim)
    val Mono get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 14.sp, lineHeight = 20.sp, color = Ink.Fg)
    val MonoDim get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, lineHeight = 18.sp, color = Ink.Dim)
    val Error get() = TextStyle(fontFamily = JetBrainsMono, fontSize = 13.sp, lineHeight = 18.sp, color = Ink.Accent)
    val Headline get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp, lineHeight = 44.sp, letterSpacing = (-0.04).em, color = Ink.Fg
    )
    val RowTitle get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = (-0.02).em, color = Ink.Fg
    )
    val Question get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 29.sp, letterSpacing = (-0.01).em, color = Ink.Fg
    )
    val Body get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 23.sp, color = Ink.Fg
    )
    val Button get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp, lineHeight = 22.sp, letterSpacing = (-0.01).em
    )
    val Giant get() = TextStyle(
        fontFamily = InterTight, fontWeight = FontWeight.ExtraBold,
        fontSize = 96.sp, lineHeight = 92.sp, letterSpacing = (-0.05).em, color = Ink.Fg
    )
}

private fun inkColors(dark: Boolean) =
    if (dark) darkColorScheme(
        primary = Ink.Accent, onPrimary = Ink.OnAccent,
        secondary = Ink.Fg, onSecondary = Ink.Bg,
        background = Ink.Bg, onBackground = Ink.Fg,
        surface = Ink.Bg, onSurface = Ink.Fg,
        surfaceVariant = Ink.Raised, onSurfaceVariant = Ink.Dim,
        surfaceContainer = Ink.Raised, surfaceContainerHigh = Ink.Raised, surfaceContainerHighest = Ink.Raised,
        surfaceContainerLow = Ink.Bg, surfaceContainerLowest = Ink.Bg,
        primaryContainer = Ink.Bg, onPrimaryContainer = Ink.Fg,
        secondaryContainer = Ink.Raised, onSecondaryContainer = Ink.Fg,
        outline = Ink.Line, outlineVariant = Ink.Line,
        error = Ink.Accent, onError = Ink.OnAccent
    ) else lightColorScheme(
        primary = Ink.Accent, onPrimary = Ink.OnAccent,
        secondary = Ink.Fg, onSecondary = Ink.Bg,
        background = Ink.Bg, onBackground = Ink.Fg,
        surface = Ink.Bg, onSurface = Ink.Fg,
        surfaceVariant = Ink.Raised, onSurfaceVariant = Ink.Dim,
        surfaceContainer = Ink.Raised, surfaceContainerHigh = Ink.Raised, surfaceContainerHighest = Ink.Raised,
        surfaceContainerLow = Ink.Bg, surfaceContainerLowest = Ink.Bg,
        primaryContainer = Ink.Bg, onPrimaryContainer = Ink.Fg,
        secondaryContainer = Ink.Raised, onSecondaryContainer = Ink.Fg,
        outline = Ink.Line, outlineVariant = Ink.Line,
        error = Ink.Accent, onError = Ink.OnAccent
    )

private fun body(size: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = InterTight, fontWeight = weight, fontSize = size.sp, lineHeight = (size * 1.4).sp)

private fun inkTypography() = Typography(
    displayLarge = InkText.Headline, displayMedium = InkText.Headline, displaySmall = InkText.Headline,
    headlineLarge = InkText.Headline, headlineMedium = InkText.RowTitle, headlineSmall = InkText.RowTitle,
    titleLarge = InkText.RowTitle, titleMedium = body(18, FontWeight.Bold), titleSmall = body(16, FontWeight.Bold),
    bodyLarge = body(17), bodyMedium = body(16), bodySmall = body(14),
    labelLarge = InkText.Button, labelMedium = InkText.Label, labelSmall = InkText.Label
)

/** Sharp corners everywhere. */
private val Square = RoundedCornerShape(0.dp)

private val InkShapes = Shapes(
    extraSmall = Square, small = Square, medium = Square,
    large = Square, extraLarge = Square
)

@Composable
fun NursingMcqTheme(content: @Composable () -> Unit) {
    val dark = ThemeMode.dark
    val colors = remember(dark) { inkColors(dark) }
    val typography = remember(dark) { inkTypography() }
    MaterialTheme(colorScheme = colors, typography = typography, shapes = InkShapes, content = content)
}
