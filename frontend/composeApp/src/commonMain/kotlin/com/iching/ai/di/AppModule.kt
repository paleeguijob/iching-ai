package com.iching.ai.di

import com.iching.ai.domain.wish.WishRows
import com.iching.ai.domain.wish.wishTasks
import kotlinx.coroutines.flow.map
import com.iching.ai.navigation.PuaRoute
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.data.api.ApiSession
import com.iching.ai.data.di.dataModule
import com.iching.ai.data.scripture.HexagramContentState
import com.iching.ai.data.siamsi.SiamSiContentState
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.campaignIdFor
import com.iching.ai.domain.model.withPosterCardDismissed
import com.iching.ai.domain.oracle.bangkokEpochDay
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.usecase.ClaimPushPromptUseCase
import com.iching.ai.domain.usecase.DeleteReadingUseCase
import com.iching.ai.domain.usecase.FilterJournalUseCase
import com.iching.ai.domain.usecase.GetDailyHexagramUseCase
import com.iching.ai.domain.usecase.GetHexagramUseCase
import com.iching.ai.domain.usecase.GetHexagramsUseCase
import com.iching.ai.domain.usecase.GetReadingUseCase
import com.iching.ai.domain.usecase.ObserveJournalUseCase
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.RecordDailyViewUseCase
import com.iching.ai.domain.usecase.ResolveCastUseCase
import com.iching.ai.domain.usecase.SaveOutcomeUseCase
import com.iching.ai.domain.usecase.SaveReadingUseCase
import com.iching.ai.domain.usecase.SearchHexagramsUseCase
import com.iching.ai.domain.usecase.TossCoinsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.feature.campaign.YearCampaignCards
import com.iching.ai.feature.daily.DailyViewModel
import com.iching.ai.feature.divination.DivinationViewModel
import com.iching.ai.feature.home.HomeViewModel
import com.iching.ai.feature.journal.JournalEntryViewModel
import com.iching.ai.feature.journal.JournalViewModel
import com.iching.ai.feature.library.HexagramDetailViewModel
import com.iching.ai.feature.library.LibraryViewModel
import com.iching.ai.feature.paywall.PaywallViewModel
import com.iching.ai.feature.poster.posterImagesModule
import com.iching.ai.feature.settings.SettingsViewModel
import com.iching.ai.feature.siamsi.SiamSiDrawGate
import com.iching.ai.feature.siamsi.SiamSiHomeViewModel
import com.iching.ai.feature.siamsi.SiamSiViewModel
import com.iching.ai.feature.siamsi.PuaViewModel
import com.iching.ai.domain.repository.JournalRepository
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.wish.SaveWishStatusUseCase
import com.iching.ai.domain.wish.WishAlarms
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishReminders
import com.iching.ai.feature.wish.FulfilledViewModel
import com.iching.ai.feature.wish.WishViewModel
import com.iching.ai.feature.year.YearViewModel
import com.iching.ai.platform.NativeBridges
import com.iching.ai.platform.secureRandom
import com.iching.ai.session.AppSession
import com.iching.ai.session.FirebaseApiSession
import com.iching.ai.session.followLanguage
import com.iching.ai.ui.strings.AppLanguageHolder
import com.iching.ai.ui.strings.effectiveEnglishEnabled
import com.iching.ai.ui.strings.effectiveLanguage
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

val domainModule = module {
    factory { TossCoinsUseCase() }
    factoryOf(::ResolveCastUseCase)
    factoryOf(::GetHexagramsUseCase)
    factoryOf(::GetHexagramUseCase)
    factoryOf(::GetDailyHexagramUseCase)
    factoryOf(::RecordDailyViewUseCase)
    factoryOf(::ClaimPushPromptUseCase)
    factoryOf(::SearchHexagramsUseCase)
    factoryOf(::ObserveJournalUseCase)
    factoryOf(::GetReadingUseCase)
    factoryOf(::SaveReadingUseCase)
    factory { DeleteReadingUseCase(get(), forgetWish = get<WishReminders>()::cancel, rows = get(), deleteOnServer = get<OracleApi>()::deleteReading) }
    factory { SaveOutcomeUseCase(get(), get<OracleApi>()::saveOutcome) }
    single { WishRows() }
    // One for the whole app: it keeps quick changes to a wish in order.
    single {
        val api = get<OracleApi>()
        SaveWishStatusUseCase(get(), get(), remind = get<WishReminders>()::schedule) { id, wish -> api.saveWishStatus(id, wish.status, wish.remindAtMillis, wish.tasksDone) }
    }
    factory { FilterJournalUseCase() }
    factoryOf(::ObserveSettingsUseCase)
    factoryOf(::UpdateSettingsUseCase)
}

