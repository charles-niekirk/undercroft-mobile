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
 * A report for [postcode] and, from 2.1, the chosen building's [uprn] (a string, never a
 * number). Only these: never address text or report data.
 */
@Serializable
data class ReportKey(
    val postcode: String,
    val uprn: String? = null,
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
                    subclass(ReportKey::class, ReportKey.serializer())
                }
            }
    }
