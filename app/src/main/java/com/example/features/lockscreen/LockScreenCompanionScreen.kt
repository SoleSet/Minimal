package com.example.features.lockscreen

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.ClockStyle
import com.example.core.preferences.LockDateLayout
import com.example.core.preferences.MinimalFontChoice
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.WallpaperPreset
import com.example.features.home.MinimalWallpaperLayer
import com.example.features.home.rememberCurrentTimeMillis
import com.example.platform.battery.BatteryTelemetry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenCompanionScreen(
    preferences: MinimalPreferences,
    battery: BatteryTelemetry,
    activeNotificationCount: Int,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var fullScreenAodPreview by remember { mutableStateOf(false) }
    BackHandler {
        if (fullScreenAodPreview) fullScreenAodPreview = false else onBack()
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalMinimalColors.current

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdatePreferences {
                it.copy(
                    wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                    customWallpaperUri = uri.toString()
                )
            }
            onShowMessage("Custom wallpaper selected")
        }
    }

    fun applyWallpaperToSystem(flag: Int, label: String) {
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    val wm = WallpaperManager.getInstance(context)
                    val blackFallback = {
                        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                            eraseColor(AndroidColor.BLACK)
                        }
                    }
                    val bitmap: Bitmap = when (preferences.wallpaperPreset) {
                        WallpaperPreset.OBSIDIAN_GRID ->
                            BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_obsidian_grid_1796552069609)
                                ?: blackFallback()
                        WallpaperPreset.MONOCHROME_WAVE ->
                            BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_monochrome_wave_1796552069499)
                                ?: blackFallback()
                        WallpaperPreset.LUNAR_ECLIPSE ->
                            BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_lunar_eclipse_1796552070873)
                                ?: blackFallback()
                        WallpaperPreset.CUSTOM_PHOTO -> {
                            val uriStr = preferences.customWallpaperUri
                            val decoded = if (!uriStr.isNullOrBlank()) {
                                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                                    BitmapFactory.decodeStream(stream)
                                }
                            } else null
                            decoded ?: blackFallback()
                        }
                        else -> blackFallback()
                    }
                    wm.setBitmap(bitmap, null, true, flag)
                    true
                }.getOrDefault(false)
            }
            onShowMessage(if (success) "Applied to $label" else "Unable to apply wallpaper on this device")
        }
    }

    if (fullScreenAodPreview) {
        FullScreenAodPreviewCanvas(
            preferences = preferences,
            battery = battery,
            activeNotificationCount = activeNotificationCount,
            onExit = { fullScreenAodPreview = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("lockscreen_companion_screen")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("lockscreen_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "LOCK-SCREEN & AOD",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                letterSpacing = 1.5.sp
            )
            IconButton(
                onClick = { fullScreenAodPreview = true },
                modifier = Modifier.testTag("aod_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fullscreen,
                    contentDescription = "Full-Screen AOD Preview",
                    tint = extended.signalAccent
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Live Miniature Lock-Screen & AOD Preview Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, extended.hairline, RoundedCornerShape(24.dp))
                    .clickable { fullScreenAodPreview = true }
                    .testTag("lockscreen_preview_card")
            ) {
                MinimalWallpaperLayer(preferences = preferences)
                LockScreenClockContent(
                    preferences = preferences,
                    battery = battery,
                    activeNotificationCount = activeNotificationCount,
                    isAodMode = false,
                    modifier = Modifier.fillMaxSize().padding(24.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, Color(0xFF33333A), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "TAP FOR AOD PREVIEW",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Apply Wallpaper Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { applyWallpaperToSystem(WallpaperManager.FLAG_LOCK, "Lock Screen") },
                    modifier = Modifier.weight(1f).testTag("apply_lock_wallpaper_btn")
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Set Lock Screen")
                }
                OutlinedButton(
                    onClick = {
                        applyWallpaperToSystem(
                            WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM,
                            "Home & Lock Screen"
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Set Both")
                }
            }

            // Wallpaper Preset Selector
            SectionLabel("WALLPAPER CANVAS")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    WallpaperPreset.PURE_BLACK,
                    WallpaperPreset.OBSIDIAN_GRID,
                    WallpaperPreset.MONOCHROME_WAVE,
                    WallpaperPreset.LUNAR_ECLIPSE
                ).forEach { preset ->
                    OptionChip(
                        label = preset.displayName,
                        selected = preferences.wallpaperPreset == preset,
                        onClick = { onUpdatePreferences { it.copy(wallpaperPreset = preset) } }
                    )
                }
                OptionChip(
                    label = "Pick Photo",
                    selected = preferences.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO,
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }

            // Clock Style
            SectionLabel("LOCK CLOCK DESIGN")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockStyle.entries.forEach { style ->
                    OptionChip(
                        label = style.displayName,
                        selected = preferences.lockClockStyle == style,
                        onClick = { onUpdatePreferences { it.copy(lockClockStyle = style) } }
                    )
                }
            }

            // Clock Typography
            SectionLabel("CLOCK TYPOGRAPHY")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MinimalFontChoice.entries.forEach { font ->
                    OptionChip(
                        label = font.displayName,
                        selected = preferences.clockFont == font,
                        onClick = { onUpdatePreferences { it.copy(clockFont = font) } }
                    )
                }
            }

            // Date & Time Layout
            SectionLabel("DATE LAYOUT")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LockDateLayout.entries.forEach { layout ->
                    OptionChip(
                        label = layout.displayName,
                        selected = preferences.lockDateLayout == layout,
                        onClick = { onUpdatePreferences { it.copy(lockDateLayout = layout) } }
                    )
                }
            }

            // AOD & Indicator Toggles
            SectionLabel("INDICATORS & AMOLED SAFETY")
            CompanionToggle("Battery Indicator", preferences.lockShowBattery) { v ->
                onUpdatePreferences { it.copy(lockShowBattery = v) }
            }
            CompanionToggle("Notification Indicator Dots", preferences.lockShowNotificationIcons) { v ->
                onUpdatePreferences { it.copy(lockShowNotificationIcons = v) }
            }
            CompanionToggle("AMOLED Burn-In Pixel Shift (AOD Preview)", preferences.aodBurnInShiftEnabled) { v ->
                onUpdatePreferences { it.copy(aodBurnInShiftEnabled = v) }
            }

            Column {
                Text(
                    text = "AOD Preview Luminance (${(preferences.aodBrightnessLevel * 100).toInt()}%)",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = preferences.aodBrightnessLevel,
                    onValueChange = { v -> onUpdatePreferences { it.copy(aodBrightnessLevel = v) } },
                    valueRange = 0.35f..1.0f
                )
            }

            // Platform Security & Capability Note
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .border(0.5.dp, extended.hairline, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    tint = extended.signalAccent,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Android Security & Nothing OS Compatibility",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "MINIMAL applies curated or custom wallpapers natively via WallpaperManager and provides a full-screen AMOLED AOD preview. Android does not permit third-party apps to replace the secure system lock screen or hardware AOD firmware—keeping your fingerprint sensor, biometrics, and encryption untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun FullScreenAodPreviewCanvas(
    preferences: MinimalPreferences,
    battery: BatteryTelemetry,
    activeNotificationCount: Int,
    onExit: () -> Unit
) {
    var shiftX by remember { mutableStateOf(0) }
    var shiftY by remember { mutableStateOf(0) }

    LaunchedEffect(preferences.aodBurnInShiftEnabled) {
        if (!preferences.aodBurnInShiftEnabled) {
            shiftX = 0
            shiftY = 0
            return@LaunchedEffect
        }
        val offsets = listOf(0 to 0, 8 to 4, -6 to 8, -8 to -4, 6 to -6)
        var step = 0
        while (true) {
            val pair = offsets[step % offsets.size]
            shiftX = pair.first
            shiftY = pair.second
            step++
            delay(8000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClick = onExit)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("aod_fullscreen_canvas")
    ) {
        LockScreenClockContent(
            preferences = preferences,
            battery = battery,
            activeNotificationCount = activeNotificationCount,
            isAodMode = true,
            modifier = Modifier
                .fillMaxSize()
                .alpha(preferences.aodBrightnessLevel)
                .offset { IntOffset(shiftX, shiftY) }
                .padding(32.dp)
        )

        Text(
            text = "TAP ANYWHERE TO EXIT AOD PREVIEW",
            fontFamily = LocalMinimalColors.current.monoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF45454C),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
private fun LockScreenClockContent(
    preferences: MinimalPreferences,
    battery: BatteryTelemetry,
    activeNotificationCount: Int,
    isAodMode: Boolean,
    modifier: Modifier = Modifier
) {
    val extended = LocalMinimalColors.current
    val nowMs = rememberCurrentTimeMillis(tickEverySecond = false)
    val dateObj = remember(nowMs) { Date(nowMs) }
    val timeText = remember(nowMs, preferences.use24HourClock) {
        SimpleDateFormat(if (preferences.use24HourClock) "HH:mm" else "h:mm", Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(dateObj).uppercase(Locale.getDefault())
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (isAodMode) Arrangement.Center else Arrangement.SpaceBetween,
        modifier = modifier
    ) {
        if (!isAodMode) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Locked",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (preferences.lockDateLayout == LockDateLayout.ABOVE_CLOCK) {
                Text(
                    text = dateText,
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = Color(0xFFA1A1AA)
                )
                Spacer(Modifier.height(6.dp))
            } else if (preferences.lockDateLayout == LockDateLayout.COMPACT_PILL) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(0.5.dp, Color(0xFF33333A), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = dateText,
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD4D4D8)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Text(
                text = timeText,
                fontFamily = if (preferences.lockClockStyle == ClockStyle.MONO_MATRIX) extended.monoFontFamily else extended.clockFontFamily,
                fontSize = if (isAodMode) 76.sp else 58.sp,
                fontWeight = when (preferences.lockClockStyle) {
                    ClockStyle.BOLD_MINIMAL -> FontWeight.Bold
                    ClockStyle.EDITORIAL_SPLIT -> FontWeight.Light
                    else -> FontWeight.Normal
                },
                letterSpacing = (-2).sp,
                color = Color.White
            )

            if (preferences.lockDateLayout == LockDateLayout.BELOW_CLOCK) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = dateText,
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    color = Color(0xFFA1A1AA)
                )
            }
        }

        Spacer(Modifier.height(if (isAodMode) 36.dp else 10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (preferences.lockShowBattery) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (battery.isPluggedIn) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            tint = extended.signalAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "${battery.percentage}%",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD4D4D8)
                    )
                }
            }
            if (preferences.lockShowNotificationIcons) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = null,
                        tint = Color(0xFFA1A1AA),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (activeNotificationCount > 0) "$activeNotificationCount" else "Calm",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA1A1AA)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = LocalMinimalColors.current.monoFontFamily,
        style = MaterialTheme.typography.labelSmall,
        color = LocalMinimalColors.current.mutedText
    )
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val extended = LocalMinimalColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CompanionToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
