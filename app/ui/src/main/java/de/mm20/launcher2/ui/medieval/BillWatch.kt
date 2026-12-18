package de.mm20.launcher2.ui.medieval

import android.app.Notification.EXTRA_BIG_TEXT
import android.app.Notification.EXTRA_TEXT
import android.app.Notification.EXTRA_TITLE
import android.content.Context
import android.util.Log
import de.mm20.launcher2.notifications.Notification
import de.mm20.launcher2.oraclebridge.Bill
import de.mm20.launcher2.oraclebridge.BillPayment
import de.mm20.launcher2.oraclebridge.BillStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/*
 * Notices by itself when a bill has been paid (T26, owner 2026-12-16). Two sources, both on the phone, no AI and
 * nothing sent anywhere: the "thank you for your payment" notices that arrive anyway, and the bank's transactions
 * that SimpleFIN returns with the balances. The owner can mark a bill by hand and undo any mark.
 * Bill names, amounts and notice texts are never logged.
 */

/** How long after its date a payment still belongs to a bill, and how long before. Less than a month together with the gap. */
private const val LateDays = 20L
private const val EarlyDays = 21L

/** One payment is often seen more than once (the email, then the bank): nothing new for a bill within these days. */
private const val SamePaymentDays = 10L

private val PaidWords = listOf(
    "thank you for your payment", "thanks for your payment", "thank you for scheduling your payment",
    "thank you for scheduling a payment", "payment verification", "payment confirmation", "payment confirmed",
    "payment received", "received your payment", "payment receipt", "payment successful", "payment was successful",
    "payment has been applied", "payment has been processed", "payment has posted", "payment posted", "payment processed",
    "payment complete", "you paid",
)

/** Any of these and the notice is not about money that has gone out. */
private val NotPaidWords = listOf(
    "reminder", "past due", "overdue", "unable to process", "did not process", "not processed", "error processing",
    "could not be processed", "couldn t be processed", "declined", "failed", "unsuccessful", "returned", "reversed",
    "canceled", "cancelled", "payment needed", "payment is due", "shut off", "refund",
)

/** Lower case words with single spaces, and a space at both ends, so whole words can be looked up. */
internal fun plainWords(text: String): String =
    text.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().let { " $it " }

internal fun saysPaid(text: String): Boolean {
    val t = plainWords(text)
    return PaidWords.any { " $it " in t } && NotPaidWords.none { " $it " in t }
}

internal fun namesBill(bill: Bill, text: String): Boolean {
    val t = plainWords(text)
    return bill.also.ifEmpty { listOf(bill.name) }.any { plainWords(it).let { n -> n.isNotBlank() && n in t } }
}

/** A payment that was seen: its words (who was paid), its day, and the amount when the source gives one. */
internal class PaymentSign(val words: String, val on: LocalDate, val how: String, val amount: Double? = null)

private fun day(iso: String): LocalDate? = try {
    LocalDate.parse(iso)
} catch (e: DateTimeParseException) {
    Log.e("medieval", "bills: a saved date is not readable (${e.javaClass.simpleName})")
    null
}

/** The days a bill falls on from [from] to [to]. A bill on the 31st falls on the last day of a short month. */
internal fun billDays(bill: Bill, from: LocalDate, to: LocalDate): List<LocalDate> {
    val first = day(bill.due) ?: return emptyList()
    if (!bill.monthly) return listOf(first).filter { it in from..to }
    val start = maxOf(0L, ChronoUnit.MONTHS.between(first, from) - 1)
    return generateSequence(start) { it + 1 }.map { first.plusMonths(it) }.takeWhile { it <= to }.filter { it >= from }.toList()
}

internal fun isPaid(payments: List<BillPayment>, bill: Bill, due: LocalDate): Boolean =
    payments.any { !it.undone && it.name == bill.name && it.due == due.toString() }

private fun amountFits(bill: Bill, paid: Double?): Boolean {
    val expected = bill.amount ?: return true
    if (paid == null || expected <= 0.0) return true
    return if (bill.about) paid in expected * 0.35..expected * 3.0 else paid in expected * 0.8..expected * 1.25
}

