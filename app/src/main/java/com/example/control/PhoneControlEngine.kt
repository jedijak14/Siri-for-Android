package com.example.control

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.provider.Telephony
import android.telephony.SmsManager
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.data.SiriPreferencesRepository
import com.example.model.ActionIconType
import com.example.model.ConnectorConfig
import com.example.model.ConnectorType
import com.example.model.DeviceControlType
import com.example.model.InboxMessageItem
import com.example.model.SiriCardPayload
import com.example.model.SiriSettings
import com.example.model.SpecialPermissionType
import com.example.network.SiriOnlineToolsClient
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

data class ToolExecutionResult(
    val spokenSummary: String,
    val cards: List<SiriCardPayload>,
    val stepLog: String,
    val windowBrightnessOverride: Float? = null,
    val startedTimer: SiriCardPayload.TimerCard? = null
)

class PhoneControlEngine(
    private val context: Context,
    private val prefsRepo: SiriPreferencesRepository,
    private val onlineTools: SiriOnlineToolsClient = SiriOnlineToolsClient()
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Volatile
    var isTorchOn: Boolean = false
        private set

    init {
        runCatching {
            cameraManager.registerTorchCallback(
                object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        isTorchOn = enabled
                    }
                },
                null
            )
        }
    }

    fun hasContactsPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    fun hasCalendarPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED

    fun hasSmsReadPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED

    fun hasSmsSendPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.SEND_SMS
    ) == PackageManager.PERMISSION_GRANTED

    fun hasCallPhonePermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CALL_PHONE
    ) == PackageManager.PERMISSION_GRANTED

    fun hasCallLogPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CALL_LOG
    ) == PackageManager.PERMISSION_GRANTED

    fun hasNotificationAccess(): Boolean = false

    fun resolveContactPhone(nameQuery: String): Pair<String, String>? {
        val clean = nameQuery.trim()
        if (clean.isEmpty()) return null
        if (clean.any { it.isDigit() } && clean.replace(Regex("[^0-9]"), "").length >= 7) {
            return clean to clean
        }
        if (!hasContactsPermission()) return null

        return runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$clean%")
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayName = cursor.getString(0) ?: clean
                    val number = cursor.getString(1) ?: ""
                    if (number.isNotBlank()) displayName to number else null
                } else null
            }
        }.getOrNull()
    }

    private fun resolveContactNameByNumber(phoneNumber: String): String {
        if (phoneNumber.isBlank() || !hasContactsPermission()) return phoneNumber
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) ?: phoneNumber else phoneNumber
            } ?: phoneNumber
        }.getOrDefault(phoneNumber)
    }

    fun readRecentSms(): ToolExecutionResult {
        if (!hasSmsReadPermission()) {
            return openMessagesApp().copy(
                spokenSummary = "Grant Direct SMS permission in Settings so Siri can read your latest texts directly. Opening Messages."
            )
        }
        val items = mutableListOf<InboxMessageItem>()
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
        runCatching {
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                while (cursor.moveToNext() && items.size < 5) {
                    val addr = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: "Unknown"
                    val body = cursor.getString(1)?.trim().orEmpty()
                    val dateMs = cursor.getLong(2)
                    val senderName = resolveContactNameByNumber(addr)
                    items.add(
                        InboxMessageItem(
                            senderOrTitle = senderName,
                            subjectOrPreview = body.ifBlank { "(Empty message)" },
                            timeLabel = timeFmt.format(Date(dateMs))
                        )
                    )
                }
            }
        }
        val summary = if (items.isEmpty()) {
            "You don't have any SMS messages in your inbox."
        } else {
            val first = items.first()
            "Your latest text is from ${first.senderOrTitle}: ${first.subjectOrPreview}"
        }
        return ToolExecutionResult(
            spokenSummary = summary,
            cards = listOf(
                SiriCardPayload.InboxSummaryCard(
                    providerName = "Messages (SMS)",
                    items = items,
                    packageToOpen = null
                )
            ),
            stepLog = "Read ${items.size} SMS messages"
        )
    }

    fun readRecentCalls(): ToolExecutionResult {
        if (!hasCallLogPermission()) {
            return ToolExecutionResult(
                spokenSummary = "Allow Call Log permission in Siri Settings to check recent or missed calls.",
                cards = listOf(
                    SiriCardPayload.AppActionCard("Open Phone", "View recent calls", "Phone", ActionIconType.PHONE)
                ),
                stepLog = "Call log permission needed"
            )
        }
        val items = mutableListOf<InboxMessageItem>()
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
        runCatching {
            val projection = arrayOf(
                CallLog.Calls.CACHED_NAME,
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE
            )
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                while (cursor.moveToNext() && items.size < 5) {
                    val cachedName = cursor.getString(0)
                    val number = cursor.getString(1) ?: "Unknown"
                    val type = cursor.getInt(2)
                    val dateMs = cursor.getLong(3)
                    val name = cachedName?.takeIf { it.isNotBlank() } ?: resolveContactNameByNumber(number)
                    val typeStr = when (type) {
                        CallLog.Calls.MISSED_TYPE -> "Missed Call"
                        CallLog.Calls.INCOMING_TYPE -> "Incoming Call"
                        CallLog.Calls.OUTGOING_TYPE -> "Outgoing Call"
                        else -> "Call"
                    }
                    items.add(
                        InboxMessageItem(
                            senderOrTitle = name,
                            subjectOrPreview = "$typeStr • $number",
                            timeLabel = timeFmt.format(Date(dateMs))
                        )
                    )
                }
            }
        }
        val summary = if (items.isEmpty()) {
            "No recent calls found in your call log."
        } else {
            val top = items.first()
            "Latest call: ${top.senderOrTitle} (${top.subjectOrPreview})."
        }
        return ToolExecutionResult(
            spokenSummary = summary,
            cards = listOf(
                SiriCardPayload.InboxSummaryCard(
                    providerName = "Recent Calls",
                    items = items,
                    packageToOpen = null
                )
            ),
            stepLog = "Read ${items.size} recent calls"
        )
    }

    fun readActiveNotifications(): ToolExecutionResult {
        return ToolExecutionResult(
            spokenSummary = "I need Notification Access to read your alerts. Enable it below and I'll summarize your notifications.",
            cards = listOf(
                SiriCardPayload.PermissionPromptCard(
                    title = "Notification Access",
                    reason = "Allow Siri to read your notifications so I can summarize alerts, messages, and app updates for you.",
                    permissionType = SpecialPermissionType.NOTIFICATION_LISTENER
                ),
                SiriCardPayload.AppActionCard(
                    title = "Messages",
                    subtitle = "Open Android Messages inbox",
                    actionLabel = "Messages",
                    iconType = ActionIconType.MESSAGE
                )
            ),
            stepLog = "Notification access required"
        )
    }

    suspend fun checkWeather(location: String): ToolExecutionResult =
        onlineTools.fetchWeather(location)

    suspend fun checkTraffic(origin: String?, destination: String): ToolExecutionResult =
        onlineTools.fetchTraffic(origin, destination)

    suspend fun searchWebRich(query: String): ToolExecutionResult =
        onlineTools.searchWebWithPicture(query)

    suspend fun defineWord(word: String): ToolExecutionResult =
        onlineTools.defineWord(word)

    suspend fun convertCurrency(amount: Double, from: String, to: String): ToolExecutionResult =
        onlineTools.convertCurrency(amount, from, to)

    suspend fun translateText(phrase: String, targetLanguage: String): ToolExecutionResult =
        onlineTools.translateText(phrase, targetLanguage)

    suspend fun searchFlights(query: String): ToolExecutionResult =
        onlineTools.trackOrSearchFlight(query)

    suspend fun searchRentalCars(location: String): ToolExecutionResult =
        onlineTools.searchRentalCars(location)

    fun searchMessagesAndInboxes(query: String, settings: SiriSettings): ToolExecutionResult {
        val cleanQuery = query.trim()
        val items = mutableListOf<InboxMessageItem>()
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())

        if (hasSmsReadPermission()) {
            runCatching {
                val projection = arrayOf(
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE
                )
                val selection = "${Telephony.Sms.BODY} LIKE ? OR ${Telephony.Sms.ADDRESS} LIKE ?"
                val selectionArgs = arrayOf("%$cleanQuery%", "%$cleanQuery%")
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    while (cursor.moveToNext() && items.size < 5) {
                        val addr = cursor.getString(0) ?: "Unknown"
                        val body = cursor.getString(1)?.trim().orEmpty()
                        val dateMs = cursor.getLong(2)
                        val name = resolveContactNameByNumber(addr)
                        items.add(
                            InboxMessageItem(
                                senderOrTitle = "$name (SMS)",
                                subjectOrPreview = body,
                                timeLabel = timeFmt.format(Date(dateMs))
                            )
                        )
                    }
                }
            }
        }



        if (hasCalendarPermission()) {
            runCatching {
                val now = System.currentTimeMillis()
                val monthAhead = now + 30L * 24 * 60 * 60 * 1000
                val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
                android.content.ContentUris.appendId(builder, now - 7L * 24 * 60 * 60 * 1000)
                android.content.ContentUris.appendId(builder, monthAhead)
                val selection = "${CalendarContract.Instances.TITLE} LIKE ? OR ${CalendarContract.Instances.EVENT_LOCATION} LIKE ?"
                val args = arrayOf("%$cleanQuery%", "%$cleanQuery%")
                context.contentResolver.query(
                    builder.build(),
                    arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.EVENT_LOCATION, CalendarContract.Instances.BEGIN),
                    selection,
                    args,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    while (cursor.moveToNext() && items.size < 7) {
                        val title = cursor.getString(0) ?: "Event"
                        val loc = cursor.getString(1) ?: "Calendar"
                        val begin = cursor.getLong(2)
                        items.add(
                            InboxMessageItem(
                                senderOrTitle = "$title (Calendar)",
                                subjectOrPreview = loc,
                                timeLabel = timeFmt.format(Date(begin))
                            )
                        )
                    }
                }
            }
        }

        val summary = if (items.isNotEmpty()) {
            "Found ${items.size} result" + (if (items.size > 1) "s" else "") +
                " matching \"$cleanQuery\" in your messages and inboxes. First from ${items.first().senderOrTitle}."
        } else {
            "I couldn't find any messages or notifications mentioning \"$cleanQuery\"."
        }

        return ToolExecutionResult(
            spokenSummary = summary,
            cards = listOf(
                SiriCardPayload.InboxSummaryCard(
                    providerName = "Search: \"$cleanQuery\"",
                    items = items,
                    packageToOpen = "com.google.android.apps.messaging"
                )
            ),
            stepLog = "Searched inboxes for \"$cleanQuery\" (${items.size} matches)"
        )
    }

    suspend fun checkConnector(type: ConnectorType, settings: SiriSettings): ToolExecutionResult {
        val cfg = settings.connectors[type] ?: ConnectorConfig(type)
        if (type == ConnectorType.GOOGLE_CALENDAR && cfg.oauthToken.isBlank() && hasCalendarPermission()) {
            return readDeviceCalendarEvents()
        }
        return onlineTools.fetchConnectorInbox(cfg)
    }

    suspend fun checkAllInboxes(settings: SiriSettings): ToolExecutionResult {
        val inboxTypes = listOf(
            ConnectorType.GMAIL,
            ConnectorType.OUTLOOK,
            ConnectorType.MICROSOFT_TEAMS,
            ConnectorType.GOOGLE_CALENDAR
        )
        val enabledWithTokens = inboxTypes
            .mapNotNull { settings.connectors[it] }
            .filter { it.enabled && it.oauthToken.isNotBlank() }

        val cards = mutableListOf<SiriCardPayload>()
        val summaryParts = mutableListOf<String>()

        if (hasCalendarPermission()) {
            val calResult = readDeviceCalendarEvents()
            cards.addAll(calResult.cards)
            summaryParts.add(calResult.spokenSummary)
        }

        for (cfg in enabledWithTokens) {
            val res = onlineTools.fetchConnectorInbox(cfg)
            cards.addAll(res.cards)
            summaryParts.add(res.spokenSummary)
        }

        if (cards.isEmpty()) {
            val enabledApps = inboxTypes.mapNotNull { settings.connectors[it] }.filter { it.enabled }
            return ToolExecutionResult(
                spokenSummary = "Open Messages or configure your Gmail, Outlook, Microsoft Teams, or Calendar connectors in Settings -> Connectors to check all inboxes in one place.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = "Messages",
                        subtitle = "Open Android Messages inbox",
                        actionLabel = "Messages",
                        iconType = ActionIconType.MESSAGE
                    ),
                    SiriCardPayload.AppActionCard(
                        title = "Configured Connectors (${enabledApps.size})",
                        subtitle = "Add Gmail, Outlook, or Teams token in Settings",
                        actionLabel = "Settings",
                        iconType = ActionIconType.SETTINGS
                    )
                ),
                stepLog = "Checked All Inboxes"
            )
        }

        return ToolExecutionResult(
            spokenSummary = summaryParts.joinToString(" "),
            cards = cards,
            stepLog = "Checked ${cards.size} inboxes"
        )
    }

    suspend fun controlTesla(action: String, settings: SiriSettings): ToolExecutionResult {
        val cfg = settings.connectors[ConnectorType.TESLA] ?: ConnectorConfig(ConnectorType.TESLA)
        return onlineTools.controlTesla(action, cfg)
    }

    fun readDeviceCalendarEvents(): ToolExecutionResult {
        if (!hasCalendarPermission()) {
            return ToolExecutionResult(
                spokenSummary = "Allow Calendar permission or connect Google Calendar in Settings so Siri can read your schedule.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = "Open Calendar",
                        subtitle = "View upcoming events",
                        actionLabel = "Calendar",
                        iconType = ActionIconType.CALENDAR
                    )
                ),
                stepLog = "Calendar permission needed"
            )
        }

        val now = System.currentTimeMillis()
        val weekAhead = now + 7L * 24 * 60 * 60 * 1000
        val events = mutableListOf<InboxMessageItem>()
        val timeFmt = SimpleDateFormat("EEE h:mm a", Locale.getDefault())

        runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            android.content.ContentUris.appendId(builder, now)
            android.content.ContentUris.appendId(builder, weekAhead)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.BEGIN
            )
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && events.size < 5) {
                    val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: "Calendar Event"
                    val loc = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: "Device Calendar"
                    val begin = cursor.getLong(2)
                    events.add(
                        InboxMessageItem(
                            senderOrTitle = title,
                            subjectOrPreview = loc,
                            timeLabel = timeFmt.format(Date(begin))
                        )
                    )
                }
            }
        }

        val summary = if (events.isEmpty()) {
            "Your calendar is clear for the next 7 days."
        } else {
            "You have ${events.size} upcoming event" + (if (events.size > 1) "s" else "") +
                ". Next: ${events.first().senderOrTitle} (${events.first().timeLabel})."
        }

        return ToolExecutionResult(
            spokenSummary = summary,
            cards = listOf(
                SiriCardPayload.InboxSummaryCard(
                    providerName = "Calendar",
                    items = events,
                    packageToOpen = "com.google.android.calendar"
                )
            ),
            stepLog = "Read ${events.size} calendar events"
        )
    }

    fun openMessagesApp(): ToolExecutionResult {
        val intent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        return ToolExecutionResult(
            spokenSummary = if (launched) "Opening Messages." else "Couldn't open Messages app.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "Messages",
                    subtitle = "Tap to compose or view conversations",
                    actionLabel = "Messages",
                    iconType = ActionIconType.MESSAGE
                )
            ),
            stepLog = "Opened Messages"
        )
    }

    fun openPackageOrFallback(packageName: String?, title: String) {
        val pm = context.packageManager
        val launch = packageName?.let { pm.getLaunchIntentForPackage(it) }?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch != null) {
            runCatching { context.startActivity(launch) }
        } else {
            openApp(title)
        }
    }

    fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun setFlashlight(enabled: Boolean): ToolExecutionResult {
        val cameraId = runCatching {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()

        return if (cameraId != null) {
            val result = runCatching {
                cameraManager.setTorchMode(cameraId, enabled)
                isTorchOn = enabled
            }
            if (result.isSuccess) {
                val stateText = if (enabled) "on" else "off"
                ToolExecutionResult(
                    spokenSummary = "I've turned the flashlight $stateText.",
                    cards = listOf(
                        SiriCardPayload.DeviceControlCard(
                            title = "Flashlight",
                            subtitle = if (enabled) "Torch is currently on" else "Torch is off",
                            controlType = DeviceControlType.FLASHLIGHT,
                            isEnabled = enabled
                        )
                    ),
                    stepLog = "Turned flashlight $stateText"
                )
            } else {
                ToolExecutionResult(
                    spokenSummary = "I couldn't switch the flashlight on this device.",
                    cards = listOf(
                        SiriCardPayload.TextResponse(
                            title = "Flashlight",
                            body = "Camera flash hardware is busy or unavailable."
                        )
                    ),
                    stepLog = "Flashlight unavailable"
                )
            }
        } else {
            ToolExecutionResult(
                spokenSummary = "This device doesn't report a camera flashlight.",
                cards = listOf(
                    SiriCardPayload.TextResponse(
                        title = "Flashlight",
                        body = "No hardware camera flash was detected on this device."
                    )
                ),
                stepLog = "No hardware flash detected"
            )
        }
    }

    fun adjustVolume(
        streamName: String = "media",
        percent: Int? = null,
        deltaSteps: Int? = null,
        mute: Boolean? = null
    ): ToolExecutionResult {
        val stream = when (streamName.lowercase()) {
            "ring", "ringer", "call" -> AudioManager.STREAM_RING
            "alarm" -> AudioManager.STREAM_ALARM
            "notification", "notifications" -> AudioManager.STREAM_NOTIFICATION
            else -> AudioManager.STREAM_MUSIC
        }
        val label = when (stream) {
            AudioManager.STREAM_RING -> "Ring Volume"
            AudioManager.STREAM_ALARM -> "Alarm Volume"
            AudioManager.STREAM_NOTIFICATION -> "Notification Volume"
            else -> "Media Volume"
        }
        val controlType = if (stream == AudioManager.STREAM_RING) {
            DeviceControlType.VOLUME_RING
        } else {
            DeviceControlType.VOLUME_MEDIA
        }

        val maxVol = audioManager.getStreamMaxVolume(stream).coerceAtLeast(1)
        val currentVol = audioManager.getStreamVolume(stream)

        val targetVol = when {
            mute == true -> 0
            percent != null -> ((percent.coerceIn(0, 100) / 100f) * maxVol).roundToInt()
            deltaSteps != null -> (currentVol + deltaSteps).coerceIn(0, maxVol)
            else -> currentVol
        }

        runCatching {
            audioManager.setStreamVolume(stream, targetVol, 0)
        }
        val newPct = ((targetVol.toFloat() / maxVol.toFloat()) * 100f).roundToInt()

        return ToolExecutionResult(
            spokenSummary = if (newPct == 0) "$label is muted." else "$label is now at $newPct percent.",
            cards = listOf(
                SiriCardPayload.DeviceControlCard(
                    title = label,
                    subtitle = if (newPct == 0) "Muted (0%)" else "$newPct%",
                    controlType = controlType,
                    sliderValue = targetVol.toFloat() / maxVol.toFloat()
                )
            ),
            stepLog = "Set $label to $newPct%"
        )
    }

    fun setBrightness(percent: Int): ToolExecutionResult {
        val clamped = percent.coerceIn(5, 100)
        val normalized = clamped / 100f
        val canWrite = Settings.System.canWrite(context)

        if (canWrite) {
            val sysVal = (normalized * 255f).roundToInt().coerceIn(5, 255)
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    sysVal
                )
            }
            return ToolExecutionResult(
                spokenSummary = "Screen brightness set to $clamped percent.",
                cards = listOf(
                    SiriCardPayload.DeviceControlCard(
                        title = "Display Brightness",
                        subtitle = "$clamped% (System)",
                        controlType = DeviceControlType.BRIGHTNESS,
                        sliderValue = normalized
                    )
                ),
                stepLog = "Set system brightness to $clamped%",
                windowBrightnessOverride = normalized
            )
        }

        return ToolExecutionResult(
            spokenSummary = "I adjusted Siri's display brightness to $clamped percent. Allow Modify System Settings to control global screen brightness.",
            cards = listOf(
                SiriCardPayload.DeviceControlCard(
                    title = "Display Brightness",
                    subtitle = "$clamped% (App Window) — grant permission for system-wide control",
                    controlType = DeviceControlType.BRIGHTNESS,
                    sliderValue = normalized,
                    needsPermissionAction = SpecialPermissionType.WRITE_SETTINGS
                )
            ),
            stepLog = "Adjusted brightness to $clamped% (window)",
            windowBrightnessOverride = normalized
        )
    }

    fun setDoNotDisturb(enabled: Boolean): ToolExecutionResult {
        val granted = notificationManager.isNotificationPolicyAccessGranted
        if (granted) {
            runCatching {
                val filter = if (enabled) {
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY
                } else {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                }
                notificationManager.setInterruptionFilter(filter)
            }
            val stateText = if (enabled) "on" else "off"
            return ToolExecutionResult(
                spokenSummary = "Do Not Disturb is now $stateText.",
                cards = listOf(
                    SiriCardPayload.DeviceControlCard(
                        title = "Do Not Disturb",
                        subtitle = if (enabled) "Silencing interruptions" else "Notifications active",
                        controlType = DeviceControlType.DO_NOT_DISTURB,
                        isEnabled = enabled
                    )
                ),
                stepLog = "Turned Do Not Disturb $stateText"
            )
        }

        return ToolExecutionResult(
            spokenSummary = "Please allow Do Not Disturb access once so Siri can toggle it directly.",
            cards = listOf(
                SiriCardPayload.DeviceControlCard(
                    title = "Do Not Disturb",
                    subtitle = "One-time permission needed to toggle system DND",
                    controlType = DeviceControlType.DO_NOT_DISTURB,
                    isEnabled = false,
                    needsPermissionAction = SpecialPermissionType.DND_POLICY
                )
            ),
            stepLog = "Prompted for DND policy access"
        )
    }

    fun getDeviceStatus(): ToolExecutionResult {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        val netLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        val mediaMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val mediaPct = ((audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / mediaMax) * 100f).roundToInt()
        val ringMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val ringPct = ((audioManager.getStreamVolume(AudioManager.STREAM_RING).toFloat() / ringMax) * 100f).roundToInt()

        val stat = StatFs(Environment.getDataDirectory().path)
        val freeBytes = stat.availableBytes
        val freeGb = String.format(Locale.US, "%.1f GB", freeBytes / (1024.0 * 1024.0 * 1024.0))

        val dndOn = notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        val card = SiriCardPayload.TelemetryCard(
            batteryPct = pct,
            isCharging = isCharging,
            networkLabel = netLabel,
            mediaVolPct = mediaPct,
            ringVolPct = ringPct,
            freeStorageGb = freeGb,
            torchOn = isTorchOn,
            dndOn = dndOn
        )

        val chargingStr = if (isCharging) "and charging" else ""
        return ToolExecutionResult(
            spokenSummary = "Your battery is at $pct percent $chargingStr, network is $netLabel, media volume is $mediaPct percent, and $freeGb of storage is free.",
            cards = listOf(card),
            stepLog = "Read device telemetry ($pct% battery, $netLabel)"
        )
    }

    fun startTimer(seconds: Int, label: String = "Timer"): ToolExecutionResult {
        val safeSeconds = seconds.coerceIn(5, 86400)
        val cleanLabel = label.ifBlank { "Timer" }

        val clockIntent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, cleanLabel)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            if (clockIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(clockIntent)
            }
        }

        val timerCard = SiriCardPayload.TimerCard(
            id = UUID.randomUUID().toString(),
            label = cleanLabel,
            totalSeconds = safeSeconds,
            remainingSeconds = safeSeconds,
            isRunning = true
        )

        val friendlyDuration = when {
            safeSeconds >= 3600 -> "${safeSeconds / 3600} hour ${(safeSeconds % 3600) / 60} minute"
            safeSeconds >= 60 -> "${safeSeconds / 60} minute" + if (safeSeconds % 60 > 0) " ${safeSeconds % 60} second" else ""
            else -> "$safeSeconds second"
        }

        return ToolExecutionResult(
            spokenSummary = "I've set a $friendlyDuration timer for $cleanLabel.",
            cards = listOf(timerCard),
            stepLog = "Started $friendlyDuration timer ($cleanLabel)",
            startedTimer = timerCard
        )
    }

    fun setAlarm(hour24: Int, minute: Int, label: String = "Alarm"): ToolExecutionResult {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val cleanLabel = label.ifBlank { "Siri Alarm" }

        val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, cleanLabel)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            if (alarmIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(alarmIntent)
                true
            } else false
        }.getOrDefault(false)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
        }
        val formatted = SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time)
        val subtitle = if (launched) "$cleanLabel • Scheduled" else "$cleanLabel • Ready in Clock"

        return ToolExecutionResult(
            spokenSummary = "I've set an alarm for $formatted.",
            cards = listOf(SiriCardPayload.AlarmCard(timeText = formatted, label = subtitle)),
            stepLog = "Set alarm for $formatted ($cleanLabel)"
        )
    }

    fun openApp(appName: String): ToolExecutionResult {
        val query = appName.trim().lowercase(Locale.US)
        val pm = context.packageManager

        val packageMap = mapOf(
            "youtube" to "com.google.android.youtube",
            "spotify" to "com.spotify.music",
            "whatsapp" to "com.whatsapp",
            "instagram" to "com.instagram.android",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "gmail" to "com.google.android.gm",
            "google drive" to "com.google.android.apps.docs",
            "drive" to "com.google.android.apps.docs",
            "outlook" to "com.microsoft.office.outlook",
            "teams" to "com.microsoft.teams",
            "microsoft teams" to "com.microsoft.teams",
            "onedrive" to "com.microsoft.skydrive",
            "to do" to "com.microsoft.todos",
            "tesla" to "com.teslamotors.tesla",
            "clock" to "com.google.android.deskclock",
            "calculator" to "com.google.android.calculator",
            "calendar" to "com.google.android.calendar",
            "settings" to "com.android.settings"
        )

        val categoryMap = mapOf(
            "browser" to Intent.CATEGORY_APP_BROWSER,
            "internet" to Intent.CATEGORY_APP_BROWSER,
            "calculator" to Intent.CATEGORY_APP_CALCULATOR,
            "calendar" to Intent.CATEGORY_APP_CALENDAR,
            "contacts" to Intent.CATEGORY_APP_CONTACTS,
            "email" to Intent.CATEGORY_APP_EMAIL,
            "mail" to Intent.CATEGORY_APP_EMAIL,
            "gallery" to Intent.CATEGORY_APP_GALLERY,
            "photos" to Intent.CATEGORY_APP_GALLERY,
            "maps" to Intent.CATEGORY_APP_MAPS,
            "messages" to Intent.CATEGORY_APP_MESSAGING,
            "messaging" to Intent.CATEGORY_APP_MESSAGING,
            "sms" to Intent.CATEGORY_APP_MESSAGING,
            "music" to Intent.CATEGORY_APP_MUSIC
        )

        if (query.contains("camera")) return openCamera()
        if (query.contains("setting")) return openSettingsPanel("settings")
        if (query.contains("phone") || query.contains("dialer")) {
            val dialIntent = Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(dialIntent) }
            return ToolExecutionResult(
                spokenSummary = "Opening Phone.",
                cards = listOf(SiriCardPayload.AppActionCard("Phone", "Opened dialer", "Opened", ActionIconType.PHONE)),
                stepLog = "Opened Phone"
            )
        }

        val matchedPkg = packageMap.entries.firstOrNull { query.contains(it.key) }?.value
        if (matchedPkg != null) {
            val launch = pm.getLaunchIntentForPackage(matchedPkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null) {
                context.startActivity(launch)
                val pretty = appName.replaceFirstChar { it.uppercase() }
                return ToolExecutionResult(
                    spokenSummary = "Opening $pretty.",
                    cards = listOf(SiriCardPayload.AppActionCard(pretty, "Launched application", "Opened", ActionIconType.APP)),
                    stepLog = "Opened $pretty"
                )
            }
        }

        val matchedCategory = categoryMap.entries.firstOrNull { query.contains(it.key) }?.value
        if (matchedCategory != null) {
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, matchedCategory).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(catIntent); true }.getOrDefault(false)
            if (started) {
                val pretty = appName.replaceFirstChar { it.uppercase() }
                return ToolExecutionResult(
                    spokenSummary = "Opening $pretty.",
                    cards = listOf(SiriCardPayload.AppActionCard(pretty, "Launched application", "Opened", ActionIconType.APP)),
                    stepLog = "Opened $pretty"
                )
            }
        }

        // Dynamic fallback: search installed launcher apps by display label
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
        val dynamicMatch = installed.firstOrNull { info ->
            info.loadLabel(pm).toString().lowercase(Locale.US).contains(query)
        }
        if (dynamicMatch != null) {
            val pkg = dynamicMatch.activityInfo.packageName
            val launch = pm.getLaunchIntentForPackage(pkg)?.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (launch != null) {
                context.startActivity(launch)
                val label = dynamicMatch.loadLabel(pm).toString()
                return ToolExecutionResult(
                    spokenSummary = "Opening $label.",
                    cards = listOf(SiriCardPayload.AppActionCard(label, "Launched application", "Opened", ActionIconType.APP)),
                    stepLog = "Opened $label"
                )
            }
        }

        return ToolExecutionResult(
            spokenSummary = "I couldn't find $appName installed on this device.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = appName.replaceFirstChar { it.uppercase() },
                    subtitle = "App not found on this device",
                    actionLabel = "Unavailable",
                    iconType = ActionIconType.APP
                )
            ),
            stepLog = "App '$appName' not installed"
        )
    }

    fun openSettingsPanel(panel: String): ToolExecutionResult {
        val p = panel.lowercase()
        val intent = when {
            p.contains("wifi") || p.contains("wi-fi") -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            p.contains("internet") || p.contains("network") || p.contains("data") -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIRELESS_SETTINGS)
                }
            }
            p.contains("bluetooth") -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            p.contains("volume") || p.contains("sound") -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_VOLUME)
                } else {
                    Intent(Settings.ACTION_SOUND_SETTINGS)
                }
            }
            p.contains("display") || p.contains("brightness") -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            p.contains("battery") -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            p.contains("location") -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            p.contains("airplane") -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            else -> Intent(Settings.ACTION_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        runCatching { context.startActivity(intent) }
        val pretty = panel.replaceFirstChar { it.uppercase() }
        return ToolExecutionResult(
            spokenSummary = "Opening $pretty settings.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "$pretty Settings",
                    subtitle = "Opened Android system panel",
                    actionLabel = "Opened",
                    iconType = ActionIconType.SETTINGS
                )
            ),
            stepLog = "Opened $pretty settings"
        )
    }

    fun dialNumber(phoneNumberOrName: String, contactName: String? = null): ToolExecutionResult {
        val resolved = resolveContactPhone(phoneNumberOrName)
        val display = resolved?.first ?: contactName?.takeIf { it.isNotBlank() } ?: phoneNumberOrName
        val number = resolved?.second ?: phoneNumberOrName
        val cleaned = number.replace(Regex("[^0-9+*#]"), "")

        val canDirectCall = hasCallPhonePermission() && cleaned.isNotBlank()
        val intent = when {
            canDirectCall -> Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleaned"))
            cleaned.isNotBlank() -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned"))
            else -> Intent(Intent.ACTION_DIAL)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }

        val hint = when {
            canDirectCall -> "Calling $display now."
            cleaned.isBlank() && !hasContactsPermission() ->
                "Allow Contacts permission in Siri so I can look up $display's number automatically."
            else -> "Ready to call $display."
        }

        return ToolExecutionResult(
            spokenSummary = hint,
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = if (canDirectCall) "Calling $display" else "Call $display",
                    subtitle = number.ifBlank { "Dialer" },
                    actionLabel = if (canDirectCall) "Calling" else "Dialer",
                    iconType = ActionIconType.PHONE
                )
            ),
            stepLog = if (canDirectCall) "Called $display" else "Opened dialer for $display"
        )
    }

    fun composeSms(recipientOrName: String, message: String): ToolExecutionResult {
        val resolved = if (recipientOrName.isNotBlank()) resolveContactPhone(recipientOrName) else null
        val displayRecipient = resolved?.first ?: recipientOrName
        val phoneNumber = resolved?.second ?: recipientOrName.filter { it.isDigit() || it == '+' }
        val cleanDigits = phoneNumber.replace(Regex("[^0-9+]"), "")

        if (hasSmsSendPermission() && cleanDigits.length >= 3 && message.isNotBlank()) {
            val sent = runCatching {
                val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault()
                }
                val parts = smsManager.divideMessage(message)
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(cleanDigits, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(cleanDigits, null, message, null, null)
                }
                true
            }.getOrDefault(false)

            if (sent) {
                val target = displayRecipient.ifBlank { cleanDigits }
                return ToolExecutionResult(
                    spokenSummary = "Sent text message to $target: \"$message\"",
                    cards = listOf(
                        SiriCardPayload.SmsDraftCard(
                            recipientName = target,
                            phoneNumber = cleanDigits,
                            body = message,
                            isSentDirectly = true
                        )
                    ),
                    stepLog = "Sent direct SMS to $target"
                )
            }
        }

        val uri = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "I've prepared your text message" +
                if (displayRecipient.isNotBlank()) " to $displayRecipient." else ".",
            cards = listOf(
                SiriCardPayload.SmsDraftCard(
                    recipientName = displayRecipient.ifBlank { "New Message" },
                    phoneNumber = cleanDigits,
                    body = message.ifBlank { "Ready in Messages" },
                    isSentDirectly = false
                )
            ),
            stepLog = "Drafted SMS"
        )
    }

    fun messageOnWhatsApp(recipientOrName: String, message: String): ToolExecutionResult {
        val resolved = resolveContactPhone(recipientOrName)
        val display = resolved?.first ?: recipientOrName
        val digits = (resolved?.second ?: recipientOrName).replace(Regex("[^0-9]"), "")
        val url = if (digits.isNotBlank()) {
            "https://wa.me/$digits?text=${Uri.encode(message)}"
        } else {
            "https://api.whatsapp.com/send?text=${Uri.encode(message)}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "Opening WhatsApp message to $display.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "WhatsApp: $display",
                    subtitle = message.ifBlank { "Open chat" },
                    actionLabel = "WhatsApp",
                    iconType = ActionIconType.MESSAGE
                )
            ),
            stepLog = "WhatsApp to $display"
        )
    }

    fun composeEmail(to: String, subject: String, body: String): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(to)}")).apply {
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "I've opened an email draft" + if (to.isNotBlank()) " to $to." else ".",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = if (subject.isNotBlank()) subject else "New Email",
                    subtitle = to.ifBlank { body.ifBlank { "Opened Email app" } },
                    actionLabel = "Mail",
                    iconType = ActionIconType.EMAIL
                )
            ),
            stepLog = "Drafted email"
        )
    }

    fun navigateTo(destination: String, startNavigation: Boolean = true): ToolExecutionResult {
        val uri = if (startNavigation) {
            Uri.parse("google.navigation:q=${Uri.encode(destination)}")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
        }
        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedMaps = runCatching { context.startActivity(mapsIntent); true }.getOrDefault(false)
        if (!launchedMaps) {
            val genericGeo = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("geo:0,0?q=${Uri.encode(destination)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            val launchedGeo = runCatching { context.startActivity(genericGeo); true }.getOrDefault(false)
            if (!launchedGeo) {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=${Uri.encode(destination)}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                runCatching { context.startActivity(webIntent) }
            }
        }
        val verb = if (startNavigation) "Starting Google Maps directions to" else "Searching Google Maps for"
        return ToolExecutionResult(
            spokenSummary = "$verb $destination.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = if (startNavigation) "Directions to $destination" else "Google Maps: $destination",
                    subtitle = "Opened in Google Maps",
                    actionLabel = "Google Maps",
                    iconType = ActionIconType.MAP
                )
            ),
            stepLog = "$verb $destination"
        )
    }

    fun playSpotify(query: String): ToolExecutionResult {
        val cleanQuery = query.trim()
            .replace(Regex("^(?:play|listen to|put on)\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+on\\s+spotify$", RegexOption.IGNORE_CASE), "")
            .trim()

        val byMatch = Regex("^(.*?)\\s+by\\s+(.*)$", RegexOption.IGNORE_CASE).find(cleanQuery)
        val (trackTitle, artistName) = if (byMatch != null) {
            byMatch.groupValues[1].trim() to byMatch.groupValues[2].trim()
        } else {
            cleanQuery to "Spotify"
        }

        val spotifySearchUri = Uri.parse("spotify:search:${Uri.encode(cleanQuery)}")
        val intent = Intent(Intent.ACTION_VIEW, spotifySearchUri).apply {
            setPackage("com.spotify.music")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        var launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)

        if (!launched) {
            val mediaIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, cleanQuery)
                setPackage("com.spotify.music")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launched = runCatching { context.startActivity(mediaIntent); true }.getOrDefault(false)
        }

        if (!launched) {
            val webUri = Uri.parse("https://open.spotify.com/search/${Uri.encode(cleanQuery)}")
            val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }

        val card = SiriCardPayload.MediaPlaybackCard(
            title = trackTitle.ifBlank { cleanQuery },
            artist = artistName,
            appName = "Spotify",
            isPlaying = true,
            actionUri = "spotify:search:${Uri.encode(cleanQuery)}",
            webFallbackUrl = "https://open.spotify.com/search/${Uri.encode(cleanQuery)}"
        )

        return ToolExecutionResult(
            spokenSummary = "Playing $cleanQuery on Spotify.",
            cards = listOf(card),
            stepLog = "Spotify Playback: $cleanQuery"
        )
    }

    fun mediaControl(command: String, query: String? = null): ToolExecutionResult {
        val cmd = command.lowercase()
        if (cmd == "search" && !query.isNullOrBlank()) {
            if (query.lowercase().contains("spotify")) {
                return playSpotify(query)
            }
            val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
            return ToolExecutionResult(
                spokenSummary = if (launched) "Playing $query." else "Searching music for $query.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = "Play $query",
                        subtitle = "Media search dispatched",
                        actionLabel = "Music",
                        iconType = ActionIconType.MUSIC
                    )
                ),
                stepLog = "Media search: $query"
            )
        }

        val keyCode = when (cmd) {
            "pause", "stop" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "back", "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }
        val label = cmd.replaceFirstChar { it.uppercase() }
        return ToolExecutionResult(
            spokenSummary = "Media command sent: $label.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "Media Playback",
                    subtitle = "Sent $label command",
                    actionLabel = label,
                    iconType = ActionIconType.MUSIC
                )
            ),
            stepLog = "Media control: $label"
        )
    }

    fun createCalendarEvent(title: String, location: String? = null, minutesFromNow: Int = 60): ToolExecutionResult {
        val startMs = System.currentTimeMillis() + minutesFromNow.coerceAtLeast(1) * 60_000L
        val endMs = startMs + 3_600_000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Siri Event" })
            if (!location.isNullOrBlank()) {
                putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            }
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "Opening Calendar to add $title.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = title,
                    subtitle = location ?: "Calendar event draft",
                    actionLabel = "Calendar",
                    iconType = ActionIconType.CALENDAR
                )
            ),
            stepLog = "Created calendar event draft: $title"
        )
    }

    fun openCamera(): ToolExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val ok = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!ok) {
            val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
        return ToolExecutionResult(
            spokenSummary = "Opening Camera.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "Camera",
                    subtitle = "Opened device camera",
                    actionLabel = "Camera",
                    iconType = ActionIconType.CAMERA
                )
            ),
            stepLog = "Opened Camera"
        )
    }

    fun openFrontCamera(): ToolExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            putExtra("android.intent.extras.CAMERA_FACING", 1)
            putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
            putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "Opening front camera for a selfie.",
            cards = listOf(
                SiriCardPayload.AppActionCard("Selfie Camera", "Front-facing camera opened", "Camera", ActionIconType.CAMERA)
            ),
            stepLog = "Opened Selfie Camera"
        )
    }

    fun openVideoCamera(): ToolExecutionResult {
        val intent = Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
        return ToolExecutionResult(
            spokenSummary = "Opening video camera.",
            cards = listOf(
                SiriCardPayload.AppActionCard("Video Camera", "Ready to record video", "Camera", ActionIconType.CAMERA)
            ),
            stepLog = "Opened Video Camera"
        )
    }

    fun identifySong(): ToolExecutionResult {
        val pm = context.packageManager
        val shazamIntent = pm.getLaunchIntentForPackage("com.shazam.android")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (shazamIntent != null) {
            runCatching { context.startActivity(shazamIntent) }
            return ToolExecutionResult(
                spokenSummary = "Listening with Shazam to identify this song.",
                cards = listOf(
                    SiriCardPayload.AppActionCard("Shazam", "Identifying music around you", "Shazam", ActionIconType.MUSIC)
                ),
                stepLog = "Launched Shazam"
            )
        }
        val soundSearch = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedSound = runCatching { context.startActivity(soundSearch); true }.getOrDefault(false)
        if (!launchedSound) {
            openApp("Spotify")
        }
        return ToolExecutionResult(
            spokenSummary = "Opening music recognition.",
            cards = listOf(
                SiriCardPayload.AppActionCard("Identify Song", "Opened music recognition", "Music", ActionIconType.MUSIC)
            ),
            stepLog = "Music recognition"
        )
    }

    fun webSearch(query: String): ToolExecutionResult {
        val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(android.app.SearchManager.QUERY, query)
            setPackage("com.google.android.googlequicksearchbox")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedApp = runCatching { context.startActivity(searchIntent); true }.getOrDefault(false)
        if (!launchedApp) {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(browserIntent) }
        }
        return ToolExecutionResult(
            spokenSummary = "Searching Google for $query.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "Google Search",
                    subtitle = query,
                    actionLabel = "Google",
                    iconType = ActionIconType.WEB
                )
            ),
            stepLog = "Google Search: $query"
        )
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Siri", text))
    }

    suspend fun addNote(text: String): ToolExecutionResult {
        prefsRepo.addNote(text)
        val notes = prefsRepo.notesFlow.first()
        return ToolExecutionResult(
            spokenSummary = "Okay, I'll remember \"$text\".",
            cards = listOf(SiriCardPayload.NotesCard(notes = notes)),
            stepLog = "Saved reminder: $text"
        )
    }

    suspend fun recallNote(query: String): ToolExecutionResult {
        val notes = prefsRepo.notesFlow.first()
        val lowerQuery = query.lowercase(Locale.US).trim().trimEnd('?', '.', '!')

        if (lowerQuery.contains("what do you remember") || lowerQuery.contains("all memories") ||
            lowerQuery.contains("show memories") || lowerQuery.contains("list memories") ||
            lowerQuery == "recall" || lowerQuery == "memories" || lowerQuery.contains("what did i ask you to remember") ||
            lowerQuery.contains("everything you remember")
        ) {
            return listNotes()
        }

        if (lowerQuery.contains("park") || lowerQuery.contains("car")) {
            val parkMatch = notes.firstOrNull {
                val l = it.text.lowercase(Locale.US)
                l.contains("park") || l.contains("garage") || l.contains("level") || l.contains("floor") || l.contains("section")
            }
            if (parkMatch != null) {
                return ToolExecutionResult(
                    spokenSummary = "You asked me to remember: \"${parkMatch.text}\".",
                    cards = listOf(SiriCardPayload.NotesCard(notes = listOf(parkMatch))),
                    stepLog = "Recalled parking memory"
                )
            }
        }

        if (lowerQuery.contains("wifi") || lowerQuery.contains("wi-fi") || lowerQuery.contains("password")) {
            val wifiMatch = notes.firstOrNull {
                val l = it.text.lowercase(Locale.US)
                l.contains("wifi") || l.contains("wi-fi") || l.contains("password") || l.contains("network")
            }
            if (wifiMatch != null) {
                return ToolExecutionResult(
                    spokenSummary = "Here's what you remembered: \"${wifiMatch.text}\".",
                    cards = listOf(SiriCardPayload.NotesCard(notes = listOf(wifiMatch))),
                    stepLog = "Recalled password/wifi"
                )
            }
        }

        if (lowerQuery.contains("passport") || lowerQuery.contains("license") || lowerQuery.contains("id number")) {
            val passMatch = notes.firstOrNull {
                val l = it.text.lowercase(Locale.US)
                l.contains("passport") || l.contains("license") || l.contains("id")
            }
            if (passMatch != null) {
                return ToolExecutionResult(
                    spokenSummary = "You asked me to remember: \"${passMatch.text}\".",
                    cards = listOf(SiriCardPayload.NotesCard(notes = listOf(passMatch))),
                    stepLog = "Recalled ID memory"
                )
            }
        }

        if (lowerQuery.contains("gate") || lowerQuery.contains("flight") || lowerQuery.contains("boarding")) {
            val gateMatch = notes.firstOrNull {
                val l = it.text.lowercase(Locale.US)
                l.contains("gate") || l.contains("flight") || l.contains("terminal")
            }
            if (gateMatch != null) {
                return ToolExecutionResult(
                    spokenSummary = "You asked me to remember: \"${gateMatch.text}\".",
                    cards = listOf(SiriCardPayload.NotesCard(notes = listOf(gateMatch))),
                    stepLog = "Recalled flight/gate"
                )
            }
        }

        if (lowerQuery.contains("birthday") || lowerQuery.contains("anniversary")) {
            val bdayMatch = notes.firstOrNull {
                val l = it.text.lowercase(Locale.US)
                l.contains("birthday") || l.contains("bday") || l.contains("anniversary")
            }
            if (bdayMatch != null) {
                return ToolExecutionResult(
                    spokenSummary = "Here is what I have remembered: \"${bdayMatch.text}\".",
                    cards = listOf(SiriCardPayload.NotesCard(notes = listOf(bdayMatch))),
                    stepLog = "Recalled date"
                )
            }
        }

        val stopWords = setOf("where", "did", "what", "is", "my", "was", "the", "that", "remember", "when", "how", "who", "tell", "me", "about", "recall")
        val keywords = lowerQuery
            .replace(Regex("[^a-z0-9 ]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 2 && it !in stopWords }

        val ranked = notes.map { note ->
            val l = note.text.lowercase(Locale.US)
            val score = keywords.count { l.contains(it) }
            note to score
        }.filter { it.second > 0 }.sortedByDescending { it.second }

        val best = ranked.firstOrNull()?.first
        return if (best != null) {
            ToolExecutionResult(
                spokenSummary = "You asked me to remember: \"${best.text}\".",
                cards = listOf(SiriCardPayload.NotesCard(notes = listOf(best))),
                stepLog = "Recalled memory"
            )
        } else if (notes.isNotEmpty()) {
            ToolExecutionResult(
                spokenSummary = "I couldn't find a memory specifically matching \"$query\". Here are all your saved memories.",
                cards = listOf(SiriCardPayload.NotesCard(notes = notes)),
                stepLog = "Listed all memories"
            )
        } else {
            ToolExecutionResult(
                spokenSummary = "You haven't asked me to remember anything yet. Say \"Remember that...\" to save anything you need.",
                cards = listOf(SiriCardPayload.NotesCard(notes = emptyList())),
                stepLog = "No memories saved"
            )
        }
    }

    suspend fun listNotes(): ToolExecutionResult {
        val notes = prefsRepo.notesFlow.first()
        val summary = if (notes.isEmpty()) {
            "You don't have any reminders right now."
        } else {
            "You have ${notes.size} reminder" + (if (notes.size > 1) "s" else "") + ": ${notes.first().text}."
        }
        return ToolExecutionResult(
            spokenSummary = summary,
            cards = listOf(SiriCardPayload.NotesCard(notes = notes)),
            stepLog = "Listed ${notes.size} reminders"
        )
    }

    fun getCurrentTimeAndDate(): ToolExecutionResult {
        val now = Date()
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now)
        val dateStr = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(now)
        return ToolExecutionResult(
            spokenSummary = "It's $timeStr on $dateStr.",
            cards = listOf(
                SiriCardPayload.TextResponse(
                    title = timeStr,
                    body = dateStr
                )
            ),
            stepLog = "Checked time ($timeStr)"
        )
    }

    suspend fun runNamedRoutine(name: String): ToolExecutionResult {
        return when {
            name.contains("Morning", ignoreCase = true) -> {
                val timeRes = getCurrentTimeAndDate()
                val statusRes = getDeviceStatus()
                val notes = prefsRepo.notesFlow.first()
                val steps = listOf(
                    timeRes.stepLog,
                    statusRes.stepLog,
                    "Loaded ${notes.size} reminders"
                )
                ToolExecutionResult(
                    spokenSummary = "Good morning. ${timeRes.spokenSummary} ${statusRes.spokenSummary}",
                    cards = listOf(
                        SiriCardPayload.RoutineProgressCard("Morning Briefing", steps),
                        statusRes.cards.first(),
                        SiriCardPayload.NotesCard(notes)
                    ),
                    stepLog = "Ran Morning Briefing"
                )
            }
            name.contains("Goodnight", ignoreCase = true) -> {
                val bright = setBrightness(15)
                val dnd = setDoNotDisturb(true)
                val alarm = setAlarm(7, 0, "Wake Up")
                val steps = listOf(bright.stepLog, dnd.stepLog, alarm.stepLog)
                ToolExecutionResult(
                    spokenSummary = "Goodnight. I dimmed your display, checked Do Not Disturb, and set your 7:00 AM alarm.",
                    cards = listOf(
                        SiriCardPayload.RoutineProgressCard("Goodnight Mode", steps),
                        alarm.cards.first()
                    ) + dnd.cards.filter { it is SiriCardPayload.DeviceControlCard && it.needsPermissionAction != null },
                    stepLog = "Ran Goodnight Mode",
                    windowBrightnessOverride = bright.windowBrightnessOverride
                )
            }
            name.contains("Focus", ignoreCase = true) -> {
                val vol = adjustVolume("media", percent = 0, mute = true)
                val dnd = setDoNotDisturb(true)
                val steps = listOf(vol.stepLog, dnd.stepLog)
                ToolExecutionResult(
                    spokenSummary = "Focus mode active. Media is muted and Do Not Disturb was checked.",
                    cards = listOf(
                        SiriCardPayload.RoutineProgressCard("Focus Mode", steps)
                    ) + dnd.cards.filter { it is SiriCardPayload.DeviceControlCard && it.needsPermissionAction != null },
                    stepLog = "Ran Focus Mode"
                )
            }
            else -> setFlashlight(!isTorchOn)
        }
    }
}
