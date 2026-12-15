package me.dizzykitty3.androidtoolkitty.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import me.dizzykitty3.androidtoolkitty.utils.SearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VideoSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import me.dizzykitty3.androidtoolkitty.utils.SearchTarget
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SettingsRepositoryTest {

    @Test
    fun appStore_defaultsToGooglePlayAndPersistsSelection() = runTest {
        val file = newPreferencesFile()
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val repository = SettingsRepository(store)

        assertEquals(true, repository.settingsFlow.first().useGooglePlay)
        repository.setUseGooglePlay(false)
        assertEquals(false, SettingsRepository(store).settingsFlow.first().useGooglePlay)
        repository.setUseGooglePlay(true)
        assertEquals(true, repository.settingsFlow.first().useGooglePlay)
    }


    @Test
    fun homeCardOrder_movesUseLatestVisibilityAfterHidingAndShowingNeighbours() = runTest {
        val file = newPreferencesFile()
        val repository =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val defaults = listOf("card_a", "card_b", "card_c", "card_d")

        repository.moveHomeCard("card_d", -1, defaults)
        assertEquals(
            listOf("card_a", "card_b", "card_d", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )

        repository.saveShownState("card_b", false)
        repository.moveHomeCard("card_d", -1, defaults)
        assertEquals(
            listOf("card_d", "card_b", "card_a", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )

        repository.saveShownState("card_b", true)
        repository.moveHomeCard("card_d", 1, defaults)
        assertEquals(
            listOf("card_b", "card_d", "card_a", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )

        repository.saveShownState("card_d", false)
        repository.moveHomeCard("card_d", 1, defaults)
        assertEquals(
            listOf("card_b", "card_d", "card_a", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )
    }

    @Test
    fun homeCardOrder_hidingAllAndShowingAllPreservesCustomOrder() = runTest {
        val file = newPreferencesFile()
        val repository =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val defaults = listOf("card_a", "card_b", "card_c")
        repository.moveHomeCard("card_c", -1, defaults)
        val expectedOrder = listOf("card_a", "card_c", "card_b")

        defaults.map { key -> launch { repository.saveShownState(key, false) } }.joinAll()
        val hidden = repository.settingsFlow.first()
        assertEquals(expectedOrder, hidden.homeCardOrder)
        assertEquals(emptyList<String>(), hidden.homeCardOrder.filter { hidden.isShown(it) })

        defaults.map { key -> launch { repository.saveShownState(key, true) } }.joinAll()
        val shown = repository.settingsFlow.first()
        assertEquals(expectedOrder, shown.homeCardOrder)
        assertEquals(expectedOrder, shown.homeCardOrder.filter { shown.isShown(it) })
    }

    @Test
    fun homeCardOrder_movingRepairsLegacyOrderAndIncludesNewCards() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val orderKey = stringPreferencesKey("home_card_order")
        dataStore.edit {
            it[orderKey] = "removed_card,card_c,card_c,,card_a"
        }
        val repository = SettingsRepository(dataStore)
        val defaults = listOf("card_a", "card_b", "card_c", "card_new")
        repository.saveShownState("card_b", false)
        repository.updateCustomVolume(2, 45, 100)

        repository.moveHomeCard("card_new", -1, defaults)

        val expected = listOf("card_c", "card_new", "card_b", "card_a")
        val settings = repository.settingsFlow.first()
        assertEquals(expected, settings.homeCardOrder)
        assertEquals(expected.joinToString(","), dataStore.data.first()[orderKey])
        assertFalse(settings.isShown("card_b"))
        assertEquals(45, settings.customVolumes[2])

        // A second move must use the repaired stored order, not the old or default order.
        repository.moveHomeCard("card_new", -1, defaults)
        assertEquals(
            listOf("card_new", "card_c", "card_b", "card_a"),
            repository.settingsFlow.first().homeCardOrder
        )
    }

    @Test
    fun homeCardOrder_skipsConsecutiveHiddenCardsInBothDirections() = runTest {
        val file = newPreferencesFile()
        val repository =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val defaults = listOf("card_a", "card_b", "card_c", "card_d", "card_e")
        repository.saveShownState("card_b", false)
        repository.saveShownState("card_c", false)

        repository.moveHomeCard("card_a", 1, defaults)
        val moved = repository.settingsFlow.first()
        assertEquals(listOf("card_d", "card_b", "card_c", "card_a", "card_e"), moved.homeCardOrder)
        assertEquals(
            listOf("card_d", "card_a", "card_e"),
            moved.homeCardOrder.filter { moved.isShown(it) })

        repository.moveHomeCard("card_a", -1, defaults)
        assertEquals(defaults, repository.settingsFlow.first().homeCardOrder)

        repository.moveHomeCard("card_d", -1, defaults)
        repository.saveShownState("card_b", true)
        repository.saveShownState("card_c", true)
        val restored = repository.settingsFlow.first()
        assertEquals(
            listOf("card_d", "card_b", "card_c", "card_a", "card_e"),
            restored.homeCardOrder.filter { restored.isShown(it) })
    }

    @Test
    fun homeCardOrder_movesBetweenVisibleNeighboursAndKeepsHiddenSlots() = runTest {
        val file = newPreferencesFile()
        val repository =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val defaults = listOf("card_a", "card_b", "card_c", "card_d")
        repository.saveShownState("card_b", false)
        repository.saveShownState("card_d", false)

        repository.moveHomeCard("card_c", -1, defaults)
        assertEquals(
            listOf("card_c", "card_b", "card_a", "card_d"),
            repository.settingsFlow.first().homeCardOrder
        )
        repository.moveHomeCard("card_a", 1, defaults)
        repository.moveHomeCard("card_b", -1, defaults)
        assertEquals(
            listOf("card_c", "card_b", "card_a", "card_d"),
            repository.settingsFlow.first().homeCardOrder
        )

        repository.moveHomeCard("card_c", 1, defaults)
        assertEquals(defaults, repository.settingsFlow.first().homeCardOrder)
        assertFalse(repository.settingsFlow.first().isShown("card_b"))
        assertFalse(repository.settingsFlow.first().isShown("card_d"))

        repository.saveShownState("card_a", false)
        repository.moveHomeCard("card_c", -1, defaults)
        assertEquals(defaults, repository.settingsFlow.first().homeCardOrder)
        repository.saveShownState("card_c", false)
        repository.moveHomeCard("card_c", 1, defaults)
        assertEquals(defaults, repository.settingsFlow.first().homeCardOrder)
    }

    @Test
    fun homeCardOrder_movesAtomicallyAndResetPreservesVisibility() = runTest {
        val file = newPreferencesFile()
        val repository =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        val defaults = listOf("card_a", "card_b", "card_c", "card_d")
        List(3) { launch { repository.moveHomeCard("card_d", -1, defaults) } }.joinAll()
        assertEquals(
            listOf("card_d", "card_a", "card_b", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )
        repository.moveHomeCard("card_d", -1, defaults)
        repository.moveHomeCard("missing", 1, defaults)
        repository.moveHomeCard("card_d", 2, defaults)
        assertEquals(
            listOf("card_d", "card_a", "card_b", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )
        repository.moveHomeCard("card_d", 1, defaults)
        assertEquals(
            listOf("card_a", "card_d", "card_b", "card_c"),
            repository.settingsFlow.first().homeCardOrder
        )

        repository.saveShownState("card_d", false)
        repository.resetHomeCardOrder()
        assertEquals(emptyList<String>(), repository.settingsFlow.first().homeCardOrder)
        assertFalse(repository.settingsFlow.first().isShown("card_d"))
    }

    @Test
    fun settingsFlow_returnsDefaultsForANewDataStore() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        assertEquals(UserSettings.default(), repository.settingsFlow.first())
    }

    @Test
    fun updates_arePersistedAndExposedBySettingsFlow() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        repository.toggleDynamicColor(false)
        repository.setSearchEngine(SearchEngine.ECOSIA)
        repository.setVideoSearchEngine(VideoSearchEngine.BILIBILI)
        repository.saveShownState("card_search", false)
        repository.updateCustomVolume(2, 42, 100)
        repository.increaseVolumeButtonTapCount()
        repository.increaseVolumeButtonTapCount()

        val settings = repository.settingsFlow.first { it.customVolumes[2] == 42 }
        assertFalse(settings.dynamicColor)
        assertEquals(SearchEngine.ECOSIA, settings.searchEngine)
        assertEquals(VideoSearchEngine.BILIBILI, settings.videoSearchEngine)
        assertFalse(settings.isShown("card_search"))
        assertEquals(2, settings.volumeButtonTapCount)
    }

    @Test
    fun doNotRememberLastSearch_removesAndPreventsSavingTypingContents() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        repository.saveSearchHistory(SearchHistory.QUERY, "first search")
        repository.setDoNotRememberLastSearch(true)
        repository.saveSearchHistory(SearchHistory.QUERY, "must not persist")

        val settings = repository.settingsFlow.first { it.doNotRememberLastSearch }
        assertEquals(emptyMap<SearchHistory, List<String>>(), settings.searchHistory)
        assertNull(settings.customVolumes[2])
    }

    @Test
    fun invalidStoredValues_fallBackToDefaultsAndIgnoreUnrecognizedShownStateKeys() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val repository = SettingsRepository(dataStore)

        dataStore.edit { preferences ->
            preferences[stringPreferencesKey("search_engine")] = "UNKNOWN"
            preferences[stringPreferencesKey("video_search_engine")] = "VIMEO"
            preferences[intPreferencesKey("custom_volume")] = Int.MIN_VALUE
            preferences[booleanPreferencesKey("card_search")] = false
            preferences[booleanPreferencesKey("setting_theme")] = true
            preferences[booleanPreferencesKey("other_key")] = false
        }

        val settings = repository.settingsFlow.first()
        assertEquals(UserSettings.default().searchEngine, settings.searchEngine)
        assertEquals(UserSettings.default().videoSearchEngine, settings.videoSearchEngine)
        assertNull(settings.customVolumes[2])
        assertFalse(settings.isShown("card_search"))
        assertEquals(
            mapOf("card_search" to false, "setting_theme" to true),
            settings.shownItemStates,
        )
    }

    @Test
    fun saveShownState_keepsRecognizedKeysAndFiltersUnrelatedKeys() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        repository.saveShownState("setting_vpn", false)
        repository.saveShownState("unrelated_key", false)

        val settings = repository.settingsFlow.first { !it.isShown("setting_vpn") }
        assertFalse(settings.isShown("setting_vpn"))
        assertEquals(mapOf("setting_vpn" to false), settings.shownItemStates)
        assertEquals(true, settings.isShown("unrelated_key"))
    }

    @Test
    fun searchSelection_usesOneDefaultAndAllowsUnvalidatedTemplates() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )
        repository.setSearchCategory(SearchHistory.PROFILE)
        val video = SearchTarget.Video(VideoSearchEngine.BILIBILI)
        repository.selectSearchTarget(video)
        repository.addSearchEngine("Test", "not a url")
        val state = repository.settingsFlow.first()
        assertEquals(SearchHistory.PROFILE, state.searchCategory)
        assertEquals(video, state.defaultEngine)
        val engine = state.customEngines.single()
        assertEquals("not a url", engine.template)
        repository.selectSearchTarget(engine)
        assertEquals(engine, repository.settingsFlow.first().defaultEngine)
        repository.removeSearchEngine(engine.id)
        val updated = repository.settingsFlow.first()
        assertTrue(updated.customEngines.isEmpty())
        assertEquals(SearchTarget.Web(SearchEngine.GOOGLE), updated.defaultEngine)
    }

    @Test
    fun searchHistory_isPersistedWhenRememberingIsEnabled() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        repository.saveSearchHistory(SearchHistory.QUERY, "first")
        repository.saveSearchHistory(SearchHistory.WEBPAGE, "https://example.com")
        repository.saveSearchHistory(SearchHistory.QUERY, "second")
        repository.saveSearchHistory(SearchHistory.QUERY, "first")

        assertEquals(
            mapOf(
                SearchHistory.QUERY to listOf("first", "second"),
                SearchHistory.WEBPAGE to listOf("https://example.com"),
            ),
            repository.settingsFlow.first().searchHistory,
        )
    }

    @Test
    fun reEnablingSearchHistory_allowsRecordsToBeSavedAgain() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )

        repository.setDoNotRememberLastSearch(true)
        repository.setDoNotRememberLastSearch(false)
        repository.saveSearchHistory(SearchHistory.QUERY, "remember again")
        repository.toggleAutoClearClipboard(true)

        val settings = repository.settingsFlow.first { it.searchHistory[SearchHistory.QUERY] == listOf("remember again") }
        assertFalse(settings.doNotRememberLastSearch)
        assertEquals(listOf("remember again"), settings.searchHistory[SearchHistory.QUERY])
        assertEquals(true, settings.autoClearClipboard)
    }

    @Test
    fun remainingUserInputs_arePersistedWithoutAffectingOtherSettings() = runTest {
        val file = newPreferencesFile()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )
        val wheelItems = "{\"items\":[\"Tea\",\"Coffee\"]}"

        repository.updateLastSelectedPlatformIndex(4)
        repository.updateLatitude("25.0330")
        repository.updateLongitude("121.5654")
        repository.updateWheelOfFortuneItems(wheelItems)

        val settings = repository.settingsFlow.first { it.wheelOfFortuneItems == wheelItems }
        assertEquals(4, settings.lastSelectedPlatformIndex)
        assertEquals("25.0330", settings.latitude)
        assertEquals("121.5654", settings.longitude)
        assertEquals(wheelItems, settings.wheelOfFortuneItems)
    }

    @Test
    fun concurrentTapCountUpdates_preserveEveryIncrementAndExistingSettings() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val repository = SettingsRepository(dataStore)
        dataStore.edit { preferences ->
            preferences[intPreferencesKey("have_tapped_volume_button")] = 7
        }
        repository.saveSearchHistory(SearchHistory.QUERY, "keep this search")

        List(100) {
            launch { repository.increaseVolumeButtonTapCount() }
        }.joinAll()

        val settings = repository.settingsFlow.first()
        assertEquals(107, settings.volumeButtonTapCount)
        assertEquals(listOf("keep this search"), settings.searchHistory[SearchHistory.QUERY])
    }

    @Test
    fun settings_surviveClosingAndReopeningTheDataStore() = runTest {
        val file = newPreferencesFile()
        val writerJob = Job()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(
                scope = CoroutineScope(coroutineContext + writerJob),
            ) { file },
        )
        val expected = UserSettings.default().copy(
            searchEngine = SearchEngine.ECOSIA,
            searchHistory = mapOf(SearchHistory.QUERY to listOf("saved search")),
            customVolumes = listOf(null, null, 42),
            shownItemStates = mapOf("card_search" to false),
            homeCardOrder = listOf("card_maps", "card_search"),
        )
        try {
            repository.setSearchEngine(SearchEngine.ECOSIA)
            repository.saveSearchHistory(SearchHistory.QUERY, "saved search")
            repository.updateCustomVolume(2, 42, 100)
            repository.moveHomeCard("card_maps", -1, listOf("card_search", "card_maps"))
            repository.saveShownState("card_search", false)
        } finally {
            writerJob.cancelAndJoin()
        }

        val reopened = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )
        assertEquals(expected, reopened.settingsFlow.first())
    }

    @Test
    fun disabledSearchHistory_staysClearedAfterReopeningTheDataStore() = runTest {
        val file = newPreferencesFile()
        val writerJob = Job()
        val repository = SettingsRepository(
            PreferenceDataStoreFactory.create(
                scope = CoroutineScope(coroutineContext + writerJob),
            ) { file },
        )
        try {
            SearchHistory.entries.forEach { repository.saveSearchHistory(it, "private record") }
            repository.setDoNotRememberLastSearch(true)
            repository.saveSearchHistory(SearchHistory.QUERY, "must not survive restart")
        } finally {
            writerJob.cancelAndJoin()
        }

        val reopened = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )
        assertEquals(
            UserSettings.default().copy(doNotRememberLastSearch = true),
            reopened.settingsFlow.first(),
        )
    }

    @Test
    fun concurrentSearchUpdates_doNotRetainTextWhenPrivacyIsEnabled() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val repository = SettingsRepository(dataStore)
        repository.saveSearchHistory(SearchHistory.QUERY, "previous search")
        repository.updateLatitude("25.0330")

        val writersBefore = List(10) { index ->
            launch { repository.saveSearchHistory(SearchHistory.QUERY, "before $index") }
        }
        val enablePrivacy = launch { repository.setDoNotRememberLastSearch(true) }
        val writersAfter = List(10) { index ->
            launch { repository.saveSearchHistory(SearchHistory.QUERY, "after $index") }
        }
        (writersBefore + enablePrivacy + writersAfter).joinAll()

        val settings = repository.settingsFlow.first()
        assertEquals(true, settings.doNotRememberLastSearch)
        assertEquals(emptyMap<SearchHistory, List<String>>(), settings.searchHistory)
        assertEquals("25.0330", settings.latitude)
        assertNull(dataStore.data.first()[SearchHistory.QUERY.listKey])
    }

    @Test
    fun resetHomeCardOrder_staysResetAfterReopeningAndPreservesOtherSettings() = runTest {
        val file = newPreferencesFile()
        val writerJob = Job()
        val dataStore = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(coroutineContext + writerJob),
        ) { file }
        val repository = SettingsRepository(dataStore)
        val expected = UserSettings.default().copy(
            shownItemStates = mapOf("card_b" to false),
            customVolumes = listOf(null, null, 45),
        )
        try {
            repository.saveShownState("card_b", false)
            repository.updateCustomVolume(2, 45, 100)
            repository.moveHomeCard("card_c", -1, listOf("card_a", "card_b", "card_c"))
            assertEquals(
                listOf("card_c", "card_b", "card_a"),
                repository.settingsFlow.first().homeCardOrder
            )

            repository.resetHomeCardOrder()
            assertNull(dataStore.data.first()[stringPreferencesKey("home_card_order")])
        } finally {
            writerJob.cancelAndJoin()
        }

        val reopened = SettingsRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
        )
        val restored = reopened.settingsFlow.first()
        assertEquals(expected, restored)
        assertEquals(
            listOf("card_a", "card_b", "card_c"),
            normalizedHomeCardOrder(restored.homeCardOrder, listOf("card_a", "card_b", "card_c")),
        )
    }

    @Test
    fun shownStates_ignoreRecognizedPrefixesWithNonBooleanValues() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        dataStore.edit {
            it[stringPreferencesKey("card_search")] = "false"
            it[intPreferencesKey("setting_vpn")] = 0
            it[booleanPreferencesKey("card_maps")] = false
            it[booleanPreferencesKey("setting_wifi")] = true
        }

        val settings = SettingsRepository(dataStore).settingsFlow.first()
        assertEquals(mapOf("card_maps" to false, "setting_wifi" to true), settings.shownItemStates)
        assertEquals(true, settings.isShown("card_search"))
        assertFalse(settings.isShown("setting_vpn"))
    }

    @Test
    fun homeCardOrder_invalidMovesDoNotCreatePersistedOrder() = runTest {
        val file = newPreferencesFile()
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val repository = SettingsRepository(dataStore)
        val defaults = listOf("card_a", "card_b")
        val orderKey = stringPreferencesKey("home_card_order")
        val moves = listOf(
            "card_a" to -1, "card_b" to 1, "missing" to 1,
            "card_a" to 0, "card_a" to Int.MIN_VALUE, "card_a" to Int.MAX_VALUE
        )
        for ((key, offset) in moves) {
            repository.moveHomeCard(key, offset, defaults)
            assertNull("Move $key by $offset", dataStore.data.first()[orderKey])
        }
        repository.moveHomeCard("card_a", 1, emptyList())
        assertNull(dataStore.data.first()[orderKey])
        assertEquals(UserSettings.default(), repository.settingsFlow.first())
    }

    private fun newPreferencesFile(): File =
        File.createTempFile("toolkitty-settings-", ".preferences_pb").apply {
            delete()
            deleteOnExit()
        }
}
