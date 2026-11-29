package app.magicpad

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.magicpad.ui.Brand
import app.magicpad.ui.BrandMark
import app.magicpad.ui.GroupGap
import app.magicpad.ui.PrimaryButton
import app.magicpad.ui.SearchPulse
import app.magicpad.ui.SectionLabel
import app.magicpad.ui.Wordmark
import app.magicpad.ui.groupShape

@Composable
fun HomeScreen(
    macs: List<MacService>,
    lastId: String?,
    isPaired: (MacService) -> Boolean,
    note: String?,
    onWifi: Boolean,
    onPick: (MacService) -> Unit,
    onSettings: () -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        BrandBar(onSettings)
        if (note != null) NoteCard(note)
        when {
            macs.isEmpty() && !onWifi -> NoWifi()
            macs.isEmpty() -> Searching()
            else -> MacList(AutoConnectRule.lastUsedFirst(macs, lastId), lastId, isPaired, onPick)
        }
    }
}

/** The logo and wordmark, with Settings on the right. */
@Composable
private fun BrandBar(onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        BrandMark(36.dp)
        Wordmark(Modifier.weight(1f).padding(start = 10.dp))
        FilledTonalIconButton(
            onClick = onSettings,
            colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings", modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun Title(
    text: String,
    sub: String,
) {
    Text(text, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 4.dp, top = 28.dp))
    Text(
        sub,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 24.dp),
    )
}

@Composable
private fun NoteCard(note: String) {
    Row(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(20.dp),
        )
        Text(
            note,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun MacList(
    macs: List<MacService>,
    lastId: String?,
    isPaired: (MacService) -> Boolean,
    onPick: (MacService) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Title("Your Macs", "Tap one to use your phone as its trackpad.")
        Text(
            "NEARBY",
            style = SectionLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, bottom = 10.dp),
        )
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            itemsIndexed(macs, key = { _, mac -> mac.serviceName }) { i, mac ->
                MacRow(mac, isLast = mac.id == lastId, paired = isPaired(mac), index = i, count = macs.size) { onPick(mac) }
            }
        }
        Text(
            "Not seeing your Mac? Open MagicPad on it and join the same Wi-Fi.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        )
    }
}

/** One Mac nearby, as a row of the grouped list. */
@Composable
private fun MacRow(
    mac: MacService,
    isLast: Boolean,
    paired: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(groupShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = if (paired) "Connect" else "Pair", onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (isLast) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_mac),
                contentDescription = null,
                tint = if (isLast) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(
                mac.serviceName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                if (paired) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Brand.Online))
                    Spacer(Modifier.size(6.dp))
                }
                Text(
                    when {
                        isLast -> "Last used"
                        paired -> "Paired"
                        else -> "New, needs pairing"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/** Searching can't work off Wi-Fi: say so and offer the way to fix it. */
@Composable
private fun NoWifi() {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        Title("You're offline", "MagicPad finds your Mac over Wi-Fi.")
        Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_wifi_off),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                "Join the same Wi-Fi as your Mac and it will show up here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            )
        }
        PrimaryButton("Open Wi-Fi settings", { openWifiSettings(context) }, Modifier.fillMaxWidth().padding(bottom = 16.dp))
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

/** No Mac found yet: the radar, then the three setup steps. */
@Composable
private fun Searching() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Title("Looking for Macs", "Make sure MagicPad is running on your Mac.")
        SearchPulse(Modifier.fillMaxWidth().height(180.dp)) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_mac),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        SetupSteps()
    }
}

@Composable
private fun SetupSteps() {
    val uri = LocalUriHandler.current
    Text(
        "FIRST TIME?",
        style = SectionLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, bottom = 10.dp),
    )
    val steps =
        listOf(
            "Get the Mac app and open it. It lives in the menu bar.",
            "Put your phone and Mac on the same Wi-Fi.",
            "Tap your Mac here and check the code matches.",
        )
    Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
        steps.forEachIndexed { i, text -> Step(i + 1, text, groupShape(i, steps.size)) }
    }
    TextButton(onClick = { uri.openUri(RELEASES_URL) }, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)) {
        Text("Get the Mac app", fontWeight = FontWeight.SemiBold)
        Icon(painterResource(R.drawable.ic_external), contentDescription = null, modifier = Modifier.padding(start = 6.dp).size(16.dp))
    }
}

@Composable
private fun Step(
    n: Int,
    text: String,
    shape: Shape,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text("$n", color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelLarge)
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 14.dp))
    }
}

private const val RELEASES_URL = "https://github.com/Ayush-e4/magicpad/releases/latest"
