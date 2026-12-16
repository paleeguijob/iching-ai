# Foldable UI (iPhone Duo / Galaxy Z Fold) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** กางจอพับแล้วทุกหน้าของแอปเป็นสองหน้าแบบ "กางคัมภีร์" โดยงานที่ทำค้างไม่หาย และโทรศัพท์ปกติไม่เปลี่ยน

**Architecture:** ฟังก์ชันล้วน `windowLayout()` แปลงขนาดหน้าต่างกับรอยพับเป็นโหมด Compact / Book / Tall แล้วส่งทั้งแอปผ่าน CompositionLocal ทุกหน้าจอเลือกเลย์เอาต์จากค่านั้นและวางเนื้อหาลงโครงกลาง `BookPanes` / `TabletopPanes` รอยพับมาจาก Jetpack WindowManager บน Android และบริดจ์ Swift บน iOS ส่วนรายการคู่รายละเอียดใช้ `SceneStrategy` ของ Navigation 3

**Tech Stack:** Kotlin 2.5.0, Compose Multiplatform 1.13.0, Navigation 3 (1.2.0), androidx.window 1.5.0, UIKit (iOS 27.1+ สำหรับข้อมูลรอยพับ), Xcode 27.2

**Spec:** `docs/superpowers/specs/2026-12-14-foldable-ui-design.md` (อ่านคู่กันเสมอ) · ภาพแบบ: https://claude.ai/artifact/6QtMCYKPvFpgoBXWqEYqfD

## Global Constraints

- โหมด: กว้าง < 600 = Compact · กว้าง ≥ 720 และ (รอยพับแนวตั้ง หรือไม่มีรอยพับแต่กว้าง ≥ สูง) = Book · ที่เหลือ = Tall
- ห้ามเช็กรุ่นเครื่อง idiom หรือ orientation ใช้ `WindowLayout` เท่านั้น
- กางสุดกับพับครึ่งใช้เลย์เอาต์เดียวกัน
- เนื้อหาห่างรอยพับ ≥ 20dp (`ZenSpacing.screen`) คอลัมน์ในโหมด Tall กว้าง ≤ 560dp
- คงการล็อกแนวตั้งใน `AndroidManifest.xml` และ `Info.plist` · ห้ามเพิ่ม `configChanges`
- iOS deployment target คงที่ 15.3 · API ของ Duo อยู่หลัง `#available(iOS 27.1, *)` · build ด้วย Xcode 27 ขึ้นไป
- ไม่เพิ่มข้อความใหม่ ถ้าเลี่ยงไม่ได้ต้องมีทั้งไทยและอังกฤษ และอัปเดตชีตคำแปล
- **State ที่ต้องรอดการพับ** (`rememberSaveable`, scroll, text field, pager, sheet) ต้องประกาศ**เหนือ**จุดที่แยกโหมด เพราะ `rememberSaveable` ผูกกับตำแหน่งใน composition และจะหายเมื่อสลับ Compact ↔ Book
- โทรศัพท์ปกติ: ทางเดิน Compact ที่ไม่มีแถบข้างต้องเรียกโค้ดและค่าขนาดเดิม
- พื้นที่แตะ ≥ 48dp · ตัวอักษรขนาด 1.3 ต้องไม่ถูกตัด · สีดึงจาก palette ใช้ได้ทั้งห้าธีม
- ตรวจงาน: เทสต์ปกติกับรันบน emulator/simulator เท่านั้น ไม่รันชุด release
- Commit ระบุ path เสมอ ห้าม `git add -A` (มีไฟล์ของเจ้าของที่ยังไม่ commit อยู่) และลงท้ายข้อความด้วย `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`
- ทำบน branch ใหม่ `feat/foldable-ui` ที่แตกจาก `feat/home-carousel-v1` (งานหน้าแรกล่าสุดยังไม่เข้า main) · ไม่ปล่อยจนครบทุก Task

คำสั่งทั้งหมดรันจาก `frontend/` Path ย่อ: `DS` = `core/designsystem/src/commonMain/kotlin/com/iching/ai/ui`, `NAV` = `core/navigation/src/commonMain/kotlin/com/iching/ai/navigation`, `ORA` = `core/oracle/src/commonMain/kotlin/com/iching/ai`, `F/x` = `feature/x/src/commonMain/kotlin/com/iching/ai/feature/x`, `APP` = `composeApp/src/commonMain/kotlin/com/iching/ai`

## Review Focus

1. พับหรือกางตอนบทสวดเซียมซีเปิดอยู่ → สิทธิ์วันนี้ถูกนับไปแล้ว บทสวดจึงต้องยังอยู่ ไม่ใช่เสียสิทธิ์ฟรี (Task 2)
2. พับจอหลังพิมพ์คำถามไปครึ่งหนึ่ง → ข้อความและหมวดต้องอยู่ครบ (Task 8)
3. เปิดคัมภีร์ขณะรายการยังโหลดไม่เสร็จ → รายการที่เคยเลือกไว้ต้องไม่ถูกล้าง (Task 11)
4. เปิดสองแอปข้างกันบนจอกาง → รอยพับอยู่นอกหรือชิดขอบหน้าต่าง ต้องไม่ได้หน้าซ้ายกว้างศูนย์ (Task 3)
5. ปุ่มกลับในช่องข้างระหว่างสองหน้ากำลังเลื่อนสลับ → ต้องเป็นของหน้าบนสุด ไม่ค้างของหน้าที่ออกไปแล้ว (Task 5)

## File Structure

| ไฟล์ | หน้าที่ |
|---|---|
| `DS/layout/WindowLayout.kt` (ใหม่) | ชนิดข้อมูลท่าเครื่อง, `windowLayout()`, CompositionLocal |
| `DS/layout/Panes.kt` (ใหม่) | `BookPanes`, `TabletopPanes`, `TallColumn` |
| `DS/layout/SideBack.kt` (ใหม่) | ปุ่มกลับที่ย้ายไปช่องข้าง |
| `DS/layout/PageDialog.kt` (ใหม่) | กล่องและแผ่นเลื่อนที่ไม่คร่อมรอยพับ |
| `DS/components/InkTabBar.kt` | เพิ่มแบบแนวตั้ง |
| `core/platform/.../PostureBridge.kt` (ใหม่) | รับค่าจาก Swift |
| `composeApp/.../DevicePosture.kt` (ใหม่, expect/actual) | อ่านท่าเครื่องต่อแพลตฟอร์ม |
| `NAV/ListDetailScene.kt` (ใหม่) | จับคู่รายการกับรายละเอียด |
| `androidApp/src/androidTest/.../FoldStateUiTest.kt` (ใหม่) | พับ/กางจริงบน emulator |

---

