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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 统一几何矢量图标集：避免用 emoji 充当结构性图标，亮暗模式均保持清晰锐利。
 */

@Composable
fun CoinGlyph(modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color = RewardColors.gold()) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = tint, radius = r * 0.92f, center = c)
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = r * 0.68f,
            center = c,
            style = Stroke(width = r * 0.14f),
        )
        // 内嵌菱星
        val star = Path().apply {
            moveTo(c.x, c.y - r * 0.36f)
            lineTo(c.x + r * 0.24f, c.y)
            lineTo(c.x, c.y + r * 0.36f)
            lineTo(c.x - r * 0.24f, c.y)
            close()
        }
        drawPath(star, Color.White.copy(alpha = 0.92f))
    }
}

@Composable
fun FlameGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    lit: Boolean = true,
    tint: Color = RewardColors.flame(),
    mutedTint: Color = Color(0xFF94A39D),
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val outer = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            cubicTo(w * 0.72f, h * 0.28f, w * 0.88f, h * 0.44f, w * 0.82f, h * 0.68f)
            cubicTo(w * 0.78f, h * 0.86f, w * 0.64f, h * 0.94f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.34f, h * 0.94f, w * 0.20f, h * 0.84f, w * 0.18f, h * 0.66f)
            cubicTo(w * 0.16f, h * 0.48f, w * 0.32f, h * 0.38f, w * 0.35f, h * 0.24f)
            cubicTo(w * 0.40f, h * 0.34f, w * 0.46f, h * 0.28f, w * 0.50f, h * 0.08f)
            close()
        }
        if (lit) {
            drawPath(outer, tint)
            val inner = Path().apply {
                moveTo(w * 0.50f, h * 0.44f)
                cubicTo(w * 0.64f, h * 0.56f, w * 0.66f, h * 0.74f, w * 0.50f, h * 0.86f)
                cubicTo(w * 0.36f, h * 0.76f, w * 0.36f, h * 0.56f, w * 0.50f, h * 0.44f)
                close()
            }
            drawPath(inner, Color(0xFFFFE599))
        } else {
            drawPath(outer, mutedTint, style = Stroke(width = w * 0.09f, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun TicketGlyph(modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.08f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        )
        drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(w * 0.08f, h * 0.5f))
        drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.09f, center = Offset(w * 0.92f, h * 0.5f))
        drawLine(
            Color.White.copy(alpha = 0.85f),
            Offset(w * 0.64f, h * 0.30f),
            Offset(w * 0.64f, h * 0.70f),
            strokeWidth = s,
            cap = StrokeCap.Round,
        )
        drawStar4(Offset(w * 0.38f, h * 0.5f), w * 0.13f, Color.White)
    }
}

@Composable
fun BoltGlyph(modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.58f, h * 0.06f)
            lineTo(w * 0.20f, h * 0.56f)
            lineTo(w * 0.48f, h * 0.56f)
            lineTo(w * 0.42f, h * 0.94f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(p, tint)
    }
}

@Composable
fun ShieldGlyph(modifier: Modifier = Modifier, size: Dp = 18.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.08f)
            lineTo(w * 0.84f, h * 0.22f)
            lineTo(w * 0.80f, h * 0.56f)
            cubicTo(w * 0.76f, h * 0.76f, w * 0.62f, h * 0.88f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.38f, h * 0.88f, w * 0.24f, h * 0.76f, w * 0.20f, h * 0.56f)
            lineTo(w * 0.16f, h * 0.22f)
            close()
        }
        drawPath(p, tint)
        drawLine(
            Color.White.copy(alpha = 0.9f),
            Offset(w * 0.36f, h * 0.50f),
            Offset(w * 0.46f, h * 0.62f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round,
        )
        drawLine(
            Color.White.copy(alpha = 0.9f),
            Offset(w * 0.46f, h * 0.62f),
            Offset(w * 0.66f, h * 0.38f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun RewardNavGlyph(modifier: Modifier = Modifier, size: Dp = 24.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.08f
        // 奖杯杯身
        val cup = Path().apply {
            moveTo(w * 0.26f, h * 0.16f)
            lineTo(w * 0.74f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.48f)
            cubicTo(w * 0.66f, h * 0.62f, w * 0.58f, h * 0.68f, w * 0.50f, h * 0.68f)
            cubicTo(w * 0.42f, h * 0.68f, w * 0.34f, h * 0.62f, w * 0.32f, h * 0.48f)
            close()
        }
        drawPath(cup, tint)
        // 把手
        drawArc(
            color = tint, startAngle = 90f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.22f), size = Size(w * 0.24f, h * 0.24f),
            style = Stroke(width = s, cap = StrokeCap.Round),
        )
        drawArc(
            color = tint, startAngle = -90f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.64f, h * 0.22f), size = Size(w * 0.24f, h * 0.24f),
            style = Stroke(width = s, cap = StrokeCap.Round),
        )
        // 底座
        drawLine(tint, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.84f), strokeWidth = s)
        drawLine(tint, Offset(w * 0.32f, h * 0.86f), Offset(w * 0.68f, h * 0.86f), strokeWidth = s, cap = StrokeCap.Round)
    }
}

