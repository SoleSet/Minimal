package com.example.features.charging

import android.Manifest
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.ChargingAnimationStyle
import com.example.core.preferences.ChargingBackgroundStyle
import com.example.core.preferences.MinimalPreferences
import com.example.features.home.MinimalWallpaperLayer
import com.example.platform.battery.BatteryChargeState
import com.example.platform.battery.BatteryTelemetry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChargingStudioScreen(
    telemetry: BatteryTelemetry,
    preferences: MinimalPreferences,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onBack: () -> Unit,
    surgeTriggerId: Int = 0,
    onTriggerSurgePreview: () -> Unit = {}
) {
    var immersiveMode by remember { mutableStateOf(false) }

    BackHandler {
        if (immersiveMode) immersiveMode = false else onBack()
    }

    val context = LocalContext.current
    val extended = LocalMinimalColors.current
    var showCustomizeSheet by remember { mutableStateOf(false) }
    var localPreviewTrigger by remember { mutableStateOf(0) }

    val combinedSurgeKey = surgeTriggerId + localPreviewTrigger
    val surgeProgress = remember { Animatable(1f) }
    var isPreviewActive by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onUpdatePreferences { it.copy(chargingNotificationEnabled = granted) }
    }

    // Play full-screen plug-in liquid energy shockwave on connect or manual preview
    LaunchedEffect(combinedSurgeKey, telemetry.isPluggedIn) {
        if (combinedSurgeKey > 0 || telemetry.isPluggedIn) {
            isPreviewActive = true
            if (preferences.chargingVibrationEnabled) {
                triggerSubtleVibration(context)
            }
            if (preferences.chargingSoundEnabled) {
                triggerSubtleTone()
            }
            surgeProgress.snapTo(0f)
            surgeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
            )
            if (!telemetry.isPluggedIn) {
                kotlinx.coroutines.delay(2500L)
                isPreviewActive = false
            }
        }
    }

    val isActivelyAnimating = (telemetry.isPluggedIn || isPreviewActive) && !preferences.batteryConsciousMode

    val cycleDurationMs = remember(preferences.chargingAnimationSpeed, preferences.batteryConsciousMode) {
        if (preferences.batteryConsciousMode) 4800
        else (2200f / preferences.chargingAnimationSpeed.coerceIn(0.5f, 2.0f)).roundToInt()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "charging_liquid_motion")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (cycleDurationMs * 0.9f).roundToInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val breatheAlpha by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = cycleDurationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe_alpha"
    )

    val bgColor = when (preferences.chargingBackground) {
        ChargingBackgroundStyle.PURE_BLACK -> Color.Black
        ChargingBackgroundStyle.DARK_CHARCOAL -> Color(0xFF111214)
        ChargingBackgroundStyle.MATCH_WALLPAPER -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                immersiveMode = !immersiveMode
            }
            .testTag("charging_studio_screen")
    ) {
        if (preferences.chargingBackground == ChargingBackgroundStyle.MATCH_WALLPAPER) {
            MinimalWallpaperLayer(preferences = preferences)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f)))
        } else {
            Box(Modifier.fillMaxSize().background(bgColor))
        }

        // Bottom USB-C Port Liquid Energy Surge & Ambient Flow Canvas
        PlugInEnergySurgeCanvas(
            surgeProgress = surgeProgress.value,
            continuousPhase = pulsePhase,
            isChargingOrPreview = isActivelyAnimating,
            accent = extended.signalAccent,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top Chrome (fades cleanly away in Immersive Pure Mode)
            AnimatedVisibility(
                visible = !immersiveMode,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(220))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("charging_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "CHARGING",
                                fontFamily = extended.monoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 2.4.sp,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                            Text(
                                text = if (telemetry.isPluggedIn) {
                                    telemetry.chargeState.label.uppercase()
                                } else if (isPreviewActive) {
                                    "PLUG-IN PREVIEW"
                                } else {
                                    telemetry.chargeState.label.uppercase()
                                },
                                fontFamily = extended.monoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (telemetry.isPluggedIn || isPreviewActive) extended.signalAccent else Color(0xFF7B7B84)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    localPreviewTrigger++
                                    onTriggerSurgePreview()
                                },
                                modifier = Modifier.testTag("charging_preview_surge_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = "Preview plug-in effect",
                                    tint = extended.signalAccent
                                )
                            }
                            IconButton(
                                onClick = { showCustomizeSheet = true },
                                modifier = Modifier.testTag("charging_customize_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Customize Charging Studio",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Clean symmetric monochrome style selector
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        ChargingAnimationStyle.entries.forEach { style ->
                            val selected = preferences.chargingAnimationStyle == style
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) Color.White else Color(0xFF141417))
                                    .border(0.5.dp, Color(0xFF2B2B32), RoundedCornerShape(50))
                                    .clickable {
                                        onUpdatePreferences { it.copy(chargingAnimationStyle = style) }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                                    .testTag("charging_style_${style.name.lowercase()}")
                            ) {
                                Text(
                                    text = when (style) {
                                        ChargingAnimationStyle.CIRCULAR -> "Ring"
                                        ChargingAnimationStyle.VERTICAL -> "Liquid"
                                        ChargingAnimationStyle.TYPOGRAPHY_ONLY -> "Type"
                                        ChargingAnimationStyle.MONOCHROME_MATRIX -> "Matrix"
                                    },
                                    fontFamily = extended.monoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.Black else Color.White.copy(alpha = 0.82f)
                                )
                            }
                        }
                    }
                }
            }

            // Centerpiece Liquid Charging Visualization (always visible & centered)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (preferences.chargingAnimationStyle) {
                    ChargingAnimationStyle.CIRCULAR -> CircularLiquidChargingVisual(
                        telemetry = telemetry,
                        pulsePhase = if (isActivelyAnimating) pulsePhase else 0f,
                        wavePhase = if (isActivelyAnimating) wavePhase else 0f,
                        isAnimating = isActivelyAnimating,
                        accent = extended.signalAccent
                    )
                    ChargingAnimationStyle.VERTICAL -> VerticalLiquidChargingVisual(
                        telemetry = telemetry,
                        wavePhase = if (isActivelyAnimating) wavePhase else 0f,
                        pulsePhase = if (isActivelyAnimating) pulsePhase else 0f,
                        isAnimating = isActivelyAnimating,
                        accent = extended.signalAccent
                    )
                    ChargingAnimationStyle.TYPOGRAPHY_ONLY -> TypographyOnlyChargingVisual(
                        telemetry = telemetry,
                        alpha = if (isActivelyAnimating) breatheAlpha else 1f,
                        isAnimating = isActivelyAnimating,
                        accent = extended.signalAccent
                    )
                    ChargingAnimationStyle.MONOCHROME_MATRIX -> MonochromeMatrixChargingVisual(
                        telemetry = telemetry,
                        pulsePhase = if (isActivelyAnimating) pulsePhase else 0f,
                        isAnimating = isActivelyAnimating,
                        accent = extended.signalAccent
                    )
                }
            }

            // Bottom Live Telemetry Strip (only genuine non-null sensor pills; hides in Immersive Mode)
            AnimatedVisibility(
                visible = !immersiveMode,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(220))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                ) {
                    ChargingTelemetryStrip(telemetry = telemetry)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "TAP ANYWHERE FOR PURE MODE",
                        fontFamily = extended.monoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = Color(0xFF56565F)
                    )
                }
            }
        }
    }

    if (showCustomizeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "CHARGING STUDIO CONTROLS",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.mutedText
                )

                Text("Animation Speed (${String.format("%.1fx", preferences.chargingAnimationSpeed)})", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = preferences.chargingAnimationSpeed,
                    onValueChange = { v -> onUpdatePreferences { it.copy(chargingAnimationSpeed = v) } },
                    valueRange = 0.5f..2.0f
                )

                Text("Background Canvas", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChargingBackgroundStyle.entries.forEach { bg ->
                        val active = preferences.chargingBackground == bg
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onUpdatePreferences { it.copy(chargingBackground = bg) } }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = bg.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = extended.hairline)

                StudioToggleRow(
                    title = "Auto-open on Charger Plug-In",
                    subtitle = "Automatically launches the liquid charging effect when plugged in",
                    checked = preferences.autoOpenChargingStudioInApp,
                    onCheckedChange = { c -> onUpdatePreferences { it.copy(autoOpenChargingStudioInApp = c) } }
                )
                StudioToggleRow(
                    title = "Optional Charging Notification",
                    subtitle = "Posts a subtle one-tap notification on charger connect",
                    checked = preferences.chargingNotificationEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdatePreferences { it.copy(chargingNotificationEnabled = enabled) }
                        }
                    }
                )
                StudioToggleRow(
                    title = "Connection Haptic Pulse",
                    subtitle = "Crisp tactile pulse when power connects",
                    checked = preferences.chargingVibrationEnabled,
                    onCheckedChange = { c ->
                        onUpdatePreferences { it.copy(chargingVibrationEnabled = c) }
                        if (c) triggerSubtleVibration(context)
                    }
                )
                StudioToggleRow(
                    title = "Minimal Chime Sound",
                    subtitle = "Subtle audio confirmation when charging begins",
                    checked = preferences.chargingSoundEnabled,
                    onCheckedChange = { c ->
                        onUpdatePreferences { it.copy(chargingSoundEnabled = c) }
                        if (c) triggerSubtleTone()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Full-screen liquid energy surge erupting from the bottom USB-C port on plug-in,
 * plus continuous rising micro-energy particles while actively charging.
 */
@Composable
private fun PlugInEnergySurgeCanvas(
    surgeProgress: Float,
    continuousPhase: Float,
    isChargingOrPreview: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val portX = size.width / 2f
        val portY = size.height
        val centerY = size.height * 0.48f

        // 1. Continuous subtle energy stream rising from USB-C port while charging
        if (isChargingOrPreview) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(portX, portY),
                    radius = size.width * 0.42f
                ),
                radius = size.width * 0.42f,
                center = Offset(portX, portY)
            )

            val particleCount = 8
            for (i in 0 until particleCount) {
                val p = (continuousPhase + i / particleCount.toFloat()) % 1f
                val y = portY - (portY - centerY) * p
                val swayX = sin((p * 4f + i) * PI).toFloat() * (14.dp.toPx() * (1f - p))
                val fadeAlpha = (sin(p * PI).toFloat()).coerceIn(0f, 1f) * 0.72f
                val radius = (3.5.dp.toPx() * (1f - p * 0.45f)).coerceAtLeast(1.5.dp.toPx())
                drawCircle(
                    color = if (i % 3 == 0) accent.copy(alpha = fadeAlpha) else Color.White.copy(alpha = fadeAlpha),
                    radius = radius,
                    center = Offset(portX + swayX, y)
                )
            }
        }

        // 2. Dramatic one-shot plug-in liquid energy shockwave
        if (surgeProgress < 0.99f) {
            val inv = 1f - surgeProgress
            val beamHeadY = portY - (portY - centerY) * (surgeProgress * 2.2f).coerceAtMost(1f)
            val beamAlpha = (inv * 0.85f).coerceIn(0f, 1f)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = beamAlpha),
                        accent.copy(alpha = beamAlpha)
                    ),
                    startY = beamHeadY,
                    endY = portY
                ),
                start = Offset(portX, beamHeadY),
                end = Offset(portX, portY),
                strokeWidth = (4.dp.toPx() * inv).coerceAtLeast(1.dp.toPx()),
                cap = StrokeCap.Round
            )

            val ringRadius = size.maxDimension * 0.62f * surgeProgress
            drawCircle(
                color = Color.White.copy(alpha = (inv * 0.55f).coerceIn(0f, 1f)),
                radius = ringRadius,
                center = Offset(portX, centerY),
                style = Stroke(width = (3.5.dp.toPx() * inv).coerceAtLeast(1.dp.toPx()))
            )

            val delayed = ((surgeProgress - 0.14f) / 0.86f).coerceIn(0f, 1f)
            if (delayed > 0f) {
                val delayedInv = 1f - delayed
                drawCircle(
                    color = accent.copy(alpha = (delayedInv * 0.65f).coerceIn(0f, 1f)),
                    radius = size.maxDimension * 0.54f * delayed,
                    center = Offset(portX, centerY),
                    style = Stroke(width = (2.5.dp.toPx() * delayedInv).coerceAtLeast(0.8.dp.toPx()))
                )
            }
        }
    }
}

