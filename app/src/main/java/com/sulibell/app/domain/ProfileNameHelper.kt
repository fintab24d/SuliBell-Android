package com.sulibell.app.domain

import com.sulibell.app.data.PlayerProfileDirectoryRow
import java.text.Normalizer
import java.util.Locale

private val DIACRITICS_REGEX = Regex("[\\u0300-\\u036f]")
private val WHITESPACE_REGEX = Regex("\\s+")
private val WORD_SPLIT_REGEX = Regex("[\\s./-]+")

/**
 * Normalizálja a játékosnevet kereséshez és egyediség-ellenőrzéshez:
 * kisbetűsítés, magyar ékezetek eltávolítása, többszörös szóközök összevonása.
 */
fun normalizePlayerNameKey(name: String): String {
    val trimmed = name.trim().lowercase(Locale.forLanguageTag("hu"))
    val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
    return decomposed
        .replace(DIACRITICS_REGEX, "")
        .replace(WHITESPACE_REGEX, " ")
}

private fun isSubsequence(needle: String, haystack: String): Boolean {
    var j = 0
    var i = 0
    while (i < haystack.length && j < needle.length) {
        if (haystack[i] == needle[j]) j++
        i++
    }
    return j == needle.length
}

/**
 * Hasonlóság szerint rangsorolja a már létező játékosneveket PIN-es belépésnél
 * (a böngészős rankProfileSuggestions logikájával megegyezően).
 */
fun rankProfileSuggestions(
    query: String,
    entries: List<PlayerProfileDirectoryRow>,
    limit: Int = 5
): List<PlayerProfileDirectoryRow> {
    val q = normalizePlayerNameKey(query)
    if (q.isEmpty()) return emptyList()

    val qTokens = q.split(' ').filter { it.isNotEmpty() }
    val qCompact = q.replace(" ", "")
    val seen = HashSet<String>()

    data class Scored(val row: PlayerProfileDirectoryRow, val score: Int, val lenDiff: Int)

    val scored = ArrayList<Scored>()
    for (entry in entries) {
        val clean = entry.playerName.trim()
        val key = normalizePlayerNameKey(clean)
        if (clean.isEmpty() || key.isEmpty() || !seen.add(key)) continue

        val score = when {
            key == q -> 100
            key.startsWith(q) -> 85
            key.split(WORD_SPLIT_REGEX).any { it.isNotEmpty() && it.startsWith(q) } -> 75
            key.contains(q) -> 60
            qTokens.size > 1 && qTokens.all { key.contains(it) } -> 50
            q.length >= 2 && isSubsequence(qCompact, key.replace(" ", "")) -> 30
            else -> 0
        }

        if (score > 0) {
            scored.add(
                Scored(
                    row = entry.copy(playerName = clean),
                    score = score,
                    lenDiff = kotlin.math.abs(key.length - q.length)
                )
            )
        }
    }

    val huCollator = java.text.Collator.getInstance(Locale.forLanguageTag("hu"))
    return scored
        .sortedWith { a, b ->
            val cmpScore = b.score.compareTo(a.score)
            if (cmpScore != 0) return@sortedWith cmpScore
            val cmpLen = a.lenDiff.compareTo(b.lenDiff)
            if (cmpLen != 0) return@sortedWith cmpLen
            huCollator.compare(a.row.playerName, b.row.playerName)
        }
        .take(limit)
        .map { it.row }
}
