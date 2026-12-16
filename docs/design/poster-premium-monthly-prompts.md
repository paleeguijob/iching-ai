# โปสเตอร์ขาย Premium รายเดือน 49 บาท — ภาพแยกชิ้นสำหรับ Gemini

แบ่งงานกันแบบนี้:
- **คุณ** gen ภาพแยกเป็นชิ้น ๆ ใน Gemini ตามรายการด้านล่าง แล้ววางไว้ใน `marketing/poster-premium-49/assets/` โดยตั้งชื่อไฟล์ตามที่กำหนด
- **Claude** ตัดพื้นหลังออก จัดวางเป็นโปสเตอร์ขนาด 1080×1350 พร้อมใส่ข้อความไทยและอังกฤษด้วยฟอนต์ของแอป แล้ว export ออกมาเป็นไฟล์ `premium-49.webp` และ `premium-en.webp`

## กติกาสำหรับทุกภาพ

- **แนบภาพอ้างอิง** `frontend/core/resources/src/commonMain/composeResources/files/art/share_bg_dawn.jpg` ไปด้วยทุกครั้ง เพื่อให้สไตล์และหน้าตานักพรตตรงกับในแอป
- ไม่ต้องให้ Gemini ใส่ตัวหนังสือ ตัวเลข หรือโลโก้ในภาพ
- **ภาพชิ้นส่วน (ข้อ 2–8)** ให้ใช้พื้นหลังเป็น**สีเขียวสดเรียบ #00FF00** ทั้งภาพ เพื่อให้ Claude ตัดพื้นหลังออกได้สะอาด ห้ามมีเงาตกบนพื้น และห้ามมีสีเขียวในตัววัตถุ
- ถ้าภาพไหนออกมาไม่ชอบ ให้ gen ใหม่ได้เลย จะส่งมาให้เลือกหลายภาพก็ได้ เช่น `sage-1.png` `sage-2.png`
- ส่งมาเป็น PNG ความละเอียดสูงสุดที่ Gemini ให้ได้

สไตล์ที่ใส่ไว้ในทุก prompt แล้ว:

> Soft 3D clay render, cute chibi style, matte pastel materials, gentle global illumination, soft shadows, Pixar-like clay toy render.

---

## 1 · `bg.png` — ฉากหลัง (4:5)

```text
Soft 3D clay render, matte pastel materials, gentle global illumination, soft shadows, tilt-shift miniature diorama feeling, Pixar-like clay toy render. Vertical 4:5 poster background, 1080x1350.
A calm, premium scene with NO characters. Smooth gradient sky from deep jade green at the top to soft teal and warm cream near the horizon, a few tiny gold sparkles near the top corners only.
Lower 30%: rounded stylized hills in deep jade, a small red Chinese pavilion on the far left, a few soft plum blossom trees, and a band of big puffy cream clouds along the very bottom edge.
The whole upper and middle area (top 70%) stays clean and almost empty, because a character and text will be placed there later.
No text, no letters, no numbers, no watermark, no logo, no frame, no people.
```

## 2 · `sage.png` — นักพรต (1:1)

```text
Soft 3D clay render, cute chibi style, matte pastel materials, gentle global illumination, soft shadows, Pixar-like clay toy render. Square 1:1 image.
The chibi young Taoist sage from the reference image (same face, topknot with a gold pin, closed eyes, serene smile), sitting cross-legged on a small fluffy cream cloud, holding an open scroll that glows softly with warm gold light. Robe: cream with gold trim and a touch of red. Full body visible, centered, with some space around him.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow on the background. No green anywhere on the character.
No text, no letters, no watermark, no logo.
```

## 3 · `medallion.png` — ตราสมาชิก Premium (1:1)

```text
Soft 3D clay render, matte materials with a soft gold sheen, gentle global illumination, Pixar-like clay toy render. Square 1:1 image.
A single round gold medallion, like a premium membership token, seen slightly from the front. Carved with a simple auspicious cloud pattern around the rim and a small lotus in the center, a red silk tassel hanging from the bottom, a soft warm glow around it. Centered with space around it.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the object.
No text, no letters, no numbers, no watermark, no logo.
```

## 4 · `coins.png` — เหรียญทอง 3 เหรียญ (1:1)

```text
Soft 3D clay render, matte materials with a soft gold sheen, gentle global illumination, Pixar-like clay toy render. Square 1:1 image.
Three shiny gold ancient Chinese coins with square holes in the middle, floating at playful slightly different angles, as if just tossed, with a few tiny gold sparkles around them. Centered with space around them.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the coins.
No text, no letters, no Chinese characters on the coins, no watermark, no logo.
```

