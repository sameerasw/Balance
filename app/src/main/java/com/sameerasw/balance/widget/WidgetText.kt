package com.sameerasw.balance.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextPaint
import android.text.TextUtils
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
        maxWidthDp: Float = Float.MAX_VALUE,
    ): Bitmap {
        val paint =
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = ResourcesCompat.getFont(context, R.font.google_sans_flex)
                fontVariationSettings = style.variation
                textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sizeSp, context.resources.displayMetrics)
                this.color = color
            }
        val maxWidth = maxWidthDp * context.resources.displayMetrics.density
        val textWidth = paint.measureText(text)
        if (textWidth > maxWidth && style == Style.AMOUNT) paint.textSize *= maxWidth / textWidth
        val shown = if (style == Style.LABEL) TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString() else text
        val metrics = paint.fontMetrics
        val width = ceil(paint.measureText(shown)).toInt().coerceAtLeast(1)
        val height = ceil(metrics.descent - metrics.ascent).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(shown, 0f, -metrics.ascent, paint)
        return bitmap
    }
}
