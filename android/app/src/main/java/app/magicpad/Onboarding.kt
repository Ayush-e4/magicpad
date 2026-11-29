package app.magicpad

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.magicpad.ui.Brand
import app.magicpad.ui.BrandMark
import app.magicpad.ui.Cookie12
import app.magicpad.ui.GroupGap
import app.magicpad.ui.GroupRow
import app.magicpad.ui.PrimaryButton
import app.magicpad.ui.RoundIconButton
import app.magicpad.ui.RowText
import app.magicpad.ui.TonalButton

/** The three first-run steps: welcome, get the Mac app, join the same Wi-Fi. [onDone] ends them. */
@Composable
fun Onboarding(
    onWifi: Boolean,
    macFound: Boolean,
    onDone: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = step > 0) { step-- }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 24.dp).padding(top = 12.dp, bottom = 20.dp)) {
        when (step) {
            0 -> Welcome { step = 1 }
            1 -> GetMacApp(onBack = { step = 0 }, onNext = { step = 2 })
            else -> SameWifi(onWifi, macFound, onBack = { step = 1 }, onDone = onDone)
        }
    }
}

@Composable
private fun ColumnScope.Welcome(onNext: () -> Unit) {
    WelcomeArt(Modifier.fillMaxWidth().height(320.dp).padding(top = 16.dp))
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
        Text("Your phone is now a trackpad", style = MaterialTheme.typography.displaySmall)
        Text(
            "Swipe, scroll and pinch on your phone to control your Mac over Wi-Fi.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepDots(0, Modifier.weight(1f))
        PrimaryButton("Get started", onNext, trailingIcon = R.drawable.ic_arrow_forward)
    }
}

/** A scalloped shape, a tilted pad with a swipe across it, and the logo. */
@Composable
private fun WelcomeArt(modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.size(290.dp).clip(Cookie12).background(Brand.VioletSoft))
        Box(Modifier.align(Alignment.TopStart).offset(x = 4.dp, y = 30.dp).size(80.dp).clip(CircleShape).background(Brand.Lime))
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-4).dp, y = (-24).dp)
                .rotate(-14f)
                .size(width = 104.dp, height = 56.dp)
                .clip(CircleShape)
                .background(Brand.Pink),
        )
        Canvas(Modifier.rotate(-6f).size(width = 188.dp, height = 128.dp).clip(RoundedCornerShape(28.dp)).background(Brand.PadBlack)) {
            val w = size.width
            val h = size.height
            val swipe =
                Path().apply {
                    moveTo(w * 0.17f, h * 0.73f)
                    cubicTo(w * 0.33f, h * 0.73f, w * 0.38f, h * 0.34f, w * 0.68f, h * 0.31f)
                }
            drawPath(swipe, Brand.Lime, style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(w * 0.72f, h * 0.31f))
        }
        Box(Modifier.align(Alignment.TopEnd).offset(x = (-26).dp, y = 20.dp).rotate(10f)) { BrandMark(64.dp) }
    }
}

