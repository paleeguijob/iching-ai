# App Store Connect: ข้อความสำหรับวางในแบบฟอร์ม (iOS 2.1.1)

ไฟล์นี้รวมทุกช่องที่ต้องกรอกก่อนกด "Add for Review" เรียงตามเมนูใน App Store Connect
ดัดแปลงจาก `listing-th.md` / `listing-en.md` ของ Play โดย**ตัดสิ่งที่ iOS ยังไม่มี**: widget, แจ้งเตือนกวาประจำวัน, เขย่าเครื่องด้วยเซ็นเซอร์ (`docs/RELEASE.md` หัวข้อ 9)
ใช้ชุด "ยังไม่เปิดเซียมซี" (`siamsiEnabled = false`) ถ้าเปิดแล้วให้เติมย่อหน้าเซียมซีจาก listing ของ Play

จำนวนตัวอักษรวัดด้วย Python `len()` ตามข้อความในกล่องโค้ด
ห้ามใส่อีโมจิใน Description: App Store Connect ปฏิเสธว่า "contains one or more invalid characters" (ใช้ • ได้)

---

## 1. App Information (ระดับแอป ไม่ผูกกับเวอร์ชัน)

| ช่อง | ค่า |
|---|---|
| Primary language | **Thai** (เพิ่ม English (U.S.) เป็นภาษาที่สอง) |
| Category | Primary **Lifestyle** · Secondary **Entertainment** |
| Content Rights | ไม่มีเนื้อหาของบุคคลที่สาม (ตัวบทอี้จิงเป็นสาธารณสมบัติ คำแปลเขียนเอง) |
| Age Rating | ดูข้อ 4 |
| Privacy Policy URL (TH) | `https://iching-2001a.web.app/privacy` |
| Privacy Policy URL (EN) | `https://iching-2001a.web.app/en/privacy` |

## 2. Pricing and Availability
- Price: **Free**
- ประเทศ: ไทย + สิงคโปร์ มาเลเซีย ฟิลิปปินส์ สหรัฐ สหราชอาณาจักร ออสเตรเลีย แคนาดา (เท่ากับ Play)
- Subscription/IAP ต้องมีราคาในทุกประเทศที่เลือก (ตั้งจากราคาไทยแล้วให้ Apple คำนวณให้)

## 3. หน้าเวอร์ชัน 2.1.1 — ภาษาไทย

### Name (≤ 30)
```
อี้จิง Ai - เสี่ยงทาย ดูดวงจีน
```

### Subtitle (≤ 30)
```
โยนเหรียญ รับคำทำนายจาก AI
```

### Promotional Text (≤ 170, แก้ได้โดยไม่ต้องส่งรีวิว)
```
ตั้งคำถามในใจ โยนเหรียญสามเหรียญตามตำราอี้จิง แล้วรับคำทำนายที่อ้างอิงคัมภีร์ 64 กวา อ่านเข้าใจง่าย ใช้ฟรี
```

### Keywords (≤ 100, คั่นด้วยจุลภาค ไม่เว้นวรรค ไม่ต้องซ้ำคำในชื่อ)
```
ดวง,ทำนาย,คำทำนาย,คัมภีร์,กวา,โยนเหรียญ,ดวงรายวัน,ศาสตร์จีน,เต๋า,I Ching,ดวงความรัก,ดวงการงาน
```

