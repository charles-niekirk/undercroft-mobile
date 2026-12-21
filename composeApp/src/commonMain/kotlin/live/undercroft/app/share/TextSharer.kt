package live.undercroft.app.share

import androidx.compose.runtime.Composable

/** Opens the system share sheet with some text. */
fun interface TextSharer {
    /** Shows the share sheet for [text]. The user picks where it goes; nothing is sent from here. */
    fun share(text: String)
}

/**
 * A [TextSharer] for the current screen: Android's `ACTION_SEND` chooser, or iOS's
 * `UIActivityViewController`.
 */
@Composable
expect fun rememberTextSharer(): TextSharer