### Task 1: สภาพปัจจุบันและการพิสูจน์สามข้อ (ด่านตัดสิน)

**Files:**
- Create: `docs/superpowers/specs/2026-12-14-foldable-baseline/README.md` และภาพในโฟลเดอร์เดียวกัน

**Interfaces:**
- Produces: คำตอบสามข้อในสเปกหัวข้อ 9 และสูตรหา `barTop` ที่ Task 4 ใช้

- [ ] **Step 1: แตก branch** — `git switch -c feat/foldable-ui`
- [ ] **Step 2: สร้าง AVD จอพับ** จาก system image ที่มีอยู่แล้ว

```bash
~/Library/Android/sdk/cmdline-tools/latest/bin/avdmanager create avd -n Fold_4_3 -d foldable_4_3 -k "system-images;android-37.0;google_apis_playstore_ps16k;arm64-v8a"
```

Expected: `emulator -list-avds` มี `Fold_4_3` เปิดแล้ว `adb shell cmd device_state print-states` แสดงสถานะปิด ครึ่ง และเปิด ถ้าโปรไฟล์นี้ไม่มีสถานะพับ ให้ใช้ `pixel_10_pro_fold`

- [ ] **Step 3: ถ่ายภาพก่อนแก้** หน้าแรก คัมภีร์ บันทึกชะตา อื่นๆ ถามอี้จิง เสี่ยงทาย และคำทำนาย บน (ก) iPhone Duo ปิดและกาง (ข) `Fold_4_3` ปิดและกาง (ค) `Pixel_10_Pro_XL` และ iPhone ปกติหนึ่งรุ่น ชุด (ค) ใช้เทียบใน Task 15 จดลง README ว่าจอกางยืดเต็มจริงไหม พร้อมขนาดหน้าต่างเป็น dp ของ `Fold_4_3`
- [ ] **Step 4: พิสูจน์สามข้อบน Duo** ด้วยโค้ดทดลองที่**ไม่ commit** คือ UIView โปร่งใสเต็มจอใน `ContentView.swift` ที่ log `reservedRegions(kind: .division, options: .includeInactive)`, `reservedRegions(kind: .occlusion)`, `traitCollection.verticalBarEdge`, `safeAreaInsets` และ safe area แบบ corner-adapted แนวตั้ง (`UIViewLayoutRegion`) ใน `layoutSubviews` กับ `updateConstraints` แล้วปิด กาง พับครึ่ง และหมุน

| ข้อพิสูจน์ | ผ่านเมื่อ |
|---|---|
| safe area | `WindowInsets.safeDrawing` ใน Compose ตรงกับ `safeAreaInsets` ทั้งซ้ายและขวา |
| ทันเวลา | ค่าที่ log ใหม่มาถึงทุกครั้งที่เปลี่ยนท่า โดยไม่ต้องแตะจอ |
| ช่องข้าง | รู้ขอบล่างของพื้นที่นาฬิกาและกล้องจาก API ไม่ใช่ตัวเลขที่จำไว้ (ค่านี้คือ `barTop`) |

- [ ] **Step 5: ตัดสิน** จดผลและสูตร `barTop` ลง README แล้วคืน `ContentView.swift` **ถ้าข้อแรกหรือข้อสองไม่ผ่าน หยุดและถามเจ้าของก่อนทำ Task ถัดไป** ถ้าข้อสามไม่ผ่าน ให้ใช้ขอบล่างสุดของ occlusion บวก 48dp และแจ้งเจ้าของ
- [ ] **Step 6: Commit** — `git add docs/superpowers/specs/2026-12-14-foldable-baseline && git commit -m "Record how the app looks on foldables today" -- docs/superpowers/specs/2026-12-14-foldable-baseline`

---

### Task 2: งานค้างรอดเมื่อ Android สร้างหน้าจอใหม่

แก้ของที่พังอยู่แล้ววันนี้ ไม่ขึ้นกับเลย์เอาต์ใหม่

**Files:**
- Modify: `F/siamsi/SiamSiPickScreen.kt`, `F/siamsi/SiamSiScreen.kt`, `F/siamsi/SiamSiViewModel.kt`, `F/divination/DivinationScreen.kt`, `F/divination/DivinationViewModel.kt`, `F/year/YearHexagramScreen.kt`, `F/journal/JournalEntryScreen.kt`, `F/daily/DailyScreen.kt`, `F/settings/SettingsScreen.kt`, `APP/AppGraph.kt`, `ORA/feature/share/ReadingCardPage.kt`
- Test: `DivinationViewModelTest.kt`, `SiamSiViewModelTest.kt`, `SiamSiHomeViewModelTest.kt`, `androidApp/src/androidTest/kotlin/com/iching/ai/FoldStateUiTest.kt`

**Interfaces:**
- Produces: `DivinationViewModel.onCardShown(source: String)`, `SiamSiViewModel.onCardShown()` (log ครั้งเดียวต่อ ViewModel) · พารามิเตอร์ `onShown: () -> Unit` ของ `ReadingCardPage` และ `SiamSiCardPage`

- [ ] **Step 1: เขียนเทสต์ที่ต้องล้ม** ใช้ `LoggedAnalytics` จาก `core/testing` (`SessionFakes.kt`) นับเหตุการณ์ตามชื่อ

```kotlin
@Test fun cardShownIsLoggedOnceHoweverOftenThePageIsRebuilt() {
    repeat(3) { vm.onCardShown("ai") }
    assertEquals(1, countOf("reading_card_shown"))
}
// SiamSiViewModelTest: แบบเดียวกันกับ "siamsi_card_shown"
// SiamSiHomeViewModelTest: จำลองลำดับที่หน้าจอทำหลังถูกสร้างใหม่
@Test fun prayerAndChosenSetSurviveTheScreenBeingRebuilt() {
    vm.onPageOpened(); vm.onSetSelected("guanyin100"); vm.onStart(); advanceUntilIdle()
    vm.onResumed()
    assertEquals("guanyin100", vm.prayer.value?.setId)
    assertEquals("guanyin100", vm.selectedSet.value?.id)
}
```

```kotlin
// FoldStateUiTest (instrumented)
@Test fun pickedSiamSiSetSurvivesRecreation()   // เลือกตำราที่สอง → activityRule.scenario.recreate() → ตำราที่สองยังถูกเลือก
@Test fun leaveDialogSurvivesRecreation()       // ระหว่างเขย่าเซียมซี กด Back ให้กล่องถามออกขึ้น → recreate() → กล่องยังอยู่
```

