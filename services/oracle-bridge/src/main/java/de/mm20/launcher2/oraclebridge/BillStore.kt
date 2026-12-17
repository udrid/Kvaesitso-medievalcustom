package de.mm20.launcher2.oraclebridge

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** One bill: [due] is an ISO date (yyyy-MM-dd); [monthly] bills come back on the same day every month. */
data class Bill(val name: String, val amount: Double?, val about: Boolean, val due: String, val monthly: Boolean)

/**
 * The owner's bills (T26). The list is private, so it is never in this code: the laptop writes it through the
 * Oracle bridge (POST /bills) and it stays in app-private preferences. Never log names or amounts.
 */
object BillStore {
    private const val Name = "oracle_bills"
    private const val Key = "bills"
    private const val Max = 60

    private val _bills = MutableStateFlow<List<Bill>>(emptyList())
    val bills: StateFlow<List<Bill>> = _bills
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(Name, Context.MODE_PRIVATE).getString(Key, null) ?: return
        _bills.value = try {
            parse(JSONArray(raw))
        } catch (e: Exception) {
            Log.e(Tag, "bills: could not read the saved list (${e.javaClass.simpleName})")
            emptyList()
        }
    }

    /** Replaces the whole list. Throws when an entry has no name or no valid date, and then changes nothing. */
    fun replace(context: Context, arr: JSONArray) {
        val list = parse(arr)
        loaded = true
        _bills.value = list
        context.getSharedPreferences(Name, Context.MODE_PRIVATE).edit().putString(Key, toJson(list).toString()).apply()
    }

    fun toJson(list: List<Bill>): JSONArray = JSONArray().also { arr ->
        list.forEach {
            val o = JSONObject().put("name", it.name).put("about", it.about).put("due", it.due).put("monthly", it.monthly)
            if (it.amount != null) o.put("amount", it.amount)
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
            )
        }
    }
}
