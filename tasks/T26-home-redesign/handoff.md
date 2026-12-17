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
