package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.siamsi.PUA_SAKS_NEEDED
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite

/**
 * The moon blocks on their own: a yes-or-no question put to the gods as at the temple, tossed until three saks in a
 * row say yes, or a laugh or a no ends it. No AI.
 */
interface PuaStrings {
    val title: String
    val cardTagline: String
    val cardBody: String
    val intro: String
    val questionHint: String

    /** In the question's place once tossed without one. */
    val silentPrayer: String
    val tossPrompt: String
    val toss: String

    /** After a sak that is not yet the third: the button for the next toss. */
    val tossOn: String

    /** Large on the result card: "ศักดิ์ · ครั้งที่ ๑ จาก ๓" while the rite goes on, "ศักดิ์ครบสาม · เทพตอบรับ" once it is over. */
    fun headline(rite: PuaRite): String

    /** What the rite says, in plain words; while it goes on, how many tosses are left. */
    fun meaning(rite: PuaRite): String

    /** How the two blocks of one toss fell: "หงายหนึ่ง คว่ำหนึ่ง". */
    fun faces(result: PuaResult): String

    /** Under a laugh or a no that came after saks: they do not count. Null when there were none. */
    fun riteNote(rite: PuaRite): String?

    /** Above the button that carries the question on to the I Ching. */
    val askIChingNote: String
    val askIChing: String
    val newQuestion: String
    val share: String
    val saved: String

    /** The journal row: "โยนไม้ปัว · ศักดิ์ครบสาม". */
    fun journalTitle(rite: PuaRite): String

    /** The journal row's status line: [meaning], or that the rite was left before it was over. */
    fun journalMeaning(rite: PuaRite): String
    val journalAction: String

    /** The brand at the foot of the share card. */
    val shareBrand: String

    /** The two ways to ask, and the rule of each in a few words. */
    fun modeName(mode: PuaMode): String
    fun modeRule(mode: PuaMode): String

    /** A yes-or-no question on [topic], shown faintly in the empty question field. */
    fun example(topic: QuestionCategory): String

    /** The answer, large: "ใช่". */
    fun answerTitle(outcome: PuaOutcome): String

    /** What the temple calls a toss: "ศักดิ์". */
    fun tossName(result: PuaResult): String

    /** Under the answer: what the toss is called and how the blocks fell. */
    fun answerLine(rite: PuaRite): String

    /** The words for an answer, on [topic] or on anything; use [answer] to pick the one a rite shows. */
    fun answers(outcome: PuaOutcome, topic: QuestionCategory?): List<String>

    /** On a big matter that ended early: the saks before do not count. Null when there were none. */
    fun saksBefore(rite: PuaRite): String?

    /** A big matter under way. */
    fun sakCount(saks: Int): String
    fun saksLeft(left: Int): String
    fun tossNumber(n: Int): String
    val tossing: String

    /** After a laugh: the same question again, in better words or, for a silent prayer, with a steadier heart. */
    val reword: String
    val tossAnew: String

    /** Above the button that carries the question on to the I Ching; null after a laugh, which has no answer to act on. */
    fun ichingInvite(outcome: PuaOutcome): String?
    val askIChingInstead: String
    val otherQuestion: String

    /** The journal row: "ใช่ · ถามเร็ว", or that the rite was left before it was over. */
    fun rowTitle(rite: PuaRite): String
    val filterPua: String
}

/**
 * The words a rite shows. Picked by when it began, so the journal finds the same ones again. A laugh at a silent
 * prayer never speaks of the wording, since there was none.
 */
fun PuaStrings.answer(outcome: PuaOutcome, topic: QuestionCategory?, silent: Boolean, startedAtMillis: Long): String {
    val words = answers(outcome, topic)
    if (outcome == PuaOutcome.LAUGH && silent) return words.last()
    return words[startedAtMillis.mod(words.size)]
}

object ThPuaStrings : PuaStrings {
    private val lang = AppLanguage.TH
    private fun n(count: Int) = formatNumber(count, lang)
    private val needed = n(PUA_SAKS_NEEDED)

