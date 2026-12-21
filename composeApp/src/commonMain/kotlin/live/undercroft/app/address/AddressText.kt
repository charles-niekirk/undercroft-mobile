package live.undercroft.app.address

import live.undercroft.app.resources.Res
import live.undercroft.app.resources.address_reason_no_property_match
import live.undercroft.app.resources.address_reason_not_configured
import live.undercroft.app.resources.address_reason_out_of_jurisdiction
import live.undercroft.app.resources.address_reason_rate_limited
import live.undercroft.app.resources.address_reason_timeout
import live.undercroft.app.resources.address_reason_unrecognised
import live.undercroft.app.resources.address_reason_upstream_error
import live.undercroft.app.resources.address_source_epc
import live.undercroft.app.resources.address_source_onsud
import live.undercroft.app.resources.address_source_other
import org.jetbrains.compose.resources.StringResource
import undercroft.client.model.PickerAddress
import undercroft.client.model.SourceId
import undercroft.client.model.SourceStatus
import undercroft.client.model.UnavailableReason

/** How a source is named in a note. Others (the list only uses two) are "A data source". */
internal val SourceId.label: StringResource
    get() =
        when (this) {
            SourceId.EPC -> Res.string.address_source_epc
            SourceId.ONSUD -> Res.string.address_source_onsud
            else -> Res.string.address_source_other
        }

/** Why a source wasn't checked, as the end of a sentence. */
internal val UnavailableReason.label: StringResource
    get() =
        when (this) {
            UnavailableReason.UPSTREAM_ERROR -> Res.string.address_reason_upstream_error
            UnavailableReason.TIMEOUT -> Res.string.address_reason_timeout
            UnavailableReason.RATE_LIMITED -> Res.string.address_reason_rate_limited
            UnavailableReason.OUT_OF_JURISDICTION -> Res.string.address_reason_out_of_jurisdiction
            UnavailableReason.NOT_CONFIGURED -> Res.string.address_reason_not_configured
            UnavailableReason.NO_PROPERTY_MATCH -> Res.string.address_reason_no_property_match
            UnavailableReason.UNRECOGNISED -> Res.string.address_reason_unrecognised
        }

/** The address lines on one line, or `null` for an entry with no text (an ONSUD building). */
internal fun PickerAddress.text(): String? =
    address
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(", ")

/** What the list says about the sources: a source that didn't answer, and what couldn't be read. */
internal sealed interface SourceNote {
    val source: SourceId

    /** A source that didn't answer. It is "not checked", never "nothing there". */
    data class NotChecked(
        override val source: SourceId,
        val reason: UnavailableReason,
    ) : SourceNote

    /** Records the register listed that could not be read. */
    data class Skipped(
        override val source: SourceId,
        val count: Int,
    ) : SourceNote

    /** `UNKNOWN` UPRN confidences not checked this time. */
    data class ConfidenceUnchecked(
        override val source: SourceId,
        val count: Int,
    ) : SourceNote
}

internal fun sourceNotes(sources: List<SourceStatus>): List<SourceNote> =
    sources.flatMap { status ->
        buildList {
            status.unavailableReason?.let { add(SourceNote.NotChecked(status.source, it)) }
            status.skipped?.takeIf { it > 0 }?.let { add(SourceNote.Skipped(status.source, it)) }
            status.uprnConfidenceUnchecked
                ?.let { it.failed + it.outOfTime + it.overLimit + it.rateLimited }
                ?.takeIf { it > 0 }
                ?.let { add(SourceNote.ConfidenceUnchecked(status.source, it)) }
        }
    }
