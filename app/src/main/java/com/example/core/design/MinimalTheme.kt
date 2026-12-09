package com.example.core.design

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.preferences.AccentPreset
import com.example.core.preferences.MinimalFontChoice
import com.example.core.preferences.MinimalFontWeightOption
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.MinimalThemeMode

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Light),
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Light),
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Light),
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SyneFamily = FontFamily(
    Font(R.font.syne, FontWeight.Light),
    Font(R.font.syne, FontWeight.Normal),
    Font(R.font.syne, FontWeight.Medium),
    Font(R.font.syne, FontWeight.SemiBold),
    Font(R.font.syne, FontWeight.Bold)
)

fun MinimalFontChoice.toFontFamily(): FontFamily = when (this) {
    MinimalFontChoice.SPACE_GROTESK -> SpaceGroteskFamily
    MinimalFontChoice.PLUS_JAKARTA_SANS -> PlusJakartaSansFamily
    MinimalFontChoice.JETBRAINS_MONO -> JetBrainsMonoFamily
    MinimalFontChoice.SYNE -> SyneFamily
    MinimalFontChoice.SYSTEM_DEFAULT -> FontFamily.SansSerif
}

fun MinimalFontWeightOption.toFontWeight(): FontWeight = when (this) {
    MinimalFontWeightOption.LIGHT -> FontWeight.Light
    MinimalFontWeightOption.REGULAR -> FontWeight.Normal
    MinimalFontWeightOption.MEDIUM -> FontWeight.Medium
    MinimalFontWeightOption.SEMIBOLD -> FontWeight.SemiBold
}

@Immutable
data class MinimalExtendedColors(
    val hairline: Color,
    val mutedText: Color,
    val subtleSurface: Color,
    val signalAccent: Color,
    val isDark: Boolean,
    val clockFontFamily: FontFamily,
    val monoFontFamily: FontFamily
)

val LocalMinimalColors = staticCompositionLocalOf {
    MinimalExtendedColors(
        hairline = Color(0xFF1F1F24),
        mutedText = Color(0xFF8A8A90),
        subtleSurface = Color(0xFF0E0E11),
        signalAccent = Color(0xFFFF3B30),
        isDark = true,
        clockFontFamily = SpaceGroteskFamily,
        monoFontFamily = JetBrainsMonoFamily
    )
}

private val PureBlackAmoledScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1A1A1E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF161619),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFFFF3B30),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF08080A),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF141417),
    onSurfaceVariant = Color(0xFF9A9AA0),
    outline = Color(0xFF26262B),
    outlineVariant = Color(0xFF19191D),
    error = Color(0xFFFF453A),
    onError = Color(0xFF000000)
)

private val DarkCharcoalScheme = darkColorScheme(
    primary = Color(0xFFF4F4F6),
    onPrimary = Color(0xFF111214),
    primaryContainer = Color(0xFF24262B),
    onPrimaryContainer = Color(0xFFF4F4F6),
    secondary = Color(0xFFA1A4AC),
    onSecondary = Color(0xFF111214),
    secondaryContainer = Color(0xFF1E2024),
    onSecondaryContainer = Color(0xFFE4E6EB),
    tertiary = Color(0xFFFF3B30),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF111214),
    onBackground = Color(0xFFF4F4F6),
    surface = Color(0xFF181A1E),
    onSurface = Color(0xFFF4F4F6),
    surfaceVariant = Color(0xFF22252A),
    onSurfaceVariant = Color(0xFF9EA2AB),
    outline = Color(0xFF32363E),
    outlineVariant = Color(0xFF25282E),
    error = Color(0xFFFF5A52),
    onError = Color(0xFF111214)
)

private val MinimalLightScheme = lightColorScheme(
    primary = Color(0xFF0A0A0C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAEAEF),
    onPrimaryContainer = Color(0xFF0A0A0C),
    secondary = Color(0xFF52525B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF1F1F4),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFFE11D2E),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF0A0A0C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0A0A0C),
    surfaceVariant = Color(0xFFF0F0F4),
    onSurfaceVariant = Color(0xFF63636B),
    outline = Color(0xFFD4D4DC),
    outlineVariant = Color(0xFFE6E6EC),
    error = Color(0xFFD92D20),
    onError = Color(0xFFFFFFFF)
)

