# แผนปรับปรุงคุณภาพโค้ด + Modularization เพื่อลด build time

วันที่: 2026-12-09 · สถานะ: **ร่าง รอคุณอนุมัติ**

## สภาพปัจจุบัน (จากการสำรวจ)

| โมดูล | ไฟล์ | บรรทัด | หมายเหตุ |
|---|---|---|---|
| `:composeApp` | 186 | ~27,000 | **ก้อนเดียวรวมทุกอย่าง**: 15 feature, UI kit, strings, session, DI, navigation |
| `:core:data` | 24 | ~3,750 | ใช้ Compose plugin แค่เพื่ออ่านไฟล์ resource |
| `:core:domain` | 26 | ~2,050 | สะอาดดี |
| `:androidApp` | 12 | ~1,130 | |
| iOS Swift | 5 | ~740 | |
| backend (TS) | — | ~3,200 | `core/api.ts` 901 บรรทัด |

Toolchain ใหม่อยู่แล้ว (Kotlin 2.4.21, AGP 9.5, CMP 1.12.2, Gradle 9.7.1) — งาน "update tech" จึงเน้นจุดที่ค้างเก่าหรือไม่เหมาะ มากกว่าการไล่ bump เวอร์ชัน

### ปัญหาที่เจอ
1. **`composeApp` เป็น monolith** — แก้ไฟล์เดียวก็ recompile ทั้ง 27k บรรทัด (Android + 2 target iOS) นี่คือตัวการหลักของ build time
2. **Feature พันกันเอง**: `siamsi → divination, home, reading, share, prayer` · `home → siamsi, poster, prayer, review` · `daily → home` · `journal → reading, share, siamsi` (มี cycle home ⇄ siamsi) ต้องแก้ก่อนแยกโมดูลได้
3. **`material-icons-extended` 1.7.3** — library ใหญ่มาก เวอร์ชันค้างเก่า และหยุดพัฒนาแล้ว แต่ใช้จริงแค่ **21 ไอคอน** ทำให้ Kotlin/Native compile และ link ช้า และขนาดแอปใหญ่ขึ้น
4. **`gradle.properties` ยังไม่ได้เปิด `org.gradle.parallel`** — พอแยกโมดูลแล้วจะไม่ได้ประโยชน์เต็มที่ถ้าไม่เปิด
5. **Build script ซ้ำกัน**: การตั้งค่า `androidLibrary { compileSdk/minSdk/jvmTarget/... }` + iOS targets เขียนซ้ำทุกโมดูล · โค้ดอ่าน `local.properties` ซ้ำ 3 จุด (2 จุดใน `core/data` 1 จุดใน `androidApp`)
6. **`jvmTarget = 11`** — ปรับเป็น 17 ได้ (AGP 9 รองรับ, minSdk 26 ไม่ติด)
7. **`compose-material3 1.12.0-alpha03`** — ใช้ alpha บน production
8. **ViewModel ซ้ำ**: `DivinationViewModel` (631) กับ `SiamSiViewModel` (542) มีฟังก์ชันชื่อเดียวกัน 7 ตัว (`logEvent, onMessageShown, onReport, onSendFollowUp, onWatchAd, persist, setAnswer`) น่าจะเป็น logic แชต/โฆษณา/รายงานที่ copy กันมา
9. **ไฟล์ใหญ่เกินอ่านง่าย**: `JournalScreens.kt` 896, `SettingsScreen.kt` 825, `AppSession.kt` 618, `App.kt` 493, `HttpOracleApi.kt` 474, backend `api.ts` 901, `IosAdsAndAnalytics.swift` 292

---

## Phase 0 — วัด baseline (ครึ่งวัน)
ไม่วัดก่อนก็พิสูจน์ไม่ได้ว่าเร็วขึ้น
- รัน `./gradlew --profile` (หรือ `--scan` ถ้าคุณโอเคส่งข้อมูลไป Gradle) สำหรับ:
  - clean build `:androidApp:assembleDebug`
  - incremental: แก้ 1 บรรทัดใน `feature/siamsi` แล้ว build ใหม่
  - `:composeApp:linkDebugFrameworkIosSimulatorArm64`
  - `allTests`
