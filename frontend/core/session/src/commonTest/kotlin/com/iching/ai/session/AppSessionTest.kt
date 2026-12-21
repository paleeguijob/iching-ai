package com.iching.ai.session

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.model.StreakState
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.wish.WishRows
import com.iching.ai.platform.NativeBridges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

private class StreakSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state
    override suspend fun update(transform: (AppSettings) -> AppSettings) = state.update(transform)
    override suspend fun clear() {
        state.value = AppSettings()
    }
}

private val monthly = StoreProduct("pkg", "iching_monthly", ProductKind.MONTHLY, "", "฿99", "เดือน", null)
private val coins = StoreProduct("pkg", "iching_coins_10", ProductKind.COINS, "", "฿29", null, null)

class AppSessionTest {
    private val purchases = FakePurchases()
    private val api = FakeApi()
    private val journal = FakeJournal()

    private var merges = 0

    private val wishRows = WishRows()

    /** Whether the journal was already empty each time the session said it was about to clear it. */
    private val clearedBefore = mutableListOf<Boolean>()

    private fun session(scope: CoroutineScope, settings: SettingsRepository = NoSettings) = FakeAuth().let { auth ->
        AppSession(
            NativeBridges(auth, purchases, NoAds, NoAnalytics, NoNotifications), FirebaseApiSession(auth), api, journal, settings, scope,
            onJournalMerged = { merges++ },
            beforeJournalCleared = { clearedBefore += journal.cleared },
            wishRows = wishRows,
        )
    }

    private fun TestScope.started(settings: SettingsRepository = NoSettings): AppSession = session(backgroundScope, settings).also {
        it.start()
        testScheduler.runCurrent()
    }

    @Test
    fun purchaseIdentifiesTheCustomerWhenLoginFailedAtLaunch() = runTest {
        purchases.logInWorks = false
        val session = started()
        purchases.logInWorks = true
        api.statusAfterSync = AccountStatus.UNKNOWN_FREE.copy(premium = true)

        assertIs<PurchaseResult.Success>(session.purchase(monthly))

        assertEquals(listOf<String?>("uid1"), purchases.purchasesUnder)
    }

    @Test
    fun nothingIsChargedWhileTheCustomerCannotBeIdentified() = runTest {
        purchases.logInWorks = false
        val session = started()

        assertIs<PurchaseResult.Error>(session.purchase(monthly))

        assertEquals(emptyList(), purchases.purchasesUnder)
    }

    @Test
    fun restoreIdentifiesTheCustomerFirst() = runTest {
        purchases.logInWorks = false
        val session = started()
        purchases.logInWorks = true

        session.restorePurchases()

        assertEquals(listOf<String?>("uid1"), purchases.purchasesUnder)
    }

    @Test
    fun aSuccessfulLoginIsNotRepeatedForEachPurchase() = runTest {
        val session = started()
        api.statusAfterSync = AccountStatus.UNKNOWN_FREE.copy(premium = true)

        session.purchase(monthly)

        assertEquals(listOf("uid1"), purchases.logIns)
    }

    @Test
    fun subscriptionTheServerDoesNotSeeIsPending() = runTest {
        val session = started()
        api.statusAfterSync = AccountStatus.UNKNOWN_FREE.copy(premium = false)

        assertEquals(PurchaseResult.Pending, session.purchase(monthly))
    }

    @Test
    fun paidButSyncFailedIsPendingRatherThanAnError() = runTest {
        val session = started()
        api.syncFails = true

        assertEquals(PurchaseResult.Pending, session.purchase(monthly))
    }

    @Test
    fun coinPackNeedsTheBalanceToGoUp() = runTest {
        val session = started()
        api.statusAfterSync = AccountStatus.UNKNOWN_FREE.copy(coins = 0)
        assertEquals(PurchaseResult.Pending, session.purchase(coins))

        api.statusAfterSync = AccountStatus.UNKNOWN_FREE.copy(coins = 10)
        assertIs<PurchaseResult.Success>(session.purchase(coins))
    }

    @Test
    fun pendingDeletionsAreRetriedAtSignIn() = runTest {
        journal.pending += "s1"

        started()

        assertEquals(listOf("s1"), api.deleted)
        assertEquals(emptyList(), journal.pending)
    }

    private val unsyncedReading = Reading(
        question = "q", createdAtMillis = 1, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
        interpretation = "text", source = InterpretationSource.AI, serverId = "s1", outcome = Outcome.YES,
    )

    @Test
    fun unsavedOutcomesAreRetriedAtSignIn() = runTest {
        journal.unsynced += unsyncedReading

        started()

        assertEquals(listOf("s1"), api.outcomesSaved)
        assertEquals(emptyList(), journal.unsynced)
    }

