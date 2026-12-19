# Dynamic Island — UI Design System

One visual language for every live activity, system-wide. If a state cannot be
drawn with these tokens/components, extend this file first, then the code.
Reference feel: One UI 9.5 Now Bar + iOS Dynamic Island + Pixel wavy seek.
Clean-room: no copied assets, icons are vector-drawn in code.

## 1. Principles

1. **Real activities only.** No demo clocks, fake progress, or placeholder data.
   Idle = hidden completely (window shrinks to 1×1, no touch interception).
2. **One progress language: the wave.** Every determinate progress (media seek,
   timer, route, download, charging) is a wave, never a straight bar.
   Default form is the filled flowing-hills wave; the one sanctioned variant
   is the charging expanded card's glowing Pixel wavy line (§3.2), same fill
   edge/thumb/marker grammar. Indeterminate = flowing wave with no fill edge,
   never a fake percentage.
3. **Wave never covers content.** Compact: thin hills along the bottom edge,
   behind text. Expanded: wave sits in its own band below the header.
4. **One accent per activity**, used at the key moment only (wave fill, live
   value, primary button). Everything else is neutral black/white/grey.
5. **No duplicate glyphs.** A value is shown once. No battery outline icon next
   to a percent, no pill ghost under the expanded card, no second waveform.
6. **One UI-native, not Xiaomi/AI-slop.** Expanded cards are flat neutral
   (`#191A1D`→`#141518`), no accent wash, no coloured gradient, no big stat
   columns. Accent appears only in the wave and the one live value. Fewer,
   smaller numbers beat a dashboard: if a value doesn't change a decision,
   it doesn't ship (no temp/voltage/source clutter on charging).
7. **Perf is a design token.** Settled CPU ≤1%, PSS ≤60MB settings-closed,
   wave animates only while its activity is visible and live, diff-guarded
   renders, no per-second full render. A prettier state that thrashes fails.

## 2. Tokens

| Token | Value | Use |
|---|---|---|
| `surface.compact` | `#000000` pure black | compact pill + bubble, always |
| `surface.expanded.glass` | flat neutral `#191A1D`→`#141518`, frozen-blur art (media only) | expanded card, frosted ON |
| `surface.expanded.black` | `#000000`, no tint/blur | expanded card, frosted OFF |
| `stroke.inner` | white 20% , 0.8dp | pill/card inner stroke |
| `highlight.top` | white 15% 1px line | top edge light |
| `text.primary` | `#FFFFFF` | title, live value |
| `text.secondary` | `#B8BDC7` | subtitle |
| `text.tertiary` | `#9AA1AD` | meta labels, times |
| `accent.media` | from album art (brightened, sat ≥0.5, val ≥0.88) | media wave/controls |
| `accent.timer` | `#FBBF24` amber | timer/stopwatch value, wave, primary action |
| `accent.nav` | `#3B82F6` blue | route wave |
| `accent.power` | `#34D399` green (charging) / `#F87171` (≤15%) | charging wave/percent |
| `accent.call` | green | call state |
| `chip.fill` | accent 20% alpha | leading icon chip background |
| `button.neutral` | white 15% | secondary actions |
| `button.primary` | activity accent, dark text `#1A1405` | Pause/Resume/Lap |

Type (system sans, medium for values): expanded title 17.5–18sp, subtitle
13.5sp, compact title/value 13.5sp, meta 11.5sp, big live value (timer 30sp,
charging % 24sp, watt/ETA 15sp). Live numbers never change width class while ticking
(tabular feel via fixed reserve width, right-aligned).

Geometry: compact pill h=38dp r=19, peek 344×66 r=33, expanded w≤480–510
r=30, bubble 32dp circle centred with pill, pill exactly top-centre
(portrait + landscape), pad 18dp expanded / 5dp compact lead.
Radii are a hierarchy (19 pill / 30 card / 13 chip / full-round buttons),
not one radius everywhere.

Motion: spring morph (stiffness 390 expanded / 520 compact, damping
0.78/0.86), press squash 0.965, haptic on drag start, peek 3.6s then shrink,
adaptive colour crossfade 520ms. No endless decorative loops: wave motion
only while media plays / chronometer runs / charging wave is visible.

## 3. Components

### 3.1 Compact pill (all activities, same anatomy)
`[lead chip/art 28dp] [title or live label] …… [trailing live value]`
+ thin bottom-edge hills wave when the activity has progress or is live media.
No prev/next in pill. No battery icon. Trailing value is the one number that
matters: media = equaliser/wave, timer = remaining, stopwatch = elapsed,
nav = distance/ETA, download = %, charging = %.

### 3.2 Wave progress (the only progress component)
Filled flowing hills (2 layers, adaptive gradient) up to the playhead,
muted track after, ring thumb (accent fill, white ring) at the edge.
- Expanded: full-width band, h≈28dp, meta labels under (elapsed / remaining,
  % of route, % complete, ETA).
