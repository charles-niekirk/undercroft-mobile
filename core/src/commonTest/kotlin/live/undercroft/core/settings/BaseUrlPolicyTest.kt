package live.undercroft.core.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class BaseUrlPolicyTest {
    private val release = BaseUrlPolicy()
    private val androidDebug = BaseUrlPolicy(BaseUrlPolicy.ANDROID_DEBUG_CLEARTEXT_HOSTS)
    private val iosDebug = BaseUrlPolicy(BaseUrlPolicy.IOS_DEBUG_CLEARTEXT_HOSTS)

    @Test
    fun httpsIsAcceptedAndNormalised() {
        assertEquals(BaseUrlCheck.Valid("https://api.undercroft.live"), release.check(" https://api.undercroft.live/ "))
        assertEquals(
            BaseUrlCheck.Valid("https://example.test:8443/api"),
            release.check("https://example.test:8443/api/"),
        )
    }

    @Test
    fun theDefaultIsAccepted() {
        assertEquals(BaseUrlCheck.Valid(BaseUrlPolicy.DEFAULT_BASE_URL), release.check(BaseUrlPolicy.DEFAULT_BASE_URL))
    }

    @Test
    fun releaseBuildsRefusePlainHttp() {
        for (url in listOf("http://localhost:8080", "http://10.0.2.2:8080", "http://api.undercroft.live")) {
            assertEquals(BaseUrlCheck.Invalid(BaseUrlProblem.CLEARTEXT_NOT_ALLOWED), release.check(url), url)
        }
    }

    @Test
    fun debugBuildsAllowPlainHttpOnlyToLocalHosts() {
        assertEquals(BaseUrlCheck.Valid("http://localhost:8080"), androidDebug.check("http://localhost:8080"))
        assertEquals(BaseUrlCheck.Valid("http://10.0.2.2:8080"), androidDebug.check("http://10.0.2.2:8080/"))
        assertEquals(BaseUrlCheck.Valid("http://localhost:8080"), iosDebug.check("http://localhost:8080"))
        assertEquals(BaseUrlCheck.Invalid(BaseUrlProblem.CLEARTEXT_NOT_ALLOWED), iosDebug.check("http://10.0.2.2:8080"))
        for (url in listOf("http://api.undercroft.live", "http://192.168.1.2:8080", "http://localhost.evil.test")) {
            assertEquals(BaseUrlCheck.Invalid(BaseUrlProblem.CLEARTEXT_NOT_ALLOWED), androidDebug.check(url), url)
        }
    }

    @Test
    fun notUrlsAreRefused() {
        val notUrls =
            listOf(
                "",
                "api.undercroft.live",
                "https://",
                "ftp://api.undercroft.live",
                "https://api.undercroft.live?x=1",
                "https://api.undercroft.live#top",
                "https://user:pass@api.undercroft.live",
            )
        for (url in notUrls) {
            assertEquals(BaseUrlCheck.Invalid(BaseUrlProblem.NOT_A_URL), androidDebug.check(url), url)
        }
    }
}
