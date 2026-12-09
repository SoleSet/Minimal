package com.example.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bespoke geometric Canvas artwork for flagship games (Free Fire, PUBG/BGMI, COD, FPS, MOBA,
 * Racing, Sandbox, Strategy, Arcade) and flagship apps (WhatsApp, Instagram, YouTube, Spotify,
 * Telegram, Snapchat, X, TikTok, Discord, Facebook, Reddit, Netflix, Chrome, AI, UPI, Camera, Clock).
 *
 * Every emblem scales cleanly from 24dp to 72dp using proportional stroke thickness.
 */
internal val BESPOKE_GLYPH_IDS: Set<String> = setOf(
    // Games
    "game_freefire",
    "game_pubg",
    "game_cod",
    "game_fps",
    "game_moba",
    "game_racing",
    "game_sandbox",
    "game_strategy",
    "games",
    // Flagship apps
    "whatsapp",
    "instagram",
    "youtube",
    "spotify",
    "telegram",
    "snapchat",
    "twitter_x",
    "tiktok",
    "discord",
    "facebook",
    "reddit",
    "netflix",
    "chrome",
    "ai_spark",
    "upi_pay",
    "camera",
    "clock"
)

@Composable
internal fun BespokeMinimalGlyphCanvas(
    glyphId: String,
    glyphColor: Color,
    accentColor: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .padding(iconSize * 0.21f)
    ) {
        val sw = (size.minDimension * 0.082f).coerceIn(1.25f, 4.2f)
        val thinSw = sw * 0.72f
        when (glyphId) {
            // ── FLAGSHIP GAMES ───────────────────────────────────────────────────────────────
            "game_freefire" -> drawFreeFireEmblem(glyphColor, accentColor, sw)
            "game_pubg" -> drawPubgHelmetEmblem(glyphColor, accentColor, sw)
            "game_cod" -> drawCodTacticalEmblem(glyphColor, accentColor, sw)
            "game_fps" -> drawFpsCrosshairEmblem(glyphColor, accentColor, sw)
            "game_moba" -> drawMobaSwordsEmblem(glyphColor, accentColor, sw)
            "game_racing" -> drawRacingTachEmblem(glyphColor, accentColor, sw)
            "game_sandbox" -> drawSandboxCubeEmblem(glyphColor, accentColor, sw)
            "game_strategy" -> drawStrategyCrownEmblem(glyphColor, accentColor, sw)
            "games" -> drawGamepadEmblem(glyphColor, accentColor, sw)

            // ── FLAGSHIP APPS ────────────────────────────────────────────────────────────────
            "whatsapp" -> drawWhatsAppEmblem(glyphColor, accentColor, sw)
            "instagram" -> drawInstagramEmblem(glyphColor, accentColor, sw)
            "youtube" -> drawYouTubeEmblem(glyphColor, accentColor, sw)
            "spotify" -> drawSpotifyEmblem(glyphColor, accentColor, sw)
            "telegram" -> drawTelegramEmblem(glyphColor, accentColor, sw)
            "snapchat" -> drawSnapchatEmblem(glyphColor, accentColor, sw)
            "twitter_x" -> drawXEmblem(glyphColor, accentColor, sw)
            "tiktok" -> drawTikTokEmblem(glyphColor, accentColor, sw)
            "discord" -> drawDiscordEmblem(glyphColor, accentColor, sw)
            "facebook" -> drawFacebookEmblem(glyphColor, accentColor, sw)
            "reddit" -> drawRedditEmblem(glyphColor, accentColor, sw)
            "netflix" -> drawNetflixEmblem(glyphColor, accentColor, sw)
            "chrome" -> drawChromeApertureEmblem(glyphColor, accentColor, sw)
            "ai_spark" -> drawAiSparkEmblem(glyphColor, accentColor, sw)
            "upi_pay" -> drawUpiPayEmblem(glyphColor, accentColor, sw)
            "camera" -> drawCameraLensEmblem(glyphColor, accentColor, sw, thinSw)
            "clock" -> drawClockDialEmblem(glyphColor, accentColor, sw, thinSw)
        }
    }
}

