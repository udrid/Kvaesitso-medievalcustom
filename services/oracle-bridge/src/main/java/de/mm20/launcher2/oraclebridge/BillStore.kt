package de.mm20.launcher2.oraclebridge

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * One bill: [due] is an ISO date (yyyy-MM-dd); [monthly] bills come back on the same day every month.
 * [also] are the names its payments go by in notices and at the bank (then the plain [name] does not count, so a
 * bill called "Water" is not matched by the word water). [paidOn] is the last payment known when the list was made,
 * [paidAmount] what it was (it can differ from the estimate for the next one). A tap on the bill opens [payApp] (a package
 * name) when it is installed, else [payUrl] (https only): the company's own page where it is paid.
 */
data class Bill(
    val name: String, val amount: Double?, val about: Boolean, val due: String, val monthly: Boolean,
    val also: List<String> = emptyList(), val paidOn: String? = null, val paidAmount: Double? = null,
    val payUrl: String? = null, val payApp: String? = null,
)

/**
 * A payment the launcher saw, or the owner marked: bill [name] due on [due] was paid on [on] (ISO dates). [how] says
 * where it was seen. An [undone] one stays in the list so the same notice does not mark the bill again.
 */
data class BillPayment(val name: String, val due: String, val on: String, val how: String, val undone: Boolean = false)

/**
 * The owner's bills (T26). The list is private, so it is never in this code: the laptop writes it through the
 * Oracle bridge (POST /bills) and it stays in app-private preferences. Never log names or amounts.
 */
object BillStore {
    private const val Name = "oracle_bills"
    private const val Key = "bills"
    private const val KeyPayments = "payments"
    private const val Max = 60
    private const val MaxPayments = 200

    private val _bills = MutableStateFlow<List<Bill>>(emptyList())
    val bills: StateFlow<List<Bill>> = _bills
    private val _payments = MutableStateFlow<List<BillPayment>>(emptyList())
    val payments: StateFlow<List<BillPayment>> = _payments
    private var loaded = false

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        _payments.value = readPayments(context)
        val raw = context.getSharedPreferences(Name, Context.MODE_PRIVATE).getString(Key, null) ?: return
        _bills.value = try {
            parse(JSONArray(raw))
        } catch (e: Exception) {
            Log.e(Tag, "bills: could not read the saved list (${e.javaClass.simpleName})")
            emptyList()
        }
    }

    /** Replaces the whole list. Throws when an entry has no name or no valid date, and then changes nothing. Payments stay. */
    @Synchronized
    fun replace(context: Context, arr: JSONArray) {
        val list = parse(arr)
        load(context)
        loaded = true
        _bills.value = list
        context.getSharedPreferences(Name, Context.MODE_PRIVATE).edit().putString(Key, toJson(list).toString()).apply()
    }

    /** Changes the list of payments in one step (seen by the notice watcher, the bank check and the owner's own taps). */
    @Synchronized
    fun updatePayments(context: Context, change: (List<BillPayment>) -> List<BillPayment>) {
        load(context)
        val old = _payments.value
        val new = change(old).takeLast(MaxPayments)
        if (new == old) return
        _payments.value = new
        context.getSharedPreferences(Name, Context.MODE_PRIVATE).edit().putString(KeyPayments, paymentsJson(new).toString()).apply()
    }

    fun paymentsJson(list: List<BillPayment>): JSONArray = JSONArray().also { arr ->
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("due", it.due).put("on", it.on).put("how", it.how).put("undone", it.undone))
        }
    }

    private fun readPayments(context: Context): List<BillPayment> {
        val raw = context.getSharedPreferences(Name, Context.MODE_PRIVATE).getString(KeyPayments, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                LocalDate.parse(o.getString("due"))
                LocalDate.parse(o.getString("on"))
                BillPayment(o.getString("name"), o.getString("due"), o.getString("on"), o.getString("how"), o.optBoolean("undone"))
            }
        } catch (e: Exception) {
            Log.e(Tag, "bills: could not read the payments (${e.javaClass.simpleName})")
            emptyList()
        }
    }

    fun toJson(list: List<Bill>): JSONArray = JSONArray().also { arr ->
        list.forEach {
            val o = JSONObject().put("name", it.name).put("about", it.about).put("due", it.due).put("monthly", it.monthly)
            if (it.amount != null) o.put("amount", it.amount)
            if (it.also.isNotEmpty()) o.put("also", JSONArray(it.also))
            if (it.paidOn != null) o.put("paidOn", it.paidOn)
            if (it.paidAmount != null) o.put("paidAmount", it.paidAmount)
            if (it.payUrl != null) o.put("payUrl", it.payUrl)
            if (it.payApp != null) o.put("payApp", it.payApp)
            arr.put(o)
        }
    }

    private fun parse(arr: JSONArray): List<Bill> {
        require(arr.length() <= Max) { "too many bills" }
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val due = o.getString("due")
            LocalDate.parse(due)
            Bill(
                o.getString("name").trim().take(40).also { require(it.isNotEmpty()) { "bill $i has no name" } },
                if (o.isNull("amount")) null else o.getDouble("amount").also { require(it.isFinite()) { "bill $i has no real amount" } },
                o.optBoolean("about", false), due, o.optBoolean("monthly", false),
                o.optJSONArray("also")?.let { a -> (0 until a.length()).map { a.getString(it).trim().take(60) }.filter { it.isNotEmpty() } }.orEmpty(),
                if (o.isNull("paidOn")) null else o.getString("paidOn").also { LocalDate.parse(it) },
                if (o.isNull("paidAmount")) null else o.getDouble("paidAmount").takeIf { it.isFinite() && it > 0 },
                // only a plain https address, so a list can never make a tap run something else
                o.optString("payUrl").trim().takeIf { it.startsWith("https://") && it.length <= 300 && it.none(Char::isWhitespace) &&
                    it.removePrefix("https://").substringBefore("/").let { host -> host.contains(".") && "@" !in host } },
                o.optString("payApp").trim().takeIf { Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+").matches(it) },
            )
        }
    }
}
