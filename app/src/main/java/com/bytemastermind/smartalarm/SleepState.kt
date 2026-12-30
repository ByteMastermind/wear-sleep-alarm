package com.bytemastermind.smartalarm

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private val NEW_NIGHT_GAP = 2.hours

// timestamps in epoch millis
data class SleepState(
    val enabled: Boolean = false,
    val target: Duration = 7.5.hours,
    val slept: Duration = Duration.ZERO,
    val asleepSince: Long? = null,
    val lastChange: Long = 0,
) {
    val ringAt: Long?
        get() = asleepSince?.plus((target - slept).inWholeMilliseconds)

    fun fellAsleep(at: Long): SleepState {
        if (!enabled || asleepSince != null) return this
        val start = maxOf(at, lastChange)
        val newNight = (start - lastChange).milliseconds > NEW_NIGHT_GAP
        return copy(slept = if (newNight) Duration.ZERO else slept, asleepSince = start, lastChange = start)
    }

    fun wokeUp(at: Long): SleepState {
        val start = asleepSince ?: return this
        val end = maxOf(at, start)
        return copy(slept = slept + (end - start).milliseconds, asleepSince = null, lastChange = end)
    }

    fun reset(now: Long) = copy(slept = Duration.ZERO, asleepSince = null, lastChange = now)

    fun withTarget(target: Duration) = copy(target = target.coerceIn(30.minutes, 12.hours))
}
