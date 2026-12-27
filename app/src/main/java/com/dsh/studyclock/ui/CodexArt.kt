package com.dsh.studyclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dsh.studyclock.data.CodexStage
import com.dsh.studyclock.data.CodexTier
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** 底栏「图鉴」极简矢量图标（2x2 编号索引矩阵）。 */
@Composable
fun CodexNavGlyph(modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.08f
        val box = w * 0.34f
        val r = CornerRadius(w * 0.06f)
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.12f), Size(box, box), r)
        drawRoundRect(tint, Offset(w * 0.54f, h * 0.12f), Size(box, box), r, style = Stroke(s))
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.54f), Size(box, box), r, style = Stroke(s))
        drawRoundRect(tint.copy(alpha = 0.65f), Offset(w * 0.54f, h * 0.54f), Size(box, box), r)
    }
}

/** 纹章的分层渲染模式，用于真正的 Z 轴 3D 浮雕与视差堆叠。 */
enum class EmblemLayer {
    ALL,      // 一次性绘制（默认）
    BACK,     // 底环、刻度、外圈背景装饰（中下层）
    MAIN,     // 纹章主体雕塑轮廓（中上挤出层）
    FRONT,    // 悬浮星核、内瞳、高光点（最前景浮层）
}

/**
 * 网格小图标用（2.5D 微立体版本）：带轻柔落底阴影 + BACK/MAIN/FRONT 分层着色，
 * 即使静止在图鉴网格里也呈现实体浮雕层次。
 */
@Composable
fun CodexEmblem(
    id: String,
    tier: CodexTier,
    stage: CodexStage,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val isSil = stage == CodexStage.SEEN
    val isDark = isSystemInDarkTheme()
    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.16f)

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (!isSil) {
            // 轻微落底投影
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN,
                overrideColor = shadowColor,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer { translationY = 2.6f; translationX = 0.8f },
            )
        }
        CodexEmblemLayerCanvas(id = id, tier = tier, stage = stage, layer = EmblemLayer.BACK, modifier = Modifier.size(size))
        CodexEmblemLayerCanvas(id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN, modifier = Modifier.size(size))
        if (!isSil) {
            CodexEmblemLayerCanvas(id = id, tier = tier, stage = stage, layer = EmblemLayer.FRONT, modifier = Modifier.size(size))
        }
    }
}

/**
 * 详情卡专用：真正的 6 层 Z 轴 3D 浮雕纹章！
 * - Plane 0：深凹内腔底盘 + 径向精密刻线（反向视差 -0.60）
 * - Plane 1：柔化接地投影（跟随倾角反向偏移 -0.35）
 * - Plane 2：金属侧壁厚度挤出栈（5 层明暗渐变堆叠，倾斜时露出实体厚度！）
 * - Plane 3：抬升外环/刻度镀层（+0.45）
 * - Plane 4：前景主雕塑层（+0.92，自带 3 层侧壁挤出 + 顶面高光）
 * - Plane 5：悬浮星核/内瞳/微光尘粒（+1.48，最靠前、漂移幅度最大）
 */
