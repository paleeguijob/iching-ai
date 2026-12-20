# ไหว้ขอพร: คำอ่านและช่วงรอสมหวัง Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** ทำคำอ่านของพิธีไหว้ขอพรให้คุ้มเหรียญ ให้ติ๊กสิ่งที่ควรทำได้ เตือนเบา ๆ หนึ่งครั้งในวันที่ ๗ และแก้บั๊กที่พบก่อนเปิดใช้

**Architecture:** กติกาทั้งหมด (แยกหัวข้อ ติ๊ก เวลาเตือน สถานะพิธี) เป็น pure Kotlin ใน `core/domain/wish` · ติ๊กเก็บใน `WishInfo.tasksDone` ลงเครื่องก่อนแล้วส่งผ่าน endpoint เดิม · หน้าพิธีกับบันทึกชะตาใช้การ์ดคำอ่านและรายการติ๊กชุดเดียวกันจาก `core/oracle`

**Tech Stack:** Kotlin Multiplatform, Compose, Room, Koin, kotlin.test, Compose UI test บน iOS simulator, Firebase Functions (TypeScript, node:test)

**Spec:** `docs/superpowers/specs/2026-12-20-wish-waiting-design.md` · mockup `.superpowers/brainstorm/wish-b/index.html` (เก็บในเครื่อง)

## Global Constraints

- ไม่เปลี่ยนราคา โควตา prompt หรือโมเดล · ไม่แตะ `/divine` · ไม่เพิ่ม endpoint, index หรือการเรียก AI · ใช้สวิตช์ `wishEnabled` เดิม
- ตัวคำขอ คำมั่น และสิ่งที่ควรทำ ห้ามอยู่ในแจ้งเตือน การ์ดแชร์ หรือ Analytics
- ห้ามข้อความที่ทำให้เข้าใจว่าทำครบแล้วจะสมหวัง · ห้ามคำว่า "เพื่อความบันเทิง" และห้ามเพิ่มป้าย AI (บรรทัด `aiNote` เดิมคงไว้)
- ข้อความไทยใช้ตามแผนนี้ตรงตัวอักษร ทุกข้อความมีอังกฤษคู่กัน · ตัวเลขในข้อความไทยผ่าน `formatNumber` · ฟีเจอร์ยังแสดงเฉพาะภาษาไทย
- ใช้ `ZenColors`, `ZenSpacing` และปุ่ม/การ์ดเดิม · ข้อความเล็กใช้ `InkSoft` ไม่ใช้ `InkFaint` · จุดกดอย่างน้อย 48 dp
- 360×800 dp ฟอนต์ 1.3 ต้องไม่มีข้อความถูกตัด
- คำสั่ง `./gradlew` รันใน `frontend/` · ไม่รันชุด release · ห้าม deploy หรือ push โดยไม่ถามเจ้าของ
- ทุก commit จบด้วย `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`

## Review Focus

1. ข้อที่ควรทำมีตัวเลขอยู่ข้างใน ("ทบทวน ๓ เดือน") ต้องไม่แตกเป็นข้อใหม่ ไม่งั้นติ๊กผิดข้อ → Task 2
2. ติ๊กสองข้อเร็ว ๆ ต้องเก็บครบทั้งสอง และเซิร์ฟเวอร์ได้ค่าล่าสุด → Task 4
3. ลบคำขอ หรือออกจากบัญชี แล้วต้องไม่มีแจ้งเตือนของคำขอนั้นตามมา → Task 5
4. ระบบปิดแอปหลังนักพรตอ่านจบ กลับมาแล้วตัวเลือกเตือนต้องตรงกับที่ตั้งไว้ ไม่ขึ้น "ไม่ต้องเตือน" → Task 9
5. เปิดคำขอจากบันทึกที่ถูกลบไปแล้ว ต้องไม่ค้างหน้าว่าง → Task 9

## File Structure

| ไฟล์ | หน้าที่ |
|---|---|
| `core/domain/.../domain/wish/WishRite.kt` | คำมั่นว่าง สถานะ "รับพรแล้ว" เก็บ/คืนพิธี |
| `core/domain/.../domain/wish/WishSections.kt` | แยกหัวข้อทั้งตอนจบและระหว่างสตรีม |
| `core/domain/.../domain/wish/WishTasks.kt` (ใหม่) | ติ๊ก นับ และวันที่ของคำขอ |
| `core/domain/.../domain/wish/{WishLifecycle,WishReminders}.kt` | บันทึกแบบไม่ชนกัน และเตือนวันที่ ๗ |
| `core/data/.../{journal/JournalDatabase,api/ApiDtos,api/HttpOracleApi}.kt` | คอลัมน์ `wishTasksDone` และการส่งค่า |
| `core/oracle/.../oracle/WishReadingSections.kt` | การ์ดคำอ่าน ใช้ทั้งระหว่างอ่าน อ่านจบ และบันทึกชะตา |
| `core/oracle/.../oracle/WishTaskList.kt` (ใหม่) | รายการติ๊ก |
| `feature/wish/.../WishSounds.kt` (ใหม่) | ช่องส่งเสียงจาก ViewModel |
| `feature/wish/.../ThanksBurner.kt` (ใหม่) | กระถางธูปหน้าแก้บน |
| `feature/journal/.../WishJournalDetail.kt` (ใหม่) | หน้ารายละเอียดคำขอ ย้ายออกจาก `JournalEntryScreen.kt` |

ย่อ path: `.../` = `src/commonMain/kotlin/com/iching/ai/` และเทสต์อยู่ใน `src/commonTest/` ของโมดูลเดียวกัน

---

### Task 1: แก้กติกาพิธี

**Files:**
- Modify: `core/domain/.../domain/wish/{Wish,WishRite}.kt`, `feature/wish/.../{WishScreen,WishViewModel,FulfilledViewModel}.kt`, `feature/journal/.../JournalEntryScreen.kt`
- Test: `WishRiteTest.kt`, `WishLifecycleTest.kt` (domain), `WishViewModelTest.kt`, `FulfilledViewModelTest.kt`

**Interfaces — Produces:**
```kotlin
// WishRite: ฟิลด์ใหม่ blessed: Boolean = false
fun receiveBlessing(): WishRite          // เฉพาะ ACCEPTED → blessed = true
fun backToWish(): WishRite               // ACCEPTED หรือ CAST → step WISH, blessed = false
val WishRite.page: RiteStep              // ACCEPTED && !blessed → PUA, นอกนั้น step
val WishInfo.keptVow: WishVow?           // OTHER ที่ vowText ว่าง → null
// WishViewModel
fun receiveBlessing()
```

