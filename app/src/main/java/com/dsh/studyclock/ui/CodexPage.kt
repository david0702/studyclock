package com.dsh.studyclock.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dsh.studyclock.data.CodexDef
import com.dsh.studyclock.data.CodexEntryState
import com.dsh.studyclock.data.CodexSetSummary
import com.dsh.studyclock.data.CodexSnapshot
import com.dsh.studyclock.data.CodexStage
import com.dsh.studyclock.data.CodexTier
import kotlinx.coroutines.launch

/**
 * 图鉴主页：24 格编号档案（4 组 × 6 张）。
 * 四态渐进：空槽 -> 剪影初遇 -> 全彩收录 -> 镀层闪卡（Trimmed）。
 */
@Composable
fun CodexPage(
    snapshot: CodexSnapshot?,
    onAcknowledge: (CodexEntryState) -> Unit,
    onTogglePin: (String) -> Unit,
) {
    val snap = snapshot ?: return
    val scheme = MaterialTheme.colorScheme
    var inspectingId by remember { mutableStateOf<String?>(null) }
    var revealingStage by remember { mutableStateOf<CodexStage?>(null) }

    val infinite = rememberInfiniteTransition(label = "codexShimmer")
    val shimmerPhase by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerPhase",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pendingPulse",
    )

    val animTotal by animateFloatAsState(
        targetValue = snap.totalFraction,
        animationSpec = tween(550),
        label = "totalProgress",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "header") {
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "图鉴",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (snap.totalTrimmed > 0) {
                        Surface(
                            color = CodexColors.trimBg(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(end = 10.dp, bottom = 2.dp),
                        ) {
                            Text(
                                text = "镀层 ${snap.totalTrimmed}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = CodexColors.trimGold(),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = "${snap.totalCollected.toString().padStart(2, '0')} / ${snap.totalCount}",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Medium,
                        color = scheme.onSurface,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { animTotal },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)),
                    color = scheme.primary,
                    trackColor = scheme.outlineVariant.copy(alpha = 0.4f),
                )
            }
        }

        snap.pinnedEntry?.let { pinned ->
            item(key = "pinned") {
                PinnedSignatureStrip(
                    entry = pinned,
                    shimmerPhase = shimmerPhase,
                    onClick = {
                        revealingStage = null
                        inspectingId = pinned.def.id
                    },
                )
            }
        }

        snap.sets.forEach { setSummary ->
            item(key = "set_${setSummary.set.name}") {
                CodexSetSection(
                    summary = setSummary,
                    shimmerPhase = shimmerPhase,
                    pulse = pulse,
                    onOpenEntry = { entry ->
                        if (entry.hasPendingReveal) {
                            revealingStage = entry.liveStage
                            onAcknowledge(entry)
                        } else {
                            revealingStage = null
                        }
                        inspectingId = entry.def.id
                    },
                )
            }
        }

        item(key = "footer") {
            Text(
                text = "仅依据真实有效记录生成，点开卡片可拖拽倾斜观察反光",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant.copy(alpha = 0.58f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 14.dp),
            )
        }
    }

    val inspecting = inspectingId?.let { id -> snap.entries.firstOrNull { it.def.id == id } }
    if (inspecting != null) {
        CodexDetailDialog(
            entry = inspecting,
            justRevealedStage = revealingStage,
            onTogglePin = { onTogglePin(inspecting.def.id) },
            onDismiss = {
                inspectingId = null
                revealingStage = null
            },
        )
    }
}

