package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Offering
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishVow

/**
 * The wish rite: offerings, three sticks of incense, a wish with its vow, the moon blocks, a free cast, then the
 * sage's reading for two units. Never promises the wish will come true.
 */
interface WishStrings {
    val title: String
    /** Under the title on Home's full-row card; two lines at most. */
    val cardTagline: String
    val newBadge: String

    // ---- screen 2: choose ----
    val chooseTitle: String
    val chooseBody: String
    val chooseDuration: String
    fun category(c: WishCategory): String
    /** The rite's five steps on one line. */
    val steps: String
    /** "ไหว้ได้ฟรีทุกขั้น", followed by [choosePrice]. */
    val priceFree: String
    fun priceCoins(units: Int): String
    /** What the sage's reading would cost this seeker, on screen 2 (spec 5.3). */
    fun choosePrice(pay: WishPayState, units: Int): String
    val start: String
    /** The step counter at the top right: "๑/๕". */
    fun stepOf(step: Int, of: Int): String
    /** Asked when back would drop a rite under way (the cast is not made yet, so nothing is kept). */
    val leaveTitle: String
    val leaveBody: String
    val leaveStay: String
    val leaveGo: String

    // ---- screen 3: offerings ----
    val offeringsTitle: String
    val offeringsBody: String
    fun offering(o: Offering): String
    /** Read aloud for each offering on the tray. */
    fun offeringState(o: Offering, placed: Boolean): String
    /** The small label on a festival's extra offerings. */
    fun festivalOfferings(festivalName: String): String
    val skipOfferings: String
    /** Read aloud for the altar picture. */
    val altarLabel: String

    // ---- screen 4: incense ----
    val incenseTitle: String
    val incenseBody: String
    /** Under the sticks until all three are lit: "แตะธูปดอกที่ ๒". */
    fun incenseNext(stick: Int): String
    fun incenseStick(stick: Int, lit: Boolean): String
    val plant: String
    /** Read aloud for the small smoke kept in the corner from screen 5 on. */
    val smokeLabel: String

    // ---- screen 5: wish and vow ----
    val wishTitle: String
    val wishBody: String
    val wishHint: String
    /** Characters used: "๔๒/๓๐๐". */
    fun count(used: Int, max: Int): String
    val vowTitle: String
    val vowOptional: String
    fun vow(v: WishVow): String
    val vowOtherHint: String
    /** Under the seeker's own vow while it is blank. */
    val vowBlankNote: String
    val silentWish: String
    val offerWish: String

    // ---- screen 6: moon blocks ----
    val puaTitle: String
    val puaPrompt: String
    val puaToss: String
    fun puaHeadline(result: PuaResult): String
    fun puaMeaning(result: PuaResult): String
    /** How the blocks lie and what that is called. */
    fun puaTerm(result: PuaResult): String
    val editWish: String
    val tossAgain: String
    val goOn: String

    // ---- screen 7: accepted ----
    val acceptedTitle: String
    val acceptedBody: String
    val castSix: String
    val casting: String
    val castFailed: String

    // ---- screen 8: the cast and the pay card ----
    val tossPrompt: String
    /** Over the hexagram's name: "กวาของคำขอ · การงาน". */
    fun castLead(category: WishCategory): String
    /** "กวาที่ ๓๗ · ครอบครัว". */
    fun castHeading(number: Int, category: WishCategory): String
    /** Which of the lines drawn in gold change; asked only when some do. */
    fun castChanging(lines: List<Int>): String
    val judgment: String
    val readMore: String
    val readLess: String
    val payTitle: String
    /** What the reading holds, a line each. */
    val payIncludes: List<String>
    fun payButton(pay: WishPayState, units: Int, coinPrice: String?): String
    fun payNote(pay: WishPayState, units: Int): String
    val premiumOption: String
    val leaveUnpaid: String

