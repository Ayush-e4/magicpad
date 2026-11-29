package app.magicpad

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.magicpad.settings.SettingsFlow
import app.magicpad.settings.SettingsModel
import app.magicpad.settings.SettingsPage
import app.magicpad.ui.Brand
import app.magicpad.ui.BrandMark
import app.magicpad.ui.Clover
import app.magicpad.ui.Cookie8
import app.magicpad.ui.FitPage
import app.magicpad.ui.GroupGap
import app.magicpad.ui.GroupRow
import app.magicpad.ui.IconBadge
import app.magicpad.ui.PrimaryButton
import app.magicpad.ui.RowText
import app.magicpad.ui.SectionTitle
import app.magicpad.ui.SpinningCookie
import app.magicpad.ui.TonalButton
import app.magicpad.ui.Wordmark

private enum class HomeTab(
    val label: String,
    val icon: Int,
) {
    MACS("Macs", R.drawable.ic_mac),
    GESTURES("Gestures", R.drawable.ic_hand),
    SETTINGS("Settings", R.drawable.ic_settings),
}

/** The app outside a session: Macs, the gestures guide and Settings, behind a bottom bar. */
@Composable
fun MainShell(
    controller: Controller,
    settings: SettingsModel,
    glSupported: Boolean,
    onReplaySetup: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.MACS) }
    var page by rememberSaveable { mutableStateOf(SettingsPage.HUB) }
    val inSubPage = tab == HomeTab.SETTINGS && page != SettingsPage.HUB
    BackHandler(enabled = inSubPage) { page = SettingsPage.HUB }
    BackHandler(enabled = tab != HomeTab.MACS && !inSubPage) { tab = HomeTab.MACS }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            when (tab) {
                HomeTab.MACS ->
                    MacsTab(
                        macs = AutoConnectRule.lastUsedFirst(controller.macs, controller.lastMacId),
                        lastId = controller.lastMacId,
                        isPaired = controller::isPaired,
                        note = controller.homeNote,
                        onWifi = controller.onWifi,
                        onPick = controller::pick,
                        onReplaySetup = onReplaySetup,
                    )
                HomeTab.GESTURES -> GesturesTab()
                HomeTab.SETTINGS -> SettingsFlow(page, { page = it }, settings, controller, glSupported, onBack = null, onReplaySetup = onReplaySetup)
            }
        }
        if (!inSubPage) {
            BottomBar(tab) {
                tab = it
                page = SettingsPage.HUB
            }
        } else {
            Spacer(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)))
        }
    }
}

/**
 * The three tabs. Shorter than the stock bar, with a pill that springs across to the chosen tab
 * while its icon pops; only the bar animates, the page above just switches.
 */
@Composable
private fun BottomBar(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .height(BAR_HEIGHT),
    ) {
        val slot = maxWidth / HomeTab.entries.size
        val pillX by animateDpAsState(
            slot * selected.ordinal + (slot - PILL_WIDTH) / 2,
            spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "pill",
        )
        Box(
            Modifier
                .offset { IntOffset(pillX.roundToPx(), PILL_TOP.roundToPx()) }
                .size(width = PILL_WIDTH, height = PILL_HEIGHT)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            for (t in HomeTab.entries) {
                val on = t == selected
                val pop by animateFloatAsState(
                    if (on) 1.12f else 1f,
                    spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                    label = "pop",
                )
                val ink by animateColorAsState(if (on) Brand.VioletInk else MaterialTheme.colorScheme.onSurfaceVariant, label = "ink")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = on,
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(t) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.padding(top = PILL_TOP).height(PILL_HEIGHT), contentAlignment = Alignment.Center) {
                        Icon(
                            painterResource(t.icon),
                            contentDescription = null,
                            tint = ink,
                            modifier =
                                Modifier.size(22.dp).graphicsLayer {
                                    scaleX = pop
                                    scaleY = pop
                                },
                        )
                    }
                    Text(
                        t.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold,
                        color = ink,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
        }
    }
}

private val BAR_HEIGHT = 62.dp
private val PILL_WIDTH = 60.dp
private val PILL_HEIGHT = 30.dp
private val PILL_TOP = 6.dp

@Composable
private fun MacsTab(
    macs: List<MacService>,
    lastId: String?,
    isPaired: (MacService) -> Boolean,
    note: String?,
    onWifi: Boolean,
    onPick: (MacService) -> Unit,
    onReplaySetup: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.padding(start = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BrandMark(36.dp)
            Wordmark(Modifier.padding(start = 10.dp))
        }
        if (note != null) NoteCard(note)
        when {
            macs.isEmpty() && !onWifi -> Offline()
            macs.isEmpty() -> Searching(onReplaySetup)
            else -> MacList(macs, lastId, isPaired, onPick)
        }
    }
}

