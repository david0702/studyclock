package com.dsh.studyclock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dsh.studyclock.data.CategoryCodec
import com.dsh.studyclock.data.DayMath
import com.dsh.studyclock.data.ReminderMath
import com.dsh.studyclock.data.Segment
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 分段编辑面板：
 *  - 起止时间调整（快捷回退 + 前一天/后一天 + TimePicker）
 *  - 大类支持**多选**（点击已有标签开关，或通过输入框新增多个标签，保存时自动并入未点添加的文本）
 *  - 具体内容备注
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
    var selectedCategories by remember(segment.id) { mutableStateOf(CategoryCodec.parse(segment.category)) }
    var newTagInput by remember(segment.id) { mutableStateOf("") }
    var note by remember(segment.id) { mutableStateOf(segment.note) }
    var startMs by remember(segment.id) { mutableLongStateOf(segment.startMs) }
    var endMs by remember(segment.id) { mutableLongStateOf(segment.endMs ?: now) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    val allTagOptions = remember(selectedCategories, knownCategories) {
        (selectedCategories + knownCategories).distinct()
    }

    val commitPendingTag = {
        if (newTagInput.isNotBlank()) {
            selectedCategories = CategoryCodec.addFromInput(selectedCategories, newTagInput)
            newTagInput = ""
        }
    }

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
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column {
                Text("这一段", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${Fmt.range(startMs, effectiveEnd, crosses)}  |  ${Fmt.dur((effectiveEnd - startMs).coerceAtLeast(0L))}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    color = scheme.onSurfaceVariant,
                )
                if (segment.isRunning) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "还在计时中，可先修改开始时间",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                    )
                } else if (segment.pendingReview) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "正等待核对，保存后将确认并计入图鉴",
                        style = MaterialTheme.typography.labelSmall,
                        color = CodexColors.trimGold(),
                    )
                }
            }

            // ---- 起止时间卡片 ----
            Surface(
                color = CodexColors.cardSurface(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("起止时间", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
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
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            listOf(-60 to "-1 小时", -30 to "-30 分", -15 to "-15 分", 15 to "+15 分").forEach { (deltaMin, label) ->
                                AssistChip(
                                    onClick = {
                                        endMs = (endMs + deltaMin * 60_000L).coerceAtMost(now)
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

            // ---- 大类（多选）卡片 ----
            Surface(
                color = CodexColors.cardSurface(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "大类标签（可多选）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        if (selectedCategories.isNotEmpty()) {
                            Text(
                                "已选 ${selectedCategories.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary,
                            )
                        }
                    }
                    if (allTagOptions.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            allTagOptions.forEach { item ->
                                val selected = selectedCategories.contains(item)
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedCategories = CategoryCodec.toggle(selectedCategories, item) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(item, maxLines = 1) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newTagInput,
                            onValueChange = { newTagInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            label = { Text("添加新大类") },
                            placeholder = { Text("如：电路、复习", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingText = {
                                Text(
                                    "最多 6 字，逗号或顿号可添多个",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { commitPendingTag() }),
                            shape = RoundedCornerShape(14.dp),
                        )
                        FilledTonalButton(
                            onClick = commitPendingTag,
                            enabled = newTagInput.isNotBlank(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.padding(top = 8.dp).height(48.dp),
                        ) {
                            Text("添加", maxLines = 1)
                        }
                    }
                }
            }

            // ---- 具体备注 ----
            Surface(
                color = CodexColors.cardSurface(),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("备注", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6,
                        label = { Text("具体做了什么（可选）") },
                        placeholder = { Text("如：第三章习题 12 道，错了 3 题") },
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }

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
                    modifier = Modifier.height(48.dp),
                    onClick = {
                        val merged = CategoryCodec.addFromInput(selectedCategories, newTagInput)
                        onSave(
                            CategoryCodec.format(merged),
                            note.trim(),
                            startMs,
                            if (segment.isRunning) null else endMs,
                            timeChanged,
                        )
                    }
                ) {
                    Text("保存", modifier = Modifier.padding(horizontal = 8.dp))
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
                        Text("前一天", maxLines = 1)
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
                        Text("后一天", maxLines = 1)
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
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
