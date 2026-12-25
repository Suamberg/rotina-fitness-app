package com.rotinafitness.app.domain.importer

import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.ImportedDayDto
import com.rotinafitness.app.domain.model.ImportedExerciseDto
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import kotlinx.serialization.json.Json

object WhatsAppWorkoutParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val leadingBulletRegex = Regex("^[*•\\-–\\d.)\\s]+")
    private val dayHeaderRegex = Regex("^(?:treino|ficha|dia)\\s*([a-z0-9]+)(?:\\s*[-:–]\\s*(.*))?$", RegexOption.IGNORE_CASE)
    private val setsRepsRegex = Regex(
        "(\\d{1,2})\\s*(?:x|×|séries?\\s*(?:de)?|series?\\s*(?:de)?)\\s*([0-9]+(?:\\s*[-–a]\\s*[0-9]+)?s?|falha|amrap)",
        RegexOption.IGNORE_CASE
    )
    private val restRegex = Regex("(?:desc(?:anso)?\\.?\\s*)?(\\d{1,3})\\s*(s|seg|segundos?|min)\\b", RegexOption.IGNORE_CASE)
    private val trailingPunctuation = Regex("[-–:(\\s]+$")
    private val inlineDashSeparator = Regex("\\s[-–]\\s")
    private val obsSplitRegex = Regex("\\bobs\\.?\\s*:\\s*", RegexOption.IGNORE_CASE)

    fun parseWhatsAppText(
        rawText: String,
        catalog: List<ExerciseGuide> = emptyList(),
        trainerName: String = "Personal Trainer"
    ): WorkoutImportPayload {
        val lines = rawText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val days = mutableListOf<MutableDay>()
        var currentDay: MutableDay? = null
        var planTitle = "Ficha Importada"

        for (rawLine in lines) {
            val cleanLine = rawLine.replaceFirst(leadingBulletRegex, "").trim()
            if (cleanLine.isEmpty()) continue

            val headerMatch = dayHeaderRegex.matchEntire(cleanLine)
            if (headerMatch != null) {
                val label = headerMatch.groupValues[1].uppercase()
                val rawDayName = headerMatch.groupValues[2].trim()
                val dayName = rawDayName.ifEmpty { "Treino $label" }
                currentDay = MutableDay(label = label, name = dayName, exercises = mutableListOf())
                days.add(currentDay)
                continue
            }

            val setsMatch = setsRepsRegex.find(cleanLine)
            if (setsMatch == null) {
                if (days.isEmpty() && planTitle == "Ficha Importada" && cleanLine.length in 4..60) {
                    planTitle = cleanLine
                }
                continue
            }

            if (currentDay == null) {
                currentDay = MutableDay(label = "A", name = "Treino Geral", exercises = mutableListOf())
                days.add(currentDay)
            }

            val sets = setsMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 20) ?: 3
            val reps = setsMatch.groupValues[2].replace("\\s+".toRegex(), "").replace("–", "-")

            val matchEnd = setsMatch.range.last + 1
            var workingLine = cleanLine
            var trainerNotes = ""

            val obsParts = obsSplitRegex.split(workingLine)
            if (obsParts.size > 1) {
                workingLine = obsParts.first().trim()
                trainerNotes = obsParts.drop(1).joinToString(" ").trim()
            } else if (workingLine.contains("|")) {
                val pipeParts = workingLine.split("|")
                workingLine = pipeParts.first().trim()
                trainerNotes = pipeParts.drop(1).joinToString(" ").trim()
            } else if (matchEnd < workingLine.length) {
                val tail = workingLine.substring(matchEnd)
                val dashMatch = inlineDashSeparator.find(tail)
                if (dashMatch != null) {
                    trainerNotes = tail.substring(dashMatch.range.last + 1).trim()
                    workingLine = workingLine.substring(0, matchEnd + dashMatch.range.first).trim()
                }
            }

            val restSeconds = if (matchEnd < workingLine.length) {
                val tailBeforeNotes = workingLine.substring(matchEnd)
                val restMatch = restRegex.find(tailBeforeNotes)
                if (restMatch != null) {
                    val number = restMatch.groupValues[1].toIntOrNull() ?: 60
                    val unit = restMatch.groupValues[2].lowercase()
                    if (unit.startsWith("min")) (number * 60).coerceIn(0, 600) else number.coerceIn(0, 600)
                } else {
                    60
                }
            } else {
                60
            }

            val rawName = workingLine
                .substring(0, setsMatch.range.first.coerceAtLeast(0))
                .replace(trailingPunctuation, "")
                .trim()

            if (rawName.length >= 2) {
                val matchedSlug = if (catalog.isNotEmpty()) {
                    ExerciseFuzzyMatcher.match(rawName, catalog)?.guide?.slug
                } else {
                    null
                }
                currentDay.exercises.add(
                    ImportedExerciseDto(
                        rawName = rawName,
                        matchedExerciseSlug = matchedSlug,
                        sets = sets,
                        reps = reps,
                        restSeconds = restSeconds,
                        trainerNotes = trainerNotes
                    )
                )
            }
        }

        val mappedDays = days
            .filter { it.exercises.isNotEmpty() }
            .mapIndexed { index, day ->
                val defaultWeekdays = when (index) {
                    0 -> listOf(1, 4)
                    1 -> listOf(2, 5)
                    2 -> listOf(3, 6)
                    else -> emptyList()
                }
                ImportedDayDto(
                    label = day.label,
                    name = day.name,
                    weekdays = defaultWeekdays,
                    exercises = day.exercises
                )
            }

        return WorkoutImportPayload(
            title = planTitle,
            trainerName = trainerName,
            days = mappedDays
        )
    }

    fun parseCanonicalJson(
        jsonString: String,
        catalog: List<ExerciseGuide> = emptyList()
    ): WorkoutImportPayload {
        val parsed = json.decodeFromString<WorkoutImportPayload>(jsonString)
        if (catalog.isEmpty()) return parsed

        return parsed.copy(
            days = parsed.days.map { day ->
                day.copy(
                    exercises = day.exercises.map { ex ->
                        if (ex.matchedExerciseSlug != null && catalog.any { it.slug == ex.matchedExerciseSlug }) {
                            ex
                        } else {
                            val match = ExerciseFuzzyMatcher.match(ex.rawName, catalog)
                            ex.copy(matchedExerciseSlug = match?.guide?.slug ?: ex.matchedExerciseSlug)
                        }
                    }
                )
            }
        )
    }

    private data class MutableDay(
        val label: String,
        val name: String,
        val exercises: MutableList<ImportedExerciseDto>
    )
}
