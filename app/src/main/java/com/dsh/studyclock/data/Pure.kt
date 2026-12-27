package com.dsh.studyclock.data

import java.time.LocalDate

/**
 * 纯函数区：不依赖 Android，方便用 JVM 单元测试（`gradle test` 秒级回归）。
 * UI 与仓库层都调这里的实现，避免逻辑漂移。
 */

/** 比较 "1.10.1" 这类版本号，宽松处理非数字段。 */
fun isNewerVersion(candidate: String, current: String): Boolean {
    fun parts(v: String) = v.trim().split(".", "-", "+")
        .mapNotNull { it.toIntOrNull() }
        .let { it + List(maxOf(0, 3 - it.size)) { 0 } }

    val a = parts(candidate)
    val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

/** 每日必做清单的统计逻辑。 */
object HabitStats {

    /** 连续完成天数：今天还没打勾则从昨天往前算（今天不算断）。 */
    fun streak(days: Set<String>, today: LocalDate): Int {
        var d = today
        if (!days.contains(d.toString())) d = d.minusDays(1)
        var n = 0
        while (days.contains(d.toString())) {
            n++
            d = d.minusDays(1)
        }
        return n
    }

    /** 最近 [count] 天（含今天）是否完成，从旧到新。 */
    fun lastNDays(days: Set<String>, today: LocalDate, count: Int): List<Boolean> =
        (count - 1 downTo 0).map { back -> days.contains(today.minusDays(back.toLong()).toString()) }
}

/** 防忘关定时提醒与起止时间校验逻辑。 */
object ReminderMath {

    /**
     * 计算下一次定时确认唤醒时刻。
     * @return 若提醒关闭则返回 null
     */
    fun nextCheckInTriggerMs(
        startMs: Long,
        lastConfirmedMs: Long,
        nowMs: Long,
        intervalMin: Int,
    ): Long? {
        if (intervalMin <= 0) return null
        val step = intervalMin * 60_000L
        val anchor = if (lastConfirmedMs > startMs) lastConfirmedMs else startMs
        val candidate = anchor + step
        // 如果已经过了预期时刻（如 Doze 延迟或刚改设置），留 60 秒缓冲再提醒，避免立即连环弹
        return if (candidate > nowMs + 5_000L) candidate else nowMs + 60_000L
    }

    /** 是否应判定为「疑似忘关」（未确认尾段达到阈值）。 */
    fun shouldFlagForReview(
        startMs: Long,
        lastConfirmedMs: Long,
        endMs: Long,
        alertMin: Int,
    ): Boolean {
        if (alertMin <= 0) return false
        val anchor = if (lastConfirmedMs > startMs) lastConfirmedMs else startMs
        return (endMs - anchor) >= alertMin * 60_000L
    }

    /**
     * 通知栏点「回退到上次确认」时的推荐结束时刻：
     * - 如果期间点过「还在学」，回到 lastConfirmedMs；
     * - 如果一次没点过，回到 startMs + intervalMin（上限不超过 endMs）。
     */
    fun suggestedTrimEndMs(
        startMs: Long,
        lastConfirmedMs: Long,
        endMs: Long,
        intervalMin: Int,
    ): Long {
        if (lastConfirmedMs > startMs + 60_000L) return lastConfirmedMs.coerceAtMost(endMs)
        val fallback = if (intervalMin > 0) startMs + intervalMin * 60_000L else startMs + 60 * 60_000L
        return fallback.coerceIn(startMs + 60_000L, endMs)
    }

    /** 校验修改后的分段起止时间，返回中文错误提示或 null（合法）。 */
    fun validateSegmentTimes(
        startMs: Long,
        endMs: Long?,
        nowMs: Long,
        isRunning: Boolean,
    ): String? {
        if (startMs > nowMs) return "开始时间不能晚于现在"
        if (!isRunning) {
            if (endMs == null) return "结束时间不能为空"
            if (endMs > nowMs + 60_000L) return "结束时间不能晚于现在"
            if (endMs <= startMs) return "结束时间必须晚于开始时间"
            if (endMs - startMs < SegmentRepo.DISCARD_UNDER_MS) return "时长至少需要 1 秒"
        }
        return null
    }
}

/** CSV 单元格转义（含逗号/引号/换行时加引号并转义）。 */
fun csvCell(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else value