- [ ] **Step 2: รันให้เห็นว่าล้ม** — `./gradlew :feature:divination:allTests :feature:siamsi:allTests` และ `./gradlew :androidApp:connectedDebugAndroidTest` (เทสต์ `prayerAndChosenSet…` อาจผ่านทันที มันล็อกพฤติกรรมที่ Step 3 พึ่งพา)
- [ ] **Step 3: แก้**
  - `SiamSiPickScreen`: `LaunchedEffect(Unit)` ที่เรียก `onPageOpened()` และเลือก `initialSetId` ต้องทำครั้งเดียวต่อการเปิดหน้า คุมด้วย `rememberSaveable` ชื่อ `opened` ปัจจุบันมันรันใหม่และล้างบทสวดที่นับสิทธิ์ไปแล้ว
  - ย้าย log `reading_card_shown` และ `siamsi_card_shown` จาก composable ไปที่ ViewModel ตาม Interfaces
  - เสียงระฆังเปิดหน้า เสียงระฆังตอนเปิดผล เสียงเหรียญ และการสั่นในหน้าเสี่ยงทายกับดวงปี: จำ `tossKey` ล่าสุดและ phase ที่เล่นแล้วด้วย `rememberSaveable` เล่นเฉพาะเมื่อค่าเปลี่ยนจากที่จำไว้
  - เปลี่ยน `remember` เป็น `rememberSaveable` สำหรับ: `confirmLeave`, `confirmClose`, `showReport`, `confirmDelete`, `confirmSignOut`, `sharing` (บันทึก กวาวันนี้ ดวงปีใน `AppGraph`) และ `noVoice`
- [ ] **Step 4: รันให้ผ่าน** คำสั่งเดิม Expected: PASS
- [ ] **Step 5: Commit** — `Keep dialogs, draws and sounds right when the screen is rebuilt`

---

### Task 3: กฎเลือกเลย์เอาต์

**Files:**
- Create: `DS/layout/WindowLayout.kt`
- Test: `core/designsystem/src/commonTest/kotlin/com/iching/ai/ui/layout/WindowLayoutTest.kt`

**Interfaces:**
- Produces:

```kotlin
enum class LayoutMode { COMPACT, BOOK, TALL }
enum class SideEdge { LEFT, RIGHT }
data class Fold(val vertical: Boolean, val start: Dp, val end: Dp, val halfOpen: Boolean)
data class Posture(val fold: Fold? = null, val barEdge: SideEdge? = null, val barTop: Dp = 0.dp)
/** onEveryPage: iOS เก็บปุ่มกลับไว้ในช่องนี้ทุกหน้า; Android มีช่องเฉพาะหน้าที่มีแถบเมนู */
data class SideStrip(val edge: SideEdge, val width: Dp, val top: Dp, val onEveryPage: Boolean)
data class WindowLayout(
    val mode: LayoutMode, val width: Dp, val height: Dp,
    val seamStart: Dp, val seamEnd: Dp,   // ตามแนวนอนใน BOOK, แนวตั้งใน TALL, 0 ใน COMPACT
    val halfOpen: Boolean, val strip: SideStrip?,
)
fun windowLayout(width: Dp, height: Dp, posture: Posture, safeLeft: Dp, safeRight: Dp, stripInBook: Boolean): WindowLayout
val LocalWindowLayout: ProvidableCompositionLocal<WindowLayout>  // ทั้งหน้าต่าง ไม่เปลี่ยนตามหน้าย่อย
val LocalLayoutMode: ProvidableCompositionLocal<LayoutMode>      // โหมดที่หน้าจอควรวาด; ภายในหน้าซ้าย/ขวาเป็น COMPACT
```

- [ ] **Step 1: เขียนเทสต์ที่ต้องล้ม** ชื่อ `modeOf(w, h, fold)` เป็น helper ในเทสต์

| เทสต์ | อินพุต (กว้าง × สูง, รอยพับ) | คาดหวัง |
|---|---|---|
| duoClosed | 466×678, ไม่มี | COMPACT |
| duoOpen | 951×669, แนวตั้ง 475.5 | BOOK |
| duoOpenWithoutFoldInfo | 951×669, ไม่มี | BOOK, seam 475.5 |
| duoTurned | 669×951, แนวนอน | TALL |
| foldCover / foldOpen | 475×751 ไม่มี / 932×704 แนวตั้ง | COMPACT / BOOK |
| ultraOpenIsTallerThanWide | 859×954, แนวตั้ง | BOOK |
| ultraTurned | 954×859, แนวนอน | TALL |
| splitScreenHalf | 475×669, ไม่มี | COMPACT |
| edges | กว้าง 599 / 600 / 719 / 720 สูง 600 ไม่มีรอยพับ | COMPACT / TALL / TALL / BOOK |

```kotlin
@Test fun wideHingeEndsEachPageAtItsOwnEdge()      // fold 460..480 → seamStart 460, seamEnd 480
@Test fun foldOutsideOrOnTheWindowEdgeIsIgnored()  // กว้าง 800 สูง 600, fold 0..0 / 800..800 / 900..900 → BOOK, seam 400..400
@Test fun halfOpenChangesNothingButTheFlag()       // copy(halfOpen=false) เท่ากันทุกฟิลด์
@Test fun barEdgeGivesAStripInEveryMode()          // barEdge RIGHT, barTop 104, 466×678 → strip(RIGHT, 84, 104, onEveryPage=true)
@Test fun stripGrowsToTheSafeArea()                // safeRight 96 → width 96
@Test fun androidBookGetsALeftStripOnTabPages()    // stripInBook=true, barEdge=null: BOOK → strip(LEFT, 84, 0, onEveryPage=false); COMPACT/TALL → null
```

- [ ] **Step 2: รันให้ล้ม** — `./gradlew :core:designsystem:allTests` Expected: compile error
- [ ] **Step 3: เขียน `WindowLayout.kt`** ค่าเริ่มต้นของ local ทั้งสองคือ COMPACT ไม่มี strip เพื่อให้ preview และเทสต์เดิมทำงาน รอยพับใช้ได้เมื่อ `0 < start` และ `end < ขนาดหน้าต่าง` ตามแนวนั้น
- [ ] **Step 4: รันให้ผ่าน**
- [ ] **Step 5: Commit** — `Decide one page, two pages or tall from the window and its fold`

---

### Task 4: อ่านท่าเครื่องจริงและส่งเข้าแอป

**Files:**
- Create: `core/platform/src/commonMain/kotlin/com/iching/ai/platform/PostureBridge.kt`, `APP/DevicePosture.kt` กับ actual `DevicePosture.android.kt` และ `DevicePosture.ios.kt`
- Modify: `APP/App.kt`, `iosApp/iosApp/ContentView.swift`, `gradle/libs.versions.toml`, `composeApp/build.gradle.kts`
- Test: `core/platform/src/commonTest/kotlin/com/iching/ai/platform/PostureBridgeTest.kt`

