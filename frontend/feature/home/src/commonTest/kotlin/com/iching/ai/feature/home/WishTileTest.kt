package com.iching.ai.feature.home

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.wish.WishStatusInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val DAY = 86_400_000L

class WishTileTest {
    private val on = AccountStatus.UNKNOWN_FREE.copy(wish = WishStatusInfo(enabled = true))
    private val off = AccountStatus.UNKNOWN_FREE.copy(wish = WishStatusInfo(enabled = false))

    @Test
    fun hiddenWhileTheServerHasItOff() =
        assertFalse(wishTileShown(off, online = true, lastEnabled = true, language = AppLanguage.TH))

    @Test
    fun hiddenInEnglish() =
        assertFalse(wishTileShown(on, online = true, lastEnabled = true, language = AppLanguage.EN))

    @Test
    fun offlineUsesWhatTheServerSaidLastTime() {
        assertTrue(wishTileShown(off, online = false, lastEnabled = true, language = AppLanguage.TH))
        assertFalse(wishTileShown(on, online = false, lastEnabled = false, language = AppLanguage.TH))
    }

    @Test
    fun shownOnceTheServerTurnsItOn() =
        assertTrue(wishTileShown(on, online = true, lastEnabled = false, language = AppLanguage.TH))

    @Test
    fun newForThirtyDaysFromFirstSight() {
        assertTrue(wishTileIsNew(firstSeenMillis = 0, now = 5 * DAY), "never seen yet")
        assertTrue(wishTileIsNew(firstSeenMillis = DAY, now = 30 * DAY))
        assertFalse(wishTileIsNew(firstSeenMillis = DAY, now = 31 * DAY))
    }

    private fun feature(id: String, main: Boolean = false, wide: Boolean = false) =
        HomeFeature(id, id, "", "", id, {}, main = main, wide = wide) {}

    @Test
    fun theWishTakesAWholeRowAfterTheShortCards() {
        val rows = featureRows(
            listOf(feature("iching", main = true), feature("siamsi", main = true), feature("wish", wide = true), feature("year"), feature("pua")),
        )
        assertEquals(listOf(listOf("iching", "siamsi"), listOf("year", "pua"), listOf("wish")), rows.map { r -> r.map { it.id } })
    }

    @Test
    fun aLoneShortCardStillLeavesTheWishItsOwnRow() {
        val rows = featureRows(listOf(feature("iching", main = true), feature("year"), feature("wish", wide = true)))
        assertEquals(listOf(listOf("iching"), listOf("year"), listOf("wish")), rows.map { r -> r.map { it.id } })
    }
}
