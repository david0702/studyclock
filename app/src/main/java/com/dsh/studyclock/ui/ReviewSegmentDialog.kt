package com.dsh.studyclock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.dsh.studyclock.data.Segment

/** 超时未确认的「核对时长」弹窗：确认真实时长后再计入图鉴。 */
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
                    "这段记录长时间没有确认「还在学」，可能忘记暂停了。确认后再计入统计与图鉴。",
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
