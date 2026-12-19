# Island features — liked / wanted / added / agreed (2026-12-19)

## Agreed (locked UX)
- Native ROM component, no Vector/LSPosed modules in final ROM; priv-app + one SystemUI chip-suppression patch; Extra Features toggle, OFF = stock.
- Exact top-centre pill portrait+landscape; small second bubble vertically centred.
- Compact music: album + title + thin Now Bar flowing-hills wave at pill bottom edge; NO prev/next in pill.
- Expanded: adaptive album-art frozen-blur background, Pixel-style wavy seek + bottom hills wave (both kept), controls in card only.
- Adaptive colour on expanded island background + lockscreen clock/Now Bar (ROM patch).
- Gestures: tap pill expand; tap expanded card open app; tap outside collapse; slide-down drag (no long-press) into One UI split/popup multi-window zones; swipe L/R cycle; swipe up dismiss.
- Real activities only, system-wide; hide completely when idle; own overlay/system notices never shown.
- Fix one item at a time, owner verdict before next.

## Added (prototype, on tablet v0.25)
- Media, Maps navigation (priority second bubble), notifications, charging/battery peek, second bubble, spring morph, press squash + haptic, character emotions, peek auto-shrink, drag drop-zones (split L/R, popup centre, cancel), adaptive accent/bg transition, outside-tap scrim collapse.
- Exclusions: self/android/SystemUI/FGS-service-system-status notices, "displaying over other apps".

## Liked (references, clean-room only)
- One UI 9.5 pill/second bubble/swipe cycle; SmartIsland event breadth; DynamicNow One UI 9 feel; Atoll liquid glass/spring; Brandon Butch Dynamic Island usage patterns (live activities, split pill+dot, tap expand/open, peek shrink).

## Wanted / next
- v0.26 perf install + RAM re-measure (target PSS well under 74.6MB).
- True native multi-window via ROM SystemUI/priv-app APIs (overlay bounds best-effort).
- Lockscreen clock/Now Bar adaptive tint (ROM), timer/call/recording activities, per-event Extra Features switches, fullscreen hide, clean-flash gate.
- GitHub repo `muktoxxx/Omni-Island` after owner tap.
- v0.31: Maps route progress bar + ETA, pure-black mode, timer/call categories, old APKs deleted.
