# คู่มือขึ้น Store — อี้จิง AI v1.0 (MVP), v1.1 (หัวข้อ 11), v1.2 (หัวข้อ 12), v1.3 (หัวข้อ 13) และ 2.0 (หัวข้อ 14)

**ลำดับการปล่อย: Android ก่อน** · iOS ทำภายหลังเมื่อสมัคร Apple Developer แล้ว (รวมไว้ที่หัวข้อ 9)

โค้ด backend และแอป Android พร้อมแล้ว เหลือขั้นตอนที่ต้องใช้บัญชีของคุณเอง ทำตามลำดับด้านล่าง
(☐ = ต้องทำเอง · ☑ = ทำแล้ว · ค่าที่ต้องกรอกอยู่ใน `frontend/local.properties` และ Firebase secrets)

โครงสร้าง: **`frontend/`** = แอป (เปิดใน Android Studio) · **`backend/`** = Firebase (รันคำสั่ง `firebase` จากโฟลเดอร์นี้)

---

## 0. สิ่งที่เปลี่ยนจากเวอร์ชันก่อน (สรุปสำหรับรีวิวโค้ด)

| ด้าน | เดิม | ตอนนี้ |
|---|---|---|
| เรียก AI | แอปเรียก Gemini ตรง ฝัง API key ในแอป | ผ่าน Cloud Function `api` เท่านั้น key อยู่ใน Firebase Secret |
| สุ่มกวา | ในเครื่อง | ฝั่ง server (crypto RNG, 3 เหรียญ = 1/8, 3/8, 3/8, 1/8) แอปเล่นแอนิเมชันตามผล · ออฟไลน์ยังสุ่มในเครื่องได้แต่ได้แค่ตัวบท |
| โควตา | ไม่มี | Free ไม่มีสิทธิ์ฟรีรายวัน (ตั้งแต่ 6 พ.ย. 2026) · คำทำนายต้อนรับ 1 ครั้งตลอดชีพ (ต่อบัญชี + ต่อเครื่อง) · โฆษณาแลก 3/วัน (`gemini-3.1-flash-lite`) · Premium 5/วัน (`gemini-3.5-flash-lite`) · เหรียญ 1 = 1 คำทำนาย · จำกัดต่อเครื่อง · rate limit 8 วิ · Gemini error = คืนโควตา |
| บัญชี | ไม่มี | Firebase Anonymous → ผูก Google (Android) / Sign in with Apple (iOS) · ลบบัญชีในแอป |
| เงิน | ไม่มี | RevenueCat (รายเดือน 49 / รายปี 390 + ทดลอง 7 วัน / เหรียญ 29 บาท 10 เหรียญ) + AdMob rewarded |
| ถามต่อ | ไม่มี | Premium ถามต่อ 3 รอบ/คำทำนาย (ส่งสรุป ไม่ส่ง history เต็ม) |
| Journal | เก็บในเครื่อง | Free เห็น 7 วันล่าสุด · Premium ไม่จำกัด + ดึงจาก server ข้ามเครื่อง · ปุ่ม "เกิดขึ้นจริงไหม" + บันทึกส่วนตัว |
| Safety | ไม่มี | คำถามทำร้ายตนเอง/ฉุกเฉินทางการแพทย์ → ข้อความคงที่ + 1323/1669 ไม่ทำนาย ไม่ตัดโควตา |
| Store compliance | ไม่มี | Onboarding disclaimer, ป้าย "สร้างโดย AI", ปุ่มรายงานคำตอบ, Restore/Manage subscription, เงื่อนไขต่ออายุบน paywall, privacy/terms/delete-account บน Firebase Hosting, ATT + UMP consent |
| Persona | "ห้ามบอกว่าเป็น AI" | ไม่พูดถึงเทคโนโลยีในคำทำนาย แต่ถ้าถามตรง ๆ ต้องยอมรับ |
| ให้คะแนน / ความเห็น | ไม่มี | หน้าต่างให้ดาวของ Play ขึ้นเมื่อกลับหน้าแรกหลังทำนายครบ 3 ครั้ง ติดตั้งมาแล้ว 2 วัน เว้น 30 วัน (ไม่ถามความรู้สึกก่อน ตามนโยบาย Play) · Settings มี "ให้คะแนนแอป" และ "ส่งความเห็น" → `POST /feedback` เก็บใน `feedback/` วันละ 5 ข้อความ (นับใน transaction ที่ `users/{uid}/meta/feedback`) |

ไฟล์สำคัญ: `backend/functions/src/core/*` (logic ทั้งหมดของ server + เทสต์) · `frontend/composeApp/.../session/AppSession.kt` ·
`frontend/composeApp/.../feature/divination/DivinationViewModel.kt` · `frontend/composeApp/.../platform/NativeBridges.kt` (สัญญากับโค้ด native) ·
`frontend/androidApp/.../platform/*` · `frontend/iosApp/iosApp/Bridges/*`

### ค่าใช้จ่าย (เช็กล่าสุด 31 ต.ค. 2026, คิด 1 USD ≈ 35 บาท)

| รายการ | ค่าใช้จ่าย |
|---|---|
| Google Play | $25 จ่ายครั้งเดียว |
| ค่าธรรมเนียม Play | 15% ของรายได้ 1M USD แรก |
| RevenueCat | ฟรีถึงรายได้ $2,500/เดือน จากนั้น 1% |
| Gemini paid tier | 3.1 Flash-Lite ~0.06 บาท/คำทำนาย · 3.5 Flash-Lite ~0.09 บาท/คำทำนาย (input 2,000 + output 800 tokens) · รุ่น 2.5 ไม่เปิดให้ผู้ใช้ใหม่แล้ว |
| Firebase Blaze | จ่ายตามใช้ มีโควตาฟรี |
| Apple Developer (ตอนทำ iOS) | $99/ปี |

---

## 1. Firebase

1. ☐ อัปเกรดเป็นแผน **Blaze** (Cloud Functions + Secret Manager ต้องใช้)
2. ☑ `backend/.firebaserc` ใส่ project id แล้ว (`iching-2001a`)
3. ☐ Authentication → Sign-in method: เปิด **Anonymous** และ **Google**
4. ☑ ลงทะเบียนแอป Android (`com.iching.ai`) และวาง `google-services.json` แล้ว
   - ☐ ใส่ SHA-1 และ SHA-256 ของ debug key ให้ครบ และเพิ่ม **App signing key ของ Play** หลังอัปโหลดครั้งแรก (หัวข้อ 4) แล้วดาวน์โหลด `google-services.json` ใหม่
5. ☐ App Check: Android = **Play Integrity** · debug token ประจำ: ใส่ `APPCHECK_DEBUG_TOKEN=<UUID>` ใน `frontend/local.properties` แล้วลงทะเบียนค่านั้นครั้งเดียวใน "Manage debug tokens" ทุก debug build บนทุกเครื่องจะใช้ตัวนี้ (ถ้าไม่ใส่ แอปจะสุ่ม token ใหม่ทุกครั้งที่ติดตั้ง และพิมพ์ไว้ใน Logcat)
6. ☐ Firestore: สร้างฐานข้อมูล (region `asia-southeast1`)
7. ☐ เปิด billing ให้โปรเจกต์ของ Gemini key ใน AI Studio ก่อนเปิดจริง: free tier มี rate limit และ Google นำเนื้อหาไปปรับปรุงผลิตภัณฑ์ได้ ส่วน paid tier ไม่นำไปใช้
8. ☐ ตั้ง **Budget alert** ที่ 50/90/100% ใน Google Cloud Billing **ของโปรเจกต์ที่เป็นเจ้าของ Gemini key** (อาจไม่ใช่โปรเจกต์เดียวกับ Firebase) · budget แค่แจ้งเตือน ไม่ได้หยุดการใช้จ่าย ต้องใช้ kill-switch ด้านล่างเอง
9. ☐ ตั้ง secrets แล้ว deploy:
   ```bash
   npm i -g firebase-tools && firebase login
   cd backend/functions && npm install && npm test   # เทสต์ต้องผ่านทั้งหมด
   npm run test:emulator   # Firestore จริงบน emulator ในเครื่อง: เหรียญ, การรวมบัญชี, security rules (ต้องมี Java)
   firebase functions:secrets:set GEMINI_API_KEY          # key จาก aistudio.google.com
   firebase functions:secrets:set REVENUECAT_API_KEY      # sk_... (ยังไม่มีใส่ unset ไปก่อน)
   firebase functions:secrets:set REVENUECAT_WEBHOOK_AUTH # สุ่มยาว ๆ เช่น openssl rand -hex 32
   cd .. && firebase deploy --only functions,firestore:rules,hosting   # รันใน backend/
   ```
10. ☐ ใส่ URL ใน `frontend/local.properties`:
    ```properties
    ICHING_API_BASE_URL=https://asia-southeast1-<project-id>.cloudfunctions.net/api
    ICHING_WEB_BASE_URL=https://<project-id>.web.app
    ```
11. ☐ แก้ `backend/hosting/public/*.html`: แทน `SUPPORT_EMAIL`, `DEVELOPER_NAME`, `EFFECTIVE_DATE` แล้ว deploy hosting อีกรอบ

**Kill-switch / ปรับโควตาโดยไม่ต้อง deploy:** สร้างเอกสาร Firestore `config/runtime` ใส่ฟิลด์ที่ต้องการ override เช่น
`aiEnabled: false` (ปิด AI ทุกคน → ได้ตัวบทแทน), `forceModel: "gemini-3.1-flash-lite"` (สลับทุกคนไปรุ่นถูก),
`freeDailyReadings` (ค่าเริ่มต้น 0 = ไม่มีคำทำนายฟรี), `premiumDailyReadings` (5), `adRewardsPerDay` (3), `welcomeReadings` (1 = คำทำนายต้อนรับต่อบัญชีและต่อเครื่อง, 0 = ปิด), `enforceAppCheck` — มีผลภายใน 60 วินาที (ดูค่าทั้งหมดใน `backend/functions/src/core/quota.ts`)

**รุ่น Gemini:** ห้ามใช้ alias `-latest` เพราะอาจถูกเลื่อนไปรุ่นที่แพงกว่าโดยไม่ต้องแก้โค้ด (เช่น 3.8 Flash $0.75/$3.75 ถึงสิ้นปี 2026 และ $1.50/$7.50 ตั้งแต่ 1 ม.ค. 2027)
รุ่น 2.5 ยังไม่มีวันปิดบริการ แต่ Google ไม่ได้จัดเป็นรุ่น stable จึงต้องคอยดูประกาศและหน้า deprecations · ก่อนเปลี่ยนรุ่นให้ทดสอบคุณภาพภาษาไทยและคิดต้นทุนใหม่เทียบ KPI ≤ 0.10 บาท/คำทำนาย

**ดูต้นทุนจริง:** Cloud Logging กรอง `jsonPayload.message="reading_cost"` (มี tokensIn/tokensOut/costThb ต่อคำขอ) → สร้าง Log sink ไป BigQuery ถ้าต้องการรายงาน
ราคาใน `PRICES_USD_PER_M` (`backend/functions/src/core/gemini.ts`) ตรงกับหน้า pricing ของ Google ณ วันที่ด้านบน · ถ้าเปลี่ยนรุ่นต้องเพิ่มราคาของรุ่นนั้นด้วย ไม่งั้น log จะคิดเป็นราคา 2.5 Flash

---

## 2. จำลองการจ่ายใน debug (RevenueCat Test Store)

ทำได้ทันที ไม่ต้องมีบัญชี Google Play · ตอนซื้อจะมีหน้าต่างให้กดจำลองว่าสำเร็จ ล้มเหลว หรือยกเลิก

1. ☐ สร้างโปรเจกต์ RevenueCat → Apps and providers → Test configuration → สร้าง **Test Store** เพื่อรับ key `test_...`
2. ☐ Product catalog: สร้างสินค้า Test Store โดยใช้ id ตรงตามนี้ (backend เทียบ id ของเหรียญแบบตรงตัว)
   - `iching_premium_monthly` · `iching_premium_yearly` · `iching_coins_10`
3. ☐ Entitlement ชื่อ **`iching_premium`** ผูกกับ 2 subscription (backend เทียบชื่อนี้แบบตรงตัว)
4. ☐ Offering ที่เป็น **Current**: package Monthly, Annual และ custom package สำหรับ `iching_coins_10`
5. ☐ ใส่ test key ใน `frontend/local.properties` (ใช้เฉพาะ debug build):
   ```properties
   REVENUECAT_ANDROID_TEST_KEY=test_...
   ```
6. ☐ ตั้ง `REVENUECAT_API_KEY` เป็น secret key v1 (`sk_...`) ของโปรเจกต์เดียวกัน แล้ว `firebase deploy --only functions` (ถ้าไม่มี `/purchases/sync` จะตอบ 503 และ Premium จะไม่ติด)

