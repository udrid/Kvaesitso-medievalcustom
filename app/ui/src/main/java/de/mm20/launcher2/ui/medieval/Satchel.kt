package de.mm20.launcher2.ui.medieval

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import de.mm20.launcher2.notifications.Notification
import de.mm20.launcher2.oraclebridge.BillStore
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.weather.Forecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/*
 * The satchel (T26, owner 2026-12-16: "think outside the box on this swipe up screen"): everything a thumb can want,
 * on one page. Above: the apps usually opened at this time of day, what is waiting, people, and the phone's switches.
 * Below, sewn to the bottom edge where the thumb is: the kinds of app, a rail of letters to slide across (the apps of
 * the letter under the thumb show at once, nothing is typed), and the only search line of the page.
 */

/** Screenshot tests put a fixed list of apps here (the test phone has none). */
internal var HubAppsForTests: (() -> List<HubApp>)? = null

/** What the upper part shows instead of the day: the apps of one letter or of one kind. */
internal sealed interface Pick {
    data class Letter(val c: Char) : Pick
    data class Kind(val kind: AppCategory) : Pick
}

/** The letter an app is filed under; digits and signs go under '#'. */
internal fun railLetter(label: String): Char =
    Normalizer.normalize(label.trim(), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** One line under "Waiting on you". [go] null means there is nothing to open. */
internal class Waiting(val lead: String, val text: String, val urgent: Boolean = false, val go: (() -> Unit)? = null)

/** The next change to rain, snow or a storm within [hours], as (sky, time); null when it is already falling or nothing comes. */
internal fun nextWeather(hourly: List<Forecast>, now: Long, hours: Int = 12): Pair<Sky, Long>? {
    fun wet(f: Forecast) = skyOf(f)?.takeIf { it == Sky.Rain || it == Sky.Snow || it == Sky.Storm }
    val current = hourly.lastOrNull { it.timestamp <= now } ?: hourly.firstOrNull() ?: return null
    if (wet(current) != null) return null
    val next = hourly.firstOrNull { it.timestamp > now && it.timestamp <= now + hours * 3_600_000L && wet(it) != null } ?: return null
    return wet(next)?.let { it to next.timestamp }
}

/** The page wired to the phone. [closed] counts how often it was swiped away; [onLock] holds the launcher's swipes while the search layer is open. */
@Composable
internal fun SatchelPage(modifier: Modifier, scroll: ScrollState, closed: Int = 0, onLock: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    var apps by remember { mutableStateOf<List<HubApp>>(emptyList()) }
    LaunchedEffect(tick) {
        val found = HubAppsForTests?.invoke() ?: withContext(Dispatchers.Default) {
            AppGlyphs.retryMissing()
            // the marks shown first are read here, not while the page is drawn
            (HubPrefs.stars(context) + UsageCounter.likely(context, LocalTime.now().hour)).distinct().take(10)
                .forEach { if (ShieldEmblems.forPackage(it) == null) AppGlyphs.get(context, it) }
            AppCategories.installed(context)
        }
        apps = found
        // ready before the thumb gets to a letter
        if (HubAppsForTests == null) withContext(Dispatchers.Default) {
            found.forEach { if (ShieldEmblems.forPackage(it.packageName) == null) AppGlyphs.get(context, it.packageName) }
        }
    }
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(searching) { onLock(searching) }
    CompositionLocalProvider(LocalMotion provides rememberMotion()) {
        Box(modifier.fillMaxSize().leatherPage(dim = 0.12f)) {
            Satchel(apps, tick, scroll, onChanged = { tick++ }, closed = closed) { searching = true }
            AnimatedVisibility(searching, enter = fadeIn(tween(120)), exit = fadeOut(tween(100))) {
                CommandOverlay { searching = false }
            }
        }
    }
}

@Composable
internal fun Satchel(apps: List<HubApp>, tick: Int, scroll: ScrollState, onChanged: () -> Unit, closed: Int = 0, onSearch: () -> Unit) {
    var pick by remember { mutableStateOf<Pick?>(null) }
    BackHandler(pick != null) { pick = null }
    HomePressed.Listen { pick = null }
    // the page stays alive beside Home, so it goes back to the day whenever it is left
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { pick = null }
    LaunchedEffect(closed) { pick = null }
    LaunchedEffect(pick) { scroll.scrollTo(0) }
    val byLetter = remember(apps) { apps.groupBy { railLetter(it.label) }.mapValues { (_, l) -> l.sortedBy { it.label.lowercase() } } }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility.only(WindowInsetsSides.Top))
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
    ) {
        val land = maxWidth > maxHeight
        val upper: @Composable (Modifier) -> Unit = { m ->
            BoxWithConstraints(m) {
                // the apps of a letter or a kind sit at the bottom, next to the thumb that asked for them
                Column(
                    Modifier.verticalScroll(scroll).heightIn(min = maxHeight).padding(horizontal = 10.dp).padding(top = 10.dp, bottom = 12.dp),
                    verticalArrangement = if (pick != null && !land) Arrangement.Bottom else Arrangement.Top,
                ) {
                    TheDay(apps, byLetter, pick, tick, if (land) 5 else 4, onChanged)
                }
                if (scroll.canScrollForward) Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(18.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)))),
                )
            }
        }
        val lower: @Composable (Modifier) -> Unit = { m ->
            Rail(m, apps, byLetter.keys, pick, tick, land, onPick = { pick = it }, onSearch = { pick = null; onSearch() })
        }
        if (land) Row(Modifier.fillMaxSize()) {
            upper(Modifier.weight(1.1f).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) { lower(Modifier.padding(8.dp)) }
        } else Column(Modifier.fillMaxSize()) {
            upper(Modifier.weight(1f).fillMaxWidth())
            lower(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp))
        }
    }
}

