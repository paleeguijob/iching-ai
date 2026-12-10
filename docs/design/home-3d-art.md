# ภาพ 3D หน้าแรก (Home)

หน้าแรกมีช่องใส่ภาพ 3 ช่อง ตอนนี้แต่ละช่องใช้ภาพชั่วคราวที่วาดด้วยโค้ด (ตราชาด 易, เหรียญทองแดง, กระบอกเซียมซี)
พอวางไฟล์ PNG ลงไปแล้ว build ใหม่ แอปจะใช้ภาพจริงแทนเอง ไม่ต้องแก้โค้ด

| ช่อง | ไฟล์ | ขนาดบนจอ |
|---|---|---|
| ภาพหลักบนแถบสีอุ่น | `frontend/core/resources/src/commonMain/composeResources/files/art/home_hero.png` | 150×150 dp |
| การ์ดอี้จิง + กลางหน้าอี้จิง (แตะเพื่อเริ่มโยน) | `frontend/core/resources/src/commonMain/composeResources/files/art/home_iching.png` | 160×156 dp บนการ์ด, สูงถึง 176 dp บนหน้าอี้จิง |
| การ์ดเซียมซี + หัวหน้าเลือกตำรา | `frontend/core/resources/src/commonMain/composeResources/files/art/home_siamsi.png` | 160×156 dp บนการ์ด, 96×120 dp บนหน้าเลือกตำรา |

ภาพเหรียญกับกระบอกใช้ซ้ำในหน้าอี้จิงและหน้าเลือกตำราเซียมซี จึงยังต้องการแค่ 3 ไฟล์

**ข้อควรระวัง:** ถ้า**ลบหรือเปลี่ยนชื่อ**ไฟล์ภาพ ให้รัน `./gradlew clean` ก่อน build เพราะขั้นคัดลอก resource ของ Gradle เก็บไฟล์เก่าไว้ในโฟลเดอร์ build (ถ้าแค่เพิ่มหรือแทนที่ไฟล์ ไม่ต้อง clean)

## สเปกไฟล์

- PNG **พื้นหลังโปร่งใส**, สี่เหลี่ยมจัตุรัส 768×768 px (ใหญ่สุด 1024)
- วัตถุอยู่กลางภาพ เว้นขอบรอบ ๆ ราว 6–8%
- **ไม่ต้องมีเงาบนพื้น** แอปวาดเงาให้เอง และทำให้ภาพลอยขึ้นลงช้า ๆ
- ไม่มีตัวหนังสือในภาพ (ยกเว้นอักษรจีนบนเหรียญ/กระบอก)
- แสงมาจากซ้ายบน ทั้ง 3 ภาพต้องดูเป็นชุดเดียวกัน: สไตล์ ระยะกล้อง โทนสี
- ไฟล์ละไม่เกิน ~300 KB (ใช้ TinyPNG หรือ `pngquant` บีบได้)

## Prompt (ใช้ได้กับ Midjourney, ChatGPT, Gemini)

ส่วนสไตล์ร่วม ใส่ต่อท้ายทุก prompt เพื่อให้ทั้งชุดเข้ากัน:

> cute stylized 3D illustration, soft clay and glossy plastic materials, rounded chunky shapes, soft studio lighting from top left, gentle rim light, warm palette of cinnabar red, antique gold, jade green and cream, isometric three-quarter view, isolated object on a fully transparent background, no ground shadow, no text, high detail, app icon illustration style

1. **home_hero.png** — นักพรต
   > a friendly chibi Taoist sage with a long white beard and a small topknot, wearing a cinnabar red robe with gold trim, smiling with closed eyes, holding three ancient bronze square-holed coins in one open palm, a small wisp of incense smoke curling beside him, [ส่วนสไตล์ร่วม]

2. **home_iching.png** — เหรียญอี้จิง
   > three ancient Chinese bronze coins with square holes, slightly tilted and stacked loosely as if just tossed, golden bronze with soft highlights and subtle engraved characters, a few tiny gold sparkles around them, [ส่วนสไตล์ร่วม]

3. **home_siamsi.png** — กระบอกเซียมซี
   > a Thai temple fortune stick cylinder (siam si) made of lacquered red-brown wood with a gold band, filled with pale bamboo sticks fanning out at the top, one stick popping up higher than the others, the Chinese character 籤 carved on the front in gold, tilted slightly to the right, [ส่วนสไตล์ร่วม]

Midjourney: ต่อท้าย `--ar 1:1 --style raw` แล้วลบพื้นหลังด้วย remove.bg หรือ Photoshop ถ้าเครื่องมือทำพื้นโปร่งใสให้ไม่ได้

## ถ้าภาพดูไม่เข้าที่

ขนาดและตำแหน่งปรับได้ใน `feature/home/HomeScreen.kt`: `MethodCard` (กล่องภาพ `160.dp × 156.dp`, เลื่อนออกขอบ `offset(x = 8.dp, y = 6.dp)`)
และ `FloatingArt(Modifier.size(150.dp) …)` สำหรับภาพหลัก