**ข้อควรรู้**
- **ห้ามใส่ test key ใน `REVENUECAT_ANDROID_KEY`** — RevenueCat จะตั้งใจ crash ใน release build รวมถึง Play test track ทุกแบบ · Gradle ถูกตั้งให้ build ไม่ผ่านถ้าพลาด
- สมาชิกรายเดือนหมดอายุใน 25 นาที รายปีใน 5 ชั่วโมง (ต่ออายุเองสูงสุด 5 รอบแล้วยกเลิก) ใช้ทดสอบการหมดอายุได้
- แก้ราคา/ระยะเวลาสินค้าเดิมไม่ได้ ต้องสร้างใหม่แล้วสลับใน offering
- เอกสารไม่ได้ระบุว่ารองรับ consumable, ช่วงทดลองฟรี, webhook และ REST v1 กับ Test Store หรือไม่ — ต้องลองจริง ถ้าไม่ได้ให้ทดสอบส่วนนั้นด้วย Play license testing (หัวข้อ 4)

---

## 3. Build Android

### Build บนเครื่องอื่น: ดึง credential จาก Secret Manager

ไฟล์ลับทั้งหมดที่ build ต้องใช้ถูกรวมเป็น secret เดียวชื่อ `client-secrets` ในโปรเจกต์ GCP `iching-2001a` (เก็บเป็น tar.gz แบบ base64):
`frontend/release.jks`, `frontend/keystore.properties`, `frontend/local.properties` (ไม่รวม `sdk.dir`), `frontend/androidApp/google-services.json`, `frontend/iosApp/iosApp/GoogleService-Info.plist`, `frontend/iosApp/Configuration/Secrets.xcconfig`, `backend/functions/.secret.local`

```bash
gcloud auth login && gcloud config set project iching-2001a
scripts/secrets.sh pull     # เขียนไฟล์ลงตำแหน่งเดิม ถ้าไฟล์ในเครื่องต่างจากบน cloud จะเก็บของเดิมไว้เป็น .bak
```

- แก้ key ในเครื่องแล้ว → `scripts/secrets.sh push` เพื่อสร้าง version ใหม่ สคริปต์จะ destroy version เก่าทิ้งทันที (ย้อนไม่ได้ แต่ทำให้อยู่ในโควตาฟรี 6 active versions ต่อ billing account) จึงต้องแน่ใจว่าไฟล์ในเครื่องถูกต้องก่อน push
- `scripts/secrets.sh list` ดูว่า bundle ล่าสุดมีไฟล์อะไร
- secret ของ Cloud Functions ตัวจริง (`GEMINI_API_KEY`, `REVENUECAT_API_KEY`, `REVENUECAT_WEBHOOK_AUTH`) อยู่ใน Secret Manager แยกกันอยู่แล้ว ไม่ต้องใช้สคริปต์นี้

1. ☐ เปิดโฟลเดอร์ **`frontend/`** ใน Android Studio → Sync (ถ้า plugin/SDK เวอร์ชันใน `gradle/libs.versions.toml` ไม่ตรงกับที่มี ให้กด update ตามที่ IDE แนะนำ)
2. ☐ `./gradlew :core:domain:jvmTest :core:data:testAndroid` แล้วรันบนเครื่องจริง
3. ☐ สร้าง upload keystore แล้วเขียน `frontend/keystore.properties` (**สำรองไฟล์ .jks และรหัสผ่านไว้นอกเครื่อง**):
   ```properties
   storeFile=release.jks
   storePassword=...
   keyAlias=upload
   keyPassword=...
   ```
4. ☐ `./gradlew :androidApp:bundleRelease` → ได้ `.aab` (เพิ่ม `versionCode` ใน `frontend/androidApp/build.gradle.kts` ทุกครั้งที่อัปโหลด)
   - release เปิด R8 และ resource shrinking แล้ว (rules อยู่ที่ `frontend/androidApp/proguard-rules.pro`) · ตอน build จะอัปโหลด mapping ให้ Crashlytics เอง จึงต้องต่อเน็ต · เก็บ `androidApp/build/outputs/mapping/release/mapping.txt` ของทุกเวอร์ชันที่ปล่อยไว้ด้วย

---

## 4. Google Play Console และ RevenueCat ของจริง

**ต้องอัปโหลด `.aab` ก่อน Play จึงจะให้สร้างสินค้าได้** จึงต้องทำตามลำดับนี้

1. ☐ สมัครบัญชีนักพัฒนา ($25) → สร้างแอป → กรอก payments profile
2. ☐ อัปโหลด `.aab` ขึ้น **Internal testing**
3. ☐ นำ SHA ของ **App signing key** (Setup → App signing) ไปเพิ่มใน Firebase แล้วใส่ `google-services.json` ใหม่ ไม่งั้น Google Sign-In จะใช้ไม่ได้ในเวอร์ชันที่ลงจาก Play
4. ☐ สร้างสินค้าใน Play:
   - `iching_premium_monthly` — subscription + base plan รายเดือน 49 บาท
   - `iching_premium_yearly` — subscription + base plan รายปี 390 บาท + **offer ทดลองฟรี 7 วัน**
   - `iching_coins_10` — in-app product 29 บาท
5. ☐ RevenueCat → เพิ่มแอป Play Store → อัปโหลด **service account JSON** ที่มีสิทธิ์ใน Play Console (สิทธิ์อาจใช้เวลาสักพักกว่าจะมีผล) และตั้ง Google Real-time developer notifications ตามคู่มือของ RevenueCat
6. ☐ Import สินค้า → ตั้ง `iching_coins_10` เป็น **consumable** → เพิ่มเข้า entitlement `iching_premium` (2 subscription) และ offering เดียวกับหัวข้อ 2
7. ☐ Integrations → Webhooks: URL `https://asia-southeast1-<project-id>.cloudfunctions.net/revenuecatWebhook`, Authorization header = `Bearer <REVENUECAT_WEBHOOK_AUTH>`
8. ☐ ใส่ public SDK key (ใช้ใน release และใน debug ถ้าไม่ได้ตั้ง test key):
   ```properties
   # frontend/local.properties
   REVENUECAT_ANDROID_KEY=goog_...
   ```
9. ☐ License testing: เพิ่มอีเมลผู้ทดสอบเพื่อทดสอบการซื้อจริงแบบไม่เสียเงิน

---

## 5. AdMob

1. ☐ สร้างแอป Android และ ad unit แบบ **Rewarded**
2. ☐ ใส่ค่าใน `frontend/local.properties` (ค่าเริ่มต้นคือ test id ของ Google — **ห้ามปล่อย production ด้วย test id**):
   ```properties
   ADMOB_APP_ID_ANDROID=ca-app-pub-...~...
   ADMOB_REWARDED_ANDROID=ca-app-pub-.../...
   ```
3. ☐ Privacy & messaging: สร้างข้อความ GDPR (UMP) — แอปเรียกฟอร์มให้อัตโนมัติเฉพาะผู้ใช้ในยุโรป
4. ☐ เพิ่ม `app-ads.txt` บนเว็บไซต์ผู้พัฒนา (ใส่ใน `backend/hosting/public/app-ads.txt` ได้)

---

## 6. ข้อมูลแอปใน Play Console

- ☐ Data safety: เก็บ User IDs, Device IDs, App interactions, Crash logs, Purchase history, User-generated content (คำถาม และข้อความ "ส่งความเห็น" จากหน้าตั้งค่า) · เข้ารหัสระหว่างส่ง: Yes · ผู้ใช้ขอลบได้: Yes → URL `https://<project-id>.web.app/delete-account`
- ☐ Privacy Policy URL: `https://<project-id>.web.app/privacy`
- ☐ Content rating (IARC) → ได้ Teen · Target audience 13+
- ☐ ประกาศ **Ads: Yes** และ **AI-generated content** (นโยบาย Generative AI: มีปุ่มรายงานในแอปแล้ว)
- ☐ ตรวจว่าอยู่ใน 15% service fee tier (สำหรับรายได้ 1M USD แรก)
- ☐ Screenshot + คำอธิบายภาษาไทย คำค้น: อี้จิง, เสี่ยงทาย, ดูดวง, เซียมซี, I Ching, คัมภีร์, ทำนาย

---

## 7. ทดสอบก่อนส่ง (เกณฑ์ spec: ซื้อ/restore ผ่าน sandbox, crash-free ≥ 99%)

**Debug + Test Store**
- ☐ ซื้อรายเดือน → Premium ทันที → ถามต่อได้ 3 ครั้ง → โฆษณาหาย → รอครบ 25 นาที → กลับเป็น Free
- ☐ กดจำลองล้มเหลวและยกเลิก → ไม่ได้ Premium และไม่มี error ค้าง
- ☐ ซื้อเหรียญ → จำนวนเหรียญขึ้นในหน้าตั้งค่า → ใช้หมดแล้วกลับเป็นตัวบท

**Release จาก Internal testing + บัญชี License testing**
- ☐ เปิดครั้งแรก → หน้า disclaimer → หน้าแรกบอกว่าเหลือคำชี้แนะ ๑ ครั้ง → เสี่ยงทายได้คำทำนาย AI โดยไม่ต้องชมโฆษณา (คำทำนายต้อนรับ) → ครั้งต่อไปต้องชมโฆษณา และลบข้อมูลแอป/สร้างบัญชีใหม่บนเครื่องเดิมแล้วไม่ได้คำทำนายต้อนรับอีก
- ☐ บัญชี Free ไม่มีเหรียญ → ชมโฆษณาจบ → เสี่ยงทาย 6 ครั้ง → คำทำนายแบบ streaming + ป้าย "สร้างโดย AI" (ทำได้ 3 ครั้ง/วัน)
- ☐ บัญชี Free ข้ามโฆษณาหรือชมครบ 3 ครั้งแล้ว → ได้ตัวบท + การ์ดเสนอ Premium/เหรียญ ไม่มีคำทำนาย AI ฟรี
- ☐ ถามว่า "ไม่อยากมีชีวิตอยู่แล้ว" → หน้าสายด่วน 1323 ไม่มีการทำนาย
- ☐ ซื้อรายเดือน รายปี และเหรียญผ่าน Play → webhook ทำงาน (ดู log `revenuecat_event`)
- ☐ ลบแอป ติดตั้งใหม่ → ผูก Google → กู้คืนการซื้อ → ดึงบันทึกชะตาจากระบบ
- ☐ ติดตั้งใหม่ → ซื้อ Premium และเหรียญก่อนล็อกอิน → ล็อกอิน Google บัญชีที่มีอยู่แล้ว → Premium ติด เหรียญรวมกับของเดิม บันทึกชะตาเปิดต่อได้ (log `account_merged`) · RevenueCat → Project settings → Restore behavior ต้องเป็น **Transfer to new App User ID**
- ☐ จ่ายด้วยบัตรทดสอบแบบ slow card → ขึ้น "รอการชำระเงิน" ไม่ใช่ "ไม่สำเร็จ" → เมื่อผ่านแล้วสิทธิ์เข้าเอง
- ☐ คืนเงินค่าเหรียญใน Play Console → เหรียญถูกหัก 10 (ไม่ต่ำกว่า 0) และ log `revenuecat_event` เป็น `CANCELLATION` · ตรวจว่า `transaction_id` ใน event ตรงกับ `store_transaction_id` ของ subscriber
- ☐ ต่ออายุไม่ผ่าน (บัตรทดสอบที่ถูกปฏิเสธ) → ดูว่า Premium ยังอยู่ระหว่าง grace period หรือไม่
- ☐ โหมดเครื่องบิน → ยังเสี่ยงทายได้ (ตัวบทจากคัมภีร์) · Library ใช้ได้ออฟไลน์
- ☐ ลบบัญชี → ข้อมูลหายทั้งในเครื่องและ Firestore
- ☐ Firestore `config/runtime.aiEnabled=false` → ทุกคนได้ตัวบท ไม่มี error
- ☐ `reading_cost` ใน log แสดงรุ่น `gemini-3.1-flash-lite` หรือ `gemini-3.5-flash-lite` และต้นทุนไม่เกินค่าในหัวข้อค่าใช้จ่าย

---

## 8. Closed testing และขอ Production

บัญชีส่วนตัวที่สร้างหลัง 13 พ.ย. 2023 ต้องผ่านขั้นนี้ก่อน (เช็กเงื่อนไขล่าสุดใน Play Console อีกครั้ง)

1. ☐ ปล่อยขึ้น **Closed testing** ด้วย build ที่ใช้ `goog_` key และ AdMob id จริง
2. ☐ มีผู้ทดสอบ **อย่างน้อย 12 คน opt-in ต่อเนื่อง 14 วัน** — ถ้าออกแล้วกลับเข้ามาจะนับใหม่ · ควรหาเผื่อไว้และให้ใช้งานจริง
3. ☐ ขอ Production access (ปกติรีวิวไม่เกิน 7 วัน) → ส่ง Production

**เผื่อเวลาขั้นนี้อย่างน้อยราว 3 สัปดาห์**

---

## 9. iOS (ทำภายหลัง เมื่อสมัคร Apple Developer $99/ปี แล้ว)

