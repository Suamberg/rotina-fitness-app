package com.rotinafitness.app

import com.rotinafitness.app.domain.calculator.FitnessCalculators
import com.rotinafitness.app.domain.importer.WhatsAppWorkoutParser
import com.rotinafitness.app.domain.model.ActiveWorkoutPlanState
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.domain.model.WorkoutDayWithExercises
import com.rotinafitness.app.domain.model.WorkoutExerciseDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FitnessCalculatorsTest {

    @Test
    fun calculatesStreakDaysForTodayYesterdayAndBrokenCases() {
        val today = LocalDate.of(2026, 12, 26)

        val continuous = setOf("2026-12-26", "2026-12-25", "2026-12-24")
        assertEquals(3, FitnessCalculators.calculateStreakDays(continuous, today))

        // Hoje ainda pendente preserva sequência ativa até ontem
        val pendingToday = setOf("2026-12-25", "2026-12-24")
        assertEquals(2, FitnessCalculators.calculateStreakDays(pendingToday, today))

        // Lacuna quebra a sequência
        val broken = setOf("2026-12-24", "2026-12-23")
        assertEquals(0, FitnessCalculators.calculateStreakDays(broken, today))

        assertEquals(0, FitnessCalculators.calculateStreakDays(emptySet(), today))
    }

    @Test
    fun estimatesOneRepMaxUsingEpleyFormula() {
        assertEquals(0.0, FitnessCalculators.estimateOneRepMaxKg(0.0, 10), 0.001)
        assertEquals(0.0, FitnessCalculators.estimateOneRepMaxKg(100.0, 0), 0.001)
        assertEquals(100.0, FitnessCalculators.estimateOneRepMaxKg(100.0, 1), 0.001)
        // 100 * (1 + 10/30) = 133.333... -> 133.3
        assertEquals(133.3, FitnessCalculators.estimateOneRepMaxKg(100.0, 10), 0.001)
    }

    @Test
    fun exportsWhatsAppWorkoutThatRoundTripsThroughParser() {
        val catalog = ExerciseCatalogSeed.exercises
        val plan = ActiveWorkoutPlanState(
            id = "plan-1",
            title = "Hipertrofia Export Teste",
            trainerName = "Prof. Marcos",
            sourceType = "manual",
            sourceCode = null,
            days = listOf(
                WorkoutDayWithExercises(
                    id = "day-1",
                    planId = "plan-1",
                    label = "A",
                    name = "Peito e Tríceps",
                    weekdays = listOf(1, 4),
                    sortOrder = 0,
                    exercises = listOf(
                        WorkoutExerciseDetail(
                            id = "ex-1",
                            dayId = "day-1",
                            rawName = "Supino Reto com Barra",
                            exerciseSlug = "barbell-bench-press",
                            guide = catalog.first { it.slug == "barbell-bench-press" },
                            sets = 4,
                            reps = "8-10",
                            restSeconds = 90,
                            trainerNotes = "Descida controlada",
                            sortOrder = 0,
                            completedSetsToday = 0,
                            lastWeightKg = null
                        ),
                        WorkoutExerciseDetail(
                            id = "ex-2",
                            dayId = "day-1",
                            rawName = "Tríceps Pulley na Polia",
                            exerciseSlug = "triceps-pushdown",
                            guide = catalog.first { it.slug == "triceps-pushdown" },
                            sets = 3,
                            reps = "12",
                            restSeconds = 60,
                            trainerNotes = "Cotovelos fixos",
                            sortOrder = 1,
                            completedSetsToday = 0,
                            lastWeightKg = null
                        )
                    )
                )
            )
        )

        val exported = FitnessCalculators.formatWorkoutForWhatsApp(plan, shareCode = "PT-4321")
        assertTrue(exported.contains("PT-4321"))

        val reimported = WhatsAppWorkoutParser.parseWhatsAppText(exported, catalog)
        assertEquals("Hipertrofia Export Teste", reimported.title)
        assertEquals(1, reimported.days.size)
        assertEquals(2, reimported.days[0].exercises.size)
        assertEquals("barbell-bench-press", reimported.days[0].exercises[0].matchedExerciseSlug)
        assertEquals(4, reimported.days[0].exercises[0].sets)
        assertEquals("8-10", reimported.days[0].exercises[0].reps)
        assertEquals(90, reimported.days[0].exercises[0].restSeconds)
        assertTrue(reimported.days[0].exercises[0].trainerNotes.contains("Descida controlada"))
        assertEquals("triceps-pushdown", reimported.days[0].exercises[1].matchedExerciseSlug)
    }

    @Test
    fun catalogHas24UniqueExercises() {
        val slugs = ExerciseCatalogSeed.exercises.map { it.slug }
        assertEquals(24, slugs.size)
        assertEquals(24, slugs.toSet().size)
    }
}