- จดตัวเลขลงท้ายไฟล์นี้

## Phase 1 — Quick wins ด้าน build (1 วัน, ความเสี่ยงต่ำ)
1. เปิด `org.gradle.parallel=true` ใน `gradle.properties` (Kotlin incremental เปิดเป็นค่าเริ่มต้นอยู่แล้ว)
2. **สร้าง `build-logic/` (included build) + convention plugins**
   - `iching.kmp.library` — iOS targets, `androidLibrary {}`, jvmTarget, test deps
   - `iching.kmp.compose` — เพิ่ม Compose plugins + deps พื้นฐาน
   - `iching.kmp.feature` — library + compose + koin + navigation + `:core:*` ที่ทุก feature ใช้
   - helper อ่าน `local.properties` ที่เดียว
3. `jvmTarget` 11 → 17 ทุกโมดูล
4. **เอา `material-icons-extended` ออก** — ย้าย 21 ไอคอนเป็น vector drawable ใน `composeResources/drawable` (หรือ `ImageVector` ของเราเอง) แล้วลบ dependency
5. เช็ค `material3` ว่ามี stable ที่ใช้ API ที่เราใช้แล้วหรือยัง ถ้ามีให้ย้ายไป stable

## Phase 2 — แก้การพันกันระหว่าง feature (1–2 วัน)
ต้องทำก่อนแยกโมดูล ไม่งั้นจะเกิด circular dependency
- **ย้ายของที่ใช้ร่วมกันลงชั้นล่าง**:
  - `feature/reading` (`ReadingContent`) + ส่วนที่ใช้ร่วมของ `share` → ไปอยู่ `:core:ui-reading` (ชื่อนี้ยังเปลี่ยนได้)
  - คลาสที่ siamsi ยืมจาก divination/home (เช่น state/ชิ้น UI ของแชต) → ย้ายไปโมดูลกลาง
- **ใช้ navigation contract แทนการ import ข้าม feature**: route (`@Serializable`) ทั้งหมดไปอยู่ `:core:navigation` แล้ว feature เรียกเปิดหน้าอื่นผ่าน route/callback ไม่เรียกหน้าจอของกันโดยตรง
- แยก `App.kt` ให้แต่ละ feature มี `fun NavGraphBuilder.xxxGraph(...)` ของตัวเอง

### ผล Phase 2 (2026-12-10)

**กฎการพึ่งพา:** feature พึ่งได้เฉพาะ `core`/`ui`, แพ็กเกจกลาง `com.iching.ai.oracle` และ "leaf feature"
(`campaign`, `poster`, `share`, `prayer`, `review`, `paywall`) ส่วน leaf กับ `oracle` ห้าม import feature ใดเลย

ย้ายไป `com.iching.ai.oracle` (ชิ้นส่วนของการเสี่ยงทายที่หลายหน้าจอใช้ร่วมกัน):
- `feature/reading/ReadingContent.kt` ทั้งไฟล์
- จาก divination: `FollowUpUi`, `FollowUpSection` (ตอนนี้รับ `FollowUpState` ตัวเล็กแทน `DivinationUiState` ทั้งก้อน
  และใช้ `followUpsLeft()` ตัวเดียวกับ divination), `ReportDialog`, `SafetyStage`, `TossStage.kt`
- จาก home: `PreCastGate.kt`, `PreCastSheet.kt`, `PreCastSheetKind`, `PreCastSheetUi`
- จาก siamsi: `SiamSiSlip.kt`, `InterpretUi`, `SiamSiCylinder.kt`, `SmallCylinder`, `nameWithoutPrefix`

ย้ายไป `feature/campaign` (leaf): `YearCampaign.kt`, `StreakWeek.kt` (home กับ daily ใช้ร่วมกัน)