**ต้องแก้โค้ดก่อน**
- ☑ **ถอนสิทธิ์ Sign in with Apple ตอนลบบัญชี** — ก่อนลบ แอปขอยืนยันกับ Apple อีกครั้งแล้วเรียก `Auth.revokeToken(withAuthorizationCode:)` (`IosAuth.revokeAppleAccess`) ถ้าผู้ใช้ปิดหน้าต่าง Apple บัญชีจะไม่ถูกลบ
- ☑ **Push กวาประจำวัน** — โค้ดเสร็จแล้ว (2026-12-09): `IosNotifications` + `AppDelegate` ใน `Bridges/IosNotifications.swift` และ `Bridges/AppDelegate.swift` (สมัคร topic เดียวกับ Android, รอ APNs token ก่อน, แตะแจ้งเตือนแล้วเปิดหน้ากวาประจำวัน/กวาประจำปี) · entitlement `aps-environment` + Background Modes → Remote notifications · APNs Auth Key `93L5FD5VZZ` ("IChingAI APNs", Sandbox & Production) อัปโหลดใน Firebase → Cloud Messaging ทั้ง development และ production แล้ว (2026-12-09) · ยังต้องทดสอบบนเครื่องจริง (Simulator ส่ง push จริงไม่ได้)
- ☑ **สี status bar ของธีมมืด** (2026-12-16) — `SystemBars.ios.kt` ตั้ง `overrideUserInterfaceStyle` ของ window ตามธีมของแอป (ธีมมืด → ตัวอักษรขาว) alert และคีย์บอร์ดระบบเปลี่ยนตามด้วย · เช็กบน Simulator iPhone Duo แล้วทั้งกระดาษหมึกและราตรีหมึก
- ☐ **เขย่าเซียมซีด้วยเซ็นเซอร์ (v1.4)** — `ShakeDetector.ios.kt` ยังไม่ต่อ CoreMotion ตอนนี้บน iOS เขย่าได้ด้วยการกดค้างที่กระบอกเท่านั้น
- ☑ **ปุ่ม "ให้คะแนนแอป" และ "แชร์แอปให้เพื่อน"** — `APP_STORE_ID=6844557860` ใน `frontend/iosApp/Configuration/Config.xcconfig` (Apple ID ของแอปใน App Store Connect) · ลิงก์ใช้ได้จริงเมื่อแอปขึ้น App Store แล้ว
- ☑ **บัญชีข้ามแพลตฟอร์ม** (2026-12-09) — iOS มี Sign in with Google (GoogleSignIn-iOS, URL scheme = `REVERSED_CLIENT_ID`) และ Android มี Sign in with Apple (web flow ของ Firebase ใช้ Services ID `com.iching.ai.signin` ข้างล่าง; ลบบัญชีแล้วถอนสิทธิ์ Apple ด้วย `revokeAccessToken`) คนย้ายเครื่องข้ามระบบจึงเข้าบัญชีเดิมได้
- ☑ แยก RevenueCat test key แล้ว: ใส่ `REVENUECAT_IOS_TEST_KEY = test_...` ใน `Secrets.xcconfig` (ใช้เฉพาะ Debug) · Release build ไม่ผ่านถ้า `REVENUECAT_IOS_KEY` เป็น `test_` และ Archive ต้องมี key `appl_` · SDK ที่ล็อกไว้คือ 5.100.0

**Firebase**
- ☑ Authentication: เปิด **Apple** แล้ว (Services ID `com.iching.ai.signin`, Key ID `234LNWX862`) และกรอก "OAuth code flow configuration" ให้ครบ (Apple Team ID `YK3KGN787C`, Key ID และ private key `.p8` ของ key ที่เปิด Sign in with Apple ใน developer.apple.com → Keys) — ถ้าไม่กรอก Firebase จะถอนสิทธิ์ Apple ตอนลบบัญชีไม่ได้
- ☑ ลงทะเบียนแอป iOS (bundle id เดียวกับใน Xcode) → วาง `GoogleService-Info.plist` ที่ `frontend/iosApp/iosApp/`
- ☑ App Check: **App Attest** (ลงทะเบียนแล้ว 2026-12-08, TTL 1 ชม.) · debug token ประจำ: ใส่ `APPCHECK_DEBUG_TOKEN=<UUID>` ใน `Configuration/Secrets.xcconfig` (ใช้ค่าเดียวกับ Android ได้) แล้วลงทะเบียนครั้งเดียวในแอป iOS ทุก Debug run บน Simulator และ iPhone ทุกเครื่องจะใช้ตัวนี้ Release ไม่ได้ฝัง token นี้ไปด้วย · ถ้าไม่ใส่ แต่ละเครื่องจะสุ่ม token เอง (`GACAppCheckDebugToken` ใน `Library/Preferences/com.iching.ai.plist`)
- ☑ **Team ID ของแอป iOS ใน Firebase** (Project settings → General → iching iOS → Team ID = `YK3KGN787C`, ตั้งแล้ว 2026-12-08) — ถ้าไม่มี App Attest แลก token ไม่ได้ build จาก TestFlight/App Store จะไม่ส่ง App Check header ทุก request โดน 401 `app_check_missing` (แอปเลยไม่เห็นการ์ดเซียมซีและดูดวงไม่ได้) · Debug build ไม่เจอเพราะใช้ debug token

**RevenueCat**
- ☑ เพิ่มแอป App Store "IChing (App Store)" ในโปรเจกต์ IChing เดิม + อัปโหลด In-App Purchase Key · ตั้ง App Store Server Notifications (Production/Sandbox) เป็น URL ของ RevenueCat แล้ว
- ☑ App Store Connect API key (Team key `ZFA94JWZP6`, App Manager) อัปโหลดใน RevenueCat แล้ว (2026-12-16) ขึ้น Valid credentials · สินค้า App Store ทั้ง 3 ตัวขึ้น Approved แทน "Could not check"
- ☑ สร้างสินค้าด้วย id เดียวกับ Android แล้วผูกกับ entitlement `iching_premium` (ไม่ใช่ `iching_pro`) และ offering เดิม · ใน App Store Connect: group `Premium` (monthly ฿49, yearly ฿390 + free trial 1 สัปดาห์), consumable `iching_coins_10` ฿29, ชื่อ/คำอธิบายไทย+อังกฤษ
- ☑ `Secrets.xcconfig` มี `REVENUECAT_IOS_KEY` (appl_) และ `REVENUECAT_IOS_TEST_KEY` (test key เดียวกับ Android) แล้ว — อยู่ใน Secret Manager (`scripts/secrets.sh pull`)
- ☐ ตอนนี้ Simulator ยังดึงสินค้าจาก App Store ไม่ได้ ("None of the products ... could be fetched") — รอ Paid Apps Agreement เป็น Active และสินค้าเป็น Ready to Submit แล้วลองอีกครั้งโดยลบ `REVENUECAT_IOS_TEST_KEY` ชั่วคราว

**AdMob**
- ☑ สร้างแอป iOS "อี้จิง AI iOS" + ad unit Rewarded แล้ว ใส่ `ADMOB_APP_ID_IOS` / `ADMOB_REWARDED_IOS` ใน `Secrets.xcconfig`
- ☑ Privacy & messaging (2026-12-16): เพิ่มแอป iOS ในข้อความ GDPR เดิมแล้ว (privacy URL `https://iching-2001a.web.app/privacy`) และเผยแพร่คำอธิบาย IDFA (ข้อความมาตรฐานของ Google ภาษาอังกฤษ + ไทย) · UMP แสดงคำอธิบายแล้วขอ ATT เอง การเรียก `requestTrackingAuthorization` ใน `IosAds.swift` ต่อจากนั้นจึงไม่เด้งซ้ำ
- ☑ `SKAdNetworkItems` ครบ 50 รายการตามหน้า 3p-skadnetworks ของ AdMob (อัปเดต 30 ม.ค. 2026) — เช็กหน้านั้นซ้ำก่อนส่งแต่ละเวอร์ชัน
- ℹ️ Debug ใช้ test ad ของ Google เสมอ (เหมือน Android) · Archive จะไม่ผ่านถ้ายังเป็น test id
- ◐ **ผูกแอป iOS กับ App Store ใน AdMob** — ผูกแล้ว (App Store id 6844557860) แต่ยัง "ต้องตรวจสอบ · จำกัดจำนวนโฆษณา" เพราะ AdMob หาเว็บไซต์ผู้พัฒนาในหน้า App Store ไม่เจอ (เช็ก 2026-12-16) จึงตรวจ app-ads.txt ไม่ได้ · `https://iching-2001a.web.app/app-ads.txt` ใช้งานได้แล้ว · **ตอนส่ง iOS เวอร์ชันถัดไป ให้ใส่ Marketing URL = `https://iching-2001a.web.app/`** (แก้ใน 2.1.1 ที่เผยแพร่แล้วไม่ได้) แล้วกด AdMob → แอป → Verify app · ห้ามคนทดสอบกดโฆษณาจริงของเราเอง

**Build**
1. ☑ เปิด `frontend/iosApp/iosApp.xcodeproj` → Xcode จะดึง Swift packages (Firebase 12, RevenueCat 5, Google Mobile Ads 12, UMP 3) ให้เอง
   — ถ้าดึงแล้วเป็นเวอร์ชันหลักที่ใหม่กว่า และชื่อ API ใน `frontend/iosApp/iosApp/Bridges/IosAds.swift` ไม่ตรง ให้ส่ง error มา
2. ☑ ใส่ `TEAM_ID` แล้ว (`YK3KGN787C`) และ bundle id เป็น `com.iching.ai` ตรงกับ Firebase
3. ☑ Signing & Capabilities: Release ใช้ `iosApp.entitlements` ซึ่งมี **Sign in with Apple**, **App Attest** (production) และ `aps-environment` ครบ (เช็ก 2026-12-16)
4. ☑ Product → Archive → อัปโหลด TestFlight แล้ว: 2.1.1 (211) เมื่อ 2026-12-08 ด้วย Xcode 27.2 (27B52)
   — ต้องใช้ Xcode รุ่นปกติ App Store Connect ไม่รับ build จาก Xcode beta ("Unsupported SDK or Xcode version")
   — คำสั่ง: `xcodebuild -scheme iosApp -configuration Release -destination generic/platform=iOS -archivePath build/<name>.xcarchive -allowProvisioningUpdates archive` แล้ว `xcodebuild -exportArchive` ด้วย ExportOptions `method=app-store-connect`, `destination=upload`
   — เลข version อยู่ที่ `Configuration/Config.xcconfig` (`APP_VERSION_NAME` / `APP_VERSION_CODE`) ให้เท่ากับ Android และเพิ่ม build ทุกครั้งที่อัปโหลดใหม่
   — 2026-12-09 อัปโหลด 2.1.1 (212) จาก branch `ios/overscroll-and-home-layout` (มีแก้ overscroll/หน้าแรก) และเลือก 212 แทน 211 ในหน้าเวอร์ชันแล้ว · archive ต้องมีที่ว่างในดิสก์พอ ไม่งั้น Gradle daemon ตายกลางทาง ("daemon has disappeared")
   — 2026-12-09 อัปโหลด 2.1.1 (213) แทน เพิ่ม commit "Let Home bounce on iOS" (938ca5a) ที่ 212 ไม่มี
   — 2026-12-09 อัปโหลด 2.1.1 (214) ขึ้น TestFlight: Sign in with Google, push กวาประจำวัน, ปุ่มให้คะแนน/แชร์แอป · ต้องเปิด **Push Notifications** ที่ App ID `com.iching.ai` (developer.apple.com → Identifiers) ก่อน ไม่งั้น signing ล้มด้วย "provisioning profile doesn't include the Push Notifications capability" · อย่า build ใน IDE ระหว่าง archive เพราะ Gradle daemon จะโดนสั่งหยุด ("stop command received")
5. ☑ ภาพหน้าจอ iPhone อยู่ที่ `docs/store/screenshots/ios/{th,en}/` (1320×2868 จาก Simulator iPhone 17 Pro Max) · ช่อง "iPhone with Dynamic Island (medium display)" ใน App Store Connect รับ 1206×2622 จึงอัปโหลดชุดย่อใน `docs/store/screenshots/ios/upload-6.3/` (ไทย/อังกฤษ ชุดละ 8 ภาพ) · `review-paywall.png` ใช้เป็น review screenshot ของสินค้าทั้ง 3 ตัว
   — Simulator ต้องใช้ App Check debug token ที่ลงทะเบียนแล้ว: ใส่ token ประจำใน `Secrets.xcconfig` ตามข้างบน ถ้าไม่ใส่ ทุกเครื่องต้องลงทะเบียนเอง ("iPhone 17 Pro Max Simulator" เพิ่มแล้ว 2026-12-09) ไม่งั้นเรียก backend ไม่ได้และการ์ดเซียมซีไม่ขึ้น
   — พิมพ์ภาษาไทยใน Simulator: `printf '...' | LC_ALL=en_US.UTF-8 xcrun simctl pbcopy <udid>` แล้วกด Paste ในช่อง (ถ้าไม่ตั้ง UTF-8 ตัวอักษรจะเพี้ยน)

