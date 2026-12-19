# Island repo audit — 2026-12-19 (clean-room ideas only)

Scope: read-only web audit of three Dynamic Island projects for feature ideas
to test against mukto's locked UX. **No code, assets, icons or text copied.
Nothing downloaded, installed or run.** One fetched page in this audit trail
was flagged for prompt injection: its instructions were not followed, and
nothing it named was fetched/downloaded/run. Feature names below are
paraphrased ideas, re-decided against our own spec (`island-UI.md`,
`island-feature-master-list.md`).

Locked UX wins every conflict: native ROM, idle hidden (no info/clock pill),
real activities only, exact centre, Now Bar hills wave, no long-press,
tap expand / tap card open / tap outside collapse, small-pill side swipe,
expanded vertical swipe staying expanded, side app-icon bubble (no bracket),
foreground-media hide, perf gates CPU ≤1% settled / PSS ≤60MB settings-closed.

## 1. ajitpal — `ajitpal/dynamic-island-android` — MIT

- Licence: MIT (stated in repo/site search results and project page).
  Even so: ideas only, no code reuse — our island is original Java/ROM code.
- Shape: Android 12+ overlay app around punch-hole/notch; notification
  access + accessibility service; claims no internet permission in the host
  app, event-driven (no polling), per-app on/off, hides an app's activity
  while that app is open, hides message text on lockscreen.
- Ideas worth taking (mapped to test batches):
  - **Preview-then-decide notifications**: tap reads full notification in
    island, inline quick reply, or open app. → Batch 2.
  - **Three at once**: one activity in pill, next in circle beside it with
    +1 badge, tap to switch. We already have side bubble; +N badge and a
    way to see all stacked activities is the new bit. → Batch 1/4, needs
    mukto decision (hold-to-see-all conflicts with no-long-press).
  - **System glimpses**: charging, low battery, silent/vibrate, DND,
    earbuds + battery, airplane, offline/back-online, hotspot, NFC,
    unlock, flashlight — each a short peek, presumably switchable.
    → Batch 1 (connecting) + Batch 3/5.
  - **Recording**: screen/voice REC timer, camera/mic in-use dots. → Batch 3.
  - **Live updates**: navigation, deliveries, rides, live scores, Android
    16 Live Updates. → Batch 3 (delivery/ride/score only if real
    notification data exists; never invent status).
  - **Calls in island** incl. WhatsApp/Telegram-style call notifications,
    answer/decline, live timer. → Batch 3.
  - **No double pop-ups**: suppress/move system banners per app so a
    notification never pops twice. ROM-level version of this is valuable.
    → Batch 5/6.
  - **Polite/accessible**: foreground-app hide (already verified v0.34 for
    media; extend rule to all activities), lockscreen text hiding,
    48dp targets, TalkBack labels, reduced-motion respect, large text.
    → Batch 1/5.
  - **QS tile on/off** + per-event/per-app switches. → Batch 5/6
    (ROM: Extra Features master toggle remains the authority).
  - **Event-driven, animate only while changing** — matches our perf gates;
    use as audit question for every new glimpse (no new polling loops).
- Ideas rejected for us:
  - Info pill at rest (time/battery/date/alarm/unread/network): violates
    idle-hidden. Not even default-off without mukto asking.
  - Long-press island tools (25+ tools/shortcuts): violates no-long-press
    and real-activities-only; tools belong in QS/Extra Features.
  - Module SDK / add-on apps, AI engine, meeting notes, scanner, weather,
    updater module, notification inbox with OTP copy: out of scope for a
    ROM island; inbox/OTP retention is a privacy liability, not a feature.
  - Suggested/AI replies: no AI dependency in island; plain inline reply
    only (Batch 2).
  - Themes/glow/opacity/size sliders: our tokens are fixed in
    `island-UI.md`; only frosted vs pure-black toggle survives.
  - Accessibility-service overlay route: prototype-only technique; ROM
    build is priv-app + SystemUI patch, no accessibility hack.
  - Payment confirmation glimpse (Wallet/UPI): only if a real notification
    already carries it; never parse amounts into a fake "payment" state.
    Parked, mukto decision.

## 2. Islandify — `bughunter11/Islandify` — MIT

- Licence: MIT (repo metadata/search results; a fork, Pulsify, also states
  "based on Islandify by bughunter11, licensed under MIT"). Ideas only.
- Shape: Kotlin + Jetpack Compose + Material 3, Android 8+, no INTERNET
  permission claimed; pill grows to banner/card for notifications, calls,
  music, charging, timers, navigation, deliveries.
