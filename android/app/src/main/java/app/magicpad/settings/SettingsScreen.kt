package app.magicpad.settings

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.magicpad.Controller
import app.magicpad.R
import app.magicpad.RELEASES_URL
import app.magicpad.REPO_URL
import app.magicpad.pad.Shortcut
import app.magicpad.ui.Brand
import app.magicpad.ui.BrandMark
import app.magicpad.ui.Cookie12
import app.magicpad.ui.GroupGap
import app.magicpad.ui.GroupRow
import app.magicpad.ui.IconBadge
import app.magicpad.ui.PageTitle
import app.magicpad.ui.RoundIconButton
import app.magicpad.ui.RowText
import app.magicpad.ui.SectionTitle
import app.magicpad.ui.ToggleCard
import app.magicpad.ui.TonalButton
import app.magicpad.ui.Wordmark
import app.magicpad.ui.groupShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/** The Settings hub and the four pages under it. */
enum class SettingsPage { HUB, PAD_LOOK, SHORTCUTS, CONNECTION, ABOUT }

/** Settings opened from the pad: its own screen, where Back climbs out of a page and then closes. */
@Composable
fun SettingsScreen(
    model: SettingsModel,
    controller: Controller,
    glSupported: Boolean,
    onClose: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.HUB) }
    BackHandler { if (page == SettingsPage.HUB) onClose() else page = SettingsPage.HUB }
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        SettingsFlow(page, { page = it }, model, controller, glSupported, onBack = onClose, onReplaySetup = null)
    }
}

/**
 * Shows [page]. [onBack] puts a back button on the hub (when Settings is its own screen);
 * [onReplaySetup] adds the "New here?" card (when it is a tab).
 */
@Composable
fun SettingsFlow(
    page: SettingsPage,
    onPage: (SettingsPage) -> Unit,
    model: SettingsModel,
    controller: Controller,
    glSupported: Boolean,
    onBack: (() -> Unit)?,
    onReplaySetup: (() -> Unit)?,
) {
    val toHub = { onPage(SettingsPage.HUB) }
    when (page) {
        SettingsPage.HUB -> Hub(model.value, controller, onPage, onBack, onReplaySetup)
        SettingsPage.PAD_LOOK -> PadLookPage(model, glSupported, toHub)
        SettingsPage.SHORTCUTS -> ShortcutsPage(model, toHub)
        SettingsPage.CONNECTION -> ConnectionPage(model, controller, toHub)
        SettingsPage.ABOUT -> AboutPage(toHub)
    }
}