@Composable
fun CodexLayeredEmblem3D(
    id: String,
    tier: CodexTier,
    stage: CodexStage,
    rotX: Float, // [-1, 1]
    rotY: Float, // [-1, 1]
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
) {
    val isDark = isSystemInDarkTheme()
    val isSil = stage == CodexStage.SEEN
    val isTrim = stage == CodexStage.TRIMMED
    val accent = if (isSil) CodexColors.seenSilhouette() else CodexColors.accent(tier)
    val sec = if (isSil) accent.copy(alpha = 0.5f) else CodexColors.secondaryAccent(tier)
    val gold = CodexColors.trimGold()
    val edgeDark = if (isDark) Color(0xFF0A0D0E) else Color(0xFF3E4A47)
    val rimColor = if (isTrim) lerp(gold, edgeDark, 0.58f) else lerp(accent, edgeDark, 0.55f)
    val coreRimColor = lerp(accent, edgeDark, 0.62f)
    val shadowTint = if (isDark) Color.Black.copy(alpha = 0.58f) else Color(0xFF1A2220).copy(alpha = 0.24f)

    // 侧壁挤出方向：随倾斜角度自然暴露出立体侧面
    val extrudeX = rotY * 5.2f
    val extrudeY = rotX * 4.4f

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        // ---- Plane 0: 凹槽底盘（反向深陷视差 + 精密星盘刻线） ----
        Canvas(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationX = -rotY * 14f
                    translationY = -rotX * 11f
                    scaleX = 0.96f
                    scaleY = 0.96f
                }
        ) {
            val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val r = this.size.minDimension * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isTrim) gold else accent).copy(alpha = if (isSil) 0.08f else if (isDark) 0.20f else 0.16f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = r * 1.15f,
                ),
                radius = r * 1.15f,
                center = c,
            )
            // 极淡内陷双刻度圈
            drawCircle(
                color = (if (isSil) accent else sec).copy(alpha = if (isDark) 0.22f else 0.18f),
                radius = r * 0.94f,
                center = c,
                style = Stroke(width = 1.4f),
            )
            if (!isSil) {
                for (k in 0 until 24) {
                    val a = k * PI / 12.0
                    val inner = if (k % 6 == 0) 0.78f else 0.87f
                    drawLine(
                        color = (if (isTrim) gold else sec).copy(alpha = if (k % 6 == 0) 0.30f else 0.14f),
                        start = Offset((c.x + cos(a) * r * inner).toFloat(), (c.y + sin(a) * r * inner).toFloat()),
                        end = Offset((c.x + cos(a) * r * 0.93f).toFloat(), (c.y + sin(a) * r * 0.93f).toFloat()),
                        strokeWidth = if (k % 6 == 0) 1.8f else 1.1f,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // ---- Plane 1: 接地投影（随倾角反向大幅漂移） ----
        val shadowOffX = -rotY * 18f + 2f
        val shadowOffY = -rotX * 14f + 12f
        CodexEmblemLayerCanvas(
            id = id, tier = tier, stage = stage, layer = EmblemLayer.BACK,
            overrideColor = shadowTint.copy(alpha = shadowTint.alpha * 0.65f),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationX = shadowOffX * 0.7f
                    translationY = shadowOffY * 0.7f
                    scaleX = 1.01f
                    scaleY = 1.01f
                },
        )
        CodexEmblemLayerCanvas(
            id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN,
            overrideColor = shadowTint,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationX = shadowOffX * 1.15f
                    translationY = shadowOffY * 1.15f
                    scaleX = 1.03f
                    scaleY = 1.03f
                },
        )

        // ---- Plane 2: 外环/镀层金属侧壁挤出栈（5 层堆叠出真实厚度） ----
        for (slice in 5 downTo 1) {
            val t = slice / 5f
            val sliceColor = lerp(if (isTrim) gold else accent, rimColor, 0.35f + 0.65f * t)
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.BACK,
                overrideColor = sliceColor,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = rotY * 8f - extrudeX * 0.65f * t
                        translationY = rotX * 6.5f - extrudeY * 0.65f * t
                    },
            )
        }

        // ---- Plane 3: 外环/刻度顶面（中层 +0.45） ----
        CodexEmblemLayerCanvas(
            id = id, tier = tier, stage = stage, layer = EmblemLayer.BACK,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationX = rotY * 11f
                    translationY = rotX * 9f
                },
        )

        // ---- Plane 4a: 主体纹章核心侧壁挤出栈（4 层厚实浮雕） ----
        val mainBaseX = rotY * 22f
        val mainBaseY = rotX * 18f
        for (slice in 4 downTo 1) {
            val t = slice / 4f
            val sliceColor = lerp(accent, coreRimColor, 0.30f + 0.70f * t)
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN,
                overrideColor = sliceColor,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = mainBaseX - extrudeX * 0.95f * t
                        translationY = mainBaseY - extrudeY * 0.95f * t
                        scaleX = 1.03f - 0.01f * t
                        scaleY = 1.03f - 0.01f * t
                    },
            )
        }

        // ---- Plane 4b: 主体纹章顶面（最清晰雕塑前景 +0.92） ----
        CodexEmblemLayerCanvas(
            id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationX = mainBaseX
                    translationY = mainBaseY
                    scaleX = 1.03f
                    scaleY = 1.03f
                },
        )

        // ---- Plane 4c: 主体顶缘反光高光（随倾角亮起一抹金属倒角边） ----
        if (!isSil) {
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.MAIN,
                overrideColor = Color.White.copy(alpha = if (isDark) 0.16f else 0.24f),
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = mainBaseX + rotY * 1.6f - 1.0f
                        translationY = mainBaseY + rotX * 1.4f - 1.0f
                        scaleX = 1.03f
                        scaleY = 1.03f
                    },
            )
        }

        // ---- Plane 5: 悬浮前景星核/内瞳/光尘（最靠前 +1.48，视差最明显！） ----
        if (!isSil) {
            val frontX = rotY * 32f
            val frontY = rotX * 26f
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.FRONT,
                overrideColor = shadowTint.copy(alpha = shadowTint.alpha * 0.55f),
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = frontX - rotY * 4f + 1.5f
                        translationY = frontY - rotX * 4f + 4f
                        scaleX = 1.05f
                        scaleY = 1.05f
                    },
            )
            CodexEmblemLayerCanvas(
                id = id, tier = tier, stage = stage, layer = EmblemLayer.FRONT,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        translationX = frontX
                        translationY = frontY
                        scaleX = 1.06f
                        scaleY = 1.06f
                    },
            )
            // EX / SSR / 镀层 专属最前景悬浮微星尘
            if (isTrim || tier == CodexTier.SSR || tier == CodexTier.EX) {
                Canvas(
                    modifier = Modifier
                        .size(size)
                        .graphicsLayer {
                            translationX = rotY * 40f
                            translationY = rotX * 32f
                        }
                ) {
                    val w = this.size.width
                    val h = this.size.height
                    val glintColor = if (tier == CodexTier.EX) sec else Color.White
                    drawSpark4(Offset(w * 0.16f, h * 0.24f), w * 0.042f, glintColor.copy(alpha = 0.85f))
                    drawSpark4(Offset(w * 0.84f, h * 0.20f), w * 0.028f, gold.copy(alpha = 0.80f))
                    drawCircle(Color.White.copy(alpha = 0.72f), radius = w * 0.016f, center = Offset(w * 0.80f, h * 0.78f))
                    drawCircle(glintColor.copy(alpha = 0.65f), radius = w * 0.013f, center = Offset(w * 0.22f, h * 0.74f))
                }
            }
        }
    }
}

