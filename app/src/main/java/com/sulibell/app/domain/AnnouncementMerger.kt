package com.sulibell.app.domain

import com.sulibell.app.data.AnnouncementItem
import com.sulibell.app.data.AnnouncementRowDto
import com.sulibell.app.data.DiscordAnnouncementDto
import com.sulibell.app.data.MobileAppRemoteConfig
import com.sulibell.app.data.SupabaseProvider
import java.time.Instant

object AnnouncementMerger {
    private val inlineUrlRegex = Regex("""https://\S+""", RegexOption.IGNORE_CASE)
    private val imageExtRegex = Regex("""\.(png|jpe?g|gif|webp|avif|bmp|svg)$""", RegexOption.IGNORE_CASE)
    private const val MAX_IMAGES = 6
    private const val APP_CONFIG_PREFIX = "__APP_CONFIG__:"

    fun parseAppConfig(siteRows: List<AnnouncementRowDto>): MobileAppRemoteConfig {
        val raw = siteRows.firstOrNull { it.text.trim().startsWith(APP_CONFIG_PREFIX) }?.text?.trim()
            ?: return MobileAppRemoteConfig()
        val jsonPayload = raw.removePrefix(APP_CONFIG_PREFIX).trim()
        return runCatching {
            SupabaseProvider.json.decodeFromString<MobileAppRemoteConfig>(jsonPayload)
        }.getOrDefault(MobileAppRemoteConfig())
    }

    fun isVersionOlder(current: String, target: String): Boolean {
        val pa = current.trim().removePrefix("v").removePrefix("V")
            .split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val pb = target.trim().removePrefix("v").removePrefix("V")
            .split(Regex("[^0-9]+")).filter { it.isNotEmpty() }.map { it.toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size, 3)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va < vb) return true
            if (va > vb) return false
        }
        return false
    }

    private val updateBannerKeywords = listOf(
        "frissit", "frissul", "uj verzio", "verzio", "apk", "letolt", "release", "update"
    )

    fun isUpdateRelatedBannerText(text: String): Boolean {
        val norm = normalizePlayerNameKey(text)
        if (norm.isEmpty()) return false
        return updateBannerKeywords.any { norm.contains(it) }
    }

    private fun isInternalConfigText(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        return t.startsWith("__")
    }

    private fun isDirectImageUrl(url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("https://")) return false
        val withoutQuery = clean.substringBefore('?').substringBefore('#')
        return imageExtRegex.containsMatchIn(withoutQuery)
    }

    private fun parseIsoTimestampMs(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(raw.trim()).toEpochMilli() }.getOrDefault(0L)
    }

    private fun normalize(
        id: String,
        rawText: String,
        caption: String? = null,
        rawImages: List<String> = emptyList(),
        author: String? = null,
        activeUntil: String? = null,
        timestampMs: Long = 0L,
        isFromDiscord: Boolean = false
    ): AnnouncementItem? {
        val images = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        fun pushImg(url: String) {
            if (images.size >= MAX_IMAGES) return
            val trimmed = url.trim()
            if (trimmed.startsWith("https://") && seen.add(trimmed)) {
                images.add(trimmed)
            }
        }

        rawImages.forEach { pushImg(it) }

        var text = if (caption != null) {
            val c = caption.trim()
            if (c.isNotEmpty()) "💬 $c" else ""
        } else {
            rawText.trim()
        }

        if (text.isNotEmpty()) {
            val inlineImgUrls = mutableSetOf<String>()
            inlineUrlRegex.findAll(text).forEach { match ->
                val cleaned = match.value.trimEnd(')', ',', '.', ';', '!', '?')
                if (isDirectImageUrl(cleaned)) {
                    pushImg(cleaned)
                    inlineImgUrls.add(cleaned)
                }
            }
            if (inlineImgUrls.isNotEmpty()) {
                val filteredTokens = text.split(Regex("(?<=\\s)|(?=\\s+)")).filter { tok ->
                    if (tok.isBlank()) true
                    else {
                        val cleaned = tok.trimEnd(')', ',', '.', ';', '!', '?')
                        !inlineImgUrls.contains(cleaned)
                    }
                }
                text = filteredTokens.joinToString("")
                    .replace(Regex("[ \\t]{2,}"), " ")
                    .replace(Regex("\\n{3,}"), "\n\n")
                    .trim()
                if (text == "💬") text = ""
            }
        }

        if (text.isEmpty() && images.isEmpty()) return null

        return AnnouncementItem(
            id = id,
            text = text,
            images = images,
            author = author?.trim()?.takeIf { it.isNotEmpty() },
            activeUntil = activeUntil,
            timestampMs = timestampMs,
            isFromDiscord = isFromDiscord
        )
    }

    fun merge(
        siteRows: List<AnnouncementRowDto>,
        discordRows: List<DiscordAnnouncementDto>,
        todayIso: String
    ): List<AnnouncementItem> {
        val siteList = siteRows
            .filter { row ->
                !isInternalConfigText(row.text) &&
                    (row.activeUntil.isNullOrBlank() || row.activeUntil >= todayIso)
            }
            .mapNotNull { row ->
                normalize(
                    id = row.id,
                    rawText = row.text,
                    activeUntil = row.activeUntil,
                    timestampMs = parseIsoTimestampMs(row.createdAt),
                    isFromDiscord = false
                )
            }
            .sortedByDescending { it.timestampMs }

        val dcList = discordRows
            .mapNotNull { dn ->
                normalize(
                    id = dn.id,
                    rawText = dn.text,
                    caption = dn.caption,
                    rawImages = dn.images,
                    author = dn.author,
                    activeUntil = null,
                    timestampMs = dn.at,
                    isFromDiscord = true
                )
            }
            .sortedByDescending { it.timestampMs }

        val latestDc = dcList.firstOrNull()
        val newestSiteAt = siteList.maxOfOrNull { it.timestampMs } ?: 0L

        return if (latestDc != null && (siteList.isEmpty() || latestDc.timestampMs >= newestSiteAt)) {
            listOf(latestDc) + siteList
        } else {
            siteList
        }
    }
}