private fun DrawScope.drawFreeFireEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Sharp tactical blade-flame silhouette
    val outer = Path().apply {
        moveTo(w * 0.54f, h * 0.06f)
        cubicTo(w * 0.72f, h * 0.28f, w * 0.86f, h * 0.44f, w * 0.80f, h * 0.68f)
        cubicTo(w * 0.75f, h * 0.86f, w * 0.62f, h * 0.94f, w * 0.48f, h * 0.94f)
        cubicTo(w * 0.28f, h * 0.94f, w * 0.16f, h * 0.78f, w * 0.20f, h * 0.58f)
        cubicTo(w * 0.22f, h * 0.46f, w * 0.30f, h * 0.38f, w * 0.34f, h * 0.28f)
        lineTo(w * 0.39f, h * 0.44f)
        cubicTo(w * 0.46f, h * 0.32f, w * 0.50f, h * 0.20f, w * 0.54f, h * 0.06f)
        close()
    }
    drawPath(outer, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Inner glowing tactical ember core
    val inner = Path().apply {
        moveTo(w * 0.52f, h * 0.48f)
        cubicTo(w * 0.64f, h * 0.58f, w * 0.66f, h * 0.76f, w * 0.50f, h * 0.82f)
        cubicTo(w * 0.36f, h * 0.78f, w * 0.38f, h * 0.60f, w * 0.52f, h * 0.48f)
        close()
    }
    drawPath(inner, color = accent.copy(alpha = 0.92f))
}

private fun DrawScope.drawPubgHelmetEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Iconic Spetsnaz Level-3 tactical helmet silhouette
    val dome = Path().apply {
        moveTo(w * 0.16f, h * 0.50f)
        cubicTo(w * 0.16f, h * 0.16f, w * 0.84f, h * 0.16f, w * 0.84f, h * 0.50f)
        lineTo(w * 0.86f, h * 0.76f)
        lineTo(w * 0.72f, h * 0.88f)
        lineTo(w * 0.28f, h * 0.88f)
        lineTo(w * 0.14f, h * 0.76f)
        close()
    }
    drawPath(dome, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Face-shield seam line
    drawLine(
        color = fg.copy(alpha = 0.75f),
        start = Offset(w * 0.17f, h * 0.46f),
        end = Offset(w * 0.83f, h * 0.46f),
        strokeWidth = sw * 0.85f,
        cap = StrokeCap.Round
    )

    // Armored horizontal eye visor slit
    drawRoundRect(
        color = fg,
        topLeft = Offset(w * 0.26f, h * 0.56f),
        size = Size(w * 0.48f, h * 0.13f),
        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
        style = Stroke(width = sw * 0.9f)
    )
    // Tactical visor glint
    drawLine(
        color = accent,
        start = Offset(w * 0.34f, h * 0.625f),
        end = Offset(w * 0.66f, h * 0.625f),
        strokeWidth = sw * 0.95f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCodTacticalEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)

    // Sharp angular tactical hexagon/shield frame
    val frame = Path().apply {
        moveTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.86f, h * 0.26f)
        lineTo(w * 0.82f, h * 0.68f)
        lineTo(w * 0.50f, h * 0.92f)
        lineTo(w * 0.18f, h * 0.68f)
        lineTo(w * 0.14f, h * 0.26f)
        close()
    }
    drawPath(frame, color = fg, style = Stroke(width = sw, join = StrokeJoin.Miter))

    // Ghost-style angular visor eyes
    val leftEye = Path().apply {
        moveTo(w * 0.28f, h * 0.42f)
        lineTo(w * 0.45f, h * 0.48f)
        lineTo(w * 0.34f, h * 0.54f)
        close()
    }
    val rightEye = Path().apply {
        moveTo(w * 0.72f, h * 0.42f)
        lineTo(w * 0.55f, h * 0.48f)
        lineTo(w * 0.66f, h * 0.54f)
        close()
    }
    drawPath(leftEye, color = fg)
    drawPath(rightEye, color = fg)

    // Tactical jaw stripes + red targeting laser dot
    drawLine(fg.copy(alpha = 0.78f), Offset(w * 0.42f, h * 0.66f), Offset(w * 0.42f, h * 0.77f), sw * 0.8f, StrokeCap.Round)
    drawLine(fg.copy(alpha = 0.78f), Offset(w * 0.50f, h * 0.66f), Offset(w * 0.50f, h * 0.80f), sw * 0.8f, StrokeCap.Round)
    drawLine(fg.copy(alpha = 0.78f), Offset(w * 0.58f, h * 0.66f), Offset(w * 0.58f, h * 0.77f), sw * 0.8f, StrokeCap.Round)
    drawCircle(color = accent, radius = sw * 1.15f, center = Offset(c.x, h * 0.27f))
}

