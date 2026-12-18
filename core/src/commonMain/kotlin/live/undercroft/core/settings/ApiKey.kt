package live.undercroft.core.settings

/**
 * An Undercroft API key: `uc_live_<12 hex digits>_<64 hex digits>`, lower-case hex, as the
 * API parses it. Make one with [parse], which checks the format before anything is saved.
 *
 * [toString] never shows the secret, so a key that slips into a log or a crash report
 * shows only its public id.
 */
class ApiKey private constructor(
    /** The whole key, secret included. Send it to the API and to the [SecretStore] only. */
    val value: String,
) {
    /** The part after `uc_live_` that names the key. It is not a secret. */
    val publicId: String get() = value.substring(PREFIX.length, PREFIX.length + PUBLIC_ID_LENGTH)

    /** The key as Settings shows it once saved: its public id, and the secret hidden. */
    val masked: String get() = "$PREFIX${publicId}_$MASK"

    override fun equals(other: Any?): Boolean = other is ApiKey && other.value == value

    override fun hashCode(): Int = value.hashCode()

    override fun toString(): String = "ApiKey($masked)"

    companion object {
        private const val PREFIX = "uc_live_"
        private const val PUBLIC_ID_LENGTH = 12
        private const val SECRET_LENGTH = 64
        private const val MASK = "••••"

        /**
         * The key in [text], with surrounding whitespace (a paste's trailing newline, say)
         * trimmed, or `null` if it is not a well-formed key.
         */
        fun parse(text: String): ApiKey? {
            val candidate = text.trim()
            val parts = candidate.removePrefix(PREFIX).split('_')
            val wellFormed =
                candidate.startsWith(PREFIX) &&
                    parts.size == 2 &&
                    parts[0].isLowerHex(PUBLIC_ID_LENGTH) &&
                    parts[1].isLowerHex(SECRET_LENGTH)
            return if (wellFormed) ApiKey(candidate) else null
        }

        private fun String.isLowerHex(length: Int): Boolean =
            this.length == length && all { it in '0'..'9' || it in 'a'..'f' }
    }
}
