package live.undercroft.core.address

import kotlinx.coroutines.CancellationException
import live.undercroft.core.error.UiError
import live.undercroft.core.error.toUiError
import undercroft.client.model.AddressList
import kotlin.time.Clock

/**
 * The buildings in a postcode, to choose one and get its UPRN.
 *
 * What it returns holds address lines (EPC addresses). Hold it in a ViewModel's memory only,
 * and never write it anywhere: not to a nav key, saved state, a file or a log.
 */
interface AddressRepository {
    /**
     * Fetches the addresses in [postcode]. Never throws for a failure: that is
     * [AddressLookup.Failed]. Cancelling the caller cancels the request.
     */
    suspend fun addresses(postcode: String): AddressLookup
}

/** The answer to an address lookup. */
sealed interface AddressLookup {
    /** The list. A source that didn't answer is in `sources`, and the other list is still here. */
    data class Found(
        val list: AddressList,
    ) : AddressLookup

    data class Failed(
        val error: UiError,
    ) : AddressLookup
}

/** Where [DefaultAddressRepository] gets the list: the SDK's `reports.addresses`. */
fun interface AddressSource {
    suspend fun addresses(postcode: String): AddressList
}

/**
 * An [AddressRepository] over an [AddressSource], mapping every failure to a [UiError].
 *
 * @param clock Dates a [UiError.TryLater]'s countdown.
 */
class DefaultAddressRepository(
    private val source: AddressSource,
    private val clock: Clock = Clock.System,
) : AddressRepository {
    override suspend fun addresses(postcode: String): AddressLookup =
        try {
            AddressLookup.Found(source.addresses(postcode))
        } catch (cancelled: CancellationException) {
            // The caller gave up: not a failure.
            throw cancelled
        } catch (failure: Throwable) {
            AddressLookup.Failed(failure.toUiError(clock))
        }
}
