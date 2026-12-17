package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Offering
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
    /** "ไหว้ได้ฟรีทุกขั้น · ฟังนักพรตอ่านคำขอ", followed by [priceCoins]. */
    val priceFree: String
    fun priceCoins(units: Int): String
    val start: String
    /** The step counter at the top right: "๑/๕". */
    fun stepOf(step: Int, of: Int): String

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
    val or: String
    val silentWish: String
    val silentWishNote: String
    val offerWish: String

    // ---- screen 6: moon blocks ----
    val puaTitle: String
    val puaPrompt: String
    val puaToss: String
    fun puaHeadline(result: PuaResult): String
    fun puaMeaning(result: PuaResult): String
    val editWish: String
    val tossAgain: String
    val goOn: String

    // ---- screen 7: accepted ----
    val acceptedTitle: String
    val acceptedBody: String
    val castSix: String
    val casting: String
    val castFailed: String
}

object ThWishStrings : WishStrings {
    private val lang = AppLanguage.TH
    private fun n(count: Int) = formatNumber(count, lang)

    override val title = "ไหว้ขอพร"
    override val cardTagline = "จุดธูป ตั้งคำขอต่อฟ้าดิน ให้นักพรตอ่านทางของคำขอ"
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
    override val priceFree = "ไหว้ได้ฟรีทุกขั้น · ฟังนักพรตอ่านคำขอ"
    override fun priceCoins(units: Int) = "${n(units)} เหรียญ"
    override val start = "เริ่มไหว้"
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
    override val or = "หรือ"
    override val silentWish = "อธิษฐานในใจ"
    override val silentWishNote = "ไม่ต้องพิมพ์"
    override val offerWish = "ถวายคำขอ"

    override val puaTitle = "ถามเทพว่ารับคำขอไหม"
    override val puaPrompt = "เขย่าเครื่อง หรือแตะไม้ปัวเพื่อโยน"
    override val puaToss = "โยนไม้ปัว"
    override fun puaHeadline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "ศักดิ์"
        PuaResult.LAUGH -> "หัวเราะ"
        PuaResult.NO -> "ไม่"
    }
    override fun puaMeaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "หงายหนึ่ง คว่ำหนึ่ง · เทพตอบรับ"
        PuaResult.LAUGH -> "เทพยังไม่ตอบ ลองกล่าวคำขอให้ชัดขึ้น"
        PuaResult.NO -> "เทพยังไม่รับคำขอนี้ ลองทบทวนสิ่งที่ขอ"
    }
    override val editWish = "แก้คำขอ"
    override val tossAgain = "โยนอีกครั้ง"
    override val goOn = "ไปต่อ"

    override val acceptedTitle = "เทพรับคำขอของท่านแล้ว"
    override val acceptedBody = "ไม้ปัวตกศักดิ์ คำขอของท่านถูกรับไว้ ขั้นสุดท้าย เสี่ยงกวาเพื่อดูว่าฟ้าดินชี้ทางให้คำขอนี้อย่างไร"
    override val castSix = "เสี่ยงกวา ๖ ครั้ง"
    override val casting = "กำลังเสี่ยงกวา…"
    override val castFailed = "เสี่ยงกวาไม่สำเร็จ ลองอีกครั้ง"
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
    override val priceFree = "Every step is free · the sage's reading costs"
    override fun priceCoins(units: Int) = if (units == 1) "1 coin" else "$units coins"
    override val start = "Begin"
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
    override val or = "or"
    override val silentWish = "Wish in silence"
    override val silentWishNote = "no need to write"
    override val offerWish = "Offer my wish"

    override val puaTitle = "Ask the gods to accept your wish"
    override val puaPrompt = "Shake your phone or tap the blocks to toss"
    override val puaToss = "Toss the blocks"
    override fun puaHeadline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Sak"
        PuaResult.LAUGH -> "Laughing"
        PuaResult.NO -> "No"
    }
    override fun puaMeaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "One up, one down · the gods accept"
        PuaResult.LAUGH -> "The gods have not answered. Try saying your wish more clearly."
        PuaResult.NO -> "The gods have not accepted this wish. Think again about what you ask."
    }
    override val editWish = "Edit my wish"
    override val tossAgain = "Toss again"
    override val goOn = "Continue"

    override val acceptedTitle = "The gods have accepted your wish"
    override val acceptedBody = "The blocks fell sak, and your wish is received. One last step: cast a hexagram to see the path heaven and earth show for it."
    override val castSix = "Cast six times"
    override val casting = "Casting…"
    override val castFailed = "The cast did not go through. Please try again."
}