### Description (≤ 4,000)
```
อี้จิง AI คือแอปเสี่ยงทายและดูดวงจีนจากคัมภีร์อี้จิง (I Ching) ตำราพยากรณ์เก่าแก่กว่าสามพันปี ตั้งคำถามที่อยู่ในใจ โยนเหรียญสามเหรียญหกครั้งตามวิธีดั้งเดิม แล้วรับคำทำนายที่อ่านเข้าใจง่ายจากนักพรต AI ซึ่งอ้างอิงตัวบทคัมภีร์ทุกครั้ง

เสี่ยงทายอี้จิงแบบดั้งเดิม
• โยนเหรียญสามเหรียญหกครั้ง ได้กวาครบ 64 กวา 384 เส้น
• ภาพและเสียงแบบม้วนคัมภีร์
• เห็นกวาหลัก เส้นแปร และกวาปลายทาง พร้อมคำตัดสินจากตัวบทเดิม

คำทำนายเข้าใจง่ายจาก AI
• นักพรต AI ตีความกวาให้ตรงกับคำถามของคุณ เรื่องงาน การเงิน ความรัก สุขภาพใจ หรือการตัดสินใจครั้งสำคัญ
• ทุกคำทำนายยึดตัวบทคัมภีร์อี้จิงเป็นแก่น ไม่แต่งขึ้นลอย ๆ
• อ่านตัวบทคัมภีร์ดิบได้เสมอ แม้ไม่ได้ใช้คำทำนาย AI

ดวงรายวันและดวงปีใหม่
• กวาประจำวัน ข้อคิดสั้น ๆ สำหรับเริ่มต้นวันใหม่
• เสี่ยงทายดวงประจำปีในช่วงปีใหม่จีน

บันทึกชะตา
• เก็บประวัติคำถามและคำทำนายทุกครั้ง
• จดบันทึกส่วนตัว และกลับมาดูว่าคำทำนาย "เกิดขึ้นจริงไหม"

แชร์และปรับแต่ง
• แชร์การ์ดคำทำนายสวย ๆ สไตล์ม้วนคัมภีร์ไปยัง LINE, Instagram, Facebook
• เลือกธีมสีที่ชอบ ใช้ได้ทั้งภาษาไทยและอังกฤษ

Premium
• รับคำทำนายได้วันละ 5 ครั้ง โดยไม่ต้องดูโฆษณา
• ถามต่อกับนักพรตในกวาเดิมได้
• ฟังเสียงอ่านคำทำนาย และเก็บบันทึกชะตาได้ไม่จำกัด
• ทดลองใช้ฟรี 1 สัปดาห์สำหรับแพ็กเกจรายปี

เริ่มต้นฟรี ได้คำทำนาย AI ต้อนรับ 1 ครั้ง จากนั้นดูโฆษณาสั้น ๆ เพื่อรับคำทำนายเพิ่ม การเสี่ยงทายและการอ่านตัวบทคัมภีร์ใช้ได้ฟรีไม่จำกัด

Premium เป็นการสมัครสมาชิกแบบต่ออายุอัตโนมัติ (รายเดือนหรือรายปี) ชำระผ่านบัญชี Apple ID และต่ออายุเองเว้นแต่ยกเลิกอย่างน้อย 24 ชั่วโมงก่อนสิ้นรอบ จัดการหรือยกเลิกได้ที่การตั้งค่าบัญชี App Store

หมายเหตุ: คำทำนายสร้างโดย AI (Google Gemini) มีไว้เพื่อความบันเทิงและการสะท้อนคิด มิใช่คำแนะนำทางการแพทย์ กฎหมาย หรือการเงิน

นโยบายความเป็นส่วนตัว: https://iching-2001a.web.app/privacy
ข้อกำหนดการใช้งาน: https://iching-2001a.web.app/terms
```

### URL
- Support URL: `https://iching-2001a.web.app/` (มีอีเมลติดต่อ)
- Marketing URL: `https://iching-2001a.web.app/` (ต้องใส่ AdMob ใช้ยืนยัน app-ads.txt ของแอป iOS)

### What's New
เวอร์ชันแรกบน App Store ช่องนี้ไม่ต้องกรอก

## 3b. หน้าเวอร์ชัน 2.1.1 — English (U.S.)

### Name (≤ 30)
```
I Ching AI: Book of Changes
```

### Subtitle (≤ 30)
```
Toss coins, get an AI reading
```