/** Native SDK bridges (Firebase, RevenueCat, AdMob) and the session built on them. */
fun platformModule(bridges: NativeBridges): Module = module {
    single { bridges }
    single { bridges.auth }
    // The holder is built after AppSession, which needs this; so it is looked up per request, not here.
    single { FirebaseApiSession(get(), languageCode = { get<AppLanguageHolder>().language.value.wire }) }
    single<ApiSession> { get<FirebaseApiSession>() }
    single {
        AppSession(
            bridges = get(),
            apiSession = get(),
            api = get(),
            journal = get(),
            settings = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
            wishRows = get(),
            beforeJournalCleared = { get<WishReminders>().cancelAll(get<JournalRepository>().observeAll().first()) },
            onJournalMerged = { get<WishRows>().hold { get<WishReminders>().resync(get<JournalRepository>().observeAll().first()) } },
        )
    }
    single {
        val native = get<NativeBridges>().notifications
        val settings = get<SettingsRepository>()
        WishReminders(
            alarms = object : WishAlarms {
                override fun schedule(key: String, journalId: Long, atMillis: Long, title: String, body: String) =
                    native.scheduleWishReminder(key, journalId, atMillis, title, body)
                override fun cancel(key: String) = native.cancelWishReminder(key)
            },
            enabled = { settings.settings.first().wishRemindersEnabled },
            // Worded in the language of the moment the reminder is set.
            text = { category, months -> get<AppLanguageHolder>().strings.wish.let { it.reminderTitle to it.reminderBody(category, months) } },
            weekText = { category, tasks -> get<AppLanguageHolder>().strings.wish.let { it.weekTitle(category) to it.weekBody(tasks) } },
            now = { Clock.System.now().toEpochMilliseconds() },
        )
    }
    single {
        val holderScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        val englishAllowed = get<AppSession>().let { session ->
            effectiveEnglishEnabled(session.online, session.status, get<ObserveSettingsUseCase>()())
        }
        // The daily push topic follows the effective language (the kill switch gives Thai); the first value is
        // what it was last synced to. Not the holder's flow: that starts on a Thai placeholder.
        get<AppSession>().followLanguage(holderScope, effectiveLanguage(get<ObserveSettingsUseCase>()(), englishAllowed))
        AppLanguageHolder(
            observeSettings = get(),
            englishAllowed = englishAllowed,
            scope = holderScope,
        ).also { holder ->
            // The scripture follows the effective language (the kill switch gives Thai) and the server's file version.
            val session = get<AppSession>()
            get<HexagramContentState>().apply {
                languageSource = { holder.language.value }
                versionSource = { session.status.value.hexagramsEnVersion }
            }
            // Siam Si follows the same language and each set's English file version from the status.
            get<SiamSiContentState>().apply {
                languageSource = { holder.language.value }
                enVersionSource = { id -> session.status.value.siamsi.sets.firstOrNull { it.id == id }?.enVersion ?: 1 }
            }
        }
    }
    single {
        val session = get<AppSession>()
        SiamSiDrawGate(
            settings = get(),
            ads = get<NativeBridges>().ads,
            status = session.status,
            log = session::log,
            today = { bangkokEpochDay(Clock.System.now().toEpochMilliseconds()) },
        )
    }
}

