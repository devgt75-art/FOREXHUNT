package com.forexhunt

import android.graphics.Bitmap
import kotlin.math.max

data class CandleCandidate(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val colorHint: String
)

object CandleCandidateDetector {
    /**
     * Finds narrow vertical groups of red/green pixels that may be candle bodies or wicks.
     * Horizontal chart lines and indicators can also be detected; results are candidates only.
     */
    fun detect(bitmap: Bitmap, region: ChartRegion? = null): List<CandleCandidate> {
        val x0 = (region?.left ?: 0).coerceIn(0, bitmap.width - 1)
        val y0 = (region?.top ?: 0).coerceIn(0, bitmap.height - 1)
        val x1 = (region?.right ?: bitmap.width).coerceIn(x0 + 1, bitmap.width)
        val y1 = (region?.bottom ?: bitmap.height).coerceIn(y0 + 1, bitmap.height)
        val width = x1 - x0
        val height = y1 - y0
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, x0, y0, width, height)

        val hits = IntArray(width)
        val minY = IntArray(width) { height }
        val maxY = IntArray(width) { -1 }
        val greenHits = IntArray(width)
        val redHits = IntArray(width)

        for (x in 0 until width) {
            for (y in 0 until height) {
                val p = pixels[y * width + x]
                val r = (p shr 16) and 255
                val g = (p shr 8) and 255
                val b = p and 255
                val isGreen = g > 105 && g > r * 1.22 && g > b * 1.08
                val isRed = r > 125 && r > g * 1.28 && r > b * 1.18
                if (isGreen || isRed) {
                    hits[x]++
                    minY[x] = minOf(minY[x], y)
                    maxY[x] = maxOf(maxY[x], y)
                    if (isGreen) greenHits[x]++ else redHits[x]++
                }
            }
        }

        val minColumnHits = max(1, (height * 0.006f).toInt())
        val candidates = mutableListOf<CandleCandidate>()
        var x = 0
        while (x < width) {
            if (hits[x] < minColumnHits) {
                x++
                continue
            }
            val start = x
            var top = minY[x]
            var bottom = maxY[x]
            var green = greenHits[x]
            var red = redHits[x]
            x++
            while (x < width && hits[x] >= minColumnHits) {
                top = minOf(top, minY[x])
                bottom = maxOf(bottom, maxY[x])
                green += greenHits[x]
                red += redHits[x]
                x++
            }
            val span = x - start
            val verticalSpan = bottom - top + 1
            // Exclude very broad horizontal regions; keep narrow, vertically extended marks.
            if (span <= max(12, width / 35) && verticalSpan >= max(4, height / 45)) {
                candidates += CandleCandidate(
                    left = x0 + start,
                    top = y0 + top,
                    right = x0 + x,
                    bottom = y0 + bottom + 1,
                    colorHint = if (green >= red) "green-dominant" else "red-dominant"
                )
            }
        }
        return candidates
    }
}
