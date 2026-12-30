package com.auramovies.app.aether_glass.recommendations

import com.auramovies.app.features.home.HomeCatalogSection
import com.auramovies.app.features.home.MetaPreview
import com.auramovies.app.features.watchprogress.WatchProgressEntry
import kotlin.math.ln
import kotlin.math.max

/**
 * Always-enabled, recommendation-first ranking engine shared across Android, iOS, and Desktop.
 *
 * Uses the ENTIRE available [WatchProgressEntry] history with zero arbitrary record-count
 * or age cutoff. Automatically runs in [RecommendationMode.PERSONALIZED] when history exists
 * and [RecommendationMode.DISCOVERY] for first-time users.
 *
 * Surfaces Recommended For You, Because You Watched, Latest Releases, Upcoming (Theatrical / TBA),
 * and all real addon catalog sections without fabricating any dates or titles.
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
    val heroBadge: String,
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

    private fun releaseSortKey(item: MetaPreview): String {
        val raw = item.rawReleaseDate?.takeIf { it.isNotBlank() }?.take(10)
        if (raw != null && raw.length >= 4) return raw
        val year = item.releaseInfo?.take(4)?.takeIf { it.all(Char::isDigit) }
        return year ?: ""
    }

    fun buildPlan(
        history: List<WatchProgressEntry>,
        sections: List<HomeCatalogSection>,
        defaultHero: List<MetaPreview>,
    ): HomeRecommendationPlan {
        val pool = sections.flatMap { it.items }.distinctBy { "${it.type}:${it.id}" }
        val resultSections = mutableListOf<RecommendedSection>()
        val usedSectionIds = mutableSetOf<String>()

        fun addSection(section: RecommendedSection) {
            if (section.items.isEmpty()) return
            if (!usedSectionIds.add(section.id)) return
            resultSections += section
        }

        // Latest & Upcoming derived from REAL catalog items (never fabricated)
        val datedItems = pool
            .filter { releaseSortKey(it).isNotEmpty() }
            .sortedByDescending { releaseSortKey(it) }
        val latestYear = datedItems.firstOrNull()?.let { releaseSortKey(it).take(4) }

        val latestItems = if (latestYear != null) {
            datedItems.filter { releaseSortKey(it).startsWith(latestYear) }.take(24)
        } else {
            emptyList()
        }
        val upcomingItems = if (latestYear != null) {
            pool.filter { item ->
                val hasNoExactDate = item.rawReleaseDate.isNullOrBlank()
                val year = item.releaseInfo?.take(4)
                year == latestYear && hasNoExactDate
            }.distinctBy { "${it.type}:${it.id}" }.take(24)
        } else {
            emptyList()
        }

        val isPersonalized = history.isNotEmpty() && pool.isNotEmpty()
        val recommended = mutableListOf<MetaPreview>()
        var heroBadge = "Featured Discovery"

        if (isPersonalized) {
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
            recommended += pool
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

            val topGenreLabel = genreScores.maxByOrNull { it.value }?.key?.replaceFirstChar { it.uppercase() }
            if (recommended.isNotEmpty()) {
                heroBadge = "Recommended For You"
                addSection(
                    RecommendedSection(
                        id = "recommended-for-you",
                        title = "Recommended For You",
                        reason = if (topGenreLabel != null) {
                            "Based on your watch history in $topGenreLabel"
                        } else {
                            "Based on your watch history"
                        },
                        items = recommended,
                    ),
                )
            }

            // Because You Watched <latest seed>
            val seed = history.maxByOrNull { it.lastUpdatedEpochMs }
            if (seed != null) {
                val seedGenres = poolByKey["${seed.parentMetaType}:${seed.parentMetaId}"]?.genres.orEmpty()
                    .map { it.lowercase() }
                    .toSet()
                val seedKeywords = tokenize(seed.title)
                val seedSimilar = pool
                    .filter { it.id != seed.parentMetaId }
                    .map { item ->
                        val gMatch = item.genres.count { it.lowercase() in seedGenres } * 2.5
                        val kMatch = tokenize("${item.name} ${item.description.orEmpty()}").count { it in seedKeywords } * 1.4
                        item to (gMatch + kMatch)
                    }
                    .filter { it.second > 0.5 }
                    .sortedByDescending { it.second }
                    .map { it.first }
                    .take(20)
                if (seedSimilar.size >= 3) {
                    addSection(
                        RecommendedSection(
                            id = "because-you-watched-${seed.parentMetaId}",
                            title = "Because You Watched ${seed.title.ifBlank { seed.parentMetaId }}",
                            reason = "Similar genres & themes",
                            items = seedSimilar,
                        ),
                    )
                }
            }
        }

        // Latest & Upcoming placed right up front
        if (latestItems.isNotEmpty()) {
            addSection(
                RecommendedSection(
                    id = "latest-releases",
                    title = "Latest Releases ($latestYear)",
                    reason = "Newest verified catalog titles",
                    items = latestItems,
                ),
            )
        }
        if (upcomingItems.isNotEmpty()) {
            addSection(
                RecommendedSection(
                    id = "upcoming-tba",
                    title = "Upcoming (Theatrical / TBA)",
                    reason = "Date TBA · Streaming release date not announced",
                    items = upcomingItems,
                ),
            )
        }

        sections.forEach { section ->
            val unique = section.items.distinctBy { "${it.type}:${it.id}" }
            addSection(
                RecommendedSection(
                    id = section.key,
                    title = section.title,
                    reason = section.subtitle.ifBlank { section.addonName },
                    items = unique,
                    sourceSection = section,
                ),
            )
        }

        val hero = (recommended.take(5) + latestItems.take(3) + defaultHero)
            .distinctBy { "${it.type}:${it.id}" }
            .take(8)
        return HomeRecommendationPlan(
            mode = if (isPersonalized) RecommendationMode.PERSONALIZED else RecommendationMode.DISCOVERY,
            heroItems = if (hero.isNotEmpty()) hero else pool.take(8),
            heroBadge = heroBadge,
            sections = resultSections,
        )
    }
}
