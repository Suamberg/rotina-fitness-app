package com.rotinafitness.app

import com.rotinafitness.app.data.local.MedicationEntity
import com.rotinafitness.app.data.local.MedicationLogEntity
import com.rotinafitness.app.data.local.RoutineEntity
import com.rotinafitness.app.data.local.RoutineLogEntity
import com.rotinafitness.app.data.local.WaterLogEntity
import com.rotinafitness.app.data.local.WorkoutDayEntity
import com.rotinafitness.app.data.local.WorkoutExerciseEntity
import com.rotinafitness.app.data.local.WorkoutPlanEntity
import com.rotinafitness.app.data.local.WorkoutSetLogEntity
import com.rotinafitness.app.data.remote.SyncMappers
import com.rotinafitness.app.data.remote.SyncMappers.toRemoteJson
import com.rotinafitness.app.domain.model.AuthSession
import com.rotinafitness.app.domain.model.SupabaseAuthCallbackParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class AuthAndSyncMappersTest {

    private val userId = "11111111-1111-4111-8111-111111111111"

    @Test
    fun parsesMagicLinkFragmentTokens() {
        val tokens = SupabaseAuthCallbackParser.parseFragmentOrQuery(
            fragment = "access_token=jwt.abc.def&refresh_token=ref_123&expires_in=3600&token_type=bearer",
            query = null,
            nowEpochSec = 1000L
        )
        assertNotNull(tokens)
        assertEquals("jwt.abc.def", tokens?.accessToken)
        assertEquals("ref_123", tokens?.refreshToken)
        assertEquals(4600L, tokens?.expiresAtEpochSec)
    }

    @Test
    fun returnsNullWhenCallbackMissingTokens() {
        assertNull(SupabaseAuthCallbackParser.parseFragmentOrQuery("error=access_denied", null))
        assertNull(SupabaseAuthCallbackParser.parseFragmentOrQuery(null, "foo=bar"))
    }

    @Test
    fun evaluatesSessionExpiryWithLeeway() {
        val session = AuthSession(
            accessToken = "tok",
            refreshToken = "ref",
            userId = userId,
            email = "aluno@teste.com",
            expiresAtEpochSec = 2000L
        )
        assertFalse(session.isExpired(nowEpochSec = 1900L, leewaySec = 60L))
        assertTrue(session.isExpired(nowEpochSec = 1950L, leewaySec = 60L))
        assertTrue(session.isExpired(nowEpochSec = 2001L, leewaySec = 60L))
    }

    @Test
    fun normalizesNonUuidIdsDeterministically() {
        val valid = UUID.randomUUID().toString()
        assertEquals(valid, SyncMappers.ensureUuid(valid))

        val converted1 = SyncMappers.ensureUuid("med-demo-vitd")
        val converted2 = SyncMappers.ensureUuid("med-demo-vitd")
        assertEquals(converted1, converted2)
        assertNotNull(UUID.fromString(converted1))
    }

    @Test
    fun resolvesLastWriteWinsConflictsCorrectly() {
        assertTrue(SyncMappers.shouldApplyRemote(localPendingSync = null, localUpdatedAt = null, remoteUpdatedAt = 1000L))
        assertTrue(SyncMappers.shouldApplyRemote(localPendingSync = false, localUpdatedAt = 2000L, remoteUpdatedAt = 1000L))
        assertFalse(SyncMappers.shouldApplyRemote(localPendingSync = true, localUpdatedAt = 2000L, remoteUpdatedAt = 1500L))
        assertTrue(SyncMappers.shouldApplyRemote(localPendingSync = true, localUpdatedAt = 2000L, remoteUpdatedAt = 2500L))
    }

    @Test
    fun roundTripsAllNineSyncEntities() {
        val now = 1735142400000L
        val planId = UUID.randomUUID().toString()
        val dayId = UUID.randomUUID().toString()
        val exId = UUID.randomUUID().toString()
        val setLogId = UUID.randomUUID().toString()
        val medId = UUID.randomUUID().toString()
        val medLogId = UUID.randomUUID().toString()
        val routineId = UUID.randomUUID().toString()
        val routineLogId = SyncMappers.deterministicUuid("${routineId}_2026-12-25")
        val waterLogId = UUID.randomUUID().toString()

        // 1. workout_plans
        val plan = WorkoutPlanEntity(planId, "ABC", "Prof. Marcos", "share_code", "TR-2026", true, now, true)
        val parsedPlan = SyncMappers.parseWorkoutPlan(plan.toRemoteJson(userId))?.first
        assertEquals(plan.copy(pendingSync = false), parsedPlan)

        // 2. workout_days
        val day = WorkoutDayEntity(dayId, planId, "A", "Peito e Tríceps", "1,4", 0, now, true)
        val parsedDay = SyncMappers.parseWorkoutDay(day.toRemoteJson(userId))?.first
        assertEquals(day.copy(pendingSync = false), parsedDay)

        // 3. workout_day_exercises
        val exercise = WorkoutExerciseEntity(exId, dayId, "barbell-bench-press", "Supino Reto", 4, "8-10", 90, "Escápulas retraídas", 0, now, true)
        val parsedEx = SyncMappers.parseWorkoutExercise(exercise.toRemoteJson(userId))?.first
        assertEquals(exercise.copy(pendingSync = false), parsedEx)

        // 4. workout_set_logs
        val setLog = WorkoutSetLogEntity(setLogId, exId, 1, 10, 60.5, "2026-12-25", now, now, true)
        val parsedSetLog = SyncMappers.parseWorkoutSetLog(setLog.toRemoteJson(userId))?.first
        assertEquals(setLog.copy(pendingSync = false), parsedSetLog)

        // 5. medications
        val med = MedicationEntity(medId, "Vitamina D3", "2000 UI", "Após almoço", "12:30", 24, 5, true, now, true)
        val parsedMed = SyncMappers.parseMedication(med.toRemoteJson(userId))?.first
        assertEquals(med.copy(pendingSync = false), parsedMed)

        // 6. medication_logs
        val medLog = MedicationLogEntity(medLogId, medId, "taken", "2026-12-25", now, now, true)
        val parsedMedLog = SyncMappers.parseMedicationLog(medLog.toRemoteJson(userId))?.first
        assertEquals(medLog.copy(pendingSync = false), parsedMedLog)

        // 7. routines
        val routine = RoutineEntity(routineId, "Alongamento", "10 min", "1,2,3,4,5", "07:30", true, now, true)
        val parsedRoutine = SyncMappers.parseRoutine(routine.toRemoteJson(userId))?.first
        assertEquals(routine.copy(pendingSync = false), parsedRoutine)

        // 8. routine_logs
        val routineLog = RoutineLogEntity(routineLogId, routineId, "2026-12-25", true, now, now, true)
        val parsedRoutineLog = SyncMappers.parseRoutineLog(routineLog.toRemoteJson(userId))?.first
        assertEquals(routineLog.copy(pendingSync = false), parsedRoutineLog)

        // 9. water_logs
        val waterLog = WaterLogEntity(waterLogId, 350, "Água", "2026-12-25", now, now, true)
        val parsedWaterLog = SyncMappers.parseWaterLog(waterLog.toRemoteJson(userId))?.first
        assertEquals(waterLog.copy(pendingSync = false), parsedWaterLog)
    }
}
