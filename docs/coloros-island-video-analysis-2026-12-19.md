# ColorOS island — frame-by-frame analysis (mukto video, 2026-12-19)

Source: 25.1s, 480x852, 30fps screen recording of a tablet (YouTube Music playing
"Congratulations (feat. Quavo)" — Post Malone). Analysed at 4fps top-crop contact
sheet plus the supplied 1s frames. Times below are video time.

## Timeline

- **0.0–3.5s — in app:** YouTube Music full screen. No island visible over the
  playing app (foreground-media suppression, same rule as ours B8).
- **~3.6s — go home:** compact pill appears top-centre, inside/overlapping the
  status-bar band. Pill is small, black, fully rounded: album thumb left,
  waveform bars right, **no title text, no side bubble**. Width roughly
  18–22% of screen width, height about one status-bar height.
- **5.1s — tap pill:** finger taps the compact pill.
- **5.3–6.1s — expand morph:** pill grows from its own centre outward and
  downward into a wide card (~88–92% screen width), corner radius stays large.
  Content fades in during growth; no separate window pop, no jump/recentre.
- **6.1–7.6s — expanded card:** dark translucent/blurred card (wallpaper shows
  through, face visible behind). Layout, top to bottom:
  - Row 1: small album thumb + title (bold, one line, truncated) / artist
    (smaller, dimmer) left; app glyph (M) top-right corner.
  - Row 2: seek bar full width, elapsed left (00:23), total right (03:40),
    thin track with filled portion + thumb.
  - Row 3: centred prev / pause / next (plain glyphs, pause slightly larger,
    no dark circles); cast/output icon at far right of same row.
  - No album-art background fill, no bottom waveform/hills, no + button.
- **7.6–8.2s — collapse:** tap outside / auto: card shrinks back into the exact
  compact pill position (reverse morph), content fades first, shape last.
- **8.2–21s — repeat x4:** tap pill → same expand; tap outside → same collapse.
  Every cycle identical: same size, same position, no drift, no twitch, pill
  never moves. Compact pill persists on home screen the whole time (no
  auto-minimize to a smaller dot in 25s; it is already minimal).
- **21.5s — tap expanded card body:** opens YouTube Music (app launch from card).
- **22.5–25.1s — back in app:** island gone again over foreground app.

## What ColorOS does that we should copy

1. **Compact = art + waveform only.** No title. That is why it can live in the
   status bar without blocking view — the placement complaint disappears
   because the pill is genuinely small, not tucked.
2. **One morph, centre-anchored.** Expand/collapse is a single shape growing
   from the pill; content cross-fades inside. No window resize jump (our
   v0.63 gravity fix direction, confirmed correct).
3. **Translucent dark card, not art-filled.** Blur/dim over wallpaper; text
   stays readable; no vivid background competing with controls.
4. **Plain glyph controls**, centred, cast at row end. No circles, no extra
   buttons in the music card.
5. **Foreground app = no island; home/other app = pill; tap card = open app;
   tap outside = collapse.** Same interaction contract we locked.

## Where ours differs (honest)

- Our compact pill carries title + bottom hills + side bubble → wider/taller,
  hence blocking view and needing smart-tuck/auto-minimize. ColorOS needs
  neither because compact carries almost nothing.
- Our expanded card: art background + dark-circle controls + + button + cast +
  bottom hills (mukto's photo layout, locked earlier). ColorOS is plainer.
  Changing to ColorOS layout would override that locked choice — mukto's call.
- Our pill sits below status bar (overlay limit); ColorOS pill is in the
  status-bar band (system component). ROM bake closes this, as already specced.

## Recommendation (one item, awaiting mukto verdict)

Adopt ColorOS compact form as the default minimized/compact state: art +
waveform only, no title, in status-bar band when ROM-baked; keep title in
peek/expanded. Keep expanded card as locked unless mukto says switch to the
plain translucent ColorOS card. Do not build until he picks.

## mukto decision 2026-12-19 19:04 +03

"Keep our card on both just the animations" — compact pill AND expanded
card design stay exactly as locked; only ColorOS animation behaviour adopted
in v0.66 (see master list E1). Compact-form/plain-card recommendations above
are NOT adopted.