ตัด cycle home ⇄ siamsi: `HomeScreen` รับแค่ `siamsiEnabled: StateFlow<Boolean?>` แทน `SiamSiHomeViewModel`

ย้ายเทสต์ตามไปด้วย 5 ไฟล์ · การแยก nav graph ออกจาก `App.kt` เลื่อนไปทำใน Phase 3 พร้อมการแยกแต่ละโมดูล

กราฟหลัง Phase 2 (ลูกศร = import):
```
daily → campaign, poster, share        home → campaign, poster, prayer, review, oracle
divination → share, oracle             siamsi → prayer, share, oracle
journal → share, oracle                year → oracle      library → oracle
settings → paywall
```

## Phase 3 — แยก `composeApp` เป็นโมดูล (3–5 วัน, ทำทีละ feature)
```
:core:domain          (เดิม)
:core:data            (เดิม; พิจารณาแยก :core:content สำหรับ resource/JSON เนื้อหา เพื่อเอา Compose plugin ออกจาก data)
:core:designsystem    ← ui/theme + ui/components (~2.5k)
:core:strings         ← ui/strings (~2.5k) — ทำไฟล์ strings ของแต่ละ feature เป็น interface ย่อยได้ภายหลัง
:core:session         ← session/ + platform/ (NativeBridges)
:core:navigation      ← routes
:core:ui-reading      ← ของที่ใช้ร่วมจาก Phase 2
:feature:home  :feature:divination  :feature:siamsi  :feature:journal
:feature:library  :feature:settings  :feature:paywall  :feature:onboarding
:feature:daily  :feature:year  (feature เล็กมาก เช่น review/prayer/poster รวมเข้ากับเจ้าของ)
:composeApp           ← เหลือแค่ App(), NavHost, รวม DI module, export framework iOS
```
- ลำดับ: designsystem → strings → navigation → session → feature ที่ไม่มีใครพึ่ง (paywall, onboarding, library, settings) → ตัวใหญ่ (divination, siamsi, home, journal)
- DI: แต่ละ feature มี `xxxModule` ของตัวเอง แล้ว `composeApp` รวม
- Compose resources: แยกตามโมดูลที่ใช้ (ไฟล์ art 8.5 MB อยู่กับเจ้าของ) ต้องตั้ง `packageOfResClass` ให้ไม่ชนกัน
- **ข้อจำกัดที่ควรรู้**: Android และ incremental compile จะเร็วขึ้นชัดเจน แต่ iOS ยังต้อง **link framework ตัวเดียวรวมทุกโมดูล** เวลา link ส่วนนั้นจะไม่ลดมาก (ส่วนที่ลดมาจาก compile แต่ละโมดูลแบบ cache + การเอา icons-extended ออก)

### ผล Phase 3 (2026-12-10)

โมดูลที่ได้จริง (แพ็กเกจของโค้ดไม่เปลี่ยน ย้ายแค่ไฟล์):
```
:core:domain  :core:data                                   (เดิม)
:core:resources     ← composeResources ทั้งหมด (ฟอนต์ ภาพ เสียง) · Res สาธารณะ แพ็กเกจ com.iching.ai.resources
:core:strings       ← ui/strings + ui/ThaiDates
:core:designsystem  ← ui/theme, ui/components, ui/icons
:core:platform      ← platform/ (bridge ไปแอป native)          — export ใน iOS framework
:core:navigation    ← navigation/ (routes, transitions)        — export ใน iOS framework
:core:session       ← session/AppSession + StartupGate
:core:oracle        ← oracle/ + feature/share + feature/prayer
:core:testing       ← fake ที่เทสต์หลายโมดูลใช้ (FakeApi, FakeAuth, NoSettings, TestLanguage ฯลฯ)
:feature:campaign   ← feature/campaign + feature/poster (Coil อยู่ที่นี่ที่เดียว)
:feature:home       ← feature/home + feature/review
:feature:daily :divination :journal :library :onboarding :paywall :settings :siamsi :year
:composeApp         ← App.kt, AppGraph.kt, di/AppModule.kt, MainViewController.kt
```
- convention ใหม่ `iching.kmp.feature` ให้ทุก feature ได้ domain/strings/designsystem/Compose/lifecycle/Koin
  และ namespace ของ Android ตั้งจาก path อัตโนมัติ (`:feature:home` → `com.iching.ai.feature.home`)
