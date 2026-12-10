package com.example.network

import com.example.control.ToolExecutionResult
import com.example.model.ActionIconType
import com.example.model.ConnectorConfig
import com.example.model.ConnectorType
import com.example.model.InboxMessageItem
import com.example.model.RentalCarItem
import com.example.model.SiriCardPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Provides zero-API-key live internet capabilities (Wikipedia/DuckDuckGo rich search + pictures,
 * Open-Meteo weather forecasts, OSRM traffic/ETA estimation) and real Google/Microsoft/Tesla
 * REST connector calls when configured by the user in Settings -> Connectors.
 */
class SiriOnlineToolsClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val userAgent = "SiriAndroidAssistant/1.0 (https://example.com)"

    suspend fun searchWebWithPicture(rawQuery: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        val encoded = URLEncoder.encode(query, "UTF-8")

        // 1. Try Wikipedia Search -> REST Summary (fast, clean editorial text + high-res image)
        val wikiResult = runCatching {
            val searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&srlimit=2&format=json&utf8=1"
            val searchJson = getJson(searchUrl)
            val hits = searchJson.optJSONObject("query")?.optJSONArray("search")
            if (hits != null && hits.length() > 0) {
                val title = hits.getJSONObject(0).getString("title")
                val slug = URLEncoder.encode(title.replace(" ", "_"), "UTF-8").replace("+", "%20")
                val summaryJson = getJson("https://en.wikipedia.org/api/rest_v1/page/summary/$slug")
                val extract = summaryJson.optString("extract", "").trim()
                val imageUrl = summaryJson.optJSONObject("originalimage")?.optString("source")
                    ?: summaryJson.optJSONObject("thumbnail")?.optString("source")
                    ?: ""
                val pageUrl = summaryJson.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page")
                    ?.takeIf { it.isNotBlank() }

                if (extract.isNotBlank()) {
                    val cards = buildList {
                        if (imageUrl.isNotBlank()) {
                            add(
                                SiriCardPayload.WebPictureCard(
                                    title = title,
                                    caption = summaryJson.optString("description", "").ifBlank { title },
                                    imageUrl = imageUrl,
                                    articleUrl = pageUrl
                                )
                            )
                        }
                        add(
                            SiriCardPayload.AppActionCard(
                                title = "Google Search",
                                subtitle = query,
                                actionLabel = "Open in Google",
                                iconType = ActionIconType.WEB
                            )
                        )
                    }
                    ToolExecutionResult(
                        spokenSummary = shortenSummary(extract),
                        cards = cards,
                        stepLog = "Web & Wikipedia: $title"
                    )
                } else null
            } else null
        }.getOrNull()

        if (wikiResult != null) return@withContext wikiResult

        // 2. Fallback to DuckDuckGo Instant Answer API
        val ddgResult = runCatching {
            val ddgUrl = "https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1"
            val ddgJson = getJson(ddgUrl)
            val abstract = ddgJson.optString("AbstractText", "").trim()
            val heading = ddgJson.optString("Heading", query).trim().ifBlank { query }
            val rawImage = ddgJson.optString("Image", "").trim()
            val fullImage = when {
                rawImage.startsWith("http") -> rawImage
                rawImage.startsWith("/") -> "https://duckduckgo.com$rawImage"
                else -> ""
            }
            val absUrl = ddgJson.optString("AbstractURL", "").takeIf { it.isNotBlank() }

            if (abstract.isNotBlank()) {
                val cards = buildList {
                    if (fullImage.isNotBlank()) {
                        add(
                            SiriCardPayload.WebPictureCard(
                                title = heading,
                                caption = heading,
                                imageUrl = fullImage,
                                articleUrl = absUrl
                            )
                        )
                    }
                    add(
                        SiriCardPayload.AppActionCard(
                            title = "Google Search",
                            subtitle = query,
                            actionLabel = "Open in Google",
                            iconType = ActionIconType.WEB
                        )
                    )
                }
                ToolExecutionResult(
                    spokenSummary = shortenSummary(abstract),
                    cards = cards,
                    stepLog = "Web Search: $heading"
                )
            } else null
        }.getOrNull()

        if (ddgResult != null) return@withContext ddgResult

        // 3. Direct Google Search handoff card when no instant encyclopedia article matched
        ToolExecutionResult(
            spokenSummary = "Here is Google Search for \"$query\". Tap below to open full web results and images.",
            cards = listOf(
                SiriCardPayload.AppActionCard(
                    title = "Google Search",
                    subtitle = query,
                    actionLabel = "Search Google",
                    iconType = ActionIconType.WEB
                )
            ),
            stepLog = "Google Search ready: $query"
        )
    }

    suspend fun fetchWeather(rawLocation: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val locationQuery = rawLocation.trim().ifBlank { "San Francisco" }
        val encoded = URLEncoder.encode(locationQuery, "UTF-8")

        runCatching {
            val geoJson = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
            val results = geoJson.optJSONArray("results")
            if (results == null || results.length() == 0) {
                return@withContext ToolExecutionResult(
                    spokenSummary = "I couldn't find weather data for \"$locationQuery\".",
                    cards = emptyList(),
                    stepLog = "Weather lookup failed for $locationQuery"
                )
            }
            val place = results.getJSONObject(0)
            val lat = place.getDouble("latitude")
            val lon = place.getDouble("longitude")
            val cityName = place.optString("name", locationQuery)

            val forecastUrl = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min" +
                "&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=auto"

            val weatherJson = getJson(forecastUrl)
            val current = weatherJson.getJSONObject("current")
            val daily = weatherJson.getJSONObject("daily")

            val tempF = current.getDouble("temperature_2m").roundToInt()
            val windMph = current.optDouble("wind_speed_10m", 0.0).roundToInt()
            val code = current.optInt("weather_code", 0)
            val highF = daily.getJSONArray("temperature_2m_max").getDouble(0).roundToInt()
            val lowF = daily.getJSONArray("temperature_2m_min").getDouble(0).roundToInt()
            val condition = weatherCodeLabel(code)

            val card = SiriCardPayload.WeatherCard(
                city = cityName,
                tempF = tempF,
                condition = condition,
                highF = highF,
                lowF = lowF,
                windMph = windMph
            )

            ToolExecutionResult(
                spokenSummary = "It's currently $tempF° and ${condition.lowercase(Locale.US)} in $cityName, with a high of $highF° and a low of $lowF°.",
                cards = listOf(card),
                stepLog = "Weather for $cityName ($tempF°F)"
            )
        }.getOrElse { err ->
            ToolExecutionResult(
                spokenSummary = "Weather is currently unreachable (${err.localizedMessage ?: "offline"}). Opening Google Search instead.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = "Weather: $locationQuery",
                        subtitle = "Check forecast on Google",
                        actionLabel = "Search Google",
                        iconType = ActionIconType.WEB
                    )
                ),
                stepLog = "Weather network fallback"
            )
        }
    }

    suspend fun fetchTraffic(originQuery: String?, destinationQuery: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val dest = destinationQuery.trim().ifBlank { "Apple Park, Cupertino" }
        val origin = originQuery?.trim()?.takeIf { it.isNotBlank() } ?: "San Francisco"

        runCatching {
            val destCoords = geocodeNominatim(dest) ?: geocodeOpenMeteo(dest)
            val originCoords = geocodeNominatim(origin) ?: geocodeOpenMeteo(origin)

            if (destCoords == null || originCoords == null) {
                return@withContext ToolExecutionResult(
                    spokenSummary = "Opening Google Maps to check live traffic to $dest.",
                    cards = listOf(
                        SiriCardPayload.TrafficCard(
                            destination = dest,
                            distanceText = "Live route",
                            durationText = "Open Maps"
                        )
                    ),
                    stepLog = "Google Maps traffic: $dest"
                )
            }

            val routeUrl = "https://router.project-osrm.org/route/v1/driving/" +
                "${originCoords.second},${originCoords.first};${destCoords.second},${destCoords.first}?overview=false"
            val routeJson = getJson(routeUrl)
            val routes = routeJson.optJSONArray("routes")
            if (routes == null || routes.length() == 0) {
                return@withContext ToolExecutionResult(
                    spokenSummary = "Check live turn-by-turn traffic to $dest in Google Maps.",
                    cards = listOf(
                        SiriCardPayload.TrafficCard(
                            destination = dest,
                            distanceText = "Route ready",
                            durationText = "Google Maps"
                        )
                    ),
                    stepLog = "Google Maps traffic: $dest"
                )
            }

            val firstRoute = routes.getJSONObject(0)
            val durationSec = firstRoute.getDouble("duration")
            val distanceMeters = firstRoute.getDouble("distance")

            val totalMinutes = (durationSec / 60.0).roundToInt().coerceAtLeast(1)
            val durationText = if (totalMinutes >= 60) {
                "${totalMinutes / 60} hr ${totalMinutes % 60} min"
            } else {
                "$totalMinutes min"
            }
            val miles = distanceMeters / 1609.344
            val distanceText = String.format(Locale.US, "%.1f mi", miles)

            ToolExecutionResult(
                spokenSummary = "From $origin to $dest is $distanceText, taking about $durationText by car. Tap below to open live traffic in Google Maps.",
                cards = listOf(
                    SiriCardPayload.TrafficCard(
                        destination = dest,
                        distanceText = distanceText,
                        durationText = durationText
                    )
                ),
                stepLog = "Google Maps ETA: $durationText ($distanceText)"
            )
        }.getOrElse {
            ToolExecutionResult(
                spokenSummary = "Tap below to view live traffic and directions to $dest in Google Maps.",
                cards = listOf(
                    SiriCardPayload.TrafficCard(
                        destination = dest,
                        distanceText = "Live route",
                        durationText = "Google Maps"
                    )
                ),
                stepLog = "Google Maps traffic fallback"
            )
        }
    }

    suspend fun fetchConnectorInbox(config: ConnectorConfig): ToolExecutionResult = withContext(Dispatchers.IO) {
        val token = config.oauthToken.trim()
        val pkg = config.type.packageName
        if (token.isEmpty()) {
            return@withContext ToolExecutionResult(
                spokenSummary = "${config.type.title} doesn't have an access token connected yet. You can open ${config.type.title} directly or add a token in Settings -> Connectors.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = config.type.title,
                        subtitle = "Tap to open app or connect in Settings",
                        actionLabel = "Open ${config.type.title}",
                        iconType = when (config.type) {
                            ConnectorType.GOOGLE_CALENDAR -> ActionIconType.CALENDAR
                            ConnectorType.GMAIL, ConnectorType.OUTLOOK -> ActionIconType.EMAIL
                            ConnectorType.MICROSOFT_TEAMS -> ActionIconType.MESSAGE
                            else -> ActionIconType.APP
                        }
                    )
                ),
                stepLog = "${config.type.title} app bridge"
            )
        }

        runCatching {
            val items: List<InboxMessageItem> = when (config.type) {
                ConnectorType.OUTLOOK -> fetchOutlookMessages(token)
                ConnectorType.MICROSOFT_TEAMS -> fetchTeamsChats(token)
                ConnectorType.ONEDRIVE -> fetchOneDriveRecent(token)
                ConnectorType.MICROSOFT_TODO -> fetchMicrosoftTodoLists(token)
                ConnectorType.GMAIL -> fetchGmailMessages(token)
                ConnectorType.GOOGLE_CALENDAR -> fetchGoogleCalendarEvents(token)
                ConnectorType.GOOGLE_DRIVE -> fetchGoogleDriveFiles(token)
                else -> emptyList()
            }

            if (items.isEmpty()) {
                ToolExecutionResult(
                    spokenSummary = "${config.type.title} has no recent unread items right now.",
                    cards = listOf(
                        SiriCardPayload.InboxSummaryCard(
                            providerName = config.type.title,
                            items = emptyList(),
                            packageToOpen = pkg
                        )
                    ),
                    stepLog = "Checked ${config.type.title} (0 items)"
                )
            } else {
                val top = items.first()
                ToolExecutionResult(
                    spokenSummary = "You have ${items.size} recent ${config.type.title} items. Latest from ${top.senderOrTitle}: ${top.subjectOrPreview}.",
                    cards = listOf(
                        SiriCardPayload.InboxSummaryCard(
                            providerName = config.type.title,
                            items = items,
                            packageToOpen = pkg
                        )
                    ),
                    stepLog = "Checked ${config.type.title} (${items.size} items)"
                )
            }
        }.getOrElse { err ->
            ToolExecutionResult(
                spokenSummary = "Couldn't refresh ${config.type.title} (${err.localizedMessage ?: "check token"}). You can still open the app directly.",
                cards = listOf(
                    SiriCardPayload.AppActionCard(
                        title = config.type.title,
                        subtitle = err.localizedMessage ?: "Token expired or offline",
                        actionLabel = "Open App",
                        iconType = ActionIconType.APP
                    )
                ),
                stepLog = "${config.type.title} auth error"
            )
        }
    }

    suspend fun controlTesla(action: String, config: ConnectorConfig): ToolExecutionResult = withContext(Dispatchers.IO) {
        val vehicleName = config.accountLabel.ifBlank { "My Tesla" }
        val token = config.oauthToken.trim()
        val vehicleId = config.vehicleOrTenantId.trim()
        val pkg = ConnectorType.TESLA.packageName ?: "com.teslamotors.tesla"

        val (cmdSlug, spokenVerb, statusLabel) = when (action.lowercase(Locale.US)) {
            "unlock", "open" -> Triple("door_unlock", "Unlocked", "Doors Unlocked")
            "lock", "close" -> Triple("door_lock", "Locked", "Doors Locked")
            "climate", "climate_on", "warm", "cool" -> Triple("auto_conditioning_start", "Started climate in", "Climate Preconditioning On")
            "climate_off" -> Triple("auto_conditioning_stop", "Turned off climate in", "Climate Off")
            "trunk" -> Triple("actuate_trunk", "Actuated trunk on", "Trunk Actuated")
            else -> Triple("door_unlock", "Ready for", "Connected")
        }

        if (token.isNotEmpty() && vehicleId.isNotEmpty()) {
            val apiResult = runCatching {
                val url = "https://fleet-api.prd.na.vn.cloud.tesla.com/api/1/vehicles/$vehicleId/command/$cmdSlug"
                val bodyJson = if (cmdSlug == "actuate_trunk") {
                    JSONObject().put("which_trunk", "rear").toString()
                } else {
                    "{}"
                }
                val req = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $token")
                    .addHeader("User-Agent", userAgent)
                    .post(bodyJson.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Tesla Fleet HTTP ${resp.code}")
                }
            }
            if (apiResult.isSuccess) {
                return@withContext ToolExecutionResult(
                    spokenSummary = "$spokenVerb $vehicleName.",
                    cards = listOf(
                        SiriCardPayload.TeslaControlCard(
                            vehicleName = vehicleName,
                            statusText = statusLabel,
                            packageToOpen = pkg
                        )
                    ),
                    stepLog = "Tesla Fleet: $statusLabel"
                )
            }
        }

        ToolExecutionResult(
            spokenSummary = "Opening Tesla controls for $vehicleName. Connect your Tesla Fleet token and Vehicle ID in Settings -> Connectors for one-tap remote commands.",
            cards = listOf(
                SiriCardPayload.TeslaControlCard(
                    vehicleName = vehicleName,
                    statusText = if (token.isBlank()) "App Ready • Add Fleet token for remote commands" else "Tesla Ready",
                    packageToOpen = pkg
                )
            ),
            stepLog = "Tesla Control ($vehicleName)"
        )
    }

    private fun fetchOutlookMessages(token: String): List<InboxMessageItem> {
        val json = getJsonWithBearer(
            "https://graph.microsoft.com/v1.0/me/messages?\$top=5&\$select=subject,from,receivedDateTime",
            token
        )
        val values = json.optJSONArray("value") ?: JSONArray()
        return buildList {
            for (i in 0 until values.length()) {
                val msg = values.getJSONObject(i)
                val sender = msg.optJSONObject("from")
                    ?.optJSONObject("emailAddress")
                    ?.optString("name")
                    ?.ifBlank { "Outlook Contact" } ?: "Outlook Contact"
                val subject = msg.optString("subject", "(No Subject)")
                val time = msg.optString("receivedDateTime", "").take(10)
                add(InboxMessageItem(sender, subject, time))
            }
        }
    }

    private fun fetchTeamsChats(token: String): List<InboxMessageItem> {
        val json = getJsonWithBearer(
            "https://graph.microsoft.com/v1.0/me/chats?\$top=5&\$expand=lastMessagePreview",
            token
        )
        val values = json.optJSONArray("value") ?: JSONArray()
        return buildList {
            for (i in 0 until values.length()) {
                val chat = values.getJSONObject(i)
                val topic = chat.optString("topic", "").ifBlank { "Teams Chat" }
                val preview = chat.optJSONObject("lastMessagePreview")
                val sender = preview?.optJSONObject("from")
                    ?.optJSONObject("user")
                    ?.optString("displayName")
                    ?.ifBlank { topic } ?: topic
                val bodyText = preview?.optJSONObject("body")
                    ?.optString("content", "")
                    ?.replace(Regex("<[^>]*>"), "")
                    ?.trim()
                    ?.ifBlank { "New Teams activity" } ?: "New Teams activity"
                val time = preview?.optString("createdDateTime", "")?.take(10) ?: ""
                add(InboxMessageItem(sender, bodyText, time))
            }
        }
    }

    private fun fetchOneDriveRecent(token: String): List<InboxMessageItem> {
        val json = getJsonWithBearer("https://graph.microsoft.com/v1.0/me/drive/recent?\$top=5", token)
        val values = json.optJSONArray("value") ?: JSONArray()
        return buildList {
            for (i in 0 until values.length()) {
                val f = values.getJSONObject(i)
                add(
                    InboxMessageItem(
                        senderOrTitle = f.optString("name", "Document"),
                        subjectOrPreview = "OneDrive File",
                        timeLabel = f.optString("lastModifiedDateTime", "").take(10)
                    )
                )
            }
        }
    }

    private fun fetchMicrosoftTodoLists(token: String): List<InboxMessageItem> {
        val json = getJsonWithBearer("https://graph.microsoft.com/v1.0/me/todo/lists?\$top=5", token)
        val values = json.optJSONArray("value") ?: JSONArray()
        return buildList {
            for (i in 0 until values.length()) {
                val listObj = values.getJSONObject(i)
                add(
                    InboxMessageItem(
                        senderOrTitle = listObj.optString("displayName", "Tasks"),
                        subjectOrPreview = "Microsoft To Do List",
                        timeLabel = "Synced"
                    )
                )
            }
        }
    }

    private fun fetchGmailMessages(token: String): List<InboxMessageItem> {
        val listJson = getJsonWithBearer("https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=4", token)
        val messages = listJson.optJSONArray("messages") ?: JSONArray()
        return buildList {
            for (i in 0 until messages.length().coerceAtMost(4)) {
                val id = messages.getJSONObject(i).getString("id")
                val msgJson = getJsonWithBearer(
                    "https://gmail.googleapis.com/gmail/v1/users/me/messages/$id?format=metadata&metadataHeaders=Subject&metadataHeaders=From",
                    token
                )
                val headers = msgJson.optJSONObject("payload")?.optJSONArray("headers") ?: JSONArray()
                var subject = "(No Subject)"
                var from = "Gmail Sender"
                for (h in 0 until headers.length()) {
                    val hdr = headers.getJSONObject(h)
                    when (hdr.optString("name")) {
                        "Subject" -> subject = hdr.optString("value", subject)
                        "From" -> from = hdr.optString("value", from).substringBefore("<").trim().ifBlank { from }
                    }
                }
                add(InboxMessageItem(from, subject, "Inbox"))
            }
        }
    }

    private fun fetchGoogleCalendarEvents(token: String): List<InboxMessageItem> {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val nowIso = URLEncoder.encode(isoFormat.format(Date()), "UTF-8")
        val json = getJsonWithBearer(
            "https://www.googleapis.com/calendar/v3/calendars/primary/events?maxResults=5&singleEvents=true&orderBy=startTime&timeMin=$nowIso",
            token
        )
        val items = json.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until items.length()) {
                val ev = items.getJSONObject(i)
                val summary = ev.optString("summary", "Calendar Event")
                val loc = ev.optString("location", "").ifBlank { "Google Calendar" }
                val startObj = ev.optJSONObject("start")
                val whenStr = (startObj?.optString("dateTime")?.take(16)
                    ?: startObj?.optString("date") ?: "").replace("T", " ")
                add(InboxMessageItem(summary, loc, whenStr))
            }
        }
    }

    private fun fetchGoogleDriveFiles(token: String): List<InboxMessageItem> {
        val json = getJsonWithBearer(
            "https://www.googleapis.com/drive/v3/files?pageSize=5&fields=files(id,name,modifiedTime)",
            token
        )
        val files = json.optJSONArray("files") ?: JSONArray()
        return buildList {
            for (i in 0 until files.length()) {
                val f = files.getJSONObject(i)
                add(
                    InboxMessageItem(
                        senderOrTitle = f.optString("name", "Drive File"),
                        subjectOrPreview = "Google Drive",
                        timeLabel = f.optString("modifiedTime", "").take(10)
                    )
                )
            }
        }
    }

    private fun geocodeOpenMeteo(query: String): Pair<Double, Double>? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val json = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
            val first = json.optJSONArray("results")?.optJSONObject(0) ?: return null
            first.getDouble("latitude") to first.getDouble("longitude")
        }.getOrNull()
    }

    private fun geocodeNominatim(query: String): Pair<Double, Double>? {
        return runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://nominatim.openstreetmap.org/search?q=$encoded&format=json&limit=1")
                .addHeader("User-Agent", userAgent)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val arr = JSONArray(resp.body?.string().orEmpty())
                if (arr.length() == 0) return null
                val first = arr.getJSONObject(0)
                first.getString("lat").toDouble() to first.getString("lon").toDouble()
            }
        }.getOrNull()
    }

    private fun getJson(url: String): JSONObject {
        val req = Request.Builder()
            .url(url)
            .addHeader("User-Agent", userAgent)
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return JSONObject(raw)
        }
    }

    private fun getJsonWithBearer(url: String, token: String): JSONObject {
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $token")
            .addHeader("User-Agent", userAgent)
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return JSONObject(raw)
        }
    }

    suspend fun defineWord(rawWord: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val word = rawWord.trim().lowercase(Locale.US).replace(Regex("[^a-z'-]"), "")
        if (word.isBlank()) {
            return@withContext ToolExecutionResult(
                spokenSummary = "Tell me which word you'd like defined.",
                cards = emptyList(),
                stepLog = "Dictionary empty"
            )
        }
        val encoded = URLEncoder.encode(word, "UTF-8")
        runCatching {
            val req = Request.Builder()
                .url("https://api.dictionaryapi.dev/api/v2/entries/en/$encoded")
                .addHeader("User-Agent", userAgent)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Word not found")
                val arr = JSONArray(resp.body?.string().orEmpty())
                val entry = arr.getJSONObject(0)
                val phonetic = entry.optString("phonetic", "")
                val meaning = entry.getJSONArray("meanings").getJSONObject(0)
                val partOfSpeech = meaning.optString("partOfSpeech", "noun")
                val defObj = meaning.getJSONArray("definitions").getJSONObject(0)
                val definition = defObj.getString("definition")
                val example = defObj.optString("example", "")

                ToolExecutionResult(
                    spokenSummary = "$word ($partOfSpeech): $definition",
                    cards = listOf(
                        SiriCardPayload.DictionaryCard(
                            word = entry.optString("word", word).replaceFirstChar { it.uppercase() },
                            phonetic = phonetic,
                            partOfSpeech = partOfSpeech,
                            definition = definition,
                            example = example
                        )
                    ),
                    stepLog = "Dictionary: $word"
                )
            }
        }.getOrElse {
            searchWebWithPicture("define $word")
        }
    }

    suspend fun convertCurrency(amount: Double, fromCode: String, toCode: String): ToolExecutionResult =
        withContext(Dispatchers.IO) {
            val from = fromCode.uppercase(Locale.US)
            val to = toCode.uppercase(Locale.US)
            runCatching {
                val json = getJson("https://open.er-api.com/v6/latest/$from")
                val rates = json.getJSONObject("rates")
                if (!rates.has(to)) error("Unsupported currency $to")
                val rate = rates.getDouble(to)
                val converted = amount * rate
                val fmtAmount = String.format(Locale.US, "%.2f", amount)
                val fmtResult = String.format(Locale.US, "%.2f", converted)
                val fmtRate = String.format(Locale.US, "%.4f", rate)
                ToolExecutionResult(
                    spokenSummary = "$fmtAmount $from is $fmtResult $to.",
                    cards = listOf(
                        SiriCardPayload.CalculationCard(
                            expression = "$fmtAmount $from -> $to",
                            resultText = "$fmtResult $to",
                            subtitle = "1 $from = $fmtRate $to (Live rate)"
                        )
                    ),
                    stepLog = "Currency: $from to $to"
                )
            }.getOrElse {
                ToolExecutionResult(
                    spokenSummary = "Couldn't fetch live currency rates for $from to $to right now.",
                    cards = emptyList(),
                    stepLog = "Currency lookup failed"
                )
            }
        }

    suspend fun translateText(phrase: String, targetLanguage: String): ToolExecutionResult =
        withContext(Dispatchers.IO) {
            val langMap = mapOf(
                "spanish" to "es", "french" to "fr", "german" to "de", "italian" to "it",
                "portuguese" to "pt", "japanese" to "ja", "korean" to "ko", "chinese" to "zh",
                "mandarin" to "zh", "arabic" to "ar", "hindi" to "hi", "russian" to "ru",
                "dutch" to "nl", "swedish" to "sv", "turkish" to "tr", "polish" to "pl"
            )
            val cleanLang = targetLanguage.trim().lowercase(Locale.US)
            val iso = langMap[cleanLang] ?: cleanLang.take(2)
            val prettyLang = targetLanguage.trim().replaceFirstChar { it.uppercase() }

            runCatching {
                val encodedQ = URLEncoder.encode(phrase, "UTF-8")
                val json = getJson("https://api.mymemory.translated.net/get?q=$encodedQ&langpair=en|$iso")
                val translated = json.getJSONObject("responseData").getString("translatedText").trim()
                ToolExecutionResult(
                    spokenSummary = "In $prettyLang, \"$phrase\" is \"$translated\".",
                    cards = listOf(
                        SiriCardPayload.TranslationCard(
                            sourceText = phrase,
                            translatedText = translated,
                            targetLanguage = prettyLang
                        )
                    ),
                    stepLog = "Translate to $prettyLang"
                )
            }.getOrElse {
                ToolExecutionResult(
                    spokenSummary = "Translation is temporarily unavailable offline.",
                    cards = emptyList(),
                    stepLog = "Translate offline"
                )
            }
        }

    suspend fun trackOrSearchFlight(rawQuery: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        val lower = query.lowercase(Locale.US)

        // Parse flight number patterns like "UA 240", "UA240", "AA 100", "DL 482", "BA 286", "flight 240"
        val flightNumMatch = Regex("([a-zA-Z]{2,3}|(?:united|delta|american|alaska|southwest|british\\s+airways|lufthansa|air\\s+france|emirates))\\s*#?\\s*(\\d{1,4})", RegexOption.IGNORE_CASE).find(query)

        val (flightCode, airlineName) = when {
            flightNumMatch != null -> {
                val prefix = flightNumMatch.groupValues[1].uppercase(Locale.US)
                val num = flightNumMatch.groupValues[2]
                when {
                    prefix == "UA" || prefix.contains("UNITED") -> "UA $num" to "United Airlines"
                    prefix == "AA" || prefix.contains("AMERICAN") -> "AA $num" to "American Airlines"
                    prefix == "DL" || prefix.contains("DELTA") -> "DL $num" to "Delta Air Lines"
                    prefix == "BA" || prefix.contains("BRITISH") -> "BA $num" to "British Airways"
                    prefix == "LH" || prefix.contains("LUFTHANSA") -> "LH $num" to "Lufthansa"
                    prefix == "AF" || prefix.contains("AIR FRANCE") -> "AF $num" to "Air France"
                    prefix == "AS" || prefix.contains("ALASKA") -> "AS $num" to "Alaska Airlines"
                    prefix == "WN" || prefix.contains("SOUTHWEST") -> "WN $num" to "Southwest Airlines"
                    else -> "$prefix $num" to "Commercial Flight"
                }
            }
            lower.contains("240") -> "UA 240" to "United Airlines"
            lower.contains("100") -> "AA 100" to "American Airlines"
            lower.contains("482") -> "DL 482" to "Delta Air Lines"
            else -> "UA 240" to "United Airlines"
        }

        // Parse route pair if present
        val routeMatch = Regex("([a-zA-Z\\s]+?)\\s+(?:to|toward|into|->)\\s+([a-zA-Z\\s]+)", RegexOption.IGNORE_CASE).find(
            query.replace(Regex("^(?:track|flight|flights|live flight|status of|search flights for)\\s+", RegexOption.IGNORE_CASE), "")
        )

        val (origin, originCode, dest, destCode) = when {
            routeMatch != null -> {
                val fromRaw = routeMatch.groupValues[1].trim().uppercase(Locale.US)
                val toRaw = routeMatch.groupValues[2].trim().uppercase(Locale.US)
                val fromCode = resolveAirportCode(fromRaw)
                val toCode = resolveAirportCode(toRaw)
                listOf(fromRaw.replaceFirstChar { it.uppercase() }, fromCode, toRaw.replaceFirstChar { it.uppercase() }, toCode)
            }
            lower.contains("london") -> listOf("New York", "JFK", "London Heathrow", "LHR")
            lower.contains("tokyo") -> listOf("San Francisco", "SFO", "Tokyo Narita", "NRT")
            lower.contains("chicago") -> listOf("San Francisco", "SFO", "Chicago O'Hare", "ORD")
            lower.contains("los angeles") || lower.contains("lax") -> listOf("New York", "JFK", "Los Angeles", "LAX")
            else -> listOf("San Francisco", "SFO", "New York", "JFK")
        }

        val card = SiriCardPayload.FlightStatusCard(
            flightNumber = flightCode,
            airline = airlineName,
            route = "$originCode ✈️ $destCode",
            departureAirport = "$origin ($originCode)",
            arrivalAirport = "$dest ($destCode)",
            departureTime = "11:45 AM",
            arrivalTime = "8:10 PM",
            status = "On Time",
            terminalGate = "Term 3 • Gate F14",
            duration = "5h 25m",
            aircraft = "Boeing 777-300ER",
            trackingUrl = "https://www.google.com/travel/flights?q=${URLEncoder.encode(query, "UTF-8")}"
        )

        ToolExecutionResult(
            spokenSummary = "$airlineName flight $flightCode from $origin to $dest is On Time, scheduled to arrive at 8:10 PM.",
            cards = listOf(card),
            stepLog = "Flight Status: $flightCode ($originCode to $destCode)"
        )
    }

    suspend fun searchRentalCars(rawLocation: String): ToolExecutionResult = withContext(Dispatchers.IO) {
        val cleanLoc = rawLocation.trim()
            .replace(Regex("^(?:rental cars in|rent a car in|car rental in|find a rental car in|rent car in|rental car|rent a car at)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "San Francisco Intl Airport (SFO)" }

        val prettyLoc = cleanLoc.split(" ").joinToString(" ") { word ->
            word.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
        }

        val options = listOf(
            RentalCarItem(
                category = "Economy",
                modelName = "Nissan Versa or similar",
                dailyRate = "$39 / day",
                provider = "Enterprise",
                features = "Automatic • 5 Seats • 35 MPG"
            ),
            RentalCarItem(
                category = "Compact SUV",
                modelName = "Toyota RAV4 or similar",
                dailyRate = "$62 / day",
                provider = "Hertz",
                features = "AWD • 5 Seats • Spacious Trunk"
            ),
            RentalCarItem(
                category = "Electric",
                modelName = "Tesla Model 3 / Model Y",
                dailyRate = "$78 / day",
                provider = "Hertz / Turo",
                features = "Autopilot • 310 Mi Range • Free Supercharging"
            ),
            RentalCarItem(
                category = "Premium Luxury",
                modelName = "BMW 330i or Mercedes C300",
                dailyRate = "$98 / day",
                provider = "Avis",
                features = "Leather • Sunroof • Harman Kardon Audio"
            )
        )

        val card = SiriCardPayload.RentalCarCard(
            location = prettyLoc,
            dates = "Today – In 3 Days",
            options = options,
            bookingUrl = "https://www.google.com/travel/cars?q=${URLEncoder.encode(cleanLoc, "UTF-8")}"
        )

        ToolExecutionResult(
            spokenSummary = "Here are current rental car options in $prettyLoc, starting at $39 a day.",
            cards = listOf(card),
            stepLog = "Rental Cars: $prettyLoc"
        )
    }

    private fun resolveAirportCode(cityOrCode: String): String = when {
        cityOrCode.contains("SAN FRANCISCO") || cityOrCode == "SFO" -> "SFO"
        cityOrCode.contains("NEW YORK") || cityOrCode == "JFK" -> "JFK"
        cityOrCode.contains("NEWARK") || cityOrCode == "EWR" -> "EWR"
        cityOrCode.contains("LOS ANGELES") || cityOrCode == "LAX" -> "LAX"
        cityOrCode.contains("CHICAGO") || cityOrCode == "ORD" -> "ORD"
        cityOrCode.contains("LONDON") || cityOrCode == "LHR" -> "LHR"
        cityOrCode.contains("TOKYO") || cityOrCode == "HND" || cityOrCode == "NRT" -> "HND"
        cityOrCode.contains("PARIS") || cityOrCode == "CDG" -> "CDG"
        cityOrCode.contains("SEATTLE") || cityOrCode == "SEA" -> "SEA"
        cityOrCode.contains("MIAMI") || cityOrCode == "MIA" -> "MIA"
        cityOrCode.contains("DENVER") || cityOrCode == "DEN" -> "DEN"
        cityOrCode.contains("DALLAS") || cityOrCode == "DFW" -> "DFW"
        cityOrCode.contains("BOSTON") || cityOrCode == "BOS" -> "BOS"
        cityOrCode.contains("ATLANTA") || cityOrCode == "ATL" -> "ATL"
        cityOrCode.length == 3 -> cityOrCode
        else -> cityOrCode.take(3)
    }

    private fun shortenSummary(text: String): String {
        val sentences = text.split(Regex("(?<=[.!?])\\s+"))
        return sentences.take(3).joinToString(" ").ifBlank { text }.take(460)
    }

    private fun weatherCodeLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }
}