// ---- The upper part -------------------------------------------------------------------------

@Composable
private fun TheDay(
    apps: List<HubApp>, byLetter: Map<Char, List<HubApp>>, pick: Pick?, tick: Int, columns: Int, onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val vm: MedievalHomeVM = viewModel()
    var revision by remember { mutableIntStateOf(0) }
    val moved = remember(tick, revision) { HubPrefs.moved(context) }
    val stars = remember(tick, revision) { HubPrefs.stars(context) }
    val all by vm.notifications.collectAsState()
    val dispatches = remember(all) { all.asDispatches() }
    val counts = remember(dispatches) { dispatches.groupingBy { it.packageName }.eachCount() }

    @Composable
    fun Grid(list: List<HubApp>) = list.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            row.forEach { app ->
                SatchelCell(app, counts[app.packageName] ?: 0, app.packageName in stars, moved, Modifier.weight(1f)) { revision++ }
            }
            repeat(columns - row.size) { Box(Modifier.weight(1f)) }
        }
    }

    if (pick != null) {
        val (title, list) = when (pick) {
            is Pick.Letter -> (if (pick.c == '#') "Numbers" else pick.c.toString()) to byLetter[pick.c].orEmpty()
            is Pick.Kind -> pick.kind.title to AppCategories.group(apps, moved)[pick.kind].orEmpty()
        }
        SatchelHeading(title, big = pick is Pick.Letter && pick.c != '#')
        if (list.isEmpty()) MText("No apps here", 18f, Book.Sub, Modifier.padding(horizontal = 10.dp), shadow = BookShadow) else Grid(list)
        return
    }

    // pinned apps first, then what is usually opened at this time of day
    val hour = remember(tick) { LocalTime.now().hour }
    val ranked by viewModel<CommandLayerVM>().rankedPackages.collectAsState()
    val likely = remember(tick, revision, stars, apps, ranked) {
        val known = apps.associateBy { it.packageName }
        val habits = (UsageCounter.likely(context, hour) + ranked).filter { !it.isClaude() }
        (stars + habits).distinct().mapNotNull { known[it] }.take(2 * columns)
    }
    if (likely.isNotEmpty()) {
        SatchelHeading(partOfDay(hour).title)
        Grid(likely)
    }
    val waiting = rememberWaiting(vm, dispatches, tick)
    SatchelHeading("Waiting on you")
    if (waiting.isEmpty()) MText("Nothing. All is well.", 18f, Book.Sub, Modifier.padding(horizontal = 10.dp), shadow = BookShadow)
    waiting.forEach { w ->
        Row(
            Modifier.fillMaxWidth().then(if (w.go != null) Modifier.clickable(onClick = w.go) else Modifier).padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MText(w.lead, 18f, if (w.urgent) lerp(Medieval.Ember, Color.White, 0.3f) else Book.Gold, Modifier.width(96.dp).padding(end = 8.dp), shadow = BookShadow)
            MText(w.text, 18f, Book.Ink, Modifier.weight(1f), shadow = BookShadow)
        }
    }
    Box(Modifier.height(14.dp))
    People(tick)
    Box(Modifier.height(16.dp))
    var timer by remember { mutableStateOf(false) }
    Studs(tick, onTimer = { timer = true }, onChanged = onChanged)
    if (timer) TimerDialog { timer = false }
}

