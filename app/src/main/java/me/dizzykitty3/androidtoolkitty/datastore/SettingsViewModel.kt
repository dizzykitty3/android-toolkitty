package me.dizzykitty3.androidtoolkitty.datastore

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.dizzykitty3.androidtoolkitty.utils.SearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VideoSearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VolumeSaveResult
import me.dizzykitty3.androidtoolkitty.utils.SearchTarget
import java.io.IOException
import javax.inject.Inject

val LocalSettingsViewModel = staticCompositionLocalOf<SettingsViewModel> {
    error("No SettingsViewModel provided")
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository
) : ViewModel() {

    val persistedSettings = repository.settingsFlow

    val settingsState = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings.default()
    )

    private fun updateSettings(update: suspend SettingsRepository.() -> Unit) {
        viewModelScope.launch { repository.update() }
    }

    fun dismissAppsStorageTip() {
        updateSettings { dismissAppsStorageTip() }
    }

    fun setAppsFilter(filter: Int) {
        updateSettings { setAppsFilter(filter) }
    }

    fun setAppsSort(sort: String) {
        updateSettings { setAppsSort(sort) }
    }

    fun saveShownState(itemKey: String, isShown: Boolean) {
        updateSettings { saveShownState(itemKey, isShown) }
    }

    fun moveHomeCard(key: String, offset: Int, defaultOrder: List<String>) {
        updateSettings { moveHomeCard(key, offset, defaultOrder) }
    }

    fun resetHomeCardOrder() {
        updateSettings { resetHomeCardOrder() }
    }

    fun toggleDynamicColor(enabled: Boolean) {
        updateSettings { toggleDynamicColor(enabled) }
    }

    fun toggleAutoClearClipboard(enabled: Boolean) {
        updateSettings { toggleAutoClearClipboard(enabled) }
    }

    fun setUseGooglePlay(enabled: Boolean) {
        updateSettings { setUseGooglePlay(enabled) }
    }

    fun setSearchCategory(category: SearchHistory) = updateSettings { setSearchCategory(category) }

    fun selectSearchTarget(target: SearchTarget) = updateSettings { selectSearchTarget(target) }

    fun addSearchEngine(name: String, template: String) = updateSettings { addSearchEngine(name, template) }

    fun removeSearchEngine(id: String) = updateSettings { removeSearchEngine(id) }

    fun setSearchEngine(engine: SearchEngine) {
        updateSettings { setSearchEngine(engine) }
    }

    fun setVideoSearchEngine(engine: VideoSearchEngine) {
        updateSettings { setVideoSearchEngine(engine) }
    }

    fun setDoNotRememberLastSearch(enabled: Boolean) {
        updateSettings { setDoNotRememberLastSearch(enabled) }
    }

    fun updateLastSelectedPlatformIndex(index: Int) {
        updateSettings { updateLastSelectedPlatformIndex(index) }
    }

    fun saveSearchHistory(entry: SearchHistory, value: String) {
        updateSettings { saveSearchHistory(entry, value) }
    }

    fun updateLatitude(latitude: String) {
        updateSettings { updateLatitude(latitude) }
    }

    fun updateLongitude(longitude: String) {
        updateSettings { updateLongitude(longitude) }
    }

    fun updateCustomVolume(
        slot: Int,
        value: Int,
        maxVolume: Int,
        onResult: (VolumeSaveResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = try {
                repository.updateCustomVolume(slot, value, maxVolume)
            } catch (_: IOException) {
                VolumeSaveResult.FAILED
            }
            onResult(result)
        }
    }

    fun removeCustomVolume(slot: Int, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val removed = try {
                repository.removeCustomVolume(slot)
                true
            } catch (_: IOException) {
                false
            }
            onResult(removed)
        }
    }

    fun increaseVolumeButtonTapCount() {
        updateSettings { increaseVolumeButtonTapCount() }
    }

    fun updateWheelOfFortuneItems(items: String) {
        updateSettings { updateWheelOfFortuneItems(items) }
    }
}
