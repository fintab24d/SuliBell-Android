package com.sulibell.app

import com.sulibell.app.data.AnnouncementRowDto
import com.sulibell.app.domain.AnnouncementMerger
import com.sulibell.app.domain.RadioCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioAndUpdateTest {

    @Test
    fun radioCatalogMatchesWebCountsAndCustomTracks() {
        assertEquals(18, RadioCatalog.CORE_RADIO_TRACKS.size)
        assertEquals(68, RadioCatalog.ROTATING_RADIO_TRACKS.size)
        assertEquals(86, RadioCatalog.DEFAULT_RADIO_TRACKS.size)
        assertEquals(3, RadioCatalog.XMAS_RADIO_TRACKS.size)

        val customAnn = listOf(
            AnnouncementRowDto(
                id = "1",
                text = """__RADIO__:[{"title":"Saját dal","ytId":"abcDEF12345","artist":"Diák"},{"title":"Dupla","ytId":"rPDhFKvTO7o"}]"""
            )
        )
        val catalog = RadioCatalog.buildCatalog(isChristmas = false, announcements = customAnn)
        assertEquals(87, catalog.size)
        assertTrue(RadioCatalog.isTrackInRadio("abcDEF12345", customAnn))
        assertTrue(RadioCatalog.isTrackInRadio("rPDhFKvTO7o", emptyList()))
        assertFalse(RadioCatalog.isTrackInRadio("notInList12", customAnn))
    }

    @Test
    fun updateBannerHelpersDetectVersionsAndUpdateText() {
        assertTrue(AnnouncementMerger.isVersionOlder("1.0.0", "1.1.0"))
        assertFalse(AnnouncementMerger.isVersionOlder("1.1.0", "1.1.0"))
        assertFalse(AnnouncementMerger.isVersionOlder("1.2.0", "1.1.0"))

        assertTrue(AnnouncementMerger.isUpdateRelatedBannerText("Új frissítés érhető el! Töltsd le az új verziót."))
        assertTrue(AnnouncementMerger.isUpdateRelatedBannerText("Elérhető a sulibell.apk"))
        assertFalse(AnnouncementMerger.isUpdateRelatedBannerText("Holnap rövidített órák lesznek!"))
    }
}
