package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure Colorless Glass Translucent Engine:
 * Applies ONLY a colorless (desaturated) frosted glass translucent effect
 * strictly inside the app icon's exact original silhouette.
 * - Never alters shapes
 * - Never replaces logos
 * - Never adds boxed plates or colored tints
 */
class TranslucentIconEngine(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    private val cache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    suspend fun getTranslucentIcon(
        packageName: String,
        sizePx: Int = 192
    ): Bitmap = withContext(Dispatchers.Default) {
        val safeSize = sizePx.coerceIn(24, 512)
        val key = "${packageName}_glass_$safeSize"
        cache.get(key)?.let { return@withContext it }

        val drawable = runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
        val rendered = applyPureTranslucentEffect(drawable, safeSize)
        cache.put(key, rendered)
        rendered
    }

    fun applyPureTranslucentEffect(
        drawable: Drawable?,
        sizePx: Int,
        opacity: Float = DEFAULT_TRANSLUCENT_OPACITY
    ): Bitmap {
        val safeSize = sizePx.coerceIn(24, 512)
        val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        if (drawable == null) return out

        val canvas = Canvas(out)
        val safeDrawable = runCatching { drawable.mutate() }.getOrDefault(drawable)

        // 1. Render original icon at exact 1:1 bounds into offscreen buffer
        val source = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val srcCanvas = Canvas(source)
        safeDrawable.setBounds(0, 0, safeSize, safeSize)
        safeDrawable.draw(srcCanvas)

        // 2. Desaturate completely (0% color) + crisp frosted glass luminance/contrast lift
        val grayscaleMatrix = ColorMatrix().apply { setSaturation(0f) }
        val glassLiftMatrix = ColorMatrix(
            floatArrayOf(
                1.08f, 0f, 0f, 0f, 22f,
                0f, 1.08f, 0f, 0f, 22f,
                0f, 0f, 1.08f, 0f, 22f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        grayscaleMatrix.postConcat(glassLiftMatrix)

        val glassBuffer = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val glassCanvas = Canvas(glassBuffer)
        val filterPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayscaleMatrix)
        }
        glassCanvas.drawBitmap(source, 0f, 0f, filterPaint)
        source.recycle()

        // 3. Delicate colorless frosted glass reflection sheen strictly clipped to original silhouette
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            shader = RadialGradient(
                safeSize * 0.26f,
                safeSize * 0.20f,
                safeSize * 0.88f,
                Color.argb(82, 255, 255, 255),
                Color.argb(12, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        glassCanvas.drawRect(0f, 0f, safeSize.toFloat(), safeSize.toFloat(), sheenPaint)

        // 4. Composite final colorless glass icon with pure translucency
        val alphaPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (opacity.coerceIn(0.30f, 0.90f) * 255f).toInt()
        }
        canvas.drawBitmap(glassBuffer, 0f, 0f, alphaPaint)
        glassBuffer.recycle()

        return out
    }

    fun clearCache() {
        cache.evictAll()
    }

    companion object {
        // Matches mask_translucent_alpha.png DST_OUT math (alpha=92 erased -> ~0.64 opacity remaining)
        const val DEFAULT_TRANSLUCENT_OPACITY = 0.64f
    }
}
