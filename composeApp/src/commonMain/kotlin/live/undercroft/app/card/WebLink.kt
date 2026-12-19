package live.undercroft.app.card

/** Only web addresses are offered to the browser, whatever the source URL says. */
internal fun String.isWebLink(): Boolean = startsWith("https://") || startsWith("http://")
