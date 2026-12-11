package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.siamsi.PuaResult

/** The Siam Si draw: the quota line on Home, the set sheet, the shake and the moon blocks, the slip, the hermit's interpretation. */
interface SiamSiStrings {
    // The set page and the daily limit
    val gateLimit: String
    val limitBody: String
    val limitPremium: String
    val limitOk: String
    val pickCaption: String
    val pickFirst: String
    val startDraw: String

    // The set cards
    val setSheetSubtitle: String
    /** The card's second line: how many slips, then the book's original title. */
    fun setSource(source: String, count: Int): String
    /** Beside the set drawn from last time. */
    val lastDrawn: String
    /** The badge on a set that is new to the app and not drawn from yet. */
    val newBadge: String

    // The screen
    val titleSiamsi: String
    val titleSlip: String
    val titlePua: String
    val shareSlipDescription: String
    fun stickLabel(number: Int): String
    val confirmByPua: String
    val tossPua: String
    val shakeAgain: String
    val openSlip: String
    val openSlipWithAd: String
    val slipAdMustFinish: String
    val leaveDrawTitle: String
    val leaveDrawBody: String
    val leaveInterpretTitle: String
    val leaveInterpretBody: String
    val leaveResumableBody: String
    val stay: String
    val leave: String
    val prayInHeart: String

    // Shaking
    val holdToShake: String
    val shakeHint: String
    val cylinderDescription: String
    val stickDrawn: String
    fun stickDrawnDescription(number: Int): String
    fun stickTitle(number: Int): String

    // The moon blocks
    val tossPrompt: String
    val puaRules: String
    fun puaLabel(result: PuaResult): String
    fun puaHeadline(result: PuaResult, autoConfirmed: Boolean): Pair<String, String>
    val blockUp: String
    val blockDown: String
    val tossLabel: String
    val blocksDescription: String

    // The slip
    val reflection: String
    fun slipHeader(shortName: String, number: Int): String
    val askMore: String
    val shareSlip: String
    fun sourceLine(sourceTitle: String): String
    val storyTitle: String
    val storyHide: String
    val storyShow: String
    val askHermit: String
    val costOne: String
    val interpret: String
    val hermitInterpretation: String
    val hermitConsidering: String
    val aiLabel: String

    // Messages the view model raises
    val offlineInterpret: String
    fun limitRateLimited(retryAfterSeconds: Int?): String
    val limitAiDisabled: String
    val limitDone: String
    val failNetwork: String
    val failBlocked: String
    val failUnauthenticated: String
    val failOther: String
    val followUpLimit: String
}

object ThSiamSiStrings : SiamSiStrings {
    private val lang = AppLanguage.TH

    override val gateLimit = "วันนี้เสี่ยงครบแล้ว กลับมาใหม่พรุ่งนี้"
    override val limitBody = "สมาชิก Premium เสี่ยงเซียมซีได้มากขึ้นในแต่ละวัน และไม่มีโฆษณา"
    override val limitPremium = "ดู Premium"
    override val limitOk = "ตกลง"
    override val pickCaption = "ตั้งจิตถึงเรื่องที่อยากรู้ แล้วเลือกตำราที่จะเสี่ยง"
    override val pickFirst = "เลือกตำราก่อนเริ่มเสี่ยง"
    override val startDraw = "เริ่มเสี่ยงเซียมซี"

    override val setSheetSubtitle = "กลอนจากตำราดั้งเดิม · คำแปลโดยทีมอี้จิง AI"
    override fun setSource(source: String, count: Int) = "${formatNumber(count, lang)} ใบ · $source"
    override val lastDrawn = "เสี่ยงล่าสุด"
    override val newBadge = "ใหม่"

