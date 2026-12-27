package com.dsh.studyclock.data

import android.content.ContentValues
import android.database.Cursor

/**
 * 分段表的读写。数据量很小（一条记录一段），同步操作对 UI 没有可感影响。
 */
class SegmentRepo(private val helper: StudyDb) {

    private fun db() = helper.writableDatabase

    private fun read(c: Cursor): Segment {
        val id = c.getLong(c.getColumnIndexOrThrow("id"))
        val startMs = c.getLong(c.getColumnIndexOrThrow("start_ms"))
        val endIdx = c.getColumnIndexOrThrow("end_ms")
        val endMs = if (c.isNull(endIdx)) null else c.getLong(endIdx)
        val note = c.getString(c.getColumnIndexOrThrow("note")) ?: ""
        val catIdx = c.getColumnIndex("category")
        val category = if (catIdx >= 0) c.getString(catIdx) ?: "" else ""
        val confIdx = c.getColumnIndex("last_confirmed_ms")
        val lastConfirmedMs = if (confIdx >= 0 && !c.isNull(confIdx)) c.getLong(confIdx) else 0L
        val cntIdx = c.getColumnIndex("confirm_count")
        val confirmCount = if (cntIdx >= 0 && !c.isNull(cntIdx)) c.getInt(cntIdx) else 0
        val revIdx = c.getColumnIndex("pending_review")
        val pendingReview = revIdx >= 0 && !c.isNull(revIdx) && c.getInt(revIdx) != 0
        return Segment(id, startMs, endMs, note, category, lastConfirmedMs, confirmCount, pendingReview)
    }

    /** 当前正在进行的一段，没有则为 null。 */
    fun running(): Segment? {
        db().query(
            "segments", null, "end_ms IS NULL", null, null, null, "start_ms DESC", "1"
        ).use { c ->
            return if (c.moveToFirst()) read(c) else null
        }
    }

    /** 待核对的分段（超时未确认时暂停产生，按开始时间倒序）。 */
    fun pendingReviews(): List<Segment> {
        val out = ArrayList<Segment>()
        db().query(
            "segments",
            null,
            "end_ms IS NOT NULL AND pending_review = 1",
            null, null, null, "start_ms DESC"
        ).use { c ->
            while (c.moveToNext()) out.add(read(c))
        }
        return out
    }

    /** 开始一段；如果已经在跑，直接返回已有的一段。 */
    fun start(now: Long): Long {
        running()?.let { return it.id }
        val values = ContentValues().apply {
            put("start_ms", now)
            put("note", "")
            put("category", "")
            put("last_confirmed_ms", now)
            put("confirm_count", 0)
            put("pending_review", 0)
        }
        return db().insert("segments", null, values)
    }

    /** 在进行中记录一次「还在学」确认，用于重置防忘提醒并提供小费。 */
    fun confirmRunning(now: Long): Segment? {
        val cur = running() ?: return null
        val safeNow = maxOf(now, cur.startMs)
        val values = ContentValues().apply {
            put("last_confirmed_ms", safeNow)
            put("confirm_count", cur.confirmCount + 1)
        }
        db().update("segments", values, "id = ?", arrayOf(cur.id.toString()))
        return byId(cur.id)
    }

    /**
     * 暂停：把正在跑的一段收尾，end 记为 [now]。
     * 如果这一段短于 1 秒（误点），直接删掉，不留下无意义记录。
     * @return 收尾后的 Segment；若没有在跑或不足 1 秒被丢弃则返回 null
     */
    fun pause(now: Long, flagPendingReview: Boolean = false): Segment? {
        val cur = running() ?: return null
        if (now - cur.startMs < DISCARD_UNDER_MS) {
            delete(cur.id)
            return null
        }
        val values = ContentValues().apply {
            put("end_ms", now)
            put("pending_review", if (flagPendingReview) 1 else 0)
            if (!flagPendingReview) put("last_confirmed_ms", maxOf(cur.effectiveConfirmedAt(), now))
        }
        db().update("segments", values, "id = ?", arrayOf(cur.id.toString()))
        return byId(cur.id)
    }

