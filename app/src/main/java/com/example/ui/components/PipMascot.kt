package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PassPlayColors

enum class PipMood {
    WAVING,
    EXCITED,
    SIPPING,
    MYSTERIOUS,
    POINTING
}

/**
 * Pip: PassPlay's friendly neon-purple smartphone mascot drawn purely as a Compose vector.
 */
@Composable
fun PipMascot(
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    mood: PipMood = PipMood.WAVING
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "pip_float")
    val bobOffset by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_bob"
    )
    val waveAngle by transition.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_wave"
    )

    val dy = if (reduceMotion) 0f else bobOffset
    val armShift = if (reduceMotion) 0f else waveAngle

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Pip, the PassPlay neon phone mascot" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f + dy

        // Soft neon aura behind Pip
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PassPlayColors.NeonViolet.copy(alpha = 0.45f),
                    PassPlayColors.NeonPink.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )

        // Arms
        val armStroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        val leftArmPath = Path().apply {
            moveTo(cx - w * 0.24f, cy + h * 0.04f)
            val endY = if (mood == PipMood.WAVING || mood == PipMood.EXCITED) {
                cy - h * 0.14f - armShift * 0.5f
            } else {
                cy + h * 0.12f
            }
            quadraticTo(cx - w * 0.36f, cy - h * 0.02f, cx - w * 0.37f, endY)
        }
        drawPath(leftArmPath, color = PassPlayColors.NeonCyan, style = armStroke)

        val rightArmPath = Path().apply {
            moveTo(cx + w * 0.24f, cy + h * 0.04f)
            val endY = when (mood) {
                PipMood.EXCITED -> cy - h * 0.15f + armShift * 0.5f
                PipMood.POINTING -> cy - h * 0.04f
                PipMood.SIPPING -> cy + h * 0.02f
                else -> cy + h * 0.12f
            }
            quadraticTo(cx + w * 0.36f, cy + h * 0.02f, cx + w * 0.38f, endY)
        }
        drawPath(rightArmPath, color = PassPlayColors.NeonPink, style = armStroke)

        // Phone outer body
        val bodyW = w * 0.48f
        val bodyH = h * 0.66f
        val bodyLeft = cx - bodyW / 2f
        val bodyTop = cy - bodyH / 2f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
                start = Offset(bodyLeft, bodyTop),
                end = Offset(bodyLeft + bodyW, bodyTop + bodyH)
            ),
            topLeft = Offset(bodyLeft, bodyTop),
            size = Size(bodyW, bodyH),
            cornerRadius = CornerRadius(w * 0.11f, w * 0.11f)
        )

        // Inner dark screen
        val pad = w * 0.045f
        val screenLeft = bodyLeft + pad
        val screenTop = bodyTop + pad * 1.2f
        val screenW = bodyW - pad * 2f
        val screenH = bodyH - pad * 2.7f
        drawRoundRect(
            color = PassPlayColors.BgMid,
            topLeft = Offset(screenLeft, screenTop),
            size = Size(screenW, screenH),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )

        // Home indicator bar
        drawRoundRect(
            color = PassPlayColors.TextPrimary.copy(alpha = 0.55f),
            topLeft = Offset(cx - w * 0.07f, bodyTop + bodyH - pad * 1.1f),
            size = Size(w * 0.14f, h * 0.024f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Eyes
        val eyeY = cy - h * 0.04f
        val eyeOffsetX = w * 0.085f
        val eyeRadius = w * 0.052f
        if (mood == PipMood.MYSTERIOUS) {
            // Cool neon sunglasses for Secret Identity
            drawRoundRect(
                color = PassPlayColors.NeonLime,
                topLeft = Offset(cx - w * 0.16f, eyeY - h * 0.045f),
                size = Size(w * 0.14f, h * 0.08f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawRoundRect(
                color = PassPlayColors.NeonLime,
                topLeft = Offset(cx + w * 0.02f, eyeY - h * 0.045f),
                size = Size(w * 0.14f, h * 0.08f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawLine(
                color = PassPlayColors.NeonCyan,
                start = Offset(cx - w * 0.02f, eyeY - h * 0.01f),
                end = Offset(cx + w * 0.02f, eyeY - h * 0.01f),
                strokeWidth = 5f
            )
        } else {
            drawCircle(Color.White, radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
            drawCircle(Color.White, radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
            drawCircle(
                PassPlayColors.NeonCyan,
                radius = eyeRadius * 0.55f,
                center = Offset(cx - eyeOffsetX + 2f, eyeY - 1f)
            )
            drawCircle(
                PassPlayColors.NeonCyan,
                radius = eyeRadius * 0.55f,
                center = Offset(cx + eyeOffsetX + 2f, eyeY - 1f)
            )
        }

        // Smile
        val smilePath = Path().apply {
            val smileY = cy + h * 0.08f
            moveTo(cx - w * 0.08f, smileY)
            quadraticTo(
                cx,
                smileY + if (mood == PipMood.EXCITED) h * 0.10f else h * 0.065f,
                cx + w * 0.08f,
                smileY
            )
        }
        drawPath(
            path = smilePath,
            color = PassPlayColors.NeonAmber,
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )

        // Optional beverage cup when SIPPING (Break screen)
        if (mood == PipMood.SIPPING) {
            val cupX = cx + w * 0.30f
            val cupY = cy + h * 0.02f
            drawRoundRect(
                color = PassPlayColors.NeonAmber,
                topLeft = Offset(cupX, cupY),
                size = Size(w * 0.12f, h * 0.15f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawLine(
                color = PassPlayColors.NeonCyan,
                start = Offset(cupX + w * 0.06f, cupY),
                end = Offset(cupX + w * 0.02f, cupY - h * 0.08f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }

        // Sparkle stars around Pip
        drawCircle(PassPlayColors.NeonAmber, radius = w * 0.026f, center = Offset(cx - w * 0.36f, cy - h * 0.28f))
        drawCircle(PassPlayColors.NeonLime, radius = w * 0.022f, center = Offset(cx + w * 0.35f, cy - h * 0.24f))
        drawCircle(PassPlayColors.NeonCyan, radius = w * 0.018f, center = Offset(cx + w * 0.32f, cy + h * 0.28f))
    }
}
