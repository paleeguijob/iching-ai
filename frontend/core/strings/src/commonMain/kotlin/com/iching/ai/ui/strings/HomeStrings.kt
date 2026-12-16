package com.iching.ai.ui.strings

import com.iching.ai.domain.model.AppLanguage

/** Home and its method cards, the I Ching page, the pre-cast sheet, the streak line and the year campaign line; also the tab names. */
interface HomeStrings {
    val tabAsk: String
    val tabLibrary: String
    val tabJournal: String

    val appName: String
    val modeIching: String
    val modeSiamsi: String
    val hubQuestion: String
    /** Home: the sage's speech bubble that opens today's hexagram. */
    val dailyBubbleLabel: String
    val dailyBubbleCta: String
    fun dailyBubbleDescription(name: String): String
    val yearBubbleLabel: String
    fun yearBubbleDescription(name: String): String
    val ichingCardBody: String
    val siamsiCardBody: String
    /** Short line under the method's name on its Home card; the full body stays for screen readers. */
    val ichingCardTagline: String
    val siamsiCardTagline: String
    /** Home's year tile: its name with the Buddhist-era year in Thai, or alone when [year] (Gregorian) is unknown. */
    fun yearCardTitle(year: Int?): String
    val yearCardTagline: String
    /** Read by screen readers for the whole year tile. */
    val yearCardBody: String
    val tabMore: String
    val askPlaceholder: String
    val yearPlaceholder: String
    val askYearTitle: String

    val ritualPrompt: String
    val ritualCaption: String


    val startButton: String
    val startButtonDeciding: String


    val preCastBlankQuestion: String
    val preCastAdTitle: String
    val preCastAdBody: String
    val preCastWatchAd: String
    val preCastWithoutWords: String
    val preCastReady: String
    val siamsiPreCastWatchAd: String
    val siamsiPreCastWithoutWords: String
    val siamsiPreCastReady: String
    val preCastUpsellTitle: String
    val preCastUpsellBody: String
    val preCastReadyTitle: String
    val productsFailed: String
    val adUnavailableOrScripture: String

    val streakStart: String
    fun streakDayLabel(n: Int): String
    fun streakRun(days: Int): String
    fun streakKeep(run: String): String
    fun streakBest(run: String, best: Int): String
    fun streakNextTheme(run: String, daysLeft: Int, themeLabel: String): String

    fun campaignNew(year: Int): String
    fun campaignCast(hexagramName: String): String
    val campaignActionCast: String
    val campaignActionView: String
}

object ThHomeStrings : HomeStrings {
    private val lang = AppLanguage.TH

    override val tabAsk = "หน้าแรก"
    override val tabLibrary = "คัมภีร์"
    override val tabJournal = "บันทึกชะตา"

    override val appName = "อี้จิง"
    override val modeIching = "อี้จิง"
    override val modeSiamsi = "เซียมซี"
    override val hubQuestion = "วันนี้จะเสี่ยงทาย\nด้วยวิธีใด"
    override val dailyBubbleLabel = "กวาวันนี้"
    override val dailyBubbleCta = "แตะดูคำทำนาย"
    override fun dailyBubbleDescription(name: String) = "กวาวันนี้ $name แตะเพื่ออ่านคำทำนายประจำวัน"
    override val yearBubbleLabel = "กวาปีนี้ของท่าน"
    override fun yearBubbleDescription(name: String) = "กวาประจำปีของท่าน $name แตะเพื่ออ่านคำทำนายประจำปี"
    override val ichingCardBody = "ถามคำถาม โยนเหรียญ ๖ ครั้ง อ่านคัมภีร์และคำชี้แนะจากนักพรต"
    override val siamsiCardBody = "เลือกตำรา อธิษฐาน เขย่ากระบอก รับใบเซียมซีพร้อมคำแปล"
    override val ichingCardTagline = "โยนเหรียญ ๖ ครั้ง\nฟังคำชี้แนะจากนักพรต"
    override val siamsiCardTagline = "เขย่ากระบอกเซียมซี\nรับใบพร้อมคำแปล"
    override fun yearCardTitle(year: Int?) = if (year == null) "ดวงปี" else "ดวงปี ${formatNumber(year + 543, lang)}"
    // Word joiner keeps "ของท่าน" together when a large font wraps the line.
    override val yearCardTagline = "กวาประจำปีของ\u2060ท่าน"
    override val yearCardBody = "โยนเหรียญรับกวาประจำปี แล้วถามนักพรตเรื่องปีนี้"
    override val tabMore = "อื่นๆ"
    override val askPlaceholder = "พิมพ์คำถาม หรือเว้นว่างไว้อธิษฐานในใจ"
    override val yearPlaceholder = "พิมพ์สิ่งที่ค้างคาใจ หรือเว้นว่างไว้เพื่ออธิษฐานในใจ..."
    override val askYearTitle = "ถามนักพรตเรื่องปีนี้"