    override val title = "โยนไม้ปัว"
    override val cardTagline = "ใช่หรือไม่"
    override val cardBody = "ตั้งคำถามที่ตอบได้ว่าใช่หรือไม่ แล้วโยนไม้ปัวถามเทพ"
    override val intro = cardBody
    override val questionHint = "พิมพ์คำถามใช่หรือไม่ หรืออธิษฐานในใจก็ได้"
    override val silentPrayer = "อธิษฐานในใจ"
    override val tossPrompt = "แตะไม้ปัว หรือเขย่าโทรศัพท์"
    override val toss = "โยนไม้ปัว"
    override val tossOn = "โยนต่อ"
    override fun headline(rite: PuaRite) = when {
        !rite.done -> "ศักดิ์ · ครั้งที่ ${n(rite.saks)} จาก $needed"
        rite.confirmed -> "ศักดิ์ครบสาม · เทพตอบรับ"
        rite.last == PuaResult.LAUGH -> "หัวเราะ · ยังไม่ตอบ"
        else -> "ไม่ · เทพไม่รับ"
    }
    override fun meaning(rite: PuaRite) = when {
        !rite.done -> "โยนต่ออีก ${n(PUA_SAKS_NEEDED - rite.saks)} ครั้ง ถ้าได้ศักดิ์ทุกครั้ง จึงนับว่าเทพตอบรับ"
        rite.confirmed -> "ใช่ หรือทำได้"
        rite.last == PuaResult.LAUGH -> "คำถามยังไม่ชัด ลองถามใหม่ให้ชัดขึ้น"
        else -> "ไม่ใช่ หรือยังไม่ควรในตอนนี้"
    }
    override fun faces(result: PuaResult) = when (result) {
        PuaResult.SAK -> "หงายหนึ่ง คว่ำหนึ่ง"
        PuaResult.LAUGH -> "หงายทั้งคู่"
        PuaResult.NO -> "คว่ำทั้งคู่"
    }
    override fun riteNote(rite: PuaRite) =
        if (rite.done && !rite.confirmed && rite.saks > 0) "ได้ศักดิ์ ${n(rite.saks)} ครั้งก่อนหน้า แต่ยังไม่ครบสามครั้ง จึงยังไม่นับ" else null
    override val askIChingNote = "อยากรู้ว่าควรทำอย่างไรต่อ ให้อี้จิงช่วยชี้ทาง"
    override val askIChing = "ถามอี้จิงต่อ"
    override val newQuestion = "ถามคำถามใหม่"
    override val share = "แชร์ผล"
    override val saved = "บันทึกลงบันทึกชะตาแล้ว"
    override fun journalTitle(rite: PuaRite) = "โยนไม้ปัว · " + when {
        !rite.done -> "ศักดิ์ ${n(rite.saks)} ใน $needed"
        else -> headline(rite).substringBefore(" ·")
    }
    override fun journalMeaning(rite: PuaRite) = if (rite.done) meaning(rite) else "โยนไม่ครบสามครั้ง"
    override val journalAction = "โยนอีก"
    override val shareBrand = "อี้จิง AI · ไม้ปัว"

