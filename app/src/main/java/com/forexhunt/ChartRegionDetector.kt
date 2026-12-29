package com.forexhunt

import android.graphics.Bitmap
import kotlin.math.max

data class ChartRegion(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val confidencePercent: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Estimates the chart's visually active rectangle from screenshot pixels.
 * This is a rough crop suggestion, not reliable chart/candle recognition.
 */
object ChartRegionDetector {
    fun detect(bitmap: Bitmap): ChartRegion? {
        if (bitmap.width < 40 || bitmap.height < 40) return null

        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val cornerSamples = listOf(
            pixels[0],
            pixels[w - 1],
            pixels[(h - 1) * w],
            pixels[h * w - 1]
        )
        val bg = intArrayOf(
            cornerSamples.map { (it shr 16) and 255 }.average().toInt(),
            cornerSamples.map { (it shr 8) and 255 }.average().toInt(),
            cornerSamples.map { it and 255 }.average().toInt()
        )

        val rowInk = IntArray(h)
        val colInk = IntArray(w)
        val colorDistanceThreshold = 34

        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = pixels[y * w + x]
                val r = (p shr 16) and 255
                val g = (p shr 8) and 255
                val b = p and 255
                val distance = kotlin.math.abs(r - bg[0]) +
                    kotlin.math.abs(g - bg[1]) + kotlin.math.abs(b - bg[2])
                if (distance > colorDistanceThreshold) {
                    rowInk[y]++
                    colInk[x]++
                }
            }
        }

        val rowThreshold = max(3, (w * 0.012f).toInt())
        val colThreshold = max(3, (h * 0.012f).toInt())
        val top = rowInk.indexOfFirst { it >= rowThreshold }
        val bottom = rowInk.indexOfLast { it >= rowThreshold }
        val left = colInk.indexOfFirst { it >= colThreshold }
        val right = colInk.indexOfLast { it >= colThreshold }

        if (top < 0 || bottom <= top || left < 0 || right <= left) return null
        val regionWidth = right - left + 1
        val regionHeight = bottom - top + 1
        if (regionWidth < w * 0.25f || regionHeight < h * 0.2f) return null

        val density = (rowInk.slice(top..bottom).average() / w * 100).toInt()
        val confidence = density.coerceIn(0, 100)
        return ChartRegion(left, top, right + 1, bottom + 1, confidence)
    }
}
