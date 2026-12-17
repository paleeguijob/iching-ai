package com.iching.ai.domain.wish

/** The sage's reading of a wish, split by the headings the server asks the model for. */
data class WishSections(val path: String, val timing: String, val actions: List<String>, val caution: String, val reference: String)

/** The model's headings, in order and letter for letter, as in the server's WISH_SECTIONS. */
private val MARKERS = listOf("[ทางของคำขอ]", "[จังหวะเวลา]", "[สิ่งที่ควรทำ]", "[สิ่งที่ต้องระวัง]", "[อ้างอิง]")

/** "๑ ", "2. ", "3) " where an item of the actions starts: at the start or after a space or a line break. */
private val ITEM = Regex("""(?:^|\s)[๑-๙1-9][.)]?\s+""")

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
    val actions = ITEM.split(parts[2]).map { it.trim() }.filter { it.isNotEmpty() }
    return WishSections(parts[0], parts[1], actions.ifEmpty { listOf(parts[2]) }, parts[3], parts[4])
}