**Interfaces:**
- Consumes: `Posture`, `windowLayout`, `LocalWindowLayout`, `LocalLayoutMode`
- Produces:

```kotlin
// core:platform, ชนิดพื้นฐานล้วนเพื่อให้ Swift เรียกได้ หน่วยเป็น point ของหน้าต่าง
object PostureBridge {
    class Reading(val foldVertical: Boolean?, val foldStart: Double, val foldEnd: Double, val halfOpen: Boolean, val barEdge: String?, val barTop: Double)
    val reading: StateFlow<Reading?>
    fun update(foldVertical: Boolean, foldStart: Double, foldEnd: Double, halfOpen: Boolean, barEdge: String?, barTop: Double)
    fun updateWithoutFold(barEdge: String?, barTop: Double)
}
// composeApp
@Composable expect fun rememberDevicePosture(): Posture
internal expect val stripInBook: Boolean   // Android true, iOS false
```

- [ ] **Step 1: เทสต์บริดจ์** `startsUnknown`, `updateReplacesTheWholeReading`, `updateWithoutFoldClearsAnEarlierFold` แล้วรัน `./gradlew :core:platform:allTests` ให้ล้ม
- [ ] **Step 2: เขียน `PostureBridge`** แล้วรันให้ผ่าน
- [ ] **Step 3: Android actual** เพิ่ม `androidx-window = "1.5.0"` (`androidx.window:window`) ใน `androidMain` ของ composeApp เก็บ `WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)` ใช้ `FoldingFeature` ตัวแรก แปลง `bounds` จาก px เป็น dp ตามแนว `orientation` และ `state == HALF_OPENED` เป็น `halfOpen`
- [ ] **Step 4: iOS** ใน `ContentView.swift` เพิ่ม UIView โปร่งใส (`isUserInteractionEnabled = false`) ซ้อนเต็ม `ComposeView` อ่านค่าใน `updateConstraints()` และ `layoutSubviews()` และลงทะเบียน trait จาก `systemTraitsAffectingVerticalBarEdge` ส่ง `frame` ของ division (แนวตั้งเมื่อ height > width), `isActive` เป็น `halfOpen`, leading → `"left"`, trailing → `"right"`, unspecified → `nil` และ `barTop` ตามสูตรจาก Task 1 ก่อน iOS 27.1 ไม่เรียกเลย
- [ ] **Step 5: ต่อเข้า `App.kt`** ครอบเนื้อหาทั้งหมดใน `App()` (รวมหน้าใช้งานครั้งแรก) ด้วย `BoxWithConstraints` แล้วให้ค่า `LocalWindowLayout` และ `LocalLayoutMode` โดยไม่เปลี่ยนตำแหน่งของ `MainNavigation()` ใน composition ระหว่างโหมด
- [ ] **Step 6: ตรวจ** — `./gradlew allTests :androidApp:assembleDebug` แล้ว build และเปิดบน Duo ใส่ log ชั่วคราวดู `WindowLayout` ในสี่ท่า ต้องตรงตาราง Task 3 ทั้งสองแพลตฟอร์ม แล้วลบ log
- [ ] **Step 7: Commit** — `Read the fold and the bar edge on Android and iOS`

---

### Task 5: โครงสองหน้า แถบเมนูแนวตั้ง และปุ่มกลับในช่องข้าง

**Files:**
- Create: `DS/layout/Panes.kt`, `DS/layout/SideBack.kt`
- Modify: `DS/components/InkTabBar.kt`, `DS/components/WarmHero.kt` (`WarmTopBar`), `APP/App.kt`, `APP/AppGraph.kt`
- Test: `core/designsystem/src/commonTest/kotlin/com/iching/ai/ui/layout/SideBackTest.kt`

**Interfaces:**
- Produces:

```kotlin
/** ซ้ายบน field ขวาบน sheet มุมด้านรอยพับมน 28; ภายในทั้งสองหน้า LocalLayoutMode = COMPACT */
@Composable fun BookPanes(modifier: Modifier = Modifier, left: @Composable BoxScope.() -> Unit, right: @Composable BoxScope.() -> Unit)
@Composable fun TabletopPanes(modifier: Modifier = Modifier, top: @Composable BoxScope.() -> Unit, bottom: @Composable BoxScope.() -> Unit)
@Composable fun TallColumn(content: @Composable () -> Unit)   // กลางจอ ≤ 560dp, LocalLayoutMode = COMPACT

class SideBack(val icon: ImageVector, val label: String, val onClick: () -> Unit)
class SideBackState { val current: SideBack?; fun push(b: SideBack); fun remove(b: SideBack) }
val LocalSideBack: ProvidableCompositionLocal<SideBackState?>
val LocalOnTabPage: ProvidableCompositionLocal<Boolean>   // screen(isTab = true) ให้ค่า true
/** วาดปุ่มตรงที่เรียก หรือย้ายไปช่องข้างเมื่อ strip.onEveryPage */
@Composable fun LeadingButton(icon: ImageVector, label: String, onClick: () -> Unit)

@Composable fun InkTabRail(tabs: List<InkTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier)
@Composable fun WarmTopBar(title: String, onBack: (() -> Unit)?, /* ที่เหลือเหมือนเดิม */)   // null = ไม่มีปุ่ม
// AppGraph: screen<T>(isTab, drawsTall: Boolean = false)
```

- [ ] **Step 1: เทสต์ `SideBackState`**

```kotlin
@Test fun newestPageOwnsTheButton()             // push a, push b → current == b
@Test fun leavingPageDoesNotTakeItWithIt()      // push a, push b, remove a → b ; remove b → null
@Test fun goingBackRestoresTheEarlierButton()   // push a, push b, remove b → a
```

- [ ] **Step 2: รันให้ล้ม เขียน `SideBack.kt` รันให้ผ่าน**
- [ ] **Step 3: `Panes.kt`** แบ่งที่ `seamStart`/`seamEnd` พื้นสีเต็มถึงขอบจอรวมใต้ช่องข้าง แต่เนื้อหาเว้น safe area ด้านข้าง และเว้นความกว้าง strip เมื่อ `strip.onEveryPage` หรือ `LocalOnTabPage` เป็น true (บน Android หน้าที่เปิดซ้อนไม่มีแถบ จึงไม่เว้น) แต่ละหน้าเป็น traversal group ลำดับ 0 และ 1 แถบเมนูลำดับ 2 ไม่วาดเงารอยพับ
- [ ] **Step 4: `InkTabRail`** แคปซูลกว้าง 70 ปุ่มสูง ≥ 60 ใช้ `InkTabItem` ตัวเดิม
- [ ] **Step 5: ต่อเปลือกแอป** ใน `App.kt`
  - มี strip จากขอบของ iOS: rail ชิดล่างของช่อง เว้น 32 ต้องไม่สูงเกิน `strip.top` · ปุ่มจาก `LocalSideBack` อยู่ที่ `strip.top`
  - Android โหมด Book: rail ขอบซ้าย กึ่งกลางความสูง
  - นอกนั้น: `InkTabBar` เดิม เฉพาะโหมด Tall จำกัดกว้าง 560
  - มี rail แล้ว `LocalTabBarHeight` = 0 · rail เข้าออกด้วยเงื่อนไขและแอนิเมชันเดียวกับแถบเดิม
