package com.example.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.platform.packages.InstalledApp

/**
 * Original built-in MINIMAL Custom Icon Pack.
 * Renders cohesive, precision-engineered monochrome icons for every installed app,
 * with smart category detection, signature geometric Canvas icons for flagship apps,
 * a refined typographic monogram fallback, and per-app manual overrides.
 */
data class MinimalCustomGlyph(
    val id: String,
    val label: String,
    val vector: ImageVector? = null,
    val hasAccentDot: Boolean = false
)

object MinimalCustomIconCatalog {

    const val KEY_AUTO: String = ""
    const val KEY_MONOGRAM: String = "monogram"
    const val KEY_SYSTEM: String = "system"

    val glyphs: List<MinimalCustomGlyph> = listOf(
        MinimalCustomGlyph("phone", "Phone", Icons.Outlined.Call),
        MinimalCustomGlyph("messages", "Messages", Icons.Outlined.ChatBubbleOutline),
        MinimalCustomGlyph("chat", "Chat", Icons.Outlined.Forum),
        MinimalCustomGlyph("camera", "Camera", Icons.Outlined.PhotoCamera, hasAccentDot = true),
        MinimalCustomGlyph("gallery", "Photos", Icons.Outlined.Image),
        MinimalCustomGlyph("browser", "Browser", Icons.Outlined.Language),
        MinimalCustomGlyph("mail", "Mail", Icons.Outlined.MailOutline),
        MinimalCustomGlyph("calendar", "Calendar", Icons.Outlined.CalendarToday),
        MinimalCustomGlyph("clock", "Clock", Icons.Outlined.Schedule, hasAccentDot = true),
        MinimalCustomGlyph("settings", "Settings", Icons.Outlined.Settings),
        MinimalCustomGlyph("calculator", "Calc", Icons.Outlined.Calculate),
        MinimalCustomGlyph("notes", "Notes", Icons.Outlined.Description),
        MinimalCustomGlyph("contacts", "Contacts", Icons.Outlined.Contacts),
        MinimalCustomGlyph("music", "Music", Icons.Outlined.Headphones),
        MinimalCustomGlyph("audio", "Audio", Icons.Outlined.GraphicEq),
        MinimalCustomGlyph("video", "Video", Icons.Outlined.PlayCircleOutline, hasAccentDot = true),
        MinimalCustomGlyph("maps", "Maps", Icons.Outlined.Explore),
        MinimalCustomGlyph("travel", "Transit", Icons.Outlined.DirectionsCar),
        MinimalCustomGlyph("weather", "Weather", Icons.Outlined.WbSunny),
        MinimalCustomGlyph("files", "Files", Icons.Outlined.Folder),
        MinimalCustomGlyph("cloud", "Cloud", Icons.Outlined.CloudQueue),
        MinimalCustomGlyph("store", "Store", Icons.Outlined.Storefront),
        MinimalCustomGlyph("wallet", "Wallet", Icons.Outlined.AccountBalanceWallet),
        MinimalCustomGlyph("shopping", "Shop", Icons.Outlined.ShoppingBag),
        MinimalCustomGlyph("social", "Social", Icons.Outlined.AlternateEmail),
        MinimalCustomGlyph("terminal", "Code", Icons.Outlined.Terminal),
        MinimalCustomGlyph("games", "Games", Icons.Outlined.SportsEsports),
        MinimalCustomGlyph("health", "Health", Icons.Outlined.FavoriteBorder, hasAccentDot = true),
        MinimalCustomGlyph("books", "Books", Icons.Outlined.AutoStories),
        MinimalCustomGlyph("news", "News", Icons.Outlined.Newspaper),
        MinimalCustomGlyph("recorder", "Recorder", Icons.Outlined.MicNone, hasAccentDot = true),
        MinimalCustomGlyph("radio", "Radio", Icons.Outlined.Radio),
        MinimalCustomGlyph("security", "Security", Icons.Outlined.Shield),
        MinimalCustomGlyph("translate", "Translate", Icons.Outlined.Translate),
        MinimalCustomGlyph("torch", "Torch", Icons.Outlined.FlashlightOn),
        MinimalCustomGlyph("energy", "Power", Icons.Outlined.Bolt, hasAccentDot = true),
        MinimalCustomGlyph("work", "Work", Icons.Outlined.WorkOutline),
        MinimalCustomGlyph("apps", "Utility", Icons.Outlined.Apps)
    )