    override fun modeName(mode: PuaMode) = when (mode) {
        PuaMode.QUICK -> "ถามเร็ว"
        PuaMode.BIG -> "เรื่องใหญ่"
    }
    override fun modeRule(mode: PuaMode) = when (mode) {
        PuaMode.QUICK -> "โยนครั้งเดียวรู้ผล"
        PuaMode.BIG -> "ต้องได้ $needed ศักดิ์ติดกัน"
    }
    override fun example(topic: QuestionCategory) = when (topic) {
        QuestionCategory.WORK -> "เช่น ควรย้ายงานปีนี้ไหม"
        QuestionCategory.LOVE -> "เช่น ควรบอกความในใจไหม"
        QuestionCategory.MONEY -> "เช่น ควรซื้อของชิ้นใหญ่ช่วงนี้ไหม"
        QuestionCategory.DECISION -> "เช่น ควรตอบตกลงไหม"
        QuestionCategory.MIND -> "เช่น ควรหยุดพักสักระยะไหม"
        QuestionCategory.NEWYEAR -> questionHint
    }
    override fun answerTitle(outcome: PuaOutcome) = when (outcome) {
        PuaOutcome.YES -> "ใช่"
        PuaOutcome.NO -> "ยังไม่ควร"
        PuaOutcome.LAUGH -> "เทพยังไม่ตอบ"
    }
    override fun tossName(result: PuaResult) = when (result) {
        PuaResult.SAK -> "ศักดิ์"
        PuaResult.LAUGH -> "หัวเราะ"
        PuaResult.NO -> "ไม่"
    }
    override fun answerLine(rite: PuaRite) = rite.last?.let { last ->
        val name = if (rite.confirmed && rite.mode == PuaMode.BIG) "ศักดิ์ครบสาม" else tossName(last)
        "$name · ${faces(last)}"
    }.orEmpty()
    override fun answers(outcome: PuaOutcome, topic: QuestionCategory?) = when (outcome) {
        PuaOutcome.YES -> when (topic) {
            QuestionCategory.WORK -> listOf("ทางข้างหน้าเปิดให้เดิน เตรียมตัวให้พร้อม แล้วลงมือได้", "จังหวะของงานเอื้ออยู่ เริ่มจากส่วนที่ทำได้ก่อน")
            QuestionCategory.LOVE -> listOf("ใจที่จริงแท้มีผู้รับฟัง พูดออกไปอย่างอ่อนโยนได้", "เดินเข้าหากันได้ ให้เกียรติใจของอีกฝ่ายเสมอ")
            QuestionCategory.MONEY -> listOf("ทำได้ตามกำลังที่มี วางแผนให้รอบคอบแล้วค่อยเริ่ม", "เรื่องนี้ไปต่อได้ อย่าลืมเผื่อส่วนที่ต้องเก็บไว้")
            QuestionCategory.DECISION -> listOf("ใจท่านมีคำตอบอยู่แล้ว เดินตามนั้นได้", "เลือกทางนี้ได้ แล้ววางความลังเลลง")
            QuestionCategory.MIND -> listOf("ทำเพื่อใจตัวเองได้ ท่านสมควรได้รับความสงบ", "เดินตามสิ่งที่ทำให้ใจเบาลงได้")
            QuestionCategory.NEWYEAR, null -> listOf("สิ่งที่ตั้งใจไว้ทำได้ ลงมือด้วยใจที่มั่นคง", "ทางนี้เปิดอยู่ ก้าวไปทีละก้าวอย่างมีสติ")
        }
        PuaOutcome.NO -> when (topic) {
            QuestionCategory.WORK -> listOf("ยังไม่ใช่จังหวะของเรื่องนี้ รักษาสิ่งที่มีอยู่ให้มั่นคงก่อน", "อย่าเพิ่งเร่ง เก็บแรงและข้อมูลให้มากกว่านี้")
            QuestionCategory.LOVE -> listOf("ให้เวลากับใจทั้งสองฝ่ายก่อน ยังไม่ต้องรีบ", "ฟังให้มากขึ้นก่อนตัดสินใจเรื่องนี้")
            QuestionCategory.MONEY -> listOf("เก็บเงินไว้กับตัวก่อน ยังไม่ใช่เวลาของเรื่องนี้", "ชะลอไว้ก่อน แล้วทบทวนตัวเลขอีกครั้ง")
            QuestionCategory.DECISION -> listOf("ยังไม่ต้องตัดสินใจวันนี้ ปล่อยให้เรื่องชัดขึ้นเอง", "ทางนี้ยังไม่เหมาะ ลองมองทางเลือกอื่นด้วย")
            QuestionCategory.MIND -> listOf("อย่าเพิ่งกดดันตัวเอง พักก่อน และคุยกับคนที่ไว้ใจ", "เรื่องนี้รอได้ ดูแลใจและร่างกายของท่านก่อน")
            QuestionCategory.NEWYEAR, null -> listOf("ยังไม่ใช่ตอนนี้ การรอก็เป็นทางเดินอย่างหนึ่ง", "พักเรื่องนี้ไว้ก่อน แล้วมองหาทางอื่นที่เบากว่า")
        }
        PuaOutcome.LAUGH -> listOf(
            "คำถามอาจกว้างไป ลองระบุเวลาหรือเรื่องให้ชัดขึ้น แล้วถามอีกครั้ง",
            "ลองถามทีละเรื่อง ให้ตอบได้ว่าใช่หรือไม่ แล้วโยนใหม่",
            "ใจอาจยังไม่นิ่ง หายใจลึก ๆ ตั้งจิตถึงเรื่องเดียว แล้วโยนใหม่",
        )
    }
    override fun saksBefore(rite: PuaRite) =
        if (rite.done && !rite.confirmed && rite.saks > 0) "ได้ศักดิ์มาแล้ว ${n(rite.saks)} ครั้ง แต่ยังไม่ครบสาม" else null
    override fun sakCount(saks: Int) = "ได้ศักดิ์ครั้งที่ ${n(saks)}"
    override fun saksLeft(left: Int) = "อีก ${n(left)} ครั้ง เทพจึงตอบรับ"
    override fun tossNumber(n: Int) = "โยนครั้งที่ ${formatNumber(n, lang)}"
    override val tossing = "กำลังโยน…"
    override val reword = "ปรับคำถามแล้วโยนใหม่"
    override val tossAnew = "ตั้งจิตแล้วโยนใหม่"
    override fun ichingInvite(outcome: PuaOutcome) = when (outcome) {
        PuaOutcome.YES -> "ให้อี้จิงบอกว่าควรเริ่มอย่างไรดี"
        PuaOutcome.NO -> "ให้อี้จิงบอกว่าควรรอ หรือทำอย่างไรแทน"
        PuaOutcome.LAUGH -> null
    }
    override val askIChingInstead = "ถามอี้จิงแทน"
    override val otherQuestion = "ถามเรื่องอื่น"
    override fun rowTitle(rite: PuaRite) = rite.outcome?.let { "${answerTitle(it)} · ${modeName(rite.mode)}" } ?: "โยนไม่ครบสามครั้ง"
    override val filterPua = "ไม้ปัว"
}

