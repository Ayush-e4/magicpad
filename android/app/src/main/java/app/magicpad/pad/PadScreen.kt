package app.magicpad.pad

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.magicpad.Controller
import app.magicpad.Problem
import app.magicpad.R
import app.magicpad.settings.PadBackground
import app.magicpad.settings.PadSettings
import app.magicpad.ui.BodyFont
import app.magicpad.ui.Brand
import app.magicpad.ui.Clover
import app.magicpad.ui.Cookie8
import app.magicpad.ui.DisplayFont
import app.magicpad.ui.SpinningCookie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * The live pad: the chosen background at the bottom, the transparent [PadView] on top
 * (it takes every touch), then the status pill, shortcut strip, notices and quick panel.
 * Everything here is dark whatever the app theme, so the pad stays easy on the eyes.
 */
@Composable
fun PadScreen(
    macName: String,
    live: Boolean,
    trouble: Problem?,
    controller: Controller,
    settings: PadSettings,
    onSettingsChange: ((PadSettings) -> PadSettings) -> Unit,
    photo: File,
    photoVersion: Long,
) {
    val context = LocalContext.current
    val glSupported = remember { PadGl.supported(context) }
    val background = settings.background.takeIf { !it.usesGl || glSupported } ?: PadBackground.BLACK
    val pointers = remember { PointerBuffer() }
    val gl = remember(background) { if (background.usesGl) PadGl(context, background, pointers) else null }
    if (gl != null) FollowLifecycle(gl)
    var panelOpen by rememberSaveable { mutableStateOf(false) }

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
        StatusPill(macName, live, Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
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
                "One more step on your Mac",
                "Your Mac hasn't let MagicPad move the pointer yet. Click MagicPad's icon in its menu bar, then Allow Accessibility access.",
                Modifier.align(Alignment.Center),
                art = { NoticeBadge(R.drawable.ic_shield, Brand.PadViolet, Color(0xFF24106E), spinning = false) },
            )
        }
        if (trouble != null) {
            Notice(
                trouble.title,
                trouble.help + " Still trying to reconnect.",
                Modifier.align(Alignment.Center),
                art = { NoticeBadge(R.drawable.ic_refresh, Brand.Amber, Brand.AmberInk, spinning = true) },
                action = "Back to my Macs" to controller::leave,
            )
        }
        // Above PadView: Compose hit-tests it first, so touches that start here never reach the Mac.
        PadButton(R.drawable.ic_settings, "Open quick panel", { panelOpen = true }, Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp))

        AnimatedVisibility(panelOpen, enter = fadeIn(), exit = fadeOut()) {
            // A scrim that swallows touches so nothing reaches the Mac while the panel is open.
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).pointerInput(Unit) { detectTapGestures { panelOpen = false } })
        }
        AnimatedVisibility(
            panelOpen,
            Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
        ) {
            QuickPanel(
                macName = macName,
                live = live,
                brightness = settings.effectiveBrightness,
                onBrightness = { v -> onSettingsChange { it.withBrightness(v) } },
                onShortcut = controller::runShortcut,
                onClose = { panelOpen = false },
                onDisconnect = controller::leave,
                onSettings = controller::openSettings,
            )
        }
    }
}

/** The Mac's name on a dark pill, with a dot that is lime when live and amber while reconnecting. */
@Composable
private fun StatusPill(
    macName: String,
    live: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier.clip(CircleShape).background(Brand.PadSurface).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (live) Brand.Lime else Brand.Amber))
        Text(
            if (live) macName else "Reconnecting to $macName",
            color = if (live) Brand.PadMuted else Brand.PadInk,
            fontFamily = BodyFont,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp).widthIn(max = 280.dp),
        )
    }
}

/** A round 48 dp button on the pad's dark surface. */
@Composable
private fun PadButton(
    icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = Brand.PadSurface,
) {
    Box(
        modifier
            .size(48.dp)
            .systemGestureExclusion()
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = Brand.PadInk, modifier = Modifier.size(22.dp))
    }
}

