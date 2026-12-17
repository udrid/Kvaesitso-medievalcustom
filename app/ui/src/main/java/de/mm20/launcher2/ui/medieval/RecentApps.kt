package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Most apps the landscape panel can show in its one row. */
internal const val RecentShown = 5

/** Height of the panel in landscape stage units (the column is 232 wide). */
internal const val RecentPanelHeight = 62f

/** Screenshot tests put fake (package, name) pairs here (the test phone has no such apps). */
internal var RecentForTests: (() -> List<Pair<String, String>>)? = null

private fun recentLabel(context: Context, packageName: String): String? = try {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
} catch (e: Exception) {
    Log.e("medieval", "No label for $packageName", e)
    null
}

/** T23: landscape Home, under the pennants: the apps opened most recently from this launcher, newest first. */
@Composable
internal fun RecentApps() {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val apps = remember(tick) {
        RecentForTests?.invoke()
            ?: UsageCounter.recent(context, 8)
                .filter { !it.isClaude() && context.packageManager.getLaunchIntentForPackage(it) != null }
                .map { it to (recentLabel(context, it) ?: "?") }
    }.take(RecentShown)
    Panel(top = 0f, height = RecentPanelHeight, ribbon = "Recently used") {
        if (apps.isEmpty()) {
            MText(
                "Open an app and it will appear here", 12f, Medieval.TextDim,
                Modifier.fillMaxWidth().padding(top = 24.dp, start = 12.dp, end = 12.dp),
                italic = true, align = TextAlign.Center,
            )
        } else {
            Row(Modifier.fillMaxWidth().padding(top = 11.dp, start = 8.dp, end = 8.dp)) {
                apps.forEach { (pkg, label) -> RecentCell(pkg, label, Modifier.weight(1f)) }
                repeat(RecentShown - apps.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentCell(pkg: String, label: String, modifier: Modifier) {
    val context = LocalContext.current
    val tap = rememberTapReaction()
    Column(
        modifier
            .tapReaction(tap)
            .combinedClickable(
                interactionSource = tap.source,
                indication = null,
                onClick = {
                    tap.open {
                        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                        if (intent != null) launchSafely(context, intent, label)
                        else Log.e("medieval", "No launch intent for $pkg")
                    }
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        Box(Modifier.size(30.dp), contentAlignment = Alignment.Center) {
            ForgedShield(width = 27f)
            Box(Modifier.graphicsLayer { scaleX = 0.56f; scaleY = 0.56f }) { ShieldEmblem(pkg, label) }
        }
        MText(
            label, 9.5f, Book.Ink, Modifier.fillMaxWidth().padding(horizontal = 1.dp), align = TextAlign.Center,
        )
    }
}