- nav graph ย้ายจาก `App.kt` ไป `AppGraph.kt` แบ่ง 5 กลุ่ม (asking/year/reading/journal/settings) แต่ยังอยู่ใน shell
  เพราะหลายหน้าแชร์ ViewModel ผ่าน back stack ของ Home และเปิด route ข้าม feature — ถ้าย้ายเข้า feature จะเกิดการพึ่งกันเอง
- feature ไม่มีตัวไหนพึ่ง feature อื่น ยกเว้น settings → paywall, daily/home/year → campaign (leaf)
- เทสต์: `@Test` 619 → 620 (แยกเทสต์ชื่อปีนักษัตรออกจาก FormattersTest ไปไว้ที่ :feature:year)
- งานต่อ: วัดเวลา build ใหม่ด้วยวิธีเดียวกับ Phase 1, แยก DI ให้แต่ละ feature มี Koin module ของตัวเอง,
  เปลี่ยนชื่อแพ็กเกจ feature.share/prayer/poster/review ให้ตรงกับโมดูลที่อยู่

## Phase 4 — ลดโค้ดซ้ำ + clean code (2–3 วัน, ทำคู่กับ Phase 3 ได้)
1. **รวม logic ที่ซ้ำของ Divination/SiamSi ViewModel** ให้เป็นคลาสตัวช่วยแบบ composition (เช่น `ReadingChatController`: follow-up, ดูโฆษณาปลดล็อก, report, persist, analytics) ให้ทั้งสองใช้ร่วมกัน — ไม่ใช้ base class
2. แยก `AppSession` (618) เป็นส่วน auth / purchases / push ส่วนละไฟล์ (หรือละคลาส) โดยยังมี facade เดิมไว้ให้ไม่ต้องแก้ทุกจุด
3. แตกไฟล์ใหญ่: `JournalScreens`, `SettingsScreen` → แยกตาม section/component
4. `HttpOracleApi` — แยกการ parse stream/error ออกจาก endpoint
5. Backend: แตก `core/api.ts` เป็น handler ราย route; อัปเดต `firebase-functions`/`typescript` ถ้ามี major ใหม่ (เช็ค changelog ก่อน)
6. Swift: แยก `IosAdsAndAnalytics.swift` เป็น Ads / Analytics
7. ทำให้ pattern เป็นแบบเดียวกันทั้งแอป: `collectAsStateWithLifecycle`, ViewModel เปิด `StateFlow` ตัวเดียวต่อหน้าจอ, ไม่มี `LaunchedEffect(Unit)` ที่ทำงานซ้ำตอน recomposition

### ผล Phase 4 (2026-12-10)

1. **follow-up/report ของ Divination กับ SiamSi** ใช้ตัวช่วยเดียวกันใน `:core:oracle` (`streamFollowUp`, `askFollowUp`,
   `settleFollowUps`, `reportInterpretation`, `reportMessage`, `FollowUpMessages`) เป็นฟังก์ชัน ไม่ใช่ base class
   — พฤติกรรมที่เปลี่ยน: เซียมซีบอก "ไม่มีเน็ต" เมื่อเน็ตหลุดแบบเดียวกับอี้จิง (เดิมบอกว่า "ล้มเหลว"),
   และอี้จิงรับมือ exception ระหว่าง stream ได้แบบเดียวกับเซียมซี
   — ส่วนดูโฆษณาไม่ได้รวม เพราะสองหน้าทำงานต่างกันมาก (เซียมซีมี sheet)