object EnPuaStrings : PuaStrings {
    private val needed = PUA_SAKS_NEEDED

    override val title = "Moon blocks"
    override val cardTagline = "Yes or no"
    override val cardBody = "Ask a question that has a yes-or-no answer, then toss the moon blocks to ask the gods."
    override val intro = cardBody
    override val questionHint = "Type a yes-or-no question, or pray in silence"
    override val silentPrayer = "A silent prayer"
    override val tossPrompt = "Tap the blocks or shake your phone"
    override val toss = "Toss the blocks"
    override val tossOn = "Toss again"
    override fun headline(rite: PuaRite) = when {
        !rite.done -> "Sacred · ${rite.saks} of $needed"
        rite.confirmed -> "Three sacred · the gods agree"
        rite.last == PuaResult.LAUGH -> "Laughing · no answer yet"
        else -> "No · the gods decline"
    }
    override fun meaning(rite: PuaRite) = when {
        !rite.done -> {
            val left = needed - rite.saks
            "Toss $left more ${if (left == 1) "time" else "times"}. If every toss is sacred, the gods agree."
        }
        rite.confirmed -> "Yes, or go ahead."
        rite.last == PuaResult.LAUGH -> "The question is not clear yet. Ask it again more clearly."
        else -> "No, or not for now."
    }
    override fun faces(result: PuaResult) = when (result) {
        PuaResult.SAK -> "One up, one down"
        PuaResult.LAUGH -> "Both face up"
        PuaResult.NO -> "Both face down"
    }
    override fun riteNote(rite: PuaRite) =
        if (rite.done && !rite.confirmed && rite.saks > 0) {
            if (rite.saks == 1) "1 sacred toss came first, but not $needed, so it does not count." else "${rite.saks} sacred tosses came first, but not $needed, so they do not count."
        } else {
            null
        }
    override val askIChingNote = "Want to know what to do next? Let the I Ching show the way."
    override val askIChing = "Ask the I Ching"
    override val newQuestion = "Ask a new question"
    override val share = "Share the result"
    override val saved = "Saved to your journal"
    override fun journalTitle(rite: PuaRite) = "Moon blocks · " + when {
        !rite.done -> "${rite.saks} of $needed sacred"
        else -> headline(rite).substringBefore(" ·")
    }
    override fun journalMeaning(rite: PuaRite) = if (rite.done) meaning(rite) else "Stopped before $needed tosses."
    override val journalAction = "Toss again"
    override val shareBrand = "I Ching AI · Moon blocks"

