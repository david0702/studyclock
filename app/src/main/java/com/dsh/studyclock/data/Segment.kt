package com.dsh.studyclock.data

/**
 * 一条学习分段记录。
 *
 * [endMs] 为 null 表示这一段正在进行中（还没有暂停）。
 * [category] 是"大类"：短标签（如「电路」「英语」），会显示在周历色块上，可为空。
 * [note] 是"小类/备注"：自由文本，写具体做了什么。
 * [lastConfirmedMs] 最近一次确认「还在学」的时间戳（0 表示沿用 startMs）。
 * [confirmCount] 本段内主动点过几次「还在学」。
 * [pendingReview] 超时未确认时暂停会置为 true，核对前暂不计入图鉴。
 * [wasTrimmed] 曾经诚实地回退/修剪过结束时间（用于图鉴「诚实」条目）。
 */
data class Segment(
    val id: Long,
    val startMs: Long,
    val endMs: Long?,
    val note: String,
    val category: String = "",
    val lastConfirmedMs: Long = 0L,
    val confirmCount: Int = 0,
    val pendingReview: Boolean = false,
    val wasTrimmed: Boolean = false,
) {
    val isRunning: Boolean get() = endMs == null

    fun endAt(now: Long): Long = endMs ?: now

    fun durationAt(now: Long): Long = (endAt(now) - startMs).coerceAtLeast(0L)

    fun effectiveConfirmedAt(): Long = if (lastConfirmedMs > startMs) lastConfirmedMs else startMs

    fun unconfirmedDurationAt(now: Long): Long =
        (endAt(now) - effectiveConfirmedAt()).coerceAtLeast(0L)

    /** 是否为已定长、已核对、且 ≥1 分钟的有效专注记录（计入图鉴）。 */
    fun isValidCompleted(): Boolean =
        !isRunning && !pendingReview && endMs != null && (endMs - startMs) >= 60_000L
}
