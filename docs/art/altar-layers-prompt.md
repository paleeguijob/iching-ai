# Prompt: โต๊ะบูชาและของไหว้แบบแยกชิ้น (Gemini)

**เป้าหมาย:** gen โต๊ะเปล่า 1 ภาพ และของไหว้ทีละชิ้นแยกกัน ทุกภาพใช้มุมกล้องและแสงเดียวกัน
พอผมนำของมาวางบนโต๊ะในแอป จะเนียนเหมือนถ่ายภาพเดียว ผู้ใช้วางของได้ทีละชิ้นเหมือนเดิม

**หลักที่ทำให้ต่อกันได้เนียน:**
1. **มุมกล้องเดียวกันทุกภาพ** มองตรงจากด้านหน้า (ไม่เฉียงซ้ายหรือขวา) และก้มลง 25°
   - มุมนี้ทำให้ของทุกชิ้นวางบนโต๊ะได้โดยเปลี่ยนแค่ตำแหน่งขึ้นลงกับขนาด ไม่ต้องบิดภาพ
2. **แสงเดียวกันทุกภาพ** มาจากซ้ายบน นุ่ม และอุ่น
3. **ระบุขนาดจริงเป็นเซนติเมตร** ผมจะย่อขยายแต่ละชิ้นให้ได้ขนาดจริงเทียบกับโต๊ะ
4. **พื้นหลังขาวล้วน** ใต้ฐานมีเงาสัมผัสนุ่ม ๆ อย่างเดียว ผมจะดึงเงานี้มาใช้บนโต๊ะด้วย

**ไม่ต้องใส่ในภาพ เพราะวาดด้วยโค้ดในแอป:** เปลวเทียน แสงเทียน ไฟที่ปลายธูป และควัน

---

## วิธีใช้

1. เปิดแชท Gemini ใหม่ 1 แชท และใช้แชทนี้ gen ครบทุกภาพ Gemini จะได้จำสไตล์ไว้
2. ภาพแรก แนบภาพอ้างอิงสไตล์ของแอป 2–3 ภาพ เช่น `altar_table.png`, `offer_flowers.png` และ `altar_burner.png`
3. ส่ง **บล็อกกลาง** หนึ่งครั้งก่อน แล้วส่ง prompt ของแต่ละชิ้นตามลำดับ ทีละข้อความ
4. ภาพที่ได้ให้ตั้งชื่อตามที่ระบุใต้หัวข้อแต่ละชิ้น แล้ววางไว้ในโฟลเดอร์ใหม่ `iching resource/altar_v2/`
5. ถ้าภาพไหนมุมกล้องเพี้ยน ให้สั่ง gen ใหม่ด้วยข้อความเดิมได้เลย (ดูเช็คลิสต์ท้ายไฟล์)

---

## บล็อกกลาง (ส่งครั้งแรกครั้งเดียว)

```
I am going to ask you for a set of separate images that will be layered on top of each other in an app, so they must all match exactly. Every image in this chat follows these rules:

STYLE: soft, polished 3D render in exactly the style of the attached reference images — smooth clay-like materials, red lacquer, warm gold, celadon jade, gentle highlights. No text, no logos, no people.

CAMERA (identical in every image): straight-on front view — the camera is directly in front of the subject, centered, NOT turned to the left or right, so all horizontal front edges are perfectly horizontal in the image. The camera looks DOWN at 25° from the horizontal, so table tops and the tops of objects are seen slightly from above and round bases appear as flat ellipses. Long lens, minimal perspective distortion.

LIGHT (identical in every image): soft warm studio light from the upper left, gentle fill from the right.

BACKGROUND: pure flat white #FFFFFF, no gradient, no floor texture, no horizon line, no reflection. The only thing on the white is a soft contact shadow directly under the subject's base (short, falling slightly to the lower right).

FRAME: square 1:1, the subject centered horizontally, complete and uncropped, with white margin all round.

Reply "ready" and wait for my first object.
```

---

## 1. โต๊ะเปล่า → `table.png`

```
Image 1: an EMPTY Thai-Chinese ancestral altar table in red lacquer with gold trim and carved gold cloud scrolls, four short curved cabriole legs, and a cream silk runner with thin gold piping lying straight down the exact centre of the top and hanging over the front edge, ending in a point with a small gold-and-jade knot tassel.
Real size: table top 100 cm wide, 50 cm deep; table height 45 cm. The table top is a flat, clear, uncluttered surface — absolutely NOTHING on it.
Framing: the table fills about 85% of the image width. Its front edge is perfectly horizontal and centered. The whole top surface is clearly visible from above (25° camera).
```

## 2. กระถางธูป → `burner.png`

```
Image 2: only the incense burner, alone on the white background, same camera and light as the table.
A round bronze incense burner with a jade-green band decorated with gold scrolls, two lion-head ring handles and three short lion-paw feet. It is filled to just below the rim with smooth pale grey incense ash, the flat ash surface visible from above. NO incense sticks in it.
Real size: 16 cm wide across the body, 13 cm tall.
```

## 3. ธูป 1 ดอก → `incense_stick.png`

