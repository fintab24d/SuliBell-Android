package com.sulibell.app.games

import android.content.Context
import com.sulibell.app.BuildConfig
import com.sulibell.game.papirkosar.bridge.PapirkosarBridge
import com.sulibell.game.papirkosar.bridge.PapirkosarLeaderboard
import com.sulibell.game.papirkosar.bridge.TopEntry
import com.sulibell.game.papirkosar.model.ActiveSession
import com.sulibell.game.papirkosar.model.Bank
import com.sulibell.game.papirkosar.model.GameMode
import com.sulibell.game.papirkosar.model.PapirkosarResult
import com.sulibell.game.papirkosar.model.Shot
import com.sulibell.game.papirkosar.model.Vec3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

/** Privát, telepítésenkénti véletlen azonosító a Papírkosár saját toplistájához. */
@Synchronized
private fun papirkosarInstallId(context: Context): String {
    val store = context.getSharedPreferences("papirkosar_online", Context.MODE_PRIVATE)
    return store.getString("player", null) ?: UUID.randomUUID().toString().also {
        store.edit().putString("player", it).apply()
    }
}

class SuliBellPapirkosarBridge(
    private val context: Context,
    private val mode: GameMode = GameMode.STREAK,
    private val day: Long = 0L,
) : PapirkosarBridge {
    private val prefs = context.getSharedPreferences(
        when (mode) {
            GameMode.STREAK -> "papirkosar"
            GameMode.TIMED -> "papirkosar_timed"
            GameMode.DAILY -> "papirkosar_daily"
        },
        Context.MODE_PRIVATE,
    )
    private val bestKey = if (mode == GameMode.DAILY) "best_$day" else "best"
    private val finishedKey = "finished_$day"
    private val navigation = context.getSharedPreferences("papirkosar_menu", Context.MODE_PRIVATE)

    override val lastPlayedMode: GameMode
        get() {
            val last = navigation.getString("mode", null)
            return GameMode.entries.firstOrNull { it.name == last } ?: GameMode.STREAK
        }

    override val leaderboard: PapirkosarLeaderboard? by lazy {
        val url = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val key = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (url.isBlank() || url.contains("placeholder", ignoreCase = true) || key.isBlank() || key.contains("placeholder", ignoreCase = true)) {
            null
        } else {
            SuliBellPapirkosarOnlineBoard(url, key, mode, day, papirkosarInstallId(context), ::bestFinishedRun)
        }
    }

    private fun bestFinishedRun(): PapirkosarResult? {
        val saved = prefs.getString(finishedKey, null) ?: return null
        return runCatching {
            val row = JSONObject(saved)
            PapirkosarResult(
                score = row.getLong("score"),
                streak = row.getInt("hits"),
                cleanShots = row.getInt("clean"),
                banks = row.getInt("banks"),
                mode = mode,
                day = day,
            )
        }.getOrNull()
    }

    override fun forMode(mode: GameMode, day: Long): PapirkosarBridge =
        SuliBellPapirkosarBridge(context, mode, day)

    override fun loadBestScore(): Long = prefs.getLong(bestKey, 0L)

    override fun saveBestScore(score: Long) {
        if (score > loadBestScore()) {
            prefs.edit().putLong(bestKey, score).apply()
        }
    }

    override fun saveActiveSession(session: ActiveSession?) {
        if (lastPlayedMode != mode) {
            navigation.edit().putString("mode", mode.name).apply()
        }
        val json = session?.let {
            JSONObject()
                .put("score", it.score)
                .put("streak", it.streak)
                .put("wind", it.wind)
                .apply {
                    put("banks", it.banks)
                    put("tick", it.motionTick)
                    put("day", it.day)
                    put("remainingNanos", it.remainingNanos)
                    it.shot?.let { s ->
                        put("p", s.position.toJsonArray())
                        put("v", s.velocity.toJsonArray())
                        put("age", s.age)
                        put("rim", s.rim)
                        put("bounced", s.bounced)
                        put("bank", s.bank?.name)
                    }
                }
        }
        prefs.edit().putString("session_v1", json?.toString()).apply()
    }

    override fun loadActiveSession(): ActiveSession? {
        val data = prefs.getString("session_v1", null) ?: return null
        return runCatching {
            val obj = JSONObject(data)
            if (obj.optLong("day") != day) return null
            val shot = if (obj.has("p")) {
                Shot(
                    position = obj.getJSONArray("p").toVec3(),
                    velocity = obj.getJSONArray("v").toVec3(),
                    age = obj.getDouble("age").toFloat(),
                    rim = obj.getBoolean("rim"),
                    bounced = obj.getBoolean("bounced"),
                    bank = Bank.entries.firstOrNull { it.name == obj.optString("bank") },
                )
            } else {
                null
            }
            ActiveSession(
                score = obj.getLong("score"),
                streak = obj.getInt("streak"),
                wind = obj.getDouble("wind").toFloat(),
                shot = shot,
                banks = obj.optInt("banks"),
                motionTick = obj.optInt("tick"),
                mode = mode,
                day = day,
                remainingNanos = obj.optLong("remainingNanos", 60_000_000_000L),
            )
        }.getOrNull()
    }

    override fun onGameOver(result: PapirkosarResult) {
        if (result.mode != mode || result.day != day) return
        val edit = prefs.edit()
            .putLong("lastScore", result.score)
            .putInt("lastStreak", result.streak)
            .putInt("lastBanks", result.banks)
        if (result.score > (bestFinishedRun()?.score ?: 0L)) {
            val row = JSONObject()
                .put("score", result.score)
                .put("hits", result.streak)
                .put("clean", result.cleanShots)
                .put("banks", result.banks)
            edit.putString(finishedKey, row.toString())
        }
        edit.apply()
    }

    private fun Vec3.toJsonArray(): JSONArray = JSONArray().put(x).put(y).put(z)

    private fun JSONArray.toVec3(): Vec3 =
        Vec3(getDouble(0).toFloat(), getDouble(1).toFloat(), getDouble(2).toFloat())
}

