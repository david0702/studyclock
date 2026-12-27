package com.dsh.studyclock.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 稀有度层级（借鉴头部二游/卡牌册视觉分层）。 */
enum class CodexTier(val code: String, val label: String) {
    R("R", "常品"),
    SR("SR", "稀品"),
    SSR("SSR", "珍品"),
    EX("EX", "孤品"),
}

/** 四个图鉴套组（4 组 × 6 张 = 24 张）。 */
enum class CodexSet(val code: String, val title: String) {
    TIME("I", "时光"),
    FOCUS("II", "专注"),
    RHYTHM("III", "节律"),
    ARCHIVE("IV", "碑记"),
}

/** 四段式状态：空槽 -> 剪影初遇 -> 全彩收录 -> 镀层（Trimmed 闪卡）。 */
enum class CodexStage(val rank: Int, val label: String) {
    LOCKED(0, "未发现"),
    SEEN(1, "初遇"),
    COLLECTED(2, "已收录"),
    TRIMMED(3, "镀层"),
}

data class CodexDef(
    val id: String,
    val number: String,
    val name: String,
    val set: CodexSet,
    val tier: CodexTier,
    val hidden: Boolean,
    val seenTarget: Int,
    val collectTarget: Int,
    val trimTarget: Int,
    val unit: String,
    val clue: String,
    val seenNote: String,
    val fullNote: String,
    val trimNote: String,
)

/** 从数据库读出的登记状态。 */
data class CodexRecord(
    val ackStage: Int = 0,
    val firstSeenAt: Long = 0L,
    val firstCollectedAt: Long = 0L,
    val firstTrimmedAt: Long = 0L,
    val pinned: Boolean = false,
)

/** 单个条目的实时推导结果 + 登记状态。 */
data class CodexEntryState(
    val def: CodexDef,
    val current: Int,
    val liveStage: CodexStage,
    val record: CodexRecord,
    val recordDateMs: Long,
    val bestMetric: String,
) {
    /** 玩家已亲手登记到的展示阶段（永远不超过真实 liveStage，删记录会诚实回退）。 */
    val displayStage: CodexStage
        get() = CodexStage.entries.firstOrNull { it.rank == minOf(record.ackStage, liveStage.rank) }
            ?: CodexStage.LOCKED

    /** 是否有新的阶段突破等待玩家亲手点开登记（触发微弱呼吸光与底栏小圆点）。 */
    val hasPendingReveal: Boolean get() = liveStage.rank > record.ackStage

    val isTrimmed: Boolean get() = displayStage == CodexStage.TRIMMED
    val isCollected: Boolean get() = displayStage.rank >= CodexStage.COLLECTED.rank
    val isSeen: Boolean get() = displayStage.rank >= CodexStage.SEEN.rank

    val nextTarget: Int
        get() = when (displayStage) {
            CodexStage.LOCKED -> def.seenTarget
            CodexStage.SEEN -> def.collectTarget
            CodexStage.COLLECTED -> def.trimTarget
            CodexStage.TRIMMED -> def.trimTarget
        }

    val progressFraction: Float
        get() = if (nextTarget <= 0) 1f else (current.toFloat() / nextTarget).coerceIn(0f, 1f)
}

data class CodexSetSummary(
    val set: CodexSet,
    val entries: List<CodexEntryState>,
) {
    val collectedCount: Int get() = entries.count { it.isCollected }
    val trimmedCount: Int get() = entries.count { it.isTrimmed }
    val allCollected: Boolean get() = collectedCount == entries.size
    val allTrimmed: Boolean get() = trimmedCount == entries.size
}

data class CodexSnapshot(
    val entries: List<CodexEntryState>,
    val sets: List<CodexSetSummary>,
    val totalCollected: Int,
    val totalTrimmed: Int,
    val totalSeenOnly: Int,
    val pendingCount: Int,
    val pinnedEntry: CodexEntryState?,
) {
    val totalCount: Int get() = entries.size
    val totalFraction: Float
        get() = if (totalCount <= 0) 0f else (totalCollected.toFloat() / totalCount).coerceIn(0f, 1f)
}

