# T26 final check, rounds 2 and 3: PASS (459a0b0c3)

Read 2026-12-17, only this last diff. The last should-fix is closed: any payment or `paidOn` within 10 days for any bill the
payment names now stops it, whatever its source, so the same payment read again cannot move on to a second bill. The tests
cover the re-read bank line, `paidOn` and a later payment. Suite: 156 run, 0 failed (the coordinator's run, not repeated here).

Nits left, none holds the push:
- A bill marked by hand 11 to 14 days after it was paid is outside the 10 days, so the bank's old line could still mark another
  due bill with that payee. "Undo" puts it right.
- Two real payments to one payee within 10 days: the second bill needs a tap on "Paid" (on purpose).
- "Recently used" with apps in it has not been seen in its new spacing.

Still only the phone can show: the letter rail against Samsung's back gesture, smoothness, real notices and bank lines, the
switches and Timer, the lock picture and its copy, always-on.

---
# Earlier re-check, kept for the record
# T26 re-check of the fixes (d7e3467e2): FIX FIRST, one item left

Read 2026-12-17 in the main checkout. No build, no phone. The test results are the coordinator's, not run here.

## Should fix
1. `BillWatch.kt:97-101`: the SAME payment, read again, still marks the second bill of one payee. The echo check only looks at
   other sources (`p.how != sign.how`), but the bank's last 14 days come back with every refresh (about every 6 hours), and
   notices still on the phone are read again when the launcher restarts. First read: bill One is paid. Second read of the same
   line: One is skipped as an echo, so Two is marked. Certain from the code; it needs two bills that share a payee name, with the
   second due no more than 21 days after the payment and an amount that fits. It was there before this commit too; the first check missed it.
   A bill's own `paidOn` has the same gap: the line for a payment already in the list can mark the other bill.
   Fix: drop `p.how != sign.how &&`, and also return null when any named bill's `paidOn` is within the 10 days. A real second
   payment to that payee within 10 days then needs a tap on "Paid", which is the safe side.
   Test: credit the same bank sign twice with two same-payee bills; only one may be paid. The line "a second notice of its own
   does pay the other one" in `onePaymentNeverPaysTwoBills` has to change to null.

## The fixes that hold
- Lock picture: a copy is made unless it is still our orb; without a copy a second tap is needed; a refused restore keeps the copy;
  the copy goes through a temp file; set and restore cannot overlap, even after leaving the page. The busy flag is always released.
- Email then bank marks one bill only. Interest and fee lines are skipped; card purchases still count (deliberate).
- The picked letter clears on close, Home and stop. "Waiting on you" refreshes on return. First icons load off the main thread.
- Ribbons are clean and the forecast clears its stitching (seen in home-landscape.png). Claude is out of "Recently used".
- Buttons: the hide fills the whole button, at least 44 units high, and that whole area takes the touch.
- Undone records stay; the double permission is gone; the notes and testlist are updated.

## Not seen
- The new "Recently used" spacing with apps in it: the current picture shows the empty panel.

---
# T26 final check, rounds 2 and 3: FIX FIRST

Checked 2026-12-16: a126701e1..80d8349c4 (d8931832d, 80d8349c4), in a separate worktree. No emulator, no phone.
Paths without a folder are in `app/ui/src/main/java/de/mm20/launcher2/ui/medieval/`. No crash found. All fixes go to the original thread.

## Should fix before the push
1. `MedievalAod.kt:167-185`, `MedievalLockWallpaper.kt:29-100`: the old lock picture can be lost.
   a. No busy state, and the work now runs off the screen's thread. "Set the orb", then "Put my old wallpaper back" while
      it draws: restore puts the picture back and deletes the copy, then the orb is set over it. Certain from the code.
      Fix: a `busy` flag that disables every button on the page (as in `BookWallpaperButtons`), plus one lock round set and restore.
   b. `:86-93` restore ignores `setStream`'s result; 0 means refused, yet the copy is deleted and success is reported.
      Certain. Fix: keep the copy and say so when the id is 0 (as in `restoreHomeWallpaper`). Older code.
   c. `:30, :59-71` a picture chosen after the first copy is replaced with no copy and no warning; and when the copy fails
      the owner is told only after the picture is gone. Certain from the code; what Android 13 hands over is from memory.
      Fix: the home wallpaper's pattern (remember our id, copy again if it differs, ask for a second tap).
2. `BillWatch.kt:95-104`: one payment can mark two bills. Two bills with the same payee: the email marks the first, the
   bank's line next day is an echo only for the first, so it marks the second. Reproduced in a test.
   Fix: if a payment within 10 days from ANOTHER source (`how`) was credited to any bill this sign also names, return null.
3. `TreasuryData.kt:238-245`: every negative line counts as a payment, also on card and loan accounts. "EXAMPLE BANK INTEREST
   CHARGE" of 31 marked an about-40 bill as paid (reproduced). How often a bank writes it so is not known.
   Fix: skip lines with "interest", "fee" or "finance charge", and accounts with a negative balance.
4. `Satchel.kt:154-156`: the picked letter or kind is never cleared when the page closes; the scaffold keeps the page
   alive beside Home. Letter, open an app, Home, swipe up: still that letter, not the day. Reproduced for the page itself
   (stop and resume); the scaffold part is read from the code. Fix: clear `pick` on ON_STOP and from `WidgetsComponent.onDismiss`.
5. `MedievalParts.kt:146-151`: landscape Home: the panel's edge and stitching run through the words on every red ribbon
   (`medievalFrame` draws over its content). Seen in home-landscape.png. Fix: draw the Ribbon in an outer Box, after the framed one.
   Same picture: "Recently used" names and forecast temperatures sit on the bottom stitching; make those panels about 6 units taller
   or move the content up.
6. `RecentApps.kt:51-55`: landscape "Recently used" does not leave Claude out, and the orb's own tap counts as an opening,
   so Claude gets a second button. Certain. Fix: `.filter { !it.isClaude() }` before the label lookup.

## Nits
- `MedievalButtons.kt:63`: full-width buttons paint the hide only behind the words. Seen. Fix: draw it on the button's own modifier, clipped to its shape.
- `Satchel.kt:276`: "Waiting on you" is not recomputed with time; ended events and past rain can stay. Fix: add `tick` to the keys.
- `Satchel.kt:134` + `ShieldEmblems.kt:212`: the first 8 icons can be decoded on the main thread. Load those before setting `apps`.
- `AppGlyphs.kt:37-38`: an updated icon, or one that failed once, stays until the launcher restarts.
- `BillWatch.kt:149`: marking by hand deletes the "undone" record. Keep entries with `undone`.
- `AndroidManifest.xml:10-11`: SET_ALARM was already there (line 13). The merge only warns. Drop the new lines; the handoff's "New permission" is wrong.
- `ops/monetization.md:24` still names SUMMON and `Summon.kt`.

## Checked and fine
- 154 `:app:ui` tests, 0 failures. The app's debug manifest merges. The full APK was not built; lint was not run.
- Pictures: Home (5 palettes, 360x640, 360x800, landscape), satchel (3 palettes, 360x640, font 1.3 and 1.5, landscape
  640x360), dialogs, lock, always-on. Nothing overlaps apart from 5; long words end in "...".
- Rail: touches are consumed, so the page swipe should not start. Lock is released on close, stop, back and Home (read in code).
- Old usage counts still read; the new keys are kept out of the older lists. SET_TIMER opens with the right length.
- `rememberPicture` holds only untinted greys in a density-free folder, so palette or screen changes cannot show a wrong one.
- Bill logs hold no names, amounts or notice text. No personal data or secrets found in the diff.

## Not verified (phone only)
Rail against Samsung's edge-back gesture, smoothness, real notices and bank lines, Timer/Alarm/switches on One UI, lock picture and its
copy on Android 13, always-on. The testlist has no "should NOT happen" step for rounds 2-3 and no step for putting the old lock picture back.

---
# Round 1 (already on the phone)

# T26 final check: PASS (after re-check)

Re-checked 2026-12-16: only the uncommitted fixes on top of 3109d7f90. No blocker and no should-fix remains.
This PASS covers the checkout as it is now, so the fixes must be in the commit that gets pushed, including the new file
`keyboard-theme/OFL-imfellenglish.txt`. Amend 3109d7f90 rather than adding a commit: the old `brief.md` is still in it.

## Re-check of each fix (read in the code)
- 1a holds: the copy is skipped only while the wallpaper id is still the leather's. A newer picture is copied again through a
  temp file, or the second tap is asked for. Leather set without a copy: no restore button, and no false claim of one.
- 1b holds: Android 13+ without all-files access always gets the warning. 1c holds: id 0 keeps the saved picture.
- 2 holds: an answer that arrives after Disconnect is dropped, errors included; Disconnect is off during a manual refresh.
  The lock is released on every early return; connecting waits for a running refresh instead of clashing with it.
- 3 holds: both log lines carry only the error type. 4 holds: both files are excluded in all three sections; the XML parses.
- 5 holds: refresh runs on each return to Home, with the 6 hour limit and a 10 minute wait after a try. Old or failed data
  reads "As of ...". 6 holds: 84 units of room, enough for every name measured. 7 holds in the checkout.
- Nits done: double tap, password keyboard, clipboard, kept ticks, empty and NaN amounts, "No forecast".
- Keyboard theme: the files inside the zip match the ones beside it; the licence matches the one in `docs/licenses`. Version 2
  changes only rounding and two key colours.

## Nits left (none needs to hold the push)
- `TreasuryData.kt:178`: if SimpleFIN keeps refusing, a retry every 10 minutes could pass its limit of about 24 calls a day.
- `medieval_home_wallpaper` preferences are still backed up; an id from another phone means nothing. Exclude it too.
- `/bills` with a NaN amount is refused, but the message still talks about name and date.
- Landscape does not mark old money the way portrait does.
- Left on purpose: small touch heights, the wax picture decode.

## Build after the fixes
- Reported by the coordinator, not run here: 141 `:app:ui` tests, 0 failures. The app module itself (backup XML) was not built.

Phone list step 10 can go ahead. He should expect the "tap again" warning there, unless the app has all-files access.

---
# First review (before the fixes, kept for the record)

Commit 3109d7f90 against 86794fa36, checked 2026-12-16. No emulator and no phone. Paths without a folder are in
`app/ui/src/main/java/de/mm20/launcher2/ui/medieval/`.

## Blocker
1. `BookWallpaper.kt:45-58, 92, 112-117`: the old home wallpaper can be lost while the app says it was kept.
   a. `:46` any existing backup counts as "kept". Leather, then a new picture chosen in Samsung settings, then leather
      again: the new picture is overwritten with no warning, and "Put my old picture back" restores the older one. Certain.
      Fix: save the id `setBitmap` returns; if `wm.getWallpaperId(FLAG_SYSTEM)` differs next time, copy again (temp file,
      then rename). If that copy fails, ask for the second tap.
   b. `:48` on Android 13 an app without all-files access can be handed the DEFAULT wallpaper instead of the owner's,
      or a SecurityException. The first case is stored as "your old picture". About 85% sure: lint says this call needs all-files access; what Android
      13 returns without it is from memory. Fix: on SDK 33+ without `Environment.isExternalStorageManager()`, return false
      (existing second-tap warning).
   c. `:114-116` `setStream` returns 0 on failure; the code ignores it, deletes the only backup and reports success.
      Certain from the code. Fix: delete only when the id is not 0, otherwise report failure.

## Should fix
2. `TreasuryData.kt:160-211`: Refresh, then Disconnect before it answers: the refresh writes the accounts back and shows
   "connected" again; names and balances stay saved. Certain. Fix: before saving (line 195 on), stop if
   `p.getString(KeyAccess, null) != enc`; also disable Disconnect while busy.
3. `TreasuryData.kt:149, 208`: the whole exception is logged. An org.json parse error can contain the response text (bank
   names, balances), and a bad address error can contain the access address. Old lines, but account names are new here.
   About 90% sure. Fix: log `e.javaClass.simpleName` only.
4. `app/app/src/main/res/xml/full_backup_rules.xml` and `data_extraction_rules.xml`: all shared preferences go to Android
   cloud backup and device transfer. That now includes plain account names, balances (`medieval_treasury.xml`) and bills
   (`oracle_bills.xml`). After a restore the Keystore key is missing, so Treasury says connected but can never refresh.
   Certain from the rules. Fix: exclude both files in all three sections.
5. `TreasuryPanel.kt:113`, `:60-65`: balances refresh only when the panel is first composed, so Home left open can show
   days-old money, and a failed refresh is not shown on Home once accounts exist. The trigger is old, "In hand" is new.
   About 85% sure. Fix: also call `refresh` on ON_RESUME (the 6 hour limit stays) and mark the total when `t.error` is set
   or the data is over a day old.
6. `Dispatches.kt` `BookDispatchRow` (name column, 74 wide minus 6): 68 units at size 18. Measured with the real font:
   Facebook, Instagram, YouTube, WhatsApp and Messenger are about 70-78 wide and get cut; Messages is borderline. The test
   pictures only use "app1". About 80% sure. Fix: width 90.
7. `tasks/T26-home-redesign/brief.md:12` names the owner's business site in a PUBLIC repo. The first name is already public
   in older files. Certain. Fix: say "on another project" and amend the commit before pushing, so it is not in history.

## Nits
- `TreasuryAccounts.kt:65`: two very fast taps could claim the one-time token twice; start onClick with `if (busy) return`.
- `TreasuryAccounts.kt:92`: the token field should use `KeyboardType.Password` so the keyboard does not learn it.
- `TreasuryAccounts.kt:80-91`: the spent token stays on the clipboard.
- `TreasuryData.kt:124`: an account missing from one refresh loses its "unticked" state if another is ticked then.
- `BillStore.kt:43-44, 63`: amount "NaN" updates the screen, then throws before saving; `"amount": null` is refused with the
  wrong message. Use `isNull` and `require(isFinite())`.
- `BoundBook.kt:202`: the wax sheet (792x198) is decoded four times on the main thread; decode once in `Dock`.
- `HeaderSection.kt`: "No weather here" (about 90 wide) runs into the medallion; "Set up weather" just touches it.
- Touch heights in units: dispatch rows 29, calendar permission line 25, weather set-up 22, command line 40 (rule: 44).
- `keyboard-theme/Bound-Book-keyboard.zip`: add `docs/licenses/fonts/OFL-imfellenglish.txt`; the font licence asks for it.

## Looked at and fine
- Token: shown as dots, never logged by the paste code, not in saved state; a used token gets a clear message.
- "In hand" = ticked accounts above zero; the test picture shows $1,000.00, which matches its made-up data.
- `/bills` sits behind the same Tailscale and secret check as every other route; a bad date changes nothing.
- Wallpaper work runs off the main thread, one screen-size bitmap, errors logged with "medieval", only FLAG_SYSTEM used.
- No new endless animation; the ring light still follows the motion gate. Leather tile is 512x512.
- `LocalDialogInline` is false by default and only `T26Shots.kt` sets it.
- No manifest, permission or dependency change. Searches of the text diff found no bank, email, token, IP address or private
  path. Committed PNGs carry no text metadata; the zip holds only the theme, leather picture and font.
- All 14 pictures opened: nothing cut off or overlapping. Sampled portrait text is about 7:1 or better against the typical
  background in all five palettes; landscape labels 5:1 or better, except "DAY OF MERCURY" at 4.1:1.

## Build
- `:services:oracle-bridge:testDebugUnitTest` exited 0 (the module has no tests, so this shows it compiles).
- `:app:ui:lintDebug` exited 0, but the module is set never to fail on lint: 51 errors, 109 warnings in the whole module.
  In T26 code: `BookWallpaper.kt:48` needs all-files access to read the wallpaper (supports 1b); `:102` and `:114` are about
  SET_WALLPAPER, which the app manifest does declare; `TreasuryPanel.kt:51` "remember must not return Unit" (style, an old habit here).
- `:app:ui` unit tests: reported as passed by the thread, not run again here.

## Not verified
- Everything in the handoff's list: real token, Duet, Samsung wallpaper and Recents, smoothness, FUTO Keyboard.
- Gesture-bar insets (pictures use a 48 dp bar), 130% font (Home fixes its font scale at 1; dialogs not pictured with it),
  filled app bosses and count dots, real vitals, other weekdays.
- Whether Samsung leaves the lock screen alone when it has no picture of its own.

- `keyboard-theme/theme.txt` and the zip changed in the checkout during this check (not by this check; reviewed in the re-check).

## Owner's phone list
Steps 1-9 and 11 read well. Step 10 was on hold until finding 1 was fixed (now fixed). No owner design questions.

## Build 40 (phone fixes)
PASS at 2ca317a5e (second look after three fixes: Home from the search layer, badges on app results, old-red rows). Nit on double shading fixed after it.