    // ---- screen 9: the reading ----
    /** "การเงิน · กวาที่ ๓๗ · เทพรับ ๑๗ ธ.ค. ๒๕๖๙". */
    fun readingMeta(category: WishCategory, number: Int, acceptedOn: String): String
    val reading: String
    val readFailed: String
    val retry: String
    val sectionPath: String
    val sectionTiming: String
    val sectionActions: String
    /** "๑" before the first thing to do. */
    fun actionNumber(i: Int): String
    // ---- the waiting days, in the journal ----
    /** "ลงมือแล้ว ๑ จาก ๓". */
    fun waitingProgress(done: Int, total: Int): String
    /** The day of the waiting, of how many when a reminder is set. */
    fun waitingDay(day: Int, of: Int?): String
    val tasksQuestion: String
    fun tasksAllDone(total: Int): String
    /** Opens and closes the sage's whole reading. */
    val readAgain: String
    /** Over the tasks while they can be ticked. */
    val tasksHint: String
    val sectionCaution: String
    val referencePrefix: String
    val aiNote: String
    val remindTitle: String
    fun remindMonths(months: Int): String
    val remindNone: String
    fun reminderSet(months: Int?): String
    /** Under the reminder, when the sage left tasks to ask about. */
    val weekNote: String
    val keepSlip: String
    val share: String

    // ---- the share card ----
    val shareLabel: String
    /** Under the hexagram when the model's one line is missing or might give the wish away. */
    val shareBlessing: String
    val shareBrand: String

    // ---- screen 10: the journal ----
    val filterWish: String
    /** The row's title for a wish made in silence. */
    val silentWishTitle: String
    val statusUnpaid: String
    val statusExpired: String
    val statusWaiting: String
    val statusAsk: String
    val statusFulfilled: String
    val statusThanked: String
    val statusWithdrawn: String
    val actionHearSage: String
    /** The row's pill once the reminder came round: say whether the wish came true. */
    val actionAnswer: String
    val outcomeTitle: String
    val cameTrue: String
    val notYet: String
    val notYetDone: String
    val withdraw: String
    val withdrawTitle: String
    val withdrawBody: String
    val giveThanks: String

    // ---- screen 11: thanks ----
    val thanksTitle: String
    /** "ขอไว้ ๔๕ วันจึงสมหวัง". */
    fun thanksDays(days: Int): String
    fun vowPromise(vow: String): String
    val noVow: String
    val lightThanks: String
    val thanksDone: String
    val shareFulfilled: String
    val backToJournal: String
    val fulfilledShareLabel: String
    fun fulfilledShareDays(days: Int): String

    // ---- reminders (spec 8.3) ----
    val reminderTitle: String
    /** Never the wish: the category and the months only. */
    fun reminderBody(category: WishCategory, months: Int): String
    /** The one nudge after a week; like [reminderBody], it names the category and never the wish or the tasks. */
    fun weekTitle(category: WishCategory): String
    fun weekBody(tasks: Int): String
    val remindersSetting: String
    val remindersSettingSubtitle: String
    /** In place of the reminder's confirmation when the app may not notify. */
    val remindBlocked: String
}


object ThWishStrings : WishStrings {
    private val lang = AppLanguage.TH
    private fun n(count: Int) = formatNumber(count, lang)

    override val title = "ไหว้ขอพร"
    override val cardTagline = "จุดธูป ตั้งคำขอต่อฟ้าดิน\nให้นักพรตอ่านทางของคำขอ"
    override val newBadge = "ใหม่"

    override val chooseTitle = "ท่านมาขอพรเรื่องใด"
    override val chooseBody = "นักพรตจะนำท่านไหว้ฟ้าดินทีละขั้น"
    override val chooseDuration = "ใช้เวลาราว ๓ นาที"
    override fun category(c: WishCategory) = when (c) {
        WishCategory.WORK -> "การงาน"
        WishCategory.MONEY -> "การเงิน"
        WishCategory.LOVE -> "ความรัก"
        WishCategory.HEALTH -> "สุขภาพ"
        WishCategory.FAMILY -> "ครอบครัว"
        WishCategory.STUDY -> "การเรียน · สอบ"
    }
    override val steps = "๑ จัดของไหว้ · ๒ จุดธูป · ๓ ตั้งคำขอ · ๔ ถามเทพด้วยไม้ปัว · ๕ เสี่ยงกวา"
    override val priceFree = "ไหว้ได้ฟรีทุกขั้น"
    override fun priceCoins(units: Int) = "${n(units)} เหรียญ"
    override fun choosePrice(pay: WishPayState, units: Int) = when (pay) {
        is WishPayState.PremiumDaily -> "ฟังนักพรตอ่านคำขอ · Premium ใช้ ${n(units)} ครั้งของวันนี้"
        WishPayState.PremiumMixed -> "ฟังนักพรตอ่านคำขอ · ใช้สิทธิ์ ๑ ครั้ง และเหรียญ ๑"
        is WishPayState.Coins -> "ฟังนักพรตอ่านคำขอ ${priceCoins(units)}"
        is WishPayState.NeedCoins -> "ฟังนักพรตอ่านคำขอ ${priceCoins(units)} (พิธีนี้ใช้โฆษณาแทนไม่ได้)"
        WishPayState.AiOff -> "นักพรตพักชั่วคราว ไหว้และอ่านตัวบทได้ตามปกติ"
    }
    override val start = "เริ่มไหว้"
    override val leaveTitle = "ออกจากพิธี?"
    override val leaveBody = "ยังไม่ได้เสี่ยงกวา คำขอนี้จึงยังไม่ถูกเก็บ ออกแล้วต้องเริ่มไหว้ใหม่"
    override val leaveStay = "ไหว้ต่อ"
    override val leaveGo = "ออก"
    override fun stepOf(step: Int, of: Int) = "${n(step)}/${n(of)}"

