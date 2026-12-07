# 3D bronze icons (hexagram figure + Siam Si stick)

Size: small change.

## Intent
Home now shows 3D illustrations (sage, bronze coins, red stick cylinder). The flat black hexagram
bars and the flat brown Siam Si stick on the Journal list (and the hexagram on every other screen)
look like a different app. The owner wants these icons to read as 3D and to share one colour tone
with the Home art across the whole app.

## Goals
- `HexagramFigure` draws each line as a small 3D bronze/gold bar: light-to-dark gradient (top lit),
  a thin highlight along the top edge, and a soft drop shadow under the bar. One change, every screen
  (Journal, Library list + detail, Daily, Reading, Year, Onboarding, toss stage).
- Changing lines keep the cinnabar ring, so the figure still says which hexagram and which lines move.
- The Journal Siam Si icon becomes a small 3D bamboo stick: cylindrical gradient, two node bands,
  rounded ends, soft shadow, same tilt as now.
- One shared bronze token set used by the coins, the hexagram and the stick, so tones stay in step.

## Non-goals / anti-goals
- No PNG art for these icons: they must stay sharp at every size (5 dp list bars up to 15 dp detail bars).
- Hexagram must stay instantly readable (yin gap, changing-line ring); no picture that hides which hexagram it is.
- Scrolling lists must stay cheap: the static path remains a single Canvas, no extra layers per line.
- Bottom navigation icons and other line icons are out of scope.

## Approaches
- **A (chosen by owner):** keep the hexagram, draw it 3D in bronze in code. Readable, sharp, one place to change.
- B: swap icons for 3D picture art like Home. Rejected: loses which hexagram a reading got, needs new art per icon.

## Decisions
- Bronze tokens: lift `Bronze` / `BronzeDark` / `BronzeLight` from `AncientCoin.kt` into the theme
  (shared), and use them for coins, hexagram bars and the bronze shading. Stick uses the existing
  `palette.stickLight` / `stickDeep` already used by the Siam Si cylinder.
- `HexagramFigure` default becomes the 3D bronze style. An explicit `color` argument keeps the current
  flat ink style. Only `ShareCard` passes one (`palette.ink`), so the exported share card keeps its
  printed-ink look on its themed palette. (Builder's call; owner can ask for the card to go bronze too.)
- The animated reveal path (`HexagramLine`) gets the same 3D look; lines still grow from the centre.
- Placeholders (dashed outline for uncast lines) unchanged.

## Left to the builder
Exact gradient stops, shadow offset/alpha, highlight width; check on light and dark palettes and at
the smallest size (Journal row, 5 dp bars) that yin gaps and rings stay clear.
