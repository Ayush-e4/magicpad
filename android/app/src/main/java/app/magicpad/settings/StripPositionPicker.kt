package app.magicpad.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.magicpad.pad.stripAlignment
import app.magicpad.ui.Brand

/**
 * A small landscape phone with six spots (left/right × top/middle/bottom). Tap one to put
 * the shortcut buttons there; the chosen spot shows a mini strip.
 */
@Composable
fun StripPositionPicker(
    side: StripSide,
    place: StripPlace,
    onPick: (StripSide, StripPlace) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .aspectRatio(PHONE_RATIO)
                .clip(RoundedCornerShape(32.dp))
                .background(Brand.PadBlack)
                .padding(12.dp)
                .selectableGroup(),
        ) {
            for (s in StripSide.entries) {
                for (p in StripPlace.entries) {
                    val chosen = s == side && p == place
                    Box(
                        Modifier
                            .align(stripAlignment(s, p))
                            .size(width = 44.dp, height = SPOT_HEIGHT)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = chosen, role = Role.RadioButton, onClick = { onPick(s, p) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (chosen) MiniStrip() else Spot()
                    }
                }
            }
        }
        Text(
            "${side.label} side, ${place.label.lowercase()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun MiniStrip() {
    Column(
        Modifier.clip(RoundedCornerShape(50)).background(Brand.Lime).padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(4) { Box(Modifier.size(5.dp).clip(CircleShape).background(Brand.LimeInk)) }
    }
}

@Composable
private fun Spot() {
    Box(Modifier.size(18.dp).clip(CircleShape).background(Brand.PadSurfaceHigh))
}

private const val PHONE_RATIO = 1.9f

/** Three spots stack on each side without overlapping, even at the drawing's 320 dp width. */
private val SPOT_HEIGHT = 46.dp
