package com.sulibell.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

@Serializable
data class LessonDto(
    val id: String = "",
    val label: String = "",
    @SerialName("start_time") val startTime: String = "08:00:00",
    @SerialName("end_time") val endTime: String = "08:45:00",
    val position: Int = 1
)

@Serializable
data class ScheduleDto(
    val id: String = "",
    val name: String = "",
    val weekdays: List<Int> = emptyList(),
    @SerialName("is_default") val isDefault: Boolean = false,
    val lessons: List<LessonDto> = emptyList()
)

@Serializable
data class ClosedDayDto(
    val day: String = "",
    val reason: String = ""
)

@Serializable
data class ScheduleDateDto(
    val id: String = "",
    val day: String = "",
    @SerialName("schedule_id") val scheduleId: String = ""
)

@Serializable
data class DayChangeDto(
    val id: String = "",
    val day: String = "",
    val kind: String = "",
    @SerialName("lesson_label") val lessonLabel: String = "",
    val text: String = ""
)

@Serializable
data class CountdownDto(
    val id: String = "",
    val title: String = "",
    val kind: String = "other",
    @SerialName("target_date") val targetDate: String = "",
    @SerialName("target_time") val targetTime: String = "00:00:00"
)

@Serializable
data class AnnouncementRowDto(
    val id: String = "",
    val text: String = "",
    @SerialName("active_until") val activeUntil: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class MenuRowDto(
    val id: String = "",
    val day: String = "",
    val text: String = ""
)

@Serializable
data class SchoolSettingsDto(
    val timezone: String = "Europe/Budapest",
    val theme: String = "dark",
    @SerialName("sound_enabled") val soundEnabled: Boolean = true,
    @SerialName("site_version") val siteVersion: String = "",
    @SerialName("version_note") val versionNote: String = "",
    @SerialName("alert_text") val alertText: String = "",
    @SerialName("alert_active") val alertActive: Boolean = false,
    @SerialName("lunch_after") val lunchAfter: Int? = null,
    @SerialName("year_start") val yearStart: String? = null,
    @SerialName("year_end") val yearEnd: String? = null,
    @SerialName("rest_mode") val restMode: Boolean = false,
    @SerialName("ask_enabled") val askEnabled: Boolean = true
)

@Serializable
data class SchoolRowDto(
    val id: String = "",
    val name: String = "SuliBell",
    val settings: JsonElement? = null,
    val schedules: List<ScheduleDto> = emptyList(),
    @SerialName("closed_days") val closedDays: List<ClosedDayDto> = emptyList(),
    val countdowns: List<CountdownDto> = emptyList(),
    val announcements: List<AnnouncementRowDto> = emptyList(),
    @SerialName("schedule_dates") val scheduleDates: List<ScheduleDateDto> = emptyList(),
    val changes: List<DayChangeDto> = emptyList(),
    val menus: List<MenuRowDto> = emptyList()
)

fun decodeSchoolSettings(element: JsonElement?, json: Json = SupabaseProvider.json): SchoolSettingsDto {
    if (element == null) return SchoolSettingsDto()
    return runCatching {
        when (element) {
            is JsonObject -> json.decodeFromJsonElement<SchoolSettingsDto>(element)
            is JsonArray -> {
                val first = element.firstOrNull()
                if (first is JsonObject) json.decodeFromJsonElement<SchoolSettingsDto>(first)
                else SchoolSettingsDto()
            }
            else -> SchoolSettingsDto()
        }
    }.getOrDefault(SchoolSettingsDto())
}

@Serializable
data class DiscordAnnouncementDto(
    val id: String = "",
    val text: String = "",
    val caption: String? = null,
    val images: List<String> = emptyList(),
    val author: String? = null,
    val at: Long = 0L
)

@Serializable
data class DiscordSongDto(
    val id: String = "",
    val day: String = "",
    val title: String = "",
    val by: String = "",
    val ytId: String? = null,
    val votes: Int = 1,
    val vip: Boolean = false,
    val at: Long = 0L
)

@Serializable
data class DiscordBridgeSyncResponse(
    val ok: Boolean = false,
    val announcements: List<DiscordAnnouncementDto> = emptyList(),
    val songs: List<DiscordSongDto> = emptyList()
)

@Serializable
data class AnnouncementItem(
    val id: String,
    val text: String,
    val images: List<String> = emptyList(),
    val author: String? = null,
    val activeUntil: String? = null,
    val timestampMs: Long = 0L,
    val isFromDiscord: Boolean = false
)

@Serializable
data class MobileAppRemoteConfig(
    val status: String = "coming_soon",
    val apkUrl: String = "/sulibell.apk",
    val latestVersion: String = "1.0.0",
    val minVersion: String = "1.0.0",
    val apkSizeLabel: String = "",
    val releaseNotes: String = "",
    val inAppBannerEnabled: Boolean = false,
    val inAppBannerText: String = "",
    val forceUpdate: Boolean = false
)

@Serializable
data class CachedSchoolBundle(
    val schoolId: String = "",
    val schoolName: String = "SuliBell",
    val settings: SchoolSettingsDto = SchoolSettingsDto(),
    val schedules: List<ScheduleDto> = emptyList(),
    val closedDays: List<ClosedDayDto> = emptyList(),
    val countdowns: List<CountdownDto> = emptyList(),
    val siteAnnouncements: List<AnnouncementRowDto> = emptyList(),
    val discordAnnouncements: List<DiscordAnnouncementDto> = emptyList(),
    val discordSongs: List<DiscordSongDto> = emptyList(),
    val scheduleDates: List<ScheduleDateDto> = emptyList(),
    val changes: List<DayChangeDto> = emptyList(),
    val menus: List<MenuRowDto> = emptyList(),
    val lastSyncedAtMillis: Long = 0L,
    val isFromCacheOnly: Boolean = true
)

@Serializable
data class MyLessonEntry(
    val subject: String = "",
    val room: String = ""
)

typealias MyScheduleMap = Map<String, Map<String, MyLessonEntry>>

@Serializable
data class PlayerProfileDirectoryRow(
    @SerialName("player_id") val playerId: String = "",
    @SerialName("player_name") val playerName: String = "",
    @SerialName("has_pin") val hasPin: Boolean = false,
    val roles: List<String> = emptyList(),
    @SerialName("vip_tier") val vipTier: String? = null
)

@Serializable
data class ArenaLeaderRowDto(
    @SerialName("player_id") val playerId: String = "",
    @SerialName("player_name") val playerName: String = "",
    val mode: String = "reflex",
    val score: Long = 0L,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ChampionRpcRowDto(
    val period: String = "",
    val rank: Int = 1,
    @SerialName("player_id") val playerId: String = "",
    @SerialName("player_name") val playerName: String = "",
    val wins: Int = 0,
    @SerialName("total_score") val totalScore: Long = 0L
)

@Serializable
data class SupporterDto(
    val id: String = "",
    val name: String = "",
    @SerialName("class_name") val className: String? = null,
    val message: String? = null,
    @SerialName("is_top_tier") val isTopTier: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class CachedCommunityData(
    val leaderboard: List<ArenaLeaderRowDto> = emptyList(),
    val champions: List<ChampionRpcRowDto> = emptyList(),
    val directory: List<PlayerProfileDirectoryRow> = emptyList(),
    val supporters: List<SupporterDto> = emptyList(),
    val updatedAtMillis: Long = 0L
)

@Serializable
data class UserSessionState(
    val playerId: String = "",
    val playerName: String = "",
    val sessionToken: String = "",
    val hasPin: Boolean = false,
    val roles: List<String> = emptyList(),
    val vipTier: String? = null,
    val pinDigits: Int = 4,
    val mySchedule: MyScheduleMap = emptyMap()
) {
    val isLoggedIn: Boolean
        get() = sessionToken.isNotBlank() && playerName.isNotBlank()
}

@Serializable
enum class AlertMode {
    SOUND_AND_VIBRATION,
    VIBRATION_ONLY,
    SILENT
}

@Serializable
enum class SuliBellThemeId(
    val displayName: String,
    val requiresVip: Boolean,
    val isHoliday: Boolean = false
) {
    NEON_DARK("SuliBell Neon Sötét", false, false),
    LIGHT("Világos mód", false, false),
    CHRISTMAS("🎄 Karácsonyi Fenyő", false, true),
    CHRISTMAS_LIGHT("❄️ Havas Karácsony", false, true),
    AURORA("🌌 Északi fény (Aurora)", false, true),
    GINGERBREAD("🍪 Mézeskalács", false, true),
    CYBERPUNK_PURPLE("Cyberpunk Lila", true, false),
    BLOOD_RED("Vérvörös", true, false),
    OLED_BLACK("Tiszta OLED Fekete", true, false),
    GOLD_VIP("Arany VIP", true, false)
}

@Serializable
data class AppPreferencesState(
    val notificationsEnabled: Boolean = false,
    val leadMinutes: Int = 2,
    val alertMode: AlertMode = AlertMode.SOUND_AND_VIBRATION,
    val inAppBellHaptics: Boolean = true,
    val ongoingNotificationEnabled: Boolean = false,
    val muteReminderEnabled: Boolean = false,
    val muteReminderLeadMinutes: Int = 2,
    val scheduleOverrideMode: String = "auto",
    val customLessonMinutes: Int = 40,
    val customBreakMinutes: Int = 10,
    val customStartHourMinute: String = "08:00",
    val themeId: SuliBellThemeId = SuliBellThemeId.NEON_DARK,
    val holidayAutoTheme: Boolean = true,
    val snowEffectEnabled: Boolean = true,
    val santaFrameEnabled: Boolean = true,
    val guestDisplayName: String = "",
    val adventOpenedDays: List<Int> = emptyList()
)

// --- RPC & Edge Function Payloads ---

@Serializable
data class LoginRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_name") val pName: String,
    @SerialName("p_pin") val pPin: String
)

@Serializable
data class SaveProfileRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_name") val pName: String,
    @SerialName("p_pin") val pPin: String?,
    @SerialName("p_name_key") val pNameKey: String,
    @SerialName("p_token") val pToken: String?
)

@Serializable
data class AccountStateRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_token") val pToken: String
)

