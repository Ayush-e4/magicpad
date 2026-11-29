package app.magicpad.ui

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * Shows [content], with the MagicPad intro on top the first time the app opens (not after a
 * rotation or when coming back from the background). The mark pops in, a finger draws the
 * M, the fingertip lands, then everything fades away. Skipped when system animations are off.
 */
@Composable
fun WithIntro(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val animationsOn =
        remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    var done by rememberSaveable { mutableStateOf(!animationsOn) }
    Box(Modifier.fillMaxSize()) {
        content()
        if (!done) Intro(onDone = { done = true })
    }
}

@Composable
private fun Intro(onDone: () -> Unit) {
    val icon = remember { Animatable(0f) }
    val trail = remember { Animatable(0f) }
    val dot = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        coroutineScope {
            listOf(
                async { icon.animateTo(1f, tween(ICON_MS, easing = FastOutSlowInEasing)) },
                async {
                    delay(TRAIL_DELAY_MS)
                    trail.animateTo(1f, tween(TRAIL_MS, easing = FastOutSlowInEasing))
                },
                async {
                    delay(TRAIL_DELAY_MS + TRAIL_MS - DOT_LEAD_MS)
                    dot.animateTo(1f, tween(DOT_MS, easing = FastOutSlowInEasing))
                },
                async {
                    delay(TEXT_DELAY_MS)
                    text.animateTo(1f, tween(TEXT_MS, easing = FastOutSlowInEasing))
                },
            ).awaitAll()
        }
        delay(HOLD_MS)
        fade.animateTo(0f, tween(FADE_MS, easing = LinearEasing))
        onDone()
    }
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade.value }
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AnimatedMark(icon.value, trail.value, dot.value, Modifier.size(220.dp))
        Column(
            Modifier.padding(top = 20.dp).graphicsLayer {
                alpha = text.value
                translationY = (1f - text.value) * 12.dp.toPx()
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Wordmark(size = 36)
            Text(
                "Your phone is your Mac's trackpad",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** The logo drawn in steps: [icon] pops the tile in, [trail] draws the M, [dot] lands the fingertip. */
@Composable
private fun AnimatedMark(
    icon: Float,
    trail: Float,
    dot: Float,
    modifier: Modifier,
) {
    val swipe = remember { PathParser().parsePathString(M_PATH).toPath() }
    val measure = remember { PathMeasure().apply { setPath(swipe, false) } }
    val partial = remember { Path() }
    Box(modifier, contentAlignment = Alignment.Center) {
        SpinningCookie(
            size = 220.dp,
            color = Brand.VioletSoft,
            modifier = Modifier.graphicsLayer {
                scaleX = icon
                scaleY = icon
                alpha = icon
            },
            periodMs = 14000,
        )
        Canvas(
            Modifier.size(112.dp).graphicsLayer {
                scaleX = 0.5f + 0.5f * icon
                scaleY = 0.5f + 0.5f * icon
                rotationZ = -18f * (1f - icon)
                alpha = icon
            },
        ) {
            scale(size.minDimension / LOGO_SIZE, pivot = Offset.Zero) {
                drawRoundRect(Brand.Violet, size = Size(LOGO_SIZE, LOGO_SIZE), cornerRadius = CornerRadius(20f))
                partial.reset()
                measure.getSegment(0f, measure.length * trail, partial, true)
                drawPath(partial, Color.White, style = Stroke(STROKE, cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (dot > 0f) drawCircle(Brand.Lime, radius = 5.5f * dot, center = Offset(46f, 45f))
            }
        }
    }
}

private const val LOGO_SIZE = 64f
private const val STROKE = 6.5f
private const val M_PATH = "M18,45V21l14,15 14,-15v24"

private const val ICON_MS = 450
private const val TRAIL_DELAY_MS = 300L
private const val TRAIL_MS = 550
private const val DOT_LEAD_MS = 100L
private const val DOT_MS = 300
private const val TEXT_DELAY_MS = 500L
private const val TEXT_MS = 450
private const val HOLD_MS = 350L
private const val FADE_MS = 300
