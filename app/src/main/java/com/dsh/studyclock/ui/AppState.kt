package com.dsh.studyclock.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dsh.studyclock.data.AchievementState
import com.dsh.studyclock.data.AppSettings
import com.dsh.studyclock.data.ChestState
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.GachaResult
import com.dsh.studyclock.data.HabitRepo
import com.dsh.studyclock.data.LootResult
import com.dsh.studyclock.data.QuestState
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.RewardRepo
import com.dsh.studyclock.data.RewardSnapshot
import com.dsh.studyclock.data.Segment
import com.dsh.studyclock.data.SegmentRepo
import com.dsh.studyclock.data.SettlementResult
import com.dsh.studyclock.data.ShopItem
import java.time.LocalDate

/** 周历里的一块（可能只是某条跨天记录在本天被裁切出来的部分）。 */
class WeekBlock(
    val segmentId: Long,
    val startMs: Long,
    val endMs: Long,
    val note: String,
    val category: String,
    val isRunning: Boolean,
    val colorIndex: Int,
)

class DayColumn(
    val date: LocalDate,
    val windowStart: Long,
    val windowEnd: Long,
    val totalMs: Long,
    val blocks: List<WeekBlock>,
)

/**
 * 全部 UI 状态的唯一来源。时间一律从时间戳推导，tick() 只负责触发重绘。
 */
