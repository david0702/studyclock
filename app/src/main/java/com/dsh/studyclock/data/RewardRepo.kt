package com.dsh.studyclock.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 奖励系统仓库：
 * - 「XP 与基础学习币」由有效分段 + 每日必做打勾实时推导（老记录自动回溯计入，改短时间自动缩回）；
 * - 「暴击/双倍卡/连胜倍率/确认小费/宝箱/任务/成就/重复返币」写入 reward_events（event_key 唯一防重复领取）；
 * - 「支出与兑换券」写入 shop_orders；
 * - 「盲盒图鉴」写入 reward_collectibles；
 * - 「道具库存/保底计数/桌面伴侣」写入 reward_inventory。
 */
class RewardRepo(
    private val helper: StudyDb,
    private val random: Random = Random.Default,
) {

    private fun db() = helper.writableDatabase

    private fun getInt(key: String, default: Int = 0): Int =
        db().query(
            "reward_inventory", arrayOf("qty"), "item_key = ?", arrayOf(key), null, null, null
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else default }

    private fun setInt(key: String, value: Int) {
        val values = ContentValues().apply {
            put("item_key", key)
            put("qty", value)
            put("text_val", "")
        }
        db().insertWithOnConflict("reward_inventory", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun getText(key: String): String =
        db().query(
            "reward_inventory", arrayOf("text_val"), "item_key = ?", arrayOf(key), null, null, null
        ).use { c -> if (c.moveToFirst()) c.getString(0) ?: "" else "" }

    private fun setText(key: String, value: String) {
        val values = ContentValues().apply {
            put("item_key", key)
            put("qty", 0)
            put("text_val", value)
        }
        db().insertWithOnConflict("reward_inventory", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun addInventory(key: String, delta: Int) {
        if (delta == 0) return
        setInt(key, (getInt(key) + delta).coerceAtLeast(0))
    }

    private fun insertEvent(
        eventKey: String,
        kind: String,
        coins: Int,
        xp: Int,
        refSegmentId: Long? = null,
        detail: String = "",
        meta: String = "",
        now: Long,
    ): Boolean {
        val values = ContentValues().apply {
            put("event_key", eventKey)
            put("kind", kind)
            if (refSegmentId != null) put("ref_segment_id", refSegmentId) else putNull("ref_segment_id")
            put("coins", coins)
            put("xp", xp)
            put("detail", detail)
            put("meta", meta)
            put("created_at", now)
        }
        return db().insertWithOnConflict(
            "reward_events", null, values, SQLiteDatabase.CONFLICT_IGNORE
        ) != -1L
    }

    private fun hasEvent(eventKey: String): Boolean =
        db().query(
            "reward_events", arrayOf("id"), "event_key = ?", arrayOf(eventKey), null, null, null, "1"
        ).use { it.moveToFirst() }

    private fun allEventKeys(): Set<String> {
        val out = HashSet<String>()
        db().query("reward_events", arrayOf("event_key"), null, null, null, null, null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    private fun sumEventTotals(): Pair<Int, Int> =
        db().rawQuery("SELECT COALESCE(SUM(coins), 0), COALESCE(SUM(xp), 0) FROM reward_events", null)
            .use { c -> if (c.moveToFirst()) c.getInt(0) to c.getInt(1) else 0 to 0 }

    private fun sumSpentCoins(): Int =
        db().rawQuery("SELECT COALESCE(SUM(cost), 0) FROM shop_orders", null)
            .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    private fun freezeDays(): Set<String> {
        val out = HashSet<String>()
        db().query("reward_freeze_days", arrayOf("day"), null, null, null, null, null).use { c ->
            while (c.moveToNext()) out.add(c.getString(0))
        }
        return out
    }

    private fun totalHabitCheckCount(): Int =
        db().rawQuery("SELECT COUNT(*) FROM habit_checks", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    /** 按学习日统计有效分段分钟数。 */
    private fun computeDayMinutes(segments: List<Segment>, dayMath: DayMath): Map<String, Int> {
        val accMs = HashMap<String, Long>()
        segments.filter { it.isEligibleForReward() }.forEach { seg ->
            val end = seg.endMs ?: return@forEach
            var cursor = seg.startMs
            while (cursor < end) {
                val d = dayMath.studyDate(cursor)
                val dayEnd = dayMath.endOf(d)
                val sliceEnd = minOf(end, dayEnd)
                val key = d.toString()
                accMs[key] = (accMs[key] ?: 0L) + (sliceEnd - cursor).coerceAtLeast(0L)
                cursor = sliceEnd
            }
        }
        return accMs.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
    }

    /**
     * 自动使用连胜冻结卡：如果昨天断学、前天是连续且有冻结卡，自动消耗 1 张保护昨天。
     */
    fun ensureAutoFreeze(allSegments: List<Segment>, dayMath: DayMath, now: Long) {
        val cards = getInt(KEY_FREEZE_CARD)
        if (cards <= 0) return
        val today = dayMath.studyDate(now)
        val yesterday = today.minusDays(1)
        val dayBefore = today.minusDays(2)
        val dayMinutes = computeDayMinutes(allSegments, dayMath)
        val active = dayMinutes.filterValues { it >= RewardCatalog.STREAK_MIN_MINUTES }.keys
        val frozen = freezeDays()
        val yKey = yesterday.toString()
        val bKey = dayBefore.toString()
        if (!active.contains(yKey) && !frozen.contains(yKey) &&
            (active.contains(bKey) || frozen.contains(bKey))
        ) {
            val values = ContentValues().apply {
                put("day", yKey)
                put("used_at", now)
            }
            val inserted = db().insertWithOnConflict(
                "reward_freeze_days", null, values, SQLiteDatabase.CONFLICT_IGNORE
            ) != -1L
            if (inserted) {
                addInventory(KEY_FREEZE_CARD, -1)
            }
        }
    }

    /** 生成完整的奖励页面快照（单次同步读取，毫秒级完成）。 */
    fun snapshot(
        allSegments: List<Segment>,
        activeHabitCount: Int,
        todayHabitDoneCount: Int,
        dayMath: DayMath,
        now: Long,
    ): RewardSnapshot {
        val today = dayMath.studyDate(now)
        val todayKey = today.toString()
        val eligible = allSegments.filter { it.isEligibleForReward() }
        val dayMinutes = computeDayMinutes(allSegments, dayMath)
        val frozen = freezeDays()
        val streak = RewardMath.computeStreak(dayMinutes, frozen, today)
        val claimedKeys = allEventKeys()

        // 1) 基础 XP / 金币（纯由真实记录推导）
        var baseXp = 0
        var baseCoins = 0
        eligible.forEach { seg ->
            val (xp, coins) = RewardMath.baseSegmentReward(seg.durationAt(seg.endMs ?: seg.startMs))
            baseXp += xp
            baseCoins += coins
        }
        val habitChecksTotal = totalHabitCheckCount()
        baseXp += habitChecksTotal * RewardCatalog.HABIT_CHECK_XP
        baseCoins += habitChecksTotal * RewardCatalog.HABIT_CHECK_COINS

        val (eventCoins, eventXp) = sumEventTotals()
        val totalXp = baseXp + eventXp
        val totalEarned = baseCoins + eventCoins
        val totalSpent = sumSpentCoins()
        val balance = (totalEarned - totalSpent).coerceAtLeast(0)

        // 2) 今日/本周分段与宝箱进度
        val todayStart = dayMath.startOf(today)
        val todayEnd = dayMath.endOf(today)
        val todaySegments = allSegments.filter { seg ->
            val end = seg.endAt(now)
            seg.startMs < todayEnd && end > todayStart
        }
        val todayMin = dayMinutes[todayKey] ?: 0
        val monday = dayMath.mondayOf(today)
        val weekKey = monday.toString()
        val weekMin = dayMath.weekDays(monday).sumOf { dayMinutes[it.toString()] ?: 0 }

        val dailyChests = listOf(
            ChestState(
                tier = 1,
                label = "铜箱",
                targetMin = 20,
                currentMin = todayMin,
                unlocked = todayMin >= 20,
                claimed = claimedKeys.contains("chest:$todayKey:1"),
                key = "chest:$todayKey:1",
            ),
            ChestState(
                tier = 2,
                label = "银箱",
                targetMin = 60,
                currentMin = todayMin,
                unlocked = todayMin >= 60,
                claimed = claimedKeys.contains("chest:$todayKey:2"),
                key = "chest:$todayKey:2",
            ),
            ChestState(
                tier = 3,
                label = "金箱",
                targetMin = 150,
                currentMin = todayMin,
                unlocked = todayMin >= 150,
                claimed = claimedKeys.contains("chest:$todayKey:3"),
                key = "chest:$todayKey:3",
            ),
        )
        val weeklyChest = ChestState(
            tier = 4,
            label = "钻石周箱",
            targetMin = 600,
            currentMin = weekMin,
            unlocked = weekMin >= 600,
            claimed = claimedKeys.contains("week_chest:$weekKey"),
            key = "week_chest:$weekKey",
        )

        // 3) 每日任务
        val dailyQuests = RewardMath.buildDailyQuests(
            today = today,
            todaySegments = todaySegments,
            todayMinutes = todayMin,
            habitCount = activeHabitCount,
            habitDoneCount = todayHabitDoneCount,
            claimedKeys = claimedKeys,
        )

        // 4) 盲盒图鉴
        val collectibles = readCollectibles()

        // 5) 成就徽章
        val totalConfirms = allSegments.sumOf { it.confirmCount }
        val achievements = RewardMath.buildAchievements(
            eligibleSegments = eligible,
            dayMinutes = dayMinutes,
            bestStreak = streak.best,
            ownedCollectibleCount = collectibles.size,
            totalConfirms = totalConfirms,
            totalHabitChecks = habitChecksTotal,
            dayMath = dayMath,
            claimedKeys = claimedKeys,
        )

        // 6) 商店 & 兑换记录
        val shopItems = readShopItems()
        val orders = readOrders()
        val equipped = getText(KEY_EQUIPPED).takeIf { it.isNotBlank() && RewardCatalog.byId(it) != null }

        return RewardSnapshot(
            totalXp = totalXp,
            level = RewardMath.levelInfo(totalXp),
            totalCoinsEarned = totalEarned,
            totalCoinsSpent = totalSpent,
            coinBalance = balance,
            streak = streak,
            starterClaimed = claimedKeys.contains(KEY_STARTER_EVENT),
            gachaTickets = getInt(KEY_GACHA_TICKET),
            freezeCards = getInt(KEY_FREEZE_CARD),
            doubleCards = getInt(KEY_DOUBLE_CARD),
            doubleArmed = getInt(KEY_DOUBLE_ARMED) > 0,
            pitySr = getInt(KEY_PITY_SR),
            pitySsr = getInt(KEY_PITY_SSR),
            totalPulls = getInt(KEY_TOTAL_PULLS),
            equippedId = equipped,
            collectibles = collectibles,
            dailyChests = dailyChests,
            weeklyChest = weeklyChest,
            dailyQuests = dailyQuests,
            achievements = achievements,
            shopItems = shopItems,
            pendingOrders = orders.filter { it.status == "pending" },
            usedOrders = orders.filter { it.status == "used" }.take(20),
        )
    }

    /**
     * 结算一段刚刚完成（或刚核对完）的学习记录。
     * 仅对 >= 1 分钟且未处于待核对状态的段生效。
     */
    fun settleSegment(
        seg: Segment,
        allSegments: List<Segment>,
        activeHabitCount: Int,
        todayHabitDoneCount: Int,
        dayMath: DayMath,
        now: Long,
        rollCrit: Boolean = true,
    ): SettlementResult? {
        if (!seg.isEligibleForReward()) return null
        val endMs = seg.endMs ?: return null
        val durationMs = (endMs - seg.startMs).coerceAtLeast(0L)
        if (durationMs < 60_000L) return null

        // 若该段已经结算过，不重复发事件
        val settledMarker = "seg_settled:${seg.id}"
        if (hasEvent(settledMarker)) return null

        val beforeSnap = snapshot(allSegments, activeHabitCount, todayHabitDoneCount, dayMath, now)
        val oldLevel = beforeSnap.level.level

        val minutes = (durationMs / 60_000L).toInt()
        val flowBonus = RewardMath.flowBonusCoins(minutes)
        val (baseXp, baseCoins) = RewardMath.baseSegmentReward(durationMs)
        val lines = ArrayList<RewardLine>()
        lines += RewardLine("专注 $minutes 分钟", minutes, minutes)
        if (flowBonus > 0) {
            val tierName = when {
                minutes >= 90 -> "深潜档加成"
                minutes >= 45 -> "心流档加成"
                minutes >= 25 -> "番茄档加成"
                else -> "沉浸起步加成"
            }
            lines += RewardLine(tierName, flowBonus, flowBonus, highlight = true)
        }

        val studyDay = dayMath.studyDate(seg.startMs)
        val dayKey = studyDay.toString()
        val dayMinutes = computeDayMinutes(allSegments, dayMath)
        val streak = RewardMath.computeStreak(dayMinutes, freezeDays(), studyDay)
        var extraCoins = 0
        var extraXp = 0
        var usedDouble = false
        var critMult: Double

        val d = db()
        d.beginTransaction()
        try {
            insertEvent(settledMarker, "settled", 0, 0, seg.id, "", "", now)

            // 1) 防忘确认小费（每次「还在学」+3 币，上限 4 次）
            val validConfirms = seg.confirmCount.coerceIn(0, RewardCatalog.CONFIRM_TIP_MAX_COUNT)
            if (validConfirms > 0) {
                val tip = validConfirms * RewardCatalog.CONFIRM_TIP_COINS
                if (insertEvent(
                        "seg_confirm:${seg.id}", "confirm", tip, tip, seg.id,
                        "确认 $validConfirms 次", validConfirms.toString(), now
                    )
                ) {
                    extraCoins += tip
                    extraXp += tip
                    lines += RewardLine("防忘确认 x$validConfirms", tip, tip)
                }
            }

            // 2) 每日首开奖（>= 5m）
            if (durationMs >= RewardCatalog.FIRST_DAILY_MIN_MS &&
                insertEvent(
                    "seg_first:$dayKey", "first_daily",
                    RewardCatalog.FIRST_DAILY_BONUS_COINS, RewardCatalog.FIRST_DAILY_BONUS_COINS,
                    seg.id, "今日首段", "", now
                )
            ) {
                extraCoins += RewardCatalog.FIRST_DAILY_BONUS_COINS
                extraXp += RewardCatalog.FIRST_DAILY_BONUS_COINS
                lines += RewardLine("今日首段破冰", RewardCatalog.FIRST_DAILY_BONUS_COINS, RewardCatalog.FIRST_DAILY_BONUS_COINS, true)
            }

            // 3) 连胜倍率加成
            val streakBonus = RewardMath.streakBonusCoins(baseCoins, streak.multiplier)
            if (streakBonus > 0 && insertEvent(
                    "seg_streak:${seg.id}", "streak_mult", streakBonus, 0, seg.id,
                    "连胜 ${streak.current} 天", streak.multiplier.toString(), now
                )
            ) {
                extraCoins += streakBonus
                val multText = String.format(Locale.ROOT, "%.2f", streak.multiplier).trimEnd('0').trimEnd('.')
                lines += RewardLine("连胜火焰 ${multText}×", streakBonus, 0, true)
            }

            // 4) 双倍结算卡（需提前激活且本段 >= 10 分钟）
            if (durationMs >= 10 * 60_000L && getInt(KEY_DOUBLE_ARMED) > 0 && getInt(KEY_DOUBLE_CARD) > 0) {
                addInventory(KEY_DOUBLE_CARD, -1)
                setInt(KEY_DOUBLE_ARMED, 0)
                if (insertEvent(
                        "seg_double:${seg.id}", "double", baseCoins, baseXp, seg.id,
                        "双倍卡生效", "", now
                    )
                ) {
                    usedDouble = true
                    extraCoins += baseCoins
                    extraXp += baseXp
                    lines += RewardLine("双倍结算卡 2×", baseCoins, baseXp, true)
                }
            }

            // 5) 专注暴击（>= 10 分钟概率触发）
            critMult = if (rollCrit) {
                RewardMath.rollCritMultiplier(durationMs, random.nextDouble())
            } else 1.0
            val critBonus = RewardMath.critBonusCoins(baseCoins, critMult)
            if (critBonus > 0 && insertEvent(
                    "seg_crit:${seg.id}", "crit", critBonus, 0, seg.id,
                    if (critMult >= 2.0) "灵感大爆发" else "专注暴击", critMult.toString(), now
                )
            ) {
                extraCoins += critBonus
                val label = if (critMult >= 2.0) "灵感大爆发 2×" else "专注暴击 1.5×"
                lines += RewardLine(label, critBonus, 0, true)
            }

            // 6) 连胜里程碑奖励
            RewardCatalog.STREAK_MILESTONES.forEach { (days, bonus) ->
                if (streak.current >= days &&
                    insertEvent(
                        "streak_milestone:$days", "streak_bonus", bonus, bonus, null,
                        "达成连续 $days 天", days.toString(), now
                    )
                ) {
                    extraCoins += bonus
                    extraXp += bonus
                    lines += RewardLine("连胜 $days 天里程碑", bonus, bonus, true)
                }
            }

            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }

        val afterSnap = snapshot(allSegments, activeHabitCount, todayHabitDoneCount, dayMath, now)
        return SettlementResult(
            segmentId = seg.id,
            durationMs = durationMs,
            totalCoins = baseCoins + extraCoins,
            totalXp = baseXp + extraXp,
            lines = lines,
            critMultiplier = critMult,
            usedDoubleCard = usedDouble,
            streakDays = streak.current,
            oldLevel = oldLevel,
            newLevel = afterSnap.level.level,
            newLevelTitle = afterSnap.level.title,
            readyChests = afterSnap.dailyChests.count { it.unlocked && !it.claimed } +
                if (afterSnap.weeklyChest.unlocked && !afterSnap.weeklyChest.claimed) 1 else 0,
            readyQuests = afterSnap.dailyQuests.count { it.completed && !it.claimed },
            readyAchievements = afterSnap.achievements.count { it.unlocked && !it.claimed },
        )
    }

    /**
     * 修改分段起止时间或删除分段后，同步修正挂在该分段上的加成事件（防刷金币 / 保持一致）。
     * 不会重新摇暴击，防止用户通过微调时间重复刷暴击！
     */
    fun reconcileSegment(updated: Segment?, deletedId: Long? = null) {
        val id = updated?.id ?: deletedId ?: return
        val d = db()
        if (updated == null || !updated.isEligibleForReward()) {
            d.delete("reward_events", "ref_segment_id = ?", arrayOf(id.toString()))
            return
        }
        val durationMs = updated.durationAt(updated.endMs ?: updated.startMs)
        val (baseXp, baseCoins) = RewardMath.baseSegmentReward(durationMs)

        val rows = ArrayList<Triple<Long, String, String>>()
        d.query(
            "reward_events", arrayOf("id", "kind", "meta"),
            "ref_segment_id = ?", arrayOf(id.toString()), null, null, null
        ).use { c ->
            while (c.moveToNext()) rows += Triple(c.getLong(0), c.getString(1), c.getString(2) ?: "")
        }

        rows.forEach { (rowId, kind, meta) ->
            when (kind) {
                "streak_mult" -> {
                    val mult = meta.toDoubleOrNull() ?: 1.0
                    val bonus = RewardMath.streakBonusCoins(baseCoins, mult)
                    val cv = ContentValues().apply { put("coins", bonus) }
                    d.update("reward_events", cv, "id = ?", arrayOf(rowId.toString()))
                }
                "crit" -> {
                    val mult = meta.toDoubleOrNull() ?: 1.0
                    val bonus = if (durationMs >= 10 * 60_000L) RewardMath.critBonusCoins(baseCoins, mult) else 0
                    val cv = ContentValues().apply { put("coins", bonus) }
                    d.update("reward_events", cv, "id = ?", arrayOf(rowId.toString()))
                }
                "double" -> {
                    val bonusC = if (durationMs >= 10 * 60_000L) baseCoins else 0
                    val bonusX = if (durationMs >= 10 * 60_000L) baseXp else 0
                    val cv = ContentValues().apply {
                        put("coins", bonusC)
                        put("xp", bonusX)
                    }
                    d.update("reward_events", cv, "id = ?", arrayOf(rowId.toString()))
                }
                "first_daily" -> {
                    if (durationMs < RewardCatalog.FIRST_DAILY_MIN_MS) {
                        d.delete("reward_events", "id = ?", arrayOf(rowId.toString()))
                    }
                }
            }
        }
    }

    /** 每日必做全部打勾时触发一次性奖励（不重复）。 */
    fun onHabitsAllCompleted(dayKey: String, now: Long): Boolean {
        return insertEvent(
            eventKey = "habit_all:$dayKey",
            kind = "habit_all",
            coins = RewardCatalog.HABIT_ALL_BONUS_COINS,
            xp = RewardCatalog.HABIT_ALL_BONUS_XP,
            detail = "清单全清",
            now = now,
        )
    }

    /** 新手启程礼包（让新用户或刚开始玩的人能立刻抽第一发盲盒）。 */
    fun claimStarterGift(now: Long): LootResult? {
        if (!insertEvent(
                KEY_STARTER_EVENT, "starter",
                RewardCatalog.STARTER_COINS, 20, detail = "新手启程礼包", now = now
            )
        ) return null
        addInventory(KEY_GACHA_TICKET, RewardCatalog.STARTER_TICKETS)
        return LootResult(
            title = "启程礼包",
            coins = RewardCatalog.STARTER_COINS,
            xp = 20,
            tickets = RewardCatalog.STARTER_TICKETS,
        )
    }

    /** 开启每日宝箱或钻石周箱。 */
    fun claimChest(chest: ChestState, now: Long): LootResult? {
        if (!chest.unlocked || chest.claimed) return null
        val (coinsRange, xp, ticketChance, doubleChance, freezeChance) = when (chest.tier) {
            1 -> ChestTable(20..40, 20, 0.25, 0.15, 0.0)
            2 -> ChestTable(45..80, 40, 0.45, 0.25, 0.10)
            3 -> ChestTable(90..150, 80, 1.0, 0.40, 0.25)
            else -> ChestTable(180..280, 160, 2.0, 1.0, 1.0) // 周箱必掉 2 券 + 双倍 + 冻结
        }
        val coins = random.nextInt(coinsRange.first, coinsRange.last + 1)
        if (!insertEvent(chest.key, "chest", coins, xp, detail = chest.label, now = now)) return null

        val tickets = when {
            ticketChance >= 2.0 -> 2
            ticketChance >= 1.0 -> 1
            random.nextDouble() < ticketChance -> 1
            else -> 0
        }
        val doubles = if (doubleChance >= 1.0 || random.nextDouble() < doubleChance) 1 else 0
        val freezes = if (freezeChance >= 1.0 || random.nextDouble() < freezeChance) 1 else 0
        addInventory(KEY_GACHA_TICKET, tickets)
        addInventory(KEY_DOUBLE_CARD, doubles)
        addInventory(KEY_FREEZE_CARD, freezes)

        return LootResult(
            title = "开启${chest.label}",
            coins = coins,
            xp = xp,
            tickets = tickets,
            doubleCards = doubles,
            freezeCards = freezes,
        )
    }

    private data class ChestTable(
        val coins: IntRange,
        val xp: Int,
        val ticketChance: Double,
        val doubleChance: Double,
        val freezeChance: Double,
    )

    fun claimQuest(dayKey: String, quest: QuestState, now: Long): LootResult? {
        if (!quest.completed || quest.claimed) return null
        val key = "quest:$dayKey:${quest.id}"
        if (!insertEvent(key, "quest", quest.rewardCoins, quest.rewardXp, detail = quest.title, now = now)) {
            return null
        }
        return LootResult(
            title = "任务完成：${quest.title}",
            coins = quest.rewardCoins,
            xp = quest.rewardXp,
        )
    }

    fun claimAchievement(ach: AchievementState, now: Long): LootResult? {
        if (!ach.unlocked || ach.claimed) return null
        val key = "ach:${ach.id}"
        if (!insertEvent(key, "achievement", ach.rewardCoins, ach.rewardXp, detail = ach.title, now = now)) {
            return null
        }
        return LootResult(
            title = "解锁成就：${ach.title}",
            coins = ach.rewardCoins,
            xp = ach.rewardXp,
        )
    }

    /** 抽一次书桌盲盒（优先消耗免费扭蛋券，否则扣 80 学习币）。 */
    fun pullGacha(availableCoins: Int, now: Long): GachaResult? {
        val tickets = getInt(KEY_GACHA_TICKET)
        val useTicket = tickets > 0
        if (!useTicket && availableCoins < RewardCatalog.GACHA_COST) return null

        val pitySr = getInt(KEY_PITY_SR)
        val pitySsr = getInt(KEY_PITY_SSR)
        val rolled = RewardMath.rollCollectible(pitySr, pitySsr, random.nextDouble(), random.nextDouble())

        val newPitySr = if (rolled.rarity == Rarity.SR || rolled.rarity == Rarity.SSR) 0 else pitySr + 1
        val newPitySsr = if (rolled.rarity == Rarity.SSR) 0 else pitySsr + 1

        var isNew: Boolean
        var newCount: Int
        var refund = 0

        val d = db()
        d.beginTransaction()
        try {
            if (useTicket) {
                addInventory(KEY_GACHA_TICKET, -1)
            } else {
                val order = ContentValues().apply {
                    putNull("item_id")
                    put("kind", "gacha_pull")
                    put("name", "书桌盲盒单抽")
                    put("cost", RewardCatalog.GACHA_COST)
                    put("emoji", "gift")
                    put("status", "instant")
                    put("created_at", now)
                    put("used_at", now)
                }
                d.insert("shop_orders", null, order)
            }

            setInt(KEY_PITY_SR, newPitySr)
            setInt(KEY_PITY_SSR, newPitySsr)
            addInventory(KEY_TOTAL_PULLS, 1)

            val existing = d.query(
                "reward_collectibles", arrayOf("count"),
                "item_id = ?", arrayOf(rolled.id), null, null, null
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else null }

            if (existing == null) {
                isNew = true
                newCount = 1
                val cv = ContentValues().apply {
                    put("item_id", rolled.id)
                    put("count", 1)
                    put("first_at", now)
                    put("last_at", now)
                }
                d.insert("reward_collectibles", null, cv)
                // 第一件抽到的自动装备成桌面伴侣
                if (getText(KEY_EQUIPPED).isBlank()) setText(KEY_EQUIPPED, rolled.id)
            } else {
                isNew = false
                newCount = existing + 1
                refund = rolled.rarity.dupRefund
                val cv = ContentValues().apply {
                    put("count", newCount)
                    put("last_at", now)
                }
                d.update("reward_collectibles", cv, "item_id = ?", arrayOf(rolled.id))
                insertEvent(
                    eventKey = "gacha_dup:${rolled.id}:$now:${random.nextInt(10000)}",
                    kind = "gacha_dup",
                    coins = refund,
                    xp = 0,
                    detail = "重复返币：${rolled.name}",
                    now = now,
                )
            }
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }

        return GachaResult(
            def = rolled,
            isNew = isNew,
            newCount = newCount,
            refundCoins = refund,
            usedTicket = useTicket,
            pitySr = newPitySr,
            pitySsr = newPitySsr,
        )
    }

    fun equipCollectible(itemId: String) {
        if (RewardCatalog.byId(itemId) != null) setText(KEY_EQUIPPED, itemId)
    }

    fun buySystemCard(kind: String, availableCoins: Int, now: Long): Boolean {
        val (invKey, name, cost, icon) = when (kind) {
            KEY_FREEZE_CARD -> CardSpec(KEY_FREEZE_CARD, "连胜冻结卡", RewardCatalog.FREEZE_CARD_COST, "shield")
            KEY_DOUBLE_CARD -> CardSpec(KEY_DOUBLE_CARD, "双倍结算卡", RewardCatalog.DOUBLE_CARD_COST, "bolt")
            else -> return false
        }
        if (availableCoins < cost) return false
        val d = db()
        d.beginTransaction()
        try {
            val cv = ContentValues().apply {
                putNull("item_id")
                put("kind", kind)
                put("name", name)
                put("cost", cost)
                put("emoji", icon)
                put("status", "instant")
                put("created_at", now)
                put("used_at", now)
            }
            d.insert("shop_orders", null, cv)
            addInventory(invKey, 1)
            d.setTransactionSuccessful()
        } finally {
            d.endTransaction()
        }
        return true
    }

    private data class CardSpec(val key: String, val name: String, val cost: Int, val icon: String)

    fun toggleArmDoubleCard(): Boolean {
        val cur = getInt(KEY_DOUBLE_ARMED) > 0
        if (!cur && getInt(KEY_DOUBLE_CARD) <= 0) return false
        val next = !cur
        setInt(KEY_DOUBLE_ARMED, if (next) 1 else 0)
        return next
    }

    fun redeemShopItem(item: ShopItem, availableCoins: Int, now: Long): Boolean {
        if (availableCoins < item.cost) return false
        val cv = ContentValues().apply {
            put("item_id", item.id)
            put("kind", "real_reward")
            put("name", item.name)
            put("cost", item.cost)
            put("emoji", item.emoji)
            put("status", "pending")
            put("created_at", now)
            putNull("used_at")
        }
        db().insert("shop_orders", null, cv)
        return true
    }

    fun markOrderUsed(orderId: Long, now: Long) {
        val cv = ContentValues().apply {
            put("status", "used")
            put("used_at", now)
        }
        db().update("shop_orders", cv, "id = ?", arrayOf(orderId.toString()))
    }

    fun refundPendingOrder(orderId: Long) {
        db().delete("shop_orders", "id = ? AND status = 'pending'", arrayOf(orderId.toString()))
    }

    fun addShopItem(name: String, cost: Int, icon: String): Long {
        val maxOrder = db().rawQuery("SELECT COALESCE(MAX(sort_order), 0) FROM shop_items", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("cost", cost.coerceIn(10, 9999))
            put("emoji", icon.ifBlank { "gift" })
            put("sort_order", maxOrder + 1)
            put("archived", 0)
        }
        return db().insert("shop_items", null, cv)
    }

    fun updateShopItem(id: Long, name: String, cost: Int, icon: String) {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("cost", cost.coerceIn(10, 9999))
            put("emoji", icon.ifBlank { "gift" })
        }
        db().update("shop_items", cv, "id = ?", arrayOf(id.toString()))
    }

    fun archiveShopItem(id: Long) {
        val cv = ContentValues().apply { put("archived", 1) }
        db().update("shop_items", cv, "id = ?", arrayOf(id.toString()))
    }

    private fun readCollectibles(): List<OwnedCollectible> {
        val out = ArrayList<OwnedCollectible>()
        db().query(
            "reward_collectibles",
            arrayOf("item_id", "count", "first_at", "last_at"),
            null, null, null, null, "last_at DESC"
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val def = RewardCatalog.byId(id) ?: continue
                out += OwnedCollectible(def, c.getInt(1), c.getLong(2), c.getLong(3))
            }
        }
        return out
    }

    private fun readShopItems(): List<ShopItem> {
        val out = ArrayList<ShopItem>()
        db().query(
            "shop_items",
            arrayOf("id", "name", "cost", "emoji", "sort_order"),
            "archived = 0", null, null, null, "sort_order ASC, id ASC"
        ).use { c ->
            while (c.moveToNext()) {
                out += ShopItem(
                    id = c.getLong(0),
                    name = c.getString(1) ?: "",
                    cost = c.getInt(2),
                    emoji = c.getString(3) ?: "gift",
                    sortOrder = c.getInt(4),
                )
            }
        }
        return out
    }

    private fun readOrders(): List<ShopOrder> {
        val out = ArrayList<ShopOrder>()
        db().query(
            "shop_orders",
            arrayOf("id", "item_id", "kind", "name", "cost", "emoji", "status", "created_at", "used_at"),
            "kind = 'real_reward'",
            null, null, null, "created_at DESC", "60"
        ).use { c ->
            while (c.moveToNext()) {
                val itemIdIdx = 1
                val usedIdx = 8
                out += ShopOrder(
                    id = c.getLong(0),
                    itemId = if (c.isNull(itemIdIdx)) null else c.getLong(itemIdIdx),
                    kind = c.getString(2) ?: "real_reward",
                    name = c.getString(3) ?: "",
                    cost = c.getInt(4),
                    emoji = c.getString(5) ?: "gift",
                    status = c.getString(6) ?: "pending",
                    createdAt = c.getLong(7),
                    usedAt = if (c.isNull(usedIdx)) null else c.getLong(usedIdx),
                )
            }
        }
        return out
    }

    /** 供 AutoBackup JSON 导出的轻量奖励摘要。 */
    fun exportSummary(): org.json.JSONObject {
        val obj = org.json.JSONObject()
        val (evCoins, evXp) = sumEventTotals()
        obj.put("eventCoins", evCoins)
        obj.put("eventXp", evXp)
        obj.put("spentCoins", sumSpentCoins())
        obj.put("gachaTickets", getInt(KEY_GACHA_TICKET))
        obj.put("freezeCards", getInt(KEY_FREEZE_CARD))
        obj.put("doubleCards", getInt(KEY_DOUBLE_CARD))
        obj.put("totalPulls", getInt(KEY_TOTAL_PULLS))
        obj.put("equippedId", getText(KEY_EQUIPPED))
        val cols = org.json.JSONArray()
        readCollectibles().forEach { oc ->
            cols.put(org.json.JSONObject().apply {
                put("id", oc.def.id)
                put("count", oc.count)
                put("firstAt", oc.firstAt)
            })
        }
        obj.put("collectibles", cols)
        return obj
    }

    companion object {
        const val KEY_FREEZE_CARD = "freeze_card"
        const val KEY_DOUBLE_CARD = "double_card"
        private const val KEY_DOUBLE_ARMED = "double_armed"
        private const val KEY_GACHA_TICKET = "gacha_ticket"
        private const val KEY_PITY_SR = "pity_sr"
        private const val KEY_PITY_SSR = "pity_ssr"
        private const val KEY_TOTAL_PULLS = "total_pulls"
        private const val KEY_EQUIPPED = "equipped_collectible"
        private const val KEY_STARTER_EVENT = "starter_gift_v1"
    }
}