    @Test
    fun anOutcomeThatStillFailsStaysUnsynced() = runTest {
        journal.unsynced += unsyncedReading
        api.saveOutcomeFailure = FailureReason.NETWORK

        started()

        assertEquals(listOf(unsyncedReading), journal.unsynced)
    }

    @Test
    fun anOutcomeForAReadingGoneFromTheServerIsDropped() = runTest {
        journal.unsynced += unsyncedReading
        api.saveOutcomeFailure = FailureReason.NOT_FOUND

        started()

        assertEquals(emptyList(), journal.unsynced)
    }

    @Test
    fun aReinstallGetsTheStreakAndThemesBackAtSignIn() = runTest {
        val kept = StreakState(current = 8, best = 30, lastEpochDay = 100, unlocked = setOf(AppTheme.INK_PAPER, AppTheme.BAMBOO, AppTheme.CINNABAR_DAWN))
        api.serverStreak = kept
        val settings = StreakSettings()

        started(settings)

        assertEquals(kept, settings.state.value.streak)
    }

    @Test
    fun thisDevicesStreakIsSentToTheAccount() = runTest {
        val here = StreakState(current = 7, best = 7, lastEpochDay = 100, unlocked = setOf(AppTheme.INK_PAPER, AppTheme.BAMBOO))
        val session = started(StreakSettings(AppSettings(streak = here)))

        assertEquals(listOf(here), api.streaksSent)
        session.syncStreak()
        assertEquals(here, api.serverStreak)
    }

    @Test
    fun anOfflineStreakSyncLeavesTheDeviceStreakAlone() = runTest {
        api.streakFails = true
        val here = StreakState(current = 3, best = 3, lastEpochDay = 100)
        val settings = StreakSettings(AppSettings(streak = here))

        started(settings)

        assertEquals(here, settings.state.value.streak)
    }

    @Test
    fun aFreeAccountGetsItsServerReadingsBackAtSignIn() = runTest {
        api.serverReadings = listOf(unsyncedReading)

        started()

        assertEquals(listOf(unsyncedReading), journal.merged)
    }

    @Test
    fun readingsBackFromTheServerSetTheirRemindersAgain() = runTest {
        val session = started()
        val before = merges
        api.serverReadings = listOf(unsyncedReading)
        session.syncJournal()
        assertEquals(before + 1, merges)
    }

    @Test
    fun syncJournalCountsWhatItAdded() = runTest {
        val session = started()
        api.serverReadings = listOf(unsyncedReading)

        assertEquals(1, session.syncJournal().getOrNull())
    }

    @Test
    fun aFailedJournalFetchIsReportedAsAFailure() = runTest {
        val session = started()
        api.readingsFailure = FailureReason.NETWORK

        assertTrue(session.syncJournal().isFailure)
    }

    @Test
    fun aJournalFetchRefusedForLapsedPremiumUpdatesTheStatus() = runTest {
        api.statusNow = AccountStatus.UNKNOWN_FREE.copy(premium = true)
        val session = started()
        api.statusNow = AccountStatus.UNKNOWN_FREE
        api.readingsFailure = FailureReason.PREMIUM_REQUIRED

        session.syncJournal()

        assertEquals(false, session.status.value.premium)
    }

    @Test
    fun aDeletionThatStillFailsStaysPending() = runTest {
        journal.pending += "s1"
        api.deleteFails = true

        started()

        assertEquals(listOf("s1"), journal.pending)
    }

    @Test
    fun theJournalIsStillThereWhenItsRemindersAreDropped() = runTest {
        val session = started()
        assertTrue(session.signOut().isSuccess)
        assertEquals(listOf(false), clearedBefore)
        assertTrue(journal.cleared)
    }

    @Test
    fun deletingTheAccountDropsTheRemindersToo() = runTest {
        val session = started()
        assertTrue(session.deleteAccount().isSuccess)
        assertEquals(listOf(false), clearedBefore)
    }

    private fun TestScope.waitsForAWishBeingSaved(leave: suspend (AppSession) -> Unit) {
        val session = started()
        val saved = CompletableDeferred<Unit>()
        backgroundScope.launch { wishRows.hold { saved.await() } }
        testScheduler.runCurrent()
        backgroundScope.launch { leave(session) }
        testScheduler.runCurrent()
        assertEquals(emptyList(), clearedBefore)
        assertEquals(false, journal.cleared)
        saved.complete(Unit)
        testScheduler.runCurrent()
        assertTrue(journal.cleared)
    }

    @Test
    fun signingOutWaitsForAWishBeingSaved() = runTest { waitsForAWishBeingSaved { it.signOut() } }

    @Test
    fun deletingTheAccountWaitsForAWishBeingSaved() = runTest { waitsForAWishBeingSaved { it.deleteAccount() } }
}
