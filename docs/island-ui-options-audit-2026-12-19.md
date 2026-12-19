# Island UI options audit — 2026-12-19 (exhaustive, source-lined)

mukto was right: the repos have **many** UI/customisation options and our
list/app had almost none. Root cause: the 2026-12-19 repo audit *rejected*
themes/customisation on his behalf ("fixed tokens") instead of listing them
for his decision. That rejection is withdrawn below. Every option is now
listed with its source line, our status, and — where implemented in v0.53 —
the pref key. No code/assets copied from any repo (ajitpal MIT, Islandify
MIT, Arnav licence not verified = ideas only).

Sources fetched 2026-12-19: ajitpal README + docs/FEATURES.md,
Islandify README (Customize section), Arnav README (Features/Calibration/
Blend sections). Line numbers = fetched page lines.

## A. Appearance / visuals
| Option | Source | v0.53 status |
|---|---|---|
| Themes (7) | ajitpal README L195 "7 themes, width, height, roundness, opacity, glow outline, animation speed, pop-up width and text size" | **In app**: Island theme Black/Glass/Minimal/Samsung/RGB (`theme`), wired to card gradient |
| Themes Classic/Glass/Minimal/Samsung/RGB + custom theme rim/glow/highlight | Arnav L258, L274, L326-328 | In app as above; custom colour picker = planned |
| Width / height sliders | ajitpal L195; Islandify L284-285 Placement width/height; Arnav L542-544 compact width/height, expanded max width | **In app**: Pill width/height %, Card width % — wired geometry |
| Corner roundness (+ card corner) | ajitpal L195; Islandify L287-288; Arnav L544 | **In app**: Corner, Card corner dp — wired radius |
| Opacity (pill/bubble/card/banner each) | ajitpal L195; Islandify L297, L299-300, L302 | **In app**: Opacity, Card opacity — wired body alpha; bubble/banner opacity planned |
| Glow outline / accent glow, app-colour, glow flash on pop-up, glow strength/duration | ajitpal L195; Islandify L287-288, L290, L302 | **In app**: Accent glow + Glow strength — wired stroke; flash-on-pop planned |
| Border outline thickness, dynamic colours, hide when card open | Islandify L287-288 | **In app**: Border outline toggle; thickness/dynamic planned |
| Text size (island + per activity) | ajitpal L195; Islandify L287-288 | **In app**: Text size % — wired drawText; per-activity planned |
| Animation speed | ajitpal L195; Islandify L290; Arnav L503 match system speed | **In app**: Animation speed % — wired spring stiffness |
| Pop-up width | ajitpal L195 | **In app**: Card/pop-up width % |
| Accent colour: wallpaper/Material You or own colour; app background tint/brightness/strength | Islandify L304-306 | **In app**: Accent colour choice (Adaptive/Blue/Green/Amber/Pink/White); own-colour picker + bg tint planned |
| App theme System/Light/Dark/AMOLED | Islandify L304; Arnav L324 dark/light/AMOLED | **In app**: Settings theme choice (stored; light rendering planned) |
| Language EN/Hindi | Islandify L305, L345-346 | **In app**: Language EN/Arabic/Hindi choice (stored; translation planned) |
| Frosted vs pure black | mukto/gggy locked | In app (existing) |
| Adaptive album colour | mukto | In app (existing) + accent choice |
| Character / wide pill (Atoll extras) | gggy default OFF | In app (existing) |

## B. Placement
| Option | Source | Status |
|---|---|---|
| Shape presets Small/Normal/Large/Wide/Tall | Islandify L284 | **In app**: Shape preset — wired size offsets |
| Left/right + up/down position 1dp steps | Islandify L284-285; Arnav L536-538 1px fine tune | **In app**: Left/right, Up/down dp sliders — wired window offset |
| Auto align with front camera / calibrate mode, camera padding, manual camera X/Y/radius, guides | ajitpal L164 calibrate; Islandify L285, L341; Arnav L236-238, L530-548 | **In app**: Auto centre toggle; camera calibration = ROM (tablet has no cutout; pill below status bar) |
| Per-activity length/height/card size | Islandify L285 | Planned (global size in app) |
| Bubble size/gap/up-down/opacity/swipe-clear distance | Islandify L297 | **In app**: Bubble size/gap + show toggle — wired; opacity/swipe planned |
| Message card width/up-down/corner/text/opacity/accent strength/lines/auto-scroll/buttons/bubbles row/swipe distances | Islandify L299-300 | **In app**: Card corner/opacity, Message lines — wired; rest planned |
| Banner width/height/up-down/corner/text/opacity/glow/second line/badge | Islandify L302 | **In app**: Banner width/height, second line, count badge toggles; width/height wired |