    private val glyphById = glyphs.associateBy { it.id }

    fun findById(id: String?): MinimalCustomGlyph? = id?.let { glyphById[it] }

    /**
     * Automatically matches any installed Android app to its closest MINIMAL custom glyph
     * based on package name and display label. Returns null when the app should use our
     * bespoke typographic Monogram icon.
     */
    fun resolveAutoGlyph(app: InstalledApp): MinimalCustomGlyph? {
        val text = "${app.packageName.lowercase()} ${app.originalLabel.lowercase()} ${app.displayLabel.lowercase()}"
        val id = when {
            text.containsAny("dialer", "telecom", "phone", "call") && !text.contains("phonepe") -> "phone"
            text.containsAny("whatsapp", "telegram", "signal", "discord", "slack", "messenger", "viber", "wechat") -> "chat"
            text.containsAny("mms", "messaging", "sms", "messages") -> "messages"
            text.containsAny("camera", "gcam", "opencamera", "lens") -> "camera"
            text.containsAny("photos", "gallery", "album", "quickpic", "simplemobiletools.gallery") -> "gallery"
            text.containsAny("chrome", "firefox", "brave", "edge", "opera", "duckduckgo", "browser", "vivaldi", "via") -> "browser"
            text.containsAny("gmail", "outlook", "protonmail", "thunderbird", "spark", "mail", "inbox") -> "mail"
            text.containsAny("calendar", "agenda", "schedule") -> "calendar"
            text.containsAny("deskclock", "clock", "alarm", "timer", "stopwatch") -> "clock"
            text.containsAny("settings", "preferences", "tweak") -> "settings"
            text.containsAny("calculator", "calc") -> "calculator"
            text.containsAny("keep", "notes", "notion", "obsidian", "memo", "todo", "tasks", "evernote", "docs", "word") -> "notes"
            text.containsAny("contacts", "people") -> "contacts"
            text.containsAny("spotify", "music", "tidal", "soundcloud", "ytmusic", "poweramp", "podcast", "shazam") -> "music"
            text.containsAny("youtube", "netflix", "primevideo", "disney", "vlc", "mxtech", "plex", "twitch", "video", "player") -> "video"
            text.containsAny("maps", "waze", "navigation", "earth", "compass", "gps") -> "maps"
            text.containsAny("uber", "lyft", "ola", "rapido", "transit", "flight", "airline", "rail") -> "travel"
            text.containsAny("weather", "forecast", "meteo", "climate") -> "weather"
            text.containsAny("drive", "dropbox", "onedrive", "icloud", "nextcloud", "mega") -> "cloud"
            text.containsAny("files", "documentsui", "explorer", "filemanager", "zarchiver", "pdf") -> "files"
            text.containsAny("vending", "finsky", "fdroid", "aurora", "play store", "appstore", "store") -> "store"
            text.containsAny("wallet", "gpay", "phonepe", "paytm", "paypal", "venmo", "revolut", "bank", "finance", "upi", "pay") -> "wallet"
            text.containsAny("amazon", "flipkart", "ebay", "shop", "myntra", "zomato", "swiggy", "doordash") -> "shopping"
            text.containsAny("instagram", "twitter", "x.android", "facebook", "reddit", "threads", "tiktok", "snapchat", "linkedin", "mastodon", "bluesky") -> "social"
            text.containsAny("termux", "github", "vscode", "terminal", "ssh", "git", "code", "studio") -> "terminal"
            text.containsAny("game", "steam", "minecraft", "roblox", "chess", "pubg", "cod") -> "games"
            text.containsAny("health", "fit", "strava", "workout", "step", "sleep", "meditat") -> "health"
            text.containsAny("kindle", "books", "audible", "reader", "epub") -> "books"
            text.containsAny("news", "medium", "substack", "pocket", "flipboard") -> "news"
            text.containsAny("recorder", "voice", "mic", "soundrecorder") -> "recorder"
            text.containsAny("radio", "fmradio", "tunein") -> "radio"
            text.containsAny("authenticator", "bitwarden", "1password", "keepass", "vpn", "wireguard", "mullvad", "security", "vault") -> "security"
            text.containsAny("translate", "duolingo", "dict") -> "translate"
            text.containsAny("flashlight", "torch") -> "torch"
            text.containsAny("battery", "charge", "minimal") -> "energy"
            text.containsAny("teams", "zoom", "meet", "office", "work") -> "work"
            else -> null
        }
        return id?.let { glyphById[it] }
    }

