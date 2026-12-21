package live.undercroft.core.client

import kotlinx.coroutines.flow.first
import live.undercroft.core.address.AddressSource
import undercroft.client.bodyOrThrow
import undercroft.client.model.AddressList

/**
 * An [AddressSource] over [clients]'s current client: `GET /v1/postcodes/{postcode}/addresses`.
 *
 * Like [ClientReportEventSource] it reads the client when called, waits out
 * [ClientState.Loading], and with no key fails with [NoKeyException] and makes no request.
 */
class ClientAddressSource(
    private val clients: ClientProvider,
) : AddressSource {
    override suspend fun addresses(postcode: String): AddressList {
        val ready =
            when (val state = clients.state.first { it != ClientState.Loading }) {
                is ClientState.Ready -> state
                else -> throw NoKeyException()
            }
        return ready.client.reports
            .addresses(postcode)
            .bodyOrThrow()
    }
}
