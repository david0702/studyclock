package com.dsh.studyclock.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dsh.studyclock.data.GachaResult
import com.dsh.studyclock.data.LootResult
import com.dsh.studyclock.data.Rarity
import com.dsh.studyclock.data.RewardCatalog
import com.dsh.studyclock.data.Segment
import com.dsh.studyclock.data.SettlementResult
import kotlinx.coroutines.delay

/** 超时未确认的「核对时长」弹窗：防止忘记暂停造成假记录和假金币。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewSegmentDialog(
    segment: Segment,
    now: Long,
    onTrimTo: (Long) -> Unit,
    onKeepAll: () -> Unit,
    onEditManual: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val end = segment.endAt(now)
    val totalMs = segment.durationAt(now)
    val hasConfirm = segment.lastConfirmedMs > segment.startMs + 60_000L &&
        segment.lastConfirmedMs < end - 60_000L

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = scheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.padding(22.dp)) {
                Text(
                    "核对这段时长",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "这段记录长时间没有确认「还在学」，可能忘记暂停了。确认后才会发放 XP 与学习币。",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = scheme.errorContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            "${Fmt.clock(segment.startMs)} - ${Fmt.clock(end)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            color = scheme.onErrorContainer,
                        )
                        Text(
                            "总计 ${Fmt.dur(totalMs)}" +
                                if (hasConfirm) "  |  上次确认 ${Fmt.clock(segment.lastConfirmedMs)}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onErrorContainer.copy(alpha = 0.85f),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "快捷修正结束时间",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hasConfirm) {
                        AssistChip(
                            onClick = { onTrimTo(segment.lastConfirmedMs) },
                            label = { Text("退到 ${Fmt.clock(segment.lastConfirmedMs)}", maxLines = 1) },
                        )
                    }
                    listOf(30 to "30 分钟", 60 to "1 小时", 120 to "2 小时").forEach { (min, label) ->
                        val target = segment.startMs + min * 60_000L
                        if (target < end - 60_000L) {
                            AssistChip(
                                onClick = { onTrimTo(target) },
                                label = { Text("只留 $label", maxLines = 1) },
                            )
                        }
                    }
                    AssistChip(
                        onClick = onEditManual,
                        label = { Text("手动调时间", maxLines = 1) },
                    )
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onKeepAll, modifier = Modifier.fillMaxWidth()) {
                    Text("我确实学了 ${Fmt.dur(totalMs)}，直接确认")
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                    ) {
                        Text("误开了，删除")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("稍后处理")
                    }
                }
            }
        }
    }
}

/** 暂停并结算完成时的即时反馈卡片（含暴击高亮与升级动效）。 */
@Composable
fun SettlementDialog(
    result: SettlementResult,
    onGoRewards: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var started by remember(result.segmentId) { mutableStateOf(false) }
    val animCoins by animateIntAsState(
        targetValue = if (started) result.totalCoins else 0,
        animationSpec = tween(durationMillis = 620),
        label = "coins",
    )
    val animXp by animateIntAsState(
        targetValue = if (started) result.totalXp else 0,
        animationSpec = tween(durationMillis = 620),
        label = "xp",
    )
    LaunchedEffect(result.segmentId) {
        started = true
        if (result.critMultiplier > 1.0 || result.leveledUp) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val isCrit = result.critMultiplier > 1.0
    val pendingHints = result.readyChests + result.readyQuests + result.readyAchievements

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = scheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (isCrit) {
                    Surface(
                        color = RewardColors.goldContainer(),
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BoltGlyph(size = 14.dp, tint = RewardColors.gold())
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (result.critMultiplier >= 2.0) "灵感大爆发 2×" else "专注暴击 1.5×",
                                style = MaterialTheme.typography.labelMedium,
                                color = RewardColors.gold(),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = if (result.leveledUp) "升级到 Lv.${result.newLevel}" else "本段完成",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (result.leveledUp) "解锁新头衔：${result.newLevelTitle}"
                    else "有效专注 ${Fmt.dur(result.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = RewardColors.goldContainer(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CoinGlyph(size = 20.dp)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "+$animCoins",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = RewardColors.gold(),
                            )
                        }
                    }
                    Surface(
                        color = scheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                "+$animXp XP",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = RewardColors.cardSurface(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        result.lines.forEachIndexed { idx, line ->
                            if (idx > 0) Spacer(Modifier.height(5.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    line.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (line.highlight) scheme.primary else scheme.onSurfaceVariant,
                                    fontWeight = if (line.highlight) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "+${line.coins} 币",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    color = if (line.highlight) RewardColors.gold() else scheme.onSurface,
                                )
                            }
                        }
                    }
                }
                if (pendingHints > 0) {
                    Spacer(Modifier.height(12.dp))
                    val parts = buildList {
                        if (result.readyChests > 0) add("${result.readyChests} 个宝箱")
                        if (result.readyQuests > 0) add("${result.readyQuests} 个任务")
                        if (result.readyAchievements > 0) add("${result.readyAchievements} 个成就")
                    }.joinToString("、")
                    Text(
                        "有新的奖励可领：$parts",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.height(16.dp))
                if (pendingHints > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("收下")
                        }
                        Button(onClick = onGoRewards, modifier = Modifier.weight(1f)) {
                            Text("去领奖")
                        }
                    }
                } else {
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("继续加油")
                    }
                }
            }
        }
    }
}

