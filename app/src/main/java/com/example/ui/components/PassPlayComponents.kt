package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FrontHand
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.db.ScoreEntryEntity
import com.example.data.model.Player
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PassPlayColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PassPlayBackground(
    modifier: Modifier = Modifier,
    showPartyCrowd: Boolean = false,
    accentColors: List<Color> = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
    content: @Composable BoxScope.() -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "bg_orb")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_drift"
    )
    val t = if (reduceMotion) 0.5f else drift

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PassPlayColors.BgDark, PassPlayColors.BgMid, Color(0xFF160833))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColors.first().copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * (0.15f + 0.1f * t), h * 0.16f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * (0.15f + 0.1f * t), h * 0.16f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColors.last().copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * (0.85f - 0.1f * t), h * 0.78f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * (0.85f - 0.1f * t), h * 0.78f)
            )
            if (showPartyCrowd) {
                val crowdColor = Color(0x55100426)
                val base = h
                val crowdPath = Path().apply {
                    moveTo(0f, base)
                    lineTo(0f, base - h * 0.11f)
                    val peaks = listOf(0.08f, 0.20f, 0.34f, 0.49f, 0.64f, 0.78f, 0.92f)
                    peaks.forEachIndexed { idx, px ->
                        val peakH = if (idx % 2 == 0) h * 0.16f else h * 0.13f
                        quadraticTo(w * (px - 0.04f), base - peakH, w * px, base - h * 0.10f)
                        quadraticTo(w * (px + 0.04f), base - h * 0.07f, w * (px + 0.08f).coerceAtMost(1f), base - h * 0.12f)
                    }
                    lineTo(w, base)
                    close()
                }
                drawPath(crowdPath, color = crowdColor)
            }
        }
        content()
    }
}

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gradient: List<Color> = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
    textColor: Color = PassPlayColors.TextPrimary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
        label = "btn_scale"
    )

    val actualModifier = modifier
        .scale(scale)
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(28.dp))
        .background(
            brush = if (enabled) Brush.horizontalGradient(gradient)
            else Brush.horizontalGradient(listOf(Color(0xFF3E2D60), Color(0xFF342452)))
        )
        .border(
            width = 1.dp,
            color = if (enabled) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
            shape = RoundedCornerShape(28.dp)
        )
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
        .let { if (testTag != null) it.testTag(testTag) else it }

    Row(
        modifier = actualModifier.padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) textColor else PassPlayColors.TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            color = if (enabled) textColor else PassPlayColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GameCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "card_scale"
    )

    Box(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradient))
            .border(1.5.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(24.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.28f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TimerRing(
    remainingSeconds: Int,
    totalSeconds: Int,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    accentColor: Color = PassPlayColors.NeonAmber
) {
    val progress = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(300, easing = LinearEasing),
        label = "timer_sweep"
    )
    val ringColor = if (remainingSeconds <= 10) PassPlayColors.Danger else accentColor
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val label = if (mins > 0) String.format("%d:%02d", mins, secs) else "$secs"

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 10.dp.toPx()
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (remainingSeconds <= 10) PassPlayColors.Danger else PassPlayColors.TextPrimary
        )
    }
}

private data class ConfettiParticle(
    val xFrac: Float,
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color
)

