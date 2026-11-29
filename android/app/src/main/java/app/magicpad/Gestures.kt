package app.magicpad

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.magicpad.ui.Brand
import app.magicpad.ui.GroupGap
import app.magicpad.ui.GroupRow
import app.magicpad.ui.PageTitle

private enum class Motion { TAP, MOVE, UP_DOWN, LEFT_RIGHT, PINCH }

private data class Gesture(
    val name: String,
    val action: String,
    val motion: Motion,
)

private data class FingerGroup(
    val label: String,
    val fingers: Int,
    val gestures: List<Gesture>,
)

/** Every gesture the Mac app understands (README, "Gestures"). */
private val GROUPS =
    listOf(
        FingerGroup(
            "1 finger",
            1,
            listOf(
                Gesture("Move", "Moves the pointer", Motion.MOVE),
                Gesture("Tap", "Click. Tap twice or three times for double and triple click", Motion.TAP),
                Gesture("Tap, then drag", "Drag windows or select text", Motion.MOVE),
            ),
        ),
        FingerGroup(
            "2 fingers",
            2,
            listOf(
                Gesture("Tap", "Right-click", Motion.TAP),
                Gesture("Slide", "Scroll, with momentum", Motion.UP_DOWN),
                Gesture("Pinch or twist", "Zoom or rotate", Motion.PINCH),
                Gesture("Double-tap", "Smart Zoom", Motion.TAP),
            ),
        ),
        FingerGroup(
            "3 fingers",
            3,
            listOf(
                Gesture("Tap", "Look Up", Motion.TAP),
                Gesture("Drag", "Drag, if Three-Finger Drag is on in macOS", Motion.MOVE),
                Gesture("Swipe left or right", "Switch Spaces and full-screen apps", Motion.LEFT_RIGHT),
                Gesture("Swipe up or down", "Mission Control or App Exposé", Motion.UP_DOWN),
            ),
        ),
        FingerGroup(
            "4+",
            4,
            listOf(
                Gesture("Swipe left or right", "Switch Spaces and full-screen apps", Motion.LEFT_RIGHT),
                Gesture("Swipe up or down", "Mission Control or App Exposé", Motion.UP_DOWN),
                Gesture("Pinch in or out", "Show apps (Launchpad) or the desktop", Motion.PINCH),
            ),
        ),
    )

/** What each trackpad gesture does, picked by how many fingers it takes. */
@Composable
fun GesturesTab() {
    var picked by rememberSaveable { mutableIntStateOf(1) }
    val group = GROUPS[picked]
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        PageTitle("Gestures", Modifier.padding(top = 20.dp), sub = "Everything a Mac trackpad does, on your phone.")
        Row(
            Modifier.padding(top = 20.dp).horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GROUPS.forEachIndexed { i, g -> FingerChip(g.label, selected = i == picked) { picked = i } }
        }
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            group.gestures.forEachIndexed { i, gesture ->
                GroupRow(i, group.gestures.size) {
                    GestureArt(group.fingers, gesture.motion, i)
                    Column(Modifier.weight(1f)) {
                        Text(gesture.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            gesture.action,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
        Text(
            "The phone buzzes on every click.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 20.dp),
        )
    }
}

@Composable
private fun FingerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clip(if (selected) RoundedCornerShape(16.dp) else CircleShape)
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** A small picture of a gesture: fingertip dots and how they move, on a tile whose colour cycles down the list. */
@Composable
private fun GestureArt(
    fingers: Int,
    motion: Motion,
    index: Int,
) {
    val (tile, ink) =
        when (index % 4) {
            0 -> Brand.Lime to Brand.LimeInk
            1 -> Brand.VioletSoft to Brand.VioletInk
            2 -> Brand.Pink to Brand.PinkInk
            else -> Color.White to Brand.Violet
        }
    Canvas(Modifier.size(84.dp).clip(RoundedCornerShape(24.dp)).background(tile)) {
        val r = 5.5.dp.toPx()
        val gap = 15.dp.toPx()
        val cx = size.width / 2
        val cy = size.height / 2
        val stroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
        val reach = 20.dp.toPx()
        // Fingertips sit in a gentle arc, like a real hand.
        val tips =
            List(fingers) { i ->
                val dx = (i - (fingers - 1) / 2f) * gap
                val lift = if (fingers > 2 && (i == 0 || i == fingers - 1)) 5.dp.toPx() else 0f
                Offset(cx + dx, cy + lift)
            }
        when (motion) {
            Motion.TAP -> tips.forEach { drawCircle(ink.copy(alpha = 0.35f), r * 2f, it, style = stroke) }
            Motion.MOVE ->
                tips.forEach { drawLine(ink.copy(alpha = 0.4f), it + Offset(-reach, reach * 0.7f), it, stroke.width * 1.6f, StrokeCap.Round) }
            Motion.UP_DOWN -> {
                arrow(ink, Offset(cx, cy - r * 2.2f), Offset(0f, -1f), stroke)
                arrow(ink, Offset(cx, cy + r * 2.6f), Offset(0f, 1f), stroke)
            }
            Motion.LEFT_RIGHT -> {
                val edge = (fingers - 1) / 2f * gap + r * 2.2f
                arrow(ink, Offset(cx - edge, cy), Offset(-1f, 0f), stroke)
                arrow(ink, Offset(cx + edge, cy), Offset(1f, 0f), stroke)
            }
            Motion.PINCH -> {
                val edge = (fingers - 1) / 2f * gap + r * 1.8f
                arrow(ink, Offset(cx - edge, cy + edge * 0.6f), Offset(-0.7f, 0.7f), stroke)
                arrow(ink, Offset(cx + edge, cy - edge * 0.6f), Offset(0.7f, -0.7f), stroke)
            }
        }
        tips.forEach { drawCircle(ink, r, it) }
    }
}

/** A short arrow starting at [from] and pointing along [dir] (a unit-ish vector). */
private fun DrawScope.arrow(
    color: Color,
    from: Offset,
    dir: Offset,
    stroke: Stroke,
) {
    val len = 11.dp.toPx()
    val head = 4.5.dp.toPx()
    val tip = from + dir * len
    val side = Offset(-dir.y, dir.x)
    drawLine(color, from, tip, stroke.width, StrokeCap.Round)
    drawLine(color, tip, tip - dir * head + side * head, stroke.width, StrokeCap.Round)
    drawLine(color, tip, tip - dir * head - side * head, stroke.width, StrokeCap.Round)
}