private fun DrawScope.drawFpsCrosshairEmblem(fg: Color, accent: Color, sw: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension * 0.34f
    val outer = size.minDimension * 0.48f
    drawCircle(color = fg, radius = r, center = c, style = Stroke(width = sw))
    // Four cardinal sniper ticks
    drawLine(fg, Offset(c.x, c.y - outer), Offset(c.x, c.y - r * 0.55f), sw, StrokeCap.Round)
    drawLine(fg, Offset(c.x, c.y + r * 0.55f), Offset(c.x, c.y + outer), sw, StrokeCap.Round)
    drawLine(fg, Offset(c.x - outer, c.y), Offset(c.x - r * 0.55f, c.y), sw, StrokeCap.Round)
    drawLine(fg, Offset(c.x + r * 0.55f, c.y), Offset(c.x + outer, c.y), sw, StrokeCap.Round)
    drawCircle(color = accent, radius = sw * 1.2f, center = c)
}

private fun DrawScope.drawMobaSwordsEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Crossed geometric blades
    drawLine(fg, Offset(w * 0.18f, h * 0.16f), Offset(w * 0.82f, h * 0.82f), sw, StrokeCap.Round)
    drawLine(fg, Offset(w * 0.82f, h * 0.16f), Offset(w * 0.18f, h * 0.82f), sw, StrokeCap.Round)
    // Crossguards
    drawLine(fg, Offset(w * 0.62f, h * 0.84f), Offset(w * 0.84f, h * 0.62f), sw * 0.9f, StrokeCap.Round)
    drawLine(fg, Offset(w * 0.16f, h * 0.62f), Offset(w * 0.38f, h * 0.84f), sw * 0.9f, StrokeCap.Round)
    // Center diamond crest
    val diamond = Path().apply {
        moveTo(w * 0.50f, h * 0.34f)
        lineTo(w * 0.64f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.66f)
        lineTo(w * 0.36f, h * 0.50f)
        close()
    }
    drawPath(diamond, color = accent)
}

private fun DrawScope.drawRacingTachEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h * 0.56f)
    val r = size.minDimension * 0.42f
    // Speedometer outer arc
    drawArc(
        color = fg,
        startAngle = 145f,
        sweepAngle = 185f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = sw, cap = StrokeCap.Round)
    )
    // Redline arc zone
    drawArc(
        color = accent,
        startAngle = 335f,
        sweepAngle = 55f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round)
    )
    // Needle pointing to high RPM
    drawLine(
        color = accent,
        start = c,
        end = Offset(c.x + r * 0.68f, c.y - r * 0.46f),
        strokeWidth = sw,
        cap = StrokeCap.Round
    )
    drawCircle(color = fg, radius = sw * 1.1f, center = c)
}

private fun DrawScope.drawSandboxCubeEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val top = Offset(w * 0.50f, h * 0.10f)
    val topR = Offset(w * 0.86f, h * 0.30f)
    val botR = Offset(w * 0.86f, h * 0.70f)
    val bot = Offset(w * 0.50f, h * 0.90f)
    val botL = Offset(w * 0.14f, h * 0.70f)
    val topL = Offset(w * 0.14f, h * 0.30f)
    val center = Offset(w * 0.50f, h * 0.50f)

    val hex = Path().apply {
        moveTo(top.x, top.y)
        lineTo(topR.x, topR.y)
        lineTo(botR.x, botR.y)
        lineTo(bot.x, bot.y)
        lineTo(botL.x, botL.y)
        lineTo(topL.x, topL.y)
        close()
    }
    drawPath(hex, color = fg, style = Stroke(width = sw, join = StrokeJoin.Round))
    drawLine(fg.copy(alpha = 0.75f), topL, center, sw * 0.85f, StrokeCap.Round)
    drawLine(fg.copy(alpha = 0.75f), topR, center, sw * 0.85f, StrokeCap.Round)
    drawLine(fg.copy(alpha = 0.75f), center, bot, sw * 0.85f, StrokeCap.Round)
    drawCircle(accent, radius = sw * 1.1f, center = Offset(w * 0.50f, h * 0.30f))
}

