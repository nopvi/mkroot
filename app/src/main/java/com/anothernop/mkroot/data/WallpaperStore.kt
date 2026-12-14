package com.anothernop.mkroot.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

object WallpaperStore {

    private const val DIR = "wallpaper"
    private const val FILE_NAME = "wallpaper.img"
    private const val MAX_DIMENSION = 1080

    fun wallpaperFile(context: Context): File =
        File(File(context.filesDir, DIR).apply { mkdirs() }, FILE_NAME)

    fun hasWallpaper(context: Context): Boolean = wallpaperFile(context).let { it.exists() && it.length() > 0 }

    suspend fun importFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val dest = wallpaperFile(context)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { input.copyTo(it) }
            } ?: return@withContext false
            dest.length() > 0
        } catch (_: Exception) {
            false
        }
    }

    fun delete(context: Context): Boolean = runCatching { wallpaperFile(context).delete() }.getOrDefault(false)


    suspend fun loadBitmap(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val file = wallpaperFile(context)
        if (!file.exists() || file.length() == 0L) return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
        var sample = 1
        var w = bounds.outWidth
        var h = bounds.outHeight
        while (max(w, h) > MAX_DIMENSION) {
            sample *= 2
            w /= 2; h /= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }.getOrNull()
    }


    fun extractSeedColor(bitmap: Bitmap): Color? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null
        val stepX = max(1, width / 72)
        val stepY = max(1, height / 128)
        val buckets = HashMap<Int, LongArray>()
        val hsv = FloatArray(3)
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val px = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(px)
                val g = android.graphics.Color.green(px)
                val b = android.graphics.Color.blue(px)
                android.graphics.Color.RGBToHSV(r, g, b, hsv)
                if (hsv[1] > 0.18f && hsv[2] > 0.18f && hsv[2] < 0.92f) {
                    val bucket = (hsv[0] / 15f).toInt().coerceIn(0, 23)
                    val acc = buckets.getOrPut(bucket) { LongArray(4) }
                    acc[0] += 1; acc[1] += r; acc[2] += g; acc[3] += b
                }
                x += stepX
            }
            y += stepY
        }
        val best = buckets.values.maxByOrNull { it[0] } ?: return null
        val count = best[0].toFloat()
        if (count == 0f) return null
        return Color(
            red = (best[1] / count).toInt().coerceIn(0, 255),
            green = (best[2] / count).toInt().coerceIn(0, 255),
            blue = (best[3] / count).toInt().coerceIn(0, 255),
        )
    }

}

object FolkSeeds {
    val presets: Map<String, Color> = mapOf(
        "indigo" to Color(0xFF5B5BD6),
        "violet" to Color(0xFF8B5CF6),
        "teal" to Color(0xFF0F766E),
        "green" to Color(0xFF3E8E41),
        "orange" to Color(0xFFE07B24),
        "rose" to Color(0xFFD6456B),
    )

    fun colorFor(name: String): Color = presets[name] ?: presets.getValue("indigo")
}

fun Color.toStoredArgb(): Int = toArgb()