2. **`AppSession`** 618 → 500 บรรทัด: แยก `DailyPushSync` (สิทธิ์แจ้งเตือน + topic FCM), `FirebaseApiSession`,
   `SessionResults` (PurchaseResult/AdResult/LinkOutcome/DailyPushResult) — API ของ `AppSession` เหมือนเดิม;
   การซื้อกับการลงชื่อเข้าใช้ยังอยู่ใน `AppSession` เพราะใช้ status และสถานะการลงชื่อเข้าใช้ร่วมกัน
3. **ไฟล์หน้าจอ:** `JournalScreens` (901) → `JournalScreen` (570) + `JournalEntryScreen` (378);
   `SettingsScreen` (821) → `SettingsScreen` (396) + `SettingsComponents` (450)
4. **`HttpOracleApi`** (474 → 316) + `ApiDtos.kt` (รูป JSON) + `StreamEvents.kt` (แปลง event ของ stream)
   — แก้ warning เดิมใน `:core:data` ด้วย: `readUTF8Line` ที่ deprecated → `readLine`, `!!` ที่ไม่จำเป็น,
   `Unit` ที่ไม่ได้ใช้, ปิด warning expect/actual ของ Room ด้วย `-Xexpect-actual-classes`
5. **Backend:** `api.ts` (901 → 603) + `contracts.ts` (interface ที่ API ใช้) + `http.ts` (ตัวช่วย request/SSE)
   + `revenuecat.ts` (webhook + REST client) — `api.ts` ยัง re-export ทุกอย่าง จึงไม่ต้องแก้ index.ts/store.ts/เทสต์;
   route handler ยังอยู่ใน `createApi` เพราะใช้ closure ของ deps ร่วมกัน · ยังไม่อัปเดต firebase-functions/typescript
   (ต้องดาวน์โหลดแพ็กเกจ รอถามก่อน)
6. **Swift:** `IosAdsAndAnalytics.swift` → `IosAds`, `IosAnalytics`, `IosNotifications`, `AppDelegate` (ลงทะเบียนใน pbxproj แล้ว)
7. **Pattern:** shell เปลี่ยนเป็น `collectAsStateWithLifecycle` เหมือนทั้งแอป; `LaunchedEffect(Unit)` ที่เหลือเป็นงานครั้งเดียว
   ตอนเข้าหน้า ไม่ทำซ้ำตอน recomposition จึงคงไว้

## Phase 5 — ตรวจสอบทุก phase
- ทุก PR ต้องผ่าน: `allTests` (commonTest + androidHostTest), `:androidApp:assembleRelease` + `assembleBenchmark` (R8/ProGuard ไม่พัง), build iOS บน simulator, `npm test` ของ backend
- ทดสอบมือในแอปจริง: ดูดวงอี้จิง, เซียมซี, journal, paywall, ภาษา TH/EN
- เทียบตัวเลขกับ baseline จาก Phase 0
- ถ้ามีการแก้ข้อความ → อัปโหลด l10n sheet ใหม่ตามขั้นตอนเดิม

## วิธีทำงาน
- แตก branch ใหม่จาก `main` (ไม่ใช้ `ios/overscroll-and-home-layout` ที่ยังมีงานค้าง)
- **1 phase (หรือ 1–2 feature) ต่อ 1 PR** เพื่อให้รีวิวง่ายและ rollback ได้ — แอปอยู่บน store แล้ว ห้ามเปลี่ยนพฤติกรรมแอป เป็น refactor ล้วน
- ไม่เปลี่ยน package name ของคลาสที่ถูก serialize (Room entity, `@Serializable` route/DTO) ถ้าเลี่ยงได้ เพื่อไม่ให้ข้อมูลผู้ใช้เดิมเสีย

## ผล Phase 0 — baseline (2026-12-09)

เครื่อง: Apple M2 Pro 10 core, RAM 16 GB, JDK 21.0.9 · branch `ios/overscroll-and-home-layout` @ `8d603d0`
วัดด้วยเวลาจริงทั้งคำสั่ง (`date`) วัดอย่างละ 1 รอบ ตัวเลขจึงแกว่งได้ ±10–20%

