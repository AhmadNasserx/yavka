package app.legenda.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DataStoreSettingsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "settings.preferences_pb")

    /** A repository over the same file; the scope is cancelled by the caller to release the file. */
    private fun repository(scope: CoroutineScope) = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }),
    )

    @Test
    fun pronunciationIsOnByDefault() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            assertTrue(repository(scope).settings.first().pronunciation)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun pronunciationSurvivesAReopenedStore() = runBlocking {
        val first = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            repository(first).update { it.copy(pronunciation = false) }
        } finally {
            first.cancel()
        }
        val second = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            assertFalse(repository(second).settings.first().pronunciation)
        } finally {
            second.cancel()
        }
    }
}
