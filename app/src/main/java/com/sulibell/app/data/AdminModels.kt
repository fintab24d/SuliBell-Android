package com.sulibell.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class AdminSessionState(
    val accessToken: String = "",
    val refreshToken: String = "",
    val email: String = ""
) {
    val isAuthenticated: Boolean
        get() = accessToken.isNotBlank() && refreshToken.isNotBlank()
}

data class LinkedAdminInfo(
    val profileName: String = "",
    val hasLinkedAdmin: Boolean = false,
    val email: String? = null,
    val hasStaffPw: Boolean = false
)

data class AdminTwoFaChallenge(
    val challengeId: String,
    val maskedEmail: String,
    val email: String
)

@Serializable
data class AdminClosedDayRowDto(
    val id: String = "",
    val day: String = "",
    val reason: String = ""
)

@Serializable
data class AdminFullSchoolDto(
    val id: String = "",
    val name: String = "SuliBell",
    val settings: JsonElement? = null,
    val schedules: List<ScheduleDto> = emptyList(),
    @SerialName("closed_days") val closedDays: List<AdminClosedDayRowDto> = emptyList(),
    val countdowns: List<CountdownDto> = emptyList(),
    val announcements: List<AnnouncementRowDto> = emptyList(),
    @SerialName("schedule_dates") val scheduleDates: List<ScheduleDateDto> = emptyList(),
    val changes: List<DayChangeDto> = emptyList(),
    val menus: List<MenuRowDto> = emptyList()
)

@Serializable
data class AdminSchoolMemberDto(
    @SerialName("school_id") val schoolId: String = "",
    val perms: List<String>? = null
)

@Serializable
data class AdminJukeboxRowDto(
    @SerialName("song_id") val songId: String = "",
    val day: String = "",
    val kind: String? = "music",
    val title: String = "",
    val requester: String? = null,
    @SerialName("yt_id") val ytId: String? = null,
    val votes: Int = 1,
    val approved: Boolean? = true,
    val deleted: Boolean? = false,
    @SerialName("is_vip") val isVip: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminPollDto(
    val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val active: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminPinResetRequestDto(
    val id: String = "",
    @SerialName("player_id") val playerId: String = "",
    @SerialName("player_name") val playerName: String = "",
    val note: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminProfileRowDto(
    @SerialName("player_id") val playerId: String = "",
    @SerialName("player_name") val playerName: String = "",
    @SerialName("has_pin") val hasPin: Boolean = false,
    val roles: List<String> = emptyList(),
    @SerialName("vip_tier") val vipTier: String? = null,
    @SerialName("twofa_email") val twoFaEmail: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class AdminAuditLogRowDto(
    val id: String = "",
    @SerialName("table_name") val tableName: String = "",
    val action: String = "",
    @SerialName("old_data") val oldData: JsonObject? = null,
    @SerialName("new_data") val newData: JsonObject? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class AdminVisitStatDto(
    val day: String = "",
    val path: String = "",
    val views: Int = 0,
    @SerialName("unique_visitors") val uniqueVisitors: Int = 0
)

@Serializable
data class AdminRadioTrackDto(
    val title: String = "",
    val ytId: String = ""
)

@Serializable
data class AdminMaintConfigDto(
    val active: Boolean = false,
    val message: String = "",
    val until: String = ""
)

@Serializable
data class AdminAppConfigDto(
    val status: String = "available",
    val apkUrl: String = "",
    val latestVersion: String = "1.0.0",
    val minVersion: String = "1.0.0",
    val apkSizeLabel: String = "",
    val releaseNotes: String = "",
    val inAppBannerEnabled: Boolean = false,
    val inAppBannerText: String = "",
    val forceUpdate: Boolean = false
)

data class AdminDashboardData(
    val schoolId: String = "",
    val schoolName: String = "SuliBell",
    val perms: List<String>? = null,
    val isFullAdmin: Boolean = true,
    val settingsJson: JsonObject = JsonObject(emptyMap()),
    val schedules: List<ScheduleDto> = emptyList(),
    val closedDays: List<AdminClosedDayRowDto> = emptyList(),
    val countdowns: List<CountdownDto> = emptyList(),
    val normalAnnouncements: List<AnnouncementRowDto> = emptyList(),
    val rawAnnouncements: List<AnnouncementRowDto> = emptyList(),
    val scheduleDates: List<ScheduleDateDto> = emptyList(),
    val changes: List<DayChangeDto> = emptyList(),
    val menus: List<MenuRowDto> = emptyList(),
    val pendingWishes: List<AdminJukeboxRowDto> = emptyList(),
    val approvedWishes: List<AdminJukeboxRowDto> = emptyList(),
    val polls: List<AdminPollDto> = emptyList(),
    val pollCounts: Map<String, List<Int>> = emptyMap(),
    val pinResetRequests: List<AdminPinResetRequestDto> = emptyList(),
    val profiles: List<AdminProfileRowDto> = emptyList(),
    val auditLogs: List<AdminAuditLogRowDto> = emptyList(),
    val visitStats: List<AdminVisitStatDto> = emptyList(),
    val pushSubCount: Int? = null,
    val bannedWords: List<String> = emptyList(),
    val radioTracks: List<AdminRadioTrackDto> = emptyList(),
    val maintConfig: AdminMaintConfigDto = AdminMaintConfigDto(),
    val appConfig: AdminAppConfigDto = AdminAppConfigDto(),
    val djNowTitle: String? = null
) {
    fun can(area: String): Boolean {
        if (isFullAdmin || perms == null) return true
        return area != "full" && perms.contains(area)
    }

    fun settingString(key: String, fallback: String = ""): String {
        val el = settingsJson[key] ?: return fallback
        return runCatching {
            val str = el.toString()
            if (str == "null") fallback else str.trim('"')
        }.getOrDefault(fallback)
    }

    fun settingBoolean(key: String, fallback: Boolean = false): Boolean {
        val el = settingsJson[key] ?: return fallback
        return runCatching {
            val str = el.toString()
            when (str) {
                "true" -> true
                "false" -> false
                else -> fallback
            }
        }.getOrDefault(fallback)
    }
}

sealed interface AdminTwoFaStartResult {
    data class Challenge(val challenge: AdminTwoFaChallenge) : AdminTwoFaStartResult
    data class Error(val message: String) : AdminTwoFaStartResult
}
