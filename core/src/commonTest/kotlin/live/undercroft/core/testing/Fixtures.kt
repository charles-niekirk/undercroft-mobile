package live.undercroft.core.testing

/**
 * The files under `fixtures/`, embedded at build time (see fixtures/README.md), and the
 * fictional values they use. Nothing here is a real postcode, UPRN, address or key.
 */
object Fixtures {
    const val BASE_URL = "https://api.undercroft.test"

    /** Shaped like a real key (`uc_live_<12 hex>_<64 hex>`), but made up. */
    const val API_KEY = "uc_live_000000000000_0000000000000000000000000000000000000000000000000000000000000000"

    const val POSTCODE = "ZZ1 1ZZ"
    const val UPRN = "900000000001"

    /** A UPRN the API doesn't place in [POSTCODE]: the report falls back with a precision note. */
    const val UPRN_NOT_IN_POSTCODE = "900000000099"
    const val POSTCODE_EPC_UNAVAILABLE = "ZZ1 2ZZ"
    const val POSTCODE_WALES = "ZZ2 1ZZ"
    const val POSTCODE_SCOTLAND = "ZZ3 1ZZ"
    const val POSTCODE_NORTHERN_IRELAND = "ZZ4 1ZZ"
    const val UPRN_NORTHERN_IRELAND = "900000000401"

    /** A well-formed postcode the API doesn't know: `postcode-not-found`. */
    const val POSTCODE_NOT_FOUND = "ZZ9 9ZZ"
    const val SAVED_REPORT_ID = "rpt_0f1e2d3c4b5a69788796a5b4c3d2e1f00f1e2d3c4b5a6978"

    /** Every fixture's path under `fixtures/`. */
    val paths: Set<String> get() = FixtureFiles.all.keys

    /** The fixture at [path] under `fixtures/`, e.g. `reports/wales.json`. */
    fun text(path: String): String = FixtureFiles.all[path] ?: error("No fixture at fixtures/$path")

    object Reports {
        const val ENGLAND_BUILDING = "reports/england-building.json"
        const val ENGLAND_CENTROID = "reports/england-centroid.json"
        const val ENGLAND_PRECISION_NOTE = "reports/england-precision-note.json"
        const val WALES = "reports/wales.json"
        const val SCOTLAND = "reports/scotland.json"
        const val NORTHERN_IRELAND = "reports/northern-ireland.json"
    }

    object Streams {
        const val COMPLETE = "streams/complete.sse"
        const val KEEP_ALIVES = "streams/keep-alives.sse"
        const val DUPLICATE_ID = "streams/duplicate-id.sse"
        const val ERROR_EVENT = "streams/error-event.sse"
        const val CUT_OFF = "streams/cut-off.sse"
        const val UNKNOWN_ENUM = "streams/unknown-enum.sse"
        const val UNKNOWN_EVENT = "streams/unknown-event.sse"
    }

    const val ADDRESSES = "addresses/zz1-1zz.json"
    const val ADDRESSES_EPC_UNAVAILABLE = "addresses/epc-unavailable.json"
    const val SOURCES = "sources.json"
    const val SAVED_REPORT = "saved-report.json"

    /** The problem body for [slug], e.g. `rate-limited`. */
    fun problem(slug: String): String = "problems/$slug.json"
}
