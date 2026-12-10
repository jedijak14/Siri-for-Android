package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SiriState
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.SiriGlassBorder
import com.example.ui.theme.SiriSystemBlue
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary

/**
 * Replicates the exact bottom bar from reference image 4 (right screen):
 * [Attachment/Tools Circle] [ "Ask Siri" pill with subtle bottom prismatic light rim ] [ Mic Circle ]
 */
@Composable
fun SiriAskBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    onSubmitText: () -> Unit,
    onQuickToolsClick: () -> Unit,
    siriState: SiriState,
    onMicTap: () -> Unit,
    onMicHoldStart: () -> Unit,
    onMicHoldEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isHoldingMic by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left circular Attachment / Quick Actions button
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onQuickToolsClick)
                .testTag("quick_tools_button"),
            shape = CircleShape,
            color = Color(0xFF17171A),
            border = BorderStroke(0.75.dp, SiriGlassBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "Quick tools and shortcuts",
                    tint = SiriTextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Center "Ask Siri" dark pill with subtle prismatic light glow along the bottom rim
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .drawBehind {
                    val corner = CornerRadius(size.height / 2f, size.height / 2f)
                    // Subtle prismatic dispersion underneath the bottom rim of the pill (non-neon)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x3838BDF8),
                                Color(0x4AF59E0B),
                                Color(0x4AEF4444),
                                Color(0x386366F1)
                            ),
                            startX = size.width * 0.15f,
                            endX = size.width * 0.92f
                        ),
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = size.copy(
                            width = size.width - 4.dp.toPx(),
                            height = size.height
                        ),
                        cornerRadius = corner
                    )
                }
        ) {
            Surface(
                modifier = Modifier.matchParentSize(),
                shape = RoundedCornerShape(50),
                color = Color(0xFF141417),
                border = BorderStroke(
                    width = 0.85.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.08f),
                            Color(0x55FFB36B)
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Ask Siri",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color(0xFF8E8E93)
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = onInputChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                color = SiriTextPrimary
                            ),
                            cursorBrush = SolidColor(SiriSystemBlue),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSubmitText() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ask_siri_input")
                        )
                    }

                    if (inputText.isNotBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onSubmitText,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("send_query_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(SiriSystemBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right circular Microphone button (tap or hold to speak)
        val isListening = siriState == SiriState.LISTENING
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMicTap()
                        },
                        onLongPress = {
                            isHoldingMic = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onMicHoldStart()
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (isHoldingMic) {
                                isHoldingMic = false
                                onMicHoldEnd()
                            }
                        }
                    )
                }
                .testTag("siri_mic_button"),
            shape = CircleShape,
            color = if (isListening) SiriSystemBlue else Color(0xFF17171A),
            border = BorderStroke(
                0.75.dp,
                if (isListening) SiriSystemBlue else SiriGlassBorder
            )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Speak to Siri",
                    tint = if (isListening) Color.White else SiriTextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
