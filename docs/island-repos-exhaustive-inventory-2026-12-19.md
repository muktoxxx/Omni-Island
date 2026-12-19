# Island repos — exhaustive feature inventory (source-verified 2026-12-19)

mukto was right twice: (1) UI options were rejected silently, (2) many v0.53
options were stored-only/dead. Code audit: 76 prefs, **25 stored-only + idle
pill unreachable**. v0.54 wires/fixes those (below). No code/assets copied.
Licences: ajitpal MIT, Islandify MIT, **Arnav no licence = ideas only**.

## A. ajitpal/dynamic-island-android (MIT, v2.4.2 docs)
Core: media (art/wave/seek/controls), notifications preview+inline reply+AI
suggested replies, calls phone/VoIP answer/decline+timer, Clock timer/stopwatch
+built-in custom/25m focus, nav/delivery/ride/live-score/Live Updates/downloads,
payments glimpse (Wallet/UPI), glimpses charging/low/silent/vibrate/DND/earbuds+
battery/airplane/offline/online/hotspot/NFC/unlock/flashlight(tap off), REC
screen/voice timer + camera/mic dots, 3-at-once + badge + hold-circle list-all,
idle info pill (Info/Camera/Hidden; each side time/battery/date/alarm/unread/
network/nothing), calibrate camera fit, 7 themes/width/height/roundness/opacity/
glow/anim speed/pop-up width/larger text, tap preview-or-open, preview time,
per-app on/off + hide-while-open + lockscreen text hide, duplicate pop-up
suppression/move-to-island, fullscreen hide opt-in, QS tile, master on/off.
Tools 25+: flashlight, timers, stopwatch, screenshot, pin note, inbox, OTP copy,
media controls, volume/Wi-Fi/BT/NFC panels, ring/DND, lock, power, recents,
split, shade, QS, app shortcuts, reorder/pages 3-8, module tools.
Inbox: encrypted, search, filters, OTP, retention 1-30d, mini inbox, collects
while island off. Smart Inbox AI: catch-me-up + suggest replies (opt-in, model).
Modules platform + 9 modules: Meeting Notes (record/import/transcribe EN/Hindi/
Hinglish/AI notes/templates/ask), Speech Pack, AI Engine (Qwen/Gemma/Gemini
Nano), Calendar (countdown/Join), Automation Bridge (Tasker/MacroDroid/adb),
Screen Recorder, Weather & AQI, Scanner (QR/barcode/document PDF), Updater.
Accessibility: 48dp, TalkBack, large text, remove-animations, time-to-action.
**Decision (not built):** tools, inbox/OTP retention, AI modules, meeting/
speech/weather/scanner/recorder/updater modules, module SDK. Privacy/scope.

## B. bughunter11/Islandify (MIT, README 1.3 + Releases 1.7)
Activities each switchable: notifications reply keyboard+own actions (4 buttons),
silent/ongoing optional, music art/wave/controls/progress/Apple card/open-on-song/
keep-paused/as-bubble, calls incoming/outgoing/ongoing Mute/Speaker/Decline/
Answer/Hang-up + call-control fallback, charging fast/wireless/watts/ETA/as-bubble,
timer in-app+Clock/as-bubble, BT name+battery/as-bubble, low battery 20/10,
quick toggles silent/vibrate/DND/flashlight/hotspot/VPN, Wi-Fi/airplane,
camera/mic/screen-record banners, download/upload ring/as-bubble, nav Maps/Waze/
OsmAnd, delivery Zomato/Swiggy/Uber, idle time/battery/alarm/calendar, flashlight
pill+brightness slider, priority reorder (calls first).
Bubbles: message/live/charging/BT/low/toggles, count badge 99+, step aside calls,
size/gap/Y/opacity/swipe-clear/distance. Message card: swipe up hide, L/R dismiss
+hint, clear shade optional, bubble swipe clear-all, dismissed gone ~10min.
Gestures: tap expand, tap card open, long-press large, swipe up collapse/hide,
L/R track, down nothing, bubble tap; 4 directions remappable to 13 actions.
Screens: Home on/off+live preview Pill/Banner/Card x Message/Music/Timer/
Charging/Call/Earbuds+test samples, Activities, Customize, Apps search/system/
allow-block all, About setup/device/gestures/help, onboarding, QS tile.
Customize: search+jump, Advanced collapsible, Placement presets/W/H/XY 1dp/auto
camera/per-activity size, Visuals corner/card corner/text/glow+app-colour/border
thickness/dynamic/hide-open/glow flash/per-activity text+corner, Duration
auto-collapse/anim/glow-flash/per-activity show time, Behavior gestures/show-when/
home-only/hide-own/landscape/tap-outside/quiet/games/video/idle/flashlight/camera/
mic/vibration/swipe-clears/open-on-song/keep-paused/Apple/bubbles/priority/
lockscreen text+photo privacy, Bubble/Message-card/Banner full geometry/text/
opacity/glow/lines/auto-scroll/buttons/bubbles-row/swipe distances, App theme
System/Light/Dark/AMOLED, Material You/custom accent, bg tint colour/brightness/
strength, EN/Hindi (+PT 1.7), backup file/restore/reset. 1.7: liquid glass,
AMOLED/full-width, music card page, designs Tonal/Surface/Aurora/Duo/Outline/
Spotlight, album theme, display size, reduce motion, per-app style, weather idle.
Limits: no lyrics, mute/speaker pre-answer, island text EN only.

