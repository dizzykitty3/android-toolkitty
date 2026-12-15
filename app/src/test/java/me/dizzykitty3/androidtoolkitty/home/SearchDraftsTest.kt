package me.dizzykitty3.androidtoolkitty.home

import me.dizzykitty3.androidtoolkitty.datastore.SearchHistory.*
import me.dizzykitty3.androidtoolkitty.ui.home.HTTP
import me.dizzykitty3.androidtoolkitty.ui.home.selectedSite
import me.dizzykitty3.androidtoolkitty.ui.home.sitePlatforms
import me.dizzykitty3.androidtoolkitty.utils.URLUtils.Platform
import org.junit.Assert.*
import org.junit.Test

class SearchDraftsTest {
    @Test
    fun drafts_areIndependentAndLimitedToSession() {
        val drafts = SearchDrafts()
        drafts.update(QUERY, "a b")
        drafts.update(WEBPAGE, "http://intranet/a?q=b")
        drafts.update(PROFILE, "user")
        drafts.update(APPS, "example.app")
        assertEquals(HTTP, drafts.scheme)
        assertEquals("intranet/a?q=b", drafts.inputs[WEBPAGE])
        assertTrue(drafts.explicitAddress)
        drafts.update(WEBPAGE, "")
        assertFalse(drafts.explicitAddress)
        assertEquals("a b", drafts.inputs[QUERY])
        assertEquals("user", drafts.inputs[PROFILE])
        assertEquals("example.app", drafts.inputs[APPS])
        assertTrue(SearchDrafts().inputs.isEmpty())
    }

    @Test
    fun siteMenu_keepsStoredOrdinalsAndExcludesVideoSearch() {
        assertFalse(Platform.YOUTUBE_SEARCH in sitePlatforms)
        assertFalse(Platform.BILIBILI_SEARCH in sitePlatforms)
        sitePlatforms.forEach { assertEquals(it, selectedSite(it.ordinal)) }
        assertTrue(selectedSite(Platform.YOUTUBE_SEARCH.ordinal) in sitePlatforms)
    }
}
