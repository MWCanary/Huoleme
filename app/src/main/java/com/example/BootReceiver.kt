package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            val appContext = context.applicationContext
            val userManager = appContext.getSystemService(Context.USER_SERVICE) as? UserManager
            if (userManager != null && !userManager.isUserUnlocked) {
                return
            }

            try {
                // 1. Reschedule Daily Alarm
                val hour = getNotificationHour(appContext)
                val minute = getNotificationMinute(appContext)
                AlarmScheduler.scheduleDailyCheck(appContext, hour, minute)

                // 2. Start Foreground Service if enabled
                if (getForegroundServiceEnabled(appContext)) {
                    LifelineForegroundService.start(appContext)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
