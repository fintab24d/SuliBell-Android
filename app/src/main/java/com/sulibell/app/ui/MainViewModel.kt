package com.sulibell.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sulibell.app.SuliBellApp
import com.sulibell.app.data.AlertMode
import com.sulibell.app.data.AnnouncementItem
import com.sulibell.app.data.AppPreferencesState
import com.sulibell.app.data.AskChatTurn
import com.sulibell.app.data.AuthOutcome
import com.sulibell.app.data.CachedCommunityData
import com.sulibell.app.data.CachedInteractiveData
import com.sulibell.app.data.CachedSchoolBundle
import com.sulibell.app.data.DjNowOverrideDto
import com.sulibell.app.data.MaintStateDto
import com.sulibell.app.data.MobileAppRemoteConfig
import com.sulibell.app.data.MyLessonEntry
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.data.UserSessionState
import com.sulibell.app.domain.AnnouncementMerger
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.domain.BellSnapshot
import com.sulibell.app.domain.JukeboxValidator
import com.sulibell.app.notifications.BellAlarmScheduler
import com.sulibell.app.notifications.NotificationHelper
import com.sulibell.app.ui.theme.isChristmasSeason
import com.sulibell.app.ui.theme.resolveEffectiveTheme
import com.sulibell.app.widget.SuliBellWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

data class TwoFaPendingState(
    val challengeId: String,
    val maskedEmail: String,
    val playerName: String,
    val needsPinUpgrade: Boolean
)