/** The bill this sign pays, or null: it must name the bill, fit its amount, be near its date and not be an echo. */
internal fun creditFor(bills: List<Bill>, payments: List<BillPayment>, sign: PaymentSign): BillPayment? {
    val named = bills.filter { namesBill(it, sign.words) }
    // The same payment comes by many times: the notice, the bank, and the bank's list again at every refresh. So one seen
    // for any bill this sign names ends it here, or it would move on to the next bill with the same payee.
    val names = named.map { it.name }
    val seen = named.mapNotNull { it.paidOn } + payments.filter { it.name in names }.map { it.on }
    if (seen.mapNotNull(::day).any { abs(ChronoUnit.DAYS.between(it, sign.on)) <= SamePaymentDays }) return null
    return named.filter { amountFits(it, sign.amount) }.mapNotNull { b ->
        // the oldest unpaid one first: a late payment belongs to the bill that is late
        billDays(b, sign.on.minusDays(LateDays), sign.on.plusDays(EarlyDays)).firstOrNull { !isPaid(payments, b, it) }?.let { b to it }
    }.minByOrNull { abs(ChronoUnit.DAYS.between(sign.on, it.second)) }
        ?.let { (b, due) -> BillPayment(b.name, due.toString(), sign.on.toString(), sign.how) }
}

/** How long a paid bill may take to leave the bank before it no longer counts as going out (bank drafts take 1 to 5 days). */
private const val OutDays = 10L

/** A bank payment counts for a paid bill from this many days before the day it was paid (the bank's date can be earlier). */
private const val OutSlackDays = 3L

/** What a bill's last payment was: the amount paid when the list gives it, else the bill's exact amount. */
private fun paidAmount(b: Bill): Double? = b.paidAmount ?: b.amount?.takeIf { !b.about }

/**
 * The bills the bank's payments show, with the day. Only names and days are kept, not the bank's words. A payment counts
 * when it names the bill (and, if both amounts are known, is within a quarter of it), or when it is the paid amount to the
 * cent whatever the bank calls the payee: money the bank has already taken must never come off "In hand" a second time.
 */
internal fun bankSeen(bills: List<Bill>, signs: List<PaymentSign>): List<BankSeen> = signs.flatMap { s ->
    bills.filter { b ->
        val paid = paidAmount(b)
        val amount = s.amount
        val byName = namesBill(b, s.words) && (paid == null || amount == null || amount in paid * 0.75..paid * 1.25)
        byName || (paid != null && amount != null && abs(amount - paid) < 0.005)
    }.map { BankSeen(it.name, s.on.toString()) }
}.distinct()

/** A bill that is paid but that the bank has not taken yet: it still comes off the money in hand. */
internal class GoingOut(val name: String, val amount: Double, val on: LocalDate)

/**
 * Paid bills the bank has not shown yet (T26, owner 2026-12-18: "make that tool a bit more accurate"). A payment counts with
 * the amount paid when the list gives it, else the bill's exact amount (an estimate is not a payment). Nothing before the
 * first bank check that looked ([seen] null), nothing older than [OutDays], and never the same bill twice.
 */
internal fun goingOut(bills: List<Bill>, payments: List<BillPayment>, seen: List<BankSeen>?, today: LocalDate): List<GoingOut> {
    if (seen == null) return emptyList()
    val fromList = bills.mapNotNull { b ->
        val on = b.paidOn?.let(::day) ?: return@mapNotNull null
        GoingOut(b.name, b.paidAmount ?: return@mapNotNull null, on)
    }
    val marked = payments.filter { !it.undone && it.how != BankHow }.mapNotNull { p ->
        val b = bills.firstOrNull { it.name == p.name } ?: return@mapNotNull null
        val amount = b.amount?.takeIf { !b.about } ?: return@mapNotNull null
        GoingOut(b.name, amount, day(p.on) ?: return@mapNotNull null)
    }
    return (fromList + marked).filter { it.on in today.minusDays(OutDays)..today }
        .filter { g -> seen.none { it.name == g.name && (day(it.on) ?: LocalDate.MIN) >= g.on.minusDays(OutSlackDays) } }
        .distinctBy { it.name }
}

