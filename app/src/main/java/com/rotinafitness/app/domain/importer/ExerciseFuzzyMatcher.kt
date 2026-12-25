package com.rotinafitness.app.domain.importer

import com.rotinafitness.app.domain.model.ExerciseGuide
import java.text.Normalizer

data class ExerciseMatchResult(
    val guide: ExerciseGuide,
    val score: Double
)

object ExerciseFuzzyMatcher {

    private val combiningMarks = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val nonAlnum = Regex("[^a-z0-9\\s]")
    private val multiSpace = Regex("\\s+")

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(combiningMarks, "")
            .replace(nonAlnum, " ")
            .replace(multiSpace, " ")
            .trim()
    }

    fun match(
        rawName: String,
        catalog: List<ExerciseGuide>,
        minScore: Double = 0.40
    ): ExerciseMatchResult? {
        val query = normalize(rawName)
        if (query.isBlank() || catalog.isEmpty()) return null

        var best: ExerciseMatchResult? = null
        for (guide in catalog) {
            val score = scoreGuide(query, guide)
            if (best == null || score > best.score) {
                best = ExerciseMatchResult(guide, score)
            }
        }

        return best?.takeIf { it.score >= minScore }
    }

    private fun scoreGuide(query: String, guide: ExerciseGuide): Double {
        val candidates = buildList {
            add(normalize(guide.namePt))
            guide.aliasesPt.forEach { add(normalize(it)) }
            add(normalize(guide.slug.replace('-', ' ')))
        }.filter { it.isNotBlank() }.distinct()

        var bestScore = 0.0
        for (candidate in candidates) {
            val s = when {
                query == candidate -> 1.0
                candidate.contains(query) && query.length >= 4 -> 0.90
                query.contains(candidate) && candidate.length >= 4 -> 0.88
                else -> maxOf(diceBigramSimilarity(query, candidate), tokenOverlapScore(query, candidate))
            }
            if (s > bestScore) bestScore = s
        }
        return bestScore
    }

    private fun tokenOverlapScore(a: String, b: String): Double {
        val tokensA = a.split(' ').filter { it.length >= 2 }.toSet()
        val tokensB = b.split(' ').filter { it.length >= 2 }.toSet()
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0
        val intersection = tokensA.intersect(tokensB).size
        return (2.0 * intersection) / (tokensA.size + tokensB.size)
    }

    fun diceBigramSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.length < 2 || b.length < 2) return 0.0

        val bigramsA = buildBigrams(a)
        val bigramsB = buildBigrams(b)
        val countsB = bigramsB.groupingBy { it }.eachCount().toMutableMap()

        var matches = 0
        for (bg in bigramsA) {
            val remaining = countsB[bg] ?: 0
            if (remaining > 0) {
                matches++
                countsB[bg] = remaining - 1
            }
        }
        return (2.0 * matches) / (bigramsA.size + bigramsB.size)
    }

    private fun buildBigrams(text: String): List<String> {
        val compact = text.replace(" ", "")
        if (compact.length < 2) return listOf(compact)
        return (0 until compact.length - 1).map { compact.substring(it, it + 2) }
    }
}