/** 拆宝箱 / 领任务 / 领成就 的统一收获弹窗。 */
@Composable
fun LootDialog(loot: LootResult, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(loot.title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoinGlyph(size = 18.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("学习币 +${loot.coins}", style = MaterialTheme.typography.bodyMedium)
                }
                if (loot.xp > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SemanticBadgeGlyph("sparkle", size = 18.dp, tint = scheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("经验值 +${loot.xp} XP", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (loot.tickets > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TicketGlyph(size = 18.dp, tint = RewardColors.rarityAccent(Rarity.SR))
                        Spacer(Modifier.width(8.dp))
                        Text("扭蛋券 +${loot.tickets}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (loot.doubleCards > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BoltGlyph(size = 18.dp, tint = RewardColors.gold())
                        Spacer(Modifier.width(8.dp))
                        Text("双倍结算卡 +${loot.doubleCards}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (loot.freezeCards > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ShieldGlyph(size = 18.dp, tint = RewardColors.rarityAccent(Rarity.R))
                        Spacer(Modifier.width(8.dp))
                        Text("连胜冻结卡 +${loot.freezeCards}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("开心收下") }
        },
    )
}

/** 书桌盲盒揭晓动画弹窗（摇盒 0.55 秒后弹性揭晓）。 */
@Composable
fun GachaRevealDialog(
    result: GachaResult,
    canPullAgain: Boolean,
    nextPullLabel: String,
    onEquip: (String) -> Unit,
    onPullAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var revealed by remember(result) { mutableStateOf(false) }
    val shake = remember(result) { Animatable(0f) }

    LaunchedEffect(result) {
        revealed = false
        for (target in listOf(-12f, 12f, -9f, 9f, -5f, 5f, 0f)) {
            shake.animateTo(target, tween(70))
        }
        revealed = true
        if (result.def.rarity == Rarity.SR || result.def.rarity == Rarity.SSR) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.72f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "revealScale",
    )
    val accent = RewardColors.rarityAccent(result.def.rarity)
    val bg = RewardColors.raritySurface(result.def.rarity)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (revealed) scheme.surface else scheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!revealed) {
                    Text(
                        "拆盒中…",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier
                            .size(116.dp)
                            .graphicsLayer { rotationZ = shake.value },
                        contentAlignment = Alignment.Center,
                    ) {
                        GiftBoxGlyph(size = 96.dp, boxColor = scheme.primary, ribbonColor = RewardColors.gold())
                    }
                    Spacer(Modifier.height(18.dp))
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(color = bg, shape = RoundedCornerShape(50)) {
                            Text(
                                "${result.def.rarity.name} · ${result.def.rarity.label}".replace(" · ", " "),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                            )
                        }
                        if (result.isNew) {
                            Surface(color = scheme.primary, shape = RoundedCornerShape(50)) {
                                Text(
                                    "NEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CollectibleArt(result.def.id, result.def.rarity, size = 78.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        result.def.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "★".repeat(result.newCount.coerceIn(1, 5)) +
                            "☆".repeat((5 - result.newCount.coerceIn(1, 5)).coerceAtLeast(0)),
                        color = accent,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        result.def.flavor,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (result.refundCoins > 0) {
                        Spacer(Modifier.height(10.dp))
                        Surface(color = RewardColors.goldContainer(), shape = RoundedCornerShape(50)) {
                            Row(
                                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CoinGlyph(size = 14.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "重复收藏返还 +${result.refundCoins} 币",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RewardColors.gold(),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "距 SR 保底 ${RewardCatalog.SR_PITY_LIMIT - result.pitySr} 抽  |  距 SSR 保底 ${RewardCatalog.SSR_PITY_LIMIT - result.pitySsr} 抽",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.78f),
                    )
                    Spacer(Modifier.height(16.dp))
                    AnimatedVisibility(visible = revealed, enter = fadeIn() + scaleIn()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onEquip(result.def.id); onDismiss() },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("设为伴侣", maxLines = 1)
                                }
                                Button(
                                    onClick = onPullAgain,
                                    enabled = canPullAgain,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(nextPullLabel, maxLines = 1)
                                }
                            }
                            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                                Text("收下")
                            }
                        }
                    }
                }
            }
        }
    }
}
