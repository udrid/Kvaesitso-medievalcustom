package de.mm20.launcher2.ui.medieval

import android.app.PendingIntent
import android.content.Context
import android.text.format.DateFormat
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.notifications.Notification
import de.mm20.launcher2.oraclebridge.ScrollStore
import de.mm20.launcher2.permissions.PermissionGroup
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * The notifications that count as dispatches: dismissable ones with some text, no group
 * summaries (their children are listed instead). Newest first.
 */
internal fun List<Notification>.asDispatches(): List<Notification> =
    filter { it.isClearable && !it.isGroupSummary && (it.dispatchTitle() != null || it.dispatchText() != null) }
        .sortedByDescending { it.postTime }

// Not Notification.title/text: those use Bundle.getString and return null for styled text.
private fun Notification.dispatchTitle(): String? =
    extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() }

private fun Notification.dispatchText(): String? =
    extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }

private fun timeLabel(context: Context, postTime: Long): String {
    val zoned = Instant.ofEpochMilli(postTime).atZone(ZoneId.systemDefault())
    if (zoned.toLocalDate() != LocalDate.now()) {
        return zoned.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
    val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm a"
    return zoned.format(DateTimeFormatter.ofPattern(pattern))
}

private fun appIcon(context: Context, packageName: String): ImageBitmap? = try {
    drawableToBitmap(context.packageManager.getApplicationIcon(packageName), 48).asImageBitmap()
} catch (e: Exception) {
    Log.e("medieval", "No icon for $packageName", e)
    null
}

private val GlowGold get() = Medieval.Glow

/** Swipe distance (stage px) after which a dispatch is dismissed. */
private const val DismissDistance = 90f

/** Opens what the notification opens; falls back to the app itself. Never logs notification text. */
internal fun openDispatch(context: Context, n: Notification) {
    val intent = n.contentIntent
    if (intent != null) {
        try {
            intent.send()
            return
        } catch (e: PendingIntent.CanceledException) {
            Log.e("medieval", "Dispatch intent of ${n.packageName} was cancelled", e)
        }
    }
    val launch = context.packageManager.getLaunchIntentForPackage(n.packageName)
    if (launch != null) launchSafely(context, launch, n.packageName)
}

@Composable
private fun DispatchRow(n: Notification, first: Boolean, onOpen: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val icon = remember(n.packageName) { appIcon(context, n.packageName) }
    val title = n.dispatchTitle()
    val text = n.dispatchText()
    val line = listOfNotNull(title, text).joinToString(" · ")
    var drag by remember(n.key) { mutableFloatStateOf(0f) }

    Row(
        Modifier
            .width((LocalColumnWidth.current - if (LocalLandscape.current) 24f else 64f).dp)
            .graphicsLayer {
                translationX = drag
                alpha = 1f - (abs(drag) / (3f * DismissDistance)).coerceIn(0f, 0.6f)
            }
            .pointerInput(n.key) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(drag) > DismissDistance) onDismiss() else drag = 0f
                    },
                    onDragCancel = { drag = 0f },
                    onHorizontalDrag = { _, delta -> drag += delta },
                )
            }
            .clickable(onClick = onOpen),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Image(icon, null, Modifier.size(14.dp))
        } else {
            Box(Modifier.size(14.dp))
        }
        MText(
            line, 13f, if (first) Medieval.TextSoft else Medieval.TextDim,
            Modifier.weight(1f),
        )
        MText(timeLabel(context, n.postTime), 11f, Medieval.TextFaint, italic = true)
    }
}

/** Title and text in one line; never logged. */
internal fun Notification.dispatchLine(): String = listOfNotNull(dispatchTitle(), dispatchText()).joinToString(": ")

/** The app's name in one short word for the gold column ("Google Play Store" is cut with an ellipsis). */
internal fun senderName(context: Context, packageName: String): String = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
} catch (e: Exception) {
    Log.e("medieval", "No name for $packageName", e)
    packageName.substringAfterLast('.')
}

/** Dispatches on the inlaid page (T26): two lines, sender in gold, no app icons. */
@Composable
private fun BookDispatches(
    dispatches: List<Notification>,
    scroll: List<de.mm20.launcher2.oraclebridge.ScrollEntry>,
    hasAccess: Boolean?,
    glow: androidx.compose.runtime.State<Float>,
    vm: MedievalHomeVM,
) {
    val context = LocalContext.current
    // T9: a new dispatch warms the lower half of the page once
    Box(Modifier.at(21f, 634f).size(348.dp, 97.dp).drawBehind {
        val k = bump(glow.value, 0f, 1f)
        if (k > 0f) drawRect(GlowGold.copy(alpha = 0.16f * k))
    })
    BookHeading("Dispatches", Modifier.at(36f, 639f))
    val rows = 2 - (if (scroll.isEmpty()) 0 else 1)
    val more = if (hasAccess == false) 0 else (dispatches.size - rows).coerceAtLeast(0)
    if (more > 0) {
        MText("$more more", 15f, Book.Sub, Modifier.at(254f, 644f).width(100.dp), italic = true, align = androidx.compose.ui.text.style.TextAlign.End)
    }
    Column(Modifier.at(36f, 668f).width(318.dp)) {
        scroll.lastOrNull()?.let { OracleScrollRow(it, scroll) }
        when {
            hasAccess == false -> MText(
                "Tap to show your notifications", 18f, Book.Ink,
                Modifier.clickable {
                    (context as? AppCompatActivity)?.let {
                        vm.permissionsManager.requestPermission(it, PermissionGroup.Notifications)
                    }
                },
                lineHeight = 29f,
            )
            dispatches.isEmpty() && scroll.isEmpty() -> MText("All quiet", 18f, Book.Sub, lineHeight = 29f)
            else -> dispatches.take(rows).forEach { n ->
                val name = remember(n.packageName) { senderName(context, n.packageName) }
                val line = listOfNotNull(n.dispatchTitle(), n.dispatchText()).joinToString(": ")
                BookDispatchRow(
                    n.key, name, line, timeLabel(context, n.postTime),
                    onOpen = { openDispatch(context, n) }, onDismiss = { vm.dismissNotification(n) },
                )
            }
        }
    }
}

