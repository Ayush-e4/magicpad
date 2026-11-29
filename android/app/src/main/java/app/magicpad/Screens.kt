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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.magicpad.ui.Brand
import app.magicpad.ui.BrandMark
import app.magicpad.ui.Clover
import app.magicpad.ui.DisplayFont
import app.magicpad.ui.GroupGap
import app.magicpad.ui.GroupRow
import app.magicpad.ui.IconBadge
import app.magicpad.ui.PrimaryButton
import app.magicpad.ui.RoundIconButton
import app.magicpad.ui.SpinningCookie
import app.magicpad.ui.TonalButton

/** A full violet screen with a turning lime shape while the connection is made. */
@Composable
fun ConnectingScreen(
    macName: String,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary).safeDrawingPadding().padding(horizontal = 24.dp).padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            SpinningCookie(240.dp, Brand.Lime, periodMs = 6000) {
                Icon(painterResource(R.drawable.ic_mac), contentDescription = null, tint = Brand.LimeInk, modifier = Modifier.size(72.dp))
            }
            Text(
                "Connecting to",
                style = MaterialTheme.typography.titleMedium,
                color = Brand.VioletMist,
                modifier = Modifier.padding(top = 36.dp),
            )
            Text(
                macName,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                "Turn your phone sideways. The trackpad opens in landscape.",
                style = MaterialTheme.typography.bodyMedium,
                color = Brand.VioletMist,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp).widthIn(max = 280.dp),
            )
        }
        PrimaryButton("Cancel", onCancel, Modifier.fillMaxWidth(), container = Brand.VioletDeep, content = Color.White)
    }
}

@Composable
fun PairingScreen(
    macName: String,
    code: String,
    onCancel: () -> Unit,
) {
    val phone = rememberPhoneName()
    Page(
        bottom = {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 3.dp, trackColor = MaterialTheme.colorScheme.outline)
                Text(
                    "Waiting for your Mac",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            TonalButton("The code is different", onCancel, Modifier.fillMaxWidth())
        },
    ) {
        RoundIconButton(R.drawable.ic_close, "Cancel pairing", onCancel)
        Text(
            "Pairing with $macName",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 24.dp),
        )
        Text("Does your Mac show this code?", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 6.dp))
        CodeBlocks(code, Modifier.padding(top = 28.dp))
        Column(
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(20.dp),
        ) {
            Text(
                "If it matches, click Allow on your Mac",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MacDialogPicture(phone, code, Modifier.padding(top = 14.dp))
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

/** The six digits as two big lime blocks of three. */
@Composable
private fun CodeBlocks(
    code: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Pairing code ${code.toList().joinToString(" ")}" },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (half in code.chunked(3)) {
            Box(
                Modifier.weight(1f).height(112.dp).clip(RoundedCornerShape(36.dp)).background(Brand.Lime),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    half,
                    fontFamily = DisplayFont,
                    fontSize = 56.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.04.em,
                    color = Brand.LimeInk,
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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BrandMark(40.dp)
        Text(
            "Allow “$phone” to control this Mac?",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
        Text(
            "Code ${code.take(3)} ${code.drop(3)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Deny",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 20.dp, vertical = 7.dp),
            )
            Text(
                "Allow",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier =
                    Modifier
                        .border(3.dp, Brand.Lime, RoundedCornerShape(13.dp))
                        .padding(5.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 20.dp, vertical = 7.dp),
            )
        }
    }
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
            PrimaryButton("Try again", onRetry, Modifier.fillMaxWidth())
            TonalButton("Back to my Macs", onBack, Modifier.fillMaxWidth().padding(top = 10.dp))
        } else {
            PrimaryButton("Back to my Macs", onBack, Modifier.fillMaxWidth())
        }
    },
) {
    IconBadge(R.drawable.ic_alert, Brand.Pink, Brand.PinkInk, Modifier.padding(top = 16.dp), size = 120.dp, shape = Clover, iconSize = 44.dp)
    Text(problem.title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 24.dp))
    val checks = remember(problem) { splitChecks(problem.help) }
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(GroupGap)) {
        checks.forEachIndexed { i, text ->
            GroupRow(i, checks.size) {
                IconBadge(
                    R.drawable.ic_check,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    size = 40.dp,
                    shape = CircleShape,
                )
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The help text as one row per sentence. */
private fun splitChecks(help: String): List<String> =
    help.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }

/** A screen with scrolling content and actions pinned to the bottom. */
@Composable
private fun Page(
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 20.dp)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), content = content)
        Spacer(Modifier.height(12.dp))
        bottom()
    }
}
