package com.bytemastermind.smartalarm

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SmartAlarmApp : Application() {
    val alarm by lazy { SmartAlarm(this) }
}

val Context.smartAlarm get() = (applicationContext as SmartAlarmApp).alarm

class SmartAlarm(private val context: Context) {
    private val prefs = context.getSharedPreferences("alarm", Context.MODE_PRIVATE)
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val ringIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, AlarmReceiver::class.java), PendingIntent.FLAG_IMMUTABLE,
    )
    private val mutableState = MutableStateFlow(load())
    val state: StateFlow<SleepState> = mutableState.asStateFlow()

    @Synchronized
    fun update(change: (SleepState) -> SleepState) {
        val new = change(state.value)
        save(new)
        schedule(new.ringAt)
        mutableState.value = new
    }

    fun setEnabled(enabled: Boolean) {
        update { it.copy(enabled = enabled).reset(System.currentTimeMillis()) }
        syncTracking()
    }

    fun restore() {
        val now = System.currentTimeMillis()
        update { if ((it.ringAt ?: now) < now) it.reset(now) else it }
        syncTracking()
    }

    private fun syncTracking() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "tracking", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<TrackingWorker>().build(),
        )
    }

    private fun schedule(ringAt: Long?) {
        if (ringAt == null) alarmManager.cancel(ringIntent)
        else alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(ringAt, context.openAppIntent()), ringIntent)
    }

    private fun load(): SleepState {
        val default = SleepState()
        return SleepState(
            enabled = prefs.getBoolean("enabled", default.enabled),
            target = prefs.getLong("target", default.target.inWholeMilliseconds).milliseconds,
            slept = prefs.getLong("slept", 0).milliseconds,
            asleepSince = if (prefs.contains("asleepSince")) prefs.getLong("asleepSince", 0) else null,
            lastChange = prefs.getLong("lastChange", 0),
        )
    }

    private fun save(state: SleepState) {
        prefs.edit().apply {
            putBoolean("enabled", state.enabled)
            putLong("target", state.target.inWholeMilliseconds)
            putLong("slept", state.slept.inWholeMilliseconds)
            if (state.asleepSince == null) remove("asleepSince") else putLong("asleepSince", state.asleepSince)
            putLong("lastChange", state.lastChange)
        }.commit()
    }
}

fun Context.openAppIntent(): PendingIntent = PendingIntent.getActivity(
    this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
)
