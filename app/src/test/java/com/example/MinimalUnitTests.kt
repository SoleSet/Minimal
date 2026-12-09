package com.example

import com.example.core.preferences.AccentPreset
import com.example.core.preferences.ChargingAnimationStyle
import com.example.core.preferences.GestureAction
import com.example.core.preferences.MinimalBackupCodec
import com.example.core.preferences.MinimalFontChoice
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.MinimalThemeMode
import com.example.features.gestures.GestureResolver
import com.example.features.gestures.HomeGestureType
import com.example.platform.packages.AppSearchEngine
import com.example.platform.packages.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MinimalUnitTests {

    private fun sampleApp(
        pkg: String,
        label: String,
        isFavorite: Boolean = false,
        isHidden: Boolean = false,
        launchCount: Int = 0
    ) = InstalledApp(
        componentKey = "$pkg/.Main",
        packageName = pkg,
        className = ".Main",
        originalLabel = label,
        displayLabel = label,
        userHandle = null,
        isFavorite = isFavorite,
        isHidden = isHidden,
        launchCount = launchCount
    )

    @Test
    fun `search ranks exact match above prefix and partial matches case-insensitively`() {
        val apps = listOf(
            sampleApp("com.app.notes", "Quick Notes"),
            sampleApp("com.app.note", "Note"),
            sampleApp("com.app.notebook", "Notebook Pro"),
            sampleApp("com.app.hidden", "Note Secret", isHidden = true)
        )

        val results = AppSearchEngine.search(apps, "nOtE")
        assertEquals(3, results.size)
        assertEquals("Note", results[0].displayLabel)
        assertEquals("Notebook Pro", results[1].displayLabel)
        assertEquals("Quick Notes", results[2].displayLabel)
    }

    @Test
    fun `search supports subsequence fuzzy matching and excludes hidden apps`() {
        val apps = listOf(
            sampleApp("com.spotify.music", "Spotify"),
            sampleApp("com.settings", "Settings"),
            sampleApp("com.secret", "Spotify Hidden", isHidden = true)
        )

        val results = AppSearchEngine.search(apps, "spt")
        assertEquals(1, results.size)
        assertEquals("Spotify", results.first().displayLabel)
    }

    @Test
    fun `gesture classifier ignores edge zones to protect Android system back navigation`() {
        val edgeSwipe = GestureResolver.classifySwipe(
            startX = 20f,
            startY = 600f,
            totalDragX = 240f,
            totalDragY = 0f,
            containerWidth = 1080f,
            containerHeight = 2400f
        )
        assertNull(edgeSwipe)

        val bottomSystemBarSwipe = GestureResolver.classifySwipe(
            startX = 540f,
            startY = 2360f,
            totalDragX = 0f,
            totalDragY = -300f,
            containerWidth = 1080f,
            containerHeight = 2400f
        )
        assertNull(bottomSystemBarSwipe)
    }

    @Test
    fun `gesture classifier detects directional swipes in center zone`() {
        val up = GestureResolver.classifySwipe(540f, 1200f, 12f, -220f, 1080f, 2400f)
        val down = GestureResolver.classifySwipe(540f, 800f, -10f, 220f, 1080f, 2400f)
        val left = GestureResolver.classifySwipe(600f, 1200f, -240f, 20f, 1080f, 2400f)
        val right = GestureResolver.classifySwipe(400f, 1200f, 240f, -15f, 1080f, 2400f)

        assertEquals(HomeGestureType.SWIPE_UP, up)
        assertEquals(HomeGestureType.SWIPE_DOWN, down)
        assertEquals(HomeGestureType.SWIPE_LEFT, left)
        assertEquals(HomeGestureType.SWIPE_RIGHT, right)
    }

    @Test
    fun `gesture resolver maps default and customized actions accurately`() {
        val defaults = MinimalPreferences()
        assertEquals(GestureAction.OPEN_APP_DRAWER, GestureResolver.resolveAction(HomeGestureType.SWIPE_UP, defaults))
        assertEquals(GestureAction.OPEN_SEARCH, GestureResolver.resolveAction(HomeGestureType.SWIPE_DOWN, defaults))

        val custom = defaults.copy(doubleTapAction = GestureAction.OPEN_SETTINGS)
        assertEquals(GestureAction.OPEN_SETTINGS, GestureResolver.resolveAction(HomeGestureType.DOUBLE_TAP, custom))
    }

    @Test
    fun `backup codec round-trips preferences cleanly`() {
        val original = MinimalPreferences(
            themeMode = MinimalThemeMode.DARK_CHARCOAL,
            accentPreset = AccentPreset.ACID_LIME,
            uiFont = MinimalFontChoice.JETBRAINS_MONO,
            fontScale = 1.15f,
            chargingAnimationStyle = ChargingAnimationStyle.MONOCHROME_MATRIX,
            batteryConsciousMode = true
        )

        val json = MinimalBackupCodec.encodeToJson(original)
        val decoded = MinimalBackupCodec.decodeFromJson(json)
        assertTrue(decoded.isSuccess)
        val restored = decoded.getOrThrow()
        assertEquals(original.themeMode, restored.themeMode)
        assertEquals(original.accentPreset, restored.accentPreset)
        assertEquals(original.uiFont, restored.uiFont)
        assertEquals(original.fontScale, restored.fontScale, 0.001f)
        assertEquals(original.chargingAnimationStyle, restored.chargingAnimationStyle)
        assertEquals(original.batteryConsciousMode, restored.batteryConsciousMode)
    }

    @Test
    fun `battery telemetry parser computes percentage, temperature, voltage, wattage and ETA`() {
        val parsed = com.example.platform.battery.BatteryTelemetryParser.computeTelemetry(
            level = 78,
            scale = 100,
            chargeState = com.example.platform.battery.BatteryChargeState.CHARGING,
            powerSource = com.example.platform.battery.PowerSource.AC,
            tempTenths = 335,
            voltageMv = 4200,
            healthLabel = "Good",
            technology = "Li-ion",
            currentMicroAmps = 2_000_000,
            chargeTimeRemainingMs = 25 * 60_000L
        )
        assertEquals(78, parsed.percentage)
        assertTrue(parsed.isPluggedIn)
        assertEquals(33.5f, parsed.temperatureCelsius!!, 0.01f)
        assertEquals(4.2f, parsed.voltageVolts!!, 0.01f)
        assertEquals(8.4f, parsed.estimatedWatts!!, 0.1f)
        assertEquals(25, parsed.estimatedMinutesToFull)
    }

    @Test
    fun `custom icon catalog auto-matches flagship games and apps accurately`() {
        val catalog = com.example.core.design.MinimalCustomIconCatalog
        assertEquals("game_freefire", catalog.resolveAutoGlyph(sampleApp("com.dts.freefiremax", "Free Fire MAX"))?.id)
        assertEquals("game_pubg", catalog.resolveAutoGlyph(sampleApp("com.pubg.imobile", "BGMI"))?.id)
        assertEquals("game_pubg", catalog.resolveAutoGlyph(sampleApp("com.tencent.ig", "PUBG MOBILE"))?.id)
        assertEquals("game_cod", catalog.resolveAutoGlyph(sampleApp("com.activision.callofduty.shooter", "Call of Duty"))?.id)
        assertEquals("whatsapp", catalog.resolveAutoGlyph(sampleApp("com.whatsapp", "WhatsApp"))?.id)
        assertEquals("instagram", catalog.resolveAutoGlyph(sampleApp("com.instagram.android", "Instagram"))?.id)
        assertEquals("youtube", catalog.resolveAutoGlyph(sampleApp("com.google.android.youtube", "YouTube"))?.id)
        assertEquals("spotify", catalog.resolveAutoGlyph(sampleApp("com.spotify.music", "Spotify"))?.id)
        assertEquals("ai_spark", catalog.resolveAutoGlyph(sampleApp("com.openai.chatgpt", "ChatGPT"))?.id)
        assertEquals("upi_pay", catalog.resolveAutoGlyph(sampleApp("com.phonepe.app", "PhonePe"))?.id)
        assertEquals("game_sandbox", catalog.resolveAutoGlyph(sampleApp("com.mojang.minecraftpe", "Minecraft"))?.id)
        assertEquals("game_racing", catalog.resolveAutoGlyph(sampleApp("com.gameloft.android.asphalt9", "Asphalt Legends"))?.id)
    }

    @Test
    fun `custom icon maker spec round-trips and smart monograms extract initials cleanly`() {
        val spec = com.example.core.design.CustomIconMakerSpec(
            glyphId = "game_cod",
            customText = "COD",
            frameStyle = com.example.core.design.MinimalIconFrameStyle.TACTICAL,
            accent = com.example.core.design.MinimalIconAccent.SIGNAL_RED
        )
        val encoded = spec.encode()
        val parsed = com.example.core.design.CustomIconMakerSpec.parse(encoded)
        assertEquals(spec, parsed)

        assertEquals("FF", com.example.core.design.MinimalCustomIconCatalog.smartMonogramText("Free Fire"))
        assertEquals("WA", com.example.core.design.MinimalCustomIconCatalog.smartMonogramText("WhatsApp"))
        assertEquals("C", com.example.core.design.MinimalCustomIconCatalog.smartMonogramText("Chrome"))
    }
}
