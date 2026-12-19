# Dynamic Island — NATIVE ROM Implementation Spec (no Vector / no Zygisk)

**Date:** 2026-12-18 · **Device:** TB375FC / SM-X940, Android 17, One UI 9.0 port
**Owner direction:** native in ROM. Vector/NeoZygisk test only proved UX + geometry; it is **not** the shipping route.
**Honest hassle verdict:** Claude was right that *native inside Samsung SystemUI* is heavy. The feasible native route below avoids rewriting SystemUI: a **platform-signed privileged system app in the ROM** (`/system_ext/priv-app/OneUiPortIsland/`) that owns the island window + data sources, plus **one minimal SystemUI smali patch** to suppress the stock capsule and honour the toggle. That is genuinely native (ships in image, clean-flash works, no framework, no user install), and maintainable across donor updates. Full SystemUI-source reimplementation is the high-hassle route and is **not recommended** (see §7).

---

## 1. Architecture (shipping)

```
Extra Features toggle ──persist.sys.oneuix.dynamic_island──┐
                                                            ▼
ROM priv-app  com.oneuiport.island  (platform-signed, /system_ext/priv-app)
  ├─ IslandService (persistent, directBootAware)
  │    ├─ WindowManager overlay pill  TYPE_STATUS_BAR_PANEL* / TYPE_APPLICATION_OVERLAY
  │    ├─ Sources: NotificationListenerService (live notifs, promoted/live updates,
  │    │           timer/chronometer, progress, call notif), MediaSessionManager,
  │    │           TelecomManager/CallState, AudioManager (recording), BatteryManager,
  │    │           Bluetooth, Cast/MediaRouter, Torch, DownloadManager progress
  │    └─ Renderer: compact pill ⇄ expanded card, gestures, spring animation
  └─ Settings activity (per-source on/off, geometry) — optional, Extra Features links to it

SystemUI (smali patch, minimal):
  ├─ OngoingActivityChipsViewModel / chip view: if prop=1 → chip GONE (suppress stock capsule)
  └─ (optional) start/stop IslandService on prop change; else priv-app self-starts on BOOT_COMPLETED
Lockscreen/AOD Now Bar: untouched.
```

\* Window type: priv-app with `INTERNAL_SYSTEM_WINDOW` / platform signature can use `TYPE_STATUS_BAR_PANEL` (2014) or `TYPE_SYSTEM_ALERT`; verify on port. Fallback `TYPE_APPLICATION_OVERLAY` + pre-granted `SYSTEM_ALERT_WINDOW` appop via privapp-permissions/default grant. Prototype (§8) used overlay type successfully.

**Why priv-app, not SystemUI code:** Samsung SystemUI is closed donor binary; every donor update can break smali hooks (the DynamicIsland module hooks private classes: `statusbar.chips.ui.viewmodel.OngoingActivityChipsViewModel`, `statusbar.phone.ongoingactivity.OngoingActivityDataHelper`, `HeadsUpManagerImpl`, `SecMediaControlPanel`, `shared.launcher.OnGoingChipInfo/IOnGoingChipListener`, `ShadeExpansionStateManager`, `StatusBarStateControllerImpl` — read from its MIT source as a map of surfaces, do not copy code). Keeping island logic in our own app means donor updates only risk the one chip-suppression patch, which fails safe (duplicate capsule, not crash loop).

## 2. Data sources — exact APIs

