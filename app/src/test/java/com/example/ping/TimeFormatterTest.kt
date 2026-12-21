package com.example.ping

import com.example.ping.domain.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeFormatterTest {

    @Test
    fun formatRelativeTime_handlesAllRanges() {
        val now = 1_700_000_000_000L
        assertEquals("Just now", TimeFormatter.formatRelativeTime(now - 10_000L, now))
        assertEquals("5m ago", TimeFormatter.formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("3h ago", TimeFormatter.formatRelativeTime(now - 3 * 3_600_000L, now))
        assertEquals("Yesterday", TimeFormatter.formatRelativeTime(now - 26 * 3_600_000L, now))
        assertEquals("4d ago", TimeFormatter.formatRelativeTime(now - 4 * 86_400_000L, now))
        assertEquals("Unknown", TimeFormatter.formatRelativeTime(0L, now))
    }

    @Test
    fun formatDayBucket_classifiesTodayYesterdayAndEarlier() {
        val now = 1_700_000_000_000L
        assertEquals("Today", TimeFormatter.formatDayBucket(now - 60_000L, now))
        assertEquals("Yesterday", TimeFormatter.formatDayBucket(now - 86_400_000L, now))
        assertEquals("Earlier", TimeFormatter.formatDayBucket(now - 5 * 86_400_000L, now))
    }

    @Test
    fun isoConversion_roundTripsCleanly() {
        val original = 1_700_000_123_456L
        val iso = TimeFormatter.formatEpochMillisToIso(original)
        val parsed = TimeFormatter.parseIsoToEpochMillis(iso)
        assertEquals(original, parsed)
    }

    @Test
    fun parseIsoToEpochMillis_supportsSupabaseMicrosecondTimestamps() {
        val parsed = TimeFormatter.parseIsoToEpochMillis("2025-09-11T12:24:03.123456+00:00")
        assertTrue(parsed > 0L)
    }

    @Test
    fun parseIsoToEpochMillis_returnsZeroOnBlankOrInvalid() {
        assertEquals(0L, TimeFormatter.parseIsoToEpochMillis(null))
        assertEquals(0L, TimeFormatter.parseIsoToEpochMillis(""))
        assertEquals(0L, TimeFormatter.parseIsoToEpochMillis("not-a-timestamp"))
    }
}
