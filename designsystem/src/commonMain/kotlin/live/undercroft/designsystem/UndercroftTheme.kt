package live.undercroft.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import live.undercroft.designsystem.severity.SeverityPalette

/**
 * The app's theme: Material 3 with a slate-blue primary (no green anywhere, so nothing reads
 * as an all-clear), plus the severity palette, light or dark with the system.
 */
@Composable
fun UndercroftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSeverityPalette provides if (darkTheme) SeverityPalette.Dark else SeverityPalette.Light,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content,
        )
    }
}

/** The design system's own theme values, alongside [MaterialTheme]'s. */
object UndercroftTheme {
    val severityPalette: SeverityPalette
        @Composable @ReadOnlyComposable
        get() = LocalSeverityPalette.current
}

internal val LocalSeverityPalette = staticCompositionLocalOf { SeverityPalette.Light }

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF34548A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7E2FF),
        onPrimaryContainer = Color(0xFF0E2C5E),
        secondary = Color(0xFF575E71),
        secondaryContainer = Color(0xFFDBE2F9),
        onSecondaryContainer = Color(0xFF141B2C),
        background = Color(0xFFF9F9FF),
        onBackground = Color(0xFF1A1B20),
        surface = Color(0xFFF9F9FF),
        onSurface = Color(0xFF1A1B20),
        surfaceVariant = Color(0xFFE0E2EC),
        onSurfaceVariant = Color(0xFF44474F),
        outline = Color(0xFF74777F),
        outlineVariant = Color(0xFFC4C6D0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF3F3FA),
        surfaceContainer = Color(0xFFEDEDF4),
        surfaceContainerHigh = Color(0xFFE8E7EF),
        surfaceContainerHighest = Color(0xFFE2E2E9),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFFA9C7FF),
        onPrimary = Color(0xFF0E2C5E),
        primaryContainer = Color(0xFF1B3B6F),
        onPrimaryContainer = Color(0xFFD7E2FF),
        secondary = Color(0xFFBFC6DC),
        secondaryContainer = Color(0xFF3F4759),
        onSecondaryContainer = Color(0xFFDBE2F9),
        background = Color(0xFF111318),
        onBackground = Color(0xFFE2E2E9),
        surface = Color(0xFF111318),
        onSurface = Color(0xFFE2E2E9),
        surfaceVariant = Color(0xFF44474F),
        onSurfaceVariant = Color(0xFFC4C6D0),
        outline = Color(0xFF8E9099),
        outlineVariant = Color(0xFF44474F),
        surfaceContainerLowest = Color(0xFF0C0E13),
        surfaceContainerLow = Color(0xFF1A1B20),
        surfaceContainer = Color(0xFF1E1F25),
        surfaceContainerHigh = Color(0xFF282A2F),
        surfaceContainerHighest = Color(0xFF33353A),
    )
