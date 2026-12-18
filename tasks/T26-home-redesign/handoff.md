# T26 Bound Book Home: handoff

Branch `claude/T26-home-redesign`, cut from `claude/T24-ai-bridge` (86794fa36). Owner said "yeah build everything" on
2026-12-16 to: build this Home, push it for the GitHub build, install it, and install FUTO Keyboard with a matching theme.

## What changed
- **Home, portrait** (`BoundBook.kt` plus the portrait branch of each section): leather lit by the orb, thin gold line,
  four brass corners, one dark page for ledger, command line and dispatches, brass app bosses, wax-seal dock, vitals as
  text. Sections are placed straight in 390 x 842 stage units (no 1.08 body any more). Bigger, lighter text.
  Left out of portrait on purpose (as in the picked drawing): day-of-planet line, little weather scene, SUMMON button on
  Home (it is still in the typing layer), app icons in Dispatches, debt quest bar. Dispatches shows 2 lines + "n more".
- **Home, landscape**: same layout as before, now on leather. The quest percentage no longer runs into its label.
- **Orb**: gold letters on a dark band with a brass rim (both orientations). Opens Claude Duet, else the Claude app.
- **Treasury**: "In hand" = counted accounts above zero. Tap when not connected = connect dialog with a one-tap Paste
  button. Long-press = account list with ticks, refresh, disconnect (asks twice; before, one tap disconnected).
  "Next due" = next bill; tap = list. Bills are never in the code: they arrive over the Oracle bridge (`POST /bills`).
- **Wallpaper** (`BookWallpaper.kt`, Settings > Lock screen and always-on display): the leather as the system wallpaper.
  Keeps a copy of the old picture if Android allows it; if not, it says so and wants a second tap.
- **Keyboard theme** `keyboard-theme/Bound-Book-keyboard.zip` for FUTO Keyboard 0.1.30+. Font: IM Fell English (OFL).
- New assets: `medieval_leather.png`, `medieval_wax.png` (greyscale, tinted by the palette), made by `assets/`.

## Checked here
- All `:app:ui` unit tests pass. New `T26Shots`: pictures in five palettes, 411x914, 360x800, 360x640, landscape, empty,
  not connected, long bill name, three dialogs; tests for bill dates, a refused bill list and the token check.

## NOT verified (needs the phone)
- Connecting with a real token, real account names, refresh.
- Duet opening from the orb, and whether it accepts Summon's text.
- The system wallpaper on One UI, including the Recents screen, and whether the old picture can be copied.
- Battery and smoothness. No new animation was added; the full-screen grain layer was removed from Home.
- Why pasting misbehaves elsewhere on the phone. The Paste button only avoids it here.
- The keyboard theme inside FUTO Keyboard.

## Second round (owner, 2026-12-16): no border, rustic instead of clean, living weather, bills that notice payments
- **Border gone**: no gold frame or brass corners; header, shields, Treasury and page use the full width.
- **Materials** (`assets/rustic.html` + `rustic.ps1`, replaces `make.js` and `medieval_leather.png`): greyscale pictures tinted
  by the palette. One whole hide (mirrored where it runs out), a stitched dark hide page, forged shields, a struck coin,
  a beaten ring round the orb, duller wax.
- **Weather**: `SkyWindow.kt`. The woodcut scene is back in portrait (replaces the planet medallion there), moves like before.
  A tap sends a gust and opens "The skies"; touching an hour turns the scene into that hour. All weather kinds have a scene now.
- **Bills** (`BillWatch.kt`, `BillStore.payments`): paid when a payment notice names the bill, or when a SimpleFIN transaction
  (last 14 days, read and not kept) does. Late payments go to the late bill; the same payment seen twice counts once.
  Manual "Paid" and "Undo" in the bill list. New optional fields in `POST /bills`: `also` (payee names), `paidOn`.
- NOT verified: real notices and real bank transactions, the look on the phone, smoothness and battery.