@Composable
fun ChestGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    tier: Int,
    unlocked: Boolean,
    claimed: Boolean,
) {
    val bodyColor = when {
        claimed -> Color(0xFF9AA5A0)
        tier == 1 -> Color(0xFFB56E3B)
        tier == 2 -> Color(0xFF6A8499)
        tier == 3 -> Color(0xFFD99416)
        else -> Color(0xFF3E8EED)
    }
    val lidColor = when {
        claimed -> Color(0xFFB2BBB7)
        tier == 1 -> Color(0xFFC98552)
        tier == 2 -> Color(0xFF8AA4B8)
        tier == 3 -> Color(0xFFF2B330)
        else -> Color(0xFF6DB2FF)
    }
    val trimColor = if (claimed) Color(0xFF7D8883) else Color(0xFFFFF3C4)

    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val alpha = if (unlocked || claimed) 1f else 0.5f

        if (unlocked && !claimed) {
            drawCircle(
                color = lidColor.copy(alpha = 0.24f),
                radius = w * 0.48f,
                center = Offset(w * 0.5f, h * 0.5f),
            )
        }
        // 箱身
        drawRoundRect(
            color = bodyColor.copy(alpha = alpha),
            topLeft = Offset(w * 0.14f, h * 0.44f),
            size = Size(w * 0.72f, h * 0.42f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        // 箱盖（打开态略微抬起）
        val lidTop = if (claimed) h * 0.16f else h * 0.24f
        drawRoundRect(
            color = lidColor.copy(alpha = alpha),
            topLeft = Offset(w * 0.12f, lidTop),
            size = Size(w * 0.76f, h * 0.24f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        )
        // 金属包边与锁扣
        drawLine(
            color = trimColor.copy(alpha = alpha * 0.9f),
            start = Offset(w * 0.12f, h * 0.46f),
            end = Offset(w * 0.88f, h * 0.46f),
            strokeWidth = h * 0.055f,
        )
        drawRoundRect(
            color = trimColor.copy(alpha = alpha),
            topLeft = Offset(w * 0.42f, h * 0.39f),
            size = Size(w * 0.16f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        if (tier == 4 && !claimed) {
            drawStar4(Offset(w * 0.50f, h * 0.68f), w * 0.09f, Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
fun GiftBoxGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    boxColor: Color,
    ribbonColor: Color,
) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // 蝴蝶结
        drawOval(
            color = ribbonColor,
            topLeft = Offset(w * 0.28f, h * 0.08f),
            size = Size(w * 0.24f, h * 0.16f),
            style = Stroke(width = w * 0.07f),
        )
        drawOval(
            color = ribbonColor,
            topLeft = Offset(w * 0.48f, h * 0.08f),
            size = Size(w * 0.24f, h * 0.16f),
            style = Stroke(width = w * 0.07f),
        )
        // 盒盖
        drawRoundRect(
            color = boxColor,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.18f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        // 盒身
        drawRoundRect(
            color = boxColor.copy(alpha = 0.88f),
            topLeft = Offset(w * 0.17f, h * 0.39f),
            size = Size(w * 0.66f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        )
        // 竖向丝带
        drawRect(
            color = ribbonColor,
            topLeft = Offset(w * 0.44f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.67f),
        )
        // 横向丝带
        drawRect(
            color = ribbonColor.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.17f, h * 0.56f),
            size = Size(w * 0.66f, h * 0.10f),
        )
    }
}

@Composable
fun SemanticBadgeGlyph(key: String, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = w * 0.09f
        when (key) {
            "phone" -> {
                drawRoundRect(tint, Offset(w * 0.28f, h * 0.10f), Size(w * 0.44f, h * 0.80f), CornerRadius(w * 0.09f), style = Stroke(s))
                drawCircle(tint, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.78f))
            }
            "game" -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.44f), CornerRadius(w * 0.18f), style = Stroke(s))
                drawLine(tint, Offset(w * 0.26f, h * 0.50f), Offset(w * 0.40f, h * 0.50f), s, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.33f, h * 0.43f), Offset(w * 0.33f, h * 0.57f), s, cap = StrokeCap.Round)
                drawCircle(tint, w * 0.05f, Offset(w * 0.66f, h * 0.45f))
                drawCircle(tint, w * 0.05f, Offset(w * 0.74f, h * 0.55f))
            }
            "film" -> {
                drawRoundRect(tint, Offset(w * 0.12f, h * 0.20f), Size(w * 0.76f, h * 0.60f), CornerRadius(w * 0.09f), style = Stroke(s))
                val tri = Path().apply {
                    moveTo(w * 0.42f, h * 0.36f)
                    lineTo(w * 0.66f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.64f)
                    close()
                }
                drawPath(tri, tint)
            }
            "coffee" -> {
                drawRoundRect(tint, Offset(w * 0.20f, h * 0.34f), Size(w * 0.50f, h * 0.44f), CornerRadius(w * 0.08f), style = Stroke(s))
                drawArc(tint, -90f, 180f, false, Offset(w * 0.62f, h * 0.42f), Size(w * 0.20f, h * 0.22f), style = Stroke(s))
                drawLine(tint, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.34f, h * 0.26f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.52f, h * 0.14f), Offset(w * 0.52f, h * 0.26f), s, StrokeCap.Round)
            }
            "sleep", "moon" -> {
                val p = Path().apply {
                    moveTo(w * 0.66f, h * 0.14f)
                    cubicTo(w * 0.34f, h * 0.16f, w * 0.18f, h * 0.44f, w * 0.28f, h * 0.70f)
                    cubicTo(w * 0.38f, h * 0.90f, w * 0.68f, h * 0.94f, w * 0.84f, h * 0.74f)
                    cubicTo(w * 0.58f, h * 0.78f, w * 0.40f, h * 0.62f, w * 0.42f, h * 0.40f)
                    cubicTo(w * 0.44f, h * 0.26f, w * 0.54f, h * 0.18f, w * 0.66f, h * 0.14f)
                    close()
                }
                drawPath(p, tint)
            }
            "sun" -> {
                drawCircle(tint, w * 0.20f, Offset(w * 0.5f, h * 0.5f))
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4.0
                    val x1 = (w * 0.5f + kotlin.math.cos(a) * w * 0.30f).toFloat()
                    val y1 = (h * 0.5f + kotlin.math.sin(a) * h * 0.30f).toFloat()
                    val x2 = (w * 0.5f + kotlin.math.cos(a) * w * 0.43f).toFloat()
                    val y2 = (h * 0.5f + kotlin.math.sin(a) * h * 0.43f).toFloat()
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), s * 0.9f, StrokeCap.Round)
                }
            }
            "seed" -> {
                drawLine(tint, Offset(w * 0.50f, h * 0.88f), Offset(w * 0.50f, h * 0.44f), s, StrokeCap.Round)
                val leafL = Path().apply {
                    moveTo(w * 0.50f, h * 0.54f)
                    cubicTo(w * 0.20f, h * 0.52f, w * 0.16f, h * 0.26f, w * 0.36f, h * 0.22f)
                    cubicTo(w * 0.48f, h * 0.28f, w * 0.50f, h * 0.42f, w * 0.50f, h * 0.54f)
                }
                val leafR = Path().apply {
                    moveTo(w * 0.50f, h * 0.46f)
                    cubicTo(w * 0.78f, h * 0.44f, w * 0.84f, h * 0.20f, w * 0.64f, h * 0.18f)
                    cubicTo(w * 0.52f, h * 0.24f, w * 0.50f, h * 0.36f, w * 0.50f, h * 0.46f)
                }
                drawPath(leafL, tint)
                drawPath(leafR, tint.copy(alpha = 0.78f))
            }
            "book" -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.16f), Size(w * 0.64f, h * 0.68f), CornerRadius(w * 0.08f), style = Stroke(s))
                drawLine(tint, Offset(w * 0.34f, h * 0.16f), Offset(w * 0.34f, h * 0.84f), s * 0.9f)
                drawLine(tint, Offset(w * 0.44f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), s * 0.8f, StrokeCap.Round)
            }
            "tomato" -> {
                drawCircle(tint, w * 0.34f, Offset(w * 0.50f, h * 0.56f))
                drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.30f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.36f, h * 0.26f), Offset(w * 0.64f, h * 0.26f), s * 0.8f, StrokeCap.Round)
            }
            "wave" -> {
                val p = Path().apply {
                    moveTo(w * 0.12f, h * 0.54f)
                    cubicTo(w * 0.26f, h * 0.28f, w * 0.40f, h * 0.28f, w * 0.50f, h * 0.54f)
                    cubicTo(w * 0.60f, h * 0.80f, w * 0.74f, h * 0.80f, w * 0.88f, h * 0.54f)
                }
                drawPath(p, tint, style = Stroke(s * 1.1f, cap = StrokeCap.Round))
            }
            "bolt" -> {
                val p = Path().apply {
                    moveTo(w * 0.58f, h * 0.08f); lineTo(w * 0.22f, h * 0.56f)
                    lineTo(w * 0.48f, h * 0.56f); lineTo(w * 0.42f, h * 0.92f)
                    lineTo(w * 0.78f, h * 0.44f); lineTo(w * 0.52f, h * 0.44f); close()
                }
                drawPath(p, tint)
            }
            "flame" -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f)
                    cubicTo(w * 0.78f, h * 0.38f, w * 0.84f, h * 0.74f, w * 0.50f, h * 0.90f)
                    cubicTo(w * 0.16f, h * 0.74f, w * 0.22f, h * 0.38f, w * 0.50f, h * 0.10f)
                    close()
                }
                drawPath(p, tint)
            }
            "sparkle", "lantern" -> drawStar4(Offset(w * 0.5f, h * 0.5f), w * 0.40f, tint)
            "crown" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.20f, h * 0.30f)
                    lineTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.80f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.74f)
                    close()
                }
                drawPath(p, tint)
            }
            "hourglass" -> {
                drawLine(tint, Offset(w * 0.24f, h * 0.16f), Offset(w * 0.76f, h * 0.16f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.24f, h * 0.84f), Offset(w * 0.76f, h * 0.84f), s, StrokeCap.Round)
                val p = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f); lineTo(w * 0.72f, h * 0.18f)
                    lineTo(w * 0.50f, h * 0.50f); lineTo(w * 0.72f, h * 0.82f)
                    lineTo(w * 0.28f, h * 0.82f); lineTo(w * 0.50f, h * 0.50f); close()
                }
                drawPath(p, tint, style = Stroke(s * 0.85f, join = StrokeJoin.Round))
            }
            "trophy" -> {
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.18f); lineTo(w * 0.74f, h * 0.18f)
                    lineTo(w * 0.66f, h * 0.54f); lineTo(w * 0.34f, h * 0.54f); close()
                }
                drawPath(p, tint)
                drawLine(tint, Offset(w * 0.50f, h * 0.54f), Offset(w * 0.50f, h * 0.82f), s)
                drawLine(tint, Offset(w * 0.32f, h * 0.82f), Offset(w * 0.68f, h * 0.82f), s, StrokeCap.Round)
            }
            "gem" -> {
                val p = Path().apply {
                    moveTo(w * 0.30f, h * 0.20f); lineTo(w * 0.70f, h * 0.20f)
                    lineTo(w * 0.88f, h * 0.42f); lineTo(w * 0.50f, h * 0.86f)
                    lineTo(w * 0.12f, h * 0.42f); close()
                }
                drawPath(p, tint)
            }
            "tag" -> {
                val p = Path().apply {
                    moveTo(w * 0.16f, h * 0.48f); lineTo(w * 0.48f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.16f); lineTo(w * 0.84f, h * 0.52f)
                    lineTo(w * 0.52f, h * 0.84f); close()
                }
                drawPath(p, tint, style = Stroke(s, join = StrokeJoin.Round))
                drawCircle(tint, w * 0.06f, Offset(w * 0.66f, h * 0.34f))
            }
            "shield" -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f); lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.78f, h * 0.60f); lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.22f, h * 0.60f); lineTo(w * 0.16f, h * 0.24f); close()
                }
                drawPath(p, tint, style = Stroke(s, join = StrokeJoin.Round))
            }
            "check" -> {
                drawCircle(tint, w * 0.38f, Offset(w * 0.5f, h * 0.5f), style = Stroke(s))
                drawLine(tint, Offset(w * 0.32f, h * 0.52f), Offset(w * 0.46f, h * 0.66f), s, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.46f, h * 0.66f), Offset(w * 0.70f, h * 0.36f), s, StrokeCap.Round)
            }
            else -> {
                drawRoundRect(tint, Offset(w * 0.18f, h * 0.38f), Size(w * 0.64f, h * 0.46f), CornerRadius(w * 0.08f))
                drawRoundRect(tint.copy(alpha = 0.75f), Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.14f), CornerRadius(w * 0.06f))
            }
        }
    }
}

private fun DrawScope.drawStar4(center: Offset, radius: Float, color: Color) {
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
