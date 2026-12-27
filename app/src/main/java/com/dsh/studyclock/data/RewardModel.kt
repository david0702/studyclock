package com.dsh.studyclock.data

import java.time.LocalDate
import kotlin.math.roundToInt

/** 稀有度：常见 / 稀有 / 史诗 / 传说。 */
enum class Rarity(
    val label: String,
    val weight: Int,
    val dupRefund: Int,
    val colorHex: Long,
    val bgHex: Long,
) {
    N("常见", 55, 15, 0xFF607D8B, 0xFFECEFF1),
    R("稀有", 28, 35, 0xFF2B7CD3, 0xFFE3F2FD),
    SR("史诗", 13, 90, 0xFF8B5CF6, 0xFFF3E8FF),
    SSR("传说", 4, 250, 0xFFD97706, 0xFFFEF3C7),
}

/** 书桌盲盒图鉴项（纯本地矢量绘制，零外链资源）。 */
data class CollectibleDef(
    val id: String,
    val name: String,
    val rarity: Rarity,
    val flavor: String,
)

data class OwnedCollectible(
    val def: CollectibleDef,
    val count: Int,
    val firstAt: Long,
    val lastAt: Long,
) {
    val stars: Int get() = count.coerceIn(1, 5)
}

data class LevelInfo(
    val level: Int,
    val title: String,
    val totalXp: Int,
    val levelStartXp: Int,
    val nextLevelXp: Int,
) {
    val progress: Float
        get() = if (nextLevelXp <= levelStartXp) 1f
        else ((totalXp - levelStartXp).toFloat() / (nextLevelXp - levelStartXp)).coerceIn(0f, 1f)
    val xpToNext: Int get() = (nextLevelXp - totalXp).coerceAtLeast(0)
}

data class StreakInfo(
    val current: Int,
    val best: Int,
    val todayMinutes: Int,
    val todayLit: Boolean,
    val multiplier: Double,
    val frozenDaysUsed: Int,
)

data class ChestState(
    val tier: Int, // 1=铜, 2=银, 3=金, 4=周钻石
    val label: String,
    val targetMin: Int,
    val currentMin: Int,
    val unlocked: Boolean,
    val claimed: Boolean,
    val key: String,
)

