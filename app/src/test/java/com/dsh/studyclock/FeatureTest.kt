package com.dsh.studyclock

import com.dsh.studyclock.data.BundleMath
import com.dsh.studyclock.data.CategoryCodec
import com.dsh.studyclock.data.CodexCatalog
import com.dsh.studyclock.data.CodexMath
import com.dsh.studyclock.data.CodexRecord
import com.dsh.studyclock.data.CodexStage
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.Segment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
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
        val next = ReminderMath.nextCheckInTriggerMs(0L, 45 * 60_000L, 50 * 60_000L, 60)
        assertEquals(105 * 60_000L, next)
    }

    @Test
    fun shouldFlagForReview_respectsConfirmation() {
        assertTrue(ReminderMath.shouldFlagForReview(0L, 0L, 150 * 60_000L, 120))
        assertFalse(ReminderMath.shouldFlagForReview(0L, 90 * 60_000L, 150 * 60_000L, 120))
        assertFalse(ReminderMath.shouldFlagForReview(0L, 0L, 150 * 60_000L, 0))
    }

    @Test
    fun suggestedTrimEnd_prefersLastConfirmedOrInterval() {
        assertEquals(75 * 60_000L, ReminderMath.suggestedTrimEndMs(0L, 75 * 60_000L, 180 * 60_000L, 60))
        assertEquals(60 * 60_000L, ReminderMath.suggestedTrimEndMs(0L, 0L, 180 * 60_000L, 60))
    }

    @Test
    fun validateSegmentTimes_checksBounds() {
        val now = 200 * 60_000L
        assertNull(ReminderMath.validateSegmentTimes(100 * 60_000L, 150 * 60_000L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(150 * 60_000L, 120 * 60_000L, now, false))
        assertNotNull(ReminderMath.validateSegmentTimes(100 * 60_000L, now + 120_000L, now, false))
        assertNull(ReminderMath.validateSegmentTimes(100 * 60_000L, null, now, true))
    }

    // ---- 热更新资源包安全校验 ----

    @Test
    fun bundleMath_blocksPathTraversal() {
        assertTrue(BundleMath.isSafeEntryPath("index.html"))
        assertTrue(BundleMath.isSafeEntryPath("css/styles.css"))
        assertFalse(BundleMath.isSafeEntryPath(""))
        assertFalse(BundleMath.isSafeEntryPath("../evil.js"))
        assertFalse(BundleMath.isSafeEntryPath("a/../../evil.js"))
        assertFalse(BundleMath.isSafeEntryPath("/etc/passwd"))
        assertFalse(BundleMath.isSafeEntryPath("sub\\file.js"))
    }

    @Test
    fun bundleMath_respectsVersionMinAppAndBadList() {
        assertTrue(BundleMath.shouldApplyUpdate(2, 1, "1.14.0", "1.14.0", false))
        assertFalse(BundleMath.shouldApplyUpdate(1, 1, "1.14.0", "1.14.0", false))
        assertFalse(BundleMath.shouldApplyUpdate(2, 1, "1.14.0", "1.14.0", true))
        assertFalse(BundleMath.shouldApplyUpdate(3, 1, "1.15.0", "1.14.0", false))
        assertTrue(BundleMath.shouldApplyUpdate(3, 2, "1.14.0", "1.15.0", false))
    }

    // ---- 多选大类编解码 ----

    @Test
    fun categoryCodec_parsesFormatsAndDeduplicates() {
        assertEquals(emptyList<String>(), CategoryCodec.parse(""))
        assertEquals(listOf("电路"), CategoryCodec.parse("电路"))
        assertEquals(
            listOf("电路", "高数", "复习"),
            CategoryCodec.parse("电路、高数, 复习 / 电路；"),
        )
        assertEquals("电路、高数", CategoryCodec.format(listOf("电路", "高数", "电路")))
        assertEquals(listOf("电路", "英语"), CategoryCodec.toggle(listOf("电路"), "英语"))
        assertEquals(listOf("英语"), CategoryCodec.toggle(listOf("电路", "英语"), "电路"))
        assertEquals(
            listOf("电路", "高数", "物理"),
            CategoryCodec.addFromInput(listOf("电路"), "高数, 物理、电路"),
        )
        assertEquals(listOf("超长标签名称"), CategoryCodec.parse("超长标签名称超过六个字"))
    }

    // ---- 图鉴规则与三态 + 镀层 ----

    @Test
    fun catalog_has24UniqueEntriesAcross4Sets() {
        assertEquals(24, CodexCatalog.ENTRIES.size)
        assertEquals(24, CodexCatalog.ENTRIES.map { it.id }.toSet().size)
        assertEquals(24, CodexCatalog.ENTRIES.map { it.number }.toSet().size)
        assertEquals(4, CodexCatalog.ENTRIES.groupBy { it.set }.size)
        assertTrue(CodexCatalog.ENTRIES.groupBy { it.set }.values.all { it.size == 6 })
    }

    @Test
    fun codex_pendingRevealAndManualAck() {
        val dm = DayMath(0, shanghai)
        val seg = Segment(
            id = 1,
            startMs = epoch(2026, 12, 28, 6, 30),
            endMs = epoch(2026, 12, 28, 7, 10),
            note = "早读",
            category = "英语",
            wasTrimmed = true,
            confirmCount = 1,
        )
        val snapBefore = CodexMath.evaluateAll(
            allSegments = listOf(seg),
            activeHabitCount = 1,
            habitChecksByDay = mapOf("2026-12-28" to setOf(1L)),
            records = emptyMap(),
            dayMath = dm,
            zone = shanghai,
        )
        val dawnBefore = snapBefore.entries.first { it.def.id == "dawn" }
        assertEquals(CodexStage.SEEN, dawnBefore.liveStage)
        assertEquals(CodexStage.LOCKED, dawnBefore.displayStage) // 尚未手动登记
        assertTrue(dawnBefore.hasPendingReveal)
        assertTrue(snapBefore.pendingCount > 0)

        val snapAfter = CodexMath.evaluateAll(
            allSegments = listOf(seg),
            activeHabitCount = 1,
            habitChecksByDay = mapOf("2026-12-28" to setOf(1L)),
            records = mapOf("dawn" to CodexRecord(ackStage = CodexStage.SEEN.rank, firstSeenAt = seg.startMs)),
            dayMath = dm,
            zone = shanghai,
        )
        val dawnAfter = snapAfter.entries.first { it.def.id == "dawn" }
        assertEquals(CodexStage.SEEN, dawnAfter.displayStage)
        assertFalse(dawnAfter.hasPendingReveal)

        // 若记录被删掉，displayStage 诚实退回 LOCKED（不保留假成就）
        val snapDeleted = CodexMath.evaluateAll(
            allSegments = emptyList(),
            activeHabitCount = 1,
            habitChecksByDay = emptyMap(),
            records = mapOf("dawn" to CodexRecord(ackStage = CodexStage.SEEN.rank, firstSeenAt = seg.startMs)),
            dayMath = dm,
            zone = shanghai,
        )
        assertEquals(CodexStage.LOCKED, snapDeleted.entries.first { it.def.id == "dawn" }.displayStage)
    }

    @Test
    fun codex_detectsHiddenAndTrimmedStages() {
        val dm = DayMath(0, shanghai)
        val crossSeg = Segment(
            id = 1,
            startMs = epoch(2026, 12, 27, 23, 20),
            endMs = epoch(2026, 12, 28, 0, 50),
            note = "跨夜推导",
            category = "电路",
        )
        val morningSeg = Segment(
            id = 2,
            startMs = epoch(2026, 12, 27, 7, 10),
            endMs = epoch(2026, 12, 27, 8, 5),
            note = "晨练",
            category = "高数、英语",
        )
        val snap = CodexMath.evaluateAll(
            allSegments = listOf(morningSeg, crossSeg),
            activeHabitCount = 0,
            habitChecksByDay = emptyMap(),
            records = emptyMap(),
            dayMath = dm,
            zone = shanghai,
        )
        assertEquals(CodexStage.SEEN, snap.entries.first { it.def.id == "cross_midnight" }.liveStage)
        assertEquals(CodexStage.SEEN, snap.entries.first { it.def.id == "both_ends" }.liveStage)
        assertEquals(CodexStage.SEEN, snap.entries.first { it.def.id == "deep_flow" }.liveStage)
        // 「电路」+「高数、英语」= 3 个不同大类，直接达到 14 谱系 COLLECTED
        assertEquals(CodexStage.COLLECTED, snap.entries.first { it.def.id == "spectrum" }.liveStage)

        // 待核对记录绝不计入图鉴
        val pending = Segment(
            id = 3,
            startMs = epoch(2026, 12, 28, 2, 10),
            endMs = epoch(2026, 12, 28, 4, 50),
            note = "",
            pendingReview = true,
        )
        val snapWithPending = CodexMath.evaluateAll(
            allSegments = listOf(pending),
            activeHabitCount = 0,
            habitChecksByDay = emptyMap(),
            records = emptyMap(),
            dayMath = dm,
            zone = shanghai,
        )
        assertEquals(CodexStage.LOCKED, snapWithPending.entries.first { it.def.id == "before_dawn" }.liveStage)
    }
}
