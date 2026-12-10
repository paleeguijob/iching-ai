# ภาพชุดถัดไป: เรียงตามความคุ้ม

ตอนนี้แอปมีภาพ 13 ไฟล์ และใช้ภาพนักพรตท่าเดียว (`home_hero.png`) ซ้ำหลายที่ ได้แก่หน้าแรก หน้าบันทึกว่าง และค้นหาไม่เจอ
ภาพชุดนี้เพิ่มท่าทางให้นักพรต เพื่อให้แต่ละหน้ามีภาพที่บอกเรื่องของหน้านั้นเอง

แต่ละ prompt ด้านล่าง**คัดลอกวางได้ทั้งก้อน** เพราะใส่ส่วนสไตล์ไว้ในตัวแล้ว

## วิธีสร้าง

1. **แนบ `onb_welcome.png` ทุกครั้ง** (`frontend/core/resources/src/commonMain/composeResources/files/art/onb_welcome.png`) เพื่อให้หน้าตาและชุดของนักพรตตรงกัน
2. **ChatGPT:** วาง prompt ตามด้วย `transparent background, PNG`
3. **Gemini:** วาง prompt ตามด้วย `on a pure white background` แล้วลบพื้นหลังทีหลัง (บน Mac: คลิกขวา → Remove Background)
4. สร้างทีละภาพ ถ้าโมเดลใส่ตัวหนังสือมาในภาพ ให้สั่งแก้ว่า `remove all text and letters`

**ไฟล์:** PNG พื้นโปร่งใส, สี่เหลี่ยมจัตุรัส 768×768 px ขึ้นไป, ตัวละครหรือวัตถุอยู่กลางภาพ, เว้นขอบประมาณ 6%, ไม่มีเงาบนพื้น
ตั้งชื่อไฟล์ตามที่ระบุ แล้วส่งมา ผมจะต่อเข้าแอปให้

---

## ลำดับ 1: ภาพนักพรตท่าใหม่ (ได้ผลมากที่สุด)

### `sage_writing.png`: หน้าบันทึกชะตาตอนยังไม่มีบันทึก
```
The same chibi Taoist sage from the attached image, sitting on a small cushion, writing in an open cinnabar-red journal with a calligraphy brush, eyes closed in a content smile, a small round ink stone beside him. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `sage_searching.png`: ค้นหาแล้วไม่เจอ
```
The same chibi Taoist sage from the attached image, leaning forward and peering through a round gold-rimmed magnifying glass held in one hand, the other hand stroking his beard, a curious and friendly expression. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `sage_avatar.png`: รูปเล็กข้างคำชี้แนะของนักพรต (แสดงที่ 40–56 dp)
ใช้พื้นวงกลมสีครีม ไม่ต้องลบพื้นหลัง
```
Head and shoulders portrait of the same chibi Taoist sage from the attached image, facing slightly left, calm closed-eye smile, centered inside a soft cream circle that fills the frame. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, soft studio lighting from the top left. No text or letters.
```

### `sage_puzzled.png`: ไม่มีอินเทอร์เน็ต หรือโหลดไม่สำเร็จ
```
The same chibi Taoist sage from the attached image, scratching his head with a puzzled but friendly smile, a small grey cloud floating above him with a simple question-mark shape (a shape, not text). Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `sage_cheer.png`: ทำรายการสำเร็จ (สมัคร Premium, ซื้อเหรียญ, กู้คืนการซื้อ)
```
The same chibi Taoist sage from the attached image, giving a happy thumbs-up with a big closed-eye smile, small gold sparkles and a few red and gold confetti pieces around him. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

## ลำดับ 2: ภาพหลักของแต่ละหน้า

