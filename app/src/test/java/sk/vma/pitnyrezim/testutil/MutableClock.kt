package sk.vma.pitnyrezim.testutil

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Hodiny, ktorým test mení čas. */
class MutableClock(
    start: Instant,
    zone: ZoneId = ZoneId.of("Europe/Bratislava"),
) : Clock() {
    @Volatile
    private var zone: ZoneId = zone

    @Volatile
    private var now: Instant = start

    override fun getZone(): ZoneId = zone
    override fun withZone(zone: ZoneId): Clock = MutableClock(now, zone)
    override fun instant(): Instant = now

    fun setZone(newZone: ZoneId) {
        zone = newZone
    }

    fun set(instant: Instant) {
        now = instant
    }

    fun setLocal(dateTime: java.time.LocalDateTime) {
        now = ZonedDateTime.of(dateTime, zone).toInstant()
    }

    fun advanceMillis(millis: Long) {
        now = now.plusMillis(millis)
    }
}