    override fun modeName(mode: PuaMode) = when (mode) {
        PuaMode.QUICK -> "Quick question"
        PuaMode.BIG -> "Big matter"
    }
    override fun modeRule(mode: PuaMode) = when (mode) {
        PuaMode.QUICK -> "One toss, one answer"
        PuaMode.BIG -> "$needed sacred tosses in a row"
    }
    override fun example(topic: QuestionCategory) = when (topic) {
        QuestionCategory.WORK -> "e.g. Should I change jobs this year?"
        QuestionCategory.LOVE -> "e.g. Should I say how I feel?"
        QuestionCategory.MONEY -> "e.g. Should I make a big purchase now?"
        QuestionCategory.DECISION -> "e.g. Should I say yes?"
        QuestionCategory.MIND -> "e.g. Should I take a break for a while?"
        QuestionCategory.NEWYEAR -> questionHint
    }
    override fun answerTitle(outcome: PuaOutcome) = when (outcome) {
        PuaOutcome.YES -> "Yes"
        PuaOutcome.NO -> "Not yet"
        PuaOutcome.LAUGH -> "No answer yet"
    }
    override fun tossName(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Sacred"
        PuaResult.LAUGH -> "Laughing"
        PuaResult.NO -> "No"
    }
    override fun answerLine(rite: PuaRite) = rite.last?.let { last ->
        val name = if (rite.confirmed && rite.mode == PuaMode.BIG) "Three sacred" else tossName(last)
        "$name · ${faces(last)}"
    }.orEmpty()
    override fun answers(outcome: PuaOutcome, topic: QuestionCategory?) = when (outcome) {
        PuaOutcome.YES -> when (topic) {
            QuestionCategory.WORK -> listOf("The way ahead is open. Prepare well, then begin.", "The timing favours your work. Start with the part you can do now.")
            QuestionCategory.LOVE -> listOf("A true heart will be heard. Speak, and speak gently.", "You may draw closer. Always honour the other's heart.")
            QuestionCategory.MONEY -> listOf("It can be done within your means. Plan with care, then begin.", "This may go ahead. Remember to keep some aside.")
            QuestionCategory.DECISION -> listOf("Your heart already knows. Follow it.", "You may choose this way, and lay your doubts down.")
            QuestionCategory.MIND -> listOf("Do this for yourself. You deserve some peace.", "Follow what makes your heart lighter.")
            QuestionCategory.NEWYEAR, null -> listOf("What you intend can be done. Begin with a steady heart.", "This way is open. Take it one mindful step at a time.")
        }
        PuaOutcome.NO -> when (topic) {
            QuestionCategory.WORK -> listOf("This is not its moment. Keep what you have steady first.", "Do not rush. Gather more strength and more facts.")
            QuestionCategory.LOVE -> listOf("Give both hearts time. There is no hurry.", "Listen a little more before you decide.")
            QuestionCategory.MONEY -> listOf("Keep your money close for now. This is not its time.", "Slow down, and go over the numbers again.")
            QuestionCategory.DECISION -> listOf("You need not decide today. Let things grow clearer.", "This way does not suit yet. Look at the other choices too.")
            QuestionCategory.MIND -> listOf("Do not press yourself. Rest first, and talk with someone you trust.", "This can wait. Look after your heart and body first.")
            QuestionCategory.NEWYEAR, null -> listOf("Not now. Waiting is also a way forward.", "Set this aside for a while, and look for a lighter way.")
        }
        PuaOutcome.LAUGH -> listOf(
            "The question may be too wide. Name a time or a matter, then ask again.",
            "Ask one thing at a time, one that yes or no can answer, then toss again.",
            "Your heart may not be still yet. Breathe deeply, hold one matter in mind, then toss again.",
        )
    }
    override fun saksBefore(rite: PuaRite) = when {
        !rite.done || rite.confirmed || rite.saks == 0 -> null
        rite.saks == 1 -> "1 sacred toss came first, but not $needed."
        else -> "${rite.saks} sacred tosses came first, but not $needed."
    }
    override fun sakCount(saks: Int) = "Sacred toss $saks"
    override fun saksLeft(left: Int) = "$left more, and the gods agree"
    override fun tossNumber(n: Int) = "Toss $n of $needed"
    override val tossing = "Tossing…"
    override val reword = "Reword and toss again"
    override val tossAnew = "Settle and toss again"
    override fun ichingInvite(outcome: PuaOutcome) = when (outcome) {
        PuaOutcome.YES -> "Let the I Ching show how best to begin"
        PuaOutcome.NO -> "Let the I Ching show whether to wait, or what to do instead"
        PuaOutcome.LAUGH -> null
    }
    override val askIChingInstead = "Ask the I Ching"
    override val otherQuestion = "Ask something else"
    override fun rowTitle(rite: PuaRite) = rite.outcome?.let { "${answerTitle(it)} · ${modeName(rite.mode)}" } ?: "Stopped before $needed tosses"
    override val filterPua = "Moon blocks"
}