private fun DrawScope.drawStrategyCrownEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val crown = Path().apply {
        moveTo(w * 0.14f, h * 0.74f)
        lineTo(w * 0.18f, h * 0.30f)
        lineTo(w * 0.38f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.62f, h * 0.50f)
        lineTo(w * 0.82f, h * 0.30f)
        lineTo(w * 0.86f, h * 0.74f)
        close()
    }
    drawPath(crown, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(fg, Offset(w * 0.18f, h * 0.85f), Offset(w * 0.82f, h * 0.85f), sw, StrokeCap.Round)
    drawCircle(accent, radius = sw * 1.15f, center = Offset(w * 0.50f, h * 0.22f))
}

private fun DrawScope.drawGamepadEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Sleek minimal dual-grip silhouette
    val pad = Path().apply {
        moveTo(w * 0.24f, h * 0.30f)
        lineTo(w * 0.76f, h * 0.30f)
        cubicTo(w * 0.90f, h * 0.30f, w * 0.94f, h * 0.68f, w * 0.82f, h * 0.78f)
        cubicTo(w * 0.74f, h * 0.84f, w * 0.66f, h * 0.68f, w * 0.58f, h * 0.66f)
        lineTo(w * 0.42f, h * 0.66f)
        cubicTo(w * 0.34f, h * 0.68f, w * 0.26f, h * 0.84f, w * 0.18f, h * 0.78f)
        cubicTo(w * 0.06f, h * 0.68f, w * 0.10f, h * 0.30f, w * 0.24f, h * 0.30f)
        close()
    }
    drawPath(pad, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // D-pad cross on left
    drawLine(fg, Offset(w * 0.25f, h * 0.49f), Offset(w * 0.41f, h * 0.49f), sw * 0.85f, StrokeCap.Round)
    drawLine(fg, Offset(w * 0.33f, h * 0.41f), Offset(w * 0.33f, h * 0.57f), sw * 0.85f, StrokeCap.Round)
    // Action buttons on right
    drawCircle(fg, radius = sw * 0.9f, center = Offset(w * 0.64f, h * 0.53f))
    drawCircle(accent, radius = sw * 1.0f, center = Offset(w * 0.73f, h * 0.45f))
}

// ── FLAGSHIP APP EMBLEMS ────────────────────────────────────────────────────────────────────────

private fun DrawScope.drawWhatsAppEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.52f, h * 0.48f)
    val r = size.minDimension * 0.40f
    // Open circular chat bubble with sharp lower-left tail
    drawArc(
        color = fg,
        startAngle = 152f,
        sweepAngle = 315f,
        useCenter = false,
        topLeft = Offset(c.x - r, c.y - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(width = sw, cap = StrokeCap.Round)
    )
    val tail = Path().apply {
        moveTo(c.x - r * 0.88f, c.y + r * 0.47f)
        lineTo(w * 0.10f, h * 0.90f)
        lineTo(c.x - r * 0.34f, c.y + r * 0.86f)
    }
    drawPath(tail, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Minimalist handset curve inside
    val handset = Path().apply {
        moveTo(w * 0.38f, h * 0.34f)
        cubicTo(w * 0.34f, h * 0.46f, w * 0.48f, h * 0.62f, w * 0.65f, h * 0.58f)
    }
    drawPath(handset, color = fg, style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round))
    drawCircle(accent, radius = sw * 1.05f, center = Offset(w * 0.70f, h * 0.28f))
}

private fun DrawScope.drawInstagramEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = fg,
        topLeft = Offset(w * 0.12f, h * 0.12f),
        size = Size(w * 0.76f, h * 0.76f),
        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
        style = Stroke(width = sw)
    )
    drawCircle(
        color = fg,
        radius = size.minDimension * 0.19f,
        center = Offset(w * 0.50f, h * 0.50f),
        style = Stroke(width = sw)
    )
    drawCircle(
        color = accent,
        radius = sw * 1.15f,
        center = Offset(w * 0.71f, h * 0.29f)
    )
}

