package live.undercroft.designsystem.screenshots

import live.undercroft.designsystem.report.JurisdictionBanner
import live.undercroft.designsystem.report.PrecisionStatement
import live.undercroft.designsystem.report.SummaryCounts
import org.junit.Test
import undercroft.client.model.Precision
import undercroft.client.model.PrecisionFallback
import undercroft.client.model.PrecisionNote

/** Both precisions, every precision note reason, each nation's banner, and summary counts. */
class ReportHeaderScreenshotTest : ScreenshotTest() {
    private fun precision(
        name: String,
        precision: Precision,
        note: PrecisionNote? = null,
    ) = snapshot("precision_$name") { PrecisionStatement(precision, note) }

    @Test
    fun building() = Fixtures.report("england-building").let { precision("building", it.precision, it.precisionNote) }

    @Test
    fun centroid() = Fixtures.report("england-centroid").let { precision("centroid", it.precision, it.precisionNote) }

    @Test
    fun unrecognised() = precision("unrecognised", Fixtures.streamSummary("unknown-enum").precision)

    @Test
    fun noteUprnNotInPostcode() =
        Fixtures.report("england-precision-note").let {
            precision("note_uprn_not_in_postcode", it.precision, it.precisionNote)
        }

    @Test
    fun noteOutsideGreatBritain() =
        Fixtures.report("northern-ireland").let {
            precision("note_outside_great_britain", it.precision, it.precisionNote)
        }

    // The fixtures have no report for these reasons, so the notes are written here, with the
    // fixtures' fictional postcode and UPRN.
    @Test
    fun noteUprnNotFound() =
        precision(
            "note_uprn_not_found",
            Precision.POSTCODE_CENTROID_ONLY,
            PrecisionNote(
                message = "UPRN 900000000098 was not found, so this report is for the centre of ZZ1 1ZZ.",
                reason = PrecisionFallback.UPRN_NOT_FOUND,
            ),
        )

    @Test
    fun noteUprnLookupUnavailable() =
        precision(
            "note_uprn_lookup_unavailable",
            Precision.POSTCODE_CENTROID_ONLY,
            PrecisionNote(
                message = "The UPRN lookup was unavailable, so this report is for the centre of ZZ1 1ZZ.",
                reason = PrecisionFallback.UPRN_LOOKUP_UNAVAILABLE,
            ),
        )

    @Test
    fun noteUnrecognised() =
        precision(
            "note_unrecognised",
            Precision.POSTCODE_CENTROID_ONLY,
            PrecisionNote(
                message = "UPRN 900000000001 was not used, so this report is for the centre of ZZ1 1ZZ.",
                reason = PrecisionFallback.UNRECOGNISED,
            ),
        )

    @Test
    fun bannerWales() = snapshot("jurisdiction_wales") { JurisdictionBanner(Fixtures.report("wales").jurisdiction) }

    @Test
    fun bannerScotland() =
        snapshot("jurisdiction_scotland") { JurisdictionBanner(Fixtures.report("scotland").jurisdiction) }

    @Test
    fun bannerNorthernIreland() =
        snapshot("jurisdiction_northern_ireland") {
            JurisdictionBanner(Fixtures.report("northern-ireland").jurisdiction)
        }

    @Test
    fun summaryCounts() =
        snapshot("summary_counts") {
            SummaryCounts(Fixtures.report("england-building").summary)
        }

    @Test
    fun summaryCountsWales() =
        snapshot("summary_counts_wales") {
            SummaryCounts(Fixtures.report("wales").summary)
        }
}
