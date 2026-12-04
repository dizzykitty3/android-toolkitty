package me.dizzykitty3.androidtoolkitty.datastore

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey

internal object RemoveLegacySearchInputMigration : DataMigration<Preferences> {
    private val legacyKey = stringPreferencesKey("typing_contents")
    override suspend fun shouldMigrate(currentData: Preferences) = legacyKey in currentData
    override suspend fun migrate(currentData: Preferences): Preferences =
        currentData.toMutablePreferences().apply { remove(legacyKey) }

    override suspend fun cleanUp() = Unit
}
