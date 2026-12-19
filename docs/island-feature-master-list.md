# Dynamic Island — Feature Master List + Testing Plan
**Date:** 2026-12-19 · **Device:** TB375FC / SM-X940, Android 17, One UI 9.0 port · **Current build:** IslandProto v0.52 installed 2026-12-19 ~12:34 +03 (Batch1-2 repo features, screenshot evidence island-batch1-2-v0.52.png, hands-on verdict owed)
**Rule (mukto, 2026-12-19):** stop iterating blind. Every feature below is listed once, with its source, exact acceptance test, perf budget and evidence required. A feature is **done only when its test passes on tablet with evidence** — screenshot/video checked then deleted (privacy), CPU/PSS measured, gggy ok/not in Review Loop doc. Fix one item at a time, mukto verdict before next.

## Sources consolidated
- **mukto locked UX** (2026-12-18/19): native ROM, exact centering, Now Bar hills wave, adaptive colour, tap/outside/drag gestures, idle hidden, real activities only, Maps progress, pure-black toggle, no perf hit.
- **Repos (clean-room ideas only):** SmartIsland (GPL-3.0, ~30 events/per-event switches), DynamicNow (closed, One UI 9 feel), Atoll `Fuwni/dynamic-island-windows` (MIT, glass/spring/waveform/priority; extras default-OFF), sampple-korea/dynamicisland (MIT, surface map only).
- **Repo audit 2026-12-19** (`island-repo-audit-2026-12-19.md`): ajitpal `dynamic-island-android` (MIT — preview/reply, system glimpses, three-at-once +N, no-double-popup, polite/accessible), Islandify `bughunter11/Islandify` (MIT — reply keyboard + own actions, message bubbles, per-activity/per-app switches, delivery/ride, QS tile, settings backup), Arnav Island (**licence not verified** — honest connection state / unavailable≠invented only; PC bridge rejected). One fetched page flagged injection: not followed, nothing downloaded. No code/assets copied from any repo.
- **Videos:** youtu.be/70pGhT5a5gk (style/animation/app-open), mukto Now Bar + QS media + drag videos, One UI 9.5 leak style.
- **gggy fail lists** (Review Loop doc 00:23, 01:20, 07:37–07:40, 2026-12-19): ghosting, duplicates, defaults ON, YouTube hijack, fake drag zones, evidence per claim, packet texts.

## Global perf / quality gates (every feature, every build)
| Gate | Budget | Test |
|---|---|---|
| Island CPU settled (media+Maps live) | ≤1% (v0.30/31 measured 0–0.3%) | `dumpsys cpuinfo` 2 samples 60s apart, both apps live |
| PSS, settings closed | ≤60MB target (49.8MB v0.27; 107MB v0.31 was settings-retained; re-measured 50.0MB v0.32, 54.2MB v0.34) | `dumpsys meminfo app.islandproto` settings closed, media+Maps live |
| Jank QS/Recents/Home | ≤5% janky, p99 ≤90ms, GPU p99 ≤10ms | `dumpsys gfxinfo` reset → cycle → read |
| Prime pin | policy7 min 400MHz idle, boosts self-release ≤6s | sysfs sample 90×1s during app-switch |
| No thrash | identical updates = 0 renders; wave invalidate only when media visible | log/render counter + CPU gate |
| Crash | 0 fatal/AndroidRuntime island, SystemUI same pid | logcat buffer check |
| Battery | settled drain island-on ≈ off (recheck owed) | 30min screen-on idle A/B, %/h |
| Evidence | photo/video per state, checked then deleted; no claim without it | attach in report, delete after |

## Features