### `paywall_hero.png`: หัวหน้า Premium
```
The same chibi Taoist sage from the attached image, sitting cross-legged on a fluffy cream cloud, holding a glowing square-holed gold coin above his palm, a few gold sparkles around him, serene and generous. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `daily_hero.png`: หน้ากวาประจำวัน
```
A small jade-green stone tablet standing upright, carved with six horizontal bars (some solid, some broken in the middle) like an I Ching hexagram, a soft golden sunrise disc rising behind it, two tiny cream clouds. Match the style of the attached image exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no text or letters, high detail, app illustration style.
```

### `onb_welcome.png`: หน้าแรกที่ผู้ใช้ใหม่เห็น
```
The same chibi Taoist sage from the attached image, waving hello warmly with one hand, the other hand resting on his belly, eyes closed in a big smile, a small curl of incense smoke beside him. Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, centered, no ground shadow, no text or letters, high detail, app illustration style.
```

## ลำดับ 3: ไอคอนหมวดคำถาม 5 ใบ (การ์ดเลือกหมวดในหน้าอี้จิง)

ไอคอนชุดนี้เป็นวัตถุชิ้นเดียว ไม่มีตัวละคร โทนแดงชาดทั้งชุด
สร้าง `cat_work` ก่อนจนพอใจ แล้ว**แนบ cat_work แทนภาพนักพรต**ตอนสร้างใบอื่น พร้อมเติม `same style, same colours, same lighting, same camera angle as the attached icon`
ขนาด 512×512 px และวัตถุกินพื้นที่ประมาณ 80% ของภาพ

ส่วนท้ายที่ใช้กับทุกใบ (คัดลอกต่อท้ายรูปทรงของแต่ละใบ):
```
3D app icon, a single object, glossy soft plastic toy look with smooth bevelled edges, simplified shapes with very few details, slightly chunky proportions. Soft studio lighting from the top left, 30-degree three-quarter angle, a very subtle soft shadow directly beneath. Centered, fills about 80% of the frame, no text, no characters. Strict monochrome palette: every part is a shade of cinnabar red, from light coral (#F2A48A) through cinnabar (#C8452B) to deep brick (#8E2A18), with warm cream white (#FFF4EA) for highlights. No gold, no yellow, no green, no blue, no grey metal.
```

| ไฟล์ | หมวด | รูปทรง (วางไว้หน้าส่วนท้าย) |
|---|---|---|
| `cat_work.png` | การงาน | `a briefcase with a clasp and rounded corner caps,` |
| `cat_love.png` | ความรัก | `two plump hearts side by side, tied together by a thin thread,` |
| `cat_money.png` | การเงิน | `a Chinese ingot (yuanbao) resting on two stacked square-holed coins,` |
| `cat_decision.png` | การตัดสินใจ | `a signpost with two arrow boards pointing in opposite directions, on a small round base,` |
| `cat_mind.png` | สุขภาพใจ | `a lotus flower in full bloom floating on a round lily pad,` |

---

ไอคอนเมนูตั้งค่า 12 ใบ และไอคอนทางลัด อยู่ใน `3d-icon-set.md` ชุดนั้นเก็บไว้ทำทีหลังได้
หน้าตั้งค่ายังอ่านง่ายดีแม้ไม่มีไอคอน

---

## ไอคอน Premium (หน้าอื่นๆ และหน้า Premium)

ไอคอนนี้ไม่มีตัวละคร เป็นวัตถุชิ้นเดียวมันวาว ไล่สีทอง → ส้มชาด → ชมพูกุหลาบ เข้ากับแถบ Premium ที่ไล่สีแบบเดียวกัน
ไม่ต้องแนบภาพนักพรต ขนาด 512×512 px พื้นโปร่งใส วัตถุกินพื้นที่ราว 80% ของภาพ

### `premium_badge.png` (แนะนำ): อัญมณีในกรอบเหรียญ
```
A glossy 3D premium badge icon: a plump rounded diamond-shaped gem standing upright, set into a thin ring shaped like an old square-holed Chinese coin, smooth bevelled edges, soft toy-like glossy finish with a bright specular highlight on the upper left and a gentle iridescent sheen. Gradient colours flowing across the gem from warm champagne gold (#F6D58A) at the top left through tangerine and cinnabar (#E07A4A, #C8452B) to rose pink (#C4456A) at the bottom right; the coin ring in antique gold (#D2A24C). A few tiny four-point sparkles around it. Soft studio lighting from the top left, 3/4 view, a very subtle soft shadow beneath. Centered, single object, no text, no letters, no characters.
```

### ทางเลือก `premium_badge.png`: ปุ่มหยกทรงหยดน้ำ
```
A glossy 3D premium badge icon: a smooth rounded teardrop-shaped jewel lying slightly tilted, with a small gold cap and a tiny gold tassel, soft toy-like glossy finish, bright specular highlight on the upper left. Gradient colours from warm champagne gold (#F6D58A) through coral and cinnabar (#E07A4A, #C8452B) to rose pink (#C4456A). A few tiny four-point sparkles. Soft studio lighting from the top left, 3/4 view, very subtle soft shadow beneath. Centered, single object, no text, no letters, no characters.
```

**ChatGPT:** ต่อท้าย prompt ว่า `transparent background, PNG`
**Gemini:** ต่อท้ายว่า `on a pure white background` ส่วนพื้นหลังผมตัดให้เองตอนใส่เข้าแอป
