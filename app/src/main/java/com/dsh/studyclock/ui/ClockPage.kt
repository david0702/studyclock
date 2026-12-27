package com.dsh.studyclock.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.studyclock.data.Segment

@Composable
fun ClockPage(
    state: AppState,
    onOpenSettings: () -> Unit,
    onOpenRewards: () -> Unit,
    onEditSegment: (Long) -> Unit,
) {
    val running = state.running
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val snap = state.rewardSnapshot

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "学习正计时",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (snap != null) {
                Surface(
                    onClick = onOpenRewards,
                    shape = RoundedCornerShape(50),
                    color = RewardColors.cardSurface(),
                    modifier = Modifier.semantics {
                        contentDescription = "Lv.${snap.level.level}，学习币 ${snap.coinBalance}，点击打开奖励页"
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        snap.equippedDef?.let { def ->
                            CollectibleArt(def.id, def.rarity, size = 18.dp)
                            Spacer(Modifier.width(5.dp))
                        }
                        Text(
                            "Lv.${snap.level.level}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(6.dp))
                        CoinGlyph(size = 14.dp)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "${snap.coinBalance}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                        if (snap.unclaimedCount > 0) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(scheme.error)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(2.dp))
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "设置", tint = scheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = Fmt.hms(state.currentSessionMs),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 54.sp,
                letterSpacing = 0.sp,
            ),
            color = if (running != null) scheme.primary else scheme.onSurface.copy(alpha = 0.35f),
        )

        Spacer(Modifier.height(6.dp))

        if (running != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (state.isUnconfirmedOverdue) scheme.error else scheme.primary)
                )
                Spacer(Modifier.width(8.dp))
                val checkText = when {
                    state.checkInIntervalMin <= 0 -> "正在计时 (${Fmt.clock(running.startMs)} 开始)"
                    running.confirmCount > 0 -> "已确认 ${running.confirmCount} 次 | 下次提醒 ${state.nextCheckInMs?.let { Fmt.clock(it) } ?: "—"}"
                    else -> "正在计时 (${Fmt.clock(running.startMs)} 开始) | 提醒 ${state.nextCheckInMs?.let { Fmt.clock(it) } ?: "—"}"
                }
                Text(
                    text = checkText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isUnconfirmedOverdue) scheme.error else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.unconfirmedMs >= 15 * 60_000L && !state.isUnconfirmedOverdue) {
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = {
                        state.confirmStudying()
                        Toast.makeText(context, "已确认还在学（本段结算 +3 币小费）", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("我还在学（延后提醒）", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        TodaySummary(state)

        Spacer(Modifier.height(14.dp))

        if (state.isUnconfirmedOverdue) {
            UnconfirmedWarning(
                unconfirmedMs = state.unconfirmedMs,
                onConfirm = {
                    state.confirmStudying()
                    Toast.makeText(context, "已确认还在学，重新计算防忘计时", Toast.LENGTH_SHORT).show()
                },
                onPauseAndReview = { state.pause() },
            )
            Spacer(Modifier.height(12.dp))
        } else if (state.pendingReviews.isNotEmpty()) {
            PendingReviewBanner(
                count = state.pendingReviews.size,
                onClick = { state.reviewingSegment = state.pendingReviews.first() },
            )
            Spacer(Modifier.height(12.dp))
        }

        if (snap?.doubleArmed == true) {
            Surface(
                color = RewardColors.goldContainer(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoltGlyph(size = 16.dp, tint = RewardColors.gold())
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "双倍结算卡已就绪：本段满 10 分钟翻倍",
                        style = MaterialTheme.typography.labelMedium,
                        color = RewardColors.gold(),
                        maxLines = 1,
                    )
                }
            }
        }

        Button(
            onClick = {
                if (running != null) {
                    when (state.pause()) {
                        PauseOutcome.DISCARDED -> Toast.makeText(
                            context, "太短了，这一段没记（不足 1 秒）", Toast.LENGTH_SHORT
                        ).show()
                        PauseOutcome.SHORT_SAVED -> Toast.makeText(
                            context, "已记一段（不足 1 分钟，不计奖励）", Toast.LENGTH_SHORT
                        ).show()
                        else -> Unit
                    }
                } else {
                    state.start()
                }
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running != null) scheme.inverseSurface else scheme.primary,
                contentColor = if (running != null) scheme.inverseOnSurface else scheme.onPrimary,
            ),
        ) {
            PlayPauseGlyph(
                running = running != null,
                color = if (running != null) scheme.inverseOnSurface else scheme.onPrimary
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (running != null) "暂停并记一段" else "开始计时",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "今天的分段",
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${state.todaySegments.size} 段",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }

        Spacer(Modifier.height(6.dp))

        if (state.todaySegments.isEmpty()) {
            EmptyToday()
        } else {
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(state.todaySegments, key = { it.id }) { seg ->
                    SegmentRow(
                        seg = seg,
                        now = state.now,
                        dayMath = state.dayMath,
                        onClick = {
                            if (seg.pendingReview) state.reviewingSegment = seg
                            else onEditSegment(seg.id)
                        },
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
}

@Composable
private fun TodaySummary(state: AppState) {
    val scheme = MaterialTheme.colorScheme
    val streak = state.rewardSnapshot?.streak
    Surface(
        color = RewardColors.cardSurface(),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "今天累计",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    Fmt.dur(state.todayTotalMs),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
            }
            if (streak != null && streak.current > 0) {
                Surface(
                    color = if (streak.todayLit) RewardColors.flameContainer() else scheme.surfaceVariant,
                    shape = RoundedCornerShape(50),
                ) {
                    Row(
                        Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FlameGlyph(size = 14.dp, lit = streak.todayLit)
                        Spacer(Modifier.width(3.dp))
                        Text(
                            "${streak.current} 天",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (streak.todayLit) RewardColors.flame() else scheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "本段",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (state.running != null) Fmt.dur(state.currentSessionMs) else "—",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun UnconfirmedWarning(
    unconfirmedMs: Long,
    onConfirm: () -> Unit,
    onPauseAndReview: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.errorContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = "已超过 ${Fmt.dur(unconfirmedMs)} 未确认，忘记暂停了吗？",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onErrorContainer,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onConfirm) {
                    Text("还在学", color = scheme.onErrorContainer)
                }
                TextButton(onClick = onPauseAndReview) {
                    Text("暂停并核对", fontWeight = FontWeight.SemiBold, color = scheme.error)
                }
            }
        }
    }
}

@Composable
private fun PendingReviewBanner(count: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = RewardColors.goldContainer(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShieldGlyph(size = 18.dp, tint = RewardColors.gold())
            Spacer(Modifier.width(8.dp))
            Text(
                "有 $count 段记录待核对时长，点此确认后发放奖励",
                style = MaterialTheme.typography.bodySmall,
                color = RewardColors.gold(),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EmptyToday() {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "还没有记录",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "点「开始计时」，每次暂停自动记一段并结算学习币",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        }
    }
}

@Composable
private fun SegmentRow(
    seg: Segment,
    now: Long,
    dayMath: com.dsh.studyclock.data.DayMath,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val end = seg.endAt(now)
    val startsBefore = seg.startMs < dayMath.dayStart(now)
    val endsAfter = end > dayMath.dayEnd(now)
    val crosses = startsBefore || endsAfter
    val color = segmentColor(((seg.id - 1).mod(8)).toInt())
    val todayPart = if (crosses) {
        val s = maxOf(seg.startMs, dayMath.dayStart(now))
        val e = minOf(end, dayMath.dayEnd(now))
        (e - s).coerceAtLeast(0L)
    } else 0L

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 3.dp)
                .width(4.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (seg.pendingReview) RewardColors.gold() else color)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Fmt.range(seg.startMs, end, crosses),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = scheme.onSurface,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = Fmt.dur(seg.durationAt(now)),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                if (crosses && todayPart > 0 && todayPart < seg.durationAt(now)) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "今日计 ${Fmt.dur(todayPart)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary.copy(alpha = 0.85f),
                    )
                }
                if (seg.category.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = scheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = seg.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSecondaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                        )
                    }
                }
                if (seg.isRunning) {
                    Spacer(Modifier.width(8.dp))
                    RunningChip()
                } else if (seg.pendingReview) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = RewardColors.goldContainer(),
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "待核对",
                            style = MaterialTheme.typography.labelSmall,
                            color = RewardColors.gold(),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = when {
                    seg.pendingReview -> "点击核对起止时间，确认后发放 XP 与学习币"
                    seg.note.isBlank() -> "点一下写备注或调整时间"
                    else -> seg.note
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (seg.pendingReview) RewardColors.gold()
                else if (seg.note.isBlank()) scheme.onSurfaceVariant.copy(alpha = 0.6f)
                else scheme.onSurface.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RunningChip() {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.primaryContainer,
        shape = RoundedCornerShape(50),
    ) {
        Text(
            text = "进行中",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onPrimaryContainer,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun PlayPauseGlyph(running: Boolean, color: Color) {
    Canvas(Modifier.size(18.dp)) {
        drawPlayPause(running, color)
    }
}

private fun DrawScope.drawPlayPause(running: Boolean, color: Color) {
    if (running) {
        val barW = size.width * 0.26f
        val r = CornerRadius(size.width * 0.06f, size.width * 0.06f)
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.14f, size.height * 0.08f),
            size = Size(barW, size.height * 0.84f),
            cornerRadius = r,
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.60f, size.height * 0.08f),
            size = Size(barW, size.height * 0.84f),
            cornerRadius = r,
        )
    } else {
        val path = Path().apply {
            moveTo(size.width * 0.20f, size.height * 0.06f)
            lineTo(size.width * 0.94f, size.height * 0.5f)
            lineTo(size.width * 0.20f, size.height * 0.94f)
            close()
        }
        drawPath(path, color)
    }
}
