package de.mm20.launcher2.ui.medieval

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import de.mm20.launcher2.oraclebridge.BillStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import java.time.Instant
import java.time.ZoneId
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * One linked account. [counted] is the owner's tick in the accounts dialog. [asOf] is when SimpleFIN last got the balance
 * from the bank (ms, 0 when not known): SimpleFIN reads a bank about once a day, so it can be older than our own check.
 */
data class TreasuryAccount(val id: String, val name: String, val bank: String, val balance: Double, val counted: Boolean = true, val asOf: Long = 0L)

/** A bill payment the bank's transactions show (pending ones too), by bill name. Only the name and day are kept. */
data class BankSeen(val name: String, val on: String)

/** What the Treasury panel shows (T2, owner 2026-11-23: total = net worth, quest = pay off debt). */
data class TreasuryState(
    val connected: Boolean = false,
    val netWorth: Double? = null,
    val debt: Double? = null,
    /** Debt when the quest started; progress = (start - debt) / start. */
    val debtStart: Double? = null,
    val updated: Long = 0L,
    val error: String? = null,
    val accounts: List<TreasuryAccount> = emptyList(),
    /** Bills the bank showed at the last check; null before the first check that looked. */
    val bankSeen: List<BankSeen>? = null,
) {
    /** The oldest bank balance among the accounts "In hand" counts (ms), 0 when SimpleFIN gave no date. */
    val bankAsOf: Long
        get() = accounts.filter { it.counted && it.balance > 0 && it.asOf > 0 }.minOfOrNull { it.asOf } ?: 0L

    /** Money on hand: every counted account that is not below zero (T26, "In hand"). */
    val inHand: Double?
        get() = if (accounts.isEmpty()) null else accounts.filter { it.counted && it.balance > 0 }.sumOf { it.balance }

    val progress: Float?
        get() {
            val s = debtStart ?: return null
            val d = debt ?: return null
            if (s <= 0.0) return if (d <= 0.0) 1f else 0f
            return ((s - d) / s).toFloat().coerceIn(0f, 1f)
        }
}

/**
 * SimpleFIN Bridge (read-only bank data). The owner signs up and links banks on the SimpleFIN site and
 * pastes the one-time Setup Token here; Claude never sees bank logins. The Access URL (it holds the
 * credentials) is stored encrypted with an Android Keystore key. At most one refresh per [StaleMs], and never more than
 * [MaxCallsPerDay] calls in a day, Refresh taps included
 * (SimpleFIN allows about 24 calls a day).
 *
 * UNVERIFIED until the owner connects: whether credit card and loan balances come back negative.
 * Net worth = sum of balances; debt = sum of the negative balances.
 */
object TreasuryData {
    private const val Prefs = "medieval_treasury"
    private const val KeyAccess = "access_enc"
    private const val KeyDebtStart = "debt_start"
    private const val KeyNet = "net"
    private const val KeyDebt = "debt"
    private const val KeyUpdated = "updated"
    private const val KeyAccounts = "accounts"
    private const val KeySkipped = "skipped"
    private const val KeySeen = "bank_seen"
    private const val KeyError = "error"
    private const val KeyAlias = "deliverance_treasury"
    // T26 (owner 2026-12-18: money must be quick): SimpleFIN reads a bank about once a day, so every 2 hours picks that up soon
    private const val StaleMs = 2 * 60 * 60 * 1000L
    private const val MaxCallsPerDay = 20
    private const val KeyCalls = "calls"
    private const val RetryMs = 60 * 60 * 1000L

    /** How far back the bank's transactions are read to see which bills are paid. They are looked at and not kept. */
    private const val LookBackDays = 14L

    private val _state = MutableStateFlow(TreasuryState())
    val state: StateFlow<TreasuryState> = _state
    private var loaded = false

    private fun prefs(c: Context) = c.getSharedPreferences(Prefs, Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(c)
        _state.value = TreasuryState(
            connected = p.contains(KeyAccess),
            netWorth = p.getString(KeyNet, null)?.toDoubleOrNull(),
            debt = p.getString(KeyDebt, null)?.toDoubleOrNull(),
            debtStart = p.getString(KeyDebtStart, null)?.toDoubleOrNull(),
            updated = p.getLong(KeyUpdated, 0L),
            accounts = readAccounts(p),
            bankSeen = readSeen(p),
            error = p.getString(KeyError, null),
        )
    }

    /** True when [text] decodes to a SimpleFIN claim address (https). Says nothing about whether it was used. */
    fun looksLikeToken(text: String): Boolean = claimUrl(text) != null

    private fun claimUrl(text: String): String? = try {
        String(Base64.decode(text.trim(), Base64.DEFAULT)).trim().takeIf { it.startsWith("https://") }
    } catch (e: IllegalArgumentException) {
        Log.e("medieval", "treasury: the pasted text is not a token (${e.javaClass.simpleName})")
        null
    }