@Composable
private fun CircularLiquidChargingVisual(
    telemetry: BatteryTelemetry,
    pulsePhase: Float,
    wavePhase: Float,
    isAnimating: Boolean,
    accent: Color
) {
    val extended = LocalMinimalColors.current
    val progress = telemetry.percentage / 100f
    val activeAccent = if (telemetry.chargeState == BatteryChargeState.FULL) Color.White else accent

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(292.dp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.40f

            if (isAnimating) {
                val haloRadius1 = radius + (28.dp.toPx() * pulsePhase)
                val haloAlpha1 = (1f - pulsePhase) * 0.34f
                drawCircle(
                    color = activeAccent.copy(alpha = haloAlpha1),
                    radius = haloRadius1,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                val phase2 = (pulsePhase + 0.5f) % 1f
                val haloRadius2 = radius + (28.dp.toPx() * phase2)
                val haloAlpha2 = (1f - phase2) * 0.22f
                drawCircle(
                    color = Color.White.copy(alpha = haloAlpha2),
                    radius = haloRadius2,
                    center = center,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            val tickCount = 60
            for (i in 0 until tickCount) {
                val angleRad = ((i * 6f) - 90f) * PI / 180.0
                val isLit = (i / tickCount.toFloat()) <= progress
                val waveBoost = if (isAnimating && isLit) {
                    (0.5f + 0.5f * sin(wavePhase - i * 0.25f)).coerceIn(0f, 1f) * 3.dp.toPx()
                } else 0f
                val inner = radius + 12.dp.toPx()
                val outer = radius + (if (i % 5 == 0) 20.dp.toPx() else 16.dp.toPx()) + waveBoost
                drawLine(
                    color = if (isLit) Color.White.copy(alpha = 0.88f) else Color(0xFF26262C),
                    start = Offset(
                        center.x + (cos(angleRad) * inner).toFloat(),
                        center.y + (sin(angleRad) * inner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angleRad) * outer).toFloat(),
                        center.y + (sin(angleRad) * outer).toFloat()
                    ),
                    strokeWidth = if (i % 5 == 0) 2.dp.toPx() else 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = Color(0xFF1A1A1F),
                radius = radius,
                center = center,
                style = Stroke(width = 7.dp.toPx())
            )

            if (isAnimating) {
                drawArc(
                    color = activeAccent.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )

            if (isAnimating && progress > 0.02f) {
                val headDeg = -90f + (360f * progress * pulsePhase)
                val headRad = headDeg * PI / 180.0
                val dotCenter = Offset(
                    center.x + (cos(headRad) * radius).toFloat(),
                    center.y + (sin(headRad) * radius).toFloat()
                )
                drawCircle(
                    color = activeAccent.copy(alpha = 0.35f),
                    radius = 12.dp.toPx(),
                    center = dotCenter
                )
                drawCircle(
                    color = activeAccent,
                    radius = 5.5.dp.toPx(),
                    center = dotCenter
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (telemetry.isPluggedIn || isAnimating) {
                Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = "Charging",
                    tint = activeAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = "${telemetry.percentage}%",
                fontFamily = extended.clockFontFamily,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-2).sp,
                color = Color.White,
                modifier = Modifier.testTag("charging_percentage_text")
            )
            Text(
                text = telemetry.powerSource.label.uppercase(),
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.6.sp,
                color = Color(0xFF9A9AA2)
            )
        }
    }
}

/**
 * Architectural vertical battery tank filled with an animated dual-sine liquid fluid wave
 * and rising micro-bubbles while charging.
 */
@Composable
private fun VerticalLiquidChargingVisual(
    telemetry: BatteryTelemetry,
    wavePhase: Float,
    pulsePhase: Float,
    isAnimating: Boolean,
    accent: Color
) {
    val extended = LocalMinimalColors.current
    val progress = (telemetry.percentage / 100f).coerceIn(0.04f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        Canvas(
            modifier = Modifier
                .width(86.dp)
                .height(248.dp)
        ) {
            val outerCorner = CornerRadius(18.dp.toPx())
            drawRoundRect(
                color = Color(0xFF121216),
                size = size,
                cornerRadius = outerCorner
            )
            drawRoundRect(
                color = Color(0xFF2D2D36),
                size = size,
                cornerRadius = outerCorner,
                style = Stroke(width = 1.5.dp.toPx())
            )

            val pad = 7.dp.toPx()
            val innerW = size.width - pad * 2
            val innerH = size.height - pad * 2
            val clipPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = pad,
                        top = pad,
                        right = pad + innerW,
                        bottom = pad + innerH,
                        cornerRadius = CornerRadius(12.dp.toPx())
                    )
                )
            }

            val baseFluidTopY = pad + innerH * (1f - progress)
            val waveAmp = if (isAnimating) 6.5.dp.toPx() else 2.dp.toPx()

            clipPath(clipPath) {
                val backWave = Path().apply {
                    moveTo(pad, pad + innerH)
                    lineTo(pad, baseFluidTopY)
                    val steps = 28
                    for (s in 0..steps) {
                        val frac = s / steps.toFloat()
                        val x = pad + innerW * frac
                        val y = baseFluidTopY - 2.dp.toPx() +
                            sin((frac * 2f * PI + wavePhase + 1.4f).toDouble()).toFloat() * waveAmp
                        lineTo(x, y)
                    }
                    lineTo(pad + innerW, pad + innerH)
                    close()
                }
                drawPath(
                    path = backWave,
                    color = accent.copy(alpha = 0.45f)
                )

                val frontWave = Path().apply {
                    moveTo(pad, pad + innerH)
                    lineTo(pad, baseFluidTopY)
                    val steps = 28
                    for (s in 0..steps) {
                        val frac = s / steps.toFloat()
                        val x = pad + innerW * frac
                        val y = baseFluidTopY +
                            sin((frac * 2f * PI - wavePhase).toDouble()).toFloat() * waveAmp
                        lineTo(x, y)
                    }
                    lineTo(pad + innerW, pad + innerH)
                    close()
                }
                drawPath(
                    path = frontWave,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFD8D8DF)),
                        startY = baseFluidTopY,
                        endY = pad + innerH
                    )
                )

                if (isAnimating && progress > 0.12f) {
                    val fluidHeight = (pad + innerH) - baseFluidTopY
                    for (b in 0 until 6) {
                        val bp = (pulsePhase + b * 0.17f) % 1f
                        val bx = pad + innerW * (0.18f + 0.64f * ((b * 37 % 10) / 10f)) +
                            sin((bp * 4f + b) * PI).toFloat() * 4.dp.toPx()
                        val by = (pad + innerH) - fluidHeight * bp
                        if (by > baseFluidTopY + 6.dp.toPx()) {
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.24f * (1f - bp)),
                                radius = (2.5f + (b % 3)).dp.toPx(),
                                center = Offset(bx, by)
                            )
                        }
                    }
                }
            }

            for (step in 1..9) {
                val y = pad + innerH * (step / 10f)
                drawLine(
                    color = Color(0xFF52525C),
                    start = Offset(size.width - 14.dp.toPx(), y),
                    end = Offset(size.width - 4.dp.toPx(), y),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "${telemetry.percentage}",
                fontFamily = extended.clockFontFamily,
                fontSize = 84.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-3).sp,
                color = Color.White,
                lineHeight = 84.sp,
                modifier = Modifier.testTag("charging_percentage_text")
            )
            Text(
                text = "PERCENT · ${telemetry.powerSource.label.uppercase()}",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            telemetry.estimatedMinutesToFull?.let { mins ->
                Text(
                    text = "~$mins MIN TO FULL",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF8A8A92)
                )
            }
        }
    }
}

