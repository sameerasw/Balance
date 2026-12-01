package com.sameerasw.balance.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import com.sameerasw.balance.R
import kotlin.math.ceil

// Draws widget text with the app's Google Sans Flex, which RemoteViews text can't use directly.
object WidgetText {
    enum class Style(
        val variation: String,
    ) {
        // Wider and heavier, for the balance digits.
        AMOUNT("'wdth' 125, 'wght' 650, 'ROND' 100"),
        LABEL("'wdth' 100, 'wght' 500, 'ROND' 100"),
    }

    fun render(
        context: Context,
        text: String,
        sizeSp: Float,
        color: Int,
        style: Style,
    ): Bitmap {
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ResourcesCompat.getFont(context, R.font.google_sans_flex)
                fontVariationSettings = style.variation
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, context.resources.displayMetrics)
                this.color = color
            }
        val metrics = paint.fontMetrics
        val width = ceil(paint.measureText(text)).toInt().coerceAtLeast(1)
        val height = ceil(metrics.descent - metrics.ascent).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, 0f, -metrics.ascent, paint)
        return bitmap
    }
}