### A. Core shell
| # | Feature (source) | Acceptance test | v0.31 status |
|---|---|---|---|
| A1 | Native ROM priv-app + 1 SystemUI chip patch, no Vector/LSPosed (mukto) | Clean flash, toggle ON, no duplicate capsule, no modules | **ROM pending** — prototype overlay only |
| A2 | Extra Features master toggle, OFF = true stock (mukto/gggy) | OFF→stock capsule back, reboot persists; ON→island | ROM pending; proto settings only |
| A3 | Exact top-centre pill, portrait+landscape (mukto) | Screenshot both orientations, centre offset ≤2dp, status icons intact | Partial — landscape seen, portrait evidence owed |
| A4 | Small second bubble, vertically centred (9.5/mukto) | Media+Maps live, bubble beside pill centred, tap cycles | Verified v0.30/31 screenshot |
| A5 | Idle hidden completely, no clock (mukto) | Stop all activities → window GONE, screenshot empty status area | Verified source+live |
| A6 | Own/system notices excluded (mukto/gggy) | Overlay notice, FGS, SystemUI notices never appear 10min soak | Verified v0.21+ |
| A7 | Frosted / pure-black toggle (mukto/gggy) | Glass OFF = pure black card, no tint/blur; ON = frosted adaptive | v0.31 fixed, hands-on owed |
| A8 | Per-event switches (SmartIsland/mukto) | Each source off→its activity never shows; on→shows | Partial — proto toggles, ROM Extra Features pending |
| A9 | Atoll extras default OFF: character, wide pill (gggy) | Fresh install + upgrade prefs: both OFF | Verified v0.29 migration |
| A10 | Settings UI tablet-correct, real version label (mukto) | Centred ≤640dp column, version = package version | Verified v0.28 |

### B. Media
| # | Feature | Acceptance test | v0.31 |
|---|---|---|---|
| B1 | Compact pill: album+title+thin bottom hills wave, NO prev/next (mukto) | Play track, screenshot pill, wave visible not covering text | Partial — wave visibility hands-on owed |
| B2 | Expanded: adaptive frozen-blur bg (mukto) | Expand, bg = album colour, text contrast ≥4.5:1 | Partial |
| B3 | Pixel wavy seek: filled hills to ring thumb, no straight line (mukto/gggy) | Screenshot mid-track, filled portion = position, drag seek works | v0.29 fixed, seek-drag evidence owed |
| B4 | Bottom hills wave kept + position-reactive, frozen paused (mukto/gggy) | Playing wave moves with position; pause→frozen; no control overlap | v0.29, evidence owed |
| B5 | Controls in card only: prev/play/next (mukto) | Each button acts on session, pill has none | Partial |
| B6 | Adaptive colour transition on track change (mukto video) | Skip track, 450–900ms smooth tint, no flash | Partial |
| B7 | Wave perf: 30fps throttle, only when visible (gggy/perf) | CPU gate with Maps pinned + media bubble | Verified v0.30 0–0.3% |

| B8 | Foreground media hides (mukto 2026-12-19): own app open = no pill/bubble, background = returns | YouTube open→no island; HOME→pill returns; reopen→hides ≤~1s, window 1x1 no invisible touch block | **Verified v0.34** UsageStats ACTIVITY_RESUMED 1s poll only with media session, Usage access granted on tablet; screenshot FG no pill, BG pill, FG again 1x1; PSS 54.2MB. ROM: privileged task listener, no user grant |

### C. Navigation / progress
| # | Feature | Acceptance test | v0.31 |
|---|---|---|---|
| C1 | Maps nav pill: arrow chip, distance, street (mukto) | Live nav, pill text = Maps instruction, arrow visible | Verified v0.31 |
| C2 | Maps expanded: real route progress bar + ETA (mukto) | Bar fill = EXTRA_PROGRESS/MAX (live 1%), ETA shown, never fake-full | Verified v0.31 screenshot |
| C3 | Maps pinned priority, media bubble-only, hysteresis (lag fix) | YouTube+Maps 5min, no focus fight, CPU gate | Verified v0.30 |
| C4 | Generic progress (downloads), indeterminate = no bar | Download file, bar tracks %; indeterminate no bar | **Verified v0.32** IDM-style % in text (no EXTRA_PROGRESS): peek 344×66dp once → compact 220×38dp icon+title+%+bar at 70%, updates do not re-peek, clears on removal; CPU 0.0%, PSS 50.0MB |
| C5 | Tap card opens Maps; Exit navigation action works | Tap→Maps foreground; Exit→nav ends, pill clears | Partial |

