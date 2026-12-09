package com.example.features.home

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.design.LocalMinimalColors
import com.example.core.design.MinimalCustomIconBadge
import com.example.core.design.MinimalCustomIconCatalog
import com.example.core.preferences.ClockStyle
import com.example.core.preferences.IconShapeOption
import com.example.core.preferences.IconStyleMode
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.NotificationBadgeStyle
import com.example.core.preferences.WallpaperPreset
import com.example.platform.battery.BatteryTelemetry
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlinx.coroutines.delay

@Composable
fun MinimalWallpaperLayer(
    preferences: MinimalPreferences,
    modifier: Modifier = Modifier
) {
    val bgColor = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxSize()) {
        when (preferences.wallpaperPreset) {
            WallpaperPreset.PURE_BLACK -> {
                Box(Modifier.fillMaxSize().background(bgColor))
            }
            WallpaperPreset.OBSIDIAN_GRID -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_obsidian_grid_1796552069609),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha)))
            }
            WallpaperPreset.MONOCHROME_WAVE -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_monochrome_wave_1796552069499),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha)))
            }
            WallpaperPreset.LUNAR_ECLIPSE -> {
                Image(
                    painter = painterResource(id = R.drawable.img_wallpaper_lunar_eclipse_1796552070873),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha)))
            }
            WallpaperPreset.SYSTEM_LIVE -> {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha * 0.6f)))
            }
            WallpaperPreset.CUSTOM_PHOTO -> {
                if (!preferences.customWallpaperUri.isNullOrBlank()) {
                    AsyncImage(
                        model = Uri.parse(preferences.customWallpaperUri),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = preferences.wallpaperDimAlpha)))
                } else {
                    Box(Modifier.fillMaxSize().background(bgColor))
                }
            }
        }
    }
}

@Composable
fun rememberCurrentTimeMillis(tickEverySecond: Boolean): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tickEverySecond) {
        while (true) {
            now = System.currentTimeMillis()
            val delayMs = if (tickEverySecond) {
                1000L - (now % 1000L)
            } else {
                60_000L - (now % 60_000L)
            }
            delay(delayMs.coerceAtLeast(250L))
        }
    }
    return now
}