```
Image 3: ONE single incense stick, alone on the white background, standing perfectly vertical, same camera and light.
A Thai-Chinese joss stick: a thin bamboo core, the lower 9 cm plain red-painted bamboo, the upper 24 cm coated in dark reddish-brown incense paste, a straight unburnt tip with NO glow and NO smoke.
Real size: 33 cm long, about 4 mm thick. It stands upright, centered, no base, no holder, no shadow.
```

## 4. เทียน → `candle.png`

```
Image 4: one candle alone on the white background, same camera and light.
A red pillar candle with a raised gold dragon coiled around it, standing in a low round gold candle holder with a cloud pattern. UNLIT: just a short black wick, NO flame, NO glow.
Real size: 20 cm tall including the holder; candle 6 cm across, holder 9 cm across.
The candle faces straight toward the camera (the dragon's head toward the viewer), so the same image can be used for both the left and the right candle.
```

## 5. แจกันดอกไม้ → `flowers.png`

```
Image 5: one vase of flowers alone on the white background, same camera and light.
A round celadon-green glazed ceramic vase holding a full bouquet of golden-yellow chrysanthemums and coral-red flowers with green leaves.
Real size: 34 cm tall in total (vase 16 cm tall, 16 cm wide).
```

## 6. ส้ม → `oranges.png`

```
Image 6: one plate of mandarin oranges alone on the white background, same camera and light.
A round cream ceramic plate with a thin gold rim holding five mandarin oranges stacked in a small pyramid, each with a short stem and one or two glossy green leaves.
Real size: plate 22 cm across; the stack is 14 cm tall.
```

## 7. ชุดน้ำชา → `tea.png`

```
Image 7: one tea set alone on the white background, same camera and light.
A small rectangular red lacquer tray with gold-edged rim and short curled feet, holding three small round white porcelain tea cups in a row, each with green tea inside and a tiny pale-green pattern.
Real size: tray 20 cm long, 9 cm deep; cups 4 cm tall. The tray's long side is parallel to the bottom of the image.
```

## 8. ขนม → `sweets.png`

```
Image 8: one plate of Chinese offering sweets alone on the white background, same camera and light.
A small round cream plate with a gold rim holding pink lotus-shaped buns and two round brown sweet cakes.
Real size: plate 15 cm across; sweets up to 5 cm tall.
```

## 9. กระดาษทอง → `goldpaper.png`

```
Image 9: one tray of gold offering paper alone on the white background, same camera and light.
A small shallow red lacquer tray holding a neat pile of folded gold and silver paper ingots (yuanbao shape).
Real size: tray 14 cm long, 9 cm deep; the pile is 6 cm tall. The tray's long side is parallel to the bottom of the image.
```

---

## ถ้าภาพไหนยังไม่ตรง (ส่งต่อในแชทเดิม)

```
Redo the last image with exactly the same object, but fix this: [...]. Keep the camera straight-on from the front, looking down 25°, light from the upper left, pure white background.
```

ตัวอย่างสิ่งที่ใส่แทน `[...]` ได้:
- `the camera is turned to the side — face the object straight from the front`
- `it is seen from too high above — look down only 25°, so the top is a flat ellipse`
- `there is a flame — remove it, the candle must be unlit`
- `the background has a gradient and a floor — make it pure flat white`

---

## ผมจะวางของบนโต๊ะแบบนี้ (ดูจากผู้ใช้)

- **แถวหลัง** (ชิดขอบด้านในของโต๊ะ) จากซ้ายไปขวา: แจกันดอกไม้, เทียนซ้าย, ว่างตรงกลาง, เทียนขวา, ส้ม
- **แถวหน้า** จากซ้ายไปขวา: ชุดน้ำชา, กระถางธูปบนผ้าปูตรงกลาง, ขนม, กระดาษทอง
- **ธูป 3 ดอก** ปักในกระถาง เอียงซ้าย ตรงกลาง และเอียงขวาเล็กน้อย ตัวธูปซ่อนโคนไว้หลังขอบหน้าของกระถาง ไฟที่ปลายธูปและควันวาดด้วยโค้ด
- **ขนาด:** ผมย่อขยายแต่ละชิ้นตามขนาดจริงในเซนติเมตรด้านบน เทียบกับโต๊ะกว้าง 100 ซม. ของแถวหลังจะเล็กลงเล็กน้อยตามระยะ
- **เงา:** ใช้เงาใต้ฐานจากภาพของแต่ละชิ้น ทำให้เข้มขึ้นเล็กน้อยให้เข้ากับพื้นโต๊ะ

## เช็คก่อนส่งภาพกลับมา

- [ ] โต๊ะ: ขอบหน้าเป็นเส้นตรงแนวนอน มองเห็นพื้นโต๊ะด้านบนชัด และบนโต๊ะไม่มีของเลย
- [ ] ทุกชิ้น: มองจากด้านหน้าตรง ๆ ฐานเป็นวงรีแบน ๆ มุมก้มใกล้เคียงกับโต๊ะ
- [ ] ทุกชิ้น: พื้นหลังขาวล้วน ไม่มีพื้น ไม่มีเงายาว และภาพไม่ขาดขอบ
- [ ] เทียนไม่ได้จุด, กระถางไม่มีธูปและมีขี้เถ้าอยู่ข้างใน, ธูปไม่มีไฟและไม่มีควัน
- [ ] สีและแสงของทุกภาพดูเป็นชุดเดียวกัน (แสงมาจากซ้ายบน)