    override val titleSiamsi = "เซียมซี"
    override val titleSlip = "ใบเซียมซี"
    override val titlePua = "เสี่ยงไม้ปัว"
    override val shareSlipDescription = "แชร์ใบเซียมซี"
    override fun stickLabel(number: Int) = "ไม้ที่ ${formatNumber(number, lang)}"
    override val confirmByPua = "เสี่ยงไม้ปัวยืนยัน"
    override val tossPua = "โยนไม้ปัว"
    override val shakeAgain = "เขย่าใหม่"
    override val openSlip = "เปิดใบเซียมซี"
    override val openSlipWithAd = "ชมโฆษณาสั้น แล้วเปิดใบเซียมซี"
    override val slipAdMustFinish = "ต้องชมโฆษณาจนจบจึงจะเปิดใบเซียมซีได้"
    override val leaveDrawTitle = "ยังเสี่ยงไม่จบ ออกตอนนี้?"
    override val leaveDrawBody = "ไม้ที่เสี่ยงได้และผลไม้ปัวจะไม่ถูกเก็บไว้ สิทธิ์เสี่ยงครั้งนี้ยังอยู่ แต่เมื่อกลับมาจะต้องเขย่าใหม่และได้ไม้ใหม่"
    override val leaveInterpretTitle = "นักพรตยังแปลไม่จบ ออกตอนนี้?"
    override val leaveInterpretBody = "ใบเซียมซีนี้บันทึกในบันทึกชะตาแล้ว แต่คำแปลครั้งนี้จะไม่ถูกเก็บไว้"
    override val leaveResumableBody = "ใบเซียมซีนี้บันทึกในบันทึกชะตาแล้ว ท่านกลับมารับคำแปลจากนักพรตต่อได้ที่บันทึกชะตา โดยไม่เสียสิทธิ์ซ้ำ"
    override val stay = "อยู่ต่อ"
    override val leave = "ออก"
    override val prayInHeart = "อธิษฐานในใจ"

    override val holdToShake = "แตะเพื่อเขย่า"
    override val shakeHint = "เขย่าโทรศัพท์ หรือแตะที่กระบอก"
    override val cylinderDescription = "กระบอกเซียมซี แตะเพื่อเขย่า"
    override val stickDrawn = "ไม้ที่ได้"
    override fun stickDrawnDescription(number: Int) = "ได้ไม้หมายเลข ${formatNumber(number, lang)}"
    override fun stickTitle(number: Int) = "ไม้เซียมซีที่ ${formatNumber(number, lang)}"

    override val tossPrompt = "เขย่าโทรศัพท์ หรือแตะไม้ปัวเพื่อโยน ถามว่าใบนี้ใช่หรือไม่"
    override val puaRules = "ศักดิ์ = ยืนยัน · หัวเราะ / ไม่ = เขย่าใหม่ (ไม่นับโควตา)\nรอบที่ ๓ ยืนยันใบสุดท้ายให้อัตโนมัติ"
    override fun puaLabel(result: PuaResult) = when (result) {
        PuaResult.SAK -> "ศักดิ์ — คว่ำหนึ่ง หงายหนึ่ง ฟ้ายืนยันใบนี้"
        PuaResult.LAUGH -> "หัวเราะ — หงายทั้งคู่ เขย่าใหม่อีกครั้ง"
        PuaResult.NO -> "ไม่ — คว่ำทั้งคู่ เขย่าใหม่อีกครั้ง"
    }
    override fun puaHeadline(result: PuaResult, autoConfirmed: Boolean): Pair<String, String> = when {
        autoConfirmed -> "ครบสามรอบ · รับใบนี้" to "ไม้ปัวยังไม่ได้ศักดิ์ แต่ครบสามรอบแล้ว\nฟ้าให้ใบสุดท้ายนี้แก่ท่าน"
        result == PuaResult.SAK -> "ศักดิ์ · ใช่ใบนี้" to "ไม้ปัวคว่ำหนึ่ง หงายหนึ่ง\nฟ้ารับคำอธิษฐานของท่านแล้ว"
        result == PuaResult.LAUGH -> "หัวเราะ · ยังไม่ใช่" to "ไม้ปัวหงายทั้งคู่\nเขย่าใหม่อีกครั้ง ไม่เสียสิทธิ์"
        else -> "ไม่ · ไม่ใช่ใบนี้" to "ไม้ปัวคว่ำทั้งคู่\nเขย่าใหม่อีกครั้ง ไม่เสียสิทธิ์"
    }
    override val blockUp = "หงาย"
    override val blockDown = "คว่ำ"
    override val tossLabel = "โยนไม้ปัว"
    override val blocksDescription = "ไม้ปัวสองอัน แตะเพื่อโยน"

