package com.rotinafitness.app

import com.rotinafitness.app.domain.importer.WhatsAppWorkoutParser
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WhatsAppWorkoutParserTest {

    private val catalog = ExerciseCatalogSeed.exercises

    @Test
    fun parsesMultiDayWhatsAppWorkoutMessage() {
        val message = """
            Hipertrofia Mesociclo 1
            Treino A - Peito, Ombro e Tríceps
            1. Supino reto barra 4x8-10 90s - controlar descida em 2s
            2. Supino inclinado halter 3 séries de 12 (75s) obs: pausa embaixo
            3. Tríceps polia 3x12 60s

            Treino B - Costas e Pernas
            • Puxada frente 4x10-12 75s - abrir o peito
            • Agachamento livre 4x8 2min
            • Prancha abdominal 3x45s 45s
        """.trimIndent()

        val payload = WhatsAppWorkoutParser.parseWhatsAppText(message, catalog, "Prof. Carlos")

        assertEquals("Hipertrofia Mesociclo 1", payload.title)
        assertEquals("Prof. Carlos", payload.trainerName)
        assertEquals(2, payload.days.size)

        val dayA = payload.days[0]
        assertEquals("A", dayA.label)
        assertEquals(3, dayA.exercises.size)

        val bench = dayA.exercises[0]
        assertEquals("barbell-bench-press", bench.matchedExerciseSlug)
        assertEquals(4, bench.sets)
        assertEquals("8-10", bench.reps)
        assertEquals(90, bench.restSeconds)
        assertTrue(bench.trainerNotes.contains("descida"))

        val incline = dayA.exercises[1]
        assertEquals("incline-dumbbell-press", incline.matchedExerciseSlug)
        assertEquals(3, incline.sets)
        assertEquals("12", incline.reps)
        assertEquals(75, incline.restSeconds)
        assertTrue(incline.trainerNotes.contains("pausa"))

        val dayB = payload.days[1]
        assertEquals("B", dayB.label)
        assertEquals(3, dayB.exercises.size)
        assertEquals(120, dayB.exercises[1].restSeconds)
        assertEquals("45s", dayB.exercises[2].reps)
        assertEquals(45, dayB.exercises[2].restSeconds)
    }

    @Test
    fun parsesCanonicalJsonAndResolvesMissingSlug() {
        val rawJson = """
            {
              "title": "Ficha JSON",
              "trainer_name": "Prof. Julia",
              "days": [
                {
                  "label": "A",
                  "name": "Inferiores",
                  "weekdays": [1, 4],
                  "exercises": [
                    {
                      "raw_name": "Leg 45",
                      "sets": 4,
                      "reps": "10-12",
                      "rest_seconds": 90,
                      "trainer_notes": "Não travar os joelhos"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val payload = WhatsAppWorkoutParser.parseCanonicalJson(rawJson, catalog)
        assertEquals("Ficha JSON", payload.title)
        assertEquals("leg-press-45", payload.days.first().exercises.first().matchedExerciseSlug)
    }
}