internal const val BankHow = "Seen at your bank"

/** Words that make a calendar entry a reminder to pay, not just any entry that names the company. */
private val PayWords = listOf("pay", "payment", "bill", "due", "autopay")

/** The bill a calendar reminder ("Pay OG&E", "Water bill due") is about, or null. */
internal fun billOfReminder(bills: List<Bill>, text: String): Bill? {
    val t = plainWords(text)
    if (PayWords.none { " $it " in t }) return null
    return bills.firstOrNull { namesBill(it, text) }
}

/**
 * True when a calendar reminder to pay is already done (T26, owner 2026-12-18: the ledger still showed a bill he had
 * paid): its bill was paid in the [ReminderDays] days before the reminder's day, or since. Short, so a bill paid late does
 * not hide next month's reminder.
 */
internal fun reminderPaid(bills: List<Bill>, payments: List<BillPayment>, text: String, day: LocalDate, today: LocalDate): Boolean {
    val bill = billOfReminder(bills, text) ?: return false
    val paid = listOfNotNull(bill.paidOn?.let(::day)) + payments.filter { !it.undone && it.name == bill.name }.mapNotNull { day(it.on) }
    return paid.any { it >= day.minusDays(ReminderDays) && it <= maxOf(day, today) }
}

private const val ReminderDays = 10L

/** Where a bill is paid: the company's app when it is on the phone, else its web page. False when the list gives neither. */
internal fun openBillPay(context: Context, bill: Bill): Boolean {
    bill.payApp?.let { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)?.let { launchSafely(context, it, bill.name); return true }
    }
    val url = bill.payUrl ?: return false
    launchSafely(context, android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)), bill.name)
    return true
}

internal object BillWatch {
    private var started = false
    private val seen = LinkedHashSet<String>()

    /** Reads every notice the launcher is already told about, for as long as the launcher runs. */
    fun start(context: Context, notifications: Flow<List<Notification>>) {
        if (started) return
        started = true
        val app = context.applicationContext ?: context
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            notifications.collect { list ->
                try {
                    list.forEach { look(app, it) }
                } catch (e: Exception) {
                    Log.e("medieval", "bills: a notice could not be read (${e.javaClass.simpleName})")
                }
            }
        }
    }

    private fun look(context: Context, n: Notification) {
        // the same notice comes by again with every change to the list
        if (n.packageName == context.packageName || !seen.add("${n.key}@${n.postTime}")) return
        if (seen.size > 500) seen.remove(seen.first())
        val words = listOf(EXTRA_TITLE, EXTRA_TEXT, EXTRA_BIG_TEXT).mapNotNull { n.extras.getCharSequence(it) }.joinToString(" . ")
        if (!saysPaid(words)) return
        credit(context, listOf(PaymentSign(words, Instant.ofEpochMilli(n.postTime).atZone(ZoneId.systemDefault()).toLocalDate(), "Seen in a notice")))
    }

    fun credit(context: Context, signs: List<PaymentSign>) {
        if (signs.isEmpty()) return
        BillStore.load(context)
        BillStore.updatePayments(context) { old ->
            signs.sortedBy { it.on }.fold(old) { list, sign ->
                val hit = creditFor(BillStore.bills.value, list, sign) ?: return@fold list
                Log.i("medieval", "bills: one marked as paid (${sign.how})")
                list + hit
            }
        }
    }

    /** The owner's own mark. */
    fun mark(context: Context, bill: Bill, due: LocalDate, today: LocalDate) = BillStore.updatePayments(context) { old ->
        old.filterNot { it.name == bill.name && it.due == due.toString() && !it.undone } +
            BillPayment(bill.name, due.toString(), today.toString(), "Marked by you")
    }

    /** Takes a mark back. A seen payment is kept as undone, so its notice does not mark the bill again. */
    fun undo(context: Context, payment: BillPayment) = BillStore.updatePayments(context) { old ->
        if (payment.how == "Marked by you") old - payment else old.map { if (it == payment) it.copy(undone = true) else it }
    }
}
