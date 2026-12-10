package com.example.model

enum class SiriState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

enum class LocalModelOption(
    val id: String,
    val displayName: String,
    val sizeLabel: String,
    val fileName: String,
    val downloadUrl: String,
    val expectedBytes: Long
) {
    QWEN3_0_6B_FAST(
        id = "qwen3_0_6b_int4",
        displayName = "Qwen3 0.6B Fast (INT4)",
        sizeLabel = "328 MB",
        fileName = "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
        expectedBytes = 343_490_560L
    ),
    QWEN3_0_6B_BALANCED(
        id = "qwen3_0_6b_int8",
        displayName = "Qwen3 0.6B Standard (INT8)",
        sizeLabel = "585 MB",
        fileName = "Qwen3-0.6B.litertlm",
        downloadUrl = "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm",
        expectedBytes = 613_722_264L
    )
}

data class LocalAiState(
    val selectedModel: LocalModelOption = LocalModelOption.QWEN3_0_6B_FAST,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedMb: Int = 0,
    val totalMb: Int = 328,
    val isModelLoading: Boolean = false,
    val isModelReady: Boolean = false,
    val useGpuBackend: Boolean = false,
    val error: String? = null
)

enum class ConnectorVendor {
    GOOGLE,
    MICROSOFT,
    VEHICLE_SYSTEM
}

enum class ConnectorType(
    val title: String,
    val subtitle: String,
    val vendor: ConnectorVendor,
    val packageName: String?
) {
    GMAIL("Gmail", "Read & send email via Gmail", ConnectorVendor.GOOGLE, "com.google.android.gm"),
    GOOGLE_CALENDAR("Google Calendar", "Check & add calendar events", ConnectorVendor.GOOGLE, "com.google.android.calendar"),
    GOOGLE_DRIVE("Google Drive", "Search & open Drive files", ConnectorVendor.GOOGLE, "com.google.android.apps.docs"),
    GOOGLE_MAPS("Google Maps", "Traffic, ETAs & turn-by-turn", ConnectorVendor.GOOGLE, "com.google.android.apps.maps"),
    GOOGLE_SEARCH("Google Search", "Search the web & images", ConnectorVendor.GOOGLE, "com.google.android.googlequicksearchbox"),
    OUTLOOK("Microsoft Outlook", "Check Outlook inbox & send mail", ConnectorVendor.MICROSOFT, "com.microsoft.office.outlook"),
    MICROSOFT_TEAMS("Microsoft Teams", "Check Teams chats & channels", ConnectorVendor.MICROSOFT, "com.microsoft.teams"),
    ONEDRIVE("Microsoft OneDrive", "Open OneDrive cloud files", ConnectorVendor.MICROSOFT, "com.microsoft.skydrive"),
    MICROSOFT_TODO("Microsoft To Do", "Sync tasks & reminders", ConnectorVendor.MICROSOFT, "com.microsoft.todos"),
    TESLA("Tesla", "Unlock, climate, trunk & app control", ConnectorVendor.VEHICLE_SYSTEM, "com.teslamotors.tesla")
}

data class ConnectorConfig(
    val type: ConnectorType,
    val enabled: Boolean = type == ConnectorType.GOOGLE_MAPS || type == ConnectorType.GOOGLE_SEARCH || type == ConnectorType.GOOGLE_CALENDAR,
    val accountLabel: String = "",
    val oauthToken: String = "",
    val vehicleOrTenantId: String = ""
)

enum class Qwen3Voice(
    val id: String,
    val displayName: String,
    val styleDescription: String,
    val gender: String,
    val pitchMultiplier: Float,
    val speechRateMultiplier: Float
) {
    SERENA("qwen3_serena", "Serena (Qwen3 Natural)", "Warm, organic, and natural conversational cadence", "Female", 1.04f, 1.03f),
    ORION("qwen3_orion", "Orion (Qwen3 Smooth)", "Articulate, balanced, and confident tone", "Male", 0.94f, 1.02f),
    ARIA("qwen3_aria", "Aria (Qwen3 Expressive)", "Vibrant, dynamic, and engaging personality", "Female", 1.10f, 1.06f),
    ATLAS("qwen3_atlas", "Atlas (Qwen3 Deep)", "Low-frequency, calming, and measured timbre", "Male", 0.86f, 0.98f)
}

data class SiriSettings(
    val userName: String = "",
    val setupCompleted: Boolean = false,
    val termsAccepted: Boolean = false,
    val improveSiriOptIn: Boolean = false,
    val selectedLocalModel: LocalModelOption = LocalModelOption.QWEN3_0_6B_FAST,
    val useGpuForLocalAi: Boolean = false,
    val speakResponses: Boolean = true,
    val autoListenOnLaunch: Boolean = true,
    val glassTintLevel: Float = 0.65f,
    val useQwen3Tts: Boolean = true,
    val selectedQwen3Voice: Qwen3Voice = Qwen3Voice.SERENA,
    val continuousVoiceConversation: Boolean = true,
    val qwen3SpeechRate: Float = 1.05f,
    val qwen3Pitch: Float = 1.0f,
    val connectors: Map<ConnectorType, ConnectorConfig> = ConnectorType.entries.associateWith { ConnectorConfig(it) }
)