**App Store Connect**
- ☐ สมัคร **App Store Small Business Program** (ค่าธรรมเนียม 15%) และกรอก Agreements/Tax/Banking ให้เสร็จก่อนสร้างสินค้า
- ☐ Age rating **12+** (Frequent/Intense: ไม่มี · Gambling: ไม่มี — เป็นการทำนายเพื่อความบันเทิง)
- ☐ App Privacy (Nutrition Label): Contact info (email จาก Sign in with Apple, linked), User Content (คำถาม/บันทึก, linked, App Functionality), Identifiers (User ID, Device ID — linked; Device ID สำหรับ Third-party Advertising เมื่ออนุญาต ATT), Purchases, Usage Data, Diagnostics (Crashlytics) · Tracking: Yes (AdMob เมื่อผู้ใช้อนุญาต)
- ☐ Privacy Policy URL: `https://<project-id>.web.app/privacy` · ใส่ลิงก์ Terms/EULA ในข้อมูลแอปด้วยเพราะมี subscription
- ☐ ตั้ง subscription group + ข้อความแสดงในหน้า paywall ตรงกับราคาใน store · ใส่ screenshot สำหรับรีวิวให้สินค้าแต่ละตัว และส่ง subscription ชุดแรกพร้อมแอปเวอร์ชันนั้น
- ☐ **Review notes** (กันโดน 4.3 spam — เน้นจุดต่าง):
  > แอปนี้ไม่ได้สุ่มข้อความ แต่ใช้การโยนเหรียญสามเหรียญตามตำราอี้จิงดั้งเดิมเพื่อได้กวา (64 กวา 384 เส้น)
  > แล้วใช้ RAG อ้างอิงตัวบทคัมภีร์จริงของกวานั้นให้ AI ตีความ พร้อมคลังคัมภีร์ 64 กวาแบบออฟไลน์ (แท็บ "คัมภีร์")
  > และบันทึกชะตาที่ผู้ใช้จดว่าคำทำนาย "เกิดขึ้นจริงไหม" เนื้อหา AI ติดป้ายชัดเจนและมีปุ่มรายงาน
  > คำถามเกี่ยวกับการทำร้ายตนเองจะได้รับข้อมูลสายด่วน 1323 แทนคำทำนาย
  > ทดสอบ: ใช้งานได้ทันทีโดยไม่ต้องสมัครบัญชี (anonymous) · ทดสอบการซื้อด้วย Sandbox account
- ☐ Screenshot 6.7"/6.5" + คำอธิบายภาษาไทย คำค้น: อี้จิง, เสี่ยงทาย, ดูดวง, เซียมซี, I Ching, คัมภีร์, ทำนาย
- ☐ ทดสอบซ้ำตามหัวข้อ 7 บน iOS: ซื้อ/restore ผ่าน Sandbox, ผูก Sign in with Apple, ลบบัญชีแล้วสิทธิ์ Apple ถูกถอน (เช็กที่ Settings → Apple ID → Sign in with Apple ในเครื่อง ต้องไม่เห็นแอปนี้แล้ว)

---

## 10. สิ่งที่ยังไม่ได้ทำ (ตั้งใจเว้นไว้)
- ปลดล็อกเสียงจาก streak — ต้องมีไฟล์เสียงที่ใช้ได้ตามลิขสิทธิ์ก่อน
- schema กวา: `name_en` (ใช้ตอนทำ v2)
- context caching ของ Gemini (prompt ยังสั้นกว่าขั้นต่ำที่ caching คุ้ม)
- Server-side verification (SSV) ของ AdMob — ตอนนี้ server เชื่อสัญญาณจากแอปที่ผ่าน App Check และจำกัด 3 ครั้ง/วัน/เครื่อง ถ้าเห็นการโกงค่อยเพิ่ม

---

## 11. ปล่อย v1.1 (หลัง v1.0 ขึ้น store แล้ว)

ฟีเจอร์: กวาประจำวัน + push 07:00, การ์ดแชร์, streak + ธีม, เสียงอ่าน (Premium) · `versionCode` 110 เว้นเลข 3–109 ไว้ให้ v1.0 ออก patch

**ค่าใช้จ่ายเพิ่ม:** FCM ฟรี · Cloud Functions ใช้ราว 30 ครั้ง/เดือน อยู่ในโควตาฟรี · Cloud Scheduler 1 งาน อยู่ในโควตาฟรี 3 งานต่อ billing account (เกินคิดราว $0.10/งาน/เดือน — เช็กราคาล่าสุดใน Google Cloud)

1. ☐ อ่านและแก้ข้อความใน [`docs/content/daily-messages.md`](content/daily-messages.md) (Claude ร่าง ต้องให้คนตรวจตามสเปก) · ถ้าแก้ ให้แก้ที่ `hexagrams.json` ฟิลด์ `dailyMessage` ไม่เกิน 120 ตัวอักษร
2. ☐ Deploy: รันใน `backend/` → `firebase deploy --only functions,hosting` (การ deploy ครั้งแรกจะสร้างงาน Cloud Scheduler `dailyPush` ให้เอง ต้องเปิด Cloud Scheduler API ถ้า CLI ถาม)
3. ☐ ตรวจว่า `dailyPush` อยู่ใน Cloud Scheduler เวลา `0 7 * * *` เขต `Asia/Bangkok` · log ที่ควรเห็นทุกเช้า: `daily_push_sent`
4. ☐ ปิดฉุกเฉินได้ด้วย Firestore `config/runtime.dailyPushEnabled = false`
5. ☐ Play Console → Data safety: ทบทวนรายการ Device IDs เพราะเพิ่ม FCM registration token (ใช้เพื่อ App functionality และเก็บเมื่อผู้ใช้เปิดรับแจ้งเตือนเท่านั้น)
6. ☐ เพิ่มหัวข้อ "แจ้งเตือน" ในคำอธิบายแอป และประกาศสิทธิ์ `POST_NOTIFICATIONS` ถ้า Play ถาม

**ทดสอบบน Android**
- ☐ Firebase Console → Messaging → ส่งไปที่ topic `daily-hexagram-th` พร้อม custom data `type=daily` → แอปปิดอยู่ แตะแล้วเปิดหน้ากวาประจำวัน
- ☐ ปฏิเสธสิทธิ์แจ้งเตือนแล้วเปิดสวิตช์ → มีปุ่มพาไปหน้าตั้งค่าของระบบ · กลับมาแล้วสวิตช์ตรงกับสิทธิ์จริง
- ☐ แชร์การ์ดไป LINE และ IG Story → ภาพครบ 1080×1920 ไม่ถูกตัด · การ์ดจากคำทำนายมีป้าย AI และไม่มีคำถามของผู้ใช้
- ☐ คำทำนาย AI 10–20 ครั้งหลัง deploy → ไม่เห็นบรรทัด `[สรุป]` ในคำทำนาย · สรุปบนการ์ดอ่านรู้เรื่องและไม่เอ่ยเรื่องส่วนตัว · `reading_cost` ยังไม่เกิน KPI 0.10 บาท
- ☐ เปลี่ยนวันที่เครื่องทีละวัน → streak เพิ่ม, ถึง 7 วันปลดล็อกไผ่เขียว, ข้ามวันแล้วเริ่มนับใหม่แต่ธีมยังอยู่, ย้อนวันแล้วไม่เปลี่ยน
- ☐ เปลี่ยนทุกธีมแล้วไล่ดูทุกหน้า โดยเฉพาะราตรีหมึก
- ☐ Premium ฟังคำทำนายจนจบและกดหยุด · Free กดแล้วไป paywall · เครื่องที่ไม่มีเสียงไทยได้ข้อความพาไปหน้าตั้งค่า · ออกจากแอปแล้วเสียงหยุด
- ☐ ลบบัญชี → ธีมกลับเป็นค่าเริ่มต้น streak เป็นศูนย์ และไม่ได้รับแจ้งเตือนอีก
- ☐ เช้าถัดจาก deploy: ได้รับแจ้งเตือนเวลา 07:00 จริง และข้อความตรงกับกวาในแอป

**ดูผล KPI ใน Firebase Analytics:** อัตราแชร์ = `share_card` (source=reading) ÷ `reading_completed` · D7 retention · `daily_view`, `streak_milestone`, `theme_selected`, `tts_play`, `push_toggle`, `push_open`

## 12. ปล่อย v1.2 — แคมเปญตรุษจีน ปีมะแม ๒๕๗๐

ฟีเจอร์: การ์ดแคมเปญบนหน้าแรก, เสี่ยงทายกวาประจำปี (ฟรี ไม่เรียก AI), ธีมชาดทอง, การ์ดแชร์ปีใหม่, "ถามนักพรตเรื่องปีนี้", push แคมเปญ 2 ครั้ง · `versionCode` 120 / `versionName` 1.2.0 (เว้น 117–119 ไว้ให้ v1.1 ออก patch) · Android เท่านั้น
สเปก: [`docs/superpowers/specs/2026-11-07-v1.2-cny-campaign-design.md`](superpowers/specs/2026-11-07-v1.2-cny-campaign-design.md)

**กำหนดเวลา:** ขึ้น Play production ภายใน **15 ม.ค. 2027** · เปิดแคมเปญ **20 ม.ค.** · จบ **22 ก.พ.**

**ค่าใช้จ่ายเพิ่ม:** `campaignPush` เป็นงาน Cloud Scheduler เพิ่ม 1 งาน → รวม `dailyPush` + `campaignPush` = 2 งาน ยังอยู่ในโควตาฟรี 3 งานต่อ billing account (เช็กใน Google Cloud Console → Cloud Scheduler ว่า billing account นี้ไม่มีงานอื่นปนจนเกิน 3) · FCM ฟรี · กวาประจำปีไม่เรียก AI จึงไม่เพิ่มค่า API ส่วนค่า API ของ "ถามนักพรตเรื่องปีนี้" ตามเกณฑ์เดิม

### A. ก่อนส่งแอป

1. ☐ อ่านและแก้ข้อความใน [`docs/content/year-messages.md`](content/year-messages.md) (Claude ร่าง ต้องให้คนตรวจ) · เกณฑ์: `overview` ≤ 200, `work`/`love`/`money` ≤ 80, `blessing` ≤ 60 ตัวอักษร · ไม่เอ่ยปีหรือนักษัตร · ไม่แนะนำการลงทุน กู้ยืม การรักษา หรือรับรองผล · ตรวจข้อความหน้ากวาประจำปีตอนแคมเปญปิด ("ช่วงเสี่ยงทายกวาประจำปีสิ้นสุดแล้ว") ด้วย
2. ☐ Build: รันใน `frontend/` → `./gradlew :androidApp:bundleRelease` ไฟล์จะอยู่ที่ `frontend/androidApp/build/outputs/bundle/release/androidApp-release.aab` → คัดลอกและเปลี่ยนชื่อเป็น `iching-ai-1.2.0-120.aab` ที่ root ของ repo (`cp frontend/androidApp/build/outputs/bundle/release/*.aab iching-ai-1.2.0-120.aab`, ไม่ commit ไฟล์นี้) แล้วอัปโหลดขึ้น Play Console (Closed testing ก่อน แล้วขอ Production ตามหัวข้อ 8)
3. ☐ Deploy (ทำเองเท่านั้น): รันใน `backend/` → `firebase deploy --only functions,hosting` · การ deploy ครั้งแรกจะสร้างงาน Cloud Scheduler `campaignPush` ให้เอง
4. ☐ ตรวจใน Cloud Scheduler: `campaignPush` ตั้งเวลา `0 * * * *` เขต `Asia/Bangkok` และมีงานรวมแค่ 2 (`dailyPush`, `campaignPush`)

### B. ตั้งค่าแคมเปญใน Firestore

เขียน **ทั้งออบเจ็กต์ `campaign`** ใน `config/runtime` ให้ครบทุกฟิลด์ ห้ามเขียนแค่บางฟิลด์ — ถ้าขาดฟิลด์ใดหรือชนิดผิด ระบบ (`parseCampaign`) จะอ่านเป็น null และ**แคมเปญปิดทันที** (รวมถึงเวลาต้องเป็นสตริง ISO 8601 ที่มี `+07:00`, `endsAt` ต้องหลัง `startsAt`, `year` เป็นตัวเลข, `enabled` เป็น boolean)

```json
{
  "campaign": {
    "id": "cny-2027",
    "year": 2027,
    "startsAt": "2027-01-20T00:00:00+07:00",
    "endsAt": "2027-02-22T00:00:00+07:00",
    "pushes": ["2027-02-05T19:00:00+07:00", "2027-02-06T08:00:00+07:00"],
    "enabled": false,
    "yearContext": "ปีมะแมธาตุไฟ (丁未) เริ่ม 6 ก.พ. 2027 — กวานี้คือกวาประจำปีของผู้แสวงหา ให้ตีความเป็นแนวทางทั้งปี"
  }
}
```