### D. Activities (iOS set)
| # | Feature | Acceptance test | v0.31 |
|---|---|---|---|
| D1 | Timer/stopwatch chronometer pill+card pause/resume | Samsung Clock timer, pill counts, card actions work | v0.37 verified live 2026-12-19: Samsung Clock category=null, detected via channel/chronometer-tag (stopwatch FGS no longer dropped); timer pill counts down (9:52→9:15), stopwatch counts up matching stock (3:00 vs 3:00.41), expanded timer card Ends/progress/Cancel/Pause shown; Pause/Lap tap-through + pause/resume state owed hands-on |
| D2 | Call: incoming/ongoing, duration, end action, green accent | Real call, pill+card, end works, priority over media | Category only, live test owed |
| D3 | Charging: single bolt+battery+%, persistent pill, peek shrink | Plug in already-charging start, no duplicates, % updates, unplug clears | Verified v0.28 (unplug owed) |
| D4 | Recording/mic indicator | Record voice note, indicator shows, stops→clears | ROM pending |
| D5 | Notification peek 3s then shrink, actions in card | Send notif, peek, expand actions fire, no heads-up duplicate claim | Partial |
| D6 | Peek alerts: DND/sound, flashlight, earbud, low battery | Toggle each, peek once, auto-shrink | Partial/missing, test owed |
| D7 | Priority order call>recording>timer>nav>media>progress>charging | Pairwise live combos, winner correct, bubble = runner-up | Partial (nav>media verified) |

### E. Gestures / animation (video 70pGhT5a5gk)
| # | Feature | Acceptance test | v0.31 |
|---|---|---|---|
| E1 | Tap pill expand, spring morph, press squash+haptic | Video 120Hz feel, no ghost pill under card | Partial, ghost fixed v0.29; **v0.66 ColorOS animation language built** (mukto 2026-12-19 19:04: keep our pill+card, only animations): centre-anchored morph ease-out blend no overshoot, expand 360ms/collapse 300ms, content cross-fades in during growth, collapse content fades first + shape delayed 10% into exact pill, tuck interpolated (no 11dp jump), peek/minimize same clock, reduced-motion instant. sha256 682da3f3…d503, **INSTALLED 2026-12-19 19:31 +03** (mukto re-gave port 41899; tablet tailnet IP had changed), base.apk sha read-back matches, expand morph frame-captured (centre-anchored, content fades during growth, no jump; evidence island-v0.66-gate-evidence.png), collapse frame-capture + reduced-motion owed, CPU 0.0% settled, **PSS 113–128MB settings-retained (gate is ≤60MB settings-closed, remeasure owed before calling it failed — v0.31 precedent 107MB retained vs ~50MB closed)**, no island FATAL in logcat |
| E2 | Tap expanded card (art/title) opens app; elsewhere collapse | Tap zones tested, no YouTube hijack on app-switch | v0.29 fixed, hands-on owed |
| E3 | Tap outside collapse | Expand→tap outside→pill | Verified earlier, retest owed |
| E4 | Swipe L/R cycle, swipe up dismiss/minimise | 2 activities cycle both ways; dismiss clears | v0.44 finger-tracking slide (Short sRDRQi7kMWs): compact+expanded swipe, elastic width/height morph, velocity commit, rubber-band single, swipe-up collapse; expanded charging→media swipe verified live by window geometry+screenshot (deleted), compact swipe hands-on feel owed |
| E5 | Slide-down drag (no long-press) → One UI thin-outline zones | Drag video: zones thin, labels small, Cancel dark small, no slab | v0.29 restyle, video owed |
| E6 | Drop left/right split, centre popup, cancel returns | Each drop launches correct windowing mode+bounds | Best-effort overlay, evidence owed |
| E7 | True system multi-window drag (gggy/mukto) | ROM SystemUI hook summons native drag; overlay cannot — honest spec | ROM pending, documented |
| E8 | Peek auto-shrink, second-bubble morph, interruptible springs | Rapid tap/peek interrupt, no stuck/ghost states | Partial |

