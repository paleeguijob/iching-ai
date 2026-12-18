# ภาพ 3D พิธีขอพร (เฟส 2 ของ roadmap หน้า Home)

ภาพชุดนี้ใช้กับการ์ดทางเข้าบน Home และทุกขั้นของพิธีขอพร
ต้องดูเป็นครอบครัวเดียวกับภาพเดิม (นักพรต เหรียญ กระบอกเซียมซี ไม้ปัว)

แต่ละ prompt **คัดลอกวางได้ทั้งก้อน** เพราะใส่ส่วนสไตล์ไว้ในตัวแล้ว

## วิธีสร้าง (เหมือนชุดก่อน)

1. **แนบ `onb_welcome.png` ทุกครั้ง** (`frontend/core/resources/src/commonMain/composeResources/files/art/onb_welcome.png`) ให้สไตล์ตรงกับภาพเดิม
   - ภาพของไหว้: แนบ `siamsi_cylinder.png` เพิ่มได้ เพราะเป็นวัตถุ ไม่ใช่ตัวละคร
2. **Gemini:** วาง prompt แล้วต่อท้ายด้วย `on a pure white background` จากนั้นลบพื้นหลังทีหลัง (บน Mac คลิกขวา → Remove Background)
3. สร้างทีละภาพ ถ้ามีตัวหนังสือติดมาในภาพ สั่งแก้ด้วย `remove all text and letters`
4. ภาพของไหว้ทุกชิ้นต้องมีมุมกล้องและขนาดวัตถุใกล้กัน เพราะแอปจะวางเรียงบนโต๊ะเดียวกัน ถ้าชิ้นไหนดูใหญ่หรือเล็กผิดสัดส่วน ให้ gen ใหม่โดยแนบชิ้นที่ได้แล้วไปด้วย พร้อมพิมพ์ `same scale and camera angle as the attached offering`

**ไฟล์:** PNG พื้นโปร่งใส สี่เหลี่ยมจัตุรัส 768×768 px ขึ้นไป วัตถุอยู่กลางภาพ เว้นขอบประมาณ 6% ไม่มีเงาบนพื้น (แอปวาดเงาให้เอง)
ไม่เกินไฟล์ละ ~300 KB
ตั้งชื่อตามที่ระบุ แล้ววางไว้ใน `frontend/core/resources/src/commonMain/composeResources/files/art/` หรือส่งมาให้ผมต่อเข้าแอป

## หลักที่ใช้ทั้งชุด

- **ไม่มีรูปเทพในภาพ** ภาพเทพแบบตัวการ์ตูนน่ารักอาจทำให้คนที่นับถือรู้สึกว่าไม่ให้เกียรติ พิธีจึงไหว้ฟ้าดินผ่านโต๊ะบูชา และนักพรตเป็นคนนำพิธี
- **ธูป ควัน และเปลวเทียน แอปวาดเอง** เพราะต้องขยับได้ (ธูปค่อย ๆ ไหม้ ควันลอย เปลวไหว) ภาพจึงมีแค่กระถางเปล่าและเทียนที่ยังไม่จุด
- **ของไหว้แยกเป็นชิ้น** ผู้ใช้แตะวางของลงบนโต๊ะทีละชิ้น ภาพโต๊ะจึงต้องว่างด้านบน

## ส่วนสไตล์ร่วม (อยู่ในทุก prompt แล้ว)

> Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.

---

## ลำดับ 1: การ์ดทางเข้าบน Home

### `home_wish.png`: การ์ด "ไหว้ขอพร" บน Home
ขึ้นเป็นการ์ดเตี้ย ภาพแสดงที่ 76 dp และถูกตัดออกขอบขวาล่างนิดหน่อย จึงต้องเป็นรูปทรงใหญ่ ชัด อ่านออกแม้ภาพเล็ก
```
A small round bronze-gold incense burner on a jade-green base, with three unlit red incense sticks standing in it, and a folded red wish paper with a gold tassel tied to the front of the burner, a few tiny gold sparkles above. Bold simple silhouette that reads clearly at small size. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no smoke, no text or letters, high detail, app illustration style.
```

### `home_wish_festival.png`: การ์ดเดียวกันตอนใกล้เทศกาล (ไม่บังคับ ทำทีหลังได้)
```
The same incense burner with a red wish paper, now decorated with two small red paper lanterns with gold tassels hanging beside it and a sprig of plum blossom, festive but calm. Bold simple silhouette that reads clearly at small size. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no smoke, no text or letters, high detail, app illustration style.
```

---

## ลำดับ 2: นักพรตนำพิธี

### `sage_praying.png`: หน้าเริ่มพิธี และขั้นตั้งคำขอ
```
The same chibi Taoist sage from the attached image, standing calmly with eyes closed, holding three unlit incense sticks upright between his pressed palms at chest height, a gentle reverent smile. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no smoke, no text or letters, high detail, app illustration style.
```

### `sage_blessing.png`: ตอนเทพรับคำขอ (จังหวะก่อนจ่าย ๒ เหรียญ)
```
The same chibi Taoist sage from the attached image, one hand raised in a calm blessing gesture, the other holding a rolled red wish paper with a gold seal, soft warm golden light glowing behind him, a few gold sparkles drifting upward, eyes closed in a serene smile. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `sage_thanks.png`: ขั้น "แก้บน" เมื่อคำขอสมหวัง
```
The same chibi Taoist sage from the attached image, bowing gently with both hands pressed together in thanks, a big happy closed-eye smile, small red and gold confetti and gold sparkles around him. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

---

## ลำดับ 3: โต๊ะบูชาและของไหว้