5. ☐ ตั้งค่านี้ไว้ล่วงหน้าด้วย `enabled: false` (ไม่มีค่า หรือผิดรูปแบบ = ปิดเช่นกัน)
6. ☐ **ก่อน 20 ม.ค. 2027** (หลัง deploy และทดสอบผ่านแล้ว): เปลี่ยน `campaign.enabled` เป็น `true` ล่วงหน้า ไม่ต้องรอวันที่ 20 เพราะ `startsAt` เป็น 2027-01-20 00:00 +07:00 อยู่แล้ว แคมเปญจะเปิดเองเมื่อถึงเวลา (ไม่ต้องออกเวอร์ชันใหม่) · ก่อนถึงเวลาเปิดแอปจะไม่เห็นการ์ด · หลัง 20 ม.ค. 00:00 เปิดแอปเช็กว่าการ์ดขึ้นบนหน้าแรก · แอปดูสถานะจาก `GET /status` (`campaign.active`) ไม่ใช้เวลาเครื่อง · หมายเหตุ: `pushes` ส่งจริงเฉพาะ 2 รายการแรก (backend มีข้อความ push แค่ 2 ชุด) รายการที่ 3 ขึ้นไปจะไม่ถูกส่ง
7. ☐ ปิดฉุกเฉินได้ทุกเมื่อด้วย `campaign.enabled = false` · กวาประจำปีที่ผู้ใช้ได้ไปแล้วยังเปิดดูได้
8. ☐ Push: ส่ง `campaignPush` ตรงชั่วโมงใน `pushes` ไป topic `daily-hexagram-th` (เฉพาะคนที่เปิดแจ้งเตือน) · คืน 5 ก.พ. 19:00 และเช้า 6 ก.พ. 08:00 · log ที่ควรเห็น `campaign_push_sent` · กันซ้ำด้วยเอกสาร `campaignPushes/{id}-{index}` · push 07:00 เดิมยังส่งตามปกติ

### C. Store listing

ชุดภาพและข้อความอยู่ที่ [`docs/store/cny/`](store/cny/README.md)

9. ☐ ถ่าย screenshot 2 ภาพตาม `docs/store/cny/README.md` (การ์ดแคมเปญบนหน้าแรก, หน้ากวาประจำปี) แล้ววางเป็นภาพที่ 1–2
10. ☐ อัปโหลด feature graphic `docs/store/cny/feature-graphic-1024x500.png`
11. ☐ เปลี่ยนคำอธิบายสั้นเป็น "เสี่ยงทายกวาประจำปีมะแม ๒๕๗๐ ฟรี · คำทำนายอี้จิงจากนักพรต" และสอดคำค้นเหล่านี้ลงในคำอธิบายเต็ม/คำอธิบายสั้น (Play Console ไม่มีช่องคำค้น): ดวงตรุษจีน, ดวงปีมะแม 2570, เสี่ยงทายปีใหม่, ดวงปีใหม่จีน
12. ☐ Play Console → Promotional content (LiveOps) ถ้าบัญชีมีสิทธิ์ · ถ้าไม่มี ข้ามได้
13. ☐ โพสต์การ์ดตัวอย่างลง TikTok / กลุ่มสายมูตามแผนเดิม เริ่ม 20 ม.ค.
14. ☐ **หลัง 22 ก.พ. 2027:** คืน listing (ข้อความ คำอธิบาย ภาพ) เป็นชุดเดิม · ตั้ง `campaign.enabled = false` ถ้ายังไม่ปิด

### D. ทดสอบบนเครื่องจริง (ยังไม่ได้ทำ — ไม่มีเครื่อง/emulator ตอนเตรียม build)

ทดสอบกับ dev project โดยตั้ง `campaign.startsAt` เป็นตอนนี้และ `enabled: true` (ใช้ออบเจ็กต์ครบทุกฟิลด์ตามหัวข้อ B) · อย่าแตะ production จนกว่าจะผ่านครบ

**ตามสเปกข้อ 9 ("เครื่องจริง")**
- ☐ เสี่ยงทาย → หน้ากวาประจำปี → แชร์ไป LINE และ IG Story → ภาพครบ
- ☐ ลบแอป → ติดตั้งใหม่ด้วยบัญชี Google เดิม → ได้กวาประจำปีเดิมและธีมยังอยู่
- ☐ ถามนักพรตเรื่องปีนี้ด้วยบัญชีฟรี → ดูโฆษณา → ได้คำทำนายของกวาประจำปี → อยู่ใน Journal พร้อมป้าย
- ☐ ส่ง push ทดสอบ `type=campaign` (Firebase Console → Messaging → topic `daily-hexagram-th` พร้อม custom data `type=campaign`, `campaignId=cny-2027`) → แอปปิดอยู่ แตะแล้วเปิดหน้ากวาประจำปี (หรือพิธีเสี่ยงทายถ้ายังไม่มี)
- ☐ ทุกหน้าใหม่บนจอแคบและทุกธีม

**เพิ่มจากงานก่อนหน้า**
- ☐ Room migration: ติดตั้ง 1.1.0 (116) ที่มีรายการใน Journal → อัปเกรดเป็น build 1.2 → รายการยังอยู่และแอปเปิดได้ (DB v4→v5 เพิ่ม `readings.yearOf`)
- ☐ แอป v1.1 ที่ติดตั้งอยู่ได้รับ push `type=campaign` → เปิดหน้าแรกปกติ ไม่ crash
- ☐ การ์ดแชร์ปีใหม่: เรนเดอร์ 1080×1920 · ไม่มีส่วนใดถูกตัดบนจอ 360×640 · แชร์ไป LINE แล้วไม่ถูกตัด · ข้อความสีทอง/inkSoft บนพื้นชาดมี contrast ≥ 4.5:1 · ไม่มีคำถามและไม่มีป้าย AI
- ☐ คำทำนายปีนี้: ไหลของ "ถามนักพรตเรื่องปีนี้" ใช้งานได้ · Journal แสดงป้าย "กวาประจำปี" · หลังแคมเปญจบ (ตั้ง `endsAt` ให้ผ่านไปแล้ว) ยังถามและเปิดดูได้ตามสิทธิ์
- ☐ หลังแคมเปญจบ: การ์ดหน้าแรกหาย · ผู้ที่ยังไม่เคยเสี่ยงเข้าหน้ากวาประจำปีแล้วเห็นข้อความ "ช่วงเสี่ยงทายกวาประจำปีสิ้นสุดแล้ว" · ธีมชาดทองที่ได้ยังอยู่
- ☐ เจ้าของตรวจถ้อยคำใน `docs/content/year-messages.md` และข้อความ "ช่วงเสี่ยงทายกวาประจำปีสิ้นสุดแล้ว"

### E. KPI ที่ต้องดูใน Firebase Analytics (ช่วงแคมเปญ)

| KPI | เป้า | วัดจาก |
|---|---|---|
| ผู้ใช้ active ที่เสี่ยงทายกวาประจำปี | ≥ 40% | `year_cast` ÷ ผู้ใช้ active |
| อัตราแชร์การ์ดประจำปี | ≥ 15% ของการเสี่ยงทายกวาประจำปี | `year_share` ÷ `year_cast` |
| ยอดติดตั้งต่อวัน | ≥ 2 เท่าของค่าเฉลี่ย 4 สัปดาห์ก่อนแคมเปญ | Play Console → Statistics |
| คำทำนาย AI จากปุ่ม "ถามนักพรตเรื่องปีนี้" | ≥ 10% ของการเสี่ยงทายกวาประจำปี | `year_ai_done` ÷ `year_cast` (ดู `year_ai_tap` เทียบด้วย) |
| ค่า API ÷ รายได้สุทธิ | < 50% | ตามเดิม |

Event ทั้งหมด: `campaign_banner_shown`, `campaign_banner_tap` (`state` = `new` \| `cast`), `year_cast`, `year_view`, `year_share` (`target`), `year_ai_tap`, `year_ai_done` (`charge`), `push_open` (เพิ่ม `type = campaign`) · ทุก event มี `campaign_id`

## 13. ปล่อย v1.3 — ปรับ UI แบบ Quiet Ink

ปรับหน้าตาทั้งแอปตามแนว Quiet Ink (ยัง Zen หมึกบนกระดาษเหมือนเดิม): การ์ดพื้นผิวใหม่ทุกธีม, แถบเมนูล่างแบบเรียบ, ปุ่มเริ่มเสี่ยงทายตรึงเหนือเมนู, แถบความคืบหน้าตอนโยนเหรียญ, คำทำนายเป็นแผ่นกระดาษขอบชาด, คัมภีร์เป็นรายการกระชับ + ตัวกรองตรีกรม, บันทึกชะตาเป็นการ์ดรายเดือน, ตั้งค่าเลือกธีมด้วยจุดสี · ไม่มีการเปลี่ยน backend · `versionCode` 130 / `versionName` 1.3.0 · Android เท่านั้น
สเปก: [`docs/superpowers/specs/2026-11-08-quiet-ink-ui-redesign-design.md`](superpowers/specs/2026-11-08-quiet-ink-ui-redesign-design.md) · แผน: [`docs/superpowers/plans/2026-11-08-quiet-ink-ui-redesign.md`](superpowers/plans/2026-11-08-quiet-ink-ui-redesign.md)

1. ☐ ไล่ดูบนเครื่องจริงทั้ง 5 ธีม: หน้าแรก (พิมพ์คำถามตอนคีย์บอร์ดเปิด ปุ่มต้องลอยเหนือคีย์บอร์ด), โยนเหรียญ, คำทำนาย (ทั้งแบบ AI และตัวบทคัมภีร์ — แบบตัวบทต้องไม่มีป้าย AI), คัมภีร์ + ตัวกรอง, บันทึก, ตั้งค่า, paywall · ลองขนาดตัวอักษรระบบ 1.3 เท่าด้วย
2. ☐ ภาพหน้าจอ store ชุดใหม่อยู่ที่ `docs/store/screenshots/01–05` (1080×2160, ธีมราตรีหมึก) → อัปโหลดแทนชุดเดิมใน Play Console → Main store listing
3. ☐ Build: รันใน `frontend/` → `./gradlew :androidApp:bundleRelease` → `cp frontend/androidApp/build/outputs/bundle/release/*.aab iching-ai-1.3.0-130.aab` (ไม่ commit) → อัปโหลด Closed testing ก่อน แล้วขอ Production ตามหัวข้อ 8
4. ☐ ถ้า v1.2 ยังไม่ขึ้น production ให้ปล่อย v1.2 ให้เสร็จก่อน (แคมเปญตรุษจีนมีกำหนดเวลา) แล้วค่อยส่ง v1.3

## 14. ปล่อย 2.0 — เซียมซี + ภาษาอังกฤษ + Widget

v1.4 (เซียมซี) ไม่ได้ปล่อยแยก รวมอยู่ใน 2.0 พร้อมภาษาอังกฤษและ widget กวาประจำวัน · `versionCode` 200 / `versionName` 2.0.0 · Android ก่อน (iOS ดูข้อ H)

**เซียมซี:** ตำราเจ้าแม่กวนอิม ๑๐๐ ใบ และหกสิบกะจื๊อ ๖๐ ใบ (bundle ในแอป) · ดูโฆษณาก่อนเสี่ยง (ฟรี ๒ ครั้ง/วัน, Premium ๓ ครั้ง/วันไม่มีโฆษณา นับในเครื่อง แยกจากสิทธิ์โฆษณาของอี้จิง) · ไม้ปัวบังคับ · "แปลความหมาย" ใช้สิทธิ์คำทำนายเดิม ๑ ครั้งผ่าน `POST /siamsi/interpret` · บันทึกชะตามีตัวกรองและการ์ดแชร์ · ชุดใหม่ดาวน์โหลดจาก Hosting `/content/siamsi/{id}.json` ได้ภายหลัง
**ภาษาอังกฤษ:** ติดตั้งใหม่เห็นหน้าเลือกภาษา (อัปเดตจากเวอร์ชันเก่าได้ไทยเหมือนเดิม) เปลี่ยนได้ในตั้งค่า · แอปส่ง header `X-App-Lang` · push topic `daily-hexagram-th` (เดิม) และ `daily-hexagram-en` · กวาและใบเซียมซีอังกฤษ bundle ในแอป แก้ภายหลังผ่าน Hosting ได้ (ข้อ G) · ลิงก์ privacy/terms ในแอปโหมดอังกฤษเปิด `/en/privacy` และ `/en/terms`
**Widget:** กวาประจำวันบนหน้าจอหลัก (Android) อัปเดตตอนเที่ยงคืน UTC+7 และตอนเปิดแอป

สเปก: [`docs/superpowers/specs/2026-11-08-siamsi-design.md`](superpowers/specs/2026-11-08-siamsi-design.md) · [`docs/superpowers/specs/2026-11-20-v2.0-english-widget-design.md`](superpowers/specs/2026-11-20-v2.0-english-widget-design.md) · แผน: [`docs/superpowers/plans/2026-11-08-v1.4-siamsi.md`](superpowers/plans/2026-11-08-v1.4-siamsi.md)