    override val offeringsTitle = "จัดของไหว้บนโต๊ะ"
    override val offeringsBody = "แตะของด้านล่างเพื่อวาง ครบแล้วไปจุดธูป"
    override fun offering(o: Offering) = when (o) {
        Offering.CANDLE -> "เทียน"
        Offering.ORANGES -> "ส้ม"
        Offering.FLOWERS -> "ดอกไม้"
        Offering.TEA -> "น้ำชา"
        Offering.SWEETS -> "ขนม"
        Offering.GOLDPAPER -> "กระดาษทอง"
    }
    override fun offeringState(o: Offering, placed: Boolean) = "${offering(o)} ${if (placed) "วางแล้ว" else "ยังไม่วาง"}"
    override fun festivalOfferings(festivalName: String) = "ของไหว้$festivalName"
    override val skipOfferings = "ข้ามไปจุดธูป"
    override val altarLabel = "โต๊ะบูชา"

    override val incenseTitle = "จุดธูป ๓ ดอก"
    override val incenseBody = "แตะธูปทีละดอก หายใจช้า ๆ ตั้งจิตให้สงบ"
    override fun incenseNext(stick: Int) = "แตะธูปดอกที่ ${n(stick)}"
    override fun incenseStick(stick: Int, lit: Boolean) = "ธูปดอกที่ ${n(stick)} ${if (lit) "จุดแล้ว" else "ยังไม่จุด"}"
    override val plant = "ปักธูป"
    override val smokeLabel = "ควันธูป"

    override val wishTitle = "กล่าวคำขอของท่าน"
    override val wishBody = "บอกให้ชัดว่าขออะไร ภายในเมื่อไร"
    override val wishHint = "พิมพ์คำขอของท่าน"
    override fun count(used: Int, max: Int) = "${n(used)}/${n(max)}"
    override val vowTitle = "หากสมหวัง ข้าพเจ้าจะ…"
    override val vowOptional = "(ไม่บังคับ)"
    override fun vow(v: WishVow) = when (v) {
        WishVow.MERIT -> "ทำบุญ"
        WishVow.RELEASE -> "ปล่อยปลา"
        WishVow.ORANGES -> "ถวายส้ม"
        WishVow.HELP -> "ช่วยเหลือผู้อื่น"
        WishVow.OTHER -> "อื่น ๆ"
    }
    override val vowOtherHint = "พิมพ์คำมั่นของท่าน"
    override val vowBlankNote = "ถ้าเว้นว่าง จะถือว่าไม่ได้ให้คำมั่น"
    override val silentWish = "อธิษฐานในใจ ไม่ต้องพิมพ์"
    override val offerWish = "ถวายคำขอ"