- [ ] **Step 6: ตัวครอบ `screen<>`** ใน `AppGraph.kt` COMPACT: เว้นด้านข้างเท่า strip และระบายช่องด้วยสี `sheet` เต็มความสูง (ต่างจากภาพแบบ DuoClosed ที่แถบสีอุ่นลากไปใต้ช่อง: เลือกแบบนี้เพราะใช้ได้กับทุกหน้าโดยไม่ต้องแก้พื้นหลังรายหน้า) · TALL: ครอบ `TallColumn` เว้นแต่ `drawsTall = true` (ตั้งให้ Divination, SiamSi, Year) · BOOK: ไม่ครอบ · หน้าใช้งานครั้งแรกอยู่นอกกราฟ ให้ครอบแบบเดียวกันใน `App.kt`
- [ ] **Step 7: ปุ่มกลับ/ปิด** `WarmTopBar` ใช้ `LeadingButton` เปลี่ยนปุ่มปิดใน `PaywallScreen` และปุ่มกลับใน `IntroFlow` มาใช้ด้วย
- [ ] **Step 8: ตรวจ** — `./gradlew allTests` ผ่าน แล้วดูบน Duo ปิด/กาง และ `Fold_4_3` กาง: แถบและปุ่มกลับไม่ทับนาฬิกาหรือกล้อง · `Pixel_10_Pro_XL` เหมือนภาพจาก Task 1
- [ ] **Step 9: Commit** — `Add the two-page frame and the side tab rail`

---

### Task 6: กล่องข้อความและแผ่นเลื่อนไม่คร่อมรอยพับ

**Files:**
- Create: `DS/layout/PageDialog.kt`
- Modify: `DS/components/ZenDialog.kt`, `ORA/oracle/PreCastSheet.kt`, `F/settings/FeedbackSheet.kt`, `ORA/feature/prayer/PrayerDialog.kt`, `ORA/feature/share/ShareCardSheet.kt` (`CardDialog`), `feature/campaign/.../PosterPopupDialog.kt`
- Test: `core/designsystem/src/commonTest/kotlin/com/iching/ai/ui/layout/DialogBoundsTest.kt`

**Interfaces:**
- Produces:

```kotlin
/** null = ใช้แบบเดิมของแพลตฟอร์ม */
fun dialogBounds(layout: WindowLayout): DpRect?
@Composable fun PageDialog(onDismiss: () -> Unit, dismissible: Boolean = true, alignment: Alignment = Alignment.Center, content: @Composable () -> Unit)
```

- [ ] **Step 1: เทสต์**

```kotlin
@Test fun compactKeepsThePlatformDialog()      // null
@Test fun bookUsesTheRightPage()               // 932×704 seam 466 ไม่มี strip → (466, 0, 932, 704)
@Test fun bookLeavesOutARightStrip()           // 951×669 seam 475.5 strip RIGHT 84 → right = 867
@Test fun tallIsCentredAndNarrow()             // 669×951 → left 54.5, right 614.5, top 0
@Test fun halfOpenTallUsesTheLowerHalf()       // เหมือนข้างบน halfOpen, seam 475.5 → top = 475.5
```

- [ ] **Step 2: รันให้ล้ม เขียนโค้ด รันให้ผ่าน** `PageDialog` เป็น `Dialog` เต็มหน้าต่าง ฉากหลังมืดคลุมทั้งจอ แตะนอกกล่องเพื่อปิดเมื่อ `dismissible`
- [ ] **Step 3: ย้ายผู้ใช้ทั้งหก** เมื่อ `dialogBounds` เป็น null ให้เรียก `AlertDialog` / `ModalBottomSheet` / `Dialog` เดิมโดยไม่เปลี่ยนพารามิเตอร์ ในโหมดอื่นใช้ `PageDialog` (แผ่นเลื่อนชิดล่าง มุมบนมน 28) `PreCastSheet` และ `FeedbackSheet` ส่ง `dismissible = !busy` / `!sending` เพื่อคงกติกาห้ามปิดกลางโฆษณา แผ่นส่งความเห็นต้องเก็บข้อความที่พิมพ์ไว้เหนือจุดแยก
- [ ] **Step 4: ตรวจ** เปิดครบหกแบบบนจอกางและพับครึ่ง ไม่มีอันไหนคร่อมรอยพับ
- [ ] **Step 5: Commit** — `Keep dialogs and sheets off the fold`

---

### Task 7: หน้าแรก

**Files:**
- Modify: `F/home/HomeScreen.kt`
- Test: `feature/home/src/commonTest/kotlin/com/iching/ai/feature/home/HomeLayoutTest.kt`

**Interfaces:**
- Consumes: `BookPanes`, `LocalLayoutMode`, `LocalWindowLayout`
- Produces: `internal fun homeSageSize(layout: WindowLayout): Dp` · `FeatureGrid(..., loneShortCardFillsRow: Boolean = false)`

- [ ] **Step 1: เทสต์ `homeSageSize`**: Compact ไม่มี strip สูง 678 → 172 · มี strip สูง 678 → 150 · มี strip สูง 700 → 172 · Book → 296
- [ ] **Step 2: รัน `./gradlew :feature:home:allTests` ให้ล้ม เขียน รันให้ผ่าน**
- [ ] **Step 3: แบบ Book** ซ้าย: โลโก้ คำถาม (`displaySmall` ขยายเป็น 42sp) บอลลูน นักพรต · ขวา: `FeatureGrid` เดิม เลื่อนได้ `loneShortCardFillsRow = true` ลำดับแบนเนอร์ตาม `bannerAfterRow` เหมือนเดิม
- [ ] **Step 4: ตรวจ** เทียบบอร์ด Main, DuoClosed, FoldHome, FoldCover · Duo ปิดต้องเห็นการ์ดอี้จิงกับเซียมซีครบโดยไม่เลื่อน
- [ ] **Step 5: Commit** — `Lay Home out across two pages`

---

### Task 8: หน้าถามอี้จิงและถามเรื่องปีนี้