private fun customAccentDarkScheme(accent: Color): ColorScheme {
    val onAccent = if ((accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f) > 0.6f) {
        Color(0xFF000000)
    } else {
        Color(0xFFFFFFFF)
    }
    return PureBlackAmoledScheme.copy(
        primary = accent,
        onPrimary = onAccent,
        tertiary = accent,
        onTertiary = onAccent,
        primaryContainer = accent.copy(alpha = 0.16f),
        onPrimaryContainer = accent
    )
}

val MinimalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildMinimalTypography(
    fontFamily: FontFamily,
    scale: Float,
    baseWeight: FontWeight,
    letterSpacingEm: Float
): Typography {
    fun s(spVal: Float): TextUnit = (spVal * scale).sp
    fun ls(extraEm: Float = 0f): TextUnit = (letterSpacingEm + extraEm).em
    val boldWeight = when (baseWeight) {
        FontWeight.Light -> FontWeight.Medium
        FontWeight.Normal -> FontWeight.SemiBold
        else -> FontWeight.Bold
    }
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Light,
            fontSize = s(56f),
            lineHeight = s(62f),
            letterSpacing = ls(-0.03f)
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(42f),
            lineHeight = s(48f),
            letterSpacing = ls(-0.02f)
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = boldWeight,
            fontSize = s(28f),
            lineHeight = s(34f),
            letterSpacing = ls(-0.01f)
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = boldWeight,
            fontSize = s(22f),
            lineHeight = s(28f),
            letterSpacing = ls(0f)
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = boldWeight,
            fontSize = s(19f),
            lineHeight = s(25f),
            letterSpacing = ls(0f)
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(16f),
            lineHeight = s(22f),
            letterSpacing = ls(0.01f)
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(14f),
            lineHeight = s(20f),
            letterSpacing = ls(0.02f)
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = s(16f),
            lineHeight = s(23f),
            letterSpacing = ls(0.01f)
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = s(14f),
            lineHeight = s(20f),
            letterSpacing = ls(0.01f)
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = baseWeight,
            fontSize = s(12f),
            lineHeight = s(17f),
            letterSpacing = ls(0.02f)
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(13f),
            lineHeight = s(18f),
            letterSpacing = ls(0.04f)
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(11f),
            lineHeight = s(15f),
            letterSpacing = ls(0.06f)
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(10f),
            lineHeight = s(14f),
            letterSpacing = ls(0.08f)
        )
    )
}

@Composable
fun MinimalTheme(
    preferences: MinimalPreferences = MinimalPreferences(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val accentColor = Color(preferences.accentPreset.argb)
    val isDark = preferences.themeMode != MinimalThemeMode.MINIMAL_LIGHT

    val colorScheme = when (preferences.themeMode) {
        MinimalThemeMode.PURE_BLACK_AMOLED -> PureBlackAmoledScheme.copy(tertiary = accentColor)
        MinimalThemeMode.DARK_CHARCOAL -> DarkCharcoalScheme.copy(tertiary = accentColor)
        MinimalThemeMode.MINIMAL_LIGHT -> MinimalLightScheme.copy(
            tertiary = if (preferences.accentPreset == AccentPreset.MONOCHROME_WHITE) {
                Color(0xFF0A0A0C)
            } else {
                accentColor
            }
        )
        MinimalThemeMode.CUSTOM_ACCENT -> customAccentDarkScheme(accentColor)
        MinimalThemeMode.DYNAMIC_COLOR -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dynamicDarkColorScheme(context).copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF0B0B0E)
                )
            } else {
                PureBlackAmoledScheme.copy(tertiary = accentColor)
            }
        }
    }

    val extended = MinimalExtendedColors(
        hairline = if (isDark) Color(0xFF1F1F24) else Color(0xFFE4E4EA),
        mutedText = if (isDark) Color(0xFF8A8A92) else Color(0xFF6B6B73),
        subtleSurface = if (isDark) Color(0xFF0E0E12) else Color(0xFFF3F3F7),
        signalAccent = if (!isDark && preferences.accentPreset == AccentPreset.MONOCHROME_WHITE) {
            Color(0xFF0A0A0C)
        } else {
            accentColor
        },
        isDark = isDark,
        clockFontFamily = preferences.clockFont.toFontFamily(),
        monoFontFamily = JetBrainsMonoFamily
    )

    val typography = buildMinimalTypography(
        fontFamily = preferences.uiFont.toFontFamily(),
        scale = preferences.fontScale,
        baseWeight = preferences.fontWeight.toFontWeight(),
        letterSpacingEm = preferences.letterSpacingEm
    )

    CompositionLocalProvider(LocalMinimalColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = MinimalShapes,
            content = content
        )
    }
}