data class MainUiState(
    val nowMillis: Long = System.currentTimeMillis(),
    val todayDate: LocalDate = LocalDate.now(),
    val nowSecondsOfDay: Int = 0,
    val bundle: CachedSchoolBundle = CachedSchoolBundle(),
    val session: UserSessionState = UserSessionState(),
    val prefs: AppPreferencesState = AppPreferencesState(),
    val community: CachedCommunityData = CachedCommunityData(),
    val interactive: CachedInteractiveData = CachedInteractiveData(),
    val effectiveThemeId: SuliBellThemeId = SuliBellThemeId.NEON_DARK,
    val djNow: DjNowOverrideDto? = null,
    val maintState: MaintStateDto? = null,
    val snapshot: BellSnapshot = BellScheduleEngine.computeSnapshot(System.currentTimeMillis(), CachedSchoolBundle()),
    val announcements: List<AnnouncementItem> = emptyList(),
    val remoteAppConfig: MobileAppRemoteConfig = MobileAppRemoteConfig(),
    val isSyncing: Boolean = false,
    val isOffline: Boolean = false,
    val authBusy: Boolean = false,
    val authMessage: String? = null,
    val authError: String? = null,
    val twoFaPending: TwoFaPendingState? = null,
    val jukeboxBusy: Boolean = false,
    val jukeboxMessage: String? = null,
    val jukeboxError: String? = null,
    val askMessages: List<AskChatTurn> = emptyList(),
    val askBusy: Boolean = false,
    val feedbackBusy: Boolean = false,
    val feedbackStatus: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SuliBellApp
    private val repo = app.container.repository

    private val nowFlow = MutableStateFlow(System.currentTimeMillis())
    private val syncingFlow = MutableStateFlow(false)
    private val offlineFlow = MutableStateFlow(false)
    private val authBusyFlow = MutableStateFlow(false)
    private val authMessageFlow = MutableStateFlow<String?>(null)
    private val authErrorFlow = MutableStateFlow<String?>(null)
    private val twoFaFlow = MutableStateFlow<TwoFaPendingState?>(null)
    private val jukeboxBusyFlow = MutableStateFlow(false)
    private val jukeboxMessageFlow = MutableStateFlow<String?>(null)
    private val jukeboxErrorFlow = MutableStateFlow<String?>(null)
    private val askMessagesFlow = MutableStateFlow<List<AskChatTurn>>(emptyList())
    private val askBusyFlow = MutableStateFlow(false)
    private val feedbackBusyFlow = MutableStateFlow(false)
    private val feedbackStatusFlow = MutableStateFlow<String?>(null)

    private val _bellHapticEvents = MutableSharedFlow<BellPhase>(extraBufferCapacity = 2)
    val bellHapticEvents: SharedFlow<BellPhase> = _bellHapticEvents.asSharedFlow()

    private var lastTransitionKey: String = ""

    private val coreDataFlow = combine(
        nowFlow,
        repo.schoolBundleFlow,
        repo.userSessionFlow,
        repo.appPreferencesFlow,
        repo.communityDataFlow
    ) { now, bundle, session, prefs, community ->
        DataBundleTuple(now, bundle, session, prefs, community)
    }

    private val fullDataFlow = combine(coreDataFlow, repo.interactiveDataFlow) { core, interactive ->
        core to interactive
    }

    private val statusFlow = combine(
        syncingFlow,
        offlineFlow,
        authBusyFlow,
        authMessageFlow,
        authErrorFlow,
        twoFaFlow
    ) { arr ->
        StatusTuple(
            isSyncing = arr[0] as Boolean,
            isOffline = arr[1] as Boolean,
            authBusy = arr[2] as Boolean,
            authMessage = arr[3] as String?,
            authError = arr[4] as String?,
            twoFa = arr[5] as TwoFaPendingState?
        )
    }

    private val interactiveStatusFlow = combine(
        jukeboxBusyFlow,
        jukeboxMessageFlow,
        jukeboxErrorFlow,
        askMessagesFlow,
        askBusyFlow,
        feedbackBusyFlow,
        feedbackStatusFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        InteractiveStatusTuple(
            jukeboxBusy = arr[0] as Boolean,
            jukeboxMessage = arr[1] as String?,
            jukeboxError = arr[2] as String?,
            askMessages = arr[3] as List<AskChatTurn>,
            askBusy = arr[4] as Boolean,
            feedbackBusy = arr[5] as Boolean,
            feedbackStatus = arr[6] as String?
        )
    }

    val uiState: StateFlow<MainUiState> = combine(fullDataFlow, statusFlow, interactiveStatusFlow) { (core, interactive), status, iStatus ->
        val zone = BellScheduleEngine.zoneId(core.bundle)
        val zdt = Instant.ofEpochMilli(core.nowMillis).atZone(zone)
        val today = zdt.toLocalDate()
        val todayIso = today.toString()
        val secs = zdt.toLocalTime().toSecondOfDay()
        val snapshot = BellScheduleEngine.computeSnapshot(
            nowMillis = core.nowMillis,
            bundle = core.bundle,
            mySchedule = core.session.mySchedule
        )
        val announcements = AnnouncementMerger.merge(
            siteRows = core.bundle.siteAnnouncements,
            discordRows = core.bundle.discordAnnouncements,
            todayIso = todayIso
        )
        val remoteAppConfig = AnnouncementMerger.parseAppConfig(core.bundle.siteAnnouncements)
        val effectiveThemeId = resolveEffectiveTheme(core.prefs, today)
        val djNow = JukeboxValidator.parseDjNow(core.bundle.siteAnnouncements, todayIso, core.nowMillis)
        val maintState = JukeboxValidator.parseMaintState(core.bundle.siteAnnouncements)
        MainUiState(
            nowMillis = core.nowMillis,
            todayDate = today,
            nowSecondsOfDay = secs,
            bundle = core.bundle,
            session = core.session,
            prefs = core.prefs,
            community = core.community,
            interactive = interactive,
            effectiveThemeId = effectiveThemeId,
            djNow = djNow,
            maintState = maintState,
            snapshot = snapshot,
            announcements = announcements,
            remoteAppConfig = remoteAppConfig,
            isSyncing = status.isSyncing,
            isOffline = status.isOffline,
            authBusy = status.authBusy,
            authMessage = status.authMessage,
            authError = status.authError,
            twoFaPending = status.twoFa,
            jukeboxBusy = iStatus.jukeboxBusy,
            jukeboxMessage = iStatus.jukeboxMessage,
            jukeboxError = iStatus.jukeboxError,
            askMessages = iStatus.askMessages,
            askBusy = iStatus.askBusy,
            feedbackBusy = iStatus.feedbackBusy,
            feedbackStatus = iStatus.feedbackStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        startTicker()
        refreshAll(initial = true)
        startLiveSyncLoop()
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                nowFlow.value = now
                val currentState = uiState.value
                val snap = currentState.snapshot
                val newKey = snap.transitionKey
                if (lastTransitionKey.isNotEmpty() &&
                    newKey != lastTransitionKey &&
                    snap.phase != BellPhase.CLOSED &&
                    snap.elapsedSeconds in 0..2 &&
                    currentState.prefs.inAppBellHaptics
                ) {
                    _bellHapticEvents.tryEmit(snap.phase)
                    SuliBellWidgetProvider.updateAllWidgets(app)
                    BellAlarmScheduler.scheduleAll(app)
                }
                lastTransitionKey = newKey
                delay(1000L)
            }
        }
    }

    fun refreshAll(initial: Boolean = false) {
        viewModelScope.launch {
            syncingFlow.value = true
            val res = repo.syncSchoolData()
            if (res.isSuccess) {
                offlineFlow.value = false
                val bundle = res.getOrThrow()
                val todayIso = repo.todayIso(bundle)
                repo.syncCommunityData(bundle.schoolId, todayIso)
                repo.syncInteractiveData(bundle.schoolId, todayIso, bundle.discordSongs)
                if (initial) {
                    repo.refreshAccountState(bundle.schoolId)
                }
                SuliBellWidgetProvider.updateAllWidgets(app)
                BellAlarmScheduler.scheduleAll(app)
            } else {
                offlineFlow.value = true
            }
            syncingFlow.value = false
        }
    }

    private fun startLiveSyncLoop() {
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(20_000L)
                tick++
                val bundle = uiState.value.bundle
                if (bundle.schoolId.isBlank()) continue
                if (tick % 3 == 0) {
                    val res = repo.syncSchoolData()
                    if (res.isSuccess) {
                        offlineFlow.value = false
                        val fresh = res.getOrThrow()
                        val todayIso = repo.todayIso(fresh)
                        repo.syncInteractiveData(fresh.schoolId, todayIso, fresh.discordSongs)
                    }
                } else {
                    val todayIso = repo.todayIso(bundle)
                    repo.syncInteractiveData(bundle.schoolId, todayIso, bundle.discordSongs)
                }
            }
        }
    }

    fun voteOnPoll(pollId: String, optionIndex: Int) {
        viewModelScope.launch {
            val schoolId = uiState.value.bundle.schoolId
            repo.castPollVote(schoolId, pollId, optionIndex)
        }
    }

    fun previewYouTubeTitle(url: String, onResult: (Result<String>) -> Unit) {
        val ytId = JukeboxValidator.parseYouTubeId(url)
        if (ytId == null) {
            onResult(Result.failure(IllegalArgumentException("Érvénytelen YouTube-link")))
            return
        }
        val customBanned = JukeboxValidator.parseCustomBannedWords(uiState.value.bundle.siteAnnouncements)
        viewModelScope.launch {
            val res = repo.fetchYouTubeTitle(ytId, customBanned)
            onResult(res)
        }
    }

    fun clearJukeboxFeedback() {
        jukeboxMessageFlow.value = null
        jukeboxErrorFlow.value = null
    }

    fun submitSongWish(urlOrId: String, prefilledTitle: String?, requesterName: String) {
        viewModelScope.launch {
            jukeboxBusyFlow.value = true
            jukeboxErrorFlow.value = null
            jukeboxMessageFlow.value = null
            val state = uiState.value
            val todayIso = repo.todayIso(state.bundle)
            val customBanned = JukeboxValidator.parseCustomBannedWords(state.bundle.siteAnnouncements)
            val breakKey = state.snapshot.transitionKey.ifBlank { "day-$todayIso" }
            val res = repo.submitJukeboxSong(
                schoolId = state.bundle.schoolId,
                todayIso = todayIso,
                breakKey = breakKey,
                rawUrlOrId = urlOrId,
                prefilledTitle = prefilledTitle,
                rawRequesterName = requesterName,
                customBanned = customBanned
            )
            res.onSuccess { msg ->
                jukeboxMessageFlow.value = msg
                repo.syncInteractiveData(state.bundle.schoolId, todayIso, state.bundle.discordSongs)
            }.onFailure { err ->
                jukeboxErrorFlow.value = err.message ?: "Nem sikerült beküldeni a zenét."
            }
            jukeboxBusyFlow.value = false
        }
    }

    fun runDjAction(
        action: String,
        songId: String? = null,
        title: String? = null,
        ytId: String? = null,
        by: String? = null
    ) {
        viewModelScope.launch {
            jukeboxBusyFlow.value = true
            jukeboxErrorFlow.value = null
            jukeboxMessageFlow.value = null
            val state = uiState.value
            val todayIso = repo.todayIso(state.bundle)
            val res = repo.performDjAction(
                schoolId = state.bundle.schoolId,
                todayIso = todayIso,
                action = action,
                songId = songId,
                title = title,
                ytId = ytId,
                by = by
            )
            res.onSuccess { msg ->
                jukeboxMessageFlow.value = msg
                val schoolRes = repo.syncSchoolData()
                val fresh = schoolRes.getOrDefault(state.bundle)
                repo.syncInteractiveData(fresh.schoolId, todayIso, fresh.discordSongs)
            }.onFailure { err ->
                jukeboxErrorFlow.value = err.message ?: "A DJ művelet nem sikerült."
            }
            jukeboxBusyFlow.value = false
        }
    }

    fun sendVibe(vibeId: String) {
        viewModelScope.launch {
            val state = uiState.value
            val todayIso = repo.todayIso(state.bundle)
            repo.sendSchoolVibe(state.bundle.schoolId, todayIso, vibeId)
        }
    }

    fun openAdventDoor(doorDay: Int) {
        viewModelScope.launch {
            repo.markAdventDoorOpened(uiState.value.bundle.schoolId, doorDay)
        }
    }

    fun askAi(question: String) {
        val clean = question.trim()
        if (clean.isBlank() || askBusyFlow.value) return
        viewModelScope.launch {
            val historyBefore = askMessagesFlow.value
            askMessagesFlow.value = historyBefore + AskChatTurn("user", clean)
            askBusyFlow.value = true
            val res = repo.askAssistant(clean, historyBefore)
            val replyText = res.getOrElse { it.message ?: "Most nem tudok válaszolni, próbáld később." }
            askMessagesFlow.value = askMessagesFlow.value + AskChatTurn("model", replyText)
            askBusyFlow.value = false
        }
    }

    fun sendFeedback(kind: String, title: String, details: String, by: String) {
        viewModelScope.launch {
            feedbackBusyFlow.value = true
            feedbackStatusFlow.value = null
            val customBanned = JukeboxValidator.parseCustomBannedWords(uiState.value.bundle.siteAnnouncements)
            val res = repo.submitFeedback(kind, title, details, by, customBanned)
            feedbackStatusFlow.value = res.getOrElse { it.message ?: "A küldés nem sikerült." }
            feedbackBusyFlow.value = false
        }
    }

    fun savePersonalLesson(weekday: Int, position: Int, subject: String, room: String) {
        viewModelScope.launch {
            val current = uiState.value.session.mySchedule.toMutableMap()
            val dayKey = weekday.toString()
            val posKey = position.toString()
            val dayMap = current[dayKey]?.toMutableMap() ?: mutableMapOf()
            if (subject.isBlank() && room.isBlank()) {
                dayMap.remove(posKey)
            } else {
                dayMap[posKey] = MyLessonEntry(subject = subject.trim(), room = room.trim())
            }
            if (dayMap.isEmpty()) current.remove(dayKey) else current[dayKey] = dayMap
            repo.saveMySchedule(uiState.value.bundle.schoolId, current)
            SuliBellWidgetProvider.updateAllWidgets(app)
            BellAlarmScheduler.scheduleAll(app)
        }
    }

    fun clearAuthFeedback() {
        authErrorFlow.value = null
        authMessageFlow.value = null
    }

    fun loginWithPin(name: String, pin: String) {
        viewModelScope.launch {
            authBusyFlow.value = true
            authErrorFlow.value = null
            authMessageFlow.value = null
            when (val outcome = repo.loginWithPin(uiState.value.bundle.schoolId, name, pin)) {
                is AuthOutcome.Success -> {
                    twoFaFlow.value = null
                    authMessageFlow.value = "Sikeres belépés: ${outcome.session.playerName}"
                    SuliBellWidgetProvider.updateAllWidgets(app)
                }
                is AuthOutcome.TwoFaRequired -> {
                    twoFaFlow.value = TwoFaPendingState(
                        challengeId = outcome.challengeId,
                        maskedEmail = outcome.maskedEmail,
                        playerName = outcome.playerName,
                        needsPinUpgrade = outcome.needsPinUpgrade
                    )
                }
                is AuthOutcome.Error -> {
                    authErrorFlow.value = outcome.message
                }
            }
            authBusyFlow.value = false
        }
    }

    fun registerOrSaveProfile(name: String, pin: String) {
        viewModelScope.launch {
            authBusyFlow.value = true
            authErrorFlow.value = null
            authMessageFlow.value = null
            when (val outcome = repo.saveOrRegisterProfile(uiState.value.bundle.schoolId, name, pin)) {
                is AuthOutcome.Success -> {
                    twoFaFlow.value = null
                    authMessageFlow.value = "Profil mentve: ${outcome.session.playerName}"
                }
                is AuthOutcome.TwoFaRequired -> {
                    twoFaFlow.value = TwoFaPendingState(
                        challengeId = outcome.challengeId,
                        maskedEmail = outcome.maskedEmail,
                        playerName = outcome.playerName,
                        needsPinUpgrade = outcome.needsPinUpgrade
                    )
                }
                is AuthOutcome.Error -> {
                    authErrorFlow.value = outcome.message
                }
            }
            authBusyFlow.value = false
        }
    }

    fun verifyTwoFaCode(code: String, newPin: String? = null) {
        val pending = twoFaFlow.value ?: return
        viewModelScope.launch {
            authBusyFlow.value = true
            authErrorFlow.value = null
            when (val outcome = repo.verifyTwoFa(pending.challengeId, code, newPin)) {
                is AuthOutcome.Success -> {
                    twoFaFlow.value = null
                    authMessageFlow.value = "2FA ellenőrzés sikeres!"
                    SuliBellWidgetProvider.updateAllWidgets(app)
                }
                is AuthOutcome.Error -> {
                    authErrorFlow.value = outcome.message
                }
                is AuthOutcome.TwoFaRequired -> Unit
            }
            authBusyFlow.value = false
        }
    }

    fun cancelTwoFa() {
        twoFaFlow.value = null
        clearAuthFeedback()
    }

    fun resendTwoFa() {
        val pending = twoFaFlow.value ?: return
        viewModelScope.launch {
            authBusyFlow.value = true
            val res = repo.resendTwoFa(pending.challengeId)
            res.onSuccess { masked ->
                authMessageFlow.value = "Új kód elküldve ide: $masked"
            }.onFailure { err ->
                authErrorFlow.value = err.message
            }
            authBusyFlow.value = false
        }
    }

    fun requestPinReset(name: String) {
        viewModelScope.launch {
            authBusyFlow.value = true
            authErrorFlow.value = null
            val res = repo.requestPinReset(uiState.value.bundle.schoolId, name)
            res.onSuccess { msg -> authMessageFlow.value = msg }
                .onFailure { err -> authErrorFlow.value = err.message }
            authBusyFlow.value = false
        }
    }

    fun redeemVipCode(code: String) {
        viewModelScope.launch {
            authBusyFlow.value = true
            authErrorFlow.value = null
            val res = repo.redeemVipCode(uiState.value.bundle.schoolId, code)
            res.onSuccess { msg -> authMessageFlow.value = msg }
                .onFailure { err -> authErrorFlow.value = err.message }
            authBusyFlow.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.logout(uiState.value.bundle.schoolId)
            twoFaFlow.value = null
            authMessageFlow.value = "Kijelentkeztél."
            SuliBellWidgetProvider.updateAllWidgets(app)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        updatePreferences { it.copy(notificationsEnabled = enabled) }
    }

    fun setLeadMinutes(minutes: Int) {
        updatePreferences { it.copy(leadMinutes = minutes.coerceIn(1, 10)) }
    }

    fun setAlertMode(mode: AlertMode) {
        updatePreferences { it.copy(alertMode = mode) }
    }

    fun setInAppBellHaptics(enabled: Boolean) {
        updatePreferences { it.copy(inAppBellHaptics = enabled) }
    }

    fun setTheme(themeId: SuliBellThemeId) {
        val inChristmasSeason = isChristmasSeason(uiState.value.todayDate)
        updatePreferences { prefs ->
            when {
                inChristmasSeason && (themeId == SuliBellThemeId.NEON_DARK || themeId == SuliBellThemeId.LIGHT) ->
                    prefs.copy(themeId = themeId, holidayAutoTheme = false)
                else ->
                    prefs.copy(themeId = themeId)
            }
        }
    }

    fun setHolidayAutoTheme(enabled: Boolean) {
        updatePreferences { it.copy(holidayAutoTheme = enabled) }
    }

    fun setSnowEffectEnabled(enabled: Boolean) {
        updatePreferences { it.copy(snowEffectEnabled = enabled) }
    }

    fun setSantaFrameEnabled(enabled: Boolean) {
        updatePreferences { it.copy(santaFrameEnabled = enabled) }
    }

    fun sendTestNotification() {
        val prefs = uiState.value.prefs
        NotificationHelper(app).showPreBellNotification(
            title = "SuliBell próbaértesítés",
            body = "Az értesítések és a csengetés előtti riasztás megfelelően működnek!",
            alertMode = prefs.alertMode,
            isTest = true
        )
    }

    private fun updatePreferences(transform: (AppPreferencesState) -> AppPreferencesState) {
        viewModelScope.launch {
            val next = transform(uiState.value.prefs)
            repo.saveAppPreferences(next)
            BellAlarmScheduler.scheduleAll(app)
        }
    }

    private data class DataBundleTuple(
        val nowMillis: Long,
        val bundle: CachedSchoolBundle,
        val session: UserSessionState,
        val prefs: AppPreferencesState,
        val community: CachedCommunityData
    )

    private data class StatusTuple(
        val isSyncing: Boolean,
        val isOffline: Boolean,
        val authBusy: Boolean,
        val authMessage: String?,
        val authError: String?,
        val twoFa: TwoFaPendingState?
    )

    private data class InteractiveStatusTuple(
        val jukeboxBusy: Boolean,
        val jukeboxMessage: String?,
        val jukeboxError: String?,
        val askMessages: List<AskChatTurn>,
        val askBusy: Boolean,
        val feedbackBusy: Boolean,
        val feedbackStatus: String?
    )
}
