package com.example.platform.navigation

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.design.LocalMinimalColors
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.NavigationBarPreference

/**
 * Sleek bottom gesture pill shown inside MINIMAL when the user selects Gestures mode on a
 * device whose OS forced 3-button navigation (such as Xiaomi MIUI / HyperOS).
 * Swipe up quickly -> Home / App Drawer; swipe up and hold -> System Recents.
 */
@Composable
fun MinimalGesturePillBar(
    isOnHome: Boolean,
    hapticsEnabled: Boolean,
    onSwipeUpHomeOrDrawer: () -> Unit,
    onSwipeUpHoldRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val extended = LocalMinimalColors.current

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .width(168.dp)
            .height(28.dp)
            .pointerInput(isOnHome, hapticsEnabled) {
                var totalDragY = 0f
                var downAt = 0L
                var recentsDispatched = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDragY = 0f
                        downAt = System.currentTimeMillis()
                        recentsDispatched = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDragY += dragAmount
                        val heldMs = System.currentTimeMillis() - downAt
                        if (!recentsDispatched && totalDragY < -72f && heldMs >= 260L) {
                            recentsDispatched = true
                            if (hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onSwipeUpHoldRecents()
                        }
                    },
                    onDragEnd = {
                        if (!recentsDispatched && totalDragY < -44f) {
                            if (hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            onSwipeUpHomeOrDrawer()
                        }
                    }
                )
            }
            .padding(bottom = 8.dp)
            .testTag("minimal_gesture_pill_bar")
    ) {
        Box(
            modifier = Modifier
                .width(108.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    MaterialTheme.colorScheme.onBackground.copy(alpha = 0.52f)
                )
                .border(
                    width = 0.5.dp,
                    color = extended.hairline,
                    shape = RoundedCornerShape(50)
                )
        )
    }
}

/**
 * Visual side-by-side "Gestures" vs "Buttons" System Navigation picker.
 * Works seamlessly on both standard Android devices (Nothing OS, Pixel, Samsung, OnePlus)
 * AND Xiaomi MIUI / HyperOS devices that force 3-button mode when a third-party launcher is default.
 */