val presentationModule = module {
    // Not viewModelOf: it would try to inject the clock parameter instead of using its default.
    viewModel {
        val api = get<OracleApi>()
        val getHexagram = get<GetHexagramUseCase>()
        HomeViewModel(get(), get(), get(), get(), get(), get(), loadYearHexagram = { api.yearHexagram()?.let { getHexagram(it.primaryId) } })
    }
    viewModel {
        val session = get<AppSession>()
        SiamSiHomeViewModel(get(), get(), get(), get(), session.status, session.online, session::log, get())
    }
    viewModel {
        val session = get<AppSession>()
        val updateSettings = get<UpdateSettingsUseCase>()
        val api = get<OracleApi>()
        val getHexagram = get<GetHexagramUseCase>()
        DailyViewModel(
            getDaily = get(),
            recordView = get(),
            claimPushPrompt = get(),
            log = session::log,
            pushSupported = { session.dailyPushSupported },
            enablePush = { session.setDailyPush(true) },
            syncStreak = session::syncStreak,
            status = session.status,
            settings = get<ObserveSettingsUseCase>()(),
            dismissPosterCard = { id -> updateSettings { it.withPosterCardDismissed(id) } },
            yearCampaign = { scope ->
                YearCampaignCards(scope, session.status, api::yearHexagram, getHexagram::invoke, session::log)
            },
            languageHolder = get(),
        )
    }
    viewModel {
        val session = get<AppSession>()
        YearViewModel(
            api = get(),
            getHexagram = get(),
            observeSettings = get(),
            log = session::log,
            campaignId = { year -> campaignIdFor(session.status.value.campaign, year) },
            campaignActive = { session.status.value.campaign?.active },
            syncStreak = session::syncStreak,
        )
    }
    viewModel { params ->
        DivinationViewModel(
            question = params.values.filterIsInstance<String>().first(),
            category = params.values.filterIsInstance<QuestionCategory>().firstOrNull(),
            tossCoins = get(),
            resolveCast = get(),
            saveReading = get(),
            api = get(),
            session = get(),
            observeSettings = get(),
            languageHolder = get(),
            resumeReadingId = params.values.filterIsInstance<Long>().firstOrNull(),
            getReading = get(),
            yearOf = params.values.filterIsInstance<Int>().firstOrNull(),
        )
    }
    viewModelOf(::LibraryViewModel)
    viewModel { params -> HexagramDetailViewModel(params.get(), get()) }
    viewModel { params ->
        SiamSiViewModel(
            route = params.get(),
            repository = get(),
            api = get(),
            session = get(),
            journal = get(),
            settings = get(),
            gate = get(),
            random = secureRandom(),
            today = { bangkokEpochDay(Clock.System.now().toEpochMilliseconds()) },
            languageHolder = get(),
        )
    }
    viewModel { params ->
        val saveReading = get<SaveReadingUseCase>()
        val route = params.get<PuaRoute>()
        PuaViewModel(
            save = { saveReading(it) },
            log = get<AppSession>()::log,
            soundEnabled = get<SettingsRepository>().settings.map { it.soundEnabled },
            // A page opened without a way to ask starts with the quick one.
            mode = route.mode?.let(PuaMode::fromName) ?: PuaMode.QUICK,
            topic = QuestionCategory.fromWire(route.category),
            random = secureRandom(),
        )
    }
    viewModel {
        val session = get<AppSession>()
        val journal = get<JournalRepository>()
        val getHexagram = get<GetHexagramUseCase>()
        val saveWish = get<SaveWishStatusUseCase>()
        WishViewModel(
            api = get(),
            festival = { session.status.value.wish.festival },
            log = session::log,
            random = secureRandom(),
            status = session.status,
            updateStatus = session::updateStatus,
            products = session::products,
            purchase = session::purchase,
            save = journal::save,
            now = { Clock.System.now().toEpochMilliseconds() },
            hexagram = { id -> getHexagram(id) },
            load = journal::get,
            saveStatus = { id, change -> saveWish(id, change) },
            remind = get<WishReminders>()::schedule,
            notificationsAllowed = get<AppSession>()::requestNotifications,
            soundEnabled = get<SettingsRepository>().settings.map { it.soundEnabled },
        )
    }
    viewModelOf(::JournalViewModel)
    viewModel { params -> JournalEntryViewModel(params.get(), get(), get(), get(), get(), get(), get(), get<AppSession>()::log, get<SaveWishStatusUseCase>()) }
    viewModel { params ->
        val journal = get<JournalRepository>()
        val save = get<SaveWishStatusUseCase>()
        FulfilledViewModel(
            journalId = params.get(),
            load = journal::get,
            saveStatus = { id, change -> save(id, change) },
            log = get<AppSession>()::log,
            now = { Clock.System.now().toEpochMilliseconds() },
            soundEnabled = get<SettingsRepository>().settings.map { it.soundEnabled },
        )
    }
    viewModel {
        SettingsViewModel(
            get(), get(), get(), get(), get(),
            resyncWishReminders = { get<WishRows>().hold { get<WishReminders>().resync(get<JournalRepository>().observeAll().first()) } },
            testWishReminder = {
                val newest = get<JournalRepository>().observeAll().first().maxByOrNull { it.createdAtMillis }
                if (newest != null) {
                    val wish = get<AppLanguageHolder>().strings.wish
                    get<NativeBridges>().notifications.scheduleWishReminder(
                        "debug", newest.id, Clock.System.now().toEpochMilliseconds() + 60_000,
                        wish.reminderTitle, wish.reminderBody(newest.wish?.category ?: WishCategory.WORK, 1),
                    )
                }
            },
            testWishWeek = {
                val newest = get<JournalRepository>().observeAll().first().maxByOrNull { it.createdAtMillis }
                if (newest != null) {
                    val wish = get<AppLanguageHolder>().strings.wish
                    get<NativeBridges>().notifications.scheduleWishReminder(
                        "debug-week", newest.id, Clock.System.now().toEpochMilliseconds() + 60_000,
                        wish.weekTitle(newest.wish?.category ?: WishCategory.WORK), wish.weekBody(wishTasks(newest)?.actions?.size ?: 3),
                    )
                }
            },
        )
    }
    viewModelOf(::PaywallViewModel)
}

fun initKoin(bridges: NativeBridges, config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(platformModule(bridges), posterImagesModule(), dataModule, domainModule, presentationModule)
    }
}