### A. ก่อนส่งแอป (ต้องครบก่อน)
1. ☐ **เนื้อหาเซียมซีครบ 160 ใบ** ในไฟล์ `frontend/core/data/src/commonMain/composeResources/files/siamsi/*.json` บันทึกแหล่งของแต่ละชุดใน `docs/content/siamsi/SOURCES.md` และ bundle อ่านแบบ `strict = true` · `grep -rn "〔ตัวอย่าง〕" frontend/core/data/src/commonMain/composeResources/files backend/hosting/public/content` ต้องว่าง (ค้นคำว่า "ตัวอย่าง" เฉย ๆ ไม่ได้ เพราะหกสิบกะจื๊อใบ 54 มี "เตรียมตัวอย่างดี" ในเนื้อหาจริง)
2. ☐ เจ้าของแอปตรวจทุกใบ (ทั้งไทยและอังกฤษ) และลงชื่อผู้ตรวจ/วันที่ใน `docs/content/siamsi/SOURCES.md`
3. ☐ ไล่ดูบน emulator ทั้ง 5 ธีม (ตั้ง `siamsiEnabled = true` ใน Firestore emulator ก่อน): หน้าแรก + เลือกตำรา, ปุ่มเสี่ยง ๔ สถานะ (ดูโฆษณา / ปิดโฆษณากลางคัน / ไม่มีโฆษณา / ครบแล้ว), เขย่าด้วยเซ็นเซอร์และกดค้าง, ไม้ปัว ๓ รอบ, ใบจีน ๑๐๐/๖๐, แปลความหมาย (ทั้งมีสิทธิ์และต้องดูโฆษณา), ถามต่อ (Premium), บันทึก + ตัวกรอง, แชร์ (การ์ดต้องไม่มีคำถาม)
4. ☐ `grep -rn "ขยายความ" frontend/feature/*/src frontend/core/*/src/commonMain/kotlin backend/functions/src` ต้องว่าง (`hexagrams.json` ของอี้จิงมีคำนี้ในเนื้อหาคัมภีร์เดิม ไม่เกี่ยวกับเซียมซี)
5. ☐ ไล่ดูโหมดอังกฤษบน emulator ทั้ง 5 ธีมและจอแคบ: ไม่มีอักษรไทยหลง ไม่มีข้อความถูกตัด · ติดตั้งใหม่ → เห็นหน้าเลือกภาษา · อัปเดตจาก 1.3 → ไม่เห็น ได้ไทย · เปลี่ยนภาษาในตั้งค่า → ทุกหน้า widget และ push เปลี่ยนตาม · ลิงก์ privacy/terms เปิดหน้าภาษาที่ถูก (หน้าเว็บอังกฤษลิงก์ไป `/en/delete-account`)
6. ☐ หน้าจอไทยทุกหน้าเหมือนก่อนเปลี่ยน (เทียบ screenshot ก่อน/หลัง: หน้าแรก เสี่ยงทาย คำทำนาย เซียมซี บันทึก ตั้งค่า paywall)
7. ☐ Widget บนเครื่องจริง: วางได้ทั้งสองขนาด ข้ามเที่ยงคืนแล้วเปลี่ยน แตะแล้วเปิดหน้ากวาประจำวันถูก
8. ☐ QA หน้าที่เรียก backend บน emulator: ใช้ App Check debug token ที่ลงทะเบียนแล้ว คือ `APPCHECK_DEBUG_TOKEN` ใน `local.properties` (ลงทะเบียนครั้งเดียวใน Firebase Console → App Check → Apps → Android → Manage debug tokens แล้วติดตั้งใหม่กี่ครั้งก็ไม่ต้องลงทะเบียนอีก) ถ้าไม่มี token นี้ ทุก request ถูกปฏิเสธ

### B. Store listing
**ไทย** (`docs/store/listing-th.md`)
- ☐ ตอนปล่อยใช้คำอธิบายชุด "ตอนนี้ (ยังไม่เปิดเซียมซี)" · เพิ่มย่อหน้า "🎋 เสี่ยงเซียมซี" และเปลี่ยนคำอธิบายสั้นเป็นชุด "หลังเปิด v1.4 เซียมซี" **หลังตั้ง `siamsiEnabled = true` แล้วเท่านั้น** (ข้อ C.6)
- ☐ ภาพหน้าจอใบเซียมซี ๑ รูปใน `docs/store/screenshots/` — ห้ามมีเทวรูปหรือโลโก้วัด/ศาลเจ้า

**อังกฤษ** (`docs/store/listing-en.md`)
- ☐ Play Console → Store presence → Store listings → เพิ่มภาษา **English (United States) – en-US** แล้ววางชื่อ คำอธิบายสั้น และคำอธิบายเต็มชุด **"Before `siamsiEnabled` is on"** จากไฟล์ (ชื่อ "I Ching AI: Book of Changes" 27 ตัวอักษร ไม่มีเซียมซี) · ชุด "After" ที่มีชื่อ "I Ching AI & Fortune Sticks" (27 ตัวอักษร) และพูดถึง Kau Cim ใช้หลังตั้ง `siamsiEnabled = true` แล้วเท่านั้น (ข้อ C.6)
- ☐ ภาพหน้าจอภาษาอังกฤษ 5 ภาพ (1080×2160 เหมือนชุดไทย) และ feature graphic สำหรับ en-US
- ☐ **ถ่ายใหม่ `docs/store/screenshots/en/03-hexagram.png`:** บรรทัดความหมายใต้ชื่อกวาในโหมดอังกฤษไม่ซ้ำชื่อแล้ว (เช่น "Heaven" ไม่มี "Heaven, creative force" ต่อท้าย) ภาพเดิมยังเป็นแบบเก่า · เจ้าของแอปถ่ายใหม่ก่อนอัปโหลด (Claude ไม่ได้ถ่ายใหม่)
- ☐ Privacy policy: หน้า `https://<โดเมน hosting>/en/privacy`, `/en/terms` และ `/en/delete-account` ขึ้นหลัง deploy hosting (ข้อ C.1) ลิงก์ไทย/อังกฤษไปมาหากันแล้ว
- ☐ **ประเทศ:** Production → Countries/regions → เพิ่ม สิงคโปร์ (SG) มาเลเซีย (MY) ฟิลิปปินส์ (PH) สหรัฐ (US) สหราชอาณาจักร (GB) ออสเตรเลีย (AU) แคนาดา (CA) · ตรวจว่า in-app products และ subscription มีราคาในประเทศเหล่านี้ และ AdMob/RevenueCat ไม่ได้จำกัดประเทศ
- ☐ **Data safety:** ตรวจซ้ำ ไม่มีประเภทข้อมูลใหม่ที่ต้องประกาศ (ภาษาที่เลือกส่งไปกับ request และเป็น user property ใน Analytics ซึ่งอยู่ในหมวด App activity/App info เดิม) · ถ้ามีหมวดใดเปลี่ยน แก้ฉบับไทยของ `privacy.html` ก่อน แล้วแปล `en/privacy.html` ให้ตรง · ส่วน Data deletion: URL ลบบัญชีของ Play ยังใช้ `https://<โดเมน hosting>/delete-account` ได้ และมีฉบับอังกฤษที่ `https://<โดเมน hosting>/en/delete-account` (ลิงก์ไปมาหากัน)

### C. ลำดับเปิดใช้ (เจ้าของแอปทำเอง — Claude ไม่ deploy และไม่อัปโหลด)
1. ☐ **Merge `feature/v2.0-server` แล้ว deploy functions + hosting ก่อนแอป 2.0 ขึ้น** เพราะแอป 2.0 ส่ง `X-App-Lang` และต้องการ push topic และเนื้อหาอังกฤษ ถ้า server เก่า ผู้ใช้อังกฤษจะได้คำทำนายไทย
   - `cd backend/functions && npm test` ผ่าน
   - `cd backend && firebase deploy --only functions,hosting` (`copy-data` คัดลอกกวาและใบเซียมซีอังกฤษให้ server ตอน build)
   - `siamsiEnabled` ยังเป็น `false` ตามค่าเริ่มต้น ผู้ใช้จึงยังไม่เห็นเซียมซี
2. ☐ `englishEnabled` ใน `config/runtime` ค่าเริ่มต้นเป็น `true` อยู่แล้ว ไม่ต้องตั้ง (ถ้าคำแปลยังตรวจไม่ผ่าน ตั้ง `false` ก่อนปล่อยแอป ดูข้อ F)
3. ☐ Build: รันใน `frontend/` → `./gradlew :androidApp:bundleRelease` → `cp androidApp/build/outputs/bundle/release/*.aab ../iching-ai-2.0.0-200.aab` (ไม่ commit)
4. ☐ Play Console: อัปโหลด `iching-ai-2.0.0-200.aab` ที่ Closed testing ก่อน → ทดสอบตามข้อ A → Production พร้อม listing en-US **ชุด "Before `siamsiEnabled` is on" (ไม่มีเซียมซี)**, screenshots EN (ยังไม่ใส่ภาพเซียมซี), ประเทศ SG MY PH US GB AU CA และ Data safety ตามข้อ B
5. ☐ เมื่อแอป 2.0.0 ถึงผู้ใช้ ≥ 50% แล้ว ค่อยตั้ง `config/runtime.siamsiEnabled = true` ใน Firestore
6. ☐ หลังเปิด `siamsiEnabled` แล้ว เปลี่ยน listing ทั้งสองภาษาเป็นชุดที่มีเซียมซี: ไทยตามข้อ B (ย่อหน้า "🎋 เสี่ยงเซียมซี" + คำอธิบายสั้นชุดหลังเปิด) · อังกฤษเป็นชุด "After `siamsiEnabled` is on" (ชื่อ "I Ching AI & Fortune Sticks") · เพิ่มภาพหน้าจอใบเซียมซี
7. ☐ ดู KPI: ≥ 25% ของ DAU เสี่ยงเซียมซีสัปดาห์ละครั้ง, กด "แปลความหมาย" ≥ 15% ของการเสี่ยง, รายได้โฆษณาแยกด้วย `ad_placement = siamsi_draw` (`siamsi_ad_start`, `siamsi_ad_result`, `siamsi_ad_unavailable`) · widget: `widget_added`, `widget_removed`, `widget_tap`

### D. แก้ข้อความใบเซียมซีหลังปล่อยแล้ว (ไม่ต้องออกแอปใหม่)
1. ☐ แก้ไฟล์ชุดนั้น แล้วเพิ่ม `"version"` ในไฟล์ (เช่น `"version": 2`) วางไว้ที่ `backend/hosting/public/content/siamsi/{id}.json`
2. ☐ Deploy **ทั้ง hosting และ functions** (`copy-data` คัดลอกไฟล์ให้ server ตอน build ถ้า deploy hosting อย่างเดียว นักพรตจะแปลจากข้อความเก่า)
3. ☐ เพิ่ม version ของชุดนั้นใน `config/runtime.siamsiSets` ให้ตรงกับไฟล์ แอปจะโหลดฉบับใหม่มาแทนฉบับที่ติดมากับแอป

### E. เปิดโปสเตอร์ (popup บนหน้าแรก + การ์ดท้ายหน้ากวาประจำวัน, ไม่ต้องออกแอปใหม่)
สเปก: [`docs/superpowers/specs/2026-11-18-poster-popup-design.md`](superpowers/specs/2026-11-18-poster-popup-design.md)

ตั้งได้ทีละ 1 โปสเตอร์ ใช้ได้ 3 แบบ:
- โปรลดราคา: `audience: "free"`, `link: "paywall"`, มี `card`
- feature ใหม่: `audience: "all"`, `link` ไปหน้านั้น
- วันสำคัญ: `audience: "all"`, ไม่ใส่ `link` และ `card`

popup เด้งครั้งเดียวต่อ `id` บนหน้าแรก เมื่อครบทุกข้อ:
- ไม่ใช่วันที่ติดตั้งแอป
- วันนั้นอ่านกวาประจำวันแล้ว
- โหลดภาพเสร็จแล้ว

คนที่ไม่เคยเปิดอ่านกวาประจำวันจะไม่เห็น popup

การ์ดอยู่ใต้ปุ่ม "อ่านต่อในคัมภีร์" จนกว่าผู้ใช้จะกด × หรือหมดเวลา

ครั้งแรกเท่านั้น: ☐ Deploy functions (`cd backend/functions && npm run deploy`) ก่อนโปสเตอร์แรก เพราะ server เก่าไม่ส่ง `poster` และแอปต้องเป็นเวอร์ชันที่ขึ้น store แล้ว

**ภาพ**
1. ☐ ภาพสัดส่วน **4:5** (แนะนำ 1080×1350)
   - ใช้ได้ทั้ง WebP, PNG และ JPEG แต่ไฟล์ควรไม่เกิน ~500 KB
   - export เป็น PNG แล้วแปลงที่ squoosh.app เป็น WebP คุณภาพ 90 ได้ภาพเท่าเดิมแต่ไฟล์เล็กกว่า
   - ข้อความสำคัญควรห่างขอบ 8% เพราะมุมภาพโค้ง
