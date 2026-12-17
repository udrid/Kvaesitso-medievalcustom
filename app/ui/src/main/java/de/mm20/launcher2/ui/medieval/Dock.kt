package de.mm20.launcher2.ui.medieval

import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private const val WaxPath =
    "M27 2c5 0 7 3 11 4s8 4 9 9 4 6 4 12-3 8-4 12-5 8-10 9-8 3-14 3-9-3-12-8-5-8-5-13 2-8 4-12 5-9 10-10 6-6 10-6z"

@Composable
private fun RowScope.WaxSeal(index: Int, icon: List<String>, name: String, label: String, intent: () -> Intent) {
    val context = LocalContext.current
    val tap = rememberTapReaction()
    val welcome = LocalWelcome.current
    val density = LocalDensity.current.density
    val wax = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(WaxPath).toPath() }
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            Modifier
                .size(54.dp)
                // T9: the seal presses in like a stamp
                .tapReaction(tap, press = true)
                .clickable(interactionSource = tap.source, indication = null) { tap.open { launchSafely(context, intent(), name) } },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(54.dp)) {
                val k = size.width / 54f
                val wax = androidx.compose.ui.graphics.vector.PathParser().parsePathString(WaxPath).toPath()
                val m = androidx.compose.ui.graphics.Matrix()
                m.scale(k, k)
                wax.transform(m)
                drawPath(wax, Medieval.Wax)
                drawCircle(Medieval.WaxEdge, radius = 19f * k, center = center, style = Stroke(2f * k))
                drawCircle(
                    Color(0x2EFFBE96), radius = 19f * k, center = Offset(center.x - 0.6f * k, center.y - 0.6f * k),
                    style = Stroke(1f * k),
                )
            }
            SvgIcon(icon, 24f, Medieval.GoldLight)
            // S7: the two halves of the seal cover the emblem until the welcome breaks them
            Canvas(Modifier.size(54.dp)) { welcomeSealHalves(index, welcome.ms, wax) }
        }
        MText(
            label, 8.5f, Medieval.Cap, font = Medieval.Cinzel, bold = true, spacingEm = 0.2f,
            modifier = Modifier.graphicsLayer {
                if (welcome.playing) {
                    alpha = welcome.alpha(Rise.Dock)
                    translationY = welcome.lift(Rise.Dock) * density
                }
            },
        )
    }
}

/** A pressed wax seal on the book cover (T26), with its name under it. */
@Composable
private fun BookSeal(index: Int, icon: List<String>, name: String, label: String, intent: () -> Intent) {
    val context = LocalContext.current
    val tap = rememberTapReaction()
    val welcome = LocalWelcome.current
    val density = LocalDensity.current.density
    val wax = remember { androidx.compose.ui.graphics.vector.PathParser().parsePathString(WaxPath).toPath() }
    val x = 27f + index * 90f
    Box(
        Modifier
            .at(x, 736f)
            .size(66.dp)
            .tapReaction(tap, press = true)
            .clickable(interactionSource = tap.source, indication = null) { tap.open { launchSafely(context, intent(), name) } },
        contentAlignment = Alignment.Center,
    ) {
        WaxPicture(index)
        SvgIcon(icon, 25f, Book.Ink, strokeWidth = 1.7f)
        Canvas(Modifier.size(58.dp)) { welcomeSealHalves(index, welcome.ms, wax) }
    }
    MText(
        label, 15.5f, Book.Ink,
        Modifier.at(x - 8f, 800f).width(82.dp).graphicsLayer {
            if (welcome.playing) {
                alpha = welcome.alpha(Rise.Dock)
                translationY = welcome.lift(Rise.Dock) * density
            }
        },
        align = androidx.compose.ui.text.style.TextAlign.Center, shadow = BookShadow,
    )
}

/** Divider ornament and four oxblood wax seals: Herald, Portrait, Road, Smithy. */
@Composable
internal fun Dock() {
    if (!LocalLandscape.current) {
        BookSeal(0, MedievalIcons.Phone, "Phone", "Herald") { Intent(Intent.ACTION_DIAL) }
        BookSeal(1, MedievalIcons.Camera, "Camera", "Portrait") { Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }
        BookSeal(2, MedievalIcons.Compass, "Browser", "Road") {
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
        }
        BookSeal(3, MedievalIcons.Anvil, "Settings", "Smithy") { Intent(Settings.ACTION_SETTINGS) }
        return
    }
    val width = LocalColumnWidth.current
    val welcome = LocalWelcome.current
    Canvas(
        Modifier
            .at(0f, 551f + BodyLift / BodyScaleF)
            .size(width.dp, 10.dp)
            .graphicsLayer { if (welcome.playing) alpha = welcome.alpha(Rise.Dock) },
    ) {
        val line = Medieval.GoldLine
        drawLine(line, Offset(0f, 5f * density), Offset((width / 2f - 19f) * density, 5f * density), density)
        drawLine(line, Offset((width / 2f + 19f) * density, 5f * density), Offset(width * density, 5f * density), density)
        val gold = Medieval.GoldDeep
        drawLine(gold, Offset(width / 2f * density, 0f), Offset(width / 2f * density, 10f * density), 1.6f * density)
        drawLine(gold, Offset((width / 2f - 5f) * density, 4f * density), Offset((width / 2f + 5f) * density, 4f * density), 1.6f * density)
    }
    Row(
        Modifier.at(0f, 566f + BodyLift / BodyScaleF).width(width.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        WaxSeal(0, MedievalIcons.Phone, "Phone", "HERALD") { Intent(Intent.ACTION_DIAL) }
        WaxSeal(1, MedievalIcons.Camera, "Camera", "PORTRAIT") { Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }
        WaxSeal(2, MedievalIcons.Compass, "Browser", "ROAD") {
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)
        }
        WaxSeal(3, MedievalIcons.Anvil, "Settings", "SMITHY") { Intent(Settings.ACTION_SETTINGS) }
    }
}
