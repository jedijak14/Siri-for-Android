package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.DeviceControlType
import com.example.model.SiriCardPayload
import com.example.model.SiriState
import com.example.model.SpecialPermissionType
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Replicates the iOS 27 Dynamic Island Liquid Glass Prism Orb (reference image 1):
 * A refractive optical glass sphere emerging below the top notch/island with a
 * horizontal prismatic spectral rainbow band and glass specular rim highlight.
 */
@Composable
fun SiriTopGlassOrb(
    state: SiriState,
    audioLevel: Float,
    liveTranscript: String,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 94.dp
) {
    val haptic = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val smoothLevel by animateFloatAsState(
        targetValue = when (state) {
            SiriState.IDLE -> 0.1f
            SiriState.LISTENING -> 0.3f + audioLevel.coerceIn(0f, 1f) * 0.7f
            SiriState.THINKING -> 0.5f
            SiriState.SPEAKING -> 0.35f + audioLevel.coerceIn(0f, 1f) * 0.6f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "topOrbLevel"
    )

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.09f
            state == SiriState.LISTENING -> 1.02f + audioLevel.coerceIn(0f, 1f) * 0.08f
            state == SiriState.THINKING -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "topOrbScale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "prismMotion")
    val waveShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveShift"
    )
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size + 22.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTap()
                        },
                        onLongPress = {
                            isPressed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onHoldStart()
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isPressed) {
                                isPressed = false
                                onHoldEnd()
                            }
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.size(size + 22.dp)) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val r = (size.toPx() / 2f) * scale

                // Soft optical glass outer aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x337CC7FF),
                            Color(0x22FF9F5A),
                            Color.Transparent
                        ),
                        center = center,
                        radius = r * 1.38f
                    ),
                    radius = r * 1.38f,
                    center = center
                )

                val spherePath = Path().apply {
                    addOval(Rect(center = center, radius = r))
                }

                clipPath(spherePath) {
                    // Upper smoky-obsidian optical lens gradient -> lower frosted silver glass
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0A0A0D),
                                Color(0xFF1A1B22),
                                Color(0xFF3E424D),
                                Color(0xFF8C929E)
                            ),
                            startY = center.y - r,
                            endY = center.y + r
                        ),
                        radius = r,
                        center = center
                    )

                    // Horizontal Prismatic Spectrum Band (cyan -> warm ice -> gold -> orange-red -> sky blue)
                    val bandY = center.y - r * 0.04f
                    val amp = r * (0.04f + smoothLevel * 0.09f)
                    val prismPath = Path()
                    val steps = 40
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = center.x - r + t * (2f * r)
                        val dy = sin(t * PI.toFloat() * 2.2f + waveShift) * amp +
                            cos(t * PI.toFloat() * 1.4f - waveShift * 0.7f) * (amp * 0.5f)
                        val y = bandY + dy
                        if (i == 0) prismPath.moveTo(x, y) else prismPath.lineTo(x, y)
                    }

                    // Soft wide prismatic dispersion bloom
                    drawPath(
                        path = prismPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.55f * shimmer),
                                Color(0xFFA5F3FC).copy(alpha = 0.75f * shimmer),
                                Color(0xFFFDE047).copy(alpha = 0.78f * shimmer),
                                Color(0xFFFB923C).copy(alpha = 0.75f * shimmer),
                                Color(0xFFF43F5E).copy(alpha = 0.55f * shimmer),
                                Color(0xFF60A5FA).copy(alpha = 0.50f * shimmer)
                            ),
                            startX = center.x - r,
                            endX = center.x + r
                        ),
                        style = Stroke(width = r * (0.28f + smoothLevel * 0.10f), cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )

                    // Crisp luminous core white-gold filament inside the prism band
                    drawPath(
                        path = prismPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.75f),
                                Color(0xFFFFF7CC).copy(alpha = 0.90f),
                                Color.White.copy(alpha = 0.65f),
                                Color.Transparent
                            ),
                            startX = center.x - r,
                            endX = center.x + r
                        ),
                        style = Stroke(width = r * 0.08f, cap = StrokeCap.Round),
                        blendMode = BlendMode.Screen
                    )

                    // Lower translucent silver-glass lens reflection
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(center.x, center.y + r * 0.62f),
                            radius = r * 0.85f
                        ),
                        radius = r,
                        center = center
                    )

                    // Top dark Dynamic Island seamless merge shadow
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xE6000000),
                                Color(0x88000000),
                                Color.Transparent
                            ),
                            startY = center.y - r,
                            endY = center.y - r * 0.1f
                        ),
                        radius = r,
                        center = center
                    )
                }

                // Optical Liquid Glass specular rim
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.62f)
                        ),
                        startY = center.y - r,
                        endY = center.y + r
                    ),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        AnimatedVisibility(visible = liveTranscript.isNotBlank() || state == SiriState.LISTENING || state == SiriState.THINKING) {
            Text(
                text = when {
                    liveTranscript.isNotBlank() -> liveTranscript
                    state == SiriState.THINKING -> "Thinking…"
                    else -> "Listening…"
                },
                style = MaterialTheme.typography.titleSmall,
                color = SiriTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}

/**
 * Replicates iOS 27 Top Overlay Answer Sheet (reference image 2):
 * Drops smoothly from the top Dynamic Island with dark translucent glass,
 * crisp white response text, embedded vibrant rounded widget cards, and a
 * luminous bottom optical glass rim highlight.
 */
@Composable
fun SiriTopOverlayAnswerSheet(
    userQuery: String,
    replyText: String,
    cards: List<SiriCardPayload>,
    glassTintLevel: Float,
    onToggleControl: (DeviceControlType, Boolean) -> Unit,
    onSliderControl: (DeviceControlType, Float) -> Unit,
    onRequestSpecialPermission: (SpecialPermissionType) -> Unit,
    onToggleTimer: (String) -> Unit,
    onResetTimer: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onInstallLocalAi: () -> Unit,
    onAppActionClick: (SiriCardPayload.AppActionCard) -> Unit,
    onNavigateMaps: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenPackage: (String?, String) -> Unit,
    onTeslaAction: (String) -> Unit,
    onMediaCommand: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val bgAlpha = (0.68f + glassTintLevel * 0.25f).coerceIn(0.65f, 0.94f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.56f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0D).copy(alpha = bgAlpha),
                            Color(0xFF181920).copy(alpha = bgAlpha * 0.95f)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (userQuery.isNotBlank()) {
                Text(
                    text = userQuery,
                    style = MaterialTheme.typography.labelLarge,
                    color = SiriTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (replyText.isNotBlank()) {
                Text(
                    text = replyText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = SiriTextPrimary
                )
            }

            val nonTextCards = cards.filterNot { it is SiriCardPayload.TextResponse }
            nonTextCards.forEach { card ->
                when (card) {
                    is SiriCardPayload.WeatherCard -> AppleWeatherWidgetCard(card = card)
                    is SiriCardPayload.TelemetryCard -> {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF1F6FEB),
                                                Color(0xFF4BA3F7)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${card.networkLabel} • Device",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                    Text(
                                        text = "${card.batteryPct}%",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = Color.White
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (card.isCharging) "Charging" else "On Battery",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Vol ${card.mediaVolPct}% • ${card.freeStorageGb}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        SiriResponseCardItem(
                            payload = card,
                            glassTintLevel = glassTintLevel,
                            onToggleControl = onToggleControl,
                            onSliderControl = onSliderControl,
                            onRequestSpecialPermission = onRequestSpecialPermission,
                            onToggleTimer = onToggleTimer,
                            onResetTimer = onResetTimer,
                            onDeleteNote = onDeleteNote,
                            onCopyText = onCopyText,
                            onInstallLocalAi = onInstallLocalAi,
                            onAppActionClick = onAppActionClick,
                            onNavigateMaps = onNavigateMaps,
                            onOpenUrl = onOpenUrl,
                            onOpenPackage = onOpenPackage,
                            onTeslaAction = onTeslaAction,
                            onMediaCommand = onMediaCommand
                        )
                    }
                }
            }
        }
    }
}
