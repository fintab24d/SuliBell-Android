package com.sulibell.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import java.util.UUID

private val Context.suliBellDataStore: DataStore<Preferences> by preferencesDataStore(name = "sulibell_store")

class SuliBellCacheStore(private val context: Context) {

    companion object {
        private val KEY_SCHOOL_BUNDLE = stringPreferencesKey("school_bundle_json")
        private val KEY_USER_SESSION = stringPreferencesKey("user_session_json")
        private val KEY_APP_PREFS = stringPreferencesKey("app_prefs_json")
        private val KEY_COMMUNITY = stringPreferencesKey("community_data_json")
        private val KEY_INTERACTIVE = stringPreferencesKey("interactive_data_json")

        private const val FAST_PREFS_NAME = "sulibell_widget_fast_cache"
        private const val FAST_BUNDLE_KEY = "bundle"
        private const val FAST_SCHEDULE_KEY = "my_schedule"
        private const val FAST_PREFS_KEY = "prefs"
        private const val FAST_SESSION_KEY = "session"
        private const val FAST_COMMUNITY_KEY = "community"
        private const val FAST_INTERACTIVE_KEY = "interactive"
    }

    private val json = SupabaseProvider.json
    private val fastPrefs = context.getSharedPreferences(FAST_PREFS_NAME, Context.MODE_PRIVATE)

    val schoolBundleFlow: Flow<CachedSchoolBundle> = context.suliBellDataStore.data.map { prefs ->
        prefs[KEY_SCHOOL_BUNDLE]?.let { raw ->
            runCatching { json.decodeFromString<CachedSchoolBundle>(raw) }.getOrNull()
        } ?: CachedSchoolBundle()
    }

    val userSessionFlow: Flow<UserSessionState> = context.suliBellDataStore.data.map { prefs ->
        prefs[KEY_USER_SESSION]?.let { raw ->
            runCatching { json.decodeFromString<UserSessionState>(raw) }.getOrNull()
        } ?: UserSessionState(playerId = ensureOrCreatePlayerId())
    }

    val appPreferencesFlow: Flow<AppPreferencesState> = context.suliBellDataStore.data.map { prefs ->
        prefs[KEY_APP_PREFS]?.let { raw ->
            runCatching { json.decodeFromString<AppPreferencesState>(raw) }.getOrNull()
        } ?: AppPreferencesState()
    }

    val communityDataFlow: Flow<CachedCommunityData> = context.suliBellDataStore.data.map { prefs ->
        prefs[KEY_COMMUNITY]?.let { raw ->
            runCatching { json.decodeFromString<CachedCommunityData>(raw) }.getOrNull()
        } ?: CachedCommunityData()
    }

    val interactiveDataFlow: Flow<CachedInteractiveData> = context.suliBellDataStore.data.map { prefs ->
        prefs[KEY_INTERACTIVE]?.let { raw ->
            runCatching { json.decodeFromString<CachedInteractiveData>(raw) }.getOrNull()
        } ?: CachedInteractiveData()
    }

    private fun ensureOrCreatePlayerId(): String {
        val existing = fastPrefs.getString("anon_player_id", null)
        if (!existing.isNullOrBlank()) return existing
        val created = "and-${UUID.randomUUID()}"
        fastPrefs.edit().putString("anon_player_id", created).apply()
        return created
    }

    suspend fun saveSchoolBundle(bundle: CachedSchoolBundle) {
        val encoded = json.encodeToString(bundle)
        fastPrefs.edit().putString(FAST_BUNDLE_KEY, encoded).apply()
        context.suliBellDataStore.edit { it[KEY_SCHOOL_BUNDLE] = encoded }
    }

    suspend fun saveUserSession(session: UserSessionState) {
        val safeSession = if (session.playerId.isBlank()) {
            session.copy(playerId = ensureOrCreatePlayerId())
        } else {
            session
        }
        val encoded = json.encodeToString(safeSession)
        val schedEncoded = json.encodeToString(safeSession.mySchedule)
        fastPrefs.edit()
            .putString("anon_player_id", safeSession.playerId)
            .putString(FAST_SCHEDULE_KEY, schedEncoded)
            .putString(FAST_SESSION_KEY, encoded)
            .apply()
        context.suliBellDataStore.edit { it[KEY_USER_SESSION] = encoded }
    }

    suspend fun saveAppPreferences(prefsState: AppPreferencesState) {
        val encoded = json.encodeToString(prefsState)
        fastPrefs.edit().putString(FAST_PREFS_KEY, encoded).apply()
        context.suliBellDataStore.edit { it[KEY_APP_PREFS] = encoded }
    }

    suspend fun saveCommunityData(data: CachedCommunityData) {
        val encoded = json.encodeToString(data)
        fastPrefs.edit().putString(FAST_COMMUNITY_KEY, encoded).apply()
        context.suliBellDataStore.edit { it[KEY_COMMUNITY] = encoded }
    }

    suspend fun saveInteractiveData(data: CachedInteractiveData) {
        val encoded = json.encodeToString(data)
        fastPrefs.edit().putString(FAST_INTERACTIVE_KEY, encoded).apply()
        context.suliBellDataStore.edit { it[KEY_INTERACTIVE] = encoded }
    }

    // Fast synchronous readers for AppWidgetProvider, BroadcastReceiver, and Frame-1 startup
    fun readFastBundle(): CachedSchoolBundle {
        val raw = fastPrefs.getString(FAST_BUNDLE_KEY, null) ?: return CachedSchoolBundle()
        return runCatching { json.decodeFromString<CachedSchoolBundle>(raw) }.getOrDefault(CachedSchoolBundle())
    }

    fun readFastMySchedule(): MyScheduleMap {
        val raw = fastPrefs.getString(FAST_SCHEDULE_KEY, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<MyScheduleMap>(raw) }.getOrDefault(emptyMap())
    }

    fun readFastPreferences(): AppPreferencesState {
        val raw = fastPrefs.getString(FAST_PREFS_KEY, null) ?: return AppPreferencesState()
        return runCatching { json.decodeFromString<AppPreferencesState>(raw) }.getOrDefault(AppPreferencesState())
    }

    fun readFastSession(): UserSessionState {
        val raw = fastPrefs.getString(FAST_SESSION_KEY, null)
        val decoded = raw?.let { runCatching { json.decodeFromString<UserSessionState>(it) }.getOrNull() }
        return decoded ?: UserSessionState(playerId = ensureOrCreatePlayerId())
    }

    fun readFastCommunity(): CachedCommunityData {
        val raw = fastPrefs.getString(FAST_COMMUNITY_KEY, null) ?: return CachedCommunityData()
        return runCatching { json.decodeFromString<CachedCommunityData>(raw) }.getOrDefault(CachedCommunityData())
    }

    fun readFastInteractive(): CachedInteractiveData {
        val raw = fastPrefs.getString(FAST_INTERACTIVE_KEY, null) ?: return CachedInteractiveData()
        return runCatching { json.decodeFromString<CachedInteractiveData>(raw) }.getOrDefault(CachedInteractiveData())
    }
}