- [ ] **Step 1: เขียนเทสต์**
```kotlin
@Test fun anEmptyOtherVowIsNoVow() {
    val r = WishRite(step = RiteStep.WISH).submitWish("ขอ", WishVow.OTHER, "  ")
    assertNull(r.vow); assertNull(r.vowText)
}
@Test fun everySakIsShownBeforeTheBlessing() {
    val first = WishRite(step = RiteStep.PUA).toss(PuaResult.SAK)
    assertEquals(RiteStep.PUA, first.page)
    assertEquals(RiteStep.ACCEPTED, first.receiveBlessing().page)
    val again = first.receiveBlessing().startCast().backToWish().submitWish("ขอใหม่", null, null).toss(PuaResult.SAK)
    assertEquals(RiteStep.PUA, again.page)
}
@Test fun anOldBlankOtherVowReadsAsNone() { // info() ของ WishLifecycleTest
    assertNull(info(WishStatus.READ).copy(vow = WishVow.OTHER, vowText = null).keptVow)
    assertEquals(WishVow.OTHER, info(WishStatus.READ).copy(vow = WishVow.OTHER, vowText = "สร้างศาลา").keptVow)
}
```
และใน `FulfilledViewModelTest`: แถวที่ `vow = OTHER, vowText = null` ให้ `state.value!!.vow == null`
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:domain:jvmTest :feature:wish:testAndroidHostTest` → FAIL unresolved `page`
- [ ] **Step 3: เขียน** · `WishViewModel` ใช้ `backToWish()` ตอนได้ข้อความดูแลใจ · `WishScreen` ลบ `blessed` แบบ `rememberSaveable` แล้วใช้ `rite.page` กับ `viewModel.receiveBlessing()` · หน้าบันทึกและแก้บนใช้ `keptVow`
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม → PASS
- [ ] **Step 5: Commit** · `Show every sak before the blessing and treat a blank vow as none`

### Task 2: แยกหัวข้อระหว่างสตรีม

**Files:**
- Modify: `core/domain/.../domain/wish/WishSections.kt`
- Test: `WishSectionsTest.kt`

**Interfaces — Produces:**
```kotlin
enum class WishPart { PATH, TIMING, ACTIONS, CAUTION, REFERENCE }
/** ข้อความที่มาถึงแล้วของแต่ละหัวข้อ เรียงตาม WishPart; หัวข้อสุดท้ายในรายการคือหัวข้อที่กำลังอ่าน */
data class WishStream(val parts: List<String>)
fun streamWishSections(text: String): WishStream?  // null = ไม่ได้เขียนตามรูปแบบ
fun splitWishActions(text: String): List<String>
fun wishTextWithoutMarkers(text: String): String
```

กติกา:
- หาง: ถ้าข้อความตั้งแต่ `[` ตัวสุดท้ายเป็นส่วนต้นของป้ายใดป้ายหนึ่ง ให้ตัดออกก่อน
- `streamWishSections`: ข้อความว่าง (หลังตัดหาง) → `WishStream(emptyList())` · ไม่ขึ้นต้นด้วยป้ายแรก หรือป้ายข้าม/สลับลำดับ → null
- `splitWishActions`: รับเลข n เป็นจุดเริ่มข้อเฉพาะเมื่อเป็นเลขถัดไปที่รออยู่ (เริ่มจาก ๑) · ถ้ามีเลขที่ต้นบรรทัดเรียงกันตั้งแต่ ๒ ตัว ให้ใช้เฉพาะเลขที่ต้นบรรทัด · ไม่พบ → ข้อเดียว · `parseWishSections` เรียกฟังก์ชันนี้
- `wishTextWithoutMarkers`: ตัดหาง แล้วเปลี่ยน `[ชื่อป้าย]` และช่องว่างที่ตามมาเป็น `ชื่อป้าย` กับขึ้นบรรทัดใหม่หนึ่งครั้ง

- [ ] **Step 1: เขียนเทสต์** (`sample` มีอยู่แล้ว)
```kotlin
@Test fun noCutOfTheStreamEverShowsAMarker() {
    for (cut in 0..sample.length) {
        val s = assertNotNull(streamWishSections(sample.take(cut)), "cut at $cut")
        assertTrue(s.parts.none { '[' in it || ']' in it }, "cut at $cut: ${s.parts}")
    }
    assertEquals(5, streamWishSections(sample)!!.parts.size)
}
@Test fun theStreamFillsTheSectionBeingRead() {
    assertEquals(listOf("คำขอนี้มีทาง"), streamWishSections("[ทางของคำขอ] คำขอนี้มีทาง [จังห")!!.parts)
    assertEquals(listOf("มีทาง", ""), streamWishSections("[ทางของคำขอ] มีทาง\n[จังหวะเวลา]")!!.parts)
}
@Test fun aStreamWithoutTheFormatIsShownWhole() {
    assertNull(streamWishSections("คำขอนี้มีทาง"))
    assertNull(streamWishSections("[ทางของคำขอ] ก [สิ่งที่ควรทำ] ข"))
    assertEquals("ทางของคำขอ\nก สิ่งที่ควรทำ\nข", wishTextWithoutMarkers("[ทางของคำขอ] ก [สิ่งที่ควรทำ] ข [อ้าง"))
}
@Test fun aNumberInsideATaskDoesNotStartANewOne() {
    assertEquals(listOf("ทบทวนงาน ๓ เดือน", "คุยกับหัวหน้า ๒ ครั้ง", "พัก"), splitWishActions("๑ ทบทวนงาน ๓ เดือน\n๒ คุยกับหัวหน้า ๒ ครั้ง\n๓ พัก"))
    assertEquals(listOf("ทบทวนงาน ๓ เดือน", "พัก"), splitWishActions("๑ ทบทวนงาน ๓ เดือน ๒ พัก"))
}
```
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:domain:jvmTest --tests '*WishSectionsTest*'`
- [ ] **Step 3: เขียนทั้งสามฟังก์ชัน** และคงพฤติกรรมเดิมของ `parseWishSections`
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม → PASS รวมเทสต์เดิม
- [ ] **Step 5: Commit** · `Split the sage's reading while it is still being written`

### Task 3: เซิร์ฟเวอร์รับข้อที่ติ๊ก

**Files:**
- Modify: `backend/functions/src/core/{contracts,api}.ts`
- Test: `backend/functions/test/api.test.ts`

**Interfaces — Produces:** `WishInfo.tasksDone?: number[]` · `POST /readings/{id}/outcome` รับ `tasksDone` คู่กับ `wishStatus` · `/readings` คืนค่าใน `wish.tasksDone`

- [ ] **Step 1: เขียนเทสต์** ต่อจาก "keeps the wish's status through the outcome route"
```ts
it("keeps the ticked tasks, and leaves them alone for an app that sends none", async () => {
  giveCoins(5);
  const id = ((await cast()).payload as { readingId: string }).readingId;
  await read(id);
  const post = async (extra: object) => {
    const res = new FakeRes();
    await handle(req("POST", `/readings/${id}/outcome`, { wishStatus: "read", ...extra }), res);
    return res.code;
  };
  assert.equal(await post({ tasksDone: [2, 0, 2] }), 200);
  assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
  assert.equal(await post({}), 200);
  assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
  for (const bad of [[9], [-1], [1.5], ["1"], "0", null]) assert.equal(await post({ tasksDone: bad }), 400);
  assert.deepEqual(stored(id).wish!.tasksDone, [0, 2]);
  assert.equal(await post({ tasksDone: [] }), 200);
  assert.deepEqual(stored(id).wish!.tasksDone, []);
});
```
- [ ] **Step 2: รันให้ fail** · ใน `backend/functions`: `npm test`
- [ ] **Step 3: เขียนใน `wishOutcome`** · ตรวจก่อนเขียนลง store · เลขเต็ม 0–8 ตัดซ้ำ เรียงน้อยไปมาก · ไม่มี key → ไม่ใส่ฟิลด์ใหม่ในแถวที่ไม่เคยมี (Firestore ไม่รับ `undefined`)
- [ ] **Step 4: รันให้ผ่าน** · `npm test && npx tsc -p tsconfig.json --noEmit` → 0 fail
- [ ] **Step 5: Commit** · `Let a wish remember which tasks are done`

### Task 4: เก็บและซิงก์ข้อที่ติ๊กในแอป

**Files:**
- Create: `core/domain/.../domain/wish/WishTasks.kt`, เทสต์ `WishTasksTest.kt`
- Modify: `core/domain/.../{domain/wish/Wish,domain/wish/WishLifecycle,domain/repository/Repositories}.kt`, `core/data/.../{journal/JournalDatabase,di/DataModule,api/ApiDtos,api/HttpOracleApi}.kt`, `core/testing/.../session/SessionFakes.kt`, `composeApp/.../di/AppModule.kt`
- Test: `WishLifecycleTest.kt`, `JournalMigrationTest.kt`, `RoomJournalRepositoryTest.kt`, `WishApiTest.kt`

**Interfaces — Produces:**
```kotlin
// WishInfo: ฟิลด์ท้ายสุด tasksDone: Set<Int> = emptySet()
fun WishInfo.toggleTask(index: Int): WishInfo             // เฉพาะ READ, สถานะอื่นคืนค่าเดิม
data class WishTasks(val actions: List<String>, val done: Set<Int>) { val count: Int; val allDone: Boolean }
fun wishTasks(reading: Reading): WishTasks?               // null เมื่อแยกหัวข้อไม่ได้; done ตัด index ที่เกินจำนวนข้อ
fun wishDay(fromMillis: Long, toMillis: Long): Int        // จำนวนวันปฏิทินไทยที่ผ่านไป ไม่ต่ำกว่า 0
suspend fun OracleApi.saveWishStatus(readingId: String, status: WishStatus, remindAtMillis: Long?, tasksDone: Set<Int>? = null) // null = ไม่ส่ง
class SaveWishStatusUseCase(journal: JournalRepository, saveOnServer: suspend (String, WishInfo) -> Unit)
val MIGRATION_10_11
// FakeApi: val wishTasks = mutableListOf<Set<Int>?>() เพิ่มทุกครั้งที่เรียก saveWishStatus
```

- [ ] **Step 1: เขียนเทสต์**
```kotlin
// WishTasksTest (row = Reading สถานะ READ ที่ interpretation เป็น sample ๓ ข้อ)
@Test fun tickingAndUnticking() {
    val w = row.wish!!
    assertEquals(setOf(1), w.toggleTask(1).tasksDone)
    assertEquals(emptySet(), w.toggleTask(1).toggleTask(1).tasksDone)
    assertEquals(emptySet(), w.copy(status = WishStatus.THANKED).toggleTask(1).tasksDone)
}
@Test fun onlyTasksTheSageWroteAreCounted() {
    val t = wishTasks(row.copy(wish = row.wish!!.copy(tasksDone = setOf(0, 7))))!!
    assertEquals(3 to 1, t.actions.size to t.count); assertFalse(t.allDone)
    assertNull(wishTasks(row.copy(interpretation = "ไม่มีป้าย")))
}
@Test fun daysAreCountedByTheThaiCalendar() {
    val read = Instant.parse("2027-01-28T15:00:00Z").toEpochMilliseconds() // 22:00
    assertEquals(0, wishDay(read, read + 3_600_000))
    assertEquals(1, wishDay(read, read + 3 * 3_600_000))
}
// WishLifecycleTest
@Test fun twoQuickTicksAreBothKept() = runTest {
    val sent = mutableListOf<Set<Int>>()
    val save = SaveWishStatusUseCase(journal) { _, w -> delay(100); sent += w.tasksDone }
    listOf(0, 2).map { i -> launch { save(1) { it.toggleTask(i) } } }.joinAll()
    assertEquals(setOf(0, 2), journal.get(1)!!.wish!!.tasksDone)
    assertEquals(setOf(0, 2), sent.last())
}
// JournalMigrationTest
@Test fun migration10To11AddsTheTickedTasks() {
    val connection = RecordingConnection()
    MIGRATION_10_11.migrate(connection)
    assertEquals(10 to 11, MIGRATION_10_11.startVersion to MIGRATION_10_11.endVersion)
    assertEquals(listOf("ALTER TABLE readings ADD COLUMN wishTasksDone TEXT"), connection.executed)
}
// RoomJournalRepositoryTest: setOf(2, 0) ↔ คอลัมน์ "0,2" · emptySet ↔ null · คอลัมน์ null → emptySet
// WishApiTest: saveWishStatus("w9", READ, 1234L, setOf(2, 0)) ส่ง [0,2] · ไม่ส่ง tasksDone → ไม่มี key
//              อ่าน "tasksDone":[0,2] → setOf(0, 2) · ไม่มี key → emptySet
```
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:domain:jvmTest :core:data:testAndroidHostTest`
- [ ] **Step 3: เขียน**
  - `SaveWishStatusUseCase` ใช้ `Mutex` สองตัว: ตัวแรกคลุมอ่าน-แก้-บันทึกในเครื่อง ตัวที่สองคลุมการส่ง และอ่านแถวล่าสุดอีกครั้งก่อนส่ง · ใน Koin เปลี่ยน `factory` เป็น `single` ไม่งั้นแต่ละหน้ามี lock คนละตัว
  - ฐานข้อมูล `version = 11` ลงทะเบียน migration ใน `DataModule.kt`
  - commit schema ใหม่ `11.json` ที่ Room สร้างใน `core/data` ไปด้วย
  - แก้เทสต์เดิมของ `SaveWishStatusUseCase` ใน `WishLifecycleTest` ให้รับ `(String, WishInfo)`
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม และ `./gradlew :feature:wish:testAndroidHostTest :feature:journal:testAndroidHostTest` → PASS
- [ ] **Step 5: Commit** · `Keep the ticked tasks of a wish on the device and the server`

### Task 5: เตือนวันที่ ๗

**Files:**
- Modify: `core/domain/.../domain/wish/WishReminders.kt`, `core/strings/.../ui/strings/WishStrings.kt`, `core/session/.../session/AppSession.kt`, `feature/journal/.../JournalViewModels.kt`, `composeApp/.../di/AppModule.kt`
- Test: `WishRemindersTest.kt`, `WishStringsTest.kt`, `AppSessionTest.kt`, เทสต์ ViewModel ของ journal

**Interfaces — Produces:**
```kotlin
const val WISH_WEEK_DAYS = 7
fun wishWeekAt(readAtMillis: Long): Long                  // วันที่ ๗ หลังอ่านจบ 09:00 เวลาไทย
fun wishWeekNudge(reading: Reading): Long?                // เวลา หรือ null ถ้าขาดเงื่อนไข 1, 2, 4 ของสเปกข้อ 6
class WishReminders(alarms, enabled, text, weekText: (WishCategory, Int) -> Pair<String, String>, now)
// schedule() ดูแลทั้งสองการเตือน, cancel(key) ยกเลิกทั้งสอง; รหัสวันที่ ๗ คือ "$key-week"
suspend fun WishReminders.cancelAll(all: List<Reading>)
// AppSession: beforeJournalCleared: suspend () -> Unit = {}   เรียกก่อน journal.clear() ทั้ง signOut และ deleteAccount
// JournalViewModel และ JournalEntryViewModel: forget: (String) -> Unit = {}   เรียกด้วย serverId เมื่อลบคำขอ
// WishStrings
fun weekTitle(category: WishCategory): String  // "ครบ ๗ วันของคำขอเรื่อง{หมวด}" / "7 days since your wish about {category}"
fun weekBody(tasks: Int): String // "นักพรตฝากสิ่งที่ควรทำไว้ {n} ข้อ ท่านได้ลงมือข้อไหนแล้วบ้าง" / "The sage left you {n} things to do. Which have you started?"
// remindersSettingSubtitle → "ถามถึงสิ่งที่ควรทำเมื่อครบ ๗ วัน และถามผลเมื่อถึงเวลาที่ท่านเลือกไว้"
//                          / "Asks about your tasks after 7 days, and about the outcome when you chose"
```

- [ ] **Step 1: เขียนเทสต์** (`taskRow(...)` = `wishRow` ที่ `interpretation` มีครบห้าป้ายและ ๓ ข้อ, `readAt = 0`, `remindAt = 30 * DAY`)
```kotlin
@Test fun theSeventhDayAtNineInThailand() = assertEquals(
    Instant.parse("2027-02-04T02:00:00Z").toEpochMilliseconds(),
    wishWeekAt(Instant.parse("2027-01-28T15:00:00Z").toEpochMilliseconds()))
@Test fun aReadWishGetsBothReminders() = runTest {
    reminders().schedule(taskRow(4))
    assertEquals(listOf("w4", "w4-week"), alarms.scheduled.map { it[0] })
    assertEquals(wishWeekAt(0), alarms.scheduled[1][2])
}
@Test fun theWeekNudgeNeedsEveryCondition() = runTest {
    val w = taskRow(4).wish!!
    val none = listOf(
        taskRow(4).copy(wish = w.copy(remindAtMillis = null)),
        taskRow(4).copy(wish = w.copy(tasksDone = setOf(0, 1, 2))),
        taskRow(4).copy(wish = w.copy(status = WishStatus.FULFILLED)),
        taskRow(4).copy(wish = w.copy(readAtMillis = null)),
        taskRow(4).copy(interpretation = "ไม่มีป้าย"),
    )
    none.forEach { reminders().schedule(it) }
    reminders(now = wishWeekAt(0)).schedule(taskRow(4))
    enabled = false
    reminders().schedule(taskRow(4))
    assertTrue(alarms.scheduled.none { it[0] == "w4-week" })
    assertEquals(none.size + 2, alarms.cancelled.count { it == "w4-week" })
}
@Test fun notYetDoesNotBringTheWeekNudgeBack() = assertEquals(wishWeekAt(0), wishWeekNudge(taskRow(4).let { it.copy(wish = it.wish!!.notYet(20 * DAY)) }))
@Test fun aDeletedWishIsForgottenTwice() { reminders().cancel("w4"); assertEquals(listOf("w4", "w4-week"), alarms.cancelled) }
```
`WishStringsTest`: ทั้งสองข้อความตรงตัวอักษรสำหรับ `WORK` และ 3 · `AppSessionTest`: `beforeJournalCleared` ถูกเรียกขณะบันทึกยังอยู่ ทั้งสองทาง · journal: ลบคำขอแล้ว `forget` ได้ `serverId`, ลบรายการที่ไม่ใช่คำขอไม่เรียก
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:domain:jvmTest :core:strings:testAndroidHostTest :core:session:testAndroidHostTest :feature:journal:testAndroidHostTest`
- [ ] **Step 3: เขียน** · `wishRemindAt` และ `wishWeekAt` ใช้ตัวคำนวณเวลาเดียวกัน · แก้เทสต์เดิมที่นับ `cancelled` ให้กรองรหัสเดือน · ต่อ `FulfilledViewModel(remind = …)` ใน `AppModule.kt` ซึ่งตอนนี้ยังไม่ได้ต่อ · ฝั่ง Android และ iOS ใช้รหัสที่ส่งให้ตรง ๆ อยู่แล้ว ไม่ต้องแก้
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม และ `./gradlew :composeApp:testAndroidHostTest` → PASS
- [ ] **Step 5: Commit** · `Ask once, on the seventh day, which tasks were started`

### Task 6: การ์ดคำอ่านและรายการติ๊ก

**Files:**
- Create: `core/oracle/.../oracle/WishTaskList.kt`, `core/oracle/src/iosTest/.../oracle/WishReadingSectionsUiTest.kt`
- Modify: `core/oracle/.../oracle/WishReadingSections.kt`, `core/strings/.../WishStrings.kt`, `core/oracle/build.gradle.kts` (เพิ่ม `iosTest` + `libs.compose.uiTest` ถ้ายังไม่มี)

**Interfaces — Produces:**
```kotlin
@Composable fun WishReadingSections(text: String, streaming: Boolean = false, done: Set<Int> = emptySet(), onToggle: ((Int) -> Unit)? = null)
@Composable fun WishTaskList(actions: List<String>, done: Set<Int>, onToggle: ((Int) -> Unit)?) // null = ดูอย่างเดียว
// WishStrings
val tasksHint: String // "ติ๊กเมื่อลงมือแล้ว กลับมาติ๊กทีหลังได้ในบันทึกชะตา" / "Tick each one once you start. You can come back to it in your journal."
```

- [ ] **Step 1: เขียน UI test** (360 dp ฟอนต์ 1.3 ตามแบบ `PuaScreenUiTest`)
  - `aHalfWrittenReadingShowsNoMarker`: `streaming = true`, text `"[ทางของคำขอ] มีทาง [จังห"` → มี "มีทาง", มีชื่อหัวข้อครบ ๔ การ์ด, ไม่มี node ที่มี `[`
  - `aTaskIsACheckbox`: แตะข้อ ๒ → `onToggle(1)` · node มี `Role.Checkbox`, `assertIsOff` แล้ว `assertIsOn` เมื่อ `done = setOf(1)` · สูงอย่างน้อย 48 dp
  - `aClosedWishShowsItsTicksButTakesNone`: `onToggle = null` → `assertIsOn` และไม่มี click action
  - `aReadingWithoutItsHeadingsIsOneCard`: ข้อความไม่มีป้าย → แสดงครบ ไม่มี checkbox
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:oracle:iosSimulatorArm64Test --tests '*WishReadingSectionsUiTest*'`
- [ ] **Step 3: เขียน**
  - การ์ดสี่ใบอยู่ใน composition เดียวกันทั้งตอนสตรีมและตอนจบ เพื่อไม่ให้ตำแหน่งกระโดด · หัวข้อที่ยังไม่ถึงแสดงชื่อด้วย alpha 0.45
  - หัวข้อที่กำลังอ่านใช้ `TypewriterText` · ระหว่างสตรีมหัวข้อ ACTIONS แสดงเป็นข้อความตามข้อ ยังไม่มีช่องติ๊ก
  - บรรทัดอ้างอิงขึ้นเมื่ออ่านจบเท่านั้น · ไม่ใส่ `liveRegion` กับข้อความที่สตรีม
  - ช่องติ๊กทั้งแถวเป็น `toggleable` เครื่องหมายใช้ `BambooDeep`
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม → PASS
- [ ] **Step 5: Commit** · `Write the sage's reading straight into its cards, with tasks to tick`

### Task 7: จอจ่ายเหรียญและจอคำอ่าน (จอ 5–7)

**Files:**
- Modify: `feature/wish/.../{WishCastStep,WishPayCard,WishReadingContent,WishViewModel}.kt`, `core/strings/.../WishStrings.kt`, `composeApp/.../di/AppModule.kt`, `feature/wish/build.gradle.kts` (iosTest เหมือน `feature/siamsi`)
- Test: `WishViewModelTest.kt`, `feature/wish/src/iosTest/.../WishReadingUiTest.kt` (ใหม่)

**Interfaces:**
- Consumes: `WishReadingSections` (6), `toggleTask`, `SaveWishStatusUseCase`, `wishDay` (4)
- Produces:
```kotlin
// WishReadingUi: tasksDone: Set<Int> = emptySet()
// WishViewModel: พารามิเตอร์ saveStatus: suspend (Long, (WishInfo) -> WishInfo) -> Reading?
fun toggleTask(index: Int)
fun wishTaskEvent(saved: Reading, index: Int, now: Long): Pair<String, Map<String, String>> // ใน WishTasks.kt
// "wish_task" {done, count, total, days = wishDay(readAt, now)}
```

ข้อความ (ไทย / อังกฤษ):

| key | ไทย | อังกฤษ |
|---|---|---|
| `castLead(category)` | กวาของคำขอ · {หมวด} | Your wish's hexagram · {category} |
| `castChanging(lines)` | เส้นสีทองคือเส้นแปรที่ {๓ ๕} | The gold lines are changing: {3, 5} |
| `payTitle` | นักพรตจะอ่านกวานี้\nให้ตรงกับคำขอของท่าน | The sage will read this hexagram\nfor your wish |
| `payIncludes: List<String>` | ทางของคำขอ และจังหวะเวลา · สิ่งที่ควรทำ ๓ ข้อ ติ๊กติดตามได้ · สิ่งที่ต้องระวัง | The path of your wish, and its timing · Three things to do, with ticks to keep track · What to be careful of |
| `reading` | นักพรตกำลังอ่านคำขอของท่าน | The sage is reading your wish |
| `remindTitle` | ถามผลคำขอเมื่อครบ | Ask how it went after |
| `weekNote` | อีก ๗ วันจะถามเบา ๆ หนึ่งครั้งว่าลงมือข้อไหนแล้ว | In 7 days we'll ask once which tasks you have started |

ลบ `payTeaser`, `castTitle` และ `castSub` เมื่อไม่มีผู้ใช้

- [ ] **Step 1: เขียนเทสต์ ViewModel** (`paying()` มี `saveStatus` ที่อ่าน/เขียน `saved`)
```kotlin
@Test fun tickingATaskIsKeptSentAndCountedWithoutItsWords() {
    val vm = read(sampleReading) // เดินพิธีจนอ่านจบ
    vm.toggleTask(1); scheduler.advanceUntilIdle()
    assertEquals(setOf(1), vm.reading.value.tasksDone)
    assertEquals(setOf(1), saved.values.single().wish!!.tasksDone)
    assertEquals(setOf(1), reminded.last().wish!!.tasksDone)
    assertEquals("wish_task" to mapOf("done" to "true", "count" to "1", "total" to "3", "days" to "0"), logged.last())
}
@Test fun changingTheReminderKeepsTheTicks() // ติ๊ก 0 แล้ว setReminder(3) → tasksDone == setOf(0) และ remindAt เป็น ๓ เดือน
```
- [ ] **Step 2: เขียน UI test** 360×800 dp ฟอนต์ 1.3: จอ 5 เห็นปุ่มจ่ายได้โดยเลื่อน ไม่มี `[` และเส้นแปรขึ้นเฉพาะเมื่อมี · จอ 7 ข้อความไม่มีป้าย → ไม่มี checkbox และไม่มี `weekNote` · `reminderMonths = null` → ไม่มี `weekNote`
- [ ] **Step 3: รันให้ fail** · `./gradlew :feature:wish:testAndroidHostTest :feature:wish:iosSimulatorArm64Test`
- [ ] **Step 4: เขียน**
  - จอ 5: การ์ดบนสุด `HexagramFigure(pattern, lines = cast.lines)` กว้าง 84 dp คู่กับ `castLead`, ชื่อกวา (`shortNameTh` + `nameCn`), ความหมาย (ส่วนหลัง " —" ของ `nameTh`), `castChanging` · คำขอยังแสดงใต้การ์ด · การ์ดจ่ายใช้หน้านักพรตแทนข้อความเบลอ · ราคา ข้อผิดพลาด และปุ่มซื้อเหรียญคงเดิม
  - จอ 6: `SAGE_WRITING` 140 dp คู่กับกวา และ `reading` เป็น live region เดียวของหน้า
  - จอ 7: หัวจอมีกวา คำขอ และ `readingMeta` · ปุ่มแชร์มุมบนขวา · การ์ดเตือนขึ้น `reminderSet` ตามเดิมและ `weekNote` เมื่อเลือกเดือนและมีรายการติ๊ก · ถ้าแจ้งเตือนถูกปิดขึ้น `remindBlocked` อย่างเดียว
  - `setReminder` และ `toggleTask` แก้ผ่าน `saveStatus` แล้วอัปเดต `journal` จากผลที่ได้ ไม่เขียนทับด้วยสำเนาเก่า
- [ ] **Step 5: รันให้ผ่าน** · คำสั่งเดิม → PASS · เทียบกับ mockup จอ 5–7 ด้วยภาพจาก emulator
- [ ] **Step 6: Commit** · `Show the hexagram before paying and the sage at work while reading`

### Task 8: บันทึกชะตา (จอ 9–10)

**Files:**
- Create: `feature/journal/.../WishJournalDetail.kt`
- Modify: `feature/journal/.../{JournalEntryScreen,JournalScreen,JournalViewModels}.kt`, `core/oracle/.../oracle/ReadingContent.kt`, `core/strings/.../WishStrings.kt`, `feature/journal/build.gradle.kts` (iosTest เหมือน `feature/siamsi`)
- Test: `JournalWishFilterTest.kt`, `feature/journal/src/iosTest/.../WishJournalDetailUiTest.kt` (ใหม่)

**Interfaces:**
- Consumes: `wishTasks`, `wishDay`, `toggleTask` (4), `WishTaskList` (6), `wishTaskEvent` (7)
- Produces:
```kotlin
// CastSummary: question: String?   null = ไม่แสดงบรรทัดคำถาม
enum class WishDetailBlock { WISH, STATUS, OUTCOME, WAITING, CAST, READ_AGAIN, READING, HEAR_SAGE, THANKS }
fun wishDetailBlocks(wish: WishInfo, now: Long): List<WishDetailBlock>
fun JournalEntryViewModel.toggleTask(index: Int)
// WishStrings
fun waitingProgress(done: Int, total: Int) // "ลงมือแล้ว ๑ จาก ๓" / "1 of 3 started"
fun waitingDay(day: Int, of: Int?)         // "วันที่ ๗ จาก ๓๐" หรือ "วันที่ ๗" / "Day 7 of 30" หรือ "Day 7"
val tasksQuestion // "ท่านลงมือข้อไหนแล้วบ้าง" / "Which have you started?"
fun tasksAllDone(total: Int) // "ท่านลงมือครบทั้ง ๓ ข้อแล้ว ที่เหลือให้เป็นไปตามจังหวะของมัน" / "You have started all 3. Let the rest come in its own time."
val readAgain // "อ่านคำของนักพรตอีกครั้ง" / "Read the sage's words again"
```

| สถานะ | ลำดับ |
|---|---|
| READ ก่อนวันถามผล หรือไม่มีวัน | WISH, WAITING, CAST, READ_AGAIN, OUTCOME |
| READ ถึงวันถามผล | WISH, OUTCOME, WAITING, CAST, READ_AGAIN |
| CAST | WISH, STATUS, CAST, HEAR_SAGE |
| FULFILLED | WISH, STATUS, CAST, READING, THANKS |
| THANKED, WITHDRAWN | WISH, STATUS, CAST, READING |

- [ ] **Step 1: เขียนเทสต์** · `wishDetailBlocks` ครบทุกแถวของตาราง · `wishStatusLabel`: ติ๊ก 1 จาก 3 → "รอสมหวัง · ลงมือแล้ว ๑ จาก ๓", ติ๊ก 0 → "รอสมหวัง", สถานะ ASK ไม่เปลี่ยน · `toggleTask` ใน ViewModel บันทึก เรียก `remind` และ log `wish_task` · `load()` สองครั้ง log `wish_waiting_open {days, count}` ครั้งเดียว และไม่ log เมื่อสถานะไม่ใช่ READ
- [ ] **Step 2: เขียน UI test** · หน้าคำขอไม่มีข้อความ `unspokenQuestion` · ติ๊กครบ ๓ → มี `tasksAllDone(3)` · แตะ `readAgain` → เห็นเนื้อหา "ทางของคำขอ" · คำอ่านที่แยกหัวข้อไม่ได้ → แสดงคำอ่านเต็มแทนการ์ดติ๊ก
- [ ] **Step 3: รันให้ fail** · `./gradlew :feature:journal:testAndroidHostTest :feature:journal:iosSimulatorArm64Test`
- [ ] **Step 4: เขียน**
  - ย้าย `WishJournalDetail` ไปไฟล์ใหม่แล้วจัดตาม `wishDetailBlocks`
  - วัน = `wishDay(readAt, now).coerceAtLeast(1)` · จำนวนเต็ม = `wishDay(readAt, remindAt)` · แถบความคืบหน้าเฉพาะเมื่อมีวันเตือน ไม่เกินเต็ม
  - แถวในรายการมีแถบเล็กใต้สถานะเมื่อติ๊กอย่างน้อยหนึ่งข้อ
  - `READ_AGAIN` เปิด/ปิดในหน้าเดิมด้วย `rememberSaveable` · เมื่อแยกหัวข้อไม่ได้ `WAITING` แสดงเฉพาะวัน และคำอ่านกางไว้เลยไม่มีปุ่ม
  - `SAGE_CHEER` เมื่อติ๊กครบ
- [ ] **Step 5: รันให้ผ่าน** · คำสั่งเดิม → PASS
- [ ] **Step 6: Commit** · `Put the waiting days first on a wish's journal page`

### Task 9: พิธีไม่หายเมื่อระบบปิดแอป

**Files:**
- Modify: `core/domain/.../domain/wish/{WishRite,WishReminders}.kt`, `feature/wish/.../{WishViewModel,WishScreen}.kt`
- Test: `WishRiteTest.kt`, `WishViewModelTest.kt`, `feature/wish/src/iosTest/.../WishRestoreUiTest.kt` (ใหม่)

**Interfaces — Produces:**
```kotlin
fun WishRite.toSaved(): List<String>
fun wishRiteFromSaved(saved: List<String>): WishRite?   // CAST → ACCEPTED พร้อม blessed; ข้อมูลเสีย → null
fun WishInfo.reminderMonths(createdAtMillis: Long): Int? // ย้ายสูตรจาก WishReminders.schedule
// WishViewModel
val journalId: StateFlow<Long?>      // ตั้งเมื่อเสี่ยงกวาและบันทึกแล้ว
val missing: StateFlow<Boolean>      // resume แล้วไม่พบแถว
fun restore(rite: WishRite)          // ใช้เฉพาะเมื่อ ViewModel ยังอยู่ที่ CHOOSE และไม่ได้ resume
```

- [ ] **Step 1: เขียนเทสต์**
```kotlin
@Test fun aRiteSurvivesBeingSaved() {
    val r = WishRite(RiteStep.PUA, WishCategory.LOVE, setOf(Offering.TEA), 3, "ขอ\nสองบรรทัด, มีจุลภาค", WishVow.OTHER, "ถวายส้ม", listOf(PuaResult.LAUGH))
    assertEquals(r, wishRiteFromSaved(r.toSaved()))
    assertEquals(WishRite(), wishRiteFromSaved(WishRite().toSaved()))
    assertNull(wishRiteFromSaved(listOf("x")))
}
@Test fun aCastCutShortGoesBackToTheBlessing() {
    val r = WishRite(step = RiteStep.ACCEPTED).receiveBlessing().startCast()
    assertEquals(RiteStep.ACCEPTED, wishRiteFromSaved(r.toSaved())!!.page)
}
// WishViewModelTest
@Test fun aRestoredRiteGoesOnFromItsStep()      // restore(PUA) แล้ว toss + castNow ได้ PAY
@Test fun restoringNeverOverwritesARiteUnderWay() // choose() แล้ว restore(...) ไม่เปลี่ยนอะไร
@Test fun aReadWishReopensWithItsReminderAndTicks() // resume แถว READ remindAt ๓ เดือน, tasksDone {1} → reminderMonths == 3, tasksDone == setOf(1)
@Test fun aDeletedWishIsMissing()               // resume(404) → missing == true
```
UI test ใช้ `SaveableStateRegistry` แบบใน `PuaScreenUiTest`: ขั้น WISH ที่พิมพ์ไว้แล้ว สร้าง ViewModel ใหม่ → ข้อความยังอยู่ · หลังเสี่ยงกวา สร้างใหม่ → เปิดจาก journalId และ `api.wishCasts.size == 1`
- [ ] **Step 2: รันให้ fail** · `./gradlew :core:domain:jvmTest :feature:wish:testAndroidHostTest :feature:wish:iosSimulatorArm64Test`
- [ ] **Step 3: เขียน** · หน้าจอเก็บ `rite.toSaved()` และ `journalId` ใน `rememberSaveable` · เปิดใหม่: มี `journalId` → `resume` ไม่มี → `restore` · ระหว่าง `resume` ยังไม่เสร็จแสดงพื้นว่างกับแถบบน ไม่ใช่หน้าเลือกเรื่อง · `missing` → `onBack()`
- [ ] **Step 4: รันให้ผ่าน** · คำสั่งเดิม → PASS
- [ ] **Step 5: Commit** · `Bring the wish rite back where the system closed it`

### Task 10: จอพิธี แก้บน และเสียง (จอ 1–4, 11)

**Files:**
- Create: `feature/wish/.../{WishSounds,ThanksBurner}.kt`, `scripts/make_offering_set.py`, `core/resources/src/commonMain/composeResources/files/offering_set.wav`
- Modify: `feature/wish/.../{WishScreen,WishViewModel,FulfilledScreen,FulfilledViewModel,AltarScene}.kt`, `core/platform/.../platform/SoundPlayer.kt`, `core/strings/.../WishStrings.kt`, `composeApp/.../di/AppModule.kt`
- Test: `WishViewModelTest.kt`, `FulfilledViewModelTest.kt`, `WishStringsTest.kt`, `feature/wish/src/iosTest/.../WishRiteUiTest.kt` (ใหม่)

**Interfaces — Produces:**
```kotlin
ZenSound.OFFERING_SET // "files/offering_set.wav"
internal class WishSounds(enabled: StateFlow<Boolean>) { val played: SharedFlow<ZenSound>; fun play(sound: ZenSound) } // ไม่มี replay
// WishViewModel และ FulfilledViewModel: พารามิเตอร์ soundEnabled: Flow<Boolean>, val sounds: SharedFlow<ZenSound>
fun WishViewModel.touchdown()
@Composable internal fun ThanksBurner(lit: Int, modifier: Modifier = Modifier) // 0..3
// WishStrings: puaHeadline, puaMeaning ใช้ตารางจอ 4 ในสเปก และ fun puaTerm(result: PuaResult): String
val vowBlankNote // "ถ้าเว้นว่าง จะถือว่าไม่ได้ให้คำมั่น" / "Left blank, no vow is made"
```
อังกฤษของไม้ปัว: "The gods accept" / "Your wish is in their hands" / "One up, one down: sak" · "No answer yet" / "Say your wish more clearly, then toss again" / "Both up: a laugh" · "The gods do not accept this wish yet" / "Think over what you ask, then toss again" / "Both down: no"

| เหตุการณ์ | เสียง |
|---|---|
| `place` ที่วางได้จริง | `OFFERING_SET` |
| `touchdown` | `PUA_DROP` |
| `tossLine` ที่เริ่มโยนจริง | `COIN_TOSS` |
| `receiveBlessing` · อ่านจบ · `lightThanks` บันทึกแล้ว | `WIND_CHIME` |

- [ ] **Step 1: เขียนเทสต์** · เก็บ `sounds` ตลอดพิธี → ลำดับตรงตาราง · แตะของซ้ำไม่มีเสียงเพิ่ม · `soundEnabled = false` → ไม่มีเสียง · `resume` คำขอที่อ่านแล้วไม่มีเสียง · ข้อความไม้ปัวสามผลตรงสเปก
- [ ] **Step 2: เขียน UI test** 360×800 dp (หักแถบระบบเหลือ 752) ฟอนต์ 1.3: ช่วงเทศกาลเห็นของครบ ๖ ชิ้นโดยไม่เลื่อน แต่ละชิ้นกว้างและสูงอย่างน้อย 48 dp · วันปกติ ๔ ชิ้นมี `top` เท่ากัน · "อธิษฐานในใจ ไม่ต้องพิมพ์" แสดงโดยไม่เลื่อนแม้เลือก "อื่น ๆ" · เลือก "อื่น ๆ" → เห็น `vowBlankNote`
- [ ] **Step 3: รันให้ fail** · `./gradlew :feature:wish:testAndroidHostTest :feature:wish:iosSimulatorArm64Test :core:strings:testAndroidHostTest`
- [ ] **Step 4: เขียนหน้าจอ**
  - จอ 1–2: ถาดเป็นแถวแบ่งเท่ากัน ๔ หรือ ๓×๒ · ความกว้างโต๊ะ = ค่าที่พอดีกับที่เหลือหลังหักหัวข้อและถาด ระหว่าง 55% ถึง 100% ของจอ · ภาพในถาดย่อได้ถึง 40 dp · ยังเลื่อนได้เมื่อจอเล็กกว่านั้น
  - จอ 3: ปุ่มอธิษฐานในใจอยู่ใน `foot` เหนือปุ่มหลัก ลบข้อความ `or`
  - จอ 4: การ์ดสามบรรทัด (หัว ความหมาย `puaTerm`) และ `onTouchdown = viewModel::touchdown`
  - จอ 11: `ThanksBurner` แสดงตั้งแต่ก่อนกด ใช้สัดส่วนกระถางและธูปจาก `AltarLayout` · กดแล้วติดทีละดอก 600 ms รวม 1,800 ms ตาม `THANKS_INCENSE_MILLIS` · ควันขึ้นจากดอกที่ติด
- [ ] **Step 5: สร้างเสียงแตะไม้** · สคริปต์ stdlib แบบ `make_pua_drop.py` เคาะครั้งเดียว ไม่เกิน 0.25 วินาที peak −9 dBFS · `python3 ../scripts/make_offering_set.py core/resources/src/commonMain/composeResources/files/offering_set.wav && afinfo core/resources/src/commonMain/composeResources/files/offering_set.wav` → 1 ch, 44100 Hz · ส่งให้เจ้าของฟัง ต้องผ่านก่อนปิด Task 11
- [ ] **Step 6: รันให้ผ่าน** · คำสั่งใน Step 3 → PASS · เทียบภาพจาก emulator กับ mockup จอ 1–4 และ 11
- [ ] **Step 7: Commit** · `Give the wish rite its sounds, a tray that fits and incense in a real burner`

### Task 11: เอกสาร L10n และทดสอบบนเครื่อง

**Files:**
- Modify: `docs/l10n/strings-baseline.tsv`, `docs/RELEASE.md` ข้อ 16, `core/strings/.../WishStrings.kt` (ลบข้อความที่ `grep` ไม่พบผู้ใช้)
- Test: `core/domain/src/commonTest/.../wish/WishPrivacyTest.kt` (ใหม่)

- [ ] **Step 1: เทสต์ความเป็นส่วนตัว** · คำขอ "ลับคำขอ" คำมั่น "ลับคำมั่น" ข้อที่ควรทำ "ลับงาน": ข้อความที่ `WishReminders` ส่งให้ `WishAlarms` และค่าใน `wishTaskEvent` ต้องไม่มีคำว่า "ลับ" · เทสต์การ์ดแชร์เดิม (`WishShareContentTest`) ต้องยังผ่าน
- [ ] **Step 2: บันทึก baseline** · `RECORD_L10N=1 ./gradlew :core:strings:testAndroidHostTest --tests '*LocalizationBaselineTest*'` แล้วอ่านภาษาอังกฤษทุกบรรทัดที่เปลี่ยน
- [ ] **Step 3: รันเทสต์ปกติ** · `./gradlew allTests testDebugUnitTest` → BUILD SUCCESSFUL · `backend/functions`: `npm test` → 0 fail
- [ ] **Step 4: Android emulator** (backend emulator หรือข้อมูลจำลอง ไม่ใช้ production)
  - อัปเกรดทับ build v10 ที่มีคำขอทุกสถานะ → อยู่ครบและสถานะเดิม
  - ปิดแอปแบบระบบ (`adb shell am kill com.iching.ai` หลังกด Home) ที่จอ 3, 4, 5 และ 7 → กลับที่เดิม ไม่เสี่ยงใหม่ ไม่ตัดเหรียญซ้ำ
  - ติ๊ก ปิดเปิดแอป ติ๊กยังอยู่ · แจ้งเตือนวันที่ ๗ ด้วยแถว Debug ในหน้า "อื่นๆ" (เพิ่มแถวสำหรับข้อความวันที่ ๗) แตะแล้วเปิดคำขอนั้น
  - 5 ธีม · 360×800 dp ฟอนต์ 1.3 · TalkBack · ปิดเสียงในตั้งค่า · ไม้ปัวและเซียมซีเหมือนเดิม
- [ ] **Step 5: iPhone จริงกับเจ้าของ** · ทั้งพิธี เสียง การเขย่า แจ้งเตือน และ VoiceOver
- [ ] **Step 6: อัปเดต `RELEASE.md` ข้อ 16** · deploy functions ก่อนแอป · ฐานข้อมูลเป็น v11 · event `wish_task`, `wish_waiting_open` และตัวชี้วันที่ ๗–๙ · ขั้นทดสอบใหม่จากข้อ 4–5
- [ ] **Step 7: Commit** · `Document the wish's waiting days and record its new words`
- [ ] **Step 8: อัปเดต L10n Google Sheet** จาก `strings-baseline.tsv` แล้วรายงานข้อความอังกฤษที่รอเจ้าของตรวจ

---

ถ้าเวลาไม่พอสำหรับเป้า 25 ม.ค. 2570 ให้ข้าม Task 9 ยกเว้นสองเรื่องที่เป็นบั๊ก ได้แก่ หน้าเลือกเรื่องแวบขึ้นก่อน (`missing` และพื้นว่าง) และ `reminderMonths` ตอนเปิดคำขอเดิม
