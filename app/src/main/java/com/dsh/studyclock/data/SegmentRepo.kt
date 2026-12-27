package com.dsh.studyclock.data

import android.content.ContentValues
import android.database.Cursor

/**
 * 分段表读写。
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
        val trimIdx = c.getColumnIndex("was_trimmed")
        val wasTrimmed = trimIdx >= 0 && !c.isNull(trimIdx) && c.getInt(trimIdx) != 0
        return Segment(
            id = id,
            startMs = startMs,
            endMs = endMs,
            note = note,
            category = category,
            lastConfirmedMs = lastConfirmedMs,
            confirmCount = confirmCount,
            pendingReview = pendingReview,
            wasTrimmed = wasTrimmed,
        )
    }

    fun running(): Segment? {
        db().query(
            "segments", null, "end_ms IS NULL", null, null, null, "start_ms DESC", "1"
        ).use { c ->
            return if (c.moveToFirst()) read(c) else null
        }
    }

    fun start(now: Long): Long {
        running()?.let { return it.id }
        val values = ContentValues().apply {
            put("start_ms", now)
            put("note", "")
            put("category", "")
            put("last_confirmed_ms", now)
            put("confirm_count", 0)
            put("pending_review", 0)
            put("was_trimmed", 0)
        }
        return db().insert("segments", null, values)
    }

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
            put("was_trimmed", 1)
        }
        db().update("segments", values, "id = ?", arrayOf(cur.id.toString()))
        return byId(cur.id)
    }

    fun overlapping(from: Long, to: Long): List<Segment> {
        val out = ArrayList<Segment>()
        // 注意：不要写成 COALESCE(end_ms, ?) > ?，表达式无 INTEGER 亲和性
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

    fun update(id: Long, category: String, note: String) {
        val values = ContentValues().apply {
            put("category", CategoryCodec.format(CategoryCodec.parse(category)))
            put("note", note.trim())
        }
        db().update("segments", values, "id = ?", arrayOf(id.toString()))
    }

    fun updateTimes(
        id: Long,
        startMs: Long,
        endMs: Long?,
        confirmResolved: Boolean = true,
        markTrimmed: Boolean = false,
    ): Segment? {
        val cur = byId(id) ?: return null
        val values = ContentValues().apply {
            put("start_ms", startMs)
            if (endMs == null) {
                putNull("end_ms")
                put("last_confirmed_ms", cur.lastConfirmedMs.coerceAtLeast(startMs))
            } else {
                put("end_ms", endMs)
                if (confirmResolved) {
                    put("last_confirmed_ms", endMs)
                    put("pending_review", 0)
                }
                if (markTrimmed || (cur.endMs != null && endMs < cur.endMs - 60_000L)) {
                    put("was_trimmed", 1)
                }
            }
        }
        db().update("segments", values, "id = ?", arrayOf(id.toString()))
        return byId(id)
    }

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

    /** 拆分多选大类后的单个标签候选，按最近使用时间倒序。 */
    fun recentCategories(limit: Int = 18): List<String> {
        val out = LinkedHashSet<String>()
        db().query(
            "segments",
            arrayOf("category"),
            "category <> ''",
            null,
            null,
            null,
            "start_ms DESC",
            "200",
        ).use { c ->
            while (c.moveToNext() && out.size < limit) {
                CategoryCodec.parse(c.getString(0) ?: "").forEach { tag ->
                    if (out.size < limit) out.add(tag)
                }
            }
        }
        return out.toList()
    }

    companion object {
        const val DISCARD_UNDER_MS = 1000L
    }
}