@Composable
private fun TypographyOnlyChargingVisual(
    telemetry: BatteryTelemetry,
    alpha: Float,
    isAnimating: Boolean,
    accent: Color
) {
    val extended = LocalMinimalColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.alpha(alpha)
    ) {
        Text(
            text = "${telemetry.percentage}%",
            fontFamily = extended.clockFontFamily,
            fontSize = 116.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-5).sp,
            color = Color.White,
            modifier = Modifier.testTag("charging_percentage_text")
        )
        Box(
            modifier = Modifier
                .width(if (isAnimating) 76.dp else 52.dp)
                .height(2.5.dp)
                .background(if (isAnimating) accent else Color(0xFF33333A))
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "${telemetry.chargeState.label.uppercase()}  ·  ${telemetry.powerSource.label.uppercase()}",
            fontFamily = extended.monoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 2.sp,
            color = Color(0xFFA1A1AA)
        )
    }
}

@Composable
private fun MonochromeMatrixChargingVisual(
    telemetry: BatteryTelemetry,
    pulsePhase: Float,
    isAnimating: Boolean,
    accent: Color
) {
    val extended = LocalMinimalColors.current
    val filledDots = telemetry.percentage.coerceIn(0, 100)
    val waveFrontRow = (1f - pulsePhase) * 11f - 0.5f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val cols = 10
            val rows = 10
            val cellW = size.width / cols
            val cellH = size.height / rows
            val dotRadius = minOf(cellW, cellH) * 0.27f

            for (row in 0 until rows) {
                val bottomUpRow = (rows - 1) - row
                for (col in 0 until cols) {
                    val indexFromBottom = bottomUpRow * cols + col
                    val isLit = indexFromBottom < filledDots
                    val rowDist = abs(row - waveFrontRow)
                    val liquidGlow = if (isAnimating && isLit) {
                        (1f - (rowDist / 2.2f)).coerceIn(0f, 1f)
                    } else 0f

                    val color = when {
                        liquidGlow > 0.45f -> accent
                        isLit -> Color.White.copy(alpha = 0.85f + 0.15f * liquidGlow)
                        else -> Color(0xFF1E1E24)
                    }
                    drawCircle(
                        color = color,
                        radius = dotRadius * (1f + liquidGlow * 0.32f),
                        center = Offset(
                            x = col * cellW + cellW / 2f,
                            y = row * cellH + cellH / 2f
                        )
                    )
                }
            }
        }

        Text(
            text = "${telemetry.percentage}%  ·  ${telemetry.chargeState.label.uppercase()}",
            fontFamily = extended.monoFontFamily,
            style = MaterialTheme.typography.titleMedium,
            letterSpacing = 1.5.sp,
            color = Color.White,
            modifier = Modifier.testTag("charging_percentage_text")
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChargingTelemetryStrip(telemetry: BatteryTelemetry) {
    val metrics = remember(telemetry) {
        buildList {
            add("SOURCE" to telemetry.powerSource.label)
            telemetry.estimatedWatts?.let { add("POWER" to "~${String.format("%.1f", it)}W") }
            telemetry.estimatedMinutesToFull?.let { add("ETA" to "${it}m") }
            telemetry.temperatureCelsius?.let { add("TEMP" to String.format("%.1f°C", it)) }
            telemetry.voltageVolts?.let { add("VOLT" to String.format("%.2fV", it)) }
            if (telemetry.healthLabel.isNotBlank() && !telemetry.healthLabel.equals("Unknown", ignoreCase = true)) {
                add("HEALTH" to telemetry.healthLabel)
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        metrics.forEach { (label, value) ->
            TelemetryMetricPill(label = label, value = value)
        }
    }
}

@Composable
private fun TelemetryMetricPill(
    label: String,
    value: String
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF0E0E11).copy(alpha = 0.88f))
            .border(0.5.dp, Color(0xFF23232A), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = extended.monoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7B7B84)
        )
        Text(
            text = value,
            fontFamily = extended.monoFontFamily,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LocalMinimalColors.current.mutedText
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun triggerSubtleVibration(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(40L)
            }
        }
    }
}

private fun triggerSubtleTone() {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
        Handler(Looper.getMainLooper()).postDelayed(
            { runCatching { tone.release() } },
            180L
        )
    }
}
