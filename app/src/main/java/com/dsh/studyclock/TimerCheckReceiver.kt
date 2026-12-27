package com.dsh.studyclock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 定时确认提醒的闹钟接收器。
 * 收到 AlarmManager 唤醒后，转交给 TimerService 弹出/刷新「还在学吗？」提醒通知。
 */
class TimerCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_CHECK_IN_ALARM) return
        val svc = Intent(context, TimerService::class.java).setAction(TimerService.ACTION_CHECK_IN)
        runCatching {
            androidx.core.content.ContextCompat.startForegroundService(context, svc)
        }
    }

    companion object {
        const val ACTION_CHECK_IN_ALARM = "com.dsh.studyclock.action.CHECK_IN_ALARM"
    }
}