class AppState(
    private val repo: SegmentRepo,
    private val habits: HabitRepo,
    private val rewards: RewardRepo,
    private val settings: AppSettings,
) {
    var rolloverHour by mutableIntStateOf(settings.rolloverHour)
        private set

    var checkInIntervalMin by mutableIntStateOf(settings.checkInIntervalMin)
        private set

    var unconfirmedAlertMin by mutableIntStateOf(settings.unconfirmedAlertMin)
        private set

    var checkInAlertVibrate by mutableStateOf(settings.checkInAlertVibrate)
        private set

    var showSettlementPopup by mutableStateOf(settings.showSettlementPopup)
        private set

    var dayMath by mutableStateOf(DayMath(settings.rolloverHour))
        private set

    var now by mutableStateOf(System.currentTimeMillis())
        private set

    var running by mutableStateOf<Segment?>(null)
        private set

    var todaySegments by mutableStateOf<List<Segment>>(emptyList())
        private set

    var pendingReviews by mutableStateOf<List<Segment>>(emptyList())
        private set

    var rewardSnapshot by mutableStateOf<RewardSnapshot?>(null)
        private set

    var todayStart by mutableStateOf(0L)
        private set

    var todayEnd by mutableStateOf(1L)
        private set

    /** 数据版本号：任何写操作后 +1，用来让周历等页面重新查询与触发备份。 */
    var version by mutableIntStateOf(0)
        private set

    // 临时弹窗状态（由用户主动操作触发）
    var reviewingSegment by mutableStateOf<Segment?>(null)
    var lastSettlement by mutableStateOf<SettlementResult?>(null)
    var lastLoot by mutableStateOf<LootResult?>(null)
    var lastGacha by mutableStateOf<GachaResult?>(null)

    val isRunning: Boolean get() = running != null

    /** 当前这一段的实时时长；没在计时就是 0。 */
    val currentSessionMs: Long
        get() = running?.let { (now - it.startMs).coerceAtLeast(0L) } ?: 0L

    /** 自上次确认至今的未确认时长。 */
    val unconfirmedMs: Long
        get() = running?.unconfirmedDurationAt(now) ?: 0L

    /** 下一次定时确认时刻（null 表示关闭）。 */
    val nextCheckInMs: Long?
        get() = running?.let {
            ReminderMath.nextCheckInTriggerMs(
                it.startMs, it.effectiveConfirmedAt(), now, checkInIntervalMin
            )
        }

    /** 今日累计（只算落在今天这个学习日内的时间）。 */
    val todayTotalMs: Long
        get() {
            if (todayEnd <= todayStart) return 0L
            return todaySegments.sumOf { seg ->
                val s = maxOf(seg.startMs, todayStart)
                val e = minOf(seg.endAt(now), todayEnd)
                (e - s).coerceAtLeast(0L)
            }
        }

    /** 是否已超过「未确认提醒阈值」（不再硬编码 4 小时）。 */
    val isUnconfirmedOverdue: Boolean
        get() {
            val seg = running ?: return false
            return ReminderMath.shouldFlagForReview(
                seg.startMs, seg.effectiveConfirmedAt(), now, unconfirmedAlertMin
            )
        }

    fun refresh() {
        val t = System.currentTimeMillis()
        now = t
        val allSegs = repo.all()
        rewards.ensureAutoFreeze(allSegs, dayMath, t)
        running = allSegs.lastOrNull { it.isRunning }
        pendingReviews = allSegs.filter { !it.isRunning && it.pendingReview }.sortedByDescending { it.startMs }
        todayStart = dayMath.dayStart(t)
        todayEnd = dayMath.dayEnd(t)
        todaySegments = allSegs.filter { seg ->
            val end = seg.endAt(t)
            seg.startMs < todayEnd && end > todayStart
        }
        val activeHabits = habits.habits().size
        val doneHabits = habits.checkedOn(dayMath.studyDate(t).toString()).size
        rewardSnapshot = rewards.snapshot(allSegs, activeHabits, doneHabits, dayMath, t)
        version++
    }

    fun tick() {
        val t = System.currentTimeMillis()
        now = t
        if (t >= todayEnd) refresh()
    }

    fun start() {
        repo.start(System.currentTimeMillis())
        refresh()
    }

    /** 在 App 内主动确认「还在学」。 */
    fun confirmStudying(): Segment? {
        val updated = repo.confirmRunning(System.currentTimeMillis())
        refresh()
        return updated
    }

    /**
     * 暂停并记一段：
     * - 不足 1 秒丢弃返回 `PauseOutcome.DISCARDED`；
     * - 超过未确认阈值返回 `PauseOutcome.NEEDS_REVIEW`，弹出核对弹窗且暂缓奖励；
     * - 正常结束立即结算奖励，若 >= 1 分钟且开关开启则弹出结算卡片。
     */
    fun pause(): PauseOutcome {
        val t = System.currentTimeMillis()
        val cur = running ?: return PauseOutcome.NONE
        val flagged = ReminderMath.shouldFlagForReview(
            cur.startMs, cur.effectiveConfirmedAt(), t, unconfirmedAlertMin
        )
        val paused = repo.pause(t, flagPendingReview = flagged) ?: run {
            refresh()
            return PauseOutcome.DISCARDED
        }
        if (flagged) {
            refresh()
            reviewingSegment = paused
            return PauseOutcome.NEEDS_REVIEW
        }
        val settlement = settleInternal(paused, t)
        refresh()
        if (settlement != null && showSettlementPopup) {
            lastSettlement = settlement
        }
        return if (paused.durationAt(t) < 60_000L) PauseOutcome.SHORT_SAVED else PauseOutcome.SETTLED
    }

    private fun settleInternal(seg: Segment, t: Long) =
        rewards.settleSegment(
            seg = seg,
            allSegments = repo.all(),
            activeHabitCount = habits.habits().size,
            todayHabitDoneCount = habits.checkedOn(dayMath.studyDate(t).toString()).size,
            dayMath = dayMath,
            now = t,
        )

    /** 从通知栏暂停回到 App 时，若刚刚暂停的是某段待核对记录，自动弹出核对窗。 */
    fun openReviewFor(segId: Long) {
        val seg = repo.byId(segId) ?: return
        if (seg.pendingReview && !seg.isRunning) reviewingSegment = seg
    }

    fun resolveReviewKeep(seg: Segment) {
        val t = System.currentTimeMillis()
        val updated = repo.markReviewed(seg.id)
        reviewingSegment = null
        val settlement = updated?.let { settleInternal(it, t) }
        refresh()
        if (settlement != null && showSettlementPopup) lastSettlement = settlement
    }

    fun resolveReviewTrim(seg: Segment, newEndMs: Long) {
        val t = System.currentTimeMillis()
        val clampedEnd = newEndMs.coerceIn(seg.startMs + SegmentRepo.DISCARD_UNDER_MS, t)
        val updated = repo.updateTimes(seg.id, seg.startMs, clampedEnd, confirmResolved = true)
        reviewingSegment = null
        val settlement = updated?.let { settleInternal(it, t) }
        refresh()
        if (settlement != null && showSettlementPopup) lastSettlement = settlement
    }

    fun resolveReviewDelete(seg: Segment) {
        rewards.reconcileSegment(null, deletedId = seg.id)
        repo.delete(seg.id)
        reviewingSegment = null
        refresh()
    }

    /** 保存分段备注与起止时间（若时间有变动则自动同步修正奖励账本，若原为待核对则立即结算）。 */
    fun saveSegmentEdit(
        id: Long,
        category: String,
        note: String,
        newStartMs: Long,
        newEndMs: Long?,
        timeChanged: Boolean,
    ) {
        val t = System.currentTimeMillis()
        val before = repo.byId(id) ?: return
        repo.update(id, category, note)
        val updated = if (timeChanged || before.pendingReview) {
            repo.updateTimes(id, newStartMs, newEndMs, confirmResolved = true)
        } else before

        if (updated != null && !updated.isRunning) {
            if (before.pendingReview) {
                val settlement = settleInternal(updated, t)
                if (settlement != null && showSettlementPopup) lastSettlement = settlement
            } else if (timeChanged) {
                rewards.reconcileSegment(updated)
            }
        }
        refresh()
    }

    fun hasOverlap(id: Long, startMs: Long, endMs: Long): Boolean =
        repo.hasOverlap(id, startMs, endMs)

    fun setNote(id: Long, category: String, note: String) {
        repo.update(id, category, note)
        refresh()
    }

    fun recentCategories(): List<String> = repo.recentCategories()

    fun delete(id: Long) {
        rewards.reconcileSegment(null, deletedId = id)
        repo.delete(id)
        if (reviewingSegment?.id == id) reviewingSegment = null
        refresh()
    }

    fun segment(id: Long): Segment? = repo.byId(id)

    fun setRollover(hour: Int) {
        settings.rolloverHour = hour
        rolloverHour = hour
        dayMath = DayMath(hour)
        refresh()
    }

    fun setCheckInInterval(min: Int) {
        settings.checkInIntervalMin = min
        checkInIntervalMin = min
        refresh()
    }

    fun setUnconfirmedAlert(min: Int) {
        settings.unconfirmedAlertMin = min
        unconfirmedAlertMin = min
        refresh()
    }

    fun setCheckInVibrate(enabled: Boolean) {
        settings.checkInAlertVibrate = enabled
        checkInAlertVibrate = enabled
    }

    fun setSettlementPopup(enabled: Boolean) {
        settings.showSettlementPopup = enabled
        showSettlementPopup = enabled
    }

    // ---- 奖励系统操作 ----

    fun onHabitAllCompleted(): Boolean {
        val t = System.currentTimeMillis()
        val awarded = rewards.onHabitsAllCompleted(dayMath.studyDate(t).toString(), t)
        refresh()
        return awarded
    }

    fun claimStarterGift() {
        val loot = rewards.claimStarterGift(System.currentTimeMillis()) ?: return
        refresh()
        lastLoot = loot
    }

    fun claimChest(chest: ChestState) {
        val loot = rewards.claimChest(chest, System.currentTimeMillis()) ?: return
        refresh()
        lastLoot = loot
    }

    fun claimQuest(quest: QuestState) {
        val t = System.currentTimeMillis()
        val loot = rewards.claimQuest(dayMath.studyDate(t).toString(), quest, t) ?: return
        refresh()
        lastLoot = loot
    }

    fun claimAchievement(ach: AchievementState) {
        val loot = rewards.claimAchievement(ach, System.currentTimeMillis()) ?: return
        refresh()
        lastLoot = loot
    }

    fun pullGacha(): GachaResult? {
        val avail = rewardSnapshot?.coinBalance ?: 0
        val res = rewards.pullGacha(avail, System.currentTimeMillis()) ?: return null
        refresh()
        lastGacha = res
        return res
    }

    fun equipCollectible(id: String) {
        rewards.equipCollectible(id)
        refresh()
    }

    fun buyFreezeCard(): Boolean {
        val avail = rewardSnapshot?.coinBalance ?: 0
        val ok = rewards.buySystemCard(RewardRepo.KEY_FREEZE_CARD, avail, System.currentTimeMillis())
        if (ok) refresh()
        return ok
    }

    fun buyDoubleCard(): Boolean {
        val avail = rewardSnapshot?.coinBalance ?: 0
        val ok = rewards.buySystemCard(RewardRepo.KEY_DOUBLE_CARD, avail, System.currentTimeMillis())
        if (ok) refresh()
        return ok
    }

    fun toggleArmDoubleCard(): Boolean {
        val armed = rewards.toggleArmDoubleCard()
        refresh()
        return armed
    }

    fun redeemShopItem(item: ShopItem): Boolean {
        val avail = rewardSnapshot?.coinBalance ?: 0
        val ok = rewards.redeemShopItem(item, avail, System.currentTimeMillis())
        if (ok) refresh()
        return ok
    }

    fun markOrderUsed(orderId: Long) {
        rewards.markOrderUsed(orderId, System.currentTimeMillis())
        refresh()
    }

    fun refundPendingOrder(orderId: Long) {
        rewards.refundPendingOrder(orderId)
        refresh()
    }

    fun addShopItem(name: String, cost: Int, icon: String) {
        if (name.isBlank()) return
        rewards.addShopItem(name, cost, icon)
        refresh()
    }

    fun updateShopItem(id: Long, name: String, cost: Int, icon: String) {
        if (name.isBlank()) return
        rewards.updateShopItem(id, name, cost, icon)
        refresh()
    }

    fun archiveShopItem(id: Long) {
        rewards.archiveShopItem(id)
        refresh()
    }

    /** 某一周（以周一标识）的 7 天数据。 */
    fun week(monday: LocalDate): List<DayColumn> {
        val t = System.currentTimeMillis()
        val weekStart = dayMath.startOf(monday)
        val weekEnd = dayMath.startOf(monday.plusDays(7))
        val segs = repo.overlapping(weekStart, weekEnd)
        return dayMath.weekDays(monday).map { date ->
            val s = dayMath.startOf(date)
            val e = dayMath.endOf(date)
            val blocks = ArrayList<WeekBlock>(4)
            var total = 0L
            segs.forEach { seg ->
                val bs = maxOf(seg.startMs, s)
                val be = minOf(seg.endAt(t), e)
                if (be > bs) {
                    blocks += WeekBlock(
                        segmentId = seg.id,
                        startMs = bs,
                        endMs = be,
                        note = seg.note,
                        category = seg.category,
                        isRunning = seg.isRunning,
                        colorIndex = colorOf(seg.id),
                    )
                    total += be - bs
                }
            }
            DayColumn(date, s, e, total, blocks)
        }
    }

    companion object {
        private fun colorOf(id: Long): Int = ((id - 1).mod(8)).toInt()
    }
}

enum class PauseOutcome {
    NONE,
    DISCARDED,
    SHORT_SAVED,
    NEEDS_REVIEW,
    SETTLED,
}