@Composable
fun ConfettiBurst(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    if (reduceMotion || triggerKey <= 0) return

    val particles = remember(triggerKey) {
        val palette = listOf(
            PassPlayColors.NeonPink,
            PassPlayColors.NeonAmber,
            PassPlayColors.NeonCyan,
            PassPlayColors.NeonLime,
            PassPlayColors.NeonViolet
        )
        List(36) {
            ConfettiParticle(
                xFrac = Random.nextFloat(),
                angle = Random.nextFloat() * 6.28f,
                speed = 0.4f + Random.nextFloat() * 0.9f,
                size = 8f + Random.nextFloat() * 10f,
                color = palette[it % palette.size]
            )
        }
    }

    var progress by remember(triggerKey) { mutableFloatStateOf(0f) }
    LaunchedEffect(triggerKey) {
        progress = 0f
        val steps = 40
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(28L)
        }
    }

    if (progress < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val alpha = (1f - progress).coerceIn(0f, 1f)
            particles.forEach { p ->
                val cx = size.width * 0.5f + cos(p.angle) * size.width * 0.55f * p.speed * progress
                val cy = size.height * 0.35f + sin(p.angle) * size.height * 0.35f * p.speed * progress +
                    (progress * progress * size.height * 0.45f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * (1f - progress * 0.3f),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

@Composable
fun PassPhoneOverlay(
    player: Player,
    subtitle: String? = null,
    accentGradient: List<Color> = listOf(PassPlayColors.NeonViolet, PassPlayColors.NeonPink),
    onReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "pass_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("pass_phone_overlay"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .scale(if (reduceMotion) 1f else pulse)
                .size(112.dp)
                .clip(CircleShape)
                .background(Color(player.colorHex).copy(alpha = 0.25f))
                .border(3.dp, Color(player.colorHex), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = player.avatarEmoji, fontSize = 52.sp)
        }
        Spacer(Modifier.height(24.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.FrontHand,
                contentDescription = null,
                tint = PassPlayColors.NeonAmber,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.pass_phone_to),
                style = MaterialTheme.typography.titleMedium,
                color = PassPlayColors.TextMuted
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = player.name,
            style = MaterialTheme.typography.displayMedium,
            color = PassPlayColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = PassPlayColors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(36.dp))
        NeonButton(
            text = stringResource(R.string.pass_phone_tap),
            onClick = onReady,
            gradient = accentGradient,
            icon = Icons.Rounded.TouchApp,
            modifier = Modifier.fillMaxWidth(),
            testTag = "pass_phone_continue_button"
        )
    }
}

@Composable
fun HoldToRevealCard(
    hiddenPrompt: String = stringResource(R.string.hold_to_reveal),
    warningText: String = stringResource(R.string.dont_let_peek),
    accentGradient: List<Color>,
    onRevealedOnce: () -> Unit = {},
    modifier: Modifier = Modifier,
    revealedContent: @Composable () -> Unit
) {
    var isHolding by remember { mutableStateOf(false) }
    var hasRevealedOnce by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (isHolding) Brush.linearGradient(accentGradient)
                else Brush.verticalGradient(listOf(PassPlayColors.SurfaceCardLight, PassPlayColors.SurfaceCard))
            )
            .border(
                width = 2.dp,
                color = if (isHolding) Color.White.copy(alpha = 0.5f) else accentGradient.first().copy(alpha = 0.6f),
                shape = RoundedCornerShape(24.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isHolding = true
                        if (!hasRevealedOnce) {
                            hasRevealedOnce = true
                            onRevealedOnce()
                        }
                        tryAwaitRelease()
                        isHolding = false
                    }
                )
            }
            .testTag("hold_to_reveal_area")
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isHolding) {
            revealedContent()
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(accentGradient.first().copy(alpha = 0.22f))
                        .border(2.dp, accentGradient.first(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = hiddenPrompt,
                        tint = PassPlayColors.TextPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = hiddenPrompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = PassPlayColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = warningText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PassPlayColors.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AutoSizePartyText(
    text: String,
    color: Color = PassPlayColors.TextPrimary,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 42.sp,
    minFontSize: TextUnit = 22.sp
) {
    val computedSize = when {
        text.length <= 12 -> maxFontSize
        text.length <= 24 -> 34.sp
        text.length <= 55 -> 28.sp
        text.length <= 95 -> 24.sp
        else -> minFontSize
    }
    Text(
        text = text,
        style = MaterialTheme.typography.displayMedium.copy(
            fontFamily = DisplayFontFamily,
            fontSize = computedSize,
            lineHeight = (computedSize.value * 1.18f).sp,
            fontWeight = FontWeight.ExtraBold
        ),
        color = color,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
fun PodiumView(
    entries: List<ScoreEntryEntity>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return
    val first = entries.getOrNull(0)
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumPillar(
                entry = second,
                medal = "🥈",
                height = 104.dp,
                barColor = PassPlayColors.Silver,
                isWinner = false,
                modifier = Modifier.weight(1f)
            )
        }
        if (first != null) {
            PodiumPillar(
                entry = first,
                medal = "🥇",
                height = 136.dp,
                barColor = PassPlayColors.Gold,
                isWinner = true,
                modifier = Modifier.weight(1.1f)
            )
        }
        if (third != null) {
            PodiumPillar(
                entry = third,
                medal = "🥉",
                height = 84.dp,
                barColor = PassPlayColors.Bronze,
                isWinner = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumPillar(
    entry: ScoreEntryEntity,
    medal: String,
    height: Dp,
    barColor: Color,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateIntAsState(
        targetValue = entry.score,
        animationSpec = tween(700),
        label = "podium_score"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isWinner) {
            Text(text = "👑", fontSize = 26.sp)
        }
        Box(
            modifier = Modifier
                .size(if (isWinner) 60.dp else 50.dp)
                .clip(CircleShape)
                .background(Color(entry.colorHex).copy(alpha = 0.28f))
                .border(2.dp, barColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = entry.avatarEmoji, fontSize = if (isWinner) 28.sp else 22.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.playerName,
            style = MaterialTheme.typography.labelLarge,
            color = PassPlayColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(barColor.copy(alpha = 0.85f), barColor.copy(alpha = 0.35f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = medal, fontSize = 22.sp)
                Text(
                    text = "$animatedScore",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFontFamily),
                    color = PassPlayColors.BgDark,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
fun PauseExitDialog(
    onDismiss: () -> Unit,
    onExit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PassPlayColors.SurfaceCard,
        titleContentColor = PassPlayColors.TextPrimary,
        textContentColor = PassPlayColors.TextMuted,
        title = { Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.pause_body), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = PassPlayColors.Danger),
                modifier = Modifier.testTag("confirm_exit_game_button")
            ) {
                Text(stringResource(R.string.pause_exit), color = PassPlayColors.BgDark, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.pause_resume), color = PassPlayColors.NeonCyan)
            }
        }
    )
}
