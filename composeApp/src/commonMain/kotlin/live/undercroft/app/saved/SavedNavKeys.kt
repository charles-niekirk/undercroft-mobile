package live.undercroft.app.saved

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import live.undercroft.app.search.CardKey

/** The Saved tab's first screen. */
@Serializable
data object SavedHome : NavKey

/** An open saved report: only its [id] (`rpt_…`), never the report or the property's address. */
@Serializable
data class SavedReportKey(
    val id: String,
) : NavKey

/**
 * Every key the Saved tab's back stack can hold, registered for state saving. iOS can't look
 * keys up by reflection, so a key missing here fails to save. Keys carry only a postcode, a
 * UPRN or a saved-report id: never address text or report data.
 */
internal val SavedNavKeys =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(SavedHome::class, SavedHome.serializer())
                    subclass(SavedReportKey::class, SavedReportKey.serializer())
                    subclass(CardKey::class, CardKey.serializer())
                }
            }
    }
