# โปสเตอร์ Premium รอบ 2 — ภาพที่ต้อง gen ใน Gemini

แบบที่แล้ว (พื้นกระดาษ + นักพรตลอยตัว) เรียบเกินไป รอบนี้จะให้**ภาพฉากเต็ม ๆ เป็นตัวชู** แบบภาพปกเกมหรือภาพโปรโมตหนัง ส่วนตัวหนังสือกับตราราคาสีชาด Claude ใส่เองตอนประกอบเหมือนเดิม

## โปสเตอร์จะออกมาประมาณนี้

```
┌────────────────────────────┐
│                            │
│   ภาพฉาก: ห้องอ่านคัมภีร์ยามค่ำ   │  ← ภาพ 1 เต็มความกว้าง สูงราว 60%
│   นักพรตนั่งอ่านคัมภีร์ใต้ตะเกียง    │
│                            │
│ ┌─────┐ ~~~~~ จางลงเป็นกระดาษ ~~ │  ← ตราราคา 49 ประทับคร่อมรอยต่อ
│ │ 49  │                      │
│ └─────┘  ถามนักพรตได้ทุกวัน      │  ← พื้นกระดาษ (ภาพ 2)
│  ━ คำทำนายวันละ 5 ครั้ง   ~~~~    │  ← รอยพู่กัน (ภาพ 3) ใต้หัวเรื่อง
│  ━ ถามต่อได้  ━ ไม่มีโฆษณา       │
├────────────────────────────┤
│ สมัคร Premium   ยกเลิกได้ทุกเมื่อ  │
└────────────────────────────┘
```

## กติกาสำหรับทุกภาพ

- แนบภาพอ้างอิง `frontend/core/resources/src/commonMain/composeResources/files/art/share_bg_dawn.jpg` ไปกับ**ภาพ 1** เพื่อให้หน้านักพรตตรงกับในแอป
- ไม่ต้องมีตัวหนังสือ ตัวเลข หรือโลโก้ในภาพใดเลย
- ส่งเป็น PNG ความละเอียดสูงสุดที่ได้ วางไว้ใน `marketing/poster-premium-49/assets/` ตามชื่อไฟล์ที่กำหนด
- ภาพ 1 สำคัญที่สุด ถ้าได้ไม่ถูกใจ ให้ gen หลายแบบมาได้ (`hero-1.png`, `hero-2.png`, …) ผมจะเลือกอันที่จัดวางแล้วสวยที่สุด

---

## 1 · `hero.png` — ฉากห้องอ่านคัมภีร์ยามค่ำ (4:3 แนวนอน) ★ สำคัญที่สุด

```text
Soft 3D clay render, cute chibi style, matte materials, cinematic warm lighting, soft shadows, shallow depth of field, tilt-shift miniature diorama feeling, Pixar-like clay toy render. Landscape 4:3 image, high detail.

A cozy scene at night inside a small Chinese scholar's study. The chibi young Taoist sage from the reference image (same face, topknot with a gold pin, closed eyes, serene smile, cream robe with gold trim and a touch of red) sits cross-legged on a low cushion behind a low dark wooden desk, slightly right of center, reading an open paper scroll. Six short ink bars are painted on the scroll like an I Ching hexagram (some bars solid, some split in the middle).

On the desk: a small oil lamp with a warm amber flame that is the main light source and lights his face and the scroll, an ink stone with a brush resting on it, a small celadon tea cup with a thin wisp of steam, and three old bronze coins with square holes.

Behind him: a large round moon window showing a deep blue-green night sky, a soft full moon and dark bamboo leaves outside. Warm lamp light inside, cool blue moonlight outside, gentle contrast between the two.

Composition: keep the left third calmer and darker (wall, a hanging scroll with no writing, soft shadow) so text can sit beside it. Keep the bottom 20% simple (the front edge of the desk and floor) because it will fade into paper. Nothing important touches the edges.

Mood: calm, intimate, wise, premium, quiet evening ritual.
Colors: deep jade and midnight blue shadows, warm amber lamplight, cream, cinnabar red accents, dark wood.

No text, no letters, no numbers, no Chinese characters, no calligraphy on the hanging scroll, no watermark, no logo, no frame.
Avoid: flat 2D cartoon, realistic photo, cluttered desk, extra people, bright daylight.
```

## 2 · `paper.png` — พื้นกระดาษสา (4:5)

```text
Flat top-down scan of a sheet of handmade Chinese xuan rice paper, warm ivory color (close to #F6F0E1), with very subtle natural fibres and a slightly uneven tone, even soft lighting, no shadows, no folds, no stains, no objects. Vertical 4:5, high resolution, seamless and calm so text can sit on it.
No text, no letters, no watermark, no logo, no frame.
```

## 3 · `brush.png` — รอยพู่กันหมึก (16:9 แนวนอน)

```text
A single horizontal dry-brush stroke of black Chinese ink on pure white paper, painted quickly from left to right in one confident motion: thick and wet at the start, thinning out with dry, broken bristle texture at the end. The stroke runs across the middle of the image and fills about 80% of the width. Pure flat white background, no paper texture, no other marks.
Landscape 16:9, high resolution.
No text, no letters, no seal, no watermark, no logo.
```

---

## ไม่ต้อง gen

- **ตราราคา 49 บาท / ตรา 易經** Claude ทำเองด้วยโค้ด เพื่อให้ตัวเลขคมชัดและแก้ราคาได้ทันที
- **ตัวหนังสือทั้งหมด** ใช้ฟอนต์ของแอป (IBM Plex Sans Thai Looped)
