# โปสเตอร์ Premium รอบ 3 — แนวภาพ 3D เหนือจริง (ภาพที่ต้อง gen ใน Gemini)

## ทำไมภาพตัวอย่างถึงดึงสายตา

ไม่ได้มาจากรายละเอียดเยอะ แต่มาจาก 5 อย่างนี้:

1. **ไอเดียเดียวที่ชัดและเกินจริง** เช่น ของชิ้นใหญ่มหึมาคู่กับตัวละครจิ๋ว (เล่นกับสเกล)
2. **พื้นหลังสีเดียว** ทุกอย่างในภาพอยู่ในโทนเดียวกัน มีสีตัดอยู่จุดเดียว
3. **แสงแบบหนัง** มีลำแสงหนึ่งลำ (ไฟหน้ารถไฟ) พาสายตาไปที่ตัวเอก
4. **ตัวละครทำท่าที่เล่าเรื่องได้** เช่นส่องแว่นขยาย หรือขับรถไฟ ไม่ได้แค่ยืนเฉย ๆ
5. **ชื่อเรื่องเป็นตัวอักษรออกแบบ** วางด้านล่างภาพ ส่วนโลโก้และข้อความเล็กอยู่ที่มุม

สำหรับแอปเรา **ต้อง gen ภาพฉากใหม่** เพราะภาพที่มีอยู่ไม่มี "ไอเดียเกินจริง" แบบนี้ ส่วนรายละเอียดทั้งหมด (ชื่อเรื่อง ราคา ข้อดี ปุ่ม) Claude ใส่เองตอนประกอบเหมือนเดิม เพราะ Gemini เขียนภาษาไทยไม่ถูก

## เลือก gen 1 ไอเดีย (หรือลองทั้งหมดแล้วค่อยเลือก)

| ไอเดีย | ภาพ | สื่อว่า |
|---|---|---|
| **A · รถไฟบนคัมภีร์** ★ แนะนำ | นักพรตตัวใหญ่มหึมานั่งสมาธิ ถือคัมภีร์ที่คลี่ยาวลงมาเป็นรางรถไฟ หมอนรางคือขีดกวา คนจิ๋วนั่งรถไฟไม้ขึ้นไปถามนักพรต | ถามนักพรตได้ทุกวัน |
| **B · เหรียญยักษ์** | เหรียญทองโบราณ 3 เหรียญขนาดเท่าดาวเคราะห์ลอยกลางฟ้า นักพรตจิ๋วยืนบนเหรียญถือโคม ส่องดูขีดกวาที่ลอยอยู่ | เสี่ยงทายแล้วได้คำตอบลึกขึ้น |
| **C · ไปรษณีย์ถึงนักพรต** | นักพรตตัวใหญ่นั่งอ่านจดหมาย นกกระเรียนจิ๋วนับสิบบินคาบซองคำถามเข้ามาหา | ถามได้วันละ 5 คำถาม ถามต่อได้ |

## กติกาสำหรับทุกภาพ

- แนบภาพอ้างอิงนักพรต `frontend/core/resources/src/commonMain/composeResources/files/art/share_bg_dawn.jpg` ไปด้วย เพื่อให้หน้าตาตรงกับในแอป
- **ไม่ต้อง**แนบโปสเตอร์ตัวอย่าง (แมวกับรถไฟ) ไปให้ Gemini เพราะมันจะลอกตัวละครและองค์ประกอบมา prompt บรรยายสไตล์ไว้ครบแล้ว
- ตั้งสัดส่วน **4:5** (ขนาด popup ในแอป)
- ไม่มีตัวหนังสือ ตัวเลข หรือโลโก้ในภาพ
- ด้านบน 12% และด้านล่าง 25% ต้องโล่งพอให้วางชื่อเรื่อง ราคา และปุ่ม
- ตั้งชื่อไฟล์ `hero-a.png`, `hero-b.png`, `hero-c.png` (ถ้าได้หลายแบบ ใช้ `hero-a-1.png`, `hero-a-2.png`) แล้ววางใน `marketing/poster-premium-49/assets/`

---

## A · `hero-a.png` — รถไฟบนคัมภีร์ ★