### Promotional Text (≤ 170)
```
Hold a question in mind, toss three coins the traditional way, and get a clear reading rooted in the 64 hexagrams of the I Ching. Free to start.
```

### Keywords (≤ 100)
```
iching,yijing,oracle,divination,hexagram,fortune,coins,tao,taoist,chinese,zhouyi,daily,reflection
```

### Description (≤ 4,000)
```
I Ching AI brings the I Ching, the Book of Changes, to your iPhone. It is a Chinese oracle more than three thousand years old. Hold a question in mind, toss three coins six times in the traditional way, and receive a clear, easy-to-read reading from an AI hermit that always draws on the original text.

Traditional I Ching reading
• Toss three coins six times to cast any of the 64 hexagrams and 384 lines
• A scroll-style look with sound
• See your primary hexagram, changing lines and resulting hexagram, with the judgment from the original text

Clear readings from AI
• The AI hermit interprets your hexagram for your own question: work, money, love, peace of mind, or a big decision
• Every reading is rooted in the I Ching text, not made up from nothing
• You can always read the plain scripture text, even without an AI reading

Daily hexagram and New Year reading
• A daily hexagram with a short thought to start your day
• Cast a reading for the year ahead around Chinese New Year

Fortune journal
• Keep a history of every question and reading
• Write private notes, and come back later to mark "Did it come true?"

Share and personalize
• Share a beautiful scroll-style reading card with your friends
• Pick the color theme you like
• Use the app in English or Thai

Premium
• 5 readings a day with no ads
• Ask the hermit follow-up questions about the same hexagram
• Listen to your reading read aloud, and keep an unlimited fortune journal
• 1-week free trial on the yearly plan

Start for free with one welcome AI reading, then watch a short ad to earn more readings. Casting the coins and reading the scripture text are free and unlimited.

Premium is an auto-renewing subscription (monthly or yearly), charged to your Apple ID. It renews automatically unless cancelled at least 24 hours before the end of the current period. Manage or cancel it in your App Store account settings.

Note: Readings are generated by AI (Google Gemini) for entertainment and reflection. They are not medical, legal or financial advice.

Privacy Policy: https://iching-2001a.web.app/en/privacy
Terms of Use: https://iching-2001a.web.app/en/terms
```

- Support URL: `https://iching-2001a.web.app/`

## 4. Age Rating
ตอบแบบสอบถามตามจริง:
- ความรุนแรง เพศ ภาษาหยาบ ยาเสพติด สยองขวัญ: **None** ทุกข้อ
- Gambling / Simulated Gambling / Contests: **None / No** (เป็นการทำนายเพื่อความบันเทิง ไม่มีเดิมพันหรือรางวัล)
- Medical or Treatment Information: **None** (มีแค่ข้อความว่าไม่ใช่คำแนะนำทางการแพทย์ และให้เบอร์สายด่วน 1323)
- Unrestricted Web Access: **No** (เปิดแค่ลิงก์ privacy/terms ของเราเอง)
- User-Generated Content / Messaging & Chat: **No** (คำถามและบันทึกเห็นได้แค่เจ้าของ ไม่มีการแชร์ระหว่างผู้ใช้)
- Advertising: **Yes** (AdMob rewarded)
- Parental Controls / Age Assurance: **No**

ผลที่ได้น่าจะต่ำกว่า 12+ ถ้าอยากตาม spec (12+) ให้ใช้ช่อง "Override to higher age rating" แล้วเลือกช่วงอายุที่ใกล้ที่สุดในระบบใหม่ของ Apple (13+)

## 5. App Privacy (ป้ายข้อมูลส่วนตัว)

"Do you or your third-party partners collect data from this app?" → **Yes**

