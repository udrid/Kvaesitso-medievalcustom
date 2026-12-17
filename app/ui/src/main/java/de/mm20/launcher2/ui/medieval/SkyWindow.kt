package de.mm20.launcher2.ui.medieval

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.weather.Forecast
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * The living weather on Home (T26, owner 2026-12-16: "i also like the animated and interactive weather stuff").
 * The woodcut scene moves with the real sky. A touch sends a gust of wind over it and opens the hours ahead, where
 * the scene turns into the weather of whichever hour is touched. Uses only the forecast the launcher already has.
 */

private const val GustMs = 1_400L

/** The scene in the header, 124 x 50. Nothing without a forecast (the header says why in words). */
@Composable
internal fun SkyWindow(forecast: Forecast?, hourly: List<Forecast>, now: ZonedDateTime, modifier: Modifier = Modifier) {
    if (forecast == null) return
    var open by remember { mutableStateOf(false) }
    var gusts by remember { mutableIntStateOf(0) }
    val gust = rememberOneShot(gusts, GustMs, LocalMotion.current.ambient)
    val tap = rememberTapReaction()
    HomePressed.Listen { open = false }
    Box(
        modifier
            .size(124.dp, 50.4.dp)
            .semantics { contentDescription = "Weather, ${forecast.condition}. Opens the hours ahead" }
            .tapReaction(tap)
            .clickable(interactionSource = tap.source, indication = null) {
                gusts++
                open = true
            },
    ) {
        WeatherScene(forecast, now.toInstant().toEpochMilli(), Modifier.size(124.dp, 50.4.dp).fadedEdges())
        Gust({ gust.value }, Modifier.matchParentSize())
    }
    if (open) SkyDialog(forecast, hourly, now) { open = false }
}

/** The land fades out at the sides and the bottom, so the scene has no box round it. */
private fun Modifier.fadedEdges(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawRect(
        Brush.horizontalGradient(0f to Color.Transparent, 0.1f to Color.Black, 0.9f to Color.Black, 1f to Color.Transparent),
        blendMode = BlendMode.DstIn,
    )
    drawRect(Brush.verticalGradient(0.8f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
}

/** Three curling lines of wind that blow from left to right once. */
@Composable
private fun Gust(progress: () -> Float, modifier: Modifier) {
    Canvas(modifier) {
        val p = progress()
        if (p <= 0f || p >= 1f) return@Canvas
        val u = size.width / 124f
        for (i in 0 until 3) {
            val x = (-50f + 190f * (p * 1.25f - i * 0.1f)) * u
            val y = (12f + i * 12f) * u
            val path = Path().apply {
                moveTo(x, y)
                cubicTo(x + 14f * u, y - 5f * u, x + 24f * u, y + 5f * u, x + 38f * u, y)
                cubicTo(x + 46f * u, y - 4f * u, x + 42f * u, y - 10f * u, x + 36f * u, y - 6f * u)
            }
            drawPath(path, Book.Ink.copy(alpha = 0.7f * bump(p, 0f, 1f)), style = Stroke(1.3f * u, cap = StrokeCap.Round))
        }
    }
}

/** The hours ahead: a big scene on top; touching an hour turns the scene into that hour's weather. */
@Composable
internal fun SkyDialog(current: Forecast, hourly: List<Forecast>, now: ZonedDateTime, onClose: () -> Unit) {
    val context = LocalContext.current
    val nowMs = now.toInstant().toEpochMilli()
    val hours = remember(hourly, nowMs / 60_000L) { hourly.filter { it.timestamp >= nowMs - 30 * 60_000L }.take(24) }
    var picked by remember { mutableStateOf<Long?>(null) }
    val shown = hours.firstOrNull { it.timestamp == picked } ?: current
    val pattern = if (DateFormat.is24HourFormat(context)) "H:00" else "h a"
    val fmt = remember(pattern) { DateTimeFormatter.ofPattern(pattern, Locale.getDefault()) }
    fun hour(f: Forecast) = Instant.ofEpochMilli(f.timestamp).atZone(ZoneId.systemDefault())
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        title = { Text("The skies") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WeatherScene(shown, shown.timestamp, Modifier.align(Alignment.CenterHorizontally).size(256.dp, 104.dp).fadedEdges())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    MText(degrees(shown.temperature), 30f, Medieval.TextBright, font = Medieval.Cinzel, bold = true)
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        MText(shown.condition, 17f, Medieval.TextBright, lineHeight = 20f)
                        MText(
                            if (shown === current) "Now" else hour(shown).format(DateTimeFormatter.ofPattern("EEEE, ", Locale.getDefault())) + hour(shown).format(fmt),
                            14f, Medieval.TextSoft, lineHeight = 18f,
                        )
                    }
                }
                if (hours.isEmpty()) {
                    Text("No hours ahead in the forecast yet.")
                } else {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        hours.forEach { f ->
                            val on = f.timestamp == picked
                            Column(
                                Modifier
                                    .width(54.dp).height(76.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (on) Medieval.Oxblood.copy(alpha = 0.8f) else Color.Transparent)
                                    .clickable { picked = if (on) null else f.timestamp },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                MText(hour(f).format(fmt).lowercase(), 13f, Medieval.TextSoft)
                                SvgIcon(iconFor(f), 20f, Medieval.Gold, strokeWidth = 1.5f)
                                MText(degrees(f.temperature), 15f, Medieval.TextBright, font = Medieval.Cinzel, bold = true)
                            }
                        }
                    }
                }
            }
        },
    )
}
