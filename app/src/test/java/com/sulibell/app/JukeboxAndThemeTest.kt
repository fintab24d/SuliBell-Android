package com.sulibell.app

import com.sulibell.app.data.AppPreferencesState
import com.sulibell.app.data.CachedSchoolBundle
import com.sulibell.app.data.MyLessonEntry
import com.sulibell.app.data.SuliBellThemeId
import com.sulibell.app.domain.BellEventKind
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.domain.JukeboxValidator
import com.sulibell.app.ui.theme.resolveEffectiveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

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

    @Test
    fun scheduleQuickSwitcher_short35AndCustomProduceAccurateSnapshotsAndMuteAlarm() {
        val zone = ZoneId.of("Europe/Budapest")
        val bundle = CachedSchoolBundle()
        // Monday 08:10 -> inside 1st lesson (08:00-08:35 in short_35, 08:00-08:40 in custom)
        val monday0810 = ZonedDateTime.of(LocalDate.of(2026, 12, 14), LocalTime.of(8, 10, 0), zone)
            .toInstant().toEpochMilli()

        val shortPrefs = AppPreferencesState(scheduleOverrideMode = "short_35")
        val shortSnap = BellScheduleEngine.computeSnapshot(monday0810, bundle, emptyMap(), shortPrefs)
        assertEquals(BellPhase.LESSON, shortSnap.phase)
        assertEquals("Kicsengetés: 08:35", shortSnap.nextBellLabel)
        assertEquals(25L * 60L, shortSnap.remainingSeconds)

        val customPrefs = AppPreferencesState(
            scheduleOverrideMode = "custom",
            customStartHourMinute = "08:00",
            customLessonMinutes = 40,
            customBreakMinutes = 10
        )
        val customSnap = BellScheduleEngine.computeSnapshot(monday0810, bundle, emptyMap(), customPrefs)
        assertEquals(BellPhase.LESSON, customSnap.phase)
        assertEquals("Kicsengetés: 08:40", customSnap.nextBellLabel)
        assertEquals(30L * 60L, customSnap.remainingSeconds)

        val nextBellIn = BellScheduleEngine.nextUpcomingBellInForAlarm(monday0810, bundle, emptyMap(), customPrefs)
        assertNotNull(nextBellIn)
        assertEquals(BellEventKind.BELL_IN, nextBellIn?.kind)
        assertEquals("08:50", nextBellIn?.timeText)
    }

    @Test
    fun onlyMyLessons_hidesUnspecifiedSlotsKeepsFreeSlotAndFallsBackWhenEmpty() {
        val zone = ZoneId.of("Europe/Budapest")
        val bundle = CachedSchoolBundle()
        val monday = LocalDate.of(2026, 12, 14)
        val monday1135 = ZonedDateTime.of(monday, LocalTime.of(11, 35, 0), zone).toInstant().toEpochMilli()

        // Default (no personal entries) -> all 7 lessons visible
        val (_, defaultItems) = BellScheduleEngine.buildDayScheduleItems(monday, monday1135, bundle, emptyMap())
        assertEquals(7, defaultItems.size)

        // With personal entries at 1, 2 (lyukasóra), 4 -> 3, 5, 6, 7 are hidden
        val mySchedule = mapOf(
            "1" to mapOf(
                "1" to MyLessonEntry("Matek", "204"),
                "2" to MyLessonEntry("☕ Lyukasóra", ""),
                "4" to MyLessonEntry("Info", "Infó 1")
            )
        )
        val (_, filteredItems) = BellScheduleEngine.buildDayScheduleItems(monday, monday1135, bundle, mySchedule)
        assertEquals(listOf(1, 2, 4), filteredItems.map { it.lesson.position })
        assertTrue(filteredItems[1].isCancelled)

        // 4th lesson ends at 11:30 -> at 11:35 school is already AFTER because 5..7 are hidden!
        val snap = BellScheduleEngine.computeSnapshot(monday1135, bundle, mySchedule)
        assertEquals(BellPhase.AFTER, snap.phase)
    }
}