enum class DeviceControlType {
    FLASHLIGHT,
    VOLUME_MEDIA,
    VOLUME_RING,
    BRIGHTNESS,
    DO_NOT_DISTURB
}

enum class SpecialPermissionType {
    WRITE_SETTINGS,
    DND_POLICY,
    NOTIFICATION_LISTENER
}

enum class ActionIconType {
    PHONE,
    MESSAGE,
    EMAIL,
    APP,
    MAP,
    MUSIC,
    CAMERA,
    CALENDAR,
    WEB,
    SETTINGS,
    NOTE,
    CAR,
    FLIGHT
}

data class InboxMessageItem(
    val senderOrTitle: String,
    val subjectOrPreview: String,
    val timeLabel: String
)

data class RentalCarItem(
    val category: String,
    val modelName: String,
    val dailyRate: String,
    val provider: String,
    val features: String
)

sealed interface SiriCardPayload {
    data class TextResponse(
        val title: String? = null,
        val body: String,
        val copyableText: String? = null
    ) : SiriCardPayload

    data class WeatherCard(
        val city: String,
        val tempF: Int,
        val condition: String,
        val highF: Int,
        val lowF: Int,
        val windMph: Int
    ) : SiriCardPayload

    data class TrafficCard(
        val destination: String,
        val distanceText: String,
        val durationText: String
    ) : SiriCardPayload

    data class WebPictureCard(
        val title: String,
        val caption: String,
        val imageUrl: String,
        val articleUrl: String? = null
    ) : SiriCardPayload

    data class InboxSummaryCard(
        val providerName: String,
        val items: List<InboxMessageItem>,
        val packageToOpen: String? = null
    ) : SiriCardPayload

    data class TeslaControlCard(
        val vehicleName: String,
        val statusText: String,
        val packageToOpen: String = "com.teslamotors.tesla"
    ) : SiriCardPayload

    data class DeviceControlCard(
        val title: String,
        val subtitle: String,
        val controlType: DeviceControlType,
        val isEnabled: Boolean? = null,
        val sliderValue: Float? = null,
        val needsPermissionAction: SpecialPermissionType? = null
    ) : SiriCardPayload

    data class TelemetryCard(
        val batteryPct: Int,
        val isCharging: Boolean,
        val networkLabel: String,
        val mediaVolPct: Int,
        val ringVolPct: Int,
        val freeStorageGb: String,
        val torchOn: Boolean,
        val dndOn: Boolean
    ) : SiriCardPayload

    data class TimerCard(
        val id: String,
        val label: String,
        val totalSeconds: Int,
        val remainingSeconds: Int,
        val isRunning: Boolean
    ) : SiriCardPayload

    data class AlarmCard(
        val timeText: String,
        val label: String
    ) : SiriCardPayload

    data class AppActionCard(
        val title: String,
        val subtitle: String,
        val actionLabel: String,
        val iconType: ActionIconType
    ) : SiriCardPayload

    data class RoutineProgressCard(
        val routineName: String,
        val steps: List<String>
    ) : SiriCardPayload

    data class NotesCard(
        val notes: List<SiriNote>
    ) : SiriCardPayload

    data class DictionaryCard(
        val word: String,
        val phonetic: String,
        val partOfSpeech: String,
        val definition: String,
        val example: String
    ) : SiriCardPayload

    data class CalculationCard(
        val expression: String,
        val resultText: String,
        val subtitle: String
    ) : SiriCardPayload

    data class TranslationCard(
        val sourceText: String,
        val translatedText: String,
        val targetLanguage: String
    ) : SiriCardPayload

    data class SmsDraftCard(
        val recipientName: String,
        val phoneNumber: String,
        val body: String,
        val isSentDirectly: Boolean
    ) : SiriCardPayload

    data class PermissionPromptCard(
        val title: String,
        val reason: String,
        val permissionType: SpecialPermissionType
    ) : SiriCardPayload

    data class SetupLocalAiPromptCard(
        val reason: String
    ) : SiriCardPayload

    data class FlightStatusCard(
        val flightNumber: String,
        val airline: String,
        val route: String,
        val departureAirport: String,
        val arrivalAirport: String,
        val departureTime: String,
        val arrivalTime: String,
        val status: String,
        val terminalGate: String,
        val duration: String,
        val aircraft: String,
        val trackingUrl: String
    ) : SiriCardPayload

    data class RentalCarCard(
        val location: String,
        val dates: String,
        val options: List<RentalCarItem>,
        val bookingUrl: String
    ) : SiriCardPayload

    data class MediaPlaybackCard(
        val title: String,
        val artist: String,
        val appName: String,
        val isPlaying: Boolean,
        val actionUri: String? = null,
        val webFallbackUrl: String? = null
    ) : SiriCardPayload
}

data class SiriNote(
    val id: String,
    val text: String,
    val createdAtMs: Long
)

data class SiriTurn(
    val id: String,
    val userQuery: String,
    val siriReply: String,
    val cards: List<SiriCardPayload>,
    val sourceTags: List<String> = emptyList(),
    val timestampMs: Long
)

data class ConversationHistoryItem(
    val id: String,
    val title: String,
    val preview: String,
    val dateLabel: String,
    val updatedAtMs: Long
)
