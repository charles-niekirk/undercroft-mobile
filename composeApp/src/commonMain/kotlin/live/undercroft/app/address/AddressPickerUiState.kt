package live.undercroft.app.address

import live.undercroft.core.error.UiError
import undercroft.client.model.AddressList

/**
 * The address picker's state. It holds the address lines the API sent, so it lives in the
 * ViewModel's memory only: it is never written to a nav key, saved state, a file or a log.
 */
data class AddressPickerUiState(
    val postcode: String,
    val content: AddressContent,
)

sealed interface AddressContent {
    data object Loading : AddressContent

    /** The list, as the API sent it: addresses, the sources' status, the notice and credits. */
    data class Loaded(
        val list: AddressList,
    ) : AddressContent

    /**
     * The lookup failed. [retryInSeconds] counts down a `Retry-After`; `null` once it has
     * ended (or if there was none).
     */
    data class Failed(
        val error: UiError,
        val retryInSeconds: Long? = null,
    ) : AddressContent {
        val canRetry: Boolean get() = retryInSeconds == null
    }
}
