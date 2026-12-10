package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.ConnectorConfig
import com.example.model.ConnectorType
import com.example.model.ConnectorVendor
import com.example.model.LocalAiState
import com.example.model.LocalModelOption
import com.example.model.Qwen3Voice
import com.example.model.SiriSettings
import com.example.ui.theme.SiriBackdropSurface
import com.example.ui.theme.SiriGlassBorder
import com.example.ui.theme.SiriGlassCard
import com.example.ui.theme.SiriGlassCardElevated
import com.example.ui.theme.SiriGlassHighlight
import com.example.ui.theme.SiriOrbCyan
import com.example.ui.theme.SiriSystemBlue
import com.example.ui.theme.SiriSystemGreen
import com.example.ui.theme.SiriSystemIndigo
import com.example.ui.theme.SiriSystemOrange
import com.example.ui.theme.SiriSystemRed
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary
import com.example.ui.theme.SiriTextTertiary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SiriSettingsSheet(
    settings: SiriSettings,
    localAiState: LocalAiState,
    isDefaultAssistant: Boolean,
    hasContactsPermission: Boolean,
    hasCalendarPermission: Boolean,
    hasDirectSmsAndCallPerms: Boolean,
    hasNotificationAccess: Boolean,
    onSaveSettings: (SiriSettings) -> Unit,
    onUpdateConnector: (ConnectorConfig) -> Unit,
    onOpenConnectorApp: (ConnectorType) -> Unit,
    onDownloadLocalModel: (LocalModelOption, Boolean) -> Unit,
    onCancelLocalDownload: () -> Unit,
    onLoadLocalModel: (LocalModelOption, Boolean) -> Unit,
    onDeleteLocalModel: (LocalModelOption) -> Unit,
    onRequestDefaultAssistant: () -> Unit,
    onOpenPowerButtonSettings: () -> Unit,
    onRequestContactsAndCalendar: () -> Unit,
    onRequestDirectPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRunRoutine: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var userName by remember(settings.userName) { mutableStateOf(settings.userName) }
    var selectedLocalModel by remember(settings.selectedLocalModel) { mutableStateOf(settings.selectedLocalModel) }
    var useGpu by remember(settings.useGpuForLocalAi) { mutableStateOf(settings.useGpuForLocalAi) }
    var speakResponses by remember(settings.speakResponses) { mutableStateOf(settings.speakResponses) }
    var useQwen3Tts by remember(settings.useQwen3Tts) { mutableStateOf(settings.useQwen3Tts) }
    var selectedVoice by remember(settings.selectedQwen3Voice) { mutableStateOf(settings.selectedQwen3Voice) }
    var continuousVoice by remember(settings.continuousVoiceConversation) { mutableStateOf(settings.continuousVoiceConversation) }
    var autoListen by remember(settings.autoListenOnLaunch) { mutableStateOf(settings.autoListenOnLaunch) }
    var glassTint by remember(settings.glassTintLevel) { mutableFloatStateOf(settings.glassTintLevel) }
    var editingConnector by remember { mutableStateOf<ConnectorConfig?>(null) }

    fun currentDraft() = settings.copy(
        userName = userName.trim(),
        selectedLocalModel = selectedLocalModel,
        useGpuForLocalAi = useGpu,
        speakResponses = speakResponses,
        useQwen3Tts = useQwen3Tts,
        selectedQwen3Voice = selectedVoice,
        continuousVoiceConversation = continuousVoice,
        autoListenOnLaunch = autoListen,
        glassTintLevel = glassTint
    )

    ModalBottomSheet(
        onDismissRequest = {
            onSaveSettings(currentDraft())
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = SiriBackdropSurface,
        contentColor = SiriTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Siri & Connectors",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SiriTextPrimary
                )
                TextButton(
                    onClick = {
                        onSaveSettings(currentDraft())
                        onDismiss()
                    },
                    modifier = Modifier.testTag("settings_done_button")
                ) {
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.titleMedium,
                        color = SiriSystemBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section 1: Personalization
            SettingsSectionLabel("YOUR NAME")
            SettingsGroupCard {
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("First Name for Greetings") },
                    placeholder = { Text("e.g. Alex") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Person, contentDescription = "Name", tint = SiriSystemBlue)
                    },
                    singleLine = true,
                    colors = siriFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("user_name_input")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 2: Power Button & Default Assistant
            SettingsSectionLabel("SIDE / POWER BUTTON ACTIVATION")
            SettingsGroupCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDefaultAssistant) SiriSystemGreen.copy(alpha = 0.2f)
                                else SiriSystemBlue.copy(alpha = 0.2f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDefaultAssistant) Icons.Rounded.CheckCircle else Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Power button status",
                            tint = if (isDefaultAssistant) SiriSystemGreen else SiriSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDefaultAssistant) "Default Digital Assistant Active"
                            else "Set as Default Assistant",
                            style = MaterialTheme.typography.titleMedium,
                            color = SiriTextPrimary
                        )
                        Text(
                            text = if (isDefaultAssistant)
                                "Holding your Power button launches the iOS 27 Siri overlay."
                            else
                                "Set Siri as Default Assistant in Settings so holding the Power button launches it.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SiriTextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRequestDefaultAssistant,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SiriSystemBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("set_default_assistant_button")
                    ) {
                        Text(if (isDefaultAssistant) "Assistant Settings" else "Set Default Assistant")
                    }
                    OutlinedButton(
                        onClick = onOpenPowerButtonSettings,
                        border = BorderStroke(1.dp, SiriGlassBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("power_gesture_settings_button")
                    ) {
                        Text("Power Gesture", color = SiriTextPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 3: Small Fast On-Device AI (Default — No API Key)
            SettingsSectionLabel("ON-DEVICE SMALL AI (DEFAULT)")
            SettingsGroupCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = "Local AI",
                        tint = SiriSystemGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Built-in Private Intelligence",
                            style = MaterialTheme.typography.titleMedium,
                            color = SiriTextPrimary
                        )
                        Text(
                            text = "No API key needed. Qwen3 0.6B runs locally on your phone.",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LocalModelOption.entries.forEach { opt ->
                        val isSel = selectedLocalModel == opt
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                selectedLocalModel = opt
                                onSaveSettings(currentDraft())
                            },
                            label = { Text("${opt.displayName} • ${opt.sizeLabel}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SiriGlassCardElevated,
                                selectedLabelColor = SiriTextPrimary,
                                containerColor = SiriGlassHighlight,
                                labelColor = SiriTextSecondary
                            ),
                            border = BorderStroke(
                                0.75.dp,
                                if (isSel) SiriSystemBlue else SiriGlassBorder
                            ),
                            modifier = Modifier.testTag("local_model_${opt.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GPU Acceleration (Fallback to CPU)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SiriTextSecondary
                    )
                    Switch(
                        checked = useGpu,
                        onCheckedChange = {
                            useGpu = it
                            onSaveSettings(currentDraft())
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SiriSystemGreen
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (localAiState.isDownloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { localAiState.downloadProgress.coerceIn(0f, 1f) },
                            color = SiriSystemBlue,
                            trackColor = Color(0xFF39393D),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Installing ${localAiState.downloadedMb} / ${localAiState.totalMb} MB (${(localAiState.downloadProgress * 100).toInt()}%)",
                                style = MaterialTheme.typography.labelMedium,
                                color = SiriTextSecondary
                            )
                            TextButton(onClick = onCancelLocalDownload) {
                                Text("Cancel", color = SiriSystemRed)
                            }
                        }
                    }
                } else if (localAiState.isDownloaded && localAiState.selectedModel == selectedLocalModel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onLoadLocalModel(selectedLocalModel, useGpu) },
                            enabled = !localAiState.isModelLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (localAiState.isModelReady) SiriSystemGreen.copy(alpha = 0.22f) else SiriSystemBlue,
                                contentColor = if (localAiState.isModelReady) SiriSystemGreen else Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("load_local_ai_button")
                        ) {
                            Text(
                                text = when {
                                    localAiState.isModelLoading -> "Loading Engine…"
                                    localAiState.isModelReady -> "Ready (On-Device)"
                                    else -> "Load Fast AI"
                                }
                            )
                        }
                        IconButton(
                            onClick = { onDeleteLocalModel(selectedLocalModel) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_local_ai_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete downloaded model",
                                tint = SiriSystemRed
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            onSaveSettings(currentDraft())
                            onDownloadLocalModel(selectedLocalModel, useGpu)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SiriSystemBlue,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("download_local_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install ${selectedLocalModel.displayName} (${selectedLocalModel.sizeLabel})")
                    }
                }

                if (!localAiState.error.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = localAiState.error,
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriSystemOrange
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 4: Google Connectors
            SettingsSectionLabel("GOOGLE CONNECTORS & INBOXES")
            SettingsGroupCard {
                val googleConnectors = ConnectorType.entries.filter { it.vendor == ConnectorVendor.GOOGLE }
                googleConnectors.forEachIndexed { idx, type ->
                    val cfg = settings.connectors[type] ?: ConnectorConfig(type)
                    ConnectorRow(
                        config = cfg,
                        onClick = { editingConnector = cfg }
                    )
                    if (idx < googleConnectors.lastIndex) {
                        HorizontalDivider(color = SiriGlassHighlight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 5: Microsoft & Teams Connectors
            SettingsSectionLabel("MICROSOFT CONNECTORS & TEAMS")
            SettingsGroupCard {
                val msConnectors = ConnectorType.entries.filter { it.vendor == ConnectorVendor.MICROSOFT }
                msConnectors.forEachIndexed { idx, type ->
                    val cfg = settings.connectors[type] ?: ConnectorConfig(type)
                    ConnectorRow(
                        config = cfg,
                        onClick = { editingConnector = cfg }
                    )
                    if (idx < msConnectors.lastIndex) {
                        HorizontalDivider(color = SiriGlassHighlight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 6: Vehicle & Direct Phone Access (Tesla, Contacts, Calendar, SMS, Calls, Notifications)
            SettingsSectionLabel("VEHICLE & DIRECT PHONE ACCESS")
            SettingsGroupCard {
                val teslaCfg = settings.connectors[ConnectorType.TESLA] ?: ConnectorConfig(ConnectorType.TESLA)
                ConnectorRow(
                    config = teslaCfg,
                    onClick = { editingConnector = teslaCfg }
                )
                HorizontalDivider(color = SiriGlassHighlight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRequestContactsAndCalendar() }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Contacts,
                        contentDescription = "Contacts & Calendar",
                        tint = SiriSystemBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Contacts & Device Calendar", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                        Text(
                            text = if (hasContactsPermission && hasCalendarPermission)
                                "Granted for calling, messaging & schedule"
                            else "Tap to allow Contacts & Calendar lookup",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextSecondary
                        )
                    }
                    Text(
                        text = if (hasContactsPermission && hasCalendarPermission) "Active" else "Allow",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasContactsPermission && hasCalendarPermission) SiriSystemGreen else SiriSystemBlue
                    )
                }
                HorizontalDivider(color = SiriGlassHighlight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRequestDirectPermissions() }
                        .padding(vertical = 10.dp)
                        .testTag("settings_direct_sms_calls_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = "Direct SMS & Calls",
                        tint = if (hasDirectSmsAndCallPerms) SiriSystemGreen else SiriSystemBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Direct SMS, Calls & Call Log", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                        Text(
                            text = if (hasDirectSmsAndCallPerms)
                                "Siri can read/send SMS, place calls & check call history"
                            else "Tap to grant direct SMS, Calling & Call Log access",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextSecondary
                        )
                    }
                    Text(
                        text = if (hasDirectSmsAndCallPerms) "Active" else "Allow",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasDirectSmsAndCallPerms) SiriSystemGreen else SiriSystemBlue
                    )
                }
                HorizontalDivider(color = SiriGlassHighlight)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenNotificationAccess() }
                        .padding(vertical = 10.dp)
                        .testTag("settings_notification_access_row"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Live Notifications",
                        tint = if (hasNotificationAccess) SiriSystemGreen else SiriSystemBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Notification Reader", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                        Text(
                            text = if (hasNotificationAccess)
                                "Enabled — Siri can read incoming alerts aloud"
                            else "Tap to enable Notification Access in Android Settings",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextSecondary
                        )
                    }
                    Text(
                        text = if (hasNotificationAccess) "Active" else "Enable",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (hasNotificationAccess) SiriSystemGreen else SiriSystemBlue
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 7: iOS 27 Liquid Glass & Voice
            SettingsSectionLabel("iOS 27 LIQUID GLASS & VOICE")
            SettingsGroupCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Speak responses",
                            tint = SiriSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Speak Responses", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                            Text("Read Siri answers aloud", style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
                        }
                    }
                    Switch(
                        checked = speakResponses,
                        onCheckedChange = { speakResponses = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SiriSystemGreen
                        )
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SiriGlassHighlight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Qwen 3 TTS",
                            tint = SiriSystemGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Qwen 3 Neural Voice", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                            Text("High-fidelity natural conversation voice", style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
                        }
                    }
                    Switch(
                        checked = useQwen3Tts,
                        onCheckedChange = { useQwen3Tts = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SiriSystemGreen
                        )
                    )
                }

                if (useQwen3Tts) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Select Neural Voice Profile",
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriTextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Qwen3Voice.entries.forEach { voice ->
                            val selected = selectedVoice == voice
                            FilterChip(
                                selected = selected,
                                onClick = { selectedVoice = voice },
                                label = { Text(voice.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SiriSystemGreen.copy(alpha = 0.25f),
                                    selectedLabelColor = SiriSystemGreen,
                                    containerColor = Color(0xFF1C1C22),
                                    labelColor = SiriTextPrimary
                                )
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SiriGlassHighlight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Continuous voice",
                            tint = SiriSystemBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Continuous Voice Conversations", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                            Text("Listen automatically after speaking", style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
                        }
                    }
                    Switch(
                        checked = continuousVoice,
                        onCheckedChange = { continuousVoice = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SiriSystemGreen
                        )
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SiriGlassHighlight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Auto listen",
                            tint = SiriOrbCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Auto-Listen on Power Hold", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                            Text("Start listening immediately", style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
                        }
                    }
                    Switch(
                        checked = autoListen,
                        onCheckedChange = { autoListen = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SiriSystemGreen
                        )
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = SiriGlassHighlight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Liquid Glass Tint",
                        style = MaterialTheme.typography.titleSmall,
                        color = SiriTextPrimary
                    )
                    Text(
                        text = when {
                            glassTint < 0.3f -> "Clear"
                            glassTint > 0.75f -> "Tinted"
                            else -> "Balanced"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriTextSecondary
                    )
                }
                Slider(
                    value = glassTint,
                    onValueChange = { glassTint = it },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = SiriSystemBlue,
                        inactiveTrackColor = Color(0xFF39393D)
                    )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Section 8: Multi-Action Routines
            SettingsSectionLabel("SIRI SHORTCUTS (MULTI-ACTION)")
            SettingsGroupCard {
                val routines = listOf(
                    "Morning Briefing" to "Device telemetry, time, and reminders",
                    "Goodnight Mode" to "Dim brightness, DND check, 7:00 AM alarm",
                    "Focus Mode" to "Silence media & enable Do Not Disturb",
                    "Flashlight Check" to "Toggle hardware flashlight immediately"
                )
                routines.forEachIndexed { idx, (name, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSaveSettings(currentDraft())
                                onDismiss()
                                onRunRoutine(name)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = name,
                            tint = SiriSystemOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                            Text(desc, style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
                        }
                        Text(
                            text = "Run",
                            style = MaterialTheme.typography.labelLarge,
                            color = SiriSystemBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (idx < routines.lastIndex) {
                        HorizontalDivider(color = SiriGlassHighlight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }

    editingConnector?.let { cfg ->
        ConnectorConfigDialog(
            initial = cfg,
            onSave = { updated ->
                onUpdateConnector(updated)
                editingConnector = null
            },
            onOpenApp = {
                onOpenConnectorApp(cfg.type)
                editingConnector = null
            },
            onDismiss = { editingConnector = null }
        )
    }
}

@Composable
private fun ConnectorRow(
    config: ConnectorConfig,
    onClick: () -> Unit
) {
    val icon = connectorIcon(config.type)
    val tint = connectorTint(config.type)
    val statusText = when {
        config.oauthToken.isNotBlank() -> "Live Inbox"
        config.enabled -> "App Ready"
        else -> "Off"
    }
    val statusColor = when {
        config.oauthToken.isNotBlank() -> SiriSystemGreen
        config.enabled -> SiriSystemBlue
        else -> SiriTextTertiary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
            .testTag("connector_row_${config.type.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = config.type.title, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = config.type.title, style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
            Text(text = config.type.subtitle, style = MaterialTheme.typography.labelMedium, color = SiriTextSecondary)
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Configure",
            tint = SiriTextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ConnectorConfigDialog(
    initial: ConnectorConfig,
    onSave: (ConnectorConfig) -> Unit,
    onOpenApp: () -> Unit,
    onDismiss: () -> Unit
) {
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }
    var accountLabel by remember(initial) { mutableStateOf(initial.accountLabel) }
    var token by remember(initial) { mutableStateOf(initial.oauthToken) }
    var secondaryId by remember(initial) { mutableStateOf(initial.vehicleOrTenantId) }

    val supportsToken = initial.type != ConnectorType.GOOGLE_MAPS && initial.type != ConnectorType.GOOGLE_SEARCH

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SiriBackdropSurface,
        titleContentColor = SiriTextPrimary,
        textContentColor = SiriTextPrimary,
        title = {
            Text(text = initial.type.title, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = initial.type.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SiriTextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Connector", style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SiriSystemGreen)
                    )
                }

                if (supportsToken) {
                    OutlinedTextField(
                        value = accountLabel,
                        onValueChange = { accountLabel = it },
                        label = {
                            Text(if (initial.type == ConnectorType.TESLA) "Vehicle Name (e.g. Model 3)" else "Account Email / Label")
                        },
                        singleLine = true,
                        colors = siriFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = {
                            Text(
                                when (initial.type.vendor) {
                                    ConnectorVendor.MICROSOFT -> "Microsoft Graph Bearer Token (Optional)"
                                    ConnectorVendor.GOOGLE -> "Google OAuth Token (Optional)"
                                    ConnectorVendor.VEHICLE_SYSTEM -> "Tesla Fleet Access Token (Optional)"
                                }
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = siriFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (initial.type == ConnectorType.TESLA) {
                        OutlinedTextField(
                            value = secondaryId,
                            onValueChange = { secondaryId = it },
                            label = { Text("Tesla Vehicle ID / VIN") },
                            singleLine = true,
                            colors = siriFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (initial.type.packageName != null) {
                    OutlinedButton(
                        onClick = onOpenApp,
                        border = BorderStroke(0.75.dp, SiriGlassBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open ${initial.type.title} App", color = SiriSystemBlue)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            enabled = enabled,
                            accountLabel = accountLabel.trim(),
                            oauthToken = token.trim(),
                            vehicleOrTenantId = secondaryId.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SiriSystemBlue, contentColor = Color.White)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SiriTextSecondary)
            }
        }
    )
}

private fun connectorIcon(type: ConnectorType): ImageVector = when (type) {
    ConnectorType.GMAIL, ConnectorType.OUTLOOK -> Icons.Rounded.Email
    ConnectorType.GOOGLE_CALENDAR -> Icons.Rounded.Event
    ConnectorType.GOOGLE_DRIVE, ConnectorType.ONEDRIVE -> Icons.Rounded.CloudQueue
    ConnectorType.GOOGLE_MAPS -> Icons.Rounded.Map
    ConnectorType.GOOGLE_SEARCH -> Icons.Rounded.Public
    ConnectorType.MICROSOFT_TEAMS -> Icons.Rounded.Forum
    ConnectorType.MICROSOFT_TODO -> Icons.Rounded.TaskAlt
    ConnectorType.TESLA -> Icons.Rounded.DirectionsCar
}

private fun connectorTint(type: ConnectorType): Color = when (type) {
    ConnectorType.GMAIL -> SiriSystemRed
    ConnectorType.GOOGLE_CALENDAR -> SiriSystemBlue
    ConnectorType.GOOGLE_DRIVE -> SiriSystemGreen
    ConnectorType.GOOGLE_MAPS -> SiriSystemGreen
    ConnectorType.GOOGLE_SEARCH -> SiriOrbCyan
    ConnectorType.OUTLOOK -> SiriSystemBlue
    ConnectorType.MICROSOFT_TEAMS -> SiriSystemIndigo
    ConnectorType.ONEDRIVE -> SiriSystemBlue
    ConnectorType.MICROSOFT_TODO -> SiriOrbCyan
    ConnectorType.TESLA -> SiriSystemRed
}

@Composable
private fun SettingsSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = SiriTextSecondary,
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SiriGlassCard,
        border = BorderStroke(0.75.dp, SiriGlassBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
private fun siriFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SiriTextPrimary,
    unfocusedTextColor = SiriTextPrimary,
    focusedBorderColor = SiriSystemBlue,
    unfocusedBorderColor = SiriGlassBorder,
    focusedLabelColor = SiriSystemBlue,
    unfocusedLabelColor = SiriTextSecondary,
    cursorColor = SiriSystemBlue
)
