package com.rotinafitness.app.data.remote

import com.rotinafitness.app.data.local.MedicationEntity
import com.rotinafitness.app.data.local.MedicationLogEntity
import com.rotinafitness.app.data.local.RoutineEntity
import com.rotinafitness.app.data.local.RoutineLogEntity
import com.rotinafitness.app.data.local.WaterLogEntity
import com.rotinafitness.app.data.local.WorkoutDayEntity
import com.rotinafitness.app.data.local.WorkoutExerciseEntity
import com.rotinafitness.app.data.local.WorkoutPlanEntity
import com.rotinafitness.app.data.local.WorkoutSetLogEntity
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

object SyncMappers {

    fun deterministicUuid(seed: String): String =
        UUID.nameUUIDFromBytes(seed.toByteArray(StandardCharsets.UTF_8)).toString()

    fun ensureUuid(rawId: String): String =
        runCatching { UUID.fromString(rawId).toString() }
            .getOrElse { deterministicUuid(rawId) }

    fun epochMsToIso(epochMs: Long): String = Instant.ofEpochMilli(epochMs).toString()

    fun isoToEpochMs(iso: String?, fallbackMs: Long = System.currentTimeMillis()): Long {
        if (iso.isNullOrBlank()) return fallbackMs
        return runCatching { Instant.parse(iso).toEpochMilli() }
            .recoverCatching { OffsetDateTime.parse(iso).toInstant().toEpochMilli() }
            .getOrDefault(fallbackMs)
    }

    /**
     * Last-Write-Wins (LWW) decision when merging a remote row over a local row.
     * Returns true if the remote version should overwrite local state.
     */
    fun shouldApplyRemote(localPendingSync: Boolean?, localUpdatedAt: Long?, remoteUpdatedAt: Long): Boolean {
        if (localUpdatedAt == null) return true
        if (localPendingSync != true) return true
        return remoteUpdatedAt >= localUpdatedAt
    }

