# Omni-Island

Native Dynamic Island for the One UI port — a live-activities pill with the
Now Bar waveform and adaptive media colour. Clean-room implementation, built
to be baked into the ROM as a system component. No modules, no closed APKs.

Author: mukto

## Status

Prototype `IslandProto` — v0.66 installed on tablet (SM-X940). Since v0.60:
native One UI multi-window drag verified hands-on, expand/collapse twitch
fixed, smart tuck into the status-bar centre with auto-minimize, a sticky
live preview in Customize so size/appearance changes are visible while
editing, and ColorOS-style centre-anchored morph animations (design
unchanged). Settled CPU 0.0% measured; the settings-closed PSS gate
remeasure is still owed — not claimed. This repository is the clean-room
reference implementation and design/test record for the ROM bake. Features are
claimed done only when their acceptance test in
[`docs/island-feature-master-list.md`](docs/island-feature-master-list.md)
passes on device with evidence.

## What it does

- Top-centre live-activities pill: media, Maps navigation, timer/stopwatch,
  downloads, charging, notifications
- Compact pill with bottom-edge Now Bar flowing-hills waveform; side
  app-icon bubble for the next activity, swipe to cycle
- Tap to expand: album-art background with adaptive colour, Pixel-style
  wavy seek, media controls; expanded vertical swipe cycles activities
  staying expanded; tap outside collapses
- Charging card: percent, watts, and ETA to the system battery-protection
  target (for example 80%) or full, glowing waveform
- Timer/stopwatch live chronometer pills with real notification actions
- Maps real route progress and ETA; foreground media hides its own pill
- Idle hidden completely; own/system notices excluded; frosted / pure-black
  toggle; extras behind default-off toggles
- Slide-down drag toward split-screen / popup multi-window

## Performance gates

Settled CPU ≤ 1%, PSS ≤ 60 MB with settings closed, jank ≤ 5%. Priority
hysteresis prevents activity thrash; rendering is diff-guarded.

## Layout

- `src/app/islandproto/` — IslandService, NotifListener, MainActivity,
  IslandTile, BootReceiver
- `AndroidManifest.xml`
- `docs/island-native-rom-spec.md` — ROM bake specification
- `docs/island-UI.md` — design system and waveform language
- `docs/island-feature-master-list.md` — features, acceptance tests,
  segregated test batches
- `docs/FEATURES.md` — liked / wanted / added / agreed
- `docs/island-repo-audit-2026-12-19.md` — clean-room reference audit
- `docs/island-repos-exhaustive-inventory-2026-12-19.md` — exhaustive
  source-verified feature inventory of the reference repos
- `docs/island-ui-options-audit-2026-12-19.md` — UI options audit
- `docs/HANDOVER-2026-12-19.md` — full discussion/resources handover

## Build

Prototype builds with `javac` + `d8` + `aapt2` (no Gradle). The ROM build
ships it as a platform-signed privileged app with one minimal SystemUI patch
to suppress the stock ongoing-activity capsule; see the ROM spec.

## References

UX ideas only — no third-party code or assets are copied. Credited in the
audit doc: SmartIsland, DynamicNow, Atoll, ajitpal/dynamic-island-android,
bughunter11/Islandify, and public One UI 9.5 island references.

## Licence

MIT — see [`LICENSE`](LICENSE).
