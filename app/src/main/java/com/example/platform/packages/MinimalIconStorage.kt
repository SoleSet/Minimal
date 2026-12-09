package com.example.platform.packages

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Handles:
 * 1. Persisting user-picked gallery photos into private app storage for custom app icons
 *    (so Photo Picker permissions never expire across reboots).
 * 2. Extracting official Android 13+ AdaptiveIconDrawable.monochrome logos (or clean
 *    foreground silhouettes) so ANY newly installed app automatically matches the MINIMAL look.
 */
object MinimalIconStorage {

    private data class MonoEntry(val bitmap: ImageBitmap?)

    private val monoCache = LruCache<String, MonoEntry>(160)
    private val foregroundCache = LruCache<String, MonoEntry>(160)

    /**
     * Copies a picked image from Android Photo Picker into `filesDir/custom_icons/`
     * downsampled to 192x192 PNG and returns the absolute file path, or null on failure.
     */
    suspend fun persistCustomIconPhoto(
        context: Context,
        componentKey: String,
        sourceUri: Uri
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "custom_icons").apply { mkdirs() }
            val safeHash = componentKey.hashCode().toUInt().toString(16)
            val destFile = File(dir, "icon_${safeHash}_${System.currentTimeMillis()}.png")

            // Clean up older icon files for this same app
            dir.listFiles()?.forEach { f ->
                if (f.name.startsWith("icon_${safeHash}_")) {
                    runCatching { f.delete() }
                }
            }

            // Decode bounds first for memory-safe downsampling
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 384) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@runCatching null

            // Center-crop square and resize cleanly to 192x192
            val cropSize = minOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1)
            val cropX = (rawBitmap.width - cropSize) / 2
            val cropY = (rawBitmap.height - cropSize) / 2
            val squared = Bitmap.createBitmap(rawBitmap, cropX, cropY, cropSize, cropSize)
            val scaled = Bitmap.createScaledBitmap(squared, 192, 192, true)

            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (scaled !== squared) scaled.recycle()
            if (squared !== rawBitmap) squared.recycle()
            rawBitmap.recycle()

            destFile.absolutePath
        }.getOrNull()
    }

    /**
     * Extracts an app's official Android 13+ `<monochrome>` adaptive icon layer if available.
     * When [allowForegroundFallback] is true, falls back to the adaptive foreground or full icon
     * so every installed app can be styled into a cohesive MINIMAL monochrome tile.
     */
    suspend fun loadAdaptiveMonochromeLayer(
        context: Context,
        app: InstalledApp,
        allowForegroundFallback: Boolean
    ): ImageBitmap? {
        val cache = if (allowForegroundFallback) foregroundCache else monoCache
        cache.get(app.componentKey)?.let { return it.bitmap }

        return withContext(Dispatchers.IO) {
            val drawable = resolveRawIconDrawable(context, app)
            val extracted: ImageBitmap? = if (drawable != null) {
                extractLayerBitmap(drawable, allowForegroundFallback)
            } else {
                null
            }
            cache.put(app.componentKey, MonoEntry(extracted))
            extracted
        }
    }

    private fun resolveRawIconDrawable(context: Context, app: InstalledApp): Drawable? {
        val lApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        val handle = app.userHandle
        if (lApps != null && handle != null) {
            val fromLauncher = runCatching {
                val info = lApps.resolveActivity(android.content.Intent().setComponent(app.componentName), handle)
                info?.getIcon(0)
            }.getOrNull()
            if (fromLauncher != null) return fromLauncher
        }
        return runCatching { context.packageManager.getActivityIcon(app.componentName) }.getOrNull()
            ?: runCatching { context.packageManager.getApplicationIcon(app.packageName) }.getOrNull()
    }

    private fun extractLayerBitmap(drawable: Drawable, allowForegroundFallback: Boolean): ImageBitmap? {
        return runCatching {
            val targetDrawable: Drawable? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
                val mono = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    drawable.monochrome
                } else {
                    null
                }
                when {
                    mono != null -> mono
                    allowForegroundFallback -> drawable.foreground ?: drawable
                    else -> null
                }
            } else {
                if (allowForegroundFallback) drawable else null
            }

            if (targetDrawable == null) return@runCatching null

            val sizePx = 128
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            // AdaptiveIconDrawable layers are 108dp canvas with 72dp safe zone — expand bounds slightly
            // so the visible glyph fills the MINIMAL tile cleanly without looking tiny.
            val isAdaptiveLayer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable
            if (isAdaptiveLayer) {
                val bleed = (sizePx * 0.22f).toInt()
                targetDrawable.setBounds(-bleed, -bleed, sizePx + bleed, sizePx + bleed)
            } else {
                val pad = (sizePx * 0.08f).toInt()
                targetDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
            }
            targetDrawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }
}
