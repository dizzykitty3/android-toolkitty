package me.dizzykitty3.androidtoolkitty.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.dizzykitty3.androidtoolkitty.utils.SearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VideoSearchEngine
import me.dizzykitty3.androidtoolkitty.utils.VolumeSaveResult
import me.dizzykitty3.androidtoolkitty.utils.validateVolumeSlot
import me.dizzykitty3.androidtoolkitty.S_ABOUT_PHONE
import me.dizzykitty3.androidtoolkitty.S_SEARCH_SETTINGS
import me.dizzykitty3.androidtoolkitty.S_DISPLAY
import me.dizzykitty3.androidtoolkitty.S_SOUND
import me.dizzykitty3.androidtoolkitty.utils.SearchTarget
import java.util.UUID
import javax.inject.Inject

@Serializable
data class WheelOfFortuneItems(val items: List<String>)

private fun Preferences.shownItemStates(): Map<String, Boolean> = asMap()
    .mapNotNull { (key, value) ->
        if ((key.name.startsWith("card_") || key.name.startsWith("setting_")) &&
            value is Boolean
        ) {
            key.name to value
        } else {
            null
        }
    }
    .toMap()

enum class SearchHistory(val key: String) {
    QUERY("last_search_query"),
    WEBPAGE("last_search_webpage"),
    PROFILE("last_search_profile"),
    APPS("last_search_apps");

    internal val preferenceKey get() = stringPreferencesKey(key)
    internal val listKey get() = stringPreferencesKey("${key}_list")
}

private fun Preferences.history(entry: SearchHistory): List<String> =
    this[entry.listKey]?.let { Json.decodeFromString<List<String>>(it) }
        ?: listOfNotNull(this[entry.preferenceKey])

class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferenceKeys {
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_CLEAR_CLIPBOARD = booleanPreferencesKey("auto_clear_clipboard")
        val USE_GOOGLE_PLAY = booleanPreferencesKey("use_google_play")
        val SEARCH_CATEGORY = stringPreferencesKey("search_category")
        val CUSTOM_ENGINES = stringPreferencesKey("custom_search_engines")
        val DEFAULT_ENGINE = stringPreferencesKey("default_search_engine")
        val VIDEO_SELECTED = booleanPreferencesKey("video_selected")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val VIDEO_SEARCH_ENGINE = stringPreferencesKey("video_search_engine")

        // Keep the legacy key to preserve existing user preferences.
        val DO_NOT_REMEMBER_LAST_SEARCH = booleanPreferencesKey("do_not_remember_recent_searches")
        val LAST_SELECTED_PLATFORM_INDEX = intPreferencesKey("last_selected_platform_index")
        val LATITUDE = stringPreferencesKey("latitude")
        val LONGITUDE = stringPreferencesKey("longitude")

