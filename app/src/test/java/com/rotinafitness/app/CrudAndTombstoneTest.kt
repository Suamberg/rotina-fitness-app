package com.rotinafitness.app

import com.rotinafitness.app.data.local.PendingDeletionEntity
import com.rotinafitness.app.data.local.UserPreferences
import com.rotinafitness.app.domain.model.ExerciseCatalogSeed
import com.rotinafitness.app.ui.components.formatWeekdaysSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrudAndTombstoneTest {

    @Test
    fun formatWeekdaysSummaryHandlesCommonPatterns() {
        assertEquals("Todos os dias", formatWeekdaysSummary(listOf(1, 2, 3, 4, 5, 6, 7)))
        assertEquals("Seg a Sex", formatWeekdaysSummary(listOf(5, 3, 1, 2, 4)))
        assertEquals("Seg, Qua, Sex", formatWeekdaysSummary(listOf(1, 3, 5, 1)))
        assertEquals("Sem dias definidos", formatWeekdaysSummary(emptyList()))
    }

    @Test
    fun initialSeedCompletedDefaultsToFalseForFreshInstall() {
        val prefs = UserPreferences()
        assertFalse(prefs.initialSeedCompleted)
        assertTrue(prefs.copy(initialSeedCompleted = true).initialSeedCompleted)
    }

    @Test
    fun tombstoneIdsUseRemoteSupabaseTableNames() {
        val remoteTables = listOf(
            "workout_plans",
            "workout_days",
            "workout_day_exercises",
            "workout_set_logs",
            "medications",
            "medication_logs",
            "routines",
            "routine_logs",
            "water_logs"
        )
        val tombstones = remoteTables.map { table ->
            PendingDeletionEntity(id = "$table:row-1", tableName = table, recordId = "row-1", deletedAt = 123L)
        }
        assertEquals(9, tombstones.size)
        assertTrue(tombstones.any { it.id == "workout_day_exercises:row-1" })
        assertTrue(tombstones.all { it.id == "${it.tableName}:${it.recordId}" })
    }

    @Test
    fun defaultCatalogRestoreContainsTwentyFourUniqueExercises() {
        val defaults = ExerciseCatalogSeed.exercises
        assertEquals(24, defaults.size)
        assertEquals(24, defaults.map { it.slug }.distinct().size)
    }
}
