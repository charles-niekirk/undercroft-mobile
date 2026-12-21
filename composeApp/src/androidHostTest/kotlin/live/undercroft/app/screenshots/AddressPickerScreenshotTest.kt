package live.undercroft.app.screenshots

import live.undercroft.app.address.AddressContent
import live.undercroft.app.address.AddressPickerActions
import live.undercroft.app.address.AddressPickerContent
import live.undercroft.app.address.AddressPickerUiState
import live.undercroft.core.error.UiError
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** The address picker's states, from the fixtures (fictional `ZZ` postcodes and 9-prefixed UPRNs). */
class AddressPickerScreenshotTest : ScreenshotTest() {
    private val actions =
        AddressPickerActions(
            onBack = {},
            onChooseUprn = {},
            onUseCentre = {},
            onRetry = {},
            onOpenSettings = {},
            onChangePostcode = {},
        )

    private fun screen(
        name: String,
        content: AddressContent,
        postcode: String = "ZZ1 1ZZ",
    ) = snapshot(name) { AddressPickerContent(AddressPickerUiState(postcode, content), actions) }

    @Test
    fun loading() = screen("address_loading", AddressContent.Loading)

    /**
     * Every kind of row: an EPC address with a `LOWER` UPRN, `ASSESSOR`, `UNKNOWN`, one with no UPRN,
     * and ONSUD buildings with no text. The register's notice and credits follow the list. Its
     * `skipped` and unchecked-confidence counts show as notes.
     */
    @Test
    fun loaded() = screen("address_loaded", AddressContent.Loaded(Fixtures.addresses("zz1-1zz")))

    /** The register didn't answer: only ONSUD buildings, and a "not checked" note, with no notice. */
    @Test
    fun epcUnavailable() =
        screen(
            "address_epc_unavailable",
            AddressContent.Loaded(Fixtures.addresses("epc-unavailable")),
            postcode = "ZZ1 2ZZ",
        )

    @Test
    fun noBuildings() =
        screen(
            "address_none",
            AddressContent.Loaded(Fixtures.addresses("epc-unavailable").let { it.copy(addresses = emptyList()) }),
            postcode = "ZZ1 2ZZ",
        )

    @Test
    fun postcodeNotFound() =
        screen(
            "address_postcode_not_found",
            AddressContent.Failed(UiError.InvalidQuery(UiError.InvalidQuery.Reason.POSTCODE_NOT_FOUND)),
            postcode = "ZZ9 9ZZ",
        )

    @Test
    fun rateLimited() =
        screen(
            "address_rate_limited",
            AddressContent.Failed(
                UiError
                    .TryLater(UiError.TryLater.Reason.RATE_LIMITED, 30.seconds, Instant.parse("2026-12-18T09:00:30Z")),
                retryInSeconds = 30,
            ),
        )

    @Test
    fun networkFailure() =
        screen("address_network", AddressContent.Failed(UiError.Generic(UiError.Generic.Reason.NETWORK)))
}