@Serializable
data class SaveAccountPatchRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_token") val pToken: String,
    @SerialName("p_patch") val pPatch: JsonObject
)

@Serializable
data class LogoutSessionRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_token") val pToken: String
)

@Serializable
data class PinResetRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_name") val pName: String,
    @SerialName("p_note") val pNote: String = ""
)

@Serializable
data class RedeemVipRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_token") val pToken: String,
    @SerialName("p_code") val pCode: String
)

@Serializable
data class ArenaLeaderboardRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_day") val pDay: String
)

@Serializable
data class SyncedAdventDto(
    val openedDays: List<Int> = emptyList(),
    val themeMode: String = "auto",
    val snowEnabled: Boolean = true,
    val santaFrameEnabled: Boolean = true
)

@Serializable
data class RemoteAccountDataDto(
    val mySchedule: Map<String, Map<String, MyLessonEntry>>? = null,
    val advent: SyncedAdventDto? = null
)

@Serializable
data class ProfileRpcResponse(
    val ok: Boolean? = null,
    val error: String? = null,
    val name: String? = null,
    @SerialName("player_id") val playerId: String? = null,
    @SerialName("existing_name") val existingName: String? = null,
    @SerialName("session_token") val sessionToken: String? = null,
    @SerialName("attempts_left") val attemptsLeft: Int? = null,
    @SerialName("retry_sec") val retrySec: Int? = null,
    @SerialName("vip_tier") val vipTier: String? = null,
    val roles: List<String>? = null,
    @SerialName("pin_digits") val pinDigits: Int? = null,
    @SerialName("requires_2fa") val requires2fa: Boolean? = null,
    @SerialName("already_pending") val alreadyPending: Boolean? = null,
    @SerialName("account_data") val accountData: RemoteAccountDataDto? = null
)

