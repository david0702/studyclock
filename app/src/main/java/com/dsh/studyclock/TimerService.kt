package com.dsh.studyclock

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dsh.studyclock.data.AppSettings
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.HabitRepo
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.RewardRepo
import com.dsh.studyclock.data.Segment
import com.dsh.studyclock.data.SegmentRepo
import com.dsh.studyclock.data.StudyDb
import com.dsh.studyclock.ui.Fmt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 计时进行中的前台服务：
 *  - 让系统知道"这个 App 正在干活"，降低被回收概率（保活）；
 *  - 常驻通知用系统 chronometer 显示当前段已走时长，带「还在学」和「暂停」快捷按钮；
 *  - 配合 AlarmManager（无需精确闹钟权限）按用户设置间隔弹「定时确认提醒」，
 *    支持在通知栏直接「还在学」「回退到上次确认」「按现在暂停」。
 *
 * 真正的时长仍以数据库时间戳为准，服务/进程被杀也不丢秒。
 */
class TimerService : Service() {

    private lateinit var repo: SegmentRepo
    private lateinit var habits: HabitRepo
    private lateinit var rewards: RewardRepo
    private lateinit var settings: AppSettings

    override fun onCreate() {
        super.onCreate()
        val db = StudyDb(applicationContext)
        repo = SegmentRepo(db)
        habits = HabitRepo(db)
        rewards = RewardRepo(db)
        settings = AppSettings(applicationContext)
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val now = System.currentTimeMillis()
        when (intent?.action) {
            ACTION_CONFIRM -> {
                val updated = repo.confirmRunning(now)
                cancelCheckInNotif()
                if (updated != null) {
                    startAsForeground(updated)
                    scheduleNextCheckIn(updated, now)
                    notifyAppChanged(extraAction = "confirmed")
                    return START_STICKY
                } else {
                    cancelAlarm()
                    stopForegroundNow()
                    return START_NOT_STICKY
                }
            }

            ACTION_PAUSE -> {
                val cur = repo.running()
                cancelCheckInNotif()
                cancelAlarm()
                if (cur != null) {
                    val flagged = ReminderMath.shouldFlagForReview(
                        cur.startMs, cur.effectiveConfirmedAt(), now, settings.unconfirmedAlertMin
                    )
                    val paused = repo.pause(now, flagPendingReview = flagged)
                    if (paused != null && !flagged) {
                        settleSafely(paused, now)
                    } else if (paused != null && flagged) {
                        postReviewReminderNotif(paused, now)
                    }
                    notifyAppChanged(pausedId = paused?.id ?: -1L, needsReview = flagged)
                }
                stopForegroundNow()
                return START_NOT_STICKY
            }

            ACTION_TRIM_PAUSE -> {
                val cur = repo.running()
                cancelCheckInNotif()
                cancelAlarm()
                if (cur != null) {
                    val trimEnd = ReminderMath.suggestedTrimEndMs(
                        cur.startMs, cur.effectiveConfirmedAt(), now, settings.checkInIntervalMin
                    )
                    val paused = repo.pauseTrimmedTo(trimEnd, now)
                    if (paused != null) {
                        settleSafely(paused, now)
                    }
                    notifyAppChanged(pausedId = paused?.id ?: -1L, needsReview = false)
                }
                stopForegroundNow()
                return START_NOT_STICKY
            }

            ACTION_CHECK_IN -> {
                val seg = repo.running()
                if (seg == null) {
                    cancelCheckInNotif()
                    cancelAlarm()
                    stopForegroundNow()
                    return START_NOT_STICKY
                }
                startAsForeground(seg)
                postCheckInNotif(seg, now)
                scheduleNextCheckIn(seg, now)
                return START_STICKY
            }

            else -> {
                // ACTION_SYNC 或系统重启服务（intent 为 null）
                val seg = repo.running()
                if (seg == null) {
                    cancelCheckInNotif()
                    cancelAlarm()
                    stopForegroundNow()
                    return START_NOT_STICKY
                }
                startAsForeground(seg)
                scheduleNextCheckIn(seg, now)
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun settleSafely(seg: Segment, now: Long) {
        val dayMath = DayMath(settings.rolloverHour)
        val todayKey = dayMath.studyDate(now).toString()
        val activeHabits = habits.habits().size
        val doneHabits = habits.checkedOn(todayKey).size
        rewards.settleSegment(seg, repo.all(), activeHabits, doneHabits, dayMath, now)
    }

    private fun startAsForeground(seg: Segment) {
        val type = if (Build.VERSION.SDK_INT >= 34) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIF_ID, buildRunningNotification(seg), type)
    }

    private fun stopForegroundNow() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildRunningNotification(seg: Segment): Notification {
        val openApp = openAppIntent(0)
        val confirmAction = PendingIntent.getService(
            this,
            10,
            Intent(this, TimerService::class.java).setAction(ACTION_CONFIRM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val pauseAction = PendingIntent.getService(
            this,
            11,
            Intent(this, TimerService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val interval = settings.checkInIntervalMin
        val statusSuffix = when {
            seg.confirmCount > 0 -> "已确认 ${clock(seg.effectiveConfirmedAt())}"
            interval > 0 -> "每 ${interval} 分提醒确认"
            else -> "点按回到 App"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("正在计时")
            .setContentText("从 ${clock(seg.startMs)} 开始 | $statusSuffix")
            .setUsesChronometer(true)
            .setWhen(seg.startMs)
            .setShowWhen(true)
            .setChronometerCountDown(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp)
            .addAction(0, "还在学", confirmAction)
            .addAction(0, "暂停并记一段", pauseAction)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun postCheckInNotif(seg: Segment, now: Long) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val unconfirmedMs = seg.unconfirmedDurationAt(now)
        val isOverdue = ReminderMath.shouldFlagForReview(
            seg.startMs, seg.effectiveConfirmedAt(), now, settings.unconfirmedAlertMin
        )
        val trimEnd = ReminderMath.suggestedTrimEndMs(
            seg.startMs, seg.effectiveConfirmedAt(), now, settings.checkInIntervalMin
        )
        val showTrim = (now - trimEnd) >= 5 * 60_000L && trimEnd > seg.startMs + 60_000L

        val title = if (isOverdue) {
            "超过 ${Fmt.dur(unconfirmedMs)} 未确认，忘关了吗？"
        } else {
            "还在学习吗？本段已走 ${Fmt.dur(seg.durationAt(now))}"
        }
        val body = if (isOverdue) {
            "确认仍在学，或一键回退到 ${clock(trimEnd)} 并暂停。"
        } else {
            "点「还在学」领小费并延后提醒，切去干别的了可以直接暂停。"
        }

        val channelId = if (settings.checkInAlertVibrate) CHECKIN_CHANNEL_ID else CHECKIN_SILENT_CHANNEL_ID

        val confirmIntent = PendingIntent.getService(
            this, 20,
            Intent(this, TimerService::class.java).setAction(ACTION_CONFIRM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val pauseIntent = PendingIntent.getService(
            this, 21,
            Intent(this, TimerService::class.java).setAction(ACTION_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val trimIntent = PendingIntent.getService(
            this, 22,
            Intent(this, TimerService::class.java).setAction(ACTION_TRIM_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent(1))
            .addAction(0, "还在学", confirmIntent)
            .addAction(0, "按现在暂停", pauseIntent)

        if (showTrim) {
            builder.addAction(0, "退到 ${clock(trimEnd)}", trimIntent)
        }
        nm.notify(CHECKIN_NOTIF_ID, builder.build())
    }

    private fun postReviewReminderNotif(seg: Segment, now: Long) {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val notif = NotificationCompat.Builder(this, CHECKIN_SILENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("已暂停，请回 App 核对时长")
            .setContentText("这段时长 ${Fmt.dur(seg.durationAt(now))} 超过未确认阈值，核对后发放奖励。")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(2))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        nm.notify(CHECKIN_NOTIF_ID, notif)
    }

    private fun cancelCheckInNotif() {
        getSystemService(NotificationManager::class.java)?.cancel(CHECKIN_NOTIF_ID)
    }

    private fun scheduleNextCheckIn(seg: Segment, now: Long) {
        val alarm = getSystemService(AlarmManager::class.java) ?: return
        val interval = settings.checkInIntervalMin
        val triggerAt = ReminderMath.nextCheckInTriggerMs(
            startMs = seg.startMs,
            lastConfirmedMs = seg.effectiveConfirmedAt(),
            nowMs = now,
            intervalMin = interval,
        )
        if (triggerAt == null) {
            cancelAlarm()
            return
        }
        // 如果之前已经弹过提醒且未超过阈值，从 now 算下一次间隔避免立刻重弹
        val safeTrigger = if (triggerAt < now + 30_000L) now + interval * 60_000L else triggerAt
        val pi = alarmPendingIntent()
        alarm.cancel(pi)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
    }

    private fun cancelAlarm() {
        getSystemService(AlarmManager::class.java)?.cancel(alarmPendingIntent())
    }

    private fun alarmPendingIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            this,
            99,
            Intent(this, TimerCheckReceiver::class.java)
                .setAction(TimerCheckReceiver.ACTION_CHECK_IN_ALARM),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun openAppIntent(requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            this,
            requestCode,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "计时进行中",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "正计时进行时的常驻通知"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHECKIN_CHANNEL_ID,
                "防忘关定时确认",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "长时间学习未确认时提醒是否忘记暂停"
                enableVibration(true)
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHECKIN_SILENT_CHANNEL_ID,
                "防忘关提醒（静默）",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "无震动静音版的确认与核对通知"
                enableVibration(false)
                setSound(null, null)
            }
        )
    }

    private fun notifyAppChanged(
        extraAction: String = "",
        pausedId: Long = -1L,
        needsReview: Boolean = false,
    ) {
        sendBroadcast(
            Intent(ACTION_TIMER_CHANGED).setPackage(packageName).apply {
                putExtra(EXTRA_ACTION, extraAction)
                putExtra(EXTRA_PAUSED_ID, pausedId)
                putExtra(EXTRA_NEEDS_REVIEW, needsReview)
            }
        )
    }

    private fun clock(ms: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))

    companion object {
        private const val CHANNEL_ID = "timer_running"
        private const val CHECKIN_CHANNEL_ID = "timer_checkin_v1"
        private const val CHECKIN_SILENT_CHANNEL_ID = "timer_checkin_silent_v1"
        private const val NOTIF_ID = 1001
        private const val CHECKIN_NOTIF_ID = 1002

        const val ACTION_SYNC = "com.dsh.studyclock.action.SYNC"
        const val ACTION_CONFIRM = "com.dsh.studyclock.action.CONFIRM_STUDYING"
        const val ACTION_CHECK_IN = "com.dsh.studyclock.action.CHECK_IN_TICK"
        const val ACTION_PAUSE = "com.dsh.studyclock.action.PAUSE_FROM_NOTIFICATION"
        const val ACTION_TRIM_PAUSE = "com.dsh.studyclock.action.TRIM_PAUSE_FROM_NOTIFICATION"
        const val ACTION_TIMER_CHANGED = "com.dsh.studyclock.action.TIMER_CHANGED"

        const val EXTRA_ACTION = "extra_action"
        const val EXTRA_PAUSED_ID = "extra_paused_id"
        const val EXTRA_NEEDS_REVIEW = "extra_needs_review"

        /** 开始/刷新前台服务及定时确认闹钟（幂等）。 */
        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TimerService::class.java).setAction(ACTION_SYNC),
            )
        }

        /** 主动通知服务更新提醒（如用户在设置里改了间隔、或在 App 里点了「还在学」）。 */
        fun refreshAlarm(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TimerService::class.java).setAction(ACTION_SYNC),
            )
        }

        /** 调试用：立刻触发一次防忘确认通知（仅 debug 入口调用）。 */
        fun triggerCheckInNow(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, TimerService::class.java).setAction(ACTION_CHECK_IN),
            )
        }

        fun stop(context: Context) {
            val alarm = context.getSystemService(AlarmManager::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                99,
                Intent(context, TimerCheckReceiver::class.java)
                    .setAction(TimerCheckReceiver.ACTION_CHECK_IN_ALARM),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarm?.cancel(pi)
            context.getSystemService(NotificationManager::class.java)?.cancel(CHECKIN_NOTIF_ID)
            context.stopService(Intent(context, TimerService::class.java))
        }
    }
}