/** A scrolling settings page with a back button (when [onBack] is given) and a big title. */
@Composable
private fun SettingsScaffold(
    title: String,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        if (onBack != null) {
            RoundIconButton(R.drawable.ic_back, "Back", onBack, Modifier.padding(top = 12.dp))
        }
        PageTitle(title, Modifier.padding(top = 20.dp, bottom = 24.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Hub(
    s: PadSettings,
    controller: Controller,
    onPage: (SettingsPage) -> Unit,
    onBack: (() -> Unit)?,
    onReplaySetup: (() -> Unit)?,
) {
    LaunchedEffect(Unit) { controller.refreshPairedMacs() }
    val paired = controller.pairedMacs.size
    SettingsScaffold("Settings", onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            HubRow(
                0,
                R.drawable.ic_palette,
                Brand.Lime,
                Brand.LimeInk,
                "Pad look",
                "${s.background.label} background · ${(s.effectiveBrightness * 100).roundToInt()}% brightness",
            ) { onPage(SettingsPage.PAD_LOOK) }
            HubRow(
                1,
                R.drawable.ic_grid,
                Brand.VioletSoft,
                Brand.VioletInk,
                "Shortcut buttons",
                if (s.shortcuts) "On · ${s.stripSide.label.lowercase()} side, ${s.stripPlace.label.lowercase()}" else "Off",
            ) { onPage(SettingsPage.SHORTCUTS) }
            HubRow(
                2,
                R.drawable.ic_wifi,
                Brand.Pink,
                Brand.PinkInk,
                "Connection",
                (if (s.autoConnect) "Auto-connect on" else "Auto-connect off") + " · " + if (paired == 1) "1 paired Mac" else "$paired paired Macs",
            ) { onPage(SettingsPage.CONNECTION) }
            HubRow(3, R.drawable.ic_info, Color.White, Brand.Violet, "About", "Help and feedback") { onPage(SettingsPage.ABOUT) }
        }
        if (onReplaySetup != null) {
            Row(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(role = Role.Button, onClick = onReplaySetup)
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("New here?", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Replay the setup steps", style = MaterialTheme.typography.bodyMedium, color = Brand.VioletMist)
                }
                IconBadge(R.drawable.ic_arrow_forward, Brand.Lime, Brand.LimeInk, shape = CircleShape, iconSize = 20.dp)
            }
        }
    }
}

@Composable
private fun HubRow(
    index: Int,
    icon: Int,
    tile: Color,
    ink: Color,
    title: String,
    sub: String,
    onClick: () -> Unit,
) {
    GroupRow(index, HUB_ROWS, onClick = onClick) {
        IconBadge(icon, tile, ink, size = 56.dp, shape = if (index % 2 == 0) RoundedCornerShape(20.dp) else CircleShape, iconSize = 26.dp)
        RowText(title, sub)
        Icon(painterResource(R.drawable.ic_chevron), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PadLookPage(
    model: SettingsModel,
    glSupported: Boolean,
    onBack: () -> Unit,
) {
    val s = model.value
    val thumb = rememberThumbnail(model.photoFile, model.photoVersion)
    SettingsScaffold("Pad look", onBack) {
        PadPreview(s, thumb, glSupported)
        SectionTitle("Background")
        BackgroundPicker(s.background, thumb, glSupported) { bg -> model.update { it.withBackground(bg) } }
        if (!glSupported) Note("Animated backgrounds need OpenGL ES 3, which this phone lacks.")
        if (s.background == PadBackground.PHOTO) PhotoSection(model, thumb)
        Spacer(Modifier.height(24.dp))
        SliderCard(
            label = "Screen brightness",
            hint = "Dimmer saves battery while you use the pad",
            value = s.effectiveBrightness,
            range = PadSettings.MIN_BRIGHTNESS..PadSettings.MAX_BRIGHTNESS,
            onChange = { v -> model.update { it.withBrightness(v) } },
        )
        Spacer(Modifier.height(8.dp))
        ToggleCard("Buzz on every click", "A small tap you can feel", s.haptics, { on -> model.update { it.withHaptics(on) } })
    }
}

/** A small landscape pad showing the chosen background, the status pill and the shortcut strip. */
@Composable
private fun PadPreview(
    s: PadSettings,
    thumb: ImageBitmap?,
    glSupported: Boolean,
) {
    val background = s.background.takeIf { !it.usesGl || glSupported } ?: PadBackground.BLACK
    Box(Modifier.fillMaxWidth().height(164.dp).clip(RoundedCornerShape(32.dp)).background(Brand.PadBlack)) {
        when (background) {
            PadBackground.BLACK -> Unit
            PadBackground.PHOTO -> {
                PhotoPreview(thumb)
                if (thumb != null) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = s.photoDim)))
            }
            PadBackground.FLUID -> FluidPreview()
            PadBackground.GLOW -> GlowPreview()
            PadBackground.AMBIENT -> AmbientPreview()
        }
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 12.dp).clip(CircleShape).background(Brand.PadSurface).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(Brand.Lime))
            Text("Your Mac", style = MaterialTheme.typography.labelMedium, color = Brand.PadInk, modifier = Modifier.padding(start = 6.dp))
        }
        if (s.shortcuts) {
            Box(
                Modifier
                    .align(app.magicpad.pad.stripAlignment(s.stripSide, s.stripPlace))
                    .padding(10.dp)
                    .size(width = 26.dp, height = 80.dp)
                    .clip(CircleShape)
                    .background(Brand.PadSurface),
            )
        }
        Text(
            "Preview",
            style = MaterialTheme.typography.labelMedium,
            color = Brand.LimeInk,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).clip(CircleShape).background(Brand.Lime).padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun ShortcutsPage(
    model: SettingsModel,
    onBack: () -> Unit,
) {
    val s = model.value
    SettingsScaffold("Shortcut buttons", onBack) {
        ToggleCard(
            "Show on the pad",
            "Music controls and screenshot, one tap away",
            s.shortcuts,
            { on -> model.update { it.withShortcuts(on) } },
            highlighted = true,
        )
        if (s.shortcuts) {
            SectionTitle("Where they sit · tap a spot")
            StripPositionPicker(s.stripSide, s.stripPlace) { side, place ->
                model.update { it.withStripSide(side).withStripPlace(place) }
            }
        }
        SectionTitle("What the buttons do")
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            Shortcut.entries.forEachIndexed { i, shortcut ->
                GroupRow(i, Shortcut.entries.size) {
                    IconBadge(shortcut.icon, Color.White, Brand.Violet, size = 40.dp, shape = CircleShape)
                    Text(shortcut.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            "They are always in the pad's quick panel too.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 12.dp),
        )
    }
}

@Composable
private fun ConnectionPage(
    model: SettingsModel,
    controller: Controller,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { controller.refreshPairedMacs() }
    val paired = controller.pairedMacs
    SettingsScaffold("Connection", onBack) {
        ToggleCard(
            "Connect automatically",
            "Skips the list when only your last-used Mac is around",
            model.value.autoConnect,
            { on -> model.update { it.withAutoConnect(on) } },
            highlighted = true,
        )
        SectionTitle("Paired Macs")
        if (paired.isEmpty()) {
            Text(
                "No Macs paired yet. Tap a Mac on the Macs tab to pair with it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
                paired.forEachIndexed { i, mac ->
                    GroupRow(i, paired.size) {
                        IconBadge(
                            R.drawable.ic_mac,
                            if (mac.lastUsed) Brand.Lime else Brand.VioletSoft,
                            if (mac.lastUsed) Brand.LimeInk else Brand.VioletInk,
                        )
                        RowText(
                            mac.name,
                            listOfNotNull("Last used".takeIf { mac.lastUsed }, if (mac.nearby) "nearby now" else "not nearby")
                                .joinToString(" · ")
                                .replaceFirstChar { it.uppercase() },
                        )
                        Text(
                            "Forget",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = Brand.Danger,
                            modifier =
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .clickable(role = Role.Button, onClickLabel = "Forget ${mac.name}") { controller.forget(mac.id) }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                        )
                    }
                }
            }
        }
        Row(
            Modifier.padding(top = 16.dp).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            IconBadge(R.drawable.ic_lock, Brand.Good, Brand.GoodInk, size = 40.dp, shape = CircleShape)
            Text(
                "Everything between your phone and Mac is encrypted and stays on your Wi-Fi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        RoundIconButton(R.drawable.ic_back, "Back", onBack, Modifier.padding(top = 12.dp))
        Column(
            Modifier
                .padding(top = 20.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(40.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(148.dp).clip(Cookie12).background(Color.White), contentAlignment = Alignment.Center) { BrandMark(76.dp) }
            Wordmark(Modifier.padding(top = 16.dp), size = 36)
            Text(
                "Version $version",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = Brand.VioletInk,
                modifier = Modifier.padding(top = 8.dp).clip(CircleShape).background(Color.White).padding(horizontal = 14.dp, vertical = 6.dp),
            )
            Text("Free and open source", style = MaterialTheme.typography.bodyMedium, color = Brand.VioletInk, modifier = Modifier.padding(top = 12.dp))
        }
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            LinkRow(0, "Get the Mac app") { uri.openUri(RELEASES_URL) }
            LinkRow(1, "Report a problem") { uri.openUri("$REPO_URL/issues") }
            LinkRow(2, "Source code on GitHub") { uri.openUri(REPO_URL) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun LinkRow(
    index: Int,
    text: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(groupShape(index, LINK_ROWS))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_external), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PhotoSection(
    model: SettingsModel,
    thumb: ImageBitmap?,
) {
    val scope = rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    val picker =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null) scope.launch { failed = !model.importPhoto(uri) }
        }
    TonalButton(
        if (thumb == null) "Choose a photo" else "Change photo",
        { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
    )
    if (failed) Note("That photo couldn't be read. Try another one.")
    SliderCard(
        label = "Photo dimming",
        hint = "Darker keeps the pad easy on the eyes",
        value = model.value.photoDim,
        range = 0f..PadSettings.MAX_PHOTO_DIM,
        onChange = { v -> model.update { it.withPhotoDim(v) } },
    )
}

/** A small decode of the saved photo, reloaded when [version] changes. */
@Composable
private fun rememberThumbnail(
    file: File,
    version: Long,
): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(null, version) {
        value =
            if (version == 0L) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = THUMB_SAMPLE })?.asImageBitmap()
                }
            }
    }
    return bitmap
}

/** A label, the value as a big percentage, a hint and a slider, on one rounded card. */
@Composable
private fun SliderCard(
    label: String,
    hint: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text("${(value * 100).roundToInt()}%", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val state = remember(range) { SliderState(value, 0, range) }
        // Follow outside changes too (the brightness default moves with the background).
        LaunchedEffect(value) { if (state.value != value) state.value = value }
        Slider(
            state = state,
            onValueChange = {
                state.value = it
                onChange(it)
            },
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

private const val THUMB_SAMPLE = 8
private const val HUB_ROWS = 4
private const val LINK_ROWS = 3