## C. Duration / behaviour
| Option | Source | Status |
|---|---|---|
| Auto-collapse time, show time per activity, glow flash duration | Islandify L290 | **In app**: Auto-collapse s (0=never), Pop-up show time s — wired |
| 4 assignable swipe gestures (dismiss/clear/open/track/volume/flashlight/show next…) | Islandify L255-256, L292 | **In app**: Swipe action choice (Cycle/Track/Dismiss, stored; cycle wired, track/dismiss wiring planned — must not break locked swipe) |
| Tap action preview vs open app (Behaviour) | ajitpal L238 | **In app**: Tap pill Expand/Open app — wired |
| Visibility: show when Unlocked/Screen on/Always, home-only, hide in own app, hide landscape, tap outside close | Islandify L292-293 | **In app**: Hide landscape (wired), Tap outside, Hide fullscreen toggles; show-when/home-only planned |
| Quiet hours, hide in games/video | Islandify L293 | **In app**: Quiet hours + start/end — wired peek gate; games hide planned |
| Idle pill time/battery/alarm/calendar (+date/unread/network) | Islandify L194, L293; ajitpal L186-187 info pill | **In app**: Idle pill OFF default + time/battery/date/alarm/unread toggles (render planned — idle stays hidden until mukto enables+verdict) |
| Flashlight pill + brightness slider | Islandify L196; Arnav L310 | Toggle in app; brightness slider planned |
| Camera/mic banners, vibration feedback | Islandify L293-294 | **In app**: Recording toggle, Haptics toggle — haptics wired |
| Swipe also clears notification, open card on song change, keep pill paused, Apple-style music card, music/timer/downloads as bubbles | Islandify L294-295 | **In app**: Keep paused, Open on song toggles (stored); Apple card/bubbles planned |
| Activity priority reorder | Islandify L198-199, L295 | Planned — locked order until mukto decides |
| Lock-screen privacy hide text/photos | Islandify L295; ajitpal L203 | In app (v0.52 text hide); photo hide planned |
| Reduced motion, large text, 48dp, TalkBack | ajitpal L201; Islandify — | In app: Reduced motion; TalkBack/large-text live owed |
| Expressive motion toggles: icon flight, art glide, squash, speed corners, magnetic detents, throw-dismiss, odometer, arrival pulse, lens glint, blur-in, tilt, sound | Arnav L260-266, L272-274 | Planned batch — each switchable, perf gate |
| Motion presets Natural/Snappy/Soft/Elastic/Custom stiffness/damping | Arnav L252, L326 | Planned (animation speed slider in app now) |
| Gestures settings, touch area strip | Arnav L608-611, L649-653 | Planned/ROM |
| Blend with One UI: seamless status bar, replace pop-ups, match anim speed, unlock bloom | Arnav L493-505 | Planned/ROM (secure-settings grant) |
| Status-bar cleanup icon blacklist | Arnav L447-461 | ROM planned |

## D. Activities / glimpses (per-activity switches)
Islandify L157, L163-192 (Activities tab, Apps tab); ajitpal L164-203.
**In app v0.53 switches**: Media, Notifications, Charging, Timer, Navigation,
Calls, Downloads, Delivery/rides, Low battery, Flashlight, Recording,
Calendar; glimpses Bluetooth, System, Offline/online, Airplane, Hotspot,
NFC, DND/silent/vibrate, Wi-Fi, VPN, Unlock; Silent notifications;
per-app block (v0.52). Wired gates: media/charging/notifications/call/nav/
quiet/individual glimpse ids. Others stored, source wiring in Batch 3.
Also from repos, planned: payments glimpse (ajitpal L176), live scores
(L174), meeting/calendar module (L214), weather/AQI (L221-222), scanner
(L224-225), screen recorder module (L218-219), automation bridge (L216),
monitor RAM/network/CPU/temp/FPS (Arnav L318), screenshot preview (L312),
local API (L320, L711-744), charging themes/graph/limit coach (L294-295),
up-next + volume in media (L286-287), group-chat stacked avatars (L289).

## E. App / settings shell
| Option | Source | Status |
|---|---|---|
| Tabs Island/Modules/Settings; Home/Activities/Customize/Apps/About | ajitpal L197; Islandify L260-270 | Single scroll sections now; tabs planned if mukto wants |
| Live preview Pill/Banner/Card × Message/Music/Timer/Charging/Call/Earbuds | Islandify L260-262; Arnav L324-326 live preview, Island Studio drag edges, Motion lab | Preview card exists; per-state preview + Studio planned |
| Test on real island samples | Islandify L261-262; Arnav L568-576 developer tools | **In app**: Test charging/expand; full sample set planned |
| Settings search jumping to setting | Islandify L276-278 | **In app**: Search settings filter |
| Advanced collapsible section | Islandify L277-278 | Planned |
| Apps search, show system, Allow/Block all | Islandify L268 | Per-app block exists; search/all planned |
| Backup/restore settings file, Reset everything | Islandify L305-306 | **In app**: Backup/Restore via clipboard JSON + Reset — working |
| QS tile on/off | ajitpal L199; Islandify L308 | Planned (ROM Extra Features authority) |
| Onboarding/setup, keep-running guide, About/diagnostics, What's new, share QR, debug HUD | ajitpal L197, L301; Islandify L270-272; Arnav L324-332 | Setup rows exist; rest planned |
| Tools 25+ long-press, inbox/OTP, AI/meeting/speech modules, updater module | ajitpal L189-191, L205-228 | **Decision for mukto** — previously rejected by us, now listed, not built |
| Per-app rules/colours/motion, privacy levels | Arnav L289-290, L328 | Planned |

## Honest gaps v0.53
- Stored-but-not-yet-wired: app theme light rendering, language translation,
  swipe track/dismiss, keep-paused/open-on-song, idle-pill render,
  banner second-line/badge gates, several activity source gates.
- Screenshot-verified: settings top + Customize Appearance/Placement
  (island-customize-v0.53.png). Slider effect on live pill not yet
  screenshot-compared; hands-on verdict owed.
- Perf gates not re-measured this build.

## v0.54 update
Exhaustive inventory supersedes gaps above: see
`island-repos-exhaustive-inventory-2026-12-19.md`. Dead/stored-only options
wired in v0.54; remaining partials listed there §D honestly.