private fun DrawScope.drawYouTubeEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = fg,
        topLeft = Offset(w * 0.08f, h * 0.20f),
        size = Size(w * 0.84f, h * 0.60f),
        cornerRadius = CornerRadius(w * 0.20f, w * 0.20f),
        style = Stroke(width = sw)
    )
    val play = Path().apply {
        moveTo(w * 0.43f, h * 0.36f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.43f, h * 0.64f)
        close()
    }
    drawPath(play, color = accent)
}

private fun DrawScope.drawSpotifyEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val c = Offset(w / 2f, h / 2f)
    val r = size.minDimension * 0.44f
    drawCircle(color = fg, radius = r, center = c, style = Stroke(width = sw))
    // Three curved acoustic soundwaves
    val waves = listOf(
        Triple(0.37f, 0.24f, 0.76f),
        Triple(0.51f, 0.29f, 0.71f),
        Triple(0.65f, 0.34f, 0.66f)
    )
    waves.forEachIndexed { idx, (yFrac, xStart, xEnd) ->
        val p = Path().apply {
            moveTo(w * xStart, h * yFrac)
            quadraticTo(w * 0.50f, h * (yFrac - 0.09f), w * xEnd, h * (yFrac + 0.03f))
        }
        drawPath(
            path = p,
            color = if (idx == 0) accent else fg,
            style = Stroke(width = sw * 0.92f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawTelegramEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val plane = Path().apply {
        moveTo(w * 0.88f, h * 0.16f)
        lineTo(w * 0.10f, h * 0.48f)
        lineTo(w * 0.38f, h * 0.59f)
        lineTo(w * 0.68f, h * 0.84f)
        close()
    }
    drawPath(plane, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawLine(accent, Offset(w * 0.85f, h * 0.19f), Offset(w * 0.38f, h * 0.59f), sw * 0.85f, StrokeCap.Round)
}

private fun DrawScope.drawSnapchatEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val ghost = Path().apply {
        moveTo(w * 0.28f, h * 0.54f)
        cubicTo(w * 0.26f, h * 0.14f, w * 0.74f, h * 0.14f, w * 0.72f, h * 0.54f)
        cubicTo(w * 0.78f, h * 0.64f, w * 0.88f, h * 0.70f, w * 0.80f, h * 0.78f)
        cubicTo(w * 0.68f, h * 0.82f, w * 0.60f, h * 0.88f, w * 0.50f, h * 0.88f)
        cubicTo(w * 0.40f, h * 0.88f, w * 0.32f, h * 0.82f, w * 0.20f, h * 0.78f)
        cubicTo(w * 0.12f, h * 0.70f, w * 0.22f, h * 0.64f, w * 0.28f, h * 0.54f)
        close()
    }
    drawPath(ghost, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(accent, radius = sw * 1.0f, center = Offset(w * 0.50f, h * 0.44f))
}

private fun DrawScope.drawXEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Architectural double-bar geometric X
    drawLine(fg, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.74f, h * 0.84f), sw * 1.15f, StrokeCap.Round)
    drawLine(fg.copy(alpha = 0.7f), Offset(w * 0.28f, h * 0.16f), Offset(w * 0.84f, h * 0.84f), sw * 0.78f, StrokeCap.Round)
    drawLine(fg, Offset(w * 0.82f, h * 0.16f), Offset(w * 0.18f, h * 0.84f), sw * 1.05f, StrokeCap.Round)
    drawCircle(accent, radius = sw * 0.95f, center = Offset(w * 0.82f, h * 0.16f))
}

private fun DrawScope.drawTikTokEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Offset accent echo notehead
    drawCircle(
        color = accent.copy(alpha = 0.85f),
        radius = size.minDimension * 0.17f,
        center = Offset(w * 0.40f, h * 0.69f),
        style = Stroke(width = sw * 0.85f)
    )
    // Primary crisp notehead + vertical stem + curved top flag
    drawCircle(
        color = fg,
        radius = size.minDimension * 0.17f,
        center = Offset(w * 0.36f, h * 0.67f),
        style = Stroke(width = sw)
    )
    val stem = Path().apply {
        moveTo(w * 0.53f, h * 0.67f)
        lineTo(w * 0.53f, h * 0.16f)
        cubicTo(w * 0.57f, h * 0.30f, w * 0.68f, h * 0.36f, w * 0.80f, h * 0.36f)
    }
    drawPath(stem, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawDiscordEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    val mask = Path().apply {
        moveTo(w * 0.24f, h * 0.24f)
        quadraticTo(w * 0.50f, h * 0.18f, w * 0.76f, h * 0.24f)
        cubicTo(w * 0.88f, h * 0.42f, w * 0.90f, h * 0.62f, w * 0.78f, h * 0.78f)
        lineTo(w * 0.64f, h * 0.72f)
        quadraticTo(w * 0.50f, h * 0.78f, w * 0.36f, h * 0.72f)
        lineTo(w * 0.22f, h * 0.78f)
        cubicTo(w * 0.10f, h * 0.62f, w * 0.12f, h * 0.42f, w * 0.24f, h * 0.24f)
        close()
    }
    drawPath(mask, color = fg, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(accent, radius = sw * 1.15f, center = Offset(w * 0.38f, h * 0.52f))
    drawCircle(accent, radius = sw * 1.15f, center = Offset(w * 0.62f, h * 0.52f))
}

private fun DrawScope.drawFacebookEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    drawCircle(
        color = fg.copy(alpha = 0.45f),
        radius = size.minDimension * 0.44f,
        center = Offset(w / 2f, h / 2f),
        style = Stroke(width = sw * 0.75f)
    )
    val fPath = Path().apply {
        moveTo(w * 0.64f, h * 0.22f)
        lineTo(w * 0.56f, h * 0.22f)
        cubicTo(w * 0.46f, h * 0.22f, w * 0.46f, h * 0.32f, w * 0.46f, h * 0.40f)
        lineTo(w * 0.46f, h * 0.84f)
    }
    drawPath(fPath, color = fg, style = Stroke(width = sw * 1.1f, cap = StrokeCap.Round))
    drawLine(fg, Offset(w * 0.36f, h * 0.52f), Offset(w * 0.62f, h * 0.52f), sw * 1.05f, StrokeCap.Round)
    drawCircle(accent, radius = sw * 0.9f, center = Offset(w * 0.68f, h * 0.24f))
}

private fun DrawScope.drawRedditEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Head oval
    drawOval(
        color = fg,
        topLeft = Offset(w * 0.14f, h * 0.36f),
        size = Size(w * 0.72f, h * 0.50f),
        style = Stroke(width = sw)
    )
    // Antenna
    val antenna = Path().apply {
        moveTo(w * 0.50f, h * 0.36f)
        lineTo(w * 0.56f, h * 0.16f)
        lineTo(w * 0.74f, h * 0.20f)
    }
    drawPath(antenna, color = fg, style = Stroke(width = sw * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(accent, radius = sw * 1.15f, center = Offset(w * 0.78f, h * 0.20f))
    // Eyes
    drawCircle(accent, radius = sw * 0.95f, center = Offset(w * 0.37f, h * 0.58f))
    drawCircle(accent, radius = sw * 0.95f, center = Offset(w * 0.63f, h * 0.58f))
}

private fun DrawScope.drawNetflixEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Left and right architectural N pillars + bold signal diagonal
    drawLine(fg, Offset(w * 0.26f, h * 0.14f), Offset(w * 0.26f, h * 0.86f), sw * 1.25f, StrokeCap.Square)
    drawLine(fg, Offset(w * 0.74f, h * 0.14f), Offset(w * 0.74f, h * 0.86f), sw * 1.25f, StrokeCap.Square)
    drawLine(accent, Offset(w * 0.26f, h * 0.16f), Offset(w * 0.74f, h * 0.84f), sw * 1.35f, StrokeCap.Round)
}

private fun DrawScope.drawChromeApertureEmblem(fg: Color, accent: Color, sw: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val outerR = size.minDimension * 0.44f
    val innerR = size.minDimension * 0.18f
    drawCircle(fg, radius = outerR, center = c, style = Stroke(width = sw))
    drawCircle(accent, radius = innerR, center = c, style = Stroke(width = sw))
    // Three 120° tangent aperture spokes
    listOf(-90.0, 30.0, 150.0).forEach { deg ->
        val rad = deg * PI / 180.0
        val start = Offset(
            c.x + (innerR * cos(rad)).toFloat(),
            c.y + (innerR * sin(rad)).toFloat()
        )
        val endRad = (deg + 56.0) * PI / 180.0
        val end = Offset(
            c.x + (outerR * cos(endRad)).toFloat(),
            c.y + (outerR * sin(endRad)).toFloat()
        )
        drawLine(fg, start, end, sw * 0.88f, StrokeCap.Round)
    }
}

private fun DrawScope.drawAiSparkEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // 4-point concave precision AI star
    val star = Path().apply {
        moveTo(w * 0.46f, h * 0.10f)
        quadraticTo(w * 0.48f, h * 0.48f, w * 0.84f, h * 0.50f)
        quadraticTo(w * 0.48f, h * 0.52f, w * 0.46f, h * 0.90f)
        quadraticTo(w * 0.44f, h * 0.52f, w * 0.08f, h * 0.50f)
        quadraticTo(w * 0.44f, h * 0.48f, w * 0.46f, h * 0.10f)
        close()
    }
    drawPath(star, color = fg, style = Stroke(width = sw, join = StrokeJoin.Round))
    // Secondary orbital spark in accent
    val mini = Path().apply {
        moveTo(w * 0.78f, h * 0.12f)
        quadraticTo(w * 0.79f, h * 0.22f, w * 0.90f, h * 0.23f)
        quadraticTo(w * 0.79f, h * 0.24f, w * 0.78f, h * 0.34f)
        quadraticTo(w * 0.77f, h * 0.24f, w * 0.66f, h * 0.23f)
        quadraticTo(w * 0.77f, h * 0.22f, w * 0.78f, h * 0.12f)
        close()
    }
    drawPath(mini, color = accent)
}