object CodexCatalog {

    val ENTRIES: List<CodexDef> = listOf(
        // I. 时光 (TIME)
        CodexDef(
            id = "dawn", number = "01", name = "破晓", set = CodexSet.TIME, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 7, unit = "次",
            clue = "在清晨 5:00 至 8:00 之间开始学习",
            seenNote = "天色还没完全亮，桌上的第一束光先落在了你这边。",
            fullNote = "清晨的专注不需要对抗喧嚣，只是安静地比世界早走半步。",
            trimNote = "七次破晓之后，早起不再需要闹钟劝说。",
        ),
        CodexDef(
            id = "noon", number = "02", name = "正午", set = CodexSet.TIME, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 8, unit = "次",
            clue = "在 11:30 至 14:00 之间完成一段学习",
            seenNote = "最容易犯困和涣散的时段，你仍留出了一块安静的空档。",
            fullNote = "不必追求整天的激情，把午间这段留住，节奏就稳住了。",
            trimNote = "白昼最亮的一刻，你的注意力依然锋利。",
        ),
        CodexDef(
            id = "dusk", number = "03", name = "日暮", set = CodexSet.TIME, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 8, unit = "次",
            clue = "在 17:00 至 19:30 之间完成一段学习",
            seenNote = "光影斜下来的时候，书桌进入最柔和的一段色温。",
            fullNote = "别人准备收工的黄昏，你往往刚好找回手感。",
            trimNote = "八度落日余晖，替你封存了一整个学期的尾巴。",
        ),
        CodexDef(
            id = "late_night", number = "04", name = "长夜", set = CodexSet.TIME, tier = CodexTier.SR,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 7, unit = "次",
            clue = "在 23:00 至 02:00 之间仍在专注",
            seenNote = "城市安静下来后，思考变得格外清晰。",
            fullNote = "偶尔借一段夜色可以走得很远，记得别透支明天。",
            trimNote = "星光与冷光交替，镀层留给清醒的夜。",
        ),
        CodexDef(
            id = "before_dawn", number = "05", name = "凌晨", set = CodexSet.TIME, tier = CodexTier.SSR,
            hidden = false, seenTarget = 1, collectTarget = 2, trimTarget = 5, unit = "次",
            clue = "在 02:00 至 05:00 之间完成一段学习",
            seenNote = "这是一个几乎无人打扰的深蓝色切面。",
            fullNote = "真正罕见的时刻，不鼓励常驻，却值得被诚实记下。",
            trimNote = "你见过最深的蓝。请收好这枚印记，也早点去睡。",
        ),
        CodexDef(
            id = "cross_midnight", number = "06", name = "跨日", set = CodexSet.TIME, tier = CodexTier.EX,
            hidden = true, seenTarget = 1, collectTarget = 2, trimTarget = 4, unit = "次",
            clue = "—",
            seenNote = "一段专注没有在零点停下，悄悄穿过了两天的界线。",
            fullNote = "时间在表盘上换了日期，但你手上的思路没有断。",
            trimNote = "四次跨过零点，你把时间缝成了连续。",
        ),

        // II. 专注 (FOCUS)
        CodexDef(
            id = "ignite", number = "07", name = "起势", set = CodexSet.FOCUS, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 10, unit = "次",
            clue = "单段有效学习达到 15 分钟",
            seenNote = "万事开头难，跨过十五分钟，阻力就已经消去一半。",
            fullNote = "不靠意志力硬扛，只要让自己先坐进前十五分钟。",
            trimNote = "十次利落起步，是你最可靠的触发器。",
        ),
        CodexDef(
            id = "focus", number = "08", name = "凝神", set = CodexSet.FOCUS, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 10, unit = "次",
            clue = "单段有效学习达到 25 分钟",
            seenNote = "一段标准番茄钟的长度，刚好够推进一个小切口。",
            fullNote = "没有倒计时的催促，你也能凭自觉稳稳守住二十五分钟。",
            trimNote = "十段整整齐齐的专注，已经构成稳定的骨架。",
        ),
        CodexDef(
            id = "immersion", number = "09", name = "沉潜", set = CodexSet.FOCUS, tier = CodexTier.SR,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 8, unit = "次",
            clue = "单段有效学习达到 45 分钟",
            seenNote = "四十五分钟足够让杂念沉底，真正看清问题的结构。",
            fullNote = "深度思考不发生于碎片，只回报留下来的人。",
            trimNote = "八次深潜，你的专注已经有了自己的重力。",
        ),
        CodexDef(
            id = "deep_flow", number = "10", name = "忘我", set = CodexSet.FOCUS, tier = CodexTier.SSR,
            hidden = false, seenTarget = 1, collectTarget = 2, trimTarget = 5, unit = "次",
            clue = "单段有效学习达到 90 分钟",
            seenNote = "抬头看钟时发现时间一下子跳走了一个半小时。",
            fullNote = "一次完整心流，比五段断续熬时间珍贵得多。",
            trimNote = "五次忘我，已足够把一块硬骨头从头啃穿。",
        ),
        CodexDef(
            id = "tide", number = "11", name = "叠潮", set = CodexSet.FOCUS, tier = CodexTier.SR,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 7, unit = "天",
            clue = "单日完成至少 3 段有效学习",
            seenNote = "像潮水一样，一次退去休息，下一次又稳稳回来。",
            fullNote = "学会暂停再重新开始，比一口气透支更有生命力。",
            trimNote = "连续的起伏织成了稳健的一天，七次如此。",
        ),
        CodexDef(
            id = "polar_day", number = "12", name = "极昼", set = CodexSet.FOCUS, tier = CodexTier.EX,
            hidden = true, seenTarget = 1, collectTarget = 2, trimTarget = 5, unit = "天",
            clue = "—",
            seenNote = "这一天有效累计超过了四小时，亮得像没有日落。",
            fullNote = "四小时的真实密度，足以把一门难课往前推进一大截。",
            trimNote = "五个四小时之日，属于真正坐得住的人。",
        ),

        // III. 节律 (RHYTHM)
        CodexDef(
            id = "tagged", number = "13", name = "归类", set = CodexSet.RHYTHM, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 5, trimTarget = 15, unit = "段",
            clue = "给学习分段填写大类标签",
            seenNote = "当你给一段时间起名字时，它就从流逝变成了档案。",
            fullNote = "周历里整齐的色块，会让你一眼看清力气花在了哪里。",
            trimNote = "十五条归档，回头看每段都有迹可循。",
        ),
        CodexDef(
            id = "spectrum", number = "14", name = "谱系", set = CodexSet.RHYTHM, tier = CodexTier.SR,
            hidden = false, seenTarget = 2, collectTarget = 3, trimTarget = 5, unit = "类",
            clue = "累计使用 3 种不同的大类标签",
            seenNote = "你的时间表上开始出现了不止一种颜色。",
            fullNote = "多线并进但不混乱，每种学科都拥有自己的色相。",
            trimNote = "五色齐聚，周历已像一张精细频谱。",
        ),
        CodexDef(
            id = "vigil", number = "15", name = "守望", set = CodexSet.RHYTHM, tier = CodexTier.R,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 10, unit = "次",
            clue = "在提醒中主动确认「还在学」",
            seenNote = "回应了一次确认，证明表盘还在忠实地记录真实的你。",
            fullNote = "防忘关提醒不是打扰，而是帮你在忙碌中留一份清醒。",
            trimNote = "十次确认，没有一次让时间在走神中空转。",
        ),
        CodexDef(
            id = "candor", number = "16", name = "诚实", set = CodexSet.RHYTHM, tier = CodexTier.SR,
            hidden = false, seenTarget = 1, collectTarget = 2, trimTarget = 5, unit = "次",
            clue = "主动回退或修剪过一段多计的时间",
            seenNote = "删掉了不属于学习的那几分钟，比虚增一个数字难得多。",
            fullNote = "这里的每一格只认真实。你亲手剪掉了水分，也留下了尊重。",
            trimNote = "五次坦诚修正，让这份档案经得起任何回望。",
        ),
        CodexDef(
            id = "seal", number = "17", name = "落印", set = CodexSet.RHYTHM, tier = CodexTier.SR,
            hidden = false, seenTarget = 1, collectTarget = 3, trimTarget = 10, unit = "天",
            clue = "完成当日全部「每日必做」清单",
            seenNote = "所有固定项都勾完的那一刻，这一天多了一枚安静的句点。",
            fullNote = "重复的小事并不耀眼，却最能托住长周期的秩序。",
            trimNote = "十次全清落印，是极克制却极具分量的自律。",
        ),
        CodexDef(
            id = "unbroken", number = "18", name = "不断", set = CodexSet.RHYTHM, tier = CodexTier.SSR,
            hidden = false, seenTarget = 3, collectTarget = 7, trimTarget = 21, unit = "天",
            clue = "连续多日有效学习满 15 分钟",
            seenNote = "三天连成一条细线，惯性刚刚开始出现。",
            fullNote = "整整一周没有断档，哪怕忙的日子也留下了十五分钟。",
            trimNote = "二十一天成线。你不需要鸡血，你已经有了节奏。",
        ),

        // IV. 碑记 (ARCHIVE)
        CodexDef(
            id = "h10", number = "19", name = "十时", set = CodexSet.ARCHIVE, tier = CodexTier.R,
            hidden = false, seenTarget = 2, collectTarget = 10, trimTarget = 20, unit = "时",
            clue = "累计有效学习时长达到 10 小时",
            seenNote = "前两小时只是热身，进度条才刚刚启程。",
            fullNote = "十个小时足以把一个陌生章节从「看不懂」变成「能做题」。",
            trimNote = "迈过二十小时，这些时间已经沉淀为真切的底气。",
        ),
        CodexDef(
            id = "h30", number = "20", name = "三十时", set = CodexSet.ARCHIVE, tier = CodexTier.SR,
            hidden = false, seenTarget = 15, collectTarget = 30, trimTarget = 60, unit = "时",
            clue = "累计有效学习时长达到 30 小时",
            seenNote = "走到一半时回头看，那些零散的夜晚已经连成了厚度。",
            fullNote = "三十小时，相当于整整一周的全职专注。",
            trimNote = "六十小时镀层，这本档案开始沉甸甸地有分量了。",
        ),
        CodexDef(
            id = "h100", number = "21", name = "百时", set = CodexSet.ARCHIVE, tier = CodexTier.SSR,
            hidden = false, seenTarget = 50, collectTarget = 100, trimTarget = 150, unit = "时",
            clue = "累计有效学习时长达到 100 小时",
            seenNote = "五十小时之后，很少有什么困难能再轻易吓退你。",
            fullNote = "一百小时真实的静坐与推进，没有水分，全是你自己。",
            trimNote = "一百五十小时，这枚金属铭牌只为你刻下。",
        ),
        CodexDef(
            id = "both_ends", number = "22", name = "晨昏", set = CodexSet.ARCHIVE, tier = CodexTier.EX,
            hidden = true, seenTarget = 1, collectTarget = 2, trimTarget = 4, unit = "天",
            clue = "—",
            seenNote = "同一天里，你在早 9 点前和晚 9 点后各留下了一段光。",
            fullNote = "从清晨到夜晚的首尾呼应，把一整天夹进了你的书页里。",
            trimNote = "四度晨昏相接，时间两端都被你稳稳握在手里。",
        ),
        CodexDef(
            id = "weekend_glow", number = "23", name = "休止", set = CodexSet.ARCHIVE, tier = CodexTier.EX,
            hidden = true, seenTarget = 1, collectTarget = 3, trimTarget = 6, unit = "天",
            clue = "—",
            seenNote = "某个本可以虚度的周末，你安静地拿出了三个小时。",
            fullNote = "没有外部日程推动的休息日，仍愿意为自己留一段深度时间。",
            trimNote = "六个澄澈的周末，最安静却最锋利的领先。",
        ),
        CodexDef(
            id = "complete_index", number = "24", name = "全集", set = CodexSet.ARCHIVE, tier = CodexTier.EX,
            hidden = true, seenTarget = 12, collectTarget = 18, trimTarget = 23, unit = "张",
            clue = "—",
            seenNote = "图鉴过半，越来越多的空槽已经有了形状与颜色。",
            fullNote = "十八张档案就位，你几乎走遍了所有学习时态与节奏。",
            trimNote = "二十三格归位。这张孤品，是档案署名。",
        ),
    )

