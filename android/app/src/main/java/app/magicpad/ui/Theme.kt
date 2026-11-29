package app.magicpad.ui

import androidx.annotation.FontRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import app.magicpad.R
import androidx.compose.ui.unit.sp

/** MagicPad's colours: a vivid violet, a lime pop and a soft pink, on lightly tinted surfaces. */
object Brand {
    val Violet = Color(0xFF5B34E6)
    val VioletDeep = Color(0xFF47219F)
    val VioletInk = Color(0xFF1E0B6B)
    val VioletSoft = Color(0xFFE5DEFF)
    val VioletMist = Color(0xFFDCD2FF)
    val Lime = Color(0xFFD3F36B)
    val LimeInk = Color(0xFF1E2A00)
    val Pink = Color(0xFFFFD8E6)
    val PinkInk = Color(0xFF4A0A27)
    val Amber = Color(0xFFF2B84B)
    val AmberInk = Color(0xFF3A2600)
    val Good = Color(0xFFD4F5E3)
    val GoodInk = Color(0xFF0E5C3A)
    val Danger = Color(0xFF8C1D18)

    /** The pad and everything drawn on it stay dark, whatever the app theme. */
    val PadBlack = Color(0xFF0E0C14)
    val PadSurface = Color(0xFF1D1A26)
    val PadSurfaceHigh = Color(0xFF2A2538)
    val PadLine = Color(0xFF3A3449)
    val PadInk = Color(0xFFECE6F5)
    val PadMuted = Color(0xFFB4ABC6)
    val PadViolet = Color(0xFFC1B2FF)
    val PadVioletContainer = Color(0xFF3D2A9E)
    val PadPinkContainer = Color(0xFF5E2139)
}

private val Light =
    lightColorScheme(
        primary = Brand.Violet,
        onPrimary = Color.White,
        primaryContainer = Brand.VioletSoft,
        onPrimaryContainer = Brand.VioletInk,
        secondary = Brand.Violet,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD8CCFF),
        onSecondaryContainer = Brand.VioletInk,
        tertiaryContainer = Brand.Pink,
        onTertiaryContainer = Brand.PinkInk,
        background = Color(0xFFFCF8FF),
        onBackground = Color(0xFF1C1826),
        surface = Color(0xFFFCF8FF),
        onSurface = Color(0xFF1C1826),
        surfaceVariant = Color(0xFFEAE2F6),
        onSurfaceVariant = Color(0xFF5F5870),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF7F2FD),
        surfaceContainer = Color(0xFFF3EDFB),
        surfaceContainerHigh = Color(0xFFEAE2F6),
        surfaceContainerHighest = Color(0xFFE2D9F0),
        outline = Color(0xFFD5CCE3),
        outlineVariant = Color(0xFFE2D9F0),
        error = Color(0xFFB3261E),
        errorContainer = Brand.Pink,
        onErrorContainer = Brand.PinkInk,
    )

/** One variable font file, exposed at the four weights the app uses. */
private fun variable(
    @FontRes font: Int,
): FontFamily =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { w ->
            Font(font, weight = w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))
        },
    )

/** Outfit for headlines, Figtree for everything else (both SIL OFL, see android/licenses). */
val DisplayFont: FontFamily = variable(R.font.outfit)
val BodyFont: FontFamily = variable(R.font.figtree)

private val base = Typography()

private fun TextStyle.display(
    size: Int,
    line: Int,
) = copy(
    fontFamily = DisplayFont,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.03).em,
)

/** Big, tight headlines; calm, slightly larger body text. */
private val Type =
    base.copy(
        displaySmall = base.displaySmall.display(44, 46),
        headlineLarge = base.headlineLarge.display(40, 42),
        headlineMedium = base.headlineMedium.display(34, 38),
        headlineSmall = base.headlineSmall.display(26, 30),
        titleLarge = base.titleLarge.copy(fontFamily = DisplayFont, fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = BodyFont, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        bodyLarge = base.bodyLarge.copy(fontFamily = BodyFont, fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = BodyFont, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp),
        bodySmall = base.bodySmall.copy(fontFamily = BodyFont, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
        labelLarge = base.labelLarge.copy(fontFamily = BodyFont, fontSize = 16.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        labelMedium = base.labelMedium.copy(fontFamily = BodyFont, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        labelSmall = base.labelSmall.copy(fontFamily = BodyFont, letterSpacing = 0.sp),
        titleSmall = base.titleSmall.copy(fontFamily = BodyFont, letterSpacing = 0.sp),
    )

/** The label above a group ("Other Macs nearby", "Background"). */
val SectionLabel: TextStyle get() = Type.bodyMedium.copy(fontWeight = FontWeight.Bold)

/** Light only for now; dark comes later. */
@Composable
fun MagicPadTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Light, typography = Type, content = content)
}
