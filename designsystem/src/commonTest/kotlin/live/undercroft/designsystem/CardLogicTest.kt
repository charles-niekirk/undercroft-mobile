package live.undercroft.designsystem

import live.undercroft.designsystem.card.displayedCaveats
import live.undercroft.designsystem.card.unavailableReasonLabel
import live.undercroft.designsystem.resources.Res
import live.undercroft.designsystem.resources.unavailable_reason_unrecognised
import undercroft.client.model.Severity
import undercroft.client.model.UnavailableReason
import kotlin.test.Test
import kotlin.test.assertEquals

class CardLogicTest {
    private val openData = "None recorded in national open data; verify with the local council."

    @Test
    fun clearCardWithoutTheOpenDataCaveatGetsItFirst() {
        val card = testCard(Severity.CLEAR, caveats = listOf("Another caveat."))
        assertEquals(listOf(openData, "Another caveat."), displayedCaveats(card, openData))
    }

    @Test
    fun clearCardWithTheOpenDataCaveatIsUnchanged() {
        val caveats = listOf(openData, "Another caveat.")
        assertEquals(caveats, displayedCaveats(testCard(Severity.CLEAR, caveats), openData))
    }

    @Test
    fun otherSeveritiesShowTheirOwnCaveats() {
        Severity.entries.filter { it != Severity.CLEAR }.forEach { severity ->
            assertEquals(listOf("Own."), displayedCaveats(testCard(severity, listOf("Own.")), openData))
        }
    }

    @Test
    fun everyUnavailableReasonReadsDifferently() {
        val labels = UnavailableReason.entries.map { unavailableReasonLabel(it) }
        assertEquals(labels.size, labels.toSet().size)
    }

    @Test
    fun aMissingReasonReadsAsUnrecognised() {
        assertEquals(Res.string.unavailable_reason_unrecognised, unavailableReasonLabel(null))
    }
}