```text
Surreal cinematic 3D poster art, Pixar-quality clay toy render, soft matte materials, rich detail, dramatic but warm lighting, shallow depth of field, strong sense of scale. Vertical 4:5.

A giant chibi Taoist sage from the reference image (same face, topknot with a gold pin, closed eyes, serene smile, cream robe with gold trim) sits in meditation and fills the upper two thirds of the frame, so big that his head is slightly cropped by the top edge and his shoulders spread past both sides. He holds a long paper scroll with both hands; the scroll unrolls down toward the viewer and curves into the lower part of the image, and it becomes a railway track: the ink bars of an I Ching hexagram painted across the paper are the railway sleepers (some bars solid, some split in the middle), with two thin bronze rails running along them.

On the track, in the lower middle, a tiny toy-like wooden train with a red roof and round warm headlight climbs up the scroll toward the sage. In the open window of the front car a tiny curious traveller holds up a small paper note with a question (blank, no writing). A tiny conductor sage in a little jade cap leans out of the cab. The headlight casts one long soft beam of light up the scroll toward the giant sage's hands.

Background: one single color world, a deep warm jade green wall of soft fog, everything tinted by it. Accent colors only on the train (cinnabar red and lamp gold).

Keep the top 12% simple (only the sage's head and fog) and the bottom 25% simple (the scroll track fading into soft fog), because a title, a price stamp and a button will be added there later.

No text, no letters, no numbers, no Chinese characters, no logo, no watermark, no frame.
Avoid: cluttered background, realistic photo style, flat 2D cartoon, extra characters, horror or creepy feeling.
```

## B · `hero-b.png` — เหรียญยักษ์

```text
Surreal cinematic 3D poster art, Pixar-quality clay toy render, soft matte materials with soft gold sheen, rich detail, dramatic lighting, strong sense of scale. Vertical 4:5.

Three enormous ancient gold Chinese coins with square holes float in a deep twilight sky like planets, tilted at different angles, the biggest one in the foreground is partly cropped by the right edge. Standing on the rim of the middle coin, the tiny chibi Taoist sage from the reference image (same face, topknot with a gold pin, serene smile, cream robe with gold trim) holds up a small glowing paper lantern. The lantern light reveals six glowing bars of an I Ching hexagram floating in the air in front of him (some bars solid, some split in the middle), made of warm light.

Background: one single color world, deep indigo-to-jade twilight with soft clouds far below, everything tinted by it. Accent colors only from the gold coins and the lantern's warm light, plus a small cinnabar red tassel on the lantern.

Keep the top 12% and the bottom 25% calm (sky and soft clouds), because a title, a price stamp and a button will be added there later.

No text, no letters, no numbers, no Chinese characters on the coins, no logo, no watermark, no frame.
Avoid: cluttered background, realistic photo style, flat 2D cartoon, extra characters.
```

## C · `hero-c.png` — ไปรษณีย์ถึงนักพรต

```text
Surreal cinematic 3D poster art, Pixar-quality clay toy render, soft matte materials, rich detail, warm cinematic lighting, strong sense of scale. Vertical 4:5.

A giant chibi Taoist sage from the reference image (same face, topknot with a gold pin, eyes gently open and kind, cream robe with gold trim) sits behind a huge low wooden desk, filling the upper two thirds of the frame, reading one small letter held delicately between two fingers. A stream of tiny white cranes flies in from the lower left in a graceful curve, each crane carrying a small sealed envelope with a red wax seal in its beak, heading to the sage. On the desk: a big ink stone, a brush, and a neat stack of opened letters. A warm oil lamp on the desk is the main light.

Background: one single color world, a soft warm cinnabar-orange wall of haze, everything tinted by it. Accent colors only from the white cranes and the red seals.

Keep the top 12% simple and the bottom 25% calm (desk edge fading into haze), because a title, a price stamp and a button will be added there later.

No text, no letters or writing visible on the envelopes, no numbers, no Chinese characters, no logo, no watermark, no frame.
Avoid: cluttered background, realistic photo style, flat 2D cartoon, horror feeling.
```

---

## Claude จะใส่ตอนประกอบ (แนวเดียวกับภาพตัวอย่าง)

- **ชื่อเรื่องด้านล่าง** "ถามนักพรต" ตัวใหญ่ หนา มีขอบ และวางเอียงเล็กน้อยแบบโลโก้หนัง พร้อมบรรทัดเล็ก "ได้ทุกวัน · Premium"
- **ตราประทับสีชาด** "49 บาท/เดือน" วางคร่อมชื่อเรื่อง
- **ข้อดี 3 ข้อ** ตัวเล็ก วางใต้ชื่อเรื่อง
- **มุมบน** ตรา 易經 เล็ก ๆ เป็นโลโก้แอป
- **ด้านล่างสุด** แถบปุ่ม "สมัคร Premium" ทำเป็นแคปซูลเล็กแบบช่องค้นหาในภาพตัวอย่าง
