package com.rotinafitness.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    // ---------- EXERCISES ----------
    @Query("SELECT * FROM exercises ORDER BY namePt ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises")
    suspend fun getAllExercises(): List<ExerciseEntity>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun countExercises(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercises(items: List<ExerciseEntity>)

    // ---------- WORKOUT PLANS ----------
    @Query("SELECT * FROM workout_plans WHERE isActive = 1 ORDER BY updatedAt DESC LIMIT 1")
    fun observeActivePlan(): Flow<WorkoutPlanEntity?>

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun countWorkoutPlans(): Int

    @Query("UPDATE workout_plans SET isActive = 0, updatedAt = :now, pendingSync = 1 WHERE isActive = 1")
    suspend fun deactivateAllPlans(now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: WorkoutPlanEntity)

    @Query("SELECT * FROM workout_days WHERE planId = :planId ORDER BY sortOrder ASC")
    fun observeDaysForPlan(planId: String): Flow<List<WorkoutDayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(days: List<WorkoutDayEntity>)

    @Query("SELECT * FROM workout_exercises ORDER BY sortOrder ASC")
    fun observeAllWorkoutExercises(): Flow<List<WorkoutExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutExercises(items: List<WorkoutExerciseEntity>)

    @Query("SELECT * FROM workout_set_logs WHERE dateKey = :dateKey ORDER BY completedAt ASC")
    fun observeSetLogsForDate(dateKey: String): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs ORDER BY completedAt DESC")
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(log: WorkoutSetLogEntity)

    @Transaction
    suspend fun importWorkoutPlanTransaction(
        plan: WorkoutPlanEntity,
        days: List<WorkoutDayEntity>,
        exercises: List<WorkoutExerciseEntity>,
        now: Long
    ) {
        deactivateAllPlans(now)
        upsertPlan(plan)
        upsertDays(days)
        upsertWorkoutExercises(exercises)
    }

    // ---------- MEDICATIONS ----------
    @Query("SELECT * FROM medications WHERE isActive = 1 ORDER BY scheduleTime ASC")
    fun observeActiveMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE isActive = 1 ORDER BY scheduleTime ASC")
    suspend fun getActiveMedications(): List<MedicationEntity>

    @Query("SELECT COUNT(*) FROM medications")
    suspend fun countMedications(): Int

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getMedicationById(id: String): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedication(med: MedicationEntity)

    @Query("UPDATE medications SET stockCount = CASE WHEN stockCount > 0 THEN stockCount - 1 ELSE 0 END, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun decrementMedicationStock(id: String, now: Long)

    @Query("UPDATE medications SET stockCount = stockCount + :amount, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun addMedicationStock(id: String, amount: Int, now: Long)

    @Query("SELECT * FROM medication_logs WHERE dateKey = :dateKey ORDER BY takenAt DESC")
    fun observeMedicationLogsForDate(dateKey: String): Flow<List<MedicationLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedicationLog(log: MedicationLogEntity)

    @Query("DELETE FROM medication_logs WHERE medicationId = :medicationId AND dateKey = :dateKey")
    suspend fun deleteMedicationLogsForDate(medicationId: String, dateKey: String)

    // ---------- WATER ----------
    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey ORDER BY loggedAt DESC")
    fun observeWaterLogsForDate(dateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateKey = :dateKey")
    suspend fun getTotalWaterForDate(dateKey: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(log: WaterLogEntity)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLog(id: String)

    // ---------- ROUTINES ----------
    @Query("SELECT * FROM routines WHERE isActive = 1 ORDER BY title ASC")
    fun observeActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun countRoutines(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Query("SELECT * FROM routine_logs WHERE dateKey = :dateKey")
    fun observeRoutineLogsForDate(dateKey: String): Flow<List<RoutineLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineLog(log: RoutineLogEntity)

    // ---------- SYNC QUEUE ----------
    @Query("SELECT * FROM water_logs WHERE pendingSync = 1")
    suspend fun getPendingWaterLogs(): List<WaterLogEntity>

    @Query("UPDATE water_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWaterLogsSynced(ids: List<String>)

    @Query("SELECT * FROM medication_logs WHERE pendingSync = 1")
    suspend fun getPendingMedicationLogs(): List<MedicationLogEntity>

    @Query("UPDATE medication_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markMedicationLogsSynced(ids: List<String>)

    @Query("SELECT * FROM routine_logs WHERE pendingSync = 1")
    suspend fun getPendingRoutineLogs(): List<RoutineLogEntity>

    @Query("UPDATE routine_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markRoutineLogsSynced(ids: List<String>)
}
