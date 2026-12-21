package com.iching.ai.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable data object HomeRoute : NavKey
/** The I Ching page: the question box and the coins. */
/** [question] and [category] fill the page in, as when the journal asks again. */
@Serializable data class IChingRoute(val question: String = "", val category: String? = null) : NavKey
/** The Siam Si page: pick a set, pray, start the draw. */
/** [setId] comes chosen, as when the journal draws again from the same set. */
@Serializable data class SiamSiPickRoute(val setId: String? = null) : NavKey
/** [resumeId] is a journal entry whose cast the hermit is asked about again, instead of a new cast; a non-null [yearOf] reads that year's hexagram, with no toss. */
@Serializable data class DivinationRoute(val question: String, val category: String? = null, val resumeId: Long? = null, val yearOf: Int? = null) : NavKey
/** The question screen for asking the hermit about the year hexagram. */
@Serializable data class YearAskRoute(val year: Int) : NavKey
/** A paid-for Siam Si draw from [setId]; [question] may be empty. [journalId] reopens a saved slip instead of drawing. */
@Serializable data class SiamSiRoute(val setId: String, val question: String, val category: String? = null, val journalId: Long? = null) : NavKey
/** The moon blocks. [question], [category] and [mode] (a PuaMode name) fill the page in, as when the journal tosses again. */
@Serializable data class PuaRoute(val question: String = "", val category: String? = null, val mode: String? = null) : NavKey
/** The wish rite: offerings, incense, a wish and its vow, the moon blocks, a free cast and the sage's reading. */
/** The wish rite; with [journalId], back to screen 8 for a wish cast but not yet read. */
@Serializable data class WishRoute(val journalId: Long? = null) : NavKey

/** Screen 11: thanks for a wish that came true. */
@Serializable data class WishFulfilledRoute(val journalId: Long) : NavKey
@Serializable data object DailyRoute : NavKey
@Serializable data object YearRoute : NavKey
@Serializable data object LibraryRoute : NavKey
@Serializable data class HexagramRoute(val id: Int) : NavKey
@Serializable data object JournalRoute : NavKey
@Serializable data class JournalEntryRoute(val id: Long) : NavKey
@Serializable data object SettingsRoute : NavKey
@Serializable data object PaywallRoute : NavKey
/** The how-to-use pages from first launch, opened again from settings. */
@Serializable data object GuideRoute : NavKey
/** Settings > Language: Thai or English; choosing returns to Home in the new language. */
@Serializable data object LanguageSettingsRoute : NavKey

/**
 * Explicit polymorphic [SavedStateConfiguration] for Navigation 3 back-stack serialization.
 * Required on Kotlin/Native (iOS), where reflection-based [NavKey] serialization is unavailable.
 */
val NavSavedStateConfig: SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeRoute::class)
            subclass(IChingRoute::class)
            subclass(SiamSiPickRoute::class)
            subclass(DivinationRoute::class)
            subclass(YearAskRoute::class)
            subclass(SiamSiRoute::class)
            subclass(PuaRoute::class)
            subclass(WishRoute::class)
            subclass(WishFulfilledRoute::class)
            subclass(DailyRoute::class)
            subclass(YearRoute::class)
            subclass(LibraryRoute::class)
            subclass(HexagramRoute::class)
            subclass(JournalRoute::class)
            subclass(JournalEntryRoute::class)
            subclass(SettingsRoute::class)
            subclass(PaywallRoute::class)
            subclass(GuideRoute::class)
            subclass(LanguageSettingsRoute::class)
        }
    }
}
