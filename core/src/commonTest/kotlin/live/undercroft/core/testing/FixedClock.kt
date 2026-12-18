package live.undercroft.core.testing

import kotlin.time.Clock
import kotlin.time.Instant

/** A [Clock] that reads [now] until a test moves it. */
class FixedClock(
    var now: Instant = Instant.parse("2026-12-18T09:00:00Z"),
) : Clock {
    override fun now(): Instant = now
}