    override val reflection = "เซียมซีเพื่อการไตร่ตรองและความบันเทิง โปรดใช้วิจารณญาณ"
    override fun slipHeader(shortName: String, number: Int) = "$shortName · ใบที่ ${formatNumber(number, lang)}"
    override val askMore = "ถามต่อ"
    override val shareSlip = "แชร์ใบ"
    override fun sourceLine(sourceTitle: String) = "ตำรา $sourceTitle · คำแปลโดยทีมอี้จิง AI"
    override val storyTitle = "เรื่องในตำนานของใบนี้"
    override val storyHide = "ซ่อนเรื่องในตำนาน"
    override val storyShow = "อ่านเรื่องในตำนาน"
    override val askHermit = "ให้นักพรตแปลความหมายใบนี้ให้ท่าน"
    override val costOne = "ใช้ ๑ สิทธิ์"
    override val interpret = "แปลความหมาย"
    override val hermitInterpretation = "คำแปลจากนักพรต"
    override val hermitConsidering = "นักพรตกำลังพิจารณาใบของท่าน..."
    override val aiLabel = "คำแปลสร้างโดย AI จากใบเซียมซี · เซียมซีเพื่อการไตร่ตรองและความบันเทิง โปรดใช้วิจารณญาณ ไม่ใช่คำแนะนำทางการแพทย์ กฎหมาย หรือการเงิน"

    override val offlineInterpret = "ต้องเชื่อมต่ออินเทอร์เน็ตเพื่อแปลความหมาย"
    override fun limitRateLimited(retryAfterSeconds: Int?) =
        "โปรดเว้นจังหวะหายใจสักครู่${retryAfterSeconds?.let { " (${it} วินาที)" } ?: ""} แล้วจึงขอให้นักพรตแปลอีกครั้ง"
    override val limitAiDisabled = "นักพรตปลีกวิเวกชั่วคราว ท่านยังอ่านใบเซียมซีด้านบนได้ โปรดกลับมาใหม่ภายหลัง"
    override val limitDone = "คำแปลจากนักพรตสำหรับวันนี้ครบแล้ว ท่านยังอ่านใบเซียมซีด้านบนได้เสมอ"
    override val failNetwork = "การเชื่อมต่อขาดหาย แตะแปลความหมายอีกครั้งได้ โดยไม่เสียสิทธิ์ซ้ำ"
    override val failBlocked = "คำถามนี้ไม่อาจแปลความได้ สิทธิ์ของท่านยังไม่ถูกใช้"
    override val failUnauthenticated = "ยืนยันตัวตนกับระบบไม่สำเร็จ โปรดลองใหม่อีกครั้ง"
    override val failOther = "การติดต่อนักพรตขัดข้องชั่วคราว สิทธิ์ของท่านยังไม่ถูกใช้ โปรดลองใหม่อีกครั้ง"
    override val followUpLimit = "ถามต่อครบจำนวนครั้งของคำแปลนี้แล้ว"
}

object EnSiamSiStrings : SiamSiStrings {
    override val gateLimit = "You have used all of today's draws. Come back tomorrow."
    override val limitBody = "Premium members can draw more each day, with no ads."
    override val limitPremium = "See Premium"
    override val limitOk = "OK"
    override val pickCaption = "Hold your question in mind, then choose the set to draw from"
    override val pickFirst = "Choose a set to begin"
    override val startDraw = "Begin the draw"

    override val setSheetSubtitle = "Verses from the original book · translated by the I Ching AI team"
    override fun setSource(source: String, count: Int) = "$count ${if (count == 1) "slip" else "slips"} · $source"
    override val lastDrawn = "Last drawn"
    override val newBadge = "New"