    override val puaTitle = "ถามเทพว่ารับคำขอไหม"
    override val puaPrompt = "เขย่าเครื่อง หรือแตะไม้ปัวเพื่อโยน"
    override val puaToss = "โยนไม้ปัว"
    override fun puaHeadline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "เทพตอบรับ"
        PuaResult.LAUGH -> "เทพยังไม่ตอบ"
        PuaResult.NO -> "เทพยังไม่รับคำขอนี้"
    }
    override fun puaMeaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "เทพรับคำขอของท่านไว้แล้ว"
        PuaResult.LAUGH -> "ลองกล่าวคำขอให้ชัดขึ้น แล้วโยนใหม่ได้"
        PuaResult.NO -> "ลองทบทวนสิ่งที่ขอ แล้วโยนใหม่ได้"
    }
    override fun puaTerm(result: PuaResult) = when (result) {
        PuaResult.SAK -> "หงายหนึ่ง คว่ำหนึ่ง เรียกว่า ศักดิ์"
        PuaResult.LAUGH -> "หงายทั้งคู่ เรียกว่า หัวเราะ"
        PuaResult.NO -> "คว่ำทั้งคู่ เรียกว่า ไม่"
    }
    override val editWish = "แก้คำขอ"
    override val tossAgain = "โยนอีกครั้ง"
    override val goOn = "รับพร"

    override val acceptedTitle = "เทพรับคำขอของท่านแล้ว"
    override val acceptedBody = "ไม้ปัวตกศักดิ์ คำขอของท่านถูกรับไว้ ขั้นสุดท้าย เสี่ยงกวาเพื่อดูว่าฟ้าดินชี้ทางให้คำขอนี้อย่างไร"
    override val castSix = "เสี่ยงกวา ๖ ครั้ง"
    override val casting = "กำลังเสี่ยงกวา…"
    override val castFailed = "เสี่ยงกวาไม่สำเร็จ ลองอีกครั้ง"

    override val tossPrompt = "แตะเหรียญเพื่อเสี่ยงกวา ทีละครั้ง จนครบหกเส้น"
    override fun castLead(category: WishCategory) = "กวาของคำขอ · ${category(category)}"
    override fun castHeading(number: Int, category: WishCategory) = "กวาที่ ${n(number)} · ${category(category)}"
    override fun castChanging(lines: List<Int>) = "เส้นสีทองคือเส้นแปรที่ ${lines.joinToString(" ") { n(it) }}"
    override val judgment = "ตัวบท"
    override val readMore = "อ่านต่อ"
    override val readLess = "ย่อลง"
    override val payTitle = "นักพรตจะอ่านกวานี้\nให้ตรงกับคำขอของท่าน"
    override val payIncludes = listOf("ทางของคำขอ และจังหวะเวลา", "สิ่งที่ควรทำ ๓ ข้อ ติ๊กติดตามได้", "สิ่งที่ต้องระวัง")
    override fun payButton(pay: WishPayState, units: Int, coinPrice: String?) = when (pay) {
        is WishPayState.PremiumDaily, WishPayState.PremiumMixed -> "ฟังนักพรต"
        is WishPayState.Coins -> "ฟังนักพรต · ${priceCoins(units)}"
        is WishPayState.NeedCoins -> if (coinPrice != null) "ซื้อ ๑๐ เหรียญ · $coinPrice" else "ซื้อ ๑๐ เหรียญ"
        WishPayState.AiOff -> "นักพรตพักชั่วคราว"
    }
    override fun payNote(pay: WishPayState, units: Int) = when (pay) {
        is WishPayState.PremiumDaily -> "Premium · วันนี้เหลือ ${n(pay.left)} ครั้ง ใช้ ${n(units)}"
        WishPayState.PremiumMixed -> "ใช้สิทธิ์วันนี้ ๑ และเหรียญ ๑"
        is WishPayState.Coins -> "มี ${n(pay.have)} เหรียญ · ใช้ ${n(units)} เหลือ ${n(pay.have - units)}"
        is WishPayState.NeedCoins -> "มี ${n(pay.have)} เหรียญ · ต้องใช้ ${n(units)} (พิธีนี้ใช้โฆษณาแทนไม่ได้)"
        WishPayState.AiOff -> "ไหว้และอ่านตัวบทได้ตามปกติ"
    }
    override val premiumOption = "หรือสมัคร Premium"
    override val leaveUnpaid = "คำขอเก็บไว้ในบันทึกชะตา กลับมาฟังนักพรตได้ภายใน ๗ วัน"

    override fun readingMeta(category: WishCategory, number: Int, acceptedOn: String) =
        "${category(category)} · กวาที่ ${n(number)} · เทพรับ $acceptedOn"
    override val reading = "นักพรตกำลังอ่านคำขอของท่าน"
    override val readFailed = "นักพรตอ่านไม่สำเร็จ ยังไม่ได้ใช้เหรียญหรือสิทธิ์ ลองอีกครั้ง"
    override val retry = "ลองอีกครั้ง"
    override val sectionPath = "ทางของคำขอ"
    override val sectionTiming = "จังหวะเวลา"
    override val sectionActions = "สิ่งที่ท่านควรทำ"
    override fun actionNumber(i: Int) = n(i)
    override fun waitingProgress(done: Int, total: Int) = "ลงมือแล้ว ${n(done)} จาก ${n(total)}"
    override fun waitingDay(day: Int, of: Int?) = if (of == null) "วันที่ ${n(day)}" else "วันที่ ${n(day)} จาก ${n(of)}"
    override val tasksQuestion = "ท่านลงมือข้อไหนแล้วบ้าง"
    override fun tasksAllDone(total: Int) = "ท่านลงมือครบทั้ง ${n(total)} ข้อแล้ว ที่เหลือให้เป็นไปตามจังหวะของมัน"
    override val readAgain = "อ่านคำของนักพรตอีกครั้ง"
    override val tasksHint = "ติ๊กเมื่อลงมือแล้ว กลับมาติ๊กทีหลังได้ในบันทึกชะตา"
    override val sectionCaution = "สิ่งที่ต้องระวัง"
    override val referencePrefix = "อ้างอิงคัมภีร์: "
    override val aiNote = "ตีความโดย AI จากคัมภีร์อี้จิง"
    override val remindTitle = "ถามผลคำขอเมื่อครบ"
    override fun remindMonths(months: Int) = "${n(months)} เดือน"
    override val remindNone = "ไม่ต้องเตือน"
    override fun reminderSet(months: Int?) = if (months == null) "ไม่ตั้งเตือน" else "จะเตือนในอีก ${n(months)} เดือน"
    override val weekNote = "อีก ๗ วันจะถามเบา ๆ หนึ่งครั้งว่าลงมือข้อไหนแล้ว"
    override val keepSlip = "เก็บใบคำขอ"
    override val share = "แชร์"

    override val shareLabel = "คำขอที่เทพรับ"
    override val shareBlessing = "ขอให้ทางของคำขอนี้เปิดกว้าง"
    override val shareBrand = "ไหว้ขอพร · อี้จิง AI"

    override val filterWish = "คำขอ"
    override val silentWishTitle = "คำขอที่อธิษฐานในใจ"
    override val statusUnpaid = "ยังไม่ได้ฟังนักพรต"
    override val statusExpired = "หมดเวลาฟังนักพรต"
    override val statusWaiting = "รอสมหวัง"
    override val statusAsk = "สมหวังแล้ว?"
    override val statusFulfilled = "สมหวังแล้ว · รอแก้บน"
    override val statusThanked = "แก้บนแล้ว"
    override val statusWithdrawn = "ไม่ขอแล้ว"
    override val actionHearSage = "ฟังนักพรต"
    override val actionAnswer = "บอกผล"
    override val outcomeTitle = "คำขอนี้เป็นอย่างไรบ้าง"
    override val cameTrue = "สมหวังแล้ว"
    override val notYet = "ยังไม่สมหวัง"
    override val notYetDone = "จะถามอีกครั้งในอีก ๑ เดือน"
    override val withdraw = "ไม่ขอแล้ว"
    override val withdrawTitle = "ไม่ขอคำขอนี้แล้ว?"
    override val withdrawBody = "คำขอยังอยู่ในบันทึกชะตา แต่จะไม่เตือนอีก"
    override val giveThanks = "แก้บน"

    override val thanksTitle = "คำขอสมหวังแล้ว"
    override fun thanksDays(days: Int) = "ขอไว้ ${n(days)} วันจึงสมหวัง"
    override fun vowPromise(vow: String) = "คำมั่นที่ท่านให้ไว้: $vow"
    override val noVow = "ท่านมิได้ให้คำมั่นไว้ ขอบคุณเทพด้วยใจก็พอ"
    override val lightThanks = "จุดธูปขอบคุณ"
    override val thanksDone = "แก้บนแล้ว ขอให้สิ่งดีงามอยู่กับท่าน"
    override val shareFulfilled = "แชร์ สมหวังแล้ว"
    override val backToJournal = "กลับบันทึกชะตา"
    override val fulfilledShareLabel = "คำขอสมหวังแล้ว"
    override fun fulfilledShareDays(days: Int) = "ขอ–สมหวัง ${n(days)} วัน"

    override val reminderTitle = "คำขอของท่าน"
    override fun reminderBody(category: WishCategory, months: Int) =
        "ครบ ${n(months)} เดือนของคำขอเรื่อง${category(category)}แล้ว คำขอนี้สมหวังหรือยัง"
    override fun weekTitle(category: WishCategory) = "ครบ ๗ วันของคำขอเรื่อง${category(category)}"
    override fun weekBody(tasks: Int) = "นักพรตฝากสิ่งที่ควรทำไว้ ${n(tasks)} ข้อ ท่านได้ลงมือข้อไหนแล้วบ้าง"
    override val remindersSetting = "เตือนคำขอ"
    override val remindersSettingSubtitle = "ถามถึงสิ่งที่ควรทำเมื่อครบ ๗ วัน และถามผลเมื่อถึงเวลาที่ท่านเลือกไว้"
    override val remindBlocked = "เปิดการแจ้งเตือนของแอปในตั้งค่าเครื่อง แล้วเราจะเตือนท่านได้"
}

