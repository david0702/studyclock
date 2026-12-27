package com.dsh.studyclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

/**
 * 24 张图鉴专属的极简几何纹章：
 * - SEEN（初遇）：单色剪影轮廓，克制留悬念
 * - COLLECTED（收录）：双色矿石配色，精细线条
 * - TRIMMED（镀层）：加护外环、精密刻度与金耀高光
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
    val isTrim = stage == CodexStage.TRIMMED
    val main = if (isSil) CodexColors.seenSilhouette() else CodexColors.accent(tier)
    val sub = if (isSil) main.copy(alpha = 0.42f) else CodexColors.secondaryAccent(tier)
    val gold = CodexColors.trimGold()

    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        val r = this.size.minDimension * 0.5f
        val s = (w * 0.048f).coerceAtLeast(1.4f)

        // 镀层光环（仅 TRIMMED 出现，呼应明日方舟蚀刻章镀层）
        if (isTrim) {
            drawCircle(
                color = (if (tier == CodexTier.EX) main else gold).copy(alpha = 0.18f),
                radius = r * 0.96f,
                center = c,
            )
            drawCircle(
                color = (if (tier == CodexTier.EX) main else gold).copy(alpha = 0.72f),
                radius = r * 0.92f,
                center = c,
                style = Stroke(width = s * 0.55f),
            )
            // 四方位精密刻度
            for (k in 0..3) {
                val a = k * PI / 2.0
                drawLine(
                    color = gold,
                    start = Offset((c.x + cos(a) * r * 0.84f).toFloat(), (c.y + sin(a) * r * 0.84f).toFloat()),
                    end = Offset((c.x + cos(a) * r * 0.98f).toFloat(), (c.y + sin(a) * r * 0.98f).toFloat()),
                    strokeWidth = s * 0.7f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 收录态精致内圈（剪影态省略以保留神秘感）
        if (!isSil) {
            drawCircle(
                color = sub.copy(alpha = 0.22f),
                radius = r * 0.72f,
                center = c,
                style = Stroke(width = s * 0.5f),
            )
        }

        when (id) {
            // I. 时光
            "dawn" -> { // 地平线与半升初日
                drawLine(main, Offset(w * 0.18f, h * 0.62f), Offset(w * 0.82f, h * 0.62f), s, StrokeCap.Round)
                drawArc(main, 180f, 180f, true, Offset(w * 0.30f, h * 0.42f), Size(w * 0.40f, h * 0.40f))
                if (!isSil) {
                    drawLine(sub, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.32f), s * 0.8f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.28f, h * 0.32f), Offset(w * 0.36f, h * 0.40f), s * 0.8f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.72f, h * 0.32f), Offset(w * 0.64f, h * 0.40f), s * 0.8f, StrokeCap.Round)
                }
            }
            "noon" -> { // 精密八向正午刻度（剪影态保留四向指针辨识度）
                drawCircle(main, r * 0.24f, c)
                for (k in 0..7) {
                    if (isSil && k % 2 != 0) continue
                    val a = k * PI / 4.0
                    val len = if (k % 2 == 0) 0.62f else 0.48f
                    drawLine(
                        if (k % 2 == 0) main else sub,
                        Offset((c.x + cos(a) * r * 0.36f).toFloat(), (c.y + sin(a) * r * 0.36f).toFloat()),
                        Offset((c.x + cos(a) * r * len).toFloat(), (c.y + sin(a) * r * len).toFloat()),
                        s * 0.8f, StrokeCap.Round,
                    )
                }
            }
            "dusk" -> { // 落日与水平分层
                drawArc(main, 0f, 180f, true, Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.44f))
                drawLine(main, Offset(w * 0.18f, h * 0.52f), Offset(w * 0.82f, h * 0.52f), s, StrokeCap.Round)
                if (!isSil) {
                    drawLine(sub, Offset(w * 0.28f, h * 0.65f), Offset(w * 0.72f, h * 0.65f), s * 0.7f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.38f, h * 0.75f), Offset(w * 0.62f, h * 0.75f), s * 0.6f, StrokeCap.Round)
                }
            }
            "late_night" -> { // 偏心轨道与新月
                val moon = Path().apply {
                    moveTo(w * 0.60f, h * 0.20f)
                    cubicTo(w * 0.30f, h * 0.22f, w * 0.18f, h * 0.52f, w * 0.32f, h * 0.72f)
                    cubicTo(w * 0.46f, h * 0.88f, w * 0.74f, h * 0.84f, w * 0.80f, h * 0.64f)
                    cubicTo(w * 0.54f, h * 0.70f, w * 0.38f, h * 0.54f, w * 0.42f, h * 0.36f)
                    cubicTo(w * 0.46f, h * 0.26f, w * 0.52f, h * 0.22f, w * 0.60f, h * 0.20f)
                    close()
                }
                drawPath(moon, main)
                if (!isSil) {
                    drawSpark4(Offset(w * 0.68f, h * 0.36f), r * 0.16f, sub)
                }
            }
            "before_dawn" -> { // 极深圆盘与孤星
                drawCircle(sub.copy(alpha = if (isSil) 0.35f else 0.28f), r * 0.52f, c)
                drawCircle(main, r * 0.52f, c, style = Stroke(s * 0.9f))
                drawSpark4(Offset(w * 0.50f, h * 0.46f), r * 0.26f, main)
                if (!isSil) {
                    drawCircle(gold, r * 0.06f, Offset(w * 0.32f, h * 0.34f))
                    drawCircle(sub, r * 0.045f, Offset(w * 0.68f, h * 0.66f))
                }
            }
            "cross_midnight" -> { // 双环交错跨日
                drawCircle(main, r * 0.34f, Offset(w * 0.40f, h * 0.50f), style = Stroke(s))
                drawCircle(sub, r * 0.34f, Offset(w * 0.60f, h * 0.50f), style = Stroke(s))
                if (!isSil) {
                    drawSpark4(c, r * 0.20f, main)
                }
            }

            // II. 专注
            "ignite" -> { // 向上锐角楔形
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.78f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.58f)
                    lineTo(w * 0.22f, h * 0.72f)
                    close()
                }
                drawPath(p, main)
            }
            "focus" -> { // 精密准星与四分之一弧
                drawCircle(main, r * 0.46f, c, style = Stroke(s))
                drawCircle(main, r * 0.14f, c)
                if (!isSil) {
                    drawLine(sub, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.30f), s * 0.8f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.84f), s * 0.8f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.30f, h * 0.50f), s * 0.8f, StrokeCap.Round)
                    drawLine(sub, Offset(w * 0.70f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), s * 0.8f, StrokeCap.Round)
                }
            }
            "immersion" -> { // 三层同心沉降弧
                drawArc(main, 30f, 120f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s, cap = StrokeCap.Round))
                drawArc(main, 210f, 120f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s, cap = StrokeCap.Round))
                drawCircle(sub, r * 0.34f, c, style = Stroke(s * 0.85f))
                drawCircle(main, r * 0.14f, c)
            }
            "deep_flow" -> { // 无穷回环（心流）
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.50f)
                    cubicTo(w * 0.30f, h * 0.24f, w * 0.14f, h * 0.36f, w * 0.18f, h * 0.54f)
                    cubicTo(w * 0.22f, h * 0.72f, w * 0.40f, h * 0.66f, w * 0.50f, h * 0.50f)
                    cubicTo(w * 0.60f, h * 0.34f, w * 0.78f, h * 0.28f, w * 0.82f, h * 0.46f)
                    cubicTo(w * 0.86f, h * 0.64f, w * 0.70f, h * 0.76f, w * 0.50f, h * 0.50f)
                }
                drawPath(p, main, style = Stroke(s * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                if (!isSil) {
                    drawCircle(sub, r * 0.08f, Offset(w * 0.32f, h * 0.50f))
                    drawCircle(sub, r * 0.08f, Offset(w * 0.68f, h * 0.50f))
                }
            }
            "tide" -> { // 三叠波纹
                for (i in 0..2) {
                    val y = h * (0.34f + i * 0.16f)
                    val col = if (i == 1) main else sub
                    val wave = Path().apply {
                        moveTo(w * 0.18f, y)
                        cubicTo(w * 0.34f, y - h * 0.12f, w * 0.44f, y + h * 0.12f, w * 0.58f, y)
                        cubicTo(w * 0.68f, y - h * 0.08f, w * 0.76f, y + h * 0.06f, w * 0.82f, y)
                    }
                    drawPath(wave, col, style = Stroke(s * 0.95f, cap = StrokeCap.Round))
                }
            }
            "polar_day" -> { // 极昼十二芒光冕
                drawCircle(main, r * 0.26f, c)
                for (k in 0..11) {
                    val a = k * PI / 6.0
                    val inner = if (k % 2 == 0) 0.36f else 0.40f
                    val outer = if (k % 2 == 0) 0.72f else 0.58f
                    drawLine(
                        if (k % 2 == 0) main else sub,
                        Offset((c.x + cos(a) * r * inner).toFloat(), (c.y + sin(a) * r * inner).toFloat()),
                        Offset((c.x + cos(a) * r * outer).toFloat(), (c.y + sin(a) * r * outer).toFloat()),
                        s * 0.8f, StrokeCap.Round,
                    )
                }
            }

            // III. 节律
            "tagged" -> { // 折角档案签
                val p = Path().apply {
                    moveTo(w * 0.24f, h * 0.22f)
                    lineTo(w * 0.76f, h * 0.22f)
                    lineTo(w * 0.76f, h * 0.78f)
                    lineTo(w * 0.50f, h * 0.62f)
                    lineTo(w * 0.24f, h * 0.78f)
                    close()
                }
                drawPath(p, main, style = Stroke(s, join = StrokeJoin.Round))
                if (!isSil) drawCircle(sub, r * 0.09f, Offset(w * 0.50f, h * 0.40f))
            }
            "spectrum" -> { // 五阶频谱条
                val hs = listOf(0.30f, 0.52f, 0.68f, 0.46f, 0.36f)
                hs.forEachIndexed { idx, frac ->
                    val x = w * (0.24f + idx * 0.13f)
                    val hh = h * frac * 0.78f
                    drawLine(
                        if (idx == 2) main else sub,
                        Offset(x, c.y - hh / 2f),
                        Offset(x, c.y + hh / 2f),
                        s * 1.15f, StrokeCap.Round,
                    )
                }
            }
            "vigil" -> { // 几何护盾菱瞳
                val diamond = Path().apply {
                    moveTo(w * 0.50f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.18f, h * 0.50f)
                    close()
                }
                drawPath(diamond, main, style = Stroke(s, join = StrokeJoin.Round))
                drawCircle(if (isSil) main else sub, r * 0.16f, c)
            }
            "candor" -> { // 诚实裁切半圆（保留空缺本身）
                drawCircle(sub.copy(alpha = 0.35f), r * 0.48f, c, style = Stroke(s * 0.75f))
                drawArc(
                    main, startAngle = -140f, sweepAngle = 240f, useCenter = true,
                    topLeft = Offset(w * 0.22f, h * 0.22f), size = Size(w * 0.56f, h * 0.56f),
                )
            }
            "seal" -> { // 极简方印
                drawRoundRect(main, Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), CornerRadius(w * 0.08f), style = Stroke(s))
                drawLine(main, Offset(w * 0.34f, h * 0.51f), Offset(w * 0.46f, h * 0.63f), s * 1.05f, StrokeCap.Round)
                drawLine(main, Offset(w * 0.46f, h * 0.63f), Offset(w * 0.68f, h * 0.38f), s * 1.05f, StrokeCap.Round)
            }
            "unbroken" -> { // 三环相扣
                drawCircle(sub, r * 0.20f, Offset(w * 0.28f, h * 0.50f), style = Stroke(s))
                drawCircle(main, r * 0.22f, c, style = Stroke(s * 1.05f))
                drawCircle(sub, r * 0.20f, Offset(w * 0.72f, h * 0.50f), style = Stroke(s))
                if (!isSil) {
                    drawLine(main, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.62f, h * 0.50f), s * 0.8f)
                }
            }

            // IV. 碑记
            "h10" -> { // 单线碑石 + 1 道刻痕
                drawRoundRect(main, Offset(w * 0.30f, h * 0.20f), Size(w * 0.40f, h * 0.60f), CornerRadius(w * 0.06f), style = Stroke(s))
                drawLine(main, Offset(w * 0.40f, h * 0.50f), Offset(w * 0.60f, h * 0.50f), s, StrokeCap.Round)
            }
            "h30" -> { // 碑石 + 3 道刻痕
                drawRoundRect(main, Offset(w * 0.26f, h * 0.18f), Size(w * 0.48f, h * 0.64f), CornerRadius(w * 0.06f), style = Stroke(s))
                listOf(0.36f, 0.50f, 0.64f).forEachIndexed { idx, fy ->
                    drawLine(if (idx == 1) main else sub, Offset(w * 0.36f, h * fy), Offset(w * 0.64f, h * fy), s * 0.9f, StrokeCap.Round)
                }
            }
            "h100" -> { // 六边形铭牌 + 星核
                val hex = Path().apply {
                    for (k in 0..5) {
                        val a = k * PI / 3.0 - PI / 6.0
                        val x = (c.x + cos(a) * r * 0.56f).toFloat()
                        val y = (c.y + sin(a) * r * 0.56f).toFloat()
                        if (k == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(hex, main, style = Stroke(s * 1.1f, join = StrokeJoin.Round))
                drawSpark4(c, r * 0.26f, if (isSil) main else gold)
            }
            "both_ends" -> { // 镜像双弧（首尾呼应）
                drawArc(main, 110f, 140f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.1f, cap = StrokeCap.Round))
                drawArc(sub, -70f, 140f, false, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = Stroke(s * 1.1f, cap = StrokeCap.Round))
                drawCircle(main, r * 0.09f, c)
            }
            "weekend_glow" -> rotate(45f) { // 澄澈切角菱方
                drawRoundRect(main, Offset(w * 0.28f, h * 0.28f), Size(w * 0.44f, h * 0.44f), CornerRadius(w * 0.06f), style = Stroke(s))
                if (!isSil) {
                    drawRoundRect(sub.copy(alpha = 0.35f), Offset(w * 0.37f, h * 0.37f), Size(w * 0.26f, h * 0.26f), CornerRadius(w * 0.04f))
                }
            }
            else -> { // complete_index — 全集孤品四芒星印
                drawCircle(main, r * 0.58f, c, style = Stroke(s * 0.8f))
                drawSpark4(c, r * 0.48f, main)
                if (!isSil) {
                    rotate(45f) {
                        drawSpark4(c, r * 0.28f, sub)
                    }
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
