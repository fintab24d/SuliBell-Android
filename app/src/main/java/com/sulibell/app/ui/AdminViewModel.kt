package com.sulibell.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sulibell.app.SuliBellApp
import com.sulibell.app.data.AdminApiClient
import com.sulibell.app.data.AdminAppConfigDto
import com.sulibell.app.data.AdminDashboardData
import com.sulibell.app.data.AdminMaintConfigDto
import com.sulibell.app.data.AdminRadioTrackDto
import com.sulibell.app.data.AdminTwoFaChallenge
import com.sulibell.app.data.AdminTwoFaStartResult
import com.sulibell.app.data.LinkedAdminInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

data class AdminUiState(
    val isAuthenticated: Boolean = false,
    val adminEmail: String = "",
    val linkedInfo: LinkedAdminInfo? = null,
    val twoFaChallenge: AdminTwoFaChallenge? = null,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val dashboard: AdminDashboardData? = null
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SuliBellApp
    private val cacheStore = app.container.cacheStore
    private val api = AdminApiClient(cacheStore)

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    var onGlobalRefreshNeeded: (() -> Unit)? = null

    init {
        val saved = cacheStore.readAdminSession()
        if (saved.isAuthenticated) {
            _uiState.update { it.copy(isAuthenticated = true, adminEmail = saved.email) }
            loadDashboard()
        }
    }

    fun checkLinkedAdmin(schoolId: String, playerId: String, sessionToken: String) {
        if (_uiState.value.isAuthenticated || schoolId.isBlank() || sessionToken.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val info = api.resolveLinkedAdmin(schoolId, playerId, sessionToken)
            _uiState.update { it.copy(linkedInfo = info) }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun startLogin(email: String, password: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            when (val res = api.startAdminLogin2fa(email, password)) {
                is AdminTwoFaStartResult.Challenge -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            twoFaChallenge = res.challenge,
                            statusMessage = "6 jegyű 2FA kód elküldve: ${res.challenge.maskedEmail}"
                        )
                    }
                }
                is AdminTwoFaStartResult.Error -> {
                    _uiState.update { it.copy(isBusy = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun verifyTwoFa(code: String) {
        val challenge = _uiState.value.twoFaChallenge ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            api.verifyAdmin2fa(challenge, code)
                .onSuccess { session ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            isAuthenticated = true,
                            adminEmail = session.email,
                            twoFaChallenge = null,
                            statusMessage = "Sikeres admin belépés!"
                        )
                    }
                    loadDashboard()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Hibás 2FA kód.") }
                }
        }
    }

    fun resendTwoFa() {
        val challenge = _uiState.value.twoFaChallenge ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            api.resendAdmin2fa(challenge.challengeId)
                .onSuccess { masked ->
                    _uiState.update { it.copy(isBusy = false, statusMessage = "Új 2FA kód elküldve: $masked") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Sikertelen újraküldés.") }
                }
        }
    }

    fun cancelTwoFa() {
        _uiState.update { it.copy(twoFaChallenge = null, statusMessage = null, errorMessage = null) }
    }

    fun logout() {
        viewModelScope.launch(Dispatchers.IO) {
            api.logoutAdmin()
            _uiState.update {
                AdminUiState(
                    isAuthenticated = false,
                    statusMessage = "Kiléptél az admin felületről."
                )
            }
        }
    }

    fun loadDashboard(silent: Boolean = false) {
        if (!_uiState.value.isAuthenticated) return
        viewModelScope.launch(Dispatchers.IO) {
            if (!silent) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            api.loadDashboard()
                .onSuccess { data ->
                    _uiState.update { it.copy(isLoading = false, dashboard = data) }
                }
                .onFailure { err ->
                    val msg = err.message ?: "Nem sikerült betölteni az admin adatokat."
                    if (msg.contains("lejárt", ignoreCase = true)) {
                        api.logoutAdmin()
                        _uiState.update {
                            AdminUiState(isAuthenticated = false, errorMessage = msg)
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                    }
                }
        }
    }

    private fun runMutation(successText: String, block: suspend (String) -> Result<Unit>) {
        val schoolId = _uiState.value.dashboard?.schoolId.orEmpty()
        if (schoolId.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            block(schoolId)
                .onSuccess {
                    _uiState.update { it.copy(isBusy = false, statusMessage = successText) }
                    loadDashboard(silent = true)
                    onGlobalRefreshNeeded?.invoke()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "A művelet nem sikerült."
                        )
                    }
                }
        }
    }

    // --- Daily ---
    fun addChange(day: String, kind: String, lessonLabel: String, text: String) =
        runMutation("Változás mentve.") { schoolId -> api.addChange(schoolId, day, kind, lessonLabel, text) }

    fun deleteChange(id: String) =
        runMutation("Változás törölve.") { api.deleteChange(id) }

    fun upsertMenu(day: String, text: String) =
        runMutation("Étlap mentve.") { schoolId -> api.upsertMenu(schoolId, day, text) }

    fun deleteMenu(id: String) =
        runMutation("Étlap törölve.") { api.deleteMenu(id) }

    fun addAnnouncement(text: String, until: String?) =
        runMutation("Közlemény közzétéve.") { schoolId -> api.addAnnouncement(schoolId, text, until) }

    fun deleteAnnouncement(id: String) =
        runMutation("Közlemény törölve.") { api.deleteAnnouncement(id) }

    fun updateSettings(patch: JsonObject, message: String = "Beállítás mentve.") =
        runMutation(message) { schoolId -> api.updateSettings(schoolId, patch) }

    fun sendPush(title: String, body: String) =
        runMutation("Push értesítés elküldve.") { schoolId -> api.sendPush(schoolId, title, body) }

    fun createPoll(question: String, options: List<String>) =
        runMutation("Új szavazás elindítva.") { schoolId -> api.createPoll(schoolId, question, options) }

    fun setPollActive(pollId: String, active: Boolean) =
        runMutation(if (active) "Szavazás újraaktiválva." else "Szavazás lezárva.") { schoolId ->
            api.setPollActive(schoolId, pollId, active)
        }

    fun deletePoll(pollId: String) =
        runMutation("Szavazás törölve.") { api.deletePoll(pollId) }

    // --- Schedules & Calendar ---
    fun createSchedule(name: String) =
        runMutation("Új csengetési rend létrehozva.") { schoolId -> api.createSchedule(schoolId, name) }

    fun setDefaultSchedule(scheduleId: String) =
        runMutation("Alapértelmezett rend frissítve.") { schoolId -> api.setDefaultSchedule(schoolId, scheduleId) }

    fun deleteSchedule(scheduleId: String) =
        runMutation("Csengetési rend törölve.") { api.deleteSchedule(scheduleId) }

    fun addLesson(scheduleId: String, label: String, start: String, end: String, position: Int) =
        runMutation("Óra hozzáadva.") { api.addLesson(scheduleId, label, start, end, position) }

    fun updateLesson(lessonId: String, label: String, start: String, end: String) =
        runMutation("Óra frissítve.") { api.updateLesson(lessonId, label, start, end) }

    fun deleteLesson(lessonId: String) =
        runMutation("Óra törölve.") { api.deleteLesson(lessonId) }

    fun upsertScheduleDate(day: String, scheduleId: String) =
        runMutation("Különleges nap mentve.") { schoolId -> api.upsertScheduleDate(schoolId, day, scheduleId) }

    fun deleteScheduleDate(id: String) =
        runMutation("Különleges nap visszaállítva.") { api.deleteScheduleDate(id) }

    fun upsertClosedDay(day: String, reason: String) =
        runMutation("Tanítás nélküli nap mentve.") { schoolId -> api.upsertClosedDay(schoolId, day, reason) }

    fun deleteClosedDay(id: String) =
        runMutation("Tanítás nélküli nap törölve.") { api.deleteClosedDay(id) }

    fun addCountdown(title: String, kind: String, date: String, time: String) =
        runMutation("Visszaszámláló hozzáadva.") { schoolId -> api.addCountdown(schoolId, title, kind, date, time) }

    fun deleteCountdown(id: String) =
        runMutation("Visszaszámláló törölve.") { api.deleteCountdown(id) }

    // --- Music & Radio ---
    fun approveSong(songId: String) =
        runMutation("Zene elfogadva a sorba.") { schoolId -> api.approveSong(schoolId, songId) }

    fun deleteSong(songId: String) =
        runMutation("Zene törölve.") { schoolId -> api.deleteSong(schoolId, songId) }

    fun playSongNow(title: String, ytId: String, by: String) =
        runMutation("Most szól: $title") { schoolId -> api.playSongNow(schoolId, title, ytId, by) }

    fun clearDjNow() =
        runMutation("Visszaállítva az automatikus műsorra.") { schoolId -> api.clearDjNow(schoolId) }

    fun saveRadioTracks(tracks: List<AdminRadioTrackDto>) =
        runMutation("SuliRádió lista mentve.") { schoolId -> api.saveCustomRadioTracks(schoolId, tracks) }

    // --- Users & Moderation ---
    fun resetPlayerPin(playerId: String) =
        runMutation("PIN nullázva.") { schoolId -> api.resetPlayerPin(schoolId, playerId) }

    fun dismissPinReset(requestId: String) =
        runMutation("PIN kérelem elutasítva.") { schoolId -> api.dismissPinReset(schoolId, requestId) }

    fun setPlayerRoles(playerId: String, roles: List<String>) =
        runMutation("Rangok frissítve.") { schoolId -> api.setPlayerRoles(schoolId, playerId, roles) }

    fun setPlayerVip(playerId: String, tier: String?) =
        runMutation("VIP rang frissítve.") { schoolId -> api.setPlayerVip(schoolId, playerId, tier) }

    fun setProfile2faEmail(playerId: String, email: String) =
        runMutation("2FA e-mail mentve.") { schoolId -> api.setProfile2faEmail(schoolId, playerId, email) }

    fun deletePlayerProfile(playerId: String) =
        runMutation("Profil törölve.") { schoolId -> api.deletePlayerProfile(schoolId, playerId) }

    fun saveBannedWords(words: List<String>) =
        runMutation("AutoMod tiltott szavak mentve.") { schoolId -> api.saveBannedWords(schoolId, words) }

    // --- Settings & System ---
    fun updateSchoolName(name: String) =
        runMutation("Iskola neve mentve.") { schoolId -> api.updateSchoolName(schoolId, name) }

    fun saveMaintConfig(cfg: AdminMaintConfigDto) =
        runMutation("Karbantartás beállítás mentve.") { schoolId -> api.saveMaintConfig(schoolId, cfg) }

    fun saveAppConfig(cfg: AdminAppConfigDto) =
        runMutation("Android app kiadási adatok mentve.") { schoolId -> api.saveAppConfig(schoolId, cfg) }
}
