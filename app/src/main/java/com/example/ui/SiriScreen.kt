package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.assistant.AssistantRoleHelper
import com.example.model.SiriState
import com.example.model.SpecialPermissionType
import com.example.ui.components.SiriAskBar
import com.example.ui.components.SiriGlassSurface
import com.example.ui.components.SiriHistoryView
import com.example.ui.components.SiriResponseCardItem
import com.example.ui.components.SiriSettingsSheet
import com.example.ui.components.SiriSetupOverlay
import com.example.ui.components.SiriTopGlassOrb
import com.example.ui.components.SiriTopOverlayAnswerSheet
import com.example.ui.theme.SiriBackdropSurface
import com.example.ui.theme.SiriGlassBorder
import com.example.ui.theme.SiriGlassCard
import com.example.ui.theme.SiriGlassCardElevated
import com.example.ui.theme.SiriSystemBlue
import com.example.ui.theme.SiriSystemGreen
import com.example.ui.theme.SiriSystemIndigo
import com.example.ui.theme.SiriSystemOrange
import com.example.ui.theme.SiriSystemRed
import com.example.ui.theme.SiriTextPrimary
import com.example.ui.theme.SiriTextSecondary

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SiriScreen(
    uiState: SiriUiState,
    isOverlayMode: Boolean,
    autoListenOnEnter: Boolean,
    onDismissOverlay: () -> Unit,
    viewModel: SiriViewModel
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var typedInput by remember { mutableStateOf("") }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatuses()
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startListening()
        }
    }

    val contactsCalendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemStatuses()
    }

    val directPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshSystemStatuses()
    }

    fun requestAllDirectPermissions() {
        directPermissionsLauncher.launch(
            arrayOf(
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.READ_SMS,
                Manifest.permission.SEND_SMS,
                Manifest.permission.CALL_PHONE,
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.RECORD_AUDIO
            )
        )
    }



    fun requestMicAndListen() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.toggleListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun requestMicHoldStart() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            viewModel.startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openNotificationAccessSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    LaunchedEffect(autoListenOnEnter) {
        if (autoListenOnEnter && uiState.settings.autoListenOnLaunch) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                viewModel.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(uiState.turns.size, uiState.turns.lastOrNull()?.siriReply) {
        if (uiState.turns.isNotEmpty()) {
            listState.animateScrollToItem(uiState.turns.lastIndex)
        }
    }

    LaunchedEffect(uiState.statusToast) {
        if (uiState.statusToast != null) {
            kotlinx.coroutines.delay(2600)
            viewModel.clearToast()
        }
    }

    // First-launch Apple Setup Wizard (Welcome -> Terms of Service -> Personalize, Direct Perms & Qwen3 Install)
    if (!isOverlayMode && !uiState.settings.setupCompleted) {
        SiriSetupOverlay(
            initialName = uiState.settings.userName,
            initialTermsAccepted = uiState.settings.termsAccepted,
            localAiState = uiState.localAiState,
            isDefaultAssistant = uiState.isDefaultAssistant,
            hasDirectSmsAndCallPerms = uiState.hasDirectSmsAndCallPerms,
            hasNotificationAccess = uiState.hasNotificationAccess,
            onInstallLocalAi = { opt ->
                viewModel.downloadLocalModel(opt, uiState.settings.useGpuForLocalAi)
            },
            onCancelDownload = viewModel::cancelLocalDownload,
            onRequestDirectPermissions = { requestAllDirectPermissions() },
            onOpenNotificationAccess = { openNotificationAccessSettings() },
            onRequestDefaultAssistant = {
                roleLauncher.launch(AssistantRoleHelper.createDefaultAssistantIntent(context))
            },
            onCompleteSetup = { name, termsAccepted, improveSiri ->
                viewModel.completeSetup(name, termsAccepted, improveSiri)
            }
        )
        return
    }

    if (uiState.showHistoryScreen && !isOverlayMode) {
        BackHandler { viewModel.closeHistory() }
        SiriHistoryView(
            history = uiState.historyItems,
            onSelectHistoryItem = { item ->
                viewModel.closeHistory()
                viewModel.submitQuery(item.title)
            },
            onNewChat = { viewModel.startNewConversation() },
            onOpenSettings = { viewModel.openSettings() },
            onCloseHistory = { viewModel.closeHistory() }
        )
        if (uiState.showSettingsSheet) {
            SiriSettingsHost(
                uiState = uiState,
                viewModel = viewModel,
                onLaunchDefaultAssistantPicker = {
                    roleLauncher.launch(AssistantRoleHelper.createDefaultAssistantIntent(context))
                },
                onRequestContactsCalendar = {
                    contactsCalendarLauncher.launch(
                        arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALENDAR)
                    )
                },
                onRequestDirectPermissions = { requestAllDirectPermissions() },
                onOpenNotificationAccess = { openNotificationAccessSettings() }
            )
        }
        return
    }

    // OVERLAY MODE (Power button launch): Matches reference images 1 & 2
    if (isOverlayMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x73000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismissOverlay() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val latestTurn = uiState.turns.lastOrNull()
                if (latestTurn == null || uiState.siriState == SiriState.LISTENING || uiState.siriState == SiriState.THINKING) {
                    SiriTopGlassOrb(
                        state = uiState.siriState,
                        audioLevel = uiState.audioLevel,
                        liveTranscript = uiState.liveTranscript,
                        onTap = { requestMicAndListen() },
                        onHoldStart = { requestMicHoldStart() },
                        onHoldEnd = {
                            if (uiState.siriState == SiriState.LISTENING) {
                                viewModel.stopListeningAndSubmit()
                            }
                        },
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                    )
                } else {
                    SiriTopOverlayAnswerSheet(
                        userQuery = latestTurn.userQuery,
                        replyText = latestTurn.siriReply,
                        cards = latestTurn.cards,
                        glassTintLevel = uiState.settings.glassTintLevel,
                        onToggleControl = viewModel::onToggleDeviceControl,
                        onSliderControl = viewModel::onSliderDeviceControl,
                        onRequestSpecialPermission = { perm ->
                            runCatching {
                                context.startActivity(viewModel.createSpecialPermissionIntent(perm))
                            }
                        },
                        onToggleTimer = viewModel::onToggleTimer,
                        onResetTimer = viewModel::onResetTimer,
                        onDeleteNote = viewModel::onDeleteNote,
                        onCopyText = viewModel::copyText,
                        onInstallLocalAi = viewModel::installDefaultLocalAi,
                        onAppActionClick = viewModel::handleAppActionClick,
                        onNavigateMaps = viewModel::navigateMaps,
                        onOpenUrl = viewModel::openUrl,
                        onOpenPackage = viewModel::openPackage,
                        onTeslaAction = viewModel::triggerTeslaAction,
                        onMediaCommand = viewModel::onMediaCommand,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {}
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                SiriAskBar(
                    inputText = typedInput,
                    onInputChange = { typedInput = it },
                    onSubmitText = {
                        if (typedInput.isNotBlank()) {
                            val q = typedInput
                            typedInput = ""
                            keyboardController?.hide()
                            viewModel.submitQuery(q)
                        }
                    },
                    onQuickToolsClick = { viewModel.openQuickTools() },
                    siriState = uiState.siriState,
                    onMicTap = { requestMicAndListen() },
                    onMicHoldStart = { requestMicHoldStart() },
                    onMicHoldEnd = {
                        if (uiState.siriState == SiriState.LISTENING) {
                            viewModel.stopListeningAndSubmit()
                        }
                    },
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }

            IconButton(
                onClick = onDismissOverlay,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 6.dp, end = 10.dp)
                    .size(48.dp)
                    .testTag("close_overlay_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Siri",
                    tint = SiriTextSecondary
                )
            }

            if (uiState.showQuickToolsSheet) {
                QuickToolsModal(
                    onPickCommand = { cmd ->
                        viewModel.closeQuickTools()
                        viewModel.submitQuery(cmd)
                    },
                    onOpenSettings = {
                        viewModel.closeQuickTools()
                        viewModel.openSettings()
                    },
                    onDismiss = { viewModel.closeQuickTools() }
                )
            }

            if (uiState.showSettingsSheet) {
                SiriSettingsHost(
                    uiState = uiState,
                    viewModel = viewModel,
                    onLaunchDefaultAssistantPicker = {
                        roleLauncher.launch(AssistantRoleHelper.createDefaultAssistantIntent(context))
                    },
                    onRequestContactsCalendar = {
                        contactsCalendarLauncher.launch(
                            arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALENDAR)
                        )
                    },
                    onRequestDirectPermissions = { requestAllDirectPermissions() },
                    onOpenNotificationAccess = { openNotificationAccessSettings() }
                )
            }
        }
        return
    }

    // FULL APP MODE: Reference image 4 (RIGHT PHONE) with premium Apple Greeting
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Subtle Apple ambient optical glow behind the top greeting when empty
        if (uiState.turns.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x1638BDF8),
                                Color(0x0AFF9F5A),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .widthIn(max = 620.dp)
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
        ) {
            // Top Bar: [<] Back/History circle (left) | Active status pill (center) | [Tune] Settings circle (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.openHistory() }
                        .testTag("history_back_button"),
                    shape = CircleShape,
                    color = Color(0xFF17171A),
                    border = BorderStroke(0.75.dp, SiriGlassBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Conversations",
                            tint = SiriTextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                if (uiState.siriState == SiriState.IDLE) {
                    val badgeText = when {
                        uiState.localAiState.isModelReady -> "Qwen3 0.6B • Fast AI"
                        uiState.localAiState.isDownloading -> "Installing AI ${(uiState.localAiState.downloadProgress * 100).toInt()}%"
                        uiState.localAiState.isDownloaded -> "On-Device AI"
                        else -> "Siri"
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC141417),
                        border = BorderStroke(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.28f), SiriGlassBorder)
                            )
                        ),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.openSettings() }
                            .testTag("siri_status_pill")
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelLarge,
                            color = SiriTextSecondary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable { viewModel.openSettings() }
                        .testTag("siri_settings_button"),
                    shape = CircleShape,
                    color = Color(0xFF17171A),
                    border = BorderStroke(0.75.dp, SiriGlassBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Siri Settings",
                            tint = SiriTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.siriState != SiriState.IDLE,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SiriTopGlassOrb(
                        state = uiState.siriState,
                        audioLevel = uiState.audioLevel,
                        liveTranscript = uiState.liveTranscript,
                        onTap = { requestMicAndListen() },
                        onHoldStart = { requestMicHoldStart() },
                        onHoldEnd = {
                            if (uiState.siriState == SiriState.LISTENING) {
                                viewModel.stopListeningAndSubmit()
                            }
                        },
                        size = 86.dp
                    )
                }
            }

            // Main Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.turns.isEmpty()) {
                    val (greetingTitle, greetingSubtitle) = SiriViewModel.currentAppleGreeting(uiState.settings.userName)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 26.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = greetingTitle,
                                style = MaterialTheme.typography.displayMedium,
                                color = SiriTextPrimary,
                                modifier = Modifier.testTag("apple_greeting_title")
                            )
                            Text(
                                text = greetingSubtitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SiriTextSecondary
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val quickPrompts = listOf(
                                "Track flight UA 240",
                                "Rental cars in San Francisco",
                                "Play Bohemian Rhapsody on Spotify",
                                "Search messages for package",
                                "Where did I park?",
                                "Read my notifications",
                                "Read my texts",
                                "Weather in San Francisco",
                                "Traffic to Cupertino",
                                "Search Google for Apple Park",
                                "Define serendipity",
                                "Translate hello to Spanish",
                                "18% tip on $65",
                                "Check my Teams",
                                "Unlock my Tesla"
                            )
                            quickPrompts.forEach { prompt ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF16171B),
                                    border = BorderStroke(
                                        0.75.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.28f), SiriGlassBorder)
                                        )
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { viewModel.submitQuery(prompt) }
                                        .testTag("suggestion_chip_${prompt.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SiriTextPrimary,
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        if (!uiState.localAiState.isDownloaded) {
                            SiriGlassSurface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        viewModel.installDefaultLocalAi()
                                    }
                                    .testTag("download_fast_ai_banner"),
                                glassTintLevel = uiState.settings.glassTintLevel
                            ) {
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
                                            contentDescription = "Install Fast AI",
                                            tint = SiriSystemGreen,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (uiState.localAiState.isDownloading)
                                                "Installing Fast AI (${(uiState.localAiState.downloadProgress * 100).toInt()}%)"
                                            else "Install Fast On-Device AI (328 MB)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SiriTextPrimary
                                        )
                                        Text(
                                            text = "Qwen3 0.6B runs privately on-device with no API keys",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SiriTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        if (!uiState.isDefaultAssistant) {
                            SiriGlassSurface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(26.dp))
                                    .clickable {
                                        roleLauncher.launch(AssistantRoleHelper.createDefaultAssistantIntent(context))
                                    }
                                    .testTag("power_button_setup_banner"),
                                glassTintLevel = uiState.settings.glassTintLevel
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(SiriSystemBlue.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PowerSettingsNew,
                                            contentDescription = "Power button assistant",
                                            tint = SiriSystemBlue,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Hold Power Button to Launch Siri",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SiriTextPrimary
                                        )
                                        Text(
                                            text = "Tap to set Siri as your Default Assistant App",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SiriTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.turns, key = { it.id }) { turn ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Right-aligned user dark pill bubble (reference image 4 right screen)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = Color(0xFF202023),
                                        modifier = Modifier.widthIn(max = 290.dp)
                                    ) {
                                        Text(
                                            text = turn.userQuery,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = SiriTextPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                // Left-aligned editorial white text directly on black
                                Text(
                                    text = turn.siriReply,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SiriTextPrimary,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Compact source chips below text (matching Wikipedia +2 pill style)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    turn.sourceTags.forEach { tag ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = Color(0xFF1C1C1F)
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SiriTextSecondary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color(0xFF1C1C1F),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { viewModel.copyText(turn.siriReply) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy",
                                                tint = SiriTextSecondary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Copy",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SiriTextSecondary
                                            )
                                        }
                                    }
                                }

                                // Embedded rich rounded cards / photos / widgets
                                turn.cards.forEach { card ->
                                    SiriResponseCardItem(
                                        payload = card,
                                        glassTintLevel = uiState.settings.glassTintLevel,
                                        onToggleControl = viewModel::onToggleDeviceControl,
                                        onSliderControl = viewModel::onSliderDeviceControl,
                                        onRequestSpecialPermission = { perm ->
                                            runCatching {
                                                context.startActivity(viewModel.createSpecialPermissionIntent(perm))
                                            }
                                        },
                                        onToggleTimer = viewModel::onToggleTimer,
                                        onResetTimer = viewModel::onResetTimer,
                                        onDeleteNote = viewModel::onDeleteNote,
                                        onCopyText = viewModel::copyText,
                                        onInstallLocalAi = viewModel::installDefaultLocalAi,
                                        onAppActionClick = viewModel::handleAppActionClick,
                                        onNavigateMaps = viewModel::navigateMaps,
                                        onOpenUrl = viewModel::openUrl,
                                        onOpenPackage = viewModel::openPackage,
                                        onTeslaAction = viewModel::triggerTeslaAction,
                                        onMediaCommand = viewModel::onMediaCommand
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.statusToast != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.statusToast?.let { msg ->
                    Snackbar(
                        containerColor = SiriGlassCardElevated,
                        contentColor = SiriTextPrimary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Text(text = msg, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // Bottom "Ask Siri" Bar matching reference image 4 (right screen)
            SiriAskBar(
                inputText = typedInput,
                onInputChange = { typedInput = it },
                onSubmitText = {
                    if (typedInput.isNotBlank()) {
                        val q = typedInput
                        typedInput = ""
                        keyboardController?.hide()
                        viewModel.submitQuery(q)
                    }
                },
                onQuickToolsClick = { viewModel.openQuickTools() },
                siriState = uiState.siriState,
                onMicTap = { requestMicAndListen() },
                onMicHoldStart = { requestMicHoldStart() },
                onMicHoldEnd = {
                    if (uiState.siriState == SiriState.LISTENING) {
                        viewModel.stopListeningAndSubmit()
                    }
                },
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (uiState.showQuickToolsSheet) {
            QuickToolsModal(
                onPickCommand = { cmd ->
                    viewModel.closeQuickTools()
                    viewModel.submitQuery(cmd)
                },
                onOpenSettings = {
                    viewModel.closeQuickTools()
                    viewModel.openSettings()
                },
                onDismiss = { viewModel.closeQuickTools() }
            )
        }

        if (uiState.showSettingsSheet) {
            SiriSettingsHost(
                uiState = uiState,
                viewModel = viewModel,
                onLaunchDefaultAssistantPicker = {
                    roleLauncher.launch(AssistantRoleHelper.createDefaultAssistantIntent(context))
                },
                onRequestContactsCalendar = {
                    contactsCalendarLauncher.launch(
                        arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALENDAR)
                    )
                },
                onRequestDirectPermissions = { requestAllDirectPermissions() },
                onOpenNotificationAccess = { openNotificationAccessSettings() }
            )
        }
    }
}

@Composable
private fun SiriSettingsHost(
    uiState: SiriUiState,
    viewModel: SiriViewModel,
    onLaunchDefaultAssistantPicker: () -> Unit,
    onRequestContactsCalendar: () -> Unit,
    onRequestDirectPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit
) {
    val context = LocalContext.current
    SiriSettingsSheet(
        settings = uiState.settings,
        localAiState = uiState.localAiState,
        isDefaultAssistant = uiState.isDefaultAssistant,
        hasContactsPermission = uiState.hasContactsPermission,
        hasCalendarPermission = uiState.hasCalendarPermission,
        hasDirectSmsAndCallPerms = uiState.hasDirectSmsAndCallPerms,
        hasNotificationAccess = uiState.hasNotificationAccess,
        onSaveSettings = viewModel::saveSettings,
        onUpdateConnector = viewModel::updateConnector,
        onOpenConnectorApp = viewModel::openConnectorApp,
        onDownloadLocalModel = viewModel::downloadLocalModel,
        onCancelLocalDownload = viewModel::cancelLocalDownload,
        onLoadLocalModel = viewModel::loadLocalModel,
        onDeleteLocalModel = viewModel::deleteLocalModel,
        onRequestDefaultAssistant = onLaunchDefaultAssistantPicker,
        onOpenPowerButtonSettings = {
            runCatching {
                context.startActivity(AssistantRoleHelper.createPowerGestureSettingsIntent(context))
            }
        },
        onRequestContactsAndCalendar = onRequestContactsCalendar,
        onRequestDirectPermissions = onRequestDirectPermissions,
        onOpenNotificationAccess = onOpenNotificationAccess,
        onRunRoutine = viewModel::runRoutine,
        onDismiss = viewModel::closeSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickToolsModal(
    onPickCommand: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SiriBackdropSurface,
        contentColor = SiriTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Siri Capabilities & Connectors",
                style = MaterialTheme.typography.headlineSmall,
                color = SiriTextPrimary
            )
            QuickToolRow(Icons.Rounded.Flight, "Track Flights & Routes", SiriSystemBlue) {
                onPickCommand("Track flight UA 240")
            }
            QuickToolRow(Icons.Rounded.DirectionsCar, "Search Rental Cars", SiriSystemOrange) {
                onPickCommand("Rental cars in San Francisco")
            }
            QuickToolRow(Icons.Rounded.MusicNote, "Play Spotify Music", SiriSystemGreen) {
                onPickCommand("Play Bohemian Rhapsody on Spotify")
            }
            QuickToolRow(Icons.Rounded.Search, "Search Messages & Inboxes", SiriSystemIndigo) {
                onPickCommand("Search messages for package")
            }
            QuickToolRow(Icons.Rounded.Bookmark, "Recall Personal Memory", SiriSystemBlue) {
                onPickCommand("Where did I park?")
            }
            QuickToolRow(Icons.Rounded.NotificationsActive, "Read Live Notifications", SiriSystemBlue) {
                onPickCommand("Read my notifications")
            }
            QuickToolRow(Icons.Rounded.Sms, "Read Recent SMS Texts", SiriSystemGreen) {
                onPickCommand("Read my texts")
            }
            QuickToolRow(Icons.Rounded.WbSunny, "Check Weather", SiriSystemBlue) {
                onPickCommand("Weather in San Francisco")
            }
            QuickToolRow(Icons.Rounded.Traffic, "Check Traffic ETA", SiriSystemGreen) {
                onPickCommand("Traffic to Cupertino")
            }
            QuickToolRow(Icons.Rounded.Map, "Search Google Maps", SiriSystemBlue) {
                onPickCommand("Google Maps coffee nearby")
            }
            QuickToolRow(Icons.Rounded.Public, "Search Google & Pictures", SiriSystemBlue) {
                onPickCommand("Search Google for Apple Park")
            }
            QuickToolRow(Icons.Rounded.AutoStories, "Dictionary Definition", SiriSystemIndigo) {
                onPickCommand("Define serendipity")
            }
            QuickToolRow(Icons.Rounded.Translate, "Translate Phrase", SiriSystemBlue) {
                onPickCommand("Translate good morning to Spanish")
            }
            QuickToolRow(Icons.Rounded.Calculate, "Tip, Currency & Unit Math", SiriSystemOrange) {
                onPickCommand("18% tip on $65")
            }
            QuickToolRow(Icons.Rounded.MusicNote, "Identify Song (Shazam)", SiriSystemBlue) {
                onPickCommand("What song is this")
            }
            QuickToolRow(Icons.Rounded.Forum, "Check All Inboxes & Teams", SiriSystemIndigo) {
                onPickCommand("Check all my inboxes")
            }
            QuickToolRow(Icons.Rounded.DirectionsCar, "Control Tesla", SiriSystemRed) {
                onPickCommand("Unlock my Tesla")
            }
            QuickToolRow(Icons.Rounded.Timer, "Start 5-Minute Timer", SiriSystemOrange) {
                onPickCommand("Set a 5 minute timer")
            }
            QuickToolRow(Icons.Rounded.FlashlightOn, "Toggle Flashlight", SiriSystemOrange) {
                onPickCommand("Turn on flashlight")
            }
            QuickToolRow(Icons.Rounded.Tune, "Permissions, Connectors, AI & Power Button", SiriTextSecondary) {
                onOpenSettings()
            }
        }
    }
}

@Composable
private fun QuickToolRow(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SiriGlassCard,
        border = BorderStroke(0.75.dp, SiriGlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, style = MaterialTheme.typography.titleSmall, color = SiriTextPrimary)
        }
    }
}
