package de.mm20.launcher2.ui.medieval

import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.oraclebridge.Bill
import de.mm20.launcher2.oraclebridge.BillPayment
import de.mm20.launcher2.oraclebridge.BillStore
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/* T26: the Treasury's three dialogs (connect, accounts, bills ahead). Opened from Home or from Settings. */

/** The clipboard's text, or null when it is empty. Only called from the owner's tap; never logged. */
private fun clipboardText(context: Context): String? = try {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
        .primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        ?.takeIf { it.isNotEmpty() }
} catch (e: Exception) {
    Log.e("medieval", "Treasury: could not read the clipboard (${e.javaClass.simpleName})")
    null
}

/** Takes the used token off the clipboard, unless something else has been copied since. */
private fun forgetToken(context: Context, token: String) {
    if (clipboardText(context) != token) return
    try {
        context.getSystemService(ClipboardManager::class.java).clearPrimaryClip()
    } catch (e: Exception) {
        Log.e("medieval", "Treasury: could not clear the clipboard (${e.javaClass.simpleName})")
    }
}

/** Paste the one-time SimpleFIN Setup Token: one tap reads it from the clipboard, shown as dots. */
@Composable
internal fun TreasuryConnectDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var token by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        confirmButton = {
            TextButton(enabled = !busy && token.isNotBlank(), onClick = {
                if (busy) return@TextButton
                busy = true
                message = null
                scope.launch {
                    val err = TreasuryData.connect(context.applicationContext, token)
                    busy = false
                    if (err == null) {
                        forgetToken(context, token)
                        onClose()
                    } else {
                        message = err
                    }
                }
            }) { Text(if (busy) "Connecting…" else "Connect") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text("Cancel") } },
        title = { Text("Connect the Treasury") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("On the SimpleFIN website, make a new Setup Token and copy it. Then come back and tap Paste. Each token works only once.")
                Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                    val clip = clipboardText(context)
                    when {
                        clip == null -> message = "Nothing is copied yet. Copy the token on the SimpleFIN page first."
                        !TreasuryData.looksLikeToken(clip) ->
                            message = "What you copied isn't a SimpleFIN token. Copy the long code on the SimpleFIN page, then tap Paste again."
                        else -> {
                            token = clip
                            message = "Pasted. Now tap Connect."
                        }
                    }
                }) { Text("Paste the token") }
                OutlinedTextField(
                    value = token, onValueChange = { token = it }, singleLine = true, enabled = !busy,
                    label = { Text("Setup Token") }, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                message?.let { Text(it, color = Medieval.Gold) }
            }
        },
    )
}

