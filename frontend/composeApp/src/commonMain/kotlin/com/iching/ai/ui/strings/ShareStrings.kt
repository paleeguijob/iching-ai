package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage

/** The fixed text on the share cards and the share sheet; the seeker's question is never on a card. */
interface ShareStrings {
    /** The message sent with the card image, ending in the store link. */
    val shareText: String
    fun yearCardHeader(yearLabel: String): String
    fun number(n: Int): String
    fun sourceLine(sourceTitle: String): String
    val slipLabel: String
    val brand: String
    val brandSiamsi: String
    val aiLabel: String
    val failed: String
    val close: String
    val share: String

    /** The two grounds a card can stand on, picked under the preview. */
    val backgroundDawn: String
    val backgroundNight: String

    /** The reading card that opens over a new reading. */
    val waiting: String
    val save: String
    val saved: String
    val saveFailed: String

    /** The page a new reading opens on: the hermit writing, then the card. */
    val pageTitle: String
    val writing: String
    val waitingHint: String
    val cardGround: String
    val readInFull: String
    val readSlipInFull: String
    val closeTitle: String
    val closeSaved: String
    val closeUnsaved: String

    /** The hexagram's two trigrams by nature, upper first: "ดินเหนือไฟ", "Earth over Fire". */
    fun trigramPair(upper: String, lower: String): String
}

object ThShareStrings : ShareStrings {
    override val shareText = "เสี่ยงทายกับคัมภีร์อี้จิงได้ที่ https://play.google.com/store/apps/details?id=com.iching.ai"
    override fun yearCardHeader(yearLabel: String) = "กวาประจำปี$yearLabel"
    override fun number(n: Int) = formatNumber(n, AppLanguage.TH)
    override fun sourceLine(sourceTitle: String) = "ตำรา $sourceTitle"
    override val slipLabel = "ใบที่"
    override val brand = "อี้จิง"
    override val brandSiamsi = "อี้จิง AI · เซียมซี"
    override val aiLabel = "เนื้อหาสร้างโดย AI · เพื่อการสะท้อนคิด"
    override val failed = "แชร์ไม่สำเร็จ โปรดลองใหม่"
    override val close = "ปิด"
    override val share = "แชร์"
    override val waiting = "นักพรตกำลังพิจารณากวาของท่าน…"
    override val save = "บันทึกรูป"
    override val saved = "บันทึกรูปลงคลังภาพแล้ว"
    override val saveFailed = "บันทึกรูปไม่สำเร็จ โปรดลองใหม่"
    override val pageTitle = "คำทำนายของท่าน"
    override val writing = "นักพรตกำลังเขียนคำทำนายให้ท่าน"
    override val waitingHint = "ออกไปก่อนได้ กลับมาฟังคำทำนายต่อได้ที่บันทึกชะตา"
    override val cardGround = "พื้นการ์ด"
    override val readInFull = "ดูคำทำนายฉบับเต็ม"
    override val readSlipInFull = "อ่านใบเซียมซีฉบับเต็ม"
    override val closeTitle = "ปิดหน้าคำทำนาย?"
    override val closeSaved = "คำทำนายนี้เก็บไว้ในบันทึกชะตาแล้ว กลับไปอ่านได้ทุกเมื่อ"
    override val closeUnsaved = "คำทำนายนี้ไม่ได้บันทึกไว้ ปิดแล้วจะเปิดดูอีกไม่ได้"
    override val backgroundDawn = "รุ่งอรุณ"
    override val backgroundNight = "ราตรี"
    override fun trigramPair(upper: String, lower: String) = "${upper}เหนือ$lower"
}

object EnShareStrings : ShareStrings {
    override val shareText = "Consult the I Ching at https://play.google.com/store/apps/details?id=com.iching.ai"
    override fun yearCardHeader(yearLabel: String) = "Hexagram for the $yearLabel"
    override fun number(n: Int) = formatNumber(n, AppLanguage.EN)
    override fun sourceLine(sourceTitle: String) = "Source: $sourceTitle"
    override val slipLabel = "Slip"
    override val brand = "I Ching"
    override val brandSiamsi = "I Ching AI · Siam Si"
    override val aiLabel = "AI-generated content · for reflection"
    override val failed = "Sharing did not work. Please try again."
    override val close = "Close"
    override val share = "Share"
    override val waiting = "The hermit is reading your hexagram…"
    override val save = "Save image"
    override val saved = "Saved to your photos"
    override val saveFailed = "Could not save the image. Please try again."
    override val pageTitle = "Your reading"
    override val writing = "The hermit is writing your reading"
    override val waitingHint = "You can leave now and hear the reading later from your journal."
    override val cardGround = "Background"
    override val readInFull = "Read in full"
    override val readSlipInFull = "Read the full slip"
    override val closeTitle = "Close your reading?"
    override val closeSaved = "This reading is kept in your journal. You can read it again any time."
    override val closeUnsaved = "This reading was not saved. Once closed, it cannot be opened again."
    override val backgroundDawn = "Dawn"
    override val backgroundNight = "Night"
    override fun trigramPair(upper: String, lower: String) = "$upper over $lower"
}
