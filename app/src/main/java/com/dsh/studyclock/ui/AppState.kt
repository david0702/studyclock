package com.dsh.studyclock.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dsh.studyclock.data.AppSettings
import com.dsh.studyclock.data.CodexEntryState
import com.dsh.studyclock.data.CodexMath
import com.dsh.studyclock.data.CodexRepo
import com.dsh.studyclock.data.CodexSnapshot
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.HabitRepo
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.Segment
import com.dsh.studyclock.data.SegmentRepo
import java.time.LocalDate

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
 * 全部 UI 状态的唯一来源。时间与图鉴进度均从真实 SQLite 记录推导。
 */
class AppState(
    private val repo: SegmentRepo,
    private val habits: HabitRepo,
    private val codex: CodexRepo,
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

    var codexSnapshot by mutableStateOf<CodexSnapshot?>(null)
        private set

    var todayStart by mutableStateOf(0L)
        private set

    var todayEnd by mutableStateOf(1L)
        private set

    var version by mutableIntStateOf(0)
        private set

    var reviewingSegment by mutableStateOf<Segment?>(null)

    val isRunning: Boolean get() = running != null

    val currentSessionMs: Long
        get() = running?.let { (now - it.startMs).coerceAtLeast(0L) } ?: 0L

    val unconfirmedMs: Long
        get() = running?.unconfirmedDurationAt(now) ?: 0L

    val nextCheckInMs: Long?
        get() = running?.let {
            ReminderMath.nextCheckInTriggerMs(
                it.startMs, it.effectiveConfirmedAt(), now, checkInIntervalMin
            )
        }

    val todayTotalMs: Long
        get() {
            if (todayEnd <= todayStart) return 0L
            return todaySegments.sumOf { seg ->
                val s = maxOf(seg.startMs, todayStart)
                val e = minOf(seg.endAt(now), todayEnd)
                (e - s).coerceAtLeast(0L)
            }
        }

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
        running = allSegs.lastOrNull { it.isRunning }
        pendingReviews = allSegs.filter { !it.isRunning && it.pendingReview }.sortedByDescending { it.startMs }
        todayStart = dayMath.dayStart(t)
        todayEnd = dayMath.dayEnd(t)
        todaySegments = allSegs.filter { seg ->
            val end = seg.endAt(t)
            seg.startMs < todayEnd && end > todayStart
        }
        val activeHabits = habits.habits().size
        val checksByDay = codex.habitChecksByDay()
        val records = codex.allRecords()
        codexSnapshot = CodexMath.evaluateAll(
            allSegments = allSegs,
            activeHabitCount = activeHabits,
            habitChecksByDay = checksByDay,
            records = records,
            dayMath = dayMath,
        )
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

    fun confirmStudying(): Segment? {
        val updated = repo.confirmRunning(System.currentTimeMillis())
        refresh()
        return updated
    }

    /**
     * 暂停并记一段（静谧无打扰：正常结束不弹任何结算窗，若有新图鉴则底栏亮起一颗小点）。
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
        refresh()
        if (flagged) {
            reviewingSegment = paused
            return PauseOutcome.NEEDS_REVIEW
        }
        return PauseOutcome.SAVED
    }

    fun openReviewFor(segId: Long) {
        val seg = repo.byId(segId) ?: return
        if (seg.pendingReview && !seg.isRunning) reviewingSegment = seg
    }

    fun resolveReviewKeep(seg: Segment) {
        repo.markReviewed(seg.id)
        reviewingSegment = null
        refresh()
    }

    fun resolveReviewTrim(seg: Segment, newEndMs: Long) {
        val t = System.currentTimeMillis()
        val clampedEnd = newEndMs.coerceIn(seg.startMs + SegmentRepo.DISCARD_UNDER_MS, t)
        repo.updateTimes(seg.id, seg.startMs, clampedEnd, confirmResolved = true, markTrimmed = true)
        reviewingSegment = null
        refresh()
    }

    fun resolveReviewDelete(seg: Segment) {
        repo.delete(seg.id)
        reviewingSegment = null
        refresh()
    }

    fun saveSegmentEdit(
        id: Long,
        category: String,
        note: String,
        newStartMs: Long,
        newEndMs: Long?,
        timeChanged: Boolean,
    ) {
        val before = repo.byId(id) ?: return
        repo.update(id, category, note)
        if (timeChanged || before.pendingReview) {
            repo.updateTimes(id, newStartMs, newEndMs, confirmResolved = true)
        }
        refresh()
    }

    fun hasOverlap(id: Long, startMs: Long, endMs: Long): Boolean =
        repo.hasOverlap(id, startMs, endMs)

    fun recentCategories(): List<String> = repo.recentCategories()

    fun delete(id: Long) {
        repo.delete(id)
        if (reviewingSegment?.id == id) reviewingSegment = null
        refresh()
    }

    fun segment(id: Long): Segment? = repo.byId(id)

    fun acknowledgeCodex(entry: CodexEntryState) {
        codex.acknowledge(entry.def.id, entry.liveStage, System.currentTimeMillis())
        refresh()
    }

    fun togglePinCodex(entryId: String) {
        codex.togglePin(entryId)
        refresh()
    }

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
    NEEDS_REVIEW,
    SAVED,
}
