package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import de.mm20.launcher2.oraclebridge.BillStore
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Treasury on the book cover (T26): the coin with the money in hand (hidden until tapped, then hidden again after
 * 10 seconds) and the next bill. Before SimpleFIN is connected a tap opens the connect dialog; a long press opens
 * the accounts; a tap on the bill opens the list of bills ahead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BookTreasury(t: TreasuryState, revealed: Boolean, onReveal: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    remember { BillStore.load(context) }
    val bills by BillStore.bills.collectAsState()
    val now by rememberNow()
    val today = now.toLocalDate()
    val payments by BillStore.payments.collectAsState()
    val due = remember(bills, payments, today) { billsAhead(bills, today, payments) }
    val out = remember(bills, payments, t.bankSeen, today) { goingOut(bills, payments, t.bankSeen, today).sumOf { it.amount } }
    var open by remember { mutableStateOf<String?>(null) }
    HomePressed.Listen { open = null }
    val money = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    val counted = t.connected && t.inHand != null
    val total = when {
        !t.connected -> "Tap to connect"
        t.inHand == null -> if (t.error != null) "Unavailable" else "Counting…"
        !revealed -> "••••"
        else -> money.format((t.inHand ?: 0.0) - out)
    }
    Box(
        Modifier.at(15f, 145f).size(180.dp, 54.dp).combinedClickable(
            onClick = { if (!t.connected) open = "connect" else if (!counted) open = "accounts" else onReveal() },
            onLongClick = { open = if (t.connected) "accounts" else "connect" },
        ),
    ) {
        BookCoin(Modifier.at(4f, 4f))
        MText(inHandLabel(t, now.toLocalDateTime(), out), 15.5f, Book.Sub, Modifier.at(62f, 5f), lineHeight = 18f, shadow = BookShadow)
        MText(
            total, if (counted) 19f else 17f, Book.Ink, Modifier.at(62f, 24f).width(112.dp), lineHeight = 26f,
            shadow = BookShadow, font = if (counted) Medieval.Cinzel else Medieval.FellEnglish, bold = counted,
        )
    }
    due.firstOrNull()?.let { next ->
        Column(
            // tap: where this bill is paid; long press: the list of bills
            Modifier.at(202f, 145f).size(173.dp, 54.dp).combinedClickable(
                onClick = { if (!openBillPay(context, next.bill)) open = "bills" },
                onLongClick = { open = "bills" },
            ).padding(end = 6.dp, top = 5.dp),
            horizontalAlignment = Alignment.End,
        ) {
            MText("Next due, ${dueWhen(next.day, today)}", 15.5f, Book.Sub, lineHeight = 18f, shadow = BookShadow)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MText(next.bill.name, 21f, Book.Ink, Modifier.weight(1f, fill = false), lineHeight = 26f, shadow = BookShadow)
                MText(
                    billAmount(next.bill), 17f, Book.Gold, Modifier.padding(start = 7.dp),
                    font = Medieval.Cinzel, bold = true, shadow = BookShadow,
                )
            }
        }
    }
    when (open) {
        "connect" -> TreasuryConnectDialog { open = null }
        "accounts" -> TreasuryAccountsDialog(t) { open = null }
        "bills" -> BillsDialog(bills, payments, today) { open = null }
    }
}

/**
 * "In hand"; "As of" the day (or time) the numbers are from when the last check failed, is over a day old, or the bank
 * itself has not given SimpleFIN a balance for over 30 hours; "After bills" when paid bills ([out]) are taken off.
 */
internal fun inHandLabel(t: TreasuryState, now: LocalDateTime, out: Double = 0.0): String {
    if (t.updated <= 0L || t.inHand == null) return "In hand"
    val checked = LocalDateTime.ofInstant(Instant.ofEpochMilli(t.updated), ZoneId.systemDefault())
    val bank = t.bankAsOf.takeIf { it > 0 }?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) }
    val at = when {
        t.error != null || !checked.isAfter(now.minusDays(1)) -> minOf(checked, bank ?: checked)
        bank != null && !bank.isAfter(now.minusHours(30)) -> bank
        else -> return if (out > 0.005) "After bills" else "In hand"
    }
    val sameDay = at.toLocalDate() == now.toLocalDate()
    val day = at.format(DateTimeFormatter.ofPattern(if (sameDay) "h:mm a" else "MMM d", Locale.US))
    return if (out > 0.005) "$day, after bills" else "As of $day"
}

/**
 * Treasury in landscape (T2): net worth and the "pay off debt" quest from SimpleFIN (owner, 2026-11-23). Without a
 * connection it shows the placeholders. Numbers stay hidden ("••••") until the coin is tapped, then
 * hide again after 10 seconds (owner pick); the quest bar and its % are always shown.
 */
@Composable
internal fun TreasuryPanel() {
    val land = LocalLandscape.current
    val context = androidx.compose.ui.platform.LocalContext.current
    remember { TreasuryData.load(context) }
    val t by TreasuryData.state.collectAsState()
    var revealed by remember { mutableStateOf(false) }
    // every time Home comes back to the front (the data itself decides whether 2 hours have passed)
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(owner) { owner.repeatOnLifecycle(Lifecycle.State.RESUMED) { TreasuryData.refresh(context) } }
    LaunchedEffect(revealed) {
        if (revealed) {
            delay(10_000)
            revealed = false
        }
    }
    if (!land) {
        BookTreasury(t, revealed) { revealed = !revealed }
        return
    }
    val money = remember { NumberFormat.getCurrencyInstance(Locale.US).apply { maximumFractionDigits = 0 } }
    val totalText = when {
        !t.connected -> "[YOUR TOTAL]"
        t.netWorth == null -> if (t.error != null) "Unavailable" else "Counting…"
        !revealed -> "••••"
        else -> money.format(t.netWorth)
    }
    val questText = if (t.connected) "Quest: pay off debt" else "Quest: [GOAL]"
    val progress = t.progress ?: 0f
    val percentText = t.progress?.let { "${(it * 100).toInt()}%" } ?: "0%"
    Panel(top = 0f, height = 66f, ribbon = "Treasury") {
        Box(
            Modifier
                .at(12f, 14f)
                .size(38.dp)
                .clip(CircleShape)
                .clickable(enabled = t.connected) { revealed = !revealed },
            contentAlignment = Alignment.Center,
        ) {
            BookCoin(Modifier.requiredSize(46.dp).graphicsLayer { scaleX = 0.86f; scaleY = 0.86f })
        }
        // landscape column (222 wide): total on top, quest line, bar and percentage under it
        MText(
            totalText, 15f, Medieval.TextBright, Modifier.at(54f, 13f).width((LocalColumnWidth.current - 66f).dp),
            font = Medieval.Cinzel, bold = true, spacingEm = 0.04f,
        )
        Box(Modifier.at(54f, 36f).width((LocalColumnWidth.current - 66f).dp)) {
            Cap(questText, size = 8.5f, spacingEm = 0.12f)
            MText(
                percentText, 9.5f, Medieval.TextFaint,
                Modifier.fillMaxWidth(), italic = true, align = TextAlign.End,
            )
            Box(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .height(9.dp)
                    .border(1.dp, Medieval.GoldDark)
                    .background(Color(0xFF050505))
                    .padding(1.5.dp)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(Brush.horizontalGradient(listOf(Medieval.palette.barA, Medieval.palette.barB)))
                )
            }
        }
    }
}
