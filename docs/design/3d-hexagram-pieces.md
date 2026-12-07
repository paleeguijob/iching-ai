# ชิ้นส่วน 3D: ฉะ ไม้เซียมซี เหรียญ และกระบอกเซียมซี (สไตล์กระเป๋า `cat_work`)

แทนขีดฉะที่วาดด้วยโค้ดทุกหน้า (บันทึกชะตา คัมภีร์ กวาประจำวัน ผลทำนาย กวาประจำปี ตอนโยนเหรียญ) และไม้เซียมซีในบันทึกชะตา

**ไม่ต้องทำภาพฉะทุกแบบ** ทำแค่ 5 ชิ้น แอปเอาไปเรียงเป็นฉะไหนก็ได้เอง:
ขีดหยางวางเต็มแถว ขีดหยินวางคู่กันโดยเว้นช่องตรงกลาง เส้นแปรเปลี่ยนใช้ชิ้นสีทองเหลืองแทนชิ้นสีแดง

ถ้ายังไม่มีไฟล์ไหน แอปจะวาดชิ้นนั้นด้วยโค้ดแบบเดิม ใส่ไฟล์ทีละชิ้นแล้วดูผลได้เลย

## โทนของชุด (มาจากกระเป๋า `cat_work`)

| ส่วน | สี |
|---|---|
| ตัวหลัก (ขีดปกติ) | แดงชาดมันวาว `#E05A3F` → `#C8452B` → `#8E2A18` |
| เส้นแปรเปลี่ยน, ปลอกปลายไม้ | ทองเหลืองเก่า `#E2C27A` → `#B8913F` → `#7A5A22` (แบบหัวล็อกและมุมกระเป๋า) |
| จุดเน้นเล็กๆ | หยก `#5FA88A` (แบบหูหิ้วกระเป๋า) |
| ส่วนสีอ่อน | ครีม `#F6EAD2` |

## วิธีสร้างให้ทั้งชุดเข้ากัน

1. สร้าง **`hex_yang.png` ก่อน** ลองจนชอบ
2. ชิ้นต่อๆ ไป **แนบ `hex_yang.png` เป็นภาพอ้างอิงทุกครั้ง** (และแนบกระเป๋า `cat_work` ด้วยถ้าเครื่องมือรับได้ 2 ภาพ)
3. สร้างทีละภาพ อย่าสั่งหลายชิ้นในภาพเดียว
4. สีหลุดโทน → สั่ง `recolour it using only the palette:` แล้ววางส่วนสีซ้ำ

- **ChatGPT:** ต่อท้ายว่า `transparent background, PNG`
- **Gemini:** ต่อท้ายว่า `on a pure white background` (ผมลบพื้นหลังให้เอง)

**สเปกไฟล์:** แนวนอน 1536×1024 px (หรือใหญ่กว่า), วัตถุอยู่กลางภาพ, ไม่ต้องตัดขอบเอง ส่งมาตามชื่อในตาราง ผมตัดขอบให้คม ตัดที่ว่าง และใส่เข้าแอปให้

## Prompt = รูปทรง + ส่วนสไตล์ + ส่วนสี

**ส่วนสไตล์ (ต่อท้ายทุก prompt):**

> 3D toy object, glossy soft plastic with smooth rounded bevelled edges, chunky and simple, very few details, clean and crisp, like a premium 3D app icon. Soft studio lighting from the top left with one broad soft highlight on the top surface. Front view, camera slightly above (about 15 degrees) so a little of the top face shows, the object lying perfectly level and horizontal, no perspective tilt. No floor, no cast shadow, no reflection. Centered, no text, no letters, no characters or people.

**ส่วนสี (ต่อท้ายสุด):**