/** One dispatch line: tap opens it, a swipe to either side dismisses it. */
@Composable
internal fun BookDispatchRow(key: Any, name: String, line: String, time: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    var drag by remember(key) { mutableFloatStateOf(0f) }
    val dismiss by androidx.compose.runtime.rememberUpdatedState(onDismiss)
    Row(
        Modifier
            .size(318.dp, 29.dp)
            .graphicsLayer {
                translationX = drag
                alpha = 1f - (abs(drag) / (3f * DismissDistance)).coerceIn(0f, 0.6f)
            }
            .pointerInput(key) {
                detectHorizontalDragGestures(
                    onDragEnd = { if (abs(drag) > DismissDistance) dismiss() else drag = 0f },
                    onDragCancel = { drag = 0f },
                    onHorizontalDrag = { _, delta -> drag += delta },
                )
            }
            .clickable(onClick = onOpen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MText(name, 18f, Book.Gold, Modifier.width(90.dp).padding(end = 6.dp))
        MText(line, 18f, Book.Ink, Modifier.weight(1f))
        MText(time, 15f, Book.Sub, Modifier.padding(start = 8.dp))
    }
}

/** Dispatches: the phone's active notifications, newest first. */
@Composable
internal fun Dispatches(vm: MedievalHomeVM) {
    val context = LocalContext.current
    val hasAccess by vm.hasNotificationAccess.collectAsState()
    val all by vm.notifications.collectAsState()
    val dispatches = remember(all) { all.asDispatches() }
    remember { ScrollStore.load(context) }
    val scroll by ScrollStore.entries.collectAsState()
    // T9: a new dispatch makes the panel glow once (1.8 s), only while Home is on screen
    val glow = rememberOneShot(
        rememberRises(dispatches.maxOfOrNull { it.postTime } ?: 0L), 1_800L, LocalMotion.current.ambient,
    )

    if (!LocalLandscape.current) {
        BookDispatches(dispatches, scroll, hasAccess, glow, vm)
        return
    }

    Panel(top = 454f, height = if (LocalLandscape.current) 143f else 90f + BodyLift / BodyScaleF, ribbon = "Dispatches") {
        Box(Modifier.matchParentSize().drawBehind {
            val k = bump(glow.value, 0f, 1f)
            if (k <= 0f) return@drawBehind
            // a soft gold halo just outside the frame, made of fading rings
            val step = 1.5.dp.toPx()
            for (i in 1..8) {
                val o = step * i
                drawRect(
                    GlowGold.copy(alpha = 0.45f * k * (1f - i / 9f) / 3f),
                    topLeft = Offset(-o, -o),
                    size = Size(size.width + 2 * o, size.height + 2 * o),
                    style = Stroke(step),
                )
            }
        })
        if (hasAccess != false && dispatches.isNotEmpty()) {
            Cap(
                "${dispatches.size} unheeded", Modifier.align(Alignment.TopEnd).padding(end = if (LocalLandscape.current) 12.dp else 16.dp, top = 8.dp),
                size = 8.5f, color = Medieval.RubricSoft, spacingEm = 0.18f,
            )
        }
        Column(
            Modifier.at(if (LocalLandscape.current) 12f else 16f, 27f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // T25: Claude's newest Scroll message is always the first line
            scroll.lastOrNull()?.let { OracleScrollRow(it, scroll) }
            when {
                hasAccess == false -> MText(
                    "Tap to grant notification access", 13f, Medieval.TextSoft,
                    Modifier.clickable {
                        (context as? AppCompatActivity)?.let {
                            vm.permissionsManager.requestPermission(it, PermissionGroup.Notifications)
                        }
                    },
                )

                dispatches.isEmpty() && scroll.isEmpty() -> MText("No dispatches", 13f, Medieval.TextDim)
                dispatches.isEmpty() -> {}
                else -> {
                    val rows = (if (LocalLandscape.current) 5 else 3) - (if (scroll.isEmpty()) 0 else 1)
                    dispatches.take(rows).forEachIndexed { i, n ->
                        DispatchRow(
                            n, first = i == 0 && scroll.isEmpty(),
                            onOpen = { openDispatch(context, n) },
                            onDismiss = { vm.dismissNotification(n) },
                        )
                    }
                }
            }
        }
    }
}
