package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import com.example.maya.model.AssistantPhase
import com.example.ui.theme.ArcBlue
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanSoft
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.SignalEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisArcOrb(
    phase: AssistantPhase,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.STANDBY -> ArcCyan
            AssistantPhase.LISTENING -> ArcCyanSoft
            AssistantPhase.THINKING -> ArcBlue
            AssistantPhase.SPEAKING -> SignalEmerald
            AssistantPhase.MIC_OFF -> SignalCrimson
        },
        animationSpec = tween(350),
        label = "orb_primary_color"
    )

    val secondaryColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.STANDBY -> ArcBlue
            AssistantPhase.LISTENING -> ArcCyan
            AssistantPhase.THINKING -> ArcCyanSoft
            AssistantPhase.SPEAKING -> ArcCyan
            AssistantPhase.MIC_OFF -> Color(0xFF7D192B)
        },
        animationSpec = tween(350),
        label = "orb_secondary_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_orb_transition")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.THINKING -> 5500
                    AssistantPhase.LISTENING -> 9000
                    AssistantPhase.SPEAKING -> 7500
                    AssistantPhase.MIC_OFF -> 40000
                    AssistantPhase.STANDBY -> 18000
                },
                easing = LinearEasing
            )
        ),
        label = "slow_rotation"
    )

    val reverseRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.THINKING -> 3800
                    AssistantPhase.LISTENING -> 6500
                    AssistantPhase.SPEAKING -> 5800
                    AssistantPhase.MIC_OFF -> 32000
                    AssistantPhase.STANDBY -> 13000
                },
                easing = LinearEasing
            )
        ),
        label = "reverse_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.LISTENING -> 650
                    AssistantPhase.THINKING -> 900
                    AssistantPhase.SPEAKING -> 520
                    AssistantPhase.MIC_OFF -> 2600
                    AssistantPhase.STANDBY -> 1900
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val dynamicBoost = when (phase) {
        AssistantPhase.LISTENING -> rmsLevel * 0.22f
        AssistantPhase.SPEAKING -> 0.12f
        else -> 0f
    }

    val cdText = when (phase) {
        AssistantPhase.STANDBY -> "Tap to activate Maya AI voice listening"
        AssistantPhase.LISTENING -> "Maya AI is listening. Tap to stop"
        AssistantPhase.THINKING -> "Maya AI is thinking"
        AssistantPhase.SPEAKING -> "Maya AI is speaking. Tap to interrupt"
        AssistantPhase.MIC_OFF -> "Microphone is turned off"
    }

    Box(
        modifier = modifier
            .size(236.dp)
            .clip(CircleShape)
            .semantics { contentDescription = cdText }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryColor.copy(alpha = 0.35f)),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension / 2f
            val scale = (pulse + dynamicBoost).coerceIn(0.85f, 1.18f)

            // Outer ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.26f),
                        secondaryColor.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 0.98f
                ),
                radius = baseRadius * 0.98f,
                center = center
            )

            // Outer precision tick ring
            val tickRadius = baseRadius * 0.87f
            val tickCount = 48
            for (i in 0 until tickCount) {
                val angle = (i * (360f / tickCount) + slowRotation * 0.25f) * (PI / 180.0)
                val isMajor = i % 6 == 0
                val inner = tickRadius - (if (isMajor) 14f else 7f)
                val p1 = Offset(
                    center.x + (cos(angle) * inner).toFloat(),
                    center.y + (sin(angle) * inner).toFloat()
                )
                val p2 = Offset(
                    center.x + (cos(angle) * tickRadius).toFloat(),
                    center.y + (sin(angle) * tickRadius).toFloat()
                )
                drawLine(
                    color = primaryColor.copy(alpha = if (isMajor) 0.72f else 0.24f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 3.2f else 1.5f,
                    cap = StrokeCap.Round
                )
            }

            // Rotating segmented arc ring 1
            rotate(degrees = slowRotation, pivot = center) {
                val r1 = baseRadius * 0.76f
                val arcSize = Size(r1 * 2, r1 * 2)
                val topLeft = Offset(center.x - r1, center.y - r1)
                val segments = listOf(0f to 68f, 108f to 96f, 232f to 82f)
                segments.forEach { (start, sweep) ->
                    drawArc(
                        color = primaryColor.copy(alpha = 0.82f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
            }

            // Counter-rotating segmented arc ring 2
            rotate(degrees = reverseRotation, pivot = center) {
                val r2 = baseRadius * 0.64f
                val arcSize = Size(r2 * 2, r2 * 2)
                val topLeft = Offset(center.x - r2, center.y - r2)
                for (i in 0 until 6) {
                    drawArc(
                        color = secondaryColor.copy(alpha = if (i % 2 == 0) 0.9f else 0.35f),
                        startAngle = i * 60f,
                        sweepAngle = 36f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 8f, cap = StrokeCap.Butt)
                    )
                }
            }

            // Inner breathing ring
            val coreRingRadius = baseRadius * 0.48f * scale
            drawCircle(
                color = primaryColor.copy(alpha = 0.68f),
                radius = coreRingRadius,
                center = center,
                style = Stroke(width = 2.6f)
            )

            // Core reactor glow sphere
            val innerCoreRadius = baseRadius * 0.38f * scale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.45f),
                        secondaryColor.copy(alpha = 0.25f),
                        Color(0xFF040D1A)
                    ),
                    center = center,
                    radius = innerCoreRadius
                ),
                radius = innerCoreRadius,
                center = center
            )

            // Crisp inner boundary ring
            drawCircle(
                color = primaryColor.copy(alpha = 0.92f),
                radius = baseRadius * 0.32f,
                center = center,
                style = Stroke(width = 2f)
            )
        }

        // Center Icon reflecting live state
        Icon(
            imageVector = when (phase) {
                AssistantPhase.STANDBY -> Icons.Rounded.Mic
                AssistantPhase.LISTENING -> Icons.Rounded.GraphicEq
                AssistantPhase.THINKING -> Icons.Rounded.Psychology
                AssistantPhase.SPEAKING -> Icons.Rounded.VolumeUp
                AssistantPhase.MIC_OFF -> Icons.Rounded.MicOff
            },
            contentDescription = null,
            tint = primaryColor,
            modifier = Modifier.size(44.dp)
        )
    }
}

