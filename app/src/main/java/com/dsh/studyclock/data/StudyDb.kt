package com.dsh.studyclock.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class StudyDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        createSegments(db)
        createHabits(db)
        createRewards(db)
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
                pending_review INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_segments_start ON segments(start_ms)")
        db.execSQL("CREATE INDEX idx_segments_end ON segments(end_ms)")
    }

    /** 每日必做清单：habits 是"每天循环的任务"，habit_checks 是"某天打勾了"。 */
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

    /** 奖励系统：事件账本 + 盲盒图鉴 + 道具库存 + 连胜冻结日 + 自定义兑换券 + 兑换流水。 */
    private fun createRewards(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reward_events (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                event_key TEXT NOT NULL UNIQUE,
                kind TEXT NOT NULL,
                ref_segment_id INTEGER,
                coins INTEGER NOT NULL DEFAULT 0,
                xp INTEGER NOT NULL DEFAULT 0,
                detail TEXT NOT NULL DEFAULT '',
                meta TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_reward_events_seg ON reward_events(ref_segment_id)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reward_collectibles (
                item_id TEXT PRIMARY KEY,
                count INTEGER NOT NULL DEFAULT 1,
                first_at INTEGER NOT NULL,
                last_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reward_inventory (
                item_key TEXT PRIMARY KEY,
                qty INTEGER NOT NULL DEFAULT 0,
                text_val TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS reward_freeze_days (
                day TEXT PRIMARY KEY,
                used_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS shop_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                cost INTEGER NOT NULL,
                emoji TEXT NOT NULL DEFAULT '🎁',
                sort_order INTEGER NOT NULL DEFAULT 0,
                archived INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS shop_orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                item_id INTEGER,
                kind TEXT NOT NULL,
                name TEXT NOT NULL,
                cost INTEGER NOT NULL,
                emoji TEXT NOT NULL DEFAULT '🎁',
                status TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                used_at INTEGER
            )
            """.trimIndent()
        )

        seedDefaultShopItems(db)
    }

    private fun seedDefaultShopItems(db: SQLiteDatabase) {
        val count = db.rawQuery("SELECT COUNT(*) FROM shop_items", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        if (count > 0) return
        val defaults = listOf(
            Triple("刷 30 分钟手机", 60, "phone"),
            Triple("打 1 小时游戏", 140, "game"),
            Triple("看一集番 / 电影", 160, "film"),
            Triple("喝杯奶茶 / 咖啡", 180, "coffee"),
            Triple("赖床免早起券", 240, "sleep"),
        )
        defaults.forEachIndexed { idx, (name, cost, emoji) ->
            val values = ContentValues().apply {
                put("name", name)
                put("cost", cost)
                put("emoji", emoji)
                put("sort_order", idx + 1)
                put("archived", 0)
            }
            db.insert("shop_items", null, values)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 -> v2：加"大类"短标签列（历史记录一律为空串，数据不动）
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE segments ADD COLUMN category TEXT NOT NULL DEFAULT ''")
        }
        // v2 -> v3：每日必做清单
        if (oldVersion < 3) {
            createHabits(db)
        }
        // v3 -> v4：防忘关确认列 + 奖励系统表
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE segments ADD COLUMN last_confirmed_ms INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE segments ADD COLUMN confirm_count INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE segments ADD COLUMN pending_review INTEGER NOT NULL DEFAULT 0")
            createRewards(db)
        }
    }

    companion object {
        private const val DB_NAME = "studyclock.db"
        private const val DB_VERSION = 4
    }
}