/** The icon on a coloured shape at the start of a notice; the shape turns while something is being retried. */
@Composable
private fun NoticeBadge(
    icon: Int,
    container: Color,
    ink: Color,
    spinning: Boolean,
) {
    if (spinning) {
        SpinningCookie(104.dp, container, shape = Cookie8, periodMs = 6000) {
            Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(38.dp))
        }
    } else {
        Box(Modifier.size(104.dp).clip(Clover).background(container), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = ink, modifier = Modifier.size(38.dp))
        }
    }
}

/** A card over the pad that explains what's wrong, with an optional button. */
@Composable
private fun Notice(
    title: String,
    help: String,
    modifier: Modifier,
    art: @Composable () -> Unit,
    action: Pair<String, () -> Unit>? = null,
) {
    Row(
        modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 600.dp)
            .clip(RoundedCornerShape(40.dp))
            .background(Brand.PadSurface)
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        art()
        Column(Modifier.weight(1f)) {
            Text(title, color = Brand.PadInk, fontFamily = DisplayFont, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold)
            Text(help, color = Brand.PadMuted, fontFamily = BodyFont, fontSize = 15.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 6.dp))
            if (action != null) {
                Text(
                    action.first,
                    color = Brand.VioletSoft,
                    fontFamily = BodyFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .padding(top = 14.dp)
                            .clip(CircleShape)
                            .background(Brand.PadVioletContainer)
                            .clickable(role = Role.Button, onClick = action.second)
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                )
            }
        }
    }
}

/** Slides in from the right: shortcuts, brightness, and the ways out of the pad. */
@Composable
private fun QuickPanel(
    macName: String,
    live: Boolean,
    brightness: Float,
    onBrightness: (Float) -> Unit,
    onShortcut: (Shortcut) -> Unit,
    onClose: () -> Unit,
    onDisconnect: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        Modifier
            .padding(12.dp)
            .fillMaxHeight()
            .width(372.dp)
            .systemGestureExclusion()
            .clip(RoundedCornerShape(36.dp))
            .background(Brand.PadSurface)
            .pointerInput(Unit) { detectTapGestures { } } // Taps on the panel itself must not close it.
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    macName,
                    color = Brand.PadInk,
                    fontFamily = DisplayFont,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (live) Brand.Lime else Brand.Amber))
                    Text(
                        if (live) "Connected" else "Reconnecting",
                        color = Brand.PadMuted,
                        fontFamily = BodyFont,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
            PadButton(R.drawable.ic_close, "Close panel", onClose, container = Brand.PadSurfaceHigh)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (shortcut in Shortcut.entries) {
                val main = shortcut == Shortcut.PLAY_PAUSE
                Box(
                    Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (main) Brand.Lime else Brand.PadSurfaceHigh)
                        .clickable(enabled = live, role = Role.Button, onClickLabel = shortcut.label) { onShortcut(shortcut) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(shortcut.icon),
                        contentDescription = shortcut.label,
                        tint = if (main) Brand.LimeInk else Brand.PadInk,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(CircleShape).background(Brand.PadSurfaceHigh).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_sun), contentDescription = null, tint = Brand.PadMuted, modifier = Modifier.size(20.dp))
            val slider = remember { SliderState(brightness, 0, PadSettings.MIN_BRIGHTNESS..PadSettings.MAX_BRIGHTNESS) }
            Slider(
                state = slider,
                onValueChange = {
                    slider.value = it
                    onBrightness(it)
                },
                colors =
                    SliderDefaults.colors(
                        thumbColor = Brand.PadViolet,
                        activeTrackColor = Brand.PadViolet,
                        inactiveTrackColor = Brand.PadLine,
                    ),
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            )
            Text(
                "${(brightness * 100).roundToInt()}%",
                color = Brand.PadMuted,
                fontFamily = BodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(Brand.PadPinkContainer)
                    .clickable(role = Role.Button, onClick = onDisconnect),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_power), contentDescription = null, tint = Brand.Pink, modifier = Modifier.size(18.dp))
                    Text(
                        "Disconnect",
                        color = Brand.Pink,
                        fontFamily = BodyFont,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(Brand.PadVioletContainer)
                    .clickable(role = Role.Button, onClick = onSettings),
                contentAlignment = Alignment.Center,
            ) {
                Text("All settings", color = Brand.VioletSoft, fontFamily = BodyFont, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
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

