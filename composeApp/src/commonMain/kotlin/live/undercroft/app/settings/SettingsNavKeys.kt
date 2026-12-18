package live.undercroft.app.settings

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/** The Settings tab's first screen. */
@Serializable
data object SettingsHome : NavKey

/** Every key the Settings tab's back stack can hold, registered for state saving. */
internal val SettingsNavKeys =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(SettingsHome::class, SettingsHome.serializer())
                }
            }
    }