    private fun readAccounts(p: SharedPreferences): List<TreasuryAccount> {
        val raw = p.getString(KeyAccounts, null) ?: return emptyList()
        val skipped = p.getStringSet(KeySkipped, null).orEmpty()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                val id = o.getString("id")
                TreasuryAccount(id, o.getString("name"), o.getString("bank"), o.getDouble("balance"), id !in skipped, o.optLong("asOf"))
            }
        } catch (e: Exception) {
            Log.e("medieval", "treasury: saved accounts unreadable (${e.javaClass.simpleName})")
            emptyList()
        }
    }

    private fun readSeen(p: SharedPreferences): List<BankSeen>? {
        val raw = p.getString(KeySeen, null) ?: return null
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getJSONObject(it).let { o -> BankSeen(o.getString("name"), o.getString("on")) } }
        } catch (e: Exception) {
            Log.e("medieval", "treasury: saved bank payments unreadable (${e.javaClass.simpleName})")
            null
        }
    }

    /** Ticks an account in or out. The debt quest starts over, since the debt now covers other accounts. */
    fun setCounted(c: Context, id: String, counted: Boolean) {
        load(c)
        val s = _state.value
        val list = s.accounts.map { if (it.id == id) it.copy(counted = counted) else it }
        // accounts the bank left out of the last answer keep their tick as it was
        val skipped = prefs(c).getStringSet(KeySkipped, null).orEmpty() - list.map { it.id }.toSet() +
            list.filter { !it.counted }.map { it.id }
        val debt = list.filter { it.counted && it.balance < 0 }.sumOf { -it.balance }
        val net = list.filter { it.counted }.sumOf { it.balance }
        prefs(c).edit().putStringSet(KeySkipped, skipped)
            .putString(KeyNet, net.toString()).putString(KeyDebt, debt.toString())
            .putString(KeyDebtStart, debt.toString()).apply()
        _state.value = s.copy(netWorth = net, debt = debt, debtStart = debt, accounts = list)
    }

    /** Claims the Setup Token (POST to the decoded claim URL) and saves the Access URL. Returns an error text or null. */
    suspend fun connect(c: Context, setupToken: String): String? = withContext(Dispatchers.IO) {
        try {
            val claimUrl = claimUrl(setupToken) ?: return@withContext "That doesn't look like a SimpleFIN setup token."
            val conn = (URL(claimUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setFixedLengthStreamingMode(0)
                connectTimeout = 15000; readTimeout = 20000
            }
            val code = conn.responseCode
            if (code == 403) return@withContext "This token was already used or doesn't exist. Make a new one on the SimpleFIN site."
            if (code != 200) return@withContext "SimpleFIN answered $code."
            val access = conn.inputStream.bufferedReader().readText().trim()
            prefs(c).edit().putString(KeyAccess, encrypt(access)).remove(KeyDebtStart).apply()
            _state.value = _state.value.copy(connected = true, error = null)
            refresh(c, force = true)
            null
        } catch (e: Exception) {
            Log.e("medieval", "treasury connect failed (${e.javaClass.simpleName})")
            "Could not connect: ${e.javaClass.simpleName}"
        }
    }

    fun disconnect(c: Context) {
        prefs(c).edit().clear().apply()
        _state.value = TreasuryState()
    }

    private val refreshing = Mutex()
    @Volatile private var lastTry = 0L

    /** Fetches balances if the last fetch is older than 2 hours (or [force]); after a failure it waits an hour. */
    suspend fun refresh(c: Context, force: Boolean = false): Unit = withContext(Dispatchers.IO) {
        refreshing.withLock { fetch(c, force) }
    }

    private fun fetch(c: Context, force: Boolean) {
        load(c)
        val p = prefs(c)
        val enc = p.getString(KeyAccess, null) ?: return
        val started = System.currentTimeMillis()
        if (!force && (started - p.getLong(KeyUpdated, 0L) < StaleMs || started - lastTry in 0 until RetryMs)) return
        lastTry = started
        val today = java.time.LocalDate.now().toString()
        val calls = p.getString(KeyCalls, null)?.takeIf { it.startsWith("$today:") }?.substringAfter(':')?.toIntOrNull() ?: 0
        if (!callAllowed(calls)) {
            if (p.getString(KeyAccess, null) == enc) _state.value = _state.value.copy(error = "Checked $MaxCallsPerDay times today, SimpleFIN's daily limit. It checks again tomorrow.")
            return
        }
        p.edit().putString(KeyCalls, "$today:${calls + 1}").apply()
        try {
            val access = URL(decrypt(enc))
            val userInfo = access.userInfo ?: throw IllegalStateException("access URL has no credentials")
            val base = URL(access.protocol, access.host, access.port, access.path.trimEnd('/') + "/accounts?version=2&pending=1&start-date=${started / 1000 - LookBackDays * 86_400}")
            val conn = (base.openConnection() as HttpURLConnection).apply {
                setRequestProperty("Authorization", "Basic " + Base64.encodeToString(userInfo.toByteArray(), Base64.NO_WRAP))
                connectTimeout = 15000; readTimeout = 30000
            }
            val code = conn.responseCode
            if (code != 200) {
                val msg = when (code) { 402 -> "SimpleFIN subscription needs payment"; 403 -> "SimpleFIN access was revoked"; else -> "SimpleFIN answered $code" }
                if (p.getString(KeyAccess, null) == enc) _state.value = _state.value.copy(error = msg)
                return
            }
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val accounts = json.optJSONArray("accounts")
            // the bank's name is in "connections" (protocol 2) or in the account's "org" (protocol 1)
            val banks = mutableMapOf<String, String>()
            json.optJSONArray("connections")?.let { cs ->
                for (i in 0 until cs.length()) cs.optJSONObject(i)?.let { banks[it.optString("conn_id")] = it.optString("name") }
            }
            val skipped = p.getStringSet(KeySkipped, null).orEmpty()
            val list = mutableListOf<TreasuryAccount>()
            val paid = mutableListOf<PaymentSign>()
            for (i in 0 until (accounts?.length() ?: 0)) {
                val a = accounts!!.getJSONObject(i)
                val bal = a.optString("balance").toDoubleOrNull() ?: continue
                paid += paymentSigns(a.optJSONArray("transactions"), started)
                val bank = banks[a.optString("conn_id")] ?: a.optJSONObject("org")?.optString("name").orEmpty()
                val id = a.optString("conn_id") + "/" + a.optString("id")
                val asOf = a.optLong("balance-date").takeIf { it > 0 }?.let { it * 1000 } ?: 0L
                list += TreasuryAccount(id, a.optString("name").ifBlank { "Account ${i + 1}" }, bank, bal, id !in skipped, asOf)
            }
            if (p.getString(KeyAccess, null) != enc) return // disconnected while the answer was on its way
            val net = list.filter { it.counted }.sumOf { it.balance }
            val debt = list.filter { it.counted && it.balance < 0 }.sumOf { -it.balance }
            val saved = JSONArray().also { arr ->
                list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("bank", it.bank).put("balance", it.balance).put("asOf", it.asOf)) }
            }
            val errList = json.optJSONArray("errlist")
            // every message SimpleFIN gives (a bank that needs you to sign in again says so here)
            val err = (0 until (errList?.length() ?: 0)).mapNotNull { errList!!.optJSONObject(it)?.optString("msg") ?: errList.optString(it) }
                .map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n").take(400).ifEmpty { null }
            BillStore.load(c)
            val seen = bankSeen(BillStore.bills.value, paid)
            val seenJson = JSONArray().also { arr -> seen.forEach { arr.put(JSONObject().put("name", it.name).put("on", it.on)) } }
            val start = p.getString(KeyDebtStart, null)?.toDoubleOrNull() ?: debt
            val now = System.currentTimeMillis()
            p.edit().putString(KeyAccounts, saved.toString()).putString(KeyNet, net.toString()).putString(KeyDebt, debt.toString())
                .putString(KeyDebtStart, maxOf(start, debt).toString()).putLong(KeyUpdated, now)
                .putString(KeySeen, seenJson.toString()).putString(KeyError, err).apply()
            _state.value = TreasuryState(true, net, debt, maxOf(start, debt), now, err, list, seen)
            BillWatch.credit(c, paid)
        } catch (e: Exception) {
            Log.e("medieval", "treasury refresh failed (${e.javaClass.simpleName})")
            if (p.getString(KeyAccess, null) == enc) _state.value = _state.value.copy(error = "Could not refresh")
        }
    }

    internal fun callAllowed(callsToday: Int) = callsToday < MaxCallsPerDay

    /** Money that went out, with the words the bank gives it. A pending payment counts: it has been made. */
    internal fun paymentSigns(transactions: JSONArray?, nowMs: Long): List<PaymentSign> =
        (0 until (transactions?.length() ?: 0)).mapNotNull { i ->
            val t = transactions!!.optJSONObject(i) ?: return@mapNotNull null
            val amount = t.optString("amount").toDoubleOrNull()?.takeIf { it < 0 } ?: return@mapNotNull null
            val at = t.optLong("transacted_at").takeIf { it > 0 } ?: t.optLong("posted").takeIf { it > 0 } ?: (nowMs / 1000)
            val words = listOf("payee", "description", "memo").map { t.optString(it) }.filter { it.isNotBlank() }.joinToString(" . ")
            if (isBankCharge(words)) return@mapNotNull null
            PaymentSign(words, Instant.ofEpochSecond(at).atZone(ZoneId.systemDefault()).toLocalDate(), BankHow, -amount)
        }

    /** Interest and fees a bank takes carry its name too, but they pay no bill. */
    private fun isBankCharge(words: String): Boolean =
        plainWords(words).let { t -> listOf(" interest ", " fee ", " fees ", " finance charge ").any { it in t } }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(KeyAlias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(KeyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val out = cipher.iv + cipher.doFinal(plain.toByteArray())
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(enc: String): String {
        val all = Base64.decode(enc, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, all, 0, 12))
        }
        return String(cipher.doFinal(all, 12, all.size - 12))
    }
}
