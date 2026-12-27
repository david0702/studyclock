package com.dsh.studyclock.data

import java.time.LocalDate

/**
 * 纯函数区：不依赖 Android，方便用 JVM 单元测试（`gradle test` 秒级回归）。
 */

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

/**
 * 多选「大类」标签编解码：
 * - 数据库仍复用 segments.category 文本列，用中文顿号「、」拼接，完全兼容历史单标签记录；
 * - 解析时兼容「、」「,」「，」「/」「;」「；」，自动去空、去重并限制单个标签最多 6 字。
 */
object CategoryCodec {
    const val SEPARATOR = "、"
    const val MAX_TAG_LEN = 6
    private val SPLIT_REGEX = Regex("[、,，/;；]+")

    fun parse(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        raw.split(SPLIT_REGEX).forEach { part ->
            val cleaned = part.trim().take(MAX_TAG_LEN)
            if (cleaned.isNotEmpty()) seen.add(cleaned)
        }
        return seen.toList()
    }

    fun format(tags: Collection<String>): String {
        val seen = LinkedHashSet<String>()
        tags.forEach { part ->
            parse(part).forEach { seen.add(it) }
        }
        return seen.joinToString(SEPARATOR)
    }

    fun toggle(selected: List<String>, tag: String): List<String> {
        val cleaned = tag.trim().take(MAX_TAG_LEN)
        if (cleaned.isEmpty()) return selected
        return if (selected.contains(cleaned)) selected.filterNot { it == cleaned }
        else selected + cleaned
    }

    fun addFromInput(selected: List<String>, input: String): List<String> {
        val incoming = parse(input)
        if (incoming.isEmpty()) return selected
        val out = LinkedHashSet(selected)
        out.addAll(incoming)
        return out.toList()
    }
}

object HabitStats {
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

    fun lastNDays(days: Set<String>, today: LocalDate, count: Int): List<Boolean> =
        (count - 1 downTo 0).map { back -> days.contains(today.minusDays(back.toLong()).toString()) }
}

object ReminderMath {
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
        return if (candidate > nowMs + 5_000L) candidate else nowMs + 60_000L
    }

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

/** 热更新资源包安全校验与版本判定（纯函数，方便 JVM 单测）。 */
object BundleMath {

    /** 防止 zip-slip 路径穿越：拒绝绝对路径、反斜杠、`..` 与空名。 */
    fun isSafeEntryPath(rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        if (name.startsWith("/") || name.startsWith("\\")) return false
        if (name.contains("\\") || name.contains(':')) return false
        val segments = name.split('/')
        return segments.none { it == ".." || it.contains('\u0000') }
    }

    /** 是否应安装候选热更新包。 */
    fun shouldApplyUpdate(
        candidateVersion: Int,
        currentVersion: Int,
        minAppVersion: String,
        hostAppVersion: String,
        isBadVersion: Boolean,
    ): Boolean {
        if (candidateVersion <= currentVersion) return false
        if (isBadVersion) return false
        if (minAppVersion.isNotBlank() && isNewerVersion(minAppVersion, hostAppVersion)) return false
        return true
    }
}

fun csvCell(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else value
