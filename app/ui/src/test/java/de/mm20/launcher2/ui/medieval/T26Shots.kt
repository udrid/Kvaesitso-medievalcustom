package de.mm20.launcher2.ui.medieval

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.DisplayCutoutCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import de.mm20.launcher2.oraclebridge.Bill
import de.mm20.launcher2.oraclebridge.BillPayment
import de.mm20.launcher2.oraclebridge.BillStore
import de.mm20.launcher2.ui.launcher.scaffold.LauncherScaffoldState
import de.mm20.launcher2.weather.Forecast
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/*
 * T26 Bound Book: Home pictures (all names, bills and money below are made up) and the bill-date rules.
 * Pictures go to docs/design/shots/T26/. Run: ./gradlew :app:ui:testDebugUnitTest --tests "*T26Shots*"
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class T26Shots {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val made = TreasuryState(
        connected = true, netWorth = 900.0, debt = 100.0, debtStart = 200.0, updated = 1_760_000_000_000L,
        accounts = listOf(
            TreasuryAccount("a/1", "Everyday Checking", "Example Bank", 1000.0),
            TreasuryAccount("a/2", "Savings", "Example Bank", 250.5, counted = false),
            TreasuryAccount("b/1", "A credit card with a rather long name", "Second Example Union", -100.0),
        ),
    )

    @Suppress("UNCHECKED_CAST")
    private fun treasury(s: TreasuryState) {
        TreasuryData.load(rule.activity)
        val f = TreasuryData::class.java.getDeclaredField("_state").apply { isAccessible = true }
        (f.get(TreasuryData) as MutableStateFlow<TreasuryState>).value = s
    }

    private fun bills(name: String = "Lantern oil") {
        val d = LocalDate.now()
        BillStore.replace(
            rule.activity,
            JSONArray("""[{"name":"$name","amount":12,"about":true,"due":"${d.plusDays(3)}"},{"name":"Stable rent","amount":345.67,"due":"${d.plusDays(16)}","monthly":true}]"""),
        )
    }


    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun gold() { treasury(made); bills(); home("home-gold", full = true) }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun revealed() { treasury(made); bills("A bill with a very long name"); home("home-revealed", full = true) { rule.onNodeWithText("••••").performClick() } }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun quiet() { treasury(TreasuryState()); BillStore.replace(rule.activity, JSONArray()); home("home-quiet-not-connected") }

    @Test @Config(qualifiers = "w360dp-h800dp-port-480dpi")
    fun narrow() { treasury(made); bills(); home("home-360x800", full = true, navDp = 48) }

    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi")
    fun small() { treasury(made); bills(); home("home-360x640", full = true) }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun ember() { treasury(made); bills(); home("home-ember", Palettes.Ember, full = true) }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun verdigris() { treasury(made); bills(); home("home-verdigris", Palettes.Verdigris, full = true) }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun bone() { treasury(made); bills(); home("home-bone", Palettes.Bone, full = true) }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun royal() { treasury(made); bills(); home("home-royal", Palettes.RoyalSilver, full = true) }

    @Test @Config(qualifiers = "w914dp-h411dp-land-420dpi")
    fun landscape() { treasury(made); bills(); home("home-landscape", full = true, land = true) }

    @Test @Config(qualifiers = "w411dp-h700dp-port-420dpi")
    fun connectDialog() = dialog("dialog-connect") { TreasuryConnectDialog { } }

    @Test @Config(qualifiers = "w411dp-h700dp-port-420dpi")
    fun accountsDialog() = dialog("dialog-accounts") { TreasuryAccountsDialog(made) { } }

    @Test @Config(qualifiers = "w411dp-h700dp-port-420dpi")
    fun billsDialog() {
        bills()
        dialog("dialog-bills") { BillsDialog(
                BillStore.bills.value + Bill("Moat upkeep", 30.0, false, LocalDate.now().minusDays(2).toString(), true),
                listOf(BillPayment("Candle guild", "2026-12-20", LocalDate.now().toString(), "Seen in a notice")), LocalDate.now(),
            ) { } }
    }

    @Test @Config(qualifiers = "w411dp-h914dp-port-420dpi")
    fun wallpaper() {
        Medieval.palette = Palettes.GoldOxblood
        save("wallpaper", leatherPicture(rule.activity, 1080, 2400))
    }

    @Test
    fun billDates() {
        val today = LocalDate.of(2026, 12, 16)
        val list = listOf(
            Bill("once, gone", 1.0, false, "2026-12-11", false),
            Bill("monthly, gone", 2.0, false, "2026-12-13", true),
            Bill("today", 3.0, false, "2026-12-16", false),
            Bill("end of month", 4.0, false, "2026-08-31", true),
            Bill("monthly, ahead", 5.0, false, "2027-02-08", true),
        )
        assertEquals(
            listOf("today 2026-12-16", "end of month 2026-12-31", "monthly, gone 2027-01-13", "monthly, ahead 2027-02-08"),
            billsAhead(list, today).map { "${it.bill.name} ${it.day}" },
        )
        // a bill on the 31st falls on the last day of a short month and goes back to the 31st after it
        assertEquals(LocalDate.of(2027, 2, 28), billsAhead(list.subList(3, 4), LocalDate.of(2027, 2, 1)).single().day)
        assertEquals(LocalDate.of(2027, 3, 31), billsAhead(list.subList(3, 4), LocalDate.of(2027, 3, 1)).single().day)
        assertEquals("today", dueWhen(today, today))
        assertEquals("Saturday", dueWhen(LocalDate.of(2026, 12, 19), today))
        assertEquals("Dec 23", dueWhen(LocalDate.of(2026, 12, 23), today))
        assertEquals("~$12", billAmount(Bill("x", 12.0, true, "2026-12-16", false)))
        assertEquals("$12.50", billAmount(Bill("x", 12.5, false, "2026-12-16", false)))
    }

    @Test @Config(qualifiers = "w411dp-h700dp-port-420dpi")
    fun skyDialog() {
        val now = java.time.ZonedDateTime.now()
        val hours = listOf(Forecast.SNOW, Forecast.THUNDERSTORM, Forecast.RAIN, Forecast.CLEAR, Forecast.FOG, Forecast.MOSTLY_CLOUDY)
            .mapIndexed { i, icon ->
                Forecast(
                    timestamp = now.plusHours(i.toLong()).toInstant().toEpochMilli(), temperature = 280.0 + i, icon = icon,
                    condition = "Made-up sky $i", location = "X", provider = "X", updateTime = 0L,
                )
            }
        dialog("dialog-sky") { SkyDialog(hours[0], hours, now) { } }
    }

    private val today = LocalDate.of(2026, 12, 16)
    private fun sign(words: String, on: LocalDate = today, amount: Double? = null) = PaymentSign(words, on, "Seen in a notice", amount)
    private fun paidDay(bills: List<Bill>, sign: PaymentSign, paid: List<BillPayment> = emptyList()) = creditFor(bills, paid, sign)?.let { "${it.name} ${it.due}" }

    @Test
    fun paymentWords() {
        listOf(
            "Example Electric . Thank You for Your Payment . Thank you for scheduling your payment for 12/16. Amount Due: $10.00",
            "Payment Verification . Thank you for scheduling a payment for your Example Gas account",
            "Example Host Payment Confirmation . This is a payment receipt for Invoice 1",
            "The City of Example Payment Received",
        ).forEach { assertTrue(it, saysPaid(it)) }
        listOf(
            "Example Homes - Rent Payment Reminder . your rent payment is due on December 1st",
            "We were unable to process your recent payment. . Your payment did not process.",
            "Urgent: Payment Needed to Avoid Shut Off . Make a payment TODAY",
            "Your Payment is Past Due", "Reminder: Your Bill is Ready", "These stocks get paid every time", "Did you pay the water?",
        ).forEach { assertFalse(it, saysPaid(it)) }
    }

    @Test
    fun paymentFindsItsBill() {
        val electric = Bill("E&L", 100.0, true, "2026-12-21", true)
        val water = Bill("Water", 90.0, true, "2026-12-19", true, also = listOf("Example City Utilities"))
        val rent = Bill("Rent", 500.0, false, "2027-01-01", true)
        val all = listOf(electric, water, rent)
        assertEquals("E&L 2026-12-21", paidDay(all, sign("E&L . Thank you")))
        // a name that is part of another word is not the bill, and a bill with its own payee names ignores its plain name
        assertEquals(null, paidDay(all, sign("Parental . thank you")))
        assertEquals(null, paidDay(all, sign("Sparkling water . payment received")))
        assertEquals("Water 2026-12-19", paidDay(all, sign("EXAMPLE CITY UTILITIES 0042")))
        // the bank's amount has to fit
        assertEquals(null, paidDay(all, sign("rent", today.plusDays(10), 12.0)))
        assertEquals("Rent 2027-01-01", paidDay(all, sign("rent", today.plusDays(10), 500.0)))
        // too far ahead of its date
        assertEquals(null, paidDay(listOf(electric.copy(due = "2027-01-21")), sign("E&L")))
        // paid late: it pays the bill that is late, not the next one
        assertEquals("E&L 2026-12-21", paidDay(all, sign("E&L", LocalDate.of(2027, 1, 4))))
        // the bank shows the same payment three days after the notice: nothing new
        val paid = listOf(BillPayment("E&L", "2026-12-21", "2026-12-16", "Seen in a notice"))
        assertEquals(null, paidDay(all, sign("E&L", today.plusDays(3)), paid))
        assertEquals(null, paidDay(all, sign("E&L", today.plusDays(3)), paid.map { it.copy(undone = true) }))
        assertEquals(null, paidDay(listOf(electric.copy(paidOn = "2026-12-16")), sign("E&L", today.plusDays(2))))
        assertEquals("E&L 2027-01-21", paidDay(all, sign("E&L", LocalDate.of(2027, 1, 19)), paid))
        // two bills with the same payee: the one whose date is nearest
        val two = listOf(Bill("Mine", 9.0, false, "2026-12-23", true, listOf("Cloud")), Bill("Theirs", 9.0, false, "2027-01-05", true, listOf("Cloud")))
        assertEquals("Mine 2026-12-23", paidDay(two, sign("Cloud", LocalDate.of(2026, 12, 23), 9.0)))
        assertEquals("Theirs 2027-01-05", paidDay(two, sign("Cloud", LocalDate.of(2027, 1, 5), 9.0), listOf(BillPayment("Mine", "2026-12-23", "2026-12-23", "x"))))
    }

    @Test
    fun onePaymentNeverPaysTwoBills() {
        val d = LocalDate.of(2026, 10, 10)
        val two = listOf("One", "Two").map { Bill(it, 40.0, false, d.toString(), true, also = listOf("Guild of Lamps")) }
        val first = creditFor(two, emptyList(), PaymentSign("Guild of Lamps", d, "Seen in a notice"))!!
        assertEquals(null, creditFor(two, listOf(first), PaymentSign("GUILD OF LAMPS", d.plusDays(1), "Seen at your bank", 40.0)))
        // the bank's list is read again at every refresh
        val line = PaymentSign("GUILD OF LAMPS", d.plusDays(1), "Seen at your bank", 40.0)
        assertEquals(null, creditFor(two, listOf(creditFor(two, emptyList(), line)!!), line))
        // a payment the laptop already reported for one of them
        assertEquals(null, creditFor(listOf(two[0].copy(paidOn = d.toString()), two[1]), emptyList(), line))
        // the next month's payment counts again
        assertEquals("Two", creditFor(two, listOf(first), PaymentSign("Guild of Lamps", d.plusDays(15), "Seen in a notice"))?.name)
    }

    @Test
    fun bankChargesPayNothing() {
        val list = JSONArray("""[{"amount":"-31","description":"GUILD OF LAMPS INTEREST CHARGE"},{"amount":"-5","description":"Late fee"},{"amount":"-40","description":"GUILD OF LAMPS"}]""")
        assertEquals(listOf(40.0), TreasuryData.paymentSigns(list, 1_700_000_000_000L).map { it.amount })
    }

    @Test
    fun paidBillMovesOn() {
        val b = listOf(Bill("A", 1.0, false, "2026-12-21", true), Bill("Once", 1.0, false, "2026-12-20", false))
        val paid = listOf(BillPayment("A", "2026-12-21", "2026-12-16", "x"), BillPayment("Once", "2026-12-20", "2026-12-16", "x"))
        assertEquals(listOf("A 2027-01-21"), billsAhead(b, today, paid).map { "${it.bill.name} ${it.day}" })
        assertEquals(2, billsAhead(b, today, paid.map { it.copy(undone = true) }).size)
        assertEquals(listOf("Once"), billsMissed(b, LocalDate.of(2026, 12, 24), paid.take(1)).map { it.bill.name })
    }

    @Test
    fun bankTransactions() {
        val at = java.time.LocalDate.of(2026, 12, 15).atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toEpochSecond()
        val signs = TreasuryData.paymentSigns(
            JSONArray("""[{"amount":"-12.50","posted":0,"transacted_at":$at,"description":"EXAMPLE CO","payee":"Example"},{"amount":"40.00","posted":$at,"description":"PAY IN"},{"amount":"-3","posted":0,"pending":true,"description":"Later"}]"""),
            (at + 86_400) * 1000,
        )
        assertEquals(listOf("Example . EXAMPLE CO 2026-12-15 12.5", "Later 2026-12-16 3.0"), signs.map { "${it.words} ${it.on} ${it.amount}" })
        assertTrue(TreasuryData.paymentSigns(null, 0L).isEmpty())
    }

    @Test
    fun markAndUndo() {
        BillStore.replace(rule.activity, JSONArray("""[{"name":"Moat","due":"$today","also":["Moat Co"],"paidOn":"2026-11-16"}]"""))
        val bill = BillStore.bills.value.single()
        assertEquals(listOf("Moat Co"), bill.also)
        BillStore.updatePayments(rule.activity) { emptyList() }
        BillWatch.credit(rule.activity, listOf(sign("Moat Co"), sign("Moat Co", today.plusDays(2))))
        val seen = BillStore.payments.value.single()
        BillWatch.undo(rule.activity, seen)
        assertTrue(BillStore.payments.value.single().undone)
        BillWatch.mark(rule.activity, bill, today, today)
        assertTrue(isPaid(BillStore.payments.value, bill, today))
        BillWatch.undo(rule.activity, BillStore.payments.value.single { !it.undone })
        // the undone notice is still remembered, so it cannot mark the bill again
        assertTrue(BillStore.payments.value.single().undone)
        BillWatch.credit(rule.activity, listOf(sign("Moat Co")))
        assertFalse(isPaid(BillStore.payments.value, bill, today))
    }

    @Test
    fun oldMoneySaysItsDate() {
        val now = java.time.LocalDateTime.of(2026, 12, 16, 21, 0)
        fun at(t: java.time.LocalDateTime) = t.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val fresh = made.copy(updated = at(now.minusHours(3)), error = null)
        org.junit.Assert.assertEquals("In hand", inHandLabel(fresh, now))
        org.junit.Assert.assertEquals("As of 6:00 PM", inHandLabel(fresh.copy(error = "Could not refresh"), now))
        org.junit.Assert.assertEquals("As of Dec 13", inHandLabel(fresh.copy(updated = at(now.minusDays(3))), now))
    }

    @Test
    fun badBillChangesNothing() {
        BillStore.replace(rule.activity, JSONArray("""[{"name":"Kept","due":"2026-12-20"}]"""))
        val refused = try {
            BillStore.replace(rule.activity, JSONArray("""[{"name":"Bad","due":"soon"}]"""))
            false
        } catch (e: Exception) {
            true
        }
        assertTrue(refused)
        assertEquals("Kept", BillStore.bills.value.single().name)
    }

    @Test
    fun tokenCheck() {
        val ok = android.util.Base64.encodeToString("https://example.org/claim/x".toByteArray(), android.util.Base64.NO_WRAP)
        assertTrue(TreasuryData.looksLikeToken(" $ok\n"))
        assertFalse(TreasuryData.looksLikeToken("hello there"))
        assertFalse(TreasuryData.looksLikeToken(android.util.Base64.encodeToString("http://example.org".toByteArray(), 0)))
    }

    private fun dialog(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        Medieval.palette = Palettes.GoldOxblood
        rule.mainClock.autoAdvance = false
        rule.setContent {
            androidx.compose.material3.MaterialTheme(androidx.compose.material3.darkColorScheme()) {
                CompositionLocalProvider(LocalDialogInline provides true) {
                    Box(Modifier.fillMaxSize().background(Medieval.Ink).padding(12.dp), contentAlignment = Alignment.Center) { content() }
                }
            }
        }
        rule.mainClock.advanceTimeBy(500)
        save(name, rule.onRoot().captureToImage().asAndroidBitmap())
    }

    private fun home(name: String, palette: Palette = Palettes.GoldOxblood, full: Boolean = false, land: Boolean = false, navDp: Int = 48, act: () -> Unit = {}) {
        fakeHomeFull = full
        writePalette(rule.activity, palette)
        val owner = MedievalShots.FakeOwner()
        rule.mainClock.autoAdvance = false
        val activity = rule.activity
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        rule.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                MedievalHomeComponent.Component(Modifier.fillMaxSize(), PaddingValues(), mockk<LauncherScaffoldState>(relaxed = true))
            }
        }
        val root = activity.window.decorView
        val (w, h) = root.width to root.height
        val d = activity.resources.displayMetrics.density
        val nav = (navDp * d).toInt()
        val cut = (32 * d).toInt()
        val navInsets = if (land) Insets.of(0, 0, nav, 0) else Insets.of(0, 0, 0, nav)
        val safe = if (land) Rect(cut, 0, 0, 0) else Rect(0, cut, 0, 0)
        val hole = if (land) Rect(0, h / 2 - 45, cut, h / 2 + 45) else Rect(w / 2 - 45, 0, w / 2 + 45, cut)
        val status = if (land) Insets.NONE else Insets.of(0, cut, 0, 0)
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), navInsets)
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars(), navInsets)
            .setInsets(WindowInsetsCompat.Type.statusBars(), status)
            .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars(), status)
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(safe))
            .setDisplayCutout(DisplayCutoutCompat(safe, listOf(hole)))
            .build()
        rule.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(root, insets) }
        rule.mainClock.advanceTimeBy(1500)
        act()
        rule.mainClock.advanceTimeBy(500)
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x553060FF }
        if (land) c.drawRect((w - nav).toFloat(), 0f, w.toFloat(), h.toFloat(), p) else c.drawRect(0f, (h - nav).toFloat(), w.toFloat(), h.toFloat(), p)
        p.color = 0xAAFF2020.toInt()
        c.drawCircle(hole.exactCenterX(), hole.exactCenterY(), 22f, p)
        save(name, bmp)
    }

    private fun save(name: String, bmp: Bitmap) {
        val dir = File("../../docs/design/shots/T26").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("medieval shot: $name ${bmp.width}x${bmp.height}")
    }
}
