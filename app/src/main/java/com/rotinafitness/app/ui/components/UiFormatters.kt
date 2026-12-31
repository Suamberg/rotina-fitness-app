package com.rotinafitness.app.ui.components

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure formatting and metric helpers shared across screens and covered by unit tests.
 */
object UiFormatters {

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Bom dia"
        in 12..17 -> "Boa tarde"
        else -> "Boa noite"
    }

    /**
     * Unweighted average across active daily pillars:
     * - Water is always active
     * - Workout is included when targetSets > 0
     * - Medications is included when totalMeds > 0
     * - Routines is included when totalRoutines > 0
     */
    fun calculateDailyCompletionPercent(
        waterMl: Int,
        waterGoalMl: Int,
        completedSets: Int,
        targetSets: Int,
        takenMeds: Int,
        totalMeds: Int,
        doneRoutines: Int,
        totalRoutines: Int
    ): Int {
        val pillars = mutableListOf<Float>()
        pillars += (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
        if (targetSets > 0) {
            pillars += (completedSets.toFloat() / targetSets).coerceIn(0f, 1f)
        }
        if (totalMeds > 0) {
            pillars += (takenMeds.toFloat() / totalMeds).coerceIn(0f, 1f)
        }
        if (totalRoutines > 0) {
            pillars += (doneRoutines.toFloat() / totalRoutines).coerceIn(0f, 1f)
        }
        return (pillars.average() * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun formatRestTime(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val minutes = safe / 60
        val seconds = safe % 60
        return String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }

    fun formatSourceLabel(sourceType: String, sourceCode: String? = null): String = when (sourceType.lowercase(Locale.ROOT)) {
        "whatsapp" -> "WhatsApp"
        "share_code" -> if (!sourceCode.isNullOrBlank()) "Código $sourceCode" else "Código curto"
        "json" -> "Arquivo JSON"
        "manual" -> "Ficha manual"
        else -> "Personalizado"
    }

    fun formatMlPt(ml: Int): String {
        val safe = ml.coerceAtLeast(0)
        val digits = safe.toString()
        val formatted = if (digits.length > 3) {
            buildString {
                var count = 0
                for (i in digits.lastIndex downTo 0) {
                    if (count > 0 && count % 3 == 0) append('.')
                    append(digits[i])
                    count++
                }
            }.reversed()
        } else {
            digits
        }
        return "$formatted ml"
    }

    fun formatLitersShortPt(ml: Int): String {
        if (ml <= 0) return "—"
        val liters = ml / 1000.0
        val roundedTenths = (liters * 10.0).roundToInt() / 10.0
        return if (roundedTenths % 1.0 == 0.0) {
            "${roundedTenths.toInt()}L"
        } else {
            String.format(Locale.ROOT, "%.1fL", roundedTenths).replace('.', ',')
        }
    }

    fun formatKgClean(value: Double): String {
        val rounded = (value * 4.0).roundToInt() / 4.0
        if (rounded % 1.0 == 0.0) {
            return rounded.toInt().toString()
        }
        val raw = if ((rounded * 10.0) % 1.0 == 0.0) {
            String.format(Locale.ROOT, "%.1f", rounded)
        } else {
            String.format(Locale.ROOT, "%.2f", rounded)
        }
        return raw.trimEnd('0').trimEnd('.')
    }

    fun stepWeightKg(currentText: String, deltaKg: Double): String {
        val current = currentText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
        val next = (current + deltaKg).coerceIn(0.0, 999.0)
        val quantized = (next * 4.0).roundToInt() / 4.0
        return formatKgClean(quantized)
    }

    fun stepIntValue(
        currentText: String,
        delta: Int,
        min: Int,
        max: Int,
        fallback: Int
    ): String {
        val current = currentText.trim().toIntOrNull() ?: fallback
        return (current + delta).coerceIn(min, max).toString()
    }
}