## 5 · `icon-readings.png` — ไอคอน "คำทำนายวันละ 5 ครั้ง" (1:1)

```text
Soft 3D clay render, cute style, matte pastel materials, gentle global illumination, Pixar-like clay toy icon. Square 1:1 image.
A small cute open scroll in cream paper with gold rollers, showing six short horizontal bars stacked like an I Ching hexagram (some bars solid, some split in the middle), drawn in dark red. Simple, chunky, readable at small size like an app icon. Centered with space around it.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the object.
No text, no letters, no numbers, no watermark, no logo.
```

## 6 · `icon-chat.png` — ไอคอน "ถามต่อกับนักพรตได้" (1:1)

```text
Soft 3D clay render, cute style, matte pastel materials, gentle global illumination, Pixar-like clay toy icon. Square 1:1 image.
Two small rounded speech bubbles overlapping, one cream and one warm gold, with three small dots inside the front bubble. Simple, chunky, readable at small size like an app icon. Centered with space around it.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the object.
No text, no letters, no watermark, no logo.
```

## 7 · `icon-noads.png` — ไอคอน "ไม่มีโฆษณา" (1:1)

```text
Soft 3D clay render, cute style, matte pastel materials, gentle global illumination, Pixar-like clay toy icon. Square 1:1 image.
A small rounded shield in warm gold with a cream lotus flower in the center, meaning calm and nothing interrupting. Simple, chunky, readable at small size like an app icon. Centered with space around it.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the object.
No text, no letters, no watermark, no logo.
```

## 8 · `plum.png` — กิ่งดอกเหมย (1:1, ไม่บังคับ)

```text
Soft 3D clay render, matte pastel materials, gentle global illumination, Pixar-like clay toy render. Square 1:1 image.
A single small branch of plum blossoms, dark brown twig with round red and pink five-petal flowers and a few buds, lying diagonally. Centered with space around it.
Background: one flat solid pure green color #00FF00 filling the whole image, no gradient, no floor, no cast shadow. No green on the branch (no leaves).
No text, no letters, no watermark, no logo.
```

---

## ข้อความที่ Claude จะใส่ตอนประกอบ

| ตำแหน่ง | ไทย | อังกฤษ (ไม่มีราคา) |
|---|---|---|
| หัวเรื่อง | อี้จิง Premium | I Ching Premium |
| ราคา | 49 บาท/เดือน | (ไม่ใส่ เพราะคนต่างประเทศเห็นราคาเป็นสกุลเงินของตัวเอง) |
| ข้อดี 1 + `icon-readings` | คำทำนายวันละ 5 ครั้ง | 5 readings a day |
| ข้อดี 2 + `icon-chat` | ถามต่อกับนักพรตได้ | Follow-up questions |
| ข้อดี 3 + `icon-noads` | ไม่มีโฆษณา | No ads |
| ปุ่ม | สมัคร Premium | Go Premium |

ห้ามใช้คำว่า "ลดราคา" หรือขีดฆ่าราคา เพราะ 49 บาทคือราคาปกติ และราคาในภาพต้องตรงกับหน้าจ่ายเงินในแอปเสมอ

## หลังได้โปสเตอร์

วางไฟล์ใน `backend/hosting/public/content/posters/` แล้วทำต่อตาม `docs/RELEASE.md` หัวข้อ E โดยข้ามข้อ 5–7 (เรื่องตั้ง offer ลดราคา)

`config/runtime.poster` (แก้วันที่ให้ตรงช่วงจริง เริ่มด้วย `enabled: false`):

```json
{
  "id": "premium-49-2612",
  "enabled": false,
  "startsAt": "2026-12-11T00:00:00+07:00",
  "endsAt": "2027-01-11T00:00:00+07:00",
  "image": "premium-49.webp",
  "alt": "อี้จิง Premium 49 บาทต่อเดือน คำทำนายวันละ 5 ครั้ง ถามต่อได้ ไม่มีโฆษณา",
  "imageEn": "premium-en.webp",
  "altEn": "I Ching Premium: 5 readings a day, follow-up questions, no ads",
  "audience": "free",
  "link": "paywall",
  "card": {
    "label": "Premium",
    "title": "เพียง 49 บาท/เดือน",
    "cta": "ดู Premium",
    "showEndDate": false,
    "labelEn": "Premium",
    "titleEn": "5 readings a day, no ads",
    "ctaEn": "See Premium"
  }
}
```
