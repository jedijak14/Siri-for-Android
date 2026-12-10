package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.ActionIconType
import com.example.model.DeviceControlType
import com.example.model.SiriCardPayload
import com.example.model.SpecialPermissionType
import com.example.ui.theme.AppleDisplayFontFamily
import com.example.ui.theme.SiriGlassBorder
import com.example.ui.theme.SiriGlassCard
import com.example.ui.theme.SiriGlassCardElevated
import com.example.ui.theme.SiriGlassHighlight
import com.example.ui.theme.SiriOrbCyan
import com.example.ui.theme.SiriOrbSkyBlue
import com.example.ui.theme.SiriSystemBlue
import com.example.ui.theme.SiriSystemGreen
import com.example.ui.theme.SiriSystemIndigo
import com.example.ui.theme.SiriSystemOrange
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary
import com.example.ui.theme.SiriTextTertiary

/**
 * Apple iOS 27 Liquid Glass optical surface with luminous top specular refraction,
 * translucent depth gradient, and soft bottom edge catchlight.
 */
@Composable
fun SiriGlassSurface(
    modifier: Modifier = Modifier,
    glassTintLevel: Float = 0.65f,
    content: @Composable ColumnScope.() -> Unit
) {
    val topAlpha = (0.46f + glassTintLevel * 0.42f).coerceIn(0.42f, 0.92f)
    val midAlpha = (0.36f + glassTintLevel * 0.42f).coerceIn(0.32f, 0.88f)
    val bottomAlpha = (0.44f + glassTintLevel * 0.44f).coerceIn(0.40f, 0.92f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.44f),
                    SiriGlassBorder,
                    Color.White.copy(alpha = 0.24f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SiriGlassCardElevated.copy(alpha = topAlpha),
                            SiriGlassCard.copy(alpha = midAlpha),
                            Color(0xFF141519).copy(alpha = bottomAlpha)
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            content = content
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SiriResponseCardItem(
    payload: SiriCardPayload,
    glassTintLevel: Float = 0.65f,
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
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { -it / 4 }
    ) {
        when (payload) {
            is SiriCardPayload.TextResponse -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (!payload.title.isNullOrBlank()) {
                                Text(
                                    text = payload.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SiriTextSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Text(
                                text = payload.body,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SiriTextPrimary
                            )
                        }
                        if (!payload.copyableText.isNullOrBlank()) {
                            IconButton(
                                onClick = { onCopyText(payload.copyableText) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("copy_response_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = SiriTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            is SiriCardPayload.WeatherCard -> {
                AppleWeatherWidgetCard(card = payload, modifier = modifier)
            }

            is SiriCardPayload.TrafficCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SiriSystemGreen.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Traffic,
                                contentDescription = "Traffic",
                                tint = SiriSystemGreen,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.durationText,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = "${payload.destination} • ${payload.distanceText}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SiriSystemBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onNavigateMaps(payload.destination) }
                                .testTag("open_maps_traffic_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NearMe,
                                    contentDescription = "Navigate",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Maps",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            is SiriCardPayload.WebPictureCard -> {
                // Matches reference image 4 (right screen): clean rounded photo + crisp editorial caption below
                Column(
                    modifier = modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable {
                            payload.articleUrl?.let(onOpenUrl)
                        }
                ) {
                    AsyncImage(
                        model = payload.imageUrl,
                        contentDescription = payload.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(206.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF161619))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = payload.caption.ifBlank { payload.title },
                        style = MaterialTheme.typography.titleSmall,
                        color = SiriTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            is SiriCardPayload.InboxSummaryCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MailOutline,
                                contentDescription = payload.providerName,
                                tint = SiriSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = payload.providerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                        }
                        if (!payload.packageToOpen.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SiriGlassHighlight,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenPackage(payload.packageToOpen, payload.providerName) }
                            ) {
                                Text(
                                    text = "Open App",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SiriSystemBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (payload.items.isEmpty()) {
                        Text(
                            text = "No recent items found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SiriTextSecondary
                        )
                    } else {
                        payload.items.forEachIndexed { idx, item ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.senderOrTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SiriTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (item.timeLabel.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.timeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SiriTextTertiary
                                        )
                                    }
                                }
                                Text(
                                    text = item.subjectOrPreview,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SiriTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx < payload.items.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = SiriGlassHighlight
                                )
                            }
                        }
                    }
                }
            }

            is SiriCardPayload.TeslaControlCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0x33FF453A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = payload.vehicleName,
                                tint = Color(0xFFFF453A),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.vehicleName,
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TeslaChip(Icons.Rounded.LockOpen, "Unlock") { onTeslaAction("unlock") }
                        TeslaChip(Icons.Rounded.Lock, "Lock") { onTeslaAction("lock") }
                        TeslaChip(Icons.Rounded.Thermostat, "Climate") { onTeslaAction("climate") }
                        TeslaChip(Icons.AutoMirrored.Rounded.OpenInNew, "Open Tesla") {
                            onOpenPackage(payload.packageToOpen, "Tesla")
                        }
                    }
                }
            }

            is SiriCardPayload.DeviceControlCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    val icon = when (payload.controlType) {
                        DeviceControlType.FLASHLIGHT -> Icons.Rounded.FlashlightOn
                        DeviceControlType.VOLUME_MEDIA,
                        DeviceControlType.VOLUME_RING -> Icons.Rounded.VolumeUp
                        DeviceControlType.BRIGHTNESS -> Icons.Rounded.Brightness6
                        DeviceControlType.DO_NOT_DISTURB -> Icons.Rounded.DoNotDisturbOn
                    }
                    val accent = when (payload.controlType) {
                        DeviceControlType.FLASHLIGHT -> SiriSystemOrange
                        DeviceControlType.VOLUME_MEDIA,
                        DeviceControlType.VOLUME_RING -> SiriSystemBlue
                        DeviceControlType.BRIGHTNESS -> SiriOrbSkyBlue
                        DeviceControlType.DO_NOT_DISTURB -> SiriSystemIndigo
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = payload.title,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                        if (payload.isEnabled != null && payload.needsPermissionAction == null) {
                            Switch(
                                checked = payload.isEnabled,
                                onCheckedChange = { onToggleControl(payload.controlType, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SiriSystemGreen,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFF39393D)
                                ),
                                modifier = Modifier.testTag("device_control_switch_${payload.controlType.name.lowercase()}")
                            )
                        }
                    }

                    if (payload.sliderValue != null) {
                        var sliderPos by remember(payload.sliderValue) { mutableFloatStateOf(payload.sliderValue) }
                        Spacer(modifier = Modifier.height(10.dp))
                        Slider(
                            value = sliderPos,
                            onValueChange = {
                                sliderPos = it
                                onSliderControl(payload.controlType, it)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color(0xFF39393D)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (payload.needsPermissionAction != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onRequestSpecialPermission(payload.needsPermissionAction) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SiriSystemBlue,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("grant_special_permission_button")
                        ) {
                            Text(
                                text = when (payload.needsPermissionAction) {
                                    SpecialPermissionType.WRITE_SETTINGS -> "Allow System Brightness Access"
                                    SpecialPermissionType.DND_POLICY -> "Allow Do Not Disturb Control"
                                    SpecialPermissionType.NOTIFICATION_LISTENER -> "Enable Notification Access"
                                }
                            )
                        }
                    }
                }
            }

            is SiriCardPayload.TelemetryCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Text(
                        text = "Device Status",
                        style = MaterialTheme.typography.titleSmall,
                        color = SiriTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            icon = if (payload.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            label = "Battery",
                            value = "${payload.batteryPct}%" + if (payload.isCharging) " ⚡" else "",
                            tint = if (payload.batteryPct > 20) SiriSystemGreen else SiriSystemOrange,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            icon = Icons.Rounded.Wifi,
                            label = "Network",
                            value = payload.networkLabel,
                            tint = SiriSystemBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            icon = Icons.Rounded.VolumeUp,
                            label = "Media / Ring",
                            value = "${payload.mediaVolPct}% / ${payload.ringVolPct}%",
                            tint = SiriOrbCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            icon = Icons.Rounded.Storage,
                            label = "Free Storage",
                            value = payload.freeStorageGb,
                            tint = SiriSystemIndigo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            is SiriCardPayload.TimerCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = "Timer",
                            tint = SiriSystemOrange,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = SiriTextSecondary
                            )
                            Text(
                                text = formatSeconds(payload.remainingSeconds),
                                style = MaterialTheme.typography.displaySmall,
                                color = SiriTextPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SiriSystemOrange.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onToggleTimer(payload.id) }
                                    .padding(horizontal = 14.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (payload.isRunning) "Pause" else "Resume",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SiriSystemOrange
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SiriGlassHighlight,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { onResetTimer(payload.id) }
                                    .padding(horizontal = 12.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SiriTextSecondary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val progress = if (payload.totalSeconds > 0) {
                        payload.remainingSeconds.toFloat() / payload.totalSeconds.toFloat()
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = SiriSystemOrange,
                        trackColor = Color(0xFF39393D),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            is SiriCardPayload.AlarmCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Alarm",
                            tint = SiriSystemOrange,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = payload.timeText,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                    }
                }
            }

            is SiriCardPayload.AppActionCard -> {
                SiriGlassSurface(
                    modifier = modifier
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onAppActionClick(payload) },
                    glassTintLevel = glassTintLevel
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SiriSystemBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconForActionType(payload.iconType),
                                contentDescription = payload.title,
                                tint = SiriSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = payload.actionLabel,
                            tint = SiriTextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            is SiriCardPayload.RoutineProgressCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Text(
                        text = payload.routineName,
                        style = MaterialTheme.typography.titleMedium,
                        color = SiriTextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    payload.steps.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed step",
                                tint = SiriSystemGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextPrimary
                            )
                        }
                        if (idx < payload.steps.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 2.dp),
                                color = SiriGlassHighlight
                            )
                        }
                    }
                }
            }

            is SiriCardPayload.NotesCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Text(
                        text = "Reminders & Notes",
                        style = MaterialTheme.typography.titleMedium,
                        color = SiriTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (payload.notes.isEmpty()) {
                        Text(
                            text = "No reminders saved yet. Say \"Remind me to...\" to add one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SiriTextSecondary
                        )
                    } else {
                        payload.notes.forEachIndexed { idx, note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Complete reminder",
                                    tint = SiriSystemBlue,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { onDeleteNote(note.id) }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = note.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SiriTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < payload.notes.lastIndex) {
                                HorizontalDivider(color = SiriGlassHighlight)
                            }
                        }
                    }
                }
            }

            is SiriCardPayload.DictionaryCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Dictionary",
                                tint = SiriOrbCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = payload.word,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SiriTextPrimary
                            )
                            if (payload.phonetic.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = payload.phonetic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontStyle = FontStyle.Italic,
                                    color = SiriTextSecondary
                                )
                            }
                        }
                        if (payload.partOfSpeech.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SiriGlassHighlight
                            ) {
                                Text(
                                    text = payload.partOfSpeech,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SiriOrbCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = payload.definition,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SiriTextPrimary
                    )
                    if (payload.example.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "“${payload.example}”",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = SiriTextSecondary
                        )
                    }
                }
            }

            is SiriCardPayload.CalculationCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SiriSystemOrange.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = payload.expression,
                                tint = SiriSystemOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.expression,
                                style = MaterialTheme.typography.labelLarge,
                                color = SiriTextSecondary
                            )
                            Text(
                                text = payload.resultText,
                                fontFamily = AppleDisplayFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 34.sp,
                                lineHeight = 40.sp,
                                color = SiriTextPrimary
                            )
                            if (payload.subtitle.isNotBlank()) {
                                Text(
                                    text = payload.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SiriTextTertiary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onCopyText(payload.resultText) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy result",
                                tint = SiriTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            is SiriCardPayload.TranslationCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "Translate",
                                tint = SiriSystemBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = payload.targetLanguage,
                                style = MaterialTheme.typography.labelLarge,
                                color = SiriSystemBlue
                            )
                        }
                        IconButton(
                            onClick = { onCopyText(payload.translatedText) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy translation",
                                tint = SiriTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = payload.translatedText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = SiriTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = payload.sourceText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SiriTextSecondary
                    )
                }
            }

            is SiriCardPayload.SmsDraftCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Sms,
                                contentDescription = "SMS",
                                tint = SiriSystemGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = payload.recipientName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SiriTextPrimary
                                )
                                if (payload.phoneNumber.isNotBlank()) {
                                    Text(
                                        text = payload.phoneNumber,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SiriTextTertiary
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (payload.isSentDirectly) SiriSystemGreen.copy(alpha = 0.2f) else SiriGlassHighlight
                        ) {
                            Text(
                                text = if (payload.isSentDirectly) "Sent via SMS" else "Prepared in Messages",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (payload.isSentDirectly) SiriSystemGreen else SiriTextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = payload.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SiriTextPrimary
                    )
                }
            }

            is SiriCardPayload.PermissionPromptCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SiriSystemBlue.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = payload.title,
                                tint = SiriSystemBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payload.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { onRequestSpecialPermission(payload.permissionType) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SiriSystemBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("permission_prompt_card_button")
                    ) {
                        Text(
                            text = when (payload.permissionType) {
                                SpecialPermissionType.WRITE_SETTINGS -> "Allow System Brightness Access"
                                SpecialPermissionType.DND_POLICY -> "Allow Do Not Disturb Control"
                                else -> "Allow Permission"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            is SiriCardPayload.SetupLocalAiPromptCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(SiriSystemGreen.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Install Local AI",
                                tint = SiriSystemGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Install Fast On-Device AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onInstallLocalAi,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SiriSystemBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("install_local_ai_card_button")
                    ) {
                        Text(
                            text = "Install Qwen3 0.6B Fast (328 MB)",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            is SiriCardPayload.FlightStatusCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Flight,
                                contentDescription = "Flight",
                                tint = SiriOrbSkyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${payload.airline} ${payload.flightNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SiriSystemGreen.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = payload.status,
                                style = MaterialTheme.typography.labelMedium,
                                color = SiriSystemGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = payload.departureTime,
                                fontFamily = AppleDisplayFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 28.sp,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.departureAirport,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = payload.duration,
                                style = MaterialTheme.typography.labelMedium,
                                color = SiriTextTertiary
                            )
                            Text(
                                text = "✈️",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = payload.arrivalTime,
                                fontFamily = AppleDisplayFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 28.sp,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.arrivalAirport,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SiriTextSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = SiriGlassHighlight)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = payload.terminalGate,
                                style = MaterialTheme.typography.titleSmall,
                                color = SiriTextPrimary
                            )
                            Text(
                                text = payload.aircraft,
                                style = MaterialTheme.typography.labelMedium,
                                color = SiriTextTertiary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SiriGlassHighlight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenUrl(payload.trackingUrl) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Google Flights",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SiriSystemBlue
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Track",
                                    tint = SiriSystemBlue,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            is SiriCardPayload.RentalCarCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = "Rental Cars",
                                tint = SiriSystemOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Rental Cars",
                                style = MaterialTheme.typography.titleMedium,
                                color = SiriTextPrimary
                            )
                        }
                        Text(
                            text = payload.dates,
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextTertiary
                        )
                    }
                    Text(
                        text = payload.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SiriTextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    payload.options.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SiriGlassHighlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.category,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SiriTextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "• ${item.provider}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SiriOrbSkyBlue
                                        )
                                    }
                                    Text(
                                        text = item.modelName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SiriTextSecondary
                                    )
                                    Text(
                                        text = item.features,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SiriTextTertiary
                                    )
                                }
                                Text(
                                    text = item.dailyRate,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SiriSystemGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onOpenUrl(payload.bookingUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SiriSystemBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text("Search Deals on Google Travel")
                    }
                }
            }

            is SiriCardPayload.MediaPlaybackCard -> {
                SiriGlassSurface(modifier = modifier, glassTintLevel = glassTintLevel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1ED760)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = payload.appName,
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = payload.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFF1ED760)
                            )
                        }
                        payload.webFallbackUrl?.let { url ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SiriGlassHighlight,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onOpenUrl(url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Open App",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SiriTextPrimary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open",
                                        tint = SiriTextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = payload.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = SiriTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = payload.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SiriTextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onMediaCommand("previous") },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous Track",
                                tint = SiriTextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1ED760),
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable { onMediaCommand(if (payload.isPlaying) "pause" else "play") }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (payload.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (payload.isPlaying) "Pause" else "Play",
                                    tint = Color.Black,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(20.dp))
                        IconButton(
                            onClick = { onMediaCommand("next") },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next Track",
                                tint = SiriTextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Apple Weather widget matching reference image 2 (`image_df39860b.jpeg`).
 */
@Composable
fun AppleWeatherWidgetCard(
    card: SiriCardPayload.WeatherCard,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1D62E8),
                            Color(0xFF4CA5FA)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = card.city,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.NearMe,
                        contentDescription = "Location",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${card.tempF}°",
                    fontFamily = AppleDisplayFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 46.sp,
                    lineHeight = 52.sp,
                    letterSpacing = (-1.5).sp,
                    color = Color.White
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Icon(
                    imageVector = if (card.condition.contains("Clear", true)) Icons.Rounded.WbSunny else Icons.Rounded.Cloud,
                    contentDescription = card.condition,
                    tint = if (card.condition.contains("Clear", true)) Color(0xFFFFD60A) else Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = card.condition,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = "H:${card.highF}° L:${card.lowF}° • ${card.windMph} mph",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}

@Composable
private fun TeslaChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SiriGlassHighlight,
        border = BorderStroke(0.75.dp, SiriGlassBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = SiriTextPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = SiriTextPrimary)
        }
    }
}

@Composable
private fun TelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SiriGlassHighlight
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = SiriTextSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = SiriTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun iconForActionType(type: ActionIconType): ImageVector = when (type) {
    ActionIconType.PHONE -> Icons.Rounded.Call
    ActionIconType.MESSAGE -> Icons.Rounded.Sms
    ActionIconType.EMAIL -> Icons.Rounded.Email
    ActionIconType.APP -> Icons.Rounded.Apps
    ActionIconType.MAP -> Icons.Rounded.Map
    ActionIconType.MUSIC -> Icons.Rounded.MusicNote
    ActionIconType.CAMERA -> Icons.Rounded.CameraAlt
    ActionIconType.CALENDAR -> Icons.Rounded.Event
    ActionIconType.WEB -> Icons.Rounded.Public
    ActionIconType.SETTINGS -> Icons.Rounded.Settings
    ActionIconType.NOTE -> Icons.Rounded.NoteAlt
    ActionIconType.CAR -> Icons.Rounded.DirectionsCar
    ActionIconType.FLIGHT -> Icons.Rounded.Flight
}

private fun formatSeconds(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val hrs = s / 3600
    val mins = (s % 3600) / 60
    val secs = s % 60
    return if (hrs > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
}
