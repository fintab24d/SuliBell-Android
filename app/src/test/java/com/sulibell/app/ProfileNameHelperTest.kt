package com.sulibell.app

import com.sulibell.app.data.PlayerProfileDirectoryRow
import com.sulibell.app.domain.normalizePlayerNameKey
import com.sulibell.app.domain.rankProfileSuggestions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileNameHelperTest {

    private fun entry(id: String, name: String) = PlayerProfileDirectoryRow(
        playerId = id,
        playerName = name,
        hasPin = true
    )

    @Test
    fun normalizeStripsHungarianAccentsAndCollapsesSpaces() {
        assertEquals("10.a kis peter", normalizePlayerNameKey("  10.A   Kis   Péter  "))
    }

    @Test
    fun rankMatchesAccentInsensitivePrefixAndSubsequence() {
        val list = listOf(
            entry("1", "10.A Kis Péter"),
            entry("2", "11.D Finta Benjámin"),
            entry("3", "10.B Kovács Anna"),
            entry("4", "Kis Pál"),
            entry("5", "10.a kis peter") // duplicate by normalized key
        )

        val exactAndWord = rankProfileSuggestions("kis peter", list, 5)
        assertTrue(exactAndWord.isNotEmpty())
        assertEquals("10.A Kis Péter", exactAndWord.first().playerName)

        val subseq = rankProfileSuggestions("kisp", list, 5)
        assertTrue(subseq.any { it.playerName == "10.A Kis Péter" })

        val dedup = rankProfileSuggestions("kis", list, 5)
        assertEquals(2, dedup.size)
        assertEquals("Kis Pál", dedup.first().playerName)
    }

    @Test
    fun rankRespectsLimitAndBlankQuery() {
        val list = (1..8).map { entry("$it", "10.A Diák $it") }
        assertTrue(rankProfileSuggestions("   ", list, 5).isEmpty())
        assertEquals(5, rankProfileSuggestions("diak", list, 5).size)
    }
}
