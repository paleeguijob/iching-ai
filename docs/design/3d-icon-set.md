# ไอคอน 3D สไตล์ Grab (คุมโทนสีเดียว)

ไอคอนชุดนี้ต่างจากภาพนักพรต: เป็น**วัตถุชิ้นเดียว ไม่มีตัวละคร** ทรงเรียบ รายละเอียดน้อย มันวาวแบบของเล่นพลาสติก
ออกแบบให้อ่านรู้เรื่องที่ขนาดเล็ก 48–64 dp บนการ์ดสี่เหลี่ยมพื้นอ่อน มีชื่อใต้ไอคอน แบบหน้า "Rides for your every need" ของ Grab

**ทั้งชุดคุมโทนสีเดียว:** สีมาจาก "ส่วนสีของชุด" บรรทัดเดียวเท่านั้น prompt ของแต่ละไอคอนบอกแค่รูปทรง ไม่บอกสี
อยากเปลี่ยนโทนทั้งชุด ให้เปลี่ยนแค่บรรทัดสีบรรทัดเดียว

## วิธีสร้างให้ทั้งชุดเข้ากัน

1. สร้าง **ไอคอนแรก** ก่อน (แนะนำ `cat_work`) ลองจนชอบ
2. ไอคอนต่อๆ ไป **แนบไอคอนแรกเป็นภาพอ้างอิงทุกครั้ง** แล้วบอก `same style, same colours, same lighting, same camera angle as the attached icon`
3. สร้างทีละภาพ อย่าสั่งหลายไอคอนในภาพเดียว
4. ถ้าภาพไหนมีสีหลุดโทน (เช่น เหรียญออกมาเป็นสีทอง) สั่งแก้ว่า `recolour it using only the palette: ...` แล้ววางบรรทัดสีซ้ำ

- **ChatGPT:** ต่อท้ายว่า `transparent background, PNG`
- **Gemini:** ต่อท้ายว่า `on a pure white background` แล้วลบพื้นหลังทีหลัง (remove.bg หรือ Mac: คลิกขวา → Remove Background)

**สเปกไฟล์:** สี่เหลี่ยมจัตุรัส 512×512 px, PNG พื้นโปร่งใส, วัตถุกินพื้นที่ ~80% ของภาพ, ไม่มีตัวหนังสือ
ตั้งชื่อตามตารางแล้วส่งมา ผมจะต่อเข้าแอปให้

## Prompt = รูปทรงของไอคอน + ส่วนสไตล์ + ส่วนสี

**ส่วนสไตล์ (ต่อท้ายทุก prompt):**

> 3D app icon, a single object, glossy soft plastic toy look with smooth bevelled edges, simplified shapes with very few details, slightly chunky proportions, clean and crisp. Soft studio lighting from the top left with a gentle highlight, viewed from a 30-degree three-quarter angle. A very subtle soft shadow directly beneath the object. Centered, the object fills about 80% of the frame, no text, no letters, no characters or people.

**ส่วนสี (ต่อท้ายสุด เลือกโทนเดียวแล้วใช้กับทุกไอคอน):**

