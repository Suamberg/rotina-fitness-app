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

    @Query("SELECT * FROM exercises WHERE slug = :slug LIMIT 1")
    suspend fun getExerciseBySlug(slug: String): ExerciseEntity?

    @Query("DELETE FROM exercises WHERE slug = :slug")
    suspend fun deleteExerciseBySlug(slug: String)

    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()

    // ---------- WORKOUT PLANS ----------
    @Query("SELECT * FROM workout_plans WHERE isActive = 1 ORDER BY updatedAt DESC LIMIT 1")
    fun observeActivePlan(): Flow<WorkoutPlanEntity?>

    @Query("SELECT * FROM workout_plans")
    suspend fun getAllWorkoutPlans(): List<WorkoutPlanEntity>

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun countWorkoutPlans(): Int

    @Query("SELECT * FROM workout_plans WHERE id = :id LIMIT 1")
    suspend fun getWorkoutPlanById(id: String): WorkoutPlanEntity?

    @Query("UPDATE workout_plans SET isActive = 0, updatedAt = :now, pendingSync = 1 WHERE isActive = 1")
    suspend fun deactivateAllPlans(now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: WorkoutPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlans(plans: List<WorkoutPlanEntity>)

    @Query("DELETE FROM workout_plans WHERE id = :id")
    suspend fun deleteWorkoutPlanById(id: String)

    @Query("DELETE FROM workout_plans")
    suspend fun deleteAllWorkoutPlans()

    @Query("SELECT * FROM workout_days WHERE planId = :planId ORDER BY sortOrder ASC")
    fun observeDaysForPlan(planId: String): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days WHERE planId = :planId ORDER BY sortOrder ASC")
    suspend fun getDaysForPlan(planId: String): List<WorkoutDayEntity>

    @Query("SELECT COALESCE(MAX(sortOrder) + 1, 0) FROM workout_days WHERE planId = :planId")
    suspend fun nextDaySortOrder(planId: String): Int

    @Query("SELECT * FROM workout_days WHERE id = :id LIMIT 1")
    suspend fun getWorkoutDayById(id: String): WorkoutDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDays(days: List<WorkoutDayEntity>)

    @Query("DELETE FROM workout_days WHERE id = :id")
    suspend fun deleteWorkoutDayById(id: String)

    @Query("SELECT * FROM workout_exercises ORDER BY sortOrder ASC")
    fun observeAllWorkoutExercises(): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercises WHERE dayId = :dayId ORDER BY sortOrder ASC")
    suspend fun getExercisesForDay(dayId: String): List<WorkoutExerciseEntity>

    @Query("SELECT COALESCE(MAX(sortOrder) + 1, 0) FROM workout_exercises WHERE dayId = :dayId")
    suspend fun nextExerciseSortOrder(dayId: String): Int

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getWorkoutExerciseById(id: String): WorkoutExerciseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkoutExercises(items: List<WorkoutExerciseEntity>)

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    suspend fun deleteWorkoutExerciseById(id: String)

    @Query("DELETE FROM workout_exercises WHERE dayId = :dayId")
    suspend fun deleteWorkoutExercisesByDayId(dayId: String)

    @Query("SELECT * FROM workout_set_logs WHERE dateKey = :dateKey ORDER BY completedAt ASC")
    fun observeSetLogsForDate(dateKey: String): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs ORDER BY completedAt DESC")
    fun observeAllSetLogs(): Flow<List<WorkoutSetLogEntity>>

    @Query("SELECT * FROM workout_set_logs")
    suspend fun getAllSetLogs(): List<WorkoutSetLogEntity>

    @Query("SELECT * FROM workout_set_logs WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun getSetLogsForExercise(workoutExerciseId: String): List<WorkoutSetLogEntity>

    @Query("SELECT * FROM workout_set_logs WHERE workoutExerciseId = :workoutExerciseId AND dateKey = :dateKey")
    suspend fun getSetLogsForExerciseOnDate(workoutExerciseId: String, dateKey: String): List<WorkoutSetLogEntity>

    @Query("SELECT * FROM workout_set_logs WHERE id = :id LIMIT 1")
    suspend fun getWorkoutSetLogById(id: String): WorkoutSetLogEntity?

    @Query("SELECT * FROM workout_set_logs WHERE workoutExerciseId = :workoutExerciseId AND dateKey = :dateKey ORDER BY completedAt DESC LIMIT 1")
    suspend fun getLatestSetLogForExerciseOnDate(workoutExerciseId: String, dateKey: String): WorkoutSetLogEntity?

    @Query("DELETE FROM workout_set_logs WHERE id = :id")
    suspend fun deleteSetLogById(id: String)

    @Query("DELETE FROM workout_set_logs WHERE workoutExerciseId = :workoutExerciseId")
    suspend fun deleteSetLogsForExercise(workoutExerciseId: String)

    @Query("DELETE FROM workout_set_logs WHERE workoutExerciseId = :workoutExerciseId AND dateKey = :dateKey")
    suspend fun deleteSetLogsForExerciseOnDate(workoutExerciseId: String, dateKey: String)

    @Query("DELETE FROM workout_set_logs")
    suspend fun deleteAllSetLogs()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(log: WorkoutSetLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLogs(logs: List<WorkoutSetLogEntity>)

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

    @Query("SELECT * FROM medications")
    suspend fun getAllMedications(): List<MedicationEntity>

    @Query("SELECT COUNT(*) FROM medications")
    suspend fun countMedications(): Int

    @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
    suspend fun getMedicationById(id: String): MedicationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedication(med: MedicationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedications(meds: List<MedicationEntity>)

    @Query("UPDATE medications SET isActive = 0, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun deactivateMedication(id: String, now: Long)

    @Query("DELETE FROM medications WHERE id = :id")
    suspend fun deleteMedicationById(id: String)

    @Query("DELETE FROM medications")
    suspend fun deleteAllMedications()

    @Query("UPDATE medications SET stockCount = CASE WHEN stockCount > 0 THEN stockCount - 1 ELSE 0 END, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun decrementMedicationStock(id: String, now: Long)

    @Query("UPDATE medications SET stockCount = stockCount + :amount, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun addMedicationStock(id: String, amount: Int, now: Long)

    @Query("SELECT * FROM medication_logs WHERE dateKey = :dateKey ORDER BY takenAt DESC")
    fun observeMedicationLogsForDate(dateKey: String): Flow<List<MedicationLogEntity>>

    @Query("SELECT * FROM medication_logs WHERE medicationId = :medicationId AND dateKey = :dateKey")
    suspend fun getMedicationLogsForMedOnDate(medicationId: String, dateKey: String): List<MedicationLogEntity>

    @Query("SELECT * FROM medication_logs WHERE id = :id LIMIT 1")
    suspend fun getMedicationLogById(id: String): MedicationLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedicationLog(log: MedicationLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedicationLogs(logs: List<MedicationLogEntity>)

    @Query("DELETE FROM medication_logs WHERE medicationId = :medicationId AND dateKey = :dateKey")
    suspend fun deleteMedicationLogsForDate(medicationId: String, dateKey: String)

    @Query("DELETE FROM medication_logs WHERE medicationId = :medicationId")
    suspend fun deleteAllLogsForMedication(medicationId: String)

    @Query("DELETE FROM medication_logs")
    suspend fun deleteAllMedicationLogs()

    // ---------- WATER ----------
    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey ORDER BY loggedAt DESC")
    fun observeWaterLogsForDate(dateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs WHERE dateKey = :dateKey ORDER BY loggedAt DESC")
    suspend fun getWaterLogsForDate(dateKey: String): List<WaterLogEntity>

    @Query("SELECT * FROM water_logs")
    suspend fun getAllWaterLogs(): List<WaterLogEntity>

    @Query("SELECT * FROM water_logs WHERE dateKey >= :sinceDateKey ORDER BY dateKey ASC")
    fun observeWaterLogsSince(sinceDateKey: String): Flow<List<WaterLogEntity>>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_logs WHERE dateKey = :dateKey")
    suspend fun getTotalWaterForDate(dateKey: String): Int

    @Query("SELECT * FROM water_logs WHERE id = :id LIMIT 1")
    suspend fun getWaterLogById(id: String): WaterLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLogs(logs: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteWaterLog(id: String)

    @Query("DELETE FROM water_logs WHERE dateKey = :dateKey")
    suspend fun deleteWaterLogsForDate(dateKey: String)

    @Query("DELETE FROM water_logs")
    suspend fun deleteAllWaterLogs()

    // ---------- ROUTINES ----------
    @Query("SELECT * FROM routines WHERE isActive = 1 ORDER BY title ASC")
    fun observeActiveRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines")
    suspend fun getAllRoutines(): List<RoutineEntity>

    @Query("SELECT COUNT(*) FROM routines")
    suspend fun countRoutines(): Int

    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getRoutineById(id: String): RoutineEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutines(routines: List<RoutineEntity>)

    @Query("UPDATE routines SET isActive = 0, updatedAt = :now, pendingSync = 1 WHERE id = :id")
    suspend fun deactivateRoutine(id: String, now: Long)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun deleteRoutineById(id: String)

    @Query("DELETE FROM routines")
    suspend fun deleteAllRoutines()

    @Query("SELECT * FROM routine_logs WHERE dateKey = :dateKey")
    fun observeRoutineLogsForDate(dateKey: String): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE completed = 1")
    fun observeAllCompletedRoutineLogs(): Flow<List<RoutineLogEntity>>

    @Query("SELECT * FROM routine_logs WHERE id = :id LIMIT 1")
    suspend fun getRoutineLogById(id: String): RoutineLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineLog(log: RoutineLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutineLogs(logs: List<RoutineLogEntity>)

    @Query("DELETE FROM routine_logs WHERE routineId = :routineId")
    suspend fun deleteAllLogsForRoutine(routineId: String)

    @Query("DELETE FROM routine_logs")
    suspend fun deleteAllRoutineLogs()

    // ---------- PENDING DELETIONS (TOMBSTONES) ----------
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueuePendingDeletion(item: PendingDeletionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueuePendingDeletions(items: List<PendingDeletionEntity>)

    @Query("SELECT * FROM pending_deletions ORDER BY deletedAt ASC")
    suspend fun getPendingDeletions(): List<PendingDeletionEntity>

    @Query("DELETE FROM pending_deletions WHERE id = :id")
    suspend fun deletePendingDeletion(id: String)

    // ---------- FULL BIDIRECTIONAL SYNC QUEUE ----------
    @Query("SELECT * FROM workout_plans WHERE pendingSync = 1")
    suspend fun getPendingWorkoutPlans(): List<WorkoutPlanEntity>

    @Query("UPDATE workout_plans SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWorkoutPlansSynced(ids: List<String>)

    @Query("SELECT * FROM workout_days WHERE pendingSync = 1")
    suspend fun getPendingWorkoutDays(): List<WorkoutDayEntity>

    @Query("UPDATE workout_days SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWorkoutDaysSynced(ids: List<String>)

    @Query("SELECT * FROM workout_exercises WHERE pendingSync = 1")
    suspend fun getPendingWorkoutExercises(): List<WorkoutExerciseEntity>

    @Query("UPDATE workout_exercises SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWorkoutExercisesSynced(ids: List<String>)

    @Query("SELECT * FROM workout_set_logs WHERE pendingSync = 1")
    suspend fun getPendingWorkoutSetLogs(): List<WorkoutSetLogEntity>

    @Query("UPDATE workout_set_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWorkoutSetLogsSynced(ids: List<String>)

    @Query("SELECT * FROM medications WHERE pendingSync = 1")
    suspend fun getPendingMedications(): List<MedicationEntity>

    @Query("UPDATE medications SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markMedicationsSynced(ids: List<String>)

    @Query("SELECT * FROM medication_logs WHERE pendingSync = 1")
    suspend fun getPendingMedicationLogs(): List<MedicationLogEntity>

    @Query("UPDATE medication_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markMedicationLogsSynced(ids: List<String>)

    @Query("SELECT * FROM routines WHERE pendingSync = 1")
    suspend fun getPendingRoutines(): List<RoutineEntity>

    @Query("UPDATE routines SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markRoutinesSynced(ids: List<String>)

    @Query("SELECT * FROM routine_logs WHERE pendingSync = 1")
    suspend fun getPendingRoutineLogs(): List<RoutineLogEntity>

    @Query("UPDATE routine_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markRoutineLogsSynced(ids: List<String>)

    @Query("SELECT * FROM water_logs WHERE pendingSync = 1")
    suspend fun getPendingWaterLogs(): List<WaterLogEntity>

    @Query("UPDATE water_logs SET pendingSync = 0 WHERE id IN (:ids)")
    suspend fun markWaterLogsSynced(ids: List<String>)
}
