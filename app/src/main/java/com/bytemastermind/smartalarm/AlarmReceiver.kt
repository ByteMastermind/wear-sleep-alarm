package com.bytemastermind.smartalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> context.smartAlarm.restore()
            else -> {
                context.startForegroundService(Intent(context, RingService::class.java))
                context.smartAlarm.update { it.reset(System.currentTimeMillis()) }
            }
        }
    }
}
