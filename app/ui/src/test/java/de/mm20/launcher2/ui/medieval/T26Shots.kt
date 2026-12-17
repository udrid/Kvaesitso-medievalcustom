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
import de.mm20.launcher2.oraclebridge.BillStore
import de.mm20.launcher2.ui.launcher.scaffold.LauncherScaffoldState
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
        dialog("dialog-bills") { BillsDialog(billsAhead(BillStore.bills.value, LocalDate.now()), LocalDate.now()) { } }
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
