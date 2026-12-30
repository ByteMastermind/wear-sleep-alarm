package com.bytemastermind.smartalarm

import android.content.Intent
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.UserActivityState
import androidx.health.services.client.getCapabilities
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatchTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val alarm = context.smartAlarm

    private fun fallAsleep(ringIn: Long) = alarm.update {
        val now = System.currentTimeMillis()
        SleepState(enabled = true).run { fellAsleep(now + ringIn - target.inWholeMilliseconds) }
    }

    @Test
    fun watchReportsSleep() = runBlocking {
        val capabilities = HealthServices.getClient(context).passiveMonitoringClient.getCapabilities()
        assertTrue(UserActivityState.USER_ACTIVITY_ASLEEP in capabilities.supportedUserActivityStates)
    }

    @Test
    fun ringsAfterTargetSleep() = runBlocking {
        fallAsleep(ringIn = 5_000)
        withTimeout(30.seconds) { RingService.ringing.first { it } }
        delay(3.seconds)
        context.stopService(Intent(context, RingService::class.java))
        withTimeout(5.seconds) { RingService.ringing.first { !it } }
        Unit
    }

    @Test
    fun staysSilentWhenUpEarlier() = runBlocking {
        fallAsleep(ringIn = 5_000)
        alarm.update { it.wokeUp(System.currentTimeMillis()) }
        delay(10.seconds)
        assertFalse(RingService.ringing.value)
    }
}
