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
import com.dsh.studyclock.data.Rarity

/**
 * 20 件书桌盲盒收藏品的定制矢量插画。
 * 未解锁态用低饱和轮廓占位，保持收藏悬念感。
 */
@Composable
fun CollectibleArt(
    id: String,
    rarity: Rarity,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    locked: Boolean = false,
) {
    val accent = if (locked) Color(0xFF9AA5A0).copy(alpha = 0.45f) else RewardColors.rarityAccent(rarity)
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = (w * 0.065f).coerceAtLeast(1.5f)
        if (locked) {
            drawCircle(accent.copy(alpha = 0.25f), w * 0.34f, Offset(w * 0.5f, h * 0.5f))
            // 简洁问号剪影
            drawArc(
                accent, startAngle = 190f, sweepAngle = 210f, useCenter = false,
                topLeft = Offset(w * 0.36f, h * 0.26f), size = Size(w * 0.28f, h * 0.26f),
                style = Stroke(s * 1.15f, cap = StrokeCap.Round),
            )
            drawLine(accent, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.62f), s * 1.15f, StrokeCap.Round)
            drawCircle(accent, s * 0.68f, Offset(w * 0.50f, h * 0.74f))
            return@Canvas
        }

        when (id) {
            "pencil" -> rotate(-40f) {
                drawRoundRect(Color(0xFFE9B949), Offset(w * 0.22f, h * 0.40f), Size(w * 0.48f, h * 0.20f), CornerRadius(w * 0.03f))
                drawRect(Color(0xFFE8908A), Offset(w * 0.14f, h * 0.40f), Size(w * 0.10f, h * 0.20f))
                val tip = Path().apply {
                    moveTo(w * 0.70f, h * 0.40f); lineTo(w * 0.88f, h * 0.50f); lineTo(w * 0.70f, h * 0.60f); close()
                }
                drawPath(tip, Color(0xFFF3DEC0))
                val lead = Path().apply {
                    moveTo(w * 0.81f, h * 0.46f); lineTo(w * 0.88f, h * 0.50f); lineTo(w * 0.81f, h * 0.54f); close()
                }
                drawPath(lead, Color(0xFF334155))
            }
            "sticky" -> {
                drawRoundRect(Color(0xFFFFE57F), Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.64f), CornerRadius(w * 0.06f))
                val fold = Path().apply {
                    moveTo(w * 0.62f, h * 0.82f); lineTo(w * 0.80f, h * 0.64f); lineTo(w * 0.62f, h * 0.64f); close()
                }
                drawPath(fold, Color(0xFFF5C33B))
                drawLine(Color(0xFF7A6300).copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.38f), Offset(w * 0.68f, h * 0.38f), s * 0.7f, StrokeCap.Round)
                drawLine(Color(0xFF7A6300).copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.52f), Offset(w * 0.58f, h * 0.52f), s * 0.7f, StrokeCap.Round)
            }
            "ruler" -> rotate(-32f) {
                drawRoundRect(Color(0xFF90CAF9).copy(alpha = 0.85f), Offset(w * 0.12f, h * 0.36f), Size(w * 0.76f, h * 0.28f), CornerRadius(w * 0.05f))
                for (i in 1..6) {
                    val x = w * (0.14f + i * 0.105f)
                    val len = if (i % 2 == 0) h * 0.12f else h * 0.08f
                    drawLine(Color(0xFF1E5A8A), Offset(x, h * 0.36f), Offset(x, h * 0.36f + len), s * 0.55f, StrokeCap.Round)
                }
            }
            "thermos" -> {
                drawRoundRect(Color(0xFF5FA896), Offset(w * 0.32f, h * 0.26f), Size(w * 0.36f, h * 0.60f), CornerRadius(w * 0.08f))
                drawRoundRect(Color(0xFF2D5E53), Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.15f), CornerRadius(w * 0.05f))
                drawRect(Color.White.copy(alpha = 0.35f), Offset(w * 0.38f, h * 0.34f), Size(w * 0.06f, h * 0.42f))
            }
            "highlighter" -> rotate(-35f) {
                drawRoundRect(Color(0xFF5BD9BE), Offset(w * 0.22f, h * 0.38f), Size(w * 0.46f, h * 0.24f), CornerRadius(w * 0.05f))
                drawRoundRect(Color(0xFF0E7C66), Offset(w * 0.12f, h * 0.39f), Size(w * 0.14f, h * 0.22f), CornerRadius(w * 0.04f))
                val nib = Path().apply {
                    moveTo(w * 0.68f, h * 0.42f); lineTo(w * 0.84f, h * 0.38f)
                    lineTo(w * 0.84f, h * 0.56f); lineTo(w * 0.68f, h * 0.58f); close()
                }
                drawPath(nib, Color(0xFF00C49A))
            }
            "eraser" -> rotate(-20f) {
                drawRoundRect(Color(0xFFF5F7F6), Offset(w * 0.20f, h * 0.32f), Size(w * 0.60f, h * 0.36f), CornerRadius(w * 0.06f))
                drawRoundRect(Color(0xFF3B7BC4), Offset(w * 0.20f, h * 0.32f), Size(w * 0.30f, h * 0.36f), CornerRadius(w * 0.06f))
                drawRoundRect(Color(0xFF94A3B8), Offset(w * 0.20f, h * 0.32f), Size(w * 0.60f, h * 0.36f), CornerRadius(w * 0.06f), style = Stroke(s * 0.6f))
            }
            "clip" -> {
                val trap = Path().apply {
                    moveTo(w * 0.22f, h * 0.78f); lineTo(w * 0.34f, h * 0.40f)
                    lineTo(w * 0.66f, h * 0.40f); lineTo(w * 0.78f, h * 0.78f); close()
                }
                drawPath(trap, Color(0xFF475569))
                drawArc(Color(0xFF94A3B8), 180f, 180f, false, Offset(w * 0.34f, h * 0.16f), Size(w * 0.32f, h * 0.40f), style = Stroke(s * 0.85f))
                drawLine(Color.White.copy(alpha = 0.4f), Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.72f), s * 0.6f)
            }
            "coffee" -> {
                drawRoundRect(Color(0xFFEFEBE9), Offset(w * 0.22f, h * 0.36f), Size(w * 0.46f, h * 0.46f), CornerRadius(w * 0.08f))
                drawRect(Color(0xFF6D4C41), Offset(w * 0.26f, h * 0.42f), Size(w * 0.38f, h * 0.14f))
                drawArc(Color(0xFFD7CCC8), -90f, 180f, false, Offset(w * 0.62f, h * 0.44f), Size(w * 0.20f, h * 0.24f), style = Stroke(s * 1.1f))
                drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.36f, h * 0.18f), Offset(w * 0.40f, h * 0.28f), s * 0.7f, StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.52f, h * 0.14f), Offset(w * 0.48f, h * 0.28f), s * 0.7f, StrokeCap.Round)
            }
            "mech_pencil" -> rotate(-42f) {
                drawRoundRect(Color(0xFF3B82F6), Offset(w * 0.20f, h * 0.43f), Size(w * 0.52f, h * 0.14f), CornerRadius(w * 0.03f))
                drawRect(Color(0xFFCBD5E1), Offset(w * 0.10f, h * 0.45f), Size(w * 0.10f, h * 0.10f))
                drawLine(Color(0xFF94A3B8), Offset(w * 0.24f, h * 0.38f), Offset(w * 0.42f, h * 0.38f), s * 0.7f, StrokeCap.Round)
                val tip = Path().apply {
                    moveTo(w * 0.72f, h * 0.43f); lineTo(w * 0.88f, h * 0.50f); lineTo(w * 0.72f, h * 0.57f); close()
                }
                drawPath(tip, Color(0xFFCBD5E1))
                drawLine(Color(0xFF1E293B), Offset(w * 0.86f, h * 0.50f), Offset(w * 0.94f, h * 0.50f), s * 0.5f, StrokeCap.Round)
            }
            "desk_lamp" -> {
                val glow = Path().apply {
                    moveTo(w * 0.36f, h * 0.38f); lineTo(w * 0.68f, h * 0.38f)
                    lineTo(w * 0.82f, h * 0.82f); lineTo(w * 0.24f, h * 0.82f); close()
                }
                drawPath(glow, Color(0xFFFDE68A).copy(alpha = 0.55f))
                drawLine(Color(0xFF334155), Offset(w * 0.28f, h * 0.80f), Offset(w * 0.34f, h * 0.52f), s * 1.1f, StrokeCap.Round)
                drawLine(Color(0xFF334155), Offset(w * 0.34f, h * 0.52f), Offset(w * 0.50f, h * 0.26f), s * 1.1f, StrokeCap.Round)
                val shade = Path().apply {
                    moveTo(w * 0.34f, h * 0.40f); lineTo(w * 0.46f, h * 0.20f)
                    lineTo(w * 0.62f, h * 0.24f); lineTo(w * 0.72f, h * 0.40f); close()
                }
                drawPath(shade, Color(0xFF1E6B7B))
                drawRoundRect(Color(0xFF334155), Offset(w * 0.18f, h * 0.78f), Size(w * 0.38f, h * 0.10f), CornerRadius(w * 0.04f))
            }
            "hourglass" -> {
                drawRoundRect(Color(0xFF8D6E63), Offset(w * 0.22f, h * 0.12f), Size(w * 0.56f, h * 0.08f), CornerRadius(w * 0.03f))
                drawRoundRect(Color(0xFF8D6E63), Offset(w * 0.22f, h * 0.80f), Size(w * 0.56f, h * 0.08f), CornerRadius(w * 0.03f))
                val glass = Path().apply {
                    moveTo(w * 0.28f, h * 0.20f); lineTo(w * 0.72f, h * 0.20f)
                    lineTo(w * 0.54f, h * 0.50f); lineTo(w * 0.72f, h * 0.80f)
                    lineTo(w * 0.28f, h * 0.80f); lineTo(w * 0.46f, h * 0.50f); close()
                }
                drawPath(glass, Color(0xFFE0F2FE).copy(alpha = 0.85f))
                drawPath(glass, Color(0xFF60A5FA), style = Stroke(s * 0.6f))
                val sand = Path().apply {
                    moveTo(w * 0.34f, h * 0.78f); lineTo(w * 0.50f, h * 0.62f); lineTo(w * 0.66f, h * 0.78f); close()
                }
                drawPath(sand, Color(0xFFF59E0B))
            }
            "cat_weight" -> {
                // 猫耳朵
                drawPath(Path().apply {
                    moveTo(w * 0.26f, h * 0.42f); lineTo(w * 0.30f, h * 0.18f); lineTo(w * 0.46f, h * 0.32f); close()
                }, Color(0xFF475569))
                drawPath(Path().apply {
                    moveTo(w * 0.74f, h * 0.42f); lineTo(w * 0.70f, h * 0.18f); lineTo(w * 0.54f, h * 0.32f); close()
                }, Color(0xFF475569))
                drawOval(Color(0xFF64748B), Offset(w * 0.20f, h * 0.28f), Size(w * 0.60f, h * 0.52f))
                // 眯眯眼
                drawArc(Color.White, 190f, 160f, false, Offset(w * 0.32f, h * 0.48f), Size(w * 0.12f, h * 0.08f), style = Stroke(s * 0.75f, cap = StrokeCap.Round))
                drawArc(Color.White, 190f, 160f, false, Offset(w * 0.56f, h * 0.48f), Size(w * 0.12f, h * 0.08f), style = Stroke(s * 0.75f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFCA5A5), w * 0.04f, Offset(w * 0.50f, h * 0.60f))
            }
            "headphones" -> {
                drawArc(Color(0xFF334155), 180f, 180f, false, Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.58f), style = Stroke(s * 1.4f, cap = StrokeCap.Round))
                drawRoundRect(accent, Offset(w * 0.14f, h * 0.46f), Size(w * 0.16f, h * 0.34f), CornerRadius(w * 0.07f))
                drawRoundRect(accent, Offset(w * 0.70f, h * 0.46f), Size(w * 0.16f, h * 0.34f), CornerRadius(w * 0.07f))
            }
            "typewriter" -> {
                drawRoundRect(Color(0xFFDDD6FE), Offset(w * 0.28f, h * 0.14f), Size(w * 0.44f, h * 0.28f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF5B21B6), Offset(w * 0.14f, h * 0.40f), Size(w * 0.72f, h * 0.44f), CornerRadius(w * 0.08f))
                for (r in 0..1) for (c in 0..3) {
                    drawCircle(Color(0xFFF5F3FF), w * 0.045f, Offset(w * (0.28f + c * 0.145f), h * (0.56f + r * 0.14f)))
                }
            }
            "pcb" -> {
                drawRoundRect(Color(0xFF065F46), Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(w * 0.08f))
                drawLine(Color(0xFF34D399), Offset(w * 0.24f, h * 0.34f), Offset(w * 0.52f, h * 0.34f), s * 0.7f)
                drawLine(Color(0xFF34D399), Offset(w * 0.52f, h * 0.34f), Offset(w * 0.66f, h * 0.48f), s * 0.7f)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.26f, h * 0.64f), Offset(w * 0.74f, h * 0.64f), s * 0.7f)
                drawRoundRect(Color(0xFF1F2937), Offset(w * 0.36f, h * 0.38f), Size(w * 0.28f, h * 0.24f), CornerRadius(w * 0.03f))
                drawCircle(Color(0xFFFBBF24), w * 0.05f, Offset(w * 0.24f, h * 0.34f))
                drawCircle(Color(0xFFFBBF24), w * 0.05f, Offset(w * 0.74f, h * 0.64f))
            }
            "globe" -> {
                drawCircle(Color(0xFF4C1D95), w * 0.30f, Offset(w * 0.50f, h * 0.44f))
                drawOval(Color(0xFFC4B5FD), Offset(w * 0.20f, h * 0.38f), Size(w * 0.60f, h * 0.12f), style = Stroke(s * 0.6f))
                drawOval(Color(0xFFC4B5FD), Offset(w * 0.40f, h * 0.14f), Size(w * 0.20f, h * 0.60f), style = Stroke(s * 0.6f))
                drawLine(Color(0xFFA78BFA), Offset(w * 0.50f, h * 0.74f), Offset(w * 0.50f, h * 0.86f), s)
                drawLine(Color(0xFFA78BFA), Offset(w * 0.30f, h * 0.86f), Offset(w * 0.70f, h * 0.86f), s, StrokeCap.Round)
            }
            "gold_pen" -> rotate(-42f) {
                val body = Path().apply {
                    moveTo(w * 0.14f, h * 0.44f); lineTo(w * 0.66f, h * 0.40f)
                    lineTo(w * 0.66f, h * 0.60f); lineTo(w * 0.14f, h * 0.56f); close()
                }
                drawPath(body, Color(0xFF5B21B6))
                val nib = Path().apply {
                    moveTo(w * 0.66f, h * 0.41f); lineTo(w * 0.90f, h * 0.50f); lineTo(w * 0.66f, h * 0.59f); close()
                }
                drawPath(nib, Color(0xFFF59E0B))
                drawLine(Color(0xFF78350F), Offset(w * 0.68f, h * 0.50f), Offset(w * 0.86f, h * 0.50f), s * 0.55f)
            }
            "star_glass" -> {
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.22f), w * 0.44f, Offset(w * 0.5f, h * 0.5f))
                drawRoundRect(Color(0xFFB45309), Offset(w * 0.20f, h * 0.12f), Size(w * 0.60f, h * 0.08f), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFFB45309), Offset(w * 0.20f, h * 0.80f), Size(w * 0.60f, h * 0.08f), CornerRadius(w * 0.04f))
                val p = Path().apply {
                    moveTo(w * 0.26f, h * 0.20f); lineTo(w * 0.74f, h * 0.20f)
                    lineTo(w * 0.50f, h * 0.50f); lineTo(w * 0.74f, h * 0.80f)
                    lineTo(w * 0.26f, h * 0.80f); lineTo(w * 0.50f, h * 0.50f); close()
                }
                drawPath(p, Color(0xFF1E1B4B))
                drawPath(p, Color(0xFFFBBF24), style = Stroke(s * 0.75f, join = StrokeJoin.Round))
                drawMiniStar(Offset(w * 0.50f, h * 0.34f), w * 0.07f, Color(0xFFFDE68A))
                drawMiniStar(Offset(w * 0.44f, h * 0.68f), w * 0.055f, Color(0xFFFDE68A))
                drawMiniStar(Offset(w * 0.58f, h * 0.72f), w * 0.05f, Color(0xFFC4B5FD))
            }
            "prism" -> {
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.22f), w * 0.44f, Offset(w * 0.5f, h * 0.5f))
                // 彩虹折射光束
                drawLine(Color(0xFFEF4444), Offset(w * 0.60f, h * 0.46f), Offset(w * 0.90f, h * 0.36f), s * 0.65f, StrokeCap.Round)
                drawLine(Color(0xFF10B981), Offset(w * 0.62f, h * 0.54f), Offset(w * 0.92f, h * 0.54f), s * 0.65f, StrokeCap.Round)
                drawLine(Color(0xFF3B82F6), Offset(w * 0.60f, h * 0.62f), Offset(w * 0.90f, h * 0.72f), s * 0.65f, StrokeCap.Round)
                val tri = Path().apply {
                    moveTo(w * 0.46f, h * 0.14f); lineTo(w * 0.74f, h * 0.78f); lineTo(w * 0.18f, h * 0.78f); close()
                }
                drawPath(tri, Color(0xFFFEF3C7))
                drawPath(tri, Color(0xFFD97706), style = Stroke(s * 0.8f, join = StrokeJoin.Round))
            }
            else -> { // cat_shelf
                drawCircle(Color(0xFFFBBF24).copy(alpha = 0.22f), w * 0.44f, Offset(w * 0.5f, h * 0.5f))
                drawRoundRect(Color(0xFF92400E), Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.64f), CornerRadius(w * 0.06f))
                drawRect(Color(0xFF451A03), Offset(w * 0.22f, h * 0.30f), Size(w * 0.56f, h * 0.20f))
                drawRect(Color(0xFF451A03), Offset(w * 0.22f, h * 0.58f), Size(w * 0.56f, h * 0.20f))
                drawRect(Color(0xFF0E7C66), Offset(w * 0.25f, h * 0.34f), Size(w * 0.08f, h * 0.16f))
                drawRect(Color(0xFFD97706), Offset(w * 0.35f, h * 0.36f), Size(w * 0.08f, h * 0.14f))
                drawRect(Color(0xFF7C3AED), Offset(w * 0.28f, h * 0.62f), Size(w * 0.10f, h * 0.16f))
                // 书架顶的小金猫
                drawOval(Color(0xFFFBBF24), Offset(w * 0.44f, h * 0.10f), Size(w * 0.24f, h * 0.14f))
                drawPath(Path().apply {
                    moveTo(w * 0.46f, h * 0.14f); lineTo(w * 0.48f, h * 0.05f); lineTo(w * 0.53f, h * 0.11f); close()
                }, Color(0xFFFBBF24))
                drawPath(Path().apply {
                    moveTo(w * 0.66f, h * 0.14f); lineTo(w * 0.64f, h * 0.05f); lineTo(w * 0.59f, h * 0.11f); close()
                }, Color(0xFFFBBF24))
            }
        }
    }
}

private fun DrawScope.drawMiniStar(center: Offset, radius: Float, color: Color) {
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