@Composable
private fun CodexEmblemLayerCanvas(
    id: String,
    tier: CodexTier,
    stage: CodexStage,
    layer: EmblemLayer,
    overrideColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val isSil = stage == CodexStage.SEEN
    val isTrim = stage == CodexStage.TRIMMED
    val main = overrideColor ?: if (isSil) CodexColors.seenSilhouette() else CodexColors.accent(tier)
    val sub = overrideColor ?: if (isSil) main.copy(alpha = 0.42f) else CodexColors.secondaryAccent(tier)
    val gold = overrideColor ?: CodexColors.trimGold()
    val drawBack = layer == EmblemLayer.ALL || layer == EmblemLayer.BACK
    val drawMain = layer == EmblemLayer.ALL || layer == EmblemLayer.MAIN
    val drawFront = layer == EmblemLayer.ALL || layer == EmblemLayer.FRONT

    Canvas(modifier) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val r = this.size.minDimension * 0.5f
        val s = (w * 0.048f).coerceAtLeast(1.4f)

        // 镀层光环与四向精密刻度 -> BACK 层
        if (drawBack) {
            if (isTrim) {
                if (overrideColor == null) {
                    drawCircle(
                        color = (if (tier == CodexTier.EX) main else gold).copy(alpha = 0.16f),
                        radius = r * 0.96f,
                        center = c,
                    )
                }
                drawCircle(
                    color = if (overrideColor != null) overrideColor else (if (tier == CodexTier.EX) main else gold).copy(alpha = 0.85f),
                    radius = r * 0.91f,
                    center = c,
                    style = Stroke(width = s * 0.65f),
                )
                for (k in 0..3) {
                    val a = k * PI / 2.0
                    drawLine(
                        color = gold,
                        start = Offset((c.x + cos(a) * r * 0.83f).toFloat(), (c.y + sin(a) * r * 0.83f).toFloat()),
                        end = Offset((c.x + cos(a) * r * 0.98f).toFloat(), (c.y + sin(a) * r * 0.98f).toFloat()),
                        strokeWidth = s * 0.82f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            if (!isSil && overrideColor == null) {
                drawCircle(
                    color = sub.copy(alpha = 0.25f),
                    radius = r * 0.72f,
                    center = c,
                    style = Stroke(width = s * 0.52f),
                )
            }
        }

        when (id) {
            // I. 时光
            "dawn" -> {
                if (drawMain) {
                    drawLine(main, Offset(w * 0.18f, h * 0.62f), Offset(w * 0.82f, h * 0.62f), s * 1.1f, StrokeCap.Round)
                    drawArc(main, 180f, 180f, true, Offset(w * 0.30f, h * 0.42f), Size(w * 0.40f, h * 0.40f))
                }
                if (drawFront && !isSil) {
                    drawLine(sub, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.32f), s * 0.85f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.28f, h * 0.32f), Offset(w * 0.36f, h * 0.40f), s * 0.85f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.72f, h * 0.32f), Offset(w * 0.64f, h * 0.40f), s * 0.85f, StrokeCap.Round)
                }
            }
            "noon" -> {
                if (drawBack) {
                    for (k in 0..7) {
                        if (isSil && k % 2 != 0) continue
                        val a = k * PI / 4.0
                        val len = if (k % 2 == 0) 0.64f else 0.50f
                        drawLine(
                            if (k % 2 == 0) main else sub,
                            Offset((c.x + cos(a) * r * 0.36f).toFloat(), (c.y + sin(a) * r * 0.36f).toFloat()),
                            Offset((c.x + cos(a) * r * len).toFloat(), (c.y + sin(a) * r * len).toFloat()),
                            s * 0.85f, StrokeCap.Round,
                        )
                    }
                }
                if (drawMain) drawCircle(main, r * 0.25f, c)
                if (drawFront && !isSil) drawCircle(gold, r * 0.085f, c)
            }
            "dusk" -> {
                if (drawBack && !isSil) {
                    drawLine(sub, Offset(w * 0.26f, h * 0.65f), Offset(w * 0.74f, h * 0.65f), s * 0.75f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.37f, h * 0.75f), Offset(w * 0.63f, h * 0.75f), s * 0.65f, StrokeCap.Round)
                }
                if (drawMain) {
                    drawArc(main, 0f, 180f, true, Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.44f))
                    drawLine(main, Offset(w * 0.18f, h * 0.52f), Offset(w * 0.82f, h * 0.52f), s * 1.1f, StrokeCap.Round)
                }
            }
            "late_night" -> {
                if (drawMain) {
                    val moon = Path().apply {
                        moveTo(w * 0.60f, h * 0.20f)
                        cubicTo(w * 0.30f, h * 0.22f, w * 0.18f, h * 0.52f, w * 0.32f, h * 0.72f)
                        cubicTo(w * 0.46f, h * 0.88f, w * 0.74f, h * 0.84f, w * 0.80f, h * 0.64f)
                        cubicTo(w * 0.54f, h * 0.70f, w * 0.38f, h * 0.54f, w * 0.42f, h * 0.36f)
                        cubicTo(w * 0.46f, h * 0.26f, w * 0.52f, h * 0.22f, w * 0.60f, h * 0.20f)
                        close()
                    }
                    drawPath(moon, main)
                }
                if (drawFront && !isSil) {
                    drawSpark4(Offset(w * 0.68f, h * 0.35f), r * 0.17f, sub)
                }
            }
            "before_dawn" -> {
                if (drawBack) {
                    drawCircle(sub.copy(alpha = if (overrideColor != null) sub.alpha else if (isSil) 0.35f else 0.22f), r * 0.54f, c)
                    drawCircle(main, r * 0.54f, c, style = Stroke(s * 0.95f))
                }
                if (drawMain) drawSpark4(Offset(w * 0.50f, h * 0.48f), r * 0.27f, main)
                if (drawFront && !isSil) {
                    drawCircle(gold, r * 0.068f, Offset(w * 0.32f, h * 0.34f))
                    drawCircle(sub, r * 0.048f, Offset(w * 0.68f, h * 0.66f))
                }
            }
            "cross_midnight" -> {
                if (drawBack) {
                    drawCircle(main, r * 0.35f, Offset(w * 0.40f, h * 0.50f), style = Stroke(s * 1.05f))
                }
                if (drawMain) {
                    drawCircle(sub, r * 0.35f, Offset(w * 0.60f, h * 0.50f), style = Stroke(s * 1.05f))
                }
                if (drawFront && !isSil) {
                    drawSpark4(c, r * 0.22f, main)
                }
            }

            // II. 专注
            "ignite" -> {
                if (drawMain) {
                    val p = Path().apply {
                        moveTo(w * 0.50f, h * 0.20f)
                        lineTo(w * 0.78f, h * 0.72f)
                        lineTo(w * 0.50f, h * 0.58f)
                        lineTo(w * 0.22f, h * 0.72f)
                        close()
                    }
                    drawPath(p, main)
                }
                if (drawFront && !isSil) {
                    drawSpark4(Offset(w * 0.50f, h * 0.44f), r * 0.09f, gold)
                }
            }
            "focus" -> {
                if (drawBack && !isSil) {
                    drawLine(sub, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.30f), s * 0.85f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.84f), s * 0.85f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.30f, h * 0.50f), s * 0.85f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.70f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), s * 0.85f, StrokeCap.Round)
                }
                if (drawMain) drawCircle(main, r * 0.46f, c, style = Stroke(s * 1.08f))
                if (drawFront) drawCircle(main, r * 0.15f, c)
            }
            "immersion" -> {
                if (drawBack) {
                    drawArc(main, 30f, 120f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.05f, cap = StrokeCap.Round))
                    drawArc(main, 210f, 120f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.05f, cap = StrokeCap.Round))
                }
                if (drawMain) drawCircle(sub, r * 0.34f, c, style = Stroke(s * 0.95f))
                if (drawFront) drawCircle(main, r * 0.15f, c)
            }
            "deep_flow" -> {
                if (drawMain) {
                    val p = Path().apply {
                        moveTo(w * 0.50f, h * 0.50f)
                        cubicTo(w * 0.30f, h * 0.24f, w * 0.14f, h * 0.36f, w * 0.18f, h * 0.54f)
                        cubicTo(w * 0.22f, h * 0.72f, w * 0.40f, h * 0.66f, w * 0.50f, h * 0.50f)
                        cubicTo(w * 0.60f, h * 0.34f, w * 0.78f, h * 0.28f, w * 0.82f, h * 0.46f)
                        cubicTo(w * 0.86f, h * 0.64f, w * 0.70f, h * 0.76f, w * 0.50f, h * 0.50f)
                    }
                    drawPath(p, main, style = Stroke(s * 1.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                if (drawFront && !isSil) {
                    drawCircle(sub, r * 0.095f, Offset(w * 0.32f, h * 0.50f))
                    drawCircle(gold, r * 0.095f, Offset(w * 0.68f, h * 0.50f))
                }
            }
            "tide" -> {
                for (i in 0..2) {
                    val shouldDraw = (i == 1 && drawMain) || (i != 1 && drawBack)
                    if (!shouldDraw) continue
                    val y = h * (0.34f + i * 0.16f)
                    val col = if (i == 1) main else sub
                    val wave = Path().apply {
                        moveTo(w * 0.18f, y)
                        cubicTo(w * 0.34f, y - h * 0.12f, w * 0.44f, y + h * 0.12f, w * 0.58f, y)
                        cubicTo(w * 0.68f, y - h * 0.08f, w * 0.76f, y + h * 0.06f, w * 0.82f, y)
                    }
                    drawPath(wave, col, style = Stroke(s * 1.02f, cap = StrokeCap.Round))
                }
            }
            "polar_day" -> {
                if (drawBack) {
                    for (k in 0..11) {
                        val a = k * PI / 6.0
                        val inner = if (k % 2 == 0) 0.36f else 0.42f
                        val outer = if (k % 2 == 0) 0.72f else 0.58f
                        drawLine(
                            if (k % 2 == 0) main else sub,
                            Offset((c.x + cos(a) * r * inner).toFloat(), (c.y + sin(a) * r * inner).toFloat()),
                            Offset((c.x + cos(a) * r * outer).toFloat(), (c.y + sin(a) * r * outer).toFloat()),
                            s * 0.85f, StrokeCap.Round,
                        )
                    }
                }
                if (drawMain) drawCircle(main, r * 0.27f, c)
                if (drawFront && !isSil) drawSpark4(c, r * 0.16f, gold)
            }

            // III. 节律
            "tagged" -> {
                if (drawMain) {
                    val p = Path().apply {
                        moveTo(w * 0.24f, h * 0.22f)
                        lineTo(w * 0.76f, h * 0.22f)
                        lineTo(w * 0.76f, h * 0.78f)
                        lineTo(w * 0.50f, h * 0.62f)
                        lineTo(w * 0.24f, h * 0.78f)
                        close()
                    }
                    drawPath(p, main, style = Stroke(s * 1.08f, join = StrokeJoin.Round))
                }
                if (drawFront && !isSil) drawCircle(sub, r * 0.095f, Offset(w * 0.50f, h * 0.40f))
            }
            "spectrum" -> {
                val hs = listOf(0.30f, 0.52f, 0.68f, 0.46f, 0.36f)
                hs.forEachIndexed { idx, frac ->
                    val drawIt = (idx == 2 && drawMain) || ((idx == 1 || idx == 3) && drawFront) || ((idx == 0 || idx == 4) && drawBack)
                    if (!drawIt) return@forEachIndexed
                    val x = w * (0.24f + idx * 0.13f)
                    val hh = h * frac * 0.78f
                    drawLine(
                        if (idx == 2) main else sub,
                        Offset(x, c.y - hh / 2f),
                        Offset(x, c.y + hh / 2f),
                        s * 1.22f, StrokeCap.Round,
                    )
                }
            }
            "vigil" -> {
                if (drawMain) {
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.18f)
                        lineTo(w * 0.82f, h * 0.50f)
                        lineTo(w * 0.50f, h * 0.82f)
                        lineTo(w * 0.18f, h * 0.50f)
                        close()
                    }
                    drawPath(diamond, main, style = Stroke(s * 1.08f, join = StrokeJoin.Round))
                }
                if (drawFront) drawCircle(if (isSil) main else sub, r * 0.17f, c)
            }
            "candor" -> {
                if (drawBack) {
                    drawCircle(sub.copy(alpha = if (overrideColor != null) sub.alpha else 0.38f), r * 0.49f, c, style = Stroke(s * 0.82f))
                }
                if (drawMain) {
                    drawArc(
                        main, startAngle = -140f, sweepAngle = 240f, useCenter = true,
                        topLeft = Offset(w * 0.22f, h * 0.22f), size = Size(w * 0.56f, h * 0.56f),
                    )
                }
            }
            "seal" -> {
                if (drawBack) {
                    drawRoundRect(main, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(w * 0.08f), style = Stroke(s * 1.05f))
                }
                if (drawMain) {
                    drawLine(main, Offset(w * 0.34f, h * 0.51f), Offset(w * 0.46f, h * 0.63f), s * 1.15f, StrokeCap.Round)
                    drawLine(main, Offset(w * 0.46f, h * 0.63f), Offset(w * 0.68f, h * 0.38f), s * 1.15f, StrokeCap.Round)
                }
            }
            "unbroken" -> {
                if (drawBack) {
                    drawCircle(sub, r * 0.21f, Offset(w * 0.28f, h * 0.50f), style = Stroke(s * 1.05f))
                    drawCircle(sub, r * 0.21f, Offset(w * 0.72f, h * 0.50f), style = Stroke(s * 1.05f))
                }
                if (drawMain) {
                    drawCircle(main, r * 0.23f, c, style = Stroke(s * 1.15f))
                }
                if (drawFront && !isSil) {
                    drawLine(main, Offset(w * 0.36f, h * 0.50f), Offset(w * 0.64f, h * 0.50f), s * 0.9f, StrokeCap.Round)
                }
            }

            // IV. 碑记
            "h10" -> {
                if (drawMain) {
                    drawRoundRect(main, Offset(w * 0.30f, h * 0.20f), Size(w * 0.40f, h * 0.60f), CornerRadius(w * 0.06f), style = Stroke(s * 1.08f))
                }
                if (drawFront) {
                    drawLine(main, Offset(w * 0.40f, h * 0.50f), Offset(w * 0.60f, h * 0.50f), s * 1.08f, StrokeCap.Round)
                }
            }
            "h30" -> {
                if (drawMain) {
                    drawRoundRect(main, Offset(w * 0.26f, h * 0.18f), Size(w * 0.48f, h * 0.64f), CornerRadius(w * 0.06f), style = Stroke(s * 1.08f))
                }
                if (drawFront) {
                    listOf(0.36f, 0.50f, 0.64f).forEachIndexed { idx, fy ->
                        drawLine(if (idx == 1) main else sub, Offset(w * 0.36f, h * fy), Offset(w * 0.64f, h * fy), s * 0.96f, StrokeCap.Round)
                    }
                }
            }
            "h100" -> {
                if (drawMain) {
                    val hex = Path().apply {
                        for (k in 0..5) {
                            val a = k * PI / 3.0 - PI / 6.0
                            val x = (c.x + cos(a) * r * 0.56f).toFloat()
                            val y = (c.y + sin(a) * r * 0.56f).toFloat()
                            if (k == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(hex, main, style = Stroke(s * 1.18f, join = StrokeJoin.Round))
                }
                if (drawFront) drawSpark4(c, r * 0.28f, if (isSil) main else gold)
            }
            "both_ends" -> {
                if (drawBack) {
                    drawArc(sub, -70f, 140f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.15f, cap = StrokeCap.Round))
                }
                if (drawMain) {
                    drawArc(main, 110f, 140f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.15f, cap = StrokeCap.Round))
                }
                if (drawFront) drawCircle(main, r * 0.11f, c)
            }
            "weekend_glow" -> rotate(45f) {
                if (drawMain) {
                    drawRoundRect(main, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.44f), CornerRadius(w * 0.06f), style = Stroke(s * 1.12f))
                }
                if (drawFront && !isSil) {
                    drawRoundRect(sub.copy(alpha = if (overrideColor != null) sub.alpha else 0.45f), Offset(w * 0.37f, h * 0.37f), Size(w * 0.26f, h * 0.26f), CornerRadius(w * 0.04f))
                }
            }
            else -> { // complete_index — 全集孤品四芒星印
                if (drawBack) {
                    drawCircle(main, r * 0.59f, c, style = Stroke(s * 0.90f))
                    if (!isSil) {
                        rotate(45f) {
                            drawSpark4(c, r * 0.30f, sub)
                        }
                    }
                }
                if (drawMain) {
                    drawSpark4(c, r * 0.49f, main)
                }
                if (drawFront && !isSil) {
                    drawSpark4(c, r * 0.18f, Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

private fun DrawScope.drawSpark4(center: Offset, radius: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x, center.y, center.x + radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + radius)
        quadraticBezierTo(center.x, center.y, center.x - radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(p, color)
}
