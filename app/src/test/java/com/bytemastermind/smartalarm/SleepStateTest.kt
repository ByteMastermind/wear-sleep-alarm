package com.bytemastermind.smartalarm

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepStateTest {
    private val bedtime = 1_000_000_000_000
    private val on = SleepState(enabled = true, target = 7.5.hours, lastChange = bedtime)

    private fun after(duration: Duration) = bedtime + duration.inWholeMilliseconds

    @Test
    fun ringsAfterTargetSleep() {
        assertEquals(after(8.hours), on.fellAsleep(after(30.minutes)).ringAt)
    }

    @Test
    fun staysSilentWhenUpEarlier() {
        assertNull(on.fellAsleep(bedtime).wokeUp(after(6.hours)).ringAt)
    }

    @Test
    fun shortWakeUpPausesCountdown() {
        val state = on.fellAsleep(bedtime).wokeUp(after(3.hours)).fellAsleep(after(3.5.hours))
        assertEquals(after(8.hours), state.ringAt)
    }

    @Test
    fun longWakeUpStartsNewNight() {
        val state = on.fellAsleep(bedtime).wokeUp(after(1.hours)).fellAsleep(after(6.hours))
        assertEquals(after(13.5.hours), state.ringAt)
    }

    @Test
    fun repeatedAsleepKeepsStart() {
        val state = on.fellAsleep(bedtime)
        assertEquals(state, state.fellAsleep(after(1.hours)))
    }

    @Test
    fun staleAsleepAfterRingingDoesNotRingAgain() {
        val state = on.fellAsleep(bedtime).reset(after(7.5.hours)).fellAsleep(bedtime)
        assertEquals(after(15.hours), state.ringAt)
    }

    @Test
    fun ignoresSleepWhenOff() {
        assertNull(on.copy(enabled = false).fellAsleep(bedtime).ringAt)
    }

    @Test
    fun targetStaysInRange() {
        assertEquals(12.hours, on.withTarget(20.hours).target)
        assertEquals(30.minutes, on.withTarget(Duration.ZERO).target)
    }
}