    override val ritualPrompt = "มีเรื่องใดค้างใจ"
    override val ritualCaption = "ตั้งจิตถึงเรื่องนั้น แล้วแตะเหรียญเพื่อโยน ๖ ครั้ง"


    override val startButton = "เริ่มเสี่ยงทาย"
    override val startButtonDeciding = "กำลังตั้งจิต..."


    override val preCastBlankQuestion = "อธิษฐานในใจ"
    override val preCastAdTitle = "รับคำชี้แนะจากนักพรต"
    override val preCastAdBody = "ชมโฆษณาสั้น ๆ เพื่อรับคำชี้แนะจากนักพรตสำหรับการเสี่ยงทายครั้งนี้"
    override val preCastWatchAd = "ชมโฆษณาสั้น แล้วเริ่มเสี่ยงทาย"
    override val preCastWithoutWords = "เสี่ยงทาย อ่านตัวบทคัมภีร์อย่างเดียว"
    override val preCastReady = "เริ่มเสี่ยงทาย"
    override val siamsiPreCastWatchAd = "ชมโฆษณาสั้น แล้วแปลความหมาย"
    override val siamsiPreCastWithoutWords = "อ่านใบเซียมซีอย่างเดียว"
    override val siamsiPreCastReady = "แปลความหมาย"
    override val preCastUpsellTitle = "คำชี้แนะจากโฆษณาของวันนี้ครบแล้ว"
    override val preCastUpsellBody = "ท่านยังรับคำชี้แนะจากนักพรตสำหรับการเสี่ยงทายครั้งนี้ได้"
    override val preCastReadyTitle = "พร้อมรับคำชี้แนะแล้ว"
    override val productsFailed = "ยังโหลดแพ็กเกจจากร้านค้าไม่ได้ โปรดตรวจสอบอินเทอร์เน็ตแล้วลองใหม่"
    override val adUnavailableOrScripture = "ยังไม่มีโฆษณาพร้อมแสดง โปรดลองใหม่อีกครู่ หรือเสี่ยงทายอ่านตัวบทไปก่อน"

    override val streakStart = "เปิดอ่านกวาวันนี้ เพื่อเริ่มนับวันแรก"
    override fun streakDayLabel(n: Int) = formatNumber(n, lang)
    override fun streakRun(days: Int) = "ต่อเนื่อง ${formatNumber(days, lang)} วัน"
    override fun streakKeep(run: String) = "$run · เปิดอ่านกวาวันนี้เพื่อไม่ให้ขาด"
    override fun streakBest(run: String, best: Int) = "$run · ดีที่สุด ${formatNumber(best, lang)} วัน"
    override fun streakNextTheme(run: String, daysLeft: Int, themeLabel: String) =
        "$run · อีก ${formatNumber(daysLeft, lang)} วันปลดล็อกธีม$themeLabel"

