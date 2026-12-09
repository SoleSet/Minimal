package com.example.platform.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import com.example.R
import com.example.core.preferences.AccentPreset
import com.example.core.preferences.MinimalPreferences
import com.example.core.preferences.WallpaperPreset
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Handles reliable local persistence of user-picked gallery wallpapers (so temporary
 * Android Photo Picker URI permissions never expire) and native WallpaperManager updates.
 */
object MinimalWallpaperHelper {

    private const val WALLPAPER_PREFIX = "minimal_custom_wallpaper_"

    /**
     * Copies the picked gallery image into app-private storage with a unique filename so
     * Compose/Coil always reloads the new image immediately and persists across reboots.
     */
    suspend fun persistPickedWallpaper(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }

                val maxDim = 2400
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                // Clean up previous custom wallpaper copies
                context.filesDir.listFiles()
                    ?.filter { it.name.startsWith(WALLPAPER_PREFIX) }
                    ?.forEach { runCatching { it.delete() } }

                val outFile = File(context.filesDir, "${WALLPAPER_PREFIX}${System.currentTimeMillis()}.jpg")
                FileOutputStream(outFile).use { fos ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                decoded.recycle()
                Uri.fromFile(outFile).toString()
            }.getOrNull()
        }

    /**
     * Renders or loads the selected MINIMAL wallpaper preset and applies it natively via
     * Android WallpaperManager to Home, Lock Screen, or both.
     */
    suspend fun applyWallpaperToSystem(
        context: Context,
        preferences: MinimalPreferences,
        flag: Int
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            val bitmap = decodeOrRenderWallpaperBitmap(context, preferences)
            wm.setBitmap(bitmap, null, true, flag)
            true
        }.getOrDefault(false)
    }

    private fun decodeOrRenderWallpaperBitmap(
        context: Context,
        preferences: MinimalPreferences
    ): Bitmap {
        val blackFallback = {
            Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888).apply {
                eraseColor(AndroidColor.BLACK)
            }
        }
        return when (preferences.wallpaperPreset) {
            WallpaperPreset.OBSIDIAN_GRID ->
                BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_obsidian_grid_1796552069609)
                    ?: blackFallback()
            WallpaperPreset.MONOCHROME_WAVE ->
                BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_monochrome_wave_1796552069499)
                    ?: blackFallback()
            WallpaperPreset.LUNAR_ECLIPSE ->
                BitmapFactory.decodeResource(context.resources, R.drawable.img_wallpaper_lunar_eclipse_1796552070873)
                    ?: blackFallback()
            WallpaperPreset.KINETIC_MATRIX ->
                renderKineticMatrixBitmap(preferences.accentPreset)
            WallpaperPreset.LIQUID_AURORA ->
                renderLiquidAuroraBitmap(preferences.accentPreset)
            WallpaperPreset.CUSTOM_PHOTO -> {
                val uriStr = preferences.customWallpaperUri
                val decoded = if (!uriStr.isNullOrBlank()) {
                    val uri = Uri.parse(uriStr)
                    if (uri.scheme == "file" && uri.path != null) {
                        BitmapFactory.decodeFile(uri.path)
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }
                } else null
                decoded ?: blackFallback()
            }
            WallpaperPreset.PURE_BLACK,
            WallpaperPreset.SYSTEM_LIVE -> blackFallback()
        }
    }

    private fun renderKineticMatrixBitmap(accent: AccentPreset): Bitmap {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(AndroidColor.BLACK)

        val accentColor = accent.argb.toInt()
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.72f,
                h * 0.28f,
                w * 0.85f,
                intArrayOf(
                    (accentColor and 0x00FFFFFF) or 0x44000000,
                    0x14FFFFFF,
                    0x00000000
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glowPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val spacing = 42f
        val cols = (w / spacing).toInt()
        val rows = (h / spacing).toInt()
        for (r in 0..rows) {
            for (c in 0..cols) {
                val x = c * spacing + spacing * 0.5f
                val y = r * spacing + spacing * 0.5f
                val dx = (x - w * 0.72f) / w
                val dy = (y - h * 0.28f) / h
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                val intensity = (1f - dist * 1.45f).coerceIn(0.08f, 1f)
                dotPaint.color = if (dist < 0.24f && (r + c) % 3 == 0) {
                    (accentColor and 0x00FFFFFF) or ((intensity * 190).toInt() shl 24)
                } else {
                    0x00FFFFFF or ((intensity * 95).toInt() shl 24)
                }
                canvas.drawCircle(x, y, 2.2f + intensity * 2.8f, dotPaint)
            }
        }
        return bmp
    }

    private fun renderLiquidAuroraBitmap(accent: AccentPreset): Bitmap {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFF040406.toInt(), 0xFF0E1016.toInt(), 0xFF020204.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), basePaint)

        val accentColor = accent.argb.toInt()
        val ribbon1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.22f, h * 0.22f, w * 0.9f,
                intArrayOf(
                    (accentColor and 0x00FFFFFF) or 0x58000000,
                    0x12FFFFFF,
                    0x00000000
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), ribbon1)

        val ribbon2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.82f, h * 0.72f, w * 0.95f,
                intArrayOf(0x38D4D4E0, 0x1071717A, 0x00000000),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), ribbon2)
        return bmp
    }
}