    override val titleSiamsi = "Siam Si"
    override val titleSlip = "Siam Si slip"
    override val titlePua = "Moon blocks"
    override val shareSlipDescription = "Share the slip"
    override fun stickLabel(number: Int) = "Stick $number"
    override val confirmByPua = "Toss the blocks to confirm"
    override val tossPua = "Toss the blocks"
    override val shakeAgain = "Shake again"
    override val openSlip = "Open the slip"
    override val openSlipWithAd = "Watch a short ad, then open the slip"
    override val slipAdMustFinish = "Watch the ad to the end to open the slip."
    override val leaveDrawTitle = "The draw is not finished. Leave now?"
    override val leaveDrawBody = "Your stick and the block results will not be kept. Your draw is not lost, but you will shake again and get a new stick when you return."
    override val leaveInterpretTitle = "The hermit is not finished. Leave now?"
    override val leaveInterpretBody = "This slip is saved in your journal, but this interpretation will not be kept."
    override val leaveResumableBody = "This slip is saved in your journal. You can return there for the hermit's interpretation without using another reading."
    override val stay = "Stay"
    override val leave = "Leave"
    override val prayInHeart = "Hold your question in mind"

    override val holdToShake = "Tap to shake"
    override val shakeHint = "Shake your phone, or tap the cylinder"
    override val cylinderDescription = "Siam Si cylinder. Tap to shake"
    override val stickDrawn = "Your stick"
    override fun stickDrawnDescription(number: Int) = "You drew stick number $number"
    override fun stickTitle(number: Int) = "Siam Si stick $number"

    override val tossPrompt = "Shake your phone or tap the moon blocks to toss them, and ask whether this is your slip"
    override val puaRules = "Sacred = confirmed · Laughing / No = shake again (not counted against your quota)\nOn the 3rd round the last slip is confirmed automatically"
    override fun puaLabel(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Sacred: one up, one down. Heaven confirms this slip"
        PuaResult.LAUGH -> "Laughing: both up. Shake again"
        PuaResult.NO -> "No: both down. Shake again"
    }
    override fun puaHeadline(result: PuaResult, autoConfirmed: Boolean): Pair<String, String> = when {
        autoConfirmed -> "Three rounds · take this slip" to "The blocks were not sacred, but three rounds are done.\nHeaven gives you this last slip."
        result == PuaResult.SAK -> "Sacred · this is your slip" to "One block up, one down.\nHeaven has received your prayer."
        result == PuaResult.LAUGH -> "Laughing · not yet" to "Both blocks face up.\nShake again. It does not use up your draw."
        else -> "No · not this slip" to "Both blocks face down.\nShake again. It does not use up your draw."
    }
    override val blockUp = "Up"
    override val blockDown = "Down"
    override val tossLabel = "Toss the blocks"
    override val blocksDescription = "Two moon blocks. Tap to toss"

    override val reflection = "Siam Si slips are for reflection and entertainment. Please use your own judgment."
    override fun slipHeader(shortName: String, number: Int) = "$shortName · Slip $number"
    override val askMore = "Ask more"
    override val shareSlip = "Share slip"
    override fun sourceLine(sourceTitle: String) = "Source: $sourceTitle · translated by the I Ching AI team"
    override val storyTitle = "The legend behind this slip"
    override val storyHide = "Hide the legend"
    override val storyShow = "Read the legend"
    override val askHermit = "Ask the hermit to interpret this slip for you"
    override val costOne = "Uses 1 reading"
    override val interpret = "Interpret"
    override val hermitInterpretation = "The hermit's interpretation"
    override val hermitConsidering = "The hermit is considering your slip..."
    override val aiLabel = "Interpretation generated by AI from the slip · Siam Si slips are for reflection and entertainment. Please use your own judgment. Not medical, legal or financial advice."

    override val offlineInterpret = "An internet connection is needed to interpret the slip."
    override fun limitRateLimited(retryAfterSeconds: Int?) =
        "Please take a breath${retryAfterSeconds?.let { " ($it ${if (it == 1) "second" else "seconds"})" } ?: ""} and then ask the hermit to interpret again."
    override val limitAiDisabled = "The hermit is away for now. You can still read the slip above. Please come back later."
    override val limitDone = "Today's hermit interpretations are used up. You can always read the slip above."
    override val failNetwork = "The connection dropped. Tap Interpret to try again. It will not use another reading."
    override val failBlocked = "This question cannot be interpreted. Your reading has not been used."
    override val failUnauthenticated = "Signing in to the service failed. Please try again."
    override val failOther = "The hermit could not be reached for now. Your reading has not been used. Please try again."
    override val followUpLimit = "You have used all the follow-up questions for this interpretation."
}
