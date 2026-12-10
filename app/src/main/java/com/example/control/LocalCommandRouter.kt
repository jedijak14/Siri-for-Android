package com.example.control

import com.example.model.ConnectorType
import com.example.model.SiriCardPayload
import com.example.model.SiriSettings
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Deterministic zero-latency router handling phone controls, live notifications, direct SMS/calls,
 * Google Search + Pictures, Google Maps + Traffic, Weather, Dictionary, Currency, Math/Tips/Units,
 * Translation, Shazam, WhatsApp, Memory recall, Google/Microsoft connectors, and Tesla commands,
 * plus structured `[ACTION:tool|arg]` parsing from Qwen3 0.6B.
 */
class LocalCommandRouter(private val engine: PhoneControlEngine) {

    suspend fun tryHandleLocally(
        rawInput: String,
        settings: SiriSettings = SiriSettings()
    ): ToolExecutionResult? {
        val text = rawInput.trim()
        val lower = text.lowercase(Locale.US)

        // Routines
        if (lower.contains("goodnight") || lower.contains("good night") || lower.contains("bedtime")) {
            return engine.runNamedRoutine("Goodnight Mode")
        }
        if (lower.contains("morning briefing") || lower == "good morning") {
            return engine.runNamedRoutine("Morning Briefing")
        }
        if (lower.contains("focus mode")) {
            return engine.runNamedRoutine("Focus Mode")
        }

        // Live Notifications
        if (lower.contains("read my notifications") || lower.contains("check notifications") ||
            lower.contains("check my notifications") || lower.contains("what notifications") ||
            lower == "notifications" || lower.contains("any notifications")
        ) {
            return engine.readActiveNotifications()
        }

        // Direct SMS Reading
        if (lower.contains("read my texts") || lower.contains("read my sms") ||
            lower.contains("check my texts") || lower.contains("check my sms") ||
            lower.contains("unread texts") || lower.contains("read my messages") ||
            lower.contains("check my messages") || lower.contains("unread messages")
        ) {
            return engine.readRecentSms()
        }
        if (lower == "messages" || lower == "open messages") {
            return engine.openMessagesApp()
        }

        // Direct Call Log / Missed Calls
        if (lower.contains("missed calls") || lower.contains("recent calls") ||
            lower.contains("call log") || lower.contains("who called me") ||
            lower.contains("call history")
        ) {
            return engine.readRecentCalls()
        }

        // Search Inboxes & Messages
        if (lower.startsWith("search messages for ") || lower.startsWith("search my messages for ") ||
            lower.startsWith("search texts for ") || lower.startsWith("search my texts for ") ||
            lower.startsWith("find messages about ") || lower.startsWith("find messages for ") ||
            lower.startsWith("find texts about ") || lower.startsWith("find texts for ") ||
            lower.startsWith("search inboxes for ") || lower.startsWith("search my inboxes for ") ||
            lower.startsWith("search email for ") || lower.startsWith("find emails about ") ||
            (lower.startsWith("search messages ") && !lower.contains("web"))
        ) {
            val q = text.replace(
                Regex("^(?:search messages for|search my messages for|search texts for|search my texts for|find messages about|find messages for|find texts about|find texts for|search inboxes for|search my inboxes for|search email for|find emails about|search messages)\\s+", RegexOption.IGNORE_CASE),
                ""
            ).trim().trimEnd('?')
            if (q.isNotEmpty()) {
                return engine.searchMessagesAndInboxes(q, settings)
            }
        }

        // Flights & Live Flight Tracking ("track flight UA 240", "flights from SFO to JFK", "flight AA 100", "live flight")
        if (lower.startsWith("track flight ") || (lower.startsWith("track ") && lower.contains("flight")) ||
            lower.startsWith("flight status") || lower.startsWith("flights from ") ||
            lower.startsWith("flight from ") || lower.startsWith("search flights") ||
            lower.startsWith("find flights") || lower.startsWith("live flight") ||
            (lower.startsWith("flight ") && lower.any { it.isDigit() })
        ) {
            val q = text.replace(
                Regex("^(?:track flight|track|flight status for|flight status of|flight status|search flights for|search flights|find flights for|find flights|live flight for|live flight|flight)\\s*", RegexOption.IGNORE_CASE),
                ""
            ).trim().ifBlank { text }
            return engine.searchFlights(q)
        }

        // Rental Cars ("rental cars in San Francisco", "rent a car in LAX", "car rental Miami")
        if (lower.contains("rental car") || lower.contains("rent a car") || lower.contains("car rental")) {
            val loc = extractLocationAfter(
                text,
                listOf("rental cars in", "rental cars at", "rent a car in", "rent a car at", "car rental in", "car rental at", "rental car in", "rental car at")
            ).ifBlank {
                text.replace(Regex(".*?(?:rental cars?|rent a car|car rental)\\s*(?:in|at|near)?\\s*", RegexOption.IGNORE_CASE), "").trim()
            }.ifBlank { "San Francisco" }
            return engine.searchRentalCars(loc)
        }

        // Spotify playback ("play espresso on spotify", "play bohemian rhapsody on spotify", "spotify play taylor swift")
        if (lower.contains("on spotify") || lower.startsWith("spotify play ") || lower.startsWith("play spotify ")) {
            return engine.playSpotify(text)
        }
        if (lower == "pause spotify") {
            return engine.mediaControl("pause")
        }
        if (lower == "resume spotify") {
            return engine.mediaControl("play")
        }

        // Tesla / Vehicle control ("open my tesla", "unlock the car", "warm up my tesla")
        if (lower.contains("tesla") ||
            (lower.contains("car") && (lower.contains("open") || lower.contains("unlock") || lower.contains("lock") ||
                lower.contains("climate") || lower.contains("warm") || lower.contains("cool") || lower.contains("trunk")))
        ) {
            val action = when {
                lower.contains("lock") && !lower.contains("unlock") -> "lock"
                lower.contains("climate") || lower.contains("warm") || lower.contains("cool") -> "climate"
                lower.contains("trunk") -> "trunk"
                else -> "unlock"
            }
            return engine.controlTesla(action, settings)
        }

        // Weather
        if (lower.contains("weather") || lower.contains("forecast") || lower.contains("temperature outside") ||
            lower.startsWith("is it raining") || lower.startsWith("how hot is it") || lower.startsWith("how cold is it")
        ) {
            val loc = extractLocationAfter(
                text,
                listOf("weather in", "weather for", "forecast in", "forecast for", "weather")
            ).ifBlank { "San Francisco" }
            return engine.checkWeather(loc)
        }

        // Traffic & Google Maps ETA
        if (lower.contains("traffic") || lower.startsWith("how long to") || lower.startsWith("commute to")) {
            val dest = extractLocationAfter(
                text,
                listOf("traffic to", "traffic toward", "how long to", "commute to", "traffic on")
            ).ifBlank { "Apple Park, Cupertino" }
            return engine.checkTraffic(null, dest)
        }
        if (lower.startsWith("navigate to ") || lower.startsWith("directions to ") || lower.startsWith("take me to ")) {
            val dest = text.replace(Regex("^(navigate to|directions to|take me to)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (dest.isNotEmpty()) {
                return engine.navigateTo(dest, startNavigation = true)
            }
        }
        if (lower.startsWith("search maps for ") || lower.startsWith("search google maps for ") ||
            lower.startsWith("find on google maps ") || lower.startsWith("google maps ")
        ) {
            val place = text.replace(
                Regex("^(search google maps for|search maps for|find on google maps|google maps)\\s+", RegexOption.IGNORE_CASE),
                ""
            ).trim()
            if (place.isNotEmpty()) {
                return engine.navigateTo(place, startNavigation = false)
            }
        }

        // Connectors: Inboxes (Teams, Outlook, Gmail, Calendar, Drive, OneDrive, To Do)
        if (lower.contains("all my inboxes") || lower.contains("all inboxes") || lower.contains("check my inboxes")) {
            return engine.checkAllInboxes(settings)
        }
        if (lower.contains("teams") && (lower.contains("check") || lower.contains("message") || lower.contains("chat") || lower.contains("open"))) {
            return engine.checkConnector(ConnectorType.MICROSOFT_TEAMS, settings)
        }
        if (lower.contains("outlook") && (lower.contains("check") || lower.contains("mail") || lower.contains("inbox") || lower.contains("email"))) {
            return engine.checkConnector(ConnectorType.OUTLOOK, settings)
        }
        if (lower.contains("gmail") || (lower.contains("check") && (lower.contains("email") || lower.contains("inbox")))) {
            return engine.checkConnector(ConnectorType.GMAIL, settings)
        }
        if (lower.contains("google drive")) {
            return engine.checkConnector(ConnectorType.GOOGLE_DRIVE, settings)
        }
        if (lower.contains("onedrive")) {
            return engine.checkConnector(ConnectorType.ONEDRIVE, settings)
        }
        if (lower.contains("to do") || lower.contains("todo")) {
            return engine.checkConnector(ConnectorType.MICROSOFT_TODO, settings)
        }
        if ((lower.contains("check") || lower.contains("what's on") || lower.contains("whats on") || lower.contains("show")) &&
            lower.contains("calendar")
        ) {
            return engine.checkConnector(ConnectorType.GOOGLE_CALENDAR, settings)
        }

        // Dictionary
        val defineMatch = Regex(
            "^(?:define|what does|definition of|meaning of)\\s+(.+?)(?:\\s+mean)?\\??$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (defineMatch != null) {
            val word = defineMatch.groupValues[1].trim().trim('"', '\'', '.', '?', '!')
            if (word.isNotBlank() && word.split(" ").size <= 2) {
                return engine.defineWord(word)
            }
        }

        // Translation ("translate hello to Spanish" / "how do you say good morning in French")
        val translateMatch = Regex(
            "^(?:translate|how do you say)\\s+(.+?)\\s+(?:to|into|in)\\s+([a-zA-Z]+)\\??$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (translateMatch != null) {
            val phrase = translateMatch.groupValues[1].trim().trim('"', '\'')
            val lang = translateMatch.groupValues[2].trim()
            if (phrase.isNotBlank() && lang.isNotBlank()) {
                return engine.translateText(phrase, lang)
            }
        }

        // Currency Conversion ("convert 100 USD to EUR", "how much is 50 GBP in JPY")
        val currencyMatch = Regex(
            "(?:convert\\s+|how much is\\s+)?(\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]{3})\\s+(?:to|in|into)\\s+([a-zA-Z]{3})",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (currencyMatch != null) {
            val amount = currencyMatch.groupValues[1].toDoubleOrNull()
            val from = currencyMatch.groupValues[2].uppercase(Locale.US)
            val to = currencyMatch.groupValues[3].uppercase(Locale.US)
            if (amount != null && from in KNOWN_CURRENCIES && to in KNOWN_CURRENCIES) {
                return engine.convertCurrency(amount, from, to)
            }
        }

        // Coin Flip, Dice Roll & Random Number
        if (lower.contains("flip a coin") || lower.contains("toss a coin") || lower == "heads or tails") {
            val outcome = if (Random.nextBoolean()) "Heads" else "Tails"
            return ToolExecutionResult(
                spokenSummary = "It's $outcome.",
                cards = listOf(SiriCardPayload.CalculationCard("Coin Flip", outcome, "Random 50/50 toss")),
                stepLog = "Flipped coin: $outcome"
            )
        }
        if (lower.contains("roll a die") || lower.contains("roll dice") || lower.contains("roll a dice")) {
            val diceCount = if (lower.contains("two") || lower.contains("2")) 2 else 1
            val rolls = List(diceCount) { Random.nextInt(1, 7) }
            val resultStr = if (diceCount == 1) "${rolls.first()}" else "${rolls[0]} + ${rolls[1]} = ${rolls.sum()}"
            return ToolExecutionResult(
                spokenSummary = if (diceCount == 1) "You rolled a ${rolls.first()}." else "You rolled ${rolls[0]} and ${rolls[1]}, for a total of ${rolls.sum()}.",
                cards = listOf(SiriCardPayload.CalculationCard(if (diceCount == 1) "Roll 1 Die" else "Roll 2 Dice", resultStr, "6-sided die")),
                stepLog = "Rolled dice"
            )
        }
        val randomMatch = Regex("pick a number between\\s+(\\d+)\\s+and\\s+(\\d+)", RegexOption.IGNORE_CASE).find(text)
        if (randomMatch != null) {
            val a = randomMatch.groupValues[1].toIntOrNull() ?: 1
            val b = randomMatch.groupValues[2].toIntOrNull() ?: 100
            val min = minOf(a, b)
            val max = maxOf(a, b)
            val picked = Random.nextInt(min, max + 1)
            return ToolExecutionResult(
                spokenSummary = "I picked $picked.",
                cards = listOf(SiriCardPayload.CalculationCard("Random ($min–$max)", "$picked", "Uniform random integer")),
                stepLog = "Picked random number $picked"
            )
        }

        // Math, Tips & Unit Conversions
        evaluateMathTipOrUnit(text)?.let { return it }

        // Shazam / Identify Song
        if (lower.contains("what song is this") || lower.contains("identify this song") ||
            lower.contains("what's playing") || lower.contains("whats playing") ||
            lower.contains("shazam")
        ) {
            return engine.identifySong()
        }

        // Flashlight
        if (lower.contains("flashlight") || lower.contains("torch") || lower.contains("lumos")) {
            val enable = when {
                lower.contains("off") || lower.contains("disable") || lower.contains("nox") -> false
                lower.contains("on") || lower.contains("enable") || lower.contains("lumos") -> true
                else -> !engine.isTorchOn
            }
            return engine.setFlashlight(enable)
        }

        // Do Not Disturb
        if (lower.contains("do not disturb") || lower.contains("dnd")) {
            val enable = !(lower.contains("off") || lower.contains("disable"))
            return engine.setDoNotDisturb(enable)
        }

        // Brightness
        if (lower.contains("brightness") || lower.contains("dim the screen") || lower.contains("brighten")) {
            val pctMatch = Regex("(\\d{1,3})\\s*%?").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val pct = when {
                pctMatch != null -> pctMatch
                lower.contains("dim") || lower.contains("lower") || lower.contains("min") -> 20
                lower.contains("max") || lower.contains("full") || lower.contains("brighter") -> 90
                else -> 50
            }
            return engine.setBrightness(pct)
        }

        // Volume
        if (lower.contains("volume") || lower == "mute" || lower.contains("mute my phone") || lower.contains("unmute")) {
            val stream = when {
                lower.contains("ring") -> "ring"
                lower.contains("alarm") -> "alarm"
                lower.contains("notification") -> "notification"
                else -> "media"
            }
            val pctMatch = Regex("(\\d{1,3})\\s*%?").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            return when {
                lower.contains("mute") && !lower.contains("unmute") -> engine.adjustVolume(stream, mute = true)
                lower.contains("unmute") -> engine.adjustVolume(stream, percent = 60)
                pctMatch != null -> engine.adjustVolume(stream, percent = pctMatch)
                lower.contains("up") || lower.contains("louder") || lower.contains("increase") ->
                    engine.adjustVolume(stream, deltaSteps = 3)
                lower.contains("down") || lower.contains("quieter") || lower.contains("lower") ->
                    engine.adjustVolume(stream, deltaSteps = -3)
                else -> engine.adjustVolume(stream)
            }
        }

        // Device Telemetry / Battery / Storage
        if (lower.contains("battery") || lower.contains("device status") || lower.contains("phone status") ||
            lower.contains("storage") || lower.contains("wifi status")
        ) {
            return engine.getDeviceStatus()
        }

        // Time / Date
        if (lower == "what time is it" || lower == "what's the time" || lower == "time" ||
            lower.contains("what day is it") || lower.contains("what is today's date")
        ) {
            return engine.getCurrentTimeAndDate()
        }

        // Timer
        if (lower.contains("timer")) {
            val mins = Regex("(\\d+)\\s*(?:min|minute|minutes)").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val secs = Regex("(\\d+)\\s*(?:sec|second|seconds)").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val hrs = Regex("(\\d+)\\s*(?:hr|hour|hours)").find(lower)?.groupValues?.get(1)?.toIntOrNull()
            val totalSecs = (hrs ?: 0) * 3600 + (mins ?: 0) * 60 + (secs ?: 0)
            if (totalSecs > 0) {
                return engine.startTimer(totalSecs, "Siri Timer")
            }
        }

        // Alarm
        if (lower.contains("alarm")) {
            val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower)
            if (match != null) {
                var hour = match.groupValues[1].toIntOrNull() ?: 7
                val minute = match.groupValues[2].toIntOrNull() ?: 0
                val ampm = match.groupValues[3]
                if (ampm == "pm" && hour < 12) hour += 12
                if (ampm == "am" && hour == 12) hour = 0
                return engine.setAlarm(hour, minute, "Siri Alarm")
            }
        }

        // Memory / Reminders / Notes
        if (lower.startsWith("remind me to ") || lower.startsWith("remember to ") ||
            lower.startsWith("remember that ") || lower.startsWith("remember ") ||
            lower.startsWith("add reminder ")
        ) {
            val noteText = text
                .replace(Regex("^(remind me to|remember to|remember that|remember|add reminder)\\s+", RegexOption.IGNORE_CASE), "")
                .trim()
            if (noteText.isNotEmpty()) {
                return engine.addNote(noteText)
            }
        }
        if (lower.startsWith("where did i ") || lower.startsWith("where is my ") ||
            lower.startsWith("what did i ask you to remember") || lower.startsWith("what is my ") ||
            lower.startsWith("what's my ") || lower.startsWith("recall ") ||
            lower.contains("what do you remember") || lower.contains("all memories") ||
            lower.contains("show my memories")
        ) {
            val res = engine.recallNote(text)
            if (res.stepLog.contains("memory", ignoreCase = true) || res.stepLog.contains("date", ignoreCase = true) ||
                res.stepLog.contains("flight/gate", ignoreCase = true) || res.stepLog.contains("password", ignoreCase = true) ||
                res.stepLog.contains("listed", ignoreCase = true) || lower.startsWith("recall ")
            ) {
                return res
            }
        }
        if (lower.contains("my reminders") || lower.contains("my notes") || lower.contains("what are my reminders")) {
            return engine.listNotes()
        }

        // WhatsApp Messaging ("message Alex on WhatsApp saying I'm on my way")
        val waMatch = Regex(
            "^(?:message|text|whatsapp|send a whatsapp to|send whatsapp to)\\s+(.+?)\\s+on\\s+whatsapp(?:\\s+(?:saying|that|:)\\s+(.+))?$",
            RegexOption.IGNORE_CASE
        ).find(text)
        if (waMatch != null) {
            return engine.messageOnWhatsApp(waMatch.groupValues[1].trim(), waMatch.groupValues[2].trim())
        }
        if (lower.startsWith("whatsapp ")) {
            val after = text.substring(9).trim()
            val sayingMatch = Regex("^(.+?)\\s+(?:saying|that|:)\\s+(.+)$", RegexOption.IGNORE_CASE).find(after)
            return if (sayingMatch != null) {
                engine.messageOnWhatsApp(sayingMatch.groupValues[1].trim(), sayingMatch.groupValues[2].trim())
            } else {
                engine.messageOnWhatsApp(after, "")
            }
        }

        // Calls
        if (lower.startsWith("call ") || lower.startsWith("dial ")) {
            val target = text.replace(Regex("^(call|dial)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (target.isNotEmpty()) {
                return engine.dialNumber(target, target)
            }
        }

        // Text / SMS ("text Alex saying hi" or "send a text to Mom I'm home")
        if (lower.startsWith("text ") || lower.startsWith("send a text") || lower.startsWith("send sms") ||
            lower.startsWith("message ")
        ) {
            val after = text.replace(
                Regex("^(text|send a text to|send a text|send sms to|send sms|message)\\s*", RegexOption.IGNORE_CASE),
                ""
            ).trim()
            val sayingMatch = Regex("^(.+?)\\s+(?:saying|that|:)\\s+(.+)$", RegexOption.IGNORE_CASE).find(after)
            return if (sayingMatch != null) {
                engine.composeSms(sayingMatch.groupValues[1].trim(), sayingMatch.groupValues[2].trim())
            } else {
                val words = after.split(Regex("\\s+"), limit = 2)
                if (words.size == 2 && words[0].length <= 20) {
                    engine.composeSms(words[0], words[1])
                } else {
                    engine.composeSms(after, "")
                }
            }
        }

        // Email
        if (lower.startsWith("send email") || lower.startsWith("email ")) {
            val after = text.replace(Regex("^(send email to|send email|email)\\s*", RegexOption.IGNORE_CASE), "")
            return engine.composeEmail(if (after.contains("@")) after else "", "", "")
        }

        // Media playback
        if (lower == "pause music" || lower == "pause" || lower == "stop music") {
            return engine.mediaControl("pause")
        }
        if (lower == "play music" || lower == "resume music") {
            return engine.mediaControl("play")
        }
        if (lower == "next song" || lower == "skip song" || lower == "next track") {
            return engine.mediaControl("next")
        }
        if (lower == "previous song" || lower == "previous track") {
            return engine.mediaControl("previous")
        }
        if (lower.startsWith("play ")) {
            val song = text.substring(5).trim()
            if (song.isNotEmpty()) {
                return engine.mediaControl("search", song)
            }
        }

        // Settings panels
        if (lower.contains("wi-fi settings") || lower.contains("wifi settings") || lower == "open wifi") {
            return engine.openSettingsPanel("wifi")
        }
        if (lower.contains("bluetooth settings") || lower == "open bluetooth") {
            return engine.openSettingsPanel("bluetooth")
        }
        if (lower.contains("internet settings")) {
            return engine.openSettingsPanel("internet")
        }

        // Camera / Selfie / Video
        if (lower.contains("take a selfie") || lower.contains("front camera") || lower.contains("selfie camera")) {
            return engine.openFrontCamera()
        }
        if (lower.contains("record a video") || lower.contains("take a video") || lower.contains("video camera")) {
            return engine.openVideoCamera()
        }
        if (lower.contains("take a photo") || lower.contains("take a picture") || lower == "open camera") {
            return engine.openCamera()
        }

        // Open App
        if (lower.startsWith("open ") || lower.startsWith("launch ")) {
            val app = text.replace(Regex("^(open|launch)\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (app.isNotEmpty()) {
                return engine.openApp(app)
            }
        }

        // Rich Web / Picture / Google Search
        if (lower.startsWith("search the web for ") || lower.startsWith("search google for ") ||
            lower.startsWith("google search ") || lower.startsWith("google ") ||
            lower.startsWith("search for ") || lower.startsWith("look up ") ||
            lower.startsWith("show me pictures of ") || lower.startsWith("pictures of ") ||
            lower.startsWith("photos of ") || lower.startsWith("where is ") || lower.startsWith("who is ")
        ) {
            val q = text.replace(
                Regex(
                    "^(search the web for|search google for|google search|google|search for|look up|show me pictures of|pictures of|photos of)\\s+",
                    RegexOption.IGNORE_CASE
                ),
                ""
            ).trim().trimEnd('?')
            if (q.isNotEmpty()) {
                return engine.searchWebRich(q)
            }
        }

        return null
    }

    /**
     * Parses structured `[ACTION:tool|arg]` directives that Qwen3 0.6B may emit
     * when deciding to run a live tool or phone action.
     */
    suspend fun executeModelDirectiveIfPresent(
        modelOutput: String,
        settings: SiriSettings
    ): ToolExecutionResult? {
        val match = Regex("\\[ACTION:([a-zA-Z0-9_]+)(?:\\|([^\\]]+))?\\]").find(modelOutput) ?: return null
        val tool = match.groupValues[1].lowercase(Locale.US).trim()
        val arg = match.groupValues[2].trim()

        return when (tool) {
            "weather" -> engine.checkWeather(arg.ifBlank { "San Francisco" })
            "traffic" -> engine.checkTraffic(null, arg.ifBlank { "Apple Park, Cupertino" })
            "maps" -> engine.navigateTo(arg.ifBlank { "Coffee nearby" }, startNavigation = true)
            "search", "google" -> engine.searchWebRich(arg)
            "tesla" -> engine.controlTesla(arg.ifBlank { "unlock" }, settings)
            "timer" -> engine.startTimer(arg.toIntOrNull() ?: 300, "Siri Timer")
            "flashlight" -> engine.setFlashlight(arg != "off" && arg != "false")
            "open_app" -> engine.openApp(arg.ifBlank { "Settings" })
            "call" -> engine.dialNumber(arg, arg)
            "teams" -> engine.checkConnector(ConnectorType.MICROSOFT_TEAMS, settings)
            "outlook" -> engine.checkConnector(ConnectorType.OUTLOOK, settings)
            "gmail" -> engine.checkConnector(ConnectorType.GMAIL, settings)
            "calendar" -> engine.checkConnector(ConnectorType.GOOGLE_CALENDAR, settings)
            "inboxes" -> engine.checkAllInboxes(settings)
            "notifications" -> engine.readActiveNotifications()
            "sms", "texts" -> engine.readRecentSms()
            "calls" -> engine.readRecentCalls()
            "define" -> if (arg.isNotBlank()) engine.defineWord(arg) else null
            "translate" -> {
                val parts = arg.split(":", limit = 2)
                if (parts.size == 2) engine.translateText(parts[0].trim(), parts[1].trim())
                else engine.translateText(arg, "Spanish")
            }
            "shazam" -> engine.identifySong()
            "whatsapp" -> engine.messageOnWhatsApp(arg, "")
            "recall" -> engine.recallNote(arg)
            "spotify" -> engine.playSpotify(arg)
            "flight" -> engine.searchFlights(arg)
            "rental_car", "car_rental" -> engine.searchRentalCars(arg)
            "search_inbox" -> engine.searchMessagesAndInboxes(arg, settings)
            else -> null
        }
    }

    private fun evaluateMathTipOrUnit(text: String): ToolExecutionResult? {
        val lower = text.lowercase(Locale.US).trim().trimEnd('?')

        // Tip calculator: "18% tip on $84.50" or "what is a 20% tip on 65"
        val tipMatch = Regex(
            "(?:what(?:'s| is)\\s+(?:a\\s+)?)?(\\d+(?:\\.\\d+)?)\\s*%\\s*tip\\s*(?:on|for)\\s*\\$?(\\d+(?:\\.\\d+)?)"
        ).find(lower)
        if (tipMatch != null) {
            val pct = tipMatch.groupValues[1].toDoubleOrNull() ?: return null
            val bill = tipMatch.groupValues[2].toDoubleOrNull() ?: return null
            val tipAmt = bill * (pct / 100.0)
            val total = bill + tipAmt
            val tipStr = String.format(Locale.US, "$%.2f", tipAmt)
            val totalStr = String.format(Locale.US, "$%.2f", total)
            return ToolExecutionResult(
                spokenSummary = "A ${formatNum(pct)}% tip on $${formatNum(bill)} is $tipStr, making the total $totalStr.",
                cards = listOf(
                    SiriCardPayload.CalculationCard(
                        expression = "${formatNum(pct)}% tip on $${formatNum(bill)}",
                        resultText = "$tipStr tip",
                        subtitle = "Total with tip: $totalStr"
                    )
                ),
                stepLog = "Calculated tip ($tipStr)"
            )
        }

        // Split bill: "split $120 between 4 people"
        val splitMatch = Regex(
            "split\\s*\\$?(\\d+(?:\\.\\d+)?)\\s*(?:between|among|by|for)\\s*(\\d+)"
        ).find(lower)
        if (splitMatch != null) {
            val total = splitMatch.groupValues[1].toDoubleOrNull() ?: return null
            val people = splitMatch.groupValues[2].toIntOrNull()?.coerceAtLeast(1) ?: return null
            val each = total / people
            val eachStr = String.format(Locale.US, "$%.2f", each)
            return ToolExecutionResult(
                spokenSummary = "Splitting $${formatNum(total)} between $people people comes to $eachStr each.",
                cards = listOf(
                    SiriCardPayload.CalculationCard(
                        expression = "$${formatNum(total)} ÷ $people people",
                        resultText = "$eachStr each",
                        subtitle = "Even split across $people"
                    )
                ),
                stepLog = "Split bill ($eachStr each)"
            )
        }

        // Percentage: "15% of 240"
        val pctOfMatch = Regex(
            "(?:what(?:'s| is)\\s+)?(\\d+(?:\\.\\d+)?)\\s*%\\s*of\\s*\\$?(\\d+(?:\\.\\d+)?)"
        ).find(lower)
        if (pctOfMatch != null) {
            val pct = pctOfMatch.groupValues[1].toDoubleOrNull() ?: return null
            val base = pctOfMatch.groupValues[2].toDoubleOrNull() ?: return null
            val ans = base * (pct / 100.0)
            return ToolExecutionResult(
                spokenSummary = "${formatNum(pct)}% of ${formatNum(base)} is ${formatNum(ans)}.",
                cards = listOf(
                    SiriCardPayload.CalculationCard(
                        expression = "${formatNum(pct)}% of ${formatNum(base)}",
                        resultText = formatNum(ans),
                        subtitle = "Percentage calculation"
                    )
                ),
                stepLog = "Calculated percentage"
            )
        }

        // Unit Conversions
        val unitMatch = Regex(
            "(?:convert\\s+|what(?:'s| is)\\s+)?(-?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]+)\\s+(?:to|in|into)\\s+([a-zA-Z]+)"
        ).find(lower)
        if (unitMatch != null) {
            val value = unitMatch.groupValues[1].toDoubleOrNull()
            val fromU = normalizeUnit(unitMatch.groupValues[2])
            val toU = normalizeUnit(unitMatch.groupValues[3])
            if (value != null && fromU != null && toU != null) {
                val converted = convertUnit(value, fromU, toU)
                if (converted != null) {
                    val out = formatNum(converted)
                    return ToolExecutionResult(
                        spokenSummary = "${formatNum(value)} $fromU is $out $toU.",
                        cards = listOf(
                            SiriCardPayload.CalculationCard(
                                expression = "${formatNum(value)} $fromU → $toU",
                                resultText = "$out $toU",
                                subtitle = "Unit conversion"
                            )
                        ),
                        stepLog = "Converted $fromU to $toU"
                    )
                }
            }
        }

        // Direct Arithmetic ("what is 256 * 14", "(45 + 15) * 2", "120 divided by 8")
        val strippedMath = lower
            .removePrefix("what is ")
            .removePrefix("what's ")
            .removePrefix("whats ")
            .removePrefix("calculate ")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("times", "*")
            .replace("multiplied by", "*")
            .replace("divided by", "/")
            .replace("×", "*")
            .replace("÷", "/")
            .replace(Regex("(?<=\\d)\\s*x\\s*(?=\\d)"), "*")
            .trim()

        if (strippedMath.any { it in listOf('+', '-', '*', '/') } &&
            strippedMath.all { it.isDigit() || it in listOf('+', '-', '*', '/', '.', '(', ')', ' ') }
        ) {
            val result = evaluateArithmeticExpression(strippedMath)
            if (result != null && result.isFinite()) {
                val formatted = formatNum(result)
                return ToolExecutionResult(
                    spokenSummary = "$strippedMath equals $formatted.",
                    cards = listOf(
                        SiriCardPayload.CalculationCard(
                            expression = strippedMath,
                            resultText = formatted,
                            subtitle = "Calculator"
                        )
                    ),
                    stepLog = "Calculated $strippedMath = $formatted"
                )
            }
        }

        return null
    }

    private fun normalizeUnit(raw: String): String? = when (raw.lowercase(Locale.US)) {
        "f", "fahrenheit", "degf" -> "°F"
        "c", "celsius", "centigrade", "degc" -> "°C"
        "mi", "mile", "miles" -> "miles"
        "km", "kilometer", "kilometers", "kilometre", "kilometres" -> "km"
        "lb", "lbs", "pound", "pounds" -> "lbs"
        "kg", "kilogram", "kilograms" -> "kg"
        "in", "inch", "inches" -> "inches"
        "cm", "centimeter", "centimeters" -> "cm"
        "ft", "foot", "feet" -> "feet"
        "m", "meter", "meters", "metre", "metres" -> "meters"
        "gal", "gallon", "gallons" -> "gallons"
        "l", "liter", "liters", "litre", "litres" -> "liters"
        "oz", "ounce", "ounces" -> "oz"
        "g", "gram", "grams" -> "grams"
        else -> null
    }

    private fun convertUnit(v: Double, from: String, to: String): Double? = when (from to to) {
        "°F" to "°C" -> (v - 32.0) * 5.0 / 9.0
        "°C" to "°F" -> (v * 9.0 / 5.0) + 32.0
        "miles" to "km" -> v * 1.60934
        "km" to "miles" -> v / 1.60934
        "lbs" to "kg" -> v * 0.45359237
        "kg" to "lbs" -> v / 0.45359237
        "inches" to "cm" -> v * 2.54
        "cm" to "inches" -> v / 2.54
        "feet" to "meters" -> v * 0.3048
        "meters" to "feet" -> v / 0.3048
        "gallons" to "liters" -> v * 3.78541
        "liters" to "gallons" -> v / 3.78541
        "oz" to "grams" -> v * 28.3495
        "grams" to "oz" -> v / 28.3495
        else -> null
    }

    private fun evaluateArithmeticExpression(expr: String): Double? = runCatching {
        object {
            private var pos = -1
            private var ch = 0

            fun nextChar() {
                ch = if (++pos < expr.length) expr[pos].code else -1
            }

            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) {
                    nextChar()
                    return true
                }
                return false
            }

            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < expr.length) throw IllegalArgumentException("Unexpected char")
                return x
            }

            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    x = when {
                        eat('+'.code) -> x + parseTerm()
                        eat('-'.code) -> x - parseTerm()
                        else -> return x
                    }
                }
            }

            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    x = when {
                        eat('*'.code) -> x * parseFactor()
                        eat('/'.code) -> x / parseFactor()
                        else -> return x
                    }
                }
            }

            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                val startPos = pos
                val x: Double
                if (eat('('.code)) {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = expr.substring(startPos, pos).toDouble()
                } else {
                    throw IllegalArgumentException("Unexpected token")
                }
                return x
            }
        }.parse()
    }.getOrNull()

    private fun formatNum(v: Double): String {
        val rounded = (v * 100.0).roundToInt() / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private fun extractLocationAfter(text: String, prefixes: List<String>): String {
        val lower = text.lowercase(Locale.US)
        for (p in prefixes) {
            val idx = lower.indexOf(p)
            if (idx >= 0) {
                val after = text.substring(idx + p.length)
                    .replace(Regex("^(?:in|for|around|near|to|toward)\\s+", RegexOption.IGNORE_CASE), "")
                    .trim()
                    .trimEnd('?', '.', '!')
                if (after.isNotBlank()) return after
            }
        }
        return ""
    }

    companion object {
        private val KNOWN_CURRENCIES = setOf(
            "USD", "EUR", "GBP", "JPY", "CAD", "AUD", "CHF", "CNY", "INR",
            "MXN", "BRL", "KRW", "SGD", "HKD", "SEK", "NOK", "NZD", "ZAR", "TRY", "AED"
        )
    }
}