    private fun String.containsAny(vararg tokens: String): Boolean =
        tokens.any { this.contains(it) }
}

/**
 * Renders an authentic MINIMAL custom icon tile with architectural hairline border,
 * precision monochrome iconography (or bespoke geometric Canvas art / typographic monogram),
 * and subtle signal accent micro-dot details.
 */
@Composable
fun MinimalCustomIconBadge(
    appLabel: String,
    glyph: MinimalCustomGlyph?,
    shape: Shape,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val extended = LocalMinimalColors.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = extended.hairline
    val glyphColor = MaterialTheme.colorScheme.onSurface
    val accentColor = extended.signalAccent

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(iconSize)
            .clip(shape)
            .background(surfaceColor)
            .border(0.75.dp, borderColor, shape)
    ) {
        when (glyph?.id) {
            "camera" -> {
                // Signature geometric MINIMAL lens icon with tiny optical red glint
                Canvas(modifier = Modifier.fillMaxSize().padding(iconSize * 0.22f)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.44f
                    val innerR = size.minDimension * 0.20f
                    drawCircle(
                        color = glyphColor,
                        radius = outerR,
                        center = c,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        color = glyphColor.copy(alpha = 0.72f),
                        radius = innerR,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 1.8.dp.toPx(),
                        center = Offset(c.x + outerR * 0.62f, c.y - outerR * 0.62f)
                    )
                }
            }
            "clock" -> {
                // Signature precision geometric MINIMAL dial with accent minute hand
                Canvas(modifier = Modifier.fillMaxSize().padding(iconSize * 0.22f)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.46f
                    drawCircle(
                        color = glyphColor,
                        radius = r,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawLine(
                        color = glyphColor,
                        start = c,
                        end = Offset(c.x, c.y - r * 0.56f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = accentColor,
                        start = c,
                        end = Offset(c.x + r * 0.46f, c.y + r * 0.16f),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            else -> {
                if (glyph?.vector != null) {
                    Icon(
                        imageVector = glyph.vector,
                        contentDescription = appLabel,
                        tint = glyphColor,
                        modifier = Modifier.size(iconSize * 0.52f)
                    )
                    if (glyph.hasAccentDot) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = accentColor,
                                radius = 1.7.dp.toPx(),
                                center = Offset(size.width * 0.76f, size.height * 0.24f)
                            )
                        }
                    }
                } else {
                    // Bespoke MINIMAL typographic monogram with precision corner micro-dot
                    val initial = appLabel.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = glyphColor.copy(alpha = 0.28f),
                            radius = 1.3.dp.toPx(),
                            center = Offset(size.width * 0.76f, size.height * 0.24f)
                        )
                    }
                    Text(
                        text = initial,
                        fontFamily = extended.clockFontFamily,
                        fontSize = (iconSize.value * 0.42f).sp,
                        fontWeight = FontWeight.Medium,
                        color = glyphColor
                    )
                }
            }
        }
    }
}