        // The legacy custom volume remains in the fourth segment (custom slot 2).
        val CUSTOM_VOLUMES = listOf("custom_volume_1", "custom_volume_2", "custom_volume")
            .map(::intPreferencesKey)
        val HAVE_TAPPED_VOLUME_BUTTON = intPreferencesKey("have_tapped_volume_button")
        val WHEEL_OF_FORTUNE_ITEMS = stringPreferencesKey("wheel_of_fortune_items")
        val APPS_STORAGE_TIP_DISMISSED = booleanPreferencesKey("apps_storage_tip_dismissed")
        val APPS_FILTER = intPreferencesKey("apps_filter")
        val APPS_SORT = stringPreferencesKey("apps_sort")
        val HOME_CARD_ORDER = stringPreferencesKey("home_card_order")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { preferences ->
        val defaults = UserSettings.default()
        UserSettings(
            dynamicColor = preferences[PreferenceKeys.DYNAMIC_COLOR] ?: defaults.dynamicColor,
            autoClearClipboard = preferences[PreferenceKeys.AUTO_CLEAR_CLIPBOARD]
                ?: defaults.autoClearClipboard,
            useGooglePlay = preferences[PreferenceKeys.USE_GOOGLE_PLAY] ?: defaults.useGooglePlay,
            searchCategory = SearchHistory.entries.firstOrNull {
                it.name == preferences[PreferenceKeys.SEARCH_CATEGORY]
            } ?: defaults.searchCategory,
            customEngines = preferences.customEngines(),
            defaultEngineId = preferences[PreferenceKeys.DEFAULT_ENGINE],
            legacyVideoSelected = preferences[PreferenceKeys.VIDEO_SELECTED] ?: false,
            searchEngine = preferences[PreferenceKeys.SEARCH_ENGINE]
                ?.let(SearchEngine::fromStoredName)
                ?: defaults.searchEngine,
            videoSearchEngine = preferences[PreferenceKeys.VIDEO_SEARCH_ENGINE]
                ?.let(VideoSearchEngine::fromStoredName)
                ?: defaults.videoSearchEngine,
            doNotRememberLastSearch =
                preferences[PreferenceKeys.DO_NOT_REMEMBER_LAST_SEARCH]
                    ?: defaults.doNotRememberLastSearch,
            lastSelectedPlatformIndex = preferences[PreferenceKeys.LAST_SELECTED_PLATFORM_INDEX]
                ?: defaults.lastSelectedPlatformIndex,
            searchHistory = if (preferences[PreferenceKeys.DO_NOT_REMEMBER_LAST_SEARCH] == true) {
                emptyMap()
            } else {
                SearchHistory.entries.mapNotNull { entry ->
                    preferences.history(entry).takeIf { it.isNotEmpty() }?.let { entry to it }
                }.toMap()
            },
            latitude = preferences[PreferenceKeys.LATITUDE] ?: defaults.latitude,
            longitude = preferences[PreferenceKeys.LONGITUDE] ?: defaults.longitude,
            customVolumes = preferences.customVolumes(),
            volumeButtonTapCount = preferences[PreferenceKeys.HAVE_TAPPED_VOLUME_BUTTON]
                ?: defaults.volumeButtonTapCount,
            wheelOfFortuneItems = preferences[PreferenceKeys.WHEEL_OF_FORTUNE_ITEMS]
                ?: defaults.wheelOfFortuneItems,
            shownItemStates = preferences.shownItemStates(),
            appsStorageTipDismissed = preferences[PreferenceKeys.APPS_STORAGE_TIP_DISMISSED] ?: false,
            appsFilter = preferences[PreferenceKeys.APPS_FILTER]?.takeIf { it in 0..2 } ?: 0,
            appsSort = preferences[PreferenceKeys.APPS_SORT] ?: "NAME",
            homeCardOrder = preferences[PreferenceKeys.HOME_CARD_ORDER]?.split(',') ?: emptyList(),
        )
    }

    private suspend fun <T> setPreference(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }

    suspend fun dismissAppsStorageTip() = setPreference(PreferenceKeys.APPS_STORAGE_TIP_DISMISSED, true)

    suspend fun setAppsFilter(filter: Int) {
        if (filter in 0..2) setPreference(PreferenceKeys.APPS_FILTER, filter)
    }

    suspend fun setAppsSort(sort: String) = setPreference(PreferenceKeys.APPS_SORT, sort)

    suspend fun saveShownState(itemKey: String, isShown: Boolean) {
        setPreference(booleanPreferencesKey(itemKey), isShown)
    }