ภาพโต๊ะเป็นฉากหลัก ของไหว้ทุกชิ้นวางบนโต๊ะนี้ จึงต้อง gen โต๊ะก่อน แล้วแนบภาพโต๊ะไปด้วยตอน gen ของไหว้ทุกชิ้น

### `altar_table.png`: โต๊ะบูชา (ฉากหลักของพิธี)
```
A low traditional Chinese altar table in glossy cinnabar-red lacquer with antique gold trim and gold cloud-pattern carvings on the front apron, short curved legs, a cream silk runner hanging down the front center with a small gold knot, the tabletop completely empty and flat. Wide front three-quarter view, slightly above eye level. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, nothing on the table, no text or letters, high detail, app illustration style.
```

### `altar_burner.png`: กระถางธูปกลางโต๊ะ (ธูปและควันแอปวาดเอง)
```
A round bronze-gold three-legged incense burner (ding) filled with pale sand, with small lion-head handles on both sides and a soft jade-green band around the middle, empty with no incense sticks. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no smoke, no text or letters, high detail, app illustration style.
```

### `offer_candle.png`: เทียนแดง ๑ เล่ม (แอปวางซ้ายขวา และวาดเปลวไฟเอง)
```
A single tall red candle with a gold dragon-and-cloud pattern, standing in a small round gold candle holder, unlit with a short black wick. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Front three-quarter view, single object centered, no ground shadow, no flame, no text or letters, high detail, app illustration style.
```

### `offer_oranges.png`: ส้ม
```
A small pyramid of five glossy mandarin oranges with little green leaves, stacked on a round gold-rimmed cream plate. Same scale and camera angle as the attached altar table. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `offer_tea.png`: น้ำชา
```
Three small cream porcelain tea cups with thin gold rims, filled with pale jade-green tea, arranged in a short row on a small red lacquer tray. Same scale and camera angle as the attached altar table. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no steam, no text or letters, high detail, app illustration style.
```

### `offer_flowers.png`: ดอกไม้
```
A small round jade-green vase holding a neat bunch of yellow chrysanthemums and red flowers, with a few green leaves. Same scale and camera angle as the attached altar table. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `offer_sweets.png`: ขนมมงคล (ขนมเข่ง ขนมถ้วยฟู)
```
A round gold-rimmed cream plate holding a small stack of Chinese sweets: two round brown sticky rice cakes (nian gao) on banana leaf and three fluffy pink and white steamed cupcakes (fa gao) split open on top like blooming flowers. Same scale and camera angle as the attached altar table. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `offer_goldpaper.png`: กระดาษเงินกระดาษทอง
```
A neat small stack of folded Chinese joss paper ingots in shiny gold and silver, shaped like little boat-shaped yuanbao, piled on a red lacquer tray. Same scale and camera angle as the attached altar table. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

---

## ลำดับ 4: ใบคำขอ

### `wish_slip.png`: ใบคำขอ (หน้าผล บันทึกชะตา และการ์ดแชร์)
แอปจะพิมพ์ตัวหนังสือทับเอง ภาพจึงต้องมีพื้นที่ว่างตรงกลาง
```
A single unrolled vertical red paper wish scroll with thin gold borders and wooden rollers at top and bottom, a large empty cream panel in the middle for writing, a small round cinnabar seal stamp near the bottom corner (no readable characters), a short gold tassel hanging from the bottom roller. Front view, perfectly upright. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `wish_slip_fulfilled.png`: ใบคำขอที่แก้บนแล้ว (ในบันทึกชะตา)
```
The same red paper wish scroll as the attached image, now rolled closed and tied with a gold ribbon in a neat bow, a small glowing gold lotus charm resting on top, a few gold sparkles. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

---

## ใช้ภาพเดิมซ้ำได้ ไม่ต้อง gen ใหม่

| ขั้น | ภาพเดิม |
|---|---|
| โยนไม้ปัวถามเทพ | `pua_up.png`, `pua_down.png` |
| เสี่ยงอี้จิง ๖ ครั้ง | `coin_heads.png`, `coin_tails.png` และเส้นกวา `hex_*.png` |
| คำชี้แนะของนักพรต | `sage_avatar.png` |
| จ่ายเหรียญ | `paywall_hero.png` (ถ้าไม่ใช้ `sage_blessing.png`) |

## สรุปลำดับที่ควร gen

| ลำดับ | ไฟล์ | จำเป็นตอนเปิดตัว |
|---|---|---|
| 1 | `home_wish.png` | ใช่ |
| 2 | `altar_table.png` | ใช่ (gen ก่อนของไหว้ทุกชิ้น) |
| 3 | `altar_burner.png`, `offer_candle.png` | ใช่ |
| 4 | `offer_oranges.png`, `offer_tea.png`, `offer_flowers.png`, `offer_sweets.png`, `offer_goldpaper.png` | ใช่ |
| 5 | `sage_praying.png`, `sage_blessing.png` | ใช่ |
| 6 | `wish_slip.png` | ใช่ |
| 7 | `sage_thanks.png`, `wish_slip_fulfilled.png` | ใช่ (ขั้นแก้บน) |
| 8 | `home_wish_festival.png` | ไม่ (ใส่ทีหลังได้) |

รวม 14 ภาพ จำเป็นตอนเปิดตัว 13 ภาพ

รายการนี้อิงลำดับพิธีที่ยังไม่ได้ล็อก ถ้าออกแบบ UI แล้วเปลี่ยนขั้นตอน (เช่น ตัดหรือเพิ่มของไหว้) จะแก้รายการนี้ตาม
