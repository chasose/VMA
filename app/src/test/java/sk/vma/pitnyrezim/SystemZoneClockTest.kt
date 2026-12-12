package sk.vma.pitnyrezim

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.TimeZone

class SystemZoneClockTest {
    @Test
    fun zoneFollowsDefaultZoneChanges() {
        val original = TimeZone.getDefault()
        try {
            val clock = SystemZoneClock()
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Bratislava"))
            assertEquals(ZoneId.of("Europe/Bratislava"), clock.zone)
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertEquals(ZoneId.of("America/New_York"), clock.zone)
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun withZoneKeepsFixedZoneAndInstantIsNow() {
        val clock = SystemZoneClock().withZone(ZoneId.of("UTC"))
        assertEquals(ZoneId.of("UTC"), clock.zone)
        val before = System.currentTimeMillis()
        val t = SystemZoneClock().millis()
        assertEquals(true, t >= before && t <= System.currentTimeMillis())
    }
}
