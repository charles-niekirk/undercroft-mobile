package live.undercroft.designsystem.attribution

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Base64
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The real decoder, on Android's (Robolectric's native) image decoder. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class DecodeLogoTest {
    private val url =
        "https://www.ofcom.org.uk/siteassets/resources/images/illustrations/logos/powered-by-ofcom-api.png"

    // A 1 × 1 PNG.
    private val png =
        Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==",
        )

    @Test
    fun decodesAPng() =
        runTest {
            val logo = assertNotNull(KtorLogoLoader(HttpClient(MockEngine { respond(png) })).load(url))
            assertEquals(1, logo.width)
            assertEquals(1, logo.height)
        }

    @Test
    fun bytesThatAreNotAnImageGiveNull() =
        runTest {
            assertNull(KtorLogoLoader(HttpClient(MockEngine { respond(byteArrayOf(1, 2, 3)) })).load(url))
        }
}