object EnWishStrings : WishStrings {
    override val title = "Make a wish"
    override val cardTagline = "Light incense, offer a wish, hear the sage read its path"
    override val newBadge = "New"

    override val chooseTitle = "What do you wish for?"
    override val chooseBody = "The sage will guide you through the rite, step by step."
    override val chooseDuration = "About 3 minutes"
    override fun category(c: WishCategory) = when (c) {
        WishCategory.WORK -> "Work"
        WishCategory.MONEY -> "Money"
        WishCategory.LOVE -> "Love"
        WishCategory.HEALTH -> "Health"
        WishCategory.FAMILY -> "Family"
        WishCategory.STUDY -> "Study · exams"
    }
    override val steps = "1 Offerings · 2 Incense · 3 Your wish · 4 Moon blocks · 5 Cast"
    override val priceFree = "Every step is free"
    override fun priceCoins(units: Int) = if (units == 1) "1 coin" else "$units coins"
    override fun choosePrice(pay: WishPayState, units: Int) = when (pay) {
        is WishPayState.PremiumDaily -> "The sage's reading · Premium uses $units of today's readings"
        WishPayState.PremiumMixed -> "The sage's reading · 1 of today's readings and 1 coin"
        is WishPayState.Coins -> "The sage's reading costs ${priceCoins(units)}"
        is WishPayState.NeedCoins -> "The sage's reading costs ${priceCoins(units)} (ads cannot pay for this rite)"
        WishPayState.AiOff -> "The sage is resting for now; the rite and the scripture are open as usual"
    }
    override val start = "Begin"
    override val leaveTitle = "Leave the rite?"
    override val leaveBody = "The hexagram is not cast yet, so this wish is not kept. If you leave, you will start the rite again."
    override val leaveStay = "Stay"
    override val leaveGo = "Leave"
    override fun stepOf(step: Int, of: Int) = "$step/$of"