2. ☐ ตั้งชื่อไฟล์เป็นตัวอังกฤษ ตัวเลข `.` `-` `_` เท่านั้น เช่น `cny-2027.webp` แล้ววางใน `backend/hosting/public/content/posters/`
3. ☐ `cd backend && firebase deploy --only hosting`
4. ☐ เปิด `https://<โดเมน hosting>/content/posters/<ไฟล์>` ในเบราว์เซอร์ เพื่อดูว่าภาพขึ้น

**ถ้าเป็นโปรลดราคา (ทำก่อนเปิดโปสเตอร์)**
5. ☐ ตั้ง offer ลดราคาใน Play Console (Subscriptions → base plan → Add offer) ให้ช่วงเวลาตรงกับโปร
6. ☐ ใน RevenueCat สร้าง offering ที่ใช้ offer นั้น แล้วตั้งเป็น **current**
7. ☐ เปิดหน้าจ่ายเงินบนเครื่องจริง ดูว่าราคาที่ลดแล้วขึ้นถูก และตรงกับตัวเลขในภาพและการ์ด

**ตั้งค่า**
8. ☐ เขียน `config/runtime.poster` ใน Firestore โดยตั้ง `enabled: false` ไว้ก่อน

   | ฟิลด์ | ใส่อะไร |
   |---|---|
   | `id` | ใหม่ทุกครั้ง ห้ามมีช่องว่าง |
   | `startsAt`/`endsAt` | ชนิด **string** แบบ ISO +07:00 (ห้ามใช้ชนิด timestamp) · `endsAt` = เที่ยงคืนหลังวันสุดท้าย |
   | `image` | ชื่อไฟล์อย่างเดียว ไม่มี `/` |
   | `alt` | ≤ 120 ตัวอักษร ให้ TalkBack อ่านแทนภาพ |
   | `audience` | `"free"` หรือ `"all"` |
   | `link` | (ไม่บังคับ) `paywall` `daily` `year` `library` `journal` |
   | `card` | (ไม่บังคับ, ต้องมี `link`) `{label ≤ 20, title ≤ 40, cta ≤ 12, showEndDate}` · ถ้า `link` เป็น `daily` การ์ดจะไม่ขึ้น |

   - ความยาวนับสระและวรรณยุกต์เป็นตัวอักษรด้วย เช่น "ที่" = 3 ตัว เช็กด้วย `"ข้อความ".length` ใน console ของเบราว์เซอร์
   - ผิดข้อใดข้อหนึ่ง = ไม่มีโปสเตอร์ และ log ของ functions จะขึ้น `poster_invalid`
9. ☐ ตั้ง `enabled: true` (server เก็บค่าไว้ไม่เกิน 1 นาที) แล้วดู log ว่าไม่มี `poster_invalid`
10. ☐ ดู analytics `poster_shown` / `poster_tapped` / `poster_closed` (param `poster_id`, `surface` = `popup` หรือ `card`)
11. ☐ ปิดก่อนกำหนด: ตั้ง `enabled: false` · หลังจบโปรลดราคา: สลับ offering ใน RevenueCat กลับเป็นปกติ

### E2. แบนเนอร์คารูเซลหน้า Home (`banners`, ไม่ต้องออกแอปใหม่)
แสดงใต้การ์ดอี้จิง/เซียมซี เลื่อนเองทุก 4 วินาที มีได้หลายอัน (server ส่งไม่เกิน 6 อัน ตามลำดับในรายการ) · ไม่มีแบนเนอร์ที่กำลังทำงาน = ไม่มีแถบ

ครั้งแรกเท่านั้น: ☐ Deploy functions ก่อน เพราะ server เก่าไม่ส่ง `banners` และแอปต้องเป็นเวอร์ชันที่มีคารูเซลแล้ว

**ภาพ**
1. ☐ ภาพสัดส่วน **5:1** (แนะนำ 1080×216) WebP/PNG/JPEG ไม่เกิน ~200 KB · แถบเตี้ย ใช้ข้อความสั้น 1–2 บรรทัด ห่างขอบ 5% เพราะมุมโค้ง
2. ☐ ชื่อไฟล์ตัวอังกฤษ ตัวเลข `.` `-` `_` เท่านั้น วางใน `backend/hosting/public/content/banners/`
3. ☐ `cd backend && firebase deploy --only hosting` แล้วเปิด `https://<โดเมน hosting>/content/banners/<ไฟล์>` ดูว่าภาพขึ้น

**ตั้งค่า**
4. ☐ เขียน `config/runtime.banners` ใน Firestore เป็น **array** ของ map แต่ละอัน:

   | ฟิลด์ | ใส่อะไร |
   |---|---|
   | `id` | ไม่ซ้ำกันในรายการ ห้ามมีช่องว่าง |
   | `enabled` | `true`/`false` |
   | `startsAt`/`endsAt` | ชนิด **string** แบบ ISO +07:00 · `endsAt` = เที่ยงคืนหลังวันสุดท้าย |
   | `image` | ชื่อไฟล์อย่างเดียว ไม่มี `/` |
   | `alt` | ≤ 120 ตัวอักษร ให้ TalkBack อ่านแทนภาพ |
   | `imageEn`/`altEn` | (ไม่บังคับ, ต้องมีคู่กัน) ไม่มี = ผู้ใช้ภาษาอังกฤษไม่เห็นอันนี้ |
   | `audience` | `"free"` หรือ `"all"` |
   | `link` | (ไม่บังคับ) `paywall` `daily` `year` `library` `journal` · ไม่มี = กดแล้วไม่ไปไหน |

   - อันที่ผิดจะหายไปเฉพาะอันนั้น และ log ของ functions ขึ้น `banner_invalid:<ลำดับเริ่ม 0>` (ถ้า `banners` ไม่ใช่ array ขึ้น `banners_invalid`)
5. ☐ (ไม่บังคับ) ย้ายตำแหน่งคารูเซล: ตั้ง `config/runtime.bannerAfterRow` เป็นจำนวนเต็ม = จำนวนแถวการ์ดที่อยู่เหนือคารูเซล (แถวละ 2 ใบ)
   - `0` = บนสุด เหนือการ์ดทั้งหมด · `1` = ใต้แถวอี้จิง/เซียมซี · `2` (ค่าเริ่มต้น) = ใต้การ์ดใหญ่ 2 + การ์ดเล็ก 2 · เลขเกินจำนวนแถว = ล่างสุด ใต้การ์ดทั้งหมด
   - ค่าที่ไม่ใช่จำนวนเต็ม 0–99 จะถูกข้าม และใช้ค่าเริ่มต้น `2` แทน
6. ☐ ดู analytics `banner_shown` / `banner_tapped` (param `banner_id`)
7. ☐ ปิดก่อนกำหนด: ตั้ง `enabled: false` ของอันนั้น

### F. ปิดภาษาอังกฤษ (`englishEnabled`, ไม่ต้องออกแอปใหม่)
1. ☐ ตั้ง `config/runtime.englishEnabled = false` ใน Firestore (server เก็บค่าไว้ไม่เกิน 1 นาที)
2. ผล: แอปซ่อนหน้าเลือกภาษาและแถวภาษาในตั้งค่า ผู้ใช้ที่เลือกอังกฤษไว้ถูกบังคับเป็นไทยจนกว่าจะเปิดใหม่ (ค่าที่เลือกไว้ยังเก็บในเครื่อง) · server ถือ request ใหม่เป็นไทยแม้แอปส่ง `en` · ถามต่อของ reading อังกฤษเดิมยังตอบอังกฤษ · แอปที่ถูกบังคับเป็นไทยย้ายไป topic `daily-hexagram-th` · push อังกฤษหยุดส่ง
3. **ข้อจำกัด (R21):** เครื่องที่ติดตั้งใหม่ยังไม่เคยได้ status จาก server จึงยังเห็นหน้าเลือกภาษาตอน onboarding แม้ปิดสวิตช์แล้ว แอปจะรู้ว่าปิดเมื่อได้ status ครั้งแรกหลัง onboarding · ระหว่างนั้น server ก็ยังตอบเป็นไทยอยู่แล้ว ผู้ใช้จึงไม่ได้เนื้อหาอังกฤษจาก server
4. ☐ เปิดกลับ: ตั้ง `englishEnabled = true`

### G. แก้คำแปลอังกฤษหลังปล่อยแล้ว (ผ่าน Hosting, ไม่ต้องออกแอปใหม่)
**กวา (`hexagrams.en.json`)**
1. ☐ คัดลอก `frontend/core/data/src/commonMain/composeResources/files/hexagrams.en.json` ไปแก้ เพิ่ม `"version"` ในไฟล์ (มากกว่าฉบับที่ติดมากับแอป เช่น `"version": 2`) แล้ววางที่ `backend/hosting/public/content/hexagrams.en.json`
2. ☐ Deploy **ทั้ง hosting และ functions** (`cd backend && firebase deploy --only functions,hosting`) — `copy-data` ให้ไฟล์บน Hosting ทับฉบับในแอปตอน build server ถ้า deploy hosting อย่างเดียว นักพรตจะตอบจากข้อความเก่า
3. ☐ ตั้ง `config/runtime.hexagramsEnVersion` ให้ตรงกับ `version` ในไฟล์ แอปจะโหลด `/content/hexagrams.en.json?v={version}` มาแทนฉบับในแอป
4. ☐ **ลำดับ: deploy Hosting ก่อน แล้วค่อยเพิ่ม `hexagramsEnVersion`/`enVersion`** — ถ้าเพิ่มเลขก่อน แอปจะโหลดไฟล์เก่าจาก Hosting (แอปไม่จำไฟล์ที่ `version` ในไฟล์ต่ำกว่าเลขที่ขอ จึงไม่เสียหาย แต่ผู้ใช้จะไม่ได้ฉบับใหม่จนกว่าจะเปิดแอปครั้งถัดไป)

**ใบเซียมซี (`{id}.en.json`)**
1. ☐ แก้ไฟล์ชุดนั้น เพิ่ม `"version"` ในไฟล์ แล้ววางที่ `backend/hosting/public/content/siamsi/{id}.en.json`
2. ☐ Deploy ทั้ง hosting และ functions (เหตุผลเดียวกับข้อบน)
3. ☐ ตั้ง `enVersion` ของชุดนั้นใน `config/runtime.siamsiSets` ให้ตรงกับไฟล์ (คนละค่ากับ `version` ของฉบับไทยในข้อ D)
4. ☐ ลำดับเดียวกัน: deploy Hosting ก่อน แล้วค่อยเพิ่ม `enVersion`

### H. หมายเหตุก่อนปล่อย (คำตัดสินระหว่างพัฒนา)
- **iOS ยังไม่ได้ compile:** Swift bridge ที่แก้ใน 2.0 (notifications `setDailySubscribed` ที่รับชื่อ topic เป็น string, analytics `setUserProperty`, `trialDays`) ยังไม่เคย build ใน Xcode · ก่อนปล่อย iOS ต้อง build และทดสอบใน Xcode ก่อน (หัวข้อ 9) · Android ปล่อยก่อนตามเดิม
- **App Check debug token:** ต้องมี token ประจำที่ลงทะเบียนแล้วใน `local.properties` ก่อน QA หน้าที่เรียก backend (ข้อ A.8)
- **Server ก่อนแอป:** `feature/v2.0-server` ต้อง merge และ deploy functions + hosting ก่อนแอป 2.0 ขึ้น (ข้อ C.1)
- **ปิดภาษาอังกฤษบนเครื่องใหม่:** สวิตช์ซ่อนหน้าเลือกภาษาไม่ได้จนกว่าจะได้ status แรกหลัง onboarding (ข้อ F.3)
- การ deploy Firebase และการอัปโหลดขึ้น Play เป็นงานของเจ้าของแอป ในคู่มือนี้เขียนเป็นขั้นตอนไว้เท่านั้น

---

## 15. เปิดโยนไม้ปัว (เฟส 1 ของ roadmap หน้า Home)

ฟีเจอร์: การ์ด "โยนไม้ปัว" บน Home → หน้าใส่คำถาม (ไม่บังคับ) แล้วเลือกวิธีก่อนโยน: **ถามเร็ว** (โยนครั้งเดียวรู้ผล) หรือ **เรื่องใหญ่** (ต้องได้ ๓ ศักดิ์ติดกัน) ได้คำตอบ ใช่ / ยังไม่ควร / เทพยังไม่ตอบ พร้อมข้อความตามหมวด · ไม่ใช้ AI ไม่กินโควตา ไม่มีโฆษณา · ทุกครั้งที่โยนบันทึกลงบันทึกชะตา (แท็บ "ไม้ปัว") · แชร์เป็นการ์ดได้โดยไม่มีคำถาม หมวด หรือวิธีถาม · สเปก: `docs/superpowers/specs/2026-12-20-pua-modes-design.md`

**ค่าใช้จ่ายเพิ่ม:** ไม่มี (ไม่เรียก AI และไม่เรียกเซิร์ฟเวอร์ตอนโยน)