@Composable
private fun SatchelHeading(text: String, big: Boolean = false) =
    MText(text, if (big) 40f else 24f, Book.Gold, Modifier.padding(start = 10.dp, top = 2.dp, bottom = 6.dp), shadow = BookShadow)

/** Bills due within a week (or gone by unpaid), the next event, rain on its way, and messages by app. */
@Composable
private fun rememberWaiting(vm: MedievalHomeVM, dispatches: List<Notification>, tick: Int): List<Waiting> {
    val context = LocalContext.current
    remember(context) { BillStore.load(context) }
    val bills by BillStore.bills.collectAsState()
    val payments by BillStore.payments.collectAsState()
    var showBills by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val events = vm.events
    val hourly = vm.hourly
    if (showBills) BillsDialog(bills, payments, today) { showBills = false }
    return remember(dispatches, bills, payments, today, events, hourly, tick) {
        val now = System.currentTimeMillis()
        buildList {
            billsMissed(bills, today, payments).take(1).forEach {
                add(Waiting("Bill", "No payment seen for ${it.bill.name}", urgent = true) { if (!openBillPay(context, it.bill)) showBills = true })
            }
            billsAhead(bills, today, payments).filter { it.day <= today.plusDays(7) }.take(2).forEach {
                add(Waiting("Bill", "${it.bill.name}${if (it.bill.name.endsWith("renews")) "" else " is due"} ${dueWhen(it.day, today)}", urgent = it.day <= today.plusDays(1)) { if (!openBillPay(context, it.bill)) showBills = true })
            }
            events.firstOrNull {
                it.endTime >= now && (it.startTime ?: it.endTime) < now + 48 * 3_600_000L &&
                    !reminderPaid(bills, payments, it.label + " " + it.description.orEmpty(), eventDay(it), today)
            }?.let { e ->
                val bill = billOfReminder(bills, e.label + " " + e.description.orEmpty())
                add(Waiting(timeLabel(context, e).ifEmpty { "Event" }, e.label) {
                    if (bill == null) openEvent(context, e) else if (!openBillPay(context, bill)) showBills = true
                })
            }
            nextWeather(hourly, now)?.let { (sky, at) ->
                val what = when (sky) {
                    Sky.Snow -> "Snow"
                    Sky.Storm -> "A storm"
                    else -> "Rain"
                }
                add(Waiting("Sky", "$what around ${clock(at)}"))
            }
            dispatches.groupBy { it.packageName }.values.take(2).forEach { l ->
                val more = if (l.size > 1) " (${l.size})" else ""
                add(Waiting(senderName(context, l.first().packageName) + more, l.first().dispatchLine()) { openDispatch(context, l.first()) })
            }
        }
    }
}

private fun clock(at: Long): String = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("h a"))

/** An app with its long-press menu: pin, move to another kind, app info. */
@Composable
private fun SatchelCell(app: HubApp, count: Int, pinned: Boolean, moved: Map<String, AppCategory>, modifier: Modifier, onEdit: () -> Unit) {
    val context = LocalContext.current
    var menu by remember(app.packageName) { mutableStateOf(false) }
    var moving by remember(app.packageName) { mutableStateOf(false) }
    Box(modifier) {
        AppCell(app.packageName, Modifier.fillMaxWidth(), app.label, count) { menu = true; moving = false }
        if (menu) DropdownMenu(
            expanded = true,
            onDismissRequest = { menu = false },
            containerColor = Medieval.Ink,
            shadowElevation = 0.dp,
            modifier = Modifier.medievalPanelBackground().medievalFrame(),
        ) {
            if (!moving) {
                SatchelMenuItem(if (pinned) "Unpin from the top" else "Pin to the top") {
                    HubPrefs.setStar(context, app.packageName, !pinned)
                    menu = false
                    onEdit()
                }
                SatchelMenuItem("Move to another kind") { moving = true }
                SatchelMenuItem("App info") {
                    menu = false
                    launchSafely(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.packageName}")), "app info")
                }
            } else {
                val current = AppCategories.categoryOf(app, moved)
                fun move(to: AppCategory?) {
                    HubPrefs.move(context, app.packageName, to)
                    menu = false
                    onEdit()
                }
                AppCategory.entries.forEach { c -> SatchelMenuItem(c.title, lit = c == current) { move(c) } }
                if (moved.containsKey(app.packageName)) SatchelMenuItem("Let the launcher choose") { move(null) }
            }
        }
    }
}

