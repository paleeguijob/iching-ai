# การ์ดแชร์: ภาพพื้นหลัง 3D

การ์ดแชร์ตอนนี้วาดด้วยโค้ดทั้งใบ เป็นกระดาษสีซีเปียกับภาพทิวทัศน์เส้นแบน ๆ จึงดูคนละแอปกับภาพนักพรต 3D ที่ใช้ทุกหน้า
ชุดนี้เปลี่ยน**พื้นหลัง**ให้เป็นภาพ 3D แบบเดียวกับในแอป ส่วนตัวหนังสือ (ชื่อกวา คำทำนาย ใบเซียมซี) ยังวาดด้วยโค้ดเหมือนเดิม
เหตุผลคือข้อความเปลี่ยนทุกครั้ง รองรับทั้งไทยและอังกฤษ และโมเดลสร้างภาพเขียนตัวหนังสือไทยไม่ได้

## เค้าโครงการ์ด (1080×1920 px, แนวตั้ง 9:16)

```
┌───────────────────────┐
│  ชื่อกวา      ☰ 36   │  ← ส่วนบน 55%: พื้นเรียบ ไล่สีอ่อน ๆ
│  ความหมาย             │     โค้ดวางตัวหนังสือตรงนี้
│  คำทำนาย ๔–๕ บรรทัด   │     ภาพต้อง "ว่าง" ห้ามมีอะไรรก
│                       │
├╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌╌┤
│   ☁  ⛰  นักพรต  ☁    │  ← ส่วนล่าง 45%: ฉาก 3D
│  ▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁  │
│        易 อี้จิง        │  ← แถบล่างสุด ~8%: โค้ดวางโลโก้
└───────────────────────┘
```

## วิธีสร้าง

1. ภาพที่มีนักพรต: **แนบ `onb_welcome.png`** (`frontend/core/resources/src/commonMain/composeResources/files/art/onb_welcome.png`) ให้หน้าตาตรงกับในแอป
2. ตั้งขนาดเป็น **แนวตั้ง 9:16** (ChatGPT: `portrait 1024×1792`; Gemini: เลือก 9:16)
3. **ไม่ต้องลบพื้นหลัง** เพราะชุดนี้คือพื้นหลังเต็มใบ
4. ถ้าโมเดลใส่ตัวหนังสือ กรอบ หรือลวดลายมาในส่วนบน ให้สั่งแก้ว่า `keep the top half completely empty, no text, no frame`
5. ลองสร้าง 2–3 ครั้งต่อแบบ แล้วเลือกใบที่ส่วนบนโล่งที่สุด

---

## ลำดับ 1: พื้นหลัง 4 แบบ

### `share_bg_dawn.png`: การ์ดหลัก (กวาประจำวัน และคำทำนายอี้จิง)
```
A vertical 9:16 phone wallpaper. The top 55% is an empty, calm sky: a soft smooth gradient from warm cream (#FBF4E8) at the top to pale peach (#F6DCCB), nothing in it except two or three tiny soft clouds near the edges. The bottom 45% is a cute stylized 3D clay landscape: rounded jade-green hills, a few plump cream clouds, a small cinnabar-red pavilion roof peeking out, and the same chibi Taoist sage from the attached image sitting cross-legged on a cloud in the lower right, eyes closed, serene. The very bottom strip is a gentle cream cloud bank, plain enough for a small logo. Soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. No text, no letters, no frame, no border, high detail, app illustration style.
```

### `share_bg_night.png`: การ์ดกลางคืน (สำหรับผู้ใช้ธีมราตรีหมึก หรือเป็นตัวเลือกให้ผู้ใช้กดสลับ)
```
A vertical 9:16 phone wallpaper. The top 55% is an empty, calm night sky: a smooth gradient from deep ink blue (#171B22) to slate (#2B313C), a few tiny soft gold stars near the edges only, a round pale gold moon small in the top right corner. The bottom 45% is a cute stylized 3D clay night landscape: rounded dark jade hills, plump soft blue-grey clouds, two small glowing cinnabar paper lanterns, and the same chibi Taoist sage from the attached image sitting on a cloud in the lower right holding a tiny glowing lantern, peaceful. The very bottom strip is a plain soft cloud bank for a small logo. Soft matte clay with glossy gold accents, rounded chunky proportions, soft moonlight from the top right, warm lantern glow. No text, no letters, no frame, no border, high detail, app illustration style.
```