private class SuliBellPapirkosarOnlineBoard(
    private val baseUrl: String,
    private val apiKey: String,
    private val mode: GameMode,
    private val day: Long,
    private val player: String,
    private val localBest: () -> PapirkosarResult?,
) : PapirkosarLeaderboard {
    override fun bestFinishedRun(): PapirkosarResult? = localBest()

    private fun args(): JSONObject = JSONObject()
        .put("p_mode", mode.name.lowercase())
        .put("p_day", day)
        .put("p_player", player)

    override suspend fun read(): List<TopEntry> = withContext(Dispatchers.IO) {
        val data = JSONArray(post("papirkosar_top", args()))
        require(data.length() <= 11)
        List(data.length()) { index ->
            val row = data.getJSONObject(index)
            TopEntry(
                rank = row.getLong("rank"),
                alias = row.getString("alias"),
                points = row.getLong("points"),
                hits = row.getInt("hits"),
                mine = row.getBoolean("mine"),
            )
        }
    }

    override suspend fun submit(result: PapirkosarResult) = withContext(Dispatchers.IO) {
        require(result.mode == mode && result.day == day && result == localBest())
        val response = post(
            "papirkosar_submit",
            args()
                .put("p_hits", result.streak)
                .put("p_clean", result.cleanShots)
                .put("p_banks", result.banks),
        )
        check(response.trim() in setOf("true", "false"))
    }

    private fun post(method: String, body: JSONObject): String {
        val connection = URL("$baseUrl/rest/v1/rpc/$method").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 8000
            connection.instanceFollowRedirects = false
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("apikey", apiKey)
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            if (connection.responseCode !in 200..299) {
                throw IOException("Leaderboard HTTP ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