// --- Polls, Jukebox, Vibes, AI Ask, Feedback & Maintenance ---

@Serializable
data class PollDto(
    val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList()
)

@Serializable
data class PollCountsRpcRequest(
    @SerialName("p_poll") val pPoll: String
)

@Serializable
data class CastVoteRpcRequest(
    @SerialName("p_poll") val pPoll: String,
    @SerialName("p_opt") val pOpt: Int,
    @SerialName("p_voter") val pVoter: String
)

@Serializable
data class JukeboxStateRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_day") val pDay: String
)

@Serializable
data class JukeboxRowDto(
    @SerialName("song_id") val songId: String = "",
    val title: String = "",
    val requester: String? = null,
    @SerialName("yt_id") val ytId: String? = null,
    val kind: String? = "music",
    val votes: Int = 1,
    val deleted: Boolean = false,
    val approved: Boolean = true,
    @SerialName("approved_at") val approvedAt: String? = null,
    @SerialName("is_vip") val isVip: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class SubmitJukeboxWishRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_day") val pDay: String,
    @SerialName("p_id") val pId: String,
    @SerialName("p_title") val pTitle: String,
    @SerialName("p_by") val pBy: String,
    @SerialName("p_yt") val pYt: String? = null,
    @SerialName("p_media") val pMedia: String? = null,
    @SerialName("p_kind") val pKind: String = "music",
    @SerialName("p_voter") val pVoter: String? = null,
    @SerialName("p_vip") val pVip: Boolean = false
)