@Composable
private fun NoteCard(note: String) {
    Row(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_alert), contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(20.dp))
        Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(start = 12.dp))
    }
}

/** The first Mac (last used when it is around) as a big card, the rest as a list. */
@Composable
private fun MacList(
    macs: List<MacService>,
    lastId: String?,
    isPaired: (MacService) -> Boolean,
    onPick: (MacService) -> Unit,
) {
    val hero = macs.first()
    val others = macs.drop(1)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        HeroMac(hero, isLast = hero.id == lastId, paired = isPaired(hero)) { onPick(hero) }
        if (others.isNotEmpty()) {
            SectionTitle("Other Macs nearby")
            Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
                others.forEachIndexed { i, mac ->
                    val paired = isPaired(mac)
                    GroupRow(i, others.size, onClick = { onPick(mac) }, onClickLabel = if (paired) "Connect" else "Pair") {
                        IconBadge(
                            R.drawable.ic_mac,
                            if (paired) MaterialTheme.colorScheme.primaryContainer else Brand.Pink,
                            if (paired) MaterialTheme.colorScheme.onPrimaryContainer else Brand.PinkInk,
                        )
                        RowText(mac.serviceName, if (paired) "Paired" else "New, needs pairing")
                        if (paired) {
                            Icon(
                                painterResource(R.drawable.ic_chevron),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                "Pair",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.surface,
                                modifier =
                                    Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.onSurface)
                                        .padding(horizontal = 18.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HeroMac(
    mac: MacService,
    isLast: Boolean,
    paired: Boolean,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(40.dp)).background(MaterialTheme.colorScheme.primary).padding(24.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconBadge(R.drawable.ic_mac, Color.White, MaterialTheme.colorScheme.primary, size = 88.dp, shape = Cookie8, iconSize = 36.dp)
            Row(
                Modifier.clip(CircleShape).background(Brand.VioletDeep).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Brand.Lime))
                Text("Online", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(start = 6.dp))
            }
        }
        Text(
            when {
                isLast -> "Last used"
                paired -> "Paired"
                else -> "New Mac"
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = Brand.VioletMist,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            mac.serviceName,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
        PrimaryButton(
            if (paired) "Start trackpad" else "Pair and start",
            onClick,
            Modifier.fillMaxWidth().padding(top = 22.dp),
            container = Brand.Lime,
            content = Brand.LimeInk,
            trailingIcon = R.drawable.ic_arrow_forward,
        )
    }
}

/** Shared layout of the two empty states: art sized to the screen, a title, a line, then [actions] at the bottom. */
@Composable
private fun EmptyState(
    title: String,
    body: String,
    art: @Composable (size: Dp) -> Unit,
    actions: @Composable () -> Unit,
) = FitPage(bottom = {
    actions()
    Spacer(Modifier.height(16.dp))
}) { available ->
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height((available * 0.04f).coerceAtLeast(12.dp)))
        art((available * 0.28f).coerceIn(112.dp, 200.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp, start = 20.dp, end = 20.dp),
        )
    }
}

/** No Mac found yet. */
@Composable
private fun Searching(onReplaySetup: () -> Unit) {
    EmptyState(
        "Looking for your Mac",
        "It will show up here by itself. This usually takes a few seconds.",
        art = { size ->
            SpinningCookie(size, MaterialTheme.colorScheme.primaryContainer) {
                IconBadge(R.drawable.ic_search, MaterialTheme.colorScheme.primary, Color.White, size = size * 0.44f, shape = CircleShape)
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            GroupRow(0, 2) {
                IconBadge(R.drawable.ic_mac, Brand.Lime, Brand.LimeInk, size = 40.dp, shape = CircleShape)
                Text("Is MagicPad open on your Mac?", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            GroupRow(1, 2) {
                IconBadge(R.drawable.ic_wifi, Brand.Pink, Brand.PinkInk, size = 40.dp, shape = CircleShape)
                Text("Are both on the same Wi-Fi?", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        TonalButton("Show setup steps again", onReplaySetup, Modifier.fillMaxWidth().padding(top = 12.dp))
    }
}

/** Searching can't work off Wi-Fi: say so and offer the way to fix it. */
@Composable
private fun Offline() {
    val context = LocalContext.current
    EmptyState(
        "You're not on Wi-Fi",
        "MagicPad finds your Mac over Wi-Fi. Join the same network as your Mac and it will show up here.",
        art = { size -> IconBadge(R.drawable.ic_wifi_off, Brand.Pink, Brand.PinkInk, size = size, shape = Clover, iconSize = size * 0.32f) },
    ) {
        PrimaryButton("Open Wi-Fi settings", { openWifiSettings(context) }, Modifier.fillMaxWidth())
    }
}

private fun openWifiSettings(context: Context) {
    val panel =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_WIFI else Settings.ACTION_WIFI_SETTINGS
    try {
        context.startActivity(Intent(panel))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }
}
