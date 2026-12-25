package com.rotinafitness.app

import com.rotinafitness.app.domain.importer.ExerciseFuzzyMatcher
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExerciseFuzzyMatcherTest {

    private val catalog = ExerciseCatalogSeed.exercises

    @Test
    fun matchesAbbreviationsAndUnaccentedNames() {
        val cases = listOf(
            "supino reto barra" to "barbell-bench-press",
            "puxada frente" to "lat-pulldown",
            "leg 45" to "leg-press-45",
            "triceps polia" to "triceps-pushdown",
            "agachamento livre" to "barbell-back-squat",
            "elevacao lateral" to "dumbbell-lateral-raise",
            "supino inclinado halter" to "incline-dumbbell-press"
        )

        for ((raw, expectedSlug) in cases) {
            val result = ExerciseFuzzyMatcher.match(raw, catalog)
            assertNotNull("Esperava match para '$raw'", result)
            assertEquals("Slug incorreto para '$raw'", expectedSlug, result?.guide?.slug)
        }
    }

    @Test
    fun normalizesAccentsAndPunctuation() {
        val normalized = ExerciseFuzzyMatcher.normalize("Tríceps (Polia) — Corda!")
        assertEquals("triceps polia corda", normalized)
    }
}