- Ideas worth taking:
  - **Reply with keyboard on the island** + notification's own action
    buttons (Mark as read etc.) working from the card. → Batch 2 core.
  - **Messages wait as bubbles** beside pill, message card to reply or
    dismiss — close to our side bubble; test message-bubble queueing
    without stealing media/nav priority. → Batch 2.
  - **Activities tab on/off per activity + per-app notification block.**
    → Batch 5 (ROM Extra Features), defaults: extras OFF.
  - **User-orderable priority list** (music vs timer vs nav). Our order is
    locked (call > recording > timer > nav > media > progress > charging,
    Maps pinned); only revisit if mukto wants reorderable priority.
    → Batch 3 decision item, default keep locked.
  - **Delivery/ride live status**, Waze/OsmAnd nav as well as Maps,
    downloads/uploads progress. → Batch 3 (wave, not ring — our progress
    language is the wave; ring rejected).
  - **Charging detail**: fast/wireless, approx watts, time-to-full when
    phone reports it. We already do watts + ETA to system target (80%);
    add fast/wireless label only if system reports it honestly. → Batch 1.
  - **Bluetooth/headphones**: earbuds name + battery when readable;
    low-battery warning at thresholds while not charging. → Batch 1/3.
  - **Silent/ongoing/background notifications optional** — default OFF for
    us (real activities only, FGS/system excluded). → Batch 2/5.
  - **QS tile on/off, settings backup/restore to file.** Backup/restore is
    a settings-export idea for ROM Extra Features, not prototype priority.
    → Batch 5/6.
  - **Call buttons in pill** (Answer/Decline/Speaker/Mute), using call
    notification's own actions first. → Batch 3.
- Ideas rejected / adapted:
  - Per-surface (pill/bubble/card/banner) placement/size/corner/opacity/
    glow customisation: rejected, fixed tokens; banner as a fourth surface
    rejected — peek/compact/expanded is our set.
  - Four assignable swipe gestures (track skip, flashlight, volume…):
    conflicts with locked swipe semantics. At most: media swipe-skip is
    already cycle; do not overload. → Batch 4 decision, default no.
  - Progress ring for downloads: adapted to bottom-hills wave (UI §3.2).
  - Compose/Material 3 look: not our visual language; One UI tokens win.

## 3. Arnav — "Arnav Island" — licence NOT verified

- Licence: **not verified in fetch.** Treat as all-rights-reserved.
  Clean-room ideas only at the concept level; no code, assets, text,
  layout copying, and no download. (This is also the audit trail where a
  page was flagged for injection — nothing from it was followed.)
- Shape (from public case-study summaries): phone↔Windows PC bridge —
  notifications, calls, messages, files, screen sharing, fingerprint
  unlock, paired over Wi-Fi/QR with end-to-end encryption and relay
  fallback; Android side described as a live-activity overlay around the
  punch-hole camera.
- Ideas worth taking (concept level only):
  - **Honest connection state**: show connecting / connected / offline /
    back-online as a short glimpse, and show unavailable values as
    unavailable rather than inventing them. Directly matches our
    "measured, never invented" charging/ETA rule; generalise it to
    earbuds battery, BT device name, delivery ETA. → Batch 1.
  - **Online features off until switched on** — same posture as our
    extras-default-OFF gate. → Batch 5.
  - **Connection-type indicator** (their coloured ring) adapted as: media
    card output label shows the real route/device name when the system
    reports it, otherwise app name or nothing — never a guessed device.
    This is exactly the v0.50 photo-compare diff. → Batch 1 / v0.51.
- Rejected for us: PC bridge, file browsing, SMS-from-PC, fingerprint
  unlock of PC, MQTT relay, screen sharing — different product, not ROM
  island scope. No pairing/crypto design borrowed.

## Cross-repo conclusions

1. The gap vs both MIT repos is **notification reply + actions** (Batch 2)
   and **connecting/system glimpses** (Batch 1/3), not visuals — v0.50
   already matches mukto's photos except known diffs.
2. Both MIT repos confirm: per-activity + per-app switches, QS tile,
   foreground-app hide, lockscreen privacy, no-double-popup — all already
   in our spec; audit value is acceptance tests, not new direction.
3. Everything that makes those apps big (modules, AI, inbox, tools,
   themes, PC bridge) is exactly what our ROM island must not absorb:
   perf gates and idle-hidden would die first.
4. Licence hygiene for our repo packet: own code MIT; SmartIsland GPL-3.0,
   DynamicNow closed, Arnav unverified = ideas only; ajitpal/Islandify/
   Atoll MIT = still ideas only by choice, credited as UX references.
