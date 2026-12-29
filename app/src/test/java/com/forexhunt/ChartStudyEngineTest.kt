package com.forexhunt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartStudyEngineTest {
    @Test
    fun detectsPossibleLocalHighAndLowFromImageCoordinates() {
        val centers = listOf(80, 70, 20, 65, 75, 120, 95, 85, 90)
        val candidates = centers.mapIndexed { index, center ->
            CandleCandidate(
                left = index * 10,
                top = center - 2,
                right = index * 10 + 3,
                bottom = center + 2,
                colorHint = if (index % 2 == 0) "green-dominant" else "red-dominant"
            )
        }

        val result = ChartStudyEngine.analyze(candidates, 120, 200)

        assertTrue(result.observations.any { it.kind == "سقف احتمالی" })
        assertTrue(result.observations.any { it.kind == "کف احتمالی" })
    }

    @Test
    fun refusesToInferStructureFromTooFewCandidates() {
        val candidates = listOf(
            CandleCandidate(1, 10, 4, 20, "green-dominant"),
            CandleCandidate(11, 12, 14, 22, "red-dominant")
        )

        val result = ChartStudyEngine.analyze(candidates, 100, 100)

        assertTrue(result.observations.isEmpty())
        assertEquals(0, result.possibleUpperZones)
        assertEquals(0, result.possibleLowerZones)
    }
}
