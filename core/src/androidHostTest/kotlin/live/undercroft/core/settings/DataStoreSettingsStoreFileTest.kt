package live.undercroft.core.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DataStoreSettingsStoreFileTest {
    @Test
    fun theBaseUrlIsWrittenToItsFile() =
        runTest {
            val dir = Files.createTempDirectory("settings").toFile()
            try {
                val file = dir.resolve("datastore/${DataStoreSettingsStore.FILE_NAME}")
                val store = DataStoreSettingsStore.create(file.absolutePath)
                store.setBaseUrl("http://10.0.2.2:8080")
                assertEquals("http://10.0.2.2:8080", store.baseUrl.first())
                assertEquals(true, file.isFile)
            } finally {
                dir.deleteRecursively()
            }
        }
}
