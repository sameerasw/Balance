package com.sameerasw.balance.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.components.richColor
import kotlin.math.max

object WidgetGraphics {
    private const val AVATAR_SCALE = 2f
    private val avatars = LruCache<String, Bitmap>(40)

    fun categoryAvatar(
        context: Context,
        category: Category,
        fallbackTitle: String,
        sizeDp: Float,
    ): Bitmap {
        // Sharing one bitmap per type keeps the widget well under the size limit for updates
        val key = "${category.id}_${category.imageUri}_${category.color}_${category.name}_${fallbackTitle}_$sizeDp"
        avatars.get(key)?.let { return it }
        return drawAvatar(context, category, fallbackTitle, (sizeDp * AVATAR_SCALE).toInt()).also { avatars.put(key, it) }
    }

    private fun drawAvatar(
        context: Context,
        category: Category,
        fallbackTitle: String,
        size: Int,
    ): Bitmap {
        val radius = size / 2f
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val image = category.imageUri?.let { decode(it, size) }
        if (image != null) {
            val scale = size.toFloat() / minOf(image.width, image.height)
            paint.shader =
                BitmapShader(image, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                    setLocalMatrix(
                        Matrix().apply {
                            setScale(scale, scale)
                            postTranslate((size - image.width * scale) / 2, (size - image.height * scale) / 2)
                        },
                    )
                }
            canvas.drawCircle(radius, radius, radius, paint)
            return bitmap
        }
        paint.color = category.pastelColor.toArgb()
        canvas.drawCircle(radius, radius, radius, paint)
        val initial = category.initial.ifEmpty { fallbackTitle.trim().take(1).uppercase() }
        paint.apply {
            color = category.richColor.toArgb()
            typeface = ResourcesCompat.getFont(context, R.font.google_sans_flex)
            fontVariationSettings = WidgetText.Style.AMOUNT.variation
            textSize = size * 0.45f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(initial, radius, radius - (paint.ascent() + paint.descent()) / 2, paint)
        return bitmap
    }

    // Each slice is a fraction of the ring and its colour; whatever they leave over shows the track.
    fun donut(
        context: Context,
        slices: List<Pair<Float, Int>>,
        trackColor: Int,
        sizeDp: Float,
    ): Bitmap {
        val size = (sizeDp * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
        val stroke = size * 0.13f
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bounds = RectF(stroke / 2, stroke / 2, size - stroke / 2, size - stroke / 2)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
                color = trackColor
            }
        canvas.drawOval(bounds, paint)
        // Round caps stick out past the arc's ends by half the stroke
        val cap = Math.toDegrees((stroke / 2 / (bounds.width() / 2)).toDouble()).toFloat()
        val inset = cap + GAP_DEGREES / 2
        var start = -90f
        slices.forEach { (fraction, sliceColor) ->
            val sweep = fraction * 360f
            if (sweep > inset * 2) {
                paint.color = sliceColor
                canvas.drawArc(bounds, start + inset, max(sweep - inset * 2, 0.1f), false, paint)
            }
            start += sweep
        }
        return bitmap
    }

    // One rounded bar per value, the last one highlighted
    fun bars(
        context: Context,
        values: List<Long>,
        color: Int,
        widthDp: Float,
        heightDp: Float,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val width = (widthDp * density).toInt().coerceAtLeast(1)
        val height = (heightDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val gap = BAR_GAP_DP * density
        val barWidth = (width - gap * (values.size - 1)) / values.size
        val radius = barWidth / 2
        val largest = max(values.maxOrNull() ?: 0L, 1L)
        values.forEachIndexed { index, value ->
            val barHeight = max(height * (value.toFloat() / largest), barWidth)
            val left = index * (barWidth + gap)
            paint.alpha = if (index == values.lastIndex) 255 else 90
            canvas.drawRoundRect(left, height - barHeight, left + barWidth, height.toFloat(), radius, radius, paint)
        }
        return bitmap
    }

    private fun decode(
        path: String,
        size: Int,
    ): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        options.inSampleSize = (minOf(options.outWidth, options.outHeight) / size).coerceAtLeast(1)
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, options)
    }

    private const val GAP_DEGREES = 4f
    private const val BAR_GAP_DP = 6f
}