### F. System integration (ROM)
| # | Feature | Acceptance test | v0.31 |
|---|---|---|---|
| F1 | Lockscreen: island hidden, Now Bar untouched | Lock with media+nav, Now Bar only | ROM pending |
| F2 | Lockscreen clock/Now Bar adaptive tint (mukto video) | Track change tint transition, contrast, revert on stop, toggle off=stock | ROM pending |
| F3 | Fullscreen hide except call/timer; shade-expanded hide | Immersive video hide; QS open no duplicate | Missing |
| F4 | DeX hide/pin, multi-user user0 | DeX connect behaviour as spec | ROM pending |
| F5 | Clean-flash gate: no modules, reboot, factory reset | Spec §6 checklist all pass | ROM pending |
| F6 | Crash safety: island crash = pill gone+restart, never bootloop/SystemUI death | Kill process, recovery, SystemUI pid unchanged | Partial |

### G. Process
| # | Item | Acceptance | v0.31 |
|---|---|---|---|
| G1 | Delete old APKs after install | Only current APK local+Download | Verified v0.31 |
| G2 | GitHub repo `muktoxxx/NowIsland` + feature list | Packet tap by mukto, then create/push | Packet ready, awaiting tap |
| G3 | gggy loop: sample+checklist ok/not per build | Doc entry per build, weakest first | Ongoing |
| G4 | Evidence photo/video every claim | No done without it | Ongoing, gaps marked above |

## Segregated test batches (2026-12-19, repo-audit update)

Rules: batches are **segregated** — one batch in test at a time, items inside
a batch still one-at-a-time with mukto verdict each, batch gate = all items
passed or explicitly parked + perf gates + side-by-side evidence
(`visual-reference-match` skill) before next batch starts. Status key:
**v0.50** = shipped/verified as noted · **v0.51 built, install pending tablet ADB port** = next build ·
**planned** = accepted idea, no build yet · **decision** = mukto choice
needed before building · **ROM** = ROM bake only · **rejected** = audited
and refused, do not re-add silently.

### Batch 1 — Visual / media / connecting  → v0.51 built, install pending tablet ADB port
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 1.1 | Photo-match remaining diffs: seek wave thickness/fill, card aspect on tablet landscape (mukto photos, v0.50 compare) | Side-by-side vs reference crops, same track state; diff note updated; no regression ghost/duplicate | v0.50 partial (vivid art, real cast glyph, hills halved verified); **v0.51 built, install pending tablet ADB port**, one item at a time |
| 1.2 | Output label = real BT/route device name when system reports it, else app name/nothing — never guessed (Arnav honest-state idea; v0.50 diff) | BT earbuds connected: expanded top label = device name; disconnected: no fake device; screenshot both | v0.52 built: AudioManager route label BT/wired else app name; live BT device test owed |
| 1.3 | Connecting glimpses: earbuds connect + name/battery, BT/headphone disconnect (ajitpal/Islandify) | Connect earbuds → peek once name (+battery if readable), shrink/clear; disconnect → glimpse or silent per switch; no polling loop added | v0.52 built: ACL/headset glimpse + battery extra if reported, toggle; live earbud test owed |
| 1.4 | Offline / back-online, airplane, hotspot, NFC glimpses, each switchable (ajitpal) | Toggle each → peek once, auto-shrink; switch OFF → never shows; event-driven only, CPU gate | v0.52 built: network callback offline/online, airplane/hotspot/NFC broadcasts, toggles; live toggle tests owed (not disrupted ADB) |
| 1.5 | Charging label: fast/wireless only if system reports it; watts + ETA-to-target unchanged (Islandify) | Wired/wireless plug → label matches system; unreported → no label invented; %/watt/ETA single each | v0.52: wireless label existing, Fast charging only measured >=15W; live fast/wireless owed |
| 1.6 | +N badge on side bubble when >2 activities; see-all stacked view (ajitpal three-at-once) | Media+Maps+timer live → bubble +1, cycle reaches all; see-all gesture must not break no-long-press | v0.52 +N badge on bubble built; see-all gesture still decision |
| 1.7 | Accessibility pass: 48dp targets, TalkBack labels, reduced-motion, large text (ajitpal) | TalkBack traverses pill/card actions; reduced-motion ON → no spring overshoot; font scale max → no overlap/truncation break | v0.52 partial: contentDescription, reduced-motion toggle/system scale; TalkBack/large-text live owed |
| 1.8 | Media regression pack B1–B8 + A3/A4/A7 (existing tables) | Pill/expanded/seek/hills/controls/adaptive/foreground-hide screenshots, portrait+landscape, black vs frosted | v0.50 shipped; hands-on verdict owed, retest in Batch 1 gate |