- Compact: same hills compressed to bottom edge, fill edge = fraction,
  no thumb, height ≤3.2dp so text stays readable.
- Indeterminate (stopwatch, unknown download): hills flow, no fill edge/thumb.
- Milestone marker (charging 80%): small white tick only, no numeric label
  (the ETA row already says "To 80%"; a second `80` overlaps it).
- **Charging expanded variant — glowing wavy line** (mukto reference,
  2026-12-19): thick sine stroke (core 4.6dp, amp 3.4dp) in charging green
  brightening toward the thumb, layered-alpha glow under the core (no shadow
  layers — they don't render on the hardware canvas), muted grey remainder
  track, glowing thumb riding the wave at the fill edge, tick-only target
  marker. Wave flows only while the charging card is open and charging;
  compact charging keeps the bottom-edge hills. Info stays ours — header %,
  watts, ETA to system target — not the reference's battery icon / voltage /
  "Target limit" text.

### 3.3 Expanded card (same skeleton every activity)
Header row: lead chip/art 44–56dp, title 17.5sp, subtitle 13.5sp,
big live value right (30sp where the number is the point).
Then wave band. Then actions row (pill buttons, primary = accent).
Tap card body = open app; tap outside = collapse; slide-down = multi-window
drag zones (thin One UI outlines, small labels, dark Cancel).

### 3.4 Second bubble
32dp black circle beside pill, next activity's icon, accent dot.
Maps nav pinned primary (media = bubble, never steals); manual cycle holds 15s.

### 3.5 Peek
344×66, single layout (no compact+expanded crossfade ghost), title+sub+value,
shrinks to compact after 3.6s. Progress updates never re-peek.

## 4. Per-activity states

| Activity | Compact | Expanded |
|---|---|---|
| Media | art + title + bottom hills, foreground app hides it | art, title/artist, wavy seek + bottom hills, controls |
| Timer | clock chip + label + remaining amber, bottom wave = remaining fraction | big remaining, ends-at + total, wave, Cancel/Pause |
| Stopwatch | clock chip + label + elapsed, flowing wave (minute cycle) | big elapsed, wave, Lap/Stop |
| Maps nav | arrow chip + instruction, bottom wave = route fraction | instruction, ETA, wave + % of route, Exit |
| Download | icon + name + %, bottom wave | name, wave + % complete |
| Charging | bolt chip + **% only, no battery icon**, bottom hills = charge fraction | 420×148 card: header %, one small row — **watts** left, **ETA to system target** right — glowing wavy line + target tick |
| Call | green chip + caller + duration | caller, duration wave, answer/decline actions |
| Notification | app icon + title | title/body, open on tap |
| Idle | hidden | — |

Charging numbers are measured, never invented: watts = battery current ×
voltage from `BatteryManager` (average preferred, now fallback; sign shown
honestly as net draw if plugged but discharging). ETA follows the user's own
system Battery-protection setting, read live from `Settings.Global`:
`protect_battery` mode 1 (Maximum, verified on tablet: charging stopped at
exactly 80%, `mProtectBatteryMode=1`, `mProtectionThreshold=80`) → ETA to
`battery_protection_threshold` (80%), scaled from
`computeChargeTimeRemaining()`; any other mode → ETA to full. One ETA only,
never both. Wave marker sits at the target and is hidden when target is
full. If the system reports no ETA, show `—`, not a guess.

## 5. Acceptance checklist (every state, before claiming done)

- [ ] Screenshot/video evidence on tablet, checked then deleted (privacy)
- [ ] No straight progress bar, no duplicate glyph/value/waveform
- [ ] Wave behind/below content, text fully readable
- [ ] Exactly centred pill, bubble centred with it, portrait + landscape
- [ ] Settled CPU ≤1% with Maps+media live, PSS ≤60MB settings-closed
- [ ] Idle hidden, foreground-media hidden, own/system notices excluded
- [ ] Frosted ON tinted / OFF pure black, both checked
- [ ] Old APKs deleted after install, version label = real package version

### 3.6 Swipe gestures (video reference, Short sRDRQi7kMWs, 2026-12-19)
Corrected from mukto's photos 2026-12-19 (v0.49): SMALL pill swipes
SIDEWAYS to cycle (side app-icon bubble beside it, no bracket; bubble tap
cycles too); EXPANDED card swipes TOP/BOTTOM, stacked cards, staying
expanded (up = next, down = previous). Tap expands with spring morph.
Axis-locked finger-tracking slide (neighbour enters clipped inside the
surface), width/height morph by swipe progress, commit at 28% span or
>650px/s flick with haptic tick at threshold, cancel springs back with
slight elastic overshoot, single activity rubber-bands. Compact swipe-up
dismisses only dismissible, compact slide-down = multi-window drag
(expanded down-swipe cycles instead). Expanded music = photo layout:
art background, output/app row top, bold title, wavy seek, elapsed/total,
bottom row + / prev-pause-next dark circles / cast.

### v0.55 symmetry + emergence (mukto photos 2026-12-19)
- Whole connecting unit (pill+neck+bubble) exactly top-centre, not pill alone.
- Bubble diameter capped at pill height, vertically centred, SAME material
  (theme/glass/opacity) as pill; neck is mirrored concave liquid curves.
- Compact swipe / bubble tap: incoming activity emerges from the bubble —
  surface grows out of bubble side, icon travels bubble→lead, bubble swells,
  neck thickens, old content exits opposite. Expanded keeps stacked slide.

## v0.57 symmetry / glimpse expiry (2026-12-19)
- Bubble diameter = pill height exactly, overlaps pill edge 4dp, neck symmetric; whole unit (pill+bubble) top-centre; press-scale about unit centre.
- Compact pill and peek banner shrink-wrap measured content (no empty right half).
- Glimpses (Wi-Fi, silent/vibrate/ring, volume, airplane, hotspot, NFC, BT, headset, net, VPN, unlock) are transient: one at a time, own per-activity expiry = peek time, then removed completely; island hides if nothing else is live. Same for unplugged/low-battery power peek. Charging stays.
- Each glimpse has its own glyph (Wi-Fi arcs, bell-slash silent, speaker volume, bolt power...) — never the envelope.
- Compact swipe: incoming surface grows out of the bubble (clipped reveal, content travels from bubble), bubble merges into pill; after commit the new bubble pops out elastically.
- Island auto-starts after reinstall/update via notification-listener connect, unless user pressed Stop island / tile off.

## v0.58 geometry rule (mukto portrait photos 2026-12-19)
- Expanded caps are orientation-aware: portrait media 460 / power 420 /
  other 440 dp; landscape 620 / 560 dp. A fixed 620 dp cap is a slab in
  portrait. Timer card 132 dp portrait / 148 landscape.
- Connecting pill: bubble smaller than pill (height-6 dp), real 7 dp
  gap, liquid neck only. Bubble = pill height overlapping = one fused
  pill, rejected.
- Compact timer/power shrink-wrap measured text; no empty middle.

## v0.61 morph twitch fix (2026-12-19)
- Open/close morph is ONE deterministic time-based progress
  (smootherstep, 400ms expand / 340ms collapse, zero end velocity, no
  overshoot) shared by width/height/corner. No per-axis spring ODE.
- Content updates (media position, charging watts, notifications)
  never snap geometry mid-morph; they retarget from current size.
- Pill centres on the actual laid-out view width, not requested
  window width (async updateViewLayout shifted it for a frame).
- Bubble size = compact pill height, never current morph height;
  bubble space reserved while expanded so window formula is stable.
- Press squash is time-based (90ms), not per-draw stepping.

## v0.62/v0.63 twitch root cause (frame capture 2026-12-19)
- v0.61 still twitched: screenrecord frames showed the pill jumping
  ~490px right for 3 frames on expand. Cause: CENTER_HORIZONTAL
  gravity - SurfaceFlinger applied the window resize before the
  recentring, pill drawn centred in the NEW width at the OLD origin.
- Fix: gravity TOP|LEFT, constant lp.x anchored to a fixed virtual
  width (fixedWinW), pillLeft() from that same fixed width, window
  width always fixedWinW. Height may vary (top-anchored, lag clips
  only). Window origin and pill local coords never move with state.
- Content: compact fades out morph 0..0.3 anchored top row; expanded
  fades in 0.25..0.75, drawn at final size reveal-clipped to the
  morphing card (no non-uniform squish, no double-drawn ghost text).
- Bubble morph-gated (fade/scale, compact axis), not expanded-flag
  gated (vanished on expand, popped mid-card on collapse).
- Peek timer must not delete a card the user expanded during peek.
- Transparent side areas of the fixed-width window return false on
  touch DOWN (tap-through unverified on device).

## Placement / minimize (v0.64, mukto: "blocking some view")
Research: ColorOS Aqua Dynamics = status-bar bubble/card, swipe up/left/right
collapses; HyperOS Super Island = auto-hide TTL, "less in landscape", swipe
side to hide, per-app spotlight off; Apple Live Activities = compact/minimal
presentations, swipe to hide, per-app off (iPad: lock-screen only, no island).
Implemented: Placement mode (Smart tuck default / Below status bar / Top left /
Top right). Smart tuck overlaps compact pill 11dp into the status-bar strip
(16dp minimized), expanded card stays below. Auto-minimize after 6s default
(3s landscape, never call/nav/recording, stays full on home screen) to
Icon+value / Icon only / Hidden-until-next-event. Swipe up compact =
minimize, again = hide until next event; tap mini = restore; new peek/track
restores. Settled minimized window shrinks to the mini pill (225x94px vs
1212x106) so transparent area stops eating touches over the app.
