package com.example

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.AppMetadataEntity
import com.example.core.database.MinimalDatabase
import com.example.core.design.MinimalTheme
import com.example.core.preferences.MinimalPreferences
import com.example.features.charging.ChargingStudioScreen
import com.example.features.settings.SettingsDashboardScreen
import com.example.features.launcher.LauncherUiState
import com.example.platform.battery.BatteryChargeState
import com.example.platform.battery.BatteryTelemetry
import com.example.platform.battery.BatteryTelemetryParser
import com.example.platform.battery.PowerSource
import com.example.platform.packages.IconCacheStats
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Minimal and INTERNET permission is not declared`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Minimal", context.getString(R.string.app_name))

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertFalse(
            "Privacy-first launcher must not declare INTERNET permission",
            requested.contains(Manifest.permission.INTERNET)
        )
    }

    @Test
    fun `manifest exposes genuine HOME launcher intent filter`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
            setPackage(context.packageName)
        }
        val resolved = context.packageManager.queryIntentActivities(homeIntent, 0)
        assertTrue("MainActivity must resolve CATEGORY_HOME", resolved.isNotEmpty())
        assertEquals("com.example.MainActivity", resolved.first().activityInfo.name)
    }

    @Test
    fun `battery telemetry parser accurately reads charging state, temperature and wattage`() {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 78)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
            putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
            putExtra(BatteryManager.EXTRA_TEMPERATURE, 335)
            putExtra(BatteryManager.EXTRA_VOLTAGE, 4200)
            putExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            putExtra(BatteryManager.EXTRA_TECHNOLOGY, "Li-ion")
        }

        val parsed = BatteryTelemetryParser.parseIntent(
            intent = intent,
            currentMicroAmps = 2_000_000,
            chargeTimeRemainingMs = 25 * 60_000L
        )
        assertEquals(78, parsed.percentage)
        assertEquals(BatteryChargeState.CHARGING, parsed.chargeState)
        assertEquals(PowerSource.AC, parsed.powerSource)
        assertEquals(33.5f, parsed.temperatureCelsius!!, 0.01f)
        assertEquals(4.2f, parsed.voltageVolts!!, 0.01f)
        assertEquals(8.4f, parsed.estimatedWatts!!, 0.1f)
        assertEquals(25, parsed.estimatedMinutesToFull)
    }

    @Test
    fun `room database persists app favorites and custom labels`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, MinimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.appMetadataDao()
            dao.upsert(
                AppMetadataEntity(
                    componentKey = "com.nothing.camera/.CameraActivity",
                    packageName = "com.nothing.camera",
                    customLabel = "Lens",
                    isFavorite = true,
                    favoriteOrder = 1,
                    launchCount = 5
                )
            )
            val saved = dao.getByKey("com.nothing.camera/.CameraActivity")
            assertNotNull(saved)
            assertEquals("Lens", saved?.customLabel)
            assertTrue(saved?.isFavorite == true)
            assertEquals(1, dao.observeAll().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `charging studio renders live percentage and style selectors`() {
        val telemetry = BatteryTelemetry(
            percentage = 84,
            chargeState = BatteryChargeState.CHARGING,
            powerSource = PowerSource.AC,
            temperatureCelsius = 32.0f,
            voltageVolts = 4.18f,
            estimatedWatts = 18.0f
        )
        val testPrefs = MinimalPreferences(
            chargingVibrationEnabled = false,
            chargingSoundEnabled = false
        )

        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            MinimalTheme(preferences = testPrefs) {
                ChargingStudioScreen(
                    telemetry = telemetry,
                    preferences = testPrefs,
                    onUpdatePreferences = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.mainClock.advanceTimeBy(1500L)
        composeTestRule.onNodeWithTag("charging_studio_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("84%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("charging_style_circular").assertIsDisplayed()
        composeTestRule.onNodeWithTag("charging_style_monochrome_matrix").assertIsDisplayed()
    }

    @Test
    fun `settings dashboard renders all core personalization sections`() {
        composeTestRule.setContent {
            MinimalTheme(preferences = MinimalPreferences()) {
                SettingsDashboardScreen(
                    state = LauncherUiState(),
                    cacheStatsProvider = { IconCacheStats(10, 180, 20, 2) },
                    onUpdatePreferences = {},
                    onNavigateDestination = {},
                    onRequestSetDefaultLauncher = {},
                    onUnhideApp = {},
                    onRefreshApps = {},
                    onClearIconCache = {},
                    onClearSearchHistory = {},
                    onClearNotificationHistory = {},
                    onExportBackup = { "{}" },
                    onImportBackup = {},
                    onResetAll = {},
                    onShowMessage = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_section_appearance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_section_home_screen").assertIsDisplayed()
    }
}