    // ---------- WORKOUT PLANS ----------
    fun WorkoutPlanEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("title", title)
        put("trainer_name", trainerName)
        put("source_type", sourceType)
        if (sourceCode != null) put("source_code", sourceCode)
        put("is_active", isActive)
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseWorkoutPlan(obj: JsonObject): Pair<WorkoutPlanEntity, String?>? {
        val id = obj.str("id") ?: return null
        val updatedIso = obj.str("updated_at")
        val entity = WorkoutPlanEntity(
            id = id,
            title = obj.str("title") ?: "Ficha Importada",
            trainerName = obj.str("trainer_name") ?: "Personal Trainer",
            sourceType = obj.str("source_type") ?: "whatsapp",
            sourceCode = obj.str("source_code"),
            isActive = obj.bool("is_active") ?: true,
            updatedAt = isoToEpochMs(updatedIso),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- WORKOUT DAYS ----------
    fun WorkoutDayEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("plan_id", ensureUuid(planId))
        put("label", label)
        put("name", name)
        put("weekdays", csvToIntJsonArray(weekdaysCsv))
        put("sort_order", sortOrder)
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseWorkoutDay(obj: JsonObject): Pair<WorkoutDayEntity, String?>? {
        val id = obj.str("id") ?: return null
        val planId = obj.str("plan_id") ?: return null
        val updatedIso = obj.str("updated_at")
        val entity = WorkoutDayEntity(
            id = id,
            planId = planId,
            label = obj.str("label") ?: "A",
            name = obj.str("name") ?: "Treino",
            weekdaysCsv = obj.intList("weekdays").joinToString(","),
            sortOrder = obj.int("sort_order") ?: 0,
            updatedAt = isoToEpochMs(updatedIso),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- WORKOUT DAY EXERCISES ----------
    fun WorkoutExerciseEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("day_id", ensureUuid(dayId))
        if (exerciseSlug != null) put("exercise_slug", exerciseSlug)
        put("raw_name", rawName)
        put("sets", sets.coerceIn(1, 20))
        put("reps", reps)
        put("rest_seconds", restSeconds.coerceIn(0, 600))
        put("trainer_notes", trainerNotes)
        put("sort_order", sortOrder)
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseWorkoutExercise(obj: JsonObject): Pair<WorkoutExerciseEntity, String?>? {
        val id = obj.str("id") ?: return null
        val dayId = obj.str("day_id") ?: return null
        val updatedIso = obj.str("updated_at")
        val entity = WorkoutExerciseEntity(
            id = id,
            dayId = dayId,
            exerciseSlug = obj.str("exercise_slug"),
            rawName = obj.str("raw_name") ?: "Exercício",
            sets = (obj.int("sets") ?: 3).coerceIn(1, 20),
            reps = obj.str("reps") ?: "10-12",
            restSeconds = (obj.int("rest_seconds") ?: 60).coerceIn(0, 600),
            trainerNotes = obj.str("trainer_notes") ?: "",
            sortOrder = obj.int("sort_order") ?: 0,
            updatedAt = isoToEpochMs(updatedIso),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- WORKOUT SET LOGS ----------
    fun WorkoutSetLogEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("workout_exercise_id", ensureUuid(workoutExerciseId))
        put("set_number", setNumber.coerceAtLeast(1))
        put("reps_completed", repsCompleted.coerceAtLeast(0))
        put("weight_kg", weightKg.coerceAtLeast(0.0))
        put("date_key", dateKey)
        put("completed_at", epochMsToIso(completedAt))
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseWorkoutSetLog(obj: JsonObject): Pair<WorkoutSetLogEntity, String?>? {
        val id = obj.str("id") ?: return null
        val workoutExerciseId = obj.str("workout_exercise_id") ?: return null
        val updatedIso = obj.str("updated_at")
        val completedIso = obj.str("completed_at")
        val completedAt = isoToEpochMs(completedIso)
        val dateKey = obj.str("date_key")
            ?: Instant.ofEpochMilli(completedAt).toString().take(10)
        val entity = WorkoutSetLogEntity(
            id = id,
            workoutExerciseId = workoutExerciseId,
            setNumber = (obj.int("set_number") ?: 1).coerceAtLeast(1),
            repsCompleted = (obj.int("reps_completed") ?: 0).coerceAtLeast(0),
            weightKg = (obj.double("weight_kg") ?: 0.0).coerceAtLeast(0.0),
            dateKey = dateKey,
            completedAt = completedAt,
            updatedAt = isoToEpochMs(updatedIso, completedAt),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- MEDICATIONS ----------
    fun MedicationEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("name", name)
        put("dosage", dosage)
        put("instructions", instructions)
        put("schedule_time", scheduleTime)
        put("stock_count", stockCount.coerceAtLeast(0))
        put("low_stock_threshold", lowStockThreshold.coerceAtLeast(0))
        put("is_active", isActive)
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseMedication(obj: JsonObject): Pair<MedicationEntity, String?>? {
        val id = obj.str("id") ?: return null
        val updatedIso = obj.str("updated_at")
        val entity = MedicationEntity(
            id = id,
            name = obj.str("name") ?: return null,
            dosage = obj.str("dosage") ?: "",
            instructions = obj.str("instructions") ?: "",
            scheduleTime = obj.str("schedule_time") ?: "08:00",
            stockCount = (obj.int("stock_count") ?: 0).coerceAtLeast(0),
            lowStockThreshold = (obj.int("low_stock_threshold") ?: 5).coerceAtLeast(0),
            isActive = obj.bool("is_active") ?: true,
            updatedAt = isoToEpochMs(updatedIso),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- MEDICATION LOGS ----------
    fun MedicationLogEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("medication_id", ensureUuid(medicationId))
        put("status", status)
        put("date_key", dateKey)
        put("taken_at", epochMsToIso(takenAt))
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseMedicationLog(obj: JsonObject): Pair<MedicationLogEntity, String?>? {
        val id = obj.str("id") ?: return null
        val medId = obj.str("medication_id") ?: return null
        val dateKey = obj.str("date_key") ?: return null
        val updatedIso = obj.str("updated_at")
        val takenAt = isoToEpochMs(obj.str("taken_at"))
        val entity = MedicationLogEntity(
            id = id,
            medicationId = medId,
            status = obj.str("status") ?: "taken",
            dateKey = dateKey,
            takenAt = takenAt,
            updatedAt = isoToEpochMs(updatedIso, takenAt),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- ROUTINES ----------
    fun RoutineEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("title", title)
        put("description", description)
        put("frequency_days", csvToIntJsonArray(frequencyDaysCsv))
        if (!reminderTime.isNullOrBlank()) {
            put("reminder_time", normalizePgTime(reminderTime))
        }
        put("is_active", isActive)
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseRoutine(obj: JsonObject): Pair<RoutineEntity, String?>? {
        val id = obj.str("id") ?: return null
        val title = obj.str("title") ?: return null
        val updatedIso = obj.str("updated_at")
        val rawReminder = obj.str("reminder_time")?.take(5)
        val days = obj.intList("frequency_days").ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        val entity = RoutineEntity(
            id = id,
            title = title,
            description = obj.str("description") ?: "",
            frequencyDaysCsv = days.joinToString(","),
            reminderTime = rawReminder,
            isActive = obj.bool("is_active") ?: true,
            updatedAt = isoToEpochMs(updatedIso),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- ROUTINE LOGS ----------
    fun RoutineLogEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("routine_id", ensureUuid(routineId))
        put("date_key", dateKey)
        put("completed", completed)
        put("completed_at", epochMsToIso(completedAt))
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseRoutineLog(obj: JsonObject): Pair<RoutineLogEntity, String?>? {
        val id = obj.str("id") ?: return null
        val routineId = obj.str("routine_id") ?: return null
        val dateKey = obj.str("date_key") ?: return null
        val updatedIso = obj.str("updated_at")
        val completedAt = isoToEpochMs(obj.str("completed_at"))
        val entity = RoutineLogEntity(
            id = id,
            routineId = routineId,
            dateKey = dateKey,
            completed = obj.bool("completed") ?: true,
            completedAt = completedAt,
            updatedAt = isoToEpochMs(updatedIso, completedAt),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- WATER LOGS ----------
    fun WaterLogEntity.toRemoteJson(userId: String): JsonObject = buildJsonObject {
        put("id", ensureUuid(id))
        put("user_id", userId)
        put("amount_ml", amountMl.coerceIn(20, 5000))
        put("beverage_type", beverageType)
        put("date_key", dateKey)
        put("logged_at", epochMsToIso(loggedAt))
        put("updated_at", epochMsToIso(updatedAt))
    }

    fun parseWaterLog(obj: JsonObject): Pair<WaterLogEntity, String?>? {
        val id = obj.str("id") ?: return null
        val dateKey = obj.str("date_key") ?: return null
        val updatedIso = obj.str("updated_at")
        val loggedAt = isoToEpochMs(obj.str("logged_at"))
        val entity = WaterLogEntity(
            id = id,
            amountMl = (obj.int("amount_ml") ?: 250).coerceIn(20, 5000),
            beverageType = obj.str("beverage_type") ?: "Água",
            dateKey = dateKey,
            loggedAt = loggedAt,
            updatedAt = isoToEpochMs(updatedIso, loggedAt),
            pendingSync = false
        )
        return entity to updatedIso
    }

    // ---------- JSON HELPERS ----------
    private fun csvToIntJsonArray(csv: String): JsonArray = buildJsonArray {
        csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .forEach { add(JsonPrimitive(it)) }
    }

    private fun normalizePgTime(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.length == 5) "$trimmed:00" else trimmed
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.intList(key: String): List<Int> {
        val elem = this[key] ?: return emptyList()
        return runCatching {
            elem.jsonArray.mapNotNull { it.jsonPrimitive.intOrNull }
        }.getOrDefault(emptyList())
    }
}