@Composable
private fun SatchelMenuItem(text: String, lit: Boolean = false, onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(text, style = TextStyle(fontFamily = Medieval.FellEnglish, fontSize = 18.sp, color = if (lit) Book.Gold else Book.Ink)) },
    onClick = onClick,
)

/** A timer in two taps. The clock app does the counting. */
@Composable
internal fun TimerDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val coin = rememberPicture(R.drawable.rustic_coin)
    fun start(minutes: Int) {
        onClose()
        launchSafely(
            context,
            Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60).putExtra(AlarmClock.EXTRA_SKIP_UI, true),
            "a timer",
        )
    }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("Cancel") } },
        dismissButton = {
            TextButton(onClick = { onClose(); launchSafely(context, Intent(AlarmClock.ACTION_SHOW_TIMERS), "timers") }) { Text("Other") }
        },
        title = { Text("How many minutes?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(listOf(1, 3, 5, 10), listOf(15, 20, 30, 60)).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        row.forEach { m ->
                            Box(
                                Modifier.size(58.dp).drawBehind { material(coin, ironCoin) }
                                    .clickable(role = Role.Button) { start(m) }
                                    .semantics { contentDescription = "$m minutes" },
                                contentAlignment = Alignment.Center,
                            ) { MText(m.toString(), 20f, Book.Ink, font = Medieval.Cinzel, bold = true) }
                        }
                    }
                }
            }
        },
    )
}

// ---- The lower part: kinds, letters, search ---------------------------------------------------

private val RailLetters = ('A'..'Z') + '#'
private const val RailColumns = 9

@Composable
private fun Rail(
    modifier: Modifier, apps: List<HubApp>, present: Set<Char>, pick: Pick?, tick: Int, land: Boolean,
    onPick: (Pick?) -> Unit, onSearch: () -> Unit,
) {
    val context = LocalContext.current
    val kinds = remember(apps, tick, pick) { AppCategories.group(apps, HubPrefs.moved(context)).keys.toList() }
    Column(
        modifier.fillMaxWidth().medievalPanelBackground().medievalFrame().padding(start = 12.dp, end = 12.dp, top = 11.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (land) 6.dp else 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            kinds.forEach { k ->
                val on = (pick as? Pick.Kind)?.kind == k
                Column(
                    Modifier.width(61.dp)
                        .clickable(role = Role.Tab) { onPick(if (on) null else Pick.Kind(k)) }
                        .semantics { selected = on }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SvgIcon(KindGlyphs.getValue(k), 22f, if (on) Book.Ink else Book.Gold)
                    MText(k.short, 14f, if (on) Book.Ink else Book.Sub, align = TextAlign.Center)
                }
            }
        }
        Letters(present, (pick as? Pick.Letter)?.c, if (land) 34f else 36f) { onPick(it?.let(Pick::Letter)) }
        Row(
            Modifier.fillMaxWidth().height(46.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Black.copy(alpha = 0.3f))), RoundedCornerShape(4.dp))
                .clickable(role = Role.Button, onClick = onSearch)
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SvgIcon(MedievalIcons.Lens, 21f, Book.Gold, strokeWidth = 1.8f)
            MText(SearchHint, 18f, Book.Sub, Modifier.padding(start = 11.dp), italic = true)
        }
    }
}

internal const val SearchHint = "Search apps, people, the web"