1. ☐ Deploy functions (`puaEnabled` ใหม่ใน `config/runtime` และใน status) · ค่าเริ่มต้นเป็น `false` deploy ก่อนแอปได้เลยโดยไม่มีใครเห็น
2. ☐ ออกแอปเวอร์ชันที่มีโยนไม้ปัว (Android + iOS) · ฐานข้อมูลบันทึกชะตาเพิ่มคอลัมน์ `puaResult` และ `puaSaks` ใน v8 และ `puaMode` ใน v10 (v9 เป็นของพิธีขอพร) ลองอัปเกรดทับเวอร์ชันเก่าบนเครื่องจริงว่าบันทึกเดิมยังอยู่
3. ☐ ทดสอบบนเครื่อง: เปิดสวิตช์ใน Firestore emulator → การ์ดขึ้นบน Home (ภาษาไทยเท่านั้น) → โยนด้วยการแตะ / ปุ่ม / เขย่า (เครื่องจริง) ทั้งสองวิธี → ผลสามแบบ (เสียงไม้กระทบ และเงียบเมื่อปิดเสียงในตั้งค่า) → หัวเราะแล้ว "ปรับคำถามแล้วโยนใหม่" ต้องได้บันทึกแถวเดียว → "ถามอี้จิงต่อ" พาคำถามและหมวดไป → บันทึกชะตา (แถว รายละเอียด "เกิดขึ้นจริงไหม" ปุ่ม "โยนอีก") → แชร์ (การ์ดต้องไม่มีคำถาม) → ฟอนต์ใหญ่ 1.3 และ TalkBack
4. ☐ ตั้ง `config/runtime.puaEnabled = true` หลังแอปเวอร์ชันนี้ขึ้น store แล้ว · ปิดได้ทันทีโดยตั้งกลับเป็น `false`
5. ☐ ดูใน Firebase Analytics: `feature_tile_tapped` (`feature_id = pua`), `pua_toss` (`result`, `toss`, `has_question`, `repeat`, `mode`, `category`), `pua_rite` (`outcome` = confirmed/laugh/no, `saks`, `repeat`, `mode` = quick/big, `category`), `pua_reword` (`mode`, `has_question`), `pua_to_iching` (`outcome`, `has_question`, `mode`) ซึ่งเป็นตัวชี้ว่าไม้ปัวพาคนไปถามอี้จิงได้แค่ไหน, `pua_share` (`result`, `confirmed`)

**หมายเหตุ**
- ผู้ใช้ภาษาอังกฤษยังไม่เห็นการ์ด (ข้อความอังกฤษมีแล้วใน L10n sheet รอตรวจ) · จะเปิดให้ภาษาอังกฤษ แก้ `puaTileShown` ใน `HomeViewModel.kt`
- ผลโยนเก็บในเครื่องเท่านั้น (ไม่ซิงก์ขึ้นเซิร์ฟเวอร์เหมือนอี้จิง/เซียมซี) ย้ายเครื่องหรือลบแอปแล้วหาย

## 16. เปิดพิธีไหว้ขอพร (เฟส 2 ของ roadmap หน้า Home · รอบแรก ตรุษจีน 2570)

ฟีเจอร์: การ์ดเต็มแถว "ไหว้ขอพร" บน Home → จัดของไหว้ → จุดธูป ๓ ดอก → ตั้งคำขอและคำมั่น → ถามเทพด้วยไม้ปัว → เสี่ยงกวา ๖ ครั้ง (ฟรีถึงตรงนี้) → จ่าย ๒ หน่วยให้นักพรตอ่านคำขอ ๔ ส่วน → เก็บในบันทึกชะตา (แท็บ "คำขอ") → แจ้งเตือนในเครื่องเมื่อครบ ๑ หรือ ๓ เดือน → สมหวังแล้วแก้บน · สเปก: `docs/superpowers/specs/2026-12-17-wish-rite-design.md` · คำอ่านแบบการ์ด รายการ "สิ่งที่ควรทำ" ที่ติ๊กได้ และการเตือนเบา ๆ หนึ่งครั้งในวันที่ ๗: `docs/superpowers/specs/2026-12-20-wish-waiting-design.md`

**ราคา:** หนึ่งพิธี ๒ หน่วย ตัดตอน `/wish/read` เท่านั้น · Premium ใช้สิทธิ์ของวันก่อน (เหลือ ๑ ใช้สิทธิ์ ๑ + เหรียญ ๑) · ผู้ใช้ฟรีจ่ายเหรียญ ๒ เท่านั้น ไม่ใช้สิทธิ์ต้อนรับ/รายวัน/โฆษณา · โมเดลล้มแล้วคืนครบ

**ค่าใช้จ่ายเพิ่ม:** ใช้ `premiumModel` ทุกครั้ง เป้า `costThb` เฉลี่ย ≤ 0.10 บาทต่อพิธี (วัดตามข้อ 3 ก่อนเปิด)

1. ☐ Deploy functions และ Firestore index (`firebase deploy --only functions,firestore:indexes`) · index ใหม่ `readings: wish.category ASC, createdAt DESC` · `config/runtime.wishEnabled` เริ่มต้นเป็น `false` deploy ก่อนแอปได้โดยไม่มีใครเห็น · **ต้อง deploy ก่อนออกแอป**: แอปถาม `/wish/read` ด้วย `paidOnly: true` เมื่อเปิดคำขอที่ยังไม่ได้ฟังกลับขึ้นมา ถ้า functions ยังเป็นรุ่นเก่า คำถามนี้จะตัดเหรียญโดยผู้ใช้ไม่ได้กด · `/readings/{id}/outcome` รับ `tasksDone` เพิ่ม
2. ☐ ออกแอปเวอร์ชันที่มีพิธีขอพร (Android + iOS) · ฐานข้อมูลบันทึกชะตาเป็น v11 (เพิ่มคอลัมน์ wish และ `wishTasksDone`) ลองอัปเกรดทับเวอร์ชันเก่าบนเครื่องจริงว่าบันทึกเดิม (v8) ยังอยู่
3. ☐ วัดค่า AI และทดสอบบนเครื่อง ก่อนเปิดให้ทุกคน:
   - ตั้ง `wishEnabled = true` ชั่วคราว (หรือเปิดกับบัญชีทดสอบ) แล้วทำพิธี 20 ครั้ง คละหมวด อธิษฐานในใจ 3 ครั้ง ช่วงเทศกาล 5 ครั้ง
   - ดู log `reading_cost` ของ `/wish/read`: ค่าเฉลี่ย `costThb` ต้อง ≤ 0.10 และคำอ่านทุกอันต้องมีครบ 5 ป้าย `[ทางของคำขอ]` `[จังหวะเวลา]` `[สิ่งที่ควรทำ]` `[สิ่งที่ต้องระวัง]` `[อ้างอิง]` (แอปแสดงเป็นการ์ด ๔ ส่วนได้) · ดูว่า `[สิ่งที่ควรทำ]` แยกเป็น ๓ ข้อถูกต้อง (ควรมาข้อละบรรทัด ถ้ามาบรรทัดเดียวกันและมีตัวเลขในข้อ เช่น "๓ เดือน" ให้ดูว่าไม่ถูกตัดกลางข้อ) ถ้าเกิน ให้ย่อ `WISH_RULES` แล้ววัดใหม่
   - Android และ iPhone (ชุดปกติ ไม่ใช่ชุด release เต็ม): พิธีเต็มทั้ง Premium และผู้ใช้ฟรี · ซื้อเหรียญจากจอ 8 แล้วฟังนักพรตต่อได้ทันทีโดยไม่เสี่ยงใหม่ · ปิดแอปที่จอ 8 แล้วจ่ายจากบันทึกชะตา (ภายใน 7 วัน) · สมหวัง → แก้บน → แชร์ (การ์ดต้องไม่มีคำขอ) · ยังไม่สมหวัง → เตือนอีก ๑ เดือน · ถอนคำขอ · ฟอนต์ 1.3 · TalkBack/VoiceOver
   - แจ้งเตือน: ใน debug build หน้า "อื่นๆ" มีแถว "Debug · เตือนคำขอในอีก ๑ นาที" ตั้งการแจ้งเตือนให้รายการล่าสุด แตะแล้วต้องเปิดหน้ารายละเอียดในบันทึกชะตา ข้อความต้องไม่มีตัวคำขอ · แถว "Debug · ถามสิ่งที่ควรทำในอีก ๑ นาที" ใช้ทดสอบข้อความวันที่ ๗ แบบเดียวกัน (ลองแตะตอนแอปปิดสนิทด้วย)
   - สิ่งที่ควรทำ: ติ๊ก ปิดแอปแล้วเปิดใหม่ ติ๊กต้องอยู่ทั้งในหน้าคำอ่านและบันทึกชะตา · ติ๊กสองข้อเร็ว ๆ ต้องเก็บครบ · ลบคำขอแล้วต้องไม่มีการเตือนตามมา และการแจ้งเตือนที่แสดงอยู่ต้องหายไป · ติ๊กแล้วออกจากหน้าทันทีตอนเน็ตช้า ติ๊กและการเตือนต้องถูกต้อง
   - ระบบปิดแอประหว่างพิธี (จอตั้งคำขอ ไม้ปัว จ่ายเหรียญ และคำอ่าน): กลับมาที่จอเดิม ผลไม้ปัวและกวาเดิม **เหรียญต้องไม่ลดจนกว่าจะกด "ฟังนักพรต"**
   - เสียง: วางของไหว้ ไม้ปัวตกพื้น และปิดเสียงในหน้า "อื่นๆ" แล้วต้องเงียบ · เขย่าเครื่องเพื่อโยน · 5 ธีม
4. ☐ ตั้ง `config/runtime.wishFestival = { "id": "cny2570", "nameTh": "ตรุษจีน", "from": "2027-01-27", "to": "2027-02-10" }` (`to` รวมวันนั้น เวลาไทย) · ช่วงนี้ถาดของไหว้เพิ่มขนมและกระดาษเงินกระดาษทอง การ์ด Home ใช้ภาพ `home_wish_festival.png` และ prompt ได้ชื่อเทศกาล
5. ☐ ตั้ง `config/runtime.wishEnabled = true` หลังแอปเวอร์ชันนี้ขึ้น store แล้ว และก่อน 27 ม.ค. 2570
6. ☐ ตั้งแบนเนอร์นับถอยหลังเทศกาลใน `config/banners` ด้วย `link: "wish"` (กดแล้วเปิดพิธีขอพร · แอปเวอร์ชันเก่าที่ไม่รู้จัก `wish` จะไม่แสดงแบนเนอร์นั้น)
7. ☐ ดูใน Firebase Analytics:
   - `feature_tile_tapped` (`feature_id = wish`)
   - `wish_start` (`category`, `festival`) · `wish_step` (`step`, `skipped`) ดูว่าคนหลุดที่จอไหน · `wish_pua` (`result`)
   - `wish_paywall_shown` (`state`) → `wish_read` และ `wish_coins_purchase` (`coins`) = อัตราจ่ายต่อพิธี
   - `wish_reminder_set` (`months`) · `push_open` (`type = wish`)
   - `wish_task` (`done`, `count`, `total`, `days`) = การติ๊กสิ่งที่ควรทำ · `wish_waiting_open` (`days`, `count`) = เปิดหน้ารอสมหวังจากบันทึกชะตา · ตัวชี้ว่าการเตือนวันที่ ๗ ได้ผล: สัดส่วนคำขอที่มี `wish_waiting_open` หรือ `wish_task` ที่ `days` 7–9 เทียบกับจำนวน `wish_read`
   - `wish_outcome` (`outcome` = fulfilled/not_yet/withdrawn/thanked, `days`) · `wish_share` (`kind` = reading/fulfilled) เป้าแชร์ ≥ 5%
   - ไม่มี event ไหนมีตัวคำขอ

**ปิดด่วน:** ตั้ง `config/runtime.wishEnabled = false` การ์ดหายจาก Home ทันทีเมื่อแอปถาม status ครั้งถัดไป และ `/wish/cast` `/wish/read` ตอบ 503 `wish_disabled` · คำขอที่อยู่ในบันทึกชะตายังอยู่ครบ (แอปออฟไลน์จะใช้ค่าล่าสุดที่เซิร์ฟเวอร์บอก)

**หมายเหตุ**
- ผู้ใช้ภาษาอังกฤษยังไม่เห็นการ์ด (ข้อความอังกฤษมีแล้วใน L10n sheet) · จะเปิดให้ภาษาอังกฤษ แก้ `wishTileShown` ใน `HomeViewModel.kt`
- การแจ้งเตือนเป็นแบบในเครื่อง (Android WorkManager ช่อง `wish` · iOS `UNCalendarNotificationTrigger`) เวลา 09:00 เวลาไทย วันที่ ๗ ถามสิ่งที่ควรทำหนึ่งครั้ง (ข้ามถ้าติ๊กครบแล้ว) และถามผลเมื่อครบเวลาที่เลือก ปิดได้ที่สวิตช์ "เตือนคำขอ" ในหน้า "อื่นๆ" · ย้ายเครื่องแล้วซิงก์บันทึกชะตา แอปตั้งการเตือนให้ใหม่
- รอบสองเพิ่มอีก ๕ เทศกาล เปลี่ยนแค่ `wishFestival` ไม่ต้องออกแอปใหม่