@Composable
private fun ColumnScope.GetMacApp(
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val context = LocalContext.current
    RoundIconButton(R.drawable.ic_back, "Back", onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text("First, get the Mac app", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 24.dp))
        Text(
            "MagicPad needs a small free helper on your Mac to move the pointer.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
        )
        MenuBarArt()
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            GroupRow(0, 2) {
                StepNumber(1)
                Text("On your Mac, download MagicPad from $REPO_SHORT", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            GroupRow(1, 2) {
                StepNumber(2)
                Text("Open it and allow Accessibility when your Mac asks", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    PrimaryButton("It's running on my Mac", onNext, Modifier.fillMaxWidth())
    TonalButton(
        "Send the link to my Mac",
        { shareMacAppLink(context) },
        Modifier.fillMaxWidth().padding(top = 10.dp),
        leadingIcon = R.drawable.ic_share,
    )
    StepDots(1, Modifier.fillMaxWidth().padding(top = 18.dp), centered = true)
}

/** A picture of the Mac's menu bar with MagicPad's icon ringed. */
@Composable
private fun MenuBarArt() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Brand.VioletSoft).padding(20.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)) {
            Row(
                Modifier.fillMaxWidth().height(32.dp).background(Brand.PadBlack).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            ) {
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(Brand.Lime), contentAlignment = Alignment.Center) {
                    BrandMark(20.dp)
                }
                repeat(2) { Box(Modifier.size(width = 14.dp, height = 8.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF8E869E))) }
            }
            Box(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 14.dp), contentAlignment = Alignment.CenterEnd) {
                Text(
                    "It lives up here, in the menu bar",
                    style = MaterialTheme.typography.labelMedium,
                    color = Brand.LimeInk,
                    modifier = Modifier.clip(CircleShape).background(Brand.Lime).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SameWifi(
    onWifi: Boolean,
    macFound: Boolean,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    RoundIconButton(R.drawable.ic_back, "Back", onBack)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Text("Put both on the same Wi-Fi", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 24.dp))
        Text(
            "Your phone finds your Mac over your home or office network. Nothing leaves it.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 24.dp),
        )
        WifiArt()
        Spacer(Modifier.height(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            GroupRow(0, 2) {
                StatusDot(done = onWifi)
                RowText("This phone", if (onWifi) "Connected to Wi-Fi" else "Not on Wi-Fi yet")
            }
            GroupRow(1, 2) {
                StatusDot(done = macFound)
                RowText("Your Mac", if (macFound) "Found on this network" else "Join the same network on it")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    PrimaryButton(if (macFound) "Show my Mac" else "Find my Mac", onDone, Modifier.fillMaxWidth())
    StepDots(2, Modifier.fillMaxWidth().padding(top = 18.dp), centered = true)
}

/** A phone and a Mac joined by a Wi-Fi sign. */
@Composable
private fun WifiArt() {
    Row(
        Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(32.dp)).background(Brand.Lime),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
    ) {
        Box(Modifier.size(width = 58.dp, height = 104.dp).clip(RoundedCornerShape(16.dp)).background(Brand.LimeInk).padding(5.dp)) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp)).background(MaterialTheme.colorScheme.background))
        }
        Icon(painterResource(R.drawable.ic_wifi), contentDescription = null, tint = Brand.LimeInk, modifier = Modifier.size(44.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(width = 124.dp, height = 82.dp).clip(RoundedCornerShape(14.dp)).background(Brand.LimeInk).padding(5.dp)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.background))
            }
            Box(Modifier.size(14.dp).background(Brand.LimeInk))
            Box(Modifier.size(width = 60.dp, height = 6.dp).clip(CircleShape).background(Brand.LimeInk))
        }
    }
}

@Composable
private fun StepNumber(n: Int) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
        Text("$n", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

/** A green tick when [done], a spinner while still waiting. */
@Composable
private fun StatusDot(done: Boolean) {
    if (done) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Brand.Good), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = Brand.GoodInk, modifier = Modifier.size(18.dp))
        }
    } else {
        CircularProgressIndicator(Modifier.size(36.dp), strokeWidth = 4.dp, trackColor = MaterialTheme.colorScheme.outline)
    }
}

/** Three dots; the current step is a longer pill. */
@Composable
private fun StepDots(
    current: Int,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
) {
    Row(
        modifier.semantics { contentDescription = "Step ${current + 1} of 3" },
        horizontalArrangement = Arrangement.spacedBy(6.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
    ) {
        repeat(3) { i ->
            Box(
                Modifier
                    .height(8.dp)
                    .width(if (i == current) 28.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
            )
        }
    }
}

private fun shareMacAppLink(context: Context) {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Get MagicPad for your Mac: $RELEASES_URL")
    context.startActivity(Intent.createChooser(send, "Send the link to your Mac"))
}

const val REPO_URL = "https://github.com/Ayush-e4/magicpad"
const val RELEASES_URL = "$REPO_URL/releases/latest"
private const val REPO_SHORT = "github.com/Ayush-e4/magicpad"
