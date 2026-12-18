package com.ares.ewe.presentation.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Keep thresholds in sync with iOS `ImageBackdrop.swift`.
private const val MaxSide = 64
private const val LightChannel = 235
private const val LightEdgeFraction = 0.85
private const val BlurRadius = 4
private const val BlurPasses = 3

private class BackdropEntry(val image: ImageBitmap?)

/** Remembers each result, including "no backdrop needed", so scrolling does not recompute it. */
private val backdropCache = LruCache<String, BackdropEntry>(300)

/**
 * Blurred fill shown behind product photos that do not match the card shape.
 * Draws nothing when the photo has a white or transparent background.
 * Blurs by hand because `Modifier.blur` needs Android 12.
 */
@Composable
internal fun ImageBackdrop(
    drawable: Drawable,
    cacheKey: String,
    containerAspect: Float,
) {
    val key = "$cacheKey#$containerAspect"
    var entry by remember(key) { mutableStateOf(backdropCache.get(key)) }
    LaunchedEffect(key) {
        if (entry == null) {
            val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return@LaunchedEffect
            entry = withContext(Dispatchers.Default) {
                BackdropEntry(createBackdrop(bitmap, containerAspect)?.asImageBitmap())
            }.also { backdropCache.put(key, it) }
        }
    }
    entry?.image?.let { image ->
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
        )
    }
}

private fun createBackdrop(source: Bitmap, containerAspect: Float): Bitmap? {
    // Coil may return a hardware bitmap, which cannot be drawn on a software canvas.
    var current = if (source.config == Bitmap.Config.ARGB_8888) {
        source
    } else {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    }
    val ratio = MaxSide.toFloat() / maxOf(source.width, source.height)
    val width = (source.width * ratio).toInt().coerceAtLeast(4)
    val height = (source.height * ratio).toInt().coerceAtLeast(4)
    // Halve step by step so every source pixel counts.
    while (current.width >= width * 2 && current.height >= height * 2) {
        current = current.drawOnWhite(current.width / 2, current.height / 2)
    }
    val small = current.drawOnWhite(width, height)

    val pixels = IntArray(width * height)
    small.getPixels(pixels, 0, width, 0, 0, width, height)
    val barsOnSides = source.width.toFloat() / source.height < containerAspect
    if (hasLightEdges(pixels, width, height, barsOnSides)) return null
    return Bitmap.createBitmap(blurPixels(pixels, width, height), width, height, Bitmap.Config.ARGB_8888)
}

private fun Bitmap.drawOnWhite(width: Int, height: Int): Bitmap {
    val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    Canvas(result).apply {
        drawColor(AndroidColor.WHITE)
        drawBitmap(this@drawOnWhite, null, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    return result
}

/** Only checks the two edges that touch the empty bars. */
internal fun hasLightEdges(pixels: IntArray, width: Int, height: Int, barsOnSides: Boolean): Boolean {
    val length = if (barsOnSides) height else width
    var light = 0
    for (i in 0 until length) {
        val first = if (barsOnSides) i * width else i
        val last = if (barsOnSides) i * width + width - 1 else (height - 1) * width + i
        if (isLight(pixels[first])) light++
        if (isLight(pixels[last])) light++
    }
    return light >= length * 2 * LightEdgeFraction
}

private fun isLight(color: Int): Boolean =
    minOf(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF) >= LightChannel

internal fun blurPixels(source: IntArray, width: Int, height: Int): IntArray {
    var input = source
    repeat(BlurPasses) {
        val output = IntArray(input.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var red = 0
                var green = 0
                var blue = 0
                var count = 0
                for (ny in maxOf(0, y - BlurRadius)..minOf(height - 1, y + BlurRadius)) {
                    for (nx in maxOf(0, x - BlurRadius)..minOf(width - 1, x + BlurRadius)) {
                        val color = input[ny * width + nx]
                        red += color shr 16 and 0xFF
                        green += color shr 8 and 0xFF
                        blue += color and 0xFF
                        count++
                    }
                }
                output[y * width + x] = (0xFF shl 24) or
                    ((red / count) shl 16) or
                    ((green / count) shl 8) or
                    (blue / count)
            }
        }
        input = output
    }
    return input
}