### Batch 2 — Notification reply / actions
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 2.1 | Preview-then-decide: tap notification peek → full text in island, open-app explicit (ajitpal) | Message notif → peek → tap expands full text; tap card body rule unchanged for activities; no heads-up duplicate claim | v0.52 built: full big-text wrapped in expanded, lockscreen hides text; live message screenshot owed |
| 2.2 | Inline reply with keyboard on island (Islandify/ajitpal) | Reply action notif → keyboard, send → delivered in app, island clears/shrinks; cancel → no send; keyboard does not cover card | v0.52 built: suggestion chips + Reply keyboard activity sends RemoteInput; live message send owed |
| 2.3 | Notification's own action buttons in card (Mark as read etc.) (Islandify) | Each action fires real PendingIntent once; actions absent → no fake buttons | v0.52: own action chips fire PendingIntent (existing, verified code); live tap owed |
| 2.4 | Message bubbles queue beside pill without stealing nav/media priority (Islandify) | Media playing + message arrives → bubble/peek per priority D7; reply/dismiss from bubble card | v0.52: message does not peek/steal when nav/media busy, bubble queue; live combo owed |
| 2.5 | Per-app notification block + silent/ongoing optional, default OFF (Islandify/ajitpal) | Blocked app never peeks; silent ON shows, OFF never; FGS/system/own still excluded always | v0.52 built: per-app block switches from seen apps + silent toggle default OFF, screenshot verified |
| 2.6 | Lockscreen: hide message text, Now Bar untouched (ajitpal + F1) | Lock with message+media → no message text, Now Bar only | v0.52 prototype: expanded message text hidden when locked; ROM Now Bar pending |
| — | AI suggested replies, notification inbox/OTP retention (ajitpal) | — | **Rejected** (privacy/scope) |

### Batch 3 — Activities
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 3.1 | Call incoming/ongoing incl. VoIP call notifications, answer/decline/speaker/mute from own actions, duration (ajitpal/Islandify, D2) | Real call + WhatsApp-style call notif; buttons work; priority over media; end clears | Planned, live test owed |
| 3.2 | Recording/mic/camera in-use: REC timer + dots (ajitpal, D4) | Voice/screen record → red REC counts; stop clears; camera/mic dot only while in use | Planned/ROM for privacy dots |
| 3.3 | Delivery/ride/live-score + Android 16 Live Updates, Waze/OsmAnd nav (ajitpal/Islandify) | Real order/ride/nav notif → pill status = notif data verbatim; no invented ETA/map | Planned, data-dependent |
| 3.4 | Timer/stopwatch D1 completion: pause/resume/lap tap-through | Card actions act on Clock; pill = stock time; wave fraction correct | v0.37 partial; finish in Batch 3 |
| 3.5 | System glimpses set: DND/silent/vibrate, flashlight, low battery 20/10% (D6) | Toggle each → peek once; low-battery only while not charging, no nag repeat | Planned |
| 3.6 | Priority pairwise D7 + user-reorderable priority? (Islandify) | Pairwise combos winner+bubble correct | Locked order default; reorder = **decision** |
| 3.7 | Downloads/uploads progress C4 generalise (wave, not ring) | Browser/Play/Telegram download → % wave tracks, updates never re-peek | v0.32 verified (IDM); generalise planned |
| — | Payment glimpse, calendar countdown, weather/AQI, scanner (ajitpal modules) | — | **Rejected/parked** — mukto decision to revive |