### `share_bg_newyear.png`: การ์ดกวาประจำปี (แทนแบบแดงทองที่วาดด้วยโค้ด)
```
A vertical 9:16 phone wallpaper for a Lunar New Year greeting. The top 55% is an empty, smooth deep cinnabar red gradient (#8E1B16 to #5C0E0F) with a very faint gold sheen, only a few tiny gold sparkles near the edges. The bottom 45% is a cute stylized 3D clay festive scene: plump gold auspicious clouds, two round red lanterns with gold tassels, a small pile of glossy square-holed gold coins, a few plum blossom branches, and the same chibi Taoist sage from the attached image in festive red robes giving a cheerful bow in the lower right. The very bottom strip is a plain gold cloud band for a small logo. Glossy gold and lacquered red, rounded chunky proportions, soft studio lighting from the top left, warm rim light. No text, no letters, no Chinese characters, no frame, no border, high detail, app illustration style.
```

### `share_bg_siamsi.png`: การ์ดใบเซียมซี
ใบเซียมซีมีกลอนยาว 4–8 บรรทัด จึงให้ส่วนบนโล่ง 65%
```
A vertical 9:16 phone wallpaper. The top 65% is empty: a smooth soft gradient from warm ivory (#FBF6EC) to pale gold (#F3E6C8), only a thin wisp of incense smoke curling in from the bottom. The bottom 35% is a cute stylized 3D clay temple scene: a red lacquered fortune-stick cylinder with a few bamboo sticks, a small bronze incense burner with three glowing incense sticks, two red moon-shaped divination blocks, a few lotus petals, on a low cream cloud. The very bottom strip is plain enough for a small logo. Soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. No text, no letters, no Chinese characters, no frame, no border, high detail, app illustration style.
```

## ลำดับ 2 (ทำทีหลังได้): ตราประจำตรีลักษณ์ 8 ใบ

การ์ดตอนนี้มีภาพทิวทัศน์ที่เปลี่ยนตามกวา (ตรีลักษณ์บนกับล่าง เช่น ดินทับไฟ)
ถ้าอยากเก็บความหมายนี้ไว้ ให้สร้างตราเล็ก 8 ใบ แล้วโค้ดจะวาง 2 ใบคู่กัน (บน + ล่าง) ใต้ชื่อกวา รวมได้ครบ 64 กวาจากภาพแค่ 8 ใบ

สร้าง `tri_heaven` ก่อนจนพอใจ แล้ว**แนบ tri_heaven** ตอนสร้างใบอื่น พร้อมเติม `same style, same colours, same lighting, same camera angle as the attached icon`
ขนาด 512×512 พื้นโปร่งใส

ส่วนท้ายที่ใช้กับทุกใบ:
```
3D app icon, a single round medallion-like object, glossy soft clay toy look with smooth bevelled edges, simplified shapes, slightly chunky proportions, set on a small round cream cloud base. Soft studio lighting from the top left, 30-degree three-quarter angle, very subtle soft shadow beneath. Centered, fills about 80% of the frame, no text, no characters. Palette: cinnabar red, antique gold, jade green, cream and warm white.
```

| ไฟล์ | ตรีลักษณ์ | รูปทรง (วางไว้หน้าส่วนท้าย) |
|---|---|---|
| `tri_heaven.png` | ☰ ฟ้า | `a glowing gold sun disc with soft rays above a small cloud,` |
| `tri_earth.png` | ☷ ดิน | `a plump rounded mound of jade-green earth with a tiny sprout,` |
| `tri_thunder.png` | ☳ ฟ้าร้อง | `a chunky gold lightning bolt bursting from a small grey storm cloud,` |
| `tri_water.png` | ☵ น้ำ | `a rounded curling ocean wave in soft jade and cream with a little foam crest,` |
| `tri_mountain.png` | ☶ ภูเขา | `three rounded jade-green mountain peaks with snowy cream tips,` |
| `tri_wind.png` | ☴ ลม | `soft swirling cream wind curls with two small green leaves riding them,` |
| `tri_fire.png` | ☲ ไฟ | `a plump cinnabar-red and gold flame,` |
| `tri_lake.png` | ☱ ทะเลสาบ | `a small round jade lake with a lotus pad and a tiny ripple,` |

---

ส่งไฟล์มาที่ `~/Downloads/` แล้วบอกชื่อโฟลเดอร์ได้เลย ผมจะ:
- ย่อภาพลงเหลือ 1080×1920 แล้วบีบไฟล์ให้เล็ก
- เปลี่ยนการ์ดให้ใช้ภาพเป็นพื้นหลัง วางตัวหนังสือในส่วนบน ใช้ขีดกวาแบบ 3D สีแดงแบบในแอปแทนเส้นแบน
- ถ้าได้ภาพมากกว่าหนึ่งแบบ จะเพิ่มปุ่มให้ผู้ใช้สลับพื้นหลังในหน้าพรีวิวก่อนแชร์
