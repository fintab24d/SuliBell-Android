package com.sulibell.app.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class HexMood {
    WAVE,
    READ,
    WRITE,
    RADIO,
    SOON,
    THINK,
    SLEEP
}

private val OutlineNavy = Color(0xFF2A3348)
private val FurWhite = Color(0xFFFFFFFF)
private val BellyIce = Color(0xFFE4ECFF)
private val EarPink = Color(0xFFFF6FA8)
private val NosePink = Color(0xFFFF5A9C)
private val BlushPink = Color(0xFFFF74AB)
private val EyeCyan = Color(0xFF00E1FF)
private val EyeGreen = Color(0xFF39FF7A)
private val PupilDark = Color(0xFF12172B)
private val GoldBell = Color(0xFFFFB02E)
private val NeonCyan = Color(0xFF2DE2FF)
private val NeonPink = Color(0xFFFF4FC3)
private val NeonGreen = Color(0xFF39FF7A)

/**
 * Hex Cica – a SuliBell 2D vektoros kabalája (drawWithCache alapú, bitképek nélkül).
 */
@Composable
fun HexCicaMascot(
    mood: HexMood,
    size: Dp = 56.dp,
    showBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val scale = this.size.minDimension / 400f
                val badgeBrush = Brush.linearGradient(
                    colors = listOf(NeonCyan, NeonGreen, GoldBell, NeonPink),
                    start = Offset(40f * scale, 40f * scale),
                    end = Offset(360f * scale, 360f * scale)
                )
                val collarBrush = Brush.linearGradient(
                    colors = listOf(NeonCyan, NeonGreen, GoldBell, NeonPink),
                    start = Offset(145f * scale, 220f * scale),
                    end = Offset(255f * scale, 220f * scale)
                )
                val bellOutlineBrush = Brush.linearGradient(
                    colors = listOf(NeonCyan, NeonGreen, GoldBell, NeonPink),
                    start = Offset(180f * scale, 240f * scale),
                    end = Offset(220f * scale, 278f * scale)
                )

                val tailPath = Path().apply {
                    moveTo(244f, 316f)
                    cubicTo(284f, 316f, 312f, 292f, 314f, 252f)
                    cubicTo(315f, 234f, 303f, 222f, 291f, 228f)
                    cubicTo(282f, 233f, 282f, 250f, 284f, 264f)
                    cubicTo(286f, 282f, 272f, 294f, 244f, 296f)
                    close()
                }
                val leftEar = Path().apply {
                    moveTo(126f, 130f)
                    cubicTo(118f, 88f, 128f, 62f, 144f, 62f)
                    cubicTo(158f, 62f, 174f, 86f, 182f, 106f)
                    close()
                }
                val leftInnerEar = Path().apply {
                    moveTo(134f, 118f)
                    cubicTo(130f, 91f, 135f, 76f, 144f, 76f)
                    cubicTo(153f, 76f, 164f, 90f, 169f, 104f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(274f, 130f)
                    cubicTo(282f, 88f, 272f, 62f, 256f, 62f)
                    cubicTo(242f, 62f, 226f, 86f, 218f, 106f)
                    close()
                }
                val rightInnerEar = Path().apply {
                    moveTo(266f, 118f)
                    cubicTo(270f, 91f, 265f, 76f, 256f, 76f)
                    cubicTo(247f, 76f, 236f, 90f, 231f, 104f)
                    close()
                }
                val collarPath = Path().apply {
                    moveTo(150f, 218f)
                    quadraticTo(200f, 234f, 250f, 218f)
                }
                val mouthSmile = Path().apply {
                    moveTo(184f, 181f)
                    quadraticTo(192f, 190f, 200f, 181f)
                    quadraticTo(208f, 190f, 216f, 181f)
                }
                val mouthOpen = Path().apply {
                    moveTo(181f, 180f)
                    quadraticTo(200f, 205f, 219f, 180f)
                    close()
                }

                onDrawBehind {
                    withTransform({ scale(scale, scale, Offset.Zero) }) {
                        if (showBadge) {
                            drawCircle(
                                color = Color(0xFF12172B),
                                radius = 176f,
                                center = Offset(200f, 200f)
                            )
                            drawCircle(
                                brush = badgeBrush,
                                radius = 176f,
                                center = Offset(200f, 200f),
                                style = Stroke(width = 5f)
                            )
                        }

                        // Mood background accents
                        when (mood) {
                            HexMood.WAVE -> {
                                drawSparkle(Offset(74f, 108f), 14f, NeonCyan)
                                drawSparkle(Offset(326f, 115f), 11f, NeonGreen)
                                drawCircle(NeonPink, 5f, Offset(318f, 186f))
                                drawCircle(GoldBell, 4.5f, Offset(80f, 176f))
                            }
                            HexMood.RADIO -> {
                                drawRoundRect(NeonCyan, Offset(58f, 206f), Size(6f, 18f), CornerRadius(3f, 3f))
                                drawRoundRect(NeonGreen, Offset(68f, 196f), Size(6f, 28f), CornerRadius(3f, 3f))
                                drawRoundRect(NeonPink, Offset(78f, 202f), Size(6f, 22f), CornerRadius(3f, 3f))
                                drawMusicNote(Offset(64f, 88f), NeonCyan)
                                drawMusicNote(Offset(326f, 82f), NeonPink)
                            }
                            HexMood.SOON -> {
                                drawSparkle(Offset(86f, 85f), 11f, NeonGreen)
                                drawSparkle(Offset(314f, 85f), 11f, NeonCyan)
                                drawLine(GoldBell, Offset(68f, 120f), Offset(62f, 152f), 5f, StrokeCap.Round)
                                drawLine(NeonPink, Offset(332f, 120f), Offset(338f, 152f), 5f, StrokeCap.Round)
                            }
                            HexMood.THINK -> {
                                drawSparkle(Offset(78f, 102f), 14f, GoldBell)
                                drawSparkle(Offset(324f, 126f), 11f, NeonCyan)
                            }
                            HexMood.SLEEP -> {
                                drawLine(NeonCyan, Offset(282f, 86f), Offset(300f, 86f), 4f, StrokeCap.Round)
                                drawLine(NeonCyan, Offset(300f, 86f), Offset(282f, 104f), 4f, StrokeCap.Round)
                                drawLine(NeonCyan, Offset(282f, 104f), Offset(300f, 104f), 4f, StrokeCap.Round)
                                drawLine(NeonPink, Offset(308f, 60f), Offset(330f, 60f), 4.5f, StrokeCap.Round)
                                drawLine(NeonPink, Offset(330f, 60f), Offset(308f, 82f), 4.5f, StrokeCap.Round)
                                drawLine(NeonPink, Offset(308f, 82f), Offset(330f, 82f), 4.5f, StrokeCap.Round)
                            }
                            else -> Unit
                        }

                        // Tail
                        drawPath(tailPath, FurWhite)
                        drawPath(tailPath, OutlineNavy, style = Stroke(4f, join = StrokeJoin.Round))

                        // Raised arms for WAVE / RADIO / SOON
                        if (mood == HexMood.WAVE) {
                            rotate(-32f, pivot = Offset(146f, 244f)) {
                                drawRaisedArm(left = true)
                            }
                        } else if (mood == HexMood.RADIO || mood == HexMood.SOON) {
                            rotate(-24f, pivot = Offset(146f, 244f)) {
                                drawRaisedArm(left = true)
                            }
                            rotate(24f, pivot = Offset(254f, 244f)) {
                                drawRaisedArm(left = false)
                            }
                        }

                        // Core body + feet (outline then white fill)
                        drawRoundRect(
                            color = OutlineNavy,
                            topLeft = Offset(144f, 212f),
                            size = Size(112f, 122f),
                            cornerRadius = CornerRadius(48f, 48f)
                        )
                        drawRoundRect(
                            color = FurWhite,
                            topLeft = Offset(148f, 216f),
                            size = Size(104f, 114f),
                            cornerRadius = CornerRadius(46f, 46f)
                        )
                        drawOval(BellyIce, Offset(166f, 260f), Size(68f, 60f))

                        // Resting arms
                        if (mood == HexMood.WAVE || mood == HexMood.THINK || mood == HexMood.SLEEP) {
                            drawOval(OutlineNavy, Offset(234f, 236f), Size(38f, 52f))
                            drawOval(FurWhite, Offset(238f, 240f), Size(30f, 44f))
                        }
                        if (mood == HexMood.SLEEP) {
                            drawOval(OutlineNavy, Offset(128f, 236f), Size(38f, 52f))
                            drawOval(FurWhite, Offset(132f, 240f), Size(30f, 44f))
                        }

                        // Feet
                        drawOval(FurWhite, Offset(146f, 317f), Size(44f, 26f))
                        drawOval(OutlineNavy, Offset(146f, 317f), Size(44f, 26f), style = Stroke(3.5f))
                        drawOval(FurWhite, Offset(210f, 317f), Size(44f, 26f))
                        drawOval(OutlineNavy, Offset(210f, 317f), Size(44f, 26f), style = Stroke(3.5f))

                        // Rainbow collar + SuliBell pendant
                        drawPath(collarPath, OutlineNavy, style = Stroke(15f, cap = StrokeCap.Round))
                        drawPath(collarPath, collarBrush, style = Stroke(9f, cap = StrokeCap.Round))
                        drawCircle(Color(0xFF0B0D17), 22f, Offset(200f, 256f))
                        drawCircle(bellOutlineBrush, 22f, Offset(200f, 256f), style = Stroke(3f))
                        // Mini bell glyph inside pendant
                        drawCircle(GoldBell, 7f, Offset(200f, 254f), style = Stroke(2.5f))
                        drawLine(NeonCyan, Offset(190f, 263f), Offset(210f, 263f), 3f, StrokeCap.Round)

                        // Headphones in RADIO mode
                        if (mood == HexMood.RADIO) {
                            drawArc(
                                color = Color(0xFF222A3D),
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(110f, 62f),
                                size = Size(180f, 180f),
                                style = Stroke(18f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = NeonCyan,
                                startAngle = 180f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(114f, 66f),
                                size = Size(172f, 172f),
                                style = Stroke(4.5f, cap = StrokeCap.Round)
                            )
                        }

                        // Ears
                        drawPath(leftEar, FurWhite)
                        drawPath(leftEar, OutlineNavy, style = Stroke(4f, join = StrokeJoin.Round))
                        drawPath(leftInnerEar, EarPink)
                        drawPath(rightEar, FurWhite)
                        drawPath(rightEar, OutlineNavy, style = Stroke(4f, join = StrokeJoin.Round))
                        drawPath(rightInnerEar, EarPink)

                        // Head
                        drawOval(FurWhite, Offset(120f, 84f), Size(160f, 136f))
                        drawOval(OutlineNavy, Offset(120f, 84f), Size(160f, 136f), style = Stroke(4f))

                        if (mood == HexMood.RADIO) {
                            drawRoundRect(Color(0xFF222A3D), Offset(108f, 122f), Size(18f, 62f), CornerRadius(9f, 9f))
                            drawRoundRect(NeonCyan, Offset(96f, 129f), Size(14f, 48f), CornerRadius(6f, 6f))
                            drawRoundRect(Color(0xFF222A3D), Offset(274f, 122f), Size(18f, 62f), CornerRadius(9f, 9f))
                            drawRoundRect(NeonCyan, Offset(290f, 129f), Size(14f, 48f), CornerRadius(6f, 6f))
                        }

                        // Eyes
                        when (mood) {
                            HexMood.RADIO -> {
                                val lEye = Path().apply { moveTo(146f, 150f); quadraticTo(163f, 130f, 180f, 150f) }
                                val rEye = Path().apply { moveTo(220f, 150f); quadraticTo(237f, 130f, 254f, 150f) }
                                drawPath(lEye, PupilDark, style = Stroke(5.5f, cap = StrokeCap.Round))
                                drawPath(rEye, PupilDark, style = Stroke(5.5f, cap = StrokeCap.Round))
                            }
                            HexMood.SLEEP -> {
                                val lEye = Path().apply { moveTo(146f, 152f); quadraticTo(163f, 166f, 180f, 152f) }
                                val rEye = Path().apply { moveTo(220f, 152f); quadraticTo(237f, 166f, 254f, 152f) }
                                drawPath(lEye, PupilDark, style = Stroke(5f, cap = StrokeCap.Round))
                                drawPath(rEye, PupilDark, style = Stroke(5f, cap = StrokeCap.Round))
                            }
                            else -> {
                                drawCircle(EyeCyan, 19f, Offset(163f, 148f))
                                drawCircle(OutlineNavy, 19f, Offset(163f, 148f), style = Stroke(2.8f))
                                drawCircle(PupilDark, 10f, Offset(165f, 149f))
                                drawCircle(FurWhite, 4.5f, Offset(158f, 141f))

                                drawCircle(EyeGreen, 19f, Offset(237f, 148f))
                                drawCircle(OutlineNavy, 19f, Offset(237f, 148f), style = Stroke(2.8f))
                                drawCircle(PupilDark, 10f, Offset(235f, 149f))
                                drawCircle(FurWhite, 4.5f, Offset(230f, 141f))
                            }
                        }

                        // Cheek blush
                        drawOval(BlushPink.copy(alpha = 0.78f), Offset(127f, 165f), Size(22f, 12f))
                        drawOval(BlushPink.copy(alpha = 0.78f), Offset(251f, 165f), Size(22f, 12f))

                        // Whiskers
                        drawLine(OutlineNavy, Offset(112f, 158f), Offset(136f, 162f), 3.2f, StrokeCap.Round)
                        drawLine(OutlineNavy, Offset(108f, 172f), Offset(134f, 172f), 3.2f, StrokeCap.Round)
                        drawLine(OutlineNavy, Offset(114f, 186f), Offset(138f, 180f), 3.2f, StrokeCap.Round)
                        drawLine(OutlineNavy, Offset(288f, 158f), Offset(264f, 162f), 3.2f, StrokeCap.Round)
                        drawLine(OutlineNavy, Offset(292f, 172f), Offset(266f, 172f), 3.2f, StrokeCap.Round)
                        drawLine(OutlineNavy, Offset(286f, 186f), Offset(262f, 180f), 3.2f, StrokeCap.Round)

                        // Nose & Mouth
                        drawCircle(NosePink, 6f, Offset(200f, 168f))
                        when (mood) {
                            HexMood.RADIO, HexMood.SOON -> {
                                drawPath(mouthOpen, OutlineNavy)
                            }
                            HexMood.THINK -> {
                                drawLine(OutlineNavy, Offset(189f, 184f), Offset(211f, 184f), 3.6f, StrokeCap.Round)
                            }
                            HexMood.SLEEP -> {
                                drawCircle(EarPink, 4.5f, Offset(200f, 186f))
                                drawCircle(OutlineNavy, 4.5f, Offset(200f, 186f), style = Stroke(2.2f))
                            }
                            else -> {
                                drawPath(mouthSmile, OutlineNavy, style = Stroke(3.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }

                        // Props for READ / WRITE / THINK
                        if (mood == HexMood.READ) {
                            drawRoundRect(NeonCyan, Offset(118f, 268f), Size(164f, 68f), CornerRadius(10f, 10f))
                            drawRoundRect(OutlineNavy, Offset(118f, 268f), Size(164f, 68f), CornerRadius(10f, 10f), style = Stroke(3.6f))
                            drawRoundRect(Color(0xFF1C2338), Offset(193f, 270f), Size(14f, 64f), CornerRadius(4f, 4f))
                            drawCircle(FurWhite, 12f, Offset(114f, 298f))
                            drawCircle(OutlineNavy, 12f, Offset(114f, 298f), style = Stroke(3f))
                            drawCircle(FurWhite, 12f, Offset(286f, 298f))
                            drawCircle(OutlineNavy, 12f, Offset(286f, 298f), style = Stroke(3f))
                        } else if (mood == HexMood.WRITE) {
                            drawRoundRect(Color(0xFF7C5CFF), Offset(132f, 270f), Size(136f, 70f), CornerRadius(10f, 10f))
                            drawRoundRect(OutlineNavy, Offset(132f, 270f), Size(136f, 70f), CornerRadius(10f, 10f), style = Stroke(3.6f))
                            drawRoundRect(Color(0xFFFFFDF7), Offset(170f, 286f), Size(76f, 38f), CornerRadius(6f, 6f))
                            rotate(-24f, pivot = Offset(236f, 268f)) {
                                drawRoundRect(GoldBell, Offset(228f, 224f), Size(14f, 42f), CornerRadius(4f, 4f))
                            }
                        } else if (mood == HexMood.THINK) {
                            rotate(24f, pivot = Offset(152f, 244f)) {
                                drawRoundRect(OutlineNavy, Offset(141f, 201f), Size(28f, 52f), CornerRadius(14f, 14f))
                                drawRoundRect(FurWhite, Offset(144f, 204f), Size(22f, 46f), CornerRadius(11f, 11f))
                                drawCircle(FurWhite, 13f, Offset(155f, 206f))
                            }
                        }
                    }
                }
            }
    )
}

private fun DrawScope.drawRaisedArm(left: Boolean) {
    val startX = if (left) 92f else 248f
    val pawX = if (left) 93f else 305f
    drawRoundRect(OutlineNavy, Offset(startX - 4f, 228f), Size(66f, 32f), CornerRadius(16f, 16f))
    drawCircle(OutlineNavy, 18f, Offset(pawX, 244f))
    drawRoundRect(FurWhite, Offset(startX, 232f), Size(58f, 24f), CornerRadius(12f, 12f))
    drawCircle(FurWhite, 14f, Offset(pawX, 244f))
    drawCircle(EarPink, 6f, Offset(pawX, 245f))
}

private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.3f, center.y - r * 0.3f)
        lineTo(center.x + r, center.y)
        lineTo(center.x + r * 0.3f, center.y + r * 0.3f)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.3f, center.y + r * 0.3f)
        lineTo(center.x - r, center.y)
        lineTo(center.x - r * 0.3f, center.y - r * 0.3f)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.drawMusicNote(topLeft: Offset, color: Color) {
    drawRoundRect(color, topLeft, Size(6f, 28f), CornerRadius(3f, 3f))
    drawRoundRect(color, topLeft, Size(16f, 6f), CornerRadius(3f, 3f))
    drawCircle(color, 7f, Offset(topLeft.x - 2f, topLeft.y + 28f))
}
