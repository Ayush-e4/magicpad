package app.magicpad

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.magicpad.ui.BrandMark
import app.magicpad.ui.GroupGap
import app.magicpad.ui.PrimaryButton
import app.magicpad.ui.SecondaryButton
import app.magicpad.ui.SectionLabel
import app.magicpad.ui.groupShape

@Composable
fun ConnectingScreen(
    macName: String,
    onCancel: () -> Unit,
    onSettings: () -> Unit,
) = Page(
    scroll = false,
    bottom = {
        SecondaryButton("Settings", onSettings, Modifier.weight(1f))
        PrimaryButton("Cancel", onCancel, Modifier.weight(1f))
    },
) {
    Spacer(Modifier.weight(1f))
    Box(Modifier.size(132.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.fillMaxSize(),
            strokeWidth = 4.dp,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        BrandMark(64.dp)
    }
    Text(
        "Connecting",
        style = MaterialTheme.typography.headlineLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
    )
    Text(
        "to $macName",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    )
    Spacer(Modifier.weight(1f))
    Text(
        "Keep your Mac awake and on the same Wi-Fi.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    )
}

@Composable
fun PairingScreen(
    macName: String,
    code: String,
    onCancel: () -> Unit,
) {
    val phone = rememberPhoneName()
    Page(bottom = { SecondaryButton("Cancel", onCancel, Modifier.fillMaxWidth()) }) {
        Text("Pair with\n$macName", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 28.dp))
        Text(
            "Check your Mac shows the same code, then click Allow there.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
        )
        CodeDigits(code, Modifier.align(Alignment.CenterHorizontally))
        Text(
            "WHAT YOU'LL SEE ON YOUR MAC",
            style = SectionLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 32.dp, bottom = 10.dp),
        )
        MacDialogPicture(phone, code)
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            Text(
                "Waiting for your Mac…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}

/** This phone's name as the Mac will show it. */
@Composable
private fun rememberPhoneName(): String {
    val context = LocalContext.current
    return remember {
        Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)?.takeIf { it.isNotBlank() } ?: Build.MODEL
    }
}

/** One box per digit, in groups of three. */
@Composable
private fun CodeDigits(
    code: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        code.forEachIndexed { i, digit ->
            if (i > 0 && i % 3 == 0) Spacer(Modifier.width(12.dp))
            Box(
                Modifier
                    .size(width = 46.dp, height = 62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$digit",
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** A small picture of the Mac's pairing dialog, so people know what to look for. */
@Composable
private fun MacDialogPicture(
    phone: String,
    code: String,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandMark(40.dp)
        Text(
            "Allow “$phone” to control this Mac?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            "Code ${code.take(3)} ${code.drop(3)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FakeMacButton("Deny", primary = false)
            FakeMacButton("Allow", primary = true)
        }
    }
}

@Composable
private fun FakeMacButton(
    text: String,
    primary: Boolean,
) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 18.dp, vertical = 6.dp),
    )
}

/** What went wrong, what to check, and the way forward. */
@Composable
fun ErrorScreen(
    problem: Problem,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) = Page(
    bottom = {
        if (problem.canRetry) {
            SecondaryButton("Back to Macs", onBack, Modifier.weight(1f))
            PrimaryButton("Try again", onRetry, Modifier.weight(1f))
        } else {
            PrimaryButton("Back to Macs", onBack, Modifier.weight(1f))
        }
    },
) {
    Box(
        Modifier.padding(top = 40.dp).size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.errorContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(R.drawable.ic_alert),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(28.dp),
        )
    }
    Text(problem.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 24.dp))
    Text(
        "WHAT TO CHECK",
        style = SectionLabel,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, top = 28.dp, bottom = 10.dp),
    )
    val checks = remember(problem) { splitChecks(problem.help) }
    Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
        checks.forEachIndexed { i, text ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(groupShape(i, checks.size))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 14.dp))
            }
        }
    }
}

/** The help text as one row per sentence. */
private fun splitChecks(help: String): List<String> =
    help.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }

/** A screen with scrolling content and a row of buttons pinned to the bottom. */
@Composable
private fun Page(
    scroll: Boolean = true,
    bottom: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
        val body = Modifier.weight(1f).fillMaxWidth()
        Column(if (scroll) body.verticalScroll(rememberScrollState()) else body, content = content)
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp).height(52.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) { bottom() }
    }
}
