package app.magicpad.pad

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.magicpad.Controller
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import app.magicpad.ui.Brand
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import app.magicpad.Problem
import app.magicpad.R
import app.magicpad.settings.PadBackground
import app.magicpad.settings.PadSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The live pad: the chosen background at the bottom, the transparent [PadView] on top
 * (it takes every touch), and the faint status label above both.
 */
@Composable
fun PadScreen(
    macName: String,
    live: Boolean,
    trouble: Problem?,
    controller: Controller,
    settings: PadSettings,
    photo: File,
    photoVersion: Long,
) {
    val context = LocalContext.current
    val glSupported = remember { PadGl.supported(context) }
    val background = settings.background.takeIf { !it.usesGl || glSupported } ?: PadBackground.BLACK
    val pointers = remember { PointerBuffer() }
    val gl = remember(background) { if (background.usesGl) PadGl(context, background, pointers) else null }
    if (gl != null) FollowLifecycle(gl)

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        when {
            gl != null -> AndroidView(factory = { gl.view }, modifier = Modifier.fillMaxSize())
            background == PadBackground.PHOTO && photoVersion != 0L -> PhotoLayer(photo, photoVersion, settings.photoDim)
        }
        key(gl) {
            AndroidView(
                factory = { ctx ->
                    if (gl == null) {
                        PadView(ctx, controller::onTouches)
                    } else {
                        PadView(ctx, controller::onTouches, pointers, Runnable { gl.renderer.kick() })
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        StatusPill(macName, live, Modifier.align(Alignment.TopCenter).padding(top = 10.dp))
        if (settings.shortcuts) {
            ShortcutStrip(
                settings.stripSide,
                settings.stripPlace,
                controller::runShortcut,
                Modifier.align(stripAlignment(settings.stripSide, settings.stripPlace)),
                enabled = live,
            )
        }
        if (live && !controller.macAccess) {
            Notice(
                "Your Mac hasn't allowed MagicPad to move the pointer",
                "On the Mac, click MagicPad's icon in the menu bar, then Allow Accessibility access.",
                Modifier.align(Alignment.TopCenter).padding(top = 52.dp),
            )
        }
        if (trouble != null) {
            Notice(
                trouble.title,
                trouble.help + " Still trying to reconnect…",
                Modifier.align(Alignment.Center),
                action = "Back to Macs" to controller::leave,
            )
        }
        // Above PadView: Compose hit-tests it first, so touches that start here never reach the Mac.
        SettingsGear(controller::openSettings, Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp))
    }
}

/** A card over the pad that explains what's wrong, with an optional button. */
@Composable
private fun Notice(
    title: String,
    help: String,
    modifier: Modifier,
    action: Pair<String, () -> Unit>? = null,
) {
    Column(
        modifier
            .widthIn(max = 460.dp)
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(R.drawable.ic_shield),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp).size(24.dp),
        )
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(
            help,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (action != null) {
            FilledTonalButton(onClick = action.second, modifier = Modifier.padding(top = 12.dp)) {
                Text(action.first, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** The Mac's name on a frosted pill, with a dot that is green when live and amber while reconnecting. */
@Composable
private fun StatusPill(
    macName: String,
    live: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Brand.Glass.copy(alpha = if (live) PILL_ALPHA_LIVE else PILL_ALPHA_WAIT))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(if (live) Brand.Online else Color(0xFFE8A23A)))
        Text(
            if (live) macName else "Reconnecting to $macName…",
            color = Color(0xFF0F1115),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** A frosted round Settings button (40 dp, 48 dp touch target). */
@Composable
private fun SettingsGear(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier
            .size(48.dp)
            .systemGestureExclusion()
            .clickable(role = Role.Button, onClickLabel = "Settings", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Brand.Glass.copy(alpha = GEAR_ALPHA)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_settings),
                contentDescription = "Settings",
                tint = Color(0xFF0F1115),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Resumes and pauses the GL thread (and the Ambient ticker) with the activity. */
@Composable
private fun FollowLifecycle(gl: PadGl) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(gl, owner) {
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> gl.onResume()
                    Lifecycle.Event.ON_PAUSE -> gl.onPause()
                    else -> Unit
                }
            }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            gl.onPause()
        }
    }
}

/** The saved photo, cropped to fill, under a black overlay of [dim] opacity. Static: nothing per frame. */
@Composable
private fun PhotoLayer(
    file: File,
    version: Long,
    dim: Float,
) {
    val image by produceState<ImageBitmap?>(null, version) {
        value = withContext(Dispatchers.IO) { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }
    }
    val bitmap = image ?: return
    Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
}

private const val PILL_ALPHA_LIVE = 0.55f
private const val PILL_ALPHA_WAIT = 0.85f
private const val GEAR_ALPHA = 0.55f
