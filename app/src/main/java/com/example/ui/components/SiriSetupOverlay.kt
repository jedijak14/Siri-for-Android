package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.LocalAiState
import com.example.model.LocalModelOption
import com.example.model.SiriState
import com.example.ui.theme.SiriBackdropSurface
import com.example.ui.theme.SiriGlassBorder
import com.example.ui.theme.SiriGlassHighlight
import com.example.ui.theme.SiriOrbCyan
import com.example.ui.theme.SiriSystemBlue
import com.example.ui.theme.SiriSystemGreen
import com.example.ui.theme.SiriSystemOrange
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary
import com.example.ui.theme.SiriTextTertiary

/**
 * Multi-step Apple first-launch onboarding:
 * Step 0: "Welcome to Siri" with Liquid Glass Prism Orb
 * Step 1: Terms of Service & Siri Privacy Compliance
 * Step 2: Personalization Name, Direct Permissions, Power Button & Qwen3 0.6B Install
 */
@Composable
fun SiriSetupOverlay(
    initialName: String,
    initialTermsAccepted: Boolean,
    localAiState: LocalAiState,
    isDefaultAssistant: Boolean,
    hasDirectSmsAndCallPerms: Boolean,
    hasNotificationAccess: Boolean,
    onInstallLocalAi: (LocalModelOption) -> Unit,
    onCancelDownload: () -> Unit,
    onRequestDirectPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestDefaultAssistant: () -> Unit,
    onCompleteSetup: (userName: String, termsAccepted: Boolean, improveSiri: Boolean) -> Unit
) {
    var step by remember(initialTermsAccepted) {
        mutableIntStateOf(if (initialTermsAccepted) 2 else 0)
    }
    var name by remember(initialName) { mutableStateOf(initialName) }
    var agreedToTerms by remember(initialTermsAccepted) { mutableStateOf(initialTermsAccepted) }
    var improveSiri by remember { mutableStateOf(false) }
    var showDeclineDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000),
                        Color(0xFF070910),
                        Color(0xFF000000)
                    )
                )
            )
    ) {
        AnimatedContent(
            targetState = step,
            label = "setupStep",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
        ) { currentStep ->
            when (currentStep) {
                0 -> WelcomeStep(
                    onContinue = { step = 1 }
                )

                1 -> TermsOfServiceStep(
                    agreedToTerms = agreedToTerms,
                    onToggleAgreed = { agreedToTerms = it },
                    improveSiri = improveSiri,
                    onToggleImproveSiri = { improveSiri = it },
                    onAgreeAndContinue = {
                        if (agreedToTerms) {
                            step = 2
                            if (!localAiState.isDownloaded && !localAiState.isDownloading) {
                                onInstallLocalAi(LocalModelOption.QWEN3_0_6B_FAST)
                            }
                        } else {
                            agreedToTerms = true
                            step = 2
                            if (!localAiState.isDownloaded && !localAiState.isDownloading) {
                                onInstallLocalAi(LocalModelOption.QWEN3_0_6B_FAST)
                            }
                        }
                    },
                    onDecline = { showDeclineDialog = true }
                )

                else -> PersonalizeAndPermissionsStep(
                    name = name,
                    onNameChange = { name = it },
                    localAiState = localAiState,
                    isDefaultAssistant = isDefaultAssistant,
                    hasDirectSmsAndCallPerms = hasDirectSmsAndCallPerms,
                    hasNotificationAccess = hasNotificationAccess,
                    onInstallLocalAi = onInstallLocalAi,
                    onCancelDownload = onCancelDownload,
                    onRequestDirectPermissions = onRequestDirectPermissions,
                    onOpenNotificationAccess = onOpenNotificationAccess,
                    onRequestDefaultAssistant = onRequestDefaultAssistant,
                    onComplete = {
                        onCompleteSetup(name.trim(), true, improveSiri)
                    }
                )
            }
        }
    }

    if (showDeclineDialog) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            containerColor = SiriBackdropSurface,
            titleContentColor = SiriTextPrimary,
            textContentColor = SiriTextSecondary,
            title = { Text("Terms Required") },
            text = {
                Text("To use Siri and its on-device intelligence, voice, and connector features, you must agree to the Siri Terms of Service.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeclineDialog = false
                        agreedToTerms = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SiriSystemBlue, contentColor = Color.White)
                ) {
                    Text("Review Terms")
                }
            }
        )
    }
}

