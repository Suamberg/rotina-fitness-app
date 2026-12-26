package com.rotinafitness.app.domain.calculator

import com.rotinafitness.app.domain.model.ActiveWorkoutPlanState
import com.rotinafitness.app.domain.model.ImportedDayDto
import com.rotinafitness.app.domain.model.ImportedExerciseDto
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlin.random.Random

object FitnessCalculators {

    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Calcula a sequência atual de dias consecutivos.
     * Se `today` ainda não estiver concluído, inicia a contagem em ontem para preservar
     * a sequência ativa ao longo do dia.
     */
    fun calculateStreakDays(
        completedDateKeys: Set<String>,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (completedDateKeys.isEmpty()) return 0
        val todayKey = today.format(isoDateFormatter)
        var cursor = if (completedDateKeys.contains(todayKey)) today else today.minusDays(1)
        var streak = 0
        while (completedDateKeys.contains(cursor.format(isoDateFormatter))) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /**
     * Estima o 1RM usando a fórmula de Epley, arredondado para 1 casa decimal.
     */
    fun estimateOneRepMaxKg(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return (weightKg * 10.0).roundToInt() / 10.0
        val estimated = weightKg * (1.0 + reps / 30.0)
        return (estimated * 10.0).roundToInt() / 10.0
    }

    /**
     * Converte uma ficha ativa em payload JSON canônico.
     */
    fun toCanonicalPayload(plan: ActiveWorkoutPlanState): WorkoutImportPayload {
        return WorkoutImportPayload(
            title = plan.title,
            trainerName = plan.trainerName,
            days = plan.days.map { day ->
                ImportedDayDto(
                    label = day.label,
                    name = day.name,
                    weekdays = day.weekdays,
                    exercises = day.exercises.map { ex ->
                        ImportedExerciseDto(
                            rawName = ex.guide?.namePt ?: ex.rawName,
                            matchedExerciseSlug = ex.exerciseSlug,
                            sets = ex.sets,
                            reps = ex.reps,
                            restSeconds = ex.restSeconds,
                            trainerNotes = ex.trainerNotes
                        )
                    }
                )
            }
        )
    }

    /**
     * Gera texto limpo compatível com WhatsApp e 100% reimportável pelo WhatsAppWorkoutParser.
     */
    fun formatWorkoutForWhatsApp(
        plan: ActiveWorkoutPlanState,
        shareCode: String? = null
    ): String = buildString {
        appendLine(plan.title)
        if (!shareCode.isNullOrBlank()) {
            appendLine("Código no RotinaFitness: ${shareCode.trim().uppercase()}")
        }
        plan.days.forEachIndexed { dayIdx, day ->
            if (dayIdx > 0) appendLine()
            appendLine("Treino ${day.label} - ${day.name}")
            day.exercises.forEachIndexed { exIdx, ex ->
                val displayName = ex.guide?.namePt ?: ex.rawName
                val noteSuffix = if (ex.trainerNotes.isNotBlank()) " - ${ex.trainerNotes.trim()}" else ""
                appendLine("${exIdx + 1}. $displayName ${ex.sets}x${ex.reps} ${ex.restSeconds}s$noteSuffix")
            }
        }
    }.trim()

    /**
     * Gera um código curto legível para compartilhamento de fichas no Supabase (ex.: PT-4829).
     */
    fun generateShareCode(prefix: String = "PT"): String {
        val digits = Random.nextInt(1000, 10000)
        return "${prefix.trim().uppercase()}-$digits"
    }
}