    suspend fun moveHomeCard(key: String, offset: Int, defaultOrder: List<String>) {
        if (offset != -1 && offset != 1) return
        dataStore.edit { preferences ->
            val order = normalizedHomeCardOrder(
                preferences[PreferenceKeys.HOME_CARD_ORDER]?.split(',') ?: emptyList(),
                defaultOrder,
            ).toMutableList()
            val visibleOrder = order.filter { preferences[booleanPreferencesKey(it)] != false }
            val index = visibleOrder.indexOf(key)
            val destination = index + offset
            if (index >= 0 && destination in visibleOrder.indices) {
                // Swap visible neighbours without moving hidden cards out of their saved slots.
                val sourceSlot = order.indexOf(key)
                val destinationSlot = order.indexOf(visibleOrder[destination])
                order[sourceSlot] = visibleOrder[destination]
                order[destinationSlot] = key
                preferences[PreferenceKeys.HOME_CARD_ORDER] = order.joinToString(",")
            }
        }
    }

    suspend fun resetHomeCardOrder() {
        dataStore.edit { it.remove(PreferenceKeys.HOME_CARD_ORDER) }
    }

    suspend fun toggleDynamicColor(enabled: Boolean) =
        setPreference(PreferenceKeys.DYNAMIC_COLOR, enabled)

    suspend fun toggleAutoClearClipboard(enabled: Boolean) =
        setPreference(PreferenceKeys.AUTO_CLEAR_CLIPBOARD, enabled)

    suspend fun setUseGooglePlay(enabled: Boolean) =
        setPreference(PreferenceKeys.USE_GOOGLE_PLAY, enabled)

    suspend fun setSearchCategory(category: SearchHistory) =
        setPreference(PreferenceKeys.SEARCH_CATEGORY, category.name)

    private fun Preferences.customEngines(): List<SearchTarget.Custom> =
        this[PreferenceKeys.CUSTOM_ENGINES]?.let { Json.decodeFromString(it) } ?: emptyList()

    suspend fun selectSearchTarget(target: SearchTarget) =
        setPreference(PreferenceKeys.DEFAULT_ENGINE, target.id)

    suspend fun addSearchEngine(name: String, template: String) {
        if (name.isBlank() || template.isBlank()) return
        val engine = SearchTarget.Custom(UUID.randomUUID().toString(), name.trim(), template.trim())
        dataStore.edit {
            it[PreferenceKeys.CUSTOM_ENGINES] = Json.encodeToString(it.customEngines() + engine)
        }
    }

    suspend fun removeSearchEngine(id: String) {
        dataStore.edit {
            val engines = it.customEngines()
            if (engines.none { engine -> engine.id == id }) return@edit
            it[PreferenceKeys.CUSTOM_ENGINES] = Json.encodeToString(engines.filterNot { engine -> engine.id == id })
            if (it[PreferenceKeys.DEFAULT_ENGINE] == id) {
                it[PreferenceKeys.DEFAULT_ENGINE] = SearchEngine.GOOGLE.name
            }
        }
    }

    suspend fun setSearchEngine(engine: SearchEngine) =
        setPreference(PreferenceKeys.SEARCH_ENGINE, engine.name)

    suspend fun setVideoSearchEngine(engine: VideoSearchEngine) =
        setPreference(PreferenceKeys.VIDEO_SEARCH_ENGINE, engine.name)

