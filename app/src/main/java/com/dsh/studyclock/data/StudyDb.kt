package com.dsh.studyclock.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class StudyDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createSegments(db)
        createHabits(db)
        createCodex(db)
    }

    private fun createSegments(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE segments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                start_ms INTEGER NOT NULL,
                end_ms INTEGER,
                note TEXT NOT NULL DEFAULT '',
                category TEXT NOT NULL DEFAULT '',
                last_confirmed_ms INTEGER NOT NULL DEFAULT 0,
                confirm_count INTEGER NOT NULL DEFAULT 0,
                pending_review INTEGER NOT NULL DEFAULT 0,
                was_trimmed INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_segments_start ON segments(start_ms)")
        db.execSQL("CREATE INDEX idx_segments_end ON segments(end_ms)")
    }

    private fun createHabits(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE habits (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                sort_order INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                archived INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE habit_checks (
                habit_id INTEGER NOT NULL,
                day TEXT NOT NULL,
                checked_at INTEGER NOT NULL,
                PRIMARY KEY (habit_id, day)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_habit_checks_day ON habit_checks(day)")
    }

    /** 图鉴登记表：仅记录每格手动登记阶段与首次达成时间戳（真正进度始终由真实记录推导）。 */
    private fun createCodex(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS codex_entries (
                entry_id TEXT PRIMARY KEY,
                ack_stage INTEGER NOT NULL DEFAULT 0,
                first_seen_at INTEGER NOT NULL DEFAULT 0,
                first_collected_at INTEGER NOT NULL DEFAULT 0,
                first_trimmed_at INTEGER NOT NULL DEFAULT 0,
                pinned INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    private fun dropLegacyRewardTables(db: SQLiteDatabase) {
        listOf(
            "reward_events",
            "reward_collectibles",
            "reward_inventory",
            "reward_freeze_days",
            "shop_items",
            "shop_orders",
        ).forEach { table ->
            db.execSQL("DROP TABLE IF EXISTS $table")
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE segments ADD COLUMN category TEXT NOT NULL DEFAULT ''")
        }
        if (oldVersion < 3) {
            createHabits(db)
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE segments ADD COLUMN last_confirmed_ms INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE segments ADD COLUMN confirm_count INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE segments ADD COLUMN pending_review INTEGER NOT NULL DEFAULT 0")
        }
        // v4 -> v5：收回旧版奖励表，新增 was_trimmed 列与图鉴登记表（学习记录与清单完全保留）
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE segments ADD COLUMN was_trimmed INTEGER NOT NULL DEFAULT 0")
            dropLegacyRewardTables(db)
            createCodex(db)
        }
    }

    companion object {
        private const val DB_NAME = "studyclock.db"
        private const val DB_VERSION = 5
    }
}