/** Three rows of letters. Sliding a thumb over them shows each letter's apps; letting go keeps them; a tap on the lit letter closes it. */
@Composable
private fun Letters(present: Set<Char>, lit: Char?, rowHeight: Float, onPick: (Char?) -> Unit) {
    val view = LocalView.current
    val nowLit by rememberUpdatedState(lit)
    val here by rememberUpdatedState(present)
    val send by rememberUpdatedState(onPick)
    Column(
        Modifier.fillMaxWidth().pointerInput(Unit) {
            fun at(p: Offset): Char? {
                val col = (p.x / (size.width / RailColumns.toFloat())).toInt().coerceIn(0, RailColumns - 1)
                val row = (p.y / (size.height / 3f)).toInt().coerceIn(0, 2)
                return RailLetters.getOrNull(row * RailColumns + col)?.takeIf { it in here }
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                val before = nowLit
                val first = at(down.position)
                var last = first
                var slid = false
                if (first != null && first != before) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    send(first)
                }
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        change.consume()
                        break
                    }
                    if (change.positionChanged()) change.consume()
                    val c = at(change.position)
                    if (c != null && c != last) {
                        slid = true
                        last = c
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        send(c)
                    }
                }
                if (!slid && first != null && first == before) send(null)
            }
        },
    ) {
        RailLetters.chunked(RailColumns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(rowHeight.dp)) {
                row.forEach { c ->
                    val on = c == lit
                    val has = c in present
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                selected = on
                                if (has) onClick("Show apps") { send(if (nowLit == c) null else c); true }
                            }
                            .drawBehind {
                                if (on) drawCircle(
                                    Brush.radialGradient(listOf(Book.Wax, lerp(Book.Wax, Color.Black, 0.45f))),
                                    radius = size.height * 0.52f,
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        MText(
                            c.toString(), if (on) 22f else 18.5f,
                            when {
                                on -> Book.Ink
                                has -> Book.Gold
                                else -> Book.Sub.copy(alpha = 0.22f)
                            },
                            font = Medieval.Cinzel, bold = true,
                        )
                    }
                }
            }
        }
    }
}

private val AppCategory.short get() = when (this) {
    AppCategory.Communication -> "Talk"
    AppCategory.Media -> "Media"
    AppCategory.Shopping -> "Shops"
    AppCategory.Finance -> "Money"
    AppCategory.Travel -> "Travel"
    else -> title
}

private val KindGlyphs = mapOf(
    AppCategory.Communication to listOf("M3.5 6h17v12h-17z", "M3.5 6.5l8.5 6.2 8.5-6.2"),
    AppCategory.Social to listOf("M3 14c3-1 5-3 6-6 2 1 4 1 6 0l5 3-4 1c0 4-3 7-8 7H6l2-3-5-2z"),
    AppCategory.Media to listOf(svgCircle(9f, 15f, 5f), "M12.5 11.5L20 4M18 3l3 3"),
    AppCategory.Games to listOf("M12 3v14M8 14h8M12 17v4"),
    AppCategory.Tools to listOf(svgCircle(12f, 12f, 3f), "M12 3v3M12 18v3M3 12h3M18 12h3M5.6 5.6l2.1 2.1M16.3 16.3l2.1 2.1M18.4 5.6l-2.1 2.1M7.7 16.3l-2.1 2.1"),
    AppCategory.Shopping to listOf("M5 8h14l-1 12H6z", "M9 8V6a3 3 0 0 1 6 0v2"),
    AppCategory.Finance to listOf(svgCircle(12f, 12f, 8f), svgCircle(12f, 12f, 4f)),
    AppCategory.Travel to listOf(svgCircle(12f, 12f, 9f), "M12 5.2l1.8 5 5 1.8-5 1.8-1.8 5-1.8-5-5-1.8 5-1.8z"),
    AppCategory.Work to listOf("M6 6.5h12v11H6z", "M3.6 6.2a1.4 1.4 0 0 1 2.8 0v11.6a1.4 1.4 0 0 1-2.8 0z", "M17.6 6.2a1.4 1.4 0 0 1 2.8 0v11.6a1.4 1.4 0 0 1-2.8 0z"),
    AppCategory.System to listOf("M6 21V8l2-2V3h2v2h4V3h2v3l2 2v13z", "M10 21v-5h4v5"),
    AppCategory.Other to listOf(svgCircle(7f, 12f, 1.6f), svgCircle(12f, 12f, 1.6f), svgCircle(17f, 12f, 1.6f)),
)
