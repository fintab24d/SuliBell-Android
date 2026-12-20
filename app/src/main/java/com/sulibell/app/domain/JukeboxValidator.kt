package com.sulibell.app.domain

import com.sulibell.app.data.AnnouncementRowDto
import com.sulibell.app.data.DjNowOverrideDto
import com.sulibell.app.data.MaintStateDto
import com.sulibell.app.data.SupabaseProvider
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.text.Normalizer
import java.util.Locale

data class QuickSongPreset(
    val title: String,
    val ytId: String
)

object JukeboxValidator {
    private const val BANNED_WORDS_PREFIX = "__BANNED_WORDS__:"
    private const val DJ_NOW_PREFIX = "__DJ_NOW__:"
    private const val MAINT_PREFIX = "__MAINT__:"

    private val ytIdRegex = Regex("""^[\w-]{11}$""")
    private val ytPathRegex = Regex("""^/(?:shorts|embed|live|v)/([\w-]{11})""")
    private val bracketNoiseRegex = Regex("""[\(\[\{【]([^\)\]\}】]{1,70})[\)\]\}】]""")
    private val tailNoiseRegex = Regex("""\s*(?:\||//|[-–—])\s*([^|\n\-–—]+)$""")
    private val suffixNoiseRegex = Regex(
        """\s+(?:official\s+(?:music\s+|lyric\s+|live\s+)?(?:video|audio|visuali[sz]er|clip)|lyric\s+video|music\s+video|hivatalos\s+(?:video)?klip|with\s+lyrics|m/v)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val emptyBracketsRegex = Regex("""\(\s*\)|\[\s*\]|\{\s*\}|【\s*】""")

    private val titleNoiseWords = setOf(
        "official", "hivatalos", "music", "video", "videoklip", "klip",
        "lyric", "lyrics", "dalszoveg", "dalszoveggel", "szoveg", "szoveggel",
        "with", "audio", "visualizer", "visualiser", "visual", "hd", "hq", "uhd",
        "4k", "8k", "1080p", "720p", "60fps", "mv", "m", "v", "clip",
        "officiel", "oficial", "full", "song", "version", "explicit", "clean",
        "remaster", "remastered", "ncs", "release", "topic", "subtitle", "subtitles",
        "felirat", "felirattal", "color", "coded", "han", "rom", "eng", "hun",
        "cc", "performance", "prod", "screen"
    )

    private val blockedWords = setOf(
        "fasz", "faszt", "faszok", "faszfej", "faszkalap", "balfasz", "faszos", "faszomat",
        "geci", "gecit", "gecik", "gecis", "gecilada",
        "kurva", "kurvat", "kurvak", "kurvara", "kurvaelet", "kurvaanyad",
        "picsa", "picsat", "picsaba", "pina", "pinat", "pinak", "pocs", "pocsom",
        "szar", "szart", "szarok", "szaros", "szard", "kaki", "fos", "fost",
        "segg", "segget", "seggfej", "segged", "seggbe",
        "buzi", "buzik", "buzis", "kocsog", "kocsogok", "ribanc", "ribanckod", "ringyo",
        "csicska", "csicskak", "nyomorult", "rohadt", "rohadj", "anyad", "anyadat",
        "basz", "baszd", "baszott", "baszni", "megbasz", "kibasz", "lebasz", "szop", "szopj", "szopd",
        "fuck", "fucking", "fucker", "shit", "bitch", "bitches", "asshole", "dick", "cock", "pussy",
        "cunt", "whore", "slut", "nigger", "nigga", "faggot", "retard", "porn", "porno", "hentai",
        "xxx", "nsfw", "explicit", "uncensored", "onlyfans", "bdsm"
    )

    private val anonymousNames = setOf(
        "nevtelen", "nevtelen diak", "nevtelen jatekos", "nevtelen ember",
        "anonim", "anonim diak", "anonim jatekos", "anonymous",
        "senki", "nobody", "ismeretlen", "diak", "jatekos", "vendeg", "user"
    )

    val QUICK_SONGS = listOf(
        QuickSongPreset("Azahriah – 3korty", "rPDhFKvTO7o"),
        QuickSongPreset("DESH – Kukásautó", "NT1wMengxQc"),
        QuickSongPreset("VALMAR ft. Szikora Robi – Úristen", "HOF3PYjKxm0"),
        QuickSongPreset("Carson Coma – Pók", "1CLqEgTHrDM"),
        QuickSongPreset("Punnany Massif – Élvezd", "UrGS9EARHRc"),
        QuickSongPreset("Cartoon – On & On (NCS)", "K4DyBUG242c"),
        QuickSongPreset("Alan Walker – Faded", "60ItHLz5WEA"),
        QuickSongPreset("The Weeknd – Blinding Lights", "fHI8X4OXluQ")
    )

    val XMAS_QUICK_SONGS = listOf(
        QuickSongPreset("Wham! – Last Christmas", "E8gmARGvPlI"),
        QuickSongPreset("Mariah Carey – All I Want For Christmas Is You", "yXQViqx6GMY"),
        QuickSongPreset("Shakin’ Stevens – Merry Christmas Everyone", "N-PyWfVkjZc")
    )

    fun parseYouTubeId(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (ytIdRegex.matches(trimmed)) return trimmed

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = (uri.host ?: return null)
            .lowercase(Locale.ROOT)
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("music.")

        val path = uri.path ?: ""
        val id = when {
            host == "youtu.be" -> path.removePrefix("/").substringBefore("/")
            host == "youtube.com" || host == "youtube-nocookie.com" -> {
                val match = ytPathRegex.find(path)
                if (match != null) {
                    match.groupValues[1]
                } else if (path == "/watch") {
                    parseQueryParam(uri.rawQuery, "v").orEmpty()
                } else {
                    ""
                }
            }
            else -> ""
        }
        return id.takeIf { ytIdRegex.matches(it) }
    }

    private fun parseQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&').firstNotNullOfOrNull { pair ->
            val eq = pair.indexOf('=')
            val k = if (eq >= 0) pair.substring(0, eq) else pair
            if (k == key && eq >= 0) pair.substring(eq + 1) else null
        }
    }

    private fun isMetadataNoiseOnly(segment: String): Boolean {
        val tokens = Normalizer.normalize(segment.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }
        return tokens.isNotEmpty() && tokens.all { titleNoiseWords.contains(it) }
    }

    fun cleanSongTitle(raw: String): String {
        val orig = raw.trim()
        if (orig.isEmpty()) return ""

        var out = bracketNoiseRegex.replace(orig) { match ->
            val inner = match.groupValues[1]
            if (isMetadataNoiseOnly(inner)) " " else match.value
        }

        repeat(3) {
            val next = tailNoiseRegex.replace(out) { match ->
                val tail = match.groupValues[1]
                if (isMetadataNoiseOnly(tail)) "" else match.value
            }
            if (next == out) return@repeat
            out = next
        }

        out = suffixNoiseRegex.replace(out, "")
        out = emptyBracketsRegex.replace(out, " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("[\\s\\-–—|/:]+$"), "")
            .trim()

        return out.ifEmpty { orig }
    }

    private fun normalizeForModeration(text: String): String {
        return Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace('@', 'a').replace('4', 'a')
            .replace('3', 'e')
            .replace('1', 'i').replace('!', 'i').replace('|', 'i')
            .replace('0', 'o')
            .replace('$', 's').replace('5', 's')
            .replace('7', 't')
            .map { ch -> if (ch in 'a'..'z' || ch in '0'..'9') ch else ' ' }
            .joinToString("")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("(.)\\1{2,}"), "$1$1")
            .trim()
    }

    fun parseCustomBannedWords(announcements: List<AnnouncementRowDto>): Set<String> {
        val row = announcements.firstOrNull { it.text.startsWith(BANNED_WORDS_PREFIX) } ?: return emptySet()
        return runCatching {
            val rawJson = row.text.removePrefix(BANNED_WORDS_PREFIX)
            val arr = SupabaseProvider.json.decodeFromString<JsonArray>(rawJson)
            arr.mapNotNull { el ->
                el.jsonPrimitive.content.trim().lowercase(Locale.ROOT).takeIf { it.length >= 2 }
            }.toSet()
        }.getOrDefault(emptySet())
    }

    fun isSchoolSafeText(raw: String, customBanned: Set<String> = emptySet()): Boolean {
        val norm = normalizeForModeration(raw)
        if (norm.isEmpty()) return true
        val tokens = norm.split(' ').filter { it.isNotEmpty() }
        for (tok in tokens) {
            if (blockedWords.contains(tok) || customBanned.contains(tok)) return false
        }
        val compact = norm.replace(" ", "")
        for (bad in customBanned) {
            if (bad.length >= 3 && compact.contains(normalizeForModeration(bad).replace(" ", ""))) {
                return false
            }
        }
        return true
    }

    fun validateRequesterName(raw: String, customBanned: Set<String> = emptySet()): Result<String> {
        val clean = raw.trim().take(22)
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Add meg a neved és osztályod (legalább 2 karakter)!"))
        }
        val norm = Normalizer.normalize(clean.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace(Regex("\\s+"), " ")
        if (anonymousNames.contains(norm)) {
            return Result.failure(IllegalArgumentException("A „Névtelen” név nem engedélyezett. Add meg a neved és osztályod!"))
        }
        if (!isSchoolSafeText(clean, customBanned)) {
            return Result.failure(IllegalArgumentException("A megadott név nem felel meg az iskolai szabályzatnak."))
        }
        return Result.success(clean)
    }

    fun parseDjNow(
        announcements: List<AnnouncementRowDto>,
        todayIso: String,
        nowMillis: Long = System.currentTimeMillis()
    ): DjNowOverrideDto? {
        val row = announcements.firstOrNull { it.text.startsWith(DJ_NOW_PREFIX) } ?: return null
        return runCatching {
            val dto = SupabaseProvider.json.decodeFromString<DjNowOverrideDto>(
                row.text.removePrefix(DJ_NOW_PREFIX)
            )
            if (dto.day != todayIso || dto.title.isBlank() || !ytIdRegex.matches(dto.ytId) || dto.startedAtMs <= 0L) {
                null
            } else {
                val durSec = dto.dur.coerceIn(30, 900)
                if (nowMillis < dto.startedAtMs + durSec * 1000L + 30_000L) {
                    dto.copy(dur = durSec)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    fun parseMaintState(announcements: List<AnnouncementRowDto>): MaintStateDto? {
        val row = announcements.firstOrNull { it.text.startsWith(MAINT_PREFIX) } ?: return null
        return runCatching {
            val obj = SupabaseProvider.json.decodeFromString<JsonObject>(row.text.removePrefix(MAINT_PREFIX))
            val main = obj["main"]?.jsonPrimitive?.content == "true"
            val tv = obj["tv"]?.jsonPrimitive?.content == "true"
            val text = obj["text"]?.jsonPrimitive?.content?.trim().orEmpty()
                .ifEmpty { "Az oldal jelenleg frissül, kérjük várj néhány pillanatot…" }
            MaintStateDto(main = main, tv = tv, text = text)
        }.getOrNull()
    }
}
