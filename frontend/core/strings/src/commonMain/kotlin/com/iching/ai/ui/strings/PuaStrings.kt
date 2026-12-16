package com.iching.ai.ui.strings

import com.iching.ai.domain.siamsi.PuaResult

/** The moon blocks on their own: a yes-or-no question answered by one toss, with no AI. */
interface PuaStrings {
    val title: String
    val cardTagline: String
    val cardBody: String
    val intro: String
    val questionHint: String
    val tossPrompt: String
    val toss: String

    /** "ศักดิ์ · เทพตอบรับ": the name of the result and what it says, large on the result card. */
    fun headline(result: PuaResult): String

    /** What the answer means for the question, in plain words. */
    fun meaning(result: PuaResult): String

    /** How the two blocks fell: "คว่ำหนึ่ง หงายหนึ่ง". */
    fun faces(result: PuaResult): String

    /** Under the result: change the question to ask again, rather than tossing until the answer pleases. */
    val askAgainNote: String
    val tossAgain: String
    val newQuestion: String
    val share: String
    val saved: String
    val disclaimer: String

    /** The journal row: "โยนไม้ปัว · ศักดิ์". */
    fun journalTitle(result: PuaResult): String
    val journalAction: String

    /** The brand at the foot of the share card. */
    val shareBrand: String
}

object ThPuaStrings : PuaStrings {
    override val title = "โยนไม้ปัว"
    override val cardTagline = "ถามใช่หรือไม่ ด้วยไม้ปัวคู่"
    override val cardBody = "ตั้งคำถามที่ตอบได้ว่าใช่หรือไม่ แล้วโยนไม้ปัวถามเทพ"
    override val intro = "ตั้งคำถามที่ตอบได้ว่าใช่หรือไม่ แล้วโยนไม้ปัวถามเทพ"
    override val questionHint = "พิมพ์คำถาม หรืออธิษฐานในใจก็ได้"
    override val tossPrompt = "แตะไม้ปัว หรือเขย่าโทรศัพท์เพื่อโยน"
    override val toss = "โยนไม้ปัว"
    override fun headline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "ศักดิ์ · เทพตอบรับ"
        PuaResult.LAUGH -> "หัวเราะ · ยังไม่ตอบ"
        PuaResult.NO -> "ไม่ · เทพไม่รับ"
    }
    override fun meaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "ใช่ หรือทำได้"
        PuaResult.LAUGH -> "คำถามยังไม่ชัด ลองถามใหม่ให้ชัดขึ้น"
        PuaResult.NO -> "ไม่ใช่ หรือยังไม่ควรในตอนนี้"
    }
    override fun faces(result: PuaResult) = when (result) {
        PuaResult.SAK -> "คว่ำหนึ่ง หงายหนึ่ง"
        PuaResult.LAUGH -> "หงายทั้งคู่"
        PuaResult.NO -> "คว่ำทั้งคู่"
    }
    override val askAgainNote = "ถ้าจะถามอีก ให้ถามเรื่องใหม่ หรือถามให้ชัดขึ้น ไม่ควรโยนซ้ำจนกว่าจะได้คำตอบที่อยากได้"
    override val tossAgain = "โยนอีกครั้ง"
    override val newQuestion = "ถามคำถามใหม่"
    override val share = "แชร์ผล"
    override val saved = "บันทึกลงบันทึกชะตาแล้ว"
    override val disclaimer = "การโยนไม้ปัวเพื่อความบันเทิงและการสะท้อนคิด ไม่ใช่คำแนะนำทางการแพทย์ กฎหมาย หรือการเงิน"
    override fun journalTitle(result: PuaResult) = "โยนไม้ปัว · ${headline(result).substringBefore(" ·")}"
    override val journalAction = "โยนอีก"
    override val shareBrand = "อี้จิง AI · ไม้ปัว"
}

object EnPuaStrings : PuaStrings {
    override val title = "Moon blocks"
    override val cardTagline = "Ask a yes-or-no question"
    override val cardBody = "Ask a question that has a yes-or-no answer, then toss the moon blocks to ask the gods."
    override val intro = "Ask a question that has a yes-or-no answer, then toss the moon blocks to ask the gods."
    override val questionHint = "Type your question, or pray in silence"
    override val tossPrompt = "Tap the blocks or shake your phone to toss"
    override val toss = "Toss the blocks"
    override fun headline(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Sacred · the gods agree"
        PuaResult.LAUGH -> "Laughing · no answer yet"
        PuaResult.NO -> "No · the gods decline"
    }
    override fun meaning(result: PuaResult) = when (result) {
        PuaResult.SAK -> "Yes, or go ahead."
        PuaResult.LAUGH -> "The question is not clear yet. Ask it again more clearly."
        PuaResult.NO -> "No, or not for now."
    }
    override fun faces(result: PuaResult) = when (result) {
        PuaResult.SAK -> "One down, one up"
        PuaResult.LAUGH -> "Both face up"
        PuaResult.NO -> "Both face down"
    }
    override val askAgainNote = "To ask again, ask something new or ask more clearly. Do not keep tossing until you get the answer you want."
    override val tossAgain = "Toss again"
    override val newQuestion = "Ask a new question"
    override val share = "Share the result"
    override val saved = "Saved to your journal"
    override val disclaimer = "The moon blocks are for entertainment and reflection, not medical, legal or financial advice."
    override fun journalTitle(result: PuaResult) = "Moon blocks · ${headline(result).substringBefore(" ·")}"
    override val journalAction = "Toss again"
    override val shareBrand = "I Ching AI · Moon blocks"
}