**Files:**
- Modify: `F/home/IChingScreen.kt`, `F/home/AskYearScreen.kt`
- Test: `FoldStateUiTest.kt`

**Interfaces:**
- Produces: helper ในเทสต์ `fun fold(state: String)` (`"CLOSED"`, `"HALF_OPENED"`, `"OPENED"`) อ่าน id จาก `cmd device_state print-states` แล้วสั่งผ่าน `uiAutomation.executeShellCommand` ใช้ `assumeTrue` ข้ามเมื่อเครื่องไม่ใช่จอพับ

- [ ] **Step 1: เทสต์ที่ต้องล้ม**

```kotlin
@Test fun typedQuestionSurvivesFoldingBothWays()  // กาง → พิมพ์ "career" และเลือกหมวด → CLOSED → ข้อความและหมวดอยู่ → OPENED → ยังอยู่
@Test fun openIChingShowsCoinsAndQuestionBoxSideBySide()  // ขอบขวาของเหรียญ ≤ seam ≤ ขอบซ้ายของช่องพิมพ์
```

Run: `./gradlew :androidApp:connectedDebugAndroidTest` บน `Fold_4_3`

- [ ] **Step 2: แบบ Book** ตามตารางสเปกข้อ 7.1 คีย์บอร์ดดันเฉพาะเนื้อหาหน้าขวา `Ritual` ใช้ `compact = false` เสมอในโหมดนี้ `AskYearScreen` ซ้ายแสดงกวาจาก `viewModel.yearHexagram` ถ้าไม่มีให้แสดงชื่อหน้าอย่างเดียว
- [ ] **Step 3: รันให้ผ่าน แล้ว commit** — `Ask across two pages and keep the question through a fold`

---

### Task 9: เวทีโยนเหรียญ (Book และตั้งโต๊ะ)

**Files:**
- Modify: `ORA/oracle/TossStage.kt`, `F/divination/DivinationScreen.kt`, `F/year/YearHexagramScreen.kt`

**Interfaces:**
- Consumes: `BookPanes`, `TabletopPanes`, `TallColumn`
- Produces: `TossStage(..., topBar: @Composable () -> Unit)` ผู้เรียกส่ง `WarmTopBar` เข้ามาแทนการวางเหนือ stage เพื่อให้อยู่ในหน้าซ้าย/ครึ่งบน

- [ ] **Step 1: แยกชิ้นส่วนภายใน** `TossStory` (ความคืบหน้า คำถาม เหรียญ ความหมายเส้น รับขนาดเหรียญ) และ `TossControls` (การ์ดกวาและปุ่ม) Compact ประกอบเหมือนเดิมด้วยเหรียญ 78
- [ ] **Step 2: จัดวาง** Book: ซ้าย `TossStory` เหรียญ 118 ขวา `TossControls` · Tall: `TabletopPanes` บนเหรียญ 148 ล่างเป็นแถว กวาซ้าย ปุ่มขวา ปุ่มโยนสูง ≥ 72 · แตะที่ว่างเพื่อโยนยังใช้ได้ทั้งสองหน้า
- [ ] **Step 3: ดวงปี** ขั้นโยนใช้ `TossStage` ใหม่ ขั้นอื่นใน Tall ครอบ `TallColumn` ข้อความรอเปิดกวาประจำปีอยู่หน้าขวา `SafetyStage`: ซ้ายชื่อหน้า ขวาข้อความ
- [ ] **Step 4: ตรวจ** เทียบบอร์ด DuoCast และ DuoTable โยนสามเส้นแล้วพับ กาง และหมุน: ยังเป็นสามเส้นเดิม ไม่มีเสียงหรือการสั่นซ้ำ
- [ ] **Step 5: `./gradlew allTests` แล้ว commit** — `Cast across two pages and on the table`

---

### Task 10: คำทำนาย การ์ดคู่ฉบับเต็ม

**Files:**
- Create: `F/divination/ReadingBack.kt`
- Modify: `ORA/feature/share/CardPageHost.kt`, `ORA/feature/share/ReadingCardPage.kt`, `F/divination/DivinationScreen.kt`
- Test: `feature/divination/src/commonTest/kotlin/com/iching/ai/feature/divination/ReadingBackTest.kt`

**Interfaces:**
- Produces:

```kotlin
enum class ReadingBack { SHOW_CARD, CONFIRM, LEAVE }
fun readingBack(hasCard: Boolean, cardOpen: Boolean, sideBySide: Boolean, leavingInterrupts: Boolean): ReadingBack
// CardPageHost เพิ่มพารามิเตอร์ sideBySide: Boolean = false
// ReadingCardPage / SiamSiCardPage: onReadInFull: (() -> Unit)?  null = ซ่อนปุ่ม
```

- [ ] **Step 1: เทสต์**

```kotlin
@Test fun onAPhoneBackFromTheFullTextShowsTheCard()  // hasCard, !cardOpen, !sideBySide → SHOW_CARD
@Test fun onTwoPagesBackAlwaysAsksToClose()          // hasCard, sideBySide, cardOpen ทั้งสองค่า → CONFIRM
@Test fun interruptingAWritingHermitAsks()           // !hasCard, leavingInterrupts → CONFIRM
@Test fun nothingToLoseLeaves()                      // !hasCard, !leavingInterrupts → LEAVE
```

- [ ] **Step 2: รันให้ล้ม เขียน `readingBack` รันให้ผ่าน** ใช้ทั้งปุ่มปิดและ Back ของระบบ ตัวกล่องยืนยันเลือกด้วยเงื่อนไข `leavingInterrupts` เดิม
- [ ] **Step 3: `CardPageHost`** เมื่อ `sideBySide` วาง `BookPanes(left = card, right = page)` ไม่มีการเลื่อน ไม่แก้ค่า `cardOpen` เมื่อพับกลับจึงเห็นส่วนที่เปิดก่อนกาง
- [ ] **Step 4: `DivinationScreen` โหมด Book** ตามสเปกข้อ 7.1: ไม่มีแถบชื่อซ้ำในหน้าขวา ซ่อน "ดูคำทำนายฉบับเต็ม" และ "แชร์การ์ดคำทำนาย" ระหว่างเขียนหน้าขวาแสดงข้อความที่กำลังมา ข้อความแจ้งสั้นอยู่ล่างหน้าขวา ตำแหน่งเลื่อนและ `following` ประกาศเหนือจุดแยก
- [ ] **Step 5: ตรวจ** เทียบบอร์ด DuoReading พับและกางระหว่างนักพรตเขียน: ข้อความเดินต่อ ไม่มีคำขอใหม่ไปเซิร์ฟเวอร์ สิทธิ์ลดครั้งเดียว · บันทึกรูปจากจอกางต้องเป็น 1080×1920 เหมือนโทรศัพท์ปกติ
- [ ] **Step 6: Commit** — `Show the card and the full reading side by side`