### Batch 4 — Gestures
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 4.1 | Locked set E1–E6 regression: tap expand/open/outside, small side-swipe, expanded vertical swipe, slide-down drag zones | Video each; finger-tracking, commit/cancel, rubber-band single, no ghost | v0.46–v0.50 shipped; hands-on feel verdict owed |
| 4.2 | See-all stacked activities gesture (from 1.6) without long-press | 3 activities → gesture shows all, tap picks one, outside collapses | **Decision** before build |
| 4.3 | Assignable swipe actions: track-skip/flashlight/volume (Islandify) | Must not break cycle/dismiss/drag semantics | **Decision**, default no |
| — | Long-press tools/shortcuts (ajitpal), info pill at rest (ajitpal/Islandify idle capsule) | — | **Rejected** (no-long-press, idle-hidden) |

### Batch 5 — System / perf
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 5.1 | Perf truth: PSS settings-closed, CPU settled, jank, battery A/B (global gates) | Numbers in gate table, media+Maps live; drain island on≈off | Owed; Batch 5 gate, spot-check every batch |
| 5.2 | No double pop-ups: per-app banner suppression/move to island (ajitpal) | App banner OFF → island only, never twice; OFF island → stock banner back | Planned/ROM |
| 5.3 | Per-event + per-app switches A8, extras default OFF A9, settings backup/restore file (Islandify) | Fresh+upgrade prefs; export→wipe→import restores switches only, no secrets | Planned |
| 5.4 | QS tile island on/off (ajitpal/Islandify) | Tile toggles same state as settings/Extra Features; reboot persists | Planned (ROM: Extra Features authority) |
| 5.5 | Fullscreen/shade hide F3, crash safety F6, event-driven audit (no new polling) | Immersive hide except call/timer; QS open no duplicate; kill → pill gone+restart, SystemUI pid same | Planned |
| 5.6 | Foreground-hide generalise B8 to all activities (ajitpal polite) | Own app open → its activity hidden; background → returns ≤~1s; no invisible touch block | Media v0.34 verified; generalise planned |

### Batch 6 — ROM bake
| # | Feature | Acceptance test | Status |
|---|---|---|---|
| 6.1 | A1/A2 priv-app + SystemUI chip patch, Extra Features toggle OFF=stock, pill in status-bar band (closes v0.50 position diff) | Clean flash, no modules, toggle/reboot/factory-reset checklist F5 | ROM pending |
| 6.2 | F1/F2 lockscreen Now Bar + adaptive tint, F4 DeX/multi-user | Lock/track-change/DeX behaviour per spec, toggle off=stock | ROM pending |
| 6.3 | E7 true system multi-window drag via SystemUI hook | Native drag summoned; overlay fallback removed | ROM pending |
| 6.4 | Privileged listeners replace prototype grants (UsageStats, notification, BT route, privacy dots) | No user grants needed; revoking nothing breaks island | ROM pending |
| 6.5 | Auto-start on install/boot (v0.50 install note: service did not restart) | Reinstall/reboot → island returns without Start tap | ROM; prototype note documented |

## Test order
Batch 1 (v0.51) → Batch 2 → Batch 3 → Batch 4 → Batch 5 → Batch 6.
Within each batch: one item, side-by-side/video evidence, mukto verdict,
then next. Perf spot-check (CPU/PSS) at every batch gate; full Batch 5
numbers before ROM bake. Old APKs deleted after each verified install.