    override fun campaignNew(year: Int) = "กวาประจำปี${zodiacYearLabel(year, lang)} · ยังไม่ได้เสี่ยง"
    override fun campaignCast(hexagramName: String) = "กวาประจำปีของท่าน: $hexagramName"
    override val campaignActionCast = "เสี่ยง"
    override val campaignActionView = "ดู"
}

object EnHomeStrings : HomeStrings {
    private val lang = AppLanguage.EN

    override val tabAsk = "Home"
    override val tabLibrary = "Library"
    override val tabJournal = "Journal"

    override val appName = "I Ching"
    override val modeIching = "I Ching"
    override val modeSiamsi = "Siam Si"
    override val hubQuestion = "How will you\nask today?"
    override val dailyBubbleLabel = "Today's hexagram"
    override val dailyBubbleCta = "Tap to read"
    override fun dailyBubbleDescription(name: String) = "Today's hexagram, $name. Tap to read today's message"
    override val yearBubbleLabel = "Your year"
    override fun yearBubbleDescription(name: String) = "Your year's hexagram, $name. Tap to read it"
    override val ichingCardBody = "Ask a question, toss the coins six times, read the scripture and the hermit's guidance"
    override val siamsiCardBody = "Choose a set, pray, shake the cylinder and receive a slip with its meaning"
    override val ichingCardTagline = "Toss the coins six times,\nhear the hermit's guidance"
    override val siamsiCardTagline = "Shake the cylinder,\ndraw a slip and its meaning"
    override fun yearCardTitle(year: Int?) = if (year == null) "Year ahead" else "Year $year"
    override val yearCardTagline = "Your hexagram for the year"
    override val yearCardBody = "Toss the coins for your year's hexagram, then ask the hermit about the year ahead"
    override val tabMore = "More"
    override val askPlaceholder = "Type a question, or ask in silence"
    override val yearPlaceholder = "Type what is on your mind, or leave it blank and ask silently..."
    override val askYearTitle = "Ask the hermit about this year"

    override val ritualPrompt = "What is on your mind?"
    override val ritualCaption = "Hold the question in mind, then tap the coins to toss six times"


    override val startButton = "Begin casting"
    override val startButtonDeciding = "Settling your mind..."


    override val preCastBlankQuestion = "Silent prayer"
    override val preCastAdTitle = "Get the hermit's guidance"
    override val preCastAdBody = "Watch a short ad to receive the hermit's guidance for this cast."
    override val preCastWatchAd = "Watch a short ad, then cast"
    override val preCastWithoutWords = "Cast and read the scripture only"
    override val preCastReady = "Begin casting"
    override val siamsiPreCastWatchAd = "Watch a short ad, then interpret"
    override val siamsiPreCastWithoutWords = "Read the slip only"
    override val siamsiPreCastReady = "Interpret"
    override val preCastUpsellTitle = "Today's ad-supported guidance is used up"
    override val preCastUpsellBody = "You can still receive the hermit's guidance for this cast."
    override val preCastReadyTitle = "Guidance is ready"
    override val productsFailed = "Plans could not be loaded from the store. Check your connection and try again."
    override val adUnavailableOrScripture = "No ad is ready right now. Try again shortly, or cast and read the scripture first."

    override val streakStart = "Open today's hexagram to start your streak"
    override fun streakDayLabel(n: Int) = formatNumber(n, lang)
    override fun streakRun(days: Int) = "$days-day streak"
    override fun streakKeep(run: String) = "$run · open today's hexagram to keep it going"
    override fun streakBest(run: String, best: Int) = "$run · best $best ${if (best == 1) "day" else "days"}"
    override fun streakNextTheme(run: String, daysLeft: Int, themeLabel: String) =
        "$run · $daysLeft more ${if (daysLeft == 1) "day" else "days"} to unlock the $themeLabel theme"

    override fun campaignNew(year: Int) = "Hexagram for the ${zodiacYearLabel(year, lang)} · not cast yet"
    override fun campaignCast(hexagramName: String) = "Your year hexagram: $hexagramName"
    override val campaignActionCast = "Cast"
    override val campaignActionView = "View"
}
