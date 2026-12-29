package com.nandik.chibicharge

import com.nandik.chibicharge.battery.*
import com.nandik.chibicharge.characters.Pack
import org.junit.Assert.*
import org.junit.Test

class BatteryTest {
    @Test fun allLevelsAndThresholds() {
        val bands = mapOf(0..9 to Mood.CRITICAL, 10..19 to Mood.LOW, 20..49 to Mood.MEDIUM,
            50..79 to Mood.NORMAL, 80..99 to Mood.HIGH, 100..100 to Mood.FULL)
        for ((range, expected) in bands) for (level in range) {
            assertEquals(expected, Reading(level).mood)
            assertEquals("$level%", Reading(level).text)
        }
    }

    @Test fun chargingOverridesBands() {
        for (level in listOf(5, 50, 99)) assertEquals(Mood.CHARGING, Reading(level, true).mood)
    }

    @Test fun fullHasPriority() {
        assertEquals(Mood.FULL, Reading(100, true).mood)
        assertEquals(Mood.FULL, Reading(81, true, full = true).mood)
    }

    @Test fun pauseAndDisconnect() {
        val paused = Reading(80, plugged = true)
        assertEquals(Mood.HIGH, paused.mood)
        assertEquals(Mood.HIGH, paused.copy(plugged = false).mood)
        assertNotEquals(paused.status, paused.copy(plugged = false).status)
    }

    @Test fun invalidAndScaled() {
        assertEquals(-1, percent(1, 0))
        assertEquals(-1, percent(-1, 100))
        assertEquals(-1, percent(101, 100))
        assertNull(Reading(-1).mood)
        assertNull(Reading(101).mood)
        assertEquals(75, percent(150, 200))
        assertEquals(99, percent(999, 1000))
    }

    @Test fun rapidPackSwitching() {
        val ids = Pack.entries.flatMap { p -> Mood.entries.map { p.resource(it) } }
        assertEquals(14, ids.toSet().size)
        repeat(500) { i ->
            val pack = Pack.entries[i % 2]
            val mood = Mood.entries[i % 7]
            assertEquals(ids[i % 2 * 7 + i % 7], pack.resource(mood))
            assertEquals(mood, mood.example().mood)
        }
    }
}