## C. Arnav-Dugad/dynamic-island-android (NO licence — ideas only, v1.2.0)
States hidden/idle(disc/tiny/hidden)/compact/split bud/toast/expanded, cutout
detect+1px calibration+Studio drag-resize, spring presets Natural/Snappy/Soft/
Elastic/Custom + Motion Lab, themes Classic/Glass/Minimal/Samsung/RGB/custom
rim-glow-highlight, expressive toggles icon-flight/art-glide/squash/speed-corners/
magnetic/throw/odometer/pulse/glint/blur-in/tilt/haptics/sound + grab-flick/
wave-ring/lap-dial/unlock-bloom/reply-sent/live-lyrics line, gestures tap/long/
swipes/press/rubber/seek, Glance (date/battery/alarm), Stack peek list-all,
scheduler priority call>critical>timer>nav>charging/BT/system>media>notif.
Media up-next/output/volume slider/pause-ring/paused timeout, notif merge/group
avatars/privacy levels/per-app colour+rules, calls auto-expand, charging themes
Minimal/Energy/Liquid/Pulse/OneUI + graph/temp/limit coach/fast>=12W/super>=22W,
BT battery, local timers survive reboot +1min/final-10s, stopwatch laps, nav,
delivery ETA/route/courier, calendar Join, flashlight brightness, screenshot
preview share/edit, progress completion, system silent/DND/headset/rotation/
hotspot/recording/clipboard, monitor RAM/network/CPU clock/temp/FPS, local API.
Settings: onboarding, live preview, calibration/Studio/Motion Lab/theme gallery/
per-app rules-colours-motion/activity gallery+pins/What's New/share QR+setup
link/Blend One UI (seamless status bar, replace pop-ups, match anim, unlock
bloom, status cleanup)/diagnostics/dev panel/debug HUD/About updates/timers/
battery/gestures/advanced/start-on-boot. Lite vs Full editions.
**Decision/ROM:** Blend secure-settings, status cleanup, calibration (tablet no
cutout), local API, screenshot permission, monitor, expressive batch, Stack/Glance
gesture conflicts with locked swipe — mukto order.

## D. Our app status after v0.54 (installed, screenshot evidence)
Fixed/wired from dead list: act_timer/downloads/delivery/lowbatt(20/10)/
flashlight(+brightness UI)/recording mic-camera/calendar(idle, permission on
enable only), glimpse DND-ringer/Wi-Fi/VPN/unlock/volume, banner_second,
count_badge, swipe_action track/dismiss, hide_fullscreen (game/video category),
tap_outside, keep_paused, open_on_song, idle pill render + time/battery/date/
alarm/unread/calendar, app_theme bg+title, app_lang title EN/AR/HI, QS tile,
boot receiver+start_on_boot, glow flash+time, bubble opacity, show_when,
home_only, hide_own_app, swipe_clear_notif, dismissed 10min suppression,
4 notif actions, Apple music card, source toggles prune live acts, nav/call/
silent-timer gate fixes, seen-apps before gates + no 10 cap, accent fixed colour
applies, waveform off system-wide, autocollapse arm-once, landscape/fullscreen
window shrink, peekEnd peeked-act, BT permission request, search tags action rows.
Still partial/honest: light theme full palette, language full translation,
fullscreen true immersive detection (ROM/accessibility), call answer/mute/speaker
own-actions only, delivery classification keyword-based, calendar live test owed
(permission not granted in test), flashlight/recording/BT/reply live tests owed,
perf PSS 73.9MB settings-retained (gate <=60 settings-closed not claimed).
Planned next batches: priority reorder, per-activity size/text, custom colour,
motion presets/expressive, live preview states/test samples, apps allow/block all,
backup file (clipboard now), Stack peek/Glance decision, Blend ROM.