- **แดงชาด** ⭐ แนะนำ (เข้ากับแถบสีอุ่นและหัวข้อสีแดงในแอป):
  > Strict monochrome palette: every part is a shade of cinnabar red, from light coral (#F2A48A) through cinnabar (#C8452B) to deep brick (#8E2A18), with warm cream white (#FFF4EA) for highlights and secondary parts. No other colours: no gold, no yellow, no green, no blue, no pink, no grey metal.
- **ทอง:**
  > Strict monochrome palette: every part is a shade of antique gold, from pale champagne (#F3DFAE) through gold (#D2A24C) to deep bronze (#8A6326), with warm cream white (#FFF6E6) for highlights and secondary parts. No other colours: no red, no green, no blue, no grey metal.
- **หยก:**
  > Strict monochrome palette: every part is a shade of jade green, from pale mint (#BFE3CF) through jade (#4E9A72) to deep forest jade (#2C5E45), with warm cream white (#F7F4EA) for highlights and secondary parts. No other colours: no red, no gold, no blue, no grey metal.

ตัวอย่างประกอบครบ 1 ไอคอน (แดงชาด):
`a briefcase with a clasp and rounded corner caps,` + ส่วนสไตล์ + ส่วนสีแดงชาด

## ชุดที่ 1: หมวดคำถาม (หน้าอี้จิง)

ตอนนี้เป็นปุ่มตัวหนังสือเล็กๆ ถ้ามีไอคอน จะเปลี่ยนเป็นการ์ดไอคอน 5 ใบให้แตะเลือกหมวดได้

| ไฟล์ | หมวด | รูปทรง |
|---|---|---|
| `cat_work.png` | การงาน | `a briefcase with a clasp and rounded corner caps` |
| `cat_love.png` | ความรัก | `two plump hearts side by side, tied together by a thin thread` |
| `cat_money.png` | การเงิน | `a Chinese ingot (yuanbao) resting on two stacked square-holed coins` |
| `cat_decision.png` | การตัดสินใจ | `a signpost with two arrow boards pointing in opposite directions, on a small round base` |
| `cat_mind.png` | สุขภาพใจ | `a lotus flower in full bloom floating on a round lily pad` |

## ชุดที่ 2: ทางลัด (หน้าแรก หรือเมนู)

| ไฟล์ | ใช้กับ | รูปทรง |
|---|---|---|
| `ic_daily.png` | กวาประจำวัน | `a desk calendar with a top binding and two rings, its page showing six short horizontal bars (some solid, some broken in the middle), a small sun peeking from behind` |
| `ic_library.png` | คัมภีร์ | `a thick thread-bound Chinese book with spine ties, slightly open` |
| `ic_journal.png` | บันทึกชะตา | `a notebook with an elastic band and a calligraphy brush resting diagonally on it` |
| `ic_year.png` | กวาประจำปี | `a red-envelope style gift envelope with a round coin emblem in the middle and a few small sparkles` |
| `ic_premium.png` | Premium | `a round medallion with a raised gem in the center and a short ribbon below` |
| `ic_coins.png` | ซื้อเหรียญ | `a small silk pouch with a drawstring and three square-holed coins spilling out` |

## ชุดที่ 3: เมนูตั้งค่า (ใช้ 40 dp ข้างหน้าแต่ละแถว)

| ไฟล์ | แถว | รูปทรง |
|---|---|---|
| `set_sound.png` | เสียงเหรียญและกระดิ่งลม | `a wind chime with three short tubes hanging from a small pagoda roof` |
| `set_notify.png` | แจ้งเตือนกวาประจำวัน | `a notification bell with a small round dot badge on its top right` |
| `set_theme.png` | ธีม | `a painter's palette with four round paint blobs in different shades of the palette` |
| `set_language.png` | ภาษา | `a globe with a small speech bubble in front of it` |
| `set_account.png` | บัญชี | `a round ID badge showing a simple person silhouette, a clip on top` |
| `set_restore.png` | กู้คืนการซื้อ | `a square-holed coin with a circular refresh arrow wrapping around it` |
| `set_share.png` | แชร์แอปให้เพื่อน | `a paper plane flying slightly upward with a short motion trail` |
| `set_feedback.png` | ส่งความเห็น | `a speech bubble with three small dots inside and a tiny heart at its corner` |
| `set_howto.png` | วิธีเสี่ยงทาย | `an open booklet with three square-holed coins lying on its pages` |
| `set_privacy.png` | นโยบายความเป็นส่วนตัว | `a shield with a small padlock in the center` |
| `set_terms.png` | ข้อกำหนดการใช้งาน | `a document sheet with a folded top corner and a small wax seal at the bottom` |
| `set_delete.png` | ลบบัญชี | `a trash bin with its lid slightly lifted` |

## ทำไมไม่ใช้สไตล์นักพรตกับไอคอน

ภาพนักพรตเป็นตัวละครที่มีรายละเอียดเยอะ เหมาะกับขนาดใหญ่ 120 dp ขึ้นไป
ไอคอนต้องอ่านออกในพริบตาที่ขนาดเล็ก จึงต้องเป็นวัตถุชิ้นเดียว ทรงชัด แบบ Grab
ไอคอนโทนแดงชาดจะเข้ากับภาพนักพรตชุดแดงและแถบสีอุ่นของแอป
