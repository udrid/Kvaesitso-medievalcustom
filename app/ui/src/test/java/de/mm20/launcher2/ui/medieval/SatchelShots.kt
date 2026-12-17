package de.mm20.launcher2.ui.medieval

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import de.mm20.launcher2.oraclebridge.BillStore
import de.mm20.launcher2.ui.component.preferences.PreferenceCategory
import de.mm20.launcher2.ui.component.preferences.SwitchPreference
import de.mm20.launcher2.weather.Forecast
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/*
 * T26 swipe-up page: pictures and rules. The apps, people, bills and messages are made up, not the owner's.
 * Pictures go to docs/design/shots/T26/. Run: ./gradlew :app:ui:testDebugUnitTest --tests "*SatchelShots*"
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w384dp-h853dp-port-450dpi")
class SatchelShots {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val names = listOf(
        "com.google.android.apps.messaging" to "Messages", "com.samsung.android.dialer" to "Phone",
        "com.google.android.gm" to "Gmail", "com.discord" to "Discord", "com.twitter.android" to "X",
        "com.reddit.frontpage" to "Reddit", "com.spotify.music" to "Spotify", "com.google.android.youtube" to "YouTube",
        "com.sec.android.app.camera" to "Camera", "com.sec.android.app.popupcalculator" to "Calculator",
        "com.sec.android.app.clockpackage" to "Clock", "com.samsung.android.app.notes" to "Samsung Notes",
        "com.android.chrome" to "Chrome", "com.amazon.mShop.android.shopping" to "Amazon",
        "com.paypal.android.p2pmobile" to "PayPal", "com.google.android.apps.maps" to "Maps",
        "com.google.android.calendar" to "Calendar", "com.android.settings" to "Settings", "com.android.vending" to "Play Store",
        "com.example.cards" to "Cards and Castles Deluxe", "com.example.one" to "Zither", "com.example.two" to "Éclair", "com.example.three" to "3 Towers",
    )
    private val apps = names.map { (p, l) -> HubApp(p, l, ApplicationInfo.CATEGORY_UNDEFINED, p.startsWith("com.android.")) }

    /** Made-up icons: odd ones ship a one-colour layer, the others only a coloured picture. */
    private fun icon(i: Int, letter: String): Drawable {
        fun picture(back: Int?, ink: Int) = BitmapDrawable(rule.activity.resources, Bitmap.createBitmap(216, 216, Bitmap.Config.ARGB_8888).also { b ->
            val c = Canvas(b)
            back?.let { c.drawColor(it) }
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = 100f; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
            c.drawText(letter, 108f, 144f, p)
        })
        val colours = listOf(0xFF1565C0, 0xFFE64A19, 0xFFF5F5F5, 0xFF2E7D32).map { it.toInt() }
        val back = colours[i % 4]
        val ink = if (i % 4 == 2) 0xFF333333.toInt() else 0xFFFFFFFF.toInt()
        return if (i % 2 == 1) AdaptiveIconDrawable(ColorDrawable(back), picture(null, ink), picture(null, 0xFF000000.toInt()))
        else AdaptiveIconDrawable(ColorDrawable(back), picture(null, ink))
    }

    @Before fun setUp() {
        Medieval.palette = Palettes.GoldOxblood
        rule.activity.getSharedPreferences("medieval_home", 0).edit().clear().commit()
        rule.activity.getSharedPreferences("medieval_usage", 0).edit().clear().commit()
        val pm = shadowOf(rule.activity.packageManager)
        names.forEachIndexed { i, (p, l) ->
            pm.installPackage(PackageInfo().apply { packageName = p; applicationInfo = ApplicationInfo().apply { packageName = p; name = l } })
            pm.setApplicationIcon(p, icon(i, l.take(1)))
        }
        StarredForTests = {
            listOf("Anna Becker", "Bartholomew Oberhauser", "Cora", "Dmitri").map { Person(it, Uri.parse("content://x/$it"), null, it, emptySet()) }
        }
        val d = LocalDate.now()
        BillStore.replace(rule.activity, JSONArray("""[{"name":"Lantern oil","amount":12,"due":"${d.plusDays(1)}"},{"name":"Stable rent","due":"${d.plusDays(5)}"}]"""))
        fakeHomeFull = true
    }

    @After fun tearDown() {
        Medieval.palette = Palettes.GoldOxblood
        StarredForTests = null
        fakeHomeFull = false
    }

    private fun page(scroll: ScrollState = ScrollState(0)) = show { Box(Modifier.fillMaxSize().leatherPage(0.12f)) { Satchel(apps, 0, scroll, {}, onSearch = {}) } }

    private fun show(content: @Composable () -> Unit) {
        val owner = MedievalShots.FakeOwner()
        rule.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner, LocalDialogInline provides true) {
                MaterialTheme(colorScheme = Deliverance.colorScheme, shapes = Deliverance.shapes, typography = Deliverance.typography, content = content)
            }
        }
    }

    private fun use(vararg label: String) = label.forEachIndexed { i, l ->
        repeat(20 - i) { UsageCounter.bump(rule.activity, names.first { it.second == l }.first) }
    }

    private fun day() = use("Messages", "Reddit", "Spotify", "Cards and Castles Deluxe", "Chrome", "Amazon", "Maps", "PayPal", "Phone")

    private fun letter(c: String): SemanticsNodeInteraction = rule.onNode(hasText(c) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))

    @Test fun satchel() { day(); page(); save("satchel-gold") }

    @Test fun satchelRoyal() { day(); Medieval.palette = Palettes.RoyalSilver; page(); save("satchel-royal") }

    @Test fun satchelBone() { day(); Medieval.palette = Palettes.Bone; page(); save("satchel-bone") }

    @Test fun satchelNew() {
        StarredForTests = { emptyList() }
        BillStore.replace(rule.activity, JSONArray())
        fakeHomeFull = false
        page()
        save("satchel-new-phone")
    }

    @Test @Config(qualifiers = "w360dp-h640dp-port-xhdpi") fun satchelSmall() { day(); page(); save("satchel-360x640") }

    @Test @Config(qualifiers = "w914dp-h411dp-land-420dpi") fun satchelLand() { day(); page(); save("satchel-landscape") }

    /** Slide from C to the next letters: the page follows the thumb, keeps the last letter, and a tap on it goes back to the day. */
    @Test fun slide() {
        day()
        page()
        letter("C").performTouchInput { down(center) }
        rule.onNodeWithText("Calculator").assertIsDisplayed()
        letter("C").performTouchInput { moveBy(Offset(-width * 3f, 0f)) } // far to the left: A
        rule.onNodeWithText("Amazon").assertIsDisplayed()
        letter("C").performTouchInput { up() }
        rule.onNodeWithText("Amazon").assertIsDisplayed()
        letter("C").performTouchInput { down(center); up() }
        save("satchel-letter")
        letter("C").performTouchInput { down(center); up() }
        rule.onNodeWithText("Waiting on you").assertIsDisplayed()
    }

    @Test fun kindAndMenu() {
        day()
        page()
        rule.onNodeWithText("Tools").performClick()
        save("satchel-kind")
        rule.onNodeWithText("Calculator").performTouchInput { longClick() }
        rule.onNodeWithText("Pin to the top").performClick()
        assertEquals(listOf("com.sec.android.app.popupcalculator"), HubPrefs.stars(rule.activity))
    }

    @Test fun movedAppIsKept() {
        HubPrefs.move(rule.activity, "com.example.one", AppCategory.Work)
        page()
        rule.onNodeWithText("Work").performScrollTo().performClick()
        rule.onNodeWithText("Zither").assertIsDisplayed()
    }

    @Test @Config(qualifiers = "w411dp-h700dp-port-420dpi")
    fun timer() {
        show { Box(Modifier.fillMaxSize().leatherPage().padding(16.dp), contentAlignment = Alignment.Center) { TimerDialog { } } }
        save("dialog-timer")
        rule.onNodeWithContentDescription("15 minutes").performClick()
        val sent = shadowOf(rule.activity).nextStartedActivity
        assertEquals(android.provider.AlarmClock.ACTION_SET_TIMER, sent.action)
        assertEquals(900, sent.getIntExtra(android.provider.AlarmClock.EXTRA_LENGTH, 0))
    }

    @Test fun searchLayer() {
        day()
        show { CommandOverlay { } }
        save("search-empty")
    }

    @Test fun settingsLook() {
        show {
            androidx.compose.material3.Surface(color = androidx.compose.ui.graphics.Color.Transparent, contentColor = Book.Ink) { Box(Modifier.fillMaxSize().leatherPage()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PreferenceCategory("Example heading") {
                        SwitchPreference(title = "A switch that is on", summary = "With a line that says what it does", value = true, onValueChanged = {})
                        SwitchPreference(title = "A switch that is off", value = false, onValueChanged = {})
                    }
                    DialogPanel(
                        confirmButton = { Button(onClick = {}) { Text("Do it") } }, dismissButton = { TextButton(onClick = {}) { Text("Not now") } },
                        title = { Text("A question in a dialog") }, text = { Text("The words under it, long enough to run on to a second line of the panel.") },
                    )
                    OutlinedButton(onClick = {}) { Text("Another way") }
                }
            } }
        }
        save("settings-look")
    }

    /** The lock screen and always-on pictures, as the app draws them on the phone. */
    @Test fun lockPictures() {
        fun out(name: String, b: Bitmap) = File(File("../../docs/design/shots/T26").apply { mkdirs() }, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        out("lock-gold", lockPicture(rule.activity, 1080, 2400))
        out("aod-plain", aodPicture(rule.activity, "plain"))
        out("aod-mercury", aodPicture(rule.activity, "mercury"))
        Medieval.palette = Palettes.RoyalSilver
        out("lock-royal", lockPicture(rule.activity, 1080, 2400))
    }

    @Test fun letters() {
        assertEquals(listOf('E', '#', '#', 'Z', '#', 'A'), listOf("Éclair", "3 Towers", "", " zither", "日本", "amazon").map { railLetter(it) })
    }

    @Test fun timeOfDay() {
        val c = rule.activity
        repeat(6) { UsageCounter.bump(c, "all.day", hour = 13) }
        repeat(3) { UsageCounter.bump(c, "morning.paper", hour = 8) }
        assertEquals(listOf("morning.paper", "all.day"), UsageCounter.likely(c, 9))
        assertEquals(listOf("all.day", "morning.paper"), UsageCounter.likely(c, 14))
        // the older lists do not see the new counts
        assertEquals(listOf("all.day", "morning.paper"), UsageCounter.top(c, 9))
        assertEquals(PartOfDay.Night, partOfDay(2))
        assertEquals(PartOfDay.Morning, partOfDay(5))
        assertEquals(PartOfDay.Evening, partOfDay(20))
        assertTrue(ClaudePackage.isClaude() && DuetPackage.isClaude())
    }

    @Test fun rainAhead() {
        val h = 3_600_000L
        fun sky(vararg s: Pair<Int, Int>) = s.map { (at, icon) ->
            Forecast(timestamp = at * h, temperature = 280.0, icon = icon, condition = "x", location = "x", provider = "x", updateTime = 0L)
        }
        assertEquals(Sky.Rain to 12 * h, nextWeather(sky(9 to Forecast.CLEAR, 11 to Forecast.OVERCAST, 12 to Forecast.RAIN), 10 * h))
        assertNull(nextWeather(sky(9 to Forecast.RAIN, 12 to Forecast.SNOW), 10 * h))
        assertNull(nextWeather(sky(9 to Forecast.CLEAR, 30 to Forecast.SNOW), 10 * h))
        assertNull(nextWeather(emptyList(), 10 * h))
    }

    @Test fun kinds() {
        fun cat(p: String, c: Int = -1, sys: Boolean = false) = AppCategories.categoryOf(HubApp(p, "x", c, sys), emptyMap())
        assertEquals(AppCategory.Communication, cat("com.discord"))
        assertEquals(AppCategory.Games, cat("com.supercell.brawlstars"))
        assertEquals(AppCategory.Media, cat("com.unlisted.player", ApplicationInfo.CATEGORY_VIDEO))
        assertEquals(AppCategory.System, cat("com.samsung.unlisted", sys = true))
        assertEquals(AppCategory.Other, cat("com.unlisted.app"))
        assertEquals(AppCategory.Tools, AppCategories.categoryOf(HubApp("com.discord", "x"), mapOf("com.discord" to AppCategory.Tools)))
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("../../docs/design/shots/T26").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("medieval shot: $name ${bmp.width}x${bmp.height}")
    }
}
