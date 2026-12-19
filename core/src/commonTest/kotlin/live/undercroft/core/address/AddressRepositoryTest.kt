package live.undercroft.core.address

import io.ktor.http.HttpMethod
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import live.undercroft.core.client.ClientAddressSource
import live.undercroft.core.client.ClientProvider
import live.undercroft.core.error.UiError
import live.undercroft.core.settings.FakeSettingsStore
import live.undercroft.core.settings.InMemorySecretStore
import live.undercroft.core.testing.FixedClock
import live.undercroft.core.testing.FixtureApi
import live.undercroft.core.testing.Fixtures
import undercroft.client.UndercroftClient
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddressRepositoryTest {
    private val secrets = InMemorySecretStore()
    private val settings = FakeSettingsStore()
    private var api = FixtureApi()

    @AfterTest
    fun tearDown() = api.close()

    private fun TestScope.repository() =
        DefaultAddressRepository(
            ClientAddressSource(
                ClientProvider(secrets, settings, backgroundScope) { baseUrl, apiKey ->
                    UndercroftClient(baseUrl, apiKey.value, api.engine)
                },
            ),
            FixedClock(),
        )

    @Test
    fun itReturnsTheListWithItsNoticeAndSources() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val found = assertIs<AddressLookup.Found>(repository().addresses(Fixtures.POSTCODE))
            assertEquals(6, found.list.addresses.size)
            assertEquals(
                "Flat 1",
                found.list.addresses
                    .first()
                    .address
                    ?.first(),
            )
            assertEquals(
                null,
                found.list.addresses
                    .last()
                    .address,
            )
            assertTrue(found.list.addressNotice != null)
            assertEquals(2, found.list.sources.size)
            assertEquals(
                "/v1/postcodes/ZZ1%201ZZ/addresses",
                api.requests
                    .single()
                    .url.encodedPath,
            )
        }

    @Test
    fun aSourceThatDidNotAnswerIsInTheListsSources() =
        runTest {
            secrets.secret = Fixtures.API_KEY
            val found = assertIs<AddressLookup.Found>(repository().addresses(Fixtures.POSTCODE_EPC_UNAVAILABLE))
            assertEquals(2, found.list.addresses.size)
            assertNull(found.list.addressNotice)
            assertTrue(found.list.addresses.all { it.address == null })
            assertTrue(found.list.sources.any { it.unavailableReason != null })
        }

    @Test
    fun withNoKeyItFailsWithoutARequest() =
        runTest {
            val failed = assertIs<AddressLookup.Failed>(repository().addresses(Fixtures.POSTCODE))
            assertEquals(UiError.NoKey, failed.error)
            assertTrue(api.requests.isEmpty())
        }

    @Test
    fun aRefusedKeyIsKeyRefused() =
        runTest {
            secrets.secret = Fixtures.API_KEY.dropLast(1) + "1"
            val failed = assertIs<AddressLookup.Failed>(repository().addresses(Fixtures.POSTCODE))
            assertEquals(UiError.KeyRefused, failed.error)
        }

    @Test
    fun aProblemMapsBySlug() =
        runTest {
            api.close()
            api = FixtureApi { problem(HttpMethod.Get, "/v1/postcodes/ZZ9 9ZZ/addresses", "postcode-not-found") }
            secrets.secret = Fixtures.API_KEY
            val failed = assertIs<AddressLookup.Failed>(repository().addresses(Fixtures.POSTCODE_NOT_FOUND))
            assertEquals(UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND), failed.error)
        }
}