    override val offeringsTitle = "Set the altar"
    override val offeringsBody = "Tap each offering below to place it, then light the incense."
    override fun offering(o: Offering) = when (o) {
        Offering.CANDLE -> "Candles"
        Offering.ORANGES -> "Oranges"
        Offering.FLOWERS -> "Flowers"
        Offering.TEA -> "Tea"
        Offering.SWEETS -> "Sweets"
        Offering.GOLDPAPER -> "Gold paper"
    }
    override fun offeringState(o: Offering, placed: Boolean) = "${offering(o)}, ${if (placed) "placed" else "not placed"}"
    override fun festivalOfferings(festivalName: String) = "Festival offerings"
    override val skipOfferings = "Skip to the incense"
    override val altarLabel = "The altar"

    override val incenseTitle = "Light three sticks"
    override val incenseBody = "Tap each stick in turn. Breathe slowly and let your mind settle."
    override fun incenseNext(stick: Int) = "Tap stick $stick"
    override fun incenseStick(stick: Int, lit: Boolean) = "Incense stick $stick, ${if (lit) "lit" else "not lit"}"
    override val plant = "Plant the incense"
    override val smokeLabel = "Incense smoke"

    override val wishTitle = "Speak your wish"
    override val wishBody = "Say clearly what you wish for, and by when."
    override val wishHint = "Write your wish"
    override fun count(used: Int, max: Int) = "$used/$max"
    override val vowTitle = "If it comes true, I will…"
    override val vowOptional = "(optional)"
    override fun vow(v: WishVow) = when (v) {
        WishVow.MERIT -> "Make merit"
        WishVow.RELEASE -> "Release fish"
        WishVow.ORANGES -> "Offer oranges"
        WishVow.HELP -> "Help others"
        WishVow.OTHER -> "Something else"
    }
    override val vowOtherHint = "Write your vow"
    override val vowBlankNote = "Left blank, no vow is made"
    override val silentWish = "Wish in silence, no need to write"
    override val offerWish = "Offer my wish"

