package com.example.features.home

import android.net.Uri
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.platform.LocalContext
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
import com.example.core.design.CustomIconMakerSpec
import com.example.core.design.LocalMinimalColors
import com.example.core.design.MinimalCustomIconBadge
import com.example.core.design.MinimalCustomIconCatalog
import com.example.core.design.MinimalIconStudioSheet
import com.example.core.preferences.ClockStyle
import com.example.core.preferences.IconShapeOption
import com.example.core.preferences.IconStyleMode
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.NotificationBadgeStyle
import com.example.core.preferences.WallpaperPreset
import com.example.platform.battery.BatteryTelemetry
import com.example.platform.packages.AppShortcutItem
import com.example.platform.packages.InstalledApp
import com.example.platform.packages.MinimalIconStorage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

@Composable
fun MinimalWallpaperLayer(
    preferences: MinimalPreferences,
    modifier: Modifier = Modifier,
    extraDimAlpha: Float = 0f,
    animateLiveWallpapers: Boolean = true
) {
    val bgColor = MaterialTheme.colorScheme.background
    val extended = LocalMinimalColors.current
    val dimAlpha = (preferences.wallpaperDimAlpha + extraDimAlpha).coerceIn(0f, 0.92f)
    val shouldAnimate = animateLiveWallpapers && !preferences.batteryConsciousMode

    Crossfade(
        targetState = Pair(preferences.wallpaperPreset, preferences.customWallpaperUri),
        animationSpec = tween(durationMillis = if (preferences.batteryConsciousMode) 0 else 420),
        label = "minimal_wallpaper_crossfade",
        modifier = modifier.fillMaxSize()
    ) { (preset, customUri) ->
        Box(modifier = Modifier.fillMaxSize()) {
            when (preset) {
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
                    WallpaperReadabilityScrim(dimAlpha = dimAlpha)
                }
                WallpaperPreset.MONOCHROME_WAVE -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_monochrome_wave_1796552069499),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    WallpaperReadabilityScrim(dimAlpha = dimAlpha)
                }
                WallpaperPreset.LUNAR_ECLIPSE -> {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallpaper_lunar_eclipse_1796552070873),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    WallpaperReadabilityScrim(dimAlpha = dimAlpha)
                }
                WallpaperPreset.KINETIC_MATRIX -> {
                    KineticMatrixWallpaperCanvas(
                        accent = extended.signalAccent,
                        animate = shouldAnimate,
                        modifier = Modifier.fillMaxSize()
                    )
                    WallpaperReadabilityScrim(dimAlpha = dimAlpha * 0.7f)
                }
                WallpaperPreset.LIQUID_AURORA -> {
                    LiquidAuroraWallpaperCanvas(
                        accent = extended.signalAccent,
                        animate = shouldAnimate,
                        modifier = Modifier.fillMaxSize()
                    )
                    WallpaperReadabilityScrim(dimAlpha = dimAlpha * 0.65f)
                }
                WallpaperPreset.SYSTEM_LIVE -> {
                    // Transparent window shows Android's native System / Live Wallpaper beneath
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = (dimAlpha * 0.65f).coerceIn(0f, 0.7f)))
                    )
                }
                WallpaperPreset.CUSTOM_PHOTO -> {
                    if (!customUri.isNullOrBlank()) {
                        val parsedUri = remember(customUri) { Uri.parse(customUri) }
                        val imageModel: Any = remember(customUri) {
                            if (parsedUri.scheme == "file" && parsedUri.path != null) {
                                File(parsedUri.path!!)
                            } else {
                                parsedUri
                            }
                        }
                        AsyncImage(
                            model = imageModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        WallpaperReadabilityScrim(dimAlpha = dimAlpha)
                    } else {
                        Box(Modifier.fillMaxSize().background(bgColor))
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperReadabilityScrim(dimAlpha: Float) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = (dimAlpha + 0.14f).coerceIn(0f, 0.92f)),
                        Color.Black.copy(alpha = (dimAlpha * 0.82f).coerceIn(0f, 0.88f)),
                        Color.Black.copy(alpha = (dimAlpha + 0.18f).coerceIn(0f, 0.94f))
                    )
                )
            )
    )
}

