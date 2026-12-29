package com.forexhunt

import android.graphics.Bitmap
import kotlin.math.max

/**
 * Lightweight offline image heuristic.
 * It only counts colored vertical regions that may resemble candle marks.
 * It does not infer price, direction, or trading decisions.
 */
data class ChartImageStats(
    val width: Int,
    val height: Int,
    val candidateColumns: Int,
    val coloredPixelRatio: Int
)

object ChartImageAnalyzer {
    fun inspect(source: Bitmap): ChartImageStats {
        val maxSide = 700
        val scale = maxOf(
            1f,
            source.width.toFloat() / maxSide,
            source.height.toFloat() / maxSide
        )
        val width = max(1, (source.width / scale).toInt())
        val height = max(1, (source.height / scale).toInt())
        val bitmap = Bitmap.createScaledBitmap(source, width, height, true)
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var coloredPixels = 0
        val activeColumns = BooleanArray(width)
        val threshold = max(2, (height * 0.012f).toInt())

        for (x in 0 until width) {
            var columnHits = 0
            for (y in 0 until height) {
                val color = pixels[y * width + x]
                val red = (color shr 16) and 0xff
                val green = (color shr 8) and 0xff
                val blue = color and 0xff

                val greenCandleLike = green > 105 && green > red * 1.22 && green > blue * 1.08
                val redCandleLike = red > 125 && red > green * 1.28 && red > blue * 1.18
                if (greenCandleLike || redCandleLike) {
                    columnHits++
                    coloredPixels++
                }
            }
            activeColumns[x] = columnHits >= threshold
        }

        var groups = 0
        var inGroup = false
        for (active in activeColumns) {
            if (active && !inGroup) groups++
            inGroup = active
        }

        val ratio = if (width * height == 0) 0
        else (coloredPixels * 100f / (width * height)).toInt()

        if (bitmap !== source) bitmap.recycle()
        return ChartImageStats(width, height, groups, ratio)
    }
}
