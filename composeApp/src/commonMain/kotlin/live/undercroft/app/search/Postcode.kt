package live.undercroft.app.search

/**
 * Light tidying of a typed postcode. The server decides whether a postcode is valid and
 * exists; this only normalises what was typed and says whether it has a postcode's shape, for
 * a hint. Nothing is refused here.
 */
internal object Postcode {
    /** The shape the API accepts (its `ReportQuery.postcode`), after [normalise]. */
    private val shape = Regex("[A-Z]{1,2}[0-9][A-Z0-9]? [0-9][A-Z]{2}")

    /** Upper case, no spaces but one before the last three characters: `zz11zz` → `ZZ1 1ZZ`. */
    fun normalise(typed: String): String {
        val compact = typed.filterNot { it.isWhitespace() }.uppercase()
        return if (compact.length > INWARD_LENGTH) {
            compact.dropLast(INWARD_LENGTH) + " " + compact.takeLast(INWARD_LENGTH)
        } else {
            compact
        }
    }

    /** Whether [typed], normalised, has a full postcode's shape. */
    fun looksComplete(typed: String): Boolean = shape.matches(normalise(typed))

    /**
     * Whether to hint that [typed] doesn't look like a postcode: only once it is as long as the
     * shortest postcode, so the hint doesn't nag while the user is still typing.
     */
    fun shouldHintShape(typed: String): Boolean {
        val compact = normalise(typed).replace(" ", "")
        return compact.length >= SHORTEST_LENGTH && !looksComplete(typed)
    }

    private const val INWARD_LENGTH = 3
    private const val SHORTEST_LENGTH = 5
}
