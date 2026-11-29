package app.magicpad.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.magicpad.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A scalloped circle, like Material 3's "cookie" shapes: [lobes] soft bumps around the edge,
 * [depth] how far the dips go in (0 = a plain circle).
 */
class CookieShape(
    private val lobes: Int,
    private val depth: Float = 0.1f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val r = min(size.width, size.height) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path()
        for (i in 0..STEPS) {
            val a = 2.0 * PI * i / STEPS
            val k = r * (1f - depth + depth * cos(lobes * a).toFloat())
            val x = cx + k * sin(a).toFloat()
            val y = cy - k * cos(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }

    private companion object {
        const val STEPS = 180
    }
}

val Cookie12: Shape = CookieShape(12, 0.07f)
val Cookie8: Shape = CookieShape(8, 0.09f)
val Clover: Shape = CookieShape(4, 0.16f)

/** The MagicPad mark: an M drawn in one swipe on a violet tile. */
@Composable
fun BrandMark(size: Dp = 40.dp) {
    Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(size))
}

@Composable
fun Wordmark(
    modifier: Modifier = Modifier,
    size: Int = 24,
) {
    Text(
        "MagicPad",
        fontFamily = DisplayFont,
        fontSize = size.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.02).em,
        color = Brand.VioletInk,
        modifier = modifier,
    )
}

/** The big page title, with an optional line under it. */
@Composable
fun PageTitle(
    text: String,
    modifier: Modifier = Modifier,
    sub: String? = null,
) {
    Column(modifier.padding(horizontal = 4.dp)) {
        Text(text, style = MaterialTheme.typography.headlineLarge)
        if (sub != null) {
            Text(
                sub,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = SectionLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 8.dp, top = 28.dp, bottom = 12.dp),
    )
}

/** The main action on a screen: a tall pill. Violet by default; pass colours for lime-on-violet and the like. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    @DrawableRes trailingIcon: Int? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 30.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = BodyFont)
        if (trailingIcon != null) {
            Icon(painterResource(trailingIcon), contentDescription = null, modifier = Modifier.padding(start = 10.dp).size(20.dp))
        }
    }
}

/** A quieter action: a soft violet pill. */
@Composable
fun TonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    @DrawableRes leadingIcon: Int? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
    ) {
        if (leadingIcon != null) {
            Icon(painterResource(leadingIcon), contentDescription = null, modifier = Modifier.padding(end = 8.dp).size(18.dp))
        }
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = BodyFont)
    }
}

/** A round 48 dp icon button on a soft surface (Back, Close). */
@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = content, modifier = Modifier.size(22.dp))
    }
}

/** An icon on a coloured shape, used at the start of list rows. */
@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    shape: Shape = RoundedCornerShape(16.dp),
    iconSize: Dp = size * 0.5f,
) {
    Box(modifier.size(size).clip(shape).background(container), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(iconSize))
    }
}

/**
 * The shape of row [index] of [count] in a grouped list: big outer corners on the first and
 * last rows, small inner ones between, so the rows read as one rounded group.
 */
fun groupShape(
    index: Int,
    count: Int,
): Shape {
    val big = 28.dp
    val small = 8.dp
    val top = if (index == 0) big else small
    val bottom = if (index == count - 1) big else small
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** Gap between the rows of a grouped list. */
val GroupGap = 4.dp

/** One row of a grouped list. Clickable when [onClick] is given. */
@Composable
fun GroupRow(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = groupShape(index, count)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** Title over a quieter line, the usual text of a list row. */
@Composable
fun RowScope.RowText(
    title: String,
    sub: String? = null,
) {
    Column(Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A big rounded card with a title, a description and a switch. The whole card toggles. */
@Composable
fun ToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val container = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer
    val ink = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val sub = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(container)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
            Text(description, style = MaterialTheme.typography.bodySmall, color = sub)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent =
                if (checked) {
                    { Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
                } else {
                    null
                },
        )
    }
}

/** A scalloped shape that turns slowly, with [content] sitting still in the middle: "working on it". */
@Composable
fun SpinningCookie(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    shape: Shape = Cookie12,
    periodMs: Int = 8000,
    content: @Composable () -> Unit = {},
) {
    val turn by rememberInfiniteTransition(label = "cookie").animateFloat(
        0f,
        360f,
        infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "cookie",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = turn }.clip(shape).background(color))
        content()
    }
}

/**
 * A page that fits any screen: [top] at the top and [bottom] pinned to the bottom when there is
 * room, and the whole thing scrolling (buttons included, never overlapping) when there isn't.
 * [top] is told the height available so it can size its artwork to the screen.
 */
@Composable
fun FitPage(
    modifier: Modifier = Modifier,
    bottom: @Composable ColumnScope.() -> Unit = {},
    top: @Composable ColumnScope.(available: Dp) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val available = maxHeight
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.fillMaxWidth()) { top(available) }
            Column(Modifier.fillMaxWidth().padding(top = 16.dp), content = bottom)
        }
    }
}