/** Every linked account with its balance; the tick decides whether it counts. */
@Composable
internal fun TreasuryAccountsDialog(t: TreasuryState, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val money = remember { NumberFormat.getCurrencyInstance(Locale.US) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        dismissButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    TreasuryData.refresh(context.applicationContext, force = true)
                    busy = false
                }
            }) { Text(if (busy) "Checking…" else "Refresh") }
        },
        title = { Text("Treasury accounts") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (t.accounts.isEmpty()) {
                    Text("No accounts yet. Tap Refresh. If it stays empty, open SimpleFIN and check that your banks are linked.")
                } else {
                    Text("Ticked accounts count toward your total.", style = MaterialTheme.typography.bodySmall)
                }
                t.accounts.forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .clickable { TreasuryData.setCounted(context, a.id, !a.counted) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = a.counted, onCheckedChange = { TreasuryData.setCounted(context, a.id, it) })
                        Column(Modifier.weight(1f)) {
                            Text(a.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Medieval.TextBright)
                            if (a.bank.isNotEmpty() && a.bank != a.name) {
                                Text(a.bank, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Text(money.format(a.balance), Modifier.padding(start = 8.dp), color = Medieval.Gold)
                    }
                }
                if (t.accounts.isNotEmpty() && (t.debt ?: 0.0) > 0.0) Text("Owed: ${money.format(t.debt)}")
                val bills by BillStore.bills.collectAsState()
                val payments by BillStore.payments.collectAsState()
                val today = LocalDate.now()
                val out = remember(bills, payments, t.bankSeen, today) { goingOut(bills, payments, t.bankSeen, today) }
                val hand = t.inHand
                if (out.isNotEmpty() && hand != null) {
                    Text(
                        "Paid, not taken by the bank yet: " + out.joinToString(", ") { "${it.name} ${money.format(it.amount)}" } +
                            ". In hand shows ${money.format(hand - out.sumOf { it.amount })} after these.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val stamp = DateTimeFormatter.ofPattern("EEE MMM d, h:mm a")
                if (t.updated > 0) {
                    val at = Instant.ofEpochMilli(t.updated).atZone(ZoneId.systemDefault())
                    Text("Checked ${at.format(stamp)}", style = MaterialTheme.typography.bodySmall)
                }
                if (t.bankAsOf > 0) {
                    val at = Instant.ofEpochMilli(t.bankAsOf).atZone(ZoneId.systemDefault())
                    Text("Banks last read by SimpleFIN ${at.format(stamp)}", style = MaterialTheme.typography.bodySmall)
                }
                t.error?.let {
                    Text(it, color = Medieval.RubricSoft)
                    Text("If it asks you to sign in again, do that on the SimpleFIN Bridge site, then tap Refresh.", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(enabled = !busy, onClick = {
                    if (confirm) {
                        TreasuryData.disconnect(context)
                        onClose()
                    } else {
                        confirm = true
                    }
                }) { Text(if (confirm) "Tap again to disconnect. You'd need a new token." else "Disconnect") }
            }
        },
    )
}

/** A bill with the next day it falls on. */
internal class DueBill(val bill: Bill, val day: LocalDate)

/** Unpaid bills from [today] on, soonest first. A monthly bill that is paid or whose date has passed moves on to its next month. */
internal fun billsAhead(bills: List<Bill>, today: LocalDate, payments: List<BillPayment> = emptyList()): List<DueBill> = bills.mapNotNull { b ->
    // far enough for a bill that starts later and for one that is paid some months ahead
    billDays(b, today, today.plusYears(1)).firstOrNull { !isPaid(payments, b, it) }?.let { DueBill(b, it) }
}.sortedBy { it.day }

/** Bills whose date went by in the last [days] days without a payment being seen, oldest first. */
internal fun billsMissed(bills: List<Bill>, today: LocalDate, payments: List<BillPayment>, days: Long = 20): List<DueBill> = bills.flatMap { b ->
    billDays(b, today.minusDays(days), today.minusDays(1)).filter { !isPaid(payments, b, it) }.map { DueBill(b, it) }
}.sortedBy { it.day }

/** "today", "tomorrow", "Saturday" within a week, else "Jan 13". */
internal fun dueWhen(day: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, day)) {
    0L -> "today"
    1L -> "tomorrow"
    -1L -> "yesterday"
    in 2L..6L -> day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
    else -> day.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
}

/** "$10.50", "$10", "~$10" for an estimate, nothing when the amount is not known. */
internal fun billAmount(b: Bill): String {
    val a = b.amount ?: return ""
    val f = NumberFormat.getCurrencyInstance(Locale.US)
    if (a % 1.0 == 0.0) f.maximumFractionDigits = 0
    return (if (b.about) "~" else "") + f.format(a)
}

/** Bills ahead, the ones that went by without a payment being seen, and the ones paid lately (with a way back). */
@Composable
internal fun BillsDialog(bills: List<Bill>, payments: List<BillPayment>, today: LocalDate, onClose: () -> Unit) {
    val context = LocalContext.current
    val ahead = remember(bills, payments, today) { billsAhead(bills, today, payments) }
    val missed = remember(bills, payments, today) { billsMissed(bills, today, payments) }
    val lately = remember(payments, today) {
        payments.filter { !it.undone && it.on >= today.minusDays(30).toString() }.sortedByDescending { it.on }
    }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } },
        title = { Text("Bills ahead") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (missed.isNotEmpty()) {
                    BillHeading("No payment seen")
                    missed.forEach { d ->
                        BillRow(d.bill.name, "Was due ${dueWhen(d.day, today)}", billAmount(d.bill), "Paid") { BillWatch.mark(context, d.bill, d.day, today) }
                    }
                    BillHeading("Ahead")
                }
                ahead.forEach { d ->
                    BillRow(d.bill.name, dueWhen(d.day, today).replaceFirstChar { it.uppercase() }, billAmount(d.bill), "Paid") {
                        BillWatch.mark(context, d.bill, d.day, today)
                    }
                }
                if (lately.isNotEmpty()) {
                    BillHeading("Paid lately")
                    lately.forEach { p ->
                        BillRow(p.name, "${p.how}, ${dueWhen(LocalDate.parse(p.on), today)}", "", "Undo") { BillWatch.undo(context, p) }
                    }
                }
                Text(
                    "Your phone marks a bill as paid when a payment notice arrives or the payment shows at your bank. " +
                        "Bills someone else pays may need a tap.",
                    Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall,
                )
            }
        },
    )
}

@Composable
private fun BillHeading(text: String) =
    Text(text, Modifier.padding(top = 6.dp), color = Medieval.Gold, style = MaterialTheme.typography.titleSmall)

@Composable
private fun BillRow(name: String, detail: String, amount: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Medieval.TextBright)
            Text(detail, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
        }
        if (amount.isNotEmpty()) Text(amount, color = Medieval.Gold)
        TextButton(onClick = onAction) { Text(action) }
    }
}
