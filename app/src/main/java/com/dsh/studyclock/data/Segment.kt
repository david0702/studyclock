package com.dsh.studyclock.data

/**
 * 一条学习分段记录。
 *
 * [endMs] 为 null 表示这一段正在进行中（还没有暂停）。
 * [category] 是"大类"：一个短标签（如「数学」「英语」），会显示在周历色块上，可为空。
 * [note] 是"小类/备注"：自由文本，写具体做了什么。
 * [lastConfirmedMs] 记录最近一次确认「还在学」的时间戳（0 表示沿用 startMs）。
 * [confirmCount] 本段内主动点过几次「还在学」（结算时有小费奖励）。
 * [pendingReview] 若在超时未确认时暂停，先标记为待核对，核对/修剪前不发放奖励。
 *
 * 时长一律由时间戳推导，不做累加，所以进程被杀、手机重启都不会丢时间。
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
) {
    val isRunning: Boolean get() = endMs == null

    fun endAt(now: Long): Long = endMs ?: now

    fun durationAt(now: Long): Long = (endAt(now) - startMs).coerceAtLeast(0L)

    /** 有效确认时刻：没点过确认就按 startMs 算。 */
    fun effectiveConfirmedAt(): Long = if (lastConfirmedMs > startMs) lastConfirmedMs else startMs

    /** 自上次确认至今已经过去多久（用于防忘关判定）。 */
    fun unconfirmedDurationAt(now: Long): Long =
        (endAt(now) - effectiveConfirmedAt()).coerceAtLeast(0L)

    /** 是否计入学习奖励/连胜/宝箱（运行中或待核对的段不计）。 */
    fun isEligibleForReward(): Boolean =
        !isRunning && !pendingReview && endMs != null && (endMs - startMs) >= 60_000L
}
