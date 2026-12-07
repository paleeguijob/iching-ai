# App icon — 3D image generation brief

Make a new app icon for "อี้จิง AI", a Thai I Ching and Siam Si app. It must
match the 3D art already in the app: the glossy toy icons and the soft clay
sage scenes.

Make **one concept at a time**: one image per prompt, about 3–4 tries each.
Then pick a single concept and send the best 2–3 images back.

## Today's icon (to keep recognisable)

- Three gold square-holed coins (方孔錢) on a deep red background `#7A1F1F`.
- It is flat 2D. The new icon should keep **red + gold + coins** so current
  users still find the app on their home screen.

## Rules for every image

- **Size:** square 1024 × 1024 px, PNG.
- **Full-bleed background:** colour or gradient reaching every edge.
  - **No rounded corners, no frame, no border, no drop shadow around the
    square.** Android and iOS cut the shape themselves.
- **Safe zone:** the object sits in the middle **60%** of the image. Android
  crops the edges into a circle or squircle, so anything near the border is lost.
- **One clear object**, readable at 48 px (the size on a phone home screen).
  Few details, bold silhouette.
- **No text** of any kind: no letters, no Chinese characters, no numbers,
  no watermark, no logo.
- **Avoid:** realistic photo style, flat 2D style, thin lines, tiny details,
  busy backgrounds, more than 3 main colours.

## Shared style (already inside each prompt)

> 3D app icon, glossy soft plastic toy look with smooth bevelled edges,
> simplified chunky shapes, soft studio lighting from the top left with a gentle
> highlight, subtle soft shadow under the object.

## Shared palette (already inside each prompt)

| Use | Colour |
|---|---|
| Background | deep cinnabar `#8E2A18` → `#C8452B` radial gradient, lighter in the centre |
| Main object | warm gold `#E3B04B`, with deep bronze `#8A6326` in the shadows |
| Highlights | warm cream `#FFF4EA` |

---

## Concept A · Three coins ⭐ recommended

This is today's icon turned into 3D. It is the safest choice: users keep
recognising it, and it says "I Ching" straight away.

```
Square 1024x1024 3D app icon. Three chunky glossy gold Chinese square-holed coins (fang kong qian), stacked in a loose pyramid: two coins at the bottom, one on top, slightly tilted toward the viewer at a 30-degree three-quarter angle. Each coin has a thick raised rim and a clean square hole in the middle through which the background is visible. The coins carry no characters or engravings, only smooth surfaces. Warm gold (#E3B04B) with deep bronze (#8A6326) shading and cream (#FFF4EA) highlights. Glossy soft plastic toy look with smooth bevelled edges, simplified chunky shapes, soft studio lighting from the top left with a gentle highlight, subtle soft shadow under the coins. Full-bleed background: a smooth radial gradient from cinnabar red (#C8452B) in the centre to deep brick red (#8E2A18) at the edges, filling every edge of the square. The coins sit in the central 60% of the image with generous empty margin. No text, no letters, no Chinese characters, no numbers, no frame, no rounded corners, no border.
```

## Concept B · Coin with a hexagram

One big coin reads more clearly at small sizes. The six lines show that this
is I Ching, not a money app.

```
Square 1024x1024 3D app icon. A single large chunky glossy gold Chinese square-holed coin, facing the viewer with a slight tilt, thick raised rim. Around the square hole, six short raised horizontal bars are stacked above and below in hexagram style (some solid, some broken in the middle), simple and bold. Warm gold (#E3B04B) with deep bronze (#8A6326) shading and cream (#FFF4EA) highlights. Glossy soft plastic toy look with smooth bevelled edges, simplified chunky shapes, soft studio lighting from the top left with a gentle highlight, subtle soft shadow under the coin. Full-bleed background: a smooth radial gradient from cinnabar red (#C8452B) in the centre to deep brick red (#8E2A18) at the edges, filling every edge of the square. The coin sits in the central 60% of the image. No text, no letters, no Chinese characters, no numbers, no frame, no rounded corners, no border.
```

## Concept C · The sage (mascot)

The friendliest option, and it ties the icon to the share cards and the home
art. The risk: a face gets small on the home screen. Attach the sage image
(`share_bg_dawn.jpg`) as a reference so the face stays the same.

```
Square 1024x1024 3D app icon. Close-up head and shoulders of the cute chibi young Taoist sage from the attached reference image: round face, hair in a topknot with a gold pin, eyes closed, serene smile, cream hanfu collar. The sage holds one chunky glossy gold square-holed coin in front of his chest. Soft 3D clay render, Pixar-like clay toy, matte pastel materials, gentle global illumination, soft shadows, simplified shapes. Full-bleed background: a smooth radial gradient from cinnabar red (#C8452B) in the centre to deep brick red (#8E2A18) at the edges, filling every edge of the square. The sage sits in the central 60% of the image, the head clearly the main shape. No text, no letters, no Chinese characters, no numbers, no frame, no rounded corners, no border.
```

## Concept D · Coins and a Siam Si cylinder

This one says the app has both I Ching and Siam Si. It has more pieces, so
check it at small size.

```
Square 1024x1024 3D app icon. A short chunky glossy red-lacquered Siam Si fortune cylinder with gold bands, holding a few rounded wooden fortune sticks, one stick leaning out further than the others. Two chunky glossy gold square-holed coins rest in front of its base. Viewed at a 30-degree three-quarter angle. Red lacquer (#C8452B) for the cylinder, warm gold (#E3B04B) with bronze (#8A6326) shading for the bands and coins, cream (#FFF4EA) highlights. Glossy soft plastic toy look with smooth bevelled edges, simplified chunky shapes, soft studio lighting from the top left with a gentle highlight, subtle soft shadow under the objects. Full-bleed background: a smooth radial gradient from warm cream (#FFF4EA) in the centre to soft apricot (#F2C9A8) at the edges, filling every edge of the square. The objects sit in the central 60% of the image. No text, no letters, no Chinese characters, no numbers, no frame, no rounded corners, no border.
```

---

## If an image comes out wrong

| Problem | Add to the prompt and generate again |
|---|---|
| Rounded corners or a frame | `the background must fill the whole square edge to edge, sharp square corners, no frame` |
| Characters on the coins | `plain smooth coins with no engravings, no characters` |
| Object too big, touching the edges | `make the object smaller, keep a wide empty margin of background on all sides` |
| Colours drift (pink, blue, silver) | `use only the palette: cinnabar red, warm gold, cream; no other colours` |

## Delivery

- **The chosen image:** PNG, 1024 × 1024, background included, name it
  `app_icon_full.png`.
- **If possible, the same object on a transparent background:**
  - Name it `app_icon_fg.png`.
  - ChatGPT: add `transparent background`.
  - Gemini: use a pure white background, then remove it on Mac (right-click →
    Remove Background).
  - This lets me build the Android adaptive icon: a separate foreground and
    background, so the icon moves with the parallax effect.
- I will then make every size: Android mipmaps, the Play Store 512 × 512,
  iOS 1024 without alpha, and the monochrome icon for Android 13 themed icons.
