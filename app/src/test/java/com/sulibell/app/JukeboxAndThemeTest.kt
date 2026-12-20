package com.sulibell.app

import com.sulibell.app.data.AppPreferencesState
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.domain.JukeboxValidator
import com.sulibell.app.ui.theme.resolveEffectiveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JukeboxAndThemeTest {

    @Test
    fun parseYouTubeId_supportsStandardShortsAndRejectsHttp() {
        assertEquals("rPDhFKvTO7o", JukeboxValidator.parseYouTubeId("https://www.youtube.com/watch?v=rPDhFKvTO7o"))
        assertEquals("NT1wMengxQc", JukeboxValidator.parseYouTubeId("https://youtu.be/NT1wMengxQc?si=abc"))
        assertEquals("HOF3PYjKxm0", JukeboxValidator.parseYouTubeId("https://youtube.com/shorts/HOF3PYjKxm0"))
        assertEquals("1CLqEgTHrDM", JukeboxValidator.parseYouTubeId("https://music.youtube.com/watch?v=1CLqEgTHrDM"))
        assertNull(JukeboxValidator.parseYouTubeId("http://youtube.com/watch?v=rPDhFKvTO7o"))
        assertNull(JukeboxValidator.parseYouTubeId("https://example.com/watch?v=rPDhFKvTO7o"))
    }

    @Test
    fun cleanSongTitle_stripsNoisePreservesFeature() {
        assertEquals(
            "Azahriah – 3korty (feat. DESH)",
            JukeboxValidator.cleanSongTitle("Azahriah – 3korty (feat. DESH) (Official Music Video) [4K]")
        )
        assertEquals(
            "Alan Walker – Faded",
            JukeboxValidator.cleanSongTitle("Alan Walker – Faded | Official Audio")
        )
        assertEquals(
            "Teszt Dal",
            JukeboxValidator.cleanSongTitle("Teszt Dal () [] {} 【】")
        )
    }

    @Test
    fun moderation_rejectsAnonymousAndProfanityAllowsClassNames() {
        assertTrue(JukeboxValidator.validateRequesterName("10.A Dani").isSuccess)
        assertFalse(JukeboxValidator.validateRequesterName("Névtelen").isSuccess)
        assertFalse(JukeboxValidator.validateRequesterName("A").isSuccess)
        assertFalse(JukeboxValidator.isSchoolSafeText("Ez egy f4sz dal"))
        assertTrue(JukeboxValidator.isSchoolSafeText("Wham! - Last Christmas {test}"))
    }

    @Test
    fun resolveEffectiveTheme_handlesChristmasSeasonAndManualOverrides() {
        val dec13 = LocalDate.of(2026, 12, 13)
        val oct10 = LocalDate.of(2026, 10, 10)

        assertEquals(
            SuliBellThemeId.CHRISTMAS,
            resolveEffectiveTheme(AppPreferencesState(themeId = SuliBellThemeId.NEON_DARK, holidayAutoTheme = true), dec13)
        )
        assertEquals(
            SuliBellThemeId.CHRISTMAS_LIGHT,
            resolveEffectiveTheme(AppPreferencesState(themeId = SuliBellThemeId.LIGHT, holidayAutoTheme = true), dec13)
        )
        assertEquals(
            SuliBellThemeId.NEON_DARK,
            resolveEffectiveTheme(AppPreferencesState(themeId = SuliBellThemeId.NEON_DARK, holidayAutoTheme = false), dec13)
        )
        assertEquals(
            SuliBellThemeId.AURORA,
            resolveEffectiveTheme(AppPreferencesState(themeId = SuliBellThemeId.AURORA, holidayAutoTheme = true), dec13)
        )
        assertEquals(
            SuliBellThemeId.NEON_DARK,
            resolveEffectiveTheme(AppPreferencesState(themeId = SuliBellThemeId.NEON_DARK, holidayAutoTheme = true), oct10)
        )
    }
}
