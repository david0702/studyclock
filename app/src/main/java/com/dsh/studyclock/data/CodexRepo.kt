package com.dsh.studyclock.data

import android.content.ContentValues

/**
 * 图鉴登记表 CRUD：记录每张卡片被玩家亲手点亮到了哪一阶段、首次时间戳与置顶展柜。
 */
class CodexRepo(private val helper: StudyDb) {

    private fun db() = helper.writableDatabase

    fun allRecords(): Map<String, CodexRecord> {
        val out = HashMap<String, CodexRecord>()
        db().query(
            "codex_entries",
            arrayOf("entry_id", "ack_stage", "first_seen_at", "first_collected_at", "first_trimmed_at", "pinned"),
            null, null, null, null, null
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                out[id] = CodexRecord(
                    ackStage = c.getInt(1),
                    firstSeenAt = c.getLong(2),
                    firstCollectedAt = c.getLong(3),
                    firstTrimmedAt = c.getLong(4),
                    pinned = c.getInt(5) != 0,
                )
            }
        }
        return out
    }

    /** 玩家亲手点开卡片完成登记（同步记录首次初遇/收录/镀层时间戳）。 */
    fun acknowledge(entryId: String, targetStage: CodexStage, now: Long): CodexRecord {
        val existing = allRecords()[entryId] ?: CodexRecord()
        val newStage = maxOf(existing.ackStage, targetStage.rank)
        val seenAt = if (existing.firstSeenAt > 0L) existing.firstSeenAt
        else if (newStage >= CodexStage.SEEN.rank) now else 0L
        val collectedAt = if (existing.firstCollectedAt > 0L) existing.firstCollectedAt
        else if (newStage >= CodexStage.COLLECTED.rank) now else 0L
        val trimmedAt = if (existing.firstTrimmedAt > 0L) existing.firstTrimmedAt
        else if (newStage >= CodexStage.TRIMMED.rank) now else 0L

        val values = ContentValues().apply {
            put("entry_id", entryId)
            put("ack_stage", newStage)
            put("first_seen_at", seenAt)
            put("first_collected_at", collectedAt)
            put("first_trimmed_at", trimmedAt)
            put("pinned", if (existing.pinned) 1 else 0)
        }
        db().insertWithOnConflict(
            "codex_entries", null, values, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
        )
        return CodexRecord(newStage, seenAt, collectedAt, trimmedAt, existing.pinned)
    }

    /** 设为或取消置顶展柜签名卡（同时仅置顶 1 张）。 */
    fun togglePin(entryId: String) {
        val currentPinned = allRecords()[entryId]?.pinned == true
        val d = db()
        d.beginTransaction()
        try {
            val clear = ContentValues().apply { put("pinned", 0) }
            d.update("codex_entries", clear, null, null)
            if (!currentPinned) {
                val rec = allRecords()[entryId] ?: CodexRecord()
                val cv = ContentValues().apply {
                    put("entry_id", entryId)
                    put("ack_stage", rec.ackStage)
                    put("first_seen_at", rec.firstSeenAt)
                    put("first_collected_at", rec.firstCollectedAt)
                    put("first_trimmed_at", rec.firstTrimmedAt)
                    put("pinned", 1)
                }
                d.insertWithOnConflict(
                    "codex_entries", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE
                )
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
    }

    /** 读取全部历史打卡记录，按日期聚合（供图鉴「落印」判定）。 */
    fun habitChecksByDay(): Map<String, Set<Long>> {
        val out = HashMap<String, MutableSet<Long>>()
        db().query("habit_checks", arrayOf("day", "habit_id"), null, null, null, null, null).use { c ->
            while (c.moveToNext()) {
                val day = c.getString(0) ?: continue
                out.getOrPut(day) { HashSet() }.add(c.getLong(1))
            }
        }
        return out
    }
}
