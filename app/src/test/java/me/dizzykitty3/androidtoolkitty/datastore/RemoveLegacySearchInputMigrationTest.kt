package me.dizzykitty3.androidtoolkitty.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RemoveLegacySearchInputMigrationTest {
    @Test
    fun migration_removesOnlyLegacyInput() = runTest {
        val retained = preferencesOf(
            booleanPreferencesKey("do_not_remember_recent_searches") to false,
            SearchHistory.QUERY.listKey to """["web:example"]""",
        )
        val original = retained.toMutablePreferences().apply {
            this[stringPreferencesKey("typing_contents")] = "old shared input"
        }
        assertEquals(true, RemoveLegacySearchInputMigration.shouldMigrate(original))
        assertEquals(retained, RemoveLegacySearchInputMigration.migrate(original))
        assertFalse(RemoveLegacySearchInputMigration.shouldMigrate(retained))
    }
}
