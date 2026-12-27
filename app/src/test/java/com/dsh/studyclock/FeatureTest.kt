package com.dsh.studyclock

import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.Rarity
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.RewardCatalog
import com.dsh.studyclock.data.RewardMath
import com.dsh.studyclock.data.Segment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class FeatureTest {

    private val shanghai = ZoneId.of("Asia/Shanghai")

    private fun epoch(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Long =
        LocalDateTime.of(y, m, d, h, min).atZone(shanghai).toInstant().toEpochMilli()

    // ---- 防忘关定时提醒与时间校验 ----

    @Test
    fun nextCheckIn_disabledReturnsNull() {
        assertNull(ReminderMath.nextCheckInTriggerMs(0L, 0L, 1000L, 0))
    }

    @Test
    fun nextCheckIn_usesLastConfirmedAsAnchor() {
        val start = 0L
        val confirmed = 45 * 60_000L
        val now = 50 * 60_000L
        val next = ReminderMath.nextCheckInTriggerMs(start, confirmed, now, 60)
        assertEquals(105 * 60_000L, next)
    }

    @Test
    fun nextCheckIn_overdueFallsBackToSmallBuffer() {
        val start = 0L
        val now = 180 * 60_000L
        val next = ReminderMath.nextCheckInTriggerMs(start, 0L, now, 60)
        assertEquals(now + 60_000L, next)
    }

    @Test
    fun shouldFlagForReview_respectsConfirmation() {
        val start = 0L
        val end = 150 * 60_000L
        // 没确认过：未确认时长 150m >= 120m -> 标记待核对
        assertTrue(ReminderMath.shouldFlagForReview(start, 0L, end, 120))
        // 1 小时前刚确认过：未确认时长 60m < 120m -> 放行
        assertFalse(ReminderMath.shouldFlagForReview(start, 90 * 60_000L, end, 120))
        // 关闭阈值 -> 永不标记
        assertFalse(ReminderMath.shouldFlagForReview(start, 0L, end, 0))
    }

    @Test
    fun suggestedTrimEnd_prefersLastConfirmedOrInterval() {
        val start = 0L
        val end = 180 * 60_000L
        assertEquals(
            75 * 60_000L,
            ReminderMath.suggestedTrimEndMs(start, 75 * 60_000L, end, 60),
        )
        assertEquals(
            60 * 60_000L,
            ReminderMath.suggestedTrimEndMs(start, 0L, end, 60),
        )
    }

    @Test
    fun validateSegmentTimes_checksBounds() {
        val now = 200 * 60_000L
        assertNull(ReminderMath.validateSegmentTimes(100 * 60_000L, 150 * 60_000L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(now + 5_000L, now + 10_000L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(150 * 60_000L, 120 * 60_000L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(100 * 60_000L, 100 * 60_000L + 500L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(100 * 60_000L, now + 120_000L, now, false))
        assertNull(ReminderMath.validateSegmentTimes(100 * 60_000L, null, now, true))
    }

    // ---- 奖励系统数学 ----

    @Test
    fun levelCurve_progressesSmoothly() {
        val l1 = RewardMath.levelInfo(0)
        assertEquals(1, l1.level)
        assertEquals(0f, l1.progress, 0.001f)

        val l2 = RewardMath.levelInfo(60)
        assertEquals(2, l2.level)
        assertEquals(0, l2.totalXp - l2.levelStartXp)

        val mid = RewardMath.levelInfo(105)
        assertEquals(2, mid.level)
        assertEquals(0.5f, mid.progress, 0.01f)

        val high = RewardMath.levelInfo(8500)
        assertTrue(high.level >= 16)
        assertTrue(high.xpToNext > 0)
    }

    @Test
    fun baseSegmentReward_appliesFlowBonusTiers() {
        assertEquals(0 to 0, RewardMath.baseSegmentReward(45_000L))
        assertEquals(10 to 10, RewardMath.baseSegmentReward(10 * 60_000L))
        assertEquals(20 to 20, RewardMath.baseSegmentReward(15 * 60_000L)) // 15 + 5
        assertEquals(37 to 37, RewardMath.baseSegmentReward(25 * 60_000L)) // 25 + 12
        assertEquals(70 to 70, RewardMath.baseSegmentReward(45 * 60_000L)) // 45 + 25
        assertEquals(150 to 150, RewardMath.baseSegmentReward(90 * 60_000L)) // 90 + 60
    }

    @Test
    fun streak_respectsFreezeDaysAndMultipliers() {
        val today = LocalDate.of(2026, 12, 28)
        val dayMins = mapOf(
            "2026-12-27" to 30,
            // 12-26 缺席，但用冻结卡补上了
            "2026-12-25" to 20,
            "2026-12-24" to 40,
            "2026-12-23" to 10, // 不足 15m 不算
        )
        val info = RewardMath.computeStreak(dayMins, setOf("2026-12-26"), today)
        assertEquals(4, info.current)
        assertFalse(info.todayLit)
        assertEquals(1.15, info.multiplier, 0.001)
    }

    @Test
    fun critRoll_requiresTenMinutes() {
        assertEquals(1.0, RewardMath.rollCritMultiplier(5 * 60_000L, 0.01), 0.001)
        assertEquals(2.0, RewardMath.rollCritMultiplier(15 * 60_000L, 0.02), 0.001)
        assertEquals(1.5, RewardMath.rollCritMultiplier(15 * 60_000L, 0.15), 0.001)
        assertEquals(1.0, RewardMath.rollCritMultiplier(15 * 60_000L, 0.60), 0.001)
    }

    @Test
    fun gachaPity_guaranteesSrAndSsr() {
        // 第 10 抽（pitySr=9）必出 SR 或 SSR
        val tenth = RewardMath.rollCollectible(pitySr = 9, pitySsr = 9, rarityRoll = 0.99, itemRoll = 0.0)
        assertTrue(tenth.rarity == Rarity.SR || tenth.rarity == Rarity.SSR)

        // 第 40 抽（pitySsr=39）必出 SSR
        val fortieth = RewardMath.rollCollectible(pitySr = 9, pitySsr = 39, rarityRoll = 0.99, itemRoll = 0.5)
        assertEquals(Rarity.SSR, fortieth.rarity)
    }

    @Test
    fun catalog_hasTwentyUniqueCollectibles() {
        assertEquals(20, RewardCatalog.COLLECTIBLES.size)
        assertEquals(20, RewardCatalog.COLLECTIBLES.map { it.id }.toSet().size)
    }

    @Test
    fun dailyQuests_returnsThreeDeterministicQuests() {
        val today = LocalDate.of(2026, 12, 28)
        val seg = Segment(
            id = 1,
            startMs = epoch(2026, 12, 28, 10, 0),
            endMs = epoch(2026, 12, 28, 10, 35),
            note = "习题",
            category = "电路",
        )
        val q1 = RewardMath.buildDailyQuests(today, listOf(seg), 35, 2, 2, emptySet())
        val q2 = RewardMath.buildDailyQuests(today, listOf(seg), 35, 2, 2, emptySet())
        assertEquals(3, q1.size)
        assertEquals(q1.map { it.id }, q2.map { it.id })
        assertTrue(q1.first().completed)
    }

    @Test
    fun achievements_excludesPendingReviewSegments() {
        val dm = DayMath(0, shanghai)
        val pending = Segment(
            id = 1,
            startMs = epoch(2026, 12, 28, 10, 0),
            endMs = epoch(2026, 12, 28, 15, 0),
            note = "",
            pendingReview = true,
        )
        assertFalse(pending.isEligibleForReward())
        val achs = RewardMath.buildAchievements(
            eligibleSegments = listOf(pending).filter { it.isEligibleForReward() },
            dayMinutes = emptyMap(),
            bestStreak = 0,
            ownedCollectibleCount = 0,
            totalConfirms = 0,
            totalHabitChecks = 0,
            dayMath = dm,
            claimedKeys = emptySet(),
        )
        val firstSeg = achs.first { it.id == "first_seg" }
        assertFalse(firstSeg.unlocked)
        assertEquals(0, firstSeg.current)
    }
}