> Palette: glossy cinnabar red (#E05A3F light, #C8452B main, #8E2A18 shade), antique brass metal (#E2C27A light, #B8913F main, #7A5A22 shade), a small jade green accent (#5FA88A), warm cream (#F6EAD2). No other colours: no blue, no pink, no grey, no pure yellow gold.

## ชิ้นส่วน

| ไฟล์ | ชิ้น | รูปทรง (ใส่หน้าสุดของ prompt) |
|---|---|---|
| `hex_yang.png` | ขีดหยาง | `a single long horizontal bar, a rounded rectangular block about 6 times as long as it is tall and about as deep as it is tall, made of glossy cinnabar red plastic, small antique brass end caps on both ends,` |
| `hex_yin.png` | ครึ่งขีดหยิน | `a single short horizontal bar, a rounded rectangular block about 2.5 times as long as it is tall and about as deep as it is tall, made of glossy cinnabar red plastic, a small antique brass end cap on both ends, exactly the same height, depth and style as the attached long bar,` |
| `hex_yang_moving.png` | ขีดหยางที่แปรเปลี่ยน | `the same long horizontal bar as the attached image, same shape, size and angle, but made entirely of polished antique brass metal with a soft sheen, a thin jade green inlay line running along the middle of its front face,` |
| `hex_yin_moving.png` | ครึ่งขีดหยินที่แปรเปลี่ยน | `the same short horizontal bar as the attached image, same shape, size and angle, but made entirely of polished antique brass metal with a soft sheen, a thin jade green inlay line running along the middle of its front face,` |
| `siamsi_stick.png` | ไม้เซียมซี | `a single fortune stick (kau cim stick), a long thin round bamboo stick about 9 times as long as it is wide, warm cream bamboo colour with two thin jade green node rings, the right end dipped in glossy cinnabar red lacquer, lying perfectly horizontal,` |

> ไม้เซียมซีให้สร้างแบบ **นอนแนวนอน** เพื่อให้ได้มุมกล้องเดียวกับขีดฉะ แอปจะหมุนเอียงให้เอง

**ตัวอย่างประกอบครบ 1 ชิ้น (`hex_yang.png`):**
`a single long horizontal bar, a rounded rectangular block about 6 times as long as it is tall and about as deep as it is tall, made of glossy cinnabar red plastic, small antique brass end caps on both ends,` + ส่วนสไตล์ + ส่วนสี + `transparent background, PNG`

## ชุดที่ 2: เหรียญ 3 เหรียญตอนโยน (มี animation)

แอปใช้ภาพเหรียญ **2 หน้า** แล้วทำ animation เอง: เหรียญหมุนพลิกกลางอากาศ กระโดดขึ้นแล้วตกลง มีเงาบนพื้น
หมุนถึงครึ่งรอบแอปสลับเป็นอีกหน้าให้เอง ใช้กับเหรียญทั้ง 3 เหรียญ และเหรียญประดับหน้าแรก/หน้าอี้จิงด้วย

**ต่างจากชิ้นอื่นตรงมุมกล้อง:** เหรียญต้อง **หันหน้าตรงเข้ากล้อง เป็นวงกลมเป๊ะ** (แอปเป็นคนพลิกให้ ถ้าภาพเอียงมา ตอนพลิกจะดูผิด)
ใช้ส่วนสไตล์เดิม แต่เปลี่ยนประโยคมุมกล้องเป็น:
`Straight-on front view, the coin facing the camera squarely, a perfect circle, no tilt.`

**สเปกไฟล์:** สี่เหลี่ยมจัตุรัส 1024×1024 px

| ไฟล์ | หน้า | รูปทรง |
|---|---|---|
| `coin_heads.png` | หน้าหยาง (มีตัวอักษร) | `a single round ancient Chinese coin with a square hole in the centre, made of polished antique brass with a thick raised rim and a raised square border around the hole, four bold raised Chinese characters 通 (top) 寶 (bottom) 乾 (right) 坤 (left) around the hole, chunky and toy-like,` |
| `coin_tails.png` | หน้าหยิน (ไม่มีตัวอักษร) | `the back of the same coin as the attached image, same size, rim and square hole, no characters, instead four small raised crescent marks placed top, right, bottom and left of the hole,` |

> ตัวอักษรจีนถ้าออกมาเพี้ยน ให้สร้างใหม่ หรือสั่ง `the characters must be exactly 通 寶 乾 坤, clean and legible`

## ชุดที่ 3: กระบอกเซียมซีตอนเขย่า (มี animation)

แอปใช้ภาพ **กระบอกเปล่า 1 ภาพ** + **ไม้เซียมซี (`siamsi_stick.png` จากชุดแรก)** ที่แอปเอามาปักหลายอันในกระบอกเอง
ตอนกดค้างเขย่า: กระบอกโยกซ้ายขวา ไม้ในกระบอกส่ายและเด้งตามจังหวะ มือถือสั่นตาม พอไม้หล่นแอปเอียงกระบอกแล้วให้ไม้หนึ่งอันตกลงมา
ใช้ภาพเดียวกันในหน้าเลือกชุดเซียมซีด้วย

ใช้ส่วนสไตล์เดิม แต่เปลี่ยนประโยคมุมกล้องเป็น:
`Front view, camera slightly above (about 15 degrees) so the round opening at the top shows as a narrow oval, the cylinder standing perfectly upright.`

**สเปกไฟล์:** แนวตั้ง 1024×1536 px

| ไฟล์ | ชิ้น | รูปทรง |
|---|---|---|
| `siamsi_cylinder.png` | กระบอกเซียมซี (ไม่มีไม้) | `an empty fortune-stick cylinder (kau cim cylinder) with NO sticks in it, a round tube about 1.6 times as tall as it is wide, glossy cinnabar red plastic, two antique brass bands near the top and bottom, a dark open mouth at the top, the bold raised antique brass Chinese character 籤 on the front, chunky and toy-like,` |

> ต้องเป็น **กระบอกเปล่า ไม่มีไม้** เพราะแอปใส่ไม้และทำให้มันขยับเอง ถ้าออกมามีไม้ ให้สั่ง `remove all sticks, the cylinder must be empty`

## ชุดที่ 4: ไม้ปัวตอนโยน (มี animation)

แอปใช้ภาพ **ไม้ปัว 2 ท่า** แล้วทำ animation เอง: ไม้ลอยขึ้น ตีลังกาหมุนกลางอากาศ แล้วตกลงมาวางตามผล มีเงาบนพื้น
แต่ละรอบใช้ภาพเดียวกันทั้งสองอัน (ศักดิ์ = หงายหนึ่งคว่ำหนึ่ง, หัวเราะ = หงายทั้งคู่, ไม่ = คว่ำทั้งคู่)

- **หงาย** = ด้านแบนหงายขึ้น หลังโค้งอยู่ข้างล่าง
- **คว่ำ** = หลังโค้งอยู่ข้างบน ด้านแบนคว่ำลงพื้น

ใช้ส่วนสไตล์เดิม (มุมกล้องเดิม เห็นด้านบนนิดหน่อย) แต่เปลี่ยนท่อนสีเป็น:
`Palette: glossy cinnabar red lacquer (#E05A3F light, #C8452B main, #8E2A18 shade), the flat face a slightly lighter warm red (#D4683F), warm cream (#F6EAD2) only for a tiny highlight. No other colours: no blue, no pink, no grey, no gold.`

**สเปกไฟล์:** แนวนอน 1536×1024 px, ไม้ปัวนอนวางบนพื้นในแนวนอน ปลายแหลมสองข้างชี้ซ้ายขวา

| ไฟล์ | ท่า | รูปทรง |
|---|---|---|
| `pua_down.png` | คว่ำ (สร้างภาพนี้ก่อน) | `a single Chinese divination moon block (jiaobei), a chunky crescent-shaped block of red lacquered wood with two rounded pointed tips, lying on its flat face so the smooth curved back faces up like a small hill, the crescent's two tips pointing left and right,` |
| `pua_up.png` | หงาย (แนบ `pua_down.png`) | `the same moon block as the attached image, same size, colour and angle, but flipped over so it rests on its curved back and the flat face is on top, the flat face showing as a smooth crescent-shaped surface, the two tips curling slightly upward like a boat,` |

> ไม้ปัวต้อง **อันเดียวต่อภาพ** ไม่ใช่คู่ (แอปวางสองอันเอง) และนอนแนวนอนพอดี ไม่เอียง

## เช็กก่อนส่ง

- ขีดหยางกับขีดหยินต้อง **สูงเท่ากัน มุมกล้องเดียวกัน แสงมาทางเดียวกัน** (วางเทียบกันแล้วเหมือนตัดจากชิ้นเดียวกัน)
- ชิ้นทองเหลืองต้องรูปทรงเหมือนชิ้นแดงทุกอย่าง ต่างแค่วัสดุ
- ไม่มีเงาตกบนพื้น (แอปใส่เงาเองให้เท่ากันทุกชิ้น)
- เหรียญ 2 หน้าต้องขนาดและขอบเท่ากัน วางซ้อนกันแล้วตรงกันพอดี
- กระบอกต้องว่างเปล่า ไม่มีไม้