data class QuestState(
    val id: String,
    val title: String,
    val desc: String,
    val current: Int,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
) {
    val completed: Boolean get() = current >= target
    val progress: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

data class AchievementState(
    val id: String,
    val title: String,
    val desc: String,
    val symbol: String,
    val current: Int,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean,
) {
    val unlocked: Boolean get() = current >= target
    val progress: Float get() = if (target <= 0) 1f else (current.toFloat() / target).coerceIn(0f, 1f)
}

data class ShopItem(
    val id: Long,
    val name: String,
    val cost: Int,
    val emoji: String,
    val sortOrder: Int,
)

data class ShopOrder(
    val id: Long,
    val itemId: Long?,
    val kind: String,
    val name: String,
    val cost: Int,
    val emoji: String,
    val status: String, // "pending", "used", "instant"
    val createdAt: Long,
    val usedAt: Long?,
)

/** 结算明细中的一行。 */
data class RewardLine(
    val label: String,
    val coins: Int,
    val xp: Int = 0,
    val highlight: Boolean = false,
)

/** 每次暂停并完成一段时的结算结果（用于弹出即时反馈卡片）。 */
data class SettlementResult(
    val segmentId: Long,
    val durationMs: Long,
    val totalCoins: Int,
    val totalXp: Int,
    val lines: List<RewardLine>,
    val critMultiplier: Double, // 1.0 / 1.5 / 2.0
    val usedDoubleCard: Boolean,
    val streakDays: Int,
    val oldLevel: Int,
    val newLevel: Int,
    val newLevelTitle: String,
    val readyChests: Int,
    val readyQuests: Int,
    val readyAchievements: Int,
) {
    val leveledUp: Boolean get() = newLevel > oldLevel
}

/** 拆宝箱 / 领任务 / 领成就 的统一弹窗反馈。 */
data class LootResult(
    val title: String,
    val coins: Int,
    val xp: Int,
    val tickets: Int = 0,
    val doubleCards: Int = 0,
    val freezeCards: Int = 0,
)

data class GachaResult(
    val def: CollectibleDef,
    val isNew: Boolean,
    val newCount: Int,
    val refundCoins: Int,
    val usedTicket: Boolean,
    val pitySr: Int,
    val pitySsr: Int,
)

data class RewardSnapshot(
    val totalXp: Int,
    val level: LevelInfo,
    val totalCoinsEarned: Int,
    val totalCoinsSpent: Int,
    val coinBalance: Int,
    val streak: StreakInfo,
    val starterClaimed: Boolean,
    val gachaTickets: Int,
    val freezeCards: Int,
    val doubleCards: Int,
    val doubleArmed: Boolean,
    val pitySr: Int,
    val pitySsr: Int,
    val totalPulls: Int,
    val equippedId: String?,
    val collectibles: List<OwnedCollectible>,
    val dailyChests: List<ChestState>,
    val weeklyChest: ChestState,
    val dailyQuests: List<QuestState>,
    val achievements: List<AchievementState>,
    val shopItems: List<ShopItem>,
    val pendingOrders: List<ShopOrder>,
    val usedOrders: List<ShopOrder>,
) {
    val unclaimedCount: Int
        get() {
            var n = 0
            if (!starterClaimed) n++
            n += dailyChests.count { it.unlocked && !it.claimed }
            if (weeklyChest.unlocked && !weeklyChest.claimed) n++
            n += dailyQuests.count { it.completed && !it.claimed }
            n += achievements.count { it.unlocked && !it.claimed }
            return n
        }

    val equippedDef: CollectibleDef?
        get() = equippedId?.let { RewardCatalog.byId(it) }
}

/** 固定配置目录：图鉴、头衔、里程碑常量。 */
object RewardCatalog {

    const val GACHA_COST = 80
    const val FREEZE_CARD_COST = 180
    const val DOUBLE_CARD_COST = 120
    const val SR_PITY_LIMIT = 10
    const val SSR_PITY_LIMIT = 40
    const val STREAK_MIN_MINUTES = 15
    const val STARTER_COINS = 80
    const val STARTER_TICKETS = 1
    const val HABIT_CHECK_COINS = 10
    const val HABIT_CHECK_XP = 10
    const val HABIT_ALL_BONUS_COINS = 20
    const val HABIT_ALL_BONUS_XP = 20
    const val CONFIRM_TIP_COINS = 3
    const val CONFIRM_TIP_MAX_COUNT = 4
    const val FIRST_DAILY_BONUS_COINS = 15
    const val FIRST_DAILY_MIN_MS = 5 * 60_000L

    val LEVEL_TITLES = listOf(
        "刚翻开书",
        "笔帽已拔",
        "进入状态",
        "草稿杀手",
        "台灯常客",
        "心流学徒",
        "时间折纸师",
        "专注潜航员",
        "知识猎人",
        "破壁者",
        "图书馆幻影",
        "深夜炼金师",
        "定力宗师",
        "时间领主",
        "传说学者",
    )

    val COLLECTIBLES: List<CollectibleDef> = listOf(
        // N - 常见 (7)
        CollectibleDef("pencil", "木头铅笔", Rarity.N, "削得刚刚好，写题特别顺手。"),
        CollectibleDef("sticky", "荧光便签", Rarity.N, "记着今天最不想忘的一件事。"),
        CollectibleDef("ruler", "透明直尺", Rarity.N, "画出工整下划线的小快乐。"),
        CollectibleDef("thermos", "保温杯", Rarity.N, "续命温水，久坐记得喝一口。"),
        CollectibleDef("highlighter", "薄荷荧光笔", Rarity.N, "划出来的重点看起来都会考。"),
        CollectibleDef("eraser", "白净橡皮", Rarity.N, "允许写错，擦掉重写就好。"),
        CollectibleDef("clip", "金属长尾夹", Rarity.N, "把散乱讲义温柔收在一起。"),
        // R - 稀有 (6)
        CollectibleDef("coffee", "手冲咖啡", Rarity.R, "醇香回神，下午两点救星。"),
        CollectibleDef("mech_pencil", "金属自动铅", Rarity.R, "咔哒一声，思路也跟着对齐。"),
        CollectibleDef("desk_lamp", "复古小台灯", Rarity.R, "深夜书桌上一圈暖黄的安全感。"),
        CollectibleDef("hourglass", "木框沙漏", Rarity.R, "细沙静静落完，就是一段好时光。"),
        CollectibleDef("cat_weight", "猫猫镇纸", Rarity.R, "眯着眼帮你压住翻翘的课本。"),
        CollectibleDef("headphones", "降噪耳机", Rarity.R, "戴上它，世界自动调成静音。"),
        // SR - 史诗 (4)
        CollectibleDef("typewriter", "老式打字机", Rarity.SR, "每一行思考都像在落笔成章。"),
        CollectibleDef("pcb", "全息电路板", Rarity.SR, "精密逻辑在荧光走线间闪烁。"),
        CollectibleDef("globe", "星图地球仪", Rarity.SR, "书桌虽小，目光可以走得很远。"),
        CollectibleDef("gold_pen", "鎏金钢笔", Rarity.SR, "签下每一个「今日已搞定」。"),
        // SSR - 传说 (3)
        CollectibleDef("star_glass", "永动星漏", Rarity.SSR, "传说只有深度专注的人才会看到星屑倒流。"),
        CollectibleDef("prism", "灵感棱镜", Rarity.SSR, "把枯燥习题折射成灵光一闪。"),
        CollectibleDef("cat_shelf", "猫神书架", Rarity.SSR, "它守护着所有熬过的夜和攒下的页数。"),
    )

    private val byIdMap = COLLECTIBLES.associateBy { it.id }

    fun byId(id: String): CollectibleDef? = byIdMap[id]

    val STREAK_MILESTONES: Map<Int, Int> = mapOf(
        3 to 30,
        7 to 80,
        14 to 160,
        30 to 350,
        60 to 700,
        100 to 1200,
    )
}

/** 奖励系统纯数学与规则引擎（零 Android 依赖）。 */
object RewardMath {

    private val LEVEL_THRESHOLDS = intArrayOf(
        0, 60, 150, 280, 450, 680, 960, 1300, 1700, 2180, 2740, 3400, 4160, 5020, 6000
    )

    fun xpForLevel(level: Int): Int {
        if (level <= 1) return 0
        val idx = level - 1
        return if (idx < LEVEL_THRESHOLDS.size) LEVEL_THRESHOLDS[idx]
        else LEVEL_THRESHOLDS.last() + (idx - (LEVEL_THRESHOLDS.size - 1)) * 1200
    }

    fun levelInfo(totalXp: Int): LevelInfo {
        val safeXp = totalXp.coerceAtLeast(0)
        var lvl = 1
        while (safeXp >= xpForLevel(lvl + 1)) lvl++
        val title = RewardCatalog.LEVEL_TITLES.getOrElse(lvl - 1) {
            "传说学者 · ${lvl - RewardCatalog.LEVEL_TITLES.size + 1}阶".replace(" · ", " ")
        }
        return LevelInfo(
            level = lvl,
            title = title,
            totalXp = safeXp,
            levelStartXp = xpForLevel(lvl),
            nextLevelXp = xpForLevel(lvl + 1),
        )
    }

    /** 单段专注阶梯奖励金币（鼓励沉浸长段，减少切碎）。 */
    fun flowBonusCoins(minutes: Int): Int = when {
        minutes >= 90 -> 60
        minutes >= 45 -> 25
        minutes >= 25 -> 12
        minutes >= 15 -> 5
        else -> 0
    }

    /** 单段基础奖励（XP, 金币）；不足 1 分钟为 0。 */
    fun baseSegmentReward(durationMs: Long): Pair<Int, Int> {
        if (durationMs < 60_000L) return 0 to 0
        val minutes = (durationMs / 60_000L).toInt()
        val flow = flowBonusCoins(minutes)
        return (minutes + flow) to (minutes + flow)
    }

    fun streakMultiplier(streakDays: Int): Double = when {
        streakDays >= 30 -> 1.8
        streakDays >= 14 -> 1.5
        streakDays >= 7 -> 1.3
        streakDays >= 3 -> 1.15
        else -> 1.0
    }

    /** 计算专注连胜天数（每日有效专注 >= 15m 或使用过冻结卡即算连接）。 */
    fun computeStreak(
        dayMinutes: Map<String, Int>,
        freezeDays: Set<String>,
        today: LocalDate,
        minMinutes: Int = RewardCatalog.STREAK_MIN_MINUTES,
    ): StreakInfo {
        val activeDays = dayMinutes.filterValues { it >= minMinutes }.keys
        val connected = activeDays + freezeDays
        val todayKey = today.toString()
        val todayMin = dayMinutes[todayKey] ?: 0
        val todayLit = todayMin >= minMinutes

        var cursor = if (connected.contains(todayKey)) today else today.minusDays(1)
        var current = 0
        while (connected.contains(cursor.toString())) {
            current++
            cursor = cursor.minusDays(1)
        }

        // 计算历史最长连胜
        val sortedDates = connected.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in sortedDates) {
            if (prev != null && prev.plusDays(1) == d) run++ else run = 1
            if (run > best) best = run
            prev = d
        }
        // 只算实际有学习的日子在当前连胜中的显示
        val mult = streakMultiplier(current)
        return StreakInfo(
            current = current,
            best = maxOf(best, current),
            todayMinutes = todayMin,
            todayLit = todayLit,
            multiplier = mult,
            frozenDaysUsed = freezeDays.size,
        )
    }

    /** 计算某段按当前状态能额外获得的「连胜倍率加奖金币」。 */
    fun streakBonusCoins(baseCoins: Int, multiplier: Double): Int {
        if (baseCoins <= 0 || multiplier <= 1.0) return 0
        return (baseCoins * (multiplier - 1.0)).roundToInt().coerceAtLeast(1)
    }

    /**
     * 专注暴击判定：单段 >= 10 分钟触发概率强化。
     * 5% 概率 2.0×（灵感大爆发），20% 概率 1.5×（专注暴击）。
     */
    fun rollCritMultiplier(durationMs: Long, randomUnit: Double): Double {
        if (durationMs < 10 * 60_000L) return 1.0
        return when {
            randomUnit < 0.05 -> 2.0
            randomUnit < 0.25 -> 1.5
            else -> 1.0
        }
    }

    fun critBonusCoins(baseCoins: Int, critMultiplier: Double): Int {
        if (baseCoins <= 0 || critMultiplier <= 1.0) return 0
        return (baseCoins * (critMultiplier - 1.0)).roundToInt().coerceAtLeast(1)
    }

    /**
     * 盲盒抽卡（带真保底）：
     * - 连续 39 抽未出 SSR -> 第 40 抽必出 SSR
     * - 连续 9 抽未出 SR/SSR -> 第 10 抽必出 SR 或 SSR
     */
    fun rollCollectible(
        pitySr: Int,
        pitySsr: Int,
        rarityRoll: Double,
        itemRoll: Double,
    ): CollectibleDef {
        val rarity = when {
            pitySsr >= RewardCatalog.SSR_PITY_LIMIT - 1 -> Rarity.SSR
            pitySr >= RewardCatalog.SR_PITY_LIMIT - 1 -> {
                val srPool = Rarity.SR.weight + Rarity.SSR.weight
                if (rarityRoll * srPool < Rarity.SSR.weight) Rarity.SSR else Rarity.SR
            }
            else -> {
                val v = rarityRoll * 100.0
                when {
                    v < Rarity.SSR.weight -> Rarity.SSR
                    v < Rarity.SSR.weight + Rarity.SR.weight -> Rarity.SR
                    v < Rarity.SSR.weight + Rarity.SR.weight + Rarity.R.weight -> Rarity.R
                    else -> Rarity.N
                }
            }
        }
        val pool = RewardCatalog.COLLECTIBLES.filter { it.rarity == rarity }
        val idx = (itemRoll * pool.size).toInt().coerceIn(0, pool.lastIndex)
        return pool[idx]
    }

    /** 按日期确定性选出今日 3 个小任务。 */
    fun buildDailyQuests(
        today: LocalDate,
        todaySegments: List<Segment>,
        todayMinutes: Int,
        habitCount: Int,
        habitDoneCount: Int,
        claimedKeys: Set<String>,
    ): List<QuestState> {
        val dayKey = today.toString()
        val eligible = todaySegments.filter { it.isEligibleForReward() }
        val longestMin = eligible.maxOfOrNull { (it.durationAt(it.endMs ?: 0L) / 60_000L).toInt() } ?: 0
        val categorized = eligible.count { it.category.isNotBlank() }
        val confirmed = eligible.sumOf { it.confirmCount } + todaySegments.filter { it.isRunning }.sumOf { it.confirmCount }
        val fiveMinSegs = eligible.count { it.durationAt(it.endMs ?: 0L) >= 5 * 60_000L }

        val pool = mutableListOf(
            QuestState(
                id = "start15",
                title = "热身起跑",
                desc = "今天完成 1 段满 15 分钟的专注",
                current = longestMin.coerceAtMost(15),
                target = 15,
                rewardCoins = 25,
                rewardXp = 25,
                claimed = claimedKeys.contains("quest:$dayKey:start15"),
            ),
            QuestState(
                id = "focus30",
                title = "心流小试",
                desc = "今天完成 1 段满 30 分钟的专注",
                current = longestMin.coerceAtMost(30),
                target = 30,
                rewardCoins = 40,
                rewardXp = 35,
                claimed = claimedKeys.contains("quest:$dayKey:focus30"),
            ),
            QuestState(
                id = "cat2",
                title = "标签整理",
                desc = "今天给 2 段记录写上大类标签",
                current = categorized.coerceAtMost(2),
                target = 2,
                rewardCoins = 25,
                rewardXp = 20,
                claimed = claimedKeys.contains("quest:$dayKey:cat2"),
            ),
            QuestState(
                id = "total90",
                title = "稳步推进",
                desc = "今天累计有效学习 90 分钟",
                current = todayMinutes.coerceAtMost(90),
                target = 90,
                rewardCoins = 50,
                rewardXp = 45,
                claimed = claimedKeys.contains("quest:$dayKey:total90"),
            ),
            QuestState(
                id = "segs3",
                title = "三连出击",
                desc = "今天完成 3 段满 5 分钟的学习",
                current = fiveMinSegs.coerceAtMost(3),
                target = 3,
                rewardCoins = 35,
                rewardXp = 25,
                claimed = claimedKeys.contains("quest:$dayKey:segs3"),
            ),
            QuestState(
                id = "confirm1",
                title = "专注打卡",
                desc = "在提醒中点 1 次「还在学」",
                current = confirmed.coerceAtMost(1),
                target = 1,
                rewardCoins = 20,
                rewardXp = 15,
                claimed = claimedKeys.contains("quest:$dayKey:confirm1"),
            ),
        )
        if (habitCount > 0) {
            pool.add(
                QuestState(
                    id = "habits",
                    title = "清单联动",
                    desc = "完成今天全部每日必做",
                    current = habitDoneCount.coerceAtMost(habitCount),
                    target = habitCount,
                    rewardCoins = 35,
                    rewardXp = 30,
                    claimed = claimedKeys.contains("quest:$dayKey:habits"),
                )
            )
        }

        // 总是保留 1 个「起跑/时长」类 + 轮换另外 2 个，保证每天新鲜又可达
        val seed = (today.toEpochDay() and 0x7FFFFFFFL).toInt()
        val first = pool[0]
        val rest = pool.drop(1)
        val idx1 = seed % rest.size
        val idx2 = (seed / 3 + 2) % rest.size
        val picked = linkedSetOf(first, rest[idx1])
        if (picked.size < 3) picked.add(rest[idx2])
        if (picked.size < 3) picked.add(rest[(idx2 + 1) % rest.size])
        return picked.toList()
    }

    /** 基于真实历史计算 16 项成就徽章状态。 */
    fun buildAchievements(
        eligibleSegments: List<Segment>,
        dayMinutes: Map<String, Int>,
        bestStreak: Int,
        ownedCollectibleCount: Int,
        totalConfirms: Int,
        totalHabitChecks: Int,
        dayMath: DayMath,
        claimedKeys: Set<String>,
    ): List<AchievementState> {
        val segCount = eligibleSegments.size
        val totalMin = (eligibleSegments.sumOf { it.durationAt(it.endMs ?: it.startMs) } / 60_000L).toInt()
        val maxSegMin = (eligibleSegments.maxOfOrNull { it.durationAt(it.endMs ?: it.startMs) } ?: 0L) / 60_000L
        val maxDayMin = dayMinutes.values.maxOrNull() ?: 0
        val categorized = eligibleSegments.count { it.category.isNotBlank() }

        val hasNightOwl = eligibleSegments.any { seg ->
            val end = seg.endMs ?: seg.startMs
            val z = java.time.Instant.ofEpochMilli(end).atZone(java.time.ZoneId.systemDefault())
            z.hour in 0..4
        }
        val hasEarlyBird = eligibleSegments.any { seg ->
            val z = java.time.Instant.ofEpochMilli(seg.startMs).atZone(java.time.ZoneId.systemDefault())
            z.hour in 5..7
        }

        fun ach(id: String, title: String, desc: String, sym: String, cur: Int, target: Int, coins: Int, xp: Int) =
            AchievementState(
                id = id,
                title = title,
                desc = desc,
                symbol = sym,
                current = cur.coerceAtMost(target),
                target = target,
                rewardCoins = coins,
                rewardXp = xp,
                claimed = claimedKeys.contains("ach:$id"),
            )

        return listOf(
            ach("first_seg", "首次启程", "完成第 1 段有效学习", "seed", segCount, 1, 30, 30),
            ach("segs_10", "渐入佳境", "累计完成 10 段学习", "book", segCount, 10, 60, 50),
            ach("pomo_25", "番茄老手", "单段专注达到 25 分钟", "tomato", maxSegMin.toInt(), 25, 40, 35),
            ach("flow_90", "心流深潜", "单段专注达到 90 分钟", "wave", maxSegMin.toInt(), 90, 120, 100),
            ach("day_100", "百分钟日", "单日累计达到 100 分钟", "bolt", maxDayMin, 100, 60, 50),
            ach("day_240", "四小时战神", "单日累计达到 240 分钟", "flame", maxDayMin, 240, 150, 120),
            ach("streak_3", "三日点火", "连续学习达到 3 天", "sparkle", bestStreak, 3, 50, 40),
            ach("streak_7", "七日长明", "连续学习达到 7 天", "lantern", bestStreak, 7, 120, 100),
            ach("streak_30", "月度传说", "连续学习达到 30 天", "crown", bestStreak, 30, 400, 300),
            ach("total_10h", "十小时碑", "累计有效学习 10 小时", "hourglass", totalMin, 600, 100, 80),
            ach("total_50h", "五十小时碑", "累计有效学习 50 小时", "trophy", totalMin, 3000, 300, 250),
            ach("total_100h", "百时宗师", "累计有效学习 100 小时", "gem", totalMin, 6000, 600, 500),
            ach("cat_10", "整理控", "给 10 段记录写上大类", "tag", categorized, 10, 50, 40),
            ach("confirm_5", "防忘标兵", "累计确认 5 次「还在学」", "shield", totalConfirms, 5, 60, 50),
            ach("habit_10", "打卡达人", "每日必做累计打勾 10 次", "check", totalHabitChecks, 10, 60, 50),
            ach("gacha_5", "盲盒收藏家", "解锁 5 件不同书桌收藏", "gift", ownedCollectibleCount, 5, 80, 60),
            ach("night_owl", "深夜常客", "在凌晨 0 点到 5 点完成过学习", "moon", if (hasNightOwl) 1 else 0, 1, 45, 35),
            ach("early_bird", "清晨先声", "在早 5 点到 8 点开始学习", "sun", if (hasEarlyBird) 1 else 0, 1, 45, 35),
        )
    }
}