@Composable
fun MinimalClockHeader(
    preferences: MinimalPreferences,
    battery: BatteryTelemetry,
    onBatteryClick: () -> Unit,
    modifier: Modifier = Modifier,
    overrideClockStyle: ClockStyle? = null,
    onClockClick: () -> Unit = {},
    onDateClick: () -> Unit = {}
) {
    val extended = LocalMinimalColors.current
    val style = overrideClockStyle ?: preferences.clockStyle
    val nowMs = rememberCurrentTimeMillis(tickEverySecond = preferences.showClockSeconds)
    val dateObj = remember(nowMs) { Date(nowMs) }

    val timePattern = when {
        preferences.use24HourClock && preferences.showClockSeconds -> "HH:mm:ss"
        preferences.use24HourClock -> "HH:mm"
        preferences.showClockSeconds -> "h:mm:ss"
        else -> "h:mm"
    }
    val hourPattern = if (preferences.use24HourClock) "HH" else "h"
    val timeText = remember(nowMs, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(dateObj)
    }
    val hourText = remember(nowMs, hourPattern) {
        SimpleDateFormat(hourPattern, Locale.getDefault()).format(dateObj)
    }
    val minuteText = remember(nowMs) {
        SimpleDateFormat("mm", Locale.getDefault()).format(dateObj)
    }
    val dayDateText = remember(nowMs) {
        SimpleDateFormat("EEEE · MMM d", Locale.getDefault()).format(dateObj).uppercase(Locale.getDefault())
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_clock_header")
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClockClick)
                .testTag("home_clock_tap_target")
        ) {
            when (style) {
                ClockStyle.EDITORIAL_SPLIT -> {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = hourText,
                            fontFamily = extended.clockFontFamily,
                            fontSize = (58f * preferences.fontScale).sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = (60f * preferences.fontScale).sp
                        )
                        Text(
                            text = ":",
                            fontFamily = extended.clockFontFamily,
                            fontSize = (48f * preferences.fontScale).sp,
                            fontWeight = FontWeight.Light,
                            color = extended.signalAccent,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = minuteText,
                            fontFamily = extended.clockFontFamily,
                            fontSize = (58f * preferences.fontScale).sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-2).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = (60f * preferences.fontScale).sp
                        )
                        if (preferences.showClockSeconds) {
                            val secText = SimpleDateFormat("ss", Locale.getDefault()).format(dateObj)
                            Text(
                                text = secText,
                                fontFamily = extended.monoFontFamily,
                                fontSize = (18f * preferences.fontScale).sp,
                                color = extended.mutedText,
                                modifier = Modifier.padding(start = 6.dp, bottom = 10.dp)
                            )
                        }
                    }
                }
                ClockStyle.MONO_MATRIX -> {
                    Text(
                        text = timeText,
                        fontFamily = extended.monoFontFamily,
                        fontSize = (46f * preferences.fontScale).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 2.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                ClockStyle.BOLD_MINIMAL -> {
                    Text(
                        text = timeText,
                        fontFamily = extended.clockFontFamily,
                        fontSize = (62f * preferences.fontScale).sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-2.5).sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = (64f * preferences.fontScale).sp
                    )
                }
                ClockStyle.COMPACT_INLINE -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = timeText,
                            fontFamily = extended.clockFontFamily,
                            fontSize = (34f * preferences.fontScale).sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(extended.signalAccent)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (preferences.showDateOnHome) {
                Text(
                    text = dayDateText,
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                    color = extended.mutedText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onDateClick)
                        .padding(vertical = 2.dp)
                        .testTag("home_date_tap_target")
                )
            }

            if (preferences.showBatteryPillOnHome) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                        .clickable(onClick = onBatteryClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("home_battery_pill")
                ) {
                    if (battery.isPluggedIn) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = "Charging",
                            tint = extended.signalAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "${battery.percentage}%",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun MinimalAppIcon(
    app: InstalledApp,
    iconShape: IconShapeOption,
    iconSize: Dp,
    monochrome: Boolean,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    modifier: Modifier = Modifier,
    iconStyleMode: IconStyleMode = IconStyleMode.MINIMAL_CUSTOM,
    hasExternalIconPack: Boolean = false
) {
    if (iconShape == IconShapeOption.NONE) return

    val shape: Shape = when (iconShape) {
        IconShapeOption.CIRCLE -> CircleShape
        IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(8.dp)
        IconShapeOption.SQUIRCLE -> RoundedCornerShape(12.dp)
        IconShapeOption.NONE -> CircleShape
    }

    val customKey = app.customIconKey
    val useBuiltInMinimalCustom = when {
        customKey == MinimalCustomIconCatalog.KEY_SYSTEM -> false
        customKey != null -> true
        !hasExternalIconPack && iconStyleMode == IconStyleMode.MINIMAL_CUSTOM -> true
        else -> false
    }

    if (useBuiltInMinimalCustom) {
        val glyph = remember(customKey, app.packageName, app.displayLabel) {
            when (customKey) {
                MinimalCustomIconCatalog.KEY_MONOGRAM -> null
                null -> MinimalCustomIconCatalog.resolveAutoGlyph(app)
                else -> MinimalCustomIconCatalog.findById(customKey)
            }
        }
        MinimalCustomIconBadge(
            appLabel = app.displayLabel,
            glyph = glyph,
            shape = shape,
            iconSize = iconSize,
            modifier = modifier
        )
        return
    }

    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.componentKey) {
        value = loadIcon(app)
    }

    val applyDesaturate = !hasExternalIconPack &&
        (iconStyleMode == IconStyleMode.SYSTEM_MONOCHROME || (monochrome && iconStyleMode != IconStyleMode.SYSTEM_ORIGINAL))
    val colorFilter = remember(applyDesaturate) {
        if (applyDesaturate) {
            val matrix = ColorMatrix().apply { setToSaturation(0f) }
            ColorFilter.colorMatrix(matrix)
        } else null
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(iconSize)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = app.displayLabel,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.displayLabel.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun NotificationBadgePill(
    count: Int,
    style: NotificationBadgeStyle,
    modifier: Modifier = Modifier
) {
    if (count <= 0 || style == NotificationBadgeStyle.OFF) return
    val extended = LocalMinimalColors.current

    when (style) {
        NotificationBadgeStyle.MINIMAL_DOT -> {
            Box(
                modifier = modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(extended.signalAccent)
            )
        }
        NotificationBadgeStyle.COUNT -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .clip(RoundedCornerShape(50))
                    .background(extended.signalAccent)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (count > 99) "99+" else count.toString(),
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
        NotificationBadgeStyle.OFF -> Unit
    }
}

/**
 * Focused Niagara-style center stage shown ONLY while the user is holding a letter (A–Z)
 * on the side alphabet rail. Everything else hides cleanly so only the active letter's
 * applications appear centered in the middle of the screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CenteredLetterScrubStage(
    letter: Char,
    apps: List<InstalledApp>,
    preferences: MinimalPreferences,
    badgeCounts: Map<String, Int>,
    loadIcon: suspend (InstalledApp) -> ImageBitmap?,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMinimalColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(start = 28.dp, end = 64.dp)
            .testTag("centered_letter_scrub_stage")
    ) {
        if (letter == '#') {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Home,
                    contentDescription = "Home",
                    tint = extended.signalAccent,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "HOME",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 3.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(start = 4.dp, bottom = 14.dp)
                ) {
                    Text(
                        text = letter.toString(),
                        fontFamily = extended.clockFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Light,
                        color = extended.signalAccent
                    )
                    Text(
                        text = if (apps.isEmpty()) "EMPTY" else "${apps.size}",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        color = extended.mutedText
                    )
                }

                if (apps.isEmpty()) {
                    Text(
                        text = "No apps under $letter",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.mutedText,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                    ) {
                        items(apps, key = { "scrub_${it.componentKey}" }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .combinedClickable(
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onLongPressApp(app) }
                                    )
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                MinimalAppIcon(
                                    app = app,
                                    iconShape = preferences.iconShape,
                                    iconSize = preferences.iconSizeDp.dp,
                                    monochrome = preferences.monochromeIconTint,
                                    loadIcon = loadIcon,
                                    iconStyleMode = preferences.iconStyleMode,
                                    hasExternalIconPack = preferences.selectedIconPackPackage != null
                                )
                                Text(
                                    text = app.displayLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                NotificationBadgePill(
                                    count = badgeCounts[app.packageName] ?: 0,
                                    style = preferences.notificationBadgeStyle
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ALPHABET_INDEX = listOf('#') + ('A'..'Z').toList()

@Composable
fun AlphabetWaveRail(
    availableLetters: Set<Char>,
    hapticsEnabled: Boolean,
    onLetterSelected: (Char) -> Unit,
    onLetterCommit: ((Char) -> Unit)? = null,
    onScrubChanged: ((Boolean, Char?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = LocalMinimalColors.current
    val view = LocalView.current
    val density = LocalDensity.current

    var railHeightPx by remember { mutableStateOf(1f) }
    var isTouching by remember { mutableStateOf(false) }
    var rawTouchY by remember { mutableStateOf(0f) }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    // Fluid spring physics: liquid swell amplitude & zero-jitter thumb tracking
    val waveStrength by animateFloatAsState(
        targetValue = if (isTouching) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 380f
        ),
        label = "liquid_wave_strength"
    )
    val smoothTouchY by animateFloatAsState(
        targetValue = rawTouchY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 950f
        ),
        label = "liquid_touch_y"
    )

    val verticalPaddingPx = with(density) { 20.dp.toPx() }
    val usableHeight = (railHeightPx - verticalPaddingPx * 2f).coerceAtLeast(1f)
    val smoothIndex = (((smoothTouchY - verticalPaddingPx) / usableHeight) * (ALPHABET_INDEX.size - 1))
        .coerceIn(0f, (ALPHABET_INDEX.size - 1).toFloat())

    fun indexForY(y: Float): Int {
        val normalized = ((y - verticalPaddingPx) / usableHeight).coerceIn(0f, 1f)
        return (normalized * (ALPHABET_INDEX.size - 1)).toInt().coerceIn(0, ALPHABET_INDEX.lastIndex)
    }

    val maxWaveDisplacementPx = with(density) { 40.dp.toPx() }
    val bubbleSizePx = with(density) { 58.dp.toPx() }
    val baseTextColor = MaterialTheme.colorScheme.onBackground

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = modifier.width(126.dp)
    ) {
        // Floating liquid droplet indicator tracking finger smoothly along Y
        if (waveStrength > 0.02f && activeLetter != null) {
            val bubbleY = (smoothTouchY - bubbleSizePx / 2f)
                .coerceIn(0f, (railHeightPx - bubbleSizePx).coerceAtLeast(0f))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp)
                    .size(58.dp)
                    .graphicsLayer {
                        translationY = bubbleY
                        scaleX = 0.55f + 0.45f * waveStrength
                        scaleY = 0.55f + 0.45f * waveStrength
                        alpha = waveStrength
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(1.5.dp, extended.signalAccent.copy(alpha = 0.7f), CircleShape)
            ) {
                if (activeLetter == '#') {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "#",
                            fontFamily = extended.clockFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "HOME",
                            fontFamily = extended.monoFontFamily,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    Text(
                        text = activeLetter.toString(),
                        fontFamily = extended.clockFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Right-edge touch strip with GPU-accelerated Gaussian liquid wave distortion
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(42.dp)
                .fillMaxHeight()
                .onSizeChanged { railHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(hapticsEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isTouching = true
                        rawTouchY = down.position.y
                        var currentLetter = ALPHABET_INDEX[indexForY(down.position.y)]
                        activeLetter = currentLetter
                        if (hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        onLetterSelected(currentLetter)
                        onScrubChanged?.invoke(true, currentLetter)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            rawTouchY = change.position.y
                            val nextLetter = ALPHABET_INDEX[indexForY(change.position.y)]
                            if (nextLetter != currentLetter) {
                                currentLetter = nextLetter
                                activeLetter = nextLetter
                                if (hapticsEnabled) {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                onLetterSelected(nextLetter)
                                onScrubChanged?.invoke(true, nextLetter)
                            }
                        }
                        isTouching = false
                        onScrubChanged?.invoke(false, null)
                        onLetterCommit?.invoke(currentLetter)
                    }
                }
                .padding(vertical = 20.dp)
                .testTag("alphabet_wave_rail")
        ) {
            ALPHABET_INDEX.forEachIndexed { index, letter ->
                // '#' is always active as the Home anchor
                val isAvailable = letter == '#' || availableLetters.isEmpty() || availableLetters.contains(letter)
                val distSlots = abs(index - smoothIndex)
                val gaussian = exp(-(distSlots * distSlots) / (2f * 2.45f * 2.45f))
                val wave = gaussian * waveStrength
                val isCrest = isTouching && activeLetter == letter

                val restingColor = when {
                    letter == '#' -> extended.signalAccent.copy(alpha = 0.85f)
                    isAvailable -> baseTextColor.copy(alpha = 0.68f)
                    else -> baseTextColor.copy(alpha = 0.22f)
                }
                val targetColor = if (isCrest) {
                    extended.signalAccent
                } else {
                    lerp(restingColor, baseTextColor, wave.coerceIn(0f, 1f))
                }

                Text(
                    text = letter.toString(),
                    fontFamily = extended.monoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = if (wave > 0.55f || letter == '#') FontWeight.Bold else FontWeight.Medium,
                    color = targetColor,
                    modifier = Modifier.graphicsLayer {
                        translationX = -wave * maxWaveDisplacementPx
                        val scale = 1f + wave * 0.85f
                        scaleX = scale
                        scaleY = scale
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppContextMenuSheet(
    app: InstalledApp,
    shortcuts: List<AppShortcutItem>,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: (String?) -> Unit,
    onToggleHidden: () -> Unit,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onMoveFavoriteUp: (() -> Unit)? = null,
    onMoveFavoriteDown: (() -> Unit)? = null,
    onSetCustomIcon: ((String?) -> Unit)? = null,
    onTogglePrivateVault: (() -> Unit)? = null,
    showFavoriteAndHide: Boolean = true
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var renameText by remember(app.componentKey) { mutableStateOf(app.displayLabel) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = LocalMinimalColors.current.mutedText
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = LocalMinimalColors.current.hairline)

            if (shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "APP SHORTCUTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalMinimalColors.current.mutedText,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                shortcuts.forEach { shortcut ->
                    ContextMenuActionRow(
                        icon = Icons.AutoMirrored.Outlined.Shortcut,
                        label = shortcut.shortLabel,
                        onClick = {
                            onLaunchShortcut(shortcut)
                            onDismiss()
                        }
                    )
                }
                HorizontalDivider(
                    color = LocalMinimalColors.current.hairline,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            if (showFavoriteAndHide) {
                ContextMenuActionRow(
                    icon = Icons.Outlined.PushPin,
                    label = if (app.isFavorite) "Unpin from Home" else "Pin to Home Favorites",
                    onClick = {
                        onToggleFavorite()
                        onDismiss()
                    }
                )
                if (app.isFavorite && onMoveFavoriteUp != null && onMoveFavoriteDown != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    onMoveFavoriteUp()
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move Up", modifier = Modifier.size(16.dp))
                            Text("Move Up", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    onMoveFavoriteDown()
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move Down", modifier = Modifier.size(16.dp))
                            Text("Move Down", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            if (onTogglePrivateVault != null) {
                ContextMenuActionRow(
                    icon = Icons.Outlined.Lock,
                    label = if (app.isInPrivateVault) "Remove from Private Vault" else "Move to Private Vault",
                    onClick = {
                        onTogglePrivateVault()
                        onDismiss()
                    }
                )
            }
            if (onSetCustomIcon != null) {
                ContextMenuActionRow(
                    icon = Icons.Outlined.GridView,
                    label = "Custom icon",
                    onClick = { showIconPicker = true }
                )
            }
            ContextMenuActionRow(
                icon = Icons.Outlined.Edit,
                label = "Rename application",
                onClick = { showRenameDialog = true }
            )
            if (showFavoriteAndHide) {
                ContextMenuActionRow(
                    icon = Icons.Outlined.VisibilityOff,
                    label = if (app.isHidden) "Unhide application" else "Hide from app list",
                    onClick = {
                        onToggleHidden()
                        onDismiss()
                    }
                )
            }
            ContextMenuActionRow(
                icon = Icons.Outlined.Info,
                label = "App info",
                onClick = {
                    onOpenAppInfo()
                    onDismiss()
                }
            )
            ContextMenuActionRow(
                icon = Icons.Outlined.DeleteOutline,
                label = "Uninstall",
                tint = MaterialTheme.colorScheme.error,
                onClick = {
                    onUninstall()
                    onDismiss()
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showIconPicker && onSetCustomIcon != null) {
        val extended = LocalMinimalColors.current
        ModalBottomSheet(
            onDismissRequest = { showIconPicker = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "CUSTOM ICON · ${app.displayLabel.uppercase()}",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.mutedText
                )
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        null to "Auto Match",
                        MinimalCustomIconCatalog.KEY_MONOGRAM to "Letter Badge",
                        MinimalCustomIconCatalog.KEY_SYSTEM to "System Icon"
                    ).forEach { (key, label) ->
                        val active = app.customIconKey == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    onSetCustomIcon(key)
                                    showIconPicker = false
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = extended.hairline)
                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(MinimalCustomIconCatalog.glyphs, key = { it.id }) { glyph ->
                        val selected = app.customIconKey == glyph.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) extended.signalAccent.copy(alpha = 0.14f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) extended.signalAccent else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSetCustomIcon(glyph.id)
                                    showIconPicker = false
                                    onDismiss()
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            MinimalCustomIconBadge(
                                appLabel = app.displayLabel,
                                glyph = glyph,
                                shape = CircleShape,
                                iconSize = 40.dp
                            )
                            Text(
                                text = glyph.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) extended.signalAccent else extended.mutedText,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename App") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Custom label") },
                    placeholder = { Text(app.originalLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(renameText)
                        showRenameDialog = false
                        onDismiss()
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onRename(null)
                            showRenameDialog = false
                            onDismiss()
                        }
                    ) { Text("Reset") }
                    TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun ContextMenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
