package com.dsh.studyclock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.Segment
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 分段编辑面板：
 *  - 起止时间调整（支持快捷回退 -15分 / -30分 / -1小时 / +15分 / 设为现在，以及精确时分选择器）；
 *  - 两级备注：大类（短标签，画在周历色块上）+ 小类/备注（自由文本）；
 *  - 保存后自动同步修正奖励账本（改短缩回、待核对直接结算）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SegmentEditSheet(
    segment: Segment,
    now: Long,
    dayMath: DayMath,
    knownCategories: List<String>,
    hasOverlap: (startMs: Long, endMs: Long) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (category: String, note: String, startMs: Long, endMs: Long?, timeChanged: Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember(segment.id) { mutableStateOf(segment.category) }
    var note by remember(segment.id) { mutableStateOf(segment.note) }
    var startMs by remember(segment.id) { mutableLongStateOf(segment.startMs) }
    var endMs by remember(segment.id) { mutableLongStateOf(segment.endMs ?: now) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    val effectiveEnd = if (segment.isRunning) now else endMs
    val crosses = dayMath.studyDate(startMs) != dayMath.studyDate(effectiveEnd)
    val timeError = ReminderMath.validateSegmentTimes(
        startMs = startMs,
        endMs = if (segment.isRunning) null else endMs,
        nowMs = now,
        isRunning = segment.isRunning,
    )
    val overlaps = timeError == null && hasOverlap(startMs, effectiveEnd)
    val timeChanged = startMs != segment.startMs || (!segment.isRunning && endMs != segment.endMs)
    val scheme = MaterialTheme.colorScheme

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("这一段", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${Fmt.range(startMs, effectiveEnd, crosses)}  |  ${Fmt.dur((effectiveEnd - startMs).coerceAtLeast(0L))}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                color = scheme.onSurfaceVariant,
            )
            if (segment.isRunning) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "还在计时中，可调整开始时间；暂停后才会定长",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.primary,
                )
            } else if (segment.pendingReview) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "这段正等待核对，保存时间后将自动确认并计入图鉴",
                    style = MaterialTheme.typography.labelSmall,
                    color = CodexColors.trimGold(),
                )
            }

            Spacer(Modifier.height(14.dp))

            // ---- 起止时间调整 ----
            Surface(
                color = CodexColors.cardSurface(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("起止时间", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("开始", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                Text(
                                    "${Fmt.date(startMs)} ${Fmt.clock(startMs)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                    maxLines = 1,
                                )
                            }
                        }
                        if (!segment.isRunning) {
                            OutlinedButton(
                                onClick = { pickingEnd = true },
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("结束", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    Text(
                                        "${Fmt.date(endMs)} ${Fmt.clock(endMs)}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    if (!segment.isRunning) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            listOf(-60 to "-1 小时", -30 to "-30 分", -15 to "-15 分", 15 to "+15 分").forEach { (deltaMin, label) ->
                                AssistChip(
                                    onClick = {
                                        val next = (endMs + deltaMin * 60_000L).coerceAtMost(now)
                                        endMs = next
                                    },
                                    label = { Text(label, maxLines = 1) },
                                )
                            }
                            AssistChip(
                                onClick = { endMs = now },
                                label = { Text("设为现在", maxLines = 1) },
                            )
                        }
                    }
                    if (timeError != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(timeError, style = MaterialTheme.typography.labelSmall, color = scheme.error)
                    } else if (overlaps) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "提醒：这段时间与其他记录存在重叠（仍可保存）",
                            style = MaterialTheme.typography.labelSmall,
                            color = CodexColors.trimGold(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---- 大类 ----
            Text("大类", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                "短标签，会画在周历色块上；点下面的旧分类直接复用，或者输入新分类。",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            if (knownCategories.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    knownCategories.forEach { item ->
                        val selected = category.trim() == item
                        FilterChip(
                            selected = selected,
                            onClick = { category = if (selected) "" else item },
                            label = { Text(item, maxLines = 1) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { category = it.take(6) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("大类（最多 6 字，可留空）") },
                placeholder = { Text("例如：电路 / 数学 / 英语") },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    imeAction = ImeAction.Next,
                ),
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(Modifier.height(16.dp))

            // ---- 小类 / 备注 ----
            Text("小类 / 备注", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                "自由填写：这一段具体做了什么。",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                label = { Text("备注") },
                placeholder = { Text("例如：第三章习题 12 道，错了 3 题") },
                shape = MaterialTheme.shapes.medium,
            )

            Spacer(Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { confirmingDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("删除这一段")
                }
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = timeError == null,
                    onClick = {
                        onSave(
                            category.trim(),
                            note.trim(),
                            startMs,
                            if (segment.isRunning) null else endMs,
                            timeChanged,
                        )
                    }
                ) {
                    Text("保存")
                }
            }
        }
    }

    if (pickingStart) {
        DateTimePickerDialog(
            title = "修改开始时间",
            initialMs = startMs,
            onConfirm = { startMs = it; pickingStart = false },
            onDismiss = { pickingStart = false },
        )
    }

    if (pickingEnd) {
        DateTimePickerDialog(
            title = "修改结束时间",
            initialMs = endMs,
            onConfirm = { endMs = it; pickingEnd = false },
            onDismiss = { pickingEnd = false },
        )
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text("删除这一段？") },
            text = { Text("删除后无法恢复，相关图鉴进度也会同步回退。如果只是时间记多了，直接改时间保存就行。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmingDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = scheme.error),
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text("取消") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimePickerDialog(
    title: String,
    initialMs: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val initZdt = remember(initialMs) { Instant.ofEpochMilli(initialMs).atZone(zone) }
    var date by remember(initialMs) { mutableStateOf(initZdt.toLocalDate()) }
    val pickerState = rememberTimePickerState(
        initialHour = initZdt.hour,
        initialMinute = initZdt.minute,
        is24Hour = true,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(onClick = { date = date.minusDays(1) }) {
                        Text("前一天")
                    }
                    Text(
                        "${date.monthValue}月${date.dayOfMonth}日",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedButton(
                        enabled = date.isBefore(LocalDate.now(zone)),
                        onClick = { date = date.plusDays(1) },
                    ) {
                        Text("后一天")
                    }
                }
                Spacer(Modifier.height(12.dp))
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            Button(onClick = {
                val chosen = date.atTime(LocalTime.of(pickerState.hour, pickerState.minute))
                    .atZone(zone).toInstant().toEpochMilli()
                onConfirm(chosen)
            }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
