package com.dsh.studyclock.data

import android.content.Context

class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("studyclock_settings", Context.MODE_PRIVATE)

    /** 每天几点换日（0–6）。默认 0 点，夜猫子可以改成 3、4 点。 */
    var rolloverHour: Int
        get() = prefs.getInt(KEY_ROLLOVER, 0).coerceIn(0, 6)
        set(value) = prefs.edit().putInt(KEY_ROLLOVER, value.coerceIn(0, 6)).apply()

    /** 定时确认「还在学」的提醒间隔（分钟）。0 表示关闭，默认 60 分钟。 */
    var checkInIntervalMin: Int
        get() = prefs.getInt(KEY_CHECKIN_INTERVAL, DEFAULT_CHECKIN_MIN).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_CHECKIN_INTERVAL, value.coerceAtLeast(0)).apply()

    /** 超过多少分钟未确认就判定为「疑似忘关」（暂停时弹核对窗、暂停发放奖励）。0 表示关闭，默认 120 分钟。 */
    var unconfirmedAlertMin: Int
        get() = prefs.getInt(KEY_UNCONFIRMED_ALERT, DEFAULT_ALERT_MIN).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_UNCONFIRMED_ALERT, value.coerceAtLeast(0)).apply()

    /** 确认提醒通知是否震动/提示（关闭则静默仅弹出通知）。 */
    var checkInAlertVibrate: Boolean
        get() = prefs.getBoolean(KEY_CHECKIN_VIBRATE, true)
        set(value) = prefs.edit().putBoolean(KEY_CHECKIN_VIBRATE, value).apply()

    /** 暂停并结算奖励时是否弹出结算卡片（<1 分钟的段本就不会弹）。 */
    var showSettlementPopup: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SETTLEMENT, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_SETTLEMENT, value).apply()

    var longRunWarnedFor: Long
        get() = prefs.getLong(KEY_LONG_RUN_WARNED, -1L)
        set(value) = prefs.edit().putLong(KEY_LONG_RUN_WARNED, value).apply()

    /** 上次自动检查更新的时间（用于节流，默认 6 小时一次）。 */
    var lastUpdateCheckAt: Long
        get() = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, value).apply()

    companion object {
        private const val KEY_ROLLOVER = "rollover_hour"
        private const val KEY_CHECKIN_INTERVAL = "checkin_interval_min"
        private const val KEY_UNCONFIRMED_ALERT = "unconfirmed_alert_min"
        private const val KEY_CHECKIN_VIBRATE = "checkin_alert_vibrate"
        private const val KEY_SHOW_SETTLEMENT = "show_settlement_popup"
        private const val KEY_LONG_RUN_WARNED = "long_run_warned_id"
        private const val KEY_LAST_UPDATE_CHECK = "last_update_check_at"

        const val DEFAULT_CHECKIN_MIN = 60
        const val DEFAULT_ALERT_MIN = 120
        const val UPDATE_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

        val CHECKIN_OPTIONS = listOf(0, 30, 45, 60, 90, 120, 180)
        val ALERT_OPTIONS = listOf(0, 90, 120, 180, 240, 360)
    }
}