@Composable
fun SystemNavigationPickerSection(
    prefs: MinimalPreferences,
    onUpdatePreferences: ((MinimalPreferences) -> MinimalPreferences) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extended = LocalMinimalColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var osMode by remember { mutableStateOf(SystemNavigationHelper.detectOsNavigationMode(context)) }
    var assistEnabled by remember { mutableStateOf(SystemNavigationHelper.isNavigationAssistEnabled(context)) }
    val serviceRunning by MinimalNavigationAccessibilityService.serviceRunning.collectAsState()
    val effectiveAssistEnabled = assistEnabled || serviceRunning
    val isXiaomi = remember { SystemNavigationHelper.isXiaomiMiuiOrHyperOs() }

    // Refresh live OS navigation & accessibility status whenever returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                osMode = SystemNavigationHelper.detectOsNavigationMode(context)
                assistEnabled = SystemNavigationHelper.isNavigationAssistEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Header + live OS status chip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "SYSTEM NAVIGATION",
                fontFamily = extended.monoFontFamily,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.2.sp,
                color = extended.mutedText
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(0.5.dp, extended.hairline, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "OS: ${osMode.displayName}",
                    fontFamily = extended.monoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Side-by-side interactive phone preview cards: Gestures vs Buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            NavigationPreviewCard(
                title = "Gestures",
                subtitle = "Full-screen pill & edge swipes",
                isButtons = false,
                mirrorButtons = prefs.mirrorNavButtons,
                selected = prefs.navigationMode == NavigationBarPreference.GESTURES,
                onClick = {
                    onUpdatePreferences { it.copy(navigationMode = NavigationBarPreference.GESTURES) }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_mode_card_gestures")
            )
            NavigationPreviewCard(
                title = "Buttons",
                subtitle = "Classic 3-button bar",
                isButtons = true,
                mirrorButtons = prefs.mirrorNavButtons,
                selected = prefs.navigationMode == NavigationBarPreference.BUTTONS,
                onClick = {
                    onUpdatePreferences { it.copy(navigationMode = NavigationBarPreference.BUTTONS) }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_mode_card_buttons")
            )
        }

        // Contextual controls for the chosen mode
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(0.75.dp, extended.hairline, RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            if (prefs.navigationMode == NavigationBarPreference.GESTURES) {
                val showMiuiHint = osMode != OsNavigationMode.GESTURES
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (effectiveAssistEnabled || !showMiuiHint) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.Gesture
                        },
                        contentDescription = null,
                        tint = if (effectiveAssistEnabled || !showMiuiHint) {
                            extended.signalAccent
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !showMiuiHint -> "System Gestures Active"
                                effectiveAssistEnabled -> "MINIMAL Edge Gestures Active"
                                isXiaomi -> "Xiaomi MIUI / HyperOS Restriction"
                                else -> "Enable Full Gesture Navigation"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when {
                                !showMiuiHint -> "Your device is already using native Android Gesture Navigation with MINIMAL."
                                effectiveAssistEnabled -> "Edge Back & Home/Recents gestures are active. Note: Xiaomi MIUI/HyperOS locks the bottom 3-button bar on all third-party launchers unless hidden via ADB/Shizuku below."
                                isXiaomi -> "Xiaomi MIUI / HyperOS forcibly locks 3-button navigation on ALL third-party launchers at the OS level. Enable MINIMAL Edge Gestures below for swipe Back/Home/Recents, or use the 1-line ADB/Shizuku command to hide the 3-button bar."
                                else -> "Your phone is currently in 3-Button mode. Tap System Nav to switch to Android Gestures, or enable MINIMAL Edge Gestures below."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.mutedText
                        )
                    }
                }

                // Toggle: System-wide Edge Gestures via Navigation Assist
                NavToggleRow(
                    title = "System-wide edge gestures",
                    subtitle = if (effectiveAssistEnabled) {
                        "Active across all apps (Back · Home · Recents)"
                    } else {
                        "Requires enabling Minimal Navigation Gestures below"
                    },
                    checked = prefs.enableSystemWideEdgeGestures,
                    onCheckedChange = { v ->
                        onUpdatePreferences { it.copy(enableSystemWideEdgeGestures = v) }
                    }
                )

                // Toggle: Hide forced 3-button bar inside MINIMAL (Opt-in experimental)
                NavToggleRow(
                    title = "Hide 3-button bar inside launcher (Experimental)",
                    subtitle = "Supported on AOSP/Samsung/OnePlus; some MIUI/HyperOS builds keep system buttons visible",
                    checked = prefs.hideSystemNavBarInGestureMode,
                    onCheckedChange = { v ->
                        onUpdatePreferences { it.copy(hideSystemNavBarInGestureMode = v) }
                    }
                )

                if (showMiuiHint) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .border(0.5.dp, extended.hairline, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "HIDE MIUI / HYPEROS 3-BUTTON BAR (ADB / SHIZUKU)",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.signalAccent
                        )
                        Text(
                            text = "adb shell settings put global force_fsg_nav_bar 1",
                            fontFamily = extended.monoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(
                                    ClipData.newPlainText(
                                        "MIUI Hide 3-Button Command",
                                        "adb shell settings put global force_fsg_nav_bar 1"
                                    )
                                )
                                onShowMessage("Copied ADB command (use 0 instead of 1 to restore buttons)")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Text("Copy Hide-Buttons Command")
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showMiuiHint) {
                        Button(
                            onClick = {
                                val opened = SystemNavigationHelper.openAccessibilitySettings(context)
                                if (opened) {
                                    onShowMessage("Enable \"Minimal Navigation Gestures\" under Downloaded apps")
                                } else {
                                    onShowMessage("Open Android Settings → Accessibility → Minimal Navigation Gestures")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("nav_enable_gesture_assist_btn")
                        ) {
                            Text(
                                text = if (effectiveAssistEnabled) "Gesture Assist ✓" else "Enable Gestures",
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val opened = SystemNavigationHelper.openSystemNavigationSettings(context)
                            if (!opened) {
                                onShowMessage("Open Android Settings → System navigation")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("nav_open_system_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("System Nav", maxLines = 1)
                    }
                }
            } else {
                // BUTTONS MODE CONTROLS
                NavToggleRow(
                    title = "Mirror buttons",
                    subtitle = if (prefs.mirrorNavButtons) {
                        "Order: Back · Home · Recents"
                    } else {
                        "Order: Recents · Home · Back"
                    },
                    checked = prefs.mirrorNavButtons,
                    onCheckedChange = { v ->
                        onUpdatePreferences { it.copy(mirrorNavButtons = v) }
                    }
                )

                Text(
                    text = "Classic 3-button navigation bar stays visible cleanly without overlapping app lists or the alphabet rail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )

                Button(
                    onClick = {
                        val opened = SystemNavigationHelper.openSystemNavigationSettings(context)
                        if (!opened) {
                            onShowMessage("Open Android Settings → System navigation → Buttons")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("nav_open_system_buttons_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Android System Navigation")
                }
            }
        }
    }
}

@Composable
private fun NavigationPreviewCard(
    title: String,
    subtitle: String,
    isButtons: Boolean,
    mirrorButtons: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = LocalMinimalColors.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) extended.signalAccent else extended.hairline,
        animationSpec = tween(180),
        label = "nav_card_border"
    )
    val fgColor = MaterialTheme.colorScheme.onSurface
    val muted = extended.mutedText
    val accent = extended.signalAccent

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) extended.signalAccent.copy(alpha = 0.08f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (selected) 1.75.dp else 0.75.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        // Mini phone screen mockup illustrating Gestures vs 3-Button Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .border(0.75.dp, extended.hairline, RoundedCornerShape(12.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val w = size.width
                val h = size.height

                // Minimalist clock line + favorite rows mockup
                drawRoundRect(
                    color = fgColor.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.10f, h * 0.12f),
                    size = Size(w * 0.44f, h * 0.09f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = muted.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.10f, h * 0.26f),
                    size = Size(w * 0.28f, h * 0.04f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                // Mini app rows
                for (row in 0..2) {
                    val y = h * (0.42f + row * 0.12f)
                    drawCircle(
                        color = fgColor.copy(alpha = 0.25f),
                        radius = w * 0.045f,
                        center = Offset(w * 0.15f, y)
                    )
                    drawRoundRect(
                        color = fgColor.copy(alpha = 0.32f),
                        topLeft = Offset(w * 0.25f, y - 3f),
                        size = Size(w * (0.42f - row * 0.05f), 6f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }

                if (!isButtons) {
                    // Gestures mode: edge back chevrons + sleek bottom pill
                    drawLine(
                        color = accent.copy(alpha = 0.9f),
                        start = Offset(w * 0.02f, h * 0.56f),
                        end = Offset(w * 0.11f, h * 0.56f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accent.copy(alpha = 0.9f),
                        start = Offset(w * 0.89f, h * 0.56f),
                        end = Offset(w * 0.98f, h * 0.56f),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                    // Bottom gesture pill
                    drawRoundRect(
                        color = if (selected) accent else fgColor.copy(alpha = 0.8f),
                        topLeft = Offset(w * 0.28f, h * 0.91f),
                        size = Size(w * 0.44f, h * 0.042f),
                        cornerRadius = CornerRadius(20f, 20f)
                    )
                } else {
                    // 3-Button bar mockup reflecting Mirror buttons live
                    val barY = h * 0.90f
                    val iconColor = if (selected) accent else fgColor.copy(alpha = 0.82f)
                    val leftX = w * 0.22f
                    val midX = w * 0.50f
                    val rightX = w * 0.78f

                    // Center Home circle
                    drawCircle(
                        color = iconColor,
                        radius = w * 0.052f,
                        center = Offset(midX, barY),
                        style = Stroke(width = 2.2f)
                    )

                    val recentsX = if (mirrorButtons) rightX else leftX
                    val backX = if (mirrorButtons) leftX else rightX

                    // Recents square/bars
                    drawRoundRect(
                        color = iconColor,
                        topLeft = Offset(recentsX - w * 0.048f, barY - w * 0.048f),
                        size = Size(w * 0.096f, w * 0.096f),
                        cornerRadius = CornerRadius(3f, 3f),
                        style = Stroke(width = 2.1f)
                    )
                    // Back chevron (<)
                    drawLine(
                        color = iconColor,
                        start = Offset(backX + w * 0.03f, barY - w * 0.05f),
                        end = Offset(backX - w * 0.03f, barY),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = iconColor,
                        start = Offset(backX - w * 0.03f, barY),
                        end = Offset(backX + w * 0.03f, barY + w * 0.05f),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(extended.signalAccent)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) extended.signalAccent else MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = extended.mutedText,
            maxLines = 1
        )
    }
}

@Composable
private fun NavToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val extended = LocalMinimalColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extended.mutedText
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
