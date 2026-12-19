# Island vs mukto's photos — screenshot side-by-side (2026-12-19 11:35–11:40 +03)

Evidence image: `island-side-by-side-v0.50.png` (reference crops from mukto's
11:28 photos vs live tablet screenshots, top-crops checked, tablet copies deleted).

## What the screenshots actually show

### Compact
- Photo: black pill wraps camera cutout inside status bar, art left of lens,
  label right, small bracket at left edge.
- Ours v0.49/v0.50: black pill below status bar (overlay prototype cannot take
  touches in the status-bar band — SystemUI steals them; ROM closes this),
  art thumb left, title, equalizer right, **charging bolt bubble beside pill**
  (mukto's choice instead of bracket). Side-swipe cycles.
- Honest diff: position (below bar vs in bar), no cutout on tablet, title
  truncated, bottom hills wave visible under pill (photo: none).

### Expanded music
- Photo: vivid album art = full card bg, output-device name small top,
  output icon top-right, bold title, thick pink wavy seek + ring thumb,
  elapsed/total, bottom row + · prev/pause/next dark circles · cast arcs.
- Ours v0.49 screenshot: layout matched but art bg was **near-black**
  (art alpha 145 + 185–225 dark wash), top-right and bottom-right were the
  **same speaker glyph**, grey hills strip + brown blob at bottom edge,
  character face top-right (his Character toggle is ON in settings).
- Fixed in **v0.50, installed + screenshot-verified**: art alpha 238 with
  light text/controls scrim only (art now vivid), bottom-right is a real
  cast glyph distinct from top speaker, hills height halved.
- Remaining honest diffs: top label is app name ("YouTube Morphe") not
  Bluetooth device name (no route API); seek wave thinner/shorter filled
  portion (position-dependent); card wider/flatter than phone photo
  (tablet landscape); character face present because toggle ON;
  bottom hills still present per earlier locked Now Bar request.

### Expanded charging (vertical swipe from music)
- Verified live on v0.49: swipe **up** on expanded music → expanded charging
  stays expanded: single 70%, 3.5 W net draw, 2 h 21 min, To 80% · 1:56 PM,
  glowing green wave + 80 tick, no overlap/ghost. Not in photos; our info kept.

## Install note (found during test)
- After `adb install -r` v0.50 the pill did not return: IslandService was
  not restarted by the install and shell-started FGS produced no window.
  Stop island → Start island in the app restored it. ROM build must
  auto-start; prototype reinstall needs Start island tap.

## Files
- IslandProto-v0.50.apk sha256
  `ed541a8f11e0c1a93c0f405c84bc76627c1375e09e1abb8468ec39712a55b3d6`
  signed/verified, installed versionName 0.50/code 50, service running.
- Old v0.48/v0.49 APKs deleted after v0.50 verification.
- Tablet screenshots deleted from /sdcard after checking (privacy).