| Activity | API (priv-app) | Notes |
|---|---|---|
| Live notifications / promoted (Live Updates) | `NotificationListenerService.onNotificationPosted`, `StatusBarNotification`, `Notification.EXTRA_*`, chronometer `when`+`setUsesChronometer`, progress `EXTRA_PROGRESS*` | Pre-grant listener via `config_defaultNotificationListenerAccess` overlay / privapp grant; no user step |
| Timer / stopwatch | Ongoing notification chronometer (Samsung Clock posts it); parse base time, tick locally 1s | Proven pattern in module's ChronometerClock; manual timer test still owed |
| Media | `MediaSessionManager.getActiveSessions(listenerComponent)`, `MediaController.Callback`, metadata + PlaybackState; transport controls via `TransportControls` | Needs notification-listener access (granted in ROM) |
| Call | `TelecomManager` + `TelephonyCallback.CallStateListener`; call notification actions (answer/decline PendingIntents from notif) | `READ_PHONE_STATE` priv grant; incoming-call card from notif full-screen intent category |
| Recording / mic / camera privacy | `AudioManager.AudioRecordingCallback`, `AppOpsManager` mic/camera active | Privacy dot coexistence: island shows waveform only while recording |
| Charging / battery | `ACTION_BATTERY_CHANGED`, `BatteryManager` current/charge counter for rate | Proven pill in Vector test + prototype |
| Navigation | Ongoing notif from Maps/Waze (title/text/icon, ETA chronometer) | Generic ongoing-notif path covers it |
| Downloads / progress | Notif progress extras; `DownloadManager` query optional | Generic path first |
| Cast / output | `MediaRouter2` / `MediaSessionManager` routing | Phase 2 |
| Torch / hotspot / bluetooth | `CameraManager.TorchCallback`, `WifiManager` AP state, `BluetoothAdapter`/A2DP | Phase 2, cheap |
| Heads-up takeover | Listener sees notif before/with heads-up; island peek 3s, **do not suppress heads-up in v1** (needs SystemUI patch: HeadsUpManagerImpl) | Phase 2 if owner wants |

Priority order when multiple: call > recording > timer > media > navigation > progress > charging (transient 4s) > peek notification. Swipe sideways cycles; swipe up minimises to dot; tap expands card with notif actions (`Notification.Action` PendingIntents — reply via RemoteInput phase 2).

## 3. Geometry / UX (tablet, proven)

- Top-center floating black pill, both orientations; never chase bezel camera (no punch-hole).
- Compact: icon + short text/timer/waveform; height ≈ status bar; corner radius full.
- Expanded card on tap: title, text, actions, media controls; spring expand/collapse, interruptible.
- Hide in fullscreen (immersive) except call/timer urgent; hide when shade fully expanded (avoid duplicate with QS) — detect via `WindowManager` insets / accessibility-free heuristic: poll `dumpsys` is not allowed; use `OnApplyWindowInsetsListener` on overlay + keyguard state (`KeyguardManager.isKeyguardLocked` → hide, Now Bar owns lockscreen).
- Solid black background (no live blur — protects measured smoothness; blur radius overlay is separate ROM item).
- DeX: hide or pin to DeX display top-center — verify; default hide in DeX v1.
- Multi-user: user 0 only v1.

## 4. Extra Features toggle

- `persist.sys.oneuix.dynamic_island` (1/0), same pattern as Reduce blur (`oneuiport_perf.rc` / SecSettings UnicaExtraSettingsActivity entry "Dynamic Island — Replace the status-bar capsule with a floating island. Applies after a restart." — or live-apply: priv-app watches prop via `SystemProperties` poll/`ContentObserver` on settings key; live preferred, restart acceptable v1).
- ON: IslandService running + SystemUI chip suppressed.
- OFF: service stopped, window removed, stock capsule restored, Now Bar untouched. Must be a true stock fallback.
- Default: OFF in first ROM build, owner enables; default ON only after clean-flash gate (§6) passes a full day.

## 5. ROM tree changes for Claude (exact)