@Composable
fun VoiceWaveform(
    phase: AssistantPhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val barColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.STANDBY -> ArcCyan.copy(alpha = 0.55f)
            AssistantPhase.LISTENING -> ArcCyanSoft
            AssistantPhase.THINKING -> ArcBlue
            AssistantPhase.SPEAKING -> SignalEmerald
            AssistantPhase.MIC_OFF -> SignalCrimson.copy(alpha = 0.45f)
        },
        animationSpec = tween(250),
        label = "wave_color"
    )

    val transition = rememberInfiniteTransition(label = "waveform_phase")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.LISTENING -> 900
                    AssistantPhase.SPEAKING -> 750
                    AssistantPhase.THINKING -> 1250
                    else -> 2400
                },
                easing = LinearEasing
            )
        ),
        label = "wave_offset"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        val barCount = 31
        val spacing = size.width / barCount
        val barWidth = spacing * 0.46f
        val centerY = size.height / 2f
        val maxBarHeight = size.height * 0.88f
        val midIndex = (barCount - 1) / 2f

        for (i in 0 until barCount) {
            val distanceFromCenter = kotlin.math.abs(i - midIndex) / midIndex
            val envelope = 1f - (distanceFromCenter * distanceFromCenter * 0.78f)
            val oscillation = (sin(wavePhase + i * 0.48f) + 1f) * 0.5f

            val amplitude = when (phase) {
                AssistantPhase.LISTENING -> (0.18f + (0.28f + rmsLevel * 0.7f) * oscillation) * envelope
                AssistantPhase.SPEAKING -> (0.24f + 0.68f * oscillation) * envelope
                AssistantPhase.THINKING -> (0.14f + 0.36f * oscillation) * envelope
                AssistantPhase.STANDBY -> (0.08f + 0.14f * oscillation) * envelope
                AssistantPhase.MIC_OFF -> 0.06f
            }.coerceIn(0.06f, 1f)

            val h = maxBarHeight * amplitude
            val x = i * spacing + (spacing - barWidth) / 2f
            drawRoundRect(
                color = barColor.copy(alpha = (0.35f + 0.65f * amplitude).coerceIn(0.2f, 1f)),
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
