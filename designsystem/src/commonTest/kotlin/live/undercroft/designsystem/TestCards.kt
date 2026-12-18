package live.undercroft.designsystem

import undercroft.client.model.CatchCard
import undercroft.client.model.Category
import undercroft.client.model.Provenance
import undercroft.client.model.Severity
import undercroft.client.model.SourceId
import undercroft.client.model.UnavailableReason

/** A minimal card with fictional values, for logic tests. Screenshots use fixtures/. */
fun testCard(
    severity: Severity,
    caveats: List<String> = emptyList(),
    unavailableReason: UnavailableReason? = null,
): CatchCard =
    CatchCard(
        category = Category.GROUND,
        caveats = caveats,
        id = "ground.example",
        provenance =
            Provenance(
                cached = false,
                licence = "OGL-UK-3.0",
                sourceDataset = "An example dataset",
                sourceId = SourceId.PLANNING_DATA,
                sourceUrl = "https://example.invalid/",
                stale = false,
            ),
        severity = severity,
        summary = "A summary.",
        title = "A title",
        unavailableReason = unavailableReason,
    )