| สถานการณ์ | คำสั่ง | วินาที |
|---|---|---|
| Clean build Android (ไม่ใช้ build cache) | `:androidApp:assembleDebug --no-build-cache` | **75** |
| No-op (ไม่ได้แก้อะไร, daemon อุ่นแล้ว) | `:androidApp:assembleDebug` | 2 |
| แก้ 1 บรรทัดในเนื้อฟังก์ชัน `SiamSiViewModel` | `:androidApp:assembleDebug` | **40** |
| เพิ่ม public fun ใน `:core:domain` (ABI เปลี่ยน) | `:androidApp:assembleDebug` | 28 |
| Clean link iOS simulator framework | `:composeApp:linkDebugFrameworkIosSimulatorArm64 --no-build-cache` | **145** |
| แก้ 1 บรรทัดใน `SiamSiViewModel` แล้ว link iOS | เหมือนข้างบน | **74** |
| แก้กลับแล้ว link iOS อีกรอบ | เหมือนข้างบน | 109 (แกว่ง) |
| เทสต์ Kotlin ทั้งหมด (`allTests testDebugUnitTest`) | 1,152 tests ผ่านทั้งหมด | 74 |
| เทสต์ backend (`npm test`) | 227 tests ผ่านทั้งหมด | 7 |

> **แก้ไข (2026-12-10): ตัวเลขในตารางข้างบนสูงเกินจริง** เพราะตอนวัดเครื่องยังไม่อุ่น (Gradle transform/dependency และ
> cache ของ Kotlin/Native ยังสร้างไม่ครบ) ใช้เทียบไม่ได้ ให้ใช้ตาราง A/B ใน "ผล Phase 1" แทน

**สิ่งที่เห็นจากตัวเลข**
- iOS ช้ากว่า Android ประมาณ 2–3 เท่าในทุกกรณี
- warning `could not open ... ~/.konan/.../stdlib-per-file-cache/...(….a.o)` ตอน link iOS test **ไม่ได้แปลว่า cache เสีย**
  ไฟล์ `.a` ยังอยู่ครบ เป็นแค่ warning ของ debug-info ไม่ต้องลบ cache

## ผล Phase 1 — A/B (2026-12-10)

วัด `origin/main` (`2e5672e`) กับ branch `refactor/build-phase1` บนเครื่องเดียวกัน ต่อกัน ด้วยสคริปต์เดียวกัน:
หยุด daemon → build อุ่นเครื่อง → แก้ข้อความ 1 บรรทัดใน `SiamSiViewModel` (ข้อความไม่ซ้ำทุกรอบ) → build ด้วย `--no-build-cache`

| สถานการณ์ | `origin/main` | Phase 1 | ผล |
|---|---|---|---|
| แก้ 1 บรรทัด → `:androidApp:assembleDebug` (3 รอบ) | 11 / 9 / 9 (เฉลี่ย 9.7) | 9 / 8 / 6 (เฉลี่ย 7.7) | **เร็วขึ้น ~20%** |
| แก้ 1 บรรทัด → `linkDebugFrameworkIosSimulatorArm64` (2 รอบ) | 27 / 24 | 25 / 25 | เท่าเดิม |
| Clean build Android `--no-build-cache` (รอบเดียว) | 42 | 41 | เท่าเดิม |
| Clean link iOS `--no-build-cache` (รอบเดียว) | 53 | 41 | เร็วขึ้น ~20% (รอบเดียว อาจแกว่ง) |

**สรุป:** Phase 1 ได้ผลเล็กน้อยถึงปานกลาง ส่วนใหญ่มาจากการเอา `material-icons-extended` ออก
การแก้บรรทัดเดียวใน iOS ยังใช้ราว 25 วิ เพราะ `composeApp` ทั้งก้อนต้อง compile และ link ใหม่ → ต้องแยกโมดูลใน Phase 2–3 ถึงจะลดได้จริง