@Serializable
data class SongWishItem(
    val id: String,
    val day: String,
    val title: String,
    val by: String,
    val ytId: String? = null,
    val votes: Int = 1,
    val approved: Boolean = true,
    val isVip: Boolean = false,
    val sortTimestampMs: Long = 0L,
    val isFromDiscord: Boolean = false
)

@Serializable
data class DjNowOverrideDto(
    val id: String = "",
    val day: String = "",
    val title: String = "",
    val ytId: String = "",
    val by: String? = null,
    val startedAtMs: Long = 0L,
    val dur: Int = 240
)

@Serializable
data class DjMusicActionRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_player") val pPlayer: String,
    @SerialName("p_token") val pToken: String,
    @SerialName("p_action") val pAction: String,
    @SerialName("p_payload") val pPayload: JsonObject
)

@Serializable
data class DjActionResponse(
    val ok: Boolean = true,
    val error: String? = null
)

@Serializable
data class VibeCountRowDto(
    val vibe: String = "",
    val cnt: Int = 0
)

@Serializable
data class AddVibeRpcRequest(
    @SerialName("p_school") val pSchool: String,
    @SerialName("p_day") val pDay: String,
    @SerialName("p_vibe") val pVibe: String
)

@Serializable
data class DiscordPostRequest(
    val action: String = "post",
    val kind: String,
    val title: String? = null,
    val details: String? = null,
    val by: String? = null,
    val ytId: String? = null
)

@Serializable
data class DiscordMediaCheckRequest(
    val action: String = "check_media",
    val ytId: String? = null,
    val title: String,
    val url: String? = null
)

@Serializable
data class DiscordSimpleResponse(
    val ok: Boolean = false,
    val error: String? = null
)

@Serializable
data class AskChatTurn(
    val role: String,
    val text: String
)

@Serializable
data class AskEdgeRequest(
    val slug: String,
    val question: String,
    val history: List<AskChatTurn> = emptyList()
)

@Serializable
data class AskEdgeResponse(
    val answer: String? = null,
    val error: String? = null,
    val detail: String? = null
)

@Serializable
data class MaintStateDto(
    val main: Boolean = false,
    val tv: Boolean = false,
    val text: String = "Az oldal jelenleg frissül, kérjük várj néhány pillanatot…"
)

@Serializable
data class CachedInteractiveData(
    val activePoll: PollDto? = null,
    val pollCounts: List<Int> = emptyList(),
    val votedPolls: Map<String, Int> = emptyMap(),
    val approvedSongs: List<SongWishItem> = emptyList(),
    val pendingSongs: List<SongWishItem> = emptyList(),
    val submittedBreaksToday: Map<String, Int> = emptyMap(),
    val submittedBreaksDay: String = "",
    val vibeCounts: Map<String, Int> = emptyMap(),
    val vibeDay: String = "",
    val lastFeedbackSentAtMs: Long = 0L,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class RedeemVipResponse(
    val valid: Boolean = false,
    val tier: String? = null,
    val reason: String? = null
)

@Serializable
data class TwoFaRequest(
    val action: String,
    @SerialName("school_id") val schoolId: String? = null,
    val name: String? = null,
    val pin: String? = null,
    @SerialName("challenge_id") val challengeId: String? = null,
    val code: String? = null,
    @SerialName("new_pin") val newPin: String? = null
)

@Serializable
data class TwoFaResponse(
    val ok: Boolean = false,
    val error: String? = null,
    @SerialName("challenge_id") val challengeId: String? = null,
    @SerialName("masked_email") val maskedEmail: String? = null,
    @SerialName("player_name") val playerName: String? = null,
    @SerialName("needs_pin_upgrade") val needsPinUpgrade: Boolean? = null,
    @SerialName("attempts_left") val attemptsLeft: Int? = null,
    @SerialName("retry_sec") val retrySec: Int? = null,
    @SerialName("player_id") val playerId: String? = null,
    val name: String? = null,
    @SerialName("session_token") val sessionToken: String? = null,
    @SerialName("vip_tier") val vipTier: String? = null,
    val roles: List<String>? = null,
    @SerialName("pin_digits") val pinDigits: Int? = null,
    @SerialName("account_data") val accountData: RemoteAccountDataDto? = null
)
