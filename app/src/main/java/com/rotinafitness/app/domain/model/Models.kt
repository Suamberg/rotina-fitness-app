package com.rotinafitness.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseGuide(
    val slug: String,
    val namePt: String,
    val aliasesPt: List<String> = emptyList(),
    val category: String = "strength",
    val equipment: String = "Peso corporal",
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    val instructionsPt: List<String> = emptyList(),
    val commonMistakesPt: List<String> = emptyList(),
    val mediaUrl: String? = null
)

@Serializable
data class WorkoutImportPayload(
    val title: String,
    @SerialName("trainer_name")
    val trainerName: String = "Personal Trainer",
    val days: List<ImportedDayDto> = emptyList()
)

@Serializable
data class ImportedDayDto(
    val label: String,
    val name: String,
    val weekdays: List<Int> = emptyList(),
    val exercises: List<ImportedExerciseDto> = emptyList()
)

@Serializable
data class ImportedExerciseDto(
    @SerialName("raw_name")
    val rawName: String,
    @SerialName("matched_exercise_slug")
    val matchedExerciseSlug: String? = null,
    val sets: Int = 3,
    val reps: String = "10-12",
    @SerialName("rest_seconds")
    val restSeconds: Int = 60,
    @SerialName("trainer_notes")
    val trainerNotes: String = ""
)

data class WorkoutExerciseDetail(
    val id: String,
    val dayId: String,
    val rawName: String,
    val exerciseSlug: String?,
    val guide: ExerciseGuide?,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val trainerNotes: String,
    val sortOrder: Int,
    val completedSetsToday: Int,
    val lastWeightKg: Double?,
    val bestWeightKg: Double? = null,
    val estimatedOneRmKg: Double? = null,
    val recentSetsSummary: List<String> = emptyList()
)

data class WorkoutDayWithExercises(
    val id: String,
    val planId: String,
    val label: String,
    val name: String,
    val weekdays: List<Int>,
    val sortOrder: Int,
    val exercises: List<WorkoutExerciseDetail>
)

data class ActiveWorkoutPlanState(
    val id: String,
    val title: String,
    val trainerName: String,
    val sourceType: String,
    val sourceCode: String?,
    val days: List<WorkoutDayWithExercises>
)

data class MedicationTodayItem(
    val id: String,
    val name: String,
    val dosage: String,
    val instructions: String,
    val scheduleTime: String,
    val stockCount: Int,
    val lowStockThreshold: Int,
    val takenToday: Boolean
) {
    val isLowStock: Boolean get() = stockCount <= lowStockThreshold
}

data class RoutineTodayItem(
    val id: String,
    val title: String,
    val description: String,
    val frequencyDays: List<Int>,
    val reminderTime: String?,
    val completedToday: Boolean,
    val streakDays: Int = 0
)

data class WaterLogItem(
    val id: String,
    val amountMl: Int,
    val beverageType: String,
    val loggedAt: Long
)

data class DailyWaterSummary(
    val dateKey: String,
    val dayLabel: String,
    val totalMl: Int,
    val goalMl: Int
) {
    val goalMet: Boolean get() = totalMl >= goalMl
}

data class SyncStatus(
    val supabaseConfigured: Boolean = false,
    val isAuthenticated: Boolean = false,
    val userEmail: String? = null,
    val pendingCount: Int = 0,
    val lastSyncIso: String? = null,
    val lastMessage: String = "Modo offline-first ativo"
)
