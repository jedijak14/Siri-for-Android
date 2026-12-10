package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.control.LocalCommandRouter
import com.example.control.PhoneControlEngine
import com.example.data.SiriPreferencesRepository
import com.example.model.ConnectorType
import com.example.model.LocalModelOption
import com.example.model.SiriCardPayload
import com.example.model.SiriSettings
import com.example.model.SpecialPermissionType
import com.example.ui.SiriViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Siri`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Siri", appName)
    }

    @Test
    fun `apple time-based greetings include personalized tea greeting`() {
        assertEquals("Good Morning, Alex", SiriViewModel.appleGreetingForHour(9, "Alex").first)
        assertEquals("Good Afternoon, Alex", SiriViewModel.appleGreetingForHour(13, "Alex").first)
        assertEquals("Care for a Cup of Tea, Alex?", SiriViewModel.appleGreetingForHour(16, "Alex").first)
        assertEquals("Good Evening, Alex", SiriViewModel.appleGreetingForHour(19, "Alex").first)
        assertEquals("Still Awake, Alex?", SiriViewModel.appleGreetingForHour(23, "Alex").first)
        assertEquals("Care for a Cup of Tea?", SiriViewModel.appleGreetingForHour(15, "").first)
    }

    @Test
    fun `local command router handles telemetry timer reminders maps tesla and connectors`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SiriPreferencesRepository(context)
        val engine = PhoneControlEngine(context, repo)
        val router = LocalCommandRouter(engine)
        val settings = SiriSettings()

        val battery = router.tryHandleLocally("What's my battery?", settings)
        assertNotNull(battery)
        assertTrue(battery!!.cards.first() is SiriCardPayload.TelemetryCard)

        val timer = router.tryHandleLocally("Set a 5 minute timer", settings)
        assertNotNull(timer)
        val timerCard = timer!!.cards.first() as SiriCardPayload.TimerCard
        assertEquals(300, timerCard.totalSeconds)

        val reminder = router.tryHandleLocally("Remind me to call Alex", settings)
        assertNotNull(reminder)
        assertTrue(reminder!!.cards.first() is SiriCardPayload.NotesCard)

        val maps = router.tryHandleLocally("Google Maps coffee nearby", settings)
        assertNotNull(maps)
        assertTrue(maps!!.stepLog.contains("Google Maps", ignoreCase = true))

        val tesla = router.tryHandleLocally("Unlock my Tesla", settings)
        assertNotNull(tesla)
        assertTrue(tesla!!.cards.first() is SiriCardPayload.TeslaControlCard)

        val teams = router.tryHandleLocally("Check my Teams", settings)
        assertNotNull(teams)
        assertTrue(teams!!.stepLog.contains("Microsoft Teams", ignoreCase = true))

        val inboxes = router.tryHandleLocally("Check all my inboxes", settings)
        assertNotNull(inboxes)
        assertTrue(inboxes!!.cards.isNotEmpty())
    }

    @Test
    fun `router handles math tips units coin flip dice memory recall and notifications`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SiriPreferencesRepository(context)
        val engine = PhoneControlEngine(context, repo)
        val router = LocalCommandRouter(engine)
        val settings = SiriSettings()

        val math = router.tryHandleLocally("What is (45 + 15) * 2?", settings)
        assertNotNull(math)
        val mathCard = math!!.cards.first() as SiriCardPayload.CalculationCard
        assertEquals("120", mathCard.resultText)

        val tip = router.tryHandleLocally("20% tip on $50", settings)
        assertNotNull(tip)
        val tipCard = tip!!.cards.first() as SiriCardPayload.CalculationCard
        assertEquals("$10.00 tip", tipCard.resultText)

        val temp = router.tryHandleLocally("Convert 100 C to F", settings)
        assertNotNull(temp)
        val tempCard = temp!!.cards.first() as SiriCardPayload.CalculationCard
        assertEquals("212 °F", tempCard.resultText)

        val coin = router.tryHandleLocally("Flip a coin", settings)
        assertNotNull(coin)
        val coinCard = coin!!.cards.first() as SiriCardPayload.CalculationCard
        assertTrue(coinCard.resultText == "Heads" || coinCard.resultText == "Tails")

        val dice = router.tryHandleLocally("Roll a die", settings)
        assertNotNull(dice)
        assertTrue(dice!!.cards.first() is SiriCardPayload.CalculationCard)

        val notif = router.tryHandleLocally("Read my notifications", settings)
        assertNotNull(notif)
        val permCard = notif!!.cards.first() as SiriCardPayload.PermissionPromptCard
        assertEquals(SpecialPermissionType.NOTIFICATION_LISTENER, permCard.permissionType)

        router.tryHandleLocally("Remember my car is parked on Level 3B", settings)
        val recall = router.tryHandleLocally("Where did I park my car?", settings)
        assertNotNull(recall)
        assertTrue(recall!!.spokenSummary.contains("Level 3B"))
    }

    @Test
    fun `router handles flights rental cars spotify and message search`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SiriPreferencesRepository(context)
        val engine = PhoneControlEngine(context, repo)
        val router = LocalCommandRouter(engine)
        val settings = SiriSettings()

        // 1. Live Flight Status
        val flight = router.tryHandleLocally("Track flight UA 240", settings)
        assertNotNull(flight)
        val flightCard = flight!!.cards.first() as SiriCardPayload.FlightStatusCard
        assertEquals("UA 240", flightCard.flightNumber)
        assertEquals("United Airlines", flightCard.airline)
        assertTrue(flightCard.status.isNotEmpty())
        assertTrue(flightCard.trackingUrl.startsWith("https://"))

        // 2. Rental Cars
        val rentals = router.tryHandleLocally("Rental cars in San Francisco", settings)
        assertNotNull(rentals)
        val rentalCard = rentals!!.cards.first() as SiriCardPayload.RentalCarCard
        assertTrue(rentalCard.location.contains("San Francisco"))
        assertTrue(rentalCard.options.isNotEmpty())
        assertTrue(rentalCard.bookingUrl.startsWith("https://"))

        // 3. Spotify playback
        val spotify = router.tryHandleLocally("Play Bohemian Rhapsody by Queen on Spotify", settings)
        assertNotNull(spotify)
        val spotifyCard = spotify!!.cards.first() as SiriCardPayload.MediaPlaybackCard
        assertEquals("Bohemian Rhapsody", spotifyCard.title)
        assertEquals("Queen", spotifyCard.artist)
        assertEquals("Spotify", spotifyCard.appName)

        // 4. Search messages & inboxes
        val search = router.tryHandleLocally("Search messages for package delivery", settings)
        assertNotNull(search)
        assertTrue(search!!.cards.isNotEmpty())
        assertTrue(search.spokenSummary.contains("package delivery", ignoreCase = true))

        // 5. Intelligent memory recall
        router.tryHandleLocally("Remember my Wi-Fi password is ApplePark2026!", settings)
        val wifiRecall = router.tryHandleLocally("What is my wifi password?", settings)
        assertNotNull(wifiRecall)
        assertTrue(wifiRecall!!.spokenSummary.contains("ApplePark2026!"))

        router.tryHandleLocally("Remember my passport number is P987654321", settings)
        val passportRecall = router.tryHandleLocally("What is my passport?", settings)
        assertNotNull(passportRecall)
        assertTrue(passportRecall!!.spokenSummary.contains("P987654321"))
    }

    @Test
    fun `default small local model terms and connectors are configured without api keys`() {
        val settings = SiriSettings()
        assertFalse(settings.termsAccepted)
        assertFalse(settings.improveSiriOptIn)
        assertEquals(LocalModelOption.QWEN3_0_6B_FAST, settings.selectedLocalModel)
        assertTrue(LocalModelOption.QWEN3_0_6B_FAST.downloadUrl.startsWith("https://"))
        assertTrue(LocalModelOption.QWEN3_0_6B_FAST.expectedBytes > 100_000_000L)
        assertTrue(settings.connectors.containsKey(ConnectorType.MICROSOFT_TEAMS))
        assertTrue(settings.connectors.containsKey(ConnectorType.OUTLOOK))
        assertTrue(settings.connectors.containsKey(ConnectorType.GMAIL))
        assertTrue(settings.connectors.containsKey(ConnectorType.TESLA))
    }
}