    override val puaTitle = "Ask the gods to accept your wish"
    override val puaPrompt = "Shake your phone or tap the blocks to toss"
    override val puaToss = "Toss the blocks"
    override fun puaHeadline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "The gods accept"
        PuaResult.LAUGH -> "No answer yet"
        PuaResult.NO -> "The gods do not accept this wish yet"
    }
    override fun puaMeaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Your wish is in their hands"
        PuaResult.LAUGH -> "Say your wish more clearly, then toss again"
        PuaResult.NO -> "Think over what you ask, then toss again"
    }
    override fun puaTerm(result: PuaResult) = when (result) {
        PuaResult.SAK -> "One up, one down: sak"
        PuaResult.LAUGH -> "Both up: a laugh"
        PuaResult.NO -> "Both down: no"
    }
    override val editWish = "Edit my wish"
    override val tossAgain = "Toss again"
    override val goOn = "Receive the blessing"

    override val acceptedTitle = "The gods have accepted your wish"
    override val acceptedBody = "The blocks fell sak, and your wish is received. One last step: cast a hexagram to see the path heaven and earth show for it."
    override val castSix = "Cast six times"
    override val casting = "Casting…"
    override val castFailed = "The cast did not go through. Please try again."

    override val tossPrompt = "Tap the coins to cast, one line at a time, until all six are cast"
    override fun castLead(category: WishCategory) = "Your wish's hexagram · ${category(category)}"
    override fun castHeading(number: Int, category: WishCategory) = "Hexagram $number · ${category(category)}"
    override fun castChanging(lines: List<Int>) =
        if (lines.size == 1) "The gold line is changing: ${lines.single()}" else "The gold lines are changing: ${lines.joinToString(", ")}"
    override val judgment = "Judgment"
    override val readMore = "Read more"
    override val readLess = "Show less"
    override val payTitle = "The sage will read this hexagram\nfor your wish"
    override val payIncludes = listOf("The path of your wish, and its timing", "Three things to do, with ticks to keep track", "What to be careful of")
    override fun payButton(pay: WishPayState, units: Int, coinPrice: String?) = when (pay) {
        is WishPayState.PremiumDaily, WishPayState.PremiumMixed -> "Hear the sage"
        is WishPayState.Coins -> "Hear the sage · ${priceCoins(units)}"
        is WishPayState.NeedCoins -> if (coinPrice != null) "Buy 10 coins · $coinPrice" else "Buy 10 coins"
        WishPayState.AiOff -> "The sage is resting"
    }
    override fun payNote(pay: WishPayState, units: Int) = when (pay) {
        is WishPayState.PremiumDaily -> "Premium · ${pay.left} left today, uses $units"
        WishPayState.PremiumMixed -> "Uses 1 of today's readings and 1 coin"
        is WishPayState.Coins -> "You have ${priceCoins(pay.have)} · uses $units, leaves ${pay.have - units}"
        is WishPayState.NeedCoins -> "You have ${priceCoins(pay.have)} · needs $units (ads cannot pay for this rite)"
        WishPayState.AiOff -> "The rite and the scripture are open as usual"
    }
    override val premiumOption = "Or go Premium"
    override val leaveUnpaid = "Your wish is kept in the journal. You can hear the sage within 7 days."

    override fun readingMeta(category: WishCategory, number: Int, acceptedOn: String) =
        "${category(category)} · Hexagram $number · accepted $acceptedOn"
    override val reading = "The sage is reading your wish"
    override val readFailed = "The sage could not read it. Nothing was charged. Please try again."
    override val retry = "Try again"
    override val sectionPath = "The path of your wish"
    override val sectionTiming = "Timing"
    override val sectionActions = "What to do"
    override fun actionNumber(i: Int) = "$i."
    override fun waitingProgress(done: Int, total: Int) = "$done of $total started"
    override fun waitingDay(day: Int, of: Int?) = if (of == null) "Day $day" else "Day $day of $of"
    override val tasksQuestion = "Which have you started?"
    override fun tasksAllDone(total: Int) =
        if (total == 1) "You have started it. Let the rest come in its own time." else "You have started all $total. Let the rest come in its own time."
    override val readAgain = "Read the sage's words again"
    override val tasksHint = "Tick each one once you start. You can come back to it in your journal."
    override val sectionCaution = "What to watch for"
    override val referencePrefix = "Scripture: "
    override val aiNote = "Interpreted by AI from the I Ching"
    override val remindTitle = "Ask how it went after"
    override fun remindMonths(months: Int) = if (months == 1) "1 month" else "$months months"
    override val remindNone = "No reminder"
    override fun reminderSet(months: Int?) = if (months == null) "No reminder set" else "We'll remind you in ${remindMonths(months)}"
    override val weekNote = "In 7 days we'll ask once which tasks you have started"
    override val keepSlip = "Keep my wish slip"
    override val share = "Share"

    override val shareLabel = "A wish the gods accepted"
    override val shareBlessing = "May the path of this wish open wide"
    override val shareBrand = "Make a wish · I Ching AI"

    override val filterWish = "Wishes"
    override val silentWishTitle = "A wish made in silence"
    override val statusUnpaid = "Not yet heard from the sage"
    override val statusExpired = "Too late to hear the sage"
    override val statusWaiting = "Waiting to come true"
    override val statusAsk = "Has it come true?"
    override val statusFulfilled = "Came true · thanks to give"
    override val statusThanked = "Thanks given"
    override val statusWithdrawn = "Withdrawn"
    override val actionHearSage = "Hear the sage"
    override val actionAnswer = "Answer"
    override val outcomeTitle = "How is this wish going?"
    override val cameTrue = "It came true"
    override val notYet = "Not yet"
    override val notYetDone = "We'll ask again in a month"
    override val withdraw = "Withdraw"
    override val withdrawTitle = "Withdraw this wish?"
    override val withdrawBody = "It stays in your journal, but there will be no more reminders."
    override val giveThanks = "Give thanks"

    override val thanksTitle = "Your wish came true"
    override fun thanksDays(days: Int) = if (days == 1) "It came true within a day" else "It came true after $days days"
    override fun vowPromise(vow: String) = "Your promise: $vow"
    override val noVow = "You made no promise. Thanks from the heart are enough."
    override val lightThanks = "Light incense in thanks"
    override val thanksDone = "Thanks given. May good things stay with you."
    override val shareFulfilled = "Share: it came true"
    override val backToJournal = "Back to the journal"
    override val fulfilledShareLabel = "A wish came true"
    override fun fulfilledShareDays(days: Int) = if (days == 1) "Wished and fulfilled within a day" else "Wished to fulfilled: $days days"

    override val reminderTitle = "Your wish"
    override fun reminderBody(category: WishCategory, months: Int) =
        "It's been ${if (months == 1) "a month" else "$months months"} since your wish about ${topic(category)}. Has it come true?"
    private fun topic(category: WishCategory) = category(category).lowercase().replace(" · ", " and ")
    override fun weekTitle(category: WishCategory) = "7 days since your wish about ${topic(category)}"
    override fun weekBody(tasks: Int) =
        if (tasks == 1) "The sage left you one thing to do. Have you started it?" else "The sage left you $tasks things to do. Which have you started?"
    override val remindersSetting = "Wish reminders"
    override val remindersSettingSubtitle = "Asks about your tasks after 7 days, and about the outcome when you chose"
    override val remindBlocked = "Turn on notifications for this app in Settings so we can remind you"
}