| Data type (ใน App Store Connect) | ใช้ทำอะไร | Linked to user | Used for tracking |
|---|---|---|---|
| Contact Info → **Email Address** (จาก Sign in with Apple) | App Functionality | Yes | No |
| User Content → **Other User Content** (คำถาม บันทึก) | App Functionality | Yes | No |
| Identifiers → **User ID** (Firebase UID, RevenueCat) | App Functionality | Yes | No |
| Identifiers → **Device ID** (hash ไว้จำกัดสิทธิ์ฟรีต่อเครื่อง + IDFA เมื่ออนุญาต ATT) | App Functionality, Third-Party Advertising | Yes | **Yes** |
| Purchases → **Purchase History** | App Functionality | Yes | No |
| Usage Data → **Product Interaction** (Analytics) | Analytics | Yes | No |
| Usage Data → **Advertising Data** (AdMob) | Third-Party Advertising | No | **Yes** |
| Diagnostics → **Crash Data** (Crashlytics) | App Functionality | No | No |
| Diagnostics → **Performance Data** | App Functionality | No | No |

ก่อนกด Publish เทียบกับ `backend/hosting/public/privacy.html` อีกครั้ง ถ้าตรงไหนไม่ตรงให้แก้หน้าเว็บก่อน

## 6. App Review Information
- Sign-in required: **ไม่ติ๊ก** (ใช้ได้ทันทีด้วยบัญชี anonymous)
- Contact: ชื่อ นามสกุล เบอร์โทร อีเมล ของผู้พัฒนา
- Notes (ภาษาอังกฤษ ทีมรีวิวอ่านง่ายกว่า):
```
This app does not show random messages. It uses the traditional three-coin method of the I Ching to cast one of the 64 hexagrams (384 lines). The AI reading is grounded with retrieval (RAG) on the actual classical text of that hexagram, and the app includes an offline library of all 64 hexagrams (the "Library" tab) that works without AI.

Other features: a fortune journal where users record whether a reading "came true", daily hexagram, share cards, Thai and English.

AI content is clearly labelled and every reading has a Report button. Questions about self-harm receive a crisis hotline (Thailand 1323) instead of a reading.

How to test:
- No account needed. The app signs in anonymously on first launch. Sign in with Apple is optional (More tab) and can be used to keep data across devices.
- The first AI reading is free. After that, watch a rewarded ad or subscribe to Premium.
- Purchases can be tested with a Sandbox account. Premium: monthly / yearly (1-week free trial). Consumable: 10 coins.
- Account deletion: More tab > "Delete account and all data". This also revokes Sign in with Apple.
```

## 7. In-App Purchases และ Subscriptions
สำหรับแต่ละตัว (`Premium` monthly, yearly และ `iching_coins_10`):
- ☐ **Review Screenshot**: ภาพหน้า paywall จาก iPhone (ขนาดใดก็ได้ ใช้ภาพเดียวกันได้ทุกตัว)
- ☐ Review Notes: `Unlocks Premium: 5 AI readings a day without ads, follow-up questions, read-aloud and unlimited journal.` (coins: `10 coins, each can be spent on one AI reading.`)
- ☐ สถานะต้องเป็น **Ready to Submit** แล้วในหน้าเวอร์ชัน 2.1.1 → In-App Purchases and Subscriptions → ติ๊กเลือกทั้ง 3 ตัวให้ส่งไปพร้อมแอป
- ☐ Subscription Group `Premium` → App Store Localization: ใส่ชื่อกลุ่มไทย/อังกฤษ

## 8. Screenshots (iPhone)
- ต้องมีอย่างน้อย **6.9"** (1320×2868 หรือ 1290×2796) หรือ 6.5" (1284×2778) ภาพชุด Play (1080×2160) ใช้ไม่ได้เพราะสัดส่วนไม่ตรง
- ถ่ายจาก Simulator iPhone 17 Pro Max (`xcrun simctl io booted screenshot`) ฉากเดียวกับชุด Play: หน้าแรก ถามคำถาม โยนเหรียญ การ์ดกวา คำทำนาย คัมภีร์
- ห้ามมีโฆษณาทดสอบ หรือคำว่า "Android"/"Google Play" ในภาพ
