package com.iching.ai.domain.wish

/** The sage's reading of a wish, split by the headings the server asks the model for. */
data class WishSections(val path: String, val timing: String, val actions: List<String>, val caution: String, val reference: String)

/** The model's headings, in order and letter for letter, as in the server's WISH_SECTIONS. */
private val MARKERS = listOf("[ทางของคำขอ]", "[จังหวะเวลา]", "[สิ่งที่ควรทำ]", "[สิ่งที่ต้องระวัง]", "[อ้างอิง]")

/** "๑ ", "2. ", "3) " where an item of the actions may start: at the start or after a space or a line break. */
private val ITEM = Regex("""(?:^|\s)([๑-๙1-9])[.)]?\s+""")
private val LINE_ITEM = Regex("""(?:^|\n)[ \t]*([๑-๙1-9])[.)]?\s+""")

private fun digit(c: Char): Int = if (c in '1'..'9') c - '0' else c - '๐'

/** What a number inside a task counts: "๓ เดือน", "๒ บริษัท". */
private val COUNTED = Regex(
    """(?:วินาที|นาที|ชั่วโมง|วัน|คืน|สัปดาห์|อาทิตย์|เดือน|ปี|ครั้ง|รอบ|หน|คน|ท่าน|บริษัท|แห่ง|ที่|ข้อ|เรื่อง|อย่าง|สิ่ง|ชิ้น|อัน|ใบ|เล่ม|หน้า|บท|บาท|เท่า|ส่วน|ช่วง|ขั้น|ทาง|งาน|โครงการ|เปอร์เซ็นต์|%)""",
)

/** Whether the number of [m] counts something; [whole] wants the counted word to stand alone ("๓ เดือน", not "๓ วันนี้"). */
private fun counts(text: String, m: MatchResult, whole: Boolean): Boolean {
    val word = COUNTED.matchAt(text, m.range.last + 1) ?: return false
    return !whole || text.getOrNull(word.range.last + 1)?.isWhitespace() != false
}

/**
 * The things to do, one each. A number starts an item only when it is the next one counted from ๑, so "ทบทวน ๓ เดือน"
 * stays inside its item; numbers that open their own lines are trusted over any inside the text. Written in one
 * line, a number that counts something ("๓ เดือน") gives way to the same number further on.
 */
fun splitWishActions(text: String): List<String> {
    fun starts(pattern: Regex): List<MatchResult> {
        var next = 1
        val found = mutableListOf<MatchResult>()
        var at = 0
        while (true) {
            val m = pattern.find(text, at) ?: return found
            if (digit(m.groupValues[1][0]) == next) {
                found += m
                next++
            }
            // The space after one number may be the space before the next.
            at = m.range.last
        }
    }
    fun inline(): List<MatchResult> {
        val all = generateSequence(ITEM.find(text)) { ITEM.find(text, it.range.last) }.toList()
        val found = mutableListOf<MatchResult>()
        fun after(m: MatchResult?, n: Int) = all.filter { digit(it.groupValues[1][0]) == n && (m == null || it.range.first >= m.range.last) }
        while (true) {
            val n = found.size + 1
            val same = after(found.lastOrNull(), n)
            val first = same.firstOrNull() ?: return found
            // A later one is taken only if it does not skip over the item after it.
            val plain = same.firstOrNull { !counts(text, it, whole = false) && (after(it, n + 1).isNotEmpty() || after(first, n + 1).isEmpty()) }
            found += plain ?: first.takeUnless { counts(text, it, whole = true) } ?: return found
        }
    }
    val items = starts(LINE_ITEM).takeIf { it.size >= 2 } ?: inline()
    return items.mapIndexed { i, m ->
        text.substring(m.range.last + 1, items.getOrNull(i + 1)?.range?.first ?: text.length).trim()
    }.filter { it.isNotEmpty() }.ifEmpty { listOf(text.trim()) }
}

/** The parts of a reading in the order the sage writes them. */
enum class WishPart { PATH, TIMING, ACTIONS, CAUTION, REFERENCE }

/** What has come of each part so far, in [WishPart] order; the last one listed is the one being written. */
data class WishStream(val parts: List<String>)

/** [text] without a heading still being written at its end ("[จังห"). */
private fun withoutHalfMarker(text: String): String {
    val open = text.lastIndexOf('[')
    if (open < 0) return text
    val tail = text.substring(open)
    return if (MARKERS.any { it != tail && it.startsWith(tail) }) text.substring(0, open) else text
}

/** A reading still being written, split as far as it goes; null when it does not follow the headings. */
fun streamWishSections(text: String): WishStream? {
    val written = withoutHalfMarker(text).trim()
    if (written.isEmpty()) return WishStream(emptyList())
    if (!written.startsWith(MARKERS[0])) return null
    val at = MARKERS.map { written.indexOf(it) }
    val count = at.indexOfFirst { it < 0 }.let { if (it < 0) at.size else it }
    val found = at.take(count)
    if (at.drop(count).any { it >= 0 } || found.zipWithNext().any { (a, b) -> b <= a }) return null
    return WishStream(found.mapIndexed { i, start ->
        written.substring(start + MARKERS[i].length, found.getOrNull(i + 1) ?: written.length).trim()
    })
}

/** A reading that cannot be split, with its headings as plain lines: a bracketed marker is never shown. */
fun wishTextWithoutMarkers(text: String): String =
    MARKERS.fold(withoutHalfMarker(text)) { t, m -> t.replace(Regex(Regex.escape(m) + """\s*"""), m.trim('[', ']') + "\n") }.trim()

/**
 * Splits a reading into its five parts; null when a heading is missing, out of order or empty, so the screen shows
 * the text whole instead of half of it in the wrong card.
 */
fun parseWishSections(text: String): WishSections? {
    val at = MARKERS.map { text.indexOf(it) }
    if (at.any { it < 0 } || at.zipWithNext().any { (a, b) -> b <= a }) return null
    val parts = MARKERS.indices.map { i ->
        val start = at[i] + MARKERS[i].length
        val end = if (i + 1 < MARKERS.size) at[i + 1] else text.length
        text.substring(start, end).trim()
    }
    if (parts.any { it.isEmpty() }) return null
    return WishSections(parts[0], parts[1], splitWishActions(parts[2]), parts[3], parts[4])
}