    suspend fun setDoNotRememberLastSearch(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.DO_NOT_REMEMBER_LAST_SEARCH] = enabled
            if (enabled) {
                SearchHistory.entries.forEach {
                    preferences.remove(it.preferenceKey)
                    preferences.remove(it.listKey)
                }
            }
        }
    }

    suspend fun updateLastSelectedPlatformIndex(index: Int) =
        setPreference(PreferenceKeys.LAST_SELECTED_PLATFORM_INDEX, index)

    suspend fun saveSearchHistory(entry: SearchHistory, value: String) {
        if (value.isBlank()) return
        dataStore.edit { preferences ->
            if (preferences[PreferenceKeys.DO_NOT_REMEMBER_LAST_SEARCH] != true) {
                val records = preferences.history(entry)
                preferences[entry.listKey] = Json.encodeToString(listOf(value) + records.filterNot { it == value })
                preferences.remove(entry.preferenceKey)
            }
        }
    }

    suspend fun updateLatitude(latitude: String) =
        setPreference(PreferenceKeys.LATITUDE, latitude)

    suspend fun updateLongitude(longitude: String) =
        setPreference(PreferenceKeys.LONGITUDE, longitude)

    private fun Preferences.customVolumes(): List<Int?> =
        PreferenceKeys.CUSTOM_VOLUMES.map { key -> this[key]?.takeIf { it in 1..100 } }

    suspend fun updateCustomVolume(slot: Int, value: Int, maxVolume: Int): VolumeSaveResult {
        var result = VolumeSaveResult.INVALID
        dataStore.edit { preferences ->
            result = validateVolumeSlot(slot, value, maxVolume, preferences.customVolumes())
            if (result == VolumeSaveResult.SAVED) {
                preferences[PreferenceKeys.CUSTOM_VOLUMES[slot]] = value
            }
        }
        return result
    }

    suspend fun removeCustomVolume(slot: Int) {
        val key = PreferenceKeys.CUSTOM_VOLUMES[slot]
        dataStore.edit { it.remove(key) }
    }

    suspend fun increaseVolumeButtonTapCount() {
        dataStore.edit { preferences ->
            val currentCount = preferences[PreferenceKeys.HAVE_TAPPED_VOLUME_BUTTON] ?: 0
            preferences[PreferenceKeys.HAVE_TAPPED_VOLUME_BUTTON] = currentCount + 1
        }
    }

    suspend fun updateWheelOfFortuneItems(items: String) =
        setPreference(PreferenceKeys.WHEEL_OF_FORTUNE_ITEMS, items)
}

data class UserSettings(
    val dynamicColor: Boolean,
    val autoClearClipboard: Boolean,
    val searchCategory: SearchHistory,
    val customEngines: List<SearchTarget.Custom> = emptyList(),
    val defaultEngineId: String? = null,
    val legacyVideoSelected: Boolean = false,
    val searchEngine: SearchEngine,
    val videoSearchEngine: VideoSearchEngine,
    val doNotRememberLastSearch: Boolean,
    val lastSelectedPlatformIndex: Int,
    val latitude: String,
    val longitude: String,
    val customVolumes: List<Int?>,
    val volumeButtonTapCount: Int,
    val wheelOfFortuneItems: String?,
    val shownItemStates: Map<String, Boolean>,
    val homeCardOrder: List<String> = emptyList(),
    val useGooglePlay: Boolean = true,
    val appsStorageTipDismissed: Boolean = false,
    val appsFilter: Int = 0,
    val appsSort: String = "NAME",
    val searchHistory: Map<SearchHistory, List<String>> = emptyMap(),
) {
    val targets get() = SearchTarget.builtIns + customEngines
    val defaultEngine: SearchTarget
        get() = targets.firstOrNull { it.id == defaultEngineId }
            ?: if (legacyVideoSelected) SearchTarget.Video(videoSearchEngine) else SearchTarget.Web(searchEngine)

    fun isShown(itemKey: String): Boolean = shownItemStates[itemKey]
        ?: (!itemKey.startsWith("setting_") || itemKey in defaultPinnedShortcuts)

    companion object {
        private val defaultPinnedShortcuts = setOf(S_ABOUT_PHONE, S_SEARCH_SETTINGS, S_DISPLAY, S_SOUND)

        fun default(): UserSettings = UserSettings(
            dynamicColor = true,
            autoClearClipboard = false,
            searchCategory = SearchHistory.QUERY,
            searchEngine = SearchEngine.GOOGLE,
            videoSearchEngine = VideoSearchEngine.YOUTUBE,
            doNotRememberLastSearch = false,
            lastSelectedPlatformIndex = 0,
            latitude = "",
            longitude = "",
            customVolumes = listOf(null, null, null),
            volumeButtonTapCount = 0,
            wheelOfFortuneItems = null,
            shownItemStates = emptyMap(),
        )
    }
}