@Composable
private fun WelcomeStep(onContinue: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SiriTopGlassOrb(
                state = SiriState.IDLE,
                audioLevel = 0.35f,
                liveTranscript = "",
                onTap = {},
                onHoldStart = {},
                onHoldEnd = {},
                size = 132.dp
            )
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = "Welcome to Siri",
                style = MaterialTheme.typography.displayMedium,
                color = SiriTextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("welcome_to_siri_title")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Ask for anything. Control your device, read your messages and notifications, check weather and traffic, search Google & Maps, and connect your favorite apps.",
                style = MaterialTheme.typography.bodyLarge,
                color = SiriTextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Private On-Device AI",
                    tint = SiriOrbCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Powered by private on-device intelligence",
                    style = MaterialTheme.typography.labelMedium,
                    color = SiriTextTertiary
                )
            }

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_continue_button")
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TermsOfServiceStep(
    agreedToTerms: Boolean,
    onToggleAgreed: (Boolean) -> Unit,
    improveSiri: Boolean,
    onToggleImproveSiri: (Boolean) -> Unit,
    onAgreeAndContinue: () -> Unit,
    onDecline: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.PrivacyTip,
            contentDescription = "Terms and Privacy",
            tint = SiriSystemBlue,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Terms & Conditions",
            style = MaterialTheme.typography.displaySmall,
            color = SiriTextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("terms_title")
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Siri Terms of Service, Dictation & Privacy",
            style = MaterialTheme.typography.bodyMedium,
            color = SiriTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        SiriGlassSurface(
            modifier = Modifier.weight(1f),
            glassTintLevel = 0.72f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "1. On-Device Intelligence & Privacy",
                    style = MaterialTheme.typography.titleSmall,
                    color = SiriTextPrimary
                )
                Text(
                    text = "Siri runs Qwen3 0.6B locally on your Android device so voice queries, reminders, contacts, and device commands remain private on your phone. Web searches, weather, traffic routes, dictionary lookups, translations, and connected Google, Microsoft, or Tesla accounts only transmit the specific query you trigger.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SiriTextSecondary
                )

                HorizontalDivider(color = SiriGlassHighlight)

                Text(
                    text = "2. Direct Device Permissions",
                    style = MaterialTheme.typography.titleSmall,
                    color = SiriTextPrimary
                )
                Text(
                    text = "When you grant Microphone, Contacts, Calendar, Phone Calls, Call Log, SMS Messages, and Notification Listener access, Siri reads and acts on those items strictly when requested by you—such as reading unread texts, announcing live notifications, dialing contacts, or sending messages.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SiriTextSecondary
                )

                HorizontalDivider(color = SiriGlassHighlight)

                Text(
                    text = "3. Acceptance of Terms of Service",
                    style = MaterialTheme.typography.titleSmall,
                    color = SiriTextPrimary
                )
                Text(
                    text = "By tapping \"Agree & Continue\", you agree to the Siri Terms of Service and authorize on-device processing and optional live tool connections you enable in Settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SiriTextSecondary
                )

                HorizontalDivider(color = SiriGlassHighlight)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Improve Siri & Dictation",
                            style = MaterialTheme.typography.titleSmall,
                            color = SiriTextPrimary
                        )
                        Text(
                            text = "Optional diagnostic tuning (Not Now by default)",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextTertiary
                        )
                    }
                    Switch(
                        checked = improveSiri,
                        onCheckedChange = onToggleImproveSiri,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SiriSystemGreen)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onToggleAgreed(!agreedToTerms) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = agreedToTerms,
                onCheckedChange = onToggleAgreed,
                colors = CheckboxDefaults.colors(
                    checkedColor = SiriSystemBlue,
                    uncheckedColor = SiriTextSecondary,
                    checkmarkColor = Color.White
                ),
                modifier = Modifier.testTag("terms_checkbox")
            )
            Text(
                text = "I agree to the Siri Terms of Service & Privacy Policy",
                style = MaterialTheme.typography.bodyMedium,
                color = SiriTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(
                onClick = onDecline,
                modifier = Modifier.height(52.dp)
            ) {
                Text("Decline", color = SiriTextSecondary)
            }
            Button(
                onClick = onAgreeAndContinue,
                enabled = agreedToTerms,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black,
                    disabledContainerColor = Color(0xFF2C2C30),
                    disabledContentColor = SiriTextTertiary
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("terms_agree_button")
            ) {
                Text(
                    text = "Agree & Continue",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun PersonalizeAndPermissionsStep(
    name: String,
    onNameChange: (String) -> Unit,
    localAiState: LocalAiState,
    isDefaultAssistant: Boolean,
    hasDirectSmsAndCallPerms: Boolean,
    hasNotificationAccess: Boolean,
    onInstallLocalAi: (LocalModelOption) -> Unit,
    onCancelDownload: () -> Unit,
    onRequestDirectPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestDefaultAssistant: () -> Unit,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SiriTopGlassOrb(
            state = if (localAiState.isDownloading) SiriState.THINKING else SiriState.IDLE,
            audioLevel = 0.25f,
            liveTranscript = "",
            onTap = {},
            onHoldStart = {},
            onHoldEnd = {},
            size = 88.dp
        )

        Text(
            text = "Finish Setting Up Siri",
            style = MaterialTheme.typography.headlineSmall,
            color = SiriTextPrimary,
            textAlign = TextAlign.Center
        )

        // 1. Name
        SiriGlassSurface(glassTintLevel = 0.7f) {
            Text(
                text = "1. What should Siri call you?",
                style = MaterialTheme.typography.titleMedium,
                color = SiriTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                placeholder = { Text("Enter your first name (e.g. Alex)") },
                leadingIcon = {
                    Icon(Icons.Rounded.Person, contentDescription = "Your Name", tint = SiriSystemBlue)
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SiriTextPrimary,
                    unfocusedTextColor = SiriTextPrimary,
                    focusedBorderColor = SiriSystemBlue,
                    unfocusedBorderColor = SiriGlassBorder,
                    cursorColor = SiriSystemBlue
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_name_input")
            )
        }

        // 2. Direct Device Permissions
        SiriGlassSurface(glassTintLevel = 0.7f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (hasDirectSmsAndCallPerms) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                    contentDescription = "Direct Permissions",
                    tint = if (hasDirectSmsAndCallPerms) SiriSystemGreen else SiriSystemBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "2. Direct Phone Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        color = SiriTextPrimary
                    )
                    Text(
                        text = "Mic, Contacts, Calendar, Direct SMS, Direct Calls & Call Log",
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriTextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRequestDirectPermissions,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasDirectSmsAndCallPerms) SiriSystemGreen.copy(alpha = 0.22f) else SiriSystemBlue,
                        contentColor = if (hasDirectSmsAndCallPerms) SiriSystemGreen else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("setup_direct_permissions_button")
                ) {
                    Text(if (hasDirectSmsAndCallPerms) "Granted" else "Allow Direct Access")
                }

                OutlinedButton(
                    onClick = onOpenNotificationAccess,
                    border = BorderStroke(0.75.dp, if (hasNotificationAccess) SiriSystemGreen else SiriGlassBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Notifications",
                        tint = if (hasNotificationAccess) SiriSystemGreen else SiriTextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (hasNotificationAccess) "Alerts On" else "Alerts",
                        color = if (hasNotificationAccess) SiriSystemGreen else SiriTextPrimary
                    )
                }
            }
        }

        // 3. Fast On-Device AI Model
        SiriGlassSurface(glassTintLevel = 0.7f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (localAiState.isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                    contentDescription = "Small AI Model",
                    tint = if (localAiState.isDownloaded) SiriSystemGreen else SiriSystemBlue,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "3. Fast Small On-Device AI",
                        style = MaterialTheme.typography.titleMedium,
                        color = SiriTextPrimary
                    )
                    Text(
                        text = "Qwen3 0.6B Fast (${LocalModelOption.QWEN3_0_6B_FAST.sizeLabel}) • Built-in, zero API keys",
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriTextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            when {
                localAiState.isDownloading -> {
                    LinearProgressIndicator(
                        progress = { localAiState.downloadProgress.coerceIn(0f, 1f) },
                        color = SiriSystemBlue,
                        trackColor = Color(0xFF39393D),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Installing ${localAiState.downloadedMb} / ${localAiState.totalMb} MB…",
                            style = MaterialTheme.typography.labelMedium,
                            color = SiriTextSecondary
                        )
                        TextButton(onClick = onCancelDownload) {
                            Text("Cancel", color = SiriSystemOrange)
                        }
                    }
                }
                localAiState.isDownloaded -> {
                    Text(
                        text = if (localAiState.isModelReady) "Qwen3 0.6B installed & ready" else "Qwen3 0.6B downloaded",
                        style = MaterialTheme.typography.labelLarge,
                        color = SiriSystemGreen
                    )
                }
                else -> {
                    Button(
                        onClick = { onInstallLocalAi(LocalModelOption.QWEN3_0_6B_FAST) },
                        colors = ButtonDefaults.buttonColors(containerColor = SiriSystemBlue, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("setup_install_ai_button")
                    ) {
                        Text("Install Fast Small AI (328 MB)")
                    }
                }
            }
        }

        // 4. Power Button Default Assistant
        SiriGlassSurface(glassTintLevel = 0.7f) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDefaultAssistant) SiriSystemGreen.copy(alpha = 0.2f) else SiriSystemBlue.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDefaultAssistant) Icons.Rounded.CheckCircle else Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Power Button",
                        tint = if (isDefaultAssistant) SiriSystemGreen else SiriSystemBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("4. Power Button Launch", style = MaterialTheme.typography.titleMedium, color = SiriTextPrimary)
                    Text(
                        text = if (isDefaultAssistant) "Default Digital Assistant active" else "Set Siri as Default Assistant App",
                        style = MaterialTheme.typography.labelMedium,
                        color = SiriTextSecondary
                    )
                }
                if (!isDefaultAssistant) {
                    TextButton(
                        onClick = onRequestDefaultAssistant,
                        modifier = Modifier.testTag("setup_default_assistant_button")
                    ) {
                        Text("Enable", color = SiriSystemBlue)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onComplete,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("setup_continue_button")
        ) {
            Text(
                text = if (localAiState.isDownloading) "Continue While Installing" else "Start Using Siri",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
