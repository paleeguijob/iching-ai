package com.iching.ai.ui.strings

/** One run of a prayer; [blank] marks a part the seeker fills in themselves, such as their own name. */
data class PrayerPart(val text: String, val blank: Boolean = false)

/** A prayer as lines of parts. [spoken] is the text read aloud, with each blank as its own words. */
data class PrayerText(val lines: List<List<PrayerPart>>) {
    val spoken: String get() = lines.joinToString("\n") { line -> line.joinToString("") { it.text } }
}

/** The prayer said before every reading, for the I Ching and for Siam Si. */
interface PrayerStrings {
    val title: String
    val how: String
    val listen: String
    val listenStop: String
    val prayedIching: String
    val prayedSiamsi: String
    val notReady: String

    /** [question] is what the seeker typed; blank asks about what they hold in mind. */
    fun iching(question: String): PrayerText

    fun siamsi(setName: String): PrayerText
}

private fun t(text: String) = PrayerPart(text)
private fun blank(text: String) = PrayerPart(text, blank = true)

object ThPrayerStrings : PrayerStrings {
    override val title = "ตั้งจิตอธิษฐาน"
    override val how = "กล่าวในใจหรือออกเสียงก็ได้"
    override val listen = "ฟังคำอธิษฐาน"
    override val listenStop = "หยุดฟัง"
    override val prayedIching = "อธิษฐานแล้ว เริ่มโยนเหรียญ"
    override val prayedSiamsi = "อธิษฐานแล้ว เริ่มเขย่า"
    override val notReady = "ยังไม่พร้อม"

    override fun iching(question: String) = PrayerText(
        listOf(
            listOf(t("ข้าพเจ้า "), blank("(ชื่อ นามสกุล)")),
            // Short lines broken at the pauses, so the text never wraps mid-phrase ("ชี้ / ทางแก่").
            listOf(t("ขอคารวะฟ้าและดิน")),
            listOf(t("ผู้รู้แจ้งในความเปลี่ยนแปลงทั้งปวง")),
            if (question.isBlank()) {
                listOf(t("ข้าพเจ้าตั้งจิตถามเรื่อง "), blank("(เรื่องที่ตั้งจิตไว้)"))
            } else {
                listOf(t("ข้าพเจ้าตั้งจิตถามเรื่อง “${question.trim()}”"))
            },
            listOf(t("ขอเหรียญทั้งสามที่จะโยนหกครั้งนี้")),
            listOf(t("ชี้ทางแก่ข้าพเจ้าด้วยเถิด")),
        ),
    )

    override fun siamsi(setName: String) = PrayerText(
        listOf(
            listOf(t("ข้าพเจ้า "), blank("(ชื่อ นามสกุล)")),
            listOf(t("ขอน้อมจิตอธิษฐาน")),
            listOf(t("ต่อสิ่งศักดิ์สิทธิ์ทั้งหลาย")),
            listOf(t("ข้าพเจ้ามีเรื่องค้างคาใจ")),
            listOf(t("คือเรื่อง "), blank("(นึกถึงเรื่องนั้น)")),
            listOf(t("ขอ${setName}")),
            listOf(t("ที่จะเสี่ยงต่อไปนี้")),
            listOf(t("ชี้ทางที่ถูกที่ควรแก่ข้าพเจ้าด้วยเถิด")),
        ),
    )
}

object EnPrayerStrings : PrayerStrings {
    override val title = "Make your prayer"
    override val how = "Say it silently or aloud"
    override val listen = "Listen to the prayer"
    override val listenStop = "Stop"
    override val prayedIching = "I have prayed. Toss the coins"
    override val prayedSiamsi = "I have prayed. Shake the sticks"
    override val notReady = "Not yet"

    override fun iching(question: String) = PrayerText(
        listOf(
            listOf(t("I, "), blank("(your name)"), t(",")),
            listOf(t("bow to Heaven and Earth, who know every change.")),
            if (question.isBlank()) {
                listOf(t("I ask about "), blank("(what I hold in mind)"), t("."))
            } else {
                listOf(t("I ask: “${question.trim()}”"))
            },
            listOf(t("May these three coins, tossed six times, show me the way.")),
        ),
    )

    override fun siamsi(setName: String) = PrayerText(
        listOf(
            listOf(t("I, "), blank("(your name)"), t(",")),
            listOf(t("pray with an open heart to all that is sacred.")),
            listOf(t("Something weighs on my mind: "), blank("(think of it now)"), t(".")),
            listOf(t("May the $setName I am about to draw show me the right path.")),
        ),
    )
}
