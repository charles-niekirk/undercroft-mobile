package live.undercroft.designsystem.severity

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import undercroft.client.model.Severity

/**
 * The colours for one severity. [accent] draws the icon and the card's edge, [container] is the
 * label's background, and [onContainer] is text on it. Colour is never the only signal: every
 * use pairs it with the severity's icon and label ([SeverityStyle]).
 */
@Immutable
data class SeverityColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * Severity colours for one theme. CLEAR is neutral grey, never green; UNAVAILABLE is muted;
 * an UNRECOGNISED severity gets its own neutral, never CLEAR's.
 */
@Immutable
data class SeverityPalette(
    val red: SeverityColors,
    val amber: SeverityColors,
    val info: SeverityColors,
    val clear: SeverityColors,
    val unavailable: SeverityColors,
    val unrecognised: SeverityColors,
) {
    fun of(severity: Severity): SeverityColors =
        when (severity) {
            Severity.RED -> red
            Severity.AMBER -> amber
            Severity.INFO -> info
            Severity.CLEAR -> clear
            Severity.UNAVAILABLE -> unavailable
            Severity.UNRECOGNISED -> unrecognised
        }

    companion object {
        val Light =
            SeverityPalette(
                red = SeverityColors(Color(0xFFB3261E), Color(0xFFFCE4E2), Color(0xFF7A1A14)),
                amber = SeverityColors(Color(0xFF8A5300), Color(0xFFFFEBC7), Color(0xFF5C3800)),
                info = SeverityColors(Color(0xFF2457A6), Color(0xFFE2EBFA), Color(0xFF173A6B)),
                clear = SeverityColors(Color(0xFF5F6368), Color(0xFFEDEEF0), Color(0xFF3C4043)),
                unavailable = SeverityColors(Color(0xFF707070), Color(0xFFF2F2F2), Color(0xFF474747)),
                unrecognised = SeverityColors(Color(0xFF5E5B6B), Color(0xFFEEEDF2), Color(0xFF3F3C4A)),
            )

        val Dark =
            SeverityPalette(
                red = SeverityColors(Color(0xFFFFB4AB), Color(0xFF5C1712), Color(0xFFFFDAD6)),
                amber = SeverityColors(Color(0xFFFFB95C), Color(0xFF4D3100), Color(0xFFFFDDB3)),
                info = SeverityColors(Color(0xFFADC6FF), Color(0xFF173A6B), Color(0xFFD8E2FF)),
                clear = SeverityColors(Color(0xFFC4C7C5), Color(0xFF37393B), Color(0xFFE3E3E3)),
                unavailable = SeverityColors(Color(0xFF9E9E9E), Color(0xFF2A2A2A), Color(0xFFC8C8C8)),
                unrecognised = SeverityColors(Color(0xFFC9C5D6), Color(0xFF34323C), Color(0xFFE6E1F0)),
            )
    }
}