@Composable
private fun KineticMatrixWallpaperCanvas(
    accent: Color,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "kinetic_matrix_wallpaper")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "matrix_phase"
        )
        value
    } else 0.7f

    Canvas(modifier = modifier.background(Color.Black)) {
        val orbX = size.width * (0.58f + 0.24f * cos(phase.toDouble()).toFloat())
        val orbY = size.height * (0.30f + 0.14f * sin(phase.toDouble() * 0.8).toFloat())
        val orbRadius = size.minDimension * 0.92f

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.26f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(orbX, orbY),
                radius = orbRadius
            )
        )

        val spacing = 18.dp.toPx()
        val cols = (size.width / spacing).toInt()
        val rows = (size.height / spacing).toInt()
        for (r in 0..rows) {
            val y = r * spacing + spacing * 0.5f
            for (c in 0..cols) {
                val x = c * spacing + spacing * 0.5f
                val dx = (x - orbX) / size.minDimension
                val dy = (y - orbY) / size.minDimension
                val dist = sqrt(dx * dx + dy * dy)
                val wave = 0.5f + 0.5f * sin(dist * 7.5f - phase * 1.4f)
                val falloff = (1f - dist * 1.15f).coerceIn(0.05f, 1f)
                val dotAlpha = (0.06f + falloff * (0.16f + 0.22f * wave)).coerceIn(0.05f, 0.58f)
                val isAccentDot = dist < 0.32f && (r + c) % 4 == 0
                val radius = (1.1.dp.toPx() + falloff * wave * 1.35.dp.toPx())
                drawCircle(
                    color = if (isAccentDot) accent.copy(alpha = (dotAlpha * 1.55f).coerceAtMost(0.85f))
                    else Color.White.copy(alpha = dotAlpha),
                    radius = radius,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
private fun LiquidAuroraWallpaperCanvas(
    accent: Color,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "liquid_aurora_wallpaper")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
        value
    } else 1.1f

    Canvas(modifier = modifier.background(Color(0xFF030305))) {
        val c1 = Offset(
            x = size.width * (0.24f + 0.22f * sin(phase.toDouble()).toFloat()),
            y = size.height * (0.22f + 0.12f * cos(phase.toDouble() * 0.7).toFloat())
        )
        val c2 = Offset(
            x = size.width * (0.78f + 0.18f * cos(phase.toDouble() * 0.9).toFloat()),
            y = size.height * (0.68f + 0.14f * sin(phase.toDouble() * 0.6).toFloat())
        )
        val c3 = Offset(
            x = size.width * (0.48f + 0.20f * sin(phase.toDouble() * 1.1 + 1.8).toFloat()),
            y = size.height * (0.46f + 0.16f * cos(phase.toDouble() * 0.8 + 1.1).toFloat())
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.34f),
                    accent.copy(alpha = 0.09f),
                    Color.Transparent
                ),
                center = c1,
                radius = size.minDimension * 0.95f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE4E4EE).copy(alpha = 0.22f),
                    Color(0xFF686878).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = c2,
                radius = size.minDimension * 1.05f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.13f),
                    Color.Transparent
                ),
                center = c3,
                radius = size.minDimension * 0.72f
            )
        )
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

    val context = LocalContext.current
    val extended = LocalMinimalColors.current
    val shape: Shape = when (iconShape) {
        IconShapeOption.CIRCLE -> CircleShape
        IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(8.dp)
        IconShapeOption.SQUIRCLE -> RoundedCornerShape(12.dp)
        IconShapeOption.NONE -> CircleShape
    }

    val customKey = app.customIconKey

    // 1. Custom Gallery Photo Icon ("photo:<path>" or "photo_mono:<path>")
    if (customKey != null && (customKey.startsWith(MinimalCustomIconCatalog.PHOTO_PREFIX) ||
            customKey.startsWith(MinimalCustomIconCatalog.PHOTO_MONO_PREFIX))
    ) {
        val isMono = customKey.startsWith(MinimalCustomIconCatalog.PHOTO_MONO_PREFIX)
        val path = if (isMono) {
            customKey.removePrefix(MinimalCustomIconCatalog.PHOTO_MONO_PREFIX)
        } else {
            customKey.removePrefix(MinimalCustomIconCatalog.PHOTO_PREFIX)
        }
        val file = remember(path) { File(path) }
        val photoColorFilter = remember(isMono) {
            if (isMono) {
                val matrix = ColorMatrix().apply { setToSaturation(0f) }
                ColorFilter.colorMatrix(matrix)
            } else null
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(iconSize)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(0.85.dp, extended.hairline, shape)
        ) {
            AsyncImage(
                model = file,
                contentDescription = app.displayLabel,
                contentScale = ContentScale.Crop,
                colorFilter = photoColorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    // 2. Custom Icon Maker Spec ("maker:glyph=...|text=...|frame=...|color=...")
    val makerSpec = remember(customKey) { CustomIconMakerSpec.parse(customKey) }
    if (makerSpec != null) {
        val makerGlyph = remember(makerSpec.glyphId) {
            MinimalCustomIconCatalog.findById(makerSpec.glyphId)
        }
        MinimalCustomIconBadge(
            appLabel = app.displayLabel,
            glyph = makerGlyph,
            shape = shape,
            iconSize = iconSize,
            frameStyle = makerSpec.frameStyle,
            accentOverride = makerSpec.accent,
            customBadgeText = makerSpec.customText.takeIf { it.isNotBlank() },
            modifier = modifier
        )
        return
    }

    // 3. Explicit Adaptive Monochrome OR global Auto Minimal mode
    val useAdaptiveMonoTile = customKey == MinimalCustomIconCatalog.KEY_ADAPTIVE_MONO ||
        (customKey == null && !hasExternalIconPack && iconStyleMode == IconStyleMode.ADAPTIVE_MONO)
    if (useAdaptiveMonoTile) {
        val adaptiveLayer by produceState<ImageBitmap?>(initialValue = null, key1 = "am|${app.componentKey}") {
            value = MinimalIconStorage.loadAdaptiveMonochromeLayer(
                context = context,
                app = app,
                allowForegroundFallback = true
            )
        }
        if (adaptiveLayer != null) {
            val monoFilter = remember {
                val matrix = ColorMatrix().apply { setToSaturation(0f) }
                ColorFilter.colorMatrix(matrix)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .border(0.85.dp, extended.hairline, shape)
            ) {
                Image(
                    bitmap = adaptiveLayer!!,
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Fit,
                    colorFilter = monoFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(iconSize * 0.14f)
                )
            }
        } else {
            MinimalCustomIconBadge(
                appLabel = app.displayLabel,
                glyph = MinimalCustomIconCatalog.resolveAutoGlyph(app),
                shape = shape,
                iconSize = iconSize,
                modifier = modifier
            )
        }
        return
    }

    // 4. Built-in MINIMAL Custom Icon Engine (bespoke game/app icons + Android 13+ monochrome logo fallback + smart monogram)
    val useBuiltInMinimalCustom = when {
        customKey == MinimalCustomIconCatalog.KEY_SYSTEM -> false
        customKey != null -> true
        !hasExternalIconPack && iconStyleMode == IconStyleMode.MINIMAL_CUSTOM -> true
        else -> false
    }

    if (useBuiltInMinimalCustom) {
        val explicitMonogram = customKey == MinimalCustomIconCatalog.KEY_MONOGRAM
        val glyph = remember(customKey, app.packageName, app.displayLabel, app.appCategory) {
            when (customKey) {
                MinimalCustomIconCatalog.KEY_MONOGRAM -> null
                null -> MinimalCustomIconCatalog.resolveAutoGlyph(app)
                else -> MinimalCustomIconCatalog.findById(customKey)
            }
        }
        if (glyph != null || explicitMonogram) {
            MinimalCustomIconBadge(
                appLabel = app.displayLabel,
                glyph = glyph,
                shape = shape,
                iconSize = iconSize,
                modifier = modifier
            )
            return
        }

        // For any brand-new unknown app with no keyword/category match, check if it ships an
        // official Android 13+ AdaptiveIconDrawable <monochrome> vector logo and render it cleanly!
        val officialMonoLogo by produceState<ImageBitmap?>(initialValue = null, key1 = "mono|${app.componentKey}") {
            value = MinimalIconStorage.loadAdaptiveMonochromeLayer(
                context = context,
                app = app,
                allowForegroundFallback = false
            )
        }
        if (officialMonoLogo != null) {
            val fgColor = MaterialTheme.colorScheme.onSurface
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier
                    .size(iconSize)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .border(0.85.dp, extended.hairline, shape)
            ) {
                Image(
                    bitmap = officialMonoLogo!!,
                    contentDescription = app.displayLabel,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(fgColor),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(iconSize * 0.16f)
                )
            }
        } else {
            MinimalCustomIconBadge(
                appLabel = app.displayLabel,
                glyph = null,
                shape = shape,
                iconSize = iconSize,
                modifier = modifier
            )
        }
        return
    }

    // 5. System Icon or External Third-Party Icon Pack
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.componentKey) {
        value = loadIcon(app)
    }

    val applyDesaturate = !hasExternalIconPack &&
        customKey != MinimalCustomIconCatalog.KEY_SYSTEM &&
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
                text = MinimalCustomIconCatalog.smartMonogramText(app.displayLabel),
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
        AnimatedContent(
            targetState = letter,
            transitionSpec = {
                val movingDown = targetState >= initialState
                val slideIn = slideInVertically(
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 560f),
                    initialOffsetY = { if (movingDown) it / 8 else -it / 8 }
                ) + fadeIn(tween(110)) + scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 520f)
                )
                val slideOut = slideOutVertically(
                    animationSpec = tween(90),
                    targetOffsetY = { if (movingDown) -it / 10 else it / 10 }
                ) + fadeOut(tween(80)) + scaleOut(targetScale = 0.96f, animationSpec = tween(80))
                slideIn togetherWith slideOut
            },
            label = "scrub_letter_transition"
        ) { currentLetter ->
            if (currentLetter == '#') {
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
                val letterApps = remember(currentLetter, apps) {
                    apps.filter { it.sectionChar == currentLetter }.ifEmpty { apps }
                }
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
                            text = currentLetter.toString(),
                            fontFamily = extended.clockFontFamily,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Light,
                            color = extended.signalAccent
                        )
                        Text(
                            text = if (letterApps.isEmpty()) "EMPTY" else "${letterApps.size}",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.6.sp,
                            color = extended.mutedText
                        )
                    }

                    if (letterApps.isEmpty()) {
                        Text(
                            text = "No apps under $currentLetter",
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
                            itemsIndexed(letterApps, key = { _, it -> "scrub_${it.componentKey}" }) { index, app ->
                                val itemReveal = remember(currentLetter, app.componentKey) { Animatable(0f) }
                                LaunchedEffect(currentLetter, app.componentKey) {
                                    if (preferences.batteryConsciousMode) {
                                        itemReveal.snapTo(1f)
                                    } else {
                                        delay((index * 16L).coerceAtMost(96L))
                                        itemReveal.animateTo(
                                            targetValue = 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.76f,
                                                stiffness = 460f
                                            )
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            val p = itemReveal.value
                                            alpha = p
                                            translationX = (1f - p) * 20f
                                            val sc = 0.94f + 0.06f * p
                                            scaleX = sc
                                            scaleY = sc
                                        }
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
        MinimalIconStudioSheet(
            app = app,
            onSelectCustomIconKey = { key ->
                onSetCustomIcon(key)
                showIconPicker = false
                onDismiss()
            },
            onDismiss = { showIconPicker = false }
        )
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
