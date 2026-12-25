package com.sameerasw.balance.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.min

// The spending donut, drawn the same way in the summary sheet and in the widget. All sizes are in pixels.
class SpendingRing(
    private val size: Float,
    private val stroke: Float,
    private val gap: Float,
    private val corner: Float,
    private val minLength: Float,
) {
    private val outer = size / 2
    private val middle = outer - stroke / 2
    private val circumference = (2 * PI * middle).toFloat()

    // [slices] are fractions of the whole with their colours. [progress] sweeps the ring in.
    fun draw(
        canvas: Canvas,
        slices: List<Pair<Float, Int>>,
        trackColor: Int,
        progress: Float = 1f,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (slices.isEmpty()) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke
            paint.color = trackColor
            canvas.drawCircle(outer, outer, middle, paint)
            return
        }
        val spacing = if (slices.size > 1) gap else 0f
        val lengths = arcLengths(slices.map { it.first }, circumference - spacing * slices.size, minLength)
        paint.style = Paint.Style.FILL_AND_STROKE
        paint.strokeJoin = Paint.Join.ROUND
        var start = spacing / 2
        slices.forEachIndexed { index, (_, color) ->
            paint.color = color
            drawSlice(canvas, paint, start * progress, lengths[index] * progress, isWhole = slices.size == 1)
            start += lengths[index] + spacing
        }
    }

    // A smaller shape with a round outline, which rounds its corners without limiting how thin it can get.
    private fun drawSlice(
        canvas: Canvas,
        paint: Paint,
        start: Float,
        length: Float,
        isWhole: Boolean,
    ) {
        if (length <= 0f) return
        val radius = if (isWhole) 0f else minOf(corner, length / 2, stroke / 2)
        val startAngle = -90f + degrees(start + radius)
        val sweep = degrees(length - radius * 2).coerceIn(MIN_SWEEP, MAX_SWEEP)
        val path =
            Path().apply {
                arcTo(ring(outer - radius), startAngle, sweep)
                arcTo(ring(outer - stroke + radius), startAngle + sweep, -sweep)
                close()
            }
        paint.strokeWidth = radius * 2
        canvas.drawPath(path, paint)
    }

    private fun degrees(length: Float): Float = length / circumference * 360f

    private fun ring(radius: Float) = RectF(outer - radius, outer - radius, outer + radius, outer + radius)

    companion object {
        private const val MIN_SWEEP = 0.01f
        private const val MAX_SWEEP = 359.99f

        // Shares [available] by fraction, giving tiny slices [minLength] at the expense of the larger ones.
        fun arcLengths(
            fractions: List<Float>,
            available: Float,
            minLength: Float,
        ): List<Float> {
            val floor = min(minLength, available / fractions.size)
            var small = emptySet<Int>()
            while (true) {
                val rest = available - floor * small.size
                val restFractions = fractions.filterIndexed { index, _ -> index !in small }.sum()
                val lengths = fractions.mapIndexed { index, fraction -> if (index in small) floor else rest * fraction / restFractions }
                val newlySmall = lengths.indices.filter { it !in small && lengths[it] < floor }
                if (newlySmall.isEmpty() || small.size + newlySmall.size == fractions.size) return lengths
                small = small + newlySmall
            }
        }
    }
}
