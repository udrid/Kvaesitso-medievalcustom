package de.mm20.launcher2.ui.medieval

import android.text.format.DateFormat
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.content.Intent
import android.net.Uri
import de.mm20.launcher2.oraclebridge.BillStore
import de.mm20.launcher2.permissions.PermissionGroup
import de.mm20.launcher2.search.CalendarEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal fun timeLabel(context: android.content.Context, event: CalendarEvent): String {
    val start = event.startTime ?: return ""
    val zoned = Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault())
    if (event.allDay) {
        // All-day events have no clock time, so show the date they fall on (e.g. "Oct 31").
        return zoned.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    }
    if (zoned.toLocalDate() != LocalDate.now()) {
        return zoned.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
    val pattern = if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm"
    return zoned.format(DateTimeFormatter.ofPattern(pattern))
}

/** How long before an event its cross pulses (T9). */
private const val SoonMs = 15 * 60_000L

@Composable
private fun LedgerRow(
    time: String,
    title: String,
    first: Boolean,
    onClick: (() -> Unit)? = null,
    pulse: State<Float>? = null,
) {
    val land = LocalLandscape.current
    Row(
        Modifier.let { if (onClick != null) it.clickable(onClick = onClick) else it }
            // R1: in landscape the row ends inside the 222 wide column so a long title ends in "…"
            .let { if (land) it.width((LocalColumnWidth.current - 24f).dp) else it },
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // T9: the red cross pulses twice (2.2 s) when its event is 15 minutes away
        MText(
            "✠", 12f, if (first) Medieval.Rubric else Medieval.GoldDark,
            Modifier.graphicsLayer {
                val p = pulse?.value ?: 0f
                val s = 1f + 0.5f * bump(p, 0f, 0.6f) + 0.25f * bump(p, 0.6f, 1f)
                scaleX = s
                scaleY = s
            },
        )
        MText(
            time, 10f, if (first) Medieval.Gold else Medieval.TextFaint,
            Modifier.width(42.dp), font = Medieval.Cinzel, bold = true,
        )
        MText(title, 13f, if (first) Medieval.TextSoft else Medieval.TextDim, if (land) Modifier.weight(1f) else Modifier)
    }
}

/** One line of the ledger on the inlaid page (T26): the time in gold, then the event. */
@Composable
private fun BookLedgerRow(time: String, title: String, pulse: State<Float>? = null, onClick: (() -> Unit)? = null) {
    Row(
        Modifier.width(318.dp).let { if (onClick != null) it.clickable(onClick = onClick) else it },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (time.isNotEmpty()) {
            MText(
                time, 19f, Book.Gold,
                Modifier.width(62.dp).graphicsLayer {
                    // T9: the time pulses twice when its event is 15 minutes away
                    val p = pulse?.value ?: 0f
                    val s = 1f + 0.18f * bump(p, 0f, 0.6f) + 0.1f * bump(p, 0.6f, 1f)
                    scaleX = s
                    scaleY = s
                },
                lineHeight = 25f,
            )
        }
        MText(title, 19f, Book.Ink, Modifier.weight(1f), lineHeight = 25f)
    }
}

internal fun eventDay(e: CalendarEvent): LocalDate =
    Instant.ofEpochMilli(e.startTime ?: e.endTime).atZone(ZoneId.systemDefault()).toLocalDate()

/** Opens the calendar at [at] (ms), the day view every calendar app understands. */
internal fun openCalendarAt(context: android.content.Context, at: Long) =
    launchSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/$at")), "the calendar")

/** Opens the event itself in the calendar app, else the calendar on its day. */
internal fun openEvent(context: android.content.Context, e: CalendarEvent) {
    val opened = try { e.launch(context, null) } catch (x: Exception) {
        android.util.Log.e("medieval", "ledger: could not open the event (${x.javaClass.simpleName})"); false
    }
    if (!opened) openCalendarAt(context, e.startTime ?: e.endTime)
}

