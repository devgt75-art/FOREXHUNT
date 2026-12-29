package com.forexhunt

/**
 * Converts visual candle-like candidates into cautious, image-coordinate observations.
 * It never estimates prices or creates trade instructions.
 */
data class ChartObservation(
    val kind: String,
    val x: Int,
    val y: Int,
    val explanation: String
)

data class ChartStudy(
    val observations: List<ChartObservation>,
    val possibleUpperZones: Int,
    val possibleLowerZones: Int
)

object ChartStudyEngine {
    fun analyze(
        candidates: List<CandleCandidate>,
        chartWidth: Int,
        chartHeight: Int
    ): ChartStudy {
        if (candidates.size < 5 || chartWidth <= 0 || chartHeight <= 0) {
            return ChartStudy(emptyList(), 0, 0)
        }

        val ordered = candidates.sortedBy { (it.left + it.right) / 2 }
        val pivots = mutableListOf<ChartObservation>()
        val window = 2
        val minVerticalMove = (chartHeight * 0.025f).toInt().coerceAtLeast(3)

        for (i in window until ordered.size - window) {
            val current = ordered[i]
            val centerY = (current.top + current.bottom) / 2
            val neighbors = (i - window..i + window)
                .filter { it != i }
                .map { (ordered[it].top + ordered[it].bottom) / 2 }
            val average = neighbors.average()
            val x = (current.left + current.right) / 2

            if (neighbors.all { it - centerY >= minVerticalMove }) {
                pivots += ChartObservation(
                    "سقف احتمالی",
                    x,
                    centerY,
                    "این نقطه نسبت به نامزدهای اطراف بالاتر دیده می‌شود؛ تأیید چشمی لازم است."
                )
            } else if (neighbors.all { centerY - it >= minVerticalMove }) {
                pivots += ChartObservation(
                    "کف احتمالی",
                    x,
                    centerY,
                    "این نقطه نسبت به نامزدهای اطراف پایین‌تر دیده می‌شود؛ تأیید چشمی لازم است."
                )
            }
        }

        val upper = clusterLevels(pivots.filter { it.kind == "سقف احتمالی" }.map { it.y }, chartHeight)
        val lower = clusterLevels(pivots.filter { it.kind == "کف احتمالی" }.map { it.y }, chartHeight)
        return ChartStudy(pivots.take(12), upper, lower)
    }

    private fun clusterLevels(values: List<Int>, height: Int): Int {
        if (values.isEmpty()) return 0
        val tolerance = (height * 0.035f).toInt().coerceAtLeast(4)
        val clusters = mutableListOf<Int>()
        values.sorted().forEach { value ->
            val existing = clusters.indexOfFirst { kotlin.math.abs(it - value) <= tolerance }
            if (existing < 0) clusters += value
            else clusters[existing] = (clusters[existing] + value) / 2
        }
        return clusters.size
    }
}
