package me.dizzykitty3.androidtoolkitty.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import me.dizzykitty3.androidtoolkitty.utils.SearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VideoSearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VolumeSaveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @Test
    fun volumeSlots_reportSaveResultsAndDoNotPublishRejectedValues() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val viewModel = SettingsViewModel(repository)
                try {
                    val saved = CompletableDeferred<VolumeSaveResult>()
                    viewModel.updateCustomVolume(0, 40, 15) { saved.complete(it) }
                    assertEquals(VolumeSaveResult.SAVED, saved.await())
                    assertEquals(
                        listOf(40, null, null),
                        viewModel.settingsState.first { it.customVolumes[0] == 40 }.customVolumes
                    )

                    val rejected = CompletableDeferred<VolumeSaveResult>()
                    viewModel.updateCustomVolume(1, 41, 15) { rejected.complete(it) }
                    assertEquals(VolumeSaveResult.DUPLICATE, rejected.await())
                    runCurrent()
                    assertEquals(
                        listOf(40, null, null),
                        viewModel.settingsState.value.customVolumes
                    )
                    assertEquals(
                        listOf(40, null, null),
                        repository.settingsFlow.first().customVolumes
                    )
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun updateMethods_persistChangesAndPublishThemThroughSettingsState() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val viewModel = SettingsViewModel(repository)
                val updatedState = async(start = CoroutineStart.UNDISPATCHED) {
                    viewModel.settingsState.first {
                        !it.dynamicColor &&
                                it.searchEngine == SearchEngine.ECOSIA &&
                                it.videoSearchEngine == VideoSearchEngine.BILIBILI &&
                                !it.isShown("card_search")
                    }
                }

                viewModel.toggleDynamicColor(false)
                viewModel.setSearchEngine(SearchEngine.ECOSIA)
                viewModel.setVideoSearchEngine(VideoSearchEngine.BILIBILI)
                viewModel.saveShownState("card_search", false)

                val state = updatedState.await()
                assertFalse(state.dynamicColor)
                assertEquals(SearchEngine.ECOSIA, state.searchEngine)
                assertEquals(VideoSearchEngine.BILIBILI, state.videoSearchEngine)
                assertFalse(state.isShown("card_search"))
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun remainingUpdateMethods_publishSettingsStateAndHonorPrivacyPreference() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val viewModel = SettingsViewModel(repository)
                val wheelItems = "{\"items\":[\"Tea\",\"Coffee\"]}"
                val updatedState = async(start = CoroutineStart.UNDISPATCHED) {
                    viewModel.settingsState.first {
                        it.doNotRememberLastSearch &&
                                it.autoClearClipboard &&
                                it.lastSelectedPlatformIndex == 4 &&
                                it.customVolumes[2] == 35 &&
                                it.latitude == "25.0330" &&
                                it.longitude == "121.5654" &&
                                it.volumeButtonTapCount == 1 &&
                                it.wheelOfFortuneItems == wheelItems
                    }
                }

                viewModel.setDoNotRememberLastSearch(true)
                viewModel.saveSearchHistory(SearchHistory.QUERY, "must not persist")
                viewModel.toggleAutoClearClipboard(true)
                viewModel.updateLastSelectedPlatformIndex(4)
                viewModel.updateCustomVolume(2, 35, 100)
                viewModel.updateLatitude("25.0330")
                viewModel.updateLongitude("121.5654")
                viewModel.increaseVolumeButtonTapCount()
                viewModel.updateWheelOfFortuneItems(wheelItems)

                val state = updatedState.await()
                assertEquals(emptyMap<SearchHistory, List<String>>(), state.searchHistory)
                assertEquals(true, state.autoClearClipboard)
                assertEquals(4, state.lastSelectedPlatformIndex)
                assertEquals(35, state.customVolumes[2])
                assertEquals("25.0330", state.latitude)
                assertEquals("121.5654", state.longitude)
                assertEquals(1, state.volumeButtonTapCount)
                assertEquals(wheelItems, state.wheelOfFortuneItems)
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun settingsState_resubscribingAfterTimeoutLoadsLatestPersistedSettings() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                repository.updateCustomVolume(2, 25, 100)
                val viewModel = SettingsViewModel(repository)
                try {
                    assertEquals(
                        25,
                        viewModel.settingsState.first { it.customVolumes[2] == 25 }.customVolumes[2]
                    )

                    // The first collector has finished; let WhileSubscribed stop its upstream.
                    runCurrent()
                    advanceTimeBy(5_001.milliseconds)
                    runCurrent()

                    repository.updateCustomVolume(2, 70, 100)
                    assertEquals(70, repository.settingsFlow.first().customVolumes[2])
                    runCurrent()
                    assertEquals(25, viewModel.settingsState.value.customVolumes[2])

                    assertEquals(
                        70,
                        viewModel.settingsState.first { it.customVolumes[2] == 70 }.customVolumes[2]
                    )
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun updateWithoutSubscribers_persistsAndIsAvailableToANewViewModel() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
                val repository = SettingsRepository(dataStore)
                val viewModel = SettingsViewModel(repository)
                try {
                    // Never collect settingsState on the writer ViewModel.
                    viewModel.updateCustomVolume(2, 65, 100)
                    viewModel.toggleDynamicColor(false)
                    val persisted = repository.settingsFlow.first {
                        it.customVolumes[2] == 65 && !it.dynamicColor
                    }
                    assertEquals(65, persisted.customVolumes[2])
                    assertFalse(persisted.dynamicColor)
                } finally {
                    viewModel.viewModelScope.cancel()
                }

                val restoredViewModel = SettingsViewModel(SettingsRepository(dataStore))
                try {
                    val restored =
                        restoredViewModel.settingsState.first { it.customVolumes[2] == 65 }
                    assertEquals(65, restored.customVolumes[2])
                    assertFalse(restored.dynamicColor)
                } finally {
                    restoredViewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun settingsState_keepsReceivingUpdatesDuringSubscriptionGracePeriod() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                repository.updateCustomVolume(2, 25, 100)
                val viewModel = SettingsViewModel(repository)
                try {
                    viewModel.settingsState.first { it.customVolumes[2] == 25 }
                    runCurrent()
                    advanceTimeBy(4_999.milliseconds)
                    runCurrent()

                    // No collectors remain, but the five-second grace period is still active.
                    repository.updateCustomVolume(2, 60, 100)
                    runCurrent()
                    assertEquals(60, viewModel.settingsState.value.customVolumes[2])
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun settingsState_keepsUpdatingWhileAnotherSubscriberRemains() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                repository.updateCustomVolume(2, 25, 100)
                val viewModel = SettingsViewModel(repository)
                try {
                    val firstSubscriber = backgroundScope.launch {
                        viewModel.settingsState.collect()
                    }
                    val observedVolumes = mutableListOf<Int?>()
                    val remainingSubscriber = backgroundScope.launch {
                        viewModel.settingsState.collect { observedVolumes.add(it.customVolumes[2]) }
                    }
                    viewModel.settingsState.first { it.customVolumes[2] == 25 }
                    runCurrent()
                    assertEquals(25, observedVolumes.last())

                    firstSubscriber.cancelAndJoin()
                    advanceTimeBy(5_001.milliseconds)
                    runCurrent()
                    repository.updateCustomVolume(2, 80, 100)
                    runCurrent()

                    assertEquals(80, observedVolumes.last())
                    assertEquals(80, viewModel.settingsState.value.customVolumes[2])
                    remainingSubscriber.cancelAndJoin()
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun clearingViewModelStore_stopsSettingsUpdatesEvenWithAnActiveCollector() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                repository.updateCustomVolume(2, 25, 100)
                val viewModel = SettingsViewModel(repository)
                val store = ViewModelStore().apply { put("settings", viewModel) }
                try {
                    val observedVolumes = mutableListOf<Int?>()
                    backgroundScope.launch {
                        viewModel.settingsState.collect { observedVolumes.add(it.customVolumes[2]) }
                    }
                    viewModel.settingsState.first { it.customVolumes[2] == 25 }
                    runCurrent()
                    val observationsBeforeClear = observedVolumes.toList()

                    store.clear()
                    repository.updateCustomVolume(2, 80, 100)
                    runCurrent()

                    assertEquals(80, repository.settingsFlow.first().customVolumes[2])
                    assertEquals(25, viewModel.settingsState.value.customVolumes[2])
                    assertEquals(observationsBeforeClear, observedVolumes)
                } finally {
                    store.clear()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun clearingViewModelStore_cancelsQueuedWritesAndIgnoresLaterUpdates() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                repository.updateCustomVolume(2, 25, 100)
                val viewModel = SettingsViewModel(repository)
                val store = ViewModelStore().apply { put("settings", viewModel) }
                try {
                    // StandardTestDispatcher keeps this write queued until the scheduler runs.
                    viewModel.updateCustomVolume(2, 60, 100)
                    store.clear()
                    runCurrent()
                    assertEquals(25, repository.settingsFlow.first().customVolumes[2])

                    viewModel.updateCustomVolume(2, 90, 100)
                    runCurrent()
                    assertEquals(25, repository.settingsFlow.first().customVolumes[2])
                } finally {
                    store.clear()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun homeCardOrdering_publishesMovesAndResetWithoutChangingOtherSettings() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val defaults = listOf("card_a", "card_b", "card_c")
                repository.saveShownState("card_b", false)
                repository.updateCustomVolume(2, 45, 100)
                val initial = repository.settingsFlow.first()
                val viewModel = SettingsViewModel(repository)
                try {
                    viewModel.moveHomeCard("card_c", -1, defaults)
                    val moved = viewModel.settingsState.first {
                        it.homeCardOrder == listOf("card_c", "card_b", "card_a")
                    }
                    assertEquals(
                        initial.copy(homeCardOrder = listOf("card_c", "card_b", "card_a")),
                        moved
                    )

                    // Keep collecting before reset so the initial empty order cannot satisfy the assertion.
                    val reset = async(start = CoroutineStart.UNDISPATCHED) {
                        viewModel.settingsState.first { it.homeCardOrder.isEmpty() }
                    }
                    viewModel.resetHomeCardOrder()
                    assertEquals(initial, reset.await())
                    assertEquals(initial, repository.settingsFlow.first())
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun queuedVisibilityAndMove_skipTheNewlyHiddenCard() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val viewModel = SettingsViewModel(repository)
                try {
                    // Queue both actions without waiting for a settingsState emission between them.
                    viewModel.saveShownState("card_b", false)
                    viewModel.moveHomeCard("card_c", -1, listOf("card_a", "card_b", "card_c"))

                    val state = viewModel.settingsState.first { it.homeCardOrder.isNotEmpty() }
                    assertEquals(listOf("card_c", "card_b", "card_a"), state.homeCardOrder)
                    assertFalse(state.isShown("card_b"))
                    assertEquals(state, repository.settingsFlow.first())
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun queuedResetAndMove_usesDefaultOrderInsteadOfPreviousCustomOrder() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val file = newPreferencesFile()
                val repository = SettingsRepository(
                    PreferenceDataStoreFactory.create(scope = backgroundScope) { file },
                )
                val defaults = listOf("card_a", "card_b", "card_c", "card_d")
                repository.moveHomeCard("card_d", -1, defaults)
                repository.moveHomeCard("card_d", -1, defaults)
                val viewModel = SettingsViewModel(repository)
                try {
                    viewModel.settingsState.first {
                        it.homeCardOrder == listOf("card_a", "card_d", "card_b", "card_c")
                    }

                    viewModel.resetHomeCardOrder()
                    viewModel.moveHomeCard("card_b", -1, defaults)
                    // This unrelated write serves as a completion marker for the queued actions.
                    viewModel.updateCustomVolume(2, 37, 100)

                    val state = viewModel.settingsState.first { it.customVolumes[2] == 37 }
                    assertEquals(
                        listOf("card_b", "card_a", "card_c", "card_d"),
                        state.homeCardOrder
                    )
                    assertEquals(state, repository.settingsFlow.first())
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun volumeSave_ioFailureReportsOnceAndLaterSaveCanRecover() {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                var failWrites = true
                val dataStore = object : DataStore<Preferences> {
                    override val data = MutableStateFlow(emptyPreferences())
                    override suspend fun updateData(
                        transform: suspend (Preferences) -> Preferences,
                    ): Preferences {
                        if (failWrites) throw IOException("Disk write failed")
                        return transform(data.value).also { data.value = it }
                    }
                }
                val viewModel = SettingsViewModel(SettingsRepository(dataStore))
                val results = mutableListOf<VolumeSaveResult>()
                try {
                    viewModel.updateCustomVolume(0, 40, 15) { results.add(it) }
                    runCurrent()
                    assertEquals(listOf(VolumeSaveResult.FAILED), results)
                    assertEquals(UserSettings.default(), viewModel.persistedSettings.first())

                    failWrites = false
                    viewModel.updateCustomVolume(0, 40, 15) { results.add(it) }
                    runCurrent()
                    assertEquals(listOf(VolumeSaveResult.FAILED, VolumeSaveResult.SAVED), results)
                    assertEquals(
                        listOf(40, null, null),
                        viewModel.persistedSettings.first().customVolumes
                    )

                    viewModel.updateCustomVolume(3, 60, 15) { results.add(it) }
                    runCurrent()
                    assertEquals(
                        listOf(
                            VolumeSaveResult.FAILED,
                            VolumeSaveResult.SAVED,
                            VolumeSaveResult.INVALID
                        ),
                        results,
                    )
                    assertEquals(
                        listOf(40, null, null),
                        viewModel.persistedSettings.first().customVolumes
                    )
                } finally {
                    viewModel.viewModelScope.cancel()
                }
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun newPreferencesFile(): File =
        File.createTempFile("toolkitty-view-model-", ".preferences_pb").apply {
            delete()
            deleteOnExit()
        }
}