/**
 * Today's Ledger: the next calendar events (T26, owner 2026-12-18: "every word every link everything should be functional").
 * A reminder to pay a bill that is already paid is left out. A tap on a line opens its event, or for a bill reminder the
 * list of bills; a tap on the heading opens the calendar at today.
 */
@Composable
internal fun Ledger(vm: MedievalHomeVM) {
    val context = LocalContext.current
    val hasPermission by vm.hasCalendarPermission.collectAsState()
    val now = System.currentTimeMillis()
    remember(context) { BillStore.load(context) }
    val bills by BillStore.bills.collectAsState()
    val payments by BillStore.payments.collectAsState()
    val today = LocalDate.now()
    var showBills by remember { mutableStateOf(false) }
    if (showBills) BillsDialog(bills, payments, today) { showBills = false }
    val count = if (LocalLandscape.current) 4 else 2
    val upcoming = remember(vm.events, bills, payments, today, count, now / 60_000L) {
        vm.events.filter { it.endTime >= now }
            .filterNot { reminderPaid(bills, payments, it.label + " " + it.description.orEmpty(), eventDay(it), today) }
            .take(count)
    }
    // a bill reminder opens where the bill is paid; any other line its event
    val open: (CalendarEvent) -> Unit = { e ->
        val bill = billOfReminder(bills, e.label + " " + e.description.orEmpty())
        if (bill == null) openEvent(context, e) else if (!openBillPay(context, bill)) showBills = true
    }

    // T9: while Home is on screen, check every 30 s for an event starting within 15 minutes; each event pulses once
    val motion = LocalMotion.current
    val pulsed = remember { mutableSetOf<String>() }
    var pulseKey by remember { mutableStateOf<String?>(null) }
    var pulses by remember { mutableIntStateOf(0) }
    val pulse = rememberOneShot(pulses, 2_200L, motion.ambient)
    LaunchedEffect(upcoming.map { it.key }, motion.ambient) {
        if (!motion.ambient) return@LaunchedEffect
        while (true) {
            val t = System.currentTimeMillis()
            val due = upcoming.firstOrNull { e ->
                val start = e.startTime
                !e.allDay && start != null && start - t in 0..SoonMs && e.key !in pulsed
            }
            if (due != null) {
                pulsed += due.key
                pulseKey = due.key
                pulses++
            }
            delay(30_000L)
        }
    }

    if (!LocalLandscape.current) {
        BookHeading("Today's ledger", Modifier.at(36f, 504f).clickable(onClickLabel = "Open the calendar") { openCalendarAt(context, System.currentTimeMillis()) })
        Column(Modifier.at(36f, 536f).width(318.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            when {
                hasPermission == false -> BookLedgerRow("", "Tap to show your calendar") {
                    (context as? AppCompatActivity)?.let {
                        vm.permissionsManager.requestPermission(it, PermissionGroup.Calendar)
                    }
                }
                upcoming.isEmpty() -> BookLedgerRow("", "Nothing ahead") { openCalendarAt(context, System.currentTimeMillis()) }
                else -> upcoming.forEach { e ->
                    BookLedgerRow(timeLabel(context, e), e.label, if (e.key == pulseKey) pulse else null) { open(e) }
                }
            }
        }
        return
    }

    Panel(top = 330f, height = if (LocalLandscape.current) 126f else 68f, ribbon = "Today's Ledger") {
        Column(
            Modifier.at(if (LocalLandscape.current) 12f else 16f, 25f),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            when {
                hasPermission == false -> LedgerRow(
                    "", "Tap to grant calendar access", first = true,
                    onClick = {
                        (context as? AppCompatActivity)?.let {
                            vm.permissionsManager.requestPermission(it, PermissionGroup.Calendar)
                        }
                    },
                )

                upcoming.isEmpty() -> LedgerRow("", "No tidings", first = false, onClick = { openCalendarAt(context, System.currentTimeMillis()) })
                else -> upcoming.forEachIndexed { i, e ->
                    LedgerRow(
                        timeLabel(context, e), e.label, first = i == 0,
                        onClick = { open(e) },
                        pulse = if (e.key == pulseKey) pulse else null,
                    )
                }
            }
        }
    }
}