---

### Task 11: นำทางแบบรายการคู่รายละเอียด

**Files:**
- Create: `NAV/ListDetailScene.kt`
- Modify: `NAV/Navigator.kt`, `NAV/NavigationState.kt`, `APP/App.kt`
- Test: `core/navigation/src/commonTest/kotlin/com/iching/ai/navigation/NavigatorTest.kt`, `ListDetailSceneTest.kt` (โฟลเดอร์เดียวกัน)

**Interfaces:**
- Produces:

```kotlin
/** รายละเอียดที่ผู้ใช้เลือกในแท็บปัจจุบัน เมื่อ stack เป็น [Library, Hexagram] หรือ [Journal, JournalEntry] พอดี */
val NavigationState.openDetail: NavKey?
fun Navigator.openDetail(route: NavKey)          // ตัด stack เหลือรายการ แล้วใส่ route
fun Navigator.clearDetail()                      // กลับไปเหลือรายการ; ไม่ทำอะไรถ้าไม่มี openDetail
fun Navigator.goBack(twoPanes: Boolean = false)
/** การเลือกที่หลุดจากผลลัพธ์หรือไม่; ids = null คือยังโหลดไม่เสร็จ */
fun selectionIsGone(selected: Long?, ids: List<Long>?): Boolean
class ListDetailSceneStrategy(enabled: Boolean) : SceneStrategy<NavKey>
val LocalDetailPane: ProvidableCompositionLocal<(@Composable () -> Unit)?>   // null = ยังไม่ได้เลือก
```

- [ ] **Step 1: เทสต์**

```kotlin
@Test fun choosingAnotherRowReplacesTheDetail()   // openDetail(Hexagram 1), (2) → [Library, Hexagram 2]
@Test fun onAPhoneBackFromDetailShowsTheList()    // goBack() → currentRoute == LibraryRoute
@Test fun onTwoPanesBackLeavesTheTab()            // goBack(twoPanes = true) → topLevelRoute == HomeRoute, Library ยังจำ Hexagram 2
@Test fun hexagramOpenedFromAJournalEntryIsAFullPage()  // [Journal, Entry, Hexagram] → openDetail == null, goBack(true) → Entry
@Test fun pagesPushedFromHomeStillPopOnTwoPanes() // [Home, Daily, Hexagram] → goBack(true) → Daily
@Test fun selectionWaitsForTheList()              // selectionIsGone(5, null) false; (5, [1,2]) true; (5, [5]) false; (null, [1]) false
// ListDetailSceneTest
@Test fun listAloneAndListWithDetailShareOneSceneKey()
@Test fun disabledOrUnrelatedEntriesFallThrough() // → null
@Test fun backFromTheSceneGoesToTheEntriesBeforeTheList() // previousEntries == [Home]
```

- [ ] **Step 2: รัน `./gradlew :core:navigation:allTests` ให้ล้ม เขียน รันให้ผ่าน** Scene มี key เป็น `contentKey` ของรายการ `metadata` เป็นของรายการ (ให้นับเป็นหน้าแท็บ) และ `content` เรียกรายการโดยใส่รายละเอียดผ่าน `LocalDetailPane`
- [ ] **Step 3: ต่อใน `App.kt`** `enabled = mode == BOOK` และส่ง `twoPanes` ค่าเดียวกันให้ `onBack` แถบเมนูแสดงเมื่ออยู่ใน scene นี้และไฮไลต์ `topLevelRoute` `isTabScene()` อ่านจาก `Scene.metadata` การสลับ scene ของแท็บเดียวกันตอนพับใช้ fade ไม่ใช่ push
- [ ] **Step 4: `./gradlew allTests` แล้ว commit** — `Pair each list with its detail on two pages`

---

### Task 12: คัมภีร์และบันทึกชะตา

**Files:**
- Modify: `F/library/LibraryScreens.kt`, `F/journal/JournalScreen.kt`, `F/journal/JournalEntryScreen.kt`, `APP/AppGraph.kt`
- Test: `FoldStateUiTest.kt`

**Interfaces:**
- Consumes: ทุกอย่างจาก Task 11, `BookPanes`
- Produces: `LibraryScreen(..., selectedId: Int?, detail: (@Composable (firstVisible: Int) -> Unit)?)`, `JournalScreen(..., selectedId: Long?, detail: (@Composable (firstVisible: Long) -> Unit)?)` · `HexagramDetailScreen` และ `JournalEntryScreen` รับ `onBack: (() -> Unit)?`

- [ ] **Step 1: เทสต์ที่ต้องล้ม**

```kotlin
@Test fun libraryShowsTheFirstHexagramUntilOneIsChosen()  // กาง → หน้าขวาเป็นกวา ๑ → CLOSED → เห็นรายการ ไม่ใช่รายละเอียด
@Test fun chosenHexagramFollowsTheFold()   // กาง เลือกกวา ๓ → CLOSED → รายละเอียดกวา ๓ → Back → รายการ
@Test fun searchingAwayTheChoiceFallsBackToTheFirstResult()  // เลือกกวา ๓ ค้นหา "1" ให้กวา ๓ หายไป → หน้าขวาเป็นผลลัพธ์แรก
```

- [ ] **Step 2: จัดวาง** Book: รายการในหน้าซ้าย หน้าขวาเป็น `LocalDetailPane` หรือ `detail(firstVisible)` ที่ `AppGraph` สร้างด้วย ViewModel key ต่อ id และ `onBack = null` แถวที่แสดงอยู่พื้น `CinnabarRed` alpha 0.10 พร้อม `selected` ใน semantics `firstVisible` ของบันทึกมาจากแท็บย่อยที่เปิดอยู่
- [ ] **Step 3: ล้างการเลือก** ใช้ `selectionIsGone` ส่ง `null` เมื่อ `LibraryUiState.isLoading` หรือ `JournalUiState.Loading` การแตะแถวเรียก `openDetail` ทุกโหมด
- [ ] **Step 4: กรณีว่าง** ภาพซ้าย ข้อความและปุ่มขวา ทั้งบันทึกว่าง กรองแล้วว่าง และค้นหาไม่เจอ ลบบันทึกที่เปิดอยู่ `onBack` เรียก `clearDetail()` หรือไม่ทำอะไรเมื่อเป็นรายการแรกอัตโนมัติ
- [ ] **Step 5: กวาแบบเต็มหน้า** เมื่อ `HexagramDetailScreen` อยู่ในโหมด BOOK เอง (เปิดจากคำทำนาย) ซ้ายกวา ชื่อ ตรีกราม ขวาตัวบท
- [ ] **Step 6: รันเทสต์ให้ผ่าน เทียบบอร์ด DuoJournal และ FoldLibrary แล้ว commit** — `Read the library and the journal beside their lists`

