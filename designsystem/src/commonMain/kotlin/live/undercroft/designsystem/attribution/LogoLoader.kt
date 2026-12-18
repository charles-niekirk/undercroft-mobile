package live.undercroft.designsystem.attribution

import androidx.compose.ui.graphics.ImageBitmap
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Loads an attribution's logo image, or returns null if it can't, so the text is shown instead. */
fun interface LogoLoader {
    suspend fun load(url: String): ImageBitmap?
}

/**
 * Fetches a logo with Ktor and decodes it with `decodeToImageBitmap`. It is used only for the
 * Ofcom logo, at the address the API's attribution gives (the one exception to "call only
 * Undercroft").
 *
 * Give it a plain [HttpClient], never the SDK's: that one sends the API key with every request.
 * The default uses the platform's engine (OkHttp on Android, Darwin on iOS, both from the SDK).
 *
 * Only `https` addresses are fetched, responses over [MAX_LOGO_BYTES] are refused, and any
 * failure gives null. A decoded logo is kept in memory for the loader's lifetime; it is an
 * image, not report data.
 */
class KtorLogoLoader(
    private val client: HttpClient = HttpClient(),
    private val decode: (ByteArray) -> ImageBitmap = { it.decodeToImageBitmap() },
) : LogoLoader {
    private val mutex = Mutex()
    private val loaded = mutableMapOf<String, ImageBitmap>()

    override suspend fun load(url: String): ImageBitmap? =
        mutex.withLock {
            loaded[url] ?: fetch(url)?.also { loaded[url] = it }
        }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun fetch(url: String): ImageBitmap? {
        if (!url.startsWith("https://")) return null
        return try {
            val response = client.get(url)
            if (!response.status.isSuccess()) return null
            val bytes = response.bodyAsBytes()
            if (bytes.isEmpty() || bytes.size > MAX_LOGO_BYTES) null else decode(bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        /** The largest logo accepted. Ofcom's is a few kilobytes. */
        const val MAX_LOGO_BYTES = 512 * 1024
    }
}