### Batch 7 — UI options / Customize (added 2026-12-19, mukto correction)
Full source-lined audit: `island-ui-options-audit-2026-12-19.md`. Prior audit
rejected themes/customisation without mukto's decision — withdrawn.
| # | Feature (source) | Acceptance test | Status |
|---|---|---|---|
| 7.1 | Appearance: theme, accent, pill W/H, corner, opacity, glow+strength, border, text size, anim speed, card width (ajitpal L195, Islandify L287-290, Arnav L258) | Change each slider/choice → live pill/card changes, screenshot before/after | **v0.65 sticky LIVE preview built** (mukto 2026-12-19 18:20: sliders showed nothing, island idle-hidden): pinned preview above settings scroll, sample pill+bubble+expanded card re-render instantly on every slider/toggle/choice (size/corner/opacity/text/waveform/glow/border/theme/bubble/card), caption shows pill/card dp, 'Show test island' peeks real island ~8s. Built sha256 b2a800c1…d0d4, **installed as part of v0.66 and verified 2026-12-19**: pill-width slider 100→132% preview pill 200→264dp caption changed live, restored exactly 100%; divergences: preview is duplicated Views mock (fixed 200dp formula vs real fit-to-content, simplified card, static waveform, header clipped into status bar, Show-test-island tap band partly stolen); test-peek 8s timing unverified |
| 7.2 | Placement: shape preset, auto-centre, X/Y offset, bubble size/gap (Islandify L284-285/297, Arnav L536-544) | Offset/preset/bubble change geometry, centre exact when auto | v0.53 in app + wired |
| 7.3 | Card/banner: corner, opacity, message lines, banner W/H, second line, badge (Islandify L299-302) | Card/banner geometry + lines change | v0.53 in app, W/H/corner/opacity/lines wired |
| 7.4 | Behaviour: peek time, auto-collapse, tap action, swipe action, haptics, landscape/fullscreen hide, quiet hours, keep-paused, open-on-song (Islandify L290-295, ajitpal L238) | Each behaviour live-tested | v0.53 in app; peek/collapse/tap/haptics/landscape/quiet wired, rest stored |
| 7.5 | Idle pill + time/battery/date/alarm/unread, default OFF (ajitpal L186-187, Islandify L194) | ON shows chosen info, OFF idle hidden (locked default) | v0.53 toggles in app, render planned, mukto verdict before enabling |
| 7.6 | Per-activity + per-glimpse switches expanded (Islandify L157-192) | Each OFF → never shows | v0.53 switches in app; call/nav/glimpse gates wired, rest Batch 3 |
| 7.7 | Settings search, backup/restore, reset, test samples, app theme/language (Islandify L260-306) | Search filters, backup→reset→restore round-trip | v0.53 in app; theme/language stored only |
| 7.8 | Planned: custom colour, per-activity size/text, glow flash, motion presets/expressive toggles, live preview states (built v0.65, install/screenshot owed), tabs, QS tile, priority reorder, Blend/status cleanup (Arnav L252-332/493-505) | One at a time, perf gate | Planned, mukto order |
| 7.9 | Decision: tools/inbox/AI/weather/scanner/recorder modules (ajitpal L189-228) | mukto yes/no per module | **Decision** — listed, not built, not silently rejected |

### Batch 8 — Exhaustive repo inventory + dead-option fix (2026-12-19 v0.54)
Full inventory: `island-repos-exhaustive-inventory-2026-12-19.md` (ajitpal MIT
incl. tools/inbox/modules, Islandify MIT 1.3+1.7, Arnav no-licence ideas).
Code audit found 25 stored-only prefs + idle unreachable in v0.53; v0.54 wires
them (see inventory §D), installed SM-X940, evidence island-v0.54-evidence.png,
PSS 73.9MB settings-retained, live tests owed listed honestly. Decision items:
ajitpal tools/inbox/AI/modules, Arnav Blend/local-API/screenshot/monitor/
expressive/Stack-Glance. No silent rejection.