---

### Task 13: เซียมซี

**Files:**
- Modify: `F/siamsi/SiamSiPickScreen.kt`, `F/siamsi/SiamSiScreen.kt`
- Test: `feature/siamsi/src/commonTest/kotlin/com/iching/ai/feature/siamsi/` (เทสต์เดิม), `FoldStateUiTest.kt`

**Interfaces:**
- Consumes: `CardPageHost(sideBySide)`, `onReadInFull = null`, `BookPanes`, `TabletopPanes`
- Produces: `DrawStep(progress, button, onButton, bottom, notice, aside: @Composable ColumnScope.() -> Unit, content)` โดย `content` คือคำถามกับกระบอก/ไม้ปวย และ `aside` คือผลแต่ละรอบกับกติกา

- [ ] **Step 1: เทสต์** `siamSiDrawStepSurvivesFolding`: ไม้หล่นแล้ว (ขั้น Fallen) จดเลข → CLOSED → OPENED → เลขเดิม ขั้นเดิม
- [ ] **Step 2: เลือกตำรา** Book: ซ้ายชื่อหน้า `pickCaption` และภาพ `ArtPaths.SIAMSI` ขวารายการและปุ่มเริ่ม
- [ ] **Step 3: ขั้นเขย่าและไม้ปวย** Book: ซ้าย `content` ขวาแถบความคืบหน้า `aside` และปุ่ม · Tall: บน `content` ล่าง `aside` กับปุ่มสูง ≥ 72 ใช้ `HoldButton` เดิม · Compact: ลำดับและระยะเดิมทุกจุด · state ของการเขย่าอยู่เหนือจุดแยก
- [ ] **Step 4: ใบเซียมซี** Book: `sideBySide` ซ่อนปุ่มดูฉบับเต็มและ `shareSlip` Back/ปิดใช้ตรรกะเดียวกับ Task 10: เมื่อเห็นทั้งคู่ต้องถามปิด ไม่ย้อนไปการ์ด · Tall: `TallColumn`
- [ ] **Step 5: รันเทสต์ ตรวจด้วยตา แล้ว commit** — `Draw Siam Si across two pages`

---

### Task 14: หน้าที่เหลือ

**Files:**
- Modify: `F/daily/DailyScreen.kt`, `F/year/YearHexagramScreen.kt`, `F/settings/SettingsScreen.kt`, `F/settings/LanguageSettingsScreen.kt`, `F/paywall/PaywallScreen.kt`, `F/onboarding/OnboardingScreen.kt`, `F/onboarding/LanguagePickScreen.kt`

**Interfaces:**
- Consumes: `BookPanes`, `LeadingButton`

- [ ] **Step 1: จัดวางโหมด Book** เนื้อหาเดิมทั้งหมด แค่แบ่งหน้า

| หน้า | ซ้าย | ขวา |
|---|---|---|
| กวาวันนี้ | แถบชื่อ กวา ชื่อ ความหมาย | สัปดาห์ต่อเนื่อง คำตัดสิน ปุ่ม แถวแคมเปญและโปสเตอร์ |
| ดวงปี (ผล) | แถบชื่อ กวาพร้อมตราปี ชื่อ ภาพรวม | สามด้าน คำอวยพร ปุ่ม |
| อื่นๆ | `ProfileHero`, `PremiumCard`, `StatTiles`, `AccountCard` (ผู้ใช้ที่ยังไม่เข้าสู่ระบบ) | รายการตั้งค่า หรือหน้าย่อยพร้อมปุ่มกลับไปรายการในหน้าขวา |
| Premium | ปุ่มปิด ภาพ ชื่อ สิทธิประโยชน์ | แพ็กเกจ ปุ่มซื้อ เหรียญ กู้คืน เงื่อนไข |
| ใช้งานครั้งแรก / คู่มือ | ภาพของขั้นนั้น | ข้อความ ขีดบอกหน้า ปุ่ม |
| ภาษา (ครั้งแรก และในตั้งค่า) | ชื่อหน้า | ตัวเลือก |

- [ ] **Step 2: ข้อควรระวัง** ปุ่มกลับของหน้าย่อยในตั้งค่าอยู่ในหน้าขวาเสมอ ไม่ย้ายไปช่องข้าง เพราะแถบเมนูยังอยู่ · `PremiumCard` เลิกใช้ `pullUp` ในโหมด Book · onboarding แชร์ `PagerState` ตัวเดียวทั้งสองหน้า การปัดและ Back ยังทำงาน · Premium คงลำดับและข้อความราคากับเงื่อนไขทุกคำ
- [ ] **Step 3: ตรวจ** ทุกหน้าบนสองอุปกรณ์ พับระหว่างหน้าย่อยตั้งค่าและขั้นที่สองของคู่มือแล้วอยู่ที่เดิม
- [ ] **Step 4: `./gradlew allTests` แล้ว commit** — `Lay out the remaining pages across two pages`

---

### Task 15: ตรวจรวมก่อนส่ง

**Files:**
- Modify: `docs/superpowers/specs/2026-12-14-foldable-baseline/README.md` (ตารางผล)

- [ ] **Step 1: เทสต์ทั้งหมด** — `./gradlew allTests testDebugUnitTest` และ `./gradlew :androidApp:connectedDebugAndroidTest` บน `Fold_4_3` และ `Pixel_10_Pro_XL` Expected: ผ่าน (เทสต์พับจอถูกข้ามบน Pixel)
- [ ] **Step 2: ไล่สเปกหัวข้อ 10** ทุกช่องบน Duo และ `Fold_4_3` และทุกแถวในหัวข้อ 8 จดผลจริงรายข้อ รวมข้อที่ไม่ผ่านหรือทดสอบไม่ได้
- [ ] **Step 3: โฆษณาและการซื้อ** พับจอขณะโฆษณาทดสอบและหน้าซื้อของ Test Store เปิดอยู่: ได้ผลครั้งเดียว ถ้า Duo simulator เปิดไม่ได้ ให้จดว่ายังไม่ได้ทดสอบ
- [ ] **Step 4: โทรศัพท์ปกติ** ถ่ายภาพชุด (ค) ซ้ำและเทียบกับ Task 1 ต้องไม่ต่าง นอกจากเวลาและเนื้อหารายวัน
- [ ] **Step 5: สรุปให้เจ้าของ** พร้อมภาพก่อน/หลัง แจ้งว่าการเขย่าและการสั่นยังต้องลองบนเครื่องจริง แล้ว commit ตารางผล — `Record the foldable checks`
