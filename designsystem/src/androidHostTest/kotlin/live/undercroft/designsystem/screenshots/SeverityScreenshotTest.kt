package live.undercroft.designsystem.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import live.undercroft.designsystem.severity.SeverityLabel
import org.junit.Test
import undercroft.client.model.Severity

class SeverityScreenshotTest : ScreenshotTest() {
    @Test
    fun severityLabels() =
        snapshot("severity_labels") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Severity.entries.forEach { SeverityLabel(it) }
            }
        }
}