1. Add app module `packages/apps/OneUiPortIsland/` (or prebuilt priv-app dir in tree): platform certificate, `privapp-permissions-com.oneuiport.island.xml` granting: `SYSTEM_ALERT_WINDOW` (appop default), `BIND_NOTIFICATION_LISTENER_SERVICE` access via default-listener overlay, `READ_PHONE_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `INTERNAL_SYSTEM_WINDOW` if used, `MANAGE_MEDIA_PROJECTION` no. **No INTERNET permission** (privacy, keep module's no-network property).
2. `init` / perf script: on boot, if prop=1 start service (`am start-foreground-service` or persistent process flag `android:persistent="true"` — persistent preferred, no FGS notification needed).
3. SystemUI smali: in chip rendering path (`OngoingActivityChipsViewModel` state → chip view visibility), gate on `SystemProperties.getBoolean("persist.sys.oneuix.dynamic_island", false)` → force Inactive/GONE. One patch site; document exact class/method in tree commit. Fail-safe: if patch misses on new donor, duplicate capsule only.
4. SecSettings Extra Features: add toggle row writing the prop (+ restart hint if not live).
5. SELinux: priv-app domain additions if overlay window type / listener access denied — check `avc` denials on first build; likely `platform_app` suffices.
6. Licence: island code is **ours, clean-room**; DynamicIsland MIT source used only as surface map (attribution if any code adapted — avoid adapting, write fresh; renderer is standard Android views).

## 6. Clean-flash gate

1. Clean flash, no modules: toggle ON → pill for charging/timer/media/call; no duplicate capsule; icons intact portrait+landscape.
2. Lockscreen/AOD Now Bar unchanged; island hidden on lockscreen.
3. Toggle OFF → stock capsule back; survives reboot + factory reset.
4. Jank QS/Recents/Home within baseline (~3–5%, p99 ≤90ms); prime min 400MHz idle; settled drain island-on ≈ off.
5. No SystemUI restarts; island process crash = pill disappears + auto-restart, never bootloop.
6. Fullscreen/DeX/rotation behaviour as §3.

## 7. Routes compared — hassle honesty

| Route | Hassle | Verdict |
|---|---|---|
| **Priv-app + 1 SystemUI patch (this spec)** | Medium: new app ~1.5–3k LOC for v1 sources+renderer; one smali patch per donor | **Recommended native** |
| Full native inside SystemUI smali | High: renderer+sources in smali, signature/odex, every donor update rework, crash-loop risk | Claude's "too much hassle" — correct, don't |
| Bake Vector stack | Low build, but ships Zygisk framework; owner rejected | No |
| RRO overlay only | Low, but no logic | No |
| User overlay app (prototype route) | Low, but user grants/install | Prototype only |

Effort estimate v1 (charging/timer/media/call/notif peek, expand card, toggle, chip patch): **2–4 focused days** including on-device iteration; phase 2 (reply, cast, heads-up takeover, waveform) +1–2 days. Main risks: Samsung clock/media notif formats, chip patch site moving, overlay-over-statusbar touch/gesture conflicts, DeX.

## 8. Prototype proof (2026-12-18, this session)

Built clean-room prototype `app.islandproto` (own code, ~200 LOC): overlay pill top-center, battery/charging live, media-session title polling, notification-listener title peek, tap expand. Installed on tablet via ADB (port 44065), overlay appop + listener granted via ADB (ROM version pre-grants these), service started, **pill window verified live in `dumpsys window`** (`APPLICATION_OVERLAY`, TOP CENTER, y=10). APK: `IslandProto-v0.1.apk` sha256 `3e48ef29355018934c873012ed664077edf48dbb8f589bc7ad934b5b5ce05cde`, also in tablet Download. Screenshot visual check **passed**: black pill top-center showing live media title ("▶ Emotional Music - A Nostalgic Dream 63%") over home screen, status icons intact, no duplicate capsule visible in frame; screenshot deleted after check (privacy rule).
Prototype limits vs ROM v1: no chip suppression (stock capsule may duplicate), no call/timer card actions, no fullscreen/lockscreen hiding, debug-signed user app. It proves window + sources + UX shape without Vector — the ROM priv-app is the same code grown up, platform-signed, pre-granted.

**Next:** mukto eyeballs prototype pill (start music/timer, watch pill), then Claude implements §5 in ROM tree; Iggy retests clean flash against §6.

---

## 9. Reference review 2026-12-18 evening (mukto links) — target UX = One UI 9.5 style

### Sources checked
- SmartIsland `agupta07505/SmartIsland` screenshot `01_home_event_controls.jpg` + repo README: Kotlin/Compose overlay app, ~30 events each own switch, idle widgets, gestures, quick launch, Material 3 settings. **GPL-3.0** — ideas/UX only for our clean-room priv-app; copying code would make the island app GPL-3.0 with source-release obligations (do not copy into ROM silently; fork-with-GPL is a separate owner decision).
- TikTok `@technobuzznet` 39s: caption only retrievable (Dynamic Island-style One UI 9.5, notifications/live activities/multitasking); frames not verified from text fetch. Treated as pointer to the 9.5 leak, not evidence.
- XDA DynamicNow (virtualtable, One UI 9, no root): normal app, accessibility service draws above status bar + notification access, optional Shizuku for real equalizer / duplicate-chip suppression / service restart. Closed APK, no licence stated — UX reference only, do not redistribute/bake APK.
- One UI 9.5 leak reporting (SamMobile via Notebookcheck/Android Police; Ice Universe GLSL animation extracted from beta, run on S26 Ultra): **unconfirmed by Samsung**, expected S27 early 2027. Design facts used below.

### Comparison
|  | SmartIsland | DynamicNow | One UI 9.5 leak | Ours (native priv-app) |
|---|---|---|---|---|
| Architecture | Overlay + notif access, FGS | Accessibility + notif access, opt. Shizuku | Native SystemUI, Live Updates | Priv-app overlay + listener, 1 chip patch |
| Licence | GPL-3.0 | Closed, unstated | Samsung proprietary | Clean-room ours |
| Position | Cutout/status, portrait+landscape separate | Center/left/camera, length setting | Top-center wrapping cutout | Top-center tablet, no cutout chase |
| Activities | ~30 events, idle widgets, quick launch | Media/call/timer/nav/alerts, 2nd bubble | Timer/recording/flashlight/media, Moment effects | §2 sources, priority queue |
| Gestures | 4-way remappable, hold-swipe clear, floating window | Tap card, swipe switch bubble | Swipe L/R cycle, tap expand | Adopt L/R cycle + tap + swipe-up minimise |
| Duplicate chip | n/a generic | Hides media chip; Shizuku kills duplicates | Replaces chip natively | SystemUI patch suppresses capsule |
| Lockscreen | Presets everything/messages/calls/off | Optional keep island | Now Bar stays bottom | Now Bar untouched, island hidden |
| Cost/risk | Huge scope, battery/settings bloat | Accessibility fragility, update kills service | Not available, stiff animation per leak | Medium, §7 |

### Exact target UX (adopted into §3, supersedes where different)
1. **Compact pill:** top-center black pill; leading activity icon/album art, trailing live value (timer, waveform/equalizer, call duration, %); width springs between states, never jumps. Second activity = small bubble attached right with dot indicator; swipe left/right cycles (9.5 gesture, replaces up/down).
2. **Tap = expanded card:** frosted-glass-look card (solid dark + subtle border in v1 for smoothness; real blur only if radius overlay lands) with title, subtitle, progress/seek, and controls: media play/pause/next + wavy seek, timer pause/resume, call end, navigation next turn+distance, notification actions. Swipe up collapses/minimises; auto-collapse 4s idle.
3. **Peek alerts:** charging, earbud battery, DND/sound mode, low battery, flashlight, recording — pill expands briefly (3s) then shrinks to compact or hides. Moment-style celebratory animation: phase 2, sports only if data source exists; do not fake.
4. **Idle:** no pill when nothing live (9.5 behaviour). SmartIsland idle widgets (clock/weather/net speed) = optional phase 2 setting, default OFF — status bar already shows clock/icons, idle pill costs battery/attention.
5. **Settings (Extra Features > Dynamic Island):** master toggle, per-event switches (media/call/timer/nav/recording/charging/alerts/notifications), position center only on tablet, pill length compact/wide, lockscreen off fixed v1. No quick-launch grid, no notification history, no unlock animation — scope discipline vs SmartIsland.
6. **Animation quality bar:** spring physics interruptible, content cross-fade, equalizer from real audio session levels where API allows (simulated fallback labelled in code), 120Hz-friendly, no layout thrash; jank gate §6 unchanged.

### Prototype v0.2 plan (before Claude ROM work)
Extend IslandProto: second bubble + swipe L/R cycle, tap expanded card with media controls, peek alerts (charging/DND/flashlight), spring width animation, per-event toggles in proto settings. Prove on tab, screenshot-check portrait+landscape, then freeze UX numbers (pill height/radius/padding/expand size) into this spec for Claude. No SmartIsland/DynamicNow code or assets copied.

---

## 10. Lockscreen adaptive color from album art (owner request 2026-12-18)

Target like reference video: while music plays, lockscreen clock / Now Bar media card / island tint adapt to album-art color, transitioning smoothly on track change.

### ROM implementation
- Source: `MediaSessionManager` active session `MediaMetadata.METADATA_KEY_ALBUM_ART` / `DISPLAY_ICON` bitmap (fallback notification large icon). Extract palette in island priv-app (own quantizer or AndroidX Palette if bundled): dominant + vibrant + muted, cache per media id, compute off main thread, downscale art to ≤128px first.
- Contrast rules: choose tint with luminance check; clock/card text stays white or near-black by WCAG contrast ≥4.5:1 against tinted surface; never tint so light that white clock disappears — clamp tint lightness for clock use, use full saturation only for accents/progress/equalizer.
- Surfaces, in order of feasibility:
  1. Island pill + expanded card accent/progress/equalizer (our app, easy).
  2. Now Bar media card background tint (SystemUI smali: media control panel background drawable color set from prop/settings value island app publishes, e.g. `Settings.Secure.oneuiport_media_tint`).
  3. Lockscreen clock color (SystemUI Keyguard clock view text color gated by same value + Extra Features toggle `persist.sys.oneuix.lockscreen_media_tint`); fallback stock white when no media / art missing / toggle off.
  4. Optional lockscreen scrim/gradient tint behind clock (phase 2, watch wallpaper legibility + burn-in/contrast).
- Transition: animate color 600–900ms argb interpolation on track/art change, interruptible; no animation on first lockscreen show if art already known (avoid flash), cross-fade art thumbnail in card.
- Behaviour: only while media session active/paused <10min; revert to stock on session end, call, or DND/focus mode if owner sets; AOD stays monochrome (power/burn-in), tint applies lockscreen only.
- Settings: Extra Features > Dynamic Island > Adaptive media color (off / island only / island + Now Bar / full lockscreen clock), default island+Now Bar after gate.
- Privacy/perf: art bitmap stays on device, no network, palette compute <5ms at 128px, cache 20 entries.
- Gate: track change transition smooth at 120Hz, clock readable on light/dark art, no tint leak after music stops, toggle off = stock, jank gate §6 unchanged.

### Prototype
IslandProto v0.2 extracts art color and tints pill/card/accent with transition to prove extraction+contrast; system clock/Now Bar tint needs ROM SystemUI patch above (user app cannot recolor keyguard).

---

## 11. REA APK check + v0.2 prototype test (2026-12-18)

- SmartIsland v7.9.2 official GitHub APK hash-verified, manifest-only clean-room check (androguard fallback; REA rea-agents not installed, interactive decompiler setup out of scope): AccessibilityService overlay + NotificationListener + QS tile, Shizuku provider, 26 permissions. GPL-3.0, no code/assets copied. Full report: `~/workspace/island-native-prototype/REA-APK-CHECK.md`.
- DynamicNow APK blocked by XDA bot-challenge/Gofile token, no bypass attempted; package/permissions unverified, needs mukto/browser download + hash verify before manifest check. Closed reference only.
- IslandProto v0.2 built clean-room (25KB, sha256 164e59fd…), installed tab port 44065, overlay+listener granted, demo activities started: top-center black pill + second bubble verified visually on home screen, status icons intact. Adaptive album-art tint + lockscreen clock tint preview in expanded card; real clock/Now Bar tint = §10 ROM patch. Screenshots deleted after check.

---

## 12. Owner corrections locked 2026-12-18 late evening (v0.3–v0.19 iteration)

mukto rejected v0.2 look ("from 1800") and repeated waveform regressions; **fix one item at a time, show it, wait for his verdict before the next change.** Do not reintroduce a rejected waveform while fixing something else.

- **Exact centering** portrait + landscape; side/second bubble **small and vertically centered with the pill**.
- **Compact music pill:** album art + title + the port's Now Bar flowing waveform as a **thin hills wave along the pill's bottom edge, visible at pill size** (his reference screenshot 2026-12-18 23:04 +03). No prev/next buttons in compact pill — ugly, controls only in expanded card. Wave must not cover text ("too much cant see anything").
- **Expanded card:** the earlier extended waveform (flowing wave, adaptive album-art background, frozen-blur Now Bar transition feel) — **not** the old white bars, **not** two waveforms (waveform + separate seek bars duplicate was rejected). One waveform language per state: simple thin wave in pill, extended wave in card.
- **Adaptive color plays on the background** of both expanded island and lockscreen (§10), from album art; compact pill stays readable.
- **Gestures:** tap pill = expand; **tap expanded card = open that app**; **tap outside island = collapse back to pill** (needed because card tap opens app); drag pill/expanded card into screen = One UI pop-up / multi-window mode for that app. Swipe L/R cycle activities, swipe up dismiss/minimise.
- **System-wide for all processes/activities**, not media-only demo: real activities only — **no demo junk** (fake "Island" entries, multiple clocks, placeholder buttons were rejected).
- Reference repos: SmartIsland (GPL-3.0) + DynamicNow (closed) REA clean-room study only, never bake APKs/code; `Fuwni/dynamic-island-windows` (Atoll, MIT) UX ideas only — glass morph/spring/waveform/priority, skip AI/clipboard/OCR bloat.
- State at 23:11 +03 2026-12-18: **IslandProto v0.19 installed on tablet**, awaiting mukto's check of pill waveform + outside-tap collapse. Next fix only after his verdict on that one item.

### v0.20 drag drop-zones (2026-12-18 23:19 +03, mukto video)
- Long-press (330ms, haptic) or pull-down drag on pill/expanded card: island follows finger, full-screen One UI-style zones appear — left/right translucent panels "Drop here to open" (split-screen half, windowing mode 3/4 + half bounds + LAUNCH_ADJACENT), centre "Popup" zone (freeform mode 5, centred bounds), bottom "✕ Cancel" pill. Hovered zone highlights in adaptive accent. Drop opens that activity's app in that mode; cancel/outside returns island unchanged. Portrait zones stack top/bottom.
- ROM version: same zones in priv-app; split/popup launch from SystemUI context is reliable there, user-app overlay launch bounds are best-effort on One UI.
- v0.20 installed on tablet (versionName verified, service running, no crash in logcat); screen was asleep at test time, so drag gesture itself awaits mukto's hands-on check. Waveform code untouched in this change (diff-verified).

### v0.21 (2026-12-18)
- Slide-down drag from pill (no long-press) into subtle One UI-style zones; island follows finger. Overlay app cannot invoke the true system drag session / Samsung split-screen service — drop launches via ActivityOptions windowing mode (3/4 split, 5 freeform popup) + launch bounds, best-effort on One UI. ROM priv-app/SystemUI route: use ActivityTaskManager split-screen APIs for guaranteed native behaviour.
- Island hides completely with no activity (no idle clock); transient power/non-ongoing notification peeks auto-remove.
- Own/system overlay notices excluded (self, android, SystemUI, FGS/service/system/status categories, "displaying over other apps").
- Expanded media: thin seek line + Now Bar flowing-hills wave at bottom edge, adaptive album colour; pill wave unchanged.
- Interaction patterns adopted from Dynamic Island usage reference (youtu.be/70pGhT5a5gk): press squash feedback, haptic on expand, tap expand / expanded tap opens app, outside tap collapse, swipe cycle, second bubble, peek auto-shrink, persistent live activities only.

### v0.22–v0.26 overnight (2026-12-19)
- v0.25 verified installed on tablet. Corrections present in source: slide-down drag (dy>20dp, no long-press) to split/popup zones; idle hidden (queue empty = GONE, no clock); own overlay excluded (self/android/SystemUI + FGS/service/system/status + "displaying over other apps"); Maps navigation category = K_NAV priority second bubble beside media; Pixel wavy seek + bottom flowing hills both in expanded; adaptive album colour bg/accent 520ms transition; press squash/haptic/spring morph (YouTube 70pGhT5a5gk patterns).
- Last owner video diff: QS media seek is filled smooth hills to ring thumb; pill bottom wave was a thick orange band. v0.26: seek hills taller/smoother solid fill, pill wave thinner.
- Performance v0.25 measured: PSS 74.6MB, RSS 207MB, 124,729 frames, janky 1.23%, CPU 8:49. Cause: per-frame wave redraw + relayout spam + large bitmaps. v0.26 fixes: 30fps wave throttle, no redraw/tick when locked, art/blur 128px, icons 64px, bitmap recycle, geometry relayout guard. v0.26 built + signed locally; install blocked by execution-risk check, awaiting owner go-ahead. RAM re-measure owed after install.

### v0.29 gggy fail-list pass (2026-12-19 07:47 +03)
- Music seek: filled flowing hills taller (14/10dp layers) to ring thumb, muted 2dp track after; bottom hills kept, now position-reactive envelope (amplitude from playback position, frozen when paused, no fake time-only pattern), height 8dp, card 198dp so wave no longer overlaps controls.
- Morph ghost removed: compact pill content no longer cross-fades under expanded card.
- Defaults OFF: character + wide pill forced off once via v29defaults migration (existing prefs included); expanded background frosted/black (blur alpha 145, darker overlay, accent wash 14).
- YouTube/app-switch hijack: slide-down drag threshold 20→64dp; expanded tap opens app only on art/title zone, elsewhere collapses.
- Drag zones restyled thin One UI outlines, small labels, small dark Cancel. Real system drag investigation: Android cross-app drag-and-drop (startDragAndDrop) delivers ClipData to accepting targets; it does not summon Samsung's SystemUI split-screen drop UI, which is privileged SystemUI/launcher drag policy. Overlay prototype therefore launches real system windowing via ActivityOptions (mode 3/4 split, 5 freeform + bounds, LAUNCH_ADJACENT). ROM hook for Claude: priv-app island in SystemUI process calling ActivityTaskManager split-screen / Samsung multi-window service on drop, replacing fake zones entirely.
- v0.29 installed + verified version/service/no fatal; tablet asleep, no media/Maps session live, visual evidence owed on unlock. Screenshot captured, checked (asleep), deleted.

### v0.30 lag fix (2026-12-19)
YouTube-vs-Maps priority thrash fixed: nav pinned primary (hysteresis, manual cycle holds 15s), media bubble-only, no 1s tick, 5s media fallback poll + coalesced callbacks, diff guards on nav/media/render, wave only when media visible. Measured live Maps+YouTube: island 0.0–0.3% CPU settled, PSI avg60 5.63 vs 8.02 disabled. ROM priv-app must keep same priority/diff rules.

### v0.31 audit vs locked decisions (2026-12-19)
- Maps expanded: real route progress from notification EXTRA_PROGRESS/MAX (live 28/2181 = 1%, never fake-full blue), ETA from subText ("Arrive 8:10 AM"), white chip behind turn arrow, compact pill thin progress + wider nav pill. Generic progress (downloads) same bar; indeterminate = no bar.
- Frosted/black toggle: glass OFF now pure black expanded (no blur, no accent wash); label "Off = pure black card".
- Atoll extras default OFF: character + wide (v29 migration). Idle hidden, thin One UI drag zones, spring/press/haptic, Maps pinned priority — unchanged from v0.30.
- Timer/call categories recognised (alarm/countdown = timer kind, call green accent); recording/fullscreen-hide/lockscreen tint remain ROM work.
- Listener replay race after reinstall fixed (replay on service start).
- Verified live: v0.31 installed, Maps pill+expanded screenshot-checked (deleted), CPU 0% settled, no fatals. PSS 107MB with settings activity retained (Graphics 38MB) — re-measure owed with settings closed; do not claim light yet.
- Old IslandProto APKs deleted locally + tablet Download; only v0.31 kept.

### v0.38 unified UI system (2026-12-19)
- Design system: `island-UI.md` (tokens, one wave progress component, per-activity states, acceptance checklist). ROM bake follows it.
- Wave everywhere: media seek, timer/stopwatch, nav, download, charging all use filled flowing-hills wave + ring thumb expanded, thin bottom-edge hills compact. Straight progress bars removed; battery outline icon removed.
- Charging compact: bolt chip + percent only + bottom wave = charge fraction. Expanded: big %, measured watts (BatteryManager current x voltage, net-draw labelled honestly), ETA to 80% (scaled estimate) + full (`computeChargeTimeRemaining`), source/temp/voltage, wave with 80 marker.
- Verified live screenshot-checked (deleted): stopwatch compact 9:18/11:29 + expanded Lap/Stop wave, charging compact 70-71% no battery icon. Charging expanded + timer expanded not yet screenshot-verified (user active on tablet). PSS 63MB settings-retained, CPU snapshot 3.7% during activity.
