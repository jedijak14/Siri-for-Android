package com.example.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LocalAiManager
import com.example.assistant.AssistantRoleHelper
import com.example.assistant.SiriVoiceManager
import com.example.control.LocalCommandRouter
import com.example.control.PhoneControlEngine
import com.example.control.ToolExecutionResult
import com.example.data.SiriPreferencesRepository
import com.example.model.ActionIconType
import com.example.model.ConnectorConfig
import com.example.model.ConnectorType
import com.example.model.ConversationHistoryItem
import com.example.model.DeviceControlType
import com.example.model.LocalAiState
import com.example.model.LocalModelOption
import com.example.model.Qwen3Voice
import com.example.model.RentalCarItem
import com.example.model.SiriCardPayload
import com.example.model.SiriSettings
import com.example.model.SiriState
import com.example.model.SiriTurn
import com.example.model.SpecialPermissionType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class SiriUiState(
    val siriState: SiriState = SiriState.IDLE,
    val audioLevel: Float = 0f,
    val liveTranscript: String = "",
    val turns: List<SiriTurn> = emptyList(),
    val historyItems: List<ConversationHistoryItem> = emptyList(),
    val settings: SiriSettings = SiriSettings(),
    val localAiState: LocalAiState = LocalAiState(),
    val isDefaultAssistant: Boolean = false,
    val hasContactsPermission: Boolean = false,
    val hasCalendarPermission: Boolean = false,
    val hasDirectSmsAndCallPerms: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val showHistoryScreen: Boolean = false,
    val showQuickToolsSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val isVoiceConversationActive: Boolean = false,
    val windowBrightnessOverride: Float? = null,
    val activeTimers: Map<String, SiriCardPayload.TimerCard> = emptyMap(),
    val statusToast: String? = null
)

private data class PermissionsBundle(
    val isDefaultAssistant: Boolean,
    val hasContacts: Boolean,
    val hasCalendar: Boolean,
    val hasDirectSmsAndCall: Boolean,
    val hasNotificationAccess: Boolean
)

private data class SiriSheetBundle(
    val showHistory: Boolean,
    val showTools: Boolean,
    val showSettings: Boolean,
    val isVoiceConversationActive: Boolean
)

class SiriViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = SiriPreferencesRepository(application)
    val phoneControl = PhoneControlEngine(application, prefsRepo)
    private val localRouter = LocalCommandRouter(phoneControl)
    val voiceManager = SiriVoiceManager(application)
    val localAiManager = LocalAiManager(application)

    private var currentSessionId = UUID.randomUUID().toString()
    private val _siriState = MutableStateFlow(SiriState.IDLE)
    private val _turns = MutableStateFlow<List<SiriTurn>>(emptyList())
    private val _isDefaultAssistant = MutableStateFlow(AssistantRoleHelper.isDefaultAssistant(application))
    private val _hasContactsPermission = MutableStateFlow(phoneControl.hasContactsPermission())
    private val _hasCalendarPermission = MutableStateFlow(phoneControl.hasCalendarPermission())
    private val _hasDirectSmsAndCallPerms = MutableStateFlow(
        phoneControl.hasSmsReadPermission() &&
            phoneControl.hasSmsSendPermission() &&
            phoneControl.hasCallPhonePermission() &&
            phoneControl.hasCallLogPermission()
    )
    private val _hasNotificationAccess = MutableStateFlow(phoneControl.hasNotificationAccess())
    private val _showHistoryScreen = MutableStateFlow(false)
    private val _showQuickToolsSheet = MutableStateFlow(false)
    private val _showSettingsSheet = MutableStateFlow(false)
    private val _isVoiceConversationActive = MutableStateFlow(false)
    private val _windowBrightnessOverride = MutableStateFlow<Float?>(null)
    private val _activeTimers = MutableStateFlow<Map<String, SiriCardPayload.TimerCard>>(emptyMap())
    private val _statusToast = MutableStateFlow<String?>(null)
    private val _manualTranscript = MutableStateFlow("")

    private var timerTickerJob: Job? = null

    private val extraPermissionsFlow = combine(
        _isDefaultAssistant,
        _hasContactsPermission,
        _hasCalendarPermission,
        _hasDirectSmsAndCallPerms,
        _hasNotificationAccess
    ) { isDef, hasContacts, hasCalendar, hasDirect, hasNotif ->
        PermissionsBundle(isDef, hasContacts, hasCalendar, hasDirect, hasNotif)
    }

    private val sheetStateFlow = combine(
        _showHistoryScreen,
        _showQuickToolsSheet,
        _showSettingsSheet,
        _isVoiceConversationActive
    ) { hist, tools, settings, voiceActive ->
        SiriSheetBundle(hist, tools, settings, voiceActive)
    }

    val uiState: StateFlow<SiriUiState> = combine(
        _siriState,
        voiceManager.isListening,
        voiceManager.isSpeaking,
        voiceManager.audioLevel,
        voiceManager.partialTranscript,
        _manualTranscript,
        _turns,
        prefsRepo.historyFlow,
        prefsRepo.settingsFlow,
        localAiManager.state,
        extraPermissionsFlow,
        sheetStateFlow,
        _windowBrightnessOverride,
        _activeTimers,
        _statusToast
    ) { values ->
        val baseState = values[0] as SiriState
        val isListening = values[1] as Boolean
        val isSpeaking = values[2] as Boolean
        val audioLevel = values[3] as Float
        val partial = values[4] as String
        val manual = values[5] as String
        @Suppress("UNCHECKED_CAST")
        val turns = values[6] as List<SiriTurn>
        @Suppress("UNCHECKED_CAST")
        val history = values[7] as List<ConversationHistoryItem>
        val settings = values[8] as SiriSettings
        val localAi = values[9] as LocalAiState
        val perms = values[10] as PermissionsBundle
        @Suppress("UNCHECKED_CAST")
        val sheets = values[11] as SiriSheetBundle
        val brightness = values[12] as Float?
        @Suppress("UNCHECKED_CAST")
        val timers = values[13] as Map<String, SiriCardPayload.TimerCard>
        val toast = values[14] as String?

        val effectiveState = when {
            isListening -> SiriState.LISTENING
            baseState == SiriState.THINKING -> SiriState.THINKING
            isSpeaking -> SiriState.SPEAKING
            else -> SiriState.IDLE
        }

        SiriUiState(
            siriState = effectiveState,
            audioLevel = audioLevel,
            liveTranscript = if (isListening && partial.isNotBlank()) partial else manual,
            turns = turns,
            historyItems = history,
            settings = settings,
            localAiState = localAi,
            isDefaultAssistant = perms.isDefaultAssistant,
            hasContactsPermission = perms.hasContacts,
            hasCalendarPermission = perms.hasCalendar,
            hasDirectSmsAndCallPerms = perms.hasDirectSmsAndCall,
            hasNotificationAccess = perms.hasNotificationAccess,
            showHistoryScreen = sheets.showHistory,
            showQuickToolsSheet = sheets.showTools,
            showSettingsSheet = sheets.showSettings,
            isVoiceConversationActive = sheets.isVoiceConversationActive,
            windowBrightnessOverride = brightness,
            activeTimers = timers,
            statusToast = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SiriUiState()
    )

    init {
        startTimerTicker()
        viewModelScope.launch {
            prefsRepo.settingsFlow.collect { settings ->
                localAiManager.refreshModelAvailability(
                    option = settings.selectedLocalModel,
                    useGpu = settings.useGpuForLocalAi
                )
            }
        }
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val current = _activeTimers.value
                if (current.any { it.value.isRunning && it.value.remainingSeconds > 0 }) {
                    val updated = current.mapValues { (_, timer) ->
                        if (timer.isRunning && timer.remainingSeconds > 0) {
                            val next = timer.remainingSeconds - 1
                            timer.copy(remainingSeconds = next, isRunning = next > 0)
                        } else {
                            timer
                        }
                    }
                    _activeTimers.value = updated
                    _turns.value = _turns.value.map { turn ->
                        turn.copy(
                            cards = turn.cards.map { card ->
                                if (card is SiriCardPayload.TimerCard) updated[card.id] ?: card else card
                            }
                        )
                    }
                }
            }
        }
    }

    fun refreshSystemStatuses() {
        val app = getApplication<Application>()
        _isDefaultAssistant.value = AssistantRoleHelper.isDefaultAssistant(app)
        _hasContactsPermission.value = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        _hasCalendarPermission.value = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        _hasDirectSmsAndCallPerms.value = phoneControl.hasSmsReadPermission() &&
            phoneControl.hasSmsSendPermission() &&
            phoneControl.hasCallPhonePermission() &&
            phoneControl.hasCallLogPermission()
        _hasNotificationAccess.value = phoneControl.hasNotificationAccess()
    }

    fun startListening() {
        _manualTranscript.value = ""
        voiceManager.startListening(
            onFinalResult = { text ->
                _manualTranscript.value = ""
                submitQuery(text)
            },
            onError = { errMsg ->
                _siriState.value = SiriState.IDLE
                _statusToast.value = errMsg
            }
        )
    }

    fun stopListeningAndSubmit() {
        voiceManager.stopListeningAndSubmit()
    }

    fun toggleListening() {
        when (uiState.value.siriState) {
            SiriState.LISTENING -> voiceManager.stopListeningAndSubmit()
            SiriState.SPEAKING -> voiceManager.stopSpeaking()
            SiriState.THINKING -> Unit
            SiriState.IDLE -> startListening()
        }
    }

    fun openHistory() {
        _showHistoryScreen.value = true
    }

    fun closeHistory() {
        _showHistoryScreen.value = false
    }

    fun openQuickTools() {
        _showQuickToolsSheet.value = true
    }

    fun closeQuickTools() {
        _showQuickToolsSheet.value = false
    }

    fun openSettings() {
        refreshSystemStatuses()
        _showSettingsSheet.value = true
    }

    fun closeSettings() {
        _showSettingsSheet.value = false
    }

    fun clearToast() {
        _statusToast.value = null
    }

    fun startNewConversation() {
        voiceManager.stopSpeaking()
        currentSessionId = UUID.randomUUID().toString()
        _turns.value = emptyList()
        _showHistoryScreen.value = false
    }

    fun completeSetup(userName: String, termsAccepted: Boolean, improveSiri: Boolean) {
        viewModelScope.launch {
            val current = uiState.value.settings
            prefsRepo.saveSettings(
                current.copy(
                    userName = userName.trim(),
                    termsAccepted = termsAccepted,
                    improveSiriOptIn = improveSiri,
                    setupCompleted = true
                )
            )
        }
    }

    fun saveSettings(settings: SiriSettings) {
        viewModelScope.launch {
            prefsRepo.saveSettings(settings)
            localAiManager.refreshModelAvailability(settings.selectedLocalModel, settings.useGpuForLocalAi)
        }
    }

    fun updateConnector(config: ConnectorConfig) {
        viewModelScope.launch {
            prefsRepo.updateConnector(config)
            _statusToast.value = "${config.type.title} saved"
        }
    }

    fun openConnectorApp(type: ConnectorType) {
        phoneControl.openPackageOrFallback(type.packageName, type.title)
    }

    fun downloadLocalModel(option: LocalModelOption, useGpu: Boolean) {
        localAiManager.startDownload(option, useGpu)
    }

    fun installDefaultLocalAi() {
        val settings = uiState.value.settings
        localAiManager.startDownload(settings.selectedLocalModel, settings.useGpuForLocalAi)
    }

    fun cancelLocalDownload() {
        localAiManager.cancelDownload()
    }

    fun loadLocalModel(option: LocalModelOption, useGpu: Boolean) {
        localAiManager.loadModel(option, useGpu)
    }

    fun deleteLocalModel(option: LocalModelOption) {
        localAiManager.deleteModel(option)
    }

    fun runRoutine(name: String) {
        viewModelScope.launch {
            _siriState.value = SiriState.THINKING
            val res = phoneControl.runNamedRoutine(name)
            appendResultTurn(name, res, listOf("Phone Control", "Siri Shortcut"))
            _siriState.value = SiriState.IDLE
        }
    }

    fun submitQuery(rawQuery: String) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            voiceManager.stopSpeaking()
            _manualTranscript.value = query
            _siriState.value = SiriState.THINKING

            val settings = uiState.value.settings

            // 1. Live tools, Web + Pictures, Weather, Traffic, Maps, Contacts, Connectors, Tesla & Phone Controls
            val toolResult = localRouter.tryHandleLocally(query, settings)
            if (toolResult != null) {
                _manualTranscript.value = ""
                appendResultTurn(query, toolResult, inferTags(toolResult))
                _siriState.value = SiriState.IDLE
                return@launch
            }

            // 2. Default Small On-Device AI (Qwen3 0.6B via LiteRT-LM — no API key!)
            val localDownloaded = localAiManager.modelFile(settings.selectedLocalModel).exists()
            if (!localDownloaded) {
                _manualTranscript.value = ""
                val msg = "Install Qwen3 0.6B Fast (328 MB) once for private, offline answers—or ask me for Weather, Traffic, Google Search, Maps, Teams, Tesla, or Phone Controls right now."
                appendTurn(
                    userQuery = query,
                    reply = msg,
                    cards = listOf(SiriCardPayload.SetupLocalAiPromptCard(reason = msg)),
                    sourceTags = listOf("On-Device Setup")
                )
                _siriState.value = SiriState.IDLE
                return@launch
            }

            val turnId = UUID.randomUUID().toString()
            val initialTurn = SiriTurn(
                id = turnId,
                userQuery = query,
                siriReply = "Thinking…",
                cards = emptyList(),
                sourceTags = listOf(settings.selectedLocalModel.displayName, "On-Device"),
                timestampMs = System.currentTimeMillis()
            )
            _turns.value = (_turns.value + initialTurn).takeLast(16)
            _manualTranscript.value = ""

            val result = localAiManager.generateReply(
                prompt = query,
                option = settings.selectedLocalModel,
                useGpu = settings.useGpuForLocalAi,
                onStreamingChunk = { partialText ->
                    val cleaned = stripActionTags(partialText)
                    if (cleaned.isNotBlank()) {
                        _turns.value = _turns.value.map {
                            if (it.id == turnId) it.copy(siriReply = cleaned) else it
                        }
                    }
                }
            )

            val rawModelReply = result.getOrElse { err ->
                "On-device AI couldn't answer: ${err.localizedMessage ?: "Error loading model"}"
            }

            // Check if Qwen3 emitted an [ACTION:tool|arg] directive
            val directiveResult = localRouter.executeModelDirectiveIfPresent(rawModelReply, settings)
            val cleanReply = stripActionTags(rawModelReply).ifBlank {
                directiveResult?.spokenSummary ?: "Done."
            }

            if (directiveResult != null) {
                directiveResult.windowBrightnessOverride?.let { _windowBrightnessOverride.value = it }
                directiveResult.startedTimer?.let { t ->
                    _activeTimers.value = _activeTimers.value + (t.id to t)
                }
                val finalReply = if (cleanReply.length < 18) directiveResult.spokenSummary else cleanReply
                val tags = (listOf(settings.selectedLocalModel.displayName) + inferTags(directiveResult)).distinct()
                _turns.value = _turns.value.map {
                    if (it.id == turnId) {
                        it.copy(
                            siriReply = finalReply,
                            cards = directiveResult.cards.filterNot { c -> c is SiriCardPayload.TextResponse },
                            sourceTags = tags
                        )
                    } else it
                }
                prefsRepo.recordHistoryEntry(currentSessionId, query, finalReply)
                if (settings.speakResponses && settings.useQwen3Tts) {
                    voiceManager.speak(
                        text = finalReply,
                        voice = settings.selectedQwen3Voice,
                        rateMultiplier = settings.qwen3SpeechRate,
                        pitchMultiplier = settings.qwen3Pitch,
                        onDone = {
                            if (settings.continuousVoiceConversation && _siriState.value == SiriState.IDLE) {
                                startListening()
                            }
                        }
                    )
                } else if (settings.speakResponses) {
                    voiceManager.speak(finalReply)
                }
            } else {
                _turns.value = _turns.value.map {
                    if (it.id == turnId) it.copy(siriReply = cleanReply) else it
                }
                prefsRepo.recordHistoryEntry(currentSessionId, query, cleanReply)
                if (settings.speakResponses && settings.useQwen3Tts) {
                    voiceManager.speak(
                        text = cleanReply,
                        voice = settings.selectedQwen3Voice,
                        rateMultiplier = settings.qwen3SpeechRate,
                        pitchMultiplier = settings.qwen3Pitch,
                        onDone = {
                            if (settings.continuousVoiceConversation && _siriState.value == SiriState.IDLE) {
                                startListening()
                            }
                        }
                    )
                } else if (settings.speakResponses) {
                    voiceManager.speak(cleanReply)
                }
            }

            _siriState.value = SiriState.IDLE
        }
    }

    private fun stripActionTags(text: String): String =
        text.replace(Regex("\\[ACTION:[^\\]]+\\]"), "").trim()

    private fun inferTags(res: ToolExecutionResult): List<String> = buildList {
        val log = res.stepLog
        when {
            log.contains("Spotify", true) || log.contains("Music", true) -> add("Spotify")
            log.contains("Flight", true) -> add("Flights")
            log.contains("Rental", true) -> add("Rental Cars")
            log.contains("inbox", true) || log.contains("message search", true) -> add("Inbox Search")
            log.contains("Wikipedia", true) -> {
                add("Wikipedia")
                add("Google Search")
            }
            log.contains("Google Search", true) || log.contains("Web Search", true) -> add("Google Search")
            log.contains("Google Maps", true) -> add("Google Maps")
            log.contains("Weather", true) -> add("Weather")
            log.contains("Tesla", true) -> add("Tesla")
            log.contains("Teams", true) -> add("Microsoft Teams")
            log.contains("Outlook", true) -> add("Outlook")
            log.contains("Gmail", true) -> add("Gmail")
            log.contains("Calendar", true) -> add("Calendar")
            log.contains("notification", true) -> add("Notifications")
            log.contains("SMS", true) -> add("Messages (SMS)")
            log.contains("call", true) -> add("Call Log")
            log.contains("Defined", true) -> add("Dictionary")
            log.contains("Translated", true) -> add("Translate")
            log.contains("Converted", true) || log.contains("Calculated", true) ||
                log.contains("Split", true) || log.contains("coin", true) ||
                log.contains("dice", true) || log.contains("random", true) -> add("Currency & Math")
            log.contains("Shazam", true) -> add("Shazam")
            log.contains("WhatsApp", true) -> add("WhatsApp")
            log.contains("memory", true) || log.contains("reminder", true) -> add("Memory")
            else -> add("Phone Control")
        }
    }

    private suspend fun appendResultTurn(
        query: String,
        res: ToolExecutionResult,
        tags: List<String>
    ) {
        res.windowBrightnessOverride?.let { _windowBrightnessOverride.value = it }
        res.startedTimer?.let { timer ->
            _activeTimers.value = _activeTimers.value + (timer.id to timer)
        }
        val widgetCards = res.cards.filterNot { it is SiriCardPayload.TextResponse }
        appendTurn(query, res.spokenSummary, widgetCards, tags)
    }

    private fun appendTurn(
        userQuery: String,
        reply: String,
        cards: List<SiriCardPayload>,
        sourceTags: List<String>
    ) {
        val turn = SiriTurn(
            id = UUID.randomUUID().toString(),
            userQuery = userQuery,
            siriReply = reply,
            cards = cards,
            sourceTags = sourceTags,
            timestampMs = System.currentTimeMillis()
        )
        _turns.value = (_turns.value + turn).takeLast(16)
        viewModelScope.launch {
            prefsRepo.recordHistoryEntry(currentSessionId, userQuery, reply)
        }
        val settings = uiState.value.settings
        if (settings.speakResponses && settings.useQwen3Tts) {
            voiceManager.speak(
                text = reply,
                voice = settings.selectedQwen3Voice,
                rateMultiplier = settings.qwen3SpeechRate,
                pitchMultiplier = settings.qwen3Pitch,
                onDone = {
                    if (settings.continuousVoiceConversation && _siriState.value == SiriState.IDLE) {
                        startListening()
                    }
                }
            )
        } else if (settings.speakResponses) {
            voiceManager.speak(reply)
        }
    }

    fun handleAppActionClick(card: SiriCardPayload.AppActionCard) {
        when (card.iconType) {
            ActionIconType.WEB -> phoneControl.webSearch(card.subtitle)
            ActionIconType.MAP -> phoneControl.navigateTo(card.title.removePrefix("Directions to ").removePrefix("Google Maps: "), true)
            ActionIconType.FLIGHT -> phoneControl.openUrl(card.subtitle.ifEmpty { "https://www.google.com/travel/flights" })
            ActionIconType.MESSAGE -> phoneControl.openMessagesApp()
            ActionIconType.SETTINGS -> openSettings()
            else -> phoneControl.openApp(card.title)
        }
    }

    fun onMediaCommand(action: String) {
        phoneControl.mediaControl(action)
        _statusToast.value = when (action) {
            "play" -> "Resuming playback"
            "pause" -> "Paused"
            "next" -> "Skipped to next track"
            "prev" -> "Previous track"
            else -> "Media control sent"
        }
    }

    fun navigateMaps(destination: String) {
        phoneControl.navigateTo(destination, startNavigation = true)
    }

    fun openUrl(url: String) {
        phoneControl.openUrl(url)
    }

    fun openPackage(pkg: String?, label: String) {
        phoneControl.openPackageOrFallback(pkg, label)
    }

    fun triggerTeslaAction(action: String) {
        viewModelScope.launch {
            _siriState.value = SiriState.THINKING
            val res = phoneControl.controlTesla(action, uiState.value.settings)
            appendResultTurn("Tesla $action", res, listOf("Tesla"))
            _siriState.value = SiriState.IDLE
        }
    }

    fun onToggleDeviceControl(type: DeviceControlType, enabled: Boolean) {
        val res = when (type) {
            DeviceControlType.FLASHLIGHT -> phoneControl.setFlashlight(enabled)
            DeviceControlType.DO_NOT_DISTURB -> phoneControl.setDoNotDisturb(enabled)
            else -> return
        }
        replaceLatestCard(type, res.cards.firstOrNull())
    }

    fun onSliderDeviceControl(type: DeviceControlType, value: Float) {
        val pct = (value * 100f).toInt().coerceIn(0, 100)
        val res = when (type) {
            DeviceControlType.VOLUME_MEDIA -> phoneControl.adjustVolume("media", percent = pct)
            DeviceControlType.VOLUME_RING -> phoneControl.adjustVolume("ring", percent = pct)
            DeviceControlType.BRIGHTNESS -> phoneControl.setBrightness(pct.coerceAtLeast(5))
            else -> return
        }
        res.windowBrightnessOverride?.let { _windowBrightnessOverride.value = it }
        replaceLatestCard(type, res.cards.firstOrNull())
    }

    private fun replaceLatestCard(type: DeviceControlType, newCard: SiriCardPayload?) {
        if (newCard == null) return
        val turns = _turns.value.toMutableList()
        val lastIdx = turns.lastIndex
        if (lastIdx >= 0) {
            val updatedCards = turns[lastIdx].cards.map { card ->
                if (card is SiriCardPayload.DeviceControlCard && card.controlType == type) newCard else card
            }
            turns[lastIdx] = turns[lastIdx].copy(cards = updatedCards)
            _turns.value = turns
        }
    }

    fun onToggleTimer(id: String) {
        val timer = _activeTimers.value[id] ?: return
        val updated = timer.copy(isRunning = !timer.isRunning && timer.remainingSeconds > 0)
        _activeTimers.value = _activeTimers.value + (id to updated)
        syncTimerCard(updated)
    }

    fun onResetTimer(id: String) {
        val timer = _activeTimers.value[id] ?: return
        val updated = timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false)
        _activeTimers.value = _activeTimers.value + (id to updated)
        syncTimerCard(updated)
    }

    private fun syncTimerCard(timer: SiriCardPayload.TimerCard) {
        _turns.value = _turns.value.map { turn ->
            turn.copy(
                cards = turn.cards.map { card ->
                    if (card is SiriCardPayload.TimerCard && card.id == timer.id) timer else card
                }
            )
        }
    }

    fun onDeleteNote(id: String) {
        viewModelScope.launch {
            prefsRepo.deleteNote(id)
            val refreshed = phoneControl.listNotes()
            _turns.value = _turns.value.map { turn ->
                turn.copy(
                    cards = turn.cards.map { card ->
                        if (card is SiriCardPayload.NotesCard) refreshed.cards.first() else card
                    }
                )
            }
        }
    }

    fun copyText(text: String) {
        phoneControl.copyToClipboard(text)
        _statusToast.value = "Copied to clipboard"
    }

    fun createSpecialPermissionIntent(type: SpecialPermissionType): Intent {
        val pkgUri = Uri.parse("package:${getApplication<Application>().packageName}")
        return when (type) {
            SpecialPermissionType.WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, pkgUri)
            SpecialPermissionType.DND_POLICY -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            SpecialPermissionType.NOTIFICATION_LISTENER -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerTickerJob?.cancel()
        voiceManager.destroy()
        localAiManager.destroy()
    }

    companion object {
        fun appleGreetingForHour(hour24: Int, rawName: String): Pair<String, String> {
            val cleanName = rawName.trim()
            val commaName = if (cleanName.isNotEmpty()) ", $cleanName" else ""
            return when (hour24) {
                in 5..11 -> "Good Morning$commaName" to "How can Siri help start your day?"
                in 12..14 -> "Good Afternoon$commaName" to "Ready to search, navigate, or check your inboxes."
                in 15..17 -> "Care for a Cup of Tea$commaName?" to "Take a breather—ask Siri for weather, messages, or music."
                in 18..21 -> "Good Evening$commaName" to "Check traffic, unwind, or adjust your phone."
                else -> "Still Awake$commaName?" to "Quiet night-mode answers, alarms, and reminders."
            }
        }

        fun currentAppleGreeting(rawName: String): Pair<String, String> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return appleGreetingForHour(hour, rawName)
        }
    }
}
