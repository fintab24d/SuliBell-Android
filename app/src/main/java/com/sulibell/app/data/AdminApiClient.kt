package com.sulibell.app.data

import com.sulibell.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private val SYSTEM_ANNOUNCEMENT_PREFIXES = listOf(
    "__MAINT__:",
    "__PARTNERS__:",
    "__KOFI__:",
    "__BANNED_WORDS__:",
    "__RADIO__:",
    "__DJ_NOW__:",
    "__BETA__:",
    "__TV_DISPLAY__:",
    "__EXTRAS__:",
    "__APP_CONFIG__:"
)

class AdminApiClient(
    private val cacheStore: SuliBellCacheStore
) {
    private val json: Json = SupabaseProvider.json
    private val mediaJson = "application/json; charset=utf-8".toMediaType()
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey = BuildConfig.SUPABASE_ANON_KEY

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun isSystemAnnouncement(text: String): Boolean {
        val trimmed = text.trim()
        return SYSTEM_ANNOUNCEMENT_PREFIXES.any { trimmed.startsWith(it) }
    }

    private fun currentTodayIso(): String =
        Instant.now().atZone(ZoneId.of("Europe/Budapest")).toLocalDate().toString()

    // --- Auth & 2FA ---

    suspend fun resolveLinkedAdmin(
        schoolId: String,
        playerId: String,
        sessionToken: String
    ): LinkedAdminInfo? = withContext(Dispatchers.IO) {
        if (schoolId.isBlank() || playerId.isBlank() || sessionToken.isBlank()) return@withContext null
        runCatching {
            val body = buildJsonObject {
                put("p_school", schoolId)
                put("p_player", playerId)
                put("p_token", sessionToken)
            }
            val resp = rawRequest(
                method = "POST",
                url = "$baseUrl/rest/v1/rpc/resolve_linked_admin_login",
                jsonBody = body.toString(),
                bearer = anonKey
            )
            if (resp.code !in 200..299) return@withContext null
            val obj = json.decodeFromString<JsonObject>(resp.body)
            if (obj["ok"]?.jsonPrimitive?.booleanOrNull != true) return@withContext null
            LinkedAdminInfo(
                profileName = obj["profile_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                hasLinkedAdmin = obj["has_linked_admin"]?.jsonPrimitive?.booleanOrNull == true,
                email = obj["email"]?.jsonPrimitive?.contentOrNull,
                hasStaffPw = obj["has_staff_pw"]?.jsonPrimitive?.booleanOrNull == true
            )
        }.getOrNull()
    }

    suspend fun startAdminLogin2fa(email: String, password: String): AdminTwoFaStartResult =
        withContext(Dispatchers.IO) {
            val cleanEmail = email.trim()
            if (cleanEmail.isBlank() || password.isBlank()) {
                return@withContext AdminTwoFaStartResult.Error("Add meg az admin e-mail címet és a jelszót!")
            }
            runCatching {
                val payload = buildJsonObject {
                    put("action", "admin_login_start")
                    put("email", cleanEmail)
                    put("password", password)
                }
                val resp = rawRequest(
                    method = "POST",
                    url = "$baseUrl/functions/v1/auth-2fa",
                    jsonBody = payload.toString(),
                    bearer = anonKey
                )
                val obj = runCatching { json.decodeFromString<JsonObject>(resp.body) }.getOrNull()
                    ?: return@withContext AdminTwoFaStartResult.Error("Érvénytelen válasz a 2FA szervertől.")
                if (obj["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                    val code = obj["error"]?.jsonPrimitive?.contentOrNull
                    val retrySec = obj["retry_sec"]?.jsonPrimitive?.intOrNull
                    return@withContext AdminTwoFaStartResult.Error(translate2faError(code, retrySec))
                }
                val challengeId = obj["challenge_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val masked = obj["masked_email"]?.jsonPrimitive?.contentOrNull ?: "***"
                if (challengeId.isBlank()) {
                    return@withContext AdminTwoFaStartResult.Error("Hiányzik a 2FA ellenőrzési azonosító.")
                }
                AdminTwoFaStartResult.Challenge(
                    AdminTwoFaChallenge(
                        challengeId = challengeId,
                        maskedEmail = masked,
                        email = cleanEmail
                    )
                )
            }.getOrElse {
                AdminTwoFaStartResult.Error("Hálózati hiba az admin belépés során.")
            }
        }

    suspend fun verifyAdmin2fa(challenge: AdminTwoFaChallenge, code: String): Result<AdminSessionState> =
        withContext(Dispatchers.IO) {
            val cleanCode = code.filter(Char::isDigit).take(6)
            if (cleanCode.length != 6) {
                return@withContext Result.failure(IllegalArgumentException("Írd be a 6 jegyű e-mail kódot!"))
            }
            runCatching {
                val payload = buildJsonObject {
                    put("action", "admin_verify")
                    put("challenge_id", challenge.challengeId)
                    put("code", cleanCode)
                }
                val resp = rawRequest(
                    method = "POST",
                    url = "$baseUrl/functions/v1/auth-2fa",
                    jsonBody = payload.toString(),
                    bearer = anonKey
                )
                val obj = json.decodeFromString<JsonObject>(resp.body)
                if (obj["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                    val errCode = obj["error"]?.jsonPrimitive?.contentOrNull
                    val retrySec = obj["retry_sec"]?.jsonPrimitive?.intOrNull
                    error(translate2faError(errCode, retrySec))
                }
                val accessToken = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val refreshToken = obj["refresh_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if (accessToken.isBlank() || refreshToken.isBlank()) {
                    error("Nem érkezett érvényes munkamenet.")
                }
                val session = AdminSessionState(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    email = challenge.email
                )
                cacheStore.saveAdminSession(session)
                session
            }
        }

    suspend fun resendAdmin2fa(challengeId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("action", "resend")
                put("challenge_id", challengeId)
            }
            val resp = rawRequest(
                method = "POST",
                url = "$baseUrl/functions/v1/auth-2fa",
                jsonBody = payload.toString(),
                bearer = anonKey
            )
            val obj = json.decodeFromString<JsonObject>(resp.body)
            if (obj["ok"]?.jsonPrimitive?.booleanOrNull != true) {
                val errCode = obj["error"]?.jsonPrimitive?.contentOrNull
                val retrySec = obj["retry_sec"]?.jsonPrimitive?.intOrNull
                error(translate2faError(errCode, retrySec))
            }
            obj["masked_email"]?.jsonPrimitive?.contentOrNull ?: "***"
        }
    }

    suspend fun logoutAdmin() {
        cacheStore.clearAdminSession()
    }

    private suspend fun refreshAccessToken(): Boolean = withContext(Dispatchers.IO) {
        val current = cacheStore.readAdminSession()
        if (current.refreshToken.isBlank()) return@withContext false
        runCatching {
            val payload = buildJsonObject {
                put("refresh_token", current.refreshToken)
            }
            val resp = rawRequest(
                method = "POST",
                url = "$baseUrl/auth/v1/token?grant_type=refresh_token",
                jsonBody = payload.toString(),
                bearer = anonKey
            )
            if (resp.code !in 200..299) {
                cacheStore.clearAdminSession()
                return@withContext false
            }
            val obj = json.decodeFromString<JsonObject>(resp.body)
            val newAccess = obj["access_token"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val newRefresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull ?: current.refreshToken
            if (newAccess.isBlank()) return@withContext false
            cacheStore.saveAdminSession(
                current.copy(accessToken = newAccess, refreshToken = newRefresh)
            )
            true
        }.getOrDefault(false)
    }

    private data class RawResp(val code: Int, val body: String, val headers: okhttp3.Headers)

    private fun rawRequest(
        method: String,
        url: String,
        jsonBody: String? = null,
        bearer: String,
        prefer: String? = null
    ): RawResp {
        val builder = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $bearer")
            .addHeader("Content-Type", "application/json")
        if (!prefer.isNullOrBlank()) {
            builder.addHeader("Prefer", prefer)
        }
        val body = jsonBody?.toRequestBody(mediaJson)
        when (method.uppercase()) {
            "GET" -> builder.get()
            "HEAD" -> builder.head()
            "POST" -> builder.post(body ?: "{}".toRequestBody(mediaJson))
            "PATCH" -> builder.patch(body ?: "{}".toRequestBody(mediaJson))
            "DELETE" -> if (body != null) builder.delete(body) else builder.delete()
        }
        client.newCall(builder.build()).execute().use { resp ->
            return RawResp(resp.code, resp.body?.string().orEmpty(), resp.headers)
        }
    }

    private suspend fun authedRequest(
        method: String,
        path: String,
        jsonBody: String? = null,
        prefer: String? = null
    ): RawResp = withContext(Dispatchers.IO) {
        val session = cacheStore.readAdminSession()
        if (!session.isAuthenticated) {
            return@withContext RawResp(401, """{"message":"Nincs bejelentkezett admin munkamenet."}""", okhttp3.Headers.headersOf())
        }
        val first = rawRequest(method, "$baseUrl$path", jsonBody, session.accessToken, prefer)
        if (first.code == 401 && refreshAccessToken()) {
            val fresh = cacheStore.readAdminSession()
            return@withContext rawRequest(method, "$baseUrl$path", jsonBody, fresh.accessToken, prefer)
        }
        first
    }

    private fun extractError(resp: RawResp): String {
        return runCatching {
            val obj = json.decodeFromString<JsonObject>(resp.body)
            obj["message"]?.jsonPrimitive?.contentOrNull
                ?: obj["error"]?.jsonPrimitive?.contentOrNull
                ?: obj["msg"]?.jsonPrimitive?.contentOrNull
                ?: "Hiba (${resp.code})"
        }.getOrDefault("Hiba (${resp.code})")
    }

    // --- Dashboard Loader ---

    suspend fun loadDashboard(): Result<AdminDashboardData> = withContext(Dispatchers.IO) {
        runCatching {
            val slug = URLEncoder.encode(BuildConfig.SCHOOL_SLUG, "UTF-8")
            val selectCols = URLEncoder.encode(
                "id,name,settings(*),schedules(*,lessons(*)),closed_days(*),countdowns(*),announcements(*),schedule_dates(*),changes(*),menus(*)",
                "UTF-8"
            )
            val schoolResp = authedRequest("GET", "/rest/v1/schools?slug=eq.$slug&select=$selectCols&limit=1")
            if (schoolResp.code == 401) error("A munkamenet lejárt — lépj be újra!")
            if (schoolResp.code !in 200..299) error(extractError(schoolResp))
            val schools = json.decodeFromString<List<AdminFullSchoolDto>>(schoolResp.body)
            val school = schools.firstOrNull() ?: error("Az iskola adatai nem találhatók.")

            // Permissions
            val memResp = authedRequest("GET", "/rest/v1/school_members?school_id=eq.${school.id}&select=school_id,perms&limit=1")
            val perms: List<String>? = if (memResp.code in 200..299) {
                runCatching {
                    json.decodeFromString<List<AdminSchoolMemberDto>>(memResp.body).firstOrNull()?.perms
                }.getOrNull()
            } else null

            val settingsObj: JsonObject = when (val el = school.settings) {
                is JsonObject -> el
                is JsonArray -> (el.firstOrNull() as? JsonObject) ?: JsonObject(emptyMap())
                else -> JsonObject(emptyMap())
            }

            // Announcements & system configs
            val normalAnns = school.announcements.filter { !isSystemAnnouncement(it.text) }
            val bannedWords = parseSystemJsonList(school.announcements, "__BANNED_WORDS__:")
            val radioTracks = parseRadioTracks(school.announcements)
            val maintCfg = parseMaintConfig(school.announcements)
            val appCfg = parseAppConfig(school.announcements)
            val djNowTitle = parseDjNowTitle(school.announcements)

            // Jukebox songs
            val jbResp = authedRequest(
                "GET",
                "/rest/v1/jukebox_songs?school_id=eq.${school.id}&order=created_at.desc&limit=100"
            )
            val jbRows = if (jbResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminJukeboxRowDto>>(jbResp.body) }.getOrDefault(emptyList())
            } else emptyList()
            val activeSongs = jbRows.filter { it.deleted != true && it.kind != "video" }
            val pendingWishes = activeSongs.filter { it.approved == false }
            val approvedWishes = activeSongs.filter { it.approved != false }

            // Polls + counts
            val pollsResp = authedRequest(
                "GET",
                "/rest/v1/polls?school_id=eq.${school.id}&order=created_at.desc&limit=10"
            )
            val polls = if (pollsResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminPollDto>>(pollsResp.body) }.getOrDefault(emptyList())
            } else emptyList()
            val pollCounts = mutableMapOf<String, List<Int>>()
            for (p in polls) {
                val cntResp = authedRequest(
                    "POST",
                    "/rest/v1/rpc/poll_counts",
                    buildJsonObject { put("p_poll", p.id) }.toString()
                )
                if (cntResp.code in 200..299) {
                    runCatching {
                        pollCounts[p.id] = json.decodeFromString<List<Int>>(cntResp.body)
                    }
                }
            }

            // PIN reset requests
            val pinReqResp = authedRequest(
                "POST",
                "/rest/v1/rpc/admin_list_pin_reset_requests",
                buildJsonObject { put("p_school", school.id) }.toString()
            )
            val pinReqs = if (pinReqResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminPinResetRequestDto>>(pinReqResp.body) }.getOrDefault(emptyList())
            } else emptyList()

            // Profiles
            val profResp = authedRequest(
                "GET",
                "/rest/v1/player_profiles?school_id=eq.${school.id}&select=player_id,player_name,has_pin,roles,vip_tier,twofa_email,updated_at&order=updated_at.desc&limit=250"
            )
            val profiles = if (profResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminProfileRowDto>>(profResp.body) }.getOrDefault(emptyList())
            } else emptyList()

            // Audit log
            val logResp = authedRequest(
                "GET",
                "/rest/v1/audit_log?school_id=eq.${school.id}&order=created_at.desc&limit=50"
            )
            val logs = if (logResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminAuditLogRowDto>>(logResp.body) }.getOrDefault(emptyList())
            } else emptyList()

            // Visit stats (last 14 days)
            val since = LocalDate.now().minusDays(13).toString()
            val visitResp = authedRequest(
                "GET",
                "/rest/v1/visit_stats?school_id=eq.${school.id}&day=gte.$since&order=day.desc&limit=200"
            )
            val visits = if (visitResp.code in 200..299) {
                runCatching { json.decodeFromString<List<AdminVisitStatDto>>(visitResp.body) }.getOrDefault(emptyList())
            } else emptyList()

            // Push subscribers count
            val pushResp = authedRequest(
                "GET",
                "/rest/v1/push_subscriptions?school_id=eq.${school.id}&select=id&limit=1",
                prefer = "count=exact"
            )
            val pushCount = pushResp.headers["Content-Range"]
                ?.substringAfter('/')
                ?.toIntOrNull()

            AdminDashboardData(
                schoolId = school.id,
                schoolName = school.name,
                perms = perms,
                isFullAdmin = perms == null,
                settingsJson = settingsObj,
                schedules = school.schedules.sortedByDescending { it.isDefault },
                closedDays = school.closedDays.sortedBy { it.day },
                countdowns = school.countdowns.sortedBy { it.targetDate },
                normalAnnouncements = normalAnns,
                rawAnnouncements = school.announcements,
                scheduleDates = school.scheduleDates.sortedBy { it.day },
                changes = school.changes.sortedByDescending { it.day },
                menus = school.menus.sortedByDescending { it.day },
                pendingWishes = pendingWishes,
                approvedWishes = approvedWishes,
                polls = polls,
                pollCounts = pollCounts,
                pinResetRequests = pinReqs,
                profiles = profiles,
                auditLogs = logs,
                visitStats = visits,
                pushSubCount = pushCount,
                bannedWords = bannedWords,
                radioTracks = radioTracks,
                maintConfig = maintCfg,
                appConfig = appCfg,
                djNowTitle = djNowTitle
            )
        }
    }

    // --- System Announcement Helpers ---

    private suspend fun upsertSystemAnnouncement(schoolId: String, prefix: String, jsonPayload: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val encodedPrefix = URLEncoder.encode("$prefix*", "UTF-8")
                authedRequest("DELETE", "/rest/v1/announcements?school_id=eq.$schoolId&text=like.$encodedPrefix")
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("text", "$prefix$jsonPayload")
                    put("active_until", null as String?)
                }
                val resp = authedRequest("POST", "/rest/v1/announcements", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    private fun parseSystemJsonList(rows: List<AnnouncementRowDto>, prefix: String): List<String> {
        val raw = rows.firstOrNull { it.text.trim().startsWith(prefix) }?.text?.trim()?.removePrefix(prefix)
            ?: return emptyList()
        return runCatching {
            val el = json.parseToJsonElement(raw)
            when (el) {
                is JsonArray -> el.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }.filter { it.isNotEmpty() }
                is JsonObject -> (el["words"] as? JsonArray)
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }
                    ?.filter { it.isNotEmpty() } ?: emptyList()
                else -> emptyList()
            }
        }.getOrDefault(emptyList())
    }

    private fun parseRadioTracks(rows: List<AnnouncementRowDto>): List<AdminRadioTrackDto> {
        val raw = rows.firstOrNull { it.text.trim().startsWith("__RADIO__:") }?.text?.trim()?.removePrefix("__RADIO__:")
            ?: return emptyList()
        return runCatching { json.decodeFromString<List<AdminRadioTrackDto>>(raw) }.getOrDefault(emptyList())
    }

    private fun parseMaintConfig(rows: List<AnnouncementRowDto>): AdminMaintConfigDto {
        val raw = rows.firstOrNull { it.text.trim().startsWith("__MAINT__:") }?.text?.trim()?.removePrefix("__MAINT__:")
            ?: return AdminMaintConfigDto()
        return runCatching { json.decodeFromString<AdminMaintConfigDto>(raw) }.getOrDefault(AdminMaintConfigDto())
    }

    private fun parseAppConfig(rows: List<AnnouncementRowDto>): AdminAppConfigDto {
        val raw = rows.firstOrNull { it.text.trim().startsWith("__APP_CONFIG__:") }?.text?.trim()?.removePrefix("__APP_CONFIG__:")
            ?: return AdminAppConfigDto()
        return runCatching { json.decodeFromString<AdminAppConfigDto>(raw) }.getOrDefault(AdminAppConfigDto())
    }

    private fun parseDjNowTitle(rows: List<AnnouncementRowDto>): String? {
        val raw = rows.firstOrNull { it.text.trim().startsWith("__DJ_NOW__:") }?.text?.trim()?.removePrefix("__DJ_NOW__:")
            ?: return null
        return runCatching {
            val obj = json.decodeFromString<JsonObject>(raw)
            obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    // --- Daily Mutations ---

    suspend fun addChange(schoolId: String, day: String, kind: String, lessonLabel: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("day", day.ifBlank { currentTodayIso() })
                    put("kind", kind)
                    put("lesson_label", lessonLabel.trim())
                    put("text", text.trim())
                }
                val resp = authedRequest("POST", "/rest/v1/changes", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteChange(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/changes?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun upsertMenu(schoolId: String, day: String, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("school_id", schoolId)
                put("day", day.ifBlank { currentTodayIso() })
                put("text", text.trim())
            }
            val resp = authedRequest(
                "POST",
                "/rest/v1/menus?on_conflict=school_id,day",
                body.toString(),
                prefer = "resolution=merge-duplicates"
            )
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun deleteMenu(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/menus?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun addAnnouncement(schoolId: String, text: String, until: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("text", text.trim())
                    put("active_until", until?.trim()?.takeIf { it.isNotEmpty() })
                }
                val resp = authedRequest("POST", "/rest/v1/announcements", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteAnnouncement(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/announcements?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun updateSettings(schoolId: String, patch: JsonObject): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("PATCH", "/rest/v1/settings?school_id=eq.$schoolId", patch.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun sendPush(schoolId: String, title: String, bodyText: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    put("school_id", schoolId)
                    put("title", title.trim())
                    put("body", bodyText.trim())
                }
                val resp = authedRequest("POST", "/functions/v1/send-push", payload.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun createPoll(schoolId: String, question: String, options: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                authedRequest(
                    "PATCH",
                    "/rest/v1/polls?school_id=eq.$schoolId&active=eq.true",
                    """{"active":false}"""
                )
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("question", question.trim())
                    put("options", buildJsonArray { options.forEach { add(JsonPrimitive(it.trim())) } })
                    put("active", true)
                }
                val resp = authedRequest("POST", "/rest/v1/polls", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun setPollActive(schoolId: String, pollId: String, active: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (active) {
                    authedRequest(
                        "PATCH",
                        "/rest/v1/polls?school_id=eq.$schoolId&active=eq.true",
                        """{"active":false}"""
                    )
                }
                val resp = authedRequest("PATCH", "/rest/v1/polls?id=eq.$pollId", """{"active":$active}""")
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deletePoll(pollId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/polls?id=eq.$pollId")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    // --- Schedules & Calendar ---

    suspend fun createSchedule(schoolId: String, name: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("school_id", schoolId)
                put("name", name.trim().ifBlank { "Új csengetési rend" })
            }
            val resp = authedRequest("POST", "/rest/v1/schedules", body.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun setDefaultSchedule(schoolId: String, scheduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            authedRequest("PATCH", "/rest/v1/schedules?school_id=eq.$schoolId", """{"is_default":false}""")
            val resp = authedRequest("PATCH", "/rest/v1/schedules?id=eq.$scheduleId", """{"is_default":true}""")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun deleteSchedule(scheduleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/schedules?id=eq.$scheduleId")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun addLesson(scheduleId: String, label: String, startTime: String, endTime: String, position: Int): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("schedule_id", scheduleId)
                    put("label", label.trim())
                    put("start_time", startTime.trim())
                    put("end_time", endTime.trim())
                    put("position", position)
                }
                val resp = authedRequest("POST", "/rest/v1/lessons", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun updateLesson(lessonId: String, label: String, startTime: String, endTime: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("label", label.trim())
                    put("start_time", startTime.trim())
                    put("end_time", endTime.trim())
                }
                val resp = authedRequest("PATCH", "/rest/v1/lessons?id=eq.$lessonId", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteLesson(lessonId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/lessons?id=eq.$lessonId")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun upsertScheduleDate(schoolId: String, day: String, scheduleId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("day", day.trim())
                    put("schedule_id", scheduleId)
                }
                val resp = authedRequest(
                    "POST",
                    "/rest/v1/schedule_dates?on_conflict=school_id,day",
                    body.toString(),
                    prefer = "resolution=merge-duplicates"
                )
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteScheduleDate(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/schedule_dates?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun upsertClosedDay(schoolId: String, day: String, reason: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("day", day.trim())
                    put("reason", reason.trim())
                }
                val resp = authedRequest(
                    "POST",
                    "/rest/v1/closed_days?on_conflict=school_id,day",
                    body.toString(),
                    prefer = "resolution=merge-duplicates"
                )
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteClosedDay(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/closed_days?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun addCountdown(schoolId: String, title: String, kind: String, date: String, time: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("school_id", schoolId)
                    put("title", title.trim())
                    put("kind", kind.ifBlank { "other" })
                    put("target_date", date.trim())
                    put("target_time", time.trim().ifBlank { "00:00" })
                }
                val resp = authedRequest("POST", "/rest/v1/countdowns", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deleteCountdown(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val resp = authedRequest("DELETE", "/rest/v1/countdowns?id=eq.$id")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    // --- Music & Radio ---

    suspend fun approveSong(schoolId: String, songId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val nowIso = Instant.now().toString()
            val body = buildJsonObject {
                put("approved", true)
                put("approved_at", nowIso)
            }
            val resp = authedRequest(
                "PATCH",
                "/rest/v1/jukebox_songs?school_id=eq.$schoolId&song_id=eq.$songId",
                body.toString()
            )
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun deleteSong(schoolId: String, songId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("deleted", true)
                put("approved", false)
            }
            val resp = authedRequest(
                "PATCH",
                "/rest/v1/jukebox_songs?school_id=eq.$schoolId&song_id=eq.$songId",
                body.toString()
            )
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun playSongNow(schoolId: String, title: String, ytId: String, by: String): Result<Unit> {
        val payload = buildJsonObject {
            put("day", currentTodayIso())
            put("title", title)
            put("ytId", ytId)
            put("by", by)
            put("at", System.currentTimeMillis())
            put("dur", 240)
        }
        return upsertSystemAnnouncement(schoolId, "__DJ_NOW__:", payload.toString())
    }

    suspend fun clearDjNow(schoolId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedPrefix = URLEncoder.encode("__DJ_NOW__:*", "UTF-8")
            val resp = authedRequest("DELETE", "/rest/v1/announcements?school_id=eq.$schoolId&text=like.$encodedPrefix")
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun saveCustomRadioTracks(schoolId: String, tracks: List<AdminRadioTrackDto>): Result<Unit> {
        return upsertSystemAnnouncement(schoolId, "__RADIO__:", json.encodeToString(tracks))
    }

    // --- Users & Moderation ---

    suspend fun resetPlayerPin(schoolId: String, playerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("p_school", schoolId)
                put("p_player", playerId)
            }
            val resp = authedRequest("POST", "/rest/v1/rpc/admin_reset_player_pin", body.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun dismissPinReset(schoolId: String, requestId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("p_school", schoolId)
                put("p_request_id", requestId)
            }
            val resp = authedRequest("POST", "/rest/v1/rpc/admin_dismiss_pin_reset", body.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun setPlayerRoles(schoolId: String, playerId: String, roles: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("p_school", schoolId)
                    put("p_player", playerId)
                    put("p_roles", buildJsonArray { roles.forEach { add(JsonPrimitive(it)) } })
                }
                val resp = authedRequest("POST", "/rest/v1/rpc/admin_set_player_roles", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun setPlayerVip(schoolId: String, playerId: String, tier: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("p_school", schoolId)
                    put("p_player", playerId)
                    put("p_tier", tier)
                }
                val resp = authedRequest("POST", "/rest/v1/rpc/admin_set_player_vip", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun setProfile2faEmail(schoolId: String, playerId: String, email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = buildJsonObject {
                    put("p_school", schoolId)
                    put("p_player", playerId)
                    put("p_email", email.trim().ifBlank { null })
                }
                val resp = authedRequest("POST", "/rest/v1/rpc/admin_set_profile_2fa_email", body.toString())
                if (resp.code !in 200..299) error(extractError(resp))
            }
        }

    suspend fun deletePlayerProfile(schoolId: String, playerId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject {
                put("p_school", schoolId)
                put("p_player", playerId)
            }
            val resp = authedRequest("POST", "/rest/v1/rpc/admin_delete_player_profile", body.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun saveBannedWords(schoolId: String, words: List<String>): Result<Unit> {
        val clean = words.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return upsertSystemAnnouncement(schoolId, "__BANNED_WORDS__:", json.encodeToString(clean))
    }

    // --- Settings & System ---

    suspend fun updateSchoolName(schoolId: String, name: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val body = buildJsonObject { put("name", name.trim()) }
            val resp = authedRequest("PATCH", "/rest/v1/schools?id=eq.$schoolId", body.toString())
            if (resp.code !in 200..299) error(extractError(resp))
        }
    }

    suspend fun saveMaintConfig(schoolId: String, cfg: AdminMaintConfigDto): Result<Unit> {
        return upsertSystemAnnouncement(schoolId, "__MAINT__:", json.encodeToString(cfg))
    }

    suspend fun saveAppConfig(schoolId: String, cfg: AdminAppConfigDto): Result<Unit> {
        return upsertSystemAnnouncement(schoolId, "__APP_CONFIG__:", json.encodeToString(cfg))
    }

    private fun translate2faError(code: String?, retrySec: Int?): String = when (code) {
        "invalid_credentials" -> "Hibás admin e-mail cím vagy jelszó."
        "not_admin" -> "Ehhez az e-mail címhez nem tartozik admin jogosultság."
        "wrong_code" -> "Hibás 6 jegyű ellenőrző kód."
        "expired" -> "A 2FA kód lejárt (10 perc). Kérj újat!"
        "locked" -> "Túl sok hibás próbálkozás! Próbáld újra kb. ${((retrySec ?: 300) + 59) / 60} perc múlva."
        "cooldown" -> "Nemrég küldtünk kódot — várj még ${retrySec ?: 20} mp-et!"
        else -> "Hiba történt az admin belépés során."
    }
}
