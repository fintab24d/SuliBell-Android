package com.sulibell.app.data

import com.sulibell.app.BuildConfig
import com.sulibell.app.domain.JukeboxValidator
import com.sulibell.app.domain.RadioCatalog
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.call.body
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit

sealed interface AuthOutcome {
    data class Success(val session: UserSessionState) : AuthOutcome
    data class TwoFaRequired(
        val challengeId: String,
        val maskedEmail: String,
        val playerName: String,
        val needsPinUpgrade: Boolean
    ) : AuthOutcome
    data class Error(val message: String, val code: String = "") : AuthOutcome
}

class SuliBellRepository(
    private val cacheStore: SuliBellCacheStore
) {
    private val supabase by lazy { SupabaseProvider.client }
    private val json = SupabaseProvider.json
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()
    }

    val schoolBundleFlow = cacheStore.schoolBundleFlow
    val userSessionFlow = cacheStore.userSessionFlow
    val appPreferencesFlow = cacheStore.appPreferencesFlow
    val communityDataFlow = cacheStore.communityDataFlow
    val interactiveDataFlow = cacheStore.interactiveDataFlow

    suspend fun syncSchoolData(): Result<CachedSchoolBundle> = withContext(Dispatchers.IO) {
        runCatching {
            coroutineScope {
            val schoolDeferred = async {
                supabase.postgrest["schools"]
                    .select(
                        Columns.raw(
                            "id, name, settings(*), schedules(*, lessons(*)), closed_days(day, reason), countdowns(*), announcements(*), schedule_dates(*), changes(*), menus(*)"
                        )
                    ) {
                        filter {
                            eq("slug", BuildConfig.SCHOOL_SLUG)
                        }
                        limit(1)
                    }
                    .decodeList<SchoolRowDto>()
                    .firstOrNull()
                    ?: error("Az iskola adatai nem találhatók.")
            }

            val discordDeferred = async {
                withTimeoutOrNull(3500L) {
                    runCatching {
                        val resp = supabase.functions.invoke("discord-bridge") {
                            contentType(ContentType.Application.Json)
                            setBody(mapOf("action" to "sync"))
                        }
                        val parsed = json.decodeFromString<DiscordBridgeSyncResponse>(resp.bodyAsText())
                        if (parsed.ok) parsed else DiscordBridgeSyncResponse()
                    }.getOrDefault(DiscordBridgeSyncResponse())
                } ?: DiscordBridgeSyncResponse()
            }

            val schoolRow = schoolDeferred.await()
            val discordSync = discordDeferred.await()

            val bundle = CachedSchoolBundle(
                schoolId = schoolRow.id,
                schoolName = schoolRow.name.ifBlank { "SuliBell" },
                settings = decodeSchoolSettings(schoolRow.settings, json),
                schedules = schoolRow.schedules,
                closedDays = schoolRow.closedDays,
                countdowns = schoolRow.countdowns,
                siteAnnouncements = schoolRow.announcements,
                discordAnnouncements = discordSync.announcements,
                discordSongs = discordSync.songs,
                scheduleDates = schoolRow.scheduleDates,
                changes = schoolRow.changes,
                menus = schoolRow.menus,
                lastSyncedAtMillis = System.currentTimeMillis(),
                isFromCacheOnly = false
            )
            cacheStore.saveSchoolBundle(bundle)
            bundle
        }
    }
    }

    suspend fun syncCommunityData(schoolId: String, todayIso: String): Result<CachedCommunityData> = withContext(Dispatchers.IO) {
        if (schoolId.isBlank()) return@withContext Result.failure(IllegalStateException("Nincs schoolId"))
        runCatching {
            coroutineScope {
                val leaderboardDef = async {
                    runCatching {
                        supabase.postgrest
                            .rpc("get_arena_leaderboard", json.encodeToJsonElement(ArenaLeaderboardRpcRequest(schoolId, todayIso)).jsonObject)
                            .decodeList<ArenaLeaderRowDto>()
                    }.getOrElse {
                        runCatching {
                            supabase.postgrest["arena_scores"]
                                .select(Columns.raw("player_id, player_name, mode, score, created_at")) {
                                    filter {
                                        eq("school_id", schoolId)
                                        eq("day", todayIso)
                                    }
                                    order("score", Order.DESCENDING)
                                    limit(50)
                                }
                                .decodeList<ArenaLeaderRowDto>()
                        }.getOrDefault(emptyList())
                    }
                }

                val championsDef = async {
                    runCatching {
                        supabase.postgrest
                            .rpc("get_arena_champions", json.encodeToJsonElement(ArenaLeaderboardRpcRequest(schoolId, todayIso)).jsonObject)
                            .decodeList<ChampionRpcRowDto>()
                    }.getOrDefault(emptyList())
                }

                val directoryDef = async {
                    runCatching {
                        supabase.postgrest["player_profiles"]
                            .select(Columns.raw("player_id, player_name, has_pin, roles, vip_tier")) {
                                filter {
                                    eq("school_id", schoolId)
                                }
                                limit(300)
                            }
                            .decodeList<PlayerProfileDirectoryRow>()
                    }.getOrDefault(emptyList())
                }

                val supportersDef = async {
                    runCatching {
                        supabase.postgrest["supporters"]
                            .select(Columns.raw("id, name, class_name, message, is_top_tier, created_at")) {
                                filter {
                                    eq("is_approved", true)
                                }
                                order("is_top_tier", Order.DESCENDING)
                                order("created_at", Order.DESCENDING)
                            }
                            .decodeList<SupporterDto>()
                    }.getOrDefault(emptyList())
                }

                val community = CachedCommunityData(
                    leaderboard = leaderboardDef.await(),
                    champions = championsDef.await(),
                    directory = directoryDef.await(),
                    supporters = supportersDef.await(),
                    updatedAtMillis = System.currentTimeMillis()
                )
                cacheStore.saveCommunityData(community)
                community
            }
        }
    }

    suspend fun loginWithPin(schoolId: String, rawName: String, rawPin: String): AuthOutcome {
        val cleanName = rawName.trim()
        val cleanPin = rawPin.filter { it.isDigit() }.take(6)
        if (cleanName.length < 2) return AuthOutcome.Error("Add meg a neved és osztályod!")
        if (cleanPin.length != 4 && cleanPin.length != 6) {
            return AuthOutcome.Error("Írd be a 4 vagy 6 számjegyű PIN-kódodat!")
        }
        if (schoolId.isBlank()) return AuthOutcome.Error("Előbb töltsd be az iskola adatait (nincs kapcsolat).")

        return runCatching {
            val payload = supabase.postgrest
                .rpc("login_player_profile", json.encodeToJsonElement(LoginRpcRequest(schoolId, cleanName, cleanPin)).jsonObject)
                .decodeAs<ProfileRpcResponse>()

            if (payload.ok == false) {
                when (payload.error) {
                    "twofa_required" -> {
                        val targetName = payload.name ?: cleanName
                        return startProfile2fa(
                            action = "profile_login_start",
                            schoolId = schoolId,
                            name = targetName,
                            pin = cleanPin
                        )
                    }
                    "not_found" -> return AuthOutcome.Error("Nincs ilyen névvel mentett profil.", "not_found")
                    "no_pin" -> return AuthOutcome.Error("Ehhez a profilhoz nullázták a PIN-t. Válaszd az Új profil fület!", "no_pin")
                    "locked" -> {
                        val mins = ((payload.retrySec ?: 300) + 59) / 60
                        return AuthOutcome.Error("Túl sok hibás próbálkozás! Próbáld újra kb. $mins perc múlva.", "locked")
                    }
                    "wrong_pin" -> {
                        val left = payload.attemptsLeft ?: 1
                        return AuthOutcome.Error("Hibás PIN-kód! Még $left próbálkozásod maradt.", "wrong_pin")
                    }
                    else -> return AuthOutcome.Error("Sikertelen belépés. Próbáld újra!")
                }
            }

            val current = cacheStore.userSessionFlow.first()
            val updated = mergeSessionFromRpc(current, payload, fallbackName = cleanName)
            cacheStore.saveUserSession(updated)
            syncRemoteAdventDays(payload.accountData?.advent)
            AuthOutcome.Success(updated)
        }.getOrElse {
            AuthOutcome.Error("Hálózati hiba történt belépés közben.")
        }
    }

    suspend fun saveOrRegisterProfile(schoolId: String, rawName: String, rawPin: String): AuthOutcome {
        val cleanName = rawName.trim()
        val cleanPin = rawPin.filter { it.isDigit() }.take(6)
        if (cleanName.length < 2) return AuthOutcome.Error("Érvénytelen név (min. 2 karakter).")
        if (cleanPin.length != 4 && cleanPin.length != 6) {
            return AuthOutcome.Error("Adj meg egy 4 (vagy stábtagként 6) számjegyű PIN-kódot!")
        }
        if (schoolId.isBlank()) return AuthOutcome.Error("Élő szerverkapcsolat szükséges a profil mentéséhez.")

        val current = cacheStore.userSessionFlow.first()
        return runCatching {
            val payload = supabase.postgrest
                .rpc(
                    "save_player_profile",
                    json.encodeToJsonElement(
                        SaveProfileRpcRequest(
                            pSchool = schoolId,
                            pPlayer = current.playerId,
                            pName = cleanName,
                            pPin = cleanPin,
                            pNameKey = normalizePlayerNameKey(cleanName),
                            pToken = current.sessionToken.ifBlank { null }
                        )
                    ).jsonObject
                )
                .decodeAs<ProfileRpcResponse>()

            if (payload.ok == false) {
                when (payload.error) {
                    "pin_required" -> {
                        val existing = payload.existingName ?: cleanName
                        return AuthOutcome.Error("A(z) $existing név már foglalt! Lépj be a PIN belépés fülön.", "pin_required")
                    }
                    "twofa_adopt_required" -> {
                        val existing = payload.existingName ?: cleanName
                        if (cleanPin.length != 6) {
                            return AuthOutcome.Error("Védett stáb/tesztelő profil! Adj meg egy 6 számjegyű PIN-t a 2FA belépéshez.")
                        }
                        return startProfile2fa(
                            action = "profile_adopt_start",
                            schoolId = schoolId,
                            name = existing,
                            pin = cleanPin
                        )
                    }
                    "pin_must_be_6" -> return AuthOutcome.Error("Admin, Moderátor, Tesztelő és Tulajdonos ranghoz 6 számjegyű PIN kötelező!")
                    "session_required" -> return AuthOutcome.Error("Jelentkezz be újra PIN-nel!")
                    "pin_invalid" -> return AuthOutcome.Error("Adj meg érvényes 4 számjegyű PIN-kódot!")
                    else -> return AuthOutcome.Error("Nem sikerült menteni a profilt.")
                }
            }

            val updated = mergeSessionFromRpc(current, payload, fallbackName = cleanName)
            cacheStore.saveUserSession(updated)
            syncRemoteAdventDays(payload.accountData?.advent)
            AuthOutcome.Success(updated)
        }.getOrElse {
            AuthOutcome.Error("Hálózati hiba történt mentés közben.")
        }
    }

    private suspend fun startProfile2fa(
        action: String,
        schoolId: String,
        name: String,
        pin: String
    ): AuthOutcome {
        return runCatching {
            val resp = supabase.functions.invoke("auth-2fa") {
                contentType(ContentType.Application.Json)
                setBody(TwoFaRequest(action = action, schoolId = schoolId, name = name, pin = pin))
            }
            val data = resp.body<TwoFaResponse>()
            if (!data.ok) {
                AuthOutcome.Error(translate2faError(data.error, data.attemptsLeft, data.retrySec), data.error.orEmpty())
            } else {
                AuthOutcome.TwoFaRequired(
                    challengeId = data.challengeId.orEmpty(),
                    maskedEmail = data.maskedEmail ?: "***",
                    playerName = data.playerName ?: name,
                    needsPinUpgrade = data.needsPinUpgrade == true || action == "profile_adopt_start"
                )
            }
        }.getOrElse {
            AuthOutcome.Error("Nem sikerült elindítani a 2FA ellenőrzést.")
        }
    }

    suspend fun verifyTwoFa(challengeId: String, code: String, newPin: String? = null): AuthOutcome {
        val cleanCode = code.filter { it.isDigit() }.take(6)
        if (cleanCode.length != 6) return AuthOutcome.Error("Írd be az e-mailben kapott 6 jegyű kódot!")
        val cleanNewPin = newPin?.filter { it.isDigit() }?.takeIf { it.isNotEmpty() }
        if (cleanNewPin != null && cleanNewPin.length != 6) {
            return AuthOutcome.Error("Az új PIN-kódnak pontosan 6 számjegyből kell állnia!")
        }

        return runCatching {
            val resp = supabase.functions.invoke("auth-2fa") {
                contentType(ContentType.Application.Json)
                setBody(
                    TwoFaRequest(
                        action = "profile_verify",
                        challengeId = challengeId,
                        code = cleanCode,
                        newPin = cleanNewPin
                    )
                )
            }
            val data = resp.body<TwoFaResponse>()
            if (!data.ok) {
                AuthOutcome.Error(translate2faError(data.error, data.attemptsLeft, data.retrySec), data.error.orEmpty())
            } else {
                val current = cacheStore.userSessionFlow.first()
                val updated = current.copy(
                    playerId = data.playerId?.takeIf { it.isNotBlank() } ?: current.playerId,
                    playerName = data.name?.takeIf { it.isNotBlank() } ?: current.playerName,
                    sessionToken = data.sessionToken?.takeIf { it.isNotBlank() } ?: current.sessionToken,
                    hasPin = true,
                    roles = data.roles ?: current.roles,
                    vipTier = data.vipTier ?: current.vipTier,
                    pinDigits = data.pinDigits ?: current.pinDigits,
                    mySchedule = data.accountData?.mySchedule ?: current.mySchedule
                )
                cacheStore.saveUserSession(updated)
                syncRemoteAdventDays(data.accountData?.advent)
                AuthOutcome.Success(updated)
            }
        }.getOrElse {
            AuthOutcome.Error("Hálózati hiba a 2FA ellenőrzésekor.")
        }
    }

    suspend fun resendTwoFa(challengeId: String): Result<String> {
        return runCatching {
            val resp = supabase.functions.invoke("auth-2fa") {
                contentType(ContentType.Application.Json)
                setBody(TwoFaRequest(action = "resend", challengeId = challengeId))
            }
            val data = resp.body<TwoFaResponse>()
            if (!data.ok) error(translate2faError(data.error, data.attemptsLeft, data.retrySec))
            data.maskedEmail ?: "***"
        }
    }

    suspend fun requestPinReset(schoolId: String, rawName: String, note: String = ""): Result<String> {
        val cleanName = rawName.trim()
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Add meg a neved!"))
        if (schoolId.isBlank()) return Result.failure(IllegalStateException("Nincs szerverkapcsolat."))
        return runCatching {
            val payload = supabase.postgrest
                .rpc("request_pin_reset", json.encodeToJsonElement(PinResetRpcRequest(schoolId, cleanName, note.take(140))).jsonObject)
                .decodeAs<ProfileRpcResponse>()
            if (payload.ok == false) {
                if (payload.error == "already_reset") error("Ennek a profilnak már nullázva van a PIN-je!")
                error("Nem található ilyen nevű mentett profil.")
            }
            if (payload.alreadyPending == true) {
                "Már van függőben lévő PIN-visszaállítási kérelmed."
            } else {
                "Jelzés elküldve az adminisztrátornak!"
            }
        }
    }

    suspend fun redeemVipCode(schoolId: String, rawCode: String): Result<String> {
        val code = rawCode.trim()
        if (code.isBlank()) return Result.failure(IllegalArgumentException("Add meg a VIP kódot!"))
        val session = cacheStore.userSessionFlow.first()
        if (!session.isLoggedIn || schoolId.isBlank()) {
            return Result.failure(IllegalStateException("Előbb lépj be a profilodba!"))
        }
        return runCatching {
            val resp = supabase.postgrest
                .rpc("redeem_vip_code_for_profile", json.encodeToJsonElement(RedeemVipRpcRequest(schoolId, session.playerId, session.sessionToken, code)).jsonObject)
                .decodeAs<RedeemVipResponse>()
            if (!resp.valid) {
                when (resp.reason) {
                    "limit_reached" -> error("Ezt a VIP kódot már beváltotta valaki más.")
                    "auth_required" -> error("Jelentkezz be újra a profilodba!")
                    else -> error("Érvénytelen VIP kód.")
                }
            }
            val tier = if (resp.tier == "top") "top" else "standard"
            cacheStore.saveUserSession(session.copy(vipTier = tier))
            if (tier == "top") "Top VIP rang aktiválva!" else "VIP rang aktiválva!"
        }
    }

    suspend fun refreshAccountState(schoolId: String) = withContext(Dispatchers.IO) {
        val session = cacheStore.userSessionFlow.first()
        if (!session.isLoggedIn || schoolId.isBlank()) return@withContext
        runCatching {
            val payload = supabase.postgrest
                .rpc("get_player_account_state", json.encodeToJsonElement(AccountStateRpcRequest(schoolId, session.playerId, session.sessionToken)).jsonObject)
                .decodeAs<ProfileRpcResponse>()
            if (payload.ok == false) {
                if (payload.error == "session_invalid" || payload.error == "not_found") {
                    cacheStore.saveUserSession(UserSessionState(playerId = session.playerId))
                }
                return@withContext
            }
            val updated = mergeSessionFromRpc(session, payload, fallbackName = session.playerName)
            cacheStore.saveUserSession(updated)
            syncRemoteAdventDays(payload.accountData?.advent)
        }
        Unit
    }

    private suspend fun syncRemoteAdventDays(advent: SyncedAdventDto?) {
        if (advent == null) return
        val remoteDays = advent.openedDays.filter { it in 1..26 }
        val prefs = cacheStore.appPreferencesFlow.first()
        val merged = (prefs.adventOpenedDays + remoteDays).distinct().sorted()
        val nextPrefs = prefs.copy(
            adventOpenedDays = merged,
            snowEffectEnabled = advent.snowEnabled,
            santaFrameEnabled = advent.santaFrameEnabled
        )
        if (nextPrefs != prefs) {
            cacheStore.saveAppPreferences(nextPrefs)
        }
    }

    suspend fun syncSeasonalPrefsToAccount(schoolId: String, prefs: AppPreferencesState) {
        val session = cacheStore.userSessionFlow.first()
        if (!session.isLoggedIn || schoolId.isBlank()) return
        runCatching {
            val patchJson = JsonObject(
                mapOf(
                    "advent" to json.encodeToJsonElement(
                        SyncedAdventDto(
                            openedDays = prefs.adventOpenedDays,
                            snowEnabled = prefs.snowEffectEnabled,
                            santaFrameEnabled = prefs.santaFrameEnabled
                        )
                    )
                )
            )
            supabase.postgrest.rpc(
                "save_player_account_data",
                json.encodeToJsonElement(
                    SaveAccountPatchRpcRequest(schoolId, session.playerId, session.sessionToken, patchJson)
                ).jsonObject
            )
        }
    }

    suspend fun syncInteractiveData(
        schoolId: String,
        todayIso: String,
        discordSongs: List<DiscordSongDto> = emptyList()
    ): Result<CachedInteractiveData> = withContext(Dispatchers.IO) {
        if (schoolId.isBlank()) return@withContext Result.failure(IllegalStateException("Nincs schoolId"))
        runCatching {
            coroutineScope {
                val prev = cacheStore.interactiveDataFlow.first()

                val pollAndCountsDef = async {
                    val activePoll = runCatching {
                        supabase.postgrest["polls"]
                            .select(Columns.raw("id, question, options")) {
                                filter {
                                    eq("school_id", schoolId)
                                    eq("active", true)
                                }
                                limit(1)
                            }
                            .decodeList<PollDto>()
                            .firstOrNull()
                    }.getOrNull()

                    val pollCounts = if (activePoll != null) {
                        runCatching {
                            supabase.postgrest
                                .rpc("poll_counts", json.encodeToJsonElement(PollCountsRpcRequest(activePoll.id)).jsonObject)
                                .decodeAs<List<Int>>()
                        }.getOrDefault(prev.pollCounts)
                    } else {
                        emptyList()
                    }
                    activePoll to pollCounts
                }

                val jukeboxRowsDef = async {
                    runCatching {
                        supabase.postgrest
                            .rpc("get_jukebox_state", json.encodeToJsonElement(JukeboxStateRpcRequest(schoolId, todayIso)).jsonObject)
                            .decodeList<JukeboxRowDto>()
                    }.getOrElse {
                        runCatching {
                            supabase.postgrest
                                .rpc("get_jukebox_songs", json.encodeToJsonElement(JukeboxStateRpcRequest(schoolId, todayIso)).jsonObject)
                                .decodeList<JukeboxRowDto>()
                        }.getOrDefault(emptyList())
                    }
                }

                val remoteVibesDef = async {
                    runCatching {
                        supabase.postgrest
                            .rpc("get_vibe_counts", json.encodeToJsonElement(ArenaLeaderboardRpcRequest(schoolId, todayIso)).jsonObject)
                            .decodeList<VibeCountRowDto>()
                    }.getOrDefault(emptyList())
                }

                val (activePoll, pollCounts) = pollAndCountsDef.await()
                val jukeboxRows = jukeboxRowsDef.await()
                val remoteVibes = remoteVibesDef.await()

            val deletedIds = mutableSetOf<String>()
            val dbApproved = mutableListOf<SongWishItem>()
            val dbPending = mutableListOf<SongWishItem>()
            val seenYtIds = mutableSetOf<String>()

            for (row in jukeboxRows) {
                if (row.kind == "video") continue
                if (row.deleted) {
                    deletedIds.add(row.songId)
                    continue
                }
                val cleanTitle = JukeboxValidator.cleanSongTitle(row.title)
                if (cleanTitle.isBlank()) continue
                val yt = row.ytId?.trim()?.takeIf { it.isNotEmpty() }
                if (yt != null) seenYtIds.add(yt)
                val ts = parseIsoMillis(row.approvedAt ?: row.createdAt)
                val item = SongWishItem(
                    id = row.songId,
                    day = todayIso,
                    title = cleanTitle,
                    by = row.requester?.trim().orEmpty(),
                    ytId = yt,
                    votes = row.votes,
                    approved = row.approved,
                    isVip = row.isVip,
                    sortTimestampMs = ts,
                    isFromDiscord = row.songId.startsWith("dc-")
                )
                if (row.approved) dbApproved.add(item) else dbPending.add(item)
            }

            for (dc in discordSongs) {
                if (dc.day.isNotBlank() && dc.day != todayIso) continue
                if (deletedIds.contains(dc.id)) continue
                val yt = dc.ytId?.trim()?.takeIf { it.isNotEmpty() }
                if (yt != null && seenYtIds.contains(yt)) continue
                if (dbApproved.any { it.id == dc.id } || dbPending.any { it.id == dc.id }) continue
                val cleanTitle = JukeboxValidator.cleanSongTitle(dc.title)
                if (cleanTitle.isBlank()) continue
                dbApproved.add(
                    SongWishItem(
                        id = dc.id,
                        day = todayIso,
                        title = cleanTitle,
                        by = dc.by.trim(),
                        ytId = yt,
                        votes = dc.votes,
                        approved = true,
                        isVip = dc.vip,
                        sortTimestampMs = dc.at,
                        isFromDiscord = true
                    )
                )
            }

            val sortedApproved = dbApproved.sortedWith(
                compareByDescending<SongWishItem> { it.isVip }
                    .thenBy { it.sortTimestampMs }
            )
            val sortedPending = dbPending.sortedBy { it.sortTimestampMs }

            val mergedVibes = if (prev.vibeDay == todayIso) prev.vibeCounts.toMutableMap() else mutableMapOf()
            for (row in remoteVibes) {
                if (row.vibe.isNotBlank()) {
                    mergedVibes[row.vibe] = maxOf(mergedVibes[row.vibe] ?: 0, row.cnt)
                }
            }

            val updated = prev.copy(
                activePoll = activePoll,
                pollCounts = pollCounts,
                approvedSongs = sortedApproved,
                pendingSongs = sortedPending,
                submittedBreaksToday = if (prev.submittedBreaksDay == todayIso) prev.submittedBreaksToday else emptyMap(),
                submittedBreaksDay = todayIso,
                vibeCounts = mergedVibes,
                vibeDay = todayIso,
                updatedAtMillis = System.currentTimeMillis()
            )
            cacheStore.saveInteractiveData(updated)
            updated
            }
        }
    }

    suspend fun castPollVote(schoolId: String, pollId: String, optionIndex: Int): Result<Unit> {
        if (schoolId.isBlank() || pollId.isBlank()) {
            return Result.failure(IllegalStateException("Nincs aktív szavazás."))
        }
        return runCatching {
            val session = cacheStore.userSessionFlow.first()
            supabase.postgrest.rpc(
                "cast_vote",
                json.encodeToJsonElement(CastVoteRpcRequest(pollId, optionIndex, session.playerId)).jsonObject
            )
            val updatedCounts = runCatching {
                supabase.postgrest
                    .rpc("poll_counts", json.encodeToJsonElement(PollCountsRpcRequest(pollId)).jsonObject)
                    .decodeAs<List<Int>>()
            }.getOrNull()

            val prev = cacheStore.interactiveDataFlow.first()
            val nextCounts = updatedCounts ?: prev.pollCounts.mapIndexed { idx, c ->
                if (idx == optionIndex) c + 1 else c
            }
            cacheStore.saveInteractiveData(
                prev.copy(
                    pollCounts = nextCounts,
                    votedPolls = prev.votedPolls + (pollId to optionIndex)
                )
            )
        }
    }

    suspend fun fetchYouTubeTitle(ytId: String, customBanned: Set<String>): Result<String> = withContext(Dispatchers.IO) {
        if (!Regex("""^[\w-]{11}$""").matches(ytId)) {
            return@withContext Result.failure(IllegalArgumentException("Érvénytelen YouTube-azonosító."))
        }
        val watchUrl = URLEncoder.encode("https://www.youtube.com/watch?v=$ytId", "UTF-8")
        val endpoints = listOf(
            "https://www.youtube.com/oembed?url=$watchUrl&format=json",
            "https://noembed.com/embed?url=$watchUrl"
        )
        for (url in endpoints) {
            val req = Request.Builder().url(url).get().build()
            val bodyStr = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                }
            }.getOrNull() ?: continue

            val obj = runCatching { json.decodeFromString<JsonObject>(bodyStr) }.getOrNull() ?: continue
            if (obj["error"] != null) continue
            val rawTitle = obj["title"]?.jsonPrimitive?.content?.trim().orEmpty()
            val rawAuthor = obj["author_name"]?.jsonPrimitive?.content?.trim().orEmpty()
            if (rawTitle.isBlank()) continue

            if (!JukeboxValidator.isSchoolSafeText(rawTitle, customBanned)) {
                return@withContext Result.failure(IllegalArgumentException("A zene címe nem felel meg az iskolai szabályzatnak."))
            }
            if (rawAuthor.isNotBlank() && !JukeboxValidator.isSchoolSafeText(rawAuthor, customBanned)) {
                return@withContext Result.failure(IllegalArgumentException("Az előadó vagy csatorna nem engedélyezett tartalmú."))
            }
            return@withContext Result.success(JukeboxValidator.cleanSongTitle(rawTitle).take(80))
        }
        Result.failure(IllegalStateException("Nem sikerült lekérni a szám címét a YouTube-ról. Ellenőrizd a linket!"))
    }

    suspend fun submitJukeboxSong(
        schoolId: String,
        todayIso: String,
        breakKey: String,
        rawUrlOrId: String,
        prefilledTitle: String?,
        rawRequesterName: String,
        customBanned: Set<String>,
        announcements: List<AnnouncementRowDto> = emptyList()
    ): Result<String> {
        if (schoolId.isBlank()) return Result.failure(IllegalStateException("Nincs szerverkapcsolat."))
        val todayDate = runCatching { LocalDate.parse(todayIso) }.getOrNull()
        if (todayDate != null && todayDate.dayOfWeek.value >= 6) {
            return Result.failure(IllegalStateException("Hétvégén a zenekérés szünetel — hétfőn újra indul!"))
        }

        val nameRes = JukeboxValidator.validateRequesterName(rawRequesterName, customBanned)
        val cleanBy = nameRes.getOrElse { return Result.failure(it) }

        val ytId = JukeboxValidator.parseYouTubeId(rawUrlOrId)
            ?: return Result.failure(IllegalArgumentException("Érvényes YouTube-linket adj meg (watch, youtu.be, shorts)!"))

        val session = cacheStore.userSessionFlow.first()
        val interactive = cacheStore.interactiveDataFlow.first()
        val isStaff = session.roles.any {
            it.equals("owner", true) || it.equals("admin", true) || it.equals("dj", true) || it.equals("tester", true)
        }
        val isVip = session.vipTier != null
        val canCustomYouTube = isStaff || isVip
        if (!canCustomYouTube && !RadioCatalog.isTrackInRadio(ytId, announcements)) {
            return Result.failure(
                IllegalArgumentException("Csak a SuliRádió listájából választhatsz — VIP ranggal egyedi YouTube-linket is kérhetsz!")
            )
        }
        val maxPerBreak = when {
            isStaff -> 99
            isVip -> 2
            else -> 1
        }
        val currentMap = if (interactive.submittedBreaksDay == todayIso) interactive.submittedBreaksToday else emptyMap()
        val usedInBreak = currentMap[breakKey] ?: 0
        if (usedInBreak >= maxPerBreak) {
            return Result.failure(IllegalStateException("Ebben a szünetben már elérted a limitet ($maxPerBreak kívánság/szünet)."))
        }

        val rawTitle = prefilledTitle?.trim().orEmpty()
        val cleanTitle = if (rawTitle.isNotBlank()) {
            if (!JukeboxValidator.isSchoolSafeText(rawTitle, customBanned)) {
                return Result.failure(IllegalArgumentException("A megadott cím nem felel meg az iskolai szabályzatnak."))
            }
            JukeboxValidator.cleanSongTitle(rawTitle).take(80)
        } else {
            fetchYouTubeTitle(ytId, customBanned).getOrElse { return Result.failure(it) }
        }

        val duplicate = (interactive.approvedSongs + interactive.pendingSongs).any {
            it.ytId == ytId || it.title.equals(cleanTitle, ignoreCase = true)
        }
        if (duplicate) {
            return Result.failure(IllegalStateException("Ez a szám már szerepel a mai várólistán!"))
        }

        val serverMod = withTimeoutOrNull(2200L) {
            runCatching {
                val resp = supabase.functions.invoke("discord-bridge") {
                    contentType(ContentType.Application.Json)
                    setBody(DiscordMediaCheckRequest(ytId = ytId, title = cleanTitle, url = "https://youtu.be/$ytId"))
                }
                json.decodeFromString<DiscordSimpleResponse>(resp.bodyAsText())
            }.getOrNull()
        }
        if (serverMod != null && !serverMod.ok && !serverMod.error.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException(serverMod.error))
        }

        val wishId = "jb-" + UUID.randomUUID().toString().replace("-", "").take(8)
        return runCatching {
            supabase.postgrest.rpc(
                "submit_jukebox_wish",
                json.encodeToJsonElement(
                    SubmitJukeboxWishRpcRequest(
                        pSchool = schoolId,
                        pDay = todayIso,
                        pId = wishId,
                        pTitle = cleanTitle,
                        pBy = cleanBy,
                        pYt = ytId,
                        pVoter = session.playerId,
                        pVip = isVip
                    )
                ).jsonObject
            )

            runCatching {
                supabase.functions.invoke("discord-bridge") {
                    contentType(ContentType.Application.Json)
                    setBody(DiscordPostRequest(kind = "jukebox", title = cleanTitle, by = cleanBy, ytId = ytId))
                }
            }

            if (!session.isLoggedIn) {
                val prefs = cacheStore.appPreferencesFlow.first()
                if (prefs.guestDisplayName != cleanBy) {
                    cacheStore.saveAppPreferences(prefs.copy(guestDisplayName = cleanBy))
                }
            }

            val newItem = SongWishItem(
                id = wishId,
                day = todayIso,
                title = cleanTitle,
                by = cleanBy,
                ytId = ytId,
                votes = 1,
                approved = false,
                isVip = isVip,
                sortTimestampMs = System.currentTimeMillis()
            )
            val nextCounts = currentMap.toMutableMap().apply {
                this[breakKey] = usedInBreak + 1
            }
            cacheStore.saveInteractiveData(
                interactive.copy(
                    pendingSongs = interactive.pendingSongs + newItem,
                    submittedBreaksToday = nextCounts,
                    submittedBreaksDay = todayIso
                )
            )
            "Beküldve! Admin jóváhagyás után bekerül a szüneti műsorba."
        }
    }

    suspend fun performDjAction(
        schoolId: String,
        todayIso: String,
        action: String,
        songId: String? = null,
        title: String? = null,
        ytId: String? = null,
        by: String? = null
    ): Result<String> {
        val session = cacheStore.userSessionFlow.first()
        val hasDjRole = session.isLoggedIn && session.roles.any {
            it.equals("dj", true) || it.equals("admin", true) || it.equals("owner", true)
        }
        if (!hasDjRole) return Result.failure(IllegalStateException("Nincs SuliDJ jogosultságod."))
        if (schoolId.isBlank()) return Result.failure(IllegalStateException("Nincs szerverkapcsolat."))

        return runCatching {
            val payload = buildJsonObject {
                put("day", todayIso)
                if (songId != null) put("song_id", songId)
                if (title != null) put("title", title)
                if (ytId != null) put("yt_id", ytId)
                if (by != null) put("by", by)
                if (action == "play_now") put("dur", 240)
            }
            val resp = supabase.postgrest.rpc(
                "dj_music_action",
                json.encodeToJsonElement(
                    DjMusicActionRpcRequest(
                        pSchool = schoolId,
                        pPlayer = session.playerId,
                        pToken = session.sessionToken,
                        pAction = action,
                        pPayload = payload
                    )
                ).jsonObject
            ).decodeAs<DjActionResponse>()

            if (!resp.ok) {
                error(resp.error ?: "A DJ művelet nem sikerült.")
            }
            when (action) {
                "approve_song" -> "Zene elfogadva a sorba!"
                "play_now" -> "Most szól a kiválasztott szám!"
                "delete_song" -> "Zene törölve."
                "clear_now" -> "Visszaállítva az automatikus műsorra."
                else -> "Kész!"
            }
        }
    }

    suspend fun sendSchoolVibe(schoolId: String, todayIso: String, vibeId: String) {
        val prev = cacheStore.interactiveDataFlow.first()
        val map = if (prev.vibeDay == todayIso) prev.vibeCounts.toMutableMap() else mutableMapOf()
        map[vibeId] = (map[vibeId] ?: 0) + 1
        cacheStore.saveInteractiveData(prev.copy(vibeCounts = map, vibeDay = todayIso))

        if (schoolId.isNotBlank()) {
            runCatching {
                supabase.postgrest.rpc(
                    "add_vibe",
                    json.encodeToJsonElement(AddVibeRpcRequest(schoolId, todayIso, vibeId)).jsonObject
                )
            }
        }
    }

    suspend fun askAssistant(question: String, history: List<AskChatTurn>): Result<String> {
        val q = question.trim().take(400)
        if (q.isBlank()) return Result.failure(IllegalArgumentException("Írj be egy kérdést!"))
        return runCatching {
            val resp = supabase.functions.invoke("ask") {
                contentType(ContentType.Application.Json)
                setBody(AskEdgeRequest(slug = BuildConfig.SCHOOL_SLUG, question = q, history = history.takeLast(6)))
            }
            val data = json.decodeFromString<AskEdgeResponse>(resp.bodyAsText())
            data.answer?.takeIf { it.isNotBlank() }
                ?: error(data.error ?: "Most nem tudok válaszolni, próbáld később.")
        }
    }

    suspend fun submitFeedback(
        kind: String,
        title: String,
        details: String,
        by: String?,
        customBanned: Set<String>
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanDetails = details.trim()
        val cleanBy = by?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("Adj meg legalább 3 karakteres címet!"))
        if (cleanDetails.length < 5) return Result.failure(IllegalArgumentException("Írj legalább pár szót a részletekről!"))
        if (!JukeboxValidator.isSchoolSafeText(cleanTitle, customBanned) ||
            !JukeboxValidator.isSchoolSafeText(cleanDetails, customBanned) ||
            (cleanBy != null && !JukeboxValidator.isSchoolSafeText(cleanBy, customBanned))
        ) {
            return Result.failure(IllegalArgumentException("Kérjük, fogalmazz iskolabarát stílusban!"))
        }

        val interactive = cacheStore.interactiveDataFlow.first()
        val now = System.currentTimeMillis()
        val elapsed = now - interactive.lastFeedbackSentAtMs
        if (elapsed in 0 until 60_000L) {
            val left = ((60_000L - elapsed) + 999L) / 1000L
            return Result.failure(IllegalStateException("Várj még $left másodpercet a következő beküldés előtt!"))
        }

        return runCatching {
            val resp = supabase.functions.invoke("discord-bridge") {
                contentType(ContentType.Application.Json)
                setBody(DiscordPostRequest(kind = kind, title = cleanTitle, details = cleanDetails, by = cleanBy))
            }
            val parsed = json.decodeFromString<DiscordSimpleResponse>(resp.bodyAsText())
            if (!parsed.ok) {
                error(parsed.error ?: "A küldés nem sikerült. Próbáld Discordon!")
            }
            cacheStore.saveInteractiveData(interactive.copy(lastFeedbackSentAtMs = now))
            if (kind == "bug") "Köszi! A hibajelentésed megérkezett a Discordra."
            else "Köszi! Az ötleted megérkezett a Discordra."
        }
    }

    suspend fun markAdventDoorOpened(schoolId: String, doorDay: Int) {
        if (doorDay !in 1..26) return
        val prefs = cacheStore.appPreferencesFlow.first()
        if (prefs.adventOpenedDays.contains(doorDay)) return
        val updatedDays = (prefs.adventOpenedDays + doorDay).distinct().sorted()
        cacheStore.saveAppPreferences(prefs.copy(adventOpenedDays = updatedDays))

        val session = cacheStore.userSessionFlow.first()
        if (session.isLoggedIn && schoolId.isNotBlank()) {
            runCatching {
                val patchJson = JsonObject(
                    mapOf(
                        "advent" to json.encodeToJsonElement(
                            SyncedAdventDto(
                                openedDays = updatedDays,
                                snowEnabled = prefs.snowEffectEnabled,
                                santaFrameEnabled = prefs.santaFrameEnabled
                            )
                        )
                    )
                )
                supabase.postgrest.rpc(
                    "save_player_account_data",
                    json.encodeToJsonElement(
                        SaveAccountPatchRpcRequest(schoolId, session.playerId, session.sessionToken, patchJson)
                    ).jsonObject
                )
            }
        }
    }

    private fun parseIsoMillis(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(raw.trim()).toEpochMilli() }.getOrDefault(0L)
    }

    suspend fun saveMySchedule(schoolId: String, scheduleMap: MyScheduleMap) {
        val session = cacheStore.userSessionFlow.first()
        val updated = session.copy(mySchedule = scheduleMap)
        cacheStore.saveUserSession(updated)
        if (session.isLoggedIn && schoolId.isNotBlank()) {
            runCatching {
                val patchJson = JsonObject(
                    mapOf("mySchedule" to json.encodeToJsonElement(scheduleMap))
                )
                supabase.postgrest.rpc(
                    "save_player_account_data",
                    json.encodeToJsonElement(
                        SaveAccountPatchRpcRequest(schoolId, session.playerId, session.sessionToken, patchJson)
                    ).jsonObject
                )
            }
        }
    }

    suspend fun logout(schoolId: String) {
        val session = cacheStore.userSessionFlow.first()
        if (session.isLoggedIn && schoolId.isNotBlank()) {
            runCatching {
                supabase.postgrest.rpc(
                    "logout_player_session",
                    json.encodeToJsonElement(
                        LogoutSessionRpcRequest(schoolId, session.playerId, session.sessionToken)
                    ).jsonObject
                )
            }
        }
        cacheStore.saveUserSession(UserSessionState())
    }

    suspend fun saveAppPreferences(prefs: AppPreferencesState) {
        cacheStore.saveAppPreferences(prefs)
    }

    private fun mergeSessionFromRpc(
        current: UserSessionState,
        payload: ProfileRpcResponse,
        fallbackName: String
    ): UserSessionState {
        return current.copy(
            playerId = payload.playerId?.takeIf { it.isNotBlank() } ?: current.playerId,
            playerName = payload.name?.takeIf { it.isNotBlank() } ?: fallbackName,
            sessionToken = payload.sessionToken?.takeIf { it.isNotBlank() } ?: current.sessionToken,
            hasPin = true,
            roles = payload.roles ?: current.roles,
            vipTier = payload.vipTier ?: current.vipTier,
            pinDigits = payload.pinDigits ?: current.pinDigits,
            mySchedule = payload.accountData?.mySchedule ?: current.mySchedule
        )
    }

    private fun normalizePlayerNameKey(name: String): String {
        val trimmed = name.trim().lowercase(java.util.Locale.forLanguageTag("hu"))
        val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace(Regex("\\s+"), " ")
    }

    private fun translate2faError(code: String?, attemptsLeft: Int?, retrySec: Int?): String {
        return when (code) {
            "wrong_pin" -> "Hibás PIN-kód! Még ${attemptsLeft ?: 1} próbálkozás maradt."
            "wrong_code" -> "Hibás 6 jegyű ellenőrző kód! Még ${attemptsLeft ?: 1} próbálkozás maradt."
            "expired" -> "A 2FA kód lejárt (10 perc). Kérj újat!"
            "locked" -> "Túl sok hibás próbálkozás! Próbáld újra kb. ${((retrySec ?: 300) + 59) / 60} perc múlva."
            "cooldown" -> "Nemrég küldtünk kódot — várj még ${retrySec ?: 20} mp-et!"
            "missing_2fa_email" -> "Ehhez a stáb/tesztelő fiókhoz nincs beállítva 2FA e-mail az adminban."
            "pin_must_be_6" -> "Stáb/tesztelő ranghoz 6 számjegyű PIN-kód kötelező!"
            else -> "Hiba történt a kétlépcsős hitelesítés (2FA) közben."
        }
    }

    fun todayIso(bundle: CachedSchoolBundle): String {
        val zone = runCatching { ZoneId.of(bundle.settings.timezone.ifBlank { "Europe/Budapest" }) }
            .getOrElse { ZoneId.of("Europe/Budapest") }
        return Instant.now().atZone(zone).toLocalDate().toString()
    }
}