## ผลที่คาดหวัง (ประมาณการ ต้องยืนยันด้วย Phase 0)
- Incremental build ตอนแก้ใน feature เดียว: เร็วขึ้นชัดเจน (recompile ~2–3k บรรทัดแทน 27k)
- Clean build: เร็วขึ้นจาก parallel + ไม่มี icons-extended
- ไฟล์ส่วนใหญ่ไม่เกิน ~400 บรรทัด, ไม่มี feature import กันโดยตรง

## ผล Phase 5 — ตรวจรวมทุก phase (2026-12-10)

**ชุดตรวจเต็ม** (`allTests testDebugUnitTest :androidApp:assembleRelease :androidApp:assembleBenchmark
:composeApp:linkDebugFrameworkIosSimulatorArm64 :composeApp:linkReleaseFrameworkIosArm64`): ผ่าน ใช้ 401 วินาที
— เทสต์ที่รันจริง 791 ตัว ล้ม 0 (ที่เหลือ up-to-date) · APK release/benchmark 22 MB เท่าเดิม · iOS framework ทั้งสองตัว link ได้
— backend `npm test` 227/227 และ `tsc` ผ่าน
— พบ warning ใหม่ 1 จุดแล้วแก้: `:core:session` ต้อง `api(projects.core.data)` เพราะ `FirebaseApiSession` เปิด `ApiSession` ของ data ออกมา

**เวลา build** วิธีเดียวกับ Phase 1 (หยุด daemon → อุ่นเครื่อง → แก้ข้อความ 1 บรรทัดใน `SiamSiViewModel` ไม่ซ้ำทุกรอบ → `--no-build-cache`)

| สถานการณ์ | `origin/main` | Phase 1 | หลังแยกโมดูล | ผล (เทียบ main) |
|---|---|---|---|---|
| แก้ 1 บรรทัด → `:androidApp:assembleDebug` (3 รอบ) | 11 / 9 / 9 | 9 / 8 / 6 | **7 / 3 / 2** | **เร็วขึ้น ~3 เท่า** (compile แค่ `:feature:siamsi`) |
| แก้ 1 บรรทัด → `linkDebugFrameworkIosSimulatorArm64` (2 รอบ) | 27 / 24 | 25 / 25 | 27 / 18 | ดีขึ้นเล็กน้อย — ยังต้อง link framework ตัวเดียวทั้งก้อน |
| Clean build Android `--no-build-cache` | 42 | 41 | **29** | **เร็วขึ้น ~30%** (โมดูล compile ขนานกัน) |
| Clean link iOS `--no-build-cache` | 53 | 41 | **30** | **เร็วขึ้น ~43%** |

**ทดสอบมือ:** iOS Simulator (iPhone 17) — หน้าแรก, อี้จิง, บันทึกชะตา + รายละเอียด, อื่นๆ, paywall ·
Android emulator (Pixel 10 Pro XL) — หน้าแรก, อี้จิง, คัมภีร์ + ตัวกรองตรีแกรม ไม่มี crash ใน logcat

**ยังไม่ได้ทำ / ข้อจำกัด**
- ไม่ได้ลองภาษา EN และเซียมซีด้วยมือ (เซียมซีไม่ขึ้นบนหน้าแรกเพราะเซิร์ฟเวอร์ยังไม่เปิด) — เทสต์อัตโนมัติครอบคลุมอยู่
- ไม่ได้แก้ข้อความที่ผู้ใช้เห็น ยกเว้นเซียมซีที่บอก "ไม่มีเน็ต" แทน "ล้มเหลว" (ใช้ข้อความเดิมที่มีอยู่แล้ว) จึงไม่ต้องอัปโหลด l10n sheet ใหม่
- อัปเป็น Kotlin 2.5.0 + KSP 2.3.15 + Coil 3.7.0 แล้ว (`df95ee4`) warning Skiko ของ Coil หายไป
- อัปเดต firebase-functions / typescript ของ backend ยังรอถาม (ต้องดาวน์โหลดแพ็กเกจ)