@Composable
private fun PinnedSignatureStrip(
    entry: CodexEntryState,
    shimmerPhase: Float,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val accent = CodexColors.accent(entry.def.tier)
    val bg = if (entry.isTrimmed && entry.def.tier != CodexTier.EX) CodexColors.trimBg() else CodexColors.cardBg(entry.def.tier)
    val isDark = isSystemInDarkTheme()

    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (entry.isTrimmed) Modifier.border(
                    1.dp,
                    CodexColors.trimGold().copy(alpha = 0.55f),
                    RoundedCornerShape(18.dp),
                ) else Modifier
            )
            .drawWithContent {
                drawContent()
                if (entry.isTrimmed || (entry.isCollected && entry.def.tier != CodexTier.R)) {
                    val alpha = if (isDark) 0.16f else 0.30f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = alpha), Color.Transparent),
                            start = Offset(size.width * (shimmerPhase - 0.35f), 0f),
                            end = Offset(size.width * (shimmerPhase + 0.35f), size.height),
                        )
                    )
                }
            },
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CodexEmblem(entry.def.id, entry.def.tier, entry.displayStage, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "No.${entry.def.number}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = accent,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        entry.def.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        entry.def.tier.code + if (entry.isTrimmed) " 镀层" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (entry.isTrimmed) CodexColors.trimGold() else accent,
                    )
                }
                Text(
                    entry.bestMetric,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Surface(
                color = scheme.surface.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50),
            ) {
                Text(
                    "展柜",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CodexSetSection(
    summary: CodexSetSummary,
    shimmerPhase: Float,
    pulse: Float,
    onOpenEntry: (CodexEntryState) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                summary.set.code,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = if (summary.allCollected) CodexColors.trimGold() else scheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                summary.set.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp,
                modifier = Modifier.weight(1f),
            )
            when {
                summary.allTrimmed -> Surface(
                    color = CodexColors.trimBg(),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        "ALL TRIMMED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = CodexColors.trimGold(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                summary.allCollected -> Surface(
                    color = scheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        "COMPLETE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                else -> Text(
                    "${summary.collectedCount} / ${summary.entries.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }

        summary.entries.chunked(3).forEach { rowEntries ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowEntries.forEach { entry ->
                    CodexGridTile(
                        entry = entry,
                        shimmerPhase = shimmerPhase,
                        pulse = pulse,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenEntry(entry) },
                    )
                }
                repeat(3 - rowEntries.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CodexGridTile(
    entry: CodexEntryState,
    shimmerPhase: Float,
    pulse: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val stage = entry.displayStage
    val tier = entry.def.tier
    val pending = entry.hasPendingReveal
    val accent = CodexColors.accent(tier)
    val sec = CodexColors.secondaryAccent(tier)
    val trimGold = CodexColors.trimGold()

    val shape = RoundedCornerShape(18.dp)
    val bg = when (stage) {
        CodexStage.LOCKED -> CodexColors.emptySlotBg()
        CodexStage.SEEN -> CodexColors.cardSurface()
        CodexStage.COLLECTED -> CodexColors.cardBg(tier)
        CodexStage.TRIMMED -> if (tier == CodexTier.EX) CodexColors.cardBg(tier) else CodexColors.trimBg()
    }

    val borderMod = when {
        pending -> Modifier.border(1.dp, CodexColors.noticeDot().copy(alpha = pulse * 0.65f), shape)
        stage == CodexStage.TRIMMED && tier == CodexTier.EX -> Modifier.border(
            width = 1.6.dp,
            brush = Brush.linearGradient(listOf(accent, sec, trimGold, accent)),
            shape = shape,
        )
        stage == CodexStage.TRIMMED -> Modifier.border(1.5.dp, trimGold.copy(alpha = 0.88f), shape)
        stage == CodexStage.COLLECTED && tier != CodexTier.R -> Modifier.border(0.9.dp, accent.copy(alpha = 0.42f), shape)
        else -> Modifier
    }

    Box(
        modifier = modifier
            .aspectRatio(0.84f)
            .clip(shape)
            .background(bg)
            .then(borderMod)
            .clickable(onClick = onClick)
            .drawWithContent {
                drawContent()
                if (stage == CodexStage.LOCKED && !pending) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), 0f)
                    drawRoundRect(
                        color = scheme.outlineVariant.copy(alpha = 0.48f),
                        style = Stroke(width = 1.5f, pathEffect = dash),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    )
                }
                val shouldShimmer = (stage == CodexStage.TRIMMED) ||
                    (stage == CodexStage.COLLECTED && (tier == CodexTier.SSR || tier == CodexTier.EX))
                if (shouldShimmer) {
                    val sheenAlpha = when {
                        stage == CodexStage.TRIMMED && isDark -> 0.22f
                        stage == CodexStage.TRIMMED -> 0.42f
                        isDark -> 0.14f
                        else -> 0.30f
                    }
                    val sheenColor = if (tier == CodexTier.EX) accent else Color.White
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, sheenColor.copy(alpha = sheenAlpha), Color.Transparent),
                            start = Offset(size.width * (shimmerPhase - 0.30f), 0f),
                            end = Offset(size.width * (shimmerPhase + 0.30f), size.height),
                        )
                    )
                }
            }
            .semantics {
                val stateLabel = if (pending) "有新进度待登记" else stage.label
                contentDescription = "图鉴 ${entry.def.number} ${if (stage == CodexStage.LOCKED && entry.def.hidden) "隐藏条目" else entry.def.name}，$stateLabel"
            }
            .padding(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = entry.def.number,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                color = when (stage) {
                    CodexStage.LOCKED -> scheme.onSurfaceVariant.copy(alpha = 0.42f)
                    CodexStage.SEEN -> scheme.onSurfaceVariant.copy(alpha = 0.65f)
                    else -> accent.copy(alpha = 0.9f)
                },
                modifier = Modifier.weight(1f),
            )
            if (pending) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(CodexColors.noticeDot())
                )
            } else if (stage.rank >= CodexStage.COLLECTED.rank) {
                Text(
                    text = tier.code,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (stage == CodexStage.TRIMMED) trimGold else accent,
                )
            }
        }

        Box(Modifier.align(Alignment.Center).padding(bottom = 12.dp)) {
            when (stage) {
                CodexStage.LOCKED -> Text(
                    text = if (pending) "○" else if (entry.def.hidden) "—" else "○",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (pending) CodexColors.noticeDot() else scheme.onSurfaceVariant.copy(alpha = 0.28f),
                )
                else -> CodexEmblem(entry.def.id, tier, stage, size = 48.dp)
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (stage == CodexStage.LOCKED && entry.def.hidden) "未现" else entry.def.name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (stage.rank >= CodexStage.COLLECTED.rank) FontWeight.SemiBold else FontWeight.Normal,
                color = when (stage) {
                    CodexStage.LOCKED -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
                    CodexStage.SEEN -> scheme.onSurface.copy(alpha = 0.72f)
                    else -> scheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (stage == CodexStage.SEEN || stage == CodexStage.COLLECTED) {
                Spacer(Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { entry.progressFraction },
                    modifier = Modifier.fillMaxWidth(0.72f).height(2.dp).clip(RoundedCornerShape(50)),
                    color = if (stage == CodexStage.COLLECTED) accent else scheme.outline.copy(alpha = 0.55f),
                    trackColor = scheme.outlineVariant.copy(alpha = 0.35f),
                )
            } else if (stage == CodexStage.TRIMMED) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "镀层",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = trimGold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 档案卡详情弹窗：
 * 使用 `DialogProperties(usePlatformDefaultWidth = false)` + 全屏透明容器 + 充足外边距，
 * 彻底消除手指拖拽 3D 倾斜时被系统 Dialog 矩形窗口裁切的隐藏遮挡框！
 */
@Composable
private fun CodexDetailDialog(
    entry: CodexEntryState,
    justRevealedStage: CodexStage?,
    onTogglePin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val isDark = isSystemInDarkTheme()

    val stage = entry.displayStage
    val tier = entry.def.tier
    val accent = CodexColors.accent(tier)
    val sec = CodexColors.secondaryAccent(tier)
    val trimGold = CodexColors.trimGold()

    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val animTiltX = remember { Animatable(0f) }
    val animTiltY = remember { Animatable(0f) }
    val revealScale = remember(entry.def.id) { Animatable(if (justRevealedStage != null) 0.88f else 1f) }
    val flashAlpha = remember(entry.def.id) { Animatable(if (justRevealedStage != null) 0.65f else 0f) }

    LaunchedEffect(entry.def.id, justRevealedStage) {
        if (justRevealedStage != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            launch {
                revealScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                )
            }
            launch {
                flashAlpha.animateTo(0f, tween(durationMillis = 650))
            }
        }
    }

    val rotX = animTiltX.value
    val rotY = animTiltY.value
    val cardShape = RoundedCornerShape(26.dp)

    val cardBgBrush = when (stage) {
        CodexStage.LOCKED -> Brush.verticalGradient(listOf(CodexColors.emptySlotBg(), CodexColors.emptySlotBg()))
        CodexStage.SEEN -> Brush.verticalGradient(
            listOf(
                if (isDark) Color(0xFF1A201F) else Color(0xFFF1F4F3),
                if (isDark) Color(0xFF121717) else Color(0xFFFFFFFF),
            )
        )
        else -> Brush.linearGradient(
            colors = if (isDark) listOf(CodexColors.cardBg(tier), Color(0xFF0E1214))
            else listOf(CodexColors.cardBg(tier), Color.White),
            start = Offset.Zero,
            end = Offset(600f, 900f),
        )
    }

    val borderBrush = when {
        stage == CodexStage.TRIMMED && tier == CodexTier.EX ->
            Brush.linearGradient(listOf(accent, sec, trimGold, accent))
        stage == CodexStage.TRIMMED ->
            Brush.linearGradient(listOf(trimGold, accent, trimGold))
        stage == CodexStage.COLLECTED && tier != CodexTier.R ->
            Brush.linearGradient(listOf(accent.copy(alpha = 0.8f), sec.copy(alpha = 0.35f)))
        else -> Brush.linearGradient(listOf(scheme.outlineVariant, scheme.outlineVariant))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // 全屏透明安全区：点击空白处关闭，同时为 3D 倾斜与投影预留充足未裁切空间
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp, vertical = 40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 卡片实体厚度栈（3 层紧贴侧壁，旋转时露出真实卡片厚度而非薄片）
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val slabEdge = if (stage == CodexStage.TRIMMED) trimGold.copy(alpha = 0.48f)
                    else if (isDark) Color(0xFF202627) else Color(0xFFBDC7C3)
                    for (depth in 3 downTo 1) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    scaleX = revealScale.value
                                    scaleY = revealScale.value
                                    rotationY = rotY * 18f
                                    rotationX = -rotX * 15f
                                    cameraDistance = 12f * density
                                    translationX = -rotY * (depth * 3.4f)
                                    translationY = -rotX * (depth * 3.0f) + depth * 1.4f
                                    shape = cardShape
                                    clip = true
                                }
                                .background(slabEdge.copy(alpha = (0.38f + 0.16f * (3 - depth)).coerceAtMost(0.85f)), cardShape)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = revealScale.value
                                scaleY = revealScale.value
                                rotationY = rotY * 18f
                                rotationX = -rotX * 15f
                                cameraDistance = 12f * density
                                shadowElevation = 24.dp.toPx()
                                shape = cardShape
                                clip = true
                            }
                            .background(cardBgBrush, cardShape)
                            .border(if (stage == CodexStage.TRIMMED) 1.8.dp else 1.dp, borderBrush, cardShape)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragEnd = {
                                        tiltX = 0f; tiltY = 0f
                                        scope.launch { animTiltX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                                        scope.launch { animTiltY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                                    },
                                    onDragCancel = {
                                        tiltX = 0f; tiltY = 0f
                                        scope.launch { animTiltX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                                        scope.launch { animTiltY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        tiltY = (tiltY + dragAmount.x / 180f).coerceIn(-1f, 1f)
                                        tiltX = (tiltX + dragAmount.y / 180f).coerceIn(-1f, 1f)
                                        scope.launch { animTiltX.snapTo(tiltX) }
                                        scope.launch { animTiltY.snapTo(tiltY) }
                                    },
                                )
                            }
                            .drawWithContent {
                                drawContent()
                                if (stage.rank >= CodexStage.COLLECTED.rank) {
                                    val shiftX = size.width * (0.5f + rotY * 0.65f)
                                    val shiftY = size.height * (0.5f + rotX * 0.55f)
                                    val sheenColors = if (tier == CodexTier.EX || stage == CodexStage.TRIMMED) {
                                        listOf(
                                            Color.Transparent,
                                            accent.copy(alpha = 0.22f),
                                            Color.White.copy(alpha = if (isDark) 0.22f else 0.38f),
                                            sec.copy(alpha = 0.18f),
                                            Color.Transparent,
                                        )
                                    } else {
                                        listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = if (isDark) 0.14f else 0.28f),
                                            Color.Transparent,
                                        )
                                    }
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = sheenColors,
                                            start = Offset(shiftX - size.width * 0.6f, shiftY - size.height * 0.5f),
                                            end = Offset(shiftX + size.width * 0.6f, shiftY + size.height * 0.5f),
                                        )
                                    )
                                }
                                if (flashAlpha.value > 0.01f) {
                                    drawRect(color = Color.White.copy(alpha = flashAlpha.value))
                                }
                            }
                            .padding(horizontal = 22.dp, vertical = 24.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        translationX = rotY * 6f
                                        translationY = rotX * 4f
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "NO.${entry.def.number}  |  ${entry.def.set.title}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Surface(
                                    color = if (stage == CodexStage.TRIMMED) trimGold.copy(alpha = 0.18f)
                                    else accent.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(50),
                                ) {
                                    Text(
                                        text = "${tier.code} ${if (stage == CodexStage.TRIMMED) "镀层" else tier.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        fontWeight = FontWeight.Bold,
                                        color = if (stage == CodexStage.TRIMMED) trimGold else accent,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        maxLines = 1,
                                    )
                                }
                            }

                            if (justRevealedStage != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = when (justRevealedStage) {
                                        CodexStage.SEEN -> "已初遇 新轮廓显影"
                                        CodexStage.COLLECTED -> "已收录至档案"
                                        CodexStage.TRIMMED -> "已升级镀层闪卡"
                                        CodexStage.LOCKED -> ""
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (justRevealedStage == CodexStage.TRIMMED) trimGold else scheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            // 真 6 层 Z 轴 3D 浮雕纹章（凹槽/投影/金属挤出侧壁/外环/主雕塑/悬浮星核）
                            Box(
                                modifier = Modifier.size(152.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (stage == CodexStage.LOCKED) {
                                    Canvas(Modifier.size(96.dp)) {
                                        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                        drawCircle(
                                            color = scheme.outlineVariant,
                                            radius = size.minDimension * 0.45f,
                                            style = Stroke(width = 2.5f, pathEffect = dash),
                                        )
                                    }
                                    Text(
                                        if (entry.def.hidden) "—" else "?",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = scheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    )
                                } else {
                                    CodexLayeredEmblem3D(
                                        id = entry.def.id,
                                        tier = tier,
                                        stage = stage,
                                        rotX = rotX,
                                        rotY = rotY,
                                        size = 148.dp,
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = if (stage == CodexStage.LOCKED && entry.def.hidden) "未现孤品" else entry.def.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.sp,
                                modifier = Modifier.graphicsLayer {
                                    translationX = rotY * 8f
                                    translationY = rotX * 6f
                                },
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stage.label + if (entry.bestMetric.isNotBlank() && stage != CodexStage.LOCKED) "  |  ${entry.bestMetric}" else "",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = if (stage == CodexStage.TRIMMED) trimGold else scheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer {
                                    translationX = rotY * 4f
                                    translationY = rotX * 3f
                                },
                            )

                            Spacer(Modifier.height(14.dp))

                            Text(
                                text = when (stage) {
                                    CodexStage.LOCKED -> if (entry.def.hidden) "线索未显。保持真实的学习与记录，它会在恰当的一刻出现。" else entry.def.clue
                                    CodexStage.SEEN -> entry.def.seenNote
                                    CodexStage.COLLECTED -> entry.def.fullNote
                                    CodexStage.TRIMMED -> entry.def.trimNote
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                                color = scheme.onSurface.copy(alpha = 0.86f),
                                textAlign = TextAlign.Center,
                                lineHeight = 21.sp,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .graphicsLayer {
                                        translationX = -rotY * 2f
                                        translationY = -rotX * 1.5f
                                    },
                            )

                            Spacer(Modifier.height(18.dp))

                            StageTrack(
                                stage = stage,
                                current = entry.current,
                                def = entry.def,
                                accent = if (stage == CodexStage.TRIMMED) trimGold else accent,
                            )

                            if (stage != CodexStage.LOCKED && entry.recordDateMs > 0L) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "首次印记 ${Fmt.date(entry.recordDateMs)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            }
                            if (stage.rank >= CodexStage.COLLECTED.rank) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "在卡片上滑动可倾斜观察立体分层",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant.copy(alpha = 0.45f),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (stage != CodexStage.LOCKED) {
                        OutlinedButton(
                            onClick = onTogglePin,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = scheme.surface,
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(if (entry.record.pinned) "撤下展柜" else "置顶展柜", maxLines = 1)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Text(if (justRevealedStage != null) "收妥" else "关闭", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StageTrack(
    stage: CodexStage,
    current: Int,
    def: CodexDef,
    accent: Color,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StageNode("初遇", "${def.seenTarget}${def.unit}", stage.rank >= 1, accent, scheme.outlineVariant)
        Box(Modifier.width(24.dp).height(1.dp).background(if (stage.rank >= 2) accent else scheme.outlineVariant))
        StageNode("收录", "${def.collectTarget}${def.unit}", stage.rank >= 2, accent, scheme.outlineVariant)
        Box(Modifier.width(24.dp).height(1.dp).background(if (stage.rank >= 3) accent else scheme.outlineVariant))
        StageNode("镀层", "${def.trimTarget}${def.unit}", stage.rank >= 3, accent, scheme.outlineVariant)
    }
    if (stage != CodexStage.TRIMMED) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = "当前 $current / ${if (stage == CodexStage.LOCKED) def.seenTarget else if (stage == CodexStage.SEEN) def.collectTarget else def.trimTarget} ${def.unit}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = scheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StageNode(label: String, req: String, reached: Boolean, accent: Color, muted: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (reached) accent else muted.copy(alpha = 0.6f))
        )
        Spacer(Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (reached) accent else muted)
        Text(
            req,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.sp),
            color = if (reached) accent.copy(alpha = 0.8f) else muted,
        )
    }
}