    /** 暂停并把结束时刻回退到 [targetEndMs]（如回退到上次确认时刻），直接视作已核对。 */
    fun pauseTrimmedTo(targetEndMs: Long, now: Long): Segment? {
        val cur = running() ?: return null
        val clampedEnd = targetEndMs.coerceAtMost(now)
        if (clampedEnd - cur.startMs < DISCARD_UNDER_MS) {
            delete(cur.id)
            return null
        }
        val values = ContentValues().apply {
            put("end_ms", clampedEnd)
            put("last_confirmed_ms", clampedEnd)
            put("pending_review", 0)
        }
        db().update("segments", values, "id = ?", arrayOf(cur.id.toString()))
        return byId(cur.id)
    }

    /** 与 [from, to) 有交集的段，按开始时间升序。进行中的段（end_ms 为空）天然算作有交集。 */
    fun overlapping(from: Long, to: Long): List<Segment> {
        val out = ArrayList<Segment>()
        // 注意：不要写成 COALESCE(end_ms, ?) > ?——表达式没有列亲和性，
        // SQLite 会把 INTEGER 和大数字的 TEXT 参数按存储类比较，已结束的段会永远匹配不到。
        db().query(
            "segments",
            null,
            "start_ms < ? AND (end_ms IS NULL OR end_ms > ?)",
            arrayOf(to.toString(), from.toString()),
            null, null, "start_ms ASC"
        ).use { c ->
            while (c.moveToNext()) out.add(read(c))
        }
        return out
    }

    /** 检查是否与其他分段重叠（用于编辑起止时间时给温和提示）。 */
    fun hasOverlap(id: Long, startMs: Long, endMs: Long): Boolean {
        db().query(
            "segments",
            arrayOf("id"),
            "id <> ? AND start_ms < ? AND (end_ms IS NULL OR end_ms > ?)",
            arrayOf(id.toString(), endMs.toString(), startMs.toString()),
            null, null, null, "1"
        ).use { c ->
            return c.moveToFirst()
        }
    }

    fun byId(id: Long): Segment? {
        db().query("segments", null, "id = ?", arrayOf(id.toString()), null, null, null).use { c ->
            return if (c.moveToFirst()) read(c) else null
        }
    }

    /** 同时保存"大类"（短标签）和"小类/备注"（自由文本）。 */
    fun update(id: Long, category: String, note: String) {
        val values = ContentValues().apply {
            put("category", category.trim())
            put("note", note.trim())
        }
        db().update("segments", values, "id = ?", arrayOf(id.toString()))
    }

    /** 修改起止时间（并可将 pending_review 清零、更新确认时间）。 */
    fun updateTimes(id: Long, startMs: Long, endMs: Long?, confirmResolved: Boolean = true): Segment? {
        val cur = byId(id) ?: return null
        val values = ContentValues().apply {
            put("start_ms", startMs)
            if (endMs == null) {
                putNull("end_ms")
                val safeConfirm = cur.lastConfirmedMs.coerceAtLeast(startMs)
                put("last_confirmed_ms", safeConfirm)
            } else {
                put("end_ms", endMs)
                if (confirmResolved) {
                    put("last_confirmed_ms", endMs)
                    put("pending_review", 0)
                }
            }
        }
        db().update("segments", values, "id = ?", arrayOf(id.toString()))
        return byId(id)
    }

    /** 直接确认一段待核对记录（保留当前时长）。 */
    fun markReviewed(id: Long): Segment? {
        val cur = byId(id) ?: return null
        val values = ContentValues().apply {
            put("pending_review", 0)
            put("last_confirmed_ms", cur.endMs ?: cur.startMs)
        }
        db().update("segments", values, "id = ?", arrayOf(id.toString()))
        return byId(id)
    }

    fun delete(id: Long) {
        db().delete("segments", "id = ?", arrayOf(id.toString()))
    }

    fun all(): List<Segment> {
        val out = ArrayList<Segment>()
        db().query("segments", null, null, null, null, null, "start_ms ASC").use { c ->
            while (c.moveToNext()) out.add(read(c))
        }
        return out
    }

    /** 用过的"大类"，按最近使用时间倒序，用来在编辑面板里做快捷选择。 */
    fun recentCategories(limit: Int = 12): List<String> {
        val out = ArrayList<String>()
        db().query(
            false,
            "segments",
            arrayOf("category", "MAX(start_ms) AS last_used"),
            "category <> ''",
            null,
            "category",
            null,
            "last_used DESC",
            limit.toString(),
        ).use { c ->
            while (c.moveToNext()) {
                val value = c.getString(0) ?: ""
                if (value.isNotBlank()) out.add(value)
            }
        }
        return out
    }

    companion object {
        const val DISCARD_UNDER_MS = 1000L
    }
}
