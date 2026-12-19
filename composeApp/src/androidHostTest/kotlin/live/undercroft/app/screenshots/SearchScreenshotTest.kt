package live.undercroft.app.screenshots

import androidx.compose.foundation.text.input.TextFieldState
import live.undercroft.app.search.SearchScreen
import org.junit.Test

/** The Search tab's postcode entry. */
class SearchScreenshotTest : ScreenshotTest() {
    @Test
    fun empty() = snapshot("search_empty") { SearchScreen(onGetReport = {}) }

    @Test
    fun typed() = snapshot("search_typed") { SearchScreen(onGetReport = {}, postcode = TextFieldState("ZZ1 1ZZ")) }

    /** Doesn't look like a postcode: the hint says so, and Get report still works. */
    @Test
    fun shapeHint() =
        snapshot("search_shape_hint") { SearchScreen(onGetReport = {}, postcode = TextFieldState("12345")) }
}
