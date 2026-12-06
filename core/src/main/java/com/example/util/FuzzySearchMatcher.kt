package com.example.util

import kotlin.math.min

/**
 * Fuzzy search helper supporting SQLite LIKE / subsequence wildcard generation
 * and typo-tolerant scoring across mobile brand names, model names, model numbers,
 * and repair service keywords.
 */
object FuzzySearchMatcher {

    fun normalize(input: String): String {
        return input
            .lowercase()
            .replace(Regex("[^a-z0-9+]+"), " ")
            .trim()
    }

    fun compact(input: String): String {
        return input
            .lowercase()
            .replace(Regex("[^a-z0-9+]+"), "")
    }

    fun escapeSqlLike(input: String): String {
        return input
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }

    fun toSqlLikePattern(query: String): String {
        val norm = normalize(query)
        if (norm.isBlank()) return "%"
        return "%${escapeSqlLike(norm)}%"
    }

    fun toSqlSubsequencePattern(query: String): String {
        val chars = compact(query)
        if (chars.isBlank()) return "%"
        return buildString {
            append('%')
            chars.forEach { ch ->
                append(escapeSqlLike(ch.toString()))
                append('%')
            }
        }
    }

    fun extractSearchTokens(query: String): List<String> {
        return normalize(query)
            .split(' ')
            .filter { it.isNotBlank() }
    }

    /**
     * Computes a relevance score (> 0 if matched, 0 if no fuzzy match).
     */
    fun fuzzyScore(query: String, vararg candidateFields: String): Int {
        val normQuery = normalize(query)
        if (normQuery.isBlank()) return 1

        val compactQuery = compact(query)
        val queryTokens = extractSearchTokens(query)
        val cleanedFields = candidateFields.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanedFields.isEmpty()) return 0

        var bestFieldScore = 0
        for ((index, field) in cleanedFields.withIndex()) {
            val fieldWeight = (cleanedFields.size - index).coerceAtLeast(1)
            val normField = normalize(field)
            val compactField = compact(field)
            val fieldWords = normField.split(' ').filter { it.isNotBlank() }

            when {
                normField == normQuery || compactField == compactQuery -> {
                    bestFieldScore = maxOf(bestFieldScore, 500 + fieldWeight * 10)
                }
                normField.startsWith(normQuery) || compactField.startsWith(compactQuery) -> {
                    bestFieldScore = maxOf(bestFieldScore, 360 + fieldWeight * 8)
                }
                normField.contains(normQuery) -> {
                    bestFieldScore = maxOf(bestFieldScore, 260 + fieldWeight * 6)
                }
                compactQuery.length >= 2 && compactField.contains(compactQuery) -> {
                    bestFieldScore = maxOf(bestFieldScore, 220 + fieldWeight * 5)
                }
                compactQuery.length >= 2 && isSubsequence(compactQuery, compactField) -> {
                    bestFieldScore = maxOf(bestFieldScore, 140 + fieldWeight * 3)
                }
                else -> {
                    val wordDistanceScore = fieldWords.maxOfOrNull { word ->
                        tokenSimilarityScore(normQuery, word)
                    } ?: 0
                    if (wordDistanceScore > 0) {
                        bestFieldScore = maxOf(bestFieldScore, wordDistanceScore + fieldWeight * 2)
                    }
                }
            }
        }

        if (bestFieldScore > 0) return bestFieldScore

        // Multi-token fuzzy check across combined candidate text (e.g. "samung s24" or "iphne battery")
        if (queryTokens.size > 1) {
            val allWords = cleanedFields
                .flatMap { normalize(it).split(' ') }
                .filter { it.isNotBlank() }
            val combinedCompact = compact(cleanedFields.joinToString(" "))
            var tokenScoreSum = 0
            for (token in queryTokens) {
                val matchScore = when {
                    combinedCompact.contains(compact(token)) -> 90
                    else -> allWords.maxOfOrNull { word -> tokenSimilarityScore(token, word) } ?: 0
                }
                if (matchScore == 0) return 0
                tokenScoreSum += matchScore
            }
            return tokenScoreSum
        }

        return 0
    }

    fun matchesFuzzy(query: String, vararg candidateFields: String): Boolean {
        return fuzzyScore(query, *candidateFields) > 0
    }

    private fun tokenSimilarityScore(token: String, targetWord: String): Int {
        if (token.isBlank() || targetWord.isBlank()) return 0
        if (targetWord.contains(token)) return 110
        if (token.length >= 3 && isSubsequence(token, targetWord)) return 75

        val maxDistance = when {
            token.length <= 2 -> 0
            token.length <= 5 -> 1
            else -> 2
        }
        if (maxDistance == 0) return 0

        val dist = optimalStringAlignmentDistance(token, targetWord)
        if (dist <= maxDistance) {
            return 95 - (dist * 25)
        }

        // Also allow prefix fuzzy match when user is mid-typing a longer word
        if (targetWord.length > token.length) {
            val prefixWindow = targetWord.take(token.length + 1)
            val prefixDist = optimalStringAlignmentDistance(token, prefixWindow)
            if (prefixDist <= maxDistance) {
                return 85 - (prefixDist * 20)
            }
        }
        return 0
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.isEmpty()) return true
        if (needle.length > haystack.length) return false
        var ni = 0
        var hi = 0
        while (ni < needle.length && hi < haystack.length) {
            if (needle[ni] == haystack[hi]) {
                ni++
            }
            hi++
        }
        return ni == needle.length
    }

    /**
     * Damerau-Levenshtein (optimal string alignment) distance catching transpositions
     * (e.g., "iphnoe" vs "iphone") as well as insertions, deletions, and substitutions.
     */
    private fun optimalStringAlignmentDistance(a: String, b: String): Int {
        val m = a.length
        val n = b.length
        if (m == 0) return n
        if (n == 0) return m

        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j

        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = min(best, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }
}
