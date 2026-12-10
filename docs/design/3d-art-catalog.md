# ชุดภาพ 3D สำหรับหน้าอื่นๆ

ภาพชุดนี้ต้องดูเป็นครอบครัวเดียวกับ 3 ภาพที่ใช้อยู่ (นักพรต, เหรียญ, กระบอกเซียมซี)
วิธีที่ได้ผลที่สุดคือ **แนบภาพนักพรต `onb_welcome.png` ไปด้วยทุกครั้ง** เป็นภาพอ้างอิงสไตล์ แล้วตามด้วย prompt

## วิธีใช้

**ChatGPT (GPT-4o / gpt-image):**
1. แนบ `frontend/core/resources/src/commonMain/composeResources/files/art/onb_welcome.png`
2. วาง prompt ของภาพที่ต้องการ แล้วต่อท้ายด้วย **ส่วนสไตล์ร่วม**
3. พิมพ์เพิ่มว่า `transparent background, PNG` ChatGPT ทำพื้นโปร่งใสให้ได้เลย

**Gemini (Nano Banana / Gemini image):**
1. แนบภาพนักพรตเหมือนกัน
2. ใช้ prompt เดียวกัน แต่เปลี่ยนท้ายเป็น `on a pure white background` เพราะ Gemini ยังทำพื้นโปร่งใสไม่ได้แน่นอน
3. ลบพื้นหลังทีหลังด้วย remove.bg, Photoshop หรือแอป Photos ของ Mac (คลิกขวา → Remove Background)

**ทุกภาพ:** สี่เหลี่ยมจัตุรัส อย่างน้อย 768×768 px, PNG พื้นโปร่งใส, ไม่มีเงาบนพื้น (แอปวาดให้เอง), ไม่มีตัวหนังสือในภาพ, วัตถุอยู่กลางภาพ เว้นขอบ ~6%
ตั้งชื่อไฟล์ตามตารางแล้วส่งมา ผมจะต่อเข้าแต่ละหน้าให้

## ส่วนสไตล์ร่วม (ต่อท้ายทุก prompt)

> Match the style of the attached character exactly: cute stylized 3D render, soft matte clay with glossy gold accents, rounded chunky proportions, soft studio lighting from the top left, gentle rim light. Palette: cinnabar red, antique gold, jade green, cream and warm white. Three-quarter view, single object centered, no ground shadow, no text or letters, high detail, app illustration style.

## รายการภาพ

### หน้าเริ่มต้นใช้งาน (Onboarding)

| ไฟล์ | ใช้ที่ไหน |
|---|---|
| `onb_welcome.png` | หน้าแรกที่ผู้ใช้เห็น |
| `onb_scripture.png` | หน้าแนะนำว่าคำทำนายมาจากคัมภีร์จริง |
| `onb_disclaimer.png` | หน้าข้อจำกัดความรับผิดชอบ (เพื่อความบันเทิง) |

- **onb_welcome:** `The same chibi Taoist sage from the attachment, waving hello warmly with one hand, the other hand resting on his belly, eyes closed in a big smile, a small curl of incense smoke beside him.`
- **onb_scripture:** `The same chibi Taoist sage holding an open bamboo-slat scroll with both hands, reading it with a gentle smile, a few small gold sparkles rising from the scroll.`
- **onb_disclaimer:** `A small round red paper lantern with gold caps and a short gold tassel, glowing softly from inside, floating slightly.`

### หน้าดวงประจำวัน (Daily)

- **daily_hero.png:** `A small jade-green stone tablet standing upright, carved with six horizontal bars (some solid, some broken in the middle) like an I Ching hexagram, a soft golden sunrise disc rising behind it, two tiny clouds.`

### หน้าคัมภีร์ (Library)

- **library_hero.png:** `A neat stack of three traditional Chinese thread-bound books in cinnabar red and jade green covers, a rolled bamboo scroll with a gold tie leaning against them, a small calligraphy brush on top.`

### หน้าบันทึกชะตา (Journal)

- **journal_empty.png** (แสดงตอนยังไม่มีบันทึก): `A closed cinnabar-red journal with gold corner caps and a jade ribbon bookmark, a calligraphy brush resting across it, a small round ink stone beside it.`

### หน้าคำทำนาย (Reading)

- **sage_avatar.png** (รูปเล็กข้างคำชี้แนะจากนักพรต แสดงที่ 40–56 dp): `Head and shoulders portrait of the same chibi Taoist sage, facing slightly left, calm closed-eye smile, framed inside a soft cream circle.` (ใช้รูปนี้แบบครอปวงกลม ไม่ต้องตัดพื้นหลัง)

### หน้า Premium และร้านเหรียญ (Paywall)

- **paywall_hero.png:** `The same chibi Taoist sage sitting cross-legged on a fluffy cream cloud, holding a glowing golden coin above his palm, a few gold sparkles around him, serene and generous.`
- **coins_pack.png:** `A small open red silk pouch with a gold drawstring, overflowing with shiny square-holed gold coins, a few coins spilling out in front.`

### เซียมซี

- **siamsi_pua.png** (ไม้ปัวะ): `A pair of crescent-shaped red lacquered divination blocks (jiaobei / moon blocks), one lying flat side up and one round side up, glossy with gold edge highlights.`
- **siamsi_slip.png** (ใบเซียมซี): `A single rolled-open paper fortune slip in pale cream with a red printed border and a small red seal stamp, gently curled at both ends, no readable text.`

### อธิษฐาน (Prayer)

- **prayer_incense.png:** `A small round bronze-gold incense burner with three lit incense sticks standing in it, thin curls of white smoke rising, a jade-green base.`

### สถานะทั่วไป

- **state_offline.png** (ไม่มีอินเทอร์เน็ต / โหลดไม่สำเร็จ): `The same chibi Taoist sage scratching his head with a puzzled but friendly smile, a small grey cloud with a tiny question mark shape above him.` (ถ้าโมเดลใส่ตัวอักษร ให้บอก `the question mark is a simple shape, not text`)
- **state_done.png** (ทำรายการสำเร็จ เช่นซื้อ Premium แล้ว): `The same chibi Taoist sage giving a happy thumbs-up, gold sparkles and a few small confetti pieces in red and gold around him.`

## เรื่องไอคอนแถบล่าง (หน้าแรก / คัมภีร์ / บันทึกชะตา)

แนะนำให้**คงเป็นไอคอนเส้นแบบเดิม** แอปแนว LINE MAN ก็ใช้ไอคอนเส้นที่แถบล่าง
ภาพ 3D ที่ย่อเหลือ 24 dp จะเบลอ และอ่านยากกว่าไอคอนเส้น ภาพ 3D เหมาะกับขนาดตั้งแต่ ~40 dp ขึ้นไป
