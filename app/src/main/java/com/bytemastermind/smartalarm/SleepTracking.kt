package com.bytemastermind.smartalarm

import android.content.Context
import androidx.health.services.client.HealthServices
import androidx.health.services.client.HealthServicesException
import androidx.health.services.client.PassiveListenerService
import androidx.health.services.client.clearPassiveListenerService
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.data.UserActivityInfo
import androidx.health.services.client.data.UserActivityState
import androidx.health.services.client.setPassiveListenerService
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class SleepListenerService : PassiveListenerService() {
    override fun onUserActivityInfoReceived(info: UserActivityInfo) {
        val at = info.stateChangeTime.toEpochMilli()
        when (info.userActivityState) {
            UserActivityState.USER_ACTIVITY_ASLEEP -> smartAlarm.update { it.fellAsleep(at) }
            UserActivityState.USER_ACTIVITY_PASSIVE,
            UserActivityState.USER_ACTIVITY_EXERCISE -> smartAlarm.update { it.wokeUp(at) }
        }
    }
}

class TrackingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val client = HealthServices.getClient(applicationContext).passiveMonitoringClient
        val config = PassiveListenerConfig.builder().setShouldUserActivityInfoBeRequested(true).build()
        return try {
            if (applicationContext.smartAlarm.state.value.enabled) {
                client.setPassiveListenerService(SleepListenerService::class.java, config)
            } else {
                client.clearPassiveListenerService()
            }
            Result.success()
        } catch (_: HealthServicesException) {
            Result.retry()
        }
    }
}
