package com.example.core.design

import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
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

enum class MinimalIconCategory(val displayName: String) {
    ALL("All"),
    GAMES("Games"),
    SOCIAL("Social & Chat"),
    MEDIA("Media & AI"),
    TOOLS("Tools")
}

enum class MinimalIconFrameStyle(val id: String, val displayName: String) {
    CLASSIC("classic", "Classic"),
    TACTICAL("tactical", "Tactical HUD"),
    DOUBLE_HALO("halo", "Double Halo"),
    DOT_MATRIX("matrix", "Dot Matrix"),
    SLASH("slash", "Cyber Slash"),
    SOLID("solid", "Solid Fill");

    companion object {
        fun fromId(id: String?): MinimalIconFrameStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class MinimalIconAccent(val id: String, val displayName: String, val argb: Long?) {
    DEFAULT("default", "Theme", null),
    SIGNAL_RED("red", "Signal Red", 0xFFFF3B30),
    EMERALD("emerald", "Emerald", 0xFF22C55E),
    AMBER("amber", "Gold", 0xFFF59E0B),
    CYAN("cyan", "Cyan", 0xFF06B6D4),
    ACID_LIME("lime", "Acid Lime", 0xFFC8FF00),
    VIOLET("violet", "Violet", 0xFFA855F7),
    BLUE("blue", "Cobalt", 0xFF3B82F6);

    fun resolveColor(fallback: Color): Color = argb?.let { Color(it) } ?: fallback

    companion object {
        fun fromId(id: String?): MinimalIconAccent =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Custom Icon Maker specification serialized cleanly into AppMetadataEntity.customIconKey.
 * Allows crafting a unique MINIMAL icon for ANY newly installed app or game on the device.
 */
data class CustomIconMakerSpec(
    val glyphId: String? = null,
    val customText: String = "",
    val frameStyle: MinimalIconFrameStyle = MinimalIconFrameStyle.CLASSIC,
    val accent: MinimalIconAccent = MinimalIconAccent.DEFAULT
) {
    fun encode(): String {
        val safeText = customText.trim().replace("|", "").replace("=", "").take(3).uppercase()
        val safeGlyph = glyphId?.replace("|", "")?.replace("=", "").orEmpty()
        return "${MinimalCustomIconCatalog.MAKER_PREFIX}glyph=$safeGlyph|text=$safeText|frame=${frameStyle.id}|color=${accent.id}"
    }

    companion object {
        fun parse(raw: String?): CustomIconMakerSpec? {
            if (raw.isNullOrBlank() || !raw.startsWith(MinimalCustomIconCatalog.MAKER_PREFIX)) return null
            val payload = raw.removePrefix(MinimalCustomIconCatalog.MAKER_PREFIX)
            val map = payload.split("|").mapNotNull { token ->
                val idx = token.indexOf('=')
                if (idx > 0) token.substring(0, idx) to token.substring(idx + 1) else null
            }.toMap()
            return CustomIconMakerSpec(
                glyphId = map["glyph"]?.takeIf { it.isNotBlank() },
                customText = map["text"].orEmpty().take(3),
                frameStyle = MinimalIconFrameStyle.fromId(map["frame"]),
                accent = MinimalIconAccent.fromId(map["color"])
            )
        }
    }
}

data class MinimalCustomGlyph(
    val id: String,
    val label: String,
    val category: MinimalIconCategory,
    val vector: ImageVector? = null,
    val hasAccentDot: Boolean = false,
    val defaultFrame: MinimalIconFrameStyle = MinimalIconFrameStyle.CLASSIC
)

object MinimalCustomIconCatalog {

    const val KEY_AUTO: String = ""
    const val KEY_MONOGRAM: String = "monogram"
    const val KEY_SYSTEM: String = "system"
    const val KEY_ADAPTIVE_MONO: String = "adaptive_mono"
    const val MAKER_PREFIX: String = "maker:"
    const val PHOTO_PREFIX: String = "photo:"
    const val PHOTO_MONO_PREFIX: String = "photo_mono:"

    val glyphs: List<MinimalCustomGlyph> = listOf(
        // ── GAMES (9 bespoke Canvas emblems) ─────────────────────────────────────────────────────
        MinimalCustomGlyph("game_freefire", "Free Fire", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.TACTICAL),
        MinimalCustomGlyph("game_pubg", "PUBG / BGMI", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.TACTICAL),
        MinimalCustomGlyph("game_cod", "COD Mobile", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.TACTICAL),
        MinimalCustomGlyph("game_fps", "FPS / Scope", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.TACTICAL),
        MinimalCustomGlyph("game_moba", "MOBA / RPG", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.SLASH),
        MinimalCustomGlyph("game_racing", "Racing", MinimalIconCategory.GAMES, defaultFrame = MinimalIconFrameStyle.SLASH),
        MinimalCustomGlyph("game_sandbox", "Sandbox", MinimalIconCategory.GAMES),
        MinimalCustomGlyph("game_strategy", "Chess / Royal", MinimalIconCategory.GAMES),
        MinimalCustomGlyph("games", "Arcade", MinimalIconCategory.GAMES, Icons.Outlined.SportsEsports),

        // ── FLAGSHIP SOCIAL & CHAT ───────────────────────────────────────────────────────────────
        MinimalCustomGlyph("whatsapp", "WhatsApp", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("instagram", "Instagram", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("telegram", "Telegram", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("snapchat", "Snapchat", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("twitter_x", "X / Twitter", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("discord", "Discord", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("facebook", "Facebook", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("reddit", "Reddit", MinimalIconCategory.SOCIAL),
        MinimalCustomGlyph("phone", "Phone", MinimalIconCategory.SOCIAL, Icons.Outlined.Call),
        MinimalCustomGlyph("messages", "Messages", MinimalIconCategory.SOCIAL, Icons.Outlined.ChatBubbleOutline),
        MinimalCustomGlyph("chat", "Chat", MinimalIconCategory.SOCIAL, Icons.Outlined.Forum),
        MinimalCustomGlyph("contacts", "Contacts", MinimalIconCategory.SOCIAL, Icons.Outlined.Contacts),
        MinimalCustomGlyph("mail", "Mail", MinimalIconCategory.SOCIAL, Icons.Outlined.MailOutline),
        MinimalCustomGlyph("social", "Social", MinimalIconCategory.SOCIAL, Icons.Outlined.AlternateEmail),

        // ── FLAGSHIP MEDIA, WEB & AI ─────────────────────────────────────────────────────────────
        MinimalCustomGlyph("youtube", "YouTube", MinimalIconCategory.MEDIA),
        MinimalCustomGlyph("spotify", "Spotify", MinimalIconCategory.MEDIA),
        MinimalCustomGlyph("tiktok", "TikTok", MinimalIconCategory.MEDIA),
        MinimalCustomGlyph("netflix", "Netflix", MinimalIconCategory.MEDIA),
        MinimalCustomGlyph("ai_spark", "AI / GPT", MinimalIconCategory.MEDIA),
        MinimalCustomGlyph("camera", "Camera", MinimalIconCategory.MEDIA, Icons.Outlined.PhotoCamera, hasAccentDot = true),
        MinimalCustomGlyph("gallery", "Photos", MinimalIconCategory.MEDIA, Icons.Outlined.Image),
        MinimalCustomGlyph("music", "Music", MinimalIconCategory.MEDIA, Icons.Outlined.Headphones),
        MinimalCustomGlyph("audio", "Audio", MinimalIconCategory.MEDIA, Icons.Outlined.GraphicEq),
        MinimalCustomGlyph("video", "Video", MinimalIconCategory.MEDIA, Icons.Outlined.PlayCircleOutline, hasAccentDot = true),
        MinimalCustomGlyph("recorder", "Recorder", MinimalIconCategory.MEDIA, Icons.Outlined.MicNone, hasAccentDot = true),
        MinimalCustomGlyph("radio", "Radio", MinimalIconCategory.MEDIA, Icons.Outlined.Radio),
        MinimalCustomGlyph("books", "Books", MinimalIconCategory.MEDIA, Icons.Outlined.AutoStories),
        MinimalCustomGlyph("news", "News", MinimalIconCategory.MEDIA, Icons.Outlined.Newspaper),

        // ── TOOLS, FINANCE & PRODUCTIVITY ────────────────────────────────────────────────────────
        MinimalCustomGlyph("chrome", "Chrome", MinimalIconCategory.TOOLS),
        MinimalCustomGlyph("upi_pay", "UPI / Pay", MinimalIconCategory.TOOLS),
        MinimalCustomGlyph("clock", "Clock", MinimalIconCategory.TOOLS, Icons.Outlined.Schedule, hasAccentDot = true),
        MinimalCustomGlyph("browser", "Browser", MinimalIconCategory.TOOLS, Icons.Outlined.Language),
        MinimalCustomGlyph("calendar", "Calendar", MinimalIconCategory.TOOLS, Icons.Outlined.CalendarToday),
        MinimalCustomGlyph("settings", "Settings", MinimalIconCategory.TOOLS, Icons.Outlined.Settings),
        MinimalCustomGlyph("calculator", "Calc", MinimalIconCategory.TOOLS, Icons.Outlined.Calculate),
        MinimalCustomGlyph("notes", "Notes", MinimalIconCategory.TOOLS, Icons.Outlined.Description),
        MinimalCustomGlyph("maps", "Maps", MinimalIconCategory.TOOLS, Icons.Outlined.Explore),
        MinimalCustomGlyph("travel", "Transit", MinimalIconCategory.TOOLS, Icons.Outlined.DirectionsCar),
        MinimalCustomGlyph("weather", "Weather", MinimalIconCategory.TOOLS, Icons.Outlined.WbSunny),
        MinimalCustomGlyph("files", "Files", MinimalIconCategory.TOOLS, Icons.Outlined.Folder),
        MinimalCustomGlyph("cloud", "Cloud", MinimalIconCategory.TOOLS, Icons.Outlined.CloudQueue),
        MinimalCustomGlyph("store", "Store", MinimalIconCategory.TOOLS, Icons.Outlined.Storefront),
        MinimalCustomGlyph("wallet", "Wallet", MinimalIconCategory.TOOLS, Icons.Outlined.AccountBalanceWallet),
        MinimalCustomGlyph("shopping", "Shop", MinimalIconCategory.TOOLS, Icons.Outlined.ShoppingBag),
        MinimalCustomGlyph("terminal", "Code", MinimalIconCategory.TOOLS, Icons.Outlined.Terminal),
        MinimalCustomGlyph("health", "Health", MinimalIconCategory.TOOLS, Icons.Outlined.FavoriteBorder, hasAccentDot = true),
        MinimalCustomGlyph("security", "Security", MinimalIconCategory.TOOLS, Icons.Outlined.Shield),
        MinimalCustomGlyph("translate", "Translate", MinimalIconCategory.TOOLS, Icons.Outlined.Translate),
        MinimalCustomGlyph("torch", "Torch", MinimalIconCategory.TOOLS, Icons.Outlined.FlashlightOn),
        MinimalCustomGlyph("energy", "Power", MinimalIconCategory.TOOLS, Icons.Outlined.Bolt, hasAccentDot = true),
        MinimalCustomGlyph("work", "Work", MinimalIconCategory.TOOLS, Icons.Outlined.WorkOutline),
        MinimalCustomGlyph("apps", "Utility", MinimalIconCategory.TOOLS, Icons.Outlined.Apps)
    )

    private val glyphById = glyphs.associateBy { it.id }

    fun findById(id: String?): MinimalCustomGlyph? = id?.let { glyphById[it] }

    /**
     * Automatically matches any installed app or game — including brand-new apps — to its
     * bespoke MINIMAL icon using package signature, app name, and Android ApplicationInfo.category.
     * Returns null when the app should use Auto-Monochrome or Smart 2-Letter Monogram.
     */
    fun resolveAutoGlyph(app: InstalledApp): MinimalCustomGlyph? {
        val pkg = app.packageName.lowercase()
        val text = "$pkg ${app.originalLabel.lowercase()} ${app.displayLabel.lowercase()}"
        val id = when {
            // ── 1. FLAGSHIP GAMES ────────────────────────────────────────────────────────────────
            text.containsAny(
                "freefire", "free fire", "dts.freefire", "garena.ff", "ff max", "ffmax"
            ) -> "game_freefire"
            text.containsAny(
                "pubg", "bgmi", "battlegrounds", "tencent.ig", "pubg.imobile", "pubg.krmobile", "newstate"
            ) -> "game_pubg"
            text.containsAny(
                "callofduty", "call of duty", "codm", "warzone", "activision.call"
            ) -> "game_cod"
            text.containsAny(
                "valorant", "standoff", "fortnite", "apex", "criticalops", "bloodstrike",
                "deltaforce", "delta force", "moderncombat", "sniper", "farlight", "arena breakout",
                "bullet echo", "shadowgun", "shooter"
            ) -> "game_fps"
            text.containsAny(
                "mobilelegends", "mlbb", "genshin", "honkai", "wuthering", "wildrift", "brawlstars",
                "clashofclans", "clashroyale", "clash of clans", "clash royale", "supercell",
                "dota", "diablo", "honor of kings", "league of legends", "shadow fight", "mortal kombat"
            ) -> "game_moba"
            text.containsAny(
                "asphalt", "needforspeed", "nfs", "realracing", "real racing", "hillclimb",
                "carx", "drift", "forza", "f1 mobile", "csr2", "beach buggy", "racing", "motorsport"
            ) -> "game_racing"
            text.containsAny(
                "minecraft", "roblox", "terraria", "craftsman", "loki craft", "mini world", "sandbox"
            ) -> "game_sandbox"
            text.containsAny(
                "chess", "lichess", "ludo", "carrom", "sudoku", "solitaire", "uno", "poker",
                "8ballpool", "8 ball", "monopoly", "candy crush", "royal match"
            ) -> "game_strategy"

            // ── 2. FLAGSHIP APPS ─────────────────────────────────────────────────────────────────
            text.containsAny("whatsapp", "com.whatsapp", "w4b") -> "whatsapp"
            text.containsAny("instagram", "com.instagram", "barcelona") -> "instagram"
            text.containsAny("youtube", "revanced", "newpipe", "smarttube") && !text.contains("music") -> "youtube"
            text.containsAny("spotify", "com.spotify") -> "spotify"
            text.containsAny("telegram", "org.telegram", "nekogram", "plus.messenger") -> "telegram"
            text.containsAny("snapchat", "com.snapchat") -> "snapchat"
            pkg.contains("twitter") || text.containsAny("twitter", "x.android", " x ") -> "twitter_x"
            text.containsAny("tiktok", "musically", "ugc.trill") -> "tiktok"
            text.containsAny("discord", "com.discord") -> "discord"
            text.containsAny("facebook", "katana", "fb.lite", "meta") && !text.contains("messenger") -> "facebook"
            text.containsAny("reddit", "com.reddit", "boostforreddit", "rif") -> "reddit"
            text.containsAny("netflix", "com.netflix") -> "netflix"
            text.containsAny(
                "chatgpt", "openai", "gemini", "bard", "claude", "anthropic", "perplexity",
                "deepseek", "grok", "copilot", "poe", "character.ai"
            ) -> "ai_spark"
            text.containsAny(
                "gpay", "paisa", "phonepe", "paytm", "bhim", "cred", "upi", "navi", "bharatpe", "fampay"
            ) -> "upi_pay"
            pkg.contains("chrome") || text.contains("chrome") -> "chrome"

            // ── 3. GENERAL CATEGORY KEYWORDS ─────────────────────────────────────────────────────
            text.containsAny("dialer", "telecom", "phone", "call", "truecaller") && !text.contains("phonepe") -> "phone"
            text.containsAny("signal", "slack", "messenger", "viber", "wechat", "line", "imo", "hike") -> "chat"
            text.containsAny("mms", "messaging", "sms", "messages") -> "messages"
            text.containsAny("camera", "gcam", "opencamera", "lens", "procam") -> "camera"
            text.containsAny("photos", "gallery", "album", "quickpic", "simplemobiletools.gallery", "aves") -> "gallery"
            text.containsAny("firefox", "brave", "edge", "opera", "duckduckgo", "browser", "vivaldi", "via", "arc", "kiwi") -> "browser"
            text.containsAny("gmail", "outlook", "protonmail", "thunderbird", "spark", "mail", "inbox", "yahoo") -> "mail"
            text.containsAny("calendar", "agenda", "schedule") -> "calendar"
            text.containsAny("deskclock", "clock", "alarm", "timer", "stopwatch") -> "clock"
            text.containsAny("settings", "preferences", "tweak") -> "settings"
            text.containsAny("calculator", "calc") -> "calculator"
            text.containsAny("keep", "notes", "notion", "obsidian", "memo", "todo", "tasks", "evernote", "docs", "word", "sheets") -> "notes"
            text.containsAny("contacts", "people") -> "contacts"
            text.containsAny("ytmusic", "music", "tidal", "soundcloud", "poweramp", "podcast", "shazam", "gaana", "jiosaavn", "wynk", "apple.android.music") -> "music"
            text.containsAny("primevideo", "disney", "hotstar", "jiocinema", "sonyliv", "vlc", "mxtech", "plex", "twitch", "crunchyroll", "video", "player") -> "video"
            text.containsAny("maps", "waze", "navigation", "earth", "compass", "gps") -> "maps"
            text.containsAny("uber", "lyft", "ola", "rapido", "indrive", "transit", "irctc", "flight", "airline", "rail", "makemytrip") -> "travel"
            text.containsAny("weather", "forecast", "meteo", "climate", "accuweather") -> "weather"
            text.containsAny("drive", "dropbox", "onedrive", "icloud", "nextcloud", "mega", "terabox", "digilocker") -> "cloud"
            text.containsAny("files", "documentsui", "explorer", "filemanager", "zarchiver", "rar", "pdf", "adobe.reader", "solidexplorer") -> "files"
            text.containsAny("vending", "finsky", "fdroid", "aurora", "play store", "appstore", "store", "taptap", "apkpure") -> "store"
            text.containsAny("wallet", "paypal", "venmo", "revolut", "bank", "finance", "hdfc", "sbi", "icici", "axis", "kotak", "groww", "zerodha", "binance") -> "wallet"
            text.containsAny("amazon", "flipkart", "ebay", "shop", "myntra", "meesho", "ajio", "zomato", "swiggy", "blinkit", "zepto", "doordash", "nykaa") -> "shopping"
            text.containsAny("threads", "linkedin", "mastodon", "bluesky", "pinterest", "quora", "tumblr") -> "social"
            text.containsAny("termux", "github", "vscode", "terminal", "ssh", "git", "code", "studio", "acode", "replit") -> "terminal"
            text.containsAny("game", "steam", "playgames", "xbox", "playstation", "epic", "subway", "temple run", "gta", "ea.gp", "gameloft", "zynga", "miniclip", "arcade") -> "games"
            text.containsAny("health", "fit", "strava", "workout", "step", "sleep", "meditat", "nothing.x", "samsung.health") -> "health"
            text.containsAny("kindle", "books", "audible", "reader", "epub", "wattpad", "webtoon") -> "books"
            text.containsAny("news", "medium", "substack", "pocket", "flipboard", "inshorts", "dailyhunt") -> "news"
            text.containsAny("recorder", "voice", "mic", "soundrecorder") -> "recorder"
            text.containsAny("radio", "fmradio", "tunein") -> "radio"
            text.containsAny("authenticator", "bitwarden", "1password", "keepass", "vpn", "wireguard", "mullvad", "protonvpn", "cloudflare", "security", "vault", "antivirus") -> "security"
            text.containsAny("translate", "duolingo", "dict") -> "translate"
            text.containsAny("flashlight", "torch") -> "torch"
            text.containsAny("battery", "charge", "accubattery", "minimal") -> "energy"
            text.containsAny("teams", "zoom", "meet", "office", "work", "classroom", "canva", "figma") -> "work"

            // ── 4. UNIVERSAL ANDROID APP CATEGORY FALLBACK (for any brand-new app or game!) ─────
            else -> resolveFromAndroidCategory(app.appCategory)
        }
        return id?.let { glyphById[it] }
    }

    private fun resolveFromAndroidCategory(category: Int): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || category < 0) return null
        return when (category) {
            ApplicationInfo.CATEGORY_GAME -> "games"
            ApplicationInfo.CATEGORY_AUDIO -> "music"
            ApplicationInfo.CATEGORY_VIDEO -> "video"
            ApplicationInfo.CATEGORY_IMAGE -> "gallery"
            ApplicationInfo.CATEGORY_SOCIAL -> "social"
            ApplicationInfo.CATEGORY_NEWS -> "news"
            ApplicationInfo.CATEGORY_MAPS -> "maps"
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "work"
            else -> null
        }
    }

    /**
     * Generates a clean 1–2 character monogram from any app name:
     * "Free Fire" -> "FF", "WhatsApp" -> "WA", "PUBG Mobile" -> "PM", "Chrome" -> "C".
     */
    fun smartMonogramText(appLabel: String): String {
        val cleaned = appLabel.trim()
        if (cleaned.isEmpty()) return "#"
        val words = cleaned.split(Regex("[\\s\\-_.:/]+")).filter { it.isNotBlank() }
        if (words.size >= 2) {
            val a = words[0].firstOrNull { it.isLetterOrDigit() }
            val b = words[1].firstOrNull { it.isLetterOrDigit() }
            if (a != null && b != null) {
                return "${a.uppercaseChar()}${b.uppercaseChar()}"
            }
        }
        // Check camelCase like "WhatsApp" or "FreeFire"
        val capitals = cleaned.filter { it.isUpperCase() }
        if (capitals.length in 2..3) {
            return capitals.take(2)
        }
        return cleaned.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
    }

    private fun String.containsAny(vararg tokens: String): Boolean =
        tokens.any { this.contains(it) }
}

/**
 * Renders an upgraded MINIMAL architectural custom icon tile with obsidian metallic surface
 * gradient, optional tactical/halo/matrix/slash frame overlays, bespoke Canvas artwork,
 * custom user text badges, or refined smart monograms.
 */
@Composable
fun MinimalCustomIconBadge(
    appLabel: String,
    glyph: MinimalCustomGlyph?,
    shape: Shape,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    frameStyle: MinimalIconFrameStyle = glyph?.defaultFrame ?: MinimalIconFrameStyle.CLASSIC,
    accentOverride: MinimalIconAccent = MinimalIconAccent.DEFAULT,
    customBadgeText: String? = null
) {
    val extended = LocalMinimalColors.current
    val baseSurface = MaterialTheme.colorScheme.surface
    val baseSurfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val borderColor = extended.hairline
    val resolvedAccent = accentOverride.resolveColor(extended.signalAccent)
    val isSolid = frameStyle == MinimalIconFrameStyle.SOLID

    val glyphColor = when {
        isSolid -> Color(0xFF0A0A0A)
        accentOverride != MinimalIconAccent.DEFAULT && (glyph == null || !customBadgeText.isNullOrBlank()) -> resolvedAccent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val tileBrush = if (isSolid) {
        Brush.verticalGradient(
            colors = listOf(
                resolvedAccent,
                resolvedAccent.copy(alpha = 0.84f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                baseSurfaceVariant.copy(alpha = 0.72f),
                baseSurface
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(iconSize)
            .clip(shape)
            .background(tileBrush)
            .border(
                width = if (isSolid) 0.dp else 0.85.dp,
                color = if (accentOverride != MinimalIconAccent.DEFAULT && !isSolid) {
                    resolvedAccent.copy(alpha = 0.42f)
                } else {
                    borderColor
                },
                shape = shape
            )
    ) {
        // Optional architectural frame overlay
        if (frameStyle != MinimalIconFrameStyle.CLASSIC && !isSolid) {
            MinimalIconFrameOverlay(
                frameStyle = frameStyle,
                accentColor = resolvedAccent,
                lineColor = glyphColor.copy(alpha = 0.34f)
            )
        }

        val badgeText = customBadgeText?.trim()?.takeIf { it.isNotEmpty() }
        when {
            badgeText != null -> {
                val scaleFactor = when (badgeText.length) {
                    1 -> 0.42f
                    2 -> 0.33f
                    else -> 0.25f
                }
                Text(
                    text = badgeText.uppercase(),
                    fontFamily = extended.clockFontFamily,
                    fontSize = (iconSize.value * scaleFactor).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (badgeText.length > 1) 0.4.sp else 0.sp,
                    color = glyphColor,
                    maxLines = 1
                )
            }
            glyph != null && glyph.id in BESPOKE_GLYPH_IDS -> {
                BespokeMinimalGlyphCanvas(
                    glyphId = glyph.id,
                    glyphColor = glyphColor,
                    accentColor = if (isSolid) Color(0xFF0A0A0A).copy(alpha = 0.75f) else resolvedAccent,
                    iconSize = iconSize
                )
            }
            glyph?.vector != null -> {
                Icon(
                    imageVector = glyph.vector,
                    contentDescription = appLabel,
                    tint = glyphColor,
                    modifier = Modifier.size(iconSize * 0.50f)
                )
                if (glyph.hasAccentDot && !isSolid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = resolvedAccent,
                            radius = (size.minDimension * 0.055f).coerceIn(1.5f, 3.2f),
                            center = Offset(size.width * 0.76f, size.height * 0.24f)
                        )
                    }
                }
            }
            else -> {
                // Smart 1-2 character architectural monogram with precision accent micro-dot
                val monogram = MinimalCustomIconCatalog.smartMonogramText(appLabel)
                if (!isSolid) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = resolvedAccent.copy(alpha = 0.72f),
                            radius = (size.minDimension * 0.045f).coerceIn(1.3f, 2.8f),
                            center = Offset(size.width * 0.77f, size.height * 0.23f)
                        )
                    }
                }
                Text(
                    text = monogram,
                    fontFamily = extended.clockFontFamily,
                    fontSize = (iconSize.value * if (monogram.length == 1) 0.41f else 0.32f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = glyphColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun MinimalIconFrameOverlay(
    frameStyle: MinimalIconFrameStyle,
    accentColor: Color,
    lineColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = (size.minDimension * 0.042f).coerceIn(1.1f, 2.4f)
        when (frameStyle) {
            MinimalIconFrameStyle.TACTICAL -> {
                // Crisp gaming HUD corner reticles
                val inset = size.minDimension * 0.13f
                val arm = size.minDimension * 0.16f
                // Top-left
                drawLine(accentColor.copy(alpha = 0.85f), Offset(inset, inset + arm), Offset(inset, inset), stroke, StrokeCap.Round)
                drawLine(accentColor.copy(alpha = 0.85f), Offset(inset, inset), Offset(inset + arm, inset), stroke, StrokeCap.Round)
                // Top-right
                drawLine(lineColor, Offset(w - inset - arm, inset), Offset(w - inset, inset), stroke, StrokeCap.Round)
                drawLine(lineColor, Offset(w - inset, inset), Offset(w - inset, inset + arm), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(lineColor, Offset(inset, h - inset - arm), Offset(inset, h - inset), stroke, StrokeCap.Round)
                drawLine(lineColor, Offset(inset, h - inset), Offset(inset + arm, h - inset), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(accentColor.copy(alpha = 0.85f), Offset(w - inset - arm, h - inset), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
                drawLine(accentColor.copy(alpha = 0.85f), Offset(w - inset, h - inset - arm), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
            }
            MinimalIconFrameStyle.DOUBLE_HALO -> {
                drawCircle(
                    color = accentColor.copy(alpha = 0.38f),
                    radius = size.minDimension * 0.41f,
                    center = Offset(w / 2f, h / 2f),
                    style = Stroke(width = stroke * 0.9f)
                )
            }
            MinimalIconFrameStyle.DOT_MATRIX -> {
                val dotR = (size.minDimension * 0.028f).coerceIn(1.0f, 2.0f)
                val positions = listOf(
                    Offset(w * 0.22f, h * 0.16f),
                    Offset(w * 0.32f, h * 0.16f),
                    Offset(w * 0.68f, h * 0.84f),
                    Offset(w * 0.78f, h * 0.84f)
                )
                positions.forEachIndexed { i, pos ->
                    drawCircle(
                        color = if (i == 0 || i == 3) accentColor.copy(alpha = 0.8f) else lineColor,
                        radius = dotR,
                        center = pos
                    )
                }
            }
            MinimalIconFrameStyle.SLASH -> {
                drawLine(
                    color = accentColor.copy(alpha = 0.72f),
                    start = Offset(w * 0.68f, h * 0.06f),
                    end = Offset(w * 0.94f, h * 0.32f),
                    strokeWidth = stroke * 1.35f,
                    cap = StrokeCap.Round
                )
            }
            else -> Unit
        }
    }
}
