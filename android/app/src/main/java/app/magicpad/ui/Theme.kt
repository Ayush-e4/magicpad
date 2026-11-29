package app.magicpad.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** MagicPad's colours: graphite ink on soft grey, one electric indigo, a mint fingertip trail. */
object Brand {
    val Indigo = Color(0xFF4646E6)
    val Violet = Color(0xFFA25BFF)
    val Mint = Color(0xFF7CF5CB)
    val Online = Color(0xFF12A774)

    /** Frosted overlays on the pad. */
    val Glass = Color(0xC7FFFFFF)
    val GlassLine = Color(0x1A0F1115)
}

private val Light =
    lightColorScheme(
        primary = Brand.Indigo,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE1E0FF),
        onPrimaryContainer = Color(0xFF1F1F7A),
        secondary = Color(0xFF2F2FB8),
        onSecondary = Color.White,
        tertiaryContainer = Color(0xFFFFF1E6),
        onTertiaryContainer = Color(0xFF8F4208),
        background = Color(0xFFF3F4F6),
        onBackground = Color(0xFF0F1115),
        surface = Color(0xFFF3F4F6),
        onSurface = Color(0xFF0F1115),
        surfaceVariant = Color(0xFFE4E6EC),
        onSurfaceVariant = Color(0xFF5A6070),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color.White,
        surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFECEEF2),
        surfaceContainerHighest = Color(0xFFE4E6EC),
        outline = Color(0xFFC9CDD5),
        outlineVariant = Color(0xFFE2E5EA),
        error = Color(0xFFB42318),
        errorContainer = Color(0xFFFDE8E8),
        onErrorContainer = Color(0xFFB42318),
    )

private val base = Typography()

/** Big, tight headlines (Pixel-style), calm body text. */
private val Type =
    base.copy(
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03).em),
        headlineLarge = base.headlineLarge.copy(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.03).em),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em),
    )

/** Small caps-style label above a group ("OTHER MACS", "PAD LOOK"). */
val SectionLabel: TextStyle get() = Type.labelMedium

/** Light only for now; dark comes later. */
@Composable
fun MagicPadTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Light, typography = Type, content = content)
}