private fun DrawScope.drawUpiPayEmblem(fg: Color, accent: Color, sw: Float) {
    val w = size.width
    val h = size.height
    // Precision twin fast-pay directional chevrons (iconic UPI / instant pay motif)
    val leftChevron = Path().apply {
        moveTo(w * 0.24f, h * 0.18f)
        lineTo(w * 0.54f, h * 0.50f)
        lineTo(w * 0.24f, h * 0.82f)
    }
    val rightChevron = Path().apply {
        moveTo(w * 0.52f, h * 0.18f)
        lineTo(w * 0.82f, h * 0.50f)
        lineTo(w * 0.52f, h * 0.82f)
    }
    drawPath(leftChevron, color = fg, style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(rightChevron, color = accent, style = Stroke(width = sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawCameraLensEmblem(fg: Color, accent: Color, sw: Float, thinSw: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val outerR = size.minDimension * 0.44f
    val innerR = size.minDimension * 0.21f
    drawCircle(color = fg, radius = outerR, center = c, style = Stroke(width = sw))
    drawCircle(color = fg.copy(alpha = 0.76f), radius = innerR, center = c, style = Stroke(width = thinSw))
    drawArc(
        color = fg.copy(alpha = 0.36f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(c.x - outerR * 0.68f, c.y - outerR * 0.68f),
        size = Size(outerR * 1.36f, outerR * 1.36f),
        style = Stroke(width = thinSw * 0.8f, cap = StrokeCap.Round)
    )
    drawCircle(
        color = accent,
        radius = sw * 1.15f,
        center = Offset(c.x + outerR * 0.64f, c.y - outerR * 0.64f)
    )
}

private fun DrawScope.drawClockDialEmblem(fg: Color, accent: Color, sw: Float, thinSw: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension * 0.45f
    drawCircle(color = fg, radius = r, center = c, style = Stroke(width = sw))
    // Cardinal 12/3/6/9 ticks
    listOf(0, 90, 180, 270).forEach { deg ->
        val rad = deg * PI / 180.0
        drawLine(
            color = fg.copy(alpha = 0.55f),
            start = Offset(c.x + (r * 0.76f * cos(rad)).toFloat(), c.y + (r * 0.76f * sin(rad)).toFloat()),
            end = Offset(c.x + (r * 0.96f * cos(rad)).toFloat(), c.y + (r * 0.96f * sin(rad)).toFloat()),
            strokeWidth = thinSw * 0.8f,
            cap = StrokeCap.Round
        )
    }
    drawLine(fg, c, Offset(c.x, c.y - r * 0.52f), sw, StrokeCap.Round)
    drawLine(accent, c, Offset(c.x + r * 0.46f, c.y + r * 0.18f), sw * 0.95f, StrokeCap.Round)
    drawCircle(accent, radius = sw * 0.65f, center = c)
}