## Third round (owner, 2026-12-16): the whole launcher in this look, a new swipe-up page, one search, Claude only by the orb
- **Headings** are Fell English instead of blackletter (hard to read). The weekday on Home keeps its blackletter.
- **Swipe-up page** (`Satchel.kt`, replaces `AppsHub.kt`): the apps opened most at this part of the day, "Waiting on you"
  (bills, rain or snow ahead, dispatches), people, ten switches. Under the thumb: kinds, a letter rail (touch or slide a
  letter, its apps appear just above), and the page's one search line. Long-press an app: pin, move to another kind, app info.
  The launcher's own search bar and stock widgets no longer show on this page. Counts per part of the day are kept in the same
  private preference file as before and never leave the phone.
- **Search layer**: one search field on leather; before typing, the apps opened last. SUMMON and "Speak to the Oracle" are gone:
  only the orb opens Claude (`Summon.kt` deleted).
- **Icons**: woodcut emblem, else the app's own one-colour icon, else a greyed icon, else a letter (`AppGlyphs.kt`).
- **Everything else**: settings pages, dialogs, sheets, search results, buttons, app picker and all of landscape use the hide,
  thread, shields, coin and wax (`LeatherPage.kt`, `DeliveranceTheme.kt`, `MedievalButtons.kt`).
- **Lock screen and always-on** (`LockPictures.kt`): drawn on the phone by the same code as Home's orb and leather, in the chosen
  palette; the nine finished picture files are gone from the APK. Always-on files have new names, so older ones stay in Gallery.
- The Timer switch uses `com.android.alarm.permission.SET_ALARM`, which the app already had.
- NOT verified: all of this on the phone, the Timer and switches on One UI, smoothness of the letter rail, always-on burn-in.
- Build 38 was put on the phone and taken off again within minutes: the launcher showed "you've locked yourself out", because it only
  knew pages with the launcher's own search bar. `ScaffoldComponent.offersSearch` + `LockedOutTest` fix that. Pictures do not cover the scaffold.
- Seen on the phone with build 39 and fixed for build 40: the launcher's unseen search bar still took touches at the top of the swipe-up
  page (opened the old search); Home from the search line went back to the page instead of Home; app results had flat boxes and coloured icons;
  switch and list rows were a different red from the rest; the Wi-Fi switch could not read its state (ACCESS_WIFI_STATE, a normal permission);
  the weather scene showed the sun at night with the German weather service (its icon name now decides); ledger title sat too close to its rows.
- Seen on the phone with build 40: Home pressed after typing in the search layer landed on the old search page in most tries. The hidden
  bar took the cursor when the layer's field went away. Fixed after build 40 (`searchBarCanFocus`, `HiddenBarFocusTest`, 161 tests pass);
  NOT yet seen on the phone, and needs the final check before a push.
- Treasury accuracy (owner 2026-12-18, the bank number stayed the same for two days): each account's SimpleFIN `balance-date` is kept;
  Home says "As of <day>" when the bank itself has not been read for 30 hours. All SimpleFIN error messages are kept and shown in the
  accounts window with a line on signing in again. Bills paid (list `paidOn` + new `paidAmount`, or a mark with an exact amount)
  come off "In hand" (label "After bills") until the bank's transactions name them, for at most 10 days (`goingOut`, `TreasuryAccuracyTest`).
  NOT verified on the phone or with the real SimpleFIN answer.
- Ledger (owner 2026-12-18: it showed a paid bill and nothing could be tapped): calendar reminders to pay a bill that is paid are left out
  (`reminderPaid`, `LedgerRemindersTest`); a line opens its event (bill reminders open the bills list), the heading and "Nothing ahead"
  open the calendar at today. The same in "Waiting on you". NOT verified on the phone.
- Owner 2026-12-18: a tap must open the real thing, not another launcher menu. Bills get `payUrl` (https only) and `payApp`
  (package); a bill tap (Next due, Waiting on you, a bill reminder in the ledger) opens the company's app or pay page, the bills list only
  when the list has neither (long press on Next due still opens the list). Reminder matching needs the bill's `also` names; 10-day window.
