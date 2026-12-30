package com.auramovies.app.aether_glass.recommendations

import com.auramovies.app.features.home.HomeCatalogSection
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.watchprogress.WatchProgressEntry
import kotlin.math.ln
import kotlin.math.max

/**
 * Always-enabled, recommendation-first ranking engine shared across Android and iOS.
 *
 * Uses the ENTIRE available [WatchProgressEntry] history with zero arbitrary record-count
 * or age cutoff. Automatically runs in [RecommendationMode.PERSONALIZED] when history exists
 * and [RecommendationMode.DISCOVERY] for first-time users.
 */
enum class RecommendationMode {
    PERSONALIZED,
    DISCOVERY,
}

data class RecommendedSection(
    val id: String,
    val title: String,
    val reason: String,
    val items: List<MetaPreview>,
    val sourceSection: HomeCatalogSection? = null,
)

data class HomeRecommendationPlan(
    val mode: RecommendationMode,
    val heroItems: List<MetaPreview>,
    val sections: List<RecommendedSection>,
)

object RecommendationEngine {
    private const val GENRE_WEIGHT = 3.0
    private const val FRANCHISE_WEIGHT = 1.8
    private const val KEYWORD_WEIGHT = 1.4
    private const val RATING_WEIGHT = 1.1

    private val stopWords = setOf(
        "the", "and", "for", "with", "from", "into", "that", "this", "their", "about",
        "part", "movie", "series", "story", "world", "after", "before", "over", "under",
    )

    private fun tokenize(text: String?): Set<String> {
        if (text.isNullOrBlank()) return emptySet()
        return text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 4 && it !in stopWords }
            .toSet()
    }

    private fun franchiseRoot(title: String): String =
        title.lowercase()
            .substringBefore(':')
            .substringBefore('-')
            .replace(Regex("\\b(part|chapter|volume|vol|season|ii|iii|iv|v|\\d+)\\b"), "")
            .trim()

    fun buildPlan(
        history: List<WatchProgressEntry>,
        sections: List<HomeCatalogSection>,
        defaultHero: List<MetaPreview>,
    ): HomeRecommendationPlan {
        val pool = sections.flatMap { it.items }.distinctBy { "${it.type}:${it.id}" }
        if (history.isEmpty() || pool.isEmpty()) {
            return HomeRecommendationPlan(
                mode = RecommendationMode.DISCOVERY,
                heroItems = (if (defaultHero.isNotEmpty()) defaultHero else pool).take(8),
                sections = sections.map { section ->
                    RecommendedSection(
                        id = section.key,
                        title = section.title,
                        reason = section.subtitle.ifBlank { section.addonName },
                        items = section.items.distinctBy { "${it.type}:${it.id}" },
                        sourceSection = section,
                    )
                },
            )
        }

        val watchedIds = history.mapTo(mutableSetOf()) { "${it.parentMetaType}:${it.parentMetaId}" }
        val poolByKey = pool.associateBy { "${it.type}:${it.id}" }
        val genreScores = mutableMapOf<String, Double>()
        val franchiseScores = mutableMapOf<String, Double>()
        val keywordScores = mutableMapOf<String, Double>()

        // Use ALL history records — zero cutoff
        val maxEpoch = history.maxOfOrNull { it.lastUpdatedEpochMs } ?: 0L
        for (entry in history) {
            val ageDays = if (maxEpoch > 0L) {
                max(0.0, (maxEpoch - entry.lastUpdatedEpochMs) / 86_400_000.0)
            } else {
                0.0
            }
            val recencyFactor = max(0.65, 1.0 - ageDays / 1800.0)
            val completion = if (entry.durationMs > 0L) {
                (entry.lastPositionMs.toDouble() / entry.durationMs.toDouble()).coerceIn(0.0, 1.0)
            } else {
                0.5
            }
            val weight = recencyFactor * (0.75 + 0.5 * completion) * ln(2.0 + 0.25)

            poolByKey["${entry.parentMetaType}:${entry.parentMetaId}"]?.genres?.forEach { g ->
                val k = g.lowercase()
                genreScores[k] = (genreScores[k] ?: 0.0) + weight
            }
            val fRoot = franchiseRoot(entry.title)
            if (fRoot.length >= 3) {
                franchiseScores[fRoot] = (franchiseScores[fRoot] ?: 0.0) + weight
            }
            tokenize(entry.title).forEach { kw ->
                keywordScores[kw] = (keywordScores[kw] ?: 0.0) + weight * 0.5
            }
        }

        val franchiseCount = mutableMapOf<String, Int>()
        val recommended = pool
            .asSequence()
            .filter { "${it.type}:${it.id}" !in watchedIds }
            .map { item ->
                var score = 0.0
                item.genres.forEach { g -> score += (genreScores[g.lowercase()] ?: 0.0) * GENRE_WEIGHT }
                val fRoot = franchiseRoot(item.name)
                if (fRoot.length >= 3) {
                    score += (franchiseScores[fRoot] ?: 0.0).coerceAtMost(2.5) * FRANCHISE_WEIGHT
                }
                tokenize("${item.name} ${item.description.orEmpty()}").forEach { kw ->
                    score += (keywordScores[kw] ?: 0.0).coerceAtMost(1.5) * KEYWORD_WEIGHT
                }
                item.imdbRating?.toDoubleOrNull()?.let { r -> score += (r / 10.0) * RATING_WEIGHT }
                item to score
            }
            .filter { it.second > 0.25 }
            .sortedByDescending { it.second }
            .mapNotNull { (item, _) ->
                val fRoot = franchiseRoot(item.name)
                val used = franchiseCount[fRoot] ?: 0
                if (fRoot.length >= 3 && used >= 3) {
                    null
                } else {
                    franchiseCount[fRoot] = used + 1
                    item
                }
            }
            .take(24)
            .toList()

        val resultSections = mutableListOf<RecommendedSection>()
        val topGenreLabel = genreScores.maxByOrNull { it.value }?.key?.replaceFirstChar { it.uppercase() }
        if (recommended.isNotEmpty()) {
            resultSections += RecommendedSection(
                id = "recommended-for-you",
                title = "Recommended For You",
                reason = if (topGenreLabel != null) "Based on your history in $topGenreLabel" else "Based on your watch history",
                items = recommended,
            )
        }
        sections.forEach { section ->
            val unique = section.items.distinctBy { "${it.type}:${it.id}" }
            if (unique.isNotEmpty()) {
                resultSections += RecommendedSection(
                    id = section.key,
                    title = section.title,
                    reason = section.subtitle.ifBlank { section.addonName },
                    items = unique,
                    sourceSection = section,
                )
            }
        }

        val hero = (recommended.take(5) + defaultHero).distinctBy { "${it.type}:${it.id}" }.take(8)
        return HomeRecommendationPlan(
            mode = RecommendationMode.PERSONALIZED,
            heroItems = hero,
            sections = resultSections,
        )
    }
}
