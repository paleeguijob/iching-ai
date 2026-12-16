package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.siamsi.PUA_SAKS_NEEDED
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
    val tossPrompt: String
    val toss: String

    /** After a sak that is not yet the third: the button for the next toss. */
    val tossOn: String

    /** Large on the result card: "ศักดิ์ · ครั้งที่ ๑ จาก ๓" while the rite goes on, "ศักดิ์ครบสาม · เทพตอบรับ" once it is over. */
    fun headline(rite: PuaRite): String

    /** What the rite says, in plain words; while it goes on, how many tosses are left. */
    fun meaning(rite: PuaRite): String

    /** How the two blocks of one toss fell: "คว่ำหนึ่ง หงายหนึ่ง". */
    fun faces(result: PuaResult): String

    /** Under a laugh or a no that came after saks: they do not count. Null when there were none. */
    fun riteNote(rite: PuaRite): String?

    /** Under the result: change the question to ask again, rather than tossing until the answer pleases. */
    val askAgainNote: String

    /** Above the button that carries the question on to the I Ching. */
    val askIChingNote: String
    val askIChing: String
    val tossAgain: String
    val newQuestion: String
    val share: String
    val saved: String
    val disclaimer: String

    /** The journal row: "โยนไม้ปัว · ศักดิ์ครบสาม". */
    fun journalTitle(rite: PuaRite): String

    /** The journal row's status line: [meaning], or that the rite was left before it was over. */
    fun journalMeaning(rite: PuaRite): String
    val journalAction: String

    /** The brand at the foot of the share card. */
    val shareBrand: String
}

object ThPuaStrings : PuaStrings {
    private val lang = AppLanguage.TH
    private fun n(count: Int) = formatNumber(count, lang)
    private val needed = n(PUA_SAKS_NEEDED)

    override val title = "โยนไม้ปัว"
    override val cardTagline = "ถามเทพ ใช่หรือไม่"
    override val cardBody = "ตั้งคำถามที่ตอบได้ว่าใช่หรือไม่ แล้วโยนไม้ปัวถามเทพ ต้องได้ศักดิ์ครบสามครั้งติดกัน จึงนับว่าเทพตอบรับ"
    override val intro = cardBody
    override val questionHint = "พิมพ์คำถาม หรืออธิษฐานในใจก็ได้"
    override val tossPrompt = "แตะไม้ปัว หรือเขย่าโทรศัพท์เพื่อโยน"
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
        PuaResult.SAK -> "คว่ำหนึ่ง หงายหนึ่ง"
        PuaResult.LAUGH -> "หงายทั้งคู่"
        PuaResult.NO -> "คว่ำทั้งคู่"
    }
    override fun riteNote(rite: PuaRite) =
        if (rite.done && !rite.confirmed && rite.saks > 0) "ได้ศักดิ์ ${n(rite.saks)} ครั้งก่อนหน้า แต่ยังไม่ครบสามครั้ง จึงยังไม่นับ" else null
    override val askAgainNote = "ถ้าจะถามอีก ให้ถามเรื่องใหม่ หรือถามให้ชัดขึ้น ไม่ควรโยนซ้ำจนกว่าจะได้คำตอบที่อยากได้"
    override val askIChingNote = "อยากรู้ว่าควรทำอย่างไรต่อ ให้อี้จิงช่วยชี้ทาง"
    override val askIChing = "ถามอี้จิงต่อ"
    override val tossAgain = "โยนอีกครั้ง"
    override val newQuestion = "ถามคำถามใหม่"
    override val share = "แชร์ผล"
    override val saved = "บันทึกลงบันทึกชะตาแล้ว"
    override val disclaimer = "การโยนไม้ปัวเพื่อความบันเทิงและการสะท้อนคิด ไม่ใช่คำแนะนำทางการแพทย์ กฎหมาย หรือการเงิน"
    override fun journalTitle(rite: PuaRite) = "โยนไม้ปัว · " + when {
        !rite.done -> "ศักดิ์ ${n(rite.saks)} ใน $needed"
        else -> headline(rite).substringBefore(" ·")
    }
    override fun journalMeaning(rite: PuaRite) = if (rite.done) meaning(rite) else "โยนไม่ครบสามครั้ง"
    override val journalAction = "โยนอีก"
    override val shareBrand = "อี้จิง AI · ไม้ปัว"
}

object EnPuaStrings : PuaStrings {
    private val needed = PUA_SAKS_NEEDED

    override val title = "Moon blocks"
    override val cardTagline = "Ask a yes-or-no question"
    override val cardBody = "Ask a question that has a yes-or-no answer, then toss the moon blocks to ask the gods. Only three sacred tosses in a row mean yes."
    override val intro = cardBody
    override val questionHint = "Type your question, or pray in silence"
    override val tossPrompt = "Tap the blocks or shake your phone to toss"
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
        PuaResult.SAK -> "One down, one up"
        PuaResult.LAUGH -> "Both face up"
        PuaResult.NO -> "Both face down"
    }
    override fun riteNote(rite: PuaRite) =
        if (rite.done && !rite.confirmed && rite.saks > 0) {
            if (rite.saks == 1) "1 sacred toss came first, but not $needed, so it does not count." else "${rite.saks} sacred tosses came first, but not $needed, so they do not count."
        } else {
            null
        }
    override val askAgainNote = "To ask again, ask something new or ask more clearly. Do not keep tossing until you get the answer you want."
    override val askIChingNote = "Want to know what to do next? Let the I Ching show the way."
    override val askIChing = "Ask the I Ching"
    override val tossAgain = "Start over"
    override val newQuestion = "Ask a new question"
    override val share = "Share the result"
    override val saved = "Saved to your journal"
    override val disclaimer = "The moon blocks are for entertainment and reflection, not medical, legal or financial advice."
    override fun journalTitle(rite: PuaRite) = "Moon blocks · " + when {
        !rite.done -> "${rite.saks} of $needed sacred"
        else -> headline(rite).substringBefore(" ·")
    }
    override fun journalMeaning(rite: PuaRite) = if (rite.done) meaning(rite) else "Stopped before $needed tosses."
    override val journalAction = "Toss again"
    override val shareBrand = "I Ching AI · Moon blocks"
}
