package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ConnectorConfig
import com.example.model.ConnectorType
import com.example.model.ConversationHistoryItem
import com.example.model.LocalModelOption
import com.example.model.Qwen3Voice
import com.example.model.SiriNote
import com.example.model.SiriSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.siriDataStore: DataStore<Preferences> by preferencesDataStore(name = "siri_preferences")

class SiriPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val SETUP_COMPLETED = booleanPreferencesKey("setup_completed")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val IMPROVE_SIRI_OPT_IN = booleanPreferencesKey("improve_siri_opt_in")
        val LOCAL_MODEL = stringPreferencesKey("local_model_option")
        val LOCAL_GPU = booleanPreferencesKey("local_gpu_enabled")
        val SPEAK_RESPONSES = booleanPreferencesKey("speak_responses")
        val AUTO_LISTEN = booleanPreferencesKey("auto_listen_on_launch")
        val GLASS_TINT_LEVEL = floatPreferencesKey("glass_tint_level")
        val USE_QWEN3_TTS = booleanPreferencesKey("use_qwen3_tts")
        val QWEN3_VOICE = stringPreferencesKey("qwen3_voice")
        val CONTINUOUS_VOICE = booleanPreferencesKey("continuous_voice_conversation")
        val QWEN3_RATE = floatPreferencesKey("qwen3_speech_rate")
        val QWEN3_PITCH = floatPreferencesKey("qwen3_pitch")
        val CONNECTORS_JSON = stringPreferencesKey("connectors_json")
        val NOTES_JSON = stringPreferencesKey("siri_notes_json")
        val HISTORY_JSON = stringPreferencesKey("siri_history_json")
    }

    val settingsFlow: Flow<SiriSettings> = context.siriDataStore.data.map { prefs ->
        val localModel = runCatching {
            LocalModelOption.valueOf(prefs[Keys.LOCAL_MODEL] ?: LocalModelOption.QWEN3_0_6B_FAST.name)
        }.getOrDefault(LocalModelOption.QWEN3_0_6B_FAST)

        val qwen3Voice = runCatching {
            Qwen3Voice.valueOf(prefs[Keys.QWEN3_VOICE] ?: Qwen3Voice.SERENA.name)
        }.getOrDefault(Qwen3Voice.SERENA)

        SiriSettings(
            userName = prefs[Keys.USER_NAME] ?: "",
            setupCompleted = prefs[Keys.SETUP_COMPLETED] ?: false,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            improveSiriOptIn = prefs[Keys.IMPROVE_SIRI_OPT_IN] ?: false,
            selectedLocalModel = localModel,
            useGpuForLocalAi = prefs[Keys.LOCAL_GPU] ?: false,
            speakResponses = prefs[Keys.SPEAK_RESPONSES] ?: true,
            autoListenOnLaunch = prefs[Keys.AUTO_LISTEN] ?: true,
            glassTintLevel = (prefs[Keys.GLASS_TINT_LEVEL] ?: 0.65f).coerceIn(0f, 1f),
            useQwen3Tts = prefs[Keys.USE_QWEN3_TTS] ?: true,
            selectedQwen3Voice = qwen3Voice,
            continuousVoiceConversation = prefs[Keys.CONTINUOUS_VOICE] ?: true,
            qwen3SpeechRate = prefs[Keys.QWEN3_RATE] ?: 1.05f,
            qwen3Pitch = prefs[Keys.QWEN3_PITCH] ?: 1.0f,
            connectors = parseConnectors(prefs[Keys.CONNECTORS_JSON])
        )
    }

    val notesFlow: Flow<List<SiriNote>> = context.siriDataStore.data.map { prefs ->
        parseNotes(prefs[Keys.NOTES_JSON] ?: "[]")
    }

    val historyFlow: Flow<List<ConversationHistoryItem>> = context.siriDataStore.data.map { prefs ->
        parseHistory(prefs[Keys.HISTORY_JSON] ?: "[]")
    }

    suspend fun saveSettings(settings: SiriSettings) {
        context.siriDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = settings.userName.trim()
            prefs[Keys.SETUP_COMPLETED] = settings.setupCompleted
            prefs[Keys.TERMS_ACCEPTED] = settings.termsAccepted
            prefs[Keys.IMPROVE_SIRI_OPT_IN] = settings.improveSiriOptIn
            prefs[Keys.LOCAL_MODEL] = settings.selectedLocalModel.name
            prefs[Keys.LOCAL_GPU] = settings.useGpuForLocalAi
            prefs[Keys.SPEAK_RESPONSES] = settings.speakResponses
            prefs[Keys.AUTO_LISTEN] = settings.autoListenOnLaunch
            prefs[Keys.GLASS_TINT_LEVEL] = settings.glassTintLevel.coerceIn(0f, 1f)
            prefs[Keys.USE_QWEN3_TTS] = settings.useQwen3Tts
            prefs[Keys.QWEN3_VOICE] = settings.selectedQwen3Voice.name
            prefs[Keys.CONTINUOUS_VOICE] = settings.continuousVoiceConversation
            prefs[Keys.QWEN3_RATE] = settings.qwen3SpeechRate
            prefs[Keys.QWEN3_PITCH] = settings.qwen3Pitch
            prefs[Keys.CONNECTORS_JSON] = serializeConnectors(settings.connectors)
        }
    }

    suspend fun updateConnector(config: ConnectorConfig) {
        context.siriDataStore.edit { prefs ->
            val map = parseConnectors(prefs[Keys.CONNECTORS_JSON]).toMutableMap()
            map[config.type] = config
            prefs[Keys.CONNECTORS_JSON] = serializeConnectors(map)
        }
    }

    suspend fun recordHistoryEntry(id: String, title: String, preview: String) {
        val now = System.currentTimeMillis()
        val item = ConversationHistoryItem(
            id = id,
            title = title.take(64),
            preview = preview.take(140),
            dateLabel = "Today",
            updatedAtMs = now
        )
        context.siriDataStore.edit { prefs ->
            val current = parseHistory(prefs[Keys.HISTORY_JSON] ?: "[]")
                .filterNot { it.id == id }
                .toMutableList()
            current.add(0, item)
            prefs[Keys.HISTORY_JSON] = serializeHistory(current.take(24))
        }
    }

    suspend fun addNote(text: String): SiriNote {
        val note = SiriNote(
            id = java.util.UUID.randomUUID().toString(),
            text = text.trim(),
            createdAtMs = System.currentTimeMillis()
        )
        context.siriDataStore.edit { prefs ->
            val current = parseNotes(prefs[Keys.NOTES_JSON] ?: "[]").toMutableList()
            current.add(0, note)
            prefs[Keys.NOTES_JSON] = serializeNotes(current.take(30))
        }
        return note
    }

    suspend fun deleteNote(id: String) {
        context.siriDataStore.edit { prefs ->
            val current = parseNotes(prefs[Keys.NOTES_JSON] ?: "[]").filterNot { it.id == id }
            prefs[Keys.NOTES_JSON] = serializeNotes(current)
        }
    }

    private fun parseConnectors(raw: String?): Map<ConnectorType, ConnectorConfig> {
        val defaults = ConnectorType.entries.associateWith { ConnectorConfig(it) }.toMutableMap()
        if (raw.isNullOrBlank()) return defaults
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val type = runCatching { ConnectorType.valueOf(obj.getString("type")) }.getOrNull() ?: continue
                defaults[type] = ConnectorConfig(
                    type = type,
                    enabled = obj.optBoolean("enabled", defaults[type]?.enabled ?: false),
                    accountLabel = obj.optString("accountLabel", ""),
                    oauthToken = obj.optString("oauthToken", ""),
                    vehicleOrTenantId = obj.optString("vehicleOrTenantId", "")
                )
            }
        }
        return defaults
    }

    private fun serializeConnectors(map: Map<ConnectorType, ConnectorConfig>): String {
        val array = JSONArray()
        map.values.forEach { cfg ->
            array.put(
                JSONObject().apply {
                    put("type", cfg.type.name)
                    put("enabled", cfg.enabled)
                    put("accountLabel", cfg.accountLabel)
                    put("oauthToken", cfg.oauthToken)
                    put("vehicleOrTenantId", cfg.vehicleOrTenantId)
                }
            )
        }
        return array.toString()
    }

    private fun parseNotes(raw: String): List<SiriNote> {
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        SiriNote(
                            id = obj.getString("id"),
                            text = obj.getString("text"),
                            createdAtMs = obj.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeNotes(notes: List<SiriNote>): String {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("text", note.text)
                    put("createdAtMs", note.createdAtMs)
                }
            )
        }
        return array.toString()
    }

    private fun parseHistory(raw: String): List<ConversationHistoryItem> {
        return runCatching {
            val array = JSONArray(raw)
            val df = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
            val todayStr = df.format(Date())
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val ts = obj.optLong("updatedAtMs", System.currentTimeMillis())
                    val dayStr = df.format(Date(ts))
                    add(
                        ConversationHistoryItem(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            preview = obj.optString("preview", ""),
                            dateLabel = if (dayStr == todayStr) "Today" else dayStr,
                            updatedAtMs = ts
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeHistory(items: List<ConversationHistoryItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("preview", item.preview)
                    put("updatedAtMs", item.updatedAtMs)
                }
            )
        }
        return array.toString()
    }
}