    private val map = ENTRIES.associateBy { it.id }

    fun byId(id: String): CodexDef? = map[id]
}

object CodexMath {

    fun stageFor(value: Int, def: CodexDef): CodexStage = when {
        value >= def.trimTarget -> CodexStage.TRIMMED
        value >= def.collectTarget -> CodexStage.COLLECTED
        value >= def.seenTarget -> CodexStage.SEEN
        else -> CodexStage.LOCKED
    }

    /** 确定性计算全部 24 张图鉴的实时状态与套组汇总。 */
    fun evaluateAll(
        allSegments: List<Segment>,
        activeHabitCount: Int,
        habitChecksByDay: Map<String, Set<Long>>,
        records: Map<String, CodexRecord>,
        dayMath: DayMath,
        zone: ZoneId = ZoneId.systemDefault(),
    ): CodexSnapshot {
        val valid = allSegments.filter { it.isValidCompleted() }
        val dayMsMap = HashMap<String, Long>()
        val dayCountMap = HashMap<String, Int>()
        val dayHasMorning = HashSet<String>()
        val dayHasNight = HashSet<String>()
        val categories = HashSet<String>()

        var dawn = 0; var dawnFirst = 0L
        var noon = 0; var noonFirst = 0L
        var dusk = 0; var duskFirst = 0L
        var lateNight = 0; var lateNightFirst = 0L
        var beforeDawn = 0; var beforeDawnFirst = 0L
        var crossMid = 0; var crossMidFirst = 0L

        var m15 = 0; var m15First = 0L
        var m25 = 0; var m25First = 0L
        var m45 = 0; var m45First = 0L
        var m90 = 0; var m90First = 0L
        var longestMs = 0L
        var totalMs = 0L
        var tagged = 0; var taggedFirst = 0L
        var trimmed = 0; var trimmedFirst = 0L
        var totalConfirms = 0; var confirmFirst = 0L

        valid.sortedBy { it.startMs }.forEach { seg ->
            val end = seg.endMs ?: return@forEach
            val dur = (end - seg.startMs).coerceAtLeast(0L)
            totalMs += dur
            if (dur > longestMs) longestMs = dur

            val sz = Instant.ofEpochMilli(seg.startMs).atZone(zone)
            val ez = Instant.ofEpochMilli(end).atZone(zone)
            val sMin = sz.hour * 60 + sz.minute
            val eMin = ez.hour * 60 + ez.minute
            val studyDay = dayMath.studyDate(seg.startMs).toString()

            dayMsMap[studyDay] = (dayMsMap[studyDay] ?: 0L) + dur
            dayCountMap[studyDay] = (dayCountMap[studyDay] ?: 0) + 1
            if (sz.hour < 9) dayHasMorning.add(studyDay)
            if (ez.hour >= 21 || (sz.toLocalDate() != ez.toLocalDate())) dayHasNight.add(studyDay)

            if (sMin in 300..479) { dawn++; if (dawnFirst == 0L) dawnFirst = seg.startMs }
            if (eMin in 690..840 || sMin in 690..839) { noon++; if (noonFirst == 0L) noonFirst = seg.startMs }
            if (eMin in 1020..1170 || sMin in 1020..1169) { dusk++; if (duskFirst == 0L) duskFirst = seg.startMs }
            if (sMin >= 1380 || sMin < 120 || eMin >= 1380 || eMin < 120) {
                lateNight++; if (lateNightFirst == 0L) lateNightFirst = seg.startMs
            }
            if (eMin in 120..299 || sMin in 120..299) {
                beforeDawn++; if (beforeDawnFirst == 0L) beforeDawnFirst = seg.startMs
            }
            if (sz.toLocalDate() != ez.toLocalDate()) {
                crossMid++; if (crossMidFirst == 0L) crossMidFirst = seg.startMs
            }

            if (dur >= 15 * 60_000L) { m15++; if (m15First == 0L) m15First = seg.startMs }
            if (dur >= 25 * 60_000L) { m25++; if (m25First == 0L) m25First = seg.startMs }
            if (dur >= 45 * 60_000L) { m45++; if (m45First == 0L) m45First = seg.startMs }
            if (dur >= 90 * 60_000L) { m90++; if (m90First == 0L) m90First = seg.startMs }

            val parsedTags = CategoryCodec.parse(seg.category)
            if (parsedTags.isNotEmpty()) {
                tagged++; if (taggedFirst == 0L) taggedFirst = seg.startMs
                categories.addAll(parsedTags)
            }
            if (seg.wasTrimmed) { trimmed++; if (trimmedFirst == 0L) trimmedFirst = seg.startMs }
            if (seg.confirmCount > 0) {
                totalConfirms += seg.confirmCount
                if (confirmFirst == 0L) confirmFirst = seg.startMs
            }
        }
        // 也算上当前进行中已经点过的确认
        allSegments.filter { it.isRunning && it.confirmCount > 0 }.forEach {
            totalConfirms += it.confirmCount
            if (confirmFirst == 0L) confirmFirst = it.effectiveConfirmedAt()
        }

        val days3Segs = dayCountMap.count { it.value >= 3 }
        val days4Hours = dayMsMap.count { it.value >= 4 * 60 * 60_000L }
        val maxDayHoursMs = dayMsMap.values.maxOrNull() ?: 0L
        val bothEndsDays = (dayHasMorning intersect dayHasNight).size
        val weekend3hDays = dayMsMap.count { (dayKey, ms) ->
            val d = runCatching { LocalDate.parse(dayKey) }.getOrNull()
            val isWeekend = d?.dayOfWeek == DayOfWeek.SATURDAY || d?.dayOfWeek == DayOfWeek.SUNDAY
            isWeekend && ms >= 3 * 60 * 60_000L
        }

        // 最长连续学习天数（每天 ≥ 15m）
        val activeDates = dayMsMap.filterValues { it >= 15 * 60_000L }.keys
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .sorted()
        var bestStreak = 0
        var run = 0
        var prev: LocalDate? = null
        activeDates.forEach { d ->
            if (prev != null && prev!!.plusDays(1) == d) run++ else run = 1
            if (run > bestStreak) bestStreak = run
            prev = d
        }

        // 每日必做全清天数
        val fullHabitDays = if (activeHabitCount > 0) {
            habitChecksByDay.count { (_, ids) -> ids.size >= activeHabitCount }
        } else 0

        val totalHours = (totalMs / 3_600_000L).toInt()
        val longestMin = (longestMs / 60_000L).toInt()
        val maxDayMin = (maxDayHoursMs / 60_000L).toInt()

        fun metric(id: String): Pair<Int, Pair<Long, String>> = when (id) {
            "dawn" -> dawn to (dawnFirst to "累计 $dawn 次")
            "noon" -> noon to (noonFirst to "累计 $noon 次")
            "dusk" -> dusk to (duskFirst to "累计 $dusk 次")
            "late_night" -> lateNight to (lateNightFirst to "累计 $lateNight 次")
            "before_dawn" -> beforeDawn to (beforeDawnFirst to "累计 $beforeDawn 次")
            "cross_midnight" -> crossMid to (crossMidFirst to "累计 $crossMid 次")
            "ignite" -> m15 to (m15First to "累计 $m15 次")
            "focus" -> m25 to (m25First to "累计 $m25 次")
            "immersion" -> m45 to (m45First to "累计 $m45 次")
            "deep_flow" -> m90 to (m90First to "最长 ${longestMin} 分")
            "tide" -> days3Segs to (0L to "达成 $days3Segs 天")
            "polar_day" -> days4Hours to (0L to "单日峰值 ${maxDayMin / 60}h${maxDayMin % 60}m")
            "tagged" -> tagged to (taggedFirst to "已标 $tagged 段")
            "spectrum" -> categories.size to (taggedFirst to "已建 ${categories.size} 类")
            "vigil" -> totalConfirms to (confirmFirst to "确认 $totalConfirms 次")
            "candor" -> trimmed to (trimmedFirst to "修正 $trimmed 次")
            "seal" -> fullHabitDays to (0L to "全清 $fullHabitDays 天")
            "unbroken" -> bestStreak to (0L to "最长连续 $bestStreak 天")
            "h10" -> totalHours to (0L to "总计 $totalHours 小时")
            "h30" -> totalHours to (0L to "总计 $totalHours 小时")
            "h100" -> totalHours to (0L to "总计 $totalHours 小时")
            "both_ends" -> bothEndsDays to (0L to "达成 $bothEndsDays 天")
            "weekend_glow" -> weekend3hDays to (0L to "达成 $weekend3hDays 天")
            else -> 0 to (0L to "")
        }

        val firstPass = CodexCatalog.ENTRIES.dropLast(1).map { def ->
            val (value, info) = metric(def.id)
            val live = stageFor(value, def)
            val rec = records[def.id] ?: CodexRecord()
            val dateMs = when {
                rec.firstCollectedAt > 0L -> rec.firstCollectedAt
                rec.firstSeenAt > 0L -> rec.firstSeenAt
                else -> info.first
            }
            CodexEntryState(
                def = def,
                current = value,
                liveStage = live,
                record = rec,
                recordDateMs = dateMs,
                bestMetric = info.second,
            )
        }

        // 第 24 张「全集」根据前 23 张的实时收录数动态计算
        val collectedOther = firstPass.count { it.liveStage.rank >= CodexStage.COLLECTED.rank }
        val lastDef = CodexCatalog.ENTRIES.last()
        val lastRec = records[lastDef.id] ?: CodexRecord()
        val lastEntry = CodexEntryState(
            def = lastDef,
            current = collectedOther,
            liveStage = stageFor(collectedOther, lastDef),
            record = lastRec,
            recordDateMs = if (lastRec.firstCollectedAt > 0L) lastRec.firstCollectedAt else lastRec.firstSeenAt,
            bestMetric = "已收录 $collectedOther / 23",
        )

        val allEntries = firstPass + lastEntry
        val sets = CodexSet.entries.map { s ->
            CodexSetSummary(s, allEntries.filter { it.def.set == s })
        }

        return CodexSnapshot(
            entries = allEntries,
            sets = sets,
            totalCollected = allEntries.count { it.isCollected },
            totalTrimmed = allEntries.count { it.isTrimmed },
            totalSeenOnly = allEntries.count { it.displayStage == CodexStage.SEEN },
            pendingCount = allEntries.count { it.hasPendingReveal },
            pinnedEntry = allEntries.firstOrNull { it.record.pinned && it.isSeen },
        )
    }
}
