package live.undercroft.app.saved

/**
 * A saved report's id: `rpt_` and 48 hex digits. It is the only way to open the report, and
 * says nothing about the property.
 */
internal object SavedReportId {
    private val pattern = Regex("rpt_[0-9a-fA-F]{48}")

    /**
     * The id in [text], lower-cased, or `null` when there is none. Shared text may carry the
     * id with a postcode and UPRN around it, so the first id found is taken, wherever it is.
     */
    fun extract(text: String): String? = pattern.find(text)?.value?.lowercase()
}
