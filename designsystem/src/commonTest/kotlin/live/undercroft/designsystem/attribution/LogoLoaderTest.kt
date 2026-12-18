package live.undercroft.designsystem.attribution

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import undercroft.client.model.Attribution
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class LogoLoaderTest {
    private val logoUrl =
        "https://www.ofcom.org.uk/siteassets/resources/images/illustrations/logos/powered-by-ofcom-api.png"

    // Decoding needs a platform image decoder, which the Android host tests lack without
    // Robolectric; DecodeLogoTest (androidHostTest) decodes a real PNG.
    private val bitmap: ImageBitmap = FakeBitmap
    private var decoded = 0
    private val decode: (ByteArray) -> ImageBitmap = {
        decoded++
        bitmap
    }

    private fun loader(engine: MockEngine) = KtorLogoLoader(HttpClient(engine), decode)

    @Test
    fun fetchesAndDecodesTheLogo() =
        runTest {
            val engine = MockEngine { respond(byteArrayOf(1, 2, 3)) }
            assertSame(bitmap, loader(engine).load(logoUrl))
            assertEquals(
                logoUrl,
                engine.requestHistory
                    .single()
                    .url
                    .toString(),
            )
        }

    @Test
    fun fetchesOnceAndKeepsTheLogo() =
        runTest {
            val engine = MockEngine { respond(byteArrayOf(1, 2, 3)) }
            val loader = loader(engine)
            loader.load(logoUrl)
            loader.load(logoUrl)
            assertEquals(1, engine.requestHistory.size)
            assertEquals(1, decoded)
        }

    @Test
    fun aFailedFetchGivesNull() =
        runTest {
            assertNull(loader(MockEngine { respondError(HttpStatusCode.NotFound) }).load(logoUrl))
            assertNull(loader(MockEngine { error("offline") }).load(logoUrl))
        }

    @Test
    fun anUndecodableImageGivesNull() =
        runTest {
            val loader = KtorLogoLoader(HttpClient(MockEngine { respond(byteArrayOf(1)) })) { error("not an image") }
            assertNull(loader.load(logoUrl))
        }

    @Test
    fun anEmptyOrOversizedBodyGivesNull() =
        runTest {
            assertNull(loader(MockEngine { respond(ByteArray(0)) }).load(logoUrl))
            val huge = ByteArray(KtorLogoLoader.MAX_LOGO_BYTES + 1)
            assertNull(loader(MockEngine { respond(huge) }).load(logoUrl))
            assertEquals(0, decoded)
        }

    @Test
    fun plainHttpIsNeverFetched() =
        runTest {
            val engine = MockEngine { respond(byteArrayOf(1)) }
            assertNull(loader(engine).load("http://www.ofcom.org.uk/logo.png"))
            assertTrue(engine.requestHistory.isEmpty())
        }

    @Test
    fun onlyOfcomsLogoAttributionIsALogo() {
        assertEquals(logoUrl, Attribution("Powered by Ofcom API", logoUrl).ofcomLogoUrl())
        assertNull(Attribution("Powered by Ofcom API").ofcomLogoUrl())
        assertNull(Attribution("Powered by Ofcom API", "http://example.invalid/logo.png").ofcomLogoUrl())
        assertNull(Attribution("© Some publisher", logoUrl).ofcomLogoUrl())
        assertNotNull(Attribution(OFCOM_LOGO_TEXT, logoUrl).ofcomLogoUrl())
    }
}

/** An image that needs no platform decoder. */
private object FakeBitmap : ImageBitmap {
    override val width = 1
    override val height = 1
    override val config = ImageBitmapConfig.Argb8888
    override val colorSpace: ColorSpace = ColorSpaces.Srgb
    override val hasAlpha = true

    override fun readPixels(
        buffer: IntArray,
        startX: Int,
        startY: Int,
        width: Int,
        height: Int,
        bufferOffset: Int,
        stride: Int,
    ) = Unit

    override fun prepareToDraw() = Unit
}
