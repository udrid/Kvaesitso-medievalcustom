# STATUS (coordinator updates this before stopping)

Updated 2026-10-27. `main` = the owner-verified build including T17 (GitHub Actions runs 40515672489 and 40630571690, all owner steps checked on the phone).

| Task id | Stage | State | Branch | Notes |
|---|---|---|---|---|
| T0-build | 1 | DONE | claude/T0-build | Fork builds in GitHub Actions; signed APK installs; Smart Launcher kept |
| T1-home, T1b-polish | 1 | DONE | claude/T1-home, T1b-polish | Home screen from C5, app name Deliverance, app picker grid with search |
| T3-dispatches | 1 | DONE | claude/T3-dispatches | Notification list, "N unheeded", shield badges |
| T4, T4b, T4c, T8, T10, T16 | 1 | DONE | claude/T4-header ... T16-polish | Per-weekday header, larger clock and weather, weather via Bright Sky, divider clear of weather |
| T5, T5b, T5c | 1 | DONE | claude/T5-pill ... T5c-pill-position | Camera pill (notification icons, Hushed, Bluetooth, Wi-Fi, signal), centred on the hole |
| T6, T11, T13, T14 | 1 | DONE (SUMMON text result with the Claude app NOT yet reported by owner) | claude/T6-summon, T11-command, T13-command-field, T14-layer-content | SUMMON, typing layer, most used apps, starred contacts, 7 chips |
| T7-shields | 1 | DONE | claude/T7-shields | Gold emblems for shields, letter-shield fallback |
| T9, T12, T15 | 1 | DONE | claude/T9-vibe, T12-orb-tune, T15-tweaks | Glass orb, engraved ring, subtle animations with battery gate and Animations setting |
| T17-small | 1 | DONE (owner verified on phone 2026-10-27; merged into main) | claude/T17-small | New-day shimmer, weather line fit, pollers gated |
| S1-landscape | 1 | READY TO PUSH on claude/S1-landscape (compiled locally; landscape Home layout A, standing pill, glide on rotate, typing layer two panes; needs owner OK to push and phone test; header and pill most at risk) | claude/S1-landscape | Not in main yet |
| R1-review | 1 | READY TO PUSH on claude/R1-landscape-fix (landscape bugs 1-5 fixed and seen in PC screenshots; emulator impossible here, Robolectric screenshot tests instead, ops/emulator.md; S2 final check FIX FIRST in tasks/R1-review/review-s2.md, shots docs/design/shots/S2) | claude/R1-landscape-fix | Not in main; replaces S1 landscape layout code |
| S3-assets | 1 | READY TO PUSH (Part 2 built from owner picks 2026-10-27; nothing pushed) | claude/S3-assets | Orb wallpaper, 7 AOD days, SwiftKey picture, icon pack (3 plates, 43 emblems, 108 mapped apps) in iconpack/; owner steps in tasks/S3-assets/testlist.md; whole-phone colour-scheme switch requested as a separate task |
| T24-ai-bridge (+T25 Scroll, T2 Treasury) | 1 | READY TO PUSH (compiled locally; test copy driven over Tailscale; Treasury needs the owner's SimpleFIN sign-up to test) | claude/T24-ai-bridge | Oracle bridge, ADB keep-alive, Claude's Scroll in Dispatches, Treasury via SimpleFIN |
| T26-home-redesign | 3 | CHECK PASS, PUSHED: rounds 2 and 3 (owner approved this batch for push and install 2026-12-16) | claude/T26-home-redesign | Bound Book Home, Treasury paste button + accounts + next bill, leather system wallpaper, FUTO keyboard theme |
| T2-treasury | 1 | built in claude/T24-ai-bridge (waits for SimpleFIN sign-up) | claude/T24-ai-bridge | net worth, quest = pay off debt, hidden until tapped |
| S2-screens | 1 | READY FOR PHONE TEST (Part 2 built, compiled, local commits only) | claude/S2-screens | Deliverance look on results, settings, dialogs, sheets; owner picks: variant B, wax-seal switch, sharp corners. Not pushed; waits for owner approval |
| T19-live-palette | 1 | READY TO PUSH (header recolours live; Robolectric proof; local commits only; needs Opus final check) | claude/t19-live-palette-3e3fb0 | 2-line fix in HeaderSection.kt + T19Shots test |

## Open for the owner
- Report what SUMMON did in the Claude app (opens? new chat? words in the box?).
- After a day: Settings > Battery > Battery usage > Deliverance, tell the coordinator the number.
- Later, owner-started: "carry the design through the whole phone" step (gestures, search look, top swipe).
| S4-colour-scheme | 1 | READY TO PUSH (Part 2 built, compiles; not tested on phone) | claude/S4-colour-scheme | One setting that recolours the whole look (palettes) |

## Monetisation track (owner 2026-10-28)
Own section of the development; list of tasks M1 to M10 in `ops/monetization.md`. All open; the owner goes over the whole list together before any starts.
| S5-gestures-apps | 1 | READY TO PUSH after the Opus check (Part 2 built, compiles, PC pictures looked at; not tested on phone) | claude/s5-gestures-apps-47305e | Swipe-down search off; swipe-up page becomes an apps hub with categories |

| S6-landscape-fill | 2 | READY TO PUSH (option D built, compiles, pictures looked at; not tested on phone; waits for final-check) | claude/s6-landscape-fill-a370fa | Fill the empty space in landscape Home (owner feedback 2026-10-28) |
| T18-contact-alerts | 1 | READY FOR FINAL CHECK (built, compiles, PC pictures looked at; not tested on phone) | claude/T18-contact-alerts | Starred contacts light up (gold halo + red count badge) on message / missed call; cut from claude/integrate-4 |
| T20-corner-setting | 1 | READY TO PUSH (compiles, pictures looked at; not tested on phone) | claude/t20-corner-setting-ad1cdf | Corner style setting (Sharp/Round) for buttons and chips; hide dead Appearance entries |
| S7-seal-welcome | 2 | READY TO PUSH (Part 2 built from owner picks B+C, compiles, Robolectric pictures looked at; not tested on phone; no Opus check unless owner asks) | claude/s7-seal-welcome-5d6384 | Real lock screen stays Samsung's; one-shot welcome when Home appears after unlock |
| A1-aod | 1 | READY FOR FINAL CHECK (8 pictures 1200x900 built, contact sheet looked at; not tested on phone) | claude/a1-aod-e2cf12 | AOD pictures reshaped for Samsung Image clock frame (4:3), pick 2B dim gold |
| T21-aod-in-app | 1 | READY FOR FINAL CHECK (settings page saves AOD pictures to Pictures/Deliverance, opens Display settings; Robolectric looked at; not tested on phone) | claude/t21-aod-in-app-ffb257 | Owner cannot move files: pictures ship inside the app |
| T22-lock-wallpaper | 1 | READY (lock-screen orb button + restore on the renamed page, clock-safe orb picture, mock; Robolectric looked at; not tested on phone) | claude/t22-lock-wallpaper-5cf90f | Needs FLAG_LOCK check on the phone |
| T23-landscape-recent | 1 | READY (landscape Recently used panel under the pennants; Robolectric looked at; not tested on phone) | claude/t23-landscape-recent-438638 | Owner request 2026-10-28; search-result launches not counted |
