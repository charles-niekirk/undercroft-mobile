package live.undercroft.app.search

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** The Search tab's first screen. */
@Serializable
data object SearchHome : NavKey

/**
 * The address picker for [postcode]. Only the postcode: the addresses it lists are held in
 * its ViewModel's memory and fetched again when the entry is restored, never saved (rule 8).
 */
@Serializable
data class AddressPickerKey(
    val postcode: String,
) : NavKey

/**
 * A report for [postcode] and, optionally, the chosen building's [uprn] (a string, never a
 * number). Only these: never address text or report data.
 */
@Serializable
data class ReportKey(
    val postcode: String,
    val uprn: String? = null,
) : NavKey

/**
 * One card's detail, opened from the report below it in the back stack. Only the card's [id]:
 * the card itself is read from that report's state, so no report data is ever in a key.
 */
@Serializable
data class CardKey(
    val cardId: String,
) : NavKey

/**
 * Every key the Search tab's back stack can hold, registered for state saving. iOS can't
 * look keys up by reflection, so a key missing here fails to save. Keys carry only a
 * postcode, a UPRN or a saved-report id: never address text or report data.
 */
internal val SearchNavKeys =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(SearchHome::class, SearchHome.serializer())
                    subclass(AddressPickerKey::class, AddressPickerKey.serializer())
                    subclass(ReportKey::class, ReportKey.serializer())
                    subclass(CardKey::class, CardKey.serializer())
                }
            }
    }
