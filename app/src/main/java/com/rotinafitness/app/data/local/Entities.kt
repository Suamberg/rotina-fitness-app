package com.rotinafitness.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val slug: String,
    val namePt: String,
    val aliasesPtCsv: String,
    val category: String,
    val equipment: String,
    val primaryMusclesCsv: String,
    val secondaryMusclesCsv: String,
    val instructionsJson: String,
    val commonMistakesJson: String,
    val mediaUrl: String?
)

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val trainerName: String,
    val sourceType: String,
    val sourceCode: String?,
    val isActive: Boolean,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "workout_days",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("planId")]
)
data class WorkoutDayEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val label: String,
    val name: String,
    val weekdaysCsv: String,
    val sortOrder: Int,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dayId")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val dayId: String,
    val exerciseSlug: String?,
    val rawName: String,
    val sets: Int,
    val reps: String,
    val restSeconds: Int,
    val trainerNotes: String,
    val sortOrder: Int,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "workout_set_logs",
    indices = [Index("workoutExerciseId"), Index("dateKey")]
)
data class WorkoutSetLogEntity(
    @PrimaryKey val id: String,
    val workoutExerciseId: String,
    val setNumber: Int,
    val repsCompleted: Int,
    val weightKg: Double,
    val dateKey: String,
    val completedAt: Long,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(tableName = "medications")
data class MedicationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val dosage: String,
    val instructions: String,
    val scheduleTime: String,
    val stockCount: Int,
    val lowStockThreshold: Int,
    val isActive: Boolean = true,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "medication_logs",
    indices = [Index("medicationId"), Index("dateKey")]
)
data class MedicationLogEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val status: String,
    val dateKey: String,
    val takenAt: Long,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "water_logs",
    indices = [Index("dateKey")]
)
data class WaterLogEntity(
    @PrimaryKey val id: String,
    val amountMl: Int,
    val beverageType: String,
    val dateKey: String,
    val loggedAt: Long,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val frequencyDaysCsv: String,
    val reminderTime: String?,
    val isActive: Boolean = true,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(
    tableName = "routine_logs",
    indices = [Index(value = ["routineId", "dateKey"], unique = true)]
)
data class RoutineLogEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val dateKey: String,
    val completed: Boolean,
    val completedAt: Long,
    val updatedAt: Long,
    val pendingSync: Boolean = true
)

@Entity(tableName = "pending_deletions")
data class PendingDeletionEntity(
    @PrimaryKey val id: String,
    val tableName: String,
    val recordId: String,
    val deletedAt: Long
)
